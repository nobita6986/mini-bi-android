package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.pow
import kotlin.math.roundToLong

const val HOME_PERSONAL_CARD_ID = "profile_banner"

val HOME_BUSINESS_CARD_IDS: List<String> = listOf(
    "card_crm_operate",
    "card_crm_manage",
    "card_recruit_ops",
    "card_manager_people",
    "card_attendance_self",
    "card_partner_finance",
    "card_admin",
    "card_bod_0pii"
)

private val CANONICAL_HOME_CARD_ORDER: List<String> = listOf(
    "card_bod_0pii",
    "card_manager_people",
    "card_crm_manage",
    "card_crm_operate",
    "card_recruit_ops",
    "card_partner_finance",
    "card_admin",
    "card_attendance_self"
)

const val HOME_QUICK_LAUNCH_MAX_SLOTS = 5
const val HOME_QUICK_LAUNCH_MAX_PINS = 2
const val QUICK_LAUNCH_HALF_LIFE_DAYS = 14.0
const val QUICK_LAUNCH_DEDUPE_WINDOW_MS = 30_000L
private const val MS_PER_DAY = 86_400_000.0

private val FORBIDDEN_QUICK_LAUNCH_PATHS: Set<String> = setOf(
    "/",
    "/crm",
    "/crm/re-engagement",
    "/finance/opening-balance"
)

const val MANDATORY_PROFILE_READ_ONLY_COPY =
    "Chế độ chỉ đọc — liên hệ Quản trị viên để cập nhật"

enum class HomeCardStatus(val raw: String) {
    OK("ok"),
    DEGRADED("degraded"),
    DISABLED("disabled");

    companion object {
        fun fromRaw(raw: String?): HomeCardStatus? = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "ok" -> OK
            "degraded" -> DEGRADED
            "disabled" -> DISABLED
            else -> null
        }
    }
}

enum class HomeCardTier(val order: Int) {
    P0(0),
    P1(1),
    P2(2)
}

data class HomeRankedCard(
    val id: String,
    val status: HomeCardStatus,
    val tier: HomeCardTier,
    val quiet: Boolean,
    val urgentCount: Int,
    val activeCount: Int,
    val priorityScore: Int
)

data class HomeActorSummary(
    val appUserId: String,
    val displayName: String,
    val personId: String?,
    val recruiterId: String?,
    val employeeCode: String?
)

data class HomeCapabilitiesSummary(
    val hasRecruitmentReportingScope: Boolean,
    val recruitmentReportingAudience: String?,
    val isFullAdmin: Boolean,
    val isBod: Boolean,
    val canOperateCrm: Boolean,
    val canManageCrm: Boolean,
    val canAdminCrm: Boolean,
    val canViewCrmBodAnalytics: Boolean,
    val canDirectEntry: Boolean,
    val isProjectManager: Boolean,
    val isProjectAccountant: Boolean,
    val canApproveLeaveAndExplanations: Boolean,
    val canReviewWorkReports: Boolean,
    val canViewAttendanceReport: Boolean,
    val canViewLeaveAdmin: Boolean,
    val canViewVendorFinance: Boolean,
    val canViewVendorFinanceAll: Boolean,
    val canRecordVendorFinance: Boolean,
    val canReconcileVendorFinance: Boolean,
    val canViewBod0Pii: Boolean,
    val canViewAdmin: Boolean,
    val hasWorkReportObligations: Boolean,
    val canAccessLeave: Boolean,
    val allowedWorkerTabs: List<String>,
    val canResolveCrmDisputes: Boolean = false
)

data class HomeProfileBanner(
    val profileState: String, // "LINKED" | "UNLINKED_ACCOUNT"
    val readOnly: Boolean = true,
    val href: String = "/profile",
    val missingFields: List<String>,
    val missingCount: Int,
    val isComplete: Boolean,
    val personId: String?,
    val employeeCode: String?,
    val jobTitle: String?
)

// Card 1: card_crm_operate
data class HomeCrmOperateItem(
    val careCycleId: String,
    val contactId: String,
    val fullName: String,
    val primaryPhone: String?,
    val stage: String,
    val latestSourceChannel: String,
    val assignmentOrigin: String?,
    val protectionKind: String?, // "OFFBOARDING" | "WEB" | null
    val protectionExpiresAt: String?,
    val stopCareProposed: Boolean,
    val stopCareProposedAt: String?,
    val lastContactAt: String?,
    val nextActionDueAt: String?,
    val hasNewInboundTouch: Boolean,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val version: Int
)

data class HomeCrmOperateInboxItem(
    val conversationId: String,
    val channelKind: String, // "ZALO_OA" | "FACEBOOK_PAGE"
    val externalDisplayName: String?,
    val contactFullName: String?,
    val primaryPhone: String?,
    val slaBreached: Boolean,
    val unreadCount: Int,
    val waitingAgentReplySince: String?,
    val lastMessagePreview: String?,
    val lastMessageAt: String?,
    val careCycleId: String?
)

data class HomeCrmManagedProjectAppointment(
    val appointmentId: String,
    val careCycleId: String,
    val contactId: String,
    val fullName: String,
    val phoneNormalized: String?,
    val workerCode: String?,
    val scheduledAt: String,
    val projectId: String?,
    val projectName: String?,
    val assignedAppUserId: String?,
    val assignedDisplayName: String?,
    val locationText: String?
)

data class HomeCrmAdvisorDisputeAttentionItem(
    val itemKind: String, // "OPEN_DISPUTE" | "INTAKE_MISMATCH"
    val disputeId: String?,
    val careCycleId: String?,
    val entryId: String?,
    val workerCode: String?,
    val employeeCode: String?,
    val fullName: String,
    val projectName: String?,
    val targetProjectName: String?,
    val actualRecruiterName: String?,
    val qldaResponseStatus: String?, // "PENDING" | "HANDLED" | "DECLINED" | null
    val qldaResponseNote: String?,
    val reason: String?,
    val createdAt: String
)

data class HomeCardCrmOperate(
    val scopeMode: String = "MINE",
    val overdueCount: Int,
    val dueTodayCount: Int,
    val todayAppointmentsCount: Int,
    val slaBreachedCount: Int,
    val totalActiveCount: Int,
    val items: List<HomeCrmOperateItem>,
    val inboxItems: List<HomeCrmOperateInboxItem>,
    val managedProjectAppointments: List<HomeCrmManagedProjectAppointment>,
    val mismatchOrDisputeCount: Int = 0,
    val disputeAttentionItems: List<HomeCrmAdvisorDisputeAttentionItem> = emptyList()
)

// Card 2: card_crm_manage
data class HomeCrmManageReconcileItem(
    val conversionId: String,
    val careCycleId: String,
    val fullName: String,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val matchTier: String,
    val createdAt: String
)

data class HomeCrmManageUnassignedInboxItem(
    val conversationId: String,
    val channelKind: String,
    val externalDisplayName: String?,
    val contactFullName: String?,
    val slaBreached: Boolean,
    val waitingAgentReplySince: String?,
    val lastMessageAt: String?
)

data class HomeCrmManageOpenDisputeItem(
    val disputeId: String,
    val careCycleId: String?,
    val entryId: String,
    val workerCode: String?,
    val employeeCode: String,
    val fullName: String,
    val projectName: String?,
    val claimantDisplayName: String,
    val liveEntryRecruiterName: String?,
    val qldaResponseStatus: String, // "PENDING" | "HANDLED" | "DECLINED"
    val qldaResponseNote: String?,
    val reason: String,
    val version: Int,
    val createdAt: String
)

data class HomeCardCrmManage(
    val commonPoolQueued: Int,
    val vendorQueuedAvailable: Int,
    val stopCareProposedCount: Int,
    val pendingReconcileCount: Int,
    val openDisputesCount: Int,
    val inboxNeedsAssignmentCount: Int,
    val inboxSlaBreachedCount: Int,
    val reconcileItems: List<HomeCrmManageReconcileItem>,
    val unassignedInboxItems: List<HomeCrmManageUnassignedInboxItem>,
    val resolverOnlyMode: Boolean = false,
    val openDisputeItems: List<HomeCrmManageOpenDisputeItem> = emptyList()
)

// Card 3: card_recruit_ops
data class HomeRecruitOpsPendingItem(
    val entryId: String,
    val employeeCode: String,
    val workerName: String,
    val projectId: String,
    val projectName: String?,
    val issueKind: String,
    val notificationId: String?,
    val firstWorkDate: String?,
    val sourceProjectName: String? = null,
    val targetEntryId: String? = null,
    val targetProjectId: String? = null,
    val targetProjectName: String? = null,
    val notificationKind: String? = null,
    val deepLinkPath: String? = null
) {
    val isTemporaryLoan: Boolean
        get() = issueKind == "TEMPORARY_LOAN_NOTIFICATION" ||
            notificationKind.equals("TEMPORARY_LOAN", ignoreCase = true)
}

data class HomeQldaSalaryAdvanceAttentionItem(
    val requestId: String,
    val projectId: String,
    val projectName: String?,
    val workerName: String,
    val requestedAmountVnd: Long,
    val requestState: String,
    val evidenceReviewState: String,
    val paymentMethod: String?,
    val version: Int
)

data class HomeQldaSalaryAdvanceAttention(
    val needsInfoCount: Int,
    val retakeRequiredCount: Int,
    val notUploadedCount: Int,
    val items: List<HomeQldaSalaryAdvanceAttentionItem>
)

data class HomeWorkerAttendanceAnomalies(
    val openCount: Int,
    val missingCheckoutCount: Int,
    val projectChangedMidShiftCount: Int
)

data class HomeCardRecruitOps(
    val isProjectManager: Boolean,
    val myHiredWeekCount: Int,
    val myHiredMonthCount: Int,
    val pendingConfirmationCount: Int,
    val cccdNeedsReviewCount: Int,
    val openPostsCount: Int,
    val myOpenPostsCount: Int,
    val transferUnreadCount: Int,
    val pendingItems: List<HomeRecruitOpsPendingItem>,
    val qldaSalaryAdvanceAttention: HomeQldaSalaryAdvanceAttention?,
    val workerAttendanceAnomalies: HomeWorkerAttendanceAnomalies?,
    val crmPendingHandoffs: CrmPendingHandoffsResponse? = null
)

// Card 4: card_manager_people
data class HomeManagerLeaveItem(
    val requestId: String,
    val employeeName: String,
    val employeeCode: String?,
    val requestedUnits: Int,
    val payTreatment: String,
    val startDate: String?,
    val endDate: String?,
    val submittedAt: String,
    val rowVersion: Int
)

data class HomeManagerExplanationItem(
    val explanationId: String,
    val employeeName: String,
    val employeeCode: String?,
    val businessDate: String,
    val slotCode: String,
    val slotLabel: String,
    val targetTime: String,
    val originalSlotStatus: String,
    val submittedAt: String,
    val rowVersion: Int
)

data class HomeManagerWorkReportItem(
    val obligationId: String,
    val submissionId: String,
    val templateName: String,
    val assigneeName: String,
    val teamName: String?,
    val periodKey: String,
    val submittedAt: String,
    val isLate: Boolean,
    val version: Int
)

data class HomeManagerTodayAttendancePreviewItem(
    val checkinId: String,
    val appUserId: String,
    val employeeName: String,
    val employeeCode: String?,
    val sequenceInDay: Int,
    val capturedAt: String,
    val distanceStatus: String?
)

data class HomeManagerTodayAttendance(
    val businessDate: String,
    val scopeKind: String,
    val checkedInEmployeesCount: Int,
    val totalCheckinsCount: Int,
    val approvedLeaveTodayCount: Int,
    val pendingLeaveTodayCount: Int,
    val previewItems: List<HomeManagerTodayAttendancePreviewItem>
)

data class HomeCardManagerPeople(
    val canApproveLeave: Boolean,
    val canApproveExplanations: Boolean,
    val canReviewWorkReports: Boolean,
    val canViewAttendanceReport: Boolean,
    val canViewLeaveAdmin: Boolean,
    val leavePendingCount: Int,
    val leavePendingItems: List<HomeManagerLeaveItem>,
    val explanationPendingCount: Int,
    val explanationPendingItems: List<HomeManagerExplanationItem>,
    val workReportPendingCount: Int,
    val workReportPendingItems: List<HomeManagerWorkReportItem>,
    val todayAttendance: HomeManagerTodayAttendance?
)

// Card 5: card_attendance_self
data class HomeSelfWorkReportItem(
    val obligationId: String,
    val templateName: String,
    val periodKey: String,
    val dueAt: String,
    val submissionState: String,
    val isOverdue: Boolean
)

data class HomeSelfBulletinItem(
    val bulletinId: String,
    val title: String,
    val category: String,
    val isPinned: Boolean,
    val isUnread: Boolean,
    val publishedAt: String?
)

data class HomeSelfTodayCheckin(
    val checkedIn: Boolean,
    val checkinCount: Int,
    val firstCheckinAt: String?,
    val lastCheckinAt: String?
)

data class HomeSelfMonthAttendance(
    val yearMonth: String,
    val checkedInDays: Int,
    val totalCheckins: Int,
    val approvedLeaveDaysUnits: Int,
    val approvedExplanationsCount: Int
)

data class HomeSelfLeave(
    val profileConfigured: Boolean,
    val employmentStatus: String,
    val availableUnits: Int,
    val reservedUnits: Int,
    val pendingRequestsCount: Int,
    val carryOverUnits: Int,
    val carryOverExpiresAfterDate: String?
)

data class HomeSelfExplanations(
    val pendingCount: Int,
    val todayEligibleMissingOrLateCount: Int
)

data class HomeSelfWorkReports(
    val hasObligations: Boolean,
    val activeCount: Int,
    val overdueCount: Int,
    val rejectedCount: Int,
    val items: List<HomeSelfWorkReportItem>
)

data class HomeSelfBulletins(
    val unreadCount: Int,
    val items: List<HomeSelfBulletinItem>
)

data class HomeCardAttendanceSelf(
    val todayVn: String,
    val todayCheckin: HomeSelfTodayCheckin,
    val monthAttendance: HomeSelfMonthAttendance,
    val leave: HomeSelfLeave,
    val myExplanations: HomeSelfExplanations,
    val myWorkReports: HomeSelfWorkReports,
    val bulletins: HomeSelfBulletins
)

// Card 6: card_partner_finance
data class HomeHotSubledgerItem(
    val partnerKind: String, // "VENDOR" | "COLLABORATOR"
    val partnerId: String,
    val partnerDisplayName: String,
    val projectId: String?,
    val projectDisplayName: String?,
    val contractType: String,
    val currentBalanceMinor: Long,
    val overduePayableMinor: Long,
    val dueTodayPayableMinor: Long,
    val dueStatus: String // "OVERDUE" | "DUE_TODAY" | "PAYABLE"
)

data class HomeAccountantSalaryAdvanceItem(
    val requestId: String,
    val projectId: String,
    val projectName: String?,
    val workerName: String,
    val pmDisplayName: String?,
    val requestedAmountVnd: Long,
    val requestState: String,
    val evidenceReviewState: String,
    val paymentMethod: String?,
    val hasValidatedPortrait: Boolean,
    val canDecide: Boolean,
    val version: Int
)

data class HomeVendorFinanceSummary(
    val overduePayableMinor: Long,
    val overdueEntryCount: Int,
    val partnersWithOverdueCount: Int,
    val dueTodayPayableMinor: Long,
    val dueTodayEntryCount: Int,
    val sharedAdvanceBalanceMinor: Long,
    val uninitializedVendorCount: Int,
    val hotSubledgers: List<HomeHotSubledgerItem>
)

data class HomeSalaryAdvanceAccountantSummary(
    val openCount: Int,
    val openAmountVnd: Long,
    val pendingReviewCount: Int,
    val waitingPmCount: Int,
    val items: List<HomeAccountantSalaryAdvanceItem>
)

data class HomeCardPartnerFinance(
    val canViewVendorFinance: Boolean,
    val canRecordVendorFinance: Boolean,
    val canReconcileVendorFinance: Boolean,
    val canViewSharedAdvance: Boolean,
    val visibilityScope: String?,
    val vendorFinance: HomeVendorFinanceSummary?,
    val salaryAdvanceAccountant: HomeSalaryAdvanceAccountantSummary?
)

// Card 7: card_admin
data class HomeAdminMaintenance(
    val biEnabled: Boolean,
    val biMessage: String,
    val portalEnabled: Boolean,
    val portalMessage: String,
    val version: Int
)

data class HomeCardAdmin(
    val maintenance: HomeAdminMaintenance,
    val openReviewHoldsCount: Int,
    val cccdNeedsReviewCount: Int,
    val totalUsersCount: Int,
    val activeUsersCount: Int,
    val disabledUsersCount: Int,
    val activePersonsCount: Int,
    val unlinkedActiveUsersCount: Int
)

// Card 8: card_bod_0pii (STRICT 0-PII)
data class HomeBodChannelRow(
    val channelKey: String, // "hrp_direct" | "hrp_ctv" | "vendor"
    val hired30d: Int,
    val workingOn: Int
)

data class HomeBodWorkforce3Channels(
    val hired30dTotal: Int,
    val workingOnCount: Int,
    val waitingPendingCount: Int,
    val offTotalCount: Int,
    val d7RetentionPct: Double?,
    val channels: List<HomeBodChannelRow>
)

data class HomeBodOmnichannelSummary(
    val totalConversations30d: Int,
    val zaloConversations30d: Int,
    val facebookConversations30d: Int,
    val phoneCaptured30d: Int,
    val slaBreachedOpenCount: Int,
    val avgFirstResponseSeconds: Double?
)

data class HomeBodCrm30dSummary(
    val totalCycles30d: Int,
    val contacted30d: Int,
    val interviewScheduled30d: Int,
    val converted30d: Int,
    val conversionRatePct: Double,
    val pendingReconcileCount: Int,
    val canEditDispatchWeights: Boolean,
    val omnichannel: HomeBodOmnichannelSummary
)

data class HomeBodSalaryAdvanceSupervisory(
    val readOnly: Boolean = true,
    val openCount: Int,
    val needsInfoCount: Int,
    val pendingReviewCount: Int,
    val approvedMonthAmountVnd: Long,
    val reviewedMonthAmountVnd: Long
)

data class HomeBodVendorFinanceOverdue(
    val totalOverduePayableMinor: Long,
    val overdueEntryCount: Int,
    val partnersWithOverdueCount: Int
)

data class HomeCardBod0Pii(
    val strictZeroPii: Boolean = true,
    val workforce3Channels: HomeBodWorkforce3Channels?,
    val crm30dAndOmnichannel: HomeBodCrm30dSummary?,
    val salaryAdvanceSupervisory: HomeBodSalaryAdvanceSupervisory?,
    val vendorFinanceOverdue: HomeBodVendorFinanceOverdue?
)

data class HomeSummaryPayload(
    val generatedAt: String,
    val todayVn: String,
    val actor: HomeActorSummary,
    val capabilities: HomeCapabilitiesSummary,
    val cardsStatus: Map<String, HomeCardStatus>,
    val profileBanner: HomeProfileBanner?,
    val cardCrmOperate: HomeCardCrmOperate?,
    val cardCrmManage: HomeCardCrmManage?,
    val cardRecruitOps: HomeCardRecruitOps?,
    val cardManagerPeople: HomeCardManagerPeople?,
    val cardAttendanceSelf: HomeCardAttendanceSelf?,
    val cardPartnerFinance: HomeCardPartnerFinance?,
    val cardAdmin: HomeCardAdmin?,
    val cardBod0Pii: HomeCardBod0Pii?,
    val myAssetsSummary: HomeMyAssetsSummary? = null
) {
    fun businessCardData(cardId: String): Any? = when (cardId) {
        "card_crm_operate" -> cardCrmOperate
        "card_crm_manage" -> cardCrmManage
        "card_recruit_ops" -> cardRecruitOps
        "card_manager_people" -> cardManagerPeople
        "card_attendance_self" -> cardAttendanceSelf
        "card_partner_finance" -> cardPartnerFinance
        "card_admin" -> cardAdmin
        "card_bod_0pii" -> cardBod0Pii
        else -> null
    }
}

// Card 0 personal profile sheet detail (`GET /api/hrp-profiles/me` -> `{ ok: true, profile }`, `PATCH /api/hrp-profiles/{personId}`)
data class HrpProfilePersonSummary(
    val personId: String,
    val employeeCode: String,
    val fullName: String,
    val status: String,
    val joinedOn: String?,
    val phone: String?,
    val contactEmail: String?,
    val address: String?,
    val jobTitle: String?,
    val missingFields: List<String>,
    val version: Int = 1
)

data class HrpProfilePatchResult(
    val replayed: Boolean,
    val personId: String,
    val version: Int,
    val phone: String?,
    val contactEmail: String?,
    val address: String?,
    val jobTitle: String?,
    val updatedAt: String,
    val auditEventId: String
)

data class HrpProfileSelfEditNormalized(
    val phone: String?,
    val contactEmail: String?,
    val address: String?,
    val jobTitle: String?,
    val reason: String
)

sealed class HrpProfileSelfEditValidation {
    data class Valid(val normalized: HrpProfileSelfEditNormalized) : HrpProfileSelfEditValidation()
    data class Invalid(val message: String) : HrpProfileSelfEditValidation()
}

data class HrpProfilePayload(
    val profileState: String, // "LINKED" | "PERSON_ONLY" | "UNLINKED_ACCOUNT"
    val viewerMode: String,
    val canEditFields: Boolean,
    val guidance: String?,
    val person: HrpProfilePersonSummary?,
    val joinedOn: String?,
    val leaveWorkStartDate: String?,
    val leaveOfficialEffectiveDate: String?,
    val leaveEmploymentStatus: String,
    val accountLoginId: String?,
    val accountDisplayName: String?,
    val activeDepartmentName: String?,
    val businessRoles: List<String>,
    val authzGroupNames: List<String>,
    val managedProjectNames: List<String>,
    val leaveAvailableUnits: Int?,
    val periodCheckinDaysCount: Int?,
    val hiredConfirmedCount: Int?
)

// Smart Quick-Launch types
data class QuickLaunchCatalogEntry(
    val entryId: String,
    val defaultOrder: Int,
    val cardId: String,
    val shortLabel: String,
    val fullLabel: String,
    val webPath: String
)

data class QuickLaunchUsageRecord(
    val s: Double,
    val t: Long
)

data class QuickLaunchStoredState(
    val pinnedIds: List<String> = emptyList(),
    val usageMap: Map<String, QuickLaunchUsageRecord> = emptyMap()
)

enum class QuickLaunchSlotSource(val raw: String) {
    PINNED("pinned"),
    RECENT("recent"),
    COLD_START("cold_start")
}

data class QuickLaunchResolvedSlot(
    val entry: QuickLaunchCatalogEntry,
    val source: QuickLaunchSlotSource,
    val pinned: Boolean,
    val score: Double
)

object HomeContract {

    val PROFILE_FIELD_LABELS: Map<String, String> = mapOf(
        "phone" to "Số điện thoại",
        "contact_email" to "Email liên hệ",
        "address" to "Địa chỉ",
        "job_title" to "Chức danh",
        "joined_on" to "Ngày vào làm",
        "leave_official_effective_date" to "Ngày chính thức",
        "date_of_birth" to "Ngày sinh",
        "national_id" to "Số CCCD",
        "department_id" to "Phòng ban",
        "department" to "Phòng ban"
    )

    val CRM_HOME_STAGE_LABELS: Map<String, String> = mapOf(
        "NEW" to "Mới tiếp nhận",
        "CONTACTING" to "Đang chăm sóc",
        "INTERVIEW_SCHEDULED" to "Hẹn phỏng vấn",
        "PENDING_INTAKE" to "Chờ dự án tiếp nhận",
        "CONVERTED" to "Đã chuyển đổi",
        "CLOSED_NO_CONVERT" to "Đã đóng"
    )

    val RECONCILE_TIER_LABELS: Map<String, String> = mapOf(
        "TIER1_WORKER_ID" to "Khớp tự động CCCD",
        "TIER2_HANDOFF_PHONE" to "Khớp lịch hẹn SĐT",
        "TIER3_MANAGER_RECONCILED" to "Đối soát ghi công"
    )

    val RECRUIT_ISSUE_LABELS: Map<String, String> = mapOf(
        "TEMPORARY_LOAN_NOTIFICATION" to "Đề nghị tăng cường tạm thời",
        "TRANSFER_NOTIFICATION" to "Điều chuyển cần cho nghỉ",
        "PENDING_CONFIRMATION" to "Chờ xác nhận đầu vào",
        "CCCD_MISMATCH" to "Lệch thông tin CCCD",
        "CCCD_QR_UNREADABLE" to "Chưa đọc được QR CCCD",
        "CCCD_PENDING" to "Chờ rà soát CCCD"
    )

    val LEAVE_PAY_LABELS: Map<String, String> = mapOf(
        "PAID" to "Nghỉ hưởng lương",
        "UNPAID" to "Nghỉ không lương",
        "ANNUAL" to "Phép năm",
        "SICK" to "Nghỉ ốm",
        "MARRIAGE" to "Nghỉ cưới",
        "BEREAVEMENT" to "Nghỉ hiếu"
    )

    val SLOT_STATUS_LABELS: Map<String, String> = mapOf(
        "MISSING" to "Thiếu lượt chấm",
        "OUT_OF_GRACE" to "Lệch khung giờ"
    )

    val WORK_REPORT_STATE_LABELS: Map<String, String> = mapOf(
        "REJECTED" to "Bị từ chối · Cần sửa lại",
        "DRAFT" to "Bản nháp",
        "NOT_STARTED" to "Chưa nộp",
        "SUBMITTED" to "Đã nộp",
        "APPROVED" to "Đã duyệt"
    )

    val CONTRACT_TYPE_LABELS: Map<String, String> = mapOf(
        "SEASONAL" to "Thời vụ",
        "OFFICIAL" to "Chính thức",
        "UNSPECIFIED" to "Chưa phân loại"
    )

    val DUE_STATUS_LABELS: Map<String, String> = mapOf(
        "OVERDUE" to "Quá hạn",
        "DUE_TODAY" to "Đến hạn hôm nay",
        "PAYABLE" to "Phải trả"
    )

    val BOD_CHANNEL_KEY_LABELS: Map<String, String> = mapOf(
        "hrp_direct" to "HRP trực tiếp",
        "hrp_ctv" to "CTV tuyển dụng",
        "vendor" to "Đối tác Vendor"
    )

    val APPROVAL_SKIP_REASON_LABELS: Map<String, String> = mapOf(
        "SELF_REQUESTER_IS_APPROVER" to "Người đề xuất là cấp duyệt bước này"
    )

    fun formatApprovalSkipReasonVi(code: String?): String {
        val clean = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
        if (clean.isEmpty()) return ""
        return APPROVAL_SKIP_REASON_LABELS[clean] ?: clean
    }

    val QUICK_LAUNCH_CATALOG: List<QuickLaunchCatalogEntry> = listOf(
        QuickLaunchCatalogEntry("direct-entry", 1, "card_recruit_ops", "Nhập hồ sơ", "Nhập hồ sơ", "/direct-entry"),
        QuickLaunchCatalogEntry("crm-leads", 2, "card_crm_operate", "Hồ sơ & CS", "Hồ sơ & Chăm sóc", "/crm/leads"),
        QuickLaunchCatalogEntry("crm-inbox", 3, "card_crm_operate", "Hộp thư OA/FB", "Hộp thư OA & Fanpage", "/crm/inbox"),
        QuickLaunchCatalogEntry("salary-advances", 4, "card_partner_finance", "Ứng lương NLĐ", "Ứng lương", "/salary-advances"),
        QuickLaunchCatalogEntry("worker-operations", 5, "card_recruit_ops", "Danh sách NLĐ", "Danh sách NLĐ", "/direct-entry/workers"),
        QuickLaunchCatalogEntry("recruitment-posts", 6, "card_recruit_ops", "Tin tuyển dụng", "Tin tuyển dụng", "/recruitment-posts"),
        QuickLaunchCatalogEntry("cccd-review", 7, "card_recruit_ops", "Rà soát CCCD", "Rà soát hồ sơ NLĐ", "/dashboard?tab=cccd-review"),
        QuickLaunchCatalogEntry("worker-attendance-report", 8, "card_recruit_ops", "Chấm công NLĐ", "Chấm công NLĐ", "/attendance/workers"),
        QuickLaunchCatalogEntry("crm-management", 9, "card_crm_manage", "Quản lý CRM", "Quản lý CRM", "/crm/management"),
        QuickLaunchCatalogEntry("leave-approvals", 10, "card_manager_people", "Duyệt phép", "Duyệt phép", "/leave?tab=approvals"),
        QuickLaunchCatalogEntry("attendance-report", 11, "card_manager_people", "Chấm công HRP", "Báo cáo chấm công HRP", "/admin/attendance"),
        QuickLaunchCatalogEntry("work-report-reviews", 12, "card_manager_people", "Duyệt báo cáo", "Duyệt báo cáo", "/work-reports/reviews"),
        QuickLaunchCatalogEntry("finance", 13, "card_partner_finance", "Công nợ đối tác", "Công nợ đối tác", "/finance/vendors"),
        QuickLaunchCatalogEntry("finance-reports", 14, "card_partner_finance", "Báo cáo công nợ", "Báo cáo công nợ", "/finance/reports"),
        QuickLaunchCatalogEntry("dashboard", 15, "card_bod_0pii", "Báo cáo tuyển dụng", "Tổng quan", "/"),
        QuickLaunchCatalogEntry("work-report-analytics", 16, "card_bod_0pii", "Theo dõi báo cáo", "Theo dõi báo cáo", "/work-reports/analytics"),
        QuickLaunchCatalogEntry("work-reports", 17, "card_attendance_self", "Báo cáo của tôi", "Báo cáo của tôi", "/work-reports"),
        QuickLaunchCatalogEntry("leave", 18, "card_attendance_self", "Nghỉ phép của tôi", "Nghỉ phép của tôi", "/leave"),
        QuickLaunchCatalogEntry("attendance-explanations", 19, "card_attendance_self", "Giải trình công", "Giải trình chấm công", "/leave?tab=explanations"),
        QuickLaunchCatalogEntry("bulletins", 20, "profile_banner", "Bản tin HRP", "Bản tin HRPartner", "/bulletins"),
        QuickLaunchCatalogEntry("admin-users", 21, "card_admin", "Người dùng", "Người dùng", "/admin/organization/persons"),
        QuickLaunchCatalogEntry("admin-permission-groups", 22, "card_admin", "Nhóm quyền", "Nhóm quyền", "/admin/access/groups"),
        QuickLaunchCatalogEntry("admin-settings-appearance", 23, "card_admin", "Cài đặt", "Cài đặt", "/admin/settings/appearance"),
        QuickLaunchCatalogEntry("my-assets", 24, "profile_banner", "Tài sản của tôi", "Tài sản của tôi", "/assets?tab=my-holdings")
    )

    val QUICK_LAUNCH_COLD_START_BY_CARD: Map<String, List<String>> = mapOf(
        "card_crm_operate" to listOf("crm-leads", "crm-inbox"),
        "card_crm_manage" to listOf("crm-management", "crm-inbox"),
        "card_recruit_ops" to listOf("direct-entry", "worker-operations", "recruitment-posts", "cccd-review", "salary-advances", "worker-attendance-report"),
        "card_manager_people" to listOf("leave-approvals", "attendance-report", "work-report-reviews"),
        "card_attendance_self" to listOf("work-reports", "leave", "attendance-explanations", "bulletins"),
        "card_partner_finance" to listOf("finance", "finance-reports", "salary-advances"),
        "card_admin" to listOf("admin-users", "admin-permission-groups", "admin-settings-appearance"),
        "card_bod_0pii" to listOf("dashboard", "crm-management", "work-report-analytics"),
        "profile_banner" to listOf("work-reports", "leave", "attendance-explanations", "bulletins")
    )

    fun profileFieldLabelVi(field: String): String =
        PROFILE_FIELD_LABELS[field.trim()] ?: "Thông tin bổ sung"

    fun buildProfileBannerDescriptionVi(banner: HomeProfileBanner): String {
        val prefix = when {
            banner.profileState == "UNLINKED_ACCOUNT" ->
                "Tài khoản chưa liên kết hồ sơ nhân sự. "
            banner.missingCount > 0 -> {
                val labels = banner.missingFields.map { profileFieldLabelVi(it) }
                val preview = labels.take(4).joinToString(", ")
                val suffix = if (labels.size > 4) "…" else ""
                "Hồ sơ còn thiếu ${banner.missingCount} mục ($preview$suffix). "
            }
            else ->
                "Hồ sơ nhân sự đã đầy đủ thông tin cơ bản. "
        }
        return prefix + MANDATORY_PROFILE_READ_ONLY_COPY
    }

    fun formatSalaryAdvanceStateVi(requestState: String, evidenceReviewState: String): String = when {
        requestState == "NEEDS_INFO" -> "Cần bổ sung thông tin"
        evidenceReviewState == "RETAKE_REQUIRED" -> "Cần chụp lại chứng từ"
        requestState == "APPROVED" && evidenceReviewState == "NOT_UPLOADED" -> "Chờ tải ảnh nhận tiền"
        evidenceReviewState == "PENDING_REVIEW" -> "Chờ đối chiếu chứng từ"
        requestState == "OPEN" -> "Chờ quyết định"
        else -> "Đang xử lý"
    }

    fun formatHalfDaysVi(units: Int): String {
        val safe = units.coerceAtLeast(0)
        return if (safe % 2 == 0) {
            "${safe / 2} ngày"
        } else {
            val whole = safe / 2
            "$whole,5 ngày"
        }
    }

    fun formatVndVi(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
        return "${formatter.format(amount)} ₫"
    }

    fun formatShortDateVi(isoDate: String?): String {
        val raw = isoDate?.trim().orEmpty()
        if (raw.length >= 10 && raw[4] == '-' && raw[7] == '-') {
            val yyyy = raw.substring(0, 4)
            val mm = raw.substring(5, 7)
            val dd = raw.substring(8, 10)
            return "$dd/$mm/$yyyy"
        }
        return raw
    }

    /**
     * Formats work-report period keys (`YYYY-MM-DD` -> `dd/MM/yyyy`, `YYYY-MM` -> `MM/yyyy`)
     * so raw ISO date strings never appear in user-facing UI.
     */
    fun formatPeriodKeyVi(periodKey: String?): String {
        val raw = periodKey?.trim().orEmpty()
        if (raw.length >= 10 && raw[4] == '-' && raw[7] == '-') {
            return formatShortDateVi(raw)
        }
        if (raw.length == 7 && raw[4] == '-') {
            val yyyy = raw.substring(0, 4)
            val mm = raw.substring(5, 7)
            return "$mm/$yyyy"
        }
        return raw
    }

    private fun asSafePosInt(value: Int): Int = if (value > 0) value else 0

    // Exact §4.1–4.3 `rankHomeCards` implementation
    fun rankHomeCards(summary: HomeSummaryPayload): List<HomeRankedCard> {
        val ranked = mutableListOf<HomeRankedCard>()
        for (id in HOME_BUSINESS_CARD_IDS) {
            val status = summary.cardsStatus[id]
            val cardData = summary.businessCardData(id)
            if (status == HomeCardStatus.DISABLED || (status == null && cardData == null)) {
                continue
            }
            if (status == HomeCardStatus.DEGRADED) {
                ranked.add(
                    HomeRankedCard(
                        id = id,
                        status = HomeCardStatus.DEGRADED,
                        tier = HomeCardTier.P1,
                        quiet = false,
                        urgentCount = 0,
                        activeCount = 0,
                        priorityScore = if (id == "card_bod_0pii") 10_000 else 10
                    )
                )
                continue
            }
            if (cardData == null) continue
            if (id == "card_bod_0pii") {
                ranked.add(
                    HomeRankedCard(
                        id = id,
                        status = HomeCardStatus.OK,
                        tier = HomeCardTier.P1,
                        quiet = false,
                        urgentCount = 0,
                        activeCount = 1,
                        priorityScore = 10_000
                    )
                )
                continue
            }
            val (urgent, active, weight) = evaluateBusinessCardSignals(id, summary)
            val tier = when {
                urgent > 0 -> HomeCardTier.P0
                active > 0 -> HomeCardTier.P1
                else -> HomeCardTier.P2
            }
            ranked.add(
                HomeRankedCard(
                    id = id,
                    status = HomeCardStatus.OK,
                    tier = tier,
                    quiet = tier == HomeCardTier.P2,
                    urgentCount = urgent,
                    activeCount = active,
                    priorityScore = weight
                )
            )
        }
        return ranked.sortedWith { a, b ->
            if (a.id == "card_bod_0pii" && b.tier != HomeCardTier.P0) return@sortedWith -1
            if (b.id == "card_bod_0pii" && a.tier != HomeCardTier.P0) return@sortedWith 1
            val tierCmp = a.tier.order.compareTo(b.tier.order)
            if (tierCmp != 0) return@sortedWith tierCmp
            val scoreCmp = b.priorityScore.compareTo(a.priorityScore)
            if (scoreCmp != 0) return@sortedWith scoreCmp
            CANONICAL_HOME_CARD_ORDER.indexOf(a.id).compareTo(CANONICAL_HOME_CARD_ORDER.indexOf(b.id))
        }
    }

    private fun evaluateBusinessCardSignals(
        cardId: String,
        summary: HomeSummaryPayload
    ): Triple<Int, Int, Int> {
        return when (cardId) {
            "card_crm_operate" -> {
                val c = summary.cardCrmOperate ?: return Triple(0, 0, 0)
                val sla = asSafePosInt(c.slaBreachedCount)
                val overdue = asSafePosInt(c.overdueCount)
                val mismatchOrDispute = asSafePosInt(c.mismatchOrDisputeCount)
                val urgent = sla + overdue + mismatchOrDispute
                val active = asSafePosInt(c.dueTodayCount) +
                    asSafePosInt(c.todayAppointmentsCount) +
                    asSafePosInt(c.totalActiveCount)
                Triple(urgent, active, sla * 100 + overdue * 60 + mismatchOrDispute * 70 + active)
            }
            "card_crm_manage" -> {
                val c = summary.cardCrmManage ?: return Triple(0, 0, 0)
                val needsAssign = asSafePosInt(c.inboxNeedsAssignmentCount)
                val sla = asSafePosInt(c.inboxSlaBreachedCount)
                val reconcileAndDisputes = asSafePosInt(c.pendingReconcileCount) + asSafePosInt(c.openDisputesCount)
                val stopCare = asSafePosInt(c.stopCareProposedCount)
                val urgent = needsAssign + sla + reconcileAndDisputes + stopCare
                val active = asSafePosInt(c.commonPoolQueued) + asSafePosInt(c.vendorQueuedAvailable)
                Triple(urgent, active, needsAssign * 100 + sla * 95 + reconcileAndDisputes * 65 + stopCare * 45 + active)
            }
            "card_recruit_ops" -> {
                val c = summary.cardRecruitOps ?: return Triple(0, 0, 0)
                val pendingLoanItems = c.pendingItems.count { it.isTemporaryLoan }
                val transfer = maxOf(asSafePosInt(c.transferUnreadCount), pendingLoanItems)
                val adv = c.qldaSalaryAdvanceAttention?.let {
                    asSafePosInt(it.needsInfoCount) +
                        asSafePosInt(it.retakeRequiredCount) +
                        asSafePosInt(it.notUploadedCount)
                } ?: 0
                val cccd = asSafePosInt(c.cccdNeedsReviewCount)
                val anomalies = asSafePosInt(c.workerAttendanceAnomalies?.openCount ?: 0)
                val urgent = transfer + adv + cccd + anomalies
                val handoffs = asSafePosInt(c.crmPendingHandoffs?.actionableTotalCount ?: 0)
                val active = asSafePosInt(c.pendingConfirmationCount) + asSafePosInt(c.myOpenPostsCount) + handoffs
                Triple(urgent, active, transfer * 90 + adv * 80 + cccd * 55 + anomalies * 40 + active)
            }
            "card_manager_people" -> {
                val c = summary.cardManagerPeople ?: return Triple(0, 0, 0)
                val leave = asSafePosInt(c.leavePendingCount)
                val exp = asSafePosInt(c.explanationPendingCount)
                val reports = asSafePosInt(c.workReportPendingCount)
                val todayPendingLeave = asSafePosInt(c.todayAttendance?.pendingLeaveTodayCount ?: 0)
                val urgent = leave + exp + reports
                Triple(urgent, todayPendingLeave, leave * 75 + exp * 70 + reports * 55 + todayPendingLeave * 20)
            }
            "card_attendance_self" -> {
                val c = summary.cardAttendanceSelf ?: return Triple(0, 0, 0)
                val rejectedOrOverdue = asSafePosInt(c.myWorkReports.rejectedCount) +
                    asSafePosInt(c.myWorkReports.overdueCount)
                val active = asSafePosInt(c.myExplanations.todayEligibleMissingOrLateCount) +
                    asSafePosInt(c.myWorkReports.activeCount) +
                    asSafePosInt(c.bulletins.unreadCount) +
                    asSafePosInt(c.leave.pendingRequestsCount)
                Triple(rejectedOrOverdue, active, rejectedOrOverdue * 50 + active)
            }
            "card_partner_finance" -> {
                val c = summary.cardPartnerFinance ?: return Triple(0, 0, 0)
                val advOpen = asSafePosInt(c.salaryAdvanceAccountant?.openCount ?: 0)
                val advReview = asSafePosInt(c.salaryAdvanceAccountant?.pendingReviewCount ?: 0)
                val overdue = asSafePosInt(c.vendorFinance?.overdueEntryCount ?: 0)
                val urgent = advOpen + advReview + overdue
                val active = asSafePosInt(c.vendorFinance?.dueTodayEntryCount ?: 0) +
                    asSafePosInt(c.vendorFinance?.uninitializedVendorCount ?: 0) +
                    asSafePosInt(c.salaryAdvanceAccountant?.waitingPmCount ?: 0)
                Triple(urgent, active, (advOpen + advReview) * 80 + overdue * 60 + active)
            }
            "card_admin" -> {
                val c = summary.cardAdmin ?: return Triple(0, 0, 0)
                val maint = if (c.maintenance.biEnabled || c.maintenance.portalEnabled) 1 else 0
                val holds = asSafePosInt(c.openReviewHoldsCount)
                val cccd = asSafePosInt(c.cccdNeedsReviewCount)
                val unlinked = asSafePosInt(c.unlinkedActiveUsersCount)
                Triple(maint + holds + cccd, unlinked, maint * 90 + holds * 55 + cccd * 40 + unlinked)
            }
            "card_bod_0pii" -> Triple(0, 1, 10_000)
            else -> Triple(0, 0, 0)
        }
    }

    // Exact §5.3 deterministic non-PII storage key (`bi:home-ql:v1:<16-hex>`)
    fun buildQuickLaunchStorageKey(appUserId: String): String {
        var h1 = 0x811c9dc5.toInt()
        var h2 = 0x9e3779b9.toInt()
        val input = "bi-home-ql:$appUserId"
        for (i in input.indices) {
            val c = input[i].code
            h1 = (h1 xor c) * 0x01000193
            h2 = (h2 xor (c + i)) * 0x85ebca6b.toInt()
        }
        val d1 = h1.toUInt().toString(16).padStart(8, '0')
        val d2 = h2.toUInt().toString(16).padStart(8, '0')
        return "bi:home-ql:v1:$d1$d2"
    }

    fun isCatalogEntryAllowedByCapabilities(
        entryId: String,
        caps: HomeCapabilitiesSummary,
        isCrmAvailable: Boolean = true
    ): Boolean {
        return when (entryId) {
            "direct-entry" -> caps.canDirectEntry
            "crm-leads" -> isCrmAvailable && caps.canOperateCrm
            "crm-inbox" -> isCrmAvailable && (caps.canOperateCrm || caps.canManageCrm)
            "salary-advances" -> caps.isProjectManager || caps.isProjectAccountant || caps.isBod || caps.isFullAdmin
            "worker-operations" -> caps.canDirectEntry || caps.isProjectManager || caps.allowedWorkerTabs.isNotEmpty()
            "recruitment-posts" -> caps.canDirectEntry || caps.isProjectManager || caps.isFullAdmin || caps.isBod
            "cccd-review" -> caps.canDirectEntry || caps.isFullAdmin || caps.isBod
            "worker-attendance-report" -> caps.isProjectManager || caps.isFullAdmin || caps.isBod
            "crm-management" -> isCrmAvailable && (caps.canManageCrm || caps.canResolveCrmDisputes || caps.canViewCrmBodAnalytics)
            "leave-approvals" -> caps.canApproveLeaveAndExplanations
            "attendance-report" -> caps.canViewAttendanceReport
            "work-report-reviews" -> caps.canReviewWorkReports
            "finance" -> caps.canViewVendorFinance
            "finance-reports" -> caps.canViewVendorFinance
            "dashboard" -> false // Hard-blocked: OverviewModeSwitcher handles Báo cáo chuyên sâu
            "crm-today" -> false // Hard-blocked retired identifier
            "work-report-analytics" -> caps.isBod || caps.isFullAdmin
            "work-reports" -> caps.hasWorkReportObligations
            "leave" -> caps.canAccessLeave
            "attendance-explanations" -> caps.canAccessLeave
            "bulletins" -> true
            "my-assets" -> true
            "admin-users" -> caps.canViewAdmin || caps.isFullAdmin
            "admin-permission-groups" -> caps.canViewAdmin || caps.isFullAdmin
            "admin-settings-appearance" -> caps.canViewAdmin || caps.isFullAdmin
            else -> false
        }
    }

    fun filterZeroLeakEntries(
        caps: HomeCapabilitiesSummary,
        isCrmAvailable: Boolean = true
    ): List<QuickLaunchCatalogEntry> {
        return QUICK_LAUNCH_CATALOG.filter { entry ->
            val cleanBasePath = entry.webPath.substringBefore('?')
            entry.webPath !in FORBIDDEN_QUICK_LAUNCH_PATHS &&
                cleanBasePath !in FORBIDDEN_QUICK_LAUNCH_PATHS &&
                isCatalogEntryAllowedByCapabilities(entry.entryId, caps, isCrmAvailable)
        }
    }

    fun computeQuickLaunchDecayedScore(score: Double, elapsedMs: Long): Double {
        if (!score.isFinite() || score <= 0.0) return 0.0
        if (elapsedMs <= 0L) return score
        val daysElapsed = elapsedMs.toDouble() / MS_PER_DAY
        return score * 0.5.pow(daysElapsed / QUICK_LAUNCH_HALF_LIFE_DAYS)
    }

    fun recordQuickLaunchVisit(
        usageMap: Map<String, QuickLaunchUsageRecord>,
        entryId: String,
        nowMs: Long
    ): Map<String, QuickLaunchUsageRecord> {
        val cleanId = entryId.trim()
        if (cleanId.isEmpty()) return usageMap
        val existing = usageMap[cleanId]
        if (existing != null && existing.t > 0L && (nowMs - existing.t) < QUICK_LAUNCH_DEDUPE_WINDOW_MS) {
            return usageMap
        }
        val decayed = if (existing != null) {
            computeQuickLaunchDecayedScore(existing.s, (nowMs - existing.t).coerceAtLeast(0L))
        } else {
            0.0
        }
        val rounded = ((decayed + 1.0) * 10_000.0).roundToLong() / 10_000.0
        val updated = LinkedHashMap(usageMap)
        updated[cleanId] = QuickLaunchUsageRecord(s = rounded, t = nowMs)
        return updated
    }

    fun toggleQuickLaunchPin(
        pinnedIds: List<String>,
        entryId: String,
        allowedEntryIds: Set<String>,
        maxPins: Int = HOME_QUICK_LAUNCH_MAX_PINS
    ): List<String> {
        val cleanExisting = pinnedIds.filter { it in allowedEntryIds }.distinct().take(maxPins)
        if (entryId !in allowedEntryIds) return cleanExisting
        return if (entryId in cleanExisting) {
            cleanExisting.filterNot { it == entryId }
        } else if (cleanExisting.size >= maxPins) {
            cleanExisting
        } else {
            cleanExisting + entryId
        }
    }

    fun resolveQuickLaunchSlots(
        capabilities: HomeCapabilitiesSummary,
        storedState: QuickLaunchStoredState,
        activeCardIds: List<String>,
        nowMs: Long,
        isCrmAvailable: Boolean = true,
        maxSlots: Int = HOME_QUICK_LAUNCH_MAX_SLOTS,
        maxPins: Int = HOME_QUICK_LAUNCH_MAX_PINS
    ): List<QuickLaunchResolvedSlot> {
        val allowedList = filterZeroLeakEntries(capabilities, isCrmAvailable)
        val allowedMap = allowedList.associateBy { it.entryId }
        val result = mutableListOf<QuickLaunchResolvedSlot>()
        val picked = HashSet<String>()

        // Step 1: Pinned (up to 2)
        val effectivePins = storedState.pinnedIds
            .filter { it in allowedMap }
            .distinct()
            .take(maxPins)
        for (pinId in effectivePins) {
            if (result.size >= maxSlots) break
            val entry = allowedMap[pinId] ?: continue
            if (picked.add(pinId)) {
                result.add(
                    QuickLaunchResolvedSlot(
                        entry = entry,
                        source = QuickLaunchSlotSource.PINNED,
                        pinned = true,
                        score = 0.0
                    )
                )
            }
        }

        // Step 2: Recent (> 0.01 decayed score)
        data class RecentCandidate(val id: String, val decayed: Double, val lastTs: Long)
        val recents = storedState.usageMap.entries.mapNotNull { (id, rec) ->
            if (id !in allowedMap || id in picked) return@mapNotNull null
            val decayed = computeQuickLaunchDecayedScore(rec.s, (nowMs - rec.t).coerceAtLeast(0L))
            if (decayed > 0.01) RecentCandidate(id, decayed, rec.t) else null
        }.sortedWith { a, b ->
            val scoreCmp = b.decayed.compareTo(a.decayed)
            if (scoreCmp != 0) return@sortedWith scoreCmp
            val tsCmp = b.lastTs.compareTo(a.lastTs)
            if (tsCmp != 0) return@sortedWith tsCmp
            a.id.compareTo(b.id)
        }
        for (cand in recents) {
            if (result.size >= maxSlots) break
            val entry = allowedMap[cand.id] ?: continue
            if (picked.add(cand.id)) {
                result.add(
                    QuickLaunchResolvedSlot(
                        entry = entry,
                        source = QuickLaunchSlotSource.RECENT,
                        pinned = false,
                        score = cand.decayed
                    )
                )
            }
        }

        // Step 3: Active-card cold_start
        for (cardId in activeCardIds) {
            if (result.size >= maxSlots) break
            val candidates = QUICK_LAUNCH_COLD_START_BY_CARD[cardId].orEmpty()
            for (entryId in candidates) {
                if (result.size >= maxSlots) break
                val entry = allowedMap[entryId] ?: continue
                if (picked.add(entryId)) {
                    result.add(
                        QuickLaunchResolvedSlot(
                            entry = entry,
                            source = QuickLaunchSlotSource.COLD_START,
                            pinned = false,
                            score = 0.0
                        )
                    )
                }
            }
        }

        // Step 4: Global catalog fallback sorted by defaultOrder 1..23
        for (entry in allowedList.sortedBy { it.defaultOrder }) {
            if (result.size >= maxSlots) break
            if (picked.add(entry.entryId)) {
                result.add(
                    QuickLaunchResolvedSlot(
                        entry = entry,
                        source = QuickLaunchSlotSource.COLD_START,
                        pinned = false,
                        score = 0.0
                    )
                )
            }
        }

        return result
    }

    fun parseQuickLaunchStoredState(rawJson: String?): QuickLaunchStoredState {
        if (rawJson.isNullOrBlank()) return QuickLaunchStoredState()
        val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return QuickLaunchStoredState()
        val pins = mutableListOf<String>()
        val pinArr = obj.optJSONArray("pinnedIds")
        if (pinArr != null) {
            for (i in 0 until pinArr.length()) {
                val id = pinArr.optString(i, "").trim()
                if (id.isNotEmpty() && id !in pins && pins.size < HOME_QUICK_LAUNCH_MAX_PINS) {
                    pins.add(id)
                }
            }
        }
        val usage = LinkedHashMap<String, QuickLaunchUsageRecord>()
        val usageObj = obj.optJSONObject("usageMap")
        if (usageObj != null) {
            val keys = usageObj.keys()
            while (keys.hasNext()) {
                val key = keys.next().trim()
                val recObj = usageObj.optJSONObject(key) ?: continue
                val s = recObj.optDouble("s", 0.0)
                val t = recObj.optLong("t", 0L)
                if (key.isNotEmpty() && s.isFinite() && s > 0.0 && t > 0L) {
                    usage[key] = QuickLaunchUsageRecord(s = s, t = t)
                }
            }
        }
        return QuickLaunchStoredState(pinnedIds = pins, usageMap = usage)
    }

    fun serializeQuickLaunchStoredState(state: QuickLaunchStoredState): String {
        val root = JSONObject()
        val pinArr = JSONArray()
        state.pinnedIds.distinct().take(HOME_QUICK_LAUNCH_MAX_PINS).forEach { pinArr.put(it) }
        root.put("pinnedIds", pinArr)
        val usageObj = JSONObject()
        state.usageMap.forEach { (id, rec) ->
            if (id.isNotBlank() && rec.s.isFinite() && rec.s > 0.0 && rec.t > 0L) {
                usageObj.put(
                    id,
                    JSONObject().put("s", rec.s).put("t", rec.t)
                )
            }
        }
        root.put("usageMap", usageObj)
        return root.toString()
    }

    private val ISO_INSTANT_REGEX = Regex(
        "^(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2}):(\\d{2})(?:\\.(\\d{1,9}))?(Z|[+-]\\d{2}:?\\d{2})$",
        RegexOption.IGNORE_CASE
    )

    internal fun parseIsoInstantMillisOrNull(iso: String?): Long? {
        val m = ISO_INSTANT_REGEX.matchEntire(iso?.trim().orEmpty()) ?: return null
        return runCatching {
            val year = m.groupValues[1].toInt()
            val month = m.groupValues[2].toInt() - 1
            val day = m.groupValues[3].toInt()
            val hour = m.groupValues[4].toInt()
            val min = m.groupValues[5].toInt()
            val sec = m.groupValues[6].toInt()
            val frac = m.groupValues[7].padEnd(3, '0').take(3).toIntOrNull() ?: 0
            val tzRaw = m.groupValues[8].uppercase(Locale.ROOT)
            val offsetMs = if (tzRaw == "Z") {
                0
            } else {
                val sign = if (tzRaw.startsWith("-")) -1 else 1
                val digits = tzRaw.drop(1).replace(":", "")
                val oh = digits.take(2).toInt()
                val om = digits.drop(2).take(2).toInt()
                sign * ((oh * 60 + om) * 60_000)
            }
            val cal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
                isLenient = false
                set(year, month, day, hour, min, sec)
                set(Calendar.MILLISECOND, frac)
            }
            cal.timeInMillis - offsetMs
        }.getOrNull()
    }

    fun parseIsoInstantMillisOrNow(iso: String?, fallbackNowMs: Long = System.currentTimeMillis()): Long {
        return parseIsoInstantMillisOrNull(iso) ?: fallbackNowMs
    }

    /**
     * Parses `GET /api/home/summary` response `{ "ok": true, "data": HomeSummaryPayload }`.
     * Returns `null` safely if `data` is missing or is an empty/legacy test stub `{}` / `[]`.
     */
    fun parseHomeSummaryOrNull(rootJson: JSONObject): HomeSummaryPayload? {
        if (!rootJson.optBoolean("ok", false)) return null
        val data = rootJson.optJSONObject("data") ?: return null
        val actorObj = data.optJSONObject("actor") ?: return null
        val capsObj = data.optJSONObject("capabilities") ?: return null
        val statusObj = data.optJSONObject("cards_status") ?: return null

        val actor = HomeActorSummary(
            appUserId = actorObj.optString("app_user_id", "").trim(),
            displayName = actorObj.optString("display_name", "").trim(),
            personId = actorObj.optNullString("person_id"),
            recruiterId = actorObj.optNullString("recruiter_id"),
            employeeCode = actorObj.optNullString("employee_code")
        )
        if (actor.appUserId.isEmpty()) return null

        val capabilities = HomeCapabilitiesSummary(
            hasRecruitmentReportingScope = capsObj.optBoolean("has_recruitment_reporting_scope", false),
            recruitmentReportingAudience = capsObj.optNullString("recruitment_reporting_audience"),
            isFullAdmin = capsObj.optBoolean("is_full_admin", false),
            isBod = capsObj.optBoolean("is_bod", false),
            canOperateCrm = capsObj.optBoolean("can_operate_crm", false),
            canManageCrm = capsObj.optBoolean("can_manage_crm", false),
            canAdminCrm = capsObj.optBoolean("can_admin_crm", false),
            canViewCrmBodAnalytics = capsObj.optBoolean("can_view_crm_bod_analytics", false),
            canDirectEntry = capsObj.optBoolean("can_direct_entry", false),
            isProjectManager = capsObj.optBoolean("is_project_manager", false),
            isProjectAccountant = capsObj.optBoolean("is_project_accountant", false),
            canApproveLeaveAndExplanations = capsObj.optBoolean("can_approve_leave_and_explanations", false),
            canReviewWorkReports = capsObj.optBoolean("can_review_work_reports", false),
            canViewAttendanceReport = capsObj.optBoolean("can_view_attendance_report", false),
            canViewLeaveAdmin = capsObj.optBoolean("can_view_leave_admin", false),
            canViewVendorFinance = capsObj.optBoolean("can_view_vendor_finance", false),
            canViewVendorFinanceAll = capsObj.optBoolean("can_view_vendor_finance_all", false),
            canRecordVendorFinance = capsObj.optBoolean("can_record_vendor_finance", false),
            canReconcileVendorFinance = capsObj.optBoolean("can_reconcile_vendor_finance", false),
            canViewBod0Pii = capsObj.optBoolean("can_view_bod_0pii", false),
            canViewAdmin = capsObj.optBoolean("can_view_admin", false),
            hasWorkReportObligations = capsObj.optBoolean("has_work_report_obligations", false),
            canAccessLeave = capsObj.optBoolean("can_access_leave", false),
            allowedWorkerTabs = ActorContractParser.parseAllowedWorkerTabs(capsObj.opt("allowed_worker_tabs")),
            canResolveCrmDisputes = capsObj.optBoolean("can_resolve_crm_disputes", false)
        )

        val statusMap = LinkedHashMap<String, HomeCardStatus>()
        val statusKeys = statusObj.keys()
        while (statusKeys.hasNext()) {
            val k = statusKeys.next()
            HomeCardStatus.fromRaw(statusObj.optString(k, ""))?.let { statusMap[k] = it }
        }

        val profileBanner = data.optJSONObject("profile_banner")?.let { b ->
            HomeProfileBanner(
                profileState = b.optString("profile_state", "LINKED"),
                readOnly = b.optBoolean("read_only", true),
                href = b.optString("href", "/profile").ifBlank { "/profile" },
                missingFields = b.optStringList("missing_fields"),
                missingCount = b.optInt("missing_count", 0).coerceAtLeast(0),
                isComplete = b.optBoolean("is_complete", false),
                personId = b.optNullString("person_id"),
                employeeCode = b.optNullString("employee_code"),
                jobTitle = b.optNullString("job_title")
            )
        }

        return HomeSummaryPayload(
            generatedAt = data.optString("generated_at", ""),
            todayVn = data.optString("today_vn", ""),
            actor = actor,
            capabilities = capabilities,
            cardsStatus = statusMap,
            profileBanner = profileBanner,
            cardCrmOperate = data.optJSONObject("card_crm_operate")?.let(::parseCardCrmOperate),
            cardCrmManage = data.optJSONObject("card_crm_manage")?.let(::parseCardCrmManage),
            cardRecruitOps = data.optJSONObject("card_recruit_ops")?.let(::parseCardRecruitOps),
            cardManagerPeople = data.optJSONObject("card_manager_people")?.let(::parseCardManagerPeople),
            cardAttendanceSelf = data.optJSONObject("card_attendance_self")?.let(::parseCardAttendanceSelf),
            cardPartnerFinance = data.optJSONObject("card_partner_finance")?.let(::parseCardPartnerFinance),
            cardAdmin = data.optJSONObject("card_admin")?.let(::parseCardAdmin),
            cardBod0Pii = data.optJSONObject("card_bod_0pii")?.let(::parseCardBod0Pii),
            myAssetsSummary = AssetHoldingsContract.parseMyAssetsSummaryOrNull(data.optJSONObject("my_assets_summary"))
        )
    }

    /**
     * Parses `GET /api/hrp-profiles/me` response `{ "ok": true, "profile": HrpProfilePayload }` (top-level `profile`, NOT `data`!).
     */
    fun parseHrpProfileOrNull(rootJson: JSONObject): HrpProfilePayload? {
        if (!rootJson.optBoolean("ok", false)) return null
        val profile = rootJson.optJSONObject("profile") ?: return null
        val person = profile.optJSONObject("person")?.let { p ->
            HrpProfilePersonSummary(
                personId = p.optString("person_id", ""),
                employeeCode = p.optString("employee_code", ""),
                fullName = p.optString("full_name", ""),
                status = p.optString("status", "ACTIVE"),
                joinedOn = p.optNullString("joined_on"),
                phone = p.optNullString("phone"),
                contactEmail = p.optNullString("contact_email"),
                address = p.optNullString("address"),
                jobTitle = p.optNullString("job_title"),
                missingFields = p.optStringList("missing_fields"),
                version = p.optInt("version", 1).coerceAtLeast(1)
            )
        }
        val empDates = profile.optJSONObject("employment_dates")
        val account = profile.optJSONObject("account")
        val org = profile.optJSONObject("organization_and_projects")
        val activeDeptName = org?.optJSONObject("active_department")?.optNullString("name")
        val businessRoles = org?.optStringList("business_roles").orEmpty()
        val authzGroupNames = org?.optJSONArray("app_authz_groups").mapObjects { g ->
            g.optString("group_name", "").trim()
        }.filter { it.isNotEmpty() }
        val managedProjectNames = org?.optJSONArray("project_manager_assignments").mapObjects { pm ->
            if (pm.optBoolean("is_current", true)) pm.optString("project_name", "").trim() else ""
        }.filter { it.isNotEmpty() }
        val alw = profile.optJSONObject("attendance_leave_work")
        val leaveAvail = alw?.optJSONObject("leave")?.optJSONObject("balance")?.let {
            if (it.has("available_units")) it.optInt("available_units", 0) else null
        }
        val checkinDays = alw?.optJSONObject("attendance")?.let {
            if (it.has("period_checkin_days_count")) it.optInt("period_checkin_days_count", 0) else null
        }
        val hiredCount = profile.optJSONObject("recruitment_kpi")?.let {
            if (it.has("hired_confirmed_count")) it.optInt("hired_confirmed_count", 0) else null
        }
        return HrpProfilePayload(
            profileState = profile.optString("profile_state", "LINKED"),
            viewerMode = profile.optString("viewer_mode", "SELF"),
            canEditFields = profile.optBoolean("can_edit_fields", false),
            guidance = profile.optNullString("guidance"),
            person = person,
            joinedOn = empDates?.optNullString("joined_on") ?: person?.joinedOn,
            leaveWorkStartDate = empDates?.optNullString("leave_work_start_date"),
            leaveOfficialEffectiveDate = empDates?.optNullString("leave_official_effective_date"),
            leaveEmploymentStatus = empDates?.optString("leave_employment_status", "UNCONFIGURED").orEmpty(),
            accountLoginId = account?.optNullString("login_id"),
            accountDisplayName = account?.optNullString("display_name"),
            activeDepartmentName = activeDeptName,
            businessRoles = businessRoles,
            authzGroupNames = authzGroupNames,
            managedProjectNames = managedProjectNames,
            leaveAvailableUnits = leaveAvail,
            periodCheckinDaysCount = checkinDays,
            hiredConfirmedCount = hiredCount
        )
    }

    private val PROFILE_PHONE_REGEX = Regex("^[0-9+() .-]+$")
    private val PROFILE_EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PROFILE_CTRL_REGEX = Regex("[\\u0000-\\u001F\\u007F]")
    const val DEFAULT_SELF_PROFILE_PATCH_REASON = "Tự cập nhật thông tin cá nhân"

    fun validateProfileSelfEdit(
        phoneInput: String,
        contactEmailInput: String,
        addressInput: String,
        jobTitleInput: String,
        reasonInput: String = ""
    ): HrpProfileSelfEditValidation {
        val phone = phoneInput.trim().takeIf { it.isNotEmpty() }
        val contactEmail = contactEmailInput.trim().takeIf { it.isNotEmpty() }
        val address = addressInput.trim().takeIf { it.isNotEmpty() }
        val jobTitle = jobTitleInput.trim().takeIf { it.isNotEmpty() }
        val reason = reasonInput.trim().ifEmpty { DEFAULT_SELF_PROFILE_PATCH_REASON }

        if (jobTitle != null) {
            if (jobTitle.length > 120 || PROFILE_CTRL_REGEX.containsMatchIn(jobTitle)) {
                return HrpProfileSelfEditValidation.Invalid("Bio cá nhân tối đa 120 ký tự và không chứa ký tự điều khiển.")
            }
        }
        if (phone != null) {
            val digitCount = phone.count { it.isDigit() }
            if (phone.length < 8 || phone.length > 32 || digitCount < 8 ||
                !PROFILE_PHONE_REGEX.matches(phone) || PROFILE_CTRL_REGEX.containsMatchIn(phone)
            ) {
                return HrpProfileSelfEditValidation.Invalid("Số điện thoại cần tối thiểu 8 chữ số và chỉ gồm số, dấu +, -, (), khoảng trắng.")
            }
        }
        if (contactEmail != null) {
            if (contactEmail.length < 3 || contactEmail.length > 254 ||
                !PROFILE_EMAIL_REGEX.matches(contactEmail) || PROFILE_CTRL_REGEX.containsMatchIn(contactEmail)
            ) {
                return HrpProfileSelfEditValidation.Invalid("Email liên hệ không đúng định dạng.")
            }
        }
        if (address != null) {
            if (address.length > 400 || PROFILE_CTRL_REGEX.containsMatchIn(address)) {
                return HrpProfileSelfEditValidation.Invalid("Địa chỉ tối đa 400 ký tự và không chứa ký tự điều khiển.")
            }
        }
        if (reason.length > 500) {
            return HrpProfileSelfEditValidation.Invalid("Lý do cập nhật tối đa 500 ký tự.")
        }
        return HrpProfileSelfEditValidation.Valid(
            HrpProfileSelfEditNormalized(
                phone = phone,
                contactEmail = contactEmail,
                address = address,
                jobTitle = jobTitle,
                reason = reason
            )
        )
    }

    fun parseHrpProfilePatchResultOrNull(rootJson: JSONObject): HrpProfilePatchResult? {
        if (!rootJson.optBoolean("ok", false)) return null
        val personId = rootJson.optString("person_id", "").trim()
        val version = rootJson.optInt("version", 0)
        val updatedAt = rootJson.optString("updated_at", "").trim()
        val auditEventId = rootJson.optString("audit_event_id", "").trim()
        if (personId.isEmpty() || version < 1) return null
        return HrpProfilePatchResult(
            replayed = rootJson.optBoolean("replayed", false),
            personId = personId,
            version = version,
            phone = rootJson.optNullString("phone"),
            contactEmail = rootJson.optNullString("contact_email"),
            address = rootJson.optNullString("address"),
            jobTitle = rootJson.optNullString("job_title"),
            updatedAt = updatedAt,
            auditEventId = auditEventId
        )
    }

    private fun parseCardCrmOperate(obj: JSONObject): HomeCardCrmOperate {
        return HomeCardCrmOperate(
            scopeMode = obj.optString("scope_mode", "MINE"),
            overdueCount = obj.optInt("overdue_count", 0),
            dueTodayCount = obj.optInt("due_today_count", 0),
            todayAppointmentsCount = obj.optInt("today_appointments_count", 0),
            slaBreachedCount = obj.optInt("sla_breached_count", 0),
            totalActiveCount = obj.optInt("total_active_count", 0),
            items = obj.optJSONArray("items").mapObjects { item ->
                HomeCrmOperateItem(
                    careCycleId = item.optString("care_cycle_id", ""),
                    contactId = item.optString("contact_id", ""),
                    fullName = item.optString("full_name", ""),
                    primaryPhone = item.optNullString("primary_phone"),
                    stage = item.optString("stage", "NEW"),
                    latestSourceChannel = item.optString("latest_source_channel", "MANUAL"),
                    assignmentOrigin = item.optNullString("assignment_origin"),
                    protectionKind = item.optNullString("protection_kind"),
                    protectionExpiresAt = item.optNullString("protection_expires_at"),
                    stopCareProposed = item.optBoolean("stop_care_proposed", false),
                    stopCareProposedAt = item.optNullString("stop_care_proposed_at"),
                    lastContactAt = item.optNullString("last_contact_at"),
                    nextActionDueAt = item.optNullString("next_action_due_at"),
                    hasNewInboundTouch = item.optBoolean("has_new_inbound_touch", false),
                    targetProjectId = item.optNullString("target_project_id"),
                    targetProjectName = item.optNullString("target_project_name"),
                    version = item.optInt("version", 1).coerceAtLeast(1)
                )
            },
            inboxItems = obj.optJSONArray("inbox_items").mapObjects { conv ->
                HomeCrmOperateInboxItem(
                    conversationId = conv.optString("conversation_id", ""),
                    channelKind = conv.optString("channel_kind", "ZALO_OA"),
                    externalDisplayName = conv.optNullString("external_display_name"),
                    contactFullName = conv.optNullString("contact_full_name"),
                    primaryPhone = conv.optNullString("primary_phone"),
                    slaBreached = conv.optBoolean("sla_breached", false),
                    unreadCount = conv.optInt("unread_count", 0),
                    waitingAgentReplySince = conv.optNullString("waiting_agent_reply_since"),
                    lastMessagePreview = conv.optNullString("last_message_preview"),
                    lastMessageAt = conv.optNullString("last_message_at"),
                    careCycleId = conv.optNullString("care_cycle_id")
                )
            },
            managedProjectAppointments = obj.optJSONArray("managed_project_appointments").mapObjects { appt ->
                HomeCrmManagedProjectAppointment(
                    appointmentId = appt.optString("appointment_id", ""),
                    careCycleId = appt.optString("care_cycle_id", ""),
                    contactId = appt.optString("contact_id", ""),
                    fullName = appt.optString("full_name", ""),
                    phoneNormalized = appt.optNullString("phone_normalized"),
                    workerCode = appt.optNullString("worker_code"),
                    scheduledAt = appt.optString("scheduled_at", ""),
                    projectId = appt.optNullString("project_id"),
                    projectName = appt.optNullString("project_name"),
                    assignedAppUserId = appt.optNullString("assigned_app_user_id"),
                    assignedDisplayName = appt.optNullString("assigned_display_name"),
                    locationText = appt.optNullString("location_text")
                )
            },
            mismatchOrDisputeCount = obj.optInt("mismatch_or_dispute_count", 0).coerceAtLeast(0),
            disputeAttentionItems = obj.optJSONArray("dispute_attention_items").mapObjects { d ->
                HomeCrmAdvisorDisputeAttentionItem(
                    itemKind = d.optString("item_kind", "INTAKE_MISMATCH"),
                    disputeId = d.optNullString("dispute_id"),
                    careCycleId = d.optNullString("care_cycle_id"),
                    entryId = d.optNullString("entry_id"),
                    workerCode = d.optNullString("worker_code"),
                    employeeCode = d.optNullString("employee_code"),
                    fullName = d.optString("full_name", ""),
                    projectName = d.optNullString("project_name"),
                    targetProjectName = d.optNullString("target_project_name"),
                    actualRecruiterName = d.optNullString("actual_recruiter_name"),
                    qldaResponseStatus = d.optNullString("qlda_response_status"),
                    qldaResponseNote = d.optNullString("qlda_response_note"),
                    reason = d.optNullString("reason"),
                    createdAt = d.optString("created_at", "")
                )
            }
        )
    }

    private fun parseCardCrmManage(obj: JSONObject): HomeCardCrmManage {
        return HomeCardCrmManage(
            commonPoolQueued = obj.optInt("common_pool_queued", 0),
            vendorQueuedAvailable = obj.optInt("vendor_queued_available", 0),
            stopCareProposedCount = obj.optInt("stop_care_proposed_count", 0),
            pendingReconcileCount = obj.optInt("pending_reconcile_count", 0),
            openDisputesCount = obj.optInt("open_disputes_count", 0),
            inboxNeedsAssignmentCount = obj.optInt("inbox_needs_assignment_count", 0),
            inboxSlaBreachedCount = obj.optInt("inbox_sla_breached_count", 0),
            reconcileItems = obj.optJSONArray("reconcile_items").mapObjects { item ->
                HomeCrmManageReconcileItem(
                    conversionId = item.optString("conversion_id", ""),
                    careCycleId = item.optString("care_cycle_id", ""),
                    fullName = item.optString("full_name", ""),
                    targetProjectId = item.optNullString("target_project_id"),
                    targetProjectName = item.optNullString("target_project_name"),
                    matchTier = item.optString("match_tier", ""),
                    createdAt = item.optString("created_at", "")
                )
            },
            unassignedInboxItems = obj.optJSONArray("unassigned_inbox_items").mapObjects { conv ->
                HomeCrmManageUnassignedInboxItem(
                    conversationId = conv.optString("conversation_id", ""),
                    channelKind = conv.optString("channel_kind", "ZALO_OA"),
                    externalDisplayName = conv.optNullString("external_display_name"),
                    contactFullName = conv.optNullString("contact_full_name"),
                    slaBreached = conv.optBoolean("sla_breached", false),
                    waitingAgentReplySince = conv.optNullString("waiting_agent_reply_since"),
                    lastMessageAt = conv.optNullString("last_message_at")
                )
            },
            resolverOnlyMode = obj.optBoolean("resolver_only_mode", false),
            openDisputeItems = obj.optJSONArray("open_dispute_items").mapObjects { d ->
                HomeCrmManageOpenDisputeItem(
                    disputeId = d.optString("dispute_id", ""),
                    careCycleId = d.optNullString("care_cycle_id"),
                    entryId = d.optString("entry_id", ""),
                    workerCode = d.optNullString("worker_code"),
                    employeeCode = d.optString("employee_code", ""),
                    fullName = d.optString("full_name", ""),
                    projectName = d.optNullString("project_name"),
                    claimantDisplayName = d.optString("claimant_display_name", ""),
                    liveEntryRecruiterName = d.optNullString("live_entry_recruiter_name"),
                    qldaResponseStatus = d.optString("qlda_response_status", "PENDING"),
                    qldaResponseNote = d.optNullString("qlda_response_note"),
                    reason = d.optString("reason", ""),
                    version = d.optInt("version", 1).coerceAtLeast(1),
                    createdAt = d.optString("created_at", "")
                )
            }
        )
    }

    private fun parseCardRecruitOps(obj: JSONObject): HomeCardRecruitOps {
        return HomeCardRecruitOps(
            isProjectManager = obj.optBoolean("is_project_manager", false),
            myHiredWeekCount = obj.optInt("my_hired_week_count", 0),
            myHiredMonthCount = obj.optInt("my_hired_month_count", 0),
            pendingConfirmationCount = obj.optInt("pending_confirmation_count", 0),
            cccdNeedsReviewCount = obj.optInt("cccd_needs_review_count", 0),
            openPostsCount = obj.optInt("open_posts_count", 0),
            myOpenPostsCount = obj.optInt("my_open_posts_count", 0),
            transferUnreadCount = obj.optInt("transfer_unread_count", 0),
            pendingItems = obj.optJSONArray("pending_items").mapObjects { item ->
                HomeRecruitOpsPendingItem(
                    entryId = item.optString("entry_id", ""),
                    employeeCode = item.optString("employee_code", ""),
                    workerName = item.optString("worker_name", ""),
                    projectId = item.optString("project_id", ""),
                    projectName = item.optNullString("project_name"),
                    issueKind = item.optString("issue_kind", "PENDING_CONFIRMATION"),
                    notificationId = item.optNullString("notification_id"),
                    firstWorkDate = item.optNullString("first_work_date"),
                    sourceProjectName = item.optNullString("source_project_name"),
                    targetEntryId = item.optNullString("target_entry_id"),
                    targetProjectId = item.optNullString("target_project_id"),
                    targetProjectName = item.optNullString("target_project_name"),
                    notificationKind = item.optNullString("notification_kind"),
                    deepLinkPath = item.optNullString("deep_link_path")
                )
            },
            qldaSalaryAdvanceAttention = obj.optJSONObject("qlda_salary_advance_attention")?.let { sa ->
                HomeQldaSalaryAdvanceAttention(
                    needsInfoCount = sa.optInt("needs_info_count", 0),
                    retakeRequiredCount = sa.optInt("retake_required_count", 0),
                    notUploadedCount = sa.optInt("not_uploaded_count", 0),
                    items = sa.optJSONArray("items").mapObjects { item ->
                        HomeQldaSalaryAdvanceAttentionItem(
                            requestId = item.optString("request_id", ""),
                            projectId = item.optString("project_id", ""),
                            projectName = item.optNullString("project_name"),
                            workerName = item.optString("worker_name", ""),
                            requestedAmountVnd = item.optLong("requested_amount_vnd", 0L),
                            requestState = item.optString("request_state", ""),
                            evidenceReviewState = item.optString("evidence_review_state", ""),
                            paymentMethod = item.optNullString("payment_method"),
                            version = item.optInt("version", 1)
                        )
                    }
                )
            },
            workerAttendanceAnomalies = obj.optJSONObject("worker_attendance_anomalies")?.let { wa ->
                HomeWorkerAttendanceAnomalies(
                    openCount = wa.optInt("open_count", 0),
                    missingCheckoutCount = wa.optInt("missing_checkout_count", 0),
                    projectChangedMidShiftCount = wa.optInt("project_changed_mid_shift_count", 0)
                )
            },
            crmPendingHandoffs = obj.optJSONObject("crm_pending_handoffs")?.let { handoffsObj ->
                CrmContract.parsePendingHandoffsResponse(JSONObject().put("ok", true).put("data", handoffsObj))
            }
        )
    }

    private fun parseCardManagerPeople(obj: JSONObject): HomeCardManagerPeople {
        return HomeCardManagerPeople(
            canApproveLeave = obj.optBoolean("can_approve_leave", false),
            canApproveExplanations = obj.optBoolean("can_approve_explanations", false),
            canReviewWorkReports = obj.optBoolean("can_review_work_reports", false),
            canViewAttendanceReport = obj.optBoolean("can_view_attendance_report", false),
            canViewLeaveAdmin = obj.optBoolean("can_view_leave_admin", false),
            leavePendingCount = obj.optInt("leave_pending_count", 0),
            leavePendingItems = obj.optJSONArray("leave_pending_items").mapObjects { item ->
                HomeManagerLeaveItem(
                    requestId = item.optString("request_id", ""),
                    employeeName = item.optString("employee_name", ""),
                    employeeCode = item.optNullString("employee_code"),
                    requestedUnits = item.optInt("requested_units", 0),
                    payTreatment = item.optString("pay_treatment", ""),
                    startDate = item.optNullString("start_date"),
                    endDate = item.optNullString("end_date"),
                    submittedAt = item.optString("submitted_at", ""),
                    rowVersion = item.optInt("row_version", 1)
                )
            },
            explanationPendingCount = obj.optInt("explanation_pending_count", 0),
            explanationPendingItems = obj.optJSONArray("explanation_pending_items").mapObjects { item ->
                HomeManagerExplanationItem(
                    explanationId = item.optString("explanation_id", ""),
                    employeeName = item.optString("employee_name", ""),
                    employeeCode = item.optNullString("employee_code"),
                    businessDate = item.optString("business_date", ""),
                    slotCode = item.optString("slot_code", ""),
                    slotLabel = item.optString("slot_label", ""),
                    targetTime = item.optString("target_time", ""),
                    originalSlotStatus = item.optString("original_slot_status", ""),
                    submittedAt = item.optString("submitted_at", ""),
                    rowVersion = item.optInt("row_version", 1)
                )
            },
            workReportPendingCount = obj.optInt("work_report_pending_count", 0),
            workReportPendingItems = obj.optJSONArray("work_report_pending_items").mapObjects { item ->
                HomeManagerWorkReportItem(
                    obligationId = item.optString("obligation_id", ""),
                    submissionId = item.optString("submission_id", ""),
                    templateName = item.optString("template_name", ""),
                    assigneeName = item.optString("assignee_name", ""),
                    teamName = item.optNullString("team_name"),
                    periodKey = item.optString("period_key", ""),
                    submittedAt = item.optString("submitted_at", ""),
                    isLate = item.optBoolean("is_late", false),
                    version = item.optInt("version", 1)
                )
            },
            todayAttendance = obj.optJSONObject("today_attendance")?.let { ta ->
                HomeManagerTodayAttendance(
                    businessDate = ta.optString("business_date", ""),
                    scopeKind = ta.optString("scope_kind", ""),
                    checkedInEmployeesCount = ta.optInt("checked_in_employees_count", 0),
                    totalCheckinsCount = ta.optInt("total_checkins_count", 0),
                    approvedLeaveTodayCount = ta.optInt("approved_leave_today_count", 0),
                    pendingLeaveTodayCount = ta.optInt("pending_leave_today_count", 0),
                    previewItems = ta.optJSONArray("preview_items").mapObjects { p ->
                        HomeManagerTodayAttendancePreviewItem(
                            checkinId = p.optString("checkin_id", ""),
                            appUserId = p.optString("app_user_id", ""),
                            employeeName = p.optString("employee_name", ""),
                            employeeCode = p.optNullString("employee_code"),
                            sequenceInDay = p.optInt("sequence_in_day", 1),
                            capturedAt = p.optString("captured_at", ""),
                            distanceStatus = p.optNullString("distance_status")
                        )
                    }
                )
            }
        )
    }

    private fun parseCardAttendanceSelf(obj: JSONObject): HomeCardAttendanceSelf {
        val tc = obj.optJSONObject("today_checkin") ?: JSONObject()
        val ma = obj.optJSONObject("month_attendance") ?: JSONObject()
        val lv = obj.optJSONObject("leave") ?: JSONObject()
        val ex = obj.optJSONObject("my_explanations") ?: JSONObject()
        val wr = obj.optJSONObject("my_work_reports") ?: JSONObject()
        val bl = obj.optJSONObject("bulletins") ?: JSONObject()
        return HomeCardAttendanceSelf(
            todayVn = obj.optString("today_vn", ""),
            todayCheckin = HomeSelfTodayCheckin(
                checkedIn = tc.optBoolean("checked_in", false),
                checkinCount = tc.optInt("checkin_count", 0),
                firstCheckinAt = tc.optNullString("first_checkin_at"),
                lastCheckinAt = tc.optNullString("last_checkin_at")
            ),
            monthAttendance = HomeSelfMonthAttendance(
                yearMonth = ma.optString("year_month", ""),
                checkedInDays = ma.optInt("checked_in_days", 0),
                totalCheckins = ma.optInt("total_checkins", 0),
                approvedLeaveDaysUnits = ma.optInt("approved_leave_days_units", 0),
                approvedExplanationsCount = ma.optInt("approved_explanations_count", 0)
            ),
            leave = HomeSelfLeave(
                profileConfigured = lv.optBoolean("profile_configured", false),
                employmentStatus = lv.optString("employment_status", "UNCONFIGURED"),
                availableUnits = lv.optInt("available_units", 0),
                reservedUnits = lv.optInt("reserved_units", 0),
                pendingRequestsCount = lv.optInt("pending_requests_count", 0),
                carryOverUnits = lv.optInt("carry_over_units", 0),
                carryOverExpiresAfterDate = lv.optNullString("carry_over_expires_after_date")
            ),
            myExplanations = HomeSelfExplanations(
                pendingCount = ex.optInt("pending_count", 0),
                todayEligibleMissingOrLateCount = ex.optInt("today_eligible_missing_or_late_count", 0)
            ),
            myWorkReports = HomeSelfWorkReports(
                hasObligations = wr.optBoolean("has_obligations", false),
                activeCount = wr.optInt("active_count", 0),
                overdueCount = wr.optInt("overdue_count", 0),
                rejectedCount = wr.optInt("rejected_count", 0),
                items = wr.optJSONArray("items").mapObjects { item ->
                    HomeSelfWorkReportItem(
                        obligationId = item.optString("obligation_id", ""),
                        templateName = item.optString("template_name", ""),
                        periodKey = item.optString("period_key", ""),
                        dueAt = item.optString("due_at", ""),
                        submissionState = item.optString("submission_state", "NOT_STARTED"),
                        isOverdue = item.optBoolean("is_overdue", false)
                    )
                }
            ),
            bulletins = HomeSelfBulletins(
                unreadCount = bl.optInt("unread_count", 0),
                items = bl.optJSONArray("items").mapObjects { item ->
                    HomeSelfBulletinItem(
                        bulletinId = item.optString("bulletin_id", ""),
                        title = item.optString("title", ""),
                        category = item.optString("category", ""),
                        isPinned = item.optBoolean("is_pinned", false),
                        isUnread = item.optBoolean("is_unread", false),
                        publishedAt = item.optNullString("published_at")
                    )
                }
            )
        )
    }

    private fun parseCardPartnerFinance(obj: JSONObject): HomeCardPartnerFinance {
        return HomeCardPartnerFinance(
            canViewVendorFinance = obj.optBoolean("can_view_vendor_finance", false),
            canRecordVendorFinance = obj.optBoolean("can_record_vendor_finance", false),
            canReconcileVendorFinance = obj.optBoolean("can_reconcile_vendor_finance", false),
            canViewSharedAdvance = obj.optBoolean("can_view_shared_advance", false),
            visibilityScope = obj.optNullString("visibility_scope"),
            vendorFinance = obj.optJSONObject("vendor_finance")?.let { vf ->
                HomeVendorFinanceSummary(
                    overduePayableMinor = vf.optLong("overdue_payable_minor", 0L),
                    overdueEntryCount = vf.optInt("overdue_entry_count", 0),
                    partnersWithOverdueCount = vf.optInt("partners_with_overdue_count", 0),
                    dueTodayPayableMinor = vf.optLong("due_today_payable_minor", 0L),
                    dueTodayEntryCount = vf.optInt("due_today_entry_count", 0),
                    sharedAdvanceBalanceMinor = vf.optLong("shared_advance_balance_minor", 0L),
                    uninitializedVendorCount = vf.optInt("uninitialized_vendor_count", 0),
                    hotSubledgers = vf.optJSONArray("hot_subledgers").mapObjects { item ->
                        HomeHotSubledgerItem(
                            partnerKind = item.optString("partner_kind", "VENDOR"),
                            partnerId = item.optString("partner_id", ""),
                            partnerDisplayName = item.optString("partner_display_name", ""),
                            projectId = item.optNullString("project_id"),
                            projectDisplayName = item.optNullString("project_display_name"),
                            contractType = item.optString("contract_type", "UNSPECIFIED"),
                            currentBalanceMinor = item.optLong("current_balance_minor", 0L),
                            overduePayableMinor = item.optLong("overdue_payable_minor", 0L),
                            dueTodayPayableMinor = item.optLong("due_today_payable_minor", 0L),
                            dueStatus = item.optString("due_status", "PAYABLE")
                        )
                    }
                )
            },
            salaryAdvanceAccountant = obj.optJSONObject("salary_advance_accountant")?.let { sa ->
                HomeSalaryAdvanceAccountantSummary(
                    openCount = sa.optInt("open_count", 0),
                    openAmountVnd = sa.optLong("open_amount_vnd", 0L),
                    pendingReviewCount = sa.optInt("pending_review_count", 0),
                    waitingPmCount = sa.optInt("waiting_pm_count", 0),
                    items = sa.optJSONArray("items").mapObjects { item ->
                        HomeAccountantSalaryAdvanceItem(
                            requestId = item.optString("request_id", ""),
                            projectId = item.optString("project_id", ""),
                            projectName = item.optNullString("project_name"),
                            workerName = item.optString("worker_name", ""),
                            pmDisplayName = item.optNullString("pm_display_name"),
                            requestedAmountVnd = item.optLong("requested_amount_vnd", 0L),
                            requestState = item.optString("request_state", ""),
                            evidenceReviewState = item.optString("evidence_review_state", ""),
                            paymentMethod = item.optNullString("payment_method"),
                            hasValidatedPortrait = item.optBoolean("has_validated_portrait", true),
                            canDecide = item.optBoolean("can_decide", false),
                            version = item.optInt("version", 1)
                        )
                    }
                )
            }
        )
    }

    private fun parseCardAdmin(obj: JSONObject): HomeCardAdmin {
        val m = obj.optJSONObject("maintenance") ?: JSONObject()
        return HomeCardAdmin(
            maintenance = HomeAdminMaintenance(
                biEnabled = m.optBoolean("bi_enabled", false),
                biMessage = m.optString("bi_message", ""),
                portalEnabled = m.optBoolean("portal_enabled", false),
                portalMessage = m.optString("portal_message", ""),
                version = m.optInt("version", 1)
            ),
            openReviewHoldsCount = obj.optInt("open_review_holds_count", 0),
            cccdNeedsReviewCount = obj.optInt("cccd_needs_review_count", 0),
            totalUsersCount = obj.optInt("total_users_count", 0),
            activeUsersCount = obj.optInt("active_users_count", 0),
            disabledUsersCount = obj.optInt("disabled_users_count", 0),
            activePersonsCount = obj.optInt("active_persons_count", 0),
            unlinkedActiveUsersCount = obj.optInt("unlinked_active_users_count", 0)
        )
    }

    private fun parseCardBod0Pii(obj: JSONObject): HomeCardBod0Pii {
        return HomeCardBod0Pii(
            strictZeroPii = true,
            workforce3Channels = obj.optJSONObject("workforce_3_channels")?.let { wf ->
                HomeBodWorkforce3Channels(
                    hired30dTotal = wf.optInt("hired_30d_total", 0),
                    workingOnCount = wf.optInt("working_on_count", 0),
                    waitingPendingCount = wf.optInt("waiting_pending_count", 0),
                    offTotalCount = wf.optInt("off_total_count", 0),
                    d7RetentionPct = wf.optNullDouble("d7_retention_pct"),
                    channels = wf.optJSONArray("channels").mapObjects { ch ->
                        HomeBodChannelRow(
                            channelKey = ch.optString("channel_key", "hrp_direct"),
                            hired30d = ch.optInt("hired_30d", 0),
                            workingOn = ch.optInt("working_on", 0)
                        )
                    }
                )
            },
            crm30dAndOmnichannel = obj.optJSONObject("crm_30d_and_omnichannel")?.let { crm ->
                val omni = crm.optJSONObject("omnichannel") ?: JSONObject()
                HomeBodCrm30dSummary(
                    totalCycles30d = crm.optInt("total_cycles_30d", 0),
                    contacted30d = crm.optInt("contacted_30d", 0),
                    interviewScheduled30d = crm.optInt("interview_scheduled_30d", 0),
                    converted30d = crm.optInt("converted_30d", 0),
                    conversionRatePct = crm.optDouble("conversion_rate_pct", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    pendingReconcileCount = crm.optInt("pending_reconcile_count", 0),
                    canEditDispatchWeights = crm.optBoolean("can_edit_dispatch_weights", false),
                    omnichannel = HomeBodOmnichannelSummary(
                        totalConversations30d = omni.optInt("total_conversations_30d", 0),
                        zaloConversations30d = omni.optInt("zalo_conversations_30d", 0),
                        facebookConversations30d = omni.optInt("facebook_conversations_30d", 0),
                        phoneCaptured30d = omni.optInt("phone_captured_30d", 0),
                        slaBreachedOpenCount = omni.optInt("sla_breached_open_count", 0),
                        avgFirstResponseSeconds = omni.optNullDouble("avg_first_response_seconds")
                    )
                )
            },
            salaryAdvanceSupervisory = obj.optJSONObject("salary_advance_supervisory")?.let { sa ->
                HomeBodSalaryAdvanceSupervisory(
                    readOnly = true,
                    openCount = sa.optInt("open_count", 0),
                    needsInfoCount = sa.optInt("needs_info_count", 0),
                    pendingReviewCount = sa.optInt("pending_review_count", 0),
                    approvedMonthAmountVnd = sa.optLong("approved_month_amount_vnd", 0L),
                    reviewedMonthAmountVnd = sa.optLong("reviewed_month_amount_vnd", 0L)
                )
            },
            vendorFinanceOverdue = obj.optJSONObject("vendor_finance_overdue")?.let { vf ->
                HomeBodVendorFinanceOverdue(
                    totalOverduePayableMinor = vf.optLong("total_overdue_payable_minor", 0L),
                    overdueEntryCount = vf.optInt("overdue_entry_count", 0),
                    partnersWithOverdueCount = vf.optInt("partners_with_overdue_count", 0)
                )
            }
        )
    }
}

internal fun JSONObject.optNullString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val raw = optString(key, "").trim()
    return raw.takeIf { it.isNotEmpty() && it != "null" }
}

internal fun JSONObject.optNullDouble(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return v.takeIf { it.isFinite() }
}

internal fun JSONObject.optStringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    val list = ArrayList<String>(arr.length())
    for (i in 0 until arr.length()) {
        if (!arr.isNull(i)) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) list.add(s)
        }
    }
    return list
}

internal inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    val list = ArrayList<T>(length())
    for (i in 0 until length()) {
        val obj = optJSONObject(i) ?: continue
        list.add(transform(obj))
    }
    return list
}

class HomeAndProfileService(
    private val httpClient: BackendHttpClient
) {
    suspend fun fetchHomeSummary(
        fresh: Boolean = false,
        clearSessionOn401: Boolean = true
    ): HomeSummaryPayload? {
        val path = if (fresh) "/api/home/summary?fresh=1" else "/api/home/summary"
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return HomeContract.parseHomeSummaryOrNull(json)
    }

    suspend fun fetchMyHrpProfile(
        clearSessionOn401: Boolean = true
    ): HrpProfilePayload? {
        val json = httpClient.getJson(pathWithQuery = "/api/hrp-profiles/me", clearSessionOn401 = clearSessionOn401)
        return HomeContract.parseHrpProfileOrNull(json)
    }

    suspend fun patchMyHrpProfileFields(
        personId: String,
        expectedVersion: Int,
        normalized: HrpProfileSelfEditNormalized,
        idempotencyKey: String,
        clearSessionOn401: Boolean = true
    ): HrpProfilePatchResult {
        val cleanPersonId = personId.trim().lowercase(Locale.ROOT)
        val body = JSONObject().apply {
            put("expected_version", expectedVersion)
            put("phone", normalized.phone ?: JSONObject.NULL)
            put("contact_email", normalized.contactEmail ?: JSONObject.NULL)
            put("address", normalized.address ?: JSONObject.NULL)
            put("job_title", normalized.jobTitle ?: JSONObject.NULL)
            put("reason", normalized.reason)
            put("idempotency_key", idempotencyKey)
        }
        val json = httpClient.patchJson(
            path = "/api/hrp-profiles/$cleanPersonId",
            bodyJson = body,
            idempotencyKey = idempotencyKey,
            requireOkTrue = true,
            clearSessionOn401 = clearSessionOn401
        )
        return HomeContract.parseHrpProfilePatchResultOrNull(json)
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "HRP_PROFILE_CONTRACT_INVALID",
                message = "Máy chủ phản hồi không đúng định dạng chuẩn sau khi lưu hồ sơ."
            )
    }
}
