package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorScope
import com.example.data.AppActor
import com.example.data.AttendanceEntity
import com.example.data.AttendanceOutboxStatus
import com.example.data.AttendanceTimeSource
import com.example.data.DashboardDatePreset
import com.example.data.DirectEntryContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PartnerAccount
import com.example.data.PartnerFinanceContract
import com.example.data.PartnerFinanceErrorKind
import com.example.data.PartnerFooterTab
import com.example.data.PublicJobsPortalService
import com.example.data.SavedLoginAccount
import com.example.data.WorkReportFieldSpec
import com.example.data.WorkReportObligationEntity
import com.example.data.WorkReportSectionSpec
import com.example.data.WorkReportsContract
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.AttendanceHistoryCard
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DirectEntryNewWorkersScreen
import com.example.ui.screens.DynamicWorkReportFormCard
import com.example.ui.screens.LoginAccountType
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PartnerFinanceScreen
import com.example.ui.screens.PartnerPortalRootScreen
import com.example.ui.screens.ProfileAndPhotoSyncStatusCards
import com.example.ui.screens.PublicJobsPortalContent
import com.example.ui.screens.WorkerOperationsRowCard
import com.example.ui.screens.WorkerPrivilegedEditDialog
import com.example.ui.screens.WorkerProposeChangeDialog
import com.example.ui.screens.WorkersAndDirectEntryScreen
import com.example.ui.screens.formatIsoToVietnamDateTime
import com.example.ui.screens.resolveVisibleWorkerTabs
import com.example.ui.theme.MiniBiThemes
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import okhttp3.Cookie
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class WorkerUiAuthorizationRobolectricTest {

    private val pendingCleanups = mutableListOf<() -> Unit>()

    private fun registerCleanup(block: () -> Unit) {
        pendingCleanups.add(block)
    }

    private fun registerTestResourcesCleanup(
        vm: MiniBiViewModel,
        db: MiniBiDatabase,
        server: MockWebServer? = null,
        vararg tempFiles: File
    ) {
        registerCleanup {
            vm.cancelScopeForTest()
            runCatching { server?.shutdown() }
            val vmJob = vm.viewModelScope.coroutineContext[Job]
            var attempts = 0
            while (vmJob?.children?.any { !it.isCompleted } == true && attempts < 50) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(10)
                attempts++
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            runCatching { db.close() }
            for (file in tempFiles) {
                runCatching { file.delete() }
            }
        }
    }

    private fun buildTestDb(app: Application): MiniBiDatabase =
        Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryCoroutineContext(Dispatchers.IO + CoroutineExceptionHandler { _, _ -> })
            .build()

    private val outerCleanupRule = object : ExternalResource() {
        override fun after() {
            val actions = pendingCleanups.toList()
            pendingCleanups.clear()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            for (action in actions) {
                runCatching { action() }
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    private val innerComposeRule = createComposeRule()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(outerCleanupRule)
        .around(
            TestRule { base, _ ->
                object : Statement() {
                    override fun evaluate() {
                        try {
                            base.evaluate()
                        } catch (t: Throwable) {
                            if (t.suppressedExceptions.isNotEmpty()) {
                                val details = t.suppressedExceptions.joinToString("\n---\n") {
                                    it.stackTraceToString()
                                }
                                throw AssertionError("${t.message}\nSuppressed details:\n$details", t)
                            }
                            throw t
                        }
                    }
                }
            }
        )
        .around(innerComposeRule)

    private val composeTestRule
        get() = innerComposeRule

    private fun sampleWorker(
        entryId: String,
        canView: Boolean,
        canProposeChange: Boolean,
        canDirectEdit: Boolean
    ) = WorkerProfileEntity(
        cacheKey = "managed:$entryId",
        scopeKey = "managed",
        entryId = entryId,
        entryVersion = 2,
        submissionState = "SUBMITTED",
        employeeCode = "HRP0101",
        displayName = "Nguyễn Văn Kiểm Thử",
        projectId = "PRJ_01",
        projectDisplay = "Dự án Kiểm Thử",
        firstWorkDate = "2026-10-01",
        laborType = "OFFICIAL",
        laborTypeDisplay = "Chính thức",
        employmentStatus = "ON",
        recruiterId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
        recruiterDisplay = "Tuyển dụng A",
        paymentSummary = "",
        pendingRequestSummary = "",
        lastDecisionSummary = "",
        isProjectManager = true,
        canView = canView,
        canProposeChange = canProposeChange,
        canDirectEdit = canDirectEdit
    )

    // -------------------------------------------------------------------------
    // Item 11: Worker CTA chỉ xuất hiện theo allowed_actions (bỏ nút Đề xuất thay đổi trên thẻ)
    // -------------------------------------------------------------------------
    @Test
    fun `item 11 - worker CTAs appear strictly when server allowed_actions flags are true`() {
        val idNone = "11111111-1111-4111-8111-111111111111"
        val idProposeOnly = "22222222-2222-4222-8222-222222222222"
        val idDirectOnly = "33333333-3333-4333-8333-333333333333"
        val idBoth = "44444444-4444-4444-8444-444444444444"

        var proposeClicks = 0
        var directEditClicks = 0
        composeTestRule.setContent {
            MaterialTheme {
                androidx.compose.foundation.layout.Column {
                    WorkerOperationsRowCard(
                        worker = sampleWorker(idNone, canView = true, canProposeChange = false, canDirectEdit = false),
                        onViewDetail = {},
                        onProposeChange = { proposeClicks++ },
                        onDirectEdit = { directEditClicks++ }
                    )
                    WorkerOperationsRowCard(
                        worker = sampleWorker(idProposeOnly, canView = true, canProposeChange = true, canDirectEdit = false),
                        onViewDetail = {},
                        onProposeChange = { proposeClicks++ },
                        onDirectEdit = { directEditClicks++ }
                    )
                    WorkerOperationsRowCard(
                        worker = sampleWorker(idDirectOnly, canView = false, canProposeChange = false, canDirectEdit = true),
                        onViewDetail = {},
                        onProposeChange = { proposeClicks++ },
                        onDirectEdit = { directEditClicks++ }
                    )
                    WorkerOperationsRowCard(
                        worker = sampleWorker(idBoth, canView = true, canProposeChange = true, canDirectEdit = true),
                        onViewDetail = {},
                        onProposeChange = { proposeClicks++ },
                        onDirectEdit = { directEditClicks++ }
                    )
                }
            }
        }

        // Row 1: view=true, propose_change=false, direct_edit=false -> whole card clickable for detail, no edit icon
        composeTestRule.onNodeWithTag("worker_detail_$idNone").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_more_actions_$idNone").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_propose_$idNone").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_direct_edit_$idNone").assertDoesNotExist()

        // Row 2: propose_change=true, direct_edit=false -> direct 1-tap edit icon triggers propose change without overflow menu
        composeTestRule.onNodeWithTag("worker_detail_$idProposeOnly").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_more_actions_$idProposeOnly").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_direct_edit_$idProposeOnly").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_propose_$idProposeOnly").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, proposeClicks)

        // Row 3: view=false, propose_change=false, direct_edit=true -> detail tag absent, direct 1-tap edit icon triggers direct edit
        composeTestRule.onNodeWithTag("worker_detail_$idDirectOnly").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_more_actions_$idDirectOnly").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_propose_$idDirectOnly").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_direct_edit_$idDirectOnly").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, directEditClicks)

        // Row 4: view=true, propose_change=true, direct_edit=true -> detail card + direct edit icon only (no overflow menu / no duplicate propose icon)
        composeTestRule.onNodeWithTag("worker_detail_$idBoth").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_more_actions_$idBoth").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_propose_$idBoth").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_direct_edit_$idBoth").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, directEditClicks)

        // Brand badge helper distinguishes BI vs BI2 cleanly
        assertEquals("BI", resolveBrandBadgeLabel("https://bi.hrpartner.vn"))
        assertEquals("BI2", resolveBrandBadgeLabel("https://bi2.hrpartner.vn"))
    }

    @Test
    fun `item 11b - directory parser defaults missing allowed_actions flags to false and tabs respect server scopes`() {
        val pageJson = JSONObject(
            """
            {
              "ok": true,
              "scope": "managed",
              "items": [
                {
                  "entry_id": "44444444-4444-4444-8444-444444444444",
                  "entry_version": 1,
                  "submission_state": "SUBMITTED",
                  "employee_code": "HRP0202",
                  "display_name": "Trần Văn B",
                  "project_id": "PRJ_1",
                  "project_display": "Dự án 1",
                  "first_work_date": "2026-10-10",
                  "labor_type": "OFFICIAL",
                  "labor_type_display": "Chính thức",
                  "employment_status": "ON",
                  "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                  "recruiter_display": "Rec",
                  "allowed_actions": {
                    "view": true
                  }
                }
              ],
              "page_size": 25,
              "has_more": false,
              "next_cursor": null
            }
            """.trimIndent()
        )
        val parsed = DirectEntryContract.parseWorkerDirectoryPage(pageJson, "managed")
        val row = parsed.items.single()
        assertTrue(row.allowedActions.view)
        assertFalse(row.allowedActions.proposeChange)
        assertFalse(row.allowedActions.directEdit)

        // Actor with missing/empty allowed_worker_tabs fails closed to [] even if capabilities/scopes exist
        val ungrantedActor = AppActor(
            appUserId = "00000000-2222-4333-8444-555555555555",
            displayName = "Luan PT",
            capabilities = listOf("entry_read", "submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = emptyList()
        )
        assertTrue(resolveVisibleWorkerTabs(ungrantedActor).isEmpty())

        // Own-only actor ("Admin" in displayName must NOT grant team or all tabs, and "uploader" is excluded from visible worker tabs)
        val ownOnlyActor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "Admin Team Leader Fake Name",
            capabilities = listOf("entry_read", "submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited", "uploader")
        )
        val tabs = resolveVisibleWorkerTabs(ownOnlyActor).map { it.key }
        assertEquals(listOf("managed", "recruited"), tabs)
        assertFalse(tabs.contains("uploader"))
        assertFalse(tabs.contains("team"))
        assertFalse(tabs.contains("all"))

        // Real backend actor with server-confirmed ["managed", "recruited"]
        val realBackendActor = AppActor(
            appUserId = "66666666-2222-4333-8444-555555555555",
            displayName = "Tuyển dụng HRP",
            capabilities = emptyList(),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )
        val realTabs = resolveVisibleWorkerTabs(realBackendActor)
        assertEquals(listOf("managed", "recruited"), realTabs.map { it.key })
        assertEquals(listOf("DA tôi quản lý", "Tôi tuyển"), realTabs.map { it.label })

        // Full-scope admin actor: ZERO "NLĐ" substring in any top scope tab label, and "uploader" excluded
        val fullAdminActor = AppActor(
            appUserId = "88888888-2222-4333-8444-555555555555",
            displayName = "Quản trị HRP",
            capabilities = listOf("entry_admin", "submission_read"),
            scopes = listOf(
                ActorScope("own", "self", "2026-01-01", null),
                ActorScope("team", "TEAM_NORTH", "2026-01-01", null),
                ActorScope("all", "ALL", "2026-01-01", null)
            ),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited", "team", "uploader", "all")
        )
        val allTabLabels = resolveVisibleWorkerTabs(fullAdminActor).map { it.label }
        assertEquals(
            listOf("DA tôi quản lý", "Tôi tuyển", "Team tôi quản lý", "Toàn hệ thống"),
            allTabLabels
        )
        assertTrue(allTabLabels.none { it.contains("NLĐ", ignoreCase = true) })
    }

    @Test
    fun `ui overhaul - personnel screen removes top worker card and cap moi button while showing recruited and managed tabs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_auth_test_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_auth_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = "http://127.0.0.1:1",
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, null, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "77777777-2222-4333-8444-555555555555",
            displayName = "Nguyễn Tuyển Dụng",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {},
                    onSelectScopeTab = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Người lao động").assertDoesNotExist()
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("export_workers_excel_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Xuất Excel").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_recruited").assertIsDisplayed()
    }

    @Test
    fun `ui polish - long project name in worker card wraps compactly without squeezing date into vertical blank gap`() {
        val longProjectWorker = sampleWorker(
            entryId = "99999999-2222-4333-8444-555555555555",
            canView = true,
            canProposeChange = false,
            canDirectEdit = false
        ).copy(
            projectDisplay = "Công Ty Cổ Phần Điện Tử Mentech Việt Nam Khu Công Nghiệp Bình Dương",
            recruiterDisplay = "Nguyễn Thị Tuyển Dụng Chuyên Trách Khu Vực Phía Bắc"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .testTag("worker_card_container")
                ) {
                    WorkerOperationsRowCard(
                        worker = longProjectWorker,
                        onViewDetail = {},
                        onProposeChange = {},
                        onDirectEdit = {}
                    )
                }
            }
        }

        val projectBounds = composeTestRule
            .onNodeWithText(
                "Công Ty Cổ Phần Điện Tử Mentech Việt Nam Khu Công Nghiệp Bình Dương",
                useUnmergedTree = true
            )
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val metaBounds = composeTestRule
            .onNodeWithText(
                "Vào: 01/10/2026",
                substring = true,
                useUnmergedTree = true
            )
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        val gapDp = with(composeTestRule.density) { (metaBounds.top - projectBounds.bottom).toDp().value }
        val metaWidthDp = with(composeTestRule.density) { metaBounds.width.toDp().value }
        val metaHeightDp = with(composeTestRule.density) { metaBounds.height.toDp().value }

        assertTrue("Expected zero huge blank gap below project row, actual=${gapDp}dp", gapDp < 16f)
        assertTrue("Expected non-zero horizontal width for meta line, actual=${metaWidthDp}dp", metaWidthDp > 60f)
        assertTrue("Expected single-line height for meta line, actual=${metaHeightDp}dp", metaHeightDp < 60f)
    }

    @Test
    fun `ui overhaul - direct entry new workers screen removes top multi-entry card and keeps bottom add worker button`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_new_entry_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_new_entry_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = "http://127.0.0.1:1",
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, null, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-2222-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        val activeMenu = androidx.compose.runtime.mutableStateOf("NEW_ENTRY")
        composeTestRule.setContent {
            MyApplicationTheme {
                if (activeMenu.value == "NEW_ENTRY") {
                    DirectEntryNewWorkersScreen(
                        actor = actor,
                        viewModel = vm,
                        onNavigateToWorkersList = {},
                        onBackToDashboard = {}
                    )
                } else {
                    androidx.compose.material3.Text("Màn hình menu khác")
                }
            }
        }

        composeTestRule.onNodeWithText("Nhập nhiều NLĐ").assertDoesNotExist()
        composeTestRule.onNodeWithTag("top_add_worker_row_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("direct_entry_new_workers_lazy_column")
            .performScrollToNode(hasTestTag("bottom_add_worker_row_button"))
        composeTestRule.onNodeWithTag("bottom_add_worker_row_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun `new entry screen defaults gender Nam and labor Thoi vu, removes blank gender, and confirms before reset`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-10-23",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án 1"}],
                                "recruiters": [],
                                "banks": [],
                                "labor_types": [
                                  {"labor_type_key": "OFFICIAL", "display_name": "Chính thức", "sort_order": 10},
                                  {"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 20}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    else -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"error":{"code":"AUTH_UNAUTHENTICATED","message":"Unauthenticated"}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_defaults_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_defaults_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-3333-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        val activeMenu = androidx.compose.runtime.mutableStateOf("NEW_ENTRY")
        composeTestRule.setContent {
            MyApplicationTheme {
                if (activeMenu.value == "NEW_ENTRY") {
                    DirectEntryNewWorkersScreen(
                        actor = actor,
                        viewModel = vm,
                        onNavigateToWorkersList = {},
                        onBackToDashboard = {}
                    )
                } else {
                    androidx.compose.material3.Text("Màn hình menu khác")
                }
            }
        }

        // Wait for catalog to load and default "Thời vụ" to populate
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        // Step 1 CCCD-first lookup -> NOT_FOUND unlocks Personal Info & Step 2
        composeTestRule.onNodeWithTag("row_1_scan_qr_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)

        composeTestRule.onNodeWithText("Thời vụ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nam").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_slot_WORKER_PORTRAIT_camera").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_WORKER_PORTRAIT_album").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_CCCD_FRONT_camera").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_CCCD_FRONT_album").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_CCCD_BACK_camera").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_CCCD_BACK_album").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_slot_EMPLOYMENT_CONTRACT_file").assertIsDisplayed()

        // Open gender dropdown -> allows "— Để trống —", "Nam", and "Nữ"
        composeTestRule.onNodeWithTag("row_1_gender").performClick()
        composeTestRule.onNodeWithText("— Để trống —").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nam").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nữ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nữ").performClick()
        composeTestRule.onNodeWithText("Nữ").assertIsDisplayed()

        // Type worker name
        composeTestRule.onNodeWithTag("row_1_full_name").performTextInput("Lê Văn Thử Nghiệm")
        composeTestRule.onNodeWithText("Lê Văn Thử Nghiệm").assertIsDisplayed()

        // Switch to another bottom-nav menu and return to "Cấp mới" -> in-progress draft data must remain intact
        composeTestRule.runOnIdle { activeMenu.value = "OTHER_MENU" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Màn hình menu khác").assertIsDisplayed()
        composeTestRule.runOnIdle { activeMenu.value = "NEW_ENTRY" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Lê Văn Thử Nghiệm").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nữ").assertIsDisplayed()

        // Click "Làm mới dòng này" -> confirmation dialog must appear first, preserving data if cancelled
        composeTestRule.onNodeWithTag("row_1_reset_or_remove_button").performClick()
        composeTestRule.onNodeWithTag("confirm_reset_worker_row_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cancel_reset_worker_row_button").performClick()
        composeTestRule.onNodeWithTag("confirm_reset_worker_row_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithText("Lê Văn Thử Nghiệm").assertIsDisplayed()

        // Click "Làm mới dòng này" -> confirm "Đồng ý" -> clears row back to IDLE and restores blank gender + "Thời vụ"
        composeTestRule.onNodeWithTag("row_1_reset_or_remove_button").performClick()
        composeTestRule.onNodeWithTag("confirm_reset_worker_row_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Lê Văn Thử Nghiệm").assertDoesNotExist()
        composeTestRule.onNodeWithText("Nam").assertDoesNotExist()
        composeTestRule.onNodeWithText("Nữ").assertDoesNotExist()
        assertEquals(WorkerLookupState.IDLE, vm.newWorkerDraftRows.first().lookupState)
        assertEquals("", vm.newWorkerDraftRows.first().genderUi)
        assertEquals("Thời vụ", vm.newWorkerDraftRows.first().laborTypeDisplay)

        // Re-enter CCCD -> restored defaults ("Thời vụ" + blank gender) are visible in Step 2
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)
        composeTestRule.onNodeWithText("Thời vụ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nam").assertDoesNotExist()
        composeTestRule.onNodeWithText("Nữ").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w480dp-h1400dp")
    fun `privileged edit and propose change dialogs enforce status transition rules and omit action reason fields`() {
        val baseWorker = sampleWorker(
            entryId = "aaaaaaaa-1111-4222-8333-444444444444",
            canView = true,
            canProposeChange = true,
            canDirectEdit = true
        )
        val detailOn = WorkerEntryDetail(
            entryId = baseWorker.entryId,
            submissionId = "bbbbbbbb-1111-4222-8333-444444444444",
            version = 2,
            projectId = "PRJ_01",
            firstWorkDate = "2026-10-01",
            employeeCode = "HRP0101",
            recruiterId = baseWorker.recruiterId,
            teamId = "TEAM_01",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = baseWorker.displayName,
            gender = "MALE",
            dateOfBirth = null,
            nationalId = null,
            address = null,
            phone = null,
            generalNote = null,
            paymentState = "empty",
            bankId = null,
            bankName = null,
            accountNumber = null,
            accountHolderName = null,
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-10-01",
            employmentStatusVersion = 1,
            employmentLeaveReason = null,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList()
        )

        val activeDialog = androidx.compose.runtime.mutableStateOf("EDIT")

        composeTestRule.setContent {
            MyApplicationTheme {
                androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                    when (activeDialog.value) {
                        "EDIT" -> WorkerPrivilegedEditDialog(
                            worker = baseWorker,
                            baselineDetail = detailOn,
                            catalog = null,
                            busy = false,
                            error = null,
                            onDismiss = {},
                            onSubmit = { _, _, _ -> },
                            renderInDialog = false
                        )
                        "PROPOSE" -> WorkerProposeChangeDialog(
                            worker = baseWorker.copy(employmentStatus = "UNCONFIRMED"),
                            baselineDetail = detailOn.copy(employmentStatus = "UNCONFIRMED"),
                            catalog = null,
                            busy = false,
                            error = null,
                            onDismiss = {},
                            onSubmit = { _, _, _, _ -> },
                            renderInDialog = false
                        )
                    }
                }
            }
        }

        // Direct edit from ON: keeps current ON + allows OFF, hides UNCONFIRMED, omits "Lý do chỉnh sửa"
        composeTestRule.onNodeWithTag("direct_edit_status_chip_ON").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_status_chip_OFF").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_status_chip_UNCONFIRMED").assertDoesNotExist()
        composeTestRule.onNodeWithText("Lý do chỉnh sửa").assertDoesNotExist()
        composeTestRule.onNodeWithTag("direct_edit_leave_reason_input").assertDoesNotExist()

        // Selecting OFF reveals "Lý do nghỉ *"
        composeTestRule.onNodeWithTag("direct_edit_status_chip_OFF").performClick()
        composeTestRule.onNodeWithTag("direct_edit_leave_reason_input").assertIsDisplayed()

        // Switch to Propose Change from UNCONFIRMED
        composeTestRule.runOnIdle { activeDialog.value = "PROPOSE" }
        composeTestRule.onNodeWithText("Lý do đề xuất").assertDoesNotExist()
        composeTestRule.onNodeWithTag("propose_target_WORK_STATUS").performClick()

        // From UNCONFIRMED: allows ON and OFF, hides UNCONFIRMED
        composeTestRule.onNodeWithTag("propose_status_chip_ON").assertIsDisplayed()
        composeTestRule.onNodeWithTag("propose_status_chip_OFF").assertIsDisplayed()
        composeTestRule.onNodeWithTag("propose_status_chip_UNCONFIRMED").assertDoesNotExist()
        composeTestRule.onNodeWithTag("propose_status_chip_OFF").performClick()
        composeTestRule.onNodeWithTag("propose_leave_reason_input").assertIsDisplayed()
    }

    @Test
    fun `cancelled worker tab coroutine never sets StandaloneCoroutine was cancelled error`() {
        val managedStarted = java.util.concurrent.CountDownLatch(1)
        val recruitedServed = java.util.concurrent.CountDownLatch(1)
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("scope=managed") -> {
                        managedStarted.countDown()
                        MockResponse()
                            .setBodyDelay(350, TimeUnit.MILLISECONDS)
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "managed",
                                  "items": [],
                                  "page_size": 25,
                                  "has_more": false,
                                  "next_cursor": null
                                }
                                """.trimIndent()
                            )
                    }
                    path.contains("scope=recruited") -> {
                        recruitedServed.countDown()
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "recruited",
                                  "items": [],
                                  "page_size": 25,
                                  "has_more": false,
                                  "next_cursor": null
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"error":{"code":"AUTH_UNAUTHENTICATED","message":"Unauthenticated"}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cancel_tab_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cancel_tab_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val tabActor = AppActor(
            appUserId = "77777777-4444-4333-8444-555555555555",
            displayName = "Quản Lý Tab",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )

        composeTestRule.setContent {
            val loading = vm.workerLoading.collectAsState().value
            val err = vm.workerError.collectAsState().value
            androidx.compose.material3.Text("loading=$loading err=$err")
        }

        composeTestRule.runOnIdle {
            vm.selectWorkerTab("managed", actorOverride = tabActor)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            managedStarted.count == 0L
        }

        // Immediately switch tab while first coroutine is in-flight -> cancels job #1
        composeTestRule.runOnIdle {
            vm.selectWorkerTab("recruited", actorOverride = tabActor)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            recruitedServed.count == 0L && !vm.workerLoading.value
        }
        Thread.sleep(450)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()

        assertNull(vm.workerError.value)
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun `searchable recruiter picker, outside tap focus clearing, larger cancel button in reset dialog, and Vietnamese localization`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-10-23",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Samsung Bắc Ninh"}],
                                "recruiters": [
                                  {
                                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-111111111111",
                                    "display_name": "Đặng Văn Tuyển",
                                    "personnel_code": "HRP088",
                                    "provider_type": "hrp",
                                    "team_display_name": "Team Bắc Ninh",
                                    "label": "Đặng Văn Tuyển (HRP088)"
                                  },
                                  {
                                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-222222222222",
                                    "display_name": "Nguyễn Thị Hoa",
                                    "personnel_code": "HRP012",
                                    "provider_type": "hrp",
                                    "team_display_name": "Team Hải Phòng",
                                    "label": "Nguyễn Thị Hoa (HRP012)"
                                  }
                                ],
                                "banks": [],
                                "labor_types": [
                                  {"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 10}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    else -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"error":{"code":"AUTH_UNAUTHENTICATED","message":"Unauthenticated"}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_search_focus_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_saved_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_search_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-4444-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        val activeMenu = androidx.compose.runtime.mutableStateOf("NEW_ENTRY")
        composeTestRule.setContent {
            MyApplicationTheme {
                if (activeMenu.value == "NEW_ENTRY") {
                    DirectEntryNewWorkersScreen(
                        actor = actor,
                        viewModel = vm,
                        onNavigateToWorkersList = {},
                        onBackToDashboard = {}
                    )
                } else {
                    androidx.compose.material3.Text("Màn hình menu khác")
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        // Step 1 CCCD-first lookup -> NOT_FOUND reveals Personal Info & Step 2
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)

        // 1. Vietnamese localization check: zero English "Stage" / "worker-profile/1.1" / "MiB"
        composeTestRule.onNodeWithText("Stage", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("worker-profile/1.1", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("MiB", substring = true).assertDoesNotExist()

        // 2. Focus clearing when tapping outside text input
        composeTestRule.onNodeWithTag("row_1_full_name").performClick()
        composeTestRule.onNodeWithTag("row_1_full_name").performTextInput("Hồ Văn Nam")
        composeTestRule.onNodeWithTag("row_1_full_name").assertIsFocused()

        // Tap non-input header area -> highlight/focus on row_1_full_name must clear immediately
        composeTestRule.onNodeWithText("Nhập liệu trực tiếp").performClick()
        composeTestRule.onNodeWithTag("row_1_full_name").assertIsNotFocused()

        // 3. Searchable Recruiter Picker with Vietnamese diacritic-insensitive quick filtering
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()

        composeTestRule.onNodeWithTag("row_1_recruiter").performClick()
        composeTestRule.onNodeWithTag("row_1_recruiter_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_recruiter_search_input").performTextInput("nguyen hoa")

        composeTestRule.onNodeWithTag("row_1_recruiter_option_aaaaaaaa-bbbb-4ccc-8ddd-222222222222").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_recruiter_option_aaaaaaaa-bbbb-4ccc-8ddd-111111111111").assertDoesNotExist()

        composeTestRule.onNodeWithTag("row_1_recruiter_option_aaaaaaaa-bbbb-4ccc-8ddd-222222222222").performClick()
        composeTestRule.onNodeWithTag("row_1_recruiter_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithText("Nguyễn Thị Hoa (HRP012)").assertIsDisplayed()

        // 4. Reset confirmation dialog: Cancel ("Hủy") button is larger in both width & height than Confirm ("Đồng ý")
        composeTestRule.onNodeWithTag("row_1_reset_or_remove_button").performClick()
        composeTestRule.onNodeWithTag("confirm_reset_worker_row_dialog").assertIsDisplayed()

        val cancelBounds = composeTestRule.onNodeWithTag("cancel_reset_worker_row_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val confirmBounds = composeTestRule.onNodeWithTag("confirm_reset_worker_row_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Expected Hủy button width (${cancelBounds.width}) > Đồng ý button width (${confirmBounds.width})",
            cancelBounds.width > confirmBounds.width
        )
        assertTrue(
            "Expected Hủy button height (${cancelBounds.height}) > Đồng ý button height (${confirmBounds.height})",
            cancelBounds.height > confirmBounds.height
        )
        composeTestRule.onNodeWithTag("cancel_reset_worker_row_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w480dp-h1400dp")
    fun `dashboard removes Trung tam Dieu hanh card, renders Bao cao tong quat, and floating banner overlay never shifts content layout`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555555",
                                "display_name": "Trần Quản Lý",
                                "capabilities": ["entry_own"],
                                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555555",
                                "allowed_worker_tabs": ["managed", "recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/duplicate-cccd-report") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "page": 1,
                              "page_size": 25,
                              "total_groups": 0,
                              "total_entries": 0,
                              "has_more": false,
                              "authorization_date": "2026-10-23",
                              "groups": []
                            }
                            """.trimIndent()
                        )
                    path.contains("scope=managed") || path.contains("scope=recruited") -> {
                        val scope = if (path.contains("scope=managed")) "managed" else "recruited"
                        val entryId = if (scope == "managed") {
                            "44444444-4444-4444-8444-444444444444"
                        } else {
                            "55555555-5555-4555-8555-555555555555"
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "$scope",
                                  "items": [
                                    {
                                      "entry_id": "$entryId",
                                      "entry_version": 1,
                                      "submission_state": "SUBMITTED",
                                      "employee_code": "HRP0999",
                                      "display_name": "Nguyễn Văn A",
                                      "project_id": "PRJ_1",
                                      "project_display": "Samsung Bắc Ninh",
                                      "first_work_date": "2026-10-10",
                                      "labor_type": "TEMPORARY",
                                      "labor_type_display": "Thời vụ",
                                      "employment_status": "ON",
                                      "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                                      "recruiter_display": "Trần Quản Lý",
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
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_dash_overlay_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_dash_saved_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_dash_prefs_${System.nanoTime()}.preferences_pb")
        val cipher = JvmAes256GcmCookieCipher()
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = cipher
        )
        // Pre-seed session cookie so MiniBiViewModel bootstrap authenticates directly into Dashboard
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("valid_test_sid")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        vm.navigateTo(com.example.ui.MainDestination.DASHBOARD)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, prefsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.generalOverview.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Executive card removed & General Overview rendered
        composeTestRule.onNodeWithText("Trung tâm Điều hành Tuyển dụng").assertDoesNotExist()
        composeTestRule.onNodeWithText("Chưa hỗ trợ trên ứng dụng").assertDoesNotExist()
        composeTestRule.onNodeWithTag("general_overview_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo tổng quát tuyển dụng").assertIsDisplayed()
        assertEquals("Báo cáo", com.example.ui.MainDestination.WORK_REPORTS.label)
        composeTestRule.onNodeWithTag("bottom_nav_work_reports").assertIsDisplayed()

        // 2. Measure content Y position WITHOUT banner
        composeTestRule.runOnIdle { vm.clearBanner() }
        composeTestRule.waitForIdle()
        val layerTopWithoutBanner = composeTestRule.onNodeWithTag("main_screen_content_layer")
            .fetchSemanticsNode().boundsInRoot.top
        val overviewTopWithoutBanner = composeTestRule.onNodeWithTag("general_overview_section")
            .fetchSemanticsNode().boundsInRoot.top

        // 3. Show "Xin chào..." banner -> appears in floating overlay layer with ZERO layout shift underneath
        composeTestRule.runOnIdle { vm.showBanner("Xin chào Trần Quản Lý!") }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("floating_status_banner_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Xin chào Trần Quản Lý!").assertIsDisplayed()

        val layerTopWithBanner = composeTestRule.onNodeWithTag("main_screen_content_layer")
            .fetchSemanticsNode().boundsInRoot.top
        val overviewTopWithBanner = composeTestRule.onNodeWithTag("general_overview_section")
            .fetchSemanticsNode().boundsInRoot.top

        assertEquals(layerTopWithoutBanner, layerTopWithBanner, 0.5f)
        assertEquals(overviewTopWithoutBanner, overviewTopWithBanner, 0.5f)

        // 4. Dismiss banner -> still zero Y shift
        composeTestRule.onNodeWithTag("dismiss_status_banner_button").performClick()
        composeTestRule.waitForIdle()
        val overviewTopAfterDismiss = composeTestRule.onNodeWithTag("general_overview_section")
            .fetchSemanticsNode().boundsInRoot.top
        assertEquals(overviewTopWithoutBanner, overviewTopAfterDismiss, 0.5f)
    }

    @Test
    fun `login screen auto-prefills saved account and supports quick chip switching and removal`() {
        val savedAccounts = listOf(
            SavedLoginAccount(
                identifier = "nv.tuyendung@hrpartner.vn",
                password = "Password#1",
                displayName = "Nhân Viên Tuyển Dụng",
                savedAtMillis = 2_000L
            ),
            SavedLoginAccount(
                identifier = "ql.duan@hrpartner.vn",
                password = "Password#2",
                displayName = "Quản Lý Dự Án",
                savedAtMillis = 1_000L
            )
        )
        var submittedTriple: Triple<String, String, Boolean>? = null
        var removedIdentifier: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                LoginScreen(
                    busy = false,
                    error = null,
                    savedAccounts = savedAccounts,
                    onRemoveSavedAccount = { removedIdentifier = it },
                    onLoginSubmit = { id, pw, rem, _ -> submittedTriple = Triple(id, pw, rem) }
                )
            }
        }

        // Brand heading on LoginScreen displays "HRP BI" and hides server URL configuration UI
        composeTestRule.onNodeWithText("HRP BI").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRPartner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("toggle_debug_server_url_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("debug_server_url_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_debug_server_url_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cấu hình URL máy chủ", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Server Base URL", substring = true).assertDoesNotExist()

        // Most recent saved account is pre-filled automatically
        composeTestRule.onNodeWithTag("login_identifier_input")
            .assertTextContains("nv.tuyendung@hrpartner.vn")

        // Tap second saved account chip -> switches credentials
        composeTestRule.onNodeWithTag("saved_account_chip_ql.duan@hrpartner.vn").performClick()
        composeTestRule.onNodeWithTag("login_identifier_input")
            .assertTextContains("ql.duan@hrpartner.vn")

        composeTestRule.onNodeWithTag("login_submit_button").performClick()
        assertEquals(Triple("ql.duan@hrpartner.vn", "Password#2", true), submittedTriple)

        // Login form is balanced below status bar (logo top ~56dp) and submit button sits above keyboard zone
        val logoTopDp = with(composeTestRule.density) {
            composeTestRule.onNodeWithTag("login_brand_logo").fetchSemanticsNode().boundsInRoot.top.toDp().value
        }
        val submitBottomDp = with(composeTestRule.density) {
            composeTestRule.onNodeWithTag("login_submit_button").fetchSemanticsNode().boundsInRoot.bottom.toDp().value
        }
        assertTrue("Expected login_brand_logo top ($logoTopDp dp) in 40..90dp for balanced layout", logoTopDp in 40f..90f)
        assertTrue("Expected login_submit_button bottom ($submitBottomDp dp) <= 750dp above keyboard zone", submitBottomDp <= 750f)

        // Tap remove button on chip -> triggers removal callback
        composeTestRule.onNodeWithTag("remove_saved_account_ql.duan@hrpartner.vn").performClick()
        assertEquals("ql.duan@hrpartner.vn", removedIdentifier)
    }

    @Test
    @Config(qualifiers = "w360dp-h1400dp")
    fun `worker scope buttons on narrow 360dp phone are all displayed simultaneously without horizontal scroll`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"projects":[],"recruiters":[],"labor_types":[]}""")
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "managed",
                              "items": [],
                              "summary": {"total_workers": 154, "project_count": 3, "recruiter_count": 5},
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_wscope_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_wscope_saved_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_wscope_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, prefsFile)

        // Real backend Team Leader capabilities (no phantom "entry_read")
        val teamLeaderActor = AppActor(
            appUserId = "99999999-8888-4777-8666-555555555555",
            displayName = "Nguyễn Thành Vinh",
            capabilities = listOf(
                "entry_own",
                "entry_team",
                "entry_create",
                "submission_create",
                "entry_propose_change",
                "reporting_team",
                "reporting_duplicate_cccd"
            ),
            scopes = listOf(
                ActorScope(
                    kind = "team",
                    reference = "11111111-2222-4333-8444-555555555555",
                    validFrom = "2026-01-01",
                    validTo = null
                )
            ),
            selfRecruiterSuggestion = null,
            displayIdentifier = "vinhnt.td",
            allowedWorkerTabs = listOf("managed", "recruited", "team", "uploader")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = teamLeaderActor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerLoading.value && !vm.catalogLoading.value
        }
        composeTestRule.waitForIdle()

        val rootWidth = composeTestRule.onNodeWithTag("workers_lazy_column")
            .fetchSemanticsNode().boundsInRoot.right

        // All 3 scope buttons MUST be visible simultaneously inside the 360dp viewport with zero horizontal scroll
        val expectedTags = listOf(
            "worker_scope_tab_managed",
            "worker_scope_tab_recruited",
            "worker_scope_tab_team"
        )
        composeTestRule.onNodeWithTag("worker_scope_tab_uploader").assertDoesNotExist()
        for (tag in expectedTags) {
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("Button $tag left (${bounds.left}) must be >= 0", bounds.left >= 0f)
            assertTrue(
                "Button $tag right (${bounds.right}) must fit within screen ($rootWidth) without scroll",
                bounds.right <= rootWidth + 1f
            )
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h1400dp")
    fun `team leader dashboard on 360dp phone loads real general overview auto-loads own team report without code input and renders compact duplicate cccd toolbar`() {
        val teamUuid = "11111111-2222-4333-8444-555555555555"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "99999999-8888-4777-8666-555555555555",
                                "display_name": "Nguyễn Thành Vinh",
                                "capabilities": [
                                  "entry_own",
                                  "entry_team",
                                  "entry_create",
                                  "submission_create",
                                  "entry_propose_change",
                                  "reporting_team",
                                  "reporting_duplicate_cccd",
                                  "attendance_checkin"
                                ],
                                "scopes": [
                                  {
                                    "kind": "team",
                                    "reference": "$teamUuid",
                                    "valid_from": "2026-01-01",
                                    "valid_to": null
                                  }
                                ],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "99999999-8888-4777-8666-555555555555",
                                "allowed_worker_tabs": ["managed", "recruited", "team", "uploader"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-10-23",
                                "projects": [
                                  {"project_id": "PRJ_LUX", "display_name": "Luxshare Bắc Giang"}
                                ],
                                "recruiters": [
                                  {
                                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                    "display_name": "Nguyễn Thành Vinh",
                                    "personnel_code": "HRP101",
                                    "provider_type": "hrp",
                                    "team_id": "$teamUuid",
                                    "team_display_name": "Nhóm Vinh Tuyển Dụng",
                                    "label": "Nguyễn Thành Vinh (HRP101)"
                                  },
                                  {
                                    "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee2",
                                    "display_name": "Lê Tuyển Viên",
                                    "personnel_code": "HRP102",
                                    "provider_type": "hrp",
                                    "team_id": "$teamUuid",
                                    "team_display_name": "Nhóm Vinh Tuyển Dụng",
                                    "label": "Lê Tuyển Viên (HRP102)"
                                  }
                                ],
                                "banks": [],
                                "labor_types": [
                                  {"labor_type_key": "SEASONAL", "display_name": "Thời vụ", "sort_order": 10}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path.contains("scope=team") && path.contains("cursor=cur_page_2") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "team",
                              "authorization_date": "2026-10-23",
                              "items": [
                                {
                                  "entry_id": "33333333-3333-4333-8333-333333333333",
                                  "entry_version": 1,
                                  "submission_state": "SUBMITTED",
                                  "employee_code": "HRP0003",
                                  "display_name": "Phạm Văn Ba",
                                  "project_id": "PRJ_LUX",
                                  "project_display": "Luxshare Bắc Giang",
                                  "first_work_date": "2026-10-21",
                                  "labor_type": "SEASONAL",
                                  "labor_type_display": "Thời vụ",
                                  "employment_status": "UNCONFIRMED",
                                  "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee2",
                                  "recruiter_display": "Lê Tuyển Viên",
                                  "allowed_actions": {"view": true}
                                }
                              ],
                              "summary": {"total_workers": 3, "project_count": 1, "recruiter_count": 2},
                              "page_size": 100,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    path.contains("scope=team") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "team",
                              "authorization_date": "2026-10-23",
                              "items": [
                                {
                                  "entry_id": "11111111-1111-4111-8111-111111111111",
                                  "entry_version": 1,
                                  "submission_state": "SUBMITTED",
                                  "employee_code": "HRP0001",
                                  "display_name": "Nguyễn Văn Một",
                                  "project_id": "PRJ_LUX",
                                  "project_display": "Luxshare Bắc Giang",
                                  "first_work_date": "2026-10-20",
                                  "labor_type": "SEASONAL",
                                  "labor_type_display": "Thời vụ",
                                  "employment_status": "ON",
                                  "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                  "recruiter_display": "Nguyễn Thành Vinh",
                                  "allowed_actions": {"view": true}
                                },
                                {
                                  "entry_id": "22222222-2222-4222-8222-222222222222",
                                  "entry_version": 1,
                                  "submission_state": "SUBMITTED",
                                  "employee_code": "HRP0002",
                                  "display_name": "Trần Thị Hai",
                                  "project_id": "PRJ_LUX",
                                  "project_display": "Luxshare Bắc Giang",
                                  "first_work_date": "2026-10-20",
                                  "labor_type": "SEASONAL",
                                  "labor_type_display": "Thời vụ",
                                  "employment_status": "ON",
                                  "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeee1",
                                  "recruiter_display": "Nguyễn Thành Vinh",
                                  "allowed_actions": {"view": true}
                                }
                              ],
                              "summary": {"total_workers": 3, "project_count": 1, "recruiter_count": 2},
                              "page_size": 100,
                              "has_more": true,
                              "next_cursor": "cur_page_2"
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "managed",
                              "authorization_date": "2026-10-23",
                              "items": [],
                              "summary": {"total_workers": 0, "project_count": 0, "recruiter_count": 0},
                              "page_size": 100,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/duplicate-cccd-report") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "page": 1,
                              "page_size": 25,
                              "total_groups": 30,
                              "total_entries": 60,
                              "has_more": true,
                              "authorization_date": "2026-10-23",
                              "groups": [
                                {
                                  "cccd_last4": "6147",
                                  "cccd_length": 12,
                                  "profile_count": 2,
                                  "project_count": 2,
                                  "active_profile_count": 1,
                                  "first_work_date": "2026-10-14",
                                  "latest_first_work_date": "2026-10-21",
                                  "episodes": [
                                    {
                                      "entry_id": "77777777-7777-4777-8777-777777777777",
                                      "entry_version": 1,
                                      "employee_code": "HRP26100181",
                                      "display_name": "Trần Văn Trùng",
                                      "project_display": "Samkwang Bắc Giang",
                                      "first_work_date": "2026-10-21",
                                      "latest_status": "UNCONFIRMED",
                                      "active": false,
                                      "can_mark_off": false,
                                      "can_self_withdraw": false
                                    }
                                  ]
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_tl_dash_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_tl_saved_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "ui_tl_anchor_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_tl_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("valid_tl_sid")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        vm.navigateTo(com.example.ui.MainDestination.DASHBOARD)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, anchorFile, prefsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value &&
                vm.generalOverview.value != null
        }
        composeTestRule.waitForIdle()
        // Team tab is lazy-loaded only when user selects "Theo nhóm"
        assertNull(vm.teamReport.value)

        // 1. Both Dashboard tabs ("Tổng quát" and "Theo nhóm") fit on 360dp screen simultaneously without horizontal scroll
        val dashWidth = composeTestRule.onNodeWithTag("dashboard_lazy_column")
            .fetchSemanticsNode().boundsInRoot.right
        for (idx in 0..1) {
            val tabNode = composeTestRule.onNodeWithTag("dashboard_tab_$idx")
            tabNode.assertIsDisplayed()
            assertTrue(tabNode.fetchSemanticsNode().boundsInRoot.right <= dashWidth + 1f)
        }
        composeTestRule.onNodeWithTag("dashboard_tab_2").assertDoesNotExist()

        // 2. General Overview has real paginated counts (3 total, 2 ON, 1 UNCONFIRMED), NOT 0 NLĐ!
        // Catalog is not eagerly fetched at session resume, so fallback scope/team labels are used.
        val overview = vm.generalOverview.value!!
        assertEquals(3, overview.totalProfiles)
        assertEquals(2, overview.workingCount)
        assertEquals(1, overview.waitingCount)
        assertEquals(0, overview.leftCount)
        assertEquals(2, overview.activeHiringDays)
        assertEquals("Nhóm & dự án phụ trách", overview.scopeDescription)
        composeTestRule.onNodeWithTag("general_overview_section").assertIsDisplayed()

        // 3. Switch to "Theo nhóm" -> lazily populates Team Leader's own team report with ZERO manual code input!
        composeTestRule.onNodeWithTag("dashboard_tab_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.teamReport.value != null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mã nhóm tuyển dụng").assertDoesNotExist()
        composeTestRule.onNodeWithTag("team_bucket_picker_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("team_report_detail_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nhóm của tôi").assertIsDisplayed()
        assertEquals(3, vm.teamReport.value!!.totalRecruited)
        assertEquals(2, vm.teamReport.value!!.activeRecruiterCount)

        // Attempting to load another team code fails closed for non-admin Team Leader
        val ownSnapshotBefore = vm.teamReport.value
        composeTestRule.runOnIdle { vm.loadTeamReport("OTHER_TEAM_CODE") }
        composeTestRule.waitForIdle()
        assertEquals("Bạn chỉ được xem báo cáo của nhóm mình quản lý.", vm.teamReportError.value)
        composeTestRule.runOnIdle { vm.loadTeamReport(ownSnapshotBefore!!.bucketKey) }
        composeTestRule.waitForIdle()
        assertNull(vm.teamReportError.value)
        assertEquals("Nhóm của tôi", vm.teamReport.value?.bucketDisplay)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `personnel scope buttons omit NLD with uniform height and attendance rejected card shows friendly retry UX`() {
        var retriedCount = 0
        val legacyRejectedRecord = AttendanceEntity(
            id = 42L,
            idempotencyKey = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            appUserId = "11111111-2222-4333-8444-555555555555",
            userDisplayName = "vinhnt.td",
            latitude = 21.27250,
            longitude = 105.65334,
            accuracyMeters = 13.0f,
            addressHint = "7MC3+X9J, Bình Nguyên, Phú Thọ, Việt Nam",
            photoFilePath = "/data/user/0/app/files/attendance_photos/checkin_1.jpg",
            photoUri = "content://test/checkin_1.jpg",
            photoSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            clientCapturedAtIso = "2026-10-24T01:21:37.318+07:00",
            epochMillis = 1792779697318L,
            timeSource = AttendanceTimeSource.SERVER_ANCHORED,
            timeToken = "at1.sample.token",
            elapsedSinceAnchorMs = 1500L,
            note = "",
            syncStatus = AttendanceOutboxStatus.REJECTED,
            statusMessage = "Dữ liệu gửi lên không thỏa điều kiện nghiệp vụ.",
            backendErrorCode = "PHOTO_INVALID",
            httpStatusCode = 422
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceHistoryCard(
                    record = legacyRejectedRecord,
                    serverSequenceInDay = null,
                    expanded = true,
                    onClick = {},
                    onRetryCaptureClick = { retriedCount++ }
                )
            }
        }

        // Legacy technical message & English "(REJECTED)" are replaced by friendly Vietnamese + retry button
        composeTestRule.onNodeWithText("Dữ liệu gửi lên không thỏa điều kiện nghiệp vụ.").assertDoesNotExist()
        composeTestRule.onNodeWithText("Chi tiết lượt chấm công (REJECTED):").assertDoesNotExist()
        composeTestRule.onNodeWithText("Chưa thành công").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Ảnh chụp từ camera chưa đúng chuẩn hệ thống. Vui lòng bấm Chấm công để chụp lại ảnh và thử lại."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_checkin_card_button_42").assertIsDisplayed().performClick()
        assertEquals(1, retriedCount)

        // UTC server timestamp converts cleanly to Vietnam local time (+07:00) in dd/MM/yyyy format
        assertEquals("24/10/2026 01:11:04", formatIsoToVietnamDateTime("2026-10-23T18:11:04.125Z"))
    }

    @Test
    @Config(qualifiers = "w392dp-h900dp-xxhdpi")
    fun `attendance screen omits duplicate username under header and centers enlarged camera icon between button edge and text`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse()
                    .setResponseCode(404)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_att_hdr_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_att_saved_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "ui_att_anchor_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_att_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, anchorFile, prefsFile)

        val actor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "nobita6986",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Header shows "Ghi nhận Chấm công" without repeating actor.displayName ("nobita6986") underneath
        composeTestRule.onNodeWithText("Ghi nhận Chấm công").assertIsDisplayed()
        composeTestRule.onNodeWithText("nobita6986").assertDoesNotExist()

        // 2. Camera icon inside primary button is enlarged (~32dp) and centered midway between button left edge and centered label
        val density = composeTestRule.density.density
        val buttonBounds = composeTestRule.onNodeWithTag("primary_checkin_camera_button")
            .fetchSemanticsNode().boundsInRoot
        val iconBounds = composeTestRule.onNodeWithTag("primary_checkin_camera_icon", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val labelBounds = composeTestRule.onNodeWithTag("primary_checkin_camera_label", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        val iconWidthDp = (iconBounds.right - iconBounds.left) / density
        assertTrue("Expected enlarged camera icon (>= 30dp), got ${iconWidthDp}dp", iconWidthDp >= 30f)

        val gapFromButtonEdgePx = iconBounds.left - buttonBounds.left
        val gapToLabelPx = labelBounds.left - iconBounds.right
        assertTrue("Expected positive balanced gap (> 10px), got $gapFromButtonEdgePx", gapFromButtonEdgePx > 10f)
        assertTrue(
            "Expected camera icon centered midway between button left edge ($gapFromButtonEdgePx px) and text ($gapToLabelPx px)",
            abs(gapFromButtonEdgePx - gapToLabelPx) <= 2.5f
        )

        val buttonCenterX = (buttonBounds.left + buttonBounds.right) / 2f
        val labelCenterX = (labelBounds.left + labelBounds.right) / 2f
        assertTrue(
            "Expected button text horizontally centered (buttonCenter=$buttonCenterX, labelCenter=$labelCenterX)",
            abs(buttonCenterX - labelCenterX) <= 2.5f
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `all scope dashboard shows BC chuyen sau tab with bottom filter bar and loads lowercased wf04 team report without INVALID_FILTER`() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add(path)
                val url = request.requestUrl
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "99999999-8888-4777-8666-555555555555",
                                "display_name": "nobita6986",
                                "capabilities": [
                                  "entry_own",
                                  "entry_team",
                                  "catalog_master_manage",
                                  "reporting_team",
                                  "reporting_duplicate_cccd",
                                  "report_analytics_view"
                                ],
                                "scopes": [
                                  {
                                    "kind": "all",
                                    "reference": "all",
                                    "valid_from": "2026-01-01",
                                    "valid_to": null
                                  }
                                ],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/admin/catalog/teams") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "list": {
                                "authorization_date": "2026-10-24",
                                "include_inactive": true,
                                "search": "",
                                "page": 1,
                                "page_size": 100,
                                "total": 2,
                                "teams": [
                                  {"team_id": "t1", "code": "TEAM_1", "display_name": "Team 1", "active": true, "version": 1, "revision_count": 1},
                                  {"team_id": "t4", "code": "TEAM_4", "display_name": "Team 4", "active": true, "version": 1, "revision_count": 1}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/reporting/workforce-deep") -> {
                        val hasDateFilter = url?.queryParameter("from") != null && url.queryParameter("to") != null
                        val balanceJson = if (hasDateFilter) {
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
                            """{"applicable": false}"""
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
                                      "asOfDate": "2026-10-24",
                                      "eligibleEpisodeTotal": 1810,
                                      "onCount": 1497,
                                      "unconfirmedCount": 0,
                                      "offCount": 313,
                                      "unknownCount": 0,
                                      "futureEpisodeCount": 0
                                    },
                                    "waiting": {"placementRateOfWaiting": 0.0},
                                    "retention": {"checkpoints": {"d7": {"retentionRate": 0.91}, "d30": {"retentionRate": 0.84}}},
                                    "duration": {"allEverOn": {"avgOnDaysPerEpisode": 45.2}},
                                    "balance": $balanceJson,
                                    "dimensions": {
                                      "byTeam": {
                                        "eligibleEpisodeTotal": 1810,
                                        "buckets": [
                                          {"key": "__system_vendor__", "display": "Vendor", "eligibleEpisodeCount": 702, "onCount": 600, "unconfirmedCount": 0, "offCount": 102},
                                          {"key": "team_1", "display": "Team 1", "eligibleEpisodeCount": 271, "onCount": 230, "unconfirmedCount": 0, "offCount": 41},
                                          {"key": "team_4", "display": "Team 4", "eligibleEpisodeCount": 215, "onCount": 180, "unconfirmedCount": 0, "offCount": 35}
                                        ]
                                      },
                                      "byProject": {
                                        "eligibleEpisodeTotal": 1810,
                                        "buckets": [
                                          {"key": "prj_1", "display": "Luxshare Bắc Giang", "eligibleEpisodeCount": 520}
                                        ],
                                        "pagination": {"totalCount": 12, "hasMore": false, "nextCursor": null}
                                      },
                                      "byRecruiter": {
                                        "eligibleEpisodeTotal": 1810,
                                        "buckets": [
                                          {"key": "rec_1", "display": "Nguyễn Tuyển", "eligibleEpisodeCount": 95}
                                        ]
                                      },
                                      "byProvider": {
                                        "eligibleEpisodeTotal": 1810,
                                        "buckets": [
                                          {"key": "hrp", "display": "HRP", "eligibleEpisodeCount": 1108},
                                          {"key": "vendor", "display": "Vendor", "eligibleEpisodeCount": 702}
                                        ]
                                      }
                                    },
                                    "leaveReasons": {"byCategory": []}
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/reporting/team-report") -> {
                        val bKey = url?.queryParameter("bucket_key").orEmpty()
                        val hasDateFilter = url?.queryParameter("from") != null
                        val expectedTeam1Key = WorkReportsContract.encodeTeamBucketKey("TEAM_1")
                        val expectedVendorKey = WorkReportsContract.encodeTeamBucketKey("__system_vendor__")
                        // Strict backend behavior: lowercase team_1 -> 400 INVALID_FILTER; TEAM_4 in filtered period (0 hires) -> 400 INVALID_FILTER
                        when {
                            bKey == expectedTeam1Key -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "bucket": {"key": "$expectedTeam1Key", "display": "Team 1"},
                                      "report": {
                                        "recruitedTotal": ${if (hasDateFilter) 18 else 271},
                                        "byRecruiter": {"r1": {"key": "r1", "display": "Nguyễn Tuyển", "recruitedCount": ${if (hasDateFilter) 18 else 271}}},
                                        "byProject": {"p1": {"key": "p1", "display": "Luxshare Bắc Giang", "recruitedCount": ${if (hasDateFilter) 18 else 271}}},
                                        "byDate": {"2026-10-20": ${if (hasDateFilter) 18 else 271}}
                                      },
                                      "detail": {"total": ${if (hasDateFilter) 18 else 271}, "rows": [], "nextCursor": null}
                                    }
                                    """.trimIndent()
                                )
                            bKey == expectedVendorKey -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "bucket": {"key": "$expectedVendorKey", "display": "Vendor"},
                                      "report": {
                                        "recruitedTotal": ${if (hasDateFilter) 24 else 702},
                                        "byRecruiter": {"rv": {"key": "rv", "display": "Vendor Đại Lý", "recruitedCount": ${if (hasDateFilter) 24 else 702}}},
                                        "byProject": {"p2": {"key": "p2", "display": "Goertek Bắc Ninh", "recruitedCount": ${if (hasDateFilter) 24 else 702}}},
                                        "byProvider": {"vendor": {"key": "vendor", "display": "Vendor", "recruitedCount": ${if (hasDateFilter) 24 else 702}}},
                                        "byDate": {"2026-10-21": ${if (hasDateFilter) 24 else 702}}
                                      },
                                      "detail": {"total": ${if (hasDateFilter) 24 else 702}, "rows": [], "nextCursor": null}
                                    }
                                    """.trimIndent()
                                )
                            else -> MockResponse()
                                .setResponseCode(400)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"code":"INVALID_FILTER"}""")
                        }
                    }
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"groups":[],"total_groups":0,"total_entries":0,"page":1,"page_size":25,"has_more":false,"authorization_date":"2026-10-24","data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_all_dash_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "ui_all_saved_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "ui_all_anchor_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_all_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("valid_all_sid")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        vm.navigateTo(com.example.ui.MainDestination.DASHBOARD)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, anchorFile, prefsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value &&
                vm.generalOverview.value != null &&
                !vm.generalOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        // While standing on Tổng quát tab, catalog/teams and team-report must not be eagerly called
        assertNull(vm.teamReport.value)
        assertFalse(recordedPaths.any { it.startsWith("/api/admin/catalog/teams") })
        assertFalse(recordedPaths.any { it.startsWith("/api/reporting/team-report") })

        // 1. Dashboard shows exactly 2 tabs ("Tổng quát" and "Theo nhóm") and banner timeout is 3s
        assertEquals(3_000L, MiniBiViewModel.BANNER_AUTO_DISMISS_MS)
        composeTestRule.onNodeWithText("Tổng quát").assertIsDisplayed()
        composeTestRule.onNodeWithText("Theo nhóm").assertIsDisplayed()
        composeTestRule.onNodeWithText("BC chuyên sâu").assertDoesNotExist()
        composeTestRule.onNodeWithText("Báo cáo CCCD trùng").assertDoesNotExist()
        composeTestRule.onNodeWithText("Tỷ lệ đang làm: 82.7%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tỷ lệ vào làm", substring = true).assertDoesNotExist()
        val tab0Bounds = composeTestRule.onNodeWithTag("dashboard_tab_0").fetchSemanticsNode().boundsInRoot
        val tab1Bounds = composeTestRule.onNodeWithTag("dashboard_tab_1").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Top row tabs must have uniform height (tab0=${tab0Bounds.height}, tab1=${tab1Bounds.height})",
            abs(tab0Bounds.height - tab1Bounds.height) <= 1.5f
        )

        // 2. Refresh button + simple time filter presets sit BELOW the tab grid and fit within 360dp width without scroll
        val dashRight = composeTestRule.onNodeWithTag("dashboard_lazy_column").fetchSemanticsNode().boundsInRoot.right
        val tabGridBottom = composeTestRule.onNodeWithTag("dashboard_tab_grid").fetchSemanticsNode().boundsInRoot.bottom
        val filterBarBounds = composeTestRule.onNodeWithTag("dashboard_filter_bar").fetchSemanticsNode().boundsInRoot
        val refreshBounds = composeTestRule.onNodeWithTag("dashboard_refresh_button").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Filter & refresh bar (top=${filterBarBounds.top}) must sit below tab grid (bottom=$tabGridBottom)",
            filterBarBounds.top >= tabGridBottom - 1f
        )
        assertTrue("Refresh button must fit inside 360dp viewport", refreshBounds.right <= dashRight + 1f)
        for (preset in DashboardDatePreset.entries) {
            val chipBounds = composeTestRule.onNodeWithTag("dashboard_date_preset_${preset.key}")
                .assertIsDisplayed()
                .fetchSemanticsNode().boundsInRoot
            assertTrue("Preset ${preset.label} must fit inside 360dp viewport", chipBounds.right <= dashRight + 1f)
        }

        // 3. Project count uses pagination.totalCount (12), not pageSize (1)
        assertEquals(12, vm.generalOverview.value?.projectCount)

        // 4. Switch to "Theo nhóm" (dashboard_tab_1) -> lazily resolves catalog and loads Team 1 via canonical TEAM_1 code without INVALID_FILTER
        composeTestRule.onNodeWithTag("dashboard_tab_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.teamReportLoading.value && vm.teamReport.value != null
        }
        composeTestRule.waitForIdle()
        assertNull(vm.teamReportError.value)
        assertEquals("Team 1", vm.teamReport.value?.bucketDisplay)
        assertEquals(271, vm.teamReport.value?.totalRecruited)
        composeTestRule.onNodeWithTag("team_report_detail_card").assertIsDisplayed()

        // 5. Select "Tháng này" -> sends from & to to reporting endpoints and updates Team 1 + handles 0-hire Team 4 gracefully
        composeTestRule.onNodeWithTag("dashboard_date_preset_this-month").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.dashboardDatePreset.value == DashboardDatePreset.THIS_MONTH &&
                !vm.workforceLoading.value &&
                !vm.teamReportLoading.value &&
                vm.teamReport.value?.totalRecruited == 18
        }
        composeTestRule.waitForIdle()
        assertEquals(42, vm.generalOverview.value?.periodNewEpisodes)
        assertEquals(true, vm.generalOverview.value?.isPeriodFiltered)
        assertEquals(42, vm.generalOverview.value?.totalProfiles)
        assertEquals(38, vm.generalOverview.value?.workingCount)
        assertEquals(12, vm.generalOverview.value?.leftCount)
        assertEquals(2, vm.generalOverview.value?.projectCount)
        assertEquals(2, vm.generalOverview.value?.recruiterCount)
        assertEquals(2, vm.generalOverview.value?.activeHiringDays)
        assertTrue(recordedPaths.any { it.startsWith("/api/reporting/workforce-deep") && it.contains("from=") && it.contains("to=") })

        // Tapping Team 4 (0 new hires in Tháng này -> backend 400 INVALID_FILTER) renders 0-recruited Team 4 instead of error card
        composeTestRule.onNodeWithTag("team_bucket_chip_TEAM_4").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.teamReportLoading.value && vm.teamReport.value?.bucketDisplay == "Team 4"
        }
        composeTestRule.waitForIdle()
        assertNull(vm.teamReportError.value)
        assertEquals(0, vm.teamReport.value?.totalRecruited)
        assertEquals(180, vm.teamReport.value?.workingCount)

        // Switching back to Tab 0 ("Báo cáo tổng quát") renders period-filtered KPI cards instead of frozen cumulative 1810
        composeTestRule.onNodeWithTag("dashboard_tab_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("TUYỂN MỚI TRONG KỲ").assertIsDisplayed()
        composeTestRule.onNodeWithText("VÀO LÀM TRONG KỲ").assertIsDisplayed()
        composeTestRule.onNodeWithText("NGHỈ VIỆC TRONG KỲ").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `daily work report form keeps boolean switches separated from text and stacks action buttons cleanly on 360dp`() {
        val obligation = WorkReportObligationEntity(
            obligationId = "ob-daily-1",
            templateId = "tpl-daily",
            templateCode = "DAILY_REC",
            templateName = "Báo cáo công việc hằng ngày",
            periodType = "DAILY",
            periodKey = "2026-10-24",
            periodStartDate = "2026-10-24",
            periodEndDate = "2026-10-24",
            dueAtIso = "2026-10-24T10:00:00Z",
            isMandatory = true,
            obligationStatus = "ACTIVE",
            submissionId = null,
            submissionState = "NOT_STARTED",
            submissionVersion = null,
            obligationVersion = 1,
            schemaJsonRaw = "{}",
            payloadJsonRaw = "{}",
            latestReviewDecision = null,
            latestReviewReason = null,
            submittedAtIso = null
        )
        val sections = listOf(
            WorkReportSectionSpec(
                sectionKey = "s1",
                label = "7h30-9h30",
                description = null,
                sortOrder = 1,
                fields = listOf(
                    WorkReportFieldSpec(
                        fieldKey = "f1",
                        sectionKey = "s1",
                        sortOrder = 1,
                        label = "Hỗ trợ nhân viên quản lý đón và tập trung lao động",
                        description = null,
                        fieldType = "boolean",
                        required = true,
                        defaultValue = "false"
                    ),
                    WorkReportFieldSpec(
                        fieldKey = "f2",
                        sectionKey = "s1",
                        sortOrder = 2,
                        label = "Live 1H quá trình đón lao động, phổ biến và phỏng vấn người lao động",
                        description = null,
                        fieldType = "boolean",
                        required = true,
                        defaultValue = "false"
                    )
                )
            ),
            WorkReportSectionSpec(
                sectionKey = "s2",
                label = "16h00-17h00",
                description = null,
                sortOrder = 2,
                fields = listOf(
                    WorkReportFieldSpec(
                        fieldKey = "f3",
                        sectionKey = "s2",
                        sortOrder = 1,
                        label = "Vào link Báo cáo công việc hàng ngày; tổng hợp danh sách lao động hẹn PV ngày mai.",
                        description = null,
                        fieldType = "boolean",
                        required = true,
                        defaultValue = "true"
                    )
                )
            )
        )

        var savedDraftPayload: JSONObject? = null
        var submittedFinalPayload: JSONObject? = null
        var cancelled = false

        composeTestRule.setContent {
            MyApplicationTheme {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    DynamicWorkReportFormCard(
                        obligation = obligation,
                        sections = sections,
                        canSubmit = true,
                        onCancel = { cancelled = true },
                        onSaveDraft = { savedDraftPayload = it },
                        onSubmitFinal = { submittedFinalPayload = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val cardBounds = composeTestRule.onNodeWithTag("dynamic_work_report_form_card")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        // 1. Every boolean Switch strictly stays to the right of its text label (zero overlap) and inside the card border
        for (key in listOf("f1", "f2", "f3")) {
            val labelBounds = composeTestRule.onNodeWithTag("dynamic_label_$key", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
            val switchBounds = composeTestRule.onNodeWithTag("dynamic_field_$key", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
            assertTrue("Expected non-zero label width for $key", labelBounds.width > 50f)
            assertTrue("Expected non-zero switch width for $key", switchBounds.width > 30f)
            assertTrue(
                "Switch $key (left=${switchBounds.left}) must not overlap label (right=${labelBounds.right})",
                switchBounds.left >= labelBounds.right + 4f
            )
            assertTrue(
                "Switch $key (right=${switchBounds.right}) must fit inside form card (right=${cardBounds.right})",
                switchBounds.right <= cardBounds.right - 8f
            )
        }

        // 2. Action buttons are stacked cleanly across 2 rows without multi-line text wrapping
        composeTestRule.onNodeWithTag("cancel_edit_report_button").performScrollTo()
        composeTestRule.waitForIdle()

        val submitBounds = composeTestRule.onNodeWithTag("submit_final_report_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val draftBounds = composeTestRule.onNodeWithTag("save_draft_report_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val cancelBounds = composeTestRule.onNodeWithTag("cancel_edit_report_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Primary 'Nộp báo cáo' row (bottom=${submitBounds.bottom}) must sit above secondary row (top=${draftBounds.top})",
            draftBounds.top >= submitBounds.bottom
        )
        assertTrue(
            "Secondary 'Lưu nháp' and 'Đóng' buttons must sit side-by-side without overlapping",
            cancelBounds.left >= draftBounds.right + 4f
        )
        assertTrue(
            "Secondary buttons must have uniform single-line height (draft=${draftBounds.height}, cancel=${cancelBounds.height})",
            kotlin.math.abs(draftBounds.height - cancelBounds.height) <= 2f
        )
        assertTrue("Submit button must stay single-line compact (${submitBounds.height}px)", submitBounds.height <= 185f)
        assertTrue("Draft button must stay single-line compact (${draftBounds.height}px)", draftBounds.height <= 175f)
        assertTrue("Cancel button must stay single-line compact (${cancelBounds.height}px)", cancelBounds.height <= 175f)

        // 3. Actions remain interactive and produce accurate JSON payloads
        composeTestRule.onNodeWithTag("dynamic_field_f1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("save_draft_report_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, savedDraftPayload?.optBoolean("f1"))

        composeTestRule.onNodeWithTag("submit_final_report_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, submittedFinalPayload?.optBoolean("f1"))
        assertEquals(false, submittedFinalPayload?.optBoolean("f2"))
        assertEquals(true, submittedFinalPayload?.optBoolean("f3"))

        composeTestRule.onNodeWithTag("cancel_edit_report_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(cancelled)
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun `t1 new entry form - CCCD-first lookup with leading zeros, requires full name for new profile, and renders separate profile save vs photo upload status cards`() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-10-25",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án 1"}],
                                "recruiters": [
                                  {
                                    "recruiter_id": "$recruiterUuid",
                                    "display_name": "Nguyễn Tuyển Dụng",
                                    "personnel_code": "HRP001",
                                    "provider_type": "hrp",
                                    "label": "Nguyễn Tuyển Dụng (HRP001)"
                                  }
                                ],
                                "banks": [],
                                "labor_types": [
                                  {"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 10}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_t1_cccd_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_t1_cccd_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-3333-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        var retryClickedCount = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileAndPhotoSyncStatusCards(
                        profileSaveStatusMessage = "Đã đẩy chính thức 1 hồ sơ NLĐ lên hệ thống. Mã NLĐ: HRP0088",
                        photoUploadStatusMessage = "Tải ảnh đính kèm: thành công 0/1, lỗi 1 tệp. Bấm Thử lại để gửi tiếp.",
                        backgroundUploadActiveCount = 0,
                        hasFailedBackgroundUploads = true,
                        onRetryFailedUploads = { retryClickedCount++ }
                    )
                    DirectEntryNewWorkersScreen(
                        actor = actor,
                        viewModel = vm,
                        onNavigateToWorkersList = {},
                        onBackToDashboard = {}
                    )
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Verify separate status cards for profile save vs photo upload and retry button
        composeTestRule.onNodeWithTag("profile_save_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trạng thái lưu hồ sơ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_upload_status_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trạng thái tải ảnh").assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_photo_upload_button").assertIsDisplayed().performClick()
        assertEquals(1, retryClickedCount)

        // 2. IDLE state before CCCD: Step 2 & Personal Info are hidden and Save stays disabled
        composeTestRule.onNodeWithText("Số CCCD (12 chữ số) *").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // 3. Enter 12-digit CCCD with leading zero -> lookup resolves NOT_FOUND -> reveals Personal Info & Step 2
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)

        composeTestRule.onNodeWithText("NLĐ 1: CCCD 079095008811").assertIsDisplayed()
        composeTestRule.onNodeWithText("Họ và tên *").assertIsDisplayed()
        val cccdTop = composeTestRule.onNodeWithTag("row_1_cccd").getBoundsInRoot().top
        val fullNameTop = composeTestRule.onNodeWithTag("row_1_full_name").getBoundsInRoot().top
        val projectTop = composeTestRule.onNodeWithTag("row_1_project").getBoundsInRoot().top
        assertTrue("Expected CCCD ($cccdTop) above Full Name ($fullNameTop)", cccdTop < fullNameTop)
        assertTrue("Expected Full Name ($fullNameTop) above Project ($projectTop)", fullNameTop < projectTop)

        // 4. Complete Step 2 (project + provider auto-selects recruiter) -> still disabled while fullName is blank
        composeTestRule.onNodeWithTag("row_1_project").performClick()
        composeTestRule.onNodeWithText("Dự án 1").performClick()
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // 5. Fill mandatory fullName for NOT_FOUND -> Save enables cleanly
        composeTestRule.onNodeWithTag("row_1_full_name").performTextInput("Nguyễn Văn Mới")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NLĐ 1: Nguyễn Văn Mới").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsEnabled()
        composeTestRule.onNodeWithText("worker-profile/1.2").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w480dp-h2400dp")
    fun `dashboard cccd review tab and batch submission history timestamp render and resolve cleanly`() {
        val entryId = "33333333-4444-4555-8666-777777777777"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/cccd-review") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope_kind": "own",
                              "status_filter": "NEEDS_REVIEW",
                              "limit": 25,
                              "offset": 0,
                              "total_count": 1,
                              "summary": {
                                "total_count": 4,
                                "needs_review_count": 1,
                                "mismatch_count": 1,
                                "qr_unreadable_count": 0,
                                "pending_count": 0,
                                "matched_initial_count": 2,
                                "resolved_count": 1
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
                    path.startsWith("/api/direct-entry/submissions") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "items": [
                                {
                                  "submission_id": "99999999-8888-4777-8666-555555555555",
                                  "state": "SUBMITTED",
                                  "version": 1,
                                  "entry_count": 3,
                                  "created_at": "2026-10-25T10:24:00Z",
                                  "updated_at": "2026-10-25T10:25:00Z",
                                  "submitted_at": "2026-10-25T10:24:00Z",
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
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"groups":[],"total_groups":0,"total_entries":0,"page":1,"page_size":25,"has_more":false,"authorization_date":"2026-10-25","data":[],"items":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_cccd_rev_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_cccd_rev_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-3333-4333-8444-555555555555",
            displayName = "Nguyễn Tuyển Dụng",
            capabilities = listOf("entry_read", "submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited", "uploader")
        )

        val activeScreen = androidx.compose.runtime.mutableStateOf("DASHBOARD")
        composeTestRule.setContent {
            MyApplicationTheme {
                when (activeScreen.value) {
                    "DASHBOARD" -> com.example.ui.screens.DashboardScreen(
                        actor = actor,
                        viewModel = vm
                    )
                    "WORKERS" -> WorkersAndDirectEntryScreen(
                        actor = actor,
                        viewModel = vm,
                        onBackToDashboard = {}
                    )
                }
            }
        }

        // 1. Verify Dashboard shows only 2 tabs ("Tổng quát" and "Theo nhóm") and omits "Chuẩn hoá thông tin NLĐ", while ViewModel still loads CCCD review queue on demand
        composeTestRule.onNodeWithText("Chuẩn hoá thông tin NLĐ").assertDoesNotExist()
        composeTestRule.runOnIdle { vm.refreshCccdReviewQueue() }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.cccdReviewPage.value != null
        }
        composeTestRule.waitForIdle()
        assertEquals(1, vm.cccdReviewPage.value?.rows?.size)

        // 2. Switch to Workers screen -> "uploader" tab is omitted from visible worker tabs
        composeTestRule.runOnIdle { activeScreen.value = "WORKERS" }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_recruited").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_uploader").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w480dp-h1600dp")
    fun `work reports screen moves overdue obligations to history with red badges and read-only viewer while keeping past-due REJECTED editable`() {
        val idOverdueNotStarted = "33333333-bbbb-4222-8333-cccc44440001"
        val idOverdueDraft = "33333333-bbbb-4222-8333-cccc44440002"
        val idRejectedPastDue = "33333333-bbbb-4222-8333-cccc44440003"
        val templateId = "dddd1111-eeee-4222-8333-ffff44445555"
        val schemaJson = """
            {
              "contract_version": "work-report-schema/1.0",
              "sections": [{"section_key": "kpi", "label": "KPI Tuyển dụng", "sort_order": 1}],
              "fields": [{"field_key": "calls_made", "section_key": "kpi", "field_type": "integer", "label": "Số cuộc gọi", "required": true, "sort_order": 1}]
            }
        """.trimIndent()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/work-reports/obligations" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": [
                                {
                                  "obligation_id": "$idOverdueNotStarted",
                                  "template_id": "$templateId",
                                  "template_code": "DAILY_REC",
                                  "template_name": "Báo cáo ngày 20/10",
                                  "period_type": "DAILY",
                                  "period_key": "2026-10-20",
                                  "period_start_date": "2026-10-20",
                                  "period_end_date": "2026-10-20",
                                  "due_at": "2026-10-20T17:00:00Z",
                                  "is_mandatory": true,
                                  "obligation_status": "ACTIVE",
                                  "is_overdue": true,
                                  "submission_id": null,
                                  "submission_state": "NOT_STARTED",
                                  "submission_version": null,
                                  "version": 1,
                                  "schema_json": $schemaJson
                                },
                                {
                                  "obligation_id": "$idOverdueDraft",
                                  "template_id": "$templateId",
                                  "template_code": "DAILY_REC",
                                  "template_name": "Báo cáo ngày 21/10",
                                  "period_type": "DAILY",
                                  "period_key": "2026-10-21",
                                  "period_start_date": "2026-10-21",
                                  "period_end_date": "2026-10-21",
                                  "due_at": "2026-10-21T17:00:00Z",
                                  "is_mandatory": true,
                                  "obligation_status": "ACTIVE",
                                  "is_overdue": true,
                                  "submission_id": "99991111-2222-4333-8444-555566660002",
                                  "submission_state": "DRAFT",
                                  "submission_version": 1,
                                  "version": 1,
                                  "schema_json": $schemaJson
                                },
                                {
                                  "obligation_id": "$idRejectedPastDue",
                                  "template_id": "$templateId",
                                  "template_code": "DAILY_REC",
                                  "template_name": "Báo cáo cần sửa lại",
                                  "period_type": "DAILY",
                                  "period_key": "2020-01-01",
                                  "period_start_date": "2020-01-01",
                                  "period_end_date": "2020-01-01",
                                  "due_at": "2020-01-01T00:00:00Z",
                                  "is_mandatory": true,
                                  "obligation_status": "ACTIVE",
                                  "is_overdue": false,
                                  "submission_id": "99991111-2222-4333-8444-555566660003",
                                  "submission_state": "REJECTED",
                                  "submission_version": 2,
                                  "version": 1,
                                  "schema_json": $schemaJson
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    path == "/api/work-reports/obligations/$idOverdueDraft" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "obligation": {
                                  "obligation_id": "$idOverdueDraft",
                                  "template_id": "$templateId",
                                  "period_type": "DAILY",
                                  "period_key": "2026-10-21",
                                  "period_start_date": "2026-10-21",
                                  "period_end_date": "2026-10-21",
                                  "due_at": "2026-10-21T17:00:00Z",
                                  "is_mandatory": true,
                                  "obligation_status": "ACTIVE",
                                  "is_overdue": true,
                                  "version": 1
                                },
                                "template": {
                                  "template_code": "DAILY_REC",
                                  "display_name": "Báo cáo ngày 21/10",
                                  "schema_json": $schemaJson
                                },
                                "submission": {
                                  "submission_id": "99991111-2222-4333-8444-555566660002",
                                  "state": "DRAFT",
                                  "version": 1,
                                  "draft_payload_json": {"calls_made": 18}
                                },
                                "revisions": [],
                                "latest_review_event": null
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/work-reports/obligations/$idRejectedPastDue" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "obligation": {
                                  "obligation_id": "$idRejectedPastDue",
                                  "template_id": "$templateId",
                                  "period_type": "DAILY",
                                  "period_key": "2020-01-01",
                                  "period_start_date": "2020-01-01",
                                  "period_end_date": "2020-01-01",
                                  "due_at": "2020-01-01T00:00:00Z",
                                  "is_mandatory": true,
                                  "obligation_status": "ACTIVE",
                                  "is_overdue": false,
                                  "version": 1
                                },
                                "template": {
                                  "template_code": "DAILY_REC",
                                  "display_name": "Báo cáo cần sửa lại",
                                  "schema_json": $schemaJson
                                },
                                "submission": {
                                  "submission_id": "99991111-2222-4333-8444-555566660003",
                                  "state": "REJECTED",
                                  "version": 2,
                                  "draft_payload_json": {"calls_made": 9}
                                },
                                "revisions": [],
                                "latest_review_event": {"decision": "REJECTED", "reason": "Cần cập nhật lại"}
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ui_wr_overdue_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ui_wr_overdue_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-3333-4333-8444-555555555555",
            displayName = "Nguyễn Tuyển Dụng",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.WorkReportsScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workReportsLoading.value && vm.workReports.value.size == 3
        }
        composeTestRule.waitForIdle()

        // 1. Active tab ("Cần nộp") contains ONLY the REJECTED obligation, not overdue items
        composeTestRule.onNodeWithTag("work_reports_subtab_obligations").assertIsDisplayed()
        composeTestRule.onNodeWithTag("work_reports_subtab_history").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cần nộp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã nộp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo cần sửa lại").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo ngày 20/10").assertDoesNotExist()
        composeTestRule.onNodeWithText("Báo cáo ngày 21/10").assertDoesNotExist()

        // REJECTED obligation with past due_at remains editable when opened
        composeTestRule.onNodeWithTag("open_edit_report_$idRejectedPastDue").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("submit_final_report_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_draft_report_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cancel_edit_report_button").performClick()
        composeTestRule.waitForIdle()

        // 2. Switch to History tab ("Đã lưu / Đã nộp (3)") -> shows overdue badges and read-only form viewer
        composeTestRule.onNodeWithTag("work_reports_subtab_history").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Quá hạn · Chưa nộp").assertIsDisplayed()
        composeTestRule.onNodeWithText("Quá hạn · Bản nháp chưa nộp").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_edit_report_$idOverdueNotStarted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_edit_report_$idOverdueDraft").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.editingObligation.value?.obligationId == idOverdueDraft &&
                vm.editingObligation.value?.payloadJsonRaw?.contains("18") == true
        }
        composeTestRule.waitForIdle()

        // Form is open in read-only mode: shows overdue banner, hides save/submit buttons, keeps close button
        composeTestRule.onNodeWithTag("overdue_readonly_form_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_final_report_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_draft_report_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cancel_edit_report_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xxhdpi")
    fun `attendance screen defaults to Cham cong tab, hides Duyet nghi tab for non-approver, and supports Xin nghi create and withdraw flow`() {
        val actorId = "11111111-2222-4333-8444-555555555555"
        val createdRequestId = "cccc1111-2222-4333-8444-555555555555"
        var hasCreatedRequest = false
        var currentStatus = "PENDING"
        val capturedCreatePayloads = CopyOnWriteArrayList<JSONObject>()
        val capturedWithdrawPayloads = CopyOnWriteArrayList<JSONObject>()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/leave/me") -> {
                        val requestsJson = if (hasCreatedRequest) {
                            """
                            [
                              {
                                "request_id": "$createdRequestId",
                                "app_user_id": "$actorId",
                                "requester": {
                                  "app_user_id": "$actorId",
                                  "display_name": "Nhân viên Tuyển dụng",
                                  "personnel_code": "NV-101",
                                  "account_enabled": true
                                },
                                "status": "$currentStatus",
                                "pay_treatment": "PAID_LEAVE",
                                "employment_status_snapshot": "OFFICIAL",
                                "unit_kind_snapshot": "RECRUITMENT",
                                "profile_configured_at_submit": true,
                                "requested_units": 1,
                                "reason": "Đi khám bệnh buổi sáng",
                                "route_kind": "TEAM_LEADER",
                                "routed_team_name": "Team Miền Bắc",
                                "submitted_at": "2026-10-27T02:00:00Z",
                                "row_version": 2,
                                "days": [
                                  {
                                    "request_day_id": "day-am-1",
                                    "leave_date": "2026-10-28",
                                    "session_code": "AM",
                                    "half_day_units": 1,
                                    "is_active": true
                                  }
                                ],
                                "allocations": []
                              }
                            ]
                            """.trimIndent()
                        } else {
                            "[]"
                        }
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "as_of_date": "2026-10-27",
                                "leave_year": 2026,
                                "account": {
                                  "app_user_id": "$actorId",
                                  "display_name": "Nhân viên Tuyển dụng",
                                  "personnel_code": "NV-101",
                                  "account_enabled": true
                                },
                                "authority": {
                                  "app_user_id": "$actorId",
                                  "is_shared_non_employee": false,
                                  "is_full_admin": false,
                                  "is_bod": false,
                                  "is_hr_operator": false,
                                  "is_hr_report_viewer": false,
                                  "is_team_leader": false,
                                  "is_department_approver": false,
                                  "can_submit_request": true,
                                  "can_approve_requests": false,
                                  "can_view_monthly_report": false,
                                  "can_manage_config": false
                                },
                                "routing": {
                                  "route_kind": "TEAM_LEADER",
                                  "unit_kind": "RECRUITMENT",
                                  "team_name": "Team Miền Bắc",
                                  "profile_configured": true
                                },
                                "policy": {"annual_base_units": 24, "monthly_accrual_units": 2, "row_version": 1},
                                "balance": {
                                  "leave_year": 2026,
                                  "as_of_date": "2026-10-27",
                                  "has_profile": true,
                                  "profile_configured": true,
                                  "employment_status": "OFFICIAL",
                                  "unit_kind": "RECRUITMENT",
                                  "available_units": 12,
                                  "total_granted_units": 16,
                                  "lots": []
                                },
                                "requests": $requestsJson,
                                "ledger_entries": []
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/leave/requests" && request.method == "POST" -> {
                        capturedCreatePayloads.add(JSONObject(request.body.readUtf8()))
                        hasCreatedRequest = true
                        currentStatus = "PENDING"
                        MockResponse().setResponseCode(201).setBody(
                            """{"ok":true,"data":{"request_id":"$createdRequestId","status":"PENDING","requested_units":1,"row_version":2,"replayed":false}}"""
                        )
                    }
                    path == "/api/leave/requests/$createdRequestId/withdraw" && request.method == "POST" -> {
                        capturedWithdrawPayloads.add(JSONObject(request.body.readUtf8()))
                        currentStatus = "WITHDRAWN"
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"request_id":"$createdRequestId","status":"WITHDRAWN","row_version":3,"replayed":false}}"""
                        )
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val cookieFile = File(app.cacheDir, "leave_non_approver_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "leave_non_approver_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = actorId,
            displayName = "Nhân viên Tuyển dụng",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.myLeaveLoading.value && vm.myLeaveSummary.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Default tab is "Chấm công", "Xin nghỉ" is visible, and "Duyệt nghỉ" is hidden for non-approver
        composeTestRule.onNodeWithTag("attendance_tab_checkin").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_tab_leave_request").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_tab_leave_approval").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ghi nhận Chấm công").assertIsDisplayed()

        // 2. Switch to "Xin nghỉ" tab -> displays create form at top (FIFO) and compact year switcher without future year
        composeTestRule.onNodeWithTag("attendance_tab_leave_request").performClick()
        composeTestRule.waitForIdle()

        val currentViYear = com.example.data.LeaveContract.currentVietnamLeaveYear()
        composeTestRule.onNodeWithTag("leave_year_chip_$currentViYear").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leave_year_chip_${currentViYear - 1}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leave_year_chip_${currentViYear + 1}").assertDoesNotExist()

        val fullBounds = composeTestRule.onNodeWithTag("leave_draft_session_FULL_0").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val amBounds = composeTestRule.onNodeWithTag("leave_draft_session_AM_0").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val pmBounds = composeTestRule.onNodeWithTag("leave_draft_session_PM_0").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(fullBounds.top, amBounds.top, 2f)
        assertEquals(fullBounds.top, pmBounds.top, 2f)
        assertTrue("Expected compact session row height, got ${fullBounds.height}", fullBounds.height < 140f)

        composeTestRule.onNodeWithTag("leave_request_lazy_column")
            .performScrollToNode(hasTestTag("leave_balance_summary_card"))
        composeTestRule.onNodeWithTag("leave_balance_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("6 ngày").assertIsDisplayed()

        // Select half-day morning ("AM"), select leave type ("SICK"), set date & reason, and submit
        composeTestRule.onNodeWithTag("leave_request_lazy_column")
            .performScrollToNode(hasTestTag("leave_create_form_card"))
        composeTestRule.onNodeWithTag("leave_draft_date_input_0").performTextReplacement("2026-10-28")
        composeTestRule.onNodeWithTag("leave_draft_session_AM_0").performClick()
        composeTestRule.onNodeWithTag("leave_draft_type_SICK_0").performClick()
        composeTestRule.onNodeWithTag("leave_reason_input").performTextReplacement("Đi khám bệnh buổi sáng")
        composeTestRule.onNodeWithTag("leave_submit_request_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.leaveMutationBusy.value &&
                !vm.myLeaveLoading.value &&
                vm.myLeaveSummary.value?.requests?.size == 1
        }
        composeTestRule.waitForIdle()

        assertEquals(1, capturedCreatePayloads.size)
        val createJson = capturedCreatePayloads.single()
        assertEquals("Đi khám bệnh buổi sáng", createJson.getString("reason"))
        assertEquals("AM", createJson.getJSONArray("days").getJSONObject(0).getString("session_code"))
        assertEquals("SICK", createJson.getJSONArray("days").getJSONObject(0).getString("leave_type"))

        // 3. Withdraw pending request from history
        composeTestRule.onNodeWithTag("leave_request_lazy_column")
            .performScrollToNode(hasTestTag("leave_withdraw_btn_$createdRequestId"))
        composeTestRule.onNodeWithTag("leave_withdraw_btn_$createdRequestId").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("leave_withdraw_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leave_withdraw_reason_input").performTextReplacement("Đã thu xếp xong")
        composeTestRule.onNodeWithTag("leave_withdraw_confirm_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.leaveMutationBusy.value &&
                !vm.myLeaveLoading.value &&
                vm.myLeaveSummary.value?.requests?.firstOrNull()?.status == "WITHDRAWN"
        }
        composeTestRule.waitForIdle()

        assertEquals(1, capturedWithdrawPayloads.size)
        val withdrawJson = capturedWithdrawPayloads.single()
        assertEquals(2, withdrawJson.getInt("expected_row_version"))
        assertEquals("Đã thu xếp xong", withdrawJson.getString("reason"))
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xxhdpi")
    fun `attendance screen shows Duyet nghi tab for approver and executes approve and reject with required reason`() {
        val approverId = "99999999-2222-4333-8444-555555555555"
        val subordinateId = "11111111-2222-4333-8444-555555555555"
        val reqId = "dddd1111-2222-4333-8444-555555555555"
        var currentStatus = "PENDING"
        var currentRowVersion = 4
        val capturedDecisions = CopyOnWriteArrayList<JSONObject>()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/leave/me") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "as_of_date": "2026-10-27",
                            "leave_year": 2026,
                            "account": {"app_user_id": "$approverId", "display_name": "Team Leader Bắc", "account_enabled": true},
                            "authority": {
                              "app_user_id": "$approverId",
                              "is_shared_non_employee": false,
                              "is_full_admin": false,
                              "is_bod": false,
                              "is_hr_operator": false,
                              "is_hr_report_viewer": false,
                              "is_team_leader": true,
                              "is_department_approver": false,
                              "can_submit_request": true,
                              "can_approve_requests": true,
                              "can_view_monthly_report": false,
                              "can_manage_config": false
                            },
                            "routing": {"route_kind": "ADMIN_BOD_DIRECT", "unit_kind": "RECRUITMENT", "profile_configured": true},
                            "policy": {"annual_base_units": 24, "monthly_accrual_units": 2, "row_version": 1},
                            "balance": {
                              "leave_year": 2026,
                              "as_of_date": "2026-10-27",
                              "has_profile": true,
                              "profile_configured": true,
                              "employment_status": "OFFICIAL",
                              "unit_kind": "RECRUITMENT",
                              "available_units": 16,
                              "total_granted_units": 20,
                              "lots": []
                            },
                            "requests": [],
                            "ledger_entries": []
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/leave/approvals/$reqId/decision" && request.method == "POST" -> {
                        val payload = JSONObject(request.body.readUtf8())
                        capturedDecisions.add(payload)
                        val dec = payload.getString("decision")
                        currentStatus = if (dec == "REJECT") "REJECTED" else "APPROVED"
                        currentRowVersion += 1
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"request_id":"$reqId","status":"$currentStatus","row_version":$currentRowVersion,"replayed":false}}"""
                        )
                    }
                    path.startsWith("/api/leave/approvals") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "as_of_date": "2026-10-27",
                            "status_filter": "PENDING",
                            "total": 1,
                            "limit": 50,
                            "offset": 0,
                            "items": [
                              {
                                "request_id": "$reqId",
                                "app_user_id": "$subordinateId",
                                "requester": {
                                  "app_user_id": "$subordinateId",
                                  "display_name": "Trần Nhân Viên",
                                  "personnel_code": "NV-205",
                                  "account_enabled": true
                                },
                                "status": "$currentStatus",
                                "pay_treatment": "PAID_LEAVE",
                                "employment_status_snapshot": "OFFICIAL",
                                "unit_kind_snapshot": "RECRUITMENT",
                                "profile_configured_at_submit": true,
                                "requested_units": 2,
                                "reason": "Nghỉ phép về quê",
                                "route_kind": "TEAM_LEADER",
                                "routed_team_name": "Team Miền Bắc",
                                "submitted_at": "2026-10-27T02:10:00Z",
                                "row_version": $currentRowVersion,
                                "days": [
                                  {
                                    "request_day_id": "d-full-1",
                                    "leave_date": "2026-10-30",
                                    "session_code": "FULL",
                                    "half_day_units": 2,
                                    "is_active": true
                                  }
                                ],
                                "allocations": []
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val cookieFile = File(app.cacheDir, "leave_approver_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "leave_approver_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = approverId,
            displayName = "Team Leader Bắc",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("team", "TEAM_NORTH", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.myLeaveLoading.value && vm.myLeaveSummary.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Approver sees "Duyệt nghỉ" tab and switches to it
        composeTestRule.onNodeWithTag("attendance_tab_leave_approval").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.leaveInboxLoading.value && vm.leaveApprovalInbox.value?.items?.size == 1
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Trần Nhân Viên").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leave_reject_btn_$reqId").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // 2. Reject with >2000 character reason displays validation error and does not call backend
        composeTestRule.onNodeWithTag("leave_decision_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leave_decision_reason_input").performTextReplacement("x".repeat(2001))
        composeTestRule.onNodeWithTag("leave_decision_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("leave_decision_dialog_error").assertIsDisplayed()
        assertTrue(capturedDecisions.isEmpty())

        // 3. Enter valid rejection reason and confirm -> sends REJECT, expected_row_version = 4, and idempotency_key
        composeTestRule.onNodeWithTag("leave_decision_reason_input").performTextReplacement("Nhóm đang cao điểm tuyển dụng")
        composeTestRule.onNodeWithTag("leave_decision_confirm_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.leaveMutationBusy.value &&
                !vm.leaveInboxLoading.value &&
                capturedDecisions.size == 1
        }
        composeTestRule.waitForIdle()

        val decisionPayload = capturedDecisions.single()
        assertEquals("REJECT", decisionPayload.getString("decision"))
        assertEquals(4, decisionPayload.getInt("expected_row_version"))
        assertEquals("Nhóm đang cao điểm tuyển dụng", decisionPayload.getString("reason"))
        assertTrue(decisionPayload.getString("idempotency_key").startsWith("leave-decision-"))
    }

    // -------------------------------------------------------------------------
    // Salary Advance (Ứng lương QLDA) UI & E2E Flow Tests
    // -------------------------------------------------------------------------
    @Test
    fun `salary advance button - hidden for non-QLDA and displayed strictly between worker_scope_grid and worker_search_input for QLDA`() {
        var isPmOnServer = false
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/salary-advance/context" -> MockResponse().setResponseCode(200).setBody(
                        if (isPmOnServer) {
                            """
                            {
                              "ok": true,
                              "data": {
                                "app_user_id": "pm-user-01",
                                "display_name": "QLDA Kiểm Thử",
                                "authorization_date": "2026-10-30",
                                "is_full_admin": false,
                                "is_bod": false,
                                "is_project_manager": true,
                                "is_project_accountant": false,
                                "is_supervisory_viewer": false,
                                "managed_projects": [
                                  {
                                    "project_id": "PRJ_01",
                                    "display_name": "Dự án QLDA 01",
                                    "active": true,
                                    "has_active_accountant": true,
                                    "accountant_user_id": "acc-1",
                                    "accountant_display_name": "KT 1"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        } else {
                            """
                            {
                              "ok": true,
                              "data": {
                                "app_user_id": "acc-user-01",
                                "display_name": "Kế Toán Kiểm Thử",
                                "authorization_date": "2026-10-30",
                                "is_full_admin": false,
                                "is_bod": false,
                                "is_project_manager": false,
                                "is_project_accountant": true,
                                "is_supervisory_viewer": false,
                                "managed_projects": []
                              }
                            }
                            """.trimIndent()
                        }
                    )
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"effective_date":"2026-10-30","projects":[],"recruiters":[],"banks":[],"labor_types":[]}"""
                    )
                    path.startsWith("/api/direct-entry/workers") -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"rows":[],"has_more":false,"next_cursor":null,"summary":{"total_workers":0,"project_count":0,"recruiter_count":0}}"""
                    )
                    path.startsWith("/api/direct-entry/worker-profiles/") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "text/html")
                        .setBody("<html>404 Not Found</html>")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "sa_btn_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "sa_btn_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val currentActorState = androidx.compose.runtime.mutableStateOf(
            AppActor(
                appUserId = "acc-user-01",
                displayName = "Kế Toán Kiểm Thử",
                capabilities = listOf("entry_read"),
                scopes = listOf(ActorScope("project", "PRJ_01", "2026-01-01", null)),
                selfRecruiterSuggestion = null,
                allowedWorkerTabs = listOf("managed")
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = currentActorState.value,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceContextLoading.value && vm.salaryAdvanceContext.value != null
        }
        composeTestRule.waitForIdle()

        // Non-QLDA (even if Accountant) must NOT see the Ứng lương button
        composeTestRule.onNodeWithTag("salary_advance_open_button").assertDoesNotExist()

        // Switch to QLDA actor and reload context
        isPmOnServer = true
        val pmActorForButton = AppActor(
            appUserId = "pm-user-01",
            displayName = "QLDA Kiểm Thử",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("project", "PRJ_01", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed")
        )
        currentActorState.value = pmActorForButton
        vm.loadSalaryAdvanceContextIfNeeded(force = true, actor = pmActorForButton)

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.salaryAdvanceContext.value?.isProjectManager == true
        }
        composeTestRule.waitForIdle()

        val scopeGridBounds = composeTestRule.onNodeWithTag("worker_scope_grid")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val salaryAdvanceBtnBounds = composeTestRule.onNodeWithTag("salary_advance_open_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val searchInputBounds = composeTestRule.onNodeWithTag("worker_search_input")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Nút Ứng lương phải nằm ngay dưới hàng phạm vi nhân sự",
            salaryAdvanceBtnBounds.top >= scopeGridBounds.bottom - 1f
        )
        assertTrue(
            "Nút Ứng lương phải nằm ngay trên ô tìm kiếm NLĐ",
            salaryAdvanceBtnBounds.bottom <= searchInputBounds.top + 1f
        )
    }

    @Test
    fun `salary advance worker picker - loads more without search, skips empty fallback on blank search, and reloads on clear and refresh`() {
        val capturedWorkerPaths = java.util.concurrent.CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/salary-advance/context" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "app_user_id": "pm-picker-01",
                            "display_name": "QLDA Kiểm Thử",
                            "authorization_date": "2026-12-18",
                            "is_full_admin": false,
                            "is_bod": false,
                            "is_project_manager": true,
                            "is_project_accountant": false,
                            "is_supervisory_viewer": false,
                            "managed_projects": [
                              {"project_id": "PRJ_01", "display_name": "Dự án 1", "active": true, "has_active_accountant": true},
                              {"project_id": "PRJ_EMPTY", "display_name": "Dự án Trống", "active": true, "has_active_accountant": true}
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/salary-advance/projects/PRJ_01/workers?") -> {
                        capturedWorkerPaths.add(path)
                        when {
                            path.contains("cursor=c1") -> MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"project_id":"PRJ_01","has_more":false,"next_cursor":null,"workers":[{"worker_entry_id":"w-2","employee_code":"hrp-2","display_name":"Trần Văn Hai","employment_status":"ON","first_work_date":"2026-10-02","provider_type":"hrp","has_portrait":false,"is_eligible":true,"ineligible_reasons":[],"bank_transfer_eligible":false}]}}"""
                            )
                            path.contains("search=khongco") -> MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"project_id":"PRJ_01","has_more":false,"next_cursor":null,"workers":[]}}"""
                            )
                            else -> MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"project_id":"PRJ_01","has_more":true,"next_cursor":"c1","workers":[{"worker_entry_id":"w-1","employee_code":"hrp-1","display_name":"Nguyễn Văn Một","employment_status":"ON","first_work_date":"2026-10-01","provider_type":"hrp","has_portrait":true,"is_eligible":true,"ineligible_reasons":[],"bank_transfer_eligible":true}]}}"""
                            )
                        }
                    }
                    path.startsWith("/api/salary-advance/projects/PRJ_EMPTY/workers?") -> {
                        capturedWorkerPaths.add(path)
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"project_id":"PRJ_EMPTY","has_more":false,"next_cursor":null,"workers":[]}}"""
                        )
                    }
                    path.startsWith("/api/salary-advance/requests?") -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"data":{"queue":"PM","requests":[],"has_more":false,"next_cursor":null}}"""
                    )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"effective_date":"2026-12-18","projects":[],"recruiters":[],"banks":[],"labor_types":[],"rows":[],"items":[],"has_more":false,"next_cursor":null,"summary":{"total_workers":0,"project_count":0,"recruiter_count":0}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "sa_picker_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "sa_picker_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val pmActor = AppActor(
            appUserId = "pm-picker-01",
            displayName = "QLDA Kiểm Thử",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("project", "PRJ_01", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed")
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(actor = pmActor, viewModel = vm, onBackToDashboard = {})
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.salaryAdvanceContext.value?.isProjectManager == true
        }

        // 1. Open dialog -> loads page 1 without search=
        composeTestRule.runOnIdle { vm.openSalaryAdvanceDialog() }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceWorkersLoading.value && vm.salaryAdvanceWorkers.value.map { it.workerEntryId } == listOf("w-1")
        }
        assertEquals(1, capturedWorkerPaths.count { it.contains("/PRJ_01/workers") })
        assertFalse(capturedWorkerPaths.first().contains("search="))

        // 2. Load more without search=
        composeTestRule.runOnIdle { vm.loadMoreSalaryAdvanceWorkers() }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceWorkersLoadingMore.value && vm.salaryAdvanceWorkers.value.map { it.workerEntryId } == listOf("w-1", "w-2")
        }
        val page2Path = capturedWorkerPaths.last()
        assertTrue(page2Path.contains("cursor=c1"))
        assertFalse(page2Path.contains("search="))

        // 3. Switch to empty project -> strictly 1 call (no page_size=100 fallback)
        capturedWorkerPaths.clear()
        composeTestRule.runOnIdle { vm.selectSalaryAdvanceProject("PRJ_EMPTY") }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedWorkerPaths.isNotEmpty() && !vm.salaryAdvanceWorkersLoading.value
        }
        assertEquals(1, capturedWorkerPaths.size)
        assertTrue(capturedWorkerPaths.first().contains("/PRJ_EMPTY/workers"))
        assertTrue(vm.salaryAdvanceWorkers.value.isEmpty())

        // 4. Switch back & refresh with blank search -> reloads PRJ_01
        composeTestRule.runOnIdle { vm.selectSalaryAdvanceProject("PRJ_01") }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceWorkersLoading.value && vm.salaryAdvanceWorkers.value.map { it.workerEntryId } == listOf("w-1")
        }
        capturedWorkerPaths.clear()
        composeTestRule.runOnIdle { vm.refreshSalaryAdvanceCreateTab() }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedWorkerPaths.isNotEmpty() && !vm.salaryAdvanceWorkersLoading.value
        }
        assertEquals(1, capturedWorkerPaths.size)
        assertFalse(capturedWorkerPaths.first().contains("search="))

        // 5. Non-empty miss triggers fallback (2 calls); clearing search reloads page 1
        capturedWorkerPaths.clear()
        composeTestRule.runOnIdle { vm.updateSalaryAdvanceWorkerSearch("khongco") }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedWorkerPaths.size >= 2 && !vm.salaryAdvanceWorkersLoading.value
        }
        assertTrue(capturedWorkerPaths[0].contains("search=khongco"))
        assertTrue(capturedWorkerPaths[1].contains("page_size=100"))

        capturedWorkerPaths.clear()
        composeTestRule.runOnIdle { vm.updateSalaryAdvanceWorkerSearch("") }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedWorkerPaths.isNotEmpty() && !vm.salaryAdvanceWorkersLoading.value && vm.salaryAdvanceWorkers.value.map { it.workerEntryId } == listOf("w-1")
        }
        assertFalse(capturedWorkerPaths.first().contains("search="))
    }

    @Test
    fun `salary advance create & history flow - filters OFF and vendor, locks ineligible worker, loads history period filters, and handles idempotency retry & conflict`() {
        val capturedCreateRequests = CopyOnWriteArrayList<Pair<String, JSONObject>>()
        val capturedHistoryPaths = java.util.concurrent.CopyOnWriteArrayList<String>()
        val capturedWorkerPaths = java.util.concurrent.CopyOnWriteArrayList<String>()
        var nextCreateResponseMode = "SERVER_ERROR"

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/salary-advance/context" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "app_user_id": "pm-user-01",
                            "display_name": "QLDA Kiểm Thử",
                            "authorization_date": "2026-10-30",
                            "is_full_admin": false,
                            "is_bod": false,
                            "is_project_manager": true,
                            "is_project_accountant": false,
                            "is_supervisory_viewer": false,
                            "managed_projects": [
                              {
                                "project_id": "PRJ_01",
                                "display_name": "Dự án Điện Tử Bắc Ninh",
                                "active": true,
                                "has_active_accountant": true,
                                "accountant_user_id": "acc-01",
                                "accountant_display_name": "KT 01"
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/salary-advance/projects/PRJ_01/workers?") -> {
                        capturedWorkerPaths.add(path)
                        MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "project_id": "PRJ_01",
                            "next_cursor": null,
                            "has_more": false,
                            "workers": [
                              {
                                "worker_entry_id": "w-off",
                                "employee_code": "hrp-1026-000099",
                                "display_name": "NLĐ Đã Nghỉ Ẩn",
                                "employment_status": "OFF",
                                "first_work_date": "2026-09-01",
                                "provider_type": "hrp",
                                "recruiter_display_name": "Tuyển dụng HRP 1",
                                "has_portrait": true,
                                "is_eligible": false,
                                "ineligible_reasons": ["WORKER_STATUS_OFF"],
                                "bank_transfer_eligible": false
                              },
                              {
                                "worker_entry_id": "w-vendor",
                                "employee_code": "hrp-1026-000098",
                                "display_name": "NLĐ Vendor Ẩn",
                                "employment_status": "ON",
                                "first_work_date": "2026-10-01",
                                "provider_type": "vendor",
                                "recruiter_display_name": "Vendor ABC",
                                "has_portrait": true,
                                "is_eligible": false,
                                "ineligible_reasons": ["WORKER_VENDOR_RECRUITED"],
                                "bank_transfer_eligible": false
                              },
                              {
                                "worker_entry_id": "w-ineligible-dup",
                                "employee_code": "hrp-1026-000002",
                                "display_name": "Phạm Thị Trùng Hồ Sơ",
                                "employment_status": "ON",
                                "first_work_date": "2026-10-03",
                                "provider_type": "hrp",
                                "recruiter_display_name": "Tuyển dụng HRP 2",
                                "has_portrait": true,
                                "is_eligible": false,
                                "ineligible_reasons": ["WORKER_DUPLICATE_CCCD"],
                                "bank_transfer_eligible": false,
                                "bank_ineligible_reason": "BANK_ACCOUNT_MISSING"
                              },
                              {
                                "worker_entry_id": "w-eligible",
                                "employee_code": "hrp-1026-000001",
                                "display_name": "Nguyễn Văn Hợp Lệ",
                                "employment_status": "ON",
                                "first_work_date": "2026-10-01",
                                "provider_type": "hrp",
                                "recruiter_display_name": "Tuyển dụng HRP 1",
                                "has_portrait": true,
                                "is_eligible": true,
                                "ineligible_reasons": [],
                                "bank_transfer_eligible": true,
                                "bank_ineligible_reason": null,
                                "bank_account": {
                                  "has_bank_account": true,
                                  "bank_id": "VCB",
                                  "institution_name": "Vietcombank",
                                  "account_number": "0123456789",
                                  "account_holder_name": "NGUYEN VAN HOP LE",
                                  "is_self_owned": true
                                },
                                "advance_30d_summary": {
                                  "window_days": 30,
                                  "window_from_date": "2026-10-01",
                                  "window_to_date": "2026-10-30",
                                  "total_count": 2,
                                  "total_amount_vnd": "1500000"
                                }
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                    }
                    path.startsWith("/api/salary-advance/projects/PRJ_01/workers/w-eligible/worker-history") -> {
                        capturedHistoryPaths.add(path)
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "worker_entry_id": "w-eligible",
                                "worker_employee_code": "hrp-1026-000001",
                                "worker_display_name": "Nguyễn Văn Hợp Lệ",
                                "period_mode": "THIS_MONTH",
                                "from_date": "2026-10-01",
                                "to_date": "2026-10-30",
                                "total_count": 1,
                                "total_amount_vnd": "500000",
                                "next_cursor": null,
                                "has_more": false,
                                "items": [
                                  {
                                    "request_id": "hist-req-1",
                                    "request_state": "APPROVED",
                                    "evidence_review_state": "REVIEWED",
                                    "project_id": "PRJ_01",
                                    "project_display_name": "Dự án Điện Tử Bắc Ninh",
                                    "worker_entry_id": "w-eligible",
                                    "worker_employee_code": "hrp-1026-000001",
                                    "worker_display_name": "Nguyễn Văn Hợp Lệ",
                                    "requested_amount_vnd": "500000",
                                    "payment_method": "CASH",
                                    "initial_content": "Ứng tiền ăn tuần đầu",
                                    "created_by_display_name": "QLDA Kiểm Thử",
                                    "effective_date": "2026-10-15",
                                    "effective_at": "2026-10-15T06:00:00.000Z",
                                    "created_at": "2026-10-15T04:00:00.000Z"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/api/salary-advance/requests?") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "queue": "PM",
                            "next_cursor": null,
                            "has_more": false,
                            "badge": {
                              "pm_actionable_count": 1,
                              "pm_needs_info_count": 1,
                              "pm_retake_required_count": 0
                            },
                            "requests": [
                              {
                                "request_id": "req-created-1",
                                "request_state": "NEEDS_INFO",
                                "evidence_review_state": "NOT_UPLOADED",
                                "version": 2,
                                "project_id": "PRJ_01",
                                "project_display_name": "Dự án Điện Tử Bắc Ninh",
                                "worker_entry_id": "w-eligible",
                                "worker_employee_code": "hrp-1026-000001",
                                "worker_display_name": "Nguyễn Văn Hợp Lệ",
                                "requested_amount_vnd": "2000000",
                                "payment_method": "BANK_TRANSFER",
                                "initial_content": "Ứng lương đợt 1",
                                "created_by_display_name": "QLDA Kiểm Thử",
                                "effective_date": "2026-10-30",
                                "created_at": "2026-10-30T08:00:00.000Z",
                                "updated_at": "2026-10-30T08:05:00.000Z"
                              }
                            ]
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/salary-advance/requests/req-created-1" && request.method == "GET" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "request": {
                              "request_id": "req-created-1",
                              "request_state": "NEEDS_INFO",
                              "evidence_review_state": "NOT_UPLOADED",
                              "version": 2,
                              "project_id": "PRJ_01",
                              "project_display_name": "Dự án Điện Tử Bắc Ninh",
                              "worker_entry_id": "w-eligible",
                              "worker_employee_code": "hrp-1026-000001",
                              "worker_display_name": "Nguyễn Văn Hợp Lệ",
                              "worker_first_work_date": "2026-10-01",
                              "worker_recruiter_display_name": "Tuyển dụng HRP 1",
                              "requested_amount_vnd": "2000000",
                              "payment_method": "BANK_TRANSFER",
                              "initial_content": "Ứng lương đợt 1",
                              "created_by_display_name": "QLDA Kiểm Thử",
                              "effective_date": "2026-10-30",
                              "created_at": "2026-10-30T08:00:00.000Z",
                              "updated_at": "2026-10-30T08:05:00.000Z",
                              "project_accountant": {
                                "user_id": "acc-01",
                                "display_name": "Kế toán Bắc Ninh"
                              },
                              "advance_30d_summary": {
                                "window_days": 30,
                                "window_from_date": "2026-10-01",
                                "window_to_date": "2026-10-30",
                                "total_count": 2,
                                "total_amount_vnd": "1500000"
                              },
                              "allowed_actions": {
                                "can_post_message": true,
                                "can_provide_info": true,
                                "can_withdraw": true,
                                "can_upload_evidence": true
                              }
                            },
                            "events": [
                              {
                                "event_id": "ev-1",
                                "event_type": "NEEDS_INFO_REQUESTED",
                                "actor_role": "ACCOUNTANT",
                                "actor_display_name": "Kế toán Bắc Ninh",
                                "message_text": "Vui lòng xác nhận số ngày công tuần này",
                                "created_at": "2026-10-30T08:05:00.000Z"
                              }
                            ],
                            "evidence_versions": []
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/salary-advance/requests/req-created-1/messages" && request.method == "POST" -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"data":{"replayed":false}}"""
                    )
                    path == "/api/salary-advance/requests/req-created-1/actions" && request.method == "POST" -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"data":{"replayed":false}}"""
                    )
                    path == "/api/salary-advance/requests" && request.method == "POST" -> {
                        val headerKey = request.getHeader("Idempotency-Key").orEmpty()
                        val bodyJson = JSONObject(request.body.readUtf8())
                        capturedCreateRequests.add(headerKey to bodyJson)
                        when (nextCreateResponseMode) {
                            "SERVER_ERROR" -> MockResponse().setResponseCode(503).setBody(
                                """{"ok":false,"code":"SALARY_ADVANCE_UNAVAILABLE","message":"Unavailable"}"""
                            )
                            "CONFLICT" -> MockResponse().setResponseCode(409).setBody(
                                """{"ok":false,"code":"SALARY_ADVANCE_IDEMPOTENCY_CONFLICT","message":"Conflict"}"""
                            )
                            else -> MockResponse().setResponseCode(201).setBody(
                                """
                                {
                                  "ok": true,
                                  "data": {
                                    "replayed": false,
                                    "request": {
                                      "request_id": "req-created-1",
                                      "request_state": "OPEN",
                                      "evidence_review_state": "NOT_UPLOADED",
                                      "version": 1,
                                      "project_id": "PRJ_01",
                                      "project_display_name": "Dự án Điện Tử Bắc Ninh",
                                      "worker_entry_id": "w-eligible",
                                      "worker_employee_code": "hrp-1026-000001",
                                      "worker_display_name": "Nguyễn Văn Hợp Lệ",
                                      "requested_amount_vnd": "2000000",
                                      "payment_method": "BANK_TRANSFER",
                                      "initial_content": "Ứng lương đợt 1"
                                    }
                                  }
                                }
                                """.trimIndent()
                            )
                        }
                    }
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"effective_date":"2026-10-30","projects":[],"recruiters":[],"banks":[],"labor_types":[]}"""
                    )
                    path.startsWith("/api/direct-entry/workers") -> MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"rows":[],"has_more":false,"next_cursor":null,"summary":{"total_workers":0,"project_count":0,"recruiter_count":0}}"""
                    )
                    path.startsWith("/api/direct-entry/worker-profiles/") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "text/html")
                        .setBody("<html>404 Not Found</html>")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "sa_flow_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "sa_flow_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val pmActor = AppActor(
            appUserId = "pm-user-01",
            displayName = "QLDA Kiểm Thử",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("project", "PRJ_01", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = pmActor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.salaryAdvanceContext.value?.isProjectManager == true
        }
        composeTestRule.waitForIdle()

        // 1. Open standalone Salary Advance workspace (replaces workers_lazy_column instead of popup dialog)
        composeTestRule.onNodeWithTag("salary_advance_open_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_workspace_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workers_lazy_column").assertDoesNotExist()

        // Quick-pick UX: opening with a managed project proactively loads initial workers & filter chips (omitting search=)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceWorkersLoading.value && vm.salaryAdvanceWorkers.value.size == 2 && capturedWorkerPaths.isNotEmpty()
        }
        composeTestRule.waitForIdle()
        assertFalse(
            "Initial quick-pick request must omit search param, got: ${capturedWorkerPaths.first()}",
            capturedWorkerPaths.first().contains("search=")
        )
        composeTestRule.onNodeWithTag("salary_advance_worker_search_prompt").assertDoesNotExist()
        composeTestRule.onNodeWithTag("salary_advance_worker_filter_ALL").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_filter_ELIGIBLE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_filter_INELIGIBLE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-off").assertDoesNotExist()
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-vendor").assertDoesNotExist()
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-eligible")
            .assertIsDisplayed()
            .assertTextContains("Có TK chính chủ", substring = true)
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-ineligible-dup")
            .assertIsDisplayed()
            .assertTextContains("Chưa đủ TK chính chủ", substring = true)

        // Type search query to look up workers in the project
        composeTestRule.onNodeWithTag("salary_advance_worker_search_input").performTextReplacement("hrp-1026")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedWorkerPaths.any { it.contains("search=hrp-1026") } && !vm.salaryAdvanceWorkersLoading.value
        }
        composeTestRule.waitForIdle()

        // Active search mode (BI f951d65): keep eligible first and surface OFF & vendor workers with clear block reasons
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-eligible")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-off")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-vendor")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_ineligible_reason_w-vendor", useUnmergedTree = true)
            .assertTextContains("Vendor ABC", substring = true)
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-ineligible-dup")
            .performScrollTo()
            .assertIsDisplayed()

        // 2. Select ineligible worker -> shows reason and locks submit button
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-ineligible-dup")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_submit_button").assertIsNotEnabled()

        // 3. Select eligible worker -> auto-collapses worker list into compact bar, shows first work date, recruiter, 30d summary, and enables submit
        composeTestRule.onNodeWithTag("salary_advance_worker_item_w-eligible")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_worker_collapsed_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_worker_first_work_date").assertTextContains("01/10/2026")
        composeTestRule.onNodeWithTag("salary_advance_worker_recruiter").assertTextContains("Tuyển dụng HRP 1")
        composeTestRule.onNodeWithTag("salary_advance_worker_30d_count").assertTextContains("2 lần")
        composeTestRule.onNodeWithTag("salary_advance_worker_30d_amount").assertTextContains("1.500.000", substring = true)

        // 4. Open Worker History dialog and test period filter modes
        composeTestRule.onNodeWithTag("salary_advance_create_scroll")
            .performScrollToNode(hasTestTag("salary_advance_open_history_button"))
        composeTestRule.onNodeWithTag("salary_advance_open_history_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceHistoryLoading.value && vm.salaryAdvanceHistoryItems.value.size == 1
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_history_item_hist-req-1").assertIsDisplayed()

        // Switch history filter to LAST_30_DAYS and ALL
        composeTestRule.onNodeWithTag("salary_advance_history_mode_LAST_30_DAYS").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            capturedHistoryPaths.any { it.contains("period_mode=LAST_30_DAYS") }
        }
        composeTestRule.onNodeWithTag("salary_advance_history_close_button").performClick()
        composeTestRule.waitForIdle()

        // 5. Fill create form and verify idempotency key reuse on retry vs rotation on 409 conflict
        composeTestRule.onNodeWithTag("salary_advance_create_scroll")
            .performScrollToNode(hasTestTag("salary_advance_method_BANK_TRANSFER"))
        composeTestRule.onNodeWithTag("salary_advance_method_BANK_TRANSFER").performClick()
        composeTestRule.onNodeWithTag("salary_advance_create_scroll")
            .performScrollToNode(hasTestTag("salary_advance_amount_input"))
        composeTestRule.onNodeWithTag("salary_advance_amount_input").performTextReplacement("2000000")
        composeTestRule.onNodeWithTag("salary_advance_create_scroll")
            .performScrollToNode(hasTestTag("salary_advance_content_input"))
        composeTestRule.onNodeWithTag("salary_advance_content_input").performTextReplacement("Ứng lương đợt 1")
        composeTestRule.waitForIdle()

        // Attempt 1: 503 error -> keeps workspace open and shows error
        nextCreateResponseMode = "SERVER_ERROR"
        composeTestRule.onNodeWithTag("salary_advance_submit_button").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceCreateSubmitting.value && capturedCreateRequests.size == 1
        }
        composeTestRule.waitForIdle()
        assertTrue(vm.salaryAdvanceDialogOpen.value)
        assertEquals(
            "Hệ thống tạm thời chưa xử lý được yêu cầu. Vui lòng thử lại.",
            vm.salaryAdvanceCreateError.value
        )

        // Attempt 2 (retry with identical payload): MUST reuse the exact same idempotency_key; returns 409 conflict
        nextCreateResponseMode = "CONFLICT"
        composeTestRule.onNodeWithTag("salary_advance_submit_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceCreateSubmitting.value && capturedCreateRequests.size == 2
        }
        composeTestRule.waitForIdle()
        val keyAttempt1 = capturedCreateRequests[0].first
        val keyAttempt2 = capturedCreateRequests[1].first
        assertEquals("Retry sau lỗi mạng/timeout phải dùng lại idempotency_key", keyAttempt1, keyAttempt2)

        // Attempt 3 (after 409 conflict): MUST rotate to a new idempotency_key, succeed, and transition to DETAIL tab in standalone workspace
        nextCreateResponseMode = "SUCCESS"
        composeTestRule.onNodeWithTag("salary_advance_submit_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.salaryAdvanceCreateSubmitting.value &&
                capturedCreateRequests.size == 3 &&
                vm.salaryAdvanceWorkspaceTab.value == "DETAIL" &&
                !vm.salaryAdvanceDetailLoading.value
        }
        composeTestRule.waitForIdle()
        val keyAttempt3 = capturedCreateRequests[2].first
        assertFalse("Sau lỗi 409 conflict phải xoay idempotency_key mới", keyAttempt3 == keyAttempt2)
        assertTrue("Workspace vẫn mở ở tab DETAIL sau khi tạo thành công", vm.salaryAdvanceDialogOpen.value)
        assertEquals("DETAIL", vm.salaryAdvanceWorkspaceTab.value)
        assertEquals("req-created-1", vm.salaryAdvanceSelectedRequestId.value)
        composeTestRule.onNodeWithTag("salary_advance_detail_scroll").assertIsDisplayed()
        val submittedBody = capturedCreateRequests[2].second
        assertEquals("PRJ_01", submittedBody.getString("project_id"))
        assertEquals("w-eligible", submittedBody.getString("worker_entry_id"))
        assertEquals("2000000", submittedBody.getString("requested_amount_vnd"))
        assertEquals("BANK_TRANSFER", submittedBody.getString("payment_method"))
        assertEquals("Ứng lương đợt 1", submittedBody.getString("initial_content"))
        assertEquals(keyAttempt3, submittedBody.getString("idempotency_key"))

        // 6. Switch to LIST tab -> verify collapsible filter is closed by default (only search input shown), then opens when toggled
        composeTestRule.onNodeWithTag("salary_advance_tab_requests").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_list_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advance_list_project_filter").assertDoesNotExist()
        composeTestRule.onNodeWithTag("salary_advance_list_toggle_filter_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("salary_advance_list_project_filter").assertIsDisplayed()

        // 7. Bottom navigation to Nhân sự (or system Back) returns to Nhân sự list
        composeTestRule.runOnIdle {
            vm.navigateTo(com.example.ui.MainDestination.WORKERS)
        }
        composeTestRule.waitForIdle()
        assertFalse(vm.salaryAdvanceDialogOpen.value)
        composeTestRule.onNodeWithTag("workers_lazy_column").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w480dp-h2400dp")
    fun `direct edit dialog supports all 4 groups, per-file error retry without re-submitting profile, and document_upload permission gating`() {
        val baseWorker = sampleWorker(
            entryId = "aaaaaaaa-1111-4222-8333-444444444444",
            canView = true,
            canProposeChange = false,
            canDirectEdit = true
        )
        val detail = WorkerEntryDetail(
            entryId = baseWorker.entryId,
            submissionId = "bbbbbbbb-1111-4222-8333-444444444444",
            version = 4,
            projectId = "PRJ_01",
            firstWorkDate = "2026-10-01",
            employeeCode = "hrp-1026-000101",
            recruiterId = "cccccccc-1111-4222-8333-444444444444",
            teamId = "TEAM_01",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = "Phạm Văn Gốc",
            gender = "MALE",
            dateOfBirth = "1998-05-12",
            nationalId = "001098012345",
            nationalIdIssuedAt = "2022-01-15",
            nationalIdIssuedPlace = "Cục CS QLHC",
            address = "Hà Nội",
            phone = "0912345678",
            generalNote = null,
            paymentState = "provided",
            bankId = "VCB",
            bankName = "Vietcombank",
            rawBankName = "Vietcombank",
            accountNumber = "0011001234567",
            accountHolderName = "PHAM VAN GOC",
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-10-01",
            employmentStatusVersion = 1,
            employmentLeaveReason = null,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList(),
            workerDetailsStates = mapOf(
                "gender" to "provided",
                "date_of_birth" to "provided",
                "national_id" to "provided",
                "national_id_issued_at" to "provided",
                "national_id_issued_place" to "provided",
                "address" to "provided",
                "phone" to "provided"
            ),
            fileVersions = mapOf("WORKER_PORTRAIT" to 1)
        )

        var capturedVersion = -1
        var capturedPatch: JSONObject? = null
        var retriedDocType: String? = null
        val canUploadState = androidx.compose.runtime.mutableStateOf(true)
        val profileSavedBannerState = androidx.compose.runtime.mutableStateOf<String?>(
            "Thông tin hồ sơ (cá nhân, công việc, ngân hàng): Đã lưu thành công."
        )
        val fileStatusesState = androidx.compose.runtime.mutableStateOf(
            mapOf(
                "WORKER_PORTRAIT" to com.example.data.DirectEditFileStatus(
                    documentType = "WORKER_PORTRAIT",
                    state = com.example.data.DirectEditFileState.SAVED,
                    message = "Ảnh chân dung NLĐ: Đã tải lên và lưu thành công (v2).",
                    documentVersion = 2
                ),
                "CCCD_BACK" to com.example.data.DirectEditFileStatus(
                    documentType = "CCCD_BACK",
                    state = com.example.data.DirectEditFileState.ERROR,
                    message = "CCCD mặt sau: Kho lưu trữ tạm thời gián đoạn. Vui lòng bấm Thử lại tệp này.",
                    stagedRef = com.example.data.StagedDocumentRef(
                        stageId = "",
                        documentType = "CCCD_BACK",
                        fileName = "back.jpg",
                        mimeType = "image/jpeg",
                        sizeBytes = 2048L,
                        localFilePath = "/tmp/mock_back.jpg"
                    )
                )
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkerPrivilegedEditDialog(
                    worker = baseWorker,
                    baselineDetail = detail,
                    catalog = null,
                    busy = false,
                    error = null,
                    onDismiss = {},
                    onSubmit = { ver, patch, _ ->
                        capturedVersion = ver
                        capturedPatch = patch
                    },
                    renderInDialog = false,
                    canUploadDocuments = canUploadState.value,
                    profileSaveMessage = profileSavedBannerState.value,
                    fileStatuses = fileStatusesState.value,
                    onRetryDocument = { docType, _ ->
                        retriedDocType = docType
                    }
                )
            }
        }

        // All 4 sections and profile save status banner are displayed
        composeTestRule.onNodeWithTag("direct_edit_profile_save_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_section_work").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_section_personal").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_section_payment").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_section_documents").performScrollTo().assertIsDisplayed()

        // Individual file retry button is shown ONLY for failed CCCD_BACK and does not trigger onSubmit (/privileged-edit)
        composeTestRule.onNodeWithTag("direct_edit_doc_retry_CCCD_BACK").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("CCCD_BACK", retriedDocType)
        assertEquals(-1, capturedVersion)

        // Edit personal, work, and payment fields and submit
        composeTestRule.onNodeWithTag("direct_edit_employee_code_input").performScrollTo().performTextReplacement("hrp-1026-000202")
        composeTestRule.onNodeWithTag("direct_edit_display_name_input").performScrollTo().performTextReplacement("Phạm Văn Đã Sửa")
        composeTestRule.onNodeWithTag("direct_edit_account_number_input").performScrollTo().performTextReplacement("9988776655")
        composeTestRule.onNodeWithTag("direct_edit_bank_query_input").performScrollTo().performTextReplacement("Ngân hàng Tham Chiếu Mới")
        composeTestRule.onNodeWithTag("direct_edit_save_button").performClick()

        assertEquals(4, capturedVersion)
        assertTrue(capturedPatch != null)
        assertEquals("hrp-1026-000202", capturedPatch!!.getString("employee_code"))
        assertEquals("Phạm Văn Đã Sửa", capturedPatch!!.getJSONObject("worker_details").getString("display_name"))
        val paymentObj = capturedPatch!!.getJSONObject("payment")
        assertEquals("provided", paymentObj.getString("state"))
        assertEquals("9988776655", paymentObj.getString("account_number"))
        assertTrue(paymentObj.isNull("bank_id"))
        assertEquals("Ngân hàng Tham Chiếu Mới", paymentObj.getString("bank_name"))

        // When actor lacks document_upload capability, file upload controls are hidden and denial notice is shown
        composeTestRule.runOnIdle { canUploadState.value = false }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("direct_edit_doc_upload_denied_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_doc_retry_CCCD_BACK").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xxhdpi")
    fun `attendance explanation UI places Giai trinh cham cong before Xin nghi phep, hides approval for regular employee, and supports dynamic slots submit and approver decision`() {
        val employeeId = "11111111-2222-4333-8444-555555555555"
        val approverId = "99999999-2222-4333-8444-555555555555"
        val explanationId = "eeee1111-2222-4333-8444-555555555555"

        var canApprove = false
        var slotSubmitted = false
        var decisionStatus = "PENDING"
        var decisionRowVersion = 2
        val capturedSubmitBodies = CopyOnWriteArrayList<JSONObject>()
        val capturedDecisionBodies = CopyOnWriteArrayList<JSONObject>()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/leave/me") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "data": {
                            "as_of_date": "2026-11-03",
                            "leave_year": 2026,
                            "account": {"app_user_id": "$employeeId", "display_name": "Nhân Viên A", "account_enabled": true},
                            "authority": {
                              "app_user_id": "$employeeId",
                              "is_shared_non_employee": false,
                              "is_full_admin": false,
                              "is_bod": false,
                              "is_hr_operator": false,
                              "is_hr_report_viewer": false,
                              "is_team_leader": $canApprove,
                              "is_department_approver": false,
                              "can_submit_request": true,
                              "can_approve_requests": $canApprove,
                              "can_view_monthly_report": false,
                              "can_manage_config": false
                            },
                            "routing": {"route_kind": "TEAM_LEADER", "unit_kind": "RECRUITMENT", "profile_configured": true},
                            "policy": {"annual_base_units": 24, "monthly_accrual_units": 2, "row_version": 1},
                            "balance": {
                              "leave_year": 2026,
                              "as_of_date": "2026-11-03",
                              "has_profile": true,
                              "profile_configured": true,
                              "employment_status": "OFFICIAL",
                              "unit_kind": "RECRUITMENT",
                              "available_units": 12,
                              "total_granted_units": 16,
                              "lots": []
                            },
                            "requests": [],
                            "ledger_entries": []
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/attendance/explanations" && request.method == "POST" -> {
                        val payload = JSONObject(request.body.readUtf8())
                        capturedSubmitBodies.add(payload)
                        slotSubmitted = true
                        MockResponse().setResponseCode(201).setBody(
                            """
                            {
                              "ok": true,
                              "replayed": false,
                              "explanation": {
                                "explanation_id": "$explanationId",
                                "app_user_id": "$employeeId",
                                "requester": {"app_user_id": "$employeeId", "display_name": "Nhân Viên A", "account_enabled": true},
                                "business_date": "2026-11-03",
                                "slot_code": "SLOT_3",
                                "slot_label": "Mốc chiều 3",
                                "session_code": "PM",
                                "target_time": "17:30",
                                "grace_before_minutes": 15,
                                "grace_after_minutes": 15,
                                "original_slot_status": "MISSING",
                                "status": "PENDING",
                                "reason": "${payload.getString("reason")}",
                                "route_kind": "TEAM_LEADER",
                                "unit_kind_snapshot": "RECRUITMENT",
                                "routed_team": {"team_id": "t-1", "team_code": "MB", "team_name": "Team Miền Bắc"},
                                "submitted_at": "2026-11-03T10:00:00Z",
                                "submitted_at_local": "03/11/2026 17:00",
                                "decision_note": "",
                                "row_version": 1,
                                "can_decide": false,
                                "actual_checkins": [],
                                "events": []
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/attendance/explanations/approvals/$explanationId/decision" && request.method == "POST" -> {
                        val payload = JSONObject(request.body.readUtf8())
                        capturedDecisionBodies.add(payload)
                        decisionStatus = if (payload.getString("decision") == "APPROVE") "APPROVED" else "REJECTED"
                        decisionRowVersion += 1
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "replayed": false,
                              "explanation": {
                                "explanation_id": "$explanationId",
                                "app_user_id": "22222222-3333-4444-8555-666666666666",
                                "requester": {"app_user_id": "22222222-3333-4444-8555-666666666666", "display_name": "Lê Thành Viên", "account_enabled": true},
                                "business_date": "2026-11-03",
                                "slot_code": "SLOT_3",
                                "slot_label": "Mốc chiều 3",
                                "session_code": "PM",
                                "target_time": "17:30",
                                "grace_before_minutes": 15,
                                "grace_after_minutes": 15,
                                "original_slot_status": "MISSING",
                                "status": "$decisionStatus",
                                "reason": "Hỗ trợ ứng viên tại nhà máy",
                                "route_kind": "TEAM_LEADER",
                                "unit_kind_snapshot": "RECRUITMENT",
                                "routed_team": {"team_id": "t-1", "team_code": "MB", "team_name": "Team Miền Bắc"},
                                "submitted_at": "2026-11-03T10:00:00Z",
                                "submitted_at_local": "03/11/2026 17:00",
                                "decision_note": "${payload.optString("decision_note", "")}",
                                "row_version": $decisionRowVersion,
                                "can_decide": false,
                                "actual_checkins": [],
                                "events": []
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/api/attendance/explanations/approvals") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "viewer": {
                            "app_user_id": "$approverId",
                            "can_approve_explanations": true,
                            "is_full_admin": false,
                            "is_bod": false
                          },
                          "pagination": {"limit": 50, "offset": 0, "total_rows": 1, "pending_count": 1},
                          "items": [
                            {
                              "explanation_id": "$explanationId",
                              "app_user_id": "22222222-3333-4444-8555-666666666666",
                              "requester": {
                                "app_user_id": "22222222-3333-4444-8555-666666666666",
                                "display_name": "Lê Thành Viên",
                                "personnel_code": "NV-309",
                                "account_enabled": true
                              },
                              "business_date": "2026-11-03",
                              "slot_code": "SLOT_3",
                              "slot_label": "Mốc chiều 3",
                              "session_code": "PM",
                              "target_time": "17:30",
                              "grace_before_minutes": 15,
                              "grace_after_minutes": 15,
                              "original_slot_status": "MISSING",
                              "status": "$decisionStatus",
                              "reason": "Hỗ trợ ứng viên tại nhà máy",
                              "route_kind": "TEAM_LEADER",
                              "unit_kind_snapshot": "RECRUITMENT",
                              "routed_team": {"team_id": "t-1", "team_code": "MB", "team_name": "Team Miền Bắc"},
                              "submitted_at": "2026-11-03T10:00:00Z",
                              "submitted_at_local": "03/11/2026 17:00",
                              "decision_note": "",
                              "row_version": $decisionRowVersion,
                              "can_decide": ${decisionStatus == "PENDING"},
                              "actual_checkins": [],
                              "events": []
                            }
                          ]
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/attendance/explanations") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "viewer": {
                            "app_user_id": "${if (canApprove) approverId else employeeId}",
                            "can_submit_explanation": true,
                            "can_approve_explanations": $canApprove,
                            "is_shared_non_employee": false,
                            "is_full_admin": false,
                            "is_bod": false
                          },
                          "routing": {
                            "route_kind": "TEAM_LEADER",
                            "unit_kind": "RECRUITMENT",
                            "primary_approver": {
                              "app_user_id": "$approverId",
                              "display_name": "Trưởng Nhóm Bắc",
                              "account_enabled": true
                            },
                            "team_id": "t-1",
                            "team_code": "MB",
                            "team_name": "Team Miền Bắc",
                            "fallback_reason": null,
                            "profile_configured": true
                          },
                          "today_local": "2026-11-03",
                          "selected_date": "2026-11-03",
                          "day_evaluation": {
                            "business_date": "2026-11-03",
                            "policy_profile_id_used": "77777777-3333-4444-8555-666666666666",
                            "policy_profile_code_used": "CA_3_MOC_VP",
                            "policy_profile_name_used": "Bảng công 3 mốc Khối Văn phòng",
                            "policy_is_default_used": false,
                            "policy_version_used": 2,
                            "slots": [
                              {
                                "slot_code": "SLOT_1",
                                "slot_index": 1,
                                "slot_label": "Mốc sáng 1",
                                "session_code": "AM",
                                "target_time": "08:00",
                                "grace_before_minutes": 15,
                                "grace_after_minutes": 15,
                                "is_leave_covered": false,
                                "original_slot_status": "ON_TIME",
                                "slot_status": "ON_TIME",
                                "eligible_for_explanation": false,
                                "checkins": [],
                                "explanation": null
                              },
                              {
                                "slot_code": "SLOT_2",
                                "slot_index": 2,
                                "slot_label": "Mốc trưa 2",
                                "session_code": "PM",
                                "target_time": "13:30",
                                "grace_before_minutes": 15,
                                "grace_after_minutes": 15,
                                "is_leave_covered": false,
                                "original_slot_status": "ON_TIME",
                                "slot_status": "ON_TIME",
                                "eligible_for_explanation": false,
                                "checkins": [],
                                "explanation": null
                              },
                              {
                                "slot_code": "SLOT_3",
                                "slot_index": 3,
                                "slot_label": "Mốc chiều 3",
                                "session_code": "PM",
                                "target_time": "17:30",
                                "grace_before_minutes": 15,
                                "grace_after_minutes": 15,
                                "is_leave_covered": false,
                                "original_slot_status": "MISSING",
                                "slot_status": "${if (slotSubmitted) "EXPLAINED_PENDING" else "MISSING"}",
                                "eligible_for_explanation": ${!slotSubmitted},
                                "checkins": [],
                                "explanation": ${
                                    if (slotSubmitted) {
                                        """{"explanation_id":"$explanationId","status":"PENDING","original_slot_status":"MISSING","reason":"Kẹt xe tại cầu Thanh Trì","submitted_at":"2026-11-03T10:00:00Z","submitted_at_local":"03/11/2026 17:00","decision_note":"","row_version":1}"""
                                    } else {
                                        "null"
                                    }
                                }
                              }
                            ]
                          },
                          "pagination": {"limit": 50, "offset": 0, "total_rows": ${if (slotSubmitted) 1 else 0}},
                          "items": []
                        }
                        """.trimIndent()
                    )
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val cookieFile = File(app.cacheDir, "exp_ui_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "exp_ui_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = employeeId,
            displayName = "Nhân Viên A",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.myExplanationsLoading.value && vm.myExplanationsOverview.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Verify menu order: Chấm công -> Giải trình chấm công -> Xin nghỉ phép; Xét duyệt giải trình is hidden for unauthorized user
        val checkinBounds = composeTestRule.onNodeWithTag("attendance_tab_checkin").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val explanationBounds = composeTestRule.onNodeWithTag("attendance_tab_explanation").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val leaveReqBounds = composeTestRule.onNodeWithTag("attendance_tab_leave_request").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(checkinBounds.left < explanationBounds.left)
        assertTrue(explanationBounds.left < leaveReqBounds.left)
        composeTestRule.onNodeWithTag("attendance_tab_explanation_approval").assertDoesNotExist()

        // 2. Open "Giải trình chấm công" tab, verify assigned attendance policy profile card, dynamic 3-slot configuration and submit explanation for SLOT_3
        composeTestRule.onNodeWithTag("attendance_tab_explanation").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("explanation_policy_profile_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bảng chấm công áp dụng: Bảng công 3 mốc Khối Văn phòng").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nhóm cấu hình riêng").assertIsDisplayed()

        val slotHeaderTitleBounds = composeTestRule.onNodeWithText("Các mốc chấm công ngày 03/11/2026")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val slotBadgeBounds = composeTestRule.onNodeWithTag("explanation_dynamic_slot_count_badge")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Slot count badge must be placed on its own row below the header title instead of squeezed horizontally",
            slotBadgeBounds.top >= slotHeaderTitleBounds.bottom - 1f
        )
        composeTestRule.onNodeWithTag("explanation_lazy_column")
            .performScrollToNode(hasTestTag("explanation_open_submit_btn_SLOT_3"))
        composeTestRule.onNodeWithTag("explanation_open_submit_btn_SLOT_3").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("explanation_submit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explanation_reason_input").performTextReplacement("Kẹt xe tại cầu Thanh Trì")
        composeTestRule.onNodeWithTag("explanation_submit_confirm_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.explanationMutationBusy.value &&
                !vm.myExplanationsLoading.value &&
                capturedSubmitBodies.size == 1 &&
                vm.myExplanationsOverview.value?.dayEvaluation?.slots
                    ?.find { it.slotCode == "SLOT_3" }
                    ?.slotStatus == "EXPLAINED_PENDING"
        }
        composeTestRule.waitForIdle()

        val submittedPayload = capturedSubmitBodies.single()
        assertEquals("2026-11-03", submittedPayload.getString("business_date"))
        assertEquals("SLOT_3", submittedPayload.getString("slot_code"))
        assertEquals("Kẹt xe tại cầu Thanh Trì", submittedPayload.getString("reason"))

        // 3. Grant approval authority on server and refresh -> "Xét duyệt giải trình" tab appears on row 2 and approver can decide
        composeTestRule.runOnIdle {
            canApprove = true
            vm.refreshMyLeaveSummary()
            vm.refreshMyAttendanceExplanations(businessDate = "2026-11-03")
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.myExplanationsLoading.value &&
                vm.myExplanationsOverview.value?.viewer?.canApproveExplanations == true &&
                composeTestRule.onAllNodes(hasTestTag("attendance_tab_explanation_approval"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        val row1CheckinBounds = composeTestRule.onNodeWithTag("attendance_tab_checkin").fetchSemanticsNode().boundsInRoot
        val row2ExpApprovalBounds = composeTestRule.onNodeWithTag("attendance_tab_explanation_approval").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Approval tabs must be placed on the second row below personal tabs",
            row2ExpApprovalBounds.top >= row1CheckinBounds.bottom - 1f
        )

        composeTestRule.onNodeWithTag("attendance_tab_explanation_approval").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.explanationInboxLoading.value && vm.explanationApprovalInbox.value?.items?.size == 1
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Lê Thành Viên").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explanation_approval_lazy_column")
            .performScrollToNode(hasTestTag("explanation_approve_btn_$explanationId"))
        composeTestRule.onNodeWithTag("explanation_approve_btn_$explanationId").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("explanation_decision_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explanation_decision_note_input").performTextReplacement("Đã xác nhận lịch công tác")
        composeTestRule.onNodeWithTag("explanation_decision_confirm_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.explanationMutationBusy.value &&
                !vm.explanationInboxLoading.value &&
                capturedDecisionBodies.size == 1
        }
        composeTestRule.waitForIdle()

        val decisionJson = capturedDecisionBodies.single()
        assertEquals("APPROVE", decisionJson.getString("decision"))
        assertEquals(2, decisionJson.getInt("expected_row_version"))
        assertEquals("Đã xác nhận lịch công tác", decisionJson.getString("decision_note"))
    }

    @Test
    fun `regression 1 - allowed_worker_tabs empty yields zero tabs hides Workers nav and fires zero worker catalog or salary requests`() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "22222222-3333-4444-8555-666666666666",
                                "display_name": "Phạm Thành Luân",
                                "capabilities": ["entry_read", "submission_read"],
                                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "22222222-3333-4444-8555-666666666666",
                                "allowed_worker_tabs": []
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg1_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg1_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_luanpt")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        composeTestRule.waitForIdle()

        val actor = vm.currentActor.value!!
        assertTrue(actor.safeAllowedWorkerTabs.isEmpty())
        assertTrue(resolveVisibleWorkerTabs(actor).isEmpty())
        assertEquals("", vm.activeWorkerTabKey.value)

        // Bottom nav entry "Nhân sự" (WORKERS) is hidden when allowed_worker_tabs=[]
        composeTestRule.onNodeWithTag("bottom_nav_workers").assertDoesNotExist()

        // Attempting to navigate or load workers directly does NOT switch screen or fire worker/catalog/salary requests
        composeTestRule.runOnIdle {
            vm.navigateTo(com.example.ui.MainDestination.WORKERS)
            vm.ensureInitialWorkerTabLoaded(actor)
            vm.selectWorkerTab("managed")
            vm.selectWorkerTab("recruited")
            vm.loadSalaryAdvanceContextIfNeeded(force = true, actor = actor)
        }
        composeTestRule.waitForIdle()
        assertEquals(com.example.ui.MainDestination.ATTENDANCE, vm.currentDestination.value)

        val snapshotPaths = requestedPaths.toList()
        assertTrue(snapshotPaths.any { it.startsWith("/api/direct-entry/session") })
        assertTrue("Must NEVER call /api/direct-entry/workers when allowed_worker_tabs=[]",
            snapshotPaths.none { it.startsWith("/api/direct-entry/workers") })
        assertTrue("Must NEVER call /api/direct-entry/catalog when allowed_worker_tabs=[]",
            snapshotPaths.none { it.startsWith("/api/direct-entry/catalog") })
        assertTrue("Must NEVER call /api/salary-advance/context when allowed_worker_tabs=[]",
            snapshotPaths.none { it.startsWith("/api/salary-advance/context") })
    }

    @Test
    fun `regression 2 - allowed_worker_tabs with only recruited displays only recruited tab and requests only scope recruited`() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "recruited",
                              "items": [],
                              "summary": {"total_workers": 5, "project_count": 1, "recruiter_count": 1},
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg2_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg2_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val recruitedOnlyActor = AppActor(
            appUserId = "33333333-4444-4555-8666-777777777777",
            displayName = "Tuyển Dụng Chỉ Recruited",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = recruitedOnlyActor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerLoading.value && requestedPaths.any { it.startsWith("/api/direct-entry/workers") }
        }
        composeTestRule.waitForIdle()

        // Only "recruited" tab is displayed
        composeTestRule.onNodeWithTag("worker_scope_tab_recruited").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_scope_tab_team").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_scope_tab_uploader").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_scope_tab_all").assertDoesNotExist()

        val workerPaths = requestedPaths.filter { it.startsWith("/api/direct-entry/workers") }
        assertTrue(workerPaths.isNotEmpty())
        assertTrue("Only scope=recruited may be requested: $workerPaths",
            workerPaths.all { it.contains("scope=recruited") })
        assertTrue("Must NOT request catalog on Workers screen entry",
            requestedPaths.none { it.startsWith("/api/direct-entry/catalog") })
        assertTrue("Must NOT request salary-advance/context when actor does not have managed tab",
            requestedPaths.none { it.startsWith("/api/salary-advance/context") })
    }

    @Test
    fun `regression 3 - missing wrong-type unknown-element duplicate or mismatched app_user_id in allowed_worker_tabs fails closed to empty list`() {
        val userId = "11111111-2222-4333-8444-555555555555"

        // Missing field -> []
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(null))
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(JSONObject.NULL))

        // Wrong type (String, Object, Number, Boolean) -> []
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs("managed"))
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(JSONObject("""{"managed":true}""")))
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(123))

        // Array with non-string element -> []
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(org.json.JSONArray("""["managed", 123]""")))

        // Forward-compatible: unknown additive scope enum is filtered out while retaining known canonical tabs
        assertEquals(listOf("managed"), com.example.data.ActorContractParser.parseAllowedWorkerTabs(org.json.JSONArray("""["managed", "super_admin"]""")))
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(org.json.JSONArray("""["super_admin"]""")))

        // Array with duplicate scope -> []
        assertEquals(emptyList<String>(), com.example.data.ActorContractParser.parseAllowedWorkerTabs(org.json.JSONArray("""["recruited", "recruited"]""")))

        // Valid canonical array -> preserved in server order
        assertEquals(
            listOf("managed", "recruited", "team"),
            com.example.data.ActorContractParser.parseAllowedWorkerTabs(org.json.JSONArray("""["managed", "recruited", "team"]"""))
        )

        // Mismatched app_user_id in /api/direct-entry/session -> fails closed to []
        val mismatchedSession = JSONObject(
            """
            {
              "ok": true,
              "actor": {
                "app_user_id": "99999999-2222-4333-8444-555555555555",
                "allowed_worker_tabs": ["managed", "recruited"]
              }
            }
            """.trimIndent()
        )
        assertEquals(
            emptyList<String>(),
            com.example.data.ActorContractParser.parseDirectEntrySessionAllowedWorkerTabs(mismatchedSession, userId)
        )

        // Matching app_user_id in /api/direct-entry/session -> returns canonical tabs
        val matchingSession = JSONObject(
            """
            {
              "ok": true,
              "actor": {
                "app_user_id": "$userId",
                "allowed_worker_tabs": ["recruited", "uploader"]
              }
            }
            """.trimIndent()
        )
        assertEquals(
            listOf("recruited", "uploader"),
            com.example.data.ActorContractParser.parseDirectEntrySessionAllowedWorkerTabs(matchingSession, userId)
        )
    }

    @Test
    fun `regression 4 - HTTP 403 on worker scope does not trigger fallback request to next scope`() {
        val workerRequests = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (path.startsWith("/api/direct-entry/workers")) {
                    workerRequests.add(path)
                    return MockResponse()
                        .setResponseCode(403)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"WORKER_DIRECTORY_DENIED","message":"Không có quyền truy cập phạm vi này."}""")
                }
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":true,"data":[]}""")
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg4_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg4_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = "44444444-5555-4666-8777-888888888888",
            displayName = "Quản Lý Dự Án",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            workerRequests.isNotEmpty() && !vm.workerLoading.value
        }
        composeTestRule.waitForIdle()

        // Must have made ONLY 1 request for scope=managed, and MUST NOT fall back to scope=recruited!
        assertEquals(1, workerRequests.size)
        assertTrue(workerRequests.single().contains("scope=managed"))
        assertFalse(workerRequests.any { it.contains("scope=recruited") })
        assertEquals("managed", vm.activeWorkerTabKey.value)
    }

    @Test
    fun `regression 5 - logout and login with a different account clears cached worker tabs selected scope and cached data of previous account`() {
        var currentLoginAccount = "pm_account"
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/login") -> {
                        val isPm = currentLoginAccount == "pm_account"
                        val userId = if (isPm) "aaaa1111-2222-4333-8444-555555555555" else "bbbb2222-3333-4444-8555-666666666666"
                        val name = if (isPm) "Quản Lý PM" else "Luân Không Quyền"
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .addHeader("Set-Cookie", "mini_bi_sid=sid_$currentLoginAccount; Path=/; HttpOnly")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "display_name": "$name",
                                    "capabilities": ["entry_own"],
                                    "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                    "self_recruiter_suggestion": null
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/session") -> {
                        val isPm = currentLoginAccount == "pm_account"
                        val userId = if (isPm) "aaaa1111-2222-4333-8444-555555555555" else "bbbb2222-3333-4444-8555-666666666666"
                        val tabsJson = if (isPm) """["managed", "recruited"]""" else """[]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "allowed_worker_tabs": $tabsJson
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "managed",
                              "items": [
                                {
                                  "entry_id": "99999999-1111-4222-8333-444444444444",
                                  "entry_version": 1,
                                  "submission_state": "SUBMITTED",
                                  "employee_code": "HRP888",
                                  "display_name": "Công Nhân Của PM",
                                  "project_id": "PRJ_PM",
                                  "project_display": "Dự Án PM",
                                  "first_work_date": "2026-10-10",
                                  "labor_type": "SEASONAL",
                                  "labor_type_display": "Thời vụ",
                                  "employment_status": "ON",
                                  "recruiter_id": "aaaa1111-2222-4333-8444-555555555555",
                                  "recruiter_display": "Quản Lý PM",
                                  "allowed_actions": {"view": true}
                                }
                              ],
                              "summary": {"total_workers": 1, "project_count": 1, "recruiter_count": 1},
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg5_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg5_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. Login as PM account (`allowed_worker_tabs = ["managed", "recruited"]`)
        vm.login("pm@hrpartner.vn", "secret123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa1111-2222-4333-8444-555555555555"
        }
        assertEquals(listOf("managed", "recruited"), vm.currentActor.value?.safeAllowedWorkerTabs)
        assertEquals("managed", vm.activeWorkerTabKey.value)

        // 2. Logout -> clears actor, allowed_worker_tabs, activeWorkerTabKey, and cached state
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.currentActor.value == null
        }
        assertEquals("", vm.activeWorkerTabKey.value)
        assertNull(vm.salaryAdvanceContext.value)

        // 3. Login as second account with `allowed_worker_tabs = []`
        requestedPaths.clear()
        currentLoginAccount = "luan_account"
        vm.login("luanpt@hrpartner.vn", "secret456", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "bbbb2222-3333-4444-8555-666666666666"
        }

        val secondActor = vm.currentActor.value!!
        assertTrue(secondActor.safeAllowedWorkerTabs.isEmpty())
        assertTrue(resolveVisibleWorkerTabs(secondActor).isEmpty())
        assertEquals("", vm.activeWorkerTabKey.value)
        assertTrue(
            "Second account with allowed_worker_tabs=[] must never inherit previous account's worker scopes or fire worker requests",
            requestedPaths.none { it.startsWith("/api/direct-entry/workers") }
        )
    }

    @Test
    fun `regression 6 - uploader tab uses own submissions endpoint and never calls workers with scope uploader or export with scope all`() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/direct-entry/submissions") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "items": [
                                {
                                  "submission_id": "11111111-2222-4333-8444-555555555555",
                                  "state": "SUBMITTED",
                                  "version": 1,
                                  "entry_count": 2,
                                  "created_at": "2026-10-25T08:00:00Z",
                                  "updated_at": "2026-10-25T08:05:00Z",
                                  "submitted_at": "2026-10-25T08:05:00Z",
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
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "managed",
                              "items": [],
                              "summary": {"total_workers": 0, "project_count": 0, "recruiter_count": 0},
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg6_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg6_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // Case A: allowed_worker_tabs = ["uploader", "managed"] -> "uploader" is excluded from visible tabs, so "managed" is selected directly
        val uploaderAndManagedActor = AppActor(
            appUserId = "66661111-2222-4333-8444-555555555555",
            displayName = "Uploader Và Managed",
            capabilities = listOf("submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("uploader", "managed")
        )
        val currentActorState = androidx.compose.runtime.mutableStateOf(uploaderAndManagedActor)

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = currentActorState.value,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerLoading.value && requestedPaths.any { it.startsWith("/api/direct-entry/workers") }
        }
        composeTestRule.waitForIdle()

        assertEquals("managed", vm.activeWorkerTabKey.value)
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_scope_tab_uploader").assertDoesNotExist()
        assertTrue(
            "Must NEVER call /api/direct-entry/workers?scope=uploader: $requestedPaths",
            requestedPaths.none { it.contains("scope=uploader") }
        )
        assertTrue(
            "Must NEVER export with scope=all: $requestedPaths",
            requestedPaths.none { it.contains("workers/export") && it.contains("scope=all") }
        )

        // Case B: allowed_worker_tabs = ["uploader"] only -> no visible worker scope tabs, never calls /api/direct-entry/workers
        requestedPaths.clear()
        val uploaderOnlyActor = AppActor(
            appUserId = "66662222-2222-4333-8444-555555555555",
            displayName = "Chỉ Uploader",
            capabilities = listOf("submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("uploader")
        )
        currentActorState.value = uploaderOnlyActor
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerLoading.value && vm.activeWorkerTabKey.value.isEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_scope_tab_uploader").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_scope_tab_managed").assertDoesNotExist()
        composeTestRule.onNodeWithTag("export_workers_excel_button").assertDoesNotExist()
        assertTrue(
            "Uploader-only actor must NEVER request /api/direct-entry/workers: $requestedPaths",
            requestedPaths.none { it.startsWith("/api/direct-entry/workers") }
        )
    }

    @Test
    fun `regression 7 - catalog requires entry_create or entry_own and Cap moi requires entry_create and submission_create while null actor fails closed`() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requestedPaths.add(request.path.orEmpty())
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":true,"data":{},"items":[],"has_more":false,"next_cursor":null}""")
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg7_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg7_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. Null actor fails closed -> zero catalog or salary-advance/context calls
        requestedPaths.clear()
        assertNull(vm.currentActor.value)
        vm.loadCatalogIfNeeded(force = true)
        vm.loadSalaryAdvanceContextIfNeeded(force = true)
        vm.refreshOwnSubmissionsForHistory()
        vm.selectWorkerTab("managed")
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertTrue(
            "Null actor must never call catalog or salary-advance/context: $requestedPaths",
            requestedPaths.none {
                it.startsWith("/api/direct-entry/catalog") || it.startsWith("/api/salary-advance/context")
            }
        )

        // 2. Contract predicates for luanpt, recruited-only, uploader-only, entry_own-only, and full creator
        val luanptActor = AppActor(
            appUserId = "77770001-2222-4333-8444-555555555555",
            displayName = "Phạm Thành Luân",
            capabilities = listOf("entry_read", "submission_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = emptyList()
        )
        val recruitedOnlyActor = AppActor(
            appUserId = "77770002-2222-4333-8444-555555555555",
            displayName = "Chỉ Recruited",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )
        val uploaderOnlyActor = AppActor(
            appUserId = "77770003-2222-4333-8444-555555555555",
            displayName = "Chỉ Uploader",
            capabilities = listOf("submission_read", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("uploader")
        )
        val entryOwnOnlyActor = AppActor(
            appUserId = "77770004-2222-4333-8444-555555555555",
            displayName = "Chỉ Entry Own",
            capabilities = listOf("entry_own"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )
        val fullCreatorActor = AppActor(
            appUserId = "77770005-2222-4333-8444-555555555555",
            displayName = "Đủ Quyền Cấp Mới",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("uploader")
        )

        assertFalse(luanptActor.canLoadDirectEntryCatalog())
        assertFalse(luanptActor.canAccessNewEntryScreen())
        assertFalse(recruitedOnlyActor.canLoadDirectEntryCatalog())
        assertFalse(recruitedOnlyActor.canAccessNewEntryScreen())
        assertFalse(uploaderOnlyActor.canLoadDirectEntryCatalog())
        assertFalse(uploaderOnlyActor.canAccessNewEntryScreen())
        assertTrue("entry_own is allowed to read catalog per server contract", entryOwnOnlyActor.canLoadDirectEntryCatalog())
        assertFalse("entry_own without entry_create && submission_create cannot enter Cấp mới", entryOwnOnlyActor.canAccessNewEntryScreen())
        assertTrue(fullCreatorActor.canLoadDirectEntryCatalog())
        assertTrue(fullCreatorActor.canAccessNewEntryScreen())

        // 3. Rendering DirectEntryNewWorkersScreen for luanpt, recruited-only, or uploader-only blocks UI and never calls catalog
        val currentScreenActor = androidx.compose.runtime.mutableStateOf(luanptActor)
        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = currentScreenActor.value,
                    viewModel = vm,
                    onNavigateToWorkersList = {},
                    onBackToDashboard = {}
                )
            }
        }
        for (deniedActor in listOf(luanptActor, recruitedOnlyActor, uploaderOnlyActor)) {
            currentScreenActor.value = deniedActor
            composeTestRule.runOnIdle {
                vm.loadCatalogIfNeeded(force = true, actor = deniedActor)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Bạn không có quyền truy cập chức năng Cấp mới hồ sơ NLĐ.").assertIsDisplayed()
        }
        assertTrue(
            "luanpt, recruited-only, and uploader-only must NEVER request /api/direct-entry/catalog: $requestedPaths",
            requestedPaths.none { it.startsWith("/api/direct-entry/catalog") }
        )
    }

    @Test
    fun `regression 8 - delayed response from Account A after logout and login Account B never commits into Account B state`() {
        var activeAccount = "account_a"
        val accountACatalogStarted = java.util.concurrent.CountDownLatch(1)
        val releaseAccountACatalog = java.util.concurrent.CountDownLatch(1)

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0001-2222-4333-8444-555555555555" else "bbbb0002-2222-4333-8444-555555555555"
                        val caps = if (isA) """["entry_create", "submission_create"]""" else """["entry_read"]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .addHeader("Set-Cookie", "mini_bi_sid=sid_$activeAccount; Path=/; HttpOnly")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "display_name": "${if (isA) "Account A" else "Account B"}",
                                    "capabilities": $caps,
                                    "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                    "self_recruiter_suggestion": null
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/session") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0001-2222-4333-8444-555555555555" else "bbbb0002-2222-4333-8444-555555555555"
                        val tabs = if (isA) """["managed", "uploader"]""" else """[]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "allowed_worker_tabs": $tabs
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/catalog") -> {
                        accountACatalogStarted.countDown()
                        releaseAccountACatalog.await(5, TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "catalog": {
                                    "effective_date": "2026-10-30",
                                    "projects": [{"project_id": "PRJ_STALE_A", "display_name": "Dự án Của A"}],
                                    "recruiters": [],
                                    "banks": [],
                                    "labor_types": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg8_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg8_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. Login as Account A and start an in-flight catalog request
        vm.login("account_a@hrpartner.vn", "passA", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0001-2222-4333-8444-555555555555"
        }
        vm.loadCatalogIfNeeded(effectiveDateIso = "2026-10-30", force = true)
        assertTrue(
            "Expected Account A catalog request to start in-flight",
            accountACatalogStarted.await(5, TimeUnit.SECONDS)
        )

        // 2. While Account A catalog request is still in-flight, logout and login as Account B
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.currentActor.value == null
        }
        activeAccount = "account_b"
        vm.login("account_b@hrpartner.vn", "passB", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "bbbb0002-2222-4333-8444-555555555555"
        }

        // 3. Release Account A's delayed HTTP response -> must NOT overwrite Account B's state
        releaseAccountACatalog.countDown()
        Thread.sleep(250)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals("bbbb0002-2222-4333-8444-555555555555", vm.currentActor.value?.appUserId)
        assertNull("Delayed catalog response from Account A must never commit into Account B state", vm.catalog.value)
    }

    @Test
    fun `regression 9 - overlapping lifecycle calls deduplicate in-flight requests to count 1 per endpoint user and params`() {
        val salaryContextCount = java.util.concurrent.atomic.AtomicInteger(0)
        val workersManagedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val catalogCount = java.util.concurrent.atomic.AtomicInteger(0)

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/salary-advance/context") -> {
                        salaryContextCount.incrementAndGet()
                        MockResponse()
                            .setBodyDelay(200, TimeUnit.MILLISECONDS)
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "data": {
                                    "app_user_id": "99990001-2222-4333-8444-555555555555",
                                    "display_name": "PM Dedupe",
                                    "authorization_date": "2026-10-30",
                                    "is_full_admin": false,
                                    "is_bod": false,
                                    "is_project_manager": true,
                                    "is_project_accountant": false,
                                    "is_supervisory_viewer": false,
                                    "managed_projects": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/workers") && path.contains("scope=managed") -> {
                        workersManagedCount.incrementAndGet()
                        MockResponse()
                            .setBodyDelay(200, TimeUnit.MILLISECONDS)
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "managed",
                                  "items": [],
                                  "summary": {"total_workers": 0, "project_count": 0, "recruiter_count": 0},
                                  "page_size": 25,
                                  "has_more": false,
                                  "next_cursor": null
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/catalog") -> {
                        catalogCount.incrementAndGet()
                        MockResponse()
                            .setBodyDelay(200, TimeUnit.MILLISECONDS)
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "catalog": {
                                    "effective_date": "2026-10-30",
                                    "projects": [],
                                    "recruiters": [],
                                    "banks": [],
                                    "labor_types": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg9_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg9_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val pmActor = AppActor(
            appUserId = "99990001-2222-4333-8444-555555555555",
            displayName = "PM Dedupe",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "recruited")
        )

        // Fire simultaneous overlapping triggers (simulating navigateTo + LaunchedEffect + duplicate callers)
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = pmActor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.runOnIdle {
            vm.loadSalaryAdvanceContextIfNeeded(actor = pmActor)
            vm.loadSalaryAdvanceContextIfNeeded(actor = pmActor)
            vm.ensureInitialWorkerTabLoaded(pmActor)
            vm.selectWorkerTab("managed", actorOverride = pmActor)
            vm.loadCatalogIfNeeded(effectiveDateIso = "2026-10-30", actor = pmActor)
            vm.loadCatalogIfNeeded(effectiveDateIso = "2026-10-30", actor = pmActor)
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerLoading.value &&
                !vm.salaryAdvanceContextLoading.value &&
                !vm.catalogLoading.value &&
                vm.salaryAdvanceContext.value != null &&
                vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        assertEquals("Expected exactly 1 in-flight request to /api/salary-advance/context", 1, salaryContextCount.get())
        assertEquals("Expected exactly 1 in-flight request to /api/direct-entry/workers?scope=managed", 1, workersManagedCount.get())
        assertEquals("Expected exactly 1 in-flight request to /api/direct-entry/catalog", 1, catalogCount.get())
    }

    @Test
    @Config(qualifiers = "w480dp-h2400dp")
    fun `regression 10 - PT409 version conflict on direct edit never blind-retries reloads latest version preserves user draft and rotates idempotency key on re-confirm`() {
        val entryId = "aaaaaaaa-9999-4222-8333-444444444444"
        var currentServerEntryVersion = 3
        var shouldReturnConflict = true
        val capturedEditRequests = CopyOnWriteArrayList<Pair<String, JSONObject>>()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .addHeader("Set-Cookie", "mini_bi_sid=sid_reg10; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0010-2222-4333-8444-555555555555",
                                "display_name": "Admin Direct Edit",
                                "capabilities": ["entry_read", "entry_privileged_edit", "document_upload"],
                                "scopes": [{"kind": "all", "reference": "global", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0010-2222-4333-8444-555555555555",
                                "allowed_worker_tabs": ["managed"]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/entries/$entryId" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "entry": {
                                "entry_id": "$entryId",
                                "submission_id": "bbbbbbbb-1111-4222-8333-444444444444",
                                "version": $currentServerEntryVersion,
                                "project_id": "PRJ_01",
                                "first_work_date": "2026-10-01",
                                "employee_code": "hrp-1026-000101",
                                "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                                "team_id": "TEAM_01",
                                "provider_type": "hrp",
                                "labor_type": "TEMPORARY",
                                "labor_type_display": "Thời vụ",
                                "worker_details": {
                                  "display_name": "Tên Trên Máy Chủ v$currentServerEntryVersion",
                                  "gender": {"state": "provided", "value": "MALE"},
                                  "national_id": {"state": "provided", "value": "001098012345"}
                                },
                                "payment": {"state": "empty"},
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
                    path == "/api/direct-entry/entries/$entryId/privileged-edit" && request.method == "POST" -> {
                        val idempKey = request.getHeader("Idempotency-Key").orEmpty()
                        val bodyJson = JSONObject(request.body.readUtf8())
                        capturedEditRequests.add(idempKey to bodyJson)
                        if (shouldReturnConflict) {
                            currentServerEntryVersion = 7
                            MockResponse()
                                .setResponseCode(409)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"code":"CONFLICT","message":"Version conflict"}""")
                        } else {
                            currentServerEntryVersion = 8
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":true,"entry_id":"$entryId","version":8}""")
                        }
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg10_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg10_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val workerRow = sampleWorker(
            entryId = entryId,
            canView = true,
            canProposeChange = false,
            canDirectEdit = true
        ).copy(entryVersion = 3)

        // Authenticate session first so currentActor has entry_direct_edit capability
        vm.login("admin_reg10@hrpartner.vn", "pass10", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0010-2222-4333-8444-555555555555"
        }

        // 1. Open Direct Edit -> loads baseline version 3
        vm.openDirectEdit(workerRow)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value?.second?.version == 3
        }

        composeTestRule.setContent {
            val targetPair = vm.directEditTarget.collectAsState().value
            val busy = vm.workerMutationBusy.collectAsState().value
            val error = vm.workerMutationError.collectAsState().value
            MyApplicationTheme {
                if (targetPair != null) {
                    WorkerPrivilegedEditDialog(
                        worker = targetPair.first,
                        baselineDetail = targetPair.second,
                        catalog = null,
                        busy = busy,
                        error = error,
                        onDismiss = { vm.closeDirectEdit() },
                        onSubmit = { ver, patch, reason ->
                            vm.submitDirectEdit(entryId, ver, patch, reason)
                        },
                        renderInDialog = false
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 2. User edits display_name to "Nguyễn Văn Bản Nháp Giữ Nguyên" and clicks Save -> server returns 409 CONFLICT
        composeTestRule.onNodeWithTag("direct_edit_display_name_input")
            .performScrollTo()
            .performTextReplacement("Nguyễn Văn Bản Nháp Giữ Nguyên")
        composeTestRule.onNodeWithTag("direct_edit_save_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerMutationBusy.value &&
                capturedEditRequests.size == 1 &&
                vm.directEditTarget.value?.second?.version == 7
        }
        composeTestRule.waitForIdle()

        // Must NOT blind-retry (only 1 POST request sent), must reload version 7, keep dialog open, and preserve user's draft input
        assertEquals("Must not automatically blind-retry on 409 CONFLICT", 1, capturedEditRequests.size)
        assertEquals(3, capturedEditRequests[0].second.getInt("expected_entry_version"))
        assertEquals(7, vm.directEditTarget.value?.second?.version)
        assertTrue(vm.workerMutationError.value.orEmpty().contains("thay đổi trên máy chủ"))
        composeTestRule.onNodeWithTag("direct_edit_display_name_input")
            .assertTextContains("Nguyễn Văn Bản Nháp Giữ Nguyên")

        // 3. User reviews and confirms Save again -> sends refreshed expected_entry_version = 7 and a fresh Idempotency-Key
        shouldReturnConflict = false
        composeTestRule.onNodeWithTag("direct_edit_save_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerMutationBusy.value && capturedEditRequests.size == 2
        }
        composeTestRule.waitForIdle()

        val firstKey = capturedEditRequests[0].first
        val secondKey = capturedEditRequests[1].first
        assertTrue(firstKey.isNotBlank() && secondKey.isNotBlank())
        assertFalse("Re-submission after 409 must use a fresh Idempotency-Key", firstKey == secondKey)
        assertEquals(
            "Re-submission after user review must send refreshed expected_entry_version = 7",
            7,
            capturedEditRequests[1].second.getInt("expected_entry_version")
        )
        assertEquals(
            "Nguyễn Văn Bản Nháp Giữ Nguyên",
            capturedEditRequests[1].second.getJSONObject("patch").getJSONObject("worker_details").getString("display_name")
        )
    }

    @Test
    fun `regression 11 - delayed loadMoreWorkersOrSubmissions openEntryDetail and openDirectEdit from Account A never mutate Account B state`() {
        var activeAccount = "account_a"
        var initialLoadDone = false
        val loadMoreStarted = java.util.concurrent.CountDownLatch(1)
        val openDetailStarted = java.util.concurrent.CountDownLatch(1)
        val releaseAccountAResponses = java.util.concurrent.CountDownLatch(1)
        val entryIdA = "aaaaaaaa-1111-4222-8333-444444444444"

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0011-2222-4333-8444-555555555555" else "bbbb0011-2222-4333-8444-555555555555"
                        val caps = if (isA) """["entry_read", "entry_privileged_edit", "document_upload"]""" else """["entry_read"]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .addHeader("Set-Cookie", "mini_bi_sid=sid_$activeAccount; Path=/; HttpOnly")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "display_name": "${if (isA) "Account A" else "Account B"}",
                                    "capabilities": $caps,
                                    "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                    "self_recruiter_suggestion": null
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/session") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0011-2222-4333-8444-555555555555" else "bbbb0011-2222-4333-8444-555555555555"
                        val tabs = if (isA) """["managed"]""" else """[]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "allowed_worker_tabs": $tabs
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/workers") && path.contains("cursor=cur-a-page-2") -> {
                        loadMoreStarted.countDown()
                        releaseAccountAResponses.await(5, TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "managed",
                                  "items": [
                                    {
                                      "entry_id": "eeeeeeee-2222-4222-8333-444444444444",
                                      "submission_id": "bbbbbbbb-2222-4222-8333-444444444444",
                                      "entry_version": 1,
                                      "employee_code": "hrp-1026-000202",
                                      "display_name": "Công Nhân Trang 2 Của A",
                                      "project_id": "PRJ_01",
                                      "project_display": "Dự án A",
                                      "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                                      "recruiter_display": "Tuyển A",
                                      "provider_type": "hrp",
                                      "labor_type": "TEMPORARY",
                                      "labor_type_display": "Thời vụ",
                                      "first_work_date": "2026-10-01",
                                      "employment_status": "ON",
                                      "employment_effective_date": "2026-10-01",
                                      "employment_status_version": 1,
                                      "allowed_actions": {"view": true, "propose_change": false, "direct_edit": true}
                                    }
                                  ],
                                  "summary": {"total_workers": 2, "project_count": 1, "recruiter_count": 1},
                                  "page_size": 25,
                                  "has_more": false,
                                  "next_cursor": null
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/workers") -> {
                        initialLoadDone = true
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "scope": "managed",
                                  "items": [
                                    {
                                      "entry_id": "$entryIdA",
                                      "submission_id": "bbbbbbbb-1111-4222-8333-444444444444",
                                      "entry_version": 1,
                                      "employee_code": "hrp-1026-000101",
                                      "display_name": "Công Nhân Trang 1 Của A",
                                      "project_id": "PRJ_01",
                                      "project_display": "Dự án A",
                                      "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                                      "recruiter_display": "Tuyển A",
                                      "provider_type": "hrp",
                                      "labor_type": "TEMPORARY",
                                      "labor_type_display": "Thời vụ",
                                      "first_work_date": "2026-10-01",
                                      "employment_status": "ON",
                                      "employment_effective_date": "2026-10-01",
                                      "employment_status_version": 1,
                                      "allowed_actions": {"view": true, "propose_change": false, "direct_edit": true}
                                    }
                                  ],
                                  "summary": {"total_workers": 2, "project_count": 1, "recruiter_count": 1},
                                  "page_size": 25,
                                  "has_more": true,
                                  "next_cursor": "cur-a-page-2"
                                }
                                """.trimIndent()
                            )
                    }
                    path == "/api/direct-entry/entries/$entryIdA" && request.method == "GET" -> {
                        openDetailStarted.countDown()
                        releaseAccountAResponses.await(5, TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "entry": {
                                    "entry_id": "$entryIdA",
                                    "submission_id": "bbbbbbbb-1111-4222-8333-444444444444",
                                    "version": 2,
                                    "project_id": "PRJ_01",
                                    "first_work_date": "2026-10-01",
                                    "employee_code": "hrp-1026-000101",
                                    "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                                    "provider_type": "hrp",
                                    "labor_type": "TEMPORARY",
                                    "worker_details": {"display_name": "Chi Tiết Của A"},
                                    "payment": {"state": "empty"},
                                    "employment_status": {"status": "ON", "effective_date": "2026-10-01", "version": 1},
                                    "documents": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg11_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg11_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. Login Account A and load initial page 1 (which sets workerNextCursor = "cur-a-page-2")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            !vm.sessionBootstrapping.value
        }
        vm.login("account_a@hrpartner.vn", "passA", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            !vm.loginBusy.value &&
                vm.currentActor.value?.appUserId == "aaaa0011-2222-4333-8444-555555555555" &&
                vm.currentActor.value?.allowedWorkerTabs == listOf("managed")
        }
        vm.ensureInitialWorkerTabLoaded(vm.currentActor.value!!)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            initialLoadDone && vm.workerRows.value.size == 1 && vm.workerHasMore.value
        }

        val workerRowA = vm.workerRows.value.first()

        // 2. Account A starts loadMoreWorkersOrSubmissions AND openEntryDetail / openDirectEdit (held in-flight)
        vm.loadMoreWorkersOrSubmissions()
        vm.openEntryDetail(entryIdA)
        vm.openDirectEdit(workerRowA)
        assertTrue("Expected Account A loadMore to start", loadMoreStarted.await(5, TimeUnit.SECONDS))
        assertTrue("Expected Account A openEntryDetail/openDirectEdit to start", openDetailStarted.await(5, TimeUnit.SECONDS))

        // 3. Logout Account A and login Account B before Account A responses complete
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            vm.currentActor.value == null
        }
        activeAccount = "account_b"
        vm.login("account_b@hrpartner.vn", "passB", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10)
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "bbbb0011-2222-4333-8444-555555555555"
        }

        // 4. Release Account A's delayed load-more and detail responses -> Account B state must contain zero data from A
        releaseAccountAResponses.countDown()
        Thread.sleep(250)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals("bbbb0011-2222-4333-8444-555555555555", vm.currentActor.value?.appUserId)
        assertTrue("Account B workerRows must not contain appended items from Account A", vm.workerRows.value.isEmpty())
        assertNull("Account B selectedEntryDetail must be null", vm.selectedEntryDetail.value)
        assertNull("Account B directEditTarget must be null", vm.directEditTarget.value)
        assertFalse("Account B workerLoading must be false", vm.workerLoading.value)
        assertFalse("Account B workerMutationBusy must be false", vm.workerMutationBusy.value)
    }

    @Test
    fun `regression 12 - delayed PT409 reload for direct edit and work report from Account A never mutates Account B state`() {
        var activeAccount = "account_a"
        val entryIdA = "aaaaaaaa-1212-4222-8333-444444444444"
        val obligationIdA = "dddddddd-1212-4222-8333-444444444444"
        var holdReloads = false
        val entryReloadStarted = java.util.concurrent.CountDownLatch(1)
        val obligationReloadStarted = java.util.concurrent.CountDownLatch(1)
        val releaseReloads = java.util.concurrent.CountDownLatch(1)

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0012-2222-4333-8444-555555555555" else "bbbb0012-2222-4333-8444-555555555555"
                        val caps = if (isA) """["entry_read", "entry_privileged_edit", "document_upload"]""" else """["entry_read"]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .addHeader("Set-Cookie", "mini_bi_sid=sid_$activeAccount; Path=/; HttpOnly")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "display_name": "${if (isA) "Account A" else "Account B"}",
                                    "capabilities": $caps,
                                    "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                    "self_recruiter_suggestion": null
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/direct-entry/session") -> {
                        val isA = activeAccount == "account_a"
                        val userId = if (isA) "aaaa0012-2222-4333-8444-555555555555" else "bbbb0012-2222-4333-8444-555555555555"
                        val tabs = if (isA) """["managed"]""" else """[]"""
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$userId",
                                    "allowed_worker_tabs": $tabs
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path == "/api/direct-entry/entries/$entryIdA/privileged-edit" && request.method == "POST" -> MockResponse()
                        .setResponseCode(409)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"CONFLICT","message":"Version conflict"}""")
                    path == "/api/direct-entry/entries/$entryIdA" && request.method == "GET" -> {
                        if (holdReloads) {
                            entryReloadStarted.countDown()
                            releaseReloads.await(5, TimeUnit.SECONDS)
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "entry": {
                                    "entry_id": "$entryIdA",
                                    "submission_id": "bbbbbbbb-1212-4222-8333-444444444444",
                                    "version": ${if (holdReloads) 9 else 3},
                                    "project_id": "PRJ_01",
                                    "first_work_date": "2026-10-01",
                                    "employee_code": "hrp-1026-000101",
                                    "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                                    "provider_type": "hrp",
                                    "labor_type": "TEMPORARY",
                                    "worker_details": {"display_name": "Hồ Sơ Của A"},
                                    "payment": {"state": "empty"},
                                    "employment_status": {"status": "ON", "effective_date": "2026-10-01", "version": 1},
                                    "documents": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path == "/api/work-reports/submissions/$obligationIdA/submit" && request.method == "POST" -> MockResponse()
                        .setResponseCode(409)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"CONFLICT","message":"Obligation conflict"}""")
                    path == "/api/work-reports/obligations/$obligationIdA" && request.method == "GET" -> {
                        if (holdReloads) {
                            obligationReloadStarted.countDown()
                            releaseReloads.await(5, TimeUnit.SECONDS)
                        }
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "data": {
                                    "obligation": {
                                      "obligation_id": "$obligationIdA",
                                      "template_id": "dddd1111-eeee-4222-8333-ffff44445555",
                                      "period_type": "DAILY",
                                      "period_key": "2026-10-30",
                                      "period_start_date": "2026-10-30",
                                      "period_end_date": "2026-10-30",
                                      "due_at": "2026-12-31T17:00:00Z",
                                      "is_mandatory": true,
                                      "obligation_status": "ACTIVE",
                                      "version": 5,
                                      "is_overdue": false
                                    },
                                    "template": {
                                      "template_code": "TPL_A",
                                      "display_name": "Báo Cáo Của A",
                                      "schema_json": {"contract_version": "work-report-schema/1.0", "sections": [], "fields": []}
                                    },
                                    "submission": {
                                      "submission_id": "99991111-2222-4333-8444-555566667777",
                                      "state": "DRAFT",
                                      "version": 5,
                                      "draft_payload_json": {}
                                    },
                                    "revisions": [],
                                    "latest_review_event": null
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg12_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg12_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. Login Account A and open Direct Edit + Work Report Obligation Editor
        vm.login("account_a@hrpartner.vn", "passA", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0012-2222-4333-8444-555555555555"
        }

        val workerRow = sampleWorker(entryId = entryIdA, canView = true, canProposeChange = false, canDirectEdit = true)
        val obligationEntityA = WorkReportObligationEntity(
            obligationId = obligationIdA,
            templateId = "dddd1111-eeee-4222-8333-ffff44445555",
            templateCode = "TPL_A",
            templateName = "Báo Cáo Của A",
            periodType = "DAILY",
            periodKey = "2026-10-30",
            periodStartDate = "2026-10-30",
            periodEndDate = "2026-10-30",
            dueAtIso = "2026-12-31T17:00:00Z",
            isMandatory = true,
            obligationStatus = "ACTIVE",
            submissionId = "99991111-2222-4333-8444-555566667777",
            submissionState = "DRAFT",
            submissionVersion = 1,
            obligationVersion = 1,
            schemaJsonRaw = "{}",
            payloadJsonRaw = "{}",
            latestReviewDecision = null,
            latestReviewReason = null,
            submittedAtIso = null
        )
        vm.openDirectEdit(workerRow)
        vm.openObligationEditor(obligationEntityA)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value?.second?.version == 3 &&
                vm.editingObligation.value?.obligationVersion == 5
        }

        // 2. Hold PT409 reload requests, then trigger submitDirectEdit and submitWorkReportFinal (both get 409 CONFLICT)
        holdReloads = true
        val patch = JSONObject().put("worker_details", JSONObject().put("display_name", "Sửa Bởi A"))
        vm.submitDirectEdit(entryIdA, 3, patch, null)
        vm.submitWorkReportFinal(obligationEntityA, JSONObject())

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            entryReloadStarted.count == 0L && obligationReloadStarted.count == 0L
        }

        // 3. Switch session to Account B while PT409 reload requests are still held in-flight
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.currentActor.value == null
        }
        activeAccount = "account_b"
        vm.login("account_b@hrpartner.vn", "passB", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "bbbb0012-2222-4333-8444-555555555555"
        }
        vm.clearBanner()

        // 4. Release PT409 reload responses -> Account B's editor/detail/banner/error must remain untouched
        releaseReloads.countDown()
        Thread.sleep(250)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals("bbbb0012-2222-4333-8444-555555555555", vm.currentActor.value?.appUserId)
        assertNull("Account B directEditTarget must remain null", vm.directEditTarget.value)
        assertNull("Account B editingObligation must remain null", vm.editingObligation.value)
        assertNull("Account B workerMutationError must remain null", vm.workerMutationError.value)
        assertNull("Account B workReportsError must remain null", vm.workReportsError.value)
        assertNull("Account B statusBannerMessage must remain null", vm.statusBannerMessage.value)
    }

    @Test
    fun `regression 13 - null actor and missing capabilities fail closed with 0 network requests for retryDirectEditDocument submitDirectEdit openDirectEdit openEntryDetail and loadMore`() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        var currentCaps = """["entry_read", "entry_privileged_edit"]"""

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add("${request.method} $path")
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .addHeader("Set-Cookie", "mini_bi_sid=sid_reg13; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0013-2222-4333-8444-555555555555",
                                "display_name": "Actor No Doc Upload",
                                "capabilities": $currentCaps,
                                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0013-2222-4333-8444-555555555555",
                                "allowed_worker_tabs": ["managed"]
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg13_cookies_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg13_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val entryId = "aaaaaaaa-1313-4222-8333-444444444444"
        val workerRow = sampleWorker(entryId = entryId, canView = true, canProposeChange = true, canDirectEdit = true)
        val tempFile = File(app.cacheDir, "reg13_test_doc_${System.nanoTime()}.jpg").apply {
            writeBytes(ByteArray(128) { 1 })
        }
        val stagedPortrait = com.example.data.StagedDocumentRef(
            stageId = "",
            documentType = "WORKER_PORTRAIT",
            fileName = "portrait.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 128L,
            localFilePath = tempFile.absolutePath
        )

        // Part 1: currentActor == null -> 0 network requests across all direct-edit / detail / pagination / retry operations
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        assertNull(vm.currentActor.value)
        recordedPaths.clear()
        vm.attachDirectEditStagedDocument("WORKER_PORTRAIT", stagedPortrait)
        vm.openEntryDetail(entryId)
        vm.openDirectEdit(workerRow)
        vm.openProposeChange(workerRow)
        vm.submitDirectEdit(entryId, 1, JSONObject().put("worker_details", JSONObject().put("display_name", "Test")), null)
        vm.retryDirectEditDocument("WORKER_PORTRAIT")
        vm.loadMoreWorkersOrSubmissions()
        Thread.sleep(150)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        val nullActorSnapshot = synchronized(recordedPaths) { recordedPaths.toList() }
        assertTrue(
            "When currentActor == null, privileged-edit / retry / upload / detail / loadMore must make 0 network requests, but saw: $nullActorSnapshot",
            nullActorSnapshot.isEmpty()
        )

        // Part 2: Actor logged in WITHOUT document_upload capability -> retryDirectEditDocument and document-only submitDirectEdit make 0 network requests
        vm.login("nodoc@hrpartner.vn", "pass13", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0013-2222-4333-8444-555555555555"
        }
        assertFalse(vm.currentActor.value!!.hasCapability("document_upload"))

        val tempFile2 = File(app.cacheDir, "reg13_test_doc2_${System.nanoTime()}.jpg").apply {
            writeBytes(ByteArray(128) { 1 })
        }
        val stagedPortrait2 = com.example.data.StagedDocumentRef(
            stageId = "",
            documentType = "WORKER_PORTRAIT",
            fileName = "portrait2.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 128L,
            localFilePath = tempFile2.absolutePath
        )
        recordedPaths.clear()
        vm.attachDirectEditStagedDocument("WORKER_PORTRAIT", stagedPortrait2)
        vm.retryDirectEditDocument("WORKER_PORTRAIT")
        vm.submitDirectEdit(entryId, 1, JSONObject(), null)
        Thread.sleep(150)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        val uploadOrEditRequests = synchronized(recordedPaths) { recordedPaths.toList() }.filter {
            it.contains("/documents") || it.contains("/privileged-edit") || it.contains("/entries/")
        }
        assertTrue(
            "Actor without document_upload must make 0 document upload / retry requests, but saw: $uploadOrEditRequests",
            uploadOrEditRequests.isEmpty()
        )
        tempFile.delete()
        tempFile2.delete()
    }

    @Test
    @Config(qualifiers = "w480dp-h2400dp")
    fun `regression 14 - rapid worker switches in same session keep latest worker B for openEntryDetail openProposeChange and openDirectEdit and close invalidates pending`() {
        val entryIdA = "aaaa1414-1111-4333-8444-555555555555"
        val entryIdB = "bbbb1414-2222-4333-8444-555555555555"
        val entryIdC = "cccc1414-3333-4333-8444-555555555555"

        val releaseWorkerALatch = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val releaseWorkerCLatch = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val entryAStarted = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val entryCStarted = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))

        fun entryJson(entryId: String, version: Int, code: String, name: String): String =
            """
            {
              "ok": true,
              "entry": {
                "entry_id": "$entryId",
                "submission_id": "bbbbbbbb-1414-4222-8333-444444444444",
                "version": $version,
                "project_id": "p1",
                "first_work_date": "2026-10-01",
                "employee_code": "$code",
                "recruiter_id": "cccccccc-1111-4222-8333-444444444444",
                "provider_type": "hrp",
                "labor_type": "TEMPORARY",
                "worker_details": {"display_name": "$name"},
                "payment": {"state": "empty"},
                "employment_status": {"status": "ON", "effective_date": "2026-10-01", "version": 1},
                "documents": []
              }
            }
            """.trimIndent()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .addHeader("Set-Cookie", "mini_bi_sid=sid_reg14; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0014-2222-4333-8444-555555555555",
                                "display_name": "Account 14",
                                "capabilities": ["entry_read", "entry_privileged_edit", "change_request_create", "document_upload"],
                                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "aaaa0014-2222-4333-8444-555555555555",
                                "allowed_worker_tabs": ["managed"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "effective_date": "2026-11-09",
                                "projects": [{"project_id": "p1", "code": "P1", "display_name": "Dự án 1"}],
                                "recruiters": [],
                                "banks": [],
                                "labor_types": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.contains("/api/direct-entry/entries/$entryIdA") -> {
                        entryAStarted.get().countDown()
                        releaseWorkerALatch.get().await(5, java.util.concurrent.TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(entryJson(entryIdA, 1, "hrp-1026-000114", "Hồ Sơ Chậm A"))
                    }
                    path.contains("/api/direct-entry/entries/$entryIdB") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(entryJson(entryIdB, 2, "hrp-1026-000214", "Hồ Sơ Nhanh B"))
                    path.contains("/api/direct-entry/entries/$entryIdC") -> {
                        entryCStarted.get().countDown()
                        releaseWorkerCLatch.get().await(5, java.util.concurrent.TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(entryJson(entryIdC, 3, "hrp-1026-000314", "Hồ Sơ Đã Đóng C"))
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg14_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg14_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        vm.login("user14@hrpartner.vn", "pass14", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0014-2222-4333-8444-555555555555"
        }

        val workerA = sampleWorker(entryId = entryIdA, canView = true, canProposeChange = true, canDirectEdit = true)
        val workerB = sampleWorker(entryId = entryIdB, canView = true, canProposeChange = true, canDirectEdit = true)
        val workerC = sampleWorker(entryId = entryIdC, canView = true, canProposeChange = true, canDirectEdit = true)

        // 1. openEntryDetail: A slow, B fast -> final state must remain B after A finishes
        entryAStarted.set(java.util.concurrent.CountDownLatch(1))
        releaseWorkerALatch.set(java.util.concurrent.CountDownLatch(1))
        vm.openEntryDetail(entryIdA)
        assertTrue("Expected openEntryDetail(A) request to start", entryAStarted.get().await(5, java.util.concurrent.TimeUnit.SECONDS))
        vm.openEntryDetail(entryIdB)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.selectedEntryDetail.value?.entryId == entryIdB
        }
        releaseWorkerALatch.get().countDown()
        Thread.sleep(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals("openEntryDetail must keep B and ignore late A", entryIdB, vm.selectedEntryDetail.value?.entryId)
        assertEquals("Hồ Sơ Nhanh B", vm.selectedEntryDetail.value?.displayName)

        // 2. openProposeChange: A slow, B fast -> final state must remain B after A finishes
        entryAStarted.set(java.util.concurrent.CountDownLatch(1))
        releaseWorkerALatch.set(java.util.concurrent.CountDownLatch(1))
        vm.openProposeChange(workerA)
        assertTrue("Expected openProposeChange(A) request to start", entryAStarted.get().await(5, java.util.concurrent.TimeUnit.SECONDS))
        vm.openProposeChange(workerB)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.proposeChangeTarget.value?.first?.entryId == entryIdB &&
                vm.proposeChangeTarget.value?.second?.entryId == entryIdB
        }
        releaseWorkerALatch.get().countDown()
        Thread.sleep(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals("openProposeChange must keep B and ignore late A", entryIdB, vm.proposeChangeTarget.value?.first?.entryId)
        assertEquals(entryIdB, vm.proposeChangeTarget.value?.second?.entryId)

        // 3. openDirectEdit: A slow, B fast -> final state must remain B after A finishes
        entryAStarted.set(java.util.concurrent.CountDownLatch(1))
        releaseWorkerALatch.set(java.util.concurrent.CountDownLatch(1))
        vm.openDirectEdit(workerA)
        assertTrue("Expected openDirectEdit(A) request to start", entryAStarted.get().await(5, java.util.concurrent.TimeUnit.SECONDS))
        vm.openDirectEdit(workerB)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value?.first?.entryId == entryIdB &&
                vm.directEditTarget.value?.second?.entryId == entryIdB
        }
        releaseWorkerALatch.get().countDown()
        Thread.sleep(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertEquals("openDirectEdit must keep B and ignore late A", entryIdB, vm.directEditTarget.value?.first?.entryId)
        assertEquals(entryIdB, vm.directEditTarget.value?.second?.entryId)
        assertEquals("Hồ Sơ Nhanh B", vm.directEditTarget.value?.second?.displayName)

        // 4. closeEntryDetail / closeProposeChange / closeDirectEdit must invalidate in-flight requests
        entryCStarted.set(java.util.concurrent.CountDownLatch(3))
        releaseWorkerCLatch.set(java.util.concurrent.CountDownLatch(1))
        vm.openEntryDetail(entryIdC)
        vm.openProposeChange(workerC)
        vm.openDirectEdit(workerC)
        assertTrue("Expected C requests to start", entryCStarted.get().await(5, java.util.concurrent.TimeUnit.SECONDS))
        vm.closeEntryDetail()
        vm.closeProposeChange()
        vm.closeDirectEdit()
        releaseWorkerCLatch.get().countDown()
        Thread.sleep(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertNull("Closed entryDetail must remain null after pending C finishes", vm.selectedEntryDetail.value)
        assertNull("Closed proposeChangeTarget must remain null after pending C finishes", vm.proposeChangeTarget.value)
        assertNull("Closed directEditTarget must remain null after pending C finishes", vm.directEditTarget.value)
    }

    @Test
    @Config(qualifiers = "w480dp-h1800dp")
    fun `regression 15 - main menu replaces Cap moi with Tuyen dung and Workers screen gates Cap moi button by entry_create and submission_create while preserving draft`() {
        val fullActor = AppActor(
            appUserId = "aaaa0015-2222-4333-8444-555555555551",
            displayName = "Tuyển Dụng Đủ Quyền",
            capabilities = listOf("entry_create", "submission_create", "entry_own"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed", "uploader")
        )
        val noNewEntryActor = AppActor(
            appUserId = "aaaa0015-2222-4333-8444-555555555552",
            displayName = "Không Quyền Cấp Mới",
            capabilities = listOf("entry_own"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )
        val noWorkerTabsActor = AppActor(
            appUserId = "aaaa0015-2222-4333-8444-555555555553",
            displayName = "Không Tab Nhân Sự",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = emptyList()
        )

        // 1-3. Main menu priority order (`[DASHBOARD, CRM?, WORKERS?, ATTENDANCE, WORK_REPORTS, RECRUITMENT]`),
        // never contains NEW_ENTRY, and legacy 404 hosts (`isHomeSummaryAvailable = false`) hide DASHBOARD for empty-capability actors
        assertEquals(
            listOf(
                com.example.ui.MainDestination.DASHBOARD,
                com.example.ui.MainDestination.WORKERS,
                com.example.ui.MainDestination.ATTENDANCE,
                com.example.ui.MainDestination.WORK_REPORTS,
                com.example.ui.MainDestination.RECRUITMENT
            ),
            com.example.ui.resolveMainNavigationDestinations(fullActor)
        )
        assertEquals(
            listOf(
                com.example.ui.MainDestination.DASHBOARD,
                com.example.ui.MainDestination.WORKERS,
                com.example.ui.MainDestination.ATTENDANCE,
                com.example.ui.MainDestination.WORK_REPORTS,
                com.example.ui.MainDestination.RECRUITMENT
            ),
            com.example.ui.resolveMainNavigationDestinations(noNewEntryActor)
        )
        assertEquals(
            listOf(
                com.example.ui.MainDestination.DASHBOARD,
                com.example.ui.MainDestination.ATTENDANCE,
                com.example.ui.MainDestination.WORK_REPORTS,
                com.example.ui.MainDestination.RECRUITMENT
            ),
            com.example.ui.resolveMainNavigationDestinations(noWorkerTabsActor)
        )
        assertEquals(
            listOf(
                com.example.ui.MainDestination.ATTENDANCE,
                com.example.ui.MainDestination.WORK_REPORTS,
                com.example.ui.MainDestination.RECRUITMENT
            ),
            com.example.ui.resolveMainNavigationDestinations(noWorkerTabsActor, isHomeSummaryAvailable = false)
        )
        assertFalse(com.example.ui.resolveMainNavigationDestinations(fullActor).contains(com.example.ui.MainDestination.NEW_ENTRY))

        // 4-5. Workers screen button gating & draft preservation when opening NEW_ENTRY from Workers
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg15_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg15_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = "http://127.0.0.1:1",
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, null, cookieFile, prefsFile)

        val currentActorState = androidx.compose.runtime.mutableStateOf(noNewEntryActor)
        val showNewEntryScreen = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MyApplicationTheme {
                val actor = currentActorState.value
                if (showNewEntryScreen.value) {
                    DirectEntryNewWorkersScreen(
                        actor = actor,
                        viewModel = vm,
                        onNavigateToWorkersList = {
                            vm.navigateTo(com.example.ui.MainDestination.WORKERS)
                            showNewEntryScreen.value = false
                        },
                        onBackToDashboard = {
                            vm.navigateTo(com.example.ui.MainDestination.DASHBOARD)
                            showNewEntryScreen.value = false
                        }
                    )
                } else {
                    WorkersAndDirectEntryScreen(
                        actor = actor,
                        viewModel = vm,
                        onBackToDashboard = {},
                        onSelectScopeTab = {},
                        onOpenNewEntryScreen = {
                            vm.navigateTo(com.example.ui.MainDestination.NEW_ENTRY)
                            showNewEntryScreen.value = true
                        }
                    )
                }
            }
        }

        // Without entry_create && submission_create -> button does not exist
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertDoesNotExist()

        // With entry_create && submission_create -> button exists, and tapping it navigates to NEW_ENTRY while preserving draft
        vm.ensureInitialNewWorkerDraftRow()
        vm.newWorkerDraftRows[0] = vm.newWorkerDraftRows[0].copy(fullName = "Hồ Sơ Nháp Đang Giữ")
        composeTestRule.runOnIdle {
            currentActorState.value = fullActor
            vm.navigateTo(com.example.ui.MainDestination.WORKERS)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").performClick()
        composeTestRule.waitForIdle()
        assertTrue(showNewEntryScreen.value)
        assertEquals("Hồ Sơ Nháp Đang Giữ", vm.newWorkerDraftRows.first().fullName)
    }

    @Test
    @Config(qualifiers = "w480dp-h2200dp")
    fun `regression 16 - recruitment posts pagination, snapshot retry once, stale response guard, 404 detail removal, read-only UI, and session purge`() {
        val brief1 = "11111111-2222-4333-8444-555555555501"
        val brief2 = "11111111-2222-4333-8444-555555555502"
        val briefSlow = "11111111-2222-4333-8444-555555555599"
        val slowDetailStarted = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val releaseSlowDetail = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val snapshotInvalidMode = java.util.concurrent.atomic.AtomicBoolean(false)
        val notFoundDetailMode = java.util.concurrent.atomic.AtomicBoolean(false)
        val recordedPaths = CopyOnWriteArrayList<String>()

        fun buildPostJson(briefId: String, projectName: String, creatorName: String): String = """
            {
              "brief_id": "$briefId",
              "version": 1,
              "status": "PUBLISHED",
              "project": {
                "project_id": "aaaaaaaa-1111-4222-8333-444444444401",
                "display_name": "$projectName"
              },
              "industrial_park": {
                "industrial_park_id": "aaaaaaaa-1111-4222-8333-444444444402",
                "industrial_park_code": "KCN_YEN_PHONG",
                "display_name": "KCN Yên Phong",
                "active": true
              },
              "province": {
                "province_id": "aaaaaaaa-1111-4222-8333-444444444403",
                "province_code": "BAC_NINH",
                "display_name": "Bắc Ninh"
              },
              "published_at": "2026-11-10T08:00:00Z",
              "updated_at": "2026-11-10T08:00:00Z",
              "withdrawn_at": null,
              "created_by_display_name": "$creatorName",
              "updated_by_display_name": "$creatorName",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Công ty Điện tử A",
                "investment_origin": null,
                "manufacturing_industry": "Điện tử",
                "job_description": "Vận hành máy",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca 12h",
                "manager_name": "Tên Quản Lý Cấm Hiển Thị",
                "manager_phone": "0912345678",
                "labor_types": [{"labor_type_key": "thoi_vu", "display_name": "Thời vụ"}],
                "supply_schedule_text": null,
                "expected_headcount": 100
              },
              "candidate": {
                "age_min": 18,
                "age_max": 38,
                "gender_requirement": "ANY",
                "education_requirement": "NONE",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": true,
                "entry_assessment_text": null,
                "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "8500000",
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
                "average_income_min_vnd": "9000000",
                "average_income_max_vnd": "13000000",
                "salary_payment_schedule": "Ngày 15",
                "salary_advance_available": true,
                "salary_advance_amount_vnd": "1000000",
                "salary_advance_schedule": "Thứ 6",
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

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Set-Cookie", "mini_bi_session=sess-16; Path=/; HttpOnly")
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "user": {"id": "aaaa0016-2222-4333-8444-555555555555", "username": "rec.16", "fullName": "Recruiter 16", "role": "STAFF"},
                              "actor": {
                                "app_user_id": "aaaa0016-2222-4333-8444-555555555555",
                                "display_name": "Recruiter 16",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "allowed_worker_tabs": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/recruitment-posts?") -> {
                        if (path.contains("cursor=cur-p2")) {
                            if (snapshotInvalidMode.get()) {
                                MockResponse()
                                    .setResponseCode(400)
                                    .setHeader("Content-Type", "application/json")
                                    .setBody("""{"ok":false,"error":{"code":"RECRUITMENT_POST_SNAPSHOT_INVALID","message":"Snapshot expired"}}""")
                            } else {
                                MockResponse()
                                    .setResponseCode(200)
                                    .setHeader("Content-Type", "application/json")
                                    .setBody(
                                        """
                                        {
                                          "ok": true,
                                          "data": {
                                            "items": [
                                              ${buildPostJson(brief1, "Dự Án 1 Trùng", "Người Tạo Chính Xác")},
                                              ${buildPostJson(brief2, "Dự Án 2 Mới", "Người Tạo 2")}
                                            ],
                                            "page_size": 10,
                                            "has_more": false,
                                            "next_cursor": null,
                                            "snapshot_token": "snap-p1"
                                          }
                                        }
                                        """.trimIndent()
                                    )
                            }
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "items": [${buildPostJson(brief1, "Dự Án 1", "Người Tạo Chính Xác")}],
                                        "page_size": 10,
                                        "has_more": true,
                                        "next_cursor": "cur-p2",
                                        "snapshot_token": "snap-p1"
                                      }
                                    }
                                    """.trimIndent()
                                )
                        }
                    }
                    path.contains("/api/recruitment-posts/$briefSlow") -> {
                        slowDetailStarted.get().countDown()
                        releaseSlowDetail.get().await(5, java.util.concurrent.TimeUnit.SECONDS)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"data":{"post":${buildPostJson(briefSlow, "Dự Án Chậm", "Người Tạo Chậm")}}}""")
                    }
                    path.contains("/api/recruitment-posts/$brief1") -> {
                        if (notFoundDetailMode.get()) {
                            MockResponse()
                                .setResponseCode(404)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"error":{"code":"RECRUITMENT_POST_NOT_FOUND","message":"Not found"}}""")
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":true,"data":{"post":${buildPostJson(brief1, "Dự Án 1", "Người Tạo Chính Xác")}}}""")
                        }
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg16_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg16_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        vm.login("rec16@hrpartner.vn", "pass16", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "aaaa0016-2222-4333-8444-555555555555"
        }

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.RecruitmentPostsScreen(viewModel = vm)
            }
        }

        // Navigate to RECRUITMENT -> loads page 1 with include_facets=true&page_size=10 and stops waiting for user to click load more
        vm.navigateTo(com.example.ui.MainDestination.RECRUITMENT)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 1 &&
                !vm.recruitmentPostsLoading.value &&
                !vm.recruitmentPostsLoadingMore.value
        }
        composeTestRule.waitForIdle()

        assertTrue(recordedPaths.contains("/api/recruitment-posts?include_facets=true&page_size=10"))
        assertFalse(recordedPaths.any { it.contains("/api/recruitment-posts/context") })
        assertFalse(recordedPaths.any { it.contains("cursor=cur-p2") })

        // Card displays created_by_display_name, NEVER manager_name, and has no edit/withdraw/create buttons
        composeTestRule.onNodeWithText("Người Tạo Chính Xác", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tên Quản Lý Cấm Hiển Thị", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Đăng tin").assertDoesNotExist()
        composeTestRule.onNodeWithText("Chỉnh sửa").assertDoesNotExist()
        composeTestRule.onNodeWithText("Thu hồi").assertDoesNotExist()

        // Click "Tải thêm tin tuyển dụng" -> loads page 2 via snapshot_token + cursor and deduplicates brief1
        composeTestRule.onNodeWithTag("recruitment_posts_load_more_button").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 2 && !vm.recruitmentPostsLoadingMore.value
        }
        composeTestRule.waitForIdle()
        assertTrue(recordedPaths.any { it.contains("cursor=cur-p2") && it.contains("snapshot_token=snap-p1") })
        assertEquals(listOf(brief1, brief2), vm.recruitmentPosts.value.map { it.briefId })

        // Open detail for brief1 -> renders 4 sections and created_by_display_name, then close
        vm.openRecruitmentPostDetail(brief1)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.selectedRecruitmentPostDetail.value?.briefId == brief1
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_post_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Thông tin chung dự án").assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Yêu cầu ứng viên").assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Lương, thưởng và phúc lợi").assertIsDisplayed()
        composeTestRule.onNodeWithText("4. Hồ sơ ứng viên cần chuẩn bị").performScrollTo().assertIsDisplayed()
        vm.closeRecruitmentPostDetail()
        composeTestRule.waitForIdle()
        assertNull(vm.selectedRecruitmentPostDetail.value)

        // Slow detail request closed before completion must not commit state
        vm.openRecruitmentPostDetail(briefSlow)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            slowDetailStarted.get().count == 0L
        }
        vm.closeRecruitmentPostDetail()
        releaseSlowDetail.get().countDown()
        Thread.sleep(150)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertNull(vm.selectedRecruitmentPostDetail.value)

        // 400 RECRUITMENT_POST_SNAPSHOT_INVALID on loadMore resets and reloads page 1 at most once
        vm.loadRecruitmentPosts(reset = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 1 && !vm.recruitmentPostsLoading.value
        }
        snapshotInvalidMode.set(true)
        val countBeforeInvalid = recordedPaths.size
        vm.loadMoreRecruitmentPosts()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            recordedPaths.size >= countBeforeInvalid + 2 && !vm.recruitmentPostsLoading.value
        }
        assertEquals(1, vm.recruitmentPosts.value.size)

        // 404 RECRUITMENT_POST_NOT_FOUND on detail removes item from list and shows banner
        notFoundDetailMode.set(true)
        vm.openRecruitmentPostDetail(brief1)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.none { it.briefId == brief1 }
        }
        assertNull(vm.selectedRecruitmentPostDetail.value)
        assertEquals("Tin tuyển dụng không còn hiệu lực.", vm.statusBannerMessage.value)

        // Logout / session reset purges all recruitment state
        vm.logout()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.currentActor.value == null
        }
        assertTrue(vm.recruitmentPosts.value.isEmpty())
        assertNull(vm.selectedRecruitmentPostDetail.value)
        assertFalse(vm.recruitmentPostsHasMore.value)
    }

    @Test
    fun `regression 17 - recruitment posts 403 access denied, 404 list feature unavailable, 503 retryable error, and cross-session stale response isolation`() {
        val userAId = "aaaa0017-2222-4333-8444-555555555501"
        val userBId = "bbbb0017-2222-4333-8444-555555555502"
        val briefA = "11111111-2222-4333-8444-555555555571"
        val responseMode = java.util.concurrent.atomic.AtomicReference("HOLD_USER_A")
        val listAStarted = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))
        val releaseListA = java.util.concurrent.atomic.AtomicReference(java.util.concurrent.CountDownLatch(1))

        val samplePostJson = """
            {
              "brief_id": "$briefA",
              "version": 1,
              "status": "PUBLISHED",
              "project": {
                "project_id": "aaaaaaaa-1111-4222-8333-444444444401",
                "display_name": "Dự Án Của A"
              },
              "industrial_park": {
                "industrial_park_id": "aaaaaaaa-1111-4222-8333-444444444402",
                "industrial_park_code": "KCN_A",
                "display_name": "KCN A",
                "active": true
              },
              "province": {
                "province_id": "aaaaaaaa-1111-4222-8333-444444444403",
                "province_code": "BAC_NINH",
                "display_name": "Bắc Ninh"
              },
              "published_at": "2026-11-10T08:00:00Z",
              "updated_at": "2026-11-10T08:00:00Z",
              "withdrawn_at": null,
              "created_by_display_name": "Người Tạo A",
              "updated_by_display_name": "Người Tạo A",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Công ty A",
                "investment_origin": null,
                "manufacturing_industry": "Điện tử",
                "job_description": "Sản xuất",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca 12h",
                "manager_name": "Quản Lý A",
                "manager_phone": "0900111222",
                "labor_types": [{"labor_type_key": "thoi_vu", "display_name": "Thời vụ"}],
                "supply_schedule_text": null,
                "expected_headcount": 50
              },
              "candidate": {
                "age_min": 18,
                "age_max": 35,
                "gender_requirement": "ANY",
                "education_requirement": "NONE",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": false,
                "entry_assessment_text": null,
                "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "8000000",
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
                "average_income_min_vnd": "8000000",
                "average_income_max_vnd": "12000000",
                "salary_payment_schedule": "Ngày 10",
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
                "require_photo_3x4": false,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": false,
                "other_documents_text": null
              },
              "allowed_actions": {
                "can_edit": false,
                "can_withdraw": false
              }
            }
        """.trimIndent()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> {
                        val bodyStr = request.body.readUtf8()
                        val isUserB = bodyStr.contains("userB")
                        val uid = if (isUserB) userBId else userAId
                        val uname = if (isUserB) "userB" else "userA"
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Set-Cookie", "mini_bi_session=sess-$uname; Path=/; HttpOnly")
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "user": {"id": "$uid", "username": "$uname", "fullName": "$uname", "role": "STAFF"},
                                  "actor": {
                                    "app_user_id": "$uid",
                                    "display_name": "$uname",
                                    "capabilities": [],
                                    "scopes": [],
                                    "self_recruiter_suggestion": null,
                                    "allowed_worker_tabs": []
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/recruitment-posts") -> {
                        when (responseMode.get()) {
                            "HOLD_USER_A" -> {
                                listAStarted.get().countDown()
                                releaseListA.get().await(5, java.util.concurrent.TimeUnit.SECONDS)
                                MockResponse()
                                    .setResponseCode(200)
                                    .setHeader("Content-Type", "application/json")
                                    .setBody(
                                        """
                                        {
                                          "ok": true,
                                          "data": {
                                            "items": [$samplePostJson],
                                            "page_size": 10,
                                            "has_more": false,
                                            "next_cursor": null,
                                            "snapshot_token": "snap-a"
                                          }
                                        }
                                        """.trimIndent()
                                    )
                            }
                            "FORBIDDEN" -> MockResponse()
                                .setResponseCode(403)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"error":{"code":"ACTOR_NOT_AVAILABLE","message":"Forbidden"}}""")
                            "NOT_FOUND_LIST" -> MockResponse()
                                .setResponseCode(404)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"error":{"code":"NOT_FOUND","message":"Endpoint not found"}}""")
                            "UNAVAILABLE_503" -> MockResponse()
                                .setResponseCode(503)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"error":{"code":"RECRUITMENT_POST_UNAVAILABLE","message":"Temporarily unavailable"}}""")
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":true,"data":{"items":[],"page_size":10,"has_more":false,"next_cursor":null,"snapshot_token":"snap-b"}}""")
                        }
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg17_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg17_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // Login User A and start recruitment posts fetch (held in flight)
        vm.login("userA@hrpartner.vn", "passA", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == userAId
        }
        vm.loadRecruitmentPosts(reset = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            listAStarted.get().count == 0L
        }

        // Switch to User B before User A's response completes -> User A's response must NOT leak into User B
        responseMode.set("EMPTY_B")
        vm.login("userB@hrpartner.vn", "passB", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == userBId
        }
        releaseListA.get().countDown()
        Thread.sleep(150)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        assertTrue("Stale response from User A must not populate User B state", vm.recruitmentPosts.value.isEmpty())

        // 403 ACTOR_NOT_AVAILABLE sets accessDenied and purges state
        responseMode.set("FORBIDDEN")
        vm.loadRecruitmentPosts(reset = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPostsAccessDenied.value && !vm.recruitmentPostsLoading.value
        }
        assertTrue(vm.recruitmentPosts.value.isEmpty())

        // 404 on list endpoint sets featureUnavailable (not empty list)
        responseMode.set("NOT_FOUND_LIST")
        vm.loadRecruitmentPosts(reset = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPostsFeatureUnavailable.value && !vm.recruitmentPostsLoading.value
        }

        // 503 RECRUITMENT_POST_UNAVAILABLE sets error message while keeping user logged in
        responseMode.set("UNAVAILABLE_503")
        vm.loadRecruitmentPosts(reset = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPostsError.value != null && !vm.recruitmentPostsLoading.value
        }
        assertEquals(userBId, vm.currentActor.value?.appUserId)
    }

    @Test
    fun `regression 18 - topbar bell reminder button replaces topbar logout, preserves drawer logout, opens reminder dialog, and supports unlimited DAILY and ONCE reminders with auto-disable`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val singletonManager = com.example.data.TaskReminderManager.getInstance(app)
        singletonManager.getReminders().forEach { singletonManager.deleteReminder(it.id) }

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "11111111-2222-4333-8444-555555555555",
                                    "display_name": "Nguyễn Văn Chuông",
                                    "capabilities": ["entry_read", "entry_create", "submission_create"],
                                    "scopes": [{"kind": "own", "reference": "11111111-2222-4333-8444-555555555555", "valid_from": "2026-01-01", "valid_to": null}],
                                    "allowed_worker_tabs": ["uploader"]
                                  }
                                }
                                """.trimIndent()
                            )
                    else ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "reg18_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "reg18_prefs_${System.nanoTime()}.preferences_pb")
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
                    .value("valid_bell_sid")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        try {
            composeTestRule.setContent {
                MyApplicationTheme {
                    MiniBiAppRoot(viewModel = vm)
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                !vm.sessionBootstrapping.value && vm.currentActor.value != null
            }
            composeTestRule.waitForIdle()

            // 1. Top bar displays bell reminder button and removes topbar logout button
            composeTestRule.onNodeWithTag("topbar_bell_reminder_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("topbar_logout_button").assertDoesNotExist()
            composeTestRule.onNodeWithTag("topbar_bell_reminder_badge").assertDoesNotExist()

            // 2. Clicking the bell button opens TaskReminderDialog and creates a reminder via UI
            composeTestRule.onNodeWithTag("topbar_bell_reminder_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("task_reminder_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithTag("task_reminder_empty_state").assertIsDisplayed()

            composeTestRule.onNodeWithTag("task_reminder_add_button").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("task_reminder_title_input").performTextReplacement("Gửi báo cáo ca sáng")
            composeTestRule.onNodeWithTag("task_reminder_hour_input").performTextReplacement("07")
            composeTestRule.onNodeWithTag("task_reminder_minute_input").performTextReplacement("30")
            composeTestRule.onNodeWithTag("task_reminder_mode_once").performClick()
            composeTestRule.onNodeWithTag("task_reminder_sound_option_0").performClick()
            composeTestRule.onNodeWithTag("task_reminder_save_button").performClick()
            composeTestRule.waitForIdle()

            val uiCreatedList = singletonManager.getReminders()
            assertEquals(1, uiCreatedList.size)
            val uiCreated = uiCreatedList.single()
            assertEquals("Gửi báo cáo ca sáng", uiCreated.title)
            assertEquals("07:30", uiCreated.formattedTime)
            assertEquals(com.example.data.TaskReminderRepeatMode.ONCE, uiCreated.repeatMode)
            assertTrue(uiCreated.isEnabled)

            composeTestRule.onNodeWithTag("task_reminder_close_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("topbar_bell_reminder_badge").assertIsDisplayed()

            // Verify drawer logout button is preserved in the left navigation drawer
            composeTestRule.onNodeWithTag("open_drawer_menu_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("drawer_logout_button").assertIsDisplayed()

            // 3. Direct unit verification of TaskReminderManager: unlimited reminders, DAILY vs ONCE, and ONCE auto-disable
            val fakeClock = java.util.concurrent.atomic.AtomicLong(1_762_732_800_000L) // Fixed epoch
            val isolatedManager = com.example.data.TaskReminderManager(
                context = app,
                prefsName = "test_reminders_${System.nanoTime()}",
                clockMillis = { fakeClock.get() },
                scheduleSystemAlarms = false
            )
            val sounds = isolatedManager.querySystemSounds()
            assertTrue("System sounds must always include at least the system default option", sounds.isNotEmpty())
            assertEquals(com.example.data.TaskReminderManager.DEFAULT_SOUND_URI, sounds.first().uri)

            // Create 12 reminders (proving no limit) with blank and custom titles
            for (idx in 0 until 12) {
                isolatedManager.saveReminder(
                    title = if (idx == 0) "   " else "Nhắc việc #$idx",
                    hour = (20 - idx).coerceIn(0, 23),
                    minute = (idx * 5) % 60,
                    repeatMode = if (idx % 2 == 0) com.example.data.TaskReminderRepeatMode.DAILY else com.example.data.TaskReminderRepeatMode.ONCE,
                    soundUri = sounds.first().uri,
                    soundTitle = sounds.first().title,
                    isEnabled = true
                )
            }
            val allSaved = isolatedManager.getReminders()
            assertEquals(12, allSaved.size)
            // Verify ascending time sort (hour * 60 + minute)
            for (i in 0 until allSaved.size - 1) {
                val curMinutes = allSaved[i].hour * 60 + allSaved[i].minute
                val nextMinutes = allSaved[i + 1].hour * 60 + allSaved[i + 1].minute
                assertTrue("Reminders must be sorted by time ascending", curMinutes <= nextMinutes)
            }
            // Blank title defaults to "Nhắc việc"
            assertTrue(allSaved.any { it.title == "Nhắc việc" })

            // Verify ONCE reminder auto-disables after alarm triggers or when clock passes nextTriggerEpochMs
            val onceItem = allSaved.first { it.repeatMode == com.example.data.TaskReminderRepeatMode.ONCE }
            val dailyItem = allSaved.first { it.repeatMode == com.example.data.TaskReminderRepeatMode.DAILY }

            isolatedManager.onAlarmTriggered(onceItem.id)
            assertFalse(
                "ONCE reminder must automatically turn isEnabled=false after firing",
                isolatedManager.getReminders().first { it.id == onceItem.id }.isEnabled
            )

            val prevDailyTrigger = dailyItem.nextTriggerEpochMs
            isolatedManager.onAlarmTriggered(dailyItem.id)
            val updatedDaily = isolatedManager.getReminders().first { it.id == dailyItem.id }
            assertTrue("DAILY reminder must stay enabled after firing", updatedDaily.isEnabled)
            assertTrue("DAILY reminder must advance nextTriggerEpochMs to next day", updatedDaily.nextTriggerEpochMs > prevDailyTrigger)

            // Re-enable ONCE reminder, then advance clock past its nextTriggerEpochMs -> reconcileExpiredOnceReminders disables it
            val reEnabledOnce = isolatedManager.setReminderEnabled(onceItem.id, true)!!
            assertTrue(reEnabledOnce.isEnabled)
            fakeClock.set(reEnabledOnce.nextTriggerEpochMs + 1_000L)
            val afterExpiry = isolatedManager.reconcileExpiredOnceReminders()
            assertFalse(
                "ONCE reminder must automatically disable when nextTriggerEpochMs <= now",
                afterExpiry.first { it.id == onceItem.id }.isEnabled
            )
        } finally {
            singletonManager.getReminders().forEach { singletonManager.deleteReminder(it.id) }
        }
    }

    @Test
    fun `phase 1 ui overhaul - HrpInitialsAvatar extracts Vietnamese initials accurately across 2-word, 3-plus-word, 1-word, and blank inputs`() {
        // 2 words
        assertEquals("LH", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("Lê Hoa"))
        assertEquals("PH", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("Phạm Hùng"))

        // 3+ words (Vietnamese diacritics & Đ/đ)
        assertEquals("KH", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("KIỀU VIỆT HÀ"))
        assertEquals("ĐT", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("Đỗ Đức Thuận"))
        assertEquals("NK", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("Nguyễn Thị Minh Khai (HRP012)"))

        // 1 word / handle / email
        assertEquals("NO", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("nobita6986"))
        assertEquals("MI", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("Minh"))
        assertEquals("QL", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("ql.duan@hrpartner.vn"))

        // Empty / blank / symbols
        assertEquals("NL", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials(""))
        assertEquals("NL", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("   "))
        assertEquals("NL", com.example.ui.components.HrpInitialsAvatarDefaults.extractInitials("---"))

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.HrpInitialsAvatar(fullName = "Đỗ Đức Thuận")
            }
        }
        composeTestRule.onNodeWithText("ĐT").assertIsDisplayed()
    }

    @Test
    fun `phase 1 ui overhaul - WorkerOperationsRowCard hides Ma NLD on list card while WorkerEntryDetailDialog displays full Ma NLD`() {
        val entryId = "55555555-6666-4777-8888-999999999901"
        val worker = sampleWorker(
            entryId = entryId,
            canView = true,
            canProposeChange = false,
            canDirectEdit = true
        ).copy(
            employeeCode = "hrp-2026-000189",
            displayName = "Đỗ Đức Thuận",
            employmentStatus = "ON",
            projectDisplay = "Samsung Điện Tử Bắc Ninh",
            recruiterDisplay = "Nguyễn Thị Hoa",
            firstWorkDate = "2026-10-15"
        )
        val detail = WorkerEntryDetail(
            entryId = entryId,
            submissionId = "sub-01",
            version = 1,
            projectId = "PRJ_01",
            firstWorkDate = "2026-10-15",
            employeeCode = "hrp-2026-000189",
            recruiterId = "REC_01",
            teamId = "TEAM_01",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = "Đỗ Đức Thuận",
            gender = "MALE",
            dateOfBirth = "1998-05-12",
            nationalId = "001098012345",
            nationalIdIssuedAt = "2022-04-01",
            nationalIdIssuedPlace = "Cục Cảnh sát QLHC",
            address = "Yên Phong, Bắc Ninh",
            phone = "0988112233",
            generalNote = null,
            paymentState = "READY",
            bankId = "VCB",
            bankName = "Vietcombank",
            accountNumber = "0451000998877",
            accountHolderName = "DO DUC THUAN",
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-10-15",
            employmentStatusVersion = 1,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList()
        )

        val showDetail = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkerOperationsRowCard(
                    worker = worker,
                    onViewDetail = { showDetail.value = true },
                    onProposeChange = {},
                    onDirectEdit = {}
                )
                if (showDetail.value) {
                    com.example.ui.screens.WorkerEntryDetailDialog(
                        detail = detail,
                        onDismiss = { showDetail.value = false }
                    )
                }
            }
        }

        // Outer list card displays name, avatar initials, status, project, concise employeeCode, and dd/MM/yyyy firstWorkDate
        composeTestRule.onNodeWithText("Đỗ Đức Thuận", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("ĐT", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang làm", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Samsung Điện Tử Bắc Ninh", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Vào: 15/10/2026", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("hrp-2026-000189", substring = true, useUnmergedTree = true).assertIsDisplayed()

        // Open detail dialog -> Mã đợt chip and grouped sections with dd/MM/yyyy dates are displayed
        composeTestRule.onNodeWithTag("worker_detail_$entryId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mã đợt: hrp-2026-000189").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cá nhân & Định danh").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dự án & Tuyển dụng").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w392dp-h900dp-xxhdpi")
    fun `worker identity phase 4 - card and detail dialog separate NLD vs hrp codes, ON vs PENDING badges, dd MM yyyy dates and revisions`() {
        val entryId = "12345678-1234-4123-8123-1234567890ab"
        val workerId = "abcdef12-1234-4123-8123-1234567890ab"
        val row = WorkerProfileEntity(
            cacheKey = "managed:$entryId",
            scopeKey = "managed",
            entryId = entryId,
            entryVersion = 2,
            submissionState = "SUBMITTED",
            employeeCode = "hrp-2026-000777",
            displayName = "Hoàng Minh Tú",
            projectId = "PRJ_B",
            projectDisplay = "Dự án B",
            firstWorkDate = "2026-12-08",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            employmentStatus = "ON",
            recruiterId = "11111111-1111-4111-8111-111111111111",
            recruiterDisplay = "Nguyễn Tuyển",
            paymentSummary = "",
            pendingRequestSummary = "",
            lastDecisionSummary = "",
            isProjectManager = true,
            canView = true,
            canViewPii = true,
            canViewPayment = false,
            canProposeChange = false,
            canDirectEdit = true,
            workerId = workerId,
            workerCode = "NLD-2026-000088",
            workerProfileVersion = 3,
            intakeConfirmationStatus = "PENDING",
            transferSourceEntryId = "99999999-1234-4123-8123-1234567890ab"
        )
        val detail = WorkerEntryDetail(
            entryId = entryId,
            submissionId = "22222222-1111-4111-8111-111111111111",
            version = 2,
            projectId = "PRJ_B",
            firstWorkDate = "2026-12-08",
            employeeCode = "hrp-2026-000777",
            recruiterId = "11111111-1111-4111-8111-111111111111",
            teamId = "TEAM_1",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = "Hoàng Minh Tú",
            gender = "OTHER",
            dateOfBirth = "1996-04-09",
            nationalId = "001096012345",
            nationalIdIssuedAt = "2021-07-05",
            nationalIdIssuedPlace = "Cục CS QLHC",
            address = "Hải Phòng",
            phone = "0988777666",
            generalNote = null,
            paymentState = null,
            bankId = null,
            bankName = null,
            accountNumber = null,
            accountHolderName = null,
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-12-08",
            employmentStatusVersion = 1,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = listOf(
                com.example.data.EntryDocumentItem(
                    documentId = "33333333-1111-4111-8111-111111111111",
                    documentType = "CCCD_FRONT",
                    version = 1,
                    sizeBytes = 12345L,
                    mimeType = "image/jpeg",
                    uploadStatus = "READY",
                    scanStatus = "CLEAN",
                    validationStatus = "VALID",
                    previewPath = null,
                    downloadPath = null,
                    inheritedFromEntryId = "99999999-1234-4123-8123-1234567890ab"
                )
            ),
            workerId = workerId,
            workerCode = "NLD-2026-000088",
            workerProfileVersion = 3,
            intakeConfirmationStatus = "PENDING"
        )
        val profileSummary = com.example.data.WorkerProfileSummary(
            workerId = workerId,
            workerCode = "NLD-2026-000088",
            displayName = "Hoàng Minh Tú",
            version = 3,
            revisions = listOf(
                com.example.data.WorkerProfileRevisionItem(
                    revisionId = "rev-2",
                    version = 3,
                    source = "PRIVILEGED_EDIT",
                    changedFields = listOf("national_id"),
                    reasonNote = "Sửa nhầm số CCCD",
                    createdAt = "2026-12-08T03:00:00Z"
                ),
                com.example.data.WorkerProfileRevisionItem(
                    revisionId = "rev-1",
                    version = 1,
                    source = "",
                    changedFields = listOf(
                        "worker_code",
                        "identity_status",
                        "national_id_normalized",
                        "national_id_kind",
                        "display_name",
                        "profile_candidate_id"
                    ),
                    reasonNote = "Phase 6 backfill apply (phase6-rehearsal-run3-reapply, run_id=99ce70f7-9f8b-4b5c-9d60-90c33f4680a9)",
                    createdAt = "2026-12-08T09:28:00Z"
                )
            )
        )

        val showDetail = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.WorkerOperationsRowCard(
                    worker = row,
                    onViewDetail = { showDetail.value = true },
                    onDirectEdit = {}
                )
                if (showDetail.value) {
                    com.example.ui.screens.WorkerEntryDetailDialog(
                        detail = detail,
                        workerProfileDetail = profileSummary,
                        onDismiss = { showDetail.value = false }
                    )
                }
            }
        }

        // Card shows single prioritized Confirmation badge (PENDING) + concise NLD- code & dd/MM/yyyy
        composeTestRule.onNodeWithText("Chờ xác nhận", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("NLD-2026-000088", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Vào: 08/12/2026", substring = true, useUnmergedTree = true).assertIsDisplayed()

        // Open detail dialog -> separate badges, dd/MM/yyyy dates, inherited doc chip & revisions
        composeTestRule.onNodeWithTag("worker_detail_$entryId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mã NLĐ: NLD-2026-000088").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mã đợt: hrp-2026-000777").assertIsDisplayed()
        composeTestRule.onNodeWithText("09/04/1996").assertIsDisplayed()
        composeTestRule.onNodeWithText("05/07/2021").assertIsDisplayed()
        composeTestRule.onNodeWithText("08/12/2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang làm (08/12/2026)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kế thừa từ đợt trước").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lịch sử chỉnh sửa hồ sơ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_detail_revisions_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2 lần cập nhật").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lần 3 · Sửa trực tiếp · 10:00 · 08/12/2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã cập nhật: Số CCCD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lý do: Sửa nhầm số CCCD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lần 1 · Đồng bộ từ hệ thống · 16:28 · 08/12/2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã cập nhật: Mã NLĐ, Số CCCD, Họ và tên").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ghi chú: Đồng bộ hồ sơ từ dữ liệu hệ thống cũ").assertIsDisplayed()
        composeTestRule.onNodeWithText("identity_status", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("profile_candidate_id", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("run_id=", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun `phase 1 ui overhaul - RecruitmentPostsScreen highlights salary and contact person on card and keeps sections 1 to 3 in initial viewport on 800dp screen`() {
        val briefId = "22222222-3333-4444-8555-666666666601"
        val postJson = """
            {
              "brief_id": "$briefId",
              "version": 1,
              "status": "PUBLISHED",
              "project": {
                "project_id": "bbbbbbbb-1111-4222-8333-444444444401",
                "display_name": "Dự Án Luxshare Bắc Giang"
              },
              "industrial_park": {
                "industrial_park_id": "bbbbbbbb-1111-4222-8333-444444444402",
                "industrial_park_code": "KCN_QUANG_CHAU",
                "display_name": "KCN Quang Châu",
                "active": true
              },
              "province": {
                "province_id": "bbbbbbbb-1111-4222-8333-444444444403",
                "province_code": "BAC_GIANG",
                "display_name": "Bắc Giang"
              },
              "published_at": "2026-11-11T08:00:00Z",
              "updated_at": "2026-11-11T08:30:00Z",
              "withdrawn_at": null,
              "created_by_display_name": "Người Phụ Trách Tuyển Dụng",
              "updated_by_display_name": "Người Phụ Trách Tuyển Dụng",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Luxshare-ICT",
                "investment_origin": null,
                "manufacturing_industry": "Linh kiện điện tử",
                "job_description": "Lắp ráp linh kiện tai nghe trong phòng sạch",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca 12h luân phiên",
                "manager_name": "Quản Lý Nội Bộ Ẩn",
                "manager_phone": "0912345678",
                "labor_types": [{"labor_type_key": "thoi_vu", "display_name": "Thời vụ"}],
                "supply_schedule_text": null,
                "expected_headcount": 250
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
                "base_salary_vnd": "8500000",
                "base_salary_conditions": null,
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": null,
                "living_allowance_vnd": null,
                "living_allowance_conditions": null,
                "seniority_allowance_vnd": null,
                "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": null,
                "eyesight_allowance_conditions": null,
                "other_allowance_text": null,
                "average_income_min_vnd": "9500000",
                "average_income_max_vnd": "13500000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": true,
                "salary_advance_amount_vnd": "1000000",
                "salary_advance_schedule": "Thứ 6 hàng tuần",
                "weekly_salary_available": false,
                "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": "260000",
                "day_shift_11h_vnd": "390000",
                "night_shift_8h_vnd": null,
                "night_shift_11h_vnd": null,
                "sunday_day_11h_vnd": null,
                "sunday_night_11h_vnd": null,
                "holiday_day_11h_vnd": null,
                "holiday_night_11h_vnd": null,
                "ppe_provided": true,
                "ppe_details": "Áo phòng sạch",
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
                "can_edit": false,
                "can_withdraw": false
              }
            }
        """.trimIndent()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Set-Cookie", "mini_bi_session=sess-p1; Path=/; HttpOnly")
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "user": {"id": "bbbb0016-2222-4333-8444-555555555555", "username": "rec.p1", "fullName": "Recruiter P1", "role": "STAFF"},
                              "actor": {
                                "app_user_id": "bbbb0016-2222-4333-8444-555555555555",
                                "display_name": "Recruiter P1",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "allowed_worker_tabs": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/recruitment-posts?") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [$postJson],
                                "page_size": 10,
                                "has_more": false,
                                "next_cursor": null,
                                "snapshot_token": "snap-p1"
                              }
                            }
                            """.trimIndent()
                        )
                    path.contains("/api/recruitment-posts/$briefId") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{"post":$postJson}}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "p1_rec_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "p1_rec_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }

        vm.login("rec.p1@hrpartner.vn", "pass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == "bbbb0016-2222-4333-8444-555555555555"
        }

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.RecruitmentPostsScreen(viewModel = vm)
            }
        }

        vm.navigateTo(com.example.ui.MainDestination.RECRUITMENT)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 1 && !vm.recruitmentPostsLoading.value
        }
        composeTestRule.waitForIdle()

        // Outer summary card highlights salary/income and displays contactPersonDisplay (never manager_name)
        composeTestRule.onNodeWithText("Dự Án Luxshare Bắc Giang").assertIsDisplayed()
        composeTestRule.onNodeWithText("8.500.000", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("9.500.000", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Phụ trách: Người Phụ Trách Tuyển Dụng").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_post_contact_phone_$briefId")
            .assertIsDisplayed()
            .assertTextContains("0912345678")
        composeTestRule.onNodeWithText("Quản Lý Nội Bộ Ẩn", substring = true).assertDoesNotExist()

        // Open detail dialog -> sections 1, 2, and 3 MUST be displayed simultaneously in the initial 800dp viewport without scrolling
        composeTestRule.onNodeWithTag("recruitment_post_detail_btn_$briefId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.selectedRecruitmentPostDetail.value?.briefId == briefId
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recruitment_post_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Thông tin chung dự án").assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Yêu cầu ứng viên").assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Lương, thưởng và phúc lợi").assertIsDisplayed()
        composeTestRule.onNodeWithText("4. Hồ sơ ứng viên cần chuẩn bị").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("5. Đơn giá ca làm & bảo hộ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("6. Thông tin đăng tải & cập nhật").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `phase 2 ui overhaul - CheckIn button displays 2-line centered CHAM CONG NGAY and Hom nay count while preserving camera icon symmetry`() {
        val actorId = "p2220001-2222-4333-8444-555555555555"
        val nowMs = System.currentTimeMillis()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":true,"data":{}}""")
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val todayIso = com.example.data.AttendanceExplanationContract.todayVietnamIsoDate(nowMs)
        kotlinx.coroutines.runBlocking {
            db.miniBiDao().insertAttendance(
                AttendanceEntity(
                    id = 9201L,
                    idempotencyKey = "aaaaaaaa-2222-4ccc-8ddd-eeeeeeee0001",
                    appUserId = actorId,
                    userDisplayName = "Nhân Viên Chấm Công P2",
                    latitude = 21.0285,
                    longitude = 105.8542,
                    accuracyMeters = 8f,
                    addressHint = "Hà Nội",
                    photoFilePath = "/tmp/p2_1.jpg",
                    photoUri = "content://test/p2_1.jpg",
                    photoSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                    clientCapturedAtIso = com.example.data.AttendanceTimeContract.formatEpochMillisInHcmIso(nowMs - 60_000L),
                    epochMillis = nowMs - 60_000L,
                    timeSource = AttendanceTimeSource.SERVER_ANCHORED,
                    note = "",
                    syncStatus = AttendanceOutboxStatus.SYNCED,
                    statusMessage = "Đã đồng bộ",
                    serverBusinessDate = todayIso
                )
            )
            db.miniBiDao().insertAttendance(
                AttendanceEntity(
                    id = 9202L,
                    idempotencyKey = "aaaaaaaa-2222-4ccc-8ddd-eeeeeeee0002",
                    appUserId = actorId,
                    userDisplayName = "Nhân Viên Chấm Công P2",
                    latitude = 21.0285,
                    longitude = 105.8542,
                    accuracyMeters = 8f,
                    addressHint = "Hà Nội",
                    photoFilePath = "/tmp/p2_2.jpg",
                    photoUri = "content://test/p2_2.jpg",
                    photoSha256 = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210",
                    clientCapturedAtIso = com.example.data.AttendanceTimeContract.formatEpochMillisInHcmIso(nowMs - 30_000L),
                    epochMillis = nowMs - 30_000L,
                    timeSource = AttendanceTimeSource.SERVER_ANCHORED,
                    note = "",
                    syncStatus = AttendanceOutboxStatus.SYNCED,
                    statusMessage = "Đã đồng bộ",
                    serverBusinessDate = todayIso
                )
            )
        }
        val cookieFile = File(app.cacheDir, "p2_checkin_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "p2_checkin_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = actorId,
            displayName = "Tên Actor Không Hiện Trên Hero P2",
            capabilities = listOf("entry_read"),
            scopes = emptyList(),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasText("Hôm nay: 2 lượt"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ghi nhận Chấm công").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tên Actor Không Hiện Trên Hero P2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("attendance_live_digital_clock").assertIsDisplayed()

        // Primary check-in button renders 2-line centered label + today's synced count while preserving camera icon symmetry
        composeTestRule.onNodeWithText("CHẤM CÔNG NGAY", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Hôm nay: 2 lượt", useUnmergedTree = true).assertIsDisplayed()

        val buttonBounds = composeTestRule
            .onNodeWithTag("primary_checkin_camera_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val iconBounds = composeTestRule
            .onNodeWithTag("primary_checkin_camera_icon", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val labelBounds = composeTestRule
            .onNodeWithTag("primary_checkin_camera_label", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        val minIconPx = with(composeTestRule.density) { 30.dp.toPx() }
        assertTrue("Camera icon width must be >= 30.dp", iconBounds.width >= minIconPx)
        assertTrue(
            "2-line label column must stay horizontally centered inside primary_checkin_camera_button",
            abs(buttonBounds.center.x - labelBounds.center.x) <= 2.5f
        )
        val gapFromButtonEdgePx = iconBounds.left - buttonBounds.left
        val gapToLabelPx = labelBounds.left - iconBounds.right
        assertTrue(
            "Camera icon must stay centered in left gutter (gapFromEdge=$gapFromButtonEdgePx vs gapToLabel=$gapToLabelPx)",
            abs(gapFromButtonEdgePx - gapToLabelPx) <= 2.5f
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `phase 2 ui overhaul - Explanation and ExplanationApproval hide SLOT_x DEFAULT and rowVersion jargon while keeping target time fully visible`() {
        val approverId = "p2220002-2222-4333-8444-555555555555"
        val requesterId = "p2220003-2222-4333-8444-555555555555"
        val expId = "eeee2222-2222-4333-8444-555555555555"
        val todayIso = com.example.data.AttendanceExplanationContract.todayVietnamIsoDate()

        val explanationItemJson = """
            {
              "explanation_id": "$expId",
              "app_user_id": "$requesterId",
              "requester": {
                "app_user_id": "$requesterId",
                "display_name": "Lê Thị Giải Trình",
                "personnel_code": "NV-888",
                "account_enabled": true
              },
              "business_date": "$todayIso",
              "slot_code": "SLOT_1",
              "slot_index": 1,
              "slot_label": "Time 1",
              "session_code": "AM",
              "target_time": "07:30",
              "grace_before_minutes": 15,
              "grace_after_minutes": 15,
              "original_slot_status": "OUT_OF_GRACE",
              "status": "PENDING",
              "reason": "Tắc đường cầu Vĩnh Tuy buổi sáng",
              "route_kind": "TEAM_LEADER",
              "routed_team": {
                "team_id": "t-1",
                "team_code": "TEAM_TD",
                "team_name": "Team Tuyển Dụng"
              },
              "submitted_at": "${todayIso}T01:15:00Z",
              "submitted_at_local": "08:15 $todayIso",
              "row_version": 2,
              "can_decide": true,
              "policy_profile_id_used": "00000000-0000-4000-8000-000000000001",
              "policy_profile_code_used": "DEFAULT",
              "policy_profile_name_used": "DEFAULT",
              "policy_version_used": 1,
              "related_checkins": [
                {
                  "checkin_id": "chk-p2-01",
                  "sequence_in_day": 1,
                  "captured_at": "${todayIso}T00:52:00Z",
                  "captured_at_local": "07:52 $todayIso",
                  "time_local": "07:52",
                  "time_verified": true,
                  "assigned_slot_code": "SLOT_1",
                  "delta_minutes": 22,
                  "over_grace_minutes": 7,
                  "deviation_status": "LATE",
                  "distance_target_kind": "OFFICE",
                  "distance_status": "OK",
                  "distance_meters": 25
                }
              ],
              "audit_events": []
            }
        """.trimIndent()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/attendance/explanations/approvals") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "viewer": {
                                "app_user_id": "$approverId",
                                "can_approve_explanations": true,
                                "is_full_admin": false,
                                "is_bod": false
                              },
                              "pagination": {
                                "limit": 20,
                                "offset": 0,
                                "total_rows": 1,
                                "pending_count": 1
                              },
                              "items": [$explanationItemJson]
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/attendance/explanations") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "today_local": "$todayIso",
                              "selected_date": "$todayIso",
                              "viewer": {
                                "app_user_id": "$approverId",
                                "can_submit_explanation": true,
                                "can_approve_explanations": true,
                                "is_shared_non_employee": false,
                                "is_full_admin": false,
                                "is_bod": false
                              },
                              "routing": {
                                "route_kind": "TEAM_LEADER",
                                "unit_kind": "RECRUITMENT",
                                "profile_configured": true,
                                "team_name": "Team Tuyển Dụng",
                                "primary_approver": {
                                  "app_user_id": "$approverId",
                                  "display_name": "Quản Lý Duyệt P2",
                                  "account_enabled": true
                                }
                              },
                              "day_evaluation": {
                                "business_date": "$todayIso",
                                "policy_version_used": 1,
                                "policy_profile_id_used": "00000000-0000-4000-8000-000000000001",
                                "policy_profile_code_used": "DEFAULT",
                                "policy_profile_name_used": "DEFAULT",
                                "policy_is_default_used": true,
                                "slots": [
                                  {
                                    "slot_code": "SLOT_1",
                                    "slot_index": 1,
                                    "slot_label": "Time 1",
                                    "session_code": "AM",
                                    "target_time": "07:30",
                                    "grace_before_minutes": 15,
                                    "grace_after_minutes": 15,
                                    "is_leave_covered": false,
                                    "original_slot_status": "MISSING",
                                    "slot_status": "MISSING",
                                    "eligible_for_explanation": true,
                                    "checkins": [],
                                    "explanation": null
                                  }
                                ]
                              },
                              "pagination": {
                                "limit": 20,
                                "offset": 0,
                                "total_rows": 1
                              },
                              "items": [$explanationItemJson]
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "p2_exp_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "p2_exp_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = approverId,
            displayName = "Quản Lý Duyệt P2",
            capabilities = listOf("entry_read"),
            scopes = emptyList(),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.myExplanationsOverview.value != null && !vm.myExplanationsLoading.value
        }
        composeTestRule.waitForIdle()

        // 1. Switch to Explanation tab: friendly Vietnamese labels shown, technical jargon completely hidden
        composeTestRule.onNodeWithTag("attendance_tab_explanation").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Bảng chấm công áp dụng: Mặc định").assertIsDisplayed()
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Mốc 1", substring = true))[0].assertIsDisplayed()
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("07:30", substring = true))[0].assertIsDisplayed()
        composeTestRule.onNodeWithText("SLOT_1", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("DEFAULT", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Mã cấu hình", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("(v2)", substring = true).assertDoesNotExist()

        // 2. Switch to Explanation Approval tab: shortened tab title "Duyệt giải trình" + non-truncated targetTime "07:30" + zero jargon
        composeTestRule.onNodeWithTag("attendance_tab_explanation_approval").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.explanationApprovalInbox.value?.items?.size == 1 && !vm.explanationInboxLoading.value
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Lê Thị Giải Trình").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mốc 1 · 07:30", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tắc đường cầu Vĩnh Tuy buổi sáng").assertIsDisplayed()
        composeTestRule.onNodeWithText("SLOT_1", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("DEFAULT", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("(v2)", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun `phase 2 ui overhaul - HrpWeekStripDateSelector filters dates cleanly while WorkReportsScreen shows all obligations by default`() {
        val todayIso = com.example.data.AttendanceExplanationContract.todayVietnamIsoDate()
        val mondayIso = com.example.ui.components.HrpIsoDateUtils.mondayOfWeek(todayIso, todayIso)
        val otherDayIso = if (todayIso == mondayIso) {
            com.example.ui.components.HrpIsoDateUtils.addDays(mondayIso, 1)
        } else {
            mondayIso
        }
        val oblTodayId = "aaaa2222-1111-4333-8444-555566660001"
        val oblOtherId = "aaaa2222-1111-4333-8444-555566660002"
        val templateId = "bbbb2222-1111-4333-8444-555566660000"

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/work-reports/obligations") && !path.contains(oblTodayId) && !path.contains(oblOtherId) ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "data": [
                                    {
                                      "obligation_id": "$oblTodayId",
                                      "template_id": "$templateId",
                                      "template_code": "DAILY_P2_A",
                                      "template_name": "Báo cáo Ngày Hôm Nay P2",
                                      "period_type": "DAILY",
                                      "period_key": "$todayIso",
                                      "period_start_date": "$todayIso",
                                      "period_end_date": "$todayIso",
                                      "due_at": "2099-12-31T17:00:00Z",
                                      "is_mandatory": true,
                                      "obligation_status": "ACTIVE",
                                      "is_overdue": false,
                                      "submission_id": null,
                                      "submission_state": "NOT_STARTED",
                                      "submission_version": null,
                                      "version": 1,
                                      "schema_json": {"contract_version": "work-report-schema/1.0", "sections": [], "fields": []}
                                    },
                                    {
                                      "obligation_id": "$oblOtherId",
                                      "template_id": "$templateId",
                                      "template_code": "DAILY_P2_B",
                                      "template_name": "Báo cáo Ngày Khác Trong Tuần P2",
                                      "period_type": "DAILY",
                                      "period_key": "$otherDayIso",
                                      "period_start_date": "$otherDayIso",
                                      "period_end_date": "$otherDayIso",
                                      "due_at": "2099-12-31T17:00:00Z",
                                      "is_mandatory": true,
                                      "obligation_status": "ACTIVE",
                                      "is_overdue": false,
                                      "submission_id": null,
                                      "submission_state": "NOT_STARTED",
                                      "submission_version": null,
                                      "version": 1,
                                      "schema_json": {"contract_version": "work-report-schema/1.0", "sections": [], "fields": []}
                                    }
                                  ]
                                }
                                """.trimIndent()
                            )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "p2_wr_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "p2_wr_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = "p2220004-2222-4333-8444-555555555555",
            displayName = "Chuyên Viên Báo Cáo P2",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.WorkReportsScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workReportsLoading.value && vm.workReports.value.size == 2
        }
        composeTestRule.waitForIdle()

        // 1. Default launch MUST NOT show "Tất cả" or "Hôm nay" chips (matching AttendanceScreen), while displaying obligations
        composeTestRule.onNodeWithTag("work_reports_week_strip_all_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("work_reports_week_strip_today_chip").assertDoesNotExist()
        composeTestRule.onNodeWithText("Báo cáo Ngày Hôm Nay P2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo Ngày Khác Trong Tuần P2").assertIsDisplayed()

        // 2. Tap today's cell on HrpWeekStripDateSelector -> filters down to today's obligation only
        composeTestRule.onNodeWithTag("work_reports_week_strip_day_$todayIso").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Báo cáo Ngày Hôm Nay P2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo Ngày Khác Trong Tuần P2").assertDoesNotExist()

        // 3. Tap today's cell again -> clears single-day filter and restores full list immediately
        composeTestRule.onNodeWithTag("work_reports_week_strip_day_$todayIso").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Báo cáo Ngày Hôm Nay P2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Báo cáo Ngày Khác Trong Tuần P2").assertIsDisplayed()
    }

    @Test
    fun `direct edit button opens WorkerPrivilegedEditDialog when worker allowedActions directEdit is true even without entry_direct_edit capability and with blank submission_id`() {
        val entryId = "77777777-8888-4999-8aaa-bbbbbbbbbbbb"
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add("${request.method}:$path")
                return when {
                    path.startsWith("/api/direct-entry/entries/$entryId") && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "entry": {
                                "entry_id": "$entryId",
                                "submission_id": "",
                                "version": 3,
                                "project_id": "PRJ_SAMSUNG",
                                "first_work_date": "2026-10-15",
                                "employee_code": "HRP00999",
                                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                                "team_id": "11111111-2222-4333-8444-555555555555",
                                "provider_type": "hrp",
                                "labor_type": "SEASONAL",
                                "labor_type_display": "Thời vụ",
                                "worker_details": {
                                  "display_name": "Lê Văn Sửa Trực Tiếp",
                                  "gender": {"state": "provided", "value": "MALE"},
                                  "phone": {"state": "provided", "value": "0912345678"}
                                },
                                "employment_status": {
                                  "status": "ON",
                                  "effective_date": "2026-10-15",
                                  "version": 1
                                },
                                "documents": []
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "de_fix_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "de_fix_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // Actor does NOT have "entry_direct_edit" in /api/auth/session capabilities,
        // but backend row-level authorization granted worker.allowedActions.directEdit = true.
        val actorWithoutCap = AppActor(
            appUserId = "12121212-3434-4567-89ab-cdef01234567",
            displayName = "Quản lý Dự án Thực tế",
            capabilities = listOf("entry_read"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("managed")
        )
        val workerWithDirectEdit = sampleWorker(
            entryId = entryId,
            canView = true,
            canProposeChange = false,
            canDirectEdit = true
        ).copy(
            displayName = "Lê Văn Sửa Trực Tiếp",
            employeeCode = "HRP00999"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                val target = vm.directEditTarget.collectAsState().value
                val loadingId = vm.directEditLoadingEntryId.collectAsState().value
                WorkerOperationsRowCard(
                    worker = workerWithDirectEdit,
                    onViewDetail = {},
                    onDirectEdit = { vm.openDirectEdit(workerWithDirectEdit, actorOverride = actorWithoutCap) },
                    isDirectEditLoading = loadingId == entryId
                )
                target?.let { (w, detail) ->
                    com.example.ui.screens.WorkerPrivilegedEditDialog(
                        worker = w,
                        baselineDetail = detail,
                        catalog = null,
                        busy = false,
                        error = null,
                        onDismiss = { vm.closeDirectEdit() },
                        onSubmit = { _, _, _ -> }
                    )
                }
            }
        }

        // Tap direct edit pencil icon on worker row card (1-tap direct edit, no 3-dot overflow menu)
        composeTestRule.onNodeWithTag("worker_more_actions_$entryId").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_direct_edit_$entryId").assertIsDisplayed().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value != null
        }
        composeTestRule.waitForIdle()

        assertTrue(requestedPaths.any { it.contains("/api/direct-entry/entries/$entryId") })
        composeTestRule.onNodeWithText("Sửa trực tiếp hồ sơ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lê Văn Sửa Trực Tiếp (HRP00999) · v3").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun `v1_0_1_12112026 ux sync - resolves sampt_td to Pham Thai Sam, removes recruitment refresh button, numbers posts, uses Nam_Nu label, and filters by KCN and Hinh thuc`() {
        val actorId = "aaaa0112-2222-4333-8444-555555555555"
        val brief1 = "11111111-2222-4333-8444-555555555801"
        val brief2 = "22222222-2222-4333-8444-555555555802"
        val park1Id = "aaaaaaaa-1111-4222-8333-444444444801"
        val park2Id = "bbbbbbbb-1111-4222-8333-444444444802"

        fun buildPostJson(
            briefId: String,
            projectName: String,
            parkId: String,
            parkCode: String,
            parkName: String,
            laborKey: String,
            laborName: String
        ): String = """
            {
              "brief_id": "$briefId",
              "version": 1,
              "status": "PUBLISHED",
              "project": {"project_id": "PRJ_$parkCode", "display_name": "$projectName"},
              "industrial_park": {
                "industrial_park_id": "$parkId",
                "industrial_park_code": "$parkCode",
                "display_name": "$parkName",
                "active": true
              },
              "province": {
                "province_id": "cccccccc-1111-4222-8333-444444444803",
                "province_code": "BAC_GIANG",
                "display_name": "Bắc Giang"
              },
              "published_at": "2026-11-11T08:00:00Z",
              "updated_at": "2026-11-11T08:00:00Z",
              "withdrawn_at": null,
              "created_by_display_name": "Phạm Thái Sâm",
              "updated_by_display_name": "Phạm Thái Sâm",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Công ty Điện tử",
                "investment_origin": null,
                "manufacturing_industry": "Linh kiện",
                "job_description": "Lắp ráp",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "2 ca",
                "manager_name": "Quản lý Ẩn",
                "manager_phone": "0912345678",
                "labor_types": [{"labor_type_key": "$laborKey", "display_name": "$laborName"}],
                "supply_schedule_text": null,
                "expected_headcount": 100
              },
              "candidate": {
                "age_min": 18,
                "age_max": 35,
                "gender_requirement": "ANY",
                "education_requirement": "NONE",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": true,
                "entry_assessment_text": null,
                "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "8500000",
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
                "average_income_min_vnd": "9000000",
                "average_income_max_vnd": "13000000",
                "salary_payment_schedule": "Ngày 10",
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
                "require_photo_3x4": false,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": false,
                "other_documents_text": null
              },
              "allowed_actions": {"can_edit": false, "can_withdraw": false}
            }
        """.trimIndent()

        val post1Json = buildPostJson(brief1, "Dự Án Quang Châu 1", park1Id, "KCN_QC", "KCN Quang Châu", "THOI_VU", "Thời vụ")
        val post2Json = buildPostJson(brief2, "Dự Án Vân Trung 2", park2Id, "KCN_VT", "KCN Vân Trung", "CHINH_THUC", "Chính thức")

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED","message":"Unauthenticated"}""")
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Set-Cookie", "mini_bi_session=sess-sam; Path=/; HttpOnly")
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$actorId",
                                "display_name": "sampt.td",
                                "capabilities": ["entry_own"],
                                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": null,
                                "allowed_worker_tabs": ["recruited"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/leave/me") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "leave_year": 2026,
                                "authority": {
                                  "app_user_id": "$actorId",
                                  "role_key": "RECRUITER",
                                  "can_submit_own_request": true,
                                  "can_approve_requests": false,
                                  "is_shared_non_employee": false
                                },
                                "account": {
                                  "app_user_id": "$actorId",
                                  "display_name": "Phạm Thái Sâm",
                                  "personnel_code": "HRP001",
                                  "recruiter_id": null,
                                  "team_id": null,
                                  "team_display_name": "Nhóm Tuyển dụng"
                                },
                                "balance": {
                                  "quota_units": 12.0,
                                  "used_units": 1.0,
                                  "pending_units": 0.0,
                                  "remaining_units": 11.0,
                                  "available_units": 11.0
                                },
                                "requests": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/recruitment-posts") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [$post1Json, $post2Json],
                                "page_size": 10,
                                "has_more": false,
                                "next_cursor": null,
                                "snapshot_token": "snap-ux"
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ux_sync_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ux_sync_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }

        vm.login("sampt.td", "pass123", rememberAccount = true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.displayName == "Phạm Thái Sâm"
        }
        assertEquals("Phạm Thái Sâm", vm.currentActor.value?.displayName)

        composeTestRule.setContent {
            MyApplicationTheme {
                com.example.ui.screens.RecruitmentPostsScreen(viewModel = vm)
            }
        }

        vm.navigateTo(com.example.ui.MainDestination.RECRUITMENT)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 2 && !vm.recruitmentPostsLoading.value
        }
        composeTestRule.waitForIdle()

        // 1. Refresh button is removed
        composeTestRule.onNodeWithTag("recruitment_posts_refresh_button").assertDoesNotExist()

        // 2. Numbered project titles (1., 2.) and Nam/Nữ gender label
        composeTestRule.onNodeWithTag("recruitment_post_index_$brief1", useUnmergedTree = true).assertTextEquals("1.")
        composeTestRule.onNodeWithTag("recruitment_post_index_$brief2", useUnmergedTree = true).assertTextEquals("2.")
        composeTestRule.onNodeWithText("Dự Án Quang Châu 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dự Án Vân Trung 2").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Nam/Nữ · Độ tuổi: 18 – 35 tuổi").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Cặp Nam/Nữ", substring = true).assertDoesNotExist()

        // 3. Filter by KCN -> only post 1 shown, badge shows 1/2, clear button shown
        composeTestRule.onNodeWithTag("recruitment_filter_kcn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_filter_kcn_option_$park1Id").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1/2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dự Án Quang Châu 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dự Án Vân Trung 2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_filter_clear").assertIsDisplayed()

        // 4. Filter by Hình thức -> Chính thức (while KCN Quang Châu is selected) -> empty filtered box
        composeTestRule.onNodeWithTag("recruitment_filter_labor_type").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_filter_labor_type_option_CHINH_THUC").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recruitment_posts_filtered_empty_box").assertIsDisplayed()

        // 5. Clear filters -> both posts shown again
        composeTestRule.onNodeWithTag("recruitment_filter_clear").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Dự Án Quang Châu 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dự Án Vân Trung 2").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun `v1 0 2 sync - recruitment auto-loads all pages with KCN counts, attendance syncs single day without redundant chips, and week strips eliminate future dates`() {
        val actorId = "aaaa1211-2222-4333-8444-555555555512"
        val parkBaThienId = "aaaa1111-1111-4222-8333-444444440001"
        val parkKhaiQuangId = "aaaa1111-1111-4222-8333-444444440002"
        val todayIso = com.example.ui.components.HrpIsoDateUtils.todayIsoVietnam()
        val tomorrowIso = com.example.ui.components.HrpIsoDateUtils.addDays(todayIso, 1)
        val yesterdayIso = com.example.ui.components.HrpIsoDateUtils.addDays(todayIso, -1)

        fun buildPost(
            briefId: String,
            projectName: String,
            parkId: String,
            parkCode: String,
            parkName: String,
            laborKey: String,
            laborLabel: String
        ): String = """
            {
              "brief_id": "$briefId",
              "version": 1,
              "status": "PUBLISHED",
              "project": {
                "project_id": "aaaaaaaa-1111-4222-8333-444444440099",
                "display_name": "$projectName"
              },
              "industrial_park": {
                "industrial_park_id": "$parkId",
                "industrial_park_code": "$parkCode",
                "display_name": "$parkName",
                "active": true
              },
              "province": {
                "province_id": "aaaaaaaa-1111-4222-8333-444444440088",
                "province_code": "VINH_PHUC",
                "display_name": "Vĩnh Phúc"
              },
              "published_at": "2026-11-12T08:00:00Z",
              "updated_at": "2026-11-12T08:00:00Z",
              "withdrawn_at": null,
              "created_by_display_name": "Phạm Thái Sâm",
              "updated_by_display_name": "Phạm Thái Sâm",
              "withdrawn_by_display_name": null,
              "general": {
                "customer_name": "Công ty Điện tử",
                "investment_origin": "FDI",
                "manufacturing_industry": "Linh kiện",
                "job_description": "Lắp ráp",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca 12h",
                "manager_name": "Quản lý",
                "manager_phone": "0988777666",
                "labor_types": [{"labor_type_key": "$laborKey", "display_name": "$laborLabel"}],
                "supply_schedule_text": "Đi làm ngay",
                "expected_headcount": 50
              },
              "candidate": {
                "age_min": 18,
                "age_max": 38,
                "gender_requirement": "ANY",
                "education_requirement": "NONE",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": true,
                "entry_assessment_text": null,
                "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "6000000",
                "base_salary_conditions": null,
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": null,
                "living_allowance_vnd": null,
                "living_allowance_conditions": null,
                "seniority_allowance_vnd": null,
                "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": null,
                "eyesight_allowance_conditions": null,
                "other_allowance_text": null,
                "average_income_min_vnd": "9000000",
                "average_income_max_vnd": "13000000",
                "salary_payment_schedule": "Ngày 15",
                "salary_advance_available": true,
                "salary_advance_amount_vnd": "1000000",
                "salary_advance_schedule": "Thứ 6",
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
                "ppe_provided": true,
                "ppe_details": null,
                "other_benefits": null
              },
              "documents": {
                "require_original_cccd_and_copy": true,
                "require_certified_resume": false,
                "require_health_certificate_within_6_months": false,
                "require_photo_3x4": false,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": false,
                "other_documents_text": null
              },
              "allowed_actions": {
                "can_edit": false,
                "can_withdraw": false
              }
            }
        """.trimIndent()

        val page1Items = (1..2).map { i ->
            buildPost(
                briefId = "11111111-1111-4111-8111-11111111000$i",
                projectName = "Dự Án Bá Thiện $i",
                parkId = parkBaThienId,
                parkCode = "KCN_BA_THIEN_1",
                parkName = "KCN Bá Thiện 1",
                laborKey = "THOI_VU",
                laborLabel = "Thời vụ"
            )
        }
        val page2Items = (1..5).map { i ->
            buildPost(
                briefId = "22222222-2222-4222-8222-22222222000$i",
                projectName = "Dự Án Khai Quang $i",
                parkId = parkKhaiQuangId,
                parkCode = "KCN_KHAI_QUANG",
                parkName = "KCN Khai Quang",
                laborKey = "CHINH_THUC",
                laborLabel = "Chính thức"
            )
        }

        val recordedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$actorId",
                                    "display_name": "Phạm Thái Sâm",
                                    "capabilities": ["entry_read", "report_submit"],
                                    "scopes": [{"kind": "own", "reference": "$actorId", "valid_from": "2026-01-01", "valid_to": null}],
                                    "self_recruiter_suggestion": null,
                                    "allowed_worker_tabs": ["managed"]
                                  }
                                }
                                """.trimIndent()
                            )
                    path.startsWith("/api/attendance/time") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "server_time": "${todayIso}T08:00:00.000Z",
                                  "expires_at": "${todayIso}T08:10:00.000Z",
                                  "time_token": "tok-1211"
                                }
                                """.trimIndent()
                            )
                    path.startsWith("/api/attendance/history") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "report": {
                                    "pagination": {"page": 1, "page_size": 50, "total_items": 0, "total_pages": 0, "has_more": false},
                                    "items": []
                                  }
                                }
                                """.trimIndent()
                            )
                    path.startsWith("/api/attendance/explanations") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "viewer": {
                                    "app_user_id": "$actorId",
                                    "can_submit_explanation": true,
                                    "can_approve_explanations": false,
                                    "is_shared_non_employee": false
                                  },
                                  "today_local": "$todayIso",
                                  "selected_date": "$todayIso",
                                  "day_evaluation": {
                                    "business_date": "$todayIso",
                                    "policy_profile_code_used": "DEFAULT",
                                    "policy_profile_name_used": "Hành chính",
                                    "policy_is_default_used": true,
                                    "slots": []
                                  },
                                  "items": [],
                                  "pagination": {"limit": 50, "offset": 0, "total": 0}
                                }
                                """.trimIndent()
                            )
                    path.startsWith("/api/recruitment-posts?") -> {
                        val facetsFieldsJson = """
                            "total_count": 7,
                            "industrial_parks": [
                              {
                                "industrial_park_id": "$parkBaThienId",
                                "industrial_park_code": "KCN_BA_THIEN_1",
                                "display_name": "KCN Bá Thiện 1",
                                "active": true,
                                "job_count": 2
                              },
                              {
                                "industrial_park_id": "$parkKhaiQuangId",
                                "industrial_park_code": "KCN_KHAI_QUANG",
                                "display_name": "KCN Khai Quang",
                                "active": true,
                                "job_count": 5
                              }
                            ],
                            "labor_types": [
                              {
                                "labor_type_key": "CHINH_THUC",
                                "display_name": "Chính thức",
                                "job_count": 5
                              },
                              {
                                "labor_type_key": "THOI_VU",
                                "display_name": "Thời vụ",
                                "job_count": 2
                              }
                            ]
                        """.trimIndent()
                        if (path.contains("industrial_park_id=$parkKhaiQuangId") || path.contains("cursor=cur-p2")) {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "items": [${page2Items.joinToString(",")}],
                                        "page_size": 10,
                                        "has_more": false,
                                        "next_cursor": null,
                                        "snapshot_token": "snap-1211",
                                        $facetsFieldsJson
                                      }
                                    }
                                    """.trimIndent()
                                )
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "items": [${page1Items.joinToString(",")}],
                                        "page_size": 10,
                                        "has_more": true,
                                        "next_cursor": "cur-p2",
                                        "snapshot_token": "snap-1211",
                                        $facetsFieldsJson
                                      }
                                    }
                                    """.trimIndent()
                                )
                        }
                    }
                    else ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"items":[],"obligations":[]}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "v102_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "v102_prefs_${System.nanoTime()}.preferences_pb")
        val anchorFile = File(app.cacheDir, "v102_anchor_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "v102_saved_${System.nanoTime()}.enc")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("sid_v102")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile, anchorFile, savedCredsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(viewModel = vm)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value && vm.currentActor.value != null
        }
        composeTestRule.waitForIdle()

        // 1. Attendance Screen: default today selected, NO "Tất cả" or "Hôm nay" chips, NO future date cells, single-day history query
        composeTestRule.onNodeWithTag("checkin_history_week_strip_all_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("checkin_history_week_strip_today_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("checkin_history_week_strip_day_$todayIso").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checkin_history_week_strip_day_$tomorrowIso").assertDoesNotExist()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            recordedPaths.any { it.startsWith("/api/attendance/history") }
        }
        assertTrue(
            "Attendance history sync must query only single selected day (from_date == to_date == $todayIso)",
            recordedPaths.any {
                it.startsWith("/api/attendance/history?from_date=$todayIso&to_date=$todayIso&page=1&page_size=50")
            }
        )

        // Selecting yesterday on week strip queries only yesterday
        composeTestRule.onNodeWithTag("checkin_history_week_strip_day_$yesterdayIso").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            recordedPaths.any {
                it.startsWith("/api/attendance/history?from_date=$yesterdayIso&to_date=$yesterdayIso&page=1&page_size=50")
            }
        }

        // 2. Explanation Tab: duplicate manual date input row removed, week strip has no future dates
        vm.selectAttendanceTab(com.example.data.AttendanceAreaTab.EXPLANATION)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("explanation_week_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explanation_week_strip_day_$tomorrowIso").assertDoesNotExist()
        composeTestRule.onNodeWithTag("explanation_selected_date_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("explanation_date_picker_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("explanation_today_button").assertDoesNotExist()

        // 3. WorkReports Screen: week strip has no future dates and no "Tất cả" / "Hôm nay" chips
        vm.navigateTo(com.example.ui.MainDestination.WORK_REPORTS)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("work_reports_week_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("work_reports_week_strip_all_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("work_reports_week_strip_today_chip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("work_reports_week_strip_day_$todayIso").assertIsDisplayed()
        composeTestRule.onNodeWithTag("work_reports_week_strip_day_$tomorrowIso").assertDoesNotExist()

        // 4. Recruitment Screen: loads ONLY page 1 (stops at page 1, waiting for user click) while facets show KCN Khai Quang (5)
        vm.navigateTo(com.example.ui.MainDestination.RECRUITMENT)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 2 &&
                !vm.recruitmentPostsLoading.value &&
                !vm.recruitmentPostsLoadingMore.value
        }
        composeTestRule.waitForIdle()
        assertFalse(recordedPaths.any { it.contains("/api/recruitment-posts/context") })
        assertTrue(recordedPaths.contains("/api/recruitment-posts?include_facets=true&page_size=10"))
        assertFalse(
            "App must stop at page 1 and NOT auto-fetch cursor=cur-p2 on screen entry",
            recordedPaths.any { it.contains("cursor=cur-p2") }
        )
        composeTestRule.onNodeWithText("7").assertIsDisplayed()
        composeTestRule.onNodeWithText("2+").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_posts_load_more_button").assertIsDisplayed()

        // KCN dropdown already has full facets from page 1 response (including KCN Khai Quang (5) from page 2)
        composeTestRule.onNodeWithTag("recruitment_filter_kcn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Tất cả KCN (7)").assertIsDisplayed()
        composeTestRule.onNodeWithText("KCN Bá Thiện 1 (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("KCN Khai Quang (5)").assertIsDisplayed().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.recruitmentPosts.value.size == 5 && !vm.recruitmentPostsLoading.value
        }
        composeTestRule.waitForIdle()

        assertTrue(
            recordedPaths.contains("/api/recruitment-posts?include_facets=true&page_size=10&industrial_park_id=$parkKhaiQuangId")
        )
        composeTestRule.onNodeWithText("KCN: KCN Khai Quang (5)").assertIsDisplayed()
        composeTestRule.onNodeWithText("5/7").assertIsDisplayed()
    }

    @Test
    fun `hrp bulletin topbar button loads remote bulletins handles category filter pagination detail read and read-all plus 404 empty fallback`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val actorUserId = "11111111-2222-4333-8444-555555555555"
        val bulHrId = "10000000-0000-4000-8000-000000000101"
        val bulHolidayId = "10000000-0000-4000-8000-000000000102"
        val bulPolicyId = "10000000-0000-4000-8000-000000000103"
        val bulPage2Id = "10000000-0000-4000-8000-000000000104"
        val recordedRequests = CopyOnWriteArrayList<String>()
        var simulate404 = false
        val readIdsOnServer = java.util.Collections.synchronizedSet(mutableSetOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val method = request.method.orEmpty()
                recordedRequests.add("$method:$path")
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "actor": {
                                    "app_user_id": "$actorUserId",
                                    "display_name": "Nguyễn Đức Thuận",
                                    "capabilities": ["entry_read", "entry_create", "submission_create"],
                                    "scopes": [{"kind": "own", "reference": "$actorUserId", "valid_from": "2026-01-01", "valid_to": null}],
                                    "allowed_worker_tabs": ["uploader"]
                                  }
                                }
                                """.trimIndent()
                            )
                    path.startsWith("/api/bulletins") && simulate404 ->
                        MockResponse()
                            .setResponseCode(404)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    path == "/api/bulletins/read-all" && method == "POST" -> {
                        readIdsOnServer.addAll(listOf(bulHrId, bulHolidayId, bulPolicyId, bulPage2Id))
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"data":{"unread_count":0}}""")
                    }
                    path == "/api/bulletins/$bulHolidayId/read" && method == "POST" -> {
                        readIdsOnServer.add(bulHolidayId)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"data":{"unread_count":2}}""")
                    }
                    path == "/api/bulletins/$bulHolidayId" && method == "GET" -> {
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "data": {
                                    "item": {
                                      "bulletin_id": "$bulHolidayId",
                                      "title": "Lịch nghỉ lễ ngày Văn hóa Việt Nam",
                                      "category": "HOLIDAY_SCHEDULE",
                                      "badge_text": "Lịch nghỉ lễ",
                                      "is_pinned": true,
                                      "is_read": ${bulHolidayId in readIdsOnServer},
                                      "published_at": "2026-11-28T07:30:00Z",
                                      "author_display": "Phòng Hành chính - Nhân sự HRPartner",
                                      "summary": "Thông báo lịch nghỉ lễ chính thức từ máy chủ.",
                                      "content_sections": [
                                        "Mục 1: Nghỉ lễ theo quy định hiện hành.",
                                        "Mục 2: Bố trí trực ca tại KCN."
                                      ],
                                      "attachments": []
                                    }
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/bulletins?") -> {
                        val unreadNow = listOf(bulHrId, bulHolidayId, bulPolicyId).count { it !in readIdsOnServer }
                        when {
                            path.contains("category=HOLIDAY_SCHEDULE") -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "unread_count": $unreadNow,
                                        "page_size": 10,
                                        "has_more": false,
                                        "next_cursor": null,
                                        "items": [
                                          {
                                            "bulletin_id": "$bulHolidayId",
                                            "title": "Lịch nghỉ lễ ngày Văn hóa Việt Nam",
                                            "category": "HOLIDAY_SCHEDULE",
                                            "badge_text": "Lịch nghỉ lễ",
                                            "is_pinned": true,
                                            "is_read": ${bulHolidayId in readIdsOnServer},
                                            "published_at": "2026-11-28T07:30:00Z",
                                            "author_display": "Phòng Hành chính",
                                            "summary": "Thông báo lịch nghỉ lễ."
                                          }
                                        ]
                                      }
                                    }
                                    """.trimIndent()
                                )
                            path.contains("cursor=page2") -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "unread_count": $unreadNow,
                                        "page_size": 10,
                                        "has_more": false,
                                        "next_cursor": null,
                                        "items": [
                                          {
                                            "bulletin_id": "$bulPage2Id",
                                            "title": "Bản tin trang 2 từ Server",
                                            "category": "HR_NEWS",
                                            "is_pinned": false,
                                            "is_read": true,
                                            "published_at": "2026-11-26T08:00:00Z",
                                            "author_display": "Ban Nhân sự",
                                            "summary": "Nội dung trang 2."
                                          }
                                        ]
                                      }
                                    }
                                    """.trimIndent()
                                )
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "data": {
                                        "unread_count": $unreadNow,
                                        "page_size": 10,
                                        "has_more": true,
                                        "next_cursor": "page2",
                                        "items": [
                                          {
                                            "bulletin_id": "$bulHrId",
                                            "title": "Tin nhân sự ngày 28-11-2026",
                                            "category": "HR_NEWS",
                                            "badge_text": "Mới",
                                            "is_pinned": true,
                                            "is_read": ${bulHrId in readIdsOnServer},
                                            "published_at": "2026-11-28T08:00:00Z",
                                            "author_display": "Ban Nhân sự",
                                            "summary": "Tóm tắt bản tin thật trên BI2."
                                          },
                                          {
                                            "bulletin_id": "$bulHolidayId",
                                            "title": "Lịch nghỉ lễ ngày Văn hóa Việt Nam",
                                            "category": "HOLIDAY_SCHEDULE",
                                            "badge_text": "Lịch nghỉ lễ",
                                            "is_pinned": true,
                                            "is_read": ${bulHolidayId in readIdsOnServer},
                                            "published_at": "2026-11-28T07:30:00Z",
                                            "author_display": "Phòng Hành chính",
                                            "summary": "Thông báo lịch nghỉ lễ."
                                          },
                                          {
                                            "bulletin_id": "$bulPolicyId",
                                            "title": "Quy định vận hành tuần cuối tháng 11",
                                            "category": "INTERNAL_POLICY",
                                            "is_pinned": false,
                                            "is_read": ${bulPolicyId in readIdsOnServer},
                                            "published_at": "2026-11-27T09:00:00Z",
                                            "author_display": "Ban Vận hành",
                                            "summary": "Tóm tắt quy định vận hành."
                                          }
                                        ]
                                      }
                                    }
                                    """.trimIndent()
                                )
                        }
                    }
                    else ->
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        server.start()

        val bulletinManager = com.example.data.HrpBulletinManager.getInstance(app)
        bulletinManager.clearAllForTest()

        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "bulletin_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "bulletin_prefs_${System.nanoTime()}.preferences_pb")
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
                    .value("valid_bulletin_sid")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        try {
            composeTestRule.setContent {
                MyApplicationTheme {
                    MiniBiAppRoot(viewModel = vm)
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 8_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                !vm.sessionBootstrapping.value &&
                    vm.currentActor.value != null &&
                    vm.bulletins.value.isNotEmpty()
            }
            composeTestRule.waitForIdle()

            // 1. Top bar displays remote unread badge = 3 and notifies 3 new bulletins once
            composeTestRule.onNodeWithTag("topbar_bulletin_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("topbar_bell_reminder_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("topbar_bulletin_badge", useUnmergedTree = true).assertIsDisplayed()
            assertEquals(3, vm.bulletinUnreadCount.value)
            assertEquals(3, bulletinManager.getNotifiedBulletinIds(actorUserId).size)

            // 2. Tap bulletin button -> opens real list without mockup banner
            composeTestRule.onNodeWithTag("topbar_bulletin_button").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("hrp_bulletin_dialog").assertIsDisplayed()
            composeTestRule.onNodeWithTag("bulletin_dialog_title").assertIsDisplayed()
            composeTestRule.onNodeWithText("Thông báo").assertIsDisplayed()
            composeTestRule.onNodeWithText("Bản tin HRPartner").assertDoesNotExist()
            composeTestRule.onNodeWithText("Thông báo, lịch nghỉ lễ & vận hành nội bộ").assertDoesNotExist()
            composeTestRule.onNodeWithTag("bulletin_mockup_banner").assertDoesNotExist()
            composeTestRule.onNodeWithTag("bulletin_mark_all_read_button").assertIsDisplayed()
            composeTestRule.onNodeWithText("Tin nhân sự ngày 28-11-2026").assertIsDisplayed()

            // 3. Filter by category hits GET /api/bulletins?category=HOLIDAY_SCHEDULE&page_size=10
            composeTestRule.onNodeWithTag("bulletin_category_chip_HOLIDAY_SCHEDULE").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                recordedRequests.any { it.contains("category=HOLIDAY_SCHEDULE") } && !vm.bulletinsLoading.value
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Lịch nghỉ lễ ngày Văn hóa Việt Nam").assertIsDisplayed()
            composeTestRule.onNodeWithText("Tin nhân sự ngày 28-11-2026").assertDoesNotExist()

            // Switch back to ALL and load page 2 via "Tải thêm"
            composeTestRule.onNodeWithTag("bulletin_category_chip_ALL").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                vm.bulletins.value.size == 3 && !vm.bulletinsLoading.value
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("bulletin_load_more_button").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                vm.bulletins.value.any { it.bulletinId == bulPage2Id }
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Bản tin trang 2 từ Server").performScrollTo().assertIsDisplayed()

            // 4. Open unread item detail -> fetches detail + calls POST /read, empty attachments hidden cleanly
            composeTestRule.onNodeWithTag("bulletin_card_$bulHolidayId").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                recordedRequests.any { it == "GET:/api/bulletins/$bulHolidayId" } &&
                    recordedRequests.any { it == "POST:/api/bulletins/$bulHolidayId/read" } &&
                    !vm.bulletinDetailLoading.value
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("bulletin_detail_view").assertIsDisplayed()
            composeTestRule.onNodeWithText("Mục 1: Nghỉ lễ theo quy định hiện hành.").assertIsDisplayed()
            composeTestRule.onNodeWithText("Tệp đính kèm", substring = true).assertDoesNotExist()
            assertEquals(2, vm.bulletinUnreadCount.value)

            // 5. Return to list -> unread dot gone -> tap "Đánh dấu tất cả đã đọc" -> calls POST /read-all & badge clears
            composeTestRule.onNodeWithTag("bulletin_detail_back_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("bulletin_unread_dot_$bulHolidayId", useUnmergedTree = true).assertDoesNotExist()
            composeTestRule.onNodeWithTag("bulletin_mark_all_read_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                recordedRequests.any { it == "POST:/api/bulletins/read-all" } &&
                    !vm.bulletinMarkingAllRead.value
            }
            composeTestRule.waitForIdle()
            assertEquals(0, vm.bulletinUnreadCount.value)
            composeTestRule.onNodeWithTag("bulletin_mark_all_read_button").assertDoesNotExist()

            // 6. Verify HTTP 404 fallback renders empty state "Chưa có bản tin mới" without showing mockup cards
            simulate404 = true
            composeTestRule.onNodeWithTag("bulletin_refresh_button").performClick()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                !vm.bulletinsLoading.value && vm.bulletins.value.isEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("bulletin_empty_state").assertIsDisplayed()
            composeTestRule.onNodeWithText("Chưa có bản tin mới").assertIsDisplayed()
            composeTestRule.onNodeWithTag("bulletin_close_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("topbar_bulletin_badge", useUnmergedTree = true).assertDoesNotExist()
        } finally {
            bulletinManager.clearAllForTest()
        }
    }

    @Test
    @Config(qualifiers = "w480dp-h1600dp")
    fun `refactor golive - hr operator avoids 403 deep workforce, proposes change via change_request_create, reviews via effective_report_review_scopes, and uploader sees Cap moi`() {
        val actorId = "11112222-3333-4444-8555-666677778888"
        val entryId = "99990000-1111-4222-8333-444455556666"
        val submissionId = "88880000-1111-4222-8333-444455557777"
        val obligationId = "77770000-1111-4222-8333-444455558888"
        val recordedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add("${request.method}:$path")
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(403)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"FORBIDDEN","message":"Catalog restricted"}""")
                    path.startsWith("/api/direct-entry/entries/$entryId/change-requests") && request.method == "POST" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"request":{"request_id":"req-12345678","status":"PENDING"}}""")
                    path.startsWith("/api/direct-entry/entries/$entryId") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "entry": {
                                "entry_id": "$entryId",
                                "submission_id": "$submissionId",
                                "version": 2,
                                "project_id": "PRJ_A",
                                "first_work_date": "2026-11-10",
                                "employee_code": "HRP888",
                                "recruiter_id": "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
                                "provider_type": "hrp",
                                "labor_type": "OFFICIAL",
                                "worker_details": {"display_name": "Nguyễn Văn Đề Xuất"},
                                "employment_status": {"status": "ON", "effective_date": "2026-11-10", "version": 1},
                                "documents": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/submissions") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "items": [
                                {
                                  "submission_id": "$submissionId",
                                  "state": "SUBMITTED",
                                  "version": 1,
                                  "entry_count": 3,
                                  "created_at": "2026-11-26T08:00:00Z",
                                  "updated_at": "2026-11-26T08:05:00Z",
                                  "submitted_at": "2026-11-26T08:05:00Z",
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
                    path.startsWith("/api/work-reports/obligations") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":[]}""")
                    path.startsWith("/api/work-reports/reviews") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "items": [
                                {
                                  "obligation_id": "$obligationId",
                                  "template_id": "dddd1111-eeee-4222-8333-ffff44445555",
                                  "template_code": "DAILY",
                                  "template_name": "Báo cáo Ngày",
                                  "period_type": "DAILY",
                                  "period_key": "2026-11-27",
                                  "due_at": "2026-11-27T23:59:00+07:00",
                                  "assignee_user_id": "22223333-4444-4555-8666-777788889999",
                                  "assignee_display_name": "Trần Ủy Quyền",
                                  "submission_state": "SUBMITTED",
                                  "submission_version": 1,
                                  "payload": {"calls_made": 12}
                                }
                              ],
                              "has_more": false
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/reporting/overview") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{},"items":[],"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "refactor_golive_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "refactor_golive_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        // 1. HR_OPERATOR has scope ALL (for catalogs) + entry_own, WITHOUT entry_admin / report_analytics_view
        val hrOperatorActor = AppActor(
            appUserId = actorId,
            displayName = "HR Operator",
            capabilities = listOf("entry_own", "catalog_master_manage"),
            scopes = listOf(ActorScope("all", "ALL", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("recruited")
        )
        assertFalse(hrOperatorActor.canViewDeepWorkforceReport())
        assertTrue(hrOperatorActor.canAccessDashboard())
        vm.refreshDashboardData(hrOperatorActor)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.generalOverviewLoading.value
        }
        assertFalse(
            "HR_OPERATOR without entry_admin/report_analytics_view must NEVER call /api/reporting/workforce-deep",
            recordedPaths.any { it.contains("/api/reporting/workforce-deep") }
        )

        // 2. Delegated reviewer with effective_report_review_scopes sees Chờ duyệt and loads reviews
        val delegatedActor = AppActor(
            appUserId = actorId,
            displayName = "Delegated Reviewer",
            capabilities = listOf("report_view"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            effectiveReportReviewScopes = listOf("team:TEAM_NORTH")
        )
        vm.refreshWorkReportsData(delegatedActor)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.reviewQueue.value.isNotEmpty()
        }
        assertEquals(obligationId, vm.reviewQueue.value.single().obligationId)

        // 3. Uploader-only unlinked recruiter sees WORKERS in nav + Cấp mới + own submissions, and proposeChange works with change_request_create
        val uploaderCreator = AppActor(
            appUserId = actorId,
            displayName = "Tuyển dụng mới",
            capabilities = listOf("entry_create", "submission_create", "change_request_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            allowedWorkerTabs = listOf("uploader")
        )
        assertTrue(com.example.ui.resolveMainNavigationDestinations(uploaderCreator).contains(com.example.ui.MainDestination.DASHBOARD))
        assertFalse(
            com.example.ui.resolveMainNavigationDestinations(
                uploaderCreator,
                isHomeSummaryAvailable = false
            ).contains(com.example.ui.MainDestination.DASHBOARD)
        )
        assertTrue(com.example.ui.resolveMainNavigationDestinations(uploaderCreator).contains(com.example.ui.MainDestination.WORKERS))

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = uploaderCreator,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.ownSubmissions.value.isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("go_to_new_entry_from_workers").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đợt #${submissionId.take(8)}").assertIsDisplayed()
        assertFalse(recordedPaths.any { it.contains("scope=uploader") })

        // 4. openDirectEdit swallows catalog 403 silently without setting catalogError
        val directEditWorker = sampleWorker(entryId, canView = true, canProposeChange = false, canDirectEdit = true)
        composeTestRule.runOnIdle {
            vm.openDirectEdit(directEditWorker, actorOverride = delegatedActor)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value != null
        }
        assertNull(vm.catalogError.value)
        assertNull(vm.catalog.value)
        composeTestRule.runOnIdle { vm.closeDirectEdit() }

        // 5. openProposeChange works for row with allowedActions.proposeChange = true even without deprecated entry_propose_change
        val proposeWorker = sampleWorker(entryId, canView = true, canProposeChange = true, canDirectEdit = false)
        composeTestRule.runOnIdle {
            vm.openProposeChange(proposeWorker, actorOverride = uploaderCreator)
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.proposeChangeTarget.value != null
        }
        assertEquals(entryId, vm.proposeChangeTarget.value?.first?.entryId)
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun `collaborator new entry source switching preserves HRP recruiter, enforces active CTV, and retains draft attachments on 400 failure`() {
        val hrpRec1 = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val hrpRec2 = "aaaaaaaa-bbbb-4ccc-8ddd-333333333333"
        val vendorRec = "aaaaaaaa-bbbb-4ccc-8ddd-222222222222"
        val createdWorkerId = "11111111-2222-4333-8444-555555555599"
        val submittedBodies = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-11-28",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án CTV"}],
                                "recruiters": [
                                  {"recruiter_id": "$hrpRec1", "display_name": "Nguyễn HRP 1", "personnel_code": "HRP01", "provider_type": "hrp"},
                                  {"recruiter_id": "$hrpRec2", "display_name": "Trần HRP 2", "personnel_code": "HRP02", "provider_type": "hrp"},
                                  {"recruiter_id": "$vendorRec", "display_name": "Vendor A", "personnel_code": "VND01", "provider_type": "vendor"}
                                ],
                                "banks": [{"bank_id": "VCB", "display_name": "Vietcombank"}],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}],
                                "collaborators": [
                                  {"collaborator_id": "CTV_ACTIVE", "display_name": "CTV Hoạt Động", "active": true},
                                  {"collaborator_id": "CTV_INACTIVE", "display_name": "CTV Ngừng", "active": false}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/submissions") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    path == "/api/direct-entry/worker-profiles" -> MockResponse()
                        .setResponseCode(201)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "CREATED",
                              "created": true,
                              "profile": {
                                "worker_id": "$createdWorkerId",
                                "worker_code": "HRP0099",
                                "identity_status": "ACTIVE",
                                "display_name": "Nguyễn CTV Mới",
                                "national_id": "079095008811",
                                "version": 1,
                                "cccd_locked": true
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/$createdWorkerId/projects" -> {
                        submittedBodies.add(request.body.readUtf8())
                        MockResponse()
                            .setResponseCode(400)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":false,"code":"BATCH_INVALID","message":"Môi trường chưa bật CTV"}""")
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ctv_new_entry_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ctv_new_entry_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val actor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "Tuyển dụng HRP",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = hrpRec1,
            allowedWorkerTabs = listOf("uploader")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = {},
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }

        // Step 1 CCCD-first lookup -> NOT_FOUND unlocks Personal Info & Step 2
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)
        composeTestRule.onNodeWithTag("row_1_full_name").performTextInput("Nguyễn CTV Mới")

        // Complete Step 2: select project + CTV source -> collaborator dropdown appears, Save stays disabled until CTV is picked
        composeTestRule.onNodeWithTag("row_1_project").performClick()
        composeTestRule.onNodeWithText("Dự án CTV").performClick()
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("CTV").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("direct_entry_new_workers_lazy_column")
            .performScrollToNode(hasTestTag("save_valid_workers_button"))
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // Collaborator dropdown shows active only, not inactive
        composeTestRule.onNodeWithTag("row_1_collaborator").performClick()
        composeTestRule.onNodeWithTag("row_1_collaborator_option_CTV_INACTIVE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_collaborator_option_CTV_ACTIVE").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("direct_entry_new_workers_lazy_column")
            .performScrollToNode(hasTestTag("save_valid_workers_button"))
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsEnabled()

        // Switch CTV -> HRP trực tiếp clears CTV while preserving HRP recruiter; switch back to CTV & re-pick CTV -> Vendor clears both
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", vm.newWorkerDraftRows.first().collaboratorId)
        assertEquals(hrpRec1, vm.newWorkerDraftRows.first().recruiterId)

        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("Vendor").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", vm.newWorkerDraftRows.first().collaboratorId)
        assertEquals(vendorRec, vm.newWorkerDraftRows.first().recruiterId)

        // Pick CTV again with HRP recruiter 2 + local attachment, trigger 400 failure -> draft + CTV + attachment remain 100% intact
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("CTV").performClick()
        composeTestRule.onNodeWithTag("row_1_recruiter").performClick()
        composeTestRule.onNodeWithTag("row_1_recruiter_option_$hrpRec2").performClick()
        composeTestRule.onNodeWithTag("row_1_collaborator").performClick()
        composeTestRule.onNodeWithTag("row_1_collaborator_option_CTV_ACTIVE").performClick()
        vm.newWorkerDraftRows[0] = vm.newWorkerDraftRows[0].copy(
            portraitStage = com.example.data.StagedDocumentRef(
                stageId = "",
                documentType = "WORKER_PORTRAIT",
                fileName = "portrait.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 1024L,
                localFilePath = "/tmp/portrait.jpg"
            )
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("direct_entry_new_workers_lazy_column")
            .performScrollToNode(hasTestTag("save_valid_workers_button"))
        composeTestRule.onNodeWithTag("save_valid_workers_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.workerMutationBusy.value && vm.workerMutationError.value != null
        }
        assertEquals(1, submittedBodies.size)
        assertTrue(submittedBodies.first().contains("\"collaborator_id\":\"CTV_ACTIVE\""))
        assertTrue(vm.workerMutationError.value!!.contains("CTV"))
        assertEquals("CTV_ACTIVE", vm.newWorkerDraftRows.first().collaboratorId)
        assertEquals(hrpRec2, vm.newWorkerDraftRows.first().recruiterId)
        assertTrue(vm.newWorkerDraftRows.first().portraitStage != null)
    }

    @Test
    @Config(qualifiers = "w480dp-h2400dp")
    fun `worker directory source filters and detail card render CTV while edit and propose dialogs handle inactive CTV and clear to null`() {
        val entryId = "66666666-7777-4888-9999-aaaaaaaaaaaa"
        val hrpRec1 = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val queriedPaths = CopyOnWriteArrayList<String>()
        val editPatchBodies = CopyOnWriteArrayList<String>()
        var currentCollaboratorId: String? = "CTV_OLD"
        var currentCollaboratorName: String? = "CTV Ngừng Hoạt Động"
        var currentVersion = 2
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                queriedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .addHeader("Set-Cookie", "mini_bi_sid=sid_ctv_test; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555555",
                                "display_name": "Admin Toàn Quyền",
                                "capabilities": ["entry_admin", "entry_privileged_edit", "change_request_create"],
                                "scopes": [{"kind": "all", "reference": "ALL", "valid_from": "2026-01-01", "valid_to": null}],
                                "self_recruiter_suggestion": "$hrpRec1"
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-2222-4333-8444-555555555555",
                                "allowed_worker_tabs": ["all"]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/entries/$entryId/privileged-edit") -> {
                        val rawBody = request.body.readUtf8()
                        editPatchBodies.add(rawBody)
                        val patchObj = org.json.JSONObject(rawBody).getJSONObject("patch")
                        if (patchObj.has("collaborator_id")) {
                            if (patchObj.isNull("collaborator_id")) {
                                currentCollaboratorId = null
                                currentCollaboratorName = null
                            } else {
                                currentCollaboratorId = patchObj.getString("collaborator_id")
                                currentCollaboratorName = "CTV Đang Chạy"
                            }
                        }
                        currentVersion += 1
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"entry_id":"$entryId","version":$currentVersion}""")
                    }
                    path.startsWith("/api/direct-entry/workers") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "scope": "all",
                              "page_size": 25,
                              "has_more": false,
                              "next_cursor": null,
                              "authorization_date": "2026-11-28",
                              "summary": {"total_workers": 1, "project_count": 1, "recruiter_count": 1},
                              "items": [
                                {
                                  "entry_id": "$entryId",
                                  "entry_version": 2,
                                  "submission_state": "SUBMITTED",
                                  "employee_code": "hrp-2026-000888",
                                  "display_name": "Lê Thị Nguồn CTV",
                                  "project_id": "PRJ_01",
                                  "project_display": "Dự án Alpha",
                                  "first_work_date": "2026-11-15",
                                  "labor_type": "TEMPORARY",
                                  "labor_type_display": "Thời vụ",
                                  "employment_status": "ON",
                                  "recruiter_id": "$hrpRec1",
                                  "recruiter_display": "Nguyễn HRP",
                                  "provider_type": "hrp",
                                  "collaborator_id": "CTV_OLD",
                                  "collaborator_display_name": "CTV Ngừng Hoạt Động",
                                  "is_project_manager": false,
                                  "allowed_actions": {"view": true, "propose_change": true, "direct_edit": true}
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/entries/$entryId") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "entry": {
                                "entry_id": "$entryId",
                                "submission_id": "77777777-8888-4999-8aaa-bbbbbbbbbbbb",
                                "version": $currentVersion,
                                "project_id": "PRJ_01",
                                "first_work_date": "2026-11-15",
                                "employee_code": "hrp-2026-000888",
                                "recruiter_id": "$hrpRec1",
                                "recruiter_display": "Nguyễn HRP",
                                "team_id": "TEAM_1",
                                "provider_type": "hrp",
                                "collaborator_id": ${if (currentCollaboratorId != null) "\"$currentCollaboratorId\"" else "null"},
                                "collaborator_display_name": ${if (currentCollaboratorName != null) "\"$currentCollaboratorName\"" else "null"},
                                "labor_type": "TEMPORARY",
                                "labor_type_display": "Thời vụ",
                                "worker_details": {"display_name": "Lê Thị Nguồn CTV", "phone": {"state": "provided", "value": "0901234567"}},
                                "employment_status": {"status": "ON", "effective_date": "2026-11-15", "version": 1}
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-11-28",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án Alpha"}],
                                "recruiters": [{"recruiter_id": "$hrpRec1", "display_name": "Nguyễn HRP", "personnel_code": "HRP01", "provider_type": "hrp"}],
                                "banks": [{"bank_id": "VCB", "display_name": "Vietcombank"}],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}],
                                "collaborators": [
                                  {"collaborator_id": "CTV_ACTIVE", "display_name": "CTV Đang Chạy", "active": true},
                                  {"collaborator_id": "CTV_OLD", "display_name": "CTV Ngừng Hoạt Động", "active": false}
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/direct-entry/worker-profiles/") -> MockResponse()
                        .setResponseCode(404)
                        .setHeader("Content-Type", "text/html")
                        .setBody("<html>404 Not Found</html>")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "ctv_dir_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "ctv_dir_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)

        val adminActor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "Admin Toàn Quyền",
            capabilities = listOf("entry_admin", "entry_privileged_edit", "change_request_create"),
            scopes = listOf(ActorScope("all", "ALL", "2026-01-01", null)),
            selfRecruiterSuggestion = hrpRec1,
            allowedWorkerTabs = listOf("all")
        )

        vm.login("admin_ctv@hrpartner.vn", "pass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value?.appUserId == adminActor.appUserId
        }

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkersAndDirectEntryScreen(
                    actor = adminActor,
                    viewModel = vm,
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.workerRows.value.isNotEmpty()
        }

        // Concise metadata caption + CTV name + HRP recruiter rendered on row card (zero stacked filter chip rows on list)
        composeTestRule.onNodeWithText("Lê Thị Nguồn CTV", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("CTV: CTV Ngừng Hoạt Động · NT: Nguyễn HRP · Vào: 15/11/2026", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_source_filter_hrp_ctv").assertDoesNotExist()

        // Source filter chips live inside Bộ lọc NLĐ bottom sheet and dispatch provider_type query params
        composeTestRule.onNodeWithTag("worker_open_filter_sheet_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_filter_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_source_filter_hrp_ctv").performClick()
        composeTestRule.onNodeWithTag("worker_filter_apply_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            queriedPaths.any { it.contains("provider_type=hrp_ctv") }
        }
        composeTestRule.onNodeWithTag("worker_open_filter_sheet_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_source_filter_hrp_direct").performClick()
        composeTestRule.onNodeWithTag("worker_filter_apply_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            queriedPaths.any { it.contains("provider_type=hrp_direct") }
        }

        // Open detail dialog -> shows CTV source, historical CTV name, and HRP recruiter
        composeTestRule.onNodeWithTag("worker_detail_$entryId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.selectedEntryDetail.value != null
        }
        composeTestRule.onNodeWithText("Cộng tác viên").assertIsDisplayed()
        composeTestRule.onNodeWithText("CTV Ngừng Hoạt Động").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đóng").performClick()
        composeTestRule.waitForIdle()

        // Open direct edit on inactive historical CTV via 1-tap edit icon -> shows (Ngừng HĐ), editing unrelated phone omits collaborator_id
        composeTestRule.onNodeWithTag("worker_direct_edit_$entryId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value != null && vm.catalog.value != null
        }
        composeTestRule.onNodeWithTag("direct_edit_collaborator_dropdown").performScrollTo()
        composeTestRule.onNodeWithText("CTV Ngừng Hoạt Động (Ngừng HĐ)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_edit_phone_input").performScrollTo().performTextReplacement("0907776666")
        composeTestRule.onNodeWithTag("direct_edit_save_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            editPatchBodies.size == 1 && vm.directEditTarget.value == null
        }
        assertFalse(editPatchBodies[0].contains("collaborator_id"))

        // Re-open direct edit via 1-tap edit icon & switch source CTV -> HRP trực tiếp -> emits explicit "collaborator_id":null
        composeTestRule.onNodeWithTag("worker_direct_edit_$entryId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.directEditTarget.value != null
        }
        composeTestRule.onNodeWithTag("direct_edit_source_dropdown").performScrollTo().performClick()
        val hrpDirectOptionNodes = composeTestRule.onAllNodesWithText("HRP trực tiếp")
        hrpDirectOptionNodes[hrpDirectOptionNodes.fetchSemanticsNodes().lastIndex].performClick()
        composeTestRule.onNodeWithTag("direct_edit_save_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            editPatchBodies.size == 2 && vm.directEditTarget.value == null
        }
        assertTrue(editPatchBodies[1].contains("\"collaborator_id\":null"))
    }

    private fun createPartnerTestHarness(
        prefix: String,
        dispatcher: Dispatcher
    ): MiniBiViewModel {
        val server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "${prefix}_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "${prefix}_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        return vm
    }

    private fun assertPartnerFixedHeaderDisplayed(
        displayName: String,
        brandBadgeLabel: String
    ) {
        composeTestRule.onNodeWithTag("partner_open_drawer_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_topbar_brand_logo").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("HRPartner"), useUnmergedTree = true)
            .onFirst()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_topbar_brand_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNode(
            hasText(brandBadgeLabel) and hasAnyAncestor(hasTestTag("partner_topbar_brand_badge")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_topbar_user_fullname", useUnmergedTree = true)
            .assertTextEquals(displayName)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_topbar_theme_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_topbar_logout").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cổng Vendor").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cổng Cộng tác viên").assertDoesNotExist()
    }

    private fun assertPartnerFooterTabsDisplayed(expectedTabs: List<PartnerFooterTab>) {
        expectedTabs.forEach { tab ->
            composeTestRule.onNodeWithTag("partner_bottom_nav_${tab.route}").assertIsDisplayed()
            composeTestRule.onNodeWithTag("partner_bottom_nav_label_${tab.route}", useUnmergedTree = true)
                .assertTextEquals(tab.label)
                .assertIsDisplayed()
        }
    }

    @Test
    fun partnerPortalRootScreen_headerDisplaysBrandLogoTitleBadgeAndAccountName() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val vendorId = "99999999-aaaa-4bbb-8ccc-dddddddddddd"
        val vm = createPartnerTestHarness(
            prefix = "partner_vendor_shell",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    recordedPaths.add(path)
                    val body = when {
                        path.startsWith("/api/auth/login") -> """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$vendorId",
                                "display_name": "VD DHR",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "partner_account": {
                                  "partner_kind": "VENDOR",
                                  "partner_code": "dhr.vd",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/recruitment/summary") -> """
                            {
                              "ok": true,
                              "summary": {
                                "vendor_id": "$vendorId",
                                "vendor_name": "VD DHR",
                                "date_from": "2026-11-01",
                                "date_to": "2026-11-30",
                                "project_id": null,
                                "group_by": "month",
                                "total_workers": 5,
                                "on_count": 4,
                                "off_count": 1,
                                "unconfirmed_count": 0,
                                "by_project": [],
                                "by_period": [],
                                "available_projects": []
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/workers") -> """
                            {
                              "ok": true,
                              "workers": {
                                "items": [],
                                "total": 0,
                                "page": 1,
                                "page_size": 20,
                                "available_projects": []
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/finance") -> """
                            {
                              "ok": true,
                              "overview": {
                                "authorization_date": "2026-11-30",
                                "vendor": {
                                  "vendor_id": "$vendorId",
                                  "display_name": "VD DHR"
                                },
                                "filters": {
                                  "project_id": null,
                                  "contract_type": "all"
                                },
                                "summary": {
                                  "payable_minor": "1500000",
                                  "sub_ledger_advance_minor": "0",
                                  "shared_advance_balance_minor": "0",
                                  "shared_advance_movement_count": 0,
                                  "sub_ledger_count": 0,
                                  "has_any_ledger": false
                                },
                                "sub_ledgers": [],
                                "available_projects": []
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/profile") -> """
                            {
                              "ok": true,
                              "profile": {
                                "display_name": "VD DHR",
                                "address": "Hà Nội",
                                "phone": "0901234567",
                                "partner_code": "dhr.vd",
                                "partner_kind": "VENDOR",
                                "version": 1
                              }
                            }
                        """.trimIndent()
                        else -> """{"ok":true}"""
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(body)
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        val vendorActor = AppActor(
            appUserId = vendorId,
            displayName = "VD DHR",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("VENDOR", "dhr.vd", "ACTIVE", false)
        )
        vm.seedLegacyPartnerActorForTest(vendorActor)
        assertEquals("VD DHR", vendorActor.displayName)
        vm.clearBanner()

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = vendorActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI2",
                    onLogout = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerRecruitmentSummary.value != null && !vm.partnerRecruitmentLoading.value
        }
        composeTestRule.waitForIdle()

        val expectedVendorTabs = listOf(
            PartnerFooterTab.OVERVIEW,
            PartnerFooterTab.WORKERS,
            PartnerFooterTab.FINANCE,
            PartnerFooterTab.PUBLIC_JOBS,
            PartnerFooterTab.ACCOUNT
        )
        assertPartnerFooterTabsDisplayed(expectedVendorTabs)

        // Default landing: Tổng quan (OVERVIEW)
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithText("Theo tháng").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tổng NLĐ").assertIsDisplayed()

        // Switch to Nhân sự (WORKERS)
        composeTestRule.onNodeWithTag("partner_bottom_nav_workers").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerWorkersPage.value != null && !vm.partnerWorkersLoading.value
        }
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_workers_search").assertIsDisplayed()

        // Switch to Tài chính (FINANCE)
        composeTestRule.onNodeWithTag("partner_bottom_nav_finance").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceOverview.value != null && !vm.partnerFinanceOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_finance_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ công nợ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_bottom_nav_label_finance", useUnmergedTree = true)
            .assertTextEquals("Tài chính")
            .assertIsDisplayed()

        // Switch to Tin tuyển dụng (PUBLIC_JOBS)
        composeTestRule.onNodeWithTag("partner_bottom_nav_public_jobs").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_public_jobs_placeholder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc đang tuyển công khai").assertIsDisplayed()

        // Switch to Tài khoản (ACCOUNT) hub
        composeTestRule.onNodeWithTag("partner_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_card_profile").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_card_change_password").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_logout_button").performScrollTo().assertIsDisplayed()

        // Navigate into Hồ sơ cá nhân and back -> fixed HRP header stays visible at every step
        composeTestRule.onNodeWithTag("partner_card_profile").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerProfile.value != null && !vm.partnerProfileLoading.value
        }
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_subscreen_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_back_button").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Hồ sơ cá nhân") and hasAnyAncestor(hasTestTag("partner_subscreen_bar")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_profile_display_name").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_back_button").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()

        // Navigate into Đổi mật khẩu and back -> fixed HRP header stays visible at every step
        composeTestRule.onNodeWithTag("partner_card_change_password").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_subscreen_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_back_button").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Đổi mật khẩu") and hasAnyAncestor(hasTestTag("partner_subscreen_bar")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_current_password").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_back_button").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()

        // Verify legacy Partner browsing NEVER hits internal HRP endpoints
        assertTrue(recordedPaths.any { it.startsWith("/api/partner/recruitment/summary") })
        assertTrue(recordedPaths.any { it.startsWith("/api/partner/workers") })
        assertTrue(recordedPaths.any { it.startsWith("/api/partner/finance") })
        assertTrue(recordedPaths.any { it.startsWith("/api/partner/profile") })
        val forbiddenInternalPrefixes = listOf(
            "/api/bulletins",
            "/api/recruitment-posts",
            "/api/direct-entry/session",
            "/api/attendance",
            "/api/work-reports"
        )
        assertTrue(
            "Partner flow must never call internal endpoints, got=$recordedPaths",
            recordedPaths.none { path -> forbiddenInternalPrefixes.any { prefix -> path.startsWith(prefix) } }
        )
    }

    @Test
    fun partnerPortalRootScreen_collaborator_displaysTwoFooterTabsAndAccountDefaultLanding() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val vm = createPartnerTestHarness(
            prefix = "partner_ctv_shell",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    recordedPaths.add(request.path.orEmpty())
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
                }
            }
        )

        val ctvActor = AppActor(
            appUserId = "88888888-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            displayName = "CTV Minh Anh",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount(
                partnerKind = "COLLABORATOR",
                partnerCode = "CTV_009",
                accountState = "ACTIVE",
                mustChangePassword = false
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = ctvActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI",
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Only 2 footer tabs for CTV; vendor-only tabs do not exist
        assertPartnerFooterTabsDisplayed(
            listOf(PartnerFooterTab.PUBLIC_JOBS, PartnerFooterTab.ACCOUNT)
        )
        composeTestRule.onNodeWithTag("partner_bottom_nav_overview").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_bottom_nav_workers").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_bottom_nav_finance").assertDoesNotExist()

        // Default landing is ACCOUNT hub when publicJobsContent is null
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_card_profile").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_card_change_password").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_card_recruitment").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_card_workers").assertDoesNotExist()

        // Switch to Tin tuyển dụng and back -> fixed HRP header stays visible
        composeTestRule.onNodeWithTag("partner_bottom_nav_public_jobs").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_public_jobs_placeholder").assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc đang tuyển công khai").assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()

        val forbiddenPaths = listOf(
            "/api/bulletins",
            "/api/recruitment-posts",
            "/api/direct-entry/session",
            "/api/attendance",
            "/api/work-reports",
            "/api/partner/recruitment",
            "/api/partner/workers",
            "/api/partner/finance"
        )
        assertTrue(
            "CTV flow must never call internal or vendor-only endpoints, got=$recordedPaths",
            recordedPaths.none { path -> forbiddenPaths.any { prefix -> path.startsWith(prefix) } }
        )
    }

    @Test
    fun partnerPortalRootScreen_drawerOpensAndExposesThemePickerBadgeAndLogout() {
        val vm = createPartnerTestHarness(
            prefix = "partner_drawer_shell",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
            }
        )

        val vendorActor = AppActor(
            appUserId = "99999999-aaaa-4bbb-8ccc-dddddddddddd",
            displayName = "VD DHR",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount(
                partnerKind = "VENDOR",
                partnerCode = "dhr.vd",
                accountState = "ACTIVE",
                mustChangePassword = false
            )
        )

        var logoutClicks = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = vendorActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI2",
                    onLogout = { logoutClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_open_drawer_menu_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Cổng thông tin đối tác HRP").assertIsDisplayed()
        composeTestRule.onNodeWithText("CHỦ ĐỀ MÀU SẮC").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_drawer_brand_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNode(
            hasText("BI2") and hasAnyAncestor(hasTestTag("partner_drawer_brand_badge")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_drawer_logout_button").assertIsDisplayed()
        PartnerFooterTab.entries.forEach { tab ->
            composeTestRule.onNodeWithTag("partner_drawer_item_${tab.route}").assertIsDisplayed()
        }
        val drawerPublicJobsTop = composeTestRule.onNodeWithTag("partner_drawer_item_public_jobs")
            .fetchSemanticsNode().boundsInRoot.top
        val drawerOverviewTop = composeTestRule.onNodeWithTag("partner_drawer_item_overview")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Expected Tin tuyển dụng (PUBLIC_JOBS) first in Partner Drawer (publicJobsTop=$drawerPublicJobsTop, overviewTop=$drawerOverviewTop)",
            drawerPublicJobsTop < drawerOverviewTop
        )

        // Selecting a drawer destination switches tab and closes drawer
        composeTestRule.onNodeWithTag("partner_drawer_item_finance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_finance_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ công nợ").assertIsDisplayed()

        // Re-open drawer and invoke logout
        composeTestRule.onNodeWithTag("partner_open_drawer_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_drawer_logout_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, logoutClicks)
    }

    @Test
    fun partnerPortalRootScreen_topBarThemePickerUpdatesThemeAndKeepsDrawerAndAccountLogout() {
        val vm = createPartnerTestHarness(
            prefix = "partner_topbar_theme",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
                }
            }
        )

        val vendorActor = AppActor(
            appUserId = "99999999-aaaa-4bbb-8ccc-dddddddddddd",
            displayName = "VD DHR",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount(
                partnerKind = "VENDOR",
                partnerCode = "dhr.vd",
                accountState = "ACTIVE",
                mustChangePassword = false
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = vendorActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI2",
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Top bar replaces logout with theme picker button
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("partner_theme_picker_menu").assertDoesNotExist()

        // Tap theme picker button -> menu opens with all theme palette options
        val initialThemeId = vm.themeId.value
        val targetTheme = MiniBiThemes.first { it.id != initialThemeId }

        composeTestRule.onNodeWithTag("partner_topbar_theme_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_theme_picker_menu").assertIsDisplayed()
        MiniBiThemes.forEach { palette ->
            composeTestRule.onNodeWithTag("partner_topbar_theme_option_${palette.id}")
                .assertIsDisplayed()
        }

        // Selecting a theme updates viewModel.themeId and dismisses the menu
        composeTestRule.onNodeWithTag("partner_topbar_theme_option_${targetTheme.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.themeId.value == targetTheme.id &&
                composeTestRule.onAllNodes(hasTestTag("partner_theme_picker_menu"))
                    .fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.waitForIdle()
        assertEquals(targetTheme.id, vm.themeId.value)
        composeTestRule.onNodeWithTag("partner_theme_picker_menu").assertDoesNotExist()

        // Account hub logout button still exists
        composeTestRule.onNodeWithTag("partner_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_logout_button").performScrollTo().assertIsDisplayed()

        // Drawer logout button still exists
        composeTestRule.onNodeWithTag("partner_open_drawer_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_drawer_logout_button").assertIsDisplayed()
    }

    private fun samplePublicJobItemJson(
        briefId: String = "11111111-1111-4111-8111-111111111111",
        slugPrefix: String = "cong-ty-tnhh-luxshare-ict",
        customerName: String = "Công ty TNHH Luxshare ICT",
        provinceCode: String = "BG",
        provinceName: String = "Bắc Giang",
        industrialParkCode: String = "BG_QUANG_CHAU",
        industrialParkName: String = "KCN Quang Châu",
        salaryAdvanceAvailable: Boolean = true,
        includeShiftRates: Boolean = true
    ): String {
        val publicSlug = "$slugPrefix-$briefId"
        val advAmount = if (salaryAdvanceAvailable) "\"1000000\"" else "null"
        val advSchedule = if (salaryAdvanceAvailable) "\"Thứ 6 hàng tuần\"" else "null"
        val day8h = if (includeShiftRates) "\"280000\"" else "null"
        val day11h = if (includeShiftRates) "\"410000\"" else "null"
        val night8h = if (includeShiftRates) "\"340000\"" else "null"
        val night11h = if (includeShiftRates) "\"490000\"" else "null"
        val sunDay11h = if (includeShiftRates) "\"580000\"" else "null"
        val sunNight11h = if (includeShiftRates) "\"660000\"" else "null"
        val holDay11h = if (includeShiftRates) "\"850000\"" else "null"
        val holNight11h = if (includeShiftRates) "\"950000\"" else "null"
        return """
            {
              "id": "$briefId",
              "brief_id": "$briefId",
              "public_slug": "$publicSlug",
              "version": 2,
              "published_at": "2026-11-28T08:00:00Z",
              "updated_at": "2026-11-29T10:15:00Z",
              "location": {
                "province_code": "$provinceCode",
                "province_name": "$provinceName",
                "industrial_park_code": "$industrialParkCode",
                "industrial_park_name": "$industrialParkName"
              },
              "general": {
                "customer_name": "$customerName",
                "investment_origin": "Trung Quốc",
                "manufacturing_industry": "Linh kiện điện tử",
                "job_description": "Lắp ráp và kiểm tra ngoại quan linh kiện",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING", "STANDING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca ngày 08:00-20:00, ca đêm 20:00-08:00",
                "labor_types": [
                  {"labor_type_key": "THOI_VU", "display_name": "Thời vụ"}
                ],
                "supply_schedule_text": "Tuyển liên tục",
                "expected_headcount": 100
              },
              "candidate": {
                "age_min": 18,
                "age_max": 40,
                "gender_requirement": "ANY",
                "gender_label": "Nam / Nữ",
                "education_requirement": "SECONDARY",
                "experience_required": false,
                "experience_details": null,
                "accept_former_customer_workers": true,
                "entry_assessment_text": "Test thị lực",
                "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "8500000",
                "base_salary_conditions": "Làm đủ 26 công",
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": null,
                "living_allowance_vnd": "300000",
                "living_allowance_conditions": null,
                "seniority_allowance_vnd": null,
                "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": null,
                "eyesight_allowance_conditions": null,
                "other_allowance_text": null,
                "average_income_min_vnd": "9500000",
                "average_income_max_vnd": "14500000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": $salaryAdvanceAvailable,
                "salary_advance_amount_vnd": $advAmount,
                "salary_advance_schedule": $advSchedule,
                "weekly_salary_available": false,
                "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": $day8h,
                "day_shift_11h_vnd": $day11h,
                "night_shift_8h_vnd": $night8h,
                "night_shift_11h_vnd": $night11h,
                "sunday_day_11h_vnd": $sunDay11h,
                "sunday_night_11h_vnd": $sunNight11h,
                "holiday_day_11h_vnd": $holDay11h,
                "holiday_night_11h_vnd": $holNight11h,
                "ppe_provided": true,
                "ppe_details": "Cấp phát bảo hộ",
                "other_benefits": "Đầy đủ BHXH"
              },
              "documents": {
                "require_original_cccd_and_copy": true,
                "require_certified_resume": false,
                "require_health_certificate_within_6_months": true,
                "require_photo_3x4": true,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": false,
                "other_documents_text": null
              }
            }
        """.trimIndent()
    }

    private fun samplePublicJobsListEnvelopeJson(
        itemsJson: String,
        page: Int = 1,
        pageSize: Int = 12,
        totalCount: Int = 1,
        totalPages: Int = 1,
        totalPublishedCount: Int = 1
    ): String = """
        {
          "schema_version": 1,
          "data": {
            "items": [$itemsJson],
            "pagination": {
              "page": $page,
              "page_size": $pageSize,
              "total_count": $totalCount,
              "total_pages": $totalPages
            },
            "facets": {
              "total_published_count": $totalPublishedCount,
              "provinces": [
                {"province_code": "BG", "display_name": "Bắc Giang", "job_count": $totalPublishedCount}
              ],
              "industrial_parks": [
                {"industrial_park_code": "BG_QUANG_CHAU", "province_code": "BG", "display_name": "KCN Quang Châu", "job_count": $totalPublishedCount}
              ],
              "labor_types": [
                {"labor_type_key": "THOI_VU", "display_name": "Thời vụ", "job_count": $totalPublishedCount}
              ]
            }
          }
        }
    """.trimIndent()

    @Test
    fun partnerPortalRootScreen_collaborator_withPublicJobsContent_landsOnPublicJobsAndKeepsFixedHeader() {
        val partnerRecordedPaths = CopyOnWriteArrayList<String>()
        val publicRecordedPaths = CopyOnWriteArrayList<String>()
        val publicRecordedCookies = CopyOnWriteArrayList<String?>()
        val briefId = "11111111-1111-4111-8111-111111111111"
        val slug = "cong-ty-tnhh-luxshare-ict-$briefId"

        val publicServer = MockWebServer()
        publicServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                publicRecordedPaths.add(request.path.orEmpty())
                publicRecordedCookies.add(request.getHeader("Cookie"))
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(samplePublicJobsListEnvelopeJson(samplePublicJobItemJson(briefId = briefId)))
            }
        }
        publicServer.start()
        registerCleanup { runCatching { publicServer.shutdown() } }
        val publicJobsService = PublicJobsPortalService(baseUrl = publicServer.url("/").toString().trimEnd('/'))

        val ctvId = "88888888-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val vm = createPartnerTestHarness(
            prefix = "partner_ctv_public_jobs",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    partnerRecordedPaths.add(path)
                    val body = when {
                        path.startsWith("/api/auth/login") -> """
                        {
                          "ok": true,
                          "actor": {
                            "app_user_id": "$ctvId",
                            "display_name": "CTV Minh Anh",
                            "capabilities": [],
                            "scopes": [],
                            "self_recruiter_suggestion": null,
                            "partner_account": {
                              "partner_kind": "COLLABORATOR",
                              "partner_code": "CTV_009",
                              "account_state": "ACTIVE",
                              "must_change_password": false
                            }
                          }
                        }
                        """.trimIndent()
                        path.startsWith("/api/partner/profile") -> """
                        {
                          "ok": true,
                          "profile": {
                            "display_name": "CTV Minh Anh",
                            "address": "Phú Thọ",
                            "phone": "0964984866",
                            "partner_code": "CTV_009",
                            "partner_kind": "COLLABORATOR",
                            "version": 1
                          }
                        }
                        """.trimIndent()
                        else -> """{"ok":true}"""
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(body)
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        val ctvActor = AppActor(
            appUserId = ctvId,
            displayName = "CTV Minh Anh",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("COLLABORATOR", "CTV_009", "ACTIVE", false)
        )
        vm.seedLegacyPartnerActorForTest(ctvActor)
        vm.clearBanner()

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = ctvActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI",
                    publicJobsContent = { PublicJobsPortalContent(service = publicJobsService) },
                    onLogout = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Only 2 footer tabs for CTV; vendor-only tabs do not exist
        assertPartnerFooterTabsDisplayed(
            listOf(PartnerFooterTab.PUBLIC_JOBS, PartnerFooterTab.ACCOUNT)
        )
        composeTestRule.onNodeWithTag("partner_bottom_nav_overview").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_bottom_nav_workers").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_bottom_nav_finance").assertDoesNotExist()

        // Default landing is PUBLIC_JOBS when publicJobsContent is provided
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("public_jobs_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_count_badge").assertTextEquals("1 việc làm")
        composeTestRule.onNodeWithTag("public_job_card_$slug").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_account_hub").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_public_jobs_placeholder").assertDoesNotExist()

        // Switch to Tài khoản + sub-screens keeping HRP Header fixed
        composeTestRule.onNodeWithTag("partner_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_card_profile").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerProfile.value != null && !vm.partnerProfileLoading.value
        }
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_subscreen_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_profile_display_name").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_back_button").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_account_hub").assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_card_change_password").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("partner_subscreen_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_current_password").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_bottom_nav_public_jobs").performClick()
        composeTestRule.waitForIdle()
        assertPartnerFixedHeaderDisplayed(displayName = "CTV Minh Anh", brandBadgeLabel = "BI")
        composeTestRule.onNodeWithTag("public_jobs_screen").assertIsDisplayed()

        assertTrue(publicRecordedPaths.any { it.startsWith("/api/public/jobs") })
        assertTrue(publicRecordedCookies.all { it == null })
        val forbiddenPaths = listOf(
            "/api/bulletins",
            "/api/recruitment-posts",
            "/api/direct-entry/session",
            "/api/attendance",
            "/api/work-reports",
            "/api/partner/recruitment",
            "/api/partner/workers",
            "/api/partner/finance"
        )
        assertTrue(
            "CTV flow must never call internal or vendor-only endpoints, got=$partnerRecordedPaths",
            partnerRecordedPaths.none { path -> forbiddenPaths.any { prefix -> path.startsWith(prefix) } }
        )
    }

    @Test
    fun partnerPortalRootScreen_vendor_withPublicJobsContent_landsOnOverviewAndSwitchesToLivePublicJobs() {
        val partnerRecordedPaths = CopyOnWriteArrayList<String>()
        val publicRecordedPaths = CopyOnWriteArrayList<String>()
        val publicRecordedCookies = CopyOnWriteArrayList<String?>()
        val vendorId = "99999999-aaaa-4bbb-8ccc-dddddddddddd"
        val briefId = "22222222-2222-4222-8222-222222222222"
        val slug = "foxconn-quang-chau-$briefId"

        val publicServer = MockWebServer()
        publicServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                publicRecordedPaths.add(request.path.orEmpty())
                publicRecordedCookies.add(request.getHeader("Cookie"))
                return MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        samplePublicJobsListEnvelopeJson(
                            samplePublicJobItemJson(
                                briefId = briefId,
                                slugPrefix = "foxconn-quang-chau",
                                customerName = "Foxconn Bắc Giang"
                            )
                        )
                    )
            }
        }
        publicServer.start()
        registerCleanup { runCatching { publicServer.shutdown() } }
        val publicJobsService = PublicJobsPortalService(baseUrl = publicServer.url("/").toString().trimEnd('/'))

        val vm = createPartnerTestHarness(
            prefix = "partner_vendor_live_public_jobs",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    partnerRecordedPaths.add(path)
                    val body = when {
                        path.startsWith("/api/auth/login") -> """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$vendorId",
                                "display_name": "VD DHR",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "partner_account": {
                                  "partner_kind": "VENDOR",
                                  "partner_code": "dhr.vd",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/recruitment/summary") -> """
                            {
                              "ok": true,
                              "summary": {
                                "vendor_id": "$vendorId",
                                "vendor_name": "VD DHR",
                                "date_from": "2026-11-01",
                                "date_to": "2026-11-30",
                                "project_id": null,
                                "group_by": "month",
                                "total_workers": 5,
                                "on_count": 4,
                                "off_count": 1,
                                "unconfirmed_count": 0,
                                "by_project": [],
                                "by_period": [],
                                "available_projects": []
                              }
                            }
                        """.trimIndent()
                        else -> """{"ok":true}"""
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(body)
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        val vendorActor = AppActor(
            appUserId = vendorId,
            displayName = "VD DHR",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("VENDOR", "dhr.vd", "ACTIVE", false)
        )
        vm.seedLegacyPartnerActorForTest(vendorActor)
        vm.clearBanner()

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = vendorActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI2",
                    publicJobsContent = { PublicJobsPortalContent(service = publicJobsService) },
                    onLogout = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerRecruitmentSummary.value != null && !vm.partnerRecruitmentLoading.value
        }
        composeTestRule.waitForIdle()

        // Vendor lands on OVERVIEW
        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithText("Theo tháng").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_screen").assertDoesNotExist()

        // Switch to Tin tuyển dụng -> renders live public_jobs_screen without calling internal /api/recruitment-posts*
        composeTestRule.onNodeWithTag("partner_bottom_nav_public_jobs").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        assertPartnerFixedHeaderDisplayed(displayName = "VD DHR", brandBadgeLabel = "BI2")
        composeTestRule.onNodeWithTag("public_jobs_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_count_badge").assertTextEquals("1 việc làm")
        composeTestRule.onNodeWithTag("public_job_card_$slug").assertIsDisplayed()
        composeTestRule.onNodeWithText("Foxconn Bắc Giang").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_public_jobs_placeholder").assertDoesNotExist()

        assertTrue(publicRecordedPaths.any { it.startsWith("/api/public/jobs") })
        assertTrue(publicRecordedCookies.all { it == null })
        assertTrue(
            "Vendor public jobs tab must never call internal /api/recruitment-posts*, got=$partnerRecordedPaths",
            partnerRecordedPaths.none { it.startsWith("/api/recruitment-posts") }
        )
    }

    @Test
    fun miniBiAppRoot_unauthenticated_launchesLoginScreenDirectlyWithHrpAndPartnerOnly() {
        val internalRecordedPaths = CopyOnWriteArrayList<String>()
        val loginPayloads = CopyOnWriteArrayList<String>()
        val publicRecordedPaths = CopyOnWriteArrayList<String>()

        val internalServer = MockWebServer()
        internalServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                internalRecordedPaths.add(path)
                if (request.method == "POST" && path == "/api/auth/login") {
                    loginPayloads.add(request.body.readUtf8())
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-aaaa-4bbb-8ccc-dddddddddddd",
                                "display_name": "Nhân viên HRP",
                                "capabilities": ["entry_read"],
                                "scopes": [],
                                "self_recruiter_suggestion": null
                              }
                            }
                            """.trimIndent()
                        )
                }
                if (path.startsWith("/api/direct-entry/session")) {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "11111111-aaaa-4bbb-8ccc-dddddddddddd",
                                "display_name": "Nhân viên HRP",
                                "capabilities": ["entry_read"],
                                "scopes": [],
                                "allowed_worker_tabs": []
                              }
                            }
                            """.trimIndent()
                        )
                }
                if (path == "/api/auth/session") {
                    return MockResponse()
                        .setResponseCode(401)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
                }
                if (path.startsWith("/api/")) {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{"unread_count":0,"items":[]}}""")
                }
                if (request.method == "POST" && path == "/api/auth/logout") {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
                }
                if (path.startsWith("/api/partner/recruitment/summary")) {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "summary": {
                                "vendor_id": "99999999-aaaa-4bbb-8ccc-dddddddddddd",
                                "vendor_name": "VD DHR",
                                "date_from": "2026-11-01",
                                "date_to": "2026-11-30",
                                "project_id": null,
                                "group_by": "month",
                                "total_workers": 0,
                                "on_count": 0,
                                "off_count": 0,
                                "unconfirmed_count": 0,
                                "by_project": [],
                                "by_period": [],
                                "available_projects": []
                              }
                            }
                            """.trimIndent()
                        )
                }
                return MockResponse()
                    .setResponseCode(401)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
            }
        }
        internalServer.start()

        val publicServer = MockWebServer()
        publicServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                publicRecordedPaths.add(request.path.orEmpty())
                return MockResponse().setResponseCode(200).setBody(samplePublicJobsListEnvelopeJson(samplePublicJobItemJson()))
            }
        }
        publicServer.start()
        registerCleanup { runCatching { publicServer.shutdown() } }

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "prelogin_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "prelogin_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = internalServer.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, internalServer, cookieFile, prefsFile)

        val publicJobsService = PublicJobsPortalService(baseUrl = publicServer.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(
                    viewModel = vm,
                    publicJobsService = publicJobsService
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value &&
                composeTestRule.onAllNodes(hasTestTag("login_submit_button"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Launches straight to HRP-only LoginScreen (no Partner portal toggle, no pre-login public jobs portal)
        composeTestRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_account_type_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_type_HRP").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_type_PARTNER").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_type_WORKER").assertDoesNotExist()
        composeTestRule.onNodeWithText("Vendor / CTV").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mã Vendor / CTV").assertDoesNotExist()
        composeTestRule.onNodeWithText("Đối tác", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("NLĐ").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_jobs_screen").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prelogin_bottom_nav_jobs").assertDoesNotExist()
        assertTrue(publicRecordedPaths.isEmpty())

        // Submits HRP credentials without login_mode = "partner" and lands on Công & Phép (ATTENDANCE)
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("nv.hrp@hrpartner.vn")
        composeTestRule.onNodeWithTag("login_password_input").performTextReplacement("Secret#123")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value != null
        }
        composeTestRule.waitForIdle()

        assertEquals(1, loginPayloads.size)
        val loginBody = JSONObject(loginPayloads.single())
        assertEquals("nv.hrp@hrpartner.vn", loginBody.getString("email"))
        assertEquals("HRP LoginScreen must explicitly send login_mode=hrp (PR #99 T1.1)", "hrp", loginBody.getString("login_mode"))
        assertTrue(internalRecordedPaths.any { it == "/api/auth/login" })
        assertEquals(com.example.ui.MainDestination.ATTENDANCE, vm.currentDestination.value)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun vendorFirstLogin_autoLoadsUnfilteredOverviewAndFitsThreePeriodChipsWithoutClipping() {
        val internalRecordedPaths = CopyOnWriteArrayList<String>()
        val vendorId = "99999999-aaaa-4bbb-8ccc-dddddddddddd"

        val internalServer = MockWebServer()
        internalServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                internalRecordedPaths.add(path)
                if (request.method == "POST" && path == "/api/auth/login") {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$vendorId",
                                "display_name": "VD DHR",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "partner_account": {
                                  "partner_kind": "VENDOR",
                                  "partner_code": "dhr.vd",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                            """.trimIndent()
                        )
                }
                if (request.method == "POST" && path == "/api/auth/logout") {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
                }
                if (path.startsWith("/api/partner/recruitment/summary")) {
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "summary": {
                                "vendor_id": "$vendorId",
                                "vendor_name": "VD DHR",
                                "date_from": null,
                                "date_to": null,
                                "project_id": null,
                                "group_by": "month",
                                "total_workers": 148,
                                "on_count": 84,
                                "off_count": 64,
                                "unconfirmed_count": 0,
                                "by_project": [
                                  {
                                    "project_id": "PRJ_TAL",
                                    "project_name": "TAL Việt Nam",
                                    "total_workers": 148,
                                    "on_count": 84,
                                    "off_count": 64,
                                    "unconfirmed_count": 0
                                  }
                                ],
                                "by_period": [
                                  {
                                    "period_key": "2026-11",
                                    "total_workers": 148,
                                    "on_count": 84,
                                    "off_count": 64,
                                    "unconfirmed_count": 0
                                  }
                                ],
                                "available_projects": [
                                  {
                                    "project_id": "PRJ_TAL",
                                    "project_name": "TAL Việt Nam",
                                    "worker_count": 148
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                }
                return MockResponse()
                    .setResponseCode(401)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
            }
        }
        internalServer.start()

        val publicServer = MockWebServer()
        publicServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(samplePublicJobsListEnvelopeJson(samplePublicJobItemJson()))
        }
        publicServer.start()
        registerCleanup { runCatching { publicServer.shutdown() } }

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "vendor_first_login_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "vendor_first_login_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = internalServer.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, internalServer, cookieFile, prefsFile)

        val publicJobsService = PublicJobsPortalService(baseUrl = publicServer.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            MyApplicationTheme {
                MiniBiAppRoot(
                    viewModel = vm,
                    publicJobsService = publicJobsService
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value &&
                composeTestRule.onAllNodes(hasTestTag("login_submit_button"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // PR #99 T1.1: Partner portal is closed on mobile — MiniBiAppRoot MUST fail closed on actor.isPartner,
        // never route to PartnerPortalRootScreen, purge session via /api/auth/logout, and surface HRP-only error.
        composeTestRule.onNodeWithTag("login_type_PARTNER").assertDoesNotExist()
        composeTestRule.runOnIdle {
            vm.login("dhr.vd", "Secret#123", rememberAccount = false, loginMode = "partner")
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.loginError.value != null
        }
        composeTestRule.waitForIdle()

        assertNull("Partner actor must NEVER stay authenticated in MiniBiAppRoot", vm.currentActor.value)
        assertTrue(
            "Expected fail-closed HRP-only error message, got=${vm.loginError.value}",
            vm.loginError.value.orEmpty().contains("HRP", ignoreCase = true)
        )
        assertTrue(
            "Expected best-effort /api/auth/logout on fail-closed partner login, got=$internalRecordedPaths",
            internalRecordedPaths.any { it == "/api/auth/logout" }
        )
        assertFalse(
            "Fail-closed partner login must NEVER fetch /api/partner/recruitment/summary, got=$internalRecordedPaths",
            internalRecordedPaths.any { it.startsWith("/api/partner/recruitment/summary") }
        )
        composeTestRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_bottom_nav_overview").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun publicJobDetailDialog_isReadOnlyWithinBoundedHeightAndRendersStructuredHierarchyWithoutNullShiftRateClutter() {
        val briefId = "55555555-5555-4555-8555-555555555555"
        val slugPrefix = "cong-ty-tnhh-tal-viet-nam"
        val slug = "$slugPrefix-$briefId"
        val talJobJson = samplePublicJobItemJson(
            briefId = briefId,
            slugPrefix = slugPrefix,
            customerName = "Công ty TNHH TAL Việt Nam",
            provinceCode = "VP",
            provinceName = "Vĩnh Phúc",
            industrialParkCode = "VP_BA_THIEN_2",
            industrialParkName = "KCN Bá Thiện 2",
            salaryAdvanceAvailable = true,
            includeShiftRates = false
        ).dropLast(1) + """, "contact_phone": "0988 123 456", "contact_name": "Nguyễn Văn A", "contact_role": "PROJECT_MANAGER" }"""
        val detailEnvelopeJson = """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$slug",
                "item": $talJobJson,
                "related_items": []
              }
            }
        """.trimIndent()

        val recordedPaths = CopyOnWriteArrayList<String>()
        val publicServer = MockWebServer()
        publicServer.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add(path)
                return when {
                    request.method == "GET" && path.startsWith("/api/public/jobs/$slug") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(detailEnvelopeJson)
                    request.method == "GET" && path.startsWith("/api/public/jobs") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(samplePublicJobsListEnvelopeJson(talJobJson))
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        publicServer.start()
        registerCleanup { runCatching { publicServer.shutdown() } }

        val publicJobsService = PublicJobsPortalService(baseUrl = publicServer.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            MyApplicationTheme {
                PublicJobsPortalContent(service = publicJobsService)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Read-only card: Quick Apply controls do NOT exist, only "Xem chi tiết" button is displayed
        composeTestRule.onNodeWithText("Ứng tuyển ngay").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ứng tuyển nhanh").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_job_quick_apply_$slug").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_job_detail_apply_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_job_detail_btn_$slug")
            .assertIsDisplayed()
            .assertTextEquals("Xem chi tiết")
        composeTestRule.onNodeWithText("QLDA · Nguyễn Văn A").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_contact_phone_$slug")
            .assertIsDisplayed()
            .assertTextContains("0988 123 456")
            .performClick()
        val cardDialIntent = org.robolectric.Shadows
            .shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .nextStartedActivity
        assertEquals(android.content.Intent.ACTION_DIAL, cardDialIntent?.action)
        assertEquals("tel:0988123456", cardDialIntent?.dataString)

        // Tap "Xem chi tiết" to open PublicJobDetailDialog
        composeTestRule.onNodeWithTag("public_job_detail_btn_$slug").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_detail_dialog"))
                .fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("public_job_detail_loading"))
                    .fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodes(hasText("1. Thông tin chung"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected GET /api/public/jobs/$slug?include_contact=true request, got=$recordedPaths",
            recordedPaths.any { it == "/api/public/jobs/$slug?include_contact=true" }
        )
        assertTrue(
            "Expected list request with include_contact=true, got=$recordedPaths",
            recordedPaths.any { it.startsWith("/api/public/jobs?") && it.contains("include_contact=true") }
        )

        // Read-only dialog: no quick-apply CTA exists
        composeTestRule.onNodeWithText("Ứng tuyển ngay").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ứng tuyển nhanh").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_job_quick_apply_$slug").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_job_detail_apply_button").assertDoesNotExist()

        // Dialog height stays cleanly bounded (<= 80% of viewport height) with bottom inside viewport
        val dialogBounds = composeTestRule.onNodeWithTag("public_job_detail_dialog")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val viewportHeightPx = with(composeTestRule.density) { 800.dp.toPx() }
        val maxBoundedHeightPx = viewportHeightPx * 0.80f

        assertTrue(
            "Expected positive dialog height, actual=${dialogBounds.height}",
            dialogBounds.height > 0f
        )
        assertTrue(
            "Expected dialog height (${dialogBounds.height}) <= 80% of viewport ($maxBoundedHeightPx)",
            dialogBounds.height <= maxBoundedHeightPx + 1f
        )
        assertTrue(
            "Expected dialog top (${dialogBounds.top}) >= 0",
            dialogBounds.top >= -1f
        )
        assertTrue(
            "Expected dialog bottom (${dialogBounds.bottom}) <= viewport height ($viewportHeightPx)",
            dialogBounds.bottom <= viewportHeightPx + 1f
        )

        // Hero KPI tile displays concise label "Thu nhập" and contact phone pill dials tel:
        composeTestRule.onNodeWithText("Thu nhập").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_detail_contact_phone")
            .assertIsDisplayed()
            .assertTextContains("0988 123 456")
            .performClick()
        val detailDialIntent = org.robolectric.Shadows
            .shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .nextStartedActivity
        assertEquals(android.content.Intent.ACTION_DIAL, detailDialIntent?.action)
        assertEquals("tel:0988123456", detailDialIntent?.dataString)

        // Hierarchical 4-section layout and 4 compensation sub-groups render cleanly
        composeTestRule.onNodeWithText("1. Thông tin chung").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Yêu cầu ứng viên").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Lương, thưởng và phúc lợi").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Lương & Thu nhập chính").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Thưởng & Phụ cấp").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Chính sách trả lương & Ứng lương").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Đơn giá ca làm & Bảo hộ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Chưa cung cấp đơn giá chi tiết theo ca.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("4. Hồ sơ ứng viên cần chuẩn bị").performScrollTo().assertIsDisplayed()

        // Null shift rates must NOT render 8 empty shift-rate clutter rows
        listOf(
            "Ca ngày 8h",
            "Ca ngày 11h",
            "Ca đêm 8h",
            "Ca đêm 11h",
            "Chủ nhật ngày 11h",
            "Chủ nhật đêm 11h",
            "Ngày lễ ngày 11h",
            "Ngày lễ đêm 11h"
        ).forEach { shiftLabel ->
            composeTestRule.onNodeWithText(shiftLabel).assertDoesNotExist()
        }

        // Quick-apply CTA remains absent even after scrolling down to Section 4
        composeTestRule.onNodeWithTag("public_job_detail_apply_button").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun loginScreen_savesAndFiltersAccountsSeparatelyForHrpAndPartner() {
        val savedAccounts = listOf(
            SavedLoginAccount(
                identifier = "nv.hrp@hrpartner.vn",
                password = "HrpPass#1",
                displayName = "HRP Mới",
                savedAtMillis = 4_000L,
                accountType = SavedLoginAccount.ACCOUNT_TYPE_HRP
            ),
            SavedLoginAccount(
                identifier = "dhr.vd",
                password = "PartnerPass#1",
                displayName = "VD DHR",
                savedAtMillis = 3_000L,
                accountType = SavedLoginAccount.ACCOUNT_TYPE_PARTNER
            ),
            SavedLoginAccount(
                identifier = "ql.hrp@hrpartner.vn",
                password = "HrpPass#2",
                displayName = "HRP Cũ",
                savedAtMillis = 2_000L,
                accountType = SavedLoginAccount.ACCOUNT_TYPE_HRP
            ),
            SavedLoginAccount(
                identifier = "ctv.an",
                password = "PartnerPass#2",
                displayName = "CTV An",
                savedAtMillis = 1_000L,
                accountType = SavedLoginAccount.ACCOUNT_TYPE_PARTNER
            )
        )
        val removedForType = mutableListOf<Pair<String, LoginAccountType>>()

        composeTestRule.setContent {
            MyApplicationTheme {
                LoginScreen(
                    busy = false,
                    error = null,
                    savedAccounts = savedAccounts,
                    onRemoveSavedAccountForType = { id, type ->
                        removedForType.add(id to type)
                    },
                    onLoginSubmit = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. LoginScreen is strictly HRP-only: Partner toggle hidden, legacy Partner saved accounts hidden
        composeTestRule.onNodeWithTag("login_account_type_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_type_PARTNER").assertDoesNotExist()
        composeTestRule.onNodeWithText("Vendor / CTV").assertDoesNotExist()
        composeTestRule.onNodeWithTag("saved_account_chip_nv.hrp@hrpartner.vn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_account_chip_ql.hrp@hrpartner.vn")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("saved_account_chip_dhr.vd").assertDoesNotExist()
        composeTestRule.onNodeWithTag("saved_account_chip_ctv.an").assertDoesNotExist()
        composeTestRule.onNodeWithTag("login_identifier_input")
            .assertTextContains("nv.hrp@hrpartner.vn")

        // 2. Tap remove on an HRP saved chip -> triggers onRemoveSavedAccountForType(id, LoginAccountType.HRP)
        composeTestRule.onNodeWithTag("remove_saved_account_ql.hrp@hrpartner.vn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("ql.hrp@hrpartner.vn" to LoginAccountType.HRP), removedForType)
    }

    @Test
    fun partnerFinanceScreen_lazyLoadsThreeSubTabsSeparateKpisInactiveProjectReversalFilterResetAndLegacyMonthly() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val vendorId = "99999999-aaaa-4bbb-8ccc-dddddddddddd"
        val expectedMonth = PartnerFinanceContract.currentVietnamYearMonth()

        val vm = createPartnerTestHarness(
            prefix = "partner_finance_flow",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    recordedPaths.add(path)
                    val body = when {
                        path.startsWith("/api/auth/login") -> """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$vendorId",
                                "display_name": "VD DHR",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "partner_account": {
                                  "partner_kind": "VENDOR",
                                  "partner_code": "dhr.vd",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                        """.trimIndent()
                        path.startsWith("/api/partner/finance/transactions") -> {
                            val reqUrl = request.requestUrl!!
                            val pageParam = reqUrl.queryParameter("page")?.toIntOrNull() ?: 1
                            val contractParam = reqUrl.queryParameter("contract_type") ?: "all"
                            """
                                {
                                  "ok": true,
                                  "transactions": {
                                    "filters": {
                                      "project_id": null,
                                      "contract_type": "$contractParam",
                                      "month": null,
                                      "category": "all"
                                    },
                                    "pagination": {
                                      "page": $pageParam,
                                      "page_size": 25,
                                      "total_count": 30,
                                      "total_pages": 2
                                    },
                                    "items": [
                                      {
                                        "transaction_id": "tx-rev-1",
                                        "source_kind": "SUB_LEDGER",
                                        "ledger_scope": "PROJECT_ACCOUNTANT",
                                        "effective_date": "2026-11-18",
                                        "document_no": "PD-2026-0002",
                                        "project_id": "PRJ_ACTIVE",
                                        "project_display_name": "Dự án Đang chạy",
                                        "contract_type": "OFFICIAL",
                                        "transaction_type": "REVERSAL",
                                        "transaction_category": "REVERSAL",
                                        "amount_minor": "3000000",
                                        "balance_delta_minor": "-3000000",
                                        "balance_after_minor": "99999999999999999999",
                                        "is_reversed": true,
                                        "reversed_document_no": "PC-2026-0001",
                                        "created_at": "2026-11-18T08:00:00Z"
                                      }
                                    ]
                                  }
                                }
                            """.trimIndent()
                        }
                        path.startsWith("/api/partner/finance/monthly") -> {
                            val reqMonth = request.requestUrl?.queryParameter("month") ?: expectedMonth
                            """
                                {
                                  "ok": true,
                                  "report": {
                                    "authorization_date": "2026-11-30",
                                    "vendor": {
                                      "vendor_id": "$vendorId",
                                      "display_name": "VD DHR"
                                    },
                                    "filters": {
                                      "month": "$reqMonth",
                                      "project_id": null,
                                      "contract_type": "all"
                                    },
                                    "totals": {
                                      "sub_ledger_count": 1,
                                      "balance_before_month_payable_minor": "5000000",
                                      "balance_before_month_advance_minor": "0",
                                      "opening_payable_in_month_minor": "0",
                                      "opening_advance_in_month_minor": "0",
                                      "opening_payable_minor": "5000000",
                                      "opening_advance_minor": "0",
                                      "obligations_in_month_minor": "2000000",
                                      "paid_in_month_minor": "1000000",
                                      "advanced_in_month_minor": "500000",
                                      "advance_offset_in_month_minor": "250000",
                                      "paid_and_advanced_in_month_minor": "1500000",
                                      "closing_payable_minor": "5500000",
                                      "closing_advance_minor": "0"
                                    },
                                    "rows": [
                                      {
                                        "book_key": "proj:PRJ_OLD:OFFICIAL",
                                        "project_id": "PRJ_OLD",
                                        "project_display_name": "Dự án Cũ",
                                        "project_active": false,
                                        "contract_type": "OFFICIAL",
                                        "balance_before_month_minor": "5000000",
                                        "opening_payable_in_month_minor": "0",
                                        "opening_advance_in_month_minor": "0",
                                        "opening_payable_minor": "5000000",
                                        "opening_advance_minor": "0",
                                        "obligations_in_month_minor": "2000000",
                                        "paid_in_month_minor": "1000000",
                                        "advanced_in_month_minor": "500000",
                                        "advance_offset_in_month_minor": "250000",
                                        "paid_and_advanced_in_month_minor": "1500000",
                                        "net_change_in_month_minor": "500000",
                                        "closing_balance_minor": "5500000",
                                        "closing_direction": "PAYABLE",
                                        "closing_payable_minor": "5500000",
                                        "closing_advance_minor": "0",
                                        "current_balance_minor": "5500000",
                                        "in_month_entry_count": 3,
                                        "total_entry_count": 9
                                      }
                                    ],
                                    "legacy_rows": [
                                      {
                                        "balance_before_month_minor": "-1200000",
                                        "obligations_in_month_minor": "200000",
                                        "paid_and_advanced_in_month_minor": "0",
                                        "closing_balance_minor": "-1000000",
                                        "closing_direction": "ADVANCE",
                                        "in_month_entry_count": 1
                                      }
                                    ]
                                  }
                                }
                            """.trimIndent()
                        }
                        path.startsWith("/api/partner/finance") -> """
                            {
                              "ok": true,
                              "overview": {
                                "authorization_date": "2026-11-30",
                                "vendor": {
                                  "vendor_id": "$vendorId",
                                  "display_name": "VD DHR"
                                },
                                "filters": {
                                  "project_id": null,
                                  "contract_type": "all"
                                },
                                "summary": {
                                  "payable_minor": "99999999999999999999",
                                  "sub_ledger_advance_minor": "2500000",
                                  "shared_advance_balance_minor": "1250000",
                                  "shared_advance_movement_count": 3,
                                  "sub_ledger_count": 1,
                                  "has_any_ledger": true
                                },
                                "sub_ledgers": [
                                  {
                                    "book_key": "proj:PRJ_OLD:OFFICIAL",
                                    "ledger_scope": "PROJECT_ACCOUNTANT",
                                    "project_id": "PRJ_OLD",
                                    "project_display_name": "Dự án Cũ",
                                    "project_active": false,
                                    "contract_type": "OFFICIAL",
                                    "current_balance_minor": "99999999999999999999",
                                    "balance_direction": "PAYABLE",
                                    "payable_minor": "99999999999999999999",
                                    "advance_minor": "0",
                                    "entry_count": 10,
                                    "has_opening_entry": true,
                                    "latest_effective_date": "2026-11-29"
                                  }
                                ],
                                "available_projects": [
                                  {
                                    "project_id": "PRJ_ACTIVE",
                                    "display_name": "Dự án Đang chạy",
                                    "active": true
                                  },
                                  {
                                    "project_id": "PRJ_OLD",
                                    "display_name": "Dự án Cũ",
                                    "active": false
                                  }
                                ]
                              }
                            }
                        """.trimIndent()
                        else -> """{"ok":true}"""
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(body)
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        vm.seedLegacyPartnerActorForTest(
            AppActor(
                appUserId = vendorId,
                displayName = "VD DHR",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null,
                partnerAccount = PartnerAccount("VENDOR", "dhr.vd", "ACTIVE", false)
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerFinanceScreen(viewModel = vm)
            }
        }

        // 1. Overview sub-tab lazy-loads ONLY /api/partner/finance (0 calls to /transactions or /monthly)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceOverview.value != null && !vm.partnerFinanceOverviewLoading.value
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected initial /api/partner/finance overview request, got=$recordedPaths",
            recordedPaths.any {
                it.startsWith("/api/partner/finance") &&
                    !it.startsWith("/api/partner/finance/transactions") &&
                    !it.startsWith("/api/partner/finance/monthly")
            }
        )
        assertEquals(0, recordedPaths.count { it.startsWith("/api/partner/finance/transactions") })
        assertEquals(0, recordedPaths.count { it.startsWith("/api/partner/finance/monthly") })

        // Verify 3 strictly separate KPI cards including >Int64 payable_minor
        composeTestRule.onNodeWithTag("partner_finance_kpi_payable").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("99.999.999.999.999.999.999 ₫") and hasAnyAncestor(hasTestTag("partner_finance_kpi_payable")),
            useUnmergedTree = true
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_finance_kpi_sub_advance").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("2.500.000 ₫") and hasAnyAncestor(hasTestTag("partner_finance_kpi_sub_advance")),
            useUnmergedTree = true
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("partner_finance_kpi_shared_advance").assertIsDisplayed()
        composeTestRule.onNode(
            hasText("1.250.000 ₫") and hasAnyAncestor(hasTestTag("partner_finance_kpi_shared_advance")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("3 giao dịch") and hasAnyAncestor(hasTestTag("partner_finance_kpi_shared_advance")),
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Verify inactive project badge renders "(Ngừng hoạt động)"
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("(Ngừng hoạt động)"))
        composeTestRule.onNodeWithText("(Ngừng hoạt động)").assertIsDisplayed()

        // 2. Switch to Transactions sub-tab -> lazy-loads /api/partner/finance/transactions (still 0 /monthly calls)
        composeTestRule.onNodeWithTag("partner_finance_tab_transactions").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceTransactions.value != null && !vm.partnerFinanceTransactionsLoading.value
        }
        composeTestRule.waitForIdle()

        assertTrue(recordedPaths.any { it.startsWith("/api/partner/finance/transactions") })
        assertEquals(0, recordedPaths.count { it.startsWith("/api/partner/finance/monthly") })

        // Verify reversal badges + reversed_document_no render prominently
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_tx_card_tx-rev-1"))
        composeTestRule.onNodeWithTag("partner_finance_tx_card_tx-rev-1").assertIsDisplayed()
        composeTestRule.onAllNodes(
            hasText("Phiếu đảo") and hasAnyAncestor(hasTestTag("partner_finance_tx_card_tx-rev-1")),
            useUnmergedTree = true
        ).onFirst().assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Đã đảo") and hasAnyAncestor(hasTestTag("partner_finance_tx_card_tx-rev-1")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Liên quan phiếu: PC-2026-0001") and hasAnyAncestor(hasTestTag("partner_finance_tx_card_tx-rev-1")),
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Paging to page 2 -> then changing filter resets page=1
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_tx_next_page"))
        composeTestRule.onNodeWithTag("partner_finance_tx_next_page").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceTransactions.value?.pagination?.page == 2 && !vm.partnerFinanceTransactionsLoading.value
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected page=2 transactions request, got=$recordedPaths",
            recordedPaths.any { it.startsWith("/api/partner/finance/transactions") && it.contains("page=2") }
        )

        val txRequestsBeforeFilter = recordedPaths.count { it.startsWith("/api/partner/finance/transactions") }
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_tx_contract_filter"))
        composeTestRule.onNodeWithTag("partner_finance_tx_contract_filter").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Thời vụ").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            recordedPaths.count { it.startsWith("/api/partner/finance/transactions") } > txRequestsBeforeFilter &&
                !vm.partnerFinanceTransactionsLoading.value &&
                vm.partnerFinanceTransactions.value?.pagination?.page == 1
        }
        composeTestRule.waitForIdle()
        val lastTxRequest = recordedPaths.last { it.startsWith("/api/partner/finance/transactions") }
        assertTrue("Expected filter change to include contract_type=SEASONAL, got=$lastTxRequest", lastTxRequest.contains("contract_type=SEASONAL"))
        assertTrue("Expected filter change to reset page=1, got=$lastTxRequest", lastTxRequest.contains("page=1"))

        // 3. Switch to Monthly sub-tab -> loads default HCM YYYY-MM, totals, and legacy_rows section
        composeTestRule.onNodeWithTag("partner_finance_tab_monthly").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceMonthly.value != null && !vm.partnerFinanceMonthlyLoading.value
        }
        composeTestRule.waitForIdle()

        val monthlyReq = recordedPaths.last { it.startsWith("/api/partner/finance/monthly") }
        assertTrue(
            "Expected monthly request with default Vietnam month=$expectedMonth, got=$monthlyReq",
            monthlyReq.contains("month=$expectedMonth")
        )
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_monthly_totals"))
        composeTestRule.onNodeWithTag("partner_finance_monthly_totals").assertIsDisplayed()

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_monthly_legacy_section"))
        composeTestRule.onNodeWithTag("partner_finance_monthly_legacy_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ tổng chưa phân bổ (Dữ liệu cũ)").assertIsDisplayed()
    }

    @Test
    fun partnerFinanceScreen_distinguishes403_404_503RetryFromEmptyState() {
        val vendorId = "99999999-aaaa-4bbb-8ccc-dddddddddddd"
        val serverMode = java.util.concurrent.atomic.AtomicReference("403")

        val vm = createPartnerTestHarness(
            prefix = "partner_finance_errors",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    if (path.startsWith("/api/auth/login")) {
                        return MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                    {
                                      "ok": true,
                                      "actor": {
                                        "app_user_id": "$vendorId",
                                        "display_name": "VD DHR",
                                        "capabilities": [],
                                        "scopes": [],
                                        "self_recruiter_suggestion": null,
                                        "partner_account": {
                                          "partner_kind": "VENDOR",
                                          "partner_code": "dhr.vd",
                                          "account_state": "ACTIVE",
                                          "must_change_password": false
                                        }
                                      }
                                    }
                                """.trimIndent()
                            )
                    }
                    if (path.startsWith("/api/partner/finance")) {
                        return when (serverMode.get()) {
                            "403" -> MockResponse()
                                .setResponseCode(403)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"code":"PARTNER_FORBIDDEN","message":"Forbidden"}""")
                            "404" -> MockResponse()
                                .setResponseCode(404)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"code":"NOT_FOUND","message":"Not found"}""")
                            "503" -> MockResponse()
                                .setResponseCode(503)
                                .setHeader("Content-Type", "application/json")
                                .setBody("""{"ok":false,"code":"SERVICE_UNAVAILABLE","message":"Unavailable"}""")
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Type", "application/json")
                                .setBody(
                                    """
                                        {
                                          "ok": true,
                                          "overview": {
                                            "authorization_date": "2026-11-30",
                                            "vendor": {
                                              "vendor_id": "$vendorId",
                                              "display_name": "VD DHR"
                                            },
                                            "filters": {
                                              "project_id": null,
                                              "contract_type": "all"
                                            },
                                            "summary": {
                                              "payable_minor": "0",
                                              "sub_ledger_advance_minor": "0",
                                              "shared_advance_balance_minor": "0",
                                              "shared_advance_movement_count": 0,
                                              "sub_ledger_count": 0,
                                              "has_any_ledger": false
                                            },
                                            "sub_ledgers": [],
                                            "available_projects": []
                                          }
                                        }
                                    """.trimIndent()
                                )
                        }
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true}""")
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        vm.seedLegacyPartnerActorForTest(
            AppActor(
                appUserId = vendorId,
                displayName = "VD DHR",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null,
                partnerAccount = PartnerAccount("VENDOR", "dhr.vd", "ACTIVE", false)
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerFinanceScreen(viewModel = vm)
            }
        }

        // Phase 1: 403 FORBIDDEN -> shows error card without retry and never shows empty state
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceOverviewError.value?.kind == PartnerFinanceErrorKind.FORBIDDEN &&
                !vm.partnerFinanceOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_finance_error_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Không có quyền truy cập").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_retry_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_finance_overview_empty").assertDoesNotExist()

        // Phase 2: 404 NOT_FOUND on Transactions tab -> distinct error card, no retry, no empty state
        serverMode.set("404")
        composeTestRule.onNodeWithTag("partner_finance_tab_transactions").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceTransactionsError.value?.kind == PartnerFinanceErrorKind.NOT_FOUND &&
                !vm.partnerFinanceTransactionsLoading.value
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_finance_error_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tính năng chưa sẵn sàng").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_retry_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_finance_tx_empty").assertDoesNotExist()

        // Phase 3: 503 UNAVAILABLE on Overview tab -> shows error card WITH retry button
        serverMode.set("503")
        composeTestRule.onNodeWithTag("partner_finance_tab_overview").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceOverviewError.value?.kind == PartnerFinanceErrorKind.UNAVAILABLE &&
                !vm.partnerFinanceOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_finance_error_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Không thể tải dữ liệu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_retry_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_overview_empty").assertDoesNotExist()

        // Phase 4: Switch to 200 Empty response and click Retry -> recovers cleanly to distinct empty state
        serverMode.set("200_EMPTY")
        composeTestRule.onNodeWithTag("partner_finance_retry_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.partnerFinanceOverview.value != null &&
                vm.partnerFinanceOverviewError.value == null &&
                !vm.partnerFinanceOverviewLoading.value
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_finance_error_card").assertDoesNotExist()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("partner_finance_overview_empty"))
        composeTestRule.onNodeWithTag("partner_finance_overview_empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chưa có dữ liệu sổ công nợ").assertIsDisplayed()
    }

    @Test
    fun partnerPortalRootScreen_collaboratorLoggedIn_hidesFinanceTabAndNeverCallsFinanceApi() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val ctvId = "88888888-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val vm = createPartnerTestHarness(
            prefix = "partner_ctv_no_finance",
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    recordedPaths.add(path)
                    val body = when {
                        path.startsWith("/api/auth/login") -> """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "$ctvId",
                                "display_name": "CTV Minh Anh",
                                "capabilities": [],
                                "scopes": [],
                                "self_recruiter_suggestion": null,
                                "partner_account": {
                                  "partner_kind": "COLLABORATOR",
                                  "partner_code": "CTV_009",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                        """.trimIndent()
                        else -> """{"ok":true}"""
                    }
                    return MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(body)
                }
            }
        )

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        val ctvActor = AppActor(
            appUserId = ctvId,
            displayName = "CTV Minh Anh",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("COLLABORATOR", "CTV_009", "ACTIVE", false)
        )
        vm.seedLegacyPartnerActorForTest(ctvActor)

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerPortalRootScreen(
                    actor = ctvActor,
                    viewModel = vm,
                    brandBadgeLabel = "BI",
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_bottom_nav_finance").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_finance_screen").assertDoesNotExist()

        // Defensive direct ViewModel calls must also emit 0 requests to /api/partner/finance*
        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        composeTestRule.waitForIdle()

        assertTrue(
            "Collaborator (CTV) must make 0 calls to /api/partner/finance*, got=$recordedPaths",
            recordedPaths.none { it.startsWith("/api/partner/finance") }
        )
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun cccdFirstIntake_idleState_hidesPersonalInfoAndStep2AndDisablesSave() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-12-14",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án 1"}],
                                "recruiters": [
                                  {"recruiter_id": "$recruiterUuid", "display_name": "Nguyễn HRP", "personnel_code": "HRP01", "provider_type": "hrp", "label": "Nguyễn HRP (HRP01)"}
                                ],
                                "banks": [],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}]
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cccd_idle_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cccd_idle_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-1111-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = {},
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        // IDLE state: Step 1 CCCD & QR button visible; Personal Info & Step 2 completely hidden; Save disabled
        composeTestRule.onNodeWithTag("row_1_cccd").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_scan_qr_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("row_1_lookup_idle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsDisplayed().assertIsNotEnabled()

        // Partial CCCD (<12 digits) stays IDLE and keeps Step 2 / Personal Info hidden
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095")
        composeTestRule.waitForIdle()
        assertEquals(WorkerLookupState.IDLE, vm.newWorkerDraftRows.first().lookupState)
        composeTestRule.onNodeWithTag("row_1_project").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun cccdFirstIntake_notFoundState_ordersCccdFullNameProjectVerticallyAndRequiresFullNameToEnableSave() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-12-14",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án 1"}],
                                "recruiters": [
                                  {"recruiter_id": "$recruiterUuid", "display_name": "Nguyễn HRP", "personnel_code": "HRP01", "provider_type": "hrp", "label": "Nguyễn HRP (HRP01)"}
                                ],
                                "banks": [],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cccd_not_found_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cccd_not_found_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-2222-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = {},
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)

        // NOT_FOUND banner + mandatory "Họ và tên *" + Step 2 project with strict vertical ordering
        composeTestRule.onNodeWithTag("row_1_lookup_not_found").assertIsDisplayed()
        composeTestRule.onNodeWithText("Họ và tên *").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_full_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertIsDisplayed()

        val cccdTop = composeTestRule.onNodeWithTag("row_1_cccd").getBoundsInRoot().top
        val fullNameTop = composeTestRule.onNodeWithTag("row_1_full_name").getBoundsInRoot().top
        val projectTop = composeTestRule.onNodeWithTag("row_1_project").getBoundsInRoot().top
        assertTrue("Expected cccdTop ($cccdTop) < fullNameTop ($fullNameTop)", cccdTop < fullNameTop)
        assertTrue("Expected fullNameTop ($fullNameTop) < projectTop ($projectTop)", fullNameTop < projectTop)

        // Filling Step 2 without fullName keeps Save disabled
        composeTestRule.onNodeWithTag("row_1_project").performClick()
        composeTestRule.onNodeWithText("Dự án 1").performClick()
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // Filling required fullName enables Save
        composeTestRule.onNodeWithTag("row_1_full_name").performTextInput("Trần Thị Mới")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun cccdFirstIntake_existingProfileState_hidesPersonalInputsUntilToggled_placesAssignmentSelectorAboveProject_andSaveAttachesWithoutCreate() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val workerId = "11111111-2222-4333-8444-555555555501"
        val homeEntryId = "22222222-3333-4444-8555-666666666601"
        val newEntryId = "44444444-5555-4666-8777-888888888801"
        val recordedPostPaths = CopyOnWriteArrayList<String>()
        val recordedPatchPaths = CopyOnWriteArrayList<String>()
        val recordedAttachBodies = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST") recordedPostPaths.add(path)
                if (request.method == "PATCH") recordedPatchPaths.add(path)
                if (request.method == "POST" && path == "/api/direct-entry/worker-profiles/$workerId/projects") {
                    recordedAttachBodies.add(request.body.readUtf8())
                }
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-12-14",
                                "projects": [
                                  {"project_id": "PRJ_HOME", "display_name": "Dự án Gốc"},
                                  {"project_id": "PRJ_DEST", "display_name": "Dự án Tăng Cường"}
                                ],
                                "recruiters": [
                                  {"recruiter_id": "$recruiterUuid", "display_name": "Nguyễn HRP", "personnel_code": "HRP01", "provider_type": "hrp", "label": "Nguyễn HRP (HRP01)"}
                                ],
                                "banks": [],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "status": "EXISTING_PROFILE",
                              "national_id": "079095008811",
                              "profile": {
                                "worker_id": "$workerId",
                                "worker_code": "HRP0088",
                                "identity_status": "ACTIVE",
                                "display_name": "Trần Văn Cũ",
                                "date_of_birth": "1995-05-12",
                                "gender": "MALE",
                                "phone": "090***8899",
                                "phone_masked": true,
                                "address": "Quận 1, TP.HCM",
                                "national_id": "079095008811",
                                "national_id_issued_at": "2021-05-01",
                                "national_id_issued_place": "Cục CSQLHC về TTXH",
                                "version": 3,
                                "cccd_locked": true,
                                "allowed_actions": {
                                  "can_intake_edit": true,
                                  "can_privileged_edit": false,
                                  "can_privileged_edit_cccd": false,
                                  "can_attach_project": true
                                },
                                "episode_count": 1,
                                "active_episodes": [
                                  {
                                    "entry_id": "$homeEntryId",
                                    "employee_code": "HRP0088",
                                    "project_id": "PRJ_HOME",
                                    "project_name": "Dự án Gốc",
                                    "first_work_date": "2026-09-01",
                                    "employment_status": "ON",
                                    "version": 1,
                                    "assignment_kind": "STANDARD"
                                  }
                                ],
                                "loan_home_candidates": [
                                  {
                                    "entry_id": "$homeEntryId",
                                    "project_id": "PRJ_HOME",
                                    "project_name": "Dự án Gốc",
                                    "first_work_date": "2026-09-01"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/$workerId/projects" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "CREATED",
                              "created": true,
                              "replayed": false,
                              "worker_id": "$workerId",
                              "worker_code": "HRP0088",
                              "entry_id": "$newEntryId",
                              "employee_code": "HRP0088",
                              "submission_id": "55555555-6666-4777-8888-999999999901",
                              "submission_state": "SUBMITTED",
                              "project_id": "PRJ_DEST",
                              "first_work_date": "2026-12-14",
                              "visible": true,
                              "assignment_kind": "STANDARD"
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cccd_existing_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cccd_existing_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-3333-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        var navigatedToWorkers = false
        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = { navigatedToWorkers = true },
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.EXISTING_PROFILE)

        // Summary card + unlock button + Step 2 visible; personal input hidden by default
        composeTestRule.onNodeWithTag("row_1_lookup_existing").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRP0088").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trần Văn Cũ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_unlock_cccd_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_scan_qr_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_project").assertIsDisplayed()

        // With TEMPORARY_LOAN_INTAKE_ENABLED == false, assignment mode selector stays hidden even when loan_home_candidates is non-empty
        composeTestRule.onNodeWithTag("row_1_assignment_mode_selector").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_mode_temporary_loan").assertDoesNotExist()
        assertEquals("STANDARD", vm.newWorkerDraftRows.first().assignmentKind)
        assertNull(vm.newWorkerDraftRows.first().loanHomeEntryId)

        // Personal inputs appear ONLY after tapping row_1_toggle_edit_personal, and hide again when untoggled
        composeTestRule.onNodeWithTag("row_1_toggle_edit_personal").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("row_1_full_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_toggle_edit_personal").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()

        composeTestRule.onNodeWithTag("row_1_project").performClick()
        composeTestRule.onNodeWithText("Dự án Tăng Cường").performClick()
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsEnabled().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            navigatedToWorkers && !vm.workerMutationBusy.value
        }

        // Verify POST /projects called ONCE and ZERO calls to POST /worker-profiles (create) or PATCH
        assertEquals(
            "Expected 1 attach call to /api/direct-entry/worker-profiles/$workerId/projects, posts=$recordedPostPaths",
            1,
            recordedPostPaths.count { it == "/api/direct-entry/worker-profiles/$workerId/projects" }
        )
        assertEquals(
            "EXISTING_PROFILE must NEVER call POST /api/direct-entry/worker-profiles, posts=$recordedPostPaths",
            0,
            recordedPostPaths.count { it == "/api/direct-entry/worker-profiles" }
        )
        assertEquals(
            "Expected 0 PATCH calls when personal info was not modified, patches=$recordedPatchPaths",
            0,
            recordedPatchPaths.size
        )
        assertEquals(1, recordedAttachBodies.size)
        assertFalse(recordedAttachBodies.single().contains("TEMPORARY_LOAN"))
        assertFalse(recordedAttachBodies.single().contains("loan_home_entry_id"))
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun cccdFirstIntake_needsReconciliationAndNetworkError_hideStep2AndPersonalInfo_showRetry_andDisableSave() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-111111111111"
        val lookupMode = java.util.concurrent.atomic.AtomicReference("RECONCILIATION")
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-12-14",
                                "projects": [{"project_id": "PRJ_01", "display_name": "Dự án 1"}],
                                "recruiters": [
                                  {"recruiter_id": "$recruiterUuid", "display_name": "Nguyễn HRP", "personnel_code": "HRP01", "provider_type": "hrp", "label": "Nguyễn HRP (HRP01)"}
                                ],
                                "banks": [],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> when (lookupMode.get()) {
                        "RECONCILIATION" -> MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "status": "NEEDS_RECONCILIATION",
                                  "national_id": "079095008811",
                                  "reconciliation": {
                                    "reason": "HOLD_OPEN",
                                    "hold_id": "33333333-4444-4555-8666-777777777701",
                                    "hold_reason": "Trùng hồ sơ cần đối soát",
                                    "unmapped_entry_count": 2
                                  }
                                }
                                """.trimIndent()
                            )
                        "NETWORK_ERROR" -> MockResponse()
                            .setResponseCode(503)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":false,"code":"SERVICE_UNAVAILABLE","message":"Máy chủ tạm thời bận"}""")
                        else -> MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody("""{"ok":true,"status":"NOT_FOUND","national_id":"079095008811"}""")
                    }
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cccd_err_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cccd_err_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-4444-4333-8444-555555555555",
            displayName = "Nguyễn Nhập Liệu",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = {},
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        // Phase 1: NEEDS_RECONCILIATION hides Step 2 & Personal Info, shows warning + retry, disables Save
        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095008811")
        waitForRow1LookupState(vm, WorkerLookupState.NEEDS_RECONCILIATION)
        composeTestRule.onNodeWithTag("row_1_lookup_reconciliation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_retry_lookup_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // Phase 2: NETWORK_ERROR hides Step 2 & Personal Info, shows error + retry, disables Save
        lookupMode.set("NETWORK_ERROR")
        composeTestRule.onNodeWithTag("row_1_retry_lookup_button").performClick()
        waitForRow1LookupState(vm, WorkerLookupState.NETWORK_ERROR)
        composeTestRule.onNodeWithTag("row_1_lookup_network_error").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_retry_lookup_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsNotEnabled()

        // Phase 3: Retry succeeds with NOT_FOUND -> reveals Personal Info & Step 2 cleanly
        lookupMode.set("NOT_FOUND")
        composeTestRule.onNodeWithTag("row_1_retry_lookup_button").performClick()
        waitForRow1LookupState(vm, WorkerLookupState.NOT_FOUND)
        composeTestRule.onNodeWithTag("row_1_lookup_not_found").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_full_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_project").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w480dp-h4000dp")
    fun cccdFirstIntake_crossProjectExistingProfile_hidesEditPersonalChip_showsPiiRedactedNotice_andAttachesWithoutPatch() {
        val recruiterUuid = "aaaaaaaa-bbbb-4ccc-8ddd-111111111199"
        val workerId = "11111111-2222-4333-8444-555555555599"
        val newEntryId = "44444444-2222-4333-8444-555555555599"
        val recordedPostPaths = CopyOnWriteArrayList<String>()
        val recordedPatchPaths = CopyOnWriteArrayList<String>()

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (request.method == "POST") recordedPostPaths.add(path)
                if (request.method == "PATCH") recordedPatchPaths.add(path)
                return when {
                    path.startsWith("/api/direct-entry/catalog") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "catalog": {
                                "effective_date": "2026-12-21",
                                "projects": [{"project_id": "PRJ_DEST", "display_name": "Dự án Tiếp Nhận"}],
                                "recruiters": [
                                  {"recruiter_id": "$recruiterUuid", "display_name": "Nguyễn QLDA", "personnel_code": "HRP99", "provider_type": "hrp", "label": "Nguyễn QLDA (HRP99)"}
                                ],
                                "banks": [],
                                "labor_types": [{"labor_type_key": "TEMPORARY", "display_name": "Thời vụ", "sort_order": 1}]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/lookup" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "status": "EXISTING_PROFILE",
                              "national_id": "079095009999",
                              "profile": {
                                "worker_id": "$workerId",
                                "worker_code": "HRP0099",
                                "identity_status": "ACTIVE",
                                "display_name": "Lê Văn Dự Án Khác",
                                "date_of_birth": null,
                                "gender": "MALE",
                                "phone": "***",
                                "phone_masked": true,
                                "address": null,
                                "national_id": "079095009999",
                                "national_id_issued_at": null,
                                "national_id_issued_place": null,
                                "version": 2,
                                "cccd_locked": true,
                                "pii_redacted": true,
                                "allowed_actions": {
                                  "can_intake_edit": false,
                                  "can_privileged_edit": false,
                                  "can_privileged_edit_cccd": false,
                                  "can_attach_project": true
                                },
                                "episode_count": 1,
                                "active_episodes": [],
                                "loan_home_candidates": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/direct-entry/worker-profiles/$workerId" && request.method == "PATCH" -> MockResponse()
                        .setResponseCode(403)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":false,"code":"WORKER_PROFILE_ACCESS_DENIED","message":"Denied"}""")
                    path == "/api/direct-entry/worker-profiles/$workerId/projects" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "outcome": "CREATED",
                              "created": true,
                              "replayed": false,
                              "worker_id": "$workerId",
                              "worker_code": "HRP0099",
                              "entry_id": "$newEntryId",
                              "employee_code": "HRP0099",
                              "submission_id": "55555555-6666-4777-8888-999999999999",
                              "submission_state": "SUBMITTED",
                              "project_id": "PRJ_DEST",
                              "first_work_date": "2026-12-21",
                              "visible": true
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                }
            }
        }
        server.start()

        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "cccd_cross_cookie_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "cccd_cross_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, prefsFile)
        val actor = AppActor(
            appUserId = "88888888-5555-4333-8444-555555555599",
            displayName = "Nguyễn QLDA",
            capabilities = listOf("entry_create", "submission_create"),
            scopes = listOf(ActorScope("project", "PRJ_DEST", "2026-01-01", null)),
            selfRecruiterSuggestion = recruiterUuid
        )

        var navigatedToWorkers = false
        composeTestRule.setContent {
            MyApplicationTheme {
                DirectEntryNewWorkersScreen(
                    actor = actor,
                    viewModel = vm,
                    onNavigateToWorkersList = { navigatedToWorkers = true },
                    onBackToDashboard = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            vm.catalog.value != null
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("row_1_cccd").performTextInput("079095009999")
        waitForRow1LookupState(vm, WorkerLookupState.EXISTING_PROFILE)

        composeTestRule.onNodeWithTag("row_1_lookup_existing").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRP0099").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lê Văn Dự Án Khác").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_toggle_edit_personal").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_cross_project_pii_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Hồ sơ đã có tại dự án khác — thông tin cá nhân đang ẩn để bảo mật và được giữ nguyên từ hồ sơ gốc. Bấm Lưu để gắn vào dự án trước, sau đó có thể xem đầy đủ và cập nhật trong chi tiết NLĐ."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()

        // Even if legacy state forced editingExistingPersonalInfo=true while !lookupCanIntakeEdit, fields stay hidden
        composeTestRule.runOnIdle {
            vm.newWorkerDraftRows[0] = vm.newWorkerDraftRows[0].copy(editingExistingPersonalInfo = true)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("row_1_full_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("row_1_toggle_edit_personal").assertDoesNotExist()

        composeTestRule.onNodeWithTag("row_1_project").performClick()
        composeTestRule.onNodeWithText("Dự án Tiếp Nhận").performClick()
        composeTestRule.onNodeWithTag("row_1_provider").performClick()
        composeTestRule.onNodeWithText("HRP trực tiếp").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_valid_workers_button").assertIsEnabled().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            navigatedToWorkers && !vm.workerMutationBusy.value
        }

        assertEquals(
            1,
            recordedPostPaths.count { it == "/api/direct-entry/worker-profiles/$workerId/projects" }
        )
        assertEquals(
            0,
            recordedPostPaths.count { it == "/api/direct-entry/worker-profiles" }
        )
        assertEquals(
            "Expected 0 PATCH calls when lookupCanIntakeEdit=false, patches=$recordedPatchPaths",
            0,
            recordedPatchPaths.size
        )
    }

    @Test
    @Config(qualifiers = "w392dp-h900dp-xxhdpi")
    fun attendanceScreen_proactivelyRequestsPermissionsOnce_andShowsRecoveryCard() {
        val requestedBatches = mutableListOf<List<String>>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse()
                    .setResponseCode(404)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"code":"NOT_FOUND"}""")
            }
        }
        server.start()

        val actor = AppActor(
            appUserId = "u-att-perm-1",
            displayName = "Nhân viên Chấm công",
            capabilities = listOf("entry_read"),
            scopes = emptyList(),
            selfRecruiterSuggestion = null
        )
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = buildTestDb(app)
        val cookieFile = File(app.cacheDir, "att_perm_${System.nanoTime()}.enc")
        val savedCredsFile = File(app.cacheDir, "att_perm_saved_${System.nanoTime()}.enc")
        val anchorFile = File(app.cacheDir, "att_perm_anchor_${System.nanoTime()}.enc")
        val prefsFile = File(app.cacheDir, "att_perm_prefs_${System.nanoTime()}.preferences_pb")
        val repo = MiniBiRepository(
            context = app,
            database = db,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            timeAnchorStorageFile = anchorFile,
            savedCredentialsStorageFile = savedCredsFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
        val vm = MiniBiViewModel(app, repo)
        registerTestResourcesCleanup(vm, db, server, cookieFile, savedCredsFile, anchorFile, prefsFile)

        composeTestRule.setContent {
            MyApplicationTheme {
                AttendanceScreen(
                    actor = actor,
                    viewModel = vm,
                    onBackToDashboard = {},
                    permissionSnapshotOverride = com.example.ui.screens.AttendancePermissionSnapshot(
                        hasFineLocation = false,
                        hasCoarseLocation = false,
                        hasCamera = false,
                        isLocationServiceEnabled = false
                    ),
                    onRequestPermissionsOverride = { perms ->
                        requestedBatches.add(perms.toList())
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(1, requestedBatches.size)
        assertEquals(
            listOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.CAMERA
            ),
            requestedBatches.first()
        )
        composeTestRule.onNodeWithTag("attendance_permission_recovery_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_request_permission_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_open_gps_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_open_app_settings_button").assertIsDisplayed()
    }

    private fun waitForRow1LookupState(
        vm: MiniBiViewModel,
        expected: WorkerLookupState,
        timeoutMillis: Long = 5_000
    ) {
        composeTestRule.waitUntil(timeoutMillis = timeoutMillis) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper(350, TimeUnit.MILLISECONDS)
            vm.newWorkerDraftRows.firstOrNull()?.lookupState == expected
        }
        composeTestRule.waitForIdle()
    }
}
