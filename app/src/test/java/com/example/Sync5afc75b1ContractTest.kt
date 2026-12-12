package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CrmContract
import com.example.data.CrmConvertByCccdInput
import com.example.data.DirectEntryContract
import com.example.data.EncryptedDirectEntryDraftStore
import com.example.data.HomeContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.NewWorkerEntryDraft
import com.example.data.SavedLoginAccount
import com.example.data.WorkReportsContract
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLoanHomeCandidate
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerSourceMode
import kotlinx.coroutines.runBlocking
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
import org.robolectric.annotation.Config
import java.io.File
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Sync5afc75b1ContractTest {

    private lateinit var context: Context
    private lateinit var server: MockWebServer
    private lateinit var database: MiniBiDatabase
    private lateinit var cookieFile: File
    private lateinit var prefsFile: File
    private lateinit var savedCredentialsFile: File
    private lateinit var draftFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        server = MockWebServer()
        server.start()
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val suffix = System.nanoTime().toString()
        cookieFile = File(context.cacheDir, "sync5afc_cookie_$suffix.enc")
        prefsFile = File(context.cacheDir, "sync5afc_prefs_$suffix.preferences_pb")
        savedCredentialsFile = File(context.cacheDir, "sync5afc_saved_$suffix.enc")
        draftFile = File(context.cacheDir, "sync5afc_draft_$suffix.enc")
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
        runCatching { database.close() }
        listOf(cookieFile, prefsFile, savedCredentialsFile, draftFile).forEach { runCatching { it.delete() } }
    }

    private fun createRepository(): MiniBiRepository = MiniBiRepository(
        context = context,
        database = database,
        defaultServerUrl = server.url("/").toString().trimEnd('/'),
        allowDebugUrlOverride = true,
        cookieStorageFile = cookieFile,
        preferencesStorageFile = prefsFile,
        cookieCipher = JvmAes256GcmCookieCipher(),
        savedCredentialsStorageFile = savedCredentialsFile,
        directEntryDraftsStorageFile = draftFile
    )

    // =========================================================================
    // T1.1 — Auth Partner Closure Hardening (PR #99 BREAKING #1)
    // =========================================================================

    @Test
    fun `T1_1 login defaults login_mode to hrp and fails closed on partner actor across login and session`() = runBlocking {
        val recordedRequests = Collections.synchronizedList(mutableListOf<Pair<String, String>>())
        val mode = java.util.concurrent.atomic.AtomicReference("HRP_OK")

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val rawBody = request.body.readUtf8()
                recordedRequests.add("${request.method} $path" to rawBody)
                return when {
                    path == "/api/auth/logout" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                    path == "/api/auth/login" && request.method == "POST" -> {
                        if (mode.get() == "HRP_OK") {
                            MockResponse()
                                .setResponseCode(200)
                                .addHeader("Set-Cookie", "mini_bi_sid=hrp_sid_1; Path=/; HttpOnly")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "actor": {
                                        "app_user_id": "11111111-2222-4333-8444-555555555501",
                                        "display_name": "NV Nội Bộ",
                                        "capabilities": ["CAN_DIRECT_ENTRY"],
                                        "scopes": []
                                      }
                                    }
                                    """.trimIndent()
                                )
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .addHeader("Set-Cookie", "mini_bi_sid=partner_sid_1; Path=/; HttpOnly")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "actor": {
                                        "app_user_id": "99999999-2222-4333-8444-555555555599",
                                        "display_name": "Vendor X",
                                        "capabilities": [],
                                        "scopes": [],
                                        "partner_account": {
                                          "partner_kind": "VENDOR",
                                          "partner_code": "VND_X",
                                          "account_state": "ACTIVE",
                                          "must_change_password": false
                                        }
                                      }
                                    }
                                    """.trimIndent()
                                )
                        }
                    }
                    path.startsWith("/api/auth/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "99999999-2222-4333-8444-555555555588",
                                "display_name": "CTV Y",
                                "capabilities": [],
                                "scopes": [],
                                "partner_account": {
                                  "partner_kind": "COLLABORATOR",
                                  "partner_code": "CTV_Y",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        try {
            // 1. Default loginMode=null sends login_mode="hrp"
            val hrpRes = repo.login("hrp@hrpartner.vn", "Secret#123", rememberAccount = true, loginMode = null)
            assertTrue(hrpRes.isSuccess)
            val hrpLoginBody = JSONObject(recordedRequests.first { it.first == "POST /api/auth/login" }.second)
            assertEquals("hrp", hrpLoginBody.getString("login_mode"))

            // 2. Partner actor returned from /api/auth/login fails closed, calls /api/auth/logout, never saves ACCOUNT_TYPE_PARTNER
            recordedRequests.clear()
            mode.set("PARTNER_ACTOR")
            val partnerRes = repo.login("vnd@partner.vn", "Secret#123", rememberAccount = true, loginMode = "hrp")
            assertTrue(partnerRes.isFailure)
            val err = partnerRes.exceptionOrNull() as BackendApiException
            assertEquals(403, err.statusCode)
            assertEquals("AUTH_LOGIN_MODE_MISMATCH", err.backendCode)
            assertTrue(recordedRequests.any { it.first == "POST /api/auth/logout" })
            assertTrue(repo.savedAccountsFlow.value.none { it.accountType == SavedLoginAccount.ACCOUNT_TYPE_PARTNER })

            // 3. Partner actor returned from /api/auth/session fails closed + purges session
            recordedRequests.clear()
            mode.set("HRP_OK")
            assertTrue(repo.login("hrp@hrpartner.vn", "Secret#123", rememberAccount = false).isSuccess)
            recordedRequests.clear()
            val bootstrapRes = repo.bootstrapSession()
            assertTrue("Bootstrap returning partner actor MUST fail closed", bootstrapRes.isFailure)
            val bootErr = bootstrapRes.exceptionOrNull() as BackendApiException
            assertEquals("AUTH_LOGIN_MODE_MISMATCH", bootErr.backendCode)
            assertTrue(recordedRequests.any { it.first == "POST /api/auth/logout" })
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `T1_1 BackendHttpClient 403 AUTH_LOGIN_MODE_MISMATCH and ACCOUNT_NOT_AVAILABLE trigger auto-signout only when clearSessionOn401 is true`() = runBlocking {
        val unauthorizedTriggers = AtomicInteger(0)
        val client = BackendHttpClient(
            cookieJar = okhttp3.CookieJar.NO_COOKIES,
            baseUrlProvider = { server.url("/").toString().trimEnd('/') },
            allowCleartextHttp = true,
            onUnauthorizedResponse = { unauthorizedTriggers.incrementAndGet() }
        )

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"ok":false,"code":"AUTH_LOGIN_MODE_MISMATCH"}"""))
        val ex1 = runCatching { client.getJson("/api/home/summary", clearSessionOn401 = true) }.exceptionOrNull() as BackendApiException
        assertEquals("AUTH_LOGIN_MODE_MISMATCH", ex1.backendCode)
        assertEquals(1, unauthorizedTriggers.get())

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"ok":false,"code":"ACCOUNT_NOT_AVAILABLE"}"""))
        val ex2 = runCatching { client.getJson("/api/home/summary", clearSessionOn401 = true) }.exceptionOrNull() as BackendApiException
        assertEquals("ACCOUNT_NOT_AVAILABLE", ex2.backendCode)
        assertEquals(2, unauthorizedTriggers.get())

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"ok":false,"code":"AUTH_LOGIN_MODE_MISMATCH"}"""))
        runCatching { client.postJson("/api/auth/login", JSONObject(), clearSessionOn401 = false) }
        assertEquals(2, unauthorizedTriggers.get())

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"ok":false,"code":"FORBIDDEN"}"""))
        runCatching { client.getJson("/api/home/summary", clearSessionOn401 = true) }
        assertEquals(2, unauthorizedTriggers.get())
    }

    // =========================================================================
    // T1.2 — Masked Phone PII Data-Corruption Fix (ALL 4 Builders + Draft Store)
    // =========================================================================

    @Test
    fun `T1_2 masked phone helper and ALL 4 write builders omit unchanged masked phone and never clear DB phone`() {
        assertTrue(DirectEntryContract.isMaskedPhone("09****4567", false))
        assertTrue(DirectEntryContract.isMaskedPhone("0901234567", true))
        assertFalse(DirectEntryContract.isMaskedPhone("0901234567", false))
        assertFalse(DirectEntryContract.isMaskedPhone("", false))

        // Builder 1: buildIntakePatchWorkerProfilePayload (PATCH /worker-profiles/{workerId})
        val maskedDraftUnchanged = NewWorkerEntryDraft(
            localId = "draft-1",
            fullName = "Nguyễn Văn A Mới",
            phone = "",
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            lookupBaselineFullName = "Nguyễn Văn A",
            lookupBaselinePhone = "09****4567",
            lookupPhoneMasked = true,
            lookupMaskedPhoneDisplay = "09****4567"
        )
        val intakePatch1 = DirectEntryContract.buildIntakePatchWorkerProfilePayload(1, maskedDraftUnchanged)
        assertNotNull(intakePatch1)
        val innerPatch1 = intakePatch1!!.getJSONObject("patch")
        assertEquals("Nguyễn Văn A Mới", innerPatch1.getString("display_name"))
        assertFalse("Masked baseline + blank input MUST omit phone key", innerPatch1.has("phone"))

        val intakePatch2 = DirectEntryContract.buildIntakePatchWorkerProfilePayload(
            1,
            maskedDraftUnchanged.copy(phone = "0912345678")
        )
        assertEquals("0912345678", intakePatch2!!.getJSONObject("patch").getString("phone"))

        val starErr = runCatching {
            DirectEntryContract.buildIntakePatchWorkerProfilePayload(
                1,
                NewWorkerEntryDraft(
                    localId = "draft-2",
                    fullName = "Nguyễn Văn A",
                    phone = "09****4567",
                    lookupBaselineFullName = "Nguyễn Văn A",
                    lookupBaselinePhone = "0901234567",
                    lookupPhoneMasked = false
                )
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("WORKER_PHONE_INVALID", starErr.backendCode)

        val maskedDetail = sampleMaskedWorkerDetail()
        val maskedEntity = sampleWorkerEntity(entryId = maskedDetail.entryId)

        // Builder 4a: createInitialDirectEditFormInput MUST initialize phone="" when masked
        val initialForm = DirectEntryContract.createInitialDirectEditFormInput(maskedDetail)
        assertEquals("", initialForm.phone)
        assertTrue(initialForm.phoneMasked)
        assertEquals("09****4567", initialForm.maskedPhoneDisplay)

        // Builder 2: buildPrivilegedWorkerProfilePatch (POST /worker-profiles/{workerId}/privileged-edit)
        val privProfilePatch = DirectEntryContract.buildPrivilegedWorkerProfilePatch(
            baseline = maskedDetail,
            form = initialForm.copy(displayName = "Trần Thị B Mới", phone = "")
        )
        assertNotNull(privProfilePatch)
        assertEquals("Trần Thị B Mới", privProfilePatch!!.getString("display_name"))
        assertFalse("Privileged root profile patch MUST omit phone when baseline masked & input blank", privProfilePatch.has("phone"))

        val privProfilePatchNewPhone = DirectEntryContract.buildPrivilegedWorkerProfilePatch(
            baseline = maskedDetail,
            form = initialForm.copy(phone = "0988777666")
        )
        assertEquals("0988777666", privProfilePatchNewPhone!!.getString("phone"))

        // Builder 3: buildEntryFieldChangeProposal (POST /api/direct-entry/change-requests)
        val proposeUnchanged = DirectEntryContract.buildEntryFieldChangeProposal(
            baselineWorker = maskedEntity,
            baselineDetail = maskedDetail,
            projectId = maskedDetail.projectId,
            firstWorkDateUi = "01/12/2026",
            laborTypeKey = maskedDetail.laborType,
            displayName = "Trần Thị B Đổi Tên",
            phone = ""
        )
        val wdPropose = proposeUnchanged.getJSONObject("worker_details")
        assertEquals("omitted", wdPropose.getJSONObject("phone").getString("state"))

        val proposeNewPhone = DirectEntryContract.buildEntryFieldChangeProposal(
            baselineWorker = maskedEntity,
            baselineDetail = maskedDetail,
            projectId = maskedDetail.projectId,
            firstWorkDateUi = "01/12/2026",
            laborTypeKey = maskedDetail.laborType,
            displayName = maskedDetail.displayName,
            phone = "0977666555"
        )
        val wdProposeNew = proposeNewPhone.getJSONObject("worker_details")
        assertEquals("provided", wdProposeNew.getJSONObject("phone").getString("state"))
        assertEquals("0977666555", wdProposeNew.getJSONObject("phone").getString("value"))

        val proposeStarErr = runCatching {
            DirectEntryContract.buildEntryFieldChangeProposal(
                baselineWorker = maskedEntity,
                baselineDetail = maskedDetail,
                projectId = maskedDetail.projectId,
                firstWorkDateUi = "01/12/2026",
                laborTypeKey = maskedDetail.laborType,
                displayName = maskedDetail.displayName,
                phone = "09****4567"
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("WORKER_PHONE_INVALID", proposeStarErr.backendCode)

        // Builder 4b: buildDirectEditWorkerDetailsProposal (POST /api/direct-entry/entries/{id}/privileged-edit)
        val directEditNoChanges = DirectEntryContract.buildDirectEditWorkerDetailsProposal(
            baseline = maskedDetail,
            form = initialForm
        )
        assertNull("Unchanged form with masked phone blank MUST return null worker_details", directEditNoChanges)

        val directEditNameOnly = DirectEntryContract.buildDirectEditWorkerDetailsProposal(
            baseline = maskedDetail,
            form = initialForm.copy(displayName = "Trần Thị B Sửa Tên", phone = "")
        )
        assertNotNull(directEditNameOnly)
        assertEquals("omitted", directEditNameOnly!!.getJSONObject("phone").getString("state"))

        val directEditNewPhone = DirectEntryContract.buildDirectEditWorkerDetailsProposal(
            baseline = maskedDetail,
            form = initialForm.copy(phone = "0966555444")
        )
        assertEquals("provided", directEditNewPhone!!.getJSONObject("phone").getString("state"))
        assertEquals("0966555444", directEditNewPhone.getJSONObject("phone").getString("value"))

        // Draft persistence round-trip for masked phone + temporary loan fields
        val store = EncryptedDirectEntryDraftStore(draftFile, JvmAes256GcmCookieCipher())
        val savedDraft = NewWorkerEntryDraft(
            localId = "draft-save-1",
            fullName = "Trần Thị B",
            phone = "",
            lookupPhoneMasked = true,
            lookupMaskedPhoneDisplay = "09****4567",
            assignmentKind = "TEMPORARY_LOAN",
            loanHomeEntryId = "11111111-1111-4111-8111-111111111111"
        )
        store.saveDrafts("user-1", "https://bi.hrpartner.vn", listOf(savedDraft))
        val reloaded = store.loadDrafts("user-1", "https://bi.hrpartner.vn").single()
        assertTrue(reloaded.lookupPhoneMasked)
        assertEquals("09****4567", reloaded.lookupMaskedPhoneDisplay)
        assertEquals("TEMPORARY_LOAN", reloaded.assignmentKind)
        assertEquals("11111111-1111-4111-8111-111111111111", reloaded.loanHomeEntryId)
    }

    // =========================================================================
    // T1.3 & T2.1 — CRM PR #99 Contract, Handoffs, Disputes, Resolver & Labels
    // =========================================================================

    @Test
    fun `T1_3 and T2_1 CRM PR 99 routes query allowlist header-only idempotency PENDING_INTAKE and zero raw enums`() = runBlocking {
        val cycleId = "11111111-2222-4333-8444-555555555511"
        val conversionId = "22222222-2222-4333-8444-555555555522"
        val disputeId = "33333333-2222-4333-8444-555555555533"
        val recorded = Collections.synchronizedList(mutableListOf<Triple<String, String?, String>>())

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val body = request.body.readUtf8()
                recorded.add(Triple("${request.method} $path", request.getHeader("Idempotency-Key"), body))
                return when {
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "can_access": true,
                                "can_operate_leads": false,
                                "can_manage_crm": false,
                                "can_admin_crm": false,
                                "can_view_bod_analytics": false,
                                "can_resolve_disputes": true,
                                "roles": ["CRM_DISPUTE_RESOLVER"]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/leads/$cycleId" && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "cycle": {
                                  "care_cycle_id": "$cycleId",
                                  "contact_id": "ct_1",
                                  "queue_state": "ASSIGNED",
                                  "stage": "PENDING_INTAKE",
                                  "target_project_id": "PRJ_01",
                                  "target_project_name": "Samsung BN",
                                  "worker_code": "NLD-000123",
                                  "is_ads_lead": true,
                                  "ads_source_channel": "FACEBOOK",
                                  "phone_masked": false,
                                  "tags": [],
                                  "version": 4
                                },
                                "contact": { "contact_id": "ct_1", "full_name": "Nguyễn Văn C", "version": 1 },
                                "linked_worker_profile": {
                                  "worker_id": "44444444-2222-4333-8444-555555555544",
                                  "worker_code": "NLD-000123",
                                  "has_cccd_12": true,
                                  "national_id_12": "001099012345",
                                  "display_name": "Nguyễn Văn C",
                                  "date_of_birth": "1999-05-01",
                                  "gender": "MALE",
                                  "address": "Bắc Ninh"
                                },
                                "intake_status": {
                                  "conversion_id": "$conversionId",
                                  "conversion_status": "WAITING_ENTRY",
                                  "match_tier": "TIER1_WORKER_ID",
                                  "target_project_id": "PRJ_01",
                                  "target_project_name": "Samsung BN",
                                  "candidate_entry_id": "55555555-2222-4333-8444-555555555555",
                                  "actual_project_id": "PRJ_02",
                                  "actual_project_name": "Foxconn BG",
                                  "actual_recruiter_name": "NV Khác",
                                  "has_mismatch": true,
                                  "project_mismatch": true,
                                  "source_mismatch": true,
                                  "open_dispute_id": null,
                                  "open_dispute_qlda_status": "PENDING",
                                  "open_dispute_qlda_note": "Đang kiểm tra lại",
                                  "can_acknowledge_or_dispute": true
                                },
                                "phones": [],
                                "lead_sources": [],
                                "attempts": [],
                                "appointments": [],
                                "conversions": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/leads/$cycleId/convert-tier1" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversion":{"conversion_id":"$conversionId","status":"WAITING_ENTRY"},"worker_id":"44444444-2222-4333-8444-555555555544","worker_code":"NLD-000123","created_new_worker":false}}"""
                        )
                    path == "/api/crm/leads/$cycleId/acknowledge-mismatch" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversion_id":"$conversionId","care_cycle_id":"$cycleId","conversion_status":"REJECTED","cycle_queue_state":"CLOSED","cycle_stage":"CLOSED_NO_CONVERT","replayed":false}}"""
                        )
                    path == "/api/crm/leads/$cycleId/recheck-dispute" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"settled":true,"outcome":"CONFIRMED_FOR_ADVISOR","auto_fixed":true,"care_cycle_id":"$cycleId","queue_state":"CLOSED","stage":"CONVERTED","replayed":false}}"""
                        )
                    path.startsWith("/api/crm/handoffs") && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [
                                  {
                                    "conversion_id": "$conversionId",
                                    "care_cycle_id": "$cycleId",
                                    "worker_id": "44444444-2222-4333-8444-555555555544",
                                    "worker_code": "NLD-000123",
                                    "national_id": "001099012345",
                                    "full_name": "Nguyễn Văn C",
                                    "phone": "0912345678",
                                    "target_project_id": "PRJ_01",
                                    "target_project_name": "Samsung BN",
                                    "advisor_app_user_id": "66666666-2222-4333-8444-555555555566",
                                    "advisor_recruiter_id": "66666666-2222-4333-8444-555555555566",
                                    "advisor_display_name": "TVV Hoa",
                                    "handoff_note": "Đi làm sáng mai",
                                    "created_at": "2026-12-12T08:00:00Z",
                                    "is_ads_lead": true,
                                    "ads_source_channel": "ZALO_OA"
                                  }
                                ],
                                "total_count": 1,
                                "qlda_disputes": [
                                  {
                                    "dispute_id": "$disputeId",
                                    "entry_id": "55555555-2222-4333-8444-555555555555",
                                    "employee_code": "CN001",
                                    "worker_name": "Nguyễn Văn C",
                                    "full_name": "Nguyễn Văn C",
                                    "worker_code": "NLD-000123",
                                    "project_id": "PRJ_01",
                                    "project_name": "Samsung BN",
                                    "first_work_date": "2026-12-10",
                                    "claimant_app_user_id": "66666666-2222-4333-8444-555555555566",
                                    "claimant_display_name": "TVV Hoa",
                                    "reason": "Ứng viên do tôi giới thiệu",
                                    "qlda_response_status": "PENDING",
                                    "created_at": "2026-12-12T09:00:00Z",
                                    "version": 1
                                  }
                                ],
                                "qlda_disputes_count": 1
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/handoffs/$conversionId/reject" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversion_id":"$conversionId","care_cycle_id":"$cycleId","status":"REJECTED","reason":"Ứng viên không tới","cycle_stage":"CONTACTING","replayed":false}}"""
                        )
                    path == "/api/crm/disputes/$disputeId/qlda-respond" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"dispute_id":"$disputeId","entry_id":"55555555-2222-4333-8444-555555555555","status":"OPEN","qlda_response_status":"DECLINED","qlda_response_note":"Không có lịch sử nhận việc","replayed":false}}"""
                        )
                    path == "/api/crm/disputes/$disputeId/resolve" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"dispute_id":"$disputeId","status":"APPROVED_FOR_CLAIMANT"}}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        // 1. Stage labels, Kanban order & non-mutable guard
        assertEquals("Chờ dự án tiếp nhận", CrmContract.STAGE_LABELS["PENDING_INTAKE"])
        assertEquals("Chờ dự án tiếp nhận", HomeContract.CRM_HOME_STAGE_LABELS["PENDING_INTAKE"])
        assertEquals("Đề nghị tăng cường tạm thời", HomeContract.RECRUIT_ISSUE_LABELS["TEMPORARY_LOAN_NOTIFICATION"])
        assertEquals(
            listOf("NEW", "CONTACTING", "INTERVIEW_SCHEDULED", "PENDING_INTAKE"),
            CrmContract.ACTIVE_FOUR_STAGES
        )
        assertFalse(CrmContract.canQuickMoveStage("PENDING_INTAKE"))
        assertFalse(CrmContract.canQuickMoveStage("CONVERTED"))
        assertFalse(CrmContract.canQuickMoveStage("CLOSED_NO_CONVERT"))
        assertTrue(CrmContract.canQuickMoveStage("CONTACTING"))

        // 2. Zero raw UPPER_SNAKE_CASE English tokens across all Vietnamese label helpers
        val rawTokenRegex = Regex("^[A-Z0-9]+_[A-Z0-9_]+$")
        listOf(
            CrmContract.stageLabelVi("PENDING_INTAKE"),
            CrmContract.stageLabelVi("UNKNOWN_STAGE_TOKEN"),
            CrmContract.notificationKindLabelVi("PROJECT_HANDOFF"),
            CrmContract.notificationKindLabelVi("PROJECT_HANDOFF_REJECTED"),
            CrmContract.notificationKindLabelVi("INTAKE_MISMATCH_ALERT"),
            CrmContract.notificationKindLabelVi("UNKNOWN_KIND_TOKEN"),
            CrmContract.matchTierLabelVi("TIER1_WORKER_ID"),
            CrmContract.matchTierLabelVi("TIER2_HANDOFF_PHONE"),
            CrmContract.matchTierLabelVi("TIER3_MANAGER_RECONCILED"),
            CrmContract.matchTierLabelVi("UNKNOWN_TIER_TOKEN"),
            CrmContract.conversionStatusLabelVi("WAITING_ENTRY"),
            CrmContract.conversionStatusLabelVi("UNKNOWN_CONV_TOKEN"),
            CrmContract.intakeConfirmationLabelVi("PENDING"),
            CrmContract.intakeConfirmationLabelVi("UNKNOWN_CONFIRM_TOKEN"),
            CrmContract.qldaDisputeStatusLabelVi("PENDING"),
            CrmContract.qldaDisputeStatusLabelVi("HANDLED"),
            CrmContract.qldaDisputeStatusLabelVi("DECLINED"),
            CrmContract.qldaDisputeStatusLabelVi("UNKNOWN_QLDA_TOKEN")
        ).forEach { label ->
            assertFalse("Label must NEVER leak raw English enum token: '$label'", rawTokenRegex.matches(label))
            assertTrue("Label must be non-blank", label.isNotBlank())
        }

        val repo = createRepository()
        try {
            // 3. Resolver-only access parsing
            val access = repo.crmService.fetchAccess()
            assertTrue(access.canResolveDisputes)
            assertTrue(access.isResolverOnly)
            assertTrue(access.canAccess)
            assertFalse(access.isPureBodViewer)

            // 4. Detail parsing: linked_worker_profile + intake_status + PR #104 extra Ads fields ignored cleanly
            val detail = repo.crmService.fetchLeadDetail(cycleId, canManageCrm = false)
            assertEquals("NLD-000123", detail.linkedWorkerProfile?.workerCode)
            assertTrue(detail.linkedWorkerProfile?.hasCccd12 == true)
            assertEquals("001099012345", detail.linkedWorkerProfile?.nationalId12)
            assertTrue(detail.intakeStatus?.hasMismatch == true)
            assertEquals("PENDING", detail.intakeStatus?.openDisputeQldaStatus)

            // 5. convert-tier1: blank target_project_id throws TARGET_PROJECT_REQUIRED
            val missingProjErr = runCatching {
                repo.crmService.convertByCccd(
                    careCycleId = cycleId,
                    input = CrmConvertByCccdInput(cccd = "001099012345", displayName = "Nguyễn Văn C", targetProjectId = ""),
                    idempotencyKey = "idem_bad"
                )
            }.exceptionOrNull() as BackendApiException
            assertEquals("TARGET_PROJECT_REQUIRED", missingProjErr.backendCode)

            // convert-tier1 with use_linked_worker_cccd=true omits cccd, sends target_project_id, header-only Idempotency-Key
            val convRes = repo.crmService.convertByCccd(
                careCycleId = cycleId,
                input = CrmConvertByCccdInput(
                    cccd = null,
                    displayName = null,
                    targetProjectId = "PRJ_01",
                    useLinkedWorkerCccd = true
                ),
                idempotencyKey = "idem_linked_1"
            )
            assertEquals(conversionId, convRes.conversionId)
            val convReq = recorded.last { it.first.contains("/convert-tier1") }
            assertEquals("idem_linked_1", convReq.second)
            val convBody = JSONObject(convReq.third)
            assertEquals("PRJ_01", convBody.getString("target_project_id"))
            assertTrue(convBody.getBoolean("use_linked_worker_cccd"))
            assertFalse("use_linked_worker_cccd=true must omit cccd", convBody.has("cccd"))
            assertFalse("Idempotency-Key must NEVER appear in JSON body", convBody.has("idempotency_key"))
            assertFalse("NO /convert-cccd route exists", recorded.any { it.first.contains("/convert-cccd") })

            // 6. acknowledge-mismatch & recheck-dispute
            val ack = repo.crmService.acknowledgeMismatch(cycleId, "Đồng ý", "idem_ack_1")
            assertEquals("REJECTED", ack.conversionStatus)
            val recheck = repo.crmService.recheckCycleDispute(cycleId, "idem_recheck_1")
            assertTrue(recheck.settled)
            assertEquals("CONFIRMED_FOR_ADVISOR", recheck.outcome)

            // 7. GET /api/crm/handoffs strict query allowlist: ONLY optional project_id!
            val handoffs = repo.crmService.fetchPendingHandoffs(projectId = "PRJ_01")
            assertEquals(1, handoffs.items.size)
            assertEquals(1, handoffs.qldaDisputes.size)
            val handoffsReqPath = recorded.last { it.first.startsWith("GET /api/crm/handoffs") }.first
            assertEquals("GET /api/crm/handoffs?project_id=PRJ_01", handoffsReqPath)
            assertFalse(handoffsReqPath.contains("status="))
            assertFalse(handoffsReqPath.contains("page="))

            // 8. Reject handoff + QLDA dispute respond (DECLINED requires note 3..1000) + Resolver resolve
            val shortRejectErr = runCatching {
                repo.crmService.rejectPendingHandoff(conversionId, "ab", "idem_rej_bad")
            }.exceptionOrNull() as BackendApiException
            assertEquals("CRM_VALIDATION_ERROR", shortRejectErr.backendCode)

            val rejRes = repo.crmService.rejectPendingHandoff(conversionId, "Ứng viên không tới", "idem_rej_1")
            assertEquals("REJECTED", rejRes.status)

            val missingDeclineNote = runCatching {
                repo.crmService.respondQldaDispute(disputeId, "DECLINED", "ok", "idem_qlda_bad")
            }.exceptionOrNull() as BackendApiException
            assertEquals("CRM_VALIDATION_ERROR", missingDeclineNote.backendCode)

            val qldaRes = repo.crmService.respondQldaDispute(disputeId, "DECLINED", "Không có lịch sử nhận việc", "idem_qlda_1")
            assertEquals("DECLINED", qldaRes.qldaResponseStatus)

            val badResolveDecision = runCatching {
                repo.crmService.resolveDispute(disputeId, "APPROVED_FOR_CLAIMANT", "Sai enum status", 1, "idem_res_bad_1")
            }.exceptionOrNull() as BackendApiException
            assertEquals("CRM_VALIDATION_ERROR", badResolveDecision.backendCode)

            val badResolveDecision2 = runCatching {
                repo.crmService.resolveDispute(disputeId, "REJECTED", "Sai enum status", 1, "idem_res_bad_2")
            }.exceptionOrNull() as BackendApiException
            assertEquals("CRM_VALIDATION_ERROR", badResolveDecision2.backendCode)

            repo.crmService.resolveDispute(disputeId, "APPROVE_CLAIMANT", "Đã xác minh đầy đủ", 1, "idem_res_1")
            val resolveApproveBody = JSONObject(recorded.last { it.first == "POST /api/crm/disputes/$disputeId/resolve" }.third)
            assertEquals("APPROVE_CLAIMANT", resolveApproveBody.getString("decision"))

            repo.crmService.resolveDispute(disputeId, "REJECT", "Không đủ bằng chứng tư vấn", 2, "idem_res_2")
            val resolveRejectBody = JSONObject(recorded.last { it.first == "POST /api/crm/disputes/$disputeId/resolve" }.third)
            assertEquals("REJECT", resolveRejectBody.getString("decision"))

            // P2 analytics funnel contacting_count + pending_intake_count parsing
            val analytics = CrmContract.parseAnalyticsSummary(
                JSONObject("""{"ok":true,"data":{"funnel":{"total_cycles":40,"contacting_count":15,"interview_scheduled_count":8,"pending_intake_count":5,"converted_count":10,"closed_no_convert_count":2}}}""")
            )
            assertEquals(15, analytics.funnel.contactedCount)
            assertEquals(5, analytics.funnel.pendingIntakeCount)

            recorded.filter { it.first.startsWith("POST ") }.forEach { (methodPath, idemHeader, bodyStr) ->
                assertFalse("POST $methodPath must send Idempotency-Key header", idemHeader.isNullOrBlank())
                val parsed = JSONObject(bodyStr)
                assertFalse("POST $methodPath must NEVER include idempotency_key in body", parsed.has("idempotency_key"))
            }
        } finally {
            repo.closeForTest()
        }
    }

    @Test
    fun `T2_1 and T1_4 HomeSummary parses resolver_only_mode dispute_attention_items crm_pending_handoffs TEMPORARY_LOAN_NOTIFICATION and PR 104 Ads fields`() {
        val homeJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "generated_at": "2026-12-12T09:00:00Z",
                "today_vn": "2026-12-12",
                "actor": { "app_user_id": "u1", "display_name": "QLDA A" },
                "capabilities": {
                  "has_recruitment_reporting_scope": true,
                  "can_operate_crm": true,
                  "can_manage_crm": false,
                  "can_resolve_crm_disputes": true,
                  "can_direct_entry": true,
                  "is_project_manager": true
                },
                "cards_status": {
                  "card_crm_operate": "ok",
                  "card_crm_manage": "ok",
                  "card_recruit_ops": "ok"
                },
                "card_crm_operate": {
                  "overdue_count": 1,
                  "due_today_count": 2,
                  "active_mine_count": 5,
                  "mismatch_or_dispute_count": 1,
                  "hrp_direct_self_30d": 12,
                  "hrp_direct_ads_30d": 4,
                  "stage_breakdown": [
                    { "stage": "PENDING_INTAKE", "count": 2 }
                  ],
                  "dispute_attention_items": [
                    {
                      "item_kind": "INTAKE_MISMATCH",
                      "care_cycle_id": "cyc-1",
                      "full_name": "Lê Văn D",
                      "worker_code": "NLD-000888",
                      "target_project_name": "Samsung BN",
                      "project_name": "Foxconn BG",
                      "qlda_response_status": "PENDING",
                      "created_at": "2026-12-12T08:00:00Z"
                    }
                  ],
                  "priority_leads": []
                },
                "card_crm_manage": {
                  "resolver_only_mode": true,
                  "open_disputes_count": 1,
                  "open_dispute_items": [
                    {
                      "dispute_id": "disp-1",
                      "entry_id": "ent-1",
                      "employee_code": "CN002",
                      "full_name": "Lê Văn D",
                      "worker_code": "NLD-000888",
                      "project_name": "Samsung BN",
                      "claimant_display_name": "TVV Hoa",
                      "qlda_response_status": "HANDLED",
                      "reason": "Ứng viên của tôi",
                      "version": 1,
                      "created_at": "2026-12-12T08:00:00Z"
                    }
                  ]
                },
                "card_recruit_ops": {
                  "is_project_manager": true,
                  "pending_items": [
                    {
                      "issue_kind": "TEMPORARY_LOAN_NOTIFICATION",
                      "entry_id": "home-entry-uuid-1111",
                      "target_entry_id": "loan-target-uuid-2222",
                      "notification_id": "notif-loan-1",
                      "notification_kind": "TEMPORARY_LOAN",
                      "worker_name": "Phạm Văn E",
                      "source_project_name": "Dự án Chính A",
                      "target_project_id": "PRJ_B",
                      "target_project_name": "Dự án Tăng Cường B",
                      "project_id": "PRJ_A",
                      "project_name": "Dự án Chính A",
                      "deep_link_path": "/workforce/workers?tab=crm-handoff"
                    }
                  ],
                  "crm_pending_handoffs": {
                    "items": [
                      {
                        "conversion_id": "conv-1",
                        "care_cycle_id": "cyc-2",
                        "worker_id": "w-2",
                        "full_name": "Nguyễn Thị F",
                        "target_project_id": "PRJ_A",
                        "target_project_name": "Dự án Chính A",
                        "advisor_app_user_id": "u-adv",
                        "advisor_display_name": "TVV Minh",
                        "created_at": "2026-12-12T08:00:00Z"
                      }
                    ],
                    "total_count": 1,
                    "qlda_disputes": [],
                    "qlda_disputes_count": 0
                  }
                }
              }
            }
            """.trimIndent()
        )
        val parsed = HomeContract.parseHomeSummaryOrNull(homeJson)
        assertNotNull(parsed)
        assertTrue(parsed!!.capabilities.canResolveCrmDisputes)
        assertEquals(1, parsed.cardCrmOperate!!.mismatchOrDisputeCount)
        assertEquals(1, parsed.cardCrmOperate!!.disputeAttentionItems.size)
        assertEquals("NLD-000888", parsed.cardCrmOperate!!.disputeAttentionItems.first().workerCode)
        assertTrue(parsed.cardCrmManage!!.resolverOnlyMode)
        assertEquals(1, parsed.cardCrmManage!!.openDisputeItems.size)

        val loanItem = parsed.cardRecruitOps!!.pendingItems.single()
        assertTrue(loanItem.isTemporaryLoan)
        assertEquals("home-entry-uuid-1111", loanItem.entryId)
        assertEquals("loan-target-uuid-2222", loanItem.targetEntryId)
        assertEquals("Dự án Chính A", loanItem.sourceProjectName)
        assertEquals("Dự án Tăng Cường B", loanItem.targetProjectName)
        assertEquals(1, parsed.cardRecruitOps!!.crmPendingHandoffs!!.totalCount)
    }

    // =========================================================================
    // T2.2 — Temporary Loan Attach, Strict Decision, Room MIGRATION_8_9 & Overview
    // =========================================================================

    @Test
    fun `T2_2 temporary loan attach guards strict decision payload target_entry_id and Room MIGRATION_8_9`() = runBlocking {
        val homeEntryId = "11111111-1111-4111-8111-111111111111"
        val targetEntryId = "22222222-2222-4222-8222-222222222222"
        val recruiterId = "33333333-3333-4333-8333-333333333333"

        val baseLoanDraft = NewWorkerEntryDraft(
            localId = "loan-draft-1",
            projectId = "PRJ_TARGET",
            firstWorkDateUi = "12/12/2026",
            laborTypeKey = "OFFICIAL",
            sourceMode = WorkerSourceMode.HRP_DIRECT,
            providerType = "hrp",
            recruiterId = recruiterId,
            employmentStatusUi = "Đang làm",
            assignmentKind = "TEMPORARY_LOAN",
            loanHomeEntryId = homeEntryId,
            lookupLoanHomeCandidates = listOf(WorkerLoanHomeCandidate(homeEntryId, "PRJ_HOME", "Dự án Chính", "2026-10-01"))
        )
        val loanPayload = DirectEntryContract.buildAttachProjectPayload(baseLoanDraft)
        assertEquals("TEMPORARY_LOAN", loanPayload.getString("assignment_kind"))
        assertEquals(homeEntryId, loanPayload.getString("loan_home_entry_id"))

        val standardPayload = DirectEntryContract.buildAttachProjectPayload(baseLoanDraft.copy(assignmentKind = "STANDARD", loanHomeEntryId = null))
        assertFalse("STANDARD attach omits assignment_kind default", standardPayload.has("assignment_kind"))
        assertFalse("STANDARD attach omits loan_home_entry_id", standardPayload.has("loan_home_entry_id"))

        val vendorErr = runCatching {
            DirectEntryContract.buildAttachProjectPayload(baseLoanDraft.copy(sourceMode = WorkerSourceMode.VENDOR, providerType = "vendor"))
        }.exceptionOrNull() as BackendApiException
        assertEquals("LOAN_INTERNAL_HRP_ONLY", vendorErr.backendCode)

        val statusErr = runCatching {
            DirectEntryContract.buildAttachProjectPayload(baseLoanDraft.copy(employmentStatusUi = "Đang chờ việc"))
        }.exceptionOrNull() as BackendApiException
        assertEquals("LOAN_REQUIRES_ACTIVE_STATUS", statusErr.backendCode)

        val missingHomeErr = runCatching {
            DirectEntryContract.buildAttachProjectPayload(
                baseLoanDraft.copy(loanHomeEntryId = null, lookupLoanHomeCandidates = emptyList())
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("LOAN_HOME_ENTRY_REQUIRED", missingHomeErr.backendCode)

        val ambiguousHomeErr = runCatching {
            DirectEntryContract.buildAttachProjectPayload(
                baseLoanDraft.copy(
                    loanHomeEntryId = null,
                    lookupLoanHomeCandidates = listOf(
                        WorkerLoanHomeCandidate(homeEntryId, "PRJ_H1", "Dự án Chính 1", "2026-10-01"),
                        WorkerLoanHomeCandidate("44444444-4444-4444-8444-444444444444", "PRJ_H2", "Dự án Chính 2", "2026-10-05")
                    )
                )
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("LOAN_HOME_ENTRY_AMBIGUOUS", ambiguousHomeErr.backendCode)

        var capturedPath: String? = null
        var capturedHeader: String? = null
        var capturedBody: String? = null
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                capturedPath = request.path
                capturedHeader = request.getHeader("Idempotency-Key")
                capturedBody = request.body.readUtf8()
                return MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "ok": true,
                      "decision": "APPROVE",
                      "changed": true,
                      "replayed": false,
                      "target_entry_id": "$targetEntryId",
                      "home_entry_id": "$homeEntryId",
                      "home_project_name": "Dự án Chính",
                      "target_project_name": "Dự án Tăng Cường",
                      "intake_confirmation_status": "CONFIRMED",
                      "counts_for_recruitment_kpi": false,
                      "duplicate_kpi_suppressed": true,
                      "notifications_resolved_count": 1
                    }
                    """.trimIndent()
                )
            }
        }
        val repo = createRepository()
        try {
            val res = repo.directEntryService.submitTemporaryLoanDecision(
                targetEntryId = targetEntryId,
                decision = "APPROVE",
                note = "Đồng ý tăng cường 2 tuần",
                idempotencyKey = "idem_loan_approve_1"
            )
            assertEquals("APPROVE", res.decision)
            assertTrue(res.changed)
            assertFalse(res.countsForRecruitmentKpi)
            assertEquals("/api/direct-entry/entries/$targetEntryId/temporary-loan/decision", capturedPath)
            assertEquals("idem_loan_approve_1", capturedHeader)
            val decisionJson = JSONObject(capturedBody!!)
            assertEquals("APPROVE", decisionJson.getString("decision"))
            assertEquals("Đồng ý tăng cường 2 tuần", decisionJson.getString("note"))
            assertFalse("temporary-loan/decision body MUST NEVER include idempotency_key", decisionJson.has("idempotency_key"))
            assertEquals(2, decisionJson.length())

            val badNoteErr = runCatching {
                repo.directEntryService.submitTemporaryLoanDecision(
                    targetEntryId = targetEntryId,
                    decision = "REJECT",
                    note = "x".repeat(1001),
                    idempotencyKey = "idem_loan_bad_note"
                )
            }.exceptionOrNull() as BackendApiException
            assertEquals("LOAN_NOTE_INVALID", badNoteErr.backendCode)
        } finally {
            repo.closeForTest()
        }

        // Room MIGRATION_8_9 on real SQLite schema v8 -> v9 preserves attendance_outbox + adds exact 7 loan columns
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE attendance_outbox (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                appUserId TEXT NOT NULL,
                                clientRequestId TEXT NOT NULL,
                                epochMillis INTEGER NOT NULL,
                                syncStatus TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL("INSERT INTO attendance_outbox (appUserId, clientRequestId, epochMillis, syncStatus) VALUES ('u1', 'req-1', 1700000000000, 'QUEUED')")
                        db.execSQL(
                            """
                            CREATE TABLE cached_worker_directory_rows (
                                cacheKey TEXT NOT NULL PRIMARY KEY,
                                scopeKey TEXT NOT NULL,
                                entryId TEXT NOT NULL,
                                entryVersion INTEGER NOT NULL,
                                submissionState TEXT NOT NULL,
                                employeeCode TEXT NOT NULL,
                                displayName TEXT NOT NULL,
                                projectId TEXT NOT NULL,
                                projectDisplay TEXT NOT NULL,
                                firstWorkDate TEXT NOT NULL,
                                laborType TEXT NOT NULL,
                                laborTypeDisplay TEXT NOT NULL,
                                employmentStatus TEXT NOT NULL,
                                recruiterId TEXT NOT NULL,
                                recruiterDisplay TEXT NOT NULL,
                                paymentSummary TEXT NOT NULL,
                                pendingRequestSummary TEXT NOT NULL,
                                lastDecisionSummary TEXT NOT NULL,
                                isProjectManager INTEGER NOT NULL,
                                canView INTEGER NOT NULL,
                                canViewPii INTEGER NOT NULL,
                                canViewPayment INTEGER NOT NULL,
                                canProposeChange INTEGER NOT NULL,
                                proposeChangeCode TEXT,
                                canDirectEdit INTEGER NOT NULL,
                                providerType TEXT NOT NULL DEFAULT 'hrp',
                                collaboratorId TEXT,
                                collaboratorDisplayName TEXT,
                                workerId TEXT,
                                workerCode TEXT,
                                workerProfileVersion INTEGER,
                                intakeConfirmationStatus TEXT,
                                intakeConfirmedAt TEXT,
                                transferSourceEntryId TEXT,
                                canSelfWithdraw INTEGER NOT NULL DEFAULT 0
                            )
                            """.trimIndent()
                        )
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        val supportDb = helper.writableDatabase
        try {
            MiniBiDatabase.MIGRATION_8_9.migrate(supportDb)
            val cols = mutableSetOf<String>()
            supportDb.query("PRAGMA table_info(cached_worker_directory_rows)").use { c ->
                while (c.moveToNext()) cols.add(c.getString(c.getColumnIndexOrThrow("name")))
            }
            assertTrue(
                "MIGRATION_8_9 must add all 7 loan columns, got=$cols",
                cols.containsAll(
                    setOf(
                        "assignmentKind",
                        "loanHomeEntryId",
                        "loanHomeProjectName",
                        "countsForRecruitmentKpi",
                        "activeLoanOutProjectName",
                        "pendingLoanTargetEntryId",
                        "pendingLoanTargetProjectName"
                    )
                )
            )
            supportDb.query("SELECT COUNT(*) FROM attendance_outbox WHERE clientRequestId = 'req-1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        } finally {
            supportDb.close()
        }
    }

    // =========================================================================
    // T1.5 Error Map + PR #104 Forward-Compat (Overview Ads, 409 Overlap, Reopen Reason)
    // =========================================================================

    @Test
    fun `T1_5 and PR 104 error code mapping overview additive fields and privileged edit reopen reason guard`() {
        val expectedCodes = listOf(
            "AUTH_LOGIN_MODE_MISMATCH" to 403,
            "ACCOUNT_NOT_AVAILABLE" to 403,
            "TARGET_PROJECT_REQUIRED" to 400,
            "HANDOFF_NOT_PENDING" to 409,
            "MISMATCH_NOT_PENDING" to 409,
            "DISPUTE_OPEN_CANNOT_ACKNOWLEDGE" to 409,
            "DISPUTE_QLDA_ALREADY_RESPONDED" to 409,
            "WORKER_PHONE_INVALID" to 400,
            "ASSIGNMENT_KIND_INVALID" to 400,
            "LOAN_HOME_ENTRY_INVALID" to 400,
            "LOAN_INTERNAL_HRP_ONLY" to 400,
            "LOAN_REQUIRES_ACTIVE_STATUS" to 400,
            "LOAN_HOME_ENTRY_REQUIRED" to 400,
            "LOAN_HOME_ENTRY_NOT_ACTIVE" to 409,
            "LOAN_HOME_ENTRY_AMBIGUOUS" to 409,
            "LOAN_ALREADY_ACTIVE_AT_PROJECT" to 409,
            "LOAN_TARGET_ENTRY_INVALID" to 400,
            "LOAN_DECISION_INVALID" to 400,
            "LOAN_NOTE_INVALID" to 400,
            "LOAN_APPROVAL_DENIED" to 403,
            "LOAN_TARGET_NOT_FOUND" to 404,
            "LOAN_ALREADY_CONFIRMED" to 409,
            "LOAN_ALREADY_REJECTED" to 409,
            "WORKER_CLOSED_EPISODE_OVERLAP" to 409,
            "WORKER_EDIT_REASON_REQUIRED" to 400,
            "CRM_ADS_LOCKED" to 403
        )
        expectedCodes.forEach { (code, status) ->
            val mapped = BackendHttpClient.mapHttpError(status, code)
            assertEquals(code, mapped.backendCode)
            assertEquals(status, mapped.statusCode)
            assertFalse("Vietnamese message for $code must not be blank", mapped.message.isNullOrBlank())
            assertFalse("Message for $code must not leak raw code '$code'", mapped.message!!.contains(code))
        }

        // End-to-end minimal 409 WORKER_CLOSED_EPISODE_OVERLAP JSON envelope (no extra detail payload)
        runBlocking {
            val client = BackendHttpClient(
                cookieJar = okhttp3.CookieJar.NO_COOKIES,
                baseUrlProvider = { server.url("/").toString().trimEnd('/') },
                allowCleartextHttp = true
            )
            server.enqueue(MockResponse().setResponseCode(409).setBody("""{"ok":false,"code":"WORKER_CLOSED_EPISODE_OVERLAP"}"""))
            val overlapErr = runCatching { client.postJson("/api/direct-entry/entries/test/privileged-edit", JSONObject()) }
                .exceptionOrNull() as BackendApiException
            assertEquals(409, overlapErr.statusCode)
            assertEquals("WORKER_CLOSED_EPISODE_OVERLAP", overlapErr.backendCode)
            assertTrue(overlapErr.message.orEmpty().contains("trùng", ignoreCase = true))
        }

        val overviewJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "meta": {
                  "as_of_date": "2026-12-12",
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-12",
                  "is_period_filtered": true,
                  "provider": "all",
                  "audience_kind": "team",
                  "granted_scopes": ["team", "managed", "recruited"]
                },
                "kpi": {
                  "hired_in_period_count": 20,
                  "scope_counts": { "all": null, "team": 14, "managed": 10, "recruited": 8 },
                  "eligible_episode_total": 48,
                  "working_count": 36,
                  "waiting_count": 4,
                  "left_count": 8,
                  "unknown_count": 0,
                  "future_episode_count": 2,
                  "working_rate_pct": 75.0,
                  "temporary_loan_active_count": 6,
                  "temporary_loan_hired_count": 3,
                  "hrp_direct_self_count": 15,
                  "hrp_direct_ads_count": 5,
                  "ads_zalo_oa_count": 2,
                  "ads_facebook_count": 2,
                  "ads_other_count": 1,
                  "retention_7d": {
                    "checkpoint_days": 7,
                    "cohort_episode_total": 42,
                    "matured_count": 35,
                    "immature_count": 7,
                    "retained_count": 28,
                    "exited_count": 7,
                    "rate_pct": 80.0
                  }
                },
                "period_balance": {
                  "applicable": true,
                  "reason": null,
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-12",
                  "opening_as_of_date": "2026-11-30",
                  "closing_as_of_date": "2026-12-12",
                  "opening_eligible_total": 28,
                  "new_episode_total": 20,
                  "transition_inflow_total": 6,
                  "transition_outflow_total": 6,
                  "net_eligible_change": 20,
                  "closing_eligible_total": 48,
                  "by_status": {
                    "on": { "opening_count": 22, "new_episode_inflow_count": 14, "transition_inflow_count": 3, "outflow_count": 3, "net_change": 14, "closing_count": 36 },
                    "unconfirmed": { "opening_count": 1, "new_episode_inflow_count": 6, "transition_inflow_count": 0, "outflow_count": 3, "net_change": 3, "closing_count": 4 },
                    "off": { "opening_count": 5, "new_episode_inflow_count": 0, "transition_inflow_count": 3, "outflow_count": 0, "net_change": 3, "closing_count": 8 },
                    "unknown": { "opening_count": 0, "new_episode_inflow_count": 0, "transition_inflow_count": 0, "outflow_count": 0, "net_change": 0, "closing_count": 0 }
                  }
                },
                "hiring_pace": {
                  "total_hired": 20,
                  "period_days": 12,
                  "active_days_count": 4,
                  "avg_daily_count": 1.7,
                  "peak_daily_count": 7,
                  "peak_date": "2026-12-08",
                  "daily_series": [
                    { "date": "2026-12-03", "count": 4 },
                    { "date": "2026-12-08", "count": 7 },
                    { "date": "2026-12-10", "count": 5 },
                    { "date": "2026-12-12", "count": 4 }
                  ]
                },
                "breakdowns": {
                  "by_channel": [
                    { "key": "hrp_direct", "display": "HRP Trực tiếp", "count": 10, "share_pct": 50.0 },
                    { "key": "hrp_ctv", "display": "HRP CTV", "count": 6, "share_pct": 30.0 },
                    { "key": "vendor", "display": "Vendor", "count": 4, "share_pct": 20.0 }
                  ],
                  "by_project": [
                    { "project_id": "PRJ_01", "key": "prj_01", "display": "Samsung BN", "count": 20, "share_pct": 100.0 }
                  ],
                  "by_team": [
                    { "team_id": "10000000-0000-4000-8000-000000000011", "key": "team_1", "display": "Nhóm 1", "active": true, "count": 20, "share_pct": 100.0 }
                  ],
                  "by_recruiter": [
                    { "recruiter_id": "20000000-0000-4000-8000-000000000021", "key": "nv_a", "display": "NV A", "count": 20, "share_pct": 100.0 }
                  ],
                  "by_employment": [
                    { "key": "chính thức", "display": "Chính thức", "count": 20, "share_pct": 100.0 }
                  ]
                }
              }
            }
            """.trimIndent()
        )
        val parsedOverview = WorkReportsContract.parseReportingOverviewResponse(overviewJson)
        assertEquals(6, parsedOverview.snapshot.temporaryLoanActiveCount)
        assertEquals(3, parsedOverview.snapshot.temporaryLoanHiredCount)
        assertEquals(48, parsedOverview.snapshot.totalProfiles)

        // PR #104 privileged-edit reopen (OFF -> ON) enforces non-blank reason
        val reopenPatch = JSONObject().put("employment_status", JSONObject().put("status", "ON"))
        val reopenErr = runCatching {
            DirectEntryContract.buildPrivilegedEditPayload(
                expectedEntryVersion = 2,
                patch = reopenPatch,
                reason = "   ",
                baselineEmploymentStatus = "OFF",
                baselineEffectiveDate = "2026-12-01"
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("WORKER_EDIT_REASON_REQUIRED", reopenErr.backendCode)

        val reopenOk = DirectEntryContract.buildPrivilegedEditPayload(
            expectedEntryVersion = 2,
            patch = reopenPatch,
            reason = "NLĐ quay lại làm việc nhầm trạng thái nghỉ",
            baselineEmploymentStatus = "OFF",
            baselineEffectiveDate = "2026-12-01"
        )
        assertEquals("NLĐ quay lại làm việc nhầm trạng thái nghỉ", reopenOk.getString("reason"))
    }

    private fun sampleMaskedWorkerDetail(): WorkerEntryDetail = WorkerEntryDetail(
        entryId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
        submissionId = "sub-1",
        version = 2,
        projectId = "PRJ_01",
        firstWorkDate = "2026-12-01",
        employeeCode = "CN001",
        recruiterId = "33333333-3333-4333-8333-333333333333",
        teamId = "TEAM_01",
        providerType = "hrp",
        laborType = "OFFICIAL",
        laborTypeDisplay = "Chính thức",
        displayName = "Trần Thị B",
        gender = "FEMALE",
        dateOfBirth = "1998-05-10",
        nationalId = "001098012345",
        address = "Bắc Ninh",
        phone = "09****4567",
        generalNote = null,
        paymentState = null,
        bankId = null,
        bankName = null,
        accountNumber = null,
        accountHolderName = null,
        employmentStatus = "ON",
        employmentEffectiveDate = "2026-12-01",
        employmentStatusVersion = 1,
        portraitPreviewPath = null,
        portraitDownloadPath = null,
        documents = emptyList(),
        recruiterDisplay = "NV Tuyển",
        phoneMasked = true,
        assignmentKind = "TEMPORARY_LOAN",
        loanHomeEntryId = "11111111-1111-4111-8111-111111111111",
        loanHomeProjectName = "Dự án Chính A",
        countsForRecruitmentKpi = false
    )

    private fun sampleWorkerEntity(entryId: String): WorkerProfileEntity = WorkerProfileEntity(
        cacheKey = "scope::$entryId",
        scopeKey = "scope",
        entryId = entryId,
        entryVersion = 2,
        submissionState = "SUBMITTED",
        employeeCode = "CN001",
        displayName = "Trần Thị B",
        projectId = "PRJ_01",
        projectDisplay = "Samsung BN",
        firstWorkDate = "2026-12-01",
        laborType = "OFFICIAL",
        laborTypeDisplay = "Chính thức",
        employmentStatus = "ON",
        recruiterId = "33333333-3333-4333-8333-333333333333",
        recruiterDisplay = "NV Tuyển",
        paymentSummary = "",
        pendingRequestSummary = "",
        lastDecisionSummary = "",
        isProjectManager = true,
        canView = true,
        canViewPii = true,
        canViewPayment = false,
        canProposeChange = true,
        canDirectEdit = true
    )
}
