package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppActor
import com.example.data.PartnerAccountSubScreen
import com.example.data.PartnerFooterTab
import com.example.data.PartnerPortalContract
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFloatingBannerOverlay
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpShellBottomBar
import com.example.ui.components.HrpShellDrawerSheet
import com.example.ui.components.HrpShellNavItem
import com.example.ui.components.HrpShellTopBar
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MiniBiThemes
import com.example.ui.theme.SemanticColors
import kotlinx.coroutines.launch

@Composable
fun PartnerPortalRootScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    brandBadgeLabel: String = "BI",
    publicJobsContent: (@Composable () -> Unit)? = null,
    onLogout: () -> Unit
) {
    val partner = actor.partnerAccount
    val themeId by viewModel.themeId.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val bannerIsError by viewModel.statusBannerIsError.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val allowedTabs = remember(actor.appUserId, partner?.partnerKind) {
        PartnerPortalContract.resolvePartnerFooterTabs(actor)
    }
    val defaultLandingTab = remember(actor.appUserId, partner?.partnerKind, publicJobsContent != null) {
        PartnerPortalContract.resolveDefaultPartnerLandingTab(
            actor = actor,
            publicJobsAvailable = publicJobsContent != null
        )
    }
    var selectedTab by rememberSaveable(actor.appUserId) {
        mutableStateOf(defaultLandingTab)
    }
    val activeTab = if (selectedTab in allowedTabs) {
        selectedTab
    } else {
        defaultLandingTab.takeIf { it in allowedTabs }
            ?: allowedTabs.firstOrNull()
            ?: PartnerFooterTab.ACCOUNT
    }
    LaunchedEffect(allowedTabs, selectedTab, defaultLandingTab) {
        if (allowedTabs.isNotEmpty() && selectedTab !in allowedTabs) {
            selectedTab = defaultLandingTab.takeIf { it in allowedTabs } ?: allowedTabs.first()
        }
    }

    var accountSubScreen by rememberSaveable(actor.appUserId) {
        mutableStateOf(PartnerAccountSubScreen.HUB)
    }
    var themeMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(
        enabled = activeTab == PartnerFooterTab.ACCOUNT && accountSubScreen != PartnerAccountSubScreen.HUB
    ) {
        accountSubScreen = PartnerAccountSubScreen.HUB
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val navItems = remember(allowedTabs) {
        allowedTabs.map { tab -> tab.toNavItem() }
    }
    val drawerItems = remember(navItems) {
        listOfNotNull(navItems.find { it.id == PartnerFooterTab.PUBLIC_JOBS }) +
            navItems.filter { it.id != PartnerFooterTab.PUBLIC_JOBS }
    }
    val kindLabel = resolvePartnerKindLabel(actor)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HrpShellDrawerSheet(
                displayName = actor.displayName,
                brandBadgeLabel = brandBadgeLabel,
                brandSubtitle = "Cổng thông tin đối tác HRP",
                identifierLine = partner?.partnerCode?.takeIf { it.isNotBlank() },
                statusBadgeText = kindLabel,
                items = drawerItems,
                selectedId = activeTab,
                themeId = themeId,
                onSelectItem = { tab ->
                    selectedTab = tab
                    accountSubScreen = PartnerAccountSubScreen.HUB
                    scope.launch { drawerState.close() }
                },
                onSelectTheme = { viewModel.setTheme(it) },
                onLogout = {
                    scope.launch { drawerState.close() }
                    onLogout()
                },
                hapticFeedback = hapticFeedback,
                drawerBadgeTestTag = "partner_drawer_brand_badge",
                drawerItemTestTagPrefix = "partner_drawer_item_",
                logoutTestTag = "partner_drawer_logout_button"
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                HrpShellTopBar(
                    displayName = actor.displayName,
                    brandBadgeLabel = brandBadgeLabel,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    hapticFeedback = hapticFeedback,
                    menuButtonTestTag = "partner_open_drawer_menu_button",
                    logoTestTag = "partner_topbar_brand_logo",
                    badgeTestTag = "partner_topbar_brand_badge",
                    subtitleTestTag = "partner_topbar_user_fullname",
                    trailingActions = {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = {
                                    HrpHaptics.tick(hapticFeedback)
                                    themeMenuExpanded = true
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                        CircleShape
                                    )
                                    .testTag("partner_topbar_theme_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Chọn bảng màu",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = themeMenuExpanded,
                                onDismissRequest = { themeMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                modifier = Modifier.testTag("partner_theme_picker_menu")
                            ) {
                                Text(
                                    text = "CHỌN BẢNG MÀU",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                                MiniBiThemes.forEach { themePalette ->
                                    val isSelected = themePalette.id == themeId
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = themePalette.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    SemanticColors.TextPrimary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(themePalette.lightPrimary)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier.border(
                                                                1.5.dp,
                                                                MaterialTheme.colorScheme.onSurface,
                                                                CircleShape
                                                            )
                                                        } else {
                                                            Modifier.border(
                                                                1.dp,
                                                                SemanticColors.SurfaceBorder,
                                                                CircleShape
                                                            )
                                                        }
                                                    )
                                            )
                                        },
                                        trailingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            HrpHaptics.tick(hapticFeedback)
                                            viewModel.setTheme(themePalette.id)
                                            themeMenuExpanded = false
                                        },
                                        modifier = Modifier
                                            .then(
                                                if (isSelected) {
                                                    Modifier.background(
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("partner_topbar_theme_option_${themePalette.id}")
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (navItems.isNotEmpty()) {
                    HrpShellBottomBar(
                        items = navItems,
                        selectedId = activeTab,
                        onSelect = { tab ->
                            if (tab == activeTab && tab == PartnerFooterTab.ACCOUNT) {
                                accountSubScreen = PartnerAccountSubScreen.HUB
                            } else {
                                selectedTab = tab
                                if (tab != PartnerFooterTab.ACCOUNT) {
                                    accountSubScreen = PartnerAccountSubScreen.HUB
                                }
                            }
                        },
                        hapticFeedback = hapticFeedback,
                        itemTestTagPrefix = "partner_bottom_nav_",
                        labelTestTagPrefix = "partner_bottom_nav_label_"
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("partner_screen_content_layer")
                ) {
                    when (activeTab) {
                        PartnerFooterTab.OVERVIEW -> PartnerRecruitmentScreen(viewModel = viewModel)
                        PartnerFooterTab.WORKERS -> PartnerWorkersScreen(viewModel = viewModel)
                        PartnerFooterTab.FINANCE -> PartnerFeaturePlaceholderScreen(
                            testTag = "partner_finance_placeholder",
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "Tài chính & Công nợ",
                            description = "Tài chính & Công nợ — Tính năng theo dõi công nợ dành cho Vendor đang được phát triển và sẽ mở khi backend sẵn sàng."
                        )
                        PartnerFooterTab.PUBLIC_JOBS -> {
                            if (publicJobsContent != null) {
                                publicJobsContent()
                            } else {
                                PartnerFeaturePlaceholderScreen(
                                    testTag = "partner_public_jobs_placeholder",
                                    icon = Icons.Outlined.Campaign,
                                    title = "Việc đang tuyển công khai",
                                    description = "Danh sách tin tuyển dụng công khai đang được hoàn thiện và sẽ hiển thị trực tiếp tại đây."
                                )
                            }
                        }
                        PartnerFooterTab.ACCOUNT -> when (accountSubScreen) {
                            PartnerAccountSubScreen.HUB -> PartnerAccountHubScreen(
                                actor = actor,
                                kindLabel = kindLabel,
                                onNavigate = { target -> accountSubScreen = target },
                                onLogout = onLogout
                            )
                            PartnerAccountSubScreen.PROFILE -> PartnerAccountSubScreenScaffold(
                                title = "Hồ sơ cá nhân",
                                onBack = { accountSubScreen = PartnerAccountSubScreen.HUB }
                            ) {
                                PartnerProfileScreen(viewModel = viewModel)
                            }
                            PartnerAccountSubScreen.CHANGE_PASSWORD -> PartnerAccountSubScreenScaffold(
                                title = "Đổi mật khẩu",
                                onBack = { accountSubScreen = PartnerAccountSubScreen.HUB }
                            ) {
                                PartnerChangePasswordScreen(viewModel = viewModel)
                            }
                        }
                    }
                }

                HrpFloatingBannerOverlay(
                    bannerMessage = bannerMessage,
                    bannerIsError = bannerIsError,
                    onDismiss = { viewModel.clearBanner() }
                )
            }
        }
    }
}

private fun PartnerFooterTab.toNavItem(): HrpShellNavItem<PartnerFooterTab> = when (this) {
    PartnerFooterTab.OVERVIEW -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Analytics,
        unselectedIcon = Icons.Outlined.Analytics
    )
    PartnerFooterTab.WORKERS -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Groups,
        unselectedIcon = Icons.Outlined.Groups
    )
    PartnerFooterTab.FINANCE -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    )
    PartnerFooterTab.PUBLIC_JOBS -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Campaign,
        unselectedIcon = Icons.Outlined.Campaign
    )
    PartnerFooterTab.ACCOUNT -> HrpShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Default.Badge,
        unselectedIcon = Icons.Outlined.Badge
    )
}

private fun resolvePartnerKindLabel(actor: AppActor): String = when {
    actor.isVendor -> "Vendor"
    actor.isCollaborator -> "CTV"
    else -> "Đối tác"
}

@Composable
private fun PartnerFeaturePlaceholderScreen(
    testTag: String,
    icon: ImageVector,
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(24.dp)
                .testTag(testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PartnerAccountSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_subscreen_bar")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("partner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = SemanticColors.TextPrimary
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            content()
        }
    }
}

@Composable
private fun PartnerAccountHubScreen(
    actor: AppActor,
    kindLabel: String,
    onNavigate: (PartnerAccountSubScreen) -> Unit,
    onLogout: () -> Unit
) {
    val partner = actor.partnerAccount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("partner_account_hub"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HrpInitialsAvatar(
                    fullName = actor.displayName,
                    size = 48.dp,
                    cornerRadius = 14.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = actor.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HrpStatusBadge(
                            text = kindLabel,
                            containerColor = SemanticColors.InfoBg,
                            contentColor = SemanticColors.InfoText
                        )
                        if (!partner?.partnerCode.isNullOrBlank()) {
                            Text(
                                text = partner!!.partnerCode,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMono,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (partner?.mustChangePassword == true) {
            Surface(
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                color = SemanticColors.WarningBg,
                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
                    .clickable { onNavigate(PartnerAccountSubScreen.CHANGE_PASSWORD) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = SemanticColors.WarningText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Bạn đang dùng mật khẩu mặc định. Bấm vào đây để đổi mật khẩu mới.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.WarningText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        PartnerMenuCard(
            title = "Hồ sơ cá nhân",
            subtitle = "Xem thông tin tài khoản và cập nhật tên, địa chỉ, SĐT",
            icon = Icons.Default.Badge,
            testTag = "partner_card_profile",
            onClick = { onNavigate(PartnerAccountSubScreen.PROFILE) }
        )

        PartnerMenuCard(
            title = "Đổi mật khẩu",
            subtitle = "Cập nhật mật khẩu đăng nhập tối thiểu 8 ký tự",
            icon = Icons.Default.LockReset,
            testTag = "partner_card_change_password",
            onClick = { onNavigate(PartnerAccountSubScreen.CHANGE_PASSWORD) }
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_logout_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = SemanticColors.ErrorText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Đăng xuất",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun PartnerMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .clip(RoundedCornerShape(HrpDesignTokens.RadiusCard))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = SemanticColors.TextMuted
        )
    }
}
