package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PublicJobCardViewModel
import com.example.data.PublicJobDetailGeneralViewModel
import com.example.data.PublicJobDetailResult
import com.example.data.PublicJobItem
import com.example.data.PublicJobsApiException
import com.example.data.PublicJobsContract
import com.example.data.PublicJobsFacets
import com.example.data.PublicJobsListResult
import com.example.data.PublicJobsPortalService
import com.example.data.PublicJobsQuery
import com.example.data.QuickApplySubmitResult
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostDetailCompensationViewModel
import com.example.data.RecruitmentPostLaborTypeSummary
import com.example.ui.components.HrpCompactFilterChip
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFilterChipItem
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.components.hrpPressableScale
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QuickApplyTarget(
    val slug: String,
    val customerName: String,
    val locationDisplay: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicJobsPortalContent(
    service: PublicJobsPortalService,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    var query by remember { mutableStateOf(PublicJobsQuery()) }
    var searchInput by remember { mutableStateOf("") }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var listResult by remember { mutableStateOf<PublicJobsListResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var filterDialogOpen by remember { mutableStateOf(false) }
    var detailSlug by remember { mutableStateOf<String?>(null) }
    var quickApplyTarget by remember { mutableStateOf<QuickApplyTarget?>(null) }

    // Debounce typed search queries; IME Search updates query immediately so this becomes a no-op.
    LaunchedEffect(searchInput) {
        val normalized = searchInput.trim().take(PublicJobsContract.MAX_QUERY_LENGTH).ifEmpty { null }
        if (normalized == query.q) return@LaunchedEffect
        delay(300)
        query = query.copy(q = normalized, page = 1)
    }

    LaunchedEffect(service, query, refreshNonce) {
        isLoading = true
        errorMessage = null
        try {
            listResult = service.fetchPublicJobs(query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PublicJobsApiException) {
            errorMessage = e.message
        } catch (_: Exception) {
            errorMessage = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
        } finally {
            isLoading = false
            isRefreshing = false
        }
    }

    val currentResult = listResult
    val cards = remember(currentResult) {
        currentResult?.items?.map { PublicJobsContract.toCardViewModel(it) }.orEmpty()
    }
    val hasActiveFilters = query.hasActiveFilters()
    val activeDialogFilterCount = query.activeDialogFilterCount()

    LaunchedEffect(currentResult?.pagination?.page) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    val onRefresh: () -> Unit = {
        HrpHaptics.tick(haptic)
        isRefreshing = true
        refreshNonce++
    }

    val onClearAllFilters: () -> Unit = {
        HrpHaptics.tick(haptic)
        searchInput = ""
        query = PublicJobsQuery(sort = query.sort, pageSize = query.pageSize)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SemanticColors.BackgroundLight)
            .testTag("public_jobs_screen")
    ) {
        PublicJobsHeaderBar(
            searchInput = searchInput,
            onSearchInputChange = { updated ->
                searchInput = updated.take(PublicJobsContract.MAX_QUERY_LENGTH)
            },
            onSubmitSearch = {
                val normalized = searchInput.trim().take(PublicJobsContract.MAX_QUERY_LENGTH).ifEmpty { null }
                if (normalized != query.q) {
                    query = query.copy(q = normalized, page = 1)
                }
                focusManager.clearFocus()
                keyboardController?.hide()
            },
            onClearSearch = {
                searchInput = ""
                if (query.q != null) {
                    query = query.copy(q = null, page = 1)
                }
            },
            sort = query.sort,
            onToggleSort = {
                HrpHaptics.tick(haptic)
                val nextSort = if (query.sort == PublicJobsContract.SORT_UPDATED_DESC) {
                    PublicJobsContract.SORT_PUBLISHED_DESC
                } else {
                    PublicJobsContract.SORT_UPDATED_DESC
                }
                query = query.copy(sort = nextSort, page = 1)
            },
            activeDialogFilterCount = activeDialogFilterCount,
            hasActiveFilters = hasActiveFilters,
            onOpenFilter = {
                HrpHaptics.tick(haptic)
                focusManager.clearFocus()
                keyboardController?.hide()
                filterDialogOpen = true
            },
            onClearFilters = onClearAllFilters,
            listResult = currentResult
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        when {
            isLoading && currentResult == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .testTag("public_jobs_loading"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    repeat(3) {
                        HrpSkeletonCard(lineCount = 4, showAvatar = false)
                    }
                }
            }

            errorMessage != null && currentResult == null -> {
                PublicJobsStatusBox(
                    title = "Không thể tải danh sách",
                    message = errorMessage.orEmpty(),
                    actionLabel = "Thử lại",
                    onAction = onRefresh,
                    containerTestTag = "public_jobs_error_box",
                    buttonTestTag = "public_jobs_retry_button"
                )
            }

            currentResult != null && cards.isEmpty() -> {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasActiveFilters) {
                            PublicJobsStatusBox(
                                title = "Không có việc làm phù hợp",
                                message = "Không tìm thấy tin tuyển dụng nào khớp với điều kiện tìm kiếm và bộ lọc đã chọn.",
                                actionLabel = "Xóa bộ lọc",
                                onAction = onClearAllFilters,
                                containerTestTag = "public_jobs_filtered_empty_box",
                                buttonTestTag = "public_jobs_empty_clear_filters"
                            )
                        } else {
                            PublicJobsStatusBox(
                                title = "Chưa có tin tuyển dụng",
                                message = "Hiện chưa có tin tuyển dụng công khai nào đang mở.",
                                actionLabel = "Làm mới",
                                onAction = onRefresh,
                                containerTestTag = "public_jobs_empty_box",
                                buttonTestTag = "public_jobs_empty_refresh_button"
                            )
                        }
                    }
                }
            }

            currentResult != null -> {
                val pagination = currentResult.pagination
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("public_jobs_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLoading && !isRefreshing) {
                            item(key = "loading_indicator") {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            item(key = "inline_error") {
                                PublicJobsInlineErrorBanner(
                                    message = errorMessage.orEmpty(),
                                    onRetry = onRefresh
                                )
                            }
                        }

                        items(cards, key = { it.publicSlug }) { card ->
                            PublicJobSummaryCard(
                                card = card,
                                onOpenDetail = { detailSlug = card.publicSlug },
                                onQuickApply = {
                                    quickApplyTarget = QuickApplyTarget(
                                        slug = card.publicSlug,
                                        customerName = card.customerNameDisplay,
                                        locationDisplay = "${card.industrialParkName} · ${card.provinceName}"
                                    )
                                }
                            )
                        }

                        if (pagination.totalPages >= 1) {
                            item(key = "pagination_bar") {
                                PublicJobsPaginationBar(
                                    page = pagination.page,
                                    totalPages = pagination.totalPages,
                                    enabled = !isLoading,
                                    onPrevPage = {
                                        if (pagination.page > 1) {
                                            HrpHaptics.tick(haptic)
                                            query = query.copy(page = pagination.page - 1)
                                        }
                                    },
                                    onNextPage = {
                                        if (pagination.page < pagination.totalPages) {
                                            HrpHaptics.tick(haptic)
                                            query = query.copy(page = pagination.page + 1)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (filterDialogOpen) {
        PublicJobsFilterDialog(
            currentQuery = query,
            facets = currentResult?.facets,
            onApply = { updatedQuery ->
                query = updatedQuery.copy(page = 1)
                filterDialogOpen = false
            },
            onDismiss = { filterDialogOpen = false }
        )
    }

    detailSlug?.let { activeSlug ->
        PublicJobDetailDialog(
            slug = activeSlug,
            service = service,
            onSelectRelatedSlug = { relatedSlug -> detailSlug = relatedSlug },
            onQuickApply = { item ->
                quickApplyTarget = QuickApplyTarget(
                    slug = item.publicSlug,
                    customerName = item.general.customerName,
                    locationDisplay = "${item.location.industrialParkName} · ${item.location.provinceName}"
                )
            },
            onDismiss = { detailSlug = null }
        )
    }

    quickApplyTarget?.let { target ->
        QuickApplyDialog(
            target = target,
            service = service,
            onDismiss = { quickApplyTarget = null }
        )
    }
}

@Composable
private fun PublicJobsHeaderBar(
    searchInput: String,
    onSearchInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    sort: String,
    onToggleSort: () -> Unit,
    activeDialogFilterCount: Int,
    hasActiveFilters: Boolean,
    onOpenFilter: () -> Unit,
    onClearFilters: () -> Unit,
    listResult: PublicJobsListResult?
) {
    Surface(
        color = SemanticColors.SurfaceLight,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Work,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = "Việc làm đang tuyển",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (listResult != null) {
                    val badgeText = if (hasActiveFilters) {
                        "${listResult.pagination.totalCount}/${listResult.facets.totalPublishedCount} việc làm"
                    } else {
                        "${listResult.pagination.totalCount} việc làm"
                    }
                    Surface(
                        shape = CircleShape,
                        color = SemanticColors.InfoBg,
                        border = BorderStroke(1.dp, SemanticColors.InfoBorder)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.InfoText,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                .testTag("public_jobs_count_badge")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchInput,
                onValueChange = onSearchInputChange,
                placeholder = {
                    Text(
                        text = "Tìm theo công ty, KCN, công việc…",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = SemanticColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchInput.isNotEmpty()) {
                    {
                        IconButton(onClick = onClearSearch) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa từ khóa",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("public_jobs_search_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sortLabel = PublicJobsContract.SORT_OPTIONS[sort] ?: "Mới cập nhật"
                PublicHeaderPillButton(
                    icon = Icons.Default.SwapVert,
                    label = sortLabel,
                    selected = sort == PublicJobsContract.SORT_PUBLISHED_DESC,
                    onClick = onToggleSort,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("public_jobs_sort_button")
                )

                val filterLabel = if (activeDialogFilterCount > 0) {
                    "Bộ lọc ($activeDialogFilterCount)"
                } else {
                    "Bộ lọc"
                }
                PublicHeaderPillButton(
                    icon = Icons.Default.FilterList,
                    label = filterLabel,
                    selected = activeDialogFilterCount > 0,
                    onClick = onOpenFilter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("public_jobs_filter_button")
                )

                if (hasActiveFilters) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onClearFilters)
                            .testTag("public_jobs_clear_filters")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa lọc",
                                tint = SemanticColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Xóa lọc",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicHeaderPillButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else SemanticColors.SurfaceLight,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                SemanticColors.SurfaceBorder
            }
        ),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobSummaryCard(
    card: PublicJobCardViewModel,
    onOpenDetail: () -> Unit,
    onQuickApply: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val locationText = "${card.industrialParkName} · ${card.provinceName}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpPressableScale(interactionSource)
            .hrpCardSurface()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                HrpHaptics.tick(haptic)
                onOpenDetail()
            }
            .testTag("public_job_card_${card.publicSlug}")
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = card.customerNameDisplay,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = locationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Highlighted salary & expected income banner matching RecruitmentPostsScreen
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SemanticColors.SuccessBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, SemanticColors.SuccessLight.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    tint = SemanticColors.SuccessText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = card.baseSalaryAndIncomeDisplay,
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.SuccessText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isProvidedPublicValue(card.jobDescriptionDisplay)) {
            Text(
                text = card.jobDescriptionDisplay,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isProvidedPublicValue(card.expectedHeadcountDisplay)) {
                PublicCardBadgePill(
                    text = "SL: ${card.expectedHeadcountDisplay}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    bold = true
                )
            }
            if (isProvidedPublicValue(card.shiftPatternDisplay)) {
                PublicCardBadgePill(
                    text = card.shiftPatternDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextPrimary,
                    bold = true
                )
            }
            if (isProvidedPublicValue(card.genderAndAgeDisplay)) {
                PublicCardBadgePill(
                    text = card.genderAndAgeDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary
                )
            }
            card.laborTypes.forEach { labor ->
                PublicCardBadgePill(
                    text = labor.displayName,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextPrimary
                )
            }
            if (card.salaryAdvanceAvailable) {
                HrpStatusBadge(
                    text = "Ứng lương",
                    containerColor = SemanticColors.InfoBg,
                    contentColor = SemanticColors.InfoText,
                    borderColor = SemanticColors.InfoBorder
                )
            }
        }

        HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.7f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    HrpHaptics.tick(haptic)
                    onOpenDetail()
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("public_job_detail_btn_${card.publicSlug}")
            ) {
                Text(
                    text = "Xem chi tiết",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    HrpHaptics.tick(haptic)
                    onQuickApply()
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("public_job_quick_apply_${card.publicSlug}")
            ) {
                Text(
                    text = "Ứng tuyển ngay",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PublicCardBadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    bold: Boolean = false
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun PublicJobsPaginationBar(
    page: Int,
    totalPages: Int,
    enabled: Boolean,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusMD)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrevPage,
            enabled = enabled && page > 1,
            shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag("public_jobs_prev_page")
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text("Trước", style = MaterialTheme.typography.labelMedium)
        }

        Text(
            text = "Trang $page / $totalPages",
            style = MaterialTheme.typography.labelLarge.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.testTag("public_jobs_page_indicator")
        )

        OutlinedButton(
            onClick = onNextPage,
            enabled = enabled && page < totalPages,
            shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag("public_jobs_next_page")
        ) {
            Text("Sau", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PublicJobsInlineErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface(
                containerColor = SemanticColors.ErrorBg,
                borderColor = SemanticColors.ErrorBorder
            )
            .padding(12.dp)
            .testTag("public_jobs_inline_error"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.ErrorText,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(
            onClick = onRetry,
            modifier = Modifier.testTag("public_jobs_retry_button")
        ) {
            Text(
                text = "Thử lại",
                fontWeight = FontWeight.Bold,
                color = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun PublicJobsStatusBox(
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    containerTestTag: String,
    buttonTestTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(containerTestTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                    modifier = Modifier.testTag(buttonTestTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobsFilterDialog(
    currentQuery: PublicJobsQuery,
    facets: PublicJobsFacets?,
    onApply: (PublicJobsQuery) -> Unit,
    onDismiss: () -> Unit
) {
    var draftProvinceCode by remember(currentQuery) { mutableStateOf(currentQuery.provinceCode) }
    var draftParkCode by remember(currentQuery) { mutableStateOf(currentQuery.industrialParkCode) }
    var draftLaborTypeKey by remember(currentQuery) { mutableStateOf(currentQuery.laborTypeKey) }
    var draftShiftPattern by remember(currentQuery) { mutableStateOf(currentQuery.shiftPattern) }
    var draftGender by remember(currentQuery) { mutableStateOf(currentQuery.genderRequirement) }
    var draftSalaryAdvance by remember(currentQuery) { mutableStateOf(currentQuery.salaryAdvanceAvailable) }

    val availableProvinces = facets?.provinces.orEmpty()
    val visibleParks = remember(facets?.industrialParks, draftProvinceCode) {
        val allParks = facets?.industrialParks.orEmpty()
        if (draftProvinceCode.isNullOrBlank()) {
            allParks
        } else {
            allParks.filter { it.provinceCode.equals(draftProvinceCode, ignoreCase = true) }
        }
    }
    val availableLaborTypes = facets?.laborTypes.orEmpty()

    PublicPortalDialogContainer(
        onDismissRequest = onDismiss,
        surfaceTestTag = "public_jobs_filter_dialog"
    ) {
        PublicDialogHeader(
            title = "Bộ lọc tìm kiếm",
            onClose = onDismiss
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PublicFilterChipSection(
                title = "Tỉnh / Thành phố",
                allLabel = "Tất cả",
                allTestTag = "public_jobs_filter_province_all",
                items = availableProvinces.map { province ->
                    HrpFilterChipItem(
                        key = province.provinceCode,
                        label = "${province.displayName} (${province.jobCount})",
                        testTag = "public_jobs_filter_province_${province.provinceCode}"
                    )
                },
                selectedKey = draftProvinceCode,
                onSelect = { selectedCode ->
                    draftProvinceCode = selectedCode
                    if (selectedCode != null) {
                        val parkStillValid = facets?.industrialParks.orEmpty().any { park ->
                            park.industrialParkCode.equals(draftParkCode, ignoreCase = true) &&
                                park.provinceCode.equals(selectedCode, ignoreCase = true)
                        }
                        if (!parkStillValid) {
                            draftParkCode = null
                        }
                    }
                }
            )

            PublicFilterChipSection(
                title = "Khu công nghiệp",
                allLabel = "Tất cả KCN",
                allTestTag = "public_jobs_filter_park_all",
                items = visibleParks.map { park ->
                    HrpFilterChipItem(
                        key = park.industrialParkCode,
                        label = "${park.displayName} (${park.jobCount})",
                        testTag = "public_jobs_filter_park_${park.industrialParkCode}"
                    )
                },
                selectedKey = draftParkCode,
                onSelect = { draftParkCode = it }
            )

            if (availableLaborTypes.isNotEmpty()) {
                PublicFilterChipSection(
                    title = "Hình thức lao động",
                    allLabel = "Tất cả",
                    allTestTag = "public_jobs_filter_labor_all",
                    items = availableLaborTypes.map { labor ->
                        HrpFilterChipItem(
                            key = labor.laborTypeKey,
                            label = "${labor.displayName} (${labor.jobCount})",
                            testTag = "public_jobs_filter_labor_${labor.laborTypeKey}"
                        )
                    },
                    selectedKey = draftLaborTypeKey,
                    onSelect = { draftLaborTypeKey = it }
                )
            }

            PublicFilterChipSection(
                title = "Ca làm việc",
                allLabel = "Tất cả",
                allTestTag = "public_jobs_filter_shift_all",
                items = RecruitmentPostContract.SHIFT_PATTERN_LABELS.map { (key, label) ->
                    HrpFilterChipItem(
                        key = key,
                        label = label,
                        testTag = "public_jobs_filter_shift_$key"
                    )
                },
                selectedKey = draftShiftPattern,
                onSelect = { draftShiftPattern = it }
            )

            PublicFilterChipSection(
                title = "Giới tính yêu cầu",
                allLabel = "Tất cả",
                allTestTag = "public_jobs_filter_gender_all",
                items = RecruitmentPostContract.GENDER_REQUIREMENT_LABELS.map { (key, label) ->
                    HrpFilterChipItem(
                        key = key,
                        label = label,
                        testTag = "public_jobs_filter_gender_$key"
                    )
                },
                selectedKey = draftGender,
                onSelect = { draftGender = it }
            )

            Surface(
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                color = SemanticColors.SurfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
                    .toggleable(
                        value = draftSalaryAdvance,
                        role = Role.Switch,
                        onValueChange = { draftSalaryAdvance = it }
                    )
                    .testTag("public_jobs_filter_salary_advance")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Hỗ trợ ứng lương",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.TextPrimary
                    )
                    Switch(
                        checked = draftSalaryAdvance,
                        onCheckedChange = null
                    )
                }
            }
        }

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    draftProvinceCode = null
                    draftParkCode = null
                    draftLaborTypeKey = null
                    draftShiftPattern = null
                    draftGender = null
                    draftSalaryAdvance = false
                },
                modifier = Modifier.testTag("public_jobs_filter_reset")
            ) {
                Text("Đặt lại", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                modifier = Modifier.testTag("public_jobs_filter_cancel")
            ) {
                Text("Hủy", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = {
                    onApply(
                        currentQuery.copy(
                            provinceCode = draftProvinceCode,
                            industrialParkCode = draftParkCode,
                            laborTypeKey = draftLaborTypeKey,
                            shiftPattern = draftShiftPattern,
                            genderRequirement = draftGender,
                            salaryAdvanceAvailable = draftSalaryAdvance,
                            page = 1
                        )
                    )
                },
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                modifier = Modifier.testTag("public_jobs_filter_apply")
            ) {
                Text("Áp dụng", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicFilterChipSection(
    title: String,
    allLabel: String,
    allTestTag: String,
    items: List<HrpFilterChipItem>,
    selectedKey: String?,
    onSelect: (String?) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HrpCompactFilterChip(
                label = allLabel,
                selected = selectedKey.isNullOrBlank(),
                onClick = { onSelect(null) },
                testTag = allTestTag
            )
            items.forEach { item ->
                val selected = selectedKey.equals(item.key, ignoreCase = true)
                HrpCompactFilterChip(
                    label = item.label,
                    selected = selected,
                    onClick = { onSelect(item.key) },
                    testTag = item.testTag
                )
            }
        }
    }
}

@Composable
private fun PublicJobDetailDialog(
    slug: String,
    service: PublicJobsPortalService,
    onSelectRelatedSlug: (String) -> Unit,
    onQuickApply: (PublicJobItem) -> Unit,
    onDismiss: () -> Unit
) {
    var detailResult by remember(slug) { mutableStateOf<PublicJobDetailResult?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var retryNonce by remember(slug) { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    LaunchedEffect(slug, retryNonce) {
        loading = true
        error = null
        try {
            detailResult = service.fetchPublicJobDetail(slug)
            scrollState.scrollTo(0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PublicJobsApiException) {
            error = e.message
        } catch (_: Exception) {
            error = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
        } finally {
            loading = false
        }
    }

    val detailViewModel = remember(detailResult?.item) {
        detailResult?.item?.let { PublicJobsContract.toDetailViewModel(it) }
    }

    PublicPortalDialogContainer(
        onDismissRequest = onDismiss,
        surfaceTestTag = "public_job_detail_dialog"
    ) {
        PublicDialogHeader(
            title = detailViewModel?.general?.customerNameDisplay ?: "Chi tiết việc làm",
            subtitle = detailViewModel?.general?.let { "${it.industrialParkName} · ${it.provinceName}" },
            onClose = onDismiss,
            closeButtonTestTag = "public_job_detail_close_button"
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                        .testTag("public_job_detail_loading"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .testTag("public_job_detail_error"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.ErrorText,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { retryNonce++ },
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("public_job_detail_retry_button")
                    ) {
                        Text("Thử lại")
                    }
                }
            }

            detailResult != null && detailViewModel != null -> {
                val detail = detailResult!!
                val g = detailViewModel.general
                val c = detailViewModel.candidate
                val comp = detailViewModel.compensation
                val docs = detailViewModel.documents

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .background(SemanticColors.BackgroundLight)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Level 1: Hero Highlights Card
                    PublicJobHeroCard(
                        general = g,
                        comp = comp,
                        laborTypes = detail.item.general.laborTypes
                    )

                    // Level 2: Section 1 — General Information
                    PublicDetailSectionCard(title = "1. Thông tin chung") {
                        PublicDetailStatPillsRow(
                            stats = listOf(
                                "Số lượng" to g.expectedHeadcountDisplay,
                                "Hình thức" to g.laborTypesDisplay
                            )
                        )

                        PublicDetailTextBlock(
                            label = "Công việc",
                            text = g.jobDescriptionDisplay
                        )

                        val generalRows = buildList {
                            add("Khách hàng" to g.customerNameDisplay)
                            add("Khu vực" to "${g.industrialParkName}, ${g.provinceName}")
                            add("Môi trường" to g.environmentTypesDisplay)
                            add("Tư thế làm việc" to g.workPosturesDisplay)
                            add("Ca làm" to g.shiftPatternDisplay)
                            if (isProvidedPublicValue(g.manufacturingIndustryDisplay)) {
                                add("Ngành nghề" to g.manufacturingIndustryDisplay)
                            }
                            if (isProvidedPublicValue(g.investmentOriginDisplay)) {
                                add("Vốn đầu tư" to g.investmentOriginDisplay)
                            }
                        }
                        PublicDetailKeyValueList(rows = generalRows)

                        if (isProvidedPublicValue(g.shiftDetailsDisplay)) {
                            PublicDetailTextBlock(
                                label = "Chi tiết ca làm",
                                text = g.shiftDetailsDisplay
                            )
                        }
                        if (isProvidedPublicValue(g.supplyScheduleTextDisplay)) {
                            PublicDetailTextBlock(
                                label = "Lịch cung ứng",
                                text = g.supplyScheduleTextDisplay
                            )
                        }
                    }

                    // Level 2: Section 2 — Candidate Requirements
                    PublicDetailSectionCard(title = "2. Yêu cầu ứng viên") {
                        PublicDetailStatPillsRow(
                            stats = listOf(
                                "Độ tuổi" to c.ageRangeDisplay,
                                "Giới tính" to c.genderDisplay
                            )
                        )

                        val entryTestIsLong = c.entryTestFormatDisplay.length > 28
                        val candidateRows = buildList {
                            add("Học vấn" to c.minimumEducationDisplay)
                            add("Kinh nghiệm" to c.experienceRequiredDisplay)
                            add("Nhận NLĐ cũ" to c.acceptsFormerWorkersDisplay)
                            if (!entryTestIsLong) {
                                add("Kiểm tra đầu vào" to c.entryTestFormatDisplay)
                            }
                        }
                        PublicDetailKeyValueList(rows = candidateRows)

                        if (entryTestIsLong) {
                            PublicDetailTextBlock(
                                label = "Kiểm tra đầu vào",
                                text = c.entryTestFormatDisplay
                            )
                        }
                        if (
                            detail.item.candidate.experienceRequired &&
                            isProvidedPublicValue(c.experienceDetailsDisplay)
                        ) {
                            PublicDetailTextBlock(
                                label = "Chi tiết kinh nghiệm",
                                text = c.experienceDetailsDisplay
                            )
                        }
                        if (isProvidedPublicValue(c.otherRequirementsDisplay)) {
                            PublicDetailTextBlock(
                                label = "Yêu cầu khác",
                                text = c.otherRequirementsDisplay
                            )
                        }
                    }

                    // Level 2: Section 3 — Compensation & Benefits (4 structured Level 3 sub-blocks)
                    PublicDetailSectionCard(title = "3. Lương, thưởng và phúc lợi") {
                        // (a) Lương & Thu nhập chính
                        PublicDetailSubGroup(title = "Lương & Thu nhập chính") {
                            PublicDetailKeyValueRow(
                                label = "Lương cơ bản",
                                value = comp.baseSalaryVndDisplay,
                                valueWeight = FontWeight.Bold,
                                valueAlign = TextAlign.End
                            )
                            PublicDetailDivider()
                            PublicDetailKeyValueRow(
                                label = "Thu nhập dự kiến",
                                value = comp.incomeRangeDisplay,
                                valueColor = SemanticColors.SuccessText,
                                valueWeight = FontWeight.Bold,
                                valueAlign = TextAlign.End
                            )
                            if (isProvidedPublicValue(comp.baseSalaryConditionsDisplay)) {
                                PublicDetailDivider()
                                PublicDetailTextBlock(
                                    label = "Điều kiện lương cơ bản",
                                    text = comp.baseSalaryConditionsDisplay,
                                    elevated = false
                                )
                            }
                        }

                        // (b) Thưởng & Phụ cấp
                        val providedAllowances = listOf(
                            PublicAllowanceItem(
                                title = "Thưởng chuyên cần",
                                amountDisplay = comp.attendanceBonusVndDisplay,
                                conditionDisplay = comp.attendanceBonusConditionsDisplay
                            ),
                            PublicAllowanceItem(
                                title = "Phụ cấp đời sống",
                                amountDisplay = comp.livingAllowanceVndDisplay,
                                conditionDisplay = comp.livingAllowanceConditionsDisplay
                            ),
                            PublicAllowanceItem(
                                title = "Phụ cấp thâm niên",
                                amountDisplay = comp.seniorityAllowanceVndDisplay,
                                conditionDisplay = comp.seniorityAllowanceConditionsDisplay
                            ),
                            PublicAllowanceItem(
                                title = "Phụ cấp độc hại / KHV",
                                amountDisplay = comp.eyesightAllowanceVndDisplay,
                                conditionDisplay = comp.eyesightAllowanceConditionsDisplay
                            )
                        ).filter { item ->
                            isProvidedPublicValue(item.amountDisplay) ||
                                isProvidedPublicValue(item.conditionDisplay)
                        }
                        val hasOtherAllowance = isProvidedPublicValue(comp.otherAllowanceTextDisplay)

                        PublicDetailSubGroup(title = "Thưởng & Phụ cấp") {
                            if (providedAllowances.isEmpty() && !hasOtherAllowance) {
                                Text(
                                    text = "Chưa có thông tin thưởng và phụ cấp bổ sung.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = SemanticColors.TextMuted
                                )
                            } else {
                                providedAllowances.forEachIndexed { index, allowance ->
                                    if (index > 0) PublicDetailDivider()
                                    PublicAllowanceRow(item = allowance)
                                }
                                if (hasOtherAllowance) {
                                    if (providedAllowances.isNotEmpty()) PublicDetailDivider()
                                    PublicDetailTextBlock(
                                        label = "Phụ cấp khác",
                                        text = comp.otherAllowanceTextDisplay,
                                        elevated = false
                                    )
                                }
                            }
                        }

                        // (c) Chính sách trả lương & Ứng lương
                        PublicDetailSubGroup(title = "Chính sách trả lương & Ứng lương") {
                            if (comp.salaryPaymentScheduleDisplay.length > 28) {
                                PublicDetailTextBlock(
                                    label = "Ngày trả lương",
                                    text = comp.salaryPaymentScheduleDisplay,
                                    elevated = false
                                )
                            } else {
                                PublicDetailKeyValueRow(
                                    label = "Ngày trả lương",
                                    value = comp.salaryPaymentScheduleDisplay,
                                    valueWeight = FontWeight.SemiBold,
                                    valueAlign = TextAlign.End
                                )
                            }

                            PublicDetailDivider()
                            PublicDetailStatusRow(
                                label = "Ứng lương",
                                statusText = if (detail.item.compensation.salaryAdvanceAvailable) "Có hỗ trợ" else "Không",
                                highlighted = detail.item.compensation.salaryAdvanceAvailable
                            )
                            if (detail.item.compensation.salaryAdvanceAvailable) {
                                if (isProvidedPublicValue(comp.salaryAdvanceAmountVndDisplay)) {
                                    PublicDetailDivider()
                                    PublicDetailKeyValueRow(
                                        label = "Mức ứng lương",
                                        value = comp.salaryAdvanceAmountVndDisplay,
                                        valueWeight = FontWeight.SemiBold,
                                        valueAlign = TextAlign.End
                                    )
                                }
                                if (isProvidedPublicValue(comp.salaryAdvanceScheduleDisplay)) {
                                    PublicDetailDivider()
                                    if (comp.salaryAdvanceScheduleDisplay.length > 28) {
                                        PublicDetailTextBlock(
                                            label = "Lịch ứng lương",
                                            text = comp.salaryAdvanceScheduleDisplay,
                                            elevated = false
                                        )
                                    } else {
                                        PublicDetailKeyValueRow(
                                            label = "Lịch ứng lương",
                                            value = comp.salaryAdvanceScheduleDisplay,
                                            valueAlign = TextAlign.End
                                        )
                                    }
                                }
                            }

                            PublicDetailDivider()
                            PublicDetailStatusRow(
                                label = "Lương tuần",
                                statusText = if (detail.item.compensation.weeklySalaryAvailable) "Có hỗ trợ" else "Không",
                                highlighted = detail.item.compensation.weeklySalaryAvailable
                            )
                            if (
                                detail.item.compensation.weeklySalaryAvailable &&
                                isProvidedPublicValue(comp.weeklySalaryPaymentScheduleDisplay)
                            ) {
                                PublicDetailDivider()
                                if (comp.weeklySalaryPaymentScheduleDisplay.length > 28) {
                                    PublicDetailTextBlock(
                                        label = "Lịch lương tuần",
                                        text = comp.weeklySalaryPaymentScheduleDisplay,
                                        elevated = false
                                    )
                                } else {
                                    PublicDetailKeyValueRow(
                                        label = "Lịch lương tuần",
                                        value = comp.weeklySalaryPaymentScheduleDisplay,
                                        valueAlign = TextAlign.End
                                    )
                                }
                            }
                        }

                        // (d) Đơn giá ca làm & Bảo hộ
                        val providedShiftRates = listOf(
                            "Ca ngày 8h" to comp.dayShift8hVndDisplay,
                            "Ca ngày 11h" to comp.dayShift11hVndDisplay,
                            "Ca đêm 8h" to comp.nightShift8hVndDisplay,
                            "Ca đêm 11h" to comp.nightShift11hVndDisplay,
                            "Chủ nhật ngày 11h" to comp.sundayDay11hVndDisplay,
                            "Chủ nhật đêm 11h" to comp.sundayNight11hVndDisplay,
                            "Ngày lễ ngày 11h" to comp.holidayDay11hVndDisplay,
                            "Ngày lễ đêm 11h" to comp.holidayNight11hVndDisplay
                        ).filter { (_, value) -> isProvidedPublicValue(value) }

                        PublicDetailSubGroup(title = "Đơn giá ca làm & Bảo hộ") {
                            if (providedShiftRates.isNotEmpty()) {
                                PublicDetailKeyValueList(
                                    rows = providedShiftRates,
                                    valueAlign = TextAlign.End,
                                    boldValues = true,
                                    labelWeight = 0.56f
                                )
                            } else {
                                Text(
                                    text = "Chưa cung cấp đơn giá chi tiết theo ca.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = SemanticColors.TextMuted
                                )
                            }

                            PublicDetailDivider()
                            PublicDetailStatusRow(
                                label = "Đồng phục / bảo hộ",
                                statusText = comp.ppeProvidedDisplay,
                                highlighted = detail.item.compensation.ppeProvided
                            )
                            if (
                                detail.item.compensation.ppeProvided &&
                                isProvidedPublicValue(comp.ppeDetailsDisplay)
                            ) {
                                PublicDetailDivider()
                                PublicDetailTextBlock(
                                    label = "Chi tiết bảo hộ",
                                    text = comp.ppeDetailsDisplay,
                                    elevated = false
                                )
                            }
                            if (isProvidedPublicValue(comp.otherBenefitsDisplay)) {
                                PublicDetailDivider()
                                PublicDetailTextBlock(
                                    label = "Phúc lợi khác",
                                    text = comp.otherBenefitsDisplay,
                                    elevated = false
                                )
                            }
                        }
                    }

                    // Level 2: Section 4 — Required Application Documents
                    PublicDetailSectionCard(title = "4. Hồ sơ ứng viên cần chuẩn bị") {
                        val checklist = listOf(
                            Triple("CCCD gốc & bản sao", docs.requireOriginalCccdAndCopy, docs.requireOriginalCccdAndCopyDisplay),
                            Triple("Sơ yếu lý lịch công chứng", docs.requireCertifiedResume, docs.requireCertifiedResumeDisplay),
                            Triple("Giấy khám sức khỏe (6 tháng)", docs.requireHealthCertificateWithin6Months, docs.requireHealthCertificateWithin6MonthsDisplay),
                            Triple("Ảnh 3x4", docs.requirePhoto3x4, docs.requirePhoto3x4Display),
                            Triple("Bằng cấp/chứng chỉ", docs.requireDegreeOrCertificate, docs.requireDegreeOrCertificateDisplay),
                            Triple("Sổ BHXH", docs.requireSocialInsuranceBook, docs.requireSocialInsuranceBookDisplay),
                            Triple("Giấy tờ khác", docs.requireOtherDocuments, docs.requireOtherDocumentsDisplay)
                        )
                        checklist.forEachIndexed { index, (label, required, display) ->
                            if (index > 0) PublicDetailDivider()
                            PublicDetailDocRow(label = label, required = required, value = display)
                        }
                        if (docs.requireOtherDocuments && isProvidedPublicValue(docs.otherDocumentsTextDisplay)) {
                            PublicDetailDivider()
                            PublicDetailTextBlock(
                                label = "Chi tiết giấy tờ khác",
                                text = docs.otherDocumentsTextDisplay
                            )
                        }
                    }

                    // Level 2: Related Jobs
                    if (detail.relatedItems.isNotEmpty()) {
                        PublicDetailSectionCard(
                            title = "Việc làm liên quan",
                            modifier = Modifier.testTag("public_job_detail_related_section")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                detail.relatedItems.forEach { related ->
                                    val relCard = remember(related) { PublicJobsContract.toCardViewModel(related) }
                                    Surface(
                                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                        color = SemanticColors.BackgroundLight,
                                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
                                            .clickable { onSelectRelatedSlug(relCard.publicSlug) }
                                            .testTag("public_job_related_card_${relCard.publicSlug}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = relCard.customerNameDisplay,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${relCard.industrialParkName} · ${relCard.provinceName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SemanticColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = relCard.baseSalaryAndIncomeDisplay,
                                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SemanticColors.SuccessText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = SemanticColors.TextMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SemanticColors.SurfaceBorder)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SemanticColors.SurfaceLight)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { onQuickApply(detail.item) },
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("public_job_detail_apply_button")
                    ) {
                        Text(
                            text = "Ứng tuyển nhanh",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickApplyDialog(
    target: QuickApplyTarget,
    service: PublicJobsPortalService,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var nameInput by remember(target.slug) { mutableStateOf("") }
    var phoneInput by remember(target.slug) { mutableStateOf("") }
    var nameError by remember(target.slug) { mutableStateOf<String?>(null) }
    var phoneError by remember(target.slug) { mutableStateOf<String?>(null) }
    var serverError by remember(target.slug) { mutableStateOf<String?>(null) }
    var serverErrorField by remember(target.slug) { mutableStateOf<String?>(null) }
    var submitting by remember(target.slug) { mutableStateOf(false) }
    var submitResult by remember(target.slug) { mutableStateOf<QuickApplySubmitResult?>(null) }

    // Retain the exact same idempotencyKey across retries/replays while (jobSlug, normalizedName, normalizedPhone) is unchanged.
    var idempotencyKey by remember(target.slug) { mutableStateOf(PublicJobsContract.newIdempotencyKey()) }
    var lastSubmittedFingerprint by remember(target.slug) {
        mutableStateOf<Triple<String, String, String>?>(null)
    }

    val handleInputChanged: (String, String) -> Unit = { nextName, nextPhone ->
        val normName = PublicJobsContract.normalizeApplicantName(nextName)
        val normPhone = PublicJobsContract.normalizeVietnamPhone(nextPhone)
        val last = lastSubmittedFingerprint
        if (last != null && (normName != last.second || normPhone != last.third)) {
            submitResult = null
        }
    }

    val submitApplication: () -> Unit = submit@{
        if (submitting) return@submit
        focusManager.clearFocus()
        keyboardController?.hide()

        nameError = null
        phoneError = null
        serverError = null
        serverErrorField = null

        val normalizedName = PublicJobsContract.normalizeApplicantName(nameInput)
        val normalizedPhone = PublicJobsContract.normalizeVietnamPhone(phoneInput)
        if (normalizedName == null) {
            nameError = "Họ và tên phải từ 2 đến 120 ký tự và không chứa ký tự điều khiển."
        }
        if (normalizedPhone == null) {
            phoneError = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678 hoặc +84912345678)."
        }
        if (normalizedName == null || normalizedPhone == null) return@submit

        val currentFingerprint = Triple(target.slug, normalizedName, normalizedPhone)
        val keyForRequest = if (
            lastSubmittedFingerprint != null &&
            lastSubmittedFingerprint != currentFingerprint
        ) {
            PublicJobsContract.newIdempotencyKey().also { idempotencyKey = it }
        } else {
            idempotencyKey
        }
        lastSubmittedFingerprint = currentFingerprint

        submitting = true
        scope.launch {
            try {
                submitResult = service.submitQuickApply(
                    slug = target.slug,
                    applicantName = normalizedName,
                    applicantPhone = normalizedPhone,
                    idempotencyKey = keyForRequest
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: PublicJobsApiException) {
                serverError = e.message
                serverErrorField = e.field
            } catch (_: Exception) {
                serverError = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
            } finally {
                submitting = false
            }
        }
    }

    PublicPortalDialogContainer(
        onDismissRequest = { if (!submitting) onDismiss() },
        dismissOnBackPress = !submitting,
        dismissOnClickOutside = !submitting,
        surfaceTestTag = "quick_apply_dialog"
    ) {
        PublicDialogHeader(
            title = "Ứng tuyển nhanh",
            subtitle = "${target.customerName} · ${target.locationDisplay}",
            closeEnabled = !submitting,
            onClose = onDismiss
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { updated ->
                    nameInput = updated
                    nameError = null
                    if (serverErrorField == "applicant_name") {
                        serverError = null
                        serverErrorField = null
                    }
                    handleInputChanged(updated, phoneInput)
                },
                label = { Text("Họ và tên") },
                placeholder = { Text("VD: Nguyễn Văn A") },
                isError = nameError != null || serverErrorField == "applicant_name",
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !submitting,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_name_input")
            )

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { updated ->
                    phoneInput = updated
                    phoneError = null
                    if (serverErrorField == "applicant_phone") {
                        serverError = null
                        serverErrorField = null
                    }
                    handleInputChanged(nameInput, updated)
                },
                label = { Text("Số điện thoại") },
                placeholder = { Text("VD: 0912345678") },
                isError = phoneError != null || serverErrorField == "applicant_phone",
                supportingText = phoneError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !submitting,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submitApplication() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_phone_input")
            )

            if (!serverError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_apply_error_box")
                ) {
                    Text(
                        text = serverError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            submitResult?.let { result ->
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    color = SemanticColors.SuccessBg,
                    border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {}
                        .testTag("quick_apply_success_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SemanticColors.SuccessText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Đã tiếp nhận hồ sơ ứng tuyển",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.SuccessText
                            )
                        }
                        Text(
                            text = "Mã hồ sơ: ${result.applicationId}",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = SemanticColors.SuccessText
                        )
                        if (result.idempotentReplay) {
                            Text(
                                text = "Đã ghi nhận trước đó (không tạo trùng đơn)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.SuccessText
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !submitting,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("quick_apply_close_button")
            ) {
                Text("Đóng", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = submitApplication,
                enabled = !submitting,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1.3f)
                    .height(42.dp)
                    .testTag("quick_apply_submit_button")
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đang gửi…", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("Gửi ứng tuyển", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Edge-to-edge safe dialog wrapper for targetSdk 36 + enableEdgeToEdge():
 * constrains the card strictly inside WindowInsets.safeDrawing (status bar, navigation bar,
 * display cutout, and IME) with comfortable outer margin so pinned bottom CTAs are never clipped.
 */
@Composable
private fun PublicPortalDialogContainer(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    surfaceTestTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (dismissOnClickOutside) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(onDismissRequest) {
                            detectTapGestures(onTap = { onDismissRequest() })
                        }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
                    color = SemanticColors.SurfaceLight,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag(surfaceTestTag)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicDialogHeader(
    title: String,
    subtitle: String? = null,
    closeEnabled: Boolean = true,
    closeButtonTestTag: String? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onClose,
            enabled = closeEnabled,
            modifier = Modifier
                .size(34.dp)
                .then(if (closeButtonTestTag != null) Modifier.testTag(closeButtonTestTag) else Modifier)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Đóng",
                tint = SemanticColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobHeroCard(
    general: PublicJobDetailGeneralViewModel,
    comp: RecruitmentPostDetailCompensationViewModel,
    laborTypes: List<RecruitmentPostLaborTypeSummary>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusCard)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Location badge + labor type / headcount summary
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SemanticColors.InfoBg,
                border = BorderStroke(1.dp, SemanticColors.InfoBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = SemanticColors.InfoText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${general.industrialParkName} · ${general.provinceName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.InfoText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isProvidedPublicValue(general.expectedHeadcountDisplay)) {
                PublicCardBadgePill(
                    text = "SL: ${general.expectedHeadcountDisplay}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    bold = true
                )
            }

            if (laborTypes.isNotEmpty()) {
                laborTypes.forEach { labor ->
                    PublicCardBadgePill(
                        text = labor.displayName,
                        containerColor = SemanticColors.SurfaceSubtle,
                        contentColor = SemanticColors.TextPrimary
                    )
                }
            } else if (isProvidedPublicValue(general.laborTypesDisplay)) {
                PublicCardBadgePill(
                    text = general.laborTypesDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextPrimary
                )
            }

            if (isProvidedPublicValue(general.shiftPatternDisplay)) {
                PublicCardBadgePill(
                    text = general.shiftPatternDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary
                )
            }
        }

        // Prominent side-by-side Thu nhập & Lương cơ bản mini KPI tiles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PublicHeroMetricTile(
                label = "Thu nhập dự kiến",
                value = comp.incomeRangeDisplay,
                containerColor = SemanticColors.SuccessBg.copy(alpha = 0.65f),
                borderColor = SemanticColors.SuccessBorder.copy(alpha = 0.75f),
                labelColor = SemanticColors.SuccessText,
                valueColor = SemanticColors.SuccessText,
                icon = Icons.Default.Payments,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            PublicHeroMetricTile(
                label = "Lương cơ bản",
                value = comp.baseSalaryVndDisplay,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                labelColor = MaterialTheme.colorScheme.primary,
                valueColor = SemanticColors.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun PublicHeroMetricTile(
    label: String,
    value: String,
    containerColor: Color,
    borderColor: Color,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabularNums().copy(lineHeight = 20.sp),
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun PublicDetailSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusCard)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.75f))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun PublicDetailSubGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .hrpMutedTile(
                cornerRadius = HrpDesignTokens.RadiusMD,
                containerColor = SemanticColors.BackgroundLight
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        content()
    }
}

@Composable
private fun PublicDetailStatPillsRow(
    stats: List<Pair<String, String>>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        stats.forEach { (label, value) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .hrpMutedTile(
                        cornerRadius = HrpDesignTokens.RadiusMD,
                        containerColor = SemanticColors.SurfaceSubtle.copy(alpha = 0.75f)
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = SemanticColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PublicDetailKeyValueList(
    rows: List<Pair<String, String>>,
    valueAlign: TextAlign = TextAlign.Start,
    boldValues: Boolean = false,
    labelWeight: Float = 0.42f
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) PublicDetailDivider()
            PublicDetailKeyValueRow(
                label = label,
                value = value,
                valueWeight = if (boldValues) FontWeight.SemiBold else FontWeight.Medium,
                valueAlign = valueAlign,
                labelWeight = labelWeight
            )
        }
    }
}

@Composable
private fun PublicDetailKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = SemanticColors.TextPrimary,
    valueWeight: FontWeight = FontWeight.Medium,
    valueAlign: TextAlign = TextAlign.Start,
    labelWeight: Float = 0.42f
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Normal,
                lineHeight = 19.sp
            ),
            color = SemanticColors.TextSecondary,
            modifier = Modifier.weight(labelWeight)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabularNums().copy(lineHeight = 20.sp),
            fontWeight = valueWeight,
            color = valueColor,
            textAlign = valueAlign,
            modifier = Modifier.weight(1f - labelWeight)
        )
    }
}

@Composable
private fun PublicDetailStatusRow(
    label: String,
    statusText: String,
    highlighted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Normal,
                lineHeight = 19.sp
            ),
            color = SemanticColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        HrpStatusBadge(
            text = statusText,
            containerColor = if (highlighted) SemanticColors.SuccessBg else SemanticColors.SurfaceSubtle,
            contentColor = if (highlighted) SemanticColors.SuccessText else SemanticColors.TextMuted,
            borderColor = if (highlighted) SemanticColors.SuccessBorder else SemanticColors.SurfaceBorder
        )
    }
}

@Composable
private fun PublicDetailTextBlock(
    label: String,
    text: String,
    elevated: Boolean = true
) {
    val blockModifier = if (elevated) {
        Modifier
            .fillMaxWidth()
            .hrpMutedTile(
                cornerRadius = HrpDesignTokens.RadiusMD,
                containerColor = SemanticColors.BackgroundLight
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    }
    Column(
        modifier = blockModifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextSecondary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.tabularNums().copy(lineHeight = 21.sp),
            color = SemanticColors.TextPrimary
        )
    }
}

private data class PublicAllowanceItem(
    val title: String,
    val amountDisplay: String,
    val conditionDisplay: String
)

@Composable
private fun PublicAllowanceRow(item: PublicAllowanceItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Normal,
                    lineHeight = 19.sp
                ),
                color = SemanticColors.TextSecondary,
                modifier = Modifier.weight(0.48f)
            )
            if (isProvidedPublicValue(item.amountDisplay)) {
                Text(
                    text = item.amountDisplay,
                    style = MaterialTheme.typography.bodyMedium.tabularNums().copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.52f)
                )
            }
        }
        if (isProvidedPublicValue(item.conditionDisplay)) {
            Text(
                text = item.conditionDisplay,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = SemanticColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PublicDetailDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = SemanticColors.SurfaceBorder.copy(alpha = 0.75f)
    )
}

@Composable
private fun PublicDetailDocRow(
    label: String,
    required: Boolean,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        HrpStatusBadge(
            text = value,
            containerColor = if (required) SemanticColors.SuccessBg else SemanticColors.SurfaceSubtle,
            contentColor = if (required) SemanticColors.SuccessText else SemanticColors.TextMuted,
            borderColor = if (required) SemanticColors.SuccessBorder else SemanticColors.SurfaceBorder
        )
    }
}

private fun PublicJobsQuery.hasActiveFilters(): Boolean =
    !q.isNullOrBlank() ||
        !provinceCode.isNullOrBlank() ||
        !industrialParkCode.isNullOrBlank() ||
        !laborTypeKey.isNullOrBlank() ||
        !shiftPattern.isNullOrBlank() ||
        !genderRequirement.isNullOrBlank() ||
        salaryAdvanceAvailable

private fun PublicJobsQuery.activeDialogFilterCount(): Int {
    var count = 0
    if (!provinceCode.isNullOrBlank()) count++
    if (!industrialParkCode.isNullOrBlank()) count++
    if (!laborTypeKey.isNullOrBlank()) count++
    if (!shiftPattern.isNullOrBlank()) count++
    if (!genderRequirement.isNullOrBlank()) count++
    if (salaryAdvanceAvailable) count++
    return count
}

private fun isProvidedPublicValue(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    return trimmed.isNotEmpty() &&
        trimmed != RecruitmentPostContract.UNPROVIDED_LABEL &&
        trimmed != "Chưa cập nhật"
}
