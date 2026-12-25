package com.example.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

data class RecruitmentPostProjectSummary(
    val projectId: String,
    val displayName: String
)

data class RecruitmentPostIndustrialParkSummary(
    val industrialParkId: String,
    val industrialParkCode: String,
    val displayName: String,
    val active: Boolean,
    val jobCount: Int? = null
)

data class RecruitmentPostProvinceSummary(
    val provinceId: String,
    val provinceCode: String,
    val displayName: String
)

data class RecruitmentPostLaborTypeSummary(
    val laborTypeKey: String,
    val displayName: String,
    val jobCount: Int? = null
)

data class RecruitmentPostContextProvinceOption(
    val provinceId: String,
    val provinceCode: String,
    val displayName: String,
    val active: Boolean
)

data class RecruitmentPostContextIndustrialParkOption(
    val industrialParkId: String,
    val industrialParkCode: String,
    val provinceId: String,
    val displayName: String,
    val active: Boolean
)

data class RecruitmentPostContextLaborTypeOption(
    val laborTypeKey: String,
    val displayName: String,
    val active: Boolean
)

data class RecruitmentPostContext(
    val canCreate: Boolean,
    val managedProjects: List<RecruitmentPostProjectSummary>,
    val filterProjects: List<RecruitmentPostProjectSummary>,
    val provinces: List<RecruitmentPostContextProvinceOption>,
    val industrialParks: List<RecruitmentPostContextIndustrialParkOption>,
    val laborTypes: List<RecruitmentPostContextLaborTypeOption>,
    val actorPhone: String? = null,
    val hasActorPhoneField: Boolean = false
)

data class RecruitmentPostGeneralInput(
    val customerName: String,
    val investmentOrigin: String?,
    val manufacturingIndustry: String?,
    val jobDescription: String,
    val environmentTypes: List<String>,
    val workPostures: List<String>,
    val shiftPattern: String,
    val shiftDetails: String?,
    val managerName: String,
    val managerPhone: String,
    val laborTypeKeys: List<String>,
    val supplyScheduleText: String?,
    val expectedHeadcount: Int?
)

data class RecruitmentPostContentInput(
    val general: RecruitmentPostGeneralInput,
    val candidate: RecruitmentPostCandidateSection,
    val compensation: RecruitmentPostCompensationSection,
    val documents: RecruitmentPostDocumentsSection
) {
    companion object {
        fun fromExistingItem(item: RecruitmentPostItem): RecruitmentPostContentInput =
            RecruitmentPostContentInput(
                general = RecruitmentPostGeneralInput(
                    customerName = item.general.customerName,
                    investmentOrigin = item.general.investmentOrigin,
                    manufacturingIndustry = item.general.manufacturingIndustry,
                    jobDescription = item.general.jobDescription,
                    environmentTypes = item.general.environmentTypes,
                    workPostures = item.general.workPostures,
                    shiftPattern = item.general.shiftPattern,
                    shiftDetails = item.general.shiftDetails,
                    managerName = item.general.managerName,
                    managerPhone = item.general.managerPhone,
                    laborTypeKeys = item.general.laborTypes.map { it.laborTypeKey },
                    supplyScheduleText = item.general.supplyScheduleText,
                    expectedHeadcount = item.general.expectedHeadcount
                ),
                candidate = item.candidate,
                compensation = item.compensation,
                documents = item.documents
            )
    }
}

data class RecruitmentPostMutationResult(
    val post: RecruitmentPostItem,
    val changed: Boolean,
    val replayed: Boolean
)

data class RecruitmentPostGeneralSection(
    val customerName: String,
    val investmentOrigin: String?,
    val manufacturingIndustry: String?,
    val jobDescription: String,
    val environmentTypes: List<String>,
    val workPostures: List<String>,
    val shiftPattern: String,
    val shiftDetails: String?,
    val managerName: String,
    val managerPhone: String,
    val laborTypes: List<RecruitmentPostLaborTypeSummary>,
    val supplyScheduleText: String?,
    val expectedHeadcount: Int?
)

data class RecruitmentPostCandidateSection(
    val ageMin: Int?,
    val ageMax: Int?,
    val genderRequirement: String,
    val educationRequirement: String,
    val experienceRequired: Boolean,
    val experienceDetails: String?,
    val acceptFormerCustomerWorkers: Boolean,
    val entryAssessmentText: String?,
    val otherRequirementsText: String?
)

data class RecruitmentPostCompensationSection(
    val baseSalaryVnd: String?,
    val baseSalaryConditions: String?,
    val attendanceBonusVnd: String?,
    val attendanceBonusConditions: String?,
    val livingAllowanceVnd: String?,
    val livingAllowanceConditions: String?,
    val seniorityAllowanceVnd: String?,
    val seniorityAllowanceConditions: String?,
    val eyesightAllowanceVnd: String?,
    val eyesightAllowanceConditions: String?,
    val otherAllowanceText: String?,
    val averageIncomeMinVnd: String?,
    val averageIncomeMaxVnd: String?,
    val salaryPaymentSchedule: String?,
    val salaryAdvanceAvailable: Boolean,
    val salaryAdvanceAmountVnd: String?,
    val salaryAdvanceSchedule: String?,
    val weeklySalaryAvailable: Boolean,
    val weeklySalaryPaymentSchedule: String?,
    val dayShift8hVnd: String?,
    val dayShift11hVnd: String?,
    val nightShift8hVnd: String?,
    val nightShift11hVnd: String?,
    val sundayDay11hVnd: String?,
    val sundayNight11hVnd: String?,
    val holidayDay11hVnd: String?,
    val holidayNight11hVnd: String?,
    val ppeProvided: Boolean,
    val ppeDetails: String?,
    val otherBenefits: String?
)

data class RecruitmentPostDocumentsSection(
    val requireOriginalCccdAndCopy: Boolean,
    val requireCertifiedResume: Boolean,
    val requireHealthCertificateWithin6Months: Boolean,
    val requirePhoto3x4: Boolean,
    val requireDegreeOrCertificate: Boolean,
    val requireSocialInsuranceBook: Boolean,
    val requireOtherDocuments: Boolean,
    val otherDocumentsText: String?
)

data class RecruitmentPostAllowedActions(
    val canEdit: Boolean,
    val canWithdraw: Boolean
)

data class RecruitmentPostItem(
    val briefId: String,
    val version: Int,
    val status: String,
    val project: RecruitmentPostProjectSummary,
    val industrialPark: RecruitmentPostIndustrialParkSummary,
    val province: RecruitmentPostProvinceSummary,
    val publishedAt: String,
    val updatedAt: String,
    val withdrawnAt: String?,
    val createdByDisplayName: String,
    val updatedByDisplayName: String,
    val withdrawnByDisplayName: String?,
    val general: RecruitmentPostGeneralSection,
    val candidate: RecruitmentPostCandidateSection,
    val compensation: RecruitmentPostCompensationSection,
    val documents: RecruitmentPostDocumentsSection,
    val allowedActions: RecruitmentPostAllowedActions
)

data class RecruitmentPostListResult(
    val items: List<RecruitmentPostItem>,
    val pageSize: Int,
    val hasMore: Boolean,
    val nextCursor: String?,
    val snapshotToken: String,
    val totalCount: Int? = null,
    val industrialParks: List<RecruitmentPostIndustrialParkSummary> = emptyList(),
    val laborTypes: List<RecruitmentPostLaborTypeSummary> = emptyList()
)

data class RecruitmentPostCardViewModel(
    val briefId: String,
    val version: Int,
    val projectName: String,
    val customerNameDisplay: String,
    val provinceName: String,
    val industrialParkName: String,
    val locationDisplay: String,
    val jobDescriptionDisplay: String,
    val laborTypesDisplay: String,
    val expectedHeadcountDisplay: String,
    val genderDisplay: String,
    val ageRangeDisplay: String,
    val genderAndAgeDisplay: String,
    val baseSalaryDisplay: String,
    val incomeRangeDisplay: String,
    val baseSalaryAndIncomeDisplay: String,
    val contactPersonDisplay: String,
    val contactPhoneDisplay: String,
    val contactDisplay: String,
    val createdByDisplayName: String,
    val updatedAtDisplay: String,
    val industrialParkId: String = "",
    val laborTypes: List<RecruitmentPostLaborTypeSummary> = emptyList(),
    val status: String = "PUBLISHED",
    val withdrawnAtDisplay: String? = null,
    val projectId: String = "",
    val allowedActions: RecruitmentPostAllowedActions = RecruitmentPostAllowedActions(
        canEdit = false,
        canWithdraw = false
    )
)

data class RecruitmentPostDetailGeneralViewModel(
    val projectName: String,
    val industrialParkName: String,
    val provinceName: String,
    val customerNameDisplay: String,
    val investmentOriginDisplay: String,
    val manufacturingIndustryDisplay: String,
    val jobDescriptionDisplay: String,
    val environmentTypesDisplay: String,
    val workPosturesDisplay: String,
    val shiftPatternDisplay: String,
    val shiftDetailsDisplay: String,
    val contactPersonDisplay: String,
    val contactPhoneDisplay: String,
    val laborTypesDisplay: String,
    val supplyScheduleTextDisplay: String,
    val expectedHeadcountDisplay: String
)

data class RecruitmentPostDetailCandidateViewModel(
    val ageFromDisplay: String,
    val ageToDisplay: String,
    val ageRangeDisplay: String,
    val genderDisplay: String,
    val minimumEducationDisplay: String,
    val experienceRequiredDisplay: String,
    val experienceDetailsDisplay: String,
    val acceptsFormerWorkersDisplay: String,
    val entryTestFormatDisplay: String,
    val otherRequirementsDisplay: String
)

data class RecruitmentPostDetailCompensationViewModel(
    val baseSalaryVndDisplay: String,
    val baseSalaryConditionsDisplay: String,
    val attendanceBonusVndDisplay: String,
    val attendanceBonusConditionsDisplay: String,
    val livingAllowanceVndDisplay: String,
    val livingAllowanceConditionsDisplay: String,
    val seniorityAllowanceVndDisplay: String,
    val seniorityAllowanceConditionsDisplay: String,
    val eyesightAllowanceVndDisplay: String,
    val eyesightAllowanceConditionsDisplay: String,
    val otherAllowanceTextDisplay: String,
    val averageIncomeMinVndDisplay: String,
    val averageIncomeMaxVndDisplay: String,
    val incomeRangeDisplay: String,
    val salaryPaymentScheduleDisplay: String,
    val salaryAdvanceAvailableDisplay: String,
    val salaryAdvanceAmountVndDisplay: String,
    val salaryAdvanceScheduleDisplay: String,
    val weeklySalaryAvailableDisplay: String,
    val weeklySalaryPaymentScheduleDisplay: String,
    val dayShift8hVndDisplay: String,
    val dayShift11hVndDisplay: String,
    val nightShift8hVndDisplay: String,
    val nightShift11hVndDisplay: String,
    val sundayDay11hVndDisplay: String,
    val sundayNight11hVndDisplay: String,
    val holidayDay11hVndDisplay: String,
    val holidayNight11hVndDisplay: String,
    val ppeProvidedDisplay: String,
    val ppeDetailsDisplay: String,
    val otherBenefitsDisplay: String
)

data class RecruitmentPostDetailDocumentsViewModel(
    val requireOriginalCccdAndCopy: Boolean,
    val requireOriginalCccdAndCopyDisplay: String,
    val requireCertifiedResume: Boolean,
    val requireCertifiedResumeDisplay: String,
    val requireHealthCertificateWithin6Months: Boolean,
    val requireHealthCertificateWithin6MonthsDisplay: String,
    val requirePhoto3x4: Boolean,
    val requirePhoto3x4Display: String,
    val requireDegreeOrCertificate: Boolean,
    val requireDegreeOrCertificateDisplay: String,
    val requireSocialInsuranceBook: Boolean,
    val requireSocialInsuranceBookDisplay: String,
    val requireOtherDocuments: Boolean,
    val requireOtherDocumentsDisplay: String,
    val otherDocumentsTextDisplay: String
)

data class RecruitmentPostDetailViewModel(
    val briefId: String,
    val version: Int,
    val status: String,
    val createdByDisplayName: String,
    val updatedByDisplayName: String,
    val publishedAtDisplay: String,
    val updatedAtDisplay: String,
    val section1General: RecruitmentPostDetailGeneralViewModel,
    val section2CandidateRequirements: RecruitmentPostDetailCandidateViewModel,
    val section3CompensationBenefits: RecruitmentPostDetailCompensationViewModel,
    val section4ApplicationDocuments: RecruitmentPostDetailDocumentsViewModel
)

object RecruitmentPostContract {
    const val DEFAULT_PAGE_SIZE = 10
    const val MAX_PAGE_SIZE = 10
    const val SERVER_MAX_PAGE_SIZE = 15
    const val AGE_MIN = 15
    const val AGE_MAX = 70
    const val MAX_EXPECTED_HEADCOUNT = 1_000_000
    const val UNPROVIDED_LABEL = "Chưa cung cấp"
    const val DEFAULT_SUPPORT_HOTLINE = "0366 060 116"

    internal val UUID_PATTERN = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )
    private val PROJECT_ID_PATTERN = Regex("^[a-zA-Z0-9][a-zA-Z0-9._:-]{0,127}$")
    private val VND_STRING_PATTERN = Regex("^(0|[1-9][0-9]*)$")
    private val MANAGER_PHONE_PATTERN = Regex("^[0-9+(). -]{6,32}$")
    private val CONTROL_CHAR_PATTERN = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    internal val LABOR_TYPE_KEY_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9_]{0,63}$")
    internal val LOCATION_CODE_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9_-]{0,63}$")
    internal val ISO_TIMESTAMP_PATTERN = Regex(
        "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d{1,9})?(?:Z|[+-]\\d{2}:\\d{2})$"
    )
    private val MAX_SAFE_VND = BigInteger.valueOf(9_007_199_254_740_991L)

    val ENVIRONMENT_TYPE_LABELS: Map<String, String> = mapOf(
        "CLEAN_ROOM" to "Phòng sạch",
        "NORMAL_ROOM" to "Phòng thường",
        "SEMI_CLEAN_ROOM" to "Phòng bán sạch"
    )

    val WORK_POSTURE_LABELS: Map<String, String> = mapOf(
        "STANDING" to "Đứng",
        "SITTING" to "Ngồi"
    )

    val SHIFT_PATTERN_LABELS: Map<String, String> = mapOf(
        "DAY_ONLY" to "Chuyên ngày",
        "TWO_SHIFTS" to "Hai ca",
        "THREE_SHIFTS" to "Ba ca",
        "OTHER" to "Khác"
    )

    val GENDER_REQUIREMENT_LABELS: Map<String, String> = mapOf(
        "FEMALE" to "Nữ",
        "MALE" to "Nam",
        "ANY" to "Nam/Nữ"
    )

    val EDUCATION_REQUIREMENT_LABELS: Map<String, String> = mapOf(
        "SECONDARY" to "THCS (Cấp 2)",
        "HIGH_SCHOOL" to "THPT (Cấp 3)",
        "NONE" to "Không yêu cầu"
    )

    private val POST_ITEM_KEYS = setOf(
        "brief_id",
        "version",
        "status",
        "project",
        "industrial_park",
        "province",
        "published_at",
        "updated_at",
        "withdrawn_at",
        "created_by_display_name",
        "updated_by_display_name",
        "withdrawn_by_display_name",
        "general",
        "candidate",
        "compensation",
        "documents",
        "allowed_actions"
    )

    private val PROJECT_KEYS = setOf("project_id", "display_name")
    private val INDUSTRIAL_PARK_KEYS = setOf("industrial_park_id", "industrial_park_code", "display_name", "active")
    private val PROVINCE_KEYS = setOf("province_id", "province_code", "display_name")
    private val LABOR_TYPE_KEYS = setOf("labor_type_key", "display_name")
    private val ALLOWED_ACTIONS_KEYS = setOf("can_edit", "can_withdraw")

    private val GENERAL_KEYS = setOf(
        "customer_name",
        "investment_origin",
        "manufacturing_industry",
        "job_description",
        "environment_types",
        "work_postures",
        "shift_pattern",
        "shift_details",
        "manager_name",
        "manager_phone",
        "labor_types",
        "supply_schedule_text",
        "expected_headcount"
    )

    private val CANDIDATE_KEYS = setOf(
        "age_min",
        "age_max",
        "gender_requirement",
        "education_requirement",
        "experience_required",
        "experience_details",
        "accept_former_customer_workers",
        "entry_assessment_text",
        "other_requirements_text"
    )

    private val COMPENSATION_KEYS = setOf(
        "base_salary_vnd",
        "base_salary_conditions",
        "attendance_bonus_vnd",
        "attendance_bonus_conditions",
        "living_allowance_vnd",
        "living_allowance_conditions",
        "seniority_allowance_vnd",
        "seniority_allowance_conditions",
        "eyesight_allowance_vnd",
        "eyesight_allowance_conditions",
        "other_allowance_text",
        "average_income_min_vnd",
        "average_income_max_vnd",
        "salary_payment_schedule",
        "salary_advance_available",
        "salary_advance_amount_vnd",
        "salary_advance_schedule",
        "weekly_salary_available",
        "weekly_salary_payment_schedule",
        "day_shift_8h_vnd",
        "day_shift_11h_vnd",
        "night_shift_8h_vnd",
        "night_shift_11h_vnd",
        "sunday_day_11h_vnd",
        "sunday_night_11h_vnd",
        "holiday_day_11h_vnd",
        "holiday_night_11h_vnd",
        "ppe_provided",
        "ppe_details",
        "other_benefits"
    )

    private val DOCUMENTS_KEYS = setOf(
        "require_original_cccd_and_copy",
        "require_certified_resume",
        "require_health_certificate_within_6_months",
        "require_photo_3x4",
        "require_degree_or_certificate",
        "require_social_insurance_book",
        "require_other_documents",
        "other_documents_text"
    )

    private val LIST_DATA_REQUIRED_KEYS = setOf(
        "items",
        "page_size",
        "has_more",
        "next_cursor",
        "snapshot_token"
    )

    private val LIST_DATA_KEYS = setOf(
        "items",
        "page_size",
        "has_more",
        "next_cursor",
        "snapshot_token",
        "total_count",
        "industrial_parks",
        "labor_types"
    )

    private val FACET_INDUSTRIAL_PARK_KEYS = setOf(
        "industrial_park_id",
        "industrial_park_code",
        "display_name",
        "active",
        "job_count"
    )

    private val FACET_LABOR_TYPE_KEYS = setOf(
        "labor_type_key",
        "display_name",
        "job_count"
    )

    private val DETAIL_DATA_KEYS = setOf("post")
    private val MUTATION_DATA_KEYS = setOf("post", "changed", "replayed")
    private val CONTEXT_KEYS = setOf(
        "can_create",
        "managed_projects",
        "filter_projects",
        "provinces",
        "industrial_parks",
        "labor_types"
    )
    private val CONTEXT_PROVINCE_KEYS = setOf("province_id", "province_code", "display_name", "active")
    private val CONTEXT_INDUSTRIAL_PARK_KEYS = setOf(
        "industrial_park_id",
        "industrial_park_code",
        "province_id",
        "display_name",
        "active"
    )
    private val CONTEXT_LABOR_TYPE_KEYS = setOf("labor_type_key", "display_name", "active")

    val ERROR_MESSAGES: Map<String, String> = mapOf(
        "UNAUTHENTICATED" to "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.",
        "ACTOR_NOT_AVAILABLE" to "Tài khoản hiện không khả dụng.",
        "RECRUITMENT_POST_ACCESS_DENIED" to "Bạn không có quyền thao tác với tin tuyển dụng này.",
        "RECRUITMENT_POST_NOT_FOUND" to "Tin tuyển dụng không còn hiệu lực.",
        "RECRUITMENT_POST_SNAPSHOT_INVALID" to "Danh sách tin tuyển dụng đã thay đổi, đang làm mới dữ liệu.",
        "RECRUITMENT_POST_STALE" to "Tin tuyển dụng đã được cập nhật bởi phiên khác. Đang tải lại bản mới nhất.",
        "RECRUITMENT_POST_ALREADY_WITHDRAWN" to "Tin tuyển dụng này đã được rút trước đó.",
        "RECRUITMENT_POST_CONTENT_INVALID" to "Nội dung tin tuyển dụng chưa hợp lệ. Vui lòng kiểm tra lại các mục bắt buộc.",
        "RECRUITMENT_POST_INPUT_INVALID" to "Dữ liệu gửi lên chưa đúng định dạng.",
        "RECRUITMENT_POST_ACTOR_PHONE_REQUIRED" to "Bạn cần cập nhật Số điện thoại trong Hồ sơ cá nhân trước khi đăng tin tuyển dụng.",
        "RECRUITMENT_POST_IDEMPOTENCY_CONFLICT" to "Yêu cầu trùng khóa thao tác nhưng nội dung đã thay đổi. Vui lòng gửi lại.",
        "RECRUITMENT_POST_IDEMPOTENCY_INVALID" to "Mã chống gửi trùng không hợp lệ.",
        "CLIENT_AUTHORITY_FIELD_FORBIDDEN" to "Yêu cầu chứa trường quyền không hợp lệ.",
        "RECRUITMENT_POST_UNAVAILABLE" to "Không thể tải hoặc lưu dữ liệu tin tuyển dụng lúc này. Vui lòng thử lại."
    )

    fun errorMessageForCode(code: String?): String {
        val normalized = code?.trim()?.uppercase(Locale.ROOT)
        return ERROR_MESSAGES[normalized] ?: ERROR_MESSAGES.getValue("RECRUITMENT_POST_UNAVAILABLE")
    }

    fun buildListPath(
        pageSize: Int = DEFAULT_PAGE_SIZE,
        cursor: String? = null,
        snapshotToken: String? = null,
        industrialParkId: String? = null,
        laborTypeKey: String? = null,
        includeFacets: Boolean = false
    ): String {
        val safePageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)
        val cleanCursor = cursor?.trim().orEmpty()
        val cleanSnapshot = snapshotToken?.trim().orEmpty()
        val cleanParkId = industrialParkId?.trim().orEmpty()
        val cleanLaborKey = laborTypeKey?.trim().orEmpty()
        val builder = "https://placeholder.local/api/recruitment-posts"
            .toHttpUrlOrNull()!!
            .newBuilder()
        if (includeFacets) {
            builder.addQueryParameter("include_facets", "true")
        }
        builder.addQueryParameter("page_size", safePageSize.toString())
        if (cleanParkId.isNotEmpty()) {
            builder.addQueryParameter("industrial_park_id", cleanParkId)
        }
        if (cleanLaborKey.isNotEmpty()) {
            builder.addQueryParameter("labor_type_key", cleanLaborKey)
        }
        if (cleanCursor.isNotEmpty() && cleanSnapshot.isNotEmpty()) {
            builder.addQueryParameter("snapshot_token", cleanSnapshot)
            builder.addQueryParameter("cursor", cleanCursor)
        }
        val built = builder.build()
        return buildString {
            append(built.encodedPath)
            built.encodedQuery?.let { query ->
                append('?')
                append(query)
            }
        }
    }

    fun buildContextPath(includeActorPhone: Boolean = false): String =
        if (includeActorPhone) "/api/recruitment-posts/context?include_actor_phone=true"
        else "/api/recruitment-posts/context"

    fun buildMinePath(
        pageSize: Int = DEFAULT_PAGE_SIZE,
        cursor: String? = null,
        snapshotToken: String? = null
    ): String {
        val safePageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE)
        val cleanCursor = cursor?.trim().orEmpty()
        val cleanSnapshot = snapshotToken?.trim().orEmpty()
        val builder = "https://placeholder.local/api/recruitment-posts/mine"
            .toHttpUrlOrNull()!!
            .newBuilder()
        builder.addQueryParameter("page_size", safePageSize.toString())
        if (cleanCursor.isNotEmpty() && cleanSnapshot.isNotEmpty()) {
            builder.addQueryParameter("snapshot_token", cleanSnapshot)
            builder.addQueryParameter("cursor", cleanCursor)
        }
        val built = builder.build()
        return buildString {
            append(built.encodedPath)
            built.encodedQuery?.let { query ->
                append('?')
                append(query)
            }
        }
    }

    fun buildDetailPath(briefId: String): String {
        val cleanBriefId = briefId.trim()
        val builder = "https://placeholder.local/api/recruitment-posts"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(cleanBriefId)
            .build()
        return builder.encodedPath
    }

    fun buildWithdrawPath(briefId: String): String = "${buildDetailPath(briefId)}/withdraw"

    fun mergeUniqueItems(
        current: List<RecruitmentPostItem>,
        incoming: List<RecruitmentPostItem>
    ): List<RecruitmentPostItem> {
        val result = ArrayList<RecruitmentPostItem>(current.size + incoming.size)
        val indexById = HashMap<String, Int>()
        for (item in current) {
            indexById[item.briefId] = result.size
            result.add(item)
        }
        for (item in incoming) {
            val existingIdx = indexById[item.briefId]
            if (existingIdx != null) {
                result[existingIdx] = item
            } else {
                indexById[item.briefId] = result.size
                result.add(item)
            }
        }
        return result
    }

    fun formatText(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isNotEmpty()) trimmed else UNPROVIDED_LABEL
    }

    fun formatVnd(canonicalVnd: String?): String {
        val trimmed = canonicalVnd?.trim().orEmpty()
        if (trimmed.isEmpty() || !VND_STRING_PATTERN.matches(trimmed)) {
            return UNPROVIDED_LABEL
        }
        if (trimmed == "0") {
            return "0 đ"
        }
        return SalaryAdvanceContract.formatVndAmount(trimmed)
    }

    fun formatHeadcount(headcount: Int?): String {
        if (headcount == null || headcount < 0) return UNPROVIDED_LABEL
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        return "${nf.format(headcount)} người"
    }

    fun formatAgeBound(age: Int?): String {
        if (age == null || age < AGE_MIN || age > AGE_MAX) return UNPROVIDED_LABEL
        return "$age tuổi"
    }

    fun formatAgeRange(ageMin: Int?, ageMax: Int?): String {
        val hasMin = ageMin != null && ageMin in AGE_MIN..AGE_MAX
        val hasMax = ageMax != null && ageMax in AGE_MIN..AGE_MAX
        return when {
            hasMin && hasMax -> if (ageMin == ageMax) "$ageMin tuổi" else "$ageMin – $ageMax tuổi"
            hasMin -> "Từ $ageMin tuổi"
            hasMax -> "Đến $ageMax tuổi"
            else -> UNPROVIDED_LABEL
        }
    }

    fun formatIncomeRange(minVnd: String?, maxVnd: String?): String {
        val minFormatted = formatVnd(minVnd)
        val maxFormatted = formatVnd(maxVnd)
        val hasMin = minFormatted != UNPROVIDED_LABEL
        val hasMax = maxFormatted != UNPROVIDED_LABEL
        return when {
            hasMin && hasMax -> if (minFormatted == maxFormatted) minFormatted else "$minFormatted – $maxFormatted"
            hasMin -> "Từ $minFormatted"
            hasMax -> "Đến $maxFormatted"
            else -> UNPROVIDED_LABEL
        }
    }

    fun formatTimestampVi(isoUtc: String?): String {
        val trimmed = isoUtc?.trim().orEmpty()
        if (trimmed.isEmpty()) return UNPROVIDED_LABEL
        val normalized = trimmed.replace(Regex("\\.(\\d{1,9})(?=Z|[+-])")) { match ->
            "." + match.groupValues[1].take(3).padEnd(3, '0')
        }
        val formatted = SalaryAdvanceContract.formatDateTimeVi(normalized)
        return if (formatted == "—" || formatted.isBlank()) UNPROVIDED_LABEL else formatted
    }

    fun toCardViewModel(item: RecruitmentPostItem): RecruitmentPostCardViewModel {
        val projectName = formatText(item.project.displayName)
        val customerNameDisplay = formatText(item.general.customerName)
        val provinceName = formatText(item.province.displayName)
        val industrialParkName = formatText(item.industrialPark.displayName)
        val locationDisplay = "$provinceName · $industrialParkName"
        val jobDescriptionDisplay = formatText(item.general.jobDescription)
        val laborTypesDisplay = if (item.general.laborTypes.isNotEmpty()) {
            item.general.laborTypes.joinToString(", ") { it.displayName }
        } else {
            UNPROVIDED_LABEL
        }
        val expectedHeadcountDisplay = formatHeadcount(item.general.expectedHeadcount)
        val genderDisplay = GENDER_REQUIREMENT_LABELS[item.candidate.genderRequirement] ?: UNPROVIDED_LABEL
        val ageRangeDisplay = formatAgeRange(item.candidate.ageMin, item.candidate.ageMax)
        val genderAndAgeDisplay = "$genderDisplay · Độ tuổi: $ageRangeDisplay"
        val baseSalaryDisplay = formatVnd(item.compensation.baseSalaryVnd)
        val incomeRangeDisplay = formatIncomeRange(
            item.compensation.averageIncomeMinVnd,
            item.compensation.averageIncomeMaxVnd
        )
        val baseSalaryAndIncomeDisplay = "LCB: $baseSalaryDisplay · Thu nhập: $incomeRangeDisplay"
        // Contact person MUST come from created_by_display_name, NEVER general.manager_name
        val createdByDisplayName = formatText(item.createdByDisplayName)
        val contactPhoneDisplay = formatText(item.general.managerPhone)
        val contactDisplay = "$createdByDisplayName · $contactPhoneDisplay"
        val updatedAtDisplay = formatTimestampVi(item.updatedAt)

        return RecruitmentPostCardViewModel(
            briefId = item.briefId,
            version = item.version,
            projectName = projectName,
            customerNameDisplay = customerNameDisplay,
            provinceName = provinceName,
            industrialParkName = industrialParkName,
            locationDisplay = locationDisplay,
            jobDescriptionDisplay = jobDescriptionDisplay,
            laborTypesDisplay = laborTypesDisplay,
            expectedHeadcountDisplay = expectedHeadcountDisplay,
            genderDisplay = genderDisplay,
            ageRangeDisplay = ageRangeDisplay,
            genderAndAgeDisplay = genderAndAgeDisplay,
            baseSalaryDisplay = baseSalaryDisplay,
            incomeRangeDisplay = incomeRangeDisplay,
            baseSalaryAndIncomeDisplay = baseSalaryAndIncomeDisplay,
            contactPersonDisplay = createdByDisplayName,
            contactPhoneDisplay = contactPhoneDisplay,
            contactDisplay = contactDisplay,
            createdByDisplayName = createdByDisplayName,
            updatedAtDisplay = updatedAtDisplay,
            industrialParkId = item.industrialPark.industrialParkId,
            laborTypes = item.general.laborTypes,
            status = item.status,
            withdrawnAtDisplay = item.withdrawnAt?.let { formatTimestampVi(it) },
            projectId = item.project.projectId,
            allowedActions = item.allowedActions
        )
    }

    internal fun formatEnvironmentTypes(environmentTypes: List<String>): String {
        return if (environmentTypes.isNotEmpty()) {
            environmentTypes.joinToString(", ") { code ->
                ENVIRONMENT_TYPE_LABELS[code] ?: code
            }
        } else {
            UNPROVIDED_LABEL
        }
    }

    internal fun formatWorkPostures(workPostures: List<String>): String {
        return if (workPostures.isNotEmpty()) {
            workPostures.joinToString(", ") { code ->
                WORK_POSTURE_LABELS[code] ?: code
            }
        } else {
            UNPROVIDED_LABEL
        }
    }

    internal fun formatLaborTypes(laborTypes: List<RecruitmentPostLaborTypeSummary>): String {
        return if (laborTypes.isNotEmpty()) {
            laborTypes.joinToString(", ") { it.displayName }
        } else {
            UNPROVIDED_LABEL
        }
    }

    fun toDetailCandidateViewModel(
        candidate: RecruitmentPostCandidateSection,
        genderLabelOverride: String? = null
    ): RecruitmentPostDetailCandidateViewModel {
        val cleanGenderOverride = genderLabelOverride?.trim()?.takeIf { it.isNotEmpty() }
        return RecruitmentPostDetailCandidateViewModel(
            ageFromDisplay = formatAgeBound(candidate.ageMin),
            ageToDisplay = formatAgeBound(candidate.ageMax),
            ageRangeDisplay = formatAgeRange(candidate.ageMin, candidate.ageMax),
            genderDisplay = cleanGenderOverride
                ?: GENDER_REQUIREMENT_LABELS[candidate.genderRequirement]
                ?: UNPROVIDED_LABEL,
            minimumEducationDisplay = EDUCATION_REQUIREMENT_LABELS[candidate.educationRequirement]
                ?: UNPROVIDED_LABEL,
            experienceRequiredDisplay = if (candidate.experienceRequired) "Có" else "Không",
            experienceDetailsDisplay = if (candidate.experienceRequired) {
                formatText(candidate.experienceDetails)
            } else {
                "Không yêu cầu kinh nghiệm"
            },
            acceptsFormerWorkersDisplay = if (candidate.acceptFormerCustomerWorkers) {
                "Có nhận"
            } else {
                "Không nhận"
            },
            entryTestFormatDisplay = formatText(candidate.entryAssessmentText),
            otherRequirementsDisplay = formatText(candidate.otherRequirementsText)
        )
    }

    fun toDetailCompensationViewModel(
        compensation: RecruitmentPostCompensationSection
    ): RecruitmentPostDetailCompensationViewModel {
        return RecruitmentPostDetailCompensationViewModel(
            baseSalaryVndDisplay = formatVnd(compensation.baseSalaryVnd),
            baseSalaryConditionsDisplay = formatText(compensation.baseSalaryConditions),
            attendanceBonusVndDisplay = formatVnd(compensation.attendanceBonusVnd),
            attendanceBonusConditionsDisplay = formatText(compensation.attendanceBonusConditions),
            livingAllowanceVndDisplay = formatVnd(compensation.livingAllowanceVnd),
            livingAllowanceConditionsDisplay = formatText(compensation.livingAllowanceConditions),
            seniorityAllowanceVndDisplay = formatVnd(compensation.seniorityAllowanceVnd),
            seniorityAllowanceConditionsDisplay = formatText(compensation.seniorityAllowanceConditions),
            eyesightAllowanceVndDisplay = formatVnd(compensation.eyesightAllowanceVnd),
            eyesightAllowanceConditionsDisplay = formatText(compensation.eyesightAllowanceConditions),
            otherAllowanceTextDisplay = formatText(compensation.otherAllowanceText),
            averageIncomeMinVndDisplay = formatVnd(compensation.averageIncomeMinVnd),
            averageIncomeMaxVndDisplay = formatVnd(compensation.averageIncomeMaxVnd),
            incomeRangeDisplay = formatIncomeRange(
                compensation.averageIncomeMinVnd,
                compensation.averageIncomeMaxVnd
            ),
            salaryPaymentScheduleDisplay = formatText(compensation.salaryPaymentSchedule),
            salaryAdvanceAvailableDisplay = if (compensation.salaryAdvanceAvailable) "Có" else "Không",
            salaryAdvanceAmountVndDisplay = if (compensation.salaryAdvanceAvailable) {
                formatVnd(compensation.salaryAdvanceAmountVnd)
            } else {
                UNPROVIDED_LABEL
            },
            salaryAdvanceScheduleDisplay = if (compensation.salaryAdvanceAvailable) {
                formatText(compensation.salaryAdvanceSchedule)
            } else {
                UNPROVIDED_LABEL
            },
            weeklySalaryAvailableDisplay = if (compensation.weeklySalaryAvailable) "Có" else "Không",
            weeklySalaryPaymentScheduleDisplay = if (compensation.weeklySalaryAvailable) {
                formatText(compensation.weeklySalaryPaymentSchedule)
            } else {
                UNPROVIDED_LABEL
            },
            dayShift8hVndDisplay = formatVnd(compensation.dayShift8hVnd),
            dayShift11hVndDisplay = formatVnd(compensation.dayShift11hVnd),
            nightShift8hVndDisplay = formatVnd(compensation.nightShift8hVnd),
            nightShift11hVndDisplay = formatVnd(compensation.nightShift11hVnd),
            sundayDay11hVndDisplay = formatVnd(compensation.sundayDay11hVnd),
            sundayNight11hVndDisplay = formatVnd(compensation.sundayNight11hVnd),
            holidayDay11hVndDisplay = formatVnd(compensation.holidayDay11hVnd),
            holidayNight11hVndDisplay = formatVnd(compensation.holidayNight11hVnd),
            ppeProvidedDisplay = if (compensation.ppeProvided) "Có cấp phát" else "Không",
            ppeDetailsDisplay = formatText(compensation.ppeDetails),
            otherBenefitsDisplay = formatText(compensation.otherBenefits)
        )
    }

    fun toDetailDocumentsViewModel(
        documents: RecruitmentPostDocumentsSection
    ): RecruitmentPostDetailDocumentsViewModel {
        val docRequiredLabel: (Boolean) -> String = { required ->
            if (required) "Có yêu cầu" else "Không"
        }
        return RecruitmentPostDetailDocumentsViewModel(
            requireOriginalCccdAndCopy = documents.requireOriginalCccdAndCopy,
            requireOriginalCccdAndCopyDisplay = docRequiredLabel(documents.requireOriginalCccdAndCopy),
            requireCertifiedResume = documents.requireCertifiedResume,
            requireCertifiedResumeDisplay = docRequiredLabel(documents.requireCertifiedResume),
            requireHealthCertificateWithin6Months = documents.requireHealthCertificateWithin6Months,
            requireHealthCertificateWithin6MonthsDisplay = docRequiredLabel(
                documents.requireHealthCertificateWithin6Months
            ),
            requirePhoto3x4 = documents.requirePhoto3x4,
            requirePhoto3x4Display = docRequiredLabel(documents.requirePhoto3x4),
            requireDegreeOrCertificate = documents.requireDegreeOrCertificate,
            requireDegreeOrCertificateDisplay = docRequiredLabel(documents.requireDegreeOrCertificate),
            requireSocialInsuranceBook = documents.requireSocialInsuranceBook,
            requireSocialInsuranceBookDisplay = docRequiredLabel(documents.requireSocialInsuranceBook),
            requireOtherDocuments = documents.requireOtherDocuments,
            requireOtherDocumentsDisplay = docRequiredLabel(documents.requireOtherDocuments),
            otherDocumentsTextDisplay = if (documents.requireOtherDocuments) {
                formatText(documents.otherDocumentsText)
            } else {
                "Không yêu cầu giấy tờ khác"
            }
        )
    }

    fun toDetailViewModel(item: RecruitmentPostItem): RecruitmentPostDetailViewModel {
        val environmentTypesDisplay = formatEnvironmentTypes(item.general.environmentTypes)
        val workPosturesDisplay = formatWorkPostures(item.general.workPostures)
        val shiftPatternDisplay = SHIFT_PATTERN_LABELS[item.general.shiftPattern] ?: UNPROVIDED_LABEL
        val laborTypesDisplay = formatLaborTypes(item.general.laborTypes)
        val createdByDisplayName = formatText(item.createdByDisplayName)

        return RecruitmentPostDetailViewModel(
            briefId = item.briefId,
            version = item.version,
            status = item.status,
            createdByDisplayName = createdByDisplayName,
            updatedByDisplayName = formatText(item.updatedByDisplayName),
            publishedAtDisplay = formatTimestampVi(item.publishedAt),
            updatedAtDisplay = formatTimestampVi(item.updatedAt),
            section1General = RecruitmentPostDetailGeneralViewModel(
                projectName = formatText(item.project.displayName),
                industrialParkName = formatText(item.industrialPark.displayName),
                provinceName = formatText(item.province.displayName),
                customerNameDisplay = formatText(item.general.customerName),
                investmentOriginDisplay = formatText(item.general.investmentOrigin),
                manufacturingIndustryDisplay = formatText(item.general.manufacturingIndustry),
                jobDescriptionDisplay = formatText(item.general.jobDescription),
                environmentTypesDisplay = environmentTypesDisplay,
                workPosturesDisplay = workPosturesDisplay,
                shiftPatternDisplay = shiftPatternDisplay,
                shiftDetailsDisplay = formatText(item.general.shiftDetails),
                // Contact person MUST come from created_by_display_name, NEVER general.manager_name
                contactPersonDisplay = createdByDisplayName,
                contactPhoneDisplay = formatText(item.general.managerPhone),
                laborTypesDisplay = laborTypesDisplay,
                supplyScheduleTextDisplay = formatText(item.general.supplyScheduleText),
                expectedHeadcountDisplay = formatHeadcount(item.general.expectedHeadcount)
            ),
            section2CandidateRequirements = toDetailCandidateViewModel(item.candidate),
            section3CompensationBenefits = toDetailCompensationViewModel(item.compensation),
            section4ApplicationDocuments = toDetailDocumentsViewModel(item.documents)
        )
    }

    fun parseListEnvelope(
        root: JSONObject,
        allowWithdrawn: Boolean = false
    ): RecruitmentPostListResult {
        if (!root.has("ok") || root.opt("ok") != true) {
            throw contractInvalid("Phản hồi danh sách tin tuyển dụng thiếu cờ ok=true.")
        }
        val data = root.optJSONObject("data")
            ?: throw contractInvalid("Phản hồi danh sách tin tuyển dụng thiếu data.")
        return parseListData(data, allowWithdrawn = allowWithdrawn)
    }

    fun parseDetailEnvelope(root: JSONObject): RecruitmentPostItem {
        if (!root.has("ok") || root.opt("ok") != true) {
            throw contractInvalid("Phản hồi chi tiết tin tuyển dụng thiếu cờ ok=true.")
        }
        val data = root.optJSONObject("data")
            ?: throw contractInvalid("Phản hồi chi tiết tin tuyển dụng thiếu data.")
        return parseDetailData(data)
    }

    fun parseContextEnvelope(root: JSONObject): RecruitmentPostContext {
        if (!root.has("ok") || root.opt("ok") != true) {
            throw contractInvalid("Phản hồi ngữ cảnh tin tuyển dụng thiếu cờ ok=true.")
        }
        val data = root.optJSONObject("data")
            ?: throw contractInvalid("Phản hồi ngữ cảnh tin tuyển dụng thiếu data.")
        requireRequiredKeys(data, CONTEXT_KEYS, "context data")
        val canCreate = requireBoolean(data, "can_create")
        val hasActorPhoneField = data.has("actor_phone")
        val actorPhone = if (hasActorPhoneField && !data.isNull("actor_phone")) {
            val rawPhone = data.opt("actor_phone")
            if (rawPhone !is String) {
                throw contractInvalid("Trường actor_phone phải là String hoặc null.")
            }
            rawPhone.trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }

        fun parseProjectList(arr: JSONArray?, label: String): List<RecruitmentPostProjectSummary> {
            if (arr == null) throw contractInvalid("$label phải là mảng.")
            return buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: throw contractInvalid("$label[$i] không phải object.")
                    requireRequiredKeys(obj, PROJECT_KEYS, "$label[$i]")
                    add(
                        RecruitmentPostProjectSummary(
                            projectId = requireProjectId(obj, "project_id"),
                            displayName = requireNonEmptyString(obj, "display_name")
                        )
                    )
                }
            }
        }

        val managedProjects = parseProjectList(data.optJSONArray("managed_projects"), "managed_projects")
        val filterProjects = parseProjectList(data.optJSONArray("filter_projects"), "filter_projects")

        val provincesArr = data.optJSONArray("provinces") ?: throw contractInvalid("provinces phải là mảng.")
        val provinces = buildList(provincesArr.length()) {
            for (i in 0 until provincesArr.length()) {
                val obj = provincesArr.optJSONObject(i) ?: throw contractInvalid("provinces[$i] không phải object.")
                requireRequiredKeys(obj, CONTEXT_PROVINCE_KEYS, "provinces[$i]")
                val code = requireNonEmptyString(obj, "province_code")
                if (!LOCATION_CODE_PATTERN.matches(code)) {
                    throw contractInvalid("province_code không hợp lệ.")
                }
                add(
                    RecruitmentPostContextProvinceOption(
                        provinceId = requireUuid(obj, "province_id"),
                        provinceCode = code,
                        displayName = requireNonEmptyString(obj, "display_name"),
                        active = requireBoolean(obj, "active")
                    )
                )
            }
        }

        val parksArr = data.optJSONArray("industrial_parks")
            ?: throw contractInvalid("industrial_parks phải là mảng.")
        val industrialParks = buildList(parksArr.length()) {
            for (i in 0 until parksArr.length()) {
                val obj = parksArr.optJSONObject(i) ?: throw contractInvalid("industrial_parks[$i] không phải object.")
                requireRequiredKeys(obj, CONTEXT_INDUSTRIAL_PARK_KEYS, "industrial_parks[$i]")
                val code = requireNonEmptyString(obj, "industrial_park_code")
                if (!LOCATION_CODE_PATTERN.matches(code)) {
                    throw contractInvalid("industrial_park_code không hợp lệ.")
                }
                add(
                    RecruitmentPostContextIndustrialParkOption(
                        industrialParkId = requireUuid(obj, "industrial_park_id"),
                        industrialParkCode = code,
                        provinceId = requireUuid(obj, "province_id"),
                        displayName = requireNonEmptyString(obj, "display_name"),
                        active = requireBoolean(obj, "active")
                    )
                )
            }
        }

        val laborArr = data.optJSONArray("labor_types") ?: throw contractInvalid("labor_types phải là mảng.")
        val laborTypes = buildList(laborArr.length()) {
            for (i in 0 until laborArr.length()) {
                val obj = laborArr.optJSONObject(i) ?: throw contractInvalid("labor_types[$i] không phải object.")
                requireRequiredKeys(obj, CONTEXT_LABOR_TYPE_KEYS, "labor_types[$i]")
                val key = requireNonEmptyString(obj, "labor_type_key")
                if (!LABOR_TYPE_KEY_PATTERN.matches(key)) {
                    throw contractInvalid("labor_type_key không hợp lệ.")
                }
                add(
                    RecruitmentPostContextLaborTypeOption(
                        laborTypeKey = key,
                        displayName = requireNonEmptyString(obj, "display_name"),
                        active = requireBoolean(obj, "active")
                    )
                )
            }
        }

        return RecruitmentPostContext(
            canCreate = canCreate,
            managedProjects = managedProjects,
            filterProjects = filterProjects,
            provinces = provinces,
            industrialParks = industrialParks,
            laborTypes = laborTypes,
            actorPhone = actorPhone,
            hasActorPhoneField = hasActorPhoneField
        )
    }

    fun parseMutationEnvelope(root: JSONObject): RecruitmentPostMutationResult {
        if (!root.has("ok") || root.opt("ok") != true) {
            throw contractInvalid("Phản hồi cập nhật tin tuyển dụng thiếu cờ ok=true.")
        }
        val data = root.optJSONObject("data")
            ?: throw contractInvalid("Phản hồi cập nhật tin tuyển dụng thiếu data.")
        requireRequiredKeys(data, MUTATION_DATA_KEYS, "mutation data")
        val postObj = data.optJSONObject("post") ?: throw contractInvalid("Trường post không hợp lệ.")
        return RecruitmentPostMutationResult(
            post = parsePostItem(postObj),
            changed = requireBoolean(data, "changed"),
            replayed = requireBoolean(data, "replayed")
        )
    }

    fun parseListData(
        data: JSONObject,
        allowWithdrawn: Boolean = false
    ): RecruitmentPostListResult {
        requireRequiredKeys(data, LIST_DATA_REQUIRED_KEYS, "list data")
        val itemsArr = data.optJSONArray("items")
            ?: throw contractInvalid("Trường items phải là mảng.")
        val pageSize = requirePositiveInt(data, "page_size", 1, SERVER_MAX_PAGE_SIZE)
        val hasMore = requireBoolean(data, "has_more")
        val nextCursor = requireNullableNonEmptyString(data, "next_cursor")
        val snapshotToken = requireNonEmptyString(data, "snapshot_token")

        if (hasMore && nextCursor == null) {
            throw contractInvalid("has_more=true nhưng thiếu next_cursor.")
        }
        if (!hasMore && nextCursor != null) {
            throw contractInvalid("has_more=false nhưng next_cursor khác null.")
        }
        if (itemsArr.length() > pageSize) {
            throw contractInvalid("Số phần tử vượt quá page_size.")
        }

        val items = ArrayList<RecruitmentPostItem>(itemsArr.length())
        for (i in 0 until itemsArr.length()) {
            val itemObj = itemsArr.optJSONObject(i)
                ?: throw contractInvalid("Phần tử items[$i] không phải object.")
            val parsedItem = parsePostItem(itemObj)
            if (!allowWithdrawn && parsedItem.status != "PUBLISHED") {
                throw contractInvalid("Danh sách feed chỉ chấp nhận tin PUBLISHED.")
            }
            items.add(parsedItem)
        }

        val totalCount = if (data.has("total_count")) {
            requirePositiveInt(data, "total_count", 0, Int.MAX_VALUE)
        } else {
            null
        }

        val industrialParks = if (data.has("industrial_parks") && !data.isNull("industrial_parks")) {
            val parksArr = data.optJSONArray("industrial_parks")
                ?: throw contractInvalid("Trường industrial_parks phải là mảng.")
            val list = ArrayList<RecruitmentPostIndustrialParkSummary>(parksArr.length())
            for (i in 0 until parksArr.length()) {
                val parkObj = parksArr.optJSONObject(i)
                    ?: throw contractInvalid("Phần tử industrial_parks[$i] không phải object.")
                list.add(parseIndustrialParkSummary(parkObj, strictExactKeys = false))
            }
            list
        } else {
            emptyList()
        }

        val laborTypes = if (data.has("labor_types") && !data.isNull("labor_types")) {
            val laborArr = data.optJSONArray("labor_types")
                ?: throw contractInvalid("Trường labor_types phải là mảng.")
            val list = ArrayList<RecruitmentPostLaborTypeSummary>(laborArr.length())
            val seenLaborKeys = HashSet<String>()
            for (i in 0 until laborArr.length()) {
                val ltObj = laborArr.optJSONObject(i)
                    ?: throw contractInvalid("Phần tử labor_types[$i] không phải object.")
                list.add(parseLaborTypeFacetSummary(ltObj, seenLaborKeys))
            }
            list
        } else {
            emptyList()
        }

        return RecruitmentPostListResult(
            items = items,
            pageSize = pageSize,
            hasMore = hasMore,
            nextCursor = nextCursor,
            snapshotToken = snapshotToken,
            totalCount = totalCount,
            industrialParks = industrialParks,
            laborTypes = laborTypes
        )
    }

    private fun parseIndustrialParkSummary(
        parkObj: JSONObject,
        strictExactKeys: Boolean = true
    ): RecruitmentPostIndustrialParkSummary {
        requireRequiredKeys(
            parkObj,
            INDUSTRIAL_PARK_KEYS,
            if (strictExactKeys) "industrial_park" else "industrial_parks facet"
        )
        val industrialParkCode = requireNonEmptyString(parkObj, "industrial_park_code")
        if (!LOCATION_CODE_PATTERN.matches(industrialParkCode)) {
            throw contractInvalid("industrial_park_code không hợp lệ.")
        }
        val active = requireBoolean(parkObj, "active")
        val jobCount = if (!strictExactKeys && parkObj.has("job_count")) {
            requirePositiveInt(parkObj, "job_count", 0, Int.MAX_VALUE)
        } else {
            null
        }
        return RecruitmentPostIndustrialParkSummary(
            industrialParkId = requireUuid(parkObj, "industrial_park_id"),
            industrialParkCode = industrialParkCode,
            displayName = requireNonEmptyString(parkObj, "display_name"),
            active = active,
            jobCount = jobCount
        )
    }

    private fun parseLaborTypeFacetSummary(
        ltObj: JSONObject,
        seenLaborKeys: MutableSet<String>
    ): RecruitmentPostLaborTypeSummary {
        requireRequiredKeys(ltObj, LABOR_TYPE_KEYS, "labor_types facet")
        val key = requireNonEmptyString(ltObj, "labor_type_key")
        if (!LABOR_TYPE_KEY_PATTERN.matches(key) || !seenLaborKeys.add(key.lowercase(Locale.ROOT))) {
            throw contractInvalid("labor_type_key facet không hợp lệ hoặc bị trùng.")
        }
        val displayName = requireNonEmptyString(ltObj, "display_name")
        val jobCount = if (ltObj.has("job_count")) {
            requirePositiveInt(ltObj, "job_count", 0, Int.MAX_VALUE)
        } else {
            null
        }
        return RecruitmentPostLaborTypeSummary(
            laborTypeKey = key,
            displayName = displayName,
            jobCount = jobCount
        )
    }

    fun parseDetailData(data: JSONObject): RecruitmentPostItem {
        requireRequiredKeys(data, DETAIL_DATA_KEYS, "detail data")
        val postObj = data.optJSONObject("post")
            ?: throw contractInvalid("Trường post không hợp lệ.")
        return parsePostItem(postObj)
    }

    fun parsePostItem(obj: JSONObject): RecruitmentPostItem {
        requireRequiredKeys(obj, POST_ITEM_KEYS, "post item")
        val briefId = requireUuid(obj, "brief_id")
        val version = requirePositiveInt(obj, "version", 1, Int.MAX_VALUE)
        val status = requireNonEmptyString(obj, "status")
        if (status != "PUBLISHED" && status != "WITHDRAWN") {
            throw contractInvalid("status không hợp lệ: $status")
        }

        val projectObj = obj.optJSONObject("project")
            ?: throw contractInvalid("Thiếu project.")
        requireRequiredKeys(projectObj, PROJECT_KEYS, "project")
        val project = RecruitmentPostProjectSummary(
            projectId = requireProjectId(projectObj, "project_id"),
            displayName = requireNonEmptyString(projectObj, "display_name")
        )

        val parkObj = obj.optJSONObject("industrial_park")
            ?: throw contractInvalid("Thiếu industrial_park.")
        requireRequiredKeys(parkObj, INDUSTRIAL_PARK_KEYS, "industrial_park")
        val industrialParkCode = requireNonEmptyString(parkObj, "industrial_park_code")
        if (!LOCATION_CODE_PATTERN.matches(industrialParkCode)) {
            throw contractInvalid("industrial_park_code không hợp lệ.")
        }
        val industrialPark = RecruitmentPostIndustrialParkSummary(
            industrialParkId = requireUuid(parkObj, "industrial_park_id"),
            industrialParkCode = industrialParkCode,
            displayName = requireNonEmptyString(parkObj, "display_name"),
            active = requireBoolean(parkObj, "active")
        )

        val provinceObj = obj.optJSONObject("province")
            ?: throw contractInvalid("Thiếu province.")
        requireRequiredKeys(provinceObj, PROVINCE_KEYS, "province")
        val provinceCode = requireNonEmptyString(provinceObj, "province_code")
        if (!LOCATION_CODE_PATTERN.matches(provinceCode)) {
            throw contractInvalid("province_code không hợp lệ.")
        }
        val province = RecruitmentPostProvinceSummary(
            provinceId = requireUuid(provinceObj, "province_id"),
            provinceCode = provinceCode,
            displayName = requireNonEmptyString(provinceObj, "display_name")
        )

        val publishedAt = requireIsoTimestamp(obj, "published_at")
        val updatedAt = requireIsoTimestamp(obj, "updated_at")
        val withdrawnAtRaw = requireNullableNonEmptyString(obj, "withdrawn_at")
        if (withdrawnAtRaw != null && !ISO_TIMESTAMP_PATTERN.matches(withdrawnAtRaw)) {
            throw contractInvalid("withdrawn_at không đúng định dạng ISO.")
        }
        val createdByDisplayName = requireNonEmptyString(obj, "created_by_display_name")
        val updatedByDisplayName = requireNonEmptyString(obj, "updated_by_display_name")
        val withdrawnByDisplayName = requireNullableNonEmptyString(obj, "withdrawn_by_display_name")

        if (status == "PUBLISHED" && (withdrawnAtRaw != null || withdrawnByDisplayName != null)) {
            throw contractInvalid("Tin PUBLISHED không được có thông tin withdrawn.")
        }
        if (status == "WITHDRAWN" && (withdrawnAtRaw == null || withdrawnByDisplayName == null)) {
            throw contractInvalid("Tin WITHDRAWN bắt buộc có thông tin withdrawn.")
        }

        val generalObj = obj.optJSONObject("general")
            ?: throw contractInvalid("Thiếu general.")
        val general = parseGeneralSection(generalObj)

        val candidateObj = obj.optJSONObject("candidate")
            ?: throw contractInvalid("Thiếu candidate.")
        val candidate = parseCandidateSection(candidateObj)

        val compensationObj = obj.optJSONObject("compensation")
            ?: throw contractInvalid("Thiếu compensation.")
        val compensation = parseCompensationSection(compensationObj)

        val documentsObj = obj.optJSONObject("documents")
            ?: throw contractInvalid("Thiếu documents.")
        val documents = parseDocumentsSection(documentsObj)

        val allowedObj = obj.optJSONObject("allowed_actions")
            ?: throw contractInvalid("Thiếu allowed_actions.")
        requireRequiredKeys(allowedObj, ALLOWED_ACTIONS_KEYS, "allowed_actions")
        val allowedActions = RecruitmentPostAllowedActions(
            canEdit = requireBoolean(allowedObj, "can_edit"),
            canWithdraw = requireBoolean(allowedObj, "can_withdraw")
        )

        return RecruitmentPostItem(
            briefId = briefId,
            version = version,
            status = status,
            project = project,
            industrialPark = industrialPark,
            province = province,
            publishedAt = publishedAt,
            updatedAt = updatedAt,
            withdrawnAt = withdrawnAtRaw,
            createdByDisplayName = createdByDisplayName,
            updatedByDisplayName = updatedByDisplayName,
            withdrawnByDisplayName = withdrawnByDisplayName,
            general = general,
            candidate = candidate,
            compensation = compensation,
            documents = documents,
            allowedActions = allowedActions
        )
    }

    internal fun parseEnvironmentTypesArray(envArr: JSONArray?): List<String> {
        if (envArr == null) throw contractInvalid("environment_types phải là mảng.")
        if (envArr.length() > ENVIRONMENT_TYPE_LABELS.size) {
            throw contractInvalid("environment_types vượt quá số lượng tối đa.")
        }
        val environmentTypes = ArrayList<String>(envArr.length())
        val seenEnv = HashSet<String>()
        for (i in 0 until envArr.length()) {
            val raw = envArr.opt(i) as? String ?: throw contractInvalid("environment_types[$i] phải là chuỗi.")
            val trimmed = raw.trim()
            if (trimmed !in ENVIRONMENT_TYPE_LABELS.keys || !seenEnv.add(trimmed)) {
                throw contractInvalid("environment_types[$i] không hợp lệ hoặc bị trùng.")
            }
            environmentTypes.add(trimmed)
        }
        return environmentTypes
    }

    internal fun parseWorkPosturesArray(postureArr: JSONArray?): List<String> {
        if (postureArr == null) throw contractInvalid("work_postures phải là mảng.")
        if (postureArr.length() > WORK_POSTURE_LABELS.size) {
            throw contractInvalid("work_postures vượt quá số lượng tối đa.")
        }
        val workPostures = ArrayList<String>(postureArr.length())
        val seenPosture = HashSet<String>()
        for (i in 0 until postureArr.length()) {
            val raw = postureArr.opt(i) as? String ?: throw contractInvalid("work_postures[$i] phải là chuỗi.")
            val trimmed = raw.trim()
            if (trimmed !in WORK_POSTURE_LABELS.keys || !seenPosture.add(trimmed)) {
                throw contractInvalid("work_postures[$i] không hợp lệ hoặc bị trùng.")
            }
            workPostures.add(trimmed)
        }
        return workPostures
    }

    internal fun parseLaborTypesArray(laborArr: JSONArray?): List<RecruitmentPostLaborTypeSummary> {
        if (laborArr == null) throw contractInvalid("labor_types phải là mảng.")
        if (laborArr.length() == 0) {
            throw contractInvalid("labor_types không được rỗng.")
        }
        val laborTypes = ArrayList<RecruitmentPostLaborTypeSummary>(laborArr.length())
        val seenLaborKeys = HashSet<String>()
        for (i in 0 until laborArr.length()) {
            val ltObj = laborArr.optJSONObject(i)
                ?: throw contractInvalid("labor_types[$i] phải là object.")
            requireRequiredKeys(ltObj, LABOR_TYPE_KEYS, "labor_types[$i]")
            val key = requireNonEmptyString(ltObj, "labor_type_key")
            if (!LABOR_TYPE_KEY_PATTERN.matches(key) || !seenLaborKeys.add(key)) {
                throw contractInvalid("labor_type_key không hợp lệ hoặc bị trùng.")
            }
            val displayName = requireNonEmptyString(ltObj, "display_name")
            laborTypes.add(RecruitmentPostLaborTypeSummary(laborTypeKey = key, displayName = displayName))
        }
        return laborTypes
    }

    private fun parseGeneralSection(obj: JSONObject): RecruitmentPostGeneralSection {
        requireRequiredKeys(obj, GENERAL_KEYS, "general")
        val customerName = requireNonEmptyString(obj, "customer_name")
        val investmentOrigin = requireNullableNonEmptyString(obj, "investment_origin")
        val manufacturingIndustry = requireNullableNonEmptyString(obj, "manufacturing_industry")
        val jobDescription = requireNonEmptyString(obj, "job_description")

        val environmentTypes = parseEnvironmentTypesArray(obj.optJSONArray("environment_types"))
        val workPostures = parseWorkPosturesArray(obj.optJSONArray("work_postures"))

        val shiftPattern = requireNonEmptyString(obj, "shift_pattern")
        if (shiftPattern !in SHIFT_PATTERN_LABELS.keys) {
            throw contractInvalid("shift_pattern không hợp lệ.")
        }
        val shiftDetails = requireNullableNonEmptyString(obj, "shift_details")
        if (shiftPattern == "OTHER" && shiftDetails == null) {
            throw contractInvalid("shift_pattern=OTHER bắt buộc có shift_details.")
        }

        val managerName = requireNonEmptyString(obj, "manager_name")
        val managerPhone = requireNonEmptyString(obj, "manager_phone")

        val laborTypes = parseLaborTypesArray(obj.optJSONArray("labor_types"))

        val supplyScheduleText = requireNullableNonEmptyString(obj, "supply_schedule_text")
        val expectedHeadcount = requireNullableInt(obj, "expected_headcount", 0, MAX_EXPECTED_HEADCOUNT)

        return RecruitmentPostGeneralSection(
            customerName = customerName,
            investmentOrigin = investmentOrigin,
            manufacturingIndustry = manufacturingIndustry,
            jobDescription = jobDescription,
            environmentTypes = environmentTypes,
            workPostures = workPostures,
            shiftPattern = shiftPattern,
            shiftDetails = shiftDetails,
            managerName = managerName,
            managerPhone = managerPhone,
            laborTypes = laborTypes,
            supplyScheduleText = supplyScheduleText,
            expectedHeadcount = expectedHeadcount
        )
    }

    private fun parseCandidateSection(obj: JSONObject): RecruitmentPostCandidateSection {
        requireRequiredKeys(obj, CANDIDATE_KEYS, "candidate")
        val ageMin = requireNullableInt(obj, "age_min", AGE_MIN, AGE_MAX)
        val ageMax = requireNullableInt(obj, "age_max", AGE_MIN, AGE_MAX)
        if (ageMin != null && ageMax != null && ageMax < ageMin) {
            throw contractInvalid("age_max không được nhỏ hơn age_min.")
        }

        val genderRequirement = requireNonEmptyString(obj, "gender_requirement")
        if (genderRequirement !in GENDER_REQUIREMENT_LABELS.keys) {
            throw contractInvalid("gender_requirement không hợp lệ.")
        }

        val educationRequirement = requireNonEmptyString(obj, "education_requirement")
        if (educationRequirement !in EDUCATION_REQUIREMENT_LABELS.keys) {
            throw contractInvalid("education_requirement không hợp lệ.")
        }

        val experienceRequired = requireBoolean(obj, "experience_required")
        val experienceDetails = requireNullableNonEmptyString(obj, "experience_details")
        if (experienceRequired && experienceDetails == null) {
            throw contractInvalid("experience_required=true nhưng thiếu experience_details.")
        }
        if (!experienceRequired && experienceDetails != null) {
            throw contractInvalid("experience_required=false nhưng experience_details khác null.")
        }

        val acceptFormerCustomerWorkers = requireBoolean(obj, "accept_former_customer_workers")
        val entryAssessmentText = requireNullableNonEmptyString(obj, "entry_assessment_text")
        val otherRequirementsText = requireNullableNonEmptyString(obj, "other_requirements_text")

        return RecruitmentPostCandidateSection(
            ageMin = ageMin,
            ageMax = ageMax,
            genderRequirement = genderRequirement,
            educationRequirement = educationRequirement,
            experienceRequired = experienceRequired,
            experienceDetails = experienceDetails,
            acceptFormerCustomerWorkers = acceptFormerCustomerWorkers,
            entryAssessmentText = entryAssessmentText,
            otherRequirementsText = otherRequirementsText
        )
    }

    internal fun parseCompensationSection(obj: JSONObject): RecruitmentPostCompensationSection {
        requireRequiredKeys(obj, COMPENSATION_KEYS, "compensation")
        val baseSalaryVnd = requireNullableVndString(obj, "base_salary_vnd")
        val baseSalaryConditions = requireNullableNonEmptyString(obj, "base_salary_conditions")
        val attendanceBonusVnd = requireNullableVndString(obj, "attendance_bonus_vnd")
        val attendanceBonusConditions = requireNullableNonEmptyString(obj, "attendance_bonus_conditions")
        val livingAllowanceVnd = requireNullableVndString(obj, "living_allowance_vnd")
        val livingAllowanceConditions = requireNullableNonEmptyString(obj, "living_allowance_conditions")
        val seniorityAllowanceVnd = requireNullableVndString(obj, "seniority_allowance_vnd")
        val seniorityAllowanceConditions = requireNullableNonEmptyString(obj, "seniority_allowance_conditions")
        val eyesightAllowanceVnd = requireNullableVndString(obj, "eyesight_allowance_vnd")
        val eyesightAllowanceConditions = requireNullableNonEmptyString(obj, "eyesight_allowance_conditions")
        val otherAllowanceText = requireNullableNonEmptyString(obj, "other_allowance_text")
        val averageIncomeMinVnd = requireNullableVndString(obj, "average_income_min_vnd")
        val averageIncomeMaxVnd = requireNullableVndString(obj, "average_income_max_vnd")
        if (averageIncomeMinVnd != null && averageIncomeMaxVnd != null) {
            if (BigInteger(averageIncomeMaxVnd) < BigInteger(averageIncomeMinVnd)) {
                throw contractInvalid("average_income_max_vnd nhỏ hơn average_income_min_vnd.")
            }
        }
        val salaryPaymentSchedule = requireNullableNonEmptyString(obj, "salary_payment_schedule")
        val salaryAdvanceAvailable = requireBoolean(obj, "salary_advance_available")
        val salaryAdvanceAmountVnd = requireNullableVndString(obj, "salary_advance_amount_vnd")
        val salaryAdvanceSchedule = requireNullableNonEmptyString(obj, "salary_advance_schedule")
        if (!salaryAdvanceAvailable && (salaryAdvanceAmountVnd != null || salaryAdvanceSchedule != null)) {
            throw contractInvalid("salary_advance_available=false nhưng có thông tin ứng lương.")
        }
        val weeklySalaryAvailable = requireBoolean(obj, "weekly_salary_available")
        val weeklySalaryPaymentSchedule = requireNullableNonEmptyString(obj, "weekly_salary_payment_schedule")
        if (!weeklySalaryAvailable && weeklySalaryPaymentSchedule != null) {
            throw contractInvalid("weekly_salary_available=false nhưng có lịch trả lương tuần.")
        }
        val dayShift8hVnd = requireNullableVndString(obj, "day_shift_8h_vnd")
        val dayShift11hVnd = requireNullableVndString(obj, "day_shift_11h_vnd")
        val nightShift8hVnd = requireNullableVndString(obj, "night_shift_8h_vnd")
        val nightShift11hVnd = requireNullableVndString(obj, "night_shift_11h_vnd")
        val sundayDay11hVnd = requireNullableVndString(obj, "sunday_day_11h_vnd")
        val sundayNight11hVnd = requireNullableVndString(obj, "sunday_night_11h_vnd")
        val holidayDay11hVnd = requireNullableVndString(obj, "holiday_day_11h_vnd")
        val holidayNight11hVnd = requireNullableVndString(obj, "holiday_night_11h_vnd")
        val ppeProvided = requireBoolean(obj, "ppe_provided")
        val ppeDetails = requireNullableNonEmptyString(obj, "ppe_details")
        val otherBenefits = requireNullableNonEmptyString(obj, "other_benefits")

        return RecruitmentPostCompensationSection(
            baseSalaryVnd = baseSalaryVnd,
            baseSalaryConditions = baseSalaryConditions,
            attendanceBonusVnd = attendanceBonusVnd,
            attendanceBonusConditions = attendanceBonusConditions,
            livingAllowanceVnd = livingAllowanceVnd,
            livingAllowanceConditions = livingAllowanceConditions,
            seniorityAllowanceVnd = seniorityAllowanceVnd,
            seniorityAllowanceConditions = seniorityAllowanceConditions,
            eyesightAllowanceVnd = eyesightAllowanceVnd,
            eyesightAllowanceConditions = eyesightAllowanceConditions,
            otherAllowanceText = otherAllowanceText,
            averageIncomeMinVnd = averageIncomeMinVnd,
            averageIncomeMaxVnd = averageIncomeMaxVnd,
            salaryPaymentSchedule = salaryPaymentSchedule,
            salaryAdvanceAvailable = salaryAdvanceAvailable,
            salaryAdvanceAmountVnd = salaryAdvanceAmountVnd,
            salaryAdvanceSchedule = salaryAdvanceSchedule,
            weeklySalaryAvailable = weeklySalaryAvailable,
            weeklySalaryPaymentSchedule = weeklySalaryPaymentSchedule,
            dayShift8hVnd = dayShift8hVnd,
            dayShift11hVnd = dayShift11hVnd,
            nightShift8hVnd = nightShift8hVnd,
            nightShift11hVnd = nightShift11hVnd,
            sundayDay11hVnd = sundayDay11hVnd,
            sundayNight11hVnd = sundayNight11hVnd,
            holidayDay11hVnd = holidayDay11hVnd,
            holidayNight11hVnd = holidayNight11hVnd,
            ppeProvided = ppeProvided,
            ppeDetails = ppeDetails,
            otherBenefits = otherBenefits
        )
    }

    internal fun parseDocumentsSection(obj: JSONObject): RecruitmentPostDocumentsSection {
        requireRequiredKeys(obj, DOCUMENTS_KEYS, "documents")
        val requireOriginalCccdAndCopy = requireBoolean(obj, "require_original_cccd_and_copy")
        val requireCertifiedResume = requireBoolean(obj, "require_certified_resume")
        val requireHealthCertificateWithin6Months = requireBoolean(obj, "require_health_certificate_within_6_months")
        val requirePhoto3x4 = requireBoolean(obj, "require_photo_3x4")
        val requireDegreeOrCertificate = requireBoolean(obj, "require_degree_or_certificate")
        val requireSocialInsuranceBook = requireBoolean(obj, "require_social_insurance_book")
        val requireOtherDocuments = requireBoolean(obj, "require_other_documents")
        val otherDocumentsText = requireNullableNonEmptyString(obj, "other_documents_text")

        if (requireOtherDocuments && otherDocumentsText == null) {
            throw contractInvalid("require_other_documents=true nhưng thiếu other_documents_text.")
        }
        if (!requireOtherDocuments && otherDocumentsText != null) {
            throw contractInvalid("require_other_documents=false nhưng other_documents_text khác null.")
        }

        return RecruitmentPostDocumentsSection(
            requireOriginalCccdAndCopy = requireOriginalCccdAndCopy,
            requireCertifiedResume = requireCertifiedResume,
            requireHealthCertificateWithin6Months = requireHealthCertificateWithin6Months,
            requirePhoto3x4 = requirePhoto3x4,
            requireDegreeOrCertificate = requireDegreeOrCertificate,
            requireSocialInsuranceBook = requireSocialInsuranceBook,
            requireOtherDocuments = requireOtherDocuments,
            otherDocumentsText = otherDocumentsText
        )
    }

    internal fun requireRequiredKeys(obj: JSONObject, requiredKeys: Set<String>, label: String) {
        val actualKeys = HashSet<String>()
        val iter = obj.keys()
        while (iter.hasNext()) {
            actualKeys.add(iter.next())
        }
        if (!actualKeys.containsAll(requiredKeys)) {
            throw contractInvalid("Cấu trúc $label không khớp contract.")
        }
    }

    internal fun requireNonEmptyString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) {
            throw contractInvalid("Thiếu trường chuỗi bắt buộc $key.")
        }
        val raw = obj.opt(key)
        if (raw !is String) {
            throw contractInvalid("Trường $key phải là kiểu String.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw contractInvalid("Trường $key không được rỗng.")
        }
        return trimmed
    }

    internal fun requireNullableNonEmptyString(obj: JSONObject, key: String): String? {
        if (!obj.has(key)) {
            throw contractInvalid("Thiếu trường $key.")
        }
        if (obj.isNull(key)) {
            return null
        }
        val raw = obj.opt(key)
        if (raw !is String) {
            throw contractInvalid("Trường $key phải là String hoặc null.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return null
        }
        return trimmed
    }

    private fun requireProjectId(obj: JSONObject, key: String): String {
        val value = requireNonEmptyString(obj, key)
        if (!PROJECT_ID_PATTERN.matches(value)) {
            throw contractInvalid("Trường $key không đúng định dạng project_id.")
        }
        return value
    }

    internal fun requireUuid(obj: JSONObject, key: String): String {
        val value = requireNonEmptyString(obj, key)
        if (!UUID_PATTERN.matches(value)) {
            throw contractInvalid("Trường $key không đúng định dạng UUID.")
        }
        return value.lowercase(Locale.ROOT)
    }

    internal fun requireIsoTimestamp(obj: JSONObject, key: String): String {
        val value = requireNonEmptyString(obj, key)
        if (!ISO_TIMESTAMP_PATTERN.matches(value)) {
            throw contractInvalid("Trường $key không đúng định dạng thời gian ISO.")
        }
        return value
    }

    internal fun requireBoolean(obj: JSONObject, key: String): Boolean {
        if (!obj.has(key) || obj.isNull(key)) {
            throw contractInvalid("Thiếu trường boolean $key.")
        }
        val raw = obj.opt(key)
        if (raw !is Boolean) {
            throw contractInvalid("Trường $key phải là kiểu Boolean.")
        }
        return raw
    }

    internal fun requirePositiveInt(obj: JSONObject, key: String, min: Int, max: Int): Int {
        val v = requireNullableInt(obj, key, min, max)
            ?: throw contractInvalid("Trường $key không được null.")
        return v
    }

    internal fun requireNullableInt(obj: JSONObject, key: String, min: Int, max: Int): Int? {
        if (!obj.has(key)) {
            throw contractInvalid("Thiếu trường $key.")
        }
        if (obj.isNull(key)) {
            return null
        }
        val raw = obj.opt(key)
        val intVal = when (raw) {
            is Int -> raw
            is Long -> {
                if (raw < Int.MIN_VALUE || raw > Int.MAX_VALUE) {
                    throw contractInvalid("Trường $key vượt phạm vi số nguyên.")
                }
                raw.toInt()
            }
            else -> throw contractInvalid("Trường $key phải là số nguyên.")
        }
        if (intVal < min || intVal > max) {
            throw contractInvalid("Trường $key nằm ngoài khoảng [$min, $max].")
        }
        return intVal
    }

    private fun requireNullableVndString(obj: JSONObject, key: String): String? {
        val str = requireNullableNonEmptyString(obj, key) ?: return null
        if (str.length > 16 || !VND_STRING_PATTERN.matches(str)) {
            throw contractInvalid("Trường tiền tệ $key không hợp lệ.")
        }
        val big = runCatching { BigInteger(str) }.getOrNull()
            ?: throw contractInvalid("Trường tiền tệ $key không hợp lệ.")
        if (big < BigInteger.ZERO || big > MAX_SAFE_VND) {
            throw contractInvalid("Trường tiền tệ $key vượt giới hạn an toàn.")
        }
        return str
    }

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun inputInvalid(message: String, code: String = "RECRUITMENT_POST_CONTENT_INVALID"): BackendApiException {
        return BackendApiException(
            kind = BackendFailureKind.INVALID_REQUEST,
            statusCode = 400,
            backendCode = code,
            message = message
        )
    }

    fun normalizeVndInput(raw: String?, fieldLabel: String = "Số tiền"): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val cleaned = trimmed.replace(".", "").replace(",", "").replace(" ", "")
        if (cleaned.length > 16 || !VND_STRING_PATTERN.matches(cleaned)) {
            throw inputInvalid("$fieldLabel phải là số nguyên VND hợp lệ.")
        }
        val big = runCatching { BigInteger(cleaned) }.getOrNull()
            ?: throw inputInvalid("$fieldLabel phải là số nguyên VND hợp lệ.")
        if (big < BigInteger.ZERO || big > MAX_SAFE_VND) {
            throw inputInvalid("$fieldLabel vượt quá giới hạn cho phép.")
        }
        return cleaned
    }

    private fun cleanOptionalInputText(raw: String?, fieldLabel: String, maxLength: Int): String? {
        if (raw == null) return null
        if (CONTROL_CHAR_PATTERN.containsMatchIn(raw)) {
            throw inputInvalid("$fieldLabel chứa ký tự điều khiển không hợp lệ.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.length > maxLength) {
            throw inputInvalid("$fieldLabel vượt quá $maxLength ký tự.")
        }
        return trimmed
    }

    private fun cleanRequiredInputText(raw: String, fieldLabel: String, maxLength: Int): String {
        if (CONTROL_CHAR_PATTERN.containsMatchIn(raw)) {
            throw inputInvalid("$fieldLabel chứa ký tự điều khiển không hợp lệ.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw inputInvalid("Vui lòng nhập $fieldLabel.")
        }
        if (trimmed.length > maxLength) {
            throw inputInvalid("$fieldLabel vượt quá $maxLength ký tự.")
        }
        return trimmed
    }

    fun requireIdempotencyKey(raw: String): String {
        val trimmed = raw.trim()
        if (!UUID_PATTERN.matches(trimmed)) {
            throw inputInvalid(errorMessageForCode("RECRUITMENT_POST_IDEMPOTENCY_INVALID"), "RECRUITMENT_POST_IDEMPOTENCY_INVALID")
        }
        return trimmed.lowercase(Locale.ROOT)
    }

    fun validateAndBuildContentJson(
        input: RecruitmentPostContentInput,
        relaxLockedManagerFields: Boolean = false
    ): JSONObject {
        val g = input.general
        val customerName = cleanRequiredInputText(g.customerName, "tên khách hàng", 256)
        val investmentOrigin = cleanOptionalInputText(g.investmentOrigin, "vốn đầu tư", 128)
        val manufacturingIndustry = cleanOptionalInputText(g.manufacturingIndustry, "ngành sản xuất", 256)
        val jobDescription = cleanRequiredInputText(g.jobDescription, "mô tả công việc", 4000)

        val envTypes = g.environmentTypes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        if (envTypes.any { it !in ENVIRONMENT_TYPE_LABELS.keys }) {
            throw inputInvalid("Môi trường làm việc không hợp lệ.")
        }
        val workPostures = g.workPostures.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        if (workPostures.any { it !in WORK_POSTURE_LABELS.keys }) {
            throw inputInvalid("Tư thế làm việc không hợp lệ.")
        }
        val shiftPattern = g.shiftPattern.trim()
        if (shiftPattern !in SHIFT_PATTERN_LABELS.keys) {
            throw inputInvalid("Ca làm việc không hợp lệ.")
        }
        val shiftDetails = cleanOptionalInputText(g.shiftDetails, "chi tiết ca làm việc", 1000)
        if (shiftPattern == "OTHER" && shiftDetails == null) {
            throw inputInvalid("Khi chọn ca làm việc Khác, vui lòng nhập chi tiết ca làm.")
        }
        val managerName = if (relaxLockedManagerFields) {
            if (CONTROL_CHAR_PATTERN.containsMatchIn(g.managerName)) {
                throw inputInvalid("Tên người phụ trách chứa ký tự điều khiển không hợp lệ.")
            }
            g.managerName.trim()
        } else {
            cleanRequiredInputText(g.managerName, "tên người phụ trách", 256)
        }
        if (CONTROL_CHAR_PATTERN.containsMatchIn(g.managerPhone)) {
            throw inputInvalid("Số điện thoại phụ trách không hợp lệ.")
        }
        val managerPhone = g.managerPhone.trim()
        if (!relaxLockedManagerFields) {
            val phoneDigits = managerPhone.count { it.isDigit() }
            if (!MANAGER_PHONE_PATTERN.matches(managerPhone) || phoneDigits < 6) {
                throw inputInvalid("Số điện thoại phụ trách phải hợp lệ và có ít nhất 6 chữ số.")
            }
        }
        val laborTypeKeys = g.laborTypeKeys.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        if (laborTypeKeys.isEmpty() || laborTypeKeys.any { !LABOR_TYPE_KEY_PATTERN.matches(it) }) {
            throw inputInvalid("Vui lòng chọn ít nhất 1 hình thức lao động hợp lệ.")
        }
        val supplyScheduleText = cleanOptionalInputText(g.supplyScheduleText, "lịch cung ứng", 1000)
        val expectedHeadcount = g.expectedHeadcount
        if (expectedHeadcount != null && expectedHeadcount !in 0..MAX_EXPECTED_HEADCOUNT) {
            throw inputInvalid("Số lượng dự kiến phải trong khoảng 0 – $MAX_EXPECTED_HEADCOUNT.")
        }

        val c = input.candidate
        if (c.ageMin != null && c.ageMin !in AGE_MIN..AGE_MAX) {
            throw inputInvalid("Tuổi tối thiểu phải từ $AGE_MIN đến $AGE_MAX.")
        }
        if (c.ageMax != null && c.ageMax !in AGE_MIN..AGE_MAX) {
            throw inputInvalid("Tuổi tối đa phải từ $AGE_MIN đến $AGE_MAX.")
        }
        if (c.ageMin != null && c.ageMax != null && c.ageMax < c.ageMin) {
            throw inputInvalid("Tuổi tối đa không được nhỏ hơn tuổi tối thiểu.")
        }
        val genderReq = c.genderRequirement.trim()
        if (genderReq !in GENDER_REQUIREMENT_LABELS.keys) {
            throw inputInvalid("Yêu cầu giới tính không hợp lệ.")
        }
        val eduReq = c.educationRequirement.trim()
        if (eduReq !in EDUCATION_REQUIREMENT_LABELS.keys) {
            throw inputInvalid("Yêu cầu trình độ học vấn không hợp lệ.")
        }
        val expDetails = if (c.experienceRequired) {
            cleanOptionalInputText(c.experienceDetails, "chi tiết kinh nghiệm", 1000)
                ?: throw inputInvalid("Vui lòng nhập chi tiết yêu cầu kinh nghiệm.")
        } else {
            null
        }
        val entryAssessment = cleanOptionalInputText(c.entryAssessmentText, "bài kiểm tra đầu vào", 1000)
        val otherReq = cleanOptionalInputText(c.otherRequirementsText, "yêu cầu khác", 2000)

        val comp = input.compensation
        val baseSalaryVnd = normalizeVndInput(comp.baseSalaryVnd, "Lương cơ bản")
        val attendanceBonusVnd = normalizeVndInput(comp.attendanceBonusVnd, "Thưởng chuyên cần")
        val livingAllowanceVnd = normalizeVndInput(comp.livingAllowanceVnd, "Phụ cấp sinh hoạt")
        val seniorityAllowanceVnd = normalizeVndInput(comp.seniorityAllowanceVnd, "Phụ cấp thâm niên")
        val eyesightAllowanceVnd = normalizeVndInput(comp.eyesightAllowanceVnd, "Phụ cấp thị lực")
        val avgMinVnd = normalizeVndInput(comp.averageIncomeMinVnd, "Thu nhập dự kiến tối thiểu")
        val avgMaxVnd = normalizeVndInput(comp.averageIncomeMaxVnd, "Thu nhập dự kiến tối đa")
        if (avgMinVnd != null && avgMaxVnd != null && BigInteger(avgMaxVnd) < BigInteger(avgMinVnd)) {
            throw inputInvalid("Thu nhập dự kiến tối đa không được nhỏ hơn tối thiểu.")
        }
        val salaryAdvanceAmountVnd = if (comp.salaryAdvanceAvailable) {
            normalizeVndInput(comp.salaryAdvanceAmountVnd, "Hạn mức ứng lương")
        } else {
            null
        }
        val salaryAdvanceSchedule = if (comp.salaryAdvanceAvailable) {
            cleanOptionalInputText(comp.salaryAdvanceSchedule, "lịch ứng lương", 500)
        } else {
            null
        }
        val weeklySalarySchedule = if (comp.weeklySalaryAvailable) {
            cleanOptionalInputText(comp.weeklySalaryPaymentSchedule, "lịch trả lương tuần", 500)
        } else {
            null
        }
        val dayShift8hVnd = normalizeVndInput(comp.dayShift8hVnd, "Ca ngày 8h")
        val dayShift11hVnd = normalizeVndInput(comp.dayShift11hVnd, "Ca ngày 11h")
        val nightShift8hVnd = normalizeVndInput(comp.nightShift8hVnd, "Ca đêm 8h")
        val nightShift11hVnd = normalizeVndInput(comp.nightShift11hVnd, "Ca đêm 11h")
        val sundayDay11hVnd = normalizeVndInput(comp.sundayDay11hVnd, "Chủ nhật ngày 11h")
        val sundayNight11hVnd = normalizeVndInput(comp.sundayNight11hVnd, "Chủ nhật đêm 11h")
        val holidayDay11hVnd = normalizeVndInput(comp.holidayDay11hVnd, "Ngày lễ ngày 11h")
        val holidayNight11hVnd = normalizeVndInput(comp.holidayNight11hVnd, "Ngày lễ đêm 11h")

        val doc = input.documents
        val otherDocsText = if (doc.requireOtherDocuments) {
            cleanOptionalInputText(doc.otherDocumentsText, "giấy tờ khác", 1000)
                ?: throw inputInvalid("Khi chọn Giấy tờ khác, vui lòng nhập chi tiết.")
        } else {
            null
        }

        val generalJson = JSONObject().apply {
            put("customer_name", customerName)
            putNullable("investment_origin", investmentOrigin)
            putNullable("manufacturing_industry", manufacturingIndustry)
            put("job_description", jobDescription)
            put("environment_types", JSONArray(envTypes))
            put("work_postures", JSONArray(workPostures))
            put("shift_pattern", shiftPattern)
            putNullable("shift_details", shiftDetails)
            put("manager_name", managerName)
            put("manager_phone", managerPhone)
            put("labor_type_keys", JSONArray(laborTypeKeys))
            putNullable("supply_schedule_text", supplyScheduleText)
            putNullable("expected_headcount", expectedHeadcount)
        }

        val candidateJson = JSONObject().apply {
            putNullable("age_min", c.ageMin)
            putNullable("age_max", c.ageMax)
            put("gender_requirement", genderReq)
            put("education_requirement", eduReq)
            put("experience_required", c.experienceRequired)
            putNullable("experience_details", expDetails)
            put("accept_former_customer_workers", c.acceptFormerCustomerWorkers)
            putNullable("entry_assessment_text", entryAssessment)
            putNullable("other_requirements_text", otherReq)
        }

        val compensationJson = JSONObject().apply {
            putNullable("base_salary_vnd", baseSalaryVnd)
            putNullable("base_salary_conditions", cleanOptionalInputText(comp.baseSalaryConditions, "điều kiện lương cơ bản", 1000))
            putNullable("attendance_bonus_vnd", attendanceBonusVnd)
            putNullable("attendance_bonus_conditions", cleanOptionalInputText(comp.attendanceBonusConditions, "điều kiện chuyên cần", 1000))
            putNullable("living_allowance_vnd", livingAllowanceVnd)
            putNullable("living_allowance_conditions", cleanOptionalInputText(comp.livingAllowanceConditions, "điều kiện phụ cấp sinh hoạt", 1000))
            putNullable("seniority_allowance_vnd", seniorityAllowanceVnd)
            putNullable("seniority_allowance_conditions", cleanOptionalInputText(comp.seniorityAllowanceConditions, "điều kiện thâm niên", 1000))
            putNullable("eyesight_allowance_vnd", eyesightAllowanceVnd)
            putNullable("eyesight_allowance_conditions", cleanOptionalInputText(comp.eyesightAllowanceConditions, "điều kiện thị lực", 1000))
            putNullable("other_allowance_text", cleanOptionalInputText(comp.otherAllowanceText, "phụ cấp khác", 2000))
            putNullable("average_income_min_vnd", avgMinVnd)
            putNullable("average_income_max_vnd", avgMaxVnd)
            putNullable("salary_payment_schedule", cleanOptionalInputText(comp.salaryPaymentSchedule, "ngày trả lương", 500))
            put("salary_advance_available", comp.salaryAdvanceAvailable)
            putNullable("salary_advance_amount_vnd", salaryAdvanceAmountVnd)
            putNullable("salary_advance_schedule", salaryAdvanceSchedule)
            put("weekly_salary_available", comp.weeklySalaryAvailable)
            putNullable("weekly_salary_payment_schedule", weeklySalarySchedule)
            putNullable("day_shift_8h_vnd", dayShift8hVnd)
            putNullable("day_shift_11h_vnd", dayShift11hVnd)
            putNullable("night_shift_8h_vnd", nightShift8hVnd)
            putNullable("night_shift_11h_vnd", nightShift11hVnd)
            putNullable("sunday_day_11h_vnd", sundayDay11hVnd)
            putNullable("sunday_night_11h_vnd", sundayNight11hVnd)
            putNullable("holiday_day_11h_vnd", holidayDay11hVnd)
            putNullable("holiday_night_11h_vnd", holidayNight11hVnd)
            put("ppe_provided", comp.ppeProvided)
            putNullable("ppe_details", cleanOptionalInputText(comp.ppeDetails, "chi tiết BHLĐ", 1000))
            putNullable("other_benefits", cleanOptionalInputText(comp.otherBenefits, "phúc lợi khác", 2000))
        }

        val documentsJson = JSONObject().apply {
            put("require_original_cccd_and_copy", doc.requireOriginalCccdAndCopy)
            put("require_certified_resume", doc.requireCertifiedResume)
            put("require_health_certificate_within_6_months", doc.requireHealthCertificateWithin6Months)
            put("require_photo_3x4", doc.requirePhoto3x4)
            put("require_degree_or_certificate", doc.requireDegreeOrCertificate)
            put("require_social_insurance_book", doc.requireSocialInsuranceBook)
            put("require_other_documents", doc.requireOtherDocuments)
            putNullable("other_documents_text", otherDocsText)
        }

        return JSONObject().apply {
            put("general", generalJson)
            put("candidate", candidateJson)
            put("compensation", compensationJson)
            put("documents", documentsJson)
        }
    }

    fun buildCreateBody(
        projectId: String,
        industrialParkId: String,
        content: RecruitmentPostContentInput
    ): JSONObject {
        val cleanProjectId = projectId.trim()
        if (!PROJECT_ID_PATTERN.matches(cleanProjectId)) {
            throw inputInvalid("Vui lòng chọn dự án hợp lệ.", "RECRUITMENT_POST_INPUT_INVALID")
        }
        val cleanParkId = industrialParkId.trim().lowercase(Locale.ROOT)
        if (!UUID_PATTERN.matches(cleanParkId)) {
            throw inputInvalid("Vui lòng chọn khu công nghiệp hợp lệ.", "RECRUITMENT_POST_INPUT_INVALID")
        }
        return JSONObject().apply {
            put("project_id", cleanProjectId)
            put("industrial_park_id", cleanParkId)
            put("content", validateAndBuildContentJson(content))
        }
    }

    fun buildUpdateBody(
        expectedVersion: Int,
        content: RecruitmentPostContentInput
    ): JSONObject {
        if (expectedVersion < 1) {
            throw inputInvalid("Phiên bản tin tuyển dụng không hợp lệ.", "RECRUITMENT_POST_INPUT_INVALID")
        }
        return JSONObject().apply {
            put("expected_version", expectedVersion)
            put("content", validateAndBuildContentJson(content, relaxLockedManagerFields = true))
        }
    }

    fun buildWithdrawBody(expectedVersion: Int): JSONObject {
        if (expectedVersion < 1) {
            throw inputInvalid("Phiên bản tin tuyển dụng không hợp lệ.", "RECRUITMENT_POST_INPUT_INVALID")
        }
        return JSONObject().apply {
            put("expected_version", expectedVersion)
        }
    }

    private fun contractInvalid(reason: String): BackendApiException {
        return BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "RECRUITMENT_POST_UNAVAILABLE",
            message = errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE"),
            cause = IllegalArgumentException(reason)
        )
    }
}

class RecruitmentPostService(
    private val httpClient: BackendHttpClient
) {
    suspend fun getRecruitmentPostContext(): RecruitmentPostContext {
        // Dual-compat: PR #107 accepts ?include_actor_phone=true, while live main@769cbe18 enforces parseNoQueryParams
        // (400 RECRUITMENT_POST_INPUT_INVALID) and returns actor_phone unconditionally on plain /context.
        val root = try {
            httpClient.getJson(RecruitmentPostContract.buildContextPath(includeActorPhone = true))
        } catch (e: BackendApiException) {
            if (e.statusCode == 400 &&
                e.backendCode?.trim()?.equals("RECRUITMENT_POST_INPUT_INVALID", ignoreCase = true) == true
            ) {
                httpClient.getJson(RecruitmentPostContract.buildContextPath(includeActorPhone = false))
            } else {
                throw e
            }
        }
        return RecruitmentPostContract.parseContextEnvelope(root)
    }

    suspend fun listRecruitmentPosts(
        pageSize: Int = RecruitmentPostContract.DEFAULT_PAGE_SIZE,
        cursor: String? = null,
        snapshotToken: String? = null,
        industrialParkId: String? = null,
        laborTypeKey: String? = null,
        includeFacets: Boolean = true
    ): RecruitmentPostListResult {
        val path = RecruitmentPostContract.buildListPath(
            pageSize = pageSize,
            cursor = cursor,
            snapshotToken = snapshotToken,
            industrialParkId = industrialParkId,
            laborTypeKey = laborTypeKey,
            includeFacets = includeFacets
        )
        val root = httpClient.getJson(path)
        return RecruitmentPostContract.parseListEnvelope(root, allowWithdrawn = false)
    }

    suspend fun listMyRecruitmentPosts(
        pageSize: Int = RecruitmentPostContract.DEFAULT_PAGE_SIZE,
        cursor: String? = null,
        snapshotToken: String? = null
    ): RecruitmentPostListResult {
        val path = RecruitmentPostContract.buildMinePath(
            pageSize = pageSize,
            cursor = cursor,
            snapshotToken = snapshotToken
        )
        val root = httpClient.getJson(path)
        return RecruitmentPostContract.parseListEnvelope(root, allowWithdrawn = true)
    }

    suspend fun getRecruitmentPostDetail(briefId: String): RecruitmentPostItem {
        val cleanBriefId = briefId.trim()
        if (!RecruitmentPostContract.UUID_PATTERN.matches(cleanBriefId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "RECRUITMENT_POST_INPUT_INVALID",
                message = RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_INPUT_INVALID")
            )
        }
        val path = RecruitmentPostContract.buildDetailPath(cleanBriefId)
        val root = httpClient.getJson(path)
        return RecruitmentPostContract.parseDetailEnvelope(root)
    }

    suspend fun createRecruitmentPost(
        projectId: String,
        industrialParkId: String,
        content: RecruitmentPostContentInput,
        idempotencyKey: String
    ): RecruitmentPostMutationResult {
        val key = RecruitmentPostContract.requireIdempotencyKey(idempotencyKey)
        val body = RecruitmentPostContract.buildCreateBody(
            projectId = projectId,
            industrialParkId = industrialParkId,
            content = content
        )
        val root = httpClient.postJson(
            path = "/api/recruitment-posts",
            bodyJson = body,
            idempotencyKey = key
        )
        return RecruitmentPostContract.parseMutationEnvelope(root)
    }

    suspend fun updateRecruitmentPost(
        briefId: String,
        expectedVersion: Int,
        content: RecruitmentPostContentInput,
        idempotencyKey: String
    ): RecruitmentPostMutationResult {
        val cleanBriefId = briefId.trim()
        if (!RecruitmentPostContract.UUID_PATTERN.matches(cleanBriefId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "RECRUITMENT_POST_INPUT_INVALID",
                message = RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_INPUT_INVALID")
            )
        }
        val key = RecruitmentPostContract.requireIdempotencyKey(idempotencyKey)
        val body = RecruitmentPostContract.buildUpdateBody(
            expectedVersion = expectedVersion,
            content = content
        )
        val root = httpClient.patchJson(
            path = RecruitmentPostContract.buildDetailPath(cleanBriefId),
            bodyJson = body,
            idempotencyKey = key
        )
        return RecruitmentPostContract.parseMutationEnvelope(root)
    }

    suspend fun withdrawRecruitmentPost(
        briefId: String,
        expectedVersion: Int,
        idempotencyKey: String
    ): RecruitmentPostMutationResult {
        val cleanBriefId = briefId.trim()
        if (!RecruitmentPostContract.UUID_PATTERN.matches(cleanBriefId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "RECRUITMENT_POST_INPUT_INVALID",
                message = RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_INPUT_INVALID")
            )
        }
        val key = RecruitmentPostContract.requireIdempotencyKey(idempotencyKey)
        val body = RecruitmentPostContract.buildWithdrawBody(expectedVersion)
        val root = httpClient.postJson(
            path = RecruitmentPostContract.buildWithdrawPath(cleanBriefId),
            bodyJson = body,
            idempotencyKey = key
        )
        return RecruitmentPostContract.parseMutationEnvelope(root)
    }
}
