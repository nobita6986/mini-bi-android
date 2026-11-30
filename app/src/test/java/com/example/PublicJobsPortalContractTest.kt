package com.example

import com.example.data.HrpCompanyProfileData
import com.example.data.PublicJobsApiException
import com.example.data.PublicJobsContract
import com.example.data.PublicJobsPortalService
import com.example.data.PublicJobsQuery
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PublicJobsPortalContractTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun sampleJobJson(
        briefId: String = "11111111-1111-4111-8111-111111111111",
        slugPrefix: String = "cong-ty-tnhh-luxshare-ict",
        customerName: String = "Công ty TNHH Luxshare ICT",
        provinceCode: String = "BG",
        provinceName: String = "Bắc Giang",
        industrialParkCode: String = "BG_QUANG_CHAU",
        industrialParkName: String = "KCN Quang Châu",
        salaryAdvanceAvailable: Boolean = true,
        extraRootKeyValue: Pair<String, Any>? = null,
        extraGeneralKeyValue: Pair<String, Any>? = null
    ): String {
        val publicSlug = "$slugPrefix-$briefId"
        val extraRoot = extraRootKeyValue?.let { (k, v) ->
            val rendered = if (v is String) "\"$v\"" else v.toString()
            """, "$k": $rendered"""
        }.orEmpty()
        val extraGeneral = extraGeneralKeyValue?.let { (k, v) ->
            val rendered = if (v is String) "\"$v\"" else v.toString()
            """, "$k": $rendered"""
        }.orEmpty()
        val advAmount = if (salaryAdvanceAvailable) "\"1000000\"" else "null"
        val advSchedule = if (salaryAdvanceAvailable) "\"Thứ 6 hàng tuần\"" else "null"

        return """
            {
              "id": "$briefId",
              "brief_id": "$briefId",
              "public_slug": "$publicSlug",
              "version": 3,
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
                "environment_types": ["CLEAN_ROOM", "NORMAL_ROOM"],
                "work_postures": ["SITTING", "STANDING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca ngày 08:00-20:00, ca đêm 20:00-08:00",
                "labor_types": [
                  {"labor_type_key": "THOI_VU", "display_name": "Thời vụ"},
                  {"labor_type_key": "CHINH_THUC", "display_name": "Chính thức"}
                ],
                "supply_schedule_text": "Phỏng vấn hàng ngày",
                "expected_headcount": 120$extraGeneral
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
                "entry_assessment_text": "Test thị lực cơ bản",
                "other_requirements_text": "Chăm chỉ, chịu khó"
              },
              "compensation": {
                "base_salary_vnd": "8500000",
                "base_salary_conditions": "Đủ 26 công/tháng",
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": "Không nghỉ không phép",
                "living_allowance_vnd": "300000",
                "living_allowance_conditions": "Hỗ trợ nhà trọ",
                "seniority_allowance_vnd": null,
                "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": "200000",
                "eyesight_allowance_conditions": "Bộ phận kính hiển vi",
                "other_allowance_text": "Phụ cấp phòng sạch 300.000 đ",
                "average_income_min_vnd": "9500000",
                "average_income_max_vnd": "14500000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": $salaryAdvanceAvailable,
                "salary_advance_amount_vnd": $advAmount,
                "salary_advance_schedule": $advSchedule,
                "weekly_salary_available": false,
                "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": "280000",
                "day_shift_11h_vnd": "410000",
                "night_shift_8h_vnd": "340000",
                "night_shift_11h_vnd": "490000",
                "sunday_day_11h_vnd": "580000",
                "sunday_night_11h_vnd": "660000",
                "holiday_day_11h_vnd": "850000",
                "holiday_night_11h_vnd": "950000",
                "ppe_provided": true,
                "ppe_details": "Áo phòng sạch, giày chống tĩnh điện",
                "other_benefits": "Thưởng lễ tết theo quy định"
              },
              "documents": {
                "require_original_cccd_and_copy": true,
                "require_certified_resume": false,
                "require_health_certificate_within_6_months": true,
                "require_photo_3x4": true,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": true,
                "other_documents_text": "Bút bi xanh"
              }$extraRoot
            }
        """.trimIndent()
    }

    private fun listEnvelopeJson(
        itemsJson: String,
        page: Int = 1,
        pageSize: Int = 12,
        totalCount: Int = 1,
        totalPages: Int = 1,
        totalPublishedCount: Int = 18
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
                {"province_code": "BG", "display_name": "Bắc Giang", "job_count": 10},
                {"province_code": "VP", "display_name": "Vĩnh Phúc", "job_count": 8}
              ],
              "industrial_parks": [
                {"industrial_park_code": "BG_QUANG_CHAU", "province_code": "BG", "display_name": "KCN Quang Châu", "job_count": 6},
                {"industrial_park_code": "VP_BA_THIEN_1", "province_code": "VP", "display_name": "KCN Bá Thiện 1", "job_count": 8}
              ],
              "labor_types": [
                {"labor_type_key": "THOI_VU", "display_name": "Thời vụ", "job_count": 12},
                {"labor_type_key": "CHINH_THUC", "display_name": "Chính thức", "job_count": 6}
              ]
            }
          }
        }
    """.trimIndent()

    @Test
    fun buildListPath_formatsAllQueryParametersAndClampsBounds() {
        assertEquals(
            "/api/public/jobs?page=1&page_size=12&sort=updated_desc",
            PublicJobsContract.buildListPath()
        )

        val longQuery = "a".repeat(150)
        val fullPath = PublicJobsContract.buildListPath(
            PublicJobsQuery(
                q = "  $longQuery  ",
                provinceCode = "BG",
                industrialParkCode = "BG_QUANG_CHAU",
                laborTypeKey = "THOI_VU",
                shiftPattern = "TWO_SHIFTS",
                genderRequirement = "ANY",
                salaryAdvanceAvailable = true,
                sort = PublicJobsContract.SORT_PUBLISHED_DESC,
                page = 0,
                pageSize = 99
            )
        )
        assertTrue(fullPath.startsWith("/api/public/jobs?"))
        assertTrue(fullPath.contains("page=1"))
        assertTrue(fullPath.contains("page_size=50"))
        assertTrue(fullPath.contains("sort=published_desc"))
        assertTrue(fullPath.contains("q=${"a".repeat(120)}"))
        assertTrue(fullPath.contains("province_code=BG"))
        assertTrue(fullPath.contains("industrial_park_code=BG_QUANG_CHAU"))
        assertTrue(fullPath.contains("labor_type_key=THOI_VU"))
        assertTrue(fullPath.contains("shift_pattern=TWO_SHIFTS"))
        assertTrue(fullPath.contains("gender_requirement=ANY"))
        assertTrue(fullPath.contains("salary_advance_available=true"))
    }

    @Test
    fun parseListEnvelope_andFetchPublicJobs_parsesItemsPaginationAndFacets() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        val result = service.fetchPublicJobs(
            PublicJobsQuery(
                q = "Luxshare",
                provinceCode = "BG",
                industrialParkCode = "BG_QUANG_CHAU",
                laborTypeKey = "THOI_VU",
                shiftPattern = "TWO_SHIFTS",
                genderRequirement = "ANY",
                salaryAdvanceAvailable = true,
                sort = PublicJobsContract.SORT_PUBLISHED_DESC,
                page = 2,
                pageSize = 20
            )
        )

        val recorded = server.takeRequest()
        val requestPath = recorded.path.orEmpty()
        assertEquals("GET", recorded.method)
        assertEquals("application/json", recorded.getHeader("Accept"))
        assertTrue(requestPath.startsWith("/api/public/jobs?"))
        assertTrue(requestPath.contains("q=Luxshare"))
        assertTrue(requestPath.contains("province_code=BG"))
        assertTrue(requestPath.contains("industrial_park_code=BG_QUANG_CHAU"))
        assertTrue(requestPath.contains("labor_type_key=THOI_VU"))
        assertTrue(requestPath.contains("shift_pattern=TWO_SHIFTS"))
        assertTrue(requestPath.contains("gender_requirement=ANY"))
        assertTrue(requestPath.contains("salary_advance_available=true"))
        assertTrue(requestPath.contains("sort=published_desc"))
        assertTrue(requestPath.contains("page=2"))
        assertTrue(requestPath.contains("page_size=20"))

        assertEquals(1, result.items.size)
        val item = result.items.single()
        assertEquals("11111111-1111-4111-8111-111111111111", item.id)
        assertEquals("cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111", item.publicSlug)
        assertEquals("BG", item.location.provinceCode)
        assertEquals("BG_QUANG_CHAU", item.location.industrialParkCode)
        assertEquals("Nam / Nữ", item.candidate.genderLabel)

        assertEquals(1, result.pagination.page)
        assertEquals(12, result.pagination.pageSize)
        assertEquals(1, result.pagination.totalCount)
        assertEquals(1, result.pagination.totalPages)

        assertEquals(18, result.facets.totalPublishedCount)
        assertEquals(2, result.facets.provinces.size)
        assertEquals("BG", result.facets.provinces[0].provinceCode)
        assertEquals(10, result.facets.provinces[0].jobCount)
        assertEquals(2, result.facets.industrialParks.size)
        assertEquals("VP_BA_THIEN_1", result.facets.industrialParks[1].industrialParkCode)
        assertEquals("VP", result.facets.industrialParks[1].provinceCode)
        assertEquals(2, result.facets.laborTypes.size)
        assertEquals("THOI_VU", result.facets.laborTypes[0].laborTypeKey)

        val card = PublicJobsContract.toCardViewModel(item)
        assertEquals("Bắc Giang · KCN Quang Châu", card.locationDisplay)
        assertEquals("Nam / Nữ · Độ tuổi: 18 – 40 tuổi", card.genderAndAgeDisplay)
        assertEquals("LCB: 8.500.000 đ · Thu nhập: 9.500.000 đ – 14.500.000 đ", card.baseSalaryAndIncomeDisplay)
        assertTrue(card.salaryAdvanceAvailable)
    }

    @Test
    fun parseListEnvelope_rejectsForbiddenInternalKeysFailClosed() {
        val forbiddenRootPayloads = listOf(
            "project" to """{"project_id":"PRJ_1","display_name":"Internal"}""",
            "allowed_actions" to """{"can_edit":true,"can_withdraw":false}"""
        )
        for ((key, rawJsonValue) in forbiddenRootPayloads) {
            val itemJson = sampleJobJson().dropLast(1) + """, "$key": $rawJsonValue }"""
            val root = JSONObject(listEnvelopeJson(itemJson))
            try {
                PublicJobsContract.parseListEnvelope(root)
                fail("Expected fail-closed rejection when forbidden root key '$key' is present")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }

        val forbiddenGeneralKeys = listOf(
            "manager_name" to "Nguyễn Quản Lý",
            "manager_phone" to "0988111222"
        )
        for ((key, value) in forbiddenGeneralKeys) {
            val itemJson = sampleJobJson(extraGeneralKeyValue = key to value)
            val root = JSONObject(listEnvelopeJson(itemJson))
            try {
                PublicJobsContract.parseListEnvelope(root)
                fail("Expected fail-closed rejection when forbidden general key '$key' is present")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }
    }

    @Test
    fun parseDetailEnvelope_handlesCanonicalAndAliasAndMaxThreeRelatedAndBuildsDetailViewModel() = runBlocking {
        val canonicalId = "22222222-2222-4222-8222-222222222222"
        val rel1Id = "33333333-3333-4333-8333-333333333333"
        val rel2Id = "44444444-4444-4444-8444-444444444444"
        val rel3Id = "55555555-5555-4555-8555-555555555555"
        val rel4Id = "66666666-6666-4666-8666-666666666666"

        val mainItem = sampleJobJson(briefId = canonicalId, slugPrefix = "foxconn-bac-giang", customerName = "Foxconn Bắc Giang")
        val canonicalSlug = "foxconn-bac-giang-$canonicalId"
        val rel1 = sampleJobJson(briefId = rel1Id, slugPrefix = "rel-one", customerName = "Related 1")
        val rel2 = sampleJobJson(briefId = rel2Id, slugPrefix = "rel-two", customerName = "Related 2")
        val rel3 = sampleJobJson(briefId = rel3Id, slugPrefix = "rel-three", customerName = "Related 3")
        val rel4 = sampleJobJson(briefId = rel4Id, slugPrefix = "rel-four", customerName = "Related 4")

        val canonicalJson = """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1, $rel2, $rel3]
              }
            }
        """.trimIndent()
        val aliasJson = """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_ALIAS",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1]
              }
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(canonicalJson))
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(aliasJson))

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        val canonicalResult = service.fetchPublicJobDetail(canonicalSlug)
        assertEquals(PublicJobsContract.MATCH_STATUS_FOUND_CANONICAL, canonicalResult.matchStatus)
        assertEquals(canonicalSlug, canonicalResult.canonicalSlug)
        assertEquals(3, canonicalResult.relatedItems.size)
        assertEquals("Related 3", canonicalResult.relatedItems[2].general.customerName)

        val detailVm = PublicJobsContract.toDetailViewModel(canonicalResult.item)
        assertEquals("Foxconn Bắc Giang", detailVm.general.customerNameDisplay)
        assertEquals("Bắc Giang · KCN Quang Châu", detailVm.general.locationDisplay)
        assertEquals("Phòng sạch, Phòng thường", detailVm.general.environmentTypesDisplay)
        assertEquals("Ngồi, Đứng", detailVm.general.workPosturesDisplay)
        assertEquals("Hai ca", detailVm.general.shiftPatternDisplay)
        assertEquals("Nam / Nữ", detailVm.candidate.genderDisplay)
        assertEquals("18 – 40 tuổi", detailVm.candidate.ageRangeDisplay)
        assertEquals("8.500.000 đ", detailVm.compensation.baseSalaryVndDisplay)
        assertEquals("9.500.000 đ – 14.500.000 đ", detailVm.compensation.incomeRangeDisplay)
        assertEquals("Có yêu cầu", detailVm.documents.requireOriginalCccdAndCopyDisplay)
        assertEquals("Bút bi xanh", detailVm.documents.otherDocumentsTextDisplay)

        val aliasResult = service.fetchPublicJobDetail("old-alias-slug-$canonicalId")
        assertEquals(PublicJobsContract.MATCH_STATUS_FOUND_ALIAS, aliasResult.matchStatus)
        assertEquals(canonicalSlug, aliasResult.canonicalSlug)
        assertEquals(canonicalSlug, aliasResult.item.publicSlug)
        assertEquals(1, aliasResult.relatedItems.size)

        // Over max 3 related_items -> fail-closed
        val tooManyRelated = JSONObject(
            """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1, $rel2, $rel3, $rel4]
              }
            }
            """.trimIndent()
        )
        try {
            PublicJobsContract.parseDetailEnvelope(tooManyRelated)
            fail("Expected related_items > 3 to be rejected")
        } catch (e: PublicJobsApiException) {
            assertEquals("PUBLIC_JOBS_CONTRACT_INVALID", e.backendCode)
        }
    }

    @Test
    fun applicantValidation_normalizesNameAndVietnamPhoneAndRejectsInvalid() {
        assertEquals("Nguyễn Văn A", PublicJobsContract.normalizeApplicantName("  Nguyễn   Văn   A  "))
        assertEquals("An", PublicJobsContract.normalizeApplicantName(" An "))
        assertEquals("A".repeat(120), PublicJobsContract.normalizeApplicantName("A".repeat(120)))
        assertNull(PublicJobsContract.normalizeApplicantName("A"))
        assertNull(PublicJobsContract.normalizeApplicantName("   "))
        assertNull(PublicJobsContract.normalizeApplicantName("A".repeat(121)))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\nVăn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\tVăn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\u0000Văn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\u007FVăn A"))

        assertEquals("0964984866", PublicJobsContract.normalizeVietnamPhone("+84 964.984-866"))
        assertEquals("02112216999", PublicJobsContract.normalizeVietnamPhone("+84 211.221-6999"))
        assertEquals("0912345678", PublicJobsContract.normalizeVietnamPhone("84912345678"))
        assertEquals("02112216999", PublicJobsContract.normalizeVietnamPhone("0211 221 6999"))
        assertEquals("0912345678", PublicJobsContract.normalizeVietnamPhone("  0912-345.678 "))
        assertNull(PublicJobsContract.normalizeVietnamPhone("+8491234567")) // too short (0 + 8 digits)
        assertNull(PublicJobsContract.normalizeVietnamPhone("09123456")) // too short
        assertNull(PublicJobsContract.normalizeVietnamPhone("+1 555 123 4567"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("0912345678\n"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("0912abc678"))
    }

    @Test
    fun quickApply_sendsStrictThreeKeyJsonMatchingIdempotencyHeaderHandlesReplayAndIsolatesCookies() = runBlocking {
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        val appId = "77777777-7777-4777-8777-777777777777"
        val fixedKey = "12345678-1234-4123-8123-1234567890ab"

        // Even if caller passes an OkHttpClient with a custom CookieJar, PublicJobsPortalService forces NO_COOKIES.
        val rogueCookieJar = object : CookieJar {
            private val stored = mutableListOf<Cookie>()
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                stored.addAll(cookies)
            }
            override fun loadForRequest(url: HttpUrl): List<Cookie> = stored
        }
        val service = PublicJobsPortalService(
            baseUrl = server.url("/").toString().trimEnd('/'),
            client = OkHttpClient.Builder().cookieJar(rogueCookieJar).build()
        )
        assertEquals(CookieJar.NO_COOKIES, service.okHttpClient.cookieJar)

        // 1. Server attempts to set auth/session cookies on list response
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .addHeader("Set-Cookie", "sb-prod-auth-token=leak-jwt; Path=/; HttpOnly")
                .addHeader("Set-Cookie", "mini_bi_sid=leak-sid; Path=/; HttpOnly")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )
        // 2. First apply returns HTTP 201 idempotent_replay = false
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .addHeader("Set-Cookie", "sb-prod-auth-token=leak-jwt-2; Path=/")
                .setBody(
                    """
                    {
                      "schema_version": 1,
                      "data": {
                        "status": "ACCEPTED",
                        "application_id": "$appId",
                        "submitted_at": "2026-11-30T11:00:00Z",
                        "idempotent_replay": false
                      }
                    }
                    """.trimIndent()
                )
        )
        // 3. Replay apply returns HTTP 200 idempotent_replay = true
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "schema_version": 1,
                      "data": {
                        "status": "ACCEPTED",
                        "application_id": "$appId",
                        "submitted_at": "2026-11-30T11:00:00Z",
                        "idempotent_replay": true
                      }
                    }
                    """.trimIndent()
                )
        )

        service.fetchPublicJobs()
        val firstRes = service.submitQuickApply(
            slug = slug,
            applicantName = "  Nguyễn   Văn A ",
            applicantPhone = "+84 964.984-866",
            idempotencyKey = fixedKey
        )
        val replayRes = service.submitQuickApply(
            slug = slug,
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0964984866",
            idempotencyKey = fixedKey
        )

        assertEquals("ACCEPTED", firstRes.status)
        assertEquals(appId, firstRes.applicationId)
        assertFalse(firstRes.idempotentReplay)

        assertEquals("ACCEPTED", replayRes.status)
        assertEquals(appId, replayRes.applicationId)
        assertTrue(replayRes.idempotentReplay)

        val listReq = server.takeRequest()
        val applyReq1 = server.takeRequest()
        val applyReq2 = server.takeRequest()

        assertNull(listReq.getHeader("Cookie"))
        listOf(applyReq1, applyReq2).forEach { req ->
            assertEquals("POST", req.method)
            assertEquals("/api/public/jobs/$slug/apply", req.path)
            assertEquals(fixedKey, req.getHeader("Idempotency-Key"))
            assertNull(req.getHeader("Cookie"))
            assertNull(req.getHeader("Authorization"))
            val headerNames = req.headers.names().map { it.lowercase() }
            assertFalse(headerNames.any { it.contains("cookie") || it.contains("auth-token") })

            val bodyJson = JSONObject(req.body.readUtf8())
            val keys = bodyJson.keys().asSequence().toSet()
            assertEquals(setOf("applicant_name", "applicant_phone", "idempotency_key"), keys)
            assertEquals("Nguyễn Văn A", bodyJson.getString("applicant_name"))
            assertEquals("0964984866", bodyJson.getString("applicant_phone"))
            assertEquals(fixedKey, bodyJson.getString("idempotency_key"))
        }
    }

    @Test
    fun quickApplyAndList_maps404_422_429_and_503ErrorsCleanly() = runBlocking {
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"APPLICATION_JOB_UNAVAILABLE"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(422)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"APPLICATION_VALIDATION_FAILED","field":"applicant_phone"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Content-Type", "application/json")
                .setHeader("Retry-After", "45")
                .setBody("""{"code":"RATE_LIMITED","retry_after_seconds":30}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"PUBLIC_JOBS_UNAVAILABLE"}""")
        )

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 404 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(404, e.statusCode)
            assertEquals("APPLICATION_JOB_UNAVAILABLE", e.backendCode)
        }

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 422 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(422, e.statusCode)
            assertEquals("APPLICATION_VALIDATION_FAILED", e.backendCode)
            assertEquals("applicant_phone", e.field)
        }

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 429 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(429, e.statusCode)
            assertEquals("RATE_LIMITED", e.backendCode)
            assertEquals(30, e.retryAfterSeconds)
            assertTrue(e.message.contains("30"))
        }

        try {
            service.fetchPublicJobs()
            fail("Expected 503 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(503, e.statusCode)
            assertEquals("PUBLIC_JOBS_UNAVAILABLE", e.backendCode)
        }

        val headerFallback429 = PublicJobsContract.mapHttpError(
            statusCode = 429,
            bodyStr = """{"code":"RATE_LIMITED"}""",
            retryAfterHeader = "25"
        )
        assertEquals(429, headerFallback429.statusCode)
        assertEquals("RATE_LIMITED", headerFallback429.backendCode)
        assertEquals(25, headerFallback429.retryAfterSeconds)
        assertTrue(headerFallback429.message.contains("25"))
    }

    @Test
    fun companyProfileData_matchesVerbatimHrpFields() {
        val profile = HrpCompanyProfileData.profile
        assertEquals("CÔNG TY TNHH HRP VIỆT NAM", profile.legalName)
        assertEquals("HRP VIET NAM COMPANY LIMITED", profile.englishName)
        assertEquals("HRP Việt Nam", profile.brandName)
        assertEquals("2500754513", profile.taxCode)
        assertEquals("Connecting for Success.", profile.tagline)
        assertEquals(
            "Khu đất DV Tân Ngọc, Thống Nhất, Bắc Kế, Xã Bình Tuyền, Tỉnh Phú Thọ, Việt Nam",
            profile.address
        )
        assertEquals(2, profile.hotlines.size)
        assertEquals("0211 2216999", profile.hotlines[0].display)
        assertEquals("02112216999", profile.hotlines[0].digits)
        assertEquals("tel:02112216999", profile.hotlines[0].telUri)
        assertEquals("0964 984 866", profile.hotlines[1].display)
        assertEquals("0964984866", profile.hotlines[1].digits)
        assertEquals("tel:0964984866", profile.hotlines[1].telUri)
        assertEquals("nhanluchrp@gmail.com", profile.email)
        assertEquals("mailto:nhanluchrp@gmail.com", profile.emailMailtoUri)
        assertEquals("https://hrpvietnam.com/", profile.website)
        assertEquals("https://www.google.com/maps?q=21.314035,105.680883", profile.mapExternalUrl)

        assertEquals(
            listOf(
                "Cung ứng và cho thuê lại lao động thời vụ ngắn hạn, dài hạn",
                "Dịch vụ gia công và kiểm tra, phân loại linh kiện điện tử",
                "Dịch vụ giới thiệu lao động, việc làm",
                "Dịch vụ bốc xếp hàng hóa",
                "Dịch vụ đóng gói hàng hóa"
            ),
            profile.services
        )

        assertEquals(2, profile.aboutSections.size)
        assertEquals("HRP Việt Nam – Kết nối doanh nghiệp và người lao động", profile.aboutSections[0].title)
        assertEquals(3, profile.aboutSections[0].paragraphs.size)
        assertEquals("Sàn Việc Làm Miền Bắc", profile.aboutSections[1].title)
        assertEquals(3, profile.aboutSections[1].paragraphs.size)
    }
}
