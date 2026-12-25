package com.example

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.CrmInboxContract
import com.example.data.CrmPushContract
import com.example.data.CrmPushNotificationManager
import com.example.data.HrpBulletinManager
import com.example.data.PublicJobsPortalService
import com.example.data.SalaryAdvanceContract
import com.example.data.TaskReminderManager
import com.example.ui.BottomBarSlot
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
import com.example.ui.components.hrpMutedTile
import com.example.ui.resolveBottomBarSlots
import com.example.ui.resolveMainNavigationDestinations
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.CrmHubScreen
import com.example.ui.screens.CrmQuickLogBottomSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectEntryNewWorkersScreen
import com.example.ui.screens.HrpBulletinDialog
import com.example.ui.screens.HrpChangePasswordDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MyAssetsBottomSheet
import com.example.ui.screens.PublicJobsPortalContent
import com.example.ui.screens.RecruitmentPostsScreen
import com.example.ui.screens.SalaryAdvanceWorkspaceScreen
import com.example.ui.screens.TaskReminderDialog
import com.example.ui.screens.TemporaryLoanDecisionDialog
import com.example.ui.screens.UnifiedNotificationsDialog
import com.example.ui.screens.WorkReportsScreen
import com.example.ui.screens.WorkersAndDirectEntryScreen
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import com.example.ui.theme.LocalMiniBiPalette
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingBulletinDeepLinkId = MutableStateFlow<String?>(null)
    private val pendingCrmInboxConversationId = MutableStateFlow<String?>(null)
    private val pendingCrmInboxCareCycleId = MutableStateFlow<String?>(null)
    private val pendingOpenMyAssets = MutableStateFlow(false)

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
        extractNotificationDeepLinks(intent)
        setContent {
            val viewModel: MiniBiViewModel = viewModel()
            val themeId by viewModel.themeId.collectAsStateWithLifecycle()
            val pendingBulletinId by pendingBulletinDeepLinkId.collectAsStateWithLifecycle()
            val pendingCrmConvId by pendingCrmInboxConversationId.collectAsStateWithLifecycle()
            val pendingCrmCycleId by pendingCrmInboxCareCycleId.collectAsStateWithLifecycle()
            val pendingAssetsOpen by pendingOpenMyAssets.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel) {
                Coil.setImageLoader(viewModel.imageLoader)
            }

            MyApplicationTheme(themeId = themeId) {
                MiniBiAppRoot(
                    viewModel = viewModel,
                    pendingBulletinId = pendingBulletinId,
                    onConsumePendingBulletinId = { pendingBulletinDeepLinkId.value = null },
                    pendingCrmInboxConversationId = pendingCrmConvId,
                    pendingCrmInboxCareCycleId = pendingCrmCycleId,
                    onConsumePendingCrmInboxDeepLink = {
                        pendingCrmInboxConversationId.value = null
                        pendingCrmInboxCareCycleId.value = null
                    },
                    pendingOpenMyAssets = pendingAssetsOpen,
                    onConsumePendingOpenMyAssets = { pendingOpenMyAssets.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationDeepLinks(intent)
    }

    private fun extractNotificationDeepLinks(intent: Intent?) {
        val bulletinId = intent?.getStringExtra(HrpBulletinManager.EXTRA_BULLETIN_ID)?.trim().orEmpty()
        if (bulletinId.isNotEmpty()) {
            pendingBulletinDeepLinkId.value = bulletinId
            intent?.removeExtra(HrpBulletinManager.EXTRA_BULLETIN_ID)
        }
        val crmConvId = intent?.getStringExtra(CrmPushContract.EXTRA_CONVERSATION_ID)?.trim().orEmpty()
        if (crmConvId.isNotEmpty()) {
            pendingCrmInboxConversationId.value = crmConvId
            pendingCrmInboxCareCycleId.value = intent?.getStringExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            intent?.removeExtra(CrmPushContract.EXTRA_CONVERSATION_ID)
            intent?.removeExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID)
        }
        val assetDeepLink = intent?.getStringExtra(CrmPushContract.EXTRA_ASSET_DEEP_LINK_PATH)?.trim().orEmpty()
        if (intent?.action == CrmPushContract.ACTION_OPEN_MY_ASSETS ||
            intent?.getBooleanExtra(CrmPushContract.EXTRA_OPEN_MY_ASSETS, false) == true ||
            assetDeepLink.startsWith("/assets")
        ) {
            pendingOpenMyAssets.value = true
            if (intent?.action == CrmPushContract.ACTION_OPEN_MY_ASSETS) {
                intent.action = null
            }
            intent?.removeExtra(CrmPushContract.EXTRA_OPEN_MY_ASSETS)
            intent?.removeExtra(CrmPushContract.EXTRA_ASSET_ID)
            intent?.removeExtra(CrmPushContract.EXTRA_ASSET_CODE)
            intent?.removeExtra(CrmPushContract.EXTRA_HOLDING_ID)
            intent?.removeExtra(CrmPushContract.EXTRA_ASSET_DEEP_LINK_PATH)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniBiAppRoot(
    viewModel: MiniBiViewModel,
    pendingBulletinId: String? = null,
    onConsumePendingBulletinId: () -> Unit = {},
    pendingCrmInboxConversationId: String? = null,
    pendingCrmInboxCareCycleId: String? = null,
    onConsumePendingCrmInboxDeepLink: () -> Unit = {},
    pendingOpenMyAssets: Boolean = false,
    onConsumePendingOpenMyAssets: () -> Unit = {},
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
    val salaryAdvanceContext by viewModel.salaryAdvanceContext.collectAsStateWithLifecycle()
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
            onLoginSubmit = { identifier, password, rememberAccount, _ ->
                viewModel.login(
                    identifier = identifier,
                    password = password,
                    rememberAccount = rememberAccount,
                    loginMode = "hrp"
                )
            }
        )
        return
    }

    if (authenticatedActor.isPartner) {
        LaunchedEffect(authenticatedActor.appUserId) {
            viewModel.logout()
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero, shadowElevation = 1.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Ứng dụng HRP BI chỉ hỗ trợ tài khoản nhân sự nội bộ HRP. Tài khoản Đối tác (Vendor/CTV) không còn đăng nhập được tại đây.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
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
    var moreOverflowSheetOpen by remember { mutableStateOf(false) }
    val transferNotifications by viewModel.transferNotifications.collectAsStateWithLifecycle()
    val transferNotificationUnreadCount by viewModel.transferNotificationUnreadCount.collectAsStateWithLifecycle()
    val workerIdentitySupported by viewModel.workerIdentitySupported.collectAsStateWithLifecycle()
    val crmAccess by viewModel.crmAccess.collectAsStateWithLifecycle()
    val crmUnavailable by viewModel.crmUnavailable.collectAsStateWithLifecycle()
    val crmNotificationsSupported by viewModel.crmNotificationsSupported.collectAsStateWithLifecycle()
    val crmNotifications by viewModel.crmNotifications.collectAsStateWithLifecycle()
    val crmNotificationUnreadCount by viewModel.crmNotificationUnreadCount.collectAsStateWithLifecycle()
    val homeSummaryUnavailable by viewModel.homeSummaryUnavailable.collectAsStateWithLifecycle()
    val homeSummary by viewModel.homeSummary.collectAsStateWithLifecycle()
    val activeCrmQuickLogTarget by viewModel.activeCrmQuickLogTarget.collectAsStateWithLifecycle()
    val crmMutationBusy by viewModel.crmMutationBusy.collectAsStateWithLifecycle()
    val temporaryLoanDecisionTarget by viewModel.temporaryLoanDecisionTarget.collectAsStateWithLifecycle()
    val temporaryLoanDecisionBusy by viewModel.temporaryLoanDecisionBusy.collectAsStateWithLifecycle()
    val myAssetsSheetOpen by viewModel.myAssetsSheetOpen.collectAsStateWithLifecycle()
    val myAssetsActiveTab by viewModel.myAssetsActiveTab.collectAsStateWithLifecycle()
    val myAssetHoldings by viewModel.myAssetHoldings.collectAsStateWithLifecycle()
    val myAssetsLoading by viewModel.myAssetsLoading.collectAsStateWithLifecycle()
    val myAssetsError by viewModel.myAssetsError.collectAsStateWithLifecycle()
    val myAssetsAcknowledgingHoldingId by viewModel.myAssetsAcknowledgingHoldingId.collectAsStateWithLifecycle()
    val assetNotifications by viewModel.assetNotifications.collectAsStateWithLifecycle()
    val assetNotificationUnreadCount by viewModel.assetNotificationUnreadCount.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, authenticatedActor.appUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    viewModel.markPendingCrmDialLeftForeground()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.consumePendingCrmDialOnResume()
                    viewModel.loadTransferNotifications(actorOverride = authenticatedActor)
                    viewModel.loadCrmNotifications(actorOverride = authenticatedActor)
                    viewModel.loadAssetNotifications(actorOverride = authenticatedActor)
                }
                else -> Unit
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

    val crmInboxPage by viewModel.crmInboxPage.collectAsStateWithLifecycle()
    val crmInboxReadWatermarks by viewModel.crmInboxReadWatermarks.collectAsStateWithLifecycle()
    val crmInboxEffectiveUnreadCount = remember(crmInboxPage, crmInboxReadWatermarks, crmAccess) {
        if (crmAccess?.isPureBodViewer == true || crmAccess?.canOperateLeads != true) {
            0
        } else {
            CrmInboxContract.totalEffectiveUnreadCount(
                items = crmInboxPage?.items.orEmpty(),
                readWatermarks = crmInboxReadWatermarks
            )
        }
    }
    val postNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(authenticatedActor.appUserId) {
        if (authenticatedActor.isPartner || authenticatedActor.appUserId.isBlank()) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val promptPrefs = context.applicationContext.getSharedPreferences(
                    "hrp_push_permission_prefs",
                    Context.MODE_PRIVATE
                )
                if (!promptPrefs.getBoolean("prompted_post_notifications_v1", false)) {
                    promptPrefs.edit().putBoolean("prompted_post_notifications_v1", true).apply()
                    runCatching {
                        postNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }

    LaunchedEffect(unreadBulletinCount, crmInboxPage, crmInboxEffectiveUnreadCount) {
        val hasActiveCrmPush = CrmPushNotificationManager.countActiveCrmChildNotifications(context) > 0
        if (unreadBulletinCount <= 0) {
            runCatching {
                val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(HrpBulletinManager.NOTIFICATION_ID_NEW_BULLETIN)
            }
        }
        // Do not clobber active CRM push badge to 0 before CRM Inbox page has been loaded on default tab
        if (crmInboxPage == null && hasActiveCrmPush && unreadBulletinCount <= 0) {
            return@LaunchedEffect
        }
        val totalBadgeCount = if (crmInboxPage != null) {
            unreadBulletinCount + crmInboxEffectiveUnreadCount
        } else {
            unreadBulletinCount
        }
        if (totalBadgeCount > 0 || !hasActiveCrmPush) {
            HrpBulletinManager.applyVendorLauncherBadgeCount(context, totalBadgeCount, null)
        }
    }

    LaunchedEffect(pendingCrmInboxConversationId, authenticatedActor.appUserId, crmAccess, crmUnavailable) {
        val targetConvId = pendingCrmInboxConversationId?.trim().orEmpty()
        if (targetConvId.isEmpty()) return@LaunchedEffect
        val access = crmAccess
        if (access == null && !crmUnavailable) return@LaunchedEffect
        if (access != null && access.canAccess && access.canOperateLeads && !access.isPureBodViewer) {
            viewModel.openCrmHub(
                tab = "inbox",
                conversationId = targetConvId,
                inboxCareCycleId = pendingCrmInboxCareCycleId
            )
        }
        onConsumePendingCrmInboxDeepLink()
    }

    LaunchedEffect(pendingBulletinId, authenticatedActor.appUserId) {
        val targetId = pendingBulletinId?.trim().orEmpty()
        if (targetId.isNotEmpty()) {
            bulletinDialogInitialId = targetId
            bulletinDialogOpen = true
            onConsumePendingBulletinId()
        }
    }

    LaunchedEffect(pendingOpenMyAssets, authenticatedActor.appUserId) {
        if (pendingOpenMyAssets) {
            viewModel.openMyAssetsSheet()
            onConsumePendingOpenMyAssets()
        }
    }

    LaunchedEffect(taskReminderManager) {
        taskReminderManager.reconcileExpiredOnceReminders()
    }

    val canCreateEntry = authenticatedActor.hasCapability("entry_create") &&
        authenticatedActor.hasCapability("submission_create")

    fun iconsForDestination(dest: MainDestination): Pair<ImageVector, ImageVector> = when (dest) {
        MainDestination.DASHBOARD -> Icons.Default.Analytics to Icons.Outlined.Analytics
        MainDestination.CRM -> Icons.Default.ContactPhone to Icons.Outlined.ContactPhone
        MainDestination.WORK_REPORTS -> Icons.AutoMirrored.Filled.Assignment to Icons.AutoMirrored.Outlined.Assignment
        MainDestination.ATTENDANCE -> Icons.Default.CameraAlt to Icons.Outlined.CameraAlt
        MainDestination.WORKERS -> Icons.Default.Groups to Icons.Outlined.Groups
        MainDestination.RECRUITMENT -> Icons.Default.Campaign to Icons.Outlined.Campaign
        MainDestination.NEW_ENTRY -> Icons.Default.PersonAdd to Icons.Outlined.PersonAdd
    }

    val allowedDestinations = resolveMainNavigationDestinations(
        actor = authenticatedActor,
        canAccessCrm = crmAccess?.canAccess == true,
        isHomeSummaryAvailable = !homeSummaryUnavailable
    )

    val shellNavItems = allowedDestinations.map { dest ->
        val (selectedIcon, unselectedIcon) = iconsForDestination(dest)
        HrpShellNavItem(
            id = dest,
            route = dest.route,
            label = dest.label,
            selectedIcon = selectedIcon,
            unselectedIcon = unselectedIcon
        )
    }

    val (bottomSlots, overflowDestinations) = remember(allowedDestinations) {
        resolveBottomBarSlots(allowedDestinations)
    }
    val bottomBarItems: List<HrpShellNavItem<BottomBarSlot>> = remember(bottomSlots) {
        bottomSlots.map { slot ->
            when (slot) {
                is BottomBarSlot.Destination -> {
                    val (selectedIcon, unselectedIcon) = iconsForDestination(slot.destination)
                    HrpShellNavItem<BottomBarSlot>(
                        id = slot,
                        route = slot.route,
                        label = slot.label,
                        selectedIcon = selectedIcon,
                        unselectedIcon = unselectedIcon
                    )
                }
                BottomBarSlot.More -> HrpShellNavItem<BottomBarSlot>(
                    id = BottomBarSlot.More,
                    route = BottomBarSlot.More.route,
                    label = BottomBarSlot.More.label,
                    selectedIcon = Icons.Default.MoreHoriz,
                    unselectedIcon = Icons.Default.MoreHoriz
                )
            }
        }
    }
    val selectedBottomSlot: BottomBarSlot = if (currentDestination in overflowDestinations) {
        BottomBarSlot.More
    } else {
        BottomBarSlot.Destination(currentDestination)
    }

    val isPureBodViewer = crmAccess?.isPureBodViewer == true
    val effectiveCrmUnreadCount = if (isPureBodViewer) 0 else crmNotificationUnreadCount
    val myAssetsUnacknowledgedCount = myAssetHoldings?.summary?.unacknowledgedCount
        ?: homeSummary?.myAssetsSummary?.unacknowledgedCount
        ?: 0
    val canShowSalaryAdvanceShortcut = !authenticatedActor.isPartner && (
        SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(salaryAdvanceContext) ||
            homeSummary?.cardPartnerFinance?.salaryAdvanceAccountant != null ||
            homeSummary?.cardBod0Pii?.salaryAdvanceSupervisory != null ||
            "managed" in authenticatedActor.safeAllowedWorkerTabs
        )
    val salaryAdvanceShortcutBadgeCount = salaryAdvanceContext?.badgeCounts?.let {
        it.pm + it.accountant
    } ?: (
        (homeSummary?.cardPartnerFinance?.salaryAdvanceAccountant?.let { it.openCount + it.pendingReviewCount } ?: 0) +
            (homeSummary?.cardBod0Pii?.salaryAdvanceSupervisory?.let { it.openCount + it.pendingReviewCount } ?: 0)
        )
    val effectiveAssetBellCount = maxOf(assetNotificationUnreadCount, myAssetsUnacknowledgedCount)
    val unifiedBellBadgeCount = transferNotificationUnreadCount + effectiveCrmUnreadCount + effectiveAssetBellCount
    val showUnifiedNotificationBell = workerIdentitySupported ||
        (!crmUnavailable && crmNotificationsSupported && !isPureBodViewer) ||
        unifiedBellBadgeCount > 0 ||
        transferNotifications.isNotEmpty() ||
        assetNotifications.isNotEmpty() ||
        (!isPureBodViewer && crmNotifications.isNotEmpty())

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
                onOpenSalaryAdvance = if (canShowSalaryAdvanceShortcut) {
                    {
                        scope.launch { drawerState.close() }
                        viewModel.openSalaryAdvanceDialog()
                    }
                } else null,
                salaryAdvanceActionCount = salaryAdvanceShortcutBadgeCount,
                onOpenMyAssets = {
                    scope.launch { drawerState.close() }
                    viewModel.openMyAssetsSheet()
                },
                myAssetsUnacknowledgedCount = myAssetsUnacknowledgedCount,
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
                        if (showUnifiedNotificationBell) {
                            HrpTopBarBadgedActionButton(
                                icon = Icons.Default.Notifications,
                                contentDescription = "Thông báo hệ thống",
                                badgeCount = unifiedBellBadgeCount,
                                buttonTestTag = "topbar_transfer_notifications_button",
                                badgeTestTag = "topbar_transfer_notifications_badge",
                                onClick = {
                                    HrpHaptics.tick(hapticFeedback)
                                    viewModel.loadTransferNotifications(actorOverride = authenticatedActor)
                                    viewModel.loadCrmNotifications(actorOverride = authenticatedActor)
                                    viewModel.loadAssetNotifications(actorOverride = authenticatedActor)
                                    transferNotifDialogOpen = true
                                }
                            )
                        }

                        HrpTopBarBadgedActionButton(
                            icon = Icons.Outlined.Newspaper,
                            contentDescription = "Bản tin",
                            badgeCount = unreadBulletinCount,
                            buttonTestTag = "topbar_bulletin_button",
                            badgeTestTag = "topbar_bulletin_badge",
                            onClick = {
                                HrpHaptics.tick(hapticFeedback)
                                bulletinDialogInitialId = null
                                bulletinDialogOpen = true
                            }
                        )

                        HrpTopBarBadgedActionButton(
                            icon = Icons.Default.AccessAlarm,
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
                    items = bottomBarItems,
                    selectedId = selectedBottomSlot,
                    onSelect = { slot ->
                        when (slot) {
                            is BottomBarSlot.Destination -> {
                                if (slot.destination != currentDestination) {
                                    viewModel.navigateTo(slot.destination)
                                }
                            }
                            BottomBarSlot.More -> {
                                moreOverflowSheetOpen = true
                            }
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
                    val activeSaCtx = salaryAdvanceContext
                    if (salaryAdvanceDialogOpen &&
                        activeSaCtx != null &&
                        SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(activeSaCtx)
                    ) {
                        SalaryAdvanceWorkspaceScreen(
                            viewModel = viewModel,
                            context = activeSaCtx
                        )
                    } else when (currentDestination) {
                        MainDestination.DASHBOARD -> {
                            DashboardScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel,
                                onQuickCheckInClick = { viewModel.navigateTo(MainDestination.ATTENDANCE) },
                                onQuickDailyReportClick = { viewModel.navigateTo(MainDestination.WORK_REPORTS) },
                                onOpenBulletins = {
                                    bulletinDialogInitialId = null
                                    bulletinDialogOpen = true
                                }
                            )
                        }

                        MainDestination.CRM -> {
                            CrmHubScreen(
                                actor = authenticatedActor,
                                viewModel = viewModel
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
                                onBackToDashboard = { viewModel.navigateTo(MainDestination.DASHBOARD) },
                                hostSalaryAdvanceAtRoot = true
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
            UnifiedNotificationsDialog(
                transferItems = transferNotifications,
                transferUnreadCount = transferNotificationUnreadCount,
                crmItems = crmNotifications,
                crmUnreadCount = crmNotificationUnreadCount,
                isPureBodViewer = isPureBodViewer,
                onDismiss = { transferNotifDialogOpen = false },
                onMarkAllRead = { viewModel.markAllUnifiedNotificationsRead() },
                onClickTransferItem = { notif ->
                    transferNotifDialogOpen = false
                    viewModel.openTransferNotificationDeepLink(notif)
                },
                onClickCrmItem = { notif ->
                    transferNotifDialogOpen = false
                    viewModel.openCrmNotificationDeepLink(notif)
                },
                onApproveTemporaryLoan = { notif ->
                    notif.targetEntryId?.takeIf { it.isNotBlank() }?.let { targetId ->
                        transferNotifDialogOpen = false
                        viewModel.submitTemporaryLoanDecision(
                            targetEntryId = targetId,
                            decision = "APPROVE",
                            notificationId = notif.notificationId
                        )
                    }
                },
                onRejectTemporaryLoan = { notif ->
                    transferNotifDialogOpen = false
                    viewModel.openTransferNotificationDeepLink(notif)
                },
                loanDecisionBusy = temporaryLoanDecisionBusy,
                assetItems = assetNotifications,
                assetUnreadCount = assetNotificationUnreadCount,
                unacknowledgedAssetsCount = myAssetsUnacknowledgedCount,
                onClickAssetItem = { notif ->
                    if (!notif.isRead) {
                        viewModel.markAssetNotificationRead(notif.notificationId)
                    }
                    transferNotifDialogOpen = false
                    viewModel.openMyAssetsSheet()
                },
                onOpenMyAssets = {
                    transferNotifDialogOpen = false
                    viewModel.openMyAssetsSheet()
                }
            )
        }

        temporaryLoanDecisionTarget?.let { loanTarget ->
            TemporaryLoanDecisionDialog(
                target = loanTarget,
                busy = temporaryLoanDecisionBusy,
                onDismiss = { viewModel.dismissTemporaryLoanDecisionTarget() },
                onApprove = { note ->
                    viewModel.submitTemporaryLoanDecision(
                        targetEntryId = loanTarget.targetEntryId,
                        decision = "APPROVE",
                        note = note,
                        notificationId = loanTarget.notificationId
                    )
                },
                onReject = { note ->
                    viewModel.submitTemporaryLoanDecision(
                        targetEntryId = loanTarget.targetEntryId,
                        decision = "REJECT",
                        note = note,
                        notificationId = loanTarget.notificationId
                    )
                }
            )
        }

        if (moreOverflowSheetOpen && overflowDestinations.isNotEmpty()) {
            val overflowSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { moreOverflowSheetOpen = false },
                sheetState = overflowSheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("bottom_nav_more_overflow_sheet"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Phân hệ khác",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    overflowDestinations.forEach { dest ->
                        val (selectedIcon, _) = iconsForDestination(dest)
                        val isSelected = currentDestination == dest
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .hrpMutedTile(
                                    cornerRadius = 12.dp,
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        SemanticColors.SurfaceSubtle
                                    }
                                )
                                .clickable {
                                    moreOverflowSheetOpen = false
                                    if (dest != currentDestination) {
                                        viewModel.navigateTo(dest)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("overflow_nav_${dest.route}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = selectedIcon,
                                contentDescription = dest.label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (canShowSalaryAdvanceShortcut) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .hrpMutedTile(
                                    cornerRadius = 12.dp,
                                    containerColor = SemanticColors.SurfaceSubtle
                                )
                                .clickable {
                                    moreOverflowSheetOpen = false
                                    viewModel.openSalaryAdvanceDialog()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("overflow_nav_salary_advance"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Ứng lương NLĐ",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Ứng lương NLĐ",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .hrpMutedTile(
                                cornerRadius = 12.dp,
                                containerColor = if (myAssetsUnacknowledgedCount > 0) {
                                    SemanticColors.WarningBg
                                } else {
                                    SemanticColors.SurfaceSubtle
                                }
                            )
                            .clickable {
                                moreOverflowSheetOpen = false
                                viewModel.openMyAssetsSheet()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("overflow_nav_my_assets"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Tài sản của tôi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Tài sản của tôi",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (myAssetsUnacknowledgedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SemanticColors.ErrorBg
                            ) {
                                Text(
                                    text = "$myAssetsUnacknowledgedCount chờ ký nhận",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.ErrorText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        if (myAssetsSheetOpen) {
            MyAssetsBottomSheet(
                holdingsPayload = myAssetHoldings,
                loading = myAssetsLoading,
                errorMessage = myAssetsError,
                activeTab = myAssetsActiveTab,
                acknowledgingHoldingId = myAssetsAcknowledgingHoldingId,
                assetNotifications = assetNotifications,
                assetUnreadCount = assetNotificationUnreadCount,
                onSelectTab = { viewModel.selectMyAssetsTab(it) },
                onRefresh = { viewModel.loadMyAssetsAndNotifications(actorOverride = authenticatedActor) },
                onAcknowledgeHolding = { viewModel.acknowledgeAssetHolding(it) },
                onClickNotification = { notif ->
                    if (!notif.isRead) {
                        viewModel.markAssetNotificationRead(notif.notificationId)
                    }
                    viewModel.selectMyAssetsTab("ACTIVE")
                },
                onMarkAllNotificationsRead = { viewModel.markAllAssetNotificationsRead() },
                onDismiss = { viewModel.closeMyAssetsSheet() }
            )
        }

        activeCrmQuickLogTarget?.let { target ->
            CrmQuickLogBottomSheet(
                target = target,
                canManageCrm = crmAccess?.canManageCrm == true || homeSummary?.capabilities?.canManageCrm == true,
                busy = crmMutationBusy,
                onSubmit = { input ->
                    viewModel.submitCrmContactAttempt(target.careCycleId, input)
                },
                onDismiss = { viewModel.dismissCrmQuickLog() }
            )
        }
    }
}

/**
 * Borderless 44dp calm top-bar icon button with muted slate icon;
 * brand accent is reserved strictly for the unread count badge when `badgeCount > 0`.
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
        modifier = Modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(buttonTestTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = SemanticColors.TextSecondary,
                modifier = Modifier.size(21.dp)
            )
        }

        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 4.dp)
                    .testTag(badgeTestTag)
            ) {
                Text(
                    text = badgeCount.coerceAtMost(99).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp).tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                )
            }
        }
    }
}
