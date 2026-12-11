package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
    fun `parseReportingOverviewResponse matches BI PR 72 verbatim fixture with data envelope granted_scopes retention_7d period_balance and by_channel`() {
        val payload = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "meta": {
                  "as_of_date": "2026-11-25",
                  "from_date": "2026-11-01",
                  "to_date": "2026-11-25",
                  "is_period_filtered": true,
                  "provider": "all",
                  "audience_kind": "team",
                  "granted_scopes": ["team", "managed", "recruited"]
                },
                "kpi": {
                  "hired_in_period_count": 20,
                  "scope_counts": {
                    "all": null,
                    "team": 14,
                    "managed": 10,
                    "recruited": 8
                  },
                  "eligible_episode_total": 48,
                  "working_count": 36,
                  "waiting_count": 4,
                  "left_count": 8,
                  "unknown_count": 0,
                  "future_episode_count": 2,
                  "working_rate_pct": 75.0,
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
                  "from_date": "2026-11-01",
                  "to_date": "2026-11-25",
                  "opening_as_of_date": "2026-10-31",
                  "closing_as_of_date": "2026-11-25",
                  "opening_eligible_total": 28,
                  "new_episode_total": 20,
                  "transition_inflow_total": 6,
                  "transition_outflow_total": 6,
                  "net_eligible_change": 20,
                  "closing_eligible_total": 48,
                  "by_status": {
                    "on": {
                      "opening_count": 22,
                      "new_episode_inflow_count": 14,
                      "transition_inflow_count": 3,
                      "outflow_count": 3,
                      "net_change": 14,
                      "closing_count": 36
                    },
                    "unconfirmed": {
                      "opening_count": 1,
                      "new_episode_inflow_count": 6,
                      "transition_inflow_count": 0,
                      "outflow_count": 3,
                      "net_change": 3,
                      "closing_count": 4
                    },
                    "off": {
                      "opening_count": 5,
                      "new_episode_inflow_count": 0,
                      "transition_inflow_count": 3,
                      "outflow_count": 0,
                      "net_change": 3,
                      "closing_count": 8
                    },
                    "unknown": {
                      "opening_count": 0,
                      "new_episode_inflow_count": 0,
                      "transition_inflow_count": 0,
                      "outflow_count": 0,
                      "net_change": 0,
                      "closing_count": 0
                    }
                  }
                },
                "hiring_pace": {
                  "total_hired": 20,
                  "period_days": 25,
                  "active_days_count": 4,
                  "avg_daily_count": 0.8,
                  "peak_daily_count": 7,
                  "peak_date": "2026-11-08",
                  "daily_series": [
                    { "date": "2026-11-03", "count": 4 },
                    { "date": "2026-11-08", "count": 7 },
                    { "date": "2026-11-15", "count": 5 },
                    { "date": "2026-11-21", "count": 4 }
                  ]
                },
                "breakdowns": {
                  "by_channel": [
                    { "key": "hrp_direct", "display": "HRP Trực tiếp", "count": 10, "share_pct": 50.0 },
                    { "key": "hrp_ctv", "display": "HRP CTV", "count": 6, "share_pct": 30.0 },
                    { "key": "vendor", "display": "Vendor", "count": 4, "share_pct": 20.0 }
                  ],
                  "by_project": [
                    { "project_id": "PRJ_ALPHA", "key": "prj_alpha", "display": "Dự án Alpha", "count": 12, "share_pct": 60.0 },
                    { "project_id": "PRJ_BETA", "key": "prj_beta", "display": "Dự án Beta", "count": 8, "share_pct": 40.0 }
                  ],
                  "by_team": [
                    {
                      "team_id": "10000000-0000-4000-8000-000000000011",
                      "key": "team_tuyen_dung_1",
                      "display": "Nhóm Tuyển dụng 1",
                      "active": true,
                      "count": 14,
                      "share_pct": 70.0
                    },
                    {
                      "team_id": null,
                      "key": "unknown",
                      "display": "Chưa phân nhóm / Không xác định",
                      "active": null,
                      "count": 6,
                      "share_pct": 30.0
                    }
                  ],
                  "by_recruiter": [
                    {
                      "recruiter_id": "20000000-0000-4000-8000-000000000021",
                      "key": "nguyen_van_a",
                      "display": "Nguyễn Văn A",
                      "count": 12,
                      "share_pct": 60.0
                    },
                    {
                      "recruiter_id": "20000000-0000-4000-8000-000000000022",
                      "key": "tran_thi_b",
                      "display": "Trần Thị B",
                      "count": 8,
                      "share_pct": 40.0
                    }
                  ],
                  "by_employment": [
                    { "key": "thời vụ", "display": "Thời vụ", "count": 14, "share_pct": 70.0 },
                    { "key": "chính thức", "display": "Chính thức", "count": 6, "share_pct": 30.0 }
                  ]
                }
              }
            }
            """.trimIndent()
        )

        val parsed = WorkReportsContract.parseReportingOverviewResponse(payload)
        assertEquals("entry_id", parsed.dedupeKey)
        assertEquals(listOf("team", "managed", "recruited"), parsed.grantedScopes)
        assertEquals(listOf("team", "managed", "recruited"), parsed.allowedScopes)
        assertEquals("all", parsed.providerFilter)
        assertEquals(48, parsed.eligibleEpisodeTotal)
        assertEquals(20, parsed.hiredInPeriodCount)
        assertEquals(0, parsed.unknownCount)
        assertEquals(2, parsed.futureEpisodeCount)
        assertNull(parsed.scopeCountAll)
        assertEquals(20, parsed.totalHired)

        val snap = parsed.snapshot
        assertEquals("2026-11-25", snap.asOfDate)
        assertEquals("team", snap.audienceKind)
        assertTrue(snap.isPeriodFiltered)
        assertEquals(48, snap.totalProfiles)
        assertEquals(36, snap.workingCount)
        assertEquals(4, snap.waitingCount)
        assertEquals(8, snap.leftCount)
        assertEquals(75.0f, snap.workingRatePct)
        assertEquals(80.0f, snap.retention7dPct)
        // kpi.scope_counts (14 + 10 + 8 = 32; overlaps allowed across team/managed/recruited)
        assertEquals(14, snap.teamTotal)
        assertEquals(10, snap.managedTotal)
        assertEquals(8, snap.recruitedTotal)
        // period_balance mapping
        assertEquals("2026-11-01", snap.periodFromDate)
        assertEquals("2026-11-25", snap.periodToDate)
        assertEquals(20, snap.periodNewEpisodes)
        assertEquals(17, snap.periodOnInflow) // 14 + 3
        assertEquals(3, snap.periodOffInflow) // 0 + 3
        assertEquals(14, snap.periodNetOnChange)
        assertEquals(48, snap.closingTotalProfiles)
        assertEquals(36, snap.closingWorkingCount)
        assertEquals(4, snap.closingWaitingCount)
        assertEquals(8, snap.closingLeftCount)
        // hiring_pace
        assertEquals(4, snap.activeHiringDays)
        assertEquals(0.8f, snap.avgPerActiveDay)
        assertEquals(7, snap.peakDailyCount)
        assertEquals("2026-11-08", snap.peakDateIso)
        // breakdowns
        assertEquals(listOf("hrp_direct", "hrp_ctv", "vendor"), snap.byProvider.map { it.key })
        assertEquals("HRP Trực tiếp", snap.byProvider[0].display)
        assertEquals("HRP CTV", snap.byProvider[1].display)
        assertEquals("Vendor", snap.byProvider[2].display)
        assertEquals("prj_alpha", snap.leadingProject?.key)
        assertEquals(2, snap.projectCount)
        assertEquals(2, snap.recruiterCount)
        assertEquals(listOf("thời vụ", "chính thức"), snap.bySecondaryGroup.map { it.key })
        assertEquals(listOf("team_tuyen_dung_1", "unknown"), parsed.teamBuckets.map { it.key })

        // kpi.scope_counts is mandatory and never falls back to meta.scope_counts
        val missingScopeCounts = JSONObject(payload.toString())
        missingScopeCounts.getJSONObject("data").getJSONObject("meta")
            .put("scope_counts", JSONObject(mapOf("team" to 999, "managed" to 999, "recruited" to 999)))
        missingScopeCounts.getJSONObject("data").getJSONObject("kpi").remove("scope_counts")
        val missingScopeThrown = runCatching {
            WorkReportsContract.parseReportingOverviewResponse(missingScopeCounts)
        }.exceptionOrNull()
        assertTrue(missingScopeThrown is BackendApiException)
        assertEquals(BackendFailureKind.CONTRACT_INVALID, (missingScopeThrown as BackendApiException).kind)
    }

    @Test
    fun `parseReportingOverviewResponse handles all_time inapplicable balance empty 200 all scope and invalid contracts`() {
        val allTimeEmptyJson = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "meta": {
                  "as_of_date": "2026-12-01",
                  "from_date": null,
                  "to_date": null,
                  "is_period_filtered": false,
                  "provider": "all",
                  "audience_kind": "own",
                  "granted_scopes": ["recruited"]
                },
                "kpi": {
                  "hired_in_period_count": 0,
                  "scope_counts": { "all": null, "team": null, "managed": null, "recruited": 0 },
                  "eligible_episode_total": 0,
                  "working_count": 0,
                  "waiting_count": 0,
                  "left_count": 0,
                  "unknown_count": 0,
                  "future_episode_count": 0,
                  "working_rate_pct": null,
                  "retention_7d": {
                    "checkpoint_days": 7,
                    "cohort_episode_total": 0,
                    "matured_count": 0,
                    "immature_count": 0,
                    "retained_count": 0,
                    "exited_count": 0,
                    "rate_pct": null
                  }
                },
                "period_balance": {
                  "applicable": false,
                  "reason": "all_time",
                  "from_date": null,
                  "to_date": null
                },
                "hiring_pace": {
                  "total_hired": 0,
                  "period_days": null,
                  "active_days_count": 0,
                  "avg_daily_count": null,
                  "peak_daily_count": 0,
                  "peak_date": null,
                  "daily_series": []
                },
                "breakdowns": {
                  "by_channel": [],
                  "by_project": [],
                  "by_team": [],
                  "by_recruiter": [],
                  "by_employment": []
                }
              }
            }
            """.trimIndent()
        )

        val emptyRes = WorkReportsContract.parseReportingOverviewResponse(allTimeEmptyJson)
        assertEquals(listOf("recruited"), emptyRes.grantedScopes)
        assertFalse(emptyRes.snapshot.isPeriodFiltered)
        assertEquals(0, emptyRes.snapshot.totalProfiles)
        assertNull(emptyRes.snapshot.workingRatePct)
        assertNull(emptyRes.snapshot.retention7dPct)
        assertNull(emptyRes.scopeCountAll)
        assertNull(emptyRes.snapshot.teamTotal)
        assertNull(emptyRes.snapshot.managedTotal)
        assertEquals(0, emptyRes.snapshot.recruitedTotal)
        assertNull(emptyRes.snapshot.periodNewEpisodes)
        assertNull(emptyRes.snapshot.closingTotalProfiles)
        assertTrue(emptyRes.snapshot.byProject.isEmpty())
        assertTrue(emptyRes.snapshot.byProvider.isEmpty())

        // "all" audience uses by_team as secondary breakdown and skips "unknown" when picking leadingProject
        val allScopeJson = JSONObject(allTimeEmptyJson.toString()).apply {
            val data = getJSONObject("data")
            data.getJSONObject("meta").apply {
                put("audience_kind", "all")
                put("granted_scopes", org.json.JSONArray(listOf("all", "team", "managed", "recruited")))
            }
            data.getJSONObject("kpi").apply {
                put("hired_in_period_count", 5)
                put("eligible_episode_total", 5)
                put("working_count", 5)
                put("scope_counts", JSONObject(mapOf("all" to 5, "team" to 3, "managed" to 2, "recruited" to 1)))
            }
            data.getJSONObject("hiring_pace").put("total_hired", 5)
            data.getJSONObject("breakdowns").apply {
                put(
                    "by_project",
                    org.json.JSONArray(
                        listOf(
                            JSONObject(mapOf("project_id" to "UNKNOWN", "key" to "unknown", "display" to "Chưa rõ", "count" to 3, "share_pct" to JSONObject.NULL)),
                            JSONObject(mapOf("project_id" to "PRJ_1", "key" to "prj_1", "display" to "Compal", "count" to 2, "share_pct" to JSONObject.NULL))
                        )
                    )
                )
                put(
                    "by_team",
                    org.json.JSONArray(
                        listOf(
                            JSONObject(mapOf("team_id" to "t1", "key" to "team.1", "display" to "Team 1", "active" to true, "count" to 5, "share_pct" to 100.0))
                        )
                    )
                )
            }
        }
        val allRes = WorkReportsContract.parseReportingOverviewResponse(allScopeJson)
        assertEquals(5, allRes.scopeCountAll)
        assertEquals("prj_1", allRes.snapshot.leadingProject?.key)
        assertEquals(40.0f, allRes.snapshot.leadingProject?.sharePct) // fallback denominator = hired_in_period_count (2/5 = 40.0%)
        assertEquals(listOf("team.1"), allRes.snapshot.bySecondaryGroup.map { it.key })

        val badJson = JSONObject("""{"ok":true,"data":{"meta":{"as_of_date":"bad"},"kpi":{"eligible_episode_total":-1}}}""")
        val thrown = runCatching { WorkReportsContract.parseReportingOverviewResponse(badJson) }.exceptionOrNull()
        assertTrue(thrown is BackendApiException)
        assertEquals(BackendFailureKind.CONTRACT_INVALID, (thrown as BackendApiException).kind)

        val wrongDedupeJson = JSONObject(allTimeEmptyJson.toString()).apply {
            getJSONObject("data").getJSONObject("meta").put("dedupe_key", "worker_id")
        }
        val dedupeThrown = runCatching { WorkReportsContract.parseReportingOverviewResponse(wrongDedupeJson) }.exceptionOrNull()
        assertTrue(dedupeThrown is BackendApiException)
        assertEquals(BackendFailureKind.CONTRACT_INVALID, (dedupeThrown as BackendApiException).kind)
    }

    @Test
    fun `fetchReportingOverview rejects one-sided bounds or hrp provider maps 404 and propagates 403 REPORTING_OVERVIEW_DENIED`() = runBlocking {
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
                        .setBody("""{"ok":false,"code":"REPORTING_OVERVIEW_DENIED","message":"Đã thu hồi quyền xem báo cáo."}""")
                    else -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                }
            }
        }
        server.start()
        val (repo, _) = newTestRepository(server)

        // One-sided date bounds and legacy "hrp" provider fail client validation before sending HTTP
        val oneSidedErr = runCatching {
            repo.workReportsAndReportingService.fetchReportingOverview(fromDate = "2026-12-01", toDate = null)
        }.exceptionOrNull()
        assertTrue(oneSidedErr is BackendApiException)
        assertEquals("INVALID_FILTER", (oneSidedErr as BackendApiException).backendCode)

        val legacyProviderErr = runCatching {
            repo.workReportsAndReportingService.fetchReportingOverview(provider = "hrp")
        }.exceptionOrNull()
        assertTrue(legacyProviderErr is BackendApiException)
        assertEquals("INVALID_FILTER", (legacyProviderErr as BackendApiException).backendCode)
        assertTrue(recorded.isEmpty())

        val notFound = repo.workReportsAndReportingService.fetchReportingOverview(
            fromDate = "2026-12-01",
            toDate = "2026-12-02",
            provider = "hrp_ctv"
        )
        assertTrue(notFound is ReportingOverviewFetchOutcome.NotAvailable)
        val firstPath = recorded.single()
        assertEquals("/api/reporting/overview?from=2026-12-01&to=2026-12-02&provider=hrp_ctv", firstPath)
        assertFalse(firstPath.contains("range=all"))
        assertFalse(firstPath.contains("vendor_id="))
        assertFalse(firstPath.contains("app_user_id="))

        val allUnfiltered = repo.workReportsAndReportingService.fetchReportingOverview(provider = "all")
        assertTrue(allUnfiltered is ReportingOverviewFetchOutcome.NotAvailable)
        assertEquals("/api/reporting/overview?provider=all", recorded.last())
        assertFalse(recorded.last().contains("range=all"))

        val forbidden = runCatching {
            repo.workReportsAndReportingService.fetchReportingOverview(provider = "vendor")
        }.exceptionOrNull()
        assertTrue(forbidden is BackendApiException)
        assertEquals(BackendFailureKind.FORBIDDEN, (forbidden as BackendApiException).kind)
        assertEquals("REPORTING_OVERVIEW_DENIED", forbidden.backendCode)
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
                        .setBody("""{"ok":false,"code":"REPORTING_OVERVIEW_DENIED","message":"Quyền xem báo cáo đã bị thu hồi."}""")
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "meta": {
                                  "as_of_date": "2026-12-01",
                                  "from_date": null,
                                  "to_date": null,
                                  "is_period_filtered": false,
                                  "provider": "all",
                                  "audience_kind": "own",
                                  "granted_scopes": ["recruited"]
                                },
                                "kpi": {
                                  "hired_in_period_count": 9,
                                  "scope_counts": { "all": null, "team": null, "managed": null, "recruited": 9 },
                                  "eligible_episode_total": 9,
                                  "working_count": 7,
                                  "waiting_count": 1,
                                  "left_count": 1,
                                  "unknown_count": 0,
                                  "future_episode_count": 0,
                                  "working_rate_pct": 77.8,
                                  "retention_7d": {
                                    "checkpoint_days": 7,
                                    "cohort_episode_total": 9,
                                    "matured_count": 9,
                                    "immature_count": 0,
                                    "retained_count": 7,
                                    "exited_count": 2,
                                    "rate_pct": 77.8
                                  }
                                },
                                "period_balance": {
                                  "applicable": false,
                                  "reason": "all_time",
                                  "from_date": null,
                                  "to_date": null
                                },
                                "hiring_pace": {
                                  "total_hired": 9,
                                  "period_days": null,
                                  "active_days_count": 3,
                                  "avg_daily_count": 3.0,
                                  "peak_daily_count": 5,
                                  "peak_date": "2026-11-28",
                                  "daily_series": [{ "date": "2026-11-28", "count": 5 }]
                                },
                                "breakdowns": {
                                  "by_channel": [
                                    {"key": "hrp_direct", "display": "HRP trực tiếp", "count": 5, "share_pct": 55.6},
                                    {"key": "hrp_ctv", "display": "CTV", "count": 2, "share_pct": 22.2},
                                    {"key": "vendor", "display": "Vendor", "count": 2, "share_pct": 22.2}
                                  ],
                                  "by_project": [],
                                  "by_team": [],
                                  "by_recruiter": [],
                                  "by_employment": []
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
            recorded.filterNot {
                it.startsWith("/api/auth/") ||
                    it.startsWith("/api/direct-entry/session") ||
                    it.startsWith("/api/home/summary")
            }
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
            recorded.filterNot {
                it.startsWith("/api/auth/") ||
                    it.startsWith("/api/direct-entry/session") ||
                    it.startsWith("/api/home/summary")
            }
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

    @Test
    fun `overview binds TUYEN MOI TRONG KY strictly to kpi hired_in_period_count excluding ON PENDING transfers`() {
        val payload = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "meta": {
                  "as_of_date": "2026-12-08",
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-08",
                  "is_period_filtered": true,
                  "audience_kind": "all",
                  "granted_scopes": ["all"],
                  "provider": "all",
                  "dedupe_key": "entry_id",
                  "server_authoritative": true
                },
                "kpi": {
                  "hired_in_period_count": 8,
                  "scope_counts": { "all": 10, "team": null, "managed": null, "recruited": null },
                  "eligible_episode_total": 10,
                  "working_count": 10,
                  "waiting_count": 0,
                  "left_count": 0,
                  "unknown_count": 0,
                  "future_episode_count": 0,
                  "working_rate_pct": 100.0,
                  "retention_7d": {
                    "checkpoint_days": 7,
                    "cohort_episode_total": 8,
                    "matured_count": 8,
                    "immature_count": 0,
                    "retained_count": 8,
                    "exited_count": 0,
                    "rate_pct": 100.0
                  }
                },
                "period_balance": {
                  "applicable": true,
                  "reason": null,
                  "from_date": "2026-12-01",
                  "to_date": "2026-12-08",
                  "opening_as_of_date": "2026-11-30",
                  "closing_as_of_date": "2026-12-08",
                  "opening_eligible_total": 0,
                  "new_episode_total": 10,
                  "transition_inflow_total": 0,
                  "transition_outflow_total": 0,
                  "net_eligible_change": 10,
                  "closing_eligible_total": 10,
                  "by_status": {
                    "on": { "opening_count": 0, "new_episode_inflow_count": 10, "transition_inflow_count": 0, "outflow_count": 0, "net_change": 10, "closing_count": 10 },
                    "unconfirmed": { "opening_count": 0, "new_episode_inflow_count": 0, "transition_inflow_count": 0, "outflow_count": 0, "net_change": 0, "closing_count": 0 },
                    "off": { "opening_count": 0, "new_episode_inflow_count": 0, "transition_inflow_count": 0, "outflow_count": 0, "net_change": 0, "closing_count": 0 },
                    "unknown": { "opening_count": 0, "new_episode_inflow_count": 0, "transition_inflow_count": 0, "outflow_count": 0, "net_change": 0, "closing_count": 0 }
                  }
                },
                "hiring_pace": {
                  "total_hired": 8,
                  "period_days": 8,
                  "active_days_count": 2,
                  "avg_daily_count": 4.0,
                  "peak_daily_count": 5,
                  "peak_date": "2026-12-05",
                  "daily_series": [
                    { "date": "2026-12-04", "count": 3 },
                    { "date": "2026-12-05", "count": 5 }
                  ]
                },
                "breakdowns": {
                  "by_channel": [{ "key": "hrp_direct", "display": "HRP trực tiếp", "count": 8, "share_pct": 100.0 }],
                  "by_project": [{ "key": "PRJ_A", "display": "Dự án A", "count": 8, "share_pct": 100.0 }],
                  "by_team": [],
                  "by_recruiter": [],
                  "by_employment": []
                }
              }
            }
            """.trimIndent()
        )
        val parsed = WorkReportsContract.parseReportingOverviewResponse(payload)
        assertEquals(10, parsed.eligibleEpisodeTotal)
        assertEquals(10, parsed.snapshot.workingCount)
        assertEquals(8, parsed.hiredInPeriodCount)
        assertEquals(8, parsed.snapshot.hiredInPeriodCount)

        // Render DashboardScreen with this snapshot -> "TUYỂN MỚI TRONG KỲ" shows 8 (NOT 10) while "VÀO LÀM TRONG KỲ" shows 10
        val adminActor = AppActor(
            appUserId = "10000000-0000-4000-8000-000000000099",
            displayName = "Admin Overview",
            capabilities = listOf("entry_admin", "report_analytics_view"),
            scopes = listOf(ActorScope("all", "", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("all")
        )
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path?.startsWith("/api/reporting/overview") == true) {
                    return MockResponse().setResponseCode(200).setBody(payload.toString())
                }
                return MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
            }
        }
        server.start()
        cleanupActions.add { runCatching { server.shutdown() } }

        val db = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java).allowMainThreadQueries().build()
        cleanupActions.add { runCatching { db.close() } }
        val repo = MiniBiRepository(
            context = context,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = File(context.cacheDir, "ov_hired_cookies_${System.nanoTime()}.enc"),
            timeAnchorStorageFile = File(context.cacheDir, "ov_hired_anchor_${System.nanoTime()}.enc"),
            savedCredentialsStorageFile = File(context.cacheDir, "ov_hired_creds_${System.nanoTime()}.enc"),
            preferencesStorageFile = File(context.cacheDir, "ov_hired_prefs_${System.nanoTime()}.preferences_pb")
        )
        cleanupActions.add { repo.closeForTest() }
        val vm = MiniBiViewModel(context.applicationContext as Application, repo)
        vm.selectDashboardDatePreset(DashboardDatePreset.THIS_MONTH, adminActor)

        composeTestRule.setContent {
            MyApplicationTheme {
                DashboardScreen(
                    actor = adminActor,
                    viewModel = vm,
                    onQuickCheckInClick = {},
                    onQuickDailyReportClick = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.generalOverview.value != null && !vm.generalOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("TUYỂN MỚI TRONG KỲ").assertIsDisplayed()
        composeTestRule.onNodeWithText("8").assertIsDisplayed()
        composeTestRule.onNodeWithText("VÀO LÀM TRONG KỲ").assertIsDisplayed()
        composeTestRule.onNodeWithText("10").assertIsDisplayed()
    }
}
