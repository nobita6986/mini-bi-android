package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CrmInboxContract
import com.example.data.CrmInboxConversationsFilter
import com.example.data.CrmInboxDeepLinkTarget
import com.example.data.CrmInboxLocalReadStore
import com.example.data.CrmInboxWindowKind
import com.example.data.CrmInboxZnsInviteInput
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.isEndpointUnavailable404
import com.example.ui.MiniBiViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrmInboxContractTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private val tempFiles = mutableListOf<File>()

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
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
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

    private fun createRepository(): MiniBiRepository {
        return MiniBiRepository(
            context = context,
            database = database,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = newTempFile("inbox_cookie", ".enc"),
            timeAnchorStorageFile = newTempFile("inbox_anchor", ".enc"),
            savedCredentialsStorageFile = newTempFile("inbox_saved", ".enc"),
            directEntryDraftsStorageFile = newTempFile("inbox_drafts", ".enc"),
            preferencesStorageFile = newTempFile("inbox_prefs", ".preferences_pb"),
            cookieCipher = JvmAes256GcmCookieCipher()
        )
    }

    private fun assertZeroDisallowedHeaders(request: RecordedRequest) {
        disallowedAuthorityHeaders.forEach { header ->
            assertNull("Disallowed authority header '$header' must NEVER be sent", request.getHeader(header))
        }
    }

    @Test
    fun `roleTabs queryWhitelist and errorCodeMappings match live Backend 875d57c2 contracts`() {
        // 1. CRM_AGENT -> STRICTLY 1 tab ("Hội thoại của tôi")
        val agentTabs = CrmInboxContract.getInboxTabsForRole(canManageCrm = false)
        assertEquals(1, agentTabs.size)
        assertEquals("MY_ASSIGNED", agentTabs.single().bucket)
        assertEquals("Hội thoại của tôi", agentTabs.single().label)

        // 2. CRM_MANAGER / CRM_ADMIN -> 4 tonal tabs with exact copy (NEVER "Đang phụ trách" or "Convert")
        val managerTabs = CrmInboxContract.getInboxTabsForRole(canManageCrm = true)
        assertEquals(
            listOf(
                "NEEDS_ASSIGNMENT" to "Chưa gán / Cần hỗ trợ",
                "BOT_ACTIVE" to "Bot đang trả lời",
                "HUMAN_ACTIVE" to "Đang tư vấn",
                "CAPTURED_OR_CONVERTED" to "Đã có SĐT / Chốt việc"
            ),
            managerTabs.map { it.bucket to it.label }
        )
        managerTabs.forEach { tab ->
            assertFalse(tab.label.contains("Đang phụ trách"))
            assertFalse(tab.label.contains("Convert", ignoreCase = true))
        }

        // 3. Query builder whitelist & CRM_AGENT hard-lock
        val staffUuid = "11111111-2222-4333-8444-555555555555"
        val attemptedFilter = CrmInboxConversationsFilter(
            bucket = "CLAIMABLE_QUEUE",
            channelKind = "ZALO_OA",
            assignedAppUserId = staffUuid,
            onlySlaBreached = true,
            search = "Nguyễn\nVăn\tA   " + "x".repeat(150),
            page = 2,
            pageSize = 20
        )
        val agentPath = CrmInboxContract.buildConversationsQueryPath(attemptedFilter, canManageCrm = false)
        assertTrue(agentPath.contains("bucket=MY_ASSIGNED"))
        assertFalse("CRM_AGENT query must NEVER send CLAIMABLE_QUEUE", agentPath.contains("CLAIMABLE_QUEUE"))
        assertFalse("CRM_AGENT query must NEVER send assigned_app_user_id", agentPath.contains("assigned_app_user_id"))
        assertTrue(agentPath.contains("channel_kind=ZALO_OA"))
        assertTrue(agentPath.contains("only_sla_breached=true"))

        val managerPath = CrmInboxContract.buildConversationsQueryPath(
            attemptedFilter.copy(bucket = "NEEDS_ASSIGNMENT", channelKind = null, onlySlaBreached = false, search = ""),
            canManageCrm = true
        )
        assertTrue(managerPath.contains("bucket=NEEDS_ASSIGNMENT"))
        assertTrue(managerPath.contains("assigned_app_user_id=$staffUuid"))
        assertFalse("channel_kind must be omitted when all", managerPath.contains("channel_kind"))
        assertFalse("search must be omitted when blank", managerPath.contains("search"))

        // 4. All 19 CRM Inbox error codes + MAINTENANCE_MODE dynamic passthrough + Domain 404 isolation
        assertFalse(BackendHttpClient.HOME_PROFILE_CRM_CODE_MESSAGES.containsKey("MAINTENANCE_MODE"))
        val expectedErrorMap = listOf(
            Triple(400, "CRM_WINDOW_EXPIRED", "Đã hết cửa sổ chat tự do (7 ngày). Vui lòng gửi lời mời ZNS để mở lại hội thoại."),
            Triple(400, "ZNS_TEMPLATE_NOT_CONFIGURED", "Kênh Zalo OA chưa cấu hình Mã mẫu ZNS mời tư vấn."),
            Triple(400, "ZNS_PHONE_NOT_AVAILABLE", "Hồ sơ chưa có số điện thoại hợp lệ để gửi lời mời ZNS."),
            Triple(403, "CRM_CONVERSATION_MESSAGE_IMMUTABLE", "Tin nhắn đã ghi nhận không thể chỉnh sửa hoặc xóa."),
            Triple(404, "CHANNEL_ACCOUNT_NOT_FOUND", "Không tìm thấy kênh kết nối Zalo OA / Fanpage."),
            Triple(404, "CONVERSATION_NOT_FOUND", "Không tìm thấy hội thoại."),
            Triple(404, "CONTACT_NOT_FOUND", "Không tìm thấy thông tin liên hệ khách hàng."),
            Triple(409, "CHANNEL_ACCOUNT_CONFLICT", "Kênh này đã tồn tại."),
            Triple(409, "CONVERSATION_ALREADY_CLAIMED", "Hội thoại này vừa được nhân sự khác nhận xử lý."),
            Triple(409, "CONVERSATION_ALREADY_ASSIGNED", "Hội thoại này đã được giao cho nhân sự khác."),
            Triple(409, "CHANNEL_INACTIVE", "Kênh Zalo OA / Fanpage này đang bị tạm dừng."),
            Triple(502, "ZALO_CS_SEND_FAILED", "Zalo OA từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc token."),
            Triple(502, "ZALO_ZNS_SEND_FAILED", "Gửi thẻ ZNS qua Zalo OA thất bại. Vui lòng kiểm tra mẫu ZNS hoặc SĐT."),
            Triple(502, "FACEBOOK_SEND_FAILED", "Facebook Messenger từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc Page Token."),
            Triple(502, "CHANNEL_TRANSPORT_ERROR", "Không kết nối được tới máy chủ Zalo OA / Facebook."),
            Triple(502, "CHANNEL_SEND_FAILED", "Gửi tin nhắn qua kênh thất bại. Vui lòng thử lại."),
            Triple(503, "CHANNEL_TOKEN_MISSING", "Kênh chưa được cấu hình Access Token."),
            Triple(503, "CRM_TOKEN_CRYPTO_NOT_CONFIGURED", "Máy chủ chưa cấu hình khóa mã hóa token kênh."),
            Triple(503, "CRM_TOKEN_DECRYPT_FAILED", "Không giải mã được token kênh. Vui lòng liên hệ Quản trị viên.")
        )
        expectedErrorMap.forEach { (status, code, expectedMsg) ->
            val mapped = BackendHttpClient.mapHttpError(status, code, "server raw msg")
            assertEquals("Mismatch for $code", expectedMsg, mapped.message)
            if (code == "CONVERSATION_NOT_FOUND" || code == "CONTACT_NOT_FOUND" || code == "CHANNEL_ACCOUNT_NOT_FOUND") {
                assertFalse("Domain 404 '$code' must NEVER trigger host-level isEndpointUnavailable404()", mapped.isEndpointUnavailable404())
            }
        }
    }

    @Test
    fun `resolveInboxWindowStatus covers all 5 banners with exact Web BI parity`() {
        val nowMs = HomeContractParseHelper.isoToMs("2026-12-14T10:00:00Z")

        // 1. conversation == null
        val noConv = CrmInboxContract.parseThreadDetail(JSONObject("""{"ok":true,"data":{"conversation":null,"messages":[]}}"""))
        val st1 = CrmInboxContract.resolveInboxWindowStatus(noConv, nowMs)
        assertEquals(CrmInboxWindowKind.NO_CONVERSATION, st1.kind)
        assertEquals("Chưa có hội thoại Zalo OA / Facebook", st1.primaryText)
        assertFalse(st1.canSendMessage)
        assertTrue(st1.offerZnsInvite)

        // 2. !free_window_open && !api_window_open
        val expired = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": { "conversation_id": "conv_2", "channel_kind": "ZALO_OA" },
                    "free_window_open": false,
                    "api_window_open": false,
                    "human_active": true
                  }
                }
                """.trimIndent()
            )
        )
        val st2 = CrmInboxContract.resolveInboxWindowStatus(expired, nowMs)
        assertEquals(CrmInboxWindowKind.WINDOW_EXPIRED, st2.kind)
        assertEquals("Đã hết cửa sổ chat tự do — Gửi lời mời ZNS để mở lại", st2.primaryText)
        assertFalse(st2.canSendMessage)
        assertTrue(st2.offerZnsInvite)

        // 3a. human_active with active countdown (25m left) + real `window_free_until` on conversation
        val humanWithUntil = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": {
                      "conversation_id": "conv_3",
                      "channel_kind": "ZALO_OA",
                      "handover_mode": "HUMAN_TALKING",
                      "effective_handover_mode": "HUMAN_TALKING",
                      "window_free_until": "2026-12-15T04:00:00Z",
                      "window_api_until": "2026-12-21T10:00:00Z"
                    },
                    "free_window_open": true,
                    "api_window_open": true,
                    "human_active": true,
                    "human_active_until": "2026-12-14T10:25:00Z"
                  }
                }
                """.trimIndent()
            )
        )
        assertTrue(humanWithUntil.conversation!!.humanActive)
        assertTrue(humanWithUntil.conversation!!.botPaused)
        val st3a = CrmInboxContract.resolveInboxWindowStatus(humanWithUntil, nowMs)
        assertEquals(CrmInboxWindowKind.HUMAN_HANDOFF_ACTIVE, st3a.kind)
        assertEquals("Đang nhường nhân viên tư vấn (Bot tạm dừng · còn 25p)", st3a.primaryText)
        assertEquals("Đang tư vấn · Bot dừng 25p", st3a.compactPrimaryText)
        assertEquals("Phiên chat miễn phí · còn 18 giờ", st3a.secondaryText)
        assertTrue(st3a.canSendMessage)

        // 3b. human_active with null/expired human_active_until (no `· còn Xp`)
        val humanNoUntil = humanWithUntil.copy(humanActiveUntil = "2026-12-14T09:50:00Z")
        val st3b = CrmInboxContract.resolveInboxWindowStatus(humanNoUntil, nowMs)
        assertEquals("Đang nhường nhân viên tư vấn (Bot tạm dừng)", st3b.primaryText)
        assertEquals("Đang tư vấn · Bot tạm dừng", st3b.compactPrimaryText)
        assertTrue(st3b.canSendMessage)

        // 4. free_window_open (hours, minutes, and null timestamp without fabricated "còn 1 phút")
        val freeHours = humanWithUntil.copy(humanActive = false, freeWindowExpiresAt = "2026-12-14T15:30:00Z")
        val st4h = CrmInboxContract.resolveInboxWindowStatus(freeHours, nowMs)
        assertEquals(CrmInboxWindowKind.FREE_WINDOW_OPEN, st4h.kind)
        assertEquals("Phiên chat miễn phí · còn 5 giờ", st4h.primaryText)
        assertEquals("Miễn phí · còn 5g", st4h.compactPrimaryText)
        assertTrue(st4h.canSendMessage)

        val freeMins = humanWithUntil.copy(humanActive = false, freeWindowExpiresAt = "2026-12-14T10:42:00Z")
        val st4m = CrmInboxContract.resolveInboxWindowStatus(freeMins, nowMs)
        assertEquals("Phiên chat miễn phí · còn 42 phút", st4m.primaryText)
        assertEquals("Miễn phí · còn 42 phút", st4m.compactPrimaryText)

        val freeNullTimestamp = humanWithUntil.copy(humanActive = false, freeWindowExpiresAt = null)
        val st4Null = CrmInboxContract.resolveInboxWindowStatus(freeNullTimestamp, nowMs)
        assertEquals("Phiên chat miễn phí", st4Null.primaryText)
        assertEquals("Miễn phí", st4Null.compactPrimaryText)

        // 5. api_window_open via `window_api_until` (7-day CSKH mode + null timestamp without fabricated "còn 1 ngày")
        val apiOnly = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": {
                      "conversation_id": "conv_5",
                      "channel_kind": "ZALO_OA",
                      "effective_handover_mode": "BOT_ACTIVE",
                      "window_api_until": "2026-12-19T10:00:00Z"
                    },
                    "free_window_open": false,
                    "api_window_open": true,
                    "human_active": false
                  }
                }
                """.trimIndent()
            )
        )
        assertFalse(apiOnly.conversation!!.humanActive)
        assertFalse(apiOnly.conversation!!.botPaused)
        val st5 = CrmInboxContract.resolveInboxWindowStatus(apiOnly, nowMs)
        assertEquals(CrmInboxWindowKind.API_CS_WINDOW_OPEN, st5.kind)
        assertEquals("Cửa sổ CSKH 7 ngày · còn 5 ngày", st5.primaryText)
        assertEquals("CSKH 7 ngày · còn 5 ngày", st5.compactPrimaryText)
        assertEquals("Phiên chat miễn phí 24h/48h đã hết · gửi theo chế độ CSKH", st5.secondaryText)
        assertTrue(st5.canSendMessage)

        val apiNullTimestamp = apiOnly.copy(apiWindowExpiresAt = null)
        assertEquals("Cửa sổ CSKH 7 ngày", CrmInboxContract.resolveInboxWindowStatus(apiNullTimestamp, nowMs).primaryText)
        assertEquals("CSKH 7 ngày", CrmInboxContract.resolveInboxWindowStatus(apiNullTimestamp, nowMs).compactPrimaryText)
    }

    @Test
    fun `slashQuickReplyReplacement projectGroupFlattening sec03ZnsAuthorizedPhones deepLinkSeparation and failedMessageErrorCode`() {
        // 1. Slash command detection & replacement (never triggers inside URLs)
        assertEquals("luong", CrmInboxContract.extractTrailingSlashCommand("/luong"))
        assertEquals("cong", CrmInboxContract.extractTrailingSlashCommand("Chào bạn /cong"))
        assertEquals("", CrmInboxContract.extractTrailingSlashCommand("Xin chào /"))
        assertNull(CrmInboxContract.extractTrailingSlashCommand("https://hrpartner.vn/jobs"))
        assertNull(CrmInboxContract.extractTrailingSlashCommand("Chào bạn"))

        assertEquals(
            "Mức lương cơ bản 9.500.000đ/tháng",
            CrmInboxContract.replaceTrailingSlashCommand("/luong", "Mức lương cơ bản 9.500.000đ/tháng")
        )
        assertEquals(
            "Dạ anh ơi, Mức lương cơ bản 9.500.000đ/tháng",
            CrmInboxContract.replaceTrailingSlashCommand("Dạ anh ơi, /luong", "Mức lương cơ bản 9.500.000đ/tháng")
        )

        // 2. Real Backend `CrmQuickReplyProjectGroup[]` (`snippets: [...]`): flattens groups, sorts target project to TOP, keeps other projects, matches projectName
        val realGroupsJson = JSONObject(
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
                      { "command": "/luong", "title": "Thu nhập Canon", "body": "Canon thu nhập 10-12 triệu" }
                    ]
                  },
                  {
                    "project_id": "PRJ_SAMSUNG",
                    "project_name": "Samsung Yên Phong",
                    "brief_id": "br_samsung",
                    "customer_name": "Samsung Electronics",
                    "industrial_park_name": "KCN Yên Phong",
                    "province_name": "Bắc Ninh",
                    "snippets": [
                      { "command": "/luong", "title": "Thu nhập Samsung", "body": "Samsung thu nhập 11-14 triệu" },
                      { "command": "/ktx", "title": "Ký túc xá", "body": "Có KTX miễn phí và xe đưa đón" }
                    ]
                  }
                ]
              }
            }
            """.trimIndent()
        )
        val flattened = CrmInboxContract.parseQuickReplies(realGroupsJson)
        assertEquals(3, flattened.size)
        val prioritizedLuong = CrmInboxContract.filterAndPrioritizeQuickReplies(
            allSnippets = flattened,
            preferredProjectId = "PRJ_SAMSUNG",
            slashQuery = "luong"
        )
        // Sorts PRJ_SAMSUNG first while keeping PRJ_CANON available for cross-project consulting!
        assertEquals(listOf("PRJ_SAMSUNG_luong", "PRJ_CANON_luong"), prioritizedLuong.map { it.quickReplyId })

        val byProjectNameQuery = CrmInboxContract.filterAndPrioritizeQuickReplies(
            allSnippets = flattened,
            preferredProjectId = "PRJ_SAMSUNG",
            slashQuery = "canon"
        )
        assertEquals(listOf("PRJ_CANON_luong"), byProjectNameQuery.map { it.quickReplyId })

        // 3. SEC-03 Manager unassigned guard, masked phone guard, and ZNS `authorizedPhones` attached-contact-only guard
        val unassignedThread = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": { "conversation_id": "conv_u", "channel_kind": "ZALO_OA", "has_phone": false },
                    "cycle": { "care_cycle_id": "cy_1", "queue_state": "QUEUED", "stage": "NEW", "version": 1 },
                    "contact": { "contact_id": "ct_1", "primary_phone": "09****5678", "do_not_contact": false },
                    "free_window_open": true,
                    "phone_masked": true
                  }
                }
                """.trimIndent()
            )
        )
        assertFalse(CrmInboxContract.isThreadAssignedAndUnmasked(unassignedThread))
        assertTrue(CrmInboxContract.requiresManagerAssignmentBeforeSend(unassignedThread, canManageCrm = true))
        assertFalse(CrmInboxContract.canDialThreadPhone(unassignedThread))
        assertFalse(CrmInboxContract.canSendZnsInvite(unassignedThread))

        // Assigned thread where conversation has a phone preview, NOT attached to contact yet -> ZNS MUST be blocked until + Gắn SĐT!
        val unattachedPhoneThread = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": { "conversation_id": "conv_no_ct_phone", "channel_kind": "ZALO_OA", "primary_phone": "0912345678", "has_phone": false },
                    "cycle": { "care_cycle_id": "cy_1", "queue_state": "ASSIGNED", "stage": "CONTACTING", "version": 2 },
                    "contact": { "contact_id": "ct_1", "primary_phone": null, "phones": [], "do_not_contact": false },
                    "free_window_open": false,
                    "api_window_open": false,
                    "phone_masked": false
                  }
                }
                """.trimIndent()
            )
        )
        assertTrue(CrmInboxContract.resolveAuthorizedZnsPhones(unattachedPhoneThread).isEmpty())
        assertFalse("ZNS must be disabled when contact has 0 attached phones", CrmInboxContract.canSendZnsInvite(unattachedPhoneThread))

        val assignedThread = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": { "conversation_id": "conv_a", "channel_kind": "ZALO_OA", "channel_account_id": "oa_1", "has_phone": true },
                    "cycle": { "care_cycle_id": "cy_1", "queue_state": "ASSIGNED", "stage": "CONTACTING", "version": 2 },
                    "contact": {
                      "contact_id": "ct_1",
                      "primary_phone": "0912345678",
                      "phones": [
                        { "contact_phone_id": "p1", "phone_normalized": "0912345678", "is_primary": true, "active": true },
                        { "contact_phone_id": "p2", "phone_normalized": "0988776655", "is_primary": false, "active": true }
                      ],
                      "do_not_contact": false
                    },
                    "messages": [
                      {
                        "message_id": "m_failed",
                        "direction": "OUTBOUND_AGENT",
                        "content_type": "TEXT",
                        "body_text": "Alo anh",
                        "delivery_status": "FAILED",
                        "error_code": "ZALO_CS_SEND_FAILED",
                        "created_at": "2026-12-14T10:00:00Z"
                      }
                    ],
                    "free_window_open": true,
                    "phone_masked": false
                  }
                }
                """.trimIndent()
            )
        )
        assertTrue(CrmInboxContract.isThreadAssignedAndUnmasked(assignedThread))
        assertFalse(CrmInboxContract.requiresManagerAssignmentBeforeSend(assignedThread, canManageCrm = true))
        assertTrue(CrmInboxContract.canDialThreadPhone(assignedThread))
        assertEquals(listOf("0912345678", "0988776655"), CrmInboxContract.resolveAuthorizedZnsPhones(assignedThread))
        assertTrue(CrmInboxContract.canSendZnsInvite(assignedThread))
        assertEquals(
            "Zalo OA từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc token.",
            assignedThread.messages.single().deliveryError
        )
        assertFalse(
            "do_not_contact must block ZNS invite",
            CrmInboxContract.canSendZnsInvite(
                assignedThread.copy(contact = assignedThread.contact!!.copy(doNotContact = true))
            )
        )

        // 4. Deep-link route parser strictly separates conversationId and careCycleId
        assertEquals(
            CrmInboxDeepLinkTarget(isInboxRoute = true, conversationId = "conv-99", careCycleId = null, bucket = "NEEDS_ASSIGNMENT"),
            CrmInboxContract.parseInboxDeepLinkRoute("/crm/inbox?bucket=NEEDS_ASSIGNMENT&conversation_id=conv-99")
        )
        assertEquals(
            CrmInboxDeepLinkTarget(isInboxRoute = true, conversationId = null, careCycleId = "cycle-77", bucket = null),
            CrmInboxContract.parseInboxDeepLinkRoute("/crm/inbox?care_cycle_id=cycle-77")
        )
        assertEquals(
            CrmInboxDeepLinkTarget(isInboxRoute = true, conversationId = "conv-path-1", careCycleId = null, bucket = null),
            CrmInboxContract.parseInboxDeepLinkRoute("/crm/inbox/conv-path-1")
        )
    }

    @Test
    fun `inboxServiceMutations send Origin header-only Idempotency-Key handle 201 and 200 replay attach-phone protectedOwner and CONVERSATION_NOT_FOUND safety`() = runBlocking {
        val recorded = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())
        val convId = "11111111-aaaa-4bbb-8ccc-222222222222"
        var sendCallCount = 0

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                recorded.add(request to body)
                val path = request.path.orEmpty()
                return when {
                    path == "/api/crm/inbox/conversations/$convId/messages" && request.method == "POST" -> {
                        sendCallCount += 1
                        if (sendCallCount == 1) {
                            // Real Backend `CrmRecordOutboundMessageResult` flat in `data` WITHOUT `body_text`
                            MockResponse().setResponseCode(201).setBody(
                                """{"ok":true,"data":{"message_id":"m1","conversation_id":"$convId","sender_kind":"AGENT","content_type":"TEXT","delivery_status":"SENT","created_at":"2026-12-14T10:05:00Z","replayed":false}}"""
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"message_id":"m1","conversation_id":"$convId","sender_kind":"AGENT","content_type":"TEXT","delivery_status":"SENT","created_at":"2026-12-14T10:05:00Z","replayed":true}}"""
                            )
                        }
                    }
                    path == "/api/crm/inbox/conversations/$convId/assign" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","care_cycle_id":"cy1","queue_state":"ASSIGNED","assigned_app_user_id":"u1","assigned_display_name":"Quản lý A"}}"""
                        )
                    path == "/api/crm/inbox/conversations/next/assign" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","queue_state":"ASSIGNED"}}"""
                        )
                    path == "/api/crm/inbox/conversations/$convId/attach-phone" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","contact_id":"ct_prot","care_cycle_id":"cy_prot","phone_normalized":"0987654321","reassigned_to_protected_owner":true,"assigned_display_name":"Nguyễn Tư Vấn Cũ"}}"""
                        )
                    path == "/api/crm/inbox/zns-invite" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"data":{"conversation_id":"$convId","message_id":"m_zns_1","replayed":false}}"""
                        )
                    path.startsWith("/api/crm/inbox/conversations/missing-conv") ->
                        MockResponse().setResponseCode(404).setBody(
                            """{"ok":false,"code":"CONVERSATION_NOT_FOUND","message":"Not found"}"""
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        val expectedOrigin = BackendHttpClient.extractOrigin(server.url("/"))
        val app = context.applicationContext as Application
        val vm = MiniBiViewModel(app, repo)
        try {
            val idem1 = vm.resolveStickyCrmIdempotencyKey("inbox_msg:$convId", "$convId|Xin chào anh", "crm_msg")
            val idem1Retry = vm.resolveStickyCrmIdempotencyKey("inbox_msg:$convId", "$convId|Xin chào anh", "crm_msg")
            val idem2Edited = vm.resolveStickyCrmIdempotencyKey("inbox_msg:$convId", "$convId|Xin chào anh ạ", "crm_msg")
            assertEquals("Same payload retry MUST preserve Idempotency-Key", idem1, idem1Retry)
            assertNotEquals("Changed input MUST rotate Idempotency-Key", idem1, idem2Edited)

            // 201 initial send + 200 idempotent replay
            val firstSend = repo.crmInboxService.sendMessage(convId, "  Xin chào anh\u0007  ", idem1)
            assertFalse(firstSend.replayed)
            assertEquals("m1", firstSend.message?.messageId)
            assertEquals("OUTBOUND_AGENT", firstSend.message?.directionKind)
            assertEquals("Xin chào anh", firstSend.message?.bodyText)

            val replaySend = repo.crmInboxService.sendMessage(convId, "Xin chào anh", idem1)
            assertTrue(replaySend.replayed)

            // Assign, Claim Next, Attach-Phone (protected owner reassignment), ZNS Invite
            val assigned = repo.crmInboxService.assignConversation(convId, "CLAIM", idempotencyKey = "crm_claim_1")
            assertEquals("ASSIGNED", assigned.queueState)

            val claimedNext = repo.crmInboxService.claimNextConversation(idempotencyKey = "crm_next_1")
            assertEquals(convId, claimedNext.conversationId)

            val attached = repo.crmInboxService.attachPhone(convId, "0987 654 321", isSharedPhone = false, idempotencyKey = "crm_ph_1")
            assertTrue(attached.reassignedToProtectedOwner)
            assertEquals("0987654321", attached.phoneNormalized)

            val znsRes = repo.crmInboxService.sendZnsInvite(
                CrmInboxZnsInviteInput(careCycleId = "cy1", contactId = "ct1", channelAccountId = "oa1", phone = "0912345678"),
                idempotencyKey = "crm_zns_1"
            )
            assertEquals("m_zns_1", znsRes.messageId)

            // Protocol invariants across EVERY POST to /api/crm/inbox/**
            val postRequests = recorded.filter { it.first.method == "POST" }
            assertEquals(6, postRequests.size)
            postRequests.forEach { (req, rawBody) ->
                assertEquals(expectedOrigin, req.getHeader("Origin"))
                val idemHeader = req.getHeader("Idempotency-Key")
                assertNotNull("POST ${req.path} must carry Idempotency-Key header", idemHeader)
                assertTrue(idemHeader!!.startsWith("crm_"))
                assertZeroDisallowedHeaders(req)
                assertTrue(rawBody.toByteArray(Charsets.UTF_8).size <= CrmInboxContract.MAX_REQUEST_BODY_BYTES)
                val bodyJson = JSONObject(rawBody)
                assertFalse("JSON body for ${req.path} must NEVER include idempotency_key", bodyJson.has("idempotency_key"))
            }

            // CONVERSATION_NOT_FOUND 404 maps cleanly and NEVER triggers host-level endpoint disablement
            val err404 = runCatching {
                repo.crmInboxService.fetchConversationThread("missing-conv")
            }.exceptionOrNull() as BackendApiException
            assertEquals(404, err404.statusCode)
            assertEquals("CONVERSATION_NOT_FOUND", err404.backendCode)
            assertEquals("Không tìm thấy hội thoại.", err404.message)
            assertFalse(err404.isEndpointUnavailable404())
            assertFalse(vm.crmUnavailable.value)
        } finally {
            vm.cancelScopeForTest()
            repo.closeForTest()
        }
    }

    @Test
    fun `forbiddenCopyHygieneScan across CrmInboxScreens CrmHubAndLeadsScreens HomeWorkspaceSection and MiniBiViewModel`() {
        val forbiddenUiLiterals = listOf(
            "Đang phụ trách",
            "Tầng 1",
            "Tầng 2",
            "Tầng 3",
            "(DNC)",
            "sau DNC",
            "/ DNC",
            "Kho chờ QUEUED",
            "(QUEUED)",
            "(ASSIGNED)",
            "Chiến dịch",
            "chiến dịch",
            "Nhân sự MKT",
            "Nhân viên MKT",
            "NV MKT",
            "Kho chờ tự nhận",
            "Nhận hội thoại tiếp theo"
        )
        val scannedFiles = listOf(
            File("src/main/java/com/example/ui/screens/CrmInboxScreens.kt"),
            File("src/main/java/com/example/ui/screens/CrmHubAndLeadsScreens.kt"),
            File("src/main/java/com/example/ui/screens/HomeWorkspaceSection.kt"),
            File("src/main/java/com/example/ui/MiniBiViewModel.kt")
        ).map { f -> if (f.exists()) f else File("app", f.path) }

        assertTrue(scannedFiles.all { it.isFile })
        scannedFiles.forEach { file ->
            val codeWithoutComments = file.readLines()
                .map { it.trim() }
                .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
                .joinToString("\n")
            forbiddenUiLiterals.forEach { forbidden ->
                assertFalse("Forbidden UI copy '$forbidden' found in ${file.name}", codeWithoutComments.contains(forbidden))
            }
            assertFalse(
                "Forbidden 'nhận hội thoại tiếp theo' copy found in ${file.name}",
                codeWithoutComments.contains("nhận hội thoại tiếp theo", ignoreCase = true)
            )
        }
    }

    @Test
    fun `localReadStore serverTimestampWatermarks effectiveUnreadCount isoVariants and hostActorIsolation`() {
        // 1. Server ISO-8601 timestamp variants (Z, +00:00, +07:00, +07, with/without ms/microseconds, space separator)
        val baseUtcMs = CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T01:30:45Z")
        assertNotNull(baseUtcMs)
        assertEquals(baseUtcMs, CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T01:30:45.000Z"))
        assertEquals(baseUtcMs, CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T01:30:45+00:00"))
        assertEquals(baseUtcMs, CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15 01:30:45+00"))
        assertEquals(baseUtcMs, CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T08:30:45+07:00"))
        assertEquals(baseUtcMs, CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15 08:30:45+07"))
        assertEquals(
            baseUtcMs!! + 256L,
            CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T08:30:45.256789+07:00")
        )
        assertNull(CrmInboxContract.parseServerTimestampMillisOrNull(null))
        assertNull(CrmInboxContract.parseServerTimestampMillisOrNull(""))
        assertNull(CrmInboxContract.parseServerTimestampMillisOrNull("not-a-timestamp"))

        // 2. Read -> drops to 0; metadata-only updated_at does NOT resurrect; newer inbound message -> reappears!
        val convT1 = CrmInboxContract.parseConversationSummary(
            JSONObject(
                """
                {
                  "conversation_id": "conv_pa2b_1",
                  "channel_kind": "ZALO_OA",
                  "contact_full_name": "Nguyễn Thị Lan",
                  "unread_count": 1,
                  "sla_breached": true,
                  "last_message_at": "2026-12-15T01:30:45Z",
                  "updated_at": "2026-12-15T01:30:45Z"
                }
                """.trimIndent()
            )
        )
        assertEquals(1, CrmInboxContract.effectiveUnreadCount(convT1, emptyMap()))

        val prefsName = "test_pa2b_read_${System.nanoTime()}"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val store = CrmInboxLocalReadStore(prefs = prefs, maxEntriesPerScope = 50)
        val prodHost = "https://bi.hrpartner.vn"
        val uatHost = "https://bi.x-ai.click"
        val userA = "11111111-2222-4333-8444-555555555501"
        val userB = "11111111-2222-4333-8444-555555555502"

        val threadRead = CrmInboxContract.parseThreadDetail(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "conversation": {
                      "conversation_id": "conv_pa2b_1",
                      "channel_kind": "ZALO_OA",
                      "last_message_at": "2026-12-15T08:30:45+07:00"
                    },
                    "messages": [
                      {
                        "message_id": "m1",
                        "direction": "INBOUND_CUSTOMER",
                        "content_type": "TEXT",
                        "body_text": "Em hỏi việc làm ạ",
                        "created_at": "2026-12-15 01:30:45+00"
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        val threadWatermark = CrmInboxContract.resolveThreadServerWatermarkMs(threadRead)!!
        val watermarksAfterRead = store.recordWatermark(prodHost, userA, "conv_pa2b_1", threadWatermark)

        // Immediately drops unread badge to 0 while keeping `slaBreached == true` untouched!
        assertEquals(0, CrmInboxContract.effectiveUnreadCount(convT1, watermarksAfterRead))
        assertTrue(convT1.slaBreached)
        assertEquals(0, CrmInboxContract.totalEffectiveUnreadCount(listOf(convT1), watermarksAfterRead))

        // Non-message metadata `updated_at` bump MUST NOT falsely resurrect unread badge when `last_message_at` is unchanged
        val convMetadataOnlyBump = convT1.copy(updatedAt = "2026-12-15T01:35:00Z")
        assertEquals(0, CrmInboxContract.effectiveUnreadCount(convMetadataOnlyBump, watermarksAfterRead))

        // Customer sends a newer message (`01:36:10.500Z` > `01:30:45Z`) -> unread badge reappears automatically!
        val convNewerMsg = convT1.copy(
            unreadCount = 2,
            lastMessageAt = "2026-12-15T01:36:10.500Z",
            lastInboundAt = "2026-12-15T01:36:10.500Z"
        )
        assertEquals(2, CrmInboxContract.effectiveUnreadCount(convNewerMsg, watermarksAfterRead))
        assertEquals(2, CrmInboxContract.totalEffectiveUnreadCount(listOf(convNewerMsg), watermarksAfterRead))

        // Older timestamp poll never regresses existing watermark; newer poll advances watermark
        val noRegression = store.recordWatermark(prodHost, userA, "conv_pa2b_1", baseUtcMs - 10_000L)
        assertEquals(baseUtcMs, noRegression["conv_pa2b_1"])
        val advanced = store.recordWatermark(
            prodHost,
            userA,
            "conv_pa2b_1",
            CrmInboxContract.parseServerTimestampMillisOrNull("2026-12-15T01:36:10.500Z")!!
        )
        assertEquals(0, CrmInboxContract.effectiveUnreadCount(convNewerMsg, advanced))

        // 3. Persistence across store reload + strict isolation by `(serverBaseUrl, actorAppUserId)`
        val reloadedStore = CrmInboxLocalReadStore(prefs = prefs)
        assertEquals(
            advanced,
            reloadedStore.loadWatermarks("HTTPS://BI.HRPARTNER.VN/", userA.uppercase())
        )
        assertTrue("Different account on same host must NOT inherit read watermarks", reloadedStore.loadWatermarks(prodHost, userB).isEmpty())
        assertTrue("Same account on UAT host must NOT inherit Prod read watermarks", reloadedStore.loadWatermarks(uatHost, userA).isEmpty())
        assertEquals(1, CrmInboxContract.effectiveUnreadCount(convT1, reloadedStore.loadWatermarks(prodHost, userB)))
    }
}

private object HomeContractParseHelper {
    fun isoToMs(iso: String): Long = com.example.data.HomeContract.parseIsoInstantMillisOrNow(iso)
}
