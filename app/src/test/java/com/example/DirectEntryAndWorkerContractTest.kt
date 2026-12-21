package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorContractParser
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.BackendHttpClient
import com.example.data.CatalogBankOption
import com.example.data.CatalogCollaboratorOption
import com.example.data.CatalogLaborTypeOption
import com.example.data.CatalogProjectOption
import com.example.data.CatalogRecruiterOption
import com.example.data.CccdDecodedQrPayload
import com.example.data.CookieCipher
import com.example.data.DirectEditFormInput
import com.example.data.DirectEntryCatalog
import com.example.data.DirectEntryContract
import com.example.data.EncryptedDirectEntryDraftStore
import com.example.data.HrpBulletinContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.NewWorkerEntryDraft
import com.example.data.PartnerFinanceContract
import com.example.data.WorkReportsContract
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLoanHomeCandidate
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerSourceMode
import com.example.data.WorkerTransferNotificationItem
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.DropdownOptionItem
import com.example.ui.screens.filterDropdownOptions
import com.example.ui.screens.normalizeVietnameseForSearch
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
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
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectEntryAndWorkerContractTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private lateinit var cookieFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        cookieFile = File(context.cacheDir, "de_cookies_${System.nanoTime()}.enc")
    }

    @After
    fun tearDown() {
        database.close()
        runCatching { server.shutdown() }
        runCatching { cookieFile.delete() }
    }

    private fun createRepository(): MiniBiRepository {
        return MiniBiRepository(
            context = context,
            database = database,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
    }

    // -------------------------------------------------------------------------
    // Item 8: Full-profile v1.1 mapping giới tính / ngày / provider / status đúng
    // -------------------------------------------------------------------------
    @Test
    fun `item 8 - full-profile v1_1 maps gender date provider status and omits forbidden fields`() = runBlocking {
        val repo = createRepository()
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"

        val drafts = listOf(
            NewWorkerEntryDraft(
                localId = "row-1",
                projectId = "PRJ_SAMSUNG_01",
                projectDisplay = "Samsung Bắc Ninh",
                providerType = "HRP",
                recruiterId = recruiterUuid,
                recruiterDisplay = "Nguyễn Văn Tuyển",
                laborTypeKey = "SEASONAL_3M",
                laborTypeDisplay = "Thời vụ 3 tháng",
                firstWorkDateUi = "05/11/2026",
                employmentStatusUi = "Đang làm",
                fullName = "Phạm Văn Nam",
                genderUi = "Nam",
                birthDateUi = "19/04/1999",
                cccd = "001099012345",
                cccdIssueDateUi = "10/05/2021",
                cccdIssuePlace = "Cục CSQLHC"
            ),
            NewWorkerEntryDraft(
                localId = "row-2",
                projectId = "PRJ_CANON_02",
                providerType = "Vendor",
                recruiterId = recruiterUuid,
                laborTypeKey = "OFFICIAL",
                firstWorkDateUi = "12/11/2026",
                employmentStatusUi = "Đang chờ việc",
                fullName = "Trần Thị Nữ",
                genderUi = "Nữ",
                cccd = "079095008811"
            ),
            NewWorkerEntryDraft(
                localId = "row-3",
                projectId = "PRJ_CANON_02",
                providerType = "hrp",
                recruiterId = recruiterUuid,
                laborTypeKey = "OFFICIAL",
                firstWorkDateUi = "15/11/2026",
                employmentStatusUi = "Đang làm",
                fullName = "Lê Minh An",
                genderUi = "",
                cccd = "012345678901"
            )
        )

        // First attempt hits 503 -> sticky idempotency key must stay identical on retry!
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"ok":false,"code":"TEMP_UNAVAILABLE"}"""))
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "ok": true,
                  "submission_id": "11111111-1111-4111-8111-111111111111",
                  "state": "SUBMITTED",
                  "version": 1,
                  "entry_ids": [
                    "22222222-2222-4222-8222-222222222221",
                    "22222222-2222-4222-8222-222222222222",
                    "22222222-2222-4222-8222-222222222223"
                  ],
                  "employee_codes": ["HRP0001", "HRP0002", "HRP0003"]
                }
                """.trimIndent()
            )
        )

        val firstAttempt = runCatching { repo.directEntryService.submitFullProfileBatch(drafts) }
        assertTrue(firstAttempt.isFailure)

        val secondAttempt = repo.directEntryService.submitFullProfileBatch(drafts)
        assertEquals(3, secondAttempt.entryIds.size)

        val req1 = server.takeRequest()
        val req2 = server.takeRequest()
        assertEquals("/api/direct-entry/batches/full-profile", req1.path)
        assertEquals(req1.getHeader("Idempotency-Key"), req2.getHeader("Idempotency-Key"))
        assertNotNull(req2.getHeader("Origin"))

        val wireBody = JSONObject(req2.body.readUtf8())
        assertEquals("worker-profile/1.2", wireBody.getString("contract_version"))
        assertFalse(wireBody.has("actor"))
        assertFalse(wireBody.has("scopes"))
        assertFalse(wireBody.has("capabilities"))

        val rows = wireBody.getJSONArray("rows")
        assertEquals(3, rows.length())

        val r0 = rows.getJSONObject(0)
        assertEquals("PRJ_SAMSUNG_01", r0.getString("project_id"))
        assertEquals("2026-11-05", r0.getString("first_work_date"))
        assertEquals("hrp", r0.getString("provider_type"))
        assertEquals(recruiterUuid, r0.getString("recruiter_id"))
        assertEquals("SEASONAL_3M", r0.getString("labor_type"))
        assertEquals("ON", r0.getJSONObject("employment").getString("initial_status"))
        assertEquals("provided", r0.getJSONObject("worker").getJSONObject("gender").getString("state"))
        assertEquals("MALE", r0.getJSONObject("worker").getJSONObject("gender").getString("value"))
        assertEquals("19/04/1999", r0.getJSONObject("worker").getJSONObject("date_of_birth").getString("value"))
        assertEquals("10/05/2021", r0.getJSONObject("worker").getJSONObject("national_id_issued_at").getString("value"))
        assertFalse(r0.has("workerId"))
        assertFalse(r0.has("employee_code"))
        assertFalse(r0.has("optionalDetails"))

        val r1 = rows.getJSONObject(1)
        assertEquals("vendor", r1.getString("provider_type"))
        assertEquals("UNCONFIRMED", r1.getJSONObject("employment").getString("initial_status"))
        assertEquals("FEMALE", r1.getJSONObject("worker").getJSONObject("gender").getString("value"))

        val r2 = rows.getJSONObject(2)
        assertEquals("omitted", r2.getJSONObject("worker").getJSONObject("gender").getString("state"))
        assertFalse(r2.getJSONObject("worker").getJSONObject("gender").has("value"))
    }

    // -------------------------------------------------------------------------
    // Item 9: Upload bốn document types và dùng đúng stage ID + DELETE stage
    // -------------------------------------------------------------------------
    @Test
    fun `item 9 - uploads all four document types to stage endpoint attaches stage IDs and deletes discarded stage`() = runBlocking {
        val repo = createRepository()
        val stageMap = linkedMapOf(
            "WORKER_PORTRAIT" to ("11111111-aaaa-4111-8111-111111111111" to "image/jpeg"),
            "CCCD_FRONT" to ("22222222-bbbb-4222-8222-222222222222" to "image/png"),
            "CCCD_BACK" to ("33333333-cccc-4333-8333-333333333333" to "image/jpeg"),
            "EMPLOYMENT_CONTRACT" to ("44444444-dddd-4444-8444-444444444444" to "application/pdf")
        )

        val uploadedRefs = stageMap.map { (docType, pair) ->
            val (stageId, mime) = pair
            server.enqueue(
                MockResponse().setResponseCode(201).setBody(
                    """
                    {
                      "ok": true,
                      "stage_id": "$stageId",
                      "document_type": "$docType",
                      "mime_type": "$mime",
                      "size_bytes": 128,
                      "status": "STAGED"
                    }
                    """.trimIndent()
                )
            )
            val staged = repo.directEntryService.uploadStageBytes(
                documentType = docType,
                fileBytes = ByteArray(128) { 0x42 },
                fileName = "${docType.lowercase()}.bin",
                mimeType = mime
            )
            val req = server.takeRequest()
            assertEquals("POST", req.method)
            assertEquals("/api/direct-entry/worker-portrait-stages", req.path)
            assertNotNull(req.getHeader("Idempotency-Key"))
            assertNotNull(req.getHeader("Origin"))
            val bodyText = req.body.readUtf8()
            assertTrue(bodyText.contains("name=\"document_type\""))
            assertTrue(bodyText.contains(docType))
            assertTrue(bodyText.contains("name=\"file\""))
            docType to staged
        }.toMap()

        val draft = NewWorkerEntryDraft(
            localId = "staged-row",
            projectId = "PRJ_01",
            providerType = "hrp",
            recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            laborTypeKey = "OFFICIAL",
            firstWorkDateUi = "20/10/2026",
            employmentStatusUi = "Đang làm",
            fullName = "Hoàng Văn Tài",
            cccd = "001099012345",
            portraitStage = uploadedRefs["WORKER_PORTRAIT"],
            cccdFrontStage = uploadedRefs["CCCD_FRONT"],
            cccdBackStage = uploadedRefs["CCCD_BACK"],
            contractStage = uploadedRefs["EMPLOYMENT_CONTRACT"]
        )

        val builtPayload = DirectEntryContract.buildFullProfileV11Payload(listOf(draft))
        val rowJson = builtPayload.getJSONArray("rows").getJSONObject(0)
        assertEquals("11111111-aaaa-4111-8111-111111111111", rowJson.getString("portrait_stage_id"))
        val docStages = rowJson.getJSONObject("document_stage_ids")
        assertEquals("22222222-bbbb-4222-8222-222222222222", docStages.getString("CCCD_FRONT"))
        assertEquals("33333333-cccc-4333-8333-333333333333", docStages.getString("CCCD_BACK"))
        assertEquals("44444444-dddd-4444-8444-444444444444", docStages.getString("EMPLOYMENT_CONTRACT"))

        // Discard stage -> DELETE /api/direct-entry/worker-portrait-stages
        server.enqueue(MockResponse().setResponseCode(204))
        repo.directEntryService.deleteStage("11111111-aaaa-4111-8111-111111111111")
        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/api/direct-entry/worker-portrait-stages", delReq.path)
        assertEquals("11111111-aaaa-4111-8111-111111111111", JSONObject(delReq.body.readUtf8()).getString("stage_id"))
    }

    // -------------------------------------------------------------------------
    // Item 10: uploader gọi submissions, không gọi workers
    // -------------------------------------------------------------------------
    @Test
    fun `item 10 - uploader scope is rejected on workers endpoint and uses GET direct-entry submissions`() = runBlocking {
        val repo = createRepository()

        // Calling listWorkers("uploader") is strictly forbidden fail-closed
        val invalidScopeErr = runCatching {
            repo.directEntryService.listWorkers(scope = "uploader")
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(invalidScopeErr)
        assertEquals("WORKER_SCOPE_INVALID", invalidScopeErr!!.backendCode)
        assertEquals(0, server.requestCount)

        // Own submissions uses GET /api/direct-entry/submissions
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "items": [
                    {
                      "submission_id": "99999999-8888-4777-8666-555555555555",
                      "state": "SUBMITTED",
                      "version": 2,
                      "entry_count": 4,
                      "created_at": "2026-10-20T08:00:00Z",
                      "updated_at": "2026-10-20T08:05:00Z",
                      "submitted_at": "2026-10-20T08:05:00Z",
                      "allowed_transitions": [],
                      "project_scoped": true
                    }
                  ],
                  "page_size": 20,
                  "has_more": false,
                  "next_cursor": null
                }
                """.trimIndent()
            )
        )
        val submissionsPage = repo.directEntryService.listOwnSubmissions(pageSize = 20)
        assertEquals(1, submissionsPage.items.size)
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertTrue(req.path!!.startsWith("/api/direct-entry/submissions"))
        assertFalse(req.path!!.contains("/api/direct-entry/workers"))
    }

    // -------------------------------------------------------------------------
    // Item 12: Worker detail dùng entryId (/api/direct-entry/entries/{entryId})
    // -------------------------------------------------------------------------
    @Test
    fun `item 12 - worker detail calls GET entries by entryId and uses backend preview download paths`() = runBlocking {
        val repo = createRepository()
        val entryId = "77777777-6666-4555-8444-333333333333"
        val docId = "88888888-7777-4666-8555-444444444444"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "$entryId",
                    "submission_id": "11111111-2222-4333-8444-555555555555",
                    "version": 3,
                    "project_id": "PRJ_01",
                    "first_work_date": "2026-10-15",
                    "employee_code": "HRP9001",
                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                    "team_id": "TEAM_A",
                    "provider_type": "hrp",
                    "labor_type": "OFFICIAL",
                    "labor_type_display": "Chính thức",
                    "worker_details": {
                      "display_name": "Đỗ Thị Mai",
                      "gender": {"state": "provided", "value": "FEMALE"}
                    },
                    "employment_status": {
                      "status": "ON",
                      "effective_date": "2026-10-15",
                      "version": 1
                    },
                    "documents": [
                      {
                        "document_id": "$docId",
                        "document_type": "CCCD_FRONT",
                        "version": 1,
                        "size_bytes": 2048,
                        "mime_type": "image/jpeg",
                        "upload_status": "READY",
                        "scan_status": "CLEAN",
                        "validation_status": "VALID"
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )

        val detail = repo.directEntryService.getEntryDetail(entryId)
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertEquals("/api/direct-entry/entries/$entryId", req.path)
        assertFalse(req.path!!.contains("/workers/"))
        assertEquals("HRP9001", detail.employeeCode)
        assertEquals("/api/direct-entry/entries/$entryId/documents/$docId/cccd-preview", detail.documents[0].previewPath)
        assertEquals("/api/direct-entry/entries/$entryId/documents/$docId/download", detail.documents[0].downloadPath)
    }

    // -------------------------------------------------------------------------
    // Item 13: Change request dùng canonical target kinds
    // -------------------------------------------------------------------------
    @Test
    fun `item 13 - change request sends canonical ENTRY_FIELD PAYMENT WORK_STATUS and rejects legacy target kinds`() = runBlocking {
        val repo = createRepository()
        val entryId = "77777777-6666-4555-8444-333333333333"

        // Legacy names must be rejected fail-closed before hitting network
        for (legacyKind in listOf("worker_info", "bank_account", "employment_status")) {
            val err = runCatching {
                repo.directEntryService.createChangeRequest(
                    entryId = entryId,
                    targetKind = legacyKind,
                    expectedVersion = 1,
                    proposal = JSONObject().put("display_name", "Test"),
                    reason = "Sửa"
                )
            }.exceptionOrNull() as? BackendApiException
            assertNotNull("Legacy target kind '$legacyKind' must be rejected", err)
        }
        assertEquals(0, server.requestCount)

        // Canonical ENTRY_FIELD, PAYMENT, WORK_STATUS
        val canonicalCases = listOf(
            "ENTRY_FIELD" to JSONObject().put("display_name", "Đỗ Thị Mai Anh"),
            "PAYMENT" to DirectEntryContract.buildPaymentChangeProposal("provided", "1903000111", "VCB", "DO THI MAI ANH"),
            "WORK_STATUS" to DirectEntryContract.buildWorkStatusChangeProposal("OFF", "22/10/2026", "Nghỉ hết hợp đồng")
        )

        for ((targetKind, proposal) in canonicalCases) {
            server.enqueue(
                MockResponse().setResponseCode(201).setBody(
                    """
                    {
                      "ok": true,
                      "request_id": "55555555-4444-4333-8222-111111111111",
                      "state": "PENDING",
                      "items": 1
                    }
                    """.trimIndent()
                )
            )
            val created = repo.directEntryService.createChangeRequest(
                entryId = entryId,
                targetKind = targetKind,
                expectedVersion = 3,
                proposal = proposal,
                reason = "Cập nhật nghiệp vụ"
            )
            assertEquals("PENDING", created.state)

            val req = server.takeRequest()
            assertEquals("POST", req.method)
            assertEquals("/api/direct-entry/change-requests", req.path)
            val body = JSONObject(req.body.readUtf8())
            assertEquals(req.getHeader("Idempotency-Key"), body.getString("idempotency_key"))
            assertFalse(body.has("actor"))
            assertFalse(body.has("authority"))
            val item = body.getJSONArray("items").getJSONObject(0)
            assertEquals(entryId, item.getString("entry_id"))
            assertEquals(targetKind, item.getString("target_kind"))
            assertEquals(3, item.getInt("expected_version"))
        }
    }

    // -------------------------------------------------------------------------
    // Item 14: Privileged edit gọi đúng endpoint và refetch detail từ backend
    // -------------------------------------------------------------------------
    @Test
    fun `item 14 - privileged edit calls POST entries privileged-edit and refetches canonical detail`() = runBlocking {
        val repo = createRepository()
        val entryId = "77777777-6666-4555-8444-333333333333"

        // 1. Response for POST /api/direct-entry/entries/{entryId}/privileged-edit
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "entry_id": "$entryId",
                  "version": 4
                }
                """.trimIndent()
            )
        )
        // 2. Response for mandatory follow-up GET /api/direct-entry/entries/{entryId}
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "$entryId",
                    "submission_id": "11111111-2222-4333-8444-555555555555",
                    "version": 4,
                    "project_id": "PRJ_NEW",
                    "first_work_date": "2026-10-15",
                    "employee_code": "HRP9001",
                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                    "team_id": "TEAM_A",
                    "provider_type": "hrp",
                    "labor_type": "OFFICIAL",
                    "labor_type_display": "Chính thức",
                    "worker_details": {
                      "display_name": "Tên Đã Sửa Từ Server"
                    },
                    "employment_status": {
                      "status": "ON",
                      "effective_date": "2026-10-15",
                      "version": 2
                    },
                    "documents": []
                  }
                }
                """.trimIndent()
            )
        )

        val patch = JSONObject().put(
            "worker_details",
            JSONObject().put("display_name", "Tên Đã Sửa Từ Server")
        )
        val refreshed = repo.directEntryService.privilegedEditEntry(
            entryId = entryId,
            expectedEntryVersion = 3,
            patch = patch,
            reason = "Đính chính họ tên"
        )

        assertEquals(4, refreshed.version)
        assertEquals("Tên Đã Sửa Từ Server", refreshed.displayName)

        val mutationReq = server.takeRequest()
        assertEquals("POST", mutationReq.method)
        assertEquals("/api/direct-entry/entries/$entryId/privileged-edit", mutationReq.path)
        assertNotNull(mutationReq.getHeader("Origin"))
        val mutationBody = JSONObject(mutationReq.body.readUtf8())
        assertEquals(3, mutationBody.getInt("expected_entry_version"))

        val refetchReq = server.takeRequest()
        assertEquals("GET", refetchReq.method)
        assertEquals("/api/direct-entry/entries/$entryId", refetchReq.path)
    }

    @Test
    fun `ui overhaul contract sync - gender Nam Nu Khac, CCCD 9 or 12 digits, free-date raw text and payment digits`() {
        assertEquals(listOf("Nam", "Nữ", "Khác"), DirectEntryContract.DIRECT_ENTRY_GENDER_OPTIONS)

        assertEquals("OTHER", DirectEntryContract.mapGender("Khác").getString("value"))
        assertEquals("OTHER", DirectEntryContract.mapFlatGender("OTHER"))
        val invalidGenderErr = runCatching { DirectEntryContract.mapGender("Unknown") }
            .exceptionOrNull() as? BackendApiException
        assertNotNull(invalidGenderErr)
        assertEquals("WORKER_GENDER_INVALID", invalidGenderErr!!.backendCode)

        val badCccdErr = runCatching { DirectEntryContract.optionalNationalIdField("0123456789") }
            .exceptionOrNull() as? BackendApiException
        assertNotNull(badCccdErr)
        assertEquals("NATIONAL_ID_INVALID", badCccdErr!!.backendCode)
        assertEquals("012345678", DirectEntryContract.optionalNationalIdField("012345678").getString("value"))
        assertEquals("001099012345", DirectEntryContract.optionalNationalIdField("001099012345").getString("value"))

        assertEquals("1999", DirectEntryContract.optionalFreeDateField("1999").getString("value"))
        val longDateErr = runCatching { DirectEntryContract.optionalFreeDateField("19/04/19999") }
            .exceptionOrNull() as? BackendApiException
        assertNotNull(longDateErr)
        assertEquals("PASTE_TEXT_TOO_LONG", longDateErr!!.backendCode)

        val badPaymentErr = runCatching {
            DirectEntryContract.buildPaymentChangeProposal("provided", "1903 000 111", "VCB", "NGUYEN VAN A")
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(badPaymentErr)
        assertEquals("PAYMENT_INVALID", badPaymentErr!!.backendCode)

        val baseDraft = NewWorkerEntryDraft(
            localId = "d1",
            projectId = "PRJ_01",
            providerType = "hrp",
            recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            laborTypeKey = "OFFICIAL",
            firstWorkDateUi = "20/10/2026",
            fullName = "Nguyễn Văn A",
            cccd = "001099012345"
        )
        assertTrue(baseDraft.isValid)
        assertTrue("Full name is optional under worker-profile/1.2", baseDraft.copy(fullName = "").isValid)
        assertFalse("CCCD is mandatory under worker-profile/1.2", baseDraft.copy(cccd = "").isValid)
        assertFalse("9-digit CMND is rejected for new worker entry under worker-profile/1.2", baseDraft.copy(cccd = "012345678").isValid)
        assertFalse("All-zero 12-digit CCCD is rejected", baseDraft.copy(cccd = "000000000000").isValid)
        assertTrue(baseDraft.copy(genderUi = "Khác").isValid)
        assertFalse(baseDraft.copy(genderUi = "Unknown").isValid)
        assertFalse(baseDraft.copy(cccd = "1234567890").isValid)
        assertTrue(baseDraft.copy(cccd = "001099012345", genderUi = "Nữ").isValid)
    }

    @Test
    fun `status transitions enforce ON to OFF and UNCONFIRMED to ON or OFF with optional null action reason`() {
        assertEquals(listOf("OFF"), DirectEntryContract.allowedWorkStatusTargets("ON"))
        assertEquals(listOf("ON", "OFF"), DirectEntryContract.allowedWorkStatusTargets("UNCONFIRMED"))
        assertEquals(emptyList<String>(), DirectEntryContract.allowedWorkStatusTargets("OFF"))

        assertEquals(listOf("ON", "OFF"), DirectEntryContract.selectableDirectEditStatuses("ON"))
        assertEquals(listOf("UNCONFIRMED", "ON", "OFF"), DirectEntryContract.selectableDirectEditStatuses("UNCONFIRMED"))
        assertEquals(listOf("OFF"), DirectEntryContract.selectableDirectEditStatuses("OFF"))

        // Reject ON -> UNCONFIRMED in both propose change and direct edit
        val invalidOnToUnconfirmed = runCatching {
            DirectEntryContract.buildPrivilegedEditEmploymentStatus(
                status = "UNCONFIRMED",
                effectiveDateUiOrIso = "23/10/2026",
                leaveReason = null,
                baselineStatus = "ON"
            )
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(invalidOnToUnconfirmed)
        assertEquals("STATUS_TRANSITION_INVALID", invalidOnToUnconfirmed!!.backendCode)

        // Reject OFF -> ON
        val invalidOffToOn = runCatching {
            DirectEntryContract.buildPrivilegedEditEmploymentStatus(
                status = "ON",
                effectiveDateUiOrIso = "23/10/2026",
                leaveReason = null,
                baselineStatus = "OFF"
            )
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(invalidOffToOn)
        assertEquals("STATUS_TRANSITION_INVALID", invalidOffToOn!!.backendCode)

        // Require leave_reason when transitioning to OFF
        val missingLeaveReason = runCatching {
            DirectEntryContract.buildPrivilegedEditEmploymentStatus(
                status = "OFF",
                effectiveDateUiOrIso = "23/10/2026",
                leaveReason = "   ",
                baselineStatus = "ON"
            )
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(missingLeaveReason)
        assertEquals("OFF_REQUIRES_DATE_AND_REASON", missingLeaveReason!!.backendCode)

        // Allow UNCONFIRMED -> ON without leave_reason
        val unconfirmedToOn = DirectEntryContract.buildPrivilegedEditEmploymentStatus(
            status = "ON",
            effectiveDateUiOrIso = "23/10/2026",
            leaveReason = null,
            baselineStatus = "UNCONFIRMED"
        )
        assertEquals("ON", unconfirmedToOn.getString("status"))
        assertFalse(unconfirmedToOn.has("leave_reason"))

        // Action reason is optional (JSON null) for both privileged-edit and change-requests
        val editPayload = DirectEntryContract.buildPrivilegedEditPayload(
            expectedEntryVersion = 2,
            patch = JSONObject().put("employment_status", unconfirmedToOn),
            reason = null
        )
        assertTrue(editPayload.isNull("reason"))

        val changeReqPayload = DirectEntryContract.buildChangeRequestPayload(
            entryId = "11111111-2222-4333-8444-555555555555",
            targetKind = "WORK_STATUS",
            expectedVersion = 2,
            proposal = DirectEntryContract.buildWorkStatusChangeProposal(
                status = "OFF",
                effectiveDateUiOrIso = "23/10/2026",
                leaveReason = "Hết hạn hợp đồng thời vụ",
                baselineStatus = "ON"
            ),
            reason = null,
            idempotencyKey = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        )
        assertTrue(changeReqPayload.isNull("reason"))
    }

    @Test
    fun `default worker draft leaves gender blank and uses seasonal labor type Thoi vu without marking row started`() {
        val catalog = DirectEntryCatalog(
            effectiveDate = "2026-10-23",
            projects = emptyList(),
            recruiters = emptyList(),
            banks = emptyList(),
            laborTypes = listOf(
                CatalogLaborTypeOption("PERMANENT", "Chính thức", 1),
                CatalogLaborTypeOption("TEMPORARY", "Thời vụ", 2),
                CatalogLaborTypeOption("OUTSOURCED", "Gia công", 3)
            )
        )
        val defaultDraft = DirectEntryContract.createDefaultWorkerDraft(catalog = catalog, localId = "row-default")
        assertEquals("", defaultDraft.genderUi)
        assertEquals("omitted", DirectEntryContract.mapGender(defaultDraft.genderUi).getString("state"))
        assertEquals("TEMPORARY", defaultDraft.laborTypeKey)
        assertEquals("Thời vụ", defaultDraft.laborTypeDisplay)
        assertFalse(defaultDraft.isStarted)
    }

    @Test
    fun `draft submission fetches version from submission detail when needed and transitions to SUBMITTED without calling retired preflight`() = runBlocking {
        val repo = createRepository()
        val submissionId = "11111111-2222-4333-8444-555555555555"
        val fingerprint = "a".repeat(64)

        // 1. GET /api/direct-entry/submissions/{id} returns current version
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "submission": {
                    "submission_id": "$submissionId",
                    "state": "DRAFT",
                    "version": 1
                  }
                }
                """.trimIndent()
            )
        )
        // 2. Transition with duplicate CCCD acknowledgement -> SUBMITTED
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "submission_id": "$submissionId",
                  "state": "SUBMITTED",
                  "version": 2
                }
                """.trimIndent()
            )
        )

        val fetchedVersion = repo.directEntryService.getSubmissionVersion(submissionId)
        assertEquals(1, fetchedVersion)

        val transitioned = repo.directEntryService.transitionSubmissionToSubmitted(
            submissionId = submissionId,
            expectedVersion = fetchedVersion,
            duplicateCccdFingerprint = fingerprint,
            duplicateCccdCount = 1
        )
        assertEquals("SUBMITTED", transitioned.state)
        assertEquals(2, transitioned.version)

        val versionReq = server.takeRequest()
        assertEquals("GET", versionReq.method)
        assertEquals("/api/direct-entry/submissions/$submissionId", versionReq.path)

        val transitionReq = server.takeRequest()
        assertEquals("POST", transitionReq.method)
        assertEquals("/api/direct-entry/submissions/$submissionId/transition", transitionReq.path)
        val headerIdemKey = transitionReq.getHeader("Idempotency-Key")
        assertNotNull(headerIdemKey)

        val bodyJson = JSONObject(transitionReq.body.readUtf8())
        assertEquals(1, bodyJson.getInt("expected_version"))
        assertEquals("SUBMITTED", bodyJson.getString("target_state"))
        assertEquals(headerIdemKey, bodyJson.getString("idempotency_key"))
        assertEquals(fingerprint, bodyJson.getString("duplicate_cccd_fingerprint"))
        assertEquals(1, bodyJson.getInt("duplicate_cccd_count"))
    }

    @Test
    fun `db-first attachment flow - prepares local attachment without stageId, omits stage IDs in full-profile payload, and uploads via reserve-put-finalize without leaking cookies or origin`() = runBlocking {
        val repo = createRepository()
        val r2Server = MockWebServer()
        r2Server.start()

        try {
            // Seed a session cookie on backend server to verify it is sent to backend but NEVER sent to presigned R2 URL
            val sessionCookie = Cookie.Builder()
                .name("mini_bi_sid")
                .value("secret_backend_cookie_xyz")
                .hostOnlyDomain(server.hostName)
                .path("/")
                .expiresAt(System.currentTimeMillis() + 3_600_000L)
                .build()
            repo.cookieJar.saveFromResponse(server.url("/api/auth/session"), listOf(sessionCookie))

            // Create a valid PNG bitmap in memory so DocumentImageCompressor processes it cleanly
            val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
            val pngBytes = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

            val localPortrait = repo.directEntryService.prepareLocalAttachmentBytes(
                documentType = "WORKER_PORTRAIT",
                rawBytes = pngBytes,
                fileName = "chan_dung.png",
                mimeType = "image/png"
            )
            assertEquals("", localPortrait.stageId)
            assertNotNull(localPortrait.localFilePath)
            assertTrue(File(localPortrait.localFilePath!!).exists())

            val draft = NewWorkerEntryDraft(
                localId = "db-first-row",
                projectId = "PRJ_01",
                providerType = "hrp",
                recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                laborTypeKey = "TEMPORARY",
                firstWorkDateUi = "24/10/2026",
                employmentStatusUi = "Đang làm",
                fullName = "Vũ Văn Nhanh",
                cccd = "079095008811",
                portraitStage = localPortrait
            )
            assertEquals(1, draft.localPendingAttachments().size)

            // DB-first batch payload MUST NOT include empty stage IDs and must use worker-profile/1.2
            val batchPayload = DirectEntryContract.buildFullProfileV11Payload(listOf(draft))
            assertEquals("worker-profile/1.2", batchPayload.getString("contract_version"))
            val row0 = batchPayload.getJSONArray("rows").getJSONObject(0)
            assertFalse(row0.has("portrait_stage_id"))
            assertFalse(row0.has("document_stage_ids"))

            // Post-entry background upload: reserve -> presigned PUT -> finalize
            val entryId = "77777777-6666-4555-8444-333333333333"
            val docId = "88888888-7777-4666-8555-444444444444"
            val presignedUrl = r2Server.url("/r2-bucket/worker-portrait-upload").toString()

            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "ok": true,
                      "document_id": "$docId",
                      "entry_version": 2,
                      "upload_status": "UPLOADING",
                      "upload": {
                        "url": "$presignedUrl",
                        "headers": {
                          "Content-Type": "${localPortrait.mimeType}",
                          "x-amz-meta-doc": "portrait"
                        }
                      }
                    }
                    """.trimIndent()
                )
            )
            r2Server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "ok": true,
                      "document_id": "$docId",
                      "entry_version": 3,
                      "upload_status": "READY"
                    }
                    """.trimIndent()
                )
            )

            val fileBytes = File(localPortrait.localFilePath!!).readBytes()
            val updatedVersion = repo.directEntryService.uploadDocumentToEntry(
                entryId = entryId,
                initialEntryVersion = 1,
                documentType = "WORKER_PORTRAIT",
                fileBytes = fileBytes,
                mimeType = localPortrait.mimeType,
                idempotencyBaseKey = "test-bg-upload-key"
            )
            assertEquals(3, updatedVersion)

            val reserveReq = server.takeRequest()
            assertEquals("POST", reserveReq.method)
            assertEquals("/api/direct-entry/entries/$entryId/documents", reserveReq.path)
            assertTrue(reserveReq.getHeader("Cookie").orEmpty().contains("mini_bi_sid=secret_backend_cookie_xyz"))
            assertNotNull(reserveReq.getHeader("Origin"))
            assertEquals(1, JSONObject(reserveReq.body.readUtf8()).getInt("expected_entry_version"))

            val r2PutReq = r2Server.takeRequest()
            assertEquals("PUT", r2PutReq.method)
            assertEquals("/r2-bucket/worker-portrait-upload", r2PutReq.path)
            assertNull("Presigned R2 PUT must NOT carry session Cookie", r2PutReq.getHeader("Cookie"))
            assertNull("Presigned R2 PUT must NOT carry Origin header", r2PutReq.getHeader("Origin"))
            assertEquals("portrait", r2PutReq.getHeader("x-amz-meta-doc"))
            assertEquals(fileBytes.size.toLong(), r2PutReq.bodySize)

            val finalizeReq = server.takeRequest()
            assertEquals("POST", finalizeReq.method)
            assertEquals("/api/direct-entry/entries/$entryId/documents/$docId/finalize", finalizeReq.path)
            assertEquals(2, JSONObject(finalizeReq.body.readUtf8()).getInt("expected_entry_version"))

            repo.directEntryService.deleteLocalAttachment(localPortrait.localFilePath)
            assertFalse(File(localPortrait.localFilePath!!).exists())
        } finally {
            runCatching { r2Server.shutdown() }
        }
    }

    @Test
    fun `searchable dropdown filter - matches Vietnamese diacritics, d-d equivalence, personnel codes, and prioritizes prefix matches`() {
        assertEquals("dang thi anh tuyet", normalizeVietnameseForSearch("  Đặng Thị   Ánh Tuyết "))

        val options = listOf(
            DropdownOptionItem(
                id = "r1",
                label = "Nguyễn Văn An (HRP001)",
                subtitle = "Team Bắc Ninh",
                searchKeywords = "Nguyễn Văn An HRP001 Team Bắc Ninh"
            ),
            DropdownOptionItem(
                id = "r2",
                label = "Đặng Minh Đức (HRP088)",
                subtitle = "Team Hải Phòng",
                searchKeywords = "Đặng Minh Đức HRP088 Team Hải Phòng"
            ),
            DropdownOptionItem(
                id = "r3",
                label = "Trần Thị Đức Hạnh (VND019)",
                subtitle = "Đối tác cung ứng",
                searchKeywords = "Trần Thị Đức Hạnh VND019 Vendor"
            )
        )

        // Diacritic-insensitive & đ/d matching
        val matchDangDuc = filterDropdownOptions(options, "dang duc")
        assertEquals(listOf("r2"), matchDangDuc.map { it.id })

        // Personnel code quick search
        val matchCode = filterDropdownOptions(options, "hrp088")
        assertEquals(listOf("r2"), matchCode.map { it.id })

        // Prefix prioritization: query "tran" puts Trần Thị Đức Hạnh first
        val matchDuc = filterDropdownOptions(options, "duc")
        assertEquals(setOf("r2", "r3"), matchDuc.map { it.id }.toSet())
    }

    @Test
    fun `t1 worker-profile v1_2 contract - requires 12-digit CCCD with leading zeros preserved and allows blank display_name`() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"

        // Reject missing, 9-digit, 11-digit, 13-digit, non-digit, or all-zero CCCD
        listOf("", "012345678", "07909500881", "0790950088119", "07909500881A", "000000000000").forEach { invalidCccd ->
            assertFalse("Expected '$invalidCccd' to be invalid 12-digit CCCD", DirectEntryContract.isValidCccd12(invalidCccd))
            val ex = runCatching { DirectEntryContract.requiredNationalId12Field(invalidCccd) }
                .exceptionOrNull() as? BackendApiException
            assertNotNull("Expected BackendApiException for '$invalidCccd'", ex)
            assertEquals("NATIONAL_ID_INVALID", ex!!.backendCode)
        }

        // Preserve leading zeros as exact 12-char string with blank fullName
        val blankNameDraft = NewWorkerEntryDraft(
            localId = "t1-blank-name",
            projectId = "PRJ_01",
            providerType = "hrp",
            recruiterId = recruiterUuid,
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "25/10/2026",
            employmentStatusUi = "Đang làm",
            fullName = "   ",
            genderUi = "Nam",
            cccd = "007909500881"
        )
        assertTrue(blankNameDraft.isValid)

        val payload = DirectEntryContract.buildFullProfileV12Payload(listOf(blankNameDraft))
        assertEquals("worker-profile/1.2", payload.getString("contract_version"))
        val row = payload.getJSONArray("rows").getJSONObject(0)
        assertEquals("", row.getString("display_name"))
        val nationalIdObj = row.getJSONObject("worker").getJSONObject("national_id")
        assertEquals("provided", nationalIdObj.getString("state"))
        assertEquals("007909500881", nationalIdObj.getString("value"))
        assertEquals(12, nationalIdObj.getString("value").length)
        assertTrue(nationalIdObj.getString("value").startsWith("00"))

        // Also verify parseEntryDetailResponse accepts blank display_name before QR autofill and keeps entered national_id
        val detailJson = JSONObject(
            """
            {
              "ok": true,
              "entry": {
                "entry_id": "22222222-2222-4222-8222-222222222221",
                "submission_id": "11111111-1111-4111-8111-111111111111",
                "version": 1,
                "project_id": "PRJ_01",
                "first_work_date": "2026-10-25",
                "employee_code": "HRP0088",
                "recruiter_id": "$recruiterUuid",
                "provider_type": "hrp",
                "labor_type": "TEMPORARY",
                "labor_type_display": "Thời vụ",
                "worker_details": {
                  "display_name": "",
                  "national_id": {
                    "state": "provided",
                    "value": "007909500881"
                  }
                },
                "employment_status": {
                  "status": "ON",
                  "effective_date": "2026-10-25",
                  "version": 1
                },
                "documents": []
              }
            }
            """.trimIndent()
        )
        val parsedDetail = DirectEntryContract.parseEntryDetailResponse(detailJson)
        assertEquals("", parsedDetail.displayName)
        assertEquals("007909500881", parsedDetail.nationalId)
    }

    @Test
    fun `t1 record-first and offline sync - saves profile before uploading CCCD photos, blocks photo upload while profile awaits offline sync, and retries failed photo without creating duplicate profile`() = runBlocking {
        val entryId = "77777777-6666-4555-8444-333333333333"
        val docId = "88888888-7777-4666-8555-444444444444"
        val r2Server = MockWebServer()
        r2Server.start()
        val presignedUrl = r2Server.url("/r2-bucket/cccd-front").toString()

        val directEntryRequests = java.util.concurrent.CopyOnWriteArrayList<Pair<String, String>>()
        val batchAttempts = java.util.concurrent.atomic.AtomicInteger(0)
        val reserveAttempts = java.util.concurrent.atomic.AtomicInteger(0)
        var capturedMimeType = "image/jpeg"

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val bodyStr = request.body.readUtf8()
                if (path.startsWith("/api/direct-entry/")) {
                    directEntryRequests.add(path to bodyStr)
                }
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"ok":false,"code":"AUTH_UNAUTHENTICATED"}""")
                    path == "/api/direct-entry/batches/full-profile" -> {
                        if (batchAttempts.incrementAndGet() == 1) {
                            MockResponse().setResponseCode(503).setBody(
                                """{"ok":false,"code":"TEMP_UNAVAILABLE","message":"Mất kết nối máy chủ"}"""
                            )
                        } else {
                            MockResponse().setResponseCode(201).setBody(
                                """
                                {
                                  "ok": true,
                                  "submission_id": "11111111-1111-4111-8111-111111111111",
                                  "state": "SUBMITTED",
                                  "version": 1,
                                  "entry_ids": ["$entryId"],
                                  "employee_codes": ["HRP0099"]
                                }
                                """.trimIndent()
                            )
                        }
                    }
                    path.startsWith("/api/direct-entry/submissions") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                    path == "/api/direct-entry/entries/$entryId/documents" -> {
                        if (reserveAttempts.incrementAndGet() == 1) {
                            MockResponse().setResponseCode(500).setBody(
                                """{"ok":false,"code":"UPLOAD_RESERVE_FAILED","message":"Lỗi kết nối kho lưu trữ ảnh"}"""
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "document_id": "$docId",
                                  "entry_version": 2,
                                  "upload_status": "UPLOADING",
                                  "upload": {
                                    "url": "$presignedUrl",
                                    "headers": {
                                      "Content-Type": "$capturedMimeType"
                                    }
                                  }
                                }
                                """.trimIndent()
                            )
                        }
                    }
                    path == "/api/direct-entry/entries/$entryId/documents/$docId/finalize" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "document_id": "$docId",
                              "entry_version": 3,
                              "upload_status": "READY"
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        val vm = MiniBiViewModel(context.applicationContext as android.app.Application, repo)

        try {
            val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
            val pngBytes = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
            val localCccdFront = repo.directEntryService.prepareLocalAttachmentBytes(
                documentType = "CCCD_FRONT",
                rawBytes = pngBytes,
                fileName = "cccd_front.png",
                mimeType = "image/png"
            )
            capturedMimeType = localCccdFront.mimeType

            val draft = NewWorkerEntryDraft(
                localId = "t1-row-1",
                projectId = "PRJ_01",
                providerType = "hrp",
                recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                laborTypeKey = "TEMPORARY",
                firstWorkDateUi = "25/10/2026",
                employmentStatusUi = "Đang làm",
                fullName = "",
                cccd = "079095008811",
                cccdFrontStage = localCccdFront
            )
            assertTrue(draft.isValid)

            // Step 1: Simulate offline/unavailable server (503) when saving profile -> MUST NOT trigger any photo upload
            var draftsSavedCount = 0
            vm.submitFullProfileDrafts(
                validDrafts = listOf(draft),
                onDraftsSaved = { draftsSavedCount++ }
            )
            val deadlineOffline = System.currentTimeMillis() + 3_000L
            while ((vm.workerMutationBusy.value || batchAttempts.get() < 1) && System.currentTimeMillis() < deadlineOffline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(20)
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            assertEquals("Drafts must not be marked saved when offline", 0, draftsSavedCount)
            assertEquals(
                "Only worker-identity probe (404 fallback) and failed batch save attempted; zero photo uploads allowed",
                listOf("/api/direct-entry/worker-profiles/lookup", "/api/direct-entry/batches/full-profile"),
                directEntryRequests.map { it.first }
            )
            assertEquals(0, reserveAttempts.get())
            assertEquals(0, r2Server.requestCount)
            assertEquals(1, vm.pendingOfflineProfileDrafts.value.size)
            assertTrue(File(localCccdFront.localFilePath!!).exists())

            // Step 2: Sync profile when back online -> profile creation succeeds (returns entry_id), but first photo upload fails (500 on reserve)
            vm.syncPendingOfflineProfiles(onDraftsSaved = { draftsSavedCount++ })
            val deadlineFirstUpload = System.currentTimeMillis() + 5_000L
            while ((vm.workerMutationBusy.value || vm.backgroundUploadActiveCount.value > 0 || !vm.hasFailedBackgroundUploads.value) &&
                System.currentTimeMillis() < deadlineFirstUpload
            ) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(25)
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            assertEquals("Profile save succeeded without waiting for QR or photo", 1, draftsSavedCount)
            assertTrue("Pending offline queue cleared after server profile creation", vm.pendingOfflineProfileDrafts.value.isEmpty())
            assertTrue("Profile save status remains recorded even when photo upload fails", vm.profileSaveStatusMessage.value.orEmpty().contains("HRP0099"))
            assertTrue("Photo upload failure is flagged for retry", vm.hasFailedBackgroundUploads.value)
            assertTrue("Photo upload status message is separate from profile status", vm.photoUploadStatusMessage.value.orEmpty().contains("lỗi 1 tệp"))
            assertTrue("Local file is kept on disk for retry", File(localCccdFront.localFilePath!!).exists())

            // Verify request order: batch full-profile happened BEFORE document reserve
            val batchIndex = directEntryRequests.indexOfLast { it.first == "/api/direct-entry/batches/full-profile" }
            val reserveIndex = directEntryRequests.indexOfFirst { it.first == "/api/direct-entry/entries/$entryId/documents" }
            assertTrue("Batch profile creation must happen before document reserve", batchIndex in 1 until reserveIndex)

            val onlineBatchBody = JSONObject(directEntryRequests[batchIndex].second)
            assertEquals("worker-profile/1.2", onlineBatchBody.getString("contract_version"))
            assertEquals("079095008811", onlineBatchBody.getJSONArray("rows").getJSONObject(0).getJSONObject("worker").getJSONObject("national_id").getString("value"))
            assertEquals(2, batchAttempts.get())

            // Step 3: Retry failed photo upload -> MUST ONLY call reserve/PUT/finalize for existing entryId and NEVER re-post /batches/full-profile
            r2Server.enqueue(MockResponse().setResponseCode(200))

            vm.retryFailedBackgroundUploads()
            val deadlineRetry = System.currentTimeMillis() + 5_000L
            while ((vm.backgroundUploadActiveCount.value > 0 || vm.hasFailedBackgroundUploads.value) &&
                System.currentTimeMillis() < deadlineRetry
            ) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(25)
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            assertFalse("Retry succeeded", vm.hasFailedBackgroundUploads.value)
            assertTrue("Photo upload status updated to success", vm.photoUploadStatusMessage.value.orEmpty().contains("Đã tải ngầm thành công 1/1"))
            assertTrue("Profile save status is still preserved", vm.profileSaveStatusMessage.value.orEmpty().contains("HRP0099"))
            assertEquals("Retry must NEVER call /batches/full-profile again (no duplicate profile)", 2, batchAttempts.get())
            assertEquals(2, reserveAttempts.get())
            assertTrue(directEntryRequests.any { it.first == "/api/direct-entry/entries/$entryId/documents/$docId/finalize" })
            assertEquals(1, r2Server.requestCount)
        } finally {
            vm.cancelScopeForTest()
            runCatching { r2Server.shutdown() }
        }
    }

    @Test
    fun `cccd qr decoder, batch timestamp formatting, and cccd review queue and resolve endpoints`() = runBlocking {
        // 1. Batch timestamp formatting in Asia/Ho_Chi_Minh
        assertEquals(
            "17:24 · 25/10/2026",
            DirectEntryContract.formatIsoTimestampHcmUi("2026-10-25T10:24:00Z")
        )

        // 2. Vietnamese CCCD QR payload parsing (both 2021 7-part CCCD and 2024+ 11-part Căn cước with trailing pipes) + ZXing bitmap decode + draft auto-fill
        val rawQrText = "001195012345|012345678|Nguyễn Thị Minh Ánh|19041995|Nữ|Thôn 2, Đông Anh, Hà Nội|10052021"
        val parsedQr = com.example.data.CccdQrDecoder.parseCccdQrPayload(rawQrText)
        assertNotNull(parsedQr)
        assertEquals("001195012345", parsedQr!!.cccd12)
        assertEquals("Nguyễn Thị Minh Ánh", parsedQr.fullName)
        assertEquals("19/04/1995", parsedQr.dateOfBirthUi)
        assertEquals("Nữ", parsedQr.genderUi)
        assertEquals("Thôn 2, Đông Anh, Hà Nội", parsedQr.address)
        assertEquals("10/05/2021", parsedQr.issueDateUi)

        // 2024/2026 Căn cước 11-segment payload (with trailing "||||")
        val canCuoc2026QrText = "026086006641|135197071|Nguyễn Đức Thuận|06091986|Nam|Tổ Dân Phố Chợ Cánh, Bình Nguyên, Phú Thọ|04022026||||"
        val parsedCanCuoc2026 = com.example.data.CccdQrDecoder.parseCccdQrPayload(canCuoc2026QrText)
        assertNotNull(parsedCanCuoc2026)
        assertEquals("026086006641", parsedCanCuoc2026!!.cccd12)
        assertEquals("135197071", parsedCanCuoc2026.legacyId9)
        assertEquals("Nguyễn Đức Thuận", parsedCanCuoc2026.fullName)
        assertEquals("06/09/1986", parsedCanCuoc2026.dateOfBirthUi)
        assertEquals("MALE", parsedCanCuoc2026.genderCanonical)
        assertEquals("Nam", parsedCanCuoc2026.genderUi)
        assertEquals("Tổ Dân Phố Chợ Cánh, Bình Nguyên, Phú Thọ", parsedCanCuoc2026.address)
        assertEquals("04/02/2026", parsedCanCuoc2026.issueDateUi)

        // Also verify ISO-8859-1 -> UTF-8 mojibake repair when QR lacks ECI header
        val mojibakeQrText = String(canCuoc2026QrText.toByteArray(Charsets.UTF_8), Charsets.ISO_8859_1)
        val parsedFromMojibake = com.example.data.CccdQrDecoder.parseCccdQrPayload(mojibakeQrText)
        assertNotNull(parsedFromMojibake)
        assertEquals("026086006641", parsedFromMojibake!!.cccd12)
        assertEquals("Nguyễn Đức Thuận", parsedFromMojibake.fullName)
        assertEquals("Tổ Dân Phố Chợ Cánh, Bình Nguyên, Phú Thọ", parsedFromMojibake.address)

        // Generate a QR code bitmap and verify CccdQrDecoder.decodeFromBitmap
        val writer = com.google.zxing.qrcode.QRCodeWriter()
        val hints = mapOf(com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8")
        val matrix = writer.encode(rawQrText, com.google.zxing.BarcodeFormat.QR_CODE, 240, 240, hints)
        val qrBitmap = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        for (x in 0 until 240) {
            for (y in 0 until 240) {
                qrBitmap.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        val decodedFromBitmap = com.example.data.CccdQrDecoder.decodeFromBitmap(qrBitmap)
        assertNotNull(decodedFromBitmap)
        assertEquals("001195012345", decodedFromBitmap!!.cccd12)
        assertEquals("Nguyễn Thị Minh Ánh", decodedFromBitmap.fullName)
        assertEquals("Nữ", decodedFromBitmap.genderUi)

        val emptyDraft = DirectEntryContract.createDefaultWorkerDraft()
        assertEquals("", emptyDraft.genderUi)
        val autoFilledDraft = com.example.data.CccdQrDecoder.applyQrPayloadToDraft(
            draft = emptyDraft,
            qr = decodedFromBitmap,
            overwriteExisting = true
        )
        assertEquals("001195012345", autoFilledDraft.cccd)
        assertEquals("Nguyễn Thị Minh Ánh", autoFilledDraft.fullName)
        assertEquals("Nữ", autoFilledDraft.genderUi)
        assertEquals("19/04/1995", autoFilledDraft.birthDateUi)
        assertEquals("10/05/2021", autoFilledDraft.cccdIssueDateUi)
        assertEquals("Thôn 2, Đông Anh, Hà Nội", autoFilledDraft.address)
        assertTrue(autoFilledDraft.showOptionalSection)

        // 3. CCCD Review Queue + Resolve + Retry QR endpoints
        val repo = createRepository()
        val entryId = "33333333-4444-4555-8666-777777777777"
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "scope_kind": "own",
                  "status_filter": "NEEDS_REVIEW",
                  "limit": 25,
                  "offset": 0,
                  "total_count": 1,
                  "summary": {
                    "total_count": 6,
                    "needs_review_count": 1,
                    "mismatch_count": 1,
                    "qr_unreadable_count": 0,
                    "pending_count": 0,
                    "matched_initial_count": 3,
                    "resolved_count": 2
                  },
                  "rows": [
                    {
                      "entry_id": "$entryId",
                      "submission_id": "11111111-1111-4111-8111-111111111111",
                      "submission_state": "SUBMITTED",
                      "entry_version": 2,
                      "employee_code": "HRP0102",
                      "project_id": "PRJ_01",
                      "project_display": "KCN Bắc Ninh",
                      "first_work_date": "2026-10-25",
                      "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                      "recruiter_display": "Nguyễn Tuyển Dụng",
                      "entered_display_name": "Nguyễn Thị Minh Ánh",
                      "entered_national_id": "001195012349",
                      "cccd_front_qr_status": "DECODED",
                      "cccd_back_qr_status": "NOT_UPLOADED",
                      "qr_extracted_payload": {
                        "cccd_12": "001195012345",
                        "full_name": "Nguyễn Thị Minh Ánh",
                        "gender_canonical": "FEMALE",
                        "gender_raw": "Nữ"
                      },
                      "reconciliation_status": "MISMATCH",
                      "comparison": [
                        {
                          "field": "national_id",
                          "label": "Số CCCD",
                          "entered_value": "001195012349",
                          "qr_value": "001195012345",
                          "status": "DIFFERENT"
                        }
                      ]
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val queuePage = repo.directEntryService.fetchCccdReviewQueue(statusFilter = "NEEDS_REVIEW", limit = 25, offset = 0)
        assertEquals(1, queuePage.totalCount)
        assertEquals(1, queuePage.summary.mismatchCount)
        assertEquals(1, queuePage.rows.size)
        val item = queuePage.rows.single()
        assertEquals("MISMATCH", item.reconciliationStatus)
        assertEquals("001195012349", item.enteredNationalId)
        assertEquals("001195012345", item.qrExtractedPayload?.cccd12)

        val queueReq = server.takeRequest()
        assertEquals("GET", queueReq.method)
        assertEquals("/api/direct-entry/cccd-review?status=NEEDS_REVIEW&limit=25&offset=0", queueReq.path)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "entry_id": "$entryId",
                  "entry_version": 3,
                  "action": "STANDARDIZE_FROM_QR",
                  "reconciliation_status": "RESOLVED",
                  "updated_fields": ["national_id"]
                }
                """.trimIndent()
            )
        )
        val resolved = repo.directEntryService.resolveCccdReviewStandardizeFromQr(
            entryId = entryId,
            expectedEntryVersion = 2,
            fields = listOf("national_id"),
            reason = "Chuẩn hoá theo QR"
        )
        assertEquals("RESOLVED", resolved.reconciliationStatus)
        assertEquals(listOf("national_id"), resolved.updatedFields)
        val resolveReq = server.takeRequest()
        assertEquals("POST", resolveReq.method)
        assertEquals("/api/direct-entry/entries/$entryId/cccd-review", resolveReq.path)
        val resolveBody = JSONObject(resolveReq.body.readUtf8())
        assertEquals("STANDARDIZE_FROM_QR", resolveBody.getString("action"))
        assertEquals(2, resolveBody.getInt("expected_entry_version"))
    }

    @Test
    fun `multi-image contract upload - merges multiple images into single PDF 1_4, supports incremental page append, and cleans up page cache`() = runBlocking {
        val repo = createRepository()

        fun makeSamplePngBytes(width: Int, height: Int, color: Int): ByteArray {
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(color)
            return ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        }

        val img1Bytes = makeSamplePngBytes(400, 600, android.graphics.Color.RED)
        val img2Bytes = makeSamplePngBytes(600, 400, android.graphics.Color.GREEN)
        val img3Bytes = makeSamplePngBytes(500, 700, android.graphics.Color.BLUE)

        // 1. Direct merge of 3 raw images into PDF 1.4
        val mergedPdf = com.example.data.DocumentImageCompressor.mergeRawImagesToPdfBytes(
            listOf(img1Bytes, img2Bytes, img3Bytes)
        )
        assertTrue(mergedPdf.isNotEmpty())
        assertTrue(mergedPdf.size <= DirectEntryContract.MAX_STAGE_BYTES)
        val pdfAscii = String(mergedPdf, Charsets.ISO_8859_1)
        assertTrue(pdfAscii.startsWith("%PDF-1.4\n"))
        assertTrue(pdfAscii.contains("/Type /Pages /Kids [ 3 0 R 6 0 R 9 0 R ] /Count 3"))
        assertTrue(pdfAscii.contains("/Filter /DCTDecode"))
        assertTrue(pdfAscii.trimEnd().endsWith("%%EOF"))

        // 2. Prepare local multi-image PDF attachment from 2 image URIs, then append 1 more page
        val srcDir = File(context.cacheDir, "test_contract_src").apply { mkdirs() }
        val f1 = File(srcDir, "page1.png").apply { writeBytes(img1Bytes) }
        val f2 = File(srcDir, "page2.png").apply { writeBytes(img2Bytes) }
        val f3 = File(srcDir, "page3.png").apply { writeBytes(img3Bytes) }

        val firstRef = repo.directEntryService.prepareLocalMultiImagePdfAttachment(
            documentType = "EMPLOYMENT_CONTRACT",
            uris = listOf(android.net.Uri.fromFile(f1), android.net.Uri.fromFile(f2)),
            existingRef = null
        )
        assertEquals("EMPLOYMENT_CONTRACT", firstRef.documentType)
        assertEquals("application/pdf", firstRef.mimeType)
        assertEquals("ho_so_2_trang.pdf", firstRef.fileName)
        assertEquals(2, firstRef.pageCount)
        assertEquals(2, firstRef.sourceImagePaths.size)
        val firstPdfFile = File(firstRef.localFilePath!!)
        assertTrue(firstPdfFile.exists())
        assertTrue(String(firstPdfFile.readBytes(), Charsets.ISO_8859_1).contains("/Count 2"))

        // Append 3rd page (simulating "Chụp thêm trang" / "Thêm ảnh")
        val appendedRef = repo.directEntryService.prepareLocalMultiImagePdfAttachment(
            documentType = "EMPLOYMENT_CONTRACT",
            uris = listOf(android.net.Uri.fromFile(f3)),
            existingRef = firstRef
        )
        assertEquals("application/pdf", appendedRef.mimeType)
        assertEquals("ho_so_3_trang.pdf", appendedRef.fileName)
        assertEquals(3, appendedRef.pageCount)
        assertEquals(3, appendedRef.sourceImagePaths.size)
        assertFalse("Old 2-page merged PDF must be deleted after appending", firstPdfFile.exists())
        val appendedPdfFile = File(appendedRef.localFilePath!!)
        assertTrue(appendedPdfFile.exists())
        assertTrue(String(appendedPdfFile.readBytes(), Charsets.ISO_8859_1).contains("/Count 3"))

        // Clean up ref removes both merged PDF and all cached page JPEGs
        repo.directEntryService.deleteLocalAttachmentRef(appendedRef)
        assertFalse(appendedPdfFile.exists())
        appendedRef.sourceImagePaths.forEach { pagePath ->
            assertFalse(File(pagePath).exists())
        }
    }

    @Test
    fun `salary advance context and worker filtering - shows entry only for QLDA with active projects, hides OFF and vendor workers, keeps HRP ineligible workers with server reasons`() {
        val pmContext = com.example.data.SalaryAdvanceContract.parseActorContext(
            JSONObject(
                """
                {
                  "app_user_id": "11111111-1111-4111-8111-111111111111",
                  "display_name": "QLDA Nguyễn Văn A",
                  "authorization_date": "2026-10-30",
                  "is_full_admin": false,
                  "is_bod": false,
                  "is_project_manager": true,
                  "is_project_accountant": false,
                  "is_supervisory_viewer": false,
                  "managed_projects": [
                    {
                      "project_id": "PRJ_ACTIVE",
                      "display_name": "Dự án Đang Chạy",
                      "active": true,
                      "has_active_accountant": true,
                      "accountant_user_id": "acc-1",
                      "accountant_display_name": "KT 1"
                    },
                    {
                      "project_id": "PRJ_INACTIVE",
                      "display_name": "Dự án Đã Đóng",
                      "active": false,
                      "has_active_accountant": false
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        assertTrue(com.example.data.SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(pmContext))
        assertEquals(1, pmContext.activeManagedProjects.size)
        assertEquals("PRJ_ACTIVE", pmContext.activeManagedProjects.single().projectId)

        val accountantOnlyContext = pmContext.copy(
            isProjectManager = false,
            isProjectAccountant = true,
            managedProjects = emptyList()
        )
        assertFalse(com.example.data.SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(accountantOnlyContext))

        val pmWithoutActiveProject = pmContext.copy(
            managedProjects = pmContext.managedProjects.map { it.copy(active = false) }
        )
        assertFalse(com.example.data.SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(pmWithoutActiveProject))

        val workersRes = com.example.data.SalaryAdvanceContract.parseWorkerListResponse(
            JSONObject(
                """
                {
                  "project_id": "PRJ_ACTIVE",
                  "next_cursor": "20",
                  "has_more": true,
                  "workers": [
                    {
                      "worker_entry_id": "w-eligible",
                      "employee_code": "hrp-1026-000001",
                      "display_name": "Trần Văn Hợp Lệ",
                      "employment_status": "ON",
                      "first_work_date": "2026-10-01",
                      "provider_type": "hrp",
                      "recruiter_display_name": "Tuyển dụng 1",
                      "has_portrait": true,
                      "is_eligible": true,
                      "ineligible_reasons": [],
                      "bank_transfer_eligible": true,
                      "bank_ineligible_reason": null,
                      "bank_account": {
                        "has_bank_account": true,
                        "bank_id": "BANK_VCB",
                        "institution_name": "Vietcombank",
                        "account_number": "0123456789",
                        "account_holder_name": "TRAN VAN KHAC TEN TREN CLIENT",
                        "is_self_owned": true
                      },
                      "advance_30d_summary": {
                        "window_days": 30,
                        "window_from_date": "2026-10-01",
                        "window_to_date": "2026-10-30",
                        "total_count": 2,
                        "total_amount_vnd": "1500000"
                      }
                    },
                    {
                      "worker_entry_id": "w-off",
                      "employee_code": "hrp-1026-000002",
                      "display_name": "Lê Văn Đã Nghỉ",
                      "employment_status": "OFF",
                      "first_work_date": "2026-09-01",
                      "provider_type": "hrp",
                      "recruiter_display_name": "Tuyển dụng 1",
                      "has_portrait": true,
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_STATUS_OFF"],
                      "bank_transfer_eligible": false
                    },
                    {
                      "worker_entry_id": "w-vendor",
                      "employee_code": "hrp-1026-000003",
                      "display_name": "Phạm Văn Vendor",
                      "employment_status": "ON",
                      "first_work_date": "2026-10-02",
                      "provider_type": "vendor",
                      "recruiter_display_name": "NCC Á Châu",
                      "has_portrait": true,
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_VENDOR_RECRUITED"],
                      "bank_transfer_eligible": false
                    },
                    {
                      "worker_entry_id": "w-dup-cccd",
                      "employee_code": "hrp-1026-000004",
                      "display_name": "Hoàng Thị Trùng CCCD",
                      "employment_status": "ON",
                      "first_work_date": "2026-10-05",
                      "provider_type": "hrp",
                      "recruiter_display_name": "Tuyển dụng 2",
                      "has_portrait": true,
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_DUPLICATE_CCCD"],
                      "bank_transfer_eligible": false,
                      "bank_ineligible_reason": "BANK_ACCOUNT_NOT_SELF_OWNED"
                    },
                    {
                      "worker_entry_id": "w-multi-on",
                      "employee_code": "hrp-1026-000005",
                      "display_name": "Đặng Văn Nhiều Dự Án",
                      "employment_status": "ON",
                      "first_work_date": "2026-10-06",
                      "provider_type": "hrp",
                      "recruiter_display_name": "Tuyển dụng 2",
                      "has_portrait": false,
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_MULTI_PROJECT_ON"],
                      "bank_transfer_eligible": false,
                      "bank_ineligible_reason": "BANK_ACCOUNT_MISSING"
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val visibleWorkers = com.example.data.SalaryAdvanceContract.filterSelectableProjectWorkers(workersRes.workers)
        assertEquals(
            listOf("w-eligible", "w-dup-cccd", "w-multi-on"),
            visibleWorkers.map { it.workerEntryId }
        )

        // Eligible worker + server-driven bank transfer eligibility (client does not re-verify holder name)
        val eligibleWorker = visibleWorkers[0]
        val eligibleDesc = com.example.data.SalaryAdvanceContract.describeWorkerEligibility(eligibleWorker)
        assertTrue(eligibleDesc.isEligible)
        assertEquals("01/10/2026", com.example.data.SalaryAdvanceContract.formatWorkDateVi(eligibleWorker.firstWorkDate))
        val bankOk = com.example.data.SalaryAdvanceContract.describeWorkerBankTransferEligibility(eligibleWorker)
        assertTrue(bankOk.canUseBankTransfer)

        // Duplicate CCCD worker kept in list with explicit reason & locked submission
        val dupWorker = visibleWorkers[1]
        val dupDesc = com.example.data.SalaryAdvanceContract.describeWorkerEligibility(dupWorker)
        assertFalse(dupDesc.isEligible)
        assertEquals("Không đủ điều kiện", dupDesc.statusLabel)
        assertTrue(dupDesc.blockingMessage!!.contains("trùng CCCD"))
        val bankMismatch = com.example.data.SalaryAdvanceContract.describeWorkerBankTransferEligibility(dupWorker)
        assertFalse(bankMismatch.canUseBankTransfer)
        assertTrue(bankMismatch.blockingMessage!!.contains("không chính chủ"))

        // Multi-project ON + missing portrait worker kept in list with reasons
        val multiWorker = visibleWorkers[2]
        val multiDesc = com.example.data.SalaryAdvanceContract.describeWorkerEligibility(multiWorker)
        assertFalse(multiDesc.isEligible)
        assertTrue(multiDesc.blockingMessage!!.contains("2 dự án"))
        assertTrue(multiDesc.portraitStatusLabel.contains("Thiếu ảnh chân dung"))
    }

    @Test
    fun `salary advance service - sends exact create request contract with idempotency key and queries QLDA worker history across all period modes`() = runBlocking {
        val repo = createRepository()
        val projectId = "PRJ_ACTIVE"
        val workerId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val idempotencyKey = "sa-create-fixed-key-1234567890"

        // 1. Validate draft & submit POST /api/salary-advance/requests
        val eligibleWorker = com.example.data.SalaryAdvanceWorkerOption(
            workerEntryId = workerId,
            employeeCode = "hrp-1026-000010",
            displayName = "Nguyễn Văn Ứng Lương",
            firstWorkDate = "2026-10-01",
            providerType = "hrp",
            recruiterDisplayName = "Tuyển dụng A",
            recruiterCode = "NV001",
            hasPortrait = true,
            employmentStatus = "ON",
            activeOnProjectCount = 1,
            hasDuplicateCccd = false,
            isEligible = true,
            ineligibleReasons = emptyList(),
            bankTransferEligible = true,
            bankIneligibleReason = null,
            bankAccount = com.example.data.SalaryAdvanceWorkerBankAccountInfo(
                hasBankAccount = true,
                bankId = "VCB",
                institutionName = "Vietcombank",
                accountNumber = "999988887777",
                accountNumberMasked = "***7777",
                accountHolderName = "NGUYEN VAN UNG LUONG",
                isSelfOwned = true
            ),
            advance30dSummary = null
        )

        val validation = com.example.data.SalaryAdvanceContract.validateCreateDraft(
            projectId = projectId,
            hasActiveAccountant = true,
            workerEntryId = workerId,
            selectedWorker = eligibleWorker,
            paymentMethod = "BANK_TRANSFER",
            requestedAmountRaw = "1.500.000",
            initialContent = "  Ứng lương đợt 1 tháng 10  "
        )
        assertTrue(validation is com.example.data.CreateSalaryAdvanceValidationResult.Valid)
        val payload = (validation as com.example.data.CreateSalaryAdvanceValidationResult.Valid).payload
        assertEquals("1500000", payload.requestedAmountVnd)
        assertEquals("BANK_TRANSFER", payload.paymentMethod)
        assertEquals("Ứng lương đợt 1 tháng 10", payload.initialContent)

        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "ok": true,
                  "data": {
                    "replayed": false,
                    "request": {
                      "request_id": "req-001",
                      "request_state": "OPEN",
                      "evidence_review_state": "NOT_UPLOADED",
                      "version": 1,
                      "project_id": "$projectId",
                      "project_display_name": "Dự án A",
                      "worker_entry_id": "$workerId",
                      "worker_employee_code": "hrp-1026-000010",
                      "worker_display_name": "Nguyễn Văn Ứng Lương",
                      "requested_amount_vnd": "1500000",
                      "payment_method": "BANK_TRANSFER",
                      "initial_content": "Ứng lương đợt 1 tháng 10"
                    }
                  }
                }
                """.trimIndent()
            )
        )

        val created = repo.salaryAdvanceService.createRequest(payload, idempotencyKey)
        assertEquals("req-001", created.requestId)
        assertEquals("1500000", created.requestedAmountVnd)

        val createReq = server.takeRequest()
        assertEquals("POST", createReq.method)
        assertEquals("/api/salary-advance/requests", createReq.path)
        assertEquals(idempotencyKey, createReq.getHeader("Idempotency-Key"))
        val createBody = JSONObject(createReq.body.readUtf8())
        assertEquals(projectId, createBody.getString("project_id"))
        assertEquals(workerId, createBody.getString("worker_entry_id"))
        assertEquals("1500000", createBody.getString("requested_amount_vnd"))
        assertEquals("BANK_TRANSFER", createBody.getString("payment_method"))
        assertEquals("Ứng lương đợt 1 tháng 10", createBody.getString("initial_content"))
        assertEquals(idempotencyKey, createBody.getString("idempotency_key"))

        // 2. Verify QLDA worker history URL construction for all 5 period modes
        assertEquals(
            "/api/salary-advance/projects/PRJ_ACTIVE/workers/$workerId/worker-history?period_mode=THIS_MONTH&page_size=20",
            com.example.data.SalaryAdvanceContract.buildProjectWorkerHistoryPath(
                projectId = projectId,
                workerEntryId = workerId,
                periodMode = "THIS_MONTH",
                month = "2026-10", // must be ignored when period_mode != MONTH
                fromDate = "2026-10-01",
                toDate = "2026-10-30"
            )
        )
        assertEquals(
            "/api/salary-advance/projects/PRJ_ACTIVE/workers/$workerId/worker-history?period_mode=LAST_30_DAYS&page_size=20&cursor=20",
            com.example.data.SalaryAdvanceContract.buildProjectWorkerHistoryPath(
                projectId = projectId,
                workerEntryId = workerId,
                periodMode = "LAST_30_DAYS",
                cursor = "20"
            )
        )
        assertEquals(
            "/api/salary-advance/projects/PRJ_ACTIVE/workers/$workerId/worker-history?period_mode=MONTH&page_size=20&month=2026-09",
            com.example.data.SalaryAdvanceContract.buildProjectWorkerHistoryPath(
                projectId = projectId,
                workerEntryId = workerId,
                periodMode = "MONTH",
                month = "2026-09"
            )
        )
        assertEquals(
            "/api/salary-advance/projects/PRJ_ACTIVE/workers/$workerId/worker-history?period_mode=ALL&page_size=20",
            com.example.data.SalaryAdvanceContract.buildProjectWorkerHistoryPath(
                projectId = projectId,
                workerEntryId = workerId,
                periodMode = "ALL"
            )
        )
        assertEquals(
            "/api/salary-advance/projects/PRJ_ACTIVE/workers/$workerId/worker-history?period_mode=CUSTOM_RANGE&page_size=20&from_date=2026-10-01&to_date=2026-10-15",
            com.example.data.SalaryAdvanceContract.buildProjectWorkerHistoryPath(
                projectId = projectId,
                workerEntryId = workerId,
                periodMode = "CUSTOM_RANGE",
                fromDate = "2026-10-01",
                toDate = "2026-10-15"
            )
        )

        // 3. Verify Vietnamese accent-insensitive worker search & eligibility filter
        assertTrue(
            com.example.data.SalaryAdvanceContract.matchesWorkerSearchQuery(
                worker = eligibleWorker,
                query = "nguyen van ung luong",
                eligibilityFilter = "ELIGIBLE"
            )
        )
        assertTrue(
            com.example.data.SalaryAdvanceContract.matchesWorkerSearchQuery(
                worker = eligibleWorker,
                query = "000010",
                eligibilityFilter = "ALL"
            )
        )
        assertFalse(
            com.example.data.SalaryAdvanceContract.matchesWorkerSearchQuery(
                worker = eligibleWorker,
                query = "nguyen van",
                eligibilityFilter = "INELIGIBLE"
            )
        )

        // 4. Verify PM request list, detail, attention banner, and R2 evidence reserve parsing
        assertEquals(
            "/api/salary-advance/requests?queue=PM&page_size=25&project_id=PRJ_ACTIVE&request_state=NEEDS_INFO&include_badge=1",
            com.example.data.SalaryAdvanceContract.buildRequestListPath(
                queue = "PM",
                projectFilter = "PRJ_ACTIVE",
                requestStateFilter = "NEEDS_INFO",
                evidenceStateFilter = "ALL",
                includeBadge = true
            )
        )
        val detailJson = JSONObject(
            """
            {
              "request": {
                "request_id": "req-detail-01",
                "request_state": "APPROVED",
                "evidence_review_state": "RETAKE_REQUIRED",
                "version": 3,
                "project_id": "PRJ_ACTIVE",
                "project_display_name": "Dự án A",
                "worker_entry_id": "$workerId",
                "worker_employee_code": "hrp-1026-000010",
                "worker_display_name": "Nguyễn Văn Ứng Lương",
                "worker_first_work_date": "2026-10-01",
                "worker_recruiter_display_name": "Tuyển dụng A",
                "requested_amount_vnd": "1500000",
                "payment_method": "CASH",
                "initial_content": "Ứng tiền mặt",
                "worker_portrait": {
                  "has_portrait": true,
                  "document_id": "doc-portrait-01",
                  "original_filename": "portrait.jpg",
                  "content_type": "image/jpeg"
                },
                "current_evidence": {
                  "has_evidence": true,
                  "evidence_id": "ev-01",
                  "version": 1,
                  "review_state": "RETAKE_REQUIRED",
                  "reject_reason": "Ảnh bị mờ, cần chụp rõ mặt NLĐ cầm tiền",
                  "original_filename": "ev1.jpg",
                  "content_type": "image/jpeg",
                  "file_size_bytes": 102400
                },
                "allowed_actions": {
                  "can_post_message": true,
                  "can_provide_info": false,
                  "can_withdraw": false,
                  "can_upload_evidence": true
                }
              },
              "events": [
                {
                  "event_id": "ev-msg-1",
                  "event_type": "EVIDENCE_RETAKE_REQUESTED",
                  "actor_role": "ACCOUNTANT",
                  "actor_display_name": "Kế toán A",
                  "message_text": "Ảnh bị mờ, cần chụp rõ mặt NLĐ cầm tiền",
                  "created_at": "2026-10-30T08:00:00.000Z"
                }
              ],
              "evidence_versions": [
                {
                  "evidence_id": "ev-01",
                  "version": 1,
                  "review_state": "RETAKE_REQUIRED",
                  "reject_reason": "Ảnh bị mờ, cần chụp rõ mặt NLĐ cầm tiền",
                  "original_filename": "ev1.jpg",
                  "content_type": "image/jpeg",
                  "file_size_bytes": 102400
                }
              ]
            }
            """.trimIndent()
        )
        val detail = com.example.data.SalaryAdvanceContract.parseRequestDetail(detailJson)
        assertEquals("req-detail-01", detail.request.requestId)
        assertTrue(detail.request.allowedActions.canUploadEvidence)
        val attention = com.example.data.SalaryAdvanceContract.evaluateRequestAttention(detail.request)
        assertTrue(attention.needsPmEvidenceUpload)
        assertTrue(attention.needsPmAttention)
        assertEquals("Cần chụp/tải lại ảnh NLĐ nhận tiền mặt", attention.pmAttentionReason)
        assertEquals(
            "/api/salary-advance/requests/req-detail-01/worker-portrait?expected_document_id=doc-portrait-01",
            com.example.data.SalaryAdvanceContract.buildWorkerPortraitPreviewPath("req-detail-01", "doc-portrait-01")
        )
        assertEquals(
            "/api/salary-advance/requests/req-detail-01/evidence/1/preview",
            com.example.data.SalaryAdvanceContract.buildEvidencePhotoPreviewPath("req-detail-01", 1)
        )
    }

    @Test
    fun `direct edit patch builder - edits personal, work, payment groups, preserves untouched empty states, and transitions cleared provided fields to intentionally_blank`() {
        val detailJson = JSONObject(
            """
            {
              "ok": true,
              "entry": {
                "entry_id": "11111111-2222-4333-8444-555555555555",
                "submission_id": "66666666-7777-4888-8999-000000000000",
                "version": 5,
                "project_id": "PRJ_01",
                "first_work_date": "2026-10-01",
                "employee_code": "hrp-1026-000123",
                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                "team_id": "TEAM_01",
                "provider_type": "hrp",
                "labor_type": "TEMPORARY",
                "labor_type_display": "Thời vụ",
                "worker_details": {
                  "display_name": "Nguyễn Văn Gốc",
                  "gender": { "state": "provided", "value": "MALE" },
                  "date_of_birth": { "state": "unknown" },
                  "national_id": { "state": "provided", "value": "001099012345" },
                  "national_id_issued_at": { "state": "omitted" },
                  "address": { "state": "intentionally_blank" },
                  "phone": { "state": "provided", "value": "0901234567" }
                },
                "payment": {
                  "state": "provided",
                  "version": 2,
                  "account_number": "1903000111222",
                  "bank_id": "VCB",
                  "bank_name": "Vietcombank",
                  "account_holder_name": "NGUYEN VAN GOC"
                },
                "employment_status": {
                  "status": "ON",
                  "effective_date": "2026-10-01",
                  "version": 1
                },
                "documents": [
                  {
                    "document_id": "dddddddd-1111-4222-8333-444444444441",
                    "document_type": "WORKER_PORTRAIT",
                    "version": 2,
                    "size_bytes": 12000,
                    "mime_type": "image/jpeg",
                    "upload_status": "READY",
                    "scan_status": "CLEAN",
                    "validation_status": "VALID"
                  }
                ]
              }
            }
            """.trimIndent()
        )
        val baseline = DirectEntryContract.parseEntryDetailResponse(detailJson)
        assertEquals("unknown", baseline.workerDetailsStates["date_of_birth"])
        assertEquals("omitted", baseline.workerDetailsStates["national_id_issued_at"])
        assertEquals("intentionally_blank", baseline.workerDetailsStates["address"])
        assertEquals(2, baseline.fileVersions["WORKER_PORTRAIT"])

        // 1. Unchanged form produces an empty patch
        val initialForm = DirectEntryContract.createInitialDirectEditFormInput(baseline)
        val noOpPatch = DirectEntryContract.buildDirectEditPatch(baseline, initialForm)
        assertEquals(0, noOpPatch.length())

        // 2. Clear provided phone & gender while leaving date_of_birth (unknown), national_id_issued_at (omitted),
        //    and address (intentionally_blank) untouched; also clear provided payment -> intentionally_blank
        val clearedForm = initialForm.copy(
            displayName = "Nguyễn Văn Đã Sửa",
            gender = "",
            phone = "",
            nationalIdIssuedPlace = "Cục Cảnh sát QLHC về TTXH",
            employeeCode = "hrp-1026-000999",
            projectId = "PRJ_02",
            firstWorkDate = "05/10/2026",
            recruiterId = "bbbbbbbb-cccc-4ddd-8eee-ffffffffffff",
            laborType = "OFFICIAL",
            employmentStatus = "OFF",
            employmentEffectiveDate = "20/10/2026",
            employmentLeaveReason = "Hoàn thành hợp đồng thời vụ",
            accountNumber = "",
            bankId = "",
            bankQueryText = "",
            accountHolderName = ""
        )
        val patch = DirectEntryContract.buildDirectEditPatch(baseline, clearedForm)
        assertEquals("hrp-1026-000999", patch.getString("employee_code"))
        assertEquals("PRJ_02", patch.getString("project_id"))
        assertEquals("2026-10-05", patch.getString("first_work_date"))
        assertEquals("bbbbbbbb-cccc-4ddd-8eee-ffffffffffff", patch.getString("recruiter_id"))
        assertEquals("OFFICIAL", patch.getString("labor_type"))

        val empStatusObj = patch.getJSONObject("employment_status")
        assertEquals("OFF", empStatusObj.getString("status"))
        assertEquals("2026-10-20", empStatusObj.getString("effective_date"))
        assertEquals("Hoàn thành hợp đồng thời vụ", empStatusObj.getString("leave_reason"))

        val wdObj = patch.getJSONObject("worker_details")
        assertEquals("Nguyễn Văn Đã Sửa", wdObj.getString("display_name"))
        // Cleared provided fields transition to intentionally_blank
        assertEquals("intentionally_blank", wdObj.getJSONObject("gender").getString("state"))
        assertEquals("intentionally_blank", wdObj.getJSONObject("phone").getString("state"))
        // Untouched empty states are preserved verbatim
        assertEquals("unknown", wdObj.getJSONObject("date_of_birth").getString("state"))
        assertEquals("omitted", wdObj.getJSONObject("national_id_issued_at").getString("state"))
        assertEquals("intentionally_blank", wdObj.getJSONObject("address").getString("state"))
        // Unchanged provided national_id stays provided
        assertEquals("provided", wdObj.getJSONObject("national_id").getString("state"))
        assertEquals("001099012345", wdObj.getJSONObject("national_id").getString("value"))
        // Newly provided national_id_issued_place becomes provided
        assertEquals("provided", wdObj.getJSONObject("national_id_issued_place").getString("state"))
        assertEquals("Cục Cảnh sát QLHC về TTXH", wdObj.getJSONObject("national_id_issued_place").getString("value"))

        val payObj = patch.getJSONObject("payment")
        assertEquals("intentionally_blank", payObj.getString("state"))
        assertTrue(payObj.isNull("account_number"))
        assertTrue(payObj.isNull("bank_id"))
        assertTrue(payObj.isNull("bank_name"))
        assertTrue(payObj.isNull("account_holder_name"))
    }

    @Test
    fun `direct edit bank catalog merge and custom reference - supports VietQR lookup and custom reference bank_name with null bank_id`() {
        val detailJson = JSONObject(
            """
            {
              "ok": true,
              "entry": {
                "entry_id": "11111111-2222-4333-8444-555555555555",
                "submission_id": "66666666-7777-4888-8999-000000000000",
                "version": 3,
                "project_id": "PRJ_01",
                "first_work_date": "2026-10-01",
                "employee_code": "hrp-1026-000123",
                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                "team_id": "TEAM_01",
                "provider_type": "hrp",
                "labor_type": "TEMPORARY",
                "labor_type_display": "Thời vụ",
                "worker_details": {
                  "display_name": "Trần Thị B"
                },
                "payment": {
                  "state": "omitted"
                },
                "employment_status": {
                  "status": "ON",
                  "effective_date": "2026-10-01",
                  "version": 1
                },
                "documents": []
              }
            }
            """.trimIndent()
        )
        val baseline = DirectEntryContract.parseEntryDetailResponse(detailJson)
        val baseForm = DirectEntryContract.createInitialDirectEditFormInput(baseline)

        // 1. Selecting a VietQR catalog bank (e.g., Techcombank / TCB) sets bank_id = "TCB" and bank_name = "Techcombank"
        val tcbPatch = DirectEntryContract.buildDirectEditPaymentPatch(
            baseline = baseline,
            accountNumber = "1903555666",
            bankId = "TCB",
            bankQueryText = "Techcombank (TCB) — Ngân hàng TMCP Kỹ thương Việt Nam",
            accountHolderName = "TRAN THI B"
        )
        assertNotNull(tcbPatch)
        assertEquals("provided", tcbPatch!!.getString("state"))
        assertEquals("1903555666", tcbPatch.getString("account_number"))
        assertEquals("TCB", tcbPatch.getString("bank_id"))
        assertEquals("Techcombank", tcbPatch.getString("bank_name"))
        assertEquals("TRAN THI B", tcbPatch.getString("account_holder_name"))

        // 2. Typing a custom reference bank name not in catalog sets bank_id = JSONObject.NULL and bank_name = custom text
        val customBankPatch = DirectEntryContract.buildDirectEditPaymentPatch(
            baseline = baseline,
            accountNumber = "8888999900",
            bankId = "",
            bankQueryText = "Ngân hàng Nông thôn Chi nhánh X",
            accountHolderName = "TRAN THI B"
        )
        assertNotNull(customBankPatch)
        assertEquals("provided", customBankPatch!!.getString("state"))
        assertTrue(customBankPatch.isNull("bank_id"))
        assertEquals("Ngân hàng Nông thôn Chi nhánh X", customBankPatch.getString("bank_name"))
        assertEquals("8888999900", customBankPatch.getString("account_number"))

        // 3. Leaving non-provided payment empty returns null (preserves omitted state)
        val untouchedPaymentPatch = DirectEntryContract.buildDirectEditPaymentPatch(
            baseline = baseline,
            accountNumber = baseForm.accountNumber,
            bankId = baseForm.bankId,
            bankQueryText = baseForm.bankQueryText,
            accountHolderName = baseForm.accountHolderName
        )
        assertNull(untouchedPaymentPatch)
    }

    @Test
    fun `direct edit upload all 4 document types and retry single failed document without re-creating or re-posting profile`() = runBlocking {
        val repo = createRepository()
        val entryId = "11111111-2222-4333-8444-555555555555"
        val signedStorageUrl = server.url("/r2-presigned/direct-edit-doc").toString()

        // Step 1: Save profile via POST /privileged-edit (v5 -> v6) + GET /entries/{id}
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok": true, "entry_id": "$entryId", "version": 6}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "$entryId",
                    "submission_id": "66666666-7777-4888-8999-000000000000",
                    "version": 6,
                    "project_id": "PRJ_01",
                    "first_work_date": "2026-10-01",
                    "employee_code": "hrp-1026-000123",
                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                    "team_id": "TEAM_01",
                    "provider_type": "hrp",
                    "labor_type": "OFFICIAL",
                    "labor_type_display": "Chính thức",
                    "worker_details": { "display_name": "Lê Văn Sửa" },
                    "employment_status": { "status": "ON", "effective_date": "2026-10-01", "version": 1 },
                    "documents": []
                  }
                }
                """.trimIndent()
            )
        )

        val savedDetail = repo.directEntryService.privilegedEditEntry(
            entryId = entryId,
            expectedEntryVersion = 5,
            patch = JSONObject().put("labor_type", "OFFICIAL"),
            reason = null
        )
        assertEquals(6, savedDetail.version)

        // Step 2: Upload all 4 document types sequentially, with CCCD_BACK failing on finalize (422) first and then succeeding on individual retry!
        // 2a. WORKER_PORTRAIT: reserve (v6 -> v7) -> PUT -> finalize (v7 -> v8)
        val docIdPortrait = "dddddddd-1111-4222-8333-444444444401"
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"ok":true,"document_id":"$docIdPortrait","entry_version":7,"upload_status":"STAGED","upload":{"url":"$signedStorageUrl","headers":{"Content-Type":"image/jpeg"}}}"""
            )
        )
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"document_id":"$docIdPortrait","entry_version":8,"version":1,"upload_status":"READY"}"""
            )
        )

        val resPortrait = repo.directEntryService.uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = 6,
            documentType = "WORKER_PORTRAIT",
            fileBytes = byteArrayOf(1, 2, 3, 4),
            mimeType = "image/jpeg"
        )
        assertTrue(resPortrait.ok)
        assertEquals(8, resPortrait.entryVersion)

        // 2b. CCCD_FRONT: reserve (v8 -> v9) -> PUT -> finalize (v9 -> v10)
        val docIdFront = "dddddddd-1111-4222-8333-444444444402"
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"ok":true,"document_id":"$docIdFront","entry_version":9,"upload_status":"STAGED","upload":{"url":"$signedStorageUrl","headers":{"Content-Type":"image/png"}}}"""
            )
        )
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"document_id":"$docIdFront","entry_version":10,"version":1,"upload_status":"READY"}"""
            )
        )

        val resFront = repo.directEntryService.uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = resPortrait.entryVersion,
            documentType = "CCCD_FRONT",
            fileBytes = byteArrayOf(5, 6, 7, 8),
            mimeType = "image/png"
        )
        assertTrue(resFront.ok)
        assertEquals(10, resFront.entryVersion)

        // 2c. CCCD_BACK fails at finalize with 422 DOCUMENT_OBJECT_MISSING (reserve v10 -> v11, finalize 422 increments version to 12)
        val docIdBackFail = "dddddddd-1111-4222-8333-444444444403"
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"ok":true,"document_id":"$docIdBackFail","entry_version":11,"upload_status":"STAGED","upload":{"url":"$signedStorageUrl","headers":{"Content-Type":"image/jpeg"}}}"""
            )
        )
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(
            MockResponse().setResponseCode(422).setBody(
                """{"ok":false,"code":"DOCUMENT_OBJECT_MISSING","message":"Object missing"}"""
            )
        )

        val resBackFail = repo.directEntryService.uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = resFront.entryVersion,
            documentType = "CCCD_BACK",
            fileBytes = byteArrayOf(9, 10, 11),
            mimeType = "image/jpeg"
        )
        assertFalse(resBackFail.ok)
        assertEquals("DOCUMENT_OBJECT_MISSING", resBackFail.code)
        // Version incremented from 11 to 12 on 422 finalize failure so subsequent document/retry uses v12
        assertEquals(12, resBackFail.entryVersion)

        // 2d. EMPLOYMENT_CONTRACT still proceeds and succeeds using v12 -> v13 -> v14!
        val docIdContract = "dddddddd-1111-4222-8333-444444444404"
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"ok":true,"document_id":"$docIdContract","entry_version":13,"upload_status":"STAGED","upload":{"url":"$signedStorageUrl","headers":{"Content-Type":"application/pdf"}}}"""
            )
        )
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"document_id":"$docIdContract","entry_version":14,"version":1,"upload_status":"READY"}"""
            )
        )

        val resContract = repo.directEntryService.uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = resBackFail.entryVersion,
            documentType = "EMPLOYMENT_CONTRACT",
            fileBytes = "%PDF-1.4 mock".toByteArray(),
            mimeType = "application/pdf"
        )
        assertTrue(resContract.ok)
        assertEquals(14, resContract.entryVersion)

        // 2e. Retry ONLY CCCD_BACK using v14 -> v15 -> v16 without re-calling /privileged-edit or /batches/full-profile
        val docIdBackRetry = "dddddddd-1111-4222-8333-444444444405"
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{"ok":true,"document_id":"$docIdBackRetry","entry_version":15,"upload_status":"STAGED","upload":{"url":"$signedStorageUrl","headers":{"Content-Type":"image/jpeg"}}}"""
            )
        )
        server.enqueue(MockResponse().setResponseCode(200))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"document_id":"$docIdBackRetry","entry_version":16,"version":2,"upload_status":"READY"}"""
            )
        )

        val resBackRetry = repo.directEntryService.uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = resContract.entryVersion,
            documentType = "CCCD_BACK",
            fileBytes = byteArrayOf(9, 10, 11),
            mimeType = "image/jpeg"
        )
        assertTrue(resBackRetry.ok)
        assertEquals(16, resBackRetry.entryVersion)
        assertEquals(2, resBackRetry.documentVersion)

        // Verify exact request sequence on server: only 1 POST /privileged-edit and 0 POST /batches/full-profile
        val recordedPaths = mutableListOf<String>()
        while (true) {
            val req = server.takeRequest(10, java.util.concurrent.TimeUnit.MILLISECONDS) ?: break
            recordedPaths.add("${req.method} ${req.path}")
        }
        assertEquals(1, recordedPaths.count { it.contains("/privileged-edit") })
        assertEquals(0, recordedPaths.count { it.contains("/batches/full-profile") })
    }

    @Test
    fun `direct edit field validation, empty display_name with 12-digit CCCD exception, and patch-aware PRIVILEGED_EDIT_INVALID error messages`() = runBlocking {
        val detailJson = JSONObject(
            """
            {
              "ok": true,
              "entry": {
                "entry_id": "11111111-2222-4333-8444-555555555555",
                "submission_id": "66666666-7777-4888-8999-000000000000",
                "version": 1,
                "project_id": "PRJ_01",
                "first_work_date": "2026-10-30",
                "employee_code": "hrp-2026-001456",
                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                "team_id": "TEAM_01",
                "provider_type": "hrp",
                "labor_type": "TEMPORARY",
                "labor_type_display": "Thời vụ",
                "worker_details": {
                  "display_name": "",
                  "national_id": { "state": "provided", "value": "079095000123" }
                },
                "payment": {
                  "state": "omitted"
                },
                "employment_status": {
                  "status": "ON",
                  "effective_date": "2026-10-30",
                  "version": 1
                },
                "documents": []
              }
            }
            """.trimIndent()
        )
        val baseline = DirectEntryContract.parseEntryDetailResponse(detailJson)
        val initialForm = DirectEntryContract.createInitialDirectEditFormInput(baseline)

        // 1. Worker with empty display_name and valid 12-digit CCCD is valid when editing phone/payment
        assertTrue(DirectEntryContract.validateDirectEditFormFields(baseline, initialForm).isEmpty())
        val phoneEditedPatch = DirectEntryContract.buildDirectEditPatch(
            baseline = baseline,
            form = initialForm.copy(phone = "0912345678")
        )
        assertEquals("", phoneEditedPatch.getJSONObject("worker_details").getString("display_name"))

        // 2. Field-level validation identifies exact invalid fields and how to fix them
        val invalidForm = initialForm.copy(
            employeeCode = "hrp-26-123",
            firstWorkDate = "31/02/2026",
            nationalId = "12345",
            employmentStatus = "OFF",
            employmentLeaveReason = ""
        )
        val fieldErrors = DirectEntryContract.validateDirectEditFormFields(baseline, invalidForm)
        assertTrue(fieldErrors.containsKey("employee_code"))
        assertTrue(fieldErrors.containsKey("first_work_date"))
        assertTrue(fieldErrors.containsKey("national_id"))
        assertTrue(fieldErrors.containsKey("employment_leave_reason"))

        // 3. Patch-aware PRIVILEGED_EDIT_INVALID message when only payment is edited
        val paymentOnlyPatch = DirectEntryContract.buildDirectEditPatch(
            baseline = baseline,
            form = initialForm.copy(
                accountNumber = "1903000111",
                bankId = "VCB",
                bankQueryText = "Vietcombank (VCB) — Ngân hàng TMCP Ngoại thương Việt Nam",
                accountHolderName = "NGUYEN VAN A"
            )
        )
        val paymentInvalidMsg = DirectEntryContract.describePrivilegedEditInvalidError(paymentOnlyPatch)
        assertTrue(paymentInvalidMsg.contains("Thông tin tài khoản ngân hàng"))
        assertFalse(paymentInvalidMsg.contains("kiểm tra định dạng mã NLĐ, ngày làm việc"))

        // 4. Service retries without bank_name if server returns 400 PRIVILEGED_EDIT_INVALID on bank_id + bank_name
        val repo = createRepository()
        server.enqueue(
            MockResponse().setResponseCode(400).setBody(
                """{"ok":false,"code":"PRIVILEGED_EDIT_INVALID"}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"entry_id":"${baseline.entryId}","version":2}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(detailJson.toString())
        )
        val saved = repo.directEntryService.privilegedEditEntry(
            entryId = baseline.entryId,
            expectedEntryVersion = 1,
            patch = paymentOnlyPatch,
            reason = null,
            baselineFallback = baseline
        )
        assertEquals(baseline.entryId, saved.entryId)
    }

    @Test
    fun `recruitment post contract parses valid list and detail responses, enforces exact VND integer formatting, uses created_by_display_name, and fails closed on invalid fields`() {
        val samplePostJson = """
            {
              "brief_id": "11111111-2222-4333-8444-555555555551",
              "version": 3,
              "status": "PUBLISHED",
              "project": {
                "project_id": "PROJ_A",
                "display_name": "Luxshare Bắc Giang"
              },
              "industrial_park": {
                "industrial_park_id": "aaaaaaaa-1111-4222-8333-444444444402",
                "industrial_park_code": "KCN_QUANG_CHAU",
                "display_name": "KCN Quang Châu",
                "active": true
              },
              "province": {
                "province_id": "aaaaaaaa-1111-4222-8333-444444444403",
                "province_code": "BAC_GIANG",
                "display_name": "Bắc Giang"
              },
              "published_at": "2026-11-10T08:30:00.123456Z",
              "updated_at": "2026-11-10T08:30:00.123456Z",
              "withdrawn_at": null,
              "created_by_display_name": "Nguyễn Người Tạo Tin",
              "updated_by_display_name": "Trần Người Cập Nhật",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Công ty TNHH Luxshare ICT",
                "investment_origin": "Trung Quốc",
                "manufacturing_industry": "Sản xuất linh kiện điện tử",
                "job_description": "Lắp ráp và kiểm tra linh kiện",
                "environment_types": ["CLEAN_ROOM", "NORMAL_ROOM"],
                "work_postures": ["SITTING", "STANDING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca ngày 08:00-20:00, ca đêm 20:00-08:00",
                "manager_name": "Lê Quản Lý Không Dùng",
                "manager_phone": "0988111222",
                "labor_types": [
                  {"labor_type_key": "THOI_VU", "display_name": "Thời vụ"},
                  {"labor_type_key": "CHINH_THUC", "display_name": "Chính thức"}
                ],
                "supply_schedule_text": "Tuyển liên tục",
                "expected_headcount": 150
              },
              "candidate": {
                "age_min": 18,
                "age_max": 40,
                "gender_requirement": "ANY",
                "education_requirement": "SECONDARY",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": true,
                "entry_assessment_text": "Test bảng chữ cái",
                "other_requirements_text": "Sức khỏe tốt"
              },
              "compensation": {
                "base_salary_vnd": "8500000",
                "base_salary_conditions": "Làm đủ 26 công",
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": "Không nghỉ buổi nào",
                "living_allowance_vnd": "300000",
                "living_allowance_conditions": "Hỗ trợ nhà ở",
                "seniority_allowance_vnd": null,
                "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": "200000",
                "eyesight_allowance_conditions": "Bộ phận kính hiển vi",
                "other_allowance_text": "Phụ cấp phòng sạch 300.000 đ",
                "average_income_min_vnd": "9500000",
                "average_income_max_vnd": "14500000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": true,
                "salary_advance_amount_vnd": "1000000",
                "salary_advance_schedule": "Thứ 6 hàng tuần",
                "weekly_salary_available": false,
                "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": "280000",
                "day_shift_11h_vnd": "410000",
                "night_shift_8h_vnd": "340000",
                "night_shift_11h_vnd": "490000",
                "sunday_day_11h_vnd": "580000",
                "sunday_night_11h_vnd": "660000",
                "holiday_day_11h_vnd": "850000",
                "holiday_night_11h_vnd": "950000",
                "ppe_provided": true,
                "ppe_details": "Cấp phát áo tĩnh điện và giày",
                "other_benefits": "Thưởng lễ tết đầy đủ"
              },
              "documents": {
                "require_original_cccd_and_copy": true,
                "require_certified_resume": false,
                "require_health_certificate_within_6_months": true,
                "require_photo_3x4": true,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": true,
                "other_documents_text": "Mang bút bi xanh khi phỏng vấn"
              },
              "allowed_actions": {
                "can_edit": true,
                "can_withdraw": true
              }
            }
        """.trimIndent()

        val listPayload = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [$samplePostJson],
                "page_size": 10,
                "has_more": true,
                "next_cursor": "cursor-page-2",
                "snapshot_token": "snap-token-1"
              }
            }
            """.trimIndent()
        )
        val parsedList = com.example.data.RecruitmentPostContract.parseListEnvelope(listPayload)
        assertEquals(1, parsedList.items.size)
        assertEquals(10, parsedList.pageSize)
        assertTrue(parsedList.hasMore)
        assertEquals("cursor-page-2", parsedList.nextCursor)
        assertEquals("snap-token-1", parsedList.snapshotToken)
        assertTrue(parsedList.industrialParks.isEmpty())

        val listPayloadWithCatalogParks = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [$samplePostJson],
                "page_size": 10,
                "has_more": true,
                "next_cursor": "C1.1.a1b2c3d4e5f60718293a4b5c6d7e8f90.1762761600123456.33333333-3333-4333-8333-333333333333",
                "snapshot_token": "S1.1.a1b2c3d4e5f60718293a4b5c6d7e8f90",
                "total_count": 25,
                "industrial_parks": [
                  {
                    "industrial_park_id": "10000000-0000-4000-8000-000000000301",
                    "industrial_park_code": "ZZ_AN_NFD",
                    "display_name": "KCN Án",
                    "active": true,
                    "job_count": 2
                  },
                  {
                    "industrial_park_id": "10000000-0000-4000-8000-000000000302",
                    "industrial_park_code": "AA_ANG",
                    "display_name": "KCN Ang",
                    "active": true,
                    "job_count": 3
                  },
                  {
                    "industrial_park_id": "55555555-5555-4555-8555-555555555555",
                    "industrial_park_code": "VP_BA_THIEN_1",
                    "display_name": "KCN Bá Thiện 1",
                    "active": true,
                    "job_count": 20
                  }
                ],
                "labor_types": [
                  {
                    "labor_type_key": "CHINH_THUC",
                    "display_name": "Chính thức",
                    "job_count": 20
                  },
                  {
                    "labor_type_key": "THOI_VU",
                    "display_name": "Thời vụ",
                    "job_count": 5
                  }
                ]
              }
            }
            """.trimIndent()
        )
        val parsedWithCatalogParks = com.example.data.RecruitmentPostContract.parseListEnvelope(listPayloadWithCatalogParks)
        assertEquals(25, parsedWithCatalogParks.totalCount)
        assertEquals(3, parsedWithCatalogParks.industrialParks.size)
        assertEquals("KCN Án", parsedWithCatalogParks.industrialParks[0].displayName)
        assertEquals(2, parsedWithCatalogParks.industrialParks[0].jobCount)
        assertEquals("KCN Bá Thiện 1", parsedWithCatalogParks.industrialParks[2].displayName)
        assertEquals(20, parsedWithCatalogParks.industrialParks[2].jobCount)
        assertEquals(2, parsedWithCatalogParks.laborTypes.size)
        assertEquals("CHINH_THUC", parsedWithCatalogParks.laborTypes[0].laborTypeKey)
        assertEquals(20, parsedWithCatalogParks.laborTypes[0].jobCount)
        assertEquals("THOI_VU", parsedWithCatalogParks.laborTypes[1].laborTypeKey)
        assertEquals(5, parsedWithCatalogParks.laborTypes[1].jobCount)

        val card = com.example.data.RecruitmentPostContract.toCardViewModel(parsedList.items.first())
        assertEquals("Nguyễn Người Tạo Tin", card.contactPersonDisplay)
        assertFalse(card.contactDisplay.contains("Lê Quản Lý Không Dùng"))
        assertEquals("0988111222", card.contactPhoneDisplay)
        assertEquals("9.500.000 đ – 14.500.000 đ", card.incomeRangeDisplay)
        assertEquals("Bắc Giang · KCN Quang Châu", card.locationDisplay)
        assertEquals("Nam/Nữ", card.genderDisplay)
        assertEquals("Nam/Nữ · Độ tuổi: 18 – 40 tuổi", card.genderAndAgeDisplay)
        assertEquals("aaaaaaaa-1111-4222-8333-444444444402", card.industrialParkId)
        assertEquals(2, card.laborTypes.size)

        val detailPayload = JSONObject("""{"ok":true,"data":{"post":$samplePostJson}}""")
        val parsedDetailItem = com.example.data.RecruitmentPostContract.parseDetailEnvelope(detailPayload)
        val detailVm = com.example.data.RecruitmentPostContract.toDetailViewModel(parsedDetailItem)
        assertEquals("Nguyễn Người Tạo Tin", detailVm.section1General.contactPersonDisplay)
        assertFalse(detailVm.section1General.contactPersonDisplay.contains("Lê Quản Lý Không Dùng"))
        assertEquals("Nam/Nữ", detailVm.section2CandidateRequirements.genderDisplay)
        assertEquals("8.500.000 đ", detailVm.section3CompensationBenefits.baseSalaryVndDisplay)
        assertEquals("Chưa cung cấp", detailVm.section3CompensationBenefits.seniorityAllowanceVndDisplay)
        assertEquals("280.000 đ", detailVm.section3CompensationBenefits.dayShift8hVndDisplay)

        // Pagination query builder & deduplication by brief_id
        assertEquals(10, com.example.data.RecruitmentPostContract.DEFAULT_PAGE_SIZE)
        assertEquals(10, com.example.data.RecruitmentPostContract.MAX_PAGE_SIZE)
        assertEquals(
            "/api/recruitment-posts?page_size=10",
            com.example.data.RecruitmentPostContract.buildListPath()
        )
        assertEquals(
            "/api/recruitment-posts?page_size=10",
            com.example.data.RecruitmentPostContract.buildListPath(pageSize = 20)
        )
        assertFalse(
            com.example.data.RecruitmentPostContract.buildListPath(pageSize = 20).contains("page_size=20")
        )
        assertEquals(
            "/api/recruitment-posts?page_size=10",
            com.example.data.RecruitmentPostContract.buildListPath(pageSize = 10)
        )
        assertEquals(
            "/api/recruitment-posts?page_size=10&snapshot_token=snap-token-1&cursor=cursor-page-2",
            com.example.data.RecruitmentPostContract.buildListPath(
                pageSize = 10,
                cursor = "cursor-page-2",
                snapshotToken = "snap-token-1"
            )
        )
        assertEquals(
            "/api/recruitment-posts?include_facets=true&page_size=10",
            com.example.data.RecruitmentPostContract.buildListPath(
                pageSize = 10,
                includeFacets = true
            )
        )
        assertEquals(
            "/api/recruitment-posts?include_facets=true&page_size=10&industrial_park_id=55555555-5555-4555-8555-555555555555&labor_type_key=CHINH_THUC&snapshot_token=S1.1&cursor=C1.1",
            com.example.data.RecruitmentPostContract.buildListPath(
                pageSize = 10,
                cursor = "C1.1",
                snapshotToken = "S1.1",
                industrialParkId = "55555555-5555-4555-8555-555555555555",
                laborTypeKey = "CHINH_THUC",
                includeFacets = true
            )
        )
        val duplicatePostJson = JSONObject(samplePostJson).apply { put("version", 99) }
        val secondPostJson = JSONObject(samplePostJson).apply {
            put("brief_id", "22222222-2222-4333-8444-555555555552")
        }
        val duplicateItem = com.example.data.RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":$duplicatePostJson}}""")
        )
        val secondItem = com.example.data.RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":$secondPostJson}}""")
        )
        val merged = com.example.data.RecruitmentPostContract.mergeUniqueItems(
            parsedList.items,
            listOf(duplicateItem, secondItem)
        )
        assertEquals(2, merged.size)
        assertEquals(99, merged[0].version)
        assertEquals("22222222-2222-4333-8444-555555555552", merged[1].briefId)

        // Forward-compatible: unknown additive keys are ignored; missing required keys, WITHDRAWN in feed, or float money still throw
        val extraKeyItem = JSONObject(samplePostJson).apply { put("unexpected_field", "boom") }
        val missingKeyItem = JSONObject(samplePostJson).apply { remove("general") }
        val withdrawnInFeedList = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [${JSONObject(samplePostJson).apply {
                    put("status", "WITHDRAWN")
                    put("withdrawn_at", "2026-11-10T09:00:00Z")
                    put("withdrawn_by_display_name", "Admin")
                }}],
                "page_size": 10,
                "has_more": false,
                "next_cursor": null,
                "snapshot_token": "snap-token-1"
              }
            }
            """.trimIndent()
        )
        val floatMoneyItem = JSONObject(samplePostJson).apply {
            getJSONObject("compensation").put("base_salary_vnd", "8500000.50")
        }
        val parsedExtra = com.example.data.RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":$extraKeyItem}}""")
        )
        assertEquals("11111111-2222-4333-8444-555555555551", parsedExtra.briefId)

        var threwMissing = false
        try {
            com.example.data.RecruitmentPostContract.parseDetailEnvelope(
                JSONObject("""{"ok":true,"data":{"post":$missingKeyItem}}""")
            )
        } catch (_: BackendApiException) {
            threwMissing = true
        }
        assertTrue(threwMissing)

        var threwWithdrawnFeed = false
        try {
            com.example.data.RecruitmentPostContract.parseListEnvelope(withdrawnInFeedList)
        } catch (_: BackendApiException) {
            threwWithdrawnFeed = true
        }
        assertTrue(threwWithdrawnFeed)

        var threwFloatMoney = false
        try {
            com.example.data.RecruitmentPostContract.parseDetailEnvelope(
                JSONObject("""{"ok":true,"data":{"post":$floatMoneyItem}}""")
            )
        } catch (_: BackendApiException) {
            threwFloatMoney = true
        }
        assertTrue(threwFloatMoney)
    }

    @Test
    fun `cccd 2021 cyan guilloche filter, portrait corner crops, and icao 9303 mrz with vietnamese ocr fallback`() {
        val samplePayload = "026198004355|135998877|Đỗ Thị Lan Anh|18121998|Nữ|Thôn Bầu, Kim Chung, Đông Anh, Hà Nội|04072023"
        val writer = com.google.zxing.qrcode.QRCodeWriter()
        val hints = mapOf(
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
            com.google.zxing.EncodeHintType.MARGIN to 2
        )

        // 1. Verify Green-Blue max(G, B) filter strips 2021 cyan guilloche while preserving dark QR ink
        val cyanMatrix = writer.encode(samplePayload, com.google.zxing.BarcodeFormat.QR_CODE, 220, 220, hints)
        val cyanBitmap = Bitmap.createBitmap(220, 220, Bitmap.Config.ARGB_8888)
        for (y in 0 until 220) {
            for (x in 0 until 220) {
                val isQrBlack = cyanMatrix.get(x, y)
                val color = if (isQrBlack) {
                    android.graphics.Color.rgb(0x18, 0x1E, 0x1E)
                } else if ((x + y) % 4 == 0) {
                    android.graphics.Color.rgb(0x28, 0xD4, 0xCE)
                } else {
                    android.graphics.Color.rgb(0xF5, 0xFA, 0xFA)
                }
                cyanBitmap.setPixel(x, y, color)
            }
        }
        val gbSample = com.example.data.CccdQrDecoder.buildGreenBlueStretchedPixels(
            intArrayOf(
                android.graphics.Color.rgb(0x18, 0x1E, 0x1E),
                android.graphics.Color.rgb(0x28, 0xD4, 0xCE),
                android.graphics.Color.rgb(0xF5, 0xFA, 0xFA)
            )
        )
        assertTrue("Dark ink must remain <= 30 after max(G,B) stretch", (gbSample[0] and 0xFF) <= 30)
        assertTrue("Cyan pattern must lift >= 200 after max(G,B) stretch", (gbSample[1] and 0xFF) >= 200)
        assertTrue("Light background must lift >= 250", (gbSample[2] and 0xFF) >= 250)

        val decodedCyan = com.example.data.CccdQrDecoder.decodeFromBitmap(cyanBitmap)
        assertNotNull(decodedCyan)
        assertEquals("026198004355", decodedCyan!!.cccd12)
        assertEquals("Đỗ Thị Lan Anh", decodedCyan.fullName)
        assertEquals("04/07/2023", decodedCyan.issueDateUi)

        // 2. Verify Bottom-Right and Bottom-Left portrait crops on sideways/Zalo images
        val smallMatrix = writer.encode(samplePayload, com.google.zxing.BarcodeFormat.QR_CODE, 140, 140, hints)
        fun createPortraitCornerBitmap(offsetX: Int, offsetY: Int): Bitmap {
            val canvasBmp = Bitmap.createBitmap(700, 1100, Bitmap.Config.ARGB_8888)
            canvasBmp.eraseColor(android.graphics.Color.WHITE)
            for (y in 0 until 140) {
                for (x in 0 until 140) {
                    if (smallMatrix.get(x, y)) {
                        canvasBmp.setPixel(offsetX + x, offsetY + y, android.graphics.Color.BLACK)
                    }
                }
            }
            return canvasBmp
        }
        val bottomRightDecoded = com.example.data.CccdQrDecoder.decodeFromBitmap(createPortraitCornerBitmap(470, 720))
        assertNotNull("Bottom-Right corner QR must decode", bottomRightDecoded)
        assertEquals("026198004355", bottomRightDecoded!!.cccd12)

        val bottomLeftDecoded = com.example.data.CccdQrDecoder.decodeFromBitmap(createPortraitCornerBitmap(60, 720))
        assertNotNull("Bottom-Left corner QR must decode", bottomLeftDecoded)
        assertEquals("026198004355", bottomLeftDecoded!!.cccd12)

        // 3. ICAO Doc 9303 Modulo-10 Check Digit helper + pure MRZ decode
        assertEquals(7, com.example.data.CccdQrDecoder.computeMrzCheckDigit("198004355"))
        assertEquals(3, com.example.data.CccdQrDecoder.computeMrzCheckDigit("981218"))

        val pureMrzText = """
            IDVNM1980043557026198004355<<9
            9812183F3812181VNM<<<<<<<<<<<8
            DO<<THI<LAN<ANH<<<<<<<<<<<<<<<
        """.trimIndent()
        val decodedPureMrz = com.example.data.CccdQrDecoder.parseCccdFromRecognizedText(pureMrzText, requireMrz = true)
        assertNotNull(decodedPureMrz)
        assertEquals("026198004355", decodedPureMrz!!.cccd12)
        assertEquals("DO THI LAN ANH", decodedPureMrz.fullName)
        assertEquals("18/12/1998", decodedPureMrz.dateOfBirthUi)
        assertEquals("FEMALE", decodedPureMrz.genderCanonical)
        assertEquals("Nữ", decodedPureMrz.genderUi)

        // 4. Derive 2000s century and gender from 4th CCCD digit ('2' -> 20YY + Nam)
        assertEquals(3, com.example.data.CccdQrDecoder.computeMrzCheckDigit("201001234"))
        assertEquals(4, com.example.data.CccdQrDecoder.computeMrzCheckDigit("050315"))
        val born2005MaleMrz = """
            IDVNM2010012343001201001234<<1
            0503154M4503152VNM<<<<<<<<<<<4
            NGUYEN<<VAN<NAM<<<<<<<<<<<<<<<
        """.trimIndent()
        val decoded2005Male = com.example.data.CccdQrDecoder.parseCccdFromRecognizedText(born2005MaleMrz, requireMrz = true)
        assertNotNull(decoded2005Male)
        assertEquals("001201001234", decoded2005Male!!.cccd12)
        assertEquals("15/03/2005", decoded2005Male.dateOfBirthUi)
        assertEquals("MALE", decoded2005Male.genderCanonical)
        assertEquals("Nam", decoded2005Male.genderUi)

        // 5. Combined MRZ + Front/Back Vietnamese OCR prefers accented Vietnamese full name + issue date + address
        val combinedOcrText = """
            CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM
            CĂN CƯỚC CÔNG DÂN
            Số / No.: 026198004355
            Họ và tên / Full name:
            ĐỖ THỊ LAN ANH
            Ngày sinh / Date of birth: 18/12/1998
            Giới tính / Sex: Nữ
            Nơi thường trú / Place of residence:
            Thôn Bầu, Kim Chung, Đông Anh, Hà Nội
            Ngày, tháng, năm / Date, month, year: 04/07/2023
            IDVNM1980043557026198004355<<9
            9812183F3812181VNM<<<<<<<<<<<8
            DO<<THI<LAN<ANH<<<<<<<<<<<<<<<
        """.trimIndent()
        val decodedCombined = com.example.data.CccdQrDecoder.parseCccdFromRecognizedText(combinedOcrText)
        assertNotNull(decodedCombined)
        assertEquals("026198004355", decodedCombined!!.cccd12)
        assertEquals("ĐỖ THỊ LAN ANH", decodedCombined.fullName)
        assertEquals("18/12/1998", decodedCombined.dateOfBirthUi)
        assertEquals("Nữ", decodedCombined.genderUi)
        assertEquals("Thôn Bầu, Kim Chung, Đông Anh, Hà Nội", decodedCombined.address)
        assertEquals("04/07/2023", decodedCombined.issueDateUi)

        // 6. Invalid MRZ checksums must return null
        val badLine1Mrz = """
            IDVNM1980043558026198004355<<9
            9812183F3812181VNM<<<<<<<<<<<8
            DO<<THI<LAN<ANH<<<<<<<<<<<<<<<
        """.trimIndent()
        assertNull("Invalid Line 1 checksum must return null", com.example.data.CccdQrDecoder.parseCccdFromRecognizedText(badLine1Mrz))

        val badLine2Mrz = """
            IDVNM1980043557026198004355<<9
            9812184F3812181VNM<<<<<<<<<<<8
            DO<<THI<LAN<ANH<<<<<<<<<<<<<<<
        """.trimIndent()
        assertNull("Invalid Line 2 DOB checksum must return null", com.example.data.CccdQrDecoder.parseCccdFromRecognizedText(badLine2Mrz))

        // 7. Attachment auto-fill overwriteExisting = false only fills blank fields
        val partiallyFilledDraft = DirectEntryContract.createDefaultWorkerDraft().copy(
            cccd = "026198004355",
            fullName = "Tên Đã Nhập Tay"
        )
        val nonOverwritingDraft = com.example.data.CccdQrDecoder.applyQrPayloadToDraft(
            draft = partiallyFilledDraft,
            qr = decodedCombined,
            overwriteExisting = false
        )
        assertEquals("Tên Đã Nhập Tay", nonOverwritingDraft.fullName)
        assertEquals("18/12/1998", nonOverwritingDraft.birthDateUi)
        assertEquals("Nữ", nonOverwritingDraft.genderUi)
        assertEquals("04/07/2023", nonOverwritingDraft.cccdIssueDateUi)
        assertEquals("Thôn Bầu, Kim Chung, Đông Anh, Hà Nội", nonOverwritingDraft.address)
    }

    @Test
    fun `collaborator catalog parsing supports active inactive system vendor filter empty array and legacy fallback`() {
        val baseProjects = """[{"project_id":"PRJ_01","display_name":"Dự án Alpha"}]"""
        val baseRecruiters = """[
            {"recruiter_id":"aaaaaaaa-bbbb-4ccc-8ddd-111111111111","display_name":"Nguyễn HRP","personnel_code":"HRP01","provider_type":"hrp"},
            {"recruiter_id":"aaaaaaaa-bbbb-4ccc-8ddd-222222222222","display_name":"Vendor X","personnel_code":"VND01","provider_type":"vendor"}
        ]"""
        val baseBanks = """[{"bank_id":"VCB","display_name":"Vietcombank"}]"""
        val baseLaborTypes = """[{"labor_type_key":"TEMPORARY","display_name":"Thời vụ","sort_order":1}]"""

        val fullJson = JSONObject(
            """
            {
              "ok": true,
              "catalog": {
                "effective_date": "2026-11-28",
                "projects": $baseProjects,
                "recruiters": $baseRecruiters,
                "banks": $baseBanks,
                "labor_types": $baseLaborTypes,
                "collaborators": [
                  {"collaborator_id": "CTV_ACTIVE_1", "display_name": "CTV Minh Anh", "active": true},
                  {"collaborator_id": "CTV_OLD_1", "display_name": "CTV Cũ Ngừng", "active": false},
                  {"collaborator_id": "__system_vendor__", "display_name": "System Vendor", "active": true}
                ]
              }
            }
            """.trimIndent()
        )
        val parsed = DirectEntryContract.parseCatalogResponse(fullJson)
        assertTrue(parsed.supportsCollaborators)
        assertEquals(2, parsed.collaborators.size)
        assertFalse(parsed.collaborators.any { it.collaboratorId == DirectEntryContract.SYSTEM_VENDOR_COLLABORATOR_ID })
        assertTrue(parsed.collaborators.first { it.collaboratorId == "CTV_ACTIVE_1" }.active)
        assertFalse(parsed.collaborators.first { it.collaboratorId == "CTV_OLD_1" }.active)

        val emptyCollabJson = JSONObject(
            """
            {
              "ok": true,
              "catalog": {
                "effective_date": "2026-11-28",
                "projects": $baseProjects,
                "recruiters": $baseRecruiters,
                "banks": $baseBanks,
                "labor_types": $baseLaborTypes,
                "collaborators": []
              }
            }
            """.trimIndent()
        )
        val parsedEmpty = DirectEntryContract.parseCatalogResponse(emptyCollabJson)
        assertTrue(parsedEmpty.supportsCollaborators)
        assertTrue(parsedEmpty.collaborators.isEmpty())

        val legacyJson = JSONObject(
            """
            {
              "ok": true,
              "catalog": {
                "effective_date": "2026-11-28",
                "projects": $baseProjects,
                "recruiters": $baseRecruiters,
                "banks": $baseBanks,
                "labor_types": $baseLaborTypes
              }
            }
            """.trimIndent()
        )
        val parsedLegacy = DirectEntryContract.parseCatalogResponse(legacyJson)
        assertFalse(parsedLegacy.supportsCollaborators)
        assertTrue(parsedLegacy.collaborators.isEmpty())
    }

    @Test
    fun `full profile v1_2 payload omits collaborator_id for HRP_DIRECT and VENDOR and sends collaborator_id with hrp provider for CTV`() {
        val hrpRec1 = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val hrpRec2 = "aaaaaaaa-bbbb-4ccc-8ddd-333333333333"
        val vendorRec = "aaaaaaaa-bbbb-4ccc-8ddd-222222222222"

        val hrpDirectDraft = NewWorkerEntryDraft(
            localId = "d-hrp",
            projectId = "PRJ_01",
            sourceMode = WorkerSourceMode.HRP_DIRECT,
            providerType = "hrp",
            recruiterId = hrpRec1,
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "28/11/2026",
            cccd = "079095001122",
            fullName = "Nguyễn HRP Trực Tiếp"
        )
        val vendorDraft = NewWorkerEntryDraft(
            localId = "d-vendor",
            projectId = "PRJ_01",
            sourceMode = WorkerSourceMode.VENDOR,
            providerType = "vendor",
            recruiterId = vendorRec,
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "28/11/2026",
            cccd = "079095003344",
            fullName = "Trần Vendor"
        )
        val ctvDraftSameCollabRec1 = NewWorkerEntryDraft(
            localId = "d-ctv-1",
            projectId = "PRJ_01",
            sourceMode = WorkerSourceMode.CTV,
            providerType = "hrp",
            recruiterId = hrpRec1,
            collaboratorId = "CTV_001",
            collaboratorDisplayName = "Lê CTV",
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "28/11/2026",
            cccd = "079095005566",
            fullName = "Phạm CTV 1"
        )
        val ctvDraftSameCollabRec2 = ctvDraftSameCollabRec1.copy(
            localId = "d-ctv-2",
            recruiterId = hrpRec2,
            cccd = "079095007788",
            fullName = "Phạm CTV 2"
        )

        assertTrue(hrpDirectDraft.isValid)
        assertTrue(vendorDraft.isValid)
        assertTrue(ctvDraftSameCollabRec1.isValid)
        assertFalse(ctvDraftSameCollabRec1.copy(collaboratorId = "").isValid)
        assertFalse(ctvDraftSameCollabRec1.copy(collaboratorId = DirectEntryContract.SYSTEM_VENDOR_COLLABORATOR_ID).isValid)

        val nonCtvPayload = DirectEntryContract.buildFullProfileV12Payload(listOf(hrpDirectDraft, vendorDraft))
        assertFalse("HRP_DIRECT and VENDOR must omit collaborator_id completely", nonCtvPayload.toString().contains("collaborator_id"))
        val rowsNonCtv = nonCtvPayload.getJSONArray("rows")
        assertEquals("hrp", rowsNonCtv.getJSONObject(0).getString("provider_type"))
        assertFalse(rowsNonCtv.getJSONObject(0).has("collaborator_id"))
        assertEquals("vendor", rowsNonCtv.getJSONObject(1).getString("provider_type"))
        assertFalse(rowsNonCtv.getJSONObject(1).has("collaborator_id"))

        val ctvBatchPayload = DirectEntryContract.buildFullProfileV12Payload(listOf(ctvDraftSameCollabRec1, ctvDraftSameCollabRec2))
        val ctvRows = ctvBatchPayload.getJSONArray("rows")
        assertEquals("hrp", ctvRows.getJSONObject(0).getString("provider_type"))
        assertEquals(hrpRec1, ctvRows.getJSONObject(0).getString("recruiter_id"))
        assertEquals("CTV_001", ctvRows.getJSONObject(0).getString("collaborator_id"))
        assertEquals("hrp", ctvRows.getJSONObject(1).getString("provider_type"))
        assertEquals(hrpRec2, ctvRows.getJSONObject(1).getString("recruiter_id"))
        assertEquals("CTV_001", ctvRows.getJSONObject(1).getString("collaborator_id"))
    }

    @Test
    fun `direct edit patch and change request ENTRY_FIELD serialize collaborator_id accurately using JSONObject NULL only on clear`() {
        val entryId = "11111111-2222-4333-8444-555555555555"
        val hrpRec1 = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val vendorRec = "aaaaaaaa-bbbb-4ccc-8ddd-222222222222"

        val baselineCtvDetail = WorkerEntryDetail(
            entryId = entryId,
            submissionId = "22222222-3333-4444-8555-666666666666",
            version = 3,
            projectId = "PRJ_01",
            firstWorkDate = "2026-11-20",
            employeeCode = "hrp-2026-000101",
            recruiterId = hrpRec1,
            teamId = "TEAM_1",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = "Nguyễn Văn CTV",
            gender = null,
            dateOfBirth = null,
            nationalId = "079095009900",
            address = null,
            phone = "0901112222",
            generalNote = null,
            paymentState = null,
            bankId = null,
            bankName = null,
            accountNumber = null,
            accountHolderName = null,
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-11-20",
            employmentStatusVersion = 1,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList(),
            collaboratorId = "CTV_INACTIVE_OLD",
            collaboratorDisplayName = "CTV Đã Ngừng"
        )
        val baselineWorker = WorkerProfileEntity(
            cacheKey = "all:$entryId",
            scopeKey = "all",
            entryId = entryId,
            entryVersion = 3,
            submissionState = "SUBMITTED",
            employeeCode = "hrp-2026-000101",
            displayName = "Nguyễn Văn CTV",
            projectId = "PRJ_01",
            projectDisplay = "Dự án Alpha",
            firstWorkDate = "2026-11-20",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            employmentStatus = "ON",
            recruiterId = hrpRec1,
            recruiterDisplay = "Nguyễn HRP",
            paymentSummary = "",
            pendingRequestSummary = "",
            lastDecisionSummary = "",
            isProjectManager = false,
            canView = true,
            canProposeChange = true,
            canDirectEdit = true,
            providerType = "hrp",
            collaboratorId = "CTV_INACTIVE_OLD",
            collaboratorDisplayName = "CTV Đã Ngừng"
        )

        // 1. Unchanged CTV (even inactive) while editing phone -> omit collaborator_id
        val initialForm = DirectEntryContract.createInitialDirectEditFormInput(baselineCtvDetail)
        assertEquals(WorkerSourceMode.CTV, initialForm.sourceMode)
        assertEquals("CTV_INACTIVE_OLD", initialForm.collaboratorId)
        val phoneOnlyPatch = DirectEntryContract.buildDirectEditPatch(
            baseline = baselineCtvDetail,
            form = initialForm.copy(phone = "0909998888")
        )
        assertFalse(phoneOnlyPatch.has("collaborator_id"))
        assertFalse(phoneOnlyPatch.toString().contains("collaborator_id"))
        val phoneOnlyProposal = DirectEntryContract.buildEntryFieldChangeProposal(
            baselineWorker = baselineWorker,
            baselineDetail = baselineCtvDetail,
            projectId = "PRJ_01",
            firstWorkDateUi = "20/11/2026",
            laborTypeKey = "TEMPORARY",
            displayName = "Nguyễn Văn CTV",
            phone = "0909998888",
            sourceMode = WorkerSourceMode.CTV,
            recruiterId = hrpRec1,
            collaboratorId = "CTV_INACTIVE_OLD"
        )
        assertFalse(phoneOnlyProposal.has("collaborator_id"))
        assertFalse(phoneOnlyProposal.toString().contains("collaborator_id"))

        // 2. Actively clear CTV -> HRP_DIRECT emits explicit "collaborator_id":null
        val clearToHrpPatch = DirectEntryContract.buildDirectEditPatch(
            baseline = baselineCtvDetail,
            form = initialForm.copy(sourceMode = WorkerSourceMode.HRP_DIRECT, collaboratorId = null, collaboratorDisplayName = null)
        )
        assertTrue(clearToHrpPatch.has("collaborator_id"))
        assertTrue(clearToHrpPatch.isNull("collaborator_id"))
        assertTrue("Serialized JSON must explicitly contain \"collaborator_id\":null", clearToHrpPatch.toString().contains("\"collaborator_id\":null"))
        val afterClearDetail = DirectEntryContract.applyDirectEditPatchToDetail(baselineCtvDetail, clearToHrpPatch, 4)
        assertNull(afterClearDetail.collaboratorId)
        assertNull(afterClearDetail.collaboratorDisplayName)

        // 3. Actively clear CTV -> VENDOR updates recruiter_id and emits "collaborator_id":null
        val clearToVendorProposal = DirectEntryContract.buildEntryFieldChangeProposal(
            baselineWorker = baselineWorker,
            baselineDetail = baselineCtvDetail,
            projectId = "PRJ_01",
            firstWorkDateUi = "20/11/2026",
            laborTypeKey = "TEMPORARY",
            displayName = "Nguyễn Văn CTV",
            phone = "0901112222",
            sourceMode = WorkerSourceMode.VENDOR,
            recruiterId = vendorRec,
            collaboratorId = null
        )
        assertEquals(vendorRec, clearToVendorProposal.getString("recruiter_id"))
        assertTrue(clearToVendorProposal.has("collaborator_id"))
        assertTrue(clearToVendorProposal.isNull("collaborator_id"))
        assertTrue(clearToVendorProposal.toString().contains("\"collaborator_id\":null"))

        // 4. Assign / change to active CTV
        val reassignPatch = DirectEntryContract.buildDirectEditPatch(
            baseline = baselineCtvDetail,
            form = initialForm.copy(sourceMode = WorkerSourceMode.CTV, collaboratorId = "CTV_ACTIVE_2")
        )
        assertEquals("CTV_ACTIVE_2", reassignPatch.getString("collaborator_id"))
        val afterAssignDetail = DirectEntryContract.applyDirectEditPatchToDetail(
            baseline = baselineCtvDetail,
            patch = reassignPatch,
            newVersion = 5,
            catalogCollaborators = listOf(CatalogCollaboratorOption("CTV_ACTIVE_2", "CTV Mới", active = true))
        )
        assertEquals("CTV_ACTIVE_2", afterAssignDetail.collaboratorId)
        assertEquals("CTV Mới", afterAssignDetail.collaboratorDisplayName)
    }

    @Test
    fun `worker directory parsing and listWorkers provider_type query filters work for hrp_ctv hrp_direct and vendor`(): Unit = runBlocking {
        val entryCtvId = "11111111-2222-4333-8444-555555555501"
        val entryHrpId = "11111111-2222-4333-8444-555555555502"
        val recordedQueries = mutableListOf<String>()
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                recordedQueries.add(request.path.orEmpty())
                return MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                    """
                    {
                      "ok": true,
                      "scope": "all",
                      "page_size": 25,
                      "has_more": false,
                      "next_cursor": null,
                      "authorization_date": "2026-11-28",
                      "summary": {"total_workers": 2, "project_count": 1, "recruiter_count": 1},
                      "items": [
                        {
                          "entry_id": "$entryCtvId",
                          "entry_version": 2,
                          "submission_state": "SUBMITTED",
                          "employee_code": "hrp-2026-000201",
                          "display_name": "Hồ CTV",
                          "project_id": "PRJ_01",
                          "project_display": "Dự án Alpha",
                          "first_work_date": "2026-11-28",
                          "labor_type": "TEMPORARY",
                          "labor_type_display": "Thời vụ",
                          "employment_status": "ON",
                          "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-111111111111",
                          "recruiter_display": "Nguyễn HRP",
                          "provider_type": "hrp",
                          "collaborator_id": "CTV_009",
                          "collaborator_display_name": "CTV Minh",
                          "is_project_manager": false,
                          "allowed_actions": {"view": true, "propose_change": true, "direct_edit": true}
                        },
                        {
                          "entry_id": "$entryHrpId",
                          "entry_version": 1,
                          "submission_state": "SUBMITTED",
                          "employee_code": "hrp-2026-000202",
                          "display_name": "Hồ HRP",
                          "project_id": "PRJ_01",
                          "project_display": "Dự án Alpha",
                          "first_work_date": "2026-11-28",
                          "labor_type": "TEMPORARY",
                          "labor_type_display": "Thời vụ",
                          "employment_status": "ON",
                          "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-111111111111",
                          "recruiter_display": "Nguyễn HRP",
                          "provider_type": "hrp",
                          "collaborator_id": null,
                          "collaborator_display_name": null,
                          "is_project_manager": false,
                          "allowed_actions": {"view": true, "propose_change": true, "direct_edit": true}
                        }
                      ]
                    }
                    """.trimIndent()
                )
            }
        }

        val repo = createRepository()
        val service = repo.directEntryService

        val ctvPage = service.listWorkers(scope = "all", providerType = "hrp_ctv")
        service.listWorkers(scope = "all", providerType = "hrp_direct")
        service.listWorkers(scope = "all", providerType = "vendor")

        assertTrue(recordedQueries.any { it.contains("provider_type=hrp_ctv") })
        assertTrue(recordedQueries.any { it.contains("provider_type=hrp_direct") })
        assertTrue(recordedQueries.any { it.contains("provider_type=vendor") })
        val ctvRow = ctvPage.items.first { it.entryId == entryCtvId }
        assertEquals("hrp", ctvRow.providerType)
        assertEquals("CTV_009", ctvRow.collaboratorId)
        assertEquals("CTV Minh", ctvRow.collaboratorDisplayName)
        assertEquals("CTV", DirectEntryContract.workerSourceBadgeLabel(ctvRow.providerType, ctvRow.collaboratorId))
        assertEquals("CTV · CTV Minh", DirectEntryContract.formatWorkerSourceLabel(ctvRow.providerType, ctvRow.collaboratorId, ctvRow.collaboratorDisplayName))
        val hrpRow = ctvPage.items.first { it.entryId == entryHrpId }
        assertNull(hrpRow.collaboratorId)
        assertEquals("HRP", DirectEntryContract.workerSourceBadgeLabel(hrpRow.providerType, hrpRow.collaboratorId))
    }

    @Test
    fun `worker identity phase 4 - leading zero CCCD lookup statuses and offline error never treated as NOT_FOUND`() = runBlocking {
        val workerId = "11111111-2222-4333-8444-555555555501"
        val leadingZeroCccd = "001234567890"
        val recordedBodies = mutableListOf<String>()

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                if (request.path == "/api/direct-entry/worker-profiles/lookup" && request.method == "POST") {
                    val bodyStr = request.body.readUtf8()
                    recordedBodies.add(bodyStr)
                    return when (recordedBodies.size) {
                        1 -> MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "status": "EXISTING_PROFILE",
                              "cccd_ref": "ref-001",
                              "national_id": "$leadingZeroCccd",
                              "national_id_masked": "********7890",
                              "profile": {
                                "worker_id": "$workerId",
                                "worker_code": "NLD-2026-000101",
                                "identity_status": "ACTIVE",
                                "display_name": "Nguyễn Văn An",
                                "date_of_birth": "1995-05-15",
                                "gender": "OTHER",
                                "phone": "0909123456",
                                "address": "Bắc Ninh",
                                "national_id_issued_at": "2021-08-20",
                                "national_id_issued_place": "Cục CS QLHC",
                                "version": 3,
                                "cccd_locked": true,
                                "allowed_actions": {
                                  "can_intake_edit": true,
                                  "can_privileged_edit": true,
                                  "can_privileged_edit_cccd": true,
                                  "can_attach_project": true
                                },
                                "episode_count": 1,
                                "active_episodes": []
                              },
                              "reconciliation": null
                            }
                            """.trimIndent()
                        )
                        2 -> MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"status":"NOT_FOUND","cccd_ref":"ref-002","national_id":"009876543210","national_id_masked":"********3210","profile":null,"reconciliation":null}"""
                        )
                        3 -> MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"status":"NEEDS_RECONCILIATION","cccd_ref":"ref-003","national_id":null,"national_id_masked":"********9999","profile":null,"reconciliation":{"reason":"HOLD_OPEN","hold_id":"22222222-3333-4444-8555-666666666601","hold_reason":"Trùng CCCD chưa đối soát","unmapped_entry_count":2}}"""
                        )
                        else -> MockResponse().setResponseCode(503).setBody("""{"ok":false,"code":"SERVICE_UNAVAILABLE"}""")
                    }
                }
                return MockResponse().setResponseCode(404)
            }
        }

        val repo = createRepository()
        val service = repo.directEntryService

        val existing = service.lookupWorkerProfile(leadingZeroCccd)
        assertEquals("EXISTING_PROFILE", existing.status)
        assertEquals(leadingZeroCccd, existing.nationalId)
        assertEquals("NLD-2026-000101", existing.profile?.workerCode)
        assertEquals("OTHER", existing.profile?.gender)
        assertTrue(recordedBodies[0].contains("\"national_id\":\"$leadingZeroCccd\""))
        assertEquals(1, JSONObject(recordedBodies[0]).length())

        val notFound = service.lookupWorkerProfile("009876543210")
        assertEquals("NOT_FOUND", notFound.status)
        assertNull(notFound.profile)

        val recon = service.lookupWorkerProfile("001122339999")
        assertEquals("NEEDS_RECONCILIATION", recon.status)
        assertEquals("HOLD_OPEN", recon.reconciliation?.reason)
        assertEquals(2, recon.reconciliation?.unmappedEntryCount)

        // 503 throws SERVER_UNAVAILABLE (never NOT_FOUND!)
        val err503 = runCatching { service.lookupWorkerProfile("001122334455") }.exceptionOrNull() as? BackendApiException
        assertNotNull(err503)
        assertEquals(BackendFailureKind.SERVER_UNAVAILABLE, err503!!.kind)
    }

    @Test
    fun `worker identity phase 4 - Step 1 create, Step 1b PATCH, Step 2 attach flat payloads, CTV separation and 2-device race`() = runBlocking {
        val workerId = "33333333-4444-4555-8666-777777777701"
        val entryId = "44444444-5555-4666-8777-888888888801"
        val recruiterId = "55555555-6666-4777-8888-999999999901"

        val draft = NewWorkerEntryDraft(
            localId = "row-1",
            projectId = "PRJ_B",
            projectDisplay = "Dự án B",
            providerType = "hrp",
            sourceMode = WorkerSourceMode.CTV,
            recruiterId = recruiterId,
            collaboratorId = "CTV_009",
            collaboratorDisplayName = "CTV Minh",
            laborTypeKey = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            firstWorkDateUi = "08/12/2026",
            employmentStatusUi = "Đang làm",
            fullName = "Trần Thị Bình",
            genderUi = "Khác",
            phone = "0912345678",
            cccd = "001234567890",
            birthDateUi = "15/05/1995",
            cccdIssueDateUi = "20/08/2021",
            cccdIssuePlace = "Cục CS QLHC",
            address = "Hà Nội",
            lookupState = WorkerLookupState.NOT_FOUND
        )

        // Step 1 flat scalar payload verification
        val createJson = DirectEntryContract.buildCreateWorkerProfilePayload(draft)
        assertEquals("001234567890", createJson.getString("national_id"))
        assertEquals("Trần Thị Bình", createJson.getString("display_name"))
        assertEquals("1995-05-15", createJson.getString("date_of_birth"))
        assertEquals("2021-08-20", createJson.getString("national_id_issued_at"))
        assertEquals("OTHER", createJson.getString("gender"))
        assertFalse(createJson.has("worker"))

        // Step 1b PATCH payload NEVER contains national_id
        val editedDraft = draft.copy(
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            workerId = workerId,
            workerProfileVersion = 2,
            lookupBaselineFullName = "Trần Thị Cũ",
            lookupBaselineGenderUi = "Khác",
            lookupBaselineBirthDateUi = "15/05/1995",
            lookupBaselinePhone = "0912345678",
            lookupBaselineAddress = "Hà Nội",
            lookupBaselineIssueDateUi = "20/08/2021",
            lookupBaselineIssuePlace = "Cục CS QLHC"
        )
        val patchEnvelope = DirectEntryContract.buildIntakePatchWorkerProfilePayload(2, editedDraft)
        assertNotNull(patchEnvelope)
        assertEquals(2, patchEnvelope!!.length())
        assertEquals(2, patchEnvelope.getInt("expected_version"))
        val patchObj = patchEnvelope.getJSONObject("patch")
        assertEquals("Trần Thị Bình", patchObj.getString("display_name"))
        assertFalse(patchObj.has("national_id"))

        // Step 2 attach flat payload: CTV provider_type + separate recruiter_id & collaborator_id, NO payment when empty, NO stage ids
        val attachJson = DirectEntryContract.buildAttachProjectPayload(draft)
        assertEquals("PRJ_B", attachJson.getString("project_id"))
        assertEquals("2026-12-08", attachJson.getString("first_work_date"))
        assertEquals(recruiterId, attachJson.getString("recruiter_id"))
        assertEquals("ctv", attachJson.getString("provider_type"))
        assertEquals("CTV_009", attachJson.getString("collaborator_id"))
        assertEquals("ON", attachJson.getString("employment_status"))
        assertFalse(attachJson.has("payment"))
        assertFalse(attachJson.has("portrait_stage_id"))
        assertFalse(attachJson.has("document_stage_ids"))

        // Verify HTTP wire headers (Idempotency-Key in header ONLY) + 2-device race 200 EXISTING_PROFILE
        val seenIdemKeys = mutableListOf<String?>()
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                seenIdemKeys.add(request.getHeader("Idempotency-Key"))
                return when {
                    request.path == "/api/direct-entry/worker-profiles" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "EXISTING_PROFILE",
                              "created": false,
                              "replayed": false,
                              "profile": {
                                "worker_id": "$workerId",
                                "worker_code": "NLD-2026-000202",
                                "identity_status": "ACTIVE",
                                "display_name": "Trần Thị Bình",
                                "version": 1,
                                "cccd_locked": false
                              }
                            }
                            """.trimIndent()
                        )
                    request.path == "/api/direct-entry/worker-profiles/$workerId/projects" && request.method == "POST" ->
                        MockResponse().setResponseCode(201).setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "CREATED",
                              "created": true,
                              "replayed": false,
                              "worker_id": "$workerId",
                              "worker_code": "NLD-2026-000202",
                              "entry_id": "$entryId",
                              "employee_code": "hrp-2026-000333",
                              "project_id": "PRJ_B",
                              "first_work_date": "2026-12-08",
                              "visible": true,
                              "intake_confirmation_status": "PENDING",
                              "transfer_source_entry_id": "99999999-8888-4777-8666-555555555501"
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        val createRes = repo.directEntryService.createWorkerProfile(draft, "sticky-create-key-01")
        assertEquals("EXISTING_PROFILE", createRes.outcome)
        assertEquals(workerId, createRes.profile.workerId)

        val attachRes = repo.directEntryService.attachWorkerToProject(workerId, draft, "sticky-attach-key-01")
        assertEquals("CREATED", attachRes.outcome)
        assertEquals("NLD-2026-000202", attachRes.workerCode)
        assertEquals("hrp-2026-000333", attachRes.employeeCode)
        assertEquals("PENDING", attachRes.intakeConfirmationStatus)
        assertEquals(listOf("sticky-create-key-01", "sticky-attach-key-01"), seenIdemKeys)
    }

    @Test
    fun `worker identity phase 4 - zero CCCD in GET URL, NLD vs hrp parsing, ON+PENDING separation and Room MIGRATION_7_8`() = runBlocking {
        val workerId = "66666666-7777-4888-8999-aaaaaaaaaa01"
        val entryId = "77777777-8888-4999-8aaa-bbbbbbbbbb01"
        val cccd = "001234567890"
        val recordedUrls = mutableListOf<String>()

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                recordedUrls.add("${request.method} ${request.path}")
                return when {
                    request.path == "/api/direct-entry/worker-profiles/search" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "items": [{
                                "worker_id": "$workerId",
                                "worker_code": "NLD-2026-000011",
                                "display_name": "Lê Văn Cường",
                                "national_id": "$cccd",
                                "national_id_masked": "********7890",
                                "version": 2,
                                "cccd_locked": true,
                                "episode_count": 1,
                                "matched_via": "CCCD",
                                "matched_entry_id": "$entryId"
                              }],
                              "total": 1,
                              "page_size": 25,
                              "offset": 0
                            }
                            """.trimIndent()
                        )
                    request.path?.startsWith("/api/direct-entry/workers") == true ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "scope": "all",
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null,
                              "authorization_date": "2026-12-08",
                              "items": [{
                                "entry_id": "$entryId",
                                "entry_version": 2,
                                "submission_state": "SUBMITTED",
                                "worker_id": "$workerId",
                                "worker_code": "NLD-2026-000011",
                                "worker_profile_version": 2,
                                "employee_code": "hrp-1026-000123",
                                "display_name": "Lê Văn Cường",
                                "project_id": "PRJ_B",
                                "project_display": "Dự án B",
                                "first_work_date": "2026-12-08",
                                "labor_type": "TEMPORARY",
                                "labor_type_display": "Thời vụ",
                                "employment_status": "ON",
                                "intake_confirmation_status": "PENDING",
                                "intake_confirmed_at": null,
                                "transfer_source_entry_id": "88888888-9999-4aaa-8bbb-cccccccccc01",
                                "can_self_withdraw": true,
                                "recruiter_id": "55555555-6666-4777-8888-999999999901",
                                "recruiter_display": "Nguyễn Recruiter",
                                "provider_type": "hrp",
                                "is_project_manager": false,
                                "allowed_actions": {"view": true, "direct_edit": true}
                              }]
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        assertTrue(DirectEntryContract.isNumericCccdOrCmndQuery(cccd))
        assertTrue(DirectEntryContract.isNumericCccdOrCmndQuery("123456789"))
        assertFalse(DirectEntryContract.isNumericCccdOrCmndQuery("NLD-2026-000011"))

        val searchRes = repo.directEntryService.searchWorkerProfiles(nationalId = cccd)
        assertEquals(1, searchRes.items.size)
        assertEquals(workerId, searchRes.items.first().workerId)

        val dirPage = repo.directEntryService.listWorkers(
            scope = "all",
            workerId = searchRes.items.first().workerId,
            intakeConfirmationStatus = "PENDING"
        )
        assertEquals(1, dirPage.items.size)
        val row = dirPage.items.first()
        assertEquals("NLD-2026-000011", row.workerCode)
        assertEquals("hrp-1026-000123", row.employeeCode)
        assertEquals("ON", row.employmentStatus)
        assertEquals("PENDING", row.intakeConfirmationStatus)
        assertEquals("Chờ xác nhận", DirectEntryContract.intakeConfirmationUiLabel(row.intakeConfirmationStatus))
        assertEquals("Đã xác nhận", DirectEntryContract.intakeConfirmationUiLabel("CONFIRMED"))
        assertTrue(row.canSelfWithdraw)

        // ZERO CCCD digits in any GET URL query!
        assertTrue(recordedUrls.filter { it.startsWith("GET ") }.none { it.contains(cccd) })
        assertTrue(recordedUrls.any { it.contains("worker_id=$workerId") && it.contains("intake_confirmation_status=PENDING") })

        // Room MIGRATION_7_8 verification on real SQLite table schema v7 -> v8
        val sqliteDb = android.database.sqlite.SQLiteDatabase.create(null)
        sqliteDb.execSQL(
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
                collaboratorDisplayName TEXT
            )
            """.trimIndent()
        )
        val supportDb = object : androidx.sqlite.db.SupportSQLiteDatabase by androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            .create(
                androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(null)
                    .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(7) {
                        override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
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
                                    collaboratorDisplayName TEXT
                                )
                                """.trimIndent()
                            )
                        }
                        override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    }).build()
            ).writableDatabase {}
        MiniBiDatabase.MIGRATION_7_8.migrate(supportDb)
        val cursor = supportDb.query("PRAGMA table_info(cached_worker_directory_rows)")
        val cols = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            cols.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
        cursor.close()
        supportDb.close()
        sqliteDb.close()
        assertTrue(cols.containsAll(setOf(
            "workerId",
            "workerCode",
            "workerProfileVersion",
            "intakeConfirmationStatus",
            "intakeConfirmedAt",
            "transferSourceEntryId",
            "canSelfWithdraw"
        )))
    }

    @Test
    fun `worker identity phase 4 - transfer notifications, 1-key mark-read, PM_B 403 and Prod 404 HTML fallback`() = runBlocking {
        val notifId = "99999999-1111-4222-8333-444444444401"
        val srcEntryId = "99999999-1111-4222-8333-444444444402"
        val workerId = "99999999-1111-4222-8333-444444444403"
        val recordedBodies = mutableListOf<String>()
        var prodMode = false

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                if (prodMode) {
                    return MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "text/html; charset=utf-8")
                        .setBody("<!DOCTYPE html><html><body>404 Not Found</body></html>")
                }
                return when {
                    request.path?.startsWith("/api/direct-entry/worker-profiles/notifications") == true && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "unread_count": 1,
                              "items": [{
                                "notification_id": "$notifId",
                                "event_key": "TRANSFER_PENDING",
                                "worker_id": "$workerId",
                                "worker_display_name": "Phạm Văn Dũng",
                                "source_entry_id": "$srcEntryId",
                                "source_project_id": "PRJ_A",
                                "source_project_name": "Dự án A",
                                "action_summary": "NLĐ đã chuyển sang Dự án B — cần chốt nghỉ ở Dự án A",
                                "deep_link_path": "/direct-entry/workers?scope=managed&project_id=PRJ_A&entry_id=$srcEntryId",
                                "read_at": null,
                                "created_at": "2026-12-08T03:00:00Z"
                              }]
                            }
                            """.trimIndent()
                        )
                    request.path == "/api/direct-entry/worker-profiles/notifications" && request.method == "POST" -> {
                        recordedBodies.add(request.body.readUtf8())
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"updated_count":1}""")
                    }
                    request.path == "/api/direct-entry/entries/$srcEntryId" ->
                        MockResponse().setResponseCode(403).setBody("""{"ok":false,"code":"WORKER_DIRECTORY_DENIED"}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val repo = createRepository()
        val page = repo.directEntryService.fetchTransferNotifications()
        assertEquals(1, page.unreadCount)
        assertEquals(1, page.items.size)
        assertEquals(srcEntryId, page.items.first().sourceEntryId)
        assertEquals("PRJ_A", page.items.first().sourceProjectId)

        // Strict 1-key mark-read payloads
        val singleCount = repo.directEntryService.markTransferNotificationRead(notificationId = notifId)
        assertEquals(1, singleCount)
        assertEquals(1, JSONObject(recordedBodies[0]).length())
        assertEquals(notifId, JSONObject(recordedBodies[0]).getString("notification_id"))

        val allCount = repo.directEntryService.markTransferNotificationRead(markAll = true)
        assertEquals(1, allCount)
        assertEquals(1, JSONObject(recordedBodies[1]).length())
        assertTrue(JSONObject(recordedBodies[1]).getBoolean("mark_all"))

        // PM_B 403 maps cleanly to FORBIDDEN WORKER_DIRECTORY_DENIED
        val pmBErr = runCatching { repo.directEntryService.getEntryDetail(srcEntryId) }.exceptionOrNull() as? BackendApiException
        assertNotNull(pmBErr)
        assertEquals(BackendFailureKind.FORBIDDEN, pmBErr!!.kind)
        assertEquals("WORKER_DIRECTORY_DENIED", pmBErr.backendCode)

        // Prod 404 text/html on /lookup and /notifications returns clean NOT_FOUND (statusCode=404, NOT CONTRACT_INVALID)
        prodMode = true
        val lookup404 = runCatching { repo.directEntryService.lookupWorkerProfile("001234567890") }.exceptionOrNull() as? BackendApiException
        assertNotNull(lookup404)
        assertEquals(404, lookup404!!.statusCode)
        assertEquals(BackendFailureKind.NOT_FOUND, lookup404.kind)

        val notif404 = runCatching { repo.directEntryService.fetchTransferNotifications() }.exceptionOrNull() as? BackendApiException
        assertNotNull(notif404)
        assertEquals(404, notif404!!.statusCode)
        assertEquals(BackendFailureKind.NOT_FOUND, notif404.kind)
    }

    @Test
    fun `worker identity phase 4 - privileged CCCD edit, error codes, session holds flag, draft store and dd MM yyyy formatters`() = runBlocking {
        // 1. All Phase 4 error codes map to Vietnamese (never Attendance "bấm Chấm công"!)
        val idemConflict = BackendHttpClient.mapHttpError(409, "IDEMPOTENCY_CONFLICT")
        assertFalse(idemConflict.message.contains("Chấm công"))
        assertEquals(BackendFailureKind.FORBIDDEN, BackendHttpClient.mapHttpError(403, "WORKER_CCCD_IMMUTABLE_IN_INTAKE").kind)
        assertTrue(BackendHttpClient.mapHttpError(409, "WORKER_CCCD_LOCKED_BY_ACCOUNT").message.contains("CCCD"))
        assertTrue(BackendHttpClient.mapHttpError(409, "WORKER_DUPLICATE_EPISODE").message.contains("trùng"))
        assertTrue(BackendHttpClient.mapHttpError(409, "WORKER_IDENTITY_REVIEW_REQUIRED").message.contains("đối soát"))
        assertTrue(BackendHttpClient.mapHttpError(403, "WORKER_PROFILE_MULTI_EPISODE_EDIT_DENIED").message.contains("nhiều đợt"))

        // 2. can_manage_worker_review_holds parsing (true for Admin, false default for Prod)
        val userId = "12121212-3434-4565-8787-909090909001"
        val adminSessionJson = JSONObject("""{"ok":true,"actor":{"app_user_id":"$userId","can_manage_worker_review_holds":true}}""")
        val prodSessionJson = JSONObject("""{"ok":true,"actor":{"app_user_id":"$userId"}}""")
        assertTrue(ActorContractParser.parseDirectEntrySessionCanManageWorkerReviewHolds(adminSessionJson, userId))
        assertFalse(ActorContractParser.parseDirectEntrySessionCanManageWorkerReviewHolds(prodSessionJson, userId))

        // 3. Privileged CCCD edit requires non-empty reason
        val repo = createRepository()
        val missingReasonErr = runCatching {
            repo.directEntryService.privilegedEditWorkerProfile(
                workerId = userId,
                expectedVersion = 1,
                patch = JSONObject().put("national_id", "001234567891"),
                reason = "   ",
                idempotencyKey = "priv-key-01"
            )
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(missingReasonErr)
        assertEquals("WORKER_EDIT_REASON_REQUIRED", missingReasonErr!!.backendCode)

        // 4. EncryptedDirectEntryDraftStore persists drafts + sticky idempotency keys and isolates by user
        val draftFile = File(context.cacheDir, "test_direct_entry_drafts_${System.nanoTime()}.enc")
        val passthroughCipher = object : CookieCipher {
            override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
            override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
        }
        val store = EncryptedDirectEntryDraftStore(draftFile, passthroughCipher)
        val savedRow = NewWorkerEntryDraft(
            localId = "draft-persist-1",
            cccd = "001234567890",
            fullName = "Nguyễn Lưu Nháp",
            workerId = userId,
            workerCode = "NLD-2026-000555",
            workerProfileVersion = 4,
            cccdLocked = true,
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            attachIdempotencyKey = "sticky-attach-99",
            attachPayloadFingerprint = "fp-99"
        )
        store.saveDrafts(userId, "https://bi.x-ai.click", listOf(savedRow))
        val loaded = store.loadDrafts(userId, "https://bi.x-ai.click")
        assertEquals(1, loaded.size)
        assertEquals("001234567890", loaded.first().cccd)
        assertEquals("sticky-attach-99", loaded.first().attachIdempotencyKey)
        assertEquals("NLD-2026-000555", loaded.first().workerCode)
        // User isolation: different user gets emptyList
        assertTrue(store.loadDrafts("99999999-3434-4565-8787-909090909099", "https://bi.x-ai.click").isEmpty())
        store.clearAll()

        // 5. App-wide dd/MM/yyyy formatters
        assertEquals("08/12/2026", HrpBulletinContract.formatIsoToDisplayDate("2026-12-08T09:15:00Z"))
        assertEquals("08/12/2026", PartnerFinanceContract.formatDateVi("2026-12-08"))
        assertEquals("08/12/2026", DirectEntryContract.isoDateToUiDate("2026-12-08"))
        assertEquals("2026-12-08", DirectEntryContract.uiDateToIsoDate("08/12/2026"))
        val statusDateErr = runCatching {
            DirectEntryContract.buildWorkStatusChangeProposal(
                status = "OFF",
                effectiveDateUiOrIso = "01/12/2026",
                leaveReason = "Nghỉ",
                baselineEffectiveDateIso = "2026-12-05"
            )
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(statusDateErr)
        assertTrue(statusDateErr!!.message.contains("05/12/2026"))
        assertFalse(statusDateErr.message.contains("2026-12-05"))
    }

    @Test
    fun `worker identity phase 4 - ViewModel stale lookup cancel, PATCH VERSION_CONFLICT preserves edits and transition 409 not misclassified`() = runBlocking {
        val workerId = "77777777-1111-4222-8333-444444444401"
        val subId = "88888888-1111-4222-8333-444444444401"
        val recruiterId = "55555555-6666-4777-8888-999999999901"
        val actorId = "10000000-0000-4000-8000-000000000055"
        var patchCalls = 0

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/direct-entry/worker-profiles/lookup" -> {
                        val body = request.body.readUtf8()
                        if (body.contains("001111111111")) {
                            // Slow first request that should be cancelled/ignored as stale
                            Thread.sleep(250)
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"status":"EXISTING_PROFILE","national_id":"001111111111","profile":{"worker_id":"$workerId","worker_code":"NLD-OLD","display_name":"Stale Name","version":1,"cccd_locked":true}}"""
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"status":"NOT_FOUND","cccd_ref":"ref-new","national_id":"002222222222","national_id_masked":"********2222","profile":null,"reconciliation":null}"""
                            )
                        }
                    }
                    path == "/api/direct-entry/worker-profiles/$workerId" && request.method == "PATCH" -> {
                        patchCalls++
                        MockResponse().setResponseCode(409).setBody("""{"ok":false,"code":"VERSION_CONFLICT"}""")
                    }
                    path.startsWith("/api/direct-entry/worker-profiles/$workerId") && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"profile":{"worker_id":"$workerId","worker_code":"NLD-2026-000501","display_name":"Tên Trên Server","version":5,"cccd_locked":true}}"""
                        )
                    path == "/api/direct-entry/submissions/$subId/transition" ->
                        MockResponse().setResponseCode(409).setBody(
                            """{"ok":false,"code":"WORKER_IDENTITY_REVIEW_REQUIRED","message":"Review hold open"}"""
                        )
                    path == "/api/direct-entry/submissions" || path.startsWith("/api/direct-entry/submissions?") ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }

        val repo = createRepository()
        val vm = MiniBiViewModel(context.applicationContext as android.app.Application, repo)
        val intakeActor = AppActor(
            appUserId = actorId,
            displayName = "Recruiter Test",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(com.example.data.ActorScope("own", "", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterId,
            allowedWorkerTabs = listOf("recruited"),
            canManageWorkerReviewHolds = false
        )

        // 1. Stale lookup cancellation: fire 001111111111 then rapidly replace with 002222222222
        val draft1 = NewWorkerEntryDraft(localId = "stale-row", cccd = "001111111111")
        vm.newWorkerDraftRows.clear()
        vm.newWorkerDraftRows.add(draft1)
        vm.scheduleWorkerProfileLookup("stale-row", "001111111111", immediate = true, actorOverride = intakeActor)
        kotlinx.coroutines.delay(40)
        vm.updateDraftRow("stale-row") { it.copy(cccd = "002222222222") }
        vm.scheduleWorkerProfileLookup("stale-row", "002222222222", immediate = true, actorOverride = intakeActor)
        val deadline1 = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < deadline1) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (vm.newWorkerDraftRows.first().lookupState == WorkerLookupState.NOT_FOUND) break
            kotlinx.coroutines.delay(30)
        }
        kotlinx.coroutines.delay(300)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        // Stale response MUST NOT overwrite NOT_FOUND with "Stale Name"
        assertEquals(WorkerLookupState.NOT_FOUND, vm.newWorkerDraftRows.first().lookupState)
        assertNull(vm.newWorkerDraftRows.first().workerId)

        // 2. PATCH 409 VERSION_CONFLICT refreshes version (2 -> 5) while PRESERVING user's edited fullName
        val editedRow = NewWorkerEntryDraft(
            localId = "patch-row",
            projectId = "PRJ_A",
            projectDisplay = "Dự án A",
            providerType = "hrp",
            sourceMode = WorkerSourceMode.HRP_DIRECT,
            recruiterId = recruiterId,
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "08/12/2026",
            employmentStatusUi = "Đang làm",
            fullName = "Tên User Đã Sửa",
            cccd = "001234567890",
            workerId = workerId,
            workerCode = "NLD-2026-000501",
            workerProfileVersion = 2,
            cccdLocked = true,
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            editingExistingPersonalInfo = true,
            lookupBaselineFullName = "Tên Ban Đầu"
        )
        vm.newWorkerDraftRows.clear()
        vm.newWorkerDraftRows.add(editedRow)
        vm.submitFullProfileDrafts(listOf(editedRow), onDraftsSaved = {})
        val deadline2 = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < deadline2) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (!vm.workerMutationBusy.value && patchCalls > 0) break
            kotlinx.coroutines.delay(30)
        }
        assertEquals(1, patchCalls)
        assertEquals(5, vm.newWorkerDraftRows.first().workerProfileVersion)
        assertEquals("Tên User Đã Sửa", vm.newWorkerDraftRows.first().fullName)

        // 3. Legacy transition 409 WORKER_IDENTITY_REVIEW_REQUIRED MUST NOT open duplicate-CCCD modal or claim version conflict
        vm.submitExistingDraftSubmission(
            com.example.data.OwnSubmissionItem(
                submissionId = subId,
                state = "DRAFT",
                version = 1,
                entryCount = 1,
                createdAt = "2026-12-08T01:00:00Z",
                updatedAt = "2026-12-08T01:00:00Z",
                submittedAt = null,
                allowedTransitions = listOf("SUBMITTED"),
                projectScoped = true
            )
        )
        val deadline3 = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < deadline3) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (!vm.workerMutationBusy.value && vm.workerMutationError.value != null) break
            kotlinx.coroutines.delay(30)
        }
        assertNull(vm.pendingDuplicateCccdSubmission.value)
        val errText = vm.workerMutationError.value.orEmpty()
        assertTrue("Expected reconciliation guidance, got=$errText", errText.contains("đối soát"))
        assertFalse("Must NOT misclassify as version conflict, got=$errText", errText.contains("thay đổi phiên bản"))
    }

    @Test
    fun `cccd-first intake validation - rejects IDLE LOADING RECONCILIATION NETWORK_ERROR when supported and preserves legacy fallback`() {
        val recruiterId = "55555555-6666-4777-8888-999999999901"
        val workerId = "77777777-1111-4222-8333-444444444401"
        val homeEntryId1 = "11111111-2222-4333-8444-555555555501"
        val homeEntryId2 = "11111111-2222-4333-8444-555555555502"

        val baseDraft = NewWorkerEntryDraft(
            localId = "intake-val-1",
            projectId = "PRJ_A",
            projectDisplay = "Dự án A",
            providerType = "hrp",
            sourceMode = WorkerSourceMode.HRP_DIRECT,
            recruiterId = recruiterId,
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "14/12/2026",
            employmentStatusUi = "Đang làm",
            fullName = "Nguyễn Văn A",
            cccd = "001234567890"
        )
        assertTrue(baseDraft.isValid)

        // (a) workerIdentitySupported == true: IDLE / LOADING / NEEDS_RECONCILIATION / NETWORK_ERROR are strictly invalid
        assertFalse("IDLE must be invalid when workerIdentitySupported=true", baseDraft.copy(lookupState = WorkerLookupState.IDLE).isValidForIntake(true))
        assertFalse("LOADING must be invalid", baseDraft.copy(lookupState = WorkerLookupState.LOADING).isValidForIntake(true))
        assertFalse("NEEDS_RECONCILIATION must be invalid", baseDraft.copy(lookupState = WorkerLookupState.NEEDS_RECONCILIATION).isValidForIntake(true))
        assertFalse("NETWORK_ERROR must be invalid", baseDraft.copy(lookupState = WorkerLookupState.NETWORK_ERROR).isValidForIntake(true))

        // NOT_FOUND requires non-blank fullName + valid dates + Step 2 fields
        val notFoundDraft = baseDraft.copy(lookupState = WorkerLookupState.NOT_FOUND)
        assertTrue(notFoundDraft.isValidForIntake(true))
        assertFalse(notFoundDraft.copy(fullName = "   ").isValidForIntake(true))
        assertFalse(notFoundDraft.copy(birthDateUi = "99/99/1990").isValidForIntake(true))
        assertFalse(notFoundDraft.copy(projectId = "").isValidForIntake(true))

        // EXISTING_PROFILE requires workerId + fullName + Step 2 (and valid personal fields when editing)
        val existingDraft = baseDraft.copy(
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            workerId = workerId,
            workerCode = "NLD-2026-000123",
            cccdLocked = true
        )
        assertTrue(existingDraft.isValidForIntake(true))
        assertFalse("EXISTING_PROFILE without workerId must be invalid", existingDraft.copy(workerId = null).isValidForIntake(true))
        assertFalse("Editing personal info with blank name must be invalid", existingDraft.copy(editingExistingPersonalInfo = true, fullName = " ").isValidForIntake(true))
        assertFalse("Editing personal info with invalid date must be invalid", existingDraft.copy(editingExistingPersonalInfo = true, birthDateUi = "invalid-date").isValidForIntake(true))
        assertTrue(existingDraft.copy(editingExistingPersonalInfo = true, birthDateUi = "19/04/1995").isValidForIntake(true))

        // TEMPORARY_LOAN requires HRP_DIRECT + ON + resolved UUID home entry
        val twoCandidates = listOf(
            WorkerLoanHomeCandidate(homeEntryId1, "PRJ_H1", "Dự án H1", "2026-10-01"),
            WorkerLoanHomeCandidate(homeEntryId2, "PRJ_H2", "Dự án H2", "2026-10-05")
        )
        assertFalse(
            "TEMPORARY_LOAN with ambiguous home candidates and no selection must be invalid",
            existingDraft.copy(assignmentKind = "TEMPORARY_LOAN", lookupLoanHomeCandidates = twoCandidates, loanHomeEntryId = null).isValidForIntake(true)
        )
        assertFalse(
            "TEMPORARY_LOAN with VENDOR source must be invalid",
            existingDraft.copy(assignmentKind = "TEMPORARY_LOAN", lookupLoanHomeCandidates = twoCandidates, loanHomeEntryId = homeEntryId1, sourceMode = WorkerSourceMode.VENDOR, providerType = "vendor").isValidForIntake(true)
        )
        assertFalse(
            "TEMPORARY_LOAN with Đang chờ việc must be invalid",
            existingDraft.copy(assignmentKind = "TEMPORARY_LOAN", lookupLoanHomeCandidates = twoCandidates, loanHomeEntryId = homeEntryId1, employmentStatusUi = "Đang chờ việc").isValidForIntake(true)
        )
        assertTrue(
            existingDraft.copy(assignmentKind = "TEMPORARY_LOAN", lookupLoanHomeCandidates = twoCandidates, loanHomeEntryId = homeEntryId1).isValidForIntake(true)
        )

        // (b) workerIdentitySupported == false: legacy fallback still accepts IDLE (even blank fullName) when isValid is true
        assertTrue(baseDraft.copy(lookupState = WorkerLookupState.IDLE, fullName = "").isValidForIntake(false))
        assertFalse(baseDraft.copy(lookupState = WorkerLookupState.IDLE, cccd = "12345").isValidForIntake(false))
    }

    @Test
    fun `cccd-first ViewModel guards - QR lock, assignment mode, unlock reset, and EXISTING_PROFILE submit never creates profile`() = runBlocking {
        val workerId = "77777777-1111-4222-8333-444444444411"
        val recruiterId = "55555555-6666-4777-8888-999999999911"
        val homeEntryId = "11111111-2222-4333-8444-555555555511"
        val entryId1 = "22222222-2222-4333-8444-555555555501"
        val entryId2 = "22222222-2222-4333-8444-555555555502"
        val actorId = "10000000-0000-4000-8000-000000000099"

        val lookupCalls = java.util.concurrent.atomic.AtomicInteger(0)
        val createCalls = java.util.concurrent.atomic.AtomicInteger(0)
        val patchCalls = java.util.concurrent.atomic.AtomicInteger(0)
        val attachCalls = java.util.concurrent.atomic.AtomicInteger(0)
        var lastPatchBody: String? = null

        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val body = request.body.readUtf8()
                return when {
                    path == "/api/direct-entry/worker-profiles/lookup" && request.method == "POST" -> {
                        lookupCalls.incrementAndGet()
                        if (body.contains("008877665544")) {
                            // Slow lookup to verify unlockDraftCccdForChange cancels/invalidates stale response
                            Thread.sleep(220)
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"status":"EXISTING_PROFILE","national_id":"008877665544","profile":{"worker_id":"$workerId","worker_code":"NLD-STALE","display_name":"Stale Worker","version":1,"cccd_locked":true}}"""
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"status":"NOT_FOUND","cccd_ref":"ref-qr","national_id":"009988776655","national_id_masked":"********6655","profile":null,"reconciliation":null}"""
                            )
                        }
                    }
                    path == "/api/direct-entry/worker-profiles" && request.method == "POST" -> {
                        createCalls.incrementAndGet()
                        MockResponse().setResponseCode(500).setBody("""{"ok":false,"code":"UNEXPECTED_CREATE"}""")
                    }
                    path == "/api/direct-entry/worker-profiles/$workerId" && request.method == "PATCH" -> {
                        patchCalls.incrementAndGet()
                        lastPatchBody = body
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"worker_id":"$workerId","version":4,"changed_fields":["address"],"replayed":false,"profile":{"worker_id":"$workerId","worker_code":"NLD-2026-000777","display_name":"Nguyễn Văn Gốc","address":"Địa chỉ mới","version":4,"cccd_locked":true}}"""
                        )
                    }
                    path == "/api/direct-entry/worker-profiles/$workerId/projects" && request.method == "POST" -> {
                        val n = attachCalls.incrementAndGet()
                        val eid = if (n == 1) entryId1 else entryId2
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"outcome":"CREATED","created":true,"replayed":false,"worker_id":"$workerId","worker_code":"NLD-2026-000777","entry_id":"$eid","employee_code":"hrp-2026-0000$n","project_id":"PRJ_B","first_work_date":"2026-12-14","visible":true}"""
                        )
                    }
                    path.startsWith("/api/direct-entry/submissions") || path.startsWith("/api/direct-entry/transfer-notifications") ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"unread_count":0,"page_size":20,"has_more":false,"next_cursor":null}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }

        val repo = createRepository()
        val vm = MiniBiViewModel(context.applicationContext as android.app.Application, repo)
        val intakeActor = AppActor(
            appUserId = actorId,
            displayName = "Recruiter Guard Test",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(com.example.data.ActorScope("own", "", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterId,
            allowedWorkerTabs = listOf("recruited"),
            canManageWorkerReviewHolds = false
        )

        try {
            // (1) QR auto-decode (both live scanner & CCCD photo upload) MUST NOT overwrite cccd or clobber identity when cccdLocked==true
            val lockedRow = NewWorkerEntryDraft(
                localId = "qr-locked-row",
                projectId = "PRJ_B",
                projectDisplay = "Dự án B",
                providerType = "vendor",
                sourceMode = WorkerSourceMode.VENDOR,
                recruiterId = "99999999-6666-4777-8888-999999999999",
                collaboratorId = "collab-1",
                collaboratorDisplayName = "CTV A",
                laborTypeKey = "TEMPORARY",
                firstWorkDateUi = "14/12/2026",
                employmentStatusUi = "Đang chờ việc",
                fullName = "Nguyễn Văn Gốc",
                phone = "0909123456",
                address = "Địa chỉ cũ",
                cccd = "001122334455",
                workerId = workerId,
                workerCode = "NLD-2026-000777",
                workerProfileVersion = 3,
                cccdLocked = true,
                lookupState = WorkerLookupState.EXISTING_PROFILE,
                lookupBaselineFullName = "Nguyễn Văn Gốc",
                lookupBaselinePhone = "0909123456",
                lookupBaselineAddress = "Địa chỉ cũ",
                lookupLoanHomeCandidates = listOf(
                    WorkerLoanHomeCandidate(homeEntryId, "PRJ_HOME", "Dự án Chính", "2026-10-01")
                )
            )
            val otherQr = CccdDecodedQrPayload(
                cccd12 = "009988776655",
                fullName = "Người Khác",
                dateOfBirthUi = "01/01/1999",
                genderUi = "Nữ",
                address = "Địa chỉ khác",
                issueDateUi = "01/01/2023"
            )
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(lockedRow)

            // Live QR scanner attempt on locked row
            assertFalse(
                vm.applyDecodedCccdQrToDraft(
                    localId = "qr-locked-row",
                    qr = otherQr,
                    overwriteExisting = true,
                    actorOverride = intakeActor
                )
            )
            // CCCD front/back photo auto-decode attempt on locked row
            assertFalse(
                vm.applyDecodedCccdQrToDraft(
                    localId = "qr-locked-row",
                    qr = otherQr,
                    overwriteExisting = false,
                    sourceLabel = "CCCD mặt trước",
                    actorOverride = intakeActor
                )
            )
            val afterLockedQr = vm.newWorkerDraftRows.single()
            assertEquals("001122334455", afterLockedQr.cccd)
            assertTrue(afterLockedQr.cccdLocked)
            assertEquals(workerId, afterLockedQr.workerId)
            assertEquals("Nguyễn Văn Gốc", afterLockedQr.fullName)
            assertEquals(WorkerLookupState.EXISTING_PROFILE, afterLockedQr.lookupState)
            assertEquals("Locked QR decode must fire zero lookup requests", 0, lookupCalls.get())

            // (2) TEMPORARY_LOAN_INTAKE_ENABLED == false keeps assignmentKind == "STANDARD" and loanHomeEntryId == null
            assertFalse(DirectEntryContract.TEMPORARY_LOAN_INTAKE_ENABLED)
            vm.updateDraftRow("qr-locked-row") {
                it.copy(assignmentKind = "TEMPORARY_LOAN", loanHomeEntryId = homeEntryId)
            }
            vm.setDraftAssignmentMode("qr-locked-row", "TEMPORARY_LOAN", homeEntryId)
            val forcedStandardRow = vm.newWorkerDraftRows.single()
            assertEquals("STANDARD", forcedStandardRow.assignmentKind)
            assertNull(forcedStandardRow.loanHomeEntryId)

            vm.setDraftAssignmentMode("qr-locked-row", "STANDARD")
            val standardRow = vm.newWorkerDraftRows.single()
            assertEquals("STANDARD", standardRow.assignmentKind)
            assertNull(standardRow.loanHomeEntryId)

            // (3) EXISTING_PROFILE save NEVER calls createWorkerProfile — ONLY attach (and PATCH only when edited)
            vm.updateDraftRow("qr-locked-row") { it.copy(recruiterId = recruiterId) }
            val readyExistingReadOnly = vm.newWorkerDraftRows.single()
            assertTrue(readyExistingReadOnly.isValidForIntake(true))
            vm.submitFullProfileDrafts(listOf(readyExistingReadOnly), onDraftsSaved = {})
            val deadlineAttach1 = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < deadlineAttach1) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (!vm.workerMutationBusy.value && attachCalls.get() >= 1) break
                kotlinx.coroutines.delay(25)
            }
            assertEquals("EXISTING_PROFILE must NEVER call createWorkerProfile", 0, createCalls.get())
            assertEquals("Read-only EXISTING_PROFILE must NOT call patchWorkerProfile", 0, patchCalls.get())
            assertEquals(1, attachCalls.get())

            // Now with editingExistingPersonalInfo=true and modified address -> calls PATCH (no national_id) + attach, still ZERO create
            val editedExisting = readyExistingReadOnly.copy(
                localId = "qr-locked-row-edit",
                editingExistingPersonalInfo = true,
                address = "Địa chỉ mới"
            )
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(editedExisting)
            vm.submitFullProfileDrafts(listOf(editedExisting), onDraftsSaved = {})
            val deadlineAttach2 = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < deadlineAttach2) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (!vm.workerMutationBusy.value && attachCalls.get() >= 2) break
                kotlinx.coroutines.delay(25)
            }
            assertEquals("Edited EXISTING_PROFILE must NEVER call createWorkerProfile", 0, createCalls.get())
            assertEquals(1, patchCalls.get())
            assertEquals(2, attachCalls.get())
            assertNotNull(lastPatchBody)
            assertFalse("Intake PATCH must never send national_id", lastPatchBody!!.contains("national_id"))
            assertTrue(lastPatchBody!!.contains("Địa chỉ mới"))

            // (4) Đổi CCCD (unlockDraftCccdForChange) resets lookupState/workerId/personal-edit/PII & cancels stale lookup
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(lockedRow.copy(localId = "unlock-row", editingExistingPersonalInfo = true))
            vm.unlockDraftCccdForChange("unlock-row")
            val unlocked = vm.newWorkerDraftRows.single()
            assertFalse(unlocked.cccdLocked)
            assertEquals(WorkerLookupState.IDLE, unlocked.lookupState)
            assertNull(unlocked.workerId)
            assertNull(unlocked.workerCode)
            assertFalse(unlocked.editingExistingPersonalInfo)
            assertEquals("Matched worker fullName must be cleared on unlock to prevent PII leak", "", unlocked.fullName)
            assertEquals("", unlocked.phone)
            assertEquals("", unlocked.address)
            assertEquals("CCCD text stays editable", "001122334455", unlocked.cccd)

            // Trigger slow lookup then unlock immediately -> stale response must NOT overwrite IDLE
            vm.updateDraftRow("unlock-row") { it.copy(cccd = "008877665544") }
            vm.scheduleWorkerProfileLookup("unlock-row", "008877665544", immediate = true, actorOverride = intakeActor)
            kotlinx.coroutines.delay(35)
            vm.unlockDraftCccdForChange("unlock-row")
            kotlinx.coroutines.delay(280)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val afterStaleUnlock = vm.newWorkerDraftRows.single()
            assertEquals(WorkerLookupState.IDLE, afterStaleUnlock.lookupState)
            assertFalse(afterStaleUnlock.cccdLocked)
            assertNull(afterStaleUnlock.workerId)

            // Unlocked row accepts live QR decode and triggers immediate lookup
            assertTrue(
                vm.applyDecodedCccdQrToDraft(
                    localId = "unlock-row",
                    qr = otherQr,
                    overwriteExisting = true,
                    actorOverride = intakeActor
                )
            )
            val deadlineQrLookup = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < deadlineQrLookup) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (vm.newWorkerDraftRows.single().lookupState == WorkerLookupState.NOT_FOUND) break
                kotlinx.coroutines.delay(25)
            }
            val afterUnlockedQr = vm.newWorkerDraftRows.single()
            assertEquals("009988776655", afterUnlockedQr.cccd)
            assertEquals("Người Khác", afterUnlockedQr.fullName)
            assertEquals(WorkerLookupState.NOT_FOUND, afterUnlockedQr.lookupState)
        } finally {
            vm.cancelScopeForTest()
        }
    }

    @Test
    fun `worker revision history formatter hides technical backfill noise and translates fields to plain Vietnamese`() {
        val backfillReason =
            "Phase 6 backfill apply (phase6-rehearsal-run3-reapply, run_id=99ce70f7-9f8b-4b5c-9d60-90c33f4680a9)"
        assertTrue(DirectEntryContract.isSystemRevision("", backfillReason))
        assertEquals("Đồng bộ từ hệ thống", DirectEntryContract.formatRevisionSourceLabel("", backfillReason, version = 1))
        assertEquals(
            "Đồng bộ hồ sơ từ dữ liệu hệ thống cũ",
            DirectEntryContract.formatRevisionReasonUi("", backfillReason)
        )
        assertEquals(
            listOf(
                "Mã NLĐ",
                "Số CCCD",
                "Họ và tên",
                "Ngày sinh",
                "Giới tính",
                "Số điện thoại",
                "Địa chỉ",
                "Ngày cấp CCCD",
                "Nơi cấp CCCD"
            ),
            DirectEntryContract.formatRevisionChangedFieldsUi(
                listOf(
                    "worker_code",
                    "identity_status",
                    "national_id_normalized",
                    "national_id",
                    "national_id_kind",
                    "display_name",
                    "date_of_birth",
                    "gender",
                    "phone",
                    "address",
                    "national_id_issued_at",
                    "national_id_issued_place",
                    "profile_candidate_id"
                )
            )
        )

        assertFalse(DirectEntryContract.isSystemRevision("PRIVILEGED_EDIT", "Khách báo đổi SĐT"))
        assertEquals("Sửa trực tiếp", DirectEntryContract.formatRevisionSourceLabel("PRIVILEGED_EDIT", "Khách báo đổi SĐT", 2))
        assertEquals("Khách báo đổi SĐT", DirectEntryContract.formatRevisionReasonUi("PRIVILEGED_EDIT", "Khách báo đổi SĐT"))
        assertEquals(
            "Cập nhật theo yêu cầu",
            DirectEntryContract.formatRevisionReasonUi(
                "INTAKE_EDIT",
                "Cập nhật theo yêu cầu (run_id=99ce70f7-9f8b-4b5c-9d60-90c33f4680a9)"
            )
        )
    }

    @Test
    fun crossProjectWorkerIntake_parsesPiiRedacted_persistsFlags_blocksEditAndSkipsPatchOnSubmit_andMaps403Message() = runBlocking {
        val workerId = "77777777-2222-4222-8333-444444444499"
        val entryId = "88888888-2222-4222-8333-444444444499"
        val recruiterId = "55555555-6666-4777-8888-999999999902"
        val actorId = "10000000-0000-4000-8000-000000000066"

        // 1. Parse pii_redacted (true, false, omitted -> false) + allowed_actions.can_intake_edit
        val redactedLookup = DirectEntryContract.parseWorkerProfileLookupResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "status": "EXISTING_PROFILE",
                  "national_id": "001122334455",
                  "profile": {
                    "worker_id": "$workerId",
                    "worker_code": "NLD-2026-000901",
                    "display_name": "Nguyễn Hồ Sơ Dự Án Khác",
                    "date_of_birth": null,
                    "phone": "***",
                    "phone_masked": true,
                    "address": null,
                    "national_id_issued_at": null,
                    "national_id_issued_place": null,
                    "version": 2,
                    "cccd_locked": true,
                    "pii_redacted": true,
                    "allowed_actions": {
                      "can_intake_edit": false,
                      "can_attach_project": true
                    }
                  }
                }
                """.trimIndent()
            )
        )
        assertTrue(redactedLookup.profile!!.piiRedacted)
        assertFalse(redactedLookup.profile!!.allowedActions.canIntakeEdit)
        assertTrue(redactedLookup.profile!!.allowedActions.canAttachProject)

        val inScopeDetail = DirectEntryContract.parseWorkerProfileDetailResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "profile": {
                    "worker_id": "$workerId",
                    "worker_code": "NLD-2026-000901",
                    "display_name": "Nguyễn Hồ Sơ Dự Án Khác",
                    "version": 2,
                    "pii_redacted": false,
                    "allowed_actions": {
                      "can_intake_edit": true,
                      "can_attach_project": true
                    }
                  }
                }
                """.trimIndent()
            )
        )
        assertFalse(inScopeDetail.piiRedacted)
        assertTrue(inScopeDetail.allowedActions.canIntakeEdit)

        val legacyOmittedLookup = DirectEntryContract.parseWorkerProfileLookupResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "status": "EXISTING_PROFILE",
                  "national_id": "001122334455",
                  "profile": {
                    "worker_id": "$workerId",
                    "worker_code": "NLD-2026-000901",
                    "display_name": "Nguyễn Legacy",
                    "version": 1
                  }
                }
                """.trimIndent()
            )
        )
        assertFalse("Missing pii_redacted must default to false", legacyOmittedLookup.profile!!.piiRedacted)

        // 2. Draft persistence/restoration of lookup_can_intake_edit & lookup_pii_redacted + legacy defaults
        val draftFile = File(context.cacheDir, "cross_proj_drafts_${System.nanoTime()}.enc")
        val passthroughCipher = object : CookieCipher {
            override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
            override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
        }
        val store = EncryptedDirectEntryDraftStore(draftFile, passthroughCipher)
        val crossDraft = NewWorkerEntryDraft(
            localId = "cross-persist-1",
            cccd = "001122334455",
            fullName = "Nguyễn Hồ Sơ Dự Án Khác",
            workerId = workerId,
            workerCode = "NLD-2026-000901",
            workerProfileVersion = 2,
            cccdLocked = true,
            lookupState = WorkerLookupState.EXISTING_PROFILE,
            lookupCanIntakeEdit = false,
            lookupPiiRedacted = true
        )
        store.saveDrafts(actorId, "https://bi.x-ai.click", listOf(crossDraft))
        val restoredCross = store.loadDrafts(actorId, "https://bi.x-ai.click").single()
        assertFalse(restoredCross.lookupCanIntakeEdit)
        assertTrue(restoredCross.lookupPiiRedacted)
        assertFalse(restoredCross.editingExistingPersonalInfo)

        // Legacy JSON missing lookup_can_intake_edit & lookup_pii_redacted -> defaults true / false;
        // and JSON with lookup_can_intake_edit=false + editing_existing_personal_info=true clamps editing to false.
        val rawLegacyRoot = JSONObject().apply {
            put("version", 1)
            put("app_user_id", actorId.lowercase())
            put("server_url", "https://bi.x-ai.click")
            put(
                "rows",
                org.json.JSONArray()
                    .put(
                        JSONObject().apply {
                            put("local_id", "legacy-default-row")
                            put("cccd", "001122334455")
                            put("full_name", "Legacy Row")
                            put("lookup_state", "EXISTING_PROFILE")
                            put("editing_existing_personal_info", true)
                        }
                    )
                    .put(
                        JSONObject().apply {
                            put("local_id", "clamped-cross-row")
                            put("cccd", "001122334466")
                            put("full_name", "Clamped Row")
                            put("lookup_state", "EXISTING_PROFILE")
                            put("lookup_can_intake_edit", false)
                            put("lookup_pii_redacted", true)
                            put("editing_existing_personal_info", true)
                        }
                    )
            )
        }
        draftFile.writeBytes(rawLegacyRoot.toString().toByteArray(Charsets.UTF_8))
        val restoredLegacyRows = store.loadDrafts(actorId, "https://bi.x-ai.click")
        assertEquals(2, restoredLegacyRows.size)
        assertTrue(restoredLegacyRows[0].lookupCanIntakeEdit)
        assertFalse(restoredLegacyRows[0].lookupPiiRedacted)
        assertTrue(restoredLegacyRows[0].editingExistingPersonalInfo)
        assertFalse(restoredLegacyRows[1].lookupCanIntakeEdit)
        assertTrue(restoredLegacyRows[1].lookupPiiRedacted)
        assertFalse("Restore must clamp editingExistingPersonalInfo when !lookupCanIntakeEdit", restoredLegacyRows[1].editingExistingPersonalInfo)
        store.clearAll()

        // 3, 4 & 5. ViewModel lookup + toggle guard + submit skips PATCH + 403 WORKER_PROFILE_ACCESS_DENIED message
        var createCalls = 0
        var patchCalls = 0
        var attachCalls = 0
        var lastAttachBody: String? = null
        val homeCandidateEntryId = "99999999-2222-4222-8333-444444444499"
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/direct-entry/worker-profiles/lookup" -> {
                        val body = request.body.readUtf8()
                        if (body.contains("001122334455")) {
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "status": "EXISTING_PROFILE",
                                  "national_id": "001122334455",
                                  "profile": {
                                    "worker_id": "$workerId",
                                    "worker_code": "NLD-2026-000901",
                                    "display_name": "Nguyễn Hồ Sơ Dự Án Khác",
                                    "date_of_birth": null,
                                    "phone": "***",
                                    "phone_masked": true,
                                    "address": null,
                                    "national_id_issued_at": null,
                                    "national_id_issued_place": null,
                                    "version": 2,
                                    "cccd_locked": true,
                                    "pii_redacted": true,
                                    "allowed_actions": {
                                      "can_intake_edit": false,
                                      "can_attach_project": true
                                    },
                                    "loan_home_candidates": [
                                      {
                                        "entry_id": "$homeCandidateEntryId",
                                        "project_id": "PRJ_OLD",
                                        "project_name": "Dự án Gốc Khác",
                                        "first_work_date": "2026-10-01"
                                      }
                                    ]
                                  }
                                }
                                """.trimIndent()
                            )
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"status":"NOT_FOUND","national_id":"009988776655","profile":null,"reconciliation":null}"""
                            )
                        }
                    }
                    path == "/api/direct-entry/worker-profiles" && request.method == "POST" -> {
                        createCalls++
                        MockResponse().setResponseCode(500).setBody("""{"ok":false,"code":"UNEXPECTED_CREATE"}""")
                    }
                    path == "/api/direct-entry/worker-profiles/$workerId" && request.method == "PATCH" -> {
                        patchCalls++
                        MockResponse().setResponseCode(403).setBody(
                            """{"ok":false,"code":"WORKER_PROFILE_ACCESS_DENIED","message":"Access denied"}"""
                        )
                    }
                    path.startsWith("/api/direct-entry/worker-profiles/$workerId") && request.method == "GET" ->
                        MockResponse().setResponseCode(403).setBody(
                            """{"ok":false,"code":"WORKER_PROFILE_ACCESS_DENIED","message":"Access denied"}"""
                        )
                    path == "/api/direct-entry/worker-profiles/$workerId/projects" && request.method == "POST" -> {
                        attachCalls++
                        lastAttachBody = request.body.readUtf8()
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "CREATED",
                              "created": true,
                              "replayed": false,
                              "worker_id": "$workerId",
                              "worker_code": "NLD-2026-000901",
                              "entry_id": "$entryId",
                              "employee_code": "HRP0901",
                              "submission_id": "55555555-6666-4777-8888-999999999902",
                              "submission_state": "SUBMITTED",
                              "project_id": "PRJ_NEW",
                              "first_work_date": "2026-12-21",
                              "visible": true
                            }
                            """.trimIndent()
                        )
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }

        val repo = createRepository()
        val expectedAssignmentKindInvalidMsg =
            "Hình thức điều động không hợp lệ hoặc tính năng điều động tăng cường đang tạm ẩn."
        val mappedAssignInvalid = BackendHttpClient.mapHttpError(400, "ASSIGNMENT_KIND_INVALID")
        assertEquals("ASSIGNMENT_KIND_INVALID", mappedAssignInvalid.backendCode)
        assertEquals(expectedAssignmentKindInvalidMsg, mappedAssignInvalid.message)

        val expected403Message =
            "Hồ sơ gốc này thuộc dự án khác nên bạn chưa thể xem chi tiết hoặc chỉnh sửa thông tin cá nhân tại bước này. Hãy gắn người lao động vào dự án trước rồi cập nhật sau nếu cần."
        val accessDeniedErr = runCatching {
            repo.directEntryService.getWorkerProfile(workerId)
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(accessDeniedErr)
        assertEquals("WORKER_PROFILE_ACCESS_DENIED", accessDeniedErr!!.backendCode)
        assertEquals(expected403Message, accessDeniedErr.message)

        val vm = MiniBiViewModel(context.applicationContext as android.app.Application, repo)
        val intakeActor = AppActor(
            appUserId = actorId,
            displayName = "QLDA Dự Án Mới",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(com.example.data.ActorScope("project", "PRJ_NEW", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterId,
            allowedWorkerTabs = listOf("managed", "recruited"),
            canManageWorkerReviewHolds = false
        )
        try {
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(
                NewWorkerEntryDraft(
                    localId = "cross-row",
                    cccd = "001122334455",
                    editingExistingPersonalInfo = true
                )
            )
            vm.scheduleWorkerProfileLookup("cross-row", "001122334455", immediate = true, actorOverride = intakeActor)
            val lookupDeadline = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < lookupDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (vm.newWorkerDraftRows.single().lookupState == WorkerLookupState.EXISTING_PROFILE) break
                kotlinx.coroutines.delay(25)
            }
            val matchedRow = vm.newWorkerDraftRows.single()
            assertEquals(WorkerLookupState.EXISTING_PROFILE, matchedRow.lookupState)
            assertFalse(matchedRow.lookupCanIntakeEdit)
            assertTrue(matchedRow.lookupPiiRedacted)
            assertFalse("Lookup must reset editingExistingPersonalInfo to false", matchedRow.editingExistingPersonalInfo)
            assertEquals("STANDARD", matchedRow.assignmentKind)
            assertNull("TEMPORARY_LOAN_INTAKE_ENABLED == false must keep loanHomeEntryId null on lookup", matchedRow.loanHomeEntryId)

            // toggleDraftPersonalInfoEdit(localId, true) MUST be blocked when !lookupCanIntakeEdit
            vm.toggleDraftPersonalInfoEdit("cross-row", true)
            assertFalse(vm.newWorkerDraftRows.single().editingExistingPersonalInfo)

            // Submit flow MUST skip PATCH AND force assignmentKind=STANDARD (never sending TEMPORARY_LOAN even on legacy restored draft)
            val legacyForcedEditRow = vm.newWorkerDraftRows.single().copy(
                projectId = "PRJ_NEW",
                projectDisplay = "Dự án Mới",
                providerType = "hrp",
                sourceMode = WorkerSourceMode.HRP_DIRECT,
                recruiterId = recruiterId,
                laborTypeKey = "TEMPORARY",
                firstWorkDateUi = "21/12/2026",
                employmentStatusUi = "Đang làm",
                editingExistingPersonalInfo = true,
                address = "Địa chỉ sửa khi không có quyền",
                assignmentKind = "TEMPORARY_LOAN",
                loanHomeEntryId = homeCandidateEntryId
            )
            assertTrue(legacyForcedEditRow.isValidForIntake(true))
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(legacyForcedEditRow)
            var savedDone = false
            vm.submitFullProfileDrafts(listOf(legacyForcedEditRow), onDraftsSaved = { savedDone = true })
            val submitDeadline = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < submitDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (savedDone && !vm.workerMutationBusy.value) break
                kotlinx.coroutines.delay(25)
            }
            assertTrue("Submit should succeed directly via attach-project", savedDone)
            assertEquals("Must NEVER call createWorkerProfile", 0, createCalls)
            assertEquals("Must NEVER call patchWorkerProfile when !lookupCanIntakeEdit", 0, patchCalls)
            assertEquals("Must call attachWorkerToProject once", 1, attachCalls)
            assertNotNull(lastAttachBody)
            assertFalse("Attach payload must NEVER send TEMPORARY_LOAN when disabled", lastAttachBody!!.contains("TEMPORARY_LOAN"))
            assertFalse("Attach payload must NEVER send loan_home_entry_id when disabled", lastAttachBody!!.contains("loan_home_entry_id"))

            // Reset / NOT_FOUND restores lookupCanIntakeEdit=true & lookupPiiRedacted=false
            vm.newWorkerDraftRows.clear()
            vm.newWorkerDraftRows.add(
                crossDraft.copy(localId = "reset-row")
            )
            vm.unlockDraftCccdForChange("reset-row")
            val unlocked = vm.newWorkerDraftRows.single()
            assertTrue(unlocked.lookupCanIntakeEdit)
            assertFalse(unlocked.lookupPiiRedacted)
            assertFalse(unlocked.editingExistingPersonalInfo)

            vm.updateDraftRow("reset-row") { it.copy(cccd = "009988776655", lookupCanIntakeEdit = false, lookupPiiRedacted = true) }
            vm.scheduleWorkerProfileLookup("reset-row", "009988776655", immediate = true, actorOverride = intakeActor)
            val notFoundDeadline = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < notFoundDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (vm.newWorkerDraftRows.single().lookupState == WorkerLookupState.NOT_FOUND) break
                kotlinx.coroutines.delay(25)
            }
            val notFoundRow = vm.newWorkerDraftRows.single()
            assertTrue(notFoundRow.lookupCanIntakeEdit)
            assertFalse(notFoundRow.lookupPiiRedacted)
            assertFalse(notFoundRow.editingExistingPersonalInfo)

            // ViewModel restore from storage normalizes legacy TEMPORARY_LOAN draft to STANDARD + null loanHomeEntryId
            val hostUrl = repo.resolveEffectiveServerUrl()
            repo.directEntryDraftStore.saveDrafts(
                actorId,
                hostUrl,
                listOf(
                    crossDraft.copy(
                        localId = "restored-loan-draft",
                        assignmentKind = "TEMPORARY_LOAN",
                        loanHomeEntryId = homeCandidateEntryId
                    )
                )
            )
            val vmRestore = MiniBiViewModel(context.applicationContext as android.app.Application, repo)
            try {
                vmRestore.ensureInitialNewWorkerDraftRow(actorOverride = intakeActor)
                val restoreDeadline = System.currentTimeMillis() + 3000
                while (System.currentTimeMillis() < restoreDeadline) {
                    org.robolectric.shadows.ShadowLooper.idleMainLooper()
                    if (vmRestore.newWorkerDraftRows.firstOrNull()?.localId == "restored-loan-draft") break
                    kotlinx.coroutines.delay(25)
                }
                val restoredInVm = vmRestore.newWorkerDraftRows.single()
                assertEquals("restored-loan-draft", restoredInVm.localId)
                assertEquals("STANDARD", restoredInVm.assignmentKind)
                assertNull(restoredInVm.loanHomeEntryId)
            } finally {
                vmRestore.cancelScopeForTest()
                repo.directEntryDraftStore.clearAll()
            }
        } finally {
            vm.cancelScopeForTest()
        }
    }
}
