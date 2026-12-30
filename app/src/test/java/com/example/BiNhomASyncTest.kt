package com.example

import com.example.data.AttendanceTimeContract
import com.example.data.CrmAccess
import com.example.data.CrmBranchRef
import com.example.data.CrmContract
import com.example.data.SalaryAdvanceAllowedActions
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceQueueRoleMode
import com.example.data.SalaryAdvanceRequestSummary
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiNhomASyncTest {

    @Test
    fun pr156_disburserOptionalBill_copyAndCompletionGating() {
        val disbCopy = SalaryAdvanceContract.getSalaryAdvanceCompletionFilterCopy(
            SalaryAdvanceQueueRoleMode.DISBURSING_ONLY
        )
        assertEquals("Chờ chi tiền", disbCopy.pendingLabel)
        assertEquals("Đã chi xong", disbCopy.completedLabel)
        assertTrue(disbCopy.pendingHint.contains("tùy chọn"))

        val approvedDisbursedNoBill = SalaryAdvanceRequestSummary(
            requestId = "sa-156",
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
            paymentMethod = "CASH",
            paymentDestinationSnapshot = null,
            initialContent = "",
            requestState = "APPROVED",
            evidenceReviewState = "NOT_UPLOADED",
            version = 3,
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
            currentEvidence = null,
            currentProjectAccountant = null,
            allowedActions = SalaryAdvanceAllowedActions(canUploadEvidence = true),
            lastActivityAt = "2026-12-30T08:00:00Z",
            createdAt = "2026-12-30T07:00:00Z",
            updatedAt = "2026-12-30T08:00:00Z",
            disbursedAt = "2026-12-30T08:00:00Z"
        )

        assertTrue(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill,
                SalaryAdvanceQueueRoleMode.DISBURSING_ONLY
            )
        )
        assertFalse(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill,
                SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT
            )
        )
        assertFalse(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill,
                SalaryAdvanceQueueRoleMode.PM
            )
        )
        assertFalse(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill,
                SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING
            )
        )
        assertFalse(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill,
                SalaryAdvanceQueueRoleMode.SUPERVISORY
            )
        )
        assertTrue(
            SalaryAdvanceContract.isSalaryAdvanceRequestCompleted(
                approvedDisbursedNoBill.copy(evidenceReviewState = "REVIEWED"),
                SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT
            )
        )
    }

    @Test
    fun pr161_crmLeadTimestamps_parsingAndHcmFormatting() {
        val nowMs = AttendanceTimeContract.parseIsoInstantToEpochMillis("2026-12-30T10:00:00Z")
        val json = JSONObject()
            .put("ok", true)
            .put(
                "data",
                JSONObject()
                    .put(
                        "items",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("care_cycle_id", "cc-1")
                                    .put("contact_id", "ct-1")
                                    .put("full_name", "Nguyễn Văn A")
                                    .put("queue_state", "ASSIGNED")
                                    .put("stage", "CONTACTING")
                                    .put("created_at", "2026-12-28T01:00:00Z")
                                    .put("latest_source_at", "2026-12-30T08:00:00Z") // 15:00 HCM (2 hours ago)
                                    .put("assigned_at", "2026-12-30T08:30:00Z") // 15:30 HCM
                                    .put("last_attempt_at", "2026-12-30T09:15:00Z") // 16:15 HCM
                                    .put("last_meaningful_touch_at", "2026-12-30T09:00:00Z")
                                    .put("version", 1)
                            )
                            .put(
                                JSONObject()
                                    .put("care_cycle_id", "cc-2")
                                    .put("contact_id", "ct-2")
                                    .put("full_name", "Trần Thị B")
                                    .put("queue_state", "ASSIGNED")
                                    .put("stage", "NEW")
                                    .put("created_at", "2026-12-27T03:00:00Z") // 10:00 HCM (3 days ago)
                                    .put("version", 1)
                            )
                    )
                    .put("pagination", JSONObject().put("page", 1).put("page_size", 20).put("total", 2))
                    .put("pool_counts", JSONObject())
            )

        val page = CrmContract.parseLeadsPage(json, canManageCrm = false)
        assertEquals(2, page.items.size)

        val lead1 = page.items[0]
        assertEquals("2026-12-30T08:00:00Z", lead1.latestSourceAt)
        val sum1 = CrmContract.buildLeadTimestampsSummary(lead1, nowMs = nowMs)
        assertEquals("Vào: 30/12 15:00 (2 giờ trước)", sum1.sourceText)
        assertEquals("Giao: 30/12 15:30", sum1.assignedText)
        assertEquals("Chạm: 30/12 16:15", sum1.touchText)
        assertFalse(sum1.isUncontactedAssigned)

        val lead2 = page.items[1]
        assertNull(lead2.latestSourceAt)
        val sum2 = CrmContract.buildLeadTimestampsSummary(lead2, nowMs = nowMs)
        assertEquals("Vào: 27/12 10:00 (3 ngày trước)", sum2.sourceText)
        assertNull(sum2.assignedText)
        assertEquals("Chưa liên hệ", sum2.touchText)
        assertTrue(sum2.isUncontactedAssigned)

        assertEquals("Vừa xong", CrmContract.formatHcmRelativeAge("2026-12-30T09:59:45Z", nowMs))
        assertEquals("15 phút trước", CrmContract.formatHcmRelativeAge("2026-12-30T09:45:00Z", nowMs))
    }

    @Test
    fun pr162_crmBranchLeader_parsingAndBadgeCopy() {
        val defaultJson = JSONObject()
            .put("ok", true)
            .put(
                "data",
                JSONObject()
                    .put("can_access", true)
                    .put("is_full_admin", false)
                    .put("roles", JSONArray().put("CRM_MANAGER"))
                    .put("can_operate_leads", true)
                    .put("can_manage_crm", true)
            )
        val defaultAccess = CrmContract.parseCrmAccess(defaultJson)
        assertFalse(defaultAccess.isBranchScopedManager)
        assertTrue(defaultAccess.managedBranchIds.isEmpty())
        assertTrue(defaultAccess.managedBranches.isEmpty())
        assertNull(CrmContract.formatBranchLeaderScopeBadge(defaultAccess))

        val scopedJson = JSONObject()
            .put("ok", true)
            .put(
                "data",
                JSONObject()
                    .put("can_access", true)
                    .put("roles", JSONArray().put("CRM_MANAGER"))
                    .put("can_operate_leads", true)
                    .put("can_manage_crm", true)
                    .put("is_branch_scoped_manager", true)
                    .put("managed_branch_ids", JSONArray().put("br-1").put("br-2"))
                    .put(
                        "managed_branches",
                        JSONArray()
                            .put(
                                JSONObject()
                                    .put("branch_id", "br-1")
                                    .put("branch_code", "BN")
                                    .put("display_name", "Bắc Ninh")
                            )
                            .put(
                                JSONObject()
                                    .put("branch_id", "br-2")
                                    .put("code", "HY")
                                    .put("name", "Hưng Yên")
                            )
                    )
            )
        val scopedAccess = CrmContract.parseCrmAccess(scopedJson)
        assertTrue(scopedAccess.isBranchScopedManager)
        assertEquals(listOf("br-1", "br-2"), scopedAccess.managedBranchIds)
        assertEquals(listOf("Bắc Ninh", "Hưng Yên"), scopedAccess.managedBranches.map { it.displayName })
        assertEquals(
            "CRM Leader · Chi nhánh Bắc Ninh, Hưng Yên",
            CrmContract.formatBranchLeaderScopeBadge(scopedAccess)
        )

        val single = CrmAccess(
            isBranchScopedManager = true,
            managedBranches = listOf(CrmBranchRef("br-1", "BN", "Bắc Ninh"))
        )
        assertEquals("CRM Leader · Chi nhánh Bắc Ninh", CrmContract.formatBranchLeaderScopeBadge(single))

        val three = CrmAccess(
            isBranchScopedManager = true,
            managedBranches = listOf(
                CrmBranchRef("1", "BN", "Bắc Ninh"),
                CrmBranchRef("2", "HY", "Hưng Yên"),
                CrmBranchRef("3", "BG", "Bắc Giang")
            )
        )
        assertEquals("CRM Leader · Chi nhánh (3)", CrmContract.formatBranchLeaderScopeBadge(three))

        val emptyScoped = CrmAccess(isBranchScopedManager = true)
        assertEquals("CRM Leader · Theo chi nhánh", CrmContract.formatBranchLeaderScopeBadge(emptyScoped))
    }
}
