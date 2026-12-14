package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CrmAccess
import com.example.data.CrmCareCycleDetail
import com.example.data.CrmCareCycleItem
import com.example.data.CrmCatalogs
import com.example.data.CrmContactDetail
import com.example.data.CrmCycleIntakeStatus
import com.example.data.CrmLinkedWorkerProfile
import com.example.data.CrmPendingHandoffItem
import com.example.data.CrmPendingHandoffsResponse
import com.example.data.CrmProjectOption
import com.example.data.CrmQldaPendingDisputeItem
import com.example.data.CrmRecordAttemptInput
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PendingCrmDialSession
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerProfileEntity
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.CrmLead360BottomSheet
import com.example.ui.screens.CrmQldaHandoffsBottomSheet
import com.example.ui.screens.CrmQuickLogBottomSheet
import com.example.ui.screens.CrmTelesaleLeadCard
import com.example.ui.screens.WorkerEntryDetailDialog
import com.example.ui.screens.WorkerOperationsRowCard
import com.example.ui.screens.WorkerPrivilegedEditDialog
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
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class Sync5afc75b1UiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val cleanupCallbacks = mutableListOf<() -> Unit>()

    @After
    fun tearDown() {
        cleanupCallbacks.reversed().forEach { runCatching { it() } }
        cleanupCallbacks.clear()
    }

    private fun setupVm(dispatcher: Dispatcher): Triple<MiniBiViewModel, MockWebServer, MiniBiRepository> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val suffix = System.nanoTime().toString()
        val cookieFile = File(app.cacheDir, "sync5afc_ui_cookie_$suffix.enc")
        val prefsFile = File(app.cacheDir, "sync5afc_ui_prefs_$suffix.preferences_pb")
        val cipher = JvmAes256GcmCookieCipher()
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = cipher
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_sync5afc_ui")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        cleanupCallbacks.add {
            vm.cancelScopeForTest()
            repo.closeForTest()
            db.close()
            server.shutdown()
            cookieFile.delete()
            prefsFile.delete()
        }
        return Triple(vm, server, repo)
    }

    private fun sampleLoanDetail(entryId: String, name: String): WorkerEntryDetail = WorkerEntryDetail(
        entryId = entryId,
        submissionId = "sub-$entryId",
        version = 2,
        projectId = "PRJ_B",
        firstWorkDate = "2026-12-10",
        employeeCode = "CN101",
        recruiterId = "33333333-3333-4333-8333-333333333333",
        teamId = "TEAM_1",
        providerType = "hrp",
        laborType = "OFFICIAL",
        laborTypeDisplay = "Chính thức",
        displayName = name,
        gender = "MALE",
        dateOfBirth = "1998-01-01",
        nationalId = "001098011122",
        address = "Bắc Ninh",
        phone = "09****4567",
        generalNote = null,
        paymentState = null,
        bankId = null,
        bankName = null,
        accountNumber = null,
        accountHolderName = null,
        employmentStatus = "ON",
        employmentEffectiveDate = "2026-12-10",
        employmentStatusVersion = 1,
        portraitPreviewPath = null,
        portraitDownloadPath = null,
        documents = emptyList(),
        recruiterDisplay = "NV A",
        intakeConfirmationStatus = "PENDING",
        phoneMasked = true,
        assignmentKind = "TEMPORARY_LOAN",
        loanHomeEntryId = "22222222-2222-4333-8444-555555555502",
        loanHomeProjectName = "Dự án Chính A",
        countsForRecruitmentKpi = false
    )

    @Test
    fun `T1_2 T1_6 and T2_2 WorkerOperationsRowCard and WorkerEntryDetailDialog render masked phone CTA and temporary loan badges`() {
        val entryId = "11111111-2222-4333-8444-555555555501"
        val loanWorker = WorkerProfileEntity(
            cacheKey = "s::$entryId",
            scopeKey = "s",
            entryId = entryId,
            entryVersion = 2,
            submissionState = "SUBMITTED",
            employeeCode = "CN101",
            displayName = "Phạm Văn Tăng Cường",
            projectId = "PRJ_B",
            projectDisplay = "Dự án B",
            firstWorkDate = "2026-12-10",
            laborType = "OFFICIAL",
            laborTypeDisplay = "Chính thức",
            employmentStatus = "ON",
            recruiterId = "33333333-3333-4333-8333-333333333333",
            recruiterDisplay = "NV A",
            paymentSummary = "",
            pendingRequestSummary = "",
            lastDecisionSummary = "",
            isProjectManager = true,
            canView = true,
            canViewPii = true,
            canViewPayment = false,
            canProposeChange = false,
            canDirectEdit = true,
            intakeConfirmationStatus = "PENDING",
            assignmentKind = "TEMPORARY_LOAN",
            loanHomeEntryId = "22222222-2222-4333-8444-555555555502",
            loanHomeProjectName = "Dự án Chính A",
            countsForRecruitmentKpi = false,
            activeLoanOutProjectName = "Dự án X"
        )
        val maskedDetail = sampleLoanDetail(entryId, "Phạm Văn Tăng Cường")

        var detailClicked = false
        composeTestRule.setContent {
            MyApplicationTheme {
                Column {
                    WorkerOperationsRowCard(
                        worker = loanWorker,
                        onViewDetail = { detailClicked = true },
                        onProposeChange = {},
                        onDirectEdit = {}
                    )
                    WorkerEntryDetailDialog(
                        detail = maskedDetail,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Entire worker card is tappable to open detail (no bulky bordered "Xem chi tiết" button on list row)
        composeTestRule.onNodeWithTag("worker_detail_$entryId").assertIsDisplayed()
        composeTestRule.onNodeWithText("Xem chi tiết").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_detail_$entryId").performClick()
        assertTrue(detailClicked)

        composeTestRule.onNodeWithText("Đang tăng cường tại Dự án X").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Tăng cường từ Dự án Chính A").onFirst().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Không tính trùng KPI 30 ngày").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("09****4567 (đã ẩn một phần)").assertIsDisplayed()
    }

    @Test
    fun `T1_2 and T2_2 WorkerPrivilegedEditDialog keeps masked phone input empty and shows Ket thuc tang cuong label`() {
        val entryId = "11111111-2222-4333-8444-555555555511"
        val worker = WorkerProfileEntity(
            cacheKey = "s::$entryId",
            scopeKey = "s",
            entryId = entryId,
            entryVersion = 2,
            submissionState = "SUBMITTED",
            employeeCode = "CN102",
            displayName = "Nguyễn Thị Loan",
            projectId = "PRJ_B",
            projectDisplay = "Dự án B",
            firstWorkDate = "2026-12-10",
            laborType = "OFFICIAL",
            laborTypeDisplay = "Chính thức",
            employmentStatus = "ON",
            recruiterId = "33333333-3333-4333-8333-333333333333",
            recruiterDisplay = "NV A",
            paymentSummary = "",
            pendingRequestSummary = "",
            lastDecisionSummary = "",
            isProjectManager = true,
            canView = true,
            canViewPii = true,
            canViewPayment = false,
            canProposeChange = false,
            canDirectEdit = true,
            assignmentKind = "TEMPORARY_LOAN",
            loanHomeEntryId = "22222222-2222-4333-8444-555555555502",
            loanHomeProjectName = "Dự án Chính A",
            countsForRecruitmentKpi = false
        )
        val detail = sampleLoanDetail(entryId, "Nguyễn Thị Loan")

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkerPrivilegedEditDialog(
                    worker = worker,
                    baselineDetail = detail,
                    catalog = null,
                    busy = false,
                    error = null,
                    onDismiss = {},
                    onSubmit = { _, _, _ -> },
                    renderInDialog = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Kết thúc tăng cường", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Để trống để giữ nguyên số điện thoại hiện tại.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `T1_4 and T2_2 HomeRecruitOpsCardView routes TEMPORARY_LOAN_NOTIFICATION to targetEntryId decision and NEVER opens Direct Edit`() {
        val homeEntryId = "11111111-1111-4111-8111-111111111111"
        val targetEntryId = "22222222-2222-4222-8222-222222222222"
        val recordedCalls = CopyOnWriteArrayList<Pair<String, String>>()

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val body = request.body.readUtf8()
                recordedCalls.add("${request.method} $path" to body)
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555501",
                                "display_name": "QLDA Chính",
                                "capabilities": ["entry_read", "entry_create", "submission_create", "report_view"],
                                "scopes": [{"kind": "own", "reference": "own", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["managed", "recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/home/summary") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "generated_at": "2026-12-12T09:00:00Z",
                                "today_vn": "2026-12-12",
                                "actor": { "app_user_id": "11111111-2222-4333-8444-555555555501", "display_name": "QLDA Chính" },
                                "capabilities": {
                                  "has_recruitment_reporting_scope": false,
                                  "can_operate_crm": false,
                                  "can_manage_crm": false,
                                  "can_resolve_crm_disputes": true,
                                  "can_direct_entry": true,
                                  "is_project_manager": true
                                },
                                "cards_status": {
                                  "card_crm_manage": "ok",
                                  "card_recruit_ops": "ok"
                                },
                                "card_crm_manage": {
                                  "resolver_only_mode": true,
                                  "open_disputes_count": 1,
                                  "open_dispute_items": [
                                    {
                                      "dispute_id": "disp-99",
                                      "entry_id": "ent-99",
                                      "employee_code": "CN099",
                                      "full_name": "NLĐ Tranh Chấp",
                                      "worker_code": "NLD-000999",
                                      "project_name": "Samsung BN",
                                      "claimant_display_name": "TVV Lan",
                                      "qlda_response_status": "PENDING",
                                      "reason": "Ứng viên của tôi",
                                      "version": 1,
                                      "created_at": "2026-12-12T08:00:00Z"
                                    }
                                  ]
                                },
                                "card_recruit_ops": {
                                  "is_project_manager": true,
                                  "transfer_unread_count": 1,
                                  "pending_items": [
                                    {
                                      "issue_kind": "TEMPORARY_LOAN_NOTIFICATION",
                                      "entry_id": "$homeEntryId",
                                      "target_entry_id": "$targetEntryId",
                                      "notification_id": "notif-loan-9",
                                      "notification_kind": "TEMPORARY_LOAN",
                                      "worker_name": "Nguyễn Tăng Cường",
                                      "source_project_name": "Dự án Chính A",
                                      "target_project_id": "PRJ_B",
                                      "target_project_name": "Dự án Tăng Cường B",
                                      "project_id": "PRJ_A",
                                      "project_name": "Dự án Chính A"
                                    }
                                  ]
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/entries/$targetEntryId/temporary-loan/decision" && request.method == "POST" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "decision": "APPROVE",
                              "changed": true,
                              "replayed": false,
                              "target_entry_id": "$targetEntryId",
                              "home_entry_id": "$homeEntryId",
                              "counts_for_recruitment_kpi": false
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummary.value != null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_workspace_lazy_column").performScrollToNode(hasTestTag("home_card_crm_manage"))
        composeTestRule.onNodeWithText("Giải quyết khiếu nại ghi công").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_crm_manage_dispute_disp-99").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_workspace_lazy_column").performScrollToNode(hasTestTag("home_card_recruit_ops"))
        composeTestRule.onNodeWithTag("home_loan_approve_$targetEntryId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            recordedCalls.any { it.first == "POST /api/direct-entry/entries/$targetEntryId/temporary-loan/decision" }
        }
        val decisionBody = JSONObject(
            recordedCalls.first { it.first == "POST /api/direct-entry/entries/$targetEntryId/temporary-loan/decision" }.second
        )
        assertEquals("APPROVE", decisionBody.getString("decision"))
        assertFalse(decisionBody.has("idempotency_key"))
        assertFalse(
            "TEMPORARY_LOAN notification must NEVER target homeEntryId or open privileged-edit",
            recordedCalls.any { it.first.contains(homeEntryId) || it.first.contains("privileged-edit") }
        )
    }

    @Test
    fun `T1_3 and T2_1 CrmLead360BottomSheet renders workerCode mismatch 3 buttons target project and linked CCCD convert`() {
        val cycleId = "11111111-2222-4333-8444-555555555577"
        val recordedPosts = CopyOnWriteArrayList<Pair<String, String>>()
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val body = request.body.readUtf8()
                if (request.method == "POST") recordedPosts.add(path to body)
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"actor":{"app_user_id":"11111111-2222-4333-8444-555555555502","display_name":"TVV A","capabilities":[],"scopes":[{"kind":"own","reference":"own","valid_from":"2026-01-01","valid_to":null}]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"can_operate_leads":true,"can_manage_crm":false,"roles":["CRM_AGENT"]}}"""
                        )
                    path == "/api/crm/leads/$cycleId/convert-tier1" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversion":{"conversion_id":"cv-1","status":"WAITING_ENTRY"},"worker_id":"w-1","worker_code":"NLD-000123","created_new_worker":false}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        vm.loadCrmAccess(force = true)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            vm.crmAccess.value?.canOperateLeads == true
        }

        val intake = CrmCycleIntakeStatus(
            conversionId = "cv-old",
            conversionStatus = "WAITING_ENTRY",
            matchTier = "TIER1_WORKER_ID",
            targetProjectId = "PRJ_01",
            targetProjectName = "Samsung BN",
            advisorAppUserId = "u-tvv-1",
            advisorDisplayName = "TVV A",
            handoffNote = null,
            candidateEntryId = "55555555-2222-4333-8444-555555555555",
            actualEmployeeCode = "CN001",
            actualProjectId = "PRJ_02",
            actualProjectName = "Foxconn BG",
            actualProviderType = "hrp",
            actualRecruiterId = null,
            actualRecruiterName = "NV Khác",
            intakeConfirmationStatus = "PENDING",
            firstWorkDate = "2026-12-10",
            projectMismatch = true,
            sourceMismatch = false,
            hasMismatch = true,
            matchConfidenceNote = null,
            openDisputeId = null,
            openDisputeQldaStatus = "PENDING",
            canAcknowledgeOrDispute = true
        )
        val detail = CrmCareCycleDetail(
            cycle = CrmCareCycleItem(
                careCycleId = cycleId,
                contactId = "ct_1",
                fullName = "Lê Minh Anh",
                primaryPhone = "0912345678",
                phoneMasked = false,
                doNotContact = false,
                workerId = "44444444-2222-4333-8444-555555555544",
                workerCode = "NLD-000123",
                queueState = "ASSIGNED",
                stage = "PENDING_INTAKE",
                assignedAppUserId = "u-tvv-1",
                assignedDisplayName = "TVV A",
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
                latestSourceChannel = "FACEBOOK",
                targetProjectId = null, // initially blank -> submit MUST be disabled
                targetProjectName = null,
                targetIndustrialParkId = null,
                targetIndustrialParkName = null,
                hasNewInboundTouch = false,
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
                version = 3,
                createdAt = "2026-12-10T08:00:00Z",
                intakeStatus = intake
            ),
            protectionExpiresAt = null,
            contact = CrmContactDetail(
                contactId = "ct_1",
                fullName = "Lê Minh Anh",
                birthYear = 1999,
                gender = "MALE",
                desiredProvinceId = null,
                desiredIndustrialParkId = null,
                desiredProjectId = null,
                areaText = null,
                demandNote = null,
                doNotContact = false,
                dncReason = null,
                workerId = "44444444-2222-4333-8444-555555555544",
                workerCode = "NLD-000123",
                version = 1
            ),
            phones = emptyList(),
            leadSources = emptyList(),
            attempts = emptyList(),
            appointments = emptyList(),
            conversions = emptyList(),
            linkedWorkerProfile = CrmLinkedWorkerProfile(
                workerId = "44444444-2222-4333-8444-555555555544",
                workerCode = "NLD-000123",
                hasCccd12 = true,
                nationalId12 = "001099012345",
                displayName = "Lê Minh Anh",
                dateOfBirth = "1999-05-01",
                gender = "MALE",
                address = "Bắc Ninh"
            ),
            intakeStatus = intake
        )
        val catalogs = CrmCatalogs(
            projects = listOf(CrmProjectOption("PRJ_01", "Samsung BN"), CrmProjectOption("PRJ_02", "Foxconn BG"))
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                CrmLead360BottomSheet(
                    detail = detail,
                    access = CrmAccess(canAccess = true, canOperateLeads = true),
                    catalogs = catalogs,
                    busy = false,
                    viewModel = vm,
                    onOpenDisputeForLead = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("crm_360_worker_code_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_360_mismatch_dispute_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_360_ack_mismatch_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_360_open_mismatch_dispute_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_360_recheck_dispute_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("crm_convert_submit_button").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("crm_convert_project_chip_PRJ_01").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crm_convert_use_linked_cccd_toggle").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_convert_submit_button").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            recordedPosts.any { it.first == "/api/crm/leads/$cycleId/convert-tier1" }
        }
        val payload = JSONObject(recordedPosts.first { it.first.endsWith("/convert-tier1") }.second)
        assertEquals("PRJ_01", payload.getString("target_project_id"))
        assertTrue(payload.getBoolean("use_linked_worker_cccd"))
        assertFalse(payload.has("cccd"))
    }

    @Test
    fun `T2_1 CrmQldaHandoffsBottomSheet 1-tap Tiep nhan prefills draft and navigates to NEW_ENTRY`() {
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"actor":{"app_user_id":"11111111-2222-4333-8444-555555555503","display_name":"QLDA B","capabilities":["entry_read","entry_create","submission_create"],"scopes":[{"kind":"own","reference":"own","valid_from":"2026-01-01","valid_to":null}],"allowed_worker_tabs":["managed"]}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }

        val handoff = CrmPendingHandoffItem(
            conversionId = "cv-handoff-1",
            careCycleId = "cyc-h1",
            workerId = "w-h1",
            workerCode = "NLD-000555",
            fullName = "Vũ Thị Handoff",
            nationalId = "001099055555",
            nationalIdMasked = "0010****5555",
            phone = "0911223344",
            targetProjectId = "PRJ_01",
            targetProjectName = "Samsung BN",
            advisorAppUserId = "u-adv-1",
            advisorDisplayName = "TVV Hoa",
            advisorRecruiterId = "33333333-3333-4333-8333-333333333333",
            handoffNote = "Đi làm sáng mai",
            createdAt = "2026-12-12T08:00:00Z"
        )
        val qldaDispute = CrmQldaPendingDisputeItem(
            disputeId = "disp-q1",
            entryId = "ent-q1",
            careCycleId = "cyc-q1",
            workerId = "w-q1",
            workerCode = "NLD-000777",
            employeeCode = "CN555",
            workerName = "Trần Khiếu Nại",
            fullName = "Trần Khiếu Nại",
            projectId = "PRJ_01",
            projectName = "Samsung BN",
            targetProjectId = "PRJ_01",
            targetProjectName = "Samsung BN",
            firstWorkDate = "2026-12-10",
            liveEntryRecruiterName = "NV Khác",
            claimantAppUserId = "u-adv-1",
            claimantDisplayName = "TVV Hoa",
            reason = "Ứng viên do tôi giới thiệu",
            qldaResponseStatus = "PENDING",
            version = 1,
            createdAt = "2026-12-12T08:00:00Z"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                CrmQldaHandoffsBottomSheet(
                    handoffs = CrmPendingHandoffsResponse(
                        items = listOf(handoff),
                        totalCount = 1,
                        qldaDisputes = listOf(qldaDispute),
                        qldaDisputesCount = 1
                    ),
                    loading = false,
                    busy = false,
                    onRefresh = {},
                    onAcceptHandoff = { vm.acceptCrmHandoffToNewEntry(it) },
                    onRejectHandoff = { _, _ -> },
                    onRespondQldaDispute = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qlda_handoff_accept_cv-handoff-1").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(MainDestination.NEW_ENTRY, vm.currentDestination.value)
        val draft = vm.newWorkerDraftRows.first()
        assertEquals("PRJ_01", draft.projectId)
        assertEquals("001099055555", draft.cccd)
        assertEquals("Vũ Thị Handoff", draft.fullName)
        assertEquals("0911223344", draft.phone)
    }

    @Test
    fun `V1_0_2_12122026 declutter - NLD moves filters to bottom sheet, renders FAB and underline tabs, and full-card click opens detail`() {
        val entryId = "77771111-2222-4333-8444-555555555501"
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555588",
                                "display_name": "Đỗ Tuấn Anh 3",
                                "capabilities": ["entry_read", "entry_create", "submission_create"],
                                "scopes": [{"kind": "own", "reference": "own", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["recruited", "managed"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/workers") -> {
                        val reqScope = request.requestUrl?.queryParameter("scope") ?: "managed"
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "$reqScope",
                                  "summary": { "total_workers": 43, "project_count": 11, "recruiter_count": 1 },
                                  "items": [
                                    {
                                      "entry_id": "$entryId",
                                      "entry_version": 1,
                                      "submission_state": "SUBMITTED",
                                      "worker_code": "NLD-0003308",
                                      "employee_code": "hrp-2026-004891",
                                      "display_name": "Hà Thị Hường",
                                      "project_id": "PRJ_V",
                                      "project_display": "Công Ty Tnhh Valuetronics Việt Nam",
                                      "first_work_date": "2026-12-01",
                                      "provider_type": "hrp",
                                      "labor_type": "TEMPORARY",
                                      "labor_type_display": "Thời vụ",
                                      "employment_status": "ON",
                                      "intake_confirmation_status": "CONFIRMED",
                                      "recruiter_id": "33333333-3333-4333-8333-333333333333",
                                      "recruiter_display": "Đỗ Tuấn Anh 3",
                                      "allowed_actions": { "view": true, "propose_change": false, "direct_edit": true }
                                    }
                                  ],
                                  "page_size": 25,
                                  "has_more": false,
                                  "next_cursor": null
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        val actor = vm.currentActor.value!!
        var openedDetailId: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.WorkersAndDirectEntryScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {},
                    onOpenEntryDetail = { openedDetailId = it }
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            vm.workerRows.value.isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Underline tabs + unified search + FAB present; ZERO stacked filter chip rows on main list
        composeTestRule.onNodeWithTag("worker_scope_tab_recruited").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_open_filter_sheet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_source_filter_hrp_direct").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_status_filter_ON").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mọi trạng thái").assertDoesNotExist()

        // Full-name worker card clickable without bulky "Xem chi tiết" button
        composeTestRule.onNodeWithText("Hà Thị Hường", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Xem chi tiết").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_detail_$entryId").performClick()
        assertEquals(entryId, openedDetailId)

        // Open Bộ lọc NLĐ bottom sheet -> apply source + status filter -> active badge + dismissible strip -> clear
        composeTestRule.onNodeWithTag("worker_open_filter_sheet_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_filter_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_source_filter_vendor").performClick()
        composeTestRule.onNodeWithTag("worker_status_filter_ON").performClick()
        composeTestRule.onNodeWithTag("worker_filter_apply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_active_filter_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_active_filter_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_clear_filters_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_active_filter_badge", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `V1_0_2_12122026 declutter - Home formats work-report dates as dd_MM_yyyy, removes Mo button soup, and keeps calm Card 0`() {
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555591",
                                "display_name": "Đỗ Tuấn Anh 3",
                                "capabilities": ["entry_read", "report_view"],
                                "scopes": [{"kind": "all", "reference": "all", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["managed", "recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/home/summary") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "generated_at": "2026-12-12T07:40:00.000Z",
                                "today_vn": "2026-12-12",
                                "actor": { "app_user_id": "11111111-2222-4333-8444-555555555591", "display_name": "Đỗ Tuấn Anh 3", "employee_code": "HRP0041" },
                                "capabilities": {
                                  "has_recruitment_reporting_scope": true,
                                  "can_operate_crm": false,
                                  "can_direct_entry": true,
                                  "is_project_manager": true,
                                  "can_access_leave": true,
                                  "allowed_worker_tabs": ["managed", "recruited"]
                                },
                                "cards_status": { "profile_banner": "ok", "card_attendance_self": "ok" },
                                "profile_banner": {
                                  "profile_state": "LINKED",
                                  "read_only": true,
                                  "href": "/profile",
                                  "missing_fields": ["phone", "contact_email", "address", "job_title"],
                                  "missing_count": 4,
                                  "is_complete": false,
                                  "person_id": "p-41",
                                  "employee_code": "HRP0041"
                                },
                                "card_attendance_self": {
                                  "today_vn": "2026-12-12",
                                  "today_checkin": { "checked_in": false, "checkin_count": 0 },
                                  "month_attendance": { "year_month": "2026-12", "checked_in_days": 7, "total_checkins": 14, "approved_leave_days_units": 0, "approved_explanations_count": 0 },
                                  "leave": { "profile_configured": true, "employment_status": "OFFICIAL", "available_units": 12, "reserved_units": 0, "pending_requests_count": 0, "carry_over_units": 0 },
                                  "my_explanations": { "pending_count": 0, "today_eligible_missing_or_late_count": 3 },
                                  "my_work_reports": {
                                    "has_obligations": true,
                                    "active_count": 3,
                                    "overdue_count": 3,
                                    "rejected_count": 0,
                                    "items": [
                                      { "obligation_id": "ob-1", "template_name": "Báo cáo công việc hằng ngày", "period_key": "2026-11-05", "due_at": "2026-11-05T17:00:00Z", "submission_state": "NOT_STARTED", "is_overdue": true },
                                      { "obligation_id": "ob-2", "template_name": "Báo cáo công việc hằng ngày", "period_key": "2026-11-06", "due_at": "2026-11-06T17:00:00Z", "submission_state": "NOT_STARTED", "is_overdue": true },
                                      { "obligation_id": "ob-3", "template_name": "Báo cáo công việc hằng ngày", "period_key": "2026-11-07", "due_at": "2026-11-07T17:00:00Z", "submission_state": "NOT_STARTED", "is_overdue": true }
                                    ]
                                  },
                                  "bulletins": { "unread_count": 0, "items": [] }
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummary.value != null
        }
        composeTestRule.waitForIdle()

        // Hero shows full user name without truncation or boxed "Làm mới" button; hides empty read-only Bio matching Web BI
        composeTestRule.onNodeWithText("Xin chào, Đỗ Tuấn Anh 3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_bio").assertDoesNotExist()
        composeTestRule.onNodeWithText("nhóm việc ưu tiên cao", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Mọi nhóm việc đang ổn định", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Làm mới").assertDoesNotExist()
        // Sleek 1-row Card 0 keeps mandatory read-only copy and omits boxed "Xem hồ sơ" button
        composeTestRule.onNodeWithText(com.example.data.MANDATORY_PROFILE_READ_ONLY_COPY, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Xem hồ sơ").assertDoesNotExist()

        // Scroll to Công việc & Cá nhân -> verify dd/MM/yyyy dates, ZERO raw ISO dates, ZERO "Mở" button soup
        composeTestRule.onNodeWithTag("home_workspace_lazy_column").performScrollToNode(hasTestTag("home_card_attendance_self"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Quá hạn · 05/11/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Quá hạn · 06/11/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2026-11-05", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("2026-11-06", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("2026-11-07", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_work_reports_view_all_row").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mở").assertDoesNotExist()
    }

    @Test
    fun `V1_0_2_12122026 declutter - HrpUnderlineTabs renders cleanly and switches selection state`() {
        val selected = androidx.compose.runtime.mutableStateOf("CREATE")
        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.HrpUnderlineTabs(
                    items = listOf(
                        com.example.ui.components.HrpSegmentedTabItem("CREATE", "Tạo yêu cầu", testTag = "test_tab_create"),
                        com.example.ui.components.HrpSegmentedTabItem("LIST", "Danh sách yêu cầu", badgeCount = 2, testTag = "test_tab_list")
                    ),
                    selectedKey = selected.value,
                    onSelect = { selected.value = it }
                )
            }
        }
        composeTestRule.onNodeWithTag("test_tab_create").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_tab_list").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("LIST", selected.value)
    }

    @Test
    fun `V1_0_3_12122026 micro-polish - showBanner is visible immediately, resets on new banner, survives welcome-name swap, and auto-dismisses after 3s`() {
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
        }
        val (vm, _, _) = setupVm(dispatcher)

        assertEquals(3_000L, MiniBiViewModel.BANNER_AUTO_DISMISS_MS)

        // 1. Synchronous visibility + welcome-name resolution race fix
        vm.showBanner("Xin chào HRP-0008")
        assertEquals("Xin chào HRP-0008", vm.statusBannerMessage.value)

        // Advance 1.0s: still showing, then resolve full name in-place
        ShadowLooper.idleMainLooper(1_000L, TimeUnit.MILLISECONDS)
        assertEquals("Xin chào HRP-0008", vm.statusBannerMessage.value)
        vm.updateWelcomeBannerIfStillShowing("HRP-0008", "Nguyễn Thị Mây")
        assertEquals("Xin chào Nguyễn Thị Mây", vm.statusBannerMessage.value)

        // Advance 2.1s more (total 3.1s from login banner): MUST auto-dismiss to null!
        ShadowLooper.idleMainLooper(2_100L, TimeUnit.MILLISECONDS)
        assertNull("Welcome banner updated with full name must still auto-dismiss after 3s", vm.statusBannerMessage.value)

        // 2. Subsequent showBanner resets the 3s timer cleanly
        vm.showBanner("Thông báo 1")
        assertEquals("Thông báo 1", vm.statusBannerMessage.value)
        ShadowLooper.idleMainLooper(2_200L, TimeUnit.MILLISECONDS)
        assertEquals("Thông báo 1", vm.statusBannerMessage.value)

        vm.showBanner("Thông báo 2")
        assertEquals("Thông báo 2", vm.statusBannerMessage.value)
        // 1.5s after 2nd banner (3.7s after 1st): old timer MUST have been cancelled so 2nd banner stays visible
        ShadowLooper.idleMainLooper(1_500L, TimeUnit.MILLISECONDS)
        assertEquals("Thông báo 2", vm.statusBannerMessage.value)

        // 1.6s more (3.1s after 2nd banner): auto-dismissed to null
        ShadowLooper.idleMainLooper(1_600L, TimeUnit.MILLISECONDS)
        assertNull("Replaced banner must auto-dismiss 3s after the latest showBanner call", vm.statusBannerMessage.value)

        // 3. Manual clearBanner dismisses immediately
        vm.showBanner("Lỗi tạm thời", isError = true)
        assertEquals("Lỗi tạm thời", vm.statusBannerMessage.value)
        assertTrue(vm.statusBannerIsError.value)
        vm.clearBanner()
        assertNull(vm.statusBannerMessage.value)
        assertFalse(vm.statusBannerIsError.value)
    }

    @Test
    fun `V1_0_3_12122026 micro-polish - Home at 360dp renders full Chua cham cong and 2-line Card 0 subtitle with zero truncation`() {
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555592",
                                "display_name": "Nguyễn Thị Mây",
                                "capabilities": ["entry_read", "report_view"],
                                "scopes": [{"kind": "own", "reference": "own", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/home/summary") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "generated_at": "2026-12-12T08:35:00.000Z",
                                "today_vn": "2026-12-12",
                                "actor": { "app_user_id": "11111111-2222-4333-8444-555555555592", "display_name": "Nguyễn Thị Mây", "employee_code": "HRP-0008" },
                                "capabilities": {
                                  "has_recruitment_reporting_scope": true,
                                  "can_operate_crm": false,
                                  "can_direct_entry": true,
                                  "is_project_manager": false,
                                  "can_access_leave": true,
                                  "allowed_worker_tabs": ["recruited"]
                                },
                                "cards_status": { "profile_banner": "ok", "card_attendance_self": "ok" },
                                "profile_banner": {
                                  "profile_state": "LINKED",
                                  "read_only": true,
                                  "href": "/profile",
                                  "missing_fields": ["phone", "contact_email", "address", "job_title", "cccd", "bank", "dob"],
                                  "missing_count": 7,
                                  "is_complete": false,
                                  "person_id": "p-08",
                                  "employee_code": "HRP-0008"
                                },
                                "card_attendance_self": {
                                  "today_vn": "2026-12-12",
                                  "today_checkin": { "checked_in": false, "checkin_count": 0 },
                                  "month_attendance": { "year_month": "2026-12", "checked_in_days": 7, "total_checkins": 14, "approved_leave_days_units": 0, "approved_explanations_count": 0 },
                                  "leave": { "profile_configured": false, "employment_status": "PROBATION", "available_units": 0, "reserved_units": 0, "pending_requests_count": 0, "carry_over_units": 0 },
                                  "my_explanations": { "pending_count": 0, "today_eligible_missing_or_late_count": 4 },
                                  "my_work_reports": { "has_obligations": false, "active_count": 0, "overdue_count": 0, "rejected_count": 0, "items": [] },
                                  "bulletins": { "unread_count": 0, "items": [] }
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    MiniBiAppRoot(viewModel = vm)
                }
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummary.value != null
        }
        composeTestRule.waitForIdle()

        // Card 0 read-only subtitle allows >= 2 lines with softWrap and full copy (no 1-line "cập n..." truncation)
        val card0Node = composeTestRule
            .onNodeWithTag("home_profile_banner_readonly_subtitle", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val card0Layouts = mutableListOf<TextLayoutResult>()
        card0Node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(card0Layouts)
        assertTrue("Card 0 subtitle must expose TextLayoutResult", card0Layouts.isNotEmpty())
        val card0Layout = card0Layouts.first()
        assertEquals(com.example.data.MANDATORY_PROFILE_READ_ONLY_COPY, card0Layout.layoutInput.text.text)
        assertTrue("Card 0 subtitle must allow maxLines >= 2 (got ${card0Layout.layoutInput.maxLines})", card0Layout.layoutInput.maxLines >= 2)
        assertTrue("Card 0 subtitle must wrap cleanly", card0Layout.layoutInput.softWrap)
        assertEquals(12.sp, card0Layout.layoutInput.style.fontSize)
        assertEquals(16.sp, card0Layout.layoutInput.style.lineHeight)
        assertFalse("Card 0 subtitle must not overflow height at 360dp", card0Layout.didOverflowHeight)

        // Numeric vs text KPI classification helper
        assertFalse(com.example.ui.screens.isCompactNumericKpiValue("Chưa chấm công"))
        assertFalse(com.example.ui.screens.isCompactNumericKpiValue("Chưa cài"))
        assertTrue(com.example.ui.screens.isCompactNumericKpiValue("7 ngày"))
        assertTrue(com.example.ui.screens.isCompactNumericKpiValue("14"))

        // Công việc & Cá nhân renders full "Chưa chấm công" with maxLines >= 2, compact font, no ellipsis
        composeTestRule.onNodeWithTag("home_workspace_lazy_column")
            .performScrollToNode(hasTestTag("home_card_attendance_self"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Chưa chấm công", useUnmergedTree = true).assertIsDisplayed()
        val checkinNode = composeTestRule
            .onNodeWithTag("home_kpi_today_checkin_value", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
        val checkinLayouts = mutableListOf<TextLayoutResult>()
        checkinNode.config[SemanticsActions.GetTextLayoutResult].action?.invoke(checkinLayouts)
        assertTrue("Today check-in KPI must expose TextLayoutResult", checkinLayouts.isNotEmpty())
        val checkinLayout = checkinLayouts.first()
        assertEquals("Chưa chấm công", checkinLayout.layoutInput.text.text)
        assertTrue("Today check-in KPI must allow maxLines >= 2 (got ${checkinLayout.layoutInput.maxLines})", checkinLayout.layoutInput.maxLines >= 2)
        assertTrue("Today check-in KPI must wrap cleanly", checkinLayout.layoutInput.softWrap)
        assertTrue("Text KPI font size should be 13.5sp..15sp (got ${checkinLayout.layoutInput.style.fontSize})", checkinLayout.layoutInput.style.fontSize.value in 13.5f..15f)
        assertEquals(TextOverflow.Clip, checkinLayout.layoutInput.overflow)
        assertFalse("Chưa chấm công must NOT overflow height at 360dp", checkinLayout.didOverflowHeight)
    }

    @Test
    fun `V1_0_3_12122026 micro-polish - HrpCompactFab renders Cap moi and Them Lead at compact 44dp height`() {
        var workersClicks = 0
        var crmClicks = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                Column {
                    com.example.ui.components.HrpCompactFab(
                        label = "Cấp mới",
                        onClick = { workersClicks++ },
                        modifier = Modifier.testTag("go_to_new_entry_from_workers")
                    )
                    com.example.ui.components.HrpCompactFab(
                        label = "Thêm Lead",
                        onClick = { crmClicks++ },
                        modifier = Modifier.testTag("crm_open_new_lead_sheet_button")
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val capMoiNode = composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertIsDisplayed()
        val themLeadNode = composeTestRule.onNodeWithTag("crm_open_new_lead_sheet_button").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cấp mới", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thêm Lead", useUnmergedTree = true).assertIsDisplayed()

        val capMoiHeight = capMoiNode.getUnclippedBoundsInRoot().height
        val themLeadHeight = themLeadNode.getUnclippedBoundsInRoot().height
        assertTrue("Cấp mới FAB height ($capMoiHeight) must be within 44dp..46dp", capMoiHeight >= 44.dp && capMoiHeight <= 46.dp)
        assertTrue("Thêm Lead FAB height ($themLeadHeight) must be within 44dp..46dp", themLeadHeight >= 44.dp && themLeadHeight <= 46.dp)

        capMoiNode.performClick()
        themLeadNode.performClick()
        assertEquals(1, workersClicks)
        assertEquals(1, crmClicks)
    }

    @Test
    fun `V1_0_4_12122026 crm-refine - CrmQuickLogBottomSheet renders sleek HrpTonalChip pills, DNC toggle gate, soft note input, and 46dp CTA`() {
        val target = PendingCrmDialSession(
            careCycleId = "cyc-refine-1",
            leadDisplayName = "Hoàng Thanh Trúc",
            phoneDisplay = "0366067009",
            expectedVersion = 4,
            launchedAtMonotonicMs = 1_000L
        )
        var submitted: CrmRecordAttemptInput? = null
        val managerMode = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                CrmQuickLogBottomSheet(
                    target = target,
                    canManageCrm = managerMode.value,
                    busy = false,
                    onSubmit = { submitted = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Agent mode: DNC outcome & toggle MUST stay hidden
        composeTestRule.onNodeWithTag("crm_quick_log_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_quicklog_outcome_CONNECTED_DO_NOT_CONTACT").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_quicklog_dnc_toggle").assertDoesNotExist()

        // Sleek compact HrpTonalChip pills (<= 40dp visual height, not bloated 48dp M3 FilterChip bricks)
        val channelChip = composeTestRule.onNodeWithTag("crm_quicklog_channel_ZALO").assertIsDisplayed()
        val channelHeight = channelChip.getUnclippedBoundsInRoot().height
        assertTrue("HrpTonalChip height ($channelHeight) must stay compact (34dp..40dp)", channelHeight >= 33.dp && channelHeight <= 40.dp)
        channelChip.performClick()

        composeTestRule.onNodeWithTag("crm_quicklog_outcome_NO_ANSWER").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crm_quicklog_callback_PLUS_2H").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crm_quicklog_stage_CONTACTING").performScrollTo().performClick()

        // Switch to Manager mode -> DNC toggle row appears and works cleanly
        composeTestRule.runOnIdle { managerMode.value = true }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_quicklog_dnc_toggle").performScrollTo().assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("crm_quicklog_note_input").performScrollTo().performTextInput("Khách hẹn gọi lại chiều nay")
        val submitBtn = composeTestRule.onNodeWithTag("crm_quicklog_submit_button").performScrollTo().assertIsDisplayed()
        val submitHeight = submitBtn.getUnclippedBoundsInRoot().height
        assertTrue("Primary CTA height ($submitHeight) must be refined ~46dp", submitHeight >= 45.dp && submitHeight <= 48.dp)
        submitBtn.performClick()
        composeTestRule.waitForIdle()

        val result = submitted
        assertTrue("Quick-Log submit callback must fire", result != null)
        assertEquals("ZALO", result!!.channel)
        assertEquals("NO_ANSWER", result.outcomeCode)
        assertEquals("CONTACTING", result.newStage)
        assertEquals("Khách hẹn gọi lại chiều nay", result.summaryNote)
        assertTrue(result.markDoNotContact)
        assertTrue(!result.nextActionDueAt.isNullOrBlank())
    }

    @Test
    fun `V1_0_4_12122026 crm-refine - CrmTelesaleLeadCard renders calm inline Goi and Ghi nhanh actions while enforcing phoneMasked lock`() {
        val dialableId = "cyc-card-dial-1"
        val maskedId = "cyc-card-mask-2"
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"actor":{"app_user_id":"11111111-2222-4333-8444-555555555521","display_name":"Phạm Thành Luân","capabilities":[],"scopes":[{"kind":"own","reference":"own","valid_from":"2026-01-01","valid_to":null}]}}"""
                        )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (vm, _, _) = setupVm(dispatcher)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }

        val dialableLead = CrmCareCycleItem(
            careCycleId = dialableId,
            contactId = "ct-1",
            fullName = "Hoàng Thanh Trúc",
            primaryPhone = "0366067009",
            phoneMasked = false,
            doNotContact = false,
            workerId = "w-1",
            workerCode = "NLD-0001174",
            queueState = "ASSIGNED",
            stage = "NEW",
            assignedAppUserId = "u-1",
            assignedDisplayName = "Phạm Thành Luân",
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
            latestSourceChannel = "OFFBOARDING",
            targetProjectId = "PRJ_DY",
            targetProjectName = "Công Ty TNHH Dongyang Electronics Việt Nam",
            targetIndustrialParkId = null,
            targetIndustrialParkName = null,
            hasNewInboundTouch = false,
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
            version = 2,
            createdAt = "2026-12-12T08:00:00Z"
        )
        val maskedLead = dialableLead.copy(
            careCycleId = maskedId,
            fullName = "Văn Thị Thanh Chúc",
            primaryPhone = "03****7009",
            phoneMasked = true,
            workerCode = "NLD-0001773"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Column {
                    CrmTelesaleLeadCard(lead = dialableLead, canManageCrm = false, viewModel = vm)
                    CrmTelesaleLeadCard(lead = maskedLead, canManageCrm = false, viewModel = vm)
                }
            }
        }
        composeTestRule.waitForIdle()

        // Dialable card shows clean name, phone, worker code, inline Gọi + Ghi nhanh
        composeTestRule.onNodeWithTag("crm_lead_card_$dialableId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_lead_worker_code_$dialableId", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Hoàng Thanh Trúc", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0366067009", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_lead_call_$dialableId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_lead_quicklog_$dialableId").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Ghi nhanh", useUnmergedTree = true).onFirst().assertIsDisplayed()

        // Masked card MUST hide Gọi (`tel:`) while keeping Ghi nhanh clickable
        composeTestRule.onNodeWithTag("crm_lead_call_$maskedId").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_lead_quicklog_$maskedId").assertIsDisplayed()

        // Clicking Ghi nhanh opens Quick-Log target for that lead
        composeTestRule.onNodeWithTag("crm_lead_quicklog_$dialableId").performClick()
        composeTestRule.waitForIdle()
        assertEquals(dialableId, vm.activeCrmQuickLogTarget.value?.careCycleId)
        assertEquals("Hoàng Thanh Trúc", vm.activeCrmQuickLogTarget.value?.leadDisplayName)
    }
}
