package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CrmCareCycleItem
import com.example.data.CrmInboxContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.CrmTelesaleLeadCard
import com.example.ui.theme.MyApplicationTheme
import okhttp3.Cookie
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class CrmInboxUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val activeCleanup = mutableListOf<() -> Unit>()

    @After
    fun tearDown() {
        activeCleanup.asReversed().forEach { runCatching { it() } }
        activeCleanup.clear()
    }

    private fun setupTestEnv(dispatcher: Dispatcher, preSeedCookie: Boolean = true): Triple<MiniBiViewModel, MockWebServer, MiniBiRepository> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()

        val cookieFile = File(app.cacheDir, "inb_cookie_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "inb_anchor_${System.nanoTime()}.enc")
        val savedFile = File(app.cacheDir, "inb_saved_${System.nanoTime()}.enc")
        val draftsFile = File(app.cacheDir, "inb_drafts_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "inb_prefs_${System.nanoTime()}.preferences_pb")

        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedFile,
            directEntryDraftsStorageFile = draftsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        if (preSeedCookie) {
            repo.cookieJar.saveFromResponse(
                server.url("/api/auth/session"),
                listOf(
                    Cookie.Builder()
                        .name("mini_bi_sid")
                        .value("test_sid")
                        .hostOnlyDomain(server.hostName)
                        .path("/")
                        .expiresAt(System.currentTimeMillis() + 3_600_000L)
                        .build()
                )
            )
        }
        val vm = MiniBiViewModel(app, repo)
        activeCleanup.add {
            runCatching { vm.cancelScopeForTest() }
            runCatching { server.shutdown() }
            runCatching { db.close() }
            listOf(cookieFile, anchorFile, savedFile, draftsFile, prefsFile).forEach { runCatching { it.delete() } }
        }
        return Triple(vm, server, repo)
    }

    private fun collectAllRenderedStrings(root: SemanticsNodeInteraction): String {
        val sb = StringBuilder()
        fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { sb.appendLine(it.text) }
            node.config.getOrNull(SemanticsProperties.EditableText)?.let { sb.appendLine(it.text) }
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { sb.appendLine(it) }
            node.children.forEach(::walk)
        }
        walk(root.fetchSemanticsNode())
        return sb.toString()
    }

    @Test
    fun `crmAgentInbox singleTabCopyHygiene slashQuickReply send201 and 1TapAttachPhoneProtectedOwnerReassign`() {
        val agentId = "11111111-2222-4333-8444-555555555511"
        val convId = "cccc1111-2222-4333-8444-555555555511"
        val cycleId = "dddd1111-2222-4333-8444-555555555511"
        val postCalls = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>())

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST") {
                    postCalls.add(path to request.body.readUtf8())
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
                    path.startsWith("/api/crm/inbox/conversations?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [{
                                  "conversation_id": "$convId",
                                  "channel_kind": "ZALO_OA",
                                  "contact_full_name": "Nguyễn Thị Hoa",
                                  "care_cycle_id": "$cycleId",
                                  "has_phone": false,
                                  "phone_masked": false,
                                  "queue_state": "ASSIGNED",
                                  "handover_mode": "HUMAN_TALKING",
                                  "effective_handover_mode": "HUMAN_TALKING",
                                  "free_window_open": true,
                                  "window_free_until": "2099-01-01T00:00:00Z",
                                  "sla_breached": true,
                                  "unread_count": 2,
                                  "last_message_preview": "Số của em là 0987654321 ạ",
                                  "last_message_at": "2026-12-14T09:50:00Z"
                                }],
                                "pagination": { "page": 1, "page_size": 20, "total_count": 1, "total_pages": 1 },
                                "bucket_counts": { "my_assigned": 1, "claimable_queue": 5 }
                              }
                            }
                            """.trimIndent()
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
                                  "contact_full_name": "Nguyễn Thị Hoa",
                                  "care_cycle_id": "$cycleId",
                                  "has_phone": false,
                                  "phone_masked": false,
                                  "handover_mode": "HUMAN_TALKING",
                                  "effective_handover_mode": "HUMAN_TALKING",
                                  "window_free_until": "2099-01-01T00:00:00Z",
                                  "window_api_until": "2099-01-07T00:00:00Z"
                                },
                                "cycle": {
                                  "care_cycle_id": "$cycleId",
                                  "queue_state": "ASSIGNED",
                                  "stage": "CONTACTING",
                                  "target_project_id": "PRJ_SAMSUNG",
                                  "target_project_name": "Samsung Bắc Ninh",
                                  "version": 2
                                },
                                "contact": {
                                  "contact_id": "ct_hoa",
                                  "full_name": "Nguyễn Thị Hoa",
                                  "primary_phone": null,
                                  "do_not_contact": false
                                },
                                "messages": [
                                  {
                                    "message_id": "m_in_1",
                                    "direction": "INBOUND_CUSTOMER",
                                    "content_type": "TEXT",
                                    "body_text": "Số của em là 0987654321 ạ",
                                    "extracted_phone_normalized": "0987654321",
                                    "created_at": "2026-12-14T09:50:00Z"
                                  },
                                  {
                                    "message_id": "m_fail_1",
                                    "direction": "OUTBOUND_AGENT",
                                    "content_type": "TEXT",
                                    "body_text": "Tin gửi lỗi mẫu",
                                    "delivery_status": "FAILED",
                                    "error_code": "ZALO_CS_SEND_FAILED",
                                    "created_at": "2026-12-14T09:51:00Z"
                                  }
                                ],
                                "free_window_open": true,
                                "api_window_open": true,
                                "human_active": true,
                                "sla_breached": true,
                                "phone_masked": false
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/inbox/quick-replies" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [
                                  {
                                    "project_id": "PRJ_CANON",
                                    "project_name": "Canon Quế Võ",
                                    "brief_id": "br_canon",
                                    "customer_name": "Canon Việt Nam",
                                    "industrial_park_name": "KCN Quế Võ",
                                    "province_name": "Bắc Ninh",
                                    "snippets": [
                                      { "command": "/luong", "title": "Lương Canon", "body": "Canon thu nhập 10-12 triệu/tháng" }
                                    ]
                                  },
                                  {
                                    "project_id": "PRJ_SAMSUNG",
                                    "project_name": "Samsung Bắc Ninh",
                                    "brief_id": "br_samsung",
                                    "customer_name": "Samsung Electronics",
                                    "industrial_park_name": "KCN Yên Phong",
                                    "province_name": "Bắc Ninh",
                                    "snippets": [
                                      { "command": "/luong", "title": "Lương Samsung", "body": "Samsung thu nhập 11-14 triệu/tháng" }
                                    ]
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/inbox/conversations/$convId/messages" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","replayed":false,"message":{"message_id":"m_out_2","direction":"OUTBOUND_AGENT","content_type":"TEXT","body_text":"Dạ Samsung thu nhập 11-14 triệu/tháng","delivery_status":"SENT","created_at":"2026-12-14T09:55:00Z"}}}"""
                        )
                    path == "/api/crm/inbox/conversations/$convId/attach-phone" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","phone_normalized":"0987654321","reassigned_to_protected_owner":true,"assigned_display_name":"Lê Tư Vấn Bảo Hộ"}}"""
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0,"items":[],"presets":[]}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.canAccess == true
        }
        composeTestRule.runOnIdle { vm.openCrmHub(tab = "inbox") }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmInboxPage.value != null
        }
        composeTestRule.waitForIdle()

        // 1. CRM_AGENT strictly sees 1 tab ("Hội thoại của tôi") and ZERO forbidden claimable queue controls
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_MY_ASSIGNED").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hội thoại của tôi", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_NEEDS_ASSIGNMENT").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_CLAIMABLE_QUEUE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_claim_next_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_unread_$convId", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_sla_badge_$convId", useUnmergedTree = true).assertIsDisplayed()
        // `effective_handover_mode: "HUMAN_TALKING"` MUST render "Bot tạm dừng" (not "Bot trực")
        composeTestRule.onNodeWithText("Bot tạm dừng", useUnmergedTree = true).assertIsDisplayed()

        val listStrings = collectAllRenderedStrings(composeTestRule.onRoot())
        listOf(
            "CLAIMABLE_QUEUE",
            "Kho chờ",
            "Kho chờ tự nhận",
            "Nhận hội thoại tiếp theo",
            "Nhận tiếp theo",
            "Tự nhận việc",
            "Nhận chăm sóc",
            "Kho Lead chung",
            "Đang phụ trách",
            "Convert"
        ).forEach { forbidden ->
            assertFalse("CRM_AGENT Inbox must NEVER display '$forbidden'", listStrings.contains(forbidden))
        }

        // 2. Tap conversation card -> opens thread -> `/` quick-reply prioritizes PRJ_SAMSUNG -> send message
        composeTestRule.onNodeWithTag("crm_inbox_conv_card_$convId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmInboxActiveThread.value != null && vm.crmInboxQuickReplies.value.isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // No phone yet -> tel: button AND ZNS button must NOT exist; FAILED message error_code renders Vietnamese text
        composeTestRule.onNodeWithTag("crm_inbox_thread_call_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_header_zns_button").assertDoesNotExist()
        // Slim 1-line status strip: primary text and compact `Hồ sơ 360°` pill sit on the exact same horizontal row!
        val primaryBounds = composeTestRule.onNodeWithTag("crm_inbox_window_primary_text", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val open360Bounds = composeTestRule.onNodeWithTag("crm_inbox_open_360_button")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Window status primary text and Hồ sơ 360° pill must share 1 horizontal row on 360dp",
            kotlin.math.abs(primaryBounds.center.y - open360Bounds.center.y) <= 10f &&
                open360Bounds.left > primaryBounds.left
        )
        composeTestRule.onNodeWithText(
            "Zalo OA từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc token.",
            useUnmergedTree = true
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("crm_inbox_composer_input").performTextReplacement("Dạ /luong")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_quick_replies_tray").assertIsDisplayed()
        // Both target project (PRJ_SAMSUNG) and cross-project (PRJ_CANON) snippets are present, with PRJ_SAMSUNG sorted to top!
        composeTestRule.onNodeWithTag("crm_inbox_qr_item_PRJ_CANON_luong").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_qr_item_PRJ_SAMSUNG_luong").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("crm_inbox_send_button").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            postCalls.any { it.first == "/api/crm/inbox/conversations/$convId/messages" }
        }
        val sentMsgBody = JSONObject(postCalls.first { it.first.endsWith("/messages") }.second)
        assertEquals("Dạ Samsung thu nhập 11-14 triệu/tháng", sentMsgBody.getString("body_text"))
        assertEquals("TEXT", sentMsgBody.getString("content_type"))
        assertFalse(sentMsgBody.has("idempotency_key"))

        // 3. Tap 1-tap extracted phone chip -> triggers attach-phone -> handles reassigned_to_protected_owner == true
        composeTestRule.onNodeWithTag("crm_inbox_attach_phone_chip_0987654321").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            postCalls.any { it.first == "/api/crm/inbox/conversations/$convId/attach-phone" } &&
                vm.crmInboxProtectedReassignBanner.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_protected_reassign_banner").assertIsDisplayed()
        composeTestRule.onNode(
            hasText(CrmInboxContract.PROTECTED_OWNER_REASSIGNED_BANNER_VI, substring = true) and
                hasAnyAncestor(hasTestTag("crm_inbox_protected_reassign_banner"))
        ).assertIsDisplayed()
    }

    @Test
    fun `crmManager 4Tabs sec03ClaimEnablesComposer homeDeepLinks 360EmbeddedChat managementStaysWebHandoff and lifecyclePollingPause`() {
        val managerId = "11111111-2222-4333-8444-555555555522"
        val convId = "eeee1111-2222-4333-8444-555555555522"
        val cycleId = "ffff1111-2222-4333-8444-555555555522"
        var isClaimed = false
        var listLastMessageAt = "2026-12-14T09:30:00Z"
        val postCalls = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>())

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST") {
                    postCalls.add(path to request.body.readUtf8())
                }
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$managerId","display_name":"Trưởng nhóm CRM","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_MANAGER"],"can_operate_leads":true,"can_self_claim_queue":true,"can_manage_crm":true,"can_admin_crm":false,"can_view_bod_analytics":true}}"""
                        )
                    path.startsWith("/api/home/summary") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "generated_at": "2026-12-14T09:00:00Z",
                                "today_vn": "2026-12-14",
                                "actor": { "app_user_id": "$managerId", "display_name": "Trưởng nhóm CRM" },
                                "capabilities": { "can_operate_crm": true, "can_manage_crm": true, "can_access_leave": true, "allowed_worker_tabs": [] },
                                "cards_status": { "card_crm_operate": "ok", "card_crm_manage": "ok" },
                                "card_crm_operate": {
                                  "overdue_count": 0, "due_today_count": 1, "today_appointments_count": 0, "sla_breached_count": 1, "total_active_count": 2,
                                  "items": [],
                                  "inbox_items": [{
                                    "conversation_id": "$convId",
                                    "channel_kind": "FACEBOOK_PAGE",
                                    "contact_full_name": "Trần Văn Bình",
                                    "sla_breached": true,
                                    "unread_count": 1
                                  }],
                                  "managed_project_appointments": []
                                },
                                "card_crm_manage": {
                                  "common_pool_queued": 3, "vendor_queued_available": 0, "stop_care_proposed_count": 0,
                                  "pending_reconcile_count": 1, "open_disputes_count": 0,
                                  "inbox_needs_assignment_count": 2, "inbox_sla_breached_count": 1,
                                  "reconcile_items": [],
                                  "unassigned_inbox_items": [{
                                    "conversation_id": "$convId",
                                    "channel_kind": "FACEBOOK_PAGE",
                                    "contact_full_name": "Trần Văn Bình",
                                    "sla_breached": true
                                  }]
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/crm/inbox/conversations?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [{
                                  "conversation_id": "$convId",
                                  "channel_kind": "FACEBOOK_PAGE",
                                  "contact_full_name": "Trần Văn Bình",
                                  "care_cycle_id": "$cycleId",
                                  "has_phone": true,
                                  "phone_masked": ${!isClaimed},
                                  "queue_state": "${if (isClaimed) "ASSIGNED" else "QUEUED"}",
                                  "free_window_open": true,
                                  "sla_breached": true,
                                  "unread_count": 1,
                                  "last_message_preview": "Cho anh hỏi việc ở Bắc Ninh",
                                  "last_message_at": "$listLastMessageAt"
                                }],
                                "pagination": { "page": 1, "page_size": 20, "total_count": 1, "total_pages": 1 },
                                "bucket_counts": { "needs_assignment": 2, "bot_active": 1, "human_active": 3, "captured_or_converted": 4 }
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/crm/inbox/conversations/$convId?") -> {
                        val queueState = if (isClaimed) "ASSIGNED" else "QUEUED"
                        val phoneVal = if (isClaimed) "0912345678" else "09****5678"
                        val masked = !isClaimed
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "conversation": {
                                  "conversation_id": "$convId",
                                  "channel_kind": "FACEBOOK_PAGE",
                                  "contact_full_name": "Trần Văn Bình",
                                  "care_cycle_id": "$cycleId",
                                  "has_phone": true,
                                  "phone_masked": $masked
                                },
                                "cycle": {
                                  "care_cycle_id": "$cycleId",
                                  "queue_state": "$queueState",
                                  "stage": "CONTACTING",
                                  "assigned_display_name": ${if (isClaimed) "\"Trưởng nhóm CRM\"" else "null"},
                                  "version": 2
                                },
                                "contact": {
                                  "contact_id": "ct_binh",
                                  "full_name": "Trần Văn Bình",
                                  "primary_phone": "$phoneVal",
                                  "do_not_contact": false
                                },
                                "messages": [{
                                  "message_id": "m_b1",
                                  "direction": "INBOUND_CUSTOMER",
                                  "content_type": "TEXT",
                                  "body_text": "Cho anh hỏi việc ở Bắc Ninh",
                                  "created_at": "2026-12-14T09:30:00Z"
                                }],
                                "free_window_open": true,
                                "free_window_expires_at": "2099-01-01T00:00:00Z",
                                "api_window_open": true,
                                "human_active": $isClaimed,
                                "sla_breached": true,
                                "phone_masked": $masked
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/crm/inbox/conversations/$convId/assign" && request.method == "POST" -> {
                        isClaimed = true
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","care_cycle_id":"$cycleId","queue_state":"ASSIGNED","assigned_app_user_id":"$managerId","assigned_display_name":"Trưởng nhóm CRM"}}"""
                        )
                    }
                    path == "/api/crm/leads/$cycleId" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "cycle": { "care_cycle_id": "$cycleId", "contact_id": "ct_binh", "queue_state": "ASSIGNED", "stage": "CONTACTING", "phone_masked": false, "version": 2 },
                                "contact": { "contact_id": "ct_binh", "full_name": "Trần Văn Bình", "version": 1 },
                                "phones": [{"contact_phone_id":"p1","phone_normalized":"0912345678","is_primary":true,"is_shared_phone":false,"active":true}],
                                "lead_sources": [], "attempts": [], "appointments": [], "conversions": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/crm/inbox/thread?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "conversation": { "conversation_id": "$convId", "channel_kind": "FACEBOOK_PAGE", "contact_full_name": "Trần Văn Bình", "has_phone": true },
                                "messages": [{ "message_id": "m_b1", "direction": "INBOUND_CUSTOMER", "content_type": "TEXT", "body_text": "Cho anh hỏi việc ở Bắc Ninh", "created_at": "2026-12-14T09:30:00Z" }],
                                "free_window_open": true,
                                "free_window_expires_at": "2099-01-01T00:00:00Z",
                                "phone_masked": false
                              }
                            }
                            """.trimIndent()
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0,"items":[],"presets":[]}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        val fakeLifecycleOwner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
            override val lifecycle: Lifecycle get() = registry
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides fakeLifecycleOwner) {
                MyApplicationTheme {
                    MiniBiAppRoot(viewModel = vm)
                }
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.canManageCrm == true
        }

        // 1. Navigate to Home -> tap Card 2 unassigned inbox item ("Phân công") -> deep-links straight into Native CRM Inbox Thread!
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummary.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_crm_manage_inbox_$convId").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.currentDestination.value == MainDestination.CRM &&
                vm.crmActiveHubTab.value == "inbox" &&
                vm.crmInboxActiveThread.value != null
        }
        composeTestRule.waitForIdle()

        // 2. SEC-03 guard active on unassigned thread: composer disabled, masked phone hides Call button, 1-tap "Nhận tư vấn ngay" visible
        composeTestRule.onNodeWithTag("crm_inbox_sec03_guard_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_composer_input").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("crm_inbox_thread_call_button").assertDoesNotExist()
        assertTrue("Active thread must poll while RESUMED", vm.isCrmInboxThreadPollingActive)

        // 3. Verify lifecycle-safe polling pauses immediately on ON_PAUSE (0 background drain) and resumes on ON_RESUME
        composeTestRule.runOnIdle {
            fakeLifecycleOwner.registry.currentState = Lifecycle.State.STARTED // ON_PAUSE
        }
        composeTestRule.waitForIdle()
        assertFalse("Thread polling MUST stop immediately on ON_PAUSE", vm.isCrmInboxThreadPollingActive)

        composeTestRule.runOnIdle {
            fakeLifecycleOwner.registry.currentState = Lifecycle.State.RESUMED // ON_RESUME
        }
        composeTestRule.waitForIdle()
        assertTrue("Thread polling resumes on ON_RESUME", vm.isCrmInboxThreadPollingActive)

        // 4. Tap "Nhận tư vấn ngay" -> CLAIM succeeds -> thread reloads ASSIGNED & unmasked -> composer enabled & Call button appears!
        composeTestRule.onNodeWithTag("crm_inbox_sec03_claim_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            postCalls.any { it.first == "/api/crm/inbox/conversations/$convId/assign" } &&
                vm.crmInboxActiveThread.value?.cycle?.queueState == "ASSIGNED" &&
                vm.crmInboxActiveThread.value?.phoneMasked == false
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_sec03_guard_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_composer_input").assertIsEnabled()
        composeTestRule.onNodeWithTag("crm_inbox_thread_call_button").assertIsDisplayed()

        // 5. Clear transient toast banner & tap "Mở hồ sơ 360°" -> opens 360° sheet with embedded chat section (`GET /api/crm/inbox/thread?care_cycle_id=...&limit=15`)
        composeTestRule.runOnIdle { vm.clearBanner() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_open_360_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmSelectedLeadDetail.value != null && vm.crmLeadEmbeddedThread.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_360_embedded_chat_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_360_open_chat_button").assertIsDisplayed()
        composeTestRule.runOnIdle { vm.closeCrmLeadDetail() }
        composeTestRule.waitForIdle()

        // 5b. Open ZNS dialog from thread menu -> strictly picks from attached phones ONLY (zero free-text phone input!)
        composeTestRule.onNodeWithTag("crm_inbox_thread_more_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_header_zns_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_zns_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_zns_phone_option_0912345678").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_zns_phone_input").assertDoesNotExist()
        composeTestRule.onNodeWithText("Hủy").performClick()
        composeTestRule.waitForIdle()

        // 6. Back out to Manager Inbox List -> verify PA 2B clears unread badge immediately while keeping SLA badge,
        // and re-shows unread badge when a newer customer message arrives!
        composeTestRule.onNodeWithTag("crm_inbox_thread_back_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse("Thread polling must stop immediately when thread closes", vm.isCrmInboxThreadPollingActive)
        composeTestRule.onNodeWithTag("crm_inbox_unread_$convId", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_inbox_sla_badge_$convId", useUnmergedTree = true).assertIsDisplayed()

        // Simulate newer customer message (`10:05:00Z` > read watermark `09:30:00Z`) -> orange unread badge reappears!
        listLastMessageAt = "2026-12-14T10:05:00Z"
        composeTestRule.runOnIdle { vm.loadCrmInboxConversations(silent = false) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmInboxPage.value?.items?.firstOrNull()?.lastMessageAt == "2026-12-14T10:05:00Z"
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_unread_$convId", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_NEEDS_ASSIGNMENT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_BOT_ACTIVE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_HUMAN_ACTIVE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_bucket_chip_CAPTURED_OR_CONVERTED").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã có SĐT / Chốt việc", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("crm_hub_tab_management").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_batch2_handoff_card").assertIsDisplayed()
        assertFalse("List polling must stop when leaving Tab Hộp thư", vm.isCrmInboxListPollingActive)

        // 7. Deep-link `/crm/inbox?care_cycle_id=<uuid>` resolves `conversationId` via `/api/crm/inbox/thread?care_cycle_id=...`
        composeTestRule.runOnIdle {
            vm.openCrmNotificationDeepLink(
                com.example.data.CrmNotificationItem(
                    notificationId = "n_inbox_1",
                    kind = "INBOX_SLA",
                    careCycleId = cycleId,
                    appointmentId = null,
                    disputeId = null,
                    projectId = null,
                    title = "Tin nhắn chờ",
                    body = "Khách đang chờ",
                    deepLinkPath = "/crm/inbox?care_cycle_id=$cycleId",
                    isRead = true,
                    readAt = null,
                    createdAt = "2026-12-14T10:00:00Z"
                )
            )
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmActiveHubTab.value == "inbox" && vm.crmInboxActiveConversationId.value == convId
        }
    }

    @Test
    fun `bodViewerAndPartner makeZeroCallsToCrmInboxEndpoints`() {
        val bodId = "11111111-2222-4333-8444-555555555577"
        val bodPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val bodDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                bodPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$bodId","display_name":"Ban Giám Đốc","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_BOD_VIEWER"],"can_operate_leads":false,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":true}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(bodDispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.isPureBodViewer == true
        }
        composeTestRule.runOnIdle {
            vm.navigateTo(MainDestination.CRM)
            vm.openCrmHub(tab = "inbox", conversationId = "any")
            vm.loadCrmInboxConversations()
            vm.openCrmInboxThread("any")
            vm.loadCrmLeadEmbeddedThread("any")
            vm.loadCrmInboxQuickRepliesIfNeeded(force = true)
            vm.startCrmInboxListForegroundPolling()
            vm.startCrmInboxThreadForegroundPolling("any")
        }
        composeTestRule.waitForIdle()

        assertFalse(
            "CRM_BOD_VIEWER MUST make 0 requests to /api/crm/inbox/**",
            bodPaths.any { it.startsWith("/api/crm/inbox") }
        )
        assertFalse(vm.isCrmInboxListPollingActive)
        assertFalse(vm.isCrmInboxThreadPollingActive)

        // Also verify Partner account fail-closed makes 0 calls to /api/crm/**
        val partnerPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val partnerDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                partnerPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"99999999-2222-4333-8444-555555555599","display_name":"Đối tác Vendor","capabilities":[],"scopes":[],"partner_account":{"partner_kind":"VENDOR","partner_code":"V01","account_state":"ACTIVE","must_change_password":false}}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (partnerVm, _, _) = setupTestEnv(partnerDispatcher)
        ShadowLooper.idleMainLooper()
        composeTestRule.runOnIdle {
            partnerVm.openCrmHub(tab = "inbox", conversationId = "any")
            partnerVm.loadCrmInboxConversations()
            partnerVm.openCrmInboxThread("any")
            partnerVm.loadCrmLeadEmbeddedThread("any")
            partnerVm.startCrmInboxListForegroundPolling()
            partnerVm.startCrmInboxThreadForegroundPolling("any")
        }
        assertFalse(
            "Partner account MUST make 0 requests to /api/crm/**",
            partnerPaths.any { it.startsWith("/api/crm") }
        )
    }

    @Test
    fun `leadCard alignsCompactQuickLogPillHorizontallyWithWebOaTouchBadge on360dp`() {
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
        }
        val (vm, _, _) = setupTestEnv(dispatcher, preSeedCookie = false)
        val cycleId = "lead-compact-pill-1"
        val lead = CrmCareCycleItem(
            careCycleId = cycleId,
            contactId = "ct-1",
            fullName = "Phạm Văn Hùng",
            primaryPhone = "0912345678",
            phoneMasked = false,
            doNotContact = false,
            workerId = null,
            workerCode = null,
            queueState = "ASSIGNED",
            stage = "NEW",
            assignedAppUserId = "u-1",
            assignedDisplayName = "Tư vấn A",
            assignedAt = null,
            assignmentOrigin = null,
            priorityReclaimDueAt = null,
            lastReclaimReason = null,
            reclaimedToPoolCount = 0,
            firstAttemptAt = null,
            lastAttemptAt = null,
            lastMeaningfulTouchAt = null,
            lastOutcomeCode = null,
            nextActionDueAt = null,
            latestSourceChannel = "ZALO_OA",
            targetProjectId = "PRJ_1",
            targetProjectName = "Samsung Bắc Ninh",
            targetIndustrialParkId = null,
            targetIndustrialParkName = null,
            hasNewInboundTouch = true,
            reappliedAfterDnc = false,
            offboardingOriginKind = null,
            offboardingPartnerName = null,
            offboardingLastProjectName = null,
            offboardingLastOffDate = null,
            daysSinceOff = null,
            offboardingLeaveReason = null,
            stopCareProposedAt = null,
            stopCareProposedByDisplayName = null,
            stopCareProposedReasonCode = null,
            stopCareProposedNote = null,
            archivedToStopCare = false,
            stopCareReasonCode = null,
            stopCareNote = null,
            tags = emptyList(),
            version = 1,
            createdAt = "2026-12-15T01:00:00Z"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Column {
                    CrmTelesaleLeadCard(lead = lead, canManageCrm = false, viewModel = vm)
                }
            }
        }
        composeTestRule.waitForIdle()

        val touchBadgeBounds = composeTestRule.onNodeWithText("Web/OA mới tương tác", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val callBounds = composeTestRule.onNodeWithTag("crm_lead_call_$cycleId")
            .fetchSemanticsNode().boundsInRoot
        val quickLogBounds = composeTestRule.onNodeWithTag("crm_lead_quicklog_$cycleId")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Compact Ghi nhanh pill must sit on the same horizontal row to the right of Web/OA mới tương tác",
            kotlin.math.abs(touchBadgeBounds.center.y - quickLogBounds.center.y) <= 10f &&
                callBounds.left >= touchBadgeBounds.right - 2f &&
                quickLogBounds.left > callBounds.right - 2f
        )
    }

    @Test
    fun `crmBubbleChatRoot rendersThreadQuickRepliesOpenFullApp andMainRootDeepLinksPushConversation`() {
        val agentId = "11111111-2222-4333-8444-555555555544"
        val convId = "conv-bubble-ui-1"
        val cycleId = "cycle-bubble-ui-1"
        val readPosts = java.util.Collections.synchronizedList(mutableListOf<String>())

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST" && path == "/api/crm/inbox/conversations/$convId/read") {
                    readPosts.add(request.body.readUtf8())
                    return MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}""")
                }
                return when {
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
                            """
                            {
                              "ok": true,
                              "data": {
                                "conversation": {
                                  "conversation_id": "$convId",
                                  "channel_kind": "ZALO_OA",
                                  "contact_full_name": "Ngô Thị Hương",
                                  "care_cycle_id": "$cycleId",
                                  "has_phone": true,
                                  "phone_masked": false,
                                  "handover_mode": "HUMAN_TALKING",
                                  "effective_handover_mode": "HUMAN_TALKING",
                                  "window_free_until": "2099-01-01T00:00:00Z"
                                },
                                "cycle": {
                                  "care_cycle_id": "$cycleId",
                                  "queue_state": "ASSIGNED",
                                  "stage": "CONTACTING",
                                  "version": 1
                                },
                                "contact": {
                                  "contact_id": "ct_huong",
                                  "full_name": "Ngô Thị Hương",
                                  "primary_phone": "0912345678",
                                  "do_not_contact": false
                                },
                                "messages": [
                                  {
                                    "message_id": "m_b_1",
                                    "direction": "INBOUND_CUSTOMER",
                                    "content_type": "TEXT",
                                    "body_text": "Em xin lịch phỏng vấn ạ",
                                    "created_at": "2026-12-15T03:00:00Z"
                                  }
                                ],
                                "free_window_open": true,
                                "api_window_open": true,
                                "human_active": true,
                                "phone_masked": false
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/inbox/quick-replies" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"items":[{"project_id":"P1","project_name":"Dự án A","snippets":[{"command":"/pv","title":"Lịch phỏng vấn","body":"Mời bạn phỏng vấn 8h sáng mai"}]}]}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        // 1. CrmBubbleChatRoot renders thread, `/` quick replies, calls POST .../read, and wires Open Full App button
        val (bubbleVm, _, _) = setupTestEnv(dispatcher)
        var openedFullAppCycleId: String? = null
        var openedFullApp = false
        composeTestRule.setContent {
            MyApplicationTheme {
                CrmBubbleChatRoot(
                    conversationId = convId,
                    viewModel = bubbleVm,
                    onCloseBubble = {},
                    onOpenFullApp = { cid ->
                        openedFullApp = true
                        openedFullAppCycleId = cid
                    }
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            bubbleVm.crmInboxActiveThread.value != null && readPosts.isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ngô Thị Hương", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Em xin lịch phỏng vấn ạ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_inbox_composer_input").assertIsDisplayed().performTextReplacement("/pv")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_inbox_quick_replies_tray").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_bubble_open_full_app_button").assertIsDisplayed().performClick()
        assertTrue(openedFullApp)
        assertEquals(cycleId, openedFullAppCycleId)
        assertTrue(readPosts.isNotEmpty())
        assertEquals("2026-12-15T03:00:00.000Z", JSONObject(readPosts.last()).getString("read_through_at"))
    }

    @Test
    fun `miniBiAppRoot deepLinksPushNotificationConversationIdDirectlyIntoCrmInboxThread`() {
        val agentId = "11111111-2222-4333-8444-555555555545"
        val convId = "conv-deeplink-ui-2"
        val cycleId = "cycle-deeplink-ui-2"

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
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
                            """{"ok":true,"data":{"conversation":{"conversation_id":"$convId","channel_kind":"ZALO_OA","contact_full_name":"Khách DeepLink","care_cycle_id":"$cycleId"},"messages":[{"message_id":"m_dl_1","direction":"INBOUND_CUSTOMER","content_type":"TEXT","body_text":"Em nhắn từ thông báo ạ","created_at":"2026-12-15T03:01:00Z"}],"free_window_open":true,"phone_masked":false}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        val (mainVm, _, _) = setupTestEnv(dispatcher)
        var consumedDeepLink = false
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(
                    viewModel = mainVm,
                    pendingCrmInboxConversationId = if (consumedDeepLink) null else convId,
                    pendingCrmInboxCareCycleId = cycleId,
                    onConsumePendingCrmInboxDeepLink = { consumedDeepLink = true }
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            consumedDeepLink &&
                mainVm.currentDestination.value == MainDestination.CRM &&
                mainVm.crmActiveHubTab.value == "inbox" &&
                mainVm.crmInboxActiveConversationId.value == convId &&
                mainVm.crmInboxActiveThread.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Em nhắn từ thông báo ạ", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `crmBubbleChatRoot showsRetryButtonWhenCrmAccessReturns5xx andRecoversOnTap`() {
        val agentId = "11111111-2222-4333-8444-555555555546"
        val convId = "conv-bubble-retry-5xx"
        val failAccess = java.util.concurrent.atomic.AtomicBoolean(true)

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$agentId","display_name":"Tư vấn viên An","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" -> {
                        if (failAccess.get()) {
                            MockResponse().setResponseCode(503).setBody("""{"ok":false,"code":"CRM_UNAVAILABLE"}""")
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_AGENT"],"can_operate_leads":true,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":false}}"""
                            )
                        }
                    }
                    path.startsWith("/api/crm/inbox/conversations/$convId?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation":{"conversation_id":"$convId","channel_kind":"ZALO_OA","contact_full_name":"Khách Phục Hồi"},"messages":[{"message_id":"m_rec_1","direction":"INBOUND_CUSTOMER","content_type":"TEXT","body_text":"Đã tải lại thành công","created_at":"2026-12-15T04:05:00Z"}],"free_window_open":true,"phone_masked":false}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                CrmBubbleChatRoot(
                    conversationId = convId,
                    viewModel = vm,
                    onCloseBubble = {},
                    onOpenFullApp = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && !vm.crmAccessError.value.isNullOrBlank()
        }
        composeTestRule.waitForIdle()
        failAccess.set(false)
        composeTestRule.onNodeWithTag("crm_bubble_retry_access_button").assertIsDisplayed().performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmInboxActiveThread.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Đã tải lại thành công", useUnmergedTree = true).assertIsDisplayed()
    }
}
