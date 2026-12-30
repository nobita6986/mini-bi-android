package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.example.BuildConfig
import com.example.data.ActorContractParser
import com.example.data.AppActor
import com.example.data.AssetNotificationItem
import com.example.data.AttendanceAreaTab
import com.example.data.AttendanceEntity
import com.example.data.AttendanceExplanationApprovalInboxProjection
import com.example.data.AttendanceExplanationContract
import com.example.data.AttendanceExplanationItemProjection
import com.example.data.AttendanceMyExplanationsOverviewProjection
import com.example.data.AttendanceTimeContract
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.BackendHttpClient
import com.example.data.BULLETIN_REMOTE_API_ENABLED
import com.example.data.BiBucketItem
import com.example.data.CapturedAttendanceTime
import com.example.data.CatalogBankOption
import com.example.data.CccdDecodedQrPayload
import com.example.data.CccdQrDecoder
import com.example.data.CccdReviewQueueItem
import com.example.data.CccdReviewQueuePage
import com.example.data.CccdReviewStatusFilter
import com.example.data.CccdReviewSummary
import com.example.data.CrmAccess
import com.example.data.CrmCareCycleDetail
import com.example.data.CrmCatalogs
import com.example.data.CrmContract
import com.example.data.CrmConvertByCccdInput
import com.example.data.CrmCreateLeadInput
import com.example.data.CrmDisputeLookupItem
import com.example.data.CrmDisputesPage
import com.example.data.CrmFilterPreset
import com.example.data.CrmInboxContract
import com.example.data.CrmInboxConversationsFilter
import com.example.data.CrmInboxConversationsPage
import com.example.data.CrmInboxLocalReadStore
import com.example.data.CrmInboxQuickReplySnippet
import com.example.data.CrmInboxThreadDetail
import com.example.data.CrmInboxZnsInviteInput
import com.example.data.CrmPushContract
import com.example.data.CrmPushForegroundEvent
import com.example.data.CrmPushNotificationManager
import com.example.data.CrmPushRuntimeBridge
import com.example.data.CrmLeadsFilterState
import com.example.data.CrmLeadsPage
import com.example.data.CrmNotificationItem
import com.example.data.CrmPendingHandoffItem
import com.example.data.CrmPendingHandoffsResponse
import com.example.data.CrmPhoneCheckResult
import com.example.data.CrmRecordAttemptInput
import com.example.data.CrmUpsertAppointmentInput
import com.example.data.HomeContract
import com.example.data.HomeRecruitOpsPendingItem
import com.example.data.HomeSummaryPayload
import com.example.data.HrpProfilePayload
import com.example.data.HrpProfileSelfEditValidation
import com.example.data.PendingCrmDialSession
import com.example.data.QuickLaunchStoredState
import com.example.data.isEndpointUnavailable404
import com.example.data.DashboardDatePreset
import com.example.data.DirectEditFileState
import com.example.data.DirectEditFileStatus
import com.example.data.DirectEntryCatalog
import com.example.data.DirectEntryContract
import com.example.data.DuplicateCccdGroupItem
import com.example.data.GeneralOverviewSnapshot
import com.example.data.HrpBulletinAttachment
import com.example.data.HrpBulletinCategory
import com.example.data.HrpBulletinContract
import com.example.data.HrpBulletinItem
import com.example.data.HrpBulletinManager
import com.example.data.LeaveApprovalInboxProjection
import com.example.data.LeaveContract
import com.example.data.LeaveDraftDayInput
import com.example.data.LeaveEmployeeHistoryProjection
import com.example.data.LeaveEmployeeHistoryTarget
import com.example.data.LeaveMeSummaryProjection
import com.example.data.LeaveRequestProjection
import com.example.data.MiniBiRepository
import com.example.data.NewWorkerEntryDraft
import com.example.data.OwnSubmissionItem
import com.example.data.PartnerFinanceAvailableProject
import com.example.data.PartnerFinanceContract
import com.example.data.PartnerFinanceError
import com.example.data.PartnerFinanceErrorKind
import com.example.data.PartnerFinanceMonthlyReport
import com.example.data.PartnerFinanceOverview
import com.example.data.PartnerFinanceTransactionsPage
import com.example.data.PartnerPortalContract
import com.example.data.PartnerProfile
import com.example.data.PartnerRecruitmentSummary
import com.example.data.PartnerWorkersPage
import com.example.data.PendingDuplicateCccdSubmission
import com.example.data.PendingEntryAttachmentTask
import com.example.data.PersonAssetHoldingItem
import com.example.data.PersonAssetHoldingsPayload
import com.example.data.RecruitmentPostContentInput
import com.example.data.RecruitmentPostContext
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostIndustrialParkSummary
import com.example.data.RecruitmentPostItem
import com.example.data.RecruitmentPostLaborTypeSummary
import com.example.data.RecruitmentPostListResult
import com.example.data.RecruitmentPostMutationResult
import com.example.data.CreateSalaryAdvanceValidationResult
import com.example.data.DashboardOverviewTelemetry
import com.example.data.QuickBankAccountValidationResult
import com.example.data.ReportingOverviewFetchOutcome
import com.example.data.SalaryAdvanceActorContext
import com.example.data.SalaryAdvanceCompletionFilter
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceRequestDetail
import com.example.data.SalaryAdvanceRequestSummary
import com.example.data.SalaryAdvanceWorkerHistoryItem
import com.example.data.SalaryAdvanceWorkerHistoryResponse
import com.example.data.SalaryAdvanceWorkerOption
import com.example.data.SavedLoginAccount
import com.example.data.StagedDocumentRef
import com.example.data.TeamReportSnapshot
import com.example.data.TimeAnchorUiState
import com.example.data.WorkReportAnalyticsSnapshot
import com.example.data.WorkReportObligationEntity
import com.example.data.WorkReportReviewItem
import com.example.data.WorkReportTemplateOption
import com.example.data.WorkReportsContract
import com.example.data.WorkerDirectorySummary
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerProfileSearchItem
import com.example.data.WorkerProfileSummary
import com.example.data.WorkerReconciliationInfo
import com.example.data.WorkerSourceMode
import com.example.data.WorkerTransferNotificationItem
import com.example.data.WorkforceDeepMetrics
import com.example.ui.screens.resolveVisibleWorkerTabs
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.roundToInt

enum class MainDestination(val route: String, val label: String) {
    DASHBOARD("dashboard", "Tổng quan"),
    CRM("crm", "CRM"),
    WORKERS("workers", "NLĐ"),
    ATTENDANCE("attendance", "Công & Phép"),
    WORK_REPORTS("work_reports", "Báo cáo"),
    RECRUITMENT("recruitment", "Tuyển dụng"),
    NEW_ENTRY("new_entry", "Cấp mới")
}

sealed class BottomBarSlot(val route: String, val label: String) {
    data class Destination(val destination: MainDestination) : BottomBarSlot(destination.route, destination.label)
    data object More : BottomBarSlot("more", "Thêm")
}

fun canAccessWorkersDestination(actor: AppActor?): Boolean {
    if (actor == null || actor.isPartner) return false
    return resolveVisibleWorkerTabs(actor).isNotEmpty() ||
        "uploader" in actor.safeAllowedWorkerTabs ||
        actor.canAccessNewEntryScreen()
}

fun resolveMainNavigationDestinations(
    actor: AppActor?,
    canAccessCrm: Boolean = false,
    isHomeSummaryAvailable: Boolean = true
): List<MainDestination> {
    if (actor == null || actor.isPartner) return emptyList()
    return buildList {
        if (isHomeSummaryAvailable || actor.canAccessDashboard()) {
            add(MainDestination.DASHBOARD)
        }
        if (canAccessCrm) {
            add(MainDestination.CRM)
            add(MainDestination.ATTENDANCE)
            if (canAccessWorkersDestination(actor)) {
                add(MainDestination.WORKERS)
            }
        } else {
            if (canAccessWorkersDestination(actor)) {
                add(MainDestination.WORKERS)
            }
            add(MainDestination.ATTENDANCE)
        }
        add(MainDestination.WORK_REPORTS)
        add(MainDestination.RECRUITMENT)
    }
}

fun resolveBottomBarSlots(
    allowedDestinations: List<MainDestination>
): Pair<List<BottomBarSlot>, List<MainDestination>> {
    // Keep Công & Phép (ATTENDANCE) dead-center (Slot #3 / index 2 on 5-slot bars, or centered on 3-4 slot bars).
    if (allowedDestinations.size <= 5) {
        val ordered = if (MainDestination.ATTENDANCE in allowedDestinations && allowedDestinations.size >= 3) {
            val others = allowedDestinations.filterNot { it == MainDestination.ATTENDANCE }
            val centerIndex = if (allowedDestinations.size == 3) 1 else 2
            others.take(centerIndex) + MainDestination.ATTENDANCE + others.drop(centerIndex)
        } else {
            allowedDestinations
        }
        return ordered.map { BottomBarSlot.Destination(it) } to emptyList()
    }
    val primaryFour = if (MainDestination.ATTENDANCE in allowedDestinations) {
        val others = allowedDestinations.filterNot { it == MainDestination.ATTENDANCE }
        others.take(2) + MainDestination.ATTENDANCE + others.drop(2).take(1)
    } else {
        allowedDestinations.take(4)
    }
    val overflow = allowedDestinations.filterNot { it in primaryFour }
    return (primaryFour.map { BottomBarSlot.Destination(it) } + BottomBarSlot.More) to overflow
}

fun resolveDefaultLandingDestination(actor: AppActor?): MainDestination {
    val allowed = resolveMainNavigationDestinations(actor)
    return when {
        MainDestination.ATTENDANCE in allowed -> MainDestination.ATTENDANCE
        allowed.isNotEmpty() -> allowed.first()
        else -> MainDestination.DASHBOARD
    }
}

data class GpsSnapshot(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val addressHint: String,
    val capturedAtMillis: Long = System.currentTimeMillis()
)

data class TemporaryLoanDecisionTarget(
    val targetEntryId: String,
    val workerDisplayName: String,
    val sourceProjectName: String? = null,
    val targetProjectName: String? = null,
    val actionSummary: String = "",
    val notificationId: String? = null
)

class MiniBiViewModel internal constructor(
    application: Application,
    internal val repository: MiniBiRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, MiniBiRepository.getSharedInstance(application))

    val imageLoader: ImageLoader
        get() = repository.imageLoader

    val themeId: StateFlow<String> = repository.themeIdFlow
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "hr-partner")

    val serverUrl: StateFlow<String> = repository.serverUrlFlow
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuildConfig.DEFAULT_SERVER_URL)

    val currentActor: StateFlow<AppActor?> = repository.currentActorFlow

    val savedAccounts: StateFlow<List<SavedLoginAccount>> = repository.savedAccountsFlow

    private val _sessionBootstrapping = MutableStateFlow(true)
    val sessionBootstrapping: StateFlow<Boolean> = _sessionBootstrapping.asStateFlow()

    private val _currentDestination = MutableStateFlow(MainDestination.ATTENDANCE)
    val currentDestination: StateFlow<MainDestination> = _currentDestination.asStateFlow()
    private var hasExplicitDestinationOverride: Boolean = false
    private var attendanceInitialLoadedGen: Long = -1L
    private var timeAnchorBackoffAttempt: Int = 0
    private var nextAllowedTimeAnchorSyncElapsedMs: Long = 0L
    private val historyLoadedUserIds = java.util.Collections.synchronizedSet(HashSet<String>())

    // Login state
    private val _loginBusy = MutableStateFlow(false)
    val loginBusy: StateFlow<Boolean> = _loginBusy.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // Status Banner state
    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _statusBannerIsError = MutableStateFlow(false)
    val statusBannerIsError: StateFlow<Boolean> = _statusBannerIsError.asStateFlow()

    private var bannerAutoDismissJob: Job? = null
    private val bannerTokenGen = java.util.concurrent.atomic.AtomicLong(0L)
    @Volatile
    private var activeBannerToken: Long = 0L

    // Reporting & Dashboard States (Backend authority only; zero seed data)
    private val _generalOverview = MutableStateFlow<GeneralOverviewSnapshot?>(null)
    val generalOverview: StateFlow<GeneralOverviewSnapshot?> = _generalOverview.asStateFlow()

    private val _generalOverviewLoading = MutableStateFlow(false)
    val generalOverviewLoading: StateFlow<Boolean> = _generalOverviewLoading.asStateFlow()

    private val _generalOverviewError = MutableStateFlow<String?>(null)
    val generalOverviewError: StateFlow<String?> = _generalOverviewError.asStateFlow()

    private val _workforceDeep = MutableStateFlow<WorkforceDeepMetrics?>(null)
    val workforceDeep: StateFlow<WorkforceDeepMetrics?> = _workforceDeep.asStateFlow()

    private val _workforceLoading = MutableStateFlow(false)
    val workforceLoading: StateFlow<Boolean> = _workforceLoading.asStateFlow()

    private val _workforceError = MutableStateFlow<String?>(null)
    val workforceError: StateFlow<String?> = _workforceError.asStateFlow()

    private val _teamReport = MutableStateFlow<TeamReportSnapshot?>(null)
    val teamReport: StateFlow<TeamReportSnapshot?> = _teamReport.asStateFlow()

    private val _teamReportLoading = MutableStateFlow(false)
    val teamReportLoading: StateFlow<Boolean> = _teamReportLoading.asStateFlow()

    private val _teamReportError = MutableStateFlow<String?>(null)
    val teamReportError: StateFlow<String?> = _teamReportError.asStateFlow()

    private val _teamScopeOptions = MutableStateFlow<List<BiBucketItem>>(emptyList())
    val teamScopeOptions: StateFlow<List<BiBucketItem>> = _teamScopeOptions.asStateFlow()

    private val _dashboardDatePreset = MutableStateFlow(DashboardDatePreset.ALL_TIME)
    val dashboardDatePreset: StateFlow<DashboardDatePreset> = _dashboardDatePreset.asStateFlow()

    private val _dashboardSelectedTabKey = MutableStateFlow("overview")
    val dashboardSelectedTabKey: StateFlow<String> = _dashboardSelectedTabKey.asStateFlow()

    private val _dashboardDebugTelemetry = MutableStateFlow<DashboardOverviewTelemetry?>(null)
    val dashboardDebugTelemetry: StateFlow<DashboardOverviewTelemetry?> = _dashboardDebugTelemetry.asStateFlow()

    private data class ScopedOverviewFullCache(
        val actorUserId: String,
        val serverUrl: String,
        val allowedScopes: Set<String>,
        val teamPage: PaginatedScopeWorkers?,
        val managedPage: PaginatedScopeWorkers?,
        val recruitedPage: PaginatedScopeWorkers?,
        val isCompleteAllTime: Boolean
    )

    private var cachedAdminTeamCodeMap: Map<String, String>? = null
    private var cachedTeamScopeWorkers: List<WorkerProfileEntity> = emptyList()
    private var cachedTeamTotalSummary: Int = 0
    private var lastSelectedTeamBucketKey: String? = null
    private var cachedScopedOverviewAllTime: ScopedOverviewFullCache? = null
    private var overviewEndpointUnavailableForHost: String? = null
    private var pendingDashboardActionTag: String = "open"

    private val _duplicateGroups = MutableStateFlow<List<DuplicateCccdGroupItem>>(emptyList())
    val duplicateGroups: StateFlow<List<DuplicateCccdGroupItem>> = _duplicateGroups.asStateFlow()

    private val _duplicateLoading = MutableStateFlow(false)
    val duplicateLoading: StateFlow<Boolean> = _duplicateLoading.asStateFlow()

    private val _duplicateError = MutableStateFlow<String?>(null)
    val duplicateError: StateFlow<String?> = _duplicateError.asStateFlow()

    private val _duplicatePage = MutableStateFlow(1)
    val duplicatePage: StateFlow<Int> = _duplicatePage.asStateFlow()

    private val _duplicateHasMore = MutableStateFlow(false)
    val duplicateHasMore: StateFlow<Boolean> = _duplicateHasMore.asStateFlow()

    private val _duplicateManagedOnly = MutableStateFlow(false)
    val duplicateManagedOnly: StateFlow<Boolean> = _duplicateManagedOnly.asStateFlow()

    // CCCD Review & Normalization Queue States (Backend authority only)
    private val _cccdReviewPage = MutableStateFlow<CccdReviewQueuePage?>(null)
    val cccdReviewPage: StateFlow<CccdReviewQueuePage?> = _cccdReviewPage.asStateFlow()

    private val _cccdReviewLoading = MutableStateFlow(false)
    val cccdReviewLoading: StateFlow<Boolean> = _cccdReviewLoading.asStateFlow()

    private val _cccdReviewError = MutableStateFlow<String?>(null)
    val cccdReviewError: StateFlow<String?> = _cccdReviewError.asStateFlow()

    private val _cccdReviewStatusFilter = MutableStateFlow(CccdReviewStatusFilter.NEEDS_REVIEW.code)
    val cccdReviewStatusFilter: StateFlow<String> = _cccdReviewStatusFilter.asStateFlow()

    private val _cccdReviewOffset = MutableStateFlow(0)
    val cccdReviewOffset: StateFlow<Int> = _cccdReviewOffset.asStateFlow()

    private val _cccdReviewMutating = MutableStateFlow(false)
    val cccdReviewMutating: StateFlow<Boolean> = _cccdReviewMutating.asStateFlow()

    private val _cccdReviewMutationError = MutableStateFlow<String?>(null)
    val cccdReviewMutationError: StateFlow<String?> = _cccdReviewMutationError.asStateFlow()

    // Direct Entry & Worker Directory States (Backend authority only; zero seed data)
    private val _catalog = MutableStateFlow<DirectEntryCatalog?>(null)
    val catalog: StateFlow<DirectEntryCatalog?> = _catalog.asStateFlow()

    private val _catalogLoading = MutableStateFlow(false)
    val catalogLoading: StateFlow<Boolean> = _catalogLoading.asStateFlow()

    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val _workerRows = MutableStateFlow<List<WorkerProfileEntity>>(emptyList())
    val workerRows: StateFlow<List<WorkerProfileEntity>> = _workerRows.asStateFlow()

    private val _workerLoading = MutableStateFlow(false)
    val workerLoading: StateFlow<Boolean> = _workerLoading.asStateFlow()

    private val _workerError = MutableStateFlow<String?>(null)
    val workerError: StateFlow<String?> = _workerError.asStateFlow()

    private val _ownSubmissions = MutableStateFlow<List<OwnSubmissionItem>>(emptyList())
    val ownSubmissions: StateFlow<List<OwnSubmissionItem>> = _ownSubmissions.asStateFlow()

    private val _activeWorkerTabKey = MutableStateFlow("")
    val activeWorkerTabKey: StateFlow<String> = _activeWorkerTabKey.asStateFlow()

    private val _workerHasMore = MutableStateFlow(false)
    val workerHasMore: StateFlow<Boolean> = _workerHasMore.asStateFlow()

    private val _workerNextCursor = MutableStateFlow<String?>(null)

    private val _submissionsHasMore = MutableStateFlow(false)
    val submissionsHasMore: StateFlow<Boolean> = _submissionsHasMore.asStateFlow()

    private val _submissionsNextCursor = MutableStateFlow<String?>(null)

    private val _workerSummary = MutableStateFlow<WorkerDirectorySummary?>(null)
    val workerSummary: StateFlow<WorkerDirectorySummary?> = _workerSummary.asStateFlow()

    private val _selectedEntryDetail = MutableStateFlow<WorkerEntryDetail?>(null)
    val selectedEntryDetail: StateFlow<WorkerEntryDetail?> = _selectedEntryDetail.asStateFlow()

    private val _proposeChangeTarget = MutableStateFlow<Pair<WorkerProfileEntity, WorkerEntryDetail?>?>(null)
    val proposeChangeTarget: StateFlow<Pair<WorkerProfileEntity, WorkerEntryDetail?>?> = _proposeChangeTarget.asStateFlow()

    private val _directEditTarget = MutableStateFlow<Pair<WorkerProfileEntity, WorkerEntryDetail>?>(null)
    val directEditTarget: StateFlow<Pair<WorkerProfileEntity, WorkerEntryDetail>?> = _directEditTarget.asStateFlow()

    private val _directEditLoadingEntryId = MutableStateFlow<String?>(null)
    val directEditLoadingEntryId: StateFlow<String?> = _directEditLoadingEntryId.asStateFlow()

    private val _directEditProfileSaveMessage = MutableStateFlow<String?>(null)
    val directEditProfileSaveMessage: StateFlow<String?> = _directEditProfileSaveMessage.asStateFlow()

    private val _directEditFileStatuses = MutableStateFlow<Map<String, DirectEditFileStatus>>(emptyMap())
    val directEditFileStatuses: StateFlow<Map<String, DirectEditFileStatus>> = _directEditFileStatuses.asStateFlow()

    private val _workerMutationBusy = MutableStateFlow(false)
    val workerMutationBusy: StateFlow<Boolean> = _workerMutationBusy.asStateFlow()

    private val _workerMutationError = MutableStateFlow<String?>(null)
    val workerMutationError: StateFlow<String?> = _workerMutationError.asStateFlow()

    private val _pendingDuplicateCccdSubmission = MutableStateFlow<PendingDuplicateCccdSubmission?>(null)
    val pendingDuplicateCccdSubmission: StateFlow<PendingDuplicateCccdSubmission?> =
        _pendingDuplicateCccdSubmission.asStateFlow()

    private val _backgroundUploadActiveCount = MutableStateFlow(0)
    val backgroundUploadActiveCount: StateFlow<Int> = _backgroundUploadActiveCount.asStateFlow()

    private val _failedBackgroundUploads = MutableStateFlow<List<PendingEntryAttachmentTask>>(emptyList())
    private val _hasFailedBackgroundUploads = MutableStateFlow(false)
    val hasFailedBackgroundUploads: StateFlow<Boolean> = _hasFailedBackgroundUploads.asStateFlow()

    private val _profileSaveStatusMessage = MutableStateFlow<String?>(null)
    val profileSaveStatusMessage: StateFlow<String?> = _profileSaveStatusMessage.asStateFlow()

    private val _photoUploadStatusMessage = MutableStateFlow<String?>(null)
    val photoUploadStatusMessage: StateFlow<String?> = _photoUploadStatusMessage.asStateFlow()

    private val _pendingOfflineProfileDrafts = MutableStateFlow<List<NewWorkerEntryDraft>>(emptyList())
    val pendingOfflineProfileDrafts: StateFlow<List<NewWorkerEntryDraft>> = _pendingOfflineProfileDrafts.asStateFlow()

    private val _workerIdentitySupported = MutableStateFlow(true)
    val workerIdentitySupported: StateFlow<Boolean> = _workerIdentitySupported.asStateFlow()

    @Volatile
    internal var workerIdentityUnavailableForHost: String? = null

    private val workerLookupJobs = HashMap<String, Job>()
    private val workerLookupTokens = HashMap<String, Long>()
    private var workerSearchDebounceJob: Job? = null

    private val _workerSearchUnattachedMatches = MutableStateFlow<List<WorkerProfileSearchItem>>(emptyList())
    val workerSearchUnattachedMatches: StateFlow<List<WorkerProfileSearchItem>> = _workerSearchUnattachedMatches.asStateFlow()

    private val _selectedWorkerProfileDetail = MutableStateFlow<WorkerProfileSummary?>(null)
    val selectedWorkerProfileDetail: StateFlow<WorkerProfileSummary?> = _selectedWorkerProfileDetail.asStateFlow()

    private val _standaloneWorkerProfileDetail = MutableStateFlow<WorkerProfileSummary?>(null)
    val standaloneWorkerProfileDetail: StateFlow<WorkerProfileSummary?> = _standaloneWorkerProfileDetail.asStateFlow()

    private val _workerProfileDetailLoading = MutableStateFlow(false)
    val workerProfileDetailLoading: StateFlow<Boolean> = _workerProfileDetailLoading.asStateFlow()

    private val _transferNotifications = MutableStateFlow<List<WorkerTransferNotificationItem>>(emptyList())
    val transferNotifications: StateFlow<List<WorkerTransferNotificationItem>> = _transferNotifications.asStateFlow()

    private val _transferNotificationUnreadCount = MutableStateFlow(0)
    val transferNotificationUnreadCount: StateFlow<Int> = _transferNotificationUnreadCount.asStateFlow()

    private val _transferNotificationsLoading = MutableStateFlow(false)
    val transferNotificationsLoading: StateFlow<Boolean> = _transferNotificationsLoading.asStateFlow()

    private val _activeTransferOffboardingNotification = MutableStateFlow<WorkerTransferNotificationItem?>(null)
    val activeTransferOffboardingNotification: StateFlow<WorkerTransferNotificationItem?> =
        _activeTransferOffboardingNotification.asStateFlow()

    private val _temporaryLoanDecisionTarget = MutableStateFlow<TemporaryLoanDecisionTarget?>(null)
    val temporaryLoanDecisionTarget: StateFlow<TemporaryLoanDecisionTarget?> = _temporaryLoanDecisionTarget.asStateFlow()

    private val _temporaryLoanDecisionBusy = MutableStateFlow(false)
    val temporaryLoanDecisionBusy: StateFlow<Boolean> = _temporaryLoanDecisionBusy.asStateFlow()

    private var transferNotificationsJob: Job? = null
    private var transferNotificationsToken: Long = 0L
    private var workerProfileDetailJob: Job? = null
    private var workerProfileDetailToken: Long = 0L
    private var draftsLoadedForUserKey: String? = null

    // Universal BI Home (PR #98) & Card 0 States
    private val _homeSummary = MutableStateFlow<HomeSummaryPayload?>(null)
    val homeSummary: StateFlow<HomeSummaryPayload?> = _homeSummary.asStateFlow()

    private val _homeSummaryLoading = MutableStateFlow(false)
    val homeSummaryLoading: StateFlow<Boolean> = _homeSummaryLoading.asStateFlow()

    private val _homeSummaryErrorCode = MutableStateFlow<String?>(null)
    val homeSummaryErrorCode: StateFlow<String?> = _homeSummaryErrorCode.asStateFlow()

    private val _homeSummaryErrorMessage = MutableStateFlow<String?>(null)
    val homeSummaryErrorMessage: StateFlow<String?> = _homeSummaryErrorMessage.asStateFlow()

    private val _homeOverviewMode = MutableStateFlow("home") // "home" | "reporting"
    val homeOverviewMode: StateFlow<String> = _homeOverviewMode.asStateFlow()

    private val _homeSummaryUnavailable = MutableStateFlow(false)
    val homeSummaryUnavailable: StateFlow<Boolean> = _homeSummaryUnavailable.asStateFlow()

    @Volatile
    internal var homeSummaryUnavailableForHost: String? = null

    private val _quickLaunchState = MutableStateFlow(QuickLaunchStoredState())
    val quickLaunchState: StateFlow<QuickLaunchStoredState> = _quickLaunchState.asStateFlow()

    private val _hrpProfileSheetOpen = MutableStateFlow(false)
    val hrpProfileSheetOpen: StateFlow<Boolean> = _hrpProfileSheetOpen.asStateFlow()

    private val _hrpProfileDetail = MutableStateFlow<HrpProfilePayload?>(null)
    val hrpProfileDetail: StateFlow<HrpProfilePayload?> = _hrpProfileDetail.asStateFlow()

    private val _hrpProfileLoading = MutableStateFlow(false)
    val hrpProfileLoading: StateFlow<Boolean> = _hrpProfileLoading.asStateFlow()

    private val _hrpProfileStartInEditMode = MutableStateFlow(false)
    val hrpProfileStartInEditMode: StateFlow<Boolean> = _hrpProfileStartInEditMode.asStateFlow()

    private val _hrpProfileSaving = MutableStateFlow(false)
    val hrpProfileSaving: StateFlow<Boolean> = _hrpProfileSaving.asStateFlow()

    private val _hrpProfileSaveError = MutableStateFlow<String?>(null)
    val hrpProfileSaveError: StateFlow<String?> = _hrpProfileSaveError.asStateFlow()

    private val _hrpProfileSaveSuccess = MutableStateFlow<String?>(null)
    val hrpProfileSaveSuccess: StateFlow<String?> = _hrpProfileSaveSuccess.asStateFlow()

    private var pendingHrpProfilePatchIdemKey: String? = null
    private var homeSummaryJob: Job? = null
    private var homeSummaryToken: Long = 0L
    private var hrpProfileJob: Job? = null

    // Native CRM V1 (Batch 1) States
    private val _crmAccess = MutableStateFlow<CrmAccess?>(null)
    val crmAccess: StateFlow<CrmAccess?> = _crmAccess.asStateFlow()

    private val _crmAccessError = MutableStateFlow<String?>(null)
    val crmAccessError: StateFlow<String?> = _crmAccessError.asStateFlow()

    private val _crmUnavailable = MutableStateFlow(false)
    val crmUnavailable: StateFlow<Boolean> = _crmUnavailable.asStateFlow()

    @Volatile
    internal var crmUnavailableForHost: String? = null

    @Volatile
    internal var crmNotificationsUnavailableForHost: String? = null

    private val _crmNotificationsSupported = MutableStateFlow(true)
    val crmNotificationsSupported: StateFlow<Boolean> = _crmNotificationsSupported.asStateFlow()

    private val _crmNotifications = MutableStateFlow<List<CrmNotificationItem>>(emptyList())
    val crmNotifications: StateFlow<List<CrmNotificationItem>> = _crmNotifications.asStateFlow()

    private val _crmNotificationUnreadCount = MutableStateFlow(0)
    val crmNotificationUnreadCount: StateFlow<Int> = _crmNotificationUnreadCount.asStateFlow()

    private val _crmActiveHubTab = MutableStateFlow("leads") // "leads" | "inbox" | "management"
    val crmActiveHubTab: StateFlow<String> = _crmActiveHubTab.asStateFlow()

    private val _crmCatalogs = MutableStateFlow(CrmCatalogs())
    val crmCatalogs: StateFlow<CrmCatalogs> = _crmCatalogs.asStateFlow()

    private val _crmLeadsFilter = MutableStateFlow(CrmLeadsFilterState())
    val crmLeadsFilter: StateFlow<CrmLeadsFilterState> = _crmLeadsFilter.asStateFlow()

    private val _crmLeadsPage = MutableStateFlow<CrmLeadsPage?>(null)
    val crmLeadsPage: StateFlow<CrmLeadsPage?> = _crmLeadsPage.asStateFlow()

    private val _crmLeadsLoading = MutableStateFlow(false)
    val crmLeadsLoading: StateFlow<Boolean> = _crmLeadsLoading.asStateFlow()

    private val _crmLeadsError = MutableStateFlow<String?>(null)
    val crmLeadsError: StateFlow<String?> = _crmLeadsError.asStateFlow()

    private val _crmSavedPresets = MutableStateFlow<List<CrmFilterPreset>>(emptyList())
    val crmSavedPresets: StateFlow<List<CrmFilterPreset>> = _crmSavedPresets.asStateFlow()

    private val _crmSelectedLeadDetail = MutableStateFlow<CrmCareCycleDetail?>(null)
    val crmSelectedLeadDetail: StateFlow<CrmCareCycleDetail?> = _crmSelectedLeadDetail.asStateFlow()

    private val _crmLeadDetailLoading = MutableStateFlow(false)
    val crmLeadDetailLoading: StateFlow<Boolean> = _crmLeadDetailLoading.asStateFlow()

    private val _crmMutationBusy = MutableStateFlow(false)
    val crmMutationBusy: StateFlow<Boolean> = _crmMutationBusy.asStateFlow()

    private val _crmPhoneCheckResult = MutableStateFlow<CrmPhoneCheckResult?>(null)
    val crmPhoneCheckResult: StateFlow<CrmPhoneCheckResult?> = _crmPhoneCheckResult.asStateFlow()

    private val _crmPhoneCheckLoading = MutableStateFlow(false)
    val crmPhoneCheckLoading: StateFlow<Boolean> = _crmPhoneCheckLoading.asStateFlow()

    private val _crmDisputeLookupResults = MutableStateFlow<List<CrmDisputeLookupItem>>(emptyList())
    val crmDisputeLookupResults: StateFlow<List<CrmDisputeLookupItem>> = _crmDisputeLookupResults.asStateFlow()

    private val _crmDisputesPage = MutableStateFlow<CrmDisputesPage?>(null)
    val crmDisputesPage: StateFlow<CrmDisputesPage?> = _crmDisputesPage.asStateFlow()

    private val _crmDisputesLoading = MutableStateFlow(false)
    val crmDisputesLoading: StateFlow<Boolean> = _crmDisputesLoading.asStateFlow()

    private val _crmDisputesSheetOpen = MutableStateFlow(false)
    val crmDisputesSheetOpen: StateFlow<Boolean> = _crmDisputesSheetOpen.asStateFlow()

    private val _crmPendingHandoffs = MutableStateFlow<CrmPendingHandoffsResponse?>(null)
    val crmPendingHandoffs: StateFlow<CrmPendingHandoffsResponse?> = _crmPendingHandoffs.asStateFlow()

    private val _crmPendingHandoffsLoading = MutableStateFlow(false)
    val crmPendingHandoffsLoading: StateFlow<Boolean> = _crmPendingHandoffsLoading.asStateFlow()

    private val _crmHandoffsSheetOpen = MutableStateFlow(false)
    val crmHandoffsSheetOpen: StateFlow<Boolean> = _crmHandoffsSheetOpen.asStateFlow()

    private var pendingCrmDialSession: PendingCrmDialSession? = null
    private val _activeCrmQuickLogTarget = MutableStateFlow<PendingCrmDialSession?>(null)
    val activeCrmQuickLogTarget: StateFlow<PendingCrmDialSession?> = _activeCrmQuickLogTarget.asStateFlow()

    internal var monotonicClockMs: () -> Long = { android.os.SystemClock.elapsedRealtime() }

    private var crmAccessJob: Job? = null
    private var crmNotificationsJob: Job? = null
    private var crmNotificationsToken: Long = 0L
    private var crmLeadsJob: Job? = null
    private var crmLeadsToken: Long = 0L
    private var crmLeadDetailJob: Job? = null
    private var crmPhoneCheckJob: Job? = null
    private val stickyCrmIdempotencyKeys = HashMap<String, Pair<String, String>>()

    // CRM Batch 2 — Native Omnichannel Inbox (`Hộp thư` Zalo OA & Fanpage) + 360° Embedded Thread
    private var crmInboxBucketInitializedForRole: Boolean? = null
    private val _crmInboxFilter = MutableStateFlow(CrmInboxConversationsFilter())
    val crmInboxFilter: StateFlow<CrmInboxConversationsFilter> = _crmInboxFilter.asStateFlow()

    private val _crmInboxPage = MutableStateFlow<CrmInboxConversationsPage?>(null)
    val crmInboxPage: StateFlow<CrmInboxConversationsPage?> = _crmInboxPage.asStateFlow()

    private val _crmInboxLoading = MutableStateFlow(false)
    val crmInboxLoading: StateFlow<Boolean> = _crmInboxLoading.asStateFlow()

    private val _crmInboxError = MutableStateFlow<String?>(null)
    val crmInboxError: StateFlow<String?> = _crmInboxError.asStateFlow()

    private val _crmInboxActiveConversationId = MutableStateFlow<String?>(null)
    val crmInboxActiveConversationId: StateFlow<String?> = _crmInboxActiveConversationId.asStateFlow()

    private val _crmInboxActiveThread = MutableStateFlow<CrmInboxThreadDetail?>(null)
    val crmInboxActiveThread: StateFlow<CrmInboxThreadDetail?> = _crmInboxActiveThread.asStateFlow()

    private val _crmInboxThreadLoading = MutableStateFlow(false)
    val crmInboxThreadLoading: StateFlow<Boolean> = _crmInboxThreadLoading.asStateFlow()

    private val _crmInboxThreadError = MutableStateFlow<String?>(null)
    val crmInboxThreadError: StateFlow<String?> = _crmInboxThreadError.asStateFlow()

    private val _crmInboxSendingMessage = MutableStateFlow(false)
    val crmInboxSendingMessage: StateFlow<Boolean> = _crmInboxSendingMessage.asStateFlow()

    private val _crmInboxWindowExpiredAlert = MutableStateFlow<String?>(null)
    val crmInboxWindowExpiredAlert: StateFlow<String?> = _crmInboxWindowExpiredAlert.asStateFlow()

    private val _crmInboxProtectedReassignBanner = MutableStateFlow<String?>(null)
    val crmInboxProtectedReassignBanner: StateFlow<String?> = _crmInboxProtectedReassignBanner.asStateFlow()

    private val _crmInboxQuickReplies = MutableStateFlow<List<CrmInboxQuickReplySnippet>>(emptyList())
    val crmInboxQuickReplies: StateFlow<List<CrmInboxQuickReplySnippet>> = _crmInboxQuickReplies.asStateFlow()

    private val _crmInboxQuickRepliesLoading = MutableStateFlow(false)
    val crmInboxQuickRepliesLoading: StateFlow<Boolean> = _crmInboxQuickRepliesLoading.asStateFlow()

    private val _crmLeadEmbeddedThread = MutableStateFlow<CrmInboxThreadDetail?>(null)
    val crmLeadEmbeddedThread: StateFlow<CrmInboxThreadDetail?> = _crmLeadEmbeddedThread.asStateFlow()

    private val _crmLeadEmbeddedThreadLoading = MutableStateFlow(false)
    val crmLeadEmbeddedThreadLoading: StateFlow<Boolean> = _crmLeadEmbeddedThreadLoading.asStateFlow()

    private val _crmInboxReadWatermarks = MutableStateFlow<Map<String, Long>>(emptyMap())
    val crmInboxReadWatermarks: StateFlow<Map<String, Long>> = _crmInboxReadWatermarks.asStateFlow()

    @Volatile
    private var crmInboxReadLoadedScopeKey: String? = null

    @Volatile
    private var lastResolvedInboxHostUrl: String? = null

    private val crmInboxServerReadSyncedMs = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private var pushDeviceSyncJob: Job? = null

    private var crmInboxListJob: Job? = null
    private var crmInboxListToken: Long = 0L
    private var crmInboxThreadJob: Job? = null
    private var crmInboxThreadToken: Long = 0L
    private var crmInboxEmbeddedThreadJob: Job? = null
    private var crmInboxEmbeddedThreadToken: Long = 0L
    private var crmInboxListPollJob: Job? = null
    private var crmInboxThreadPollJob: Job? = null

    internal var crmInboxThreadPollIntervalMs: Long = 4_500L
    internal var crmInboxListPollIntervalMs: Long = 6_000L

    val isCrmInboxListPollingActive: Boolean
        get() = crmInboxListPollJob?.isActive == true

    val isCrmInboxThreadPollingActive: Boolean
        get() = crmInboxThreadPollJob?.isActive == true

    val newWorkerDraftRows = mutableStateListOf<NewWorkerEntryDraft>()

    private fun normalizeDraftForTemporaryLoanGate(draft: NewWorkerEntryDraft): NewWorkerEntryDraft {
        return if (!DirectEntryContract.TEMPORARY_LOAN_INTAKE_ENABLED &&
            (!draft.assignmentKind.equals("STANDARD", ignoreCase = true) || draft.loanHomeEntryId != null)
        ) {
            draft.copy(assignmentKind = "STANDARD", loanHomeEntryId = null)
        } else {
            draft
        }
    }

    fun ensureInitialNewWorkerDraftRow(
        catalog: DirectEntryCatalog? = _catalog.value,
        actorOverride: AppActor? = null
    ) {
        val actor = resolveSessionActor(actorOverride)
        if (actor != null && newWorkerDraftRows.isEmpty()) {
            val userKey = actor.appUserId.lowercase(Locale.ROOT)
            if (draftsLoadedForUserKey != userKey) {
                draftsLoadedForUserKey = userKey
                viewModelScope.launch {
                    val host = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
                    val rawRestored = withContext(Dispatchers.IO) {
                        repository.directEntryDraftStore.loadDrafts(actor.appUserId, host)
                    }
                    val restored = rawRestored.map { normalizeDraftForTemporaryLoanGate(it) }
                    val activeActor = resolveSessionActor(actorOverride)
                    if (activeActor?.appUserId.equals(actor.appUserId, ignoreCase = true) &&
                        restored.isNotEmpty() &&
                        (newWorkerDraftRows.isEmpty() || newWorkerDraftRows.none { it.isStarted })
                    ) {
                        newWorkerDraftRows.clear()
                        newWorkerDraftRows.addAll(restored)
                        if (restored != rawRestored) {
                            persistNewWorkerDraftRows()
                        }
                    }
                }
            }
        }
        if (newWorkerDraftRows.isEmpty()) {
            newWorkerDraftRows.add(DirectEntryContract.createDefaultWorkerDraft(catalog = catalog))
        }
    }

    fun persistNewWorkerDraftRows() {
        val actor = currentActor.value ?: return
        val snapshot = newWorkerDraftRows.toList()
        viewModelScope.launch(Dispatchers.IO) {
            val host = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
            repository.directEntryDraftStore.saveDrafts(actor.appUserId, host, snapshot)
        }
    }

    fun formatReconciliationGuidance(
        actor: AppActor? = currentActor.value,
        cccdRef: String? = null,
        nationalIdMasked: String? = null,
        reconciliation: WorkerReconciliationInfo? = null
    ): String {
        val refLabel = listOfNotNull(
            nationalIdMasked?.takeIf { it.isNotBlank() },
            cccdRef?.takeIf { it.isNotBlank() }?.let { "ref:$it" }
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
        val detail = reconciliation?.holdReason?.takeIf { it.isNotBlank() }?.let { " Lý do: $it." }.orEmpty()
        return if (actor?.canManageWorkerReviewHolds == true) {
            "CCCD$refLabel đang cần đối soát định danh.$detail Mở Web BI → Hàng đợi đối soát định danh (Review Holds) để gộp/xác nhận trước khi tiếp tục."
        } else {
            "CCCD$refLabel đang chờ đối soát định danh.$detail Không thể tự tạo hồ sơ mới — vui lòng báo Quản trị viên / Vận hành xử lý."
        }
    }

    fun updateDraftRow(localId: String, transform: (NewWorkerEntryDraft) -> NewWorkerEntryDraft) {
        val idx = newWorkerDraftRows.indexOfFirst { it.localId == localId }
        if (idx >= 0) {
            newWorkerDraftRows[idx] = transform(newWorkerDraftRows[idx])
            persistNewWorkerDraftRows()
        }
    }

    fun unlockDraftCccdForChange(localId: String) {
        workerLookupJobs.remove(localId)?.cancel()
        workerLookupTokens[localId] = (workerLookupTokens[localId] ?: 0L) + 1L
        updateDraftRow(localId) { row ->
            val clearMatchedPii = row.cccdLocked ||
                !row.workerId.isNullOrBlank() ||
                row.lookupState == WorkerLookupState.EXISTING_PROFILE
            row.copy(
                fullName = if (clearMatchedPii) "" else row.fullName,
                genderUi = if (clearMatchedPii) "" else row.genderUi,
                birthDateUi = if (clearMatchedPii) "" else row.birthDateUi,
                phone = if (clearMatchedPii) "" else row.phone,
                address = if (clearMatchedPii) "" else row.address,
                cccdIssueDateUi = if (clearMatchedPii) "" else row.cccdIssueDateUi,
                cccdIssuePlace = if (clearMatchedPii) "" else row.cccdIssuePlace,
                cccdLocked = false,
                workerId = null,
                workerCode = null,
                workerProfileVersion = null,
                lookupState = WorkerLookupState.IDLE,
                lookupMessage = null,
                lookupCccdRef = null,
                lookupNationalIdMasked = null,
                lookupReconciliation = null,
                editingExistingPersonalInfo = false,
                lookupCanIntakeEdit = true,
                lookupPiiRedacted = false,
                lookupBaselineFullName = null,
                lookupBaselineGenderUi = null,
                lookupBaselineBirthDateUi = null,
                lookupBaselinePhone = null,
                lookupPhoneMasked = false,
                lookupMaskedPhoneDisplay = null,
                lookupBaselineAddress = null,
                lookupBaselineIssueDateUi = null,
                lookupBaselineIssuePlace = null,
                lookupActiveEpisodes = emptyList(),
                lookupLoanHomeCandidates = emptyList(),
                assignmentKind = "STANDARD",
                loanHomeEntryId = null,
                createIdempotencyKey = null,
                patchIdempotencyKey = null,
                attachIdempotencyKey = null,
                createPayloadFingerprint = null,
                patchPayloadFingerprint = null,
                attachPayloadFingerprint = null
            )
        }
    }

    fun setDraftAssignmentMode(
        localId: String,
        assignmentKind: String,
        loanHomeEntryId: String? = null
    ) {
        val normalized = if (DirectEntryContract.TEMPORARY_LOAN_INTAKE_ENABLED &&
            assignmentKind.equals("TEMPORARY_LOAN", ignoreCase = true)
        ) {
            "TEMPORARY_LOAN"
        } else {
            "STANDARD"
        }
        updateDraftRow(localId) { row ->
            if (normalized == "STANDARD") {
                row.copy(
                    assignmentKind = "STANDARD",
                    loanHomeEntryId = null
                )
            } else {
                val resolvedHomeId = loanHomeEntryId?.trim()?.ifEmpty { null }
                    ?: if (row.lookupLoanHomeCandidates.size == 1) {
                        row.lookupLoanHomeCandidates.first().entryId
                    } else {
                        row.loanHomeEntryId
                    }
                val loadedCatalog = _catalog.value
                val hrpRecruiters = loadedCatalog?.recruiters?.filter { it.providerType == "hrp" }.orEmpty()
                val currentRecIsHrp = row.recruiterId.isNotBlank() &&
                    row.effectiveSourceMode != WorkerSourceMode.VENDOR &&
                    (loadedCatalog == null || hrpRecruiters.any { it.recruiterId == row.recruiterId })
                val (nextRecId, nextRecDisplay) = if (currentRecIsHrp) {
                    row.recruiterId to row.recruiterDisplay
                } else {
                    val selfId = currentActor.value?.selfRecruiterSuggestion
                    val suggested = hrpRecruiters.firstOrNull { it.recruiterId == selfId }
                        ?: hrpRecruiters.firstOrNull()
                    suggested?.recruiterId.orEmpty() to suggested?.label.orEmpty()
                }
                row.copy(
                    assignmentKind = "TEMPORARY_LOAN",
                    loanHomeEntryId = resolvedHomeId,
                    sourceMode = WorkerSourceMode.HRP_DIRECT,
                    providerType = "hrp",
                    recruiterId = nextRecId,
                    recruiterDisplay = nextRecDisplay,
                    collaboratorId = "",
                    collaboratorDisplayName = "",
                    employmentStatusUi = "Đang làm"
                )
            }
        }
    }

    fun applyDecodedCccdQrToDraft(
        localId: String,
        qr: CccdDecodedQrPayload,
        overwriteExisting: Boolean,
        sourceLabel: String? = null,
        actorOverride: AppActor? = null
    ): Boolean {
        val idx = newWorkerDraftRows.indexOfFirst { it.localId == localId }
        if (idx < 0) return false
        val before = newWorkerDraftRows[idx]
        // Locked CCCD (matched EXISTING_PROFILE) must never be overwritten, unlocked, or clobbered by QR decode.
        if (before.cccdLocked) {
            if (overwriteExisting) {
                showBanner(
                    "Số CCCD đang khóa theo hồ sơ ${before.workerCode ?: before.cccd}. Bấm \"Đổi CCCD\" để quét NLĐ khác.",
                    isError = false
                )
            }
            return false
        }
        val after = CccdQrDecoder.applyQrPayloadToDraft(
            draft = before,
            qr = qr,
            overwriteExisting = overwriteExisting
        )
        val changed = after != before
        if (changed) {
            newWorkerDraftRows[idx] = after
            persistNewWorkerDraftRows()
        }
        val shouldLookup = DirectEntryContract.isValidCccd12(after.cccd) && (
            overwriteExisting || after.cccd != before.cccd
        )
        if (shouldLookup) {
            scheduleWorkerProfileLookup(
                localId = after.localId,
                rawCccd = after.cccd,
                immediate = true,
                actorOverride = actorOverride
            )
        }
        if (overwriteExisting) {
            showBanner("Đã quét mã QR CCCD (${qr.cccd12}) và đang tra cứu hồ sơ định danh.")
        } else if (changed && !sourceLabel.isNullOrBlank()) {
            showBanner("Đã tự động đọc $sourceLabel (${qr.cccd12}) và điền các trường còn trống.")
        }
        return changed || shouldLookup
    }

    fun toggleDraftPersonalInfoEdit(localId: String, enabled: Boolean) {
        updateDraftRow(localId) { row ->
            if (row.lookupState != WorkerLookupState.EXISTING_PROFILE) {
                row
            } else if (!enabled) {
                // Revert edits back to canonical lookup baseline
                row.copy(
                    editingExistingPersonalInfo = false,
                    fullName = row.lookupBaselineFullName ?: row.fullName,
                    genderUi = row.lookupBaselineGenderUi ?: row.genderUi,
                    birthDateUi = row.lookupBaselineBirthDateUi ?: row.birthDateUi,
                    phone = if (row.isLookupPhoneMasked) "" else (row.lookupBaselinePhone ?: row.phone),
                    address = row.lookupBaselineAddress ?: row.address,
                    cccdIssueDateUi = row.lookupBaselineIssueDateUi ?: row.cccdIssueDateUi,
                    cccdIssuePlace = row.lookupBaselineIssuePlace ?: row.cccdIssuePlace,
                    patchIdempotencyKey = null,
                    patchPayloadFingerprint = null
                )
            } else if (!row.lookupCanIntakeEdit) {
                row.copy(editingExistingPersonalInfo = false)
            } else {
                row.copy(editingExistingPersonalInfo = true)
            }
        }
    }

    fun scheduleWorkerProfileLookup(
        localId: String,
        rawCccd: String,
        immediate: Boolean = false,
        actorOverride: AppActor? = null
    ) {
        val cleanCccd = rawCccd.filter { it.isDigit() }.take(12)
        val currentRow = newWorkerDraftRows.firstOrNull { it.localId == localId }
        if (currentRow?.cccdLocked == true && cleanCccd != currentRow.cccd) {
            return
        }
        workerLookupJobs.remove(localId)?.cancel()
        val nextToken = (workerLookupTokens[localId] ?: 0L) + 1L
        workerLookupTokens[localId] = nextToken

        if (!DirectEntryContract.isValidCccd12(cleanCccd)) {
            updateDraftRow(localId) { row ->
                row.copy(
                    lookupState = WorkerLookupState.IDLE,
                    lookupMessage = null,
                    lookupCccdRef = null,
                    lookupNationalIdMasked = null,
                    lookupReconciliation = null,
                    workerId = null,
                    workerCode = null,
                    workerProfileVersion = null,
                    cccdLocked = false,
                    editingExistingPersonalInfo = false,
                    lookupCanIntakeEdit = true,
                    lookupPiiRedacted = false,
                    lookupPhoneMasked = false,
                    lookupMaskedPhoneDisplay = null,
                    lookupActiveEpisodes = emptyList(),
                    lookupLoanHomeCandidates = emptyList(),
                    assignmentKind = "STANDARD",
                    loanHomeEntryId = null
                )
            }
            return
        }

        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId

        workerLookupJobs[localId] = viewModelScope.launch {
            if (!immediate) {
                delay(300L)
            }
            if (workerLookupTokens[localId] != nextToken || !isSessionValid(expectedGen, expectedActorId)) {
                return@launch
            }
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }
                .onFailure { it.rethrowIfCancelled() }
                .getOrDefault("")
            if (workerLookupTokens[localId] != nextToken || !isSessionValid(expectedGen, expectedActorId)) {
                return@launch
            }
            if (workerIdentityUnavailableForHost == currentHost) {
                _workerIdentitySupported.value = false
                return@launch
            }

            updateDraftRow(localId) { row ->
                row.copy(
                    lookupState = WorkerLookupState.LOADING,
                    lookupMessage = "Đang tra cứu hồ sơ CCCD…"
                )
            }

            try {
                val res = repository.directEntryService.lookupWorkerProfile(cleanCccd)
                if (workerLookupTokens[localId] != nextToken || !isSessionValid(expectedGen, expectedActorId)) {
                    return@launch
                }
                _workerIdentitySupported.value = true
                when (res.status) {
                    "EXISTING_PROFILE" -> {
                        val p = res.profile!!
                        val genderUi = when (p.gender?.trim()?.uppercase(Locale.ROOT)) {
                            "MALE" -> "Nam"
                            "FEMALE" -> "Nữ"
                            "OTHER" -> "Khác"
                            else -> ""
                        }
                        val dobUi = p.dateOfBirth?.let { DirectEntryContract.isoDateToUiDate(it) }.orEmpty()
                        val issuedAtUi = p.nationalIdIssuedAt?.let { DirectEntryContract.isoDateToUiDate(it) }.orEmpty()
                        val isPhoneMasked = p.isPhoneMasked
                        val phoneVal = if (isPhoneMasked) "" else p.phone.orEmpty()
                        val maskedPhoneDisplay = if (isPhoneMasked) p.phone?.trim()?.ifEmpty { null } else null
                        val addrVal = p.address.orEmpty()
                        val placeVal = p.nationalIdIssuedPlace.orEmpty()
                        val autoLoanHomeId = if (DirectEntryContract.TEMPORARY_LOAN_INTAKE_ENABLED && p.loanHomeCandidates.size == 1) {
                            p.loanHomeCandidates.first().entryId
                        } else {
                            null
                        }
                        updateDraftRow(localId) { row ->
                            row.copy(
                                cccd = p.nationalId ?: cleanCccd,
                                fullName = p.displayName,
                                genderUi = genderUi,
                                birthDateUi = dobUi,
                                phone = phoneVal,
                                address = addrVal,
                                cccdIssueDateUi = issuedAtUi,
                                cccdIssuePlace = placeVal,
                                lookupState = WorkerLookupState.EXISTING_PROFILE,
                                lookupMessage = "Đã tìm thấy hồ sơ định danh ${p.workerCode} (${p.episodeCount} đợt làm việc).",
                                lookupCccdRef = res.cccdRef,
                                lookupNationalIdMasked = p.nationalIdMasked ?: res.nationalIdMasked,
                                lookupReconciliation = null,
                                workerId = p.workerId,
                                workerCode = p.workerCode,
                                workerProfileVersion = p.version,
                                cccdLocked = true,
                                editingExistingPersonalInfo = false,
                                lookupCanIntakeEdit = p.allowedActions.canIntakeEdit,
                                lookupPiiRedacted = p.piiRedacted,
                                lookupBaselineFullName = p.displayName,
                                lookupBaselineGenderUi = genderUi,
                                lookupBaselineBirthDateUi = dobUi,
                                lookupBaselinePhone = if (isPhoneMasked) null else phoneVal,
                                lookupPhoneMasked = isPhoneMasked,
                                lookupMaskedPhoneDisplay = maskedPhoneDisplay,
                                lookupBaselineAddress = addrVal,
                                lookupBaselineIssueDateUi = issuedAtUi,
                                lookupBaselineIssuePlace = placeVal,
                                lookupActiveEpisodes = p.activeEpisodes,
                                lookupLoanHomeCandidates = p.loanHomeCandidates,
                                assignmentKind = "STANDARD",
                                loanHomeEntryId = autoLoanHomeId
                            )
                        }
                    }
                    "NOT_FOUND" -> {
                        updateDraftRow(localId) { row ->
                            row.copy(
                                lookupState = WorkerLookupState.NOT_FOUND,
                                lookupMessage = "Chưa có hồ sơ với CCCD này — nhập đầy đủ thông tin để Tạo hồ sơ mới.",
                                lookupCccdRef = res.cccdRef,
                                lookupNationalIdMasked = res.nationalIdMasked,
                                lookupReconciliation = null,
                                workerId = null,
                                workerCode = null,
                                workerProfileVersion = null,
                                cccdLocked = false,
                                editingExistingPersonalInfo = false,
                                lookupCanIntakeEdit = true,
                                lookupPiiRedacted = false,
                                lookupBaselineFullName = null,
                                lookupBaselineGenderUi = null,
                                lookupBaselineBirthDateUi = null,
                                lookupBaselinePhone = null,
                                lookupPhoneMasked = false,
                                lookupMaskedPhoneDisplay = null,
                                lookupBaselineAddress = null,
                                lookupBaselineIssueDateUi = null,
                                lookupBaselineIssuePlace = null,
                                lookupActiveEpisodes = emptyList(),
                                lookupLoanHomeCandidates = emptyList(),
                                assignmentKind = "STANDARD",
                                loanHomeEntryId = null
                            )
                        }
                    }
                    "NEEDS_RECONCILIATION" -> {
                        val guidance = formatReconciliationGuidance(
                            actor = actor,
                            cccdRef = res.cccdRef,
                            nationalIdMasked = res.nationalIdMasked,
                            reconciliation = res.reconciliation
                        )
                        updateDraftRow(localId) { row ->
                            row.copy(
                                lookupState = WorkerLookupState.NEEDS_RECONCILIATION,
                                lookupMessage = guidance,
                                lookupCccdRef = res.cccdRef,
                                lookupNationalIdMasked = res.nationalIdMasked,
                                lookupReconciliation = res.reconciliation,
                                workerId = null,
                                workerCode = null,
                                workerProfileVersion = null,
                                cccdLocked = false,
                                editingExistingPersonalInfo = false,
                                lookupCanIntakeEdit = true,
                                lookupPiiRedacted = false,
                                lookupPhoneMasked = false,
                                lookupMaskedPhoneDisplay = null,
                                lookupActiveEpisodes = emptyList(),
                                lookupLoanHomeCandidates = emptyList(),
                                assignmentKind = "STANDARD",
                                loanHomeEntryId = null
                            )
                        }
                    }
                }
            } catch (e: BackendApiException) {
                if (workerLookupTokens[localId] != nextToken || !isSessionValid(expectedGen, expectedActorId)) {
                    return@launch
                }
                if (e.statusCode == 404 || e.kind == BackendFailureKind.NOT_FOUND) {
                    // Production host (pre-PR#87) returns 404 HTML/JSON -> clean fallback to legacy worker-profile/1.2
                    workerIdentityUnavailableForHost = currentHost
                    _workerIdentitySupported.value = false
                    updateDraftRow(localId) { row ->
                        row.copy(
                            lookupState = WorkerLookupState.IDLE,
                            lookupMessage = null,
                            editingExistingPersonalInfo = false,
                            lookupCanIntakeEdit = true,
                            lookupPiiRedacted = false,
                            assignmentKind = "STANDARD",
                            loanHomeEntryId = null
                        )
                    }
                } else {
                    // NEVER treat offline/5xx/403 as NOT_FOUND!
                    val retryMsg = if (e.kind == BackendFailureKind.NETWORK ||
                        e.kind == BackendFailureKind.SERVER_UNAVAILABLE ||
                        e.kind == BackendFailureKind.RATE_LIMITED
                    ) {
                        "Chưa tra cứu được CCCD do kết nối mạng/máy chủ. Vui lòng bấm Thử lại (không tự tạo hồ sơ mới)."
                    } else {
                        e.message
                    }
                    updateDraftRow(localId) { row ->
                        row.copy(
                            lookupState = WorkerLookupState.NETWORK_ERROR,
                            lookupMessage = retryMsg,
                            workerId = null,
                            workerCode = null,
                            workerProfileVersion = null,
                            cccdLocked = false,
                            editingExistingPersonalInfo = false,
                            lookupCanIntakeEdit = true,
                            lookupPiiRedacted = false,
                            assignmentKind = "STANDARD",
                            loanHomeEntryId = null
                        )
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (workerLookupTokens[localId] != nextToken || !isSessionValid(expectedGen, expectedActorId)) {
                    return@launch
                }
                updateDraftRow(localId) { row ->
                    row.copy(
                        lookupState = WorkerLookupState.NETWORK_ERROR,
                        lookupMessage = "Chưa tra cứu được CCCD. Vui lòng bấm Thử lại.",
                        editingExistingPersonalInfo = false,
                        lookupCanIntakeEdit = true,
                        lookupPiiRedacted = false,
                        assignmentKind = "STANDARD",
                        loanHomeEntryId = null
                    )
                }
            }
        }
    }

    private val backgroundUploadMutex = Mutex()

    private var workerFetchJob: Job? = null
    private var workerFetchToken: Long = 0L
    private var lastSearchQuery: String = ""
    private var lastFilterProjectId: String? = null
    private var lastFilterRecruiterId: String? = null
    private var lastFilterStatus: String? = null
    private var lastFilterProviderType: String? = null
    private var lastFilterConfirmationStatus: String? = null
    private var lastFilterBorrowedIdOnly: Boolean = false
    private var lastFilterEntryId: String? = null
    private var lastFilterWorkerId: String? = null

    // Work Reports States (Backend authority only; zero seed data)
    val workReports: StateFlow<List<WorkReportObligationEntity>> = repository.workReportsFlow
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _workReportsLoading = MutableStateFlow(false)
    val workReportsLoading: StateFlow<Boolean> = _workReportsLoading.asStateFlow()

    private val _workReportsError = MutableStateFlow<String?>(null)
    val workReportsError: StateFlow<String?> = _workReportsError.asStateFlow()

    private val _reviewQueue = MutableStateFlow<List<WorkReportReviewItem>>(emptyList())
    val reviewQueue: StateFlow<List<WorkReportReviewItem>> = _reviewQueue.asStateFlow()

    private val _analyticsSnapshot = MutableStateFlow<WorkReportAnalyticsSnapshot?>(null)
    val analyticsSnapshot: StateFlow<WorkReportAnalyticsSnapshot?> = _analyticsSnapshot.asStateFlow()

    private val _availableReportTemplates = MutableStateFlow<List<WorkReportTemplateOption>>(emptyList())
    val availableReportTemplates: StateFlow<List<WorkReportTemplateOption>> = _availableReportTemplates.asStateFlow()

    private val _editingObligation = MutableStateFlow<WorkReportObligationEntity?>(null)
    val editingObligation: StateFlow<WorkReportObligationEntity?> = _editingObligation.asStateFlow()

    private val _workReportMutationBusy = MutableStateFlow(false)
    val workReportMutationBusy: StateFlow<Boolean> = _workReportMutationBusy.asStateFlow()

    // Attendance GPS & Outbox States (Zero fake GPS fallback)
    private val _gpsSnapshot = MutableStateFlow<GpsSnapshot?>(null)
    val gpsSnapshot: StateFlow<GpsSnapshot?> = _gpsSnapshot.asStateFlow()

    private val _gpsLoading = MutableStateFlow(false)
    val gpsLoading: StateFlow<Boolean> = _gpsLoading.asStateFlow()

    private val _gpsError = MutableStateFlow<String?>(null)
    val gpsError: StateFlow<String?> = _gpsError.asStateFlow()

    private val _submittingAttendance = MutableStateFlow(false)
    val submittingAttendance: StateFlow<Boolean> = _submittingAttendance.asStateFlow()

    val timeAnchorState: StateFlow<TimeAnchorUiState> = repository.attendanceTimeAnchorManager.uiState

    val attendanceRecords: StateFlow<List<AttendanceEntity>> = repository.attendanceFlow
        .catch { e -> if (e is CancellationException) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Leave Request & Leave Approval States (Backend authority only; zero client-side role inference)
    private val _activeAttendanceTab = MutableStateFlow(AttendanceAreaTab.CHECK_IN)
    val activeAttendanceTab: StateFlow<AttendanceAreaTab> = _activeAttendanceTab.asStateFlow()

    private val _selectedAttendanceHistoryDateIso = MutableStateFlow(DirectEntryContract.todayIsoInHcm())
    val selectedAttendanceHistoryDateIso: StateFlow<String> = _selectedAttendanceHistoryDateIso.asStateFlow()

    private val _workReportFilterDate = MutableStateFlow<String?>(null)
    val workReportFilterDate: StateFlow<String?> = _workReportFilterDate.asStateFlow()

    private val _leaveYear = MutableStateFlow(LeaveContract.currentVietnamLeaveYear())
    val leaveYear: StateFlow<Int> = _leaveYear.asStateFlow()

    private val _myLeaveSummary = MutableStateFlow<LeaveMeSummaryProjection?>(null)
    val myLeaveSummary: StateFlow<LeaveMeSummaryProjection?> = _myLeaveSummary.asStateFlow()

    private val _myLeaveLoading = MutableStateFlow(false)
    val myLeaveLoading: StateFlow<Boolean> = _myLeaveLoading.asStateFlow()

    private val _myLeaveError = MutableStateFlow<String?>(null)
    val myLeaveError: StateFlow<String?> = _myLeaveError.asStateFlow()

    private val _myLeaveErrorCode = MutableStateFlow<String?>(null)
    val myLeaveErrorCode: StateFlow<String?> = _myLeaveErrorCode.asStateFlow()

    val leaveDraftDays = mutableStateListOf<LeaveDraftDayInput>()

    private val _leaveDraftReason = MutableStateFlow("")
    val leaveDraftReason: StateFlow<String> = _leaveDraftReason.asStateFlow()

    private val _leaveMutationBusy = MutableStateFlow(false)
    val leaveMutationBusy: StateFlow<Boolean> = _leaveMutationBusy.asStateFlow()

    private val _leaveMutationError = MutableStateFlow<String?>(null)
    val leaveMutationError: StateFlow<String?> = _leaveMutationError.asStateFlow()

    private val _leaveInboxStatusFilter = MutableStateFlow("PENDING")
    val leaveInboxStatusFilter: StateFlow<String> = _leaveInboxStatusFilter.asStateFlow()

    private val _leaveInboxPage = MutableStateFlow(1)
    val leaveInboxPage: StateFlow<Int> = _leaveInboxPage.asStateFlow()

    private val _leaveApprovalInbox = MutableStateFlow<LeaveApprovalInboxProjection?>(null)
    val leaveApprovalInbox: StateFlow<LeaveApprovalInboxProjection?> = _leaveApprovalInbox.asStateFlow()

    private val _leaveInboxLoading = MutableStateFlow(false)
    val leaveInboxLoading: StateFlow<Boolean> = _leaveInboxLoading.asStateFlow()

    private val _leaveInboxError = MutableStateFlow<String?>(null)
    val leaveInboxError: StateFlow<String?> = _leaveInboxError.asStateFlow()

    private val _leaveInboxSearch = MutableStateFlow("")
    val leaveInboxSearch: StateFlow<String> = _leaveInboxSearch.asStateFlow()

    private val _leaveInboxLeaveTypeFilter = MutableStateFlow("ALL")
    val leaveInboxLeaveTypeFilter: StateFlow<String> = _leaveInboxLeaveTypeFilter.asStateFlow()

    private val _leaveInboxUnitKindFilter = MutableStateFlow("ALL")
    val leaveInboxUnitKindFilter: StateFlow<String> = _leaveInboxUnitKindFilter.asStateFlow()

    private val _leaveInboxFromDate = MutableStateFlow("")
    val leaveInboxFromDate: StateFlow<String> = _leaveInboxFromDate.asStateFlow()

    private val _leaveInboxToDate = MutableStateFlow("")
    val leaveInboxToDate: StateFlow<String> = _leaveInboxToDate.asStateFlow()

    private val _leaveEmployeeHistoryTarget = MutableStateFlow<LeaveEmployeeHistoryTarget?>(null)
    val leaveEmployeeHistoryTarget: StateFlow<LeaveEmployeeHistoryTarget?> = _leaveEmployeeHistoryTarget.asStateFlow()

    private val _leaveEmployeeHistoryYear = MutableStateFlow(LeaveContract.currentVietnamLeaveYear())
    val leaveEmployeeHistoryYear: StateFlow<Int> = _leaveEmployeeHistoryYear.asStateFlow()

    private val _leaveEmployeeHistoryYearMonth = MutableStateFlow("ALL")
    val leaveEmployeeHistoryYearMonth: StateFlow<String> = _leaveEmployeeHistoryYearMonth.asStateFlow()

    private val _leaveEmployeeHistoryStatus = MutableStateFlow("ALL")
    val leaveEmployeeHistoryStatus: StateFlow<String> = _leaveEmployeeHistoryStatus.asStateFlow()

    private val _leaveEmployeeHistoryPage = MutableStateFlow(1)
    val leaveEmployeeHistoryPage: StateFlow<Int> = _leaveEmployeeHistoryPage.asStateFlow()

    private val _leaveEmployeeHistoryData = MutableStateFlow<LeaveEmployeeHistoryProjection?>(null)
    val leaveEmployeeHistoryData: StateFlow<LeaveEmployeeHistoryProjection?> = _leaveEmployeeHistoryData.asStateFlow()

    private val _leaveEmployeeHistoryLoading = MutableStateFlow(false)
    val leaveEmployeeHistoryLoading: StateFlow<Boolean> = _leaveEmployeeHistoryLoading.asStateFlow()

    private val _leaveEmployeeHistoryError = MutableStateFlow<String?>(null)
    val leaveEmployeeHistoryError: StateFlow<String?> = _leaveEmployeeHistoryError.asStateFlow()

    private var leaveEmployeeHistoryFetchToken = 0
    private var leaveEmployeeHistoryFetchJob: Job? = null

    // Attendance Explanation ("Giải trình chấm công") & Approval ("Xét duyệt giải trình") States
    private val _explanationSelectedDate = MutableStateFlow(AttendanceExplanationContract.todayVietnamIsoDate())
    val explanationSelectedDate: StateFlow<String> = _explanationSelectedDate.asStateFlow()

    private val _myExplanationsOverview = MutableStateFlow<AttendanceMyExplanationsOverviewProjection?>(null)
    val myExplanationsOverview: StateFlow<AttendanceMyExplanationsOverviewProjection?> = _myExplanationsOverview.asStateFlow()

    private val _myExplanationsLoading = MutableStateFlow(false)
    val myExplanationsLoading: StateFlow<Boolean> = _myExplanationsLoading.asStateFlow()

    private val _myExplanationsError = MutableStateFlow<String?>(null)
    val myExplanationsError: StateFlow<String?> = _myExplanationsError.asStateFlow()

    private val _myExplanationsErrorCode = MutableStateFlow<String?>(null)
    val myExplanationsErrorCode: StateFlow<String?> = _myExplanationsErrorCode.asStateFlow()

    private val _explanationMutationBusy = MutableStateFlow(false)
    val explanationMutationBusy: StateFlow<Boolean> = _explanationMutationBusy.asStateFlow()

    private val _explanationMutationError = MutableStateFlow<String?>(null)
    val explanationMutationError: StateFlow<String?> = _explanationMutationError.asStateFlow()

    private val _explanationInboxStatusFilter = MutableStateFlow("PENDING")
    val explanationInboxStatusFilter: StateFlow<String> = _explanationInboxStatusFilter.asStateFlow()

    private val _explanationInboxPage = MutableStateFlow(1)
    val explanationInboxPage: StateFlow<Int> = _explanationInboxPage.asStateFlow()

    private val _explanationApprovalInbox = MutableStateFlow<AttendanceExplanationApprovalInboxProjection?>(null)
    val explanationApprovalInbox: StateFlow<AttendanceExplanationApprovalInboxProjection?> =
        _explanationApprovalInbox.asStateFlow()

    private val _explanationInboxLoading = MutableStateFlow(false)
    val explanationInboxLoading: StateFlow<Boolean> = _explanationInboxLoading.asStateFlow()

    private val _explanationInboxError = MutableStateFlow<String?>(null)
    val explanationInboxError: StateFlow<String?> = _explanationInboxError.asStateFlow()

    private val _explanationInboxErrorCode = MutableStateFlow<String?>(null)
    val explanationInboxErrorCode: StateFlow<String?> = _explanationInboxErrorCode.asStateFlow()

    private var myExplanationsFetchJob: Job? = null
    private var explanationInboxFetchJob: Job? = null

    // Salary Advance States (QLDA only on Android; backend authority only)
    private val _salaryAdvanceContext = MutableStateFlow<SalaryAdvanceActorContext?>(null)
    val salaryAdvanceContext: StateFlow<SalaryAdvanceActorContext?> = _salaryAdvanceContext.asStateFlow()

    private val _salaryAdvanceContextLoading = MutableStateFlow(false)
    val salaryAdvanceContextLoading: StateFlow<Boolean> = _salaryAdvanceContextLoading.asStateFlow()

    private val _salaryAdvanceDialogOpen = MutableStateFlow(false)
    val salaryAdvanceDialogOpen: StateFlow<Boolean> = _salaryAdvanceDialogOpen.asStateFlow()

    private val _salaryAdvanceWorkspaceTab = MutableStateFlow("CREATE")
    val salaryAdvanceWorkspaceTab: StateFlow<String> = _salaryAdvanceWorkspaceTab.asStateFlow()

    private val _salaryAdvanceWorkerEligibilityFilter = MutableStateFlow("ALL")
    val salaryAdvanceWorkerEligibilityFilter: StateFlow<String> = _salaryAdvanceWorkerEligibilityFilter.asStateFlow()

    private val _salaryAdvanceWorkerPickerExpanded = MutableStateFlow(true)
    val salaryAdvanceWorkerPickerExpanded: StateFlow<Boolean> = _salaryAdvanceWorkerPickerExpanded.asStateFlow()

    private val _salaryAdvanceRequests = MutableStateFlow<List<SalaryAdvanceRequestSummary>>(emptyList())
    val salaryAdvanceRequests: StateFlow<List<SalaryAdvanceRequestSummary>> = _salaryAdvanceRequests.asStateFlow()

    private val _salaryAdvanceRequestsLoading = MutableStateFlow(false)
    val salaryAdvanceRequestsLoading: StateFlow<Boolean> = _salaryAdvanceRequestsLoading.asStateFlow()

    private val _salaryAdvanceRequestsLoadingMore = MutableStateFlow(false)
    val salaryAdvanceRequestsLoadingMore: StateFlow<Boolean> = _salaryAdvanceRequestsLoadingMore.asStateFlow()

    private val _salaryAdvanceRequestsError = MutableStateFlow<String?>(null)
    val salaryAdvanceRequestsError: StateFlow<String?> = _salaryAdvanceRequestsError.asStateFlow()

    private val _salaryAdvanceRequestsHasMore = MutableStateFlow(false)
    val salaryAdvanceRequestsHasMore: StateFlow<Boolean> = _salaryAdvanceRequestsHasMore.asStateFlow()

    private val _salaryAdvanceRequestsNextCursor = MutableStateFlow<String?>(null)

    private val _salaryAdvancePmBadgeCount = MutableStateFlow<Int?>(null)
    val salaryAdvancePmBadgeCount: StateFlow<Int?> = _salaryAdvancePmBadgeCount.asStateFlow()

    private val _salaryAdvanceAccountantBadgeCount = MutableStateFlow<Int?>(null)
    val salaryAdvanceAccountantBadgeCount: StateFlow<Int?> = _salaryAdvanceAccountantBadgeCount.asStateFlow()

    private val _salaryAdvanceSupervisoryBadgeCount = MutableStateFlow<Int?>(null)
    val salaryAdvanceSupervisoryBadgeCount: StateFlow<Int?> = _salaryAdvanceSupervisoryBadgeCount.asStateFlow()

    private val _salaryAdvanceActiveQueue = MutableStateFlow("PM")
    val salaryAdvanceActiveQueue: StateFlow<String> = _salaryAdvanceActiveQueue.asStateFlow()

    private val _salaryAdvanceEvidenceReviewSubmitting = MutableStateFlow(false)
    val salaryAdvanceEvidenceReviewSubmitting: StateFlow<Boolean> = _salaryAdvanceEvidenceReviewSubmitting.asStateFlow()

    private var salaryAdvanceEvidenceReviewIdempotencyKey: String =
        SalaryAdvanceContract.newIdempotencyKey("sa-ev-rev")

    private val assetAcknowledgeIdempotencyKeys = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val _salaryAdvanceListProjectFilter = MutableStateFlow("ALL")
    val salaryAdvanceListProjectFilter: StateFlow<String> = _salaryAdvanceListProjectFilter.asStateFlow()

    private val _salaryAdvanceListStateFilter = MutableStateFlow("ALL")
    val salaryAdvanceListStateFilter: StateFlow<String> = _salaryAdvanceListStateFilter.asStateFlow()

    private val _salaryAdvanceListEvidenceFilter = MutableStateFlow("ALL")
    val salaryAdvanceListEvidenceFilter: StateFlow<String> = _salaryAdvanceListEvidenceFilter.asStateFlow()

    private val _salaryAdvanceListCreatorFilter = MutableStateFlow("ALL")
    val salaryAdvanceListCreatorFilter: StateFlow<String> = _salaryAdvanceListCreatorFilter.asStateFlow()

    private val _salaryAdvanceListSearch = MutableStateFlow("")
    val salaryAdvanceListSearch: StateFlow<String> = _salaryAdvanceListSearch.asStateFlow()

    private val _adminDeleteEpisodeBusy = MutableStateFlow(false)
    val adminDeleteEpisodeBusy: StateFlow<Boolean> = _adminDeleteEpisodeBusy.asStateFlow()

    private val _adminDeleteEpisodeError = MutableStateFlow<String?>(null)
    val adminDeleteEpisodeError: StateFlow<String?> = _adminDeleteEpisodeError.asStateFlow()

    private val _myAssetsSheetOpen = MutableStateFlow(false)
    val myAssetsSheetOpen: StateFlow<Boolean> = _myAssetsSheetOpen.asStateFlow()

    private val _myAssetsActiveTab = MutableStateFlow("ACTIVE") // "ACTIVE" | "HISTORY" | "NOTIFICATIONS"
    val myAssetsActiveTab: StateFlow<String> = _myAssetsActiveTab.asStateFlow()

    private val _myAssetHoldings = MutableStateFlow<PersonAssetHoldingsPayload?>(null)
    val myAssetHoldings: StateFlow<PersonAssetHoldingsPayload?> = _myAssetHoldings.asStateFlow()

    private val _myAssetsLoading = MutableStateFlow(false)
    val myAssetsLoading: StateFlow<Boolean> = _myAssetsLoading.asStateFlow()

    private val _myAssetsError = MutableStateFlow<String?>(null)
    val myAssetsError: StateFlow<String?> = _myAssetsError.asStateFlow()

    private val _myAssetsAcknowledgingHoldingId = MutableStateFlow<String?>(null)
    val myAssetsAcknowledgingHoldingId: StateFlow<String?> = _myAssetsAcknowledgingHoldingId.asStateFlow()

    private val _assetNotifications = MutableStateFlow<List<AssetNotificationItem>>(emptyList())
    val assetNotifications: StateFlow<List<AssetNotificationItem>> = _assetNotifications.asStateFlow()

    private val _assetNotificationUnreadCount = MutableStateFlow(0)
    val assetNotificationUnreadCount: StateFlow<Int> = _assetNotificationUnreadCount.asStateFlow()

    private var myAssetsFetchJob: Job? = null
    private var myAssetsFetchToken: Long = 0L
    private var assetNotificationsJob: Job? = null
    private var assetNotificationsToken: Long = 0L

    private val _salaryAdvanceSelectedRequestId = MutableStateFlow<String?>(null)
    val salaryAdvanceSelectedRequestId: StateFlow<String?> = _salaryAdvanceSelectedRequestId.asStateFlow()

    private val _salaryAdvanceActiveDetail = MutableStateFlow<SalaryAdvanceRequestDetail?>(null)
    val salaryAdvanceActiveDetail: StateFlow<SalaryAdvanceRequestDetail?> = _salaryAdvanceActiveDetail.asStateFlow()

    private val _salaryAdvanceDetailLoading = MutableStateFlow(false)
    val salaryAdvanceDetailLoading: StateFlow<Boolean> = _salaryAdvanceDetailLoading.asStateFlow()

    private val _salaryAdvanceDetailError = MutableStateFlow<String?>(null)
    val salaryAdvanceDetailError: StateFlow<String?> = _salaryAdvanceDetailError.asStateFlow()

    // Partner Portal States (Vendor / Collaborator)
    private val _partnerProfile = MutableStateFlow<PartnerProfile?>(null)
    val partnerProfile: StateFlow<PartnerProfile?> = _partnerProfile.asStateFlow()

    private val _partnerProfileLoading = MutableStateFlow(false)
    val partnerProfileLoading: StateFlow<Boolean> = _partnerProfileLoading.asStateFlow()

    private val _partnerProfileSaving = MutableStateFlow(false)
    val partnerProfileSaving: StateFlow<Boolean> = _partnerProfileSaving.asStateFlow()

    private val _partnerProfileError = MutableStateFlow<String?>(null)
    val partnerProfileError: StateFlow<String?> = _partnerProfileError.asStateFlow()

    private val _partnerProfileSavedMessage = MutableStateFlow<String?>(null)
    val partnerProfileSavedMessage: StateFlow<String?> = _partnerProfileSavedMessage.asStateFlow()

    private val _partnerChangePasswordBusy = MutableStateFlow(false)
    val partnerChangePasswordBusy: StateFlow<Boolean> = _partnerChangePasswordBusy.asStateFlow()

    private val _partnerChangePasswordError = MutableStateFlow<String?>(null)
    val partnerChangePasswordError: StateFlow<String?> = _partnerChangePasswordError.asStateFlow()

    private val _partnerChangePasswordSuccess = MutableStateFlow<String?>(null)
    val partnerChangePasswordSuccess: StateFlow<String?> = _partnerChangePasswordSuccess.asStateFlow()

    private val _partnerRecruitmentSummary = MutableStateFlow<PartnerRecruitmentSummary?>(null)
    val partnerRecruitmentSummary: StateFlow<PartnerRecruitmentSummary?> = _partnerRecruitmentSummary.asStateFlow()

    private val _partnerRecruitmentLoading = MutableStateFlow(false)
    val partnerRecruitmentLoading: StateFlow<Boolean> = _partnerRecruitmentLoading.asStateFlow()

    private val _partnerRecruitmentError = MutableStateFlow<String?>(null)
    val partnerRecruitmentError: StateFlow<String?> = _partnerRecruitmentError.asStateFlow()

    private val _partnerWorkersPage = MutableStateFlow<PartnerWorkersPage?>(null)
    val partnerWorkersPage: StateFlow<PartnerWorkersPage?> = _partnerWorkersPage.asStateFlow()

    private val _partnerWorkersLoading = MutableStateFlow(false)
    val partnerWorkersLoading: StateFlow<Boolean> = _partnerWorkersLoading.asStateFlow()

    private val _partnerWorkersError = MutableStateFlow<String?>(null)
    val partnerWorkersError: StateFlow<String?> = _partnerWorkersError.asStateFlow()

    // Partner Vendor Finance States (in-memory only; never persisted to Room/DataStore/file or logged)
    private val _partnerFinanceOverview = MutableStateFlow<PartnerFinanceOverview?>(null)
    val partnerFinanceOverview: StateFlow<PartnerFinanceOverview?> = _partnerFinanceOverview.asStateFlow()

    private val _partnerFinanceOverviewLoading = MutableStateFlow(false)
    val partnerFinanceOverviewLoading: StateFlow<Boolean> = _partnerFinanceOverviewLoading.asStateFlow()

    private val _partnerFinanceOverviewError = MutableStateFlow<PartnerFinanceError?>(null)
    val partnerFinanceOverviewError: StateFlow<PartnerFinanceError?> = _partnerFinanceOverviewError.asStateFlow()

    private val _partnerFinanceAvailableProjects = MutableStateFlow<List<PartnerFinanceAvailableProject>>(emptyList())
    val partnerFinanceAvailableProjects: StateFlow<List<PartnerFinanceAvailableProject>> = _partnerFinanceAvailableProjects.asStateFlow()

    private val _partnerFinanceTransactions = MutableStateFlow<PartnerFinanceTransactionsPage?>(null)
    val partnerFinanceTransactions: StateFlow<PartnerFinanceTransactionsPage?> = _partnerFinanceTransactions.asStateFlow()

    private val _partnerFinanceTransactionsLoading = MutableStateFlow(false)
    val partnerFinanceTransactionsLoading: StateFlow<Boolean> = _partnerFinanceTransactionsLoading.asStateFlow()

    private val _partnerFinanceTransactionsError = MutableStateFlow<PartnerFinanceError?>(null)
    val partnerFinanceTransactionsError: StateFlow<PartnerFinanceError?> = _partnerFinanceTransactionsError.asStateFlow()

    private val _partnerFinanceMonthly = MutableStateFlow<PartnerFinanceMonthlyReport?>(null)
    val partnerFinanceMonthly: StateFlow<PartnerFinanceMonthlyReport?> = _partnerFinanceMonthly.asStateFlow()

    private val _partnerFinanceMonthlyLoading = MutableStateFlow(false)
    val partnerFinanceMonthlyLoading: StateFlow<Boolean> = _partnerFinanceMonthlyLoading.asStateFlow()

    private val _partnerFinanceMonthlyError = MutableStateFlow<PartnerFinanceError?>(null)
    val partnerFinanceMonthlyError: StateFlow<PartnerFinanceError?> = _partnerFinanceMonthlyError.asStateFlow()

    private var partnerProfileJob: Job? = null
    private var partnerProfileToken: Long = 0L
    private var partnerRecruitmentJob: Job? = null
    private var partnerRecruitmentToken: Long = 0L
    private var partnerWorkersJob: Job? = null
    private var partnerWorkersToken: Long = 0L
    private var partnerFinanceOverviewJob: Job? = null
    private var partnerFinanceOverviewToken: Long = 0L
    private var partnerFinanceTransactionsJob: Job? = null
    private var partnerFinanceTransactionsToken: Long = 0L
    private var partnerFinanceMonthlyJob: Job? = null
    private var partnerFinanceMonthlyToken: Long = 0L

    private fun AppActor.isVendorPartner(): Boolean =
        isVendor || partnerAccount?.partnerKind?.trim().equals("VENDOR", ignoreCase = true)

    private val _salaryAdvanceConflictBanner = MutableStateFlow<String?>(null)
    val salaryAdvanceConflictBanner: StateFlow<String?> = _salaryAdvanceConflictBanner.asStateFlow()

    private val _salaryAdvanceSelectedEvidenceVersion = MutableStateFlow<Int?>(null)
    val salaryAdvanceSelectedEvidenceVersion: StateFlow<Int?> = _salaryAdvanceSelectedEvidenceVersion.asStateFlow()

    private val _salaryAdvanceMessageDraft = MutableStateFlow("")
    val salaryAdvanceMessageDraft: StateFlow<String> = _salaryAdvanceMessageDraft.asStateFlow()

    private val _salaryAdvanceMessageSubmitting = MutableStateFlow(false)
    val salaryAdvanceMessageSubmitting: StateFlow<Boolean> = _salaryAdvanceMessageSubmitting.asStateFlow()

    private val _salaryAdvanceActionNoteDraft = MutableStateFlow("")
    val salaryAdvanceActionNoteDraft: StateFlow<String> = _salaryAdvanceActionNoteDraft.asStateFlow()

    private val _salaryAdvanceActionSubmitting = MutableStateFlow(false)
    val salaryAdvanceActionSubmitting: StateFlow<Boolean> = _salaryAdvanceActionSubmitting.asStateFlow()

    private val _salaryAdvanceEvidenceCaptionDraft = MutableStateFlow("")
    val salaryAdvanceEvidenceCaptionDraft: StateFlow<String> = _salaryAdvanceEvidenceCaptionDraft.asStateFlow()

    private val _salaryAdvanceEvidenceUploading = MutableStateFlow(false)
    val salaryAdvanceEvidenceUploading: StateFlow<Boolean> = _salaryAdvanceEvidenceUploading.asStateFlow()

    private val _salaryAdvanceEvidenceUploadProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val salaryAdvanceEvidenceUploadProgress: StateFlow<Pair<Int, Int>?> = _salaryAdvanceEvidenceUploadProgress.asStateFlow()

    private val _salaryAdvanceEvidenceError = MutableStateFlow<String?>(null)
    val salaryAdvanceEvidenceError: StateFlow<String?> = _salaryAdvanceEvidenceError.asStateFlow()

    private val _salaryAdvanceHistoryTargetRequestId = MutableStateFlow<String?>(null)
    val salaryAdvanceHistoryTargetRequestId: StateFlow<String?> = _salaryAdvanceHistoryTargetRequestId.asStateFlow()

    private val _salaryAdvanceSelectedProjectId = MutableStateFlow("")
    val salaryAdvanceSelectedProjectId: StateFlow<String> = _salaryAdvanceSelectedProjectId.asStateFlow()

    private val _salaryAdvanceWorkerSearch = MutableStateFlow("")
    val salaryAdvanceWorkerSearch: StateFlow<String> = _salaryAdvanceWorkerSearch.asStateFlow()

    private val _salaryAdvanceWorkers = MutableStateFlow<List<SalaryAdvanceWorkerOption>>(emptyList())
    val salaryAdvanceWorkers: StateFlow<List<SalaryAdvanceWorkerOption>> = _salaryAdvanceWorkers.asStateFlow()

    private val _salaryAdvanceWorkersLoading = MutableStateFlow(false)
    val salaryAdvanceWorkersLoading: StateFlow<Boolean> = _salaryAdvanceWorkersLoading.asStateFlow()

    private val _salaryAdvanceWorkersLoadingMore = MutableStateFlow(false)
    val salaryAdvanceWorkersLoadingMore: StateFlow<Boolean> = _salaryAdvanceWorkersLoadingMore.asStateFlow()

    private val _salaryAdvanceWorkersError = MutableStateFlow<String?>(null)
    val salaryAdvanceWorkersError: StateFlow<String?> = _salaryAdvanceWorkersError.asStateFlow()

    private val _salaryAdvanceWorkersHasMore = MutableStateFlow(false)
    val salaryAdvanceWorkersHasMore: StateFlow<Boolean> = _salaryAdvanceWorkersHasMore.asStateFlow()

    private val _salaryAdvanceWorkersNextCursor = MutableStateFlow<String?>(null)

    private val _salaryAdvanceSelectedWorkerId = MutableStateFlow("")
    val salaryAdvanceSelectedWorkerId: StateFlow<String> = _salaryAdvanceSelectedWorkerId.asStateFlow()

    private val _salaryAdvancePaymentMethod = MutableStateFlow("")
    val salaryAdvancePaymentMethod: StateFlow<String> = _salaryAdvancePaymentMethod.asStateFlow()

    private val _salaryAdvanceAmountRaw = MutableStateFlow("")
    val salaryAdvanceAmountRaw: StateFlow<String> = _salaryAdvanceAmountRaw.asStateFlow()

    private val _salaryAdvanceInitialContent = MutableStateFlow("")
    val salaryAdvanceInitialContent: StateFlow<String> = _salaryAdvanceInitialContent.asStateFlow()

    private val _salaryAdvanceCreateSubmitting = MutableStateFlow(false)
    val salaryAdvanceCreateSubmitting: StateFlow<Boolean> = _salaryAdvanceCreateSubmitting.asStateFlow()

    private val _salaryAdvanceCreateError = MutableStateFlow<String?>(null)
    val salaryAdvanceCreateError: StateFlow<String?> = _salaryAdvanceCreateError.asStateFlow()

    private val _salaryAdvanceHistoryOpen = MutableStateFlow(false)
    val salaryAdvanceHistoryOpen: StateFlow<Boolean> = _salaryAdvanceHistoryOpen.asStateFlow()

    private val _salaryAdvanceHistoryPeriodMode = MutableStateFlow("THIS_MONTH")
    val salaryAdvanceHistoryPeriodMode: StateFlow<String> = _salaryAdvanceHistoryPeriodMode.asStateFlow()

    private val _salaryAdvanceHistoryMonth = MutableStateFlow("")
    val salaryAdvanceHistoryMonth: StateFlow<String> = _salaryAdvanceHistoryMonth.asStateFlow()

    private val _salaryAdvanceHistoryFromDate = MutableStateFlow("")
    val salaryAdvanceHistoryFromDate: StateFlow<String> = _salaryAdvanceHistoryFromDate.asStateFlow()

    private val _salaryAdvanceHistoryToDate = MutableStateFlow("")
    val salaryAdvanceHistoryToDate: StateFlow<String> = _salaryAdvanceHistoryToDate.asStateFlow()

    private val _salaryAdvanceHistoryLoading = MutableStateFlow(false)
    val salaryAdvanceHistoryLoading: StateFlow<Boolean> = _salaryAdvanceHistoryLoading.asStateFlow()

    private val _salaryAdvanceHistoryLoadingMore = MutableStateFlow(false)
    val salaryAdvanceHistoryLoadingMore: StateFlow<Boolean> = _salaryAdvanceHistoryLoadingMore.asStateFlow()

    private val _salaryAdvanceHistoryError = MutableStateFlow<String?>(null)
    val salaryAdvanceHistoryError: StateFlow<String?> = _salaryAdvanceHistoryError.asStateFlow()

    private val _salaryAdvanceHistoryResponse = MutableStateFlow<SalaryAdvanceWorkerHistoryResponse?>(null)
    val salaryAdvanceHistoryResponse: StateFlow<SalaryAdvanceWorkerHistoryResponse?> = _salaryAdvanceHistoryResponse.asStateFlow()

    private val _salaryAdvanceHistoryItems = MutableStateFlow<List<SalaryAdvanceWorkerHistoryItem>>(emptyList())
    val salaryAdvanceHistoryItems: StateFlow<List<SalaryAdvanceWorkerHistoryItem>> = _salaryAdvanceHistoryItems.asStateFlow()

    private val _salaryAdvanceHistoryHasMore = MutableStateFlow(false)
    val salaryAdvanceHistoryHasMore: StateFlow<Boolean> = _salaryAdvanceHistoryHasMore.asStateFlow()

    private val _salaryAdvanceHistoryNextCursor = MutableStateFlow<String?>(null)

    private val _salaryAdvanceQuickBankCatalog = MutableStateFlow<List<CatalogBankOption>>(emptyList())
    val salaryAdvanceQuickBankCatalog: StateFlow<List<CatalogBankOption>> = _salaryAdvanceQuickBankCatalog.asStateFlow()

    private val _salaryAdvanceQuickBankCatalogLoading = MutableStateFlow(false)
    val salaryAdvanceQuickBankCatalogLoading: StateFlow<Boolean> = _salaryAdvanceQuickBankCatalogLoading.asStateFlow()

    private val _salaryAdvanceQuickBankSaving = MutableStateFlow(false)
    val salaryAdvanceQuickBankSaving: StateFlow<Boolean> = _salaryAdvanceQuickBankSaving.asStateFlow()

    private val _salaryAdvanceQuickBankError = MutableStateFlow<String?>(null)
    val salaryAdvanceQuickBankError: StateFlow<String?> = _salaryAdvanceQuickBankError.asStateFlow()

    private val _salaryAdvanceQuickQrUploading = MutableStateFlow(false)
    val salaryAdvanceQuickQrUploading: StateFlow<Boolean> = _salaryAdvanceQuickQrUploading.asStateFlow()

    private val _salaryAdvanceQuickQrError = MutableStateFlow<String?>(null)
    val salaryAdvanceQuickQrError: StateFlow<String?> = _salaryAdvanceQuickQrError.asStateFlow()

    private val _salaryAdvanceQuickBankSuccess = MutableStateFlow<String?>(null)
    val salaryAdvanceQuickBankSuccess: StateFlow<String?> = _salaryAdvanceQuickBankSuccess.asStateFlow()

    private val _salaryAdvanceQuickPortraitUploading = MutableStateFlow(false)
    val salaryAdvanceQuickPortraitUploading: StateFlow<Boolean> = _salaryAdvanceQuickPortraitUploading.asStateFlow()

    private val _salaryAdvanceQuickPortraitError = MutableStateFlow<String?>(null)
    val salaryAdvanceQuickPortraitError: StateFlow<String?> = _salaryAdvanceQuickPortraitError.asStateFlow()

    private val _salaryAdvanceDetailPortraitUploading = MutableStateFlow(false)
    val salaryAdvanceDetailPortraitUploading: StateFlow<Boolean> = _salaryAdvanceDetailPortraitUploading.asStateFlow()

    private val _salaryAdvanceDetailPortraitError = MutableStateFlow<String?>(null)
    val salaryAdvanceDetailPortraitError: StateFlow<String?> = _salaryAdvanceDetailPortraitError.asStateFlow()

    private val _salaryAdvanceListCompletionFilter = MutableStateFlow(SalaryAdvanceCompletionFilter.PENDING)
    val salaryAdvanceListCompletionFilter: StateFlow<SalaryAdvanceCompletionFilter> = _salaryAdvanceListCompletionFilter.asStateFlow()

    private val _recruitmentPosts = MutableStateFlow<List<RecruitmentPostItem>>(emptyList())
    val recruitmentPosts: StateFlow<List<RecruitmentPostItem>> = _recruitmentPosts.asStateFlow()

    private val _recruitmentTotalCount = MutableStateFlow<Int?>(null)
    val recruitmentTotalCount: StateFlow<Int?> = _recruitmentTotalCount.asStateFlow()

    private val _recruitmentIndustrialParks = MutableStateFlow<List<RecruitmentPostIndustrialParkSummary>>(emptyList())
    val recruitmentIndustrialParks: StateFlow<List<RecruitmentPostIndustrialParkSummary>> = _recruitmentIndustrialParks.asStateFlow()

    private val _recruitmentLaborTypes = MutableStateFlow<List<RecruitmentPostLaborTypeSummary>>(emptyList())
    val recruitmentLaborTypes: StateFlow<List<RecruitmentPostLaborTypeSummary>> = _recruitmentLaborTypes.asStateFlow()

    private val _recruitmentPostsLoading = MutableStateFlow(false)
    val recruitmentPostsLoading: StateFlow<Boolean> = _recruitmentPostsLoading.asStateFlow()

    private val _recruitmentPostsLoadingMore = MutableStateFlow(false)
    val recruitmentPostsLoadingMore: StateFlow<Boolean> = _recruitmentPostsLoadingMore.asStateFlow()

    private val _recruitmentPostsError = MutableStateFlow<String?>(null)
    val recruitmentPostsError: StateFlow<String?> = _recruitmentPostsError.asStateFlow()

    private val _recruitmentPostsErrorCode = MutableStateFlow<String?>(null)
    val recruitmentPostsErrorCode: StateFlow<String?> = _recruitmentPostsErrorCode.asStateFlow()

    private val _recruitmentPostsHasMore = MutableStateFlow(false)
    val recruitmentPostsHasMore: StateFlow<Boolean> = _recruitmentPostsHasMore.asStateFlow()

    private val _recruitmentPostsNextCursor = MutableStateFlow<String?>(null)
    val recruitmentPostsNextCursor: StateFlow<String?> = _recruitmentPostsNextCursor.asStateFlow()

    private val _recruitmentPostsSnapshotToken = MutableStateFlow<String?>(null)
    val recruitmentPostsSnapshotToken: StateFlow<String?> = _recruitmentPostsSnapshotToken.asStateFlow()

    private val _recruitmentPostsAccessDenied = MutableStateFlow(false)
    val recruitmentPostsAccessDenied: StateFlow<Boolean> = _recruitmentPostsAccessDenied.asStateFlow()

    private val _recruitmentPostsFeatureUnavailable = MutableStateFlow(false)
    val recruitmentPostsFeatureUnavailable: StateFlow<Boolean> = _recruitmentPostsFeatureUnavailable.asStateFlow()

    private val _selectedRecruitmentPostDetail = MutableStateFlow<RecruitmentPostItem?>(null)
    val selectedRecruitmentPostDetail: StateFlow<RecruitmentPostItem?> = _selectedRecruitmentPostDetail.asStateFlow()

    private val _recruitmentPostDetailLoading = MutableStateFlow(false)
    val recruitmentPostDetailLoading: StateFlow<Boolean> = _recruitmentPostDetailLoading.asStateFlow()

    private val _recruitmentPostDetailError = MutableStateFlow<String?>(null)
    val recruitmentPostDetailError: StateFlow<String?> = _recruitmentPostDetailError.asStateFlow()

    private val _recruitmentPostDetailBriefId = MutableStateFlow<String?>(null)
    val recruitmentPostDetailBriefId: StateFlow<String?> = _recruitmentPostDetailBriefId.asStateFlow()

    private val _selectedRecruitmentIndustrialParkId = MutableStateFlow<String?>(null)
    val selectedRecruitmentIndustrialParkId: StateFlow<String?> = _selectedRecruitmentIndustrialParkId.asStateFlow()

    private val _selectedRecruitmentLaborTypeKey = MutableStateFlow<String?>(null)
    val selectedRecruitmentLaborTypeKey: StateFlow<String?> = _selectedRecruitmentLaborTypeKey.asStateFlow()

    private val _recruitmentPostsActiveTab = MutableStateFlow("published")
    val recruitmentPostsActiveTab: StateFlow<String> = _recruitmentPostsActiveTab.asStateFlow()

    private val _recruitmentPostContext = MutableStateFlow<RecruitmentPostContext?>(null)
    val recruitmentPostContext: StateFlow<RecruitmentPostContext?> = _recruitmentPostContext.asStateFlow()

    private val _recruitmentPostContextLoading = MutableStateFlow(false)
    val recruitmentPostContextLoading: StateFlow<Boolean> = _recruitmentPostContextLoading.asStateFlow()

    private val _recruitmentPostContextError = MutableStateFlow<String?>(null)
    val recruitmentPostContextError: StateFlow<String?> = _recruitmentPostContextError.asStateFlow()

    private val _myRecruitmentPosts = MutableStateFlow<List<RecruitmentPostItem>>(emptyList())
    val myRecruitmentPosts: StateFlow<List<RecruitmentPostItem>> = _myRecruitmentPosts.asStateFlow()

    private val _myRecruitmentPostsLoading = MutableStateFlow(false)
    val myRecruitmentPostsLoading: StateFlow<Boolean> = _myRecruitmentPostsLoading.asStateFlow()

    private val _myRecruitmentPostsLoadingMore = MutableStateFlow(false)
    val myRecruitmentPostsLoadingMore: StateFlow<Boolean> = _myRecruitmentPostsLoadingMore.asStateFlow()

    private val _myRecruitmentPostsError = MutableStateFlow<String?>(null)
    val myRecruitmentPostsError: StateFlow<String?> = _myRecruitmentPostsError.asStateFlow()

    private val _myRecruitmentPostsHasMore = MutableStateFlow(false)
    val myRecruitmentPostsHasMore: StateFlow<Boolean> = _myRecruitmentPostsHasMore.asStateFlow()

    private val _myRecruitmentPostsNextCursor = MutableStateFlow<String?>(null)
    private val _myRecruitmentPostsSnapshotToken = MutableStateFlow<String?>(null)

    private val _recruitmentPostMutationBusy = MutableStateFlow(false)
    val recruitmentPostMutationBusy: StateFlow<Boolean> = _recruitmentPostMutationBusy.asStateFlow()

    private val _recruitmentPostMutationError = MutableStateFlow<String?>(null)
    val recruitmentPostMutationError: StateFlow<String?> = _recruitmentPostMutationError.asStateFlow()

    private val _recruitmentPostStaleReloadedItem = MutableStateFlow<RecruitmentPostItem?>(null)
    val recruitmentPostStaleReloadedItem: StateFlow<RecruitmentPostItem?> = _recruitmentPostStaleReloadedItem.asStateFlow()

    private var recruitmentPostsFetchJob: Job? = null
    private var recruitmentPostsFetchToken: Long = 0L
    private var myRecruitmentPostsFetchJob: Job? = null
    private var myRecruitmentPostsFetchToken: Long = 0L
    private var recruitmentPostContextFetchJob: Job? = null
    private var recruitmentPostContextFetchToken: Long = 0L
    private var recruitmentPostDetailFetchJob: Job? = null
    private var recruitmentPostDetailFetchToken: Long = 0L
    private var pendingRecruitmentWriteKey: Pair<String, String>? = null
    private var pendingRecruitmentWithdrawKey: Pair<String, String>? = null

    // HRPartner Bulletins (Remote API when BULLETIN_REMOTE_API_ENABLED == true)
    private val _bulletins = MutableStateFlow<List<HrpBulletinItem>>(emptyList())
    val bulletins: StateFlow<List<HrpBulletinItem>> = _bulletins.asStateFlow()

    private val _bulletinUnreadCount = MutableStateFlow(0)
    val bulletinUnreadCount: StateFlow<Int> = _bulletinUnreadCount.asStateFlow()

    private val _bulletinsLoading = MutableStateFlow(false)
    val bulletinsLoading: StateFlow<Boolean> = _bulletinsLoading.asStateFlow()

    private val _bulletinsLoadingMore = MutableStateFlow(false)
    val bulletinsLoadingMore: StateFlow<Boolean> = _bulletinsLoadingMore.asStateFlow()

    private val _bulletinsError = MutableStateFlow<String?>(null)
    val bulletinsError: StateFlow<String?> = _bulletinsError.asStateFlow()

    private val _bulletinHasMore = MutableStateFlow(false)
    val bulletinHasMore: StateFlow<Boolean> = _bulletinHasMore.asStateFlow()

    private val _bulletinNextCursor = MutableStateFlow<String?>(null)
    val bulletinNextCursor: StateFlow<String?> = _bulletinNextCursor.asStateFlow()

    private val _selectedBulletinCategory = MutableStateFlow(HrpBulletinCategory.ALL)
    val selectedBulletinCategory: StateFlow<HrpBulletinCategory> = _selectedBulletinCategory.asStateFlow()

    private val _selectedBulletinDetail = MutableStateFlow<HrpBulletinItem?>(null)
    val selectedBulletinDetail: StateFlow<HrpBulletinItem?> = _selectedBulletinDetail.asStateFlow()

    private val _bulletinDetailLoading = MutableStateFlow(false)
    val bulletinDetailLoading: StateFlow<Boolean> = _bulletinDetailLoading.asStateFlow()

    private val _bulletinDetailError = MutableStateFlow<String?>(null)
    val bulletinDetailError: StateFlow<String?> = _bulletinDetailError.asStateFlow()

    private val _bulletinMarkingAllRead = MutableStateFlow(false)
    val bulletinMarkingAllRead: StateFlow<Boolean> = _bulletinMarkingAllRead.asStateFlow()

    private var bulletinsFetchJob: Job? = null
    private var bulletinsFetchToken: Long = 0L
    private var bulletinDetailFetchJob: Job? = null
    private var bulletinDetailFetchToken: Long = 0L

    private var salaryAdvanceWorkersFetchJob: Job? = null
    private var salaryAdvanceWorkersFetchToken: Long = 0L
    private var salaryAdvanceRequestsFetchJob: Job? = null
    private var salaryAdvanceRequestsFetchToken: Long = 0L
    private var salaryAdvanceDetailFetchJob: Job? = null
    private var salaryAdvanceDetailFetchToken: Long = 0L
    private var salaryAdvanceHistoryFetchJob: Job? = null
    private var salaryAdvanceHistoryFetchToken: Long = 0L
    private var workforceDeepJob: Job? = null
    private var scopedOverviewJob: Job? = null
    private var teamReportJob: Job? = null
    private var duplicateCccdJob: Job? = null
    private var bootstrapJob: Job? = null
    private var logoutJob: Job? = null
    private var openEntryDetailToken: Long = 0L
    private var openEntryDetailExpectedEntryId: String? = null
    private var openEntryDetailJob: Job? = null
    private var openProposeChangeToken: Long = 0L
    private var openProposeChangeExpectedEntryId: String? = null
    private var openProposeChangeJob: Job? = null
    private var openDirectEditToken: Long = 0L
    private var openDirectEditExpectedEntryId: String? = null
    private var openDirectEditJob: Job? = null
    private var sessionGeneration: Long = 0L
    private var lastBoundActorId: String? = null
    private var lastBoundActorFromRepo: Boolean = false
    private val inFlightSessionJobs = mutableMapOf<String, Job>()
    private var lastWorkerFetchSignature: String? = null
    private var salaryAdvanceCreateIdempotencyKey: String = SalaryAdvanceContract.newIdempotencyKey("sa-create")
    private var salaryAdvanceLastSubmittedFingerprint: String? = null
    private var salaryAdvanceMessageIdempotencyKey: String = SalaryAdvanceContract.newIdempotencyKey("sa-msg")
    private var salaryAdvanceActionIdempotencyKey: String = SalaryAdvanceContract.newIdempotencyKey("sa-act")
    private var salaryAdvanceEvidenceReserveKey: String = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
    private var salaryAdvanceEvidenceFinalizeKey: String = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")

    private data class MutationSessionGuard(
        val generation: Long,
        val appUserId: String?
    )

    private fun resolveSessionActor(actorOverride: AppActor? = null): AppActor? {
        return actorOverride ?: currentActor.value
    }

    private fun bindActorGeneration(actor: AppActor): Long {
        val cleanId = actor.appUserId.trim()
        val prevId = lastBoundActorId?.trim()
        if (prevId != null && !prevId.equals(cleanId, ignoreCase = true)) {
            ++sessionGeneration
            cancelAllInFlightSessionJobs()
            clearDashboardInMemoryCaches()
            resetPartnerPortalState()
        }
        lastBoundActorId = cleanId
        if (currentActor.value?.appUserId?.equals(cleanId, ignoreCase = true) == true) {
            lastBoundActorFromRepo = true
        }
        return sessionGeneration
    }

    private fun isSessionValid(expectedGen: Long, expectedAppUserId: String): Boolean {
        if (sessionGeneration != expectedGen) return false
        val repoActor = currentActor.value
        if (repoActor != null) {
            return repoActor.appUserId.equals(expectedAppUserId, ignoreCase = true)
        }
        if (lastBoundActorFromRepo) return false
        return lastBoundActorId?.equals(expectedAppUserId, ignoreCase = true) == true
    }

    private fun captureMutationSessionGuard(): MutationSessionGuard {
        val actor = currentActor.value
        val gen = if (actor != null) bindActorGeneration(actor) else sessionGeneration
        return MutationSessionGuard(generation = gen, appUserId = actor?.appUserId)
    }

    private fun isMutationSessionStillValid(guard: MutationSessionGuard): Boolean {
        if (sessionGeneration != guard.generation) return false
        val expectedUserId = guard.appUserId
        if (expectedUserId != null) {
            return isSessionValid(guard.generation, expectedUserId)
        }
        return currentActor.value == null
    }

    private fun cancelAllInFlightSessionJobs() {
        val jobs = inFlightSessionJobs.values.toList()
        inFlightSessionJobs.clear()
        jobs.forEach { it.cancel() }
        lastWorkerFetchSignature = null
        ++partnerFinanceOverviewToken
        partnerFinanceOverviewJob?.cancel()
        partnerFinanceOverviewJob = null
        _partnerFinanceOverviewLoading.value = false
        ++partnerFinanceTransactionsToken
        partnerFinanceTransactionsJob?.cancel()
        partnerFinanceTransactionsJob = null
        _partnerFinanceTransactionsLoading.value = false
        ++partnerFinanceMonthlyToken
        partnerFinanceMonthlyJob?.cancel()
        partnerFinanceMonthlyJob = null
        _partnerFinanceMonthlyLoading.value = false
    }

    private fun launchDeduplicatedSessionJob(
        key: String,
        actorOverride: AppActor? = null,
        force: Boolean = false,
        block: suspend (actor: AppActor, gen: Long) -> Unit
    ): Job? {
        val actor = resolveSessionActor(actorOverride) ?: return null
        val userKey = actor.appUserId.trim().lowercase(Locale.ROOT)
        if (userKey.isEmpty()) return null
        val gen = bindActorGeneration(actor)
        val compositeKey = "g$gen:$userKey:$key"
        val existing = inFlightSessionJobs[compositeKey]
        if (existing != null && existing.isActive) {
            if (!force) return existing
            existing.cancel()
            inFlightSessionJobs.remove(compositeKey)
        }
        if (key.contains(':')) {
            val familyPrefix = "g$gen:$userKey:${key.substringBefore(':')}:"
            inFlightSessionJobs.entries
                .filter { it.key.startsWith(familyPrefix) && it.key != compositeKey }
                .toList()
                .forEach { (oldKey, oldJob) ->
                    oldJob.cancel()
                    inFlightSessionJobs.remove(oldKey)
                }
        }
        val launched = viewModelScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                if (isSessionValid(gen, actor.appUserId)) {
                    block(actor, gen)
                }
            } finally {
                val selfJob = kotlin.coroutines.coroutineContext[Job]
                if (selfJob != null && inFlightSessionJobs[compositeKey] === selfJob) {
                    inFlightSessionJobs.remove(compositeKey)
                }
            }
        }
        inFlightSessionJobs[compositeKey] = launched
        launched.start()
        return launched
    }

    init {
        observeCrmPushForegroundEvents()
        bootstrapSession()
    }

    private fun observeCrmPushForegroundEvents() {
        viewModelScope.launch {
            CrmPushRuntimeBridge.events.collect { event ->
                val actor = currentActor.value ?: return@collect
                if (actor.isPartner) return@collect
                if (event is CrmPushForegroundEvent.RefreshAssetHoldings) {
                    loadHomeSummary(fresh = true, actorOverride = actor)
                    loadAssetNotifications(actorOverride = actor)
                    if (_myAssetsSheetOpen.value) {
                        loadMyAssetsAndNotifications(actorOverride = actor)
                    }
                    return@collect
                }
                val access = _crmAccess.value
                if (access?.canOperateLeads != true || access.isPureBodViewer) return@collect
                when (event) {
                    is CrmPushForegroundEvent.RefreshAssetHoldings -> Unit
                    is CrmPushForegroundEvent.RefreshConversation -> {
                        val activeId = _crmInboxActiveConversationId.value
                        if (activeId != null && activeId == event.conversationId) {
                            CrmPushNotificationManager.cancelConversationNotification(getApplication(), activeId)
                            val hostUrl = resolveImmediateInboxHostUrl()
                            val eventTsMs = CrmInboxContract.parseServerTimestampMillisOrNull(event.sentAtIso)
                            markCrmInboxConversationReadWatermark(hostUrl, actor.appUserId, activeId, eventTsMs)
                            loadCrmInboxThread(conversationId = activeId, actorOverride = actor, silent = true)
                        }
                        if (_crmActiveHubTab.value == "inbox") {
                            loadCrmInboxConversations(actorOverride = actor, silent = true)
                        }
                    }

                    is CrmPushForegroundEvent.SyncReadConversation -> {
                        val hostUrl = resolveImmediateInboxHostUrl()
                        crmInboxReadLoadedScopeKey = null
                        syncCrmInboxReadWatermarksScope(hostUrl, actor.appUserId)
                        if (_crmInboxPage.value != null) {
                            loadCrmInboxConversations(actorOverride = actor, silent = true)
                        }
                    }

                    is CrmPushForegroundEvent.RefreshInboxList -> {
                        if (_crmActiveHubTab.value == "inbox" && _crmInboxActiveConversationId.value == null) {
                            loadCrmInboxConversations(actorOverride = actor, silent = true)
                        }
                    }
                }
            }
        }
    }

    internal fun isLogoutInProgressForTest(): Boolean = logoutJob?.isActive == true

    @androidx.annotation.VisibleForTesting
    internal fun seedLegacyPartnerActorForTest(actor: AppActor) {
        ++sessionGeneration
        resetPartnerPortalState()
        repository.seedLegacyPartnerActorForTest(actor)
    }

    internal fun cancelScopeForTest() {
        clearBanner()
        ++sessionGeneration
        cancelAllInFlightSessionJobs()
        bootstrapJob?.cancel()
        bootstrapJob = null
        workerFetchJob?.cancel()
        workerFetchJob = null
        workforceDeepJob?.cancel()
        workforceDeepJob = null
        scopedOverviewJob?.cancel()
        scopedOverviewJob = null
        teamReportJob?.cancel()
        teamReportJob = null
        duplicateCccdJob?.cancel()
        duplicateCccdJob = null
        salaryAdvanceWorkersFetchJob?.cancel()
        salaryAdvanceWorkersFetchJob = null
        salaryAdvanceRequestsFetchJob?.cancel()
        salaryAdvanceRequestsFetchJob = null
        salaryAdvanceDetailFetchJob?.cancel()
        salaryAdvanceDetailFetchJob = null
        salaryAdvanceHistoryFetchJob?.cancel()
        salaryAdvanceHistoryFetchJob = null
        ++recruitmentPostsFetchToken
        recruitmentPostsFetchJob?.cancel()
        recruitmentPostsFetchJob = null
        ++myRecruitmentPostsFetchToken
        myRecruitmentPostsFetchJob?.cancel()
        myRecruitmentPostsFetchJob = null
        ++recruitmentPostContextFetchToken
        recruitmentPostContextFetchJob?.cancel()
        recruitmentPostContextFetchJob = null
        ++recruitmentPostDetailFetchToken
        recruitmentPostDetailFetchJob?.cancel()
        recruitmentPostDetailFetchJob = null
        ++bulletinsFetchToken
        bulletinsFetchJob?.cancel()
        bulletinsFetchJob = null
        ++bulletinDetailFetchToken
        bulletinDetailFetchJob?.cancel()
        bulletinDetailFetchJob = null
        ++openEntryDetailToken
        openEntryDetailExpectedEntryId = null
        openEntryDetailJob?.cancel()
        openEntryDetailJob = null
        ++openProposeChangeToken
        openProposeChangeExpectedEntryId = null
        openProposeChangeJob?.cancel()
        openProposeChangeJob = null
        ++openDirectEditToken
        openDirectEditExpectedEntryId = null
        openDirectEditJob?.cancel()
        openDirectEditJob = null
        cancelHomeAndCrmJobs()
        viewModelScope.cancel()
        repository.closeForTest()
    }

    private fun triggerInitialDestinationLoad(
        actor: AppActor,
        destination: MainDestination,
        forceTimeAnchor: Boolean
    ) {
        when (destination) {
            MainDestination.ATTENDANCE -> {
                ensureAttendanceInitialLoaded(actor = actor, forceTimeAnchor = forceTimeAnchor)
            }
            MainDestination.DASHBOARD -> {
                loadHomeSummary(fresh = false, actorOverride = actor)
            }
            MainDestination.CRM -> {
                ensureCrmHubLoaded(actor = actor)
            }
            MainDestination.WORK_REPORTS -> {
                refreshWorkReportsData(actor)
            }
            MainDestination.WORKERS -> {
                ensureInitialWorkerTabLoaded(actor)
                loadTransferNotifications(actorOverride = actor)
                if ("managed" in actor.safeAllowedWorkerTabs || actor.hasCapability("entry_admin")) {
                    loadCrmPendingHandoffs(actorOverride = actor)
                }
                if (actor.canAttemptPmSalaryAdvanceContext()) {
                    loadSalaryAdvanceContextIfNeeded(actor = actor)
                }
            }
            MainDestination.RECRUITMENT -> {
                loadRecruitmentPosts(reset = true, actorOverride = actor)
            }
            MainDestination.NEW_ENTRY -> {
                if (actor.canAccessNewEntryScreen()) {
                    if (actor.canLoadDirectEntryCatalog()) {
                        loadCatalogIfNeeded()
                    }
                    refreshOwnSubmissionsForHistory()
                }
            }
        }
    }

    fun bootstrapSession() {
        val expectedGen = ++sessionGeneration
        cancelAllInFlightSessionJobs()
        bootstrapJob?.cancel()
        _sessionBootstrapping.value = true
        bootstrapJob = viewModelScope.launch {
            try {
                val res = repository.bootstrapSession()
                if (sessionGeneration != expectedGen) return@launch
                if (res.isSuccess) {
                    val baseActor = res.getOrThrow()
                    if (baseActor.isPartner) {
                        repository.logout()
                        resetPartnerPortalState()
                        _loginError.value = BackendHttpClient.mapHttpError(403, "AUTH_LOGIN_MODE_MISMATCH").message
                        _sessionBootstrapping.value = false
                        return@launch
                    }
                    val resolvedActor = repository.syncDirectEntrySession(baseActor)
                        ?: baseActor.copy(allowedWorkerTabs = emptyList())
                    bindActorGeneration(resolvedActor)
                    if (!isSessionValid(expectedGen, resolvedActor.appUserId)) return@launch
                    val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
                    val allowed = resolveMainNavigationDestinations(
                        actor = resolvedActor,
                        canAccessCrm = _crmAccess.value?.canAccess == true,
                        isHomeSummaryAvailable = homeSummaryUnavailableForHost != currentHost
                    )
                    val targetDestination = if (
                        hasExplicitDestinationOverride &&
                        (_currentDestination.value in allowed ||
                            (_currentDestination.value == MainDestination.NEW_ENTRY && resolvedActor.canAccessNewEntryScreen()))
                    ) {
                        _currentDestination.value
                    } else {
                        hasExplicitDestinationOverride = false
                        resolveDefaultLandingDestination(resolvedActor)
                    }
                    _currentDestination.value = targetDestination
                    _activeWorkerTabKey.value = resolveVisibleWorkerTabs(resolvedActor).firstOrNull()?.key.orEmpty()
                    _sessionBootstrapping.value = false
                    triggerInitialDestinationLoad(
                        actor = resolvedActor,
                        destination = targetDestination,
                        forceTimeAnchor = false
                    )
                    resolveActorFullNameIfHandle(resolvedActor, expectedGen)
                    if (BULLETIN_REMOTE_API_ENABLED) {
                        loadBulletins(
                            category = HrpBulletinCategory.ALL,
                            reset = true,
                            actorOverride = resolvedActor,
                            notifyNewIfAll = true
                        )
                    }
                    loadTransferNotifications(actorOverride = resolvedActor)
                    loadCrmAccess(actorOverride = resolvedActor)
                    loadCrmNotifications(actorOverride = resolvedActor)
                    loadAssetNotifications(actorOverride = resolvedActor)
                } else {
                    if (currentActor.value == null) {
                        resetPartnerPortalState()
                    }
                    _sessionBootstrapping.value = false
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (sessionGeneration == expectedGen) {
                    _sessionBootstrapping.value = false
                }
            }
        }
    }

    fun navigateTo(destination: MainDestination) {
        if (_salaryAdvanceDialogOpen.value) {
            closeSalaryAdvanceDialog()
        }
        val previousDestination = _currentDestination.value
        val actor = currentActor.value
        if (actor?.isPartner == true) return
        if (destination == MainDestination.WORKERS && !canAccessWorkersDestination(actor)) {
            if (actor != null) {
                ensureInitialWorkerTabLoaded(actor)
            }
            return
        }
        if (destination == MainDestination.NEW_ENTRY && (actor == null || !actor.canAccessNewEntryScreen())) {
            return
        }
        if (actor != null && destination != MainDestination.NEW_ENTRY) {
            val allowed = resolveMainNavigationDestinations(
                actor = actor,
                canAccessCrm = _crmAccess.value?.canAccess == true,
                isHomeSummaryAvailable = !_homeSummaryUnavailable.value
            )
            if (destination !in allowed) {
                return
            }
        }
        if (previousDestination == MainDestination.RECRUITMENT && destination != MainDestination.RECRUITMENT) {
            cancelInFlightRecruitmentPostRequests()
            closeRecruitmentPostDetail()
        }
        hasExplicitDestinationOverride = true
        _currentDestination.value = destination
        if (actor == null) return
        when (destination) {
            MainDestination.DASHBOARD -> {
                if (_homeSummaryUnavailable.value) {
                    if (_generalOverview.value == null && !_generalOverviewLoading.value && _generalOverviewError.value == null) {
                        refreshDashboardData(actor)
                    }
                } else if (_homeSummary.value == null && !_homeSummaryLoading.value) {
                    loadHomeSummary(fresh = false, actorOverride = actor)
                }
            }
            MainDestination.CRM -> {
                ensureCrmHubLoaded(actor = actor)
            }
            MainDestination.WORK_REPORTS -> {
                refreshWorkReportsData(actor)
            }
            MainDestination.NEW_ENTRY -> {
                if (actor.canAccessNewEntryScreen()) {
                    if (actor.canLoadDirectEntryCatalog()) {
                        loadCatalogIfNeeded()
                    }
                    refreshOwnSubmissionsForHistory()
                }
            }
            MainDestination.WORKERS -> {
                ensureInitialWorkerTabLoaded(actor)
                loadTransferNotifications(actorOverride = actor)
                if ("managed" in actor.safeAllowedWorkerTabs || actor.hasCapability("entry_admin")) {
                    loadCrmPendingHandoffs(actorOverride = actor)
                }
                if (actor.canAttemptPmSalaryAdvanceContext()) {
                    loadSalaryAdvanceContextIfNeeded(actor = actor)
                }
            }
            MainDestination.RECRUITMENT -> {
                if (
                    _recruitmentPosts.value.isEmpty() &&
                    !_recruitmentPostsLoading.value &&
                    !_recruitmentPostsAccessDenied.value &&
                    !_recruitmentPostsFeatureUnavailable.value
                ) {
                    loadRecruitmentPosts(reset = true, actorOverride = actor)
                }
            }
            MainDestination.ATTENDANCE -> {
                _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                ensureAttendanceInitialLoaded(actor = actor, forceTimeAnchor = false)
            }
        }
    }

    fun setTheme(themeId: String) {
        viewModelScope.launch {
            runCatching { repository.setThemeId(themeId) }
                .onFailure { it.rethrowIfCancelled() }
        }
    }

    private fun Throwable.rethrowIfCancelled() {
        if (this is CancellationException) throw this
    }

    fun updateServerUrl(url: String) {
        viewModelScope.launch {
            repository.setServerUrl(url)
                .onSuccess {
                    workerIdentityUnavailableForHost = null
                    _workerIdentitySupported.value = true
                    resetHomeAndCrmState(resetHostFlags = true)
                    clearDashboardInMemoryCaches()
                    resetPartnerPortalState()
                    _generalOverview.value = null
                    _generalOverviewError.value = null
                    _workforceDeep.value = null
                    _workforceError.value = null
                    _teamReport.value = null
                    _teamReportError.value = null
                    _teamScopeOptions.value = emptyList()
                    showBanner("Đã cập nhật URL máy chủ: $it")
                }
                .onFailure { err ->
                    err.rethrowIfCancelled()
                    showBanner(err.message ?: "URL máy chủ không hợp lệ.", isError = true)
                }
        }
    }

    fun clearBanner() {
        activeBannerToken = bannerTokenGen.incrementAndGet()
        bannerAutoDismissJob?.cancel()
        bannerAutoDismissJob = null
        _statusBannerMessage.value = null
        _statusBannerIsError.value = false
    }

    fun showBanner(message: String, isError: Boolean = false) {
        val token = bannerTokenGen.incrementAndGet()
        activeBannerToken = token
        bannerAutoDismissJob?.cancel()
        _statusBannerMessage.value = message
        _statusBannerIsError.value = isError
        bannerAutoDismissJob = viewModelScope.launch {
            delay(BANNER_AUTO_DISMISS_MS)
            if (activeBannerToken == token) {
                _statusBannerMessage.value = null
                _statusBannerIsError.value = false
                bannerAutoDismissJob = null
            }
        }
    }

    internal fun updateWelcomeBannerIfStillShowing(
        previousDisplayName: String,
        resolvedDisplayName: String
    ) {
        val cleanName = resolvedDisplayName.trim()
        if (cleanName.isEmpty()) return
        val currentBanner = _statusBannerMessage.value ?: return
        if (currentBanner == "Xin chào $previousDisplayName" || currentBanner == "Xin chào") {
            val updated = "Xin chào $cleanName"
            if (bannerAutoDismissJob?.isActive == true) {
                _statusBannerMessage.value = updated
            } else {
                showBanner(updated)
            }
        }
    }

    fun login(
        identifier: String,
        password: String,
        rememberAccount: Boolean = true,
        loginMode: String? = "hrp"
    ) {
        if (_loginBusy.value) return
        _loginBusy.value = true
        _loginError.value = null
        val loginGen = ++sessionGeneration
        cancelAllInFlightSessionJobs()
        bootstrapJob?.cancel()
        _sessionBootstrapping.value = false
        viewModelScope.launch {
            try {
                logoutJob?.join()
                val previousActorId = currentActor.value?.appUserId
                if (previousActorId == null) {
                    lastBoundActorId = null
                    lastBoundActorFromRepo = false
                    resetPartnerPortalState()
                }
                val result = repository.login(
                    rawIdentifier = identifier,
                    password = password,
                    rememberAccount = rememberAccount,
                    loginMode = loginMode
                )
                if (sessionGeneration != loginGen) return@launch
                result.onSuccess { actor ->
                    val isDifferentExistingActor =
                        previousActorId != null && !previousActorId.equals(actor.appUserId, ignoreCase = true)
                    if (isDifferentExistingActor) {
                        resetSessionScopedViewModelState()
                    } else if (previousActorId != null || !actor.isPartner) {
                        ++sessionGeneration
                        cancelAllInFlightSessionJobs()
                        ++workerFetchToken
                        workerFetchJob?.cancel()
                        workerFetchJob = null
                        ++openEntryDetailToken
                        openEntryDetailExpectedEntryId = null
                        openEntryDetailJob?.cancel()
                        openEntryDetailJob = null
                        ++openProposeChangeToken
                        openProposeChangeExpectedEntryId = null
                        openProposeChangeJob?.cancel()
                        openProposeChangeJob = null
                        ++openDirectEditToken
                        openDirectEditExpectedEntryId = null
                        openDirectEditJob?.cancel()
                        openDirectEditJob = null
                        _activeWorkerTabKey.value = ""
                        lastSearchQuery = ""
                        lastFilterProjectId = null
                        lastFilterRecruiterId = null
                        lastFilterStatus = null
                        lastFilterProviderType = null
                        _workerRows.value = emptyList()
                        _ownSubmissions.value = emptyList()
                        _workerSummary.value = null
                        _workerError.value = null
                        _catalog.value = null
                        attendanceInitialLoadedGen = -1L
                        timeAnchorBackoffAttempt = 0
                        nextAllowedTimeAnchorSyncElapsedMs = 0L
                        historyLoadedUserIds.clear()
                        resetSalaryAdvanceAllState()
                        resetRecruitmentPostsState()
                        resetBulletinsState()
                        resetPartnerPortalState()
                        resetHomeAndCrmState(resetHostFlags = false)
                    }
                    val postResetGen = sessionGeneration
                    if (actor.isPartner) {
                        repository.logout()
                        resetPartnerPortalState()
                        _loginError.value = BackendHttpClient.mapHttpError(403, "AUTH_LOGIN_MODE_MISMATCH").message
                        return@onSuccess
                    }
                    val resolvedActor = repository.syncDirectEntrySession(actor)
                        ?: actor.copy(allowedWorkerTabs = emptyList())
                    bindActorGeneration(resolvedActor)
                    if (!isSessionValid(postResetGen, resolvedActor.appUserId)) return@onSuccess
                    val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
                    val allowed = resolveMainNavigationDestinations(
                        actor = resolvedActor,
                        canAccessCrm = _crmAccess.value?.canAccess == true,
                        isHomeSummaryAvailable = homeSummaryUnavailableForHost != currentHost
                    )
                    val targetDestination = if (
                        hasExplicitDestinationOverride &&
                        (_currentDestination.value in allowed ||
                            (_currentDestination.value == MainDestination.NEW_ENTRY && resolvedActor.canAccessNewEntryScreen()))
                    ) {
                        _currentDestination.value
                    } else {
                        hasExplicitDestinationOverride = false
                        resolveDefaultLandingDestination(resolvedActor)
                    }
                    _currentDestination.value = targetDestination
                    _activeWorkerTabKey.value = resolveVisibleWorkerTabs(resolvedActor).firstOrNull()?.key.orEmpty()
                    _loginError.value = null
                    showBanner("Xin chào ${resolvedActor.displayName}")
                    triggerInitialDestinationLoad(
                        actor = resolvedActor,
                        destination = targetDestination,
                        forceTimeAnchor = true
                    )
                    resolveActorFullNameIfHandle(resolvedActor, postResetGen)
                    if (BULLETIN_REMOTE_API_ENABLED) {
                        loadBulletins(
                            category = HrpBulletinCategory.ALL,
                            reset = true,
                            actorOverride = resolvedActor,
                            notifyNewIfAll = true
                        )
                    }
                    loadTransferNotifications(actorOverride = resolvedActor)
                    loadCrmAccess(actorOverride = resolvedActor)
                    loadCrmNotifications(actorOverride = resolvedActor)
                    loadAssetNotifications(actorOverride = resolvedActor)
                }.onFailure { err ->
                    err.rethrowIfCancelled()
                    if (sessionGeneration == loginGen) {
                        _loginError.value = (err as? BackendApiException)?.message
                            ?: err.message
                            ?: "Không thể kết nối đăng nhập. Vui lòng thử lại."
                    }
                }
            } finally {
                _loginBusy.value = false
            }
        }
    }

    fun removeSavedAccount(identifier: String, accountType: String? = null) {
        viewModelScope.launch {
            repository.removeSavedAccount(identifier, accountType)
        }
    }

    private fun tryExtractActorFullNameFromCatalogAndLeave(
        actor: AppActor,
        catalog: DirectEntryCatalog? = _catalog.value,
        leaveSummary: LeaveMeSummaryProjection? = _myLeaveSummary.value
    ): String? {
        val leaveDisplayName = leaveSummary?.account?.displayName?.trim().orEmpty()
        if (leaveDisplayName.isNotEmpty() &&
            !ActorContractParser.looksLikeLoginHandle(leaveDisplayName, actor.displayIdentifier)
        ) {
            return leaveDisplayName
        }

        val recruiters = catalog?.recruiters.orEmpty()
        if (recruiters.isNotEmpty()) {
            val candidateRecruiterIds = listOfNotNull(
                actor.selfRecruiterSuggestion?.trim(),
                leaveSummary?.account?.recruiterId?.trim()
            ).filter { it.isNotEmpty() }
            val candidatePersonnelCode = leaveSummary?.account?.personnelCode?.trim()?.takeIf { it.isNotEmpty() }
            val matchedRecruiter = recruiters.firstOrNull { r ->
                (candidateRecruiterIds.isNotEmpty() &&
                    candidateRecruiterIds.any { id -> id.equals(r.recruiterId, ignoreCase = true) }) ||
                    (candidatePersonnelCode != null &&
                        r.personnelCode.isNotBlank() &&
                        r.personnelCode.equals(candidatePersonnelCode, ignoreCase = true))
            }
            val recruiterName = matchedRecruiter?.displayName?.trim().orEmpty()
            if (recruiterName.isNotEmpty() &&
                !ActorContractParser.looksLikeLoginHandle(recruiterName, actor.displayIdentifier)
            ) {
                return recruiterName
            }
        }
        return null
    }

    private fun resolveActorFullNameIfHandle(actor: AppActor, expectedGen: Long) {
        if (!ActorContractParser.looksLikeLoginHandle(actor.displayName, actor.displayIdentifier)) {
            return
        }
        launchDeduplicatedSessionJob(
            key = "resolve_actor_full_name:${actor.appUserId}",
            actorOverride = actor
        ) { targetActor, gen ->
            if (gen != expectedGen || !isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
            val current = currentActor.value ?: targetActor
            if (!ActorContractParser.looksLikeLoginHandle(current.displayName, current.displayIdentifier)) {
                return@launchDeduplicatedSessionJob
            }

            suspend fun applyResolvedName(name: String): Boolean {
                val clean = name.trim()
                if (clean.isEmpty() || ActorContractParser.looksLikeLoginHandle(clean, targetActor.displayIdentifier)) {
                    return false
                }
                if (!isSessionValid(gen, targetActor.appUserId)) return false
                repository.updateResolvedActorDisplayName(targetActor.appUserId, clean)
                updateWelcomeBannerIfStillShowing(targetActor.displayName, clean)
                return true
            }

            // Step 1: /api/leave/me
            var leaveSummary: LeaveMeSummaryProjection? = _myLeaveSummary.value
            if (leaveSummary == null) {
                leaveSummary = runCatching {
                    repository.leaveService.fetchMyLeaveSummary(leaveYear = _leaveYear.value)
                }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                if (leaveSummary != null && isSessionValid(gen, targetActor.appUserId) && _myLeaveSummary.value == null) {
                    _myLeaveSummary.value = leaveSummary
                }
            }
            if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
            tryExtractActorFullNameFromCatalogAndLeave(targetActor, _catalog.value, leaveSummary)?.let {
                if (applyResolvedName(it)) return@launchDeduplicatedSessionJob
            }

            // Step 2: /api/work-reports/obligations
            runCatching {
                repository.workReportsAndReportingService.fetchMyObligations()
            }.onFailure { it.rethrowIfCancelled() }
            if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
            val afterObligations = currentActor.value
            if (afterObligations != null &&
                afterObligations.appUserId.equals(targetActor.appUserId, ignoreCase = true) &&
                !ActorContractParser.looksLikeLoginHandle(afterObligations.displayName, afterObligations.displayIdentifier)
            ) {
                updateWelcomeBannerIfStillShowing(targetActor.displayName, afterObligations.displayName)
                return@launchDeduplicatedSessionJob
            }

            // Step 3: /api/direct-entry/catalog
            val canTryCatalog = !targetActor.selfRecruiterSuggestion.isNullOrBlank() ||
                !leaveSummary?.account?.recruiterId.isNullOrBlank() ||
                !leaveSummary?.account?.personnelCode.isNullOrBlank() ||
                targetActor.canLoadDirectEntryCatalog()
            if (canTryCatalog) {
                val loadedCatalog = _catalog.value ?: runCatching {
                    repository.directEntryService.fetchCatalog()
                }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                if (loadedCatalog != null && isSessionValid(gen, targetActor.appUserId)) {
                    if (_catalog.value == null) {
                        _catalog.value = loadedCatalog
                    }
                    tryExtractActorFullNameFromCatalogAndLeave(targetActor, loadedCatalog, leaveSummary)?.let {
                        if (applyResolvedName(it)) return@launchDeduplicatedSessionJob
                    }
                }
            }
        }
    }

    private fun resetSessionScopedViewModelState() {
        ++sessionGeneration
        lastBoundActorId = null
        lastBoundActorFromRepo = false
        cancelAllInFlightSessionJobs()
        bootstrapJob?.cancel()
        bootstrapJob = null
        ++workerFetchToken
        workerFetchJob?.cancel()
        workerFetchJob = null
        ++openEntryDetailToken
        openEntryDetailExpectedEntryId = null
        openEntryDetailJob?.cancel()
        openEntryDetailJob = null
        ++openProposeChangeToken
        openProposeChangeExpectedEntryId = null
        openProposeChangeJob?.cancel()
        openProposeChangeJob = null
        ++openDirectEditToken
        openDirectEditExpectedEntryId = null
        openDirectEditJob?.cancel()
        openDirectEditJob = null
        workforceDeepJob?.cancel()
        workforceDeepJob = null
        scopedOverviewJob?.cancel()
        scopedOverviewJob = null
        teamReportJob?.cancel()
        teamReportJob = null
        duplicateCccdJob?.cancel()
        duplicateCccdJob = null
        myExplanationsFetchJob?.cancel()
        myExplanationsFetchJob = null
        explanationInboxFetchJob?.cancel()
        explanationInboxFetchJob = null
        hasExplicitDestinationOverride = false
        attendanceInitialLoadedGen = -1L
        timeAnchorBackoffAttempt = 0
        nextAllowedTimeAnchorSyncElapsedMs = 0L
        historyLoadedUserIds.clear()
        _currentDestination.value = MainDestination.ATTENDANCE
        _generalOverview.value = null
        _generalOverviewLoading.value = false
        _generalOverviewError.value = null
        _workforceDeep.value = null
        _workforceError.value = null
        _teamReport.value = null
        _teamReportError.value = null
        _teamScopeOptions.value = emptyList()
        _dashboardDatePreset.value = DashboardDatePreset.ALL_TIME
        _dashboardSelectedTabKey.value = "overview"
        clearDashboardInMemoryCaches()
        _duplicateGroups.value = emptyList()
        _duplicateError.value = null
        _duplicatePage.value = 1
        _duplicateHasMore.value = false
        _duplicateManagedOnly.value = false
        _cccdReviewPage.value = null
        _cccdReviewLoading.value = false
        _cccdReviewError.value = null
        _cccdReviewStatusFilter.value = CccdReviewStatusFilter.NEEDS_REVIEW.code
        _cccdReviewOffset.value = 0
        _cccdReviewMutating.value = false
        _cccdReviewMutationError.value = null
        _catalog.value = null
        _catalogLoading.value = false
        _catalogError.value = null
        _activeWorkerTabKey.value = ""
        lastSearchQuery = ""
        lastFilterProjectId = null
        lastFilterRecruiterId = null
        lastFilterStatus = null
        lastFilterProviderType = null
        lastFilterConfirmationStatus = null
        lastFilterBorrowedIdOnly = false
        lastFilterEntryId = null
        lastFilterWorkerId = null
        workerSearchDebounceJob?.cancel()
        workerSearchDebounceJob = null
        workerLookupJobs.values.forEach { it.cancel() }
        workerLookupJobs.clear()
        workerLookupTokens.clear()
        workerProfileDetailJob?.cancel()
        workerProfileDetailJob = null
        ++workerProfileDetailToken
        transferNotificationsJob?.cancel()
        transferNotificationsJob = null
        ++transferNotificationsToken
        workerIdentityUnavailableForHost = null
        _workerIdentitySupported.value = true
        _workerSearchUnattachedMatches.value = emptyList()
        _selectedWorkerProfileDetail.value = null
        _workerProfileDetailLoading.value = false
        _transferNotifications.value = emptyList()
        _transferNotificationUnreadCount.value = 0
        _transferNotificationsLoading.value = false
        _activeTransferOffboardingNotification.value = null
        resetHomeAndCrmState(resetHostFlags = true)
        draftsLoadedForUserKey = null
        _workerRows.value = emptyList()
        _ownSubmissions.value = emptyList()
        _workerSummary.value = null
        _workerLoading.value = false
        _workerError.value = null
        _workerHasMore.value = false
        _workerNextCursor.value = null
        _submissionsHasMore.value = false
        _submissionsNextCursor.value = null
        _selectedEntryDetail.value = null
        _proposeChangeTarget.value = null
        cleanupAllDirectEditStagedFiles()
        _directEditProfileSaveMessage.value = null
        _directEditLoadingEntryId.value = null
        _directEditTarget.value = null
        _workerMutationBusy.value = false
        _workerMutationError.value = null
        _pendingDuplicateCccdSubmission.value = null
        _failedBackgroundUploads.value = emptyList()
        _hasFailedBackgroundUploads.value = false
        _backgroundUploadActiveCount.value = 0
        _profileSaveStatusMessage.value = null
        _photoUploadStatusMessage.value = null
        _pendingOfflineProfileDrafts.value = emptyList()
        newWorkerDraftRows.toList()
            .flatMap { it.allAttachments() }
            .forEach { discardDraftAttachment(it) }
        newWorkerDraftRows.clear()
        _editingObligation.value = null
        _workReportsLoading.value = false
        _workReportMutationBusy.value = false
        _workReportsError.value = null
        _reviewQueue.value = emptyList()
        _analyticsSnapshot.value = null
        _availableReportTemplates.value = emptyList()
        _workReportFilterDate.value = null
        _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
        _selectedAttendanceHistoryDateIso.value = DirectEntryContract.todayIsoInHcm()
        _leaveYear.value = LeaveContract.currentVietnamLeaveYear()
        _myLeaveSummary.value = null
        _myLeaveLoading.value = false
        _myLeaveError.value = null
        _myLeaveErrorCode.value = null
        leaveDraftDays.clear()
        _leaveDraftReason.value = ""
        _leaveMutationBusy.value = false
        _leaveMutationError.value = null
        _leaveInboxStatusFilter.value = "PENDING"
        _leaveInboxPage.value = 1
        _leaveApprovalInbox.value = null
        _leaveInboxLoading.value = false
        _leaveInboxError.value = null
        _explanationSelectedDate.value = AttendanceExplanationContract.todayVietnamIsoDate()
        _myExplanationsOverview.value = null
        _myExplanationsLoading.value = false
        _myExplanationsError.value = null
        _myExplanationsErrorCode.value = null
        _explanationMutationBusy.value = false
        _explanationMutationError.value = null
        _explanationInboxStatusFilter.value = "PENDING"
        _explanationInboxPage.value = 1
        _explanationApprovalInbox.value = null
        _explanationInboxLoading.value = false
        _explanationInboxError.value = null
        _explanationInboxErrorCode.value = null
        resetSalaryAdvanceAllState()
        resetRecruitmentPostsState()
        resetBulletinsState()
        resetPartnerPortalState()
    }

    private fun resetPartnerPortalState() {
        ++partnerProfileToken
        partnerProfileJob?.cancel()
        partnerProfileJob = null
        ++partnerRecruitmentToken
        partnerRecruitmentJob?.cancel()
        partnerRecruitmentJob = null
        ++partnerWorkersToken
        partnerWorkersJob?.cancel()
        partnerWorkersJob = null
        ++partnerFinanceOverviewToken
        partnerFinanceOverviewJob?.cancel()
        partnerFinanceOverviewJob = null
        ++partnerFinanceTransactionsToken
        partnerFinanceTransactionsJob?.cancel()
        partnerFinanceTransactionsJob = null
        ++partnerFinanceMonthlyToken
        partnerFinanceMonthlyJob?.cancel()
        partnerFinanceMonthlyJob = null
        _partnerProfile.value = null
        _partnerProfileLoading.value = false
        _partnerProfileSaving.value = false
        _partnerProfileError.value = null
        _partnerProfileSavedMessage.value = null
        _partnerChangePasswordBusy.value = false
        _partnerChangePasswordError.value = null
        _partnerChangePasswordSuccess.value = null
        _partnerRecruitmentSummary.value = null
        _partnerRecruitmentLoading.value = false
        _partnerRecruitmentError.value = null
        _partnerWorkersPage.value = null
        _partnerWorkersLoading.value = false
        _partnerWorkersError.value = null
        _partnerFinanceOverview.value = null
        _partnerFinanceOverviewLoading.value = false
        _partnerFinanceOverviewError.value = null
        _partnerFinanceAvailableProjects.value = emptyList()
        _partnerFinanceTransactions.value = null
        _partnerFinanceTransactionsLoading.value = false
        _partnerFinanceTransactionsError.value = null
        _partnerFinanceMonthly.value = null
        _partnerFinanceMonthlyLoading.value = false
        _partnerFinanceMonthlyError.value = null
    }

    fun clearPartnerProfileMessages() {
        _partnerProfileError.value = null
        _partnerProfileSavedMessage.value = null
    }

    fun clearPartnerChangePasswordMessages() {
        _partnerChangePasswordError.value = null
        _partnerChangePasswordSuccess.value = null
    }

    fun loadPartnerProfile() {
        currentActor.value?.takeIf { it.isPartner } ?: return
        val guard = captureMutationSessionGuard()
        val token = ++partnerProfileToken
        partnerProfileJob?.cancel()
        _partnerProfileLoading.value = true
        _partnerProfileError.value = null
        partnerProfileJob = viewModelScope.launch {
            try {
                val loaded = repository.partnerPortalService.fetchPartnerProfile()
                if (token != partnerProfileToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerProfile.value = loaded
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != partnerProfileToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerProfileError.value = (e as? BackendApiException)?.message
                    ?: "Không thể tải hồ sơ đối tác."
            } finally {
                if (token == partnerProfileToken) {
                    _partnerProfileLoading.value = false
                }
            }
        }
    }

    fun savePartnerProfile(
        displayName: String,
        address: String,
        phone: String
    ) {
        val current = _partnerProfile.value ?: return
        if (_partnerProfileSaving.value) return
        val guard = captureMutationSessionGuard()
        _partnerProfileSaving.value = true
        _partnerProfileError.value = null
        _partnerProfileSavedMessage.value = null
        viewModelScope.launch {
            try {
                val idempotencyKey = java.util.UUID.randomUUID().toString()
                val updated = repository.partnerPortalService.updatePartnerProfile(
                    displayName = displayName,
                    address = address,
                    phone = phone,
                    expectedVersion = current.version,
                    idempotencyKey = idempotencyKey
                )
                if (!isMutationSessionStillValid(guard)) return@launch
                _partnerProfile.value = updated
                _partnerProfileSavedMessage.value = "Đã cập nhật hồ sơ thành công."
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(guard)) return@launch
                if (e.kind == BackendFailureKind.CONFLICT) {
                    runCatching { repository.partnerPortalService.fetchPartnerProfile() }
                        .onFailure { it.rethrowIfCancelled() }
                        .onSuccess { refreshed ->
                            if (isMutationSessionStillValid(guard)) {
                                _partnerProfile.value = refreshed
                            }
                        }
                    if (!isMutationSessionStillValid(guard)) return@launch
                    _partnerProfileError.value =
                        "Hồ sơ vừa được cập nhật ở nơi khác (lệch phiên bản). Dữ liệu mới nhất đã được tải lại — vui lòng kiểm tra rồi lưu lại."
                } else {
                    _partnerProfileError.value = e.message
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(guard)) return@launch
                _partnerProfileError.value = e.message ?: "Không thể lưu hồ sơ đối tác."
            } finally {
                if (isMutationSessionStillValid(guard)) {
                    _partnerProfileSaving.value = false
                }
            }
        }
    }

    fun changePartnerPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) = changeAccountPassword(
        currentPassword = currentPassword,
        newPassword = newPassword,
        confirmPassword = confirmPassword
    )

    fun changeAccountPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        if (_partnerChangePasswordBusy.value) return
        val guard = captureMutationSessionGuard()
        _partnerChangePasswordBusy.value = true
        _partnerChangePasswordError.value = null
        _partnerChangePasswordSuccess.value = null
        viewModelScope.launch {
            try {
                repository.partnerPortalService.changePassword(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword
                )
                if (!isMutationSessionStillValid(guard)) return@launch
                _partnerChangePasswordSuccess.value = "Đổi mật khẩu thành công. Phiên đăng nhập đã được làm mới."
                val refreshRes = repository.bootstrapSession(scheduleOutboxWork = false)
                if (refreshRes.isSuccess) {
                    val baseActor = refreshRes.getOrThrow()
                    val resolvedActor = if (baseActor.isPartner) {
                        baseActor
                    } else {
                        repository.syncDirectEntrySession(baseActor)
                            ?: baseActor.copy(allowedWorkerTabs = emptyList())
                    }
                    bindActorGeneration(resolvedActor)
                } else {
                    val refreshErr = refreshRes.exceptionOrNull() as? BackendApiException
                    if (refreshErr?.kind == BackendFailureKind.UNAUTHENTICATED ||
                        refreshErr?.kind == BackendFailureKind.FORBIDDEN
                    ) {
                        resetSessionScopedViewModelState()
                    }
                }
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(guard)) return@launch
                val normalizedCode = e.backendCode?.trim()?.uppercase(Locale.ROOT)
                if (e.statusCode == 401 || e.kind == BackendFailureKind.UNAUTHENTICATED) {
                    if (normalizedCode == "AUTH_INVALID_CURRENT_PASSWORD") {
                        _partnerChangePasswordError.value = e.message
                    } else {
                        // Session is genuinely invalid/expired -> clear local session and return to Login
                        resetSessionScopedViewModelState()
                        repository.clearLocalSessionAndCache()
                        _loginError.value = e.message
                    }
                } else {
                    _partnerChangePasswordError.value = e.message
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(guard)) return@launch
                _partnerChangePasswordError.value = e.message ?: "Không thể đổi mật khẩu."
            } finally {
                _partnerChangePasswordBusy.value = false
            }
        }
    }

    fun loadPartnerRecruitmentSummary(
        fromDate: String? = null,
        toDate: String? = null,
        projectId: String? = null,
        groupBy: String = "month"
    ) {
        currentActor.value?.takeIf { it.isVendorPartner() } ?: return
        val guard = captureMutationSessionGuard()
        val token = ++partnerRecruitmentToken
        partnerRecruitmentJob?.cancel()
        _partnerRecruitmentLoading.value = true
        _partnerRecruitmentError.value = null
        partnerRecruitmentJob = viewModelScope.launch {
            try {
                val summary = repository.partnerPortalService.fetchRecruitmentSummary(
                    fromDate = fromDate,
                    toDate = toDate,
                    projectId = projectId,
                    groupBy = groupBy
                )
                if (token != partnerRecruitmentToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerRecruitmentSummary.value = summary
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != partnerRecruitmentToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerRecruitmentError.value = (e as? BackendApiException)?.message
                    ?: "Không thể tải báo cáo tuyển dụng."
            } finally {
                if (token == partnerRecruitmentToken) {
                    _partnerRecruitmentLoading.value = false
                }
            }
        }
    }

    fun loadPartnerWorkers(
        page: Int = 1,
        pageSize: Int = 20,
        search: String? = null,
        projectId: String? = null,
        fromDate: String? = null,
        toDate: String? = null
    ) {
        currentActor.value?.takeIf { it.isVendorPartner() } ?: return
        val guard = captureMutationSessionGuard()
        val token = ++partnerWorkersToken
        partnerWorkersJob?.cancel()
        _partnerWorkersLoading.value = true
        _partnerWorkersError.value = null
        partnerWorkersJob = viewModelScope.launch {
            try {
                val result = repository.partnerPortalService.fetchPartnerWorkers(
                    page = page,
                    pageSize = pageSize,
                    search = search,
                    projectId = projectId,
                    fromDate = fromDate,
                    toDate = toDate
                )
                if (token != partnerWorkersToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerWorkersPage.value = result
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != partnerWorkersToken || !isMutationSessionStillValid(guard)) return@launch
                _partnerWorkersError.value = (e as? BackendApiException)?.message
                    ?: "Không thể tải danh sách người lao động."
            } finally {
                if (token == partnerWorkersToken) {
                    _partnerWorkersLoading.value = false
                }
            }
        }
    }

    private suspend fun handlePartnerFinanceUnauthorized(guard: MutationSessionGuard) {
        if (sessionGeneration != guard.generation) return
        val needsRepoSessionClear = currentActor.value != null && !_loginBusy.value
        resetSessionScopedViewModelState()
        if (needsRepoSessionClear) {
            withContext(NonCancellable) {
                runCatching { repository.clearLocalSessionAndCache() }
            }
        }
    }

    fun loadPartnerFinanceOverview(
        projectId: String? = null,
        contractType: String = "all"
    ) {
        val actor = currentActor.value?.takeIf { it.isVendorPartner() } ?: return
        val guard = captureMutationSessionGuard()
        val reqToken = ++partnerFinanceOverviewToken
        partnerFinanceOverviewJob?.cancel()
        _partnerFinanceOverviewLoading.value = true
        _partnerFinanceOverviewError.value = null
        partnerFinanceOverviewJob = viewModelScope.launch {
            try {
                if (!actor.isVendorPartner()) return@launch
                val overview = repository.partnerPortalService.fetchFinanceOverview(
                    projectId = projectId,
                    contractType = contractType
                )
                if (!isMutationSessionStillValid(guard) || partnerFinanceOverviewToken != reqToken) return@launch
                _partnerFinanceOverview.value = overview
                _partnerFinanceAvailableProjects.value = overview.availableProjects
                _partnerFinanceOverviewError.value = null
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val mapped = PartnerFinanceContract.mapError(e)
                if (mapped.kind == PartnerFinanceErrorKind.UNAUTHENTICATED) {
                    if (partnerFinanceOverviewToken == reqToken && sessionGeneration == guard.generation) {
                        handlePartnerFinanceUnauthorized(guard)
                    }
                    return@launch
                }
                if (!isMutationSessionStillValid(guard) || partnerFinanceOverviewToken != reqToken) return@launch
                if (
                    mapped.kind == PartnerFinanceErrorKind.FORBIDDEN ||
                    mapped.kind == PartnerFinanceErrorKind.NOT_FOUND
                ) {
                    _partnerFinanceOverview.value = null
                    _partnerFinanceAvailableProjects.value = emptyList()
                }
                _partnerFinanceOverviewError.value = mapped
            } finally {
                if (isMutationSessionStillValid(guard) && partnerFinanceOverviewToken == reqToken) {
                    _partnerFinanceOverviewLoading.value = false
                }
            }
        }
    }

    fun loadPartnerFinanceTransactions(
        projectId: String? = null,
        contractType: String = "all",
        month: String? = null,
        category: String = "all",
        page: Int = 1,
        pageSize: Int = PartnerFinanceContract.DEFAULT_PAGE_SIZE
    ) {
        val actor = currentActor.value?.takeIf { it.isVendorPartner() } ?: return
        val guard = captureMutationSessionGuard()
        val reqToken = ++partnerFinanceTransactionsToken
        partnerFinanceTransactionsJob?.cancel()
        _partnerFinanceTransactionsLoading.value = true
        _partnerFinanceTransactionsError.value = null
        partnerFinanceTransactionsJob = viewModelScope.launch {
            try {
                if (!actor.isVendorPartner()) return@launch
                val pageResult = repository.partnerPortalService.fetchFinanceTransactions(
                    projectId = projectId,
                    contractType = contractType,
                    month = month,
                    category = category,
                    page = page,
                    pageSize = pageSize
                )
                if (!isMutationSessionStillValid(guard) || partnerFinanceTransactionsToken != reqToken) return@launch
                _partnerFinanceTransactions.value = pageResult
                _partnerFinanceTransactionsError.value = null
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val mapped = PartnerFinanceContract.mapError(e)
                if (mapped.kind == PartnerFinanceErrorKind.UNAUTHENTICATED) {
                    if (partnerFinanceTransactionsToken == reqToken && sessionGeneration == guard.generation) {
                        handlePartnerFinanceUnauthorized(guard)
                    }
                    return@launch
                }
                if (!isMutationSessionStillValid(guard) || partnerFinanceTransactionsToken != reqToken) return@launch
                if (
                    mapped.kind == PartnerFinanceErrorKind.FORBIDDEN ||
                    mapped.kind == PartnerFinanceErrorKind.NOT_FOUND
                ) {
                    _partnerFinanceTransactions.value = null
                }
                _partnerFinanceTransactionsError.value = mapped
            } finally {
                if (isMutationSessionStillValid(guard) && partnerFinanceTransactionsToken == reqToken) {
                    _partnerFinanceTransactionsLoading.value = false
                }
            }
        }
    }

    fun loadPartnerFinanceMonthly(
        month: String? = null,
        projectId: String? = null,
        contractType: String = "all"
    ) {
        val actor = currentActor.value?.takeIf { it.isVendorPartner() } ?: return
        val guard = captureMutationSessionGuard()
        val reqToken = ++partnerFinanceMonthlyToken
        partnerFinanceMonthlyJob?.cancel()
        _partnerFinanceMonthlyLoading.value = true
        _partnerFinanceMonthlyError.value = null
        partnerFinanceMonthlyJob = viewModelScope.launch {
            try {
                if (!actor.isVendorPartner()) return@launch
                val report = repository.partnerPortalService.fetchFinanceMonthlyReport(
                    month = month,
                    projectId = projectId,
                    contractType = contractType
                )
                if (!isMutationSessionStillValid(guard) || partnerFinanceMonthlyToken != reqToken) return@launch
                _partnerFinanceMonthly.value = report
                _partnerFinanceMonthlyError.value = null
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val mapped = PartnerFinanceContract.mapError(e)
                if (mapped.kind == PartnerFinanceErrorKind.UNAUTHENTICATED) {
                    if (partnerFinanceMonthlyToken == reqToken && sessionGeneration == guard.generation) {
                        handlePartnerFinanceUnauthorized(guard)
                    }
                    return@launch
                }
                if (!isMutationSessionStillValid(guard) || partnerFinanceMonthlyToken != reqToken) return@launch
                if (
                    mapped.kind == PartnerFinanceErrorKind.FORBIDDEN ||
                    mapped.kind == PartnerFinanceErrorKind.NOT_FOUND
                ) {
                    _partnerFinanceMonthly.value = null
                }
                _partnerFinanceMonthlyError.value = mapped
            } finally {
                if (isMutationSessionStillValid(guard) && partnerFinanceMonthlyToken == reqToken) {
                    _partnerFinanceMonthlyLoading.value = false
                }
            }
        }
    }

    fun logout() {
        clearBanner()
        resetSessionScopedViewModelState()
        logoutJob = viewModelScope.launch {
            repository.logout()
            if (!_loginBusy.value && currentActor.value == null) {
                resetSessionScopedViewModelState()
            }
        }
    }

    // =========================================================================
    // Reporting, Dashboard & Duplicate CCCD Actions (Backend authority only)
    // =========================================================================

    private val teamGrantUuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    private data class PaginatedScopeWorkers(
        val items: List<WorkerProfileEntity>,
        val summary: WorkerDirectorySummary,
        val authorizationDate: String,
        val pagesLoaded: Int = 1,
        val hitPageCap: Boolean = false,
        val isComplete: Boolean = true
    )

    private fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

    private fun clearDashboardInMemoryCaches() {
        cachedAdminTeamCodeMap = null
        cachedTeamScopeWorkers = emptyList()
        cachedTeamTotalSummary = 0
        lastSelectedTeamBucketKey = null
        cachedScopedOverviewAllTime = null
        overviewEndpointUnavailableForHost = null
        _dashboardDebugTelemetry.value = null
    }

    private fun recordDashboardTelemetry(telemetry: DashboardOverviewTelemetry) {
        _dashboardDebugTelemetry.value = telemetry
        if (BuildConfig.DEBUG) {
            runCatching {
                Log.d(
                    "MiniBiDashPerf",
                    "action=${telemetry.action} preset=${telemetry.presetKey} " +
                        "audience=${telemetry.audienceKind} src=${telemetry.dataSource} " +
                        "req=${telemetry.httpRequestCount} pages=${telemetry.pagesLoaded} " +
                        "cap=${telemetry.hitPageCap} primaryMs=${telemetry.primaryReadyMs} " +
                        "secMs=${telemetry.secondaryReadyMs ?: -1} " +
                        "secReq=${telemetry.secondaryHttpRequestCount} " +
                        "fallback404=${telemetry.overviewFallback404}"
                )
            }
        }
    }

    private fun normalizeTeamBucketsWithMap(
        buckets: List<BiBucketItem>,
        codeMap: Map<String, String>
    ): List<BiBucketItem> = buckets.map { b ->
        val canonicalCode = codeMap[b.key.lowercase(Locale.ROOT)]
            ?: codeMap["display:${b.display.trim().lowercase(Locale.ROOT)}"]
            ?: b.key
        if (canonicalCode != b.key) b.copy(key = canonicalCode) else b
    }

    private fun filterWorkersByDateRange(
        items: List<WorkerProfileEntity>,
        fromDate: String?,
        toDate: String?
    ): List<WorkerProfileEntity> {
        if (fromDate.isNullOrBlank() && toDate.isNullOrBlank()) return items
        return items.filter { row ->
            val d = row.firstWorkDate.trim()
            d.isNotBlank() &&
                (fromDate.isNullOrBlank() || d >= fromDate) &&
                (toDate.isNullOrBlank() || d <= toDate)
        }
    }

    private fun buildGrantedTeamSnapshotFromCache(
        actor: AppActor,
        teamRef: String,
        fromDate: String? = null,
        toDate: String? = null,
        sourceWorkers: List<WorkerProfileEntity> = cachedTeamScopeWorkers,
        totalSummaryOverride: Int? = cachedTeamTotalSummary
    ): TeamReportSnapshot {
        val recruiterMap = _catalog.value?.recruiters.orEmpty().associateBy { it.recruiterId }
        val teamGrants = actor.scopes
            .filter { it.kind == "team" && !it.reference.isNullOrBlank() }
            .mapNotNull { it.reference?.trim() }
            .distinct()
        val matchedTeamName = recruiterMap.values
            .firstOrNull { it.teamId == teamRef && !it.teamDisplayName.isNullOrBlank() }
            ?.teamDisplayName
            ?.trim()
        val bucketDisplay = matchedTeamName
            ?: if (teamGrants.size <= 1) "Nhóm của tôi" else "Nhóm phụ trách"

        val canFilterByCatalogTeam = teamGrants.size > 1 &&
            recruiterMap.values.any { it.teamId == teamRef }
        val baseRows = if (canFilterByCatalogTeam) {
            sourceWorkers.filter { row ->
                recruiterMap[row.recruiterId]?.teamId == teamRef
            }
        } else {
            sourceWorkers
        }
        val scopedRows = filterWorkersByDateRange(baseRows, fromDate, toDate)
        val hasDateFilter = !fromDate.isNullOrBlank() || !toDate.isNullOrBlank()
        val totalOverride = if (!hasDateFilter && teamGrants.size <= 1) totalSummaryOverride else null
        return WorkReportsContract.buildTeamReportFromWorkerRows(
            bucketKey = "grant:$teamRef",
            bucketDisplay = bucketDisplay,
            rows = scopedRows,
            recruiterCatalogById = recruiterMap,
            totalWorkersOverride = totalOverride
        )
    }

    private fun buildScopedOverviewSnapshot(
        actor: AppActor,
        teamPage: PaginatedScopeWorkers?,
        managedPage: PaginatedScopeWorkers?,
        recruitedPage: PaginatedScopeWorkers?,
        presetFrom: String?,
        presetTo: String?
    ): GeneralOverviewSnapshot {
        val isTeamActor = actor.hasScopeKind("team")
        val hasPresetFilter = !presetFrom.isNullOrBlank() || !presetTo.isNullOrBlank()
        val recruiterMap = _catalog.value?.recruiters.orEmpty().associateBy { it.recruiterId }

        val mergedByEntry = linkedMapOf<String, WorkerProfileEntity>()
        teamPage?.items?.forEach { mergedByEntry.putIfAbsent(it.entryId, it) }
        managedPage?.items?.forEach { mergedByEntry.putIfAbsent(it.entryId, it) }
        recruitedPage?.items?.forEach { mergedByEntry.putIfAbsent(it.entryId, it) }
        val rows = filterWorkersByDateRange(mergedByEntry.values.toList(), presetFrom, presetTo)

        val workingCount = rows.count { it.employmentStatus.equals("ON", ignoreCase = true) }
        val waitingCount = rows.count { it.employmentStatus.equals("UNCONFIRMED", ignoreCase = true) }
        val leftCount = rows.count { it.employmentStatus.equals("OFF", ignoreCase = true) }

        val totalProfiles = if (hasPresetFilter) {
            rows.size
        } else {
            maxOf(
                rows.size,
                teamPage?.summary?.totalWorkers ?: 0,
                managedPage?.summary?.totalWorkers ?: 0,
                recruitedPage?.summary?.totalWorkers ?: 0
            )
        }

        val workingRatePct = if (rows.isNotEmpty()) {
            (((workingCount.toDouble() / rows.size.toDouble()) * 1000.0).roundToInt()) / 10f
        } else {
            null
        }

        val denominator = rows.size.coerceAtLeast(1)
        val byProject = if (rows.isNotEmpty()) {
            WorkReportsContract.buildBucketsFromKeyLabels(
                pairs = rows.map {
                    it.projectId.ifBlank { "unknown" } to it.projectDisplay.ifBlank { "Chưa rõ dự án" }
                },
                denominator = denominator
            ).take(10)
        } else {
            emptyList()
        }
        val leadingProject = byProject.firstOrNull { it.key != "unknown" }
            ?: byProject.firstOrNull()

        val byRecruiter = if (rows.isNotEmpty()) {
            WorkReportsContract.buildBucketsFromKeyLabels(
                pairs = rows.map {
                    it.recruiterId.ifBlank { "unknown" } to it.recruiterDisplay.ifBlank { "Chưa rõ người tuyển" }
                },
                denominator = denominator
            ).take(10)
        } else {
            emptyList()
        }

        val byLaborType = if (rows.isNotEmpty()) {
            WorkReportsContract.buildBucketsFromKeyLabels(
                pairs = rows.map {
                    it.laborType.ifBlank { "unknown" } to it.laborTypeDisplay.ifBlank { "Loại hình khác" }
                },
                denominator = denominator
            ).take(10)
        } else {
            emptyList()
        }

        val byProvider = if (rows.isNotEmpty() && recruiterMap.isNotEmpty()) {
            WorkReportsContract.buildBucketsFromKeyLabels(
                pairs = rows.map { row ->
                    when (recruiterMap[row.recruiterId]?.providerType?.lowercase(Locale.ROOT)) {
                        "hrp" -> "hrp" to "HRP"
                        "vendor" -> "vendor" to "Vendor"
                        else -> "unknown" to "Chưa phân loại"
                    }
                },
                denominator = denominator
            )
        } else {
            emptyList()
        }

        val byDateCounts = rows
            .filter { it.firstWorkDate.isNotBlank() }
            .groupingBy { it.firstWorkDate.trim() }
            .eachCount()
        val hiringSummary = WorkReportsContract.computeHiringDaySummary(byDateCounts, rows.size)

        val distinctProjectsInRows = rows.map { it.projectId }.filter { it.isNotBlank() }.distinct().size
        val projectCount = if (hasPresetFilter) {
            distinctProjectsInRows
        } else {
            maxOf(
                distinctProjectsInRows,
                teamPage?.summary?.projectCount ?: 0,
                managedPage?.summary?.projectCount ?: 0,
                recruitedPage?.summary?.projectCount ?: 0
            )
        }
        val distinctRecruitersInRows = rows.map { it.recruiterId }.filter { it.isNotBlank() }.distinct().size
        val recruiterCount = if (hasPresetFilter) {
            distinctRecruitersInRows
        } else {
            maxOf(
                distinctRecruitersInRows,
                teamPage?.summary?.recruiterCount ?: 0,
                managedPage?.summary?.recruiterCount ?: 0,
                recruitedPage?.summary?.recruiterCount ?: 0
            )
        }
        val asOfDate = teamPage?.authorizationDate?.ifBlank { null }
            ?: managedPage?.authorizationDate?.ifBlank { null }
            ?: recruitedPage?.authorizationDate?.ifBlank { null }
            ?: DirectEntryContract.todayIsoInHcm()

        val teamGrants = actor.scopes
            .filter { it.kind == "team" && !it.reference.isNullOrBlank() }
            .mapNotNull { it.reference?.trim() }
            .distinct()
        val grantedTeamNames = teamGrants.mapNotNull { ref ->
            recruiterMap.values
                .firstOrNull { it.teamId == ref && !it.teamDisplayName.isNullOrBlank() }
                ?.teamDisplayName
                ?.trim()
        }.distinct()

        val scopeDescription = if (isTeamActor) {
            when {
                grantedTeamNames.size == 1 && (managedPage?.summary?.totalWorkers ?: 0) == 0 ->
                    grantedTeamNames.first()
                grantedTeamNames.isNotEmpty() ->
                    "${grantedTeamNames.joinToString(", ")} & dự án phụ trách"
                else -> "Nhóm & dự án phụ trách"
            }
        } else {
            "Cá nhân & dự án phụ trách"
        }

        val filteredManagedTotal = managedPage?.let {
            if (hasPresetFilter) filterWorkersByDateRange(it.items, presetFrom, presetTo).size else it.summary.totalWorkers
        }
        val filteredRecruitedTotal = recruitedPage?.let {
            if (hasPresetFilter) filterWorkersByDateRange(it.items, presetFrom, presetTo).size else it.summary.totalWorkers
        }
        val filteredTeamTotal = teamPage?.let {
            if (hasPresetFilter) filterWorkersByDateRange(it.items, presetFrom, presetTo).size else it.summary.totalWorkers
        }

        return GeneralOverviewSnapshot(
            asOfDate = asOfDate,
            scopeDescription = scopeDescription,
            totalProfiles = totalProfiles,
            workingCount = workingCount,
            waitingCount = waitingCount,
            leftCount = leftCount,
            audienceKind = if (isTeamActor) "team" else "own",
            isPeriodFiltered = hasPresetFilter,
            workingRatePct = workingRatePct,
            placementRatePct = null,
            projectCount = projectCount,
            recruiterCount = recruiterCount,
            managedTotal = filteredManagedTotal,
            recruitedTotal = filteredRecruitedTotal,
            teamTotal = filteredTeamTotal,
            activeHiringDays = hiringSummary.activeHiringDays,
            avgPerActiveDay = hiringSummary.avgPerActiveDay,
            peakDailyCount = hiringSummary.peakDailyCount,
            peakDateIso = hiringSummary.peakDateIso,
            leadingProject = leadingProject,
            byRecruiter = byRecruiter,
            byProject = byProject,
            bySecondaryGroup = byLaborType,
            secondaryGroupTitle = "Cơ cấu theo loại hình lao động",
            byProvider = byProvider,
            periodFromDate = if (hasPresetFilter) presetFrom else null,
            periodToDate = if (hasPresetFilter) presetTo else null,
            periodNewEpisodes = if (hasPresetFilter) rows.size else null,
            periodOnInflow = if (hasPresetFilter) workingCount else null,
            periodOffInflow = if (hasPresetFilter) leftCount else null
        )
    }

    fun selectDashboardTab(
        tabKey: String,
        actor: AppActor? = currentActor.value
    ) {
        val normalized = if (tabKey == "team") "team" else "overview"
        _dashboardSelectedTabKey.value = normalized
        if (normalized == "team" && _teamReport.value == null && !_teamReportLoading.value) {
            ensureActiveTeamReportLoaded(actor)
        }
    }

    private fun ensureActiveTeamReportLoaded(actor: AppActor? = currentActor.value) {
        val targetActor = resolveSessionActor(actor) ?: return
        if (!targetActor.hasScopeKind("all") && !targetActor.hasScopeKind("team")) return
        val (effectiveFrom, effectiveTo) = WorkReportsContract.resolveDatePresetRange(_dashboardDatePreset.value)
        val hasPresetFilter = !effectiveFrom.isNullOrBlank() || !effectiveTo.isNullOrBlank()

        if (targetActor.canViewDeepWorkforceReport()) {
            val normalizedTeams = _teamScopeOptions.value
            val prevReport = _teamReport.value
            val targetPrevKey = prevReport?.bucketKey ?: lastSelectedTeamBucketKey
            val matchedExistingBucket = if (!targetPrevKey.isNullOrBlank()) {
                normalizedTeams.firstOrNull { b ->
                    b.key == targetPrevKey ||
                        (prevReport != null && b.display == prevReport.bucketDisplay) ||
                        runCatching { WorkReportsContract.encodeTeamBucketKey(b.key) == targetPrevKey }
                            .getOrDefault(false)
                }
            } else {
                null
            }
            val targetBucket = matchedExistingBucket
                ?: normalizedTeams.firstOrNull { it.key != "unknown" && it.key != "__system_vendor__" }
                ?: normalizedTeams.firstOrNull { it.key != "unknown" }
                ?: normalizedTeams.firstOrNull()
            if (targetBucket != null) {
                loadTeamReport(targetBucket.key, effectiveFrom, effectiveTo, actorOverride = targetActor)
            }
            return
        }

        val recruiterMap = _catalog.value?.recruiters.orEmpty().associateBy { it.recruiterId }
        val teamGrants = targetActor.scopes
            .filter { it.kind == "team" && !it.reference.isNullOrBlank() }
            .mapNotNull { it.reference?.trim() }
            .distinct()
        val cachedAllTimeTeam = cachedScopedOverviewAllTime
            ?.takeIf { it.actorUserId.equals(targetActor.appUserId, ignoreCase = true) && it.isCompleteAllTime }
            ?.teamPage
        val teamWorkersSource = cachedAllTimeTeam?.items ?: cachedTeamScopeWorkers
        val totalSummary = cachedAllTimeTeam?.summary?.totalWorkers ?: cachedTeamTotalSummary
        cachedTeamScopeWorkers = teamWorkersSource
        cachedTeamTotalSummary = totalSummary

        when {
            teamGrants.isEmpty() -> {
                _teamScopeOptions.value = emptyList()
                val filteredTeamRows = filterWorkersByDateRange(teamWorkersSource, effectiveFrom, effectiveTo)
                _teamReportError.value = null
                _teamReport.value = WorkReportsContract.buildTeamReportFromWorkerRows(
                    bucketKey = "grant:team",
                    bucketDisplay = "Nhóm của tôi",
                    rows = filteredTeamRows,
                    recruiterCatalogById = recruiterMap,
                    totalWorkersOverride = if (hasPresetFilter) null else totalSummary
                )
            }

            teamGrants.all { teamGrantUuidRegex.matches(it) } -> {
                val grantSnapshots = teamGrants.map { ref ->
                    buildGrantedTeamSnapshotFromCache(
                        actor = targetActor,
                        teamRef = ref,
                        fromDate = effectiveFrom,
                        toDate = effectiveTo,
                        sourceWorkers = teamWorkersSource,
                        totalSummaryOverride = totalSummary
                    )
                }
                _teamScopeOptions.value = if (grantSnapshots.size > 1) {
                    grantSnapshots.map { snap ->
                        BiBucketItem(
                            key = snap.bucketKey,
                            display = snap.bucketDisplay,
                            count = snap.totalRecruited,
                            sharePct = 100f
                        )
                    }
                } else {
                    emptyList()
                }
                val existingKey = _teamReport.value?.bucketKey ?: lastSelectedTeamBucketKey
                val chosenSnap = grantSnapshots.firstOrNull { it.bucketKey == existingKey }
                    ?: grantSnapshots.first()
                lastSelectedTeamBucketKey = chosenSnap.bucketKey
                _teamReportError.value = null
                _teamReport.value = chosenSnap
            }

            else -> {
                val selectedGrant = teamGrants.first()
                _teamScopeOptions.value = if (teamGrants.size > 1) {
                    teamGrants.map { ref ->
                        BiBucketItem(
                            key = ref,
                            display = ref,
                            count = 0,
                            sharePct = 0f
                        )
                    }
                } else {
                    emptyList()
                }
                loadTeamReport(
                    bucketKeyOrTeamCode = selectedGrant,
                    fromDate = effectiveFrom,
                    toDate = effectiveTo,
                    fallbackToTeamCacheOnError = teamWorkersSource.isNotEmpty(),
                    actorOverride = targetActor
                )
            }
        }
    }

    fun selectDashboardDatePreset(
        preset: DashboardDatePreset,
        actor: AppActor? = currentActor.value
    ) {
        if (_dashboardDatePreset.value == preset &&
            _generalOverview.value != null &&
            _generalOverviewError.value == null
        ) {
            return
        }
        val presetChanged = _dashboardDatePreset.value != preset
        if (presetChanged) {
            _teamReport.value?.bucketKey?.let { lastSelectedTeamBucketKey = it }
            _teamReport.value = null
            _teamReportError.value = null
            _generalOverviewError.value = null
            pendingDashboardActionTag = "preset"
        }
        _dashboardDatePreset.value = preset
        refreshDashboardData(actor = actor, forceRefresh = false, clearOverviewBeforeFetch = presetChanged)
    }

    fun refreshDashboardData(
        actor: AppActor? = currentActor.value,
        forceRefresh: Boolean = false
    ) {
        refreshDashboardData(actor = actor, forceRefresh = forceRefresh, clearOverviewBeforeFetch = false)
    }

    private fun refreshDashboardData(
        actor: AppActor?,
        forceRefresh: Boolean,
        clearOverviewBeforeFetch: Boolean
    ) {
        val resolvedActor = actor ?: return
        val actionTag = if (forceRefresh) "refresh" else pendingDashboardActionTag.ifBlank { "open" }
        pendingDashboardActionTag = "open"
        val preset = _dashboardDatePreset.value
        val (presetFrom, presetTo) = WorkReportsContract.resolveDatePresetRange(preset)

        if (forceRefresh) {
            cachedScopedOverviewAllTime = null
            overviewEndpointUnavailableForHost = null
            workforceDeepJob?.cancel()
            scopedOverviewJob?.cancel()
            teamReportJob?.cancel()
        }

        val allowedWorkerScopes = resolvedActor.safeAllowedWorkerTabs
            .filter { it in DirectEntryContract.ALLOWED_WORKER_SCOPES }
            .toSet()

        // Fast path: filter in-memory when complete ALL_TIME scoped pages are already cached for this actor & host
        val fullCache = cachedScopedOverviewAllTime
        if (!forceRefresh &&
            !resolvedActor.canViewDeepWorkforceReport() &&
            fullCache != null &&
            fullCache.isCompleteAllTime &&
            fullCache.actorUserId.equals(resolvedActor.appUserId, ignoreCase = true) &&
            fullCache.allowedScopes == allowedWorkerScopes
        ) {
            val startedAtMs = monotonicNowMs()
            _workforceDeep.value = null
            _workforceError.value = null
            _generalOverviewError.value = null
            _generalOverviewLoading.value = false
            val snapshot = buildScopedOverviewSnapshot(
                actor = resolvedActor,
                teamPage = fullCache.teamPage,
                managedPage = fullCache.managedPage,
                recruitedPage = fullCache.recruitedPage,
                presetFrom = presetFrom,
                presetTo = presetTo
            )
            if (resolvedActor.hasScopeKind("team")) {
                cachedTeamScopeWorkers = fullCache.teamPage?.items.orEmpty()
                cachedTeamTotalSummary = fullCache.teamPage?.summary?.totalWorkers ?: cachedTeamScopeWorkers.size
            }
            _generalOverview.value = snapshot
            recordDashboardTelemetry(
                DashboardOverviewTelemetry(
                    action = actionTag,
                    presetKey = preset.key,
                    audienceKind = snapshot.audienceKind,
                    dataSource = "scoped_ram_cache",
                    httpRequestCount = 0,
                    pagesLoaded = 0,
                    hitPageCap = false,
                    primaryReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L)
                )
            )
            if (_dashboardSelectedTabKey.value == "team") {
                ensureActiveTeamReportLoaded(resolvedActor)
            }
            return
        }

        if (clearOverviewBeforeFetch) {
            _generalOverview.value = null
        }

        val startedAtMs = monotonicNowMs()
        launchDeduplicatedSessionJob(
            key = "reporting_overview:${preset.key}",
            actorOverride = resolvedActor,
            force = forceRefresh
        ) { targetActor, gen ->
            val currentHost = repository.resolveEffectiveServerUrl()
            var handedOffToFallback = false
            _generalOverviewLoading.value = true
            _generalOverviewError.value = null
            _workforceError.value = null
            try {
                if (overviewEndpointUnavailableForHost != currentHost) {
                    when (
                        val outcome = repository.workReportsAndReportingService.fetchReportingOverview(
                            fromDate = presetFrom,
                            toDate = presetTo
                        )
                    ) {
                        is ReportingOverviewFetchOutcome.Ready -> {
                            if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                            val res = outcome.result
                            _workforceDeep.value = null
                            if (res.teamBuckets.isNotEmpty()) {
                                val normalizedBuckets = cachedAdminTeamCodeMap
                                    ?.let { normalizeTeamBucketsWithMap(res.teamBuckets, it) }
                                    ?: res.teamBuckets
                                _teamScopeOptions.value = normalizedBuckets
                            }
                            _generalOverview.value = res.snapshot
                            _generalOverviewLoading.value = false
                            recordDashboardTelemetry(
                                DashboardOverviewTelemetry(
                                    action = actionTag,
                                    presetKey = preset.key,
                                    audienceKind = res.snapshot.audienceKind,
                                    dataSource = "overview_api",
                                    httpRequestCount = 1,
                                    pagesLoaded = 1,
                                    hitPageCap = false,
                                    primaryReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L)
                                )
                            )
                            if (_dashboardSelectedTabKey.value == "team") {
                                ensureActiveTeamReportLoaded(targetActor)
                            }
                            return@launchDeduplicatedSessionJob
                        }

                        ReportingOverviewFetchOutcome.NotAvailable -> {
                            if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                            overviewEndpointUnavailableForHost = currentHost
                            handedOffToFallback = true
                            dispatchLegacyDashboardOverview(
                                actor = targetActor,
                                fromDate = presetFrom,
                                toDate = presetTo,
                                presetKey = preset.key,
                                actionTag = actionTag,
                                startedAtMs = startedAtMs,
                                priorHttpRequests = 1,
                                overviewFallback404 = true
                            )
                            return@launchDeduplicatedSessionJob
                        }
                    }
                } else {
                    handedOffToFallback = true
                    dispatchLegacyDashboardOverview(
                        actor = targetActor,
                        fromDate = presetFrom,
                        toDate = presetTo,
                        presetKey = preset.key,
                        actionTag = actionTag,
                        startedAtMs = startedAtMs,
                        priorHttpRequests = 0,
                        overviewFallback404 = false
                    )
                    return@launchDeduplicatedSessionJob
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                if (e.kind == BackendFailureKind.FORBIDDEN) {
                    // Fail closed when server revokes reporting permission — never fall back to legacy workers/deep calls
                    cachedScopedOverviewAllTime = null
                    _workforceDeep.value = null
                    _teamReport.value = null
                    _generalOverview.value = null
                }
                _generalOverviewError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _generalOverviewError.value = e.message ?: "Không thể tải báo cáo tổng quát từ máy chủ."
            } finally {
                if (!handedOffToFallback && isSessionValid(gen, targetActor.appUserId)) {
                    _generalOverviewLoading.value = false
                }
            }
        }
    }

    private fun dispatchLegacyDashboardOverview(
        actor: AppActor,
        fromDate: String?,
        toDate: String?,
        presetKey: String,
        actionTag: String,
        startedAtMs: Long,
        priorHttpRequests: Int,
        overviewFallback404: Boolean
    ) {
        if (actor.canViewDeepWorkforceReport()) {
            refreshWorkforceDeepInternal(
                actor = actor,
                fromDate = fromDate,
                toDate = toDate,
                presetKey = presetKey,
                actionTag = actionTag,
                startedAtMs = startedAtMs,
                priorHttpRequests = priorHttpRequests,
                overviewFallback404 = overviewFallback404
            )
        } else {
            _workforceDeep.value = null
            _workforceError.value = null
            refreshScopedGeneralOverview(
                actor = actor,
                actionTag = actionTag,
                startedAtMs = startedAtMs,
                priorHttpRequests = priorHttpRequests,
                overviewFallback404 = overviewFallback404
            )
        }
    }

    fun refreshWorkforceDeep(fromDate: String? = null, toDate: String? = null) {
        val actor = currentActor.value ?: return
        if (!actor.canViewDeepWorkforceReport()) {
            refreshScopedGeneralOverview(actor)
            return
        }
        val (effectiveFrom, effectiveTo) = if (fromDate != null || toDate != null) {
            fromDate to toDate
        } else {
            WorkReportsContract.resolveDatePresetRange(_dashboardDatePreset.value)
        }
        refreshWorkforceDeepInternal(
            actor = actor,
            fromDate = effectiveFrom,
            toDate = effectiveTo,
            presetKey = _dashboardDatePreset.value.key,
            actionTag = "refresh",
            startedAtMs = monotonicNowMs(),
            priorHttpRequests = 0,
            overviewFallback404 = false
        )
    }

    private fun refreshWorkforceDeepInternal(
        actor: AppActor,
        fromDate: String?,
        toDate: String?,
        presetKey: String,
        actionTag: String,
        startedAtMs: Long,
        priorHttpRequests: Int,
        overviewFallback404: Boolean
    ) {
        val dedupeKey = "workforce_deep:${fromDate.orEmpty()}:${toDate.orEmpty()}"
        workforceDeepJob = launchDeduplicatedSessionJob(
            key = dedupeKey,
            actorOverride = actor
        ) { targetActor, gen ->
            _workforceLoading.value = true
            _workforceError.value = null
            _generalOverviewLoading.value = true
            _generalOverviewError.value = null
            try {
                // Do not block workforce-deep on /api/admin/catalog/teams; resolve catalog lazily on Theo nhóm tab.
                val existingCodeMap = cachedAdminTeamCodeMap
                val rawMetrics = repository.workReportsAndReportingService.fetchWorkforceDeep(
                    fromDate = fromDate,
                    toDate = toDate
                )
                val primaryHttpCount = priorHttpRequests + 1
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                val normalizedTeams = existingCodeMap
                    ?.let { normalizeTeamBucketsWithMap(rawMetrics.byTeam, it) }
                    ?: rawMetrics.byTeam
                val codeMap = existingCodeMap.orEmpty()
                val metrics = rawMetrics.copy(byTeam = normalizedTeams)
                _workforceDeep.value = metrics
                _teamScopeOptions.value = normalizedTeams

                val hasDateFilter = !fromDate.isNullOrBlank() || !toDate.isNullOrBlank()
                val closingWorkingRatePct = if (metrics.eligibleEpisodeTotal > 0) {
                    ((metrics.onCount.toDouble() / metrics.eligibleEpisodeTotal.toDouble()) * 1000.0)
                        .roundToInt() / 10f
                } else {
                    null
                }

                if (!hasDateFilter) {
                    val leadingProject = metrics.byProject.firstOrNull { it.key != "unknown" }
                        ?: metrics.byProject.firstOrNull()
                    val resolvedProjectCount = metrics.totalProjectCount.takeIf { it > 0 }
                        ?: metrics.byProject.count { it.key != "unknown" }.coerceAtLeast(metrics.byProject.size)

                    _generalOverview.value = GeneralOverviewSnapshot(
                        asOfDate = metrics.asOfDate,
                        scopeDescription = "Toàn hệ thống",
                        totalProfiles = metrics.eligibleEpisodeTotal,
                        workingCount = metrics.onCount,
                        waitingCount = metrics.unconfirmedCount,
                        leftCount = metrics.offCount,
                        audienceKind = "all",
                        isPeriodFiltered = false,
                        workingRatePct = closingWorkingRatePct,
                        placementRatePct = metrics.placementRatePct,
                        retention7dPct = metrics.retention7dPct,
                        retention30dPct = metrics.retention30dPct,
                        projectCount = resolvedProjectCount,
                        recruiterCount = metrics.byRecruiter.count { it.key != "unknown" }.coerceAtLeast(metrics.byRecruiter.size),
                        leadingProject = leadingProject,
                        byRecruiter = metrics.byRecruiter.take(10),
                        byProject = metrics.byProject.take(10),
                        bySecondaryGroup = normalizedTeams.take(10),
                        secondaryGroupTitle = "Cơ cấu theo nhóm tuyển dụng",
                        byProvider = metrics.byProvider.take(6),
                        periodFromDate = metrics.periodFromDate,
                        periodToDate = metrics.periodToDate,
                        periodNewEpisodes = metrics.periodNewEpisodes,
                        periodOnInflow = metrics.periodOnInflow,
                        periodOffInflow = metrics.periodOffInflow,
                        periodNetOnChange = metrics.periodNetOnChange
                    )
                    _generalOverviewLoading.value = false
                    recordDashboardTelemetry(
                        DashboardOverviewTelemetry(
                            action = actionTag,
                            presetKey = presetKey,
                            audienceKind = "all",
                            dataSource = "workforce_deep",
                            httpRequestCount = primaryHttpCount,
                            pagesLoaded = 1,
                            hitPageCap = false,
                            primaryReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L),
                            overviewFallback404 = overviewFallback404
                        )
                    )
                } else {
                    // Phase 1: immediately render period KPIs from workforce-deep without blocking on N_teams + 1 team-report requests
                    val phase1Snapshot = GeneralOverviewSnapshot(
                        asOfDate = metrics.asOfDate,
                        scopeDescription = "Toàn hệ thống",
                        totalProfiles = metrics.periodNewEpisodes ?: 0,
                        workingCount = metrics.periodOnInflow ?: 0,
                        waitingCount = metrics.periodWaitingInflow ?: 0,
                        leftCount = metrics.periodOffInflow ?: 0,
                        audienceKind = "all",
                        isPeriodFiltered = true,
                        workingRatePct = closingWorkingRatePct,
                        placementRatePct = metrics.placementRatePct,
                        retention7dPct = metrics.retention7dPct,
                        retention30dPct = metrics.retention30dPct,
                        closingTotalProfiles = metrics.eligibleEpisodeTotal,
                        closingWorkingCount = metrics.onCount,
                        closingWaitingCount = metrics.unconfirmedCount,
                        closingLeftCount = metrics.offCount,
                        projectCount = metrics.totalProjectCount.takeIf { it > 0 }
                            ?: metrics.byProject.count { it.key != "unknown" },
                        recruiterCount = metrics.byRecruiter.count { it.key != "unknown" },
                        bySecondaryGroup = normalizedTeams.take(10),
                        secondaryGroupTitle = "Cơ cấu theo nhóm tuyển dụng",
                        periodFromDate = fromDate ?: metrics.periodFromDate,
                        periodToDate = toDate ?: metrics.periodToDate,
                        periodNewEpisodes = metrics.periodNewEpisodes,
                        periodOnInflow = metrics.periodOnInflow,
                        periodOffInflow = metrics.periodOffInflow,
                        periodNetOnChange = metrics.periodNetOnChange
                    )
                    _generalOverview.value = phase1Snapshot
                    _generalOverviewLoading.value = false
                    val phase1ReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L)
                    recordDashboardTelemetry(
                        DashboardOverviewTelemetry(
                            action = actionTag,
                            presetKey = presetKey,
                            audienceKind = "all",
                            dataSource = "workforce_deep",
                            httpRequestCount = primaryHttpCount,
                            pagesLoaded = 1,
                            hitPageCap = false,
                            primaryReadyMs = phase1ReadyMs,
                            overviewFallback404 = overviewFallback404
                        )
                    )

                    // Phase 2: enrich period breakdowns and hiring pace from team-report buckets
                    val secondaryRequests = java.util.concurrent.atomic.AtomicInteger(0)
                    val periodAgg = repository.workReportsAndReportingService
                        .fetchAggregatedPeriodRecruitmentForAllScope(
                            teamBuckets = normalizedTeams,
                            knownTeamCodeMap = codeMap,
                            fromDate = fromDate,
                            toDate = toDate,
                            onHttpRequest = { secondaryRequests.incrementAndGet() }
                        )
                    if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                    val periodByProject = periodAgg?.byProject.orEmpty()
                    val periodByRecruiter = periodAgg?.byRecruiter.orEmpty()
                    val periodByTeam = periodAgg?.byTeam.orEmpty()
                    val periodByProvider = periodAgg?.byProvider.orEmpty()
                    val leadingPeriodProject = periodByProject.firstOrNull { it.key != "unknown" }
                        ?: periodByProject.firstOrNull()

                    if (periodAgg != null) {
                        _workforceDeep.value = metrics.copy(
                            byProject = periodByProject.take(20),
                            byRecruiter = periodByRecruiter.take(20),
                            byTeam = periodByTeam.ifEmpty { normalizedTeams },
                            byProvider = periodByProvider.ifEmpty { metrics.byProvider },
                            projectHasMore = false,
                            projectNextCursor = null,
                            totalProjectCount = periodByProject.count { it.key != "unknown" && it.count > 0 }
                        )
                    }

                    _generalOverview.value = phase1Snapshot.copy(
                        totalProfiles = metrics.periodNewEpisodes ?: periodAgg?.totalRecruited ?: 0,
                        projectCount = periodByProject.count { it.key != "unknown" && it.count > 0 },
                        recruiterCount = periodByRecruiter.count { it.key != "unknown" && it.count > 0 },
                        activeHiringDays = periodAgg?.hiringSummary?.activeHiringDays ?: 0,
                        avgPerActiveDay = periodAgg?.hiringSummary?.avgPerActiveDay,
                        peakDailyCount = periodAgg?.hiringSummary?.peakDailyCount,
                        peakDateIso = periodAgg?.hiringSummary?.peakDateIso,
                        leadingProject = leadingPeriodProject,
                        byRecruiter = periodByRecruiter.take(10),
                        byProject = periodByProject.take(10),
                        bySecondaryGroup = periodByTeam.take(10),
                        byProvider = periodByProvider.take(6)
                    )
                    val secReqCount = secondaryRequests.get()
                    recordDashboardTelemetry(
                        DashboardOverviewTelemetry(
                            action = actionTag,
                            presetKey = presetKey,
                            audienceKind = "all",
                            dataSource = "workforce_deep",
                            httpRequestCount = primaryHttpCount,
                            pagesLoaded = 1,
                            hitPageCap = false,
                            primaryReadyMs = phase1ReadyMs,
                            secondaryReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L),
                            secondaryHttpRequestCount = secReqCount,
                            overviewFallback404 = overviewFallback404
                        )
                    )
                }

                // Lazy-load Theo nhóm only when user is actively on tab Theo nhóm
                if (_dashboardSelectedTabKey.value == "team") {
                    ensureActiveTeamReportLoaded(targetActor)
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                if (e.kind == BackendFailureKind.FORBIDDEN) {
                    _workforceError.value = e.message
                    refreshScopedGeneralOverview(
                        actor = targetActor,
                        actionTag = actionTag,
                        startedAtMs = startedAtMs,
                        priorHttpRequests = priorHttpRequests + 1,
                        overviewFallback404 = overviewFallback404
                    )
                } else {
                    _workforceError.value = e.message
                    _generalOverviewError.value = e.message
                    _generalOverviewLoading.value = false
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                val msg = e.message ?: "Không thể tải báo cáo lực lượng lao động."
                _workforceError.value = msg
                _generalOverviewError.value = msg
                _generalOverviewLoading.value = false
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _workforceLoading.value = false
                }
            }
        }
    }

    private fun refreshScopedGeneralOverview(
        actor: AppActor,
        actionTag: String = "open",
        startedAtMs: Long = monotonicNowMs(),
        priorHttpRequests: Int = 0,
        overviewFallback404: Boolean = false
    ) {
        val isTeamActor = actor.hasScopeKind("team")
        val preset = _dashboardDatePreset.value
        val presetKey = preset.key
        scopedOverviewJob = launchDeduplicatedSessionJob(
            key = "scoped_overview:$presetKey",
            actorOverride = actor
        ) { targetActor, gen ->
            _generalOverviewLoading.value = true
            _generalOverviewError.value = null
            if (!isTeamActor) {
                _teamReport.value = null
                _teamScopeOptions.value = emptyList()
                cachedTeamScopeWorkers = emptyList()
                cachedTeamTotalSummary = 0
            } else if (_dashboardSelectedTabKey.value == "team") {
                _teamReportLoading.value = true
                _teamReportError.value = null
            }
            try {
                val (presetFrom, presetTo) = WorkReportsContract.resolveDatePresetRange(preset)
                val hasPresetFilter = !presetFrom.isNullOrBlank() || !presetTo.isNullOrBlank()
                val allowedWorkerScopes = targetActor.safeAllowedWorkerTabs
                    .filter { it in DirectEntryContract.ALLOWED_WORKER_SCOPES }
                    .toSet()

                var firstError: Exception? = null
                var httpRequestCount = priorHttpRequests
                var totalPagesLoaded = 0
                var anyHitPageCap = false
                var allComplete = true

                suspend fun fetchAllScopePagesOrNull(
                    scopeName: String,
                    maxPages: Int = 10
                ): PaginatedScopeWorkers? {
                    if (scopeName !in allowedWorkerScopes) return null
                    return try {
                        httpRequestCount += 1
                        val firstPage = repository.directEntryService.listWorkers(
                            scope = scopeName,
                            cursor = null,
                            pageSize = 100,
                            firstWorkDateFrom = if (hasPresetFilter) presetFrom else null,
                            firstWorkDateTo = if (hasPresetFilter) presetTo else null
                        )
                        val deduped = linkedMapOf<String, WorkerProfileEntity>()
                        firstPage.items.forEach { deduped.putIfAbsent(it.entryId, it) }
                        var hasMore = firstPage.hasMore
                        var nextCursor = firstPage.nextCursor
                        val seenCursors = mutableSetOf<String>()
                        var pagesLoaded = 1
                        var midPaginationError = false
                        while (hasMore && !nextCursor.isNullOrBlank() && pagesLoaded < maxPages && seenCursors.add(nextCursor)) {
                            httpRequestCount += 1
                            val page = try {
                                repository.directEntryService.listWorkers(
                                    scope = scopeName,
                                    cursor = nextCursor,
                                    pageSize = 100,
                                    firstWorkDateFrom = if (hasPresetFilter) presetFrom else null,
                                    firstWorkDateTo = if (hasPresetFilter) presetTo else null
                                )
                            } catch (err: Exception) {
                                err.rethrowIfCancelled()
                                midPaginationError = true
                                break
                            }
                            page.items.forEach { deduped.putIfAbsent(it.entryId, it) }
                            hasMore = page.hasMore
                            nextCursor = page.nextCursor
                            pagesLoaded += 1
                        }
                        val hitCap = hasMore && !nextCursor.isNullOrBlank() && pagesLoaded >= maxPages
                        val isComplete = !hasMore && !midPaginationError
                        totalPagesLoaded += pagesLoaded
                        if (hitCap) anyHitPageCap = true
                        if (!isComplete) allComplete = false
                        PaginatedScopeWorkers(
                            items = deduped.values.toList(),
                            summary = firstPage.summary,
                            authorizationDate = firstPage.authorizationDate,
                            pagesLoaded = pagesLoaded,
                            hitPageCap = hitCap,
                            isComplete = isComplete
                        )
                    } catch (err: BackendApiException) {
                        if (err.kind != BackendFailureKind.FORBIDDEN) {
                            if (firstError == null) firstError = err
                            allComplete = false
                        }
                        null
                    } catch (err: Exception) {
                        err.rethrowIfCancelled()
                        if (firstError == null) firstError = err
                        allComplete = false
                        null
                    }
                }

                val teamPage = if (isTeamActor && "team" in allowedWorkerScopes) fetchAllScopePagesOrNull("team") else null
                val managedPage = if ("managed" in allowedWorkerScopes) fetchAllScopePagesOrNull("managed") else null
                val recruitedPage = if ("recruited" in allowedWorkerScopes) fetchAllScopePagesOrNull("recruited") else null

                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                if (teamPage == null && managedPage == null && recruitedPage == null && firstError != null) {
                    throw firstError!!
                }

                val snapshot = buildScopedOverviewSnapshot(
                    actor = targetActor,
                    teamPage = teamPage,
                    managedPage = managedPage,
                    recruitedPage = recruitedPage,
                    presetFrom = presetFrom,
                    presetTo = presetTo
                )
                _generalOverview.value = snapshot
                _generalOverviewLoading.value = false

                if (!hasPresetFilter && allComplete && firstError == null &&
                    listOfNotNull(teamPage, managedPage, recruitedPage).isNotEmpty()
                ) {
                    val resolvedHost = repository.resolveEffectiveServerUrl()
                    if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                    cachedScopedOverviewAllTime = ScopedOverviewFullCache(
                        actorUserId = targetActor.appUserId,
                        serverUrl = resolvedHost,
                        allowedScopes = allowedWorkerScopes,
                        teamPage = teamPage,
                        managedPage = managedPage,
                        recruitedPage = recruitedPage,
                        isCompleteAllTime = true
                    )
                }

                if (isTeamActor) {
                    cachedTeamScopeWorkers = teamPage?.items.orEmpty()
                    cachedTeamTotalSummary = teamPage?.summary?.totalWorkers ?: cachedTeamScopeWorkers.size
                }

                recordDashboardTelemetry(
                    DashboardOverviewTelemetry(
                        action = actionTag,
                        presetKey = presetKey,
                        audienceKind = snapshot.audienceKind,
                        dataSource = "scoped_workers",
                        httpRequestCount = httpRequestCount,
                        pagesLoaded = totalPagesLoaded,
                        hitPageCap = anyHitPageCap,
                        primaryReadyMs = (monotonicNowMs() - startedAtMs).coerceAtLeast(0L),
                        overviewFallback404 = overviewFallback404
                    )
                )

                // Lazy-load Theo nhóm only when user is actively on tab Theo nhóm
                if (isTeamActor && _dashboardSelectedTabKey.value == "team") {
                    ensureActiveTeamReportLoaded(targetActor)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                val msg = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể tải báo cáo tổng quát từ máy chủ."
                _generalOverviewError.value = msg
                if (isTeamActor && _dashboardSelectedTabKey.value == "team" && _teamReport.value == null) {
                    _teamReportError.value = msg
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _generalOverviewLoading.value = false
                    if (isTeamActor) {
                        _teamReportLoading.value = false
                    }
                }
            }
        }
    }

    fun loadMoreWorkforceProjects() {
        val current = _workforceDeep.value ?: return
        val cursor = current.projectNextCursor ?: return
        if (!current.projectHasMore || _workforceLoading.value) return
        val (presetFrom, presetTo) = WorkReportsContract.resolveDatePresetRange(_dashboardDatePreset.value)
        viewModelScope.launch {
            _workforceLoading.value = true
            try {
                val (moreRows, hasMore, nextCursor) = repository.workReportsAndReportingService
                    .fetchWorkforceProjectPage(
                        cursor = cursor,
                        eligibleTotal = current.eligibleEpisodeTotal,
                        fromDate = presetFrom,
                        toDate = presetTo
                    )
                _workforceDeep.value = current.copy(
                    byProject = current.byProject + moreRows,
                    projectHasMore = hasMore,
                    projectNextCursor = nextCursor
                )
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải thêm danh sách dự án.",
                    isError = true
                )
            } finally {
                _workforceLoading.value = false
            }
        }
    }

    fun loadTeamReport(
        bucketKeyOrTeamCode: String,
        fromDate: String? = null,
        toDate: String? = null,
        fallbackToTeamCacheOnError: Boolean = false,
        actorOverride: AppActor? = null
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (!actor.hasScopeKind("all") && !actor.hasScopeKind("team")) return
        val trimmedKey = bucketKeyOrTeamCode.trim()
        if (trimmedKey.isEmpty()) return

        val (effectiveFrom, effectiveTo) = if (fromDate != null || toDate != null) {
            fromDate to toDate
        } else {
            WorkReportsContract.resolveDatePresetRange(_dashboardDatePreset.value)
        }
        val hasPresetFilter = !effectiveFrom.isNullOrBlank() || !effectiveTo.isNullOrBlank()

        if (trimmedKey.startsWith("grant:")) {
            val teamRef = trimmedKey.removePrefix("grant:").trim()
            val allowed = actor.scopes.any { scope ->
                scope.kind == "team" && (
                    scope.reference?.trim() == teamRef ||
                        (teamRef == "team" && scope.reference.isNullOrBlank())
                    )
            }
            if (!allowed) {
                _teamReportError.value = "Bạn không có quyền xem báo cáo của nhóm này."
                return
            }
            _teamReportError.value = null
            _teamReport.value = if (teamRef == "team") {
                val recruiterMap = _catalog.value?.recruiters.orEmpty().associateBy { it.recruiterId }
                val filteredRows = filterWorkersByDateRange(cachedTeamScopeWorkers, effectiveFrom, effectiveTo)
                WorkReportsContract.buildTeamReportFromWorkerRows(
                    bucketKey = "grant:team",
                    bucketDisplay = "Nhóm của tôi",
                    rows = filteredRows,
                    recruiterCatalogById = recruiterMap,
                    totalWorkersOverride = if (hasPresetFilter) null else cachedTeamTotalSummary
                )
            } else {
                buildGrantedTeamSnapshotFromCache(actor, teamRef, effectiveFrom, effectiveTo)
            }
            return
        }

        if (!actor.hasScopeKind("all")) {
            val grantedRefs = actor.scopes
                .filter { it.kind == "team" && !it.reference.isNullOrBlank() }
                .mapNotNull { it.reference?.trim() }
            val matchedUuidGrant = grantedRefs.firstOrNull { ref ->
                teamGrantUuidRegex.matches(ref) && (
                    ref == trimmedKey ||
                        runCatching { WorkReportsContract.encodeTeamBucketKey(ref) == trimmedKey }.getOrDefault(false)
                    )
            }
            if (matchedUuidGrant != null) {
                _teamReportError.value = null
                _teamReport.value = buildGrantedTeamSnapshotFromCache(actor, matchedUuidGrant, effectiveFrom, effectiveTo)
                return
            }
            val matchesGrantedCode = grantedRefs.isEmpty() || grantedRefs.any { ref ->
                ref == trimmedKey ||
                    runCatching { WorkReportsContract.encodeTeamBucketKey(ref) == trimmedKey }.getOrDefault(false)
            }
            if (!matchesGrantedCode) {
                _teamReport.value = null
                _teamReportError.value = "Bạn chỉ được xem báo cáo của nhóm mình quản lý."
                return
            }
        }

        val decodedRequested = WorkReportsContract.decodeTeamBucketCode(trimmedKey)
        val matchedBucketHint = _teamScopeOptions.value.firstOrNull { b ->
            b.key == trimmedKey ||
                WorkReportsContract.decodeTeamBucketCode(b.key).equals(decodedRequested, ignoreCase = true) ||
                runCatching { WorkReportsContract.encodeTeamBucketKey(b.key) == trimmedKey }.getOrDefault(false)
        }

        teamReportJob = launchDeduplicatedSessionJob(
            key = "team_report:$trimmedKey:${effectiveFrom.orEmpty()}:${effectiveTo.orEmpty()}",
            actorOverride = actor
        ) { targetActor, gen ->
            _teamReportLoading.value = true
            _teamReportError.value = null
            val teamLoadStartMs = monotonicNowMs()
            val teamHttpRequests = java.util.concurrent.atomic.AtomicInteger(0)
            try {
                if (cachedAdminTeamCodeMap == null &&
                    targetActor.hasScopeKind("all") &&
                    (targetActor.hasCapability("catalog_master_manage") ||
                        targetActor.hasCapability("team_master_manage"))
                ) {
                    val loadedMap = repository.workReportsAndReportingService.fetchAdminTeamCodeMap(
                        onHttpRequest = { teamHttpRequests.incrementAndGet() }
                    )
                    if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                    cachedAdminTeamCodeMap = loadedMap
                    if (_teamScopeOptions.value.isNotEmpty()) {
                        _teamScopeOptions.value = normalizeTeamBucketsWithMap(_teamScopeOptions.value, loadedMap)
                    }
                }
                val snap = repository.workReportsAndReportingService.fetchTeamReport(
                    bucketKeyOrTeamCode = trimmedKey,
                    fromDate = effectiveFrom,
                    toDate = effectiveTo,
                    knownTeamCodeMap = cachedAdminTeamCodeMap.orEmpty(),
                    knownBucketHint = matchedBucketHint,
                    onHttpRequest = { teamHttpRequests.incrementAndGet() }
                )
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                val resolvedCanonicalCode = WorkReportsContract.decodeTeamBucketCode(snap.bucketKey)
                if (resolvedCanonicalCode.isNotBlank() && resolvedCanonicalCode != "unknown") {
                    val updatedMap = LinkedHashMap(cachedAdminTeamCodeMap.orEmpty())
                    updatedMap[resolvedCanonicalCode.lowercase(Locale.ROOT)] = resolvedCanonicalCode
                    cachedAdminTeamCodeMap = updatedMap
                }
                _teamReport.value = snap
                val existingTelemetry = _dashboardDebugTelemetry.value
                val secReqCount = teamHttpRequests.get()
                if (existingTelemetry != null && secReqCount > 0) {
                    recordDashboardTelemetry(
                        existingTelemetry.copy(
                            secondaryReadyMs = (monotonicNowMs() - teamLoadStartMs).coerceAtLeast(0L),
                            secondaryHttpRequestCount = secReqCount
                        )
                    )
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                if (fallbackToTeamCacheOnError && cachedTeamScopeWorkers.isNotEmpty()) {
                    _teamReport.value = buildGrantedTeamSnapshotFromCache(
                        actor = targetActor,
                        teamRef = trimmedKey,
                        fromDate = effectiveFrom,
                        toDate = effectiveTo
                    )
                } else {
                    _teamReport.value = null
                    _teamReportError.value = (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể tải báo cáo theo nhóm."
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _teamReportLoading.value = false
                }
            }
        }
    }

    fun loadMoreTeamDrillDown() {
        val current = _teamReport.value ?: return
        val cursor = current.nextCursor ?: return
        if (_teamReportLoading.value) return
        val (presetFrom, presetTo) = WorkReportsContract.resolveDatePresetRange(_dashboardDatePreset.value)
        _teamReportLoading.value = true
        viewModelScope.launch {
            try {
                val next = repository.workReportsAndReportingService.fetchTeamDrillDownPage(
                    bucketKeyOrTeamCode = current.bucketKey,
                    cursor = cursor,
                    fromDate = presetFrom,
                    toDate = presetTo
                )
                _teamReport.value = current.copy(
                    rows = current.rows + next.rows,
                    nextCursor = next.nextCursor
                )
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải thêm chi tiết nhóm.",
                    isError = true
                )
            } finally {
                _teamReportLoading.value = false
            }
        }
    }

    fun refreshDuplicateCccdReport(
        page: Int = _duplicatePage.value,
        managedOnly: Boolean = _duplicateManagedOnly.value,
        actor: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actor) ?: return
        val safePage = page.coerceIn(1, 1000)
        _duplicatePage.value = safePage
        _duplicateManagedOnly.value = managedOnly
        duplicateCccdJob = launchDeduplicatedSessionJob(
            key = "duplicate_cccd:$safePage:$managedOnly",
            actorOverride = resolvedActor
        ) { targetActor, gen ->
            _duplicateLoading.value = true
            _duplicateError.value = null
            try {
                val report = repository.workReportsAndReportingService.fetchDuplicateCccdReport(
                    page = safePage,
                    pageSize = 25,
                    managedOnly = managedOnly
                )
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _duplicateGroups.value = report.groups
                _duplicatePage.value = report.page
                _duplicateHasMore.value = report.hasMore
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _duplicateGroups.value = emptyList()
                _duplicateHasMore.value = false
                _duplicateError.value = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể tải danh sách cảnh báo CCCD trùng."
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _duplicateLoading.value = false
                }
            }
        }
    }

    fun selfWithdrawDuplicateEpisode(
        entryId: String,
        expectedVersion: Int,
        reason: String? = null
    ) {
        if (_duplicateLoading.value) return
        val sessionGuard = captureMutationSessionGuard()
        viewModelScope.launch {
            try {
                repository.workReportsAndReportingService.selfWithdrawDuplicateCccd(
                    entryId = entryId,
                    expectedEntryVersion = expectedVersion,
                    reason = reason
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner("Đã rút hồ sơ trùng CCCD thành công.")
                refreshDuplicateCccdReport(page = _duplicatePage.value, managedOnly = _duplicateManagedOnly.value)
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(e.message, isError = true)
                if (e.kind == BackendFailureKind.CONFLICT || e.kind == BackendFailureKind.NOT_FOUND) {
                    refreshDuplicateCccdReport(page = _duplicatePage.value, managedOnly = _duplicateManagedOnly.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(e.message ?: "Không thể rút hồ sơ trùng CCCD.", isError = true)
            }
        }
    }

    fun clearCccdReviewMutationError() {
        _cccdReviewMutationError.value = null
    }

    fun refreshCccdReviewQueue(
        statusFilter: String = _cccdReviewStatusFilter.value,
        offset: Int = _cccdReviewOffset.value,
        limit: Int = 25
    ) {
        val safeStatus = statusFilter.trim().uppercase(Locale.ROOT).ifEmpty {
            CccdReviewStatusFilter.NEEDS_REVIEW.code
        }
        val safeOffset = offset.coerceAtLeast(0)
        val sessionGuard = captureMutationSessionGuard()
        _cccdReviewStatusFilter.value = safeStatus
        _cccdReviewOffset.value = safeOffset
        _cccdReviewLoading.value = true
        _cccdReviewError.value = null
        viewModelScope.launch {
            try {
                val page = repository.directEntryService.fetchCccdReviewQueue(
                    statusFilter = safeStatus,
                    limit = limit,
                    offset = safeOffset
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _cccdReviewPage.value = page
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _cccdReviewError.value = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể tải danh sách chuẩn hóa thông tin NLĐ."
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _cccdReviewLoading.value = false
                }
            }
        }
    }

    fun resolveCccdReviewUpdateEnteredCccd(
        entryId: String,
        expectedEntryVersion: Int,
        nationalId: String,
        applyBlankFieldsFromQr: Boolean,
        reason: String?,
        onResolved: () -> Unit = {}
    ) {
        if (_cccdReviewMutating.value) return
        val sessionGuard = captureMutationSessionGuard()
        _cccdReviewMutating.value = true
        _cccdReviewMutationError.value = null
        viewModelScope.launch {
            try {
                val res = repository.directEntryService.resolveCccdReviewUpdateEnteredCccd(
                    entryId = entryId,
                    expectedEntryVersion = expectedEntryVersion,
                    nationalId = nationalId,
                    applyBlankFieldsFromQr = applyBlankFieldsFromQr,
                    reason = reason
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(
                    "Đã cập nhật số CCCD và đối chiếu lại thành công (${res.updatedFields.size} trường cập nhật)."
                )
                refreshCccdReviewQueue()
                onResolved()
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể cập nhật số CCCD."
                _cccdReviewMutationError.value = msg
                showBanner(msg, isError = true)
                if ((e as? BackendApiException)?.kind == BackendFailureKind.CONFLICT) {
                    refreshCccdReviewQueue()
                }
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _cccdReviewMutating.value = false
                }
            }
        }
    }

    fun resolveCccdReviewStandardizeFromQr(
        entryId: String,
        expectedEntryVersion: Int,
        fields: List<String>,
        reason: String?,
        onResolved: () -> Unit = {}
    ) {
        if (_cccdReviewMutating.value) return
        val sessionGuard = captureMutationSessionGuard()
        _cccdReviewMutating.value = true
        _cccdReviewMutationError.value = null
        viewModelScope.launch {
            try {
                val res = repository.directEntryService.resolveCccdReviewStandardizeFromQr(
                    entryId = entryId,
                    expectedEntryVersion = expectedEntryVersion,
                    fields = fields,
                    reason = reason
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(
                    "Đã chuẩn hóa ${res.updatedFields.size} trường thông tin từ QR thành công."
                )
                refreshCccdReviewQueue()
                onResolved()
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể chuẩn hóa thông tin từ QR."
                _cccdReviewMutationError.value = msg
                showBanner(msg, isError = true)
                if ((e as? BackendApiException)?.kind == BackendFailureKind.CONFLICT) {
                    refreshCccdReviewQueue()
                }
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _cccdReviewMutating.value = false
                }
            }
        }
    }

    fun retryCccdQrExtraction(
        entryId: String,
        expectedEntryVersion: Int,
        onCompleted: () -> Unit = {}
    ) {
        if (_cccdReviewMutating.value) return
        val sessionGuard = captureMutationSessionGuard()
        _cccdReviewMutating.value = true
        _cccdReviewMutationError.value = null
        viewModelScope.launch {
            try {
                val res = repository.directEntryService.retryCccdQrExtraction(
                    entryId = entryId,
                    expectedEntryVersion = expectedEntryVersion,
                    applyBlankFields = true
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val statusLabel = when (res.reconciliationStatus) {
                    "MATCHED_INITIAL" -> "Khớp ban đầu"
                    "MISMATCH" -> "Lệch CCCD"
                    "QR_UNREADABLE" -> "Không đọc được QR"
                    "RESOLVED" -> "Đã xử lý"
                    else -> res.reconciliationStatus
                }
                showBanner("Đã đọc lại QR & đối chiếu lại ($statusLabel).")
                refreshCccdReviewQueue()
                onCompleted()
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể đọc lại QR trên hồ sơ này."
                _cccdReviewMutationError.value = msg
                showBanner(msg, isError = true)
                if ((e as? BackendApiException)?.kind == BackendFailureKind.CONFLICT) {
                    refreshCccdReviewQueue()
                }
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _cccdReviewMutating.value = false
                }
            }
        }
    }

    fun reuploadCccdDocumentInReview(
        entryId: String,
        documentType: String,
        uri: Uri,
        initialEntryVersion: Int,
        onCompleted: () -> Unit = {}
    ) {
        if (_cccdReviewMutating.value) return
        val sessionGuard = captureMutationSessionGuard()
        _cccdReviewMutating.value = true
        _cccdReviewMutationError.value = null
        viewModelScope.launch {
            try {
                val docLabel = if (documentType == "CCCD_FRONT") "CCCD mặt trước" else "CCCD mặt sau"
                repository.directEntryService.reuploadCccdDocumentAndRetryQr(
                    entryId = entryId,
                    documentType = documentType,
                    uri = uri,
                    initialEntryVersion = initialEntryVersion
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner("Đã tải lại $docLabel và tự động giải mã lại QR.")
                refreshCccdReviewQueue()
                onCompleted()
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = (e as? BackendApiException)?.message
                    ?: e.message
                    ?: "Không thể tải lại ảnh CCCD."
                _cccdReviewMutationError.value = msg
                showBanner(msg, isError = true)
                if ((e as? BackendApiException)?.kind == BackendFailureKind.CONFLICT) {
                    refreshCccdReviewQueue()
                }
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _cccdReviewMutating.value = false
                }
            }
        }
    }

    // =========================================================================
    // Work Reports Actions (Obligations, Draft/Submit, Reviews, Analytics)
    // =========================================================================

    fun refreshWorkReportsData(actor: AppActor? = currentActor.value) {
        val resolvedActor = actor ?: return
        launchDeduplicatedSessionJob(
            key = "work_reports_data",
            actorOverride = resolvedActor
        ) { targetActor, gen ->
            _workReportsLoading.value = true
            _workReportsError.value = null
            try {
                var loadedObligations: List<WorkReportObligationEntity> = emptyList()
                try {
                    loadedObligations = repository.workReportsAndReportingService.fetchMyObligations()
                } catch (e: Exception) {
                    e.rethrowIfCancelled()
                    if (isSessionValid(gen, targetActor.appUserId)) {
                        _workReportsError.value = (e as? BackendApiException)?.message
                            ?: e.message
                            ?: "Không thể tải danh sách báo cáo từ máy chủ."
                    }
                }
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob

                val canReview = targetActor.canReviewWorkReports()
                val loadedReviews = if (canReview) {
                    runCatching { repository.workReportsAndReportingService.fetchPendingReviews() }
                        .onFailure { err ->
                            err.rethrowIfCancelled()
                            if (isSessionValid(gen, targetActor.appUserId) && _workReportsError.value == null) {
                                _workReportsError.value = (err as? BackendApiException)?.message
                            }
                        }
                        .getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _reviewQueue.value = loadedReviews
                loadedReviews.firstOrNull {
                    it.assigneeUserId.equals(targetActor.appUserId, ignoreCase = true) &&
                        it.assigneeDisplayName.isNotBlank() &&
                        it.assigneeDisplayName != "Nhân sự" &&
                        !ActorContractParser.looksLikeLoginHandle(it.assigneeDisplayName, targetActor.displayIdentifier)
                }?.let { matchedReview ->
                    repository.updateResolvedActorDisplayName(targetActor.appUserId, matchedReview.assigneeDisplayName)
                }

                val canAnalytics = targetActor.hasCapability("report_analytics_view") &&
                    (targetActor.hasScopeKind("team") || targetActor.hasScopeKind("all"))
                if (canAnalytics) {
                    val templateMap = linkedMapOf<String, String>()
                    loadedObligations.forEach { ob ->
                        if (ob.templateId.isNotBlank() && ob.templateName.isNotBlank()) {
                            templateMap[ob.templateId] = ob.templateName
                        }
                    }
                    loadedReviews.forEach { rv ->
                        if (rv.templateId.isNotBlank() && rv.templateName.isNotBlank()) {
                            templateMap.putIfAbsent(rv.templateId, rv.templateName)
                        }
                    }
                    val serverTemplates = runCatching {
                        repository.workReportsAndReportingService.fetchSelectableTemplates(targetActor)
                    }.onFailure { it.rethrowIfCancelled() }.getOrDefault(emptyList())
                    if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                    serverTemplates.forEach { opt ->
                        if (opt.templateId.isNotBlank() && opt.displayName.isNotBlank()) {
                            templateMap.putIfAbsent(opt.templateId, opt.displayName)
                        }
                    }
                    _availableReportTemplates.value.forEach { prev ->
                        if (prev.templateId.isNotBlank() && prev.displayName.isNotBlank()) {
                            templateMap.putIfAbsent(prev.templateId, prev.displayName)
                        }
                    }
                    _analyticsSnapshot.value?.let { snap ->
                        if (snap.templateId.isNotBlank() && snap.templateName.isNotBlank()) {
                            templateMap.putIfAbsent(snap.templateId, snap.templateName)
                        }
                    }
                    val mergedTemplates = templateMap.map { (tid, tname) ->
                        WorkReportTemplateOption(templateId = tid, displayName = tname)
                    }
                    _availableReportTemplates.value = mergedTemplates

                    val existingSnap = _analyticsSnapshot.value
                    val targetTemplateId = existingSnap?.templateId?.takeIf { it.isNotBlank() }
                        ?: mergedTemplates.firstOrNull()?.templateId
                    if (!targetTemplateId.isNullOrBlank()) {
                        val resolvedNameHint = templateMap[targetTemplateId]
                            ?: existingSnap?.templateName.orEmpty()
                        runCatching {
                            repository.workReportsAndReportingService.fetchAnalyticsSnapshot(
                                templateId = targetTemplateId,
                                templateNameHint = resolvedNameHint,
                                groupBy = existingSnap?.groupBy ?: "team",
                                finality = existingSnap?.finality ?: "final"
                            )
                        }.onFailure { it.rethrowIfCancelled() }.onSuccess { snap ->
                            if (isSessionValid(gen, targetActor.appUserId)) {
                                _analyticsSnapshot.value = snap
                            }
                        }
                    }
                } else {
                    _analyticsSnapshot.value = null
                    _availableReportTemplates.value = emptyList()
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _workReportsLoading.value = false
                }
            }
        }
    }

    fun openObligationEditor(item: WorkReportObligationEntity) {
        val sessionGuard = captureMutationSessionGuard()
        _editingObligation.value = item
        _workReportsError.value = null
        viewModelScope.launch {
            try {
                val detailed = repository.workReportsAndReportingService.fetchObligationDetail(
                    obligationId = item.obligationId,
                    fallback = item
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                if (_editingObligation.value?.obligationId == item.obligationId) {
                    _editingObligation.value = detailed
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải nội dung chi tiết báo cáo.",
                    isError = true
                )
            }
        }
    }

    fun closeObligationEditor() {
        _editingObligation.value = null
    }

    private suspend fun handleWorkReportDeadlinePassed(
        obligation: WorkReportObligationEntity,
        sessionGuard: MutationSessionGuard
    ) {
        if (!isMutationSessionStillValid(sessionGuard)) return
        val currentOpen = _editingObligation.value?.takeIf { it.obligationId == obligation.obligationId } ?: obligation
        val lockedFallback = currentOpen.copy(isOverdue = true)
        _editingObligation.value = lockedFallback
        repository.dao.upsertWorkReportCache(lockedFallback)

        val refreshedList = runCatching {
            repository.workReportsAndReportingService.fetchMyObligations(status = null)
        }.onFailure { it.rethrowIfCancelled() }.getOrNull()
        if (!isMutationSessionStillValid(sessionGuard)) return

        val fromList = refreshedList?.firstOrNull { it.obligationId == obligation.obligationId }
        val resolvedPayload = lockedFallback.payloadJsonRaw.takeIf { it.isNotBlank() && it != "{}" }
            ?: fromList?.payloadJsonRaw
            ?: lockedFallback.payloadJsonRaw
        val finalLocked = (fromList ?: lockedFallback).copy(
            isOverdue = true,
            payloadJsonRaw = resolvedPayload
        )
        repository.dao.upsertWorkReportCache(finalLocked)
        if (_editingObligation.value?.obligationId == obligation.obligationId) {
            _editingObligation.value = finalLocked
        }
    }

    fun saveWorkReportDraft(obligation: WorkReportObligationEntity, payloadJson: JSONObject) {
        if (_workReportMutationBusy.value) return
        val sessionGuard = captureMutationSessionGuard()
        _workReportMutationBusy.value = true
        viewModelScope.launch {
            try {
                repository.workReportsAndReportingService.saveDraft(
                    obligationId = obligation.obligationId,
                    expectedVersion = obligation.submissionVersion,
                    payloadJson = payloadJson,
                    fallback = obligation
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _editingObligation.value = null
                showBanner("Đã lưu bản nháp báo cáo.")
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                if (e.backendCode == "WORK_REPORT_DEADLINE_PASSED") {
                    showBanner(e.message, isError = true)
                    handleWorkReportDeadlinePassed(obligation, sessionGuard)
                } else if (e.kind == BackendFailureKind.CONFLICT) {
                    val refreshed = runCatching {
                        repository.workReportsAndReportingService.fetchObligationDetail(
                            obligationId = obligation.obligationId,
                            fallback = obligation
                        )
                    }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                    if (!isMutationSessionStillValid(sessionGuard)) return@launch
                    if (refreshed != null) {
                        _editingObligation.value = refreshed
                    }
                    showBanner(
                        "Dữ liệu báo cáo đã thay đổi trên máy chủ (phiên bản mới). Nội dung bạn đang nhập được giữ nguyên — vui lòng kiểm tra và xác nhận gửi lại.",
                        isError = true
                    )
                } else {
                    showBanner(e.message, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(e.message ?: "Không thể lưu bản nháp báo cáo.", isError = true)
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _workReportMutationBusy.value = false
                }
            }
        }
    }

    fun submitWorkReportFinal(obligation: WorkReportObligationEntity, payloadJson: JSONObject) {
        if (_workReportMutationBusy.value) return
        val sessionGuard = captureMutationSessionGuard()
        _workReportMutationBusy.value = true
        viewModelScope.launch {
            try {
                val updated = repository.workReportsAndReportingService.submitReport(
                    obligationId = obligation.obligationId,
                    expectedVersion = obligation.submissionVersion,
                    payloadJson = payloadJson,
                    fallback = obligation
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _editingObligation.value = null
                val vnState = WorkReportsContract.submissionStateDisplayLabel(updated.submissionState)
                showBanner("Đã nộp báo cáo thành công ($vnState).")
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                if (e.backendCode == "WORK_REPORT_DEADLINE_PASSED") {
                    showBanner(e.message, isError = true)
                    handleWorkReportDeadlinePassed(obligation, sessionGuard)
                } else if (e.kind == BackendFailureKind.CONFLICT) {
                    val refreshed = runCatching {
                        repository.workReportsAndReportingService.fetchObligationDetail(
                            obligationId = obligation.obligationId,
                            fallback = obligation
                        )
                    }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                    if (!isMutationSessionStillValid(sessionGuard)) return@launch
                    if (refreshed != null) {
                        _editingObligation.value = refreshed
                    }
                    showBanner(
                        "Dữ liệu báo cáo đã thay đổi trên máy chủ (phiên bản mới). Nội dung bạn đang nhập được giữ nguyên — vui lòng kiểm tra và xác nhận nộp lại.",
                        isError = true
                    )
                } else {
                    showBanner(e.message, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                showBanner(e.message ?: "Không thể nộp báo cáo.", isError = true)
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _workReportMutationBusy.value = false
                }
            }
        }
    }

    fun decideWorkReportReview(
        item: WorkReportReviewItem,
        approve: Boolean,
        reason: String
    ) {
        val actor = currentActor.value ?: return
        if (!actor.canReviewWorkReports() && !actor.hasCapability("report_review")) return
        if (_workReportMutationBusy.value) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        _workReportMutationBusy.value = true
        viewModelScope.launch {
            try {
                repository.workReportsAndReportingService.decideReview(
                    obligationId = item.obligationId,
                    approve = approve,
                    reason = reason,
                    expectedVersion = item.submissionVersion
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                showBanner(
                    if (approve) "Đã phê duyệt báo cáo của ${item.assigneeDisplayName}."
                    else "Đã gửi yêu cầu chỉnh sửa báo cáo của ${item.assigneeDisplayName}."
                )
                refreshWorkReportsData(actor)
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                showBanner(e.message, isError = true)
                if (e.kind == BackendFailureKind.CONFLICT) {
                    refreshWorkReportsData(actor)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                showBanner(e.message ?: "Không thể thực hiện phê duyệt báo cáo.", isError = true)
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _workReportMutationBusy.value = false
                }
            }
        }
    }

    fun loadWorkReportAnalytics(
        templateId: String,
        templateNameHint: String = "",
        groupBy: String = _analyticsSnapshot.value?.groupBy ?: "team",
        finality: String = _analyticsSnapshot.value?.finality ?: "final"
    ) {
        val actor = currentActor.value ?: return
        if (!actor.hasCapability("report_analytics_view")) return
        val resolvedName = templateNameHint.ifBlank {
            _availableReportTemplates.value.firstOrNull { it.templateId == templateId }?.displayName
                ?: _analyticsSnapshot.value?.takeIf { it.templateId == templateId }?.templateName.orEmpty()
        }
        _workReportsLoading.value = true
        viewModelScope.launch {
            try {
                val snap = repository.workReportsAndReportingService.fetchAnalyticsSnapshot(
                    templateId = templateId,
                    templateNameHint = resolvedName,
                    groupBy = groupBy,
                    finality = finality
                )
                _analyticsSnapshot.value = snap
                _workReportsError.value = null
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải số liệu tổng hợp báo cáo.",
                    isError = true
                )
            } finally {
                _workReportsLoading.value = false
            }
        }
    }

    // =========================================================================
    // Direct Entry & Worker Operations Actions
    // =========================================================================

    fun loadCatalogIfNeeded(
        effectiveDateIso: String = DirectEntryContract.todayIsoInHcm(),
        force: Boolean = false,
        actor: AppActor? = null,
        allowRowLevelAttempt: Boolean = false
    ) {
        val resolvedActor = resolveSessionActor(actor)
        if (resolvedActor == null || (!allowRowLevelAttempt && !resolvedActor.canLoadDirectEntryCatalog())) {
            _catalog.value = null
            _catalogLoading.value = false
            return
        }
        if (!force && _catalog.value?.effectiveDate == effectiveDateIso) {
            return
        }
        launchDeduplicatedSessionJob(
            key = "catalog:$effectiveDateIso",
            actorOverride = resolvedActor,
            force = force
        ) { targetActor, gen ->
            _catalogLoading.value = true
            _catalogError.value = null
            try {
                val loaded = repository.directEntryService.fetchCatalog(effectiveDateIso)
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _catalog.value = loaded
                    tryExtractActorFullNameFromCatalogAndLeave(targetActor, loaded, _myLeaveSummary.value)?.let { fullName ->
                        repository.updateResolvedActorDisplayName(targetActor.appUserId, fullName)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(gen, targetActor.appUserId)) {
                    if (allowRowLevelAttempt && (e as? BackendApiException)?.kind == BackendFailureKind.FORBIDDEN) {
                        _catalogError.value = null
                    } else {
                        _catalogError.value = (e as? BackendApiException)?.message
                            ?: e.message
                            ?: "Không thể tải danh mục từ máy chủ."
                    }
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _catalogLoading.value = false
                }
            }
        }
    }

    fun refreshOwnSubmissionsForHistory(
        actor: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actor)
        if (resolvedActor == null ||
            (!resolvedActor.canAccessNewEntryScreen() &&
                "uploader" !in resolvedActor.safeAllowedWorkerTabs &&
                !resolvedActor.hasCapability("submission_create"))
        ) {
            _ownSubmissions.value = emptyList()
            _submissionsHasMore.value = false
            _submissionsNextCursor.value = null
            return
        }
        launchDeduplicatedSessionJob(
            key = "own_submissions:first",
            actorOverride = resolvedActor
        ) { targetActor, gen ->
            try {
                val page = repository.directEntryService.listOwnSubmissions(pageSize = 20)
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _ownSubmissions.value = page.items
                    _submissionsHasMore.value = page.hasMore
                    _submissionsNextCursor.value = page.nextCursor
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                // Non-blocking history preview
            }
        }
    }

    fun uploadStageDocument(
        documentType: String,
        uri: Uri,
        onStaged: (StagedDocumentRef) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val staged = repository.directEntryService.uploadStageUri(documentType, uri)
                onStaged(staged)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                onError(
                    (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Tải hồ sơ lên máy chủ thất bại."
                )
            }
        }
    }

    fun prepareLocalStageDocument(
        documentType: String,
        uri: Uri,
        onPrepared: (StagedDocumentRef) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val prepared = repository.directEntryService.prepareLocalAttachmentUri(documentType, uri)
                onPrepared(prepared)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                onError(
                    (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể chuẩn bị tệp đính kèm từ thiết bị."
                )
            }
        }
    }

    fun prepareLocalMultiImagePdfStageDocument(
        documentType: String,
        uris: List<Uri>,
        existingRef: StagedDocumentRef? = null,
        onPrepared: (StagedDocumentRef) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val prepared = repository.directEntryService.prepareLocalMultiImagePdfAttachment(
                    documentType = documentType,
                    uris = uris,
                    existingRef = existingRef
                )
                onPrepared(prepared)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                onError(
                    (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể ghép các trang ảnh thành tệp PDF."
                )
            }
        }
    }

    fun deleteStageDocument(stageId: String) {
        if (stageId.isBlank()) return
        viewModelScope.launch {
            try {
                repository.directEntryService.deleteStage(stageId)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                // Best-effort stage cleanup when user discards/replaces draft attachment
            }
        }
    }

    fun discardDraftAttachment(ref: StagedDocumentRef?) {
        if (ref == null) return
        if (ref.stageId.isNotBlank()) {
            deleteStageDocument(ref.stageId)
        }
        val localPath = ref.localFilePath?.trim().orEmpty()
        if (localPath.isNotEmpty() || ref.sourceImagePaths.isNotEmpty()) {
            viewModelScope.launch {
                repository.directEntryService.deleteLocalAttachmentRef(ref)
            }
        }
    }

    private fun buildPendingAttachmentTasks(
        validDrafts: List<NewWorkerEntryDraft>,
        entryIds: List<String>
    ): List<PendingEntryAttachmentTask> {
        val count = minOf(validDrafts.size, entryIds.size)
        val tasks = mutableListOf<PendingEntryAttachmentTask>()
        for (i in 0 until count) {
            val draft = validDrafts[i]
            val entryId = entryIds[i].trim()
            if (!DirectEntryContract.isUuid(entryId)) continue
            val fallbackLabel = draft.fullName.trim().ifBlank { "CCCD ${draft.cccd.trim()}" }
            for (ref in draft.localPendingAttachments()) {
                val localPath = ref.localFilePath?.trim().orEmpty()
                if (localPath.isNotEmpty()) {
                    tasks.add(
                        PendingEntryAttachmentTask(
                            entryId = entryId,
                            workerDisplayName = fallbackLabel,
                            documentType = ref.documentType,
                            fileName = ref.fileName,
                            mimeType = ref.mimeType,
                            localFilePath = localPath,
                            idempotencyBaseKey = UUID.randomUUID().toString(),
                            sourceImagePaths = ref.sourceImagePaths
                        )
                    )
                }
            }
        }
        return tasks
    }

    fun clearProfileSaveStatus() {
        _profileSaveStatusMessage.value = null
    }

    fun clearPhotoUploadStatus() {
        _photoUploadStatusMessage.value = null
    }

    internal fun enqueueBackgroundEntryUploads(tasks: List<PendingEntryAttachmentTask>) {
        if (tasks.isEmpty()) return
        _backgroundUploadActiveCount.value = _backgroundUploadActiveCount.value + tasks.size
        _photoUploadStatusMessage.value = "Đang tải ngầm ${tasks.size} ảnh & giấy tờ đính kèm…"
        viewModelScope.launch {
            backgroundUploadMutex.withLock {
                var succeededCount = 0
                val failedTasks = mutableListOf<PendingEntryAttachmentTask>()
                var lastErrorDetail: String? = null

                val grouped = tasks.groupBy { it.entryId }
                for ((entryId, entryTasks) in grouped) {
                    var knownVersion: Int? = 1
                    for (task in entryTasks) {
                        try {
                            val fileBytes = withContext(Dispatchers.IO) {
                                val f = File(task.localFilePath)
                                if (!f.exists() || f.length() <= 0L) {
                                    throw BackendApiException(
                                        kind = BackendFailureKind.INVALID_REQUEST,
                                        statusCode = 400,
                                        backendCode = "LOCAL_FILE_MISSING",
                                        message = "Không tìm thấy tệp ảnh tạm trên thiết bị."
                                    )
                                }
                                f.readBytes()
                            }
                            knownVersion = repository.directEntryService.uploadDocumentToEntry(
                                entryId = entryId,
                                initialEntryVersion = knownVersion,
                                documentType = task.documentType,
                                fileBytes = fileBytes,
                                mimeType = task.mimeType,
                                idempotencyBaseKey = task.idempotencyBaseKey
                            )
                            repository.directEntryService.deleteLocalAttachment(task.localFilePath)
                            task.sourceImagePaths.forEach { pagePath ->
                                repository.directEntryService.deleteLocalAttachment(pagePath)
                            }
                            succeededCount++
                        } catch (e: Exception) {
                            e.rethrowIfCancelled()
                            knownVersion = null
                            failedTasks.add(
                                task.copy(idempotencyBaseKey = UUID.randomUUID().toString())
                            )
                            lastErrorDetail = (e as? BackendApiException)?.message ?: e.message
                        } finally {
                            _backgroundUploadActiveCount.value =
                                (_backgroundUploadActiveCount.value - 1).coerceAtLeast(0)
                        }
                    }
                    if (_selectedEntryDetail.value?.entryId == entryId && succeededCount > 0) {
                        runCatching { repository.directEntryService.getEntryDetail(entryId) }
                            .onFailure { it.rethrowIfCancelled() }
                            .onSuccess { refreshed -> _selectedEntryDetail.value = refreshed }
                    }
                }

                if (failedTasks.isEmpty()) {
                    _hasFailedBackgroundUploads.value = _failedBackgroundUploads.value.isNotEmpty()
                    val msg = "Đã tải ngầm thành công $succeededCount/${tasks.size} ảnh & giấy tờ đính kèm lên hồ sơ NLĐ."
                    _photoUploadStatusMessage.value = msg
                    showBanner(msg, isError = false)
                } else {
                    val merged = (_failedBackgroundUploads.value + failedTasks)
                        .distinctBy { "${it.entryId}:${it.documentType}:${it.localFilePath}" }
                    _failedBackgroundUploads.value = merged
                    _hasFailedBackgroundUploads.value = merged.isNotEmpty()
                    if (_profileSaveStatusMessage.value.isNullOrBlank()) {
                        _profileSaveStatusMessage.value = "Hồ sơ NLĐ đã được ghi nhận trên hệ thống."
                    }
                    val detailSuffix = lastErrorDetail?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val msg = "Tải ảnh đính kèm: thành công $succeededCount/${tasks.size}, lỗi ${failedTasks.size} tệp$detailSuffix. Bấm Thử lại để gửi tiếp."
                    _photoUploadStatusMessage.value = msg
                    showBanner(msg, isError = true)
                }
            }
        }
    }

    fun retryFailedBackgroundUploads() {
        val pendingFailed = _failedBackgroundUploads.value
        if (pendingFailed.isEmpty()) return
        _failedBackgroundUploads.value = emptyList()
        _hasFailedBackgroundUploads.value = false
        val msg = "Đang tải lại ${pendingFailed.size} ảnh & giấy tờ đính kèm…"
        _photoUploadStatusMessage.value = msg
        showBanner(msg, isError = false)
        enqueueBackgroundEntryUploads(pendingFailed)
    }

    fun syncPendingOfflineProfiles(
        onDraftsSaved: () -> Unit = {},
        onSubmittedSuccess: () -> Unit = {}
    ) {
        val queued = _pendingOfflineProfileDrafts.value
        if (queued.isEmpty()) return
        submitFullProfileDrafts(
            validDrafts = queued,
            onDraftsSaved = onDraftsSaved,
            onSubmittedSuccess = onSubmittedSuccess
        )
    }

    private fun resolveStickyKeyForStep(
        existingKey: String?,
        existingFingerprint: String?,
        newFingerprint: String
    ): Pair<String, String> {
        return if (!existingKey.isNullOrBlank() && existingFingerprint == newFingerprint) {
            existingKey to newFingerprint
        } else {
            UUID.randomUUID().toString() to newFingerprint
        }
    }

    fun submitFullProfileDrafts(
        validDrafts: List<NewWorkerEntryDraft>,
        onDraftsSaved: () -> Unit,
        onSubmittedSuccess: () -> Unit = {}
    ) {
        if (_workerMutationBusy.value) return
        val hasCtvDraft = validDrafts.any { it.effectiveSourceMode == WorkerSourceMode.CTV }
        val loadedCatalog = _catalog.value
        if (hasCtvDraft && loadedCatalog != null && !loadedCatalog.supportsCollaborators) {
            val msg = "Môi trường máy chủ hiện tại chưa hỗ trợ nguồn Cộng tác viên (CTV). Toàn bộ dòng hồ sơ, tệp đính kèm và lựa chọn CTV vẫn được giữ nguyên."
            _workerMutationError.value = msg
            showBanner(msg, isError = true)
            return
        }
        val sessionGuard = captureMutationSessionGuard()
        _workerMutationBusy.value = true
        _workerMutationError.value = null
        viewModelScope.launch {
            try {
                val currentHost = runCatching { repository.resolveEffectiveServerUrl() }
                    .onFailure { it.rethrowIfCancelled() }
                    .getOrDefault("")
                if (workerIdentityUnavailableForHost == currentHost) {
                    submitLegacyFullProfileBatchInternal(
                        validDrafts = validDrafts,
                        hasCtvDraft = hasCtvDraft,
                        sessionGuard = sessionGuard,
                        onDraftsSaved = onDraftsSaved,
                        onSubmittedSuccess = onSubmittedSuccess
                    )
                    return@launch
                }

                // Step 1 -> 1b -> 2 Worker Identity Flow (sequential per-row with partial-success retention)
                val actor = currentActor.value
                val succeededLocalIds = mutableSetOf<String>()
                val createdEmployeeCodes = mutableListOf<String>()
                val createdWorkerCodes = mutableListOf<String>()
                val pendingAttachmentTasks = mutableListOf<PendingEntryAttachmentTask>()
                var pendingTransferCount = 0
                var firstRowError: String? = null
                var fellBackToLegacy = false

                for (initialDraft in validDrafts) {
                    if (!isMutationSessionStillValid(sessionGuard)) return@launch
                    var draft = newWorkerDraftRows.firstOrNull { it.localId == initialDraft.localId } ?: initialDraft
                    val normalizedDraft = normalizeDraftForTemporaryLoanGate(draft)
                    if (normalizedDraft != draft) {
                        draft = normalizedDraft
                        updateDraftRow(draft.localId) { draft }
                    }

                    if (draft.lookupState == WorkerLookupState.NEEDS_RECONCILIATION) {
                        firstRowError = draft.lookupMessage ?: formatReconciliationGuidance(
                            actor = actor,
                            cccdRef = draft.lookupCccdRef,
                            nationalIdMasked = draft.lookupNationalIdMasked,
                            reconciliation = draft.lookupReconciliation
                        )
                        continue
                    }
                    if (draft.lookupState == WorkerLookupState.LOADING) {
                        firstRowError = "Đang tra cứu hồ sơ CCCD. Vui lòng đợi hoàn tất trước khi lưu."
                        continue
                    }
                    if (draft.lookupState == WorkerLookupState.NETWORK_ERROR) {
                        firstRowError = draft.lookupMessage ?: "Chưa tra cứu được CCCD. Vui lòng bấm Thử lại."
                        continue
                    }

                    // Ensure CCCD lookup ran before Step 1 if row was still IDLE (skip when allowWithoutNationalId & blank CCCD)
                    val isCreateWithoutOwnCccd = draft.allowWithoutNationalId && draft.cccd.trim().isEmpty()
                    if (draft.workerId.isNullOrBlank() && draft.lookupState == WorkerLookupState.IDLE && !isCreateWithoutOwnCccd) {
                        try {
                            val lookupRes = repository.directEntryService.lookupWorkerProfile(draft.cccd)
                            if (!isMutationSessionStillValid(sessionGuard)) return@launch
                            when (lookupRes.status) {
                                "EXISTING_PROFILE" -> {
                                    val p = lookupRes.profile!!
                                    draft = draft.copy(
                                        workerId = p.workerId,
                                        workerCode = p.workerCode,
                                        workerProfileVersion = p.version,
                                        cccdLocked = true,
                                        lookupState = WorkerLookupState.EXISTING_PROFILE,
                                        lookupCanIntakeEdit = p.allowedActions.canIntakeEdit,
                                        lookupPiiRedacted = p.piiRedacted,
                                        editingExistingPersonalInfo = false
                                    )
                                    updateDraftRow(draft.localId) { draft }
                                }
                                "NOT_FOUND" -> {
                                    draft = draft.copy(
                                        lookupState = WorkerLookupState.NOT_FOUND,
                                        lookupCanIntakeEdit = true,
                                        lookupPiiRedacted = false,
                                        editingExistingPersonalInfo = false
                                    )
                                    updateDraftRow(draft.localId) { draft }
                                }
                                "NEEDS_RECONCILIATION" -> {
                                    val guidance = formatReconciliationGuidance(
                                        actor = actor,
                                        cccdRef = lookupRes.cccdRef,
                                        nationalIdMasked = lookupRes.nationalIdMasked,
                                        reconciliation = lookupRes.reconciliation
                                    )
                                    draft = draft.copy(
                                        lookupState = WorkerLookupState.NEEDS_RECONCILIATION,
                                        lookupMessage = guidance,
                                        lookupReconciliation = lookupRes.reconciliation,
                                        lookupCanIntakeEdit = true,
                                        lookupPiiRedacted = false,
                                        editingExistingPersonalInfo = false
                                    )
                                    updateDraftRow(draft.localId) { draft }
                                    firstRowError = guidance
                                    continue
                                }
                            }
                        } catch (lookupErr: BackendApiException) {
                            if (lookupErr.statusCode == 404 || lookupErr.kind == BackendFailureKind.NOT_FOUND) {
                                workerIdentityUnavailableForHost = currentHost
                                _workerIdentitySupported.value = false
                                fellBackToLegacy = true
                                break
                            }
                            throw lookupErr
                        }
                    }

                    try {
                        // Step 1: Create canonical Worker Profile ONLY on confirmed NOT_FOUND (NEVER on EXISTING_PROFILE)
                        var workerId = draft.workerId
                        var workerCode = draft.workerCode
                        var profileVersion = draft.workerProfileVersion ?: 1

                        if ((draft.lookupState == WorkerLookupState.NOT_FOUND || isCreateWithoutOwnCccd) && workerId.isNullOrBlank()) {
                            val createPayload = DirectEntryContract.buildCreateWorkerProfilePayload(draft)
                            val (createKey, createFp) = resolveStickyKeyForStep(
                                existingKey = draft.createIdempotencyKey,
                                existingFingerprint = draft.createPayloadFingerprint,
                                newFingerprint = createPayload.toString()
                            )
                            draft = draft.copy(
                                createIdempotencyKey = createKey,
                                createPayloadFingerprint = createFp
                            )
                            updateDraftRow(draft.localId) { draft }

                            val created = try {
                                repository.directEntryService.createWorkerProfile(
                                    draft = draft,
                                    idempotencyKey = createKey
                                )
                            } catch (createErr: BackendApiException) {
                                if (createErr.statusCode == 404 || createErr.kind == BackendFailureKind.NOT_FOUND) {
                                    workerIdentityUnavailableForHost = currentHost
                                    _workerIdentitySupported.value = false
                                    fellBackToLegacy = true
                                    break
                                }
                                if (createErr.backendCode == "IDEMPOTENCY_CONFLICT") {
                                    updateDraftRow(draft.localId) {
                                        it.copy(createIdempotencyKey = null, createPayloadFingerprint = null)
                                    }
                                } else if (createErr.backendCode == "WORKER_IDENTITY_REVIEW_REQUIRED") {
                                    val guidance = formatReconciliationGuidance(
                                        actor = actor,
                                        cccdRef = draft.lookupCccdRef,
                                        nationalIdMasked = draft.lookupNationalIdMasked
                                    )
                                    updateDraftRow(draft.localId) {
                                        it.copy(
                                            lookupState = WorkerLookupState.NEEDS_RECONCILIATION,
                                            lookupMessage = guidance
                                        )
                                    }
                                }
                                throw createErr
                            }
                            if (!isMutationSessionStillValid(sessionGuard)) return@launch
                            // Handles both 201 CREATED and 200 EXISTING_PROFILE (2-device race) transparently!
                            workerId = created.profile.workerId
                            workerCode = created.profile.workerCode
                            profileVersion = created.profile.version
                            draft = draft.copy(
                                workerId = workerId,
                                workerCode = workerCode,
                                workerProfileVersion = profileVersion,
                                cccdLocked = true,
                                lookupState = WorkerLookupState.EXISTING_PROFILE,
                                lookupCanIntakeEdit = created.profile.allowedActions.canIntakeEdit,
                                lookupPiiRedacted = created.profile.piiRedacted,
                                editingExistingPersonalInfo = false,
                                createIdempotencyKey = null,
                                createPayloadFingerprint = null
                            )
                            updateDraftRow(draft.localId) { draft }
                        } else if (workerId.isNullOrBlank()) {
                            firstRowError = "Không xác định được hồ sơ định danh theo CCCD. Vui lòng tra cứu lại."
                            continue
                        } else if (draft.editingExistingPersonalInfo && draft.lookupCanIntakeEdit) {
                            // Step 1b: Intentional personal-info edit via PATCH (never sends national_id)
                            val patchPayload = DirectEntryContract.buildIntakePatchWorkerProfilePayload(
                                expectedVersion = profileVersion,
                                draft = draft
                            )
                            if (patchPayload != null) {
                                val patchObj = patchPayload.getJSONObject("patch")
                                val (patchKey, patchFp) = resolveStickyKeyForStep(
                                    existingKey = draft.patchIdempotencyKey,
                                    existingFingerprint = draft.patchPayloadFingerprint,
                                    newFingerprint = patchPayload.toString()
                                )
                                draft = draft.copy(
                                    patchIdempotencyKey = patchKey,
                                    patchPayloadFingerprint = patchFp
                                )
                                updateDraftRow(draft.localId) { draft }

                                try {
                                    val patched = repository.directEntryService.patchWorkerProfile(
                                        workerId = workerId,
                                        expectedVersion = profileVersion,
                                        patch = patchObj,
                                        idempotencyKey = patchKey
                                    )
                                    if (!isMutationSessionStillValid(sessionGuard)) return@launch
                                    profileVersion = patched.version
                                    val updatedPhoneMasked = patched.profile.isPhoneMasked
                                    draft = draft.copy(
                                        workerProfileVersion = profileVersion,
                                        editingExistingPersonalInfo = false,
                                        phone = if (updatedPhoneMasked) "" else patched.profile.phone.orEmpty(),
                                        lookupBaselineFullName = draft.fullName.trim(),
                                        lookupBaselineGenderUi = draft.genderUi,
                                        lookupBaselineBirthDateUi = draft.birthDateUi,
                                        lookupBaselinePhone = if (updatedPhoneMasked) null else patched.profile.phone.orEmpty(),
                                        lookupPhoneMasked = updatedPhoneMasked,
                                        lookupMaskedPhoneDisplay = if (updatedPhoneMasked) patched.profile.phone else null,
                                        lookupBaselineAddress = draft.address,
                                        lookupBaselineIssueDateUi = draft.cccdIssueDateUi,
                                        lookupBaselineIssuePlace = draft.cccdIssuePlace,
                                        patchIdempotencyKey = null,
                                        patchPayloadFingerprint = null
                                    )
                                    updateDraftRow(draft.localId) { draft }
                                } catch (patchErr: BackendApiException) {
                                    if (patchErr.backendCode == "VERSION_CONFLICT") {
                                        // Reload fresh profile version while PRESERVING user's edited fields
                                        val latestProfile = runCatching {
                                            repository.directEntryService.getWorkerProfile(workerId, includeRevisions = false)
                                        }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                                        if (latestProfile != null) {
                                            updateDraftRow(draft.localId) {
                                                it.copy(
                                                    workerProfileVersion = latestProfile.version,
                                                    patchIdempotencyKey = null,
                                                    patchPayloadFingerprint = null
                                                )
                                            }
                                        }
                                        firstRowError = "Hồ sơ ${workerCode ?: ""} đã được cập nhật phiên bản mới trên máy chủ. Nội dung bạn sửa vẫn được giữ nguyên — hãy kiểm tra và bấm Lưu lại để xác nhận."
                                        continue
                                    }
                                    if (patchErr.backendCode == "IDEMPOTENCY_CONFLICT") {
                                        updateDraftRow(draft.localId) {
                                            it.copy(patchIdempotencyKey = null, patchPayloadFingerprint = null)
                                        }
                                    }
                                    throw patchErr
                                }
                            }
                        } else if (draft.editingExistingPersonalInfo) {
                            draft = draft.copy(
                                editingExistingPersonalInfo = false,
                                patchIdempotencyKey = null,
                                patchPayloadFingerprint = null
                            )
                            updateDraftRow(draft.localId) { draft }
                        }

                        // Step 2: Attach project episode (flat scalars, no portrait_stage_id/document_stage_ids)
                        val attachPayload = DirectEntryContract.buildAttachProjectPayload(
                            draft = draft,
                            submissionState = "SUBMITTED"
                        )
                        val (attachKey, attachFp) = resolveStickyKeyForStep(
                            existingKey = draft.attachIdempotencyKey,
                            existingFingerprint = draft.attachPayloadFingerprint,
                            newFingerprint = "$workerId:$attachPayload"
                        )
                        draft = draft.copy(
                            attachIdempotencyKey = attachKey,
                            attachPayloadFingerprint = attachFp
                        )
                        updateDraftRow(draft.localId) { draft }

                        val attached = try {
                            repository.directEntryService.attachWorkerToProject(
                                workerId = workerId,
                                draft = draft,
                                idempotencyKey = attachKey,
                                submissionState = "SUBMITTED"
                            )
                        } catch (attachErr: BackendApiException) {
                            if (attachErr.backendCode == "IDEMPOTENCY_CONFLICT") {
                                updateDraftRow(draft.localId) {
                                    it.copy(attachIdempotencyKey = null, attachPayloadFingerprint = null)
                                }
                            } else if (attachErr.backendCode == "WORKER_IDENTITY_REVIEW_REQUIRED") {
                                val guidance = formatReconciliationGuidance(
                                    actor = actor,
                                    cccdRef = draft.lookupCccdRef,
                                    nationalIdMasked = draft.lookupNationalIdMasked
                                )
                                updateDraftRow(draft.localId) {
                                    it.copy(
                                        lookupState = WorkerLookupState.NEEDS_RECONCILIATION,
                                        lookupMessage = guidance
                                    )
                                }
                            }
                            throw attachErr
                        }
                        if (!isMutationSessionStillValid(sessionGuard)) return@launch

                        succeededLocalIds.add(draft.localId)
                        attached.employeeCode?.takeIf { it.isNotBlank() }?.let { createdEmployeeCodes.add(it) }
                        if (attached.workerCode.isNotBlank()) createdWorkerCodes.add(attached.workerCode)
                        if (attached.intakeConfirmationStatus == "PENDING") pendingTransferCount++

                        // Upload any newly picked local docs post-attach via existing background queue
                        val attachedEntryId = attached.entryId?.takeIf { DirectEntryContract.isUuid(it) }
                        if (attachedEntryId != null) {
                            val rowDocs = buildPendingAttachmentTasks(listOf(draft), listOf(attachedEntryId))
                            pendingAttachmentTasks.addAll(rowDocs)
                        }
                    } catch (rowErr: BackendApiException) {
                        if (!isMutationSessionStillValid(sessionGuard)) return@launch
                        if (rowErr.kind == BackendFailureKind.NETWORK || rowErr.kind == BackendFailureKind.SERVER_UNAVAILABLE) {
                            // Keep sticky idempotency keys & draft intact for safe retry
                            _pendingOfflineProfileDrafts.value = validDrafts.filter { it.localId !in succeededLocalIds }
                            _profileSaveStatusMessage.value =
                                "Đang chờ đồng bộ hồ sơ lên máy chủ khi có kết nối mạng (đã giữ khóa chống trùng)."
                        }
                        if (firstRowError == null) {
                            firstRowError = when {
                                rowErr.backendCode == "WORKER_IDENTITY_REVIEW_REQUIRED" -> {
                                    formatReconciliationGuidance(
                                        actor = actor,
                                        cccdRef = draft.lookupCccdRef,
                                        nationalIdMasked = draft.lookupNationalIdMasked
                                    )
                                }
                                draft.effectiveSourceMode == WorkerSourceMode.CTV &&
                                    rowErr.statusCode == 400 &&
                                    rowErr.backendCode in setOf("BATCH_INVALID", "COLLABORATOR_INVALID", "CONTRACT_INVALID") -> {
                                    "Gửi hồ sơ có Cộng tác viên (CTV) chưa thành công (máy chủ có thể chưa bật hỗ trợ CTV hoặc CTV không còn hiệu lực): ${rowErr.message}. Các dòng hồ sơ, tệp đính kèm và CTV đã chọn vẫn được giữ nguyên."
                                }
                                else -> rowErr.message
                            }
                        }
                    }
                }

                if (fellBackToLegacy) {
                    val remainingForLegacy = validDrafts.filter { it.localId !in succeededLocalIds }
                    if (remainingForLegacy.isNotEmpty()) {
                        submitLegacyFullProfileBatchInternal(
                            validDrafts = remainingForLegacy,
                            hasCtvDraft = hasCtvDraft,
                            sessionGuard = sessionGuard,
                            onDraftsSaved = onDraftsSaved,
                            onSubmittedSuccess = onSubmittedSuccess
                        )
                    }
                    return@launch
                }

                if (succeededLocalIds.isNotEmpty()) {
                    _pendingOfflineProfileDrafts.value =
                        _pendingOfflineProfileDrafts.value.filterNot { it.localId in succeededLocalIds }
                    if (succeededLocalIds.size == validDrafts.size) {
                        onDraftsSaved()
                    } else {
                        // Partial-success retention: remove ONLY succeeded rows, keep failed/conflicting rows intact
                        newWorkerDraftRows.removeAll { it.localId in succeededLocalIds }
                        if (newWorkerDraftRows.isEmpty()) {
                            newWorkerDraftRows.add(DirectEntryContract.createDefaultWorkerDraft(catalog = _catalog.value))
                        }
                    }
                    persistNewWorkerDraftRows()
                    refreshOwnSubmissionsForHistory()
                    loadTransferNotifications()

                    val workerNote = createdWorkerCodes.distinct().takeIf { it.isNotEmpty() }
                        ?.let { " · Mã NLĐ: ${it.joinToString(", ")}" }.orEmpty()
                    val epNote = createdEmployeeCodes.distinct().takeIf { it.isNotEmpty() }
                        ?.let { " · Mã đợt: ${it.joinToString(", ")}" }.orEmpty()
                    val pendingNote = if (pendingTransferCount > 0) {
                        " ($pendingTransferCount đợt đang Chờ xác nhận chuyển dự án)"
                    } else ""
                    val msg = "Đã gắn dự án cho ${succeededLocalIds.size} NLĐ thành công$workerNote$epNote$pendingNote."
                    _profileSaveStatusMessage.value = msg
                    if (pendingAttachmentTasks.isNotEmpty()) {
                        showBanner("$msg Đang tải ngầm ${pendingAttachmentTasks.size} ảnh & giấy tờ…")
                        enqueueBackgroundEntryUploads(pendingAttachmentTasks)
                    } else if (firstRowError == null) {
                        _photoUploadStatusMessage.value = null
                        showBanner(msg)
                    }
                    if (firstRowError == null) {
                        onSubmittedSuccess()
                    }
                }

                if (firstRowError != null) {
                    _workerMutationError.value = firstRowError
                    showBanner(firstRowError, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val apiEx = e as? BackendApiException
                if (apiEx != null &&
                    (apiEx.kind == BackendFailureKind.NETWORK || apiEx.kind == BackendFailureKind.SERVER_UNAVAILABLE)
                ) {
                    _pendingOfflineProfileDrafts.value = validDrafts
                    val hasLocalPhotos = validDrafts.any { it.localPendingAttachments().isNotEmpty() }
                    _profileSaveStatusMessage.value =
                        "Đang chờ đồng bộ ${validDrafts.size} hồ sơ lên máy chủ khi có kết nối mạng."
                    if (hasLocalPhotos) {
                        _photoUploadStatusMessage.value =
                            "Ảnh đính kèm đang chờ hồ sơ được tạo thành công trên máy chủ trước khi tải lên."
                    }
                }
                val baseMsg = apiEx?.message
                    ?: e.message
                    ?: "Không thể gửi hồ sơ lên máy chủ."
                val msg = if (hasCtvDraft && apiEx != null && apiEx.statusCode == 400 &&
                    apiEx.backendCode in setOf("BATCH_INVALID", "COLLABORATOR_INVALID", "CONTRACT_INVALID")
                ) {
                    "Gửi hồ sơ có Cộng tác viên (CTV) chưa thành công (máy chủ có thể chưa bật hỗ trợ CTV hoặc CTV không còn hiệu lực): $baseMsg. Các dòng hồ sơ, tệp đính kèm và CTV đã chọn vẫn được giữ nguyên."
                } else {
                    baseMsg
                }
                _workerMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    private suspend fun submitLegacyFullProfileBatchInternal(
        validDrafts: List<NewWorkerEntryDraft>,
        hasCtvDraft: Boolean,
        sessionGuard: MutationSessionGuard,
        onDraftsSaved: () -> Unit,
        onSubmittedSuccess: () -> Unit
    ) {
        try {
            val result = repository.directEntryService.submitFullProfileBatch(validDrafts)
            if (!isMutationSessionStillValid(sessionGuard)) return
            _pendingOfflineProfileDrafts.value = emptyList()
            val pendingAttachments = buildPendingAttachmentTasks(validDrafts, result.entryIds)
            onDraftsSaved()
            persistNewWorkerDraftRows()
            val codesNote = if (result.employeeCodes.isNotEmpty()) {
                " Mã đợt: ${result.employeeCodes.joinToString(", ")}"
            } else {
                ""
            }
            _profileSaveStatusMessage.value =
                "Đã lưu ${result.entryIds.size} hồ sơ NLĐ trên hệ thống.$codesNote"
            if (result.state == "SUBMITTED") {
                refreshOwnSubmissionsForHistory()
                val profileMsg = "Đã đẩy chính thức ${result.entryIds.size} hồ sơ NLĐ lên hệ thống.$codesNote"
                _profileSaveStatusMessage.value = profileMsg
                if (pendingAttachments.isNotEmpty()) {
                    showBanner(
                        "$profileMsg Đang tải ngầm ${pendingAttachments.size} ảnh & giấy tờ…"
                    )
                    enqueueBackgroundEntryUploads(pendingAttachments)
                } else {
                    _photoUploadStatusMessage.value = null
                    showBanner(profileMsg)
                }
                onSubmittedSuccess()
                return
            }
            transitionDraftSubmissionInternal(
                submissionId = result.submissionId,
                expectedVersion = result.version,
                entryCount = result.entryIds.size,
                employeeCodes = result.employeeCodes,
                navigateToWorkersOnConfirm = true,
                wasJustCreated = true,
                pendingAttachments = pendingAttachments,
                sessionGuard = sessionGuard,
                onSubmittedSuccess = onSubmittedSuccess
            )
        } catch (e: Exception) {
            e.rethrowIfCancelled()
            if (!isMutationSessionStillValid(sessionGuard)) return
            val apiEx = e as? BackendApiException
            if (apiEx != null &&
                (apiEx.kind == BackendFailureKind.NETWORK || apiEx.kind == BackendFailureKind.SERVER_UNAVAILABLE)
            ) {
                _pendingOfflineProfileDrafts.value = validDrafts
                val hasLocalPhotos = validDrafts.any { it.localPendingAttachments().isNotEmpty() }
                _profileSaveStatusMessage.value =
                    "Đang chờ đồng bộ ${validDrafts.size} hồ sơ lên máy chủ khi có kết nối mạng."
                if (hasLocalPhotos) {
                    _photoUploadStatusMessage.value =
                        "Ảnh đính kèm đang chờ hồ sơ được tạo thành công trên máy chủ trước khi tải lên."
                }
            }
            val baseMsg = apiEx?.message
                ?: e.message
                ?: "Không thể gửi hồ sơ lên máy chủ."
            val msg = if (hasCtvDraft && apiEx != null && apiEx.statusCode == 400 &&
                apiEx.backendCode in setOf("BATCH_INVALID", "COLLABORATOR_INVALID", "CONTRACT_INVALID")
            ) {
                "Gửi hồ sơ có Cộng tác viên (CTV) chưa thành công (máy chủ có thể chưa bật hỗ trợ CTV hoặc CTV không còn hiệu lực): $baseMsg. Các dòng hồ sơ, tệp đính kèm và CTV đã chọn vẫn được giữ nguyên."
            } else {
                baseMsg
            }
            _workerMutationError.value = msg
            showBanner(msg, isError = true)
        }
    }

    fun submitExistingDraftSubmission(item: OwnSubmissionItem) {
        if (_workerMutationBusy.value) return
        val sessionGuard = captureMutationSessionGuard()
        _workerMutationBusy.value = true
        _workerMutationError.value = null
        viewModelScope.launch {
            try {
                transitionDraftSubmissionInternal(
                    submissionId = item.submissionId,
                    expectedVersion = item.version,
                    entryCount = item.entryCount,
                    employeeCodes = emptyList(),
                    navigateToWorkersOnConfirm = false,
                    wasJustCreated = false,
                    pendingAttachments = emptyList(),
                    sessionGuard = sessionGuard,
                    onSubmittedSuccess = {
                        if (_currentDestination.value == MainDestination.WORKERS) {
                            selectWorkerTab(_activeWorkerTabKey.value)
                        }
                    }
                )
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    private suspend fun transitionDraftSubmissionInternal(
        submissionId: String,
        expectedVersion: Int = 0,
        entryCount: Int,
        employeeCodes: List<String>,
        navigateToWorkersOnConfirm: Boolean,
        wasJustCreated: Boolean,
        pendingAttachments: List<PendingEntryAttachmentTask> = emptyList(),
        sessionGuard: MutationSessionGuard,
        onSubmittedSuccess: () -> Unit
    ) {
        val codesNote = if (employeeCodes.isNotEmpty()) {
            " Mã NLĐ: ${employeeCodes.joinToString(", ")}"
        } else {
            ""
        }
        try {
            val resolvedVersion = if (expectedVersion > 0) {
                expectedVersion
            } else {
                repository.directEntryService.getSubmissionVersion(submissionId)
            }
            if (!isMutationSessionStillValid(sessionGuard)) return
            val transitioned = repository.directEntryService.transitionSubmissionToSubmitted(
                submissionId = submissionId,
                expectedVersion = resolvedVersion
            )
            if (!isMutationSessionStillValid(sessionGuard)) return
            refreshOwnSubmissionsForHistory()
            val baseBannerMsg = if (transitioned.state == "SUBMITTED") {
                "Đã đẩy chính thức $entryCount hồ sơ NLĐ lên hệ thống.$codesNote"
            } else {
                "Đã gửi $entryCount hồ sơ NLĐ sang trạng thái chờ duyệt.$codesNote"
            }
            _profileSaveStatusMessage.value = baseBannerMsg
            if (pendingAttachments.isNotEmpty()) {
                showBanner("$baseBannerMsg Đang tải ngầm ${pendingAttachments.size} ảnh & giấy tờ…")
                enqueueBackgroundEntryUploads(pendingAttachments)
            } else {
                _photoUploadStatusMessage.value = null
                showBanner(baseBannerMsg)
            }
            onSubmittedSuccess()
        } catch (e: BackendApiException) {
            if (!isMutationSessionStillValid(sessionGuard)) return
            val isRealVersionConflict = e.kind == BackendFailureKind.CONFLICT &&
                (e.backendCode.isNullOrBlank() || e.backendCode in setOf("VERSION_CONFLICT", "CONFLICT", "ENTRY_VERSION_CONFLICT", "DOCUMENT_VERSION_CONFLICT"))
            refreshOwnSubmissionsForHistory()
            val errorDetail = when {
                e.backendCode == "WORKER_IDENTITY_REVIEW_REQUIRED" ->
                    formatReconciliationGuidance(actor = currentActor.value)
                isRealVersionConflict ->
                    "Dữ liệu đợt nhập đã thay đổi phiên bản trên máy chủ. Dữ liệu mới nhất đã được tải lại — vui lòng kiểm tra và bấm gửi lại."
                else -> e.message
            }
            val msg = if (wasJustCreated) {
                "Đã lưu đợt nháp ($entryCount NLĐ)$codesNote nhưng chưa gửi chính thức: $errorDetail Mở Đợt nhập liệu hoặc mục Tôi đã nhập để bấm Gửi chính thức."
            } else {
                errorDetail
            }
            _workerMutationError.value = msg
            showBanner(msg, isError = true)
            if (wasJustCreated && pendingAttachments.isNotEmpty()) {
                enqueueBackgroundEntryUploads(pendingAttachments)
            }
        } catch (e: Exception) {
            e.rethrowIfCancelled()
            if (!isMutationSessionStillValid(sessionGuard)) return
            refreshOwnSubmissionsForHistory()
            val detail = e.message ?: "Không thể chuyển đợt nhập sang trạng thái gửi chính thức."
            val msg = if (wasJustCreated) {
                "Đã lưu đợt nháp ($entryCount NLĐ)$codesNote nhưng chưa gửi chính thức: $detail"
            } else {
                detail
            }
            _workerMutationError.value = msg
            showBanner(msg, isError = true)
            if (wasJustCreated && pendingAttachments.isNotEmpty()) {
                enqueueBackgroundEntryUploads(pendingAttachments)
            }
        }
    }

    fun confirmDuplicateCccdSubmission(onNavigateToWorkers: (() -> Unit)? = null) {
        val pending = _pendingDuplicateCccdSubmission.value ?: return
        if (_workerMutationBusy.value) return
        val sessionGuard = captureMutationSessionGuard()
        _workerMutationBusy.value = true
        _workerMutationError.value = null
        viewModelScope.launch {
            try {
                val preflight = pending.preflight
                val transitioned = repository.directEntryService.transitionSubmissionToSubmitted(
                    submissionId = preflight.submissionId,
                    expectedVersion = preflight.version,
                    duplicateCccdFingerprint = preflight.fingerprint,
                    duplicateCccdCount = preflight.conflictCount
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _pendingDuplicateCccdSubmission.value = null
                refreshOwnSubmissionsForHistory()
                val codesNote = if (pending.employeeCodes.isNotEmpty()) {
                    " Mã NLĐ: ${pending.employeeCodes.joinToString(", ")}"
                } else {
                    ""
                }
                val baseBannerMsg = if (transitioned.state == "SUBMITTED") {
                    "Đã xác nhận và đẩy chính thức ${pending.entryCount} hồ sơ NLĐ lên hệ thống.$codesNote"
                } else {
                    "Đã xác nhận và gửi ${pending.entryCount} hồ sơ NLĐ sang trạng thái chờ duyệt.$codesNote"
                }
                _profileSaveStatusMessage.value = baseBannerMsg
                if (pending.pendingAttachments.isNotEmpty()) {
                    showBanner("$baseBannerMsg Đang tải ngầm ${pending.pendingAttachments.size} ảnh & giấy tờ…")
                    enqueueBackgroundEntryUploads(pending.pendingAttachments)
                } else {
                    _photoUploadStatusMessage.value = null
                    showBanner(baseBannerMsg)
                }
                if (pending.navigateToWorkersOnConfirm) {
                    onNavigateToWorkers?.invoke()
                } else if (_currentDestination.value == MainDestination.WORKERS) {
                    selectWorkerTab(_activeWorkerTabKey.value)
                }
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val isRealVersionConflict = e.kind == BackendFailureKind.CONFLICT &&
                    (e.backendCode.isNullOrBlank() || e.backendCode in setOf("VERSION_CONFLICT", "CONFLICT", "ENTRY_VERSION_CONFLICT", "DOCUMENT_VERSION_CONFLICT"))
                if (isRealVersionConflict || e.backendCode in setOf("WORKER_IDENTITY_REVIEW_REQUIRED", "WORKER_DUPLICATE_EPISODE")) {
                    _pendingDuplicateCccdSubmission.value = null
                    refreshOwnSubmissionsForHistory()
                }
                val errMsg = when {
                    e.backendCode == "WORKER_IDENTITY_REVIEW_REQUIRED" ->
                        formatReconciliationGuidance(actor = currentActor.value)
                    isRealVersionConflict ->
                        "Dữ liệu đợt nhập đã thay đổi phiên bản trên máy chủ. Dữ liệu mới nhất đã được tải lại — vui lòng kiểm tra và xác nhận gửi lại."
                    else -> e.message
                }
                _workerMutationError.value = errMsg
                showBanner(errMsg, isError = true)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = e.message ?: "Không thể xác nhận gửi chính thức đợt nhập liệu."
                _workerMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    fun dismissDuplicateCccdConfirmation() {
        val pending = _pendingDuplicateCccdSubmission.value ?: return
        _pendingDuplicateCccdSubmission.value = null
        refreshOwnSubmissionsForHistory()
        _profileSaveStatusMessage.value =
            "Đợt nhập (${pending.entryCount} NLĐ) đã lưu trên hệ thống ở trạng thái Bản nháp."
        if (pending.pendingAttachments.isNotEmpty()) {
            showBanner(
                "Đợt nhập (${pending.entryCount} NLĐ) đang được giữ ở Bản nháp. Đang tải ngầm ${pending.pendingAttachments.size} ảnh & giấy tờ…",
                isError = false
            )
            enqueueBackgroundEntryUploads(pending.pendingAttachments)
        } else {
            showBanner(
                "Đợt nhập (${pending.entryCount} NLĐ) đang được giữ ở Bản nháp. Vào Đợt nhập liệu hoặc mục Tôi đã nhập để gửi chính thức sau.",
                isError = false
            )
        }
    }

    fun ensureInitialWorkerTabLoaded(actor: AppActor) {
        val visibleTabs = resolveVisibleWorkerTabs(actor)
        if (visibleTabs.isEmpty()) {
            ++workerFetchToken
            workerFetchJob?.cancel()
            workerFetchJob = null
            _activeWorkerTabKey.value = ""
            _workerRows.value = emptyList()
            _workerSummary.value = null
            _workerHasMore.value = false
            _workerNextCursor.value = null
            _workerLoading.value = false
            if ("uploader" in actor.safeAllowedWorkerTabs || actor.canAccessNewEntryScreen()) {
                _workerError.value = null
                refreshOwnSubmissionsForHistory(actor = actor)
            } else {
                _ownSubmissions.value = emptyList()
                _submissionsHasMore.value = false
                _submissionsNextCursor.value = null
                _workerError.value = "Tài khoản chưa được cấp quyền xem danh sách người lao động."
            }
            return
        }
        val currentTab = _activeWorkerTabKey.value
        val initialTab = if (visibleTabs.any { it.key == currentTab }) {
            currentTab
        } else {
            visibleTabs.first().key
        }
        if (_workerLoading.value && _activeWorkerTabKey.value == initialTab && workerFetchJob?.isActive == true) {
            return
        }
        selectWorkerTab(
            tabKey = initialTab,
            search = lastSearchQuery,
            projectId = lastFilterProjectId,
            recruiterId = lastFilterRecruiterId,
            employmentStatus = lastFilterStatus,
            providerType = lastFilterProviderType,
            actorOverride = actor
        )
    }

    fun updateWorkerSearchDebounced(
        tabKey: String,
        search: String,
        projectId: String? = lastFilterProjectId,
        recruiterId: String? = lastFilterRecruiterId,
        employmentStatus: String? = lastFilterStatus,
        providerType: String? = lastFilterProviderType,
        intakeConfirmationStatus: String? = lastFilterConfirmationStatus,
        borrowedIdOnly: Boolean = lastFilterBorrowedIdOnly
    ) {
        workerSearchDebounceJob?.cancel()
        workerSearchDebounceJob = viewModelScope.launch {
            delay(300L)
            selectWorkerTab(
                tabKey = tabKey,
                search = search,
                projectId = projectId,
                recruiterId = recruiterId,
                employmentStatus = employmentStatus,
                providerType = providerType,
                intakeConfirmationStatus = intakeConfirmationStatus,
                borrowedIdOnly = borrowedIdOnly
            )
        }
    }

    fun selectWorkerTab(
        tabKey: String,
        search: String = lastSearchQuery,
        projectId: String? = lastFilterProjectId,
        recruiterId: String? = lastFilterRecruiterId,
        employmentStatus: String? = lastFilterStatus,
        providerType: String? = lastFilterProviderType,
        intakeConfirmationStatus: String? = lastFilterConfirmationStatus,
        borrowedIdOnly: Boolean = lastFilterBorrowedIdOnly,
        entryId: String? = null,
        workerId: String? = null,
        actorOverride: AppActor? = null
    ) {
        val cleanKey = tabKey.trim()
        val effectiveActor = resolveSessionActor(actorOverride)
        if (effectiveActor == null) {
            ++workerFetchToken
            workerFetchJob?.cancel()
            workerFetchJob = null
            lastWorkerFetchSignature = null
            _activeWorkerTabKey.value = ""
            _workerRows.value = emptyList()
            _workerSearchUnattachedMatches.value = emptyList()
            _ownSubmissions.value = emptyList()
            _workerSummary.value = null
            _workerHasMore.value = false
            _workerNextCursor.value = null
            _submissionsHasMore.value = false
            _submissionsNextCursor.value = null
            _workerLoading.value = false
            _workerError.value = null
            return
        }
        val allowedKeys = resolveVisibleWorkerTabs(effectiveActor).map { it.key }
        if (cleanKey.isBlank() || cleanKey !in allowedKeys) {
            ++workerFetchToken
            workerFetchJob?.cancel()
            workerFetchJob = null
            lastWorkerFetchSignature = null
            _activeWorkerTabKey.value = ""
            _workerRows.value = emptyList()
            _workerSearchUnattachedMatches.value = emptyList()
            _ownSubmissions.value = emptyList()
            _workerSummary.value = null
            _workerHasMore.value = false
            _workerNextCursor.value = null
            _submissionsHasMore.value = false
            _submissionsNextCursor.value = null
            _workerLoading.value = false
            _workerError.value = "Tài khoản chưa được cấp quyền xem danh sách người lao động."
            return
        }

        val expectedGen = bindActorGeneration(effectiveActor)
        val signature = "g$expectedGen:${effectiveActor.appUserId.lowercase(Locale.ROOT)}:$cleanKey:$search:${projectId.orEmpty()}:${recruiterId.orEmpty()}:${employmentStatus.orEmpty()}:${providerType.orEmpty()}:${intakeConfirmationStatus.orEmpty()}:$borrowedIdOnly:${entryId.orEmpty()}:${workerId.orEmpty()}"
        if (_workerLoading.value && workerFetchJob?.isActive == true && lastWorkerFetchSignature == signature) {
            return
        }

        _activeWorkerTabKey.value = cleanKey
        lastSearchQuery = search
        lastFilterProjectId = projectId
        lastFilterRecruiterId = recruiterId
        lastFilterStatus = employmentStatus
        lastFilterProviderType = providerType
        lastFilterConfirmationStatus = intakeConfirmationStatus
        lastFilterBorrowedIdOnly = borrowedIdOnly
        lastFilterEntryId = entryId
        lastFilterWorkerId = workerId
        lastWorkerFetchSignature = signature

        val fetchToken = ++workerFetchToken
        val expectedActorId = effectiveActor.appUserId
        workerFetchJob?.cancel()
        workerFetchJob = viewModelScope.launch {
            _workerLoading.value = true
            _workerError.value = null
            _workerSearchUnattachedMatches.value = emptyList()
            if (cleanKey == "uploader") {
                try {
                    val page = repository.directEntryService.listOwnSubmissions(pageSize = 20, cursor = null)
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _ownSubmissions.value = page.items
                        _submissionsHasMore.value = page.hasMore
                        _submissionsNextCursor.value = page.nextCursor
                    }
                } catch (e: Exception) {
                    e.rethrowIfCancelled()
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _ownSubmissions.value = emptyList()
                        _submissionsHasMore.value = false
                        _submissionsNextCursor.value = null
                        _workerError.value = (e as? BackendApiException)?.message
                            ?: e.message
                            ?: "Không thể tải lịch sử đợt nhập liệu."
                    }
                } finally {
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _workerLoading.value = false
                    }
                }
            } else {
                try {
                    val trimmedSearch = search.trim()
                    val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
                    var effectiveSearchParam: String? = trimmedSearch.ifEmpty { null }
                    var effectiveWorkerIdParam: String? = workerId?.trim()?.ifEmpty { null }
                    var matchedProfilesFromCccdSearch: List<WorkerProfileSearchItem> = emptyList()

                    // Zero-CCCD-in-URL policy: route 9/12-digit numeric queries via POST /worker-profiles/search
                    if (effectiveWorkerIdParam == null &&
                        DirectEntryContract.isNumericCccdOrCmndQuery(trimmedSearch) &&
                        workerIdentityUnavailableForHost != currentHost
                    ) {
                        val searchPage = try {
                            if (trimmedSearch.length == 12 && DirectEntryContract.isValidCccd12(trimmedSearch)) {
                                repository.directEntryService.searchWorkerProfiles(nationalId = trimmedSearch)
                            } else {
                                repository.directEntryService.searchWorkerProfiles(query = trimmedSearch)
                            }
                        } catch (searchErr: BackendApiException) {
                            if (searchErr.statusCode == 404 || searchErr.kind == BackendFailureKind.NOT_FOUND) {
                                // Prod pre-PR#87 fallback to legacy GET /workers?search=
                                workerIdentityUnavailableForHost = currentHost
                                _workerIdentitySupported.value = false
                                null
                            } else {
                                throw searchErr
                            }
                        }
                        if (workerFetchToken != fetchToken || !isSessionValid(expectedGen, expectedActorId)) return@launch
                        if (searchPage != null) {
                            matchedProfilesFromCccdSearch = searchPage.items
                            effectiveSearchParam = null // NEVER put raw CCCD in GET /workers URL!
                            if (searchPage.items.isEmpty()) {
                                _workerRows.value = emptyList()
                                _workerHasMore.value = false
                                _workerNextCursor.value = null
                                _workerSummary.value = WorkerDirectorySummary(0, 0, 0)
                                return@launch
                            }
                            effectiveWorkerIdParam = searchPage.items.first().workerId
                        }
                    }

                    val page = repository.directEntryService.listWorkers(
                        scope = cleanKey,
                        pageSize = 25,
                        cursor = null,
                        search = effectiveSearchParam,
                        projectId = projectId,
                        recruiterId = recruiterId,
                        employmentStatus = employmentStatus,
                        providerType = providerType,
                        workerId = effectiveWorkerIdParam,
                        entryId = entryId,
                        intakeConfirmationStatus = intakeConfirmationStatus,
                        borrowedIdOnly = borrowedIdOnly
                    )
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _workerRows.value = page.items
                        _workerHasMore.value = page.hasMore
                        _workerNextCursor.value = page.nextCursor
                        _workerSummary.value = page.summary
                        if (matchedProfilesFromCccdSearch.isNotEmpty() && page.items.isEmpty()) {
                            _workerSearchUnattachedMatches.value = matchedProfilesFromCccdSearch
                        }
                    }
                } catch (e: BackendApiException) {
                    if (workerFetchToken != fetchToken || !isSessionValid(expectedGen, expectedActorId)) return@launch
                    // Do NOT probe/fallback to another scope on 403!
                    // Per App BI `relationDenialIsEmpty`: 403 on `managed` or `recruited` means the actor
                    // currently has no active project assignment or recruiter link -> render empty list, not error.
                    if ((cleanKey == "managed" || cleanKey == "recruited") && e.kind == BackendFailureKind.FORBIDDEN && entryId == null) {
                        _workerRows.value = emptyList()
                        _workerSummary.value = null
                        _workerHasMore.value = false
                        _workerNextCursor.value = null
                        _workerError.value = null
                        return@launch
                    }
                    if (e.kind == BackendFailureKind.NETWORK) {
                        val cached = runCatching { repository.getCachedWorkersByScope(cleanKey) }
                            .onFailure { it.rethrowIfCancelled() }
                            .getOrDefault(emptyList())
                        if (workerFetchToken != fetchToken || !isSessionValid(expectedGen, expectedActorId)) return@launch
                        _workerRows.value = cached
                    } else {
                        _workerRows.value = emptyList()
                    }
                    _workerHasMore.value = false
                    _workerNextCursor.value = null
                    _workerError.value = e.message
                } catch (e: Exception) {
                    e.rethrowIfCancelled()
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _workerRows.value = emptyList()
                        _workerHasMore.value = false
                        _workerNextCursor.value = null
                        _workerError.value = e.message ?: "Không thể tải danh sách người lao động."
                    }
                } finally {
                    if (workerFetchToken == fetchToken && isSessionValid(expectedGen, expectedActorId)) {
                        _workerLoading.value = false
                    }
                }
            }
        }
    }

    fun loadMoreWorkersOrSubmissions() {
        if (_workerLoading.value) return
        val actor = currentActor.value ?: return
        val tabKey = _activeWorkerTabKey.value.trim()
        if (tabKey.isBlank()) return
        if (resolveVisibleWorkerTabs(actor).none { it.key == tabKey }) {
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val expectedFetchToken = workerFetchToken
        val expectedTabKey = tabKey
        if (tabKey == "uploader") {
            val cursor = _submissionsNextCursor.value ?: return
            if (!_submissionsHasMore.value) return
            val expectedCursor = cursor
            viewModelScope.launch {
                _workerLoading.value = true
                try {
                    val page = repository.directEntryService.listOwnSubmissions(pageSize = 20, cursor = expectedCursor)
                    if (!isSessionValid(expectedGen, expectedActorId) ||
                        workerFetchToken != expectedFetchToken ||
                        _activeWorkerTabKey.value != expectedTabKey ||
                        _submissionsNextCursor.value != expectedCursor
                    ) {
                        return@launch
                    }
                    _ownSubmissions.value = _ownSubmissions.value + page.items
                    _submissionsHasMore.value = page.hasMore
                    _submissionsNextCursor.value = page.nextCursor
                } catch (e: Exception) {
                    e.rethrowIfCancelled()
                    if (!isSessionValid(expectedGen, expectedActorId) ||
                        workerFetchToken != expectedFetchToken ||
                        _activeWorkerTabKey.value != expectedTabKey ||
                        _submissionsNextCursor.value != expectedCursor
                    ) {
                        return@launch
                    }
                    showBanner(
                        (e as? BackendApiException)?.message ?: "Không thể tải thêm lịch sử đợt nhập.",
                        isError = true
                    )
                } finally {
                    if (isSessionValid(expectedGen, expectedActorId) &&
                        workerFetchToken == expectedFetchToken &&
                        _activeWorkerTabKey.value == expectedTabKey
                    ) {
                        _workerLoading.value = false
                    }
                }
            }
        } else {
            val cursor = _workerNextCursor.value ?: return
            if (!_workerHasMore.value) return
            val expectedCursor = cursor
            val expectedSearch = lastSearchQuery
            val expectedProjectId = lastFilterProjectId
            val expectedRecruiterId = lastFilterRecruiterId
            val expectedStatus = lastFilterStatus
            val expectedProviderType = lastFilterProviderType
            val expectedConfirmation = lastFilterConfirmationStatus
            val expectedBorrowedIdOnly = lastFilterBorrowedIdOnly
            val expectedWorkerId = lastFilterWorkerId
            val expectedEntryId = lastFilterEntryId
            viewModelScope.launch {
                _workerLoading.value = true
                try {
                    val safeSearch = if (expectedWorkerId != null && DirectEntryContract.isNumericCccdOrCmndQuery(expectedSearch)) {
                        null
                    } else {
                        expectedSearch
                    }
                    val page = repository.directEntryService.listWorkers(
                        scope = expectedTabKey,
                        pageSize = 25,
                        cursor = expectedCursor,
                        search = safeSearch,
                        projectId = expectedProjectId,
                        recruiterId = expectedRecruiterId,
                        employmentStatus = expectedStatus,
                        providerType = expectedProviderType,
                        workerId = expectedWorkerId,
                        entryId = expectedEntryId,
                        intakeConfirmationStatus = expectedConfirmation,
                        borrowedIdOnly = expectedBorrowedIdOnly
                    )
                    if (!isSessionValid(expectedGen, expectedActorId) ||
                        workerFetchToken != expectedFetchToken ||
                        _activeWorkerTabKey.value != expectedTabKey ||
                        _workerNextCursor.value != expectedCursor ||
                        lastSearchQuery != expectedSearch ||
                        lastFilterProjectId != expectedProjectId ||
                        lastFilterRecruiterId != expectedRecruiterId ||
                        lastFilterStatus != expectedStatus ||
                        lastFilterProviderType != expectedProviderType
                    ) {
                        return@launch
                    }
                    _workerRows.value = _workerRows.value + page.items
                    _workerHasMore.value = page.hasMore
                    _workerNextCursor.value = page.nextCursor
                    _workerSummary.value = page.summary
                } catch (e: Exception) {
                    e.rethrowIfCancelled()
                    if (!isSessionValid(expectedGen, expectedActorId) ||
                        workerFetchToken != expectedFetchToken ||
                        _activeWorkerTabKey.value != expectedTabKey ||
                        _workerNextCursor.value != expectedCursor ||
                        lastSearchQuery != expectedSearch ||
                        lastFilterProjectId != expectedProjectId ||
                        lastFilterRecruiterId != expectedRecruiterId ||
                        lastFilterStatus != expectedStatus ||
                        lastFilterProviderType != expectedProviderType
                    ) {
                        return@launch
                    }
                    showBanner(
                        (e as? BackendApiException)?.message ?: "Không thể tải thêm danh sách NLĐ.",
                        isError = true
                    )
                } finally {
                    if (isSessionValid(expectedGen, expectedActorId) &&
                        workerFetchToken == expectedFetchToken &&
                        _activeWorkerTabKey.value == expectedTabKey
                    ) {
                        _workerLoading.value = false
                    }
                }
            }
        }
    }

    fun openEntryDetail(entryId: String, actorOverride: AppActor? = null) {
        val cleanEntryId = entryId.trim()
        if (cleanEntryId.isEmpty()) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val reqToken = ++openEntryDetailToken
        openEntryDetailExpectedEntryId = cleanEntryId
        openEntryDetailJob?.cancel()
        openEntryDetailJob = viewModelScope.launch {
            try {
                val detail = repository.directEntryService.getEntryDetail(cleanEntryId)
                if (!isSessionValid(expectedGen, expectedActorId) ||
                    openEntryDetailToken != reqToken ||
                    !openEntryDetailExpectedEntryId.equals(cleanEntryId, ignoreCase = true) ||
                    (detail.entryId.isNotBlank() && !detail.entryId.equals(cleanEntryId, ignoreCase = true))
                ) {
                    return@launch
                }
                _selectedEntryDetail.value = detail
                detail.workerId?.takeIf { DirectEntryContract.isUuid(it) }?.let { wid ->
                    loadWorkerProfileRevisions(wid, actorOverride = actor)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId) ||
                    openEntryDetailToken != reqToken ||
                    !openEntryDetailExpectedEntryId.equals(cleanEntryId, ignoreCase = true)
                ) {
                    return@launch
                }
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải chi tiết hồ sơ từ máy chủ.",
                    isError = true
                )
            }
        }
    }

    fun closeEntryDetail() {
        ++openEntryDetailToken
        openEntryDetailExpectedEntryId = null
        openEntryDetailJob?.cancel()
        openEntryDetailJob = null
        ++workerProfileDetailToken
        workerProfileDetailJob?.cancel()
        workerProfileDetailJob = null
        _selectedEntryDetail.value = null
        _selectedWorkerProfileDetail.value = null
        _workerProfileDetailLoading.value = false
        _adminDeleteEpisodeBusy.value = false
        _adminDeleteEpisodeError.value = null
    }

    fun clearAdminDeleteEpisodeError() {
        _adminDeleteEpisodeError.value = null
    }

    fun adminDeleteWorkerEpisode(
        entryId: String,
        expectedVersion: Int,
        reason: String
    ) {
        if (_adminDeleteEpisodeBusy.value) return
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) return
        val trimmedReason = reason.trim()
        if (trimmedReason.length !in 3..500 || DirectEntryContract.hasControlCharacter(trimmedReason)) {
            _adminDeleteEpisodeError.value = "Vui lòng nhập lý do xóa đợt làm việc từ 3 đến 500 ký tự."
            return
        }
        val sessionGuard = captureMutationSessionGuard()
        val deletedWorkerId = _selectedEntryDetail.value
            ?.takeIf { it.entryId.equals(cleanEntryId, ignoreCase = true) }
            ?.workerId
            ?: _workerRows.value.firstOrNull { it.entryId.equals(cleanEntryId, ignoreCase = true) }?.workerId
        _adminDeleteEpisodeBusy.value = true
        _adminDeleteEpisodeError.value = null
        viewModelScope.launch {
            try {
                repository.directEntryService.adminDeleteEpisode(
                    entryId = cleanEntryId,
                    expectedVersion = expectedVersion,
                    reason = trimmedReason
                )
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _workerRows.value = _workerRows.value.filterNot { it.entryId.equals(cleanEntryId, ignoreCase = true) }
                closeEntryDetail()
                showBanner("Đã xóa đợt làm việc thành công.")
                val activeTab = _activeWorkerTabKey.value
                if (activeTab.isNotBlank()) {
                    selectWorkerTab(activeTab)
                }
                val openStandaloneId = _standaloneWorkerProfileDetail.value?.workerId
                if (!openStandaloneId.isNullOrBlank() &&
                    (deletedWorkerId == null || openStandaloneId.equals(deletedWorkerId, ignoreCase = true))
                ) {
                    openStandaloneWorkerProfileDetail(openStandaloneId)
                }
                currentActor.value?.let { activeActor ->
                    loadHomeSummary(fresh = true, actorOverride = activeActor)
                }
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                when (e.backendCode) {
                    "EPISODE_ALREADY_DELETED" -> {
                        _workerRows.value = _workerRows.value.filterNot { it.entryId.equals(cleanEntryId, ignoreCase = true) }
                        closeEntryDetail()
                        showBanner(e.message)
                        val activeTab = _activeWorkerTabKey.value
                        if (activeTab.isNotBlank()) {
                            selectWorkerTab(activeTab)
                        }
                        val openStandaloneId = _standaloneWorkerProfileDetail.value?.workerId
                        if (!openStandaloneId.isNullOrBlank() &&
                            (deletedWorkerId == null || openStandaloneId.equals(deletedWorkerId, ignoreCase = true))
                        ) {
                            openStandaloneWorkerProfileDetail(openStandaloneId)
                        }
                    }
                    "EPISODE_VERSION_CONFLICT", "VERSION_CONFLICT" -> {
                        _adminDeleteEpisodeError.value = e.message
                        openEntryDetail(cleanEntryId)
                    }
                    else -> {
                        if (e.statusCode == 409) {
                            openEntryDetail(cleanEntryId)
                        }
                        _adminDeleteEpisodeError.value = e.message
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _adminDeleteEpisodeError.value = e.message ?: "Không thể xóa đợt làm việc."
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _adminDeleteEpisodeBusy.value = false
                }
            }
        }
    }

    fun openStandaloneWorkerProfileDetail(workerId: String, actorOverride: AppActor? = null) {
        val cleanId = workerId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++workerProfileDetailToken
        workerProfileDetailJob?.cancel()
        workerProfileDetailJob = viewModelScope.launch {
            _workerProfileDetailLoading.value = true
            try {
                val summary = repository.directEntryService.getWorkerProfile(
                    workerId = cleanId,
                    includeRevisions = true
                )
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _standaloneWorkerProfileDetail.value = summary
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    showBanner(
                        (e as? BackendApiException)?.message ?: "Không thể tải chi tiết hồ sơ định danh NLĐ.",
                        isError = true
                    )
                }
            } finally {
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _workerProfileDetailLoading.value = false
                }
            }
        }
    }

    fun closeStandaloneWorkerProfileDetail() {
        _standaloneWorkerProfileDetail.value = null
    }

    fun loadWorkerProfileRevisions(workerId: String, actorOverride: AppActor? = null) {
        val cleanId = workerId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++workerProfileDetailToken
        workerProfileDetailJob?.cancel()
        workerProfileDetailJob = viewModelScope.launch {
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }
                .onFailure { it.rethrowIfCancelled() }
                .getOrDefault("")
            if (workerIdentityUnavailableForHost == currentHost) {
                _selectedWorkerProfileDetail.value = null
                return@launch
            }
            _workerProfileDetailLoading.value = true
            try {
                val summary = repository.directEntryService.getWorkerProfile(
                    workerId = cleanId,
                    includeRevisions = true
                )
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _selectedWorkerProfileDetail.value = summary
                }
            } catch (e: BackendApiException) {
                if (workerProfileDetailToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.statusCode == 404 || e.kind == BackendFailureKind.NOT_FOUND) {
                    if (e.backendCode != "WORKER_PROFILE_NOT_FOUND") {
                        workerIdentityUnavailableForHost = currentHost
                        _workerIdentitySupported.value = false
                    }
                }
                _selectedWorkerProfileDetail.value = null
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _selectedWorkerProfileDetail.value = null
                }
            } finally {
                if (workerProfileDetailToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _workerProfileDetailLoading.value = false
                }
            }
        }
    }

    fun loadTransferNotifications(actorOverride: AppActor? = null, force: Boolean = false) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++transferNotificationsToken
        transferNotificationsJob?.cancel()
        transferNotificationsJob = viewModelScope.launch {
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
            if (force && workerIdentityUnavailableForHost == currentHost) {
                workerIdentityUnavailableForHost = null
                _workerIdentitySupported.value = true
            }
            if (workerIdentityUnavailableForHost == currentHost) {
                _transferNotifications.value = emptyList()
                _transferNotificationUnreadCount.value = 0
                return@launch
            }
            _transferNotificationsLoading.value = true
            try {
                val page = repository.directEntryService.fetchTransferNotifications(
                    includeResolved = false,
                    limit = 30,
                    clearSessionOn401 = false
                )
                if (transferNotificationsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _transferNotifications.value = page.items
                    _transferNotificationUnreadCount.value = page.unreadCount
                }
            } catch (e: BackendApiException) {
                if (transferNotificationsToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.statusCode == 404 || e.kind == BackendFailureKind.NOT_FOUND) {
                    // Prod pre-PR#87 returns 404 HTML -> hide silently, zero error banner!
                    workerIdentityUnavailableForHost = currentHost
                    _workerIdentitySupported.value = false
                    _transferNotifications.value = emptyList()
                    _transferNotificationUnreadCount.value = 0
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (transferNotificationsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _transferNotificationsLoading.value = false
                }
            }
        }
    }

    fun markTransferNotificationRead(notificationId: String) {
        val cleanId = notificationId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) return
        val actor = currentActor.value ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                repository.directEntryService.markTransferNotificationRead(notificationId = cleanId)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val nowIso = DirectEntryContract.todayIsoInHcm()
                val updated = _transferNotifications.value.map { item ->
                    if (item.notificationId == cleanId && item.readAt == null) {
                        item.copy(readAt = nowIso)
                    } else item
                }
                _transferNotifications.value = updated
                _transferNotificationUnreadCount.value = updated.count { it.readAt == null }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            }
        }
    }

    fun markAllTransferNotificationsRead() {
        val actor = currentActor.value ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                repository.directEntryService.markTransferNotificationRead(markAll = true)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val nowIso = DirectEntryContract.todayIsoInHcm()
                _transferNotifications.value = _transferNotifications.value.map { it.copy(readAt = it.readAt ?: nowIso) }
                _transferNotificationUnreadCount.value = 0
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể đánh dấu đã đọc tất cả thông báo.",
                    isError = true
                )
            }
        }
    }

    /**
     * Deep-links from a PM transfer/loan alert:
     * - CRITICAL PR #101 SAFETY GUARD: When `notificationKind == "TEMPORARY_LOAN"`, NEVER open
     *   Offboarding Direct Edit! Route to the Temporary Loan Approve/Reject dialog using `targetEntryId`.
     * - For `PERMANENT_TRANSFER`: marks read, switches to `WORKERS` (`managed` tab) and opens Direct Edit on `sourceEntryId`.
     */
    fun openTransferNotificationDeepLink(item: WorkerTransferNotificationItem) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        if (item.readAt == null) {
            markTransferNotificationRead(item.notificationId)
        }
        if (item.isTemporaryLoan) {
            val targetId = item.targetEntryId?.trim().orEmpty()
            if (DirectEntryContract.isUuid(targetId)) {
                _temporaryLoanDecisionTarget.value = TemporaryLoanDecisionTarget(
                    targetEntryId = targetId,
                    workerDisplayName = item.workerDisplayName,
                    sourceProjectName = item.sourceProjectName,
                    targetProjectName = item.targetProjectName,
                    actionSummary = item.actionSummary,
                    notificationId = item.notificationId
                )
            } else {
                showBanner("Không tìm thấy mã hồ sơ tăng cường để duyệt.", isError = true)
            }
            return
        }
        val canManaged = "managed" in actor.safeAllowedWorkerTabs
        _activeTransferOffboardingNotification.value = item
        navigateTo(MainDestination.WORKERS)
        if (canManaged) {
            selectWorkerTab(
                tabKey = "managed",
                search = "",
                projectId = item.sourceProjectId,
                recruiterId = null,
                employmentStatus = null,
                providerType = null,
                intakeConfirmationStatus = null,
                entryId = item.sourceEntryId,
                actorOverride = actor
            )
        }
        viewModelScope.launch {
            try {
                val detail = repository.directEntryService.getEntryDetail(item.sourceEntryId)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val matchedRow = _workerRows.value.firstOrNull { it.entryId.equals(item.sourceEntryId, ignoreCase = true) }
                if (matchedRow != null && matchedRow.allowedActions.directEdit) {
                    _directEditTarget.value = matchedRow to detail
                    _workerMutationError.value = null
                    loadCatalogIfNeeded(actor = actor, allowRowLevelAttempt = true)
                } else if (actor.hasCapability("entry_privileged_edit") || canManaged) {
                    val syntheticRow = WorkerProfileEntity(
                        cacheKey = "managed:${detail.entryId}",
                        scopeKey = "managed",
                        entryId = detail.entryId,
                        entryVersion = detail.version,
                        submissionState = "SUBMITTED",
                        employeeCode = detail.employeeCode,
                        displayName = detail.displayName,
                        projectId = detail.projectId,
                        projectDisplay = item.sourceProjectName.orEmpty(),
                        firstWorkDate = detail.firstWorkDate,
                        laborType = detail.laborType,
                        laborTypeDisplay = detail.laborTypeDisplay,
                        employmentStatus = detail.employmentStatus,
                        recruiterId = detail.recruiterId,
                        recruiterDisplay = detail.recruiterDisplay.orEmpty(),
                        paymentSummary = "",
                        pendingRequestSummary = "",
                        lastDecisionSummary = "",
                        isProjectManager = canManaged,
                        canView = true,
                        canViewPii = true,
                        canViewPayment = true,
                        canDirectEdit = true,
                        workerId = detail.workerId,
                        workerCode = detail.workerCode,
                        workerProfileVersion = detail.workerProfileVersion,
                        intakeConfirmationStatus = detail.intakeConfirmationStatus,
                        intakeConfirmedAt = detail.intakeConfirmedAt,
                        transferSourceEntryId = detail.transferSourceEntryId,
                        suggestedOffDate = detail.suggestedOffDate,
                        subsequentEpisodeFirstWorkDate = detail.subsequentEpisodeFirstWorkDate,
                        subsequentEpisodeProjectName = detail.subsequentEpisodeProjectName
                    )
                    _directEditTarget.value = syntheticRow to detail
                    _workerMutationError.value = null
                    loadCatalogIfNeeded(actor = actor, allowRowLevelAttempt = true)
                } else {
                    _activeTransferOffboardingNotification.value = null
                    _selectedEntryDetail.value = detail
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val msg = if (e.kind == BackendFailureKind.FORBIDDEN || e.statusCode == 403) {
                    "Bạn không còn quyền quản lý hoặc chốt nghỉ trên dự án nguồn của thông báo này."
                } else {
                    e.message
                }
                showBanner(msg, isError = true)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                showBanner(e.message ?: "Không thể mở hồ sơ nguồn từ thông báo chuyển dự án.", isError = true)
            }
        }
    }

    fun openTemporaryLoanDecisionFromHomeItem(item: HomeRecruitOpsPendingItem) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val targetId = item.targetEntryId?.trim().orEmpty()
        if (!DirectEntryContract.isUuid(targetId)) {
            showBanner("Không tìm thấy mã hồ sơ tăng cường để duyệt.", isError = true)
            return
        }
        _temporaryLoanDecisionTarget.value = TemporaryLoanDecisionTarget(
            targetEntryId = targetId,
            workerDisplayName = item.workerName,
            sourceProjectName = item.sourceProjectName,
            targetProjectName = item.targetProjectName ?: item.projectName,
            actionSummary = "NLĐ ${item.workerName} được dự án ${item.targetProjectName ?: item.projectName.orEmpty()} đề nghị đi làm tăng cường (giữ nguyên biên chế tại dự án ${item.sourceProjectName.orEmpty()}).",
            notificationId = item.notificationId
        )
    }

    fun dismissTemporaryLoanDecisionTarget() {
        _temporaryLoanDecisionTarget.value = null
    }

    fun submitTemporaryLoanDecision(
        targetEntryId: String,
        decision: String,
        note: String? = null,
        notificationId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner || _temporaryLoanDecisionBusy.value) return
        val cleanTargetId = targetEntryId.trim()
        if (!DirectEntryContract.isUuid(cleanTargetId)) {
            showBanner("Mã hồ sơ tăng cường không hợp lệ.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val normalizedDecision = decision.trim().uppercase(Locale.ROOT)
        val slot = "loan_decision:$cleanTargetId:$normalizedDecision"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$cleanTargetId|$normalizedDecision|${note.orEmpty().trim()}", "loan_dec")
        viewModelScope.launch {
            _temporaryLoanDecisionBusy.value = true
            try {
                val res = repository.directEntryService.submitTemporaryLoanDecision(
                    targetEntryId = cleanTargetId,
                    decision = normalizedDecision,
                    note = note,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _temporaryLoanDecisionTarget.value = null
                notificationId?.takeIf { DirectEntryContract.isUuid(it) }?.let { markTransferNotificationRead(it) }
                val bannerMsg = when {
                    res.alreadyConfirmed -> "Đề nghị tăng cường này đã được xác nhận trước đó."
                    res.alreadyRejected -> "Đề nghị tăng cường này đã bị từ chối trước đó."
                    normalizedDecision == "APPROVE" && res.duplicateKpiSuppressed ->
                        "Đã xác nhận tăng cường tạm thời (Không tính trùng KPI 30 ngày)."
                    normalizedDecision == "APPROVE" ->
                        "Đã xác nhận cho NLĐ tăng cường tạm thời."
                    else ->
                        "Đã từ chối đề nghị tăng cường tạm thời."
                }
                showBanner(bannerMsg)
                loadTransferNotifications(actorOverride = actor, force = true)
                if (_homeSummary.value != null) {
                    loadHomeSummary(fresh = true, actorOverride = actor)
                }
                if (_currentDestination.value == MainDestination.WORKERS && _activeWorkerTabKey.value.isNotBlank()) {
                    selectWorkerTab(_activeWorkerTabKey.value, actorOverride = actor)
                }
                onSuccess()
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner(
                        (e as? BackendApiException)?.message ?: "Không thể xử lý đề nghị tăng cường tạm thời.",
                        isError = true
                    )
                }
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _temporaryLoanDecisionBusy.value = false
                }
            }
        }
    }

    fun openProposeChange(worker: WorkerProfileEntity, actorOverride: AppActor? = null) {
        val cleanEntryId = worker.entryId.trim()
        if (cleanEntryId.isEmpty()) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (!worker.allowedActions.proposeChange) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val reqToken = ++openProposeChangeToken
        openProposeChangeExpectedEntryId = cleanEntryId
        openProposeChangeJob?.cancel()
        _activeTransferOffboardingNotification.value = null
        _workerMutationError.value = null
        loadCatalogIfNeeded(actor = actor, allowRowLevelAttempt = true)
        openProposeChangeJob = viewModelScope.launch {
            val detail = if (worker.allowedActions.view) {
                runCatching { repository.directEntryService.getEntryDetail(cleanEntryId) }
                    .onFailure { it.rethrowIfCancelled() }
                    .getOrNull()
            } else {
                null
            }
            if (!isSessionValid(expectedGen, expectedActorId) ||
                openProposeChangeToken != reqToken ||
                !openProposeChangeExpectedEntryId.equals(cleanEntryId, ignoreCase = true) ||
                (detail != null && detail.entryId.isNotBlank() && !detail.entryId.equals(cleanEntryId, ignoreCase = true))
            ) {
                return@launch
            }
            _proposeChangeTarget.value = worker to detail
        }
    }

    fun closeProposeChange() {
        ++openProposeChangeToken
        openProposeChangeExpectedEntryId = null
        openProposeChangeJob?.cancel()
        openProposeChangeJob = null
        _proposeChangeTarget.value = null
        _activeTransferOffboardingNotification.value = null
        _workerMutationError.value = null
    }

    fun submitProposeChange(
        entryId: String,
        targetKind: String,
        expectedVersion: Int,
        proposal: JSONObject,
        reason: String?
    ) {
        val actor = currentActor.value ?: return
        val canPropose = _proposeChangeTarget.value?.first?.allowedActions?.proposeChange == true ||
            actor.hasCapability("change_request_create")
        if (!canPropose) return
        if (_workerMutationBusy.value) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        _workerMutationBusy.value = true
        _workerMutationError.value = null
        viewModelScope.launch {
            try {
                val created = repository.directEntryService.createChangeRequest(
                    entryId = entryId,
                    targetKind = targetKind,
                    expectedVersion = expectedVersion,
                    proposal = proposal,
                    reason = reason
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                closeProposeChange()
                showBanner("Đã gửi đề xuất thay đổi (#${created.requestId.take(8)}).")
                selectWorkerTab(_activeWorkerTabKey.value)
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _workerMutationError.value = e.message
                if (e.kind == BackendFailureKind.CONFLICT) {
                    // Reload baseline from server on OCC conflict
                    val currentWorker = _proposeChangeTarget.value?.first
                    if (currentWorker != null && currentWorker.entryId.equals(entryId, ignoreCase = true)) {
                        val refreshed = runCatching { repository.directEntryService.getEntryDetail(entryId) }
                            .onFailure { it.rethrowIfCancelled() }
                            .getOrNull()
                        if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                        val latestWorker = _proposeChangeTarget.value?.first
                        if (refreshed != null &&
                            latestWorker != null &&
                            latestWorker.entryId.equals(entryId, ignoreCase = true)
                        ) {
                            _proposeChangeTarget.value = latestWorker.copy(entryVersion = refreshed.version) to refreshed
                        }
                    }
                    selectWorkerTab(_activeWorkerTabKey.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _workerMutationError.value = e.message ?: "Không thể gửi đề xuất thay đổi."
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    private fun cleanupAllDirectEditStagedFiles() {
        val currentMap = _directEditFileStatuses.value
        _directEditFileStatuses.value = emptyMap()
        currentMap.values.forEach { status ->
            discardDraftAttachment(status.stagedRef)
        }
    }

    fun openDirectEdit(worker: WorkerProfileEntity, actorOverride: AppActor? = null) {
        val cleanEntryId = worker.entryId.trim()
        if (cleanEntryId.isEmpty()) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (!worker.allowedActions.directEdit) {
            showBanner("Bạn không có quyền sửa trực tiếp hồ sơ này.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val reqToken = ++openDirectEditToken
        openDirectEditExpectedEntryId = cleanEntryId
        openDirectEditJob?.cancel()
        _activeTransferOffboardingNotification.value = null
        cleanupAllDirectEditStagedFiles()
        _directEditProfileSaveMessage.value = null
        _workerMutationError.value = null
        _directEditLoadingEntryId.value = cleanEntryId
        if (_catalog.value == null) {
            loadCatalogIfNeeded(actor = actor, allowRowLevelAttempt = true)
        }
        openDirectEditJob = viewModelScope.launch {
            try {
                val detail = repository.directEntryService.getEntryDetail(cleanEntryId)
                if (!isSessionValid(expectedGen, expectedActorId) ||
                    openDirectEditToken != reqToken ||
                    !openDirectEditExpectedEntryId.equals(cleanEntryId, ignoreCase = true) ||
                    (detail.entryId.isNotBlank() && !detail.entryId.equals(cleanEntryId, ignoreCase = true))
                ) {
                    return@launch
                }
                _directEditTarget.value = worker.copy(entryVersion = detail.version) to detail
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId) ||
                    openDirectEditToken != reqToken ||
                    !openDirectEditExpectedEntryId.equals(cleanEntryId, ignoreCase = true)
                ) {
                    return@launch
                }
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải hồ sơ gốc để sửa trực tiếp.",
                    isError = true
                )
            } finally {
                if (_directEditLoadingEntryId.value.equals(cleanEntryId, ignoreCase = true)) {
                    _directEditLoadingEntryId.value = null
                }
            }
        }
    }

    fun closeDirectEdit() {
        ++openDirectEditToken
        openDirectEditExpectedEntryId = null
        openDirectEditJob?.cancel()
        openDirectEditJob = null
        cleanupAllDirectEditStagedFiles()
        _directEditProfileSaveMessage.value = null
        _directEditLoadingEntryId.value = null
        _directEditTarget.value = null
        _activeTransferOffboardingNotification.value = null
        _workerMutationError.value = null
    }

    fun attachDirectEditStagedDocument(documentType: String, stagedRef: StagedDocumentRef) {
        val prev = _directEditFileStatuses.value[documentType]?.stagedRef
        if (prev != null && prev.localFilePath != stagedRef.localFilePath) {
            discardDraftAttachment(prev)
        }
        val kb = ((stagedRef.sizeBytes + 512L) / 1024L).coerceAtLeast(1L)
        val sizeLabel = if (kb >= 1024L) {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            "$kb KB"
        }
        val label = DirectEntryContract.directEditDocumentLabel(documentType)
        val pageHint = if (stagedRef.pageCount > 1) " · ${stagedRef.pageCount} trang PDF" else ""
        val status = DirectEditFileStatus(
            documentType = documentType,
            state = DirectEditFileState.SELECTED,
            message = "$label: Đã chọn tệp mới ($sizeLabel$pageHint), chờ lưu.",
            stagedRef = stagedRef
        )
        _directEditFileStatuses.value = _directEditFileStatuses.value + (documentType to status)
    }

    fun clearDirectEditStagedDocument(documentType: String) {
        val prev = _directEditFileStatuses.value[documentType] ?: return
        discardDraftAttachment(prev.stagedRef)
        _directEditFileStatuses.value = _directEditFileStatuses.value - documentType
    }

    fun retryDirectEditDocument(
        documentType: String,
        reason: String? = null
    ) {
        val actor = currentActor.value ?: return
        if (!actor.hasCapability("document_upload")) return
        if (_workerMutationBusy.value) return
        val target = _directEditTarget.value ?: return
        val fileStatus = _directEditFileStatuses.value[documentType] ?: return
        val stagedRef = fileStatus.stagedRef ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId

        _workerMutationBusy.value = true
        _workerMutationError.value = null
        val label = DirectEntryContract.directEditDocumentLabel(documentType)
        _directEditFileStatuses.value = _directEditFileStatuses.value + (
            documentType to fileStatus.copy(
                state = DirectEditFileState.UPLOADING,
                message = "$label: Đang thử tải lại..."
            )
        )

        viewModelScope.launch {
            try {
                val currentWorker = _directEditTarget.value?.first ?: target.first
                val currentDetail = _directEditTarget.value?.second ?: target.second
                val outcome = repository.directEntryService.uploadDirectEditDocument(
                    entryId = currentDetail.entryId,
                    expectedEntryVersion = currentDetail.version,
                    documentType = documentType,
                    stagedRef = stagedRef,
                    reason = reason
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val updatedFileVersions = if (outcome.ok) {
                    currentDetail.fileVersions + (documentType to outcome.documentVersion)
                } else {
                    currentDetail.fileVersions
                }
                val updatedDetail = currentDetail.copy(
                    version = outcome.entryVersion,
                    fileVersions = updatedFileVersions
                )
                _directEditTarget.value = currentWorker.copy(entryVersion = outcome.entryVersion) to updatedDetail

                if (!outcome.ok) {
                    if (outcome.code == "CONFLICT") {
                        val refreshed = runCatching { repository.directEntryService.getEntryDetail(currentDetail.entryId) }
                            .onFailure { it.rethrowIfCancelled() }
                            .getOrNull()
                        if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                        if (refreshed != null) {
                            _directEditTarget.value = currentWorker.copy(entryVersion = refreshed.version) to refreshed
                            if (_selectedEntryDetail.value?.entryId == refreshed.entryId) {
                                _selectedEntryDetail.value = refreshed
                            }
                        }
                    }
                    val errMsg = outcome.message
                        ?: DirectEntryContract.directEditDocumentErrorMessage(documentType, outcome.code)
                    _directEditFileStatuses.value = _directEditFileStatuses.value + (
                        documentType to DirectEditFileStatus(
                            documentType = documentType,
                            state = DirectEditFileState.ERROR,
                            message = errMsg,
                            stagedRef = stagedRef
                        )
                    )
                    _workerMutationError.value = errMsg
                } else {
                    discardDraftAttachment(stagedRef)
                    _directEditFileStatuses.value = _directEditFileStatuses.value + (
                        documentType to DirectEditFileStatus(
                            documentType = documentType,
                            state = DirectEditFileState.SAVED,
                            message = "$label: Đã tải lên và lưu thành công (v${outcome.documentVersion}).",
                            documentVersion = outcome.documentVersion,
                            stagedRef = null
                        )
                    )
                    val refreshed = runCatching { repository.directEntryService.getEntryDetail(currentDetail.entryId) }
                        .onFailure { it.rethrowIfCancelled() }
                        .getOrNull()
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    if (refreshed != null) {
                        _directEditTarget.value = currentWorker.copy(entryVersion = refreshed.version) to refreshed
                        if (_selectedEntryDetail.value?.entryId == refreshed.entryId) {
                            _selectedEntryDetail.value = refreshed
                        }
                    }
                    val hasOtherErrors = _directEditFileStatuses.value.values.any { it.state == DirectEditFileState.ERROR }
                    if (!hasOtherErrors) {
                        _workerMutationError.value = null
                    }
                    selectWorkerTab(_activeWorkerTabKey.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val errMsg = (e as? BackendApiException)?.message
                    ?: "$label: Không tải được tệp lên máy chủ. Vui lòng bấm Thử lại tệp này."
                _directEditFileStatuses.value = _directEditFileStatuses.value + (
                    documentType to DirectEditFileStatus(
                        documentType = documentType,
                        state = DirectEditFileState.ERROR,
                        message = errMsg,
                        stagedRef = stagedRef
                    )
                )
                _workerMutationError.value = errMsg
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    fun submitDirectEdit(
        entryId: String,
        expectedEntryVersion: Int,
        patch: JSONObject,
        reason: String?,
        workerProfilePatch: JSONObject? = null
    ) {
        val actor = currentActor.value ?: return
        if (_workerMutationBusy.value) return
        val canDirectEdit = actor.hasCapability("entry_privileged_edit") ||
            _directEditTarget.value?.first?.allowedActions?.directEdit == true
        val canUploadDocs = actor.hasCapability("document_upload")
        val hasRootProfilePatch = workerProfilePatch != null && workerProfilePatch.length() > 0
        val hasProfilePatch = patch.length() > 0 || hasRootProfilePatch
        if (hasProfilePatch && !canDirectEdit) return
        val pendingSpecs = if (canUploadDocs) {
            DirectEntryContract.DIRECT_EDIT_DOCUMENT_TYPES.filter { spec ->
                val st = _directEditFileStatuses.value[spec.type]
                st != null && st.stagedRef != null &&
                    (st.state == DirectEditFileState.SELECTED || st.state == DirectEditFileState.ERROR)
            }
        } else {
            emptyList()
        }
        if (!hasProfilePatch && !canUploadDocs) return
        if (!hasProfilePatch && pendingSpecs.isEmpty()) {
            _workerMutationError.value = "Bạn chưa thay đổi thông tin hoặc chọn tài liệu mới để lưu."
            return
        }

        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        _workerMutationBusy.value = true
        _workerMutationError.value = null
        viewModelScope.launch {
            var currentVersion = expectedEntryVersion
            var profileSavedNow = false
            try {
                val baselineDetail = _directEditTarget.value?.second
                val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
                val targetWorkerId = baselineDetail?.workerId?.takeIf { DirectEntryContract.isUuid(it) }
                var entryPatchToSend = patch

                // Route root identity/CCCD changes via POST /worker-profiles/{workerId}/privileged-edit when supported
                if (hasRootProfilePatch && targetWorkerId != null && workerIdentityUnavailableForHost != currentHost) {
                    val cleanReason = reason?.trim().orEmpty()
                    if (cleanReason.isEmpty()) {
                        _workerMutationError.value = "Bắt buộc nhập Lý do chỉnh sửa khi thay đổi CCCD hoặc thông tin định danh gốc."
                        return@launch
                    }
                    val expectedRootVersion = baselineDetail.workerProfileVersion
                        ?: runCatching {
                            repository.directEntryService.getWorkerProfile(targetWorkerId, includeRevisions = false).version
                        }.onFailure { it.rethrowIfCancelled() }.getOrDefault(1)
                    try {
                        val rootRes = repository.directEntryService.privilegedEditWorkerProfile(
                            workerId = targetWorkerId,
                            expectedVersion = expectedRootVersion,
                            patch = workerProfilePatch!!,
                            reason = cleanReason,
                            idempotencyKey = UUID.randomUUID().toString()
                        )
                        if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                        profileSavedNow = true
                        // Remove worker_details from episode patch since root profile privileged-edit synced episodes
                        val filtered = JSONObject(patch.toString())
                        filtered.remove("worker_details")
                        entryPatchToSend = filtered
                        val latestAfterRoot = runCatching { repository.directEntryService.getEntryDetail(entryId) }
                            .onFailure { it.rethrowIfCancelled() }
                            .getOrNull()
                        if (latestAfterRoot != null) {
                            currentVersion = latestAfterRoot.version
                            val curW = _directEditTarget.value?.first
                            if (curW != null) {
                                _directEditTarget.value = curW.copy(
                                    entryVersion = latestAfterRoot.version,
                                    workerProfileVersion = rootRes.version
                                ) to latestAfterRoot.copy(workerProfileVersion = rootRes.version)
                            }
                            if (_selectedEntryDetail.value?.entryId == entryId) {
                                _selectedEntryDetail.value = latestAfterRoot.copy(workerProfileVersion = rootRes.version)
                            }
                        }
                    } catch (rootErr: BackendApiException) {
                        if (rootErr.statusCode == 404 || rootErr.kind == BackendFailureKind.NOT_FOUND) {
                            workerIdentityUnavailableForHost = currentHost
                            _workerIdentitySupported.value = false
                            // Fall through to legacy /entries/{entryId}/privileged-edit
                        } else {
                            throw rootErr
                        }
                    }
                }

                if (entryPatchToSend.length() > 0) {
                    val refreshedDetail = repository.directEntryService.privilegedEditEntry(
                        entryId = entryId,
                        expectedEntryVersion = currentVersion,
                        patch = entryPatchToSend,
                        reason = reason,
                        baselineFallback = _directEditTarget.value?.second ?: baselineDetail
                    )
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    currentVersion = refreshedDetail.version
                    profileSavedNow = true
                    _directEditProfileSaveMessage.value =
                        "Thông tin hồ sơ (cá nhân, công việc, ngân hàng): Đã lưu thành công."
                    val currentWorker = _directEditTarget.value?.first
                    if (currentWorker != null) {
                        _directEditTarget.value = currentWorker.copy(entryVersion = refreshedDetail.version) to refreshedDetail
                    }
                    if (_selectedEntryDetail.value?.entryId == entryId) {
                        _selectedEntryDetail.value = refreshedDetail
                    }
                }

                if (pendingSpecs.isEmpty()) {
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    cleanupAllDirectEditStagedFiles()
                    _directEditProfileSaveMessage.value = null
                    _directEditTarget.value = null
                    _activeTransferOffboardingNotification.value = null
                    showBanner("Đã cập nhật hồ sơ thành công (phiên bản v$currentVersion).")
                    selectWorkerTab(_activeWorkerTabKey.value)
                    loadTransferNotifications()
                    return@launch
                }

                var anyFileFailed = false
                for (spec in pendingSpecs) {
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    val currentStatus = _directEditFileStatuses.value[spec.type] ?: continue
                    val stagedRef = currentStatus.stagedRef ?: continue
                    _directEditFileStatuses.value = _directEditFileStatuses.value + (
                        spec.type to currentStatus.copy(
                            state = DirectEditFileState.UPLOADING,
                            message = "${spec.label}: Đang tải tệp lên máy chủ..."
                        )
                    )
                    val outcome = repository.directEntryService.uploadDirectEditDocument(
                        entryId = entryId,
                        expectedEntryVersion = currentVersion,
                        documentType = spec.type,
                        stagedRef = stagedRef,
                        reason = reason
                    )
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    currentVersion = outcome.entryVersion
                    val latestTarget = _directEditTarget.value
                    if (latestTarget != null) {
                        val updatedFileVersions = if (outcome.ok) {
                            latestTarget.second.fileVersions + (spec.type to outcome.documentVersion)
                        } else {
                            latestTarget.second.fileVersions
                        }
                        _directEditTarget.value = latestTarget.first.copy(entryVersion = currentVersion) to
                            latestTarget.second.copy(
                                version = currentVersion,
                                fileVersions = updatedFileVersions
                            )
                    }

                    if (!outcome.ok) {
                        anyFileFailed = true
                        if (outcome.code == "CONFLICT") {
                            val refreshedConflict = runCatching { repository.directEntryService.getEntryDetail(entryId) }
                                .onFailure { it.rethrowIfCancelled() }
                                .getOrNull()
                            if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                            if (refreshedConflict != null) {
                                currentVersion = refreshedConflict.version
                                val curWorker = _directEditTarget.value?.first
                                if (curWorker != null) {
                                    _directEditTarget.value = curWorker.copy(entryVersion = refreshedConflict.version) to refreshedConflict
                                }
                                if (_selectedEntryDetail.value?.entryId == entryId) {
                                    _selectedEntryDetail.value = refreshedConflict
                                }
                            }
                        }
                        val errMsg = outcome.message
                            ?: DirectEntryContract.directEditDocumentErrorMessage(spec.type, outcome.code)
                        _directEditFileStatuses.value = _directEditFileStatuses.value + (
                            spec.type to DirectEditFileStatus(
                                documentType = spec.type,
                                state = DirectEditFileState.ERROR,
                                message = errMsg,
                                stagedRef = stagedRef
                            )
                        )
                    } else {
                        discardDraftAttachment(stagedRef)
                        _directEditFileStatuses.value = _directEditFileStatuses.value + (
                            spec.type to DirectEditFileStatus(
                                documentType = spec.type,
                                state = DirectEditFileState.SAVED,
                                message = "${spec.label}: Đã tải lên và lưu thành công (v${outcome.documentVersion}).",
                                documentVersion = outcome.documentVersion,
                                stagedRef = null
                            )
                        )
                    }
                }

                val refreshedAfterDocs = runCatching { repository.directEntryService.getEntryDetail(entryId) }
                    .onFailure { it.rethrowIfCancelled() }
                    .getOrNull()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                if (refreshedAfterDocs != null) {
                    val currentWorker = _directEditTarget.value?.first
                    if (currentWorker != null) {
                        _directEditTarget.value = currentWorker.copy(entryVersion = refreshedAfterDocs.version) to refreshedAfterDocs
                    }
                    if (_selectedEntryDetail.value?.entryId == entryId) {
                        _selectedEntryDetail.value = refreshedAfterDocs
                    }
                }

                selectWorkerTab(_activeWorkerTabKey.value)
                if (anyFileFailed) {
                    _workerMutationError.value = if (profileSavedNow || _directEditProfileSaveMessage.value != null) {
                        "Thông tin hồ sơ đã được lưu. Một số tài liệu chưa tải lên được — vui lòng kiểm tra từng tệp bên dưới và thử lại."
                    } else {
                        "Một số tài liệu chưa tải lên được — vui lòng kiểm tra từng tệp bên dưới và thử lại."
                    }
                } else {
                    cleanupAllDirectEditStagedFiles()
                    _directEditProfileSaveMessage.value = null
                    _directEditTarget.value = null
                    _activeTransferOffboardingNotification.value = null
                    showBanner(
                        if (hasProfilePatch) {
                            "Đã cập nhật hồ sơ và tài liệu đính kèm thành công."
                        } else {
                            "Đã tải lên tài liệu đính kèm thành công."
                        }
                    )
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val isVersionConflict = e.kind == BackendFailureKind.CONFLICT &&
                    (e.backendCode.isNullOrBlank() || e.backendCode in setOf("VERSION_CONFLICT", "CONFLICT", "ENTRY_VERSION_CONFLICT", "DOCUMENT_VERSION_CONFLICT"))
                if (isVersionConflict) {
                    // Version conflict: reload baseline from backend while preserving user's draft input
                    val currentWorker = _directEditTarget.value?.first
                    val latest = runCatching { repository.directEntryService.getEntryDetail(entryId) }
                        .onFailure { it.rethrowIfCancelled() }
                        .getOrNull()
                    if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                    if (currentWorker != null && latest != null) {
                        _directEditTarget.value = currentWorker.copy(entryVersion = latest.version) to latest
                    }
                    val conflictMsg = "Dữ liệu hồ sơ đã thay đổi trên máy chủ (phiên bản mới). Nội dung bạn đang nhập được giữ nguyên — vui lòng kiểm tra và bấm Lưu lại để xác nhận."
                    _workerMutationError.value = conflictMsg
                    showBanner(conflictMsg, isError = true)
                    selectWorkerTab(_activeWorkerTabKey.value)
                } else {
                    _workerMutationError.value = e.message
                    showBanner(e.message, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _workerMutationError.value = e.message ?: "Không thể cập nhật hồ sơ."
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _workerMutationBusy.value = false
                }
            }
        }
    }

    fun exportWorkersExcel(
        scopeKey: String,
        projectId: String?,
        recruiterId: String?,
        employmentStatus: String?,
        onReadyFile: (File) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val file = repository.directEntryService.exportWorkersExcel(
                    scope = scopeKey,
                    projectId = projectId,
                    recruiterId = recruiterId,
                    employmentStatus = employmentStatus
                )
                showBanner("Đã xuất tệp Excel: ${file.name}")
                onReadyFile(file)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể xuất tệp Excel từ máy chủ.",
                    isError = true
                )
            }
        }
    }

    fun downloadEntryDocument(
        downloadPath: String,
        fallbackFileName: String,
        onReadyFile: (File) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val file = repository.directEntryService.downloadEntryDocument(downloadPath, fallbackFileName)
                onReadyFile(file)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể tải tài liệu đính kèm.",
                    isError = true
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentGpsLocation(onReady: ((GpsSnapshot?) -> Unit)? = null) {
        val appContext = getApplication<Application>()
        val lmCheck = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lmCheck != null && !LocationManagerCompat.isLocationEnabled(lmCheck)) {
            _gpsSnapshot.value = null
            _gpsError.value = "Định vị (GPS) trên máy đang tắt. Hãy bật GPS để chấm công."
            _gpsLoading.value = false
            onReady?.invoke(null)
            return
        }
        _gpsLoading.value = true
        _gpsError.value = null
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    try {
                        val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)
                        val tokenSource = CancellationTokenSource()
                        val location = suspendCancellableCoroutine { cont ->
                            fusedClient.getCurrentLocation(
                                Priority.PRIORITY_HIGH_ACCURACY,
                                tokenSource.token
                            ).addOnSuccessListener { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }.addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                        } ?: run {
                            val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                            lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        }

                        if (location != null) {
                            val address = reverseGeocodeAddress(appContext, location.latitude, location.longitude)
                            GpsSnapshot(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                accuracyMeters = location.accuracy.coerceAtLeast(1.0f),
                                addressHint = address
                            )
                        } else {
                            null
                        }
                    } catch (e: Exception) {
                        e.rethrowIfCancelled()
                        null
                    }
                }
                _gpsSnapshot.value = snapshot
                if (snapshot == null) {
                    _gpsError.value = "Không lấy được tọa độ GPS thực tế từ thiết bị. Vui lòng bật Dịch vụ Vị trí."
                }
                onReady?.invoke(snapshot)
            } finally {
                _gpsLoading.value = false
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            val first = addresses?.firstOrNull()
            if (first != null) {
                buildString {
                    for (i in 0..first.maxAddressLineIndex) {
                        if (isNotEmpty()) append(", ")
                        append(first.getAddressLine(i))
                    }
                }.ifBlank { "Tọa độ GPS: %.5f, %.5f".format(Locale.US, lat, lng) }
            } else {
                "Tọa độ GPS: %.5f, %.5f".format(Locale.US, lat, lng)
            }
        } catch (_: Exception) {
            "Tọa độ GPS: %.5f, %.5f".format(Locale.US, lat, lng)
        }
    }

    // =========================================================================
    // Attendance Check-In & Durable Outbox Actions (Zero fake success)
    // =========================================================================

    fun syncAttendanceTimeAnchor(actor: AppActor? = currentActor.value, force: Boolean = false) {
        val resolvedActor = actor ?: return
        launchDeduplicatedSessionJob(
            key = "attendance_time_anchor",
            actorOverride = resolvedActor,
            force = force
        ) { targetActor, _ ->
            runCatching {
                repository.attendanceTimeAnchorManager.syncTimeAnchor(
                    appUserId = targetActor.appUserId,
                    force = force
                )
            }.onFailure { it.rethrowIfCancelled() }
        }
    }

    /**
     * Deduplicated initial load flow for the `Chấm công` screen (at most once per authenticated session generation).
     * Strict failure gates:
     * - If `GET /api/attendance/time` fails (and no valid anchor exists) -> does NOT call `check-in` or `history`.
     * - If `POST /api/attendance/check-in` fails -> does NOT call `history`.
     */
    fun ensureAttendanceInitialLoaded(
        actor: AppActor? = currentActor.value,
        forceTimeAnchor: Boolean = false
    ) {
        val resolvedActor = actor ?: return
        if (resolvedActor.appUserId.isBlank()) return
        launchDeduplicatedSessionJob(
            key = "attendance_initial_load",
            actorOverride = resolvedActor,
            force = false
        ) { targetActor, gen ->
            val isFirstLoadInSession = (attendanceInitialLoadedGen != gen)
            if (isFirstLoadInSession) {
                attendanceInitialLoadedGen = gen
                val anchorRes = runCatching {
                    repository.attendanceTimeAnchorManager.syncTimeAnchor(
                        appUserId = targetActor.appUserId,
                        force = forceTimeAnchor
                    )
                }.getOrElse { err ->
                    err.rethrowIfCancelled()
                    Result.failure(err)
                }
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob

                if (anchorRes.isSuccess) {
                    timeAnchorBackoffAttempt = 0
                    nextAllowedTimeAnchorSyncElapsedMs = 0L
                    val flushSummary = runCatching {
                        repository.attendanceOutboxService.flushRetryableOutbox(
                            appUserId = targetActor.appUserId,
                            scheduleWorkOnFailure = true
                        )
                    }.onFailure { it.rethrowIfCancelled() }.getOrNull()

                    if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob

                    val hadCheckInFailure = flushSummary != null &&
                        flushSummary.processedCount > 0 &&
                        flushSummary.syncedCount == 0 &&
                        (flushSummary.remainingRetryableCount > 0 || flushSummary.terminalFailureCount > 0)

                    val userKeyLower = targetActor.appUserId.trim().lowercase(Locale.ROOT)
                    val shouldFetchHistory = !hadCheckInFailure && (
                        (flushSummary != null && flushSummary.syncedCount > 0) ||
                            userKeyLower !in historyLoadedUserIds
                    )
                    if (shouldFetchHistory && WorkReportsContract.isUuid(targetActor.appUserId)) {
                        val histOk = runCatching {
                            val todayIso = resolveReferenceTodayIsoHcm(targetActor.appUserId)
                            val targetDateIso = _selectedAttendanceHistoryDateIso.value.trim()
                                .takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
                                ?.let { minOf(it, todayIso) }
                                ?: todayIso
                            _selectedAttendanceHistoryDateIso.value = targetDateIso
                            repository.attendanceOutboxService.syncServerHistoryForUser(
                                actor = targetActor,
                                referenceTodayIso = targetDateIso,
                                daysBack = 0,
                                maxPages = 1,
                                pageSize = 50
                            )
                            true
                        }.onFailure { it.rethrowIfCancelled() }.getOrDefault(false)
                        if (histOk) {
                            historyLoadedUserIds.add(userKeyLower)
                        }
                    }
                } else {
                    timeAnchorBackoffAttempt += 1
                    val backoffScheduleMs = longArrayOf(30_000L, 60_000L, 120_000L, 300_000L)
                    val delayMs = backoffScheduleMs[(timeAnchorBackoffAttempt - 1).coerceAtMost(backoffScheduleMs.lastIndex)]
                    nextAllowedTimeAnchorSyncElapsedMs = android.os.SystemClock.elapsedRealtime() + delayMs
                }
            } else {
                val nowElapsed = android.os.SystemClock.elapsedRealtime()
                val needsRefresh = (repository.attendanceTimeAnchorManager.millisUntilProactiveRefresh(targetActor.appUserId) ?: 0L) <= 0L
                if (needsRefresh && nowElapsed >= nextAllowedTimeAnchorSyncElapsedMs) {
                    val anchorRes = runCatching {
                        repository.attendanceTimeAnchorManager.syncTimeAnchor(
                            appUserId = targetActor.appUserId,
                            force = false
                        )
                    }.getOrElse { err ->
                        err.rethrowIfCancelled()
                        Result.failure(err)
                    }
                    if (anchorRes.isSuccess) {
                        timeAnchorBackoffAttempt = 0
                        nextAllowedTimeAnchorSyncElapsedMs = 0L
                    } else {
                        timeAnchorBackoffAttempt += 1
                        val backoffScheduleMs = longArrayOf(30_000L, 60_000L, 120_000L, 300_000L)
                        val delayMs = backoffScheduleMs[(timeAnchorBackoffAttempt - 1).coerceAtMost(backoffScheduleMs.lastIndex)]
                        nextAllowedTimeAnchorSyncElapsedMs = android.os.SystemClock.elapsedRealtime() + delayMs
                    }
                }
            }

            if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
            if (_myLeaveSummary.value == null && !_myLeaveLoading.value) {
                refreshMyLeaveSummary(year = _leaveYear.value, actor = targetActor)
            }
            if (_myExplanationsOverview.value == null && !_myExplanationsLoading.value) {
                refreshMyAttendanceExplanations(businessDate = _explanationSelectedDate.value, actor = targetActor)
            }
        }
    }

    fun selectAttendanceHistoryDate(
        dateIso: String,
        actorOverride: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actorOverride)
        val todayIso = if (resolvedActor != null && resolvedActor.appUserId.isNotBlank()) {
            resolveReferenceTodayIsoHcm(resolvedActor.appUserId)
        } else {
            DirectEntryContract.todayIsoInHcm()
        }
        val cleanDate = dateIso.trim().takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) } ?: todayIso
        val clampedDate = minOf(cleanDate, todayIso)
        _selectedAttendanceHistoryDateIso.value = clampedDate
        if (resolvedActor != null && resolvedActor.appUserId.isNotBlank()) {
            syncAttendanceHistoryFromServer(actor = resolvedActor, targetDateIso = clampedDate)
        }
    }

    fun setWorkReportFilterDate(dateIso: String?) {
        val clean = dateIso?.trim()?.takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
        if (clean == null) {
            _workReportFilterDate.value = null
            return
        }
        val todayIso = AttendanceExplanationContract.todayVietnamIsoDate()
        _workReportFilterDate.value = minOf(clean, todayIso)
    }

    fun syncAttendanceHistoryFromServer(
        actor: AppActor? = currentActor.value,
        targetDateIso: String? = null
    ) {
        val resolvedActor = actor ?: return
        if (resolvedActor.appUserId.isBlank()) return
        val todayIso = resolveReferenceTodayIsoHcm(resolvedActor.appUserId)
        val clampedTargetDate = (targetDateIso ?: _selectedAttendanceHistoryDateIso.value).trim()
            .takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
            ?.let { minOf(it, todayIso) }
            ?: todayIso
        _selectedAttendanceHistoryDateIso.value = clampedTargetDate
        launchDeduplicatedSessionJob(
            key = "attendance_history_sync:$clampedTargetDate",
            actorOverride = resolvedActor,
            force = targetDateIso != null
        ) { targetActor, gen ->
            val flushSummary = runCatching {
                repository.attendanceOutboxService.flushRetryableOutbox(
                    appUserId = targetActor.appUserId,
                    scheduleWorkOnFailure = true
                )
            }.onFailure { it.rethrowIfCancelled() }.getOrNull()
            if (!isSessionValid(gen, targetActor.appUserId) || !WorkReportsContract.isUuid(targetActor.appUserId)) {
                return@launchDeduplicatedSessionJob
            }
            val hadCheckInFailure = flushSummary != null &&
                flushSummary.processedCount > 0 &&
                flushSummary.syncedCount == 0 &&
                (flushSummary.remainingRetryableCount > 0 || flushSummary.terminalFailureCount > 0)
            if (hadCheckInFailure) {
                return@launchDeduplicatedSessionJob
            }
            val histOk = runCatching {
                repository.attendanceOutboxService.syncServerHistoryForUser(
                    actor = targetActor,
                    referenceTodayIso = clampedTargetDate,
                    daysBack = 0,
                    maxPages = 1,
                    pageSize = 50
                )
                true
            }.onFailure { it.rethrowIfCancelled() }.getOrDefault(false)
            if (histOk) {
                historyLoadedUserIds.add(targetActor.appUserId.trim().lowercase(Locale.ROOT))
            }
        }
    }

    fun millisUntilTimeAnchorRefresh(appUserId: String): Long? {
        return repository.attendanceTimeAnchorManager.millisUntilProactiveRefresh(appUserId)
    }

    fun snapshotAttendanceCaptureTime(appUserId: String? = currentActor.value?.appUserId): CapturedAttendanceTime? {
        val cleanId = appUserId?.trim().orEmpty()
        if (cleanId.isEmpty()) return null
        return repository.attendanceTimeAnchorManager.resolveCaptureTime(cleanId)
    }

    fun resolveReferenceTodayIsoHcm(appUserId: String): String {
        val eval = repository.attendanceTimeAnchorManager.evaluateAnchor(appUserId)
        val estEpoch = eval.estimatedServerNowEpochMs
        return if (estEpoch != null) {
            AttendanceTimeContract.formatEpochMillisInHcmIso(estEpoch).take(10)
        } else {
            DirectEntryContract.todayIsoInHcm()
        }
    }

    fun submitAttendanceCheckIn(
        photoFile: File,
        photoUri: String?,
        note: String,
        capturedTime: CapturedAttendanceTime? = null
    ) {
        val actor = currentActor.value ?: run {
            showBanner("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.", isError = true)
            return
        }
        val gps = _gpsSnapshot.value ?: run {
            showBanner("Chưa có tọa độ GPS thực tế. Vui lòng bấm làm mới GPS.", isError = true)
            return
        }
        if (_submittingAttendance.value) return
        _submittingAttendance.value = true
        viewModelScope.launch {
            try {
                val outcome = repository.attendanceOutboxService.submitCheckIn(
                    actor = actor,
                    latitude = gps.latitude,
                    longitude = gps.longitude,
                    accuracyMeters = gps.accuracyMeters,
                    addressHint = gps.addressHint,
                    sourcePhotoFile = photoFile,
                    sourcePhotoUri = photoUri,
                    note = note,
                    capturedTimeOverride = capturedTime
                )
                if (outcome.isSynced && WorkReportsContract.isUuid(actor.appUserId)) {
                    runCatching {
                        val todayIso = resolveReferenceTodayIsoHcm(actor.appUserId)
                        val targetDate = minOf(_selectedAttendanceHistoryDateIso.value, todayIso)
                        repository.attendanceOutboxService.syncServerHistoryForUser(
                            actor = actor,
                            referenceTodayIso = targetDate,
                            daysBack = 0,
                            maxPages = 1,
                            pageSize = 50
                        )
                        historyLoadedUserIds.add(actor.appUserId.trim().lowercase(Locale.ROOT))
                    }.onFailure { it.rethrowIfCancelled() }
                }
                // Only `SYNCED` has isError = false with "Đã chấm công"; offline QUEUED has "Đã lưu trên thiết bị, đang chờ đồng bộ"
                showBanner(outcome.userMessage, isError = !outcome.isSynced)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể thực hiện chấm công.",
                    isError = true
                )
            } finally {
                _submittingAttendance.value = false
            }
        }
    }

    fun retryAttendanceOutbox() {
        val actor = currentActor.value ?: return
        if (_submittingAttendance.value) return
        _submittingAttendance.value = true
        viewModelScope.launch {
            try {
                val summary = repository.attendanceOutboxService.flushRetryableOutbox(
                    appUserId = actor.appUserId,
                    scheduleWorkOnFailure = true
                )
                if (summary.syncedCount > 0 && WorkReportsContract.isUuid(actor.appUserId)) {
                    runCatching {
                        val todayIso = resolveReferenceTodayIsoHcm(actor.appUserId)
                        val targetDate = minOf(_selectedAttendanceHistoryDateIso.value, todayIso)
                        repository.attendanceOutboxService.syncServerHistoryForUser(
                            actor = actor,
                            referenceTodayIso = targetDate,
                            daysBack = 0,
                            maxPages = 1,
                            pageSize = 50
                        )
                        historyLoadedUserIds.add(actor.appUserId.trim().lowercase(Locale.ROOT))
                    }.onFailure { it.rethrowIfCancelled() }
                }
                when {
                    summary.processedCount == 0 && summary.remainingRetryableCount > 0 ->
                        showBanner("Đã lưu trên thiết bị, đang chờ đồng bộ khi có mạng.", isError = true)
                    summary.syncedCount > 0 && summary.remainingRetryableCount == 0 && summary.terminalFailureCount == 0 ->
                        showBanner("Đã chấm công (${summary.syncedCount} lượt đồng bộ thành công).", isError = false)
                    summary.syncedCount > 0 ->
                        showBanner("Đã đồng bộ ${summary.syncedCount}/${summary.processedCount} lượt chấm công.", isError = true)
                    else -> {
                        val latestRecord = attendanceRecords.value.firstOrNull { it.appUserId == actor.appUserId }
                        showBanner(
                            latestRecord?.statusMessage ?: "Chưa thể đồng bộ hàng đợi chấm công lên máy chủ.",
                            isError = true
                        )
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể đồng bộ hàng đợi chấm công.",
                    isError = true
                )
            } finally {
                _submittingAttendance.value = false
            }
        }
    }

    // =========================================================================
    // Leave Request ("Xin nghỉ") & Leave Approval ("Duyệt nghỉ") Actions
    // Strictly authority-driven from backend `/api/leave/me` & `/api/leave/approvals`
    // =========================================================================

    fun resolveVisibleAttendanceTabs(): List<AttendanceAreaTab> {
        return LeaveContract.resolveVisibleAttendanceTabs(
            authority = _myLeaveSummary.value?.authority,
            errorCode = _myLeaveErrorCode.value,
            explanationViewer = _myExplanationsOverview.value?.viewer,
            explanationInboxViewer = _explanationApprovalInbox.value?.viewer,
            explanationErrorCode = _myExplanationsErrorCode.value,
            explanationInboxErrorCode = _explanationInboxErrorCode.value
        )
    }

    fun selectAttendanceTab(tab: AttendanceAreaTab) {
        val visibleTabs = resolveVisibleAttendanceTabs()
        val safeTab = if (tab in visibleTabs) tab else AttendanceAreaTab.CHECK_IN
        _activeAttendanceTab.value = safeTab
        _leaveMutationError.value = null
        _explanationMutationError.value = null
        when (safeTab) {
            AttendanceAreaTab.CHECK_IN -> Unit
            AttendanceAreaTab.EXPLANATION -> {
                refreshMyAttendanceExplanations(businessDate = _explanationSelectedDate.value)
            }
            AttendanceAreaTab.LEAVE_REQUEST -> {
                ensureInitialLeaveDraftDay()
                if (_myLeaveSummary.value == null && !_myLeaveLoading.value) {
                    refreshMyLeaveSummary(year = _leaveYear.value)
                }
            }
            AttendanceAreaTab.EXPLANATION_APPROVAL -> {
                refreshExplanationApprovalInbox(
                    statusFilter = _explanationInboxStatusFilter.value,
                    page = _explanationInboxPage.value
                )
            }
            AttendanceAreaTab.LEAVE_APPROVAL -> {
                refreshLeaveApprovalInbox(
                    statusFilter = _leaveInboxStatusFilter.value,
                    page = _leaveInboxPage.value
                )
            }
        }
    }

    fun ensureInitialLeaveDraftDay() {
        val summary = _myLeaveSummary.value
        val defaultType = if (summary != null && summary.balance.availableUnits <= 0) "UNPAID" else "ANNUAL"
        if (leaveDraftDays.isEmpty()) {
            val defaultDate = summary?.asOfDate
                ?.takeIf { LeaveContract.isValidIsoDate(it) }
                ?: LeaveContract.todayVietnamIsoDate()
            leaveDraftDays.add(
                LeaveDraftDayInput(
                    leaveDate = defaultDate,
                    sessionCode = "FULL",
                    leaveType = defaultType
                )
            )
        } else if (summary != null && summary.balance.availableUnits <= 0 &&
            leaveDraftDays.size == 1 && leaveDraftDays[0].leaveType == "ANNUAL"
        ) {
            leaveDraftDays[0] = leaveDraftDays[0].copy(leaveType = "UNPAID")
        }
    }

    private fun nextIsoDateAfter(isoDate: String): String {
        if (!LeaveContract.isValidIsoDate(isoDate)) {
            return _myLeaveSummary.value?.asOfDate
                ?.takeIf { LeaveContract.isValidIsoDate(it) }
                ?: LeaveContract.todayVietnamIsoDate()
        }
        return runCatching {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(isoDate) ?: return@runCatching isoDate
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                time = parsed
                add(java.util.Calendar.DAY_OF_MONTH, 1)
            }
            sdf.format(cal.time)
        }.getOrDefault(isoDate)
    }

    fun addLeaveDraftDay() {
        if (leaveDraftDays.size >= 120) {
            _leaveMutationError.value = "Mỗi đơn chỉ được tối đa 120 dòng ngày/buổi nghỉ."
            return
        }
        _leaveMutationError.value = null
        val summary = _myLeaveSummary.value
        val baseDate = leaveDraftDays.lastOrNull()?.leaveDate
            ?: summary?.asOfDate
            ?: LeaveContract.todayVietnamIsoDate()
        val nextDate = if (leaveDraftDays.isEmpty()) baseDate else nextIsoDateAfter(baseDate)
        val defaultType = leaveDraftDays.lastOrNull()?.leaveType
            ?: if (summary != null && summary.balance.availableUnits <= 0) "UNPAID" else "ANNUAL"
        leaveDraftDays.add(
            LeaveDraftDayInput(
                leaveDate = nextDate,
                sessionCode = "FULL",
                leaveType = defaultType
            )
        )
    }

    fun applyLeaveDraftDateRange(
        startDateIso: String,
        endDateIso: String,
        leaveType: String = "ANNUAL",
        skipSundays: Boolean = false
    ): Boolean {
        _leaveMutationError.value = null
        val (generated, errorMessage) = LeaveContract.generateDraftDaysFromRange(
            startDateIso = startDateIso,
            endDateIso = endDateIso,
            leaveType = leaveType,
            sessionCode = "FULL",
            skipSundays = skipSundays
        )
        if (errorMessage != null) {
            _leaveMutationError.value = errorMessage
            return false
        }
        leaveDraftDays.clear()
        leaveDraftDays.addAll(generated)
        return true
    }

    fun removeLeaveDraftDay(id: String) {
        _leaveMutationError.value = null
        leaveDraftDays.removeAll { it.id == id }
        ensureInitialLeaveDraftDay()
    }

    fun updateLeaveDraftDayDate(id: String, leaveDate: String) {
        _leaveMutationError.value = null
        val index = leaveDraftDays.indexOfFirst { it.id == id }
        if (index >= 0) {
            leaveDraftDays[index] = leaveDraftDays[index].copy(leaveDate = leaveDate.trim())
        }
    }

    fun updateLeaveDraftDaySession(id: String, sessionCode: String) {
        _leaveMutationError.value = null
        val normalized = sessionCode.trim().uppercase(Locale.ROOT)
        if (normalized !in LeaveContract.SESSION_CODES) return
        val index = leaveDraftDays.indexOfFirst { it.id == id }
        if (index >= 0) {
            leaveDraftDays[index] = leaveDraftDays[index].copy(sessionCode = normalized)
        }
    }

    fun updateLeaveDraftDayType(id: String, leaveType: String) {
        _leaveMutationError.value = null
        val normalized = leaveType.trim().uppercase(Locale.ROOT)
        if (normalized !in LeaveContract.LEAVE_TYPES) return
        val index = leaveDraftDays.indexOfFirst { it.id == id }
        if (index >= 0) {
            leaveDraftDays[index] = leaveDraftDays[index].copy(leaveType = normalized)
        }
    }

    fun splitLeaveDraftDayToHalfDays(id: String) {
        if (leaveDraftDays.size >= 120) {
            _leaveMutationError.value = "Mỗi đơn chỉ được tối đa 120 dòng ngày/buổi nghỉ."
            return
        }
        _leaveMutationError.value = null
        val index = leaveDraftDays.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = leaveDraftDays[index]
        if (target.sessionCode != "FULL") return
        val primaryType = target.leaveType.trim().uppercase(Locale.ROOT).let {
            if (it in LeaveContract.LEAVE_TYPES) it else "ANNUAL"
        }
        val secondaryType = if (primaryType == "ANNUAL") "UNPAID" else "ANNUAL"
        val amRow = target.copy(sessionCode = "AM", leaveType = primaryType)
        val pmRow = LeaveDraftDayInput(
            leaveDate = target.leaveDate,
            sessionCode = "PM",
            leaveType = secondaryType
        )
        leaveDraftDays[index] = amRow
        leaveDraftDays.add(index + 1, pmRow)
    }

    fun autoAllocateLeaveDraftDaysByBalance() {
        _leaveMutationError.value = null
        val availableUnits = (_myLeaveSummary.value?.balance?.availableUnits ?: 0).coerceAtLeast(0)
        val allocated = LeaveContract.autoAllocateDraftDaysByBalance(
            days = leaveDraftDays.toList(),
            availableUnits = availableUnits
        )
        leaveDraftDays.clear()
        leaveDraftDays.addAll(allocated)
    }

    fun updateLeaveDraftReason(reason: String) {
        _leaveMutationError.value = null
        _leaveDraftReason.value = reason
    }

    fun clearLeaveMutationError() {
        _leaveMutationError.value = null
    }

    fun setLeaveYear(year: Int) {
        if (year < 2000 || year > 2100) return
        _leaveYear.value = year
        refreshMyLeaveSummary(year = year)
    }

    fun refreshMyLeaveSummary(
        year: Int = _leaveYear.value,
        actor: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actor) ?: run {
            val acc = _myLeaveSummary.value?.account ?: return
            if (lastBoundActorFromRepo) return
            AppActor(
                appUserId = acc.appUserId,
                displayName = acc.displayName,
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null
            )
        }
        launchDeduplicatedSessionJob(
            key = "leave_me:$year",
            actorOverride = resolvedActor
        ) { targetActor, gen ->
            _myLeaveLoading.value = true
            _myLeaveError.value = null
            _myLeaveErrorCode.value = null
            try {
                val summary = repository.leaveService.fetchMyLeaveSummary(leaveYear = year)
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _myLeaveSummary.value = summary
                tryExtractActorFullNameFromCatalogAndLeave(targetActor, _catalog.value, summary)?.let { fullName ->
                    repository.updateResolvedActorDisplayName(targetActor.appUserId, fullName)
                }
                _leaveYear.value = summary.leaveYear
                _myLeaveError.value = null
                _myLeaveErrorCode.value = null
                ensureInitialLeaveDraftDay()

                val visibleTabs = resolveVisibleAttendanceTabs()
                if (_activeAttendanceTab.value !in visibleTabs) {
                    _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                }
                if (summary.authority.canApproveRequests &&
                    !summary.authority.isSharedNonEmployee &&
                    (_activeAttendanceTab.value == AttendanceAreaTab.LEAVE_APPROVAL || _leaveApprovalInbox.value != null)
                ) {
                    refreshLeaveApprovalInbox(
                        statusFilter = _leaveInboxStatusFilter.value,
                        page = _leaveInboxPage.value
                    )
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _myLeaveError.value = e.message
                _myLeaveErrorCode.value = e.backendCode
                if (e.backendCode == "LEAVE_SHARED_ACCOUNT_FORBIDDEN") {
                    _myLeaveSummary.value = null
                    _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _myLeaveError.value = e.message ?: "Không thể tải thông tin phép cá nhân."
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _myLeaveLoading.value = false
                }
            }
        }
    }

    fun submitLeaveRequest(onSuccess: (() -> Unit)? = null) {
        if (_leaveMutationBusy.value) return
        val daysSnapshot = leaveDraftDays.toList()
        val reasonSnapshot = _leaveDraftReason.value
        val summary = _myLeaveSummary.value
        val validationError = LeaveContract.validateCreateDraftInput(
            days = daysSnapshot,
            reason = reasonSnapshot,
            leaveYear = summary?.leaveYear,
            availableUnits = summary?.balance?.availableUnits
        )
        if (validationError != null) {
            _leaveMutationError.value = validationError
            showBanner(validationError, isError = true)
            return
        }
        _leaveMutationBusy.value = true
        _leaveMutationError.value = null
        viewModelScope.launch {
            try {
                repository.leaveService.createLeaveRequest(
                    days = daysSnapshot,
                    reason = reasonSnapshot
                )
                leaveDraftDays.clear()
                ensureInitialLeaveDraftDay()
                _leaveDraftReason.value = ""
                showBanner("Đã gửi đơn xin nghỉ phép thành công.")
                refreshMyLeaveSummary(year = _leaveYear.value)
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _leaveMutationError.value = e.message
                showBanner(e.message, isError = true)
                if (e.kind == BackendFailureKind.CONFLICT ||
                    e.backendCode == "LEAVE_ROW_VERSION_CONFLICT" ||
                    e.backendCode == "LEAVE_INVALID_STATE_TRANSITION"
                ) {
                    refreshMyLeaveSummary(year = _leaveYear.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val msg = e.message ?: "Không thể gửi đơn xin nghỉ phép."
                _leaveMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                _leaveMutationBusy.value = false
            }
        }
    }

    fun withdrawLeaveRequest(
        request: LeaveRequestProjection,
        reason: String?,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_leaveMutationBusy.value) return
        val actorId = currentActor.value?.appUserId ?: _myLeaveSummary.value?.authority?.appUserId
        if (!LeaveContract.canWithdrawOwnLeaveRequest(actorId, request)) {
            val msg = "Đơn này không ở trạng thái Chờ duyệt hoặc không thuộc quyền tự rút của bạn."
            _leaveMutationError.value = msg
            showBanner(msg, isError = true)
            return
        }
        _leaveMutationBusy.value = true
        _leaveMutationError.value = null
        viewModelScope.launch {
            try {
                repository.leaveService.withdrawLeaveRequest(
                    requestId = request.requestId,
                    expectedRowVersion = request.rowVersion,
                    reason = reason
                )
                showBanner("Đã rút đơn xin nghỉ phép.")
                refreshMyLeaveSummary(year = _leaveYear.value)
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _leaveMutationError.value = e.message
                showBanner(e.message, isError = true)
                if (e.kind == BackendFailureKind.CONFLICT ||
                    e.backendCode == "LEAVE_ROW_VERSION_CONFLICT" ||
                    e.backendCode == "LEAVE_INVALID_STATE_TRANSITION"
                ) {
                    refreshMyLeaveSummary(year = _leaveYear.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val msg = e.message ?: "Không thể rút đơn xin nghỉ phép."
                _leaveMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                _leaveMutationBusy.value = false
            }
        }
    }

    fun setLeaveInboxFilter(statusFilter: String) {
        val clean = statusFilter.trim().uppercase(Locale.ROOT)
        if (clean !in LeaveContract.REQUEST_STATUS_FILTERS) return
        _leaveInboxStatusFilter.value = clean
        _leaveInboxPage.value = 1
        refreshLeaveApprovalInbox(statusFilter = clean, page = 1)
    }

    fun setLeaveInboxPage(page: Int) {
        val safePage = page.coerceAtLeast(1)
        _leaveInboxPage.value = safePage
        refreshLeaveApprovalInbox(statusFilter = _leaveInboxStatusFilter.value, page = safePage)
    }

    fun setLeaveInboxAdvancedFilters(
        search: String = _leaveInboxSearch.value,
        leaveType: String = _leaveInboxLeaveTypeFilter.value,
        unitKind: String = _leaveInboxUnitKindFilter.value,
        fromDate: String = _leaveInboxFromDate.value,
        toDate: String = _leaveInboxToDate.value
    ) {
        val cleanSearch = search.replace("\n", " ").replace("\r", " ").take(120)
        val cleanType = leaveType.trim().uppercase(Locale.ROOT).let {
            if (it in LeaveContract.LEAVE_TYPES) it else "ALL"
        }
        val cleanUnit = unitKind.trim().uppercase(Locale.ROOT).let {
            if (it in LeaveContract.UNIT_KINDS) it else "ALL"
        }
        val cleanFrom = fromDate.trim()
        val cleanTo = toDate.trim()
        if (
            cleanFrom.isNotEmpty() && LeaveContract.isValidIsoDate(cleanFrom) &&
            cleanTo.isNotEmpty() && LeaveContract.isValidIsoDate(cleanTo) &&
            cleanFrom > cleanTo
        ) {
            _leaveInboxError.value = "Khoảng ngày không hợp lệ: Từ ngày phải nhỏ hơn hoặc bằng Đến ngày."
            return
        }
        _leaveInboxSearch.value = cleanSearch
        _leaveInboxLeaveTypeFilter.value = cleanType
        _leaveInboxUnitKindFilter.value = cleanUnit
        _leaveInboxFromDate.value = cleanFrom
        _leaveInboxToDate.value = cleanTo
        _leaveInboxPage.value = 1
        refreshLeaveApprovalInbox(
            statusFilter = _leaveInboxStatusFilter.value,
            page = 1,
            search = cleanSearch,
            leaveType = cleanType,
            unitKind = cleanUnit,
            fromDate = cleanFrom,
            toDate = cleanTo
        )
    }

    fun clearLeaveInboxFilters() {
        _leaveInboxSearch.value = ""
        _leaveInboxLeaveTypeFilter.value = "ALL"
        _leaveInboxUnitKindFilter.value = "ALL"
        _leaveInboxFromDate.value = ""
        _leaveInboxToDate.value = ""
        _leaveInboxPage.value = 1
        refreshLeaveApprovalInbox(
            statusFilter = _leaveInboxStatusFilter.value,
            page = 1,
            search = "",
            leaveType = "ALL",
            unitKind = "ALL",
            fromDate = "",
            toDate = ""
        )
    }

    fun refreshLeaveApprovalInbox(
        statusFilter: String = _leaveInboxStatusFilter.value,
        page: Int = _leaveInboxPage.value,
        search: String = _leaveInboxSearch.value,
        leaveType: String = _leaveInboxLeaveTypeFilter.value,
        unitKind: String = _leaveInboxUnitKindFilter.value,
        fromDate: String = _leaveInboxFromDate.value,
        toDate: String = _leaveInboxToDate.value
    ) {
        val authority = _myLeaveSummary.value?.authority
        if (authority != null && (!authority.canApproveRequests || authority.isSharedNonEmployee)) {
            _leaveApprovalInbox.value = null
            return
        }
        val safePage = page.coerceAtLeast(1)
        val limit = LEAVE_INBOX_PAGE_SIZE
        val offset = (safePage - 1) * limit
        _leaveInboxLoading.value = true
        _leaveInboxError.value = null
        viewModelScope.launch {
            try {
                val inbox = repository.leaveService.fetchApprovalInbox(
                    statusFilter = statusFilter,
                    limit = limit,
                    offset = offset,
                    search = search.trim().ifEmpty { null },
                    leaveType = leaveType.takeIf { it != "ALL" },
                    unitKind = unitKind.takeIf { it != "ALL" },
                    fromDate = fromDate.trim().takeIf { LeaveContract.isValidIsoDate(it) },
                    toDate = toDate.trim().takeIf { LeaveContract.isValidIsoDate(it) }
                )
                _leaveApprovalInbox.value = inbox
                _leaveInboxError.value = null
            } catch (e: BackendApiException) {
                _leaveInboxError.value = e.message
                if (e.kind == BackendFailureKind.FORBIDDEN || e.backendCode == "LEAVE_APPROVAL_FORBIDDEN") {
                    _leaveApprovalInbox.value = null
                    if (_activeAttendanceTab.value == AttendanceAreaTab.LEAVE_APPROVAL) {
                        _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _leaveInboxError.value = e.message ?: "Không thể tải danh sách đơn cần duyệt."
            } finally {
                _leaveInboxLoading.value = false
            }
        }
    }

    fun openLeaveEmployeeHistory(target: LeaveEmployeeHistoryTarget) {
        val defaultYear = LeaveContract.currentVietnamLeaveYear()
        _leaveEmployeeHistoryTarget.value = target
        _leaveEmployeeHistoryYear.value = defaultYear
        _leaveEmployeeHistoryYearMonth.value = "ALL"
        _leaveEmployeeHistoryStatus.value = "ALL"
        _leaveEmployeeHistoryPage.value = 1
        _leaveEmployeeHistoryData.value = null
        _leaveEmployeeHistoryError.value = null
        refreshLeaveEmployeeHistory(
            targetUserId = target.appUserId,
            year = defaultYear,
            yearMonth = "ALL",
            status = "ALL",
            page = 1
        )
    }

    fun closeLeaveEmployeeHistory() {
        ++leaveEmployeeHistoryFetchToken
        leaveEmployeeHistoryFetchJob?.cancel()
        _leaveEmployeeHistoryTarget.value = null
        _leaveEmployeeHistoryLoading.value = false
        _leaveEmployeeHistoryError.value = null
    }

    fun setLeaveEmployeeHistoryFilters(
        year: Int = _leaveEmployeeHistoryYear.value,
        yearMonth: String = _leaveEmployeeHistoryYearMonth.value,
        status: String = _leaveEmployeeHistoryStatus.value
    ) {
        val target = _leaveEmployeeHistoryTarget.value ?: return
        val cleanStatus = status.trim().uppercase(Locale.ROOT).let {
            if (it in LeaveContract.REQUEST_STATUS_FILTERS) it else "ALL"
        }
        val normalizedYearMonth = if (yearMonth == "ALL" || !yearMonth.startsWith("$year-")) {
            "ALL"
        } else {
            yearMonth
        }
        _leaveEmployeeHistoryYear.value = year
        _leaveEmployeeHistoryYearMonth.value = normalizedYearMonth
        _leaveEmployeeHistoryStatus.value = cleanStatus
        _leaveEmployeeHistoryPage.value = 1
        refreshLeaveEmployeeHistory(
            targetUserId = target.appUserId,
            year = year,
            yearMonth = normalizedYearMonth,
            status = cleanStatus,
            page = 1
        )
    }

    fun setLeaveEmployeeHistoryPage(page: Int) {
        val target = _leaveEmployeeHistoryTarget.value ?: return
        val safePage = page.coerceAtLeast(1)
        _leaveEmployeeHistoryPage.value = safePage
        refreshLeaveEmployeeHistory(
            targetUserId = target.appUserId,
            year = _leaveEmployeeHistoryYear.value,
            yearMonth = _leaveEmployeeHistoryYearMonth.value,
            status = _leaveEmployeeHistoryStatus.value,
            page = safePage
        )
    }

    fun refreshLeaveEmployeeHistory(
        targetUserId: String = _leaveEmployeeHistoryTarget.value?.appUserId.orEmpty(),
        year: Int = _leaveEmployeeHistoryYear.value,
        yearMonth: String = _leaveEmployeeHistoryYearMonth.value,
        status: String = _leaveEmployeeHistoryStatus.value,
        page: Int = _leaveEmployeeHistoryPage.value
    ) {
        if (targetUserId.isBlank()) return
        val token = ++leaveEmployeeHistoryFetchToken
        leaveEmployeeHistoryFetchJob?.cancel()
        val limit = 10
        val offset = ((page.coerceAtLeast(1)) - 1) * limit
        _leaveEmployeeHistoryLoading.value = true
        _leaveEmployeeHistoryError.value = null
        leaveEmployeeHistoryFetchJob = viewModelScope.launch {
            try {
                val res = repository.leaveService.fetchEmployeeLeaveHistory(
                    appUserId = targetUserId,
                    year = if (yearMonth == "ALL") year else null,
                    yearMonth = yearMonth.takeIf { it != "ALL" },
                    statusFilter = status,
                    limit = limit,
                    offset = offset
                )
                if (token != leaveEmployeeHistoryFetchToken) return@launch
                _leaveEmployeeHistoryData.value = res
                _leaveEmployeeHistoryError.value = null
            } catch (e: BackendApiException) {
                if (token != leaveEmployeeHistoryFetchToken) return@launch
                _leaveEmployeeHistoryError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != leaveEmployeeHistoryFetchToken) return@launch
                _leaveEmployeeHistoryError.value = e.message ?: "Không thể tải lịch sử nghỉ phép nhân sự."
            } finally {
                if (token == leaveEmployeeHistoryFetchToken) {
                    _leaveEmployeeHistoryLoading.value = false
                }
            }
        }
    }

    fun decideLeaveRequest(
        request: LeaveRequestProjection,
        decision: String,
        reason: String?,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_leaveMutationBusy.value) return
        val actorId = currentActor.value?.appUserId ?: _myLeaveSummary.value?.authority?.appUserId
        val (isValid, validationError) = LeaveContract.validateApproverDecisionInput(
            actorAppUserId = actorId,
            request = request,
            decision = decision,
            reason = reason.orEmpty()
        )
        if (!isValid) {
            val msg = validationError ?: "Quyết định xử lý đơn không hợp lệ."
            _leaveMutationError.value = msg
            showBanner(msg, isError = true)
            return
        }
        _leaveMutationBusy.value = true
        _leaveMutationError.value = null
        viewModelScope.launch {
            try {
                val cleanDecision = decision.trim().uppercase(Locale.ROOT)
                repository.leaveService.decideLeaveRequest(
                    requestId = request.requestId,
                    decision = cleanDecision,
                    expectedRowVersion = request.rowVersion,
                    reason = reason
                )
                val successMsg = when (cleanDecision) {
                    "APPROVE" -> "Đã duyệt đơn nghỉ phép."
                    "REJECT" -> "Đã từ chối đơn nghỉ phép."
                    "CANCEL_APPROVED" -> "Đã hủy đơn nghỉ phép đã duyệt và hoàn phép."
                    else -> "Đã cập nhật quyết định duyệt nghỉ phép."
                }
                showBanner(successMsg)
                refreshLeaveApprovalInbox(
                    statusFilter = _leaveInboxStatusFilter.value,
                    page = _leaveInboxPage.value
                )
                refreshMyLeaveSummary(year = _leaveYear.value)
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _leaveMutationError.value = e.message
                showBanner(e.message, isError = true)
                if (e.kind == BackendFailureKind.CONFLICT ||
                    e.backendCode == "LEAVE_ROW_VERSION_CONFLICT" ||
                    e.backendCode == "LEAVE_INVALID_STATE_TRANSITION"
                ) {
                    refreshLeaveApprovalInbox(
                        statusFilter = _leaveInboxStatusFilter.value,
                        page = _leaveInboxPage.value
                    )
                    refreshMyLeaveSummary(year = _leaveYear.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val msg = e.message ?: "Không thể gửi quyết định xử lý đơn nghỉ phép."
                _leaveMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                _leaveMutationBusy.value = false
            }
        }
    }

    // =========================================================================
    // Attendance Explanation ("Giải trình chấm công" & "Xét duyệt giải trình")
    // Strictly authority-driven from backend `/api/attendance/explanations*`
    // =========================================================================

    fun clearExplanationMutationError() {
        _explanationMutationError.value = null
    }

    fun setExplanationSelectedDate(businessDate: String) {
        val cleanDate = businessDate.trim()
        if (!AttendanceExplanationContract.isValidIsoDate(cleanDate)) {
            val msg = AttendanceExplanationContract.ERROR_MESSAGES.getValue("ATTENDANCE_EXPLANATION_DATE_INVALID")
            _explanationMutationError.value = msg
            showBanner(msg, isError = true)
            return
        }
        val todayLocal = _myExplanationsOverview.value?.todayLocal
            ?.takeIf { AttendanceExplanationContract.isValidIsoDate(it) }
            ?: AttendanceExplanationContract.todayVietnamIsoDate()
        val clampedDate = minOf(cleanDate, todayLocal)
        _explanationMutationError.value = null
        _explanationSelectedDate.value = clampedDate
        refreshMyAttendanceExplanations(businessDate = clampedDate)
    }

    fun refreshMyAttendanceExplanations(
        businessDate: String? = _explanationSelectedDate.value,
        actor: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actor) ?: run {
            val viewerId = _myExplanationsOverview.value?.viewer?.appUserId ?: return
            if (lastBoundActorFromRepo) return
            AppActor(
                appUserId = viewerId,
                displayName = "",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null
            )
        }
        val cleanDate = businessDate?.trim()?.takeIf { AttendanceExplanationContract.isValidIsoDate(it) }
        myExplanationsFetchJob = launchDeduplicatedSessionJob(
            key = "attendance_explanations:${cleanDate.orEmpty()}",
            actorOverride = resolvedActor
        ) { targetActor, gen ->
            _myExplanationsLoading.value = true
            _myExplanationsError.value = null
            _myExplanationsErrorCode.value = null
            try {
                val overview = repository.attendanceExplanationService.fetchMyExplanationsOverview(
                    businessDate = cleanDate,
                    limit = LEAVE_INBOX_PAGE_SIZE,
                    offset = 0
                )
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _myExplanationsOverview.value = overview
                _explanationSelectedDate.value = overview.selectedDate
                _myExplanationsError.value = null
                _myExplanationsErrorCode.value = null

                val visibleTabs = resolveVisibleAttendanceTabs()
                if (_activeAttendanceTab.value !in visibleTabs) {
                    _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                }
                if (overview.viewer.canApproveExplanations &&
                    !overview.viewer.isSharedNonEmployee &&
                    (_activeAttendanceTab.value == AttendanceAreaTab.EXPLANATION_APPROVAL ||
                        _explanationApprovalInbox.value != null)
                ) {
                    refreshExplanationApprovalInbox(
                        statusFilter = _explanationInboxStatusFilter.value,
                        page = _explanationInboxPage.value
                    )
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(gen, targetActor.appUserId)) return@launchDeduplicatedSessionJob
                _myExplanationsError.value = e.message
                _myExplanationsErrorCode.value = e.backendCode
                if (e.backendCode == "ATTENDANCE_EXPLANATION_ACCESS_DENIED" ||
                    e.backendCode == "LEAVE_SHARED_ACCOUNT_FORBIDDEN"
                ) {
                    _myExplanationsOverview.value = null
                    val visibleTabs = resolveVisibleAttendanceTabs()
                    if (_activeAttendanceTab.value !in visibleTabs) {
                        _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _myExplanationsError.value = e.message ?: "Không thể tải dữ liệu giải trình chấm công."
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _myExplanationsLoading.value = false
                }
            }
        }
    }

    fun submitAttendanceExplanation(
        businessDate: String = _explanationSelectedDate.value,
        slotCode: String,
        reason: String,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_explanationMutationBusy.value) return
        val cleanDate = businessDate.trim()
        val cleanSlot = slotCode.trim().uppercase(Locale.ROOT)
        val todayLocal = _myExplanationsOverview.value?.todayLocal
        val validationError = AttendanceExplanationContract.validateSubmitInput(
            businessDate = cleanDate,
            slotCode = cleanSlot,
            reason = reason,
            todayLocal = todayLocal
        )
        if (validationError != null) {
            _explanationMutationError.value = validationError
            showBanner(validationError, isError = true)
            return
        }
        _explanationMutationBusy.value = true
        _explanationMutationError.value = null
        viewModelScope.launch {
            try {
                repository.attendanceExplanationService.submitExplanation(
                    businessDate = cleanDate,
                    slotCode = cleanSlot,
                    reason = reason
                )
                showBanner("Đã gửi giải trình chấm công thành công.")
                refreshMyAttendanceExplanations(businessDate = cleanDate)
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _explanationMutationError.value = e.message
                showBanner(e.message, isError = true)
                if (AttendanceExplanationContract.isConflictError(e.statusCode, e.backendCode)) {
                    refreshMyAttendanceExplanations(businessDate = cleanDate)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val msg = e.message ?: "Không thể gửi giải trình chấm công."
                _explanationMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                _explanationMutationBusy.value = false
            }
        }
    }

    fun setExplanationInboxFilter(statusFilter: String) {
        val clean = statusFilter.trim().uppercase(Locale.ROOT)
        if (clean !in AttendanceExplanationContract.APPROVAL_STATUS_FILTERS) return
        _explanationInboxStatusFilter.value = clean
        _explanationInboxPage.value = 1
        refreshExplanationApprovalInbox(statusFilter = clean, page = 1)
    }

    fun setExplanationInboxPage(page: Int) {
        val safePage = page.coerceAtLeast(1)
        _explanationInboxPage.value = safePage
        refreshExplanationApprovalInbox(
            statusFilter = _explanationInboxStatusFilter.value,
            page = safePage
        )
    }

    fun refreshExplanationApprovalInbox(
        statusFilter: String = _explanationInboxStatusFilter.value,
        page: Int = _explanationInboxPage.value
    ) {
        val overviewViewer = _myExplanationsOverview.value?.viewer
        val authority = _myLeaveSummary.value?.authority
        val explicitlyDenied = when {
            overviewViewer != null -> !overviewViewer.canApproveExplanations || overviewViewer.isSharedNonEmployee
            authority != null -> !authority.canApproveRequests || authority.isSharedNonEmployee
            else -> false
        }
        if (explicitlyDenied) {
            _explanationApprovalInbox.value = null
            return
        }
        val safePage = page.coerceAtLeast(1)
        val limit = LEAVE_INBOX_PAGE_SIZE
        val offset = (safePage - 1) * limit
        explanationInboxFetchJob?.cancel()
        _explanationInboxLoading.value = true
        _explanationInboxError.value = null
        _explanationInboxErrorCode.value = null
        var launchedJob: Job? = null
        launchedJob = viewModelScope.launch {
            try {
                val inbox = repository.attendanceExplanationService.fetchApprovalInbox(
                    statusFilter = statusFilter,
                    limit = limit,
                    offset = offset
                )
                _explanationApprovalInbox.value = inbox
                _explanationInboxError.value = null
                _explanationInboxErrorCode.value = null
                if (!inbox.viewer.canApproveExplanations &&
                    _activeAttendanceTab.value == AttendanceAreaTab.EXPLANATION_APPROVAL
                ) {
                    _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                }
            } catch (e: BackendApiException) {
                _explanationInboxError.value = e.message
                _explanationInboxErrorCode.value = e.backendCode
                if (e.kind == BackendFailureKind.FORBIDDEN ||
                    e.backendCode == "ATTENDANCE_EXPLANATION_APPROVAL_ACCESS_DENIED"
                ) {
                    _explanationApprovalInbox.value = null
                    if (_activeAttendanceTab.value == AttendanceAreaTab.EXPLANATION_APPROVAL) {
                        _activeAttendanceTab.value = AttendanceAreaTab.CHECK_IN
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _explanationInboxError.value = e.message ?: "Không thể tải danh sách giải trình cần xét duyệt."
            } finally {
                if (explanationInboxFetchJob === launchedJob) {
                    _explanationInboxLoading.value = false
                }
            }
        }
        explanationInboxFetchJob = launchedJob
    }

    fun decideAttendanceExplanation(
        item: AttendanceExplanationItemProjection,
        decision: String,
        decisionNote: String?,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_explanationMutationBusy.value) return
        val actorId = currentActor.value?.appUserId
            ?: _explanationApprovalInbox.value?.viewer?.appUserId
            ?: _myExplanationsOverview.value?.viewer?.appUserId
            ?: _myLeaveSummary.value?.authority?.appUserId
        val validationError = AttendanceExplanationContract.validateDecisionInput(
            actorAppUserId = actorId,
            item = item,
            decision = decision,
            decisionNote = decisionNote
        )
        if (validationError != null) {
            _explanationMutationError.value = validationError
            showBanner(validationError, isError = true)
            return
        }
        val cleanDecision = decision.trim().uppercase(Locale.ROOT)
        _explanationMutationBusy.value = true
        _explanationMutationError.value = null
        viewModelScope.launch {
            try {
                repository.attendanceExplanationService.decideExplanation(
                    explanationId = item.explanationId,
                    decision = cleanDecision,
                    expectedRowVersion = item.rowVersion,
                    decisionNote = decisionNote
                )
                val successMsg = when (cleanDecision) {
                    "APPROVE" -> "Đã duyệt giải trình chấm công."
                    "REJECT" -> "Đã từ chối giải trình chấm công."
                    else -> "Đã cập nhật quyết định xét duyệt giải trình."
                }
                showBanner(successMsg)
                refreshExplanationApprovalInbox(
                    statusFilter = _explanationInboxStatusFilter.value,
                    page = _explanationInboxPage.value
                )
                refreshMyAttendanceExplanations(businessDate = _explanationSelectedDate.value)
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _explanationMutationError.value = e.message
                showBanner(e.message, isError = true)
                if (AttendanceExplanationContract.isConflictError(e.statusCode, e.backendCode)) {
                    refreshExplanationApprovalInbox(
                        statusFilter = _explanationInboxStatusFilter.value,
                        page = _explanationInboxPage.value
                    )
                    refreshMyAttendanceExplanations(businessDate = _explanationSelectedDate.value)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                val msg = e.message ?: "Không thể gửi quyết định xét duyệt giải trình."
                _explanationMutationError.value = msg
                showBanner(msg, isError = true)
            } finally {
                _explanationMutationBusy.value = false
            }
        }
    }

    // =========================================================================
    // Salary Advance Actions (QLDA Only on Android — Backend Authority Only)
    // =========================================================================

    private fun resetSalaryAdvanceAllState() {
        ++salaryAdvanceWorkersFetchToken
        salaryAdvanceWorkersFetchJob?.cancel()
        salaryAdvanceWorkersFetchJob = null
        ++salaryAdvanceRequestsFetchToken
        salaryAdvanceRequestsFetchJob?.cancel()
        salaryAdvanceRequestsFetchJob = null
        ++salaryAdvanceDetailFetchToken
        salaryAdvanceDetailFetchJob?.cancel()
        salaryAdvanceDetailFetchJob = null
        ++salaryAdvanceHistoryFetchToken
        salaryAdvanceHistoryFetchJob?.cancel()
        salaryAdvanceHistoryFetchJob = null
        _salaryAdvanceContext.value = null
        _salaryAdvanceContextLoading.value = false
        _salaryAdvanceDialogOpen.value = false
        _salaryAdvanceWorkspaceTab.value = "CREATE"
        _salaryAdvanceWorkerEligibilityFilter.value = "ALL"
        _salaryAdvanceWorkerPickerExpanded.value = true
        _salaryAdvanceSelectedProjectId.value = ""
        _salaryAdvanceWorkerSearch.value = ""
        _salaryAdvanceWorkers.value = emptyList()
        _salaryAdvanceWorkersLoading.value = false
        _salaryAdvanceWorkersLoadingMore.value = false
        _salaryAdvanceWorkersError.value = null
        _salaryAdvanceWorkersHasMore.value = false
        _salaryAdvanceWorkersNextCursor.value = null
        _salaryAdvanceSelectedWorkerId.value = ""
        _salaryAdvancePaymentMethod.value = ""
        _salaryAdvanceAmountRaw.value = ""
        _salaryAdvanceInitialContent.value = ""
        _salaryAdvanceCreateSubmitting.value = false
        _salaryAdvanceCreateError.value = null
        _salaryAdvanceRequests.value = emptyList()
        _salaryAdvanceRequestsLoading.value = false
        _salaryAdvanceRequestsLoadingMore.value = false
        _salaryAdvanceRequestsError.value = null
        _salaryAdvanceRequestsHasMore.value = false
        _salaryAdvanceRequestsNextCursor.value = null
        _salaryAdvancePmBadgeCount.value = null
        _salaryAdvanceAccountantBadgeCount.value = null
        _salaryAdvanceSupervisoryBadgeCount.value = null
        _salaryAdvanceActiveQueue.value = "PM"
        _salaryAdvanceEvidenceReviewSubmitting.value = false
        _salaryAdvanceListProjectFilter.value = "ALL"
        _salaryAdvanceListStateFilter.value = "ALL"
        _salaryAdvanceListEvidenceFilter.value = "ALL"
        _salaryAdvanceListCreatorFilter.value = "ALL"
        _salaryAdvanceListSearch.value = ""
        _salaryAdvanceSelectedRequestId.value = null
        _salaryAdvanceActiveDetail.value = null
        _salaryAdvanceDetailLoading.value = false
        _salaryAdvanceDetailError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceSelectedEvidenceVersion.value = null
        _salaryAdvanceMessageDraft.value = ""
        _salaryAdvanceMessageSubmitting.value = false
        _salaryAdvanceActionNoteDraft.value = ""
        _salaryAdvanceActionSubmitting.value = false
        _salaryAdvanceEvidenceCaptionDraft.value = ""
        _salaryAdvanceEvidenceUploading.value = false
        _salaryAdvanceEvidenceUploadProgress.value = null
        _salaryAdvanceEvidenceError.value = null
        resetSalaryAdvanceHistoryState()
        salaryAdvanceCreateIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-create")
        salaryAdvanceLastSubmittedFingerprint = null
        salaryAdvanceMessageIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-msg")
        salaryAdvanceActionIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-act")
        salaryAdvanceEvidenceReviewIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-rev")
        salaryAdvanceEvidenceReserveKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
        salaryAdvanceEvidenceFinalizeKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
    }

    private fun resetSalaryAdvanceHistoryState() {
        ++salaryAdvanceHistoryFetchToken
        salaryAdvanceHistoryFetchJob?.cancel()
        salaryAdvanceHistoryFetchJob = null
        _salaryAdvanceHistoryOpen.value = false
        _salaryAdvanceHistoryTargetRequestId.value = null
        _salaryAdvanceHistoryPeriodMode.value = "THIS_MONTH"
        _salaryAdvanceHistoryMonth.value = ""
        _salaryAdvanceHistoryFromDate.value = ""
        _salaryAdvanceHistoryToDate.value = ""
        _salaryAdvanceHistoryLoading.value = false
        _salaryAdvanceHistoryLoadingMore.value = false
        _salaryAdvanceHistoryError.value = null
        _salaryAdvanceHistoryResponse.value = null
        _salaryAdvanceHistoryItems.value = emptyList()
        _salaryAdvanceHistoryHasMore.value = false
        _salaryAdvanceHistoryNextCursor.value = null
    }

    fun loadSalaryAdvanceContextIfNeeded(
        force: Boolean = false,
        actor: AppActor? = null
    ) {
        val resolvedActor = resolveSessionActor(actor)
        if (resolvedActor == null || resolvedActor.isPartner || resolvedActor.appUserId.isBlank() || !resolvedActor.canAttemptPmSalaryAdvanceContext()) {
            _salaryAdvanceContext.value = null
            _salaryAdvanceContextLoading.value = false
            return
        }
        val existing = _salaryAdvanceContext.value
        if (!force && existing != null && existing.appUserId.equals(resolvedActor.appUserId, ignoreCase = true)) {
            return
        }
        launchDeduplicatedSessionJob(
            key = "salary_advance_context",
            actorOverride = resolvedActor,
            force = force
        ) { targetActor, gen ->
            _salaryAdvanceContextLoading.value = true
            try {
                val ctx = repository.salaryAdvanceService.getContext()
                if (isSessionValid(gen, targetActor.appUserId) &&
                    (ctx.appUserId.isBlank() || ctx.appUserId.equals(targetActor.appUserId, ignoreCase = true))
                ) {
                    applyLoadedSalaryAdvanceContext(ctx)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _salaryAdvanceContext.value = null
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _salaryAdvanceContextLoading.value = false
                }
            }
        }
    }

    private fun applyLoadedSalaryAdvanceContext(ctx: SalaryAdvanceActorContext) {
        _salaryAdvanceContext.value = ctx
        _salaryAdvancePmBadgeCount.value = ctx.badgeCounts.pm
        _salaryAdvanceAccountantBadgeCount.value = ctx.badgeCounts.accountant
        _salaryAdvanceSupervisoryBadgeCount.value = ctx.badgeCounts.supervisory
    }

    fun openSalaryAdvanceDialog(
        initialTab: String = "CREATE",
        preferredQueue: String? = null
    ) {
        val existingCtx = _salaryAdvanceContext.value
        if (existingCtx != null) {
            if (!SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(existingCtx)) {
                if (preferredQueue != null) {
                    showBanner(
                        SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_ACCESS_DENIED"),
                        isError = true
                    )
                }
                return
            }
            openSalaryAdvanceWorkspaceWithContext(existingCtx, initialTab, preferredQueue)
            return
        }

        val actor = resolveSessionActor(null) ?: return
        if (actor.isPartner || actor.appUserId.isBlank()) return
        launchDeduplicatedSessionJob(
            key = "salary_advance_context_open",
            actorOverride = actor,
            force = true
        ) { targetActor, gen ->
            _salaryAdvanceContextLoading.value = true
            try {
                val ctx = repository.salaryAdvanceService.getContext()
                if (!isSessionValid(gen, targetActor.appUserId) ||
                    (ctx.appUserId.isNotBlank() && !ctx.appUserId.equals(targetActor.appUserId, ignoreCase = true))
                ) {
                    return@launchDeduplicatedSessionJob
                }
                applyLoadedSalaryAdvanceContext(ctx)
                if (SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(ctx)) {
                    openSalaryAdvanceWorkspaceWithContext(ctx, initialTab, preferredQueue)
                } else {
                    showBanner(
                        SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_ACCESS_DENIED"),
                        isError = true
                    )
                }
            } catch (e: BackendApiException) {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    showBanner(e.message, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(gen, targetActor.appUserId)) {
                    showBanner(
                        SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE"),
                        isError = true
                    )
                }
            } finally {
                if (isSessionValid(gen, targetActor.appUserId)) {
                    _salaryAdvanceContextLoading.value = false
                }
            }
        }
    }

    private fun openSalaryAdvanceWorkspaceWithContext(
        ctx: SalaryAdvanceActorContext,
        initialTab: String,
        preferredQueue: String?
    ) {
        val resolvedQueue = SalaryAdvanceContract.resolveDefaultQueue(ctx, preferredQueue)
        val canCreate = SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(ctx)
        val activeManagedProjects = ctx.activeManagedProjects
        val defaultManagedProject = activeManagedProjects.firstOrNull { it.hasActiveAccountant }
            ?: activeManagedProjects.firstOrNull()
        val initialManagedProjectId = defaultManagedProject?.projectId.orEmpty()
        val queueProjects = SalaryAdvanceContract.projectsForQueue(ctx, resolvedQueue)
        val resolvedTab = if (!canCreate || resolvedQueue != "PM" || initialTab.equals("LIST", ignoreCase = true)) {
            "LIST"
        } else {
            "CREATE"
        }

        _salaryAdvanceActiveQueue.value = resolvedQueue
        _salaryAdvanceWorkspaceTab.value = resolvedTab
        _salaryAdvanceWorkerEligibilityFilter.value = "ALL"
        _salaryAdvanceWorkerPickerExpanded.value = true
        _salaryAdvanceSelectedProjectId.value = initialManagedProjectId
        _salaryAdvanceWorkerSearch.value = ""
        _salaryAdvanceSelectedWorkerId.value = ""
        _salaryAdvancePaymentMethod.value = ""
        _salaryAdvanceAmountRaw.value = ""
        _salaryAdvanceInitialContent.value = ""
        _salaryAdvanceCreateError.value = null
        _salaryAdvanceWorkersError.value = null
        _salaryAdvanceWorkers.value = emptyList()
        _salaryAdvanceWorkersHasMore.value = false
        _salaryAdvanceWorkersNextCursor.value = null
        _salaryAdvanceListProjectFilter.value =
            if (queueProjects.size == 1) queueProjects.first().projectId else "ALL"
        _salaryAdvanceListStateFilter.value = "ALL"
        _salaryAdvanceListEvidenceFilter.value = "ALL"
        _salaryAdvanceListCreatorFilter.value = "ALL"
        _salaryAdvanceListSearch.value = ""
        _salaryAdvanceSelectedRequestId.value = null
        _salaryAdvanceActiveDetail.value = null
        _salaryAdvanceDetailError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceError.value = null
        resetSalaryAdvanceHistoryState()
        salaryAdvanceCreateIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-create")
        salaryAdvanceLastSubmittedFingerprint = null
        _salaryAdvanceDialogOpen.value = true

        if (canCreate && initialManagedProjectId.isNotBlank() && resolvedTab == "CREATE") {
            loadSalaryAdvanceProjectWorkers(
                projectId = initialManagedProjectId,
                search = "",
                cursor = null,
                append = false
            )
        }
        loadSalaryAdvanceRequests(append = false)
    }

    fun selectSalaryAdvanceQueue(queue: String) {
        val ctx = _salaryAdvanceContext.value ?: return
        val cleanQueue = queue.trim().uppercase(Locale.ROOT)
        if (cleanQueue !in SalaryAdvanceContract.availableQueues(ctx)) return
        if (_salaryAdvanceActiveQueue.value == cleanQueue && _salaryAdvanceRequests.value.isNotEmpty()) return
        _salaryAdvanceActiveQueue.value = cleanQueue
        val queueProjects = SalaryAdvanceContract.projectsForQueue(ctx, cleanQueue)
        _salaryAdvanceListProjectFilter.value =
            if (queueProjects.size == 1) queueProjects.first().projectId else "ALL"
        _salaryAdvanceListCreatorFilter.value = "ALL"
        if (cleanQueue != "PM" && _salaryAdvanceWorkspaceTab.value == "CREATE") {
            _salaryAdvanceWorkspaceTab.value = "LIST"
        }
        loadSalaryAdvanceRequests(append = false)
    }

    fun closeSalaryAdvanceDialog() {
        if (
            _salaryAdvanceCreateSubmitting.value ||
            _salaryAdvanceMessageSubmitting.value ||
            _salaryAdvanceActionSubmitting.value ||
            _salaryAdvanceEvidenceReviewSubmitting.value ||
            _salaryAdvanceEvidenceUploading.value
        ) {
            return
        }
        ++salaryAdvanceWorkersFetchToken
        salaryAdvanceWorkersFetchJob?.cancel()
        salaryAdvanceWorkersFetchJob = null
        ++salaryAdvanceRequestsFetchToken
        salaryAdvanceRequestsFetchJob?.cancel()
        salaryAdvanceRequestsFetchJob = null
        ++salaryAdvanceDetailFetchToken
        salaryAdvanceDetailFetchJob?.cancel()
        salaryAdvanceDetailFetchJob = null
        resetSalaryAdvanceHistoryState()
        _salaryAdvanceDialogOpen.value = false
        _salaryAdvanceCreateError.value = null
    }

    fun switchSalaryAdvanceWorkspaceTab(tab: String) {
        val clean = tab.trim().uppercase(Locale.ROOT)
        if (clean !in setOf("CREATE", "LIST", "DETAIL")) return
        if (clean == "CREATE" && !SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(_salaryAdvanceContext.value)) {
            return
        }
        _salaryAdvanceWorkspaceTab.value = clean
        if (clean == "CREATE") {
            if (_salaryAdvanceActiveQueue.value != "PM") {
                _salaryAdvanceActiveQueue.value = "PM"
            }
            val projectId = _salaryAdvanceSelectedProjectId.value
            if (projectId.isNotBlank() && _salaryAdvanceWorkers.value.isEmpty() && !_salaryAdvanceWorkersLoading.value) {
                loadSalaryAdvanceProjectWorkers(
                    projectId = projectId,
                    search = _salaryAdvanceWorkerSearch.value.trim(),
                    cursor = null,
                    append = false
                )
            }
        } else if (clean == "LIST" && _salaryAdvanceRequests.value.isEmpty() && !_salaryAdvanceRequestsLoading.value) {
            loadSalaryAdvanceRequests(append = false)
        }
    }

    fun updateSalaryAdvanceWorkerEligibilityFilter(filter: String) {
        val clean = filter.trim().uppercase(Locale.ROOT)
        if (SalaryAdvanceContract.WORKER_PICKER_ELIGIBILITY_FILTER_OPTIONS.none { it.first == clean }) return
        _salaryAdvanceWorkerEligibilityFilter.value = clean
        _salaryAdvanceWorkerPickerExpanded.value = true
    }

    fun setSalaryAdvanceWorkerPickerExpanded(expanded: Boolean) {
        _salaryAdvanceWorkerPickerExpanded.value = expanded
    }

    fun selectSalaryAdvanceProject(projectId: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        val ctx = _salaryAdvanceContext.value ?: return
        val allowed = ctx.activeManagedProjects.any { it.projectId == projectId }
        if (!allowed) return
        if (_salaryAdvanceSelectedProjectId.value == projectId) {
            return
        }
        resetSalaryAdvanceHistoryState()
        ++salaryAdvanceWorkersFetchToken
        salaryAdvanceWorkersFetchJob?.cancel()
        salaryAdvanceWorkersFetchJob = null
        _salaryAdvanceSelectedProjectId.value = projectId
        _salaryAdvanceSelectedWorkerId.value = ""
        _salaryAdvanceWorkerPickerExpanded.value = true
        _salaryAdvanceCreateError.value = null
        _salaryAdvanceWorkersError.value = null
        _salaryAdvanceWorkers.value = emptyList()
        _salaryAdvanceWorkersLoading.value = false
        _salaryAdvanceWorkersLoadingMore.value = false
        _salaryAdvanceWorkersHasMore.value = false
        _salaryAdvanceWorkersNextCursor.value = null
        val currentQuery = _salaryAdvanceWorkerSearch.value.trim()
        loadSalaryAdvanceProjectWorkers(
            projectId = projectId,
            search = currentQuery,
            cursor = null,
            append = false
        )
    }

    fun refreshSalaryAdvanceCreateTab() {
        if (_salaryAdvanceCreateSubmitting.value) return
        loadSalaryAdvanceContextIfNeeded(force = true)
        loadSalaryAdvanceRequests(append = false)
        val projectId = _salaryAdvanceSelectedProjectId.value
        val currentQuery = _salaryAdvanceWorkerSearch.value.trim()
        if (projectId.isNotBlank()) {
            loadSalaryAdvanceProjectWorkers(
                projectId = projectId,
                search = currentQuery,
                cursor = null,
                append = false
            )
        }
    }

    fun updateSalaryAdvanceWorkerSearch(search: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        val previousTrimmed = _salaryAdvanceWorkerSearch.value.trim()
        val clean = search.replace("\n", " ").replace("\r", " ").take(120)
        _salaryAdvanceWorkerSearch.value = clean
        _salaryAdvanceWorkerPickerExpanded.value = true
        val projectId = _salaryAdvanceSelectedProjectId.value
        val trimmed = clean.trim()
        if (projectId.isBlank()) {
            ++salaryAdvanceWorkersFetchToken
            salaryAdvanceWorkersFetchJob?.cancel()
            salaryAdvanceWorkersFetchJob = null
            _salaryAdvanceWorkersLoading.value = false
            _salaryAdvanceWorkersLoadingMore.value = false
            _salaryAdvanceWorkersError.value = null
            _salaryAdvanceWorkersHasMore.value = false
            _salaryAdvanceWorkersNextCursor.value = null
            val selectedId = _salaryAdvanceSelectedWorkerId.value
            val preserved = if (selectedId.isNotBlank()) {
                _salaryAdvanceWorkers.value.filter { it.workerEntryId == selectedId }
            } else {
                emptyList()
            }
            _salaryAdvanceWorkers.value = preserved
            return
        }
        if (trimmed == previousTrimmed && (_salaryAdvanceWorkers.value.isNotEmpty() || _salaryAdvanceWorkersLoading.value)) {
            return
        }
        loadSalaryAdvanceProjectWorkers(
            projectId = projectId,
            search = trimmed,
            cursor = null,
            append = false
        )
    }

    fun loadMoreSalaryAdvanceWorkers() {
        val projectId = _salaryAdvanceSelectedProjectId.value
        val cursor = _salaryAdvanceWorkersNextCursor.value
        val currentQuery = _salaryAdvanceWorkerSearch.value.trim()
        if (
            projectId.isBlank() ||
            cursor.isNullOrBlank() ||
            !_salaryAdvanceWorkersHasMore.value ||
            _salaryAdvanceWorkersLoading.value ||
            _salaryAdvanceWorkersLoadingMore.value
        ) {
            return
        }
        loadSalaryAdvanceProjectWorkers(
            projectId = projectId,
            search = currentQuery,
            cursor = cursor,
            append = true
        )
    }

    private fun loadSalaryAdvanceProjectWorkers(
        projectId: String,
        search: String,
        cursor: String?,
        append: Boolean
    ) {
        val trimmedSearch = search.trim()
        val token = ++salaryAdvanceWorkersFetchToken
        salaryAdvanceWorkersFetchJob?.cancel()
        val isAppend = append && !cursor.isNullOrBlank()
        if (isAppend) {
            _salaryAdvanceWorkersLoadingMore.value = true
        } else {
            _salaryAdvanceWorkersLoading.value = true
            _salaryAdvanceWorkersError.value = null
        }

        salaryAdvanceWorkersFetchJob = viewModelScope.launch {
            try {
                var res = repository.salaryAdvanceService.listProjectWorkers(
                    projectId = projectId,
                    search = trimmedSearch.ifEmpty { null },
                    cursor = if (isAppend) cursor else null,
                    pageSize = 30
                )
                if (token != salaryAdvanceWorkersFetchToken) return@launch
                val includeIneligibleOnSearch = trimmedSearch.isNotEmpty()
                var filtered = SalaryAdvanceContract.filterSelectableProjectWorkers(
                    workers = res.workers,
                    includeIneligibleOnSearch = includeIneligibleOnSearch
                )

                // Hỗ trợ tìm không dấu tiếng Việt khi câu lệnh LIKE phía máy chủ phân biệt dấu
                if (!isAppend && trimmedSearch.isNotEmpty() && filtered.isEmpty()) {
                    val fallbackRes = repository.salaryAdvanceService.listProjectWorkers(
                        projectId = projectId,
                        search = null,
                        cursor = null,
                        pageSize = 100
                    )
                    if (token != salaryAdvanceWorkersFetchToken) return@launch
                    val fallbackSelectable = SalaryAdvanceContract.filterSelectableProjectWorkers(
                        workers = fallbackRes.workers,
                        includeIneligibleOnSearch = includeIneligibleOnSearch
                    )
                    filtered = fallbackSelectable.filter { worker ->
                        SalaryAdvanceContract.matchesWorkerSearchQuery(
                            worker = worker,
                            query = trimmedSearch,
                            eligibilityFilter = "ALL"
                        )
                    }
                    res = res.copy(
                        workers = filtered,
                        hasMore = false,
                        nextCursor = null
                    )
                }

                val combined = if (isAppend) {
                    val existingIds = _salaryAdvanceWorkers.value.map { it.workerEntryId }.toHashSet()
                    _salaryAdvanceWorkers.value + filtered.filterNot { it.workerEntryId in existingIds }
                } else {
                    // Preserve currently selected worker in the list if searching narrowed server results
                    val selectedId = _salaryAdvanceSelectedWorkerId.value
                    val preservedSelected = if (selectedId.isNotBlank() && filtered.none { it.workerEntryId == selectedId }) {
                        _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == selectedId }
                    } else null
                    if (preservedSelected != null) listOf(preservedSelected) + filtered else filtered
                }
                _salaryAdvanceWorkers.value = combined
                _salaryAdvanceWorkersHasMore.value = res.hasMore
                _salaryAdvanceWorkersNextCursor.value = res.nextCursor
            } catch (e: BackendApiException) {
                if (token != salaryAdvanceWorkersFetchToken) return@launch
                _salaryAdvanceWorkersError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != salaryAdvanceWorkersFetchToken) return@launch
                _salaryAdvanceWorkersError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                if (token == salaryAdvanceWorkersFetchToken) {
                    _salaryAdvanceWorkersLoading.value = false
                    _salaryAdvanceWorkersLoadingMore.value = false
                }
            }
        }
    }

    fun selectSalaryAdvanceWorker(workerEntryId: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        if (_salaryAdvanceSelectedWorkerId.value != workerEntryId) {
            resetSalaryAdvanceHistoryState()
        }
        _salaryAdvanceSelectedWorkerId.value = workerEntryId
        _salaryAdvanceCreateError.value = null
        val picked = _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == workerEntryId }
        if (picked != null && SalaryAdvanceContract.describeWorkerEligibility(picked).isEligible) {
            _salaryAdvanceWorkerPickerExpanded.value = false
        }
    }

    fun updateSalaryAdvancePaymentMethod(method: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        _salaryAdvancePaymentMethod.value = method.trim().uppercase(Locale.ROOT)
        _salaryAdvanceCreateError.value = null
    }

    fun updateSalaryAdvanceAmountRaw(raw: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        _salaryAdvanceAmountRaw.value = raw.take(32)
        _salaryAdvanceCreateError.value = null
    }

    fun updateSalaryAdvanceInitialContent(content: String) {
        if (_salaryAdvanceCreateSubmitting.value) return
        _salaryAdvanceInitialContent.value = content.take(2000)
        _salaryAdvanceCreateError.value = null
    }

    fun submitSalaryAdvanceRequest(onCreatedSuccess: (() -> Unit)? = null) {
        if (_salaryAdvanceCreateSubmitting.value) return
        _salaryAdvanceCreateError.value = null

        val ctx = _salaryAdvanceContext.value
        val projectId = _salaryAdvanceSelectedProjectId.value
        val selectedProject = ctx?.activeManagedProjects?.firstOrNull { it.projectId == projectId }
        val workerId = _salaryAdvanceSelectedWorkerId.value
        val selectedWorker = _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == workerId }

        val validation = SalaryAdvanceContract.validateCreateDraft(
            projectId = projectId,
            hasActiveAccountant = selectedProject?.hasActiveAccountant,
            workerEntryId = workerId,
            selectedWorker = selectedWorker,
            paymentMethod = _salaryAdvancePaymentMethod.value,
            requestedAmountRaw = _salaryAdvanceAmountRaw.value,
            initialContent = _salaryAdvanceInitialContent.value,
            workerSearchText = _salaryAdvanceWorkerSearch.value
        )

        if (validation is CreateSalaryAdvanceValidationResult.Invalid) {
            _salaryAdvanceCreateError.value = validation.message
            return
        }
        val payload = (validation as CreateSalaryAdvanceValidationResult.Valid).payload
        val currentFingerprint = payload.fingerprintKey()
        if (
            salaryAdvanceLastSubmittedFingerprint != null &&
            salaryAdvanceLastSubmittedFingerprint != currentFingerprint
        ) {
            salaryAdvanceCreateIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-create")
        }
        salaryAdvanceLastSubmittedFingerprint = currentFingerprint
        val idempotencyKey = salaryAdvanceCreateIdempotencyKey

        _salaryAdvanceCreateSubmitting.value = true
        viewModelScope.launch {
            try {
                val created = repository.salaryAdvanceService.createRequest(
                    payload = payload,
                    idempotencyKey = idempotencyKey
                )
                salaryAdvanceCreateIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-create")
                salaryAdvanceLastSubmittedFingerprint = null
                resetSalaryAdvanceHistoryState()
                _salaryAdvanceSelectedWorkerId.value = ""
                _salaryAdvancePaymentMethod.value = ""
                _salaryAdvanceAmountRaw.value = ""
                _salaryAdvanceInitialContent.value = ""
                _salaryAdvanceWorkerPickerExpanded.value = true
                showBanner(
                    "Đã tạo yêu cầu ứng lương cho ${created.workerDisplayName} (${SalaryAdvanceContract.formatVndAmount(created.requestedAmountVnd)})."
                )
                loadSalaryAdvanceRequests(append = false)
                openSalaryAdvanceRequestDetail(created.requestId)
                onCreatedSuccess?.invoke()
            } catch (e: BackendApiException) {
                if (SalaryAdvanceContract.isConflictError(e.statusCode, e.backendCode)) {
                    salaryAdvanceCreateIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-create")
                    salaryAdvanceLastSubmittedFingerprint = null
                }
                _salaryAdvanceCreateError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceCreateError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                _salaryAdvanceCreateSubmitting.value = false
            }
        }
    }

    // -------------------------------------------------------------------------
    // Project Request List & Filtering (PM Queue)
    // -------------------------------------------------------------------------

    fun refreshSalaryAdvanceRequests() {
        loadSalaryAdvanceRequests(append = false)
    }

    fun updateSalaryAdvanceListProjectFilter(projectFilter: String) {
        val clean = projectFilter.trim().ifEmpty { "ALL" }
        if (_salaryAdvanceListProjectFilter.value == clean) return
        _salaryAdvanceListProjectFilter.value = clean
        loadSalaryAdvanceRequests(append = false)
    }

    fun updateSalaryAdvanceListStateFilter(stateFilter: String) {
        val clean = stateFilter.trim().uppercase(Locale.ROOT).ifEmpty { "ALL" }
        if (_salaryAdvanceListStateFilter.value == clean) return
        _salaryAdvanceListStateFilter.value = clean
        loadSalaryAdvanceRequests(append = false)
    }

    fun updateSalaryAdvanceListEvidenceFilter(evidenceFilter: String) {
        val clean = evidenceFilter.trim().uppercase(Locale.ROOT).ifEmpty { "ALL" }
        if (_salaryAdvanceListEvidenceFilter.value == clean) return
        _salaryAdvanceListEvidenceFilter.value = clean
        loadSalaryAdvanceRequests(append = false)
    }

    fun updateSalaryAdvanceListCreatorFilter(creatorUserId: String) {
        val clean = creatorUserId.trim().let {
            if (it.isEmpty() || it.equals("ALL", ignoreCase = true)) "ALL" else it
        }
        if (_salaryAdvanceListCreatorFilter.value == clean) return
        _salaryAdvanceListCreatorFilter.value = clean
        loadSalaryAdvanceRequests(append = false)
    }

    fun updateSalaryAdvanceListSearch(search: String) {
        val clean = search.replace("\n", " ").replace("\r", " ").take(120)
        _salaryAdvanceListSearch.value = clean
        loadSalaryAdvanceRequests(append = false)
    }

    fun loadMoreSalaryAdvanceRequests() {
        val cursor = _salaryAdvanceRequestsNextCursor.value
        if (
            cursor.isNullOrBlank() ||
            !_salaryAdvanceRequestsHasMore.value ||
            _salaryAdvanceRequestsLoading.value ||
            _salaryAdvanceRequestsLoadingMore.value
        ) {
            return
        }
        loadSalaryAdvanceRequests(append = true, cursor = cursor)
    }

    private fun loadSalaryAdvanceRequests(
        append: Boolean,
        cursor: String? = null
    ) {
        val token = ++salaryAdvanceRequestsFetchToken
        salaryAdvanceRequestsFetchJob?.cancel()
        val isAppend = append && !cursor.isNullOrBlank()
        if (isAppend) {
            _salaryAdvanceRequestsLoadingMore.value = true
        } else {
            _salaryAdvanceRequestsLoading.value = true
            _salaryAdvanceRequestsError.value = null
        }

        val activeQueue = _salaryAdvanceActiveQueue.value
        val projectFilter = _salaryAdvanceListProjectFilter.value
        val stateFilter = _salaryAdvanceListStateFilter.value
        val evidenceFilter = _salaryAdvanceListEvidenceFilter.value
        val creatorFilter = _salaryAdvanceListCreatorFilter.value
        val search = _salaryAdvanceListSearch.value

        salaryAdvanceRequestsFetchJob = viewModelScope.launch {
            try {
                val res = repository.salaryAdvanceService.listRequests(
                    queue = activeQueue,
                    projectFilter = projectFilter,
                    requestStateFilter = stateFilter,
                    evidenceStateFilter = evidenceFilter,
                    createdByUserId = creatorFilter.takeIf { !it.equals("ALL", ignoreCase = true) },
                    search = search.trim().ifEmpty { null },
                    cursor = if (isAppend) cursor else null,
                    pageSize = 25,
                    includeBadge = true
                )
                if (token != salaryAdvanceRequestsFetchToken) return@launch
                val combined = if (isAppend) {
                    val existingIds = _salaryAdvanceRequests.value.map { it.requestId }.toHashSet()
                    _salaryAdvanceRequests.value + res.requests.filterNot { it.requestId in existingIds }
                } else {
                    res.requests
                }
                _salaryAdvanceRequests.value = combined
                _salaryAdvanceRequestsHasMore.value = res.hasMore
                _salaryAdvanceRequestsNextCursor.value = res.nextCursor
                if (res.badgeCount != null) {
                    when (activeQueue) {
                        "ACCOUNTANT" -> _salaryAdvanceAccountantBadgeCount.value = res.badgeCount
                        "SUPERVISORY" -> _salaryAdvanceSupervisoryBadgeCount.value = res.badgeCount
                        else -> _salaryAdvancePmBadgeCount.value = res.badgeCount
                    }
                }
            } catch (e: BackendApiException) {
                if (token != salaryAdvanceRequestsFetchToken) return@launch
                _salaryAdvanceRequestsError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != salaryAdvanceRequestsFetchToken) return@launch
                _salaryAdvanceRequestsError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                if (token == salaryAdvanceRequestsFetchToken) {
                    _salaryAdvanceRequestsLoading.value = false
                    _salaryAdvanceRequestsLoadingMore.value = false
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Request Detail, Message Exchange, Transition Actions & Evidence Upload
    // -------------------------------------------------------------------------

    fun openSalaryAdvanceRequestDetail(requestId: String) {
        val cleanId = requestId.trim()
        if (cleanId.isEmpty()) return
        _salaryAdvanceSelectedRequestId.value = cleanId
        _salaryAdvanceWorkspaceTab.value = "DETAIL"
        _salaryAdvanceDetailError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceError.value = null
        _salaryAdvanceMessageDraft.value = ""
        _salaryAdvanceActionNoteDraft.value = ""
        _salaryAdvanceEvidenceCaptionDraft.value = ""
        _salaryAdvanceSelectedEvidenceVersion.value = null
        salaryAdvanceMessageIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-msg")
        salaryAdvanceActionIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-act")
        salaryAdvanceEvidenceReviewIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-rev")
        salaryAdvanceEvidenceReserveKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
        salaryAdvanceEvidenceFinalizeKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
        loadSalaryAdvanceRequestDetail(cleanId)
    }

    fun backFromSalaryAdvanceDetailToList() {
        _salaryAdvanceWorkspaceTab.value = "LIST"
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceDetailError.value = null
        _salaryAdvanceEvidenceError.value = null
    }

    fun refreshSalaryAdvanceActiveDetail() {
        val reqId = _salaryAdvanceSelectedRequestId.value ?: return
        loadSalaryAdvanceRequestDetail(reqId)
    }

    private fun loadSalaryAdvanceRequestDetail(requestId: String) {
        val token = ++salaryAdvanceDetailFetchToken
        salaryAdvanceDetailFetchJob?.cancel()
        _salaryAdvanceDetailLoading.value = true
        _salaryAdvanceDetailError.value = null

        salaryAdvanceDetailFetchJob = viewModelScope.launch {
            try {
                val detail = repository.salaryAdvanceService.getRequestDetail(requestId)
                if (token != salaryAdvanceDetailFetchToken) return@launch
                applyUpdatedSalaryAdvanceDetail(detail)
            } catch (e: BackendApiException) {
                if (token != salaryAdvanceDetailFetchToken) return@launch
                _salaryAdvanceDetailError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != salaryAdvanceDetailFetchToken) return@launch
                _salaryAdvanceDetailError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                if (token == salaryAdvanceDetailFetchToken) {
                    _salaryAdvanceDetailLoading.value = false
                }
            }
        }
    }

    private fun applyUpdatedSalaryAdvanceDetail(detail: SalaryAdvanceRequestDetail) {
        _salaryAdvanceActiveDetail.value = detail
        val currentEvVersion = detail.request.currentEvidence?.evidenceVersion
            ?: detail.evidenceVersions.firstOrNull()?.evidenceVersion
        _salaryAdvanceSelectedEvidenceVersion.value = currentEvVersion
        val currentList = _salaryAdvanceRequests.value
        val existingIdx = currentList.indexOfFirst { it.requestId == detail.request.requestId }
        if (existingIdx >= 0) {
            val mutable = currentList.toMutableList()
            mutable[existingIdx] = detail.request
            _salaryAdvanceRequests.value = mutable
        } else {
            _salaryAdvanceRequests.value = listOf(detail.request) + currentList
        }
    }

    fun selectSalaryAdvanceEvidenceVersion(version: Int?) {
        _salaryAdvanceSelectedEvidenceVersion.value = version
    }

    fun updateSalaryAdvanceMessageDraft(text: String) {
        if (_salaryAdvanceMessageSubmitting.value) return
        _salaryAdvanceMessageDraft.value = text.take(2000)
        _salaryAdvanceDetailError.value = null
    }

    fun postSalaryAdvanceMessage() {
        if (_salaryAdvanceMessageSubmitting.value) return
        val detail = _salaryAdvanceActiveDetail.value ?: return
        if (!detail.request.allowedActions.canPostMessage) return
        val cleanText = _salaryAdvanceMessageDraft.value.trim()
        if (cleanText.isEmpty()) {
            _salaryAdvanceDetailError.value = "Vui lòng nhập nội dung trao đổi."
            return
        }
        val reqId = detail.request.requestId
        val expectedVersion = detail.request.version
        val key = salaryAdvanceMessageIdempotencyKey

        _salaryAdvanceDetailError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceMessageSubmitting.value = true

        viewModelScope.launch {
            try {
                val updated = repository.salaryAdvanceService.postMessage(
                    requestId = reqId,
                    expectedVersion = expectedVersion,
                    messageText = cleanText,
                    idempotencyKey = key
                )
                salaryAdvanceMessageIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-msg")
                _salaryAdvanceMessageDraft.value = ""
                applyUpdatedSalaryAdvanceDetail(updated)
                showBanner("Đã gửi tin nhắn trao đổi.")
            } catch (e: BackendApiException) {
                if (SalaryAdvanceContract.isConflictError(e.statusCode, e.backendCode)) {
                    salaryAdvanceMessageIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-msg")
                    _salaryAdvanceConflictBanner.value = e.message
                    loadSalaryAdvanceRequestDetail(reqId)
                    loadSalaryAdvanceRequests(append = false)
                } else {
                    _salaryAdvanceDetailError.value = e.message
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceDetailError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                _salaryAdvanceMessageSubmitting.value = false
            }
        }
    }

    fun updateSalaryAdvanceActionNoteDraft(text: String) {
        if (_salaryAdvanceActionSubmitting.value) return
        _salaryAdvanceActionNoteDraft.value = text.take(2000)
        _salaryAdvanceDetailError.value = null
    }

    fun loadSalaryAdvanceQuickBankCatalogIfNeeded() {
        if (_salaryAdvanceQuickBankCatalog.value.isNotEmpty() || _salaryAdvanceQuickBankCatalogLoading.value) return
        _salaryAdvanceQuickBankCatalogLoading.value = true
        viewModelScope.launch {
            try {
                val catalog = repository.directEntryService.fetchCatalog()
                _salaryAdvanceQuickBankCatalog.value = catalog.banks
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceQuickBankError.value =
                    "Không tải được danh mục ngân hàng. Bạn vẫn có thể nhập tên ngân hàng / ví thủ công."
            } finally {
                _salaryAdvanceQuickBankCatalogLoading.value = false
            }
        }
    }

    fun clearSalaryAdvanceQuickBankFeedback() {
        _salaryAdvanceQuickBankError.value = null
        _salaryAdvanceQuickQrError.value = null
        _salaryAdvanceQuickBankSuccess.value = null
    }

    fun saveSalaryAdvanceQuickBankAccount(
        entryId: String,
        bankId: String,
        customBankName: String,
        accountNumber: String,
        accountHolderName: String,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_salaryAdvanceQuickBankSaving.value) return
        val cleanEntryId = entryId.trim()
        if (cleanEntryId.isEmpty()) return
        val validation = SalaryAdvanceContract.validateQuickBankAccountInput(
            bankId = bankId,
            customBankName = customBankName,
            accountNumberRaw = accountNumber,
            accountHolderNameRaw = accountHolderName
        )
        if (validation is QuickBankAccountValidationResult.Invalid) {
            _salaryAdvanceQuickBankError.value = validation.message
            return
        }
        val valid = validation as QuickBankAccountValidationResult.Valid
        val projectId = _salaryAdvanceSelectedProjectId.value
        val refreshSearch = _salaryAdvanceWorkerSearch.value.trim()
            .ifEmpty {
                _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == cleanEntryId }?.employeeCode.orEmpty()
            }

        _salaryAdvanceQuickBankError.value = null
        _salaryAdvanceQuickBankSuccess.value = null
        _salaryAdvanceQuickBankSaving.value = true

        viewModelScope.launch {
            try {
                val detail = repository.directEntryService.getEntryDetail(cleanEntryId)
                repository.directEntryService.privilegedEditEntry(
                    entryId = cleanEntryId,
                    expectedEntryVersion = detail.version,
                    patch = valid.patch,
                    reason = "Cập nhật nhanh STK nhận tiền từ màn hình ứng lương",
                    baselineFallback = detail
                )
                val msg = "Đã cập nhật STK ${valid.accountNumber} vào hồ sơ NLĐ."
                _salaryAdvanceQuickBankSuccess.value = msg
                showBanner(msg)
                if (projectId.isNotBlank()) {
                    loadSalaryAdvanceProjectWorkers(
                        projectId = projectId,
                        search = refreshSearch,
                        cursor = null,
                        append = false
                    )
                }
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _salaryAdvanceQuickBankError.value = when {
                    e.backendCode == "FORBIDDEN" || e.statusCode == 403 ->
                        "Tài khoản hiện tại không có quyền cập nhật trực tiếp hồ sơ NLĐ này."
                    e.backendCode == "ENTRY_VERSION_CONFLICT" || e.statusCode == 409 ->
                        "Hồ sơ NLĐ vừa có thay đổi mới, vui lòng bấm «Lưu STK vào hồ sơ NLĐ» lại."
                    else -> e.message.ifBlank {
                        "Không thể cập nhật STK vào hồ sơ NLĐ. Vui lòng kiểm tra lại thông tin."
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceQuickBankError.value =
                    "Mất kết nối mạng khi cập nhật STK. Vui lòng thử lại."
            } finally {
                _salaryAdvanceQuickBankSaving.value = false
            }
        }
    }

    fun updateSalaryAdvanceListCompletionFilter(filter: SalaryAdvanceCompletionFilter) {
        _salaryAdvanceListCompletionFilter.value = filter
    }

    fun uploadSalaryAdvanceCreateQuickPortrait(
        entryId: String,
        uri: Uri,
        onSuccess: (() -> Unit)? = null
    ) {
        uploadSalaryAdvanceQuickPortraitInternal(
            entryId = entryId,
            uri = uri,
            isDetail = false,
            onSuccess = onSuccess
        )
    }

    fun uploadSalaryAdvanceDetailQuickPortrait(
        entryId: String,
        uri: Uri,
        onSuccess: (() -> Unit)? = null
    ) {
        uploadSalaryAdvanceQuickPortraitInternal(
            entryId = entryId,
            uri = uri,
            isDetail = true,
            onSuccess = onSuccess
        )
    }

    private fun uploadSalaryAdvanceQuickPortraitInternal(
        entryId: String,
        uri: Uri,
        isDetail: Boolean,
        onSuccess: (() -> Unit)? = null
    ) {
        val uploadingFlow = if (isDetail) _salaryAdvanceDetailPortraitUploading else _salaryAdvanceQuickPortraitUploading
        val errorFlow = if (isDetail) _salaryAdvanceDetailPortraitError else _salaryAdvanceQuickPortraitError
        if (uploadingFlow.value) return
        val cleanEntryId = entryId.trim()
        if (cleanEntryId.isEmpty()) return

        val projectId = _salaryAdvanceSelectedProjectId.value
        val refreshSearch = _salaryAdvanceWorkerSearch.value.trim().ifEmpty {
            _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == cleanEntryId }?.employeeCode.orEmpty()
        }
        val targetRequestId = _salaryAdvanceSelectedRequestId.value
        val reason = if (isDetail) {
            "Cập nhật nhanh ảnh chân dung hồ sơ NLĐ trên phiếu ứng lương tiền mặt"
        } else {
            "Cập nhật nhanh ảnh chân dung hồ sơ NLĐ từ màn hình ứng lương"
        }
        val keyPrefix = if (isDetail) "sa-dpt" else "sa-qpt"

        errorFlow.value = null
        uploadingFlow.value = true

        viewModelScope.launch {
            var stagedRef: StagedDocumentRef? = null
            try {
                val prepared = repository.directEntryService.prepareLocalAttachmentUri(
                    documentType = "WORKER_PORTRAIT",
                    uri = uri
                )
                stagedRef = prepared
                val localPath = prepared.localFilePath ?: throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "FILE_READ_FAILED",
                    message = "Không thể đọc tệp ảnh chân dung đã chọn."
                )
                val bytes = withContext(Dispatchers.IO) { File(localPath).readBytes() }
                val validationError = SalaryAdvanceContract.validateQuickWorkerPortraitFile(
                    mimeType = prepared.mimeType,
                    sizeBytes = bytes.size.toLong()
                )
                if (validationError != null) {
                    errorFlow.value = validationError
                    return@launch
                }
                val entryDetail = repository.directEntryService.getEntryDetail(cleanEntryId)
                val uploadRes = repository.directEntryService.uploadDirectEditDocument(
                    entryId = cleanEntryId,
                    expectedEntryVersion = entryDetail.version,
                    documentType = "WORKER_PORTRAIT",
                    fileBytes = bytes,
                    mimeType = prepared.mimeType,
                    reason = reason,
                    idempotencyBaseKey = SalaryAdvanceContract.newIdempotencyKey(keyPrefix)
                )
                if (!uploadRes.ok) {
                    errorFlow.value = uploadRes.message
                    return@launch
                }
                showBanner("Đã cập nhật ảnh chân dung hồ sơ NLĐ")
                if (isDetail) {
                    if (!targetRequestId.isNullOrBlank()) {
                        loadSalaryAdvanceRequestDetail(targetRequestId)
                    }
                    loadSalaryAdvanceRequests(append = false)
                } else if (projectId.isNotBlank()) {
                    loadSalaryAdvanceProjectWorkers(
                        projectId = projectId,
                        search = refreshSearch,
                        cursor = null,
                        append = false
                    )
                }
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                errorFlow.value = e.message.ifBlank {
                    "Ảnh chân dung NLĐ chỉ chấp nhận định dạng JPEG hoặc PNG (tối đa 10 MB)."
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                errorFlow.value = "Mất kết nối mạng khi tải ảnh chân dung NLĐ. Vui lòng thử lại."
            } finally {
                if (stagedRef != null) {
                    runCatching { repository.directEntryService.deleteLocalAttachmentRef(stagedRef) }
                }
                uploadingFlow.value = false
            }
        }
    }

    fun uploadSalaryAdvanceQuickBankQr(
        entryId: String,
        uri: Uri,
        onSuccess: (() -> Unit)? = null
    ) {
        if (_salaryAdvanceQuickQrUploading.value) return
        val cleanEntryId = entryId.trim()
        if (cleanEntryId.isEmpty()) return
        val projectId = _salaryAdvanceSelectedProjectId.value
        val refreshSearch = _salaryAdvanceWorkerSearch.value.trim()
            .ifEmpty {
                _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == cleanEntryId }?.employeeCode.orEmpty()
            }

        _salaryAdvanceQuickQrError.value = null
        _salaryAdvanceQuickBankSuccess.value = null
        _salaryAdvanceQuickQrUploading.value = true

        viewModelScope.launch {
            var stagedRef: StagedDocumentRef? = null
            try {
                val prepared = repository.directEntryService.prepareLocalAttachmentUri(
                    documentType = "BANK_QR",
                    uri = uri
                )
                stagedRef = prepared
                val detail = repository.directEntryService.getEntryDetail(cleanEntryId)
                val uploadRes = repository.directEntryService.uploadDirectEditDocument(
                    entryId = cleanEntryId,
                    expectedEntryVersion = detail.version,
                    documentType = "BANK_QR",
                    stagedRef = prepared,
                    reason = "Cập nhật nhanh ảnh mã QR nhận tiền từ màn hình ứng lương"
                )
                if (!uploadRes.ok) {
                    _salaryAdvanceQuickQrError.value = uploadRes.message
                    return@launch
                }
                val msg = "Đã tải ảnh mã QR nhận tiền — hồ sơ NLĐ đã đủ điều kiện chuyển khoản qua mã QR."
                _salaryAdvanceQuickBankSuccess.value = msg
                showBanner(msg)
                if (projectId.isNotBlank()) {
                    loadSalaryAdvanceProjectWorkers(
                        projectId = projectId,
                        search = refreshSearch,
                        cursor = null,
                        append = false
                    )
                }
                onSuccess?.invoke()
            } catch (e: BackendApiException) {
                _salaryAdvanceQuickQrError.value = e.message.ifBlank {
                    "Ảnh mã QR không hợp lệ (chỉ chấp nhận JPEG/PNG, tối đa 10 MB)."
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceQuickQrError.value =
                    "Mất kết nối mạng khi tải ảnh mã QR. Vui lòng thử lại."
            } finally {
                if (stagedRef != null) {
                    runCatching { repository.directEntryService.deleteLocalAttachmentRef(stagedRef) }
                }
                _salaryAdvanceQuickQrUploading.value = false
            }
        }
    }

    fun submitSalaryAdvanceTransitionAction(
        action: String,
        noteOverride: String? = null,
        evidenceUris: List<Uri> = emptyList(),
        alsoConfirmDisbursed: Boolean = false
    ) {
        if (_salaryAdvanceActionSubmitting.value || _salaryAdvanceEvidenceReviewSubmitting.value) return
        val detail = _salaryAdvanceActiveDetail.value ?: return
        val cleanAction = action.trim().uppercase(Locale.ROOT)
        val note = (noteOverride ?: _salaryAdvanceActionNoteDraft.value).trim()
        val isDisburser = _salaryAdvanceContext.value?.isDisbursingAccountant == true

        when (cleanAction) {
            "APPROVE" -> {
                if (!detail.request.allowedActions.canApprove) return
            }
            "REQUEST_INFO" -> {
                if (!detail.request.allowedActions.canRequestInfo) return
            }
            "MARK_HANDLED_EXTERNALLY" -> {
                if (!detail.request.allowedActions.canMarkHandledExternally) return
            }
            "PROVIDE_INFO" -> {
                if (!detail.request.allowedActions.canProvideInfo) return
            }
            "WITHDRAW" -> {
                if (!detail.request.allowedActions.canWithdraw) return
            }
            "CONFIRM_DISBURSED" -> {
                if (!detail.request.canConfirmDisbursed) return
            }
            "REJECT" -> {
                if (!detail.request.allowedActions.canReject) return
            }
            else -> return
        }

        val reqId = detail.request.requestId
        val expectedVersion = detail.request.version
        val wasApprovedBeforeAction = detail.request.requestState.equals("APPROVED", ignoreCase = true)
        val key = salaryAdvanceActionIdempotencyKey
        val shouldFollowUpConfirmDisbursed =
            cleanAction == "APPROVE" && alsoConfirmDisbursed && isDisburser
        val shouldAttachEvidence =
            evidenceUris.isNotEmpty() && (cleanAction == "CONFIRM_DISBURSED" || shouldFollowUpConfirmDisbursed)

        _salaryAdvanceDetailError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceError.value = null
        _salaryAdvanceActionSubmitting.value = true

        viewModelScope.launch {
            try {
                var latestDetail = repository.salaryAdvanceService.submitTransitionAction(
                    requestId = reqId,
                    action = cleanAction,
                    expectedVersion = expectedVersion,
                    messageText = note.ifEmpty { null },
                    idempotencyKey = key
                )
                salaryAdvanceActionIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-act")
                _salaryAdvanceActionNoteDraft.value = ""
                applyUpdatedSalaryAdvanceDetail(latestDetail)

                var confirmedDisbursement = cleanAction == "CONFIRM_DISBURSED"
                if (shouldFollowUpConfirmDisbursed && latestDetail.request.canConfirmDisbursed) {
                    latestDetail = repository.salaryAdvanceService.submitTransitionAction(
                        requestId = reqId,
                        action = "CONFIRM_DISBURSED",
                        expectedVersion = latestDetail.request.version,
                        messageText = note.ifEmpty { null },
                        idempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-disb")
                    )
                    confirmedDisbursement = true
                    applyUpdatedSalaryAdvanceDetail(latestDetail)
                }

                var uploadedCount = 0
                var evidenceUploadFailure: String? = null
                if (shouldAttachEvidence && confirmedDisbursement && latestDetail.request.allowedActions.canUploadEvidence) {
                    val limitedUris = evidenceUris.take(SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH)
                    _salaryAdvanceEvidenceUploading.value = true
                    _salaryAdvanceEvidenceUploadProgress.value = 1 to limitedUris.size
                    try {
                        var currentVersion = latestDetail.request.version
                        for ((index, uri) in limitedUris.withIndex()) {
                            _salaryAdvanceEvidenceUploadProgress.value = (index + 1) to limitedUris.size
                            var stagedRef: StagedDocumentRef? = null
                            try {
                                val prepared = repository.directEntryService.prepareLocalAttachmentUri(
                                    documentType = "WORKER_PORTRAIT",
                                    uri = uri
                                )
                                stagedRef = prepared
                                val localPath = prepared.localFilePath ?: throw BackendApiException(
                                    kind = BackendFailureKind.INVALID_REQUEST,
                                    statusCode = 400,
                                    backendCode = "FILE_READ_FAILED",
                                    message = "Không thể đọc tệp ảnh chứng từ đã chọn."
                                )
                                val bytes = withContext(Dispatchers.IO) { File(localPath).readBytes() }
                                val uploaded = repository.salaryAdvanceService.uploadEvidenceBytes(
                                    requestId = reqId,
                                    expectedVersion = currentVersion,
                                    imageBytes = bytes,
                                    mimeType = prepared.mimeType,
                                    captionNote = note.ifEmpty { null },
                                    reserveIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res"),
                                    finalizeIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
                                )
                                latestDetail = uploaded
                                currentVersion = uploaded.request.version
                                uploadedCount++
                                applyUpdatedSalaryAdvanceDetail(uploaded)
                            } finally {
                                if (stagedRef != null) {
                                    runCatching { repository.directEntryService.deleteLocalAttachmentRef(stagedRef) }
                                }
                            }
                        }
                    } catch (uploadErr: BackendApiException) {
                        evidenceUploadFailure = uploadErr.message
                        _salaryAdvanceEvidenceError.value = uploadErr.message
                    } catch (uploadErr: Exception) {
                        uploadErr.rethrowIfCancelled()
                        evidenceUploadFailure = uploadErr.message
                            ?: SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
                        _salaryAdvanceEvidenceError.value = evidenceUploadFailure
                    } finally {
                        _salaryAdvanceEvidenceUploadProgress.value = null
                        _salaryAdvanceEvidenceUploading.value = false
                    }
                }

                loadSalaryAdvanceRequests(append = false)
                showBanner(
                    when {
                        evidenceUploadFailure != null && confirmedDisbursement ->
                            "Đã xác nhận chi tiền, nhưng tải chứng từ lỗi: $evidenceUploadFailure"
                        cleanAction == "APPROVE" && confirmedDisbursement && uploadedCount > 0 ->
                            "Đã chấp thuận, xác nhận đã chi tiền & tải $uploadedCount ảnh chứng từ."
                        cleanAction == "APPROVE" && confirmedDisbursement ->
                            "Đã chấp thuận & xác nhận đã chi tiền."
                        cleanAction == "APPROVE" -> "Đã chấp thuận yêu cầu ứng lương."
                        cleanAction == "REQUEST_INFO" -> "Đã gửi yêu cầu bổ sung thông tin cho QLDA."
                        cleanAction == "MARK_HANDLED_EXTERNALLY" -> "Đã đánh dấu yêu cầu xử lý ngoài hệ thống."
                        cleanAction == "WITHDRAW" -> "Đã rút yêu cầu ứng lương."
                        cleanAction == "CONFIRM_DISBURSED" && uploadedCount > 0 ->
                            "Đã xác nhận chi tiền & tải $uploadedCount ảnh chứng từ."
                        cleanAction == "CONFIRM_DISBURSED" -> "Đã xác nhận chi tiền ứng lương."
                        cleanAction == "REJECT" -> if (wasApprovedBeforeAction) {
                            "Đã hủy đơn ứng lương."
                        } else {
                            "Đã từ chối yêu cầu ứng lương."
                        }
                        else -> "Đã gửi bổ sung thông tin cho Kế toán."
                    }
                )
            } catch (e: BackendApiException) {
                if (SalaryAdvanceContract.isConflictError(e.statusCode, e.backendCode)) {
                    salaryAdvanceActionIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-act")
                    _salaryAdvanceConflictBanner.value = e.message
                    loadSalaryAdvanceRequestDetail(reqId)
                    loadSalaryAdvanceRequests(append = false)
                } else {
                    _salaryAdvanceDetailError.value = e.message
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceDetailError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                _salaryAdvanceActionSubmitting.value = false
            }
        }
    }

    fun submitSalaryAdvanceEvidenceReview(decision: String, noteOverride: String? = null) {
        if (_salaryAdvanceEvidenceReviewSubmitting.value || _salaryAdvanceActionSubmitting.value) return
        val detail = _salaryAdvanceActiveDetail.value ?: return
        if (!detail.request.allowedActions.canReviewEvidence) return
        val currentEv = detail.request.currentEvidence ?: return
        val cleanDecision = decision.trim().uppercase(Locale.ROOT)
        if (cleanDecision !in setOf("REVIEWED", "RETAKE_REQUIRED")) return
        val cleanNote = noteOverride?.trim().orEmpty()
        val cleanKind = currentEv.evidenceKind.trim().uppercase(Locale.ROOT).ifEmpty { "CASH_HANDOVER_PHOTO" }
        val portrait = detail.request.workerPortrait
        if (cleanKind == "CASH_HANDOVER_PHOTO" && cleanDecision == "REVIEWED" && portrait == null) {
            _salaryAdvanceEvidenceError.value =
                SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_WORKER_PORTRAIT_MISSING")
            return
        }

        val reqId = detail.request.requestId
        val expectedVersion = detail.request.version
        val evidenceVersion = currentEv.evidenceVersion
        val expectedPortraitDocId = portrait?.documentId
        val expectedPortraitVersion = portrait?.version
        val key = salaryAdvanceEvidenceReviewIdempotencyKey

        _salaryAdvanceDetailError.value = null
        _salaryAdvanceEvidenceError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceReviewSubmitting.value = true

        viewModelScope.launch {
            try {
                val updated = repository.salaryAdvanceService.reviewEvidence(
                    requestId = reqId,
                    expectedVersion = expectedVersion,
                    evidenceVersion = evidenceVersion,
                    evidenceKind = cleanKind,
                    expectedWorkerPortraitDocumentId = expectedPortraitDocId,
                    expectedWorkerPortraitVersion = expectedPortraitVersion,
                    decision = cleanDecision,
                    note = cleanNote.ifEmpty { null },
                    idempotencyKey = key
                )
                salaryAdvanceEvidenceReviewIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-rev")
                applyUpdatedSalaryAdvanceDetail(updated)
                loadSalaryAdvanceRequests(append = false)
                showBanner(
                    if (cleanDecision == "REVIEWED") {
                        "Đã xác nhận đối chiếu chứng từ nhận tiền."
                    } else {
                        "Đã gửi yêu cầu QLDA chụp / tải lại ảnh chứng từ."
                    }
                )
            } catch (e: BackendApiException) {
                if (SalaryAdvanceContract.isConflictError(e.statusCode, e.backendCode)) {
                    salaryAdvanceEvidenceReviewIdempotencyKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-rev")
                    _salaryAdvanceConflictBanner.value = e.message
                    loadSalaryAdvanceRequestDetail(reqId)
                    loadSalaryAdvanceRequests(append = false)
                } else {
                    _salaryAdvanceEvidenceError.value = e.message
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceEvidenceError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                _salaryAdvanceEvidenceReviewSubmitting.value = false
            }
        }
    }

    fun updateSalaryAdvanceEvidenceCaptionDraft(caption: String) {
        if (_salaryAdvanceEvidenceUploading.value) return
        _salaryAdvanceEvidenceCaptionDraft.value = caption.take(1000)
        _salaryAdvanceEvidenceError.value = null
    }

    fun uploadSalaryAdvanceEvidenceUri(uri: Uri) {
        uploadSalaryAdvanceEvidenceUris(listOf(uri))
    }

    fun uploadSalaryAdvanceEvidenceUris(uris: List<Uri>) {
        if (_salaryAdvanceEvidenceUploading.value) return
        if (uris.isEmpty()) return
        val detail = _salaryAdvanceActiveDetail.value ?: return
        if (!detail.request.allowedActions.canUploadEvidence) return
        if (uris.size > SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH) {
            _salaryAdvanceEvidenceError.value =
                "Chỉ được chọn tối đa ${SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH} ảnh chứng từ mỗi lần gửi."
            return
        }

        _salaryAdvanceEvidenceError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceUploading.value = true
        _salaryAdvanceEvidenceUploadProgress.value = 1 to uris.size

        viewModelScope.launch {
            var currentVersion = detail.request.version
            var uploadedCount = 0
            val captionNote = _salaryAdvanceEvidenceCaptionDraft.value
            try {
                for ((index, uri) in uris.withIndex()) {
                    _salaryAdvanceEvidenceUploadProgress.value = (index + 1) to uris.size
                    var stagedRef: StagedDocumentRef? = null
                    try {
                        val prepared = repository.directEntryService.prepareLocalAttachmentUri(
                            documentType = "WORKER_PORTRAIT",
                            uri = uri
                        )
                        stagedRef = prepared
                        val localPath = prepared.localFilePath ?: throw BackendApiException(
                            kind = BackendFailureKind.INVALID_REQUEST,
                            statusCode = 400,
                            backendCode = "FILE_READ_FAILED",
                            message = "Không thể đọc tệp ảnh chứng từ đã chọn."
                        )
                        val bytes = withContext(Dispatchers.IO) {
                            File(localPath).readBytes()
                        }
                        val updated = performSalaryAdvanceEvidenceUpload(
                            requestId = detail.request.requestId,
                            expectedVersion = currentVersion,
                            imageBytes = bytes,
                            mimeType = prepared.mimeType,
                            captionNote = captionNote,
                            refreshListAfter = false
                        ) ?: break
                        currentVersion = updated.request.version
                        uploadedCount++
                    } finally {
                        if (stagedRef != null) {
                            runCatching { repository.directEntryService.deleteLocalAttachmentRef(stagedRef) }
                        }
                    }
                }
                if (uploadedCount > 0) {
                    if (uploadedCount == uris.size) {
                        _salaryAdvanceEvidenceCaptionDraft.value = ""
                    }
                    loadSalaryAdvanceRequests(append = false)
                    showBanner(
                        if (uploadedCount == 1) {
                            "Đã tải lên ảnh chứng từ nhận tiền thành công."
                        } else {
                            "Đã tải lên thành công $uploadedCount/${uris.size} ảnh chứng từ."
                        }
                    )
                }
            } catch (e: BackendApiException) {
                _salaryAdvanceEvidenceError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                _salaryAdvanceEvidenceError.value =
                    e.message ?: SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                _salaryAdvanceEvidenceUploadProgress.value = null
                _salaryAdvanceEvidenceUploading.value = false
            }
        }
    }

    fun uploadSalaryAdvanceEvidenceBytes(
        imageBytes: ByteArray,
        mimeType: String = "image/jpeg",
        captionNote: String? = _salaryAdvanceEvidenceCaptionDraft.value
    ) {
        if (_salaryAdvanceEvidenceUploading.value) return
        val detail = _salaryAdvanceActiveDetail.value ?: return
        if (!detail.request.allowedActions.canUploadEvidence) return

        _salaryAdvanceEvidenceError.value = null
        _salaryAdvanceConflictBanner.value = null
        _salaryAdvanceEvidenceUploading.value = true
        _salaryAdvanceEvidenceUploadProgress.value = 1 to 1

        viewModelScope.launch {
            try {
                performSalaryAdvanceEvidenceUpload(
                    requestId = detail.request.requestId,
                    expectedVersion = detail.request.version,
                    imageBytes = imageBytes,
                    mimeType = mimeType,
                    captionNote = captionNote,
                    refreshListAfter = true
                )
            } finally {
                _salaryAdvanceEvidenceUploadProgress.value = null
                _salaryAdvanceEvidenceUploading.value = false
            }
        }
    }

    private suspend fun performSalaryAdvanceEvidenceUpload(
        requestId: String,
        expectedVersion: Int,
        imageBytes: ByteArray,
        mimeType: String,
        captionNote: String?,
        refreshListAfter: Boolean = true
    ): SalaryAdvanceRequestDetail? {
        return try {
            val updated = repository.salaryAdvanceService.uploadEvidenceBytes(
                requestId = requestId,
                expectedVersion = expectedVersion,
                imageBytes = imageBytes,
                mimeType = mimeType,
                captionNote = captionNote,
                reserveIdempotencyKey = salaryAdvanceEvidenceReserveKey,
                finalizeIdempotencyKey = salaryAdvanceEvidenceFinalizeKey
            )
            salaryAdvanceEvidenceReserveKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
            salaryAdvanceEvidenceFinalizeKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
            applyUpdatedSalaryAdvanceDetail(updated)
            if (refreshListAfter) {
                _salaryAdvanceEvidenceCaptionDraft.value = ""
                loadSalaryAdvanceRequests(append = false)
                showBanner("Đã tải lên ảnh chứng từ nhận tiền thành công.")
            }
            updated
        } catch (e: BackendApiException) {
            salaryAdvanceEvidenceReserveKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
            salaryAdvanceEvidenceFinalizeKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
            if (SalaryAdvanceContract.isConflictError(e.statusCode, e.backendCode)) {
                _salaryAdvanceConflictBanner.value = e.message
                loadSalaryAdvanceRequestDetail(requestId)
                loadSalaryAdvanceRequests(append = false)
            } else {
                _salaryAdvanceEvidenceError.value = e.message
            }
            null
        } catch (e: Exception) {
            e.rethrowIfCancelled()
            salaryAdvanceEvidenceReserveKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-res")
            salaryAdvanceEvidenceFinalizeKey = SalaryAdvanceContract.newIdempotencyKey("sa-ev-fin")
            _salaryAdvanceEvidenceError.value =
                SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            null
        }
    }

    fun openSalaryAdvanceWorkerHistory() {
        val projectId = _salaryAdvanceSelectedProjectId.value
        val workerId = _salaryAdvanceSelectedWorkerId.value
        val selectedWorker = _salaryAdvanceWorkers.value.firstOrNull { it.workerEntryId == workerId }
        if (projectId.isBlank() || selectedWorker == null) return

        val authDate = _salaryAdvanceContext.value?.authorizationDate.orEmpty()
        val defaultMonth = if (authDate.length >= 7) authDate.substring(0, 7) else "2026-10"
        val defaultFrom = selectedWorker.advance30dSummary?.windowFromDate
            ?: "$defaultMonth-01"
        val defaultTo = selectedWorker.advance30dSummary?.windowToDate
            ?: authDate.ifBlank { "$defaultMonth-30" }

        _salaryAdvanceHistoryTargetRequestId.value = null
        _salaryAdvanceHistoryPeriodMode.value = "THIS_MONTH"
        _salaryAdvanceHistoryMonth.value = defaultMonth
        _salaryAdvanceHistoryFromDate.value = defaultFrom
        _salaryAdvanceHistoryToDate.value = defaultTo
        _salaryAdvanceHistoryError.value = null
        _salaryAdvanceHistoryResponse.value = null
        _salaryAdvanceHistoryItems.value = emptyList()
        _salaryAdvanceHistoryHasMore.value = false
        _salaryAdvanceHistoryNextCursor.value = null
        _salaryAdvanceHistoryOpen.value = true

        loadSalaryAdvanceWorkerHistoryPage(
            requestId = null,
            projectId = projectId,
            workerEntryId = selectedWorker.workerEntryId,
            periodMode = "THIS_MONTH",
            month = null,
            fromDate = null,
            toDate = null,
            cursor = null,
            append = false
        )
    }

    fun openSalaryAdvanceRequestWorkerHistory(requestId: String) {
        val cleanId = requestId.trim()
        if (cleanId.isEmpty()) return
        val detail = _salaryAdvanceActiveDetail.value
        val authDate = _salaryAdvanceContext.value?.authorizationDate.orEmpty()
        val defaultMonth = if (authDate.length >= 7) authDate.substring(0, 7) else "2026-10"
        val defaultFrom = detail?.workerAdvance30dSummary?.windowFromDate
            ?: "$defaultMonth-01"
        val defaultTo = detail?.workerAdvance30dSummary?.windowToDate
            ?: authDate.ifBlank { "$defaultMonth-30" }

        _salaryAdvanceHistoryTargetRequestId.value = cleanId
        _salaryAdvanceHistoryPeriodMode.value = "THIS_MONTH"
        _salaryAdvanceHistoryMonth.value = defaultMonth
        _salaryAdvanceHistoryFromDate.value = defaultFrom
        _salaryAdvanceHistoryToDate.value = defaultTo
        _salaryAdvanceHistoryError.value = null
        _salaryAdvanceHistoryResponse.value = null
        _salaryAdvanceHistoryItems.value = emptyList()
        _salaryAdvanceHistoryHasMore.value = false
        _salaryAdvanceHistoryNextCursor.value = null
        _salaryAdvanceHistoryOpen.value = true

        loadSalaryAdvanceWorkerHistoryPage(
            requestId = cleanId,
            projectId = "",
            workerEntryId = "",
            periodMode = "THIS_MONTH",
            month = null,
            fromDate = null,
            toDate = null,
            cursor = null,
            append = false
        )
    }

    fun closeSalaryAdvanceWorkerHistory() {
        ++salaryAdvanceHistoryFetchToken
        salaryAdvanceHistoryFetchJob?.cancel()
        salaryAdvanceHistoryFetchJob = null
        _salaryAdvanceHistoryOpen.value = false
        _salaryAdvanceHistoryTargetRequestId.value = null
        _salaryAdvanceHistoryLoading.value = false
        _salaryAdvanceHistoryLoadingMore.value = false
    }

    fun selectSalaryAdvanceHistoryPeriodMode(mode: String) {
        val cleanMode = mode.trim().uppercase(Locale.ROOT)
        if (SalaryAdvanceContract.HISTORY_PERIOD_MODES.none { it.first == cleanMode }) return
        _salaryAdvanceHistoryPeriodMode.value = cleanMode
        _salaryAdvanceHistoryError.value = null

        val targetRequestId = _salaryAdvanceHistoryTargetRequestId.value
        val projectId = _salaryAdvanceSelectedProjectId.value
        val workerId = _salaryAdvanceSelectedWorkerId.value
        if (targetRequestId.isNullOrBlank() && (projectId.isBlank() || workerId.isBlank())) return

        when (cleanMode) {
            "THIS_MONTH", "LAST_30_DAYS", "ALL" -> {
                loadSalaryAdvanceWorkerHistoryPage(
                    requestId = targetRequestId,
                    projectId = projectId,
                    workerEntryId = workerId,
                    periodMode = cleanMode,
                    month = null,
                    fromDate = null,
                    toDate = null,
                    cursor = null,
                    append = false
                )
            }
            "MONTH" -> {
                val normalizedMonth = SalaryAdvanceContract.normalizeIsoMonthInput(_salaryAdvanceHistoryMonth.value)
                if (normalizedMonth != null) {
                    loadSalaryAdvanceWorkerHistoryPage(
                        requestId = targetRequestId,
                        projectId = projectId,
                        workerEntryId = workerId,
                        periodMode = "MONTH",
                        month = normalizedMonth,
                        fromDate = null,
                        toDate = null,
                        cursor = null,
                        append = false
                    )
                }
            }
            "CUSTOM_RANGE" -> {
                val normalizedFrom = SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryFromDate.value)
                val normalizedTo = SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryToDate.value)
                if (normalizedFrom != null && normalizedTo != null && normalizedFrom <= normalizedTo) {
                    loadSalaryAdvanceWorkerHistoryPage(
                        requestId = targetRequestId,
                        projectId = projectId,
                        workerEntryId = workerId,
                        periodMode = "CUSTOM_RANGE",
                        month = null,
                        fromDate = normalizedFrom,
                        toDate = normalizedTo,
                        cursor = null,
                        append = false
                    )
                }
            }
        }
    }

    fun updateSalaryAdvanceHistoryMonth(monthInput: String) {
        val clean = monthInput.trim().take(10)
        _salaryAdvanceHistoryMonth.value = clean
        _salaryAdvanceHistoryError.value = null
        if (_salaryAdvanceHistoryPeriodMode.value != "MONTH") return
        val normalizedMonth = SalaryAdvanceContract.normalizeIsoMonthInput(clean)
        if (normalizedMonth == null) {
            _salaryAdvanceHistoryError.value = "Vui lòng chọn tháng hợp lệ (YYYY-MM)."
            return
        }
        val targetRequestId = _salaryAdvanceHistoryTargetRequestId.value
        val projectId = _salaryAdvanceSelectedProjectId.value
        val workerId = _salaryAdvanceSelectedWorkerId.value
        if (targetRequestId.isNullOrBlank() && (projectId.isBlank() || workerId.isBlank())) return
        loadSalaryAdvanceWorkerHistoryPage(
            requestId = targetRequestId,
            projectId = projectId,
            workerEntryId = workerId,
            periodMode = "MONTH",
            month = normalizedMonth,
            fromDate = null,
            toDate = null,
            cursor = null,
            append = false
        )
    }

    fun updateSalaryAdvanceHistoryDateRange(fromDateInput: String, toDateInput: String) {
        _salaryAdvanceHistoryFromDate.value = fromDateInput.trim().take(16)
        _salaryAdvanceHistoryToDate.value = toDateInput.trim().take(16)
        _salaryAdvanceHistoryError.value = null
    }

    fun applySalaryAdvanceHistoryCustomRange() {
        val normalizedFrom = SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryFromDate.value)
        val normalizedTo = SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryToDate.value)
        if (normalizedFrom == null || normalizedTo == null) {
            _salaryAdvanceHistoryError.value = "Vui lòng chọn đầy đủ từ ngày và đến ngày hợp lệ."
            return
        }
        if (normalizedFrom > normalizedTo) {
            _salaryAdvanceHistoryError.value = "Ngày bắt đầu không được lớn hơn ngày kết thúc."
            return
        }
        _salaryAdvanceHistoryError.value = null
        val targetRequestId = _salaryAdvanceHistoryTargetRequestId.value
        val projectId = _salaryAdvanceSelectedProjectId.value
        val workerId = _salaryAdvanceSelectedWorkerId.value
        if (targetRequestId.isNullOrBlank() && (projectId.isBlank() || workerId.isBlank())) return
        loadSalaryAdvanceWorkerHistoryPage(
            requestId = targetRequestId,
            projectId = projectId,
            workerEntryId = workerId,
            periodMode = "CUSTOM_RANGE",
            month = null,
            fromDate = normalizedFrom,
            toDate = normalizedTo,
            cursor = null,
            append = false
        )
    }

    fun loadMoreSalaryAdvanceWorkerHistory() {
        val targetRequestId = _salaryAdvanceHistoryTargetRequestId.value
        val projectId = _salaryAdvanceSelectedProjectId.value
        val workerId = _salaryAdvanceSelectedWorkerId.value
        val cursor = _salaryAdvanceHistoryNextCursor.value
        val mode = _salaryAdvanceHistoryPeriodMode.value
        if (
            (targetRequestId.isNullOrBlank() && (projectId.isBlank() || workerId.isBlank())) ||
            cursor.isNullOrBlank() ||
            !_salaryAdvanceHistoryHasMore.value ||
            _salaryAdvanceHistoryLoading.value ||
            _salaryAdvanceHistoryLoadingMore.value
        ) {
            return
        }
        val month = if (mode == "MONTH") {
            SalaryAdvanceContract.normalizeIsoMonthInput(_salaryAdvanceHistoryMonth.value)
        } else null
        val fromDate = if (mode == "CUSTOM_RANGE") {
            SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryFromDate.value)
        } else null
        val toDate = if (mode == "CUSTOM_RANGE") {
            SalaryAdvanceContract.normalizeIsoDateInput(_salaryAdvanceHistoryToDate.value)
        } else null

        loadSalaryAdvanceWorkerHistoryPage(
            requestId = targetRequestId,
            projectId = projectId,
            workerEntryId = workerId,
            periodMode = mode,
            month = month,
            fromDate = fromDate,
            toDate = toDate,
            cursor = cursor,
            append = true
        )
    }

    private fun loadSalaryAdvanceWorkerHistoryPage(
        requestId: String?,
        projectId: String,
        workerEntryId: String,
        periodMode: String,
        month: String?,
        fromDate: String?,
        toDate: String?,
        cursor: String?,
        append: Boolean
    ) {
        val token = ++salaryAdvanceHistoryFetchToken
        salaryAdvanceHistoryFetchJob?.cancel()
        val isAppend = append && !cursor.isNullOrBlank()
        if (isAppend) {
            _salaryAdvanceHistoryLoadingMore.value = true
        } else {
            _salaryAdvanceHistoryLoading.value = true
            _salaryAdvanceHistoryError.value = null
        }

        salaryAdvanceHistoryFetchJob = viewModelScope.launch {
            try {
                val res = if (!requestId.isNullOrBlank()) {
                    repository.salaryAdvanceService.listRequestWorkerHistory(
                        requestId = requestId,
                        periodMode = periodMode,
                        month = month,
                        fromDate = fromDate,
                        toDate = toDate,
                        cursor = if (isAppend) cursor else null,
                        pageSize = 20
                    )
                } else {
                    repository.salaryAdvanceService.listProjectWorkerHistory(
                        projectId = projectId,
                        workerEntryId = workerEntryId,
                        periodMode = periodMode,
                        month = month,
                        fromDate = fromDate,
                        toDate = toDate,
                        cursor = if (isAppend) cursor else null,
                        pageSize = 20
                    )
                }
                if (token != salaryAdvanceHistoryFetchToken) return@launch
                _salaryAdvanceHistoryResponse.value = res
                _salaryAdvanceHistoryItems.value = if (isAppend) {
                    val existingIds = _salaryAdvanceHistoryItems.value.map { it.requestId }.toHashSet()
                    _salaryAdvanceHistoryItems.value + res.items.filterNot { it.requestId in existingIds }
                } else {
                    res.items
                }
                _salaryAdvanceHistoryHasMore.value = res.hasMore
                _salaryAdvanceHistoryNextCursor.value = res.nextCursor
            } catch (e: BackendApiException) {
                if (token != salaryAdvanceHistoryFetchToken) return@launch
                _salaryAdvanceHistoryError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != salaryAdvanceHistoryFetchToken) return@launch
                _salaryAdvanceHistoryError.value =
                    SalaryAdvanceContract.errorMessageForCode("SALARY_ADVANCE_UNAVAILABLE")
            } finally {
                if (token == salaryAdvanceHistoryFetchToken) {
                    _salaryAdvanceHistoryLoading.value = false
                    _salaryAdvanceHistoryLoadingMore.value = false
                }
            }
        }
    }

    // =========================================================================
    // Recruitment Posts (Read-Only Feed & Detail)
    // =========================================================================

    fun cancelInFlightRecruitmentPostRequests() {
        ++recruitmentPostsFetchToken
        recruitmentPostsFetchJob?.cancel()
        recruitmentPostsFetchJob = null
        _recruitmentPostsLoading.value = false
        _recruitmentPostsLoadingMore.value = false
        ++myRecruitmentPostsFetchToken
        myRecruitmentPostsFetchJob?.cancel()
        myRecruitmentPostsFetchJob = null
        _myRecruitmentPostsLoading.value = false
        _myRecruitmentPostsLoadingMore.value = false
        ++recruitmentPostContextFetchToken
        recruitmentPostContextFetchJob?.cancel()
        recruitmentPostContextFetchJob = null
        _recruitmentPostContextLoading.value = false
        ++recruitmentPostDetailFetchToken
        recruitmentPostDetailFetchJob?.cancel()
        recruitmentPostDetailFetchJob = null
        _recruitmentPostDetailLoading.value = false
    }

    fun resetRecruitmentPostsState() {
        cancelInFlightRecruitmentPostRequests()
        _recruitmentPostsActiveTab.value = "published"
        _recruitmentPosts.value = emptyList()
        _recruitmentTotalCount.value = null
        _recruitmentIndustrialParks.value = emptyList()
        _recruitmentLaborTypes.value = emptyList()
        _recruitmentPostsError.value = null
        _recruitmentPostsErrorCode.value = null
        _recruitmentPostsHasMore.value = false
        _recruitmentPostsNextCursor.value = null
        _recruitmentPostsSnapshotToken.value = null
        _recruitmentPostsAccessDenied.value = false
        _recruitmentPostsFeatureUnavailable.value = false
        _recruitmentPostContext.value = null
        _recruitmentPostContextError.value = null
        _myRecruitmentPosts.value = emptyList()
        _myRecruitmentPostsError.value = null
        _myRecruitmentPostsHasMore.value = false
        _myRecruitmentPostsNextCursor.value = null
        _myRecruitmentPostsSnapshotToken.value = null
        _recruitmentPostMutationBusy.value = false
        _recruitmentPostMutationError.value = null
        _recruitmentPostStaleReloadedItem.value = null
        pendingRecruitmentWriteKey = null
        pendingRecruitmentWithdrawKey = null
        _selectedRecruitmentPostDetail.value = null
        _recruitmentPostDetailError.value = null
        _recruitmentPostDetailBriefId.value = null
        _selectedRecruitmentIndustrialParkId.value = null
        _selectedRecruitmentLaborTypeKey.value = null
    }

    fun selectRecruitmentPostsTab(tabKey: String) {
        val target = if (tabKey == "mine") "mine" else "published"
        if (_recruitmentPostsActiveTab.value == target) return
        _recruitmentPostsActiveTab.value = target
        if (target == "mine") {
            if (_recruitmentPostContext.value == null && !_recruitmentPostContextLoading.value) {
                loadRecruitmentPostContext(force = true)
            }
            if (_myRecruitmentPosts.value.isEmpty() && !_myRecruitmentPostsLoading.value && !_recruitmentPostsAccessDenied.value) {
                loadMyRecruitmentPosts(reset = true)
            }
        }
    }

    fun clearRecruitmentPostMutationState() {
        _recruitmentPostMutationError.value = null
        _recruitmentPostStaleReloadedItem.value = null
        pendingRecruitmentWriteKey = null
        pendingRecruitmentWithdrawKey = null
    }

    private fun resolveRecruitmentWriteIdempotencyKey(fingerprint: String): String {
        val current = pendingRecruitmentWriteKey
        if (current != null && current.first == fingerprint) {
            return current.second
        }
        val fresh = UUID.randomUUID().toString()
        pendingRecruitmentWriteKey = fingerprint to fresh
        return fresh
    }

    private fun resolveRecruitmentWithdrawIdempotencyKey(briefId: String, expectedVersion: Int): String {
        val fingerprint = "$briefId:$expectedVersion"
        val current = pendingRecruitmentWithdrawKey
        if (current != null && current.first == fingerprint) {
            return current.second
        }
        val fresh = UUID.randomUUID().toString()
        pendingRecruitmentWithdrawKey = fingerprint to fresh
        return fresh
    }

    fun loadRecruitmentPostContext(
        force: Boolean = false,
        actorOverride: AppActor? = null
    ) {
        if (!force && (_recruitmentPostContext.value != null || _recruitmentPostContextLoading.value)) return
        val actor = resolveSessionActor(actorOverride) ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        val token = ++recruitmentPostContextFetchToken
        recruitmentPostContextFetchJob?.cancel()
        _recruitmentPostContextLoading.value = true
        _recruitmentPostContextError.value = null

        recruitmentPostContextFetchJob = viewModelScope.launch {
            try {
                val context = repository.recruitmentPostService.getRecruitmentPostContext()
                if (token != recruitmentPostContextFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                _recruitmentPostContext.value = context
                _recruitmentPostContextError.value = null
            } catch (e: BackendApiException) {
                if (token != recruitmentPostContextFetchToken) return@launch
                val code = e.backendCode?.trim()?.uppercase(Locale.ROOT)
                if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.statusCode == 401 || code == "UNAUTHENTICATED") {
                    resetRecruitmentPostsState()
                    return@launch
                }
                if (!isSessionValid(expectedGen, expectedUserId)) return@launch
                if (e.kind == BackendFailureKind.FORBIDDEN ||
                    e.statusCode == 403 ||
                    code == "ACTOR_NOT_AVAILABLE" ||
                    code == "RECRUITMENT_POST_ACCESS_DENIED"
                ) {
                    _recruitmentPostContext.value = null
                    _recruitmentPostContextError.value = RecruitmentPostContract.errorMessageForCode(
                        code ?: "RECRUITMENT_POST_ACCESS_DENIED"
                    )
                } else {
                    _recruitmentPostContextError.value = e.message.ifBlank {
                        RecruitmentPostContract.errorMessageForCode(code)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != recruitmentPostContextFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                _recruitmentPostContextError.value = RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                if (token == recruitmentPostContextFetchToken && isSessionValid(expectedGen, expectedUserId)) {
                    _recruitmentPostContextLoading.value = false
                }
            }
        }
    }

    fun loadMyRecruitmentPosts(
        reset: Boolean = true,
        actorOverride: AppActor? = null
    ) {
        loadMyRecruitmentPostsInternal(reset = reset, actorOverride = actorOverride, isSnapshotInvalidRetry = false)
    }

    fun loadMoreMyRecruitmentPosts(actorOverride: AppActor? = null) {
        if (!_myRecruitmentPostsHasMore.value || _myRecruitmentPostsLoading.value || _myRecruitmentPostsLoadingMore.value) {
            return
        }
        loadMyRecruitmentPostsInternal(reset = false, actorOverride = actorOverride, isSnapshotInvalidRetry = false)
    }

    private fun loadMyRecruitmentPostsInternal(
        reset: Boolean,
        actorOverride: AppActor?,
        isSnapshotInvalidRetry: Boolean
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        val token = ++myRecruitmentPostsFetchToken
        myRecruitmentPostsFetchJob?.cancel()

        val cursorToSend = if (reset) null else _myRecruitmentPostsNextCursor.value?.trim()?.takeIf { it.isNotEmpty() }
        val snapshotToSend = if (reset) null else _myRecruitmentPostsSnapshotToken.value?.trim()?.takeIf { it.isNotEmpty() }
        if (!reset && (cursorToSend == null || snapshotToSend == null)) return

        if (reset) {
            _myRecruitmentPostsLoading.value = true
            _myRecruitmentPostsLoadingMore.value = false
        } else {
            _myRecruitmentPostsLoadingMore.value = true
        }
        _myRecruitmentPostsError.value = null

        myRecruitmentPostsFetchJob = viewModelScope.launch {
            var retryingSnapshot = false
            try {
                val res = repository.recruitmentPostService.listMyRecruitmentPosts(
                    pageSize = RecruitmentPostContract.DEFAULT_PAGE_SIZE,
                    cursor = cursorToSend,
                    snapshotToken = snapshotToSend
                )
                if (token != myRecruitmentPostsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                _myRecruitmentPosts.value = if (reset) {
                    res.items
                } else {
                    RecruitmentPostContract.mergeUniqueItems(_myRecruitmentPosts.value, res.items)
                }
                _myRecruitmentPostsHasMore.value = res.hasMore
                _myRecruitmentPostsNextCursor.value = res.nextCursor
                _myRecruitmentPostsSnapshotToken.value = res.snapshotToken
                _myRecruitmentPostsError.value = null
            } catch (e: BackendApiException) {
                if (token != myRecruitmentPostsFetchToken) return@launch
                val code = e.backendCode?.trim()?.uppercase(Locale.ROOT)
                if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.statusCode == 401 || code == "UNAUTHENTICATED") {
                    resetRecruitmentPostsState()
                    return@launch
                }
                if (!isSessionValid(expectedGen, expectedUserId)) return@launch
                if (code == "RECRUITMENT_POST_SNAPSHOT_INVALID" && !isSnapshotInvalidRetry) {
                    retryingSnapshot = true
                    _myRecruitmentPostsLoading.value = false
                    _myRecruitmentPostsLoadingMore.value = false
                    loadMyRecruitmentPostsInternal(reset = true, actorOverride = actorOverride, isSnapshotInvalidRetry = true)
                    return@launch
                }
                if (e.kind == BackendFailureKind.FORBIDDEN ||
                    e.statusCode == 403 ||
                    code == "ACTOR_NOT_AVAILABLE" ||
                    code == "RECRUITMENT_POST_ACCESS_DENIED"
                ) {
                    _myRecruitmentPosts.value = emptyList()
                    _myRecruitmentPostsHasMore.value = false
                    _myRecruitmentPostsError.value = RecruitmentPostContract.errorMessageForCode(
                        code ?: "RECRUITMENT_POST_ACCESS_DENIED"
                    )
                } else {
                    _myRecruitmentPostsError.value = e.message.ifBlank {
                        RecruitmentPostContract.errorMessageForCode(code)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != myRecruitmentPostsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                _myRecruitmentPostsError.value = RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                if (!retryingSnapshot && token == myRecruitmentPostsFetchToken && isSessionValid(expectedGen, expectedUserId)) {
                    _myRecruitmentPostsLoading.value = false
                    _myRecruitmentPostsLoadingMore.value = false
                }
            }
        }
    }

    private fun applyUpdatedPostItemAcrossLists(updated: RecruitmentPostItem) {
        if (_selectedRecruitmentPostDetail.value?.briefId == updated.briefId) {
            _selectedRecruitmentPostDetail.value = updated
        }
        val currentMine = _myRecruitmentPosts.value
        _myRecruitmentPosts.value = if (currentMine.any { it.briefId == updated.briefId }) {
            currentMine.map { if (it.briefId == updated.briefId) updated else it }
        } else {
            listOf(updated) + currentMine
        }
        val currentPublished = _recruitmentPosts.value
        if (updated.status == "WITHDRAWN") {
            _recruitmentPosts.value = currentPublished.filterNot { it.briefId == updated.briefId }
        } else if (currentPublished.any { it.briefId == updated.briefId }) {
            _recruitmentPosts.value = currentPublished.map { if (it.briefId == updated.briefId) updated else it }
        }
    }

    fun submitCreateRecruitmentPost(
        projectId: String,
        industrialParkId: String,
        content: RecruitmentPostContentInput,
        actorOverride: AppActor? = null,
        onSuccess: (RecruitmentPostMutationResult) -> Unit = {}
    ) {
        if (_recruitmentPostMutationBusy.value) return
        val actor = resolveSessionActor(actorOverride) ?: return
        val guard = captureMutationSessionGuard()
        val liveContext = _recruitmentPostContext.value
        val resolvedCustomerName = content.general.customerName.trim().ifEmpty {
            liveContext?.managedProjects
                ?.firstOrNull { it.projectId == projectId.trim() }
                ?.displayName
                ?.trim()
                .orEmpty()
                .ifEmpty { projectId.trim() }
        }
        val effectiveContent = if (liveContext?.hasActorPhoneField == true) {
            val dbPhone = liveContext.actorPhone?.trim().orEmpty()
            val resolvedPhone = dbPhone.ifEmpty { RecruitmentPostContract.DEFAULT_SUPPORT_HOTLINE }
            content.copy(
                general = content.general.copy(
                    customerName = resolvedCustomerName,
                    managerPhone = resolvedPhone
                )
            )
        } else if (resolvedCustomerName != content.general.customerName) {
            content.copy(general = content.general.copy(customerName = resolvedCustomerName))
        } else {
            content
        }
        val fingerprint = try {
            val body = RecruitmentPostContract.buildCreateBody(projectId, industrialParkId, effectiveContent)
            "create|${body.toString()}"
        } catch (e: BackendApiException) {
            _recruitmentPostMutationError.value = e.message
            return
        }
        val idempotencyKey = resolveRecruitmentWriteIdempotencyKey(fingerprint)
        _recruitmentPostMutationBusy.value = true
        _recruitmentPostMutationError.value = null
        _recruitmentPostStaleReloadedItem.value = null

        viewModelScope.launch {
            try {
                val res = repository.recruitmentPostService.createRecruitmentPost(
                    projectId = projectId,
                    industrialParkId = industrialParkId,
                    content = effectiveContent,
                    idempotencyKey = idempotencyKey
                )
                if (!isMutationSessionStillValid(guard)) return@launch
                pendingRecruitmentWriteKey = null
                _recruitmentPostsActiveTab.value = "mine"
                applyUpdatedPostItemAcrossLists(res.post)
                loadMyRecruitmentPosts(reset = true, actorOverride = actor)
                loadRecruitmentPosts(reset = true, actorOverride = actor)
                showBanner("Đã đăng tin tuyển dụng mới.")
                onSuccess(res)
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(guard)) return@launch
                handleRecruitmentMutationError(e, briefId = null, actor = actor, isWithdraw = false)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(guard)) return@launch
                _recruitmentPostMutationError.value = e.message
                    ?: RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                _recruitmentPostMutationBusy.value = false
            }
        }
    }

    fun submitUpdateRecruitmentPost(
        briefId: String,
        expectedVersion: Int,
        content: RecruitmentPostContentInput,
        actorOverride: AppActor? = null,
        onSuccess: (RecruitmentPostMutationResult) -> Unit = {}
    ) {
        if (_recruitmentPostMutationBusy.value) return
        val actor = resolveSessionActor(actorOverride) ?: return
        val guard = captureMutationSessionGuard()
        val cleanBriefId = briefId.trim()
        val effectiveContent = if (content.general.customerName.trim().isEmpty()) {
            val existingPost = _selectedRecruitmentPostDetail.value?.takeIf { it.briefId == cleanBriefId }
                ?: _myRecruitmentPosts.value.firstOrNull { it.briefId == cleanBriefId }
                ?: _recruitmentPosts.value.firstOrNull { it.briefId == cleanBriefId }
            val fallbackCustomerName = existingPost?.project?.displayName?.trim().orEmpty()
                .ifEmpty { existingPost?.general?.customerName?.trim().orEmpty() }
            if (fallbackCustomerName.isNotEmpty()) {
                content.copy(general = content.general.copy(customerName = fallbackCustomerName))
            } else {
                content
            }
        } else {
            content
        }
        val fingerprint = try {
            val body = RecruitmentPostContract.buildUpdateBody(expectedVersion, effectiveContent)
            "update|$cleanBriefId|${body.toString()}"
        } catch (e: BackendApiException) {
            _recruitmentPostMutationError.value = e.message
            return
        }
        val idempotencyKey = resolveRecruitmentWriteIdempotencyKey(fingerprint)
        _recruitmentPostMutationBusy.value = true
        _recruitmentPostMutationError.value = null
        _recruitmentPostStaleReloadedItem.value = null

        viewModelScope.launch {
            try {
                val res = repository.recruitmentPostService.updateRecruitmentPost(
                    briefId = cleanBriefId,
                    expectedVersion = expectedVersion,
                    content = effectiveContent,
                    idempotencyKey = idempotencyKey
                )
                if (!isMutationSessionStillValid(guard)) return@launch
                pendingRecruitmentWriteKey = null
                applyUpdatedPostItemAcrossLists(res.post)
                loadMyRecruitmentPosts(reset = true, actorOverride = actor)
                loadRecruitmentPosts(reset = true, actorOverride = actor)
                showBanner("Đã cập nhật tin tuyển dụng.")
                onSuccess(res)
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(guard)) return@launch
                handleRecruitmentMutationError(e, briefId = cleanBriefId, actor = actor, isWithdraw = false)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(guard)) return@launch
                _recruitmentPostMutationError.value = e.message
                    ?: RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                _recruitmentPostMutationBusy.value = false
            }
        }
    }

    fun submitWithdrawRecruitmentPost(
        briefId: String,
        expectedVersion: Int,
        actorOverride: AppActor? = null,
        onSuccess: (RecruitmentPostMutationResult) -> Unit = {}
    ) {
        if (_recruitmentPostMutationBusy.value) return
        val actor = resolveSessionActor(actorOverride) ?: return
        val guard = captureMutationSessionGuard()
        val cleanBriefId = briefId.trim()
        val idempotencyKey = resolveRecruitmentWithdrawIdempotencyKey(cleanBriefId, expectedVersion)
        _recruitmentPostMutationBusy.value = true
        _recruitmentPostMutationError.value = null
        _recruitmentPostStaleReloadedItem.value = null

        viewModelScope.launch {
            try {
                val res = repository.recruitmentPostService.withdrawRecruitmentPost(
                    briefId = cleanBriefId,
                    expectedVersion = expectedVersion,
                    idempotencyKey = idempotencyKey
                )
                if (!isMutationSessionStillValid(guard)) return@launch
                pendingRecruitmentWithdrawKey = null
                applyUpdatedPostItemAcrossLists(res.post)
                loadMyRecruitmentPosts(reset = true, actorOverride = actor)
                loadRecruitmentPosts(reset = true, actorOverride = actor)
                showBanner("Đã rút tin tuyển dụng.")
                onSuccess(res)
            } catch (e: BackendApiException) {
                if (!isMutationSessionStillValid(guard)) return@launch
                handleRecruitmentMutationError(e, briefId = cleanBriefId, actor = actor, isWithdraw = true)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(guard)) return@launch
                _recruitmentPostMutationError.value = e.message
                    ?: RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                _recruitmentPostMutationBusy.value = false
            }
        }
    }

    private suspend fun handleRecruitmentMutationError(
        e: BackendApiException,
        briefId: String?,
        actor: AppActor,
        isWithdraw: Boolean
    ) {
        val code = e.backendCode?.trim()?.uppercase(Locale.ROOT)
        if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.statusCode == 401 || code == "UNAUTHENTICATED") {
            resetRecruitmentPostsState()
            return
        }
        // Keep Idempotency-Key ONLY on transient network/timeout/5xx retries
        if (e.kind != BackendFailureKind.NETWORK && e.kind != BackendFailureKind.SERVER_UNAVAILABLE) {
            if (isWithdraw) pendingRecruitmentWithdrawKey = null else pendingRecruitmentWriteKey = null
        }
        when {
            e.kind == BackendFailureKind.FORBIDDEN ||
                e.statusCode == 403 ||
                code == "RECRUITMENT_POST_ACCESS_DENIED" ||
                code == "ACTOR_NOT_AVAILABLE" -> {
                _recruitmentPostMutationError.value = RecruitmentPostContract.errorMessageForCode(
                    code ?: "RECRUITMENT_POST_ACCESS_DENIED"
                )
                loadRecruitmentPostContext(force = true, actorOverride = actor)
            }
            code == "RECRUITMENT_POST_STALE" && !briefId.isNullOrBlank() -> {
                _recruitmentPostMutationError.value = RecruitmentPostContract.errorMessageForCode(code)
                val latest = runCatching {
                    repository.recruitmentPostService.getRecruitmentPostDetail(briefId)
                }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                if (latest != null) {
                    applyUpdatedPostItemAcrossLists(latest)
                    _recruitmentPostStaleReloadedItem.value = latest
                }
            }
            code == "RECRUITMENT_POST_ALREADY_WITHDRAWN" && !briefId.isNullOrBlank() -> {
                _recruitmentPostMutationError.value = RecruitmentPostContract.errorMessageForCode(code)
                _recruitmentPosts.value = _recruitmentPosts.value.filterNot { it.briefId == briefId }
                val latest = runCatching {
                    repository.recruitmentPostService.getRecruitmentPostDetail(briefId)
                }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                if (latest != null) {
                    applyUpdatedPostItemAcrossLists(latest)
                } else {
                    _myRecruitmentPosts.value = _myRecruitmentPosts.value.map { existing ->
                        if (existing.briefId == briefId) {
                            existing.copy(
                                status = "WITHDRAWN",
                                allowedActions = existing.allowedActions.copy(canEdit = false, canWithdraw = false)
                            )
                        } else existing
                    }
                }
            }
            else -> {
                _recruitmentPostMutationError.value = if (code != null && RecruitmentPostContract.ERROR_MESSAGES.containsKey(code)) {
                    RecruitmentPostContract.errorMessageForCode(code)
                } else {
                    e.message.ifBlank { RecruitmentPostContract.errorMessageForCode(code) }
                }
            }
        }
    }

    fun setRecruitmentIndustrialParkFilter(parkId: String?) {
        val normalized = parkId?.trim()?.takeIf { it.isNotEmpty() }
        if (_selectedRecruitmentIndustrialParkId.value == normalized) return
        _selectedRecruitmentIndustrialParkId.value = normalized
        loadRecruitmentPosts(reset = true)
    }

    fun setRecruitmentLaborTypeFilter(laborTypeKey: String?) {
        val normalized = laborTypeKey?.trim()?.takeIf { it.isNotEmpty() }
        if (_selectedRecruitmentLaborTypeKey.value == normalized) return
        _selectedRecruitmentLaborTypeKey.value = normalized
        loadRecruitmentPosts(reset = true)
    }

    fun clearRecruitmentPostFilters() {
        if (_selectedRecruitmentIndustrialParkId.value == null && _selectedRecruitmentLaborTypeKey.value == null) return
        _selectedRecruitmentIndustrialParkId.value = null
        _selectedRecruitmentLaborTypeKey.value = null
        loadRecruitmentPosts(reset = true)
    }

    fun ensureAllRecruitmentPostsLoaded(
        maxAutoPages: Int = 50,
        actorOverride: AppActor? = null
    ) {
        if (_recruitmentPostsAccessDenied.value || _recruitmentPostsFeatureUnavailable.value) return
        if (_recruitmentPosts.value.isEmpty() && !_recruitmentPostsLoading.value) {
            loadRecruitmentPosts(
                reset = true,
                actorOverride = actorOverride,
                autoLoadAllPages = true
            )
            return
        }
        if (_recruitmentPostsHasMore.value &&
            _recruitmentPostsError.value == null &&
            !_recruitmentPostsLoading.value &&
            !_recruitmentPostsLoadingMore.value
        ) {
            loadRecruitmentPostsInternal(
                reset = false,
                actorOverride = actorOverride,
                isSnapshotInvalidRetry = false,
                autoLoadAllPages = true,
                maxAutoPages = maxAutoPages
            )
        }
    }

    fun ensureAllRecruitmentPostsLoadedForFiltering(actorOverride: AppActor? = null) {
        ensureAllRecruitmentPostsLoaded(maxAutoPages = 50, actorOverride = actorOverride)
    }

    fun loadRecruitmentPosts(
        reset: Boolean = true,
        actorOverride: AppActor? = null,
        autoLoadAllPages: Boolean = false
    ) {
        loadRecruitmentPostsInternal(
            reset = reset,
            actorOverride = actorOverride,
            isSnapshotInvalidRetry = false,
            autoLoadAllPages = autoLoadAllPages
        )
    }

    fun loadMoreRecruitmentPosts(actorOverride: AppActor? = null) {
        if (
            _recruitmentPostsLoading.value ||
            _recruitmentPostsLoadingMore.value ||
            !_recruitmentPostsHasMore.value ||
            _recruitmentPostsAccessDenied.value ||
            _recruitmentPostsFeatureUnavailable.value
        ) {
            return
        }
        val cursor = _recruitmentPostsNextCursor.value?.trim().orEmpty()
        val snapshotToken = _recruitmentPostsSnapshotToken.value?.trim().orEmpty()
        if (cursor.isEmpty() || snapshotToken.isEmpty()) {
            return
        }
        loadRecruitmentPostsInternal(
            reset = false,
            actorOverride = actorOverride,
            isSnapshotInvalidRetry = false,
            autoLoadAllPages = false
        )
    }

    private fun mergeIndustrialParks(
        current: List<RecruitmentPostIndustrialParkSummary>,
        incoming: List<RecruitmentPostIndustrialParkSummary>
    ): List<RecruitmentPostIndustrialParkSummary> {
        if (incoming.isEmpty()) return current
        val map = LinkedHashMap<String, RecruitmentPostIndustrialParkSummary>()
        for (item in current) {
            val id = item.industrialParkId.trim().lowercase(Locale.ROOT)
            if (id.isNotEmpty()) map[id] = item
        }
        for (item in incoming) {
            val id = item.industrialParkId.trim().lowercase(Locale.ROOT)
            if (id.isNotEmpty()) map[id] = item
        }
        return map.values.toList()
    }

    private fun mergeLaborTypes(
        current: List<RecruitmentPostLaborTypeSummary>,
        incoming: List<RecruitmentPostLaborTypeSummary>
    ): List<RecruitmentPostLaborTypeSummary> {
        if (incoming.isEmpty()) return current
        val map = LinkedHashMap<String, RecruitmentPostLaborTypeSummary>()
        for (item in current) {
            val key = item.laborTypeKey.trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty()) map[key] = item
        }
        for (item in incoming) {
            val key = item.laborTypeKey.trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty()) map[key] = item
        }
        return map.values.toList()
    }

    private fun applyRecruitmentFacets(
        res: RecruitmentPostListResult,
        reset: Boolean
    ) {
        val hasAuthoritativeFacets = res.totalCount != null ||
            res.industrialParks.any { it.jobCount != null } ||
            res.laborTypes.any { it.jobCount != null }
        if (hasAuthoritativeFacets) {
            _recruitmentTotalCount.value = res.totalCount
            _recruitmentIndustrialParks.value = res.industrialParks
            _recruitmentLaborTypes.value = res.laborTypes
        } else {
            if (res.industrialParks.isNotEmpty()) {
                _recruitmentIndustrialParks.value = mergeIndustrialParks(
                    current = if (reset) emptyList() else _recruitmentIndustrialParks.value,
                    incoming = res.industrialParks
                )
            }
            if (res.laborTypes.isNotEmpty()) {
                _recruitmentLaborTypes.value = mergeLaborTypes(
                    current = if (reset) emptyList() else _recruitmentLaborTypes.value,
                    incoming = res.laborTypes
                )
            }
        }
    }

    private fun loadRecruitmentPostsInternal(
        reset: Boolean,
        actorOverride: AppActor? = null,
        isSnapshotInvalidRetry: Boolean,
        autoLoadAllPages: Boolean = false,
        maxAutoPages: Int = 50
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        if (!reset && (_recruitmentPostsLoading.value || _recruitmentPostsLoadingMore.value)) {
            return
        }

        val expectedCursor = if (reset) null else _recruitmentPostsNextCursor.value?.trim()?.takeIf { it.isNotEmpty() }
        val expectedSnapshot = if (reset) null else _recruitmentPostsSnapshotToken.value?.trim()?.takeIf { it.isNotEmpty() }
        if (!reset && (expectedCursor == null || expectedSnapshot == null)) {
            return
        }

        val activeParkId = _selectedRecruitmentIndustrialParkId.value
        val activeLaborKey = _selectedRecruitmentLaborTypeKey.value
        val token = ++recruitmentPostsFetchToken
        recruitmentPostsFetchJob?.cancel()
        if (reset) {
            _recruitmentPostsLoading.value = true
            _recruitmentPostsLoadingMore.value = false
            _recruitmentPostsError.value = null
            _recruitmentPostsErrorCode.value = null
            _recruitmentPostsAccessDenied.value = false
            _recruitmentPostsFeatureUnavailable.value = false
            _recruitmentPostsNextCursor.value = null
            _recruitmentPostsSnapshotToken.value = null
            _recruitmentPostsHasMore.value = false
        } else {
            _recruitmentPostsLoadingMore.value = true
            _recruitmentPostsError.value = null
            _recruitmentPostsErrorCode.value = null
        }

        recruitmentPostsFetchJob = viewModelScope.launch {
            var retryingSnapshot = false
            try {
                val res = repository.recruitmentPostService.listRecruitmentPosts(
                    pageSize = RecruitmentPostContract.DEFAULT_PAGE_SIZE,
                    cursor = expectedCursor,
                    snapshotToken = expectedSnapshot,
                    industrialParkId = activeParkId,
                    laborTypeKey = activeLaborKey,
                    includeFacets = true
                )
                if (token != recruitmentPostsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                if (!reset) {
                    if (
                        _recruitmentPostsNextCursor.value != expectedCursor ||
                        _recruitmentPostsSnapshotToken.value != expectedSnapshot
                    ) {
                        return@launch
                    }
                    _recruitmentPosts.value = RecruitmentPostContract.mergeUniqueItems(
                        current = _recruitmentPosts.value,
                        incoming = res.items
                    )
                    applyRecruitmentFacets(res = res, reset = false)
                    _recruitmentPostsSnapshotToken.value = expectedSnapshot
                } else {
                    _recruitmentPosts.value = RecruitmentPostContract.mergeUniqueItems(
                        current = emptyList(),
                        incoming = res.items
                    )
                    applyRecruitmentFacets(res = res, reset = true)
                    _recruitmentPostsSnapshotToken.value = res.snapshotToken
                }
                _recruitmentPostsHasMore.value = res.hasMore
                _recruitmentPostsNextCursor.value = res.nextCursor
                _recruitmentPostsError.value = null
                _recruitmentPostsErrorCode.value = null
                _recruitmentPostsAccessDenied.value = false
                _recruitmentPostsFeatureUnavailable.value = false

                var pagesLoadedInBatch = 1
                val safeMaxAutoPages = maxAutoPages.coerceIn(1, 100)
                while (
                    autoLoadAllPages &&
                    pagesLoadedInBatch < safeMaxAutoPages &&
                    _recruitmentPostsHasMore.value &&
                    !_recruitmentPostsNextCursor.value.isNullOrBlank() &&
                    !_recruitmentPostsSnapshotToken.value.isNullOrBlank() &&
                    token == recruitmentPostsFetchToken &&
                    isSessionValid(expectedGen, expectedUserId)
                ) {
                    _recruitmentPostsLoading.value = false
                    _recruitmentPostsLoadingMore.value = true
                    val nextCur = _recruitmentPostsNextCursor.value?.trim() ?: break
                    val snapTok = _recruitmentPostsSnapshotToken.value?.trim() ?: break
                    val nextRes = repository.recruitmentPostService.listRecruitmentPosts(
                        pageSize = RecruitmentPostContract.DEFAULT_PAGE_SIZE,
                        cursor = nextCur,
                        snapshotToken = snapTok,
                        industrialParkId = activeParkId,
                        laborTypeKey = activeLaborKey,
                        includeFacets = true
                    )
                    if (token != recruitmentPostsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                        return@launch
                    }
                    _recruitmentPosts.value = RecruitmentPostContract.mergeUniqueItems(
                        current = _recruitmentPosts.value,
                        incoming = nextRes.items
                    )
                    applyRecruitmentFacets(res = nextRes, reset = false)
                    _recruitmentPostsHasMore.value = nextRes.hasMore
                    _recruitmentPostsNextCursor.value = nextRes.nextCursor
                    pagesLoadedInBatch += 1
                }
            } catch (e: BackendApiException) {
                if (token != recruitmentPostsFetchToken) {
                    return@launch
                }
                val code = e.backendCode?.trim()?.uppercase(Locale.ROOT)
                if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.statusCode == 401 || code == "UNAUTHENTICATED") {
                    resetRecruitmentPostsState()
                    return@launch
                }
                if (!isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                if (
                    e.kind == BackendFailureKind.FORBIDDEN ||
                    e.statusCode == 403 ||
                    code == "ACTOR_NOT_AVAILABLE" ||
                    code == "RECRUITMENT_POST_ACCESS_DENIED"
                ) {
                    val deniedCode = code ?: "RECRUITMENT_POST_ACCESS_DENIED"
                    resetRecruitmentPostsState()
                    _recruitmentPostsAccessDenied.value = true
                    _recruitmentPostsErrorCode.value = deniedCode
                    _recruitmentPostsError.value = RecruitmentPostContract.errorMessageForCode(deniedCode)
                    return@launch
                }
                val isSnapshotOrCursorExpired = code in setOf(
                    "RECRUITMENT_POST_SNAPSHOT_INVALID",
                    "SNAPSHOT_EXPIRED",
                    "INVALID_CURSOR"
                )
                if (isSnapshotOrCursorExpired || (e.statusCode == 400 && (!reset || _recruitmentPosts.value.isNotEmpty()))) {
                    if (!isSnapshotInvalidRetry && isSnapshotOrCursorExpired) {
                        retryingSnapshot = true
                        _recruitmentPostsLoading.value = false
                        _recruitmentPostsLoadingMore.value = false
                        loadRecruitmentPostsInternal(
                            reset = true,
                            actorOverride = actor,
                            isSnapshotInvalidRetry = true,
                            autoLoadAllPages = autoLoadAllPages,
                            maxAutoPages = maxAutoPages
                        )
                        return@launch
                    }
                    _recruitmentPostsErrorCode.value = code ?: "RECRUITMENT_POST_SNAPSHOT_INVALID"
                    _recruitmentPostsError.value =
                        RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
                    return@launch
                }
                if (e.statusCode == 404 || e.kind == BackendFailureKind.NOT_FOUND) {
                    _recruitmentPosts.value = emptyList()
                    _recruitmentPostsHasMore.value = false
                    _recruitmentPostsNextCursor.value = null
                    _recruitmentPostsSnapshotToken.value = null
                    _recruitmentPostsFeatureUnavailable.value = true
                    _recruitmentPostsErrorCode.value = code ?: "NOT_FOUND"
                    _recruitmentPostsError.value = "Tính năng Tin tuyển dụng hiện tạm thời không khả dụng."
                    return@launch
                }
                _recruitmentPostsErrorCode.value = code ?: "RECRUITMENT_POST_UNAVAILABLE"
                _recruitmentPostsError.value = if (
                    (code != null && code.startsWith("RECRUITMENT_POST_")) || e.statusCode == 503
                ) {
                    RecruitmentPostContract.errorMessageForCode(code)
                } else {
                    e.message.ifBlank {
                        RecruitmentPostContract.errorMessageForCode(code)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != recruitmentPostsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                _recruitmentPostsErrorCode.value = "RECRUITMENT_POST_UNAVAILABLE"
                _recruitmentPostsError.value =
                    RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                if (!retryingSnapshot && token == recruitmentPostsFetchToken && isSessionValid(expectedGen, expectedUserId)) {
                    _recruitmentPostsLoading.value = false
                    _recruitmentPostsLoadingMore.value = false
                }
            }
        }
    }

    fun openRecruitmentPostDetail(
        briefId: String,
        actorOverride: AppActor? = null
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        val cleanBriefId = briefId.trim()
        if (cleanBriefId.isEmpty()) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        val token = ++recruitmentPostDetailFetchToken
        recruitmentPostDetailFetchJob?.cancel()

        _recruitmentPostDetailBriefId.value = cleanBriefId
        _selectedRecruitmentPostDetail.value = null
        _recruitmentPostDetailError.value = null
        _recruitmentPostDetailLoading.value = true

        recruitmentPostDetailFetchJob = viewModelScope.launch {
            try {
                val item = repository.recruitmentPostService.getRecruitmentPostDetail(cleanBriefId)
                if (
                    token != recruitmentPostDetailFetchToken ||
                    _recruitmentPostDetailBriefId.value != cleanBriefId ||
                    !isSessionValid(expectedGen, expectedUserId)
                ) {
                    return@launch
                }
                _selectedRecruitmentPostDetail.value = item
                _recruitmentPostDetailError.value = null
                val currentMine = _myRecruitmentPosts.value
                if (currentMine.any { it.briefId == item.briefId }) {
                    _myRecruitmentPosts.value = currentMine.map { existing ->
                        if (existing.briefId == item.briefId) item else existing
                    }
                }
                val currentList = _recruitmentPosts.value
                if (item.status == "WITHDRAWN") {
                    _recruitmentPosts.value = currentList.filterNot { it.briefId == item.briefId }
                } else if (currentList.any { it.briefId == item.briefId }) {
                    _recruitmentPosts.value = currentList.map { existing ->
                        if (existing.briefId == item.briefId) item else existing
                    }
                }
            } catch (e: BackendApiException) {
                if (token != recruitmentPostDetailFetchToken) {
                    return@launch
                }
                val code = e.backendCode?.trim()?.uppercase(Locale.ROOT)
                if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.statusCode == 401 || code == "UNAUTHENTICATED") {
                    resetRecruitmentPostsState()
                    return@launch
                }
                if (
                    _recruitmentPostDetailBriefId.value != cleanBriefId ||
                    !isSessionValid(expectedGen, expectedUserId)
                ) {
                    return@launch
                }
                if (
                    e.kind == BackendFailureKind.FORBIDDEN ||
                    e.statusCode == 403 ||
                    code == "ACTOR_NOT_AVAILABLE" ||
                    code == "RECRUITMENT_POST_ACCESS_DENIED"
                ) {
                    val deniedCode = code ?: "RECRUITMENT_POST_ACCESS_DENIED"
                    resetRecruitmentPostsState()
                    _recruitmentPostsAccessDenied.value = true
                    _recruitmentPostsErrorCode.value = deniedCode
                    _recruitmentPostsError.value = RecruitmentPostContract.errorMessageForCode(deniedCode)
                    return@launch
                }
                if (
                    e.statusCode == 404 ||
                    e.kind == BackendFailureKind.NOT_FOUND ||
                    code == "RECRUITMENT_POST_NOT_FOUND"
                ) {
                    closeRecruitmentPostDetail()
                    _recruitmentPosts.value = _recruitmentPosts.value.filterNot { it.briefId == cleanBriefId }
                    showBanner("Tin tuyển dụng không còn hiệu lực.", isError = true)
                    return@launch
                }
                _recruitmentPostDetailError.value = if (
                    (code != null && code.startsWith("RECRUITMENT_POST_")) || e.statusCode == 503
                ) {
                    RecruitmentPostContract.errorMessageForCode(code)
                } else {
                    e.message.ifBlank {
                        RecruitmentPostContract.errorMessageForCode(code)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (
                    token != recruitmentPostDetailFetchToken ||
                    _recruitmentPostDetailBriefId.value != cleanBriefId ||
                    !isSessionValid(expectedGen, expectedUserId)
                ) {
                    return@launch
                }
                _recruitmentPostDetailError.value =
                    RecruitmentPostContract.errorMessageForCode("RECRUITMENT_POST_UNAVAILABLE")
            } finally {
                if (
                    token == recruitmentPostDetailFetchToken &&
                    _recruitmentPostDetailBriefId.value == cleanBriefId &&
                    isSessionValid(expectedGen, expectedUserId)
                ) {
                    _recruitmentPostDetailLoading.value = false
                }
            }
        }
    }

    fun closeRecruitmentPostDetail() {
        ++recruitmentPostDetailFetchToken
        recruitmentPostDetailFetchJob?.cancel()
        recruitmentPostDetailFetchJob = null
        _recruitmentPostDetailLoading.value = false
        _recruitmentPostDetailError.value = null
        _selectedRecruitmentPostDetail.value = null
        _recruitmentPostDetailBriefId.value = null
    }

    // =========================================================================
    // HRPartner Bulletins (Remote API: list, detail, read, read-all, attachments)
    // =========================================================================

    fun resetBulletinsState() {
        ++bulletinsFetchToken
        bulletinsFetchJob?.cancel()
        bulletinsFetchJob = null
        ++bulletinDetailFetchToken
        bulletinDetailFetchJob?.cancel()
        bulletinDetailFetchJob = null
        _bulletins.value = emptyList()
        _bulletinUnreadCount.value = 0
        _bulletinsLoading.value = false
        _bulletinsLoadingMore.value = false
        _bulletinsError.value = null
        _bulletinHasMore.value = false
        _bulletinNextCursor.value = null
        _selectedBulletinCategory.value = HrpBulletinCategory.ALL
        _selectedBulletinDetail.value = null
        _bulletinDetailLoading.value = false
        _bulletinDetailError.value = null
        _bulletinMarkingAllRead.value = false
        HrpBulletinManager.syncLauncherAppBadge(getApplication(), 0)
    }

    fun clearSelectedBulletinDetail() {
        ++bulletinDetailFetchToken
        bulletinDetailFetchJob?.cancel()
        bulletinDetailFetchJob = null
        _bulletinDetailLoading.value = false
        _bulletinDetailError.value = null
        _selectedBulletinDetail.value = null
    }

    fun loadBulletins(
        category: HrpBulletinCategory = _selectedBulletinCategory.value,
        reset: Boolean = true,
        actorOverride: AppActor? = null,
        notifyNewIfAll: Boolean = false
    ) {
        if (!BULLETIN_REMOTE_API_ENABLED) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        val cursorToUse = if (reset) {
            null
        } else {
            val nextCur = _bulletinNextCursor.value?.trim().orEmpty()
            if (!_bulletinHasMore.value || nextCur.isEmpty()) return
            if (_bulletinsLoadingMore.value || _bulletinsLoading.value) return
            nextCur
        }

        val token = ++bulletinsFetchToken
        bulletinsFetchJob?.cancel()

        _selectedBulletinCategory.value = category
        if (reset) {
            _bulletinsLoading.value = true
            _bulletinsLoadingMore.value = false
            if (!notifyNewIfAll) {
                _bulletinsError.value = null
            }
        } else {
            _bulletinsLoadingMore.value = true
        }

        bulletinsFetchJob = viewModelScope.launch {
            try {
                val res = repository.hrpBulletinService.fetchBulletins(
                    category = category,
                    pageSize = HrpBulletinContract.DEFAULT_PAGE_SIZE,
                    cursor = cursorToUse,
                    clearSessionOn401 = false
                )
                if (token != bulletinsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                val mergedItems = if (reset) {
                    res.items
                } else {
                    val byId = LinkedHashMap<String, HrpBulletinItem>()
                    _bulletins.value.forEach { byId[it.bulletinId] = it }
                    res.items.forEach { byId[it.bulletinId] = it }
                    HrpBulletinContract.sortBulletins(byId.values.toList())
                }
                _bulletins.value = mergedItems
                _bulletinUnreadCount.value = res.unreadCount
                _bulletinHasMore.value = res.hasMore
                _bulletinNextCursor.value = res.nextCursor
                _bulletinsError.value = null

                if (reset && category == HrpBulletinCategory.ALL && res.items.isNotEmpty()) {
                    HrpBulletinManager.getInstance(getApplication()).notifyNewBulletinsIfNeeded(
                        appUserId = expectedUserId,
                        seedItems = res.items,
                        totalUnreadCount = res.unreadCount
                    )
                }
                if (category == HrpBulletinCategory.ALL || res.unreadCount <= 0) {
                    HrpBulletinManager.syncLauncherAppBadge(getApplication(), res.unreadCount)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != bulletinsFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                if (!notifyNewIfAll) {
                    _bulletinsError.value = (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể tải danh sách bản tin."
                }
            } finally {
                if (token == bulletinsFetchToken && isSessionValid(expectedGen, expectedUserId)) {
                    _bulletinsLoading.value = false
                    _bulletinsLoadingMore.value = false
                }
            }
        }
    }

    fun loadMoreBulletins(actorOverride: AppActor? = null) {
        loadBulletins(
            category = _selectedBulletinCategory.value,
            reset = false,
            actorOverride = actorOverride,
            notifyNewIfAll = false
        )
    }

    fun openBulletinDetail(
        bulletinId: String,
        actorOverride: AppActor? = null
    ) {
        val cleanId = bulletinId.trim()
        if (cleanId.isEmpty() || !BULLETIN_REMOTE_API_ENABLED) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId
        val token = ++bulletinDetailFetchToken
        bulletinDetailFetchJob?.cancel()

        val existing = _bulletins.value.firstOrNull { it.bulletinId == cleanId }
        val triggeredReadEarly = existing != null && !existing.isRead
        if (existing != null) {
            _selectedBulletinDetail.value = existing
        }
        _bulletinDetailError.value = null
        _bulletinDetailLoading.value = true

        if (triggeredReadEarly) {
            markBulletinRead(cleanId, actorOverride = actor)
        }

        bulletinDetailFetchJob = viewModelScope.launch {
            try {
                val detail = repository.hrpBulletinService.fetchBulletinDetail(
                    bulletinId = cleanId,
                    clearSessionOn401 = false
                )
                if (token != bulletinDetailFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                if (detail != null) {
                    val alreadyUnread = !detail.isRead && !triggeredReadEarly
                    val resolvedDetail = detail.copy(isRead = true)
                    _selectedBulletinDetail.value = resolvedDetail
                    _bulletins.value = _bulletins.value.map { cur ->
                        if (cur.bulletinId == cleanId) resolvedDetail else cur
                    }
                    if (alreadyUnread) {
                        markBulletinRead(cleanId, actorOverride = actor)
                    }
                } else if (existing == null) {
                    _bulletinDetailError.value = "Không tìm thấy nội dung bản tin này."
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (token != bulletinDetailFetchToken || !isSessionValid(expectedGen, expectedUserId)) {
                    return@launch
                }
                if (_selectedBulletinDetail.value == null) {
                    _bulletinDetailError.value = (e as? BackendApiException)?.message
                        ?: e.message
                        ?: "Không thể tải chi tiết bản tin."
                }
            } finally {
                if (token == bulletinDetailFetchToken && isSessionValid(expectedGen, expectedUserId)) {
                    _bulletinDetailLoading.value = false
                }
            }
        }
    }

    fun markBulletinRead(
        bulletinId: String,
        actorOverride: AppActor? = null
    ) {
        val cleanId = bulletinId.trim()
        if (cleanId.isEmpty()) return
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId

        val wasUnread = _bulletins.value.firstOrNull { it.bulletinId == cleanId }?.isRead == false ||
            _selectedBulletinDetail.value?.let { it.bulletinId == cleanId && !it.isRead } == true
        if (wasUnread) {
            _bulletins.value = _bulletins.value.map { item ->
                if (item.bulletinId == cleanId) item.copy(isRead = true) else item
            }
            _selectedBulletinDetail.value?.let { detail ->
                if (detail.bulletinId == cleanId) {
                    _selectedBulletinDetail.value = detail.copy(isRead = true)
                }
            }
            _bulletinUnreadCount.value = (_bulletinUnreadCount.value - 1).coerceAtLeast(0)
            HrpBulletinManager.syncLauncherAppBadge(getApplication(), _bulletinUnreadCount.value)
        }
        HrpBulletinManager.getInstance(getApplication()).markBulletinRead(expectedUserId, cleanId)

        if (!BULLETIN_REMOTE_API_ENABLED) return
        viewModelScope.launch {
            runCatching {
                val (ok, serverUnread) = repository.hrpBulletinService.markBulletinRead(
                    bulletinId = cleanId,
                    clearSessionOn401 = false
                )
                if (ok && serverUnread != null && isSessionValid(expectedGen, expectedUserId)) {
                    _bulletinUnreadCount.value = serverUnread
                    HrpBulletinManager.syncLauncherAppBadge(getApplication(), serverUnread)
                }
            }.onFailure { it.rethrowIfCancelled() }
        }
    }

    fun markAllBulletinsRead(actorOverride: AppActor? = null) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (_bulletinMarkingAllRead.value) return
        val expectedGen = bindActorGeneration(actor)
        val expectedUserId = actor.appUserId

        val currentIds = _bulletins.value.map { it.bulletinId }
        _bulletins.value = _bulletins.value.map { it.copy(isRead = true) }
        _selectedBulletinDetail.value = _selectedBulletinDetail.value?.copy(isRead = true)
        _bulletinUnreadCount.value = 0
        HrpBulletinManager.getInstance(getApplication()).markAllBulletinsRead(expectedUserId, currentIds)
        HrpBulletinManager.syncLauncherAppBadge(getApplication(), 0)

        if (!BULLETIN_REMOTE_API_ENABLED) return
        _bulletinMarkingAllRead.value = true
        viewModelScope.launch {
            try {
                val (ok, serverUnread) = repository.hrpBulletinService.markAllBulletinsRead(
                    clearSessionOn401 = false
                )
                if (ok && serverUnread != null && isSessionValid(expectedGen, expectedUserId)) {
                    _bulletinUnreadCount.value = serverUnread
                    HrpBulletinManager.syncLauncherAppBadge(getApplication(), serverUnread)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (isSessionValid(expectedGen, expectedUserId)) {
                    _bulletinMarkingAllRead.value = false
                }
            }
        }
    }

    suspend fun ensureBulletinAttachmentFile(attachment: HrpBulletinAttachment): File =
        repository.hrpBulletinService.ensureAttachmentLocalFile(getApplication(), attachment)

    // =========================================================================
    // Universal BI Home (PR #98), Card 0 Profile & Native CRM V1 (Batch 1)
    // =========================================================================

    private fun cancelHomeAndCrmJobs() {
        ++homeSummaryToken
        homeSummaryJob?.cancel()
        homeSummaryJob = null
        hrpProfileJob?.cancel()
        hrpProfileJob = null
        crmAccessJob?.cancel()
        crmAccessJob = null
        pushDeviceSyncJob?.cancel()
        pushDeviceSyncJob = null
        ++crmNotificationsToken
        crmNotificationsJob?.cancel()
        crmNotificationsJob = null
        ++crmLeadsToken
        crmLeadsJob?.cancel()
        crmLeadsJob = null
        crmLeadDetailJob?.cancel()
        crmLeadDetailJob = null
        crmPhoneCheckJob?.cancel()
        crmPhoneCheckJob = null
    }

    private fun resetHomeAndCrmState(resetHostFlags: Boolean) {
        cancelHomeAndCrmJobs()
        if (resetHostFlags) {
            homeSummaryUnavailableForHost = null
            _homeSummaryUnavailable.value = false
            crmUnavailableForHost = null
            _crmUnavailable.value = false
            crmNotificationsUnavailableForHost = null
            _crmNotificationsSupported.value = true
        }
        _homeSummary.value = null
        _homeSummaryLoading.value = false
        _homeSummaryErrorCode.value = null
        _homeSummaryErrorMessage.value = null
        _homeOverviewMode.value = "home"
        _quickLaunchState.value = QuickLaunchStoredState()
        _hrpProfileSheetOpen.value = false
        _hrpProfileDetail.value = null
        _hrpProfileLoading.value = false
        _hrpProfileStartInEditMode.value = false
        _hrpProfileSaving.value = false
        _hrpProfileSaveError.value = null
        _hrpProfileSaveSuccess.value = null
        pendingHrpProfilePatchIdemKey = null
        _crmAccess.value = null
        _crmAccessError.value = null
        _crmNotifications.value = emptyList()
        _crmNotificationUnreadCount.value = 0
        myAssetsFetchJob?.cancel()
        assetNotificationsJob?.cancel()
        _myAssetsSheetOpen.value = false
        _myAssetsActiveTab.value = "ACTIVE"
        _myAssetHoldings.value = null
        _myAssetsLoading.value = false
        _myAssetsError.value = null
        _myAssetsAcknowledgingHoldingId.value = null
        _assetNotifications.value = emptyList()
        _assetNotificationUnreadCount.value = 0
        _crmActiveHubTab.value = "leads"
        _crmCatalogs.value = CrmCatalogs()
        _crmLeadsFilter.value = CrmLeadsFilterState()
        _crmLeadsPage.value = null
        _crmLeadsLoading.value = false
        _crmLeadsError.value = null
        _crmSavedPresets.value = emptyList()
        _crmSelectedLeadDetail.value = null
        _crmLeadDetailLoading.value = false
        _crmMutationBusy.value = false
        _crmPhoneCheckResult.value = null
        _crmPhoneCheckLoading.value = false
        _crmDisputeLookupResults.value = emptyList()
        _crmDisputesPage.value = null
        _crmDisputesLoading.value = false
        _crmDisputesSheetOpen.value = false
        _crmPendingHandoffs.value = null
        _crmPendingHandoffsLoading.value = false
        _crmHandoffsSheetOpen.value = false
        _temporaryLoanDecisionTarget.value = null
        _temporaryLoanDecisionBusy.value = false
        _standaloneWorkerProfileDetail.value = null
        pendingCrmDialSession = null
        _activeCrmQuickLogTarget.value = null
        stickyCrmIdempotencyKeys.clear()
        assetAcknowledgeIdempotencyKeys.clear()
        stopCrmInboxListForegroundPolling()
        stopCrmInboxThreadForegroundPolling()
        crmInboxListJob?.cancel()
        crmInboxThreadJob?.cancel()
        crmInboxEmbeddedThreadJob?.cancel()
        crmInboxBucketInitializedForRole = null
        _crmInboxFilter.value = CrmInboxConversationsFilter()
        _crmInboxPage.value = null
        _crmInboxLoading.value = false
        _crmInboxError.value = null
        _crmInboxActiveConversationId.value = null
        _crmInboxActiveThread.value = null
        _crmInboxThreadLoading.value = false
        _crmInboxThreadError.value = null
        _crmInboxSendingMessage.value = false
        _crmInboxWindowExpiredAlert.value = null
        _crmInboxProtectedReassignBanner.value = null
        _crmInboxQuickReplies.value = emptyList()
        _crmInboxQuickRepliesLoading.value = false
        _crmLeadEmbeddedThread.value = null
        _crmLeadEmbeddedThreadLoading.value = false
        crmInboxReadLoadedScopeKey = null
        lastResolvedInboxHostUrl = null
        crmInboxServerReadSyncedMs.clear()
        _crmInboxReadWatermarks.value = emptyMap()
    }

    internal fun resolveStickyCrmIdempotencyKey(
        intentSlot: String,
        payloadFingerprint: String,
        prefix: String = "crm"
    ): String {
        val existing = stickyCrmIdempotencyKeys[intentSlot]
        if (existing != null && existing.first == payloadFingerprint) {
            return existing.second
        }
        val minted = CrmContract.newIdempotencyKey(prefix)
        stickyCrmIdempotencyKeys[intentSlot] = payloadFingerprint to minted
        return minted
    }

    private fun clearStickyCrmIdempotencyKey(intentSlot: String) {
        stickyCrmIdempotencyKeys.remove(intentSlot)
    }

    fun loadHomeSummary(
        fresh: Boolean = false,
        actorOverride: AppActor? = null
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++homeSummaryToken
        homeSummaryJob?.cancel()
        homeSummaryJob = viewModelScope.launch {
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
            if (fresh && homeSummaryUnavailableForHost == currentHost) {
                homeSummaryUnavailableForHost = null
                _homeSummaryUnavailable.value = false
            }
            if (homeSummaryUnavailableForHost == currentHost) {
                if (actor.canAccessDashboard()) {
                    refreshDashboardData(actor, forceRefresh = fresh)
                }
                return@launch
            }
            _homeSummaryLoading.value = true
            _homeSummaryErrorCode.value = null
            _homeSummaryErrorMessage.value = null
            try {
                val storedQl = repository.loadQuickLaunchState(expectedActorId)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _quickLaunchState.value = storedQl
                    syncCrmInboxReadWatermarksScope(currentHost, expectedActorId)
                }
                val summary = repository.homeAndProfileService.fetchHomeSummary(
                    fresh = fresh,
                    clearSessionOn401 = false
                )
                if (homeSummaryToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                if (summary == null) {
                    // Legacy test catch-all stub `{"ok":true,"data":{}}` / `[]` -> fall back silently to Deep Reporting
                    homeSummaryUnavailableForHost = currentHost
                    _homeSummaryUnavailable.value = true
                    _homeSummary.value = null
                    if (actor.canAccessDashboard()) {
                        refreshDashboardData(actor, forceRefresh = fresh)
                    }
                } else {
                    homeSummaryUnavailableForHost = null
                    _homeSummaryUnavailable.value = false
                    _homeSummary.value = summary
                    if (!summary.capabilities.hasRecruitmentReportingScope && _homeOverviewMode.value == "reporting") {
                        _homeOverviewMode.value = "home"
                    }
                    if (summary.actor.displayName.isNotBlank() &&
                        !ActorContractParser.looksLikeLoginHandle(summary.actor.displayName, actor.displayIdentifier)
                    ) {
                        repository.updateResolvedActorDisplayName(expectedActorId, summary.actor.displayName)
                    }
                }
            } catch (e: BackendApiException) {
                if (homeSummaryToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.isEndpointUnavailable404()) {
                    homeSummaryUnavailableForHost = currentHost
                    _homeSummaryUnavailable.value = true
                    _homeSummary.value = null
                    _homeSummaryErrorCode.value = null
                    _homeSummaryErrorMessage.value = null
                    if (actor.canAccessDashboard()) {
                        refreshDashboardData(actor, forceRefresh = fresh)
                    }
                } else {
                    _homeSummaryErrorCode.value = e.backendCode ?: "HOME_UNAVAILABLE"
                    _homeSummaryErrorMessage.value = e.message
                    if (fresh) {
                        showBanner(e.message, isError = true)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (homeSummaryToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _homeSummaryErrorCode.value = "HOME_UNAVAILABLE"
                    _homeSummaryErrorMessage.value = "Dữ liệu tổng hợp tạm thời gián đoạn. Vui lòng thử lại sau ít giây."
                }
            } finally {
                if (homeSummaryToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _homeSummaryLoading.value = false
                }
            }
        }
    }

    fun setHomeOverviewMode(mode: String) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val normalized = if (mode == "reporting") "reporting" else "home"
        if (normalized == "reporting") {
            val canViewReporting = _homeSummary.value?.capabilities?.hasRecruitmentReportingScope == true
            if (!canViewReporting) return
            _homeOverviewMode.value = "reporting"
            if (_generalOverview.value == null && !_generalOverviewLoading.value) {
                refreshDashboardData(actor)
            }
        } else {
            _homeOverviewMode.value = "home"
        }
    }

    fun selectAttendanceSubTab(tab: AttendanceAreaTab) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        navigateTo(MainDestination.ATTENDANCE)
        _activeAttendanceTab.value = tab
        ensureAttendanceInitialLoaded(actor = actor, forceTimeAnchor = false)
    }

    fun recordQuickLaunchShortcutVisit(entryId: String, nowMs: Long = System.currentTimeMillis()) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val current = _quickLaunchState.value
        val updatedUsage = HomeContract.recordQuickLaunchVisit(current.usageMap, entryId, nowMs)
        if (updatedUsage == current.usageMap) return
        val nextState = current.copy(usageMap = updatedUsage)
        _quickLaunchState.value = nextState
        val userId = actor.appUserId
        viewModelScope.launch {
            repository.saveQuickLaunchState(userId, nextState)
        }
    }

    fun toggleQuickLaunchShortcutPin(entryId: String) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val caps = _homeSummary.value?.capabilities ?: return
        val isCrmAvailable = !_crmUnavailable.value && (_crmAccess.value?.canAccess != false)
        val allowedIds = HomeContract.filterZeroLeakEntries(caps, isCrmAvailable).map { it.entryId }.toSet()
        val current = _quickLaunchState.value
        val nextPins = HomeContract.toggleQuickLaunchPin(current.pinnedIds, entryId, allowedIds)
        val nextState = current.copy(pinnedIds = nextPins)
        _quickLaunchState.value = nextState
        val userId = actor.appUserId
        viewModelScope.launch {
            repository.saveQuickLaunchState(userId, nextState)
        }
    }

    fun openMyHrpProfileSheet(startInEditMode: Boolean = false) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        _hrpProfileStartInEditMode.value = startInEditMode
        _hrpProfileSaveError.value = null
        _hrpProfileSaveSuccess.value = null
        pendingHrpProfilePatchIdemKey = null
        _hrpProfileSheetOpen.value = true
        _hrpProfileLoading.value = true
        hrpProfileJob?.cancel()
        hrpProfileJob = viewModelScope.launch {
            try {
                val detail = repository.homeAndProfileService.fetchMyHrpProfile(clearSessionOn401 = false)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _hrpProfileDetail.value = detail
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                // Graceful fallback to summary.profile_banner inside the profile sheet
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _hrpProfileLoading.value = false
                }
            }
        }
    }

    fun closeMyHrpProfileSheet() {
        hrpProfileJob?.cancel()
        hrpProfileJob = null
        _hrpProfileLoading.value = false
        _hrpProfileSaving.value = false
        _hrpProfileSaveError.value = null
        _hrpProfileSaveSuccess.value = null
        _hrpProfileStartInEditMode.value = false
        pendingHrpProfilePatchIdemKey = null
        _hrpProfileSheetOpen.value = false
    }

    fun clearMyHrpProfileFeedback() {
        _hrpProfileSaveError.value = null
        _hrpProfileSaveSuccess.value = null
        pendingHrpProfilePatchIdemKey = null
    }

    fun saveMyHrpProfileFields(
        phoneInput: String,
        contactEmailInput: String,
        addressInput: String,
        jobTitleInput: String,
        onSaved: (() -> Unit)? = null
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner || _hrpProfileSaving.value) return
        val detail = _hrpProfileDetail.value
        val person = detail?.person
        if (detail == null || !detail.canEditFields || person == null || person.personId.isBlank()) {
            _hrpProfileSaveError.value = "Tài khoản hiện đang ở chế độ chỉ đọc — liên hệ Quản trị viên để cập nhật."
            return
        }
        val validated = HomeContract.validateProfileSelfEdit(
            phoneInput = phoneInput,
            contactEmailInput = contactEmailInput,
            addressInput = addressInput,
            jobTitleInput = jobTitleInput
        )
        if (validated is HrpProfileSelfEditValidation.Invalid) {
            _hrpProfileSaveError.value = validated.message
            return
        }
        val normalized = (validated as HrpProfileSelfEditValidation.Valid).normalized
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val idemKey = pendingHrpProfilePatchIdemKey ?: java.util.UUID.randomUUID().toString()
        pendingHrpProfilePatchIdemKey = idemKey

        _hrpProfileSaving.value = true
        _hrpProfileSaveError.value = null
        _hrpProfileSaveSuccess.value = null

        viewModelScope.launch {
            try {
                val result = repository.homeAndProfileService.patchMyHrpProfileFields(
                    personId = person.personId,
                    expectedVersion = person.version,
                    normalized = normalized,
                    idempotencyKey = idemKey,
                    clearSessionOn401 = false
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                pendingHrpProfilePatchIdemKey = null
                _hrpProfileStartInEditMode.value = false
                val updatedMissing = person.missingFields.filterNot { field ->
                    (field == "phone" && !result.phone.isNullOrBlank()) ||
                        (field == "contact_email" && !result.contactEmail.isNullOrBlank()) ||
                        (field == "address" && !result.address.isNullOrBlank()) ||
                        (field == "job_title" && !result.jobTitle.isNullOrBlank())
                }
                val updatedPerson = person.copy(
                    phone = result.phone,
                    contactEmail = result.contactEmail,
                    address = result.address,
                    jobTitle = result.jobTitle,
                    version = result.version,
                    missingFields = updatedMissing
                )
                _hrpProfileDetail.value = detail.copy(person = updatedPerson)
                _homeSummary.value?.let { currentHome ->
                    val currentBanner = currentHome.profileBanner
                    if (currentBanner != null) {
                        val nextBannerMissing = currentBanner.missingFields.filterNot { field ->
                            (field == "phone" && !result.phone.isNullOrBlank()) ||
                                (field == "contact_email" && !result.contactEmail.isNullOrBlank()) ||
                                (field == "address" && !result.address.isNullOrBlank()) ||
                                (field == "job_title" && !result.jobTitle.isNullOrBlank())
                        }
                        _homeSummary.value = currentHome.copy(
                            profileBanner = currentBanner.copy(
                                jobTitle = result.jobTitle,
                                missingFields = nextBannerMissing,
                                missingCount = nextBannerMissing.size,
                                isComplete = nextBannerMissing.isEmpty()
                            )
                        )
                    }
                }
                _hrpProfileSaveSuccess.value = "Đã cập nhật thông tin liên hệ và Bio."
                onSaved?.invoke()
                // Background refresh to sync server-computed missing_fields & summary
                loadHomeSummary(fresh = true, actorOverride = actor)
                runCatching {
                    repository.homeAndProfileService.fetchMyHrpProfile(clearSessionOn401 = false)
                }.getOrNull()?.let { refreshed ->
                    if (isSessionValid(expectedGen, expectedActorId)) {
                        _hrpProfileDetail.value = refreshed
                    }
                }
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.statusCode == 409 && e.backendCode == "VERSION_CONFLICT") {
                    pendingHrpProfilePatchIdemKey = null
                    _hrpProfileSaveError.value =
                        "Hồ sơ vừa được cập nhật ở nơi khác. Đã tải lại phiên bản mới nhất, vui lòng kiểm tra và lưu lại."
                    runCatching {
                        repository.homeAndProfileService.fetchMyHrpProfile(clearSessionOn401 = false)
                    }.getOrNull()?.let { refreshed ->
                        if (isSessionValid(expectedGen, expectedActorId)) {
                            _hrpProfileDetail.value = refreshed
                        }
                    }
                } else {
                    if ((e.statusCode ?: 500) < 500) {
                        pendingHrpProfilePatchIdemKey = null
                    }
                    _hrpProfileSaveError.value = when (e.backendCode) {
                        "HRP_PROFILE_VALIDATION_ERROR" -> "Thông tin nhập chưa hợp lệ. Vui lòng kiểm tra lại SĐT, Email, Địa chỉ hoặc Bio."
                        "FORBIDDEN", "ACTOR_NOT_AVAILABLE" -> "Bạn không có quyền chỉnh sửa hồ sơ này."
                        "UNAUTHENTICATED" -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                        else -> e.message ?: "Không thể lưu hồ sơ lúc này. Vui lòng thử lại."
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _hrpProfileSaveError.value = "Mất kết nối máy chủ khi lưu thay đổi. Bạn có thể bấm Lưu lại để thử tiếp."
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _hrpProfileSaving.value = false
                }
            }
        }
    }

    fun markHomeBulletinReadAndRefresh(bulletinId: String) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        markBulletinRead(bulletinId = bulletinId, actorOverride = actor)
        loadHomeSummary(fresh = true, actorOverride = actor)
    }

    fun markAllHomeBulletinsReadAndRefresh() {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        markAllBulletinsRead(actorOverride = actor)
        loadHomeSummary(fresh = true, actorOverride = actor)
    }

    // -------------------------------------------------------------------------
    // CRM Access, Unified Bell & CRM Hub (`Hồ sơ` Tab + 360° Sheet)
    // -------------------------------------------------------------------------

    fun loadCrmAccess(actorOverride: AppActor? = null, force: Boolean = false) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        if (!force && crmAccessJob?.isActive == true && lastBoundActorId.equals(actor.appUserId, ignoreCase = true)) {
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        crmAccessJob?.cancel()
        _crmAccessError.value = null
        crmAccessJob = viewModelScope.launch {
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
            if (force && crmUnavailableForHost == currentHost) {
                crmUnavailableForHost = null
                _crmUnavailable.value = false
            }
            if (crmUnavailableForHost == currentHost) {
                _crmAccess.value = null
                return@launch
            }
            try {
                val access = repository.crmService.fetchAccess(clearSessionOn401 = false)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                crmUnavailableForHost = null
                _crmUnavailable.value = false
                _crmAccessError.value = null
                _crmAccess.value = access
                if (access.isPureBodViewer) {
                    _crmActiveHubTab.value = "management"
                    _crmNotifications.value = emptyList()
                    _crmNotificationUnreadCount.value = 0
                }
                syncPushDeviceRegistrationForSession(actor = actor, access = access, expectedGen = expectedGen)
            } catch (e: BackendApiException) {
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.isEndpointUnavailable404()) {
                    crmUnavailableForHost = currentHost
                    _crmUnavailable.value = true
                    _crmAccessError.value = null
                    _crmAccess.value = null
                    syncPushDeviceRegistrationForSession(actor = actor, access = null, expectedGen = expectedGen)
                } else if (e.statusCode == 403) {
                    val deniedAccess = CrmAccess(canAccess = false)
                    _crmAccessError.value = null
                    _crmAccess.value = deniedAccess
                    syncPushDeviceRegistrationForSession(actor = actor, access = deniedAccess, expectedGen = expectedGen)
                } else {
                    _crmAccessError.value = e.message.ifBlank { "Không thể kiểm tra quyền CRM. Vui lòng thử lại." }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmAccessError.value = "Mất kết nối máy chủ khi tải quyền CRM. Vui lòng thử lại."
                }
            }
        }
    }

    private fun syncPushDeviceRegistrationForSession(
        actor: AppActor,
        access: CrmAccess?,
        expectedGen: Long
    ) {
        if (actor.isPartner) return
        val expectedActorId = actor.appUserId
        pushDeviceSyncJob?.cancel()
        pushDeviceSyncJob = viewModelScope.launch {
            if (!isSessionValid(expectedGen, expectedActorId)) return@launch
            runCatching {
                repository.pushDeviceSyncManager.syncDeviceRegistration(
                    actor = actor,
                    crmAccess = access
                )
            }.onFailure { err ->
                err.rethrowIfCancelled()
            }
        }
    }

    /**
     * Verified contract §1.6: Poll `GET /api/crm/notifications` for ALL `!actor.isPartner` internal actors
     * (including non-CRM Project Managers whose `crmAccess.canAccess == false`!), skipping ONLY when
     * `crmUnavailableForHost == currentHost` or `crmNotificationsUnavailableForHost == currentHost`.
     */
    fun loadCrmNotifications(actorOverride: AppActor? = null, force: Boolean = false) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++crmNotificationsToken
        crmNotificationsJob?.cancel()
        crmNotificationsJob = viewModelScope.launch {
            val currentHost = runCatching { repository.resolveEffectiveServerUrl() }.getOrDefault("")
            if (force) {
                if (crmNotificationsUnavailableForHost == currentHost) {
                    crmNotificationsUnavailableForHost = null
                    _crmNotificationsSupported.value = true
                }
            }
            if (crmUnavailableForHost == currentHost || crmNotificationsUnavailableForHost == currentHost) {
                _crmNotifications.value = emptyList()
                _crmNotificationUnreadCount.value = 0
                return@launch
            }
            val isPureBod = _crmAccess.value?.isPureBodViewer == true
            if (isPureBod) {
                _crmNotifications.value = emptyList()
                _crmNotificationUnreadCount.value = 0
                return@launch
            }
            try {
                val page = repository.crmService.fetchNotifications(
                    limit = 25,
                    stripPiiForBod = _crmAccess.value?.isPureBodViewer == true,
                    clearSessionOn401 = false
                )
                if (crmNotificationsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmNotificationsSupported.value = true
                    _crmNotifications.value = page.items
                    _crmNotificationUnreadCount.value = page.unreadCount
                }
            } catch (e: BackendApiException) {
                if (crmNotificationsToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                if (e.isEndpointUnavailable404() || e.statusCode == 403) {
                    crmNotificationsUnavailableForHost = currentHost
                    _crmNotificationsSupported.value = false
                    _crmNotifications.value = emptyList()
                    _crmNotificationUnreadCount.value = 0
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            }
        }
    }

    fun markCrmNotificationRead(notificationId: String) {
        val cleanId = notificationId.trim()
        if (cleanId.isEmpty()) return
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                val serverUnread = repository.crmService.markNotificationsRead(
                    notificationIds = listOf(cleanId),
                    markAll = false
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val nowIso = DirectEntryContract.todayIsoInHcm()
                _crmNotifications.value = _crmNotifications.value.map { item ->
                    if (item.notificationId == cleanId) item.copy(isRead = true, readAt = item.readAt ?: nowIso) else item
                }
                _crmNotificationUnreadCount.value = serverUnread.coerceAtLeast(0)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            }
        }
    }

    fun markAllCrmNotificationsRead() {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                repository.crmService.markNotificationsRead(markAll = true)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val nowIso = DirectEntryContract.todayIsoInHcm()
                _crmNotifications.value = _crmNotifications.value.map {
                    it.copy(isRead = true, readAt = it.readAt ?: nowIso)
                }
                _crmNotificationUnreadCount.value = 0
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể đánh dấu đã đọc thông báo CRM.",
                    isError = true
                )
            }
        }
    }

    fun markAllUnifiedNotificationsRead() {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        if (_transferNotificationUnreadCount.value > 0) {
            markAllTransferNotificationsRead()
        }
        if (_crmNotificationUnreadCount.value > 0) {
            markAllCrmNotificationsRead()
        }
        if (_assetNotificationUnreadCount.value > 0) {
            markAllAssetNotificationsRead()
        }
    }

    // -------------------------------------------------------------------------
    // Asset Handover ("Tài sản của tôi") & Asset Notifications (Migration #386)
    // -------------------------------------------------------------------------

    fun openMyAssetsSheet(initialTab: String = "ACTIVE") {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val normalizedTab = initialTab.trim().uppercase(Locale.ROOT).let {
            if (it in setOf("ACTIVE", "HISTORY", "NOTIFICATIONS")) it else "ACTIVE"
        }
        _myAssetsActiveTab.value = normalizedTab
        _myAssetsError.value = null
        _myAssetsSheetOpen.value = true
        loadMyAssetsAndNotifications(actorOverride = actor)
    }

    fun closeMyAssetsSheet() {
        if (_myAssetsAcknowledgingHoldingId.value != null) return
        _myAssetsSheetOpen.value = false
        _myAssetsError.value = null
    }

    fun selectMyAssetsTab(tab: String) {
        val clean = tab.trim().uppercase(Locale.ROOT)
        if (clean in setOf("ACTIVE", "HISTORY", "NOTIFICATIONS")) {
            _myAssetsActiveTab.value = clean
        }
    }

    fun loadAssetNotifications(actorOverride: AppActor? = null) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++assetNotificationsToken
        assetNotificationsJob?.cancel()
        assetNotificationsJob = viewModelScope.launch {
            try {
                val page = repository.assetHoldingsService.fetchNotifications(
                    limit = 30,
                    clearSessionOn401 = false
                )
                if (assetNotificationsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _assetNotifications.value = page.items
                    _assetNotificationUnreadCount.value = page.unreadCount
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            }
        }
    }

    fun loadMyAssetsAndNotifications(actorOverride: AppActor? = null) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++myAssetsFetchToken
        myAssetsFetchJob?.cancel()
        _myAssetsLoading.value = true
        _myAssetsError.value = null
        myAssetsFetchJob = viewModelScope.launch {
            try {
                val holdings = repository.assetHoldingsService.fetchPersonHoldings()
                if (myAssetsFetchToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                _myAssetHoldings.value = holdings
                _homeSummary.value?.let { cur ->
                    _homeSummary.value = cur.copy(myAssetsSummary = holdings.summary)
                }
                val notifPage = runCatching {
                    repository.assetHoldingsService.fetchNotifications(limit = 30, clearSessionOn401 = false)
                }.onFailure { it.rethrowIfCancelled() }.getOrNull()
                if (notifPage != null && myAssetsFetchToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _assetNotifications.value = notifPage.items
                    _assetNotificationUnreadCount.value = notifPage.unreadCount
                }
            } catch (e: BackendApiException) {
                if (myAssetsFetchToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                _myAssetsError.value = e.message
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (myAssetsFetchToken != token || !isSessionValid(expectedGen, expectedActorId)) return@launch
                _myAssetsError.value = "Không thể tải danh sách tài sản của tôi."
            } finally {
                if (myAssetsFetchToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _myAssetsLoading.value = false
                }
            }
        }
    }

    fun acknowledgeAssetHolding(item: PersonAssetHoldingItem) {
        if (_myAssetsAcknowledgingHoldingId.value != null) return
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val sessionGuard = captureMutationSessionGuard()
        val stickyKey = "${item.holdingId.trim()}:${item.version}"
        val idempotencyKey = assetAcknowledgeIdempotencyKeys.getOrPut(stickyKey) {
            UUID.randomUUID().toString()
        }
        _myAssetsAcknowledgingHoldingId.value = item.holdingId
        _myAssetsError.value = null
        viewModelScope.launch {
            try {
                repository.assetHoldingsService.acknowledgeHolding(
                    assetId = item.assetId,
                    holdingId = item.holdingId,
                    expectedVersion = item.version,
                    idempotencyKey = idempotencyKey
                )
                assetAcknowledgeIdempotencyKeys.remove(stickyKey)
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val label = listOfNotNull(
                    item.displayName.takeIf { it.isNotBlank() },
                    item.assetCode.takeIf { it.isNotBlank() }?.let { "($it)" }
                ).joinToString(" ").ifBlank { "tài sản" }
                showBanner("Đã xác nhận nhận bàn giao $label.")
                loadMyAssetsAndNotifications(actorOverride = actor)
                loadHomeSummary(fresh = true, actorOverride = actor)
            } catch (e: BackendApiException) {
                if (e.kind != BackendFailureKind.NETWORK && e.kind != BackendFailureKind.SERVER_UNAVAILABLE) {
                    assetAcknowledgeIdempotencyKeys.remove(stickyKey)
                }
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                _myAssetsError.value = e.message
                showBanner(e.message, isError = true)
                if (e.statusCode == 409 || e.kind == BackendFailureKind.CONFLICT) {
                    loadMyAssetsAndNotifications(actorOverride = actor)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (!isMutationSessionStillValid(sessionGuard)) return@launch
                val msg = e.message ?: "Không thể xác nhận nhận bàn giao tài sản."
                _myAssetsError.value = msg
                showBanner(msg, isError = true)
            } finally {
                if (isMutationSessionStillValid(sessionGuard)) {
                    _myAssetsAcknowledgingHoldingId.value = null
                }
            }
        }
    }

    fun markAssetNotificationRead(notificationId: String) {
        val cleanId = notificationId.trim()
        if (cleanId.isEmpty()) return
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                repository.assetHoldingsService.markNotificationsRead(
                    notificationId = cleanId,
                    markAll = false
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _assetNotifications.value = _assetNotifications.value.map { item ->
                    if (item.notificationId == cleanId) item.copy(isRead = true) else item
                }
                _assetNotificationUnreadCount.value = _assetNotifications.value.count { !it.isRead }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            }
        }
    }

    fun markAllAssetNotificationsRead() {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                repository.assetHoldingsService.markNotificationsRead(markAll = true)
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                _assetNotifications.value = _assetNotifications.value.map { it.copy(isRead = true) }
                _assetNotificationUnreadCount.value = 0
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message ?: "Không thể đánh dấu đã đọc thông báo tài sản.",
                    isError = true
                )
            }
        }
    }

    fun openCrmNotificationDeepLink(item: CrmNotificationItem) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        if (!item.isRead) {
            markCrmNotificationRead(item.notificationId)
        }
        val access = _crmAccess.value
        if (access?.isPureBodViewer == true) {
            openCrmHub(tab = "management", careCycleId = null)
            return
        }
        val path = item.deepLinkPath.trim()
        val isQldaHandoffDeepLink = path.startsWith("/workforce/workers") ||
            path.startsWith("/direct-entry/workers") ||
            item.kind == "PROJECT_HANDOFF"
        val opensHandoffTab = path.contains("tab=crm-handoff", ignoreCase = true) || item.kind == "PROJECT_HANDOFF"
        val routeToWorkers = isQldaHandoffDeepLink ||
            (access?.canAccess != true && item.kind == "PROJECT_APPOINTMENT")
        if (routeToWorkers && canAccessWorkersDestination(actor)) {
            navigateTo(MainDestination.WORKERS)
            if ("managed" in actor.safeAllowedWorkerTabs) {
                selectWorkerTab(
                    tabKey = "managed",
                    search = "",
                    projectId = item.projectId,
                    recruiterId = null,
                    employmentStatus = null,
                    providerType = null,
                    intakeConfirmationStatus = null,
                    actorOverride = actor
                )
            }
            if (opensHandoffTab) {
                openCrmHandoffsSheet(projectId = item.projectId)
            }
            return
        }
        val inboxRoute = CrmInboxContract.parseInboxDeepLinkRoute(path)
        if (inboxRoute.isInboxRoute && access?.canOperateLeads == true) {
            openCrmHub(
                tab = "inbox",
                careCycleId = null,
                conversationId = inboxRoute.conversationId,
                inboxBucket = inboxRoute.bucket,
                inboxCareCycleId = inboxRoute.careCycleId ?: item.careCycleId
            )
            return
        }
        val queryCycleId = Regex("[?&]open_cycle_id=([^&]+)").find(path)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
            ?: item.careCycleId
        val opensDispute = path.contains("open_dispute=1", ignoreCase = true) ||
            item.kind == "ATTRIBUTION_DISPUTE_OPENED" ||
            item.kind == "ATTRIBUTION_DISPUTE_RESOLVED"
        if (path.startsWith("/crm/management") && (access?.canManageCrm == true || access?.canResolveDisputes == true)) {
            openCrmHub(tab = "management", careCycleId = null)
            if (opensDispute || path.contains("tab=reconcile", ignoreCase = true)) {
                openCrmDisputesSheet()
            }
            return
        }
        if (opensDispute && (access?.canOperateLeads == true || access?.canManageCrm == true || access?.canResolveDisputes == true)) {
            val targetTab = if (access.canOperateLeads) "leads" else "management"
            openCrmHub(tab = targetTab, careCycleId = null)
            openCrmDisputesSheet()
            return
        }
        if (access?.canOperateLeads == true) {
            openCrmHub(tab = "leads", careCycleId = queryCycleId)
        } else if (access?.canResolveDisputes == true || access?.canManageCrm == true) {
            openCrmHub(tab = "management", careCycleId = null)
            if (opensDispute) openCrmDisputesSheet()
        }
    }

    fun openCrmHub(
        tab: String = "leads",
        careCycleId: String? = null,
        conversationId: String? = null,
        inboxBucket: String? = null,
        onlySlaBreached: Boolean? = null,
        inboxCareCycleId: String? = null
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value
        if (access?.canAccess != true) return
        val resolvedTab = when {
            access.isPureBodViewer -> "management"
            access.isResolverOnly -> "management"
            tab == "management" && (access.canManageCrm || access.canResolveDisputes || access.canViewBodAnalytics) -> "management"
            tab == "inbox" && access.canOperateLeads -> "inbox"
            access.canOperateLeads -> "leads"
            else -> "management"
        }
        _crmActiveHubTab.value = resolvedTab
        if (resolvedTab == "inbox") {
            ensureDefaultInboxBucketForRole(access.canManageCrm)
            if (access.canManageCrm && !inboxBucket.isNullOrBlank()) {
                _crmInboxFilter.value = _crmInboxFilter.value.copy(bucket = inboxBucket.trim().uppercase(Locale.ROOT), page = 1)
            }
            if (onlySlaBreached != null) {
                _crmInboxFilter.value = _crmInboxFilter.value.copy(onlySlaBreached = onlySlaBreached, page = 1)
            }
            val cleanConvId = conversationId?.trim()?.takeIf { it.isNotEmpty() }
            val cleanInboxCycleId = (inboxCareCycleId ?: careCycleId)?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanConvId != null) {
                openCrmInboxThread(cleanConvId)
            } else if (cleanInboxCycleId != null) {
                resolveAndOpenCrmInboxByCareCycle(cleanInboxCycleId, actorOverride = actor)
            } else if (inboxBucket != null || onlySlaBreached != null) {
                closeCrmInboxThread()
            }
            loadCrmInboxConversations(actorOverride = actor)
        }
        navigateTo(MainDestination.CRM)
        if (!access.isPureBodViewer && resolvedTab == "leads" && !careCycleId.isNullOrBlank()) {
            openCrmLeadDetail(careCycleId)
        }
    }

    fun selectCrmHubTab(tab: String) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (access.isPureBodViewer || access.isResolverOnly) {
            _crmActiveHubTab.value = "management"
            return
        }
        if (tab == "management" && !access.canManageCrm && !access.canResolveDisputes && !access.canViewBodAnalytics) return
        if (tab == "inbox" && !access.canOperateLeads) return
        _crmActiveHubTab.value = tab
        if (tab == "leads" && access.canOperateLeads && _crmLeadsPage.value == null && !_crmLeadsLoading.value) {
            loadCrmLeads()
        } else if (tab == "inbox" && access.canOperateLeads) {
            ensureDefaultInboxBucketForRole(access.canManageCrm)
            loadCrmCatalogsIfNeeded(actor)
            if (_crmInboxPage.value == null && !_crmInboxLoading.value) {
                loadCrmInboxConversations(actorOverride = actor)
            }
        }
    }

    private fun ensureCrmHubLoaded(actor: AppActor) {
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canAccess) return
        loadCrmCatalogsIfNeeded(actor)
        if (access.isPureBodViewer) {
            _crmActiveHubTab.value = "management"
            return // ZERO calls to /leads*, /inbox*, /today, /policy, /disputes* for pure BoD!
        }
        if (access.canOperateLeads) {
            if (_crmActiveHubTab.value == "inbox") {
                ensureDefaultInboxBucketForRole(access.canManageCrm)
                if (_crmInboxPage.value == null && !_crmInboxLoading.value) {
                    loadCrmInboxConversations(actorOverride = actor)
                }
            } else {
                if (_crmLeadsPage.value == null && !_crmLeadsLoading.value) {
                    loadCrmLeads(actorOverride = actor)
                }
                loadCrmSavedPresets(actorOverride = actor)
            }
        }
    }

    fun loadCrmCatalogsIfNeeded(actorOverride: AppActor? = null, force: Boolean = false) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canAccess) return
        if (!force && (
                _crmCatalogs.value.projects.isNotEmpty() ||
                    _crmCatalogs.value.tags.isNotEmpty() ||
                    _crmCatalogs.value.branches.isNotEmpty() ||
                    _crmCatalogs.value.channels.isNotEmpty()
                )
        ) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            runCatching { repository.crmService.fetchCatalogs(clearSessionOn401 = false) }
                .onSuccess { cats ->
                    if (isSessionValid(expectedGen, expectedActorId)) {
                        _crmCatalogs.value = cats
                    }
                }
                .onFailure { it.rethrowIfCancelled() }
        }
    }

    fun updateCrmLeadsFilter(transform: (CrmLeadsFilterState) -> CrmLeadsFilterState) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val next = transform(_crmLeadsFilter.value)
        val enforced = if (access.canManageCrm) next else next.copy(poolView = "MINE")
        _crmLeadsFilter.value = enforced
        loadCrmLeads(actorOverride = actor)
    }

    fun loadCrmLeads(actorOverride: AppActor? = null) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++crmLeadsToken
        val filterSnapshot = if (access.canManageCrm) {
            _crmLeadsFilter.value
        } else {
            _crmLeadsFilter.value.copy(poolView = "MINE")
        }
        crmLeadsJob?.cancel()
        crmLeadsJob = viewModelScope.launch {
            _crmLeadsLoading.value = true
            _crmLeadsError.value = null
            try {
                val page = repository.crmService.fetchLeads(
                    filter = filterSnapshot,
                    canManageCrm = access.canManageCrm
                )
                if (crmLeadsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadsPage.value = page
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (crmLeadsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadsError.value = (e as? BackendApiException)?.message
                        ?: "Không thể tải danh sách hồ sơ CRM."
                }
            } finally {
                if (crmLeadsToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadsLoading.value = false
                }
            }
        }
    }

    fun loadCrmSavedPresets(actorOverride: AppActor? = null) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            runCatching { repository.crmService.fetchSavedPresets() }
                .onSuccess { presets ->
                    if (isSessionValid(expectedGen, expectedActorId)) {
                        _crmSavedPresets.value = presets
                    }
                }
                .onFailure { it.rethrowIfCancelled() }
        }
    }

    fun saveCurrentCrmFilterAsPreset(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val f = _crmLeadsFilter.value
        val payloadJson = CrmContract.buildLeadsFilterPresetPayload(f, access.canManageCrm)
        val slot = "preset_save"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$cleanName|$payloadJson", "crm_preset")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.saveFilterPreset(
                    name = cleanName,
                    filterPayloadJson = payloadJson,
                    scopeKind = "PERSONAL",
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã lưu bộ lọc \"$cleanName\".")
                    loadCrmSavedPresets(actorOverride = actor)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể lưu bộ lọc.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun applyCrmFilterPreset(preset: CrmFilterPreset) {
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        updateCrmLeadsFilter {
            CrmContract.applyLeadsFilterPreset(preset, access.canManageCrm)
        }
    }

    fun deleteCrmFilterPreset(preset: CrmFilterPreset) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "preset_del:${preset.presetId}"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "${preset.presetId}:${preset.version}", "crm_preset_del")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.deleteFilterPreset(
                    presetId = preset.presetId,
                    expectedVersion = preset.version,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmSavedPresets.value = _crmSavedPresets.value.filterNot { it.presetId == preset.presetId }
                    showBanner("Đã xóa bộ lọc \"${preset.name}\".")
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể xóa bộ lọc.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun scheduleCrmPhoneCheck(rawPhone: String, immediate: Boolean = false) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        crmPhoneCheckJob?.cancel()
        val normalized = CrmContract.normalizeVietnamPhoneOrNull(rawPhone)
        if (normalized == null) {
            _crmPhoneCheckResult.value = null
            _crmPhoneCheckLoading.value = false
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        crmPhoneCheckJob = viewModelScope.launch {
            if (!immediate) delay(300L)
            _crmPhoneCheckLoading.value = true
            try {
                val res = repository.crmService.checkPhoneLive(normalized)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmPhoneCheckResult.value = res
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmPhoneCheckLoading.value = false
                }
            }
        }
    }

    fun clearCrmPhoneCheck() {
        crmPhoneCheckJob?.cancel()
        _crmPhoneCheckLoading.value = false
        _crmPhoneCheckResult.value = null
    }

    fun createCrmManualLead(
        input: CrmCreateLeadInput,
        onSuccess: (String) -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val normalizedPhone = CrmContract.normalizeVietnamPhoneOrNull(input.phone)
        if (input.fullName.isBlank() || normalizedPhone == null) {
            showBanner("Vui lòng nhập họ tên và số điện thoại Việt Nam hợp lệ.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val cleanInput = input.copy(phone = normalizedPhone)
        val slot = "create_lead"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, cleanInput.toString(), "crm_lead")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmService.createManualLead(cleanInput, idemKey)
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    clearCrmPhoneCheck()
                    showBanner("Đã lưu hồ sơ khách hàng ${cleanInput.fullName.trim()}.")
                    loadCrmLeads(actorOverride = actor)
                    onSuccess(res.careCycleId)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể tạo hồ sơ mới.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun openCrmLeadDetail(careCycleId: String) {
        val cleanId = careCycleId.trim()
        if (cleanId.isEmpty()) return
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        crmLeadDetailJob?.cancel()
        loadCrmLeadEmbeddedThread(cleanId)
        crmLeadDetailJob = viewModelScope.launch {
            _crmLeadDetailLoading.value = true
            try {
                val detail = repository.crmService.fetchLeadDetail(
                    careCycleId = cleanId,
                    canManageCrm = access.canManageCrm
                )
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmSelectedLeadDetail.value = detail
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể tải chi tiết hồ sơ.", isError = true)
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadDetailLoading.value = false
                }
            }
        }
    }

    fun closeCrmLeadDetail() {
        crmLeadDetailJob?.cancel()
        crmInboxEmbeddedThreadJob?.cancel()
        _crmLeadDetailLoading.value = false
        _crmSelectedLeadDetail.value = null
        _crmLeadEmbeddedThreadLoading.value = false
        _crmLeadEmbeddedThread.value = null
    }

    // Dialer `tel:` Launch & Lifecycle Return Auto-Pop Quick-Log
    fun beginPendingCrmDial(
        careCycleId: String,
        leadName: String,
        phone: String,
        phoneMasked: Boolean = false,
        expectedVersion: Int = 1
    ): Boolean {
        val actor = currentActor.value ?: return false
        if (actor.isPartner) return false
        val isPureBod = _crmAccess.value?.isPureBodViewer == true
        if (!CrmContract.isDialablePhone(phone, phoneMasked, isPureBod)) return false
        pendingCrmDialSession = PendingCrmDialSession(
            careCycleId = careCycleId.trim(),
            leadDisplayName = leadName.trim(),
            phoneDisplay = phone.trim(),
            expectedVersion = expectedVersion.coerceAtLeast(1),
            launchedAtMonotonicMs = monotonicClockMs(),
            hasLeftActiveLifecycle = false
        )
        return true
    }

    fun clearPendingCrmDial() {
        pendingCrmDialSession = null
    }

    fun markPendingCrmDialLeftForeground() {
        pendingCrmDialSession = pendingCrmDialSession?.copy(hasLeftActiveLifecycle = true)
    }

    fun consumePendingCrmDialOnResume() {
        val pending = pendingCrmDialSession ?: return
        if (!pending.hasLeftActiveLifecycle) return
        pendingCrmDialSession = null
        val elapsed = monotonicClockMs() - pending.launchedAtMonotonicMs
        if (elapsed <= 2L * 3_600_000L) {
            _activeCrmQuickLogTarget.value = pending
        }
    }

    fun openManualCrmQuickLog(
        careCycleId: String,
        leadName: String,
        phoneDisplay: String,
        expectedVersion: Int = 1
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        if (_crmAccess.value?.isPureBodViewer == true) return
        _activeCrmQuickLogTarget.value = PendingCrmDialSession(
            careCycleId = careCycleId.trim(),
            leadDisplayName = leadName.trim(),
            phoneDisplay = phoneDisplay.trim(),
            expectedVersion = expectedVersion.coerceAtLeast(1),
            launchedAtMonotonicMs = monotonicClockMs(),
            hasLeftActiveLifecycle = true
        )
    }

    fun dismissCrmQuickLog() {
        _activeCrmQuickLogTarget.value = null
    }

    fun submitCrmContactAttempt(
        careCycleId: String,
        input: CrmRecordAttemptInput,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val canManage = _crmAccess.value?.canManageCrm == true ||
            _homeSummary.value?.capabilities?.canManageCrm == true
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "attempt:$careCycleId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|$input", "crm_att")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.recordContactAttempt(
                    careCycleId = careCycleId,
                    input = input,
                    canManageCrm = canManage,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _activeCrmQuickLogTarget.value = null
                    showBanner("Đã ghi nhận kết quả liên hệ.")
                    if (_crmAccess.value?.canOperateLeads == true) {
                        loadCrmLeads(actorOverride = actor)
                        if (_crmSelectedLeadDetail.value?.cycle?.careCycleId == careCycleId) {
                            openCrmLeadDetail(careCycleId)
                        }
                    }
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: BackendApiException) {
                if (e.backendCode == "VERSION_CONFLICT" && _crmSelectedLeadDetail.value?.cycle?.careCycleId == careCycleId) {
                    openCrmLeadDetail(careCycleId)
                }
                showBanner(e.message, isError = true)
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner("Không thể ghi nhận kết quả liên hệ.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun submitCrmAppointment(
        careCycleId: String,
        input: CrmUpsertAppointmentInput,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "appt:$careCycleId:${input.appointmentId.orEmpty()}"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|$input", "crm_appt")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.upsertAppointment(
                    careCycleId = careCycleId,
                    input = input,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã lưu lịch hẹn chăm sóc.")
                    openCrmLeadDetail(careCycleId)
                    loadCrmLeads(actorOverride = actor)
                    if (input.appointmentKind == "INTERVIEW" && input.status == "SCHEDULED") {
                        loadCrmNotifications(actorOverride = actor, force = true)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể lưu lịch hẹn.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun submitCrmConvertByCccd(
        careCycleId: String,
        input: CrmConvertByCccdInput,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        CrmContract.validateConvertTier1Input(input)?.let { err ->
            showBanner(err.message, isError = true)
            return
        }
        val cleanProjectId = input.targetProjectId!!.trim()
        val useLinked = input.useLinkedWorkerCccd && input.cccd.isNullOrBlank()
        val normalizedInput = if (useLinked) {
            input.copy(
                cccd = null,
                targetProjectId = cleanProjectId,
                note = input.note?.trim()?.takeIf { it.isNotEmpty() },
                useLinkedWorkerCccd = true
            )
        } else {
            input.copy(
                cccd = input.cccd!!.trim(),
                displayName = input.displayName!!.trim(),
                dateOfBirthIso = CrmContract.strictUiOrIsoDateToIsoOrNull(input.dateOfBirthIso),
                gender = CrmContract.normalizeWorkerGenderOrNull(input.gender),
                phone = input.phone?.trim()?.takeIf { it.isNotEmpty() }?.let { CrmContract.normalizeVietnamPhoneOrNull(it) },
                address = input.address?.trim()?.takeIf { it.isNotEmpty() },
                targetProjectId = cleanProjectId,
                note = input.note?.trim()?.takeIf { it.isNotEmpty() },
                useLinkedWorkerCccd = false
            )
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "convert_cccd:$careCycleId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|$normalizedInput", "crm_cccd")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.convertByCccd(
                    careCycleId = careCycleId,
                    input = normalizedInput,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã bàn giao hồ sơ vào làm theo CCCD.")
                    openCrmLeadDetail(careCycleId)
                    loadCrmLeads(actorOverride = actor)
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể chốt nhận việc theo CCCD.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun acknowledgeCrmMismatch(
        careCycleId: String,
        note: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "ack_mismatch:$careCycleId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|${note.orEmpty().trim()}", "crm_ack")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.acknowledgeMismatch(
                    careCycleId = careCycleId,
                    note = note,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã xác nhận đồng ý kết quả tiếp nhận.")
                    openCrmLeadDetail(careCycleId)
                    loadCrmLeads(actorOverride = actor)
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể xác nhận đồng ý kết quả.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun recheckCrmDispute(
        careCycleId: String,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "recheck_dispute:$careCycleId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|${System.currentTimeMillis() / 10_000L}", "crm_recheck")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmService.recheckCycleDispute(
                    careCycleId = careCycleId,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    val msg = when (res.outcome) {
                        "CONFIRMED_FOR_ADVISOR" -> "Đã đối khớp lại và xác nhận ghi công cho bạn!"
                        "CLOSED_NO_CONVERT" -> "Hồ sơ đã được chốt đóng theo kết quả đối soát."
                        else -> "Đã kiểm tra lại — hồ sơ vẫn đang chờ xử lý."
                    }
                    showBanner(msg)
                    openCrmLeadDetail(careCycleId)
                    loadCrmLeads(actorOverride = actor)
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể kiểm tra lại trạng thái khiếu nại.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun openCrmHandoffsSheet(projectId: String? = null) {
        _crmHandoffsSheetOpen.value = true
        loadCrmPendingHandoffs(projectId = projectId)
    }

    fun closeCrmHandoffsSheet() {
        _crmHandoffsSheetOpen.value = false
    }

    fun loadCrmPendingHandoffs(
        projectId: String? = null,
        actorOverride: AppActor? = null
    ) {
        val actor = resolveSessionActor(actorOverride) ?: return
        if (actor.isPartner) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            _crmPendingHandoffsLoading.value = true
            try {
                val res = repository.crmService.fetchPendingHandoffs(
                    projectId = projectId,
                    clearSessionOn401 = false
                )
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmPendingHandoffs.value = res
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmPendingHandoffsLoading.value = false
                }
            }
        }
    }

    fun acceptCrmHandoffToNewEntry(handoff: CrmPendingHandoffItem) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        if (!actor.canAccessNewEntryScreen()) {
            showBanner("Tài khoản của bạn chưa có quyền nhập hồ sơ NLĐ mới.", isError = true)
            return
        }
        val cleanCccd = handoff.nationalId?.filter { it.isDigit() }?.take(12).orEmpty()
        val cleanPhone = if (DirectEntryContract.isMaskedPhone(handoff.phone, false)) "" else handoff.phone.orEmpty()
        val matchedProject = _catalog.value?.projects?.firstOrNull { it.projectId == handoff.targetProjectId }
        val recruiterId = handoff.advisorRecruiterId?.trim()?.takeIf { DirectEntryContract.isUuid(it) }.orEmpty()
        val matchedRecruiter = _catalog.value?.recruiters?.firstOrNull { it.recruiterId == recruiterId }
        val todayUi = DirectEntryContract.isoDateToUiDate(DirectEntryContract.todayIsoInHcm())
        val reuseIdx = newWorkerDraftRows.indexOfFirst { !it.isStarted }
        val targetLocalId = if (reuseIdx >= 0) {
            newWorkerDraftRows[reuseIdx].localId
        } else {
            val fresh = NewWorkerEntryDraft(localId = UUID.randomUUID().toString(), firstWorkDateUi = todayUi)
            newWorkerDraftRows.add(0, fresh)
            fresh.localId
        }
        updateDraftRow(targetLocalId) { row ->
            row.copy(
                projectId = handoff.targetProjectId,
                projectDisplay = matchedProject?.displayName ?: handoff.targetProjectName.orEmpty(),
                sourceMode = WorkerSourceMode.HRP_DIRECT,
                providerType = "hrp",
                recruiterId = recruiterId,
                recruiterDisplay = matchedRecruiter?.label ?: handoff.advisorDisplayName,
                firstWorkDateUi = row.firstWorkDateUi.ifBlank { todayUi },
                employmentStatusUi = "Đang làm",
                fullName = handoff.fullName,
                phone = cleanPhone,
                cccd = cleanCccd,
                note = handoff.handoffNote.orEmpty(),
                isExpanded = true
            )
        }
        _crmHandoffsSheetOpen.value = false
        navigateTo(MainDestination.NEW_ENTRY)
        if (DirectEntryContract.isValidCccd12(cleanCccd)) {
            scheduleWorkerProfileLookup(targetLocalId, cleanCccd, immediate = true, actorOverride = actor)
        }
        showBanner("Đã điền sẵn hồ sơ bàn giao của ${handoff.fullName}.")
    }

    fun rejectCrmHandoff(
        conversionId: String,
        reason: String,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val cleanReason = reason.trim()
        if (cleanReason.length !in 3..500) {
            showBanner("Lý do từ chối tiếp nhận phải có từ 3 đến 500 ký tự.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "reject_handoff:$conversionId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$conversionId|$cleanReason", "crm_rej_ho")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.rejectPendingHandoff(
                    conversionId = conversionId,
                    reason = cleanReason,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã từ chối bàn giao nhận việc và phản hồi lại NVTV.")
                    loadCrmPendingHandoffs(actorOverride = actor)
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể từ chối bàn giao.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun submitQldaDisputeResponse(
        disputeId: String,
        decision: String,
        note: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val normDecision = decision.trim().uppercase(Locale.ROOT)
        val cleanNote = note?.trim()?.ifEmpty { null }
        if (normDecision == "DECLINED" && (cleanNote == null || cleanNote.length !in 3..1000)) {
            showBanner("Khi từ chối khiếu nại, vui lòng nhập lý do từ 3 đến 1000 ký tự.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "qlda_dispute:$disputeId:$normDecision"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$disputeId|$normDecision|${cleanNote.orEmpty()}", "crm_qlda_d")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.respondQldaDispute(
                    disputeId = disputeId,
                    decision = normDecision,
                    note = cleanNote,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    val msg = if (normDecision == "HANDLED") {
                        "Đã xác nhận xử lý và đồng bộ ghi công cho NVTV."
                    } else {
                        "Đã gửi phản hồi từ chối khiếu nại tới Quản lý đối soát."
                    }
                    showBanner(msg)
                    loadCrmPendingHandoffs(actorOverride = actor)
                    if (_crmDisputesPage.value != null) {
                        loadCrmDisputes()
                    }
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể phản hồi khiếu nại ghi công.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun submitResolveCrmDispute(
        disputeId: String,
        decision: String,
        resolutionNote: String,
        expectedVersion: Int,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canManageCrm && !access.canResolveDisputes) return
        val cleanNote = resolutionNote.trim()
        if (cleanNote.length !in 3..1500) {
            showBanner("Vui lòng nhập ghi chú xử lý từ 3 đến 1500 ký tự.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "resolve_dispute:$disputeId:$decision"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$disputeId|$decision|$cleanNote|$expectedVersion", "crm_res_d")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.resolveDispute(
                    disputeId = disputeId,
                    decision = decision,
                    resolutionNote = cleanNote,
                    expectedVersion = expectedVersion,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã cập nhật kết quả giải quyết khiếu nại ghi công.")
                    loadCrmDisputes()
                    if (_homeSummary.value != null) {
                        loadHomeSummary(fresh = true, actorOverride = actor)
                    }
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể xử lý khiếu nại ghi công.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun openCrmDisputesSheet() {
        _crmDisputesSheetOpen.value = true
        loadCrmDisputes()
    }

    fun closeCrmDisputesSheet() {
        _crmDisputesSheetOpen.value = false
    }

    fun submitCrmCycleTags(
        careCycleId: String,
        tagIds: List<String>,
        mode: String = "SET",
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "tags:$careCycleId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|$mode|${tagIds.sorted()}", "crm_tag")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.updateCycleTags(
                    careCycleIds = listOf(careCycleId),
                    tagIds = tagIds,
                    mode = mode,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã cập nhật Tag chăm sóc.")
                    openCrmLeadDetail(careCycleId)
                    loadCrmLeads(actorOverride = actor)
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể cập nhật Tag.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun submitCrmStopCare(
        careCycleId: String,
        action: String,
        reasonCode: String? = null,
        note: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "stop_care:$careCycleId:$action"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$careCycleId|$action|$reasonCode|$note", "crm_stop")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.manageStopCare(
                    action = action,
                    careCycleIds = listOf(careCycleId),
                    reasonCode = reasonCode,
                    note = note,
                    canManageCrm = access.canManageCrm,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã cập nhật trạng thái ngừng chăm sóc.")
                    if (action == "MOVE_TO_STOP_CARE" || action == "RESTORE_TO_POOL") {
                        closeCrmLeadDetail()
                    } else {
                        openCrmLeadDetail(careCycleId)
                    }
                    loadCrmLeads(actorOverride = actor)
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể xử lý ngừng chăm sóc.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun lookupCrmDisputeEntries(
        phoneOrCccd: String? = null,
        careCycleId: String? = null
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            _crmDisputesLoading.value = true
            try {
                val items = repository.crmService.lookupEntriesForDispute(
                    phoneOrCccd = phoneOrCccd,
                    careCycleId = careCycleId
                )
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmDisputeLookupResults.value = items
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không tìm thấy hồ sơ QLDA phù hợp.", isError = true)
            } finally {
                _crmDisputesLoading.value = false
            }
        }
    }

    fun loadCrmDisputes(status: String? = null) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if ((!access.canOperateLeads && !access.canManageCrm && !access.canResolveDisputes) || access.isPureBodViewer) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            _crmDisputesLoading.value = true
            try {
                val page = repository.crmService.fetchDisputes(status = status)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmDisputesPage.value = page
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                _crmDisputesLoading.value = false
            }
        }
    }

    fun submitCrmDispute(
        entryId: String,
        reason: String,
        careCycleId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val actor = currentActor.value ?: return
        if (actor.isPartner) return
        val access = _crmAccess.value ?: return
        if (!access.canOperateLeads || access.isPureBodViewer) return
        val trimmedReason = reason.trim()
        if (trimmedReason.length !in 10..1500) {
            showBanner("Lý do khiếu nại phải có từ 10 đến 1500 ký tự.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "dispute:$entryId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$entryId|$trimmedReason|$careCycleId", "crm_disp")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                repository.crmService.createDispute(
                    entryId = entryId,
                    reason = trimmedReason,
                    careCycleId = careCycleId,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Đã gửi khiếu nại ghi công.")
                    loadCrmDisputes()
                    onSuccess()
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể gửi khiếu nại ghi công.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    // =========================================================================
    // CRM Batch 2 — Native Omnichannel Inbox (`Hộp thư` Zalo OA & Fanpage)
    // =========================================================================

    private fun requireCrmInboxOperatorAccess(actorOverride: AppActor? = null): Pair<AppActor, CrmAccess>? {
        val actor = resolveSessionActor(actorOverride) ?: return null
        if (actor.isPartner) return null
        val access = _crmAccess.value ?: return null
        if (!access.canAccess || !access.canOperateLeads || access.isPureBodViewer) return null
        return actor to access
    }

    private fun ensureDefaultInboxBucketForRole(canManageCrm: Boolean) {
        if (crmInboxBucketInitializedForRole != canManageCrm) {
            crmInboxBucketInitializedForRole = canManageCrm
            val defaultBucket = CrmInboxContract.defaultBucketForRole(canManageCrm)
            _crmInboxFilter.value = _crmInboxFilter.value.copy(
                bucket = defaultBucket,
                assignedAppUserId = if (canManageCrm) _crmInboxFilter.value.assignedAppUserId else null,
                page = 1
            )
        } else if (!canManageCrm && _crmInboxFilter.value.bucket != "MY_ASSIGNED") {
            _crmInboxFilter.value = _crmInboxFilter.value.copy(bucket = "MY_ASSIGNED", assignedAppUserId = null)
        }
    }

    fun dismissCrmInboxProtectedReassignBanner() {
        _crmInboxProtectedReassignBanner.value = null
    }

    fun updateCrmInboxFilter(transform: (CrmInboxConversationsFilter) -> CrmInboxConversationsFilter) {
        val (actor, access) = requireCrmInboxOperatorAccess() ?: return
        ensureDefaultInboxBucketForRole(access.canManageCrm)
        val next = transform(_crmInboxFilter.value)
        _crmInboxFilter.value = if (access.canManageCrm) {
            next.copy(search = CrmInboxContract.sanitizeSingleLineSearch(next.search))
        } else {
            next.copy(
                bucket = "MY_ASSIGNED",
                assignedAppUserId = null,
                search = CrmInboxContract.sanitizeSingleLineSearch(next.search)
            )
        }
        loadCrmInboxConversations(actorOverride = actor, silent = false)
    }

    private fun resolveImmediateInboxHostUrl(): String {
        return lastResolvedInboxHostUrl?.takeIf { it.isNotBlank() }
            ?: serverUrl.value.trim().trimEnd('/').takeIf {
                it.isNotEmpty() && it != BuildConfig.DEFAULT_SERVER_URL
            }
            ?: repository.defaultServerBaseUrlSnapshot
    }

    private fun syncCrmInboxReadWatermarksScope(hostUrl: String, actorAppUserId: String) {
        val cleanHost = hostUrl.trim().trimEnd('/')
        if (cleanHost.isNotEmpty()) {
            lastResolvedInboxHostUrl = cleanHost
        }
        val scopeKey = CrmInboxLocalReadStore.buildScopeStorageKey(cleanHost, actorAppUserId)
        if (scopeKey == null) {
            crmInboxReadLoadedScopeKey = null
            _crmInboxReadWatermarks.value = emptyMap()
            return
        }
        if (crmInboxReadLoadedScopeKey != scopeKey) {
            crmInboxReadLoadedScopeKey = scopeKey
            _crmInboxReadWatermarks.value = repository.crmInboxLocalReadStore.loadWatermarks(
                serverBaseUrl = cleanHost,
                actorAppUserId = actorAppUserId
            )
        }
    }

    private fun markCrmInboxConversationReadWatermark(
        hostUrl: String,
        actorAppUserId: String,
        conversationId: String,
        serverTimestampMs: Long?
    ) {
        val ts = serverTimestampMs ?: return
        if (ts <= 0L) return
        val cleanHost = hostUrl.trim().trimEnd('/')
        syncCrmInboxReadWatermarksScope(cleanHost, actorAppUserId)
        _crmInboxReadWatermarks.value = repository.crmInboxLocalReadStore.recordWatermark(
            serverBaseUrl = cleanHost,
            actorAppUserId = actorAppUserId,
            conversationId = conversationId,
            serverTimestampMs = ts
        )
    }

    fun loadCrmInboxConversations(
        actorOverride: AppActor? = null,
        silent: Boolean = false
    ) {
        val (actor, access) = requireCrmInboxOperatorAccess(actorOverride) ?: return
        ensureDefaultInboxBucketForRole(access.canManageCrm)
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        syncCrmInboxReadWatermarksScope(resolveImmediateInboxHostUrl(), expectedActorId)
        val filterSnapshot = _crmInboxFilter.value
        val token = ++crmInboxListToken
        crmInboxListJob?.cancel()
        crmInboxListJob = viewModelScope.launch {
            if (!silent) {
                _crmInboxLoading.value = true
                _crmInboxError.value = null
            }
            try {
                val hostUrl = runCatching { repository.resolveEffectiveServerUrl() }
                    .getOrElse { repository.defaultServerBaseUrlSnapshot }
                val page = repository.crmInboxService.fetchConversations(
                    filter = filterSnapshot,
                    canManageCrm = access.canManageCrm,
                    clearSessionOn401 = !silent
                )
                if (crmInboxListToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    syncCrmInboxReadWatermarksScope(hostUrl, expectedActorId)
                    _crmInboxPage.value = page
                    _crmInboxError.value = null
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (crmInboxListToken == token && isSessionValid(expectedGen, expectedActorId) && !silent) {
                    _crmInboxError.value = (e as? BackendApiException)?.message
                        ?: "Không thể tải danh sách hội thoại."
                }
            } finally {
                if (crmInboxListToken == token && isSessionValid(expectedGen, expectedActorId) && !silent) {
                    _crmInboxLoading.value = false
                }
            }
        }
    }

    fun selectCrmInboxConversation(conversationId: String) = openCrmInboxThread(conversationId)

    private fun syncCrmInboxConversationReadToServerBestEffort(
        conversationId: String,
        serverTimestampMs: Long?,
        actor: AppActor,
        expectedGen: Long,
        fallbackToNowIfMissing: Boolean = false
    ) {
        val cleanId = conversationId.trim()
        if (cleanId.isEmpty() || actor.isPartner) return
        val effectiveMs = serverTimestampMs
            ?: if (fallbackToNowIfMissing) System.currentTimeMillis() else return
        if (effectiveMs <= 0L) return
        val previousSyncedMs = crmInboxServerReadSyncedMs[cleanId]
        if (previousSyncedMs != null && previousSyncedMs >= effectiveMs) return
        crmInboxServerReadSyncedMs[cleanId] = effectiveMs
        val readIso = CrmPushContract.formatUtcIso8601(effectiveMs)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            if (!isSessionValid(expectedGen, expectedActorId)) return@launch
            runCatching {
                val serverUnread = repository.crmInboxService.markConversationRead(
                    conversationId = cleanId,
                    readThroughAtIso = readIso
                )
                if (serverUnread != null && isSessionValid(expectedGen, expectedActorId)) {
                    val combinedUnread = serverUnread + _bulletinUnreadCount.value.coerceAtLeast(0)
                    CrmPushNotificationManager.syncLauncherAppBadgeForCrm(getApplication(), combinedUnread, null)
                }
            }.onFailure { err ->
                err.rethrowIfCancelled()
                // Allow retry on next open/load if network failed
                if (crmInboxServerReadSyncedMs[cleanId] == effectiveMs) {
                    crmInboxServerReadSyncedMs.remove(cleanId)
                }
            }
        }
    }

    fun openCrmInboxThread(conversationId: String) {
        val cleanId = conversationId.trim()
        if (cleanId.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        val expectedGen = bindActorGeneration(actor)
        CrmPushNotificationManager.cancelConversationNotification(getApplication(), cleanId)
        val hostUrl = resolveImmediateInboxHostUrl()
        syncCrmInboxReadWatermarksScope(hostUrl, actor.appUserId)
        val knownServerMs = listOfNotNull(
            _crmInboxPage.value?.items
                ?.firstOrNull { it.conversationId == cleanId }
                ?.let(CrmInboxContract::resolveConversationMessageServerMs),
            _homeSummary.value?.cardCrmOperate?.inboxItems
                ?.firstOrNull { it.conversationId == cleanId }
                ?.let {
                    CrmInboxContract.parseServerTimestampMillisOrNull(it.lastMessageAt)
                        ?: CrmInboxContract.parseServerTimestampMillisOrNull(it.waitingAgentReplySince)
                },
            _crmLeadEmbeddedThread.value
                ?.takeIf { it.conversation?.conversationId == cleanId }
                ?.let(CrmInboxContract::resolveThreadServerWatermarkMs)
        ).maxOrNull()
        markCrmInboxConversationReadWatermark(hostUrl, actor.appUserId, cleanId, knownServerMs)
        if (knownServerMs != null) {
            syncCrmInboxConversationReadToServerBestEffort(
                conversationId = cleanId,
                serverTimestampMs = knownServerMs,
                actor = actor,
                expectedGen = expectedGen,
                fallbackToNowIfMissing = false
            )
        }

        val previousId = _crmInboxActiveConversationId.value
        _crmInboxActiveConversationId.value = cleanId
        _crmInboxWindowExpiredAlert.value = null
        if (previousId != cleanId) {
            _crmInboxActiveThread.value = null
            _crmInboxThreadError.value = null
            stopCrmInboxThreadForegroundPolling()
        }
        loadCrmInboxThread(conversationId = cleanId, actorOverride = actor, silent = false)
        loadCrmInboxQuickRepliesIfNeeded(actorOverride = actor)
    }

    fun closeCrmInboxThread() {
        stopCrmInboxThreadForegroundPolling()
        crmInboxThreadJob?.cancel()
        crmInboxThreadToken++
        _crmInboxActiveConversationId.value = null
        _crmInboxActiveThread.value = null
        _crmInboxThreadLoading.value = false
        _crmInboxThreadError.value = null
        _crmInboxWindowExpiredAlert.value = null
    }

    fun loadCrmInboxThread(
        conversationId: String? = _crmInboxActiveConversationId.value,
        actorOverride: AppActor? = null,
        silent: Boolean = false
    ) {
        val cleanId = conversationId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val (actor, _) = requireCrmInboxOperatorAccess(actorOverride) ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++crmInboxThreadToken
        crmInboxThreadJob?.cancel()
        crmInboxThreadJob = viewModelScope.launch {
            if (!silent) {
                _crmInboxThreadLoading.value = true
                _crmInboxThreadError.value = null
            }
            try {
                val hostUrl = runCatching { repository.resolveEffectiveServerUrl() }
                    .getOrElse { repository.defaultServerBaseUrlSnapshot }
                val detail = repository.crmInboxService.fetchConversationThread(
                    conversationId = cleanId,
                    limit = 60,
                    clearSessionOn401 = !silent
                )
                if (crmInboxThreadToken == token &&
                    _crmInboxActiveConversationId.value == cleanId &&
                    isSessionValid(expectedGen, expectedActorId)
                ) {
                    _crmInboxActiveThread.value = detail
                    _crmInboxThreadError.value = null
                    if (detail.freeWindowOpen || detail.apiWindowOpen) {
                        _crmInboxWindowExpiredAlert.value = null
                    }
                    val latestServerMs = listOfNotNull(
                        CrmInboxContract.resolveThreadServerWatermarkMs(detail),
                        _crmInboxPage.value?.items
                            ?.firstOrNull { it.conversationId == cleanId }
                            ?.let(CrmInboxContract::resolveConversationMessageServerMs)
                    ).maxOrNull()
                    CrmPushNotificationManager.cancelConversationNotification(getApplication(), cleanId)
                    markCrmInboxConversationReadWatermark(hostUrl, expectedActorId, cleanId, latestServerMs)
                    syncCrmInboxConversationReadToServerBestEffort(
                        conversationId = cleanId,
                        serverTimestampMs = latestServerMs,
                        actor = actor,
                        expectedGen = expectedGen,
                        fallbackToNowIfMissing = crmInboxServerReadSyncedMs[cleanId] == null
                    )
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                // Domain 404 (CONVERSATION_NOT_FOUND / CONTACT_NOT_FOUND) MUST NEVER disable host CRM!
                if (crmInboxThreadToken == token &&
                    _crmInboxActiveConversationId.value == cleanId &&
                    isSessionValid(expectedGen, expectedActorId)
                ) {
                    val msg = (e as? BackendApiException)?.message ?: "Không thể tải nội dung hội thoại."
                    if (!silent || _crmInboxActiveThread.value == null) {
                        _crmInboxThreadError.value = msg
                    }
                }
            } finally {
                if (crmInboxThreadToken == token && isSessionValid(expectedGen, expectedActorId) && !silent) {
                    _crmInboxThreadLoading.value = false
                }
            }
        }
    }

    fun loadCrmLeadEmbeddedThread(careCycleId: String) {
        val cleanCycleId = careCycleId.trim()
        if (cleanCycleId.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val token = ++crmInboxEmbeddedThreadToken
        crmInboxEmbeddedThreadJob?.cancel()
        crmInboxEmbeddedThreadJob = viewModelScope.launch {
            _crmLeadEmbeddedThreadLoading.value = true
            try {
                val detail = repository.crmInboxService.fetchEmbeddedThreadByCareCycle(
                    careCycleId = cleanCycleId,
                    limit = 15,
                    clearSessionOn401 = false
                )
                if (crmInboxEmbeddedThreadToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadEmbeddedThread.value = detail
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (crmInboxEmbeddedThreadToken == token && isSessionValid(expectedGen, expectedActorId)) {
                    _crmLeadEmbeddedThreadLoading.value = false
                }
            }
        }
    }

    fun loadCrmInboxQuickRepliesIfNeeded(
        actorOverride: AppActor? = null,
        force: Boolean = false
    ) {
        val (actor, _) = requireCrmInboxOperatorAccess(actorOverride) ?: return
        if (!force && (_crmInboxQuickReplies.value.isNotEmpty() || _crmInboxQuickRepliesLoading.value)) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            _crmInboxQuickRepliesLoading.value = true
            try {
                val items = repository.crmInboxService.fetchQuickReplies(clearSessionOn401 = false)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmInboxQuickReplies.value = items
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
            } finally {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmInboxQuickRepliesLoading.value = false
                }
            }
        }
    }

    fun sendCrmInboxMessage(
        conversationId: String,
        bodyText: String,
        onSuccess: () -> Unit = {}
    ) {
        val cleanConvId = conversationId.trim()
        val sanitized = CrmInboxContract.sanitizeMessageBody(bodyText)
        if (cleanConvId.isEmpty() || sanitized.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        if (sanitized.length > CrmInboxContract.MAX_MESSAGE_BODY_CHARS) {
            showBanner("Nội dung tin nhắn tối đa 4.000 ký tự.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "inbox_msg:$cleanConvId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$cleanConvId|$sanitized", "crm_msg")
        viewModelScope.launch {
            _crmInboxSendingMessage.value = true
            try {
                val sendRes = repository.crmInboxService.sendMessage(
                    conversationId = cleanConvId,
                    rawBodyText = sanitized,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    val hostUrl = runCatching { repository.resolveEffectiveServerUrl() }
                        .getOrElse { repository.defaultServerBaseUrlSnapshot }
                    markCrmInboxConversationReadWatermark(
                        hostUrl = hostUrl,
                        actorAppUserId = expectedActorId,
                        conversationId = cleanConvId,
                        serverTimestampMs = CrmInboxContract.parseServerTimestampMillisOrNull(sendRes.message?.createdAt)
                    )
                    _crmInboxWindowExpiredAlert.value = null
                    onSuccess()
                    loadCrmInboxThread(conversationId = cleanConvId, actorOverride = actor, silent = true)
                    loadCrmInboxConversations(actorOverride = actor, silent = true)
                }
            } catch (e: BackendApiException) {
                if (isSessionValid(expectedGen, expectedActorId)) {
                    if (e.backendCode == "CRM_WINDOW_EXPIRED") {
                        _crmInboxWindowExpiredAlert.value = e.message
                        loadCrmInboxThread(conversationId = cleanConvId, actorOverride = actor, silent = true)
                    }
                    showBanner(e.message, isError = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(expectedGen, expectedActorId)) {
                    showBanner("Gửi tin nhắn thất bại. Vui lòng thử lại.", isError = true)
                }
            } finally {
                _crmInboxSendingMessage.value = false
            }
        }
    }

    fun assignCrmInboxConversation(
        conversationId: String,
        action: String, // "CLAIM" | "ASSIGN" | "REASSIGN"
        targetAppUserId: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val cleanConvId = conversationId.trim()
        if (cleanConvId.isEmpty()) return
        val (actor, access) = requireCrmInboxOperatorAccess() ?: return
        if (!access.canManageCrm) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "inbox_assign:$cleanConvId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$cleanConvId|$action|${targetAppUserId.orEmpty()}", "crm_asg")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmInboxService.assignConversation(
                    conversationId = cleanConvId,
                    action = action,
                    targetAppUserId = targetAppUserId,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    val bannerText = when (action.uppercase(Locale.ROOT)) {
                        "CLAIM" -> "Đã nhận phụ trách hội thoại."
                        "REASSIGN" -> "Đã chuyển người phụ trách${res.assignedDisplayName?.let { ": $it" }.orEmpty()}."
                        else -> "Đã giao hội thoại${res.assignedDisplayName?.let { " cho $it" }.orEmpty()}."
                    }
                    showBanner(bannerText)
                    onSuccess()
                    loadCrmInboxThread(conversationId = cleanConvId, actorOverride = actor, silent = false)
                    loadCrmInboxConversations(actorOverride = actor, silent = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể phân công hội thoại.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun resolveAndOpenCrmInboxByCareCycle(
        careCycleId: String,
        actorOverride: AppActor? = null
    ) {
        val cleanCycleId = careCycleId.trim()
        if (cleanCycleId.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess(actorOverride) ?: return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        viewModelScope.launch {
            try {
                val detail = repository.crmInboxService.fetchEmbeddedThreadByCareCycle(
                    careCycleId = cleanCycleId,
                    limit = 15,
                    clearSessionOn401 = false
                )
                if (!isSessionValid(expectedGen, expectedActorId)) return@launch
                val resolvedConvId = detail.conversation?.conversationId?.trim()?.takeIf { it.isNotEmpty() }
                if (resolvedConvId != null) {
                    openCrmInboxThread(resolvedConvId)
                } else {
                    openCrmLeadDetail(cleanCycleId)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                if (isSessionValid(expectedGen, expectedActorId)) {
                    openCrmLeadDetail(cleanCycleId)
                }
            }
        }
    }

    fun claimNextCrmInboxConversation() {
        val (actor, access) = requireCrmInboxOperatorAccess() ?: return
        if (!access.canManageCrm) return // Strictly Manager/Admin only — hidden & blocked for CRM_AGENT
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "inbox_claim_next"
        val idemKey = resolveStickyCrmIdempotencyKey(
            slot,
            "CLAIM_NEXT:${_crmInboxFilter.value.channelKind.orEmpty()}",
            "crm_next"
        )
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmInboxService.claimNextConversation(idempotencyKey = idemKey)
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    val nextConvId = res.conversationId?.trim()?.takeIf { it.isNotEmpty() }
                    loadCrmInboxConversations(actorOverride = actor, silent = true)
                    if (nextConvId != null) {
                        showBanner("Đã nhận tư vấn hội thoại.")
                        openCrmInboxThread(nextConvId)
                    } else {
                        showBanner("Hiện không có hội thoại nào đang chờ nhận.")
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể nhận tư vấn hội thoại.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun attachPhoneToCrmInboxConversation(
        conversationId: String,
        rawPhone: String,
        isSharedPhone: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val cleanConvId = conversationId.trim()
        if (cleanConvId.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        val normalized = CrmContract.normalizeVietnamPhoneOrNull(rawPhone)
        if (normalized == null) {
            showBanner("Số điện thoại Việt Nam không hợp lệ.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val slot = "inbox_phone:$cleanConvId"
        val idemKey = resolveStickyCrmIdempotencyKey(slot, "$cleanConvId|$normalized|$isSharedPhone", "crm_ph")
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmInboxService.attachPhone(
                    conversationId = cleanConvId,
                    rawPhone = normalized,
                    isSharedPhone = isSharedPhone,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    onSuccess()
                    if (res.reassignedToProtectedOwner) {
                        _crmInboxProtectedReassignBanner.value = CrmInboxContract.PROTECTED_OWNER_REASSIGNED_BANNER_VI
                        showBanner(CrmInboxContract.PROTECTED_OWNER_REASSIGNED_BANNER_VI, isError = false)
                        loadCrmInboxConversations(actorOverride = actor, silent = false)
                        if (_crmAccess.value?.canManageCrm != true) {
                            closeCrmInboxThread()
                        } else {
                            loadCrmInboxThread(conversationId = cleanConvId, actorOverride = actor, silent = true)
                        }
                    } else {
                        showBanner("Đã gắn số điện thoại ${res.phoneNormalized} vào hồ sơ.")
                        loadCrmInboxThread(conversationId = cleanConvId, actorOverride = actor, silent = false)
                        loadCrmInboxConversations(actorOverride = actor, silent = true)
                        loadCrmLeads(actorOverride = actor)
                    }
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner((e as? BackendApiException)?.message ?: "Không thể gắn số điện thoại.", isError = true)
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    fun sendCrmInboxZnsInvite(
        input: CrmInboxZnsInviteInput,
        onSuccess: (String?) -> Unit = {}
    ) {
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        val normalizedPhone = CrmContract.normalizeVietnamPhoneOrNull(input.phone)
        if (normalizedPhone == null) {
            showBanner("Hồ sơ chưa có số điện thoại hợp lệ để gửi lời mời ZNS.", isError = true)
            return
        }
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        val cleanInput = input.copy(phone = normalizedPhone)
        val slot = "inbox_zns:${cleanInput.careCycleId ?: cleanInput.contactId ?: normalizedPhone}"
        val idemKey = resolveStickyCrmIdempotencyKey(
            slot,
            "${cleanInput.careCycleId}|${cleanInput.contactId}|${cleanInput.channelAccountId}|$normalizedPhone",
            "crm_zns"
        )
        viewModelScope.launch {
            _crmMutationBusy.value = true
            try {
                val res = repository.crmInboxService.sendZnsInvite(
                    input = cleanInput,
                    idempotencyKey = idemKey
                )
                clearStickyCrmIdempotencyKey(slot)
                if (isSessionValid(expectedGen, expectedActorId)) {
                    _crmInboxWindowExpiredAlert.value = null
                    showBanner("Đã gửi lời mời ZNS qua Zalo OA.")
                    onSuccess(res.conversationId)
                    val activeConvId = _crmInboxActiveConversationId.value ?: res.conversationId
                    if (!activeConvId.isNullOrBlank() && _crmActiveHubTab.value == "inbox") {
                        openCrmInboxThread(activeConvId)
                    }
                    cleanInput.careCycleId?.takeIf { it.isNotBlank() }?.let { cid ->
                        if (_crmSelectedLeadDetail.value?.cycle?.careCycleId == cid) {
                            loadCrmLeadEmbeddedThread(cid)
                        }
                    }
                    loadCrmInboxConversations(actorOverride = actor, silent = true)
                }
            } catch (e: Exception) {
                e.rethrowIfCancelled()
                showBanner(
                    (e as? BackendApiException)?.message
                        ?: "Gửi thẻ ZNS qua Zalo OA thất bại. Vui lòng kiểm tra mẫu ZNS hoặc SĐT.",
                    isError = true
                )
            } finally {
                _crmMutationBusy.value = false
            }
        }
    }

    /**
     * Lifecycle-safe foreground polling (`6s` list / `4.5s` active thread).
     * Bound via `DisposableEffect(lifecycleOwner)` to run ONLY while screen is composed AND `Lifecycle.State.RESUMED`,
     * stopping immediately on `ON_PAUSE` / `ON_STOP` / unmount (`0` background battery drain).
     */
    fun startCrmInboxListForegroundPolling() {
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        if (crmInboxListPollJob?.isActive == true) return
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        crmInboxListPollJob = viewModelScope.launch {
            while (true) {
                delay(crmInboxListPollIntervalMs.coerceAtLeast(500L))
                if (!isSessionValid(expectedGen, expectedActorId)) break
                if (_crmActiveHubTab.value != "inbox" || _crmInboxActiveConversationId.value != null) continue
                loadCrmInboxConversations(actorOverride = actor, silent = true)
            }
        }
    }

    fun stopCrmInboxListForegroundPolling() {
        crmInboxListPollJob?.cancel()
        crmInboxListPollJob = null
    }

    fun startCrmInboxThreadForegroundPolling(conversationId: String) {
        val cleanId = conversationId.trim()
        if (cleanId.isEmpty()) return
        val (actor, _) = requireCrmInboxOperatorAccess() ?: return
        crmInboxThreadPollJob?.cancel()
        val expectedGen = bindActorGeneration(actor)
        val expectedActorId = actor.appUserId
        crmInboxThreadPollJob = viewModelScope.launch {
            while (true) {
                delay(crmInboxThreadPollIntervalMs.coerceAtLeast(500L))
                if (!isSessionValid(expectedGen, expectedActorId)) break
                if (_crmInboxActiveConversationId.value != cleanId) break
                loadCrmInboxThread(conversationId = cleanId, actorOverride = actor, silent = true)
            }
        }
    }

    fun stopCrmInboxThreadForegroundPolling() {
        crmInboxThreadPollJob?.cancel()
        crmInboxThreadPollJob = null
    }

    companion object {
        internal const val BANNER_AUTO_DISMISS_MS = 3_000L
        internal const val LEAVE_INBOX_PAGE_SIZE = 50
    }
}
