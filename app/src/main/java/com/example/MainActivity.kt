package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import com.example.data.BULLETIN_REMOTE_API_ENABLED
import com.example.data.HrpBulletinManager
import com.example.data.PublicJobsPortalService
import com.example.data.TaskReminderManager
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFloatingBannerOverlay
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpShellBottomBar
import com.example.ui.components.HrpShellDrawerSheet
import com.example.ui.components.HrpShellNavItem
import com.example.ui.components.HrpShellTopBar
import com.example.ui.components.hrpCardSurface
import com.example.ui.resolveMainNavigationDestinations
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectEntryNewWorkersScreen
import com.example.ui.screens.HrpBulletinDialog
import com.example.ui.screens.HrpChangePasswordDialog
import com.example.ui.screens.LoginAccountType
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PartnerPortalRootScreen
import com.example.ui.screens.PublicJobsPortalContent
import com.example.ui.screens.RecruitmentPostsScreen
import com.example.ui.screens.TaskReminderDialog
import com.example.ui.screens.WorkReportsScreen
import com.example.ui.screens.WorkerTransferNotificationsDialog
import com.example.ui.screens.WorkersAndDirectEntryScreen
import com.example.ui.theme.LocalMiniBiPalette
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingBulletinDeepLinkId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        extractBulletinDeepLink(intent)
        setContent {
            val viewModel: MiniBiViewModel = viewModel()
            val themeId by viewModel.themeId.collectAsStateWithLifecycle()
            val pendingBulletinId by pendingBulletinDeepLinkId.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel) {
                Coil.setImageLoader(viewModel.imageLoader)
            }

            MyApplicationTheme(themeId = themeId) {
                MiniBiAppRoot(
                    viewModel = viewModel,
                    pendingBulletinId = pendingBulletinId,
                    onConsumePendingBulletinId = { pendingBulletinDeepLinkId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractBulletinDeepLink(intent)
    }

    private fun extractBulletinDeepLink(intent: Intent?) {
        val bulletinId = intent?.getStringExtra(HrpBulletinManager.EXTRA_BULLETIN_ID)?.trim().orEmpty()
        if (bulletinId.isNotEmpty()) {
            pendingBulletinDeepLinkId.value = bulletinId
            intent?.removeExtra(HrpBulletinManager.EXTRA_BULLETIN_ID)
        }
    }
}

internal fun resolveBrandBadgeLabel(serverUrl: String = BuildConfig.DEFAULT_SERVER_URL): String {
    val normalized = serverUrl.trim().lowercase()
    return when {
        normalized.contains("x-ai.click") -> "BI UAT"
        normalized.contains("://bi2.") ||
            normalized.contains("//bi2.") ||
            normalized.startsWith("bi2.") ||
            normalized.contains("://bi.hrpvietnam.") ||
            normalized.contains("//bi.hrpvietnam.") ||
            normalized.startsWith("bi.hrpvietnam.") -> "BI2"
        else -> "BI"
    }
}

@Composable
fun MiniBiAppRoot(
    viewModel: MiniBiViewModel,
    pendingBulletinId: String? = null,
    onConsumePendingBulletinId: () -> Unit = {},
    publicJobsService: PublicJobsPortalService? = null
) {
    val sessionBootstrapping by viewModel.sessionBootstrapping.collectAsStateWithLifecycle()
    val actor by viewModel.currentActor.collectAsStateWithLifecycle()
    val themeId by viewModel.themeId.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val brandBadgeLabel = resolveBrandBadgeLabel(serverUrl)
    val loginBusy by viewModel.loginBusy.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()
    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val salaryAdvanceDialogOpen by viewModel.salaryAdvanceDialogOpen.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val bannerIsError by viewModel.statusBannerIsError.collectAsStateWithLifecycle()
    val hasFailedBackgroundUploads by viewModel.hasFailedBackgroundUploads.collectAsStateWithLifecycle()
    val palette = LocalMiniBiPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hapticFeedback = LocalHapticFeedback.current
    val activePublicJobsService = remember(publicJobsService) {
        publicJobsService ?: PublicJobsPortalService()
    }

    if (sessionBootstrapping) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero, shadowElevation = 1.dp)
                        .padding(horizontal = 28.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SemanticColors.SurfaceLight,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hrpartner_logo),
                            contentDescription = "HRPartner",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(9.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "HRP",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = brandBadgeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Đang xác thực phiên làm việc…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val authenticatedActor = actor
    if (authenticatedActor == null) {
        LoginScreen(
            busy = loginBusy,
            error = loginError,
            brandBadgeLabel = brandBadgeLabel,
            savedAccounts = savedAccounts,
            onRemoveSavedAccount = { viewModel.removeSavedAccount(it) },
            onRemoveSavedAccountForType = { id, type ->
                viewModel.removeSavedAccount(id, type.storageAccountType)
            },
            onLoginSubmit = { identifier, password, rememberAccount, accountType ->
                viewModel.login(
                    identifier = identifier,
                    password = password,
                    rememberAccount = rememberAccount,
                    loginMode = if (accountType == LoginAccountType.PARTNER) "partner" else null
                )
            }
        )
        return
    }

    if (authenticatedActor.isPartner) {
        PartnerPortalRootScreen(
            actor = authenticatedActor,
            viewModel = viewModel,
            brandBadgeLabel = brandBadgeLabel,
            publicJobsContent = {
                PublicJobsPortalContent(service = activePublicJobsService)
            },
            onLogout = { viewModel.logout() }
        )
        return
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val taskReminderManager = remember(context) { TaskReminderManager.getInstance(context) }
    val taskReminders by taskReminderManager.remindersFlow.collectAsStateWithLifecycle()
    val enabledReminderCount = taskReminders.count { it.isEnabled }
    var reminderDialogOpen by remember { mutableStateOf(false) }

    val bulletinManager = remember(context) { HrpBulletinManager.getInstance(context) }
    val bulletinReadVersion by bulletinManager.readIdsVersionFlow.collectAsStateWithLifecycle()
    val remoteUnreadBulletinCount by viewModel.bulletinUnreadCount.collectAsStateWithLifecycle()
    val unreadBulletinCount = remember(authenticatedActor.appUserId, bulletinReadVersion, remoteUnreadBulletinCount) {
        if (BULLETIN_REMOTE_API_ENABLED) {
            remoteUnreadBulletinCount
        } else {
            bulletinManager.unreadCountForActor(authenticatedActor.appUserId)
        }
    }
    var bulletinDialogOpen by remember { mutableStateOf(false) }
    var bulletinDialogInitialId by remember { mutableStateOf<String?>(null) }
    var transferNotifDialogOpen by remember { mutableStateOf(false) }
    var changePasswordDialogOpen by remember { mutableStateOf(false) }
    val transferNotifications by viewModel.transferNotifications.collectAsStateWithLifecycle()
    val transferNotificationUnreadCount by viewModel.transferNotificationUnreadCount.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, authenticatedActor.appUserId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadTransferNotifications(actorOverride = authenticatedActor)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(authenticatedActor.appUserId, bulletinManager) {
        if (!BULLETIN_REMOTE_API_ENABLED) {
            bulletinManager.notifyNewBulletinsIfNeeded(authenticatedActor.appUserId)
        }
    }

    LaunchedEffect(unreadBulletinCount) {
        HrpBulletinManager.syncLauncherAppBadge(context, unreadBulletinCount)
    }

    LaunchedEffect(pendingBulletinId, authenticatedActor.appUserId) {
        val targetId = pendingBulletinId?.trim().orEmpty()
        if (targetId.isNotEmpty()) {
            bulletinDialogInitialId = targetId
            bulletinDialogOpen = true
            onConsumePendingBulletinId()
        }
    }

    LaunchedEffect(taskReminderManager) {
        taskReminderManager.reconcileExpiredOnceReminders()
    }

    val canCreateEntry = authenticatedActor.hasCapability("entry_create") &&
        authenticatedActor.hasCapability("submission_create")

    val shellNavItems = resolveMainNavigationDestinations(authenticatedActor).map { dest ->
        val (selectedIcon, unselectedIcon) = when (dest) {
            MainDestination.DASHBOARD -> Icons.Default.Analytics to Icons.Outlined.Analytics
            MainDestination.WORK_REPORTS -> Icons.AutoMirrored.Filled.Assignment to Icons.AutoMirrored.Outlined.Assignment
            MainDestination.ATTENDANCE -> Icons.Default.CameraAlt to Icons.Outlined.CameraAlt
            MainDestination.WORKERS -> Icons.Default.Groups to Icons.Outlined.Groups
            MainDestination.RECRUITMENT -> Icons.Default.Campaign to Icons.Outlined.Campaign
            MainDestination.NEW_ENTRY -> Icons.Default.PersonAdd to Icons.Outlined.PersonAdd
        }
        HrpShellNavItem(
            id = dest,
            route = dest.route,
            label = dest.label,
            selectedIcon = selectedIcon,
            unselectedIcon = unselectedIcon
        )
    }

    val drawerStatusBadgeText = if (authenticatedActor.scopes.isNotEmpty()) {
        val localizedScopes = authenticatedActor.scopes
            .map { sc ->
                when (sc.kind) {
                    "all" -> "Toàn hệ thống"
                    "team" -> "Đội nhóm"
                    "own" -> "Cá nhân"
                    else -> sc.kind
                }
            }
            .distinct()
            .joinToString(", ")
        "Phạm vi: $localizedScopes"
    } else {
        null
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HrpShellDrawerSheet(
                displayName = authenticatedActor.displayName,
                brandBadgeLabel = brandBadgeLabel,
                brandSubtitle = "Hệ thống quản trị nhân sự HRP",
                identifierLine = authenticatedActor.displayIdentifier,
                statusBadgeText = drawerStatusBadgeText,
                items = shellNavItems,
                selectedId = currentDestination,
                themeId = themeId,
                onSelectItem = { dest ->
                    if (dest != currentDestination) {
                        viewModel.navigateTo(dest)
                    }
                    scope.launch { drawerState.close() }
                },
                onSelectTheme = { viewModel.setTheme(it) },
                onChangePassword = {
                    scope.launch { drawerState.close() }
                    changePasswordDialogOpen = true
                },
                onLogout = {
                    scope.launch { drawerState.close() }
                    viewModel.logout()
                },
                hapticFeedback = hapticFeedback
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                HrpShellTopBar(
                    displayName = authenticatedActor.displayName,
                    brandBadgeLabel = brandBadgeLabel,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    hapticFeedback = hapticFeedback,
                    trailingActions = {
                        if (transferNotificationUnreadCount > 0 || transferNotifications.isNotEmpty()) {
                            HrpTopBarBadgedActionButton(
                                icon = Icons.Default.SwapHoriz,
                                contentDescription = "Thông báo chuyển dự án",
                                badgeCount = transferNotificationUnreadCount,
                                buttonTestTag = "topbar_transfer_notifications_button",
                                badgeTestTag = "topbar_transfer_notifications_badge",
                                onClick = {
                                    HrpHaptics.tick(hapticFeedback)
                                    viewModel.loadTransferNotifications(actorOverride = authenticatedActor)
                                    transferNotifDialogOpen = true
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        HrpTopBarBadgedActionButton(
                            icon = Icons.Outlined.Newspaper,
                            contentDescription = "Thông báo",
                            badgeCount = unreadBulletinCount,
                            buttonTestTag = "topbar_bulletin_button",
                            badgeTestTag = "topbar_bulletin_badge",
                            onClick = {
                                HrpHaptics.tick(hapticFeedback)
                                bulletinDialogInitialId = null
                                bulletinDialogOpen = true
                            }
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        HrpTopBarBadgedActionButton(
                            icon = Icons.Default.Notifications,
                            contentDescription = "Nhắc việc",
                            badgeCount = enabledReminderCount,
                            buttonTestTag = "topbar_bell_reminder_button",
                            badgeTestTag = "topbar_bell_reminder_badge",
                            onClick = {
                                HrpHaptics.tick(hapticFeedback)
                                reminderDialogOpen = true
                            }
                        )
                    }
                )
            },
            bottomBar = {
                HrpShellBottomBar(
                    items = shellNavItems,
                    selectedId = currentDestination,
                    onSelect = { dest ->
                        if (dest != currentDestination) {
                            viewModel.navigateTo(dest)
                        }
                    },
                    hapticFeedback = hapticFeedback
                )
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
                        .testTag("main_screen_content_layer")
                ) {
                    when (currentDestination) {
                        MainDestination.DASHBOARD -> {
                            DashboardScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel,
                                onQuickCheckInClick = { viewModel.navigateTo(MainDestination.ATTENDANCE) },
                                onQuickDailyReportClick = { viewModel.navigateTo(MainDestination.WORK_REPORTS) }
                            )
                        }

                        MainDestination.WORK_REPORTS -> {
                            WorkReportsScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel,
                                onBackToDashboard = { viewModel.navigateTo(MainDestination.DASHBOARD) }
                            )
                        }

                        MainDestination.ATTENDANCE -> {
                            AttendanceScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel,
                                onBackToDashboard = { viewModel.navigateTo(MainDestination.DASHBOARD) },
                                onSubmitAttendanceAction = { file, uriStr, noteText, capturedTime ->
                                    viewModel.submitAttendanceCheckIn(file, uriStr, noteText, capturedTime)
                                },
                                onRetryOutboxAction = {
                                    viewModel.retryAttendanceOutbox()
                                }
                            )
                        }

                        MainDestination.WORKERS -> {
                            WorkersAndDirectEntryScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel,
                                onOpenNewEntryScreen = { viewModel.navigateTo(MainDestination.NEW_ENTRY) },
                                onBackToDashboard = { viewModel.navigateTo(MainDestination.DASHBOARD) }
                            )
                        }

                        MainDestination.RECRUITMENT -> {
                            RecruitmentPostsScreen(
                                viewModel = viewModel
                            )
                        }

                        MainDestination.NEW_ENTRY -> {
                            if (canCreateEntry) {
                                DirectEntryNewWorkersScreen(
                                    actor = authenticatedActor,
                                    viewModel = viewModel,
                                    onNavigateToWorkersList = {
                                        viewModel.navigateTo(MainDestination.WORKERS)
                                    },
                                    onBackToDashboard = { viewModel.navigateTo(MainDestination.DASHBOARD) }
                                )
                            } else {
                                LaunchedEffect(authenticatedActor.appUserId) {
                                    viewModel.navigateTo(MainDestination.DASHBOARD)
                                }
                            }
                        }
                    }
                }

                HrpFloatingBannerOverlay(
                    bannerMessage = bannerMessage,
                    bannerIsError = bannerIsError,
                    onDismiss = { viewModel.clearBanner() },
                    hasRetryAction = hasFailedBackgroundUploads,
                    onRetry = { viewModel.retryFailedBackgroundUploads() }
                )
            }
        }

        if (reminderDialogOpen) {
            TaskReminderDialog(
                taskReminderManager = taskReminderManager,
                onDismiss = { reminderDialogOpen = false }
            )
        }

        if (bulletinDialogOpen) {
            HrpBulletinDialog(
                actor = authenticatedActor,
                bulletinManager = bulletinManager,
                viewModel = viewModel,
                initialBulletinId = bulletinDialogInitialId,
                onDismiss = {
                    bulletinDialogOpen = false
                    bulletinDialogInitialId = null
                }
            )
        }

        if (changePasswordDialogOpen) {
            HrpChangePasswordDialog(
                viewModel = viewModel,
                onDismiss = { changePasswordDialogOpen = false }
            )
        }

        if (transferNotifDialogOpen) {
            WorkerTransferNotificationsDialog(
                items = transferNotifications,
                unreadCount = transferNotificationUnreadCount,
                onDismiss = { transferNotifDialogOpen = false },
                onMarkAllRead = { viewModel.markAllTransferNotificationsRead() },
                onClickItem = { notif ->
                    transferNotifDialogOpen = false
                    viewModel.openTransferNotificationDeepLink(notif)
                }
            )
        }
    }
}

/**
 * Circular top-bar icon button with an optional red count badge in the upper-right corner.
 */
@Composable
private fun HrpTopBarBadgedActionButton(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    buttonTestTag: String,
    badgeTestTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (badgeCount > 0) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                SemanticColors.SurfaceSubtle
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (badgeCount > 0) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                } else {
                    SemanticColors.SurfaceBorder
                }
            ),
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(buttonTestTag)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = SemanticColors.ErrorLight,
                border = BorderStroke(1.dp, SemanticColors.SurfaceLight),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag(badgeTestTag)
            ) {
                Text(
                    text = badgeCount.coerceAtMost(99).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp).tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
