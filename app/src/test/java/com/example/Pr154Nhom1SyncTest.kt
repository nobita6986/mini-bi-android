package com.example

import com.example.data.CreateSalaryAdvanceValidationResult
import com.example.data.LeaveContract
import com.example.data.QuickBankAccountValidationResult
import com.example.data.SalaryAdvanceContract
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
}
