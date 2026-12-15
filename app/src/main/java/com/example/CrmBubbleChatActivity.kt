package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import com.example.data.CrmPushContract
import com.example.data.CrmPushNotificationManager
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpFloatingBannerOverlay
import com.example.ui.components.hrpCardSurface
import com.example.ui.screens.CrmInboxThreadPane
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow

class CrmBubbleChatActivity : ComponentActivity() {

    private val targetConversationId = MutableStateFlow<String?>(null)
    private val targetCareCycleId = MutableStateFlow<String?>(null)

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
        extractTargetExtras(intent)
        val initialConvId = targetConversationId.value
        if (initialConvId.isNullOrBlank()) {
            finish()
            return
        }
        CrmPushNotificationManager.cancelConversationNotification(this, initialConvId)

        setContent {
            val viewModel: MiniBiViewModel = viewModel()
            val themeId by viewModel.themeId.collectAsStateWithLifecycle()
            val convId by targetConversationId.collectAsStateWithLifecycle()
            val cycleId by targetCareCycleId.collectAsStateWithLifecycle()

            LaunchedEffect(viewModel) {
                Coil.setImageLoader(viewModel.imageLoader)
            }

            MyApplicationTheme(themeId = themeId) {
                CrmBubbleChatRoot(
                    conversationId = convId.orEmpty(),
                    viewModel = viewModel,
                    onCloseBubble = { finish() },
                    onOpenFullApp = { overrideCycleId ->
                        val openIntent = CrmPushNotificationManager.buildMainActivityConversationIntent(
                            context = this,
                            conversationId = convId.orEmpty(),
                            careCycleId = overrideCycleId ?: cycleId
                        )
                        startActivity(openIntent)
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTargetExtras(intent)
        targetConversationId.value?.takeIf { it.isNotBlank() }?.let { convId ->
            CrmPushNotificationManager.cancelConversationNotification(this, convId)
        }
    }

    private fun extractTargetExtras(intent: Intent?) {
        val convId = intent?.getStringExtra(CrmPushContract.EXTRA_CONVERSATION_ID)?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: intent?.data?.lastPathSegment?.trim()?.takeIf { it.isNotEmpty() }
        val cycleId = intent?.getStringExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID)?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (convId != null) {
            targetConversationId.value = convId
        }
        if (cycleId != null) {
            targetCareCycleId.value = cycleId
        }
    }
}

@Composable
internal fun CrmBubbleChatRoot(
    conversationId: String,
    viewModel: MiniBiViewModel,
    onCloseBubble: () -> Unit,
    onOpenFullApp: (careCycleId: String?) -> Unit
) {
    val sessionBootstrapping by viewModel.sessionBootstrapping.collectAsStateWithLifecycle()
    val actor by viewModel.currentActor.collectAsStateWithLifecycle()
    val crmAccess by viewModel.crmAccess.collectAsStateWithLifecycle()
    val crmAccessError by viewModel.crmAccessError.collectAsStateWithLifecycle()
    val crmUnavailable by viewModel.crmUnavailable.collectAsStateWithLifecycle()
    val catalogs by viewModel.crmCatalogs.collectAsStateWithLifecycle()
    val activeConvId by viewModel.crmInboxActiveConversationId.collectAsStateWithLifecycle()
    val thread by viewModel.crmInboxActiveThread.collectAsStateWithLifecycle()
    val threadLoading by viewModel.crmInboxThreadLoading.collectAsStateWithLifecycle()
    val threadError by viewModel.crmInboxThreadError.collectAsStateWithLifecycle()
    val sendingMessage by viewModel.crmInboxSendingMessage.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.crmMutationBusy.collectAsStateWithLifecycle()
    val windowExpiredAlert by viewModel.crmInboxWindowExpiredAlert.collectAsStateWithLifecycle()
    val protectedReassignBanner by viewModel.crmInboxProtectedReassignBanner.collectAsStateWithLifecycle()
    val quickReplies by viewModel.crmInboxQuickReplies.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val bannerIsError by viewModel.statusBannerIsError.collectAsStateWithLifecycle()

    LaunchedEffect(sessionBootstrapping, actor?.appUserId, crmAccess, crmAccessError, conversationId) {
        if (sessionBootstrapping) return@LaunchedEffect
        val currentActor = actor ?: return@LaunchedEffect
        if (currentActor.isPartner) return@LaunchedEffect
        val access = crmAccess
        if (access == null && !crmUnavailable && crmAccessError.isNullOrBlank()) {
            viewModel.loadCrmAccess(actorOverride = currentActor)
            return@LaunchedEffect
        }
        if (access != null && access.canAccess && access.canOperateLeads && !access.isPureBodViewer) {
            viewModel.loadCrmCatalogsIfNeeded(currentActor)
            if (activeConvId != conversationId || thread == null) {
                viewModel.selectCrmInboxConversation(conversationId)
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("crm_bubble_chat_root"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            val currentActor = actor
            val access = crmAccess
            when {
                sessionBootstrapping || (currentActor != null && !currentActor.isPartner && access == null && !crmUnavailable && crmAccessError.isNullOrBlank()) -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Đang mở hội thoại…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                currentActor == null || currentActor.isPartner -> {
                    CrmBubbleFallbackCard(
                        title = "Phiên đăng nhập chưa sẵn sàng",
                        subtitle = "Mở ứng dụng HRP BI để đăng nhập và tiếp tục trả lời khách hàng.",
                        onOpenFullApp = { onOpenFullApp(null) }
                    )
                }

                access == null && !crmUnavailable && !crmAccessError.isNullOrBlank() -> {
                    CrmBubbleFallbackCard(
                        title = "Không thể tải hội thoại",
                        subtitle = crmAccessError ?: "Mất kết nối máy chủ. Vui lòng thử lại.",
                        onRetry = { viewModel.loadCrmAccess(actorOverride = currentActor, force = true) },
                        onOpenFullApp = { onOpenFullApp(null) }
                    )
                }

                access == null || !access.canAccess || !access.canOperateLeads || access.isPureBodViewer -> {
                    CrmBubbleFallbackCard(
                        title = "Không có quyền Hộp thư CRM",
                        subtitle = "Tài khoản hiện tại không có quyền thao tác trực tiếp trên hội thoại này.",
                        onOpenFullApp = { onOpenFullApp(null) }
                    )
                }

                else -> {
                    CrmInboxThreadPane(
                        modifier = Modifier.fillMaxSize(),
                        conversationId = conversationId,
                        access = access,
                        catalogs = catalogs,
                        thread = thread,
                        loading = threadLoading,
                        error = threadError,
                        sendingMessage = sendingMessage,
                        mutationBusy = mutationBusy,
                        windowExpiredAlert = windowExpiredAlert,
                        protectedReassignBanner = protectedReassignBanner,
                        quickReplies = quickReplies,
                        viewModel = viewModel,
                        onBackClick = onCloseBubble,
                        onOpenFullAppClick = { onOpenFullApp(thread?.cycle?.careCycleId) },
                        onOpenLead360ClickOverride = { cycleId -> onOpenFullApp(cycleId) }
                    )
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

@Composable
private fun CrmBubbleFallbackCard(
    title: String,
    subtitle: String,
    onRetry: (() -> Unit)? = null,
    onOpenFullApp: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("crm_bubble_retry_access_button")
                ) {
                    Text("Thử lại")
                }
            }
            if (onRetry != null) {
                OutlinedButton(
                    onClick = onOpenFullApp,
                    modifier = Modifier.testTag("crm_bubble_fallback_open_app_button")
                ) {
                    Text("Mở ứng dụng HRP BI")
                }
            } else {
                Button(
                    onClick = onOpenFullApp,
                    modifier = Modifier.testTag("crm_bubble_fallback_open_app_button")
                ) {
                    Text("Mở ứng dụng HRP BI")
                }
            }
        }
    }
}
