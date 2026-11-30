package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

data class PartnerProfile(
    val displayName: String,
    val address: String,
    val phone: String,
    val partnerCode: String,
    val partnerKind: String,
    val version: Int
)

data class PartnerRecruitmentProjectRow(
    val projectId: String,
    val projectName: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int
)

data class PartnerRecruitmentPeriodRow(
    val periodKey: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int
)

data class PartnerAvailableProject(
    val projectId: String,
    val projectName: String,
    val workerCount: Int = 0
)

data class PartnerRecruitmentSummary(
    val vendorId: String,
    val vendorName: String,
    val dateFrom: String,
    val dateTo: String,
    val projectId: String?,
    val groupBy: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int,
    val byProject: List<PartnerRecruitmentProjectRow>,
    val byPeriod: List<PartnerRecruitmentPeriodRow>,
    val availableProjects: List<PartnerAvailableProject>
)

data class PartnerWorkerItem(
    val entryId: String,
    val fullName: String?,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val employmentStatus: String
)

data class PartnerWorkersPage(
    val items: List<PartnerWorkerItem>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
    val availableProjects: List<PartnerAvailableProject>
)

enum class PartnerPortalSection {
    HOME,
    RECRUITMENT,
    WORKERS,
    PROFILE,
    CHANGE_PASSWORD
}

enum class PartnerFooterTab(val route: String, val label: String) {
    OVERVIEW("overview", "Tổng quan"),
    WORKERS("workers", "Nhân sự"),
    FINANCE("finance", "Tài chính"),
    PUBLIC_JOBS("public_jobs", "Tin tuyển dụng"),
    ACCOUNT("account", "Tài khoản")
}

enum class PartnerAccountSubScreen {
    HUB,
    PROFILE,
    CHANGE_PASSWORD
}

object PartnerPortalContract {

    fun buildLoginPayload(
        identifier: String,
        password: String,
        loginMode: String? = null
    ): JSONObject = JSONObject().apply {
        put("email", identifier.trim())
        put("password", password)
        if (!loginMode.isNullOrBlank()) {
            put("login_mode", loginMode.trim())
        }
    }

    fun buildProfilePatchPayload(
        displayName: String,
        address: String,
        phone: String,
        expectedVersion: Int,
        idempotencyKey: String
    ): JSONObject {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "PARTNER_PROFILE_INVALID",
                message = "Tên hiển thị không được để trống."
            )
        }
        return JSONObject().apply {
            put("display_name", cleanName)
            put("address", address.trim())
            put("phone", phone.trim())
            put("expected_version", expectedVersion)
            put("idempotency_key", idempotencyKey)
        }
    }

    fun buildChangePasswordPayload(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): JSONObject {
        if (currentPassword.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "PASSWORD_INVALID",
                message = "Vui lòng nhập mật khẩu hiện tại."
            )
        }
        if (newPassword.length < 8) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "PASSWORD_TOO_SHORT",
                message = "Mật khẩu mới phải có ít nhất 8 ký tự."
            )
        }
        if (newPassword != confirmPassword) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "PASSWORD_CONFIRM_MISMATCH",
                message = "Xác nhận mật khẩu mới không khớp."
            )
        }
        return JSONObject().apply {
            put("currentPassword", currentPassword)
            put("newPassword", newPassword)
            put("confirmPassword", confirmPassword)
        }
    }

    fun resolveAllowedSections(actor: AppActor?): List<PartnerPortalSection> {
        val partner = actor?.partnerAccount ?: return emptyList()
        return when (partner.partnerKind.trim().uppercase()) {
            "VENDOR" -> listOf(
                PartnerPortalSection.RECRUITMENT,
                PartnerPortalSection.WORKERS,
                PartnerPortalSection.PROFILE,
                PartnerPortalSection.CHANGE_PASSWORD
            )
            "COLLABORATOR" -> listOf(
                PartnerPortalSection.PROFILE,
                PartnerPortalSection.CHANGE_PASSWORD
            )
            else -> listOf(
                PartnerPortalSection.PROFILE,
                PartnerPortalSection.CHANGE_PASSWORD
            )
        }
    }

    fun resolvePartnerFooterTabs(actor: AppActor?): List<PartnerFooterTab> {
        val partner = actor?.partnerAccount ?: return emptyList()
        return when (partner.partnerKind.trim().uppercase()) {
            "VENDOR" -> listOf(
                PartnerFooterTab.OVERVIEW,
                PartnerFooterTab.WORKERS,
                PartnerFooterTab.FINANCE,
                PartnerFooterTab.PUBLIC_JOBS,
                PartnerFooterTab.ACCOUNT
            )
            "COLLABORATOR" -> listOf(
                PartnerFooterTab.PUBLIC_JOBS,
                PartnerFooterTab.ACCOUNT
            )
            else -> listOf(
                PartnerFooterTab.PUBLIC_JOBS,
                PartnerFooterTab.ACCOUNT
            )
        }
    }

    fun resolveDefaultPartnerLandingTab(
        actor: AppActor?,
        publicJobsAvailable: Boolean = false
    ): PartnerFooterTab {
        val allowed = resolvePartnerFooterTabs(actor)
        return when {
            PartnerFooterTab.OVERVIEW in allowed -> PartnerFooterTab.OVERVIEW
            publicJobsAvailable && PartnerFooterTab.PUBLIC_JOBS in allowed -> PartnerFooterTab.PUBLIC_JOBS
            PartnerFooterTab.ACCOUNT in allowed -> PartnerFooterTab.ACCOUNT
            allowed.isNotEmpty() -> allowed.first()
            else -> PartnerFooterTab.ACCOUNT
        }
    }

    fun parsePartnerProfile(json: JSONObject): PartnerProfile {
        val profile = json.optJSONObject("profile")
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "PARTNER_PROFILE_MISSING",
                message = "Thiếu thông tin hồ sơ đối tác từ máy chủ."
            )
        return PartnerProfile(
            displayName = profile.optCleanString("display_name"),
            address = profile.optCleanString("address"),
            phone = profile.optCleanString("phone"),
            partnerCode = profile.optCleanString("partner_code"),
            partnerKind = profile.optCleanString("partner_kind"),
            version = profile.optInt("version", 1)
        )
    }

    fun parseRecruitmentSummary(json: JSONObject): PartnerRecruitmentSummary {
        val summary = json.optJSONObject("summary")
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "PARTNER_RECRUITMENT_MISSING",
                message = "Thiếu dữ liệu tổng hợp tuyển dụng từ máy chủ."
            )
        val byProject = parseByProject(summary.optJSONArray("by_project"))
        val byPeriod = parseByPeriod(summary.optJSONArray("by_period"))
        val availableProjects = parseAvailableProjects(summary.optJSONArray("available_projects"))

        return PartnerRecruitmentSummary(
            vendorId = summary.optCleanString("vendor_id"),
            vendorName = summary.optCleanString("vendor_name"),
            dateFrom = summary.optCleanString("date_from"),
            dateTo = summary.optCleanString("date_to"),
            projectId = summary.optNullableCleanString("project_id"),
            groupBy = summary.optCleanString("group_by").ifEmpty { "month" },
            totalWorkers = summary.optInt("total_workers", 0),
            onCount = summary.optInt("on_count", 0),
            offCount = summary.optInt("off_count", 0),
            unconfirmedCount = summary.optInt("unconfirmed_count", 0),
            byProject = byProject,
            byPeriod = byPeriod,
            availableProjects = availableProjects
        )
    }

    fun parseWorkersPage(json: JSONObject): PartnerWorkersPage {
        val workersObj = json.optJSONObject("workers")
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "PARTNER_WORKERS_MISSING",
                message = "Thiếu danh sách người lao động từ máy chủ."
            )
        val itemsArr = workersObj.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                add(
                    PartnerWorkerItem(
                        entryId = obj.optCleanString("entry_id"),
                        fullName = obj.optNullableCleanString("full_name"),
                        employeeCode = obj.optCleanString("employee_code"),
                        projectId = obj.optCleanString("project_id"),
                        projectName = obj.optCleanString("project_name"),
                        firstWorkDate = obj.optCleanString("first_work_date"),
                        employmentStatus = obj.optCleanString("employment_status")
                    )
                )
            }
        }
        return PartnerWorkersPage(
            items = items,
            total = workersObj.optInt("total", items.size),
            page = workersObj.optInt("page", 1).coerceAtLeast(1),
            pageSize = workersObj.optInt("page_size", 20).coerceAtLeast(1),
            availableProjects = parseAvailableProjects(workersObj.optJSONArray("available_projects"))
        )
    }

    private fun parseByProject(arr: JSONArray?): List<PartnerRecruitmentProjectRow> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                PartnerRecruitmentProjectRow(
                    projectId = obj.optCleanString("project_id"),
                    projectName = obj.optCleanString("project_name"),
                    totalWorkers = obj.optInt("total_workers", 0),
                    onCount = obj.optInt("on_count", 0),
                    offCount = obj.optInt("off_count", 0),
                    unconfirmedCount = obj.optInt("unconfirmed_count", 0)
                )
            )
        }
    }

    private fun parseByPeriod(arr: JSONArray?): List<PartnerRecruitmentPeriodRow> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                PartnerRecruitmentPeriodRow(
                    periodKey = obj.optCleanString("period_key"),
                    totalWorkers = obj.optInt("total_workers", 0),
                    onCount = obj.optInt("on_count", 0),
                    offCount = obj.optInt("off_count", 0),
                    unconfirmedCount = obj.optInt("unconfirmed_count", 0)
                )
            )
        }
    }

    private fun parseAvailableProjects(arr: JSONArray?): List<PartnerAvailableProject> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                PartnerAvailableProject(
                    projectId = obj.optCleanString("project_id"),
                    projectName = obj.optCleanString("project_name"),
                    workerCount = obj.optInt("worker_count", 0)
                )
            )
        }
    }

    private fun JSONObject.optCleanString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }

    private fun JSONObject.optNullableCleanString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().ifEmpty { null }
    }
}

class PartnerPortalService(
    private val httpClient: BackendHttpClient
) {
    suspend fun fetchPartnerProfile(): PartnerProfile = withContext(Dispatchers.IO) {
        val json = httpClient.getJson("/api/partner/profile", requireOkTrue = true)
        PartnerPortalContract.parsePartnerProfile(json)
    }

    suspend fun updatePartnerProfile(
        displayName: String,
        address: String,
        phone: String,
        expectedVersion: Int,
        idempotencyKey: String
    ): PartnerProfile = withContext(Dispatchers.IO) {
        val body = PartnerPortalContract.buildProfilePatchPayload(
            displayName = displayName,
            address = address,
            phone = phone,
            expectedVersion = expectedVersion,
            idempotencyKey = idempotencyKey
        )
        val json = httpClient.patchJson(
            path = "/api/partner/profile",
            bodyJson = body,
            idempotencyKey = idempotencyKey,
            requireOkTrue = true
        )
        PartnerPortalContract.parsePartnerProfile(json)
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): JSONObject = withContext(Dispatchers.IO) {
        val body = PartnerPortalContract.buildChangePasswordPayload(
            currentPassword = currentPassword,
            newPassword = newPassword,
            confirmPassword = confirmPassword
        )
        httpClient.postJson(
            path = "/api/auth/change-password",
            bodyJson = body,
            requireOkTrue = true
        )
    }

    suspend fun fetchRecruitmentSummary(
        fromDate: String? = null,
        toDate: String? = null,
        projectId: String? = null,
        groupBy: String = "month"
    ): PartnerRecruitmentSummary = withContext(Dispatchers.IO) {
        val urlBuilder = "https://placeholder.local/api/partner/recruitment/summary".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("group_by", groupBy.trim().ifEmpty { "month" })
        fromDate?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("from_date", it) }
        toDate?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("to_date", it) }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("project_id", it) }
        val built = urlBuilder.build()
        val pathWithQuery = built.encodedPath + (built.encodedQuery?.let { "?$it" } ?: "")
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        PartnerPortalContract.parseRecruitmentSummary(json)
    }

    suspend fun fetchPartnerWorkers(
        page: Int = 1,
        pageSize: Int = 20,
        search: String? = null,
        projectId: String? = null,
        fromDate: String? = null,
        toDate: String? = null
    ): PartnerWorkersPage = withContext(Dispatchers.IO) {
        val urlBuilder = "https://placeholder.local/api/partner/workers".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        search?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("search", it) }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("project_id", it) }
        fromDate?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("from_date", it) }
        toDate?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("to_date", it) }
        val built = urlBuilder.build()
        val pathWithQuery = built.encodedPath + (built.encodedQuery?.let { "?$it" } ?: "")
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        PartnerPortalContract.parseWorkersPage(json)
    }
}
