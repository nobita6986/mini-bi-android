package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CookieCipher
import com.example.data.DirectEntryContract
import com.example.data.EncryptedDirectEntryDraftStore
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.NewWorkerEntryDraft
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceService
import com.example.data.SalaryAdvanceWorkerBankAccountInfo
import com.example.data.SalaryAdvanceWorkerOption
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerSourceMode
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BorrowedCccdAndMultiEvidenceTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private lateinit var cookieFile: File

    private val projUuid = "11111111-1111-4111-8111-111111111111"
    private val recUuid = "22222222-2222-4222-8222-222222222222"
    private val workerUuid = "33333333-3333-4333-8333-333333333333"
    private val entryUuid = "44444444-4444-4444-8444-444444444444"
    private val subUuid = "55555555-5555-4555-8555-555555555555"
    private val reqUuid = "66666666-6666-4666-8666-666666666666"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        cookieFile = File(context.cacheDir, "borrowed_cccd_cookies_${System.nanoTime()}.enc")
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
            cookieCipher = object : CookieCipher {
                override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
                override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
            }
        )
    }

    private fun baseValidDraft(
        cccd: String = "",
        allowWithoutNationalId: Boolean = false,
        isBorrowedId: Boolean = false,
        borrowedHolderFullName: String = "",
        borrowedHolderCccd: String = "",
        fullName: String = "Nguyễn Văn B"
    ): NewWorkerEntryDraft = NewWorkerEntryDraft(
        localId = "local-1",
        projectId = projUuid,
        projectDisplay = "Dự án A",
        providerType = "hrp",
        sourceMode = WorkerSourceMode.HRP_DIRECT,
        recruiterId = recUuid,
        recruiterDisplay = "Tuyển 1",
        laborTypeKey = "THOI_VU",
        laborTypeDisplay = "Thời vụ",
        firstWorkDateUi = "20/12/2026",
        employmentStatusUi = "Đang làm",
        fullName = fullName,
        cccd = cccd,
        allowWithoutNationalId = allowWithoutNationalId,
        isBorrowedId = isBorrowedId,
        borrowedHolderFullName = borrowedHolderFullName,
        borrowedHolderCccd = borrowedHolderCccd,
        lookupState = if (cccd.isNotEmpty()) WorkerLookupState.NOT_FOUND else WorkerLookupState.IDLE
    )

    private fun baseDetail(
        isBorrowedId: Boolean = false,
        borrowedHolderFullName: String? = null,
        borrowedHolderCccdMasked: String? = null,
        borrowedHolderCccd: String? = null,
        nationalId: String? = null
    ): WorkerEntryDetail = WorkerEntryDetail(
        entryId = entryUuid,
        submissionId = subUuid,
        version = 2,
        projectId = projUuid,
        firstWorkDate = "2026-12-20",
        employeeCode = "hrp-2026-000123",
        recruiterId = recUuid,
        teamId = "team-1",
        providerType = "hrp",
        laborType = "THOI_VU",
        laborTypeDisplay = "Thời vụ",
        displayName = "Nguyễn Văn B",
        gender = "MALE",
        dateOfBirth = "1999-05-01",
        nationalId = nationalId,
        address = "Hà Nội",
        phone = "0912345678",
        generalNote = null,
        paymentState = "omitted",
        bankId = null,
        bankName = null,
        accountNumber = null,
        accountHolderName = null,
        employmentStatus = "ON",
        employmentEffectiveDate = "2026-12-20",
        employmentStatusVersion = 1,
        portraitPreviewPath = null,
        portraitDownloadPath = null,
        documents = emptyList(),
        isBorrowedId = isBorrowedId,
        borrowedHolderFullName = borrowedHolderFullName,
        borrowedHolderCccdMasked = borrowedHolderCccdMasked,
        borrowedHolderCccd = borrowedHolderCccd
    )

    private fun tinyJpegBytes(): ByteArray = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
        0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
        0x01, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
        0xFF.toByte(), 0xD9.toByte()
    )

    @Test
    fun errorCodeMappings_borrowedHolderCodes() {
        val nameErr = BackendHttpClient.mapHttpError(400, "BORROWED_HOLDER_NAME_REQUIRED")
        assertEquals("Vui lòng nhập họ tên người cho mượn CCCD.", nameErr.message)

        val cccdErr = BackendHttpClient.mapHttpError(400, "BORROWED_HOLDER_CCCD_INVALID")
        assertEquals(
            "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu).",
            cccdErr.message
        )
    }

    @Test
    fun salaryAdvance_borrowedIdParsingBadgeReminderAndBankStatus() {
        val workersJson = JSONObject().put("project_id", projUuid).put(
            "workers",
            JSONArray()
                .put(
                    JSONObject()
                        .put("worker_entry_id", entryUuid)
                        .put("employee_code", "hrp-2026-000101")
                        .put("display_name", "Trần Thị B")
                        .put("first_work_date", "2026-12-01")
                        .put("provider_type", "hrp")
                        .put("employment_status", "ON")
                        .put("is_eligible", true)
                        .put("ineligible_reasons", JSONArray())
                        .put("bank_transfer_eligible", true)
                        .put(
                            "bank_account",
                            JSONObject()
                                .put("has_bank_account", true)
                                .put("institution_name", "Vietcombank")
                                .put("account_number_masked", "****5678")
                                .put("account_holder_name", "Nguyễn Văn A")
                                .put("is_self_owned", false)
                        )
                        .put("is_borrowed_id", true)
                        .put("borrowed_holder_full_name", "Nguyễn Văn A")
                        .put("borrowed_holder_cccd_masked", "***8901")
                )
        )

        val parsed = SalaryAdvanceContract.parseWorkerListResponse(workersJson)
        assertEquals(1, parsed.workers.size)
        val worker = parsed.workers.first()
        assertTrue(worker.isBorrowedId)
        assertEquals("Nguyễn Văn A", worker.borrowedHolderFullName)
        assertEquals("***8901", worker.borrowedHolderCccdMasked)

        assertEquals("Mượn CCCD: Nguyễn Văn A (***8901)", SalaryAdvanceContract.formatBorrowedIdBadge(worker))
        assertEquals(
            "Mượn CCCD: Nguyễn Văn A (***8901) — cho phép CK qua STK người thân/chủ CCCD; QLDA cần tải kèm ảnh chứng minh mối quan hệ (tối đa 5 ảnh)",
            SalaryAdvanceContract.formatBorrowedIdReminder(worker)
        )
        assertEquals(
            "Mượn CCCD: Chủ CCCD",
            SalaryAdvanceContract.formatBorrowedIdBadge(true, "  ", "")
        )
        assertNull(SalaryAdvanceContract.formatBorrowedIdBadge(false, "Nguyễn Văn A", "***8901"))

        val bankView = SalaryAdvanceContract.describeWorkerBankTransferEligibility(worker)
        assertTrue(bankView.canUseBankTransfer)
        assertFalse(bankView.isSelfOwned)
        assertEquals("Hợp lệ (Mượn CCCD · STK người thân/chủ CCCD)", bankView.statusLabel)

        // When bank_account is null on a borrowed-ID eligible worker, must NOT assume isSelfOwned = true
        val borrowedWithoutBankObj = worker.copy(bankAccount = null)
        val bankViewNull = SalaryAdvanceContract.describeWorkerBankTransferEligibility(borrowedWithoutBankObj)
        assertTrue(bankViewNull.canUseBankTransfer)
        assertFalse(bankViewNull.isSelfOwned)
        assertEquals("Hợp lệ (Mượn CCCD · STK người thân/chủ CCCD)", bankViewNull.statusLabel)

        // Regular self-owned worker stays "Tài khoản chính chủ hợp lệ"
        val normalWorker = worker.copy(
            isBorrowedId = false,
            borrowedHolderFullName = null,
            borrowedHolderCccdMasked = null,
            bankAccount = SalaryAdvanceWorkerBankAccountInfo(
                hasBankAccount = true,
                bankId = "VCB",
                institutionName = "Vietcombank",
                accountNumber = "12345678",
                accountNumberMasked = "****5678",
                accountHolderName = "Trần Thị B",
                isSelfOwned = true
            )
        )
        val normalBankView = SalaryAdvanceContract.describeWorkerBankTransferEligibility(normalWorker)
        assertTrue(normalBankView.canUseBankTransfer)
        assertTrue(normalBankView.isSelfOwned)
        assertEquals("Tài khoản chính chủ hợp lệ", normalBankView.statusLabel)

        // Request summary parsing
        val reqSummary = SalaryAdvanceContract.parseRequestSummary(
            JSONObject()
                .put("request_id", reqUuid)
                .put("project_id", projUuid)
                .put("project_display_name", "Dự án A")
                .put("worker_entry_id", entryUuid)
                .put("worker_employee_code", "hrp-2026-000101")
                .put("worker_display_name", "Trần Thị B")
                .put("requested_amount_vnd", "500000")
                .put("payment_method", "BANK_TRANSFER")
                .put("is_borrowed_id", true)
                .put("borrowed_holder_full_name", "Nguyễn Văn A")
                .put("borrowed_holder_cccd_masked", "***8901")
                .put("allowed_actions", JSONObject().put("can_upload_evidence", true))
        )
        assertTrue(reqSummary.isBorrowedId)
        assertEquals("Nguyễn Văn A", reqSummary.borrowedHolderFullName)
        assertEquals("***8901", reqSummary.borrowedHolderCccdMasked)
        assertTrue(reqSummary.allowedActions.canUploadEvidence)
        assertEquals("Mượn CCCD: Nguyễn Văn A (***8901)", SalaryAdvanceContract.formatBorrowedIdBadge(reqSummary))
    }

    @Test
    fun salaryAdvance_matchesWorkerSearchQuery_borrowedHolderAndCccdSuffix() {
        val worker = SalaryAdvanceWorkerOption(
            workerEntryId = entryUuid,
            employeeCode = "hrp-2026-000101",
            displayName = "Trần Thị B",
            firstWorkDate = "2026-12-01",
            providerType = "hrp",
            recruiterDisplayName = "HR One",
            recruiterCode = "HR01",
            hasPortrait = true,
            employmentStatus = "ON",
            activeOnProjectCount = 1,
            hasDuplicateCccd = false,
            isEligible = true,
            ineligibleReasons = emptyList(),
            bankTransferEligible = true,
            bankIneligibleReason = null,
            bankAccount = null,
            advance30dSummary = null,
            isBorrowedId = true,
            borrowedHolderFullName = "Nguyễn Văn An",
            borrowedHolderCccdMasked = "***8901"
        )

        assertTrue(SalaryAdvanceContract.matchesWorkerSearchQuery(worker, "nguyen van an"))
        assertTrue(SalaryAdvanceContract.matchesWorkerSearchQuery(worker, "8901"))
        assertTrue(SalaryAdvanceContract.matchesWorkerSearchQuery(worker, "012345678901"))
        assertFalse(SalaryAdvanceContract.matchesWorkerSearchQuery(worker, "012345679999"))
    }

    @Test
    fun salaryAdvance_uploadEvidenceBatchSequential_advancesExpectedVersionFor5Photos() = runBlocking {
        assertEquals(5, SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH)
        val repo = createRepository()
        val observedReserveVersions = CopyOnWriteArrayList<Int>()
        val observedFinalizeVersions = CopyOnWriteArrayList<Int>()
        val progressEvents = mutableListOf<Pair<Int, Int>>()

        val uploadBase = server.url("/signed-put").toString()
        var version = 1
        repeat(5) { idx ->
            val currentVer = version
            val nextVer = version + 1
            version = nextVer

            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        JSONObject()
                            .put("ok", true)
                            .put(
                                "data",
                                JSONObject()
                                    .put("request_id", reqUuid)
                                    .put("upload_id", "up-${idx + 1}")
                                    .put("expected_version", currentVer)
                                    .put("mime_type", "image/jpeg")
                                    .put("size_bytes", tinyJpegBytes().size)
                                    .put("checksum_sha256", SalaryAdvanceContract.sha256Hex(tinyJpegBytes()))
                                    .put("expires_at", "2026-12-20T12:00:00Z")
                                    .put(
                                        "upload",
                                        JSONObject()
                                            .put("method", "PUT")
                                            .put("url", "$uploadBase/${idx + 1}")
                                            .put("expires_at", "2026-12-20T12:00:00Z")
                                            .put("headers", JSONObject().put("Content-Type", "image/jpeg"))
                                    )
                            )
                            .toString()
                    )
            )
            server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        JSONObject()
                            .put("ok", true)
                            .put(
                                "data",
                                JSONObject()
                                    .put(
                                        "request",
                                        JSONObject()
                                            .put("request_id", reqUuid)
                                            .put("project_id", projUuid)
                                            .put("project_display_name", "Dự án A")
                                            .put("worker_entry_id", entryUuid)
                                            .put("worker_employee_code", "hrp-2026-000101")
                                            .put("worker_display_name", "Trần Thị B")
                                            .put("requested_amount_vnd", "500000")
                                            .put("payment_method", "BANK_TRANSFER")
                                            .put("version", nextVer)
                                            .put("is_borrowed_id", true)
                                            .put("allowed_actions", JSONObject().put("can_upload_evidence", true))
                                    )
                                    .put("events", JSONArray())
                                    .put("evidence_versions", JSONArray())
                            )
                            .toString()
                    )
            )
        }

        val photos = (1..5).map {
            SalaryAdvanceService.EvidenceBatchPhotoInput(
                imageBytes = tinyJpegBytes(),
                mimeType = "image/jpeg",
                captionNote = "Ảnh $it"
            )
        }

        val finalDetail = repo.salaryAdvanceService.uploadEvidenceBatchSequential(
            requestId = reqUuid,
            initialExpectedVersion = 1,
            photos = photos,
            onProgress = { cur, total -> progressEvents.add(cur to total) }
        )

        assertEquals(6, finalDetail.request.version)
        assertEquals(listOf(1 to 5, 2 to 5, 3 to 5, 4 to 5, 5 to 5), progressEvents)

        repeat(15) {
            val req = server.takeRequest()
            val path = req.path.orEmpty()
            if (path.endsWith("/evidence/reserve")) {
                val body = JSONObject(req.body.readUtf8())
                observedReserveVersions.add(body.getInt("expected_version"))
            } else if (path.endsWith("/finalize")) {
                val body = JSONObject(req.body.readUtf8())
                observedFinalizeVersions.add(body.getInt("expected_version"))
            }
        }

        assertEquals(listOf(1, 2, 3, 4, 5), observedReserveVersions)
        assertEquals(listOf(1, 2, 3, 4, 5), observedFinalizeVersions)

        // Reject >5 photos
        try {
            repo.salaryAdvanceService.uploadEvidenceBatchSequential(
                requestId = reqUuid,
                initialExpectedVersion = 1,
                photos = photos + photos.first()
            )
            fail("Expected >5 photos to throw BackendApiException")
        } catch (expected: BackendApiException) {
            assertEquals("SALARY_ADVANCE_PAYLOAD_INVALID", expected.backendCode)
        }
    }

    @Test
    fun directEntry_listWorkersBorrowedIdOnlyQueryParam_andParsing() = runBlocking {
        val repo = createRepository()
        val bodyJson = JSONObject()
            .put("ok", true)
            .put("scope", "all")
            .put("page_size", 25)
            .put("has_more", false)
            .put("authorization_date", "2026-12-20")
            .put(
                "items",
                JSONArray().put(
                    JSONObject()
                        .put("entry_id", entryUuid)
                        .put("entry_version", 1)
                        .put("employee_code", "hrp-2026-000101")
                        .put("display_name", "Nguyễn Văn B")
                        .put("project_id", projUuid)
                        .put("project_display", "Dự án A")
                        .put("first_work_date", "2026-12-20")
                        .put("employment_status", "ON")
                        .put("is_borrowed_id", true)
                        .put("borrowed_holder_full_name", "Nguyễn Văn A")
                        .put("borrowed_holder_cccd_masked", "***8901")
                        .put("allowed_actions", JSONObject().put("view", true))
                )
            )
            .toString()

        server.enqueue(MockResponse().setResponseCode(200).setBody(bodyJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody(bodyJson))

        val filteredPage = repo.directEntryService.listWorkers(scope = "all", borrowedIdOnly = true)
        val unfilteredPage = repo.directEntryService.listWorkers(scope = "all", borrowedIdOnly = false)

        val firstPath = server.takeRequest().path.orEmpty()
        val secondPath = server.takeRequest().path.orEmpty()
        assertTrue(firstPath.contains("borrowed_id_only=true"))
        assertFalse(secondPath.contains("borrowed_id_only"))

        val row = filteredPage.items.first()
        assertTrue(row.isBorrowedId)
        assertEquals("Nguyễn Văn A", row.borrowedHolderFullName)
        assertEquals("***8901", row.borrowedHolderCccdMasked)
        assertEquals(1, unfilteredPage.items.size)

        // Entry detail parsing with null national_id & full borrowed CCCD
        val detail = DirectEntryContract.parseEntryDetailResponse(
            JSONObject().put(
                "entry",
                JSONObject()
                    .put("entry_id", entryUuid)
                    .put("submission_id", subUuid)
                    .put("version", 3)
                    .put("project_id", projUuid)
                    .put("first_work_date", "2026-12-20")
                    .put("employee_code", "hrp-2026-000101")
                    .put("recruiter_id", recUuid)
                    .put("team_id", "team-1")
                    .put("provider_type", "hrp")
                    .put("labor_type", "THOI_VU")
                    .put("labor_type_display", "Thời vụ")
                    .put("is_borrowed_id", true)
                    .put("borrowed_holder_full_name", "Nguyễn Văn A")
                    .put("borrowed_holder_cccd_masked", "***8901")
                    .put("borrowed_holder_cccd", "012345678901")
                    .put(
                        "worker_details",
                        JSONObject()
                            .put("display_name", "Nguyễn Văn B")
                            .put("national_id", JSONObject().put("state", "omitted"))
                    )
                    .put(
                        "employment_status",
                        JSONObject().put("status", "ON").put("effective_date", "2026-12-20").put("version", 1)
                    )
            )
        )
        assertNull(detail.nationalId)
        assertTrue(detail.isBorrowedId)
        assertEquals("Nguyễn Văn A", detail.borrowedHolderFullName)
        assertEquals("***8901", detail.borrowedHolderCccdMasked)
        assertEquals("012345678901", detail.borrowedHolderCccd)

        // Attach result parsing
        val attachResult = DirectEntryContract.parseAttachProjectResponse(
            JSONObject()
                .put("outcome", "CREATED")
                .put("created", true)
                .put("worker_id", workerUuid)
                .put("worker_code", "NLD-001")
                .put("entry_id", entryUuid)
                .put("employee_code", "hrp-2026-000101")
                .put("project_id", projUuid)
                .put("first_work_date", "2026-12-20")
                .put("is_borrowed_id", true)
                .put("borrowed_holder_full_name", "Nguyễn Văn A")
                .put("borrowed_holder_cccd_masked", "***8901")
        )
        assertTrue(attachResult.isBorrowedId)
        assertEquals("Nguyễn Văn A", attachResult.borrowedHolderFullName)
        assertEquals("***8901", attachResult.borrowedHolderCccdMasked)

        // Worker profile episode parsing
        val profile = DirectEntryContract.parseWorkerProfileDetailResponse(
            JSONObject().put(
                "profile",
                JSONObject()
                    .put("worker_id", workerUuid)
                    .put("worker_code", "NLD-001")
                    .put("display_name", "Nguyễn Văn B")
                    .put("national_id", JSONObject.NULL)
                    .put(
                        "episodes",
                        JSONArray().put(
                            JSONObject()
                                .put("entry_id", entryUuid)
                                .put("employee_code", "hrp-2026-000101")
                                .put("project_id", projUuid)
                                .put("first_work_date", "2026-12-20")
                                .put("employment_status", "ON")
                                .put("is_borrowed_id", true)
                                .put("borrowed_holder_full_name", "Nguyễn Văn A")
                                .put("borrowed_holder_cccd_masked", "***8901")
                        )
                    )
            )
        )
        assertNull(profile.nationalId)
        assertTrue(profile.episodes.first().isBorrowedId)
        assertEquals("Nguyễn Văn A", profile.episodes.first().borrowedHolderFullName)
        assertEquals("***8901", profile.episodes.first().borrowedHolderCccdMasked)
    }

    @Test
    fun directEntry_step1Step2AndLegacyFullProfile_borrowedIdPayloadsAndValidation() {
        // Step 1: allow_without_national_id=true with blank own CCCD
        val draftNoOwnCccd = baseValidDraft(
            cccd = "",
            allowWithoutNationalId = true,
            isBorrowedId = true,
            borrowedHolderFullName = "  Nguyễn   Văn A  ",
            borrowedHolderCccd = "012345678901"
        )
        assertTrue(draftNoOwnCccd.isValidForIntake(workerIdentitySupported = true))

        val step1Payload = DirectEntryContract.buildCreateWorkerProfilePayload(draftNoOwnCccd)
        assertTrue(step1Payload.getBoolean("allow_without_national_id"))
        assertTrue(step1Payload.isNull("national_id"))
        assertEquals("Nguyễn Văn B", step1Payload.getString("display_name"))

        // Step 2: borrowed=true sends normalized holder fields
        val step2Payload = DirectEntryContract.buildAttachProjectPayload(draftNoOwnCccd)
        assertTrue(step2Payload.getBoolean("is_borrowed_id"))
        assertEquals("Nguyễn Văn A", step2Payload.getString("borrowed_holder_full_name"))
        assertEquals("012345678901", step2Payload.getString("borrowed_holder_cccd"))

        // Step 2: borrowed=false omits all 3 keys
        val normalDraft = baseValidDraft(cccd = "098765432109", isBorrowedId = false)
        val step2Normal = DirectEntryContract.buildAttachProjectPayload(normalDraft)
        assertFalse(step2Normal.has("is_borrowed_id"))
        assertFalse(step2Normal.has("borrowed_holder_full_name"))
        assertFalse(step2Normal.has("borrowed_holder_cccd"))

        // Step 2 validation errors
        try {
            DirectEntryContract.buildAttachProjectPayload(draftNoOwnCccd.copy(borrowedHolderFullName = "   "))
            fail("Expected BORROWED_HOLDER_NAME_REQUIRED")
        } catch (e: BackendApiException) {
            assertEquals("BORROWED_HOLDER_NAME_REQUIRED", e.backendCode)
        }
        try {
            DirectEntryContract.buildAttachProjectPayload(draftNoOwnCccd.copy(borrowedHolderCccd = "000000000000"))
            fail("Expected BORROWED_HOLDER_CCCD_INVALID")
        } catch (e: BackendApiException) {
            assertEquals("BORROWED_HOLDER_CCCD_INVALID", e.backendCode)
        }

        // Legacy full-profile: relaxes own national_id when is_borrowed_id=true
        val legacyBorrowed = DirectEntryContract.buildFullProfileV12Payload(listOf(draftNoOwnCccd))
        val borrowedRow = legacyBorrowed.getJSONArray("rows").getJSONObject(0)
        assertEquals("omitted", borrowedRow.getJSONObject("worker").getJSONObject("national_id").getString("state"))
        assertTrue(borrowedRow.getBoolean("is_borrowed_id"))
        assertEquals("Nguyễn Văn A", borrowedRow.getString("borrowed_holder_full_name"))
        assertEquals("012345678901", borrowedRow.getString("borrowed_holder_cccd"))

        // Legacy full-profile: normal row omits borrowed keys
        val legacyNormal = DirectEntryContract.buildFullProfileV12Payload(listOf(normalDraft))
        val normalRow = legacyNormal.getJSONArray("rows").getJSONObject(0)
        assertFalse(normalRow.has("is_borrowed_id"))
        assertFalse(normalRow.has("borrowed_holder_full_name"))
        assertFalse(normalRow.has("borrowed_holder_cccd"))
    }

    @Test
    fun directEntry_privilegedEdit_toggleBorrowedIdTrueAndFalse() {
        val base = baseDetail(isBorrowedId = false)
        val formTurnOn = DirectEntryContract.createInitialDirectEditFormInput(base).copy(
            isBorrowedId = true,
            borrowedHolderFullName = "Nguyễn Văn A",
            borrowedHolderCccd = "012345678901"
        )
        assertTrue(DirectEntryContract.validateDirectEditFormFields(base, formTurnOn).isEmpty())
        val patchOn = DirectEntryContract.buildDirectEditPatch(base, formTurnOn)
        assertTrue(patchOn.getBoolean("is_borrowed_id"))
        assertEquals("Nguyễn Văn A", patchOn.getString("borrowed_holder_full_name"))
        assertEquals("012345678901", patchOn.getString("borrowed_holder_cccd"))

        val updatedOn = DirectEntryContract.applyDirectEditPatchToDetail(base, patchOn, newVersion = 3)
        assertTrue(updatedOn.isBorrowedId)
        assertEquals("Nguyễn Văn A", updatedOn.borrowedHolderFullName)
        assertEquals("012345678901", updatedOn.borrowedHolderCccd)
        assertEquals("***8901", updatedOn.borrowedHolderCccdMasked)

        // Toggle true -> false MUST emit explicit nulls for holder fields (never non-null!)
        val formTurnOff = DirectEntryContract.createInitialDirectEditFormInput(updatedOn).copy(
            isBorrowedId = false,
            borrowedHolderFullName = "SHOULD BE IGNORED",
            borrowedHolderCccd = "999999999999"
        )
        val patchOff = DirectEntryContract.buildDirectEditPatch(updatedOn, formTurnOff)
        assertFalse(patchOff.getBoolean("is_borrowed_id"))
        assertTrue(patchOff.has("borrowed_holder_full_name") && patchOff.isNull("borrowed_holder_full_name"))
        assertTrue(patchOff.has("borrowed_holder_cccd") && patchOff.isNull("borrowed_holder_cccd"))

        val updatedOff = DirectEntryContract.applyDirectEditPatchToDetail(updatedOn, patchOff, newVersion = 4)
        assertFalse(updatedOff.isBorrowedId)
        assertNull(updatedOff.borrowedHolderFullName)
        assertNull(updatedOff.borrowedHolderCccd)
        assertNull(updatedOff.borrowedHolderCccdMasked)

        // Invalid fields caught by validateDirectEditFormFields
        val invalidForm = formTurnOn.copy(borrowedHolderFullName = "", borrowedHolderCccd = "12345")
        val errs = DirectEntryContract.validateDirectEditFormFields(base, invalidForm)
        assertTrue(errs.containsKey("borrowed_holder_full_name"))
        assertTrue(errs.containsKey("borrowed_holder_cccd"))

        // PII-hidden borrowed entry unchanged does NOT fail or emit spurious borrowed keys
        val piiHiddenBorrowed = baseDetail(
            isBorrowedId = true,
            borrowedHolderFullName = "Nguyễn Văn A",
            borrowedHolderCccdMasked = "***8901",
            borrowedHolderCccd = null
        )
        val hiddenForm = DirectEntryContract.createInitialDirectEditFormInput(piiHiddenBorrowed)
        assertTrue(DirectEntryContract.validateDirectEditFormFields(piiHiddenBorrowed, hiddenForm).isEmpty())
        val hiddenPatch = DirectEntryContract.buildDirectEditPatch(piiHiddenBorrowed, hiddenForm)
        assertEquals(0, hiddenPatch.length())
    }

    @Test
    fun draftStore_roundTripsBorrowedIdFields() {
        val storeFile = File(context.cacheDir, "draft_store_borrowed_${System.nanoTime()}.enc")
        try {
            val store = EncryptedDirectEntryDraftStore(
                storageFile = storeFile,
                cipher = object : CookieCipher {
                    override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
                    override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
                }
            )
            val draft = baseValidDraft(
                allowWithoutNationalId = true,
                isBorrowedId = true,
                borrowedHolderFullName = "Nguyễn Văn A",
                borrowedHolderCccd = "012345678901"
            )
            store.saveDrafts("u1", "https://bi.example", listOf(draft))
            val loaded = store.loadDrafts("u1", "https://bi.example")
            assertEquals(1, loaded.size)
            assertTrue(loaded.first().allowWithoutNationalId)
            assertTrue(loaded.first().isBorrowedId)
            assertEquals("Nguyễn Văn A", loaded.first().borrowedHolderFullName)
            assertEquals("012345678901", loaded.first().borrowedHolderCccd)
        } finally {
            runCatching { storeFile.delete() }
        }
    }

    @Test
    fun roomMigration_9_to_10_addsBorrowedIdColumnsAndPreservesRows() {
        val dbFile = File(context.cacheDir, "mig_9_10_${System.nanoTime()}.db")
        try {
            // Create a v9 database with the exact v9 schema for cached_worker_directory_rows
            val sqlDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            sqlDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `cached_worker_directory_rows` (
                    `cacheKey` TEXT NOT NULL, `scopeKey` TEXT NOT NULL, `entryId` TEXT NOT NULL,
                    `entryVersion` INTEGER NOT NULL, `submissionState` TEXT NOT NULL, `employeeCode` TEXT NOT NULL,
                    `displayName` TEXT NOT NULL, `projectId` TEXT NOT NULL, `projectDisplay` TEXT NOT NULL,
                    `firstWorkDate` TEXT NOT NULL, `laborType` TEXT NOT NULL, `laborTypeDisplay` TEXT NOT NULL,
                    `employmentStatus` TEXT NOT NULL, `recruiterId` TEXT NOT NULL, `recruiterDisplay` TEXT NOT NULL,
                    `paymentSummary` TEXT NOT NULL, `pendingRequestSummary` TEXT NOT NULL, `lastDecisionSummary` TEXT NOT NULL,
                    `isProjectManager` INTEGER NOT NULL, `canView` INTEGER NOT NULL, `canViewPii` INTEGER NOT NULL,
                    `canViewPayment` INTEGER NOT NULL, `canProposeChange` INTEGER NOT NULL, `proposeChangeCode` TEXT,
                    `canDirectEdit` INTEGER NOT NULL, `providerType` TEXT NOT NULL, `collaboratorId` TEXT,
                    `collaboratorDisplayName` TEXT, `workerId` TEXT, `workerCode` TEXT, `workerProfileVersion` INTEGER,
                    `intakeConfirmationStatus` TEXT, `intakeConfirmedAt` TEXT, `transferSourceEntryId` TEXT,
                    `canSelfWithdraw` INTEGER NOT NULL, `assignmentKind` TEXT NOT NULL, `loanHomeEntryId` TEXT,
                    `loanHomeProjectName` TEXT, `countsForRecruitmentKpi` INTEGER NOT NULL,
                    `activeLoanOutProjectName` TEXT, `pendingLoanTargetEntryId` TEXT, `pendingLoanTargetProjectName` TEXT,
                    PRIMARY KEY(`cacheKey`)
                )
                """.trimIndent()
            )
            sqlDb.execSQL(
                """
                INSERT INTO `cached_worker_directory_rows` (
                    cacheKey, scopeKey, entryId, entryVersion, submissionState, employeeCode, displayName,
                    projectId, projectDisplay, firstWorkDate, laborType, laborTypeDisplay, employmentStatus,
                    recruiterId, recruiterDisplay, paymentSummary, pendingRequestSummary, lastDecisionSummary,
                    isProjectManager, canView, canViewPii, canViewPayment, canProposeChange, canDirectEdit,
                    providerType, canSelfWithdraw, assignmentKind, countsForRecruitmentKpi
                ) VALUES (
                    'all:e1', 'all', 'e1', 1, 'SUBMITTED', 'hrp-2026-000001', 'Worker Old',
                    'p1', 'Proj 1', '2026-12-01', 'THOI_VU', 'Thời vụ', 'ON',
                    'r1', 'Rec 1', '', '', '',
                    0, 1, 0, 0, 0, 0,
                    'hrp', 0, 'STANDARD', 1
                )
                """.trimIndent()
            )
            sqlDb.version = 9
            sqlDb.close()

            val config = SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        assertEquals(9, oldVersion)
                        assertEquals(10, newVersion)
                        MiniBiDatabase.MIGRATION_9_10.migrate(db)
                    }
                })
                .build()
            val helper = FrameworkSQLiteOpenHelperFactory().create(config)
            val upgraded = helper.writableDatabase
            upgraded.query("SELECT cacheKey, displayName, isBorrowedId, borrowedHolderFullName, borrowedHolderCccdMasked FROM cached_worker_directory_rows").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("all:e1", c.getString(0))
                assertEquals("Worker Old", c.getString(1))
                assertEquals(0, c.getInt(2))
                assertTrue(c.isNull(3))
                assertTrue(c.isNull(4))
            }
            assertNotNull(upgraded)
            helper.close()
        } finally {
            runCatching { dbFile.delete() }
        }
    }
}
