package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PublicJobsQuery(
    val q: String? = null,
    val provinceCode: String? = null,
    val industrialParkCode: String? = null,
    val laborTypeKey: String? = null,
    val shiftPattern: String? = null,
    val genderRequirement: String? = null,
    val salaryAdvanceAvailable: Boolean = false,
    val sort: String = PublicJobsContract.SORT_UPDATED_DESC,
    val page: Int = 1,
    val pageSize: Int = PublicJobsContract.DEFAULT_PAGE_SIZE
)

data class PublicJobLocation(
    val provinceCode: String,
    val provinceName: String,
    val industrialParkCode: String,
    val industrialParkName: String
)

data class PublicJobGeneral(
    val customerName: String,
    val investmentOrigin: String?,
    val manufacturingIndustry: String?,
    val jobDescription: String,
    val environmentTypes: List<String>,
    val workPostures: List<String>,
    val shiftPattern: String,
    val shiftDetails: String?,
    val laborTypes: List<RecruitmentPostLaborTypeSummary>,
    val supplyScheduleText: String?,
    val expectedHeadcount: Int?
)

data class PublicJobCandidate(
    val ageMin: Int?,
    val ageMax: Int?,
    val genderRequirement: String,
    val genderLabel: String,
    val educationRequirement: String,
    val experienceRequired: Boolean,
    val experienceDetails: String?,
    val acceptFormerCustomerWorkers: Boolean,
    val entryAssessmentText: String?,
    val otherRequirementsText: String?
)

data class PublicJobItem(
    val id: String,
    val briefId: String,
    val publicSlug: String,
    val version: Int,
    val publishedAt: String,
    val updatedAt: String,
    val location: PublicJobLocation,
    val general: PublicJobGeneral,
    val candidate: PublicJobCandidate,
    val compensation: RecruitmentPostCompensationSection,
    val documents: RecruitmentPostDocumentsSection
)

data class PublicJobsPagination(
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int
)

data class PublicJobProvinceFacet(
    val provinceCode: String,
    val displayName: String,
    val jobCount: Int
)

data class PublicJobIndustrialParkFacet(
    val industrialParkCode: String,
    val provinceCode: String,
    val displayName: String,
    val jobCount: Int
)

data class PublicJobLaborTypeFacet(
    val laborTypeKey: String,
    val displayName: String,
    val jobCount: Int
)

data class PublicJobsFacets(
    val totalPublishedCount: Int,
    val provinces: List<PublicJobProvinceFacet>,
    val industrialParks: List<PublicJobIndustrialParkFacet>,
    val laborTypes: List<PublicJobLaborTypeFacet>
)

data class PublicJobsListResult(
    val items: List<PublicJobItem>,
    val pagination: PublicJobsPagination,
    val facets: PublicJobsFacets
)

data class PublicJobDetailResult(
    val matchStatus: String,
    val canonicalSlug: String,
    val item: PublicJobItem,
    val relatedItems: List<PublicJobItem>
)

data class QuickApplySubmitResult(
    val status: String,
    val applicationId: String,
    val submittedAt: String,
    val idempotentReplay: Boolean
)

data class PublicJobCardViewModel(
    val id: String,
    val briefId: String,
    val publicSlug: String,
    val version: Int,
    val customerNameDisplay: String,
    val provinceCode: String,
    val provinceName: String,
    val industrialParkCode: String,
    val industrialParkName: String,
    val locationDisplay: String,
    val jobDescriptionDisplay: String,
    val laborTypesDisplay: String,
    val expectedHeadcountDisplay: String,
    val shiftPatternDisplay: String,
    val genderDisplay: String,
    val ageRangeDisplay: String,
    val genderAndAgeDisplay: String,
    val baseSalaryDisplay: String,
    val incomeRangeDisplay: String,
    val baseSalaryAndIncomeDisplay: String,
    val salaryAdvanceAvailable: Boolean,
    val publishedAtDisplay: String,
    val updatedAtDisplay: String,
    val laborTypes: List<RecruitmentPostLaborTypeSummary>
)

data class PublicJobDetailGeneralViewModel(
    val provinceCode: String,
    val provinceName: String,
    val industrialParkCode: String,
    val industrialParkName: String,
    val locationDisplay: String,
    val customerNameDisplay: String,
    val investmentOriginDisplay: String,
    val manufacturingIndustryDisplay: String,
    val jobDescriptionDisplay: String,
    val environmentTypesDisplay: String,
    val workPosturesDisplay: String,
    val shiftPatternDisplay: String,
    val shiftDetailsDisplay: String,
    val laborTypesDisplay: String,
    val supplyScheduleTextDisplay: String,
    val expectedHeadcountDisplay: String
)

data class PublicJobDetailViewModel(
    val id: String,
    val briefId: String,
    val publicSlug: String,
    val version: Int,
    val publishedAtDisplay: String,
    val updatedAtDisplay: String,
    val general: PublicJobDetailGeneralViewModel,
    val candidate: RecruitmentPostDetailCandidateViewModel,
    val compensation: RecruitmentPostDetailCompensationViewModel,
    val documents: RecruitmentPostDetailDocumentsViewModel
)

class PublicJobsApiException(
    val statusCode: Int,
    val backendCode: String,
    val field: String? = null,
    val retryAfterSeconds: Int? = null,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

data class HrpCompanyHotline(
    val display: String,
    val digits: String,
    val telUri: String
)

data class HrpCompanyAboutSection(
    val title: String,
    val paragraphs: List<String>
)

data class HrpCompanyProfile(
    val legalName: String,
    val englishName: String,
    val brandName: String,
    val taxCode: String,
    val tagline: String,
    val address: String,
    val hotlines: List<HrpCompanyHotline>,
    val email: String,
    val emailMailtoUri: String,
    val website: String,
    val mapExternalUrl: String,
    val services: List<String>,
    val aboutSections: List<HrpCompanyAboutSection>
)

object HrpCompanyProfileData {
    val profile = HrpCompanyProfile(
        legalName = "CÔNG TY TNHH HRP VIỆT NAM",
        englishName = "HRP VIET NAM COMPANY LIMITED",
        brandName = "HRP Việt Nam",
        taxCode = "2500754513",
        tagline = "Connecting for Success.",
        address = "Khu đất DV Tân Ngọc, Thống Nhất, Bắc Kế, Xã Bình Tuyền, Tỉnh Phú Thọ, Việt Nam",
        hotlines = listOf(
            HrpCompanyHotline(
                display = "0211 2216999",
                digits = "02112216999",
                telUri = "tel:02112216999"
            ),
            HrpCompanyHotline(
                display = "0964 984 866",
                digits = "0964984866",
                telUri = "tel:0964984866"
            )
        ),
        email = "nhanluchrp@gmail.com",
        emailMailtoUri = "mailto:nhanluchrp@gmail.com",
        website = "https://hrpvietnam.com/",
        mapExternalUrl = "https://www.google.com/maps?q=21.314035,105.680883",
        services = listOf(
            "Cung ứng và cho thuê lại lao động thời vụ ngắn hạn, dài hạn",
            "Dịch vụ gia công và kiểm tra, phân loại linh kiện điện tử",
            "Dịch vụ giới thiệu lao động, việc làm",
            "Dịch vụ bốc xếp hàng hóa",
            "Dịch vụ đóng gói hàng hóa"
        ),
        aboutSections = listOf(
            HrpCompanyAboutSection(
                title = "HRP Việt Nam – Kết nối doanh nghiệp và người lao động",
                paragraphs = listOf(
                    "Công ty TNHH HRP Việt Nam hoạt động trong lĩnh vực cung ứng, tuyển dụng, đào tạo và quản lý nhân sự. Với đội ngũ giàu kinh nghiệm cùng mạng lưới cộng tác viên tại nhiều tỉnh thành, HRP hướng tới việc đáp ứng nhanh chóng nhu cầu nhân lực, cung cấp đúng người, đúng việc và đồng hành lâu dài cùng doanh nghiệp cũng như người lao động.",
                    "HRP cung cấp các giải pháp nhân sự từ lao động thời vụ, ngắn hạn và dài hạn đến tuyển dụng, đào tạo, thuê ngoài, quản lý và điều phối nhân lực tại nhà máy, công trường, kho bãi. Mỗi nhu cầu tuyển dụng được theo sát từ khâu tìm kiếm, sàng lọc đến hỗ trợ người lao động tiếp cận công việc phù hợp.",
                    "Hoạt động của HRP được xây dựng trên các giá trị tận tâm, đạo đức, tôn trọng và tuân thủ. Công ty cam kết minh bạch, tuân thủ pháp luật lao động, chú trọng an toàn và bảo đảm quyền lợi chính đáng của người lao động."
                )
            ),
            HrpCompanyAboutSection(
                title = "Sàn Việc Làm Miền Bắc",
                paragraphs = listOf(
                    "Sàn Việc Làm Miền Bắc là nền tảng kết nối tuyển dụng của HRP, giúp người lao động dễ dàng tìm kiếm các cơ hội việc làm rõ ràng, phù hợp tại khu vực phía Bắc. Thông tin tuyển dụng được trình bày trực quan, hỗ trợ người tìm việc xem chi tiết và gửi đơn ứng tuyển thuận tiện.",
                    "Đối với doanh nghiệp, nền tảng giúp công bố nhu cầu tuyển dụng, tiếp cận ứng viên và phối hợp với HRP trong quá trình tuyển chọn nhân sự. Đây là cầu nối số giữa doanh nghiệp, HRP và người lao động, hướng tới một thị trường tuyển dụng minh bạch, nhanh chóng và bền vững.",
                    "HRP Việt Nam không chỉ cung cấp nhân lực mà còn mong muốn trở thành người bạn đồng hành tin cậy, giúp doanh nghiệp ổn định sản xuất và giúp người lao động tìm được công việc phù hợp."
                )
            )
        )
    )
}

object PublicJobsContract {
    const val SCHEMA_VERSION = 1
    const val DEFAULT_PAGE_SIZE = 12
    const val MAX_PAGE_SIZE = 50
    const val MAX_QUERY_LENGTH = 120
    const val MAX_SLUG_LENGTH = 120
    const val MAX_RELATED_ITEMS = 3

    const val SORT_UPDATED_DESC = "updated_desc"
    const val SORT_PUBLISHED_DESC = "published_desc"

    const val MATCH_STATUS_FOUND_CANONICAL = "FOUND_CANONICAL"
    const val MATCH_STATUS_FOUND_ALIAS = "FOUND_ALIAS"

    const val ERROR_CONTRACT_INVALID = "Dữ liệu từ cổng việc làm công khai không đúng định dạng hợp lệ."
    const val ERROR_PUBLIC_JOBS_UNAVAILABLE = "Cổng việc làm công khai tạm thời không khả dụng. Vui lòng thử lại sau."

    val SORT_OPTIONS: Map<String, String> = mapOf(
        SORT_UPDATED_DESC to "Mới cập nhật",
        SORT_PUBLISHED_DESC to "Mới đăng"
    )

    val FORBIDDEN_INTERNAL_KEYS: Set<String> = setOf(
        "manager_name",
        "manager_phone",
        "project",
        "project_id",
        "industrial_park_id",
        "province_id",
        "created_by_app_user_id",
        "created_by_display_name",
        "updated_by_app_user_id",
        "updated_by_display_name",
        "withdrawn_by_app_user_id",
        "withdrawn_by_display_name",
        "withdrawn_at",
        "allowed_actions",
        "can_edit",
        "can_withdraw"
    )

    private val SLUG_PATTERN = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
    private val IDEMPOTENCY_KEY_PATTERN = Regex("^[A-Za-z0-9._:-]{16,128}$")
    private val CONTROL_CHAR_PATTERN = Regex("[\\x00-\\x1F\\x7F]")
    private val MULTI_SPACE_PATTERN = Regex(" {2,}")
    private val PHONE_SEPARATORS_PATTERN = Regex("[\\s.-]+")
    private val VIETNAM_84_PREFIX_PATTERN = Regex("^84[0-9]{8,10}$")
    private val VIETNAM_LOCAL_PHONE_PATTERN = Regex("^0[0-9]{9,10}$")

    private val ENVELOPE_KEYS = setOf("schema_version", "data")
    private val LIST_DATA_KEYS = setOf("items", "pagination", "facets")
    private val DETAIL_DATA_KEYS = setOf("match_status", "canonical_slug", "item", "related_items")
    private val APPLY_DATA_KEYS = setOf("status", "application_id", "submitted_at", "idempotent_replay")
    private val PAGINATION_KEYS = setOf("page", "page_size", "total_count", "total_pages")
    private val FACETS_KEYS = setOf("total_published_count", "provinces", "industrial_parks", "labor_types")
    private val PROVINCE_FACET_KEYS = setOf("province_code", "display_name", "job_count")
    private val INDUSTRIAL_PARK_FACET_KEYS = setOf("industrial_park_code", "province_code", "display_name", "job_count")
    private val LABOR_TYPE_FACET_KEYS = setOf("labor_type_key", "display_name", "job_count")

    private val JOB_ITEM_KEYS = setOf(
        "id",
        "brief_id",
        "public_slug",
        "version",
        "published_at",
        "updated_at",
        "location",
        "general",
        "candidate",
        "compensation",
        "documents"
    )
    private val LOCATION_KEYS = setOf(
        "province_code",
        "province_name",
        "industrial_park_code",
        "industrial_park_name"
    )
    private val GENERAL_KEYS = setOf(
        "customer_name",
        "investment_origin",
        "manufacturing_industry",
        "job_description",
        "environment_types",
        "work_postures",
        "shift_pattern",
        "shift_details",
        "labor_types",
        "supply_schedule_text",
        "expected_headcount"
    )
    private val CANDIDATE_KEYS = setOf(
        "age_min",
        "age_max",
        "gender_requirement",
        "gender_label",
        "education_requirement",
        "experience_required",
        "experience_details",
        "accept_former_customer_workers",
        "entry_assessment_text",
        "other_requirements_text"
    )
    private val MATCH_STATUS_VALUES = setOf(MATCH_STATUS_FOUND_CANONICAL, MATCH_STATUS_FOUND_ALIAS)

    fun normalizeBaseUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().trimEnd('/')
        val parsed = cleaned.toHttpUrlOrNull() ?: throw PublicJobsApiException(
            statusCode = 400,
            backendCode = "PUBLIC_JOBS_URL_INVALID",
            message = "Địa chỉ cổng việc làm công khai không hợp lệ."
        )
        if (parsed.scheme != "https" && parsed.scheme != "http") {
            throw PublicJobsApiException(
                statusCode = 400,
                backendCode = "PUBLIC_JOBS_URL_SCHEME_INVALID",
                message = "Giao thức cổng việc làm công khai không hợp lệ."
            )
        }
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
            throw PublicJobsApiException(
                statusCode = 400,
                backendCode = "PUBLIC_JOBS_URL_INVALID",
                message = "Địa chỉ cổng việc làm công khai không hợp lệ."
            )
        }
        val defaultPort = HttpUrl.defaultPort(parsed.scheme)
        val origin = if (parsed.port == defaultPort) {
            "${parsed.scheme}://${parsed.host}"
        } else {
            "${parsed.scheme}://${parsed.host}:${parsed.port}"
        }
        val encodedPath = parsed.encodedPath.trimEnd('/')
        return if (encodedPath.isEmpty() || encodedPath == "/") origin else "$origin$encodedPath"
    }

    fun isValidJobSlug(slug: String): Boolean {
        val clean = slug.trim()
        return clean.length in 1..MAX_SLUG_LENGTH && SLUG_PATTERN.matches(clean)
    }

    private fun requireValidJobSlug(slug: String): String {
        val clean = slug.trim()
        if (!isValidJobSlug(clean)) {
            throw PublicJobsApiException(
                statusCode = 400,
                backendCode = "INVALID_SLUG",
                message = "Đường dẫn tin tuyển dụng không hợp lệ."
            )
        }
        return clean
    }

    fun buildListPath(query: PublicJobsQuery = PublicJobsQuery()): String {
        val safePage = query.page.coerceAtLeast(1)
        val safePageSize = query.pageSize.coerceIn(1, MAX_PAGE_SIZE)
        val safeSort = if (query.sort.trim() == SORT_PUBLISHED_DESC) SORT_PUBLISHED_DESC else SORT_UPDATED_DESC
        val builder = "https://placeholder.local/api/public/jobs"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("page", safePage.toString())
            .addQueryParameter("page_size", safePageSize.toString())
            .addQueryParameter("sort", safeSort)

        query.q?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_QUERY_LENGTH)?.let {
            builder.addQueryParameter("q", it)
        }
        query.provinceCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("province_code", it)
        }
        query.industrialParkCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("industrial_park_code", it)
        }
        query.laborTypeKey?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("labor_type_key", it)
        }
        query.shiftPattern?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("shift_pattern", it)
        }
        query.genderRequirement?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("gender_requirement", it)
        }
        if (query.salaryAdvanceAvailable) {
            builder.addQueryParameter("salary_advance_available", "true")
        }

        return toRelativePath(builder.build())
    }

    fun buildDetailPath(slug: String): String {
        val cleanSlug = requireValidJobSlug(slug)
        val built = "https://placeholder.local/api/public/jobs"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(cleanSlug)
            .build()
        return toRelativePath(built)
    }

    fun buildApplyPath(slug: String): String {
        val cleanSlug = requireValidJobSlug(slug)
        val built = "https://placeholder.local/api/public/jobs"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(cleanSlug)
            .addPathSegment("apply")
            .build()
        return toRelativePath(built)
    }

    private fun toRelativePath(url: HttpUrl): String {
        return buildString {
            append(url.encodedPath)
            url.encodedQuery?.let { query ->
                append('?')
                append(query)
            }
        }
    }

    fun normalizeApplicantName(raw: String): String? {
        if (CONTROL_CHAR_PATTERN.containsMatchIn(raw)) return null
        val normalized = raw.trim().replace(MULTI_SPACE_PATTERN, " ")
        return normalized.takeIf { it.length in 2..120 }
    }

    fun normalizeVietnamPhone(raw: String): String? {
        if (CONTROL_CHAR_PATTERN.containsMatchIn(raw)) return null
        val compact = raw.trim().replace(PHONE_SEPARATORS_PATTERN, "")
        val normalized = when {
            compact.startsWith("+84") -> "0" + compact.removePrefix("+84")
            VIETNAM_84_PREFIX_PATTERN.matches(compact) -> "0" + compact.removePrefix("84")
            else -> compact
        }
        return normalized.takeIf { VIETNAM_LOCAL_PHONE_PATTERN.matches(it) }
    }

    fun isValidIdempotencyKey(key: String): Boolean {
        return IDEMPOTENCY_KEY_PATTERN.matches(key)
    }

    fun newIdempotencyKey(): String = UUID.randomUUID().toString()

    fun buildQuickApplyPayload(
        applicantName: String,
        applicantPhone: String,
        idempotencyKey: String
    ): JSONObject {
        val normalizedName = normalizeApplicantName(applicantName)
            ?: throw PublicJobsApiException(
                statusCode = 422,
                backendCode = "APPLICATION_VALIDATION_FAILED",
                field = "applicant_name",
                message = "Họ và tên phải từ 2 đến 120 ký tự và không chứa ký tự điều khiển."
            )
        val normalizedPhone = normalizeVietnamPhone(applicantPhone)
            ?: throw PublicJobsApiException(
                statusCode = 422,
                backendCode = "APPLICATION_VALIDATION_FAILED",
                field = "applicant_phone",
                message = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678 hoặc +84912345678)."
            )
        if (!isValidIdempotencyKey(idempotencyKey)) {
            throw PublicJobsApiException(
                statusCode = 400,
                backendCode = "INVALID_IDEMPOTENCY_KEY",
                message = "Mã phiên gửi đơn ứng tuyển không hợp lệ. Vui lòng thử lại."
            )
        }
        return JSONObject().apply {
            put("applicant_name", normalizedName)
            put("applicant_phone", normalizedPhone)
            put("idempotency_key", idempotencyKey)
        }
    }

    fun parseListEnvelope(root: JSONObject, httpStatusCode: Int = 200): PublicJobsListResult {
        return wrapContractErrors(httpStatusCode) {
            val data = parseEnvelopeData(root, LIST_DATA_KEYS, "list data", httpStatusCode)
            val itemsArr = data.optJSONArray("items")
                ?: throw contractInvalid(httpStatusCode, "Trường items phải là mảng.")
            val paginationObj = data.optJSONObject("pagination")
                ?: throw contractInvalid(httpStatusCode, "Thiếu pagination.")
            val facetsObj = data.optJSONObject("facets")
                ?: throw contractInvalid(httpStatusCode, "Thiếu facets.")

            val pagination = parsePagination(paginationObj)
            if (itemsArr.length() > pagination.pageSize) {
                throw contractInvalid(httpStatusCode, "Số phần tử vượt quá page_size.")
            }

            val items = ArrayList<PublicJobItem>(itemsArr.length())
            for (i in 0 until itemsArr.length()) {
                val itemObj = itemsArr.optJSONObject(i)
                    ?: throw contractInvalid(httpStatusCode, "Phần tử items[$i] không phải object.")
                items.add(parseJobItem(itemObj, httpStatusCode))
            }

            PublicJobsListResult(
                items = items,
                pagination = pagination,
                facets = parseFacets(facetsObj)
            )
        }
    }

    fun parseDetailEnvelope(root: JSONObject, httpStatusCode: Int = 200): PublicJobDetailResult {
        return wrapContractErrors(httpStatusCode) {
            val data = parseEnvelopeData(root, DETAIL_DATA_KEYS, "detail data", httpStatusCode)
            val matchStatus = RecruitmentPostContract.requireNonEmptyString(data, "match_status")
            if (matchStatus !in MATCH_STATUS_VALUES) {
                throw contractInvalid(httpStatusCode, "match_status không hợp lệ: $matchStatus")
            }
            val canonicalSlug = RecruitmentPostContract.requireNonEmptyString(data, "canonical_slug")
            val itemObj = data.optJSONObject("item")
                ?: throw contractInvalid(httpStatusCode, "Thiếu item.")
            val item = parseJobItem(itemObj, httpStatusCode)
            if (canonicalSlug != item.publicSlug) {
                throw contractInvalid(httpStatusCode, "canonical_slug không khớp item.public_slug.")
            }

            val relatedArr = data.optJSONArray("related_items")
                ?: throw contractInvalid(httpStatusCode, "Trường related_items phải là mảng.")
            if (relatedArr.length() > MAX_RELATED_ITEMS) {
                throw contractInvalid(httpStatusCode, "related_items vượt quá số lượng tối đa $MAX_RELATED_ITEMS.")
            }
            val relatedItems = ArrayList<PublicJobItem>(relatedArr.length())
            for (i in 0 until relatedArr.length()) {
                val relObj = relatedArr.optJSONObject(i)
                    ?: throw contractInvalid(httpStatusCode, "Phần tử related_items[$i] không phải object.")
                relatedItems.add(parseJobItem(relObj, httpStatusCode))
            }

            PublicJobDetailResult(
                matchStatus = matchStatus,
                canonicalSlug = canonicalSlug,
                item = item,
                relatedItems = relatedItems
            )
        }
    }

    fun parseQuickApplyEnvelope(root: JSONObject, httpStatusCode: Int = 201): QuickApplySubmitResult {
        return wrapContractErrors(httpStatusCode) {
            val data = parseEnvelopeData(root, APPLY_DATA_KEYS, "apply data", httpStatusCode)
            val status = RecruitmentPostContract.requireNonEmptyString(data, "status")
            if (status != "ACCEPTED") {
                throw contractInvalid(httpStatusCode, "status ứng tuyển không hợp lệ: $status")
            }
            val applicationId = RecruitmentPostContract.requireUuid(data, "application_id")
            val submittedAt = RecruitmentPostContract.requireIsoTimestamp(data, "submitted_at")
            val idempotentReplay = RecruitmentPostContract.requireBoolean(data, "idempotent_replay")
            QuickApplySubmitResult(
                status = status,
                applicationId = applicationId,
                submittedAt = submittedAt,
                idempotentReplay = idempotentReplay
            )
        }
    }

    fun parseJobItem(obj: JSONObject, httpStatusCode: Int = 200): PublicJobItem {
        return wrapContractErrors(httpStatusCode) {
            rejectForbiddenInternalKeys(obj, httpStatusCode)
            RecruitmentPostContract.requireExactKeys(obj, JOB_ITEM_KEYS, "public job item")

            val id = RecruitmentPostContract.requireUuid(obj, "id")
            val briefId = RecruitmentPostContract.requireUuid(obj, "brief_id")
            if (id != briefId) {
                throw contractInvalid(httpStatusCode, "id và brief_id không khớp.")
            }
            val publicSlug = RecruitmentPostContract.requireNonEmptyString(obj, "public_slug")
            if (!SLUG_PATTERN.matches(publicSlug) || !publicSlug.endsWith("-$briefId")) {
                throw contractInvalid(httpStatusCode, "public_slug không hợp lệ.")
            }
            val version = RecruitmentPostContract.requirePositiveInt(obj, "version", 1, Int.MAX_VALUE)
            val publishedAt = RecruitmentPostContract.requireIsoTimestamp(obj, "published_at")
            val updatedAt = RecruitmentPostContract.requireIsoTimestamp(obj, "updated_at")

            val locationObj = obj.optJSONObject("location")
                ?: throw contractInvalid(httpStatusCode, "Thiếu location.")
            val location = parseLocation(locationObj, httpStatusCode)

            val generalObj = obj.optJSONObject("general")
                ?: throw contractInvalid(httpStatusCode, "Thiếu general.")
            val general = parseGeneral(generalObj, httpStatusCode)

            val candidateObj = obj.optJSONObject("candidate")
                ?: throw contractInvalid(httpStatusCode, "Thiếu candidate.")
            val candidate = parseCandidate(candidateObj, httpStatusCode)

            val compensationObj = obj.optJSONObject("compensation")
                ?: throw contractInvalid(httpStatusCode, "Thiếu compensation.")
            val compensation = RecruitmentPostContract.parseCompensationSection(compensationObj)

            val documentsObj = obj.optJSONObject("documents")
                ?: throw contractInvalid(httpStatusCode, "Thiếu documents.")
            val documents = RecruitmentPostContract.parseDocumentsSection(documentsObj)

            PublicJobItem(
                id = id,
                briefId = briefId,
                publicSlug = publicSlug,
                version = version,
                publishedAt = publishedAt,
                updatedAt = updatedAt,
                location = location,
                general = general,
                candidate = candidate,
                compensation = compensation,
                documents = documents
            )
        }
    }

    private fun parseEnvelopeData(
        root: JSONObject,
        expectedDataKeys: Set<String>,
        label: String,
        httpStatusCode: Int
    ): JSONObject {
        rejectForbiddenInternalKeys(root, httpStatusCode)
        RecruitmentPostContract.requireExactKeys(root, ENVELOPE_KEYS, "public jobs envelope")
        RecruitmentPostContract.requirePositiveInt(root, "schema_version", SCHEMA_VERSION, SCHEMA_VERSION)
        val data = root.optJSONObject("data")
            ?: throw contractInvalid(httpStatusCode, "Phản hồi thiếu object data.")
        RecruitmentPostContract.requireExactKeys(data, expectedDataKeys, label)
        return data
    }

    private fun parsePagination(obj: JSONObject): PublicJobsPagination {
        RecruitmentPostContract.requireExactKeys(obj, PAGINATION_KEYS, "pagination")
        val page = RecruitmentPostContract.requirePositiveInt(obj, "page", 1, Int.MAX_VALUE)
        val pageSize = RecruitmentPostContract.requirePositiveInt(obj, "page_size", 1, MAX_PAGE_SIZE)
        val totalCount = RecruitmentPostContract.requirePositiveInt(obj, "total_count", 0, Int.MAX_VALUE)
        val totalPages = RecruitmentPostContract.requirePositiveInt(obj, "total_pages", 0, Int.MAX_VALUE)
        return PublicJobsPagination(
            page = page,
            pageSize = pageSize,
            totalCount = totalCount,
            totalPages = totalPages
        )
    }

    private fun parseFacets(obj: JSONObject): PublicJobsFacets {
        RecruitmentPostContract.requireExactKeys(obj, FACETS_KEYS, "facets")
        val totalPublishedCount = RecruitmentPostContract.requirePositiveInt(
            obj,
            "total_published_count",
            0,
            Int.MAX_VALUE
        )
        val provincesArr = obj.optJSONArray("provinces")
            ?: throw contractInvalid(200, "facets.provinces phải là mảng.")
        val provinces = ArrayList<PublicJobProvinceFacet>(provincesArr.length())
        for (i in 0 until provincesArr.length()) {
            val pObj = provincesArr.optJSONObject(i)
                ?: throw contractInvalid(200, "facets.provinces[$i] không phải object.")
            RecruitmentPostContract.requireExactKeys(pObj, PROVINCE_FACET_KEYS, "facets.provinces[$i]")
            provinces.add(
                PublicJobProvinceFacet(
                    provinceCode = requireLocationCode(pObj, "province_code"),
                    displayName = RecruitmentPostContract.requireNonEmptyString(pObj, "display_name"),
                    jobCount = RecruitmentPostContract.requirePositiveInt(pObj, "job_count", 0, Int.MAX_VALUE)
                )
            )
        }

        val parksArr = obj.optJSONArray("industrial_parks")
            ?: throw contractInvalid(200, "facets.industrial_parks phải là mảng.")
        val industrialParks = ArrayList<PublicJobIndustrialParkFacet>(parksArr.length())
        for (i in 0 until parksArr.length()) {
            val parkObj = parksArr.optJSONObject(i)
                ?: throw contractInvalid(200, "facets.industrial_parks[$i] không phải object.")
            RecruitmentPostContract.requireExactKeys(
                parkObj,
                INDUSTRIAL_PARK_FACET_KEYS,
                "facets.industrial_parks[$i]"
            )
            industrialParks.add(
                PublicJobIndustrialParkFacet(
                    industrialParkCode = requireLocationCode(parkObj, "industrial_park_code"),
                    provinceCode = requireLocationCode(parkObj, "province_code"),
                    displayName = RecruitmentPostContract.requireNonEmptyString(parkObj, "display_name"),
                    jobCount = RecruitmentPostContract.requirePositiveInt(parkObj, "job_count", 0, Int.MAX_VALUE)
                )
            )
        }

        val laborArr = obj.optJSONArray("labor_types")
            ?: throw contractInvalid(200, "facets.labor_types phải là mảng.")
        val laborTypes = ArrayList<PublicJobLaborTypeFacet>(laborArr.length())
        for (i in 0 until laborArr.length()) {
            val ltObj = laborArr.optJSONObject(i)
                ?: throw contractInvalid(200, "facets.labor_types[$i] không phải object.")
            RecruitmentPostContract.requireExactKeys(ltObj, LABOR_TYPE_FACET_KEYS, "facets.labor_types[$i]")
            val key = RecruitmentPostContract.requireNonEmptyString(ltObj, "labor_type_key")
            if (!RecruitmentPostContract.LABOR_TYPE_KEY_PATTERN.matches(key)) {
                throw contractInvalid(200, "labor_type_key facet không hợp lệ.")
            }
            laborTypes.add(
                PublicJobLaborTypeFacet(
                    laborTypeKey = key,
                    displayName = RecruitmentPostContract.requireNonEmptyString(ltObj, "display_name"),
                    jobCount = RecruitmentPostContract.requirePositiveInt(ltObj, "job_count", 0, Int.MAX_VALUE)
                )
            )
        }

        return PublicJobsFacets(
            totalPublishedCount = totalPublishedCount,
            provinces = provinces,
            industrialParks = industrialParks,
            laborTypes = laborTypes
        )
    }

    private fun parseLocation(obj: JSONObject, httpStatusCode: Int): PublicJobLocation {
        RecruitmentPostContract.requireExactKeys(obj, LOCATION_KEYS, "location")
        return PublicJobLocation(
            provinceCode = requireLocationCode(obj, "province_code", httpStatusCode),
            provinceName = RecruitmentPostContract.requireNonEmptyString(obj, "province_name"),
            industrialParkCode = requireLocationCode(obj, "industrial_park_code", httpStatusCode),
            industrialParkName = RecruitmentPostContract.requireNonEmptyString(obj, "industrial_park_name")
        )
    }

    private fun parseGeneral(obj: JSONObject, httpStatusCode: Int): PublicJobGeneral {
        RecruitmentPostContract.requireExactKeys(obj, GENERAL_KEYS, "general")
        val shiftPattern = RecruitmentPostContract.requireNonEmptyString(obj, "shift_pattern")
        if (shiftPattern !in RecruitmentPostContract.SHIFT_PATTERN_LABELS.keys) {
            throw contractInvalid(httpStatusCode, "shift_pattern không hợp lệ.")
        }
        return PublicJobGeneral(
            customerName = RecruitmentPostContract.requireNonEmptyString(obj, "customer_name"),
            investmentOrigin = RecruitmentPostContract.requireNullableNonEmptyString(obj, "investment_origin"),
            manufacturingIndustry = RecruitmentPostContract.requireNullableNonEmptyString(obj, "manufacturing_industry"),
            jobDescription = RecruitmentPostContract.requireNonEmptyString(obj, "job_description"),
            environmentTypes = RecruitmentPostContract.parseEnvironmentTypesArray(obj.optJSONArray("environment_types")),
            workPostures = RecruitmentPostContract.parseWorkPosturesArray(obj.optJSONArray("work_postures")),
            shiftPattern = shiftPattern,
            shiftDetails = RecruitmentPostContract.requireNullableNonEmptyString(obj, "shift_details"),
            laborTypes = RecruitmentPostContract.parseLaborTypesArray(obj.optJSONArray("labor_types")),
            supplyScheduleText = RecruitmentPostContract.requireNullableNonEmptyString(obj, "supply_schedule_text"),
            expectedHeadcount = RecruitmentPostContract.requireNullableInt(
                obj,
                "expected_headcount",
                0,
                RecruitmentPostContract.MAX_EXPECTED_HEADCOUNT
            )
        )
    }

    private fun parseCandidate(obj: JSONObject, httpStatusCode: Int): PublicJobCandidate {
        RecruitmentPostContract.requireExactKeys(obj, CANDIDATE_KEYS, "candidate")
        val ageMin = RecruitmentPostContract.requireNullableInt(
            obj,
            "age_min",
            RecruitmentPostContract.AGE_MIN,
            RecruitmentPostContract.AGE_MAX
        )
        val ageMax = RecruitmentPostContract.requireNullableInt(
            obj,
            "age_max",
            RecruitmentPostContract.AGE_MIN,
            RecruitmentPostContract.AGE_MAX
        )
        if (ageMin != null && ageMax != null && ageMax < ageMin) {
            throw contractInvalid(httpStatusCode, "age_max không được nhỏ hơn age_min.")
        }
        val genderRequirement = RecruitmentPostContract.requireNonEmptyString(obj, "gender_requirement")
        if (genderRequirement !in RecruitmentPostContract.GENDER_REQUIREMENT_LABELS.keys) {
            throw contractInvalid(httpStatusCode, "gender_requirement không hợp lệ.")
        }
        val genderLabel = RecruitmentPostContract.requireNonEmptyString(obj, "gender_label")
        val educationRequirement = RecruitmentPostContract.requireNonEmptyString(obj, "education_requirement")
        if (educationRequirement !in RecruitmentPostContract.EDUCATION_REQUIREMENT_LABELS.keys) {
            throw contractInvalid(httpStatusCode, "education_requirement không hợp lệ.")
        }
        return PublicJobCandidate(
            ageMin = ageMin,
            ageMax = ageMax,
            genderRequirement = genderRequirement,
            genderLabel = genderLabel,
            educationRequirement = educationRequirement,
            experienceRequired = RecruitmentPostContract.requireBoolean(obj, "experience_required"),
            experienceDetails = RecruitmentPostContract.requireNullableNonEmptyString(obj, "experience_details"),
            acceptFormerCustomerWorkers = RecruitmentPostContract.requireBoolean(
                obj,
                "accept_former_customer_workers"
            ),
            entryAssessmentText = RecruitmentPostContract.requireNullableNonEmptyString(obj, "entry_assessment_text"),
            otherRequirementsText = RecruitmentPostContract.requireNullableNonEmptyString(obj, "other_requirements_text")
        )
    }

    private fun requireLocationCode(obj: JSONObject, key: String, httpStatusCode: Int = 200): String {
        val code = RecruitmentPostContract.requireNonEmptyString(obj, key)
        if (!RecruitmentPostContract.LOCATION_CODE_PATTERN.matches(code)) {
            throw contractInvalid(httpStatusCode, "$key không hợp lệ.")
        }
        return code
    }

    private fun rejectForbiddenInternalKeys(node: Any?, httpStatusCode: Int) {
        when (node) {
            is JSONObject -> {
                val iter = node.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    if (key in FORBIDDEN_INTERNAL_KEYS) {
                        throw PublicJobsApiException(
                            statusCode = httpStatusCode,
                            backendCode = "PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS",
                            message = ERROR_CONTRACT_INVALID,
                            cause = IllegalArgumentException("Phát hiện trường nội bộ bị cấm trong dữ liệu công khai: $key")
                        )
                    }
                    rejectForbiddenInternalKeys(node.opt(key), httpStatusCode)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    rejectForbiddenInternalKeys(node.opt(i), httpStatusCode)
                }
            }
        }
    }

    private inline fun <T> wrapContractErrors(httpStatusCode: Int, block: () -> T): T {
        return try {
            block()
        } catch (e: PublicJobsApiException) {
            throw e
        } catch (e: BackendApiException) {
            throw contractInvalid(
                httpStatusCode = httpStatusCode,
                reason = e.cause?.message ?: e.message,
                cause = e
            )
        }
    }

    private fun contractInvalid(
        httpStatusCode: Int,
        reason: String,
        cause: Throwable? = null
    ): PublicJobsApiException {
        return PublicJobsApiException(
            statusCode = httpStatusCode,
            backendCode = "PUBLIC_JOBS_CONTRACT_INVALID",
            message = ERROR_CONTRACT_INVALID,
            cause = cause ?: IllegalArgumentException(reason)
        )
    }

    fun mapHttpError(
        statusCode: Int,
        bodyStr: String,
        retryAfterHeader: String? = null
    ): PublicJobsApiException {
        val errObj = runCatching { JSONObject(bodyStr) }.getOrNull()
        val nested = errObj?.optJSONObject("error")
        val code = errObj?.optString("code")?.trim()?.ifEmpty { null }
            ?: nested?.optString("code")?.trim()?.ifEmpty { null }
        val field = errObj?.optString("field")?.trim()?.ifEmpty { null }
            ?: nested?.optString("field")?.trim()?.ifEmpty { null }
        val jsonRetryAfter = extractPositiveIntOrNull(errObj, "retry_after_seconds")
            ?: extractPositiveIntOrNull(nested, "retry_after_seconds")
        val headerRetryAfter = retryAfterHeader?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        val retryAfterSeconds = jsonRetryAfter ?: headerRetryAfter

        val normalizedCode = code?.uppercase(Locale.ROOT)
        return when {
            statusCode == 400 -> {
                val resolvedCode = normalizedCode ?: "INVALID_QUERY"
                val message = when (resolvedCode) {
                    "INVALID_QUERY" -> "Bộ lọc tìm kiếm không hợp lệ. Vui lòng kiểm tra lại điều kiện lọc."
                    "REQUEST_BODY_TOO_LARGE" -> "Dữ liệu gửi lên vượt quá kích thước cho phép."
                    "INVALID_IDEMPOTENCY_KEY" -> "Mã phiên gửi đơn ứng tuyển không hợp lệ. Vui lòng thử lại."
                    else -> "Dữ liệu gửi lên chưa hợp lệ. Vui lòng kiểm tra lại thông tin."
                }
                PublicJobsApiException(
                    statusCode = 400,
                    backendCode = resolvedCode,
                    field = field,
                    message = message
                )
            }
            statusCode == 404 -> {
                val resolvedCode = normalizedCode ?: "NOT_FOUND"
                val message = when (resolvedCode) {
                    "APPLICATION_JOB_UNAVAILABLE" ->
                        "Tin tuyển dụng này đã đóng hoặc không còn tiếp nhận hồ sơ ứng tuyển."
                    else -> "Không tìm thấy tin tuyển dụng phù hợp."
                }
                PublicJobsApiException(
                    statusCode = 404,
                    backendCode = resolvedCode,
                    field = field,
                    message = message
                )
            }
            statusCode == 409 -> PublicJobsApiException(
                statusCode = 409,
                backendCode = normalizedCode ?: "CONFLICT",
                field = field,
                message = "Trạng thái tin tuyển dụng đã thay đổi. Vui lòng tải lại và thử lại."
            )
            statusCode == 422 -> {
                val resolvedCode = normalizedCode ?: "APPLICATION_VALIDATION_FAILED"
                val message = when (field) {
                    "applicant_name" ->
                        "Họ và tên chưa hợp lệ. Vui lòng nhập từ 2 đến 120 ký tự, không chứa ký tự điều khiển."
                    "applicant_phone" ->
                        "Số điện thoại chưa hợp lệ. Vui lòng nhập số điện thoại Việt Nam (VD: 0912345678)."
                    else ->
                        "Thông tin ứng tuyển chưa hợp lệ. Vui lòng kiểm tra lại họ tên và số điện thoại."
                }
                PublicJobsApiException(
                    statusCode = 422,
                    backendCode = resolvedCode,
                    field = field,
                    message = message
                )
            }
            statusCode == 429 -> PublicJobsApiException(
                statusCode = 429,
                backendCode = normalizedCode ?: "RATE_LIMITED",
                field = field,
                retryAfterSeconds = retryAfterSeconds,
                message = if (retryAfterSeconds != null) {
                    "Bạn thao tác quá nhanh. Vui lòng thử lại sau $retryAfterSeconds giây."
                } else {
                    "Bạn thao tác quá nhanh. Vui lòng thử lại sau ít phút."
                }
            )
            statusCode == 503 || statusCode in 500..599 -> PublicJobsApiException(
                statusCode = statusCode,
                backendCode = normalizedCode ?: "PUBLIC_JOBS_UNAVAILABLE",
                field = field,
                message = ERROR_PUBLIC_JOBS_UNAVAILABLE
            )
            else -> PublicJobsApiException(
                statusCode = statusCode,
                backendCode = normalizedCode ?: "PUBLIC_JOBS_REQUEST_FAILED",
                field = field,
                message = ERROR_PUBLIC_JOBS_UNAVAILABLE
            )
        }
    }

    private fun extractPositiveIntOrNull(obj: JSONObject?, key: String): Int? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        return when (val raw = obj.opt(key)) {
            is Int -> raw.takeIf { it > 0 }
            is Long -> raw.takeIf { it in 1L..Int.MAX_VALUE.toLong() }?.toInt()
            else -> null
        }
    }

    fun toCardViewModel(item: PublicJobItem): PublicJobCardViewModel {
        val provinceName = RecruitmentPostContract.formatText(item.location.provinceName)
        val industrialParkName = RecruitmentPostContract.formatText(item.location.industrialParkName)
        val genderDisplay = item.candidate.genderLabel.trim().ifEmpty {
            RecruitmentPostContract.GENDER_REQUIREMENT_LABELS[item.candidate.genderRequirement]
                ?: RecruitmentPostContract.UNPROVIDED_LABEL
        }
        val ageRangeDisplay = RecruitmentPostContract.formatAgeRange(item.candidate.ageMin, item.candidate.ageMax)
        val baseSalaryDisplay = RecruitmentPostContract.formatVnd(item.compensation.baseSalaryVnd)
        val incomeRangeDisplay = RecruitmentPostContract.formatIncomeRange(
            item.compensation.averageIncomeMinVnd,
            item.compensation.averageIncomeMaxVnd
        )
        return PublicJobCardViewModel(
            id = item.id,
            briefId = item.briefId,
            publicSlug = item.publicSlug,
            version = item.version,
            customerNameDisplay = RecruitmentPostContract.formatText(item.general.customerName),
            provinceCode = item.location.provinceCode,
            provinceName = provinceName,
            industrialParkCode = item.location.industrialParkCode,
            industrialParkName = industrialParkName,
            locationDisplay = "$provinceName · $industrialParkName",
            jobDescriptionDisplay = RecruitmentPostContract.formatText(item.general.jobDescription),
            laborTypesDisplay = RecruitmentPostContract.formatLaborTypes(item.general.laborTypes),
            expectedHeadcountDisplay = RecruitmentPostContract.formatHeadcount(item.general.expectedHeadcount),
            shiftPatternDisplay = RecruitmentPostContract.SHIFT_PATTERN_LABELS[item.general.shiftPattern]
                ?: RecruitmentPostContract.UNPROVIDED_LABEL,
            genderDisplay = genderDisplay,
            ageRangeDisplay = ageRangeDisplay,
            genderAndAgeDisplay = "$genderDisplay · Độ tuổi: $ageRangeDisplay",
            baseSalaryDisplay = baseSalaryDisplay,
            incomeRangeDisplay = incomeRangeDisplay,
            baseSalaryAndIncomeDisplay = "LCB: $baseSalaryDisplay · Thu nhập: $incomeRangeDisplay",
            salaryAdvanceAvailable = item.compensation.salaryAdvanceAvailable,
            publishedAtDisplay = RecruitmentPostContract.formatTimestampVi(item.publishedAt),
            updatedAtDisplay = RecruitmentPostContract.formatTimestampVi(item.updatedAt),
            laborTypes = item.general.laborTypes
        )
    }

    fun toDetailViewModel(item: PublicJobItem): PublicJobDetailViewModel {
        val provinceName = RecruitmentPostContract.formatText(item.location.provinceName)
        val industrialParkName = RecruitmentPostContract.formatText(item.location.industrialParkName)
        val candidateSection = RecruitmentPostCandidateSection(
            ageMin = item.candidate.ageMin,
            ageMax = item.candidate.ageMax,
            genderRequirement = item.candidate.genderRequirement,
            educationRequirement = item.candidate.educationRequirement,
            experienceRequired = item.candidate.experienceRequired,
            experienceDetails = item.candidate.experienceDetails,
            acceptFormerCustomerWorkers = item.candidate.acceptFormerCustomerWorkers,
            entryAssessmentText = item.candidate.entryAssessmentText,
            otherRequirementsText = item.candidate.otherRequirementsText
        )
        return PublicJobDetailViewModel(
            id = item.id,
            briefId = item.briefId,
            publicSlug = item.publicSlug,
            version = item.version,
            publishedAtDisplay = RecruitmentPostContract.formatTimestampVi(item.publishedAt),
            updatedAtDisplay = RecruitmentPostContract.formatTimestampVi(item.updatedAt),
            general = PublicJobDetailGeneralViewModel(
                provinceCode = item.location.provinceCode,
                provinceName = provinceName,
                industrialParkCode = item.location.industrialParkCode,
                industrialParkName = industrialParkName,
                locationDisplay = "$provinceName · $industrialParkName",
                customerNameDisplay = RecruitmentPostContract.formatText(item.general.customerName),
                investmentOriginDisplay = RecruitmentPostContract.formatText(item.general.investmentOrigin),
                manufacturingIndustryDisplay = RecruitmentPostContract.formatText(item.general.manufacturingIndustry),
                jobDescriptionDisplay = RecruitmentPostContract.formatText(item.general.jobDescription),
                environmentTypesDisplay = RecruitmentPostContract.formatEnvironmentTypes(item.general.environmentTypes),
                workPosturesDisplay = RecruitmentPostContract.formatWorkPostures(item.general.workPostures),
                shiftPatternDisplay = RecruitmentPostContract.SHIFT_PATTERN_LABELS[item.general.shiftPattern]
                    ?: RecruitmentPostContract.UNPROVIDED_LABEL,
                shiftDetailsDisplay = RecruitmentPostContract.formatText(item.general.shiftDetails),
                laborTypesDisplay = RecruitmentPostContract.formatLaborTypes(item.general.laborTypes),
                supplyScheduleTextDisplay = RecruitmentPostContract.formatText(item.general.supplyScheduleText),
                expectedHeadcountDisplay = RecruitmentPostContract.formatHeadcount(item.general.expectedHeadcount)
            ),
            candidate = RecruitmentPostContract.toDetailCandidateViewModel(
                candidate = candidateSection,
                genderLabelOverride = item.candidate.genderLabel
            ),
            compensation = RecruitmentPostContract.toDetailCompensationViewModel(item.compensation),
            documents = RecruitmentPostContract.toDetailDocumentsViewModel(item.documents)
        )
    }
}

class PublicJobsPortalService(
    baseUrl: String = BuildConfig.PUBLIC_JOBS_PORTAL_URL,
    client: OkHttpClient? = null
) {
    val normalizedBaseUrl: String = PublicJobsContract.normalizeBaseUrl(baseUrl)

    // Strictly isolated standalone client: CookieJar.NO_COOKIES, no BackendHttpClient, no auth cookies.
    val okHttpClient: OkHttpClient = if (client == null) {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .cookieJar(CookieJar.NO_COOKIES)
            .build()
    } else if (client.cookieJar == CookieJar.NO_COOKIES) {
        client
    } else {
        client.newBuilder()
            .cookieJar(CookieJar.NO_COOKIES)
            .build()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    suspend fun fetchPublicJobs(
        query: PublicJobsQuery = PublicJobsQuery()
    ): PublicJobsListResult {
        val path = PublicJobsContract.buildListPath(query)
        val request = Request.Builder()
            .url(resolveUrl(path))
            .get()
            .header("Accept", "application/json")
            .build()
        val (statusCode, json) = executeJson(request)
        return PublicJobsContract.parseListEnvelope(json, httpStatusCode = statusCode)
    }

    suspend fun fetchPublicJobDetail(slug: String): PublicJobDetailResult {
        val path = PublicJobsContract.buildDetailPath(slug)
        val request = Request.Builder()
            .url(resolveUrl(path))
            .get()
            .header("Accept", "application/json")
            .build()
        val (statusCode, json) = executeJson(request)
        return PublicJobsContract.parseDetailEnvelope(json, httpStatusCode = statusCode)
    }

    suspend fun submitQuickApply(
        slug: String,
        applicantName: String,
        applicantPhone: String,
        idempotencyKey: String = PublicJobsContract.newIdempotencyKey()
    ): QuickApplySubmitResult {
        val path = PublicJobsContract.buildApplyPath(slug)
        val payload = PublicJobsContract.buildQuickApplyPayload(
            applicantName = applicantName,
            applicantPhone = applicantPhone,
            idempotencyKey = idempotencyKey
        )
        val request = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Idempotency-Key", idempotencyKey)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val (statusCode, json) = executeJson(request)
        return PublicJobsContract.parseQuickApplyEnvelope(json, httpStatusCode = statusCode)
    }

    private fun resolveUrl(relativePathAndQuery: String): HttpUrl {
        val normalizedPath = if (relativePathAndQuery.startsWith("/")) {
            relativePathAndQuery
        } else {
            "/$relativePathAndQuery"
        }
        return "$normalizedBaseUrl$normalizedPath".toHttpUrlOrNull() ?: throw PublicJobsApiException(
            statusCode = 400,
            backendCode = "PUBLIC_JOBS_URL_INVALID",
            message = "Không thể tạo đường dẫn truy vấn cổng việc làm công khai."
        )
    }

    private suspend fun executeJson(request: Request): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
        try {
            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw PublicJobsContract.mapHttpError(
                        statusCode = response.code,
                        bodyStr = bodyStr,
                        retryAfterHeader = response.header("Retry-After")
                    )
                }
                val parsed = try {
                    JSONObject(bodyStr)
                } catch (e: Exception) {
                    throw PublicJobsApiException(
                        statusCode = response.code,
                        backendCode = "PUBLIC_JOBS_CONTRACT_INVALID",
                        message = PublicJobsContract.ERROR_CONTRACT_INVALID,
                        cause = e
                    )
                }
                response.code to parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PublicJobsApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw PublicJobsApiException(
                statusCode = 0,
                backendCode = "NETWORK_TIMEOUT",
                message = "Kết nối tới cổng việc làm quá thời gian chờ. Vui lòng thử lại.",
                cause = e
            )
        } catch (e: InterruptedIOException) {
            throw PublicJobsApiException(
                statusCode = 0,
                backendCode = "NETWORK_TIMEOUT",
                message = "Kết nối tới cổng việc làm quá thời gian chờ. Vui lòng thử lại.",
                cause = e
            )
        } catch (e: IOException) {
            throw PublicJobsApiException(
                statusCode = 0,
                backendCode = "NETWORK_ERROR",
                message = "Không thể kết nối tới cổng việc làm công khai. Vui lòng kiểm tra mạng.",
                cause = e
            )
        }
    }
}
