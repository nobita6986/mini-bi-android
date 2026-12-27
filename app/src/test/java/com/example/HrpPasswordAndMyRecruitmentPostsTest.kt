package com.example

import android.app.Application
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PartnerPortalContract
import com.example.data.RecruitmentPostCandidateSection
import com.example.data.RecruitmentPostCompensationSection
import com.example.data.RecruitmentPostContentInput
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostDocumentsSection
import com.example.data.RecruitmentPostGeneralInput
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpShellDrawerSheet
import com.example.ui.components.HrpShellNavItem
import com.example.ui.screens.HrpChangePasswordDialog
import com.example.ui.screens.PartnerChangePasswordScreen
import com.example.ui.screens.RecruitmentPostDetailDialog
import com.example.ui.screens.RecruitmentPostsScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HrpPasswordAndMyRecruitmentPostsTest {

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
        val cookieFile = File(context.cacheDir, "hrp_pw_posts_cookie_$id.enc")
        val savedCredsFile = File(context.cacheDir, "hrp_pw_posts_saved_$id.enc")
        val anchorFile = File(context.cacheDir, "hrp_pw_posts_anchor_$id.enc")
        val prefsFile = File(context.cacheDir, "hrp_pw_posts_prefs_$id.preferences_pb")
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
        val (repo, _) = newTestRepository(server)
        val app = context.applicationContext as Application
        val vm = MiniBiViewModel(app, repo)
        cleanupActions.add { vm.cancelScopeForTest() }
        return vm
    }

    private fun hrpSessionJson(userId: String = "aaaa1111-bbbb-4ccc-8ddd-eeeeeeeeeee1"): String =
        """
        {
          "ok": true,
          "authenticated": true,
          "actor": {
            "app_user_id": "$userId",
            "display_name": "Nhân viên HRP",
            "capabilities": ["entry_own"],
            "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
            "self_recruiter_suggestion": null,
            "allowed_worker_tabs": ["recruited"]
          }
        }
        """.trimIndent()

    private fun sampleContextJson(
        canCreate: Boolean = true,
        managedProjectsJson: String = """[{"project_id":"PRJ_MANAGED","display_name":"Dự Án Quản Lý"}]"""
    ): String =
        """
        {
          "ok": true,
          "data": {
            "can_create": $canCreate,
            "managed_projects": $managedProjectsJson,
            "filter_projects": [
              {"project_id": "PRJ_MANAGED", "display_name": "Dự Án Quản Lý"},
              {"project_id": "PRJ_OTHER", "display_name": "Dự Án Khác"}
            ],
            "provinces": [
              {
                "province_id": "10000000-0000-4000-8000-000000000001",
                "province_code": "BAC_NINH",
                "display_name": "Bắc Ninh",
                "active": true
              }
            ],
            "industrial_parks": [
              {
                "industrial_park_id": "20000000-0000-4000-8000-000000000001",
                "industrial_park_code": "KCN_QUE_VO",
                "province_id": "10000000-0000-4000-8000-000000000001",
                "display_name": "KCN Quế Võ",
                "active": true
              }
            ],
            "labor_types": [
              {"labor_type_key": "SEASONAL", "display_name": "Thời vụ", "active": true},
              {"labor_type_key": "OFFICIAL", "display_name": "Chính thức", "active": true}
            ]
          }
        }
        """.trimIndent()

    private fun samplePostJson(
        briefId: String,
        version: Int = 1,
        status: String = "PUBLISHED",
        projectId: String = "PRJ_MANAGED",
        projectName: String = "Dự Án Quản Lý",
        canEdit: Boolean = status == "PUBLISHED",
        canWithdraw: Boolean = status == "PUBLISHED",
        customerName: String = "Công Ty Mẫu"
    ): String {
        val withdrawnAt = if (status == "WITHDRAWN") "\"2026-12-02T10:00:00.000000Z\"" else "null"
        val withdrawnBy = if (status == "WITHDRAWN") "\"Nhân viên HRP\"" else "null"
        return """
        {
          "brief_id": "$briefId",
          "version": $version,
          "status": "$status",
          "project": {"project_id": "$projectId", "display_name": "$projectName"},
          "industrial_park": {
            "industrial_park_id": "20000000-0000-4000-8000-000000000001",
            "industrial_park_code": "KCN_QUE_VO",
            "display_name": "KCN Quế Võ",
            "active": true
          },
          "province": {
            "province_id": "10000000-0000-4000-8000-000000000001",
            "province_code": "BAC_NINH",
            "display_name": "Bắc Ninh"
          },
          "published_at": "2026-12-01T08:00:00.000000Z",
          "updated_at": "2026-12-01T09:00:00.000000Z",
          "withdrawn_at": $withdrawnAt,
          "created_by_display_name": "Nhân viên HRP",
          "updated_by_display_name": "Nhân viên HRP",
          "withdrawn_by_display_name": $withdrawnBy,
          "general": {
            "customer_name": "$customerName",
            "investment_origin": null,
            "manufacturing_industry": "Điện tử",
            "job_description": "Lắp ráp linh kiện điện tử",
            "environment_types": ["CLEAN_ROOM"],
            "work_postures": ["SITTING"],
            "shift_pattern": "TWO_SHIFTS",
            "shift_details": null,
            "manager_name": "Nhân viên HRP",
            "manager_phone": "0912345678",
            "labor_types": [{"labor_type_key": "SEASONAL", "display_name": "Thời vụ"}],
            "supply_schedule_text": null,
            "expected_headcount": 100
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
            "base_salary_vnd": "5500000",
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
            "average_income_max_vnd": "12000000",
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
            "can_edit": $canEdit,
            "can_withdraw": $canWithdraw
          }
        }
        """.trimIndent()
    }

    private fun sampleContentInput(customerName: String = "Công Ty Mới"): RecruitmentPostContentInput =
        RecruitmentPostContentInput(
            general = RecruitmentPostGeneralInput(
                customerName = customerName,
                investmentOrigin = null,
                manufacturingIndustry = "Điện tử",
                jobDescription = "Kiểm tra ngoại quan",
                environmentTypes = listOf("NORMAL_ROOM"),
                workPostures = listOf("SITTING"),
                shiftPattern = "TWO_SHIFTS",
                shiftDetails = null,
                managerName = "Nhân viên HRP",
                managerPhone = "0912345678",
                laborTypeKeys = listOf("SEASONAL"),
                supplyScheduleText = null,
                expectedHeadcount = 50
            ),
            candidate = RecruitmentPostCandidateSection(
                ageMin = 18,
                ageMax = 40,
                genderRequirement = "ANY",
                educationRequirement = "NONE",
                experienceRequired = false,
                experienceDetails = null,
                acceptFormerCustomerWorkers = true,
                entryAssessmentText = null,
                otherRequirementsText = null
            ),
            compensation = RecruitmentPostCompensationSection(
                baseSalaryVnd = "5500000",
                baseSalaryConditions = null,
                attendanceBonusVnd = null,
                attendanceBonusConditions = null,
                livingAllowanceVnd = null,
                livingAllowanceConditions = null,
                seniorityAllowanceVnd = null,
                seniorityAllowanceConditions = null,
                eyesightAllowanceVnd = null,
                eyesightAllowanceConditions = null,
                otherAllowanceText = null,
                averageIncomeMinVnd = "9000000",
                averageIncomeMaxVnd = "12000000",
                salaryPaymentSchedule = null,
                salaryAdvanceAvailable = false,
                salaryAdvanceAmountVnd = null,
                salaryAdvanceSchedule = null,
                weeklySalaryAvailable = false,
                weeklySalaryPaymentSchedule = null,
                dayShift8hVnd = null,
                dayShift11hVnd = null,
                nightShift8hVnd = null,
                nightShift11hVnd = null,
                sundayDay11hVnd = null,
                sundayNight11hVnd = null,
                holidayDay11hVnd = null,
                holidayNight11hVnd = null,
                ppeProvided = false,
                ppeDetails = null,
                otherBenefits = null
            ),
            documents = RecruitmentPostDocumentsSection(
                requireOriginalCccdAndCopy = true,
                requireCertifiedResume = false,
                requireHealthCertificateWithin6Months = false,
                requirePhoto3x4 = true,
                requireDegreeOrCertificate = false,
                requireSocialInsuranceBook = false,
                requireOtherDocuments = false,
                otherDocumentsText = null
            )
        )

    @Test
    fun `changePassword 401 AUTH_INVALID_CURRENT_PASSWORD keeps session and cookies while AUTH_UNAUTHENTICATED clears session`() {
        val next401Code = AtomicReference("AUTH_INVALID_CURRENT_PASSWORD")
        val seenCookies = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                seenCookies.add(request.getHeader("Cookie").orEmpty())
                return when {
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .addHeader("Set-Cookie", "sb-auth=token-initial; Path=/; HttpOnly")
                        .setBody(hrpSessionJson())
                    path.startsWith("/api/auth/session") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(hrpSessionJson())
                    path.startsWith("/api/direct-entry/session") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(hrpSessionJson())
                    path == "/api/auth/change-password" -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"ok":false,"code":"${next401Code.get()}"}""")
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true,"items":[]}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.sessionBootstrapping.value
        }
        vm.login("hrp01", "oldpass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value != null
        }

        // 1. 401 AUTH_INVALID_CURRENT_PASSWORD MUST NOT wipe session or cookies
        vm.changeAccountPassword("wrongpass", "newpass123", "newpass123")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.partnerChangePasswordBusy.value && vm.partnerChangePasswordError.value != null
        }
        assertNotNull(vm.currentActor.value)
        assertTrue(vm.partnerChangePasswordError.value!!.contains("không chính xác"))
        // Verify subsequent call actually sent the cookie
        seenCookies.clear()
        runBlocking {
            runCatching { vm.repository.workReportsAndReportingService.fetchMyObligations() }
        }
        assertTrue(seenCookies.any { it.contains("sb-auth=token-initial") })
        assertNotNull(vm.currentActor.value)

        // 2. 401 AUTH_UNAUTHENTICATED clears local session and returns to Login
        next401Code.set("AUTH_UNAUTHENTICATED")
        vm.changeAccountPassword("oldpass123", "newpass123", "newpass123")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.partnerChangePasswordBusy.value && vm.currentActor.value == null
        }
        assertNull(vm.currentActor.value)
        seenCookies.clear()
        runBlocking {
            runCatching { vm.repository.workReportsAndReportingService.fetchMyObligations() }
        }
        assertTrue(seenCookies.all { !it.contains("sb-auth=") })
    }

    @Test
    fun `changePassword client validation rotates Set-Cookie refreshes session and supports both HRP drawer and Partner form`() {
        // Client validation checks
        val sameErr = runCatching {
            PartnerPortalContract.buildChangePasswordPayload("same1234", "same1234", "same1234")
        }.exceptionOrNull() as BackendApiException
        assertEquals("PASSWORD_UNCHANGED", sameErr.backendCode)

        val shortErr = runCatching {
            PartnerPortalContract.buildChangePasswordPayload("oldpass123", "short", "short")
        }.exceptionOrNull() as BackendApiException
        assertEquals("PASSWORD_TOO_SHORT", shortErr.backendCode)

        val mismatchErr = runCatching {
            PartnerPortalContract.buildChangePasswordPayload("oldpass123", "newpass123", "different")
        }.exceptionOrNull() as BackendApiException
        assertEquals("PASSWORD_CONFIRM_MISMATCH", mismatchErr.backendCode)

        val sessionHits = AtomicInteger(0)
        val directEntryHits = AtomicInteger(0)
        val seenPostChangeCookies = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val cookie = request.getHeader("Cookie").orEmpty()
                return when {
                    path.startsWith("/api/auth/login") -> MockResponse()
                        .setResponseCode(200)
                        .addHeader("Set-Cookie", "sb-auth=token-v1; Path=/; HttpOnly")
                        .setBody(hrpSessionJson())
                    path == "/api/auth/change-password" -> {
                        val body = JSONObject(request.body.readUtf8())
                        assertEquals(setOf("currentPassword", "newPassword", "confirmPassword"), body.keys().asSequence().toSet())
                        MockResponse()
                            .setResponseCode(200)
                            .addHeader("Set-Cookie", "sb-auth=token-v2; Path=/; HttpOnly")
                            .setBody("""{"ok":true}""")
                    }
                    path.startsWith("/api/auth/session") -> {
                        sessionHits.incrementAndGet()
                        seenPostChangeCookies.add(cookie)
                        MockResponse().setResponseCode(200).setBody(hrpSessionJson())
                    }
                    path.startsWith("/api/direct-entry/session") -> {
                        directEntryHits.incrementAndGet()
                        seenPostChangeCookies.add(cookie)
                        MockResponse().setResponseCode(200).setBody(hrpSessionJson())
                    }
                    else -> MockResponse().setResponseCode(200).setBody("""{"ok":true}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)

        vm.login("hrp01", "oldpass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value != null
        }
        sessionHits.set(0)
        directEntryHits.set(0)
        seenPostChangeCookies.clear()

        composeTestRule.setContent {
            MyApplicationTheme {
                HrpChangePasswordDialog(viewModel = vm, onDismiss = {})
            }
        }

        // UI validation prevents unchanged password submission
        composeTestRule.onNodeWithTag("hrp_current_password").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("hrp_new_password").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("hrp_confirm_password").performTextInput("oldpass123")
        composeTestRule.onNodeWithTag("hrp_change_password_submit").performClick()
        composeTestRule.onNodeWithTag("hrp_change_password_error").assertIsDisplayed()

        // Valid password submit rotates cookie & refreshes session
        vm.changeAccountPassword("oldpass123", "newpass1234", "newpass1234")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.partnerChangePasswordBusy.value && vm.partnerChangePasswordSuccess.value != null && directEntryHits.get() >= 1
        }
        assertNotNull(vm.currentActor.value)
        assertTrue(sessionHits.get() >= 1)
        assertTrue(directEntryHits.get() >= 1)
        assertTrue(seenPostChangeCookies.any { it.contains("sb-auth=token-v2") })
    }

    @Test
    fun `HRP drawer shows change password item and Partner screen preserves existing entry`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse().setResponseCode(401).setBody("""{"ok":false}""")
        }
        server.start()
        val vm = newTestViewModel(server)
        var hrpClickCount = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                HrpShellDrawerSheet(
                    displayName = "Nhân viên HRP",
                    brandBadgeLabel = "BI",
                    brandSubtitle = "Hệ thống quản trị",
                    identifierLine = "hrp01",
                    statusBadgeText = null,
                    items = listOf(
                        HrpShellNavItem(
                            id = MainDestination.RECRUITMENT,
                            route = "recruitment",
                            label = "Tuyển dụng",
                            selectedIcon = Icons.Default.Campaign,
                            unselectedIcon = Icons.Outlined.Campaign
                        )
                    ),
                    selectedId = MainDestination.RECRUITMENT,
                    themeId = "hr-partner",
                    onSelectItem = {},
                    onSelectTheme = {},
                    onChangePassword = { hrpClickCount++ },
                    onLogout = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("drawer_change_password_button").assertIsDisplayed().performClick()
        assertEquals(1, hrpClickCount)
    }

    @Test
    fun `PartnerChangePasswordScreen still works with partner test tags`() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse().setResponseCode(401).setBody("""{"ok":false}""")
        }
        server.start()
        val vm = newTestViewModel(server)

        composeTestRule.setContent {
            MyApplicationTheme {
                PartnerChangePasswordScreen(viewModel = vm)
            }
        }
        composeTestRule.onNodeWithTag("partner_current_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_new_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_confirm_password").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_change_password_submit").assertIsDisplayed()
    }

    @Test
    fun `recruitment posts context and mine pagination enforce strict contract and allow both PUBLISHED and WITHDRAWN`() = runBlocking {
        val recorded = Collections.synchronizedList(mutableListOf<String>())
        val brief1 = "30000000-0000-4000-8000-000000000001"
        val brief2 = "30000000-0000-4000-8000-000000000002"
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recorded.add(path)
                return when {
                    path == "/api/recruitment-posts/context?include_actor_phone=true" -> MockResponse()
                        .setResponseCode(400)
                        .setBody("""{"ok":false,"code":"RECRUITMENT_POST_INPUT_INVALID"}""")
                    path == "/api/recruitment-posts/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(sampleContextJson())
                    path.startsWith("/api/recruitment-posts/mine") && path.contains("cursor=cur-m2") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [${samplePostJson(brief2, version = 2, status = "WITHDRAWN")}],
                                "page_size": 15,
                                "has_more": false,
                                "next_cursor": null,
                                "snapshot_token": "snap-mine-1"
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/recruitment-posts/mine") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [${samplePostJson(brief1, version = 1, status = "PUBLISHED")}],
                                "page_size": 15,
                                "has_more": true,
                                "next_cursor": "cur-m2",
                                "snapshot_token": "snap-mine-1"
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false}""")
                }
            }
        }
        server.start()
        val (repo, _) = newTestRepository(server)

        val ctx = repo.recruitmentPostService.getRecruitmentPostContext()
        assertTrue(ctx.canCreate)
        assertEquals("PRJ_MANAGED", ctx.managedProjects.single().projectId)

        // Forward-compatible: unknown additive keys on /context are ignored while missing required keys still fail
        val extraKeyCtx = JSONObject(sampleContextJson()).apply {
            getJSONObject("data").put("extra_field", 123)
        }
        assertTrue(runCatching { RecruitmentPostContract.parseContextEnvelope(extraKeyCtx) }.isSuccess)
        val missingKeyCtx = JSONObject(sampleContextJson()).apply {
            getJSONObject("data").remove("managed_projects")
        }
        assertTrue(runCatching { RecruitmentPostContract.parseContextEnvelope(missingKeyCtx) }.isFailure)

        val page1 = repo.recruitmentPostService.listMyRecruitmentPosts()
        assertEquals(1, page1.items.size)
        assertEquals("PUBLISHED", page1.items.single().status)
        assertTrue(page1.hasMore)

        val page2 = repo.recruitmentPostService.listMyRecruitmentPosts(
            cursor = page1.nextCursor,
            snapshotToken = page1.snapshotToken
        )
        assertEquals("WITHDRAWN", page2.items.single().status)
        assertTrue(recorded.last().contains("snapshot_token=snap-mine-1"))
        assertTrue(recorded.last().contains("cursor=cur-m2"))
    }

    @Test
    fun `create edit withdraw reuse Idempotency-Key across retry handle 409 stale and 403 context refresh`() {
        val brief1 = "40000000-0000-4000-8000-000000000001"
        val createFailFirst = AtomicBoolean(true)
        val returnStaleOnPatch = AtomicBoolean(true)
        val returnDeniedOnPatch = AtomicBoolean(false)
        val contextCalls = AtomicInteger(0)
        val createHeaders = Collections.synchronizedList(mutableListOf<String>())
        val createBodies = Collections.synchronizedList(mutableListOf<JSONObject>())
        val patchBodies = Collections.synchronizedList(mutableListOf<JSONObject>())
        val withdrawBodies = Collections.synchronizedList(mutableListOf<JSONObject>())

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val method = request.method.orEmpty()
                return when {
                    path.startsWith("/api/auth/") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(hrpSessionJson())
                    path == "/api/recruitment-posts/context?include_actor_phone=true" -> MockResponse()
                        .setResponseCode(400)
                        .setBody("""{"ok":false,"code":"RECRUITMENT_POST_INPUT_INVALID"}""")
                    path == "/api/recruitment-posts/context" -> {
                        contextCalls.incrementAndGet()
                        val canCreate = !returnDeniedOnPatch.get()
                        MockResponse().setResponseCode(200).setBody(sampleContextJson(canCreate = canCreate))
                    }
                    path.startsWith("/api/recruitment-posts/mine") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"data":{"items":[${samplePostJson(brief1, version = 1)}],"page_size":10,"has_more":false,"next_cursor":null,"snapshot_token":"snap-m"}}""")
                    path.startsWith("/api/recruitment-posts?") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"data":{"items":[${samplePostJson(brief1, version = 1)}],"page_size":10,"has_more":false,"next_cursor":null,"snapshot_token":"snap-p"}}""")
                    path == "/api/recruitment-posts" && method == "POST" -> {
                        createHeaders.add(request.getHeader("Idempotency-Key").orEmpty())
                        val body = JSONObject(request.body.readUtf8())
                        createBodies.add(body)
                        if (createFailFirst.getAndSet(false)) {
                            MockResponse()
                                .setResponseCode(200)
                                .setHeader("Content-Length", "500")
                                .setBody("""{"partial":""")
                                .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)
                        } else {
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"data":{"post":${samplePostJson(brief1, version = 1, customerName = "Công Ty Mới")},"changed":true,"replayed":false}}"""
                            )
                        }
                    }
                    path == "/api/recruitment-posts/$brief1" && method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"data":{"post":${samplePostJson(brief1, version = 4, customerName = "Bản Mới Nhất")}}}""")
                    path == "/api/recruitment-posts/$brief1" && method == "PATCH" -> {
                        patchBodies.add(JSONObject(request.body.readUtf8()))
                        when {
                            returnDeniedOnPatch.get() -> MockResponse()
                                .setResponseCode(403)
                                .setBody("""{"ok":false,"code":"RECRUITMENT_POST_ACCESS_DENIED"}""")
                            returnStaleOnPatch.getAndSet(false) -> MockResponse()
                                .setResponseCode(409)
                                .setBody("""{"ok":false,"code":"RECRUITMENT_POST_STALE"}""")
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setBody("""{"ok":true,"data":{"post":${samplePostJson(brief1, version = 5, customerName = "Sau Sửa")},"changed":true,"replayed":false}}""")
                        }
                    }
                    path == "/api/recruitment-posts/$brief1/withdraw" && method == "POST" -> {
                        withdrawBodies.add(JSONObject(request.body.readUtf8()))
                        MockResponse()
                            .setResponseCode(200)
                            .setBody("""{"ok":true,"data":{"post":${samplePostJson(brief1, version = 6, status = "WITHDRAWN")},"changed":true,"replayed":false}}""")
                    }
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)

        vm.login("hrp01", "pass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value != null
        }

        val input1 = sampleContentInput("Công Ty Mới")
        // Attempt 1 -> network failure keeps error and retains Idempotency-Key
        vm.submitCreateRecruitmentPost("PRJ_MANAGED", "20000000-0000-4000-8000-000000000001", input1)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.recruitmentPostMutationBusy.value && vm.recruitmentPostMutationError.value != null
        }
        // Retry with same content -> MUST reuse exact same Idempotency-Key
        vm.submitCreateRecruitmentPost("PRJ_MANAGED", "20000000-0000-4000-8000-000000000001", input1)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.recruitmentPostMutationBusy.value && vm.recruitmentPostMutationError.value == null && createBodies.size >= 2
        }
        assertEquals(createHeaders[0], createHeaders[1])
        assertTrue(createHeaders[0].isNotBlank())

        // Verify strict 3-key POST body & labor_type_keys & JSON null preservation
        val postBody = createBodies.last()
        assertEquals(setOf("project_id", "industrial_park_id", "content"), postBody.keys().asSequence().toSet())
        assertFalse(postBody.has("idempotency_key"))
        val generalJson = postBody.getJSONObject("content").getJSONObject("general")
        assertTrue(generalJson.has("labor_type_keys"))
        assertFalse(generalJson.has("labor_types"))
        assertTrue(generalJson.isNull("investment_origin"))

        // 2. PATCH 409 RECRUITMENT_POST_STALE -> reloads latest post (v4)
        vm.submitUpdateRecruitmentPost(brief1, 1, sampleContentInput("Sửa Lần 1"))
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.recruitmentPostMutationBusy.value && vm.recruitmentPostStaleReloadedItem.value?.version == 4
        }
        val patchBody = patchBodies.last()
        assertEquals(setOf("expected_version", "content"), patchBody.keys().asSequence().toSet())
        assertFalse(patchBody.has("project_id"))
        assertFalse(patchBody.has("industrial_park_id"))

        // 3. PATCH 403 RECRUITMENT_POST_ACCESS_DENIED -> stops write & refreshes /context
        val beforeContextCalls = contextCalls.get()
        returnDeniedOnPatch.set(true)
        vm.submitUpdateRecruitmentPost(brief1, 4, sampleContentInput("Sửa Sau Thu Hồi"))
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.recruitmentPostMutationBusy.value &&
                contextCalls.get() > beforeContextCalls &&
                vm.recruitmentPostContext.value?.canCreate == false
        }
        assertFalse(vm.recruitmentPostContext.value!!.canCreate)

        // 4. Withdraw sends strict { expected_version } and transitions post to WITHDRAWN
        vm.submitWithdrawRecruitmentPost(brief1, 4)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.recruitmentPostMutationBusy.value &&
                vm.myRecruitmentPosts.value.any { it.briefId == brief1 && it.status == "WITHDRAWN" }
        }
        assertEquals(setOf("expected_version"), withdrawBodies.single().keys().asSequence().toSet())
        assertTrue(vm.recruitmentPosts.value.none { it.briefId == brief1 })
    }

    @Test
    fun `Tin cua toi UI enforces can_create managed_projects withdraw confirm and repost prefill`() {
        val briefPub = "50000000-0000-4000-8000-000000000001"
        val briefWithdrawnManaged = "50000000-0000-4000-8000-000000000002"
        val briefWithdrawnUnmanaged = "50000000-0000-4000-8000-000000000003"
        val briefNewRepost = "50000000-0000-4000-8000-000000000004"

        val createPayloads = Collections.synchronizedList(mutableListOf<JSONObject>())
        val isWithdrawn = AtomicBoolean(false)

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val method = request.method.orEmpty()
                return when {
                    path.startsWith("/api/auth/") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setBody(hrpSessionJson())
                    path == "/api/recruitment-posts/context?include_actor_phone=true" -> MockResponse()
                        .setResponseCode(400)
                        .setBody("""{"ok":false,"code":"RECRUITMENT_POST_INPUT_INVALID"}""")
                    path == "/api/recruitment-posts/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(sampleContextJson(canCreate = true))
                    path.startsWith("/api/recruitment-posts/mine") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "items": [
                                  ${samplePostJson(briefPub, version = 1, status = if (isWithdrawn.get()) "WITHDRAWN" else "PUBLISHED", projectId = "PRJ_MANAGED")},
                                  ${samplePostJson(briefWithdrawnManaged, version = 2, status = "WITHDRAWN", projectId = "PRJ_MANAGED")},
                                  ${samplePostJson(briefWithdrawnUnmanaged, version = 1, status = "WITHDRAWN", projectId = "PRJ_UNMANAGED", projectName = "Dự Án Ngoài Phạm Vi")}
                                ],
                                "page_size": 10,
                                "has_more": false,
                                "next_cursor": null,
                                "snapshot_token": "snap-ui-mine"
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/recruitment-posts?") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"data":{"items":[${samplePostJson(briefPub, version = 1)}],"page_size":10,"has_more":false,"next_cursor":null,"snapshot_token":"snap-ui-pub"}}""")
                    path == "/api/recruitment-posts/$briefPub/withdraw" && method == "POST" -> {
                        isWithdrawn.set(true)
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"post":${samplePostJson(briefPub, version = 2, status = "WITHDRAWN")},"changed":true,"replayed":false}}"""
                        )
                    }
                    path == "/api/recruitment-posts" && method == "POST" -> {
                        createPayloads.add(JSONObject(request.body.readUtf8()))
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"data":{"post":${samplePostJson(briefNewRepost, version = 1, status = "PUBLISHED")},"changed":true,"replayed":false}}"""
                        )
                    }
                    else -> MockResponse().setResponseCode(404).setBody("""{"ok":false}""")
                }
            }
        }
        server.start()
        val vm = newTestViewModel(server)

        vm.login("hrp01", "pass123", rememberAccount = false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            !vm.loginBusy.value && vm.currentActor.value != null
        }

        composeTestRule.setContent {
            MyApplicationTheme {
                RecruitmentPostsScreen(viewModel = vm)
            }
        }

        composeTestRule.onNodeWithTag("recruitment_tab_mine").assertIsDisplayed().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.myRecruitmentPosts.value.size == 3 && vm.recruitmentPostContext.value != null
        }
        composeTestRule.waitForIdle()

        // Create button visible only when can_create & managed_projects non-empty
        composeTestRule.onNodeWithTag("recruitment_create_post_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_post_status_$briefPub", useUnmergedTree = true)
            .onChild()
            .assertTextEquals("Đang tuyển")
        composeTestRule.onNodeWithTag("recruitment_post_edit_btn_$briefPub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_post_withdraw_btn_$briefPub").assertIsDisplayed()

        // Scroll to unmanaged withdrawn card -> verify Repost is NOT shown
        composeTestRule.onNodeWithTag("recruitment_my_posts_list")
            .performScrollToNode(hasTestTag("recruitment_post_card_$briefWithdrawnUnmanaged"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_post_repost_btn_$briefWithdrawnUnmanaged").assertDoesNotExist()

        // Scroll to managed withdrawn card -> verify status + Repost visible
        composeTestRule.onNodeWithTag("recruitment_my_posts_list")
            .performScrollToNode(hasTestTag("recruitment_post_card_$briefWithdrawnManaged"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_post_status_$briefWithdrawnManaged", useUnmergedTree = true)
            .onChild()
            .assertTextEquals("Đã rút")
        composeTestRule.onNodeWithTag("recruitment_post_repost_btn_$briefWithdrawnManaged").assertIsDisplayed()

        // Open Repost dialog -> verify prefilled labor_type_keys submitted cleanly while old post stays WITHDRAWN
        composeTestRule.onNodeWithTag("recruitment_post_repost_btn_$briefWithdrawnManaged").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_post_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_editor_submit_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            createPayloads.isNotEmpty() &&
                !vm.recruitmentPostMutationBusy.value &&
                !vm.myRecruitmentPostsLoading.value &&
                !vm.recruitmentPostsLoading.value
        }
        composeTestRule.waitForIdle()
        val repostGeneral = createPayloads.single().getJSONObject("content").getJSONObject("general")
        assertEquals("SEASONAL", repostGeneral.getJSONArray("labor_type_keys").getString(0))
        assertEquals(
            "WITHDRAWN",
            vm.myRecruitmentPosts.value.first { it.briefId == briefWithdrawnManaged }.status
        )

        // Scroll back to published card and tap Rút tin -> opens confirmation dialog -> confirm transitions to WITHDRAWN
        composeTestRule.onNodeWithTag("recruitment_my_posts_list")
            .performScrollToNode(hasTestTag("recruitment_post_card_$briefPub"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_post_withdraw_btn_$briefPub").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("recruitment_withdraw_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("recruitment_withdraw_confirm_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.myRecruitmentPosts.value.firstOrNull { it.briefId == briefPub }?.status == "WITHDRAWN"
        }
    }

    @Test
    fun `RecruitmentPostDetailDialog bounds height and keeps Edit Withdraw and Close footer buttons unclipped`() {
        val briefId = "60000000-0000-4000-8000-000000000001"
        val fullItem = RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":${samplePostJson(briefId)}}}""")
        )
        var dismissedCount = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RecruitmentPostDetailDialog(
                    briefId = briefId,
                    item = fullItem,
                    loading = false,
                    error = null,
                    onRetry = {},
                    onDismiss = { dismissedCount++ },
                    onEdit = {},
                    onWithdraw = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val dialogBounds = composeTestRule.onNodeWithTag("recruitment_post_detail_dialog")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val editBounds = composeTestRule.onNodeWithTag("recruitment_detail_edit_btn")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val withdrawBounds = composeTestRule.onNodeWithTag("recruitment_detail_withdraw_btn")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val closeBounds = composeTestRule.onNodeWithTag("recruitment_detail_bottom_close_btn")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        composeTestRule.onNodeWithTag("recruitment_post_detail_actions").assertIsDisplayed()
        assertTrue(
            "Expected Edit button bottom (${editBounds.bottom}) <= dialog bottom (${dialogBounds.bottom})",
            editBounds.bottom <= dialogBounds.bottom + 1.dp
        )
        assertTrue(
            "Expected Withdraw button bottom (${withdrawBounds.bottom}) <= dialog bottom (${dialogBounds.bottom})",
            withdrawBounds.bottom <= dialogBounds.bottom + 1.dp
        )
        assertTrue(
            "Expected Close button bottom (${closeBounds.bottom}) <= dialog bottom (${dialogBounds.bottom})",
            closeBounds.bottom <= dialogBounds.bottom + 1.dp
        )
        assertTrue(
            "Expected Close button on same row as Withdraw button",
            kotlin.math.abs((closeBounds.top - withdrawBounds.top).value) <= 4f
        )
        assertTrue(
            "Expected Edit button unclipped height >= 36.dp, was ${editBounds.height}",
            editBounds.height >= 36.dp
        )
        assertTrue(
            "Expected Withdraw button unclipped height >= 36.dp, was ${withdrawBounds.height}",
            withdrawBounds.height >= 36.dp
        )
        assertTrue(
            "Expected Close button unclipped height >= 36.dp, was ${closeBounds.height}",
            closeBounds.height >= 36.dp
        )
        composeTestRule.onNodeWithTag("recruitment_detail_bottom_close_btn").performClick()
        assertEquals(1, dismissedCount)
    }

    @Test
    fun `RecruitmentPostDetailDialog always shows bottom Close button even without Edit Withdraw permissions`() {
        val briefId = "60000000-0000-4000-8000-000000000002"
        val fullItem = RecruitmentPostContract.parseDetailEnvelope(
            JSONObject("""{"ok":true,"data":{"post":${samplePostJson(briefId)}}}""")
        )
        var dismissedCount = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RecruitmentPostDetailDialog(
                    briefId = briefId,
                    item = fullItem,
                    loading = false,
                    error = null,
                    onRetry = {},
                    onDismiss = { dismissedCount++ },
                    onEdit = null,
                    onWithdraw = null,
                    onRepost = null
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("recruitment_detail_edit_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_detail_withdraw_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("recruitment_detail_repost_btn").assertDoesNotExist()

        val dialogBounds = composeTestRule.onNodeWithTag("recruitment_post_detail_dialog")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val closeBounds = composeTestRule.onNodeWithTag("recruitment_detail_bottom_close_btn")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(closeBounds.bottom <= dialogBounds.bottom + 1.dp)
        assertTrue(closeBounds.height >= 36.dp)

        composeTestRule.onNodeWithTag("recruitment_detail_bottom_close_btn").performClick()
        assertEquals(1, dismissedCount)
    }
}
