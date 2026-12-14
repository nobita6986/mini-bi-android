package com.example

import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CccdDecodedQrPayload
import com.example.data.CrmContract
import com.example.data.MANDATORY_PROFILE_READ_ONLY_COPY
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.OverviewModeSwitcherBar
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class HomeAndCrmBatch1UiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val activeCleanup = mutableListOf<() -> Unit>()

    @After
    fun tearDown() {
        activeCleanup.asReversed().forEach { runCatching { it() } }
        activeCleanup.clear()
    }

    private fun setupTestEnv(dispatcher: Dispatcher, preSeedCookie: Boolean = true): Triple<MiniBiViewModel, MockWebServer, MiniBiRepository> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()

        val cookieFile = File(app.cacheDir, "b1_cookie_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "b1_anchor_${System.nanoTime()}.enc")
        val savedFile = File(app.cacheDir, "b1_saved_${System.nanoTime()}.enc")
        val draftsFile = File(app.cacheDir, "b1_drafts_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "b1_prefs_${System.nanoTime()}.preferences_pb")

        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedFile,
            directEntryDraftsStorageFile = draftsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        if (preSeedCookie) {
            repo.cookieJar.saveFromResponse(
                server.url("/api/auth/session"),
                listOf(
                    Cookie.Builder()
                        .name("mini_bi_sid")
                        .value("test_sid")
                        .hostOnlyDomain(server.hostName)
                        .path("/")
                        .expiresAt(System.currentTimeMillis() + 3_600_000L)
                        .build()
                )
            )
        }
        val vm = MiniBiViewModel(app, repo)
        activeCleanup.add {
            runCatching { vm.cancelScopeForTest() }
            runCatching { server.shutdown() }
            runCatching { db.close() }
            listOf(cookieFile, anchorFile, savedFile, draftsFile, prefsFile).forEach { runCatching { it.delete() } }
        }
        return Triple(vm, server, repo)
    }

    private fun collectAllRenderedStrings(root: SemanticsNodeInteraction): String {
        val sb = StringBuilder()
        fun walk(node: androidx.compose.ui.semantics.SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { sb.appendLine(it.text) }
            node.config.getOrNull(SemanticsProperties.EditableText)?.let { sb.appendLine(it.text) }
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { sb.appendLine(it) }
            node.children.forEach(::walk)
        }
        walk(root.fetchSemanticsNode())
        return sb.toString()
    }

    @Test
    fun `narrow360dpViewport 50_50 switcher minHeight44dp zeroOverflow and 5SlotBottomBar with More overflow sheet`() {
        val actorId = "11111111-2222-4333-8444-555555555501"
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$actorId",
                                "display_name": "Trần Quản Lý",
                                "capabilities": ["entry_read", "entry_create", "submission_create", "report_view"],
                                "scopes": [{"kind": "all", "reference": "all", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["managed", "recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "can_access": true,
                                "is_full_admin": false,
                                "roles": ["CRM_MANAGER"],
                                "can_operate_leads": true,
                                "can_self_claim_queue": true,
                                "can_manage_crm": true,
                                "can_admin_crm": false,
                                "can_view_bod_analytics": true,
                                "actor_person_id": null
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
                                "generated_at": "2026-12-11T02:00:00.000Z",
                                "today_vn": "2026-12-11",
                                "actor": { "app_user_id": "$actorId", "display_name": "Trần Quản Lý", "employee_code": "HRP088" },
                                "capabilities": {
                                  "has_recruitment_reporting_scope": true,
                                  "recruitment_reporting_audience": "all",
                                  "can_operate_crm": true,
                                  "can_manage_crm": true,
                                  "can_direct_entry": true,
                                  "is_project_manager": true,
                                  "can_access_leave": true,
                                  "allowed_worker_tabs": ["managed"]
                                },
                                "cards_status": { "profile_banner": "ok", "card_attendance_self": "ok" },
                                "profile_banner": {
                                  "profile_state": "LINKED",
                                  "read_only": true,
                                  "href": "/profile",
                                  "missing_fields": [],
                                  "missing_count": 0,
                                  "is_complete": true,
                                  "person_id": "22222222-2222-4333-8444-555555555501",
                                  "employee_code": "HRP088",
                                  "job_title": "Trưởng nhóm"
                                },
                                "card_attendance_self": {
                                  "today_vn": "2026-12-11",
                                  "today_checkin": { "checked_in": false, "checkin_count": 0 },
                                  "month_attendance": { "year_month": "2026-12", "checked_in_days": 8, "total_checkins": 16, "approved_leave_days_units": 0, "approved_explanations_count": 0 },
                                  "leave": { "profile_configured": true, "employment_status": "OFFICIAL", "available_units": 10, "reserved_units": 0, "pending_requests_count": 0, "carry_over_units": 0 },
                                  "my_explanations": { "pending_count": 0, "today_eligible_missing_or_late_count": 0 },
                                  "my_work_reports": { "has_obligations": false, "active_count": 0, "overdue_count": 0, "rejected_count": 0, "items": [] },
                                  "bulletins": { "unread_count": 0, "items": [] }
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/hrp-profiles/me" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "profile_state": "LINKED",
                                "viewer_mode": "SELF",
                                "can_edit_fields": false,
                                "person": {
                                  "person_id": "22222222-2222-4333-8444-555555555501",
                                  "employee_code": "HRP088",
                                  "full_name": "Trần Quản Lý",
                                  "status": "ACTIVE",
                                  "job_title": "Trưởng nhóm",
                                  "missing_fields": []
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0,"items":[]}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.canAccess == true
        }
        // Cold-start MUST land on Công & Phép (ATTENDANCE) by default
        assertEquals(MainDestination.ATTENDANCE, vm.currentDestination.value)

        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummary.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Verify 5-Slot Bottom Bar (`[Tổng quan, CRM, Công & Phép, NLĐ, Thêm]`) with Công & Phép at Slot #3 (DEAD CENTER!)
        val dashBounds = composeTestRule.onNodeWithTag("bottom_nav_dashboard").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val crmBounds = composeTestRule.onNodeWithTag("bottom_nav_crm").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val attBounds = composeTestRule.onNodeWithTag("bottom_nav_attendance").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val workersBounds = composeTestRule.onNodeWithTag("bottom_nav_workers").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val moreBounds = composeTestRule.onNodeWithTag("bottom_nav_more").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected bottom bar left-to-right order [DASHBOARD, CRM, ATTENDANCE (Slot #3 center), WORKERS, MORE]",
            dashBounds.left < crmBounds.left &&
                crmBounds.left < attBounds.left &&
                attBounds.left < workersBounds.left &&
                workersBounds.left < moreBounds.left
        )
        composeTestRule.onNodeWithTag("bottom_nav_work_reports").assertDoesNotExist()
        composeTestRule.onNodeWithTag("bottom_nav_recruitment").assertDoesNotExist()
        assertEquals("Công & Phép", MainDestination.ATTENDANCE.label)
        assertEquals("NLĐ", MainDestination.WORKERS.label)

        // 2. Verify 50% / 50% switcher at 360dp: equal width, height >= 44dp, 0px horizontal overflow
        val density = composeTestRule.density.density
        val rootBounds = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        val tab1Bounds = composeTestRule.onNodeWithTag("home_mode_tab_workspace").fetchSemanticsNode().boundsInRoot
        val tab2Bounds = composeTestRule.onNodeWithTag("home_mode_tab_reporting").fetchSemanticsNode().boundsInRoot
        assertTrue("Switcher tab 1 height must be >= 44dp", (tab1Bounds.height / density) >= 43.5f)
        assertTrue("Switcher tab 2 height must be >= 44dp", (tab2Bounds.height / density) >= 43.5f)
        assertTrue("50% / 50% equal width", abs(tab1Bounds.width - tab2Bounds.width) <= 2.5f)
        assertTrue("0px horizontal overflow at 360dp", tab2Bounds.right <= rootBounds.right + 0.5f)

        // 2b. Verify hero subtitle shows Bio (`profile_banner.job_title`) matching Web BI instead of legacy priority count
        composeTestRule.onNodeWithTag("home_hero_bio").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trưởng nhóm", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("nhóm việc ưu tiên cao", substring = true, useUnmergedTree = true).assertDoesNotExist()

        // 3. Card 0 mandatory copy & read-only profile sheet (`GET /api/hrp-profiles/me`)
        composeTestRule.onNodeWithTag("home_card_profile_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_profile_banner_open_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.hrpProfileDetail.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hrp_readonly_profile_sheet").assertIsDisplayed()
        composeTestRule.onNode(
            hasText(MANDATORY_PROFILE_READ_ONLY_COPY) and hasAnyAncestor(hasTestTag("hrp_readonly_profile_sheet"))
        ).assertIsDisplayed()
        composeTestRule.runOnIdle { vm.closeMyHrpProfileSheet() }
        composeTestRule.waitForIdle()

        // 4. Tap `Thêm` -> opens native overflow ModalBottomSheet -> tap `Báo cáo`
        composeTestRule.onNodeWithTag("bottom_nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_more_overflow_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("overflow_nav_work_reports").assertIsDisplayed()
        composeTestRule.onNodeWithTag("overflow_nav_recruitment").assertIsDisplayed()
        composeTestRule.onNodeWithTag("overflow_nav_work_reports").performClick()
        composeTestRule.waitForIdle()
        assertEquals(MainDestination.WORK_REPORTS, vm.currentDestination.value)
    }

    @Test
    fun `overviewModeSwitcher hidden completely when has_recruitment_reporting_scope is false and 404 HTML falls back silently`() {
        // Check standalone switcher hides "Báo cáo chuyên sâu" when canViewReporting = false
        composeTestRule.setContent {
            MyApplicationTheme {
                OverviewModeSwitcherBar(
                    activeMode = "home",
                    canViewReporting = false,
                    onSelectMode = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("home_overview_mode_switcher").assertDoesNotExist()
        composeTestRule.onNodeWithText("Báo cáo chuyên sâu").assertDoesNotExist()
    }

    @Test
    fun `homeSummary404TextHtml falls back silently to DeepReportingDashboardContent with zero error banner`() {
        val actorId = "11111111-2222-4333-8444-555555555502"
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$actorId",
                                "display_name": "Quản lý Báo cáo",
                                "capabilities": ["entry_admin", "report_view"],
                                "scopes": [{"kind": "all", "reference": "all", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["all"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/home/summary") || path == "/api/crm/access" ->
                        MockResponse()
                            .setResponseCode(404)
                            .setHeader("Content-Type", "text/html")
                            .setBody("<html><body>404 Not Found</body></html>")
                    path.startsWith("/api/reporting/overview") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "as_of_date": "2026-12-11",
                                "audience": "all",
                                "scope_description": "Toàn hệ thống",
                                "totals": { "total_profiles": 12, "working_count": 10, "waiting_count": 1, "left_count": 1 }
                              }
                            }
                            """.trimIndent()
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"has_more":false}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.DASHBOARD) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.homeSummaryUnavailable.value
        }
        composeTestRule.waitForIdle()

        assertNull("404 HTML fallback MUST NOT emit an error banner", vm.statusBannerMessage.value)
        composeTestRule.onNodeWithTag("dashboard_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_tab_grid").assertIsDisplayed()
    }

    @Test
    fun `partnerAccountZeroCallIsolation and nonCrmProjectManagerUnifiedBell deepLinksProjectAppointmentToWorkers`() {
        val partnerPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val partnerDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                partnerPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "99999999-2222-4333-8444-555555555599",
                                "display_name": "Đối tác Vendor Alpha",
                                "capabilities": [],
                                "scopes": [],
                                "partner_account": {
                                  "partner_kind": "VENDOR",
                                  "partner_code": "VND01",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val (partnerVm, _, _) = setupTestEnv(partnerDispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = partnerVm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !partnerVm.sessionBootstrapping.value && partnerVm.currentActor.value == null
        }
        composeTestRule.runOnIdle {
            partnerVm.loadHomeSummary(fresh = true)
            partnerVm.loadCrmAccess(force = true)
            partnerVm.loadCrmNotifications(force = true)
            partnerVm.openMyHrpProfileSheet()
        }
        composeTestRule.waitForIdle()

        val recordedPartner = partnerPaths.toList()
        assertTrue("Partner session fail-closed MUST call /api/auth/logout", recordedPartner.any { it.startsWith("/api/auth/logout") })
        assertFalse("Partner MUST make 0 calls to /api/home/**", recordedPartner.any { it.startsWith("/api/home") })
        assertFalse("Partner MUST make 0 calls to /api/hrp-profiles/**", recordedPartner.any { it.startsWith("/api/hrp-profiles") })
        assertFalse("Partner MUST make 0 calls to /api/crm/**", recordedPartner.any { it.startsWith("/api/crm") })
    }

    @Test
    fun `nonCrmProjectManager hidesCrmTab yetPollsCrmNotifications inUnifiedBell andDeepLinksToWorkers`() {
        val pmId = "11111111-2222-4333-8444-555555555509"
        val notifId = "77777777-2222-4333-8444-555555555509"
        val markReadBodies = java.util.Collections.synchronizedList(mutableListOf<String>())
        val pmDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$pmId",
                                "display_name": "QLDA Không Có Quyền CRM",
                                "capabilities": ["entry_read"],
                                "scopes": [{"kind": "own", "reference": "$pmId", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["managed"]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":false,"roles":[],"can_operate_leads":false,"can_manage_crm":false,"can_view_bod_analytics":false}}"""
                        )
                    path.startsWith("/api/crm/notifications") && request.method == "GET" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "unread_count": 2,
                                "items": [{
                                  "notification_id": "$notifId",
                                  "kind": "PROJECT_APPOINTMENT",
                                  "care_cycle_id": "88888888-2222-4333-8444-555555555509",
                                  "appointment_id": "99999999-2222-4333-8444-555555555509",
                                  "project_id": "PRJ_SAMSUNG",
                                  "title": "Lịch hẹn phỏng vấn mới tại Samsung",
                                  "body": "Ứng viên hẹn phỏng vấn sáng mai 09:00",
                                  "deep_link_path": "/direct-entry/workers",
                                  "is_read": false,
                                  "created_at": "2026-12-11T01:30:00Z"
                                }]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/notifications" && request.method == "POST" -> {
                        markReadBodies.add(request.body.readUtf8())
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"updated_count":1,"unread_count":1}}""")
                    }
                    path.startsWith("/api/direct-entry/worker-profiles/notifications") ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"unread_count":1,"items":[]}""")
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"has_more":false,"data":{}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(pmDispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value &&
                vm.crmNotifications.value.isNotEmpty() &&
                vm.crmNotificationUnreadCount.value == 2 &&
                vm.transferNotificationUnreadCount.value == 1
        }
        composeTestRule.waitForIdle()

        // CRM tab hidden because can_access == false, yet Unified Bell shows 1 + 2 = 3 unread!
        composeTestRule.onNodeWithTag("bottom_nav_crm").assertDoesNotExist()
        composeTestRule.onNodeWithTag("topbar_bell_reminder_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_transfer_notifications_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_transfer_notifications_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()

        // Open Unified Bell -> tap PROJECT_APPOINTMENT -> marks read & deep-links to WORKERS
        composeTestRule.onNodeWithTag("topbar_transfer_notifications_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_notifications_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_notif_item_$notifId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.currentDestination.value == MainDestination.WORKERS && markReadBodies.isNotEmpty()
        }
        val markJson = JSONObject(markReadBodies.single())
        assertEquals(notifId, markJson.getJSONArray("notification_ids").getString(0))
        assertFalse(markJson.has("idempotency_key"))
    }

    @Test
    fun `crmAgent maskedPhoneHidesTel 4ReasonStopCare dialerQuickLogAutoPop qrCccdConvert and BodZeroPii`() {
        val agentId = "11111111-2222-4333-8444-555555555510"
        val maskedCycleId = "aaaa1111-2222-4333-8444-555555555510"
        val activeCycleId = "bbbb1111-2222-4333-8444-555555555510"
        val recordedMutations = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>())

        val agentDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST") {
                    recordedMutations.add(path to request.body.readUtf8())
                }
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$agentId","display_name":"Chuyên viên Telesale","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_AGENT"],"can_operate_leads":true,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":false}}"""
                        )
                    path == "/api/crm/catalogs" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"projects":[{"project_id":"PRJ_01","display_name":"Samsung Bắc Ninh","active":true}],"tags":[{"tag_id":"t1","code":"HOT","label":"Tiềm năng","color_key":"emerald","active":true}]}}"""
                        )
                    path.startsWith("/api/crm/leads?") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [
                                  {
                                    "care_cycle_id": "$maskedCycleId",
                                    "contact_id": "ct_m",
                                    "full_name": "Ứng viên Ẩn Số",
                                    "primary_phone": "09****4567",
                                    "phone_masked": true,
                                    "queue_state": "QUEUED",
                                    "stage": "NEW",
                                    "offboarding_origin_kind": "VENDOR",
                                    "offboarding_partner_name": "Công ty Vendor Bí Mật",
                                    "tags": [],
                                    "version": 1
                                  },
                                  {
                                    "care_cycle_id": "$activeCycleId",
                                    "contact_id": "ct_a",
                                    "full_name": "Lê Minh Hoàng",
                                    "primary_phone": "0912345678",
                                    "phone_masked": false,
                                    "queue_state": "ASSIGNED",
                                    "stage": "CONTACTING",
                                    "assignment_origin": "PRIORITY_OFFBOARDING_RECRUITER",
                                    "priority_reclaim_due_at": "2026-12-15T10:00:00Z",
                                    "stop_care_proposed_at": null,
                                    "tags": [{"tag_id":"t1","code":"HOT","label":"Tiềm năng","color_key":"emerald"}],
                                    "version": 3
                                  }
                                ],
                                "pagination": { "page": 1, "page_size": 20, "total_count": 2, "total_pages": 1 }
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/leads/$activeCycleId" ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "cycle": {
                                  "care_cycle_id": "$activeCycleId",
                                  "contact_id": "ct_a",
                                  "queue_state": "ASSIGNED",
                                  "stage": "CONTACTING",
                                  "target_project_id": "PRJ_01",
                                  "target_project_name": "Samsung Bắc Ninh",
                                  "phone_masked": false,
                                  "tags": [],
                                  "version": 3
                                },
                                "contact": {
                                  "contact_id": "ct_a",
                                  "full_name": "Lê Minh Hoàng",
                                  "version": 1
                                },
                                "phones": [{"contact_phone_id":"p1","phone_normalized":"0912345678","is_primary":true,"is_shared_phone":false,"active":true}],
                                "lead_sources": [],
                                "attempts": [],
                                "appointments": [],
                                "conversions": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/leads/$activeCycleId/attempts" ->
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"data":{"attempt_id":"att9","care_cycle_id":"$activeCycleId","queue_state":"ASSIGNED","stage":"CONTACTING","version":4,"do_not_contact":false}}"""
                        )
                    path == "/api/crm/leads/$activeCycleId/convert-tier1" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"conversion":{"conversion_id":"cv9","status":"WAITING_ENTRY"},"worker_id":"w9","worker_code":"NLD099","created_new_worker":true}}"""
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0,"items":[],"presets":[]}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(agentDispatcher)
        var fakeClockMs = 1_000_000L
        vm.monotonicClockMs = { fakeClockMs }

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.canAccess == true
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.CRM) }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmLeadsPage.value != null
        }
        composeTestRule.waitForIdle()

        // 1. CRM_AGENT decluttered Hồ sơ: single search + Bộ lọc + (...) + FAB + 3-chip triage; no stacked Stage/Schedule/Tag rows
        composeTestRule.onNodeWithTag("crm_hub_tab_management").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_pool_chip_COMMON_POOL").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_leads_unified_action_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_leads_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_open_filter_sheet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_more_actions_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_open_new_lead_sheet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_agent_triage_ALL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_agent_triage_OVERDUE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_agent_triage_TODAY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_schedule_chip_TOMORROW").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_stage_chip_NEW").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_lead_call_$maskedCycleId").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_lead_call_$activeCycleId").assertIsDisplayed()
        assertFalse(vm.beginPendingCrmDial(maskedCycleId, "Ứng viên Ẩn Số", "09****4567", phoneMasked = true))

        // Verify Bộ lọc CRM bottom sheet opens, applies filter with orange badge + summary strip, and clears cleanly
        composeTestRule.onNodeWithTag("crm_open_filter_sheet_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_filter_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_schedule_chip_TOMORROW").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_stage_chip_CONTACTING").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crm_filter_apply_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_active_filter_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_active_filter_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_clear_filters_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_active_filter_badge", useUnmergedTree = true).assertDoesNotExist()

        // Verify (...) dropdown contains Khiếu nại ghi công & Bộ lọc đã lưu
        composeTestRule.onNodeWithTag("crm_more_actions_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_open_disputes_sheet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_open_presets_sheet_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_leads_refresh_button").performClick()
        composeTestRule.waitForIdle()

        val agentScreenText = collectAllRenderedStrings(composeTestRule.onRoot())
        listOf("Kho chờ", "Tự nhận việc", "Kho Lead chung", "Nguồn Vendor", "Công ty Vendor Bí Mật", "Tầng 1", "(DNC)").forEach { forbidden ->
            assertFalse("CRM_AGENT screen must NEVER leak '$forbidden'", agentScreenText.contains(forbidden))
        }

        // 2. Dialer lifecycle auto-pop Quick-Log (`ON_PAUSE -> ON_RESUME` within 2h pops; >2h expires)
        assertTrue(vm.beginPendingCrmDial(activeCycleId, "Lê Minh Hoàng", "0912345678", phoneMasked = false, expectedVersion = 3))
        composeTestRule.runOnIdle {
            vm.consumePendingCrmDialOnResume() // Not paused yet -> must NOT premature pop!
        }
        assertNull(vm.activeCrmQuickLogTarget.value)

        composeTestRule.runOnIdle {
            vm.markPendingCrmDialLeftForeground() // ON_PAUSE when Dialer opens
            fakeClockMs += 45_000L
            vm.consumePendingCrmDialOnResume() // ON_RESUME returning from call -> auto-pops!
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_quick_log_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_quicklog_outcome_CONNECTED_DO_NOT_CONTACT").assertDoesNotExist()
        composeTestRule.onNodeWithTag("crm_quicklog_submit_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            recordedMutations.any { it.first == "/api/crm/leads/$activeCycleId/attempts" } &&
                vm.activeCrmQuickLogTarget.value == null
        }

        // Verify >2h stale dial session expires cleanly without popping
        assertTrue(vm.beginPendingCrmDial(activeCycleId, "Lê Minh Hoàng", "0912345678", phoneMasked = false, expectedVersion = 4))
        composeTestRule.runOnIdle {
            vm.markPendingCrmDialLeftForeground()
            fakeClockMs += 3L * 3_600_000L
            vm.consumePendingCrmDialOnResume()
        }
        assertNull(vm.activeCrmQuickLogTarget.value)

        // 3. Open 360° Lead Sheet -> verify 4-reason Stop-Care (no 5th Manager reason) & CCCD 12-digit convert
        composeTestRule.onNodeWithTag("crm_lead_card_$activeCycleId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.crmSelectedLeadDetail.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crm_lead_360_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crm_stop_care_reason_DISCIPLINARY_OR_INELIGIBLE").assertDoesNotExist()

        val qrDecoded = CccdDecodedQrPayload(
            cccd12 = "001098123456",
            fullName = "Lê Minh Hoàng",
            dateOfBirthUi = "15/08/1998",
            genderUi = "Nam",
            address = "Bắc Ninh"
        )
        composeTestRule.onNodeWithTag("crm_convert_cccd_input").performScrollTo().performTextReplacement(qrDecoded.cccd12)
        composeTestRule.onNodeWithTag("crm_convert_submit_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            recordedMutations.any { it.first == "/api/crm/leads/$activeCycleId/convert-tier1" }
        }
        val convertPayload = JSONObject(recordedMutations.first { it.first.endsWith("/convert-tier1") }.second)
        assertEquals("001098123456", convertPayload.getString("cccd"))
        assertEquals("PRJ_01", convertPayload.getString("target_project_id"))
        assertEquals("1998-08-15", CrmContract.uiDateToIsoOrNull(qrDecoded.dateOfBirthUi))
    }

    @Test
    fun `pureBodViewer enforcesStrictZeroPii makesZeroLeadsCalls andNeverDisplaysForbiddenBodTokens`() {
        val bodId = "11111111-2222-4333-8444-555555555577"
        val bodPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val bodDispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                bodPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"actor":{"app_user_id":"$bodId","display_name":"Ban Giám Đốc","capabilities":[],"scopes":[],"allowed_worker_tabs":[]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":false,"roles":["CRM_BOD_VIEWER"],"can_operate_leads":false,"can_self_claim_queue":false,"can_manage_crm":false,"can_admin_crm":false,"can_view_bod_analytics":true}}"""
                        )
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(bodDispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.isPureBodViewer == true
        }
        composeTestRule.runOnIdle { vm.navigateTo(MainDestination.CRM) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("crm_bod_management_overview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo hiệu suất").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trọng số chia Lead").assertIsDisplayed()

        val pathsSnapshot = bodPaths.toList()
        assertFalse("CRM_BOD_VIEWER MUST make 0 calls to /api/crm/leads*", pathsSnapshot.any { it.startsWith("/api/crm/leads") })
        assertFalse("CRM_BOD_VIEWER MUST make 0 calls to /api/crm/disputes*", pathsSnapshot.any { it.startsWith("/api/crm/disputes") })
        assertFalse("CRM_BOD_VIEWER MUST make 0 calls to /api/crm/policy", pathsSnapshot.any { it.startsWith("/api/crm/policy") })

        val bodText = collectAllRenderedStrings(composeTestRule.onRoot())
        assertFalse("BoD UI must never display literal '0-PII'", bodText.contains("0-PII"))
        assertFalse("BoD UI must never display 'Số điện thoại'", bodText.contains("Số điện thoại"))
        assertFalse("BoD UI must never display 'CCCD'", bodText.contains("CCCD"))
        assertFalse("BoD UI must never leak phone numbers", Regex("\\b0\\d{8,10}\\b").containsMatchIn(bodText))
        assertFalse("BoD UI must never leak 12-digit CCCD", Regex("\\b\\d{12}\\b").containsMatchIn(bodText))
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `compact640dpDrawer pinsLogoutAlwaysVisibleAndClickable with6Modules andLoginHidesPartnerPortal`() {
        val adminId = "11111111-2222-4333-8444-555555555588"
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$adminId",
                                "display_name": "Nguyễn Quản Trị",
                                "capabilities": ["entry_read", "entry_create", "submission_create", "report_view"],
                                "scopes": [{"kind": "all", "reference": "all", "valid_from": "2026-01-01", "valid_to": null}],
                                "allowed_worker_tabs": ["managed", "recruited", "all"]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"can_access":true,"is_full_admin":true,"roles":["CRM_ADMIN"],"can_operate_leads":true,"can_self_claim_queue":true,"can_manage_crm":true,"can_admin_crm":true,"can_view_bod_analytics":true}}"""
                        )
                    path == "/api/auth/logout" ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                    else ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{"unread_count":0,"items":[]}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.crmAccess.value?.canAccess == true
        }
        composeTestRule.waitForIdle()

        // Default landing is Công & Phép
        assertEquals(MainDestination.ATTENDANCE, vm.currentDestination.value)

        // Open drawer on compact 360dp x 640dp viewport with all 6 navigation destinations
        composeTestRule.onNodeWithTag("open_drawer_menu_button").performClick()
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("drawer_nav_scroll_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_sticky_footer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_change_password_button").assertIsDisplayed()
        val logoutBounds = composeTestRule.onNodeWithTag("drawer_logout_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(
            "Đăng xuất button bottom (${logoutBounds.bottom}) must stay visible inside compact 640dp viewport (${rootBounds.bottom})",
            logoutBounds.bottom <= rootBounds.bottom + 1.5f
        )

        // Click Đăng xuất -> lands on HRP-only LoginScreen with NO Partner portal toggle
        composeTestRule.onNodeWithTag("drawer_logout_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.currentActor.value == null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_account_type_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_type_PARTNER").assertDoesNotExist()
        composeTestRule.onNodeWithText("Vendor / CTV").assertDoesNotExist()
        composeTestRule.onNodeWithText("Đối tác", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun `hrp profile self-edit UI - tapping Add Bio opens edit form, PATCHes personal info and updates Home Bio immediately`() {
        val personId = "66666666-1111-4222-8333-444444444444"
        var currentBio: String? = null
        var currentPhone: String? = null
        var currentVersion = 2
        var patchCalls = 0
        fun okJson(body: String): MockResponse =
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(body)

        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> okJson(
                        """
                        {
                          "ok": true,
                          "authenticated": true,
                          "actor": {
                            "app_user_id": "11111111-2222-4333-8444-555555555555",
                            "display_name": "Nguyễn Thị Mây",
                            "enabled": true,
                            "capabilities": ["entry_view"],
                            "scopes": [{"kind": "own"}]
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/direct-entry/session") -> okJson(
                        """
                        {
                          "ok": true,
                          "actor": {
                            "app_user_id": "11111111-2222-4333-8444-555555555555",
                            "display_name": "Nguyễn Thị Mây",
                            "enabled": true,
                            "capabilities": ["entry_view"],
                            "scopes": [{"kind": "own"}],
                            "allowed_worker_tabs": ["managed"]
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/crm/access") -> okJson("""{"ok":true,"data":{"can_access":false,"can_operate":false,"can_manage":false,"can_admin":false,"can_view_bod":false}}""")
                    path.startsWith("/api/home/summary") -> {
                        val bioJson = currentBio?.let { "\"$it\"" } ?: "null"
                        val missingJson = if (currentBio == null) """["phone","job_title"]""" else "[]"
                        val missingCount = if (currentBio == null) 2 else 0
                        okJson(
                            """
                            {
                              "ok": true,
                              "data": {
                                "generated_at": "2026-12-14T04:00:00Z",
                                "today_vn": "2026-12-14",
                                "actor": {
                                  "app_user_id": "11111111-2222-4333-8444-555555555555",
                                  "display_name": "Nguyễn Thị Mây",
                                  "person_id": "$personId",
                                  "recruiter_id": null,
                                  "employee_code": "HRP0065"
                                },
                                "capabilities": {
                                  "has_recruitment_reporting_scope": false,
                                  "can_access_leave": true,
                                  "allowed_worker_tabs": ["managed"]
                                },
                                "cards_status": { "profile_banner": "ok" },
                                "profile_banner": {
                                  "profile_state": "LINKED",
                                  "read_only": false,
                                  "href": "/profile",
                                  "missing_fields": $missingJson,
                                  "missing_count": $missingCount,
                                  "is_complete": ${missingCount == 0},
                                  "person_id": "$personId",
                                  "employee_code": "HRP0065",
                                  "job_title": $bioJson
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    request.method == "GET" && path == "/api/hrp-profiles/me" -> {
                        val bioJson = currentBio?.let { "\"$it\"" } ?: "null"
                        val phoneJson = currentPhone?.let { "\"$it\"" } ?: "null"
                        okJson(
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
                                  "phone": $phoneJson,
                                  "contact_email": null,
                                  "address": null,
                                  "job_title": $bioJson,
                                  "version": $currentVersion,
                                  "missing_fields": ${if (currentBio == null) """["phone","job_title"]""" else "[]"}
                                },
                                "employment_dates": { "joined_on": "2026-01-10", "leave_employment_status": "OFFICIAL" },
                                "account": { "app_user_id": "11111111-2222-4333-8444-555555555555", "display_name": "Nguyễn Thị Mây" },
                                "organization_and_projects": { "active_department": { "name": "Phòng Tuyển dụng" } }
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    request.method == "PATCH" && path == "/api/hrp-profiles/$personId" -> {
                        val body = JSONObject(request.body.readUtf8())
                        patchCalls += 1
                        currentBio = body.optString("job_title", "").takeIf { it.isNotBlank() }
                        currentPhone = body.optString("phone", "").takeIf { it.isNotBlank() }
                        currentVersion += 1
                        okJson(
                            """
                            {
                              "ok": true,
                              "replayed": false,
                              "person_id": "$personId",
                              "version": $currentVersion,
                              "phone": ${currentPhone?.let { "\"$it\"" } ?: "null"},
                              "contact_email": null,
                              "address": null,
                              "job_title": ${currentBio?.let { "\"$it\"" } ?: "null"},
                              "updated_at": "2026-12-14T04:15:00Z",
                              "audit_event_id": "88888888-1111-4222-8333-444444444444"
                            }
                            """.trimIndent()
                        )
                    }
                    else -> okJson("""{"ok":true,"data":{}}""")
                }
            }
        }

        val (vm, _, _) = setupTestEnv(dispatcher)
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

        // Shows "+ Thêm Bio cá nhân…" under name and editable Card 0 copy (not read-only banner)
        composeTestRule.onNodeWithTag("home_hero_bio").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ Thêm Bio cá nhân…").assertIsDisplayed()
        composeTestRule.onNodeWithText(MANDATORY_PROFILE_READ_ONLY_COPY).assertDoesNotExist()

        // Tapping "+ Thêm Bio cá nhân…" opens profile sheet directly in Edit Mode
        composeTestRule.onNodeWithTag("home_hero_bio").performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            vm.hrpProfileDetail.value?.canEditFields == true
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hrp_profile_edit_form").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hrp_profile_edit_bio").performTextReplacement("Trưởng nhóm Tuyển dụng")
        composeTestRule.onNodeWithTag("hrp_profile_edit_phone").performTextReplacement("0912345678")
        composeTestRule.onNodeWithTag("hrp_profile_save_button").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            ShadowLooper.idleMainLooper()
            patchCalls == 1 && !vm.hrpProfileSaving.value
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hrp_profile_save_success").assertIsDisplayed()
        assertEquals("Trưởng nhóm Tuyển dụng", vm.homeSummary.value?.profileBanner?.jobTitle)
        assertEquals("0912345678", vm.hrpProfileDetail.value?.person?.phone)
    }
}
