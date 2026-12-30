package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AppActor
import com.example.data.AttendanceAreaTab
import com.example.data.AttendanceContract
import com.example.data.AttendanceEntity
import com.example.data.AttendanceExplanationApprovalInboxProjection
import com.example.data.AttendanceExplanationContract
import com.example.data.AttendanceExplanationDayEvaluationProjection
import com.example.data.AttendanceExplanationDaySlotEvaluationProjection
import com.example.data.AttendanceExplanationItemProjection
import com.example.data.AttendanceMyExplanationsOverviewProjection
import com.example.data.AttendanceOutboxStatus
import com.example.data.AttendanceSlotCheckinItemProjection
import com.example.data.AttendanceTimeContract
import com.example.data.AttendanceTimeSource
import com.example.data.CapturedAttendanceTime
import com.example.data.DirectEntryContract
import com.example.data.LeaveApprovalInboxProjection
import com.example.data.LeaveContract
import com.example.data.LeaveDraftDayInput
import com.example.data.LeaveEmployeeHistoryProjection
import com.example.data.LeaveEmployeeHistoryTarget
import com.example.data.LeaveMeSummaryProjection
import com.example.data.LeaveRequestProjection
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpIsoDateUtils
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpWeekStripDateSelector
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.components.hrpPressableScale
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class AttendancePermissionSnapshot(
    val hasFineLocation: Boolean,
    val hasCoarseLocation: Boolean,
    val hasCamera: Boolean,
    val isLocationServiceEnabled: Boolean
) {
    val hasAnyLocation: Boolean get() = hasFineLocation || hasCoarseLocation
    val isApproximateOnly: Boolean get() = hasCoarseLocation && !hasFineLocation
}

data class AttendancePermissionRecoveryUiState(
    val title: String,
    val message: String,
    val showRequestPermissionButton: Boolean,
    val showEnableGpsButton: Boolean,
    val showOpenSettingsButton: Boolean
)

object AttendancePermissionContract {
    fun readSnapshot(context: Context): AttendancePermissionSnapshot {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = lm == null || LocationManagerCompat.isLocationEnabled(lm)
        return AttendancePermissionSnapshot(
            hasFineLocation = hasFine,
            hasCoarseLocation = hasCoarse,
            hasCamera = hasCamera,
            isLocationServiceEnabled = gpsEnabled
        )
    }

    fun collectMissingRuntimePermissions(snapshot: AttendancePermissionSnapshot): List<String> {
        val missing = mutableListOf<String>()
        if (!snapshot.hasFineLocation) {
            missing.add(Manifest.permission.ACCESS_FINE_LOCATION)
            missing.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (!snapshot.hasCamera) {
            missing.add(Manifest.permission.CAMERA)
        }
        return missing.distinct()
    }

    fun resolveRecoveryUiState(snapshot: AttendancePermissionSnapshot): AttendancePermissionRecoveryUiState? {
        if (snapshot.hasFineLocation && snapshot.hasCamera && snapshot.isLocationServiceEnabled) {
            return null
        }
        val missingPermissions = collectMissingRuntimePermissions(snapshot).isNotEmpty()
        val issues = mutableListOf<String>()
        if (!snapshot.hasAnyLocation) {
            issues.add("chưa cấp quyền Vị trí GPS")
        } else if (snapshot.isApproximateOnly) {
            issues.add("chỉ mới cấp vị trí gần đúng (cần vị trí chính xác để chấm công)")
        }
        if (!snapshot.hasCamera) {
            issues.add("chưa cấp quyền Camera để chụp ảnh xác thực")
        }
        if (!snapshot.isLocationServiceEnabled) {
            issues.add("định vị GPS trên máy đang tắt")
        }
        val title = when {
            !snapshot.isLocationServiceEnabled && !missingPermissions -> "Hãy bật định vị (GPS) trên máy"
            !snapshot.hasAnyLocation && !snapshot.hasCamera -> "Cần quyền GPS & Camera để chấm công"
            !snapshot.hasAnyLocation || snapshot.isApproximateOnly -> "Cần quyền Vị trí GPS chính xác"
            !snapshot.hasCamera -> "Cần quyền Camera để chụp ảnh chấm công"
            else -> "Hoàn tất quyền chấm công"
        }
        return AttendancePermissionRecoveryUiState(
            title = title,
            message = "Hiện tại ${issues.joinToString("; ")}. Vui lòng cấp quyền hoặc bật GPS rồi quay lại màn hình này.",
            showRequestPermissionButton = missingPermissions,
            showEnableGpsButton = !snapshot.isLocationServiceEnabled,
            showOpenSettingsButton = missingPermissions
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    onBackToDashboard: () -> Unit,
    onSubmitAttendanceAction: ((photoFile: File, photoUri: String, note: String, capturedTime: CapturedAttendanceTime?) -> Unit)? = null,
    onRetryOutboxAction: (() -> Unit)? = null,
    permissionSnapshotOverride: AttendancePermissionSnapshot? = null,
    onRequestPermissionsOverride: ((Array<String>) -> Unit)? = null
) {
    BackHandler(onBack = onBackToDashboard)

    val gpsSnapshot by viewModel.gpsSnapshot.collectAsStateWithLifecycle()
    val gpsLoading by viewModel.gpsLoading.collectAsStateWithLifecycle()
    val gpsError by viewModel.gpsError.collectAsStateWithLifecycle()
    val submitting by viewModel.submittingAttendance.collectAsStateWithLifecycle()
    val timeAnchorState by viewModel.timeAnchorState.collectAsStateWithLifecycle()
    val allRecords by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeAttendanceTab.collectAsStateWithLifecycle()
    val myLeaveSummary by viewModel.myLeaveSummary.collectAsStateWithLifecycle()
    val myLeaveLoading by viewModel.myLeaveLoading.collectAsStateWithLifecycle()
    val leaveInboxLoading by viewModel.leaveInboxLoading.collectAsStateWithLifecycle()
    val myLeaveErrorCode by viewModel.myLeaveErrorCode.collectAsStateWithLifecycle()
    val myExplanationsOverview by viewModel.myExplanationsOverview.collectAsStateWithLifecycle()
    val myExplanationsLoading by viewModel.myExplanationsLoading.collectAsStateWithLifecycle()
    val myExplanationsErrorCode by viewModel.myExplanationsErrorCode.collectAsStateWithLifecycle()
    val explanationApprovalInbox by viewModel.explanationApprovalInbox.collectAsStateWithLifecycle()
    val explanationInboxLoading by viewModel.explanationInboxLoading.collectAsStateWithLifecycle()
    val explanationInboxErrorCode by viewModel.explanationInboxErrorCode.collectAsStateWithLifecycle()

    val visibleTabs = remember(
        myLeaveSummary?.authority,
        myLeaveErrorCode,
        myExplanationsOverview?.viewer,
        explanationApprovalInbox?.viewer,
        myExplanationsErrorCode,
        explanationInboxErrorCode
    ) {
        LeaveContract.resolveVisibleAttendanceTabs(
            authority = myLeaveSummary?.authority,
            errorCode = myLeaveErrorCode,
            explanationViewer = myExplanationsOverview?.viewer,
            explanationInboxViewer = explanationApprovalInbox?.viewer,
            explanationErrorCode = myExplanationsErrorCode,
            explanationInboxErrorCode = explanationInboxErrorCode
        )
    }
    val effectiveTab = remember(activeTab, visibleTabs) {
        if (activeTab in visibleTabs) activeTab else AttendanceAreaTab.CHECK_IN
    }

    val attendanceRecords = remember(allRecords, actor.appUserId) {
        allRecords.filter { it.appUserId == actor.appUserId }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    var clockTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRobolectric) {
        if (!isRobolectric) {
            while (true) {
                delay(1000L)
                clockTick++
            }
        }
    }

    var note by remember { mutableStateOf("") }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var capturedPhotoFile by remember { mutableStateOf<File?>(null) }
    var capturedPhotoUri by remember { mutableStateOf<String?>(null) }
    var capturedPhotoTime by remember { mutableStateOf<CapturedAttendanceTime?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var selectedRecordDetail by remember { mutableStateOf<AttendanceEntity?>(null) }
    var pendingLaunchCameraAfterPermission by remember { mutableStateOf(false) }
    var hasAutoPromptedPermissions by rememberSaveable { mutableStateOf(false) }
    var permissionStateRevision by remember { mutableIntStateOf(0) }
    val rawSelectedHistoryDateIso by viewModel.selectedAttendanceHistoryDateIso.collectAsStateWithLifecycle()

    val permissionSnapshot = remember(context, permissionStateRevision, permissionSnapshotOverride) {
        permissionSnapshotOverride ?: AttendancePermissionContract.readSnapshot(context)
    }
    val permissionRecoveryState = remember(permissionSnapshot) {
        AttendancePermissionContract.resolveRecoveryUiState(permissionSnapshot)
    }

    val todayDateStr = remember(actor.appUserId, timeAnchorState.hasValidAnchor, timeAnchorState.serverTimeIso) {
        viewModel.resolveReferenceTodayIsoHcm(actor.appUserId)
    }
    val selectedHistoryDateIso = remember(rawSelectedHistoryDateIso, todayDateStr) {
        val clean = rawSelectedHistoryDateIso.trim()
        if (HrpIsoDateUtils.isValidIsoDate(clean) && clean <= todayDateStr) clean else todayDateStr
    }
    val liveClockText = remember(
        actor.appUserId,
        timeAnchorState.hasValidAnchor,
        timeAnchorState.serverTimeIso,
        clockTick
    ) {
        val snap = viewModel.snapshotAttendanceCaptureTime(actor.appUserId)
        val isoNow = snap?.clientCapturedAtIso
            ?: AttendanceTimeContract.formatEpochMillisInHcmIso(System.currentTimeMillis())
        val formatted = formatIsoToVietnamDateTime(isoNow)
        if (formatted.length >= 19) formatted.substring(11, 19) else "00:00:00"
    }
    val todayRecords = remember(attendanceRecords, todayDateStr) {
        attendanceRecords.filter { record ->
            val effectiveDate = record.serverBusinessDate ?: record.clientCapturedAtIso.take(10)
            effectiveDate == todayDateStr
        }
    }
    val syncedTodayRecords = remember(todayRecords) {
        todayRecords.filter { it.syncStatus == AttendanceOutboxStatus.SYNCED }
    }
    val historyMarkedDates = remember(attendanceRecords) {
        attendanceRecords.mapNotNull { record ->
            val d = (record.serverBusinessDate ?: record.clientCapturedAtIso.take(10)).trim()
            d.takeIf { HrpIsoDateUtils.isValidIsoDate(it) }
        }.toSet()
    }
    val filteredAttendanceRecords = remember(attendanceRecords, selectedHistoryDateIso) {
        attendanceRecords.filter { record ->
            val effectiveDate = (record.serverBusinessDate ?: record.clientCapturedAtIso.take(10)).trim()
            effectiveDate == selectedHistoryDateIso
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCaptureFile
        val uri = pendingCaptureUri
        if (success && file != null && file.exists() && file.length() > 0 && uri != null) {
            // Freeze capture time immediately upon camera return using BI server anchor + elapsedRealtime (or unverified fallback)
            capturedPhotoTime = viewModel.snapshotAttendanceCaptureTime(actor.appUserId)
            capturedPhotoFile = file
            capturedPhotoUri = uri.toString()
            captureError = null
        } else {
            file?.delete()
            capturedPhotoTime = null
            captureError = "Chưa chụp được ảnh xác thực từ camera thiết bị."
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val shouldLaunchCamera = pendingLaunchCameraAfterPermission
        pendingLaunchCameraAfterPermission = false
        val requestedLocation = permissions.containsKey(Manifest.permission.ACCESS_FINE_LOCATION) ||
            permissions.containsKey(Manifest.permission.ACCESS_COARSE_LOCATION)
        val requestedCamera = permissions.containsKey(Manifest.permission.CAMERA)
        val hasFine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val hasCoarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val hasLocation = hasFine || hasCoarse
        val hasCamera = permissions[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        permissionStateRevision++

        if (requestedLocation) {
            if (hasLocation) {
                if (hasFine) {
                    captureError = null
                }
                viewModel.fetchCurrentGpsLocation()
            } else {
                captureError = "Vui lòng cấp quyền Vị trí GPS thực tế để thực hiện chấm công."
            }
        }
        if (shouldLaunchCamera) {
            if (hasCamera) {
                viewModel.syncAttendanceTimeAnchor(actor = actor, force = false)
                val pair = createPersistentCaptureFileAndUri(context)
                pendingCaptureFile = pair.first
                pendingCaptureUri = pair.second
                takePictureLauncher.launch(pair.second)
            } else {
                captureError = "Vui lòng cấp quyền Camera để chụp ảnh chấm công thực tế."
            }
        } else if (requestedCamera && !hasCamera && captureError == null) {
            captureError = "Vui lòng cấp quyền Camera để chụp ảnh chấm công thực tế."
        }
    }

    fun launchRuntimePermissions(missing: Array<String>, openCameraAfter: Boolean) {
        if (missing.isEmpty()) return
        pendingLaunchCameraAfterPermission = openCameraAfter
        if (onRequestPermissionsOverride != null) {
            onRequestPermissionsOverride(missing)
        } else {
            runCatching { permissionsLauncher.launch(missing) }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, actor.appUserId) {
        var sawPause = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> sawPause = true
                Lifecycle.Event.ON_RESUME -> {
                    if (sawPause) {
                        sawPause = false
                        permissionStateRevision++
                        val refreshed = permissionSnapshotOverride ?: AttendancePermissionContract.readSnapshot(context)
                        if (refreshed.hasAnyLocation && refreshed.isLocationServiceEnabled) {
                            if (captureError?.contains("GPS", ignoreCase = true) == true) {
                                captureError = null
                            }
                            viewModel.fetchCurrentGpsLocation()
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. Refresh server time anchor, server attendance history & leave/explanation authority whenever Attendance screen is opened,
    //    proactively request missing GPS/Camera permissions ONCE, and fetch GPS if already granted.
    LaunchedEffect(actor.appUserId, effectiveTab) {
        viewModel.ensureAttendanceInitialLoaded(actor = actor, forceTimeAnchor = false)
        if (effectiveTab == AttendanceAreaTab.CHECK_IN) {
            val currentSnapshot = permissionSnapshotOverride ?: AttendancePermissionContract.readSnapshot(context)
            if (currentSnapshot.hasAnyLocation && currentSnapshot.isLocationServiceEnabled) {
                viewModel.fetchCurrentGpsLocation()
            }
            if (!hasAutoPromptedPermissions && (!isRobolectric || onRequestPermissionsOverride != null)) {
                val missing = AttendancePermissionContract.collectMissingRuntimePermissions(currentSnapshot)
                if (missing.isNotEmpty()) {
                    hasAutoPromptedPermissions = true
                    launchRuntimePermissions(missing.toTypedArray(), openCameraAfter = false)
                }
            }
        }
    }

    // 2. Proactively refresh server time anchor when approaching expiration (`isExpiringSoon`)
    LaunchedEffect(actor.appUserId, timeAnchorState.expiresAtIso, timeAnchorState.hasValidAnchor) {
        if (timeAnchorState.hasValidAnchor) {
            val waitMs = viewModel.millisUntilTimeAnchorRefresh(actor.appUserId)
            if (waitMs != null) {
                if (waitMs > 0L) {
                    delay(waitMs)
                }
                viewModel.syncAttendanceTimeAnchor(actor = actor, force = false)
            }
        }
    }

    fun startOneTapGpsAndCameraFlow() {
        captureError = null
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCamera && hasFine) {
            viewModel.syncAttendanceTimeAnchor(actor = actor, force = false)
            viewModel.fetchCurrentGpsLocation()
            val pair = createPersistentCaptureFileAndUri(context)
            pendingCaptureFile = pair.first
            pendingCaptureUri = pair.second
            takePictureLauncher.launch(pair.second)
        } else {
            launchRuntimePermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.CAMERA
                ),
                openCameraAfter = true
            )
        }
    }

    val retryableCount = remember(attendanceRecords, submitting) {
        attendanceRecords.count {
            it.syncStatus == AttendanceOutboxStatus.QUEUED ||
                it.syncStatus == AttendanceOutboxStatus.RETRYABLE_ERROR ||
                (!submitting && it.syncStatus == AttendanceOutboxStatus.SYNCING)
        }
    }

    val isAttendanceRefreshing = when (effectiveTab) {
        AttendanceAreaTab.CHECK_IN -> timeAnchorState.syncing
        AttendanceAreaTab.EXPLANATION -> myExplanationsLoading
        AttendanceAreaTab.LEAVE_REQUEST -> myLeaveLoading
        AttendanceAreaTab.EXPLANATION_APPROVAL -> explanationInboxLoading
        AttendanceAreaTab.LEAVE_APPROVAL -> leaveInboxLoading
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AttendanceAreaTopTabBar(
            tabs = visibleTabs,
            selectedTab = effectiveTab,
            onSelectTab = { viewModel.selectAttendanceTab(it) }
        )

        PullToRefreshBox(
            isRefreshing = isAttendanceRefreshing,
            onRefresh = {
                when (effectiveTab) {
                    AttendanceAreaTab.CHECK_IN -> {
                        viewModel.syncAttendanceTimeAnchor(actor = actor, force = true)
                        viewModel.syncAttendanceHistoryFromServer(actor = actor)
                        viewModel.refreshMyLeaveSummary()
                        viewModel.refreshMyAttendanceExplanations()
                    }
                    AttendanceAreaTab.EXPLANATION -> {
                        viewModel.refreshMyAttendanceExplanations()
                    }
                    AttendanceAreaTab.LEAVE_REQUEST -> {
                        viewModel.refreshMyLeaveSummary()
                    }
                    AttendanceAreaTab.EXPLANATION_APPROVAL -> {
                        viewModel.refreshExplanationApprovalInbox()
                    }
                    AttendanceAreaTab.LEAVE_APPROVAL -> {
                        viewModel.refreshLeaveApprovalInbox()
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
        when (effectiveTab) {
            AttendanceAreaTab.CHECK_IN -> {
                val cameraButtonInteraction = remember { MutableInteractionSource() }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("attendance_lazy_column"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ghi nhận Chấm công",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = formatVietnameseWeekdayAndDate(todayDateStr),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = HrpDesignTokens.RadiusCard)
                                    .padding(vertical = 10.dp, horizontal = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = liveClockText,
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.displaySmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("attendance_live_digital_clock")
                                )
                                val latestSummary = when {
                                    syncedTodayRecords.isNotEmpty() -> {
                                        val latest = syncedTodayRecords.first()
                                        val displayIso = latest.serverCapturedAtIso ?: latest.clientCapturedAtIso
                                        val displayTimeVi = formatIsoToVietnamDateTime(displayIso).drop(11).take(8)
                                        "Lượt xác nhận gần nhất lúc $displayTimeVi"
                                    }
                                    todayRecords.isNotEmpty() ->
                                        "Đang chờ đồng bộ ${todayRecords.size} lượt hôm nay"
                                    else ->
                                        "Sẵn sàng ghi nhận lượt chấm công mới"
                                }
                                Text(
                                    text = latestSummary,
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            val anchorTint = when {
                                timeAnchorState.hasValidAnchor -> SemanticColors.SuccessLight
                                timeAnchorState.syncing -> MaterialTheme.colorScheme.primary
                                else -> SemanticColors.WarningLight
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("attendance_time_anchor_banner"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            timeAnchorState.hasValidAnchor -> Icons.Default.Verified
                                            timeAnchorState.syncing -> Icons.Default.AccessTime
                                            else -> Icons.Default.WarningAmber
                                        },
                                        contentDescription = null,
                                        tint = anchorTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = when {
                                                timeAnchorState.hasValidAnchor ->
                                                    "Giờ chuẩn máy chủ đã xác thực"
                                                timeAnchorState.syncing ->
                                                    "Đang đồng bộ giờ chuẩn..."
                                                else ->
                                                    AttendanceContract.MSG_DEVICE_TIME_UNVERIFIED
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = anchorTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val anchorSub = when {
                                            timeAnchorState.hasValidAnchor -> {
                                                val expiresVi = timeAnchorState.expiresAtIso
                                                    ?.let { formatIsoToVietnamDateTime(it).drop(11).take(5) }
                                                    ?: "--"
                                                "Đối chiếu chuẩn đến $expiresVi"
                                            }
                                            timeAnchorState.syncing -> "Đang kết nối máy chủ"
                                            else -> timeAnchorState.lastSyncError ?: "Sẽ lưu an toàn vào hàng đợi"
                                        }
                                        Text(
                                            text = anchorSub,
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        HrpHaptics.tick(haptic)
                                        viewModel.syncAttendanceTimeAnchor(actor = actor, force = true)
                                        viewModel.syncAttendanceHistoryFromServer(actor = actor)
                                    },
                                    enabled = !timeAnchorState.syncing,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("refresh_time_anchor_button")
                                ) {
                                    if (timeAnchorState.syncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Làm mới mốc giờ máy chủ",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (gpsSnapshot != null) Icons.Default.GpsFixed else Icons.Default.MyLocation,
                                        contentDescription = "GPS",
                                        tint = if (gpsSnapshot != null) SemanticColors.SuccessLight else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = when {
                                                gpsLoading -> "Đang định vị GPS..."
                                                gpsSnapshot != null -> "GPS: %.5f, %.5f (±%.0fm)".format(
                                                    Locale.US,
                                                    gpsSnapshot!!.latitude,
                                                    gpsSnapshot!!.longitude,
                                                    gpsSnapshot!!.accuracyMeters
                                                )
                                                else -> "Chưa có tọa độ GPS thực tế"
                                            },
                                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = gpsSnapshot?.addressHint
                                                ?: gpsError
                                                ?: "Bật GPS thiết bị và chụp ảnh thật từ camera",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (gpsError != null && gpsSnapshot == null) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        HrpHaptics.tick(haptic)
                                        val latestSnap = permissionSnapshotOverride ?: AttendancePermissionContract.readSnapshot(context)
                                        if (latestSnap.hasFineLocation || latestSnap.hasCoarseLocation) {
                                            viewModel.fetchCurrentGpsLocation()
                                            if (latestSnap.isApproximateOnly) {
                                                launchRuntimePermissions(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                                    ),
                                                    openCameraAfter = false
                                                )
                                            }
                                        } else {
                                            launchRuntimePermissions(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                ),
                                                openCameraAfter = false
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("refresh_gps_button")
                                ) {
                                    if (gpsLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Làm mới GPS",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            permissionRecoveryState?.let { recovery ->
                                if (!isRobolectric || permissionSnapshotOverride != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SemanticColors.WarningBg,
                                        border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("attendance_permission_recovery_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.WarningAmber,
                                                    contentDescription = null,
                                                    tint = SemanticColors.WarningText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = recovery.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SemanticColors.WarningText
                                                )
                                            }
                                            Text(
                                                text = recovery.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.WarningText
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (recovery.showRequestPermissionButton) {
                                                    Button(
                                                        onClick = {
                                                            val missing = AttendancePermissionContract
                                                                .collectMissingRuntimePermissions(permissionSnapshot)
                                                            launchRuntimePermissions(
                                                                missing.toTypedArray(),
                                                                openCameraAfter = false
                                                            )
                                                        },
                                                        modifier = Modifier.testTag("attendance_request_permission_button")
                                                    ) {
                                                        Text("Cấp quyền ngay", maxLines = 1)
                                                    }
                                                }
                                                if (recovery.showEnableGpsButton) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            runCatching {
                                                                context.startActivity(
                                                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("attendance_open_gps_settings_button")
                                                    ) {
                                                        Text("Bật GPS", maxLines = 1)
                                                    }
                                                }
                                                if (recovery.showOpenSettingsButton) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            runCatching {
                                                                context.startActivity(
                                                                    Intent(
                                                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                                        Uri.fromParts("package", context.packageName, null)
                                                                    )
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier.testTag("attendance_open_app_settings_button")
                                                    ) {
                                                        Text("Mở Cài đặt", maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            captureError?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SemanticColors.ErrorBg,
                                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (capturedPhotoFile == null || capturedPhotoUri == null) {
                                Button(
                                    onClick = {
                                        HrpHaptics.tick(haptic)
                                        startOneTapGpsAndCameraFlow()
                                    },
                                    interactionSource = cameraButtonInteraction,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .hrpPressableScale(interactionSource = cameraButtonInteraction)
                                        .testTag("primary_checkin_camera_button")
                                ) {
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val maxLabelWidth = (this.maxWidth - 88.dp).coerceAtLeast(120.dp)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoCamera,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .testTag("primary_checkin_camera_icon")
                                                )
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier
                                                    .widthIn(max = maxLabelWidth)
                                                    .testTag("primary_checkin_camera_label")
                                            ) {
                                                Text(
                                                    text = "CHẤM CÔNG NGAY",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "Hôm nay: ${syncedTodayRecords.size} lượt",
                                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                val isServerAnchoredPreview =
                                    capturedPhotoTime?.timeSource == AttendanceTimeSource.SERVER_ANCHORED
                                val previewAccent = if (isServerAnchoredPreview) {
                                    SemanticColors.SuccessLight
                                } else {
                                    SemanticColors.WarningLight
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .hrpMutedTile(cornerRadius = 12.dp)
                                        .border(
                                            width = 1.dp,
                                            color = previewAccent.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = capturedPhotoUri,
                                            contentDescription = "Ảnh chấm công vừa chụp",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isServerAnchoredPreview) {
                                                        Icons.Default.Verified
                                                    } else {
                                                        Icons.Default.WarningAmber
                                                    },
                                                    contentDescription = null,
                                                    tint = previewAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (isServerAnchoredPreview) {
                                                        "Đã khóa mốc giờ chụp"
                                                    } else {
                                                        AttendanceContract.MSG_DEVICE_TIME_UNVERIFIED
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = previewAccent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            capturedPhotoTime?.let { frozen ->
                                                Text(
                                                    text = "Lúc ${frozen.clientCapturedAtIso.take(19).replace('T', ' ')}",
                                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                    color = SemanticColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        HrpHaptics.tick(haptic)
                                                        startOneTapGpsAndCameraFlow()
                                                    }
                                                    .testTag("retake_attendance_photo_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PhotoCamera,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Chụp lại ảnh",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                HrpHaptics.tick(haptic)
                                                capturedPhotoFile = null
                                                capturedPhotoUri = null
                                                capturedPhotoTime = null
                                                note = ""
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .align(Alignment.Top)
                                                .testTag("discard_attendance_photo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Hủy ảnh vừa chụp",
                                                tint = SemanticColors.TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = note,
                                        onValueChange = { note = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        placeholder = {
                                            Text(
                                                text = "Ghi chú chấm công (tùy chọn)...",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("attendance_note_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        val file = capturedPhotoFile ?: return@Button
                                        val uriStr = capturedPhotoUri ?: return@Button
                                        val frozenTime = capturedPhotoTime
                                        if (gpsSnapshot == null) {
                                            captureError = "Chưa có tọa độ GPS thực tế. Vui lòng bấm làm mới GPS."
                                            return@Button
                                        }
                                        HrpHaptics.tick(haptic)
                                        if (onSubmitAttendanceAction != null) {
                                            onSubmitAttendanceAction.invoke(file, uriStr, note, frozenTime)
                                        } else {
                                            viewModel.submitAttendanceCheckIn(file, uriStr, note, frozenTime)
                                        }
                                        capturedPhotoFile = null
                                        capturedPhotoUri = null
                                        capturedPhotoTime = null
                                        note = ""
                                    },
                                    enabled = !submitting && gpsSnapshot != null,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = previewAccent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("send_attendance_to_backend_button")
                                ) {
                                    if (submitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Đang gửi chấm công lên máy chủ...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Ghi nhận chấm công",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nhật ký chấm công (${filteredAttendanceRecords.size})",
                                    style = MaterialTheme.typography.titleMedium.tabularNums(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (retryableCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        HrpHaptics.tick(haptic)
                                        if (onRetryOutboxAction != null) {
                                            onRetryOutboxAction.invoke()
                                        } else {
                                            viewModel.retryAttendanceOutbox()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("retry_attendance_outbox_button")
                                ) {
                                    Text("Đồng bộ ($retryableCount)", style = MaterialTheme.typography.labelMedium.tabularNums())
                                }
                            }
                        }
                    }

                    item {
                        HrpWeekStripDateSelector(
                            selectedDateIso = selectedHistoryDateIso,
                            todayIso = todayDateStr,
                            onSelectDate = { pickedIso ->
                                viewModel.selectAttendanceHistoryDate(pickedIso, actor)
                            },
                            allowFutureDates = false,
                            showAllOption = false,
                            showTodayChip = false,
                            allDatesSelected = false,
                            markedDates = historyMarkedDates,
                            tagPrefix = "checkin_history_week_strip"
                        )
                    }

                    if (filteredAttendanceRecords.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpCardSurface()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "Chưa có nhật ký chấm công trong ngày ${LeaveContract.formatIsoDateVi(selectedHistoryDateIso)}.",
                                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredAttendanceRecords, key = { _, item -> item.id }) { _, item ->
                            AttendanceHistoryCard(
                                record = item,
                                serverSequenceInDay = item.serverSequenceInDay,
                                expanded = selectedRecordDetail?.id == item.id,
                                onClick = {
                                    selectedRecordDetail = if (selectedRecordDetail?.id == item.id) null else item
                                },
                                onRetryCaptureClick = {
                                    startOneTapGpsAndCameraFlow()
                                }
                            )
                        }
                    }
                }
            }
            AttendanceAreaTab.EXPLANATION -> {
                AttendanceExplanationTabContent(
                    actor = actor,
                    viewModel = viewModel
                )
            }
            AttendanceAreaTab.LEAVE_REQUEST -> {
                LeaveRequestTabContent(
                    actor = actor,
                    viewModel = viewModel
                )
            }
            AttendanceAreaTab.EXPLANATION_APPROVAL -> {
                AttendanceExplanationApprovalTabContent(
                    actor = actor,
                    viewModel = viewModel
                )
            }
            AttendanceAreaTab.LEAVE_APPROVAL -> {
                LeaveApprovalTabContent(
                    actor = actor,
                    viewModel = viewModel
                )
            }
        }
        }
    }
}

@Composable
internal fun AttendanceHistoryCard(
    record: AttendanceEntity,
    serverSequenceInDay: Int?,
    expanded: Boolean,
    onClick: () -> Unit,
    onRetryCaptureClick: (() -> Unit)? = null
) {
    val effectiveTimeSource = record.serverTimeSource ?: record.timeSource
    val isDeviceClockUnverified = effectiveTimeSource == AttendanceTimeSource.DEVICE_CLOCK_UNVERIFIED
    val displayStatusMessage = remember(
        record.syncStatus,
        record.backendErrorCode,
        record.httpStatusCode,
        record.statusMessage
    ) {
        AttendanceContract.resolveDisplayStatusMessage(
            syncStatus = record.syncStatus,
            backendErrorCode = record.backendErrorCode,
            httpStatusCode = record.httpStatusCode,
            rawStatusMessage = record.statusMessage
        )
    }

    val statusColor = when (record.syncStatus) {
        AttendanceOutboxStatus.SYNCED -> SemanticColors.SuccessLight
        AttendanceOutboxStatus.QUEUED,
        AttendanceOutboxStatus.SYNCING,
        AttendanceOutboxStatus.RETRYABLE_ERROR -> SemanticColors.WarningLight
        else -> SemanticColors.ErrorLight
    }
    val statusIcon = when (record.syncStatus) {
        AttendanceOutboxStatus.SYNCED -> Icons.Default.CloudDone
        AttendanceOutboxStatus.QUEUED,
        AttendanceOutboxStatus.SYNCING,
        AttendanceOutboxStatus.RETRYABLE_ERROR -> Icons.Default.CloudUpload
        AttendanceOutboxStatus.BACKEND_NOT_AVAILABLE -> Icons.Default.CloudOff
        else -> Icons.Default.ErrorOutline
    }
    val badgeLabel = when {
        record.syncStatus == AttendanceOutboxStatus.SYNCED && serverSequenceInDay != null ->
            "Lần #$serverSequenceInDay trong ngày"
        record.syncStatus == AttendanceOutboxStatus.SYNCED ->
            "Đã chấm công"
        record.syncStatus == AttendanceOutboxStatus.QUEUED ->
            "Đang chờ đồng bộ"
        record.syncStatus == AttendanceOutboxStatus.SYNCING ->
            "Đang gửi..."
        record.syncStatus == AttendanceOutboxStatus.RETRYABLE_ERROR ->
            "Chờ tự động thử lại"
        record.syncStatus == AttendanceOutboxStatus.BACKEND_NOT_AVAILABLE ->
            "Chưa bật trên máy chủ"
        record.syncStatus == AttendanceOutboxStatus.AUTH_REQUIRED ->
            "Cần đăng nhập lại"
        record.syncStatus == AttendanceOutboxStatus.DENIED ->
            "Chưa đủ quyền"
        else ->
            "Chưa thành công"
    }
    val expandedStatusTitle = when (record.syncStatus) {
        AttendanceOutboxStatus.SYNCED -> "Đã xác nhận"
        AttendanceOutboxStatus.QUEUED -> "Đang chờ đồng bộ"
        AttendanceOutboxStatus.SYNCING -> "Đang gửi lên máy chủ"
        AttendanceOutboxStatus.RETRYABLE_ERROR -> "Đang chờ tự động gửi lại"
        AttendanceOutboxStatus.BACKEND_NOT_AVAILABLE -> "Chưa bật trên máy chủ"
        AttendanceOutboxStatus.AUTH_REQUIRED -> "Cần đăng nhập lại"
        AttendanceOutboxStatus.DENIED -> "Chưa đủ quyền"
        else -> "Chưa thành công — vui lòng thử lại"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = record.photoUri,
                contentDescription = "Ảnh chấm công",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SemanticColors.SurfaceSubtle)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HrpStatusBadge(
                        text = badgeLabel,
                        containerColor = statusColor.copy(alpha = 0.14f),
                        contentColor = statusColor,
                        borderColor = statusColor.copy(alpha = 0.25f)
                    )
                    Text(
                        text = record.clientCapturedAtIso.take(19).replace('T', ' '),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Text(
                    text = record.userDisplayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    val locationSummary = if (
                        record.photoFilePath.isBlank() &&
                        record.latitude == 0.0 &&
                        record.longitude == 0.0 &&
                        record.accuracyMeters == 0f
                    ) {
                        record.addressHint.ifBlank { "Đã ghi nhận trên máy chủ" }
                    } else {
                        "%.5f, %.5f (±%.1fm)".format(
                            Locale.US,
                            record.latitude,
                            record.longitude,
                            record.accuracyMeters
                        )
                    }
                    Text(
                        text = locationSummary,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = displayStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Honest time-source display: never display DEVICE_CLOCK_UNVERIFIED as server-verified time
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isDeviceClockUnverified) {
                            Icons.Default.WarningAmber
                        } else {
                            Icons.Default.Verified
                        },
                        contentDescription = null,
                        tint = if (isDeviceClockUnverified) {
                            SemanticColors.WarningLight
                        } else {
                            SemanticColors.SuccessLight
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isDeviceClockUnverified) {
                            AttendanceContract.MSG_DEVICE_TIME_UNVERIFIED
                        } else {
                            "Giờ đối chiếu máy chủ"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDeviceClockUnverified) {
                            SemanticColors.WarningLight
                        } else {
                            SemanticColors.SuccessLight
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (record.syncStatus == AttendanceOutboxStatus.REJECTED && onRetryCaptureClick != null) {
                    OutlinedButton(
                        onClick = onRetryCaptureClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .heightIn(min = 34.dp)
                            .testTag("retry_checkin_card_button_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Chụp lại & Thử lại",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Chi tiết lượt chấm công ($expandedStatusTitle):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isDeviceClockUnverified) {
                        "• Nguồn thời gian: ${AttendanceContract.MSG_DEVICE_TIME_UNVERIFIED}"
                    } else {
                        "• Nguồn thời gian: Giờ chuẩn máy chủ xác thực"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• Thời điểm chụp: ${formatIsoToVietnamDateTime(record.clientCapturedAtIso)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums()
                )
                if (record.serverCheckinId != null) {
                    Text(
                        text = "• Ngày nghiệp vụ máy chủ: ${record.serverBusinessDate?.let { LeaveContract.formatIsoDateVi(it) } ?: "--"} (Lượt #${record.serverSequenceInDay ?: "-"} / Tổng ${record.serverDailyCount ?: "-"})",
                        style = MaterialTheme.typography.bodySmall.tabularNums()
                    )
                    Text(
                        text = "• Giờ máy chủ ghi nhận: ${record.serverCapturedAtIso?.let { formatIsoToVietnamDateTime(it) } ?: "--"}",
                        style = MaterialTheme.typography.bodySmall.tabularNums()
                    )
                    Text(
                        text = "• Giờ máy chủ tiếp nhận: ${record.serverReceivedAtIso?.let { formatIsoToVietnamDateTime(it) } ?: "--"}",
                        style = MaterialTheme.typography.bodySmall.tabularNums()
                    )
                    if (record.serverReplayed == true) {
                        Text(
                            text = "• Chống trùng: Phản hồi phát lại an toàn",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Text(
                    text = "• Địa điểm gợi ý: ${record.addressHint.ifBlank { "Không có" }}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (record.note.isNotBlank()) {
                    Text(
                        text = "• Ghi chú: ${record.note}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

internal fun formatVietnameseWeekdayAndDate(isoDate: String): String {
    val parts = isoDate.trim().split('-')
    val year = parts.getOrNull(0)?.toIntOrNull()
    val month = parts.getOrNull(1)?.toIntOrNull()
    val day = parts.getOrNull(2)?.toIntOrNull()
    if (year == null || month == null || day == null) return LeaveContract.formatIsoDateVi(isoDate)
    val dowLabel = runCatching {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Chủ nhật"
            Calendar.MONDAY -> "Thứ 2"
            Calendar.TUESDAY -> "Thứ 3"
            Calendar.WEDNESDAY -> "Thứ 4"
            Calendar.THURSDAY -> "Thứ 5"
            Calendar.FRIDAY -> "Thứ 6"
            Calendar.SATURDAY -> "Thứ 7"
            else -> ""
        }
    }.getOrDefault("")
    val dateVi = LeaveContract.formatIsoDateVi(isoDate)
    return if (dowLabel.isNotBlank()) "$dowLabel, $dateVi" else dateVi
}

private val RAW_SLOT_CODE_LABEL_REGEX = Regex("(?i)^SLOT[_\\s-]*(\\d+)$")
private val GENERIC_SLOT_INDEX_LABEL_REGEX = Regex("(?i)^(?:time|slot|mốc|moc)\\s*#?\\s*(\\d+)$")
private val INLINE_SLOT_CODE_PAREN_REGEX = Regex("(?i)\\s*\\(SLOT_\\d+\\)")

internal fun friendlyExplanationProfileName(rawName: String?, profileCode: String? = null): String {
    val trimmed = rawName?.trim().orEmpty()
    if (trimmed.isNotEmpty() && !trimmed.equals("DEFAULT", ignoreCase = true)) {
        return trimmed
    }
    val codeTrimmed = profileCode?.trim().orEmpty()
    return if (codeTrimmed.isEmpty() || codeTrimmed.equals("DEFAULT", ignoreCase = true)) {
        "Mặc định"
    } else {
        codeTrimmed
    }
}

internal fun friendlyExplanationProfileBadgeLabel(dayEval: AttendanceExplanationDayEvaluationProjection): String {
    val cleanName = friendlyExplanationProfileName(
        rawName = dayEval.resolvedProfileDisplayName(),
        profileCode = dayEval.policyProfileCodeUsed
    )
    return "Khung giờ: $cleanName (${dayEval.slots.size} mốc)"
}

internal fun friendlyExplanationSlotTitle(
    slotLabel: String?,
    slotCode: String?,
    fallbackIndex: Int = 1
): String {
    val codeNum = slotCode?.trim()?.let { code ->
        RAW_SLOT_CODE_LABEL_REGEX.matchEntire(code)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }
    val trimmed = slotLabel?.trim().orEmpty()
    if (trimmed.isEmpty()) {
        return "Mốc ${(codeNum ?: fallbackIndex).coerceAtLeast(1)}"
    }
    RAW_SLOT_CODE_LABEL_REGEX.matchEntire(trimmed)?.let { m ->
        val num = m.groupValues.getOrNull(1)?.toIntOrNull() ?: codeNum ?: fallbackIndex
        return "Mốc ${num.coerceAtLeast(1)}"
    }
    GENERIC_SLOT_INDEX_LABEL_REGEX.matchEntire(trimmed)?.let { m ->
        val num = m.groupValues.getOrNull(1)?.toIntOrNull() ?: codeNum ?: fallbackIndex
        return "Mốc ${num.coerceAtLeast(1)}"
    }
    return INLINE_SLOT_CODE_PAREN_REGEX.replace(trimmed, "").trim()
        .ifEmpty { "Mốc ${(codeNum ?: fallbackIndex).coerceAtLeast(1)}" }
}

internal fun friendlyScheduleTimesSummary(
    slots: List<AttendanceExplanationDaySlotEvaluationProjection>
): String {
    if (slots.isEmpty()) return "Chưa có mốc giờ"
    return slots.joinToString(" · ") { it.targetTime }
}

internal fun formatIsoToVietnamDateTime(iso: String): String {
    val trimmed = iso.trim()
    if (trimmed.isEmpty()) return "--"
    val hcmIso = runCatching {
        val epochMs = AttendanceTimeContract.parseIsoInstantToEpochMillis(trimmed, "display_iso")
        AttendanceTimeContract.formatEpochMillisInHcmIso(epochMs).take(19).replace('T', ' ')
    }.getOrElse {
        trimmed.take(19).replace('T', ' ')
    }
    if (hcmIso.length >= 10 && hcmIso[4] == '-' && hcmIso[7] == '-') {
        val dateUi = DirectEntryContract.isoDateToUiDate(hcmIso.substring(0, 10))
        val timePart = hcmIso.substring(10)
        return "$dateUi$timePart"
    }
    return hcmIso
}

private fun createPersistentCaptureFileAndUri(context: Context): Pair<File, Uri> {
    val dir = File(context.filesDir, "attendance_photos").apply { mkdirs() }
    val file = File(dir, "checkin_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    return file to uri
}

@Composable
private fun AttendanceAreaTopTabBar(
    tabs: List<AttendanceAreaTab>,
    selectedTab: AttendanceAreaTab,
    onSelectTab: (AttendanceAreaTab) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val approvalTabs = remember(tabs) {
        tabs.filter {
            it == AttendanceAreaTab.EXPLANATION_APPROVAL ||
                it == AttendanceAreaTab.LEAVE_APPROVAL
        }
    }
    val personalTabs = remember(tabs) {
        tabs.filterNot {
            it == AttendanceAreaTab.EXPLANATION_APPROVAL ||
                it == AttendanceAreaTab.LEAVE_APPROVAL
        }
    }
    val tabRows = remember(personalTabs, approvalTabs, tabs) {
        if (personalTabs.isNotEmpty() && approvalTabs.isNotEmpty()) {
            listOf(personalTabs, approvalTabs)
        } else if (tabs.size > 3) {
            listOf(tabs.take(3), tabs.drop(3))
        } else {
            listOf(tabs)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(SemanticColors.SurfaceSubtle)
            .border(
                width = 1.dp,
                color = SemanticColors.SurfaceBorder.copy(alpha = 0.65f),
                shape = RoundedCornerShape(11.dp)
            )
            .padding(3.dp)
            .testTag("attendance_area_tab_row"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabRows.forEach { rowTabs ->
            val isThreeColumnRow = rowTabs.size >= 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowTabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tag = when (tab) {
                        AttendanceAreaTab.CHECK_IN -> "attendance_tab_checkin"
                        AttendanceAreaTab.EXPLANATION -> "attendance_tab_explanation"
                        AttendanceAreaTab.LEAVE_REQUEST -> "attendance_tab_leave_request"
                        AttendanceAreaTab.EXPLANATION_APPROVAL -> "attendance_tab_explanation_approval"
                        AttendanceAreaTab.LEAVE_APPROVAL -> "attendance_tab_leave_approval"
                    }
                    val icon = when (tab) {
                        AttendanceAreaTab.CHECK_IN -> Icons.Default.PhotoCamera
                        AttendanceAreaTab.EXPLANATION -> Icons.Default.AccessTime
                        AttendanceAreaTab.LEAVE_REQUEST -> Icons.AutoMirrored.Filled.EventNote
                        AttendanceAreaTab.EXPLANATION_APPROVAL -> Icons.Default.Verified
                        AttendanceAreaTab.LEAVE_APPROVAL -> Icons.AutoMirrored.Filled.FactCheck
                    }
                    val tabWeight = when (tab) {
                        AttendanceAreaTab.CHECK_IN -> 1.0f
                        AttendanceAreaTab.EXPLANATION -> 1.0f
                        AttendanceAreaTab.LEAVE_REQUEST -> 1.0f
                        AttendanceAreaTab.EXPLANATION_APPROVAL -> 1.15f
                        AttendanceAreaTab.LEAVE_APPROVAL -> 1.0f
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) {
                            SemanticColors.SurfaceLight
                        } else {
                            Color.Transparent
                        },
                        shadowElevation = if (isSelected) 1.dp else 0.dp,
                        border = if (isSelected) {
                            BorderStroke(0.5.dp, SemanticColors.SurfaceBorder)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(tabWeight)
                            .heightIn(min = 33.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (!isSelected) {
                                    HrpHaptics.tick(haptic)
                                }
                                onSelectTab(tab)
                            }
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 33.dp)
                                .padding(
                                    horizontal = if (isThreeColumnRow) 5.dp else 8.dp,
                                    vertical = 4.dp
                                ),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    SemanticColors.TextSecondary
                                },
                                modifier = Modifier.size(if (isThreeColumnRow) 13.dp else 14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    SemanticColors.TextSecondary
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveRequestTabContent(
    actor: AppActor,
    viewModel: MiniBiViewModel
) {
    val context = LocalContext.current
    val leaveYear by viewModel.leaveYear.collectAsStateWithLifecycle()
    val myLeaveSummary by viewModel.myLeaveSummary.collectAsStateWithLifecycle()
    val myLeaveLoading by viewModel.myLeaveLoading.collectAsStateWithLifecycle()
    val myLeaveError by viewModel.myLeaveError.collectAsStateWithLifecycle()
    val leaveDraftReason by viewModel.leaveDraftReason.collectAsStateWithLifecycle()
    val leaveMutationBusy by viewModel.leaveMutationBusy.collectAsStateWithLifecycle()
    val leaveMutationError by viewModel.leaveMutationError.collectAsStateWithLifecycle()
    val draftDays = viewModel.leaveDraftDays

    var withdrawDialogTarget by remember { mutableStateOf<LeaveRequestProjection?>(null) }
    var withdrawReasonInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.ensureInitialLeaveDraftDay()
        if (myLeaveSummary == null && !myLeaveLoading) {
            viewModel.refreshMyLeaveSummary(year = leaveYear)
        }
    }

    val totalDraftHalfDayUnits = draftDays.sumOf {
        LeaveContract.leaveSessionHalfDayUnits(it.sessionCode)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("leave_request_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (myLeaveError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_summary_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = myLeaveError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.refreshMyLeaveSummary(year = leaveYear) },
                            modifier = Modifier.testTag("leave_summary_retry_button")
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }
        }

        val summary = myLeaveSummary
        if (myLeaveLoading && summary == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HrpSkeletonCard(lineCount = 4)
                    HrpSkeletonCard(lineCount = 3)
                }
            }
        }

        if (summary != null) {
            item {
                LeaveCreateRequestFormCard(
                    summary = summary,
                    draftDays = draftDays,
                    totalDraftHalfDayUnits = totalDraftHalfDayUnits,
                    reason = leaveDraftReason,
                    busy = leaveMutationBusy,
                    errorMessage = leaveMutationError,
                    onAddDay = { viewModel.addLeaveDraftDay() },
                    onRemoveDay = { viewModel.removeLeaveDraftDay(it) },
                    onUpdateDayDate = { id, dateStr -> viewModel.updateLeaveDraftDayDate(id, dateStr) },
                    onOpenDatePicker = { day ->
                        openIsoDatePicker(
                            context = context,
                            initialIsoDate = day.leaveDate,
                            onDatePicked = { picked ->
                                viewModel.updateLeaveDraftDayDate(day.id, picked)
                            }
                        )
                    },
                    onUpdateDaySession = { id, session -> viewModel.updateLeaveDraftDaySession(id, session) },
                    onUpdateDayType = { id, leaveType -> viewModel.updateLeaveDraftDayType(id, leaveType) },
                    onSplitDayToHalfDays = { id -> viewModel.splitLeaveDraftDayToHalfDays(id) },
                    onAutoAllocateByBalance = { viewModel.autoAllocateLeaveDraftDaysByBalance() },
                    onApplyDateRange = { startIso, endIso, leaveType, skipSundays ->
                        viewModel.applyLeaveDraftDateRange(
                            startDateIso = startIso,
                            endDateIso = endIso,
                            leaveType = leaveType,
                            skipSundays = skipSundays
                        )
                    },
                    onChooseAnyIsoDate = { initialIso, onPicked ->
                        openIsoDatePicker(
                            context = context,
                            initialIsoDate = initialIso,
                            onDatePicked = onPicked
                        )
                    },
                    onUpdateReason = { viewModel.updateLeaveDraftReason(it) },
                    onSubmit = { viewModel.submitLeaveRequest() }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TỒN PHÉP & LỊCH SỬ NGHỈ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tra cứu năm $leaveYear",
                        style = MaterialTheme.typography.titleMedium.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Chọn năm trước để xem lịch sử nghỉ & tồn công phép",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val currentViYear = remember { LeaveContract.currentVietnamLeaveYear() }
                    val selectableYears = remember(currentViYear) {
                        LeaveContract.selectableHistoryLeaveYears(currentViYear)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SemanticColors.SurfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            selectableYears.forEach { y ->
                                val isSelected = leaveYear == y
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Transparent
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.setLeaveYear(y) }
                                        .testTag("leave_year_chip_$y")
                                ) {
                                    Text(
                                        text = "$y",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { viewModel.refreshMyLeaveSummary(year = leaveYear) },
                        enabled = !myLeaveLoading,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("leave_refresh_summary_button")
                    ) {
                        if (myLeaveLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Làm mới thông tin phép",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (summary != null) {
            item {
                LeaveBalanceAndRoutingSummaryCard(summary = summary)
            }

            item {
                LeaveMyRequestHistoryCard(
                    actorAppUserId = actor.appUserId,
                    requests = summary.requests,
                    busy = leaveMutationBusy,
                    onRequestWithdraw = { req ->
                        withdrawReasonInput = ""
                        withdrawDialogTarget = req
                    }
                )
            }

            if (summary.balance.lots.isNotEmpty()) {
                item {
                    LeaveEntitlementLotsCard(summary = summary)
                }
            }
        }
    }

    val targetToWithdraw = withdrawDialogTarget
    if (targetToWithdraw != null) {
        Dialog(
            onDismissRequest = {
                if (!leaveMutationBusy) {
                    withdrawDialogTarget = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .hrpCardSurface(cornerRadius = 20.dp)
                    .padding(18.dp)
                    .testTag("leave_withdraw_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Rút đơn xin nghỉ phép",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Bạn muốn rút đơn xin nghỉ ${LeaveContract.formatHalfDayUnits(targetToWithdraw.requestedUnits)} đang chờ duyệt?",
                    style = MaterialTheme.typography.bodyMedium.tabularNums()
                )
                OutlinedTextField(
                    value = withdrawReasonInput,
                    onValueChange = { withdrawReasonInput = it },
                    label = { Text("Ghi chú rút đơn (tùy chọn)") },
                    placeholder = { Text("Nhập lý do rút đơn nếu cần...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_withdraw_reason_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { withdrawDialogTarget = null },
                        enabled = !leaveMutationBusy,
                        modifier = Modifier.testTag("leave_withdraw_cancel_button")
                    ) {
                        Text("Đóng")
                    }
                    Button(
                        onClick = {
                            viewModel.withdrawLeaveRequest(
                                request = targetToWithdraw,
                                reason = withdrawReasonInput.trim().ifEmpty { null },
                                onSuccess = {
                                    withdrawDialogTarget = null
                                    withdrawReasonInput = ""
                                }
                            )
                        },
                        enabled = !leaveMutationBusy,
                        modifier = Modifier.testTag("leave_withdraw_confirm_button")
                    ) {
                        Text(if (leaveMutationBusy) "Đang rút..." else "Xác nhận rút đơn")
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveBalanceAndRoutingSummaryCard(
    summary: LeaveMeSummaryProjection
) {
    val balance = summary.balance
    val routing = summary.routing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(16.dp)
            .testTag("leave_balance_summary_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Số dư phép & Thông tin cá nhân (tính đến ${LeaveContract.formatIsoDateVi(summary.asOfDate)})",
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LeaveStatMetricTile(
                modifier = Modifier.weight(1f),
                title = "Phép khả dụng",
                value = LeaveContract.formatHalfDayUnits(balance.availableUnits),
                subtitle = "Phép tồn còn dùng: ${LeaveContract.formatHalfDayUnits(balance.carryOverAvailableUnits)}",
                accentColor = SemanticColors.SuccessLight,
                testTag = "leave_metric_available"
            )
            LeaveStatMetricTile(
                modifier = Modifier.weight(1f),
                title = "Tổng phép được cấp",
                value = LeaveContract.formatHalfDayUnits(balance.totalGrantedUnits),
                subtitle = "Định kỳ: ${LeaveContract.formatHalfDayUnits(balance.monthlyAccruedUnits)} • Thâm niên: ${LeaveContract.formatHalfDayUnits(balance.seniorityGrantedUnits)}",
                accentColor = MaterialTheme.colorScheme.primary,
                testTag = "leave_metric_granted"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val totalPendingUnits = balance.pendingAnnualUnits + balance.pendingNonAnnualUnits
            LeaveStatMetricTile(
                modifier = Modifier.weight(1f),
                title = "Giữ chỗ / Chờ duyệt",
                value = LeaveContract.formatHalfDayUnits(balance.reservedUnits + totalPendingUnits),
                subtitle = "Giữ chỗ phép năm: ${LeaveContract.formatHalfDayUnits(balance.reservedUnits)} • Chờ duyệt: ${LeaveContract.formatHalfDayUnits(totalPendingUnits)}",
                accentColor = SemanticColors.WarningLight,
                testTag = "leave_metric_reserved_pending"
            )
            LeaveStatMetricTile(
                modifier = Modifier.weight(1f),
                title = "Đã sử dụng",
                value = LeaveContract.formatHalfDayUnits(balance.consumedUnits),
                subtitle = "Hết hạn: ${LeaveContract.formatHalfDayUnits(balance.expiredUnits)} • Ngoài phép năm: ${LeaveContract.formatHalfDayUnits(balance.approvedNonAnnualUnits)}",
                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                testTag = "leave_metric_consumed"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(12.dp)
                .testTag("leave_routing_info_section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Trạng thái nhân sự: ${LeaveContract.leaveEmploymentStatusLabel(balance.employmentStatus)} • Đơn vị: ${LeaveContract.leaveUnitKindLabel(balance.unitKind)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Luồng duyệt đơn: ${LeaveContract.leaveRouteKindLabel(routing.routeKind, routing.teamName, routing.unitKind)}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Ngày vào làm: ${LeaveContract.formatIsoDateVi(balance.workStartDate)} • Lên chính thức: ${LeaveContract.formatIsoDateVi(balance.officialEffectiveDate)}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (balance.nextSeniorityEffectiveDate != null && balance.nextSeniorityUnits > 0) {
                Text(
                    text = "Mốc tăng phép thâm niên tiếp theo: ${LeaveContract.formatIsoDateVi(balance.nextSeniorityEffectiveDate)} (+${LeaveContract.formatHalfDayUnits(balance.nextSeniorityUnits)})",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (summary.policy.carryOverExpiresAfterDate != null) {
                Text(
                    text = "Hạn sử dụng phép tồn năm trước: đến hết ${LeaveContract.formatIsoDateVi(summary.policy.carryOverExpiresAfterDate)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!balance.profileConfigured || balance.employmentStatus.equals("PROBATION", ignoreCase = true)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.WarningBg,
                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leave_probation_or_unconfigured_banner")
            ) {
                Text(
                    text = if (!balance.profileConfigured) {
                        "Hồ sơ nghỉ phép của bạn chưa được cấu hình đầy đủ trạng thái Chính thức nên số dư Phép năm hiện bằng 0. Bạn vẫn có thể chọn các loại nghỉ ngoài phép năm (Nghỉ tang, Nghỉ cưới, Nghỉ ốm, Nghỉ không lương)."
                    } else {
                        "Bạn đang trong giai đoạn Thử việc nên số dư Phép năm hiện bằng 0 (phép định kỳ sẽ cộng bù khi lên Chính thức). Trong thời gian thử việc, vui lòng chọn các loại nghỉ ngoài phép năm (Nghỉ không lương, Nghỉ ốm, Nghỉ cưới, Nghỉ tang)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.WarningText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        LeaveContract.leaveFallbackReasonLabel(routing.fallbackReason)?.let { fallbackLabel ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Lưu ý định tuyến duyệt: $fallbackLabel. Đơn xin nghỉ sẽ được chuyển thẳng tới hàng đợi Admin / Ban Giám đốc.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun LeaveStatMetricTile(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    testTag: String
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
        color = accentColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LeaveCreateRequestFormCard(
    summary: LeaveMeSummaryProjection,
    draftDays: List<LeaveDraftDayInput>,
    totalDraftHalfDayUnits: Int,
    reason: String,
    busy: Boolean,
    errorMessage: String?,
    onAddDay: () -> Unit,
    onRemoveDay: (String) -> Unit,
    onUpdateDayDate: (String, String) -> Unit,
    onOpenDatePicker: (LeaveDraftDayInput) -> Unit,
    onUpdateDaySession: (String, String) -> Unit,
    onUpdateDayType: (String, String) -> Unit,
    onSplitDayToHalfDays: (String) -> Unit,
    onAutoAllocateByBalance: () -> Unit,
    onApplyDateRange: (String, String, String, Boolean) -> Boolean = { _, _, _, _ -> false },
    onChooseAnyIsoDate: (String, (String) -> Unit) -> Unit = { _, _ -> },
    onUpdateReason: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val draftEval = remember(draftDays, reason, summary.leaveYear, summary.balance.availableUnits) {
        LeaveContract.evaluateLeaveRequestDraft(
            days = draftDays,
            reason = reason,
            leaveYear = summary.leaveYear,
            availableUnits = summary.balance.availableUnits
        )
    }
    var showDateRangeDialog by remember { mutableStateOf(false) }
    var rangeStartIso by remember { mutableStateOf(draftDays.firstOrNull()?.leaveDate ?: summary.asOfDate) }
    var rangeEndIso by remember {
        mutableStateOf(
            draftDays.lastOrNull()?.leaveDate
                ?: LeaveContract.nextIsoDateAfter(draftDays.firstOrNull()?.leaveDate ?: summary.asOfDate)
        )
    }
    var rangeLeaveType by remember {
        mutableStateOf(
            draftDays.firstOrNull()?.leaveType
                ?: if (summary.balance.availableUnits > 0) "ANNUAL" else "UNPAID"
        )
    }
    var rangeSkipSundays by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(16.dp)
            .testTag("leave_create_form_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tạo đơn xin nghỉ phép",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Chọn ngày, buổi và loại nghỉ (hỗ trợ tách 2 buổi khác loại trong cùng ngày)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Tổng: ${LeaveContract.formatHalfDayUnits(totalDraftHalfDayUnits)}",
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("leave_draft_total_units_badge")
                )
            }
        }

        if (!summary.authority.canSubmitRequest || summary.authority.isSharedNonEmployee) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tài khoản hiện tại không thuộc đối tượng tạo đơn xin nghỉ phép cá nhân.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(12.dp)
                )
            }
            return@Column
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !busy) {
                    val firstIso = draftDays.firstOrNull()?.leaveDate ?: summary.asOfDate
                    val lastIso = draftDays.lastOrNull()?.leaveDate ?: LeaveContract.nextIsoDateAfter(firstIso)
                    rangeStartIso = firstIso
                    rangeEndIso = if (lastIso >= firstIso) lastIso else LeaveContract.nextIsoDateAfter(firstIso)
                    rangeLeaveType = draftDays.firstOrNull()?.leaveType
                        ?: if (summary.balance.availableUnits > 0) "ANNUAL" else "UNPAID"
                    showDateRangeDialog = true
                }
                .testTag("leave_open_date_range_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chọn nhanh theo dải ngày (Từ ngày → Đến ngày)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Tự động tạo danh sách nhiều ngày nghỉ liên tiếp chỉ trong 1 lần chọn",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        draftDays.forEachIndexed { index, day ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("leave_draft_day_row_$index"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var dateInputUi by remember(day.id, day.leaveDate) {
                        mutableStateOf(
                            if (LeaveContract.isValidIsoDate(day.leaveDate)) {
                                DirectEntryContract.isoDateToUiDate(day.leaveDate)
                            } else {
                                day.leaveDate
                            }
                        )
                    }
                    OutlinedTextField(
                        value = dateInputUi,
                        onValueChange = { raw ->
                            dateInputUi = raw.take(10)
                            val converted = runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrDefault(raw)
                            onUpdateDayDate(day.id, converted)
                        },
                        label = { Text("Ngày nghỉ #${index + 1} (DD/MM/YYYY)") },
                        placeholder = { Text("DD/MM/YYYY") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.tabularNums(),
                        trailingIcon = {
                            IconButton(
                                onClick = { onOpenDatePicker(day) },
                                modifier = Modifier.testTag("leave_draft_date_picker_btn_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Chọn ngày nghỉ"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leave_draft_date_input_$index")
                    )
                    if (day.sessionCode.equals("FULL", ignoreCase = true) && draftDays.size < 120) {
                        OutlinedButton(
                            onClick = { onSplitDayToHalfDays(day.id) },
                            enabled = !busy,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("leave_draft_split_btn_$index")
                        ) {
                            Text(
                                text = "Tách 2 buổi",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                    if (draftDays.size > 1) {
                        IconButton(
                            onClick = { onRemoveDay(day.id) },
                            enabled = !busy,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("leave_draft_remove_day_btn_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Xóa ngày nghỉ",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeaveContract.SESSION_CODES.forEach { code ->
                        val isSelected = day.sessionCode.equals(code, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                SemanticColors.SurfaceLight
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        SemanticColors.SurfaceBorder
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = !busy) { onUpdateDaySession(day.id, code) }
                                .testTag("leave_draft_session_${code}_$index")
                        ) {
                            Text(
                                text = LeaveContract.leaveSessionCompactLabel(code),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Loại nghỉ: ${LeaveContract.leaveTypeLabel(day.leaveType)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeaveContract.LEAVE_TYPES.forEach { typeCode ->
                            val isSelected = day.leaveType.equals(typeCode, ignoreCase = true)
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    SemanticColors.SurfaceLight
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        SemanticColors.SurfaceBorder
                                    }
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !busy) { onUpdateDayType(day.id, typeCode) }
                                    .testTag("leave_draft_type_${typeCode}_$index")
                            ) {
                                Text(
                                    text = LeaveContract.leaveTypeShortLabel(typeCode),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(10.dp)
                .testTag("leave_draft_breakdown_section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                draftEval.typeBreakdown.forEach { tb ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (tb.leaveType == "ANNUAL") {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = "${LeaveContract.leaveTypeShortLabel(tb.leaveType)}: ${LeaveContract.formatHalfDayUnits(tb.halfDayUnits)}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = if (tb.leaveType == "ANNUAL") {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "• Phép năm khả dụng: ${LeaveContract.formatHalfDayUnits(summary.balance.availableUnits)}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (draftEval.nonAnnualUnits > 0) {
                Text(
                    text = "Các ngày nghỉ ngoài phép năm (Nghỉ tang, Nghỉ cưới, Nghỉ ốm, Nghỉ không lương) không trừ vào số dư phép năm khả dụng.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (draftEval.canSplitExcessAnnualToUnpaid) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.WarningBg,
                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leave_auto_split_balance_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Số ngày Phép năm đang chọn (${LeaveContract.formatHalfDayUnits(draftEval.annualUnits)}) vượt quá số dư khả dụng (${LeaveContract.formatHalfDayUnits(summary.balance.availableUnits)}). Bạn có thể tách phần vượt (${LeaveContract.formatHalfDayUnits(draftEval.excessAnnualUnits)}) sang Nghỉ không lương.",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = SemanticColors.WarningText
                    )
                    OutlinedButton(
                        onClick = onAutoAllocateByBalance,
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("leave_auto_split_balance_button")
                    ) {
                        Text("Tự động chia Phép năm + Nghỉ không lương")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onAddDay,
                enabled = !busy && draftDays.size < 120,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("leave_add_day_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Thêm 1 ngày kế tiếp")
            }

            OutlinedButton(
                onClick = {
                    val firstIso = draftDays.firstOrNull()?.leaveDate ?: summary.asOfDate
                    val lastIso = draftDays.lastOrNull()?.leaveDate ?: LeaveContract.nextIsoDateAfter(firstIso)
                    rangeStartIso = firstIso
                    rangeEndIso = if (lastIso >= firstIso) lastIso else LeaveContract.nextIsoDateAfter(firstIso)
                    showDateRangeDialog = true
                },
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("leave_add_date_range_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Chọn dải ngày")
            }
        }

        if (showDateRangeDialog) {
            val (previewDays, previewErr) = remember(rangeStartIso, rangeEndIso, rangeLeaveType, rangeSkipSundays) {
                LeaveContract.generateDraftDaysFromRange(
                    startDateIso = rangeStartIso,
                    endDateIso = rangeEndIso,
                    leaveType = rangeLeaveType,
                    sessionCode = "FULL",
                    skipSundays = rangeSkipSundays
                )
            }
            Dialog(
                onDismissRequest = { showDateRangeDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .hrpCardSurface(cornerRadius = 20.dp)
                        .padding(18.dp)
                        .testTag("leave_date_range_dialog"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Chọn dải ngày nghỉ phép",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rangeStartIso,
                            onValueChange = { rangeStartIso = it.trim() },
                            label = { Text("Từ ngày") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.tabularNums(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    onChooseAnyIsoDate(rangeStartIso) { picked ->
                                        rangeStartIso = picked
                                        if (rangeEndIso < picked) {
                                            rangeEndIso = picked
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Chọn từ ngày")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leave_range_start_input")
                        )
                        OutlinedTextField(
                            value = rangeEndIso,
                            onValueChange = { rangeEndIso = it.trim() },
                            label = { Text("Đến ngày") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.tabularNums(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    onChooseAnyIsoDate(rangeEndIso) { picked ->
                                        rangeEndIso = picked
                                    }
                                }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Chọn đến ngày")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leave_range_end_input")
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LeaveContract.LEAVE_TYPES.forEach { typeCode ->
                            FilterChip(
                                selected = rangeLeaveType == typeCode,
                                onClick = { rangeLeaveType = typeCode },
                                label = { Text(LeaveContract.leaveTypeShortLabel(typeCode)) }
                            )
                        }
                    }

                    FilterChip(
                        selected = rangeSkipSundays,
                        onClick = { rangeSkipSundays = !rangeSkipSundays },
                        label = { Text("Bỏ qua ngày Chủ nhật trong dải ngày") }
                    )

                    if (previewErr != null) {
                        Text(
                            text = previewErr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = "Sẽ tạo ${previewDays.size} ngày nghỉ (${LeaveContract.formatHalfDayUnits(previewDays.size * 2)}): từ ${LeaveContract.formatIsoDateVi(rangeStartIso)} đến ${LeaveContract.formatIsoDateVi(rangeEndIso)}",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.SuccessLight
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        TextButton(onClick = { showDateRangeDialog = false }) {
                            Text("Đóng")
                        }
                        Button(
                            onClick = {
                                if (onApplyDateRange(rangeStartIso, rangeEndIso, rangeLeaveType, rangeSkipSundays)) {
                                    showDateRangeDialog = false
                                }
                            },
                            enabled = previewErr == null && previewDays.isNotEmpty(),
                            modifier = Modifier.testTag("leave_range_apply_button")
                        ) {
                            Text("Áp dụng ${previewDays.size} ngày")
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = reason,
            onValueChange = onUpdateReason,
            label = { Text("Lý do xin nghỉ (không bắt buộc)") },
            placeholder = { Text("Nhập lý do hoặc ghi chú đơn xin nghỉ (nếu có)...") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_reason_input")
        )

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leave_mutation_error_banner")
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = onSubmit,
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("leave_submit_request_button")
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Đang gửi đơn xin nghỉ...")
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gửi đơn xin nghỉ phép")
            }
        }
    }
}

@Composable
private fun LeaveMyRequestHistoryCard(
    actorAppUserId: String,
    requests: List<LeaveRequestProjection>,
    busy: Boolean,
    onRequestWithdraw: (LeaveRequestProjection) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(16.dp)
            .testTag("leave_my_requests_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Lịch sử đơn xin nghỉ của tôi (${requests.size})",
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            fontWeight = FontWeight.Bold
        )

        if (requests.isEmpty()) {
            Text(
                text = "Chưa có đơn xin nghỉ phép nào trong năm nghiệp vụ này.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            requests.forEach { req ->
                val statusColor = leaveStatusColor(req.status)
                val canWithdraw = LeaveContract.canWithdrawOwnLeaveRequest(actorAppUserId, req)
                val breakdown = LeaveContract.resolveRequestTypeBreakdown(req)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile()
                        .padding(12.dp)
                        .testTag("leave_my_request_card_${req.requestId}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HrpStatusBadge(
                                text = LeaveContract.leaveRequestStatusLabel(req.status),
                                containerColor = statusColor.copy(alpha = 0.15f),
                                contentColor = statusColor
                            )
                            breakdown.forEach { tb ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "${LeaveContract.leaveTypeShortLabel(tb.leaveType)}: ${LeaveContract.formatHalfDayUnits(tb.halfDayUnits)}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = LeaveContract.formatHalfDayUnits(req.requestedUnits),
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val daysSummary = req.days.joinToString(", ") { d ->
                        "${LeaveContract.formatIsoDateVi(d.leaveDate)} (${LeaveContract.leaveSessionShortLabel(d.sessionCode)} · ${LeaveContract.leaveTypeShortLabel(d.leaveType)})"
                    }
                    Text(
                        text = "Ngày nghỉ: $daysSummary",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Lý do: ${req.reason.ifBlank { "Không ghi lý do" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Luồng duyệt: ${LeaveContract.leaveRouteKindLabel(req.routeKind, req.routedTeamName, req.unitKindSnapshot)} • Gửi lúc: ${formatIsoToVietnamDateTime(req.submittedAt)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!req.decisionReason.isNullOrBlank()) {
                        Text(
                            text = "Ghi chú người duyệt: ${req.decisionReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor
                        )
                    }
                    if (!req.cancellationReason.isNullOrBlank()) {
                        Text(
                            text = "Lý do hủy/rút: ${req.cancellationReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canWithdraw) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { onRequestWithdraw(req) },
                                enabled = !busy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("leave_withdraw_btn_${req.requestId}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rút đơn")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveEntitlementLotsCard(
    summary: LeaveMeSummaryProjection
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(16.dp)
            .testTag("leave_lots_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Chi tiết các khoản phép năm ${summary.leaveYear}",
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            fontWeight = FontWeight.Bold
        )
        summary.balance.lots.forEach { lot ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = LeaveContract.leaveLotKindLabel(lot.lotKind, lot.accrualMonth),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Hiệu lực từ ${LeaveContract.formatIsoDateVi(lot.usableFromDate)}" +
                            (lot.expiresAfterDate?.let { " • Hết hạn sau ${LeaveContract.formatIsoDateVi(it)}" } ?: ""),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Còn: ${LeaveContract.formatHalfDayUnits(lot.availableUnits)}",
                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.SuccessLight
                    )
                    Text(
                        text = "Cấp ${LeaveContract.formatHalfDayUnits(lot.grantedUnits, false)} • Dùng ${LeaveContract.formatHalfDayUnits(lot.consumedUnits, false)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class PendingApproverDecisionDialogState(
    val request: LeaveRequestProjection,
    val decision: String
)

@Composable
private fun LeaveApprovalTabContent(
    actor: AppActor,
    viewModel: MiniBiViewModel
) {
    val haptic = LocalHapticFeedback.current
    val myLeaveSummary by viewModel.myLeaveSummary.collectAsStateWithLifecycle()
    val statusFilter by viewModel.leaveInboxStatusFilter.collectAsStateWithLifecycle()
    val inboxSearch by viewModel.leaveInboxSearch.collectAsStateWithLifecycle()
    val inboxLeaveType by viewModel.leaveInboxLeaveTypeFilter.collectAsStateWithLifecycle()
    val inboxUnitKind by viewModel.leaveInboxUnitKindFilter.collectAsStateWithLifecycle()
    val inboxFromDate by viewModel.leaveInboxFromDate.collectAsStateWithLifecycle()
    val inboxToDate by viewModel.leaveInboxToDate.collectAsStateWithLifecycle()
    val inbox by viewModel.leaveApprovalInbox.collectAsStateWithLifecycle()
    val inboxLoading by viewModel.leaveInboxLoading.collectAsStateWithLifecycle()
    val inboxError by viewModel.leaveInboxError.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.leaveMutationBusy.collectAsStateWithLifecycle()
    val mutationError by viewModel.leaveMutationError.collectAsStateWithLifecycle()

    val historyTarget by viewModel.leaveEmployeeHistoryTarget.collectAsStateWithLifecycle()
    val historyYear by viewModel.leaveEmployeeHistoryYear.collectAsStateWithLifecycle()
    val historyYearMonth by viewModel.leaveEmployeeHistoryYearMonth.collectAsStateWithLifecycle()
    val historyStatus by viewModel.leaveEmployeeHistoryStatus.collectAsStateWithLifecycle()
    val historyPage by viewModel.leaveEmployeeHistoryPage.collectAsStateWithLifecycle()
    val historyData by viewModel.leaveEmployeeHistoryData.collectAsStateWithLifecycle()
    val historyLoading by viewModel.leaveEmployeeHistoryLoading.collectAsStateWithLifecycle()
    val historyError by viewModel.leaveEmployeeHistoryError.collectAsStateWithLifecycle()

    val authority = myLeaveSummary?.authority
    if (authority == null || !authority.canApproveRequests || authority.isSharedNonEmployee) {
        return
    }

    var expandedRequestIds by remember { mutableStateOf(setOf<String>()) }
    var advancedFiltersExpanded by remember { mutableStateOf(false) }
    var searchDraft by remember(inboxSearch) { mutableStateOf(inboxSearch) }
    var fromDateDraft by remember(inboxFromDate) {
        mutableStateOf(
            if (LeaveContract.isValidIsoDate(inboxFromDate)) LeaveContract.formatIsoDateVi(inboxFromDate) else inboxFromDate
        )
    }
    var toDateDraft by remember(inboxToDate) {
        mutableStateOf(
            if (LeaveContract.isValidIsoDate(inboxToDate)) LeaveContract.formatIsoDateVi(inboxToDate) else inboxToDate
        )
    }
    var localFilterError by remember { mutableStateOf<String?>(null) }
    var decisionDialogState by remember { mutableStateOf<PendingApproverDecisionDialogState?>(null) }
    var decisionReasonInput by remember { mutableStateOf("") }
    var localDialogError by remember { mutableStateOf<String?>(null) }

    val activeAdvancedFilterCount = remember(inboxSearch, inboxLeaveType, inboxUnitKind, inboxFromDate, inboxToDate) {
        var c = 0
        if (inboxSearch.isNotBlank()) c++
        if (inboxLeaveType != "ALL") c++
        if (inboxUnitKind != "ALL") c++
        if (inboxFromDate.isNotBlank() || inboxToDate.isNotBlank()) c++
        c
    }

    LaunchedEffect(statusFilter) {
        if (inbox == null && !inboxLoading) {
            viewModel.refreshLeaveApprovalInbox(statusFilter = statusFilter)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("leave_approval_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HrpDesignTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHÊ DUYỆT NGHỈ PHÉP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Danh sách đơn nghỉ phép (${inbox?.total ?: 0})",
                                style = MaterialTheme.typography.titleLarge.tabularNums(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                HrpHaptics.tick(haptic)
                                viewModel.refreshLeaveApprovalInbox()
                            },
                            enabled = !inboxLoading,
                            modifier = Modifier.testTag("leave_inbox_refresh_button")
                        ) {
                            if (inboxLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Làm mới hộp thư duyệt nghỉ"
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("leave_inbox_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LeaveContract.REQUEST_STATUS_FILTERS.forEach { code ->
                            FilterChip(
                                selected = statusFilter == code,
                                onClick = {
                                    HrpHaptics.tick(haptic)
                                    viewModel.setLeaveInboxFilter(code)
                                },
                                shape = CircleShape,
                                label = { Text(LeaveContract.leaveRequestStatusLabel(code)) },
                                modifier = Modifier.testTag("leave_inbox_filter_$code")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchDraft,
                            onValueChange = { searchDraft = it.replace("\n", " ").take(120) },
                            placeholder = { Text("Tìm tên, mã NV, team, lý do…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (searchDraft.isNotEmpty()) {
                                {
                                    IconButton(onClick = {
                                        searchDraft = ""
                                        viewModel.setLeaveInboxAdvancedFilters(search = "")
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Xóa từ khóa", modifier = Modifier.size(16.dp))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("leave_inbox_search_input")
                        )
                        OutlinedButton(
                            onClick = {
                                HrpHaptics.tick(haptic)
                                advancedFiltersExpanded = !advancedFiltersExpanded
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("leave_inbox_toggle_advanced_filters_btn")
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (activeAdvancedFilterCount > 0) "Lọc ($activeAdvancedFilterCount)" else "Lọc",
                                maxLines = 1
                            )
                        }
                    }

                    AnimatedVisibility(visible = advancedFiltersExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leave_inbox_advanced_filters_panel"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Loại nghỉ",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = inboxLeaveType == "ALL",
                                    onClick = { viewModel.setLeaveInboxAdvancedFilters(leaveType = "ALL") },
                                    shape = CircleShape,
                                    label = { Text("Tất cả") },
                                    modifier = Modifier.testTag("leave_inbox_type_filter_ALL")
                                )
                                LeaveContract.LEAVE_TYPES.forEach { lt ->
                                    FilterChip(
                                        selected = inboxLeaveType == lt,
                                        onClick = { viewModel.setLeaveInboxAdvancedFilters(leaveType = lt) },
                                        shape = CircleShape,
                                        label = { Text(LeaveContract.leaveTypeShortLabel(lt)) },
                                        modifier = Modifier.testTag("leave_inbox_type_filter_$lt")
                                    )
                                }
                            }

                            Text(
                                text = "Đơn vị / Bộ phận",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = inboxUnitKind == "ALL",
                                    onClick = { viewModel.setLeaveInboxAdvancedFilters(unitKind = "ALL") },
                                    shape = CircleShape,
                                    label = { Text("Tất cả") },
                                    modifier = Modifier.testTag("leave_inbox_unit_filter_ALL")
                                )
                                LeaveContract.UNIT_KINDS.forEach { uk ->
                                    FilterChip(
                                        selected = inboxUnitKind == uk,
                                        onClick = { viewModel.setLeaveInboxAdvancedFilters(unitKind = uk) },
                                        shape = CircleShape,
                                        label = { Text(LeaveContract.leaveUnitKindLabel(uk)) },
                                        modifier = Modifier.testTag("leave_inbox_unit_filter_$uk")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = fromDateDraft,
                                    onValueChange = {
                                        fromDateDraft = it.take(12)
                                        localFilterError = null
                                    },
                                    label = { Text("Từ ngày") },
                                    placeholder = { Text("DD/MM/YYYY") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("leave_inbox_from_date_input")
                                )
                                OutlinedTextField(
                                    value = toDateDraft,
                                    onValueChange = {
                                        toDateDraft = it.take(12)
                                        localFilterError = null
                                    },
                                    label = { Text("Đến ngày") },
                                    placeholder = { Text("DD/MM/YYYY") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("leave_inbox_to_date_input")
                                )
                            }

                            if (!localFilterError.isNullOrBlank()) {
                                Text(
                                    text = localFilterError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                TextButton(
                                    onClick = {
                                        searchDraft = ""
                                        fromDateDraft = ""
                                        toDateDraft = ""
                                        localFilterError = null
                                        viewModel.clearLeaveInboxFilters()
                                    },
                                    modifier = Modifier.testTag("leave_inbox_clear_filters_btn")
                                ) {
                                    Text("Xóa bộ lọc")
                                }
                                Button(
                                    onClick = {
                                        val isoFrom = fromDateDraft.trim().let { raw ->
                                            when {
                                                raw.isEmpty() -> ""
                                                LeaveContract.isValidIsoDate(raw) -> raw
                                                else -> runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrNull() ?: "INVALID"
                                            }
                                        }
                                        val isoTo = toDateDraft.trim().let { raw ->
                                            when {
                                                raw.isEmpty() -> ""
                                                LeaveContract.isValidIsoDate(raw) -> raw
                                                else -> runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrNull() ?: "INVALID"
                                            }
                                        }
                                        if (isoFrom == "INVALID" || isoTo == "INVALID") {
                                            localFilterError = "Ngày lọc phải theo định dạng DD/MM/YYYY hoặc YYYY-MM-DD."
                                            return@Button
                                        }
                                        if (isoFrom.isNotEmpty() && isoTo.isNotEmpty() && isoFrom > isoTo) {
                                            localFilterError = "Từ ngày phải nhỏ hơn hoặc bằng Đến ngày."
                                            return@Button
                                        }
                                        localFilterError = null
                                        viewModel.setLeaveInboxAdvancedFilters(
                                            search = searchDraft,
                                            fromDate = isoFrom,
                                            toDate = isoTo
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("leave_inbox_apply_filters_btn")
                                ) {
                                    Text("Áp dụng")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!mutationError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_mutation_error_banner")
                ) {
                    Text(
                        text = mutationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (!inboxError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_inbox_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = inboxError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.refreshLeaveApprovalInbox() },
                            modifier = Modifier.testTag("leave_inbox_retry_button")
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }
        }

        val items = inbox?.items.orEmpty()
        if (inboxLoading && inbox == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HrpSkeletonCard(lines = 3)
                    HrpSkeletonCard(lines = 3)
                }
            }
        } else if (items.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FactCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Không có đơn nghỉ phép nào trong bộ lọc hiện tại",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        } else {
            itemsIndexed(items, key = { _, req -> req.requestId }) { _, req ->
                val isExpanded = req.requestId in expandedRequestIds
                val isOwnRequest = req.appUserId.equals(actor.appUserId, ignoreCase = true)
                val statusColor = leaveStatusColor(req.status)
                val requesterName = req.requester?.displayName?.ifBlank { req.appUserId } ?: req.appUserId

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .testTag("leave_inbox_item_card_${req.requestId}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HrpDesignTokens.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            val openHistoryAction: () -> Unit = {
                                HrpHaptics.tick(haptic)
                                viewModel.openLeaveEmployeeHistory(
                                    LeaveEmployeeHistoryTarget(
                                        appUserId = req.appUserId,
                                        displayName = requesterName,
                                        personnelCode = req.requester?.personnelCode,
                                        unitKind = req.unitKindSnapshot,
                                        teamName = req.routedTeamName
                                    )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = openHistoryAction)
                                    .testTag("leave_inbox_employee_history_trigger_${req.requestId}"),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HrpInitialsAvatar(
                                    fullName = requesterName,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = requesterName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val subMeta = buildList {
                                        req.requester?.personnelCode?.takeIf { it.isNotBlank() }?.let { add("Mã NV: $it") }
                                        add(LeaveContract.leaveEmploymentStatusLabel(req.employmentStatusSnapshot))
                                        add(LeaveContract.leaveUnitKindLabel(req.unitKindSnapshot))
                                    }.joinToString(" · ")
                                    Text(
                                        text = subMeta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Chạm để xem lịch sử nghỉ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                HrpStatusBadge(
                                    text = LeaveContract.leaveRequestStatusLabel(req.status),
                                    tint = statusColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = LeaveContract.formatHalfDayUnits(req.requestedUnits),
                                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val breakdown = LeaveContract.resolveRequestTypeBreakdown(req)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            breakdown.forEach { tb ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = "${LeaveContract.leaveTypeShortLabel(tb.leaveType)}: ${LeaveContract.formatHalfDayUnits(tb.halfDayUnits)}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val daysText = req.days.joinToString(", ") { d ->
                            "${LeaveContract.formatIsoDateVi(d.leaveDate)} (${LeaveContract.leaveSessionShortLabel(d.sessionCode)} · ${LeaveContract.leaveTypeShortLabel(d.leaveType)})"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Ngày nghỉ: $daysText",
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Lý do xin nghỉ: ${req.reason.ifBlank { "Không ghi lý do" }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Định tuyến: ${LeaveContract.leaveRouteKindLabel(req.routeKind, req.routedTeamName, req.unitKindSnapshot)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    expandedRequestIds = if (isExpanded) {
                                        expandedRequestIds - req.requestId
                                    } else {
                                        expandedRequestIds + req.requestId
                                    }
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("leave_inbox_detail_toggle_${req.requestId}")
                            ) {
                                Text(if (isExpanded) "Thu gọn chi tiết" else "Xem chi tiết đơn")
                            }
                            TextButton(
                                onClick = {
                                    HrpHaptics.tick(haptic)
                                    viewModel.openLeaveEmployeeHistory(
                                        LeaveEmployeeHistoryTarget(
                                            appUserId = req.appUserId,
                                            displayName = requesterName,
                                            personnelCode = req.requester?.personnelCode,
                                            unitKind = req.unitKindSnapshot,
                                            teamName = req.routedTeamName
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("leave_inbox_history_btn_${req.requestId}")
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lịch sử nghỉ")
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = 10.dp)
                                    .testTag("leave_inbox_detail_panel_${req.requestId}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Mã đơn: #${req.requestId.take(8)} · Thời điểm gửi: ${formatIsoToVietnamDateTime(req.submittedAt)}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LeaveContract.leaveFallbackReasonLabel(req.fallbackReason)?.let { fb ->
                                        Text(
                                            text = "Lý do chuyển dự phòng: $fb",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    req.decidedBy?.let { decider ->
                                        Text(
                                            text = "Người xử lý: ${decider.displayName} (${req.decidedAt?.let { formatIsoToVietnamDateTime(it) } ?: "--"})",
                                            style = MaterialTheme.typography.bodySmall.tabularNums()
                                        )
                                    }
                                    if (!req.decisionReason.isNullOrBlank()) {
                                        Text(
                                            text = "Lý do quyết định: ${req.decisionReason}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (!req.cancellationReason.isNullOrBlank()) {
                                        Text(
                                            text = "Lý do hủy/rút: ${req.cancellationReason}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        if (isOwnRequest) {
                            Text(
                                text = "Đơn của chính bạn (không tự duyệt hoặc tự hủy trên hộp thư phê duyệt)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("leave_self_approval_notice_${req.requestId}")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (req.status.equals("PENDING", ignoreCase = true)) {
                                    Button(
                                        onClick = {
                                            HrpHaptics.tick(haptic)
                                            decisionReasonInput = ""
                                            localDialogError = null
                                            viewModel.clearLeaveMutationError()
                                            decisionDialogState = PendingApproverDecisionDialogState(
                                                request = req,
                                                decision = "REJECT"
                                            )
                                        },
                                        enabled = !mutationBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SemanticColors.ErrorLight.copy(alpha = 0.12f),
                                            contentColor = SemanticColors.ErrorLight
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        modifier = Modifier.testTag("leave_reject_btn_${req.requestId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            tint = SemanticColors.ErrorLight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Từ chối", fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = {
                                            HrpHaptics.tick(haptic)
                                            decisionReasonInput = ""
                                            localDialogError = null
                                            viewModel.clearLeaveMutationError()
                                            decisionDialogState = PendingApproverDecisionDialogState(
                                                request = req,
                                                decision = "APPROVE"
                                            )
                                        },
                                        enabled = !mutationBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SemanticColors.SuccessLight,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("leave_approve_btn_${req.requestId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Duyệt đơn", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                } else if (req.status.equals("APPROVED", ignoreCase = true)) {
                                    OutlinedButton(
                                        onClick = {
                                            HrpHaptics.tick(haptic)
                                            decisionReasonInput = ""
                                            localDialogError = null
                                            viewModel.clearLeaveMutationError()
                                            decisionDialogState = PendingApproverDecisionDialogState(
                                                request = req,
                                                decision = "CANCEL_APPROVED"
                                            )
                                        },
                                        enabled = !mutationBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("leave_cancel_approved_btn_${req.requestId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Hủy đã duyệt (Hoàn phép)", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDecisionState = decisionDialogState
    if (activeDecisionState != null) {
        val req = activeDecisionState.request
        val decision = activeDecisionState.decision
        val breakdownText = LeaveContract.resolveRequestTypeBreakdown(req).joinToString(" · ") {
            "${LeaveContract.leaveTypeShortLabel(it.leaveType)}: ${LeaveContract.formatHalfDayUnits(it.halfDayUnits)}"
        }

        Dialog(
            onDismissRequest = {
                if (!mutationBusy) {
                    decisionDialogState = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                    .testTag("leave_decision_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = LeaveContract.leaveDecisionActionLabel(decision),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Nhân sự: ${req.requester?.displayName ?: req.appUserId} · Số ngày: ${LeaveContract.formatHalfDayUnits(req.requestedUnits)}",
                        style = MaterialTheme.typography.bodyMedium.tabularNums(),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (breakdownText.isNotBlank()) {
                        Text(
                            text = "Loại nghỉ: $breakdownText",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = decisionReasonInput,
                        onValueChange = {
                            decisionReasonInput = it
                            localDialogError = null
                        },
                        label = {
                            Text("Lý do / Ghi chú phản hồi (không bắt buộc)")
                        },
                        placeholder = {
                            Text("Nhập ghi chú phản hồi (nếu có)...")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leave_decision_reason_input")
                    )
                    val effectiveErr = localDialogError ?: mutationError
                    if (!effectiveErr.isNullOrBlank()) {
                        Text(
                            text = effectiveErr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("leave_decision_dialog_error")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                decisionDialogState = null
                                localDialogError = null
                            },
                            enabled = !mutationBusy,
                            modifier = Modifier.testTag("leave_decision_cancel_button")
                        ) {
                            Text("Đóng")
                        }
                        Button(
                            onClick = {
                                val (valid, validationMsg) = LeaveContract.validateApproverDecisionInput(
                                    actorAppUserId = actor.appUserId,
                                    request = req,
                                    decision = decision,
                                    reason = decisionReasonInput
                                )
                                if (!valid) {
                                    localDialogError = validationMsg
                                    return@Button
                                }
                                viewModel.decideLeaveRequest(
                                    request = req,
                                    decision = decision,
                                    reason = decisionReasonInput.trim().ifEmpty { null },
                                    onSuccess = {
                                        decisionDialogState = null
                                        decisionReasonInput = ""
                                        localDialogError = null
                                    }
                                )
                            },
                            enabled = !mutationBusy,
                            modifier = Modifier.testTag("leave_decision_confirm_button")
                        ) {
                            Text(
                                when {
                                    mutationBusy -> "Đang xử lý..."
                                    decision == "APPROVE" -> "Xác nhận duyệt"
                                    decision == "REJECT" -> "Xác nhận từ chối"
                                    else -> "Xác nhận hủy duyệt"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val activeHistoryTarget = historyTarget
    if (activeHistoryTarget != null) {
        LeaveEmployeeHistoryDialog(
            target = activeHistoryTarget,
            year = historyYear,
            yearMonth = historyYearMonth,
            statusFilter = historyStatus,
            page = historyPage,
            data = historyData,
            loading = historyLoading,
            error = historyError,
            onSelectYear = { y -> viewModel.setLeaveEmployeeHistoryFilters(year = y, yearMonth = "ALL") },
            onSelectYearMonth = { ym -> viewModel.setLeaveEmployeeHistoryFilters(yearMonth = ym) },
            onSelectStatus = { st -> viewModel.setLeaveEmployeeHistoryFilters(status = st) },
            onSelectPage = { p -> viewModel.setLeaveEmployeeHistoryPage(p) },
            onRefresh = { viewModel.refreshLeaveEmployeeHistory() },
            onDismiss = { viewModel.closeLeaveEmployeeHistory() }
        )
    }
}

@Composable
private fun LeaveEmployeeHistoryDialog(
    target: LeaveEmployeeHistoryTarget,
    year: Int,
    yearMonth: String,
    statusFilter: String,
    page: Int,
    data: LeaveEmployeeHistoryProjection?,
    loading: Boolean,
    error: String?,
    onSelectYear: (Int) -> Unit,
    onSelectYearMonth: (String) -> Unit,
    onSelectStatus: (String) -> Unit,
    onSelectPage: (Int) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val years = remember { LeaveContract.selectableHistoryLeaveYears() }
    val pageSize = (data?.limit ?: 10).coerceAtLeast(1)
    val totalCount = data?.total ?: 0
    val totalPages = if (totalCount == 0) 1 else ((totalCount + pageSize - 1) / pageSize)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                .testTag("leave_employee_history_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HrpInitialsAvatar(fullName = target.displayName, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lịch sử nghỉ phép",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val meta = buildList {
                            add(target.displayName)
                            target.personnelCode?.takeIf { it.isNotBlank() }?.let { add("Mã NV: $it") }
                            add(LeaveContract.leaveUnitKindLabel(target.unitKind))
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Làm mới")
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("leave_employee_history_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        years.forEach { y ->
                            FilterChip(
                                selected = year == y,
                                onClick = { onSelectYear(y) },
                                shape = CircleShape,
                                label = { Text("Năm $y") },
                                modifier = Modifier.testTag("leave_history_year_$y")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = yearMonth == "ALL",
                            onClick = { onSelectYearMonth("ALL") },
                            shape = CircleShape,
                            label = { Text("Cả năm") },
                            modifier = Modifier.testTag("leave_history_month_ALL")
                        )
                        (1..12).forEach { m ->
                            val ym = String.format(Locale.US, "%04d-%02d", year, m)
                            FilterChip(
                                selected = yearMonth == ym,
                                onClick = { onSelectYearMonth(ym) },
                                shape = CircleShape,
                                label = { Text("T$m") },
                                modifier = Modifier.testTag("leave_history_month_$ym")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL", "PENDING", "APPROVED", "REJECTED", "CANCELLED", "WITHDRAWN").forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { onSelectStatus(st) },
                                shape = CircleShape,
                                label = { Text(LeaveContract.leaveRequestStatusLabel(st)) },
                                modifier = Modifier.testTag("leave_history_status_$st")
                            )
                        }
                    }

                    if (data != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 12.dp,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                )
                                .padding(12.dp)
                                .testTag("leave_employee_history_summary_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val bal = data.balance
                                if (bal != null) {
                                    Text(
                                        text = "Còn lại khả dụng (${data.leaveYear}): ${LeaveContract.formatHalfDayUnits(bal.availableUnits)}",
                                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Đã dùng: ${LeaveContract.formatHalfDayUnits(bal.consumedUnits)} · Giữ chỗ: ${LeaveContract.formatHalfDayUnits(bal.reservedUnits)} · Tổng cấp: ${LeaveContract.formatHalfDayUnits(bal.totalGrantedUnits)}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Tổng đã duyệt kỳ này: ${LeaveContract.formatHalfDayUnits(data.totalApprovedUnits)} · Tổng đơn: ${data.total}",
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("leave_employee_history_total_approved")
                                )
                            }
                        }
                    }

                    when {
                        loading && data == null -> {
                            HrpSkeletonCard(lines = 3)
                            HrpSkeletonCard(lines = 2)
                        }
                        !error.isNullOrBlank() -> {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("leave_employee_history_error")
                            )
                        }
                        data == null || data.items.isEmpty() -> {
                            Text(
                                text = "Không có đơn nghỉ phép nào trong kỳ đã chọn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .testTag("leave_employee_history_empty")
                            )
                        }
                        else -> {
                            data.items.forEach { item ->
                                val stColor = leaveStatusColor(item.status)
                                val daysLine = item.days.joinToString(", ") { d ->
                                    "${LeaveContract.formatIsoDateVi(d.leaveDate)} (${LeaveContract.leaveSessionShortLabel(d.sessionCode)} · ${LeaveContract.leaveTypeShortLabel(d.leaveType)})"
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .hrpMutedTile(cornerRadius = 10.dp)
                                        .padding(10.dp)
                                        .testTag("leave_history_item_${item.requestId}")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = LeaveContract.formatHalfDayUnits(item.requestedUnits),
                                                style = MaterialTheme.typography.labelLarge.tabularNums(),
                                                fontWeight = FontWeight.Bold
                                            )
                                            HrpStatusBadge(
                                                text = LeaveContract.leaveRequestStatusLabel(item.status),
                                                tint = stColor
                                            )
                                        }
                                        Text(
                                            text = "Ngày nghỉ: $daysLine",
                                            style = MaterialTheme.typography.bodySmall.tabularNums()
                                        )
                                        if (item.reason.isNotBlank()) {
                                            Text(
                                                text = "Lý do: ${item.reason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        item.decisionReason?.takeIf { it.isNotBlank() }?.let { dr ->
                                            Text(
                                                text = "Phản hồi duyệt: $dr",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (totalPages > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onSelectPage((page - 1).coerceAtLeast(1)) },
                            enabled = !loading && page > 1,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("leave_employee_history_prev_btn")
                        ) {
                            Text("Trước")
                        }
                        Text(
                            text = "Trang $page / $totalPages",
                            style = MaterialTheme.typography.labelMedium.tabularNums()
                        )
                        OutlinedButton(
                            onClick = { onSelectPage((page + 1).coerceAtMost(totalPages)) },
                            enabled = !loading && page < totalPages,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("leave_employee_history_next_btn")
                        ) {
                            Text("Sau")
                        }
                    }
                }
            }
        }
    }
}

private fun leaveStatusColor(status: String): Color =
    when (status.trim().uppercase(Locale.ROOT)) {
        "APPROVED" -> SemanticColors.SuccessLight
        "PENDING" -> SemanticColors.WarningLight
        "REJECTED", "CANCELLED" -> SemanticColors.ErrorLight
        else -> Color(0xFF64748B)
    }

private fun explanationSlotStatusColor(slotStatus: String): Color =
    when (slotStatus.trim().uppercase(Locale.ROOT)) {
        "ON_TIME", "EXPLAINED_APPROVED" -> SemanticColors.SuccessLight
        "OUT_OF_GRACE", "EXPLAINED_PENDING" -> SemanticColors.WarningLight
        "MISSING", "EXPLAINED_REJECTED" -> SemanticColors.ErrorLight
        else -> Color(0xFF64748B)
    }

@Composable
private fun AttendanceExplanationTabContent(
    actor: AppActor,
    viewModel: MiniBiViewModel
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val selectedDate by viewModel.explanationSelectedDate.collectAsStateWithLifecycle()
    val overview by viewModel.myExplanationsOverview.collectAsStateWithLifecycle()
    val loading by viewModel.myExplanationsLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.myExplanationsError.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.explanationMutationBusy.collectAsStateWithLifecycle()
    val mutationError by viewModel.explanationMutationError.collectAsStateWithLifecycle()

    var activeSubmitSlot by remember { mutableStateOf<AttendanceExplanationDaySlotEvaluationProjection?>(null) }
    var activeSubmitSlotIndex by remember { mutableStateOf(1) }
    var submitReasonInput by remember { mutableStateOf("") }
    var localSubmitError by remember { mutableStateOf<String?>(null) }
    var expandedItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (overview == null && !loading) {
            viewModel.refreshMyAttendanceExplanations(businessDate = selectedDate)
        }
    }

    val todayIso = overview?.todayLocal ?: AttendanceExplanationContract.todayVietnamIsoDate()
    val explanationMarkedDates = remember(overview) {
        overview?.items?.mapTo(linkedSetOf()) { it.businessDate }.orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explanation_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (errorMsg != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_overview_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.refreshMyAttendanceExplanations(businessDate = selectedDate) },
                            modifier = Modifier.testTag("explanation_overview_retry_button")
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }
        }

        if (mutationError != null && activeSubmitSlot == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_mutation_error_banner")
                ) {
                    Text(
                        text = mutationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .testTag("explanation_header_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HrpDesignTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GIẢI TRÌNH CHẤM CÔNG",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Giải trình chấm công",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                HrpHaptics.tick(haptic)
                                viewModel.refreshMyAttendanceExplanations(businessDate = selectedDate)
                            },
                            enabled = !loading && !mutationBusy,
                            modifier = Modifier.testTag("explanation_refresh_button")
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Làm mới giải trình"
                                )
                            }
                        }
                    }

                    Text(
                        text = "Chọn ngày cần kiểm tra để gửi giải trình cho các mốc thiếu chấm công hoặc ngoài khung giờ quy định.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HrpWeekStripDateSelector(
                        selectedDateIso = minOf(selectedDate, todayIso),
                        todayIso = todayIso,
                        allowFutureDates = false,
                        showTodayChip = false,
                        markedDates = explanationMarkedDates,
                        wrapInCardSurface = false,
                        tagPrefix = "explanation_week_strip",
                        onSelectDate = { picked ->
                            viewModel.setExplanationSelectedDate(minOf(picked, todayIso))
                        }
                    )

                    val currentOverview = overview
                    if (currentOverview != null) {
                        val dayEval = currentOverview.dayEvaluation
                        val friendlyProfileName = friendlyExplanationProfileName(
                            rawName = dayEval.resolvedProfileDisplayName(),
                            profileCode = dayEval.policyProfileCodeUsed
                        )
                        val profileModeBadge = if (dayEval.policyIsDefaultUsed) {
                            "Mặc định công ty"
                        } else {
                            "Nhóm cấu hình riêng"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 12.dp)
                                .testTag("explanation_policy_profile_summary_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Bảng chấm công áp dụng: $friendlyProfileName",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    HrpStatusBadge(
                                        text = profileModeBadge,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "Khung giờ chuẩn: ${friendlyScheduleTimesSummary(dayEval.slots)}",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val routing = currentOverview.routing
                        val approverName = routing.primaryApprover?.resolvedDisplayName() ?: "Hàng đợi Admin / BGĐ"
                        val routeLabel = LeaveContract.leaveRouteKindLabel(
                            routeKind = routing.routeKind,
                            teamName = routing.teamName,
                            unitKind = routing.unitKind
                        )
                        val fallbackLabel = LeaveContract.leaveFallbackReasonLabel(routing.fallbackReason)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 12.dp)
                                .testTag("explanation_routing_summary_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Người duyệt chính: $approverName",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Luồng xét duyệt: $routeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!fallbackLabel.isNullOrBlank()) {
                                    Text(
                                        text = "Lưu ý chuyển tiếp: $fallbackLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.WarningLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val currentOverview = overview
        if (loading && currentOverview == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HrpSkeletonCard(lines = 4)
                    HrpSkeletonCard(lines = 3)
                }
            }
        }

        if (currentOverview != null) {
            val dayEval = currentOverview.dayEvaluation
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_day_slots_header"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Các mốc chấm công ngày ${LeaveContract.formatIsoDateVi(dayEval.businessDate)}",
                        style = MaterialTheme.typography.titleMedium.tabularNums(),
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = friendlyExplanationProfileBadgeLabel(dayEval),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("explanation_dynamic_slot_count_badge")
                        )
                    }
                }
            }

            itemsIndexed(
                items = dayEval.slots,
                key = { _, slot -> "${dayEval.businessDate}_${slot.slotCode}" }
            ) { index, slot ->
                AttendanceExplanationDaySlotCard(
                    slot = slot,
                    fallbackIndex = index + 1,
                    canSubmitExplanation = currentOverview.viewer.canSubmitExplanation,
                    busy = mutationBusy,
                    onOpenSubmitDialog = {
                        HrpHaptics.tick(haptic)
                        viewModel.clearExplanationMutationError()
                        localSubmitError = null
                        submitReasonInput = ""
                        activeSubmitSlotIndex = index + 1
                        activeSubmitSlot = slot
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lịch sử giải trình của tôi (${currentOverview.pagination.totalRows})",
                    style = MaterialTheme.typography.titleMedium.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("explanation_history_header")
                )
            }

            if (currentOverview.items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .testTag("explanation_history_empty_card")
                    ) {
                        Text(
                            text = "Bạn chưa gửi giải trình chấm công nào.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = currentOverview.items,
                    key = { _, item -> item.explanationId }
                ) { _, item ->
                    AttendanceMyExplanationHistoryCard(
                        item = item,
                        expanded = expandedItemId == item.explanationId,
                        onToggleExpand = {
                            expandedItemId = if (expandedItemId == item.explanationId) null else item.explanationId
                        }
                    )
                }
            }
        }
    }

    val targetSlot = activeSubmitSlot
    val currentOverview = overview
    if (targetSlot != null && currentOverview != null) {
        val targetDate = currentOverview.dayEvaluation.businessDate
        val friendlySlotTitle = friendlyExplanationSlotTitle(
            slotLabel = targetSlot.slotLabel,
            slotCode = targetSlot.slotCode,
            fallbackIndex = activeSubmitSlotIndex
        )
        val friendlyProfileTitle = friendlyExplanationProfileName(
            rawName = currentOverview.dayEvaluation.resolvedProfileDisplayName(),
            profileCode = currentOverview.dayEvaluation.policyProfileCodeUsed
        )
        Dialog(
            onDismissRequest = {
                if (!mutationBusy) {
                    activeSubmitSlot = null
                    localSubmitError = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                    .testTag("explanation_submit_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Gửi giải trình chấm công",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Ngày chấm công: ${LeaveContract.formatIsoDateVi(targetDate)}",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Bảng chấm công: $friendlyProfileTitle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Mốc giải trình: $friendlySlotTitle · ${targetSlot.targetTime} (${AttendanceExplanationContract.sessionLabel(targetSlot.sessionCode)})",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Khung giờ cho phép: ${
                                    AttendanceExplanationContract.formatGraceWindow(
                                        targetSlot.targetTime,
                                        targetSlot.graceBeforeMinutes,
                                        targetSlot.graceAfterMinutes
                                    )
                                }",
                                style = MaterialTheme.typography.bodySmall.tabularNums()
                            )
                            Text(
                                text = "Trạng thái gốc: ${AttendanceExplanationContract.originalSlotStatusLabel(targetSlot.originalSlotStatus)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = explanationSlotStatusColor(targetSlot.originalSlotStatus),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = submitReasonInput,
                        onValueChange = {
                            submitReasonInput = it
                            localSubmitError = null
                        },
                        label = { Text("Lý do giải trình (3 - 500 ký tự) *") },
                        placeholder = { Text("Nhập lý do thực tế (ví dụ: kẹt xe, đi công tác tại dự án, lỗi mạng...)") },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !mutationBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explanation_reason_input")
                    )

                    Text(
                        text = "${submitReasonInput.trim().length}/${AttendanceExplanationContract.REASON_MAX_LENGTH} ký tự",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val effectiveErr = localSubmitError ?: mutationError
                    if (!effectiveErr.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explanation_submit_dialog_error")
                        ) {
                            Text(
                                text = effectiveErr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                activeSubmitSlot = null
                                localSubmitError = null
                            },
                            enabled = !mutationBusy,
                            modifier = Modifier.testTag("explanation_submit_cancel_button")
                        ) {
                            Text("Hủy")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val validationMsg = AttendanceExplanationContract.validateSubmitInput(
                                    businessDate = targetDate,
                                    slotCode = targetSlot.slotCode,
                                    reason = submitReasonInput,
                                    todayLocal = currentOverview.todayLocal
                                )
                                if (validationMsg != null) {
                                    localSubmitError = validationMsg
                                    return@Button
                                }
                                viewModel.submitAttendanceExplanation(
                                    businessDate = targetDate,
                                    slotCode = targetSlot.slotCode,
                                    reason = submitReasonInput,
                                    onSuccess = {
                                        activeSubmitSlot = null
                                        submitReasonInput = ""
                                        localSubmitError = null
                                    }
                                )
                            },
                            enabled = !mutationBusy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("explanation_submit_confirm_button")
                        ) {
                            Text(if (mutationBusy) "Đang gửi..." else "Gửi giải trình")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceExplanationDaySlotCard(
    slot: AttendanceExplanationDaySlotEvaluationProjection,
    fallbackIndex: Int,
    canSubmitExplanation: Boolean,
    busy: Boolean,
    onOpenSubmitDialog: () -> Unit
) {
    val badgeColor = explanationSlotStatusColor(slot.slotStatus)
    val friendlyTitle = friendlyExplanationSlotTitle(
        slotLabel = slot.slotLabel,
        slotCode = slot.slotCode,
        fallbackIndex = fallbackIndex
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .testTag("explanation_slot_card_${slot.slotCode}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = friendlyTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = slot.targetTime,
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${AttendanceExplanationContract.sessionLabel(slot.sessionCode)} · Khung cho phép: ${
                            AttendanceExplanationContract.formatGraceWindow(
                                slot.targetTime,
                                slot.graceBeforeMinutes,
                                slot.graceAfterMinutes
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                HrpStatusBadge(
                    text = AttendanceExplanationContract.slotStatusLabel(slot.slotStatus),
                    tint = badgeColor,
                    modifier = Modifier.testTag("explanation_slot_status_${slot.slotCode}")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (slot.checkins.isEmpty()) {
                    Text(
                        text = "Chưa có lượt chấm công gắn vào mốc này.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        slot.checkins.forEach { checkin ->
                            val deviationLabel = AttendanceExplanationContract.formatDeviationBadge(checkin)
                            val distanceText = checkin.distanceMeters?.let { " · ${it}m" }.orEmpty()
                            Text(
                                text = "• Lần #${checkin.sequenceInDay} lúc ${checkin.timeLocal.ifBlank { checkin.capturedAtLocal }}" +
                                    (if (!deviationLabel.isNullOrBlank()) " ($deviationLabel)" else "") +
                                    distanceText,
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            val existingExp = slot.explanation
            if (existingExp != null) {
                val expColor = leaveStatusColor(existingExp.status)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = expColor.copy(alpha = 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_slot_existing_${slot.slotCode}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Giải trình đã gửi: ${AttendanceExplanationContract.explanationStatusLabel(existingExp.status)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = expColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Lý do: ${existingExp.reason}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (!existingExp.decidedByDisplayName.isNullOrBlank() || !existingExp.decisionNote.isBlank()) {
                            Text(
                                text = "Người duyệt: ${existingExp.decidedByDisplayName ?: "--"}" +
                                    (if (existingExp.decisionNote.isNotBlank()) " · Phản hồi: ${existingExp.decisionNote}" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (slot.eligibleForExplanation && canSubmitExplanation) {
                Button(
                    onClick = onOpenSubmitDialog,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("explanation_open_submit_btn_${slot.slotCode}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gửi giải trình")
                }
            }
        }
    }
}

@Composable
private fun AttendanceMyExplanationHistoryCard(
    item: AttendanceExplanationItemProjection,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val statusColor = leaveStatusColor(item.status)
    val friendlySlot = friendlyExplanationSlotTitle(
        slotLabel = item.slotLabel,
        slotCode = item.slotCode,
        fallbackIndex = item.slotIndex
    )
    val friendlyProfile = friendlyExplanationProfileName(
        rawName = item.resolvedProfileDisplayName(),
        profileCode = item.policyProfileCodeUsed
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .clickable { onToggleExpand() }
            .testTag("explanation_my_item_card_${item.explanationId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${LeaveContract.formatIsoDateVi(item.businessDate)} · $friendlySlot · ${item.targetTime}",
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                HrpStatusBadge(
                    text = AttendanceExplanationContract.explanationStatusLabel(item.status),
                    tint = statusColor,
                    modifier = Modifier.testTag("explanation_my_item_status_${item.explanationId}")
                )
            }

            Text(
                text = "Bảng chấm công: $friendlyProfile · Mốc gốc: ${AttendanceExplanationContract.originalSlotStatusLabel(item.originalSlotStatus)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Lý do giải trình: ${item.reason}",
                style = MaterialTheme.typography.bodySmall
            )

            if (item.decidedBy != null || item.decisionNote.isNotBlank() || !item.decidedAtLocal.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .testTag("explanation_my_item_feedback_${item.explanationId}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Người duyệt: ${item.decidedBy?.resolvedDisplayName() ?: "--"} (${item.decidedAtLocal ?: item.decidedAt?.let { formatIsoToVietnamDateTime(it) } ?: "--"})",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Nội dung phản hồi: ${item.decisionNote.ifBlank { "Không có ghi chú phản hồi" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = "Thời điểm gửi: ${item.submittedAtLocal.ifBlank { formatIsoToVietnamDateTime(item.submittedAt) }}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.events.isNotEmpty()) {
                        item.events.forEach { ev ->
                            Text(
                                text = "• ${AttendanceExplanationContract.auditEventTypeLabel(ev.eventType)} bởi ${ev.actorDisplayName ?: "Hệ thống"} (${ev.createdAtLocal.ifBlank { formatIsoToVietnamDateTime(ev.createdAt) }}): ${ev.note}",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceExplanationApprovalTabContent(
    actor: AppActor,
    viewModel: MiniBiViewModel
) {
    val haptic = LocalHapticFeedback.current
    val inbox by viewModel.explanationApprovalInbox.collectAsStateWithLifecycle()
    val loading by viewModel.explanationInboxLoading.collectAsStateWithLifecycle()
    val errorMsg by viewModel.explanationInboxError.collectAsStateWithLifecycle()
    val statusFilter by viewModel.explanationInboxStatusFilter.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.explanationMutationBusy.collectAsStateWithLifecycle()
    val mutationError by viewModel.explanationMutationError.collectAsStateWithLifecycle()

    var expandedItemId by remember { mutableStateOf<String?>(null) }
    var decisionDialogState by remember {
        mutableStateOf<Pair<AttendanceExplanationItemProjection, String>?>(null)
    }
    var decisionNoteInput by remember { mutableStateOf("") }
    var localDialogError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (inbox == null && !loading) {
            viewModel.refreshExplanationApprovalInbox(statusFilter = statusFilter, page = 1)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("explanation_approval_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .testTag("explanation_approval_header_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HrpDesignTokens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HỘP THƯ PHÊ DUYỆT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Duyệt giải trình",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val pendingCount = inbox?.pagination?.pendingCount ?: 0
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = SemanticColors.WarningLight.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("explanation_inbox_pending_count")
                        ) {
                            Text(
                                text = "Chờ duyệt: $pendingCount",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = SemanticColors.WarningLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AttendanceExplanationContract.APPROVAL_STATUS_FILTERS.forEach { filterCode ->
                            FilterChip(
                                selected = statusFilter == filterCode,
                                onClick = {
                                    HrpHaptics.tick(haptic)
                                    viewModel.setExplanationInboxFilter(filterCode)
                                },
                                shape = CircleShape,
                                label = { Text(AttendanceExplanationContract.statusFilterLabel(filterCode)) },
                                modifier = Modifier.testTag("explanation_filter_chip_$filterCode")
                            )
                        }
                    }
                }
            }
        }

        if (errorMsg != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_inbox_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.refreshExplanationApprovalInbox() },
                            modifier = Modifier.testTag("explanation_inbox_retry_button")
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            }
        }

        if (mutationError != null && decisionDialogState == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explanation_approval_mutation_error_banner")
                ) {
                    Text(
                        text = mutationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        val currentInbox = inbox
        if (loading && currentInbox == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HrpSkeletonCard(lines = 4)
                    HrpSkeletonCard(lines = 3)
                }
            }
        } else if (currentInbox != null) {
            if (currentInbox.items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .testTag("explanation_inbox_empty_card")
                    ) {
                        Text(
                            text = "Không có giải trình chấm công nào trong bộ lọc hiện tại.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = currentInbox.items,
                    key = { _, item -> item.explanationId }
                ) { _, item ->
                    val isExpanded = expandedItemId == item.explanationId
                    val isSelfRequest = item.appUserId.equals(actor.appUserId, ignoreCase = true)
                    val canAct = item.canDecide &&
                        item.status.equals("PENDING", ignoreCase = true) &&
                        !isSelfRequest
                    val requesterName = item.requester.resolvedDisplayName()
                    val friendlySlotLabel = friendlyExplanationSlotTitle(
                        slotLabel = item.slotLabel,
                        slotCode = item.slotCode,
                        fallbackIndex = item.slotIndex
                    )
                    val friendlyProfileName = friendlyExplanationProfileName(
                        rawName = item.resolvedProfileDisplayName(),
                        profileCode = item.policyProfileCodeUsed
                    )

                    val deduplicatedMetaParts = buildList {
                        val seenLower = HashSet<String>()
                        listOf(
                            item.routedTeam.teamName,
                            item.requester.loginId,
                            item.requester.personnelCode
                        ).forEach { candidate ->
                            val clean = candidate?.trim().orEmpty()
                            if (clean.isNotEmpty() && seenLower.add(clean.lowercase(Locale.ROOT))) {
                                add(clean)
                            }
                        }
                    }
                    val subMeta = deduplicatedMetaParts.joinToString(" · ")

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .testTag("explanation_approval_card_${item.explanationId}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HrpDesignTokens.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Khối 1: Header Nhân sự (Avatar + Tên + Meta không trùng lặp + Status Badge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HrpInitialsAvatar(
                                        fullName = requesterName,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = requesterName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (subMeta.isNotEmpty()) {
                                            Text(
                                                text = subMeta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                val statusColor = leaveStatusColor(item.status)
                                Spacer(modifier = Modifier.width(8.dp))
                                HrpStatusBadge(
                                    text = AttendanceExplanationContract.explanationStatusLabel(item.status),
                                    tint = statusColor,
                                    modifier = Modifier.testTag("explanation_approval_status_${item.explanationId}")
                                )
                            }

                            // Khối 2: Thời gian mục tiêu trọn vẹn (không bị cắt mất giờ) & Chấm công thực tế
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = 10.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${LeaveContract.formatIsoDateVi(item.businessDate)} · $friendlySlotLabel · ${item.targetTime}",
                                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        HrpStatusBadge(
                                            text = AttendanceExplanationContract.originalSlotStatusLabel(item.originalSlotStatus),
                                            tint = explanationSlotStatusColor(item.originalSlotStatus)
                                        )
                                    }

                                    val actualSummary = if (item.actualCheckins.isNotEmpty()) {
                                        val joined = item.actualCheckins.joinToString("; ") { checkin ->
                                            val dev = AttendanceExplanationContract.formatDeviationBadge(checkin)
                                            "Chấm lúc ${checkin.timeLocal.ifBlank { checkin.capturedAtLocal }}" +
                                                (if (!dev.isNullOrBlank()) " ($dev)" else "")
                                        }
                                        "Thực tế: $joined"
                                    } else {
                                        "Thực tế: Chưa có lượt chấm ở mốc này"
                                    }
                                    Text(
                                        text = actualSummary,
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Khối 3: Hộp Lý do giải trình nổi bật
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "LÝ DO GIẢI TRÌNH",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (item.decidedBy != null || item.decisionNote.isNotBlank()) {
                                Text(
                                    text = "Phản hồi xét duyệt (${item.decidedBy?.resolvedDisplayName() ?: "--"}): ${item.decisionNote.ifBlank { "Không có ghi chú" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Khối 4: Hàng nút hành động
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        expandedItemId = if (isExpanded) null else item.explanationId
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("explanation_approval_detail_btn_${item.explanationId}")
                                ) {
                                    Text(if (isExpanded) "Thu gọn" else "Chi tiết")
                                }

                                if (canAct) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                HrpHaptics.tick(haptic)
                                                viewModel.clearExplanationMutationError()
                                                localDialogError = null
                                                decisionNoteInput = ""
                                                decisionDialogState = item to "REJECT"
                                            },
                                            enabled = !mutationBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SemanticColors.ErrorLight.copy(alpha = 0.14f),
                                                contentColor = SemanticColors.ErrorLight
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            modifier = Modifier.testTag("explanation_reject_btn_${item.explanationId}")
                                        ) {
                                            Text("Từ chối", fontWeight = FontWeight.SemiBold)
                                        }
                                        Button(
                                            onClick = {
                                                HrpHaptics.tick(haptic)
                                                viewModel.clearExplanationMutationError()
                                                localDialogError = null
                                                decisionNoteInput = ""
                                                decisionDialogState = item to "APPROVE"
                                            },
                                            enabled = !mutationBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SemanticColors.SuccessLight,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("explanation_approve_btn_${item.explanationId}")
                                        ) {
                                            Text("Duyệt", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            // Khối 5: Chi tiết mở rộng sạch sẽ không lộ mã kỹ thuật
                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .testTag("explanation_approval_detail_panel_${item.explanationId}"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Text(
                                        text = "Bảng công áp dụng: $friendlyProfileName · Khung cho phép: ${
                                            AttendanceExplanationContract.formatGraceWindow(
                                                item.targetTime,
                                                item.graceBeforeMinutes,
                                                item.graceAfterMinutes
                                            )
                                        }",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Luồng định tuyến: ${
                                            LeaveContract.leaveRouteKindLabel(
                                                routeKind = item.routeKind,
                                                teamName = item.routedTeam.teamName,
                                                unitKind = item.unitKindSnapshot
                                            )
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val fallbackText = LeaveContract.leaveFallbackReasonLabel(item.fallbackReason)
                                    if (!fallbackText.isNullOrBlank()) {
                                        Text(
                                            text = "Lý do chuyển tiếp: $fallbackText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticColors.WarningLight
                                        )
                                    }
                                    if (item.events.isNotEmpty()) {
                                        Text(
                                            text = "Lịch sử xử lý:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        item.events.forEach { ev ->
                                            Text(
                                                text = "• ${AttendanceExplanationContract.auditEventTypeLabel(ev.eventType)} — ${ev.actorDisplayName ?: "Hệ thống"} (${ev.createdAtLocal.ifBlank { formatIsoToVietnamDateTime(ev.createdAt) }}): ${ev.note}",
                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val dialogTarget = decisionDialogState
    if (dialogTarget != null) {
        val (targetItem, decision) = dialogTarget
        val dialogSlotTitle = friendlyExplanationSlotTitle(
            slotLabel = targetItem.slotLabel,
            slotCode = targetItem.slotCode,
            fallbackIndex = targetItem.slotIndex
        )
        val dialogProfileName = friendlyExplanationProfileName(
            rawName = targetItem.resolvedProfileDisplayName(),
            profileCode = targetItem.policyProfileCodeUsed
        )
        Dialog(
            onDismissRequest = {
                if (!mutationBusy) {
                    decisionDialogState = null
                    localDialogError = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                    .testTag("explanation_decision_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (decision == "APPROVE") {
                            "Duyệt giải trình chấm công"
                        } else {
                            "Từ chối giải trình chấm công"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Nhân sự: ${targetItem.requester.resolvedDisplayName()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${LeaveContract.formatIsoDateVi(targetItem.businessDate)} · $dialogSlotTitle · ${targetItem.targetTime} ($dialogProfileName)",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Lý do giải trình: ${targetItem.reason}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    OutlinedTextField(
                        value = decisionNoteInput,
                        onValueChange = {
                            decisionNoteInput = it
                            localDialogError = null
                        },
                        label = { Text("Ghi chú phản hồi (tối đa 500 ký tự)") },
                        placeholder = { Text("Nhập nội dung phản hồi cho nhân viên (nếu có)...") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !mutationBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explanation_decision_note_input")
                    )

                    val effectiveError = localDialogError ?: mutationError
                    if (!effectiveError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explanation_decision_dialog_error")
                        ) {
                            Text(
                                text = effectiveError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                decisionDialogState = null
                                localDialogError = null
                            },
                            enabled = !mutationBusy,
                            modifier = Modifier.testTag("explanation_decision_cancel_button")
                        ) {
                            Text("Đóng")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val validationMsg = AttendanceExplanationContract.validateDecisionInput(
                                    actorAppUserId = actor.appUserId,
                                    item = targetItem,
                                    decision = decision,
                                    decisionNote = decisionNoteInput
                                )
                                if (validationMsg != null) {
                                    localDialogError = validationMsg
                                    return@Button
                                }
                                viewModel.decideAttendanceExplanation(
                                    item = targetItem,
                                    decision = decision,
                                    decisionNote = decisionNoteInput.trim().ifEmpty { null },
                                    onSuccess = {
                                        decisionDialogState = null
                                        decisionNoteInput = ""
                                        localDialogError = null
                                    }
                                )
                            },
                            enabled = !mutationBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (decision == "APPROVE") SemanticColors.SuccessLight else SemanticColors.ErrorLight,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("explanation_decision_confirm_button")
                        ) {
                            Text(
                                when {
                                    mutationBusy -> "Đang xử lý..."
                                    decision == "APPROVE" -> "Xác nhận duyệt"
                                    else -> "Xác nhận từ chối"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openIsoDatePicker(
    context: Context,
    initialIsoDate: String,
    onDatePicked: (String) -> Unit
) {
    val parts = initialIsoDate.trim().split("-")
    val cal = Calendar.getInstance()
    val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val monthZeroBased = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    val dayOfMonth = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)

    DatePickerDialog(
        context,
        { _, pickedYear, pickedMonthZeroBased, pickedDay ->
            val formatted = "%04d-%02d-%02d".format(
                Locale.US,
                pickedYear,
                pickedMonthZeroBased + 1,
                pickedDay
            )
            onDatePicked(formatted)
        },
        year,
        monthZeroBased.coerceIn(0, 11),
        dayOfMonth.coerceIn(1, 31)
    ).show()
}
