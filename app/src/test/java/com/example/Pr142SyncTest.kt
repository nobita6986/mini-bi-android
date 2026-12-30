package com.example

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssetHoldingsContract
import com.example.data.AssetHoldingsService
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CookieCipher
import com.example.data.CreateSalaryAdvanceValidationResult
import com.example.data.CrmPushContract
import com.example.data.CrmPushNotificationManager
import com.example.data.DirectEntryContract
import com.example.data.HomeContract
import com.example.data.LeaveContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.NewWorkerEntryDraft
import com.example.data.RecruitmentPostCandidateSection
import com.example.data.RecruitmentPostCompensationSection
import com.example.data.RecruitmentPostContentInput
import com.example.data.RecruitmentPostContext
import com.example.data.RecruitmentPostContextIndustrialParkOption
import com.example.data.RecruitmentPostContextLaborTypeOption
import com.example.data.RecruitmentPostContextProvinceOption
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostDocumentsSection
import com.example.data.RecruitmentPostGeneralInput
import com.example.data.RecruitmentPostProjectSummary
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceWorkerOption
import com.example.data.StagedDocumentRef
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpImageLightboxTransformState
import com.example.ui.components.HrpZoomableImageLightboxDialog
import com.example.ui.screens.MyAssetsBottomSheet
import com.example.ui.screens.MyAssetsHomeSummaryCard
import com.example.ui.screens.RecruitmentPostDetailDialog
import com.example.ui.screens.RecruitmentPostEditorDialog
import com.example.ui.screens.RecruitmentPostEditorMode
import com.example.ui.screens.WorkerEntryDetailDialog
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1200dp-xxhdpi")
class Pr142SyncTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private val tempFiles = mutableListOf<File>()
    private val activeViewModels = mutableListOf<MiniBiViewModel>()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        CrmPushNotificationManager.clearStateForTest()
    }

    @After
    fun tearDown() {
        activeViewModels.forEach { runCatching { it.cancelScopeForTest() } }
        activeViewModels.clear()
        CrmPushNotificationManager.clearStateForTest()
        database.close()
        runCatching { server.shutdown() }
        tempFiles.forEach { runCatching { it.delete() } }
        tempFiles.clear()
    }

    private fun newTempFile(prefix: String): File =
        File(app.cacheDir, "${prefix}_${System.nanoTime()}.enc").also { tempFiles.add(it) }

    private fun createTestCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
        override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
    }

    private fun seedSessionCookie(repo: MiniBiRepository, targetServer: MockWebServer) {
        repo.cookieJar.saveFromResponse(
            targetServer.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_pr142_test")
                    .hostOnlyDomain(targetServer.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
    }

    private fun buildRepository(): MiniBiRepository {
        val baseUrl = server.url("/").toString().trimEnd('/')
        return MiniBiRepository(
            context = app,
            database = database,
            defaultServerUrl = baseUrl,
            allowDebugUrlOverride = true,
            cookieStorageFile = newTempFile("cookies"),
            preferencesStorageFile = newTempFile("prefs.preferences_pb"),
            cookieCipher = createTestCipher()
        )
    }

    // =========================================================================
    // 1. [P0] Alphanumeric Bank Account Numbers (`^[A-Za-z0-9]{1,64}$`)
    // =========================================================================

    @Test
    fun `area1 alphanumericBankAccount acceptsLettersAndDigits rejectsSpacesAccentsEmptyAndOver64`() {
        val expectedErrVi =
            "Số tài khoản chỉ gồm chữ cái không dấu và chữ số (1–64 ký tự, không chứa dấu cách)."

        // Valid alphanumeric account numbers (1..64 ASCII letters + digits)
        assertTrue(DirectEntryContract.isValidPaymentAccountNumber("AB12345678"))
        assertTrue(DirectEntryContract.isValidPaymentAccountNumber("001234567890"))
        assertTrue(DirectEntryContract.isValidPaymentAccountNumber("vcb9988abcXYZ"))
        assertTrue(DirectEntryContract.isValidPaymentAccountNumber("A".repeat(64)))

        // Sanitizer preserves ASCII letters & digits up to 64 chars and strips spaces/accents/symbols
        assertEquals(
            "AB12345678xyz",
            DirectEntryContract.sanitizePaymentAccountNumberInput("AB 123-456_78xyz!@#ăđ")
        )
        assertEquals(64, DirectEntryContract.sanitizePaymentAccountNumberInput("Z9".repeat(40)).length)

        // Invalid: empty, spaces, Vietnamese accents, punctuation, > 64 chars
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber(""))
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber("   "))
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber("AB 123456"))
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber("Việt123456"))
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber("AB-123456"))
        assertFalse(DirectEntryContract.isValidPaymentAccountNumber("A".repeat(65)))

        // Change proposal accepts AB12345678 and rejects spaces/accents/>64 with exact Vietnamese message
        val validProposal = DirectEntryContract.buildPaymentChangeProposal(
            state = "provided",
            accountNumber = "AB12345678",
            bankId = "VCB",
            accountHolderName = "NGUYEN VAN A"
        )
        assertEquals("AB12345678", validProposal.getString("account_number"))

        for (badAcc in listOf("AB 12345", "Đ123456", "A".repeat(65))) {
            val err = runCatching {
                DirectEntryContract.buildPaymentChangeProposal("provided", badAcc, "VCB", "NGUYEN VAN A")
            }.exceptionOrNull() as? BackendApiException
            assertNotNull("Expected failure for '$badAcc'", err)
            assertEquals("PAYMENT_INVALID", err!!.backendCode)
            assertEquals(expectedErrVi, err.message)
        }

        // Intake metadata payment & draft validation
        val metaObj = DirectEntryContract.buildAccountMetadataPayment(
            accountNumber = "VPB0987654321A",
            bankName = "VPBank",
            accountHolderName = "TRAN THI B"
        ) as JSONObject
        assertEquals("VPB0987654321A", metaObj.getString("account_number"))

        val metaBadErr = runCatching {
            DirectEntryContract.buildAccountMetadataPayment("VPB 098", "VPBank", "TRAN THI B")
        }.exceptionOrNull() as? BackendApiException
        assertNotNull(metaBadErr)
        assertEquals(expectedErrVi, metaBadErr!!.message)

        val baseDraft = NewWorkerEntryDraft(
            localId = "d1",
            projectId = "PRJ_01",
            providerType = "hrp",
            recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            laborTypeKey = "TEMPORARY",
            firstWorkDateUi = "20/12/2026",
            fullName = "Nguyễn Văn A",
            cccd = "001099012345"
        )
        assertTrue(baseDraft.copy(bankAccountNumber = "AB12345678").isValid)
        assertFalse(baseDraft.copy(bankAccountNumber = "AB 123456").isValid)
        assertFalse(baseDraft.copy(bankAccountNumber = "Ắ123456").isValid)

        // Direct edit payment patch & field validator
        val baseline = DirectEntryContract.parseEntryDetailResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "11111111-2222-4333-8444-555555555555",
                    "submission_id": "66666666-7777-4888-8999-000000000000",
                    "version": 2,
                    "project_id": "PRJ_01",
                    "first_work_date": "2026-12-01",
                    "employee_code": "hrp-2026-000123",
                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                    "team_id": "TEAM_01",
                    "provider_type": "hrp",
                    "labor_type": "TEMPORARY",
                    "labor_type_display": "Thời vụ",
                    "worker_details": { "display_name": "Nguyễn Văn A" },
                    "payment": { "state": "omitted" },
                    "employment_status": { "status": "ON", "effective_date": "2026-12-01", "version": 1 }
                  }
                }
                """.trimIndent()
            )
        )
        val directPatch = DirectEntryContract.buildDirectEditPaymentPatch(
            baseline = baseline,
            accountNumber = "TCB998877AA",
            bankId = "TCB",
            bankQueryText = "Techcombank",
            accountHolderName = "NGUYEN VAN A"
        )
        assertNotNull(directPatch)
        assertEquals("TCB998877AA", directPatch!!.getString("account_number"))

        val initForm = DirectEntryContract.createInitialDirectEditFormInput(baseline)
        assertTrue(DirectEntryContract.validateDirectEditFormFields(baseline, initForm.copy(accountNumber = "AB12345678")).isEmpty())
        val formErrors = DirectEntryContract.validateDirectEditFormFields(baseline, initForm.copy(accountNumber = "AB 123"))
        assertEquals(expectedErrVi, formErrors["account_number"])
    }

    // =========================================================================
    // 2. [P0/P1] Salary Advance Sync (Migrations #387 & #389)
    // =========================================================================

    @Test
    fun `area2 salaryAdvance recentOff31d workerCode creatorFilter bankQr confirmDisbursed andHistoryEvidencePreview`() {
        // A. Context with request_creators + request list query building with created_by_user_id
        val ctx = SalaryAdvanceContract.parseActorContext(
            JSONObject(
                """
                {
                  "app_user_id": "pm-01",
                  "display_name": "QLDA A",
                  "is_project_manager": true,
                  "is_project_accountant": true,
                  "is_supervisory_viewer": false,
                  "is_full_admin": false,
                  "is_bod": false,
                  "authorization_date": "2026-12-25",
                  "managed_projects": [
                    { "project_id": "PRJ_01", "display_name": "Dự án 01", "active": true, "has_active_accountant": true }
                  ],
                  "request_creators": [
                    { "user_id": "u-pm-1", "display_name": "Nguyễn QLDA 1" },
                    { "user_id": "u-pm-2", "display_name": "Trần QLDA 2" }
                  ]
                }
                """.trimIndent()
            )
        )
        assertEquals(2, ctx.requestCreators.size)
        assertEquals("u-pm-1", ctx.requestCreators[0].userId)
        assertEquals("Nguyễn QLDA 1", ctx.requestCreators[0].displayName)

        val pathWithCreator = SalaryAdvanceContract.buildRequestListPath(
            queue = "PM",
            projectFilter = "PRJ_01",
            createdByUserId = "u-pm-2"
        )
        assertTrue(pathWithCreator.contains("created_by_user_id=u-pm-2"))

        val pathAllCreators = SalaryAdvanceContract.buildRequestListPath(
            queue = "PM",
            projectFilter = "PRJ_01",
            createdByUserId = "ALL"
        )
        assertFalse(pathAllCreators.contains("created_by_user_id="))

        // B. Workers OFF <= 31 days vs OFF > 31 days vs Vendor vs UNCONFIRMED + worker_code search
        val workerListRes = SalaryAdvanceContract.parseWorkerListResponse(
            JSONObject(
                """
                {
                  "project_id": "PRJ_01",
                  "has_more": false,
                  "next_cursor": null,
                  "workers": [
                    {
                      "worker_entry_id": "w-on",
                      "employee_code": "hrp-2026-000101",
                      "worker_code": "NLD-0001234",
                      "display_name": "Nguyễn Đang Làm",
                      "employment_status": "ON",
                      "provider_type": "hrp",
                      "first_work_date": "2026-10-01",
                      "has_portrait": true,
                      "is_eligible": true,
                      "ineligible_reasons": [],
                      "bank_transfer_eligible": true
                    },
                    {
                      "worker_entry_id": "w-off-recent",
                      "employee_code": "hrp-2026-000102",
                      "worker_code": "NLD-0005678",
                      "display_name": "Lê Nghỉ Gần Đây",
                      "employment_status": "OFF",
                      "off_leave_date": "2026-12-10",
                      "off_days_since_leave": 15,
                      "is_recent_off_eligible": true,
                      "provider_type": "hrp",
                      "first_work_date": "2026-09-01",
                      "has_portrait": true,
                      "is_eligible": true,
                      "ineligible_reasons": [],
                      "bank_transfer_eligible": true
                    },
                    {
                      "worker_entry_id": "w-off-old",
                      "employee_code": "hrp-2026-000103",
                      "worker_code": "NLD-0009999",
                      "display_name": "Phạm Nghỉ Quá 31 Ngày",
                      "employment_status": "OFF",
                      "off_leave_date": "2026-10-01",
                      "off_days_since_leave": 85,
                      "is_recent_off_eligible": false,
                      "provider_type": "hrp",
                      "first_work_date": "2026-06-01",
                      "has_portrait": true,
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_STATUS_OFF"],
                      "bank_transfer_eligible": false
                    },
                    {
                      "worker_entry_id": "w-unconfirmed",
                      "employee_code": "hrp-2026-000104",
                      "display_name": "Trần Chờ Việc",
                      "employment_status": "UNCONFIRMED",
                      "provider_type": "hrp",
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_STATUS_UNCONFIRMED"]
                    },
                    {
                      "worker_entry_id": "w-vendor",
                      "employee_code": "hrp-2026-000105",
                      "display_name": "Hoàng Vendor",
                      "employment_status": "ON",
                      "provider_type": "vendor",
                      "is_eligible": false,
                      "ineligible_reasons": ["WORKER_VENDOR_RECRUITED"]
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        assertEquals(
            listOf("w-on", "w-off-recent"),
            workerListRes.workers.map { it.workerEntryId }
        )
        assertEquals(
            "NLĐ đã nghỉ việc (OFF) quá 31 ngày",
            SalaryAdvanceContract.getWorkerIneligibleReasonLabel("WORKER_STATUS_OFF")
        )

        val recentOffWorker = workerListRes.workers[1]
        assertEquals("NLD-0005678", recentOffWorker.workerCode)
        assertEquals("2026-12-10", recentOffWorker.offLeaveDate)
        assertEquals(15, recentOffWorker.offDaysSinceLeave)
        assertTrue(recentOffWorker.isRecentOffEligible)

        val recentOffElig = SalaryAdvanceContract.describeWorkerEligibility(recentOffWorker)
        assertTrue(recentOffElig.isEligible)
        assertEquals("Đã nghỉ ≤ 31 ngày (nghỉ 10/12/2026)", recentOffElig.statusLabel)
        assertEquals("warning", recentOffElig.badgeTone)

        // Worker picker search matches by worker_code ("NLD-0005678")
        assertTrue(SalaryAdvanceContract.matchesWorkerSearchQuery(recentOffWorker, "NLD-0005678"))
        assertTrue(SalaryAdvanceContract.matchesWorkerSearchQuery(recentOffWorker, "0005678"))
        assertFalse(SalaryAdvanceContract.matchesWorkerSearchQuery(workerListRes.workers[0], "NLD-0005678"))

        // C. Worker History anti-fraud evidence version & exact /evidence/{version}/preview path
        val historyRes = SalaryAdvanceContract.parseWorkerHistoryResponse(
            JSONObject(
                """
                {
                  "worker_entry_id": "w-on",
                  "worker_employee_code": "hrp-2026-000101",
                  "worker_display_name": "Nguyễn Đang Làm",
                  "period_mode": "LAST_30_DAYS",
                  "total_count": 1,
                  "total_amount_vnd": "1500000",
                  "has_more": false,
                  "next_cursor": null,
                  "items": [
                    {
                      "request_id": "hist-req-88",
                      "project_id": "PRJ_01",
                      "project_display_name": "Dự án 01",
                      "worker_entry_id": "w-on",
                      "worker_employee_code": "hrp-2026-000101",
                      "worker_display_name": "Nguyễn Đang Làm",
                      "requested_amount_vnd": "1500000",
                      "payment_method": "BANK_TRANSFER",
                      "request_state": "APPROVED",
                      "evidence_review_state": "REVIEWED",
                      "effective_date": "2026-12-20",
                      "effective_at": "2026-12-20T09:00:00Z",
                      "created_at": "2026-12-20T08:00:00Z",
                      "created_by_display_name": "QLDA A",
                      "current_evidence_version": 3,
                      "evidence_kind": "BANK_TRANSFER_BILL"
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        val histItem = historyRes.items.single()
        assertEquals(3, histItem.currentEvidenceVersion)
        assertEquals("BANK_TRANSFER_BILL", histItem.evidenceKind)
        assertEquals(
            "/api/salary-advance/requests/hist-req-88/evidence/3/preview",
            SalaryAdvanceContract.buildEvidencePhotoPreviewPath(histItem.requestId, histItem.currentEvidenceVersion!!)
        )

        // D. worker_bank_qr + CONFIRM_DISBURSED + DISBURSEMENT_CONFIRMED parsing & action request
        assertEquals(
            "/api/salary-advance/requests/req-900/bank-qr?doc=doc-qr-77",
            SalaryAdvanceContract.buildWorkerBankQrPreviewPath("req-900", "doc-qr-77")
        )
        assertEquals("Xác nhận đã chi tiền", SalaryAdvanceContract.eventTypeLabel("DISBURSEMENT_CONFIRMED"))
        assertEquals("success", SalaryAdvanceContract.eventTypeTone("DISBURSEMENT_CONFIRMED"))

        val repo = buildRepository()
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "data": {
                    "replayed": false,
                    "request": {
                      "request_id": "req-900",
                      "project_id": "PRJ_01",
                      "project_display_name": "Dự án 01",
                      "worker_entry_id": "w-on",
                      "worker_employee_code": "hrp-2026-000101",
                      "worker_display_name": "Nguyễn Đang Làm",
                      "requested_amount_vnd": "2000000",
                      "payment_method": "BANK_TRANSFER",
                      "initial_content": "Ứng lương tháng 12",
                      "request_state": "APPROVED",
                      "evidence_review_state": "NOT_UPLOADED",
                      "version": 4,
                      "created_by_user_id": "pm-01",
                      "created_by_display_name": "QLDA A",
                      "worker_bank_qr": {
                        "document_id": "doc-qr-77",
                        "version": 2,
                        "mime_type": "image/png",
                        "size_bytes": 45120
                      },
                      "can_confirm_disbursed": false,
                      "disbursed_by_user_id": "acc-01",
                      "disbursed_by_display_name": "Kế toán Minh",
                      "disbursed_at": "2026-12-25T10:15:00Z",
                      "disbursed_note": "Đã chuyển khoản Vietcombank",
                      "allowed_actions": {
                        "can_upload_evidence": true,
                        "can_reject": false
                      },
                      "last_activity_at": "2026-12-25T10:15:00Z",
                      "created_at": "2026-12-25T08:00:00Z",
                      "updated_at": "2026-12-25T10:15:00Z"
                    },
                    "events": [
                      {
                        "event_id": "ev-disb-1",
                        "event_seq": 3,
                        "event_type": "DISBURSEMENT_CONFIRMED",
                        "actor_user_id": "acc-01",
                        "actor_display_name": "Kế toán Minh",
                        "actor_role": "PROJECT_ACCOUNTANT",
                        "from_request_state": "APPROVED",
                        "to_request_state": "APPROVED",
                        "from_evidence_review_state": "NOT_UPLOADED",
                        "to_evidence_review_state": "NOT_UPLOADED",
                        "message_text": "Đã chuyển khoản Vietcombank",
                        "created_at": "2026-12-25T10:15:00Z"
                      }
                    ],
                    "evidence_versions": []
                  }
                }
                """.trimIndent()
            )
        )

        val updatedDetail = runBlocking {
            repo.salaryAdvanceService.submitTransitionAction(
                requestId = "req-900",
                action = "CONFIRM_DISBURSED",
                expectedVersion = 3,
                messageText = "Đã chuyển khoản Vietcombank",
                idempotencyKey = "sa-act-confirm-001"
            )
        }
        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/salary-advance/requests/req-900/actions", recorded.path)
        assertEquals("sa-act-confirm-001", recorded.getHeader("Idempotency-Key"))
        val sentBody = JSONObject(recorded.body.readUtf8())
        assertEquals("CONFIRM_DISBURSED", sentBody.getString("action"))
        assertEquals(3, sentBody.getInt("expected_version"))
        assertEquals("Đã chuyển khoản Vietcombank", sentBody.getString("message_text"))
        assertEquals("sa-act-confirm-001", sentBody.getString("idempotency_key"))
        assertFalse("CONFIRM_DISBURSED must NOT emit forbidden 'note' key", sentBody.has("note"))

        assertEquals("doc-qr-77", updatedDetail.request.workerBankQr?.documentId)
        assertEquals(2, updatedDetail.request.workerBankQr?.version)
        assertEquals("image/png", updatedDetail.request.workerBankQr?.mimeType)
        assertEquals(45120L, updatedDetail.request.workerBankQr?.sizeBytes)
        assertFalse(updatedDetail.request.canConfirmDisbursed)
        assertEquals("Kế toán Minh", updatedDetail.request.disbursedByDisplayName)
        assertEquals("2026-12-25T10:15:00Z", updatedDetail.request.disbursedAt)
        assertEquals("Đã chuyển khoản Vietcombank", updatedDetail.request.disbursedNote)
        assertTrue(updatedDetail.request.allowedActions.canUploadEvidence)
        assertEquals("DISBURSEMENT_CONFIRMED", updatedDetail.events.single().eventType)

        // E. Accountant / Supervisory context, evidence review endpoint, and Home on-demand openSalaryAdvanceDialog
        val pureAccountantCtx = SalaryAdvanceContract.parseActorContext(
            JSONObject(
                """
                {
                  "app_user_id": "acc-only-01",
                  "display_name": "Kế Toán Dự Án",
                  "authorization_date": "2026-12-25",
                  "is_project_manager": false,
                  "is_project_accountant": true,
                  "is_supervisory_viewer": true,
                  "managed_projects": [],
                  "accountant_projects": [
                    { "project_id": "PRJ_ACC_1", "display_name": "Dự án KT 1", "active": true }
                  ],
                  "supervisory_projects": [
                    { "project_id": "PRJ_SUP_1", "display_name": "Dự án Giám sát 1", "active": true }
                  ],
                  "badge_counts": { "pm": 0, "accountant": 4, "supervisory": 2 }
                }
                """.trimIndent()
            )
        )
        assertFalse(SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(pureAccountantCtx))
        assertTrue(SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(pureAccountantCtx))
        assertEquals(listOf("ACCOUNTANT", "SUPERVISORY"), SalaryAdvanceContract.availableQueues(pureAccountantCtx))
        assertEquals("ACCOUNTANT", SalaryAdvanceContract.resolveDefaultQueue(pureAccountantCtx))
        assertEquals("SUPERVISORY", SalaryAdvanceContract.resolveDefaultQueue(pureAccountantCtx, "SUPERVISORY"))
        assertEquals(4, pureAccountantCtx.badgeCounts.accountant)
        assertEquals(2, pureAccountantCtx.badgeCounts.supervisory)

        val expectedReviewAllowedKeys = setOf(
            "expected_version",
            "evidence_version",
            "decision",
            "evidence_kind",
            "expected_worker_portrait_document_id",
            "expected_worker_portrait_version",
            "note",
            "idempotency_key"
        )
        val cashReviewedPayload = SalaryAdvanceContract.buildReviewEvidencePayload(
            expectedVersion = 4,
            evidenceVersion = 2,
            evidenceKind = "CASH_HANDOVER_PHOTO",
            expectedWorkerPortraitDocumentId = "11111111-2222-4333-8444-555555555599",
            expectedWorkerPortraitVersion = 1,
            decision = "REVIEWED",
            note = "Đối chiếu khớp ảnh chân dung",
            idempotencyKey = "sa-ev-rev-001"
        )
        assertEquals(expectedReviewAllowedKeys, cashReviewedPayload.keys().asSequence().toSet())
        assertFalse(cashReviewedPayload.has("expected_evidence_version"))
        assertEquals(4, cashReviewedPayload.getInt("expected_version"))
        assertEquals(2, cashReviewedPayload.getInt("evidence_version"))
        assertEquals("CASH_HANDOVER_PHOTO", cashReviewedPayload.getString("evidence_kind"))
        assertEquals("11111111-2222-4333-8444-555555555599", cashReviewedPayload.getString("expected_worker_portrait_document_id"))
        assertEquals(1, cashReviewedPayload.getInt("expected_worker_portrait_version"))
        assertEquals("REVIEWED", cashReviewedPayload.getString("decision"))
        assertEquals("Đối chiếu khớp ảnh chân dung", cashReviewedPayload.getString("note"))
        assertEquals("sa-ev-rev-001", cashReviewedPayload.getString("idempotency_key"))

        val cashRetakeRequiredPayload = SalaryAdvanceContract.buildReviewEvidencePayload(
            expectedVersion = 4,
            evidenceVersion = 2,
            evidenceKind = "CASH_HANDOVER_PHOTO",
            expectedWorkerPortraitDocumentId = "11111111-2222-4333-8444-555555555599",
            expectedWorkerPortraitVersion = 1,
            decision = "RETAKE_REQUIRED",
            note = "Ảnh bị mờ mặt NLĐ, vui lòng chụp lại rõ mặt",
            idempotencyKey = "sa-ev-rev-002"
        )
        assertEquals(expectedReviewAllowedKeys, cashRetakeRequiredPayload.keys().asSequence().toSet())
        assertEquals("RETAKE_REQUIRED", cashRetakeRequiredPayload.getString("decision"))
        assertEquals("Ảnh bị mờ mặt NLĐ, vui lòng chụp lại rõ mặt", cashRetakeRequiredPayload.getString("note"))

        val bankReceiptReviewedPayload = SalaryAdvanceContract.buildReviewEvidencePayload(
            expectedVersion = 5,
            evidenceVersion = 1,
            evidenceKind = "BANK_TRANSFER_RECEIPT",
            expectedWorkerPortraitDocumentId = "11111111-2222-4333-8444-555555555599",
            expectedWorkerPortraitVersion = 3,
            decision = "REVIEWED",
            note = null,
            idempotencyKey = "sa-ev-rev-003"
        )
        assertEquals(expectedReviewAllowedKeys, bankReceiptReviewedPayload.keys().asSequence().toSet())
        assertEquals("BANK_TRANSFER_RECEIPT", bankReceiptReviewedPayload.getString("evidence_kind"))
        assertTrue(
            "BANK_TRANSFER_RECEIPT MUST emit JSONObject.NULL for expected_worker_portrait_document_id",
            bankReceiptReviewedPayload.isNull("expected_worker_portrait_document_id")
        )
        assertTrue(
            "BANK_TRANSFER_RECEIPT MUST emit JSONObject.NULL for expected_worker_portrait_version",
            bankReceiptReviewedPayload.isNull("expected_worker_portrait_version")
        )
        assertTrue(bankReceiptReviewedPayload.isNull("note"))

        // Pure Project Accountant without WORKERS tab tapping Home /salary-advances before context loads
        val accUserUuid = "aaaaaaaa-1111-4222-8333-444444444401"
        val accServer = MockWebServer()
        val capturedAccPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        accServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val p = request.path.orEmpty()
                capturedAccPaths.add(p)
                return when {
                    p.startsWith("/api/auth/session") || p.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$accUserUuid","display_name":"Kế Toán Dự Án","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    p == "/api/salary-advance/context" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"app_user_id":"$accUserUuid","display_name":"Kế Toán Dự Án","authorization_date":"2026-12-25","is_project_manager":false,"is_project_accountant":true,"is_supervisory_viewer":false,"managed_projects":[],"accountant_projects":[{"project_id":"PRJ_ACC_1","display_name":"Dự án KT 1","active":true}],"badge_counts":{"pm":0,"accountant":3,"supervisory":0}}}"""
                        )
                    p.startsWith("/api/salary-advance/requests?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"requests":[],"has_more":false,"next_cursor":null,"badge_count":3}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }
        accServer.start()
        try {
            val accRepo = MiniBiRepository(
                context = app,
                database = database,
                defaultServerUrl = accServer.url("/").toString().trimEnd('/'),
                allowDebugUrlOverride = true,
                cookieStorageFile = newTempFile("acc_cookies"),
                preferencesStorageFile = newTempFile("acc_prefs.preferences_pb"),
                cookieCipher = createTestCipher()
            )
            seedSessionCookie(accRepo, accServer)
            val accVm = MiniBiViewModel(app, accRepo)
            activeViewModels.add(accVm)
            var waitLoops = 0
            while ((accVm.sessionBootstrapping.value || accVm.currentActor.value == null) && waitLoops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                waitLoops++
            }
            assertNull("Context starts null before first tap on Home", accVm.salaryAdvanceContext.value)
            accVm.openSalaryAdvanceDialog(initialTab = "LIST", preferredQueue = "ACCOUNTANT")
            waitLoops = 0
            while ((!accVm.salaryAdvanceDialogOpen.value || accVm.salaryAdvanceRequestsLoading.value) && waitLoops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                waitLoops++
            }
            assertTrue("First tap on Home loads context on demand and opens workspace", accVm.salaryAdvanceDialogOpen.value)
            assertEquals("ACCOUNTANT", accVm.salaryAdvanceActiveQueue.value)
            assertEquals("LIST", accVm.salaryAdvanceWorkspaceTab.value)
            assertTrue(capturedAccPaths.any { it.startsWith("/api/salary-advance/requests?queue=ACCOUNTANT") })
        } finally {
            runCatching { accServer.shutdown() }
        }
    }

    // =========================================================================
    // 3. [P1] Direct Entry `BANK_QR`, `leave_date` / `leave_reason`, & `admin-delete`
    // =========================================================================

    @Test
    fun `area3 directEntry bankQrMimeValidation leaveDateParsing adminDeleteAndErrorMappings`() {
        val repo = buildRepository()
        val entryId = "11111111-2222-4333-8444-555555555555"
        val docQrId = "dddddddd-1111-4222-8333-444444444499"

        // 1. BANK_QR is excluded from legacy staging (`ALLOWED_STAGE_DOCUMENT_TYPES` / `document_stage_ids`)
        //    and accepted for post-entry R2 upload & direct edit (`ALLOWED_ENTRY_DOCUMENT_TYPES`, JPEG/PNG only)
        assertFalse("BANK_QR" in DirectEntryContract.ALLOWED_STAGE_DOCUMENT_TYPES)
        assertTrue("BANK_QR" in DirectEntryContract.ALLOWED_ENTRY_DOCUMENT_TYPES)
        assertTrue(DirectEntryContract.isImageOnlyDocumentType("BANK_QR"))
        val bankQrSpec = DirectEntryContract.DIRECT_EDIT_DOCUMENT_TYPES.firstOrNull { it.type == "BANK_QR" }
        assertNotNull(bankQrSpec)
        assertEquals("Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)", bankQrSpec!!.label)
        assertEquals(listOf("image/jpeg", "image/png"), bankQrSpec.acceptMimeTypes)

        val batchPayloadWithQrStage = DirectEntryContract.buildFullProfileV12Payload(
            listOf(
                NewWorkerEntryDraft(
                    localId = "d-qr-1",
                    projectId = "11111111-2222-4333-8444-555555555511",
                    providerType = "hrp",
                    recruiterId = "22222222-3333-4444-8555-666666666622",
                    laborTypeKey = "TEMPORARY",
                    firstWorkDateUi = "25/12/2026",
                    fullName = "Trần Văn B",
                    cccd = "012345678902",
                    cccdFrontStage = StagedDocumentRef(
                        stageId = "33333333-4444-4555-8666-777777777733",
                        documentType = "CCCD_FRONT",
                        fileName = "front.jpg",
                        mimeType = "image/jpeg",
                        sizeBytes = 1024L
                    ),
                    bankQrStage = StagedDocumentRef(
                        stageId = "44444444-5555-4666-8777-888888888844",
                        documentType = "BANK_QR",
                        fileName = "qr.png",
                        mimeType = "image/png",
                        sizeBytes = 1024L
                    )
                )
            )
        )
        val builtDocStages = batchPayloadWithQrStage.getJSONArray("rows").getJSONObject(0)
            .getJSONObject("document_stage_ids")
        assertTrue(builtDocStages.has("CCCD_FRONT"))
        assertFalse("full-profile document_stage_ids must NOT send BANK_QR", builtDocStages.has("BANK_QR"))

        runBlocking {
            val legacyStageReject = runCatching {
                repo.directEntryService.uploadStageBytes(
                    documentType = "BANK_QR",
                    fileBytes = byteArrayOf(1, 2, 3),
                    fileName = "qr.png",
                    mimeType = "image/png"
                )
            }.exceptionOrNull() as? BackendApiException
            assertNotNull(legacyStageReject)
            assertEquals("DOCUMENT_TYPE_INVALID", legacyStageReject!!.backendCode)

            val pdfRejectPrepare = runCatching {
                repo.directEntryService.prepareLocalAttachmentBytes(
                    documentType = "BANK_QR",
                    rawBytes = "%PDF-1.4 test".toByteArray(),
                    fileName = "qr.pdf",
                    mimeType = "application/pdf"
                )
            }.exceptionOrNull() as? BackendApiException
            assertNotNull(pdfRejectPrepare)
            assertEquals("DOCUMENT_MIME_INVALID", pdfRejectPrepare!!.backendCode)

            val pdfRejectEntryUpload = runCatching {
                repo.directEntryService.uploadDocumentToEntry(
                    entryId = entryId,
                    initialEntryVersion = 1,
                    documentType = "BANK_QR",
                    fileBytes = "%PDF-1.4 test".toByteArray(),
                    mimeType = "application/pdf"
                )
            }.exceptionOrNull() as? BackendApiException
            assertNotNull(pdfRejectEntryUpload)
            assertEquals("DOCUMENT_MIME_INVALID", pdfRejectEntryUpload!!.backendCode)

            val directEditPdfRes = repo.directEntryService.uploadDirectEditDocument(
                entryId = entryId,
                expectedEntryVersion = 2,
                documentType = "BANK_QR",
                fileBytes = "%PDF-1.4 test".toByteArray(),
                mimeType = "application/pdf"
            )
            assertFalse(directEditPdfRes.ok)
            assertEquals("DOCUMENT_MIME_INVALID", directEditPdfRes.code)

            val oversizedReject = runCatching {
                repo.directEntryService.uploadDocumentToEntry(
                    entryId = entryId,
                    initialEntryVersion = 1,
                    documentType = "BANK_QR",
                    fileBytes = ByteArray((10 * 1024 * 1024) + 1),
                    mimeType = "image/png"
                )
            }.exceptionOrNull() as? BackendApiException
            assertNotNull(oversizedReject)
            assertEquals("DOCUMENT_SIZE_INVALID", oversizedReject!!.backendCode)

            val validPngBytes = byteArrayOf(
                0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x00,
                0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
            )
            val preparedPng = repo.directEntryService.prepareLocalAttachmentBytes(
                documentType = "BANK_QR",
                rawBytes = validPngBytes,
                fileName = "vietqr.png",
                mimeType = "image/png"
            )
            assertEquals("BANK_QR", preparedPng.documentType)
            assertEquals("image/png", preparedPng.mimeType)
            repo.directEntryService.deleteLocalAttachmentRef(preparedPng)
        }

        // 2. Worker directory + entry detail parse explicit leave_date, leave_reason, BANK_QR, and can_admin_delete_episode
        val dirPage = DirectEntryContract.parseWorkerDirectoryPage(
            JSONObject(
                """
                {
                  "ok": true,
                  "scope": "all",
                  "page_size": 25,
                  "has_more": false,
                  "next_cursor": null,
                  "authorization_date": "2026-12-25",
                  "items": [
                    {
                      "entry_id": "$entryId",
                      "entry_version": 5,
                      "submission_state": "SUBMITTED",
                      "employee_code": "hrp-2026-000555",
                      "display_name": "Vũ Văn Nghỉ Việc",
                      "project_id": "PRJ_01",
                      "project_display": "Dự án 01",
                      "first_work_date": "2026-11-01",
                      "labor_type": "TEMPORARY",
                      "labor_type_display": "Thời vụ",
                      "employment_status": "OFF",
                      "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                      "recruiter_display": "Tuyển dụng 1",
                      "can_admin_delete_episode": true,
                      "allowed_actions": { "view": true, "direct_edit": true }
                    }
                  ]
                }
                """.trimIndent()
            ),
            requestedScope = "all"
        )
        assertTrue(dirPage.items.single().canAdminDeleteEpisode)
        assertTrue(dirPage.items.single().allowedActions.canAdminDeleteEpisode)

        val parsedDetail = DirectEntryContract.parseEntryDetailResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "$entryId",
                    "submission_id": "66666666-7777-4888-8999-000000000000",
                    "version": 5,
                    "project_id": "PRJ_01",
                    "first_work_date": "2026-11-01",
                    "employee_code": "hrp-2026-000555",
                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                    "team_id": "TEAM_01",
                    "provider_type": "hrp",
                    "labor_type": "TEMPORARY",
                    "labor_type_display": "Thời vụ",
                    "can_admin_delete_episode": true,
                    "worker_details": { "display_name": "Vũ Văn Nghỉ Việc" },
                    "employment_status": {
                      "status": "OFF",
                      "effective_date": "2026-12-15",
                      "leave_date": "2026-12-15",
                      "leave_reason": "Về quê có việc gia đình",
                      "version": 2
                    },
                    "documents": [
                      {
                        "document_id": "$docQrId",
                        "document_type": "BANK_QR",
                        "version": 1,
                        "size_bytes": 24500,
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
        assertTrue(parsedDetail.canAdminDeleteEpisode)
        assertEquals("2026-12-15", parsedDetail.employmentLeaveDate)
        assertEquals("Về quê có việc gia đình", parsedDetail.employmentLeaveReason)
        assertEquals(1, parsedDetail.fileVersions["BANK_QR"])
        val parsedQrDoc = parsedDetail.documents.single()
        assertEquals("/api/direct-entry/entries/$entryId/documents/$docQrId/download", parsedQrDoc.previewPath)
        assertEquals("/api/direct-entry/entries/$entryId/documents/$docQrId/download", parsedQrDoc.downloadPath)

        // 3. Admin-delete payload validation, endpoint POST, and all 7 error code mappings
        val shortReasonErr = runCatching {
            DirectEntryContract.buildAdminDeleteEpisodePayload(
                expectedVersion = 5,
                reason = "ab",
                idempotencyKey = "77777777-8888-4999-8aaa-bbbbbbbbbbbb"
            )
        }.exceptionOrNull() as? BackendApiException
        assertEquals("EPISODE_DELETE_REASON_INVALID", shortReasonErr?.backendCode)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"result":{"entry_id":"$entryId","deleted":true,"replayed":true}}"""
            )
        )
        val idemUuid = "77777777-8888-4999-8aaa-bbbbbbbbbbbb"
        val delRes = runBlocking {
            repo.directEntryService.adminDeleteEpisode(
                entryId = entryId,
                expectedVersion = 5,
                reason = "  Nhập nhầm đợt làm việc trùng dự án  ",
                idempotencyKey = idemUuid
            )
        }
        assertTrue(delRes.deleted)
        assertTrue("Must unwrap live backend { ok: true, result: ... } envelope", delRes.replayed)
        val delReq = server.takeRequest()
        assertEquals("POST", delReq.method)
        assertEquals("/api/direct-entry/entries/$entryId/admin-delete", delReq.path)
        assertEquals(idemUuid, delReq.getHeader("Idempotency-Key"))
        val delBody = JSONObject(delReq.body.readUtf8())
        assertEquals(5, delBody.getInt("expected_version"))
        assertEquals("Nhập nhầm đợt làm việc trùng dự án", delBody.getString("reason"))
        assertEquals(idemUuid, delBody.getString("idempotency_key"))

        val expectedErrorMappings = mapOf(
            "EPISODE_HAS_SALARY_ADVANCES" to "Không thể xóa đợt làm việc đã phát sinh yêu cầu ứng lương.",
            "EPISODE_HAS_ACTIVE_LOAN" to "Không thể xóa đợt làm việc đang có điều động tăng cường hoạt động.",
            "EPISODE_HAS_PAYROLL_RECORDS" to "Không thể xóa đợt làm việc đã phát sinh dữ liệu chấm công hoặc bảng lương.",
            "EPISODE_DELETE_REASON_INVALID" to "Vui lòng nhập lý do xóa đợt làm việc từ 3 đến 500 ký tự.",
            "EPISODE_DELETE_FORBIDDEN" to "Bạn không có quyền xóa đợt làm việc này.",
            "EPISODE_ALREADY_DELETED" to "Đợt làm việc này đã được xóa trước đó.",
            "EPISODE_VERSION_CONFLICT" to "Dữ liệu đợt làm việc vừa thay đổi. Hệ thống đã tải lại phiên bản mới nhất.",
            "EPISODE_NOT_FOUND" to "Không tìm thấy đợt làm việc cần xóa trên máy chủ.",
            "EPISODE_NOT_SUBMITTED" to "Chỉ có thể xóa đợt làm việc đã gửi chính thức (SUBMITTED).",
            "EPISODE_DELETE_INVALID_INPUT" to "Dữ liệu yêu cầu xóa đợt làm việc không hợp lệ.",
            "EPISODE_DELETE_UNAVAILABLE" to "Chức năng xóa đợt làm việc tạm thời gián đoạn. Vui lòng thử lại sau."
        )
        expectedErrorMappings.forEach { (code, expectedVi) ->
            val mapped = BackendHttpClient.mapHttpError(409, code, null)
            assertEquals("Mismatch for $code", expectedVi, mapped.message)
        }

        // Compose UI check for OFF leave_date/leave_reason & BoD/Admin delete confirmation dialog
        var capturedDeleteReason: String? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                ) {
                    WorkerEntryDetailDialog(
                        detail = parsedDetail,
                        onDismiss = {},
                        onAdminDeleteEpisode = { r -> capturedDeleteReason = r }
                    )
                }
            }
        }
        composeTestRule.onNodeWithText("Ngày nghỉ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("15/12/2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Về quê có việc gia đình").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_detail_admin_delete_button")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("worker_detail_admin_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_detail_admin_delete_reason_input")
            .performTextReplacement("Xóa đợt tạo nhầm")
        composeTestRule.onNodeWithTag("worker_detail_admin_delete_confirm_button").performClick()
        assertEquals("Xóa đợt tạo nhầm", capturedDeleteReason)
    }

    @Test
    fun `area3 roomMigration11To12 addsCanAdminDeleteEpisodeColumnCleanly`() {
        val dbName = "migration_11_12_${System.nanoTime()}.db"
        val dbFile = app.getDatabasePath(dbName).also {
            it.parentFile?.mkdirs()
            tempFiles.add(it)
            tempFiles.add(File("${it.absolutePath}-wal"))
            tempFiles.add(File("${it.absolutePath}-shm"))
        }
        val sqlDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlDb.execSQL(
            "CREATE TABLE IF NOT EXISTS `attendance_outbox` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `idempotencyKey` TEXT NOT NULL, `appUserId` TEXT NOT NULL, `userDisplayName` TEXT NOT NULL, `latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `accuracyMeters` REAL NOT NULL, `addressHint` TEXT NOT NULL, `photoFilePath` TEXT NOT NULL, `photoUri` TEXT NOT NULL, `photoSha256` TEXT NOT NULL, `clientCapturedAtIso` TEXT NOT NULL, `epochMillis` INTEGER NOT NULL, `timeSource` TEXT NOT NULL, `timeToken` TEXT, `elapsedSinceAnchorMs` INTEGER, `note` TEXT NOT NULL, `syncStatus` TEXT NOT NULL, `statusMessage` TEXT NOT NULL, `backendErrorCode` TEXT, `httpStatusCode` INTEGER, `serverCheckinId` TEXT, `serverBusinessDate` TEXT, `serverSequenceInDay` INTEGER, `serverDailyCount` INTEGER, `serverCapturedAtIso` TEXT, `serverReceivedAtIso` TEXT, `serverTimeSource` TEXT, `serverReplayed` INTEGER, `retryCount` INTEGER NOT NULL)"
        )
        sqlDb.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_work_report_obligations` (`obligationId` TEXT NOT NULL, `templateId` TEXT NOT NULL, `templateCode` TEXT NOT NULL, `templateName` TEXT NOT NULL, `periodType` TEXT NOT NULL, `periodKey` TEXT NOT NULL, `periodStartDate` TEXT NOT NULL, `periodEndDate` TEXT NOT NULL, `dueAtIso` TEXT NOT NULL, `isMandatory` INTEGER NOT NULL, `obligationStatus` TEXT NOT NULL, `submissionId` TEXT, `submissionState` TEXT NOT NULL, `submissionVersion` INTEGER, `obligationVersion` INTEGER NOT NULL, `schemaJsonRaw` TEXT NOT NULL, `payloadJsonRaw` TEXT NOT NULL, `latestReviewDecision` TEXT, `latestReviewReason` TEXT, `submittedAtIso` TEXT, `isOverdue` INTEGER NOT NULL, PRIMARY KEY(`obligationId`))"
        )
        sqlDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cached_worker_directory_rows` (
                `cacheKey` TEXT NOT NULL, `scopeKey` TEXT NOT NULL, `entryId` TEXT NOT NULL,
                `entryVersion` INTEGER NOT NULL, `submissionState` TEXT NOT NULL,
                `employeeCode` TEXT NOT NULL, `displayName` TEXT NOT NULL,
                `projectId` TEXT NOT NULL, `projectDisplay` TEXT NOT NULL,
                `firstWorkDate` TEXT NOT NULL, `laborType` TEXT NOT NULL,
                `laborTypeDisplay` TEXT NOT NULL, `employmentStatus` TEXT NOT NULL,
                `recruiterId` TEXT NOT NULL, `recruiterDisplay` TEXT NOT NULL,
                `paymentSummary` TEXT NOT NULL, `pendingRequestSummary` TEXT NOT NULL,
                `lastDecisionSummary` TEXT NOT NULL, `isProjectManager` INTEGER NOT NULL,
                `canView` INTEGER NOT NULL, `canViewPii` INTEGER NOT NULL,
                `canViewPayment` INTEGER NOT NULL, `canProposeChange` INTEGER NOT NULL,
                `proposeChangeCode` TEXT, `canDirectEdit` INTEGER NOT NULL,
                `providerType` TEXT NOT NULL, `collaboratorId` TEXT,
                `collaboratorDisplayName` TEXT, `workerId` TEXT, `workerCode` TEXT,
                `workerProfileVersion` INTEGER, `intakeConfirmationStatus` TEXT,
                `intakeConfirmedAt` TEXT, `transferSourceEntryId` TEXT,
                `canSelfWithdraw` INTEGER NOT NULL, `assignmentKind` TEXT NOT NULL,
                `loanHomeEntryId` TEXT, `loanHomeProjectName` TEXT,
                `countsForRecruitmentKpi` INTEGER NOT NULL, `activeLoanOutProjectName` TEXT,
                `pendingLoanTargetEntryId` TEXT, `pendingLoanTargetProjectName` TEXT,
                `isBorrowedId` INTEGER NOT NULL, `borrowedHolderFullName` TEXT,
                `borrowedHolderCccdMasked` TEXT, `suggestedOffDate` TEXT,
                `subsequentEpisodeFirstWorkDate` TEXT, `subsequentEpisodeProjectName` TEXT,
                PRIMARY KEY(`cacheKey`)
            )
            """.trimIndent()
        )
        sqlDb.execSQL(
            """
            INSERT INTO cached_worker_directory_rows (
                cacheKey, scopeKey, entryId, entryVersion, submissionState, employeeCode, displayName,
                projectId, projectDisplay, firstWorkDate, laborType, laborTypeDisplay, employmentStatus,
                recruiterId, recruiterDisplay, paymentSummary, pendingRequestSummary, lastDecisionSummary,
                isProjectManager, canView, canViewPii, canViewPayment, canProposeChange, canDirectEdit,
                providerType, canSelfWithdraw, assignmentKind, countsForRecruitmentKpi, isBorrowedId
            ) VALUES (
                'all:e11', 'all', 'e11', 2, 'SUBMITTED', 'hrp-2026-000011', 'Worker V11',
                'p1', 'Proj 1', '2026-12-01', 'TEMPORARY', 'Thời vụ', 'ON',
                'r1', 'Rec 1', '', '', '',
                1, 1, 0, 0, 0, 1,
                'hrp', 0, 'STANDARD', 1, 0
            )
            """.trimIndent()
        )
        sqlDb.version = 11
        sqlDb.close()

        val roomDb = Room.databaseBuilder(app, MiniBiDatabase::class.java, dbName)
            .addMigrations(MiniBiDatabase.MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()
        try {
            val upgraded = roomDb.openHelper.writableDatabase
            upgraded.query("SELECT cacheKey, canAdminDeleteEpisode FROM cached_worker_directory_rows").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("all:e11", c.getString(0))
                assertEquals(0, c.getInt(1))
            }
        } finally {
            roomDb.close()
        }
    }

    // =========================================================================
    // 4 & 5. [P0/P1/P2] Asset Handover Push, Home `my_assets_summary`,
    //        `person-holdings` / `acknowledge` / `notifications`, & Approvals Skip Reason
    // =========================================================================

    @Test
    fun `area4And5 assetFcmPush hostValidation personHoldings acknowledge notifications andSelfApproverSkipReason`() {
        // 1. Asset FCM data-only payload parsing + server_host validation + notification posting
        val pendingPush = CrmPushContract.parseAssetFcmDataPayload(
            mapOf(
                "event_type" to "asset_handover_pending",
                "asset_id" to "ast-001",
                "asset_code" to "TS-LAP-001",
                "holding_id" to "hld-001",
                "title" to "Bàn giao Laptop ThinkPad",
                "body" to "Vui lòng ký nhận bàn giao TS-LAP-001 trên HRP BI.",
                "deep_link_path" to "/assets?tab=my-holdings",
                "server_host" to "bi.hrpartner.vn"
            )
        )
        assertNotNull(pendingPush)
        assertEquals("asset_handover_pending", pendingPush!!.eventType)
        assertEquals("ast-001", pendingPush.assetId)
        assertEquals("TS-LAP-001", pendingPush.assetCode)
        assertEquals("hld-001", pendingPush.holdingId)
        assertTrue(CrmPushContract.doesServerHostMatch(pendingPush.serverHost, "https://bi.hrpartner.vn"))
        assertFalse(CrmPushContract.doesServerHostMatch(pendingPush.serverHost, "https://bi-uat.x-ai.click"))

        val ackPush = CrmPushContract.parseAssetFcmDataPayload(
            mapOf(
                "event_type" to "asset_handover_acknowledged",
                "asset_id" to "ast-001",
                "asset_code" to "TS-LAP-001",
                "server_host" to "https://bi.hrpartner.vn"
            )
        )
        assertNotNull(ackPush)
        assertEquals("asset_handover_acknowledged", ackPush!!.eventType)
        assertNull(CrmPushContract.parseAssetFcmDataPayload(mapOf("event_type" to "crm_inbox_message")))

        val postedNotif = CrmPushNotificationManager.showAssetHandoverNotification(app, pendingPush)
        assertEquals(CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS, postedNotif.channelId)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        val assetNotifId = CrmPushContract.notificationIdForAssetPush(pendingPush)
        assertNotNull(nm.getNotificationChannel(CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS))
        assertNotNull(shadowNm.getNotification(assetNotifId))
        val tapIntent = CrmPushNotificationManager.buildMainActivityAssetIntent(app, pendingPush)
        assertEquals(CrmPushContract.ACTION_OPEN_MY_ASSETS, tapIntent.action)
        assertTrue(tapIntent.getBooleanExtra(CrmPushContract.EXTRA_OPEN_MY_ASSETS, false))
        assertEquals("hld-001", tapIntent.getStringExtra(CrmPushContract.EXTRA_HOLDING_ID))

        // CRM unread_count == 0 sync MUST NOT cancel active Asset Handover notifications; logout purge MUST cancel it
        val crmSyncZeroPayload = CrmPushContract.parseFcmDataPayload(
            mapOf(
                "event_type" to "crm_inbox_sync",
                "unread_count" to "0"
            )
        )!!
        CrmPushNotificationManager.handleInboxSyncEvent(app, crmSyncZeroPayload)
        assertNotNull(
            "CRM unread_count == 0 sync must NOT cancel Asset Handover notifications",
            shadowNm.getNotification(assetNotifId)
        )
        CrmPushNotificationManager.cancelAllCrmNotificationsAndShortcuts(app)
        assertNull(
            "Logout / session purge must cancel Asset Handover notifications",
            shadowNm.getNotification(assetNotifId)
        )

        // 2. Home summary unwraps `my_assets_summary` & Quick Launch exposes `my-assets`
        val homePayload = HomeContract.parseHomeSummaryOrNull(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "generated_at": "2026-12-25T10:00:00Z",
                    "today_vn": "2026-12-25",
                    "actor": { "app_user_id": "u-1", "display_name": "Nhân sự A" },
                    "capabilities": { "allowed_worker_tabs": [] },
                    "cards_status": {},
                    "my_assets_summary": {
                      "active_count": 2,
                      "unacknowledged_count": 1,
                      "total_estimated_value_vnd": 18500000
                    }
                  }
                }
                """.trimIndent()
            )
        )
        assertNotNull(homePayload)
        assertEquals(2, homePayload!!.myAssetsSummary?.activeCount)
        assertEquals(1, homePayload.myAssetsSummary?.unacknowledgedCount)
        assertEquals(18500000L, homePayload.myAssetsSummary?.totalEstimatedValueVnd)
        assertTrue(
            HomeContract.filterZeroLeakEntries(homePayload.capabilities)
                .any { it.entryId == "my-assets" && it.webPath == "/assets?tab=my-holdings" }
        )

        // 3. AssetHoldingsService: person-holdings, acknowledge, notifications, mark read
        val repo = buildRepository()
        val assetService: AssetHoldingsService = repo.assetHoldingsService

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "data": {
                    "person_id": "pers-01",
                    "summary": {
                      "active_count": 2,
                      "unacknowledged_count": 1,
                      "total_estimated_value_vnd": 18500000
                    },
                    "active_holdings": [
                      {
                        "holding_id": "hld-001",
                        "asset_id": "ast-001",
                        "asset_code": "TS-LAP-001",
                        "display_name": "Laptop ThinkPad T14",
                        "asset_class": "PHYSICAL",
                        "cost_category_code": "IT_EQUIP",
                        "warehouse_name": "Kho Tổng HN",
                        "assigned_quantity": 1,
                        "serial_or_imei": "PF3ABC99",
                        "unit_estimated_value_vnd": 18000000,
                        "assigned_at": "2026-12-25T08:30:00Z",
                        "assigned_by_display_name": "HCNS Lan",
                        "acknowledged_at": null,
                        "handover_note": "Kèm sạc 65W",
                        "version": 2
                      },
                      {
                        "holding_id": "hld-002",
                        "asset_id": "ast-002",
                        "asset_code": "TS-SIM-009",
                        "display_name": "SIM Telesale Viettel",
                        "asset_class": "PHYSICAL",
                        "assigned_quantity": 1,
                        "sim_phone_number": "0988123456",
                        "sim_carrier": "Viettel",
                        "unit_estimated_value_vnd": 500000,
                        "assigned_at": "2026-12-01T08:00:00Z",
                        "assigned_by_display_name": "HCNS Lan",
                        "acknowledged_at": "2026-12-01T08:15:00Z",
                        "version": 3
                      }
                    ],
                    "historical_holdings": []
                  }
                }
                """.trimIndent()
            )
        )
        val holdings = runBlocking { assetService.fetchPersonHoldings() }
        assertEquals("GET", server.takeRequest().method)
        assertEquals("pers-01", holdings.personId)
        assertEquals(2, holdings.activeHoldings.size)
        assertTrue(holdings.activeHoldings[0].isUnacknowledged)
        assertFalse(holdings.activeHoldings[1].isUnacknowledged)
        assertEquals("PF3ABC99", holdings.activeHoldings[0].serialOrImei)
        assertEquals("0988123456", holdings.activeHoldings[1].simPhoneNumber)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"data":{"holding_id":"hld-001","asset_id":"ast-001","acknowledged_at":"2026-12-25T10:20:00Z","version":3,"replayed":false}}"""
            )
        )
        val ackRes = runBlocking {
            assetService.acknowledgeHolding(
                assetId = "ast-001",
                holdingId = "hld-001",
                expectedVersion = 2,
                idempotencyKey = "123e4567-e89b-12d3-a456-426614174000"
            )
        }
        val ackReq = server.takeRequest()
        assertEquals("POST", ackReq.method)
        assertEquals("/api/assets/ast-001/acknowledge", ackReq.path)
        assertEquals("123e4567-e89b-12d3-a456-426614174000", ackReq.getHeader("Idempotency-Key"))
        val ackBody = JSONObject(ackReq.body.readUtf8())
        assertEquals("hld-001", ackBody.getString("holding_id"))
        assertEquals(2, ackBody.getInt("expected_version"))
        assertEquals(3, ackRes.version)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "data": {
                    "unread_count": 1,
                    "items": [
                      {
                        "notification_id": "an-01",
                        "asset_id": "ast-001",
                        "holding_id": "hld-001",
                        "notification_type": "asset_handover_pending",
                        "title": "Bàn giao Laptop ThinkPad T14",
                        "body": "Vui lòng xác nhận nhận bàn giao",
                        "is_read": false,
                        "created_at": "2026-12-25T08:30:00Z"
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        val notifPage = runBlocking { assetService.fetchNotifications(limit = 30) }
        val getNotifReq = server.takeRequest()
        assertEquals("/api/assets/notifications?limit=30", getNotifReq.path)
        assertEquals(1, notifPage.unreadCount)
        assertEquals("an-01", notifPage.items.single().notificationId)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}"""))
        runBlocking { assetService.markNotificationsRead(notificationId = "an-01", markAll = false) }
        val markOneBody = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals("an-01", markOneBody.getString("notification_id"))
        assertFalse(markOneBody.getBoolean("mark_all"))

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0}}"""))
        runBlocking { assetService.markNotificationsRead(markAll = true) }
        val markAllBody = JSONObject(server.takeRequest().body.readUtf8())
        assertTrue(markAllBody.getBoolean("mark_all"))

        // Compose UI check for Home banner -> opens MyAssetsBottomSheet -> acknowledge CTA
        var clickedHoldingId: String? = null
        val sheetOpenState = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MyApplicationTheme {
                MyAssetsHomeSummaryCard(
                    summary = holdings.summary,
                    onOpenMyAssets = { sheetOpenState.value = true }
                )
                if (sheetOpenState.value) {
                    MyAssetsBottomSheet(
                        holdingsPayload = holdings,
                        loading = false,
                        errorMessage = null,
                        activeTab = "ACTIVE",
                        acknowledgingHoldingId = null,
                        assetNotifications = notifPage.items,
                        assetUnreadCount = notifPage.unreadCount,
                        onSelectTab = {},
                        onRefresh = {},
                        onAcknowledgeHolding = { clickedHoldingId = it.holdingId },
                        onClickNotification = {},
                        onMarkAllNotificationsRead = {},
                        onDismiss = { sheetOpenState.value = false }
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("home_my_assets_unacknowledged_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_my_assets_card").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_assets_ack_btn_hld-001").assertIsDisplayed().performClick()
        assertEquals("hld-001", clickedHoldingId)
        composeTestRule.onNodeWithTag("my_assets_ack_btn_hld-002").assertDoesNotExist()

        // 5. Sticky UUID retry in MiniBiViewModel.acknowledgeAssetHolding + Approvals self-approver skip reason
        val ackUserUuid = "bbbbbbbb-1111-4222-8333-444444444402"
        val retryServer = MockWebServer()
        val ackIdempotencyHeaders = java.util.Collections.synchronizedList(mutableListOf<String>())
        val ackCallCounter = java.util.concurrent.atomic.AtomicInteger(0)
        retryServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val p = request.path.orEmpty()
                return when {
                    p.startsWith("/api/auth/session") || p.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$ackUserUuid","display_name":"Nhân sự A","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    p == "/api/assets/ast-001/acknowledge" -> {
                        ackIdempotencyHeaders.add(request.getHeader("Idempotency-Key").orEmpty())
                        if (ackCallCounter.incrementAndGet() == 1) {
                            MockResponse().setResponseCode(503).setBody("""{"ok":false,"code":"SERVER_UNAVAILABLE"}""")
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"holding_id":"hld-001","asset_id":"ast-001","acknowledged_at":"2026-12-25T10:25:00Z","version":3,"replayed":false}}"""
                            )
                        }
                    }
                    p == "/api/assets/person-holdings" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"person_id":"pers-01","summary":{"active_count":1,"unacknowledged_count":0,"total_estimated_value_vnd":18000000},"active_holdings":[],"historical_holdings":[]}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }
        retryServer.start()
        try {
            val retryRepo = MiniBiRepository(
                context = app,
                database = database,
                defaultServerUrl = retryServer.url("/").toString().trimEnd('/'),
                allowDebugUrlOverride = true,
                cookieStorageFile = newTempFile("ack_cookies"),
                preferencesStorageFile = newTempFile("ack_prefs.preferences_pb"),
                cookieCipher = createTestCipher()
            )
            seedSessionCookie(retryRepo, retryServer)
            val ackVm = MiniBiViewModel(app, retryRepo)
            activeViewModels.add(ackVm)
            var loops = 0
            while ((ackVm.sessionBootstrapping.value || ackVm.currentActor.value == null) && loops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                loops++
            }
            val unackedItem = holdings.activeHoldings.first()
            ackVm.acknowledgeAssetHolding(unackedItem)
            loops = 0
            while ((ackIdempotencyHeaders.size < 1 || ackVm.myAssetsAcknowledgingHoldingId.value != null) && loops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                loops++
            }
            ackVm.acknowledgeAssetHolding(unackedItem)
            loops = 0
            while ((ackIdempotencyHeaders.size < 2 || ackVm.myAssetsAcknowledgingHoldingId.value != null) && loops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                loops++
            }
            assertEquals(2, ackIdempotencyHeaders.size)
            assertTrue(DirectEntryContract.isUuid(ackIdempotencyHeaders[0]))
            assertEquals(
                "Retry after 503/timeout MUST reuse the exact sticky UUID Idempotency-Key for holdingId + version",
                ackIdempotencyHeaders[0],
                ackIdempotencyHeaders[1]
            )
        } finally {
            runCatching { retryServer.shutdown() }
        }

        assertEquals(
            "Người đề xuất là cấp duyệt bước này",
            LeaveContract.formatApprovalSkipReasonVi("SELF_REQUESTER_IS_APPROVER")
        )
        assertEquals(
            "Người đề xuất là cấp duyệt bước này",
            HomeContract.formatApprovalSkipReasonVi("SELF_REQUESTER_IS_APPROVER")
        )
    }

    // =========================================================================
    // BI PR #145: Simplified Recruitment Post Form, Hotline Fallback & Lightbox
    // =========================================================================

    private fun samplePr145PostJson(
        briefId: String,
        projectId: String = "PRJ_LUX",
        projectDisplayName: String = "Dự án Điện tử Luxshare",
        customerName: String = "Dự án Điện tử Luxshare",
        managerPhone: String = RecruitmentPostContract.DEFAULT_SUPPORT_HOTLINE
    ): String = """
        {
          "brief_id": "$briefId",
          "version": 1,
          "status": "PUBLISHED",
          "project": {"project_id": "$projectId", "display_name": "$projectDisplayName"},
          "industrial_park": {"industrial_park_id": "20000000-0000-4000-8000-000000000001", "industrial_park_code": "KCN_VSIP", "display_name": "KCN VSIP", "active": true},
          "province": {"province_id": "10000000-0000-4000-8000-000000000001", "province_code": "BN", "display_name": "Bắc Ninh"},
          "published_at": "2026-12-25T08:00:00Z",
          "updated_at": "2026-12-25T08:30:00Z",
          "withdrawn_at": null,
          "created_by_display_name": "Nguyễn QLDA",
          "updated_by_display_name": "Nguyễn QLDA",
          "withdrawn_by_display_name": null,
          "general": {
            "customer_name": "$customerName",
            "investment_origin": null,
            "manufacturing_industry": "Điện tử",
            "job_description": "Lắp ráp linh kiện điện tử",
            "environment_types": ["CLEAN_ROOM"],
            "work_postures": ["SITTING"],
            "shift_pattern": "TWO_SHIFTS",
            "shift_details": null,
            "manager_name": "Nguyễn QLDA",
            "manager_phone": "$managerPhone",
            "labor_types": [{"labor_type_key": "SEASONAL", "display_name": "Thời vụ"}],
            "supply_schedule_text": null,
            "expected_headcount": 30
          },
          "candidate": {
            "age_min": 18,
            "age_max": 40,
            "gender_requirement": "ANY",
            "education_requirement": "NONE",
            "experience_required": false,
            "experience_details": null,
            "accept_former_customer_workers": true,
            "entry_assessment_text": null,
            "other_requirements_text": null
          },
          "compensation": {
            "base_salary_vnd": "7500000",
            "base_salary_conditions": null,
            "attendance_bonus_vnd": null,
            "attendance_bonus_conditions": null,
            "living_allowance_vnd": null,
            "living_allowance_conditions": null,
            "seniority_allowance_vnd": null,
            "seniority_allowance_conditions": null,
            "eyesight_allowance_vnd": null,
            "eyesight_allowance_conditions": null,
            "other_allowance_text": null,
            "average_income_min_vnd": null,
            "average_income_max_vnd": null,
            "salary_payment_schedule": null,
            "salary_advance_available": false,
            "salary_advance_amount_vnd": null,
            "salary_advance_schedule": null,
            "weekly_salary_available": false,
            "weekly_salary_payment_schedule": null,
            "day_shift_8h_vnd": null,
            "day_shift_11h_vnd": null,
            "night_shift_8h_vnd": null,
            "night_shift_11h_vnd": null,
            "sunday_day_11h_vnd": null,
            "sunday_night_11h_vnd": null,
            "holiday_day_11h_vnd": null,
            "holiday_night_11h_vnd": null,
            "ppe_provided": false,
            "ppe_details": null,
            "other_benefits": null
          },
          "documents": {
            "require_original_cccd_and_copy": true,
            "require_certified_resume": false,
            "require_health_certificate_within_6_months": false,
            "require_photo_3x4": true,
            "require_degree_or_certificate": false,
            "require_social_insurance_book": false,
            "require_other_documents": false,
            "other_documents_text": null
          },
          "allowed_actions": {
            "can_edit": true,
            "can_withdraw": true
          }
        }
    """.trimIndent()

    @Test
    fun `pr145 simplifiedRecruitmentForm_hotlineFallbackAndDetailCustomerDedupe`() {
        val briefCreated = "88888888-1111-4222-8333-444444444401"
        val userUuid = "cccccccc-1111-4222-8333-444444444403"
        val createPayloads = java.util.Collections.synchronizedList(mutableListOf<JSONObject>())
        val updatePayloads = java.util.Collections.synchronizedList(mutableListOf<JSONObject>())

        val pr145Server = MockWebServer()
        pr145Server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val p = request.path.orEmpty()
                val m = request.method.orEmpty()
                return when {
                    p.startsWith("/api/auth/session") || p.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$userUuid","display_name":"Nguyễn QLDA","capabilities":[],"scopes":[],"allowed_worker_tabs":["managed"]}}"""
                        )
                    p.startsWith("/api/recruitment-posts/context") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "can_create": true,
                                "actor_phone": null,
                                "managed_projects": [{"project_id": "PRJ_LUX", "display_name": "Dự án Điện tử Luxshare"}],
                                "filter_projects": [{"project_id": "PRJ_LUX", "display_name": "Dự án Điện tử Luxshare"}],
                                "provinces": [{"province_id": "10000000-0000-4000-8000-000000000001", "province_code": "BN", "display_name": "Bắc Ninh", "active": true}],
                                "industrial_parks": [{"industrial_park_id": "20000000-0000-4000-8000-000000000001", "industrial_park_code": "KCN_VSIP", "province_id": "10000000-0000-4000-8000-000000000001", "display_name": "KCN VSIP", "active": true}],
                                "labor_types": [{"labor_type_key": "SEASONAL", "display_name": "Thời vụ", "active": true}]
                              }
                            }
                            """.trimIndent()
                        )
                    p == "/api/recruitment-posts" && m == "POST" -> {
                        createPayloads.add(JSONObject(request.body.readUtf8()))
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"post":${samplePr145PostJson(briefCreated)},"changed":true,"replayed":false}}"""
                        )
                    }
                    p == "/api/recruitment-posts/$briefCreated" && (m == "PATCH" || m == "PUT") -> {
                        updatePayloads.add(JSONObject(request.body.readUtf8()))
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"post":${samplePr145PostJson(briefCreated)},"changed":true,"replayed":false}}"""
                        )
                    }
                    p.startsWith("/api/recruitment-posts") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"items":[${samplePr145PostJson(briefCreated)}],"page_size":10,"has_more":false,"next_cursor":null,"snapshot_token":"snap-145"}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"items":[],"unread_count":0}}""")
                }
            }
        }
        pr145Server.start()
        try {
            val repo = MiniBiRepository(
                context = app,
                database = database,
                defaultServerUrl = pr145Server.url("/").toString().trimEnd('/'),
                allowDebugUrlOverride = true,
                cookieStorageFile = newTempFile("pr145_cookies"),
                preferencesStorageFile = newTempFile("pr145_prefs.preferences_pb"),
                cookieCipher = createTestCipher()
            )
            seedSessionCookie(repo, pr145Server)
            val vm = MiniBiViewModel(app, repo)
            activeViewModels.add(vm)
            var loops = 0
            while ((vm.sessionBootstrapping.value || vm.currentActor.value == null) && loops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                loops++
            }
            vm.loadRecruitmentPostContext()
            loops = 0
            while (vm.recruitmentPostContext.value == null && loops < 300) {
                ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                loops++
            }
            val loadedCtx = vm.recruitmentPostContext.value
            assertNotNull(loadedCtx)
            assertNull(loadedCtx!!.actorPhone)

            // 1. UI Create with actor_phone == null -> submits 0366 060 116 & project display_name
            val detailCaseMode = androidx.compose.runtime.mutableStateOf("EDITOR")
            val sameCustomerItem = RecruitmentPostContract.parseDetailEnvelope(
                JSONObject(
                    """{"ok":true,"data":{"post":${
                        samplePr145PostJson(
                            briefId = briefCreated,
                            projectDisplayName = "Dự án Điện tử Luxshare",
                            customerName = "dự án điện tử luxshare"
                        )
                    }}}"""
                )
            )
            val distinctCustomerItem = RecruitmentPostContract.parseDetailEnvelope(
                JSONObject(
                    """{"ok":true,"data":{"post":${
                        samplePr145PostJson(
                            briefId = briefCreated,
                            projectDisplayName = "Dự án Điện tử Luxshare",
                            customerName = "Công ty TNHH Luxshare ICT"
                        )
                    }}}"""
                )
            )

            composeTestRule.setContent {
                MyApplicationTheme {
                    when (detailCaseMode.value) {
                        "EDITOR" -> RecruitmentPostEditorDialog(
                            mode = RecruitmentPostEditorMode.CREATE,
                            context = loadedCtx,
                            initialPost = null,
                            defaultManagerName = "Nguyễn QLDA",
                            viewModel = vm,
                            onDismiss = {}
                        )
                        "DETAIL_SAME" -> RecruitmentPostDetailDialog(
                            briefId = briefCreated,
                            item = sameCustomerItem,
                            loading = false,
                            error = null,
                            onRetry = {},
                            onDismiss = {}
                        )
                        "DETAIL_DISTINCT" -> RecruitmentPostDetailDialog(
                            briefId = briefCreated,
                            item = distinctCustomerItem,
                            loading = false,
                            error = null,
                            onRetry = {},
                            onDismiss = {}
                        )
                    }
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("recruitment_editor_customer_name").assertDoesNotExist()
            composeTestRule.onNodeWithTag("recruitment_editor_actor_phone_missing_warning").assertIsDisplayed()
            composeTestRule.onNodeWithTag("recruitment_editor_job_description")
                .performScrollTo()
                .performTextReplacement("Lắp ráp linh kiện điện tử phòng sạch")
            composeTestRule.onNodeWithTag("recruitment_editor_submit_button")
                .assertIsEnabled()
                .performClick()

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                ShadowLooper.idleMainLooper()
                createPayloads.isNotEmpty() && !vm.recruitmentPostMutationBusy.value
            }
            val createdGeneral = createPayloads.single().getJSONObject("content").getJSONObject("general")
            assertEquals("0366 060 116", createdGeneral.getString("manager_phone"))
            assertEquals("Dự án Điện tử Luxshare", createdGeneral.getString("customer_name"))

            // Also verify submitUpdateRecruitmentPost fallback when customerName is blank
            vm.submitUpdateRecruitmentPost(
                briefId = briefCreated,
                expectedVersion = 1,
                content = RecruitmentPostContentInput(
                    general = RecruitmentPostGeneralInput(
                        customerName = "   ",
                        investmentOrigin = null,
                        manufacturingIndustry = "Điện tử",
                        jobDescription = "Cập nhật mô tả công việc",
                        environmentTypes = listOf("CLEAN_ROOM"),
                        workPostures = listOf("SITTING"),
                        shiftPattern = "TWO_SHIFTS",
                        shiftDetails = null,
                        managerName = "Nguyễn QLDA",
                        managerPhone = "0366 060 116",
                        laborTypeKeys = listOf("SEASONAL"),
                        supplyScheduleText = null,
                        expectedHeadcount = 30
                    ),
                    candidate = RecruitmentPostCandidateSection(
                        ageMin = 18,
                        ageMax = 40,
                        genderRequirement = "ANY",
                        educationRequirement = "NONE",
                        experienceRequired = false,
                        experienceDetails = null,
                        acceptFormerCustomerWorkers = true,
                        entryAssessmentText = null,
                        otherRequirementsText = null
                    ),
                    compensation = RecruitmentPostCompensationSection(
                        baseSalaryVnd = "7500000",
                        baseSalaryConditions = null,
                        attendanceBonusVnd = null,
                        attendanceBonusConditions = null,
                        livingAllowanceVnd = null,
                        livingAllowanceConditions = null,
                        seniorityAllowanceVnd = null,
                        seniorityAllowanceConditions = null,
                        eyesightAllowanceVnd = null,
                        eyesightAllowanceConditions = null,
                        otherAllowanceText = null,
                        averageIncomeMinVnd = null,
                        averageIncomeMaxVnd = null,
                        salaryPaymentSchedule = null,
                        salaryAdvanceAvailable = false,
                        salaryAdvanceAmountVnd = null,
                        salaryAdvanceSchedule = null,
                        weeklySalaryAvailable = false,
                        weeklySalaryPaymentSchedule = null,
                        dayShift8hVnd = null,
                        dayShift11hVnd = null,
                        nightShift8hVnd = null,
                        nightShift11hVnd = null,
                        sundayDay11hVnd = null,
                        sundayNight11hVnd = null,
                        holidayDay11hVnd = null,
                        holidayNight11hVnd = null,
                        ppeProvided = false,
                        ppeDetails = null,
                        otherBenefits = null
                    ),
                    documents = RecruitmentPostDocumentsSection(
                        requireOriginalCccdAndCopy = true,
                        requireCertifiedResume = false,
                        requireHealthCertificateWithin6Months = false,
                        requirePhoto3x4 = true,
                        requireDegreeOrCertificate = false,
                        requireSocialInsuranceBook = false,
                        requireOtherDocuments = false,
                        otherDocumentsText = null
                    )
                )
            )
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                ShadowLooper.idleMainLooper()
                updatePayloads.isNotEmpty() && !vm.recruitmentPostMutationBusy.value
            }
            assertEquals(
                "Dự án Điện tử Luxshare",
                updatePayloads.single().getJSONObject("content").getJSONObject("general").getString("customer_name")
            )

            // 2. Detail dialog hides "Khách hàng" when customer_name == project.display_name (case-insensitive)
            composeTestRule.runOnIdle { detailCaseMode.value = "DETAIL_SAME" }
            composeTestRule.waitForIdle()
            assertEquals(
                0,
                composeTestRule.onAllNodesWithText("Khách hàng:", substring = true).fetchSemanticsNodes().size
            )
            composeTestRule.onNodeWithText("Khu vực: KCN VSIP, Bắc Ninh").assertIsDisplayed()

            // Shows "Khách hàng" when distinct
            composeTestRule.runOnIdle { detailCaseMode.value = "DETAIL_DISTINCT" }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Khách hàng: Công ty TNHH Luxshare ICT").assertIsDisplayed()
        } finally {
            runCatching { pr145Server.shutdown() }
        }
    }

    @Test
    fun `pr145 operationalImageLightbox_zoomClampRotate90WrapAndReset`() {
        // 1. Pure transform helper assertions
        var state = HrpImageLightboxTransformState()
        assertEquals(1f, state.scale, 0.0001f)
        assertEquals(0f, state.rotationDegrees, 0.0001f)
        assertTrue(state.isDefault)

        // 90° rotation wrap: 0 -> 90 -> 180 -> 270 -> 0
        state = state.rotate90()
        assertEquals(90f, state.rotationDegrees, 0.0001f)
        state = state.rotate90()
        assertEquals(180f, state.rotationDegrees, 0.0001f)
        state = state.rotate90()
        assertEquals(270f, state.rotationDegrees, 0.0001f)
        state = state.rotate90()
        assertEquals(0f, state.rotationDegrees, 0.0001f)

        // Zoom clamp 1f..4f, pan preservation & reset
        assertEquals(1f, HrpImageLightboxTransformState.clampZoom(0.2f), 0.0001f)
        assertEquals(4f, HrpImageLightboxTransformState.clampZoom(9.5f), 0.0001f)
        assertEquals(1f, HrpImageLightboxTransformState.clampZoom(Float.NaN), 0.0001f)

        state = state.applyGesture(zoomChange = 2.5f, panX = 35f, panY = -20f)
        assertEquals(2.5f, state.scale, 0.0001f)
        assertEquals(35f, state.offsetX, 0.0001f)
        assertEquals(-20f, state.offsetY, 0.0001f)

        val maxed = state.applyGesture(zoomChange = 5f, panX = 10f, panY = 10f)
        assertEquals(4f, maxed.scale, 0.0001f)

        val doubleTappedReset = maxed.toggleDoubleTapZoom()
        assertEquals(1f, doubleTappedReset.scale, 0.0001f)
        assertEquals(0f, doubleTappedReset.offsetX, 0.0001f)
        assertEquals(0f, doubleTappedReset.offsetY, 0.0001f)

        val doubleTappedZoom = doubleTappedReset.toggleDoubleTapZoom()
        assertEquals(2f, doubleTappedZoom.scale, 0.0001f)

        val resetState = doubleTappedZoom.rotate90().reset()
        assertEquals(1f, resetState.scale, 0.0001f)
        assertEquals(0f, resetState.rotationDegrees, 0.0001f)
        assertTrue(resetState.isDefault)

        // 2. Compose UI verification of HrpZoomableImageLightboxDialog controls
        var dismissed = false
        composeTestRule.setContent {
            MyApplicationTheme {
                HrpZoomableImageLightboxDialog(
                    imageUrl = "https://bi.hrpartner.vn/api/test/sample.jpg",
                    title = "CCCD mặt trước",
                    onDismiss = { dismissed = true },
                    imageModel = android.R.drawable.ic_menu_gallery
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hrp_image_lightbox_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hrp_image_lightbox_status").assertTextEquals("100% · 0°")
        composeTestRule.onNodeWithTag("hrp_image_lightbox_reset_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("hrp_image_lightbox_zoom_in_button").performClick()
        composeTestRule.onNodeWithTag("hrp_image_lightbox_status").assertTextEquals("150% · 0°")

        composeTestRule.onNodeWithTag("hrp_image_lightbox_rotate_button").performClick()
        composeTestRule.onNodeWithTag("hrp_image_lightbox_status").assertTextEquals("150% · 90°")
        composeTestRule.onNodeWithTag("hrp_image_lightbox_reset_button").assertIsEnabled()

        composeTestRule.onNodeWithTag("hrp_image_lightbox_reset_button").performClick()
        composeTestRule.onNodeWithTag("hrp_image_lightbox_status").assertTextEquals("100% · 0°")

        composeTestRule.onNodeWithTag("hrp_image_lightbox_close_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `f951d65 salaryAdvance vendorAndOffSearchVisibility namedReasonAndTypedUnselectedValidation`() {
        val hrpEligible = SalaryAdvanceWorkerOption(
            workerEntryId = "w-hrp-ok",
            employeeCode = "NV093",
            displayName = "Trần Hợp Lệ",
            firstWorkDate = "2026-10-01",
            providerType = "hrp",
            recruiterDisplayName = "Nguyễn Văn Tuyển",
            recruiterCode = "TD01",
            hasPortrait = true,
            employmentStatus = "ON",
            activeOnProjectCount = 1,
            hasDuplicateCccd = false,
            isEligible = true,
            ineligibleReasons = emptyList(),
            bankTransferEligible = false,
            bankIneligibleReason = null,
            bankAccount = null,
            advance30dSummary = null
        )
        val vendorByProvider = hrpEligible.copy(
            workerEntryId = "w-vendor-1",
            employeeCode = "NV091",
            displayName = "Phạm Thị Thanh Hà",
            providerType = "vendor",
            recruiterDisplayName = "VD Bình Minh (Bắc Ninh)",
            isEligible = false,
            ineligibleReasons = emptyList()
        )
        val vendorByReason = hrpEligible.copy(
            workerEntryId = "w-vendor-2",
            employeeCode = "NV092",
            displayName = "Lê Vendor",
            providerType = "hrp",
            recruiterDisplayName = null,
            isEligible = false,
            ineligibleReasons = listOf("WORKER_VENDOR_RECRUITED")
        )
        val offOver31d = hrpEligible.copy(
            workerEntryId = "w-off-old",
            employeeCode = "NV094",
            displayName = "Ngô Đã Nghỉ",
            employmentStatus = "OFF",
            isRecentOffEligible = false,
            isEligible = false,
            ineligibleReasons = listOf("WORKER_STATUS_OFF")
        )

        // Browse mode keeps Vendor & OFF (>31d) hidden
        val browse = SalaryAdvanceContract.filterSelectableProjectWorkers(
            listOf(vendorByProvider, hrpEligible, vendorByReason, offOver31d)
        )
        assertEquals(listOf("NV093"), browse.map { it.employeeCode })

        // Active search mode keeps eligible first and surfaces Vendor & OFF workers after
        val searched = SalaryAdvanceContract.filterSelectableProjectWorkers(
            listOf(vendorByProvider, hrpEligible, vendorByReason, offOver31d),
            includeIneligibleOnSearch = true
        )
        assertEquals(listOf("NV093", "NV091", "NV092", "NV094"), searched.map { it.employeeCode })

        // Vendor description derives WORKER_VENDOR_RECRUITED and includes vendor display name
        val vendorNamed = SalaryAdvanceContract.describeWorkerEligibility(vendorByProvider)
        assertFalse(vendorNamed.isEligible)
        assertTrue(vendorNamed.reasonCodes.contains("WORKER_VENDOR_RECRUITED"))
        assertTrue(
            vendorNamed.reasonLabels.any { it.contains("VD Bình Minh (Bắc Ninh)") }
        )

        // Parse helper forwards includeIneligibleOnSearch cleanly
        val payload = JSONObject(
            """
            {
              "project_id": "PRJ_01",
              "workers": [
                {
                  "worker_entry_id": "w-vendor-1",
                  "employee_code": "NV091",
                  "display_name": "Phạm Thị Thanh Hà",
                  "provider_type": "vendor",
                  "recruiter_display_name": "VD Bình Minh (Bắc Ninh)",
                  "employment_status": "ON",
                  "is_eligible": false,
                  "ineligible_reasons": ["WORKER_VENDOR_RECRUITED"]
                },
                {
                  "worker_entry_id": "w-hrp-ok",
                  "employee_code": "NV093",
                  "display_name": "Trần Hợp Lệ",
                  "provider_type": "hrp",
                  "employment_status": "ON",
                  "is_eligible": true,
                  "ineligible_reasons": []
                }
              ],
              "has_more": false
            }
            """.trimIndent()
        )
        assertEquals(listOf("NV093"), SalaryAdvanceContract.parseWorkerListResponse(payload).workers.map { it.employeeCode })
        assertEquals(
            listOf("NV093", "NV091"),
            SalaryAdvanceContract.parseWorkerListResponse(payload, includeIneligibleOnSearch = true).workers.map { it.employeeCode }
        )

        // Typed search text without selected worker yields helpful suggestion-list guidance
        val typedUnselected = SalaryAdvanceContract.validateCreateDraft(
            projectId = "PRJ_01",
            hasActiveAccountant = true,
            workerEntryId = "",
            selectedWorker = null,
            paymentMethod = "BANK_TRANSFER",
            requestedAmountRaw = "500000",
            initialContent = "ứng lương trả trọ",
            workerSearchText = "Phạm Thị Thanh Hà"
        )
        assertTrue(typedUnselected is CreateSalaryAdvanceValidationResult.Invalid)
        assertTrue((typedUnselected as CreateSalaryAdvanceValidationResult.Invalid).message.contains("danh sách gợi ý"))
    }
}
