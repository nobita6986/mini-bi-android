package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppActor
import com.example.data.PartnerPortalContract
import com.example.data.PartnerPortalSection
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpTopBarBrandIdentity
import com.example.ui.components.hrpCardSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerPortalRootScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    brandBadgeLabel: String = "BI",
    onLogout: () -> Unit
) {
    var activeSection by rememberSaveable(actor.appUserId) {
        mutableStateOf(PartnerPortalSection.HOME)
    }

    BackHandler(enabled = activeSection != PartnerPortalSection.HOME) {
        activeSection = PartnerPortalSection.HOME
    }

    val subScreenTitle = when (activeSection) {
        PartnerPortalSection.HOME -> ""
        PartnerPortalSection.RECRUITMENT -> "Tuyển dụng theo dự án"
        PartnerPortalSection.WORKERS -> "Danh sách NLĐ"
        PartnerPortalSection.PROFILE -> "Hồ sơ cá nhân"
        PartnerPortalSection.CHANGE_PASSWORD -> "Đổi mật khẩu"
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    title = {
                        if (activeSection == PartnerPortalSection.HOME) {
                            HrpTopBarBrandIdentity(
                                subtitle = actor.displayName,
                                brandBadgeLabel = brandBadgeLabel,
                                modifier = Modifier.fillMaxWidth(),
                                logoTestTag = "partner_topbar_brand_logo",
                                badgeTestTag = "partner_topbar_brand_badge",
                                subtitleTestTag = "partner_topbar_user_fullname"
                            )
                        } else {
                            Text(
                                text = subScreenTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        if (activeSection != PartnerPortalSection.HOME) {
                            IconButton(
                                onClick = { activeSection = PartnerPortalSection.HOME },
                                modifier = Modifier.testTag("partner_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Quay lại"
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("partner_topbar_logout")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Đăng xuất",
                                tint = SemanticColors.ErrorText
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = SemanticColors.TextPrimary
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeSection) {
                PartnerPortalSection.HOME -> PartnerPortalHomeScreen(
                    actor = actor,
                    onNavigate = { target -> activeSection = target },
                    onLogout = onLogout
                )
                PartnerPortalSection.RECRUITMENT -> PartnerRecruitmentScreen(viewModel = viewModel)
                PartnerPortalSection.WORKERS -> PartnerWorkersScreen(viewModel = viewModel)
                PartnerPortalSection.PROFILE -> PartnerProfileScreen(viewModel = viewModel)
                PartnerPortalSection.CHANGE_PASSWORD -> PartnerChangePasswordScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PartnerPortalHomeScreen(
    actor: AppActor,
    onNavigate: (PartnerPortalSection) -> Unit,
    onLogout: () -> Unit
) {
    val partner = actor.partnerAccount
    val allowedSections = PartnerPortalContract.resolveAllowedSections(actor)
    val kindLabel = when {
        actor.isVendor -> "Vendor"
        actor.isCollaborator -> "CTV"
        else -> "Đối tác"
    }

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
                    .clickable { onNavigate(PartnerPortalSection.CHANGE_PASSWORD) }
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

        allowedSections.forEach { section ->
            when (section) {
                PartnerPortalSection.RECRUITMENT -> PartnerMenuCard(
                    title = "Tuyển dụng theo dự án",
                    subtitle = "Tổng quan tuyển dụng, phân bổ theo dự án và theo kỳ",
                    icon = Icons.Default.Analytics,
                    testTag = "partner_card_recruitment",
                    onClick = { onNavigate(PartnerPortalSection.RECRUITMENT) }
                )
                PartnerPortalSection.WORKERS -> PartnerMenuCard(
                    title = "Danh sách NLĐ",
                    subtitle = "Tìm kiếm, lọc theo dự án và theo dõi trạng thái làm việc",
                    icon = Icons.Default.Groups,
                    testTag = "partner_card_workers",
                    onClick = { onNavigate(PartnerPortalSection.WORKERS) }
                )
                PartnerPortalSection.PROFILE -> PartnerMenuCard(
                    title = "Hồ sơ cá nhân",
                    subtitle = "Xem thông tin tài khoản và cập nhật tên, địa chỉ, SĐT",
                    icon = Icons.Default.Badge,
                    testTag = "partner_card_profile",
                    onClick = { onNavigate(PartnerPortalSection.PROFILE) }
                )
                PartnerPortalSection.CHANGE_PASSWORD -> PartnerMenuCard(
                    title = "Đổi mật khẩu",
                    subtitle = "Cập nhật mật khẩu đăng nhập tối thiểu 8 ký tự",
                    icon = Icons.Default.LockReset,
                    testTag = "partner_card_change_password",
                    onClick = { onNavigate(PartnerPortalSection.CHANGE_PASSWORD) }
                )
                PartnerPortalSection.HOME -> Unit
            }
        }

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
            .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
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
