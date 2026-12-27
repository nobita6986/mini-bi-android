package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorContractParser
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CrmContract
import com.example.data.CrmLeadsFilterState
import com.example.data.DirectEditFormInput
import com.example.data.DirectEntryContract
import com.example.data.DocumentImageCompressor
import com.example.data.HomeContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.OwnSubmissionItem
import com.example.data.PublicJobsContract
import com.example.data.RecruitmentPostContext
import com.example.data.RecruitmentPostContextIndustrialParkOption
import com.example.data.RecruitmentPostContextLaborTypeOption
import com.example.data.RecruitmentPostContextProvinceOption
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostProjectSummary
import com.example.data.SalaryAdvanceContract
import com.example.data.WorkerEntryDetail
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.RecruitmentPostEditorDialog
import com.example.ui.screens.RecruitmentPostEditorMode
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONArray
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Collections

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Be769cbe18CompatHardeningTest {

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

    private fun newTestRepository(server: MockWebServer): MiniBiRepository {
        val db = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val id = System.nanoTime()
        val cookieFile = File(context.cacheDir, "compat769_cookie_$id.enc")
        val savedCredsFile = File(context.cacheDir, "compat769_saved_$id.enc")
        val anchorFile = File(context.cacheDir, "compat769_anchor_$id.enc")
        val prefsFile = File(context.cacheDir, "compat769_prefs_$id.preferences_pb")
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
        return repo
    }

    private fun newTestViewModel(server: MockWebServer): MiniBiViewModel {
        val repo = newTestRepository(server)
        val app = context.applicationContext as Application
        val vm = MiniBiViewModel(app, repo)
        cleanupActions.add { vm.cancelScopeForTest() }
        return vm
    }

    private fun sampleContextEnvelopeJson(
        includeActorPhoneKey: Boolean = true,
        actorPhone: String? = "0912345678",
        extraAdditiveField: Boolean = false
    ): String {
        val actorPhoneLine = if (includeActorPhoneKey) {
            val v = if (actorPhone != null) "\"$actorPhone\"" else "null"
            """ "actor_phone": $v,"""
        } else {
            ""
        }
        val extraLine = if (extraAdditiveField) """ "future_banner_flag": true,""" else ""
        return """
            {
              "ok": true,
              "data": {
                "can_create": true,
                $actorPhoneLine
                $extraLine
                "managed_projects": [{"project_id": "PRJ_A", "display_name": "Dự án A", "extra_proj_col": 1}],
                "filter_projects": [{"project_id": "PRJ_A", "display_name": "Dự án A"}],
                "provinces": [{"province_id": "10000000-0000-4000-8000-000000000001", "province_code": "BN", "display_name": "Bắc Ninh", "active": true}],
                "industrial_parks": [{"industrial_park_id": "20000000-0000-4000-8000-000000000001", "industrial_park_code": "KCN_VSIP", "province_id": "10000000-0000-4000-8000-000000000001", "display_name": "KCN VSIP", "active": true}],
                "labor_types": [{"labor_type_key": "SEASONAL", "display_name": "Thời vụ", "active": true}]
              }
            }
        """.trimIndent()
    }

    private fun samplePostItemJson(briefId: String = "30000000-0000-4000-8000-000000000001"): String = """
        {
          "brief_id": "$briefId",
          "version": 2,
          "status": "PUBLISHED",
          "project": {"project_id": "PRJ_A", "display_name": "Dự án A"},
          "industrial_park": {"industrial_park_id": "20000000-0000-4000-8000-000000000001", "industrial_park_code": "KCN_VSIP", "display_name": "KCN VSIP", "active": true},
          "province": {"province_id": "10000000-0000-4000-8000-000000000001", "province_code": "BN", "display_name": "Bắc Ninh"},
          "published_at": "2026-12-13T04:00:00.123456Z",
          "updated_at": "2026-12-13T04:30:00.654321Z",
          "withdrawn_at": null,
          "created_by_display_name": "Nguyễn Tuyển Dụng",
          "updated_by_display_name": "Nguyễn Tuyển Dụng",
          "withdrawn_by_display_name": null,
          "general": {
            "customer_name": "Công ty TNHH ABC",
            "investment_origin": null,
            "manufacturing_industry": "Điện tử",
            "job_description": "Lắp ráp linh kiện",
            "environment_types": ["CLEAN_ROOM"],
            "work_postures": ["SITTING"],
            "shift_pattern": "TWO_SHIFTS",
            "shift_details": null,
            "manager_name": "Quản lý cũ",
            "manager_phone": "0900111222",
            "labor_types": [{"labor_type_key": "SEASONAL", "display_name": "Thời vụ"}],
            "supply_schedule_text": null,
            "expected_headcount": 50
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

    // =========================================================================
    // Req 1 [P0 #056]: Drop retired duplicate-cccd-preflight & use item.version / GET /submissions/{id}
    // =========================================================================
    @Test
    fun `req1 - submitExistingDraftSubmission never calls duplicate-cccd-preflight and falls back to GET submissions id when version is missing`() = runBlocking {
        val subWithVersion = "11111111-1111-4111-8111-111111111111"
        val subMissingVersion = "22222222-2222-4222-8222-222222222222"
        val paths = Collections.synchronizedList(mutableListOf<String>())
        val transitionVersions = Collections.synchronizedList(mutableListOf<Int>())

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                paths.add("${request.method} $path")
                return when {
                    path == "/api/direct-entry/submissions/$subWithVersion/transition" -> {
                        val body = JSONObject(request.body.readUtf8())
                        transitionVersions.add(body.getInt("expected_version"))
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"submission_id":"$subWithVersion","state":"SUBMITTED","version":4}"""
                        )
                    }
                    path == "/api/direct-entry/submissions/$subMissingVersion" && request.method == "GET" -> {
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"submission":{"submission_id":"$subMissingVersion","state":"DRAFT","version":7}}"""
                        )
                    }
                    path == "/api/direct-entry/submissions/$subMissingVersion/transition" -> {
                        val body = JSONObject(request.body.readUtf8())
                        transitionVersions.add(body.getInt("expected_version"))
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"submission_id":"$subMissingVersion","state":"SUBMITTED","version":8}"""
                        )
                    }
                    path.startsWith("/api/direct-entry/submissions") ->
                        MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[],"page_size":20,"has_more":false,"next_cursor":null}""")
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)

        // Case A: OwnSubmissionItem has valid version = 3 -> transitions directly with expected_version = 3
        vm.submitExistingDraftSubmission(
            OwnSubmissionItem(
                submissionId = subWithVersion,
                state = "DRAFT",
                version = 3,
                entryCount = 2,
                createdAt = "2026-12-13T01:00:00Z",
                updatedAt = "2026-12-13T01:00:00Z",
                submittedAt = null,
                allowedTransitions = listOf("SUBMITTED"),
                projectScoped = true
            )
        )
        val deadlineA = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < deadlineA) {
            ShadowLooper.idleMainLooper()
            if (!vm.workerMutationBusy.value && transitionVersions.size >= 1) break
            delay(20)
        }
        assertEquals(listOf(3), transitionVersions)
        assertFalse(paths.any { it.contains("duplicate-cccd-preflight") })

        // Case B: OwnSubmissionItem has version = 0 -> fetches GET /api/direct-entry/submissions/{id} (=7) then transitions with expected_version = 7
        vm.submitExistingDraftSubmission(
            OwnSubmissionItem(
                submissionId = subMissingVersion,
                state = "DRAFT",
                version = 0,
                entryCount = 1,
                createdAt = "2026-12-13T01:00:00Z",
                updatedAt = "2026-12-13T01:00:00Z",
                submittedAt = null,
                allowedTransitions = listOf("SUBMITTED"),
                projectScoped = true
            )
        )
        val deadlineB = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < deadlineB) {
            ShadowLooper.idleMainLooper()
            if (!vm.workerMutationBusy.value && transitionVersions.size >= 2) break
            delay(20)
        }
        assertEquals(listOf(3, 7), transitionVersions)
        assertTrue(paths.contains("GET /api/direct-entry/submissions/$subMissingVersion"))
        assertFalse(paths.any { it.contains("duplicate-cccd-preflight") })
    }

    // =========================================================================
    // Req 2: Future-proof requireRequiredKeys, dual-compat /context + actor_phone, allowed_worker_tabs
    // =========================================================================
    @Test
    fun `req2 - recruitment posts dual-compat context fallback, additive fields tolerance, and allowed_worker_tabs forward-compat`() = runBlocking {
        // 1. Live main@769cbe18: ?include_actor_phone=true -> 400 RECRUITMENT_POST_INPUT_INVALID -> fallback to plain /context
        val serverLive = MockWebServer()
        val livePaths = Collections.synchronizedList(mutableListOf<String>())
        serverLive.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                livePaths.add(path)
                return when (path) {
                    "/api/recruitment-posts/context?include_actor_phone=true" ->
                        MockResponse().setResponseCode(400).setBody("""{"ok":false,"code":"RECRUITMENT_POST_INPUT_INVALID"}""")
                    "/api/recruitment-posts/context" ->
                        MockResponse().setResponseCode(200).setBody(
                            sampleContextEnvelopeJson(includeActorPhoneKey = true, actorPhone = "0912345678", extraAdditiveField = true)
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        serverLive.start()
        val liveRepo = newTestRepository(serverLive)
        val liveCtx = liveRepo.recruitmentPostService.getRecruitmentPostContext()
        assertEquals(
            listOf("/api/recruitment-posts/context?include_actor_phone=true", "/api/recruitment-posts/context"),
            livePaths
        )
        assertTrue(liveCtx.hasActorPhoneField)
        assertEquals("0912345678", liveCtx.actorPhone)

        // 2. Upcoming PR #107: ?include_actor_phone=true -> 200 directly in 1 call (actor_phone = null)
        val serverPr107 = MockWebServer()
        val pr107Paths = Collections.synchronizedList(mutableListOf<String>())
        serverPr107.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                pr107Paths.add(path)
                return MockResponse().setResponseCode(200).setBody(
                    sampleContextEnvelopeJson(includeActorPhoneKey = true, actorPhone = null, extraAdditiveField = true)
                )
            }
        }
        serverPr107.start()
        val pr107Repo = newTestRepository(serverPr107)
        val pr107Ctx = pr107Repo.recruitmentPostService.getRecruitmentPostContext()
        assertEquals(listOf("/api/recruitment-posts/context?include_actor_phone=true"), pr107Paths)
        assertTrue(pr107Ctx.hasActorPhoneField)
        assertNull(pr107Ctx.actorPhone)

        // 3. Legacy pre-PR #106 context (no actor_phone key) -> hasActorPhoneField = false
        val legacyCtx = RecruitmentPostContract.parseContextEnvelope(
            JSONObject(sampleContextEnvelopeJson(includeActorPhoneKey = false, extraAdditiveField = true))
        )
        assertFalse(legacyCtx.hasActorPhoneField)
        assertNull(legacyCtx.actorPhone)

        // 4. Additive fields ignored on post item / list / facets / public jobs, while missing required key still fails
        val postWithExtra = JSONObject(samplePostItemJson()).apply {
            put("future_root_col", "ok")
            getJSONObject("general").put("future_general_col", 42)
            getJSONObject("compensation").put("future_comp_col", "999")
            getJSONObject("allowed_actions").put("can_pin", true)
        }
        val listWithExtra = JSONObject(
            """
            {
              "ok": true,
              "data": {
                "items": [$postWithExtra],
                "page_size": 10,
                "has_more": false,
                "next_cursor": null,
                "snapshot_token": "snap-1",
                "total_count": 25,
                "future_list_meta": {"v": 2},
                "industrial_parks": [{"industrial_park_id":"20000000-0000-4000-8000-000000000001","industrial_park_code":"KCN_VSIP","display_name":"KCN VSIP","active":true,"job_count":25,"extra_park":1}],
                "labor_types": [{"labor_type_key":"SEASONAL","display_name":"Thời vụ","job_count":25,"extra_lt":true}]
              }
            }
            """.trimIndent()
        )
        val parsedList = RecruitmentPostContract.parseListEnvelope(listWithExtra)
        assertEquals(1, parsedList.items.size)
        assertEquals(25, parsedList.totalCount)
        assertEquals(25, parsedList.industrialParks.single().jobCount)

        // PublicJobsContract tolerates benign additive field while still rejecting forbidden internal keys
        val publicJobEnvelope = JSONObject(
            """
            {
              "schema_version": 1,
              "extra_envelope_meta": "ok",
              "data": {
                "extra_data_meta": true,
                "items": [{
                  "id": "11111111-1111-4111-8111-111111111111",
                  "brief_id": "11111111-1111-4111-8111-111111111111",
                  "public_slug": "abc-11111111-1111-4111-8111-111111111111",
                  "version": 1,
                  "published_at": "2026-12-13T04:00:00Z",
                  "updated_at": "2026-12-13T04:00:00Z",
                  "future_tag": "hot",
                  "location": {"province_code":"BN","province_name":"Bắc Ninh","industrial_park_code":"VSIP","industrial_park_name":"KCN VSIP"},
                  "general": {"customer_name":"ABC","investment_origin":null,"manufacturing_industry":null,"job_description":"Desc","environment_types":[],"work_postures":[],"shift_pattern":"TWO_SHIFTS","shift_details":null,"labor_types":[{"labor_type_key":"SEASONAL","display_name":"Thời vụ"}],"supply_schedule_text":null,"expected_headcount":10},
                  "candidate": {"age_min":18,"age_max":40,"gender_requirement":"ANY","gender_label":"Nam/Nữ","education_requirement":"NONE","experience_required":false,"experience_details":null,"accept_former_customer_workers":true,"entry_assessment_text":null,"other_requirements_text":null},
                  "compensation": {"base_salary_vnd":null,"base_salary_conditions":null,"attendance_bonus_vnd":null,"attendance_bonus_conditions":null,"living_allowance_vnd":null,"living_allowance_conditions":null,"seniority_allowance_vnd":null,"seniority_allowance_conditions":null,"eyesight_allowance_vnd":null,"eyesight_allowance_conditions":null,"other_allowance_text":null,"average_income_min_vnd":null,"average_income_max_vnd":null,"salary_payment_schedule":null,"salary_advance_available":false,"salary_advance_amount_vnd":null,"salary_advance_schedule":null,"weekly_salary_available":false,"weekly_salary_payment_schedule":null,"day_shift_8h_vnd":null,"day_shift_11h_vnd":null,"night_shift_8h_vnd":null,"night_shift_11h_vnd":null,"sunday_day_11h_vnd":null,"sunday_night_11h_vnd":null,"holiday_day_11h_vnd":null,"holiday_night_11h_vnd":null,"ppe_provided":false,"ppe_details":null,"other_benefits":null},
                  "documents": {"require_original_cccd_and_copy":true,"require_certified_resume":false,"require_health_certificate_within_6_months":false,"require_photo_3x4":true,"require_degree_or_certificate":false,"require_social_insurance_book":false,"require_other_documents":false,"other_documents_text":null}
                }],
                "pagination": {"page":1,"page_size":12,"total_count":1,"total_pages":1},
                "facets": {"total_published_count":1,"provinces":[],"industrial_parks":[],"labor_types":[]}
              }
            }
            """.trimIndent()
        )
        assertEquals(1, PublicJobsContract.parseListEnvelope(publicJobEnvelope).items.size)

        // 5. allowed_worker_tabs retains known canonical tabs when BE adds a new enum, but still fails closed on malformed payloads
        assertEquals(
            listOf("managed", "recruited"),
            ActorContractParser.parseAllowedWorkerTabs(JSONArray("""["managed", "loan_queue_v2", "recruited"]"""))
        )
        assertEquals(
            listOf("team"),
            ActorContractParser.sanitizeAllowedWorkerTabs(listOf("future_enum", "team"))
        )
        assertEquals(emptyList<String>(), ActorContractParser.parseAllowedWorkerTabs("managed"))
        assertEquals(emptyList<String>(), ActorContractParser.parseAllowedWorkerTabs(JSONArray("""["managed", 99]""")))
        assertEquals(emptyList<String>(), ActorContractParser.parseAllowedWorkerTabs(JSONArray("""["managed", null]""")))

        val homeSummary = HomeContract.parseHomeSummaryOrNull(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "generated_at": "2026-12-13T04:00:00Z",
                    "today_vn": "2026-12-13",
                    "actor": {"app_user_id": "11111111-1111-4111-8111-111111111111", "display_name": "HR Test"},
                    "capabilities": {"allowed_worker_tabs": ["managed", "future_tab", "all"]},
                    "cards_status": {}
                  }
                }
                """.trimIndent()
            )
        )
        assertEquals(listOf("managed", "all"), homeSummary?.capabilities?.allowedWorkerTabs)
    }

    @Test
    fun `req2 UI - RecruitmentPostEditorDialog blocks Create when DB actor_phone is blank and allows Edit read-only`() {
        val server = MockWebServer()
        server.start()
        val vm = newTestViewModel(server)

        val baseContext = RecruitmentPostContext(
            canCreate = true,
            managedProjects = listOf(RecruitmentPostProjectSummary("PRJ_A", "Dự án A")),
            filterProjects = listOf(RecruitmentPostProjectSummary("PRJ_A", "Dự án A")),
            provinces = listOf(RecruitmentPostContextProvinceOption("10000000-0000-4000-8000-000000000001", "BN", "Bắc Ninh", true)),
            industrialParks = listOf(RecruitmentPostContextIndustrialParkOption("20000000-0000-4000-8000-000000000001", "VSIP", "10000000-0000-4000-8000-000000000001", "KCN VSIP", true)),
            laborTypes = listOf(RecruitmentPostContextLaborTypeOption("SEASONAL", "Thời vụ", true)),
            actorPhone = null,
            hasActorPhoneField = true
        )
        val existingPost = RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":${samplePostItemJson()}}}""")
        )

        // Part A (PR #145): CREATE with blank DB actor_phone -> neutral hotline notice displayed,
        // customer_name input removed, phone field prefilled with 0366 060 116, and submit button ENABLED
        val showEdit = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MyApplicationTheme {
                if (!showEdit.value) {
                    RecruitmentPostEditorDialog(
                        mode = RecruitmentPostEditorMode.CREATE,
                        context = baseContext,
                        initialPost = null,
                        defaultManagerName = "Nguyễn HR",
                        viewModel = vm,
                        onDismiss = {}
                    )
                } else {
                    RecruitmentPostEditorDialog(
                        mode = RecruitmentPostEditorMode.EDIT,
                        context = baseContext,
                        initialPost = existingPost,
                        defaultManagerName = "Nguyễn HR",
                        viewModel = vm,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_editor_actor_phone_missing_warning").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Chưa có SĐT cá nhân — hiển thị Hotline tuyển dụng 0366 060 116 trên Cổng việc làm."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_editor_customer_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_editor_manager_phone")
            .performScrollTo()
            .assertTextContains("0366 060 116")
        composeTestRule.onNodeWithTag("recruitment_editor_submit_button").assertIsEnabled()

        // Part B: EDIT with blank DB actor_phone -> shows existing post phone read-only, NO warning, submit ENABLED
        composeTestRule.runOnIdle { showEdit.value = true }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_editor_actor_phone_missing_warning").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_editor_customer_name").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_editor_manager_phone")
            .performScrollTo()
            .assertTextContains("0900111222")
        composeTestRule.onNodeWithTag("recruitment_editor_submit_button").assertIsEnabled()
    }

    // =========================================================================
    // Req 3 [P1 #015/#030 + P2 #031]: CRM preset filter_payload read & save
    // =========================================================================
    @Test
    fun `req3 - CRM presets read both JSONArray and legacy CSV tag_ids and booleans, and save typed JSONArray, Boolean, and LEADS_FILTER kind`() = runBlocking {
        val tag1 = "11111111-1111-4111-8111-111111111101"
        val tag2 = "22222222-2222-4222-8222-222222222202"

        // 1. Read Web/iOS preset with JSONArray tag_ids and real JSON booleans
        val webPresetJson = JSONObject(
            """
            {
              "preset_id": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
              "name": "Web Preset",
              "scope_kind": "SHARED",
              "owner_app_user_id": null,
              "version": 3,
              "filter_payload": {
                "kind": "LEADS_FILTER",
                "pool_view": "ASSIGNED",
                "stage": "CONTACTING",
                "tag_ids": ["$tag1", "$tag2"],
                "only_overdue": true,
                "only_new_inbound": false,
                "only_reapplied_dnc": true,
                "only_with_phone": true,
                "search": "Nguyễn"
              }
            }
            """.trimIndent()
        )
        val parsedWeb = CrmContract.parseFilterPreset(webPresetJson)
        assertEquals(listOf(tag1, tag2), parsedWeb.tagIds)
        assertEquals(true, parsedWeb.booleanFlags["only_overdue"])
        assertEquals(false, parsedWeb.booleanFlags["only_new_inbound"])
        assertEquals(true, parsedWeb.booleanFlags["only_reapplied_dnc"])
        assertEquals("LEADS_FILTER", parsedWeb.kind)

        val appliedWeb = CrmContract.applyLeadsFilterPreset(parsedWeb, canManageCrm = true)
        assertEquals(listOf(tag1, tag2), appliedWeb.tagIds)
        assertTrue(appliedWeb.onlyOverdue)
        assertFalse(appliedWeb.onlyNewInbound)
        assertEquals(true, appliedWeb.onlyWithPhone)
        val queryPath = CrmContract.buildLeadsQueryPath(appliedWeb, canManageCrm = true)
        assertTrue("Query must contain clean comma-separated tag UUIDs, got=$queryPath", queryPath.contains("tag_ids=$tag1%2C$tag2") || queryPath.contains("tag_ids=$tag1,$tag2"))
        assertFalse("Must NEVER serialize JSON brackets in tag_ids query, got=$queryPath", queryPath.contains("%5B") || queryPath.contains("["))

        // 2. Read legacy Android preset with CSV string tag_ids and string booleans
        val legacyPresetJson = JSONObject(
            """
            {
              "preset_id": "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb",
              "name": "Legacy Preset",
              "scope_kind": "PERSONAL",
              "owner_app_user_id": "cccccccc-cccc-4ccc-8ccc-cccccccccccc",
              "version": 1,
              "filter_payload": {
                "pool_view": "MINE",
                "tag_ids": "$tag1, $tag2",
                "only_overdue": "true",
                "only_new_inbound": "true",
                "only_reapplied_dnc": "false"
              }
            }
            """.trimIndent()
        )
        val parsedLegacy = CrmContract.parseFilterPreset(legacyPresetJson)
        assertEquals(listOf(tag1, tag2), parsedLegacy.tagIds)
        assertEquals(true, parsedLegacy.booleanFlags["only_overdue"])
        assertEquals(true, parsedLegacy.booleanFlags["only_new_inbound"])
        assertEquals(false, parsedLegacy.booleanFlags["only_reapplied_dnc"])

        // 3. Save POST /api/crm/presets -> sends real JSONArray tag_ids, JSON Boolean flags, and kind = "LEADS_FILTER"
        val server = MockWebServer()
        var capturedSaveBody: JSONObject? = null
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path == "/api/crm/presets" && request.method == "POST") {
                    capturedSaveBody = JSONObject(request.body.readUtf8())
                    return MockResponse().setResponseCode(200).setBody(
                        """{"ok":true,"data":$webPresetJson}"""
                    )
                }
                return MockResponse().setResponseCode(404)
            }
        }
        server.start()
        val repo = newTestRepository(server)

        val filterState = CrmLeadsFilterState(
            poolView = "ASSIGNED",
            stage = "CONTACTING",
            tagIds = listOf(tag1, tag2),
            onlyOverdue = true,
            onlyNewInbound = false,
            onlyStopCareProposed = true
        )
        val payloadJson = CrmContract.buildLeadsFilterPresetPayload(filterState, canManageCrm = true)
        repo.crmService.saveFilterPreset(
            name = "Bộ lọc ưu tiên",
            filterPayloadJson = payloadJson,
            scopeKind = "PERSONAL",
            idempotencyKey = "idem-preset-save-01"
        )
        val fpSent = capturedSaveBody!!.getJSONObject("filter_payload")
        assertEquals("LEADS_FILTER", fpSent.getString("kind"))
        val sentTags = fpSent.opt("tag_ids")
        assertTrue("tag_ids MUST be a real JSONArray, got=${sentTags?.javaClass}", sentTags is JSONArray)
        assertEquals(2, (sentTags as JSONArray).length())
        assertEquals(tag1, sentTags.getString(0))
        assertEquals(tag2, sentTags.getString(1))
        assertTrue("only_overdue MUST be a real JSON Boolean", fpSent.opt("only_overdue") is Boolean)
        assertEquals(true, fpSent.getBoolean("only_overdue"))
        assertTrue("only_new_inbound MUST be a real JSON Boolean", fpSent.opt("only_new_inbound") is Boolean)
        assertEquals(false, fpSent.getBoolean("only_new_inbound"))
    }

    // =========================================================================
    // Req 4 [P1 #058]: OFF worker edit reason required for leave_reason, effective_date, or reopen
    // =========================================================================
    @Test
    fun `req4 - OFF worker requires edit reason for leave_reason edit, effective_date edit, and reopen, while non-OFF omits leave_reason`() {
        val offLeaveReasonPatch = JSONObject().put(
            "employment_status",
            DirectEntryContract.buildPrivilegedEditEmploymentStatus(
                status = "OFF",
                effectiveDateUiOrIso = "2026-12-01",
                leaveReason = "Đổi lý do nghỉ mới",
                baselineStatus = "OFF"
            )
        )
        assertTrue(
            DirectEntryContract.requiresPrivilegedEditReasonForStatusPatch(
                baselineStatus = "OFF",
                baselineEffectiveDate = "2026-12-01",
                patch = offLeaveReasonPatch,
                baselineLeaveReason = "Lý do nghỉ cũ"
            )
        )
        val missingReasonErr = runCatching {
            DirectEntryContract.buildPrivilegedEditPayload(
                expectedEntryVersion = 3,
                patch = offLeaveReasonPatch,
                reason = "  ",
                baselineEmploymentStatus = "OFF",
                baselineEffectiveDate = "2026-12-01",
                baselineLeaveReason = "Lý do nghỉ cũ"
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals("WORKER_EDIT_REASON_REQUIRED", missingReasonErr.backendCode)

        // Effective date edit on OFF worker also requires reason
        val offDatePatch = JSONObject().put(
            "employment_status",
            DirectEntryContract.buildPrivilegedEditEmploymentStatus(
                status = "OFF",
                effectiveDateUiOrIso = "2026-12-05",
                leaveReason = "Lý do nghỉ cũ",
                baselineStatus = "OFF"
            )
        )
        assertTrue(
            DirectEntryContract.requiresPrivilegedEditReasonForStatusPatch(
                baselineStatus = "OFF",
                baselineEffectiveDate = "2026-12-01",
                patch = offDatePatch,
                baselineLeaveReason = "Lý do nghỉ cũ"
            )
        )

        // validateDirectEditFormFields flags missing reason when editing leave_reason on OFF baseline
        val offBaseline = WorkerEntryDetail(
            entryId = "11111111-1111-4111-8111-111111111111",
            submissionId = "22222222-2222-4222-8222-222222222222",
            version = 3,
            projectId = "PRJ_A",
            firstWorkDate = "2026-11-01",
            employeeCode = "hrp-2026-000100",
            recruiterId = "33333333-3333-4333-8333-333333333333",
            teamId = "TEAM_01",
            providerType = "hrp",
            laborType = "TEMPORARY",
            laborTypeDisplay = "Thời vụ",
            displayName = "Nguyễn Văn A",
            gender = "MALE",
            dateOfBirth = "1995-01-01",
            nationalId = "001095001234",
            address = "Bắc Ninh",
            phone = "0912345678",
            generalNote = null,
            paymentState = null,
            bankId = null,
            bankName = null,
            accountNumber = null,
            accountHolderName = null,
            employmentStatus = "OFF",
            employmentEffectiveDate = "2026-12-01",
            employmentStatusVersion = 1,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList(),
            employmentLeaveReason = "Lý do cũ"
        )
        val formEditingLeaveReasonOnly = DirectEntryContract.createInitialDirectEditFormInput(offBaseline, emptyList()).copy(
            employmentLeaveReason = "Lý do mới đã sửa",
            reason = ""
        )
        val errors = DirectEntryContract.validateDirectEditFormFields(offBaseline, formEditingLeaveReasonOnly)
        assertTrue("Expected reason field error when editing OFF leave_reason", errors.containsKey("reason"))

        val formWithReason = formEditingLeaveReasonOnly.copy(reason = "Điều chỉnh theo biên bản nghỉ việc")
        assertFalse(DirectEntryContract.validateDirectEditFormFields(offBaseline, formWithReason).containsKey("reason"))

        // Non-OFF status payload MUST omit leave_reason completely (never JSONObject.NULL)
        val onObj = DirectEntryContract.buildPrivilegedEditEmploymentStatus("ON", "2026-12-05", "ignored", baselineStatus = null)
        assertFalse(onObj.has("leave_reason"))
        val unconfirmedObj = DirectEntryContract.buildPrivilegedEditEmploymentStatus("UNCONFIRMED", "2026-12-05", "ignored", baselineStatus = null)
        assertFalse(unconfirmedObj.has("leave_reason"))
    }

    // =========================================================================
    // Req 5 [P1 #119]: Magic-byte validation + WebP/HEIC transcoding & fail-closed rejection
    // =========================================================================
    @Test
    fun `req5 - DocumentImageCompressor never returns raw WebP or HEIC as image jpeg and transcodes to backend-valid JPEG`() {
        // 1. Real valid JPEG and PNG magic/trailer checks
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val validJpeg = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        val validPng = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        assertTrue(DocumentImageCompressor.isValidBackendJpeg(validJpeg))
        assertFalse(DocumentImageCompressor.isValidBackendPng(validJpeg))
        assertTrue(DocumentImageCompressor.isValidBackendPng(validPng))
        assertFalse(DocumentImageCompressor.isValidBackendJpeg(validPng))

        // 2. JPEG with OEM MotionPhoto trailer after FF D9 is rejected by strict check and transcoded to clean JPEG
        val jpegWithOemTrailer = validJpeg + "MotionPhoto_Data_Trailer".toByteArray()
        assertFalse(DocumentImageCompressor.isValidBackendJpeg(jpegWithOemTrailer))
        val (cleanedBytes, cleanedMime, _) = DocumentImageCompressor.compressIfImage(
            rawBytes = jpegWithOemTrailer,
            mimeType = "image/jpeg",
            fileName = "camera.jpg"
        )
        assertEquals("image/jpeg", cleanedMime)
        assertTrue(DocumentImageCompressor.isValidBackendJpeg(cleanedBytes))

        // 3. Undecodable WebP / HEIC stub bytes MUST NEVER fall back to returning raw bytes labeled image/jpeg
        val fakeWebpStub = "RIFF\u0020\u0000\u0000\u0000WEBPVP8 ".toByteArray() + ByteArray(24) { 0x11 }
        assertNull(DocumentImageCompressor.detectValidBackendImageMime(fakeWebpStub))
        val webpErr = runCatching {
            DocumentImageCompressor.compressIfImage(
                rawBytes = fakeWebpStub,
                mimeType = "image/jpeg",
                fileName = "receipt.webp",
                bitmapDecoder = { _, _ -> null }
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals(422, webpErr.statusCode)
        assertEquals("DOCUMENT_CONTENT_INVALID", webpErr.backendCode)

        val fakeHeicStub = byteArrayOf(0x00, 0x00, 0x00, 0x18) + "ftypheic".toByteArray() + ByteArray(24) { 0x22 }
        assertNull(DocumentImageCompressor.detectValidBackendImageMime(fakeHeicStub))
        val heicErr = runCatching {
            DocumentImageCompressor.compressIfImage(
                rawBytes = fakeHeicStub,
                mimeType = "image/jpeg",
                fileName = "photo.heic",
                bitmapDecoder = { _, _ -> null }
            )
        }.exceptionOrNull() as BackendApiException
        assertEquals(422, heicErr.statusCode)
        assertEquals("DOCUMENT_CONTENT_INVALID", heicErr.backendCode)

        // 4. Decodable WebP/HEIC bytes (even when raw size < transcoded JPEG!) MUST always be transcoded to valid JPEG (FF D8 FF ... FF D9)
        val (transcodedWebpBytes, transcodedWebpMime, transcodedWebpName) = DocumentImageCompressor.compressIfImage(
            rawBytes = fakeWebpStub,
            mimeType = "image/jpeg",
            fileName = "handover.webp",
            bitmapDecoder = { _, _ -> Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888) }
        )
        assertEquals("image/jpeg", transcodedWebpMime)
        assertEquals("handover.jpg", transcodedWebpName)
        assertTrue("Transcoded WebP MUST be valid backend JPEG", DocumentImageCompressor.isValidBackendJpeg(transcodedWebpBytes))
        assertTrue(
            "Even when raw WebP is much smaller than JPEG, output MUST be transcoded JPEG rather than raw WebP",
            transcodedWebpBytes.size > fakeWebpStub.size
        )
    }

    // =========================================================================
    // Req 6 [#071, #116/#121/#124, #041/#115, #059/#073]
    // =========================================================================
    @Test
    fun `req6 - attach EXISTING_EPISODE null entry_id, 6-digit microsecond timestamps, optNullableString, and PR104-106 error codes`() = runBlocking {
        val workerId = "11111111-1111-4111-8111-111111111111"

        // #071: EXISTING_EPISODE with visible=false and null entry_id/employee_code/submission_id
        val hiddenAttach = DirectEntryContract.parseAttachProjectResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "outcome": "EXISTING_EPISODE",
                  "created": false,
                  "replayed": false,
                  "worker_id": "$workerId",
                  "worker_code": "NLD-0000001",
                  "entry_id": null,
                  "employee_code": null,
                  "submission_id": null,
                  "submission_state": "DRAFT",
                  "project_id": "PRJ_A",
                  "first_work_date": "2026-12-13",
                  "visible": false
                }
                """.trimIndent()
            )
        )
        assertEquals("EXISTING_EPISODE", hiddenAttach.outcome)
        assertFalse(hiddenAttach.visible)
        assertNull(hiddenAttach.entryId)
        assertNull(hiddenAttach.employeeCode)
        assertNull(hiddenAttach.submissionId)

        // CREATED with null entry_id still fails closed
        assertTrue(
            runCatching {
                DirectEntryContract.parseAttachProjectResponse(
                    JSONObject("""{"ok":true,"outcome":"CREATED","worker_id":"$workerId","entry_id":null,"visible":true}""")
                )
            }.isFailure
        )

        // #116/#121/#124: PostgreSQL 6-digit microsecond ISO timestamps in Vietnam TZ (+07:00)
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13T04:55:33.123456Z"))
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13T04:55:33.123456+00:00"))
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13T11:55:33.987654+07:00"))
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13T04:55:33.5Z"))
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13T04:55:33Z"))
        assertEquals("13/12/2026 11:55", SalaryAdvanceContract.formatDateTimeVi("2026-12-13 04:55:33.123456+00"))

        // #041/#115: JSON null must NEVER produce literal "null" on catalog personnel_code or salary advance fields
        val catalog = DirectEntryContract.parseCatalogResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "catalog": {
                    "effective_date": "2026-12-13",
                    "projects": [{"project_id":"PRJ_A","display_name":"Dự án A"}],
                    "recruiters": [{"recruiter_id":"$workerId","display_name":"Nguyễn HR","personnel_code":null,"provider_type":"hrp","label":null}],
                    "banks": [],
                    "labor_types": []
                  }
                }
                """.trimIndent()
            )
        )
        assertEquals("", catalog.recruiters.single().personnelCode)
        assertEquals("Nguyễn HR", catalog.recruiters.single().label)

        val saWorkers = SalaryAdvanceContract.parseWorkerListResponse(
            JSONObject(
                """
                {
                  "project_id": "PRJ_A",
                  "has_more": false,
                  "next_cursor": null,
                  "workers": [{
                    "worker_entry_id": "$workerId",
                    "employee_code": "hrp-2026-000101",
                    "display_name": "Lê Văn B",
                    "first_work_date": "2026-12-01",
                    "provider_type": "hrp",
                    "recruiter_display_name": null,
                    "recruiter_code": null,
                    "bank_ineligible_reason": null,
                    "bank_account": {
                      "has_bank_account": false,
                      "bank_id": null,
                      "institution_name": null,
                      "account_number": null,
                      "account_number_masked": null,
                      "account_holder_name": null,
                      "is_self_owned": false
                    }
                  }]
                }
                """.trimIndent()
            )
        )
        val w = saWorkers.workers.single()
        assertNull(saWorkers.nextCursor)
        assertNull(w.recruiterDisplayName)
        assertNull(w.recruiterCode)
        assertNull(w.bankIneligibleReason)
        assertNull(w.bankAccount?.bankId)
        assertNull(w.bankAccount?.institutionName)
        assertNull(w.bankAccount?.accountNumber)
        assertNull(w.bankAccount?.accountNumberMasked)
        assertNull(w.bankAccount?.accountHolderName)

        // #059/#073: All 8 PR #104-#106 error codes mapped cleanly & business 409s NEVER overwritten by generic OCC copy
        val expectedMapped = listOf(
            Triple("LOAN_ZERO_KPI_RECRUITER_LOCKED", 400, "0 công"),
            Triple("INTAKE_PENDING_CANNOT_OFFBOARD", 409, "tiếp nhận"),
            Triple("WORKER_EXPORT_ROW_LIMIT_EXCEEDED", 422, "10.000"),
            Triple("WORKER_CLOSED_EPISODE_OVERLAP", 409, "trùng"),
            Triple("WORKER_ACTIVE_EPISODE_EXISTS", 409, "đang hoạt động"),
            Triple("WORKER_EPISODE_REOPEN_FORBIDDEN", 409, "mở lại"),
            Triple("RECRUITMENT_POST_ACTOR_PHONE_REQUIRED", 400, "Số điện thoại trong Hồ sơ cá nhân"),
            Triple("WORKER_EDIT_REASON_REQUIRED", 400, "lý do")
        )
        for ((code, status, expectedFragment) in expectedMapped) {
            val mapped = BackendHttpClient.mapHttpError(status, code, null)
            assertEquals(code, mapped.backendCode)
            assertTrue("Expected '$expectedFragment' in mapped message for $code, got='${mapped.message}'", mapped.message.contains(expectedFragment))
            assertFalse("Business code $code must NOT fall back to generic OCC conflict copy", mapped.message.contains("xung đột phiên bản"))
        }
        assertEquals(
            "Bạn cần cập nhật Số điện thoại trong Hồ sơ cá nhân trước khi đăng tin tuyển dụng.",
            RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_ACTOR_PHONE_REQUIRED")
        )
    }

    // =========================================================================
    // Req 7 [Version Headers]: X-App-Version / X-App-Build / X-App-Id on BI only; stripped on R2 PUT & 302 redirect
    // =========================================================================
    @Test
    fun `req7 - BI requests include X-App headers while externalStorageHttpClient and 302 cross-origin redirect strip Cookie and X-App headers`() = runBlocking {
        val biServer = MockWebServer()
        val r2Server = MockWebServer()
        biServer.start()
        r2Server.start()
        cleanupActions.add { runCatching { r2Server.shutdown() } }

        val repo = newTestRepository(biServer)

        // Seed session cookie on BI host
        val sidCookie = Cookie.Builder()
            .name("mini_bi_sid")
            .value("top_secret_sid")
            .hostOnlyDomain(biServer.hostName)
            .path("/")
            .expiresAt(System.currentTimeMillis() + 3_600_000L)
            .build()
        repo.cookieJar.saveFromResponse(biServer.url("/api/auth/session"), listOf(sidCookie))

        // 1. Direct BI JSON request -> carries X-App-Version, X-App-Build, X-App-Id & Cookie
        biServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        repo.httpClient.getJson("/api/auth/session")
        val biReq = biServer.takeRequest()
        assertEquals(BuildConfig.VERSION_NAME, biReq.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), biReq.getHeader("X-App-Build"))
        assertEquals("vn.hrpartner.bi", biReq.getHeader("X-App-Id"))
        assertTrue(
            "X-App-Version must match release convention 1.0.<N>.<DDMMYYYY>, got=${biReq.getHeader("X-App-Version")}",
            Regex("""^\d+\.\d+\.\d+\.\d{8}$""").matches(biReq.getHeader("X-App-Version").orEmpty())
        )
        assertTrue(
            "X-App-Build must be >= 62, got=${biReq.getHeader("X-App-Build")}",
            (biReq.getHeader("X-App-Build")?.toIntOrNull() ?: 0) >= 62
        )
        assertTrue(biReq.getHeader("Cookie").orEmpty().contains("mini_bi_sid=top_secret_sid"))

        // 2. Presigned R2 PUT via externalStorageHttpClient -> ZERO X-App-*, Cookie, Origin, Authorization
        r2Server.enqueue(MockResponse().setResponseCode(200))
        repo.httpClient.putBinaryToSignedUrl(
            signedUrl = r2Server.url("/bucket/evidence.jpg?X-Amz-Signature=abc").toString(),
            headers = mapOf("Content-Type" to "image/jpeg"),
            bytes = byteArrayOf(1, 2, 3, 4),
            fallbackMimeType = "image/jpeg"
        )
        val r2PutReq = r2Server.takeRequest()
        assertEquals("PUT", r2PutReq.method)
        assertNull(r2PutReq.getHeader("X-App-Version"))
        assertNull(r2PutReq.getHeader("X-App-Build"))
        assertNull(r2PutReq.getHeader("X-App-Id"))
        assertNull(r2PutReq.getHeader("Cookie"))
        assertNull(r2PutReq.getHeader("Origin"))
        assertNull(r2PutReq.getHeader("Authorization"))

        // 3. 302 redirect from BI download endpoint -> external R2 host strips Cookie, Authorization, Origin, X-App-*
        val r2DownloadUrl = r2Server.url("/bucket/doc.pdf?X-Amz-Signature=xyz").toString()
        biServer.enqueue(
            MockResponse()
                .setResponseCode(302)
                .addHeader("Location", r2DownloadUrl)
        )
        r2Server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/pdf")
                .setBody("%PDF-1.4")
        )

        val (downloadedBytes, contentType) = repo.httpClient.getBinary("/api/direct-entry/entries/e1/documents/d1/download")
        assertEquals("application/pdf", contentType)
        assertEquals("%PDF-1.4", String(downloadedBytes))

        val biHop = biServer.takeRequest()
        assertEquals(BuildConfig.VERSION_NAME, biHop.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), biHop.getHeader("X-App-Build"))
        assertEquals("vn.hrpartner.bi", biHop.getHeader("X-App-Id"))
        assertTrue(biHop.getHeader("Cookie").orEmpty().contains("mini_bi_sid=top_secret_sid"))

        val r2Hop = r2Server.takeRequest()
        assertNull("Redirected external host MUST NOT receive Cookie", r2Hop.getHeader("Cookie"))
        assertNull("Redirected external host MUST NOT receive Authorization", r2Hop.getHeader("Authorization"))
        assertNull("Redirected external host MUST NOT receive Origin", r2Hop.getHeader("Origin"))
        assertNull("Redirected external host MUST NOT receive X-App-Version", r2Hop.getHeader("X-App-Version"))
        assertNull("Redirected external host MUST NOT receive X-App-Build", r2Hop.getHeader("X-App-Build"))
        assertNull("Redirected external host MUST NOT receive X-App-Id", r2Hop.getHeader("X-App-Id"))
    }
}
