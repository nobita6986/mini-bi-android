package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorScope
import com.example.data.AppActor
import com.example.data.BackendHttpClient
import com.example.data.CrmAccess
import com.example.data.CrmFirebaseMessagingService
import com.example.data.CrmInboxContract
import com.example.data.CrmPushContract
import com.example.data.CrmPushForegroundEvent
import com.example.data.CrmPushNotificationManager
import com.example.data.CrmPushReplyReceiver
import com.example.data.CrmPushRuntimeBridge
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PartnerAccount
import com.example.data.PushDeviceStateStore
import com.example.data.PushDeviceSyncManager
import com.example.ui.MiniBiViewModel
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Cookie
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrmPushAndBubblesContractTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private val tempFiles = mutableListOf<File>()
    private val activeRepos = mutableListOf<MiniBiRepository>()
    private val activeViewModels = mutableListOf<MiniBiViewModel>()

    private val disallowedAuthorityHeaders = listOf(
        "x-app-user-id",
        "x-actor-id",
        "x-auth-subject",
        "x-user-id",
        "x-capabilities",
        "x-scope",
        "x-authority-source",
        "x-department-id",
        "x-department-key",
        "x-approver-id"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        CrmPushRuntimeBridge.clearForTest()
        CrmPushNotificationManager.clearStateForTest()
        CrmPushNotificationManager.cancelAllCrmNotificationsAndShortcuts(context)
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        activeViewModels.asReversed().forEach { runCatching { it.cancelScopeForTest() } }
        activeViewModels.clear()
        activeRepos.asReversed().forEach { runCatching { it.closeForTest() } }
        activeRepos.clear()
        MiniBiRepository.testSharedInstanceOverride = null
        CrmPushRuntimeBridge.clearForTest()
        CrmPushNotificationManager.cancelAllCrmNotificationsAndShortcuts(context)
        CrmPushNotificationManager.clearStateForTest()
        runCatching { server.shutdown() }
        runCatching { database.close() }
        tempFiles.forEach { runCatching { it.delete() } }
        tempFiles.clear()
    }

    private fun newTempFile(prefix: String, suffix: String): File {
        val f = File(context.cacheDir, "${prefix}_${System.nanoTime()}$suffix")
        tempFiles.add(f)
        return f
    }

    private fun createRepository(
        fcmTokenProvider: suspend () -> String? = { PushDeviceSyncManager.fetchFirebaseMessagingTokenSafely(context) },
        pushStateFile: File = newTempFile("push_state", ".enc"),
        seedCookie: Boolean = true
    ): MiniBiRepository {
        val repo = MiniBiRepository(
            context = context,
            database = database,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = newTempFile("push_cookie", ".enc"),
            timeAnchorStorageFile = newTempFile("push_anchor", ".enc"),
            savedCredentialsStorageFile = newTempFile("push_saved", ".enc"),
            directEntryDraftsStorageFile = newTempFile("push_drafts", ".enc"),
            preferencesStorageFile = newTempFile("push_prefs", ".preferences_pb"),
            cookieCipher = JvmAes256GcmCookieCipher(),
            pushDeviceStateStorageFile = pushStateFile,
            fcmTokenProvider = fcmTokenProvider
        )
        if (seedCookie) {
            repo.cookieJar.saveFromResponse(
                server.url("/api/auth/session"),
                listOf(
                    Cookie.Builder()
                        .name("mini_bi_sid")
                        .value("sid_push_test_1")
                        .hostOnlyDomain(server.hostName)
                        .path("/")
                        .expiresAt(System.currentTimeMillis() + 3_600_000L)
                        .build()
                )
            )
        }
        activeRepos.add(repo)
        return repo
    }

    private fun assertZeroDisallowedHeaders(request: RecordedRequest) {
        disallowedAuthorityHeaders.forEach { header ->
            assertNull("Disallowed authority header '$header' must NEVER be sent", request.getHeader(header))
        }
    }

    private fun sampleHrpActor(id: String = "11111111-2222-4333-8444-555555555501"): AppActor = AppActor(
        appUserId = id,
        displayName = "Tư vấn viên An",
        capabilities = listOf("entry_own"),
        scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
        selfRecruiterSuggestion = null
    )

    @Test
    fun `pushDevices register dedupe tokenRotation logoutBeforeCookieClear serverSwitch and 401Cleanup matchPR112Contract`() = runBlocking {
        val recorded = java.util.Collections.synchronizedList(mutableListOf<Triple<String, RecordedRequest, String>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                recorded.add(Triple(request.method.orEmpty(), request, body))
                val path = request.path.orEmpty()
                return when {
                    path == "/api/push/devices" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"registered":true}}""")
                    path.startsWith("/api/push/devices?") && request.method == "DELETE" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                    path == "/api/auth/logout" && request.method == "POST" ->
                        MockResponse().setResponseCode(204)
                    path == "/api/test-401" ->
                        MockResponse().setResponseCode(401).setBody("""{"ok":false,"code":"AUTH_UNAUTHENTICATED"}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val pushStateFile = newTempFile("push_persist", ".enc")
        val cipher = JvmAes256GcmCookieCipher()
        var currentToken = "fcm_token_alpha_001"
        val repo = createRepository(
            fcmTokenProvider = { currentToken },
            pushStateFile = pushStateFile
        )
        val expectedOrigin = BackendHttpClient.extractOrigin(server.url("/"))
        val actor = sampleHrpActor()
        val agentAccess = CrmAccess(canAccess = true, roles = listOf("CRM_AGENT"), canOperateLeads = true)

        // 1. Register device -> exact PR #112 JSON payload + Origin + Cookie + X-App-* + 0 disallowed headers
        val firstSynced = repo.pushDeviceSyncManager.syncDeviceRegistration(actor = actor, crmAccess = agentAccess)
        assertTrue(firstSynced)
        val deviceId = repo.pushDeviceSyncManager.getDeviceId()
        assertTrue(deviceId.length >= 32)

        val postCall1 = recorded.single { it.first == "POST" && it.second.path == "/api/push/devices" }
        assertEquals(expectedOrigin, postCall1.second.getHeader("Origin"))
        assertEquals("mini_bi_sid=sid_push_test_1", postCall1.second.getHeader("Cookie"))
        assertEquals(BuildConfig.VERSION_NAME, postCall1.second.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), postCall1.second.getHeader("X-App-Build"))
        assertEquals("vn.hrpartner.bi", postCall1.second.getHeader("X-App-Id"))
        assertZeroDisallowedHeaders(postCall1.second)

        val postJson = JSONObject(postCall1.third)
        assertEquals("android_fcm", postJson.getString("platform"))
        assertEquals(deviceId, postJson.getString("device_id"))
        assertEquals("fcm_token_alpha_001", postJson.getString("push_token"))
        assertEquals("vn.hrpartner.bi", postJson.getString("app_bundle_id"))
        assertEquals(BuildConfig.VERSION_NAME, postJson.getString("app_version"))

        // Verify encrypted persistence on disk (plaintext UUID/token must NOT leak on disk)
        val rawEncryptedBytes = pushStateFile.readBytes().toString(Charsets.UTF_8)
        assertFalse(rawEncryptedBytes.contains(deviceId))
        assertFalse(rawEncryptedBytes.contains("fcm_token_alpha_001"))
        val reloadedStore = PushDeviceStateStore(storageFile = pushStateFile, cipher = cipher)
        assertEquals(deviceId, reloadedStore.getOrCreateDeviceId())

        // 2. Dedupe by (serverHost, appUserId, pushToken) -> second identical sync makes 0 duplicate POSTs
        val deduped = repo.pushDeviceSyncManager.syncDeviceRegistration(actor = actor, crmAccess = agentAccess)
        assertFalse(deduped)
        assertEquals(1, recorded.count { it.first == "POST" && it.second.path == "/api/push/devices" })

        // 3. Token rotation via onNewFcmToken -> sends new POST with rotated token
        currentToken = "fcm_token_beta_002"
        val rotated = repo.pushDeviceSyncManager.onNewFcmToken(currentToken, crmAccessOverride = agentAccess)
        assertTrue(rotated)
        assertEquals(2, recorded.count { it.first == "POST" && it.second.path == "/api/push/devices" })
        val postJson2 = JSONObject(recorded.last { it.first == "POST" && it.second.path == "/api/push/devices" }.third)
        assertEquals("fcm_token_beta_002", postJson2.getString("push_token"))
        assertEquals(deviceId, postJson2.getString("device_id"))

        // 4. Logout MUST call DELETE /api/push/devices BEFORE POST /api/auth/logout while cookie is STILL present,
        //    and MUST cancel all CRM notifications & dynamic shortcuts while preserving stable device_id!
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to "conv_logout_clear_1",
                    "channel_kind" to "ZALO_OA",
                    "sender_name" to "Nguyễn Văn A",
                    "message_preview" to "Chào shop",
                    "unread_count" to "2",
                    "conversation_unread_count" to "2",
                    "can_quick_reply" to "true"
                )
            )!!
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        assertNotNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv_logout_clear_1")))

        recorded.clear()
        repo.logout()

        val deleteIdx = recorded.indexOfFirst { it.first == "DELETE" && it.second.path.orEmpty().startsWith("/api/push/devices?") }
        val logoutIdx = recorded.indexOfFirst { it.first == "POST" && it.second.path == "/api/auth/logout" }
        assertTrue("DELETE /api/push/devices must be called on logout", deleteIdx >= 0)
        assertTrue("POST /api/auth/logout must be called on logout", logoutIdx >= 0)
        assertTrue("DELETE /api/push/devices MUST run BEFORE POST /api/auth/logout", deleteIdx < logoutIdx)

        val deleteReq = recorded[deleteIdx].second
        assertEquals("/api/push/devices?platform=android_fcm&device_id=$deviceId", deleteReq.path)
        assertEquals(expectedOrigin, deleteReq.getHeader("Origin"))
        assertEquals("mini_bi_sid=sid_push_test_1", deleteReq.getHeader("Cookie"))
        assertZeroDisallowedHeaders(deleteReq)

        // Notifications & dynamic CRM shortcuts cleared; device_id preserved across logout!
        assertNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv_logout_clear_1")))
        assertNull(shadowNm.getNotification(CrmPushContract.SUMMARY_NOTIFICATION_ID))
        assertTrue(
            ShortcutManagerCompat.getDynamicShortcuts(context).none {
                it.id.startsWith(CrmPushContract.SHORTCUT_ID_PREFIX)
            }
        )
        assertEquals("Stable device_id must survive logout", deviceId, repo.pushDeviceSyncManager.getDeviceId())

        // 5. 401 session invalidation triggers best-effort DELETE /api/push/devices before cookie wipe
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_before_401")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        assertTrue(repo.pushDeviceSyncManager.syncDeviceRegistration(actor = actor, crmAccess = agentAccess))
        recorded.clear()
        runCatching { repo.httpClient.getJson("/api/test-401", clearSessionOn401 = true) }
        val deleteOn401 = recorded.firstOrNull { it.first == "DELETE" && it.second.path.orEmpty().startsWith("/api/push/devices?") }
        assertNotNull("401 session clear must best-effort unregister active push device", deleteOn401)
        assertEquals("mini_bi_sid=sid_before_401", deleteOn401!!.second.getHeader("Cookie"))

        // 6. Server URL switch triggers best-effort DELETE /api/push/devices against OLD server
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_before_switch")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        assertTrue(repo.pushDeviceSyncManager.syncDeviceRegistration(actor = actor, crmAccess = agentAccess))
        recorded.clear()
        val switchRes = repo.setServerUrl("https://bi2.hrpartner.vn")
        assertTrue(switchRes.isSuccess)
        assertTrue(
            "Server URL change must unregister push device from old host",
            recorded.any { it.first == "DELETE" && it.second.path == "/api/push/devices?platform=android_fcm&device_id=$deviceId" }
        )
    }

    @Test
    fun `partnerAndCrmBodViewer makeZeroCallsToPushDevices andReceiveZeroFcmNotifications`() = runBlocking {
        val pushPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val bodUserId = "77777777-2222-4333-8444-555555555577"

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (path.startsWith("/api/push")) {
                    pushPaths.add("${request.method} $path")
                }
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$bodUserId","display_name":"Ban Giám Đốc","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_BOD_VIEWER"],"can_operate_leads":false,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_resolve_disputes":false,"can_view_bod_analytics":true}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { "fcm_token_bod_asset_push" })
        MiniBiRepository.testSharedInstanceOverride = repo

        // 1. Direct Partner check -> 0 calls
        val partnerActor = sampleHrpActor("88888888-2222-4333-8444-555555555588").copy(
            partnerAccount = PartnerAccount("VENDOR", "V01", "ACTIVE", false)
        )
        assertFalse(repo.pushDeviceSyncManager.syncDeviceRegistration(partnerActor, null))
        assertTrue(pushPaths.isEmpty())

        // 2. Direct CRM_BOD_VIEWER check -> registers FCM token on /api/push/devices (Migration #386 Asset Handover push),
        // while CrmPushContract.isEligibleForPush remains false for CRM-only notifications
        val bodActor = sampleHrpActor(bodUserId)
        val bodAccess = CrmAccess(
            canAccess = true,
            roles = listOf("CRM_BOD_VIEWER"),
            canOperateLeads = false,
            canManageCrm = false,
            canResolveDisputes = false,
            canViewBodAnalytics = true
        )
        assertTrue(bodAccess.isPureBodViewer)
        assertFalse(CrmPushContract.isEligibleForPush(bodActor, bodAccess))
        assertTrue(CrmPushContract.isEligibleForDevicePushRegistration(bodActor))
        assertTrue(repo.pushDeviceSyncManager.syncDeviceRegistration(bodActor, bodAccess))
        assertTrue(repo.pushDeviceSyncManager.onNewFcmToken("fcm_token_rotated", crmAccessOverride = bodAccess))
        assertEquals(listOf("POST /api/push/devices", "POST /api/push/devices"), pushPaths.toList())
        pushPaths.clear()

        // 3. Full MiniBiViewModel bootstrapSession -> loadCrmAccess (CRM_BOD_VIEWER) -> registers /api/push/devices
        val vm = MiniBiViewModel(context.applicationContext as Application, repo)
        activeViewModels.add(vm)
        var attempts = 0
        while ((vm.sessionBootstrapping.value || vm.currentActor.value == null || vm.crmAccess.value == null || pushPaths.isEmpty()) && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.currentActor.value)
        assertNotNull(vm.crmAccess.value)
        assertTrue(vm.crmAccess.value?.isPureBodViewer == true)
        assertTrue("CRM_BOD_VIEWER must register FCM token on /api/push/devices for Asset Handover push", pushPaths.contains("POST /api/push/devices"))

        // 4. Incoming CRM FCM message while CRM_BOD_VIEWER is active -> STILL 0 CRM notifications shown!
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to "conv_bod_blocked",
                "channel_kind" to "ZALO_OA",
                "sender_name" to "Khách Hàng Bí Mật",
                "message_preview" to "SĐT 0912345678",
                "unread_count" to "1",
                "can_quick_reply" to "true"
            )
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNull(Shadows.shadowOf(nm).getNotification(CrmPushContract.notificationIdForConversation("conv_bod_blocked")))

        // 5. Incoming Asset Handover FCM message while CRM_BOD_VIEWER is active -> delivered cleanly!
        val bodAssetMap = mapOf(
            "event_type" to "asset_handover_pending",
            "asset_id" to "aaaaaaaa-0000-4000-8000-000000000001",
            "asset_code" to "TS-BOD-01",
            "holding_id" to "bbbbbbbb-0000-4000-8000-000000000002",
            "title" to "Bàn giao tài sản mới",
            "body" to "MacBook Pro M4 bàn giao cho Ban Giám Đốc"
        )
        CrmFirebaseMessagingService.handleFcmDataMessage(context, bodAssetMap)
        val bodAssetParsed = CrmPushContract.parseAssetFcmDataPayload(bodAssetMap)!!
        assertNotNull(Shadows.shadowOf(nm).getNotification(CrmPushContract.notificationIdForAssetPush(bodAssetParsed)))
    }

    @Test
    fun `fcmPayloadParser serverHostMatch andNoGoogleServicesJsonSafety workWithoutCrash`() = runBlocking {
        // 1. Safe when google-services.json is absent in CI / Robolectric
        assertTrue("CI & Robolectric run without google-services.json", FirebaseApp.getApps(context).isEmpty())
        val safeToken = PushDeviceSyncManager.fetchFirebaseMessagingTokenSafely(context)
        assertNull("Missing google-services.json must cleanly return null instead of crashing", safeToken)

        // 2. Parse all 3 FCM data-only event types + forward-compat unknown fields
        val msgPayload = CrmPushContract.parseFcmDataPayload(
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to "conv-101",
                "care_cycle_id" to "cycle-101",
                "channel_kind" to "ZALO_OA",
                "sender_name" to "Nguyễn Thị Hoa",
                "message_preview" to "Em muốn hỏi việc làm Samsung ạ",
                "message_id" to "msg-9001",
                "sent_at" to "2026-12-15T03:20:00Z",
                "unread_count" to "4",
                "conversation_unread_count" to "2",
                "can_quick_reply" to "true",
                "server_host" to "bi.hrpartner.vn",
                "future_backend_field" to "ignored_safely"
            )
        )
        assertNotNull(msgPayload)
        assertEquals("crm_inbox_message", msgPayload!!.eventType)
        assertEquals("conv-101", msgPayload.conversationId)
        assertEquals("cycle-101", msgPayload.careCycleId)
        assertEquals("ZALO_OA", msgPayload.channelKind)
        assertEquals("Nguyễn Thị Hoa", msgPayload.senderName)
        assertEquals("Em muốn hỏi việc làm Samsung ạ", msgPayload.messagePreview)
        assertEquals("msg-9001", msgPayload.messageId)
        assertEquals(4, msgPayload.unreadCount)
        assertEquals(2, msgPayload.conversationUnreadCount)
        assertTrue(msgPayload.canQuickReply)
        assertEquals("bi.hrpartner.vn", msgPayload.serverHost)

        val assignedPayload = CrmPushContract.parseFcmDataPayload(
            mapOf(
                "event_type" to "crm_inbox_assigned",
                "conversation_id" to "conv-102",
                "channel_kind" to "FACEBOOK_PAGE",
                "sender_name" to "Trần Văn Minh",
                "message_preview" to "Anh tư vấn giúp em",
                "unread_count" to "1",
                "conversation_unread_count" to "1",
                "can_quick_reply" to "false"
            )
        )
        assertNotNull(assignedPayload)
        assertEquals("crm_inbox_assigned", assignedPayload!!.eventType)
        assertEquals("FACEBOOK_PAGE", assignedPayload.channelKind)
        assertFalse(assignedPayload.canQuickReply)

        val syncPayload = CrmPushContract.parseFcmDataPayload(
            mapOf(
                "event_type" to "crm_inbox_sync",
                "conversation_id" to "conv-101",
                "unread_count" to "0",
                "conversation_unread_count" to "0",
                "sent_at" to "2026-12-15T03:25:00Z"
            )
        )
        assertNotNull(syncPayload)
        assertEquals("crm_inbox_sync", syncPayload!!.eventType)
        assertEquals(0, syncPayload.unreadCount)

        assertNull(CrmPushContract.parseFcmDataPayload(mapOf("event_type" to "unknown_event", "conversation_id" to "c1")))
        assertNull(CrmPushContract.parseFcmDataPayload(mapOf("event_type" to "crm_inbox_message")))

        // 3. Server host matching
        assertTrue(CrmPushContract.doesServerHostMatch("bi.hrpartner.vn", "https://bi.hrpartner.vn"))
        assertTrue(CrmPushContract.doesServerHostMatch("https://bi.hrpartner.vn:443", "https://bi.hrpartner.vn"))
        assertTrue(CrmPushContract.doesServerHostMatch(null, "https://bi.hrpartner.vn"))
        assertFalse(CrmPushContract.doesServerHostMatch("bi2.hrpartner.vn", "https://bi.hrpartner.vn"))
        assertFalse(CrmPushContract.doesServerHostMatch("127.0.0.1:9999", "http://127.0.0.1:8080"))
        assertTrue(CrmPushContract.doesServerHostMatch("127.0.0.1:8080", "http://127.0.0.1:8080"))
    }

    @Test
    fun `messagingStyle shortcut bubbleMetadata conditionalQuickReply syncClear andForegroundSuppression`() = runBlocking {
        val readCalls = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                if (request.path.orEmpty().endsWith("/read")) {
                    readCalls.add(request to body)
                }
                return MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}""")
            }
        }

        val repo = createRepository(fcmTokenProvider = { "fcm_tok_ui_1" })
        MiniBiRepository.testSharedInstanceOverride = repo
        val actor = sampleHrpActor()
        val access = CrmAccess(canAccess = true, roles = listOf("CRM_AGENT"), canOperateLeads = true)
        repo.pushDeviceSyncManager.recordSessionEligibility(actor, access)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        // 1. Message with can_quick_reply = "true" -> MessagingStyle + Shortcut + BubbleMetadata + RemoteInput + Badge
        val convQuickId = "conv-bubble-qr-1"
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to convQuickId,
                "care_cycle_id" to "cycle-qr-1",
                "channel_kind" to "ZALO_OA",
                "sender_name" to "Lê Thị Lan",
                "message_preview" to "Em muốn đi làm ngay tuần này ạ",
                "message_id" to "m_1",
                "sent_at" to "2026-12-15T03:10:00Z",
                "unread_count" to "5",
                "conversation_unread_count" to "2",
                "can_quick_reply" to "true",
                "server_host" to "${server.hostName}:${server.port}"
            )
        )

        // Verify notification channel configuration (IMPORTANCE_HIGH, badge enabled, bubbles allowed)
        val channel = nm.getNotificationChannel(CrmPushContract.CHANNEL_ID_CRM_INBOX)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertTrue(channel.canShowBadge())
        assertTrue(channel.canBubble())

        // Verify Dynamic long-lived ShortcutInfoCompat
        val expectedShortcutId = "crm_conv_$convQuickId"
        val dynamicShortcuts = ShortcutManagerCompat.getDynamicShortcuts(context)
        val shortcut = dynamicShortcuts.firstOrNull { it.id == expectedShortcutId }
        assertNotNull("Dynamic shortcut '$expectedShortcutId' must be published for Android 11+ Bubbles", shortcut)
        assertEquals("Lê Thị Lan", shortcut!!.shortLabel.toString())

        // Verify Notification MessagingStyle, BubbleMetadata, Badge, Group, Deep-link, AND RemoteInput
        val notifId1 = CrmPushContract.notificationIdForConversation(convQuickId)
        val notif1 = shadowNm.getNotification(notifId1)
        assertNotNull(notif1)
        assertEquals(expectedShortcutId, notif1!!.shortcutId)
        assertEquals(5, notif1.number)
        assertEquals(NotificationCompat.BADGE_ICON_SMALL, notif1.badgeIconType)
        assertEquals(CrmPushContract.GROUP_KEY_CRM_INBOX, notif1.group)

        val extractedStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notif1)
        assertNotNull("Notification must use NotificationCompat.MessagingStyle", extractedStyle)
        assertEquals(1, extractedStyle!!.messages.size)
        assertEquals("Em muốn đi làm ngay tuần này ạ", extractedStyle.messages.single().text.toString())

        val bubbleMeta = NotificationCompat.getBubbleMetadata(notif1)
        assertNotNull("Notification must attach BubbleMetadata for Android 11+ Chat Bubbles", bubbleMeta)
        assertEquals(640, bubbleMeta!!.desiredHeight)
        assertFalse(bubbleMeta.autoExpandBubble)
        assertFalse(bubbleMeta.isNotificationSuppressed)
        val bubbleShadowPi = Shadows.shadowOf(bubbleMeta.intent)
        assertEquals(CrmBubbleChatActivity::class.java.name, bubbleShadowPi.savedIntent.component?.className)
        assertEquals(convQuickId, bubbleShadowPi.savedIntent.getStringExtra(CrmPushContract.EXTRA_CONVERSATION_ID))

        val contentShadowPi = Shadows.shadowOf(notif1.contentIntent)
        assertEquals(MainActivity::class.java.name, contentShadowPi.savedIntent.component?.className)
        assertEquals(convQuickId, contentShadowPi.savedIntent.getStringExtra(CrmPushContract.EXTRA_CONVERSATION_ID))

        // Quick Reply action with RemoteInput("key_crm_quick_reply") + EXTRA_SERVER_HOST MUST exist when can_quick_reply == true
        assertEquals(1, notif1.actions?.size ?: 0)
        val replyAction = notif1.actions!!.single()
        assertEquals(1, replyAction.remoteInputs?.size ?: 0)
        assertEquals(CrmPushContract.KEY_CRM_QUICK_REPLY, replyAction.remoteInputs!![0].resultKey)
        assertEquals("Trả lời nhanh...", replyAction.remoteInputs!![0].label.toString())
        val replyShadowPi = Shadows.shadowOf(replyAction.actionIntent)
        assertEquals(
            "${server.hostName}:${server.port}",
            replyShadowPi.savedIntent.getStringExtra(CrmPushContract.EXTRA_SERVER_HOST)
        )

        // Summary notification exists
        assertNotNull(shadowNm.getNotification(CrmPushContract.SUMMARY_NOTIFICATION_ID))

        // 2. Message with can_quick_reply = "false" -> NO RemoteInput / Quick Reply action attached!
        val convNoQrId = "conv-no-qr-2"
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_assigned",
                "conversation_id" to convNoQrId,
                "channel_kind" to "FACEBOOK_PAGE",
                "sender_name" to "Phạm Văn Tùng",
                "message_preview" to "Hội thoại mới được giao",
                "unread_count" to "6",
                "conversation_unread_count" to "1",
                "can_quick_reply" to "false",
                "server_host" to "${server.hostName}:${server.port}"
            )
        )
        val notif2 = shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convNoQrId))
        assertNotNull(notif2)
        assertTrue(
            "can_quick_reply=false must NOT attach any RemoteInput / Quick Reply action",
            notif2!!.actions.isNullOrEmpty()
        )
        assertNotNull("BubbleMetadata still attached when can_quick_reply=false", NotificationCompat.getBubbleMetadata(notif2))

        // 3. Mismatched server_host -> ignored completely (0 notifications)
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to "conv-wrong-host",
                "sender_name" to "Wrong Host",
                "message_preview" to "Should ignore",
                "unread_count" to "1",
                "server_host" to "other-host.invalid"
            )
        )
        assertNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv-wrong-host")))

        // 4. crm_inbox_sync with unread_count > 0 cancels ONLY that conversation; unread_count == 0 clears entire CRM group!
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_sync",
                "conversation_id" to convQuickId,
                "unread_count" to "1",
                "sent_at" to "2026-12-15T03:12:00Z",
                "server_host" to "${server.hostName}:${server.port}"
            )
        )
        assertNull(shadowNm.getNotification(notifId1))
        assertNotNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convNoQrId)))

        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_sync",
                "conversation_id" to convNoQrId,
                "unread_count" to "0",
                "sent_at" to "2026-12-15T03:15:00Z",
                "server_host" to "${server.hostName}:${server.port}"
            )
        )
        assertNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convNoQrId)))
        assertNull("unread_count == 0 MUST clear CRM summary notification", shadowNm.getNotification(CrmPushContract.SUMMARY_NOTIFICATION_ID))

        // 5. Foreground suppression: when conversation is open in foreground -> 0 banner + emits RefreshConversation + calls POST .../read
        val fgConvId = "conv-fg-active-3"
        CrmPushRuntimeBridge.registerForegroundConversation("test_owner_fg", fgConvId)
        val eventDeferred = async {
            withTimeout(3_000) {
                CrmPushRuntimeBridge.events.first { it is CrmPushForegroundEvent.RefreshConversation }
            }
        }
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to fgConvId,
                "sender_name" to "Đang Mở Chat",
                "message_preview" to "Tin mới khi đang xem",
                "sent_at" to "2026-12-15T03:18:00Z",
                "unread_count" to "1",
                "can_quick_reply" to "true",
                "server_host" to "${server.hostName}:${server.port}"
            )
        )
        assertNull(
            "Foreground active conversation MUST NOT post a redundant notification banner",
            shadowNm.getNotification(CrmPushContract.notificationIdForConversation(fgConvId))
        )
        val emitted = eventDeferred.await() as CrmPushForegroundEvent.RefreshConversation
        assertEquals(fgConvId, emitted.conversationId)
        assertTrue(readCalls.any { it.first.path == "/api/crm/inbox/conversations/$fgConvId/read" })
        val readBody = JSONObject(readCalls.last().second)
        assertEquals("2026-12-15T03:18:00Z", readBody.getString("read_through_at"))
        assertZeroDisallowedHeaders(readCalls.last().first)
    }

    @Test
    fun `crmPushReplyReceiver sendsHeaderOnlyIdempotencyKey updatesLocalReadStore andUpdatesMessagingStyle`() = runBlocking {
        val convId = "conv-reply-receiver-1"
        val recorded = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())
        var failWithWindowExpired = false

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                recorded.add(request to body)
                val path = request.path.orEmpty()
                return when {
                    path == "/api/crm/inbox/conversations/$convId/messages" && request.method == "POST" -> {
                        if (failWithWindowExpired) {
                            MockResponse().setResponseCode(400).setBody(
                                """{"ok":false,"code":"CRM_WINDOW_EXPIRED","message":"Window expired"}"""
                            )
                        } else {
                            MockResponse().setResponseCode(201).setBody(
                                """{"ok":true,"data":{"conversation_id":"$convId","replayed":false,"message":{"message_id":"m_qr_out_1","direction":"OUTBOUND_AGENT","content_type":"TEXT","body_text":"Dạ em hỗ trợ anh ngay ạ","delivery_status":"SENT","created_at":"2026-12-15T03:22:00Z"}}}"""
                            )
                        }
                    }
                    path == "/api/crm/inbox/conversations/$convId/read" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { "fcm_tok_qr" })
        MiniBiRepository.testSharedInstanceOverride = repo
        val actor = sampleHrpActor()
        val access = CrmAccess(canAccess = true, roles = listOf("CRM_AGENT"), canOperateLeads = true)
        repo.pushDeviceSyncManager.recordSessionEligibility(actor, access)

        // Post initial customer notification
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to convId,
                    "channel_kind" to "ZALO_OA",
                    "sender_name" to "Nguyễn Văn Hùng",
                    "message_preview" to "Bên mình còn tuyển không ạ?",
                    "sent_at" to "2026-12-15T03:20:00Z",
                    "unread_count" to "1",
                    "can_quick_reply" to "true"
                )
            )!!
        )

        val ok = CrmPushReplyReceiver.executeQuickReply(
            context = context,
            conversationId = convId,
            rawReplyText = "Dạ em hỗ trợ anh ngay ạ",
            senderName = "Nguyễn Văn Hùng",
            channelKind = "ZALO_OA"
        )
        assertTrue(ok)

        val expectedOrigin = BackendHttpClient.extractOrigin(server.url("/"))
        val msgCall = recorded.single { it.first.path == "/api/crm/inbox/conversations/$convId/messages" }
        assertEquals(expectedOrigin, msgCall.first.getHeader("Origin"))
        assertEquals("mini_bi_sid=sid_push_test_1", msgCall.first.getHeader("Cookie"))
        val idemHeader = msgCall.first.getHeader("Idempotency-Key")
        assertNotNull("Quick reply MUST send Idempotency-Key in HTTP header", idemHeader)
        assertTrue(idemHeader!!.startsWith("crm_qreply_"))
        assertZeroDisallowedHeaders(msgCall.first)

        val msgBodyJson = JSONObject(msgCall.second)
        assertEquals("Dạ em hỗ trợ anh ngay ạ", msgBodyJson.getString("body_text"))
        assertEquals("TEXT", msgBodyJson.getString("content_type"))
        assertFalse("JSON body MUST NEVER contain idempotency_key", msgBodyJson.has("idempotency_key"))

        // Read sync called & PA 2B local read store updated
        assertTrue(recorded.any { it.first.path == "/api/crm/inbox/conversations/$convId/read" })
        val watermarks = repo.crmInboxLocalReadStore.loadWatermarks(
            serverBaseUrl = server.url("/").toString().trimEnd('/'),
            actorAppUserId = actor.appUserId
        )
        assertEquals(
            CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T03:22:00Z"),
            watermarks[convId]
        )

        // Notification MessagingStyle updated with agent reply!
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val updatedNotif = Shadows.shadowOf(nm).getNotification(CrmPushContract.notificationIdForConversation(convId))
        assertNotNull(updatedNotif)
        val styleAfterReply = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(updatedNotif!!)
        assertEquals(2, styleAfterReply!!.messages.size)
        assertEquals("Dạ em hỗ trợ anh ngay ạ", styleAfterReply.messages.last().text.toString())

        // Error case (CRM_WINDOW_EXPIRED) updates notification with clear error line
        failWithWindowExpired = true
        val failedRes = CrmPushReplyReceiver.executeQuickReply(
            context = context,
            conversationId = convId,
            rawReplyText = "Tin sau khi hết cửa sổ",
            senderName = "Nguyễn Văn Hùng",
            channelKind = "ZALO_OA"
        )
        assertFalse(failedRes)
        val errorNotif = Shadows.shadowOf(nm).getNotification(CrmPushContract.notificationIdForConversation(convId))
        val styleAfterError = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(errorNotif!!)
        assertTrue(styleAfterError!!.messages.last().text.toString().contains("Không gửi được"))
    }

    @Test
    fun `openingConversationInViewModel cancelsNotification updatesLocalReadStore andCallsServerReadEndpoint`() = runBlocking {
        val agentId = "11111111-2222-4333-8444-555555555522"
        val convId = "conv-read-sync-vm-1"
        val readCalls = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val body = request.body.readUtf8()
                if (path == "/api/crm/inbox/conversations/$convId/read" && request.method == "POST") {
                    readCalls.add(request to body)
                    return MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}""")
                }
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$agentId","display_name":"Tư vấn viên Mai","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_AGENT"],"can_operate_leads":true,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":false}}"""
                        )
                    path.startsWith("/api/crm/inbox/conversations/$convId?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "conversation": {
                                  "conversation_id": "$convId",
                                  "channel_kind": "ZALO_OA",
                                  "contact_full_name": "Vũ Thị Lan",
                                  "last_message_at": "2026-12-15T03:05:00Z",
                                  "unread_count": 2
                                },
                                "messages": [
                                  {
                                    "message_id": "m_1",
                                    "direction": "INBOUND_CUSTOMER",
                                    "content_type": "TEXT",
                                    "body_text": "Alo cho em hỏi lương ạ",
                                    "created_at": "2026-12-15T03:05:00Z"
                                  }
                                ],
                                "free_window_open": true,
                                "phone_masked": false
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { null })
        val vm = MiniBiViewModel(context.applicationContext as Application, repo)
        activeViewModels.add(vm)

        var attempts = 0
        while ((vm.sessionBootstrapping.value || vm.currentActor.value == null || vm.crmAccess.value == null) && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.currentActor.value)
        assertNotNull(vm.crmAccess.value)

        // Pre-post active notification for this conversation
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to convId,
                    "sender_name" to "Vũ Thị Lan",
                    "message_preview" to "Alo cho em hỏi lương ạ",
                    "unread_count" to "2",
                    "can_quick_reply" to "true"
                )
            )!!
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        assertNotNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convId)))

        // Opening the conversation cancels notification immediately, updates PA 2B local read store, AND calls POST .../read
        vm.selectCrmInboxConversation(convId)
        assertNull(
            "Opening conversation MUST immediately cancel its notification",
            shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convId))
        )

        attempts = 0
        while ((vm.crmInboxActiveThread.value == null || readCalls.isEmpty()) && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        ShadowLooper.idleMainLooper()

        assertTrue("Opening thread must call POST /api/crm/inbox/conversations/$convId/read", readCalls.isNotEmpty())
        val (readReq, readBodyStr) = readCalls.last()
        assertEquals(BackendHttpClient.extractOrigin(server.url("/")), readReq.getHeader("Origin"))
        assertZeroDisallowedHeaders(readReq)
        val readJson = JSONObject(readBodyStr)
        assertEquals("2026-12-15T03:05:00.000Z", readJson.getString("read_through_at"))

        // PA 2B local read store also persisted immediately!
        val expectedTs = CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T03:05:00Z")
        assertEquals(expectedTs, vm.crmInboxReadWatermarks.value[convId])
    }

    @Test
    fun `staleStaffRegistration thenPartnerOrBodLogoutAnd401 makeZeroDeletePushDeviceCalls andFailClosedBeforeCrmAccessResolves`() = runBlocking {
        val pushRequests = java.util.Collections.synchronizedList(mutableListOf<String>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (path.startsWith("/api/push")) {
                    pushRequests.add("${request.method} $path")
                }
                return when {
                    path == "/api/auth/logout" -> MockResponse().setResponseCode(204)
                    path == "/api/test-401" -> MockResponse().setResponseCode(401).setBody("""{"ok":false,"code":"AUTH_UNAUTHENTICATED"}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { "fcm_tok_stale_1" })
        MiniBiRepository.testSharedInstanceOverride = repo
        val staffActor = sampleHrpActor("11111111-2222-4333-8444-555555555511")
        val agentAccess = CrmAccess(canAccess = true, roles = listOf("CRM_AGENT"), canOperateLeads = true)

        // 1. Seed active staff registration + notification on device
        assertTrue(repo.pushDeviceSyncManager.syncDeviceRegistration(staffActor, agentAccess))
        assertEquals(1, pushRequests.size)
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to "conv_stale_1",
                    "sender_name" to "Khách Cũ",
                    "message_preview" to "Tin cũ",
                    "unread_count" to "1",
                    "can_quick_reply" to "true"
                )
            )!!
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        assertNotNull(shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv_stale_1")))

        // 2. Partner session takes over with stale staff registration on disk -> logout & 401 make ZERO /api/push/devices calls!
        val partnerActor = sampleHrpActor("99999999-2222-4333-8444-555555555599").copy(
            partnerAccount = PartnerAccount("VENDOR", "V01", "ACTIVE", false)
        )
        repo.seedLegacyPartnerActorForTest(partnerActor)
        pushRequests.clear()
        assertFalse(repo.pushDeviceSyncManager.syncDeviceRegistration(partnerActor, null))
        assertNull("Ineligible sync must clear stale notifications", shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv_stale_1")))
        repo.logout()
        assertTrue("Partner logout with stale registration MUST make 0 calls to /api/push/devices", pushRequests.isEmpty())

        // Re-seed cookie + stale staff registration, then seed Partner directly (without calling syncDeviceRegistration first) and trigger 401!
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_partner_stale")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        repo.pushDeviceStateStore.recordRegistered(server.url("/").toString().trimEnd('/'), staffActor.appUserId, "fcm_tok_stale_1")
        repo.seedLegacyPartnerActorForTest(partnerActor)
        pushRequests.clear()
        runCatching { repo.httpClient.getJson("/api/test-401", clearSessionOn401 = true) }
        assertTrue("Partner 401 with stale registration MUST make 0 DELETE /api/push/devices calls", pushRequests.isEmpty())

        // 3. Stale staff registration + CRM_BOD_VIEWER -> sync clears local stale registration with 0 HTTP calls; logout & 401 make 0 DELETE calls!
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_bod_stale")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        repo.pushDeviceStateStore.recordRegistered(server.url("/").toString().trimEnd('/'), staffActor.appUserId, "fcm_tok_stale_1")
        val bodActor = sampleHrpActor("77777777-2222-4333-8444-555555555577")
        val bodAccess = CrmAccess(
            canAccess = true,
            roles = listOf("CRM_BOD_VIEWER"),
            canOperateLeads = false,
            canManageCrm = false,
            canResolveDisputes = false,
            canViewBodAnalytics = true
        )
        repo.seedLegacyPartnerActorForTest(bodActor)
        pushRequests.clear()

        // Fail-closed BEFORE /api/crm/access resolves for bodActor: 0 FCM notifications & 0 quick-reply calls!
        CrmFirebaseMessagingService.handleFcmDataMessage(
            context,
            mapOf(
                "event_type" to "crm_inbox_message",
                "conversation_id" to "conv_before_access_resolved",
                "sender_name" to "Khách Trước Access",
                "message_preview" to "Không được hiện trước khi xác định quyền CRM",
                "unread_count" to "1",
                "can_quick_reply" to "true"
            )
        )
        assertNull(
            "FCM must fail-closed before /api/crm/access resolves for active actor",
            shadowNm.getNotification(CrmPushContract.notificationIdForConversation("conv_before_access_resolved"))
        )
        assertFalse(
            CrmPushReplyReceiver.executeQuickReply(
                context = context,
                conversationId = "conv_before_access_resolved",
                rawReplyText = "Không được gửi trước khi xác định quyền CRM"
            )
        )

        // Now syncDeviceRegistration resolves CRM_BOD_VIEWER -> re-binds device registration to bodActor while keeping CRM push blocked, and unregisters on logout
        assertTrue(repo.pushDeviceSyncManager.syncDeviceRegistration(bodActor, bodAccess))
        assertEquals(listOf("POST /api/push/devices"), pushRequests.toList())
        assertFalse(repo.pushDeviceSyncManager.isCurrentSessionEligibleForCrmPush(server.url("/").toString()))
        assertTrue(repo.pushDeviceSyncManager.isCurrentSessionEligibleForAssetPush(server.url("/").toString()))
        pushRequests.clear()
        repo.logout()
        assertTrue("CRM_BOD_VIEWER logout unregisters DELETE /api/push/devices", pushRequests.any { it.startsWith("DELETE /api/push/devices") })
    }

    @Test
    fun `serverReadSync5xx retriesOnNextOpenOrLoad andDeduplicatesAfterSuccess`() = runBlocking {
        val agentId = "11111111-2222-4333-8444-555555555533"
        val convId = "conv-read-retry-5xx"
        val readAttemptCount = java.util.concurrent.atomic.AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/crm/inbox/conversations/$convId/read" && request.method == "POST" -> {
                        val attempt = readAttemptCount.incrementAndGet()
                        if (attempt == 1) {
                            MockResponse().setResponseCode(500).setBody("""{"ok":false,"code":"CRM_UNAVAILABLE"}""")
                        } else {
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}""")
                        }
                    }
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$agentId","display_name":"Tư vấn viên An","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_AGENT"],"can_operate_leads":true,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":false}}"""
                        )
                    path.startsWith("/api/crm/inbox/conversations/$convId?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation":{"conversation_id":"$convId","channel_kind":"ZALO_OA","contact_full_name":"Khách Retry","last_message_at":"2026-12-15T04:00:00Z","unread_count":1},"messages":[{"message_id":"m_r1","direction":"INBOUND_CUSTOMER","content_type":"TEXT","body_text":"Em cần hỗ trợ","created_at":"2026-12-15T04:00:00Z"}],"free_window_open":true,"phone_masked":false}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { null })
        val vm = MiniBiViewModel(context.applicationContext as Application, repo)
        activeViewModels.add(vm)

        var attempts = 0
        while ((vm.sessionBootstrapping.value || vm.currentActor.value == null || vm.crmAccess.value == null) && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        ShadowLooper.idleMainLooper()
        assertNotNull(vm.currentActor.value)
        assertNotNull(vm.crmAccess.value)

        // 1. First open -> POST .../read returns 500 -> watermark must roll back so next load retries!
        vm.selectCrmInboxConversation(convId)
        attempts = 0
        while ((vm.crmInboxActiveThread.value == null || readAttemptCount.get() < 1) && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        // Let the 500 failure handler remove the failed timestamp entry
        Thread.sleep(80)
        ShadowLooper.idleMainLooper()
        assertEquals(1, readAttemptCount.get())

        // 2. Subsequent thread reload -> retries POST .../read and succeeds (HTTP 200)
        vm.loadCrmInboxThread(conversationId = convId, silent = true)
        attempts = 0
        while (readAttemptCount.get() < 2 && attempts < 500) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(15)
            attempts++
        }
        Thread.sleep(80)
        ShadowLooper.idleMainLooper()
        assertEquals("Failed 5xx POST .../read MUST retry on next load", 2, readAttemptCount.get())

        // 3. Third reload with identical timestamp -> deduplicated, stays at 2!
        vm.loadCrmInboxThread(conversationId = convId, silent = true)
        Thread.sleep(120)
        ShadowLooper.idleMainLooper()
        assertEquals("Succeeded POST .../read for same watermark must dedupe", 2, readAttemptCount.get())
    }

    @Test
    fun `crmPushReplyReceiverOnReceive handlesRemoteInputGoAsyncFinish hostMismatch bodViewer whitespaceAndProcessDeathSummary`() = runBlocking {
        val convId = "conv-onreceive-1"
        val postCalls = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                if (request.method == "POST") {
                    postCalls.add(request to body)
                }
                val path = request.path.orEmpty()
                return when {
                    path == "/api/crm/inbox/conversations/$convId/messages" ->
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","replayed":false,"message":{"message_id":"m_rx_1","direction":"OUTBOUND_AGENT","content_type":"TEXT","body_text":"Chào bạn nhé","delivery_status":"SENT","created_at":"2026-12-15T04:10:00Z"}}}"""
                        )
                    path == "/api/crm/inbox/conversations/$convId/read" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":3}}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val repo = createRepository(fcmTokenProvider = { "fcm_tok_rx" })
        MiniBiRepository.testSharedInstanceOverride = repo
        val staffActor = sampleHrpActor()
        val agentAccess = CrmAccess(canAccess = true, roles = listOf("CRM_AGENT"), canOperateLeads = true)
        repo.pushDeviceSyncManager.recordSessionEligibility(staffActor, agentAccess)

        val currentHostPort = "${server.hostName}:${server.port}"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        fun buildReplyBroadcastIntent(replyText: String, serverHostExtra: String?): Intent {
            val intent = Intent(context, CrmPushReplyReceiver::class.java).apply {
                action = CrmPushContract.ACTION_CRM_QUICK_REPLY
                putExtra(CrmPushContract.EXTRA_CONVERSATION_ID, convId)
                putExtra(CrmPushContract.EXTRA_SENDER_NAME, "Nguyễn Văn B")
                putExtra(CrmPushContract.EXTRA_CHANNEL_KIND, "ZALO_OA")
                if (serverHostExtra != null) {
                    putExtra(CrmPushContract.EXTRA_SERVER_HOST, serverHostExtra)
                }
            }
            val remoteInput = RemoteInput.Builder(CrmPushContract.KEY_CRM_QUICK_REPLY).build()
            RemoteInput.addResultsToIntent(
                arrayOf(remoteInput),
                intent,
                Bundle().apply { putCharSequence(CrmPushContract.KEY_CRM_QUICK_REPLY, replyText) }
            )
            return intent
        }

        fun invokeReceiverAndAwaitFinish(intent: Intent): CrmPushReplyReceiver {
            val receiver = CrmPushReplyReceiver()
            val pendingResult = org.robolectric.util.ReflectionHelpers.callStaticMethod<BroadcastReceiver.PendingResult>(
                org.robolectric.shadows.ShadowBroadcastPendingResult::class.java,
                "create",
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType, 0),
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(String::class.java, null),
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(Bundle::class.java, null),
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(Boolean::class.javaPrimitiveType, true)
            )
            org.robolectric.util.ReflectionHelpers.setField(
                BroadcastReceiver::class.java,
                receiver,
                "mPendingResult",
                pendingResult
            )
            receiver.onReceive(context, intent)
            assertTrue("onReceive MUST call goAsync()", Shadows.shadowOf(receiver).wentAsync())
            Shadows.shadowOf(pendingResult).future.get(5, java.util.concurrent.TimeUnit.SECONDS)
            return receiver
        }

        // 1. Real onReceive() with valid RemoteInput + matching server_host -> goAsync() + finish() + POST /messages + POST /read
        invokeReceiverAndAwaitFinish(buildReplyBroadcastIntent("Chào bạn nhé", currentHostPort))
        assertTrue(postCalls.any { it.first.path == "/api/crm/inbox/conversations/$convId/messages" })
        assertTrue(postCalls.any { it.first.path == "/api/crm/inbox/conversations/$convId/read" })
        val msgReq = postCalls.first { it.first.path == "/api/crm/inbox/conversations/$convId/messages" }
        assertNotNull(msgReq.first.getHeader("Idempotency-Key"))
        assertFalse(JSONObject(msgReq.second).has("idempotency_key"))
        assertZeroDisallowedHeaders(msgReq.first)

        // 2. Whitespace-only RemoteInput -> 0 HTTP calls + re-posts notification so spinner stops cleanly
        postCalls.clear()
        val blankReceiver = CrmPushReplyReceiver()
        blankReceiver.onReceive(context, buildReplyBroadcastIntent("   \n\t  ", currentHostPort))
        assertFalse("Whitespace-only reply should not start goAsync network work", Shadows.shadowOf(blankReceiver).wentAsync())
        assertTrue("Whitespace-only reply must make 0 HTTP calls", postCalls.isEmpty())
        val blankNotif = shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convId))
        assertNotNull(blankNotif)
        val blankStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(blankNotif!!)
        assertTrue(blankStyle!!.messages.last().text.toString().contains("Vui lòng nhập nội dung"))

        // 3. Mismatched server_host in EXTRA_SERVER_HOST -> goAsync() + finish() + 0 HTTP calls + error shown on notification
        postCalls.clear()
        invokeReceiverAndAwaitFinish(buildReplyBroadcastIntent("Gửi nhầm host", "other-bi-host.invalid"))
        assertTrue("Mismatched EXTRA_SERVER_HOST MUST make 0 HTTP calls", postCalls.isEmpty())
        val wrongHostNotif = shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convId))
        val wrongHostStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(wrongHostNotif!!)
        assertTrue(wrongHostStyle!!.messages.last().text.toString().contains("không khớp"))

        // 4. CRM_BOD_VIEWER blocked in onReceive -> goAsync() + finish() + 0 HTTP calls + error shown on notification
        val bodAccess = CrmAccess(
            canAccess = true,
            roles = listOf("CRM_BOD_VIEWER"),
            canOperateLeads = false,
            canManageCrm = false,
            canResolveDisputes = false,
            canViewBodAnalytics = true
        )
        repo.pushDeviceSyncManager.recordSessionEligibility(staffActor, bodAccess)
        postCalls.clear()
        invokeReceiverAndAwaitFinish(buildReplyBroadcastIntent("BoD không được trả lời", currentHostPort))
        assertTrue("CRM_BOD_VIEWER quick reply MUST make 0 HTTP calls", postCalls.isEmpty())
        val bodNotif = shadowNm.getNotification(CrmPushContract.notificationIdForConversation(convId))
        val bodStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(bodNotif!!)
        assertTrue(bodStyle!!.messages.last().text.toString().contains("Phiên đăng nhập"))

        // 5. Process-death SUMMARY_NOTIFICATION_ID tracking via nm.activeNotifications
        CrmPushNotificationManager.cancelAllCrmNotificationsAndShortcuts(context)
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to "conv_pd_1",
                    "sender_name" to "Khách PD 1",
                    "message_preview" to "Tin 1",
                    "unread_count" to "2",
                    "can_quick_reply" to "true"
                )
            )!!
        )
        CrmPushNotificationManager.showCrmInboxNotification(
            context,
            CrmPushContract.parseFcmDataPayload(
                mapOf(
                    "event_type" to "crm_inbox_message",
                    "conversation_id" to "conv_pd_2",
                    "sender_name" to "Khách PD 2",
                    "message_preview" to "Tin 2",
                    "unread_count" to "2",
                    "can_quick_reply" to "true"
                )
            )!!
        )
        // Simulate process death: wipe RAM maps while OS NotificationManager retains activeNotifications!
        CrmPushNotificationManager.clearStateForTest()
        assertEquals(2, CrmPushNotificationManager.countActiveCrmChildNotifications(context))
        CrmPushNotificationManager.cancelConversationNotification(context, "conv_pd_1")
        assertNotNull(
            "Summary must remain while 1 child notification still exists after process death",
            shadowNm.getNotification(CrmPushContract.SUMMARY_NOTIFICATION_ID)
        )
        CrmPushNotificationManager.cancelConversationNotification(context, "conv_pd_2")
        assertNull(
            "Summary must cancel once last child notification is cancelled after process death",
            shadowNm.getNotification(CrmPushContract.SUMMARY_NOTIFICATION_ID)
        )
    }
}
