package com.example

import com.example.data.CreateSalaryAdvanceValidationResult
import com.example.data.LeaveContract
import com.example.data.QuickBankAccountValidationResult
import com.example.data.SalaryAdvanceActorContext
import com.example.data.SalaryAdvanceCompletionFilter
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceCurrentEvidenceMeta
import com.example.data.SalaryAdvanceDisbursementBatchBadge
import com.example.data.SalaryAdvanceEventItem
import com.example.data.SalaryAdvanceManagedProjectOption
import com.example.data.SalaryAdvanceQueueRoleMode
import com.example.data.SalaryAdvanceRequestDetail
import com.example.data.SalaryAdvanceRequestSummary
import com.example.data.SalaryAdvanceWorkerBankAccountInfo
import com.example.data.SalaryAdvanceWorkerOption
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Pr154Nhom1SyncTest {

    private fun sampleEligibleWorker(
        bankTransferEligible: Boolean = true,
        bankIneligibleReason: String? = null,
        bankAccount: SalaryAdvanceWorkerBankAccountInfo? = SalaryAdvanceWorkerBankAccountInfo(
            hasBankAccount = true,
            bankId = "VCB",
            institutionName = "Vietcombank",
            accountNumber = "0123456789",
            accountNumberMasked = "****6789",
            accountHolderName = "NGUYEN VAN A",
            isSelfOwned = true,
            isQrOnly = false
        )
    ) = SalaryAdvanceWorkerOption(
        workerEntryId = "11111111-1111-4111-8111-111111111111",
        employeeCode = "hrp-2026-000001",
        displayName = "Nguyễn Văn A",
        firstWorkDate = "2026-10-01",
        providerType = "hrp",
        recruiterDisplayName = "Recruiter A",
        recruiterCode = "R01",
        hasPortrait = true,
        employmentStatus = "ON",
        activeOnProjectCount = 1,
        hasDuplicateCccd = false,
        isEligible = true,
        ineligibleReasons = emptyList(),
        bankTransferEligible = bankTransferEligible,
        bankIneligibleReason = bankIneligibleReason,
        bankAccount = bankAccount,
        advance30dSummary = null
    )

    @Test
    fun item1_optionalContentAndReasons_createTransitionAndEvidenceReview() {
        // Blank initial_content is allowed (#404)
        val blankValid = SalaryAdvanceContract.validateCreateDraft(
            projectId = "PRJ_01",
            hasActiveAccountant = true,
            workerEntryId = "11111111-1111-4111-8111-111111111111",
            selectedWorker = sampleEligibleWorker(),
            paymentMethod = "BANK_TRANSFER",
            requestedAmountRaw = "1500000",
            initialContent = "   "
        )
        assertTrue(blankValid is CreateSalaryAdvanceValidationResult.Valid)
        assertEquals("", (blankValid as CreateSalaryAdvanceValidationResult.Valid).payload.initialContent)

        // > 2000 chars is still rejected
        val tooLong = SalaryAdvanceContract.validateCreateDraft(
            projectId = "PRJ_01",
            hasActiveAccountant = true,
            workerEntryId = "11111111-1111-4111-8111-111111111111",
            selectedWorker = sampleEligibleWorker(),
            paymentMethod = "CASH",
            requestedAmountRaw = "500000",
            initialContent = "a".repeat(2001)
        )
        assertTrue(tooLong is CreateSalaryAdvanceValidationResult.Invalid)
        assertTrue((tooLong as CreateSalaryAdvanceValidationResult.Invalid).fieldErrors.containsKey("initialContent"))

        // Transitions allow null/blank message_text
        listOf("REQUEST_INFO", "PROVIDE_INFO", "REJECT", "WITHDRAW", "APPROVE", "CONFIRM_DISBURSED").forEach { action ->
            val payload = SalaryAdvanceContract.buildTransitionActionPayload(
                action = action,
                expectedVersion = 2,
                noteOrMessageText = "  ",
                idempotencyKey = "sa-act-12345678"
            )
            assertEquals(action, payload.getString("action"))
            assertTrue("Expected null message_text for $action", payload.isNull("message_text"))
        }

        // Evidence review RETAKE_REQUIRED allows blank note
        val retakePayload = SalaryAdvanceContract.buildReviewEvidencePayload(
            expectedVersion = 3,
            evidenceVersion = 1,
            evidenceKind = "BANK_TRANSFER_RECEIPT",
            expectedWorkerPortraitDocumentId = null,
            expectedWorkerPortraitVersion = null,
            decision = "RETAKE_REQUIRED",
            note = "",
            idempotencyKey = "sa-rev-12345678"
        )
        assertEquals("RETAKE_REQUIRED", retakePayload.getString("decision"))
        assertTrue(retakePayload.isNull("note"))
    }

    @Test
    fun item2_disbursementUiState_hideHandledExternally_andApprovedHistoryRule() {
        // Non-disbursing accountant approving must NOT see disbursement section
        val approveNonDisb = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
            action = "APPROVE",
            paymentMethod = "BANK_TRANSFER",
            canDisburse = false,
            confirmDisbursedChecked = false,
            selectedFileCount = 0,
            remainingEvidenceSlots = 5,
            defaultSubmitLabel = "Chấp thuận"
        )
        assertFalse(approveNonDisb.showDisbursementSection)
        assertFalse(approveNonDisb.submitBlockedByCheckbox)
        assertEquals("Chấp thuận", approveNonDisb.submitLabel)

        // Disbursing accountant approving can check disburse + attach bill
        val approveDisbChecked = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
            action = "APPROVE",
            paymentMethod = "BANK_TRANSFER",
            canDisburse = true,
            confirmDisbursedChecked = true,
            selectedFileCount = 1,
            remainingEvidenceSlots = 5,
            defaultSubmitLabel = "Chấp thuận"
        )
        assertTrue(approveDisbChecked.showDisbursementSection)
        assertFalse(approveDisbChecked.submitBlockedByCheckbox)
        assertTrue(approveDisbChecked.uploadButtonEnabled)
        assertEquals("Chấp thuận, Xác nhận chi & Tải chứng từ", approveDisbChecked.submitLabel)

        // CONFIRM_DISBURSED blocks submit when unchecked, enables upload & changes label when checked + file
        val confirmUnchecked = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
            action = "CONFIRM_DISBURSED",
            paymentMethod = "CASH",
            canDisburse = true,
            confirmDisbursedChecked = false,
            selectedFileCount = 0,
            remainingEvidenceSlots = 5,
            defaultSubmitLabel = "Xác nhận đã chi"
        )
        assertTrue(confirmUnchecked.showDisbursementSection)
        assertTrue(confirmUnchecked.submitBlockedByCheckbox)
        assertFalse(confirmUnchecked.uploadButtonEnabled)
        assertTrue(confirmUnchecked.uploadSectionLabel.contains("Phiếu chi"))

        val confirmCheckedWithFile = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
            action = "CONFIRM_DISBURSED",
            paymentMethod = "BANK_TRANSFER",
            canDisburse = true,
            confirmDisbursedChecked = true,
            selectedFileCount = 2,
            remainingEvidenceSlots = 5,
            defaultSubmitLabel = "Xác nhận đã chi"
        )
        assertFalse(confirmCheckedWithFile.submitBlockedByCheckbox)
        assertTrue(confirmCheckedWithFile.uploadButtonEnabled)
        assertEquals("Xác nhận đã chi & Tải chứng từ", confirmCheckedWithFile.submitLabel)

        // HANDLED_EXTERNALLY removed from active filter options, preserved in display labels
        assertFalse(SalaryAdvanceContract.REQUEST_STATE_FILTER_OPTIONS.any { it.first == "HANDLED_EXTERNALLY" })
        assertEquals("Xử lý ngoài BI", SalaryAdvanceContract.requestStateShortLabel("HANDLED_EXTERNALLY"))
        assertEquals("Đánh dấu xử lý ngoài hệ thống", SalaryAdvanceContract.eventTypeLabel("HANDLED_EXTERNALLY_MARKED"))

        // Disbursing accountant context gating
        val actorJson = JSONObject()
            .put("app_user_id", "u-disb-1")
            .put("display_name", "Kế toán chi")
            .put("is_project_manager", false)
            .put("is_project_accountant", false)
            .put("is_disbursing_accountant", true)
            .put("is_supervisory_viewer", false)
            .put("managed_projects", JSONArray())
            .put("accountant_projects", JSONArray())
            .put("supervisory_projects", JSONArray())
            .put("authorization_date", "2026-12-29")
        val actorCtx = SalaryAdvanceContract.parseActorContext(actorJson)
        assertTrue(actorCtx.isDisbursingAccountant)
        assertTrue(SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(actorCtx))
        assertEquals(listOf("ACCOUNTANT"), SalaryAdvanceContract.availableQueues(actorCtx))

        // Qualifying rule APPROVED & legacy fallback
        val summary30d = SalaryAdvanceContract.parseWorker30dSummary(
            JSONObject()
                .put("window_days", 30)
                .put("window_from_date", "2026-11-30")
                .put("window_to_date", "2026-12-29")
                .put("qualifying_rule", "APPROVED")
                .put("total_count", 2)
                .put("total_amount_vnd", "3000000")
        )
        assertNotNull(summary30d)
        assertEquals("APPROVED", summary30d!!.qualifyingRule)
        assertTrue(SalaryAdvanceContract.summaryRuleNotice("APPROVED").contains("APPROVED"))
        assertTrue(SalaryAdvanceContract.summaryRuleNotice("APPROVED_AND_EVIDENCE_REVIEWED").contains("APPROVED + REVIEWED"))

        val histDefaultRule = SalaryAdvanceContract.parseWorkerHistoryResponse(
            JSONObject()
                .put("worker_entry_id", "w-1")
                .put("worker_employee_code", "hrp-1")
                .put("worker_display_name", "Nguyễn Văn A")
                .put("period_mode", "LAST_30_DAYS")
                .put("total_count", 1)
                .put("total_amount_vnd", "1000000")
                .put("items", JSONArray())
        )
        assertEquals("APPROVED", histDefaultRule.qualifyingRule)
    }

    @Test
    fun item3_quickBankAccountValidation_andBankQrEligibilityCopy() {
        // Catalog bank with alphanumeric STK + whitespace stripped
        val catalogValid = SalaryAdvanceContract.validateQuickBankAccountInput(
            bankId = "VCB",
            customBankName = "",
            accountNumberRaw = "AB 1234 567890",
            accountHolderNameRaw = "NGUYEN VAN A"
        )
        assertTrue(catalogValid is QuickBankAccountValidationResult.Valid)
        val patch = (catalogValid as QuickBankAccountValidationResult.Valid).patch
        assertFalse("Must NOT send top-level bank_account", patch.has("bank_account"))
        val payment = patch.getJSONObject("payment")
        assertEquals("provided", payment.getString("state"))
        assertEquals("VCB", payment.getString("bank_id"))
        assertTrue(payment.isNull("bank_name"))
        assertEquals("AB1234567890", payment.getString("account_number"))
        assertEquals("NGUYEN VAN A", payment.getString("account_holder_name"))

        // Custom bank (__OTHER__)
        val customValid = SalaryAdvanceContract.validateQuickBankAccountInput(
            bankId = "__OTHER__",
            customBankName = "ZaloPay",
            accountNumberRaw = "ZP0987654321",
            accountHolderNameRaw = "TRAN THI B"
        )
        assertTrue(customValid is QuickBankAccountValidationResult.Valid)
        val customPay = (customValid as QuickBankAccountValidationResult.Valid).patch.getJSONObject("payment")
        assertTrue(customPay.isNull("bank_id"))
        assertEquals("ZaloPay", customPay.getString("bank_name"))

        // Invalid STK characters & empty holder
        assertTrue(
            SalaryAdvanceContract.validateQuickBankAccountInput("VCB", "", "123-456!", "A")
                is QuickBankAccountValidationResult.Invalid
        )
        assertTrue(
            SalaryAdvanceContract.validateQuickBankAccountInput("VCB", "", "a".repeat(65), "A")
                is QuickBankAccountValidationResult.Invalid
        )
        assertTrue(
            SalaryAdvanceContract.validateQuickBankAccountInput("VCB", "", "123456", "  ")
                is QuickBankAccountValidationResult.Invalid
        )

        // is_qr_only eligible copy & BANK_ACCOUNT_MISSING mentions BANK_QR
        val qrOnlyWorker = sampleEligibleWorker(
            bankTransferEligible = true,
            bankAccount = SalaryAdvanceWorkerBankAccountInfo(
                hasBankAccount = false,
                bankId = null,
                institutionName = null,
                accountNumber = null,
                accountNumberMasked = null,
                accountHolderName = null,
                isSelfOwned = false,
                isQrOnly = true
            )
        )
        val qrOnlyView = SalaryAdvanceContract.describeWorkerBankTransferEligibility(qrOnlyWorker)
        assertTrue(qrOnlyView.canUseBankTransfer)
        assertTrue(qrOnlyView.isQrOnly)
        assertTrue(qrOnlyView.statusLabel.contains("mã QR"))

        val missingView = SalaryAdvanceContract.describeWorkerBankTransferEligibility(
            sampleEligibleWorker(
                bankTransferEligible = false,
                bankIneligibleReason = "BANK_ACCOUNT_MISSING",
                bankAccount = null
            )
        )
        assertFalse(missingView.canUseBankTransfer)
        assertTrue(missingView.blockingMessage.orEmpty().contains("BANK_QR"))
    }

    @Test
    fun item4_leaveApprovalFilters_andEmployeeHistoryParsing() {
        val approvalsPath = LeaveContract.buildApprovalInboxPath(
            statusFilter = "APPROVED",
            limit = 25,
            offset = 50,
            search = "Nguyễn Văn A",
            leaveType = "SICK",
            unitKind = "IT",
            fromDate = "2026-12-01",
            toDate = "2026-12-31"
        )
        val approvalsUrl = "https://placeholder.local$approvalsPath".toHttpUrl()
        assertEquals("/api/leave/approvals", approvalsUrl.encodedPath)
        val allowedApprovalsKeys = setOf("status", "limit", "offset", "search", "leave_type", "unit_kind", "from_date", "to_date")
        assertTrue(approvalsUrl.queryParameterNames.all { it in allowedApprovalsKeys })
        assertEquals("APPROVED", approvalsUrl.queryParameter("status"))
        assertEquals("25", approvalsUrl.queryParameter("limit"))
        assertEquals("50", approvalsUrl.queryParameter("offset"))
        assertEquals("Nguyễn Văn A", approvalsUrl.queryParameter("search"))
        assertEquals("SICK", approvalsUrl.queryParameter("leave_type"))
        assertEquals("IT", approvalsUrl.queryParameter("unit_kind"))
        assertEquals("2026-12-01", approvalsUrl.queryParameter("from_date"))
        assertEquals("2026-12-31", approvalsUrl.queryParameter("to_date"))

        // History path uses year when year_month is null, year_month when valid
        val histYearPath = LeaveContract.buildEmployeeHistoryPath(
            appUserId = "22222222-2222-4222-8222-222222222222",
            year = 2026,
            yearMonth = null,
            statusFilter = "ALL",
            limit = 10,
            offset = 0
        )
        val histYearUrl = "https://placeholder.local$histYearPath".toHttpUrl()
        assertEquals("/api/leave/employees/22222222-2222-4222-8222-222222222222/history", histYearUrl.encodedPath)
        assertEquals("2026", histYearUrl.queryParameter("year"))
        assertNull(histYearUrl.queryParameter("year_month"))

        val histMonthPath = LeaveContract.buildEmployeeHistoryPath(
            appUserId = "22222222-2222-4222-8222-222222222222",
            year = 2026,
            yearMonth = "2026-12",
            statusFilter = "APPROVED",
            limit = 10,
            offset = 10
        )
        val histMonthUrl = "https://placeholder.local$histMonthPath".toHttpUrl()
        val allowedHistKeys = setOf("year", "year_month", "status", "limit", "offset")
        assertTrue(histMonthUrl.queryParameterNames.all { it in allowedHistKeys })
        assertNull(histMonthUrl.queryParameter("year"))
        assertEquals("2026-12", histMonthUrl.queryParameter("year_month"))
        assertEquals("APPROVED", histMonthUrl.queryParameter("status"))
        assertEquals("10", histMonthUrl.queryParameter("offset"))

        // Parse approval inbox filter echoes
        val inboxEnvelope = JSONObject()
            .put("ok", true)
            .put(
                "data",
                JSONObject()
                    .put("as_of_date", "2026-12-29")
                    .put("status_filter", "PENDING")
                    .put("search", "An")
                    .put("leave_type", "ANNUAL")
                    .put("unit_kind", "RECRUITMENT")
                    .put("from_date", "2026-12-01")
                    .put("to_date", "2026-12-31")
                    .put("total", 0)
                    .put("limit", 50)
                    .put("offset", 0)
                    .put("items", JSONArray())
            )
        val parsedInbox = LeaveContract.parseApprovalInbox(inboxEnvelope)
        assertEquals("An", parsedInbox.search)
        assertEquals("ANNUAL", parsedInbox.leaveType)
        assertEquals("RECRUITMENT", parsedInbox.unitKind)
        assertEquals("2026-12-01", parsedInbox.fromDate)
        assertEquals("2026-12-31", parsedInbox.toDate)

        // Parse employee history projection
        val historyEnvelope = JSONObject()
            .put("ok", true)
            .put(
                "data",
                JSONObject()
                    .put("as_of_date", "2026-12-29")
                    .put("leave_year", 2026)
                    .put("year_month", "2026-12")
                    .put("status_filter", "ALL")
                    .put(
                        "account",
                        JSONObject()
                            .put("app_user_id", "22222222-2222-4222-8222-222222222222")
                            .put("display_name", "Lê Thị C")
                            .put("personnel_code", "NV099")
                            .put("account_enabled", true)
                    )
                    .put(
                        "routing",
                        JSONObject()
                            .put("route_kind", "TEAM_LEADER")
                            .put("unit_kind", "RECRUITMENT")
                            .put("team_name", "Team Bắc Ninh")
                            .put("profile_configured", true)
                    )
                    .put(
                        "balance",
                        JSONObject()
                            .put("leave_year", 2026)
                            .put("as_of_date", "2026-12-29")
                            .put("has_profile", true)
                            .put("profile_configured", true)
                            .put("employment_status", "OFFICIAL")
                            .put("unit_kind", "RECRUITMENT")
                            .put("total_granted_units", 24)
                            .put("available_units", 16)
                            .put("reserved_units", 2)
                            .put("consumed_units", 6)
                            .put("lots", JSONArray())
                    )
                    .put("total", 3)
                    .put("total_approved_units", 6)
                    .put("limit", 10)
                    .put("offset", 0)
                    .put("items", JSONArray())
            )
        val parsedHistory = LeaveContract.parseEmployeeHistory(historyEnvelope)
        assertEquals(2026, parsedHistory.leaveYear)
        assertEquals("2026-12", parsedHistory.yearMonth)
        assertEquals("Lê Thị C", parsedHistory.account?.displayName)
        assertEquals("Team Bắc Ninh", parsedHistory.routing?.teamName)
        assertEquals(16, parsedHistory.balance?.availableUnits)
        assertEquals(3, parsedHistory.total)
        assertEquals(6, parsedHistory.totalApprovedUnits)
    }

    @Test
    fun pr155_evidenceSeparationByActorRole_batchMultiBills_andViewerGating() {
        fun buildDetailJson(paymentMethod: String, includeBatch: Boolean, includeBillsArray: Boolean): JSONObject {
            val req = JSONObject()
                .put("request_id", "req-pr155-001")
                .put("project_id", "PRJ_01")
                .put("project_display_name", "Dự án Bắc Ninh")
                .put("worker_entry_id", "w-1")
                .put("worker_employee_code", "hrp-2026-000155")
                .put("worker_display_name", "Trần Văn B")
                .put("requested_amount_vnd", "2000000")
                .put("payment_method", paymentMethod)
                .put("initial_content", "")
                .put("request_state", "APPROVED")
                .put("evidence_review_state", "PENDING_REVIEW")
                .put("version", 5)
                .put("created_by_user_id", "pm-user-1")
                .put("created_by_display_name", "QLDA Một")
                .put("last_activity_at", "2026-12-29T10:00:00Z")
                .put("created_at", "2026-12-29T08:00:00Z")
                .put("updated_at", "2026-12-29T10:00:00Z")
                .put("disbursed_at", "2026-12-29T09:00:00Z")
                .put("disbursed_by_display_name", "Kế toán chi")
            if (includeBatch) {
                val batchObj = JSONObject()
                    .put("batch_id", "batch-uuid-1")
                    .put("batch_code", "DC-20261229-01")
                    .put("request_count", 3)
                    .put("total_amount_vnd", "6000000")
                    .put("recipient_display_name", "QLDA Một")
                    .put("has_bill", true)
                    .put("disbursed_at", "2026-12-29T09:00:00Z")
                if (includeBillsArray) {
                    batchObj.put("bill_count", 2)
                    batchObj.put(
                        "bills",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("bill_id", "bill-1")
                                    .put("bill_mime_type", "image/jpeg")
                                    .put("bill_size_bytes", 123456)
                                    .put("uploaded_at", "2026-12-29T09:01:00Z")
                                    .put("uploaded_by_user_id", "disb-1")
                                    .put("uploaded_by_display_name", "Kế toán chi")
                            )
                            .put(
                                JSONObject()
                                    .put("bill_id", "bill-2")
                                    .put("bill_mime_type", "image/png")
                                    .put("bill_size_bytes", 234567)
                                    .put("uploaded_at", "2026-12-29T09:02:00Z")
                                    .put("uploaded_by_user_id", "disb-1")
                                    .put("uploaded_by_display_name", "Kế toán chi")
                            )
                    )
                }
                req.put("disbursement_batch", batchObj)
            }
            val events = JSONArray()
                .put(
                    JSONObject()
                        .put("event_id", "ev-1")
                        .put("event_seq", 1)
                        .put("event_type", "EVIDENCE_UPLOADED")
                        .put("actor_user_id", "disb-1")
                        .put("actor_display_name", "Kế toán chi")
                        .put("actor_role", "PROJECT_ACCOUNTANT")
                        .put("to_request_state", "APPROVED")
                        .put("to_evidence_review_state", "PENDING_REVIEW")
                        .put("evidence_version", 1)
                        .put("evidence_kind", if (paymentMethod == "BANK_TRANSFER") "BANK_TRANSFER_RECEIPT" else "CASH_HANDOVER_PHOTO")
                        .put("created_at", "2026-12-29T09:05:00Z")
                )
                .put(
                    JSONObject()
                        .put("event_id", "ev-2")
                        .put("event_seq", 2)
                        .put("event_type", "EVIDENCE_UPLOADED")
                        .put("actor_user_id", "pm-user-1")
                        .put("actor_display_name", "QLDA Một")
                        .put("actor_role", "PROJECT_MANAGER")
                        .put("to_request_state", "APPROVED")
                        .put("to_evidence_review_state", "PENDING_REVIEW")
                        .put("evidence_version", 2)
                        .put("evidence_kind", if (paymentMethod == "BANK_TRANSFER") "BANK_TRANSFER_RECEIPT" else "CASH_HANDOVER_PHOTO")
                        .put("created_at", "2026-12-29T09:10:00Z")
                )
                .put(
                    JSONObject()
                        .put("event_id", "ev-3")
                        .put("event_seq", 3)
                        .put("event_type", "EVIDENCE_UPLOADED")
                        .put("actor_user_id", "bod-1")
                        .put("actor_display_name", "Ban Giám đốc")
                        .put("actor_role", "ADMIN_BOD")
                        .put("to_request_state", "APPROVED")
                        .put("to_evidence_review_state", "PENDING_REVIEW")
                        .put("evidence_version", 3)
                        .put("evidence_kind", "BANK_TRANSFER_RECEIPT")
                        .put("created_at", "2026-12-29T09:15:00Z")
                )
                .put(
                    JSONObject()
                        .put("event_id", "ev-4")
                        .put("event_seq", 4)
                        .put("event_type", "EVIDENCE_UPLOADED")
                        .put("actor_user_id", "pm-user-1")
                        .put("actor_display_name", "QLDA Một")
                        .put("actor_role", "PROJECT_MANAGER")
                        .put("to_request_state", "APPROVED")
                        .put("to_evidence_review_state", "PENDING_REVIEW")
                        .put("evidence_version", 4)
                        .put("evidence_kind", if (paymentMethod == "BANK_TRANSFER") "BANK_TRANSFER_RECEIPT" else "CASH_HANDOVER_PHOTO")
                        .put("created_at", "2026-12-29T09:20:00Z")
                )
            return JSONObject()
                .put("request", req)
                .put("events", events)
                .put("evidence_versions", JSONArray())
        }

        // Verify strict actor_role separation for BOTH CASH and BANK_TRANSFER
        listOf("CASH", "BANK_TRANSFER").forEach { method ->
            val detail = SalaryAdvanceContract.parseRequestDetail(
                buildDetailJson(paymentMethod = method, includeBatch = true, includeBillsArray = true)
            )
            val ktBills = SalaryAdvanceContract.extractSingleDisbursementAccountantBills(detail)
            val qldaItems = SalaryAdvanceContract.extractQldaHandoverEvidenceItems(detail)

            // KT bills must include ONLY PROJECT_ACCOUNTANT (v1) and ADMIN_BOD (v3), NEVER PROJECT_MANAGER (v2, v4) even for BANK_TRANSFER_RECEIPT
            assertEquals("[$method] KT bills must exclude PROJECT_MANAGER", listOf(3, 1), ktBills.map { it.evidenceVersion })
            assertTrue(ktBills.all { it.actorRole == "PROJECT_ACCOUNTANT" || it.actorRole == "ADMIN_BOD" })

            // QLDA handover items must include ONLY PROJECT_MANAGER (v2, v4), sorted ascending for "Ảnh #1", "Ảnh #2"
            assertEquals("[$method] QLDA items must be oldest-to-newest", listOf(2, 4), qldaItems.map { it.evidenceVersion })
            assertTrue(qldaItems.all { it.actorRole == "PROJECT_MANAGER" })

            // Multi-bill disbursement_batch parsing + URL construction
            val batch = detail.request.disbursementBatch
            assertNotNull(batch)
            assertEquals("DC-20261229-01", batch!!.batchCode)
            assertEquals(2, batch.billCount)
            assertEquals(listOf("bill-1", "bill-2"), batch.bills.map { it.billId })
            val bill1Url = "https://placeholder.local${SalaryAdvanceContract.buildDisbursementBatchBillPath(batch.batchId, batch.bills[0].billId, batch.bills[0].uploadedAt)}".toHttpUrl()
            assertEquals("/api/salary-advance/disbursement-batches/batch-uuid-1/bill", bill1Url.encodedPath)
            assertEquals("bill-1", bill1Url.queryParameter("bill_id"))
            assertEquals("2026-12-29T09:01:00Z", bill1Url.queryParameter("v"))
        }

        // Legacy fallback when has_bill == true and bills is empty
        val legacyDetail = SalaryAdvanceContract.parseRequestDetail(
            buildDetailJson(paymentMethod = "BANK_TRANSFER", includeBatch = true, includeBillsArray = false)
        )
        val legacyBatch = legacyDetail.request.disbursementBatch!!
        assertTrue(legacyBatch.hasBill)
        assertTrue(legacyBatch.bills.isEmpty())
        assertEquals(1, legacyBatch.billCount)
        assertEquals(
            "/api/salary-advance/disbursement-batches/batch-uuid-1/bill",
            SalaryAdvanceContract.buildDisbursementBatchBillPath(legacyBatch.batchId, null, null)
        )

        // isPureQldaViewer gating
        val managedPrj = listOf(
            SalaryAdvanceManagedProjectOption("PRJ_01", "Dự án Bắc Ninh", true, true, "acct-1", "KT 1")
        )
        val purePm = SalaryAdvanceActorContext(
            appUserId = "pm-user-1",
            displayName = "QLDA Một",
            isProjectManager = true,
            isProjectAccountant = false,
            isSupervisoryViewer = false,
            isFullAdmin = false,
            isBod = false,
            managedProjects = managedPrj,
            authorizationDate = "2026-12-29",
            isDisbursingAccountant = false
        )
        assertTrue(SalaryAdvanceContract.isPureQldaViewer(purePm, legacyDetail.request))
        assertFalse(SalaryAdvanceContract.isPureQldaViewer(purePm.copy(isDisbursingAccountant = true), legacyDetail.request))
        assertFalse(SalaryAdvanceContract.isPureQldaViewer(purePm.copy(isProjectAccountant = true), legacyDetail.request))
        assertFalse(SalaryAdvanceContract.isPureQldaViewer(purePm.copy(isSupervisoryViewer = true), legacyDetail.request))
        assertFalse(SalaryAdvanceContract.isPureQldaViewer(purePm.copy(isFullAdmin = true), legacyDetail.request))
        assertFalse(SalaryAdvanceContract.isPureQldaViewer(purePm.copy(isBod = true), legacyDetail.request))

        // Simple QLDA evidence status labels
        assertEquals("Chờ Kế toán xác nhận", SalaryAdvanceContract.qldaSimpleEvidenceStatusLabel("PENDING_REVIEW"))
        assertEquals("Đã đối chiếu", SalaryAdvanceContract.qldaSimpleEvidenceStatusLabel("REVIEWED"))
        assertEquals("Cần chụp lại", SalaryAdvanceContract.qldaSimpleEvidenceStatusLabel("RETAKE_REQUIRED"))
    }

    @Test
    fun pr155Delta_quickPortraitValidation_postReviewedBillFlag_andRoleScopedCompletionFilter() {
        // 1. Quick WORKER_PORTRAIT validation (02955862)
        assertNull(SalaryAdvanceContract.validateQuickWorkerPortraitFile("image/jpeg", 512_000L))
        assertNull(SalaryAdvanceContract.validateQuickWorkerPortraitFile("image/png", 10L * 1024L * 1024L))
        assertTrue(
            SalaryAdvanceContract.validateQuickWorkerPortraitFile("application/pdf", 1000L)
                .orEmpty().contains("JPEG hoặc PNG")
        )
        assertTrue(
            SalaryAdvanceContract.validateQuickWorkerPortraitFile("image/jpeg", 0L)
                .orEmpty().contains("10 MB")
        )
        assertTrue(
            SalaryAdvanceContract.validateQuickWorkerPortraitFile("image/png", 10L * 1024L * 1024L + 1L)
                .orEmpty().contains("10 MB")
        )

        // Detail quick portrait gating matches Web BI 02955862 (PM OR Supervisory viewer)
        val managedPrj = listOf(SalaryAdvanceManagedProjectOption("PRJ_01", "Dự án BN", true, true, "a1", "KT 1"))
        val pmCtx = SalaryAdvanceActorContext(
            appUserId = "pm-1",
            displayName = "PM 1",
            isProjectManager = true,
            isProjectAccountant = false,
            isSupervisoryViewer = false,
            isFullAdmin = false,
            isBod = false,
            managedProjects = managedPrj,
            authorizationDate = "2026-12-29"
        )
        val supCtx = pmCtx.copy(isProjectManager = false, managedProjects = emptyList(), isSupervisoryViewer = true)
        val acctOnlyCtx = pmCtx.copy(isProjectManager = false, managedProjects = emptyList(), isProjectAccountant = true)
        val disbOnlyCtx = pmCtx.copy(isProjectManager = false, managedProjects = emptyList(), isDisbursingAccountant = true)

        fun makeReq(
            requestId: String = "r-1",
            paymentMethod: String = "CASH",
            requestState: String = "APPROVED",
            evidenceReviewState: String = "PENDING_REVIEW",
            disbursedAt: String? = null,
            hasCurrentEvidence: Boolean = false,
            hasBatchBill: Boolean = false
        ): SalaryAdvanceRequestSummary {
            val ev = if (hasCurrentEvidence) {
                SalaryAdvanceCurrentEvidenceMeta(
                    evidenceVersion = 1,
                    evidenceKind = if (paymentMethod == "BANK_TRANSFER") "BANK_TRANSFER_RECEIPT" else "CASH_HANDOVER_PHOTO",
                    mimeType = "image/jpeg",
                    sizeBytes = 1024L,
                    checksumSha256 = "abc",
                    uploadedByUserId = "disb-1",
                    uploadedByDisplayName = "KT chi",
                    uploadedAt = "2026-12-29T09:00:00Z",
                    reviewedByUserId = null,
                    reviewedByDisplayName = null,
                    reviewedAt = null,
                    reviewNote = null,
                    reviewedWorkerPortraitDocumentId = null,
                    reviewedWorkerPortraitVersion = null
                )
            } else null
            val batch = if (hasBatchBill) {
                SalaryAdvanceDisbursementBatchBadge(
                    batchId = "b-1",
                    batchCode = "DC-01",
                    requestCount = 1,
                    totalAmountVnd = "1000000",
                    recipientDisplayName = "PM 1",
                    hasBill = true,
                    billCount = 1
                )
            } else null
            return SalaryAdvanceRequestSummary(
                requestId = requestId,
                projectId = "PRJ_01",
                projectDisplayName = "Dự án BN",
                workerEntryId = "w-1",
                workerEmployeeCode = "hrp-1",
                workerDisplayName = "NLĐ 1",
                workerFirstWorkDate = "2026-10-01",
                workerRecruiterDisplayName = null,
                workerRecruiterCode = null,
                workerProviderType = "hrp",
                workerPortrait = null,
                requestedAmountVnd = "1000000",
                paymentMethod = paymentMethod,
                paymentDestinationSnapshot = null,
                initialContent = "",
                requestState = requestState,
                evidenceReviewState = evidenceReviewState,
                version = 2,
                createdByUserId = "pm-1",
                createdByDisplayName = "PM 1",
                decidedByUserId = null,
                decidedByDisplayName = null,
                decidedAt = null,
                decisionNote = null,
                handledExternallyByUserId = null,
                handledExternallyByDisplayName = null,
                handledExternallyAt = null,
                handledExternallyNote = null,
                withdrawnByUserId = null,
                withdrawnByDisplayName = null,
                withdrawnAt = null,
                withdrawnNote = null,
                currentEvidence = ev,
                currentProjectAccountant = null,
                allowedActions = com.example.data.SalaryAdvanceAllowedActions(canUploadEvidence = true),
                lastActivityAt = "2026-12-29T10:00:00Z",
                createdAt = "2026-12-29T08:00:00Z",
                updatedAt = "2026-12-29T10:00:00Z",
                disbursedAt = disbursedAt,
                disbursementBatch = batch
            )
        }

        val sampleReq = makeReq()
        assertTrue(SalaryAdvanceContract.canUploadQuickDetailPortrait(pmCtx, sampleReq))
        assertTrue(SalaryAdvanceContract.canUploadQuickDetailPortrait(supCtx, sampleReq))
        assertFalse(SalaryAdvanceContract.canUploadQuickDetailPortrait(acctOnlyCtx, sampleReq))
        assertFalse(SalaryAdvanceContract.canUploadQuickDetailPortrait(disbOnlyCtx, sampleReq))

        // 2. hasSalaryAdvanceDisbursementBill & post-REVIEWED missing bill flag (cce5cab3)
        val disbursedNoBill = makeReq(requestId = "r-no-bill", evidenceReviewState = "REVIEWED", disbursedAt = "2026-12-29T09:00:00Z")
        val disbursedSingleBill = makeReq(requestId = "r-single", evidenceReviewState = "REVIEWED", disbursedAt = "2026-12-29T09:00:00Z", hasCurrentEvidence = true)
        val disbursedBatchBill = makeReq(requestId = "r-batch", evidenceReviewState = "PENDING_REVIEW", disbursedAt = "2026-12-29T09:00:00Z", hasBatchBill = true)
        assertFalse(SalaryAdvanceContract.hasSalaryAdvanceDisbursementBill(disbursedNoBill))
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestMissingBill(disbursedNoBill))
        assertTrue(SalaryAdvanceContract.hasSalaryAdvanceDisbursementBill(disbursedSingleBill))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestMissingBill(disbursedSingleBill))
        assertTrue(SalaryAdvanceContract.hasSalaryAdvanceDisbursementBill(disbursedBatchBill))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestMissingBill(disbursedBatchBill))
        // Post-REVIEWED server-driven can_upload_evidence remains true
        assertTrue(disbursedNoBill.allowedActions.canUploadEvidence)

        // 3. Role-scoped completion filter & BANK_TRANSFER pre-REVIEWED visibility (27ae3d15, 67bd81da)
        assertEquals(
            SalaryAdvanceQueueRoleMode.DISBURSING_ONLY,
            SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode("ACCOUNTANT", isDisbursingAccountant = true, isProjectAccountant = false)
        )
        assertEquals(
            SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING,
            SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode("ACCOUNTANT", isDisbursingAccountant = true, isProjectAccountant = true)
        )
        assertEquals(
            SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT,
            SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode("ACCOUNTANT", isDisbursingAccountant = false, isProjectAccountant = true)
        )
        assertEquals(
            SalaryAdvanceQueueRoleMode.PM,
            SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode("PM", isDisbursingAccountant = false, isProjectAccountant = false)
        )
        assertEquals(
            SalaryAdvanceQueueRoleMode.SUPERVISORY,
            SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode("SUPERVISORY", isDisbursingAccountant = false, isProjectAccountant = false)
        )
        val disbCopy = SalaryAdvanceContract.getSalaryAdvanceCompletionFilterCopy(SalaryAdvanceQueueRoleMode.DISBURSING_ONLY)
        assertEquals("Chờ chi tiền", disbCopy.pendingLabel)
        assertEquals("Tự ẩn đơn đã xác nhận chi tiền (tải bill là tùy chọn)", disbCopy.pendingHint)

        val bankDisbursedPendingReview = makeReq(
            requestId = "r-bank-pending",
            paymentMethod = "BANK_TRANSFER",
            evidenceReviewState = "PENDING_REVIEW",
            disbursedAt = "2026-12-29T09:00:00Z",
            hasCurrentEvidence = true
        )
        // BANK_TRANSFER disbursed with bill is COMPLETED for DISBURSING_ONLY, but PENDING for PM, PROJECT_ACCOUNTANT, COMBINED & SUPERVISORY!
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(bankDisbursedPendingReview, SalaryAdvanceQueueRoleMode.DISBURSING_ONLY))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(bankDisbursedPendingReview, SalaryAdvanceQueueRoleMode.PM))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(bankDisbursedPendingReview, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(bankDisbursedPendingReview, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(bankDisbursedPendingReview, SalaryAdvanceQueueRoleMode.SUPERVISORY))

        // BI PR #156: Bill upload is optional for DISBURSING_ONLY — disbursed WITHOUT bill is COMPLETED ("Đã chi xong"),
        // while PM/PROJECT_ACCOUNTANT/COMBINED/SUPERVISORY close only when evidenceReviewState == "REVIEWED".
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBill, SalaryAdvanceQueueRoleMode.DISBURSING_ONLY))
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBill, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING))
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBill, SalaryAdvanceQueueRoleMode.SUPERVISORY))
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBill, SalaryAdvanceQueueRoleMode.PM))
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBill, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT))

        val disbursedNoBillPendingReview = makeReq(
            requestId = "r-disb-no-bill-pending",
            evidenceReviewState = "PENDING_REVIEW",
            disbursedAt = "2026-12-29T09:00:00Z",
            hasCurrentEvidence = false,
            hasBatchBill = false
        )
        assertTrue(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBillPendingReview, SalaryAdvanceQueueRoleMode.DISBURSING_ONLY))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBillPendingReview, SalaryAdvanceQueueRoleMode.PM))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBillPendingReview, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBillPendingReview, SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING))
        assertFalse(SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(disbursedNoBillPendingReview, SalaryAdvanceQueueRoleMode.SUPERVISORY))

        // Toolbar filter counts & auto-hide override when explicit search/filter applied
        val undisbursedOpen = makeReq(
            requestId = "r-undisbursed",
            evidenceReviewState = "NOT_UPLOADED",
            disbursedAt = null
        )
        val list = listOf(bankDisbursedPendingReview, disbursedSingleBill, disbursedNoBill, undisbursedOpen)
        val disbPending = SalaryAdvanceContract.filterSalaryAdvanceRequestsByCompletion(
            requests = list,
            completionFilter = SalaryAdvanceCompletionFilter.PENDING,
            roleMode = SalaryAdvanceQueueRoleMode.DISBURSING_ONLY,
            requestStateFilter = "ALL",
            evidenceStateFilter = "ALL",
            appliedSearch = ""
        )
        assertEquals(1, disbPending.pendingCount)
        assertEquals(3, disbPending.completedCount)
        assertTrue(disbPending.autoHidingCompleted)
        assertEquals(listOf("r-undisbursed"), disbPending.visibleRequests.map { it.requestId })

        val searchOverride = SalaryAdvanceContract.filterSalaryAdvanceRequestsByCompletion(
            requests = list,
            completionFilter = SalaryAdvanceCompletionFilter.PENDING,
            roleMode = SalaryAdvanceQueueRoleMode.DISBURSING_ONLY,
            requestStateFilter = "ALL",
            evidenceStateFilter = "ALL",
            appliedSearch = "hrp-1"
        )
        assertFalse(searchOverride.autoHidingCompleted)
        assertEquals(4, searchOverride.visibleRequests.size)
    }
}
