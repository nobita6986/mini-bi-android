package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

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

enum class PartnerFinanceSubTab(val route: String, val label: String) {
    OVERVIEW("overview", "Công nợ hiện tại"),
    TRANSACTIONS("transactions", "Lịch sử giao dịch"),
    MONTHLY("monthly", "Báo cáo tháng")
}

enum class PartnerFinanceErrorKind {
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    UNAVAILABLE,
    INVALID
}

data class PartnerFinanceError(
    val kind: PartnerFinanceErrorKind,
    val code: String,
    val message: String
)

data class PartnerFinanceVendorInfo(
    val vendorId: String,
    val displayName: String
)

data class PartnerFinanceAvailableProject(
    val projectId: String,
    val displayName: String,
    val active: Boolean
)

data class PartnerFinanceOverviewFilters(
    val projectId: String?,
    val contractType: String
)

data class PartnerFinanceSummary(
    val payableMinor: String,
    val subLedgerAdvanceMinor: String,
    val sharedAdvanceBalanceMinor: String,
    val sharedAdvanceMovementCount: Int,
    val subLedgerCount: Int,
    val hasAnyLedger: Boolean
)

data class PartnerFinanceSubLedger(
    val bookKey: String,
    val ledgerScope: String,
    val projectId: String?,
    val projectDisplayName: String?,
    val projectActive: Boolean,
    val contractType: String,
    val currentBalanceMinor: String,
    val balanceDirection: String,
    val payableMinor: String,
    val advanceMinor: String,
    val entryCount: Int,
    val hasOpeningEntry: Boolean,
    val latestEffectiveDate: String?
)

data class PartnerFinanceOverview(
    val authorizationDate: String,
    val vendor: PartnerFinanceVendorInfo,
    val filters: PartnerFinanceOverviewFilters,
    val summary: PartnerFinanceSummary,
    val subLedgers: List<PartnerFinanceSubLedger>,
    val availableProjects: List<PartnerFinanceAvailableProject>
)

data class PartnerFinanceTransactionsFilters(
    val projectId: String?,
    val contractType: String,
    val month: String?,
    val category: String
)

data class PartnerFinancePagination(
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int
)

data class PartnerFinanceTransactionItem(
    val transactionId: String,
    val sourceKind: String,
    val ledgerScope: String,
    val effectiveDate: String,
    val documentNo: String,
    val projectId: String?,
    val projectDisplayName: String?,
    val contractType: String?,
    val transactionType: String,
    val transactionCategory: String,
    val amountMinor: String,
    val balanceDeltaMinor: String,
    val balanceAfterMinor: String,
    val isReversed: Boolean,
    val reversedDocumentNo: String?,
    val createdAt: String
)

data class PartnerFinanceTransactionsPage(
    val filters: PartnerFinanceTransactionsFilters,
    val pagination: PartnerFinancePagination,
    val items: List<PartnerFinanceTransactionItem>
)

data class PartnerFinanceMonthlyFilters(
    val month: String,
    val projectId: String?,
    val contractType: String
)

data class PartnerFinanceMonthlyTotals(
    val subLedgerCount: Int,
    val balanceBeforeMonthPayableMinor: String,
    val balanceBeforeMonthAdvanceMinor: String,
    val openingPayableInMonthMinor: String,
    val openingAdvanceInMonthMinor: String,
    val openingPayableMinor: String,
    val openingAdvanceMinor: String,
    val obligationsInMonthMinor: String,
    val paidInMonthMinor: String,
    val advancedInMonthMinor: String,
    val advanceOffsetInMonthMinor: String,
    val paidAndAdvancedInMonthMinor: String,
    val closingPayableMinor: String,
    val closingAdvanceMinor: String
)

data class PartnerFinanceMonthlyRow(
    val bookKey: String,
    val projectId: String,
    val projectDisplayName: String,
    val projectActive: Boolean,
    val contractType: String,
    val balanceBeforeMonthMinor: String,
    val openingPayableInMonthMinor: String,
    val openingAdvanceInMonthMinor: String,
    val openingPayableMinor: String,
    val openingAdvanceMinor: String,
    val obligationsInMonthMinor: String,
    val paidInMonthMinor: String,
    val advancedInMonthMinor: String,
    val advanceOffsetInMonthMinor: String,
    val paidAndAdvancedInMonthMinor: String,
    val netChangeInMonthMinor: String,
    val closingBalanceMinor: String,
    val closingDirection: String,
    val closingPayableMinor: String,
    val closingAdvanceMinor: String,
    val currentBalanceMinor: String,
    val inMonthEntryCount: Int,
    val totalEntryCount: Int
)

data class PartnerFinanceMonthlyLegacyRow(
    val balanceBeforeMonthMinor: String,
    val obligationsInMonthMinor: String,
    val paidAndAdvancedInMonthMinor: String,
    val closingBalanceMinor: String,
    val closingDirection: String,
    val inMonthEntryCount: Int
)

data class PartnerFinanceMonthlyReport(
    val authorizationDate: String,
    val vendor: PartnerFinanceVendorInfo,
    val filters: PartnerFinanceMonthlyFilters,
    val totals: PartnerFinanceMonthlyTotals,
    val rows: List<PartnerFinanceMonthlyRow>,
    val legacyRows: List<PartnerFinanceMonthlyLegacyRow>
)

object PartnerFinanceContract {
    val CONTRACT_TYPES: List<String> = listOf("all", "SEASONAL", "OFFICIAL", "UNCLASSIFIED")
    val TRANSACTION_CATEGORIES: List<String> = listOf(
        "all",
        "PAYMENT",
        "ADVANCE",
        "OFFSET",
        "REFUND",
        "REVERSAL",
        "OBLIGATION",
        "OPENING",
        "ADJUSTMENT"
    )
    const val DEFAULT_PAGE_SIZE: Int = 25
    const val MAX_PAGE_SIZE: Int = 100
    val FORBIDDEN_PII_KEYS: Set<String> = setOf(
        "accountant_ref",
        "accountant_user_id",
        "responsible_accountant_display_name",
        "created_by_user_id",
        "auth_subject",
        "app_user_id"
    )

    private const val MAX_PAGE: Int = 1000
    private const val MIN_YEAR: Int = 1970
    private const val MAX_YEAR: Int = 2999
    private val SIGNED_MINOR_REGEX = Regex("^(?:0|-?[1-9][0-9]*)$")
    private val NON_NEGATIVE_MINOR_REGEX = Regex("^(?:0|[1-9][0-9]*)$")
    private val YEAR_MONTH_REGEX = Regex("^([0-9]{4})-(0[1-9]|1[0-2])$")
    private val ISO_DATE_REGEX = Regex("^([0-9]{4})-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])(?:$|T.*)")
    private val VIETNAM_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    fun formatVndMinor(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "0 ₫"
        val negative = trimmed.startsWith("-")
        val unsigned = when {
            negative -> trimmed.substring(1)
            trimmed.startsWith("+") -> trimmed.substring(1)
            else -> trimmed
        }
        if (unsigned.isEmpty() || !unsigned.all { it in '0'..'9' }) {
            return "0 ₫"
        }
        val normalized = unsigned.trimStart('0').ifEmpty { "0" }
        if (normalized == "0") return "0 ₫"
        val grouped = groupThousandsDot(normalized)
        return if (negative) "-$grouped ₫" else "$grouped ₫"
    }

    fun formatSignedVndDelta(raw: String): String {
        val formatted = formatVndMinor(raw)
        if (formatted == "0 ₫" || formatted.startsWith("-")) return formatted
        return "+$formatted"
    }

    fun isNonZeroMinor(raw: String): Boolean = raw.any { it in '1'..'9' }

    fun currentVietnamYearMonth(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(VIETNAM_TIMEZONE).apply {
            timeInMillis = nowMillis
        }
        val year = cal.get(Calendar.YEAR).coerceIn(MIN_YEAR, MAX_YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val clean = yearMonth.trim()
        val match = YEAR_MONTH_REGEX.matchEntire(clean)
        val baseYear: Int
        val baseMonth: Int
        if (match != null) {
            baseYear = match.groupValues[1].toInt()
            baseMonth = match.groupValues[2].toInt()
        } else {
            val fallback = YEAR_MONTH_REGEX.matchEntire(currentVietnamYearMonth())!!
            baseYear = fallback.groupValues[1].toInt()
            baseMonth = fallback.groupValues[2].toInt()
        }
        val minTotal = MIN_YEAR.toLong() * 12L
        val maxTotal = MAX_YEAR.toLong() * 12L + 11L
        val shifted = (baseYear.toLong() * 12L + (baseMonth - 1).toLong() + deltaMonths.toLong())
            .coerceIn(minTotal, maxTotal)
            .toInt()
        val outYear = shifted / 12
        val outMonth = (shifted % 12) + 1
        return String.format(Locale.US, "%04d-%02d", outYear, outMonth)
    }

    fun isValidYearMonth(raw: String): Boolean {
        val match = YEAR_MONTH_REGEX.matchEntire(raw.trim()) ?: return false
        val year = match.groupValues[1].toIntOrNull() ?: return false
        return year in MIN_YEAR..MAX_YEAR
    }

    fun formatMonthVi(yearMonth: String): String {
        val clean = yearMonth.trim()
        val match = YEAR_MONTH_REGEX.matchEntire(clean) ?: return clean.ifEmpty { "—" }
        return "${match.groupValues[2]}/${match.groupValues[1]}"
    }

    fun formatDateVi(isoDate: String?): String {
        val clean = isoDate?.trim().orEmpty()
        if (clean.isEmpty()) return "—"
        val match = ISO_DATE_REGEX.matchEntire(clean) ?: return clean
        return "${match.groupValues[3]}/${match.groupValues[2]}/${match.groupValues[1]}"
    }

    fun contractTypeLabel(code: String?): String = when (code?.trim()?.uppercase(Locale.US)) {
        "ALL" -> "Tất cả loại hợp đồng"
        "SEASONAL" -> "Thời vụ"
        "OFFICIAL" -> "Chính thức"
        "UNCLASSIFIED", null, "" -> "Chưa phân loại"
        else -> code.trim()
    }

    fun balanceDirectionLabel(direction: String): String = when (direction.trim().uppercase(Locale.US)) {
        "PAYABLE" -> "HRP còn phải trả"
        "ADVANCE" -> "Vendor đang dư ứng"
        "BALANCED" -> "Cân bằng"
        else -> direction.trim().ifEmpty { "Cân bằng" }
    }

    fun transactionCategoryLabel(category: String): String = when (category.trim().uppercase(Locale.US)) {
        "ALL" -> "Tất cả loại giao dịch"
        "OPENING" -> "Số dư đầu kỳ"
        "OBLIGATION" -> "Phát sinh công nợ"
        "PAYMENT" -> "Thanh toán"
        "ADVANCE" -> "Tạm ứng"
        "OFFSET" -> "Cấn trừ"
        "REFUND" -> "Hoàn ứng"
        "ADJUSTMENT" -> "Điều chỉnh"
        "REVERSAL" -> "Phiếu đảo"
        else -> category.trim()
    }

    fun transactionTypeLabel(sourceKind: String, transactionType: String): String {
        val kind = sourceKind.trim().uppercase(Locale.US)
        val type = transactionType.trim().uppercase(Locale.US)
        return when (kind) {
            "SHARED_ADVANCE" -> when (type) {
                "ADVANCE_FUNDED" -> "Tạm ứng chung"
                "VENDOR_REFUND_RECORDED" -> "Hoàn ứng"
                "REVERSAL" -> "Phiếu đảo (ứng chung)"
                else -> transactionType.trim()
            }
            "SUB_LEDGER" -> when (type) {
                "PAYMENT_RECORDED" -> "Thanh toán"
                "ADVANCE_RECORDED" -> "Tạm ứng"
                "ADVANCE_OFFSET_RECORDED" -> "Cấn trừ ứng"
                "REVERSAL" -> "Phiếu đảo"
                "DEBT_RECORDED" -> "Phát sinh công nợ"
                "PAYROLL_RECORDED" -> "Lương phải trả"
                "OPENING_PAYABLE" -> "Đầu kỳ phải trả"
                "OPENING_ADVANCE" -> "Đầu kỳ dư ứng"
                "ADJUSTMENT_INCREASE" -> "Điều chỉnh tăng"
                "ADJUSTMENT_DECREASE" -> "Điều chỉnh giảm"
                else -> transactionType.trim()
            }
            else -> transactionType.trim()
        }
    }

    fun ledgerScopeLabel(
        ledgerScope: String,
        projectDisplayName: String?,
        projectId: String?
    ): String = when (ledgerScope.trim().uppercase(Locale.US)) {
        "SHARED_ADVANCE" -> "Dư ứng chung"
        "LEGACY_UNALLOCATED" -> "Sổ tổng chưa phân bổ"
        else -> projectDisplayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: projectId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Sổ dự án"
    }

    fun buildOverviewPath(
        projectId: String? = null,
        contractType: String = "all"
    ): String {
        val builder = "https://placeholder.local/api/partner/finance".toHttpUrlOrNull()!!.newBuilder()
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("project_id", it)
        }
        builder.addQueryParameter("contract_type", normalizeContractType(contractType))
        return toRelativePath(builder.build())
    }

    fun buildTransactionsPath(
        projectId: String? = null,
        contractType: String = "all",
        month: String? = null,
        category: String = "all",
        page: Int = 1,
        pageSize: Int = DEFAULT_PAGE_SIZE
    ): String {
        val builder = "https://placeholder.local/api/partner/finance/transactions".toHttpUrlOrNull()!!.newBuilder()
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("project_id", it)
        }
        builder.addQueryParameter("contract_type", normalizeContractType(contractType))
        month?.trim()?.takeIf { isValidYearMonth(it) }?.let {
            builder.addQueryParameter("month", it)
        }
        builder.addQueryParameter("category", normalizeTransactionCategory(category))
        builder.addQueryParameter("page", page.coerceIn(1, MAX_PAGE).toString())
        builder.addQueryParameter("page_size", pageSize.coerceIn(1, MAX_PAGE_SIZE).toString())
        return toRelativePath(builder.build())
    }

    fun buildMonthlyPath(
        month: String? = null,
        projectId: String? = null,
        contractType: String = "all"
    ): String {
        val resolvedMonth = month?.trim()?.takeIf { isValidYearMonth(it) } ?: currentVietnamYearMonth()
        val builder = "https://placeholder.local/api/partner/finance/monthly".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("month", resolvedMonth)
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("project_id", it)
        }
        builder.addQueryParameter("contract_type", normalizeContractType(contractType))
        return toRelativePath(builder.build())
    }

    fun parseOverview(json: JSONObject): PartnerFinanceOverview {
        rejectForbiddenPiiKeys(json)
        val overview = json.requireObject("overview", "PARTNER_FINANCE_OVERVIEW_MISSING")
        val vendorObj = overview.requireObject("vendor", "PARTNER_FINANCE_VENDOR_MISSING")
        val filtersObj = overview.requireObject("filters", "PARTNER_FINANCE_FILTERS_MISSING")
        val summaryObj = overview.requireObject("summary", "PARTNER_FINANCE_SUMMARY_MISSING")
        val subLedgersArr = overview.requireArray("sub_ledgers")
        val availableProjectsArr = overview.requireArray("available_projects")

        val subLedgers = ArrayList<PartnerFinanceSubLedger>(subLedgersArr.length())
        for (i in 0 until subLedgersArr.length()) {
            val itemObj = subLedgersArr.optJSONObject(i)
                ?: throw contractInvalid("PARTNER_FINANCE_SUB_LEDGER_INVALID")
            subLedgers.add(parseSubLedger(itemObj))
        }

        val availableProjects = ArrayList<PartnerFinanceAvailableProject>(availableProjectsArr.length())
        for (i in 0 until availableProjectsArr.length()) {
            val projObj = availableProjectsArr.optJSONObject(i)
                ?: throw contractInvalid("PARTNER_FINANCE_PROJECT_INVALID")
            availableProjects.add(
                PartnerFinanceAvailableProject(
                    projectId = projObj.requireNonBlankString("project_id"),
                    displayName = projObj.requireNonBlankString("display_name"),
                    active = projObj.optBooleanStrict("active", defaultValue = true)
                )
            )
        }

        return PartnerFinanceOverview(
            authorizationDate = overview.requireNonBlankString("authorization_date"),
            vendor = parseVendorInfo(vendorObj),
            filters = PartnerFinanceOverviewFilters(
                projectId = filtersObj.optNullableStringStrict("project_id"),
                contractType = filtersObj.optStringStrictOrDefault("contract_type", "all")
            ),
            summary = PartnerFinanceSummary(
                payableMinor = summaryObj.requireNonNegativeMinor("payable_minor"),
                subLedgerAdvanceMinor = summaryObj.requireNonNegativeMinor("sub_ledger_advance_minor"),
                sharedAdvanceBalanceMinor = summaryObj.requireSignedMinor("shared_advance_balance_minor"),
                sharedAdvanceMovementCount = summaryObj.requireNonNegativeInt("shared_advance_movement_count"),
                subLedgerCount = summaryObj.requireNonNegativeInt("sub_ledger_count"),
                hasAnyLedger = summaryObj.optBooleanStrict("has_any_ledger", defaultValue = false)
            ),
            subLedgers = subLedgers,
            availableProjects = availableProjects
        )
    }

    fun parseTransactionsPage(json: JSONObject): PartnerFinanceTransactionsPage {
        rejectForbiddenPiiKeys(json)
        val txRoot = json.requireObject("transactions", "PARTNER_FINANCE_TRANSACTIONS_MISSING")
        val filtersObj = txRoot.requireObject("filters", "PARTNER_FINANCE_FILTERS_MISSING")
        val paginationObj = txRoot.requireObject("pagination", "PARTNER_FINANCE_PAGINATION_MISSING")
        val itemsArr = txRoot.requireArray("items")

        val items = ArrayList<PartnerFinanceTransactionItem>(itemsArr.length())
        for (i in 0 until itemsArr.length()) {
            val itemObj = itemsArr.optJSONObject(i)
                ?: throw contractInvalid("PARTNER_FINANCE_TRANSACTION_ITEM_INVALID")
            items.add(parseTransactionItem(itemObj))
        }

        val page = paginationObj.requireNonNegativeInt("page")
        val pageSize = paginationObj.requireNonNegativeInt("page_size")
        if (page < 1 || pageSize < 1) {
            throw contractInvalid("PARTNER_FINANCE_PAGINATION_INVALID")
        }

        return PartnerFinanceTransactionsPage(
            filters = PartnerFinanceTransactionsFilters(
                projectId = filtersObj.optNullableStringStrict("project_id"),
                contractType = filtersObj.optStringStrictOrDefault("contract_type", "all"),
                month = filtersObj.optNullableStringStrict("month"),
                category = filtersObj.optStringStrictOrDefault("category", "all")
            ),
            pagination = PartnerFinancePagination(
                page = page,
                pageSize = pageSize,
                totalCount = paginationObj.requireNonNegativeInt("total_count"),
                totalPages = paginationObj.requireNonNegativeInt("total_pages")
            ),
            items = items
        )
    }

    fun parseMonthlyReport(json: JSONObject): PartnerFinanceMonthlyReport {
        rejectForbiddenPiiKeys(json)
        val report = json.requireObject("report", "PARTNER_FINANCE_MONTHLY_MISSING")
        val vendorObj = report.requireObject("vendor", "PARTNER_FINANCE_VENDOR_MISSING")
        val filtersObj = report.requireObject("filters", "PARTNER_FINANCE_FILTERS_MISSING")
        val totalsObj = report.requireObject("totals", "PARTNER_FINANCE_TOTALS_MISSING")
        val rowsArr = report.requireArray("rows")
        val legacyArr = if (!report.has("legacy_rows") || report.isNull("legacy_rows")) {
            JSONArray()
        } else {
            report.requireArray("legacy_rows")
        }

        val rows = ArrayList<PartnerFinanceMonthlyRow>(rowsArr.length())
        for (i in 0 until rowsArr.length()) {
            val rowObj = rowsArr.optJSONObject(i)
                ?: throw contractInvalid("PARTNER_FINANCE_MONTHLY_ROW_INVALID")
            rows.add(parseMonthlyRow(rowObj))
        }

        val legacyRows = ArrayList<PartnerFinanceMonthlyLegacyRow>(legacyArr.length())
        for (i in 0 until legacyArr.length()) {
            val legacyObj = legacyArr.optJSONObject(i)
                ?: throw contractInvalid("PARTNER_FINANCE_MONTHLY_LEGACY_ROW_INVALID")
            legacyRows.add(parseMonthlyLegacyRow(legacyObj))
        }

        return PartnerFinanceMonthlyReport(
            authorizationDate = report.requireNonBlankString("authorization_date"),
            vendor = parseVendorInfo(vendorObj),
            filters = PartnerFinanceMonthlyFilters(
                month = filtersObj.requireNonBlankString("month"),
                projectId = filtersObj.optNullableStringStrict("project_id"),
                contractType = filtersObj.optStringStrictOrDefault("contract_type", "all")
            ),
            totals = PartnerFinanceMonthlyTotals(
                subLedgerCount = totalsObj.requireNonNegativeInt("sub_ledger_count"),
                balanceBeforeMonthPayableMinor = totalsObj.requireNonNegativeMinor("balance_before_month_payable_minor"),
                balanceBeforeMonthAdvanceMinor = totalsObj.requireNonNegativeMinor("balance_before_month_advance_minor"),
                openingPayableInMonthMinor = totalsObj.requireNonNegativeMinor("opening_payable_in_month_minor"),
                openingAdvanceInMonthMinor = totalsObj.requireNonNegativeMinor("opening_advance_in_month_minor"),
                openingPayableMinor = totalsObj.requireNonNegativeMinor("opening_payable_minor"),
                openingAdvanceMinor = totalsObj.requireNonNegativeMinor("opening_advance_minor"),
                obligationsInMonthMinor = totalsObj.requireNonNegativeMinor("obligations_in_month_minor"),
                paidInMonthMinor = totalsObj.requireNonNegativeMinor("paid_in_month_minor"),
                advancedInMonthMinor = totalsObj.requireNonNegativeMinor("advanced_in_month_minor"),
                advanceOffsetInMonthMinor = totalsObj.requireNonNegativeMinor("advance_offset_in_month_minor"),
                paidAndAdvancedInMonthMinor = totalsObj.requireNonNegativeMinor("paid_and_advanced_in_month_minor"),
                closingPayableMinor = totalsObj.requireNonNegativeMinor("closing_payable_minor"),
                closingAdvanceMinor = totalsObj.requireNonNegativeMinor("closing_advance_minor")
            ),
            rows = rows,
            legacyRows = legacyRows
        )
    }

    fun mapError(error: Throwable): PartnerFinanceError {
        if (error is BackendApiException) {
            val code = error.backendCode?.trim()?.takeIf { it.isNotEmpty() }
            val status = error.statusCode
            return when {
                status == 401 ||
                    error.kind == BackendFailureKind.UNAUTHENTICATED ||
                    code == "UNAUTHENTICATED" ||
                    code == "AUTH_UNAUTHENTICATED" -> PartnerFinanceError(
                    kind = PartnerFinanceErrorKind.UNAUTHENTICATED,
                    code = code ?: "UNAUTHENTICATED",
                    message = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                )

                status == 403 ||
                    error.kind == BackendFailureKind.FORBIDDEN ||
                    code == "ACCOUNT_PENDING_ACTIVATION" ||
                    code == "ACTOR_NOT_AVAILABLE" ||
                    code == "PARTNER_FORBIDDEN" -> PartnerFinanceError(
                    kind = PartnerFinanceErrorKind.FORBIDDEN,
                    code = code ?: "PARTNER_FORBIDDEN",
                    message = when (code) {
                        "ACCOUNT_PENDING_ACTIVATION" -> "Tài khoản đối tác đang chờ kích hoạt. Vui lòng kích hoạt hoặc liên hệ quản trị viên."
                        "ACTOR_NOT_AVAILABLE" -> "Tài khoản hiện không khả dụng trên hệ thống. Vui lòng liên hệ quản trị viên."
                        "PARTNER_FORBIDDEN" -> "Tài khoản này không có quyền truy cập Sổ công nợ đối tác."
                        else -> "Bạn không có quyền truy cập Sổ công nợ đối tác."
                    }
                )

                status == 404 ||
                    error.kind == BackendFailureKind.NOT_FOUND ||
                    code == "NOT_FOUND" -> PartnerFinanceError(
                    kind = PartnerFinanceErrorKind.NOT_FOUND,
                    code = code ?: "NOT_FOUND",
                    message = "Máy chủ/môi trường hiện tại chưa hỗ trợ tính năng Sổ công nợ."
                )

                status == 400 ||
                    error.kind == BackendFailureKind.INVALID_REQUEST ||
                    error.kind == BackendFailureKind.VALIDATION ||
                    code == "PARTNER_INVALID" ||
                    code == "CLIENT_AUTHORITY_FIELD_FORBIDDEN" -> PartnerFinanceError(
                    kind = PartnerFinanceErrorKind.INVALID,
                    code = code ?: "PARTNER_INVALID",
                    message = when (code) {
                        "CLIENT_AUTHORITY_FIELD_FORBIDDEN" -> "Yêu cầu chứa tham số định danh không được phép."
                        "PARTNER_INVALID" -> "Bộ lọc hoặc tham số Sổ công nợ không hợp lệ. Vui lòng kiểm tra lại."
                        else -> "Yêu cầu Sổ công nợ không hợp lệ. Vui lòng kiểm tra lại bộ lọc."
                    }
                )

                else -> PartnerFinanceError(
                    kind = PartnerFinanceErrorKind.UNAVAILABLE,
                    code = code ?: "PARTNER_UNAVAILABLE",
                    message = "Không thể tải dữ liệu Sổ công nợ. Vui lòng thử lại."
                )
            }
        }
        return PartnerFinanceError(
            kind = PartnerFinanceErrorKind.UNAVAILABLE,
            code = "PARTNER_UNAVAILABLE",
            message = "Không thể tải dữ liệu Sổ công nợ. Vui lòng thử lại."
        )
    }

    private fun parseVendorInfo(obj: JSONObject): PartnerFinanceVendorInfo = PartnerFinanceVendorInfo(
        vendorId = obj.requireNonBlankString("vendor_id"),
        displayName = obj.requireNonBlankString("display_name")
    )

    private fun parseSubLedger(obj: JSONObject): PartnerFinanceSubLedger = PartnerFinanceSubLedger(
        bookKey = obj.requireNonBlankString("book_key"),
        ledgerScope = obj.requireNonBlankString("ledger_scope"),
        projectId = obj.optNullableStringStrict("project_id"),
        projectDisplayName = obj.optNullableStringStrict("project_display_name"),
        projectActive = obj.optBooleanStrict("project_active", defaultValue = false),
        contractType = obj.requireNonBlankString("contract_type"),
        currentBalanceMinor = obj.requireSignedMinor("current_balance_minor"),
        balanceDirection = obj.requireNonBlankString("balance_direction"),
        payableMinor = obj.requireNonNegativeMinor("payable_minor"),
        advanceMinor = obj.requireNonNegativeMinor("advance_minor"),
        entryCount = obj.requireNonNegativeInt("entry_count"),
        hasOpeningEntry = obj.optBooleanStrict("has_opening_entry", defaultValue = false),
        latestEffectiveDate = obj.optNullableStringStrict("latest_effective_date")
    )

    private fun parseTransactionItem(obj: JSONObject): PartnerFinanceTransactionItem = PartnerFinanceTransactionItem(
        transactionId = obj.requireNonBlankString("transaction_id"),
        sourceKind = obj.requireNonBlankString("source_kind"),
        ledgerScope = obj.requireNonBlankString("ledger_scope"),
        effectiveDate = obj.requireNonBlankString("effective_date"),
        documentNo = obj.requireNonBlankString("document_no"),
        projectId = obj.optNullableStringStrict("project_id"),
        projectDisplayName = obj.optNullableStringStrict("project_display_name"),
        contractType = obj.optNullableStringStrict("contract_type"),
        transactionType = obj.requireNonBlankString("transaction_type"),
        transactionCategory = obj.requireNonBlankString("transaction_category"),
        amountMinor = obj.requireNonNegativeMinor("amount_minor"),
        balanceDeltaMinor = obj.requireSignedMinor("balance_delta_minor"),
        balanceAfterMinor = obj.requireSignedMinor("balance_after_minor"),
        isReversed = obj.optBooleanStrict("is_reversed", defaultValue = false),
        reversedDocumentNo = obj.optNullableStringStrict("reversed_document_no"),
        createdAt = obj.requireNonBlankString("created_at")
    )

    private fun parseMonthlyRow(obj: JSONObject): PartnerFinanceMonthlyRow = PartnerFinanceMonthlyRow(
        bookKey = obj.requireNonBlankString("book_key"),
        projectId = obj.requireNonBlankString("project_id"),
        projectDisplayName = obj.requireNonBlankString("project_display_name"),
        projectActive = obj.optBooleanStrict("project_active", defaultValue = false),
        contractType = obj.requireNonBlankString("contract_type"),
        balanceBeforeMonthMinor = obj.requireSignedMinor("balance_before_month_minor"),
        openingPayableInMonthMinor = obj.requireNonNegativeMinor("opening_payable_in_month_minor"),
        openingAdvanceInMonthMinor = obj.requireNonNegativeMinor("opening_advance_in_month_minor"),
        openingPayableMinor = obj.requireNonNegativeMinor("opening_payable_minor"),
        openingAdvanceMinor = obj.requireNonNegativeMinor("opening_advance_minor"),
        obligationsInMonthMinor = obj.requireNonNegativeMinor("obligations_in_month_minor"),
        paidInMonthMinor = obj.requireNonNegativeMinor("paid_in_month_minor"),
        advancedInMonthMinor = obj.requireNonNegativeMinor("advanced_in_month_minor"),
        advanceOffsetInMonthMinor = obj.requireNonNegativeMinor("advance_offset_in_month_minor"),
        paidAndAdvancedInMonthMinor = obj.requireNonNegativeMinor("paid_and_advanced_in_month_minor"),
        netChangeInMonthMinor = obj.requireSignedMinor("net_change_in_month_minor"),
        closingBalanceMinor = obj.requireSignedMinor("closing_balance_minor"),
        closingDirection = obj.requireNonBlankString("closing_direction"),
        closingPayableMinor = obj.requireNonNegativeMinor("closing_payable_minor"),
        closingAdvanceMinor = obj.requireNonNegativeMinor("closing_advance_minor"),
        currentBalanceMinor = obj.requireSignedMinor("current_balance_minor"),
        inMonthEntryCount = obj.requireNonNegativeInt("in_month_entry_count"),
        totalEntryCount = obj.requireNonNegativeInt("total_entry_count")
    )

    private fun parseMonthlyLegacyRow(obj: JSONObject): PartnerFinanceMonthlyLegacyRow = PartnerFinanceMonthlyLegacyRow(
        balanceBeforeMonthMinor = obj.requireSignedMinor("balance_before_month_minor"),
        obligationsInMonthMinor = obj.requireNonNegativeMinor("obligations_in_month_minor"),
        paidAndAdvancedInMonthMinor = obj.requireNonNegativeMinor("paid_and_advanced_in_month_minor"),
        closingBalanceMinor = obj.requireSignedMinor("closing_balance_minor"),
        closingDirection = obj.requireNonBlankString("closing_direction"),
        inMonthEntryCount = obj.requireNonNegativeInt("in_month_entry_count")
    )

    private fun normalizeContractType(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("all", ignoreCase = true)) return "all"
        val upper = trimmed.uppercase(Locale.US)
        return if (upper in CONTRACT_TYPES) upper else "all"
    }

    private fun normalizeTransactionCategory(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("all", ignoreCase = true)) return "all"
        val upper = trimmed.uppercase(Locale.US)
        return if (upper in TRANSACTION_CATEGORIES) upper else "all"
    }

    private fun groupThousandsDot(digits: String): String {
        val len = digits.length
        if (len <= 3) return digits
        val sb = StringBuilder(len + (len - 1) / 3)
        val firstGroup = len % 3
        var index = 0
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
            index = firstGroup
        }
        while (index < len) {
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(digits, index, index + 3)
            index += 3
        }
        return sb.toString()
    }

    private fun toRelativePath(url: HttpUrl): String = buildString {
        append(url.encodedPath)
        url.encodedQuery?.let { query ->
            append('?')
            append(query)
        }
    }

    private fun rejectForbiddenPiiKeys(value: Any?) {
        when (value) {
            is JSONObject -> {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key in FORBIDDEN_PII_KEYS) {
                        throw contractInvalid(
                            code = "PARTNER_FINANCE_FORBIDDEN_FIELD",
                            message = "Phản hồi Sổ công nợ chứa trường không được phép."
                        )
                    }
                    rejectForbiddenPiiKeys(value.opt(key))
                }
            }
            is JSONArray -> {
                for (i in 0 until value.length()) {
                    rejectForbiddenPiiKeys(value.opt(i))
                }
            }
        }
    }

    private fun JSONObject.requireObject(key: String, code: String): JSONObject =
        optJSONObject(key) ?: throw contractInvalid(code)

    private fun JSONObject.requireArray(key: String): JSONArray =
        optJSONArray(key) ?: throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")

    private fun JSONObject.requireNonBlankString(key: String): String {
        if (!has(key) || isNull(key)) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        val raw = opt(key)
        if (raw !is String) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        return trimmed
    }

    private fun JSONObject.optStringStrictOrDefault(key: String, defaultValue: String): String {
        if (!has(key) || isNull(key)) return defaultValue
        val raw = opt(key)
        if (raw !is String) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        return raw.trim().ifEmpty { defaultValue }
    }

    private fun JSONObject.optNullableStringStrict(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key)
        if (raw !is String) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        return raw.trim().ifEmpty { null }
    }

    private fun JSONObject.optBooleanStrict(key: String, defaultValue: Boolean): Boolean {
        if (!has(key) || isNull(key)) return defaultValue
        val raw = opt(key)
        if (raw !is Boolean) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        return raw
    }

    private fun JSONObject.requireNonNegativeInt(key: String): Int {
        if (!has(key) || isNull(key)) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        val raw = opt(key)
        val longVal = when (raw) {
            is Int -> raw.toLong()
            is Long -> raw
            else -> throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        if (longVal < 0L || longVal > Int.MAX_VALUE.toLong()) {
            throw contractInvalid("PARTNER_FINANCE_CONTRACT_INVALID")
        }
        return longVal.toInt()
    }

    private fun JSONObject.requireSignedMinor(key: String): String {
        val raw = opt(key)
        if (raw !is String || !SIGNED_MINOR_REGEX.matches(raw)) {
            throw contractInvalid(
                code = "PARTNER_FINANCE_MONEY_INVALID",
                message = "Định dạng số tiền Sổ công nợ không hợp lệ."
            )
        }
        return raw
    }

    private fun JSONObject.requireNonNegativeMinor(key: String): String {
        val raw = opt(key)
        if (raw !is String || !NON_NEGATIVE_MINOR_REGEX.matches(raw)) {
            throw contractInvalid(
                code = "PARTNER_FINANCE_MONEY_INVALID",
                message = "Định dạng số tiền Sổ công nợ không hợp lệ."
            )
        }
        return raw
    }

    private fun contractInvalid(
        code: String,
        message: String = "Dữ liệu Sổ công nợ từ máy chủ không hợp lệ."
    ): BackendApiException = BackendApiException(
        kind = BackendFailureKind.CONTRACT_INVALID,
        statusCode = 200,
        backendCode = code,
        message = message
    )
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
        if (newPassword == currentPassword) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "PASSWORD_UNCHANGED",
                message = "Mật khẩu mới phải khác mật khẩu hiện tại."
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
            requireOkTrue = true,
            clearSessionOn401 = false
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

    suspend fun fetchFinanceOverview(
        projectId: String? = null,
        contractType: String = "all"
    ): PartnerFinanceOverview = withContext(Dispatchers.IO) {
        val pathWithQuery = PartnerFinanceContract.buildOverviewPath(
            projectId = projectId,
            contractType = contractType
        )
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        PartnerFinanceContract.parseOverview(json)
    }

    suspend fun fetchFinanceTransactions(
        projectId: String? = null,
        contractType: String = "all",
        month: String? = null,
        category: String = "all",
        page: Int = 1,
        pageSize: Int = PartnerFinanceContract.DEFAULT_PAGE_SIZE
    ): PartnerFinanceTransactionsPage = withContext(Dispatchers.IO) {
        val pathWithQuery = PartnerFinanceContract.buildTransactionsPath(
            projectId = projectId,
            contractType = contractType,
            month = month,
            category = category,
            page = page,
            pageSize = pageSize
        )
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        PartnerFinanceContract.parseTransactionsPage(json)
    }

    suspend fun fetchFinanceMonthlyReport(
        month: String? = null,
        projectId: String? = null,
        contractType: String = "all"
    ): PartnerFinanceMonthlyReport = withContext(Dispatchers.IO) {
        val pathWithQuery = PartnerFinanceContract.buildMonthlyPath(
            month = month,
            projectId = projectId,
            contractType = contractType
        )
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        PartnerFinanceContract.parseMonthlyReport(json)
    }
}
