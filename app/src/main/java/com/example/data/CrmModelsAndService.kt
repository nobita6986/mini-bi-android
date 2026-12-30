package com.example.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class CrmBranchRef(
    val branchId: String,
    val branchCode: String = "",
    val displayName: String
)

data class CrmLeadTimestampsSummary(
    val sourceText: String?,
    val assignedText: String?,
    val touchText: String?,
    val isUncontactedAssigned: Boolean
)

data class CrmAccess(
    val canAccess: Boolean = false,
    val isFullAdmin: Boolean = false,
    val roles: List<String> = emptyList(),
    val canOperateLeads: Boolean = false,
    val canSelfClaimQueue: Boolean = false,
    val canManageCrm: Boolean = false,
    val canAdminCrm: Boolean = false,
    val canResolveDisputes: Boolean = false,
    val canViewBodAnalytics: Boolean = false,
    val actorPersonId: String? = null,
    val isBranchScopedManager: Boolean = false,
    val managedBranchIds: List<String> = emptyList(),
    val managedBranches: List<CrmBranchRef> = emptyList()
) {
    val isPureBodViewer: Boolean
        get() = canAccess && !canOperateLeads && !canManageCrm && !canResolveDisputes && canViewBodAnalytics

    val isAgentOnly: Boolean
        get() = canOperateLeads && !canManageCrm

    val isResolverOnly: Boolean
        get() = canResolveDisputes && !canManageCrm && !canOperateLeads
}

data class CrmProjectOption(
    val projectId: String,
    val displayName: String,
    val active: Boolean = true
)

data class CrmIndustrialParkOption(
    val industrialParkId: String,
    val displayName: String,
    val provinceId: String?,
    val provinceName: String?,
    val active: Boolean = true
)

data class CrmProvinceOption(
    val provinceId: String,
    val displayName: String,
    val active: Boolean = true
)

data class CrmTagRef(
    val tagId: String,
    val code: String,
    val label: String,
    val colorKey: String, // 10 color keys
    val stageHint: String? = null,
    val sortOrder: Int = 100,
    val isSystemSeed: Boolean = false,
    val active: Boolean = true
)

data class CrmAssigneeOption(
    val appUserId: String,
    val displayName: String,
    val roles: List<String>
)

data class CrmBranchOption(
    val branchId: String,
    val branchCode: String,
    val displayName: String
)

data class CrmChannelOption(
    val channelAccountId: String,
    val displayName: String,
    val branchCode: String? = null,
    val channelKind: String? = null,
    val active: Boolean = true
)

data class CrmCatalogs(
    val projects: List<CrmProjectOption> = emptyList(),
    val industrialParks: List<CrmIndustrialParkOption> = emptyList(),
    val provinces: List<CrmProvinceOption> = emptyList(),
    val tags: List<CrmTagRef> = emptyList(),
    val crmAssignees: List<CrmAssigneeOption> = emptyList(),
    val branches: List<CrmBranchOption> = emptyList(),
    val channels: List<CrmChannelOption> = emptyList()
)

data class CrmNotificationItem(
    val notificationId: String,
    val kind: String, // "PROJECT_APPOINTMENT" | "ATTRIBUTION_DISPUTE_OPENED" | "ATTRIBUTION_DISPUTE_RESOLVED"
    val careCycleId: String?,
    val appointmentId: String?,
    val disputeId: String?,
    val projectId: String?,
    val title: String,
    val body: String,
    val deepLinkPath: String,
    val isRead: Boolean,
    val readAt: String?,
    val createdAt: String
)

data class CrmNotificationsPage(
    val unreadCount: Int,
    val items: List<CrmNotificationItem>
)

data class CrmPagination(
    val page: Int = 1,
    val pageSize: Int = 20,
    val totalCount: Int = 0,
    val totalPages: Int = 1
)

data class CrmPoolCounts(
    val commonPoolQueued: Int = 0,
    val generalQueued: Int = 0,
    val vendorOffboardingQueued: Int = 0,
    val assignedActive: Int = 0,
    val stopCareProposedCount: Int = 0,
    val stopCareArchived: Int = 0
)

data class CrmLeadsFilterState(
    val poolView: String = "MINE", // "MINE" | "COMMON_POOL" | "ASSIGNED" | "STOP_CARE"
    val stage: String? = null, // "NEW" | "CONTACTING" | "INTERVIEW_SCHEDULED" | "CONVERTED" | "CLOSED_NO_CONVERT"
    val scheduleFilter: String? = null, // "OVERDUE" | "TODAY" | "TOMORROW" | "NEXT_7_DAYS" | "UNWORKED" | "UNSCHEDULED"
    val tagIds: List<String> = emptyList(),
    val sourceChannel: String? = null,
    val sourceBranchId: String? = null,
    val sourceChannelAccountId: String? = null,
    val targetProjectId: String? = null,
    val targetIndustrialParkId: String? = null,
    val search: String = "",
    val onlyOverdue: Boolean = false,
    val onlyNewInbound: Boolean = false,
    val onlyStopCareProposed: Boolean = false,
    val onlyWithPhone: Boolean? = null,
    val page: Int = 1,
    val pageSize: Int = 20
)

data class CrmLinkedWorkerProfile(
    val workerId: String,
    val workerCode: String?,
    val hasCccd12: Boolean,
    val nationalId12: String?,
    val displayName: String?,
    val dateOfBirth: String?,
    val gender: String?,
    val address: String?
)

data class CrmCycleIntakeStatus(
    val conversionId: String,
    val conversionStatus: String, // "WAITING_ENTRY" | "PENDING_RECONCILE" | "CONFIRMED" | "REJECTED"
    val matchTier: String,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val advisorAppUserId: String?,
    val advisorDisplayName: String?,
    val advisorRecruiterId: String? = null,
    val handoffNote: String?,
    val candidateEntryId: String?,
    val actualEmployeeCode: String?,
    val actualProjectId: String?,
    val actualProjectName: String?,
    val actualProviderType: String?,
    val actualRecruiterId: String?,
    val actualRecruiterName: String?,
    val intakeConfirmationStatus: String?,
    val firstWorkDate: String?,
    val projectMismatch: Boolean,
    val sourceMismatch: Boolean,
    val hasMismatch: Boolean,
    val matchConfidenceNote: String?,
    val openDisputeId: String?,
    val openDisputeQldaStatus: String? = null,
    val openDisputeQldaNote: String? = null,
    val openDisputeQldaResponderName: String? = null,
    val canAcknowledgeOrDispute: Boolean
)

data class CrmAnalyticsFunnelSummary(
    val totalCycles: Int = 0,
    val contactedCount: Int = 0,
    val interviewScheduledCount: Int = 0,
    val pendingIntakeCount: Int = 0,
    val convertedCount: Int = 0,
    val closedNoConvertCount: Int = 0
)

data class CrmAnalyticsSummary(
    val funnel: CrmAnalyticsFunnelSummary = CrmAnalyticsFunnelSummary()
)

data class CrmCareCycleItem(
    val careCycleId: String,
    val contactId: String,
    val fullName: String,
    val primaryPhone: String?,
    val phoneMasked: Boolean,
    val doNotContact: Boolean,
    val workerId: String?,
    val workerCode: String?,
    val queueState: String, // "QUEUED" | "ASSIGNED" | "CLOSED"
    val stage: String, // "NEW" | "CONTACTING" | "INTERVIEW_SCHEDULED" | "PENDING_INTAKE" | "CONVERTED" | "CLOSED_NO_CONVERT"
    val assignedAppUserId: String?,
    val assignedDisplayName: String?,
    val assignedAt: String?,
    val assignmentOrigin: String?,
    val priorityReclaimDueAt: String?,
    val lastReclaimReason: String?,
    val reclaimedToPoolCount: Int,
    val firstAttemptAt: String?,
    val lastAttemptAt: String?,
    val lastMeaningfulTouchAt: String?,
    val lastOutcomeCode: String?,
    val nextActionDueAt: String?,
    val latestSourceChannel: String?,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val targetIndustrialParkId: String?,
    val targetIndustrialParkName: String?,
    val hasNewInboundTouch: Boolean,
    val reappliedAfterDnc: Boolean,
    val offboardingOriginKind: String?,
    val offboardingPartnerName: String?,
    val offboardingLastProjectName: String?,
    val offboardingLastOffDate: String?,
    val daysSinceOff: Int?,
    val offboardingLeaveReason: String?,
    val stopCareProposedAt: String?,
    val stopCareProposedByDisplayName: String?,
    val stopCareProposedReasonCode: String?,
    val stopCareProposedNote: String?,
    val archivedToStopCare: Boolean,
    val stopCareReasonCode: String?,
    val stopCareNote: String?,
    val tags: List<CrmTagRef>,
    val version: Int,
    val createdAt: String,
    val intakeStatus: CrmCycleIntakeStatus? = null,
    val sourceChannelAccountId: String? = null,
    val sourceChannelName: String? = null,
    val sourceExternalAccountId: String? = null,
    val sourceBranchId: String? = null,
    val sourceBranchCode: String? = null,
    val sourceBranchName: String? = null,
    val unconfiguredFacebookPage: Boolean = false,
    val latestEntryType: String? = null,
    val latestAdId: String? = null,
    val latestAdName: String? = null,
    val latestFbCampaignName: String? = null,
    val latestSourceAt: String? = null
)

data class CrmLeadsPage(
    val items: List<CrmCareCycleItem>,
    val pagination: CrmPagination,
    val poolCounts: CrmPoolCounts
)

data class CrmExistingPhoneSummary(
    val exists: Boolean,
    val isSharedPhone: Boolean,
    val doNotContact: Boolean,
    val openQueueState: String?,
    val isProtected: Boolean,
    val assignedDisplayName: String?,
    val protectionExpiresAt: String?
)

data class CrmFormerWorkerSummary(
    val workerId: String,
    val workerCode: String?,
    val displayName: String,
    val currentStatus: String?,
    val lastProjectName: String?,
    val lastOffDate: String?,
    val daysSinceOff: Int?
)

data class CrmPhoneCheckResult(
    val phoneNormalized: String,
    val existingCrm: CrmExistingPhoneSummary?,
    val formerWorker: CrmFormerWorkerSummary?
)

data class CrmCreateLeadInput(
    val fullName: String,
    val phone: String,
    val sourceChannel: String = "MANUAL",
    val desiredProjectId: String? = null,
    val desiredIndustrialParkId: String? = null,
    val desiredProvinceId: String? = null,
    val areaText: String? = null,
    val demandNote: String? = null,
    val birthYear: Int? = null,
    val gender: String? = null,
    val assignToSelf: Boolean = true,
    val isSharedPhone: Boolean = false
)

data class CrmCreateLeadResult(
    val contactId: String,
    val careCycleId: String,
    val queueState: String,
    val stage: String,
    val dedupOutcome: String,
    val reappliedAfterDnc: Boolean,
    val replayed: Boolean
)

data class CrmContactDetail(
    val contactId: String,
    val fullName: String,
    val birthYear: Int?,
    val gender: String?,
    val desiredProvinceId: String?,
    val desiredIndustrialParkId: String?,
    val desiredProjectId: String?,
    val areaText: String?,
    val demandNote: String?,
    val doNotContact: Boolean,
    val dncReason: String?,
    val workerId: String?,
    val workerCode: String?,
    val version: Int
)

data class CrmContactPhoneItem(
    val contactPhoneId: String,
    val phoneNormalized: String,
    val isPrimary: Boolean,
    val isSharedPhone: Boolean,
    val active: Boolean
)

data class CrmLeadSourceRawContext(
    val fbCampaignName: String? = null,
    val adName: String? = null,
    val quangCao: String? = null,
    val adId: String? = null,
    val quangCaoId: String? = null,
    val facebookPageName: String? = null,
    val pageTen: String? = null,
    val entryType: String? = null
) {
    val resolvedAdName: String?
        get() = adName?.trim()?.takeIf { it.isNotEmpty() } ?: quangCao?.trim()?.takeIf { it.isNotEmpty() }

    val resolvedAdId: String?
        get() = adId?.trim()?.takeIf { it.isNotBlank() } ?: quangCaoId?.trim()?.takeIf { it.isNotBlank() }

    val resolvedPageName: String?
        get() = facebookPageName?.trim()?.takeIf { it.isNotEmpty() } ?: pageTen?.trim()?.takeIf { it.isNotEmpty() }

    val hasAdsAttribution: Boolean
        get() = !fbCampaignName.isNullOrBlank() || resolvedAdName != null || resolvedAdId != null
}

data class CrmAdsAttributionSummary(
    val entryTypeLabel: String?,
    val headline: String?
)

data class CrmLeadSourceItem(
    val leadSourceId: String,
    val sourceChannel: String,
    val briefId: String?,
    val capturedAt: String,
    val rawContext: CrmLeadSourceRawContext? = null
)

data class CrmAttemptHistoryItem(
    val attemptId: String,
    val actorAppUserId: String,
    val actorDisplayName: String,
    val channel: String,
    val direction: String,
    val outcomeCode: String,
    val isMeaningfulTwoWay: Boolean,
    val summaryNote: String?,
    val nextActionDueAt: String?,
    val createdAt: String
)

data class CrmAppointmentItem(
    val appointmentId: String,
    val appointmentKind: String, // "CALLBACK" | "INTERVIEW"
    val status: String, // "SCHEDULED" | "COMPLETED" | "NO_SHOW" | "CANCELLED"
    val scheduledAt: String,
    val scheduledDateVn: String,
    val targetProjectId: String?,
    val targetIndustrialParkId: String?,
    val handoffPhoneNormalized: String?,
    val note: String?,
    val version: Int
)

data class CrmConversionItem(
    val conversionId: String,
    val matchTier: String, // "TIER1_WORKER_ID" | "TIER2_HANDOFF_PHONE" | "TIER3_MANAGER_RECONCILED"
    val status: String, // "WAITING_ENTRY" | "PENDING_RECONCILE" | "CONFIRMED" | "REJECTED"
    val protectionExpiresAt: String,
    val workerId: String?,
    val entryId: String?,
    val targetProjectId: String?,
    val matchConfidenceNote: String?,
    val reconcileReason: String?,
    val confirmedAt: String?,
    val version: Int
)

data class CrmCareCycleDetail(
    val cycle: CrmCareCycleItem,
    val protectionExpiresAt: String?,
    val contact: CrmContactDetail,
    val phones: List<CrmContactPhoneItem>,
    val leadSources: List<CrmLeadSourceItem>,
    val attempts: List<CrmAttemptHistoryItem>,
    val appointments: List<CrmAppointmentItem>,
    val conversions: List<CrmConversionItem>,
    val linkedWorkerProfile: CrmLinkedWorkerProfile? = null,
    val intakeStatus: CrmCycleIntakeStatus? = cycle.intakeStatus
)

data class CrmRecordAttemptInput(
    val expectedVersion: Int,
    val channel: String = "CALL",
    val direction: String = "OUTBOUND",
    val outcomeCode: String = "OTHER",
    val summaryNote: String? = null,
    val nextActionDueAt: String? = null,
    val newStage: String? = null,
    val markDoNotContact: Boolean = false,
    val dncReason: String? = null
)

data class CrmRecordAttemptResult(
    val attemptId: String,
    val careCycleId: String,
    val queueState: String,
    val stage: String,
    val version: Int,
    val doNotContact: Boolean
)

data class CrmUpsertAppointmentInput(
    val appointmentId: String? = null,
    val expectedVersion: Int? = null,
    val appointmentKind: String = "INTERVIEW", // "CALLBACK" | "INTERVIEW"
    val status: String = "SCHEDULED", // "SCHEDULED" | "COMPLETED" | "NO_SHOW" | "CANCELLED"
    val scheduledAt: String,
    val targetProjectId: String? = null,
    val targetIndustrialParkId: String? = null,
    val handoffPhone: String? = null,
    val note: String? = null
)

data class CrmConvertByCccdInput(
    val cccd: String? = null,
    val displayName: String? = null,
    val dateOfBirthIso: String? = null,
    val gender: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val targetProjectId: String? = null,
    val note: String? = null,
    val useLinkedWorkerCccd: Boolean = false
)

data class CrmConvertByCccdResult(
    val conversionId: String,
    val status: String,
    val workerId: String,
    val workerCode: String?,
    val createdNewWorker: Boolean,
    val cycleStage: String? = null,
    val targetProjectId: String? = null,
    val handoffNote: String? = null
)

data class CrmAcknowledgeMismatchResult(
    val careCycleId: String,
    val conversionId: String,
    val conversionStatus: String, // "CONFIRMED" | "REJECTED"
    val entryId: String?,
    val cycleQueueState: String,
    val cycleStage: String,
    val replayed: Boolean = false
)

data class CrmRecheckDisputeResult(
    val settled: Boolean,
    val outcome: String, // "CONFIRMED_FOR_ADVISOR" | "CLOSED_NO_CONVERT" | "STILL_PENDING"
    val autoFixed: Boolean,
    val careCycleId: String,
    val queueState: String,
    val stage: String,
    val intakeStatus: CrmCycleIntakeStatus?,
    val replayed: Boolean = false
)

data class CrmPendingHandoffItem(
    val conversionId: String,
    val careCycleId: String,
    val workerId: String,
    val workerCode: String?,
    val fullName: String,
    val nationalId: String?,
    val nationalIdMasked: String?,
    val phone: String?,
    val targetProjectId: String,
    val targetProjectName: String?,
    val advisorAppUserId: String,
    val advisorDisplayName: String,
    val advisorRecruiterId: String? = null,
    val handoffNote: String?,
    val createdAt: String,
    val protectionExpiresAt: String? = null
)

data class CrmQldaPendingDisputeItem(
    val disputeId: String,
    val entryId: String,
    val careCycleId: String?,
    val workerId: String?,
    val workerCode: String?,
    val employeeCode: String,
    val workerName: String,
    val fullName: String,
    val nationalIdMasked: String? = null,
    val phone: String? = null,
    val projectId: String,
    val projectName: String?,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val firstWorkDate: String,
    val liveEntryRecruiterName: String?,
    val entryCreatedByDisplayName: String? = null,
    val claimantAppUserId: String,
    val claimantDisplayName: String,
    val reason: String,
    val qldaResponseStatus: String, // "PENDING" | "HANDLED" | "DECLINED"
    val version: Int,
    val createdAt: String
)

data class CrmPendingHandoffsResponse(
    val totalCount: Int = 0,
    val items: List<CrmPendingHandoffItem> = emptyList(),
    val qldaDisputesCount: Int = 0,
    val qldaDisputes: List<CrmQldaPendingDisputeItem> = emptyList(),
    val actionableTotalCount: Int = totalCount + qldaDisputesCount
)

data class CrmRejectHandoffResult(
    val conversionId: String,
    val careCycleId: String,
    val status: String,
    val reason: String,
    val cycleStage: String,
    val replayed: Boolean = false
)

data class CrmQldaDisputeRespondResult(
    val disputeId: String,
    val entryId: String,
    val careCycleId: String?,
    val conversionId: String?,
    val status: String, // "OPEN" | "APPROVED_FOR_CLAIMANT"
    val qldaResponseStatus: String, // "HANDLED" | "DECLINED"
    val qldaResponseNote: String?,
    val entryRecruiterUpdated: Boolean = false,
    val entryProjectUpdated: Boolean = false,
    val version: Int = 1,
    val replayed: Boolean = false
)

data class CrmDisputeLookupItem(
    val entryId: String,
    val workerCode: String?,
    val employeeCode: String,
    val workerName: String?,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val entryRecruiterName: String,
    val crmConversionStatus: String?,
    val crmOwnerName: String?,
    val hasOpenDisputeByMe: Boolean
)

data class CrmDisputeItem(
    val disputeId: String,
    val entryId: String,
    val workerCode: String?,
    val employeeCode: String,
    val workerName: String?,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val careCycleId: String?,
    val claimantDisplayName: String?,
    val status: String, // "OPEN" | "APPROVED_FOR_CLAIMANT" | "REJECTED" | "CANCELLED"
    val reason: String,
    val resolutionNote: String?,
    val createdAt: String,
    val version: Int,
    val qldaResponseStatus: String? = null,
    val qldaResponseNote: String? = null,
    val qldaRespondedByAppUserId: String? = null,
    val qldaRespondedByName: String? = null,
    val qldaRespondedAt: String? = null,
    val liveEntryRecruiterName: String? = null
)

data class CrmDisputesPage(
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val items: List<CrmDisputeItem>
)

data class CrmFilterPreset(
    val presetId: String,
    val name: String,
    val scopeKind: String, // "PERSONAL" | "SHARED"
    val ownerAppUserId: String?,
    val filterPayload: Map<String, String>,
    val version: Int,
    val tagIds: List<String> = emptyList(),
    val booleanFlags: Map<String, Boolean> = emptyMap(),
    val kind: String? = null
)

data class PendingCrmDialSession(
    val careCycleId: String,
    val leadDisplayName: String,
    val phoneDisplay: String,
    val expectedVersion: Int,
    val launchedAtMonotonicMs: Long,
    val hasLeftActiveLifecycle: Boolean = false
)

object CrmContract {

    val STAGE_LABELS: Map<String, String> = linkedMapOf(
        "NEW" to "Mới tiếp nhận",
        "CONTACTING" to "Đang chăm sóc",
        "INTERVIEW_SCHEDULED" to "Hẹn phỏng vấn",
        "PENDING_INTAKE" to "Chờ dự án tiếp nhận",
        "CONVERTED" to "Đã chuyển đổi",
        "CLOSED_NO_CONVERT" to "Đóng không chuyển đổi"
    )

    // PR #99 CRM_KANBAN_STAGES: 4 active Kanban columns (`PENDING_INTAKE` replaced `CONVERTED` in col 4)
    val ACTIVE_FOUR_STAGES: List<String> = listOf(
        "NEW",
        "CONTACTING",
        "INTERVIEW_SCHEDULED",
        "PENDING_INTAKE"
    )

    val FILTER_STAGE_ORDER: List<String> = listOf(
        "NEW",
        "CONTACTING",
        "INTERVIEW_SCHEDULED",
        "PENDING_INTAKE",
        "CONVERTED"
    )

    val NON_MUTABLE_STAGES: Set<String> = setOf(
        "PENDING_INTAKE",
        "CONVERTED",
        "CLOSED_NO_CONVERT"
    )

    fun canQuickMoveStage(stage: String?): Boolean {
        val norm = stage?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return norm.isNotEmpty() && norm !in NON_MUTABLE_STAGES
    }

    val SOURCE_CHANNEL_LABELS: Map<String, String> = linkedMapOf(
        "WEB_PORTAL" to "Web hrpartner.vn",
        "ZALO_OA" to "Zalo OA",
        "FACEBOOK" to "Facebook",
        "OFFBOARDING" to "NLĐ cũ OFF",
        "MANUAL" to "Nhập tay",
        "OTHER" to "Nguồn khác"
    )

    val MANUAL_LEAD_SOURCE_OPTIONS: List<Pair<String, String>> = listOf(
        "MANUAL" to "Nhập tay",
        "ZALO_OA" to "Zalo OA",
        "FACEBOOK" to "Facebook",
        "OTHER" to "Nguồn khác"
    )

    val ATTEMPT_CHANNELS: List<Pair<String, String>> = listOf(
        "CALL" to "Gọi điện",
        "ZALO" to "Nhắn Zalo",
        "SMS" to "SMS",
        "FACEBOOK" to "Facebook",
        "IN_PERSON" to "Gặp trực tiếp",
        "OTHER" to "Khác"
    )

    val ALL_ATTEMPT_OUTCOMES: List<Pair<String, String>> = listOf(
        "CONNECTED_INTERESTED" to "Nghe máy - Quan tâm",
        "CONNECTED_CALLBACK" to "Nghe máy - Hẹn gọi lại",
        "CONNECTED_SCHEDULED_INTERVIEW" to "Chốt lịch phỏng vấn",
        "CONNECTED_NOT_INTERESTED" to "Không có nhu cầu",
        "CONNECTED_DO_NOT_CONTACT" to "Từ chối / Chặn liên hệ",
        "NO_ANSWER" to "Không nghe máy",
        "BUSY" to "Máy bận",
        "UNREACHABLE" to "Thuê bao / Không liên lạc được",
        "WRONG_NUMBER" to "Sai số",
        "INBOUND_MESSAGE" to "Khách chủ động nhắn",
        "OTHER" to "Ghi chú khác"
    )

    val MEANINGFUL_OUTCOMES: Set<String> = setOf(
        "CONNECTED_INTERESTED",
        "CONNECTED_CALLBACK",
        "CONNECTED_SCHEDULED_INTERVIEW",
        "CONNECTED_NOT_INTERESTED",
        "CONNECTED_DO_NOT_CONTACT",
        "INBOUND_MESSAGE"
    )

    val APPOINTMENT_KINDS: List<Pair<String, String>> = listOf(
        "INTERVIEW" to "Hẹn phỏng vấn",
        "CALLBACK" to "Hẹn gọi lại"
    )

    val APPOINTMENT_STATUSES: List<Pair<String, String>> = listOf(
        "SCHEDULED" to "Đã lên lịch",
        "COMPLETED" to "Đã hoàn thành",
        "NO_SHOW" to "Không đến / Trễ hẹn",
        "CANCELLED" to "Đã hủy"
    )

    // 4 reasons allowed for CRM_AGENT; 5th reason DISCIPLINARY_OR_INELIGIBLE is Manager/Admin ONLY
    val AGENT_STOP_CARE_REASONS: List<Pair<String, String>> = listOf(
        "UNREACHABLE_OR_WRONG_NUMBER" to "Không liên lạc được / Sai số",
        "NO_LONGER_INTERESTED" to "Không còn nhu cầu",
        "HAS_STABLE_JOB" to "Đã có việc ổn định",
        "OTHER" to "Khác"
    )

    val MANAGER_STOP_CARE_REASONS: List<Pair<String, String>> = AGENT_STOP_CARE_REASONS + listOf(
        "DISCIPLINARY_OR_INELIGIBLE" to "Lý do nghỉ không tuyển lại"
    )

    val CONVERSION_MATCH_TIER_LABELS: Map<String, String> = mapOf(
        "TIER1_WORKER_ID" to "Khớp tự động theo CCCD",
        "TIER2_HANDOFF_PHONE" to "Khớp theo lịch hẹn SĐT",
        "TIER3_MANAGER_RECONCILED" to "Quản lý duyệt đối soát"
    )

    val MATCH_TIER_LABELS: Map<String, String> = CONVERSION_MATCH_TIER_LABELS

    val CONVERSION_STATUS_LABELS: Map<String, String> = mapOf(
        "WAITING_ENTRY" to "Chờ QLDA nhập hồ sơ",
        "PENDING_RECONCILE" to "Chờ Quản lý đối soát",
        "CONFIRMED" to "Đã ghi công chính thức",
        "REJECTED" to "Đã từ chối đối soát"
    )

    val INTAKE_CONFIRMATION_LABELS: Map<String, String> = mapOf(
        "CONFIRMED" to "Đã xác nhận tiếp nhận",
        "PENDING" to "Chờ xác nhận đầu vào",
        "REJECTED" to "Từ chối tiếp nhận"
    )

    val DISPUTE_STATUS_LABELS: Map<String, String> = mapOf(
        "OPEN" to "Đang chờ duyệt",
        "APPROVED_FOR_CLAIMANT" to "Đã chấp nhận ghi công",
        "REJECTED" to "Đã bác khiếu nại",
        "CANCELLED" to "Đã hủy"
    )

    val QLDA_DISPUTE_STATUS_LABELS: Map<String, String> = mapOf(
        "PENDING" to "Chờ QLDA phản hồi",
        "HANDLED" to "QLDA đã xử lý",
        "DECLINED" to "QLDA từ chối"
    )

    val NOTIFICATION_KIND_LABELS: Map<String, String> = mapOf(
        "PROJECT_APPOINTMENT" to "Lịch hẹn dự án",
        "PROJECT_HANDOFF" to "Bàn giao nhận việc",
        "PROJECT_HANDOFF_REJECTED" to "Từ chối tiếp nhận",
        "INTAKE_MISMATCH_ALERT" to "Lệch tiếp nhận dự án",
        "ATTRIBUTION_DISPUTE_OPENED" to "Khiếu nại ghi công",
        "ATTRIBUTION_DISPUTE_RESOLVED" to "Khiếu nại ghi công"
    )

    fun sourceChannelLabelVi(code: String?): String =
        SOURCE_CHANNEL_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Khác"

    fun appointmentStatusLabelVi(code: String?): String =
        APPOINTMENT_STATUSES.firstOrNull { it.first.equals(code?.trim(), ignoreCase = true) }?.second ?: "Chờ cập nhật"

    fun conversionStatusLabelVi(code: String?): String =
        CONVERSION_STATUS_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Chờ cập nhật"

    fun matchTierLabelVi(code: String?): String =
        MATCH_TIER_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Khác"

    fun disputeStatusLabelVi(code: String?): String =
        DISPUTE_STATUS_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Chờ cập nhật"

    fun intakeConfirmationLabelVi(code: String?): String =
        INTAKE_CONFIRMATION_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Chờ cập nhật"

    fun qldaDisputeStatusLabelVi(code: String?): String =
        QLDA_DISPUTE_STATUS_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Chờ QLDA phản hồi"

    fun notificationKindLabelVi(code: String?): String =
        NOTIFICATION_KIND_LABELS[code?.trim()?.uppercase(Locale.ROOT)] ?: "Thông báo CRM"

    val TAG_COLOR_HEX: Map<String, Long> = mapOf(
        "sky" to 0xFF0284C7,
        "teal" to 0xFF0D9488,
        "blue" to 0xFF2563EB,
        "indigo" to 0xFF4F46E5,
        "amber" to 0xFFD97706,
        "emerald" to 0xFF059669,
        "orange" to 0xFFEA580C,
        "rose" to 0xFFE11D48,
        "violet" to 0xFF7C3AED,
        "slate" to 0xFF64748B
    )

    fun newIdempotencyKey(prefix: String = "crm"): String =
        "${prefix}_${UUID.randomUUID()}"

    fun visibleOutcomesForRole(canManageCrm: Boolean): List<Pair<String, String>> {
        return if (canManageCrm) {
            ALL_ATTEMPT_OUTCOMES
        } else {
            ALL_ATTEMPT_OUTCOMES.filterNot { it.first == "CONNECTED_DO_NOT_CONTACT" }
        }
    }

    fun visibleStopCareReasonsForRole(canManageCrm: Boolean): List<Pair<String, String>> =
        if (canManageCrm) MANAGER_STOP_CARE_REASONS else AGENT_STOP_CARE_REASONS

    fun stopCareReasonLabelVi(code: String?): String =
        MANAGER_STOP_CARE_REASONS.firstOrNull { it.first == code }?.second ?: "Khác"

    fun formatAttemptOutcomeLabelVi(code: String?): String {
        if (code == "CONNECTED_SCHEDULED_JOINING") return "Chốt lịch phỏng vấn"
        return ALL_ATTEMPT_OUTCOMES.firstOrNull { it.first == code }?.second ?: "Ghi chú khác"
    }

    fun stageLabelVi(stage: String?): String =
        STAGE_LABELS[stage?.trim()?.uppercase(Locale.ROOT)] ?: "Đang chăm sóc"

    fun isDialablePhone(
        rawPhone: String?,
        phoneMasked: Boolean,
        isPureBodViewer: Boolean = false
    ): Boolean {
        if (isPureBodViewer || phoneMasked) return false
        val phone = rawPhone?.trim().orEmpty()
        if (phone.isEmpty() || phone.contains('*')) return false
        val digitCount = phone.count { it.isDigit() }
        return digitCount >= 7
    }

    fun sanitizeDialDigits(rawPhone: String): String =
        rawPhone.trim().filter { it.isDigit() || it == '+' }

    fun normalizeVietnamPhoneOrNull(raw: String?): String? {
        val cleaned = raw?.trim().orEmpty()
            .replace("(", "")
            .replace(")", "")
            .replace(" ", "")
            .replace(".", "")
            .replace("-", "")
        if (cleaned.isEmpty()) return null
        val normalized = when {
            cleaned.startsWith("+84") -> "0" + cleaned.removePrefix("+84")
            cleaned.startsWith("84") && cleaned.length == 11 -> "0" + cleaned.removePrefix("84")
            else -> cleaned
        }
        val mobileMatch = Regex("^0[35789]\\d{8}$").matches(normalized)
        val landlineMatch = Regex("^02\\d{9}$").matches(normalized)
        return if (mobileMatch || landlineMatch) normalized else null
    }

    fun normalizeCccd12OrNull(raw: String?): String? {
        val cleaned = raw?.trim().orEmpty()
            .replace(" ", "")
            .replace(".", "")
            .replace("-", "")
        if (!Regex("^\\d{12}$").matches(cleaned)) return null
        if (cleaned == "000000000000") return null
        return cleaned
    }

    fun uiDateToIsoOrNull(rawDate: String?): String? {
        val text = rawDate?.trim().orEmpty()
        if (text.isEmpty()) return null
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(text)) return text
        val slash = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$").matchEntire(text) ?: return null
        val (dd, mm, yyyy) = slash.destructured
        return "$yyyy-$mm-$dd"
    }

    fun strictUiOrIsoDateToIsoOrNull(rawDate: String?): String? {
        val text = rawDate?.trim().orEmpty()
        if (text.isEmpty()) return null
        return runCatching { DirectEntryContract.uiDateToIsoDate(text) }.getOrNull()
    }

    fun normalizeWorkerGenderOrNull(raw: String?): String? {
        val cleaned = raw?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return null
        return when (cleaned) {
            "MALE", "NAM" -> "MALE"
            "FEMALE", "NỮ", "NU" -> "FEMALE"
            "OTHER", "KHÁC", "KHAC" -> "OTHER"
            else -> null
        }
    }

    fun formatConvertPrimaryPhoneNoticeVi(primaryPhone: String?, phoneMasked: Boolean): String {
        val clean = primaryPhone?.trim().orEmpty()
        return if (!phoneMasked && clean.isNotEmpty() && !clean.contains('*')) {
            "Mặc định dùng SĐT hiện có ($clean)"
        } else {
            "Mặc định dùng SĐT chính đang lưu trên hồ sơ CRM"
        }
    }

    fun validateConvertTier1Input(input: CrmConvertByCccdInput): BackendApiException? {
        val cleanProjectId = input.targetProjectId?.trim().orEmpty()
        if (cleanProjectId.isEmpty()) {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "TARGET_PROJECT_REQUIRED",
                message = "Vui lòng chọn dự án bàn giao vào làm trước khi gửi."
            )
        }
        val cleanCccdRaw = input.cccd?.trim().orEmpty()
        if (input.useLinkedWorkerCccd && cleanCccdRaw.isEmpty()) {
            return null
        }
        if (!Regex("^[0-9]{12}$").matches(cleanCccdRaw) || cleanCccdRaw == "000000000000") {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_CCCD_12_INVALID",
                message = "Số CCCD phải gồm đúng 12 chữ số hợp lệ (không được là 000000000000)."
            )
        }
        if (input.displayName?.trim().isNullOrEmpty()) {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_DISPLAY_NAME_INVALID",
                message = "Vui lòng nhập họ và tên người lao động."
            )
        }
        if (strictUiOrIsoDateToIsoOrNull(input.dateOfBirthIso) == null) {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_DOB_REQUIRED",
                message = "Vui lòng chọn hoặc nhập ngày sinh hợp lệ."
            )
        }
        if (normalizeWorkerGenderOrNull(input.gender) == null) {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_GENDER_REQUIRED",
                message = "Vui lòng chọn giới tính (Nam, Nữ hoặc Khác)."
            )
        }
        val secondaryPhone = input.phone?.trim().orEmpty()
        if (secondaryPhone.isNotEmpty() && normalizeVietnamPhoneOrNull(secondaryPhone) == null) {
            return BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_PHONE_INVALID",
                message = "Số điện thoại phụ không hợp lệ (vui lòng nhập SĐT di động Việt Nam 10 chữ số hoặc để trống)."
            )
        }
        return null
    }

    fun buildConvertTier1Payload(input: CrmConvertByCccdInput): JSONObject {
        validateConvertTier1Input(input)?.let { throw it }
        val cleanProjectId = input.targetProjectId!!.trim()
        val cleanCccdRaw = input.cccd?.trim().orEmpty()
        val cleanDisplayName = input.displayName?.trim()?.takeIf { it.isNotEmpty() }
        if (input.useLinkedWorkerCccd && cleanCccdRaw.isEmpty()) {
            val body = JSONObject()
                .put("target_project_id", cleanProjectId)
                .put("use_linked_worker_cccd", true)
            if (cleanDisplayName != null) {
                body.put("display_name", cleanDisplayName)
            }
            input.note?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("note", it.take(1000)) }
            return body
        }
        val dobIso = strictUiOrIsoDateToIsoOrNull(input.dateOfBirthIso)!!
        val genderCanonical = normalizeWorkerGenderOrNull(input.gender)!!
        val cleanPhone = input.phone?.trim()?.takeIf { it.isNotEmpty() }?.let { normalizeVietnamPhoneOrNull(it) }
        val cleanAddress = input.address?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
        val cleanNote = input.note?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
        return JSONObject()
            .put("cccd", cleanCccdRaw)
            .put("display_name", cleanDisplayName!!)
            .put("date_of_birth", dobIso)
            .put("gender", genderCanonical)
            .put("phone", cleanPhone ?: JSONObject.NULL)
            .put("address", cleanAddress ?: JSONObject.NULL)
            .put("target_project_id", cleanProjectId)
            .put("note", cleanNote ?: JSONObject.NULL)
    }

    fun formatCrmAdsSummary(
        entryType: String? = null,
        campaignName: String? = null,
        adName: String? = null,
        quangCao: String? = null,
        adId: String? = null,
        quangCaoId: String? = null
    ): CrmAdsAttributionSummary {
        val entryTypeLabel = when (entryType?.trim()?.uppercase(Locale.ROOT)) {
            "LEAD_FORM" -> "Lead Form"
            "CLICK_TO_MESSENGER" -> "Click-to-Messenger"
            "COMMENT" -> "Bình luận Ads"
            "ORGANIC_INBOX" -> "Nhắn tin tự nhiên"
            else -> null
        }
        val cleanCampaign = campaignName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAdName = adName?.trim()?.takeIf { it.isNotEmpty() }
            ?: quangCao?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAdId = adId?.trim()?.takeIf { it.isNotEmpty() }
            ?: quangCaoId?.trim()?.takeIf { it.isNotEmpty() }

        val effectiveAdName = if (
            cleanCampaign != null &&
            cleanAdName != null &&
            cleanAdName.contains(cleanCampaign, ignoreCase = true)
        ) {
            null
        } else {
            cleanAdName
        }
        val combined = listOfNotNull(cleanCampaign, effectiveAdName).joinToString(" · ")
        val headline = when {
            combined.isNotEmpty() -> combined
            cleanAdId != null -> "Quảng cáo #$cleanAdId"
            else -> null
        }
        return CrmAdsAttributionSummary(
            entryTypeLabel = entryTypeLabel,
            headline = headline
        )
    }

    fun formatLeadSourceTimelineSubtitle(rawContext: CrmLeadSourceRawContext?): String? {
        if (rawContext == null) return null
        val pagePart = rawContext.resolvedPageName?.let { "Trang: $it" }
        val ads = formatCrmAdsSummary(
            entryType = rawContext.entryType,
            campaignName = rawContext.fbCampaignName,
            adName = rawContext.adName,
            quangCao = rawContext.quangCao,
            adId = rawContext.adId,
            quangCaoId = rawContext.quangCaoId
        )
        val adsPart = ads.headline?.let { "Quảng cáo: $it" }
        return listOfNotNull(pagePart, ads.entryTypeLabel, adsPart)
            .joinToString(" · ")
            .takeIf { it.isNotEmpty() }
    }

    fun buildCallbackPresetIso(presetKey: String, nowMs: Long = System.currentTimeMillis()): String {
        val hcmZone = TimeZone.getTimeZone("GMT+07:00")
        val cal = GregorianCalendar(hcmZone).apply { timeInMillis = nowMs }
        when (presetKey) {
            "PLUS_2H" -> cal.add(Calendar.HOUR_OF_DAY, 2)
            "TODAY_15H" -> {
                val today15 = GregorianCalendar(hcmZone).apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, 15)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cal.timeInMillis > today15.timeInMillis) {
                    today15.add(Calendar.DAY_OF_MONTH, 1)
                }
                cal.timeInMillis = today15.timeInMillis
            }
            "TOMORROW_9H" -> {
                cal.add(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            else -> cal.add(Calendar.HOUR_OF_DAY, 2)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02dT%02d:%02d:%02d+07:00",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND)
        )
    }

    fun formatPriorityProtectionBadgeVi(
        assignmentOrigin: String?,
        priorityReclaimDueAt: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<String, Boolean>? {
        val dueIso = priorityReclaimDueAt?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val dueMs = HomeContract.parseIsoInstantMillisOrNull(dueIso) ?: return null
        val originLabel = when (assignmentOrigin) {
            "PRIORITY_OFFBOARDING_RECRUITER" -> "Bảo hộ NLĐ nghỉ"
            "PRIORITY_OFFBOARDING_VENDOR_PM" -> "Bảo hộ QLDA (NLĐ Vendor nghỉ)"
            "PRIORITY_WEB_PROJECT_PM" -> "Bảo hộ đơn Web"
            else -> "Ưu tiên xử lý"
        }
        val diffMs = dueMs - nowMs
        if (diffMs <= 0L) {
            return "$originLabel · Quá hạn ưu tiên" to true
        }
        val totalHours = diffMs / 3_600_000L
        val suffix = when {
            totalHours >= 24L -> {
                val days = totalHours / 24L
                val remHours = totalHours % 24L
                if (remHours > 0L) "còn $days ngày $remHours giờ" else "còn $days ngày"
            }
            totalHours >= 1L -> "còn $totalHours giờ"
            else -> "còn ${(diffMs / 60_000L).coerceAtLeast(1L)} phút"
        }
        return "$originLabel · $suffix" to false
    }

    /**
     * Parses `GET /api/crm/access` `{ "ok": true, "data": CrmAccess }`.
     * Safely returns `canAccess = false` on legacy catch-all test stubs `{ "ok": true, "data": {} }` or `[]`.
     */
    fun parseCrmAccess(rootJson: JSONObject): CrmAccess {
        if (!rootJson.optBoolean("ok", false)) return CrmAccess()
        val data = rootJson.optJSONObject("data") ?: return CrmAccess()
        if (!data.has("can_access")) return CrmAccess()
        val roles = data.optStringList("roles")
        val canManageCrm = data.optBoolean("can_manage_crm", false)
        val canResolveDisputes = if (data.has("can_resolve_disputes") && !data.isNull("can_resolve_disputes")) {
            data.optBoolean("can_resolve_disputes", false)
        } else {
            canManageCrm || roles.contains("CRM_DISPUTE_RESOLVER")
        }
        val branchIdsArr = data.optJSONArray("managed_branch_ids")
        val managedBranchIds = buildList {
            if (branchIdsArr != null) {
                for (i in 0 until branchIdsArr.length()) {
                    val v = branchIdsArr.optString(i, "").trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        val managedBranches = data.optJSONArray("managed_branches").mapObjects { br ->
            val branchId = br.optString("branch_id", "").trim()
            val code = (br.optNullString("branch_code") ?: br.optNullString("code")).orEmpty()
            val name = (br.optNullString("display_name") ?: br.optNullString("name")).orEmpty()
            CrmBranchRef(
                branchId = branchId,
                branchCode = code,
                displayName = name.ifBlank { code.ifBlank { branchId } }
            )
        }.filter { it.branchId.isNotEmpty() || it.displayName.isNotEmpty() }
        return CrmAccess(
            canAccess = data.optBoolean("can_access", false) || canResolveDisputes,
            isFullAdmin = data.optBoolean("is_full_admin", false),
            roles = roles,
            canOperateLeads = data.optBoolean("can_operate_leads", false),
            canSelfClaimQueue = data.optBoolean("can_self_claim_queue", false),
            canManageCrm = canManageCrm,
            canAdminCrm = data.optBoolean("can_admin_crm", false),
            canResolveDisputes = canResolveDisputes,
            canViewBodAnalytics = data.optBoolean("can_view_bod_analytics", false),
            actorPersonId = data.optNullString("actor_person_id"),
            isBranchScopedManager = data.optBoolean("is_branch_scoped_manager", false),
            managedBranchIds = managedBranchIds,
            managedBranches = managedBranches
        )
    }

    fun formatBranchLeaderScopeBadge(access: CrmAccess): String? {
        if (!access.isBranchScopedManager) return null
        val names = access.managedBranches.mapNotNull { it.displayName.trim().ifEmpty { null } }
        return when {
            names.isEmpty() -> "CRM Leader · Theo chi nhánh"
            names.size <= 2 -> "CRM Leader · Chi nhánh ${names.joinToString(", ")}"
            else -> "CRM Leader · Chi nhánh (${names.size})"
        }
    }

    private fun parseIsoToEpochMs(iso: String?): Long? {
        val trimmed = iso?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val normalized = trimmed
            .replaceFirst(Regex("^(\\d{4}-\\d{2}-\\d{2})\\s+(\\d{2}:)"), "$1T$2")
            .replace(Regex("([+-]\\d{2})$"), "$1:00")
        return runCatching { AttendanceTimeContract.parseIsoInstantToEpochMillis(normalized) }.getOrNull()
    }

    fun formatHcmShortDateTime(iso: String?): String? {
        val epochMs = parseIsoToEpochMs(iso) ?: return null
        val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        val cal = Calendar.getInstance(tz, Locale.US).apply { timeInMillis = epochMs }
        return String.format(
            Locale.US,
            "%02d/%02d %02d:%02d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun formatHcmRelativeAge(
        iso: String?,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val epochMs = parseIsoToEpochMs(iso) ?: return null
        val diffMs = (nowMs - epochMs).coerceAtLeast(0L)
        val diffMinutes = diffMs / 60_000L
        val diffHours = diffMs / 3_600_000L
        if (diffMinutes < 1L) return "Vừa xong"
        if (diffMinutes < 60L) return "$diffMinutes phút trước"
        val tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        val srcCal = Calendar.getInstance(tz, Locale.US).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowCal = Calendar.getInstance(tz, Locale.US).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calendarDays = ((nowCal.timeInMillis - srcCal.timeInMillis) / 86_400_000L).coerceAtLeast(0L)
        if (calendarDays == 0L || diffHours < 24L) {
            return if (diffHours < 24L) "$diffHours giờ trước" else "Hôm nay"
        }
        return "$calendarDays ngày trước"
    }

    fun buildLeadTimestampsSummary(
        lead: CrmCareCycleItem,
        nowMs: Long = System.currentTimeMillis()
    ): CrmLeadTimestampsSummary {
        val sourceIso = lead.latestSourceAt?.takeIf { it.isNotBlank() } ?: lead.createdAt.takeIf { it.isNotBlank() }
        val sourceFormatted = formatHcmShortDateTime(sourceIso)
        val sourceAge = formatHcmRelativeAge(sourceIso, nowMs)
        val sourceText = sourceFormatted?.let {
            if (!sourceAge.isNullOrBlank()) "Vào: $it ($sourceAge)" else "Vào: $it"
        }
        val assignedText = formatHcmShortDateTime(lead.assignedAt)?.let { "Giao: $it" }
        val touchIso = lead.lastAttemptAt?.takeIf { it.isNotBlank() }
            ?: lead.lastMeaningfulTouchAt?.takeIf { it.isNotBlank() }
        val touchFormatted = formatHcmShortDateTime(touchIso)
        val isUncontactedAssigned = touchFormatted == null && lead.queueState.equals("ASSIGNED", ignoreCase = true)
        val touchText = when {
            touchFormatted != null -> "Chạm: $touchFormatted"
            isUncontactedAssigned -> "Chưa liên hệ"
            else -> null
        }
        return CrmLeadTimestampsSummary(
            sourceText = sourceText,
            assignedText = assignedText,
            touchText = touchText,
            isUncontactedAssigned = isUncontactedAssigned
        )
    }

    fun parseAnalyticsSummary(rootJson: JSONObject): CrmAnalyticsSummary {
        val data = rootJson.optJSONObject("data") ?: return CrmAnalyticsSummary()
        val funnelObj = data.optJSONObject("funnel") ?: JSONObject()
        return CrmAnalyticsSummary(
            funnel = CrmAnalyticsFunnelSummary(
                totalCycles = funnelObj.optInt("total_cycles", 0).coerceAtLeast(0),
                contactedCount = funnelObj.optInt("contacting_count", funnelObj.optInt("contacted_count", 0)).coerceAtLeast(0),
                interviewScheduledCount = funnelObj.optInt("interview_scheduled_count", 0).coerceAtLeast(0),
                pendingIntakeCount = funnelObj.optInt("pending_intake_count", 0).coerceAtLeast(0),
                convertedCount = funnelObj.optInt("converted_count", 0).coerceAtLeast(0),
                closedNoConvertCount = funnelObj.optInt("closed_no_convert_count", 0).coerceAtLeast(0)
            )
        )
    }

    internal fun parseLinkedWorkerProfile(obj: JSONObject?): CrmLinkedWorkerProfile? {
        if (obj == null) return null
        val workerId = obj.optString("worker_id", "").trim()
        if (workerId.isEmpty()) return null
        return CrmLinkedWorkerProfile(
            workerId = workerId,
            workerCode = obj.optNullString("worker_code"),
            hasCccd12 = obj.optBoolean("has_cccd_12", false),
            nationalId12 = obj.optNullString("national_id_12"),
            displayName = obj.optNullString("display_name"),
            dateOfBirth = obj.optNullString("date_of_birth"),
            gender = obj.optNullString("gender"),
            address = obj.optNullString("address")
        )
    }

    internal fun parseCycleIntakeStatus(obj: JSONObject?): CrmCycleIntakeStatus? {
        if (obj == null) return null
        val conversionId = obj.optString("conversion_id", "").trim()
        if (conversionId.isEmpty()) return null
        return CrmCycleIntakeStatus(
            conversionId = conversionId,
            conversionStatus = obj.optString("conversion_status", "WAITING_ENTRY").trim(),
            matchTier = obj.optString("match_tier", "TIER1_WORKER_ID").trim(),
            targetProjectId = obj.optNullString("target_project_id"),
            targetProjectName = obj.optNullString("target_project_name"),
            advisorAppUserId = obj.optNullString("advisor_app_user_id"),
            advisorDisplayName = obj.optNullString("advisor_display_name"),
            advisorRecruiterId = obj.optNullString("advisor_recruiter_id"),
            handoffNote = obj.optNullString("handoff_note"),
            candidateEntryId = obj.optNullString("candidate_entry_id"),
            actualEmployeeCode = obj.optNullString("actual_employee_code"),
            actualProjectId = obj.optNullString("actual_project_id"),
            actualProjectName = obj.optNullString("actual_project_name"),
            actualProviderType = obj.optNullString("actual_provider_type"),
            actualRecruiterId = obj.optNullString("actual_recruiter_id"),
            actualRecruiterName = obj.optNullString("actual_recruiter_name"),
            intakeConfirmationStatus = obj.optNullString("intake_confirmation_status"),
            firstWorkDate = obj.optNullString("first_work_date"),
            projectMismatch = obj.optBoolean("project_mismatch", false),
            sourceMismatch = obj.optBoolean("source_mismatch", false),
            hasMismatch = obj.optBoolean("has_mismatch", false),
            matchConfidenceNote = obj.optNullString("match_confidence_note"),
            openDisputeId = obj.optNullString("open_dispute_id"),
            openDisputeQldaStatus = obj.optNullString("open_dispute_qlda_status"),
            openDisputeQldaNote = obj.optNullString("open_dispute_qlda_note"),
            openDisputeQldaResponderName = obj.optNullString("open_dispute_qlda_responder_name"),
            canAcknowledgeOrDispute = obj.optBoolean("can_acknowledge_or_dispute", false)
        )
    }

    fun parsePendingHandoffsResponse(rootJson: JSONObject): CrmPendingHandoffsResponse {
        val data = rootJson.optJSONObject("data") ?: return CrmPendingHandoffsResponse()
        val items = data.optJSONArray("items").mapObjects { h ->
            CrmPendingHandoffItem(
                conversionId = h.optString("conversion_id", "").trim(),
                careCycleId = h.optString("care_cycle_id", "").trim(),
                workerId = h.optString("worker_id", "").trim(),
                workerCode = h.optNullString("worker_code"),
                fullName = h.optString("full_name", "").trim(),
                nationalId = h.optNullString("national_id"),
                nationalIdMasked = h.optNullString("national_id_masked"),
                phone = h.optNullString("phone"),
                targetProjectId = h.optString("target_project_id", "").trim(),
                targetProjectName = h.optNullString("target_project_name"),
                advisorAppUserId = h.optString("advisor_app_user_id", "").trim(),
                advisorDisplayName = h.optString("advisor_display_name", "").trim(),
                advisorRecruiterId = h.optNullString("advisor_recruiter_id"),
                handoffNote = h.optNullString("handoff_note"),
                createdAt = h.optString("created_at", "").trim(),
                protectionExpiresAt = h.optNullString("protection_expires_at")
            )
        }.filter { it.conversionId.isNotEmpty() }

        val qldaDisputes = data.optJSONArray("qlda_disputes").mapObjects { d ->
            CrmQldaPendingDisputeItem(
                disputeId = d.optString("dispute_id", "").trim(),
                entryId = d.optString("entry_id", "").trim(),
                careCycleId = d.optNullString("care_cycle_id"),
                workerId = d.optNullString("worker_id"),
                workerCode = d.optNullString("worker_code"),
                employeeCode = d.optString("employee_code", "").trim(),
                workerName = d.optString("worker_name", "").trim(),
                fullName = d.optString("full_name", "").trim().ifEmpty { d.optString("worker_name", "").trim() },
                nationalIdMasked = d.optNullString("national_id_masked"),
                phone = d.optNullString("phone"),
                projectId = d.optString("project_id", "").trim(),
                projectName = d.optNullString("project_name"),
                targetProjectId = d.optNullString("target_project_id"),
                targetProjectName = d.optNullString("target_project_name"),
                firstWorkDate = d.optString("first_work_date", "").trim(),
                liveEntryRecruiterName = d.optNullString("live_entry_recruiter_name"),
                entryCreatedByDisplayName = d.optNullString("entry_created_by_display_name"),
                claimantAppUserId = d.optString("claimant_app_user_id", "").trim(),
                claimantDisplayName = d.optString("claimant_display_name", "").trim(),
                reason = d.optString("reason", "").trim(),
                qldaResponseStatus = d.optString("qlda_response_status", "PENDING").trim(),
                version = d.optInt("version", 1).coerceAtLeast(1),
                createdAt = d.optString("created_at", "").trim()
            )
        }.filter { it.disputeId.isNotEmpty() }

        val totalCount = data.optInt("total_count", items.size).coerceAtLeast(0)
        val disputesCount = data.optInt("qlda_disputes_count", qldaDisputes.size).coerceAtLeast(0)
        val actionableTotal = data.optInt("actionable_total_count", totalCount + disputesCount).coerceAtLeast(0)
        return CrmPendingHandoffsResponse(
            totalCount = totalCount,
            items = items,
            qldaDisputesCount = disputesCount,
            qldaDisputes = qldaDisputes,
            actionableTotalCount = actionableTotal
        )
    }

    /**
     * `GET /api/crm/handoffs` strictly allows ONLY optional `project_id` query param!
     * NEVER append `status`, `page`, `page_size`, or any other parameter (server rejects with `400 INVALID_QUERY`).
     */
    fun buildPendingHandoffsQueryPath(projectId: String? = null): String {
        val cleanProjectId = projectId?.trim()?.takeIf { it.isNotEmpty() } ?: return "/api/crm/handoffs"
        val built = "https://placeholder.local/api/crm/handoffs".toHttpUrl().newBuilder()
            .addQueryParameter("project_id", cleanProjectId)
            .build()
        return "/api/crm/handoffs?${built.encodedQuery}"
    }

    fun parseCrmCatalogs(rootJson: JSONObject): CrmCatalogs {
        val data = rootJson.optJSONObject("data") ?: return CrmCatalogs()
        return CrmCatalogs(
            projects = data.optJSONArray("projects").mapObjects { p ->
                CrmProjectOption(
                    projectId = p.optString("project_id", "").trim(),
                    displayName = p.optString("display_name", "").trim(),
                    active = p.optBoolean("active", true)
                )
            }.filter { it.projectId.isNotEmpty() },
            industrialParks = data.optJSONArray("industrial_parks").mapObjects { ip ->
                CrmIndustrialParkOption(
                    industrialParkId = ip.optString("industrial_park_id", "").trim(),
                    displayName = ip.optString("display_name", "").trim(),
                    provinceId = ip.optNullString("province_id"),
                    provinceName = ip.optNullString("province_name"),
                    active = ip.optBoolean("active", true)
                )
            }.filter { it.industrialParkId.isNotEmpty() },
            provinces = data.optJSONArray("provinces").mapObjects { pr ->
                CrmProvinceOption(
                    provinceId = pr.optString("province_id", "").trim(),
                    displayName = pr.optString("display_name", "").trim(),
                    active = pr.optBoolean("active", true)
                )
            }.filter { it.provinceId.isNotEmpty() },
            tags = data.optJSONArray("tags").mapObjects(::parseTagRef).filter { it.tagId.isNotEmpty() },
            crmAssignees = data.optJSONArray("crm_assignees").mapObjects { a ->
                CrmAssigneeOption(
                    appUserId = a.optString("app_user_id", "").trim(),
                    displayName = a.optString("display_name", "").trim(),
                    roles = a.optStringList("roles")
                )
            }.filter { it.appUserId.isNotEmpty() },
            branches = data.optJSONArray("branches").mapObjects { b ->
                CrmBranchOption(
                    branchId = b.optString("branch_id", "").trim(),
                    branchCode = b.optString("branch_code", "").trim(),
                    displayName = b.optString("display_name", "").trim()
                )
            }.filter { it.branchId.isNotEmpty() },
            channels = data.optJSONArray("channels").mapObjects { c ->
                CrmChannelOption(
                    channelAccountId = c.optString("channel_account_id", "").trim(),
                    displayName = c.optString("display_name", "").trim(),
                    branchCode = c.optNullString("branch_code"),
                    channelKind = c.optNullString("channel_kind"),
                    active = c.optBoolean("active", true)
                )
            }.filter { it.channelAccountId.isNotEmpty() }
        )
    }

    fun parseCrmNotifications(rootJson: JSONObject, stripPiiForBod: Boolean = false): CrmNotificationsPage {
        val data = rootJson.optJSONObject("data") ?: return CrmNotificationsPage(0, emptyList())
        if (stripPiiForBod) {
            return CrmNotificationsPage(unreadCount = 0, items = emptyList())
        }
        val items = data.optJSONArray("items").mapObjects { n ->
            CrmNotificationItem(
                notificationId = n.optString("notification_id", "").trim(),
                kind = n.optString("kind", "PROJECT_APPOINTMENT").trim(),
                careCycleId = n.optNullString("care_cycle_id"),
                appointmentId = n.optNullString("appointment_id"),
                disputeId = n.optNullString("dispute_id"),
                projectId = n.optNullString("project_id"),
                title = n.optString("title", "").trim(),
                body = n.optString("body", "").trim(),
                deepLinkPath = n.optString("deep_link_path", "/crm").trim(),
                isRead = n.optBoolean("is_read", false),
                readAt = n.optNullString("read_at"),
                createdAt = n.optString("created_at", "").trim()
            )
        }.filter { it.notificationId.isNotEmpty() }
        return CrmNotificationsPage(
            unreadCount = data.optInt("unread_count", 0).coerceAtLeast(0),
            items = items
        )
    }

    fun parseLeadsPage(rootJson: JSONObject, canManageCrm: Boolean): CrmLeadsPage {
        val data = rootJson.optJSONObject("data") ?: return CrmLeadsPage(
            items = emptyList(),
            pagination = CrmPagination(),
            poolCounts = CrmPoolCounts()
        )
        val pagObj = data.optJSONObject("pagination") ?: JSONObject()
        val countsObj = data.optJSONObject("pool_counts") ?: JSONObject()
        val items = data.optJSONArray("items")
            .mapObjects { parseCareCycleItem(it, canManageCrm) }
            .filter { it.careCycleId.isNotEmpty() }
        return CrmLeadsPage(
            items = items,
            pagination = CrmPagination(
                page = pagObj.optInt("page", 1).coerceAtLeast(1),
                pageSize = pagObj.optInt("page_size", 20).coerceAtLeast(1),
                totalCount = pagObj.optInt("total_count", items.size).coerceAtLeast(0),
                totalPages = pagObj.optInt("total_pages", 1).coerceAtLeast(1)
            ),
            poolCounts = if (canManageCrm) {
                CrmPoolCounts(
                    commonPoolQueued = countsObj.optInt("common_pool_queued", 0),
                    generalQueued = countsObj.optInt("general_queued", 0),
                    vendorOffboardingQueued = countsObj.optInt("vendor_offboarding_queued", 0),
                    assignedActive = countsObj.optInt("assigned_active", 0),
                    stopCareProposedCount = countsObj.optInt("stop_care_proposed_count", 0),
                    stopCareArchived = countsObj.optInt("stop_care_archived", 0)
                )
            } else {
                CrmPoolCounts()
            }
        )
    }

    fun parseCareCycleDetail(rootJson: JSONObject, canManageCrm: Boolean): CrmCareCycleDetail {
        val data = rootJson.optJSONObject("data")
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "CONTRACT_INVALID",
                message = "Phản hồi hồ sơ CRM không hợp lệ."
            )
        val cycleObj = data.optJSONObject("cycle")
            ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "CONTRACT_INVALID",
                message = "Thiếu thông tin chu kỳ chăm sóc CRM."
            )
        val contactObj = data.optJSONObject("contact") ?: JSONObject()
        val phones = data.optJSONArray("phones").mapObjects { p ->
            CrmContactPhoneItem(
                contactPhoneId = p.optString("contact_phone_id", ""),
                phoneNormalized = p.optString("phone_normalized", ""),
                isPrimary = p.optBoolean("is_primary", false),
                isSharedPhone = p.optBoolean("is_shared_phone", false),
                active = p.optBoolean("active", true)
            )
        }
        val primaryPhoneFromPhones = phones.firstOrNull { it.isPrimary }?.phoneNormalized
            ?: phones.firstOrNull()?.phoneNormalized
        val parsedCycle = parseCareCycleItem(
            obj = cycleObj,
            canManageCrm = canManageCrm,
            fallbackFullName = contactObj.optString("full_name", ""),
            fallbackPrimaryPhone = primaryPhoneFromPhones,
            fallbackDoNotContact = contactObj.optBoolean("do_not_contact", false),
            fallbackWorkerId = contactObj.optNullString("worker_id"),
            fallbackWorkerCode = contactObj.optNullString("worker_code")
        )
        val contact = CrmContactDetail(
            contactId = contactObj.optString("contact_id", parsedCycle.contactId),
            fullName = contactObj.optString("full_name", parsedCycle.fullName),
            birthYear = if (contactObj.has("birth_year") && !contactObj.isNull("birth_year")) {
                contactObj.optInt("birth_year", 0).takeIf { it > 1900 }
            } else null,
            gender = contactObj.optNullString("gender"),
            desiredProvinceId = contactObj.optNullString("desired_province_id"),
            desiredIndustrialParkId = contactObj.optNullString("desired_industrial_park_id"),
            desiredProjectId = contactObj.optNullString("desired_project_id"),
            areaText = contactObj.optNullString("area_text"),
            demandNote = contactObj.optNullString("demand_note"),
            doNotContact = contactObj.optBoolean("do_not_contact", false),
            dncReason = contactObj.optNullString("dnc_reason"),
            workerId = contactObj.optNullString("worker_id"),
            workerCode = contactObj.optNullString("worker_code"),
            version = contactObj.optInt("version", 1).coerceAtLeast(1)
        )
        val topIntakeStatus = parseCycleIntakeStatus(data.optJSONObject("intake_status")) ?: parsedCycle.intakeStatus
        val linkedWorkerProfile = parseLinkedWorkerProfile(data.optJSONObject("linked_worker_profile"))
        val hydratedCycle = if (parsedCycle.intakeStatus == null && topIntakeStatus != null) {
            parsedCycle.copy(intakeStatus = topIntakeStatus)
        } else {
            parsedCycle
        }
        return CrmCareCycleDetail(
            cycle = hydratedCycle,
            protectionExpiresAt = data.optNullString("protection_expires_at"),
            contact = contact,
            phones = phones,
            leadSources = data.optJSONArray("lead_sources").mapObjects { ls ->
                val rawCtx = ls.optJSONObject("raw_context")?.let { rc ->
                    CrmLeadSourceRawContext(
                        fbCampaignName = rc.optNullString("fb_campaign_name"),
                        adName = rc.optNullString("ad_name"),
                        quangCao = rc.optNullString("quang_cao"),
                        adId = rc.optNullString("ad_id"),
                        quangCaoId = rc.optNullString("quang_cao_id"),
                        facebookPageName = rc.optNullString("facebook_page_name"),
                        pageTen = rc.optNullString("page_ten"),
                        entryType = rc.optNullString("entry_type")
                    )
                }
                CrmLeadSourceItem(
                    leadSourceId = ls.optString("lead_source_id", ""),
                    sourceChannel = ls.optString("source_channel", "MANUAL"),
                    briefId = ls.optNullString("brief_id"),
                    capturedAt = ls.optString("captured_at", ""),
                    rawContext = rawCtx
                )
            },
            attempts = data.optJSONArray("attempts").mapObjects { at ->
                CrmAttemptHistoryItem(
                    attemptId = at.optString("attempt_id", ""),
                    actorAppUserId = at.optString("actor_app_user_id", ""),
                    actorDisplayName = at.optString("actor_display_name", ""),
                    channel = at.optString("channel", "CALL"),
                    direction = at.optString("direction", "OUTBOUND"),
                    outcomeCode = at.optString("outcome_code", "OTHER"),
                    isMeaningfulTwoWay = at.optBoolean("is_meaningful_two_way", false),
                    summaryNote = at.optNullString("summary_note"),
                    nextActionDueAt = at.optNullString("next_action_due_at"),
                    createdAt = at.optString("created_at", "")
                )
            },
            appointments = data.optJSONArray("appointments").mapObjects { ap ->
                CrmAppointmentItem(
                    appointmentId = ap.optString("appointment_id", ""),
                    appointmentKind = ap.optString("appointment_kind", "INTERVIEW"),
                    status = ap.optString("status", "SCHEDULED"),
                    scheduledAt = ap.optString("scheduled_at", ""),
                    scheduledDateVn = ap.optString("scheduled_date_vn", ""),
                    targetProjectId = ap.optNullString("target_project_id"),
                    targetIndustrialParkId = ap.optNullString("target_industrial_park_id"),
                    handoffPhoneNormalized = ap.optNullString("handoff_phone_normalized"),
                    note = ap.optNullString("note"),
                    version = ap.optInt("version", 1).coerceAtLeast(1)
                )
            },
            conversions = data.optJSONArray("conversions").mapObjects { cv ->
                CrmConversionItem(
                    conversionId = cv.optString("conversion_id", ""),
                    matchTier = cv.optString("match_tier", "TIER1_WORKER_ID"),
                    status = cv.optString("status", "WAITING_ENTRY"),
                    protectionExpiresAt = cv.optString("protection_expires_at", ""),
                    workerId = cv.optNullString("worker_id"),
                    entryId = cv.optNullString("entry_id"),
                    targetProjectId = cv.optNullString("target_project_id"),
                    matchConfidenceNote = cv.optNullString("match_confidence_note"),
                    reconcileReason = cv.optNullString("reconcile_reason"),
                    confirmedAt = cv.optNullString("confirmed_at"),
                    version = cv.optInt("version", 1).coerceAtLeast(1)
                )
            },
            linkedWorkerProfile = linkedWorkerProfile,
            intakeStatus = topIntakeStatus
        )
    }

    fun parsePhoneCheckResult(rootJson: JSONObject): CrmPhoneCheckResult {
        val data = rootJson.optJSONObject("data") ?: JSONObject()
        val ex = data.optJSONObject("existing_crm")?.let { e ->
            CrmExistingPhoneSummary(
                exists = e.optBoolean("exists", false),
                isSharedPhone = e.optBoolean("is_shared_phone", false),
                doNotContact = e.optBoolean("do_not_contact", false),
                openQueueState = e.optNullString("open_queue_state"),
                isProtected = e.optBoolean("is_protected", false),
                assignedDisplayName = e.optNullString("assigned_display_name"),
                protectionExpiresAt = e.optNullString("protection_expires_at")
            )
        }
        val fw = data.optJSONObject("former_worker")?.let { f ->
            CrmFormerWorkerSummary(
                workerId = f.optString("worker_id", ""),
                workerCode = f.optNullString("worker_code"),
                displayName = f.optString("display_name", ""),
                currentStatus = f.optNullString("current_status"),
                lastProjectName = f.optNullString("last_project_name"),
                lastOffDate = f.optNullString("last_off_date"),
                daysSinceOff = if (f.has("days_since_off") && !f.isNull("days_since_off")) {
                    f.optInt("days_since_off", 0)
                } else null
            )
        }
        return CrmPhoneCheckResult(
            phoneNormalized = data.optString("phone_normalized", ""),
            existingCrm = ex,
            formerWorker = fw
        )
    }

    fun parseDisputeLookupItems(rootJson: JSONObject): List<CrmDisputeLookupItem> {
        val data = rootJson.optJSONObject("data") ?: return emptyList()
        return data.optJSONArray("items").mapObjects { item ->
            CrmDisputeLookupItem(
                entryId = item.optString("entry_id", ""),
                workerCode = item.optNullString("worker_code"),
                employeeCode = item.optString("employee_code", ""),
                workerName = item.optNullString("worker_name"),
                projectId = item.optString("project_id", ""),
                projectName = item.optString("project_name", ""),
                firstWorkDate = item.optString("first_work_date", ""),
                entryRecruiterName = item.optString("entry_recruiter_name", ""),
                crmConversionStatus = item.optNullString("crm_conversion_status"),
                crmOwnerName = item.optNullString("crm_owner_name"),
                hasOpenDisputeByMe = item.optBoolean("has_open_dispute_by_me", false)
            )
        }.filter { it.entryId.isNotEmpty() }
    }

    // Note: `GET /api/crm/disputes` returns flat `{ page, page_size, total, items }` inside `data`!
    fun parseDisputesPage(rootJson: JSONObject): CrmDisputesPage {
        val data = rootJson.optJSONObject("data") ?: return CrmDisputesPage(1, 20, 0, emptyList())
        val items = data.optJSONArray("items").mapObjects { d ->
            CrmDisputeItem(
                disputeId = d.optString("dispute_id", ""),
                entryId = d.optString("entry_id", ""),
                workerCode = d.optNullString("worker_code"),
                employeeCode = d.optString("employee_code", ""),
                workerName = d.optNullString("worker_name"),
                projectId = d.optString("project_id", ""),
                projectName = d.optString("project_name", ""),
                firstWorkDate = d.optString("first_work_date", ""),
                careCycleId = d.optNullString("care_cycle_id"),
                claimantDisplayName = d.optNullString("claimant_display_name"),
                status = d.optString("status", "OPEN"),
                reason = d.optString("reason", ""),
                resolutionNote = d.optNullString("resolution_note"),
                createdAt = d.optString("created_at", ""),
                version = d.optInt("version", 1).coerceAtLeast(1),
                qldaResponseStatus = d.optNullString("qlda_response_status"),
                qldaResponseNote = d.optNullString("qlda_response_note"),
                qldaRespondedByAppUserId = d.optNullString("qlda_responded_by_app_user_id"),
                qldaRespondedByName = d.optNullString("qlda_responded_by_display_name")
                    ?: d.optNullString("qlda_responded_by_name"),
                qldaRespondedAt = d.optNullString("qlda_responded_at"),
                liveEntryRecruiterName = d.optNullString("live_entry_recruiter_name")
            )
        }.filter { it.disputeId.isNotEmpty() }
        return CrmDisputesPage(
            page = data.optInt("page", 1).coerceAtLeast(1),
            pageSize = data.optInt("page_size", 20).coerceAtLeast(1),
            total = data.optInt("total", items.size).coerceAtLeast(0),
            items = items
        )
    }

    fun parsePresetsFromPolicyResponse(rootJson: JSONObject): List<CrmFilterPreset> {
        val data = rootJson.optJSONObject("data") ?: return emptyList()
        return data.optJSONArray("presets").mapObjects(::parseFilterPreset).filter { it.presetId.isNotEmpty() }
    }

    private val PRESET_BOOLEAN_KEYS = setOf(
        "only_overdue",
        "only_new_inbound",
        "only_reapplied_dnc",
        "only_stop_care_proposed",
        "only_with_phone"
    )

    internal fun parsePresetTagIds(fp: JSONObject): List<String> {
        if (!fp.has("tag_ids") || fp.isNull("tag_ids")) return emptyList()
        return when (val raw = fp.opt("tag_ids")) {
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    if (raw.isNull(i)) continue
                    val value = (raw.opt(i) as? String)?.trim().orEmpty()
                    if (value.isNotEmpty()) add(value)
                }
            }.distinct()
            is String -> raw.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            else -> emptyList()
        }
    }

    internal fun parsePresetBoolean(fp: JSONObject, key: String): Boolean? {
        if (!fp.has(key) || fp.isNull(key)) return null
        return when (val raw = fp.opt(key)) {
            is Boolean -> raw
            is String -> when (raw.trim().lowercase(Locale.ROOT)) {
                "true", "1" -> true
                "false", "0" -> false
                else -> null
            }
            is Number -> raw.toInt() != 0
            else -> null
        }
    }

    fun buildLeadsFilterPresetPayload(
        filter: CrmLeadsFilterState,
        canManageCrm: Boolean
    ): JSONObject {
        val cleanTags = filter.tagIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(50)
        val effectivePoolView = if (canManageCrm) {
            filter.poolView.trim().uppercase(Locale.ROOT).takeIf {
                it in setOf("MINE", "COMMON_POOL", "ASSIGNED", "STOP_CARE")
            } ?: "MINE"
        } else {
            "MINE"
        }
        return JSONObject().apply {
            put("kind", "LEADS_FILTER")
            put("pool_view", effectivePoolView)
            put("stage", filter.stage?.trim().orEmpty())
            put("schedule_filter", filter.scheduleFilter?.trim().orEmpty())
            put("tag_ids", JSONArray(cleanTags))
            put("source_channel", filter.sourceChannel?.trim().orEmpty())
            filter.sourceBranchId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                put("source_branch_id", it)
            }
            filter.sourceChannelAccountId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                put("source_channel_account_id", it)
            }
            put("target_project_id", filter.targetProjectId?.trim().orEmpty())
            filter.targetIndustrialParkId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                put("target_industrial_park_id", it)
            }
            put("search", filter.search.trim())
            put("only_overdue", filter.onlyOverdue)
            put("only_new_inbound", filter.onlyNewInbound)
            put("only_reapplied_dnc", false)
            put("only_stop_care_proposed", filter.onlyStopCareProposed)
            filter.onlyWithPhone?.let { put("only_with_phone", it) }
        }
    }

    fun applyLeadsFilterPreset(
        preset: CrmFilterPreset,
        canManageCrm: Boolean
    ): CrmLeadsFilterState {
        val fp = preset.filterPayload
        val resolvedTagIds = if (preset.tagIds.isNotEmpty()) {
            preset.tagIds
        } else {
            fp["tag_ids"]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                .orEmpty()
        }
        fun flag(key: String): Boolean {
            return preset.booleanFlags[key]
                ?: fp[key]?.trim()?.equals("true", ignoreCase = true)
                ?: false
        }
        val nullableOnlyWithPhone = preset.booleanFlags["only_with_phone"]
            ?: when (fp["only_with_phone"]?.trim()?.lowercase(Locale.ROOT)) {
                "true" -> true
                "false" -> false
                else -> null
            }
        val rawPoolView = fp["pool_view"]?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
            ?: when (fp["queue_state"]?.trim()?.uppercase(Locale.ROOT)) {
                "QUEUED" -> "COMMON_POOL"
                "ASSIGNED" -> "ASSIGNED"
                else -> "MINE"
            }
        return CrmLeadsFilterState(
            poolView = if (canManageCrm && rawPoolView in setOf("MINE", "COMMON_POOL", "ASSIGNED", "STOP_CARE")) {
                rawPoolView
            } else {
                "MINE"
            },
            stage = fp["stage"]?.trim()?.takeIf { it.isNotEmpty() },
            scheduleFilter = fp["schedule_filter"]?.trim()?.takeIf { it.isNotEmpty() },
            tagIds = resolvedTagIds,
            sourceChannel = fp["source_channel"]?.trim()?.takeIf { it.isNotEmpty() },
            sourceBranchId = fp["source_branch_id"]?.trim()?.takeIf { it.isNotEmpty() },
            sourceChannelAccountId = fp["source_channel_account_id"]?.trim()?.takeIf { it.isNotEmpty() },
            targetProjectId = fp["target_project_id"]?.trim()?.takeIf { it.isNotEmpty() },
            targetIndustrialParkId = fp["target_industrial_park_id"]?.trim()?.takeIf { it.isNotEmpty() },
            search = fp["search"]?.trim().orEmpty(),
            onlyOverdue = flag("only_overdue"),
            onlyNewInbound = flag("only_new_inbound"),
            onlyStopCareProposed = flag("only_stop_care_proposed"),
            onlyWithPhone = nullableOnlyWithPhone,
            page = 1
        )
    }

    internal fun parseFilterPreset(obj: JSONObject): CrmFilterPreset {
        val payloadMap = LinkedHashMap<String, String>()
        val booleanFlags = LinkedHashMap<String, Boolean>()
        var parsedTagIds: List<String> = emptyList()
        var parsedKind: String? = null
        val fp = obj.optJSONObject("filter_payload")
        if (fp != null) {
            parsedTagIds = parsePresetTagIds(fp)
            if (parsedTagIds.isNotEmpty()) {
                payloadMap["tag_ids"] = parsedTagIds.joinToString(",")
            }
            parsedKind = fp.optNullString("kind")
            val keys = fp.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (fp.isNull(k) || k == "tag_ids") continue
                when (val raw = fp.opt(k)) {
                    is Boolean -> {
                        booleanFlags[k] = raw
                        payloadMap[k] = raw.toString()
                    }
                    is String -> {
                        val trimmed = raw.trim()
                        payloadMap[k] = trimmed
                        if (k in PRESET_BOOLEAN_KEYS) {
                            parsePresetBoolean(fp, k)?.let { booleanFlags[k] = it }
                        }
                    }
                    is Number -> {
                        payloadMap[k] = raw.toString()
                        if (k in PRESET_BOOLEAN_KEYS) {
                            booleanFlags[k] = raw.toInt() != 0
                        }
                    }
                    is JSONArray -> {
                        val items = buildList {
                            for (i in 0 until raw.length()) {
                                if (!raw.isNull(i)) {
                                    (raw.opt(i) as? String)?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                                }
                            }
                        }
                        if (items.isNotEmpty()) {
                            payloadMap[k] = items.joinToString(",")
                        }
                    }
                }
            }
        }
        return CrmFilterPreset(
            presetId = obj.optString("preset_id", "").trim(),
            name = obj.optString("name", "").trim(),
            scopeKind = obj.optString("scope_kind", "PERSONAL"),
            ownerAppUserId = obj.optNullString("owner_app_user_id"),
            filterPayload = payloadMap,
            version = obj.optInt("version", 1).coerceAtLeast(1),
            tagIds = parsedTagIds,
            booleanFlags = booleanFlags,
            kind = parsedKind
        )
    }

    internal fun parseTagRef(obj: JSONObject): CrmTagRef = CrmTagRef(
        tagId = obj.optString("tag_id", "").trim(),
        code = obj.optString("code", "").trim(),
        label = obj.optString("label", "").trim(),
        colorKey = obj.optString("color_key", "blue").trim().ifEmpty { "blue" },
        stageHint = obj.optNullString("stage_hint"),
        sortOrder = obj.optInt("sort_order", 100),
        isSystemSeed = obj.optBoolean("is_system_seed", false),
        active = obj.optBoolean("active", true)
    )

    private fun parseCareCycleItem(
        obj: JSONObject,
        canManageCrm: Boolean,
        fallbackFullName: String = "",
        fallbackPrimaryPhone: String? = null,
        fallbackDoNotContact: Boolean = false,
        fallbackWorkerId: String? = null,
        fallbackWorkerCode: String? = null
    ): CrmCareCycleItem {
        val rawOriginKind = obj.optNullString("offboarding_origin_kind")
        val redactVendor = !canManageCrm && rawOriginKind.equals("VENDOR", ignoreCase = true)
        return CrmCareCycleItem(
            careCycleId = obj.optString("care_cycle_id", "").trim(),
            contactId = obj.optString("contact_id", "").trim(),
            fullName = obj.optString("full_name", "").trim().ifEmpty { fallbackFullName },
            primaryPhone = obj.optNullString("primary_phone") ?: fallbackPrimaryPhone,
            phoneMasked = obj.optBoolean("phone_masked", false),
            doNotContact = obj.optBoolean("do_not_contact", fallbackDoNotContact),
            workerId = obj.optNullString("worker_id") ?: fallbackWorkerId,
            workerCode = obj.optNullString("worker_code") ?: fallbackWorkerCode,
            queueState = obj.optString("queue_state", "ASSIGNED"),
            stage = obj.optString("stage", "NEW"),
            assignedAppUserId = obj.optNullString("assigned_app_user_id"),
            assignedDisplayName = obj.optNullString("assigned_display_name"),
            assignedAt = obj.optNullString("assigned_at"),
            assignmentOrigin = obj.optNullString("assignment_origin"),
            priorityReclaimDueAt = obj.optNullString("priority_reclaim_due_at"),
            lastReclaimReason = obj.optNullString("last_reclaim_reason"),
            reclaimedToPoolCount = obj.optInt("reclaimed_to_pool_count", 0),
            firstAttemptAt = obj.optNullString("first_attempt_at"),
            lastAttemptAt = obj.optNullString("last_attempt_at"),
            lastMeaningfulTouchAt = obj.optNullString("last_meaningful_touch_at"),
            lastOutcomeCode = obj.optNullString("last_outcome_code"),
            nextActionDueAt = obj.optNullString("next_action_due_at"),
            latestSourceChannel = obj.optNullString("latest_source_channel"),
            targetProjectId = obj.optNullString("target_project_id"),
            targetProjectName = obj.optNullString("target_project_name"),
            targetIndustrialParkId = obj.optNullString("target_industrial_park_id"),
            targetIndustrialParkName = obj.optNullString("target_industrial_park_name"),
            hasNewInboundTouch = obj.optBoolean("has_new_inbound_touch", false),
            reappliedAfterDnc = obj.optBoolean("reapplied_after_dnc", false),
            offboardingOriginKind = if (redactVendor) null else rawOriginKind,
            offboardingPartnerName = if (redactVendor) null else obj.optNullString("offboarding_partner_name"),
            offboardingLastProjectName = obj.optNullString("offboarding_last_project_name"),
            offboardingLastOffDate = obj.optNullString("offboarding_last_off_date"),
            daysSinceOff = if (obj.has("days_since_off") && !obj.isNull("days_since_off")) {
                obj.optInt("days_since_off", 0)
            } else null,
            offboardingLeaveReason = obj.optNullString("offboarding_leave_reason"),
            stopCareProposedAt = obj.optNullString("stop_care_proposed_at"),
            stopCareProposedByDisplayName = obj.optNullString("stop_care_proposed_by_display_name"),
            stopCareProposedReasonCode = obj.optNullString("stop_care_proposed_reason_code"),
            stopCareProposedNote = obj.optNullString("stop_care_proposed_note"),
            archivedToStopCare = obj.optBoolean("archived_to_stop_care", false),
            stopCareReasonCode = obj.optNullString("stop_care_reason_code"),
            stopCareNote = obj.optNullString("stop_care_note"),
            tags = obj.optJSONArray("tags").mapObjects(::parseTagRef),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            createdAt = obj.optString("created_at", ""),
            intakeStatus = parseCycleIntakeStatus(obj.optJSONObject("intake_status")),
            sourceChannelAccountId = obj.optNullString("source_channel_account_id"),
            sourceChannelName = obj.optNullString("source_channel_name"),
            sourceExternalAccountId = obj.optNullString("source_external_account_id"),
            sourceBranchId = obj.optNullString("source_branch_id"),
            sourceBranchCode = obj.optNullString("source_branch_code"),
            sourceBranchName = obj.optNullString("source_branch_name"),
            unconfiguredFacebookPage = obj.optBoolean("unconfigured_facebook_page", false),
            latestEntryType = obj.optNullString("latest_entry_type"),
            latestAdId = obj.optNullString("latest_ad_id"),
            latestAdName = obj.optNullString("latest_ad_name"),
            latestFbCampaignName = obj.optNullString("latest_fb_campaign_name"),
            latestSourceAt = obj.optNullString("latest_source_at")
        )
    }

    fun buildLeadsQueryPath(filter: CrmLeadsFilterState, canManageCrm: Boolean): String {
        val builder = "https://placeholder.local/api/crm/leads".toHttpUrl().newBuilder()
        val effectivePoolView = if (canManageCrm) {
            filter.poolView.uppercase(Locale.ROOT).takeIf {
                it in setOf("MINE", "COMMON_POOL", "ASSIGNED", "STOP_CARE")
            } ?: "MINE"
        } else {
            "MINE" // CRM_AGENT hard lock
        }
        builder.addQueryParameter("pool_view", effectivePoolView)
        filter.stage?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("stage", it.uppercase(Locale.ROOT))
        }
        filter.scheduleFilter?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("schedule_filter", it.uppercase(Locale.ROOT))
        }
        val cleanTags = filter.tagIds.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.distinct().take(50)
        if (cleanTags.isNotEmpty()) {
            builder.addQueryParameter("tag_ids", cleanTags.joinToString(","))
        }
        filter.sourceChannel?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("source_channel", it.uppercase(Locale.ROOT))
        }
        filter.sourceBranchId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("source_branch_id", it)
        }
        filter.sourceChannelAccountId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("source_channel_account_id", it)
        }
        filter.targetProjectId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("target_project_id", it)
        }
        filter.targetIndustrialParkId?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("target_industrial_park_id", it)
        }
        filter.search.trim().takeIf { it.isNotEmpty() }?.take(120)?.let {
            builder.addQueryParameter("search", it)
        }
        if (filter.onlyOverdue) {
            builder.addQueryParameter("only_overdue", "true")
        }
        if (filter.onlyNewInbound) {
            builder.addQueryParameter("only_new_inbound", "true")
        }
        if (filter.onlyStopCareProposed) {
            builder.addQueryParameter("only_stop_care_proposed", "true")
        }
        filter.onlyWithPhone?.let {
            builder.addQueryParameter("only_with_phone", it.toString())
        }
        builder.addQueryParameter("page", filter.page.coerceIn(1, 10_000).toString())
        builder.addQueryParameter("page_size", filter.pageSize.coerceIn(1, 100).toString())
        val built = builder.build()
        val encodedQuery = built.encodedQuery
        return if (encodedQuery.isNullOrEmpty()) "/api/crm/leads" else "/api/crm/leads?$encodedQuery"
    }
}

class CrmService(
    private val httpClient: BackendHttpClient
) {
    suspend fun fetchAccess(clearSessionOn401: Boolean = false): CrmAccess {
        val json = httpClient.getJson(pathWithQuery = "/api/crm/access", clearSessionOn401 = clearSessionOn401)
        return CrmContract.parseCrmAccess(json)
    }

    suspend fun fetchCatalogs(clearSessionOn401: Boolean = true): CrmCatalogs {
        val json = httpClient.getJson(pathWithQuery = "/api/crm/catalogs", clearSessionOn401 = clearSessionOn401)
        return CrmContract.parseCrmCatalogs(json)
    }

    suspend fun fetchNotifications(
        limit: Int = 25,
        stripPiiForBod: Boolean = false,
        clearSessionOn401: Boolean = false
    ): CrmNotificationsPage {
        val safeLimit = limit.coerceIn(1, 100)
        val json = httpClient.getJson(
            pathWithQuery = "/api/crm/notifications?limit=$safeLimit",
            clearSessionOn401 = clearSessionOn401
        )
        return CrmContract.parseCrmNotifications(json, stripPiiForBod = stripPiiForBod)
    }

    /**
     * `POST /api/crm/notifications` uses `z.strictObject` WITHOUT `idempotency_key`!
     * NEVER inject `"idempotency_key"` into `bodyJson`.
     */
    suspend fun markNotificationsRead(
        notificationIds: List<String>? = null,
        markAll: Boolean = false
    ): Int {
        val body = JSONObject()
        if (markAll) {
            body.put("mark_all", true)
        } else {
            val arr = JSONArray()
            notificationIds.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }.take(200).forEach { arr.put(it) }
            body.put("notification_ids", arr)
        }
        val res = httpClient.postJson(path = "/api/crm/notifications", bodyJson = body)
        return res.optJSONObject("data")?.optInt("unread_count", 0) ?: 0
    }

    suspend fun fetchLeads(
        filter: CrmLeadsFilterState,
        canManageCrm: Boolean,
        clearSessionOn401: Boolean = true
    ): CrmLeadsPage {
        val path = CrmContract.buildLeadsQueryPath(filter, canManageCrm)
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return CrmContract.parseLeadsPage(json, canManageCrm = canManageCrm)
    }

    /**
     * `POST /api/crm/leads/phone-check` uses `z.strictObject` WITHOUT `idempotency_key`!
     * NEVER inject `"idempotency_key"` into `bodyJson`.
     */
    suspend fun checkPhoneLive(phone: String): CrmPhoneCheckResult {
        val body = JSONObject().put("phone", phone.trim())
        val json = httpClient.postJson(path = "/api/crm/leads/phone-check", bodyJson = body)
        return CrmContract.parsePhoneCheckResult(json)
    }

    suspend fun createManualLead(
        input: CrmCreateLeadInput,
        idempotencyKey: String
    ): CrmCreateLeadResult {
        val body = JSONObject()
            .put("full_name", input.fullName.trim())
            .put("phone", input.phone.trim())
            .put("source_channel", input.sourceChannel)
            .put("assign_to_self", input.assignToSelf)
            .put("is_shared_phone", input.isSharedPhone)
        input.desiredProjectId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("desired_project_id", it) }
        input.desiredIndustrialParkId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("desired_industrial_park_id", it) }
        input.desiredProvinceId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("desired_province_id", it) }
        input.areaText?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("area_text", it.take(200)) }
        input.demandNote?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("demand_note", it.take(1000)) }
        input.birthYear?.takeIf { it in 1940..2020 }?.let { body.put("birth_year", it) }
        input.gender?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("gender", it.take(32)) }

        val json = httpClient.postJson(
            path = "/api/crm/leads",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmCreateLeadResult(
            contactId = data.optString("contact_id", ""),
            careCycleId = data.optString("care_cycle_id", ""),
            queueState = data.optString("queue_state", "ASSIGNED"),
            stage = data.optString("stage", "NEW"),
            dedupOutcome = data.optString("dedup_outcome", "NEW_CONTACT_AND_CYCLE"),
            reappliedAfterDnc = data.optBoolean("reapplied_after_dnc", false),
            replayed = data.optBoolean("replayed", false)
        )
    }

    suspend fun fetchLeadDetail(
        careCycleId: String,
        canManageCrm: Boolean
    ): CrmCareCycleDetail {
        val cleanId = careCycleId.trim()
        val json = httpClient.getJson(pathWithQuery = "/api/crm/leads/$cleanId")
        return CrmContract.parseCareCycleDetail(json, canManageCrm = canManageCrm)
    }

    /**
     * Verified contract: `POST /api/crm/leads/{careCycleId}/attempts` (NEVER `/activities`!).
     * Attaches `Idempotency-Key` in HTTP header ONLY.
     */
    suspend fun recordContactAttempt(
        careCycleId: String,
        input: CrmRecordAttemptInput,
        canManageCrm: Boolean,
        idempotencyKey: String
    ): CrmRecordAttemptResult {
        val safeOutcome = if (!canManageCrm && input.outcomeCode == "CONNECTED_DO_NOT_CONTACT") {
            "CONNECTED_NOT_INTERESTED"
        } else {
            input.outcomeCode
        }
        val body = JSONObject()
            .put("expected_version", input.expectedVersion.coerceAtLeast(1))
            .put("channel", input.channel)
            .put("direction", input.direction)
            .put("outcome_code", safeOutcome)
            .put("is_meaningful_two_way", safeOutcome in CrmContract.MEANINGFUL_OUTCOMES)
        input.summaryNote?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("summary_note", it.take(2000)) }
        input.nextActionDueAt?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("next_action_due_at", it) }
        val safeNewStage = input.newStage?.takeIf { canManageCrm || it != "CLOSED_NO_CONVERT" }
        safeNewStage?.takeIf { it.isNotBlank() && it != "CONVERTED" }?.let { body.put("new_stage", it) }
        if (canManageCrm && input.markDoNotContact) {
            body.put("mark_do_not_contact", true)
            input.dncReason?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("dnc_reason", it.take(500)) }
        }
        val json = httpClient.postJson(
            path = "/api/crm/leads/${careCycleId.trim()}/attempts",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmRecordAttemptResult(
            attemptId = data.optString("attempt_id", ""),
            careCycleId = data.optString("care_cycle_id", careCycleId),
            queueState = data.optString("queue_state", "ASSIGNED"),
            stage = data.optString("stage", "CONTACTING"),
            version = data.optInt("version", input.expectedVersion + 1),
            doNotContact = data.optBoolean("do_not_contact", false)
        )
    }

    /**
     * Verified contract: `POST /api/crm/leads/{careCycleId}/appointments` for BOTH create & update (`NO PATCH`!).
     */
    suspend fun upsertAppointment(
        careCycleId: String,
        input: CrmUpsertAppointmentInput,
        idempotencyKey: String
    ): JSONObject {
        val body = JSONObject()
            .put("appointment_kind", input.appointmentKind)
            .put("status", input.status)
            .put("scheduled_at", input.scheduledAt.trim())
        if (!input.appointmentId.isNullOrBlank()) {
            body.put("appointment_id", input.appointmentId.trim())
            body.put("expected_version", (input.expectedVersion ?: 1).coerceAtLeast(1))
        }
        input.targetProjectId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("target_project_id", it) }
        input.targetIndustrialParkId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("target_industrial_park_id", it) }
        input.handoffPhone?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("handoff_phone", it) }
        input.note?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("note", it.take(1000)) }

        return httpClient.postJson(
            path = "/api/crm/leads/${careCycleId.trim()}/appointments",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
    }

    suspend fun convertByCccd(
        careCycleId: String,
        input: CrmConvertByCccdInput,
        idempotencyKey: String
    ): CrmConvertByCccdResult {
        val body = CrmContract.buildConvertTier1Payload(input)

        val json = httpClient.postJson(
            path = "/api/crm/leads/${careCycleId.trim()}/convert-tier1",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        val conv = data.optJSONObject("conversion") ?: JSONObject()
        val resolvedStatus = conv.optString("conversion_status", "")
            .ifBlank { conv.optString("status", "WAITING_ENTRY") }
        return CrmConvertByCccdResult(
            conversionId = conv.optString("conversion_id", ""),
            status = resolvedStatus,
            workerId = data.optString("worker_id", ""),
            workerCode = data.optNullString("worker_code"),
            createdNewWorker = data.optBoolean("created_new_worker", false),
            cycleStage = conv.optNullString("cycle_stage"),
            targetProjectId = conv.optNullString("target_project_id"),
            handoffNote = conv.optNullString("handoff_note")
        )
    }

    suspend fun acknowledgeMismatch(
        careCycleId: String,
        note: String? = null,
        idempotencyKey: String
    ): CrmAcknowledgeMismatchResult {
        val body = JSONObject()
        note?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("note", it.take(500)) }
        val json = httpClient.postJson(
            path = "/api/crm/leads/${careCycleId.trim()}/acknowledge-mismatch",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmAcknowledgeMismatchResult(
            careCycleId = data.optString("care_cycle_id", careCycleId),
            conversionId = data.optString("conversion_id", ""),
            conversionStatus = data.optString("conversion_status", "CONFIRMED"),
            entryId = data.optNullString("entry_id"),
            cycleQueueState = data.optString("cycle_queue_state", "CLOSED"),
            cycleStage = data.optString("cycle_stage", "CONVERTED"),
            replayed = data.optBoolean("replayed", false)
        )
    }

    suspend fun recheckCycleDispute(
        careCycleId: String,
        idempotencyKey: String
    ): CrmRecheckDisputeResult {
        val json = httpClient.postJson(
            path = "/api/crm/leads/${careCycleId.trim()}/recheck-dispute",
            bodyJson = JSONObject(),
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmRecheckDisputeResult(
            settled = data.optBoolean("settled", false),
            outcome = data.optString("outcome", "STILL_PENDING"),
            autoFixed = data.optBoolean("auto_fixed", false),
            careCycleId = data.optString("care_cycle_id", careCycleId),
            queueState = data.optString("queue_state", "ASSIGNED"),
            stage = data.optString("stage", "PENDING_INTAKE"),
            intakeStatus = CrmContract.parseCycleIntakeStatus(data.optJSONObject("intake_status")),
            replayed = data.optBoolean("replayed", false)
        )
    }

    /**
     * `GET /api/crm/handoffs` strictly accepts ONLY optional `project_id` query param!
     */
    suspend fun fetchPendingHandoffs(
        projectId: String? = null,
        clearSessionOn401: Boolean = false
    ): CrmPendingHandoffsResponse {
        val path = CrmContract.buildPendingHandoffsQueryPath(projectId)
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return CrmContract.parsePendingHandoffsResponse(json)
    }

    suspend fun rejectPendingHandoff(
        conversionId: String,
        reason: String,
        idempotencyKey: String
    ): CrmRejectHandoffResult {
        val cleanReason = reason.trim().replace(Regex("[\\r\\n\\u0000-\\u001F]+"), " ").trim()
        if (cleanReason.length !in 3..500) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Lý do từ chối tiếp nhận phải có từ 3 đến 500 ký tự."
            )
        }
        val body = JSONObject().put("reason", cleanReason)
        val json = httpClient.postJson(
            path = "/api/crm/handoffs/${conversionId.trim()}/reject",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmRejectHandoffResult(
            conversionId = data.optString("conversion_id", conversionId),
            careCycleId = data.optString("care_cycle_id", ""),
            status = data.optString("status", "REJECTED"),
            reason = data.optString("reason", cleanReason),
            cycleStage = data.optString("cycle_stage", "CONTACTING"),
            replayed = data.optBoolean("replayed", false)
        )
    }

    suspend fun respondQldaDispute(
        disputeId: String,
        decision: String,
        note: String? = null,
        idempotencyKey: String
    ): CrmQldaDisputeRespondResult {
        val normalizedDecision = decision.trim().uppercase(Locale.ROOT)
        if (normalizedDecision !in setOf("HANDLED", "DECLINED")) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Quyết định phản hồi QLDA không hợp lệ."
            )
        }
        val trimmedNote = note?.trim()?.ifEmpty { null }
        if (normalizedDecision == "DECLINED" && (trimmedNote == null || trimmedNote.length !in 3..1000)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Khi từ chối khiếu nại, vui lòng nhập lý do từ 3 đến 1000 ký tự."
            )
        }
        if (trimmedNote != null && trimmedNote.length > 1000) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Ghi chú phản hồi tối đa 1000 ký tự."
            )
        }
        val body = JSONObject().put("decision", normalizedDecision)
        if (trimmedNote != null) {
            body.put("note", trimmedNote)
        }
        val json = httpClient.postJson(
            path = "/api/crm/disputes/${disputeId.trim()}/qlda-respond",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmQldaDisputeRespondResult(
            disputeId = data.optString("dispute_id", disputeId),
            entryId = data.optString("entry_id", ""),
            careCycleId = data.optNullString("care_cycle_id"),
            conversionId = data.optNullString("conversion_id"),
            status = data.optString("status", if (normalizedDecision == "HANDLED") "APPROVED_FOR_CLAIMANT" else "OPEN"),
            qldaResponseStatus = data.optString("qlda_response_status", normalizedDecision),
            qldaResponseNote = data.optNullString("qlda_response_note"),
            entryRecruiterUpdated = data.optBoolean("entry_recruiter_updated", false),
            entryProjectUpdated = data.optBoolean("entry_project_updated", false),
            version = data.optInt("version", 1).coerceAtLeast(1),
            replayed = data.optBoolean("replayed", false)
        )
    }

    suspend fun resolveDispute(
        disputeId: String,
        decision: String, // "APPROVE_CLAIMANT" | "REJECT"
        resolutionNote: String,
        expectedVersion: Int,
        idempotencyKey: String
    ): JSONObject {
        val normalizedDecision = decision.trim().uppercase(Locale.ROOT)
        if (normalizedDecision !in setOf("APPROVE_CLAIMANT", "REJECT")) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Quyết định giải quyết khiếu nại không hợp lệ (chỉ chấp nhận APPROVE_CLAIMANT hoặc REJECT)."
            )
        }
        val cleanNote = resolutionNote.trim()
        if (cleanNote.length !in 3..1500) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Ghi chú xử lý khiếu nại phải có từ 3 đến 1500 ký tự."
            )
        }
        val body = JSONObject()
            .put("decision", normalizedDecision)
            .put("resolution_note", cleanNote)
            .put("expected_version", expectedVersion.coerceAtLeast(1))
        return httpClient.postJson(
            path = "/api/crm/disputes/${disputeId.trim()}/resolve",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
    }

    suspend fun updateCycleTags(
        careCycleIds: List<String>,
        tagIds: List<String>,
        mode: String = "SET",
        idempotencyKey: String
    ): Int {
        val cycleArr = JSONArray().apply { careCycleIds.forEach { put(it.trim()) } }
        val tagArr = JSONArray().apply { tagIds.forEach { put(it.trim()) } }
        val body = JSONObject()
            .put("care_cycle_ids", cycleArr)
            .put("tag_ids", tagArr)
            .put("mode", mode)
        val json = httpClient.postJson(
            path = "/api/crm/leads/tags",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        return json.optJSONObject("data")?.optInt("updated_count", 0) ?: 0
    }

    suspend fun manageStopCare(
        action: String,
        careCycleIds: List<String>,
        reasonCode: String? = null,
        note: String? = null,
        canManageCrm: Boolean,
        idempotencyKey: String
    ): Int {
        val arr = JSONArray().apply { careCycleIds.forEach { put(it.trim()) } }
        val body = JSONObject()
            .put("action", action)
            .put("care_cycle_ids", arr)
        val safeReason = if (!canManageCrm && reasonCode == "DISCIPLINARY_OR_INELIGIBLE") {
            "OTHER"
        } else {
            reasonCode
        }
        safeReason?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("reason_code", it) }
        note?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("note", it.take(500)) }
        val json = httpClient.postJson(
            path = "/api/crm/leads/stop-care",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        return json.optJSONObject("data")?.optInt("processed_count", 0) ?: 0
    }

    /**
     * Verified exact route: `POST /api/crm/disputes/lookup` (`z.strictObject` — NEVER inject `idempotency_key` in body!).
     */
    suspend fun lookupEntriesForDispute(
        phoneOrCccd: String? = null,
        careCycleId: String? = null
    ): List<CrmDisputeLookupItem> {
        val body = JSONObject()
        phoneOrCccd?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("phone_or_cccd", it) }
        careCycleId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("care_cycle_id", it) }
        val json = httpClient.postJson(path = "/api/crm/disputes/lookup", bodyJson = body)
        return CrmContract.parseDisputeLookupItems(json)
    }

    suspend fun fetchDisputes(
        status: String? = null,
        page: Int = 1,
        pageSize: Int = 20
    ): CrmDisputesPage {
        val builder = "https://placeholder.local/api/crm/disputes".toHttpUrl().newBuilder()
            .addQueryParameter("page", page.coerceIn(1, 10_000).toString())
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        status?.trim()?.takeIf { it.isNotEmpty() }?.let {
            builder.addQueryParameter("status", it)
        }
        val query = builder.build().encodedQuery
        val path = if (query.isNullOrEmpty()) "/api/crm/disputes" else "/api/crm/disputes?$query"
        val json = httpClient.getJson(pathWithQuery = path)
        return CrmContract.parseDisputesPage(json)
    }

    suspend fun createDispute(
        entryId: String,
        reason: String,
        careCycleId: String? = null,
        idempotencyKey: String
    ): JSONObject {
        val body = JSONObject()
            .put("entry_id", entryId.trim())
            .put("reason", reason.trim())
        careCycleId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("care_cycle_id", it) }
        return httpClient.postJson(
            path = "/api/crm/disputes",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
    }

    suspend fun fetchSavedPresets(): List<CrmFilterPreset> {
        val json = httpClient.getJson(pathWithQuery = "/api/crm/policy")
        return CrmContract.parsePresetsFromPolicyResponse(json)
    }

    suspend fun saveFilterPreset(
        name: String,
        filterPayloadJson: JSONObject,
        scopeKind: String = "PERSONAL",
        presetId: String? = null,
        expectedVersion: Int? = null,
        idempotencyKey: String
    ): CrmFilterPreset {
        val normalizedFp = JSONObject(filterPayloadJson.toString())
        if (!normalizedFp.has("kind") || normalizedFp.isNull("kind") || normalizedFp.optString("kind", "").isBlank()) {
            normalizedFp.put("kind", "LEADS_FILTER")
        }
        if (!normalizedFp.has("tag_ids") || normalizedFp.isNull("tag_ids")) {
            normalizedFp.put("tag_ids", JSONArray())
        } else if (normalizedFp.opt("tag_ids") is String) {
            val tags = normalizedFp.optString("tag_ids", "")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            normalizedFp.put("tag_ids", JSONArray(tags))
        }
        val body = JSONObject()
            .put("name", name.trim().take(120))
            .put("scope_kind", scopeKind)
            .put("filter_payload", normalizedFp)
        if (!presetId.isNullOrBlank()) {
            body.put("preset_id", presetId.trim())
            body.put("expected_version", (expectedVersion ?: 1).coerceAtLeast(1))
        }
        val json = httpClient.postJson(
            path = "/api/crm/presets",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmContract.parseFilterPreset(data)
    }

    suspend fun saveFilterPreset(
        name: String,
        filterPayload: Map<String, String>,
        scopeKind: String = "PERSONAL",
        presetId: String? = null,
        expectedVersion: Int? = null,
        idempotencyKey: String
    ): CrmFilterPreset {
        val booleanKeys = setOf(
            "only_overdue",
            "only_new_inbound",
            "only_reapplied_dnc",
            "only_stop_care_proposed",
            "only_with_phone"
        )
        val fpJson = JSONObject().put("kind", "LEADS_FILTER")
        val tags = filterPayload["tag_ids"]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            .orEmpty()
        fpJson.put("tag_ids", JSONArray(tags))
        filterPayload.forEach { (k, v) ->
            if (k == "tag_ids") return@forEach
            val trimmed = v.trim()
            if (k in booleanKeys) {
                fpJson.put(k, trimmed.equals("true", ignoreCase = true))
            } else if (trimmed.isNotEmpty()) {
                fpJson.put(k, trimmed)
            }
        }
        return saveFilterPreset(
            name = name,
            filterPayloadJson = fpJson,
            scopeKind = scopeKind,
            presetId = presetId,
            expectedVersion = expectedVersion,
            idempotencyKey = idempotencyKey
        )
    }

    suspend fun deleteFilterPreset(
        presetId: String,
        expectedVersion: Int,
        idempotencyKey: String
    ) {
        val safeVersion = expectedVersion.coerceAtLeast(1)
        httpClient.deleteJson(
            path = "/api/crm/presets/${presetId.trim()}?expected_version=$safeVersion",
            bodyJson = null,
            idempotencyKey = idempotencyKey
        )
    }
}
