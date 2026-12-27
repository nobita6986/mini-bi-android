package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.MiniBiThemes
import com.example.ui.theme.SemanticColors

data class HrpShellNavItem<T>(
    val id: T,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Shared fixed top header used by both HRP employee screens and the Partner portal.
 */
@Composable
fun HrpShellTopBar(
    displayName: String,
    brandBadgeLabel: String,
    onOpenDrawer: () -> Unit,
    hapticFeedback: HapticFeedback? = null,
    menuButtonTestTag: String = "open_drawer_menu_button",
    logoTestTag: String = "topbar_brand_logo",
    badgeTestTag: String = "topbar_brand_badge",
    subtitleTestTag: String = "topbar_user_fullname",
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onOpenDrawer()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag(menuButtonTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Mở menu điều hướng",
                        tint = SemanticColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                HrpTopBarBrandIdentity(
                    subtitle = displayName,
                    brandBadgeLabel = brandBadgeLabel,
                    modifier = Modifier.weight(1f),
                    onLogoClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onOpenDrawer()
                    },
                    logoTestTag = logoTestTag,
                    badgeTestTag = badgeTestTag,
                    subtitleTestTag = subtitleTestTag
                )

                Spacer(modifier = Modifier.width(2.dp))

                trailingActions()
            }
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
        }
    }
}

/**
 * Shared 66dp footer navigation bar matching HRP pill, icon size, and typography specs.
 */
@Composable
fun <T> HrpShellBottomBar(
    items: List<HrpShellNavItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    hapticFeedback: HapticFeedback? = null,
    itemTestTagPrefix: String = "bottom_nav_",
    labelTestTagPrefix: String = "bottom_nav_label_"
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
        val isCompactTabBar = items.size >= 5
        val currentDensity = LocalDensity.current
        val bottomBarDensity = Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceAtMost(if (isCompactTabBar) 1.0f else 1.05f)
        )
        CompositionLocalProvider(LocalDensity provides bottomBarDensity) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                        .height(66.dp)
                        .selectableGroup()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        key(item.route) {
                            val selected = selectedId == item.id
                            val pillColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0f)
                            }
                            val itemTint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val interactionSource = remember(item.route) { MutableInteractionSource() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .selectable(
                                        selected = selected,
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            HrpHaptics.tick(hapticFeedback)
                                            onSelect(item.id)
                                        },
                                        role = Role.Tab
                                    )
                                    .padding(horizontal = if (isCompactTabBar) 0.dp else 1.dp, vertical = 6.dp)
                                    .testTag("${itemTestTagPrefix}${item.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(pillColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = itemTint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = if (isCompactTabBar) 10.sp else 11.sp,
                                        lineHeight = if (isCompactTabBar) 13.sp else 14.sp,
                                        letterSpacing = if (isCompactTabBar) (-0.3).sp else (-0.2).sp
                                    ),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = itemTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("${labelTestTagPrefix}${item.route}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared navigation drawer content (brand header, account tile, tab list, theme picker, logout).
 */
@Composable
fun <T> HrpShellDrawerSheet(
    displayName: String,
    brandBadgeLabel: String,
    brandSubtitle: String,
    identifierLine: String?,
    statusBadgeText: String?,
    items: List<HrpShellNavItem<T>>,
    selectedId: T,
    themeId: String,
    onSelectItem: (T) -> Unit,
    onSelectTheme: (String) -> Unit,
    onLogout: () -> Unit,
    onChangePassword: (() -> Unit)? = null,
    onOpenSalaryAdvance: (() -> Unit)? = null,
    salaryAdvanceActionCount: Int = 0,
    onOpenMyAssets: (() -> Unit)? = null,
    myAssetsUnacknowledgedCount: Int = 0,
    hapticFeedback: HapticFeedback? = null,
    drawerBadgeTestTag: String = "drawer_brand_badge",
    drawerItemTestTagPrefix: String = "drawer_item_",
    salaryAdvanceTestTag: String = "drawer_salary_advance_button",
    myAssetsTestTag: String = "drawer_my_assets_button",
    changePasswordTestTag: String = "drawer_change_password_button",
    logoutTestTag: String = "drawer_logout_button"
) {
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticColors.SurfaceLight,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hrpartner_logo),
                        contentDescription = "HRPartner",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "HRPartner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag(drawerBadgeTestTag)
                        ) {
                            Text(
                                text = brandBadgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = brandSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = HrpDesignTokens.RadiusMD)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HrpInitialsAvatar(
                    fullName = displayName,
                    size = 40.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!identifierLine.isNullOrBlank()) {
                        Text(
                            text = identifierLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!statusBadgeText.isNullOrBlank()) {
                        HrpStatusBadge(
                            text = statusBadgeText,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("drawer_nav_scroll_container")
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "DANH MỤC CHỨC NĂNG",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            items.forEach { item ->
                val selected = selectedId == item.id
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = item.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    selected = selected,
                    onClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onSelectItem(item.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    icon = { Icon(item.selectedIcon, contentDescription = null) },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp)
                        .testTag("${drawerItemTestTagPrefix}${item.route}")
                )
            }

            HorizontalDivider(
                color = SemanticColors.SurfaceBorder,
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Text(
                text = "CHỦ ĐỀ MÀU SẮC",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBiThemes.forEach { themePalette ->
                    val selected = themePalette.id == themeId
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 26.dp)
                            .clip(CircleShape)
                            .background(themePalette.lightPrimary)
                            .then(
                                if (selected) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectTheme(themePalette.id) }
                            .testTag("drawer_theme_${themePalette.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("drawer_sticky_footer")
        ) {
            HorizontalDivider(color = SemanticColors.SurfaceBorder)

            if (onOpenSalaryAdvance != null) {
                NavigationDrawerItem(
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ứng lương NLĐ",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (salaryAdvanceActionCount > 0) {
                                HrpStatusBadge(
                                    text = "$salaryAdvanceActionCount cần xử lý",
                                    containerColor = SemanticColors.WarningBg,
                                    contentColor = SemanticColors.WarningText
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onOpenSalaryAdvance()
                    },
                    shape = RoundedCornerShape(12.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = "Ứng lương NLĐ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp)
                        .testTag(salaryAdvanceTestTag)
                )
            }

            if (onOpenMyAssets != null) {
                NavigationDrawerItem(
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tài sản của tôi",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (myAssetsUnacknowledgedCount > 0) {
                                HrpStatusBadge(
                                    text = "$myAssetsUnacknowledgedCount chờ ký nhận",
                                    containerColor = SemanticColors.WarningBg,
                                    contentColor = SemanticColors.WarningText
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onOpenMyAssets()
                    },
                    shape = RoundedCornerShape(12.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Tài sản của tôi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp)
                        .testTag(myAssetsTestTag)
                )
            }

            if (onChangePassword != null) {
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = "Đổi mật khẩu",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    selected = false,
                    onClick = {
                        HrpHaptics.tick(hapticFeedback)
                        onChangePassword()
                    },
                    shape = RoundedCornerShape(12.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Đổi mật khẩu",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp)
                        .testTag(changePasswordTestTag)
                )
            }

            NavigationDrawerItem(
                label = {
                    Text(
                        text = "Đăng xuất",
                        color = SemanticColors.ErrorText,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                selected = false,
                onClick = {
                    HrpHaptics.tick(hapticFeedback)
                    onLogout()
                },
                shape = RoundedCornerShape(12.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = SemanticColors.ErrorBg.copy(alpha = 0.45f)
                ),
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Đăng xuất",
                        tint = SemanticColors.ErrorText
                    )
                },
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .height(48.dp)
                    .testTag(logoutTestTag)
            )
        }
    }
}

@Composable
fun BoxScope.HrpFloatingBannerOverlay(
    bannerMessage: String?,
    bannerIsError: Boolean,
    onDismiss: () -> Unit,
    hasRetryAction: Boolean = false,
    onRetry: () -> Unit = {}
) {
    AnimatedVisibility(
        visible = bannerMessage != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .zIndex(20f)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("floating_status_banner_overlay")
    ) {
        bannerMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 6.dp,
                color = if (bannerIsError) SemanticColors.ErrorLight else SemanticColors.SuccessLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (bannerIsError && hasRetryAction) {
                        TextButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("banner_retry_background_upload_button")
                        ) {
                            Text(
                                text = "Thử lại",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("dismiss_status_banner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng thông báo",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
