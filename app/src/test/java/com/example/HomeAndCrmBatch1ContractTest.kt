package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CrmContract
import com.example.data.CrmConvertByCccdInput
import com.example.data.CrmCreateLeadInput
import com.example.data.CrmLeadsFilterState
import com.example.data.CrmRecordAttemptInput
import com.example.data.CrmUpsertAppointmentInput
import com.example.data.HOME_QUICK_LAUNCH_MAX_PINS
import com.example.data.HOME_QUICK_LAUNCH_MAX_SLOTS
import com.example.data.HomeCardStatus
import com.example.data.HomeCardTier
import com.example.data.HomeContract
import com.example.data.HrpProfileSelfEditValidation
import com.example.data.MANDATORY_PROFILE_READ_ONLY_COPY
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.QuickLaunchSlotSource
import com.example.data.QuickLaunchStoredState
import com.example.data.isEndpointUnavailable404
import com.example.ui.BottomBarSlot
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.resolveBottomBarSlots
import com.example.ui.resolveDefaultLandingDestination
import com.example.ui.resolveMainNavigationDestinations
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
class HomeAndCrmBatch1ContractTest {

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
            cookieStorageFile = newTempFile("cookie", ".enc"),
            timeAnchorStorageFile = newTempFile("anchor", ".enc"),
            savedCredentialsStorageFile = newTempFile("saved", ".enc"),
            directEntryDraftsStorageFile = newTempFile("drafts", ".enc"),
            preferencesStorageFile = newTempFile("prefs", ".preferences_pb"),
            cookieCipher = JvmAes256GcmCookieCipher()
        )
    }

    private fun assertZeroDisallowedHeaders(request: RecordedRequest) {
        disallowedAuthorityHeaders.forEach { header ->
            assertNull("Disallowed authority header '$header' must NEVER be sent", request.getHeader(header))
        }
    }

    @Test
    fun `homeSummaryAndHrpProfileContract parses 8+1 cards ranks BoD and degraded and supports fresh=1`() = runBlocking {
        val recordedRequests = java.util.Collections.synchronizedList(mutableListOf<RecordedRequest>())
        val summaryJson = """
            {
              "ok": true,
              "data": {
                "generated_at": "2026-12-11T02:00:00.000Z",
                "today_vn": "2026-12-11",
                "actor": {
                  "app_user_id": "11111111-2222-4333-8444-555555555555",
                  "display_name": "Nguyễn Văn Quản Trị",
                  "person_id": "22222222-2222-4333-8444-555555555555",
                  "recruiter_id": "33333333-2222-4333-8444-555555555555",
                  "employee_code": "HRP001"
                },
                "capabilities": {
                  "has_recruitment_reporting_scope": true,
                  "recruitment_reporting_audience": "all",
                  "is_full_admin": true,
                  "is_bod": true,
                  "can_operate_crm": true,
                  "can_manage_crm": true,
                  "can_admin_crm": true,
                  "can_view_crm_bod_analytics": true,
                  "can_direct_entry": true,
                  "is_project_manager": true,
                  "is_project_accountant": false,
                  "can_approve_leave_and_explanations": true,
                  "can_review_work_reports": true,
                  "can_view_attendance_report": true,
                  "can_view_leave_admin": true,
                  "can_view_vendor_finance": true,
                  "can_view_vendor_finance_all": true,
                  "can_record_vendor_finance": true,
                  "can_reconcile_vendor_finance": true,
                  "can_view_bod_0pii": true,
                  "can_view_admin": true,
                  "has_work_report_obligations": true,
                  "can_access_leave": true,
                  "allowed_worker_tabs": ["managed", "recruited", "all"]
                },
                "cards_status": {
                  "profile_banner": "ok",
                  "card_crm_operate": "ok",
                  "card_crm_manage": "degraded",
                  "card_recruit_ops": "ok",
                  "card_manager_people": "disabled",
                  "card_attendance_self": "ok",
                  "card_partner_finance": "ok",
                  "card_admin": "ok",
                  "card_bod_0pii": "ok"
                },
                "profile_banner": {
                  "profile_state": "LINKED",
                  "read_only": true,
                  "href": "/profile",
                  "missing_fields": ["phone", "leave_work_start_date"],
                  "missing_count": 2,
                  "is_complete": false,
                  "person_id": "22222222-2222-4333-8444-555555555555",
                  "employee_code": "HRP001",
                  "job_title": "Giám đốc vận hành"
                },
                "card_crm_operate": {
                  "scope_mode": "MINE",
                  "overdue_count": 2,
                  "due_today_count": 3,
                  "today_appointments_count": 1,
                  "sla_breached_count": 1,
                  "total_active_count": 10,
                  "items": [],
                  "inbox_items": [],
                  "managed_project_appointments": []
                },
                "card_crm_manage": null,
                "card_recruit_ops": {
                  "is_project_manager": true,
                  "my_hired_week_count": 4,
                  "my_hired_month_count": 15,
                  "pending_confirmation_count": 2,
                  "cccd_needs_review_count": 0,
                  "open_posts_count": 5,
                  "my_open_posts_count": 1,
                  "transfer_unread_count": 0,
                  "pending_items": [],
                  "qlda_salary_advance_attention": null,
                  "worker_attendance_anomalies": null
                },
                "card_manager_people": null,
                "card_attendance_self": {
                  "today_vn": "2026-12-11",
                  "today_checkin": { "checked_in": true, "checkin_count": 1, "first_checkin_at": "2026-12-11T01:05:00Z", "last_checkin_at": "2026-12-11T01:05:00Z" },
                  "month_attendance": { "year_month": "2026-12", "checked_in_days": 9, "total_checkins": 18, "approved_leave_days_units": 0, "approved_explanations_count": 0 },
                  "leave": { "profile_configured": true, "employment_status": "OFFICIAL", "available_units": 15, "reserved_units": 0, "pending_requests_count": 0, "carry_over_units": 0, "carry_over_expires_after_date": null },
                  "my_explanations": { "pending_count": 0, "today_eligible_missing_or_late_count": 0 },
                  "my_work_reports": { "has_obligations": false, "active_count": 0, "overdue_count": 0, "rejected_count": 0, "items": [] },
                  "bulletins": { "unread_count": 0, "items": [] }
                },
                "card_partner_finance": {
                  "can_view_vendor_finance": true,
                  "can_record_vendor_finance": true,
                  "can_reconcile_vendor_finance": true,
                  "can_view_shared_advance": true,
                  "visibility_scope": "ALL",
                  "vendor_finance": {
                    "overdue_payable_minor": 0,
                    "overdue_entry_count": 0,
                    "partners_with_overdue_count": 0,
                    "due_today_payable_minor": 0,
                    "due_today_entry_count": 0,
                    "shared_advance_balance_minor": 0,
                    "uninitialized_vendor_count": 0,
                    "hot_subledgers": []
                  },
                  "salary_advance_accountant": null
                },
                "card_admin": {
                  "maintenance": { "bi_enabled": false, "bi_message": "", "portal_enabled": false, "portal_message": "", "version": 1 },
                  "open_review_holds_count": 0,
                  "cccd_needs_review_count": 0,
                  "total_users_count": 120,
                  "active_users_count": 115,
                  "disabled_users_count": 5,
                  "active_persons_count": 110,
                  "unlinked_active_users_count": 0
                },
                "card_bod_0pii": {
                  "strict_zero_pii": true,
                  "workforce_3_channels": {
                    "hired_30d_total": 310,
                    "working_on_count": 1450,
                    "waiting_pending_count": 22,
                    "off_total_count": 90,
                    "d7_retention_pct": 84.5,
                    "channels": [
                      { "channel_key": "hrp_direct", "hired_30d": 150, "working_on": 700 },
                      { "channel_key": "hrp_ctv", "hired_30d": 60, "working_on": 250 },
                      { "channel_key": "vendor", "hired_30d": 100, "working_on": 500 }
                    ]
                  },
                  "crm_30d_and_omnichannel": {
                    "total_cycles_30d": 800,
                    "contacted_30d": 650,
                    "interview_scheduled_30d": 210,
                    "converted_30d": 95,
                    "conversion_rate_pct": 11.88,
                    "pending_reconcile_count": 4,
                    "can_edit_dispatch_weights": true,
                    "omnichannel": {
                      "total_conversations_30d": 420,
                      "zalo_conversations_30d": 300,
                      "facebook_conversations_30d": 120,
                      "phone_captured_30d": 180,
                      "sla_breached_open_count": 2,
                      "avg_first_response_seconds": 95.0
                    }
                  },
                  "salary_advance_supervisory": null,
                  "vendor_finance_overdue": null
                }
              }
            }
        """.trimIndent()

        val profileJson = """
            {
              "ok": true,
              "profile": {
                "profile_state": "LINKED",
                "viewer_mode": "SELF",
                "can_edit_fields": false,
                "guidance": null,
                "person": {
                  "person_id": "22222222-2222-4333-8444-555555555555",
                  "employee_code": "HRP001",
                  "full_name": "Nguyễn Văn Quản Trị",
                  "status": "ACTIVE",
                  "joined_on": "2024-03-15",
                  "phone": "0901234567",
                  "contact_email": "quantri@hrpartner.vn",
                  "address": "Hà Nội",
                  "job_title": "Giám đốc vận hành",
                  "missing_fields": []
                },
                "employment_dates": {
                  "joined_on": "2024-03-15",
                  "leave_employment_status": "OFFICIAL"
                },
                "organization_and_projects": {
                  "active_department": { "name": "Ban Điều Hành" },
                  "business_roles": ["BOD"],
                  "app_authz_groups": [{ "group_name": "Toàn quyền BI" }],
                  "project_manager_assignments": []
                },
                "attendance_leave_work": {
                  "leave": { "balance": { "available_units": 15 } }
                }
              }
            }
        """.trimIndent()

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedRequests.add(request)
                return when (request.path) {
                    "/api/home/summary", "/api/home/summary?fresh=1" ->
                        MockResponse().setResponseCode(200).setBody(summaryJson)
                    "/api/hrp-profiles/me" ->
                        MockResponse().setResponseCode(200).setBody(profileJson)
                    else ->
                        MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        try {
            val summary1 = repo.homeAndProfileService.fetchHomeSummary(fresh = false)
            val summaryFresh = repo.homeAndProfileService.fetchHomeSummary(fresh = true)
            val myProfile = repo.homeAndProfileService.fetchMyHrpProfile()

            assertNotNull(summary1)
            assertNotNull(summaryFresh)
            assertNotNull(myProfile)
            assertEquals(listOf("/api/home/summary", "/api/home/summary?fresh=1", "/api/hrp-profiles/me"), recordedRequests.map { it.path })
            recordedRequests.forEach { assertZeroDisallowedHeaders(it) }

            // Card 0 mandatory read-only copy & missing field fallback ("leave_work_start_date" -> "Thông tin bổ sung")
            val banner = summary1!!.profileBanner!!
            val bannerDesc = HomeContract.buildProfileBannerDescriptionVi(banner)
            assertTrue(bannerDesc.contains("Số điện thoại"))
            assertTrue(bannerDesc.contains("Thông tin bổ sung"))
            assertTrue(bannerDesc.contains(MANDATORY_PROFILE_READ_ONLY_COPY))

            // Top-level `profile` (NOT `data`) parsed cleanly & locked read-only
            assertEquals("HRP001", myProfile!!.person?.employeeCode)
            assertEquals("Ban Điều Hành", myProfile.activeDepartmentName)
            assertEquals(false, myProfile.canEditFields)
            assertEquals("7,5 ngày", HomeContract.formatHalfDaysVi(myProfile.leaveAvailableUnits!!))

            // Exact ranking: P0 (`card_crm_operate`) -> `card_bod_0pii` (10_000) -> P1 (`card_crm_manage` degraded, `card_recruit_ops`) -> P2 (`card_partner_finance`, `card_admin`, `card_attendance_self`), while `disabled` (`card_manager_people`) is hidden
            val ranked = HomeContract.rankHomeCards(summary1)
            assertEquals(
                listOf(
                    "card_crm_operate",
                    "card_bod_0pii",
                    "card_crm_manage",
                    "card_recruit_ops",
                    "card_partner_finance",
                    "card_admin",
                    "card_attendance_self"
                ),
                ranked.map { it.id }
            )
            assertEquals(HomeCardTier.P0, ranked[0].tier)
            assertEquals(10_000, ranked[1].priorityScore)
            assertEquals(HomeCardStatus.DEGRADED, ranked[2].status)
            assertFalse("Degraded card must never collapse to quiet bar", ranked[2].quiet)

            // Legacy test stub safety
            assertNull(HomeContract.parseHomeSummaryOrNull(JSONObject("""{"ok":true,"data":{}}""")))
            assertNull(HomeContract.parseHomeSummaryOrNull(JSONObject("""{"ok":true,"data":[]}""")))
            assertFalse(CrmContract.parseCrmAccess(JSONObject("""{"ok":true,"data":{}}""")).canAccess)
            assertFalse(CrmContract.parseCrmAccess(JSONObject("""{"ok":true,"data":[]}""")).canAccess)
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `httpClient passes through 503 MAINTENANCE_MODE server message distinguishes endpoint 404 from domain 404 and supports deleteJson`() = runBlocking {
        // 1. Static override maps MUST NEVER contain MAINTENANCE_MODE
        assertFalse(BackendHttpClient.HOME_PROFILE_CRM_CODE_MESSAGES.containsKey("MAINTENANCE_MODE"))

        val recorded = java.util.Collections.synchronizedList(mutableListOf<RecordedRequest>())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recorded.add(request)
                return when (request.path) {
                    "/api/home/summary" -> MockResponse()
                        .setResponseCode(503)
                        .setHeader("Retry-After", "300")
                        .setBody(
                            """
                            {
                              "ok": false,
                              "code": "MAINTENANCE_MODE",
                              "error": "MAINTENANCE_MODE",
                              "scope": "bi",
                              "message": "Hệ thống BI đang nâng cấp dữ liệu đến 23:30."
                            }
                            """.trimIndent()
                        )
                    "/api/undeployed-html" -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "text/html")
                        .setBody("<html><body>404 Not Found</body></html>")
                    "/api/flag-disabled" -> MockResponse()
                        .setResponseCode(404)
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    "/api/crm/leads/00000000-0000-4000-8000-000000000001" -> MockResponse()
                        .setResponseCode(404)
                        .setBody("""{"ok":false,"code":"CARE_CYCLE_NOT_FOUND"}""")
                    "/api/crm/presets/11111111-1111-4111-8111-111111111111?expected_version=3" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"data":{"preset_id":"11111111-1111-4111-8111-111111111111","deleted":true,"version":4}}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        try {
            // 503 MAINTENANCE_MODE passes through custom admin message
            val maintErr = runCatching { repo.homeAndProfileService.fetchHomeSummary() }.exceptionOrNull() as BackendApiException
            assertEquals(503, maintErr.statusCode)
            assertEquals("MAINTENANCE_MODE", maintErr.backendCode)
            assertEquals("Hệ thống BI đang nâng cấp dữ liệu đến 23:30.", maintErr.message)

            // 404 text/html & 404 NOT_FOUND -> isEndpointUnavailable404() == true
            val html404 = runCatching { repo.httpClient.getJson("/api/undeployed-html") }.exceptionOrNull() as BackendApiException
            assertTrue(html404.isEndpointUnavailable404())

            val flag404 = runCatching { repo.httpClient.getJson("/api/flag-disabled") }.exceptionOrNull() as BackendApiException
            assertTrue(flag404.isEndpointUnavailable404())

            // Domain 404 codes -> isEndpointUnavailable404() == false!
            val domain404Codes = listOf(
                "CARE_CYCLE_NOT_FOUND",
                "APPOINTMENT_NOT_FOUND",
                "CONVERSION_NOT_FOUND",
                "PRESET_NOT_FOUND",
                "DISPUTE_NOT_FOUND",
                "CONVERSATION_NOT_FOUND",
                "ENTRY_NOT_FOUND",
                "WORKER_NOT_FOUND",
                "TAG_NOT_FOUND",
                "CHANNEL_ACCOUNT_NOT_FOUND",
                "PERSON_NOT_FOUND",
                "CRM_NOT_FOUND"
            )
            domain404Codes.forEach { code ->
                val mapped = BackendHttpClient.mapHttpError(404, code, null)
                assertFalse("Domain 404 '$code' must NEVER trigger endpoint disablement", mapped.isEndpointUnavailable404())
            }
            val liveCareCycle404 = runCatching {
                repo.crmService.fetchLeadDetail("00000000-0000-4000-8000-000000000001", canManageCrm = false)
            }.exceptionOrNull() as BackendApiException
            assertFalse(liveCareCycle404.isEndpointUnavailable404())
            assertEquals("Không tìm thấy chu kỳ chăm sóc.", liveCareCycle404.message)

            // deleteJson empty body + Origin + Idempotency-Key header + no Content-Type
            repo.crmService.deleteFilterPreset(
                presetId = "11111111-1111-4111-8111-111111111111",
                expectedVersion = 3,
                idempotencyKey = "crm_preset_del_test123"
            )
            val delReq = recorded.last()
            assertEquals("DELETE", delReq.method)
            assertEquals(0L, delReq.bodySize)
            assertNull("Empty DELETE body must not attach Content-Type", delReq.getHeader("Content-Type"))
            assertEquals("crm_preset_del_test123", delReq.getHeader("Idempotency-Key"))
            assertEquals(BackendHttpClient.extractOrigin(server.url("/")), delReq.getHeader("Origin"))
            assertZeroDisallowedHeaders(delReq)
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `crmMutations attach Origin and header-only Idempotency-Key while z_strictObject POST routes omit idempotency_key in JSON body`() = runBlocking {
        val requests = java.util.Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, String>>())
        val cycleId = "aaaaaaaa-1111-4222-8333-444444444444"
        val apptId = "bbbbbbbb-1111-4222-8333-444444444444"
        val entryId = "cccccccc-1111-4222-8333-444444444444"

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val bodyStr = request.body.readUtf8()
                requests.add(request to bodyStr)
                val path = request.path.orEmpty()
                return when {
                    path == "/api/crm/notifications" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"updated_count":1,"unread_count":0}}""")
                    path == "/api/crm/leads/phone-check" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"phone_normalized":"0901234567","existing_crm":null,"former_worker":null}}""")
                    path == "/api/crm/disputes/lookup" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[{"entry_id":"$entryId","employee_code":"CN001","worker_name":"Lê Thị B","project_id":"PRJ_01","project_name":"Samsung","first_work_date":"2026-12-01","entry_recruiter_name":"QLDA","has_open_dispute_by_me":false}]}}""")
                    path == "/api/crm/leads" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody("""{"ok":true,"data":{"contact_id":"c1","care_cycle_id":"$cycleId","queue_state":"ASSIGNED","stage":"NEW","dedup_outcome":"NEW_CONTACT_AND_CYCLE","reapplied_after_dnc":false}}""")
                    path == "/api/crm/leads/$cycleId/attempts" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody("""{"ok":true,"data":{"attempt_id":"att1","care_cycle_id":"$cycleId","queue_state":"ASSIGNED","stage":"CONTACTING","version":2,"do_not_contact":false}}""")
                    path == "/api/crm/leads/$cycleId/appointments" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"appointment_id":"$apptId","care_cycle_id":"$cycleId","cycle_stage":"INTERVIEW_SCHEDULED","cycle_queue_state":"ASSIGNED","version":2}}""")
                    path == "/api/crm/leads/$cycleId/convert-tier1" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"conversion":{"conversion_id":"cv1","status":"WAITING_ENTRY"},"worker_id":"w1","worker_code":"NLD001","created_new_worker":true}}""")
                    path == "/api/crm/leads/tags" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"updated_count":1,"care_cycle_ids":["$cycleId"]}}""")
                    path == "/api/crm/leads/stop-care" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"action":"PROPOSE_STOP_CARE","processed_count":1}}""")
                    path == "/api/crm/disputes" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody("""{"ok":true,"data":{"dispute_id":"d1","status":"OPEN","version":1}}""")
                    path.startsWith("/api/crm/disputes") && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"page":1,"page_size":20,"total":1,"items":[{"dispute_id":"d1","entry_id":"$entryId","employee_code":"CN001","worker_name":"Lê Thị B","project_id":"PRJ_01","project_name":"Samsung","first_work_date":"2026-12-01","status":"OPEN","reason":"Tôi đã tư vấn ứng viên đầy đủ","created_at":"2026-12-11T01:00:00Z","version":1}]}}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        val expectedOrigin = BackendHttpClient.extractOrigin(server.url("/"))
        try {
            // 3 z.strictObject POST routes (NO idempotency_key in JSON body!)
            repo.crmService.markNotificationsRead(notificationIds = listOf("n1", "n2"), markAll = false)
            repo.crmService.checkPhoneLive("0901234567")
            val lookup = repo.crmService.lookupEntriesForDispute(phoneOrCccd = "0901234567")
            assertEquals(1, lookup.size)

            // Mutating POST routes (header-only Idempotency-Key, NEVER in JSON body!)
            repo.crmService.createManualLead(CrmCreateLeadInput(fullName = "Trần Văn C", phone = "0901234567"), "idem_lead_1")
            repo.crmService.recordContactAttempt(
                careCycleId = cycleId,
                input = CrmRecordAttemptInput(expectedVersion = 1, channel = "CALL", outcomeCode = "CONNECTED_INTERESTED"),
                canManageCrm = false,
                idempotencyKey = "idem_att_1"
            )
            // Appointments: BOTH create AND update MUST use HTTP POST (NO PATCH!)
            repo.crmService.upsertAppointment(
                careCycleId = cycleId,
                input = CrmUpsertAppointmentInput(appointmentKind = "INTERVIEW", scheduledAt = "2026-12-12T09:00:00+07:00"),
                idempotencyKey = "idem_appt_create"
            )
            repo.crmService.upsertAppointment(
                careCycleId = cycleId,
                input = CrmUpsertAppointmentInput(
                    appointmentId = apptId,
                    expectedVersion = 1,
                    appointmentKind = "INTERVIEW",
                    status = "COMPLETED",
                    scheduledAt = "2026-12-12T09:00:00+07:00"
                ),
                idempotencyKey = "idem_appt_update"
            )
            val convRes = repo.crmService.convertByCccd(
                careCycleId = cycleId,
                input = CrmConvertByCccdInput(
                    cccd = "001099012345",
                    displayName = "Trần Văn C",
                    dateOfBirthIso = "1999-05-15",
                    gender = "MALE",
                    targetProjectId = "PRJ_01"
                ),
                idempotencyKey = "idem_cccd_1"
            )
            assertEquals("cv1", convRes.conversionId)
            repo.crmService.updateCycleTags(listOf(cycleId), listOf("tag1"), "SET", "idem_tag_1")
            repo.crmService.manageStopCare("PROPOSE_STOP_CARE", listOf(cycleId), "NO_LONGER_INTERESTED", "Khách có việc", false, "idem_stop_1")
            repo.crmService.createDispute(entryId, "Ứng viên đã được tôi tư vấn và đặt lịch phỏng vấn", cycleId, "idem_disp_1")
            val disputesPage = repo.crmService.fetchDisputes()
            assertEquals(1, disputesPage.total)

            // Verify every recorded POST request
            val postRequests = requests.filter { it.first.method == "POST" }
            assertEquals(11, postRequests.size)
            assertFalse("Appointments MUST NOT use HTTP PATCH", requests.any { it.first.method == "PATCH" })
            assertFalse("Card 1 / Quick-Log MUST NEVER call /activities", requests.any { it.first.path.orEmpty().contains("/activities") })

            postRequests.forEach { (req, rawBody) ->
                assertEquals("Every POST must send Origin header", expectedOrigin, req.getHeader("Origin"))
                assertZeroDisallowedHeaders(req)
                val parsedBody = JSONObject(rawBody)
                assertFalse("JSON body for ${req.path} must NEVER contain idempotency_key", parsedBody.has("idempotency_key"))
            }

            // Plural notification_ids verified
            val notifBody = JSONObject(postRequests[0].second)
            assertEquals(2, notifBody.getJSONArray("notification_ids").length())

            // Appointment update sent POST with appointment_id + expected_version
            val apptUpdateReq = postRequests[6]
            assertEquals("POST", apptUpdateReq.first.method)
            val apptUpdateBody = JSONObject(apptUpdateReq.second)
            assertEquals(apptId, apptUpdateBody.getString("appointment_id"))
            assertEquals(1, apptUpdateBody.getInt("expected_version"))
            assertEquals("idem_appt_update", apptUpdateReq.first.getHeader("Idempotency-Key"))

            // Sticky idempotency key on ViewModel: same payload -> sticky key; changed payload -> fresh key
            val app = context.applicationContext as android.app.Application
            val vm = MiniBiViewModel(app, repo)
            try {
                val k1 = vm.resolveStickyCrmIdempotencyKey("slotA", "payload_v1", "crm_att")
                val k2 = vm.resolveStickyCrmIdempotencyKey("slotA", "payload_v1", "crm_att")
                val k3 = vm.resolveStickyCrmIdempotencyKey("slotA", "payload_v2", "crm_att")
                assertEquals(k1, k2)
                assertNotEquals(k1, k3)
            } finally {
                vm.cancelScopeForTest()
            }
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `crmAgentHardLocks mineOnly vendorRedaction 4StopCareReasons and maskedPhoneDialGuard`() {
        // 1. CRM_AGENT query hard-locked to pool_view=MINE
        val attemptedCommonPool = CrmLeadsFilterState(poolView = "COMMON_POOL", stage = "NEW")
        val agentPath = CrmContract.buildLeadsQueryPath(attemptedCommonPool, canManageCrm = false)
        assertTrue(agentPath.contains("pool_view=MINE"))
        assertFalse(agentPath.contains("COMMON_POOL"))

        val managerPath = CrmContract.buildLeadsQueryPath(attemptedCommonPool, canManageCrm = true)
        assertTrue(managerPath.contains("pool_view=COMMON_POOL"))

        // 2. Vendor origin & partner name redacted for CRM_AGENT
        val rawLeadsJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [{
                  "care_cycle_id": "c1",
                  "contact_id": "ct1",
                  "full_name": "Phạm Văn D",
                  "primary_phone": "09****4567",
                  "phone_masked": true,
                  "queue_state": "QUEUED",
                  "stage": "NEW",
                  "offboarding_origin_kind": "VENDOR",
                  "offboarding_partner_name": "Công ty Cung ứng XYZ",
                  "version": 1
                }],
                "pagination": { "page": 1, "page_size": 20, "total_count": 1, "total_pages": 1 }
              }
            }
            """.trimIndent()
        )
        val agentLeads = CrmContract.parseLeadsPage(rawLeadsJson, canManageCrm = false)
        assertNull(agentLeads.items.single().offboardingOriginKind)
        assertNull(agentLeads.items.single().offboardingPartnerName)

        val managerLeads = CrmContract.parseLeadsPage(rawLeadsJson, canManageCrm = true)
        assertEquals("VENDOR", managerLeads.items.single().offboardingOriginKind)
        assertEquals("Công ty Cung ứng XYZ", managerLeads.items.single().offboardingPartnerName)

        // 3. Outcomes & 4-reason Stop-Care for CRM_AGENT
        val agentOutcomes = CrmContract.visibleOutcomesForRole(canManageCrm = false).map { it.first }
        assertFalse(agentOutcomes.contains("CONNECTED_DO_NOT_CONTACT"))
        assertTrue(CrmContract.visibleOutcomesForRole(canManageCrm = true).map { it.first }.contains("CONNECTED_DO_NOT_CONTACT"))

        val agentStopReasons = CrmContract.visibleStopCareReasonsForRole(canManageCrm = false).map { it.first }
        assertEquals(
            listOf("UNREACHABLE_OR_WRONG_NUMBER", "NO_LONGER_INTERESTED", "HAS_STABLE_JOB", "OTHER"),
            agentStopReasons
        )
        assertFalse(agentStopReasons.contains("DISCIPLINARY_OR_INELIGIBLE"))
        assertEquals(5, CrmContract.visibleStopCareReasonsForRole(canManageCrm = true).size)

        // 4. Dialable phone guard
        assertFalse(CrmContract.isDialablePhone("0901234567", phoneMasked = true))
        assertFalse(CrmContract.isDialablePhone("09****4567", phoneMasked = false))
        assertFalse(CrmContract.isDialablePhone("12345", phoneMasked = false))
        assertFalse(CrmContract.isDialablePhone("0901234567", phoneMasked = false, isPureBodViewer = true))
        assertTrue(CrmContract.isDialablePhone("0901234567", phoneMasked = false, isPureBodViewer = false))
    }

    @Test
    fun `smartQuickLaunch exactHash 14dHalfLife 30sDedupe max2Pins max5Slots appUserIdIsolation and ZeroLeakRbac`() = runBlocking {
        val userA = "11111111-2222-4333-8444-aaaaaaaaaaaa"
        val userB = "11111111-2222-4333-8444-bbbbbbbbbbbb"
        val keyA = HomeContract.buildQuickLaunchStorageKey(userA)
        val keyB = HomeContract.buildQuickLaunchStorageKey(userB)
        assertTrue(keyA.matches(Regex("^bi:home-ql:v1:[0-9a-f]{16}$")))
        assertFalse("Storage key must be non-PII hash, never raw UUID", keyA.contains(userA))
        assertNotEquals(keyA, keyB)

        // 30s dedupe & 14-day half-life decay
        val t0 = 1_700_000_000_000L
        val m1 = HomeContract.recordQuickLaunchVisit(emptyMap(), "crm-leads", t0)
        assertEquals(1.0, m1["crm-leads"]!!.s, 0.0001)

        val mDeduped = HomeContract.recordQuickLaunchVisit(m1, "crm-leads", t0 + 15_000L)
        assertEquals("Within 30s window must not bump score or timestamp", m1, mDeduped)

        val fourteenDaysMs = 14L * 86_400_000L
        val decayedAt14d = HomeContract.computeQuickLaunchDecayedScore(2.0, fourteenDaysMs)
        assertEquals(1.0, decayedAt14d, 0.0001)

        val mAfter14d = HomeContract.recordQuickLaunchVisit(m1, "crm-leads", t0 + fourteenDaysMs)
        assertEquals(1.5, mAfter14d["crm-leads"]!!.s, 0.0001)

        // Max 2 pins & Zero-Leak RBAC
        val fullCaps = com.example.data.HomeCapabilitiesSummary(
            hasRecruitmentReportingScope = true,
            recruitmentReportingAudience = "all",
            isFullAdmin = false,
            isBod = false,
            canOperateCrm = true,
            canManageCrm = false,
            canAdminCrm = false,
            canViewCrmBodAnalytics = false,
            canDirectEntry = true,
            isProjectManager = true,
            isProjectAccountant = false,
            canApproveLeaveAndExplanations = false,
            canReviewWorkReports = false,
            canViewAttendanceReport = false,
            canViewLeaveAdmin = false,
            canViewVendorFinance = false,
            canViewVendorFinanceAll = false,
            canRecordVendorFinance = false,
            canReconcileVendorFinance = false,
            canViewBod0Pii = false,
            canViewAdmin = false,
            hasWorkReportObligations = true,
            canAccessLeave = true,
            allowedWorkerTabs = listOf("managed")
        )
        val allowed = HomeContract.filterZeroLeakEntries(fullCaps, isCrmAvailable = true)
        val allowedIds = allowed.map { it.entryId }.toSet()
        assertFalse(allowedIds.contains("dashboard"))
        assertFalse(allowedIds.contains("crm-today"))
        assertFalse(allowedIds.contains("crm-management")) // Agent has !canManageCrm
        assertFalse(allowedIds.contains("admin-users"))

        var pins = emptyList<String>()
        pins = HomeContract.toggleQuickLaunchPin(pins, "crm-leads", allowedIds)
        pins = HomeContract.toggleQuickLaunchPin(pins, "direct-entry", allowedIds)
        pins = HomeContract.toggleQuickLaunchPin(pins, "bulletins", allowedIds) // 3rd pin blocked!
        assertEquals(HOME_QUICK_LAUNCH_MAX_PINS, pins.size)
        assertEquals(listOf("crm-leads", "direct-entry"), pins)

        val slots = HomeContract.resolveQuickLaunchSlots(
            capabilities = fullCaps,
            storedState = QuickLaunchStoredState(
                pinnedIds = listOf("crm-leads", "admin-users", "direct-entry"), // "admin-users" revoked -> zero-leak dropped!
                usageMap = mapOf("leave" to com.example.data.QuickLaunchUsageRecord(s = 3.0, t = t0))
            ),
            activeCardIds = listOf("card_recruit_ops", "card_attendance_self"),
            nowMs = t0 + 60_000L,
            isCrmAvailable = true
        )
        assertEquals(HOME_QUICK_LAUNCH_MAX_SLOTS, slots.size)
        assertEquals("crm-leads", slots[0].entry.entryId)
        assertEquals(QuickLaunchSlotSource.PINNED, slots[0].source)
        assertEquals("direct-entry", slots[1].entry.entryId)
        assertEquals(QuickLaunchSlotSource.PINNED, slots[1].source)
        assertEquals("leave", slots[2].entry.entryId)
        assertEquals(QuickLaunchSlotSource.RECENT, slots[2].source)
        assertFalse(slots.any { it.entry.entryId == "admin-users" })

        // When CRM is unavailable on host, CRM shortcuts vanish immediately without wiping DataStore
        val slotsNoCrm = HomeContract.resolveQuickLaunchSlots(
            capabilities = fullCaps,
            storedState = QuickLaunchStoredState(pinnedIds = listOf("crm-leads", "direct-entry")),
            activeCardIds = listOf("card_recruit_ops"),
            nowMs = t0 + 60_000L,
            isCrmAvailable = false
        )
        assertFalse(slotsNoCrm.any { it.entry.entryId.startsWith("crm-") })

        // Verify per-actor DataStore isolation
        val repo = createRepository()
        try {
            repo.saveQuickLaunchState(userA, QuickLaunchStoredState(pinnedIds = listOf("crm-leads")))
            repo.saveQuickLaunchState(userB, QuickLaunchStoredState(pinnedIds = listOf("bulletins")))
            assertEquals(listOf("crm-leads"), repo.loadQuickLaunchState(userA).pinnedIds)
            assertEquals(listOf("bulletins"), repo.loadQuickLaunchState(userB).pinnedIds)
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `masterForbiddenCopyHygieneScan across Batch 1 UI sources and RecruitmentPostsScreen exact badge guard`() {
        val forbiddenUiLiterals = listOf(
            "Tầng 1",
            "Tầng 2",
            "Tầng 3",
            "3 tầng",
            "(DNC)",
            "sau DNC",
            "/ DNC",
            "Kho chờ QUEUED",
            "Đưa vào QUEUED",
            "(QUEUED)",
            "(ASSIGNED)",
            "(OPEN)",
            "(PENDING_REVIEW)",
            "(RECLAIM_EXPIRED)",
            "(ASSIGN)",
            "(REASSIGN)",
            "(APPROVE)",
            "(REJECT)",
            "(10 màu)",
            "Hẹn ra cổng",
            "Phiếu hẹn ra cổng",
            "Ra cổng nhận việc",
            "Kanban 5 cột",
            "CRM Hôm nay",
            "Kho NLĐ Vendor nghỉ",
            "Nhân sự MKT",
            "Nhân viên MKT",
            "NV MKT",
            "Đang phụ trách",
            "Chiến dịch",
            "chiến dịch",
            "Cho phép nhân sự MKT tự nhận việc",
            "Cho phép nhân viên tự nhận việc"
        )

        val uiFiles = listOf(
            File("src/main/java/com/example/ui/screens/HomeWorkspaceSection.kt"),
            File("src/main/java/com/example/ui/screens/CrmHubAndLeadsScreens.kt")
        ).map { f ->
            if (f.exists()) f else File("app", f.path)
        }
        assertTrue("Batch 1 UI source files must exist", uiFiles.all { it.isFile })

        uiFiles.forEach { file ->
            val lines = file.readLines()
                .map { it.trim() }
                .filterNot { it.startsWith("//") || it.startsWith("*") || it.startsWith("/*") }
            val codeWithoutComments = lines.joinToString("\n")
            forbiddenUiLiterals.forEach { forbidden ->
                assertFalse(
                    "Forbidden UI copy '$forbidden' found in ${file.name}",
                    codeWithoutComments.contains(forbidden)
                )
            }
            assertFalse(
                "Forbidden English 'cooldown' copy found in ${file.name}",
                Regex("cooldown", RegexOption.IGNORE_CASE).containsMatchIn(codeWithoutComments)
            )
        }

        // RecruitmentPostsScreen exact badge guard: zero "10+" anywhere in RecruitmentPostsScreen.kt
        val recFile = listOf(
            File("src/main/java/com/example/ui/screens/RecruitmentPostsScreen.kt"),
            File("app/src/main/java/com/example/ui/screens/RecruitmentPostsScreen.kt")
        ).first { it.isFile }
        assertFalse(
            "RecruitmentPostsScreen must display exact counts and NEVER '10+'",
            recFile.readText().contains("\"10+\"")
        )
    }

    @Test
    fun `bottomBarSlots alwaysCenterAttendanceAtSlot3 and defaultLandingIsAttendance`() {
        val fullActor = AppActor(
            appUserId = "u1",
            displayName = "Admin",
            capabilities = listOf("entry_read", "report_view"),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("all")
        )
        val noWorkersActor = AppActor(
            appUserId = "u2",
            displayName = "CRM Agent",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = emptyList()
        )
        val noDashboardNoWorkersActor = AppActor(
            appUserId = "u3",
            displayName = "Staff",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = emptyList()
        )

        // 1. 6 destinations (Admin/Manager with CRM): Drawer order & 5-slot BottomBar with ATTENDANCE at Slot #3 (index 2)
        val allowed6 = resolveMainNavigationDestinations(fullActor, canAccessCrm = true, isHomeSummaryAvailable = true)
        assertEquals(
            listOf(
                MainDestination.DASHBOARD,
                MainDestination.CRM,
                MainDestination.ATTENDANCE,
                MainDestination.WORKERS,
                MainDestination.WORK_REPORTS,
                MainDestination.RECRUITMENT
            ),
            allowed6
        )
        val (slots6, overflow6) = resolveBottomBarSlots(allowed6)
        assertEquals(
            listOf(
                BottomBarSlot.Destination(MainDestination.DASHBOARD),
                BottomBarSlot.Destination(MainDestination.CRM),
                BottomBarSlot.Destination(MainDestination.ATTENDANCE),
                BottomBarSlot.Destination(MainDestination.WORKERS),
                BottomBarSlot.More
            ),
            slots6
        )
        assertEquals(BottomBarSlot.Destination(MainDestination.ATTENDANCE), slots6[2])
        assertEquals(listOf(MainDestination.WORK_REPORTS, MainDestination.RECRUITMENT), overflow6)

        // 2. 5 destinations without CRM: ATTENDANCE at Slot #3 (index 2)
        val allowed5NoCrm = resolveMainNavigationDestinations(fullActor, canAccessCrm = false, isHomeSummaryAvailable = true)
        val (slots5NoCrm, overflow5NoCrm) = resolveBottomBarSlots(allowed5NoCrm)
        assertEquals(5, slots5NoCrm.size)
        assertEquals(BottomBarSlot.Destination(MainDestination.ATTENDANCE), slots5NoCrm[2])
        assertTrue(overflow5NoCrm.isEmpty())

        // 3. 5 destinations with CRM, without Workers: ATTENDANCE at Slot #3 (index 2)
        val allowed5Agent = resolveMainNavigationDestinations(noWorkersActor, canAccessCrm = true, isHomeSummaryAvailable = true)
        val (slots5Agent, overflow5Agent) = resolveBottomBarSlots(allowed5Agent)
        assertEquals(5, slots5Agent.size)
        assertEquals(BottomBarSlot.Destination(MainDestination.ATTENDANCE), slots5Agent[2])
        assertTrue(overflow5Agent.isEmpty())

        // 4. 5 destinations with CRM, without Dashboard: ATTENDANCE still centered at Slot #3 (index 2)
        val noDashWithWorkers = AppActor(
            appUserId = "u4",
            displayName = "Ops",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed")
        )
        val allowed5NoDash = resolveMainNavigationDestinations(noDashWithWorkers, canAccessCrm = true, isHomeSummaryAvailable = false)
        val (slots5NoDash, _) = resolveBottomBarSlots(allowed5NoDash)
        assertEquals(5, slots5NoDash.size)
        assertEquals(BottomBarSlot.Destination(MainDestination.ATTENDANCE), slots5NoDash[2])

        // 5. 3 destinations: ATTENDANCE centered at index 1
        val allowed3 = resolveMainNavigationDestinations(noDashboardNoWorkersActor, canAccessCrm = false, isHomeSummaryAvailable = false)
        val (slots3, _) = resolveBottomBarSlots(allowed3)
        assertEquals(3, slots3.size)
        assertEquals(BottomBarSlot.Destination(MainDestination.ATTENDANCE), slots3[1])

        // 6. Default landing is ALWAYS ATTENDANCE (Công & Phép)
        assertEquals(MainDestination.ATTENDANCE, resolveDefaultLandingDestination(fullActor))
        assertEquals(MainDestination.ATTENDANCE, resolveDefaultLandingDestination(noWorkersActor))
        assertEquals(MainDestination.ATTENDANCE, resolveDefaultLandingDestination(noDashboardNoWorkersActor))
    }

    @Test
    fun `hrp profile self-edit - parses can_edit_fields and person version, validates fields, and sends exact PATCH payload`() = runBlocking {
        val personId = "55555555-1111-4222-8333-444444444444"
        var capturedMethod: String? = null
        var capturedPath: String? = null
        var capturedIdemHeader: String? = null
        var capturedBody: org.json.JSONObject? = null

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when {
                    request.method == "GET" && request.path == "/api/hrp-profiles/me" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "profile_state": "LINKED",
                                "viewer_mode": "SELF",
                                "can_edit_fields": true,
                                "guidance": null,
                                "person": {
                                  "person_id": "$personId",
                                  "employee_code": "HRP0065",
                                  "full_name": "Nguyễn Thị Mây",
                                  "status": "ACTIVE",
                                  "phone": null,
                                  "contact_email": null,
                                  "address": null,
                                  "job_title": null,
                                  "version": 4,
                                  "missing_fields": ["phone", "contact_email", "address", "job_title"]
                                },
                                "employment_dates": { "joined_on": "2026-01-10", "leave_employment_status": "OFFICIAL" },
                                "account": { "app_user_id": "u1", "login_id": "maynt.td@hrpartner.vn", "display_name": "Nguyễn Thị Mây" },
                                "organization_and_projects": { "active_department": { "name": "Phòng Tuyển dụng" } }
                              }
                            }
                            """.trimIndent()
                        )
                    request.method == "PATCH" && request.path == "/api/hrp-profiles/$personId" -> {
                        capturedMethod = request.method
                        capturedPath = request.path
                        capturedIdemHeader = request.getHeader("Idempotency-Key")
                        capturedBody = org.json.JSONObject(request.body.readUtf8())
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "replayed": false,
                                  "person_id": "$personId",
                                  "version": 5,
                                  "phone": "0912345678",
                                  "contact_email": "maynt@hrpartner.vn",
                                  "address": "Bắc Giang",
                                  "job_title": "Trưởng nhóm Tuyển dụng",
                                  "updated_at": "2026-12-14T04:15:00Z",
                                  "audit_event_id": "77777777-1111-4222-8333-444444444444"
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                }
            }
        }

        // Validation guards
        assertTrue(HomeContract.validateProfileSelfEdit("123", "", "", "") is HrpProfileSelfEditValidation.Invalid)
        assertTrue(HomeContract.validateProfileSelfEdit("", "bad-email", "", "") is HrpProfileSelfEditValidation.Invalid)
        assertTrue(HomeContract.validateProfileSelfEdit("", "", "", "a".repeat(121)) is HrpProfileSelfEditValidation.Invalid)
        val valid = HomeContract.validateProfileSelfEdit(
            phoneInput = " 0912345678 ",
            contactEmailInput = " maynt@hrpartner.vn ",
            addressInput = " Bắc Giang ",
            jobTitleInput = " Trưởng nhóm Tuyển dụng "
        ) as HrpProfileSelfEditValidation.Valid

        val repo = createRepository()
        try {
            val detail = repo.homeAndProfileService.fetchMyHrpProfile()
            assertNotNull(detail)
            assertEquals(true, detail!!.canEditFields)
            assertEquals(4, detail.person?.version)

            val patched = repo.homeAndProfileService.patchMyHrpProfileFields(
                personId = personId,
                expectedVersion = detail.person!!.version,
                normalized = valid.normalized,
                idempotencyKey = "idem-self-edit-1"
            )
            assertEquals("PATCH", capturedMethod)
            assertEquals("/api/hrp-profiles/$personId", capturedPath)
            assertEquals("idem-self-edit-1", capturedIdemHeader)
            assertEquals(4, capturedBody?.getInt("expected_version"))
            assertEquals("0912345678", capturedBody?.getString("phone"))
            assertEquals("maynt@hrpartner.vn", capturedBody?.getString("contact_email"))
            assertEquals("Bắc Giang", capturedBody?.getString("address"))
            assertEquals("Trưởng nhóm Tuyển dụng", capturedBody?.getString("job_title"))
            assertEquals(HomeContract.DEFAULT_SELF_PROFILE_PATCH_REASON, capturedBody?.getString("reason"))
            assertEquals("idem-self-edit-1", capturedBody?.getString("idempotency_key"))
            assertEquals(5, patched.version)
            assertEquals("Trưởng nhóm Tuyển dụng", patched.jobTitle)
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `priorityOffboardingVendorPm formats active and expired badges and decodes CRM lead and Home operate JSON`() {
        val nowMs = HomeContract.parseIsoInstantMillisOrNull("2026-12-15T06:00:00Z")!!
        val dueActiveDaysHours = "2026-12-16T08:00:00Z" // +1d 2h
        val dueActiveHours = "2026-12-15T09:00:00Z"     // +3h
        val dueActiveMinutes = "2026-12-15T06:25:00Z"   // +25m
        val dueExpired = "2026-12-15T05:00:00Z"         // -1h
        val dueExactBoundary = "2026-12-15T06:00:00Z"   // 0ms -> expired

        // 1. PRIORITY_OFFBOARDING_VENDOR_PM active (còn hạn) and expired (quá hạn)
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · còn 1 ngày 2 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", dueActiveDaysHours, nowMs)
        )
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · còn 3 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", dueActiveHours, nowMs)
        )
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · còn 25 phút" to false,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", dueActiveMinutes, nowMs)
        )
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · Quá hạn ưu tiên" to true,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", dueExpired, nowMs)
        )
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · Quá hạn ưu tiên" to true,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", dueExactBoundary, nowMs)
        )
        assertNull(CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_VENDOR_PM", null, nowMs))

        // 2. Existing origins and fallback branch stay untouched
        assertEquals(
            "Bảo hộ NLĐ nghỉ · còn 3 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_OFFBOARDING_RECRUITER", dueActiveHours, nowMs)
        )
        assertEquals(
            "Bảo hộ đơn Web · còn 3 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi("PRIORITY_WEB_PROJECT_PM", dueActiveHours, nowMs)
        )
        assertEquals(
            "Ưu tiên xử lý · Quá hạn ưu tiên" to true,
            CrmContract.formatPriorityProtectionBadgeVi("UNKNOWN_ORIGIN", dueExpired, nowMs)
        )
        assertEquals(
            "Ưu tiên xử lý · còn 3 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi(null, dueActiveHours, nowMs)
        )

        // 3. Decoding CRM lead JSON with assignment_origin = PRIORITY_OFFBOARDING_VENDOR_PM
        val rawLeadsJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [{
                  "care_cycle_id": "cc-vendor-pm-1",
                  "contact_id": "ct-vendor-pm-1",
                  "full_name": "Trần Văn Vendor",
                  "primary_phone": "0912345678",
                  "phone_masked": false,
                  "queue_state": "ASSIGNED",
                  "stage": "NEW",
                  "assignment_origin": "PRIORITY_OFFBOARDING_VENDOR_PM",
                  "priority_reclaim_due_at": "$dueActiveDaysHours",
                  "version": 2
                }],
                "pagination": { "page": 1, "page_size": 20, "total_count": 1, "total_pages": 1 }
              }
            }
            """.trimIndent()
        )
        val parsedLeads = CrmContract.parseLeadsPage(rawLeadsJson, canManageCrm = false)
        assertEquals(1, parsedLeads.items.size)
        val lead = parsedLeads.items.single()
        assertEquals("PRIORITY_OFFBOARDING_VENDOR_PM", lead.assignmentOrigin)
        assertEquals(dueActiveDaysHours, lead.priorityReclaimDueAt)
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · còn 1 ngày 2 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi(lead.assignmentOrigin, lead.priorityReclaimDueAt, nowMs)
        )
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · Quá hạn ưu tiên" to true,
            CrmContract.formatPriorityProtectionBadgeVi(
                lead.assignmentOrigin,
                lead.priorityReclaimDueAt,
                HomeContract.parseIsoInstantMillisOrNull("2026-12-16T09:00:00Z")!!
            )
        )

        // 4. Decoding Home summary card_crm_operate items with assignment_origin = PRIORITY_OFFBOARDING_VENDOR_PM
        val rawHomeSummaryJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "generated_at": "2026-12-15T06:00:00.000Z",
                "today_vn": "2026-12-15",
                "actor": {
                  "app_user_id": "11111111-2222-4333-8444-555555555555",
                  "display_name": "QLDA Dự Án A",
                  "person_id": "22222222-2222-4333-8444-555555555555",
                  "recruiter_id": null,
                  "employee_code": "HRP099"
                },
                "capabilities": {
                  "can_operate_crm": true,
                  "is_project_manager": true
                },
                "cards_status": {
                  "card_crm_operate": "ok"
                },
                "card_crm_operate": {
                  "scope_mode": "MINE",
                  "overdue_count": 0,
                  "due_today_count": 2,
                  "today_appointments_count": 0,
                  "sla_breached_count": 0,
                  "total_active_count": 2,
                  "items": [
                    {
                      "care_cycle_id": "cc-home-vendor-pm-1",
                      "contact_id": "ct-home-vendor-pm-1",
                      "full_name": "Nguyễn Thị Vendor A",
                      "primary_phone": "0988111222",
                      "stage": "NEW",
                      "latest_source_channel": "OFFBOARDING",
                      "assignment_origin": "PRIORITY_OFFBOARDING_VENDOR_PM",
                      "protection_kind": "OFFBOARDING",
                      "protection_expires_at": "$dueActiveDaysHours",
                      "stop_care_proposed": false,
                      "has_new_inbound_touch": false,
                      "version": 1
                    },
                    {
                      "care_cycle_id": "cc-home-vendor-pm-2",
                      "contact_id": "ct-home-vendor-pm-2",
                      "full_name": "Lê Văn Vendor B",
                      "primary_phone": "0988333444",
                      "stage": "CONTACTING",
                      "latest_source_channel": "OFFBOARDING",
                      "assignment_origin": "PRIORITY_OFFBOARDING_VENDOR_PM",
                      "protection_kind": null,
                      "protection_expires_at": "$dueExpired",
                      "stop_care_proposed": false,
                      "has_new_inbound_touch": false,
                      "version": 3
                    }
                  ],
                  "inbox_items": [],
                  "managed_project_appointments": []
                }
              }
            }
            """.trimIndent()
        )
        val parsedHome = HomeContract.parseHomeSummaryOrNull(rawHomeSummaryJson)
        assertNotNull(parsedHome)
        val operateItems = parsedHome!!.cardCrmOperate!!.items
        assertEquals(2, operateItems.size)
        assertEquals("PRIORITY_OFFBOARDING_VENDOR_PM", operateItems[0].assignmentOrigin)
        assertEquals("OFFBOARDING", operateItems[0].protectionKind)
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · còn 1 ngày 2 giờ" to false,
            CrmContract.formatPriorityProtectionBadgeVi(
                operateItems[0].assignmentOrigin,
                operateItems[0].protectionExpiresAt,
                nowMs
            )
        )
        assertEquals("PRIORITY_OFFBOARDING_VENDOR_PM", operateItems[1].assignmentOrigin)
        assertNull(operateItems[1].protectionKind)
        assertEquals(
            "Bảo hộ QLDA (NLĐ Vendor nghỉ) · Quá hạn ưu tiên" to true,
            CrmContract.formatPriorityProtectionBadgeVi(
                operateItems[1].assignmentOrigin,
                operateItems[1].protectionExpiresAt,
                nowMs
            )
        )
    }
}
