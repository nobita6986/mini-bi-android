package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WorkOutline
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.HrpCompanyProfileData
import com.example.data.PublicJobCardViewModel
import com.example.data.PublicJobDetailResult
import com.example.data.PublicJobsApiException
import com.example.data.PublicJobsContract
import com.example.data.PublicJobsFacets
import com.example.data.PublicJobsListResult
import com.example.data.PublicJobsPortalService
import com.example.data.PublicJobsQuery
import com.example.data.QuickApplySubmitResult
import com.example.data.RecruitmentPostContract
import com.example.ui.components.HrpCompactFilterChip
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFilterChipItem
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpShellBottomBar
import com.example.ui.components.HrpShellNavItem
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpTopBarBrandIdentity
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.components.hrpPressableScale
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PublicPreLoginDestination(val route: String, val label: String) {
    JOBS("jobs", "Việc làm"),
    ABOUT("about", "Giới thiệu"),
    CONTACT("contact", "Liên hệ"),
    LOGIN("login", "Đăng nhập")
}

private data class QuickApplyTarget(
    val slug: String,
    val customerName: String,
    val locationDisplay: String
)

private fun PublicPreLoginDestination.toNavItem(): HrpShellNavItem<PublicPreLoginDestination> = when (this) {
    PublicPreLoginDestination.JOBS -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Work,
        unselectedIcon = Icons.Outlined.WorkOutline
    )
    PublicPreLoginDestination.ABOUT -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Info,
        unselectedIcon = Icons.Outlined.Info
    )
    PublicPreLoginDestination.CONTACT -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Phone,
        unselectedIcon = Icons.Outlined.Phone
    )
    PublicPreLoginDestination.LOGIN -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.AutoMirrored.Filled.Login,
        unselectedIcon = Icons.AutoMirrored.Outlined.Login
    )
}

@Composable
fun PublicJobsPortalPreLoginScreen(
    service: PublicJobsPortalService,
    brandBadgeLabel: String = "BI",
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    var activeDestination by rememberSaveable { mutableStateOf(PublicPreLoginDestination.JOBS) }
    val navItems = remember { PublicPreLoginDestination.entries.map { it.toNavItem() } }

    BackHandler(enabled = activeDestination != PublicPreLoginDestination.JOBS) {
        activeDestination = PublicPreLoginDestination.JOBS
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HrpTopBarBrandIdentity(
                            subtitle = "Sàn Việc Làm Miền Bắc",
                            brandBadgeLabel = brandBadgeLabel,
                            modifier = Modifier.weight(1f),
                            logoTestTag = "prelogin_topbar_brand_logo",
                            badgeTestTag = "prelogin_topbar_brand_badge",
                            subtitleTestTag = "prelogin_topbar_subtitle"
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)
                }
            }
        },
        bottomBar = {
            HrpShellBottomBar(
                items = navItems,
                selectedId = activeDestination,
                onSelect = { destination ->
                    if (destination == PublicPreLoginDestination.LOGIN) {
                        onOpenLogin()
                    } else {
                        activeDestination = destination
                    }
                },
                hapticFeedback = hapticFeedback,
                itemTestTagPrefix = "prelogin_bottom_nav_",
                labelTestTagPrefix = "prelogin_bottom_nav_label_"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            when (activeDestination) {
                PublicPreLoginDestination.JOBS -> PublicJobsPortalContent(service = service)
                PublicPreLoginDestination.ABOUT -> PublicAboutScreen()
                PublicPreLoginDestination.CONTACT -> PublicContactScreen()
                PublicPreLoginDestination.LOGIN -> PublicJobsPortalContent(service = service)
            }
        }
    }
}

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
            color = SemanticColors.SurfaceLight,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp)
                .testTag("public_jobs_filter_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bộ lọc tìm kiếm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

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
                        Text("Đặt lại")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("public_jobs_filter_cancel")
                    ) {
                        Text("Hủy")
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
                        Text("Áp dụng", fontWeight = FontWeight.Bold)
                    }
                }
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
    onQuickApply: (com.example.data.PublicJobItem) -> Unit,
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
            color = SemanticColors.SurfaceLight,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 8.dp)
                .testTag("public_job_detail_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = detailViewModel?.general?.customerNameDisplay ?: "Chi tiết việc làm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("public_job_detail_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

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
                                .verticalScroll(scrollState)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.SuccessBg.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, SemanticColors.SuccessLight.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Thu nhập: ${comp.incomeRangeDisplay} · LCB: ${comp.baseSalaryVndDisplay}",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.SuccessText
                                    )
                                    Text(
                                        text = "${g.industrialParkName}, ${g.provinceName} · ${g.laborTypesDisplay} · SL: ${g.expectedHeadcountDisplay}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = SemanticColors.TextSecondary
                                    )
                                }
                            }

                            PublicDetailSectionCard(title = "1. Thông tin chung") {
                                PublicDetailPairRow("Khách hàng", g.customerNameDisplay, "Khu vực", "${g.industrialParkName}, ${g.provinceName}")
                                PublicDetailPairRow("Hình thức", g.laborTypesDisplay, "Số lượng", g.expectedHeadcountDisplay)
                                PublicDetailMetaRow("Công việc", g.jobDescriptionDisplay)
                                PublicDetailPairRow("Môi trường", g.environmentTypesDisplay, "Tư thế", g.workPosturesDisplay)
                                PublicDetailPairRow("Ca làm", g.shiftPatternDisplay, "Chi tiết ca", g.shiftDetailsDisplay)
                                if (isProvidedPublicValue(g.manufacturingIndustryDisplay) || isProvidedPublicValue(g.investmentOriginDisplay)) {
                                    PublicDetailPairRow("Ngành nghề", g.manufacturingIndustryDisplay, "Vốn đầu tư", g.investmentOriginDisplay)
                                }
                                if (isProvidedPublicValue(g.supplyScheduleTextDisplay)) {
                                    PublicDetailMetaRow("Lịch cung ứng", g.supplyScheduleTextDisplay)
                                }
                            }

                            PublicDetailSectionCard(title = "2. Yêu cầu ứng viên") {
                                PublicDetailPairRow("Độ tuổi", c.ageRangeDisplay, "Giới tính", c.genderDisplay)
                                PublicDetailPairRow("Học vấn", c.minimumEducationDisplay, "Kinh nghiệm", c.experienceRequiredDisplay)
                                if (isProvidedPublicValue(c.experienceDetailsDisplay)) {
                                    PublicDetailMetaRow("Chi tiết kinh nghiệm", c.experienceDetailsDisplay)
                                }
                                PublicDetailPairRow("Nhận NLĐ cũ", c.acceptsFormerWorkersDisplay, "Kiểm tra đầu vào", c.entryTestFormatDisplay)
                                if (isProvidedPublicValue(c.otherRequirementsDisplay)) {
                                    PublicDetailMetaRow("Yêu cầu khác", c.otherRequirementsDisplay)
                                }
                            }

                            PublicDetailSectionCard(title = "3. Lương, thưởng và phúc lợi") {
                                PublicDetailPairRow("Lương cơ bản", comp.baseSalaryVndDisplay, "Thu nhập dự kiến", comp.incomeRangeDisplay)
                                val optionalCompRows = listOf(
                                    "Điều kiện lương cơ bản" to comp.baseSalaryConditionsDisplay,
                                    "Thưởng chuyên cần" to comp.attendanceBonusVndDisplay,
                                    "Điều kiện chuyên cần" to comp.attendanceBonusConditionsDisplay,
                                    "Phụ cấp đời sống" to comp.livingAllowanceVndDisplay,
                                    "Điều kiện PC đời sống" to comp.livingAllowanceConditionsDisplay,
                                    "Phụ cấp thâm niên" to comp.seniorityAllowanceVndDisplay,
                                    "Điều kiện PC thâm niên" to comp.seniorityAllowanceConditionsDisplay,
                                    "Phụ cấp độc hại/KHV" to comp.eyesightAllowanceVndDisplay,
                                    "Điều kiện PC độc hại/KHV" to comp.eyesightAllowanceConditionsDisplay,
                                    "Phụ cấp khác" to comp.otherAllowanceTextDisplay
                                )
                                optionalCompRows.forEach { (label, value) ->
                                    if (isProvidedPublicValue(value)) {
                                        PublicDetailMetaRow(label, value)
                                    }
                                }
                                PublicDetailPairRow("Ngày trả lương", comp.salaryPaymentScheduleDisplay, "Ứng lương", comp.salaryAdvanceAvailableDisplay)
                                if (isProvidedPublicValue(comp.salaryAdvanceAmountVndDisplay) || isProvidedPublicValue(comp.salaryAdvanceScheduleDisplay)) {
                                    PublicDetailPairRow("Mức ứng lương", comp.salaryAdvanceAmountVndDisplay, "Lịch ứng lương", comp.salaryAdvanceScheduleDisplay)
                                }
                                PublicDetailPairRow("Lương tuần", comp.weeklySalaryAvailableDisplay, "Lịch lương tuần", comp.weeklySalaryPaymentScheduleDisplay)
                                PublicDetailPairRow("Ca ngày 8h", comp.dayShift8hVndDisplay, "Ca ngày 11h", comp.dayShift11hVndDisplay)
                                PublicDetailPairRow("Ca đêm 8h", comp.nightShift8hVndDisplay, "Ca đêm 11h", comp.nightShift11hVndDisplay)
                                PublicDetailPairRow("Chủ nhật ngày 11h", comp.sundayDay11hVndDisplay, "Chủ nhật đêm 11h", comp.sundayNight11hVndDisplay)
                                PublicDetailPairRow("Ngày lễ ngày 11h", comp.holidayDay11hVndDisplay, "Ngày lễ đêm 11h", comp.holidayNight11hVndDisplay)
                                PublicDetailPairRow("Đồng phục/bảo hộ", comp.ppeProvidedDisplay, "Chi tiết bảo hộ", comp.ppeDetailsDisplay)
                                if (isProvidedPublicValue(comp.otherBenefitsDisplay)) {
                                    PublicDetailMetaRow("Phúc lợi khác", comp.otherBenefitsDisplay)
                                }
                            }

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
                                checklist.forEach { (label, required, display) ->
                                    PublicDetailDocRow(label = label, required = required, value = display)
                                }
                                if (docs.requireOtherDocuments && isProvidedPublicValue(docs.otherDocumentsTextDisplay)) {
                                    PublicDetailMetaRow("Chi tiết giấy tờ khác", docs.otherDocumentsTextDisplay)
                                }
                            }

                            if (detail.relatedItems.isNotEmpty()) {
                                PublicDetailSectionCard(
                                    title = "Việc làm liên quan",
                                    modifier = Modifier.testTag("public_job_detail_related_section")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        detail.relatedItems.forEach { related ->
                                            val relCard = remember(related) { PublicJobsContract.toCardViewModel(related) }
                                            Surface(
                                                shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                                                color = SemanticColors.SurfaceLight,
                                                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(HrpDesignTokens.RadiusXS))
                                                    .clickable { onSelectRelatedSlug(relCard.publicSlug) }
                                                    .testTag("public_job_related_card_${relCard.publicSlug}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = relCard.customerNameDisplay,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${relCard.industrialParkName} · ${relCard.provinceName}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = SemanticColors.TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = relCard.baseSalaryAndIncomeDisplay,
                                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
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
                                                        modifier = Modifier.size(18.dp)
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
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Button(
                                onClick = { onQuickApply(detail.item) },
                                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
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

    Dialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !submitting,
            dismissOnClickOutside = !submitting
        )
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
            color = SemanticColors.SurfaceLight,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp)
                .testTag("quick_apply_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ứng tuyển nhanh",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = "${target.customerName} · ${target.locationDisplay}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !submitting,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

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
                        Text("Đóng")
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
                            Text("Đang gửi…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Gửi ứng tuyển", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PublicAboutScreen(modifier: Modifier = Modifier) {
    val profile = HrpCompanyProfileData.profile

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SemanticColors.BackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("public_about_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticColors.SurfaceLight,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier.size(48.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hrpartner_logo),
                        contentDescription = profile.brandName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.legalName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = profile.englishName,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HrpStatusBadge(
                    text = "MST: ${profile.taxCode}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
            }
        }

        profile.aboutSections.forEach { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PublicSectionHeading(title = section.title)
                section.paragraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PublicSectionHeading(title = "Lĩnh vực hoạt động & Dịch vụ")
            profile.services.forEachIndexed { idx, serviceName ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = HrpDesignTokens.RadiusXS)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = serviceName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun PublicContactScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val profile = HrpCompanyProfileData.profile

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SemanticColors.BackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("public_contact_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PublicSectionHeading(title = profile.legalName)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "MST: ${profile.taxCode}",
                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp)
                )
                Text(
                    text = profile.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SemanticColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PublicSectionHeading(title = "Kênh liên hệ trực tiếp")

            profile.hotlines.forEach { hotline ->
                PublicContactActionRow(
                    icon = Icons.Default.Phone,
                    label = "Hotline",
                    value = hotline.display,
                    testTag = "public_contact_hotline_${hotline.digits}",
                    onClick = { launchExternalIntent(context, Intent.ACTION_DIAL, hotline.telUri) }
                )
            }

            PublicContactActionRow(
                icon = Icons.Default.Email,
                label = "Email",
                value = profile.email,
                testTag = "public_contact_email",
                onClick = { launchExternalIntent(context, Intent.ACTION_SENDTO, profile.emailMailtoUri) }
            )

            PublicContactActionRow(
                icon = Icons.Default.Language,
                label = "Website",
                value = profile.website,
                testTag = "public_contact_website",
                onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, profile.website) }
            )

            PublicContactActionRow(
                icon = Icons.Default.Map,
                label = "Bản đồ Google Maps",
                value = "Mở chỉ đường tới văn phòng HRP Việt Nam",
                testTag = "public_contact_map",
                onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, profile.mapExternalUrl) }
            )
        }
    }
}

@Composable
private fun PublicContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticColors.TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SemanticColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PublicSectionHeading(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun PublicDetailSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PublicSectionHeading(title = title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

@Composable
private fun PublicDetailPairRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        PublicLabelValueText(
            label = leftLabel,
            value = leftValue,
            maxLines = 2,
            modifier = Modifier.weight(1f)
        )
        PublicLabelValueText(
            label = rightLabel,
            value = rightValue,
            maxLines = 2,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PublicDetailMetaRow(
    label: String,
    value: String
) {
    PublicLabelValueText(
        label = label,
        value = value,
        maxLines = Int.MAX_VALUE,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PublicLabelValueText(
    label: String,
    value: String,
    maxLines: Int,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = SemanticColors.TextMuted)) {
                append("$label: ")
            }
            withStyle(SpanStyle(color = SemanticColors.TextPrimary, fontWeight = FontWeight.Medium)) {
                append(value)
            }
        },
        style = MaterialTheme.typography.labelSmall.tabularNums(),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun PublicDetailDocRow(
    label: String,
    required: Boolean,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        HrpStatusBadge(
            text = value,
            containerColor = if (required) SemanticColors.SuccessBg else SemanticColors.SurfaceLight,
            contentColor = if (required) SemanticColors.SuccessText else SemanticColors.TextMuted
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

private fun launchExternalIntent(context: Context, action: String, uriString: String) {
    runCatching {
        val intent = Intent(action, Uri.parse(uriString))
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
