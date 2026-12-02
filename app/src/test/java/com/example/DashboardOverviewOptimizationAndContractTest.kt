package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorScope
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.DashboardDatePreset
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.ReportingOverviewFetchOutcome
import com.example.data.WorkReportsContract
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.MyApplicationTheme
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardOverviewOptimizationAndContractTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val cleanupActions = mutableListOf<() -> Unit>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        cleanupActions.reversed().forEach { runCatching { it() } }
        cleanupActions.clear()
    }

    private fun newTestRepository(server: MockWebServer): Pair<MiniBiRepository, MiniBiDatabase> {
        val db = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val id = System.nanoTime()
        val cookieFile = File(context.cacheDir, "dash_opt_cookie_$id.enc")
        val savedCredsFile = File(context.cacheDir, "dash_opt_saved_$id.enc")
        val anchorFile = File(context.cacheDir, "dash_opt_anchor_$id.enc")
        val prefsFile = File(context.cacheDir, "dash_opt_prefs_$id.preferences_pb")
        val repo = MiniBiRepository(
            context = context,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        cleanupActions.add {
            runCatching { server.shutdown() }
            runCatching { db.close() }
            runCatching { cookieFile.delete() }
            runCatching { savedCredsFile.delete() }
            runCatching { anchorFile.delete() }
            runCatching { prefsFile.delete() }
        }
        return repo to db
    }

    private fun newTestViewModel(server: MockWebServer): MiniBiViewModel {
        val app = context.applicationContext as Application
        val (repo, _) = newTestRepository(server)
        val vm = MiniBiViewModel(app, repo)
        cleanupActions.add { runCatching { vm.cancelScopeForTest() } }
        return vm
    }

    private fun todayHcmIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }
        return sdf.format(Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"), Locale.US).time)
    }

    @Test
    fun `parseReportingOverviewResponse parses overlapping multi-scope fixture with kpi scope_counts only hrp_direct hrp_ctv vendor and entry_id dedupe`() {
        val payload = JSONObject(
            """
            {
              "ok": true,
              "overview": {
                "meta": {
                  "as_of_date": "2026-12-01",
                  "audience_kind": "team",
                  "scope_description": "Team 1 & dự án phụ trách",
                  "allowed_scopes": ["team", "managed", "recruited"],
                  "scope_counts": { "team": 999, "managed": 999, "recruited": 999 },
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-01",
                  "is_period_filtered": true,
                  "dedupe_key": "entry_id",
                  "server_authoritative": true
                },
                "kpi": {
                  "total_profiles": 120,
                  "working_count": 95,
                  "waiting_count": 10,
                  "left_count": 15,
                  "closing_working_count": 95,
                  "working_rate_pct": 79.2,
                  "retention_7d_pct": 88.5,
                  "project_count": 3,
                  "recruiter_count": 4,
                  "scope_counts": { "team": 100, "managed": 42, "recruited": 30 }
                },
                "period_balance": {
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-01",
                  "new_episodes": 120,
                  "on_inflow": 95,
                  "off_inflow": 15,
                  "net_on_change": 80
                },
                "hiring_pace": {
                  "active_hiring_days": 5,
                  "avg_per_active_day": 24.0,
                  "peak_daily_count": 35,
                  "peak_date_iso": "2026-12-01"
                },
                "breakdowns": {
                  "by_recruiter": [
                    { "key": "rec_1", "display": "Nguyễn A", "count": 70, "share_pct": 58.3 }
                  ],
                  "by_project": [
                    { "key": "prj_1", "display": "Luxshare", "count": 80, "share_pct": 66.7 }
                  ],
                  "by_labor_type": [
                    { "key": "SEASONAL", "display": "Thời vụ", "count": 120, "share_pct": 100.0 }
                  ],
                  "by_provider": [
                    { "key": "hrp_direct", "display": "", "count": 60, "share_pct": 50.0 },
                    { "key": "hrp_ctv", "display": "CTV", "count": 24, "share_pct": 20.0 },
                    { "key": "vendor", "display": "Vendor", "count": 36, "share_pct": 30.0 }
                  ]
                }
              }
            }
            """.trimIndent()
        )

        val parsed = WorkReportsContract.parseReportingOverviewResponse(payload)
        assertEquals("entry_id", parsed.dedupeKey)
        assertTrue(parsed.serverAuthoritative)
        assertEquals(listOf("team", "managed", "recruited"), parsed.allowedScopes)
        val snap = parsed.snapshot
        assertEquals("team", snap.audienceKind)
        assertEquals(120, snap.totalProfiles)
        assertEquals(95, snap.workingCount)
        assertEquals(10, snap.waitingCount)
        assertEquals(15, snap.leftCount)
        assertEquals(95, snap.closingWorkingCount)
        assertEquals(79.2f, snap.workingRatePct)
        // Overlapping counts from kpi.scope_counts (100 + 42 + 30 > 120), never meta.scope_counts (999)
        assertEquals(100, snap.teamTotal)
        assertEquals(42, snap.managedTotal)
        assertEquals(30, snap.recruitedTotal)
        assertEquals(80, snap.periodNetOnChange)
        assertEquals(35, snap.peakDailyCount)
        assertEquals(listOf("hrp_direct", "hrp_ctv", "vendor"), snap.byProvider.map { it.key })
        assertEquals("HRP trực tiếp", snap.byProvider.first().display)
        assertEquals("CTV", snap.byProvider[1].display)
        assertEquals("Vendor", snap.byProvider[2].display)

        // When kpi.scope_counts is absent, meta.scope_counts must NOT be used as fallback
        val noKpiScopeCounts = JSONObject(payload.toString())
        noKpiScopeCounts.getJSONObject("overview").getJSONObject("kpi").remove("scope_counts")
        val withoutKpiCounts = WorkReportsContract.parseReportingOverviewResponse(noKpiScopeCounts).snapshot
        assertNull(withoutKpiCounts.teamTotal)
        assertNull(withoutKpiCounts.managedTotal)
        assertNull(withoutKpiCounts.recruitedTotal)
    }

    @Test
    fun `parseReportingOverviewResponse handles unassigned null scopes empty 200 data and rejects invalid contract`() {
        val emptyJson = JSONObject(
            """
            {
              "ok": true,
              "overview": {
                "meta": {
                  "as_of_date": "2026-12-01",
                  "audience_kind": "own",
                  "allowed_scopes": ["recruited"],
                  "dedupe_key": "entry_id"
                },
                "kpi": {
                  "total_profiles": 0,
                  "working_count": 0,
                  "waiting_count": 0,
                  "left_count": 0,
                  "project_count": 0,
                  "recruiter_count": 0,
                  "scope_counts": { "team": null, "managed": null, "recruited": 0 }
                },
                "period_balance": null,
                "hiring_pace": null,
                "breakdowns": {
                  "by_recruiter": [],
                  "by_project": [],
                  "by_labor_type": [],
                  "by_provider": []
                }
              }
            }
            """.trimIndent()
        )

        val emptyRes = WorkReportsContract.parseReportingOverviewResponse(emptyJson)
        assertEquals(listOf("recruited"), emptyRes.allowedScopes)
        assertEquals(0, emptyRes.snapshot.totalProfiles)
        assertNull(emptyRes.snapshot.teamTotal)
        assertNull(emptyRes.snapshot.managedTotal)
        assertEquals(0, emptyRes.snapshot.recruitedTotal)
        assertTrue(emptyRes.snapshot.byProject.isEmpty())
        assertTrue(emptyRes.snapshot.byProvider.isEmpty())
        assertNull(emptyRes.snapshot.periodNewEpisodes)

        val badJson = JSONObject("""{"ok":true,"overview":{"meta":{"as_of_date":"bad"},"kpi":{"total_profiles":-1}}}""")
        val thrown = runCatching { WorkReportsContract.parseReportingOverviewResponse(badJson) }.exceptionOrNull()
        assertTrue(thrown is BackendApiException)
        assertEquals(BackendFailureKind.CONTRACT_INVALID, (thrown as BackendApiException).kind)

        val wrongDedupeJson = JSONObject(emptyJson.toString()).apply {
            getJSONObject("overview").getJSONObject("meta").put("dedupe_key", "worker_id")
        }
        val dedupeThrown = runCatching { WorkReportsContract.parseReportingOverviewResponse(wrongDedupeJson) }.exceptionOrNull()
        assertTrue(dedupeThrown is BackendApiException)
        assertEquals(BackendFailureKind.CONTRACT_INVALID, (dedupeThrown as BackendApiException).kind)
    }

    @Test
    fun `fetchReportingOverview maps 404 to NotAvailable propagates 403 and never sends identity params`() = runBlocking {
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                return when {
                    path.contains("provider=vendor") -> MockResponse()
                        .setResponseCode(403)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"FORBIDDEN","message":"Đã thu hồi quyền xem báo cáo."}""")
                    else -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                }
            }
        }
        server.start()
        val (repo, _) = newTestRepository(server)

        val notFound = repo.workReportsAndReportingService.fetchReportingOverview(
            fromDate = "2026-12-01",
            toDate = "2026-12-02",
            provider = "hrp_ctv"
        )
        assertTrue(notFound is ReportingOverviewFetchOutcome.NotAvailable)
        val firstPath = recorded.single()
        assertTrue(firstPath.startsWith("/api/reporting/overview?from=2026-12-01&to=2026-12-02&provider=hrp_ctv"))
        assertFalse(firstPath.contains("vendor_id="))
        assertFalse(firstPath.contains("app_user_id="))

        val forbidden = runCatching {
            repo.workReportsAndReportingService.fetchReportingOverview(provider = "vendor")
        }.exceptionOrNull()
        assertTrue(forbidden is BackendApiException)
        assertEquals(BackendFailureKind.FORBIDDEN, (forbidden as BackendApiException).kind)
    }

    @Test
    fun `DirectEntryService listWorkers sends date filter params and preserves unfiltered Room cache`() = runBlocking {
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                val entryId = if (path.contains("first_work_date_from=")) {
                    "22222222-2222-4222-8222-222222222222"
                } else {
                    "11111111-1111-4111-8111-111111111111"
                }
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """
                        {
                          "ok": true,
                          "scope": "recruited",
                          "authorization_date": "2026-12-01",
                          "items": [
                            {
                              "entry_id": "$entryId",
                              "entry_version": 1,
                              "submission_state": "SUBMITTED",
                              "employee_code": "HRP0001",
                              "display_name": "NLĐ Mẫu",
                              "project_id": "PRJ_1",
                              "project_display": "Luxshare",
                              "first_work_date": "2026-12-01",
                              "labor_type": "SEASONAL",
                              "labor_type_display": "Thời vụ",
                              "employment_status": "ON",
                              "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                              "recruiter_display": "Tuyển Viên",
                              "allowed_actions": {"view": true}
                            }
                          ],
                          "summary": {"total_workers": 1, "project_count": 1, "recruiter_count": 1},
                          "page_size": 100,
                          "has_more": false,
                          "next_cursor": null
                        }
                        """.trimIndent()
                    )
            }
        }
        server.start()
        val (repo, db) = newTestRepository(server)

        // 1. Unfiltered initial load caches into Room
        repo.directEntryService.listWorkers(scope = "recruited", pageSize = 25)
        assertEquals(1, db.miniBiDao().getCachedWorkersByScope("recruited").size)
        assertEquals("11111111-1111-4111-8111-111111111111", db.miniBiDao().getCachedWorkersByScope("recruited").single().entryId)

        // 2. Date-filtered query appends first_work_date_from & first_work_date_to and does NOT overwrite Room cache
        repo.directEntryService.listWorkers(
            scope = "recruited",
            pageSize = 100,
            firstWorkDateFrom = "2026-12-01",
            firstWorkDateTo = "2026-12-31"
        )
        assertTrue(recorded.last().contains("first_work_date_from=2026-12-01"))
        assertTrue(recorded.last().contains("first_work_date_to=2026-12-31"))
        assertEquals(
            "11111111-1111-4111-8111-111111111111",
            db.miniBiDao().getCachedWorkersByScope("recruited").single().entryId
        )
    }

    @Test
    fun `overview api 200 uses single request and 403 fails closed without falling back`() {
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        var returnForbidden = false
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                return when {
                    path.startsWith("/api/reporting/overview") && returnForbidden -> MockResponse()
                        .setResponseCode(403)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"FORBIDDEN","message":"Quyền xem báo cáo đã bị thu hồi."}""")
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "overview": {
                                "meta": {
                                  "as_of_date": "2026-12-01",
                                  "audience_kind": "own",
                                  "scope_description": "Cá nhân & dự án phụ trách",
                                  "dedupe_key": "entry_id"
                                },
                                "kpi": {
                                  "total_profiles": 9,
                                  "working_count": 7,
                                  "waiting_count": 1,
                                  "left_count": 1,
                                  "working_rate_pct": 77.8,
                                  "project_count": 2,
                                  "recruiter_count": 1
                                },
                                "breakdowns": {
                                  "by_provider": [
                                    {"key": "hrp_direct", "display": "HRP trực tiếp", "count": 5, "share_pct": 55.6},
                                    {"key": "hrp_ctv", "display": "CTV", "count": 2, "share_pct": 22.2},
                                    {"key": "vendor", "display": "Vendor", "count": 2, "share_pct": 22.2}
                                  ]
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)
        val actor = AppActor(
            appUserId = "aaaa1111-bbbb-4ccc-8ddd-eeeeeeeeeee1",
            displayName = "Nhân sự Tuyển",
            capabilities = listOf("entry_own"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DashboardScreen(actor = actor, viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }

        assertEquals(
            listOf("/api/reporting/overview"),
            recorded.filterNot { it.startsWith("/api/auth/") || it.startsWith("/api/direct-entry/session") }
        )
        assertEquals("overview_api", vm.dashboardDebugTelemetry.value?.dataSource)
        assertEquals(1, vm.dashboardDebugTelemetry.value?.httpRequestCount)
        assertEquals(listOf("hrp_direct", "hrp_ctv", "vendor"), vm.generalOverview.value?.byProvider?.map { it.key })

        // When /api/reporting/overview returns 403, ViewModel must fail closed (zero fallback requests)
        returnForbidden = true
        recorded.clear()
        composeTestRule.runOnIdle { vm.refreshDashboardData(actor, forceRefresh = true) }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.generalOverviewLoading.value && vm.generalOverviewError.value != null
        }
        assertNull(vm.generalOverview.value)
        assertEquals(
            listOf("/api/reporting/overview"),
            recorded.filterNot { it.startsWith("/api/auth/") || it.startsWith("/api/direct-entry/session") }
        )
        assertFalse(recorded.any { it.contains("/api/direct-entry/workers") })
        assertFalse(recorded.any { it.contains("/api/reporting/workforce-deep") })
    }

    @Test
    fun `all scope 404 fallback skips catalog and team-report on overview tab and renders 2-phase period KPIs before team-report completes`() {
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        val periodTeamGate = CountDownLatch(1)
        var gatePeriodTeamRequests = false
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                val url = request.requestUrl
                return when {
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    path.startsWith("/api/reporting/workforce-deep") -> {
                        val hasDate = url?.queryParameter("from") != null
                        val balanceJson = if (hasDate) {
                            """
                            {
                              "applicable": true,
                              "newEpisodesInPeriod": {"total": 42},
                              "byStatus": {
                                "on": {"totalInflowCount": 38, "netChange": 26},
                                "off": {"totalInflowCount": 12}
                              }
                            }
                            """.trimIndent()
                        } else {
                            """{"applicable":false}"""
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "workforce": {
                                    "status": "ready",
                                    "snapshot": {
                                      "asOfDate": "2026-12-01",
                                      "eligibleEpisodeTotal": 500,
                                      "onCount": 400,
                                      "unconfirmedCount": 20,
                                      "offCount": 80,
                                      "unknownCount": 0,
                                      "futureEpisodeCount": 0
                                    },
                                    "dimensions": {
                                      "byTeam": {
                                        "eligibleEpisodeTotal": 500,
                                        "buckets": [
                                          {"key": "team1", "display": "Team 1", "eligibleEpisodeCount": 300, "onCount": 250, "unconfirmedCount": 10, "offCount": 40}
                                        ]
                                      },
                                      "byProject": {
                                        "eligibleEpisodeTotal": 500,
                                        "buckets": [{"key": "prj1", "display": "Luxshare", "eligibleEpisodeCount": 500}],
                                        "pagination": {"totalCount": 5, "hasMore": false, "nextCursor": null}
                                      },
                                      "byRecruiter": {
                                        "eligibleEpisodeTotal": 500,
                                        "buckets": [{"key": "r1", "display": "Nguyễn A", "eligibleEpisodeCount": 300}]
                                      },
                                      "byProvider": {
                                        "eligibleEpisodeTotal": 500,
                                        "buckets": [{"key": "hrp", "display": "HRP", "eligibleEpisodeCount": 500}]
                                      }
                                    }
                                  }
                                }
                                """.trimIndent().replace("\"dimensions\"", "\"balance\": $balanceJson, \"dimensions\"")
                            )
                    }
                    path.startsWith("/api/reporting/team-report") -> {
                        if (gatePeriodTeamRequests) {
                            periodTeamGate.await(4, TimeUnit.SECONDS)
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "bucket": {"key": "${WorkReportsContract.encodeTeamBucketKey("TEAM1")}", "display": "Team 1"},
                                  "report": {
                                    "recruitedTotal": 42,
                                    "byRecruiter": {"r1": {"key": "r1", "display": "Nguyễn A", "recruitedCount": 42}},
                                    "byProject": {"p1": {"key": "p1", "display": "Luxshare", "recruitedCount": 42}},
                                    "byProvider": {"hrp": {"key": "hrp", "display": "HRP", "recruitedCount": 42}},
                                    "byDate": {"2026-12-01": 42}
                                  },
                                  "detail": {"total": 42, "rows": [], "nextCursor": null}
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/admin/catalog/teams") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"list":{"total":1,"teams":[{"team_id":"t1","code":"TEAM1","display_name":"Team 1"}]}}""")
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)
        val adminActor = AppActor(
            appUserId = "99999999-8888-4777-8666-555555555555",
            displayName = "Admin Tổng",
            capabilities = listOf("entry_admin", "catalog_master_manage", "reporting_team"),
            scopes = listOf(ActorScope("all", "all", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DashboardScreen(actor = adminActor, viewModel = vm)
            }
        }

        // 1. Initial open on Tổng quát tab: only overview (404) + workforce-deep; ZERO catalog/teams or team-report calls
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }
        assertNull(vm.teamReport.value)
        assertFalse(recorded.any { it.startsWith("/api/admin/catalog/teams") })
        assertFalse(recorded.any { it.startsWith("/api/reporting/team-report") })
        assertEquals("workforce_deep", vm.dashboardDebugTelemetry.value?.dataSource)
        assertEquals(2, vm.dashboardDebugTelemetry.value?.httpRequestCount)
        assertTrue(vm.dashboardDebugTelemetry.value?.overviewFallback404 == true)
        composeTestRule.onNodeWithTag("dashboard_debug_telemetry_badge").assertIsDisplayed()

        // 2. Date preset change: Phase 1 KPI appears BEFORE held team-report requests complete
        recorded.clear()
        gatePeriodTeamRequests = true
        composeTestRule.onNodeWithTag("dashboard_date_preset_this-month").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value?.isPeriodFiltered == true &&
                vm.generalOverview.value?.totalProfiles == 42 &&
                !vm.generalOverviewLoading.value
        }
        assertFalse(recorded.any { it.startsWith("/api/reporting/overview") })
        assertEquals(1, vm.dashboardDebugTelemetry.value?.httpRequestCount)
        assertNull(vm.dashboardDebugTelemetry.value?.secondaryReadyMs)

        // Release Phase 2 team-report requests -> breakdowns + hiring pace + secondary telemetry update
        periodTeamGate.countDown()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value?.activeHiringDays == 1 &&
                vm.dashboardDebugTelemetry.value?.secondaryReadyMs != null
        }
        assertTrue((vm.dashboardDebugTelemetry.value?.secondaryHttpRequestCount ?: 0) >= 1)
        assertNull(vm.teamReport.value)

        // 3. Switch to Theo nhóm tab -> lazily loads team report
        composeTestRule.onNodeWithTag("dashboard_tab_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.teamReport.value != null && !vm.teamReportLoading.value
        }
        assertTrue(recorded.any { it.startsWith("/api/admin/catalog/teams") })
        assertEquals("TEAM1", vm.teamReport.value?.bucketKey?.let { WorkReportsContract.decodeTeamBucketCode(it) })
    }

    @Test
    fun `scoped 404 fallback caches complete ALL_TIME for zero-http preset switching clears on logout or url switch and uses date params when incomplete`() {
        val todayIso = todayHcmIso()
        val oldIso = "2025-01-15"
        var hasMoreOnAllTime = false
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                return when {
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    path.startsWith("/api/direct-entry/workers") -> {
                        val isDateFiltered = path.contains("first_work_date_from=")
                        val itemsJson = if (isDateFiltered) {
                            """
                            [
                              {
                                "entry_id": "22222222-2222-4222-8222-222222222222",
                                "entry_version": 1,
                                "submission_state": "SUBMITTED",
                                "employee_code": "HRP0002",
                                "display_name": "NLĐ Trong Kỳ",
                                "project_id": "PRJ_1",
                                "project_display": "Luxshare",
                                "first_work_date": "$todayIso",
                                "labor_type": "SEASONAL",
                                "labor_type_display": "Thời vụ",
                                "employment_status": "ON",
                                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                "recruiter_display": "Tuyển Viên",
                                "allowed_actions": {"view": true}
                              }
                            ]
                            """.trimIndent()
                        } else {
                            """
                            [
                              {
                                "entry_id": "11111111-1111-4111-8111-111111111111",
                                "entry_version": 1,
                                "submission_state": "SUBMITTED",
                                "employee_code": "HRP0001",
                                "display_name": "NLĐ Cũ",
                                "project_id": "PRJ_1",
                                "project_display": "Luxshare",
                                "first_work_date": "$oldIso",
                                "labor_type": "SEASONAL",
                                "labor_type_display": "Thời vụ",
                                "employment_status": "OFF",
                                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                "recruiter_display": "Tuyển Viên",
                                "allowed_actions": {"view": true}
                              },
                              {
                                "entry_id": "22222222-2222-4222-8222-222222222222",
                                "entry_version": 1,
                                "submission_state": "SUBMITTED",
                                "employee_code": "HRP0002",
                                "display_name": "NLĐ Trong Kỳ",
                                "project_id": "PRJ_1",
                                "project_display": "Luxshare",
                                "first_work_date": "$todayIso",
                                "labor_type": "SEASONAL",
                                "labor_type_display": "Thời vụ",
                                "employment_status": "ON",
                                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                "recruiter_display": "Tuyển Viên",
                                "allowed_actions": {"view": true}
                              }
                            ]
                            """.trimIndent()
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "recruited",
                                  "authorization_date": "$todayIso",
                                  "items": $itemsJson,
                                  "summary": {"total_workers": ${if (hasMoreOnAllTime && !isDateFiltered) 5000 else 2}, "project_count": 1, "recruiter_count": 1},
                                  "page_size": 100,
                                  "has_more": ${hasMoreOnAllTime && !isDateFiltered},
                                  "next_cursor": ${if (hasMoreOnAllTime && !isDateFiltered) "\"\"" else "null"}
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)
        val ownActor = AppActor(
            appUserId = "aaaa1111-bbbb-4ccc-8ddd-eeeeeeeeeee1",
            displayName = "Tuyển Viên",
            capabilities = listOf("entry_own"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DashboardScreen(actor = ownActor, viewModel = vm)
            }
        }

        // 1. Initial complete ALL_TIME load
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }
        assertEquals(2, vm.generalOverview.value?.totalProfiles)
        assertEquals("scoped_workers", vm.dashboardDebugTelemetry.value?.dataSource)

        // 2. Switching to THIS_MONTH & THIS_WEEK uses RAM cache with ZERO HTTP requests!
        recorded.clear()
        composeTestRule.onNodeWithTag("dashboard_date_preset_this-month").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, recorded.size)
        assertEquals("scoped_ram_cache", vm.dashboardDebugTelemetry.value?.dataSource)
        assertEquals(0, vm.dashboardDebugTelemetry.value?.httpRequestCount)
        assertEquals(1, vm.generalOverview.value?.totalProfiles)
        assertEquals(1, vm.generalOverview.value?.workingCount)

        // 3. logout() invalidates RAM cache & host 404 flag
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.isLogoutInProgressForTest()
        }
        composeTestRule.waitForIdle()
        recorded.clear()
        composeTestRule.runOnIdle { vm.refreshDashboardData(ownActor) }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }
        assertTrue(recorded.any { it.startsWith("/api/reporting/overview") })
        assertTrue(recorded.any { it.startsWith("/api/direct-entry/workers") })

        // 4. updateServerUrl() invalidates RAM cache
        val host2Url = server.url("/").toString().trimEnd('/')
        vm.updateServerUrl(host2Url)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value == null
        }
        composeTestRule.waitForIdle()
        recorded.clear()
        hasMoreOnAllTime = true
        composeTestRule.runOnIdle { vm.selectDashboardDatePreset(DashboardDatePreset.ALL_TIME, ownActor) }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }
        assertTrue(recorded.any { it.startsWith("/api/direct-entry/workers") })

        // 5. Because ALL_TIME was incomplete (has_more=true), switching to THIS_MONTH hits server with first_work_date_from & to
        recorded.clear()
        composeTestRule.onNodeWithTag("dashboard_date_preset_this-month").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            recorded.any { it.contains("first_work_date_from=") && it.contains("first_work_date_to=") } &&
                !vm.generalOverviewLoading.value
        }
        assertNotNull(vm.generalOverview.value)
        assertEquals(1, vm.generalOverview.value?.totalProfiles)
    }
}
