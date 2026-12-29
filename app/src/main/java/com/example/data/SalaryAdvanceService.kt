package com.example.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.MessageDigest
import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class SalaryAdvanceManagedProjectOption(
    val projectId: String,
    val displayName: String,
    val active: Boolean,
    val hasActiveAccountant: Boolean,
    val accountantUserId: String?,
    val accountantDisplayName: String?
)

data class SalaryAdvanceRequestCreatorOption(
    val userId: String,
    val displayName: String
)

data class SalaryAdvanceProjectOption(
    val projectId: String,
    val displayName: String,
    val active: Boolean = true
)

data class SalaryAdvanceBadgeCounts(
    val pm: Int = 0,
    val accountant: Int = 0,
    val supervisory: Int = 0
)

data class SalaryAdvanceActorContext(
    val appUserId: String,
    val displayName: String,
    val isProjectManager: Boolean,
    val isProjectAccountant: Boolean,
    val isSupervisoryViewer: Boolean,
    val isFullAdmin: Boolean,
    val isBod: Boolean,
    val managedProjects: List<SalaryAdvanceManagedProjectOption>,
    val authorizationDate: String,
    val requestCreators: List<SalaryAdvanceRequestCreatorOption> = emptyList(),
    val accountantProjects: List<SalaryAdvanceProjectOption> = emptyList(),
    val supervisoryProjects: List<SalaryAdvanceProjectOption> = emptyList(),
    val badgeCounts: SalaryAdvanceBadgeCounts = SalaryAdvanceBadgeCounts(),
    val isDisbursingAccountant: Boolean = false
) {
    val activeManagedProjects: List<SalaryAdvanceManagedProjectOption>
        get() = managedProjects.filter { it.active }

    val activeAccountantProjects: List<SalaryAdvanceProjectOption>
        get() = accountantProjects.filter { it.active }

    val activeSupervisoryProjects: List<SalaryAdvanceProjectOption>
        get() = supervisoryProjects.filter { it.active }
}

data class SalaryAdvanceWorkerBankAccountInfo(
    val hasBankAccount: Boolean,
    val bankId: String?,
    val institutionName: String?,
    val accountNumber: String?,
    val accountNumberMasked: String?,
    val accountHolderName: String?,
    val isSelfOwned: Boolean,
    val isQrOnly: Boolean = false
)

data class SalaryAdvanceWorker30dSummary(
    val windowDays: Int,
    val windowFromDate: String,
    val windowToDate: String,
    val timezone: String,
    val qualifyingRule: String,
    val totalCount: Int,
    val totalAmountVnd: String
)

data class SalaryAdvanceWorkerOption(
    val workerEntryId: String,
    val employeeCode: String,
    val displayName: String,
    val firstWorkDate: String,
    val providerType: String,
    val recruiterDisplayName: String?,
    val recruiterCode: String?,
    val hasPortrait: Boolean,
    val employmentStatus: String,
    val activeOnProjectCount: Int,
    val hasDuplicateCccd: Boolean,
    val isEligible: Boolean,
    val ineligibleReasons: List<String>,
    val bankTransferEligible: Boolean,
    val bankIneligibleReason: String?,
    val bankAccount: SalaryAdvanceWorkerBankAccountInfo?,
    val advance30dSummary: SalaryAdvanceWorker30dSummary?,
    val isBorrowedId: Boolean = false,
    val borrowedHolderFullName: String? = null,
    val borrowedHolderCccdMasked: String? = null,
    val workerCode: String? = null,
    val offLeaveDate: String? = null,
    val offDaysSinceLeave: Int? = null,
    val isRecentOffEligible: Boolean = false
)

data class SalaryAdvanceWorkerListResponse(
    val projectId: String,
    val workers: List<SalaryAdvanceWorkerOption>,
    val hasMore: Boolean,
    val nextCursor: String?
)

data class SalaryAdvanceWorkerEligibilityView(
    val isEligible: Boolean,
    val statusLabel: String,
    val reasonCodes: List<String>,
    val reasonLabels: List<String>,
    val blockingMessage: String?,
    val portraitStatusLabel: String,
    val hasPortrait: Boolean,
    val offLeaveDate: String? = null,
    val offDaysSinceLeave: Int? = null,
    val isRecentOffEligible: Boolean = false,
    val badgeTone: String = "success" // "success" | "warning" | "error"
)

data class SalaryAdvanceWorkerBankTransferView(
    val canUseBankTransfer: Boolean,
    val hasBankAccount: Boolean,
    val isSelfOwned: Boolean,
    val statusLabel: String,
    val reasonCode: String?,
    val blockingMessage: String?,
    val bankId: String?,
    val institutionName: String?,
    val accountNumberDisplay: String?,
    val accountHolderName: String?,
    val isQrOnly: Boolean = false
)

data class TransitionDisbursementUiState(
    val showDisbursementSection: Boolean,
    val requireDisbursedCheckboxToSubmit: Boolean,
    val uploadButtonEnabled: Boolean,
    val submitBlockedByCheckbox: Boolean,
    val uploadButtonLabel: String,
    val uploadSectionLabel: String,
    val uploadHelperText: String,
    val submitLabel: String
)

sealed class QuickBankAccountValidationResult {
    data class Valid(
        val bankId: String?,
        val customBankName: String?,
        val accountNumber: String,
        val accountHolderName: String,
        val patch: JSONObject
    ) : QuickBankAccountValidationResult()

    data class Invalid(val message: String) : QuickBankAccountValidationResult()
}

data class SalaryAdvanceWorkerHistoryItem(
    val requestId: String,
    val projectId: String,
    val projectDisplayName: String,
    val workerEntryId: String,
    val workerEmployeeCode: String,
    val workerDisplayName: String,
    val requestedAmountVnd: String,
    val paymentMethod: String,
    val initialContent: String?,
    val requestState: String,
    val evidenceReviewState: String,
    val effectiveDate: String,
    val effectiveAt: String,
    val createdAt: String,
    val decidedAt: String?,
    val evidenceReviewedAt: String?,
    val createdByDisplayName: String,
    val decidedByDisplayName: String?,
    val evidenceReviewedByDisplayName: String?,
    val currentEvidenceVersion: Int? = null,
    val evidenceKind: String? = null
)

data class SalaryAdvanceWorkerHistoryResponse(
    val requestId: String?,
    val workerEntryId: String,
    val workerEmployeeCode: String,
    val workerDisplayName: String,
    val periodMode: String,
    val month: String?,
    val fromDate: String?,
    val toDate: String?,
    val timezone: String,
    val qualifyingRule: String,
    val totalCount: Int,
    val totalAmountVnd: String,
    val items: List<SalaryAdvanceWorkerHistoryItem>,
    val hasMore: Boolean,
    val nextCursor: String?
)

data class CreateSalaryAdvancePayload(
    val projectId: String,
    val workerEntryId: String,
    val requestedAmountVnd: String,
    val paymentMethod: String,
    val initialContent: String
) {
    fun fingerprintKey(): String {
        return "$projectId|$workerEntryId|$requestedAmountVnd|$paymentMethod|$initialContent"
    }
}

sealed class CreateSalaryAdvanceValidationResult {
    data class Valid(val payload: CreateSalaryAdvancePayload) : CreateSalaryAdvanceValidationResult()
    data class Invalid(
        val message: String,
        val fieldErrors: Map<String, String>
    ) : CreateSalaryAdvanceValidationResult()
}

data class SalaryAdvanceCreatedRequestSummary(
    val requestId: String,
    val projectId: String,
    val projectDisplayName: String,
    val workerEntryId: String,
    val workerEmployeeCode: String,
    val workerDisplayName: String,
    val requestedAmountVnd: String,
    val paymentMethod: String,
    val initialContent: String,
    val requestState: String,
    val evidenceReviewState: String,
    val version: Int,
    val replayed: Boolean
)

data class SalaryAdvancePaymentDestinationSnapshot(
    val bankId: String?,
    val institutionName: String,
    val accountNumber: String,
    val accountNumberMasked: String,
    val accountHolderName: String
)

data class SalaryAdvanceWorkerPortraitMeta(
    val documentId: String,
    val version: Int,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String
)

data class SalaryAdvanceWorkerBankQrMeta(
    val documentId: String,
    val version: Int,
    val mimeType: String,
    val sizeBytes: Long
)

data class SalaryAdvanceCurrentEvidenceMeta(
    val evidenceVersion: Int,
    val evidenceKind: String,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String,
    val uploadedByUserId: String,
    val uploadedByDisplayName: String,
    val uploadedAt: String,
    val reviewedByUserId: String?,
    val reviewedByDisplayName: String?,
    val reviewedAt: String?,
    val reviewNote: String?,
    val reviewedWorkerPortraitDocumentId: String?,
    val reviewedWorkerPortraitVersion: Int?
)

data class SalaryAdvanceAllowedActions(
    val canPostMessage: Boolean = false,
    val canProvideInfo: Boolean = false,
    val canWithdraw: Boolean = false,
    val canUploadEvidence: Boolean = false,
    val canRequestInfo: Boolean = false,
    val canApprove: Boolean = false,
    val canReject: Boolean = false,
    val canMarkHandledExternally: Boolean = false,
    val canReviewEvidence: Boolean = false
)

data class SalaryAdvanceProjectAccountantActor(
    val appUserId: String,
    val displayName: String
)

data class SalaryAdvanceDisbursementBatchBill(
    val billId: String,
    val billMimeType: String,
    val billSizeBytes: Long,
    val uploadedAt: String,
    val uploadedByUserId: String,
    val uploadedByDisplayName: String
)

data class SalaryAdvanceDisbursementBatchBadge(
    val batchId: String,
    val batchCode: String,
    val requestCount: Int,
    val totalAmountVnd: String,
    val recipientDisplayName: String,
    val hasBill: Boolean,
    val billCount: Int,
    val bills: List<SalaryAdvanceDisbursementBatchBill> = emptyList(),
    val note: String? = null,
    val disbursedByUserId: String? = null,
    val disbursedByDisplayName: String? = null,
    val disbursedAt: String? = null
)

data class SalaryAdvanceStageEvidenceItem(
    val evidenceVersion: Int,
    val previewPath: String,
    val uploadedByDisplayName: String,
    val uploadedAt: String,
    val captionNote: String?,
    val evidenceKind: String,
    val actorRole: String
)

enum class SalaryAdvanceQueueRoleMode {
    DISBURSING_ONLY,
    PROJECT_ACCOUNTANT,
    PROJECT_ACCOUNTANT_AND_DISBURSING,
    PM,
    SUPERVISORY
}

enum class SalaryAdvanceCompletionFilter {
    PENDING,
    COMPLETED,
    ALL
}

data class SalaryAdvanceCompletionFilterCopy(
    val pendingLabel: String,
    val completedLabel: String,
    val allLabel: String,
    val pendingHint: String
)

data class SalaryAdvanceCompletionFilterResult(
    val pendingCount: Int,
    val completedCount: Int,
    val autoHidingCompleted: Boolean,
    val visibleRequests: List<SalaryAdvanceRequestSummary>
)

data class SalaryAdvanceRequestSummary(
    val requestId: String,
    val projectId: String,
    val projectDisplayName: String,
    val workerEntryId: String,
    val workerEmployeeCode: String,
    val workerDisplayName: String,
    val workerFirstWorkDate: String?,
    val workerRecruiterDisplayName: String?,
    val workerRecruiterCode: String?,
    val workerProviderType: String?,
    val workerPortrait: SalaryAdvanceWorkerPortraitMeta?,
    val requestedAmountVnd: String,
    val paymentMethod: String,
    val paymentDestinationSnapshot: SalaryAdvancePaymentDestinationSnapshot?,
    val initialContent: String,
    val requestState: String,
    val evidenceReviewState: String,
    val version: Int,
    val createdByUserId: String,
    val createdByDisplayName: String,
    val decidedByUserId: String?,
    val decidedByDisplayName: String?,
    val decidedAt: String?,
    val decisionNote: String?,
    val handledExternallyByUserId: String?,
    val handledExternallyByDisplayName: String?,
    val handledExternallyAt: String?,
    val handledExternallyNote: String?,
    val withdrawnByUserId: String?,
    val withdrawnByDisplayName: String?,
    val withdrawnAt: String?,
    val withdrawnNote: String?,
    val currentEvidence: SalaryAdvanceCurrentEvidenceMeta?,
    val currentProjectAccountant: SalaryAdvanceProjectAccountantActor?,
    val allowedActions: SalaryAdvanceAllowedActions,
    val lastActivityAt: String,
    val createdAt: String,
    val updatedAt: String,
    val isBorrowedId: Boolean = false,
    val borrowedHolderFullName: String? = null,
    val borrowedHolderCccdMasked: String? = null,
    val workerBankQr: SalaryAdvanceWorkerBankQrMeta? = null,
    val canConfirmDisbursed: Boolean = false,
    val disbursedByUserId: String? = null,
    val disbursedByDisplayName: String? = null,
    val disbursedAt: String? = null,
    val disbursedNote: String? = null,
    val disbursementBatch: SalaryAdvanceDisbursementBatchBadge? = null
)

data class SalaryAdvanceRequestListResponse(
    val requests: List<SalaryAdvanceRequestSummary>,
    val hasMore: Boolean,
    val nextCursor: String?,
    val badgeCount: Int? = null,
    val badgeCountCapped: Boolean = false
)

data class SalaryAdvanceEventItem(
    val eventId: String,
    val eventSeq: Int,
    val eventType: String,
    val actorUserId: String,
    val actorDisplayName: String,
    val actorRole: String,
    val fromRequestState: String?,
    val toRequestState: String,
    val fromEvidenceReviewState: String?,
    val toEvidenceReviewState: String,
    val messageText: String?,
    val evidenceVersion: Int?,
    val evidenceKind: String?,
    val evidenceMimeType: String?,
    val evidenceSizeBytes: Long?,
    val evidenceChecksumSha256: String?,
    val reviewedWorkerPortraitDocumentId: String?,
    val reviewedWorkerPortraitVersion: Int?,
    val createdAt: String
)

data class SalaryAdvanceEvidenceVersionItem(
    val evidenceVersion: Int,
    val evidenceKind: String,
    val eventId: String,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String,
    val captionNote: String?,
    val uploadedByUserId: String,
    val uploadedByDisplayName: String,
    val uploadedAt: String
)

data class SalaryAdvanceRequestDetail(
    val request: SalaryAdvanceRequestSummary,
    val events: List<SalaryAdvanceEventItem>,
    val evidenceVersions: List<SalaryAdvanceEvidenceVersionItem>,
    val workerAdvance30dSummary: SalaryAdvanceWorker30dSummary?,
    val replayed: Boolean = false
)

data class SalaryAdvancePresignedUploadTarget(
    val method: String,
    val url: String,
    val expiresAt: String,
    val headers: Map<String, String>
)

data class SalaryAdvanceEvidenceReserveResponse(
    val requestId: String,
    val uploadId: String,
    val expectedVersion: Int,
    val mimeType: String,
    val sizeBytes: Long,
    val checksumSha256: String,
    val expiresAt: String,
    val upload: SalaryAdvancePresignedUploadTarget,
    val replayed: Boolean
)

data class SalaryAdvanceRequestAttentionView(
    val needsPmInfoResponse: Boolean,
    val needsPmEvidenceUpload: Boolean,
    val needsPmAttention: Boolean,
    val pmAttentionReason: String?
)

object SalaryAdvanceContract {
    val PAYMENT_METHODS = setOf("CASH", "BANK_TRANSFER")
    const val EVIDENCE_MAX_BYTES: Long = 10L * 1024L * 1024L // 10 MB
    const val EVIDENCE_MAX_PHOTOS_PER_BATCH: Int = 5
    val EVIDENCE_MIME_TYPES = setOf("image/jpeg", "image/png")

    val REQUEST_STATE_FILTER_OPTIONS = listOf(
        "ALL" to "Tất cả trạng thái",
        "OPEN" to "Đang mở",
        "NEEDS_INFO" to "Cần bổ sung",
        "APPROVED" to "Đã chấp thuận",
        "REJECTED" to "Đã từ chối",
        "WITHDRAWN" to "Đã rút"
    )

    val EVIDENCE_REVIEW_STATE_FILTER_OPTIONS = listOf(
        "ALL" to "Tất cả đối chiếu",
        "NOT_UPLOADED" to "Chưa có ảnh",
        "PENDING_REVIEW" to "Chờ đối chiếu",
        "REVIEWED" to "Đã đối chiếu",
        "RETAKE_REQUIRED" to "Cần gửi lại ảnh"
    )

    val WORKER_PICKER_ELIGIBILITY_FILTER_OPTIONS = listOf(
        "ALL" to "Tất cả",
        "ELIGIBLE" to "Đủ điều kiện",
        "INELIGIBLE" to "Chưa đủ ĐK"
    )

    val HISTORY_PERIOD_MODES = listOf(
        "THIS_MONTH" to "Tháng này",
        "LAST_30_DAYS" to "30 ngày gần nhất",
        "MONTH" to "Chọn tháng",
        "ALL" to "Toàn bộ",
        "CUSTOM_RANGE" to "Tùy chỉnh khoảng ngày"
    )

    const val SUMMARY_30D_RULE_APPROVED_NOTICE =
        "Tính tất cả các yêu cầu ứng lương đã được Kế toán chấp thuận (APPROVED), tính theo ngày duyệt ứng (múi giờ Asia/Ho_Chi_Minh)."

    const val SUMMARY_30D_RULE_LEGACY_REVIEWED_NOTICE =
        "Chỉ tính các yêu cầu ứng lương đã được Kế toán chấp thuận và đã xác nhận đối chiếu chứng từ nhận tiền (APPROVED + REVIEWED), tính theo ngày hoàn tất đối chiếu chứng từ (múi giờ Asia/Ho_Chi_Minh)."

    const val SUMMARY_30D_RULE_NOTICE = SUMMARY_30D_RULE_APPROVED_NOTICE

    fun summaryRuleNotice(qualifyingRule: String?): String {
        return if (qualifyingRule?.trim()?.uppercase(Locale.ROOT) == "APPROVED_AND_EVIDENCE_REVIEWED") {
            SUMMARY_30D_RULE_LEGACY_REVIEWED_NOTICE
        } else {
            SUMMARY_30D_RULE_APPROVED_NOTICE
        }
    }

    private val UUID_PATTERN =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    private val ISO_DATE_PATTERN = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val UI_DATE_PATTERN = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$")
    private val ISO_MONTH_PATTERN = Regex("^(\\d{4})-(0[1-9]|1[0-2])$")
    private val UI_MONTH_PATTERN = Regex("^(0[1-9]|1[0-2])/(\\d{4})$")
    private val MAX_PG_BIGINT = BigInteger("9223372036854775807")
    private val VIETNAM_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    private fun isValidCalendarDate(year: Int, month: Int, day: Int): Boolean {
        if (year < 1900 || year > 2100 || month !in 1..12 || day !in 1..31) return false
        val cal = Calendar.getInstance(VIETNAM_TIMEZONE, Locale.US)
        cal.isLenient = false
        cal.clear()
        cal.set(year, month - 1, day)
        return runCatching { cal.timeInMillis }.isSuccess
    }

    val ERROR_MESSAGES: Map<String, String> = mapOf(
        "UNAUTHENTICATED" to "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.",
        "SALARY_ADVANCE_UNAUTHENTICATED" to "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.",
        "ACTOR_NOT_AVAILABLE" to "Tài khoản của bạn hiện chưa sẵn sàng để sử dụng phân hệ Ứng lương.",
        "SALARY_ADVANCE_ACCOUNT_UNAVAILABLE" to "Tài khoản của bạn hiện chưa sẵn sàng để sử dụng phân hệ Ứng lương.",
        "SALARY_ADVANCE_ACCESS_DENIED" to "Bạn không có quyền thực hiện thao tác này hoặc không được phân công vào dự án tương ứng.",
        "SALARY_ADVANCE_PROJECT_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_WORKER_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_REQUEST_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_EVIDENCE_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_WORKER_PORTRAIT_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_WORKER_PORTRAIT_MISSING" to "Hồ sơ người lao động hiện chưa có ảnh chân dung chuẩn trong hệ thống để đối chiếu nhận tiền mặt.",
        "SALARY_ADVANCE_NOT_FOUND" to "Không tìm thấy yêu cầu ứng lương hoặc dữ liệu liên quan.",
        "SALARY_ADVANCE_PROJECT_INACTIVE" to "Dự án được chọn hiện không còn ở trạng thái hoạt động.",
        "SALARY_ADVANCE_PROJECT_ACCOUNTANT_UNASSIGNED" to "Dự án này chưa có Kế toán dự án đang hoạt động. Vui lòng liên hệ Admin cấu hình Kế toán dự án trước khi gửi yêu cầu.",
        "SALARY_ADVANCE_WORKER_PROJECT_MISMATCH" to "Người lao động được chọn không thuộc phạm vi dự án này hoặc chưa có công hợp lệ.",
        "SALARY_ADVANCE_WORKER_NOT_IN_PROJECT" to "Người lao động được chọn không thuộc phạm vi dự án này hoặc chưa có công hợp lệ.",
        "SALARY_ADVANCE_WORKER_INELIGIBLE_STATUS" to "Người lao động hiện không ở trạng thái đang làm việc (ON) nên không đủ điều kiện ứng lương.",
        "SALARY_ADVANCE_WORKER_VENDOR_RECRUITED" to "Người lao động do Vendor tuyển dụng không thuộc diện tạo yêu cầu ứng lương trên hệ thống.",
        "SALARY_ADVANCE_WORKER_MULTI_PROJECT_ON" to "Người lao động đang ở trạng thái làm việc (ON) tại từ 2 dự án trở lên nên không đủ điều kiện ứng lương.",
        "SALARY_ADVANCE_WORKER_DUPLICATE_CCCD" to "Hồ sơ người lao động đang thuộc nhóm trùng CCCD cần rà soát nên tạm thời bị chặn ứng lương.",
        "SALARY_ADVANCE_PAYMENT_METHOD_INVALID" to "Vui lòng chọn phương thức nhận tiền hợp lệ (Tiền mặt hoặc Chuyển khoản).",
        "SALARY_ADVANCE_BANK_ACCOUNT_MISSING" to "Hồ sơ người lao động chưa có đầy đủ thông tin tài khoản ngân hàng hoặc ảnh mã QR nhận tiền (BANK_QR) để nhận chuyển khoản.",
        "SALARY_ADVANCE_BANK_ACCOUNT_NOT_SELF_OWNED" to "Tên chủ tài khoản ngân hàng không trùng khớp với họ tên người lao động (không chính chủ). Không thể tạo yêu cầu chuyển khoản.",
        "SALARY_ADVANCE_AMOUNT_INVALID" to "Số tiền ứng lương không hợp lệ (phải là số nguyên dương VNĐ).",
        "SALARY_ADVANCE_CONTENT_INVALID" to "Nội dung tin nhắn hoặc ghi chú không hợp lệ.",
        "SALARY_ADVANCE_NOTE_INVALID" to "Nội dung tin nhắn hoặc ghi chú không hợp lệ.",
        "SALARY_ADVANCE_MESSAGE_REQUIRED" to "Vui lòng nhập nội dung trao đổi.",
        "SALARY_ADVANCE_REASON_REQUIRED" to "Vui lòng nhập lý do từ chối yêu cầu ứng lương.",
        "SALARY_ADVANCE_STATE_CONFLICT" to "Trạng thái yêu cầu ứng lương đã thay đổi và không còn cho phép thao tác này. Hệ thống đã tải lại dữ liệu mới nhất.",
        "SALARY_ADVANCE_VERSION_CONFLICT" to "Yêu cầu ứng lương vừa được người dùng khác cập nhật. Hệ thống đã tải lại phiên bản mới nhất.",
        "SALARY_ADVANCE_IDEMPOTENCY_INVALID" to "Thiếu hoặc sai định dạng mã chống gửi trùng (Idempotency-Key). Vui lòng thử lại.",
        "SALARY_ADVANCE_IDEMPOTENCY_REQUIRED" to "Thiếu hoặc sai định dạng mã chống gửi trùng (Idempotency-Key). Vui lòng thử lại.",
        "SALARY_ADVANCE_IDEMPOTENCY_CONFLICT" to "Thao tác đang được xử lý hoặc mã chống gửi trùng bị xung đột. Hệ thống đã làm mới trạng thái.",
        "SALARY_ADVANCE_QUERY_INVALID" to "Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.",
        "SALARY_ADVANCE_PROJECT_INVALID" to "Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.",
        "SALARY_ADVANCE_WORKER_INVALID" to "Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.",
        "SALARY_ADVANCE_REQUEST_INVALID" to "Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.",
        "SALARY_ADVANCE_PAYLOAD_INVALID" to "Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại các trường thông tin.",
        "SALARY_ADVANCE_ACTION_INVALID" to "Thao tác chuyển trạng thái không hợp lệ.",
        "SALARY_ADVANCE_DECISION_INVALID" to "Quyết định đối chiếu chứng từ không hợp lệ.",
        "SALARY_ADVANCE_EVIDENCE_MIME_INVALID" to "Định dạng ảnh chứng từ không hợp lệ (chỉ chấp nhận JPEG hoặc PNG).",
        "SALARY_ADVANCE_EVIDENCE_SIZE_INVALID" to "Dung lượng ảnh chứng từ vượt quá giới hạn 10 MB hoặc tệp rỗng.",
        "SALARY_ADVANCE_EVIDENCE_CHECKSUM_INVALID" to "Mã kiểm tra toàn vẹn ảnh chứng từ (SHA-256) không khớp. Vui lòng thử tải lại.",
        "SALARY_ADVANCE_EVIDENCE_CONTENT_INVALID" to "Nội dung tệp ảnh chứng từ bị lỗi hoặc không đúng định dạng JPEG/PNG.",
        "SALARY_ADVANCE_EVIDENCE_UPLOAD_MISSING" to "Chưa tìm thấy tệp ảnh chứng từ trên kho lưu trữ. Vui lòng thực hiện tải lên lại.",
        "SALARY_ADVANCE_EVIDENCE_VERSION_INVALID" to "Phiên bản ảnh chứng từ không hợp lệ.",
        "SALARY_ADVANCE_EVIDENCE_VERSION_CONFLICT" to "Ảnh chứng từ vừa được cập nhật sang phiên bản mới hơn. Hệ thống đã tải lại dữ liệu.",
        "SALARY_ADVANCE_UPLOAD_ID_INVALID" to "Phiên tải ảnh chứng từ không hợp lệ. Vui lòng thử lại.",
        "SALARY_ADVANCE_UPLOAD_SUPERSEDED" to "Phiên tải ảnh này đã bị thay thế bởi một lần tải mới hơn.",
        "SALARY_ADVANCE_UPLOAD_EXPIRED" to "Phiên tải ảnh chứng từ đã hết hạn (quá 15 phút). Vui lòng thử tải lên lại.",
        "SALARY_ADVANCE_STORAGE_UNAVAILABLE" to "Kho lưu trữ ảnh chứng từ tạm thời gián đoạn. Vui lòng thử lại sau.",
        "SALARY_ADVANCE_UNAVAILABLE" to "Hệ thống tạm thời chưa xử lý được yêu cầu. Vui lòng thử lại."
    )

    private val WORKER_INELIGIBLE_REASON_LABELS = mapOf(
        "WORKER_STATUS_OFF" to "NLĐ đã nghỉ việc (OFF) quá 31 ngày",
        "WORKER_STATUS_UNCONFIRMED" to "Trạng thái làm việc chưa xác nhận (UNCONFIRMED)",
        "WORKER_VENDOR_RECRUITED" to "Người lao động do Vendor tuyển dụng không thuộc diện ứng lương trên BI",
        "WORKER_MULTI_PROJECT_ON" to "NLĐ đang ON tại từ 2 dự án trở lên",
        "WORKER_DUPLICATE_CCCD" to "Hồ sơ thuộc nhóm trùng CCCD cần rà soát"
    )

    private val BANK_INELIGIBLE_REASON_LABELS = mapOf(
        "BANK_ACCOUNT_MISSING" to "Hồ sơ NLĐ chưa có đầy đủ thông tin tài khoản ngân hàng hoặc ảnh mã QR nhận tiền (BANK_QR)",
        "BANK_ACCOUNT_NOT_SELF_OWNED" to "Tên chủ tài khoản ngân hàng không trùng khớp với họ tên NLĐ (không chính chủ)"
    )

    private val CONFLICT_ERROR_CODES = setOf(
        "SALARY_ADVANCE_VERSION_CONFLICT",
        "SALARY_ADVANCE_STATE_CONFLICT",
        "SALARY_ADVANCE_EVIDENCE_VERSION_CONFLICT",
        "SALARY_ADVANCE_WORKER_PORTRAIT_VERSION_CONFLICT",
        "SALARY_ADVANCE_IDEMPOTENCY_CONFLICT"
    )

    fun canShowPmSalaryAdvanceEntry(context: SalaryAdvanceActorContext?): Boolean {
        if (context == null) return false
        return context.isProjectManager && context.activeManagedProjects.isNotEmpty()
    }

    fun availableQueues(context: SalaryAdvanceActorContext?): List<String> {
        if (context == null) return emptyList()
        return buildList {
            if (context.isProjectManager && context.activeManagedProjects.isNotEmpty()) {
                add("PM")
            }
            if ((context.isProjectAccountant && context.activeAccountantProjects.isNotEmpty()) || context.isDisbursingAccountant) {
                add("ACCOUNTANT")
            }
            if (context.isSupervisoryViewer && context.activeSupervisoryProjects.isNotEmpty()) {
                add("SUPERVISORY")
            }
        }
    }

    fun canAccessSalaryAdvanceWorkspace(context: SalaryAdvanceActorContext?): Boolean {
        if (context == null) return false
        return (context.isProjectManager && context.activeManagedProjects.isNotEmpty()) ||
            (context.isProjectAccountant && context.activeAccountantProjects.isNotEmpty()) ||
            context.isDisbursingAccountant ||
            (context.isSupervisoryViewer && context.activeSupervisoryProjects.isNotEmpty())
    }

    fun resolveDefaultQueue(
        context: SalaryAdvanceActorContext,
        preferredQueue: String? = null
    ): String {
        val queues = availableQueues(context)
        val cleanPreferred = preferredQueue?.trim()?.uppercase(Locale.ROOT)
        if (!cleanPreferred.isNullOrEmpty() && cleanPreferred in queues) {
            return cleanPreferred
        }
        return when {
            "ACCOUNTANT" in queues && "PM" !in queues -> "ACCOUNTANT"
            "PM" in queues -> "PM"
            "ACCOUNTANT" in queues -> "ACCOUNTANT"
            "SUPERVISORY" in queues -> "SUPERVISORY"
            else -> "PM"
        }
    }

    fun queueShortLabel(queue: String): String {
        return when (queue.trim().uppercase(Locale.ROOT)) {
            "ACCOUNTANT" -> "Hàng đợi Kế toán"
            "SUPERVISORY" -> "Giám sát"
            else -> "Của tôi (QLDA)"
        }
    }

    fun projectsForQueue(
        context: SalaryAdvanceActorContext,
        queue: String
    ): List<SalaryAdvanceProjectOption> {
        return when (queue.trim().uppercase(Locale.ROOT)) {
            "ACCOUNTANT" -> context.activeAccountantProjects
            "SUPERVISORY" -> context.activeSupervisoryProjects
            else -> context.activeManagedProjects.map {
                SalaryAdvanceProjectOption(
                    projectId = it.projectId,
                    displayName = it.displayName,
                    active = it.active
                )
            }
        }
    }

    fun errorMessageForCode(code: String?): String {
        if (code.isNullOrBlank()) {
            return ERROR_MESSAGES.getValue("SALARY_ADVANCE_UNAVAILABLE")
        }
        return ERROR_MESSAGES[code.trim()] ?: ERROR_MESSAGES.getValue("SALARY_ADVANCE_UNAVAILABLE")
    }

    fun isConflictError(statusCode: Int?, backendCode: String?): Boolean {
        if (statusCode == 409) return true
        return backendCode != null && backendCode in CONFLICT_ERROR_CODES
    }

    fun newIdempotencyKey(prefix: String = "sa-create"): String {
        val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "").take(20).ifBlank { "sa" }
        return "$safePrefix-${UUID.randomUUID()}"
    }

    fun isProjectWorkerHiddenFromPicker(worker: SalaryAdvanceWorkerOption?): Boolean {
        if (worker == null) return true
        if (worker.employmentStatus.equals("OFF", ignoreCase = true) && !worker.isRecentOffEligible) return true
        if (worker.employmentStatus.equals("UNCONFIRMED", ignoreCase = true)) return true
        if (worker.providerType.equals("vendor", ignoreCase = true)) return true
        if (
            worker.ineligibleReasons.any {
                (it.equals("WORKER_STATUS_OFF", ignoreCase = true) && !worker.isRecentOffEligible) ||
                    it.equals("WORKER_VENDOR_RECRUITED", ignoreCase = true) ||
                    it.equals("WORKER_STATUS_UNCONFIRMED", ignoreCase = true)
            }
        ) {
            return true
        }
        return false
    }

    fun filterSelectableProjectWorkers(
        workers: List<SalaryAdvanceWorkerOption>,
        includeIneligibleOnSearch: Boolean = false
    ): List<SalaryAdvanceWorkerOption> {
        if (includeIneligibleOnSearch) {
            val eligibleFirst = mutableListOf<SalaryAdvanceWorkerOption>()
            val ineligibleAfter = mutableListOf<SalaryAdvanceWorkerOption>()
            for (worker in workers) {
                val hidden = isProjectWorkerHiddenFromPicker(worker)
                if (!hidden && describeWorkerEligibility(worker).isEligible) {
                    eligibleFirst.add(worker)
                } else {
                    ineligibleAfter.add(worker)
                }
            }
            return eligibleFirst + ineligibleAfter
        }
        return workers.filterNot { isProjectWorkerHiddenFromPicker(it) }
    }

    fun getWorkerIneligibleReasonLabel(reason: String): String {
        return WORKER_INELIGIBLE_REASON_LABELS[reason.trim()] ?: reason
    }

    fun getBankIneligibleReasonLabel(reason: String): String {
        return BANK_INELIGIBLE_REASON_LABELS[reason.trim()] ?: reason
    }

    /**
     * Uses backend-provided eligibility flags/reasons as the single source of truth.
     * Never recalculates duplicate CCCD or permissions on the client.
     */
    fun describeWorkerEligibility(worker: SalaryAdvanceWorkerOption): SalaryAdvanceWorkerEligibilityView {
        val reasons = buildList<String> {
            for (raw in worker.ineligibleReasons) {
                val code = raw.trim()
                if (code.isEmpty()) continue
                if (code.equals("WORKER_STATUS_OFF", ignoreCase = true) && worker.isRecentOffEligible) continue
                if (none { it.equals(code, ignoreCase = true) }) add(code)
            }
            if (
                worker.providerType.equals("vendor", ignoreCase = true) &&
                none { it.equals("WORKER_VENDOR_RECRUITED", ignoreCase = true) }
            ) {
                add("WORKER_VENDOR_RECRUITED")
            }
            if (
                worker.employmentStatus.equals("OFF", ignoreCase = true) &&
                !worker.isRecentOffEligible &&
                none { it.equals("WORKER_STATUS_OFF", ignoreCase = true) }
            ) {
                add("WORKER_STATUS_OFF")
            }
            if (
                worker.employmentStatus.equals("UNCONFIRMED", ignoreCase = true) &&
                none { it.equals("WORKER_STATUS_UNCONFIRMED", ignoreCase = true) }
            ) {
                add("WORKER_STATUS_UNCONFIRMED")
            }
        }
        val isRecentOffWorker = worker.employmentStatus.equals("OFF", ignoreCase = true) && worker.isRecentOffEligible
        val isEligible = (worker.isEligible || isRecentOffWorker) && reasons.isEmpty()
        val vendorRecruiterName = sanitizeNonUuidLabel(worker.recruiterDisplayName)
        val reasonLabels = reasons.map { code ->
            if (code.equals("WORKER_VENDOR_RECRUITED", ignoreCase = true) && vendorRecruiterName != null) {
                "Người lao động do Vendor tuyển dụng ($vendorRecruiterName) không thuộc diện ứng lương trên BI"
            } else {
                getWorkerIneligibleReasonLabel(code)
            }
        }
        val portraitStatusLabel = if (worker.hasPortrait) {
            "Đã có ảnh chân dung"
        } else {
            "Thiếu ảnh chân dung hồ sơ"
        }

        if (!isEligible) {
            val effectiveReasonLabels = if (reasonLabels.isNotEmpty()) {
                reasonLabels
            } else {
                listOf("Không đủ điều kiện nghiệp vụ theo máy chủ")
            }
            val joined = effectiveReasonLabels.joinToString("; ")
            return SalaryAdvanceWorkerEligibilityView(
                isEligible = false,
                statusLabel = "Không đủ điều kiện",
                reasonCodes = reasons,
                reasonLabels = effectiveReasonLabels,
                blockingMessage = "Không thể ứng lương cho NLĐ này: $joined.",
                portraitStatusLabel = portraitStatusLabel,
                hasPortrait = worker.hasPortrait,
                offLeaveDate = worker.offLeaveDate,
                offDaysSinceLeave = worker.offDaysSinceLeave,
                isRecentOffEligible = worker.isRecentOffEligible,
                badgeTone = "error"
            )
        }

        val statusLabel = if (isRecentOffWorker) {
            val leaveDateUi = formatWorkDateVi(worker.offLeaveDate, fallbackLabel = "")
            if (leaveDateUi.isNotEmpty()) {
                "Đã nghỉ ≤ 31 ngày (nghỉ $leaveDateUi)"
            } else {
                "Đã nghỉ ≤ 31 ngày"
            }
        } else {
            "Đủ điều kiện (ON)"
        }

        return SalaryAdvanceWorkerEligibilityView(
            isEligible = true,
            statusLabel = statusLabel,
            reasonCodes = emptyList(),
            reasonLabels = emptyList(),
            blockingMessage = null,
            portraitStatusLabel = portraitStatusLabel,
            hasPortrait = worker.hasPortrait,
            offLeaveDate = worker.offLeaveDate,
            offDaysSinceLeave = worker.offDaysSinceLeave,
            isRecentOffEligible = worker.isRecentOffEligible,
            badgeTone = if (isRecentOffWorker) "warning" else "success"
        )
    }

    fun formatBorrowedIdBadge(
        isBorrowedId: Boolean,
        holderName: String?,
        cccdMasked: String?
    ): String? {
        if (!isBorrowedId) return null
        val safeHolder = holderName?.trim().orEmpty().ifBlank { "Chủ CCCD" }
        val safeMasked = cccdMasked?.trim().orEmpty()
        return if (safeMasked.isNotEmpty()) {
            "Mượn CCCD: $safeHolder ($safeMasked)"
        } else {
            "Mượn CCCD: $safeHolder"
        }
    }

    fun formatBorrowedIdBadge(worker: SalaryAdvanceWorkerOption): String? =
        formatBorrowedIdBadge(
            isBorrowedId = worker.isBorrowedId,
            holderName = worker.borrowedHolderFullName,
            cccdMasked = worker.borrowedHolderCccdMasked
        )

    fun formatBorrowedIdBadge(request: SalaryAdvanceRequestSummary): String? =
        formatBorrowedIdBadge(
            isBorrowedId = request.isBorrowedId,
            holderName = request.borrowedHolderFullName,
            cccdMasked = request.borrowedHolderCccdMasked
        )

    fun formatBorrowedIdReminder(
        isBorrowedId: Boolean,
        holderName: String?,
        cccdMasked: String?
    ): String? {
        val badge = formatBorrowedIdBadge(isBorrowedId, holderName, cccdMasked) ?: return null
        return "$badge — cho phép CK qua STK người thân/chủ CCCD; QLDA cần tải kèm ảnh chứng minh mối quan hệ (tối đa $EVIDENCE_MAX_PHOTOS_PER_BATCH ảnh)"
    }

    fun formatBorrowedIdReminder(worker: SalaryAdvanceWorkerOption): String? =
        formatBorrowedIdReminder(
            isBorrowedId = worker.isBorrowedId,
            holderName = worker.borrowedHolderFullName,
            cccdMasked = worker.borrowedHolderCccdMasked
        )

    fun formatBorrowedIdReminder(request: SalaryAdvanceRequestSummary): String? =
        formatBorrowedIdReminder(
            isBorrowedId = request.isBorrowedId,
            holderName = request.borrowedHolderFullName,
            cccdMasked = request.borrowedHolderCccdMasked
        )

    /**
     * Uses backend-returned `bankTransferEligible`, `bankIneligibleReason`, and `bankAccount`
     * snapshot directly without performing client-side account-holder name verification.
     */
    fun describeWorkerBankTransferEligibility(
        worker: SalaryAdvanceWorkerOption
    ): SalaryAdvanceWorkerBankTransferView {
        val acct = worker.bankAccount
        val institutionName = acct?.institutionName?.trim()?.takeIf { it.isNotEmpty() }
        val accountNumber = acct?.accountNumber?.trim()?.takeIf { it.isNotEmpty() }
        val accountNumberMasked = acct?.accountNumberMasked?.trim()?.takeIf { it.isNotEmpty() }
            ?: accountNumber
        val accountHolderName = acct?.accountHolderName?.trim()?.takeIf { it.isNotEmpty() }
        val bankId = acct?.bankId?.trim()?.takeIf { it.isNotEmpty() }
        val hasBankAccount = acct?.hasBankAccount ?: (accountNumber != null && accountHolderName != null)
        val isQrOnly = acct?.isQrOnly ?: false
        val isSelfOwned = acct?.isSelfOwned ?: !worker.isBorrowedId

        if (worker.bankTransferEligible) {
            val effectiveSelfOwned = acct?.isSelfOwned ?: !worker.isBorrowedId
            val isBorrowedNonSelf = worker.isBorrowedId && !effectiveSelfOwned
            val statusLabel = when {
                isQrOnly -> "Hợp lệ (Chuyển khoản qua ảnh mã QR)"
                isBorrowedNonSelf -> "Hợp lệ (Mượn CCCD · STK người thân/chủ CCCD)"
                else -> "Tài khoản chính chủ hợp lệ"
            }
            return SalaryAdvanceWorkerBankTransferView(
                canUseBankTransfer = true,
                hasBankAccount = hasBankAccount,
                isSelfOwned = effectiveSelfOwned,
                statusLabel = statusLabel,
                reasonCode = null,
                blockingMessage = null,
                bankId = bankId,
                institutionName = institutionName,
                accountNumberDisplay = accountNumberMasked ?: accountNumber,
                accountHolderName = accountHolderName,
                isQrOnly = isQrOnly
            )
        }

        val reasonCode = when {
            worker.bankIneligibleReason == "BANK_ACCOUNT_NOT_SELF_OWNED" -> "BANK_ACCOUNT_NOT_SELF_OWNED"
            worker.bankIneligibleReason == "BANK_ACCOUNT_MISSING" -> "BANK_ACCOUNT_MISSING"
            hasBankAccount && !isSelfOwned && !worker.isBorrowedId -> "BANK_ACCOUNT_NOT_SELF_OWNED"
            else -> "BANK_ACCOUNT_MISSING"
        }

        return SalaryAdvanceWorkerBankTransferView(
            canUseBankTransfer = false,
            hasBankAccount = hasBankAccount,
            isSelfOwned = isSelfOwned,
            statusLabel = if (reasonCode == "BANK_ACCOUNT_NOT_SELF_OWNED") {
                "Tài khoản không chính chủ"
            } else {
                "Thiếu STK hoặc mã QR"
            },
            reasonCode = reasonCode,
            blockingMessage = "${getBankIneligibleReasonLabel(reasonCode)}.",
            bankId = bankId,
            institutionName = institutionName,
            accountNumberDisplay = accountNumberMasked ?: accountNumber,
            accountHolderName = accountHolderName,
            isQrOnly = isQrOnly
        )
    }

    fun normalizePositiveVndInput(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (!Regex("^[0-9.,\\s_]+$").matches(trimmed)) return null
        val digitsOnly = trimmed.replace(Regex("[.,\\s_]"), "")
        if (!Regex("^[1-9][0-9]{0,18}$").matches(digitsOnly)) return null
        val parsed = runCatching { BigInteger(digitsOnly) }.getOrNull() ?: return null
        if (parsed < BigInteger.ONE || parsed > MAX_PG_BIGINT) return null
        return digitsOnly
    }

    fun formatVndAmount(amountRaw: String?): String {
        val trimmed = amountRaw?.trim().orEmpty()
        if (trimmed.isEmpty()) return "0 đ"
        val digits = if (trimmed.all { it.isDigit() }) trimmed else normalizePositiveVndInput(trimmed)
        if (digits.isNullOrEmpty()) return "0 đ"
        val parsed = runCatching { BigInteger(digits) }.getOrNull() ?: return "0 đ"
        if (parsed <= BigInteger.ZERO) return "0 đ"
        val nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        return "${nf.format(parsed)} đ"
    }

    fun formatWorkDateVi(isoDate: String?, fallbackLabel: String = "Chưa cập nhật"): String {
        val trimmed = isoDate?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallbackLabel
        val match = ISO_DATE_PATTERN.matchEntire(trimmed) ?: return fallbackLabel
        val year = match.groupValues[1].toIntOrNull() ?: return fallbackLabel
        val month = match.groupValues[2].toIntOrNull() ?: return fallbackLabel
        val day = match.groupValues[3].toIntOrNull() ?: return fallbackLabel
        if (!isValidCalendarDate(year, month, day)) return fallbackLabel
        return "${match.groupValues[3]}/${match.groupValues[2]}/${match.groupValues[1]}"
    }

    fun formatDateTimeVi(isoTimestamp: String?): String {
        val trimmed = isoTimestamp?.trim().orEmpty()
        if (trimmed.isEmpty()) return "—"
        val normalized = trimmed
            .replaceFirst(Regex("^(\\d{4}-\\d{2}-\\d{2})\\s+(\\d{2}:)"), "$1T$2")
            .replace(Regex("([+-]\\d{2})$"), "$1:00")
        val epochMs = runCatching { AttendanceTimeContract.parseIsoInstantToEpochMillis(normalized) }.getOrNull()
            ?: return trimmed
        val outFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply {
            timeZone = VIETNAM_TIMEZONE
        }
        return outFmt.format(Date(epochMs))
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().ifEmpty { null }
    }

    private fun sanitizeNonUuidLabel(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || UUID_PATTERN.matches(trimmed)) return null
        return trimmed
    }

    fun resolveActorDisplayName(raw: String?, fallbackLabel: String = "Chưa cập nhật tên"): String {
        return sanitizeNonUuidLabel(raw) ?: fallbackLabel
    }

    fun formatWorkerRecruiterLabel(
        worker: SalaryAdvanceWorkerOption,
        fallbackLabel: String = "Chưa cập nhật"
    ): String = formatWorkerRecruiterLabel(
        recruiterDisplayName = worker.recruiterDisplayName,
        recruiterCode = worker.recruiterCode,
        providerType = worker.providerType,
        fallbackLabel = fallbackLabel
    )

    fun formatWorkerRecruiterLabel(
        recruiterDisplayName: String?,
        recruiterCode: String?,
        providerType: String?,
        fallbackLabel: String = "Chưa cập nhật"
    ): String {
        val safeName = sanitizeNonUuidLabel(recruiterDisplayName)
        val safeCode = sanitizeNonUuidLabel(recruiterCode)
        val isVendor = providerType.equals("vendor", ignoreCase = true)
        var base = safeName ?: safeCode
        if (base == null) {
            return if (isVendor) "Vendor (Chưa cập nhật tên)" else fallbackLabel
        }
        if (
            safeName != null &&
            safeCode != null &&
            !safeName.equals(safeCode, ignoreCase = true) &&
            !safeName.contains(safeCode, ignoreCase = true)
        ) {
            base = "$safeName ($safeCode)"
        }
        return if (isVendor && !base.contains("vendor", ignoreCase = true)) {
            "$base · Vendor"
        } else {
            base
        }
    }

    fun normalizeIsoDateInput(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        ISO_DATE_PATTERN.matchEntire(trimmed)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            if (isValidCalendarDate(y, mo, d)) {
                return trimmed
            }
            return null
        }
        UI_DATE_PATTERN.matchEntire(trimmed)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val y = m.groupValues[3].toIntOrNull() ?: return null
            if (isValidCalendarDate(y, mo, d)) {
                return "${m.groupValues[3]}-${m.groupValues[2]}-${m.groupValues[1]}"
            }
            return null
        }
        return null
    }

    fun normalizeIsoMonthInput(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (ISO_MONTH_PATTERN.matches(trimmed)) return trimmed
        UI_MONTH_PATTERN.matchEntire(trimmed)?.let { m ->
            return "${m.groupValues[2]}-${m.groupValues[1]}"
        }
        return null
    }

    fun paymentMethodLabel(method: String?): String {
        return if (method.equals("BANK_TRANSFER", ignoreCase = true)) {
            "Chuyển khoản"
        } else {
            "Tiền mặt"
        }
    }

    fun requestStateShortLabel(state: String?): String {
        return when (state?.uppercase(Locale.ROOT)) {
            "OPEN" -> "Đang mở"
            "NEEDS_INFO" -> "Cần bổ sung"
            "APPROVED" -> "Đã chấp thuận"
            "REJECTED" -> "Đã từ chối"
            "WITHDRAWN" -> "Đã rút"
            "HANDLED_EXTERNALLY" -> "Xử lý ngoài BI"
            else -> state.orEmpty()
        }
    }

    fun evidenceReviewStateShortLabel(state: String?): String {
        return when (state?.uppercase(Locale.ROOT)) {
            "NOT_UPLOADED" -> "Chưa có ảnh"
            "PENDING_REVIEW" -> "Chờ đối chiếu"
            "REVIEWED" -> "Đã đối chiếu"
            "RETAKE_REQUIRED" -> "Cần gửi lại ảnh"
            else -> state.orEmpty()
        }
    }

    fun qldaSimpleEvidenceStatusLabel(state: String?): String {
        return when (state?.uppercase(Locale.ROOT)) {
            "PENDING_REVIEW" -> "Chờ Kế toán xác nhận"
            "REVIEWED" -> "Đã đối chiếu"
            "RETAKE_REQUIRED" -> "Cần chụp lại"
            else -> "Chưa gửi ảnh"
        }
    }

    fun isPureQldaViewer(
        context: SalaryAdvanceActorContext?,
        request: SalaryAdvanceRequestSummary? = null
    ): Boolean {
        if (context == null) return false
        val isPm = context.isProjectManager && (
            request == null ||
                request.createdByUserId.equals(context.appUserId, ignoreCase = true) ||
                context.activeManagedProjects.any { it.projectId == request.projectId }
            )
        return isPm &&
            !context.isDisbursingAccountant &&
            !context.isProjectAccountant &&
            !context.isSupervisoryViewer &&
            !context.isFullAdmin &&
            !context.isBod
    }

    fun canUploadQuickDetailPortrait(
        context: SalaryAdvanceActorContext?,
        request: SalaryAdvanceRequestSummary?
    ): Boolean {
        if (context == null || request == null) return false
        val isCurrentRequestPm = context.isProjectManager && (
            request.createdByUserId.equals(context.appUserId, ignoreCase = true) ||
                context.activeManagedProjects.any { it.projectId == request.projectId }
            )
        return isCurrentRequestPm || context.isSupervisoryViewer
    }

    fun validateQuickWorkerPortraitFile(
        mimeType: String?,
        sizeBytes: Long
    ): String? {
        val cleanMime = mimeType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (cleanMime !in EVIDENCE_MIME_TYPES) {
            return "Ảnh chân dung NLĐ chỉ chấp nhận định dạng JPEG hoặc PNG."
        }
        if (sizeBytes < 1L || sizeBytes > EVIDENCE_MAX_BYTES) {
            return "Ảnh chân dung NLĐ phải lớn hơn 0 và không vượt quá 10 MB."
        }
        return null
    }

    fun hasSalaryAdvanceDisbursementBill(request: SalaryAdvanceRequestSummary): Boolean {
        return request.disbursementBatch?.hasBill == true || request.currentEvidence != null
    }

    fun isSalaryAdvanceRequestMissingBill(request: SalaryAdvanceRequestSummary): Boolean {
        return !request.disbursedAt.isNullOrBlank() && !hasSalaryAdvanceDisbursementBill(request)
    }

    fun resolveSalaryAdvanceQueueRoleMode(
        activeQueue: String?,
        isDisbursingAccountant: Boolean,
        isProjectAccountant: Boolean
    ): SalaryAdvanceQueueRoleMode {
        return when (activeQueue?.trim()?.uppercase(Locale.ROOT)) {
            "PM" -> SalaryAdvanceQueueRoleMode.PM
            "SUPERVISORY" -> SalaryAdvanceQueueRoleMode.SUPERVISORY
            else -> when {
                isDisbursingAccountant && !isProjectAccountant -> SalaryAdvanceQueueRoleMode.DISBURSING_ONLY
                isDisbursingAccountant && isProjectAccountant -> SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING
                else -> SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT
            }
        }
    }

    fun getSalaryAdvanceCompletionFilterCopy(
        roleMode: SalaryAdvanceQueueRoleMode
    ): SalaryAdvanceCompletionFilterCopy {
        return when (roleMode) {
            SalaryAdvanceQueueRoleMode.DISBURSING_ONLY -> SalaryAdvanceCompletionFilterCopy(
                pendingLabel = "Chờ chi tiền & up bill",
                completedLabel = "Đã chi xong",
                allLabel = "Tất cả",
                pendingHint = "Tự ẩn đơn đã chi tiền và đã có bill"
            )
            SalaryAdvanceQueueRoleMode.PM -> SalaryAdvanceCompletionFilterCopy(
                pendingLabel = "Đang xử lý & chờ đối soát",
                completedLabel = "Đã xong",
                allLabel = "Tất cả",
                pendingHint = "Giữ hiện đơn chờ duyệt, chờ chi, chờ up ảnh hoặc chờ đối soát"
            )
            SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT,
            SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT_AND_DISBURSING -> SalaryAdvanceCompletionFilterCopy(
                pendingLabel = "Chờ xử lý & đối soát",
                completedLabel = "Đã xong",
                allLabel = "Tất cả",
                pendingHint = "Giữ hiện đơn chờ duyệt và đơn còn chờ đối soát chứng từ"
            )
            SalaryAdvanceQueueRoleMode.SUPERVISORY -> SalaryAdvanceCompletionFilterCopy(
                pendingLabel = "Đang xử lý",
                completedLabel = "Đã xong",
                allLabel = "Tất cả",
                pendingHint = "Hiển thị các phiếu đang trong quy trình duyệt / chi / đối soát"
            )
        }
    }

    fun isSalaryAdvanceRequestCompleted(
        request: SalaryAdvanceRequestSummary,
        roleMode: SalaryAdvanceQueueRoleMode
    ): Boolean {
        val reqState = request.requestState.trim().uppercase(Locale.ROOT)
        if (reqState == "REJECTED" || reqState == "WITHDRAWN" || reqState == "HANDLED_EXTERNALLY") {
            return true
        }
        if (reqState == "APPROVED") {
            val evState = request.evidenceReviewState.trim().uppercase(Locale.ROOT)
            if (roleMode == SalaryAdvanceQueueRoleMode.DISBURSING_ONLY) {
                if (!request.disbursedAt.isNullOrBlank()) {
                    return hasSalaryAdvanceDisbursementBill(request)
                }
                return evState == "REVIEWED"
            }
            if (roleMode == SalaryAdvanceQueueRoleMode.PM || roleMode == SalaryAdvanceQueueRoleMode.PROJECT_ACCOUNTANT) {
                return evState == "REVIEWED"
            }
            if (isSalaryAdvanceRequestMissingBill(request)) {
                return false
            }
            return evState == "REVIEWED"
        }
        return false
    }

    fun shouldAutoHideCompletedRequests(
        completionFilter: SalaryAdvanceCompletionFilter,
        requestStateFilter: String,
        evidenceStateFilter: String,
        appliedSearch: String
    ): Boolean {
        if (completionFilter != SalaryAdvanceCompletionFilter.PENDING) return false
        if (
            !requestStateFilter.equals("ALL", ignoreCase = true) ||
            !evidenceStateFilter.equals("ALL", ignoreCase = true) ||
            appliedSearch.trim().isNotEmpty()
        ) {
            return false
        }
        return true
    }

    fun filterSalaryAdvanceRequestsByCompletion(
        requests: List<SalaryAdvanceRequestSummary>,
        completionFilter: SalaryAdvanceCompletionFilter,
        roleMode: SalaryAdvanceQueueRoleMode,
        requestStateFilter: String,
        evidenceStateFilter: String,
        appliedSearch: String
    ): SalaryAdvanceCompletionFilterResult {
        var pendingCount = 0
        var completedCount = 0
        for (item in requests) {
            if (isSalaryAdvanceRequestCompleted(item, roleMode)) {
                completedCount++
            } else {
                pendingCount++
            }
        }
        val autoHiding = shouldAutoHideCompletedRequests(
            completionFilter = completionFilter,
            requestStateFilter = requestStateFilter,
            evidenceStateFilter = evidenceStateFilter,
            appliedSearch = appliedSearch
        )
        val visible = when {
            completionFilter == SalaryAdvanceCompletionFilter.COMPLETED ->
                requests.filter { isSalaryAdvanceRequestCompleted(it, roleMode) }
            autoHiding ->
                requests.filterNot { isSalaryAdvanceRequestCompleted(it, roleMode) }
            else -> requests
        }
        return SalaryAdvanceCompletionFilterResult(
            pendingCount = pendingCount,
            completedCount = completedCount,
            autoHidingCompleted = autoHiding,
            visibleRequests = visible
        )
    }

    fun validateCreateDraft(
        projectId: String,
        hasActiveAccountant: Boolean?,
        workerEntryId: String,
        selectedWorker: SalaryAdvanceWorkerOption?,
        paymentMethod: String,
        requestedAmountRaw: String,
        initialContent: String,
        workerSearchText: String = ""
    ): CreateSalaryAdvanceValidationResult {
        val fieldErrors = linkedMapOf<String, String>()
        val cleanProjectId = projectId.trim()
        if (cleanProjectId.isEmpty()) {
            fieldErrors["projectId"] = "Vui lòng chọn dự án."
        } else if (hasActiveAccountant == false) {
            fieldErrors["projectId"] =
                "Dự án này chưa được gán Kế toán dự án đang hoạt động. Vui lòng liên hệ Admin cấu hình trước khi tạo yêu cầu."
        }

        val cleanWorkerId = workerEntryId.trim()
        if (cleanWorkerId.isEmpty()) {
            fieldErrors["workerEntryId"] = if (workerSearchText.trim().isNotEmpty()) {
                "Vui lòng chọn một người lao động đủ điều kiện từ danh sách gợi ý bên dưới."
            } else {
                "Vui lòng chọn người lao động thuộc dự án."
            }
        } else if (selectedWorker != null) {
            val eligibility = describeWorkerEligibility(selectedWorker)
            if (!eligibility.isEligible) {
                fieldErrors["workerEntryId"] =
                    eligibility.blockingMessage ?: "Người lao động không đủ điều kiện ứng lương."
            }
        }

        val cleanMethod = paymentMethod.trim().uppercase(Locale.ROOT)
        if (cleanMethod !in PAYMENT_METHODS) {
            fieldErrors["paymentMethod"] =
                "Vui lòng chọn phương thức nhận tiền (Tiền mặt hoặc Chuyển khoản)."
        } else if (cleanMethod == "BANK_TRANSFER" && selectedWorker != null) {
            val bankEligibility = describeWorkerBankTransferEligibility(selectedWorker)
            if (!bankEligibility.canUseBankTransfer) {
                fieldErrors["paymentMethod"] =
                    bankEligibility.blockingMessage
                        ?: "Người lao động chưa có tài khoản ngân hàng chính chủ hợp lệ để nhận chuyển khoản."
            }
        }

        val normalizedAmount = normalizePositiveVndInput(requestedAmountRaw)
        if (normalizedAmount == null) {
            fieldErrors["requestedAmountRaw"] = "Số tiền ứng phải là số nguyên dương (VNĐ)."
        }

        val cleanContent = initialContent.trim()
        if (cleanContent.length > 2000) {
            fieldErrors["initialContent"] =
                "Nội dung đề nghị ứng lương không được vượt quá 2.000 ký tự."
        }

        if (fieldErrors.isNotEmpty() || normalizedAmount == null) {
            val firstError = fieldErrors.values.firstOrNull()
                ?: "Dữ liệu tạo yêu cầu ứng lương chưa hợp lệ."
            return CreateSalaryAdvanceValidationResult.Invalid(
                message = firstError,
                fieldErrors = fieldErrors
            )
        }

        return CreateSalaryAdvanceValidationResult.Valid(
            payload = CreateSalaryAdvancePayload(
                projectId = cleanProjectId,
                workerEntryId = cleanWorkerId,
                requestedAmountVnd = normalizedAmount,
                paymentMethod = cleanMethod,
                initialContent = cleanContent
            )
        )
    }

    fun buildProjectWorkersPath(
        projectId: String,
        search: String? = null,
        cursor: String? = null,
        pageSize: Int = 30
    ): String {
        val base = "https://placeholder.local/api/salary-advance/projects".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(projectId.trim())
            .addPathSegment("workers")
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        val cleanSearch = search?.trim().orEmpty()
        if (cleanSearch.isNotEmpty()) {
            base.addQueryParameter("search", cleanSearch.take(120))
        }
        val cleanCursor = cursor?.trim().orEmpty()
        if (cleanCursor.isNotEmpty()) {
            base.addQueryParameter("cursor", cleanCursor)
        }
        val built = base.build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildProjectWorkerHistoryPath(
        projectId: String,
        workerEntryId: String,
        periodMode: String,
        month: String? = null,
        fromDate: String? = null,
        toDate: String? = null,
        cursor: String? = null,
        pageSize: Int = 20
    ): String {
        val cleanMode = periodMode.trim().uppercase(Locale.ROOT).ifEmpty { "THIS_MONTH" }
        val base = "https://placeholder.local/api/salary-advance/projects".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(projectId.trim())
            .addPathSegment("workers")
            .addPathSegment(workerEntryId.trim())
            .addPathSegment("worker-history")
            .addQueryParameter("period_mode", cleanMode)
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())

        if (cleanMode == "MONTH" && !month.isNullOrBlank()) {
            base.addQueryParameter("month", month.trim())
        }
        if (cleanMode == "CUSTOM_RANGE") {
            if (!fromDate.isNullOrBlank()) {
                base.addQueryParameter("from_date", fromDate.trim())
            }
            if (!toDate.isNullOrBlank()) {
                base.addQueryParameter("to_date", toDate.trim())
            }
        }
        if (!cursor.isNullOrBlank()) {
            base.addQueryParameter("cursor", cursor.trim())
        }
        val built = base.build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun parseActorContext(data: JSONObject): SalaryAdvanceActorContext {
        val managedArr = data.optJSONArray("managed_projects") ?: JSONArray()
        val managedProjects = buildList {
            for (i in 0 until managedArr.length()) {
                val obj = managedArr.optJSONObject(i) ?: continue
                val projectId = obj.optString("project_id").trim()
                val displayName = obj.optString("display_name").trim()
                if (projectId.isEmpty() || displayName.isEmpty()) continue
                add(
                    SalaryAdvanceManagedProjectOption(
                        projectId = projectId,
                        displayName = displayName,
                        active = obj.optBoolean("active", false),
                        hasActiveAccountant = obj.optBoolean("has_active_accountant", false),
                        accountantUserId = obj.optNullableString("accountant_user_id"),
                        accountantDisplayName = obj.optNullableString("accountant_display_name")
                    )
                )
            }
        }

        val creatorsArr = data.optJSONArray("request_creators") ?: JSONArray()
        val requestCreators = buildList {
            for (i in 0 until creatorsArr.length()) {
                val obj = creatorsArr.optJSONObject(i) ?: continue
                val userId = obj.optString("user_id").trim()
                if (userId.isEmpty()) continue
                val displayName = obj.optNullableString("display_name") ?: userId
                add(
                    SalaryAdvanceRequestCreatorOption(
                        userId = userId,
                        displayName = displayName
                    )
                )
            }
        }

        fun parseSimpleProjects(arrayKey: String): List<SalaryAdvanceProjectOption> {
            val arr = data.optJSONArray(arrayKey) ?: JSONArray()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val projectId = obj.optString("project_id").trim()
                    val displayName = obj.optString("display_name").trim()
                    if (projectId.isEmpty() || displayName.isEmpty()) continue
                    add(
                        SalaryAdvanceProjectOption(
                            projectId = projectId,
                            displayName = displayName,
                            active = obj.optBoolean("active", true)
                        )
                    )
                }
            }
        }

        val badgeObj = data.optJSONObject("badge_counts")
        val badgeCounts = SalaryAdvanceBadgeCounts(
            pm = badgeObj?.optInt("pm", 0)?.coerceAtLeast(0) ?: 0,
            accountant = badgeObj?.optInt("accountant", 0)?.coerceAtLeast(0) ?: 0,
            supervisory = badgeObj?.optInt("supervisory", 0)?.coerceAtLeast(0) ?: 0
        )

        return SalaryAdvanceActorContext(
            appUserId = data.optString("app_user_id").trim(),
            displayName = data.optString("display_name").trim(),
            isProjectManager = data.optBoolean("is_project_manager", false),
            isProjectAccountant = data.optBoolean("is_project_accountant", false),
            isSupervisoryViewer = data.optBoolean("is_supervisory_viewer", false),
            isFullAdmin = data.optBoolean("is_full_admin", false),
            isBod = data.optBoolean("is_bod", false),
            managedProjects = managedProjects,
            authorizationDate = data.optString("authorization_date").trim(),
            requestCreators = requestCreators,
            accountantProjects = parseSimpleProjects("accountant_projects"),
            supervisoryProjects = parseSimpleProjects("supervisory_projects"),
            badgeCounts = badgeCounts,
            isDisbursingAccountant = data.optBoolean("is_disbursing_accountant", false)
        )
    }

    fun parseWorker30dSummary(obj: JSONObject?): SalaryAdvanceWorker30dSummary? {
        if (obj == null) return null
        val windowDays = obj.optInt("window_days", 0)
        val fromDate = obj.optString("window_from_date").trim()
        val toDate = obj.optString("window_to_date").trim()
        val totalCount = obj.optInt("total_count", -1)
        val totalAmount = obj.optString("total_amount_vnd").trim()
        if (
            windowDays <= 0 ||
            !ISO_DATE_PATTERN.matches(fromDate) ||
            !ISO_DATE_PATTERN.matches(toDate) ||
            totalCount < 0 ||
            !totalAmount.all { it.isDigit() } ||
            totalAmount.isEmpty()
        ) {
            return null
        }
        val rawRule = obj.optString("qualifying_rule").trim()
        val normalizedRule = if (rawRule == "APPROVED_AND_EVIDENCE_REVIEWED") {
            "APPROVED_AND_EVIDENCE_REVIEWED"
        } else {
            "APPROVED"
        }
        return SalaryAdvanceWorker30dSummary(
            windowDays = windowDays,
            windowFromDate = fromDate,
            windowToDate = toDate,
            timezone = obj.optString("timezone").trim().ifEmpty { "Asia/Ho_Chi_Minh" },
            qualifyingRule = normalizedRule,
            totalCount = totalCount,
            totalAmountVnd = totalAmount
        )
    }

    fun parseWorkerListResponse(
        data: JSONObject,
        includeIneligibleOnSearch: Boolean = false
    ): SalaryAdvanceWorkerListResponse {
        val workersArr = data.optJSONArray("workers") ?: JSONArray()
        val workers = buildList {
            for (i in 0 until workersArr.length()) {
                val obj = workersArr.optJSONObject(i) ?: continue
                val workerEntryId = obj.optString("worker_entry_id").trim()
                val employeeCode = obj.optString("employee_code").trim()
                if (workerEntryId.isEmpty() || employeeCode.isEmpty()) continue

                val reasonsArr = obj.optJSONArray("ineligible_reasons") ?: JSONArray()
                val reasons = buildList {
                    for (j in 0 until reasonsArr.length()) {
                        val r = reasonsArr.optString(j).trim()
                        if (r.isNotEmpty()) add(r)
                    }
                }

                val bankObj = obj.optJSONObject("bank_account")
                val bankAccount = bankObj?.let {
                    SalaryAdvanceWorkerBankAccountInfo(
                        hasBankAccount = it.optBoolean("has_bank_account", false),
                        bankId = it.optNullableString("bank_id"),
                        institutionName = it.optNullableString("institution_name"),
                        accountNumber = it.optNullableString("account_number"),
                        accountNumberMasked = it.optNullableString("account_number_masked"),
                        accountHolderName = it.optNullableString("account_holder_name"),
                        isSelfOwned = it.optBoolean("is_self_owned", false),
                        isQrOnly = it.optBoolean("is_qr_only", false)
                    )
                }

                val hasExplicitBankEligible = obj.has("bank_transfer_eligible") && !obj.isNull("bank_transfer_eligible")
                val bankTransferEligible = if (hasExplicitBankEligible) {
                    obj.optBoolean("bank_transfer_eligible", false)
                } else {
                    bankAccount?.hasBankAccount == true && bankAccount.isSelfOwned
                }

                val eligObj = obj.optJSONObject("eligibility") ?: obj.optJSONObject("eligibility_summary")
                val offLeaveDate = obj.optNullableString("off_leave_date")
                    ?: eligObj?.optNullableString("off_leave_date")
                val offDaysSinceLeave = when {
                    obj.has("off_days_since_leave") && !obj.isNull("off_days_since_leave") ->
                        obj.optInt("off_days_since_leave", 0).coerceAtLeast(0)
                    eligObj != null && eligObj.has("off_days_since_leave") && !eligObj.isNull("off_days_since_leave") ->
                        eligObj.optInt("off_days_since_leave", 0).coerceAtLeast(0)
                    else -> null
                }
                val isRecentOffEligible = when {
                    obj.has("is_recent_off_eligible") && !obj.isNull("is_recent_off_eligible") ->
                        obj.optBoolean("is_recent_off_eligible", false)
                    eligObj != null && eligObj.has("is_recent_off_eligible") && !eligObj.isNull("is_recent_off_eligible") ->
                        eligObj.optBoolean("is_recent_off_eligible", false)
                    else -> false
                }

                add(
                    SalaryAdvanceWorkerOption(
                        workerEntryId = workerEntryId,
                        employeeCode = employeeCode,
                        displayName = obj.optNullableString("display_name").orEmpty(),
                        firstWorkDate = obj.optNullableString("first_work_date").orEmpty(),
                        providerType = obj.optNullableString("provider_type") ?: "hrp",
                        recruiterDisplayName = obj.optNullableString("recruiter_display_name"),
                        recruiterCode = obj.optNullableString("recruiter_code"),
                        hasPortrait = obj.optBoolean("has_portrait", false),
                        employmentStatus = obj.optNullableString("employment_status") ?: "ON",
                        activeOnProjectCount = obj.optInt("active_on_project_count", 1),
                        hasDuplicateCccd = obj.optBoolean("has_duplicate_cccd", false),
                        isEligible = obj.optBoolean("is_eligible", reasons.isEmpty()),
                        ineligibleReasons = reasons,
                        bankTransferEligible = bankTransferEligible,
                        bankIneligibleReason = obj.optNullableString("bank_ineligible_reason"),
                        bankAccount = bankAccount,
                        advance30dSummary = parseWorker30dSummary(obj.optJSONObject("advance_30d_summary")),
                        isBorrowedId = obj.optBoolean("is_borrowed_id", false),
                        borrowedHolderFullName = obj.optNullableString("borrowed_holder_full_name"),
                        borrowedHolderCccdMasked = obj.optNullableString("borrowed_holder_cccd_masked"),
                        workerCode = obj.optNullableString("worker_code"),
                        offLeaveDate = offLeaveDate,
                        offDaysSinceLeave = offDaysSinceLeave,
                        isRecentOffEligible = isRecentOffEligible
                    )
                )
            }
        }

        return SalaryAdvanceWorkerListResponse(
            projectId = data.optNullableString("project_id").orEmpty(),
            workers = filterSelectableProjectWorkers(
                workers = workers,
                includeIneligibleOnSearch = includeIneligibleOnSearch
            ),
            hasMore = data.optBoolean("has_more", false),
            nextCursor = data.optNullableString("next_cursor")
        )
    }

    fun parseWorkerHistoryResponse(data: JSONObject): SalaryAdvanceWorkerHistoryResponse {
        val itemsArr = data.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val requestId = obj.optString("request_id").trim()
                if (requestId.isEmpty()) continue
                add(
                    SalaryAdvanceWorkerHistoryItem(
                        requestId = requestId,
                        projectId = obj.optString("project_id").trim(),
                        projectDisplayName = obj.optString("project_display_name").trim(),
                        workerEntryId = obj.optString("worker_entry_id").trim(),
                        workerEmployeeCode = obj.optString("worker_employee_code").trim(),
                        workerDisplayName = obj.optString("worker_display_name").trim(),
                        requestedAmountVnd = obj.optString("requested_amount_vnd").trim(),
                        paymentMethod = obj.optNullableString("payment_method") ?: "CASH",
                        initialContent = obj.optNullableString("initial_content"),
                        requestState = obj.optNullableString("request_state").orEmpty(),
                        evidenceReviewState = obj.optNullableString("evidence_review_state").orEmpty(),
                        effectiveDate = obj.optNullableString("effective_date").orEmpty(),
                        effectiveAt = obj.optNullableString("effective_at").orEmpty(),
                        createdAt = obj.optNullableString("created_at").orEmpty(),
                        decidedAt = obj.optNullableString("decided_at"),
                        evidenceReviewedAt = obj.optNullableString("evidence_reviewed_at"),
                        createdByDisplayName = obj.optNullableString("created_by_display_name").orEmpty(),
                        decidedByDisplayName = obj.optNullableString("decided_by_display_name"),
                        evidenceReviewedByDisplayName = obj.optNullableString("evidence_reviewed_by_display_name"),
                        currentEvidenceVersion = if (obj.has("current_evidence_version") && !obj.isNull("current_evidence_version")) {
                            obj.optInt("current_evidence_version", 0).takeIf { it >= 1 }
                        } else null,
                        evidenceKind = obj.optNullableString("evidence_kind")
                    )
                )
            }
        }

        return SalaryAdvanceWorkerHistoryResponse(
            requestId = if (data.isNull("request_id")) null else data.optString("request_id").trim().ifEmpty { null },
            workerEntryId = data.optString("worker_entry_id").trim(),
            workerEmployeeCode = data.optString("worker_employee_code").trim(),
            workerDisplayName = data.optString("worker_display_name").trim(),
            periodMode = data.optString("period_mode", "THIS_MONTH").trim().ifEmpty { "THIS_MONTH" },
            month = if (data.isNull("month")) null else data.optString("month").trim().ifEmpty { null },
            fromDate = if (data.isNull("from_date")) null else data.optString("from_date").trim().ifEmpty { null },
            toDate = if (data.isNull("to_date")) null else data.optString("to_date").trim().ifEmpty { null },
            timezone = data.optString("timezone", "Asia/Ho_Chi_Minh").trim().ifEmpty { "Asia/Ho_Chi_Minh" },
            qualifyingRule = if (data.optString("qualifying_rule", "APPROVED").trim() == "APPROVED_AND_EVIDENCE_REVIEWED") {
                "APPROVED_AND_EVIDENCE_REVIEWED"
            } else {
                "APPROVED"
            },
            totalCount = data.optInt("total_count", 0).coerceAtLeast(0),
            totalAmountVnd = data.optString("total_amount_vnd", "0").trim().ifEmpty { "0" },
            items = items,
            hasMore = data.optBoolean("has_more", false),
            nextCursor = if (data.isNull("next_cursor")) null else data.optString("next_cursor").trim().ifEmpty { null }
        )
    }

    fun parseCreatedRequestResponse(data: JSONObject): SalaryAdvanceCreatedRequestSummary {
        val reqObj = data.optJSONObject("request") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        val requestId = reqObj.optString("request_id").trim()
        if (requestId.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
                message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
            )
        }
        return SalaryAdvanceCreatedRequestSummary(
            requestId = requestId,
            projectId = reqObj.optString("project_id").trim(),
            projectDisplayName = reqObj.optString("project_display_name").trim(),
            workerEntryId = reqObj.optString("worker_entry_id").trim(),
            workerEmployeeCode = reqObj.optString("worker_employee_code").trim(),
            workerDisplayName = reqObj.optString("worker_display_name").trim(),
            requestedAmountVnd = reqObj.optString("requested_amount_vnd").trim(),
            paymentMethod = reqObj.optString("payment_method", "CASH").trim().ifEmpty { "CASH" },
            initialContent = reqObj.optString("initial_content").trim(),
            requestState = reqObj.optString("request_state", "OPEN").trim(),
            evidenceReviewState = reqObj.optString("evidence_review_state", "NOT_UPLOADED").trim(),
            version = reqObj.optInt("version", 1),
            replayed = data.optBoolean("replayed", false)
        )
    }

    fun normalizeVietnameseForSearch(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return ""
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun matchesWorkerSearchQuery(
        worker: SalaryAdvanceWorkerOption,
        query: String?,
        eligibilityFilter: String = "ALL"
    ): Boolean {
        val cleanFilter = eligibilityFilter.trim().uppercase(Locale.ROOT)
        if (cleanFilter == "ELIGIBLE" || cleanFilter == "INELIGIBLE") {
            val isEligible = describeWorkerEligibility(worker).isEligible
            if (cleanFilter == "ELIGIBLE" && !isEligible) return false
            if (cleanFilter == "INELIGIBLE" && isEligible) return false
        }
        val normalizedQuery = normalizeVietnameseForSearch(query)
        if (normalizedQuery.isEmpty()) return true
        val tokens = normalizedQuery.split(" ").filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val searchable = buildString {
            append(normalizeVietnameseForSearch(worker.displayName))
            append(' ')
            append(normalizeVietnameseForSearch(worker.employeeCode))
            append(' ')
            append(normalizeVietnameseForSearch(worker.workerCode))
            append(' ')
            append(normalizeVietnameseForSearch(worker.recruiterDisplayName))
            append(' ')
            append(normalizeVietnameseForSearch(worker.recruiterCode))
            append(' ')
            append(normalizeVietnameseForSearch(worker.borrowedHolderFullName))
            append(' ')
            append(normalizeVietnameseForSearch(worker.borrowedHolderCccdMasked))
        }
        val borrowedMaskedDigits = worker.borrowedHolderCccdMasked?.filter { it.isDigit() }.orEmpty()
        return tokens.all { token ->
            if (searchable.contains(token)) {
                true
            } else {
                val tokenDigits = token.replace(Regex("[.-]"), "")
                tokenDigits.length in 4..12 &&
                    tokenDigits.all { it.isDigit() } &&
                    borrowedMaskedDigits.length >= 4 &&
                    borrowedMaskedDigits.endsWith(tokenDigits.takeLast(4))
            }
        }
    }

    fun eventTypeLabel(eventType: String?): String {
        return when (eventType?.trim()?.uppercase(Locale.ROOT)) {
            "REQUEST_CREATED" -> "QLDA tạo yêu cầu ứng lương"
            "MESSAGE_POSTED" -> "Gửi tin nhắn trao đổi"
            "INFO_REQUESTED" -> "Kế toán yêu cầu bổ sung thông tin"
            "INFO_PROVIDED" -> "QLDA đã bổ sung thông tin"
            "REQUEST_APPROVED" -> "Kế toán chấp thuận ứng lương"
            "REQUEST_REJECTED" -> "Kế toán từ chối yêu cầu"
            "REQUEST_WITHDRAWN" -> "QLDA đã rút yêu cầu"
            "HANDLED_EXTERNALLY_MARKED" -> "Đánh dấu xử lý ngoài hệ thống"
            "DISBURSEMENT_CONFIRMED" -> "Xác nhận đã chi tiền"
            "EVIDENCE_UPLOADED" -> "Tải lên ảnh chứng từ nhận tiền"
            "EVIDENCE_REVIEWED" -> "Kế toán xác nhận đã đối chiếu chứng từ"
            "EVIDENCE_RETAKE_REQUESTED" -> "Kế toán yêu cầu gửi lại ảnh chứng từ"
            else -> eventType.orEmpty()
        }
    }

    fun eventTypeTone(eventType: String?): String {
        return when (eventType?.trim()?.uppercase(Locale.ROOT)) {
            "DISBURSEMENT_CONFIRMED",
            "REQUEST_APPROVED",
            "EVIDENCE_REVIEWED" -> "success"
            "REQUEST_REJECTED",
            "REQUEST_WITHDRAWN",
            "EVIDENCE_RETAKE_REQUESTED" -> "error"
            "INFO_REQUESTED",
            "HANDLED_EXTERNALLY_MARKED" -> "warning"
            else -> "neutral"
        }
    }

    fun actorRoleLabel(role: String?): String {
        return when (role?.trim()?.uppercase(Locale.ROOT)) {
            "PROJECT_MANAGER" -> "Quản lý dự án (QLDA)"
            "PROJECT_ACCOUNTANT" -> "Kế toán dự án"
            else -> role.orEmpty()
        }
    }

    fun evaluateRequestAttention(item: SalaryAdvanceRequestSummary): SalaryAdvanceRequestAttentionView {
        val state = item.requestState.uppercase(Locale.ROOT)
        val evState = item.evidenceReviewState.uppercase(Locale.ROOT)
        val isCash = !item.paymentMethod.equals("BANK_TRANSFER", ignoreCase = true)
        val needsPmInfoResponse = state == "NEEDS_INFO"
        val needsPmEvidenceUpload =
            isCash &&
                state == "APPROVED" &&
                (evState == "NOT_UPLOADED" || evState == "RETAKE_REQUIRED")
        val needsPmAttention = needsPmInfoResponse || needsPmEvidenceUpload
        val pmAttentionReason = when {
            needsPmInfoResponse -> "Cần bổ sung thông tin theo yêu cầu của Kế toán"
            state == "APPROVED" && isCash && evState == "RETAKE_REQUIRED" ->
                "Cần chụp/tải lại ảnh NLĐ nhận tiền mặt"
            state == "APPROVED" && isCash && evState == "NOT_UPLOADED" ->
                "Đã duyệt — chờ QLDA tải ảnh NLĐ nhận tiền mặt"
            else -> null
        }
        return SalaryAdvanceRequestAttentionView(
            needsPmInfoResponse = needsPmInfoResponse,
            needsPmEvidenceUpload = needsPmEvidenceUpload,
            needsPmAttention = needsPmAttention,
            pmAttentionReason = pmAttentionReason
        )
    }

    fun formatFileSizeBytes(sizeBytes: Long?): String {
        if (sizeBytes == null || sizeBytes <= 0L) return "0 B"
        if (sizeBytes < 1024L) return "$sizeBytes B"
        if (sizeBytes < 1024L * 1024L) return String.format(Locale.US, "%.1f KB", sizeBytes / 1024.0)
        return String.format(Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildRequestListPath(
        queue: String = "PM",
        projectFilter: String = "ALL",
        requestStateFilter: String = "ALL",
        evidenceStateFilter: String = "ALL",
        createdByUserId: String? = null,
        search: String? = null,
        cursor: String? = null,
        pageSize: Int = 25,
        includeBadge: Boolean = true
    ): String {
        val base = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("queue", queue.trim().uppercase(Locale.ROOT).ifEmpty { "PM" })
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())

        val cleanProject = projectFilter.trim()
        if (cleanProject.isNotEmpty() && !cleanProject.equals("ALL", ignoreCase = true)) {
            base.addQueryParameter("project_id", cleanProject)
        }
        val cleanReqState = requestStateFilter.trim().uppercase(Locale.ROOT)
        if (cleanReqState.isNotEmpty() && cleanReqState != "ALL") {
            base.addQueryParameter("request_state", cleanReqState)
        }
        val cleanEvState = evidenceStateFilter.trim().uppercase(Locale.ROOT)
        if (cleanEvState.isNotEmpty() && cleanEvState != "ALL") {
            base.addQueryParameter("evidence_review_state", cleanEvState)
        }
        val cleanCreator = createdByUserId?.trim().orEmpty()
        if (cleanCreator.isNotEmpty() && !cleanCreator.equals("ALL", ignoreCase = true)) {
            base.addQueryParameter("created_by_user_id", cleanCreator)
        }
        val cleanSearch = search?.trim().orEmpty()
        if (cleanSearch.isNotEmpty()) {
            base.addQueryParameter("search", cleanSearch.take(120))
        }
        val cleanCursor = cursor?.trim().orEmpty()
        if (cleanCursor.isNotEmpty()) {
            base.addQueryParameter("cursor", cleanCursor)
        }
        if (includeBadge) {
            base.addQueryParameter("include_badge", "1")
        }
        val built = base.build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildRequestDetailPath(requestId: String): String {
        val built = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(requestId.trim())
            .build()
        return built.encodedPath
    }

    fun buildWorkerPortraitPreviewPath(requestId: String, expectedDocumentId: String): String {
        val built = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(requestId.trim())
            .addPathSegment("worker-portrait")
            .addQueryParameter("expected_document_id", expectedDocumentId.trim())
            .build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildWorkerBankQrPreviewPath(requestId: String, documentId: String): String {
        val built = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(requestId.trim())
            .addPathSegment("bank-qr")
            .addQueryParameter("doc", documentId.trim())
            .build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildEvidencePhotoPreviewPath(requestId: String, evidenceVersion: Int): String {
        val built = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(requestId.trim())
            .addPathSegment("evidence")
            .addPathSegment(evidenceVersion.toString())
            .addPathSegment("preview")
            .build()
        return built.encodedPath
    }

    fun buildDisbursementBatchBillPath(
        batchId: String,
        billId: String? = null,
        cacheBust: String? = null
    ): String {
        val builder = "https://placeholder.local/api/salary-advance/disbursement-batches".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(batchId.trim())
            .addPathSegment("bill")
        val cleanBillId = billId?.trim().orEmpty()
        if (cleanBillId.isNotEmpty()) {
            builder.addQueryParameter("bill_id", cleanBillId)
        }
        val cleanBust = cacheBust?.trim().orEmpty()
        if (cleanBust.isNotEmpty()) {
            builder.addQueryParameter("v", cleanBust)
        }
        val built = builder.build()
        return if (built.encodedQuery.isNullOrEmpty()) {
            built.encodedPath
        } else {
            "${built.encodedPath}?${built.encodedQuery}"
        }
    }

    /**
     * Extracts ONLY payment bills / cash vouchers uploaded by Disbursing Accountant / Admin / BoD
     * (`PROJECT_ACCOUNTANT` or `ADMIN_BOD` — Stage 1: KT -> QLDA), strictly excluding `PROJECT_MANAGER`
     * uploads even when `evidence_kind == "BANK_TRANSFER_RECEIPT"`.
     */
    fun extractSingleDisbursementAccountantBills(
        detail: SalaryAdvanceRequestDetail?
    ): List<SalaryAdvanceStageEvidenceItem> {
        if (detail == null) return emptyList()
        val requestId = detail.request.requestId
        return detail.events.mapNotNull { ev ->
            val ver = ev.evidenceVersion
            if (ev.eventType != "EVIDENCE_UPLOADED" || ver == null || ver < 1) return@mapNotNull null
            val role = ev.actorRole.trim().uppercase(Locale.ROOT)
            if (role != "PROJECT_ACCOUNTANT" && role != "ADMIN_BOD") return@mapNotNull null
            SalaryAdvanceStageEvidenceItem(
                evidenceVersion = ver,
                previewPath = buildEvidencePhotoPreviewPath(requestId, ver),
                uploadedByDisplayName = resolveActorDisplayName(ev.actorDisplayName),
                uploadedAt = ev.createdAt,
                captionNote = ev.messageText?.takeIf { it.isNotBlank() },
                evidenceKind = if (ev.evidenceKind.equals("BANK_TRANSFER_RECEIPT", ignoreCase = true)) {
                    "BANK_TRANSFER_RECEIPT"
                } else {
                    "CASH_HANDOVER_PHOTO"
                },
                actorRole = role
            )
        }.sortedByDescending { it.evidenceVersion }
    }

    /**
     * Extracts ONLY worker handover / payout evidence uploaded by QLDA (`PROJECT_MANAGER` —
     * Stage 2: QLDA -> NLĐ), strictly separated from Disbursing Accountant bills.
     * Ordered oldest-to-newest (`evidenceVersion` ascending) so UI labels them `"Ảnh #1"`, `"Ảnh #2"`, ...
     */
    fun extractQldaHandoverEvidenceItems(
        detail: SalaryAdvanceRequestDetail?
    ): List<SalaryAdvanceStageEvidenceItem> {
        if (detail == null) return emptyList()
        val requestId = detail.request.requestId
        return detail.events.mapNotNull { ev ->
            val ver = ev.evidenceVersion
            if (ev.eventType != "EVIDENCE_UPLOADED" || ver == null || ver < 1) return@mapNotNull null
            val role = ev.actorRole.trim().uppercase(Locale.ROOT)
            if (role != "PROJECT_MANAGER") return@mapNotNull null
            SalaryAdvanceStageEvidenceItem(
                evidenceVersion = ver,
                previewPath = buildEvidencePhotoPreviewPath(requestId, ver),
                uploadedByDisplayName = resolveActorDisplayName(ev.actorDisplayName),
                uploadedAt = ev.createdAt,
                captionNote = ev.messageText?.takeIf { it.isNotBlank() },
                evidenceKind = if (ev.evidenceKind.equals("BANK_TRANSFER_RECEIPT", ignoreCase = true)) {
                    "BANK_TRANSFER_RECEIPT"
                } else {
                    "CASH_HANDOVER_PHOTO"
                },
                actorRole = role
            )
        }.sortedBy { it.evidenceVersion }
    }

    fun parseDisbursementBatchBadge(obj: JSONObject?): SalaryAdvanceDisbursementBatchBadge? {
        if (obj == null) return null
        val batchId = obj.optNullableString("batch_id") ?: return null
        val billsArr = obj.optJSONArray("bills") ?: JSONArray()
        val bills = buildList {
            for (i in 0 until billsArr.length()) {
                val b = billsArr.optJSONObject(i) ?: continue
                val billId = b.optNullableString("bill_id") ?: continue
                add(
                    SalaryAdvanceDisbursementBatchBill(
                        billId = billId,
                        billMimeType = b.optNullableString("bill_mime_type") ?: "image/jpeg",
                        billSizeBytes = b.optLong("bill_size_bytes", 0L).coerceAtLeast(0L),
                        uploadedAt = b.optNullableString("uploaded_at").orEmpty(),
                        uploadedByUserId = b.optNullableString("uploaded_by_user_id").orEmpty(),
                        uploadedByDisplayName = b.optNullableString("uploaded_by_display_name").orEmpty()
                    )
                )
            }
        }
        val hasBill = obj.optBoolean("has_bill", false) || bills.isNotEmpty()
        val explicitBillCount = if (obj.has("bill_count") && !obj.isNull("bill_count")) {
            obj.optInt("bill_count", 0).coerceAtLeast(0)
        } else {
            if (bills.isNotEmpty()) bills.size else if (hasBill) 1 else 0
        }
        return SalaryAdvanceDisbursementBatchBadge(
            batchId = batchId,
            batchCode = obj.optNullableString("batch_code") ?: batchId,
            requestCount = obj.optInt("request_count", 1).coerceAtLeast(1),
            totalAmountVnd = obj.optNullableString("total_amount_vnd") ?: "0",
            recipientDisplayName = obj.optNullableString("recipient_display_name").orEmpty(),
            hasBill = hasBill,
            billCount = explicitBillCount,
            bills = bills,
            note = obj.optNullableString("note"),
            disbursedByUserId = obj.optNullableString("disbursed_by_user_id"),
            disbursedByDisplayName = obj.optNullableString("disbursed_by_display_name"),
            disbursedAt = obj.optNullableString("disbursed_at")
        )
    }

    fun buildRequestWorkerHistoryPath(
        requestId: String,
        periodMode: String,
        month: String? = null,
        fromDate: String? = null,
        toDate: String? = null,
        cursor: String? = null,
        pageSize: Int = 20
    ): String {
        val cleanMode = periodMode.trim().uppercase(Locale.ROOT).ifEmpty { "THIS_MONTH" }
        val base = "https://placeholder.local/api/salary-advance/requests".toHttpUrlOrNull()!!
            .newBuilder()
            .addPathSegment(requestId.trim())
            .addPathSegment("worker-history")
            .addQueryParameter("period_mode", cleanMode)
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())

        if (cleanMode == "MONTH" && !month.isNullOrBlank()) {
            base.addQueryParameter("month", month.trim())
        }
        if (cleanMode == "CUSTOM_RANGE") {
            if (!fromDate.isNullOrBlank()) {
                base.addQueryParameter("from_date", fromDate.trim())
            }
            if (!toDate.isNullOrBlank()) {
                base.addQueryParameter("to_date", toDate.trim())
            }
        }
        if (!cursor.isNullOrBlank()) {
            base.addQueryParameter("cursor", cursor.trim())
        }
        val built = base.build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun parseAllowedActions(obj: JSONObject?): SalaryAdvanceAllowedActions {
        if (obj == null) return SalaryAdvanceAllowedActions()
        return SalaryAdvanceAllowedActions(
            canPostMessage = obj.optBoolean("can_post_message", false),
            canProvideInfo = obj.optBoolean("can_provide_info", false),
            canWithdraw = obj.optBoolean("can_withdraw", false),
            canUploadEvidence = obj.optBoolean("can_upload_evidence", false),
            canRequestInfo = obj.optBoolean("can_request_info", false),
            canApprove = obj.optBoolean("can_approve", false),
            canReject = obj.optBoolean("can_reject", false),
            canMarkHandledExternally = obj.optBoolean("can_mark_handled_externally", false),
            canReviewEvidence = obj.optBoolean("can_review_evidence", false)
        )
    }

    fun parseRequestSummary(obj: JSONObject): SalaryAdvanceRequestSummary {
        val portraitObj = obj.optJSONObject("worker_portrait")
        val workerPortrait = portraitObj?.let { p ->
            val docId = p.optString("document_id").trim()
            if (docId.isEmpty()) null else SalaryAdvanceWorkerPortraitMeta(
                documentId = docId,
                version = p.optInt("version", 1),
                mimeType = p.optString("mime_type", "image/jpeg").trim(),
                sizeBytes = p.optLong("size_bytes", 0L),
                checksumSha256 = p.optString("checksum_sha256").trim()
            )
        }

        val bankQrObj = obj.optJSONObject("worker_bank_qr")
        val workerBankQr = bankQrObj?.let { qr ->
            val docId = qr.optString("document_id").trim()
            if (docId.isEmpty()) null else SalaryAdvanceWorkerBankQrMeta(
                documentId = docId,
                version = qr.optInt("version", 1).coerceAtLeast(1),
                mimeType = qr.optString("mime_type", "image/jpeg").trim().ifEmpty { "image/jpeg" },
                sizeBytes = qr.optLong("size_bytes", 0L).coerceAtLeast(0L)
            )
        }

        val currentEvObj = obj.optJSONObject("current_evidence")
        val currentEvidence = currentEvObj?.let { ev ->
            val version = ev.optInt("evidence_version", 0)
            if (version <= 0) null else SalaryAdvanceCurrentEvidenceMeta(
                evidenceVersion = version,
                evidenceKind = ev.optString("evidence_kind", "CASH_HANDOVER_PHOTO").trim().ifEmpty { "CASH_HANDOVER_PHOTO" },
                mimeType = ev.optString("mime_type", "image/jpeg").trim(),
                sizeBytes = ev.optLong("size_bytes", 0L),
                checksumSha256 = ev.optString("checksum_sha256").trim(),
                uploadedByUserId = ev.optString("uploaded_by_user_id").trim(),
                uploadedByDisplayName = ev.optString("uploaded_by_display_name").trim(),
                uploadedAt = ev.optString("uploaded_at").trim(),
                reviewedByUserId = if (ev.isNull("reviewed_by_user_id")) null else ev.optString("reviewed_by_user_id").trim().ifEmpty { null },
                reviewedByDisplayName = if (ev.isNull("reviewed_by_display_name")) null else ev.optString("reviewed_by_display_name").trim().ifEmpty { null },
                reviewedAt = if (ev.isNull("reviewed_at")) null else ev.optString("reviewed_at").trim().ifEmpty { null },
                reviewNote = if (ev.isNull("review_note")) null else ev.optString("review_note").trim().ifEmpty { null },
                reviewedWorkerPortraitDocumentId = if (ev.isNull("reviewed_worker_portrait_document_id")) null else ev.optString("reviewed_worker_portrait_document_id").trim().ifEmpty { null },
                reviewedWorkerPortraitVersion = if (ev.isNull("reviewed_worker_portrait_version")) null else ev.optInt("reviewed_worker_portrait_version", 0).takeIf { it > 0 }
            )
        }

        val snapObj = obj.optJSONObject("payment_destination_snapshot")
        val paymentDestinationSnapshot = snapObj?.let { s ->
            val inst = s.optNullableString("institution_name").orEmpty()
            val acct = s.optNullableString("account_number").orEmpty()
            val holder = s.optNullableString("account_holder_name").orEmpty()
            if (inst.isEmpty() && acct.isEmpty() && holder.isEmpty()) null else SalaryAdvancePaymentDestinationSnapshot(
                bankId = s.optNullableString("bank_id"),
                institutionName = inst,
                accountNumber = acct,
                accountNumberMasked = s.optNullableString("account_number_masked") ?: acct,
                accountHolderName = holder
            )
        }

        val acctObj = obj.optJSONObject("current_project_accountant")
        val currentProjectAccountant = acctObj?.let { a ->
            val userId = a.optNullableString("app_user_id").orEmpty()
            val name = a.optNullableString("display_name").orEmpty()
            if (userId.isEmpty() && name.isEmpty()) null else SalaryAdvanceProjectAccountantActor(
                appUserId = userId,
                displayName = name
            )
        }

        return SalaryAdvanceRequestSummary(
            requestId = obj.optString("request_id").trim(),
            projectId = obj.optString("project_id").trim(),
            projectDisplayName = obj.optString("project_display_name").trim(),
            workerEntryId = obj.optString("worker_entry_id").trim(),
            workerEmployeeCode = obj.optString("worker_employee_code").trim(),
            workerDisplayName = obj.optString("worker_display_name").trim(),
            workerFirstWorkDate = if (obj.isNull("worker_first_work_date")) null else obj.optString("worker_first_work_date").trim().ifEmpty { null },
            workerRecruiterDisplayName = if (obj.isNull("worker_recruiter_display_name")) null else obj.optString("worker_recruiter_display_name").trim().ifEmpty { null },
            workerRecruiterCode = if (obj.isNull("worker_recruiter_code")) null else obj.optString("worker_recruiter_code").trim().ifEmpty { null },
            workerProviderType = if (obj.isNull("worker_provider_type")) null else obj.optString("worker_provider_type").trim().ifEmpty { null },
            workerPortrait = workerPortrait,
            requestedAmountVnd = obj.optString("requested_amount_vnd", "0").trim().ifEmpty { "0" },
            paymentMethod = obj.optString("payment_method", "CASH").trim().ifEmpty { "CASH" },
            paymentDestinationSnapshot = paymentDestinationSnapshot,
            initialContent = obj.optString("initial_content").trim(),
            requestState = obj.optString("request_state", "OPEN").trim().ifEmpty { "OPEN" },
            evidenceReviewState = obj.optString("evidence_review_state", "NOT_UPLOADED").trim().ifEmpty { "NOT_UPLOADED" },
            version = obj.optInt("version", 1).coerceAtLeast(1),
            createdByUserId = obj.optString("created_by_user_id").trim(),
            createdByDisplayName = obj.optString("created_by_display_name").trim(),
            decidedByUserId = if (obj.isNull("decided_by_user_id")) null else obj.optString("decided_by_user_id").trim().ifEmpty { null },
            decidedByDisplayName = if (obj.isNull("decided_by_display_name")) null else obj.optString("decided_by_display_name").trim().ifEmpty { null },
            decidedAt = if (obj.isNull("decided_at")) null else obj.optString("decided_at").trim().ifEmpty { null },
            decisionNote = if (obj.isNull("decision_note")) null else obj.optString("decision_note").trim().ifEmpty { null },
            handledExternallyByUserId = if (obj.isNull("handled_externally_by_user_id")) null else obj.optString("handled_externally_by_user_id").trim().ifEmpty { null },
            handledExternallyByDisplayName = if (obj.isNull("handled_externally_by_display_name")) null else obj.optString("handled_externally_by_display_name").trim().ifEmpty { null },
            handledExternallyAt = if (obj.isNull("handled_externally_at")) null else obj.optString("handled_externally_at").trim().ifEmpty { null },
            handledExternallyNote = if (obj.isNull("handled_externally_note")) null else obj.optString("handled_externally_note").trim().ifEmpty { null },
            withdrawnByUserId = if (obj.isNull("withdrawn_by_user_id")) null else obj.optString("withdrawn_by_user_id").trim().ifEmpty { null },
            withdrawnByDisplayName = if (obj.isNull("withdrawn_by_display_name")) null else obj.optString("withdrawn_by_display_name").trim().ifEmpty { null },
            withdrawnAt = if (obj.isNull("withdrawn_at")) null else obj.optString("withdrawn_at").trim().ifEmpty { null },
            withdrawnNote = if (obj.isNull("withdrawn_note")) null else obj.optString("withdrawn_note").trim().ifEmpty { null },
            currentEvidence = currentEvidence,
            currentProjectAccountant = currentProjectAccountant,
            allowedActions = parseAllowedActions(obj.optJSONObject("allowed_actions")),
            lastActivityAt = obj.optString("last_activity_at").trim(),
            createdAt = obj.optString("created_at").trim(),
            updatedAt = obj.optString("updated_at").trim(),
            isBorrowedId = obj.optBoolean("is_borrowed_id", false),
            borrowedHolderFullName = obj.optNullableString("borrowed_holder_full_name"),
            borrowedHolderCccdMasked = obj.optNullableString("borrowed_holder_cccd_masked"),
            workerBankQr = workerBankQr,
            canConfirmDisbursed = obj.optBoolean(
                "can_confirm_disbursed",
                obj.optJSONObject("allowed_actions")?.optBoolean("can_confirm_disbursed", false) ?: false
            ),
            disbursedByUserId = obj.optNullableString("disbursed_by_user_id"),
            disbursedByDisplayName = obj.optNullableString("disbursed_by_display_name"),
            disbursedAt = obj.optNullableString("disbursed_at"),
            disbursedNote = obj.optNullableString("disbursed_note"),
            disbursementBatch = parseDisbursementBatchBadge(obj.optJSONObject("disbursement_batch"))
        )
    }

    fun buildTransitionActionPayload(
        action: String,
        expectedVersion: Int,
        noteOrMessageText: String?,
        idempotencyKey: String
    ): JSONObject {
        val cleanAction = action.trim().uppercase(Locale.ROOT)
        val cleanKey = idempotencyKey.trim()
        val cleanNote = noteOrMessageText?.trim()?.takeIf { it.isNotEmpty() }
        return JSONObject().apply {
            put("action", cleanAction)
            put("expected_version", expectedVersion)
            if (cleanNote != null) {
                put("message_text", cleanNote)
            } else {
                put("message_text", JSONObject.NULL)
            }
            put("idempotency_key", cleanKey)
        }
    }

    fun buildReviewEvidencePayload(
        expectedVersion: Int,
        evidenceVersion: Int,
        evidenceKind: String,
        expectedWorkerPortraitDocumentId: String?,
        expectedWorkerPortraitVersion: Int?,
        decision: String,
        note: String?,
        idempotencyKey: String
    ): JSONObject {
        val cleanDecision = decision.trim().uppercase(Locale.ROOT)
        val cleanKind = evidenceKind.trim().uppercase(Locale.ROOT).ifEmpty { "CASH_HANDOVER_PHOTO" }
        val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
        val cleanKey = idempotencyKey.trim()
        val isBankReceipt = cleanKind == "BANK_TRANSFER_RECEIPT"
        val cleanPortraitDocId = expectedWorkerPortraitDocumentId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPortraitVersion = expectedWorkerPortraitVersion?.takeIf { it >= 1 }
        return JSONObject().apply {
            put("expected_version", expectedVersion)
            put("evidence_version", evidenceVersion)
            put("decision", cleanDecision)
            put("evidence_kind", cleanKind)
            if (isBankReceipt) {
                put("expected_worker_portrait_document_id", JSONObject.NULL)
                put("expected_worker_portrait_version", JSONObject.NULL)
            } else {
                put("expected_worker_portrait_document_id", cleanPortraitDocId ?: JSONObject.NULL)
                put("expected_worker_portrait_version", cleanPortraitVersion ?: JSONObject.NULL)
            }
            put("note", cleanNote ?: JSONObject.NULL)
            put("idempotency_key", cleanKey)
        }
    }

    fun parseRequestListResponse(data: JSONObject): SalaryAdvanceRequestListResponse {
        val requestsArr = data.optJSONArray("requests") ?: data.optJSONArray("items") ?: JSONArray()
        val requests = buildList {
            for (i in 0 until requestsArr.length()) {
                val obj = requestsArr.optJSONObject(i) ?: continue
                val parsed = parseRequestSummary(obj)
                if (parsed.requestId.isNotEmpty() && parsed.projectId.isNotEmpty() && parsed.workerEntryId.isNotEmpty()) {
                    add(parsed)
                }
            }
        }
        val badgeCount = if (data.has("badge_count") && !data.isNull("badge_count")) {
            data.optInt("badge_count", 0).coerceAtLeast(0)
        } else {
            null
        }
        return SalaryAdvanceRequestListResponse(
            requests = requests,
            hasMore = data.optBoolean("has_more", false),
            nextCursor = if (data.isNull("next_cursor")) null else data.optString("next_cursor").trim().ifEmpty { null },
            badgeCount = badgeCount,
            badgeCountCapped = data.optBoolean("badge_count_capped", false)
        )
    }

    fun parseRequestDetail(data: JSONObject): SalaryAdvanceRequestDetail {
        val reqObj = data.optJSONObject("request") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        val request = parseRequestSummary(reqObj)
        if (request.requestId.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
                message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
            )
        }

        val eventsArr = data.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (i in 0 until eventsArr.length()) {
                val obj = eventsArr.optJSONObject(i) ?: continue
                val eventId = obj.optString("event_id").trim()
                if (eventId.isEmpty()) continue
                add(
                    SalaryAdvanceEventItem(
                        eventId = eventId,
                        eventSeq = obj.optInt("event_seq", i + 1),
                        eventType = obj.optString("event_type").trim(),
                        actorUserId = obj.optString("actor_user_id").trim(),
                        actorDisplayName = obj.optString("actor_display_name").trim(),
                        actorRole = obj.optString("actor_role").trim(),
                        fromRequestState = if (obj.isNull("from_request_state")) null else obj.optString("from_request_state").trim().ifEmpty { null },
                        toRequestState = obj.optString("to_request_state").trim(),
                        fromEvidenceReviewState = if (obj.isNull("from_evidence_review_state")) null else obj.optString("from_evidence_review_state").trim().ifEmpty { null },
                        toEvidenceReviewState = obj.optString("to_evidence_review_state").trim(),
                        messageText = if (obj.isNull("message_text")) null else obj.optString("message_text").trim().ifEmpty { null },
                        evidenceVersion = if (obj.isNull("evidence_version")) null else obj.optInt("evidence_version", 0).takeIf { it > 0 },
                        evidenceKind = if (obj.isNull("evidence_kind")) null else obj.optString("evidence_kind").trim().ifEmpty { null },
                        evidenceMimeType = if (obj.isNull("evidence_mime_type")) null else obj.optString("evidence_mime_type").trim().ifEmpty { null },
                        evidenceSizeBytes = if (obj.isNull("evidence_size_bytes")) null else obj.optLong("evidence_size_bytes", 0L).takeIf { it > 0L },
                        evidenceChecksumSha256 = if (obj.isNull("evidence_checksum_sha256")) null else obj.optString("evidence_checksum_sha256").trim().ifEmpty { null },
                        reviewedWorkerPortraitDocumentId = if (obj.isNull("reviewed_worker_portrait_document_id")) null else obj.optString("reviewed_worker_portrait_document_id").trim().ifEmpty { null },
                        reviewedWorkerPortraitVersion = if (obj.isNull("reviewed_worker_portrait_version")) null else obj.optInt("reviewed_worker_portrait_version", 0).takeIf { it > 0 },
                        createdAt = obj.optString("created_at").trim()
                    )
                )
            }
        }.sortedBy { it.eventSeq }

        val versionsArr = data.optJSONArray("evidence_versions") ?: JSONArray()
        val evidenceVersions = buildList {
            for (i in 0 until versionsArr.length()) {
                val obj = versionsArr.optJSONObject(i) ?: continue
                val version = obj.optInt("evidence_version", 0)
                if (version <= 0) continue
                add(
                    SalaryAdvanceEvidenceVersionItem(
                        evidenceVersion = version,
                        evidenceKind = obj.optString("evidence_kind", "CASH_HANDOVER_PHOTO").trim().ifEmpty { "CASH_HANDOVER_PHOTO" },
                        eventId = obj.optString("event_id", "ev-$version").trim().ifEmpty { "ev-$version" },
                        mimeType = obj.optString("mime_type", "image/jpeg").trim(),
                        sizeBytes = obj.optLong("size_bytes", 0L),
                        checksumSha256 = obj.optString("checksum_sha256").trim(),
                        captionNote = if (obj.isNull("caption_note")) null else obj.optString("caption_note").trim().ifEmpty { null },
                        uploadedByUserId = obj.optString("uploaded_by_user_id").trim(),
                        uploadedByDisplayName = obj.optString("uploaded_by_display_name").trim(),
                        uploadedAt = obj.optString("uploaded_at").trim()
                    )
                )
            }
        }.sortedByDescending { it.evidenceVersion }

        return SalaryAdvanceRequestDetail(
            request = request,
            events = events,
            evidenceVersions = evidenceVersions,
            workerAdvance30dSummary = parseWorker30dSummary(data.optJSONObject("worker_advance_30d_summary")),
            replayed = data.optBoolean("replayed", false)
        )
    }

    fun resolveTransitionDisbursementUiState(
        action: String,
        paymentMethod: String?,
        canDisburse: Boolean,
        confirmDisbursedChecked: Boolean,
        selectedFileCount: Int,
        remainingEvidenceSlots: Int,
        defaultSubmitLabel: String
    ): TransitionDisbursementUiState {
        val cleanAction = action.trim().uppercase(Locale.ROOT)
        val showDisbursementSection =
            cleanAction == "CONFIRM_DISBURSED" || (cleanAction == "APPROVE" && canDisburse)
        val isBankTransfer = paymentMethod.equals("BANK_TRANSFER", ignoreCase = true)
        val uploadSectionLabel = if (isBankTransfer) {
            "Bill chuyển khoản hoặc Phiếu chi (tùy chọn)"
        } else {
            "Phiếu chi hoặc Bill chuyển khoản (tùy chọn)"
        }

        if (!showDisbursementSection) {
            return TransitionDisbursementUiState(
                showDisbursementSection = false,
                requireDisbursedCheckboxToSubmit = false,
                uploadButtonEnabled = false,
                submitBlockedByCheckbox = false,
                uploadButtonLabel = "Tải lên Bill CK / Phiếu chi",
                uploadSectionLabel = uploadSectionLabel,
                uploadHelperText = "",
                submitLabel = defaultSubmitLabel
            )
        }

        val requireDisbursedCheckboxToSubmit = cleanAction == "CONFIRM_DISBURSED"
        val submitBlockedByCheckbox = requireDisbursedCheckboxToSubmit && !confirmDisbursedChecked
        val hasRemainingSlots = remainingEvidenceSlots - selectedFileCount > 0
        val uploadButtonEnabled = confirmDisbursedChecked && hasRemainingSlots

        val uploadButtonLabel = when {
            selectedFileCount > 0 -> "Chọn thêm ảnh Bill CK / Phiếu chi"
            isBankTransfer -> "Tải lên Bill CK / Phiếu chi"
            else -> "Tải lên Phiếu chi / Bill CK"
        }

        val uploadHelperText = when {
            !confirmDisbursedChecked ->
                "Tick «Xác nhận đã chi tiền» ở trên để bật nút tải lên Bill chuyển khoản hoặc Phiếu chi."
            !hasRemainingSlots ->
                "Đã đạt giới hạn tối đa $EVIDENCE_MAX_PHOTOS_PER_BATCH ảnh chứng từ cho đợt hiện tại."
            else ->
                "Có thể chọn nhiều ảnh Bill CK / Phiếu chi cùng lúc (tối đa $EVIDENCE_MAX_PHOTOS_PER_BATCH ảnh, JPEG/PNG ≤ 10 MB · tùy chọn)."
        }

        val submitLabel = when (cleanAction) {
            "APPROVE" -> if (confirmDisbursedChecked) {
                if (selectedFileCount > 0) {
                    "Chấp thuận, Xác nhận chi & Tải chứng từ"
                } else {
                    "Chấp thuận & Xác nhận đã chi tiền"
                }
            } else {
                defaultSubmitLabel
            }
            "CONFIRM_DISBURSED" -> if (selectedFileCount > 0) {
                "Xác nhận đã chi & Tải chứng từ"
            } else {
                defaultSubmitLabel
            }
            else -> defaultSubmitLabel
        }

        return TransitionDisbursementUiState(
            showDisbursementSection = true,
            requireDisbursedCheckboxToSubmit = requireDisbursedCheckboxToSubmit,
            uploadButtonEnabled = uploadButtonEnabled,
            submitBlockedByCheckbox = submitBlockedByCheckbox,
            uploadButtonLabel = uploadButtonLabel,
            uploadSectionLabel = uploadSectionLabel,
            uploadHelperText = uploadHelperText,
            submitLabel = submitLabel
        )
    }

    fun validateQuickBankAccountInput(
        bankId: String,
        customBankName: String,
        accountNumberRaw: String,
        accountHolderNameRaw: String
    ): QuickBankAccountValidationResult {
        val trimmedAcc = accountNumberRaw.replace(Regex("\\s+"), "")
        if (!DirectEntryContract.isValidPaymentAccountNumber(trimmedAcc)) {
            return QuickBankAccountValidationResult.Invalid(
                "Số tài khoản chỉ gồm chữ cái không dấu và chữ số (1–64 ký tự, không khoảng trắng)."
            )
        }
        val trimmedHolder = accountHolderNameRaw.trim()
        if (trimmedHolder.isEmpty()) {
            return QuickBankAccountValidationResult.Invalid(
                "Vui lòng nhập tên chủ tài khoản ngân hàng (chính chủ NLĐ)."
            )
        }
        val cleanBankId = bankId.trim()
        val useCatalogBank = cleanBankId.isNotEmpty() && cleanBankId != "__OTHER__"
        val trimmedCustomName = customBankName.trim()
        if (!useCatalogBank && trimmedCustomName.isEmpty()) {
            return QuickBankAccountValidationResult.Invalid(
                "Vui lòng chọn ngân hàng trong danh sách hoặc nhập tên ngân hàng / ví."
            )
        }
        val paymentObj = JSONObject().apply {
            put("state", "provided")
            put("bank_id", if (useCatalogBank) cleanBankId else JSONObject.NULL)
            put("bank_name", if (useCatalogBank) JSONObject.NULL else trimmedCustomName)
            put("account_number", trimmedAcc)
            put("account_holder_name", trimmedHolder)
        }
        val patch = JSONObject().put("payment", paymentObj)
        return QuickBankAccountValidationResult.Valid(
            bankId = if (useCatalogBank) cleanBankId else null,
            customBankName = if (useCatalogBank) null else trimmedCustomName,
            accountNumber = trimmedAcc,
            accountHolderName = trimmedHolder,
            patch = patch
        )
    }

    fun parseEvidenceReserveResponse(data: JSONObject): SalaryAdvanceEvidenceReserveResponse {
        val uploadObj = data.optJSONObject("upload") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        val url = uploadObj.optString("url").trim()
        val uploadId = data.optString("upload_id").trim()
        if (url.isEmpty() || uploadId.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
                message = errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
            )
        }
        val headersObj = uploadObj.optJSONObject("headers")
        val headers = linkedMapOf<String, String>()
        if (headersObj != null) {
            val keys = headersObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = headersObj.optString(key)
                if (key.isNotBlank() && value.isNotBlank()) {
                    headers[key] = value
                }
            }
        }
        return SalaryAdvanceEvidenceReserveResponse(
            requestId = data.optString("request_id").trim(),
            uploadId = uploadId,
            expectedVersion = data.optInt("expected_version", 1),
            mimeType = data.optString("mime_type", "image/jpeg").trim(),
            sizeBytes = data.optLong("size_bytes", 0L),
            checksumSha256 = data.optString("checksum_sha256").trim(),
            expiresAt = data.optString("expires_at").trim(),
            upload = SalaryAdvancePresignedUploadTarget(
                method = uploadObj.optString("method", "PUT").trim().ifEmpty { "PUT" },
                url = url,
                expiresAt = uploadObj.optString("expires_at").trim(),
                headers = headers
            ),
            replayed = data.optBoolean("replayed", false)
        )
    }
}

class SalaryAdvanceService(
    private val httpClient: BackendHttpClient
) {
    suspend fun getContext(): SalaryAdvanceActorContext {
        val root = httpClient.getJson("/api/salary-advance/context")
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseActorContext(data)
    }

    suspend fun listRequests(
        queue: String = "PM",
        projectFilter: String = "ALL",
        requestStateFilter: String = "ALL",
        evidenceStateFilter: String = "ALL",
        createdByUserId: String? = null,
        search: String? = null,
        cursor: String? = null,
        pageSize: Int = 25,
        includeBadge: Boolean = true
    ): SalaryAdvanceRequestListResponse {
        val path = SalaryAdvanceContract.buildRequestListPath(
            queue = queue,
            projectFilter = projectFilter,
            requestStateFilter = requestStateFilter,
            evidenceStateFilter = evidenceStateFilter,
            createdByUserId = createdByUserId,
            search = search,
            cursor = cursor,
            pageSize = pageSize,
            includeBadge = includeBadge
        )
        val root = httpClient.getJson(path)
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestListResponse(data)
    }

    suspend fun getRequestDetail(requestId: String): SalaryAdvanceRequestDetail {
        val path = SalaryAdvanceContract.buildRequestDetailPath(requestId)
        val root = httpClient.getJson(path)
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestDetail(data)
    }

    suspend fun listProjectWorkers(
        projectId: String,
        search: String? = null,
        cursor: String? = null,
        pageSize: Int = 30
    ): SalaryAdvanceWorkerListResponse {
        val path = SalaryAdvanceContract.buildProjectWorkersPath(
            projectId = projectId,
            search = search,
            cursor = cursor,
            pageSize = pageSize
        )
        val root = httpClient.getJson(path)
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseWorkerListResponse(
            data = data,
            includeIneligibleOnSearch = !search.isNullOrBlank()
        )
    }

    suspend fun listProjectWorkerHistory(
        projectId: String,
        workerEntryId: String,
        periodMode: String,
        month: String? = null,
        fromDate: String? = null,
        toDate: String? = null,
        cursor: String? = null,
        pageSize: Int = 20
    ): SalaryAdvanceWorkerHistoryResponse {
        val path = SalaryAdvanceContract.buildProjectWorkerHistoryPath(
            projectId = projectId,
            workerEntryId = workerEntryId,
            periodMode = periodMode,
            month = month,
            fromDate = fromDate,
            toDate = toDate,
            cursor = cursor,
            pageSize = pageSize
        )
        val root = httpClient.getJson(path)
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseWorkerHistoryResponse(data)
    }

    suspend fun listRequestWorkerHistory(
        requestId: String,
        periodMode: String,
        month: String? = null,
        fromDate: String? = null,
        toDate: String? = null,
        cursor: String? = null,
        pageSize: Int = 20
    ): SalaryAdvanceWorkerHistoryResponse {
        val path = SalaryAdvanceContract.buildRequestWorkerHistoryPath(
            requestId = requestId,
            periodMode = periodMode,
            month = month,
            fromDate = fromDate,
            toDate = toDate,
            cursor = cursor,
            pageSize = pageSize
        )
        val root = httpClient.getJson(path)
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseWorkerHistoryResponse(data)
    }

    suspend fun createRequest(
        payload: CreateSalaryAdvancePayload,
        idempotencyKey: String
    ): SalaryAdvanceCreatedRequestSummary {
        val cleanKey = idempotencyKey.trim()
        val body = JSONObject().apply {
            put("project_id", payload.projectId)
            put("worker_entry_id", payload.workerEntryId)
            put("requested_amount_vnd", payload.requestedAmountVnd)
            put("payment_method", payload.paymentMethod)
            put("initial_content", payload.initialContent)
            put("idempotency_key", cleanKey)
        }
        val root = httpClient.postJson(
            path = "/api/salary-advance/requests",
            bodyJson = body,
            idempotencyKey = cleanKey
        )
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseCreatedRequestResponse(data)
    }

    suspend fun postMessage(
        requestId: String,
        expectedVersion: Int,
        messageText: String,
        idempotencyKey: String
    ): SalaryAdvanceRequestDetail {
        val cleanKey = idempotencyKey.trim()
        val body = JSONObject().apply {
            put("expected_version", expectedVersion)
            put("message_text", messageText.trim())
            put("idempotency_key", cleanKey)
        }
        val root = httpClient.postJson(
            path = "/api/salary-advance/requests/${requestId.trim()}/messages",
            bodyJson = body,
            idempotencyKey = cleanKey
        )
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestDetail(data)
    }

    suspend fun submitTransitionAction(
        requestId: String,
        action: String,
        expectedVersion: Int,
        messageText: String?,
        idempotencyKey: String
    ): SalaryAdvanceRequestDetail {
        val cleanKey = idempotencyKey.trim()
        val body = SalaryAdvanceContract.buildTransitionActionPayload(
            action = action,
            expectedVersion = expectedVersion,
            noteOrMessageText = messageText,
            idempotencyKey = cleanKey
        )
        val root = httpClient.postJson(
            path = "/api/salary-advance/requests/${requestId.trim()}/actions",
            bodyJson = body,
            idempotencyKey = cleanKey
        )
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestDetail(data)
    }

    suspend fun reviewEvidence(
        requestId: String,
        expectedVersion: Int,
        evidenceVersion: Int,
        evidenceKind: String,
        expectedWorkerPortraitDocumentId: String?,
        expectedWorkerPortraitVersion: Int?,
        decision: String,
        note: String?,
        idempotencyKey: String
    ): SalaryAdvanceRequestDetail {
        val cleanKey = idempotencyKey.trim()
        val body = SalaryAdvanceContract.buildReviewEvidencePayload(
            expectedVersion = expectedVersion,
            evidenceVersion = evidenceVersion,
            evidenceKind = evidenceKind,
            expectedWorkerPortraitDocumentId = expectedWorkerPortraitDocumentId,
            expectedWorkerPortraitVersion = expectedWorkerPortraitVersion,
            decision = decision,
            note = note,
            idempotencyKey = cleanKey
        )
        val root = httpClient.postJson(
            path = "/api/salary-advance/requests/${requestId.trim()}/evidence/review",
            bodyJson = body,
            idempotencyKey = cleanKey
        )
        val data = root.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestDetail(data)
    }

    suspend fun uploadEvidenceBytes(
        requestId: String,
        expectedVersion: Int,
        imageBytes: ByteArray,
        mimeType: String,
        captionNote: String?,
        reserveIdempotencyKey: String,
        finalizeIdempotencyKey: String
    ): SalaryAdvanceRequestDetail {
        val cleanMime = mimeType.trim().lowercase(Locale.ROOT)
        if (cleanMime !in SalaryAdvanceContract.EVIDENCE_MIME_TYPES) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 422,
                backendCode = "SALARY_ADVANCE_EVIDENCE_MIME_INVALID",
                message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_EVIDENCE_MIME_INVALID")
            )
        }
        val sizeBytes = imageBytes.size.toLong()
        if (sizeBytes <= 0L || sizeBytes > SalaryAdvanceContract.EVIDENCE_MAX_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 422,
                backendCode = "SALARY_ADVANCE_EVIDENCE_SIZE_INVALID",
                message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_EVIDENCE_SIZE_INVALID")
            )
        }
        val checksumSha256 = SalaryAdvanceContract.sha256Hex(imageBytes)
        val cleanCaption = captionNote?.trim()?.takeIf { it.isNotEmpty() }
        val cleanReserveKey = reserveIdempotencyKey.trim()
        val cleanFinalizeKey = finalizeIdempotencyKey.trim()

        val reserveBody = JSONObject().apply {
            put("expected_version", expectedVersion)
            put("mime_type", cleanMime)
            put("size_bytes", sizeBytes)
            put("checksum_sha256", checksumSha256)
            if (cleanCaption != null) {
                put("caption_note", cleanCaption)
            } else {
                put("caption_note", JSONObject.NULL)
            }
            put("idempotency_key", cleanReserveKey)
        }

        val reserveRoot = httpClient.postJson(
            path = "/api/salary-advance/requests/${requestId.trim()}/evidence/reserve",
            bodyJson = reserveBody,
            idempotencyKey = cleanReserveKey
        )
        val reserveData = reserveRoot.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        val reservation = SalaryAdvanceContract.parseEvidenceReserveResponse(reserveData)

        httpClient.putBinaryToSignedUrl(
            signedUrl = reservation.upload.url,
            headers = reservation.upload.headers,
            bytes = imageBytes,
            fallbackMimeType = reservation.mimeType
        )

        val finalizeBody = JSONObject().apply {
            put("expected_version", reservation.expectedVersion)
            put("idempotency_key", cleanFinalizeKey)
        }
        val finalizeRoot = httpClient.postJson(
            path = "/api/salary-advance/requests/${requestId.trim()}/evidence/${reservation.uploadId}/finalize",
            bodyJson = finalizeBody,
            idempotencyKey = cleanFinalizeKey
        )
        val finalizeData = finalizeRoot.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
            message = SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_PAYLOAD_INVALID")
        )
        return SalaryAdvanceContract.parseRequestDetail(finalizeData)
    }

    data class EvidenceBatchPhotoInput(
        val imageBytes: ByteArray,
        val mimeType: String,
        val captionNote: String? = null
    )

    suspend fun uploadEvidenceBatchSequential(
        requestId: String,
        initialExpectedVersion: Int,
        photos: List<EvidenceBatchPhotoInput>,
        keyPrefix: String = "sa-ev",
        onProgress: ((current: Int, total: Int) -> Unit)? = null,
        onPhotoUploaded: ((SalaryAdvanceRequestDetail) -> Unit)? = null
    ): SalaryAdvanceRequestDetail {
        if (photos.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 422,
                backendCode = "SALARY_ADVANCE_EVIDENCE_SIZE_INVALID",
                message = "Vui lòng chọn ít nhất 1 ảnh chứng từ."
            )
        }
        if (photos.size > SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 422,
                backendCode = "SALARY_ADVANCE_PAYLOAD_INVALID",
                message = "Chỉ được tải tối đa ${SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH} ảnh chứng từ mỗi lần gửi."
            )
        }
        var currentVersion = initialExpectedVersion
        var latestDetail: SalaryAdvanceRequestDetail? = null
        val total = photos.size
        photos.forEachIndexed { index, photo ->
            onProgress?.invoke(index + 1, total)
            val updated = uploadEvidenceBytes(
                requestId = requestId,
                expectedVersion = currentVersion,
                imageBytes = photo.imageBytes,
                mimeType = photo.mimeType,
                captionNote = photo.captionNote,
                reserveIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("$keyPrefix-r${index + 1}"),
                finalizeIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("$keyPrefix-f${index + 1}")
            )
            currentVersion = updated.request.version
            latestDetail = updated
            onPhotoUploaded?.invoke(updated)
        }
        return latestDetail!!
    }
}
