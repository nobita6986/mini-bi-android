package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AppActor
import com.example.data.CatalogBankOption
import com.example.data.CccdQrDecoder
import com.example.data.CrmContract
import com.example.data.CrmPendingHandoffItem
import com.example.data.CrmPendingHandoffsResponse
import com.example.data.CrmQldaPendingDisputeItem
import com.example.data.DirectEditFileState
import com.example.data.DirectEditFileStatus
import com.example.data.DirectEditFormInput
import com.example.data.DirectEntryCatalog
import com.example.data.DirectEntryContract
import com.example.data.MergedBankCatalogOption
import com.example.data.NewWorkerEntryDraft
import com.example.data.OwnSubmissionItem
import com.example.data.PendingDuplicateCccdSubmission
import com.example.data.SalaryAdvanceActorContext
import com.example.data.SalaryAdvanceCompletionFilter
import com.example.data.SalaryAdvanceContract
import com.example.data.SalaryAdvanceEventItem
import com.example.data.SalaryAdvanceEvidenceVersionItem
import com.example.data.SalaryAdvanceManagedProjectOption
import com.example.data.SalaryAdvanceRequestDetail
import com.example.data.SalaryAdvanceRequestSummary
import com.example.data.SalaryAdvanceWorkerHistoryItem
import com.example.data.SalaryAdvanceWorkerHistoryResponse
import com.example.data.SalaryAdvanceWorkerOption
import com.example.data.StagedDocumentRef
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerLookupState
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerProfileSearchItem
import com.example.data.WorkerProfileSummary
import com.example.data.WorkerSourceMode
import com.example.data.WorkerTransferNotificationItem
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpCompactFab
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpIsoDateUtils
import com.example.ui.components.HrpLightboxImageTarget
import com.example.ui.components.HrpSegmentedTabGroup
import com.example.ui.components.HrpZoomableImageLightboxDialog
import com.example.ui.components.HrpSegmentedTabItem
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpSoftTonalButton
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpTonalChip
import com.example.ui.components.HrpUnderlineTabs
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.launch

private val ENTRY_STATUS_OPTIONS = listOf("Đang làm", "Đang chờ việc")
private val GENDER_OPTIONS = DirectEntryContract.DIRECT_ENTRY_GENDER_OPTIONS
private val WORK_STATUS_FILTER_OPTIONS = listOf(
    "ON" to "Đang làm",
    "UNCONFIRMED" to "Đang chờ việc",
    "OFF" to "Đã nghỉ"
)

internal fun submissionStateUiLabel(state: String): String = when (state.trim().uppercase()) {
    "DRAFT" -> "Bản nháp (chưa gửi chính thức)"
    "REVIEW" -> "Đang chờ duyệt"
    "SUBMITTED" -> "Đã gửi chính thức"
    else -> state
}

private fun sanitizeSingleLineInput(raw: String, maxLen: Int): String =
    raw.filter { ch -> ch.code >= 32 && ch.code != 127 }.take(maxLen)

private fun sanitizeMultiLineInput(raw: String, maxLen: Int): String =
    raw.filter { ch -> (ch.code >= 32 && ch.code != 127) || ch == '\n' || ch == '\t' }.take(maxLen)

private fun sanitizePhoneInput(raw: String): String =
    raw.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' || ch == '.' || ch == '(' || ch == ')' }
        .take(64)

internal fun startOfDayLocalMillis(isoDate: String): Long? {
    val parts = isoDate.trim().split('-')
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val day = parts.getOrNull(2)?.toIntOrNull() ?: return null
    return runCatching {
        java.util.Calendar.getInstance().apply {
            set(year, month - 1, day, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }.getOrNull()
}

internal fun showConstrainedIsoDatePickerDialog(
    context: android.content.Context,
    currentUiOrIso: String,
    fallbackIso: String,
    minDateIso: String? = null,
    maxDateIso: String? = null,
    onPickedIso: (String) -> Unit
) {
    val currentIso = runCatching { DirectEntryContract.uiDateToIsoDate(currentUiOrIso) }.getOrNull()
        ?: DirectEntryContract.normalizeStrictIsoDateOrNull(fallbackIso)
        ?: DirectEntryContract.todayIsoInHcm()
    val safeMinIso = DirectEntryContract.normalizeStrictIsoDateOrNull(minDateIso)
    val rawMaxIso = DirectEntryContract.normalizeStrictIsoDateOrNull(maxDateIso)
    val safeMaxIso = if (safeMinIso != null && rawMaxIso != null && rawMaxIso < safeMinIso) {
        safeMinIso
    } else {
        rawMaxIso
    }
    var initIso = currentIso
    if (safeMaxIso != null && initIso > safeMaxIso) initIso = safeMaxIso
    if (safeMinIso != null && initIso < safeMinIso) initIso = safeMinIso
    val (initYear, initMonthZero, initDay) = HrpIsoDateUtils.splitYearMonthDay(
        initIso,
        DirectEntryContract.todayIsoInHcm()
    )
    val dialog = android.app.DatePickerDialog(
        context,
        { _, year, monthZeroBased, dayOfMonth ->
            var picked = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
            if (safeMaxIso != null && picked > safeMaxIso) picked = safeMaxIso
            if (safeMinIso != null && picked < safeMinIso) picked = safeMinIso
            onPickedIso(picked)
        },
        initYear,
        initMonthZero,
        initDay
    )
    val minMs = safeMinIso?.let { startOfDayLocalMillis(it) }
    val maxMs = safeMaxIso?.let { HrpIsoDateUtils.endOfDayLocalMillis(it) }
    if (maxMs != null) {
        dialog.datePicker.maxDate = maxMs
    }
    if (minMs != null && (maxMs == null || minMs <= maxMs)) {
        dialog.datePicker.minDate = minMs
    }
    dialog.show()
}

@Composable
internal fun SmartOffDateHelperBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SemanticColors.InfoBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("off_date_suggestion_helper_banner")
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.InfoText,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

data class DropdownOptionItem(
    val id: String,
    val label: String,
    val subtitle: String = "",
    val searchKeywords: String = ""
)

private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val MULTI_SPACE_REGEX = Regex("\\s+")

internal fun normalizeVietnameseForSearch(raw: String): String {
    if (raw.isBlank()) return ""
    val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
    return COMBINING_DIACRITICS_REGEX.replace(decomposed, "")
        .replace('đ', 'd')
        .replace('Đ', 'd')
        .lowercase(Locale.ROOT)
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()
}

internal fun filterDropdownOptions(
    options: List<DropdownOptionItem>,
    query: String
): List<DropdownOptionItem> {
    val normalizedQuery = normalizeVietnameseForSearch(query)
    if (normalizedQuery.isEmpty()) return options
    val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return options

    val matched = options.filter { option ->
        val searchable = normalizeVietnameseForSearch(
            "${option.label} ${option.subtitle} ${option.searchKeywords}"
        )
        tokens.all { token -> searchable.contains(token) }
    }
    return matched.sortedBy { option ->
        val normLabel = normalizeVietnameseForSearch(option.label)
        if (normLabel.startsWith(normalizedQuery)) 0 else 1
    }
}

// ============================================================================
// 1. MÀN HÌNH "CẤP MỚI" (`/direct-entry` - Full-profile v1.1)
// ============================================================================
@Composable
fun DirectEntryNewWorkersScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    onNavigateToWorkersList: () -> Unit,
    onBackToDashboard: () -> Unit,
    onUploadStageFile: ((rowId: String, documentType: String, uri: Uri, onStaged: (StagedDocumentRef) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onDeleteStageId: ((stageId: String) -> Unit)? = null,
    onSubmitValidDrafts: ((validRows: List<NewWorkerEntryDraft>, onSuccess: () -> Unit) -> Unit)? = null
) {
    BackHandler(onBack = onBackToDashboard)

    if (!actor.canAccessNewEntryScreen()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Bạn không có quyền truy cập chức năng Cấp mới hồ sơ NLĐ.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tài khoản hiện tại không được phân quyền tạo mới và gửi hồ sơ người lao động.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val catalogLoading by viewModel.catalogLoading.collectAsStateWithLifecycle()
    val catalogError by viewModel.catalogError.collectAsStateWithLifecycle()
    val ownSubmissions by viewModel.ownSubmissions.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.workerMutationBusy.collectAsStateWithLifecycle()
    val mutationError by viewModel.workerMutationError.collectAsStateWithLifecycle()
    val pendingDuplicateSubmission by viewModel.pendingDuplicateCccdSubmission.collectAsStateWithLifecycle()
    val profileSaveStatusMessage by viewModel.profileSaveStatusMessage.collectAsStateWithLifecycle()
    val photoUploadStatusMessage by viewModel.photoUploadStatusMessage.collectAsStateWithLifecycle()
    val backgroundUploadActiveCount by viewModel.backgroundUploadActiveCount.collectAsStateWithLifecycle()
    val hasFailedBackgroundUploads by viewModel.hasFailedBackgroundUploads.collectAsStateWithLifecycle()
    val workerIdentitySupported by viewModel.workerIdentitySupported.collectAsStateWithLifecycle()
    val enforceWorkerIdentity = workerIdentitySupported && onSubmitValidDrafts == null

    val effectiveUploadStageFile: (String, String, Uri, (StagedDocumentRef) -> Unit, (String) -> Unit) -> Unit =
        onUploadStageFile ?: { _, documentType, uri, onStaged, onError ->
            viewModel.prepareLocalStageDocument(documentType, uri, onStaged, onError)
        }
    val effectiveDiscardRef: (StagedDocumentRef?) -> Unit = { ref ->
        if (ref != null) {
            if (onDeleteStageId != null) {
                if (ref.stageId.isNotBlank()) onDeleteStageId(ref.stageId)
            } else {
                viewModel.discardDraftAttachment(ref)
            }
        }
    }

    LaunchedEffect(actor.appUserId) {
        viewModel.loadCatalogIfNeeded(actor = actor)
        if ("uploader" in actor.safeAllowedWorkerTabs || actor.hasCapability("submission_create")) {
            viewModel.refreshOwnSubmissionsForHistory(actor = actor)
        }
    }

    var showBatchHistoryDialog by remember { mutableStateOf(false) }
    var scanningQrRowId by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val draftRows = remember(viewModel) {
        viewModel.ensureInitialNewWorkerDraftRow(catalog, actorOverride = actor)
        viewModel.newWorkerDraftRows
    }
    if (draftRows.isEmpty()) {
        viewModel.ensureInitialNewWorkerDraftRow(catalog, actorOverride = actor)
    }

    LaunchedEffect(catalog) {
        val loadedCatalog = catalog ?: return@LaunchedEffect
        val defaultLabor = DirectEntryContract.defaultSeasonalLaborType(loadedCatalog.laborTypes) ?: return@LaunchedEffect
        for (i in draftRows.indices) {
            val cur = draftRows[i]
            if (cur.laborTypeKey.isBlank()) {
                draftRows[i] = cur.copy(
                    laborTypeKey = defaultLabor.laborTypeKey,
                    laborTypeDisplay = defaultLabor.displayName
                )
            }
        }
    }

    fun attachDocumentUriToRow(rowId: String, documentType: String, uri: Uri) {
        val index = draftRows.indexOfFirst { it.localId == rowId }
        if (index < 0) return
        val existingRef = when (documentType) {
            "WORKER_PORTRAIT" -> draftRows[index].portraitStage
            "CCCD_FRONT" -> draftRows[index].cccdFrontStage
            "CCCD_BACK" -> draftRows[index].cccdBackStage
            "EMPLOYMENT_CONTRACT" -> draftRows[index].contractStage
            "BANK_QR" -> draftRows[index].bankQrStage
            else -> null
        }
        draftRows[index] = draftRows[index].copy(uploadingSlot = documentType, slotError = null)
        effectiveUploadStageFile(
            rowId,
            documentType,
            uri,
            { staged ->
                val currentIdx = draftRows.indexOfFirst { it.localId == rowId }
                if (currentIdx >= 0) {
                    effectiveDiscardRef(existingRef)
                    val cur = draftRows[currentIdx]
                    draftRows[currentIdx] = when (documentType) {
                        "WORKER_PORTRAIT" -> cur.copy(portraitStage = staged, uploadingSlot = null, slotError = null)
                        "CCCD_FRONT" -> cur.copy(cccdFrontStage = staged, uploadingSlot = null, slotError = null)
                        "CCCD_BACK" -> cur.copy(cccdBackStage = staged, uploadingSlot = null, slotError = null)
                        "EMPLOYMENT_CONTRACT" -> cur.copy(contractStage = staged, uploadingSlot = null, slotError = null)
                        "BANK_QR" -> cur.copy(bankQrStage = staged, uploadingSlot = null, slotError = null)
                        else -> cur.copy(uploadingSlot = null)
                    }
                }
            },
            { errMsg ->
                val currentIdx = draftRows.indexOfFirst { it.localId == rowId }
                if (currentIdx >= 0) {
                    draftRows[currentIdx] = draftRows[currentIdx].copy(
                        uploadingSlot = null,
                        slotError = errMsg
                    )
                }
            }
        )
        if (documentType == "CCCD_FRONT" || documentType == "CCCD_BACK") {
            coroutineScope.launch {
                val decoded = runCatching { CccdQrDecoder.decodeFromUri(context, uri) }.getOrNull()
                    ?: return@launch
                val docLabel = if (documentType == "CCCD_FRONT") "CCCD mặt trước" else "CCCD mặt sau"
                viewModel.applyDecodedCccdQrToDraft(
                    localId = rowId,
                    qr = decoded,
                    overwriteExisting = false,
                    sourceLabel = docLabel,
                    actorOverride = actor
                )
            }
        }
    }

    fun attachMultiImagesAsPdfToRow(rowId: String, documentType: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val index = draftRows.indexOfFirst { it.localId == rowId }
        if (index < 0) return
        if (onUploadStageFile != null) {
            attachDocumentUriToRow(rowId, documentType, uris.first())
            return
        }
        val existingRef = when (documentType) {
            "EMPLOYMENT_CONTRACT" -> draftRows[index].contractStage
            else -> null
        }
        draftRows[index] = draftRows[index].copy(uploadingSlot = documentType, slotError = null)
        viewModel.prepareLocalMultiImagePdfStageDocument(
            documentType = documentType,
            uris = uris,
            existingRef = existingRef,
            onPrepared = { staged ->
                val currentIdx = draftRows.indexOfFirst { it.localId == rowId }
                if (currentIdx >= 0) {
                    if (existingRef != null && existingRef.stageId.isNotBlank()) {
                        effectiveDiscardRef(existingRef.copy(localFilePath = null, sourceImagePaths = emptyList()))
                    }
                    val cur = draftRows[currentIdx]
                    draftRows[currentIdx] = when (documentType) {
                        "EMPLOYMENT_CONTRACT" -> cur.copy(contractStage = staged, uploadingSlot = null, slotError = null)
                        else -> cur.copy(uploadingSlot = null)
                    }
                }
            },
            onError = { errMsg ->
                val currentIdx = draftRows.indexOfFirst { it.localId == rowId }
                if (currentIdx >= 0) {
                    draftRows[currentIdx] = draftRows[currentIdx].copy(
                        uploadingSlot = null,
                        slotError = errMsg
                    )
                }
            }
        )
    }

    var pendingFileTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingMultiImageTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val target = pendingFileTarget
        pendingFileTarget = null
        if (uri != null && target != null) {
            attachDocumentUriToRow(target.first, target.second, uri)
        }
    }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        val target = pendingMultiImageTarget
        pendingMultiImageTarget = null
        if (uris.isNotEmpty() && target != null) {
            attachMultiImagesAsPdfToRow(target.first, target.second, uris)
        }
    }

    var pendingCameraCapture by remember { mutableStateOf<Triple<String, String, Uri>?>(null) }
    var pendingCameraPermissionTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capture = pendingCameraCapture
        pendingCameraCapture = null
        if (success && capture != null) {
            if (capture.second == "EMPLOYMENT_CONTRACT") {
                attachMultiImagesAsPdfToRow(capture.first, capture.second, listOf(capture.third))
            } else {
                attachDocumentUriToRow(capture.first, capture.second, capture.third)
            }
        }
    }

    fun startCameraForRowNow(rowId: String, documentType: String) {
        runCatching {
            val dir = File(context.cacheDir, "worker_captures").apply { mkdirs() }
            val file = File(dir, "capture_${documentType.lowercase(Locale.ROOT)}_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraCapture = Triple(rowId, documentType, uri)
            cameraLauncher.launch(uri)
        }.onFailure { err ->
            val currentIdx = draftRows.indexOfFirst { it.localId == rowId }
            if (currentIdx >= 0) {
                draftRows[currentIdx] = draftRows[currentIdx].copy(
                    slotError = "Không thể mở máy ảnh: ${err.message.orEmpty()}"
                )
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingCameraPermissionTarget
        pendingCameraPermissionTarget = null
        if (granted && target != null) {
            startCameraForRowNow(target.first, target.second)
        }
    }

    fun pickDocumentForRow(rowId: String, documentType: String) {
        focusManager.clearFocus()
        keyboardController?.hide()
        pendingFileTarget = rowId to documentType
        val mimeFilter = if (documentType == "EMPLOYMENT_CONTRACT") "application/pdf" else "image/*"
        filePickerLauncher.launch(mimeFilter)
    }

    fun pickMultipleImagesForRow(rowId: String, documentType: String) {
        focusManager.clearFocus()
        keyboardController?.hide()
        pendingMultiImageTarget = rowId to documentType
        multiImagePickerLauncher.launch("image/*")
    }

    fun capturePhotoForRow(rowId: String, documentType: String) {
        focusManager.clearFocus()
        keyboardController?.hide()
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPerm) {
            startCameraForRowNow(rowId, documentType)
        } else {
            pendingCameraPermissionTarget = rowId to documentType
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val validCount = draftRows.count { it.isValidForIntake(enforceWorkerIdentity) }
    val draftBatchCount = ownSubmissions.count { it.state == "DRAFT" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            }
            .testTag("direct_entry_new_workers_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Nhập liệu trực tiếp",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                            HrpStatusBadge(
                                text = "${draftRows.size} dòng",
                                containerColor = SemanticColors.InfoBg,
                                contentColor = SemanticColors.InfoText
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Dữ liệu hồ sơ được lưu ngay lên hệ thống; ảnh và giấy tờ đính kèm được tối ưu và tự động tải ngầm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }

                if (catalogLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Đang tải danh mục dự án & người tuyển từ máy chủ…",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }

                catalogError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Đợt nhập liệu",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                        HrpStatusBadge(
                            text = if (draftBatchCount > 0) {
                                "${ownSubmissions.size} đợt ($draftBatchCount nháp)"
                            } else {
                                "${ownSubmissions.size} đợt"
                            },
                            containerColor = if (draftBatchCount > 0) {
                                SemanticColors.WarningBg
                            } else {
                                SemanticColors.SurfaceLight
                            },
                            contentColor = if (draftBatchCount > 0) {
                                SemanticColors.WarningText
                            } else {
                                SemanticColors.TextSecondary
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            showBatchHistoryDialog = true
                        },
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Mở", style = MaterialTheme.typography.labelMedium)
                    }
                }

                ProfileAndPhotoSyncStatusCards(
                    profileSaveStatusMessage = profileSaveStatusMessage,
                    photoUploadStatusMessage = photoUploadStatusMessage,
                    backgroundUploadActiveCount = backgroundUploadActiveCount,
                    hasFailedBackgroundUploads = hasFailedBackgroundUploads,
                    onRetryFailedUploads = { viewModel.retryFailedBackgroundUploads() }
                )
            }
        }

        itemsIndexed(draftRows, key = { _, item -> item.localId }) { index, row ->
            WorkerMultiEntryCard(
                rowNumber = index + 1,
                draft = row,
                catalog = catalog,
                selfRecruiterId = actor.selfRecruiterSuggestion,
                canRemove = draftRows.size > 1,
                enforceWorkerIdentity = enforceWorkerIdentity,
                onUpdate = { updated ->
                    val prevCccd = row.cccd
                    draftRows[index] = updated
                    viewModel.persistNewWorkerDraftRows()
                    if (updated.cccd != prevCccd) {
                        viewModel.scheduleWorkerProfileLookup(
                            localId = updated.localId,
                            rawCccd = updated.cccd,
                            immediate = false,
                            actorOverride = actor
                        )
                    }
                    runCatching { DirectEntryContract.uiDateToIsoDate(updated.firstWorkDateUi) }
                        .getOrNull()
                        ?.let { iso -> viewModel.loadCatalogIfNeeded(iso, actor = actor) }
                },
                onRetryLookup = {
                    viewModel.scheduleWorkerProfileLookup(
                        localId = row.localId,
                        rawCccd = row.cccd,
                        immediate = true,
                        actorOverride = actor
                    )
                },
                onUnlockCccd = { viewModel.unlockDraftCccdForChange(row.localId) },
                onToggleEditPersonalInfo = { enabled ->
                    viewModel.toggleDraftPersonalInfoEdit(row.localId, enabled)
                },
                onSetAssignmentMode = { kind, homeEntryId ->
                    viewModel.setDraftAssignmentMode(
                        localId = row.localId,
                        assignmentKind = kind,
                        loanHomeEntryId = homeEntryId
                    )
                },
                onRemove = {
                    row.allAttachments().forEach { ref -> effectiveDiscardRef(ref) }
                    if (draftRows.size > 1) {
                        draftRows.removeAt(index)
                    } else {
                        draftRows[0] = DirectEntryContract.createDefaultWorkerDraft(catalog = catalog)
                    }
                    viewModel.persistNewWorkerDraftRows()
                },
                onPickFile = { docType -> pickDocumentForRow(row.localId, docType) },
                onPickMultipleImages = { docType -> pickMultipleImagesForRow(row.localId, docType) },
                onCaptureCamera = { docType -> capturePhotoForRow(row.localId, docType) },
                onScanQrClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    scanningQrRowId = row.localId
                },
                onClearStage = { docType, ref ->
                    effectiveDiscardRef(ref)
                    val cur = draftRows[index]
                    draftRows[index] = when (docType) {
                        "WORKER_PORTRAIT" -> cur.copy(portraitStage = null)
                        "CCCD_FRONT" -> cur.copy(cccdFrontStage = null)
                        "CCCD_BACK" -> cur.copy(cccdBackStage = null)
                        "EMPLOYMENT_CONTRACT" -> cur.copy(contractStage = null)
                        "BANK_QR" -> cur.copy(bankQrStage = null)
                        else -> cur
                    }
                }
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            draftRows.add(
                                DirectEntryContract.createDefaultWorkerDraft(catalog = catalog)
                            )
                        },
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bottom_add_worker_row_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thêm NLĐ", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            val validRows = draftRows.filter { it.isValidForIntake(enforceWorkerIdentity) }
                            if (validRows.isNotEmpty() && !mutationBusy) {
                                val clearSavedRows: () -> Unit = {
                                    val remaining = draftRows.filter { !it.isValidForIntake(enforceWorkerIdentity) && it.isStarted }
                                    draftRows.clear()
                                    if (remaining.isNotEmpty()) {
                                        draftRows.addAll(remaining)
                                    } else {
                                        draftRows.add(
                                            DirectEntryContract.createDefaultWorkerDraft(catalog = catalog)
                                        )
                                    }
                                    viewModel.persistNewWorkerDraftRows()
                                }
                                if (onSubmitValidDrafts != null) {
                                    onSubmitValidDrafts(validRows) {
                                        clearSavedRows()
                                        onNavigateToWorkersList()
                                    }
                                } else {
                                    viewModel.submitFullProfileDrafts(
                                        validDrafts = validRows,
                                        onDraftsSaved = clearSavedRows,
                                        onSubmittedSuccess = onNavigateToWorkersList
                                    )
                                }
                            }
                        },
                        enabled = validCount > 0 && !mutationBusy,
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("save_valid_workers_button")
                    ) {
                        if (mutationBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (validCount > 0) "Lưu các NLĐ hợp lệ ($validCount)" else "Lưu các NLĐ hợp lệ",
                            style = LocalTextStyle.current.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                mutationError?.let { errMsg ->
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText
                    )
                }

                if (validCount == 0) {
                    Text(
                        text = if (enforceWorkerIdentity) {
                            "Bước 1: Quét QR hoặc nhập đủ 12 chữ số CCCD để rà soát hồ sơ → Bước 2: Tạo hồ sơ mới (nếu chưa có) & gán dự án đầy đủ các trường * để bật nút Lưu."
                        } else {
                            "Điền các trường có dấu * từ danh mục máy chủ (Số CCCD 12 chữ số, Dự án, Nguồn tuyển, Người tuyển, CTV nếu chọn CTV, Loại hình LĐ, Ngày bắt đầu DD/MM/YYYY) để bật nút Lưu."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
        }
    }

    if (showBatchHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showBatchHistoryDialog = false },
            title = { Text("Lịch sử đợt nhập liệu từ máy chủ") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (ownSubmissions.isEmpty()) {
                        Text(
                            text = "Chưa có đợt nhập liệu nào được ghi nhận trên máy chủ.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        ownSubmissions.take(15).forEach { sub ->
                            val canSubmitDraft = sub.state == "DRAFT" || "SUBMITTED" in sub.allowedTransitions
                            val formattedEntryTime = DirectEntryContract.formatIsoTimestampHcmUi(
                                isoOrNull = sub.submittedAt,
                                fallbackIso = sub.createdAt.ifBlank { sub.updatedAt }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Đợt #${sub.submissionId.take(8)} · ${sub.entryCount} NLĐ",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (formattedEntryTime.isNotBlank()) {
                                        Text(
                                            text = "Thời gian nhập: $formattedEntryTime",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMono,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = submissionStateUiLabel(sub.state),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (sub.state == "DRAFT") {
                                            SemanticColors.WarningLight
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (canSubmitDraft) {
                                    Button(
                                        onClick = {
                                            showBatchHistoryDialog = false
                                            viewModel.submitExistingDraftSubmission(sub)
                                        },
                                        enabled = !mutationBusy,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Gửi chính thức", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchHistoryDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }

    scanningQrRowId?.let { targetRowId ->
        CccdQrScannerDialog(
            onDismiss = { scanningQrRowId = null },
            onDecoded = { qr ->
                viewModel.applyDecodedCccdQrToDraft(
                    localId = targetRowId,
                    qr = qr,
                    overwriteExisting = true,
                    actorOverride = actor
                )
                scanningQrRowId = null
            }
        )
    }

    pendingDuplicateSubmission?.let { pending ->
        DuplicateCccdSubmitConfirmDialog(
            pending = pending,
            busy = mutationBusy,
            error = mutationError,
            onDismissKeepDraft = { viewModel.dismissDuplicateCccdConfirmation() },
            onConfirmSubmit = {
                viewModel.confirmDuplicateCccdSubmission(onNavigateToWorkers = onNavigateToWorkersList)
            }
        )
    }
}

@Composable
internal fun DuplicateCccdSubmitConfirmDialog(
    pending: PendingDuplicateCccdSubmission,
    busy: Boolean,
    error: String?,
    onDismissKeepDraft: () -> Unit,
    onConfirmSubmit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismissKeepDraft() },
        modifier = Modifier.testTag("duplicate_cccd_confirm_dialog"),
        title = {
            Text(
                text = "Phát hiện CCCD đã tồn tại trên hệ thống",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Đợt nhập có ${pending.preflight.conflictCount} cảnh báo trùng CCCD. Bạn vẫn muốn xác nhận gửi chính thức lên hệ thống?",
                    style = MaterialTheme.typography.bodySmall
                )
                pending.preflight.conflicts.forEach { conflict ->
                    Text(
                        text = conflict.formatConflictLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.WarningLight
                    )
                }
                error?.let { errMsg ->
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissKeepDraft,
                enabled = !busy,
                modifier = Modifier.testTag("keep_draft_duplicate_cccd_button")
            ) {
                Text("Giữ ở bản nháp")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSubmit,
                enabled = !busy,
                modifier = Modifier.testTag("confirm_submit_duplicate_cccd_button")
            ) {
                Text(if (busy) "Đang gửi…" else "Xác nhận gửi chính thức")
            }
        }
    )
}

@Composable
internal fun ProfileAndPhotoSyncStatusCards(
    profileSaveStatusMessage: String?,
    photoUploadStatusMessage: String?,
    backgroundUploadActiveCount: Int,
    hasFailedBackgroundUploads: Boolean,
    onRetryFailedUploads: () -> Unit
) {
    if (!profileSaveStatusMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SemanticColors.SuccessLight.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, SemanticColors.SuccessLight.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_save_status_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SemanticColors.SuccessLight,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trạng thái lưu hồ sơ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.SuccessLight
                    )
                    Text(
                        text = profileSaveStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    val showPhotoCard = backgroundUploadActiveCount > 0 ||
        hasFailedBackgroundUploads ||
        !photoUploadStatusMessage.isNullOrBlank()
    if (showPhotoCard) {
        val statusColor = when {
            hasFailedBackgroundUploads -> SemanticColors.WarningLight
            backgroundUploadActiveCount > 0 -> MaterialTheme.colorScheme.primary
            else -> SemanticColors.SuccessLight
        }
        val resolvedPhotoMsg = photoUploadStatusMessage
            ?: if (backgroundUploadActiveCount > 0) {
                "Đang tải ngầm $backgroundUploadActiveCount ảnh & giấy tờ đính kèm…"
            } else {
                "Ảnh đính kèm chưa hoàn tất tải lên."
            }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = statusColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_upload_status_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (backgroundUploadActiveCount > 0) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = statusColor
                    )
                } else {
                    Icon(
                        imageVector = if (hasFailedBackgroundUploads) Icons.Default.FileUpload else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trạng thái tải ảnh",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = resolvedPhotoMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (hasFailedBackgroundUploads) {
                    OutlinedButton(
                        onClick = onRetryFailedUploads,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("retry_photo_upload_button")
                    ) {
                        Text("Thử lại tải ảnh", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerMultiEntryCard(
    rowNumber: Int,
    draft: NewWorkerEntryDraft,
    catalog: DirectEntryCatalog?,
    selfRecruiterId: String?,
    canRemove: Boolean,
    enforceWorkerIdentity: Boolean = false,
    onUpdate: (NewWorkerEntryDraft) -> Unit,
    onRetryLookup: () -> Unit = {},
    onUnlockCccd: () -> Unit = {},
    onToggleEditPersonalInfo: (Boolean) -> Unit = {},
    onSetAssignmentMode: (assignmentKind: String, loanHomeEntryId: String?) -> Unit = { _, _ -> },
    onRemove: () -> Unit,
    onPickFile: (documentType: String) -> Unit,
    onPickMultipleImages: (documentType: String) -> Unit = {},
    onCaptureCamera: (documentType: String) -> Unit = {},
    onScanQrClick: () -> Unit = {},
    onClearStage: (documentType: String, ref: StagedDocumentRef) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val rowValid = draft.isValidForIntake(enforceWorkerIdentity)
    val isCreatingWithoutOwnCccd = draft.allowWithoutNationalId && draft.cccd.trim().isEmpty()
    val showStep2AndPersonalFlow = !enforceWorkerIdentity ||
        draft.lookupState == WorkerLookupState.NOT_FOUND ||
        draft.lookupState == WorkerLookupState.EXISTING_PROFILE ||
        isCreatingWithoutOwnCccd
    val showPersonalInfoFields = !enforceWorkerIdentity ||
        draft.lookupState == WorkerLookupState.NOT_FOUND ||
        isCreatingWithoutOwnCccd ||
        (draft.lookupState == WorkerLookupState.EXISTING_PROFILE &&
            draft.editingExistingPersonalInfo &&
            draft.lookupCanIntakeEdit)

    val statusText = when {
        draft.uploadingSlot != null -> "Đang xử lý tệp đính kèm…"
        draft.lookupState == WorkerLookupState.LOADING -> "Đang tra cứu CCCD…"
        draft.lookupState == WorkerLookupState.NEEDS_RECONCILIATION -> "Cần đối soát"
        draft.lookupState == WorkerLookupState.NETWORK_ERROR -> "Lỗi tra cứu"
        !draft.isStarted -> "Chưa nhập"
        rowValid -> if (draft.lookupState == WorkerLookupState.EXISTING_PROFILE) "Gắn dự án (${draft.workerCode ?: "NLD"})" else "Hợp lệ"
        else -> "Đang nhập (thiếu trường *)"
    }
    val (statusBg, statusFg) = when {
        draft.lookupState == WorkerLookupState.NEEDS_RECONCILIATION ||
            draft.lookupState == WorkerLookupState.NETWORK_ERROR -> SemanticColors.ErrorBg to SemanticColors.ErrorText
        !draft.isStarted -> SemanticColors.SurfaceSubtle to SemanticColors.TextSecondary
        rowValid -> SemanticColors.SuccessBg to SemanticColors.SuccessText
        else -> SemanticColors.WarningBg to SemanticColors.WarningText
    }
    val headerName = draft.fullName.trim().ifBlank {
        if (draft.cccd.isNotBlank()) "CCCD ${draft.cccd.trim()}" else "Chưa nhập họ tên"
    }

    val projectOptions = remember(catalog) {
        catalog?.projects?.map { proj ->
            DropdownOptionItem(
                id = proj.projectId,
                label = proj.displayName,
                searchKeywords = "${proj.displayName} ${proj.projectId}"
            )
        }.orEmpty()
    }
    val sourceOptions = remember(catalog, draft.effectiveSourceMode) {
        buildList {
            add(DropdownOptionItem(WorkerSourceMode.HRP_DIRECT.name, WorkerSourceMode.HRP_DIRECT.uiLabel))
            add(DropdownOptionItem(WorkerSourceMode.VENDOR.name, WorkerSourceMode.VENDOR.uiLabel))
            if (catalog == null || catalog.supportsCollaborators || draft.effectiveSourceMode == WorkerSourceMode.CTV) {
                add(DropdownOptionItem(WorkerSourceMode.CTV.name, WorkerSourceMode.CTV.uiLabel))
            }
        }
    }
    val wireProviderType = draft.effectiveWireProviderType
    val recruiterOptions = remember(catalog, wireProviderType) {
        catalog?.recruiters
            ?.filter { it.providerType == wireProviderType }
            ?.map { rec ->
                val metaParts = listOfNotNull(
                    rec.personnelCode.takeIf { it.isNotBlank() },
                    rec.teamDisplayName?.takeIf { it.isNotBlank() }
                )
                DropdownOptionItem(
                    id = rec.recruiterId,
                    label = rec.label,
                    subtitle = metaParts.joinToString(" · "),
                    searchKeywords = listOfNotNull(
                        rec.displayName,
                        rec.personnelCode,
                        rec.teamDisplayName,
                        rec.label
                    ).joinToString(" ")
                )
            }
            .orEmpty()
    }
    val collaboratorOptions = remember(catalog) {
        catalog?.collaborators
            ?.filter { it.active }
            ?.map { col ->
                DropdownOptionItem(
                    id = col.collaboratorId,
                    label = col.displayName,
                    searchKeywords = "${col.displayName} ${col.collaboratorId}"
                )
            }
            .orEmpty()
    }
    val laborTypeOptions = remember(catalog) {
        catalog?.laborTypes
            ?.sortedBy { it.sortOrder }
            ?.map { DropdownOptionItem(it.laborTypeKey, it.displayName) }
            .orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface(
                borderColor = if (rowValid) {
                    SemanticColors.SuccessBorder
                } else {
                    SemanticColors.SurfaceBorder.copy(alpha = 0.85f)
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onUpdate(draft.copy(isExpanded = !draft.isExpanded))
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                        color = if (rowValid) {
                            SemanticColors.SuccessBg
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "#$rowNumber",
                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = if (rowValid) {
                                SemanticColors.SuccessText
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "NLĐ $rowNumber: $headerName",
                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HrpStatusBadge(
                        text = statusText,
                        containerColor = statusBg,
                        contentColor = statusFg
                    )
                    Icon(
                        imageVector = if (draft.isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = SemanticColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = draft.isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    val cccdInvalid = draft.cccd.isNotEmpty() &&
                        !DirectEntryContract.isValidCccd12(draft.cccd)

                    // ================================================================
                    // BƯỚC 1: Quét QR hoặc nhập 12 chữ số CCCD & Rà soát hồ sơ
                    // ================================================================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bước 1 · Tra cứu CCCD (12 chữ số)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onScanQrClick,
                            enabled = !draft.cccdLocked,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("row_${rowNumber}_scan_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quét QR CCCD", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedTextField(
                        value = draft.cccd,
                        onValueChange = {
                            if (!draft.cccdLocked) {
                                onUpdate(draft.copy(cccd = it.filter { ch -> ch.isDigit() }.take(12)))
                            }
                        },
                        readOnly = draft.cccdLocked,
                        label = {
                            Text(
                                when {
                                    draft.cccdLocked -> "Số CCCD (đã khóa theo hồ sơ gốc)"
                                    draft.allowWithoutNationalId || draft.isBorrowedId -> "Số CCCD riêng (không bắt buộc khi mượn)"
                                    else -> "Số CCCD (12 chữ số) *"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                if (draft.allowWithoutNationalId || draft.isBorrowedId) {
                                    "Để trống nếu NLĐ chưa có CCCD riêng"
                                } else {
                                    "Nhập đúng 12 chữ số CCCD"
                                }
                            )
                        },
                        textStyle = LocalTextStyle.current.tabularNums(),
                        isError = cccdInvalid && !((draft.allowWithoutNationalId || draft.isBorrowedId) && draft.cccd.trim().isEmpty()),
                        supportingText = if (cccdInvalid && !((draft.allowWithoutNationalId || draft.isBorrowedId) && draft.cccd.trim().isEmpty())) {
                            { Text("Số CCCD bắt buộc gồm đúng 12 chữ số (giữ nguyên số 0 ở đầu)") }
                        } else null,
                        trailingIcon = if (draft.cccdLocked) {
                            {
                                TextButton(
                                    onClick = onUnlockCccd,
                                    modifier = Modifier.testTag("row_${rowNumber}_unlock_cccd_button")
                                ) {
                                    Text("Đổi CCCD", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("row_${rowNumber}_cccd")
                    )

                    if (!draft.cccdLocked) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !draft.allowWithoutNationalId
                                    onUpdate(
                                        draft.copy(
                                            allowWithoutNationalId = next,
                                            isBorrowedId = if (next) true else draft.isBorrowedId
                                        )
                                    )
                                }
                                .testTag("row_${rowNumber}_allow_without_national_id"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = draft.allowWithoutNationalId,
                                onCheckedChange = { checked ->
                                    onUpdate(
                                        draft.copy(
                                            allowWithoutNationalId = checked,
                                            isBorrowedId = if (checked) true else draft.isBorrowedId
                                        )
                                    )
                                }
                            )
                            Text(
                                text = "NLĐ chưa có CCCD riêng (Mượn CCCD)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = SemanticColors.TextPrimary
                            )
                        }
                    }

                    when (draft.lookupState) {
                        WorkerLookupState.IDLE -> {
                            if (enforceWorkerIdentity) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SemanticColors.SurfaceSubtle,
                                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("row_${rowNumber}_lookup_idle")
                                ) {
                                    Text(
                                        text = "Quét mã QR hoặc nhập đủ 12 chữ số CCCD để hệ thống rà soát hồ sơ trước khi tạo mới hoặc gán dự án.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                        WorkerLookupState.LOADING -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = 10.dp)
                                    .padding(10.dp)
                                    .testTag("row_${rowNumber}_lookup_loading"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Đang tra cứu hồ sơ định danh theo CCCD…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary
                                )
                            }
                        }
                        WorkerLookupState.NOT_FOUND -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.InfoBg,
                                border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("row_${rowNumber}_lookup_not_found")
                            ) {
                                Text(
                                    text = "Chưa có hồ sơ với CCCD này — nhập thông tin cá nhân để tạo hồ sơ mới.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.InfoText,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        WorkerLookupState.EXISTING_PROFILE -> {
                            val summaryFullName = draft.fullName.trim()
                                .ifBlank { draft.lookupBaselineFullName.orEmpty().trim() }
                            val summaryCccd = draft.cccd.trim()
                                .ifBlank { draft.lookupNationalIdMasked.orEmpty().trim() }
                            val summaryPhone = when {
                                draft.phone.isNotBlank() -> draft.phone.trim()
                                draft.isLookupPhoneMasked -> draft.lookupMaskedPhoneDisplay ?: "Đã ẩn"
                                else -> draft.lookupBaselinePhone?.trim()?.takeIf { it.isNotEmpty() }
                            }
                            val summaryMeta = listOfNotNull(
                                draft.birthDateUi.trim().takeIf { it.isNotEmpty() }?.let { "NS: $it" },
                                draft.genderUi.trim().takeIf { it.isNotEmpty() },
                                summaryPhone?.let { "SĐT: $it" }
                            ).joinToString(" · ")
                            val summaryIssue = listOfNotNull(
                                draft.cccdIssueDateUi.trim().takeIf { it.isNotEmpty() }?.let { "Ngày cấp: $it" },
                                draft.cccdIssuePlace.trim().takeIf { it.isNotEmpty() }?.let { "Nơi cấp: $it" }
                            ).joinToString(" · ")

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.SuccessBg,
                                border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("row_${rowNumber}_lookup_existing")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Đã tìm thấy hồ sơ gốc",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.SuccessText
                                        )
                                        draft.workerCode?.takeIf { it.isNotBlank() }?.let { code ->
                                            HrpStatusBadge(
                                                text = code,
                                                containerColor = SemanticColors.SurfaceLight,
                                                contentColor = SemanticColors.SuccessText
                                            )
                                        }
                                    }
                                    if (summaryFullName.isNotEmpty()) {
                                        Text(
                                            text = summaryFullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    if (summaryCccd.isNotEmpty()) {
                                        Text(
                                            text = "CCCD: $summaryCccd",
                                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    if (summaryMeta.isNotEmpty()) {
                                        Text(
                                            text = summaryMeta,
                                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    draft.address.trim().takeIf { it.isNotEmpty() }?.let { addr ->
                                        Text(
                                            text = "Địa chỉ: $addr",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    if (summaryIssue.isNotEmpty()) {
                                        Text(
                                            text = summaryIssue,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    if (draft.lookupActiveEpisodes.isNotEmpty()) {
                                        val activeSummary = draft.lookupActiveEpisodes.joinToString(", ") { ep ->
                                            val proj = ep.projectName?.takeIf { it.isNotBlank() } ?: ep.projectId
                                            "$proj (${DirectEntryContract.workStatusUiLabel(ep.employmentStatus)})"
                                        }
                                        Text(
                                            text = "Đợt đang hoạt động: $activeSummary",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                    if (draft.lookupCanIntakeEdit) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HrpTonalChip(
                                                label = if (draft.editingExistingPersonalInfo) {
                                                    "Đang sửa thông tin cá nhân"
                                                } else {
                                                    "Sửa thông tin cá nhân"
                                                },
                                                selected = draft.editingExistingPersonalInfo,
                                                showSelectedCheck = true,
                                                onClick = { onToggleEditPersonalInfo(!draft.editingExistingPersonalInfo) },
                                                testTag = "row_${rowNumber}_toggle_edit_personal"
                                            )
                                        }
                                    }
                                    if (draft.lookupPiiRedacted || !draft.lookupCanIntakeEdit) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SemanticColors.SurfaceLight,
                                            border = BorderStroke(1.dp, SemanticColors.SuccessBorder.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("row_${rowNumber}_cross_project_pii_notice")
                                        ) {
                                            Text(
                                                text = "Hồ sơ đã có tại dự án khác — thông tin cá nhân đang ẩn để bảo mật và được giữ nguyên từ hồ sơ gốc. Bấm Lưu để gắn vào dự án trước, sau đó có thể xem đầy đủ và cập nhật trong chi tiết NLĐ.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        WorkerLookupState.NEEDS_RECONCILIATION -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("row_${rowNumber}_lookup_reconciliation")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = draft.lookupMessage ?: "Số CCCD đang cần đối soát định danh trước khi tiếp tục.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.WarningText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onRetryLookup,
                                        modifier = Modifier.testTag("row_${rowNumber}_retry_lookup_button")
                                    ) {
                                        Text("Thử lại", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        WorkerLookupState.NETWORK_ERROR -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SemanticColors.ErrorBg,
                                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("row_${rowNumber}_lookup_network_error")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = draft.lookupMessage ?: "Chưa tra cứu được CCCD. Vui lòng thử lại.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onRetryLookup,
                                        modifier = Modifier.testTag("row_${rowNumber}_retry_lookup_button")
                                    ) {
                                        Text("Thử lại", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // ================================================================
                    // THÔNG TIN CÁ NHÂN (Branch A: NOT_FOUND / Branch B khi bấm Sửa / Legacy)
                    // ================================================================
                    if (showPersonalInfoFields) {
                        val personalSectionTitle = when {
                            draft.lookupState == WorkerLookupState.NOT_FOUND ->
                                "Tạo hồ sơ gốc mới (Thông tin cá nhân)"
                            draft.lookupState == WorkerLookupState.EXISTING_PROFILE ->
                                "Chỉnh sửa thông tin cá nhân"
                            else ->
                                "Thông tin cá nhân"
                        }
                        val birthDateInvalid = draft.birthDateUi.isNotBlank() && if (enforceWorkerIdentity) {
                            !DirectEntryContract.isValidUiOrIsoDate(draft.birthDateUi)
                        } else {
                            !DirectEntryContract.isValidFreeDateText(draft.birthDateUi)
                        }
                        val issueDateInvalid = draft.cccdIssueDateUi.isNotBlank() && if (enforceWorkerIdentity) {
                            !DirectEntryContract.isValidUiOrIsoDate(draft.cccdIssueDateUi)
                        } else {
                            !DirectEntryContract.isValidFreeDateText(draft.cccdIssueDateUi)
                        }

                        HorizontalDivider(color = SemanticColors.HairlineDivider)
                        Text(
                            text = personalSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = draft.fullName,
                            onValueChange = {
                                onUpdate(draft.copy(fullName = sanitizeSingleLineInput(it, 256)))
                            },
                            label = {
                                Text(
                                    if (enforceWorkerIdentity) "Họ và tên *" else "Họ và tên"
                                )
                            },
                            placeholder = {
                                Text(
                                    if (enforceWorkerIdentity) {
                                        "Bắt buộc nhập họ và tên người lao động"
                                    } else {
                                        "Không bắt buộc (hệ thống tự điền từ QR CCCD nếu để trống)"
                                    }
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_full_name")
                        )

                        KeyedSelectDropdownField(
                            label = "Giới tính",
                            selectedLabel = draft.genderUi,
                            placeholder = "",
                            options = listOf(DropdownOptionItem("", "— Để trống —")) +
                                GENDER_OPTIONS.map { DropdownOptionItem(it, it) },
                            onSelect = { opt -> onUpdate(draft.copy(genderUi = opt.id)) },
                            testTag = "row_${rowNumber}_gender"
                        )

                        val draftPhoneMasked = draft.isLookupPhoneMasked
                        OutlinedTextField(
                            value = draft.phone,
                            onValueChange = {
                                onUpdate(draft.copy(phone = sanitizePhoneInput(it)))
                            },
                            label = { Text("Số điện thoại") },
                            placeholder = {
                                Text(
                                    if (draftPhoneMasked) {
                                        "Đã ẩn (${draft.lookupMaskedPhoneDisplay ?: "***"}) — nhập số mới nếu cần đổi"
                                    } else {
                                        "09xxxxxxxx"
                                    }
                                )
                            },
                            supportingText = if (draftPhoneMasked) {
                                { Text("Để trống để giữ nguyên số điện thoại hiện tại.") }
                            } else {
                                null
                            },
                            textStyle = LocalTextStyle.current.tabularNums(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_phone")
                        )

                        OutlinedTextField(
                            value = draft.birthDateUi,
                            onValueChange = {
                                onUpdate(draft.copy(birthDateUi = sanitizeSingleLineInput(it, 10)))
                            },
                            label = { Text("Ngày sinh") },
                            placeholder = { Text("DD/MM/YYYY") },
                            textStyle = LocalTextStyle.current.tabularNums(),
                            isError = birthDateInvalid,
                            supportingText = if (birthDateInvalid) {
                                { Text("Nhập đúng ngày sinh định dạng DD/MM/YYYY") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_birth_date")
                        )

                        OutlinedTextField(
                            value = draft.address,
                            onValueChange = {
                                onUpdate(draft.copy(address = sanitizeSingleLineInput(it, 1024)))
                            },
                            label = { Text("Địa chỉ thường trú / quê quán") },
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_address")
                        )

                        OutlinedTextField(
                            value = draft.cccdIssueDateUi,
                            onValueChange = {
                                onUpdate(draft.copy(cccdIssueDateUi = sanitizeSingleLineInput(it, 10)))
                            },
                            label = { Text("Ngày cấp CCCD") },
                            placeholder = { Text("DD/MM/YYYY") },
                            textStyle = LocalTextStyle.current.tabularNums(),
                            isError = issueDateInvalid,
                            supportingText = if (issueDateInvalid) {
                                { Text("Nhập đúng ngày cấp định dạng DD/MM/YYYY") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_cccd_issue_date")
                        )

                        OutlinedTextField(
                            value = draft.cccdIssuePlace,
                            onValueChange = {
                                onUpdate(draft.copy(cccdIssuePlace = sanitizeSingleLineInput(it, 256)))
                            },
                            label = { Text("Nơi cấp CCCD") },
                            placeholder = { Text("VD: Cục Cảnh sát QLHC về TTXH") },
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_cccd_issue_place")
                        )
                    }

                    // ================================================================
                    // BƯỚC 2: Gán vào dự án & Thông tin làm việc
                    // ================================================================
                    if (showStep2AndPersonalFlow) {
                        HorizontalDivider(color = SemanticColors.HairlineDivider)
                        Text(
                            text = "Bước 2 · Gán vào dự án & Thông tin làm việc",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (DirectEntryContract.TEMPORARY_LOAN_INTAKE_ENABLED &&
                            draft.lookupState == WorkerLookupState.EXISTING_PROFILE &&
                            draft.lookupLoanHomeCandidates.isNotEmpty()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = 10.dp)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Hình thức phân công dự án",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.TextPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("row_${rowNumber}_assignment_mode_selector")
                                ) {
                                    HrpTonalChip(
                                        label = "Chuyển dự án chính thức",
                                        selected = !draft.isTemporaryLoanAssignment,
                                        showSelectedCheck = true,
                                        onClick = { onSetAssignmentMode("STANDARD", null) },
                                        testTag = "row_${rowNumber}_mode_standard"
                                    )
                                    HrpTonalChip(
                                        label = "Tăng cường tạm thời",
                                        selected = draft.isTemporaryLoanAssignment,
                                        showSelectedCheck = true,
                                        onClick = { onSetAssignmentMode("TEMPORARY_LOAN", draft.loanHomeEntryId) },
                                        testTag = "row_${rowNumber}_mode_temporary_loan"
                                    )
                                }
                                if (draft.isTemporaryLoanAssignment) {
                                    Text(
                                        text = "Áp dụng cho lao động nội bộ HRP đang làm việc (ON). Không tính trùng KPI 30 ngày.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.InfoText
                                    )
                                    if (draft.lookupLoanHomeCandidates.size > 1) {
                                        val selectedCandidate = draft.lookupLoanHomeCandidates.firstOrNull {
                                            it.entryId == draft.loanHomeEntryId
                                        }
                                        KeyedSelectDropdownField(
                                            label = "Dự án chính (cho mượn) *",
                                            selectedLabel = selectedCandidate?.let {
                                                "${it.projectName ?: it.projectId} (${DirectEntryContract.isoDateToUiDate(it.firstWorkDate)})"
                                            }.orEmpty(),
                                            placeholder = "Chọn đúng dự án chính đang hoạt động",
                                            options = draft.lookupLoanHomeCandidates.map { cand ->
                                                DropdownOptionItem(
                                                    id = cand.entryId,
                                                    label = "${cand.projectName ?: cand.projectId} (${DirectEntryContract.isoDateToUiDate(cand.firstWorkDate)})"
                                                )
                                            },
                                            onSelect = { opt ->
                                                onSetAssignmentMode("TEMPORARY_LOAN", opt.id)
                                            },
                                            testTag = "row_${rowNumber}_loan_home_picker"
                                        )
                                    } else {
                                        val onlyCand = draft.lookupLoanHomeCandidates.first()
                                        Text(
                                            text = "Dự án chính: ${onlyCand.projectName ?: onlyCand.projectId} (từ ${DirectEntryContract.isoDateToUiDate(onlyCand.firstWorkDate)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        SearchableSelectDropdownField(
                            label = "Dự án *",
                            selectedLabel = draft.projectDisplay,
                            placeholder = if (projectOptions.isEmpty()) "Đang chờ danh mục dự án" else "Chọn dự án",
                            searchPlaceholder = "Nhập tên dự án để tìm nhanh…",
                            options = projectOptions,
                            enabled = projectOptions.isNotEmpty(),
                            onSelect = { opt ->
                                onUpdate(draft.copy(projectId = opt.id, projectDisplay = opt.label))
                            },
                            testTag = "row_${rowNumber}_project"
                        )

                        KeyedSelectDropdownField(
                            label = "Nguồn tuyển *",
                            selectedLabel = draft.effectiveSourceMode?.uiLabel.orEmpty(),
                            placeholder = "Chọn nguồn tuyển",
                            options = sourceOptions,
                            onSelect = { opt ->
                                val newMode = WorkerSourceMode.valueOf(opt.id)
                                val prevMode = draft.effectiveSourceMode
                                val keepExistingHrpRecruiter =
                                    (prevMode == WorkerSourceMode.HRP_DIRECT || prevMode == WorkerSourceMode.CTV) &&
                                        (newMode == WorkerSourceMode.HRP_DIRECT || newMode == WorkerSourceMode.CTV) &&
                                        draft.recruiterId.isNotBlank() &&
                                        catalog?.recruiters?.any {
                                            it.recruiterId == draft.recruiterId && it.providerType == "hrp"
                                        } != false
                                val (nextRecId, nextRecDisplay) = if (keepExistingHrpRecruiter) {
                                    draft.recruiterId to draft.recruiterDisplay
                                } else {
                                    val matchingRecruiters = catalog?.recruiters
                                        ?.filter { it.providerType == newMode.wireProviderType }
                                        .orEmpty()
                                    val suggested = matchingRecruiters.firstOrNull { it.recruiterId == selfRecruiterId }
                                        ?: matchingRecruiters.firstOrNull()
                                    suggested?.recruiterId.orEmpty() to suggested?.label.orEmpty()
                                }
                                val (nextCollabId, nextCollabName) = if (newMode == WorkerSourceMode.CTV) {
                                    draft.collaboratorId to draft.collaboratorDisplayName
                                } else {
                                    "" to ""
                                }
                                onUpdate(
                                    draft.copy(
                                        sourceMode = newMode,
                                        providerType = newMode.wireProviderType,
                                        recruiterId = nextRecId,
                                        recruiterDisplay = nextRecDisplay,
                                        collaboratorId = nextCollabId,
                                        collaboratorDisplayName = nextCollabName
                                    )
                                )
                            },
                            testTag = "row_${rowNumber}_provider"
                        )

                        SearchableSelectDropdownField(
                            label = if (draft.effectiveSourceMode == WorkerSourceMode.VENDOR) {
                                "Vendor tuyển *"
                            } else {
                                "NVTD HRP *"
                            },
                            selectedLabel = draft.recruiterDisplay,
                            placeholder = if (draft.effectiveSourceMode == null) {
                                "Chọn Nguồn tuyển trước"
                            } else {
                                "Chọn hoặc nhập tên người tuyển"
                            },
                            searchPlaceholder = "Nhập tên, mã nhân sự hoặc nhóm để tìm nhanh…",
                            options = recruiterOptions,
                            enabled = draft.effectiveSourceMode != null && recruiterOptions.isNotEmpty(),
                            onSelect = { opt ->
                                onUpdate(draft.copy(recruiterId = opt.id, recruiterDisplay = opt.label))
                            },
                            testTag = "row_${rowNumber}_recruiter"
                        )

                        if (draft.effectiveSourceMode == WorkerSourceMode.CTV) {
                            val selectedCollabLabel = draft.collaboratorDisplayName.ifBlank { draft.collaboratorId }
                            SearchableSelectDropdownField(
                                label = "Cộng tác viên (CTV) *",
                                selectedLabel = selectedCollabLabel,
                                placeholder = when {
                                    catalog != null && !catalog.supportsCollaborators ->
                                        "Máy chủ hiện tại chưa hỗ trợ CTV"
                                    collaboratorOptions.isEmpty() ->
                                        "Chưa có CTV đang hoạt động"
                                    else ->
                                        "Chọn hoặc nhập tên CTV"
                                },
                                searchPlaceholder = "Nhập tên CTV để tìm nhanh…",
                                options = collaboratorOptions,
                                enabled = collaboratorOptions.isNotEmpty(),
                                onSelect = { opt ->
                                    onUpdate(
                                        draft.copy(
                                            collaboratorId = opt.id,
                                            collaboratorDisplayName = opt.label
                                        )
                                    )
                                },
                                testTag = "row_${rowNumber}_collaborator"
                            )
                            if (catalog != null && !catalog.supportsCollaborators) {
                                Text(
                                    text = "Máy chủ hiện tại chưa bật danh mục CTV. Vui lòng chọn HRP trực tiếp/Vendor hoặc giữ nháp.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.ErrorText
                                )
                            }
                        }

                        KeyedSelectDropdownField(
                            label = "Loại hình LĐ *",
                            selectedLabel = draft.laborTypeDisplay,
                            placeholder = if (laborTypeOptions.isEmpty()) "Đang chờ danh mục loại hình" else "Chọn loại hình LĐ",
                            options = laborTypeOptions,
                            enabled = laborTypeOptions.isNotEmpty(),
                            onSelect = { opt ->
                                onUpdate(draft.copy(laborTypeKey = opt.id, laborTypeDisplay = opt.label))
                            },
                            testTag = "row_${rowNumber}_labor_type"
                        )

                        val startDateInvalid = draft.firstWorkDateUi.isNotBlank() &&
                            !DirectEntryContract.isValidUiOrIsoDate(draft.firstWorkDateUi)

                        OutlinedTextField(
                            value = draft.firstWorkDateUi,
                            onValueChange = { onUpdate(draft.copy(firstWorkDateUi = sanitizeSingleLineInput(it, 10))) },
                            label = { Text("Ngày bắt đầu làm việc *") },
                            placeholder = { Text("DD/MM/YYYY") },
                            textStyle = LocalTextStyle.current.tabularNums(),
                            isError = startDateInvalid,
                            supportingText = if (startDateInvalid) {
                                { Text("Nhập đúng ngày thực tế định dạng DD/MM/YYYY") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("row_${rowNumber}_start_date")
                        )

                        KeyedSelectDropdownField(
                            label = "Trạng thái làm việc",
                            selectedLabel = draft.employmentStatusUi,
                            placeholder = "Đang làm",
                            options = ENTRY_STATUS_OPTIONS.map { DropdownOptionItem(it, it) },
                            onSelect = { opt -> onUpdate(draft.copy(employmentStatusUi = opt.id)) },
                            testTag = "row_${rowNumber}_status"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !draft.isBorrowedId
                                        onUpdate(
                                            if (next) {
                                                draft.copy(isBorrowedId = true)
                                            } else {
                                                draft.copy(
                                                    isBorrowedId = false,
                                                    allowWithoutNationalId = if (draft.cccd.trim().isEmpty()) false else draft.allowWithoutNationalId,
                                                    borrowedHolderFullName = "",
                                                    borrowedHolderCccd = ""
                                                )
                                            }
                                        )
                                    }
                                    .testTag("row_${rowNumber}_is_borrowed_id"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = draft.isBorrowedId,
                                    onCheckedChange = { checked ->
                                        onUpdate(
                                            if (checked) {
                                                draft.copy(isBorrowedId = true)
                                            } else {
                                                draft.copy(
                                                    isBorrowedId = false,
                                                    allowWithoutNationalId = if (draft.cccd.trim().isEmpty()) false else draft.allowWithoutNationalId,
                                                    borrowedHolderFullName = "",
                                                    borrowedHolderCccd = ""
                                                )
                                            }
                                        )
                                    }
                                )
                                Text(
                                    text = "Mượn CCCD cho đợt làm việc này",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary
                                )
                            }
                            if (draft.isBorrowedId) {
                                val borrowedNameError = draft.borrowedHolderFullName.isNotEmpty() &&
                                    !DirectEntryContract.isValidBorrowedHolderName(draft.borrowedHolderFullName)
                                val borrowedCccdClean = DirectEntryContract.cleanCccdDigits(draft.borrowedHolderCccd)
                                val borrowedCccdError = draft.borrowedHolderCccd.isNotEmpty() &&
                                    !DirectEntryContract.isValidCccd12(borrowedCccdClean)
                                OutlinedTextField(
                                    value = draft.borrowedHolderFullName,
                                    onValueChange = {
                                        onUpdate(draft.copy(borrowedHolderFullName = sanitizeSingleLineInput(it, 256)))
                                    },
                                    label = { Text("Họ tên người cho mượn CCCD *") },
                                    placeholder = { Text("Nhập họ tên đầy đủ người cho mượn") },
                                    isError = borrowedNameError,
                                    supportingText = if (borrowedNameError) {
                                        { Text("Vui lòng nhập họ tên người cho mượn CCCD.") }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("row_${rowNumber}_borrowed_holder_name")
                                )
                                OutlinedTextField(
                                    value = draft.borrowedHolderCccd,
                                    onValueChange = {
                                        onUpdate(draft.copy(borrowedHolderCccd = it.filter { ch -> ch.isDigit() }.take(12)))
                                    },
                                    label = { Text("Số CCCD 12 số người cho mượn *") },
                                    placeholder = { Text("Nhập đúng 12 chữ số CCCD") },
                                    textStyle = LocalTextStyle.current.tabularNums(),
                                    isError = borrowedCccdError,
                                    supportingText = if (borrowedCccdError) {
                                        { Text("Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu).") }
                                    } else null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("row_${rowNumber}_borrowed_holder_cccd")
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Ảnh & giấy tờ đính kèm",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = "Chọn ảnh từ Album hoặc chụp trực tiếp bằng Máy ảnh (tối đa 10 MB mỗi tệp).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )

                            draft.slotError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.ErrorText
                                )
                            }

                            DocumentUploadSlotCard(
                                title = "Ảnh chân dung NLĐ",
                                subtitle = "Định dạng JPG hoặc PNG (tối đa 10 MB)",
                                staged = draft.portraitStage,
                                uploading = draft.uploadingSlot == "WORKER_PORTRAIT",
                                onPickClick = { onPickFile("WORKER_PORTRAIT") },
                                onCaptureCameraClick = { onCaptureCamera("WORKER_PORTRAIT") },
                                slotTestTagPrefix = "row_${rowNumber}_slot_WORKER_PORTRAIT",
                                onClearClick = {
                                    draft.portraitStage?.let { onClearStage("WORKER_PORTRAIT", it) }
                                }
                            )

                            DocumentUploadSlotCard(
                                title = "CCCD mặt trước",
                                subtitle = "Chụp trực tiếp hoặc chọn ảnh từ Album (tối đa 10 MB)",
                                staged = draft.cccdFrontStage,
                                uploading = draft.uploadingSlot == "CCCD_FRONT",
                                onPickClick = { onPickFile("CCCD_FRONT") },
                                onCaptureCameraClick = { onCaptureCamera("CCCD_FRONT") },
                                slotTestTagPrefix = "row_${rowNumber}_slot_CCCD_FRONT",
                                onClearClick = {
                                    draft.cccdFrontStage?.let { onClearStage("CCCD_FRONT", it) }
                                }
                            )

                            DocumentUploadSlotCard(
                                title = "CCCD mặt sau",
                                subtitle = "Chụp trực tiếp hoặc chọn ảnh từ Album (tối đa 10 MB)",
                                staged = draft.cccdBackStage,
                                uploading = draft.uploadingSlot == "CCCD_BACK",
                                onPickClick = { onPickFile("CCCD_BACK") },
                                onCaptureCameraClick = { onCaptureCamera("CCCD_BACK") },
                                slotTestTagPrefix = "row_${rowNumber}_slot_CCCD_BACK",
                                onClearClick = {
                                    draft.cccdBackStage?.let { onClearStage("CCCD_BACK", it) }
                                }
                            )

                            DocumentUploadSlotCard(
                                title = "Hợp đồng lao động / Hồ sơ",
                                subtitle = "Chụp/chọn nhiều trang ảnh (tự gộp 1 file PDF) hoặc chọn tệp PDF (tối đa 10 MB)",
                                staged = draft.contractStage,
                                uploading = draft.uploadingSlot == "EMPLOYMENT_CONTRACT",
                                onPickClick = { onPickFile("EMPLOYMENT_CONTRACT") },
                                onCaptureCameraClick = { onCaptureCamera("EMPLOYMENT_CONTRACT") },
                                onPickMultipleImagesClick = { onPickMultipleImages("EMPLOYMENT_CONTRACT") },
                                slotTestTagPrefix = "row_${rowNumber}_slot_EMPLOYMENT_CONTRACT",
                                onClearClick = {
                                    draft.contractStage?.let { onClearStage("EMPLOYMENT_CONTRACT", it) }
                                }
                            )

                            DocumentUploadSlotCard(
                                title = "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)",
                                subtitle = "Định dạng JPG hoặc PNG (tối đa 10 MB)",
                                staged = draft.bankQrStage,
                                uploading = draft.uploadingSlot == "BANK_QR",
                                onPickClick = { onPickFile("BANK_QR") },
                                onCaptureCameraClick = { onCaptureCamera("BANK_QR") },
                                slotTestTagPrefix = "row_${rowNumber}_slot_BANK_QR",
                                onClearClick = {
                                    draft.bankQrStage?.let { onClearStage("BANK_QR", it) }
                                }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onUpdate(draft.copy(showOptionalSection = !draft.showOptionalSection))
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (draft.showOptionalSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Thông tin thêm: tài khoản ngân hàng và ghi chú",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedVisibility(visible = draft.showOptionalSection) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .padding(bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(color = SemanticColors.SurfaceBorder)

                                    OutlinedTextField(
                                        value = draft.bankAccountNumber,
                                        onValueChange = {
                                            onUpdate(
                                                draft.copy(
                                                    bankAccountNumber = DirectEntryContract.sanitizePaymentAccountNumberInput(it)
                                                )
                                            )
                                        },
                                        label = { Text("Số tài khoản (chữ không dấu / số)") },
                                        textStyle = LocalTextStyle.current.tabularNums(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.bankAccountHolder,
                                        onValueChange = { onUpdate(draft.copy(bankAccountHolder = sanitizeSingleLineInput(it, 256))) },
                                        label = { Text("Tên chủ tài khoản") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.bankName,
                                        onValueChange = { onUpdate(draft.copy(bankName = sanitizeSingleLineInput(it, 256))) },
                                        label = { Text("Ngân hàng") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.note,
                                        onValueChange = { onUpdate(draft.copy(note = sanitizeMultiLineInput(it, 4000))) },
                                        label = { Text("Ghi chú") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    var showResetConfirmDialog by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                showResetConfirmDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("row_${rowNumber}_reset_or_remove_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (canRemove) "Xóa dòng này" else "Làm mới dòng này")
                        }
                    }

                    if (showResetConfirmDialog) {
                        val cancelFocusRequester = remember { FocusRequester() }
                        LaunchedEffect(Unit) {
                            runCatching { cancelFocusRequester.requestFocus() }
                        }
                        AlertDialog(
                            onDismissRequest = { showResetConfirmDialog = false },
                            modifier = Modifier.testTag("confirm_reset_worker_row_dialog"),
                            title = {
                                Text(
                                    text = if (canRemove) "Xác nhận xóa dòng nhập liệu" else "Xác nhận làm mới dòng này",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = if (canRemove) {
                                        "Dòng nhập liệu của NLĐ $rowNumber sẽ bị xóa nếu tiếp tục. Bấm Hủy để giữ lại dữ liệu đang nhập, hoặc bấm Đồng ý để xóa."
                                    } else {
                                        "Dữ liệu đang nhập ở dòng này sẽ bị xóa nếu tiếp tục. Bấm Hủy để giữ lại dữ liệu đang nhập, hoặc bấm Đồng ý để làm mới."
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            dismissButton = null,
                            confirmButton = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            showResetConfirmDialog = false
                                            onRemove()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("confirm_reset_worker_row_button")
                                    ) {
                                        Text(
                                            text = "Đồng ý",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    Button(
                                        onClick = { showResetConfirmDialog = false },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                                        modifier = Modifier
                                            .weight(1.75f)
                                            .height(50.dp)
                                            .focusRequester(cancelFocusRequester)
                                            .testTag("cancel_reset_worker_row_button")
                                    ) {
                                        Text(
                                            text = "Hủy",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeyedSelectDropdownField(
    label: String,
    selectedLabel: String,
    placeholder: String,
    options: List<DropdownOptionItem>,
    enabled: Boolean = true,
    onSelect: (DropdownOptionItem) -> Unit,
    testTag: String
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = enabled) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        expanded = true
                    }
                    .testTag(testTag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLabel.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedLabel.isNotBlank()) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SearchableSelectDropdownField(
    label: String,
    selectedLabel: String,
    placeholder: String,
    searchPlaceholder: String = "Nhập từ khóa để tìm nhanh…",
    options: List<DropdownOptionItem>,
    enabled: Boolean = true,
    onSelect: (DropdownOptionItem) -> Unit,
    testTag: String
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(enabled) {
        if (!enabled) expanded = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(enabled = enabled) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    expanded = !expanded
                }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedLabel.isNotBlank()) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (expanded) {
            var searchQuery by remember { mutableStateOf("") }
            val searchFocusRequester = remember { FocusRequester() }
            val filteredOptions = remember(options, searchQuery) {
                filterDropdownOptions(options, searchQuery)
            }
            val visibleOptions = remember(filteredOptions) {
                filteredOptions.take(60)
            }

            LaunchedEffect(Unit) {
                runCatching { searchFocusRequester.requestFocus() }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTag}_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tìm nhanh: ${label.removeSuffix("*").trim()}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                expanded = false
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Đóng")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = sanitizeSingleLineInput(it, 120) },
                        placeholder = { Text(searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Xóa từ khóa")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("${testTag}_search_input")
                    )

                    if (filteredOptions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Không tìm thấy kết quả phù hợp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                                .testTag("${testTag}_options_list"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            visibleOptions.forEach { option ->
                                val isSelected = selectedLabel.isNotBlank() && option.label == selectedLabel
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        Color.Transparent
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            onSelect(option)
                                            expanded = false
                                        }
                                        .testTag("${testTag}_option_${option.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (option.subtitle.isNotBlank()) {
                                            Text(
                                                text = option.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (filteredOptions.size > visibleOptions.size) {
                                Text(
                                    text = "Hiển thị ${visibleOptions.size}/${filteredOptions.size} kết quả — nhập thêm ký tự để lọc chính xác hơn.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentUploadSlotCard(
    title: String,
    subtitle: String,
    staged: StagedDocumentRef?,
    uploading: Boolean,
    onPickClick: () -> Unit,
    onCaptureCameraClick: (() -> Unit)? = null,
    onPickMultipleImagesClick: (() -> Unit)? = null,
    slotTestTagPrefix: String = "",
    onClearClick: () -> Unit
) {
    val hasAttachment = staged != null
    val hasMergedImagePages = staged?.sourceImagePaths?.isNotEmpty() == true

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (hasAttachment) SemanticColors.SuccessLight.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            when {
                uploading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (onPickMultipleImagesClick != null) {
                                "Đang nén ảnh và ghép thành tệp PDF…"
                            } else {
                                "Đang chuẩn bị và tối ưu tệp đính kèm…"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                hasAttachment -> {
                    val sizeKb = (staged!!.sizeBytes / 1024L).coerceAtLeast(1L)
                    val sizeLabel = if (sizeKb >= 1024L) {
                        String.format(Locale.US, "%.1f MB", staged.sizeBytes / (1024.0 * 1024.0))
                    } else {
                        "$sizeKb KB"
                    }
                    val detailLabel = if (staged.mimeType == "application/pdf" && hasMergedImagePages) {
                        "${staged.pageCount} trang PDF · $sizeLabel"
                    } else {
                        sizeLabel
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SemanticColors.SuccessLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Đã đính kèm: ${staged.fileName} ($detailLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SemanticColors.SuccessLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Chưa chọn tệp đính kèm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onPickMultipleImagesClick != null) {
                    if (onCaptureCameraClick != null) {
                        OutlinedButton(
                            onClick = onCaptureCameraClick,
                            enabled = !uploading,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .let { mod ->
                                    if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_camera") else mod
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasMergedImagePages) "Chụp thêm trang" else "Chụp ảnh",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPickMultipleImagesClick,
                        enabled = !uploading,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .let { mod ->
                                if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_multi_album") else mod
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasMergedImagePages) "Thêm ảnh (Album)" else "Chọn nhiều ảnh",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    OutlinedButton(
                        onClick = onPickClick,
                        enabled = !uploading,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .let { mod ->
                                if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_file") else mod
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasAttachment && !hasMergedImagePages) "Đổi PDF" else "Chọn PDF",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else if (onCaptureCameraClick != null) {
                    OutlinedButton(
                        onClick = onCaptureCameraClick,
                        enabled = !uploading,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .let { mod ->
                                if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_camera") else mod
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chụp ảnh", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onPickClick,
                        enabled = !uploading,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .let { mod ->
                                if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_album") else mod
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasAttachment) "Đổi ảnh (Album)" else "Chọn từ Album",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onPickClick,
                        enabled = !uploading,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .let { mod ->
                                if (slotTestTagPrefix.isNotBlank()) mod.testTag("${slotTestTagPrefix}_file") else mod
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasAttachment) "Đổi tệp" else "Chọn tệp", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (hasAttachment && !uploading) {
                    TextButton(
                        onClick = onClearClick,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Gỡ tệp", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. MÀN HÌNH "NHÂN SỰ" (`/direct-entry/workers` + `submissions`)
// ============================================================================
data class WorkerScopeTabSpec(
    val key: String,
    val label: String
)

fun resolveVisibleWorkerTabs(actor: AppActor): List<WorkerScopeTabSpec> {
    return actor.safeAllowedWorkerTabs.mapNotNull { tabKey ->
        when (tabKey) {
            "managed" -> WorkerScopeTabSpec("managed", "DA tôi quản lý")
            "recruited" -> WorkerScopeTabSpec("recruited", "Tôi tuyển")
            "team" -> WorkerScopeTabSpec("team", "Team tôi quản lý")
            "all" -> WorkerScopeTabSpec("all", "Toàn hệ thống")
            else -> null
        }
    }
}

private fun shareOrViewCachedFile(context: android.content.Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkersAndDirectEntryScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    onOpenNewEntryScreen: () -> Unit = { viewModel.navigateTo(MainDestination.NEW_ENTRY) },
    onBackToDashboard: () -> Unit,
    onSelectScopeTab: ((scopeKey: String) -> Unit)? = null,
    onSearchAndFilterChange: ((search: String, projectId: String?, status: String?) -> Unit)? = null,
    onProviderTypeFilterChange: ((providerType: String?) -> Unit)? = null,
    onExportWorkersExcel: ((scopeKey: String, projectId: String?, status: String?) -> Unit)? = null,
    onOpenEntryDetail: ((entryId: String) -> Unit)? = null,
    onCloseEntryDetail: (() -> Unit)? = null,
    onOpenProposeChange: ((WorkerProfileEntity) -> Unit)? = null,
    onOpenDirectEdit: ((WorkerProfileEntity) -> Unit)? = null,
    onOpenSalaryAdvance: (() -> Unit)? = null,
    hostSalaryAdvanceAtRoot: Boolean = false
) {
    BackHandler(onBack = onBackToDashboard)

    val context = LocalContext.current
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val workers by viewModel.workerRows.collectAsStateWithLifecycle()
    val workerLoading by viewModel.workerLoading.collectAsStateWithLifecycle()
    val workerError by viewModel.workerError.collectAsStateWithLifecycle()
    val ownSubmissions by viewModel.ownSubmissions.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val selectedDetail by viewModel.selectedEntryDetail.collectAsStateWithLifecycle()
    val activeTabKeyFromVm by viewModel.activeWorkerTabKey.collectAsStateWithLifecycle()
    val workerHasMore by viewModel.workerHasMore.collectAsStateWithLifecycle()
    val submissionsHasMore by viewModel.submissionsHasMore.collectAsStateWithLifecycle()
    val workerSummary by viewModel.workerSummary.collectAsStateWithLifecycle()
    val proposeTarget by viewModel.proposeChangeTarget.collectAsStateWithLifecycle()
    val directEditTarget by viewModel.directEditTarget.collectAsStateWithLifecycle()
    val directEditLoadingEntryId by viewModel.directEditLoadingEntryId.collectAsStateWithLifecycle()
    val directEditProfileSaveMessage by viewModel.directEditProfileSaveMessage.collectAsStateWithLifecycle()
    val directEditFileStatuses by viewModel.directEditFileStatuses.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.workerMutationBusy.collectAsStateWithLifecycle()
    val mutationError by viewModel.workerMutationError.collectAsStateWithLifecycle()
    val pendingDuplicateSubmission by viewModel.pendingDuplicateCccdSubmission.collectAsStateWithLifecycle()

    val salaryAdvanceContext by viewModel.salaryAdvanceContext.collectAsStateWithLifecycle()
    val salaryAdvanceDialogOpen by viewModel.salaryAdvanceDialogOpen.collectAsStateWithLifecycle()
    val transferNotifications by viewModel.transferNotifications.collectAsStateWithLifecycle()
    val transferNotificationUnreadCount by viewModel.transferNotificationUnreadCount.collectAsStateWithLifecycle()
    val activeTransferOffboardingNotif by viewModel.activeTransferOffboardingNotification.collectAsStateWithLifecycle()
    val unattachedSearchMatches by viewModel.workerSearchUnattachedMatches.collectAsStateWithLifecycle()
    val selectedWorkerProfileDetail by viewModel.selectedWorkerProfileDetail.collectAsStateWithLifecycle()
    val standaloneWorkerProfileDetail by viewModel.standaloneWorkerProfileDetail.collectAsStateWithLifecycle()
    val workerProfileDetailLoading by viewModel.workerProfileDetailLoading.collectAsStateWithLifecycle()
    val crmPendingHandoffs by viewModel.crmPendingHandoffs.collectAsStateWithLifecycle()
    val crmPendingHandoffsLoading by viewModel.crmPendingHandoffsLoading.collectAsStateWithLifecycle()
    val crmHandoffsSheetOpen by viewModel.crmHandoffsSheetOpen.collectAsStateWithLifecycle()
    val crmMutationBusy by viewModel.crmMutationBusy.collectAsStateWithLifecycle()
    val loanDecisionBusy by viewModel.temporaryLoanDecisionBusy.collectAsStateWithLifecycle()
    val adminDeleteBusy by viewModel.adminDeleteEpisodeBusy.collectAsStateWithLifecycle()
    val adminDeleteError by viewModel.adminDeleteEpisodeError.collectAsStateWithLifecycle()
    var showTransferNotificationsDialog by remember { mutableStateOf(false) }

    val visibleTabs = remember(actor) { resolveVisibleWorkerTabs(actor) }
    val safeTabIdx = visibleTabs.indexOfFirst { it.key == activeTabKeyFromVm }.takeIf { it >= 0 } ?: 0
    val activeScopeKey = visibleTabs.getOrNull(safeTabIdx)?.key ?: ""
    val canShowSalaryAdvance = remember(salaryAdvanceContext, visibleTabs) {
        visibleTabs.any { it.key == "managed" } &&
            SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(salaryAdvanceContext)
    }

    var searchQuery by remember(actor.appUserId) { mutableStateOf("") }
    var selectedProjectId by remember(actor.appUserId) { mutableStateOf<String?>(null) }
    var selectedRecruiterId by remember(actor.appUserId) { mutableStateOf<String?>(null) }
    var selectedStatusCode by remember(actor.appUserId) { mutableStateOf<String?>(null) }
    var selectedProviderTypeFilter by remember(actor.appUserId) { mutableStateOf<String?>(null) }
    var selectedConfirmationStatus by remember(actor.appUserId) { mutableStateOf<String?>(null) }
    var selectedBorrowedIdOnly by remember(actor.appUserId) { mutableStateOf(false) }
    var filtersSheetOpen by remember(actor.appUserId) { mutableStateOf(false) }

    val activeWorkerFilterCount = remember(
        selectedProviderTypeFilter,
        selectedStatusCode,
        selectedConfirmationStatus,
        selectedProjectId,
        selectedRecruiterId,
        selectedBorrowedIdOnly
    ) {
        listOfNotNull(
            selectedProviderTypeFilter,
            selectedStatusCode,
            selectedConfirmationStatus,
            selectedProjectId,
            selectedRecruiterId,
            if (selectedBorrowedIdOnly) "borrowed" else null
        ).size
    }

    val activeWorkerFilterSummary = remember(
        selectedProviderTypeFilter,
        selectedStatusCode,
        selectedConfirmationStatus,
        selectedProjectId,
        selectedRecruiterId,
        selectedBorrowedIdOnly,
        catalog
    ) {
        buildList {
            when (selectedProviderTypeFilter) {
                "hrp_direct" -> add("HRP trực tiếp")
                "hrp_ctv" -> add("CTV")
                "vendor" -> add("Vendor")
            }
            WORK_STATUS_FILTER_OPTIONS.firstOrNull { it.first == selectedStatusCode }?.second?.let { add(it) }
            when (selectedConfirmationStatus) {
                "PENDING" -> add("Chờ xác nhận")
                "CONFIRMED" -> add("Đã xác nhận")
            }
            if (selectedBorrowedIdOnly) {
                add("Đang mượn CCCD")
            }
            selectedProjectId?.let { pid ->
                add(catalog?.projects?.firstOrNull { it.projectId == pid }?.displayName ?: pid)
            }
            selectedRecruiterId?.let { rid ->
                add(catalog?.recruiters?.firstOrNull { it.recruiterId == rid }?.displayName ?: rid)
            }
        }.joinToString(" · ")
    }

    LaunchedEffect(actor.appUserId, actor.safeAllowedWorkerTabs) {
        if (visibleTabs.isEmpty()) {
            viewModel.ensureInitialWorkerTabLoaded(actor)
            return@LaunchedEffect
        }
        if (actor.canAttemptPmSalaryAdvanceContext()) {
            viewModel.loadSalaryAdvanceContextIfNeeded(actor = actor)
        }
        viewModel.ensureInitialWorkerTabLoaded(actor)
    }

    val effectiveSelectTab: (String) -> Unit = onSelectScopeTab ?: { scopeKey ->
        viewModel.selectWorkerTab(
            tabKey = scopeKey,
            search = searchQuery,
            projectId = selectedProjectId,
            recruiterId = selectedRecruiterId,
            employmentStatus = selectedStatusCode,
            providerType = selectedProviderTypeFilter,
            intakeConfirmationStatus = selectedConfirmationStatus,
            borrowedIdOnly = selectedBorrowedIdOnly,
            actorOverride = actor
        )
    }
    val effectiveFilterChange: (String, String?, String?, String?, String?, String?, Boolean) -> Unit = { q, proj, rec, status, prov, conf, borrowedOnly ->
        if (onSearchAndFilterChange != null) {
            onSearchAndFilterChange(q, proj, status)
        } else if (activeScopeKey.isNotBlank()) {
            viewModel.selectWorkerTab(
                tabKey = activeScopeKey,
                search = q,
                projectId = proj,
                recruiterId = rec,
                employmentStatus = status,
                providerType = prov,
                intakeConfirmationStatus = conf,
                borrowedIdOnly = borrowedOnly,
                actorOverride = actor
            )
        }
    }
    val effectiveOpenDetail: (String) -> Unit = onOpenEntryDetail ?: { viewModel.openEntryDetail(it, actorOverride = actor) }
    val effectiveCloseDetail: () -> Unit = onCloseEntryDetail ?: { viewModel.closeEntryDetail() }
    val effectiveOpenPropose: (WorkerProfileEntity) -> Unit = onOpenProposeChange ?: { viewModel.openProposeChange(it, actorOverride = actor) }
    val effectiveOpenDirectEdit: (WorkerProfileEntity) -> Unit = onOpenDirectEdit ?: { viewModel.openDirectEdit(it, actorOverride = actor) }
    val effectiveOpenSalaryAdvance: () -> Unit = onOpenSalaryAdvance ?: { viewModel.openSalaryAdvanceDialog() }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val canCreateNewEntry = actor.canAccessNewEntryScreen()
    val isUploaderOnly = visibleTabs.isEmpty() &&
        ("uploader" in actor.safeAllowedWorkerTabs || canCreateNewEntry)

    if (!hostSalaryAdvanceAtRoot &&
        salaryAdvanceDialogOpen &&
        salaryAdvanceContext != null &&
        SalaryAdvanceContract.canAccessSalaryAdvanceWorkspace(salaryAdvanceContext)
    ) {
        SalaryAdvanceWorkspaceScreen(
            viewModel = viewModel,
            context = salaryAdvanceContext!!
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val showCreateEntryFab = canCreateNewEntry || (visibleTabs.isEmpty() && "uploader" in actor.safeAllowedWorkerTabs)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Row 1: Sleek Underline Tabs flush below TopBar (no stacked pill boxes!)
            if (visibleTabs.isNotEmpty()) {
                val underlineTabs = remember(visibleTabs) {
                    visibleTabs.map { tab ->
                        HrpSegmentedTabItem(
                            key = tab.key,
                            label = tab.label,
                            testTag = "worker_scope_tab_${tab.key}"
                        )
                    }
                }
                HrpUnderlineTabs(
                    items = underlineTabs,
                    selectedKey = activeScopeKey,
                    onSelect = { selectedKey ->
                        focusManager.clearFocus()
                        effectiveSelectTab(selectedKey)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_scope_grid")
                )
            }

            PullToRefreshBox(
                isRefreshing = workerLoading && (workers.isNotEmpty() || ownSubmissions.isNotEmpty()),
                onRefresh = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    if (visibleTabs.isNotEmpty() && activeScopeKey.isNotBlank()) {
                        if (actor.canAttemptPmSalaryAdvanceContext()) {
                            viewModel.loadSalaryAdvanceContextIfNeeded(actor = actor, force = true)
                        }
                        effectiveSelectTab(activeScopeKey)
                    } else if (isUploaderOnly) {
                        viewModel.refreshOwnSubmissionsForHistory(actor = actor)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            })
                        }
                        .testTag("workers_lazy_column"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = if (showCreateEntryFab) 88.dp else 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleTabs.isNotEmpty()) {
                        // Quiet inline metadata + subtle trailing Ứng lương link (zero heavy button row!)
                        item(key = "workers_meta_and_search") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (workerSummary != null) {
                                            "${workerSummary!!.totalWorkers} NLĐ · ${workerSummary!!.projectCount} dự án"
                                        } else {
                                            "Danh sách người lao động"
                                        },
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        color = SemanticColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (canShowSalaryAdvance) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                    HrpHaptics.tick(haptic)
                                                    effectiveOpenSalaryAdvance()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("salary_advance_open_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Ứng lương",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                // Row 2: Single unified borderless tonal Search bar + integrated Bộ lọc icon & badge
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SemanticColors.ChipNeutralBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = SemanticColors.TextMuted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Tìm họ tên, CCCD, mã NLD- hoặc hrp-…",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = SemanticColors.TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { q ->
                                                    searchQuery = q
                                                    if (onSearchAndFilterChange != null) {
                                                        onSearchAndFilterChange(q, selectedProjectId, selectedStatusCode)
                                                    } else if (activeScopeKey.isNotBlank()) {
                                                        viewModel.updateWorkerSearchDebounced(
                                                            tabKey = activeScopeKey,
                                                            search = q,
                                                            projectId = selectedProjectId,
                                                            recruiterId = selectedRecruiterId,
                                                            employmentStatus = selectedStatusCode,
                                                            providerType = selectedProviderTypeFilter,
                                                            intakeConfirmationStatus = selectedConfirmationStatus,
                                                            borrowedIdOnly = selectedBorrowedIdOnly
                                                        )
                                                    }
                                                },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                    color = MaterialTheme.colorScheme.onSurface
                                                ),
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp)
                                                    .testTag("worker_search_input")
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    effectiveFilterChange(
                                                        "",
                                                        selectedProjectId,
                                                        selectedRecruiterId,
                                                        selectedStatusCode,
                                                        selectedProviderTypeFilter,
                                                        selectedConfirmationStatus,
                                                        selectedBorrowedIdOnly
                                                    )
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Xóa tìm kiếm",
                                                    tint = SemanticColors.TextMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(0.8.dp)
                                                .height(22.dp)
                                                .background(SemanticColors.HairlineDivider)
                                        )

                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                    HrpHaptics.tick(haptic)
                                                    filtersSheetOpen = true
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("worker_open_filter_sheet_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Tune,
                                                contentDescription = "Bộ lọc NLĐ",
                                                tint = if (activeWorkerFilterCount > 0) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    SemanticColors.TextSecondary
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            if (activeWorkerFilterCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                        .testTag("worker_active_filter_badge"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = activeWorkerFilterCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabularNums(),
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Quick filter chip for borrowed-ID episodes
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HrpTonalChip(
                                        label = "Đang mượn CCCD",
                                        selected = selectedBorrowedIdOnly,
                                        showSelectedCheck = true,
                                        onClick = {
                                            val next = !selectedBorrowedIdOnly
                                            selectedBorrowedIdOnly = next
                                            effectiveFilterChange(
                                                searchQuery,
                                                selectedProjectId,
                                                selectedRecruiterId,
                                                selectedStatusCode,
                                                selectedProviderTypeFilter,
                                                selectedConfirmationStatus,
                                                next
                                            )
                                        },
                                        testTag = "worker_borrowed_id_filter_chip"
                                    )
                                }

                                // Dismissible active-filter summary strip (ONLY rendered when filters are active!)
                                if (activeWorkerFilterCount > 0 && activeWorkerFilterSummary.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .hrpMutedTile(cornerRadius = 10.dp)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("worker_active_filter_strip"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Đang lọc: $activeWorkerFilterSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Xóa",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clickable {
                                                    selectedStatusCode = null
                                                    selectedConfirmationStatus = null
                                                    selectedProjectId = null
                                                    selectedRecruiterId = null
                                                    selectedProviderTypeFilter = null
                                                    selectedBorrowedIdOnly = false
                                                    onProviderTypeFilterChange?.invoke(null)
                                                    effectiveFilterChange(searchQuery, null, null, null, null, null, false)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("worker_clear_filters_button")
                                        )
                                    }
                                }

                                crmPendingHandoffs?.takeIf { it.actionableTotalCount > 0 || it.items.isNotEmpty() || it.qldaDisputes.isNotEmpty() }?.let { handoffs ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SemanticColors.InfoBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { viewModel.openCrmHandoffsSheet(projectId = selectedProjectId) }
                                            .testTag("workers_crm_handoffs_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Bàn giao CRM & Khiếu nại QLDA (${handoffs.actionableTotalCount})",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SemanticColors.InfoText
                                                )
                                                Text(
                                                    text = "${handoffs.totalCount} chờ tiếp nhận · ${handoffs.qldaDisputesCount} khiếu nại ghi công",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SemanticColors.TextSecondary
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = SemanticColors.InfoText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (transferNotificationUnreadCount > 0 || transferNotifications.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(HrpDesignTokens.RadiusMD))
                                    .clickable { showTransferNotificationsDialog = true }
                                    .testTag("workers_transfer_notifications_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (transferNotificationUnreadCount > 0) {
                                                "Có $transferNotificationUnreadCount thông báo chuyển dự án cần chốt nghỉ"
                                            } else {
                                                "Thông báo chuyển dự án (${transferNotifications.size})"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.WarningText
                                        )
                                        Text(
                                            text = "Chạm để xem danh sách và mở thẳng hồ sơ nguồn cần chốt nghỉ.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextSecondary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = SemanticColors.WarningText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

        if (workerLoading && workers.isEmpty()) {
            items(3, key = { "worker_skeleton_$it" }) {
                HrpSkeletonCard(
                    lineCount = 3,
                    showAvatar = true
                )
            }
        }

        workerError?.let { err ->
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface(borderColor = SemanticColors.ErrorBorder)
                        .padding(16.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText
                    )
                }
            }
        }

        if (visibleTabs.isEmpty()) {
            if (isUploaderOnly) {
                if (ownSubmissions.isEmpty() && !workerLoading && workerError == null) {
                    item {
                        EmptyWorkersCard(
                            title = "Chưa có đợt nhập liệu",
                            subtitle = "Bấm Cấp mới ở phía trên để tạo và gửi hồ sơ người lao động lên hệ thống."
                        )
                    }
                } else {
                    items(ownSubmissions, key = { it.submissionId }) { sub ->
                        OwnSubmissionRowCard(
                            item = sub,
                            busy = mutationBusy,
                            onSubmitDraft = { viewModel.submitExistingDraftSubmission(sub) }
                        )
                    }
                }
            } else if (workerError == null) {
                item {
                    EmptyWorkersCard(
                        title = "Không có quyền truy cập",
                        subtitle = "Tài khoản chưa được cấp quyền xem danh sách người lao động."
                    )
                }
            }
        } else {
            if (workers.isEmpty() && !workerLoading) {
                if (unattachedSearchMatches.isNotEmpty()) {
                    items(unattachedSearchMatches, key = { "profile_match_${it.workerId}" }) { match ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpCardSurface(cornerRadius = 14.dp)
                                .clickable {
                                    viewModel.openStandaloneWorkerProfileDetail(match.workerId, actorOverride = actor)
                                }
                                .padding(12.dp)
                                .testTag("unattached_worker_card_${match.workerId}"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = match.displayName.ifBlank { match.workerCode },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Xem chi tiết",
                                    tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .testTag("unattached_worker_detail_${match.workerId}")
                                )
                            }
                            Text(
                                text = listOfNotNull(
                                    "Mã NLĐ: ${match.workerCode}",
                                    match.nationalIdMasked?.let { "CCCD: $it" },
                                    "${match.episodeCount} đợt làm việc"
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = SemanticColors.TextSecondary
                            )
                            Text(
                                text = "Hồ sơ định danh tồn tại trên hệ thống nhưng chưa có đợt làm việc trong phạm vi tab hiện tại.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    }
                } else {
                    item {
                        val (emptyTitle, emptySubtitle) = when (activeScopeKey) {
                            "managed" -> "Chưa có NLĐ ở dự án bạn quản lý" to
                                "Danh sách NLĐ thuộc các dự án bạn phụ trách trên máy chủ sẽ hiển thị tại đây."
                            "recruited" -> "Chưa có NLĐ mà bạn tuyển" to
                                "Danh sách NLĐ do bạn trực tiếp tuyển dụng trên máy chủ sẽ hiển thị tại đây."
                            else -> "Không có hồ sơ người lao động" to
                                "Chưa có hồ sơ phù hợp trong phạm vi đang chọn từ máy chủ."
                        }
                        EmptyWorkersCard(
                            title = emptyTitle,
                            subtitle = emptySubtitle
                        )
                    }
                }
            } else {
                items(workers, key = { it.cacheKey }) { worker ->
                    WorkerOperationsRowCard(
                        worker = worker,
                        onViewDetail = { effectiveOpenDetail(worker.entryId) },
                        onProposeChange = { effectiveOpenPropose(worker) },
                        onDirectEdit = { effectiveOpenDirectEdit(worker) },
                        isDirectEditLoading = directEditLoadingEntryId.equals(worker.entryId, ignoreCase = true)
                    )
                }
                if (workerHasMore) {
                    item {
                        OutlinedButton(
                            onClick = { viewModel.loadMoreWorkersOrSubmissions() },
                            enabled = !workerLoading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_more_workers_button")
                        ) {
                            Text("Tải thêm hồ sơ")
                        }
                    }
                }
            }
        }
                }
            }
        }

        if (showCreateEntryFab) {
            HrpCompactFab(
                label = "Cấp mới",
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    HrpHaptics.tick(haptic)
                    onOpenNewEntryScreen()
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("go_to_new_entry_from_workers")
            )
        }
    }

    if (filtersSheetOpen && visibleTabs.isNotEmpty()) {
        WorkerFiltersBottomSheet(
            catalog = catalog,
            selectedProviderType = selectedProviderTypeFilter,
            selectedStatusCode = selectedStatusCode,
            selectedConfirmationStatus = selectedConfirmationStatus,
            selectedProjectId = selectedProjectId,
            selectedRecruiterId = selectedRecruiterId,
            selectedBorrowedIdOnly = selectedBorrowedIdOnly,
            onApply = { providerType, statusCode, confirmationStatus, projectId, recruiterId, borrowedIdOnly ->
                val providerChanged = providerType != selectedProviderTypeFilter
                selectedProviderTypeFilter = providerType
                selectedStatusCode = statusCode
                selectedConfirmationStatus = confirmationStatus
                selectedProjectId = projectId
                selectedRecruiterId = recruiterId
                selectedBorrowedIdOnly = borrowedIdOnly
                filtersSheetOpen = false
                if (providerChanged && onProviderTypeFilterChange != null) {
                    onProviderTypeFilterChange(providerType)
                }
                effectiveFilterChange(
                    searchQuery,
                    projectId,
                    recruiterId,
                    statusCode,
                    providerType,
                    confirmationStatus,
                    borrowedIdOnly
                )
            },
            onDismiss = { filtersSheetOpen = false }
        )
    }

    selectedDetail?.let { detail ->
        val matchingWorker = remember(workers, detail.entryId) {
            workers.firstOrNull { it.entryId == detail.entryId }
        }
        WorkerEntryDetailDialog(
            detail = detail,
            catalog = catalog,
            serverBaseUrl = serverUrl,
            workerProfileDetail = selectedWorkerProfileDetail,
            workerProfileLoading = workerProfileDetailLoading,
            canDirectEdit = matchingWorker?.allowedActions?.directEdit == true,
            canProposeChange = matchingWorker?.allowedActions?.proposeChange == true,
            onDirectEdit = matchingWorker?.takeIf { it.allowedActions.directEdit }?.let { w ->
                {
                    effectiveCloseDetail()
                    effectiveOpenDirectEdit(w)
                }
            },
            onProposeChange = matchingWorker?.takeIf { !it.allowedActions.directEdit && it.allowedActions.proposeChange }?.let { w ->
                {
                    effectiveCloseDetail()
                    effectiveOpenPropose(w)
                }
            },
            onDismiss = effectiveCloseDetail,
            onDownloadDocument = { downloadPath ->
                viewModel.downloadEntryDocument(
                    downloadPath = downloadPath,
                    fallbackFileName = "${detail.employeeCode}_attachment"
                ) { file ->
                    shareOrViewCachedFile(context, file, "*/*")
                }
            },
            adminDeleteBusy = adminDeleteBusy,
            adminDeleteError = adminDeleteError,
            onClearAdminDeleteError = { viewModel.clearAdminDeleteEpisodeError() },
            onAdminDeleteEpisode = if (detail.canAdminDeleteEpisode || matchingWorker?.canAdminDeleteEpisode == true) {
                { reason ->
                    viewModel.adminDeleteWorkerEpisode(
                        entryId = detail.entryId,
                        expectedVersion = detail.version,
                        reason = reason
                    )
                }
            } else {
                null
            }
        )
    }

    if (showTransferNotificationsDialog) {
        WorkerTransferNotificationsDialog(
            items = transferNotifications,
            unreadCount = transferNotificationUnreadCount,
            onDismiss = { showTransferNotificationsDialog = false },
            onMarkAllRead = { viewModel.markAllTransferNotificationsRead() },
            onClickItem = { notif ->
                showTransferNotificationsDialog = false
                viewModel.openTransferNotificationDeepLink(notif)
            },
            onApproveTemporaryLoan = { notif ->
                notif.targetEntryId?.takeIf { it.isNotBlank() }?.let { targetId ->
                    showTransferNotificationsDialog = false
                    viewModel.submitTemporaryLoanDecision(
                        targetEntryId = targetId,
                        decision = "APPROVE",
                        notificationId = notif.notificationId
                    )
                }
            },
            onRejectTemporaryLoan = { notif ->
                showTransferNotificationsDialog = false
                viewModel.openTransferNotificationDeepLink(notif)
            },
            loanDecisionBusy = loanDecisionBusy
        )
    }

    if (crmHandoffsSheetOpen) {
        CrmQldaHandoffsBottomSheet(
            handoffs = crmPendingHandoffs,
            loading = crmPendingHandoffsLoading,
            busy = crmMutationBusy,
            onRefresh = { viewModel.loadCrmPendingHandoffs(projectId = selectedProjectId, actorOverride = actor) },
            onAcceptHandoff = { viewModel.acceptCrmHandoffToNewEntry(it) },
            onRejectHandoff = { conversionId, reason -> viewModel.rejectCrmHandoff(conversionId, reason) },
            onRespondQldaDispute = { disputeId, decision, note ->
                viewModel.submitQldaDisputeResponse(disputeId, decision, note)
            },
            onDismiss = { viewModel.closeCrmHandoffsSheet() }
        )
    }

    standaloneWorkerProfileDetail?.let { profile ->
        StandaloneWorkerProfileDetailDialog(
            profile = profile,
            onDismiss = { viewModel.closeStandaloneWorkerProfileDetail() }
        )
    }

    proposeTarget?.let { (worker, detailBaseline) ->
        val matchedTransferNotif = activeTransferOffboardingNotif
            ?.takeIf { !it.isTemporaryLoan && it.sourceEntryId.equals(worker.entryId, ignoreCase = true) }
            ?: transferNotifications.firstOrNull {
                !it.isTemporaryLoan && it.sourceEntryId.equals(worker.entryId, ignoreCase = true)
            }
        WorkerProposeChangeDialog(
            worker = worker,
            baselineDetail = detailBaseline,
            catalog = catalog,
            busy = mutationBusy,
            error = mutationError,
            onDismiss = { viewModel.closeProposeChange() },
            onSubmit = { targetKind, expectedVer, proposal, reason ->
                viewModel.submitProposeChange(
                    entryId = worker.entryId,
                    targetKind = targetKind,
                    expectedVersion = expectedVer,
                    proposal = proposal,
                    reason = reason
                )
            },
            transferNotification = matchedTransferNotif
        )
    }

    directEditTarget?.let { (worker, detailBaseline) ->
        val matchedTransferNotif = activeTransferOffboardingNotif
            ?.takeIf { !it.isTemporaryLoan && it.sourceEntryId.equals(worker.entryId, ignoreCase = true) }
            ?: transferNotifications.firstOrNull {
                !it.isTemporaryLoan && it.sourceEntryId.equals(worker.entryId, ignoreCase = true)
            }
        val openedFromTransferNotif = activeTransferOffboardingNotif
            ?.takeIf { !it.isTemporaryLoan }
            ?.sourceEntryId
            ?.equals(worker.entryId, ignoreCase = true) == true
        WorkerPrivilegedEditDialog(
            worker = worker,
            baselineDetail = detailBaseline,
            catalog = catalog,
            busy = mutationBusy,
            error = mutationError,
            onDismiss = { viewModel.closeDirectEdit() },
            onSubmit = { expectedEntryVersion, patch, reason ->
                viewModel.submitDirectEdit(
                    entryId = worker.entryId,
                    expectedEntryVersion = expectedEntryVersion,
                    patch = patch,
                    reason = reason
                )
            },
            onSubmitWithRootProfile = { expectedEntryVersion, patch, reason, rootProfilePatch ->
                viewModel.submitDirectEdit(
                    entryId = worker.entryId,
                    expectedEntryVersion = expectedEntryVersion,
                    patch = patch,
                    reason = reason,
                    workerProfilePatch = rootProfilePatch
                )
            },
            canUploadDocuments = actor.hasCapability("document_upload"),
            profileSaveMessage = directEditProfileSaveMessage,
            fileStatuses = directEditFileStatuses,
            onPrepareLocalDocument = { docType, uri, onPrepared, onError ->
                viewModel.prepareLocalStageDocument(docType, uri, onPrepared, onError)
            },
            onPrepareMultiImagePdfDocument = { docType, uris, existingRef, onPrepared, onError ->
                viewModel.prepareLocalMultiImagePdfStageDocument(docType, uris, existingRef, onPrepared, onError)
            },
            onAttachStagedDocument = { docType, staged ->
                viewModel.attachDirectEditStagedDocument(docType, staged)
            },
            onClearStagedDocument = { docType ->
                viewModel.clearDirectEditStagedDocument(docType)
            },
            onRetryDocument = { docType, reason ->
                viewModel.retryDirectEditDocument(docType, reason)
            },
            transferNotification = matchedTransferNotif,
            preselectOffboarding = openedFromTransferNotif
        )
    }

    pendingDuplicateSubmission?.let { pending ->
        DuplicateCccdSubmitConfirmDialog(
            pending = pending,
            busy = mutationBusy,
            error = mutationError,
            onDismissKeepDraft = { viewModel.dismissDuplicateCccdConfirmation() },
            onConfirmSubmit = { viewModel.confirmDuplicateCccdSubmission() }
        )
    }
}

@Composable
private fun EmptyWorkersCard(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OwnSubmissionRowCard(
    item: OwnSubmissionItem,
    busy: Boolean = false,
    onSubmitDraft: () -> Unit = {}
) {
    val canSubmitDraft = item.state == "DRAFT" || "SUBMITTED" in item.allowedTransitions
    val (badgeBg, badgeFg) = when (item.state) {
        "SUBMITTED" -> SemanticColors.SuccessBg to SemanticColors.SuccessText
        "DRAFT" -> SemanticColors.WarningBg to SemanticColors.WarningText
        else -> SemanticColors.InfoBg to SemanticColors.InfoText
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Đợt #${item.submissionId.take(8)}",
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            HrpStatusBadge(
                text = submissionStateUiLabel(item.state),
                containerColor = badgeBg,
                contentColor = badgeFg
            )
        }
        val formattedEntryTime = DirectEntryContract.formatIsoTimestampHcmUi(
            isoOrNull = item.submittedAt,
            fallbackIso = item.createdAt.ifBlank { item.updatedAt }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Số lượng NLĐ: ${item.entryCount} · Lần cập nhật #${item.version}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                fontWeight = FontWeight.Medium,
                color = SemanticColors.TextPrimary
            )
            if (formattedEntryTime.isNotBlank()) {
                Text(
                    text = "Thời gian nhập: $formattedEntryTime",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    fontFamily = JetBrainsMono,
                    color = SemanticColors.TextSecondary
                )
            }
            Text(
                text = "Cập nhật: ${DirectEntryContract.formatIsoTimestampHcmUi(item.updatedAt).ifBlank { item.updatedAt.take(19).replace('T', ' ') }}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextSecondary
            )
        }
        if (canSubmitDraft) {
            Text(
                text = "Đợt này đang ở Bản nháp nên chưa hiển thị trong danh sách Nhân sự. Bấm Gửi chính thức để đẩy lên hệ thống.",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.WarningText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onSubmitDraft,
                    enabled = !busy,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusXS),
                    modifier = Modifier.testTag("submit_draft_submission_${item.submissionId}")
                ) {
                    Text(if (busy) "Đang gửi…" else "Gửi chính thức")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkerFiltersBottomSheet(
    catalog: DirectEntryCatalog?,
    selectedProviderType: String?,
    selectedStatusCode: String?,
    selectedConfirmationStatus: String?,
    selectedProjectId: String?,
    selectedRecruiterId: String?,
    selectedBorrowedIdOnly: Boolean = false,
    onApply: (
        providerType: String?,
        statusCode: String?,
        confirmationStatus: String?,
        projectId: String?,
        recruiterId: String?,
        borrowedIdOnly: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftProvider by remember(selectedProviderType) { mutableStateOf(selectedProviderType) }
    var draftStatus by remember(selectedStatusCode) { mutableStateOf(selectedStatusCode) }
    var draftConfirmation by remember(selectedConfirmationStatus) { mutableStateOf(selectedConfirmationStatus) }
    var draftProjectId by remember(selectedProjectId) { mutableStateOf(selectedProjectId) }
    var draftRecruiterId by remember(selectedRecruiterId) { mutableStateOf(selectedRecruiterId) }
    var draftBorrowedIdOnly by remember(selectedBorrowedIdOnly) { mutableStateOf(selectedBorrowedIdOnly) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("worker_filter_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bộ lọc NLĐ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng bộ lọc",
                        tint = SemanticColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Nguồn tuyển",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            null to "Tất cả",
                            "hrp_direct" to "HRP trực tiếp",
                            "hrp_ctv" to "CTV",
                            "vendor" to "Vendor"
                        ).forEach { (code, label) ->
                            val tagSuffix = code ?: "all"
                            HrpTonalChip(
                                label = label,
                                selected = draftProvider == code,
                                showSelectedCheck = true,
                                onClick = { draftProvider = code },
                                testTag = "worker_source_filter_$tagSuffix"
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Trạng thái làm việc",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HrpTonalChip(
                            label = "Mọi trạng thái",
                            selected = draftStatus == null,
                            showSelectedCheck = true,
                            onClick = { draftStatus = null },
                            testTag = "worker_status_filter_all"
                        )
                        WORK_STATUS_FILTER_OPTIONS.forEach { (code, label) ->
                            HrpTonalChip(
                                label = label,
                                selected = draftStatus == code,
                                showSelectedCheck = true,
                                onClick = { draftStatus = if (draftStatus == code) null else code },
                                testTag = "worker_status_filter_$code"
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Xác nhận tiếp nhận",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HrpTonalChip(
                            label = "Tất cả",
                            selected = draftConfirmation == null,
                            showSelectedCheck = true,
                            onClick = { draftConfirmation = null },
                            testTag = "worker_confirmation_filter_all"
                        )
                        listOf("PENDING" to "Chờ xác nhận", "CONFIRMED" to "Đã xác nhận").forEach { (confCode, confLabel) ->
                            HrpTonalChip(
                                label = confLabel,
                                selected = draftConfirmation == confCode,
                                showSelectedCheck = true,
                                onClick = { draftConfirmation = if (draftConfirmation == confCode) null else confCode },
                                testTag = "worker_confirmation_filter_$confCode"
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Hồ sơ đặc biệt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HrpTonalChip(
                            label = "Đang mượn CCCD",
                            selected = draftBorrowedIdOnly,
                            showSelectedCheck = true,
                            onClick = { draftBorrowedIdOnly = !draftBorrowedIdOnly },
                            testTag = "worker_borrowed_id_filter_sheet_chip"
                        )
                    }
                }

                if (!catalog?.projects.isNullOrEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Dự án",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            catalog?.projects.orEmpty().take(16).forEach { proj ->
                                HrpTonalChip(
                                    label = proj.displayName,
                                    selected = draftProjectId == proj.projectId,
                                    showSelectedCheck = true,
                                    onClick = {
                                        draftProjectId = if (draftProjectId == proj.projectId) null else proj.projectId
                                    }
                                )
                            }
                        }
                    }
                }

                if (!catalog?.recruiters.isNullOrEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Người tuyển",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            catalog?.recruiters.orEmpty().take(12).forEach { rec ->
                                HrpTonalChip(
                                    label = rec.displayName,
                                    selected = draftRecruiterId == rec.recruiterId,
                                    showSelectedCheck = true,
                                    onClick = {
                                        draftRecruiterId = if (draftRecruiterId == rec.recruiterId) null else rec.recruiterId
                                    }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HrpSoftTonalButton(
                    label = "Đặt lại",
                    onClick = {
                        draftProvider = null
                        draftStatus = null
                        draftConfirmation = null
                        draftProjectId = null
                        draftRecruiterId = null
                        draftBorrowedIdOnly = false
                    },
                    minHeight = 44.dp,
                    cornerRadius = 12.dp,
                    testTag = "worker_filter_reset_button",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onApply(draftProvider, draftStatus, draftConfirmation, draftProjectId, draftRecruiterId, draftBorrowedIdOnly)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(44.dp)
                        .testTag("worker_filter_apply_button")
                ) {
                    Text("Áp dụng", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkerOperationsRowCard(
    worker: WorkerProfileEntity,
    onViewDetail: () -> Unit,
    onProposeChange: () -> Unit = {},
    onDirectEdit: () -> Unit,
    isDirectEditLoading: Boolean = false
) {
    val actions = worker.allowedActions
    val isPendingConfirm = worker.intakeConfirmationStatus?.trim().equals("PENDING", ignoreCase = true)
    val (pillLabel, pillBg, pillFg) = when {
        isPendingConfirm -> Triple("Chờ xác nhận", SemanticColors.WarningBg, SemanticColors.WarningText)
        worker.employmentStatus == "ON" -> Triple("Đang làm", SemanticColors.SuccessBg, SemanticColors.SuccessText)
        worker.employmentStatus == "UNCONFIRMED" -> Triple("Đang chờ việc", SemanticColors.WarningBg, SemanticColors.WarningText)
        else -> Triple("Đã nghỉ", SemanticColors.ChipNeutralBg, SemanticColors.TextSecondary)
    }

    val sourceBadgeLabel = DirectEntryContract.workerSourceBadgeLabel(worker.providerType, worker.collaboratorId)
    val primaryCode = worker.workerCode?.trim()?.takeIf { it.isNotEmpty() }
        ?: worker.employeeCode.trim().takeIf { it.isNotEmpty() }
    val laborPart = worker.laborTypeDisplay.trim().takeIf { it.isNotEmpty() }
    val ctvPart = if (!worker.providerType.equals("vendor", ignoreCase = true) && !worker.collaboratorId.isNullOrBlank()) {
        val ctvName = worker.collaboratorDisplayName?.trim()?.ifEmpty { null } ?: worker.collaboratorId.trim()
        "CTV: $ctvName"
    } else {
        null
    }
    val recruiterPart = worker.recruiterDisplay.trim().takeIf { it.isNotEmpty() && ctvPart != null }?.let { "NT: $it" }
    val datePart = worker.firstWorkDate.trim().takeIf { it.isNotEmpty() }?.let {
        "Vào: ${DirectEntryContract.isoDateToUiDate(it)}"
    }
    val metaLine = listOfNotNull(primaryCode, sourceBadgeLabel, laborPart, ctvPart, recruiterPart, datePart)
        .joinToString(" · ")

    val canQuickEdit = actions.directEdit || actions.proposeChange

    val cardModifier = Modifier
        .fillMaxWidth()
        .hrpCardSurface(cornerRadius = 16.dp)
        .let { baseMod ->
            if (actions.view) {
                baseMod
                    .clickable(onClick = onViewDetail)
                    .testTag("worker_detail_${worker.entryId}")
            } else {
                baseMod
            }
        }
        .padding(horizontal = 14.dp, vertical = 12.dp)

    Column(
        modifier = cardModifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HrpInitialsAvatar(
                fullName = worker.displayName,
                size = 40.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Line 1: FULL worker name (never crushed by competing pills!) + ONE calm status pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = worker.displayName.ifBlank { "Chưa cập nhật họ tên" },
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = pillLabel,
                        containerColor = pillBg,
                        contentColor = pillFg
                    )
                }

                // Line 2: Clean project/company name + quiet trailing affordance (chevron / subtle overflow)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = worker.projectDisplay.trim().ifBlank { "Chưa gắn dự án" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal,
                        color = SemanticColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (canQuickEdit) {
                        val editTag = if (actions.directEdit) {
                            "worker_direct_edit_${worker.entryId}"
                        } else {
                            "worker_propose_${worker.entryId}"
                        }
                        val editContentDescription = if (actions.directEdit) {
                            "Sửa trực tiếp"
                        } else {
                            "Đề xuất thay đổi"
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isDirectEditLoading) {
                                    if (actions.directEdit) onDirectEdit() else onProposeChange()
                                }
                                .testTag(editTag),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDirectEditLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = editContentDescription,
                                    tint = SemanticColors.TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    if (actions.view) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Xem chi tiết",
                            tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Line 3: Quiet dot-separated metadata caption (zero competing badge soup!)
                if (metaLine.isNotEmpty()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Concise loan badge ONLY when actually loaned
                val loanBadges = buildList {
                    worker.activeLoanOutProjectName?.takeIf { it.isNotBlank() }?.let {
                        add("Đang tăng cường tại $it" to true)
                    }
                    worker.pendingLoanTargetProjectName?.takeIf { it.isNotBlank() }?.let {
                        add("Chờ duyệt tăng cường tại $it" to false)
                    }
                    if (worker.isTemporaryLoan) {
                        add("Tăng cường từ ${worker.loanHomeProjectName?.takeIf { it.isNotBlank() } ?: "dự án chính"}" to true)
                        if (worker.intakeConfirmationStatus.equals("PENDING", ignoreCase = true)) {
                            add("Chờ dự án chính duyệt" to false)
                        }
                        if (!worker.countsForRecruitmentKpi) {
                            add("Không tính trùng KPI 30 ngày" to false)
                        }
                    }
                    DirectEntryContract.formatBorrowedIdBadge(
                        isBorrowedId = worker.isBorrowedId,
                        holderName = worker.borrowedHolderFullName,
                        cccdMasked = worker.borrowedHolderCccdMasked
                    )?.let { badge ->
                        add(badge to false)
                    }
                }
                if (loanBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        loanBadges.forEach { (label, isInfo) ->
                            HrpStatusBadge(
                                text = label,
                                containerColor = if (isInfo) SemanticColors.InfoBg else SemanticColors.WarningBg,
                                contentColor = if (isInfo) SemanticColors.InfoText else SemanticColors.WarningText
                            )
                        }
                    }
                }
            }
        }

        if (worker.pendingRequestSummary.isNotBlank() || worker.lastDecisionSummary.isNotBlank()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (worker.pendingRequestSummary.isNotBlank()) {
                    HrpStatusBadge(
                        text = worker.pendingRequestSummary.trim(),
                        containerColor = SemanticColors.WarningBg,
                        contentColor = SemanticColors.WarningText
                    )
                }
                if (worker.lastDecisionSummary.isNotBlank()) {
                    Text(
                        text = worker.lastDecisionSummary.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkerEntryDetailDialog(
    detail: WorkerEntryDetail,
    catalog: DirectEntryCatalog? = null,
    serverBaseUrl: String = "",
    workerProfileDetail: WorkerProfileSummary? = null,
    workerProfileLoading: Boolean = false,
    canDirectEdit: Boolean = false,
    canProposeChange: Boolean = false,
    onDirectEdit: (() -> Unit)? = null,
    onProposeChange: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onDownloadDocument: ((downloadPath: String) -> Unit)? = null,
    adminDeleteBusy: Boolean = false,
    adminDeleteError: String? = null,
    onClearAdminDeleteError: (() -> Unit)? = null,
    onAdminDeleteEpisode: ((reason: String) -> Unit)? = null
) {
    val cleanBase = serverBaseUrl.trim().trimEnd('/')
    val statusLabel = DirectEntryContract.workStatusUiLabel(detail.employmentStatus)
    val (statusBg, statusFg) = when (detail.employmentStatus) {
        "ON" -> SemanticColors.SuccessBg to SemanticColors.SuccessText
        "UNCONFIRMED" -> SemanticColors.WarningBg to SemanticColors.WarningText
        else -> SemanticColors.ErrorBg to SemanticColors.ErrorText
    }
    val confirmLabel = DirectEntryContract.intakeConfirmationUiLabel(detail.intakeConfirmationStatus)
    val (confirmBg, confirmFg) = when (detail.intakeConfirmationStatus?.trim()?.uppercase(Locale.ROOT)) {
        "PENDING" -> SemanticColors.WarningBg to SemanticColors.WarningText
        "CONFIRMED" -> SemanticColors.InfoBg to SemanticColors.InfoText
        else -> SemanticColors.SurfaceSubtle to SemanticColors.TextSecondary
    }
    var revisionsExpanded by remember(detail.entryId) { mutableStateOf(false) }
    var showAdminDeleteDialog by remember(detail.entryId) { mutableStateOf(false) }
    var adminDeleteReason by remember(detail.entryId) { mutableStateOf("") }
    var localAdminDeleteError by remember(detail.entryId) { mutableStateOf<String?>(null) }
    var workerDetailLightboxTarget by remember(detail.entryId) { mutableStateOf<HrpLightboxImageTarget?>(null) }
    val detailScrollState = rememberScrollState()
    if (showAdminDeleteDialog && onAdminDeleteEpisode != null) {
        val effectiveAdminDeleteErr = localAdminDeleteError ?: adminDeleteError
        Dialog(
            onDismissRequest = { if (!adminDeleteBusy) showAdminDeleteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
                color = SemanticColors.SurfaceLight,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .testTag("worker_detail_admin_delete_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Xác nhận xóa đợt làm việc",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Bạn sắp xóa đợt làm việc ${detail.employeeCode} của NLĐ ${detail.displayName}. Thao tác này không thể hoàn tác.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextPrimary
                    )
                    OutlinedTextField(
                        value = adminDeleteReason,
                        onValueChange = {
                            localAdminDeleteError = null
                            onClearAdminDeleteError?.invoke()
                            adminDeleteReason = sanitizeMultiLineInput(it, 500)
                        },
                        label = { Text("Lý do xóa đợt làm việc (3–500 ký tự) *") },
                        enabled = !adminDeleteBusy,
                        minLines = 2,
                        maxLines = 4,
                        isError = !effectiveAdminDeleteErr.isNullOrBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worker_detail_admin_delete_reason_input")
                    )
                    if (!effectiveAdminDeleteErr.isNullOrBlank()) {
                        Text(
                            text = effectiveAdminDeleteErr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("worker_detail_admin_delete_error")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !adminDeleteBusy,
                            onClick = { showAdminDeleteDialog = false }
                        ) {
                            Text("Hủy")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            enabled = !adminDeleteBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("worker_detail_admin_delete_confirm_button"),
                            onClick = {
                                val trimmed = adminDeleteReason.trim()
                                if (trimmed.length !in 3..500 || DirectEntryContract.hasControlCharacter(trimmed)) {
                                    localAdminDeleteError = "Vui lòng nhập lý do xóa đợt làm việc từ 3 đến 500 ký tự."
                                    return@Button
                                }
                                onAdminDeleteEpisode(trimmed)
                            }
                        ) {
                            Text(if (adminDeleteBusy) "Đang xóa…" else "Xóa đợt làm việc")
                        }
                    }
                }
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SemanticColors.SurfaceLight,
        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val portraitUrl = if (!detail.portraitPreviewPath.isNullOrBlank() && cleanBase.isNotEmpty()) {
                    "$cleanBase${detail.portraitPreviewPath}"
                } else {
                    null
                }
                var portraitLoadFailed by remember(portraitUrl) { mutableStateOf(false) }
                if (portraitUrl != null && !portraitLoadFailed) {
                    AsyncImage(
                        model = portraitUrl,
                        contentDescription = "Ảnh chân dung ${detail.displayName}",
                        contentScale = ContentScale.Crop,
                        onError = { portraitLoadFailed = true },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, SemanticColors.SurfaceBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                workerDetailLightboxTarget = HrpLightboxImageTarget(
                                    imageUrl = portraitUrl,
                                    title = "Ảnh chân dung — ${detail.displayName.ifBlank { detail.employeeCode }}"
                                )
                            }
                            .testTag("worker_detail_portrait_preview")
                    )
                } else {
                    HrpInitialsAvatar(
                        fullName = detail.displayName,
                        size = 52.dp,
                        cornerRadius = 14.dp
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = detail.displayName.ifBlank { "Chưa cập nhật họ tên" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HrpStatusBadge(
                            text = statusLabel,
                            containerColor = statusBg,
                            contentColor = statusFg
                        )
                        if (confirmLabel != null) {
                            HrpStatusBadge(
                                text = confirmLabel,
                                containerColor = confirmBg,
                                contentColor = confirmFg
                            )
                        }
                        DirectEntryContract.formatBorrowedIdBadge(
                            isBorrowedId = detail.isBorrowedId,
                            holderName = detail.borrowedHolderFullName,
                            cccdMasked = detail.borrowedHolderCccdMasked
                        )?.let { badge ->
                            HrpStatusBadge(
                                text = badge,
                                containerColor = SemanticColors.WarningBg,
                                contentColor = SemanticColors.WarningText
                            )
                        }
                        detail.workerCode?.trim()?.takeIf { it.isNotEmpty() }?.let { wCode ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SemanticColors.SuccessBg,
                                border = BorderStroke(1.dp, SemanticColors.SuccessBorder)
                            ) {
                                Text(
                                    text = "Mã NLĐ: $wCode",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.SuccessText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SemanticColors.InfoBg,
                            border = BorderStroke(1.dp, SemanticColors.InfoBorder)
                        ) {
                            Text(
                                text = "Mã đợt: ${detail.employeeCode}",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.InfoText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(detailScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WorkerDetailGroupTile(title = "Cá nhân & Định danh") {
                    detail.workerCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
                        DetailItemRow("Mã NLĐ", it, tabular = true)
                    }
                    DetailItemRow("Mã đợt", detail.employeeCode.trim().ifEmpty { "—" }, tabular = true)
                    DetailItemRow("Giới tính", DirectEntryContract.genderUiLabel(detail.gender))
                    DetailItemRow(
                        "Ngày sinh",
                        detail.dateOfBirth?.trim()?.takeIf { it.isNotEmpty() }?.let {
                            DirectEntryContract.isoDateToUiDate(DirectEntryContract.toDirectEditDateInputValue(it).ifEmpty { it })
                        } ?: "—",
                        tabular = true
                    )
                    val detailPhoneDisplay = detail.phone?.trim()?.ifEmpty { null }?.let { raw ->
                        if (detail.isPhoneMasked) "$raw (đã ẩn một phần)" else raw
                    } ?: "—"
                    DetailItemRow("Số điện thoại", detailPhoneDisplay, tabular = true)
                    val displayCccd = detail.nationalId?.trim()?.ifEmpty { null }
                        ?: workerProfileDetail?.nationalIdMasked?.trim()?.ifEmpty { null }
                        ?: "—"
                    DetailItemRow("Số CCCD", displayCccd, tabular = true)
                    if (detail.isBorrowedId) {
                        DetailItemRow(
                            "Người cho mượn CCCD",
                            detail.borrowedHolderFullName?.trim()?.ifEmpty { null } ?: "Chủ CCCD"
                        )
                        val borrowedCccdDisplay = detail.borrowedHolderCccd?.trim()?.ifEmpty { null }
                            ?: detail.borrowedHolderCccdMasked?.trim()?.ifEmpty { null }
                            ?: "—"
                        DetailItemRow("CCCD người cho mượn", borrowedCccdDisplay, tabular = true)
                    }
                    DetailItemRow(
                        "Ngày cấp CCCD",
                        detail.nationalIdIssuedAt?.trim()?.takeIf { it.isNotEmpty() }?.let {
                            DirectEntryContract.isoDateToUiDate(DirectEntryContract.toDirectEditDateInputValue(it).ifEmpty { it })
                        } ?: "—",
                        tabular = true
                    )
                    if (!detail.nationalIdIssuedPlace.isNullOrBlank()) {
                        DetailItemRow("Nơi cấp CCCD", detail.nationalIdIssuedPlace.trim())
                    }
                    DetailItemRow("Địa chỉ", detail.address?.trim()?.ifEmpty { null } ?: "—")
                    if (workerProfileDetail != null) {
                        DetailItemRow(
                            "Người tạo hồ sơ",
                            DirectEntryContract.formatWorkerProfileCreatorDisplay(workerProfileDetail.createdByDisplayName)
                        )
                        DetailItemRow(
                            "Thời điểm tạo",
                            DirectEntryContract.formatWorkerProfileCreatedAtVn(workerProfileDetail.createdAt),
                            tabular = true
                        )
                    }
                }

                WorkerDetailGroupTile(title = "Dự án & Tuyển dụng") {
                    DetailItemRow(
                        "Ngày đầu đi làm",
                        detail.firstWorkDate.trim().takeIf { it.isNotEmpty() }?.let {
                            DirectEntryContract.isoDateToUiDate(it)
                        } ?: "—",
                        tabular = true
                    )
                    DetailItemRow("Loại hình LĐ", detail.laborTypeDisplay.trim().ifEmpty { "—" })
                    val sourceBadge = DirectEntryContract.workerSourceBadgeLabel(detail.providerType, detail.collaboratorId)
                    DetailItemRow(
                        "Nguồn tuyển",
                        sourceBadge.ifEmpty { "—" }
                    )
                    if (!detail.providerType.equals("vendor", ignoreCase = true) && !detail.collaboratorId.isNullOrBlank()) {
                        DetailItemRow(
                            "Cộng tác viên",
                            detail.collaboratorDisplayName?.trim()?.ifEmpty { null } ?: detail.collaboratorId.trim()
                        )
                    }
                    val resolvedRecruiterName = detail.recruiterDisplay?.trim()?.ifEmpty { null }
                        ?: catalog?.recruiters?.firstOrNull { it.recruiterId == detail.recruiterId }?.label
                        ?: catalog?.recruiters?.firstOrNull { it.recruiterId == detail.recruiterId }?.displayName
                    if (!resolvedRecruiterName.isNullOrBlank()) {
                        DetailItemRow("Người tuyển", resolvedRecruiterName)
                    }
                    val effectiveDateUi = detail.employmentEffectiveDate.trim().takeIf { it.isNotEmpty() }?.let {
                        DirectEntryContract.isoDateToUiDate(it)
                    }.orEmpty()
                    if (detail.isTemporaryLoan ||
                        !detail.activeLoanOutProjectName.isNullOrBlank() ||
                        !detail.pendingLoanTargetProjectName.isNullOrBlank()
                    ) {
                        if (detail.isTemporaryLoan) {
                            DetailItemRow("Hình thức phân công", "Tăng cường tạm thời")
                            detail.loanHomeProjectName?.takeIf { it.isNotBlank() }?.let {
                                DetailItemRow("Tăng cường từ", it)
                            }
                            if (detail.intakeConfirmationStatus.equals("PENDING", ignoreCase = true)) {
                                DetailItemRow("Trạng thái duyệt", "Chờ dự án chính duyệt")
                            }
                            if (!detail.countsForRecruitmentKpi) {
                                DetailItemRow("Ghi nhận KPI", "Không tính trùng KPI 30 ngày")
                            }
                        }
                        detail.activeLoanOutProjectName?.takeIf { it.isNotBlank() }?.let {
                            DetailItemRow("Đang tăng cường tại", it)
                        }
                        detail.pendingLoanTargetProjectName?.takeIf { it.isNotBlank() }?.let {
                            DetailItemRow("Chờ duyệt tăng cường tại", it)
                        }
                    }
                    DetailItemRow(
                        "Trạng thái",
                        if (effectiveDateUi.isNotEmpty()) "$statusLabel ($effectiveDateUi)" else statusLabel,
                        tabular = true
                    )
                    if (confirmLabel != null) {
                        val confirmedAtUi = detail.intakeConfirmedAt?.takeIf { it.isNotBlank() }?.let {
                            DirectEntryContract.formatIsoTimestampHcmUi(it)
                        }
                        DetailItemRow(
                            "Xác nhận tiếp nhận",
                            if (!confirmedAtUi.isNullOrBlank()) "$confirmLabel ($confirmedAtUi)" else confirmLabel,
                            tabular = true
                        )
                    }
                    if (detail.employmentStatus.equals("OFF", ignoreCase = true)) {
                        val explicitLeaveDateUi = detail.employmentLeaveDate?.trim()?.takeIf { it.isNotEmpty() }?.let {
                            DirectEntryContract.isoDateToUiDate(it)
                        }
                        if (!explicitLeaveDateUi.isNullOrEmpty()) {
                            DetailItemRow("Ngày nghỉ", explicitLeaveDateUi, tabular = true)
                        }
                    }
                    if (!detail.employmentLeaveReason.isNullOrBlank()) {
                        DetailItemRow("Lý do nghỉ", detail.employmentLeaveReason.trim())
                    }
                    if (!detail.generalNote.isNullOrBlank()) {
                        DetailItemRow("Ghi chú", detail.generalNote.trim())
                    }
                }

                WorkerDetailGroupTile(title = "Thanh toán & Ngân hàng") {
                    DetailItemRow("Ngân hàng", detail.bankName?.trim()?.ifEmpty { null } ?: "—")
                    DetailItemRow("Số tài khoản", detail.accountNumber?.trim()?.ifEmpty { null } ?: "—", tabular = true)
                    DetailItemRow("Chủ tài khoản", detail.accountHolderName?.trim()?.ifEmpty { null } ?: "—")
                }

                if (detail.documents.isNotEmpty()) {
                    WorkerDetailGroupTile(title = "Tài liệu đính kèm trên máy chủ") {
                        detail.documents.forEach { doc ->
                            val docTypeLabel = when (doc.documentType) {
                                "WORKER_PORTRAIT" -> "Ảnh chân dung"
                                "CCCD_FRONT" -> "CCCD mặt trước"
                                "CCCD_BACK" -> "CCCD mặt sau"
                                "EMPLOYMENT_CONTRACT" -> "Hợp đồng lao động"
                                "BANK_QR" -> "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)"
                                else -> doc.documentType
                            }
                            val docStatusLabel = when (doc.uploadStatus) {
                                "READY" -> "Sẵn sàng"
                                "QUEUED" -> "Đang tải lên"
                                "STAGED" -> "Đang xử lý"
                                "FAILED" -> "Lỗi tải lên"
                                else -> "Đang đồng bộ"
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "$docTypeLabel ($docStatusLabel)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextPrimary
                                        )
                                        if (!doc.inheritedFromEntryId.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = SemanticColors.InfoBg
                                            ) {
                                                Text(
                                                    text = "Kế thừa từ đợt trước",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SemanticColors.InfoText,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val dl = doc.downloadPath
                                    if (!dl.isNullOrBlank() && onDownloadDocument != null) {
                                        TextButton(onClick = { onDownloadDocument(dl) }) {
                                            Text("Tải về")
                                        }
                                    }
                                }
                                if (!doc.previewPath.isNullOrBlank() && cleanBase.isNotEmpty()) {
                                    val docPreviewUrl = "$cleanBase${doc.previewPath}"
                                    var docPreviewFailed by remember(docPreviewUrl) { mutableStateOf(false) }
                                    if (!docPreviewFailed) {
                                        AsyncImage(
                                            model = docPreviewUrl,
                                            contentDescription = docTypeLabel,
                                            contentScale = ContentScale.Fit,
                                            onError = { docPreviewFailed = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(SemanticColors.SurfaceLight)
                                                .clickable {
                                                    workerDetailLightboxTarget = HrpLightboxImageTarget(
                                                        imageUrl = docPreviewUrl,
                                                        title = docTypeLabel
                                                    )
                                                }
                                                .testTag("worker_detail_doc_preview_${doc.documentType}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (detail.workerId != null) {
                    val revisions = workerProfileDetail?.revisions.orEmpty()
                    WorkerDetailGroupTile(title = "Lịch sử chỉnh sửa hồ sơ") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { revisionsExpanded = !revisionsExpanded }
                                .testTag("worker_detail_revisions_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    workerProfileLoading -> "Đang tải lịch sử chỉnh sửa…"
                                    revisions.isEmpty() -> "Chưa có lịch sử chỉnh sửa"
                                    else -> "${revisions.size} lần cập nhật"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            Icon(
                                imageVector = if (revisionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimatedVisibility(visible = revisionsExpanded && revisions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                revisions.take(15).forEach { rev ->
                                    val timeUi = DirectEntryContract.formatIsoTimestampHcmUi(rev.createdAt)
                                    val sourceLabel = DirectEntryContract.formatRevisionSourceLabel(
                                        source = rev.source,
                                        reasonNote = rev.reasonNote,
                                        version = rev.version
                                    )
                                    val friendlyFields = DirectEntryContract.formatRevisionChangedFieldsUi(rev.changedFields)
                                    val friendlyReason = DirectEntryContract.formatRevisionReasonUi(rev.source, rev.reasonNote)
                                    val isSystemSync = DirectEntryContract.isSystemRevision(rev.source, rev.reasonNote)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(SemanticColors.SurfaceLight, RoundedCornerShape(8.dp))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Lần ${rev.version} · $sourceLabel${if (timeUi.isNotBlank()) " · $timeUi" else ""}",
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.TextPrimary
                                        )
                                        Text(
                                            text = if (friendlyFields.isNotEmpty()) {
                                                "Đã cập nhật: ${friendlyFields.joinToString(", ")}"
                                            } else {
                                                "Đã cập nhật thông tin hồ sơ"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextSecondary
                                        )
                                        if (!rev.actorDisplayName.isNullOrBlank()) {
                                            Text(
                                                text = "Người thực hiện: ${rev.actorDisplayName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.TextSecondary
                                            )
                                        }
                                        if (!friendlyReason.isNullOrBlank()) {
                                            Text(
                                                text = "${if (isSystemSync) "Ghi chú" else "Lý do"}: $friendlyReason",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (detail.canAdminDeleteEpisode && onAdminDeleteEpisode != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Quản trị đợt làm việc (BoD / Admin)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.ErrorText
                            )
                            Text(
                                text = "Chỉ xóa đợt làm việc nhập nhầm khi chưa phát sinh ứng lương, chấm công/bảng lương hoặc điều động tăng cường hoạt động.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            OutlinedButton(
                                onClick = {
                                    localAdminDeleteError = null
                                    onClearAdminDeleteError?.invoke()
                                    showAdminDeleteDialog = true
                                },
                                enabled = !adminDeleteBusy,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("worker_detail_admin_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Xóa đợt làm việc", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = if ((canDirectEdit && onDirectEdit != null) || (canProposeChange && onProposeChange != null)) {
            {
                if (canDirectEdit && onDirectEdit != null) {
                    TextButton(
                        onClick = onDirectEdit,
                        modifier = Modifier.testTag("worker_detail_dialog_edit_button")
                    ) {
                        Text("Sửa hồ sơ", fontWeight = FontWeight.SemiBold)
                    }
                } else if (canProposeChange && onProposeChange != null) {
                    TextButton(
                        onClick = onProposeChange,
                        modifier = Modifier.testTag("worker_detail_dialog_propose_button")
                    ) {
                        Text("Đề xuất sửa", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else null,
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD)
            ) {
                Text("Đóng")
            }
        }
    )
    workerDetailLightboxTarget?.let { target ->
        HrpZoomableImageLightboxDialog(
            imageUrl = target.imageUrl,
            title = target.title,
            onDismiss = { workerDetailLightboxTarget = null }
        )
    }
}

@Composable
private fun WorkerDetailGroupTile(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpMutedTile()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
internal fun WorkerProposeChangeDialog(
    worker: WorkerProfileEntity,
    baselineDetail: WorkerEntryDetail?,
    catalog: DirectEntryCatalog?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (targetKind: String, expectedVersion: Int, proposal: JSONObject, reason: String?) -> Unit,
    renderInDialog: Boolean = true,
    transferNotification: WorkerTransferNotificationItem? = null
) {
    val context = LocalContext.current
    val expectedVersion = baselineDetail?.version ?: worker.entryVersion
    var selectedTargetKind by remember { mutableStateOf("ENTRY_FIELD") }

    // ENTRY_FIELD fields (keyed on worker.entryId so 409 baseline reload preserves user draft edits)
    var projectId by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.projectId ?: worker.projectId)
    }
    var firstWorkDateUi by remember(worker.entryId) {
        mutableStateOf(DirectEntryContract.isoDateToUiDate(baselineDetail?.firstWorkDate ?: worker.firstWorkDate))
    }
    var laborTypeKey by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.laborType ?: worker.laborType)
    }
    var displayName by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.displayName ?: worker.displayName)
    }
    val proposePhoneMasked = baselineDetail?.isPhoneMasked == true
    val proposeMaskedPhoneDisplay = if (proposePhoneMasked) baselineDetail?.phone?.trim()?.ifEmpty { null } else null
    var phone by remember(worker.entryId) {
        mutableStateOf(if (proposePhoneMasked) "" else baselineDetail?.phone.orEmpty())
    }
    var sourceMode by remember(worker.entryId) {
        mutableStateOf(
            WorkerSourceMode.fromServer(
                baselineDetail?.providerType ?: worker.providerType,
                baselineDetail?.collaboratorId ?: worker.collaboratorId
            )
        )
    }
    var recruiterId by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.recruiterId ?: worker.recruiterId)
    }
    var collaboratorId by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.collaboratorId ?: worker.collaboratorId)
    }
    var collaboratorDisplayName by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.collaboratorDisplayName ?: worker.collaboratorDisplayName)
    }

    // PAYMENT fields
    var bankId by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.bankId ?: catalog?.banks?.firstOrNull()?.bankId.orEmpty())
    }
    var accountNumber by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.accountNumber.orEmpty())
    }
    var accountHolderName by remember(worker.entryId) {
        mutableStateOf(baselineDetail?.accountHolderName ?: worker.displayName)
    }
    var hydratedInitialDetail by remember(worker.entryId) {
        mutableStateOf(baselineDetail != null)
    }
    LaunchedEffect(worker.entryId, baselineDetail != null) {
        if (!hydratedInitialDetail && baselineDetail != null) {
            hydratedInitialDetail = true
            projectId = baselineDetail.projectId
            firstWorkDateUi = DirectEntryContract.isoDateToUiDate(baselineDetail.firstWorkDate)
            laborTypeKey = baselineDetail.laborType
            displayName = baselineDetail.displayName
            phone = if (baselineDetail.isPhoneMasked) "" else baselineDetail.phone.orEmpty()
            sourceMode = WorkerSourceMode.fromServer(baselineDetail.providerType, baselineDetail.collaboratorId)
            recruiterId = baselineDetail.recruiterId
            collaboratorId = baselineDetail.collaboratorId
            collaboratorDisplayName = baselineDetail.collaboratorDisplayName
            bankId = baselineDetail.bankId ?: catalog?.banks?.firstOrNull()?.bankId.orEmpty()
            accountNumber = baselineDetail.accountNumber.orEmpty()
            accountHolderName = baselineDetail.accountHolderName ?: worker.displayName
        }
    }

    // WORK_STATUS fields
    val baselineStatus = baselineDetail?.employmentStatus ?: worker.employmentStatus
    val allowedStatusCodes = remember(baselineStatus) {
        DirectEntryContract.allowedWorkStatusTargets(baselineStatus)
    }
    val offDateSpec = remember(
        baselineDetail?.firstWorkDate,
        baselineDetail?.suggestedOffDate,
        baselineDetail?.subsequentEpisodeFirstWorkDate,
        baselineDetail?.subsequentEpisodeProjectName,
        worker.firstWorkDate,
        worker.suggestedOffDate,
        worker.subsequentEpisodeFirstWorkDate,
        worker.subsequentEpisodeProjectName,
        transferNotification?.targetFirstWorkDate,
        transferNotification?.targetProjectName
    ) {
        DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = baselineDetail?.firstWorkDate ?: worker.firstWorkDate,
            suggestedOffDate = baselineDetail?.suggestedOffDate ?: worker.suggestedOffDate,
            subsequentEpisodeFirstWorkDate = baselineDetail?.subsequentEpisodeFirstWorkDate
                ?: worker.subsequentEpisodeFirstWorkDate,
            subsequentEpisodeProjectName = baselineDetail?.subsequentEpisodeProjectName
                ?: worker.subsequentEpisodeProjectName,
            transferTargetFirstWorkDate = transferNotification?.targetFirstWorkDate,
            transferTargetProjectName = transferNotification?.targetProjectName
        )
    }
    var targetStatus by remember(baselineStatus) {
        mutableStateOf(allowedStatusCodes.firstOrNull().orEmpty())
    }
    var userEditedEffectiveDate by remember(worker.entryId) { mutableStateOf(false) }
    var effectiveDateUi by remember(worker.entryId) {
        mutableStateOf(
            if (targetStatus == "OFF") {
                DirectEntryContract.isoDateToUiDate(offDateSpec.defaultOffDateIso)
            } else {
                DirectEntryContract.todayUiInHcm()
            }
        )
    }
    LaunchedEffect(targetStatus, offDateSpec.defaultOffDateIso) {
        if (!userEditedEffectiveDate && targetStatus == "OFF") {
            effectiveDateUi = DirectEntryContract.isoDateToUiDate(offDateSpec.defaultOffDateIso)
        }
    }
    var leaveReason by remember { mutableStateOf("") }

    var localError by remember { mutableStateOf<String?>(null) }

    val targetOptions = listOf(
        "ENTRY_FIELD" to "Thông tin hồ sơ",
        "PAYMENT" to "Tài khoản NH",
        "WORK_STATUS" to "Trạng thái LĐ"
    )

    val dialogBody: @Composable () -> Unit = {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .let { mod ->
                    if (renderInDialog) {
                        mod.padding(horizontal = 14.dp, vertical = 20.dp)
                    } else {
                        mod
                    }
                },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text("Đề xuất thay đổi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${worker.displayName} (${worker.employeeCode}) · v$expectedVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    targetOptions.forEach { (kind, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = selectedTargetKind == kind,
                            showSelectedCheck = true,
                            onClick = {
                                selectedTargetKind = kind
                                localError = null
                            },
                            testTag = "propose_target_$kind"
                        )
                    }
                }

                when (selectedTargetKind) {
                    "ENTRY_FIELD" -> {
                        if (catalog != null && catalog.projects.isNotEmpty()) {
                            KeyedSelectDropdownField(
                                label = "Dự án",
                                selectedLabel = catalog.projects.firstOrNull { it.projectId == projectId }?.displayName ?: projectId,
                                placeholder = "Chọn dự án",
                                options = catalog.projects.map { DropdownOptionItem(it.projectId, it.displayName) },
                                onSelect = { projectId = it.id },
                                testTag = "propose_project_dropdown"
                            )
                        }
                        if (catalog != null && catalog.laborTypes.isNotEmpty()) {
                            KeyedSelectDropdownField(
                                label = "Loại hình lao động",
                                selectedLabel = catalog.laborTypes.firstOrNull { it.laborTypeKey == laborTypeKey }?.displayName ?: laborTypeKey,
                                placeholder = "Chọn loại hình LĐ",
                                options = catalog.laborTypes.map { DropdownOptionItem(it.laborTypeKey, it.displayName) },
                                onSelect = { laborTypeKey = it.id },
                                testTag = "propose_labor_type_dropdown"
                            )
                        }
                        if (catalog != null) {
                            val proposeSourceOptions = buildList {
                                add(DropdownOptionItem(WorkerSourceMode.HRP_DIRECT.name, WorkerSourceMode.HRP_DIRECT.uiLabel))
                                add(DropdownOptionItem(WorkerSourceMode.VENDOR.name, WorkerSourceMode.VENDOR.uiLabel))
                                if (catalog.supportsCollaborators || sourceMode == WorkerSourceMode.CTV) {
                                    add(DropdownOptionItem(WorkerSourceMode.CTV.name, WorkerSourceMode.CTV.uiLabel))
                                }
                            }
                            KeyedSelectDropdownField(
                                label = "Nguồn tuyển",
                                selectedLabel = sourceMode.uiLabel,
                                placeholder = "Chọn nguồn tuyển",
                                options = proposeSourceOptions,
                                onSelect = { opt ->
                                    val newMode = WorkerSourceMode.valueOf(opt.id)
                                    val prevMode = sourceMode
                                    val keepRecruiter =
                                        (prevMode == WorkerSourceMode.HRP_DIRECT || prevMode == WorkerSourceMode.CTV) &&
                                            (newMode == WorkerSourceMode.HRP_DIRECT || newMode == WorkerSourceMode.CTV) &&
                                            catalog.recruiters.any { it.recruiterId == recruiterId && it.providerType == "hrp" }
                                    sourceMode = newMode
                                    if (!keepRecruiter) {
                                        val firstMatch = catalog.recruiters.firstOrNull { it.providerType == newMode.wireProviderType }
                                        recruiterId = firstMatch?.recruiterId.orEmpty()
                                    }
                                    if (newMode != WorkerSourceMode.CTV) {
                                        collaboratorId = null
                                        collaboratorDisplayName = null
                                    }
                                },
                                testTag = "propose_source_dropdown"
                            )
                            val matchingRecruiters = catalog.recruiters.filter { it.providerType == sourceMode.wireProviderType }
                            if (matchingRecruiters.isNotEmpty()) {
                                val selectedRec = matchingRecruiters.firstOrNull { it.recruiterId == recruiterId }
                                    ?: catalog.recruiters.firstOrNull { it.recruiterId == recruiterId }
                                SearchableSelectDropdownField(
                                    label = if (sourceMode == WorkerSourceMode.VENDOR) "Vendor tuyển" else "NVTD HRP",
                                    selectedLabel = selectedRec?.label ?: selectedRec?.displayName ?: recruiterId,
                                    placeholder = "Chọn người tuyển",
                                    options = matchingRecruiters.map { rec ->
                                        DropdownOptionItem(
                                            id = rec.recruiterId,
                                            label = rec.label.ifBlank { rec.displayName },
                                            subtitle = listOfNotNull(
                                                rec.personnelCode.takeIf { it.isNotBlank() },
                                                rec.teamDisplayName?.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            searchKeywords = "${rec.displayName} ${rec.personnelCode}"
                                        )
                                    },
                                    onSelect = { recruiterId = it.id },
                                    testTag = "propose_recruiter_dropdown"
                                )
                            }
                            if (sourceMode == WorkerSourceMode.CTV) {
                                val activeCollabs = catalog.collaborators.filter { it.active }
                                val collabLabel = DirectEntryContract.formatCollaboratorLabelForEdit(
                                    collaboratorId = collaboratorId,
                                    collaboratorDisplayName = collaboratorDisplayName
                                        ?: baselineDetail?.collaboratorDisplayName
                                        ?: worker.collaboratorDisplayName,
                                    catalog = catalog
                                )
                                SearchableSelectDropdownField(
                                    label = "Cộng tác viên (CTV) *",
                                    selectedLabel = collabLabel,
                                    placeholder = if (activeCollabs.isEmpty()) "Chưa có CTV đang hoạt động" else "Chọn Cộng tác viên",
                                    options = activeCollabs.map { col ->
                                        DropdownOptionItem(
                                            id = col.collaboratorId,
                                            label = col.displayName,
                                            searchKeywords = "${col.displayName} ${col.collaboratorId}"
                                        )
                                    },
                                    enabled = activeCollabs.isNotEmpty(),
                                    onSelect = {
                                        collaboratorId = it.id
                                        collaboratorDisplayName = it.label
                                    },
                                    testTag = "propose_collaborator_dropdown"
                                )
                            }
                        }
                        OutlinedTextField(
                            value = firstWorkDateUi,
                            onValueChange = { firstWorkDateUi = sanitizeSingleLineInput(it, 10) },
                            label = { Text("Ngày bắt đầu (DD/MM/YYYY)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = sanitizeSingleLineInput(it, 256) },
                            label = { Text("Họ và tên") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (baselineDetail != null) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = sanitizePhoneInput(it) },
                                label = { Text("Số điện thoại") },
                                placeholder = if (proposePhoneMasked) {
                                    { Text("Đã ẩn (${proposeMaskedPhoneDisplay ?: "***"}) — nhập số mới nếu cần đổi") }
                                } else {
                                    null
                                },
                                supportingText = if (proposePhoneMasked) {
                                    { Text("Để trống để giữ nguyên số điện thoại hiện tại.") }
                                } else {
                                    null
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("propose_change_phone_input")
                            )
                        }
                    }

                    "PAYMENT" -> {
                        if (catalog != null && catalog.banks.isNotEmpty()) {
                            KeyedSelectDropdownField(
                                label = "Ngân hàng *",
                                selectedLabel = catalog.banks.firstOrNull { it.bankId == bankId }?.displayName.orEmpty(),
                                placeholder = "Chọn ngân hàng",
                                options = catalog.banks.map { DropdownOptionItem(it.bankId, it.displayName) },
                                onSelect = { bankId = it.id },
                                testTag = "propose_bank_dropdown"
                            )
                        } else {
                            OutlinedTextField(
                                value = bankId,
                                onValueChange = { bankId = sanitizeSingleLineInput(it, 128) },
                                label = { Text("Mã ngân hàng *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = DirectEntryContract.sanitizePaymentAccountNumberInput(it) },
                            label = { Text("Số tài khoản (chữ không dấu / số) *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = accountHolderName,
                            onValueChange = { accountHolderName = sanitizeSingleLineInput(it, 256) },
                            label = { Text("Tên chủ tài khoản *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    "WORK_STATUS" -> {
                        Text(
                            text = "Hiện tại: ${DirectEntryContract.workStatusUiLabel(baselineStatus)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (allowedStatusCodes.isEmpty()) {
                            Text(
                                text = "Hồ sơ đã nghỉ việc, không thể chuyển trạng thái sang Đang làm hoặc Đang chờ việc.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WORK_STATUS_FILTER_OPTIONS
                                    .filter { (code, _) -> code in allowedStatusCodes }
                                    .forEach { (code, label) ->
                                        HrpTonalChip(
                                            label = label,
                                            selected = targetStatus == code,
                                            showSelectedCheck = true,
                                            onClick = {
                                                if (targetStatus != code) {
                                                    targetStatus = code
                                                    if (!userEditedEffectiveDate) {
                                                        effectiveDateUi = if (code == "OFF") {
                                                            DirectEntryContract.isoDateToUiDate(offDateSpec.defaultOffDateIso)
                                                        } else {
                                                            DirectEntryContract.todayUiInHcm()
                                                        }
                                                    }
                                                }
                                            },
                                            testTag = "propose_status_chip_$code"
                                        )
                                    }
                            }
                            OutlinedTextField(
                                value = effectiveDateUi,
                                onValueChange = {
                                    userEditedEffectiveDate = true
                                    effectiveDateUi = sanitizeSingleLineInput(it, 10)
                                },
                                label = { Text("Ngày hiệu lực (DD/MM/YYYY) *") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            showConstrainedIsoDatePickerDialog(
                                                context = context,
                                                currentUiOrIso = effectiveDateUi,
                                                fallbackIso = if (targetStatus == "OFF") {
                                                    offDateSpec.defaultOffDateIso
                                                } else {
                                                    DirectEntryContract.todayIsoInHcm()
                                                },
                                                minDateIso = if (targetStatus == "OFF") offDateSpec.minDateIso else null,
                                                maxDateIso = if (targetStatus == "OFF") {
                                                    offDateSpec.maxDateIso
                                                } else {
                                                    DirectEntryContract.todayIsoInHcm()
                                                },
                                                onPickedIso = { pickedIso ->
                                                    userEditedEffectiveDate = true
                                                    effectiveDateUi = DirectEntryContract.isoDateToUiDate(pickedIso)
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("propose_status_effective_date_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Chọn ngày hiệu lực"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("propose_status_effective_date_input")
                            )
                            if (targetStatus == "OFF" && offDateSpec.helperBannerVi != null) {
                                SmartOffDateHelperBanner(text = offDateSpec.helperBannerVi)
                            }
                            if (targetStatus == "OFF") {
                                OutlinedTextField(
                                    value = leaveReason,
                                    onValueChange = { leaveReason = sanitizeMultiLineInput(it, 4000) },
                                    label = { Text("Lý do nghỉ *") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("propose_leave_reason_input")
                                )
                            }
                        }
                    }
                }

                (localError ?: error)?.let { errMsg ->
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !busy) {
                        Text("Hủy")
                    }
                    Button(
                        enabled = !busy && !(selectedTargetKind == "WORK_STATUS" && allowedStatusCodes.isEmpty()),
                        onClick = {
                            localError = null
                            try {
                                val proposal = when (selectedTargetKind) {
                                    "ENTRY_FIELD" -> DirectEntryContract.buildEntryFieldChangeProposal(
                                        baselineWorker = worker,
                                        baselineDetail = baselineDetail,
                                        projectId = projectId,
                                        firstWorkDateUi = firstWorkDateUi,
                                        laborTypeKey = laborTypeKey,
                                        displayName = displayName,
                                        phone = phone,
                                        sourceMode = sourceMode,
                                        recruiterId = recruiterId,
                                        collaboratorId = collaboratorId
                                    )
                                    "PAYMENT" -> DirectEntryContract.buildPaymentChangeProposal(
                                        state = "provided",
                                        accountNumber = accountNumber,
                                        bankId = bankId,
                                        accountHolderName = accountHolderName
                                    )
                                    "WORK_STATUS" -> {
                                        if (targetStatus == "OFF") {
                                            val isoEff = DirectEntryContract.uiDateToIsoDate(effectiveDateUi)
                                            if (offDateSpec.minDateIso != null && isoEff < offDateSpec.minDateIso) {
                                                localError = "Ngày nghỉ không được sớm hơn ngày bắt đầu đi làm (${DirectEntryContract.isoDateToUiDate(offDateSpec.minDateIso)})."
                                                return@Button
                                            }
                                            if (offDateSpec.nextEpisodeFirstWorkDateIso != null && isoEff > offDateSpec.maxDateIso) {
                                                localError = "Ngày nghỉ không được vượt quá ${DirectEntryContract.isoDateToUiDate(offDateSpec.maxDateIso)} để tránh trùng đợt làm việc mới."
                                                return@Button
                                            }
                                        }
                                        DirectEntryContract.buildWorkStatusChangeProposal(
                                            status = targetStatus,
                                            effectiveDateUiOrIso = effectiveDateUi,
                                            leaveReason = leaveReason,
                                            baselineStatus = baselineStatus,
                                            baselineEffectiveDateIso = baselineDetail?.employmentEffectiveDate
                                        )
                                    }
                                    else -> JSONObject()
                                }
                                if (proposal.length() == 0) {
                                    localError = "Chưa có trường nào thay đổi so với dữ liệu gốc."
                                    return@Button
                                }
                                onSubmit(selectedTargetKind, expectedVersion, proposal, null)
                            } catch (e: Exception) {
                                localError = e.message ?: "Dữ liệu đề xuất chưa hợp lệ."
                            }
                        }
                    ) {
                        Text(if (busy) "Đang gửi…" else "Gửi đề xuất")
                    }
                }
            }
        }
    }
    if (renderInDialog) {
        Dialog(
            onDismissRequest = { if (!busy) onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            dialogBody()
        }
    } else {
        dialogBody()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkerPrivilegedEditDialog(
    worker: WorkerProfileEntity,
    baselineDetail: WorkerEntryDetail,
    catalog: DirectEntryCatalog?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (expectedEntryVersion: Int, patch: JSONObject, reason: String?) -> Unit,
    onSubmitWithRootProfile: ((expectedEntryVersion: Int, patch: JSONObject, reason: String?, workerProfilePatch: JSONObject?) -> Unit)? = null,
    renderInDialog: Boolean = true,
    canUploadDocuments: Boolean = true,
    profileSaveMessage: String? = null,
    fileStatuses: Map<String, DirectEditFileStatus> = emptyMap(),
    onPrepareLocalDocument: ((documentType: String, uri: Uri, onPrepared: (StagedDocumentRef) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onPrepareMultiImagePdfDocument: ((documentType: String, uris: List<Uri>, existingRef: StagedDocumentRef?, onPrepared: (StagedDocumentRef) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onAttachStagedDocument: ((documentType: String, stagedRef: StagedDocumentRef) -> Unit)? = null,
    onClearStagedDocument: ((documentType: String) -> Unit)? = null,
    onRetryDocument: ((documentType: String, reason: String?) -> Unit)? = null,
    transferNotification: WorkerTransferNotificationItem? = null,
    preselectOffboarding: Boolean = false
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val catalogBanks = catalog?.banks.orEmpty()
    val mergedBanks = remember(catalogBanks) {
        DirectEntryContract.mergeVietQrBankCatalog(catalogBanks)
    }
    val offDateSpec = remember(
        baselineDetail.firstWorkDate,
        baselineDetail.suggestedOffDate,
        baselineDetail.subsequentEpisodeFirstWorkDate,
        baselineDetail.subsequentEpisodeProjectName,
        worker.firstWorkDate,
        worker.suggestedOffDate,
        worker.subsequentEpisodeFirstWorkDate,
        worker.subsequentEpisodeProjectName,
        transferNotification?.targetFirstWorkDate,
        transferNotification?.targetProjectName
    ) {
        DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = baselineDetail.firstWorkDate.ifBlank { worker.firstWorkDate },
            suggestedOffDate = baselineDetail.suggestedOffDate ?: worker.suggestedOffDate,
            subsequentEpisodeFirstWorkDate = baselineDetail.subsequentEpisodeFirstWorkDate
                ?: worker.subsequentEpisodeFirstWorkDate,
            subsequentEpisodeProjectName = baselineDetail.subsequentEpisodeProjectName
                ?: worker.subsequentEpisodeProjectName,
            transferTargetFirstWorkDate = transferNotification?.targetFirstWorkDate,
            transferTargetProjectName = transferNotification?.targetProjectName
        )
    }
    var form by remember(baselineDetail.entryId, preselectOffboarding) {
        val initial = DirectEntryContract.createInitialDirectEditFormInput(baselineDetail, catalogBanks)
        mutableStateOf(
            if (preselectOffboarding && !baselineDetail.isTemporaryLoan && baselineDetail.employmentStatus != "OFF") {
                initial.copy(
                    employmentStatus = "OFF",
                    employmentEffectiveDate = DirectEntryContract.isoDateToUiDate(offDateSpec.defaultOffDateIso)
                )
            } else {
                initial
            }
        )
    }
    val selectableStatusCodes = remember(baselineDetail.employmentStatus) {
        DirectEntryContract.selectableDirectEditStatuses(baselineDetail.employmentStatus)
    }
    val fieldErrors = remember(baselineDetail, form, offDateSpec.nextEpisodeFirstWorkDateIso, offDateSpec.maxDateIso) {
        DirectEntryContract.validateDirectEditFormFields(
            baseline = baselineDetail,
            form = form,
            maxOffDateIso = if (offDateSpec.nextEpisodeFirstWorkDateIso != null) offDateSpec.maxDateIso else null
        )
    }
    var localError by remember { mutableStateOf<String?>(null) }
    var preparingDocType by remember { mutableStateOf<String?>(null) }
    var showBankSuggestions by remember { mutableStateOf(false) }

    var pendingFileTarget by remember { mutableStateOf<String?>(null) }
    var pendingMultiImageTarget by remember { mutableStateOf<String?>(null) }
    var pendingCameraCapture by remember { mutableStateOf<Pair<String, Uri>?>(null) }
    var pendingCameraPermTarget by remember { mutableStateOf<String?>(null) }

    fun handleSingleUriSelected(docType: String, uri: Uri) {
        val prepareFn = onPrepareLocalDocument ?: return
        val attachFn = onAttachStagedDocument ?: return
        preparingDocType = docType
        localError = null
        prepareFn(
            docType,
            uri,
            { staged ->
                preparingDocType = null
                attachFn(docType, staged)
            },
            { errMsg ->
                preparingDocType = null
                localError = errMsg
            }
        )
    }

    fun handleMultiImagesSelected(docType: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val multiFn = onPrepareMultiImagePdfDocument
        val attachFn = onAttachStagedDocument ?: return
        if (multiFn == null) {
            handleSingleUriSelected(docType, uris.first())
            return
        }
        val existingRef = fileStatuses[docType]?.stagedRef
        preparingDocType = docType
        localError = null
        multiFn(
            docType,
            uris,
            existingRef,
            { staged ->
                preparingDocType = null
                attachFn(docType, staged)
            },
            { errMsg ->
                preparingDocType = null
                localError = errMsg
            }
        )
    }

    val singleFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val docType = pendingFileTarget
        pendingFileTarget = null
        if (uri != null && docType != null) {
            handleSingleUriSelected(docType, uri)
        }
    }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        val docType = pendingMultiImageTarget
        pendingMultiImageTarget = null
        if (uris.isNotEmpty() && docType != null) {
            handleMultiImagesSelected(docType, uris)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capture = pendingCameraCapture
        pendingCameraCapture = null
        if (success && capture != null) {
            if (capture.first == "EMPLOYMENT_CONTRACT" && onPrepareMultiImagePdfDocument != null) {
                handleMultiImagesSelected(capture.first, listOf(capture.second))
            } else {
                handleSingleUriSelected(capture.first, capture.second)
            }
        }
    }

    fun launchCameraNow(docType: String) {
        runCatching {
            val dir = File(context.cacheDir, "worker_captures").apply { mkdirs() }
            val file = File(dir, "direct_edit_${docType.lowercase(Locale.ROOT)}_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraCapture = docType to uri
            cameraLauncher.launch(uri)
        }.onFailure {
            localError = "Không thể mở máy ảnh trên thiết bị."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val docType = pendingCameraPermTarget
        pendingCameraPermTarget = null
        if (granted && docType != null) {
            launchCameraNow(docType)
        }
    }

    fun requestCameraForDoc(docType: String) {
        focusManager.clearFocus()
        keyboardController?.hide()
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraNow(docType)
        } else {
            pendingCameraPermTarget = docType
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val dialogBody: @Composable () -> Unit = {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .let { mod ->
                    if (renderInDialog) {
                        mod.padding(horizontal = 14.dp, vertical = 20.dp)
                    } else {
                        mod
                    }
                },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "Sửa trực tiếp hồ sơ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${baselineDetail.displayName} (${baselineDetail.employeeCode}) · v${baselineDetail.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!profileSaveMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SemanticColors.SuccessLight.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SemanticColors.SuccessLight.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_profile_save_status")
                    ) {
                        Text(
                            text = profileSaveMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.SuccessLight,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                (localError ?: error)?.let { errMsg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_error_banner")
                    ) {
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (renderInDialog) 500.dp else 1600.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("direct_edit_scroll_column"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // =========================================================
                    // NHÓM 1: THÔNG TIN CÔNG VIỆC & TRẠNG THÁI
                    // =========================================================
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_section_work")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Thông tin công việc",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            baselineDetail.workerCode?.trim()?.takeIf { it.isNotEmpty() }?.let { wCode ->
                                Text(
                                    text = "Mã NLĐ (cố định): $wCode",
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.SuccessText
                                )
                            }

                            OutlinedTextField(
                                value = form.employeeCode,
                                onValueChange = {
                                    form = form.copy(employeeCode = sanitizeSingleLineInput(it, 64))
                                },
                                label = { Text("Mã đợt (hrp-XXXX-XXXXXX) *") },
                                isError = fieldErrors.containsKey("employee_code"),
                                supportingText = fieldErrors["employee_code"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_employee_code_input")
                            )

                            if (catalog != null && catalog.projects.isNotEmpty()) {
                                KeyedSelectDropdownField(
                                    label = "Dự án",
                                    selectedLabel = catalog.projects.firstOrNull { it.projectId == form.projectId }?.displayName
                                        ?: form.projectId,
                                    placeholder = "Chọn dự án",
                                    options = catalog.projects.map { DropdownOptionItem(it.projectId, it.displayName) },
                                    onSelect = { form = form.copy(projectId = it.id) },
                                    testTag = "edit_project_dropdown"
                                )
                            } else {
                                OutlinedTextField(
                                    value = form.projectId,
                                    onValueChange = {
                                        form = form.copy(projectId = sanitizeSingleLineInput(it, 128))
                                    },
                                    label = { Text("Mã dự án *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_project_id_input")
                                )
                            }

                            if (catalog != null && catalog.laborTypes.isNotEmpty()) {
                                KeyedSelectDropdownField(
                                    label = "Loại hình lao động",
                                    selectedLabel = catalog.laborTypes.firstOrNull { it.laborTypeKey == form.laborType }?.displayName
                                        ?: form.laborType,
                                    placeholder = "Chọn loại hình LĐ",
                                    options = catalog.laborTypes.map { DropdownOptionItem(it.laborTypeKey, it.displayName) },
                                    onSelect = { form = form.copy(laborType = it.id) },
                                    testTag = "edit_labor_type_dropdown"
                                )
                            } else {
                                OutlinedTextField(
                                    value = form.laborType,
                                    onValueChange = {
                                        form = form.copy(laborType = sanitizeSingleLineInput(it, 128))
                                    },
                                    label = { Text("Loại hình lao động *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_labor_type_input")
                                )
                            }

                            val editSourceMode = form.sourceMode ?: WorkerSourceMode.fromServer(
                                baselineDetail.providerType,
                                baselineDetail.collaboratorId
                            )
                            val editSourceOptions = buildList {
                                add(DropdownOptionItem(WorkerSourceMode.HRP_DIRECT.name, WorkerSourceMode.HRP_DIRECT.uiLabel))
                                add(DropdownOptionItem(WorkerSourceMode.VENDOR.name, WorkerSourceMode.VENDOR.uiLabel))
                                if (catalog == null || catalog.supportsCollaborators || editSourceMode == WorkerSourceMode.CTV) {
                                    add(DropdownOptionItem(WorkerSourceMode.CTV.name, WorkerSourceMode.CTV.uiLabel))
                                }
                            }
                            KeyedSelectDropdownField(
                                label = "Nguồn tuyển",
                                selectedLabel = editSourceMode.uiLabel,
                                placeholder = "Chọn nguồn tuyển",
                                options = editSourceOptions,
                                onSelect = { opt ->
                                    val newMode = WorkerSourceMode.valueOf(opt.id)
                                    val keepRecruiter =
                                        (editSourceMode == WorkerSourceMode.HRP_DIRECT || editSourceMode == WorkerSourceMode.CTV) &&
                                            (newMode == WorkerSourceMode.HRP_DIRECT || newMode == WorkerSourceMode.CTV) &&
                                            catalog?.recruiters?.any {
                                                it.recruiterId == form.recruiterId && it.providerType == "hrp"
                                            } != false
                                    val nextRecruiterId = if (keepRecruiter) {
                                        form.recruiterId
                                    } else {
                                        ""
                                    }
                                    val (nextCollabId, nextCollabName) = if (newMode == WorkerSourceMode.CTV) {
                                        form.collaboratorId to form.collaboratorDisplayName
                                    } else {
                                        null to null
                                    }
                                    form = form.copy(
                                        sourceMode = newMode,
                                        recruiterId = nextRecruiterId,
                                        collaboratorId = nextCollabId,
                                        collaboratorDisplayName = nextCollabName
                                    )
                                },
                                testTag = "direct_edit_source_dropdown"
                            )

                            if (catalog != null && catalog.recruiters.isNotEmpty()) {
                                val matchingRecruiters = catalog.recruiters.filter {
                                    it.providerType == editSourceMode.wireProviderType
                                }
                                val selectedRecruiter = matchingRecruiters.firstOrNull { it.recruiterId == form.recruiterId }
                                    ?: catalog.recruiters.firstOrNull {
                                        it.recruiterId == form.recruiterId && it.providerType == editSourceMode.wireProviderType
                                    }
                                SearchableSelectDropdownField(
                                    label = if (editSourceMode == WorkerSourceMode.VENDOR) "Vendor tuyển" else "NVTD HRP",
                                    selectedLabel = selectedRecruiter?.label ?: selectedRecruiter?.displayName ?: form.recruiterId,
                                    placeholder = "Chọn người tuyển",
                                    options = matchingRecruiters.map { rec ->
                                        DropdownOptionItem(
                                            id = rec.recruiterId,
                                            label = rec.label.ifBlank { rec.displayName },
                                            subtitle = listOfNotNull(
                                                rec.personnelCode.takeIf { it.isNotBlank() },
                                                rec.teamDisplayName?.takeIf { it.isNotBlank() }
                                            ).joinToString(" · "),
                                            searchKeywords = "${rec.displayName} ${rec.personnelCode} ${rec.providerType}"
                                        )
                                    },
                                    onSelect = { form = form.copy(recruiterId = it.id) },
                                    testTag = "direct_edit_recruiter_dropdown"
                                )
                                fieldErrors["recruiter_id"]?.let { errMsg ->
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = form.recruiterId,
                                    onValueChange = {
                                        form = form.copy(recruiterId = sanitizeSingleLineInput(it, 64))
                                    },
                                    label = { Text("Mã người tuyển (UUID) *") },
                                    isError = fieldErrors.containsKey("recruiter_id"),
                                    supportingText = fieldErrors["recruiter_id"]?.let { msg ->
                                        { Text(msg) }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_recruiter_id_input")
                                )
                            }

                            if (editSourceMode == WorkerSourceMode.CTV) {
                                val activeCollabs = catalog?.collaborators?.filter { it.active }.orEmpty()
                                val selectedCollabLabel = DirectEntryContract.formatCollaboratorLabelForEdit(
                                    collaboratorId = form.collaboratorId,
                                    collaboratorDisplayName = form.collaboratorDisplayName ?: baselineDetail.collaboratorDisplayName,
                                    catalog = catalog
                                )
                                SearchableSelectDropdownField(
                                    label = "Cộng tác viên (CTV) *",
                                    selectedLabel = selectedCollabLabel,
                                    placeholder = when {
                                        catalog != null && !catalog.supportsCollaborators ->
                                            "Máy chủ chưa hỗ trợ danh mục CTV"
                                        activeCollabs.isEmpty() ->
                                            "Chưa có CTV đang hoạt động"
                                        else ->
                                            "Chọn Cộng tác viên"
                                    },
                                    options = activeCollabs.map { col ->
                                        DropdownOptionItem(
                                            id = col.collaboratorId,
                                            label = col.displayName,
                                            searchKeywords = "${col.displayName} ${col.collaboratorId}"
                                        )
                                    },
                                    enabled = activeCollabs.isNotEmpty(),
                                    onSelect = {
                                        form = form.copy(
                                            collaboratorId = it.id,
                                            collaboratorDisplayName = it.label
                                        )
                                    },
                                    testTag = "direct_edit_collaborator_dropdown"
                                )
                                fieldErrors["collaborator_id"]?.let { errMsg ->
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = form.firstWorkDate,
                                onValueChange = {
                                    form = form.copy(firstWorkDate = sanitizeSingleLineInput(it, 10))
                                },
                                label = { Text("Ngày bắt đầu (DD/MM/YYYY)") },
                                isError = fieldErrors.containsKey("first_work_date"),
                                supportingText = fieldErrors["first_work_date"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_first_work_date_input")
                            )

                            Text("Trạng thái làm việc", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WORK_STATUS_FILTER_OPTIONS
                                    .filter { (code, _) -> code in selectableStatusCodes }
                                    .forEach { (code, label) ->
                                        val chipLabel = if (baselineDetail.isTemporaryLoan && code == "OFF") {
                                            "Kết thúc tăng cường"
                                        } else {
                                            label
                                        }
                                        HrpTonalChip(
                                            label = chipLabel,
                                            selected = form.employmentStatus == code,
                                            showSelectedCheck = true,
                                            onClick = {
                                                if (code != form.employmentStatus) {
                                                    val baselineEffUi = DirectEntryContract.isoDateToUiDate(
                                                        baselineDetail.employmentEffectiveDate
                                                    )
                                                    val nextEffUi = when {
                                                        code == "OFF" && code != baselineDetail.employmentStatus ->
                                                            DirectEntryContract.isoDateToUiDate(offDateSpec.defaultOffDateIso)
                                                        code != baselineDetail.employmentStatus &&
                                                            form.employmentEffectiveDate == baselineEffUi &&
                                                            DirectEntryContract.todayIsoInHcm() >= baselineDetail.employmentEffectiveDate ->
                                                            DirectEntryContract.todayUiInHcm()
                                                        else -> form.employmentEffectiveDate
                                                    }
                                                    form = form.copy(
                                                        employmentStatus = code,
                                                        employmentEffectiveDate = nextEffUi
                                                    )
                                                }
                                            },
                                            testTag = "direct_edit_status_chip_$code"
                                        )
                                    }
                            }
                            if (baselineDetail.isTemporaryLoan && form.employmentStatus == "OFF") {
                                Text(
                                    text = "Kết thúc tăng cường sẽ chỉ đóng đợt tăng cường này và giữ nguyên hồ sơ tại dự án chính.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.InfoText
                                )
                            }
                            if (baselineDetail.employmentStatus == "OFF") {
                                Text(
                                    text = "Hồ sơ đã nghỉ việc, không thể chuyển trạng thái sang Đang làm hoặc Đang chờ việc.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = form.employmentEffectiveDate,
                                onValueChange = {
                                    form = form.copy(employmentEffectiveDate = sanitizeSingleLineInput(it, 10))
                                },
                                label = { Text("Ngày hiệu lực trạng thái (DD/MM/YYYY)") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            showConstrainedIsoDatePickerDialog(
                                                context = context,
                                                currentUiOrIso = form.employmentEffectiveDate,
                                                fallbackIso = if (form.employmentStatus == "OFF") {
                                                    offDateSpec.defaultOffDateIso
                                                } else {
                                                    DirectEntryContract.todayIsoInHcm()
                                                },
                                                minDateIso = if (form.employmentStatus == "OFF") offDateSpec.minDateIso else null,
                                                maxDateIso = if (form.employmentStatus == "OFF") {
                                                    offDateSpec.maxDateIso
                                                } else {
                                                    DirectEntryContract.todayIsoInHcm()
                                                },
                                                onPickedIso = { pickedIso ->
                                                    form = form.copy(
                                                        employmentEffectiveDate = DirectEntryContract.isoDateToUiDate(pickedIso)
                                                    )
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("direct_edit_status_effective_date_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = "Chọn ngày hiệu lực trạng thái"
                                        )
                                    }
                                },
                                isError = fieldErrors.containsKey("employment_effective_date"),
                                supportingText = fieldErrors["employment_effective_date"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_status_effective_date_input")
                            )
                            if (form.employmentStatus == "OFF" && offDateSpec.helperBannerVi != null) {
                                SmartOffDateHelperBanner(text = offDateSpec.helperBannerVi)
                            }
                            if (form.employmentStatus == "OFF") {
                                OutlinedTextField(
                                    value = form.employmentLeaveReason,
                                    onValueChange = {
                                        form = form.copy(employmentLeaveReason = sanitizeMultiLineInput(it, 4000))
                                    },
                                    label = {
                                        Text(if (baselineDetail.isTemporaryLoan) "Lý do kết thúc tăng cường *" else "Lý do nghỉ *")
                                    },
                                    isError = fieldErrors.containsKey("employment_leave_reason"),
                                    supportingText = fieldErrors["employment_leave_reason"]?.let { msg ->
                                        { Text(msg) }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_leave_reason_input")
                                )
                            }
                        }
                    }

                    // =========================================================
                    // NHÓM 2: THÔNG TIN CÁ NHÂN
                    // =========================================================
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_section_personal")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Thông tin cá nhân",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            OutlinedTextField(
                                value = form.displayName,
                                onValueChange = {
                                    form = form.copy(displayName = sanitizeSingleLineInput(it, 256))
                                },
                                label = { Text("Họ và tên *") },
                                isError = fieldErrors.containsKey("display_name"),
                                supportingText = fieldErrors["display_name"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_display_name_input")
                            )

                            Text("Giới tính", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "" to "Chưa khai báo",
                                    "MALE" to "Nam",
                                    "FEMALE" to "Nữ",
                                    "OTHER" to "Khác"
                                ).forEach { (gCode, gLabel) ->
                                    val tagSuffix = if (gCode.isEmpty()) "EMPTY" else gCode
                                    HrpTonalChip(
                                        label = gLabel,
                                        selected = form.gender == gCode,
                                        showSelectedCheck = true,
                                        onClick = { form = form.copy(gender = gCode) },
                                        testTag = "direct_edit_gender_chip_$tagSuffix"
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = form.dateOfBirth,
                                    onValueChange = {
                                        form = form.copy(dateOfBirth = sanitizeSingleLineInput(it, 10))
                                    },
                                    label = { Text("Ngày sinh") },
                                    placeholder = { Text("DD/MM/YYYY") },
                                    isError = fieldErrors.containsKey("date_of_birth"),
                                    supportingText = fieldErrors["date_of_birth"]?.let { msg ->
                                        { Text(msg) }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("direct_edit_dob_input")
                                )
                                val editPhoneMasked = form.phoneMasked || baselineDetail.isPhoneMasked
                                val editMaskedDisplay = form.maskedPhoneDisplay ?: baselineDetail.phone?.takeIf { editPhoneMasked }
                                OutlinedTextField(
                                    value = form.phone,
                                    onValueChange = {
                                        form = form.copy(phone = sanitizePhoneInput(it))
                                    },
                                    label = { Text("Số điện thoại") },
                                    placeholder = if (editPhoneMasked) {
                                        { Text("Đã ẩn (${editMaskedDisplay ?: "***"}) — nhập số mới nếu cần đổi") }
                                    } else {
                                        null
                                    },
                                    isError = fieldErrors.containsKey("phone"),
                                    supportingText = when {
                                        fieldErrors["phone"] != null -> ({ Text(fieldErrors["phone"]!!) })
                                        editPhoneMasked -> ({ Text("Để trống để giữ nguyên số điện thoại hiện tại.") })
                                        else -> null
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("direct_edit_phone_input")
                                )
                            }

                            OutlinedTextField(
                                value = form.nationalId,
                                onValueChange = {
                                    form = form.copy(nationalId = it.filter { ch -> ch.isDigit() }.take(12))
                                },
                                label = { Text("Số CCCD (9 hoặc 12 chữ số)") },
                                isError = fieldErrors.containsKey("national_id"),
                                supportingText = fieldErrors["national_id"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_national_id_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = form.nationalIdIssuedAt,
                                    onValueChange = {
                                        form = form.copy(nationalIdIssuedAt = sanitizeSingleLineInput(it, 10))
                                    },
                                    label = { Text("Ngày cấp CCCD") },
                                    placeholder = { Text("DD/MM/YYYY") },
                                    isError = fieldErrors.containsKey("national_id_issued_at"),
                                    supportingText = fieldErrors["national_id_issued_at"]?.let { msg ->
                                        { Text(msg) }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("direct_edit_national_id_issued_at_input")
                                )
                                OutlinedTextField(
                                    value = form.nationalIdIssuedPlace,
                                    onValueChange = {
                                        form = form.copy(nationalIdIssuedPlace = sanitizeSingleLineInput(it, 256))
                                    },
                                    label = { Text("Nơi cấp CCCD") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("direct_edit_national_id_issued_place_input")
                                )
                            }

                            OutlinedTextField(
                                value = form.address,
                                onValueChange = {
                                    form = form.copy(address = sanitizeSingleLineInput(it, 1024))
                                },
                                label = { Text("Địa chỉ") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_address_input")
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpMutedTile(cornerRadius = 10.dp)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = !form.isBorrowedId
                                            form = if (next) {
                                                form.copy(isBorrowedId = true)
                                            } else {
                                                form.copy(
                                                    isBorrowedId = false,
                                                    borrowedHolderFullName = "",
                                                    borrowedHolderCccd = ""
                                                )
                                            }
                                        }
                                        .testTag("direct_edit_is_borrowed_id"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = form.isBorrowedId,
                                        onCheckedChange = { checked ->
                                            form = if (checked) {
                                                form.copy(isBorrowedId = true)
                                            } else {
                                                form.copy(
                                                    isBorrowedId = false,
                                                    borrowedHolderFullName = "",
                                                    borrowedHolderCccd = ""
                                                )
                                            }
                                        }
                                    )
                                    Text(
                                        text = "Mượn CCCD cho đợt làm việc này",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SemanticColors.TextPrimary
                                    )
                                }
                                if (form.isBorrowedId) {
                                    val borrowedMaskedHint = baselineDetail.borrowedHolderCccdMasked?.trim()?.ifEmpty { null }
                                    val borrowedHidden = baselineDetail.isBorrowedId && baselineDetail.borrowedHolderCccd.isNullOrBlank()
                                    OutlinedTextField(
                                        value = form.borrowedHolderFullName,
                                        onValueChange = {
                                            form = form.copy(borrowedHolderFullName = sanitizeSingleLineInput(it, 256))
                                        },
                                        label = { Text("Họ tên người cho mượn CCCD *") },
                                        isError = fieldErrors.containsKey("borrowed_holder_full_name"),
                                        supportingText = fieldErrors["borrowed_holder_full_name"]?.let { msg -> { Text(msg) } },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("direct_edit_borrowed_holder_name")
                                    )
                                    OutlinedTextField(
                                        value = form.borrowedHolderCccd,
                                        onValueChange = {
                                            form = form.copy(borrowedHolderCccd = it.filter { ch -> ch.isDigit() }.take(12))
                                        },
                                        label = { Text("Số CCCD 12 số người cho mượn *") },
                                        placeholder = if (borrowedHidden && borrowedMaskedHint != null) {
                                            { Text("Đã ẩn ($borrowedMaskedHint) — nhập 12 số mới nếu cần sửa") }
                                        } else {
                                            { Text("Nhập đúng 12 chữ số CCCD") }
                                        },
                                        isError = fieldErrors.containsKey("borrowed_holder_cccd"),
                                        supportingText = fieldErrors["borrowed_holder_cccd"]?.let { msg -> { Text(msg) } },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("direct_edit_borrowed_holder_cccd")
                                    )
                                }
                            }

                            if (baselineDetail.workerId != null || baselineDetail.employmentStatus == "OFF") {
                                val rootChanged = form.nationalId.trim() != baselineDetail.nationalId.orEmpty().trim() ||
                                    form.displayName.trim() != baselineDetail.displayName.trim()
                                val offStatusChanged = baselineDetail.employmentStatus.equals("OFF", ignoreCase = true) && (
                                    form.employmentStatus.trim() != baselineDetail.employmentStatus.trim() ||
                                        DirectEntryContract.toDirectEditDateInputValue(form.employmentEffectiveDate) != baselineDetail.employmentEffectiveDate.trim() ||
                                        (form.employmentStatus.trim() == "OFF" && form.employmentLeaveReason.trim() != baselineDetail.employmentLeaveReason.orEmpty().trim())
                                    )
                                val reasonRequired = rootChanged || offStatusChanged || fieldErrors.containsKey("reason")
                                OutlinedTextField(
                                    value = form.reason,
                                    onValueChange = {
                                        form = form.copy(reason = sanitizeMultiLineInput(it, 4000))
                                    },
                                    label = {
                                        Text(
                                            if (reasonRequired) "Lý do chỉnh sửa *" else "Lý do chỉnh sửa (nếu có)"
                                        )
                                    },
                                    placeholder = { Text("Bắt buộc khi đổi CCCD/định danh gốc hoặc chỉnh sửa trạng thái nghỉ việc") },
                                    isError = fieldErrors.containsKey("reason"),
                                    supportingText = fieldErrors["reason"]?.let { msg -> { Text(msg) } },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_reason_input")
                                )
                            }
                        }
                    }

                    // =========================================================
                    // NHÓM 3: THÔNG TIN TÀI KHOẢN NGÂN HÀNG
                    // =========================================================
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_section_payment")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Thông tin tài khoản ngân hàng",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            OutlinedTextField(
                                value = form.accountNumber,
                                onValueChange = {
                                    form = form.copy(accountNumber = DirectEntryContract.sanitizePaymentAccountNumberInput(it))
                                },
                                label = { Text("Số tài khoản (chữ không dấu / số)") },
                                isError = fieldErrors.containsKey("account_number"),
                                supportingText = fieldErrors["account_number"]?.let { msg ->
                                    { Text(msg) }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_account_number_input")
                            )

                            val matchedBankOption = remember(mergedBanks, form.bankId, form.bankQueryText) {
                                if (form.bankId.isNotBlank()) {
                                    DirectEntryContract.resolveBankCatalogOption(mergedBanks, form.bankId)
                                } else if (form.bankQueryText.isNotBlank()) {
                                    DirectEntryContract.resolveBankCatalogOption(mergedBanks, form.bankQueryText)
                                } else {
                                    null
                                }
                            }
                            OutlinedTextField(
                                value = form.bankQueryText,
                                onValueChange = { rawText ->
                                    val clean = sanitizeSingleLineInput(rawText, 256)
                                    val matched = DirectEntryContract.resolveBankCatalogOption(mergedBanks, clean)
                                    form = form.copy(
                                        bankQueryText = clean,
                                        bankId = matched?.bankId.orEmpty()
                                    )
                                    showBankSuggestions = clean.isNotEmpty()
                                },
                                label = { Text("Ngân hàng (chọn hoặc nhập tên tham chiếu)") },
                                placeholder = { Text("Tìm VietQR / chọn ngân hàng hoặc nhập tên") },
                                isError = fieldErrors.containsKey("bank_query_text"),
                                supportingText = {
                                    val err = fieldErrors["bank_query_text"]
                                    if (err != null) {
                                        Text(err)
                                    } else if (matchedBankOption != null) {
                                        Text(
                                            text = "Đã khớp ngân hàng chuẩn: ${matchedBankOption.label}",
                                            color = SemanticColors.SuccessLight
                                        )
                                    } else if (form.bankQueryText.isNotBlank()) {
                                        Text("Đang dùng tên ngân hàng tham chiếu tự nhập (bấm gợi ý bên dưới để chọn ngân hàng VietQR chuẩn nếu có).")
                                    }
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showBankSuggestions = !showBankSuggestions },
                                        modifier = Modifier.testTag("direct_edit_bank_suggestions_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (showBankSuggestions) Icons.Default.ExpandLess else Icons.Default.ArrowDropDown,
                                            contentDescription = "Danh sách ngân hàng"
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_bank_query_input")
                            )

                            if (showBankSuggestions) {
                                val normalizedQuery = normalizeVietnameseForSearch(form.bankQueryText)
                                val matchingBanks = remember(mergedBanks, normalizedQuery) {
                                    if (normalizedQuery.isEmpty()) {
                                        mergedBanks.take(20)
                                    } else {
                                        mergedBanks.filter { b ->
                                            val hay = normalizeVietnameseForSearch(
                                                "${b.shortName} ${b.bankCode} ${b.displayName} ${b.bankId}"
                                            )
                                            hay.contains(normalizedQuery)
                                        }.take(20)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_edit_bank_suggestions_list")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        matchingBanks.forEach { bankOpt ->
                                            val refLabel = bankOpt.label
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (form.bankId == bankOpt.bankId) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                } else {
                                                    Color.Transparent
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        form = form.copy(
                                                            bankId = bankOpt.bankId,
                                                            bankQueryText = refLabel
                                                        )
                                                        showBankSuggestions = false
                                                    }
                                                    .testTag("direct_edit_bank_option_${bankOpt.bankId}")
                                            ) {
                                                Text(
                                                    text = refLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = form.accountHolderName,
                                onValueChange = {
                                    form = form.copy(accountHolderName = sanitizeSingleLineInput(it, 256))
                                },
                                label = { Text("Tên chủ tài khoản") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_edit_account_holder_name_input")
                            )
                        }
                    }

                    // =========================================================
                    // NHÓM 4: TÀI LIỆU HỒ SƠ
                    // =========================================================
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_edit_section_documents")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tài liệu hồ sơ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tệp chỉ tải lên sau khi thông tin hồ sơ đã lưu thành công (tối đa 10 MB/tệp; ảnh chân dung & mã QR: JPEG/PNG; CCCD & HĐLĐ: JPEG/PNG/PDF).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!canUploadDocuments) {
                                Text(
                                    text = "Tài khoản hiện tại không có quyền tải tài liệu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("direct_edit_doc_upload_denied_notice")
                                )
                            } else {
                                DirectEntryContract.DIRECT_EDIT_DOCUMENT_TYPES.forEach { spec ->
                                    val status = fileStatuses[spec.type]
                                    val serverVer = baselineDetail.fileVersions[spec.type]
                                    val isPreparingThis = preparingDocType == spec.type
                                    val statusText = when {
                                        isPreparingThis -> "${spec.label}: Đang chuẩn bị tệp đính kèm..."
                                        status != null && status.message.isNotBlank() -> status.message
                                        serverVer != null -> "Đang lưu trên hệ thống (v$serverVer). Chọn tệp mới nếu muốn thay thế."
                                        else -> "Chưa có tệp trên hệ thống."
                                    }
                                    val statusColor = when (status?.state) {
                                        DirectEditFileState.SAVED -> SemanticColors.SuccessLight
                                        DirectEditFileState.ERROR -> MaterialTheme.colorScheme.error
                                        DirectEditFileState.UPLOADING, DirectEditFileState.SELECTED -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            when (status?.state) {
                                                DirectEditFileState.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                                DirectEditFileState.SAVED -> SemanticColors.SuccessLight.copy(alpha = 0.55f)
                                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("direct_edit_doc_card_${spec.type}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = spec.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = statusColor,
                                                modifier = Modifier.testTag("direct_edit_doc_status_${spec.type}")
                                            )

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { requestCameraForDoc(spec.type) },
                                                    enabled = !busy && !isPreparingThis,
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("direct_edit_doc_camera_${spec.type}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CameraAlt,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Chụp ảnh", style = MaterialTheme.typography.labelSmall)
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        keyboardController?.hide()
                                                        pendingFileTarget = spec.type
                                                        singleFilePickerLauncher.launch("image/*")
                                                    },
                                                    enabled = !busy && !isPreparingThis,
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("direct_edit_doc_pick_image_${spec.type}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PhotoLibrary,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Chọn ảnh", style = MaterialTheme.typography.labelSmall)
                                                }

                                                if (!DirectEntryContract.isImageOnlyDocumentType(spec.type)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            keyboardController?.hide()
                                                            pendingFileTarget = spec.type
                                                            singleFilePickerLauncher.launch("application/pdf")
                                                        },
                                                        enabled = !busy && !isPreparingThis,
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .height(34.dp)
                                                            .testTag("direct_edit_doc_pick_pdf_${spec.type}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.FileUpload,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Chọn PDF", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }

                                                if (spec.type == "EMPLOYMENT_CONTRACT" && onPrepareMultiImagePdfDocument != null) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            keyboardController?.hide()
                                                            pendingMultiImageTarget = spec.type
                                                            multiImagePickerLauncher.launch("image/*")
                                                        },
                                                        enabled = !busy && !isPreparingThis,
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .height(34.dp)
                                                            .testTag("direct_edit_doc_pick_multi_${spec.type}")
                                                    ) {
                                                        Text("Ghép ảnh PDF", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }

                                                if (status?.stagedRef != null && !busy && status.state != DirectEditFileState.UPLOADING) {
                                                    TextButton(
                                                        onClick = { onClearStagedDocument?.invoke(spec.type) },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .height(34.dp)
                                                            .testTag("direct_edit_doc_clear_${spec.type}")
                                                    ) {
                                                        Text(
                                                            text = "Bỏ chọn",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }

                                                if (status?.state == DirectEditFileState.ERROR && !busy && onRetryDocument != null) {
                                                    Button(
                                                        onClick = {
                                                            localError = null
                                                            onRetryDocument(spec.type, null)
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier
                                                            .height(34.dp)
                                                            .testTag("direct_edit_doc_retry_${spec.type}")
                                                    ) {
                                                        Text("Thử lại tệp này", style = MaterialTheme.typography.labelSmall)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !busy,
                        modifier = Modifier.testTag("direct_edit_cancel_button")
                    ) {
                        Text("Hủy")
                    }
                    Button(
                        enabled = !busy && preparingDocType == null,
                        modifier = Modifier.testTag("direct_edit_save_button"),
                        onClick = {
                            localError = null
                            if (fieldErrors.isNotEmpty()) {
                                localError = "Vui lòng kiểm tra và sửa các trường đang báo đỏ:\n" +
                                    fieldErrors.values.joinToString("\n") { "• $it" }
                                return@Button
                            }
                            try {
                                val patch = DirectEntryContract.buildDirectEditPatch(
                                    baseline = baselineDetail,
                                    form = form,
                                    catalogBanks = catalogBanks
                                )
                                val rootProfilePatch = if (baselineDetail.workerId != null && onSubmitWithRootProfile != null) {
                                    DirectEntryContract.buildPrivilegedWorkerProfilePatch(
                                        baseline = baselineDetail,
                                        form = form
                                    )
                                } else {
                                    null
                                }
                                val hasPendingFiles = canUploadDocuments &&
                                    DirectEntryContract.DIRECT_EDIT_DOCUMENT_TYPES.any { spec ->
                                        val st = fileStatuses[spec.type]
                                        st != null && st.stagedRef != null &&
                                            (st.state == DirectEditFileState.SELECTED || st.state == DirectEditFileState.ERROR)
                                    }
                                if (patch.length() == 0 && (rootProfilePatch == null || rootProfilePatch.length() == 0) && !hasPendingFiles) {
                                    localError = "Chưa có trường nào thay đổi so với dữ liệu gốc."
                                    return@Button
                                }
                                val cleanReason = form.reason.trim().ifEmpty { null }
                                if (rootProfilePatch != null && rootProfilePatch.length() > 0 && cleanReason == null) {
                                    localError = "Bắt buộc nhập Lý do chỉnh sửa khi thay đổi CCCD hoặc thông tin định danh gốc."
                                    return@Button
                                }
                                if (DirectEntryContract.requiresPrivilegedEditReasonForStatusPatch(
                                        baselineStatus = baselineDetail.employmentStatus,
                                        baselineEffectiveDate = baselineDetail.employmentEffectiveDate,
                                        patch = patch,
                                        baselineLeaveReason = baselineDetail.employmentLeaveReason
                                    ) && cleanReason == null
                                ) {
                                    localError = "Vui lòng nhập lý do khi khôi phục hoặc chỉnh sửa trạng thái nghỉ việc."
                                    return@Button
                                }
                                if (onSubmitWithRootProfile != null) {
                                    onSubmitWithRootProfile(baselineDetail.version, patch, cleanReason, rootProfilePatch)
                                } else {
                                    onSubmit(baselineDetail.version, patch, cleanReason)
                                }
                            } catch (e: Exception) {
                                localError = e.message ?: "Dữ liệu chỉnh sửa chưa hợp lệ."
                            }
                        }
                    ) {
                        Text(if (busy) "Đang lưu…" else "Lưu thay đổi")
                    }
                }
            }
        }
    }
    if (renderInDialog) {
        Dialog(
            onDismissRequest = { if (!busy) onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            dialogBody()
        }
    } else {
        dialogBody()
    }
}

@Composable
internal fun WorkerTransferNotificationsDialog(
    items: List<WorkerTransferNotificationItem>,
    unreadCount: Int,
    onDismiss: () -> Unit,
    onMarkAllRead: () -> Unit,
    onClickItem: (WorkerTransferNotificationItem) -> Unit,
    onApproveTemporaryLoan: ((WorkerTransferNotificationItem) -> Unit)? = null,
    onRejectTemporaryLoan: ((WorkerTransferNotificationItem) -> Unit)? = null,
    loanDecisionBusy: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SemanticColors.SurfaceLight,
        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Điều chuyển & Tăng cường",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (unreadCount > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("transfer_notif_mark_all_read_button")
                    ) {
                        Text("Đọc hết", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = "Không có thông báo chuyển dự án nào cần xử lý.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                } else {
                    items.forEach { notif ->
                        val isUnread = notif.readAt == null
                        val timeUi = DirectEntryContract.formatIsoTimestampHcmUi(notif.createdAt)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (notif.isTemporaryLoan) SemanticColors.InfoBg
                                    else if (isUnread) SemanticColors.WarningBg
                                    else SemanticColors.SurfaceSubtle
                                )
                                .clickable { onClickItem(notif) }
                                .padding(10.dp)
                                .testTag("transfer_notif_item_${notif.notificationId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                                    HrpStatusBadge(
                                        text = if (notif.isTemporaryLoan) "Tăng cường" else "Điều chuyển",
                                        containerColor = if (notif.isTemporaryLoan) MaterialTheme.colorScheme.primaryContainer else SemanticColors.WarningBg,
                                        contentColor = if (notif.isTemporaryLoan) MaterialTheme.colorScheme.primary else SemanticColors.WarningText
                                    )
                                    Text(
                                        text = notif.workerDisplayName.ifBlank { "NLĐ chuyển dự án" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isUnread) {
                                    HrpStatusBadge(
                                        text = "Mới",
                                        containerColor = SemanticColors.ErrorBg,
                                        contentColor = SemanticColors.ErrorText
                                    )
                                }
                            }
                            if (!notif.sourceProjectName.isNullOrBlank()) {
                                val targetSuffix = notif.targetProjectName?.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty()
                                Text(
                                    text = (if (notif.isTemporaryLoan) "Dự án chính: " else "Dự án nguồn: ") +
                                        notif.sourceProjectName + targetSuffix,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary
                                )
                            }
                            Text(
                                text = notif.actionSummary.ifBlank {
                                    if (notif.isTemporaryLoan) {
                                        "Đề nghị tăng cường tạm thời — vui lòng xác nhận đồng ý hoặc từ chối."
                                    } else {
                                        "Nhân sự đã được gắn sang dự án mới — cần chốt nghỉ ở dự án nguồn."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            if (notif.isTemporaryLoan && !notif.targetEntryId.isNullOrBlank() && notif.resolvedAt == null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Button(
                                        enabled = !loanDecisionBusy,
                                        onClick = { onApproveTemporaryLoan?.invoke(notif) ?: onClickItem(notif) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Text("Đồng ý tăng cường", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        enabled = !loanDecisionBusy,
                                        onClick = { onRejectTemporaryLoan?.invoke(notif) ?: onClickItem(notif) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Text("Từ chối tăng cường", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (timeUi.isNotBlank()) {
                                Text(
                                    text = timeUi,
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = SemanticColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Đóng")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CrmQldaHandoffsBottomSheet(
    handoffs: CrmPendingHandoffsResponse?,
    loading: Boolean,
    busy: Boolean,
    onRefresh: () -> Unit,
    onAcceptHandoff: (CrmPendingHandoffItem) -> Unit,
    onRejectHandoff: (String, String) -> Unit,
    onRespondQldaDispute: (String, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rejectTarget by remember { mutableStateOf<CrmPendingHandoffItem?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var declineTarget by remember { mutableStateOf<CrmQldaPendingDisputeItem?>(null) }
    var declineNote by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .testTag("crm_qlda_handoffs_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bàn giao nhận việc CRM & Khiếu nại QLDA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh, enabled = !loading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Tải lại")
                }
            }
            if (loading && handoffs == null) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else {
                val items = handoffs?.items.orEmpty()
                val disputes = handoffs?.qldaDisputes.orEmpty()
                if (items.isEmpty() && disputes.isEmpty()) {
                    Text(
                        text = "Hiện không có ứng viên chờ tiếp nhận hoặc khiếu nại ghi công cần QLDA xử lý.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                if (items.isNotEmpty()) {
                    Text(
                        text = "Chờ tiếp nhận vào dự án (${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    items.forEach { h ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                                .padding(10.dp)
                                .testTag("qlda_handoff_item_${h.conversionId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append(h.fullName)
                                    h.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = listOfNotNull(
                                    "Dự án: ${h.targetProjectName ?: h.targetProjectId}",
                                    "NVTV: ${h.advisorDisplayName}",
                                    h.nationalIdMasked?.let { "CCCD: $it" }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticColors.TextSecondary
                            )
                            h.handoffNote?.takeIf { it.isNotBlank() }?.let {
                                Text("Ghi chú: $it", style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !busy,
                                    onClick = { onAcceptHandoff(h) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("qlda_handoff_accept_${h.conversionId}")
                                ) {
                                    Text("Tiếp nhận", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                HrpSoftTonalButton(
                                    label = "Từ chối",
                                    enabled = !busy,
                                    onClick = {
                                        rejectTarget = h
                                        rejectReason = ""
                                    },
                                    containerColor = SemanticColors.ErrorBg,
                                    contentColor = SemanticColors.ErrorText,
                                    minHeight = 38.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    testTag = "qlda_handoff_reject_${h.conversionId}"
                                )
                            }
                        }
                    }
                }
                if (disputes.isNotEmpty()) {
                    HorizontalDivider(color = SemanticColors.SurfaceBorder)
                    Text(
                        text = "Khiếu nại ghi công chờ QLDA phản hồi (${disputes.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.WarningText
                    )
                    disputes.forEach { d ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp, containerColor = SemanticColors.WarningBg)
                                .padding(10.dp)
                                .testTag("qlda_dispute_item_${d.disputeId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append("${d.fullName} (${d.employeeCode})")
                                        d.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                HrpStatusBadge(
                                    text = CrmContract.qldaDisputeStatusLabelVi(d.qldaResponseStatus),
                                    containerColor = SemanticColors.SurfaceLight,
                                    contentColor = SemanticColors.TextPrimary
                                )
                            }
                            Text(
                                text = "NVTV khiếu nại: ${d.claimantDisplayName} · Dự án: ${d.projectName ?: d.projectId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticColors.TextSecondary
                            )
                            Text(d.reason, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !busy,
                                    onClick = { onRespondQldaDispute(d.disputeId, "HANDLED", null) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("qlda_dispute_handled_${d.disputeId}")
                                ) {
                                    Text("Đã xử lý", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                HrpSoftTonalButton(
                                    label = "Từ chối",
                                    enabled = !busy,
                                    onClick = {
                                        declineTarget = d
                                        declineNote = ""
                                    },
                                    containerColor = SemanticColors.ErrorBg,
                                    contentColor = SemanticColors.ErrorText,
                                    minHeight = 38.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    testTag = "qlda_dispute_declined_${d.disputeId}"
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Từ chối bàn giao nhận việc", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it.take(500) },
                    label = { Text("Lý do từ chối (3–500 ký tự) *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy && rejectReason.trim().length in 3..500,
                    onClick = {
                        val r = rejectReason.trim()
                        rejectTarget = null
                        onRejectHandoff(target.conversionId, r)
                    }
                ) { Text("Xác nhận từ chối") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Hủy") }
            }
        )
    }

    declineTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { declineTarget = null },
            title = { Text("Từ chối khiếu nại ghi công", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = declineNote,
                    onValueChange = { declineNote = it.take(1000) },
                    label = { Text("Lý do từ chối (3–1000 ký tự) *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy && declineNote.trim().length in 3..1000,
                    onClick = {
                        val n = declineNote.trim()
                        declineTarget = null
                        onRespondQldaDispute(target.disputeId, "DECLINED", n)
                    }
                ) { Text("Gửi từ chối") }
            },
            dismissButton = {
                TextButton(onClick = { declineTarget = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
internal fun StandaloneWorkerProfileDetailDialog(
    profile: WorkerProfileSummary,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SemanticColors.SurfaceLight,
        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
        modifier = Modifier.testTag("standalone_worker_profile_detail_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = profile.displayName.ifBlank { profile.workerCode },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HrpStatusBadge(
                    text = "Mã NLĐ: ${profile.workerCode}",
                    containerColor = SemanticColors.SuccessBg,
                    contentColor = SemanticColors.SuccessText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailItemRow("Giới tính", DirectEntryContract.genderUiLabel(profile.gender))
                DetailItemRow(
                    "Ngày sinh",
                    profile.dateOfBirth?.let { DirectEntryContract.isoDateToUiDate(it) } ?: "—",
                    tabular = true
                )
                val phoneDisp = profile.phone?.trim()?.ifEmpty { null }?.let {
                    if (profile.isPhoneMasked) "$it (đã ẩn một phần)" else it
                } ?: "—"
                DetailItemRow("Số điện thoại", phoneDisp, tabular = true)
                DetailItemRow("Số CCCD", profile.nationalId ?: profile.nationalIdMasked ?: "—", tabular = true)
                DetailItemRow("Địa chỉ", profile.address?.trim()?.ifEmpty { null } ?: "—")
                DetailItemRow(
                    "Người tạo hồ sơ",
                    DirectEntryContract.formatWorkerProfileCreatorDisplay(profile.createdByDisplayName)
                )
                DetailItemRow(
                    "Thời điểm tạo",
                    DirectEntryContract.formatWorkerProfileCreatedAtVn(profile.createdAt),
                    tabular = true
                )
                if (profile.episodes.isNotEmpty()) {
                    HorizontalDivider(color = SemanticColors.SurfaceBorder)
                    Text(
                        text = "Lịch sử đợt làm việc (${profile.episodes.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    profile.episodes.take(10).forEach { ep ->
                        val loanSuffix = if (ep.assignmentKind.equals("TEMPORARY_LOAN", ignoreCase = true)) {
                            " · Tăng cường"
                        } else {
                            ""
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "• ${ep.projectName ?: ep.projectId} (${DirectEntryContract.workStatusUiLabel(ep.employmentStatus)}$loanSuffix) · ${DirectEntryContract.isoDateToUiDate(ep.firstWorkDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            DirectEntryContract.formatBorrowedIdBadge(
                                isBorrowedId = ep.isBorrowedId,
                                holderName = ep.borrowedHolderFullName,
                                cccdMasked = ep.borrowedHolderCccdMasked
                            )?.let { badge ->
                                HrpStatusBadge(
                                    text = badge,
                                    containerColor = SemanticColors.WarningBg,
                                    contentColor = SemanticColors.WarningText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
internal fun DetailItemRow(
    label: String,
    value: String,
    tabular: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = if (tabular) {
                MaterialTheme.typography.bodySmall.tabularNums()
            } else {
                MaterialTheme.typography.bodySmall
            },
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(0.58f)
        )
    }
}

// ============================================================================
// 3. ỨNG LƯƠNG QLDA — STANDALONE WORKSPACE (`SalaryAdvanceWorkspaceScreen`)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SalaryAdvanceWorkspaceScreen(
    viewModel: MiniBiViewModel,
    context: SalaryAdvanceActorContext
) {
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val workspaceTab by viewModel.salaryAdvanceWorkspaceTab.collectAsStateWithLifecycle()
    val workerEligibilityFilter by viewModel.salaryAdvanceWorkerEligibilityFilter.collectAsStateWithLifecycle()
    val workerPickerExpanded by viewModel.salaryAdvanceWorkerPickerExpanded.collectAsStateWithLifecycle()

    val selectedProjectId by viewModel.salaryAdvanceSelectedProjectId.collectAsStateWithLifecycle()
    val workerSearch by viewModel.salaryAdvanceWorkerSearch.collectAsStateWithLifecycle()
    val workers by viewModel.salaryAdvanceWorkers.collectAsStateWithLifecycle()
    val workersLoading by viewModel.salaryAdvanceWorkersLoading.collectAsStateWithLifecycle()
    val workersLoadingMore by viewModel.salaryAdvanceWorkersLoadingMore.collectAsStateWithLifecycle()
    val workersError by viewModel.salaryAdvanceWorkersError.collectAsStateWithLifecycle()
    val workersHasMore by viewModel.salaryAdvanceWorkersHasMore.collectAsStateWithLifecycle()
    val selectedWorkerId by viewModel.salaryAdvanceSelectedWorkerId.collectAsStateWithLifecycle()
    val paymentMethod by viewModel.salaryAdvancePaymentMethod.collectAsStateWithLifecycle()
    val amountRaw by viewModel.salaryAdvanceAmountRaw.collectAsStateWithLifecycle()
    val initialContent by viewModel.salaryAdvanceInitialContent.collectAsStateWithLifecycle()
    val createSubmitting by viewModel.salaryAdvanceCreateSubmitting.collectAsStateWithLifecycle()
    val createError by viewModel.salaryAdvanceCreateError.collectAsStateWithLifecycle()

    val requests by viewModel.salaryAdvanceRequests.collectAsStateWithLifecycle()
    val requestsLoading by viewModel.salaryAdvanceRequestsLoading.collectAsStateWithLifecycle()
    val requestsLoadingMore by viewModel.salaryAdvanceRequestsLoadingMore.collectAsStateWithLifecycle()
    val requestsError by viewModel.salaryAdvanceRequestsError.collectAsStateWithLifecycle()
    val requestsHasMore by viewModel.salaryAdvanceRequestsHasMore.collectAsStateWithLifecycle()
    val pmBadgeCount by viewModel.salaryAdvancePmBadgeCount.collectAsStateWithLifecycle()
    val accountantBadgeCount by viewModel.salaryAdvanceAccountantBadgeCount.collectAsStateWithLifecycle()
    val supervisoryBadgeCount by viewModel.salaryAdvanceSupervisoryBadgeCount.collectAsStateWithLifecycle()
    val activeQueue by viewModel.salaryAdvanceActiveQueue.collectAsStateWithLifecycle()
    val listProjectFilter by viewModel.salaryAdvanceListProjectFilter.collectAsStateWithLifecycle()
    val listStateFilter by viewModel.salaryAdvanceListStateFilter.collectAsStateWithLifecycle()
    val listEvidenceFilter by viewModel.salaryAdvanceListEvidenceFilter.collectAsStateWithLifecycle()
    val listCreatorFilter by viewModel.salaryAdvanceListCreatorFilter.collectAsStateWithLifecycle()
    val listSearch by viewModel.salaryAdvanceListSearch.collectAsStateWithLifecycle()

    val activeDetail by viewModel.salaryAdvanceActiveDetail.collectAsStateWithLifecycle()
    val detailLoading by viewModel.salaryAdvanceDetailLoading.collectAsStateWithLifecycle()
    val detailError by viewModel.salaryAdvanceDetailError.collectAsStateWithLifecycle()
    val conflictBanner by viewModel.salaryAdvanceConflictBanner.collectAsStateWithLifecycle()
    val selectedEvidenceVersion by viewModel.salaryAdvanceSelectedEvidenceVersion.collectAsStateWithLifecycle()
    val messageDraft by viewModel.salaryAdvanceMessageDraft.collectAsStateWithLifecycle()
    val messageSubmitting by viewModel.salaryAdvanceMessageSubmitting.collectAsStateWithLifecycle()
    val actionNoteDraft by viewModel.salaryAdvanceActionNoteDraft.collectAsStateWithLifecycle()
    val actionSubmitting by viewModel.salaryAdvanceActionSubmitting.collectAsStateWithLifecycle()
    val evidenceReviewSubmitting by viewModel.salaryAdvanceEvidenceReviewSubmitting.collectAsStateWithLifecycle()
    val evidenceCaptionDraft by viewModel.salaryAdvanceEvidenceCaptionDraft.collectAsStateWithLifecycle()
    val evidenceUploading by viewModel.salaryAdvanceEvidenceUploading.collectAsStateWithLifecycle()
    val evidenceUploadProgress by viewModel.salaryAdvanceEvidenceUploadProgress.collectAsStateWithLifecycle()
    val evidenceError by viewModel.salaryAdvanceEvidenceError.collectAsStateWithLifecycle()

    val historyOpen by viewModel.salaryAdvanceHistoryOpen.collectAsStateWithLifecycle()
    val historyPeriodMode by viewModel.salaryAdvanceHistoryPeriodMode.collectAsStateWithLifecycle()
    val historyMonth by viewModel.salaryAdvanceHistoryMonth.collectAsStateWithLifecycle()
    val historyFromDate by viewModel.salaryAdvanceHistoryFromDate.collectAsStateWithLifecycle()
    val historyToDate by viewModel.salaryAdvanceHistoryToDate.collectAsStateWithLifecycle()
    val historyLoading by viewModel.salaryAdvanceHistoryLoading.collectAsStateWithLifecycle()
    val historyLoadingMore by viewModel.salaryAdvanceHistoryLoadingMore.collectAsStateWithLifecycle()
    val historyError by viewModel.salaryAdvanceHistoryError.collectAsStateWithLifecycle()
    val historyResponse by viewModel.salaryAdvanceHistoryResponse.collectAsStateWithLifecycle()
    val historyItems by viewModel.salaryAdvanceHistoryItems.collectAsStateWithLifecycle()
    val historyHasMore by viewModel.salaryAdvanceHistoryHasMore.collectAsStateWithLifecycle()

    val quickBankCatalog by viewModel.salaryAdvanceQuickBankCatalog.collectAsStateWithLifecycle()
    val quickBankCatalogLoading by viewModel.salaryAdvanceQuickBankCatalogLoading.collectAsStateWithLifecycle()
    val quickBankSaving by viewModel.salaryAdvanceQuickBankSaving.collectAsStateWithLifecycle()
    val quickBankError by viewModel.salaryAdvanceQuickBankError.collectAsStateWithLifecycle()
    val quickQrUploading by viewModel.salaryAdvanceQuickQrUploading.collectAsStateWithLifecycle()
    val quickQrError by viewModel.salaryAdvanceQuickQrError.collectAsStateWithLifecycle()
    val quickBankSuccess by viewModel.salaryAdvanceQuickBankSuccess.collectAsStateWithLifecycle()
    val quickPortraitUploading by viewModel.salaryAdvanceQuickPortraitUploading.collectAsStateWithLifecycle()
    val quickPortraitError by viewModel.salaryAdvanceQuickPortraitError.collectAsStateWithLifecycle()
    val detailPortraitUploading by viewModel.salaryAdvanceDetailPortraitUploading.collectAsStateWithLifecycle()
    val detailPortraitError by viewModel.salaryAdvanceDetailPortraitError.collectAsStateWithLifecycle()
    val listCompletionFilter by viewModel.salaryAdvanceListCompletionFilter.collectAsStateWithLifecycle()

    val anyMutationBusy =
        createSubmitting || messageSubmitting || actionSubmitting || evidenceReviewSubmitting || evidenceUploading ||
            quickBankSaving || quickQrUploading || quickPortraitUploading || detailPortraitUploading

    BackHandler(enabled = true) {
        when {
            historyOpen -> viewModel.closeSalaryAdvanceWorkerHistory()
            workspaceTab == "DETAIL" && !anyMutationBusy -> viewModel.backFromSalaryAdvanceDetailToList()
            !anyMutationBusy -> viewModel.closeSalaryAdvanceDialog()
        }
    }

    val canCreateRequest = remember(context) {
        SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(context)
    }
    val availableQueues = remember(context) {
        SalaryAdvanceContract.availableQueues(context)
    }
    val activeQueueBadge = when (activeQueue) {
        "ACCOUNTANT" -> accountantBadgeCount ?: context.badgeCounts.accountant
        "SUPERVISORY" -> supervisoryBadgeCount ?: context.badgeCounts.supervisory
        else -> pmBadgeCount ?: context.badgeCounts.pm
    }
    val actionableCount = remember(requests, activeQueue, activeQueueBadge) {
        if (activeQueueBadge > 0) {
            activeQueueBadge
        } else if (activeQueue == "PM") {
            requests.count { SalaryAdvanceContract.evaluateRequestAttention(it).needsPmAttention }
        } else {
            0
        }
    }

    val isCurrentTabRefreshing = when (workspaceTab) {
        "LIST" -> requestsLoading
        "DETAIL" -> detailLoading
        else -> workersLoading
    }

    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("salary_advance_workspace_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { if (!anyMutationBusy) viewModel.closeSalaryAdvanceDialog() },
                enabled = !anyMutationBusy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("salary_advance_close_workspace_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Quay lại", style = MaterialTheme.typography.labelMedium)
            }
            Text(
                text = "Ứng lương NLĐ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        val activeAdvanceTabKey = if (canCreateRequest && workspaceTab == "CREATE") "CREATE" else "LIST"
        val salaryAdvanceTabs = remember(canCreateRequest, actionableCount) {
            buildList {
                if (canCreateRequest) {
                    add(
                        HrpSegmentedTabItem(
                            key = "CREATE",
                            label = "Tạo yêu cầu",
                            testTag = "salary_advance_tab_create"
                        )
                    )
                }
                add(
                    HrpSegmentedTabItem(
                        key = "LIST",
                        label = "Danh sách yêu cầu",
                        badgeCount = actionableCount.takeIf { it > 0 },
                        testTag = "salary_advance_tab_requests"
                    )
                )
            }
        }
        HrpUnderlineTabs(
            items = salaryAdvanceTabs,
            selectedKey = activeAdvanceTabKey,
            enabled = !anyMutationBusy,
            onSelect = { tabKey ->
                if (tabKey == "CREATE" && canCreateRequest && workspaceTab != "CREATE") {
                    viewModel.switchSalaryAdvanceWorkspaceTab("CREATE")
                } else if (tabKey == "LIST" && workspaceTab != "LIST") {
                    viewModel.switchSalaryAdvanceWorkspaceTab("LIST")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (workspaceTab != "CREATE" && availableQueues.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("salary_advance_queue_selector"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                availableQueues.forEach { qKey ->
                    val qBadge = when (qKey) {
                        "ACCOUNTANT" -> accountantBadgeCount ?: context.badgeCounts.accountant
                        "SUPERVISORY" -> supervisoryBadgeCount ?: context.badgeCounts.supervisory
                        else -> pmBadgeCount ?: context.badgeCounts.pm
                    }
                    val baseLabel = SalaryAdvanceContract.queueShortLabel(qKey)
                    val chipLabel = if (qBadge > 0) "$baseLabel ($qBadge)" else baseLabel
                    HrpTonalChip(
                        label = chipLabel,
                        selected = activeQueue == qKey,
                        enabled = !anyMutationBusy,
                        onClick = { viewModel.selectSalaryAdvanceQueue(qKey) },
                        testTag = "salary_advance_queue_chip_$qKey"
                    )
                }
            }
        }

        // Nội dung chính của từng phân khu trong Workspace (hỗ trợ kéo xuống để làm mới)
        PullToRefreshBox(
            isRefreshing = isCurrentTabRefreshing,
            onRefresh = {
                when (workspaceTab) {
                    "LIST" -> viewModel.refreshSalaryAdvanceRequests()
                    "DETAIL" -> viewModel.refreshSalaryAdvanceActiveDetail()
                    else -> viewModel.refreshSalaryAdvanceCreateTab()
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            when (if (!canCreateRequest && workspaceTab == "CREATE") "LIST" else workspaceTab) {
                "LIST" -> {
                    SalaryAdvanceRequestListTabContent(
                        context = context,
                        activeQueue = activeQueue,
                        requests = requests,
                        loading = requestsLoading,
                        loadingMore = requestsLoadingMore,
                        error = requestsError,
                        hasMore = requestsHasMore,
                        projectFilter = listProjectFilter,
                        stateFilter = listStateFilter,
                        evidenceFilter = listEvidenceFilter,
                        creatorFilter = listCreatorFilter,
                        searchQuery = listSearch,
                        completionFilter = listCompletionFilter,
                        onCompletionFilterChange = { viewModel.updateSalaryAdvanceListCompletionFilter(it) },
                        onProjectFilterChange = { viewModel.updateSalaryAdvanceListProjectFilter(it) },
                        onStateFilterChange = { viewModel.updateSalaryAdvanceListStateFilter(it) },
                        onEvidenceFilterChange = { viewModel.updateSalaryAdvanceListEvidenceFilter(it) },
                        onCreatorFilterChange = { viewModel.updateSalaryAdvanceListCreatorFilter(it) },
                        onSearchChange = { viewModel.updateSalaryAdvanceListSearch(it) },
                        onRefresh = { viewModel.refreshSalaryAdvanceRequests() },
                        onLoadMore = { viewModel.loadMoreSalaryAdvanceRequests() },
                        onOpenRequestDetail = { viewModel.openSalaryAdvanceRequestDetail(it) },
                        onSwitchToCreate = { viewModel.switchSalaryAdvanceWorkspaceTab("CREATE") }
                    )
                }

                "DETAIL" -> {
                    SalaryAdvanceRequestDetailTabContent(
                        serverUrl = serverUrl,
                        detail = activeDetail,
                        loading = detailLoading,
                        error = detailError,
                        conflictBanner = conflictBanner,
                        selectedEvidenceVersion = selectedEvidenceVersion,
                        messageDraft = messageDraft,
                        messageSubmitting = messageSubmitting,
                        actionNoteDraft = actionNoteDraft,
                        actionSubmitting = actionSubmitting,
                        evidenceReviewSubmitting = evidenceReviewSubmitting,
                        evidenceCaptionDraft = evidenceCaptionDraft,
                        evidenceUploading = evidenceUploading,
                        evidenceUploadProgress = evidenceUploadProgress,
                        evidenceError = evidenceError,
                        onBackToList = { viewModel.backFromSalaryAdvanceDetailToList() },
                        onRefresh = { viewModel.refreshSalaryAdvanceActiveDetail() },
                        onOpenWorkerHistory = { reqId -> viewModel.openSalaryAdvanceRequestWorkerHistory(reqId) },
                        onSelectEvidenceVersion = { ver -> viewModel.selectSalaryAdvanceEvidenceVersion(ver) },
                        onMessageDraftChange = { viewModel.updateSalaryAdvanceMessageDraft(it) },
                        onSendMessage = { viewModel.postSalaryAdvanceMessage() },
                        onActionNoteDraftChange = { viewModel.updateSalaryAdvanceActionNoteDraft(it) },
                        onSubmitTransitionAction = { act -> viewModel.submitSalaryAdvanceTransitionAction(act) },
                        onSubmitTransitionActionWithNote = { act, note ->
                            viewModel.submitSalaryAdvanceTransitionAction(act, noteOverride = note)
                        },
                        onSubmitTransitionActionWithEvidence = { act, note, uris, alsoConfirm ->
                            viewModel.submitSalaryAdvanceTransitionAction(
                                action = act,
                                noteOverride = note,
                                evidenceUris = uris,
                                alsoConfirmDisbursed = alsoConfirm
                            )
                        },
                        isDisbursingAccountant = context.isDisbursingAccountant,
                        viewerContext = context,
                        detailPortraitUploading = detailPortraitUploading,
                        detailPortraitError = detailPortraitError,
                        onUploadDetailPortrait = { entryId, uri ->
                            viewModel.uploadSalaryAdvanceDetailQuickPortrait(entryId, uri)
                        },
                        onSubmitEvidenceReview = { dec, note ->
                            viewModel.submitSalaryAdvanceEvidenceReview(dec, noteOverride = note)
                        },
                        onEvidenceCaptionChange = { viewModel.updateSalaryAdvanceEvidenceCaptionDraft(it) },
                        onUploadEvidenceUri = { uri -> viewModel.uploadSalaryAdvanceEvidenceUri(uri) },
                        onUploadEvidenceUris = { uris -> viewModel.uploadSalaryAdvanceEvidenceUris(uris) },
                        quickBankCatalog = quickBankCatalog,
                        quickBankCatalogLoading = quickBankCatalogLoading,
                        quickBankSaving = quickBankSaving,
                        quickBankError = quickBankError,
                        quickQrUploading = quickQrUploading,
                        quickQrError = quickQrError,
                        quickBankSuccess = quickBankSuccess,
                        onLoadQuickBankCatalog = { viewModel.loadSalaryAdvanceQuickBankCatalogIfNeeded() },
                        onClearQuickBankFeedback = { viewModel.clearSalaryAdvanceQuickBankFeedback() },
                        onSaveQuickBankAccount = { entryId, bankId, customName, accNum, holder, onOk ->
                            viewModel.saveSalaryAdvanceQuickBankAccount(entryId, bankId, customName, accNum, holder, onOk)
                        },
                        onUploadQuickBankQr = { entryId, uri, onOk ->
                            viewModel.uploadSalaryAdvanceQuickBankQr(entryId, uri, onOk)
                        }
                    )
                }

                else -> {
                    SalaryAdvanceCreateRequestDialog(
                        context = context,
                        selectedProjectId = selectedProjectId,
                        workerSearch = workerSearch,
                        workers = workers,
                        workersLoading = workersLoading,
                        workersLoadingMore = workersLoadingMore,
                        workersError = workersError,
                        workersHasMore = workersHasMore,
                        selectedWorkerId = selectedWorkerId,
                        paymentMethod = paymentMethod,
                        amountRaw = amountRaw,
                        initialContent = initialContent,
                        submitting = createSubmitting,
                        createError = createError,
                        onSelectProject = { viewModel.selectSalaryAdvanceProject(it) },
                        onWorkerSearchChange = { viewModel.updateSalaryAdvanceWorkerSearch(it) },
                        onLoadMoreWorkers = { viewModel.loadMoreSalaryAdvanceWorkers() },
                        onSelectWorker = { viewModel.selectSalaryAdvanceWorker(it) },
                        onSelectPaymentMethod = { viewModel.updateSalaryAdvancePaymentMethod(it) },
                        onAmountChange = { viewModel.updateSalaryAdvanceAmountRaw(it) },
                        onInitialContentChange = { viewModel.updateSalaryAdvanceInitialContent(it) },
                        onOpenWorkerHistory = { viewModel.openSalaryAdvanceWorkerHistory() },
                        onSubmit = { viewModel.submitSalaryAdvanceRequest() },
                        onDismiss = { viewModel.closeSalaryAdvanceDialog() },
                        renderInDialog = false,
                        workerEligibilityFilter = workerEligibilityFilter,
                        onWorkerEligibilityFilterChange = { viewModel.updateSalaryAdvanceWorkerEligibilityFilter(it) },
                        workerPickerExpanded = workerPickerExpanded,
                        onSetWorkerPickerExpanded = { viewModel.setSalaryAdvanceWorkerPickerExpanded(it) },
                        quickBankCatalog = quickBankCatalog,
                        quickBankCatalogLoading = quickBankCatalogLoading,
                        quickBankSaving = quickBankSaving,
                        quickBankError = quickBankError,
                        quickQrUploading = quickQrUploading,
                        quickQrError = quickQrError,
                        quickBankSuccess = quickBankSuccess,
                        onLoadQuickBankCatalog = { viewModel.loadSalaryAdvanceQuickBankCatalogIfNeeded() },
                        onClearQuickBankFeedback = { viewModel.clearSalaryAdvanceQuickBankFeedback() },
                        onSaveQuickBankAccount = { entryId, bankId, customName, accNum, holder, onOk ->
                            viewModel.saveSalaryAdvanceQuickBankAccount(entryId, bankId, customName, accNum, holder, onOk)
                        },
                        onUploadQuickBankQr = { entryId, uri, onOk ->
                            viewModel.uploadSalaryAdvanceQuickBankQr(entryId, uri, onOk)
                        },
                        quickPortraitUploading = quickPortraitUploading,
                        quickPortraitError = quickPortraitError,
                        onUploadQuickPortrait = { entryId, uri ->
                            viewModel.uploadSalaryAdvanceCreateQuickPortrait(entryId, uri)
                        }
                    )
                }
            }
        }
    }

    if (historyOpen) {
        val selectedWorkerForHistory = workers.firstOrNull {
            it.workerEntryId == selectedWorkerId
        }
        SalaryAdvanceWorkerHistoryDialog(
            selectedWorker = selectedWorkerForHistory,
            periodMode = historyPeriodMode,
            monthInput = historyMonth,
            fromDateInput = historyFromDate,
            toDateInput = historyToDate,
            loading = historyLoading,
            loadingMore = historyLoadingMore,
            error = historyError,
            historyResponse = historyResponse,
            historyItems = historyItems,
            hasMore = historyHasMore,
            onSelectPeriodMode = { viewModel.selectSalaryAdvanceHistoryPeriodMode(it) },
            onUpdateMonth = { viewModel.updateSalaryAdvanceHistoryMonth(it) },
            onUpdateDateRange = { from, to -> viewModel.updateSalaryAdvanceHistoryDateRange(from, to) },
            onApplyCustomRange = { viewModel.applySalaryAdvanceHistoryCustomRange() },
            onLoadMore = { viewModel.loadMoreSalaryAdvanceWorkerHistory() },
            onDismiss = { viewModel.closeSalaryAdvanceWorkerHistory() },
            serverUrl = serverUrl
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SalaryAdvanceCreateRequestDialog(
    context: SalaryAdvanceActorContext,
    selectedProjectId: String,
    workerSearch: String,
    workers: List<SalaryAdvanceWorkerOption>,
    workersLoading: Boolean,
    workersLoadingMore: Boolean,
    workersError: String?,
    workersHasMore: Boolean,
    selectedWorkerId: String,
    paymentMethod: String,
    amountRaw: String,
    initialContent: String,
    submitting: Boolean,
    createError: String?,
    onSelectProject: (String) -> Unit,
    onWorkerSearchChange: (String) -> Unit,
    onLoadMoreWorkers: () -> Unit,
    onSelectWorker: (String) -> Unit,
    onSelectPaymentMethod: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onInitialContentChange: (String) -> Unit,
    onOpenWorkerHistory: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    renderInDialog: Boolean = true,
    workerEligibilityFilter: String = "ALL",
    onWorkerEligibilityFilterChange: (String) -> Unit = {},
    workerPickerExpanded: Boolean = true,
    onSetWorkerPickerExpanded: (Boolean) -> Unit = {},
    quickBankCatalog: List<CatalogBankOption> = emptyList(),
    quickBankCatalogLoading: Boolean = false,
    quickBankSaving: Boolean = false,
    quickBankError: String? = null,
    quickQrUploading: Boolean = false,
    quickQrError: String? = null,
    quickBankSuccess: String? = null,
    onLoadQuickBankCatalog: () -> Unit = {},
    onClearQuickBankFeedback: () -> Unit = {},
    onSaveQuickBankAccount: (entryId: String, bankId: String, customBankName: String, accountNumber: String, accountHolderName: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUploadQuickBankQr: (entryId: String, uri: Uri, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    quickPortraitUploading: Boolean = false,
    quickPortraitError: String? = null,
    onUploadQuickPortrait: (entryId: String, uri: Uri) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    val activeProjects = remember(context) { context.activeManagedProjects }
    val selectedProject = remember(activeProjects, selectedProjectId) {
        activeProjects.firstOrNull { it.projectId == selectedProjectId }
    }
    val hasActiveSearchQuery = remember(workerSearch) {
        workerSearch.trim().isNotEmpty()
    }
    val selectableWorkers = remember(workers, hasActiveSearchQuery) {
        SalaryAdvanceContract.filterSelectableProjectWorkers(
            workers = workers,
            includeIneligibleOnSearch = hasActiveSearchQuery
        )
    }
    val searchMatchedWorkers = remember(selectableWorkers, workerSearch, hasActiveSearchQuery) {
        if (!hasActiveSearchQuery) {
            selectableWorkers
        } else {
            selectableWorkers.filter { worker ->
                SalaryAdvanceContract.matchesWorkerSearchQuery(
                    worker = worker,
                    query = workerSearch,
                    eligibilityFilter = "ALL"
                )
            }
        }
    }
    val eligibleCount = remember(searchMatchedWorkers) {
        searchMatchedWorkers.count { SalaryAdvanceContract.describeWorkerEligibility(it).isEligible }
    }
    val ineligibleCount = remember(searchMatchedWorkers, eligibleCount) {
        (searchMatchedWorkers.size - eligibleCount).coerceAtLeast(0)
    }
    val filteredWorkers = remember(searchMatchedWorkers, workerEligibilityFilter) {
        searchMatchedWorkers.filter { worker ->
            SalaryAdvanceContract.matchesWorkerSearchQuery(
                worker = worker,
                query = "",
                eligibilityFilter = workerEligibilityFilter
            )
        }
    }
    val selectedWorker = remember(selectableWorkers, selectedWorkerId) {
        selectableWorkers.firstOrNull { it.workerEntryId == selectedWorkerId }
    }
    val workerEligibility = remember(selectedWorker) {
        selectedWorker?.let { SalaryAdvanceContract.describeWorkerEligibility(it) }
    }
    val bankStatus = remember(selectedWorker) {
        selectedWorker?.let { SalaryAdvanceContract.describeWorkerBankTransferEligibility(it) }
    }
    val parsedAmountVnd = remember(amountRaw) {
        SalaryAdvanceContract.normalizePositiveVndInput(amountRaw)
    }

    val isSubmitLockedByServerEligibility =
        (selectedProject != null && !selectedProject.hasActiveAccountant) ||
            (selectedWorker != null && workerEligibility != null && !workerEligibility.isEligible) ||
            (paymentMethod == "BANK_TRANSFER" && selectedWorker != null && bankStatus != null && !bankStatus.canUseBankTransfer)

    val showExpandedWorkerList = workerPickerExpanded || selectedWorker == null || (workerEligibility != null && !workerEligibility.isEligible)

    val dialogBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .then(
                    if (renderInDialog) {
                        Modifier.fillMaxWidth(0.95f)
                    } else {
                        Modifier.fillMaxSize()
                    }
                )
                .hrpCardSurface(
                    cornerRadius = if (renderInDialog) HrpDesignTokens.RadiusHero else HrpDesignTokens.RadiusCard
                )
                .testTag("salary_advance_create_dialog")
        ) {
            Column(
                modifier = Modifier
                    .then(if (renderInDialog) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                    .padding(if (renderInDialog) 16.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (renderInDialog) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tạo yêu cầu ứng lương",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dành cho Quản lý dự án (QLDA) đối với NLĐ thuộc dự án đang quản lý.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { if (!submitting) onDismiss() },
                            enabled = !submitting,
                            modifier = Modifier.testTag("salary_advance_close_icon_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng")
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (renderInDialog) {
                                Modifier.heightIn(max = 520.dp)
                            } else {
                                Modifier.weight(1f)
                            }
                        )
                        .verticalScroll(rememberScrollState())
                        .testTag("salary_advance_create_scroll"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Chọn dự án quản lý
                    KeyedSelectDropdownField(
                        label = "Dự án quản lý *",
                        selectedLabel = selectedProject?.displayName.orEmpty(),
                        placeholder = "Chọn dự án quản lý",
                        options = activeProjects.map { proj ->
                            val suffix = if (!proj.hasActiveAccountant) " (Chưa có KT phụ trách)" else ""
                            DropdownOptionItem(
                                id = proj.projectId,
                                label = "${proj.displayName}$suffix"
                            )
                        },
                        enabled = !submitting && activeProjects.isNotEmpty(),
                        onSelect = { onSelectProject(it.id) },
                        testTag = "salary_advance_project_dropdown"
                    )

                    if (selectedProject != null && !selectedProject.hasActiveAccountant) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_project_accountant_warning")
                        ) {
                            Text(
                                text = "Dự án đang chọn hiện chưa có Kế toán phụ trách đang hoạt động nên không thể gửi yêu cầu ứng lương.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (selectedProject != null && !selectedProject.accountantDisplayName.isNullOrBlank()) {
                        Text(
                            text = "Kế toán phụ trách dự án: ${SalaryAdvanceContract.resolveActorDisplayName(selectedProject.accountantDisplayName)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 2. Tra cứu NLĐ theo từ khóa (phẳng trực tiếp trong form — bỏ khung xám lồng hộp & câu hướng dẫn lặp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_worker_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = when {
                                            hasActiveSearchQuery -> "Kết quả tra cứu NLĐ (${filteredWorkers.size})"
                                            selectedProjectId.isNotBlank() && searchMatchedWorkers.isNotEmpty() ->
                                                "Người lao động ứng lương (${filteredWorkers.size}) *"
                                            else -> "Người lao động ứng lương *"
                                        },
                                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = SemanticColors.TextPrimary
                                    )
                                    if (workersLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }

                                if (selectedWorker != null) {
                                    TextButton(
                                        onClick = { onSetWorkerPickerExpanded(!showExpandedWorkerList) },
                                        enabled = !submitting,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("salary_advance_toggle_worker_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showExpandedWorkerList) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (showExpandedWorkerList) "Thu gọn" else "Đổi NLĐ",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (!showExpandedWorkerList && selectedWorker != null && workerEligibility != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !submitting) { onSetWorkerPickerExpanded(true) }
                                        .testTag("salary_advance_worker_collapsed_bar")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HrpInitialsAvatar(
                                                fullName = selectedWorker.displayName,
                                                size = 36.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = selectedWorker.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                val collapsedCodePart = buildString {
                                                    append("Mã NLĐ: ").append(selectedWorker.employeeCode)
                                                    selectedWorker.workerCode?.takeIf { it.isNotBlank() }?.let { wc ->
                                                        append(" · ").append(wc)
                                                    }
                                                }
                                                Text(
                                                    text = "$collapsedCodePart · Ngày đầu: ${SalaryAdvanceContract.formatWorkDateVi(selectedWorker.firstWorkDate)}",
                                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                SalaryAdvanceContract.formatBorrowedIdBadge(selectedWorker)?.let { badge ->
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    HrpStatusBadge(
                                                        text = badge,
                                                        containerColor = SemanticColors.WarningBg,
                                                        contentColor = SemanticColors.WarningText
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        HrpStatusBadge(
                                            text = "Đã chọn · Đổi",
                                            tint = SemanticColors.SuccessLight
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = workerSearch,
                                    onValueChange = { onWorkerSearchChange(sanitizeSingleLineInput(it, 120)) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = if (workerSearch.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = { onWorkerSearchChange("") },
                                                enabled = !submitting
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Xóa tìm kiếm")
                                            }
                                        }
                                    } else null,
                                    placeholder = { Text("Tìm họ tên hoặc mã NLĐ…") },
                                    singleLine = true,
                                    enabled = !submitting && selectedProjectId.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .keepFocusedFieldVisibleAboveKeyboard()
                                        .testTag("salary_advance_worker_search_input")
                                )

                                if (selectedProjectId.isBlank()) {
                                    Text(
                                        text = "Chọn dự án để xem danh sách NLĐ.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.TextMuted,
                                        modifier = Modifier.testTag("salary_advance_worker_search_prompt")
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val filterChipItems = listOf(
                                            Triple("ALL", "Tất cả (${searchMatchedWorkers.size})", searchMatchedWorkers.size),
                                            Triple("ELIGIBLE", "Đủ điều kiện ($eligibleCount)", eligibleCount),
                                            Triple("INELIGIBLE", "Chưa đủ ĐK ($ineligibleCount)", ineligibleCount)
                                        )
                                        filterChipItems.forEach { (filterKey, filterLabel, _) ->
                                            HrpTonalChip(
                                                label = filterLabel,
                                                selected = workerEligibilityFilter == filterKey,
                                                onClick = { onWorkerEligibilityFilterChange(filterKey) },
                                                enabled = !submitting,
                                                testTag = "salary_advance_worker_filter_$filterKey"
                                            )
                                        }
                                    }

                                    when {
                                        workersLoading && searchMatchedWorkers.isEmpty() -> {
                                            HrpSkeletonCard(lines = 3)
                                        }

                                        workersError != null && searchMatchedWorkers.isEmpty() -> {
                                            Text(
                                                text = workersError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.testTag("salary_advance_workers_error")
                                            )
                                        }

                                        filteredWorkers.isEmpty() -> {
                                            Text(
                                                text = if (hasActiveSearchQuery) {
                                                    "Không có người lao động HRP đang làm việc hoặc mới nghỉ trong 31 ngày khớp từ khóa tìm kiếm."
                                                } else {
                                                    "Dự án này hiện chưa có người lao động đang làm việc hoặc mới nghỉ trong 31 ngày."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .padding(vertical = 8.dp)
                                                    .testTag("salary_advance_workers_empty")
                                            )
                                        }

                                        else -> {
                                            if (workersError != null) {
                                                Text(
                                                    text = workersError,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.testTag("salary_advance_workers_error")
                                                )
                                            }
                                            val workerListScrollState = rememberScrollState()
                                            LaunchedEffect(selectedProjectId, workerSearch, workerEligibilityFilter) {
                                                workerListScrollState.scrollTo(0)
                                            }
                                            val scrollbarTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            val scrollbarThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            val reserveScrollbarSpace = filteredWorkers.size > 3
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 340.dp)
                                                    .drawWithContent {
                                                        drawContent()
                                                        val maxScroll = workerListScrollState.maxValue
                                                        if (maxScroll > 0) {
                                                            val viewportHeight = size.height
                                                            val totalHeight = viewportHeight + maxScroll
                                                            val barWidth = 4.dp.toPx()
                                                            val barMarginEnd = 1.dp.toPx()
                                                            val barX = size.width - barWidth - barMarginEnd
                                                            val minThumbHeight = 36.dp.toPx().coerceAtMost(viewportHeight)
                                                            val thumbHeight = ((viewportHeight / totalHeight) * viewportHeight)
                                                                .coerceIn(minThumbHeight, viewportHeight)
                                                            val scrollableTrack = (viewportHeight - thumbHeight).coerceAtLeast(0f)
                                                            val thumbY = (workerListScrollState.value.toFloat() / maxScroll.toFloat()) * scrollableTrack
                                                            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                                            drawRoundRect(
                                                                color = scrollbarTrackColor,
                                                                topLeft = Offset(barX, 0f),
                                                                size = Size(barWidth, viewportHeight),
                                                                cornerRadius = radius
                                                            )
                                                            drawRoundRect(
                                                                color = scrollbarThumbColor,
                                                                topLeft = Offset(barX, thumbY),
                                                                size = Size(barWidth, thumbHeight),
                                                                cornerRadius = radius
                                                            )
                                                        }
                                                    }
                                                    .verticalScroll(workerListScrollState)
                                                    .testTag("salary_advance_worker_list_scroll_container")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(end = if (reserveScrollbarSpace) 10.dp else 0.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    filteredWorkers.forEach { worker ->
                                                val isSelected = worker.workerEntryId == selectedWorkerId
                                                val itemEligibility = SalaryAdvanceContract.describeWorkerEligibility(worker)
                                                val isWarningTone = itemEligibility.badgeTone == "warning"
                                                val badgeColor = when {
                                                    isWarningTone -> SemanticColors.WarningLight
                                                    itemEligibility.isEligible -> SemanticColors.SuccessLight
                                                    else -> MaterialTheme.colorScheme.error
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(enabled = !submitting) {
                                                            HrpHaptics.tick(haptic)
                                                            onSelectWorker(worker.workerEntryId)
                                                        }
                                                        .testTag("salary_advance_worker_item_${worker.workerEntryId}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        HrpInitialsAvatar(
                                                            fullName = worker.displayName,
                                                            size = 36.dp
                                                        )
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = worker.displayName,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                if (isWarningTone) {
                                                                    HrpStatusBadge(
                                                                        text = itemEligibility.statusLabel,
                                                                        containerColor = SemanticColors.WarningBg,
                                                                        contentColor = SemanticColors.WarningText
                                                                    )
                                                                } else {
                                                                    HrpStatusBadge(
                                                                        text = itemEligibility.statusLabel,
                                                                        tint = badgeColor
                                                                    )
                                                                }
                                                            }

                                                            val codeSubtitle = buildString {
                                                                append("Mã NLĐ: ").append(worker.employeeCode)
                                                                worker.workerCode?.takeIf { it.isNotBlank() }?.let { wc ->
                                                                    append(" · ").append(wc)
                                                                }
                                                            }
                                                            Text(
                                                                text = "$codeSubtitle · Ngày đầu: ${SalaryAdvanceContract.formatWorkDateVi(worker.firstWorkDate)}",
                                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            val itemBank = SalaryAdvanceContract.describeWorkerBankTransferEligibility(worker)
                                                            val bankStatusLabel = when {
                                                                itemBank.canUseBankTransfer && worker.isBorrowedId && !itemBank.isSelfOwned ->
                                                                    "Hợp lệ CK (Mượn CCCD)"
                                                                itemBank.canUseBankTransfer ->
                                                                    "Có TK chính chủ"
                                                                else ->
                                                                    "Chưa đủ TK chính chủ"
                                                            }

                                                            SalaryAdvanceContract.formatBorrowedIdBadge(worker)?.let { badge ->
                                                                HrpStatusBadge(
                                                                    text = badge,
                                                                    containerColor = SemanticColors.WarningBg,
                                                                    contentColor = SemanticColors.WarningText
                                                                )
                                                            }

                                                            Text(
                                                                text = "Tuyển: ${SalaryAdvanceContract.formatWorkerRecruiterLabel(worker)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            Text(
                                                                text = "${itemEligibility.portraitStatusLabel} · $bankStatusLabel",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )

                                                            if (!itemEligibility.isEligible) {
                                                                Text(
                                                                    text = itemEligibility.blockingMessage ?: itemEligibility.reasonLabels.joinToString("; "),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.testTag("salary_advance_worker_ineligible_reason_${worker.workerEntryId}")
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                    }
                                                }
                                            }

                                            if (workersHasMore) {
                                                OutlinedButton(
                                                    onClick = onLoadMoreWorkers,
                                                    enabled = !workersLoadingMore && !submitting,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("salary_advance_load_more_workers_button")
                                                ) {
                                                    Text(
                                                        when {
                                                            workersLoadingMore -> "Đang tải thêm NLĐ…"
                                                            hasActiveSearchQuery -> "Tải thêm kết quả"
                                                            else -> "Tải thêm người lao động"
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    }

                    // 3. Thông tin NLĐ đã chọn + Tóm tắt 30 ngày gần nhất + Nút Xem lịch sử ứng lương
                    if (selectedWorker != null && workerEligibility != null) {
                        val summary30d = selectedWorker.advance30dSummary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 14.dp)
                                .testTag("salary_advance_selected_worker_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Thông tin NLĐ: ${selectedWorker.displayName} (${selectedWorker.employeeCode})",
                                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                                    fontWeight = FontWeight.Bold
                                )

                                SalaryAdvanceContract.formatBorrowedIdReminder(selectedWorker)?.let { reminder ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SemanticColors.WarningBg,
                                        border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("salary_advance_create_borrowed_id_banner")
                                    ) {
                                        Text(
                                            text = reminder,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.WarningText,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Ngày đầu tiên làm việc:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SalaryAdvanceContract.formatWorkDateVi(selectedWorker.firstWorkDate),
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("salary_advance_worker_first_work_date")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Người tuyển:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SalaryAdvanceContract.formatWorkerRecruiterLabel(selectedWorker),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("salary_advance_worker_recruiter")
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Text(
                                    text = "Tóm tắt ứng trong 30 ngày gần nhất",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Số lần ứng (30 ngày):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${summary30d?.totalCount ?: 0} lần",
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("salary_advance_worker_30d_count")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Tổng tiền ứng (30 ngày):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = SalaryAdvanceContract.formatVndAmount(summary30d?.totalAmountVnd ?: "0"),
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("salary_advance_worker_30d_amount")
                                    )
                                }

                                Text(
                                    text = SalaryAdvanceContract.summaryRuleNotice(summary30d?.qualifyingRule),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("salary_advance_worker_30d_rule_notice")
                                )

                                OutlinedButton(
                                    onClick = {
                                        HrpHaptics.tick(haptic)
                                        onOpenWorkerHistory()
                                    },
                                    enabled = !submitting,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salary_advance_open_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Xem lịch sử ứng lương")
                                }

                                val bannerColor = if (workerEligibility.isEligible) {
                                    SemanticColors.SuccessLight
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bannerColor.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salary_advance_worker_eligibility_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = workerEligibility.statusLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = bannerColor
                                        )
                                        Text(
                                            text = workerEligibility.blockingMessage
                                                ?: workerEligibility.portraitStatusLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = bannerColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Phương thức nhận tiền (CASH / BANK_TRANSFER)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Phương thức nhận tiền *",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SalaryAdvanceContract.PAYMENT_METHODS.forEach { method ->
                                val label = SalaryAdvanceContract.paymentMethodLabel(method)
                                HrpTonalChip(
                                    label = label,
                                    selected = paymentMethod == method,
                                    enabled = !submitting,
                                    onClick = { onSelectPaymentMethod(method) },
                                    testTag = "salary_advance_method_$method"
                                )
                            }
                        }

                        if (paymentMethod == "BANK_TRANSFER" && selectedWorker != null && bankStatus != null) {
                            val bankColor = if (bankStatus.canUseBankTransfer) {
                                SemanticColors.SuccessLight
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bankColor.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_bank_status_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = bankStatus.statusLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = bankColor
                                    )
                                    val detailText = bankStatus.blockingMessage
                                        ?: when {
                                            bankStatus.isQrOnly ->
                                                "Hồ sơ NLĐ đã có ảnh mã QR nhận tiền (BANK_QR) hợp lệ."
                                            selectedWorker.isBorrowedId && !bankStatus.isSelfOwned ->
                                                "Cho phép chuyển khoản qua STK người thân/chủ CCCD; QLDA cần tải kèm ảnh chứng minh mối quan hệ."
                                            else ->
                                                "Tài khoản ngân hàng chính chủ đủ điều kiện nhận chuyển khoản."
                                        }
                                    Text(
                                        text = detailText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bankColor
                                    )
                                    if (!bankStatus.institutionName.isNullOrBlank()) {
                                        Text(
                                            text = "Ngân hàng: ${bankStatus.institutionName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (!bankStatus.accountHolderName.isNullOrBlank() || !bankStatus.accountNumberDisplay.isNullOrBlank()) {
                                        Text(
                                            text = "Chủ TK: ${bankStatus.accountHolderName.orEmpty()} · Số TK: ${bankStatus.accountNumberDisplay.orEmpty()}",
                                            style = MaterialTheme.typography.bodySmall.tabularNums()
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedWorker != null && (paymentMethod == "BANK_TRANSFER" || bankStatus?.canUseBankTransfer != true)) {
                            SalaryAdvanceQuickBankPanel(
                                workerEntryId = selectedWorker.workerEntryId,
                                workerDisplayName = selectedWorker.displayName,
                                initialBankId = selectedWorker.bankAccount?.bankId,
                                initialAccountNumber = selectedWorker.bankAccount?.accountNumber,
                                initialAccountHolder = selectedWorker.bankAccount?.accountHolderName ?: selectedWorker.displayName,
                                autoHighlight = paymentMethod == "BANK_TRANSFER" && bankStatus?.canUseBankTransfer == false,
                                bankCatalog = quickBankCatalog,
                                bankCatalogLoading = quickBankCatalogLoading,
                                saving = quickBankSaving,
                                bankError = quickBankError,
                                qrUploading = quickQrUploading,
                                qrError = quickQrError,
                                successMessage = quickBankSuccess,
                                enabled = !submitting,
                                onLoadCatalog = onLoadQuickBankCatalog,
                                onClearFeedback = onClearQuickBankFeedback,
                                onSaveBankAccount = onSaveQuickBankAccount,
                                onUploadBankQr = onUploadQuickBankQr
                            )
                        }

                        if (paymentMethod == "CASH" && selectedWorker != null) {
                            if (!selectedWorker.hasPortrait) {
                                SalaryAdvanceQuickPortraitUploadBox(
                                    workerEntryId = selectedWorker.workerEntryId,
                                    workerDisplayName = selectedWorker.displayName,
                                    isDetailMode = false,
                                    uploading = quickPortraitUploading,
                                    errorMessage = quickPortraitError,
                                    enabled = !submitting,
                                    onUploadPortrait = onUploadQuickPortrait
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SemanticColors.SuccessBg,
                                    border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salary_advance_create_has_portrait_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = SemanticColors.SuccessText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Hồ sơ NLĐ đã có ảnh chân dung chuẩn — sẵn sàng đối chiếu ứng lương tiền mặt.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.SuccessText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Số tiền ứng nguyên dương (VND)
                    OutlinedTextField(
                        value = amountRaw,
                        onValueChange = { raw ->
                            onAmountChange(raw.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == ' ' }.take(24))
                        },
                        label = { Text("Số tiền ứng (VND) *") },
                        textStyle = MaterialTheme.typography.bodyMedium.tabularNums(),
                        supportingText = if (parsedAmountVnd != null) {
                            {
                                Text(
                                    text = "Sẽ gửi: ${SalaryAdvanceContract.formatVndAmount(parsedAmountVnd)}",
                                    style = MaterialTheme.typography.bodySmall.tabularNums()
                                )
                            }
                        } else null,
                        singleLine = true,
                        enabled = !submitting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .keepFocusedFieldVisibleAboveKeyboard()
                            .testTag("salary_advance_amount_input")
                    )

                    // 6. Nội dung đề nghị (tùy chọn)
                    OutlinedTextField(
                        value = initialContent,
                        onValueChange = { onInitialContentChange(sanitizeMultiLineInput(it, 2000)) },
                        label = { Text("Nội dung đề nghị (tùy chọn)") },
                        placeholder = { Text("Nhập lý do hoặc ghi chú nếu cần (không bắt buộc)…") },
                        enabled = !submitting,
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .keepFocusedFieldVisibleAboveKeyboard()
                            .testTag("salary_advance_content_input")
                    )

                    if (!createError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_create_error")
                        ) {
                            Text(
                                text = createError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = SemanticColors.HairlineDivider
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (renderInDialog) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !submitting,
                            modifier = Modifier.testTag("salary_advance_cancel_button")
                        ) {
                            Text("Đóng")
                        }
                        Button(
                            onClick = {
                                HrpHaptics.tick(haptic)
                                onSubmit()
                            },
                            enabled = !submitting && !isSubmitLockedByServerEligibility,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("salary_advance_submit_button")
                        ) {
                            if (submitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Đang gửi…", maxLines = 1)
                            } else {
                                Text(
                                    text = "Gửi yêu cầu ứng lương",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            HrpHaptics.tick(haptic)
                            onSubmit()
                        },
                        enabled = !submitting && !isSubmitLockedByServerEligibility,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("salary_advance_submit_button")
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đang gửi…", maxLines = 1)
                        } else {
                            Text(
                                text = "Gửi yêu cầu ứng lương",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (renderInDialog) {
        Dialog(
            onDismissRequest = { if (!submitting) onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            dialogBody()
        }
    } else {
        dialogBody()
    }
}

@Composable
private fun SalaryAdvanceRequestListTabContent(
    context: SalaryAdvanceActorContext,
    activeQueue: String = "PM",
    requests: List<SalaryAdvanceRequestSummary>,
    loading: Boolean,
    loadingMore: Boolean,
    error: String?,
    hasMore: Boolean,
    projectFilter: String,
    stateFilter: String,
    evidenceFilter: String,
    creatorFilter: String = "ALL",
    searchQuery: String,
    completionFilter: SalaryAdvanceCompletionFilter = SalaryAdvanceCompletionFilter.PENDING,
    onCompletionFilterChange: (SalaryAdvanceCompletionFilter) -> Unit = {},
    onProjectFilterChange: (String) -> Unit,
    onStateFilterChange: (String) -> Unit,
    onEvidenceFilterChange: (String) -> Unit,
    onCreatorFilterChange: (String) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenRequestDetail: (String) -> Unit,
    onSwitchToCreate: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val activeProjects = remember(context, activeQueue) {
        SalaryAdvanceContract.projectsForQueue(context, activeQueue)
    }
    val canCreateRequest = remember(context) {
        SalaryAdvanceContract.canShowPmSalaryAdvanceEntry(context)
    }
    val requestCreators = remember(context) { context.requestCreators }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val activeFilterCount = remember(projectFilter, stateFilter, evidenceFilter, creatorFilter) {
        var count = 0
        if (projectFilter != "ALL") count++
        if (stateFilter != "ALL") count++
        if (evidenceFilter != "ALL") count++
        if (creatorFilter != "ALL") count++
        count
    }
    val allProjectsPlaceholder = if (activeQueue == "PM") "Tất cả dự án quản lý" else "Tất cả dự án"
    val selectedProjectLabel = remember(activeProjects, projectFilter, allProjectsPlaceholder) {
        if (projectFilter == "ALL") {
            allProjectsPlaceholder
        } else {
            activeProjects.firstOrNull { it.projectId == projectFilter }?.displayName ?: allProjectsPlaceholder
        }
    }
    val selectedCreatorLabel = remember(requestCreators, creatorFilter) {
        if (creatorFilter == "ALL") {
            "Tất cả người tạo"
        } else {
            requestCreators.firstOrNull { it.userId == creatorFilter }?.displayName ?: "Tất cả người tạo"
        }
    }
    val roleMode = remember(activeQueue, context) {
        SalaryAdvanceContract.resolveSalaryAdvanceQueueRoleMode(
            activeQueue = activeQueue,
            isDisbursingAccountant = context.isDisbursingAccountant,
            isProjectAccountant = context.isProjectAccountant
        )
    }
    val completionCopy = remember(roleMode) {
        SalaryAdvanceContract.getSalaryAdvanceCompletionFilterCopy(roleMode)
    }
    val completionResult = remember(requests, completionFilter, roleMode, stateFilter, evidenceFilter, searchQuery) {
        SalaryAdvanceContract.filterSalaryAdvanceRequestsByCompletion(
            requests = requests,
            completionFilter = completionFilter,
            roleMode = roleMode,
            requestStateFilter = stateFilter,
            evidenceStateFilter = evidenceFilter,
            appliedSearch = searchQuery
        )
    }
    val visibleRequests = completionResult.visibleRequests

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("salary_advance_request_list_scroll"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface(cornerRadius = 14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("salary_advance_completion_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HrpTonalChip(
                            label = "${completionCopy.pendingLabel} (${completionResult.pendingCount})",
                            selected = completionFilter == SalaryAdvanceCompletionFilter.PENDING,
                            onClick = { onCompletionFilterChange(SalaryAdvanceCompletionFilter.PENDING) },
                            testTag = "salary_advance_completion_filter_PENDING"
                        )
                        HrpTonalChip(
                            label = "${completionCopy.completedLabel} (${completionResult.completedCount})",
                            selected = completionFilter == SalaryAdvanceCompletionFilter.COMPLETED,
                            onClick = { onCompletionFilterChange(SalaryAdvanceCompletionFilter.COMPLETED) },
                            testTag = "salary_advance_completion_filter_COMPLETED"
                        )
                        HrpTonalChip(
                            label = "${completionCopy.allLabel} (${requests.size})",
                            selected = completionFilter == SalaryAdvanceCompletionFilter.ALL,
                            onClick = { onCompletionFilterChange(SalaryAdvanceCompletionFilter.ALL) },
                            testTag = "salary_advance_completion_filter_ALL"
                        )
                    }
                    if (completionFilter == SalaryAdvanceCompletionFilter.PENDING && completionResult.autoHidingCompleted) {
                        Text(
                            text = completionCopy.pendingHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("salary_advance_completion_filter_hint")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { onSearchChange(sanitizeSingleLineInput(it, 120)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Xóa tìm kiếm", modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else null,
                            placeholder = {
                                Text(
                                    text = "Nhập tên hoặc mã NLĐ…",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("salary_advance_list_search_input")
                        )

                        OutlinedButton(
                            onClick = {
                                HrpHaptics.tick(haptic)
                                filtersExpanded = !filtersExpanded
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            colors = if (filtersExpanded || activeFilterCount > 0) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                            modifier = Modifier.testTag("salary_advance_list_toggle_filter_button")
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (activeFilterCount > 0) "Lọc ($activeFilterCount)" else "Bộ lọc",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (requestCreators.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("salary_advance_list_creator_chips"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Người tạo:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            HrpTonalChip(
                                label = "Tất cả",
                                selected = creatorFilter == "ALL",
                                onClick = { onCreatorFilterChange("ALL") },
                                testTag = "salary_advance_list_creator_chip_ALL"
                            )
                            requestCreators.forEach { creator ->
                                HrpTonalChip(
                                    label = creator.displayName,
                                    selected = creatorFilter == creator.userId,
                                    onClick = { onCreatorFilterChange(creator.userId) },
                                    testTag = "salary_advance_list_creator_chip_${creator.userId}"
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = filtersExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KeyedSelectDropdownField(
                                label = "Dự án",
                                selectedLabel = selectedProjectLabel,
                                placeholder = "Tất cả dự án quản lý",
                                options = buildList {
                                    add(DropdownOptionItem(id = "ALL", label = "Tất cả dự án quản lý"))
                                    activeProjects.forEach { proj ->
                                        add(DropdownOptionItem(id = proj.projectId, label = proj.displayName))
                                    }
                                },
                                enabled = !loading,
                                onSelect = { onProjectFilterChange(it.id) },
                                testTag = "salary_advance_list_project_filter"
                            )

                            if (requestCreators.isNotEmpty()) {
                                KeyedSelectDropdownField(
                                    label = "Người tạo",
                                    selectedLabel = selectedCreatorLabel,
                                    placeholder = "Tất cả người tạo",
                                    options = buildList {
                                        add(DropdownOptionItem(id = "ALL", label = "Tất cả người tạo"))
                                        requestCreators.forEach { creator ->
                                            add(DropdownOptionItem(id = creator.userId, label = creator.displayName))
                                        }
                                    },
                                    enabled = !loading,
                                    onSelect = { onCreatorFilterChange(it.id) },
                                    testTag = "salary_advance_list_creator_filter"
                                )
                            }

                            Text(
                                text = "Trạng thái yêu cầu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SalaryAdvanceContract.REQUEST_STATE_FILTER_OPTIONS.forEach { (key, label) ->
                                    HrpTonalChip(
                                        label = label,
                                        selected = stateFilter == key,
                                        onClick = { onStateFilterChange(key) },
                                        testTag = "salary_advance_list_state_filter_$key"
                                    )
                                }
                            }

                            Text(
                                text = "Trạng thái chứng từ đối chiếu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SalaryAdvanceContract.EVIDENCE_REVIEW_STATE_FILTER_OPTIONS.forEach { (key, label) ->
                                    HrpTonalChip(
                                        label = label,
                                        selected = evidenceFilter == key,
                                        onClick = { onEvidenceFilterChange(key) },
                                        testTag = "salary_advance_list_evidence_filter_$key"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (loading && requests.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HrpSkeletonCard(lines = 3)
                    HrpSkeletonCard(lines = 3)
                }
            }
        } else if (!error.isNullOrBlank() && requests.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salary_advance_list_error")
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else if (visibleRequests.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .testTag("salary_advance_list_empty")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (completionFilter == SalaryAdvanceCompletionFilter.PENDING && completionResult.completedCount > 0) {
                                "Không còn đơn chờ xử lý trong danh sách hiện tại (${completionResult.completedCount} đơn đã xong)."
                            } else {
                                "Chưa có yêu cầu ứng lương nào khớp bộ lọc."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (completionFilter == SalaryAdvanceCompletionFilter.PENDING && completionResult.completedCount > 0) {
                            OutlinedButton(
                                onClick = { onCompletionFilterChange(SalaryAdvanceCompletionFilter.COMPLETED) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("salary_advance_view_completed_shortcut")
                            ) {
                                Text("Xem ${completionCopy.completedLabel} (${completionResult.completedCount})")
                            }
                        } else if (canCreateRequest) {
                            Text(
                                text = "Bạn có thể chuyển sang tab «Tạo yêu cầu» để gửi đề nghị ứng lương cho NLĐ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onSwitchToCreate,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tạo yêu cầu ứng lương mới")
                            }
                        }
                    }
                }
            }
        } else {
            items(visibleRequests, key = { it.requestId }) { item ->
                val attention = SalaryAdvanceContract.evaluateRequestAttention(item)
                val reqStateColor = when (item.requestState.uppercase(Locale.ROOT)) {
                    "APPROVED" -> SemanticColors.SuccessLight
                    "REJECTED", "WITHDRAWN" -> MaterialTheme.colorScheme.error
                    "NEEDS_INFO" -> SemanticColors.WarningLight
                    else -> MaterialTheme.colorScheme.primary
                }
                val evStateColor = when (item.evidenceReviewState.uppercase(Locale.ROOT)) {
                    "REVIEWED" -> SemanticColors.SuccessLight
                    "RETAKE_REQUIRED" -> MaterialTheme.colorScheme.error
                    "PENDING_REVIEW" -> SemanticColors.WarningLight
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .then(
                            if (attention.needsPmAttention) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = SemanticColors.WarningLight,
                                    shape = RoundedCornerShape(HrpDesignTokens.RadiusCard)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            HrpHaptics.tick(haptic)
                            onOpenRequestDetail(item.requestId)
                        }
                        .testTag("salary_advance_request_card_${item.requestId}")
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
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HrpInitialsAvatar(
                                    fullName = item.workerDisplayName,
                                    size = 38.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.workerDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.workerEmployeeCode} · ${item.projectDisplayName}",
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = SalaryAdvanceContract.formatVndAmount(item.requestedAmountVnd),
                                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = SalaryAdvanceContract.paymentMethodLabel(item.paymentMethod),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!attention.pmAttentionReason.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SemanticColors.WarningLight.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚡ ${attention.pmAttentionReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.WarningLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        SalaryAdvanceContract.formatBorrowedIdBadge(item)?.let { badge ->
                            HrpStatusBadge(
                                text = badge,
                                containerColor = SemanticColors.WarningBg,
                                contentColor = SemanticColors.WarningText
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HrpStatusBadge(
                                    text = SalaryAdvanceContract.requestStateShortLabel(item.requestState),
                                    tint = reqStateColor
                                )
                                HrpStatusBadge(
                                    text = SalaryAdvanceContract.evidenceReviewStateShortLabel(item.evidenceReviewState),
                                    tint = evStateColor
                                )
                                if (SalaryAdvanceContract.isSalaryAdvanceRequestMissingBill(item)) {
                                    HrpStatusBadge(
                                        text = "Thiếu ảnh bill",
                                        containerColor = SemanticColors.WarningBg,
                                        contentColor = SemanticColors.WarningText
                                    )
                                }
                            }

                            Text(
                                text = SalaryAdvanceContract.formatDateTimeVi(item.lastActivityAt.ifBlank { item.createdAt }),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (hasMore) {
                item {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !loadingMore,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_list_load_more_button")
                    ) {
                        Text(if (loadingMore) "Đang tải thêm…" else "Tải thêm yêu cầu ứng lương")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalaryAdvanceRequestDetailTabContent(
    serverUrl: String,
    detail: SalaryAdvanceRequestDetail?,
    loading: Boolean,
    error: String?,
    conflictBanner: String?,
    selectedEvidenceVersion: Int?,
    messageDraft: String,
    messageSubmitting: Boolean,
    actionNoteDraft: String,
    actionSubmitting: Boolean,
    evidenceReviewSubmitting: Boolean = false,
    evidenceCaptionDraft: String,
    evidenceUploading: Boolean,
    evidenceUploadProgress: Pair<Int, Int>? = null,
    evidenceError: String?,
    onBackToList: () -> Unit,
    onRefresh: () -> Unit,
    onOpenWorkerHistory: (String) -> Unit,
    onSelectEvidenceVersion: (Int?) -> Unit,
    onMessageDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onActionNoteDraftChange: (String) -> Unit,
    onSubmitTransitionAction: (String) -> Unit,
    onSubmitTransitionActionWithNote: (action: String, note: String?) -> Unit = { action, note ->
        if (note != null) onActionNoteDraftChange(note)
        onSubmitTransitionAction(action)
    },
    onSubmitTransitionActionWithEvidence: (action: String, note: String?, uris: List<Uri>, alsoConfirmDisbursed: Boolean) -> Unit = { action, note, _, _ ->
        onSubmitTransitionActionWithNote(action, note)
    },
    isDisbursingAccountant: Boolean = false,
    viewerContext: SalaryAdvanceActorContext? = null,
    detailPortraitUploading: Boolean = false,
    detailPortraitError: String? = null,
    onUploadDetailPortrait: (entryId: String, uri: Uri) -> Unit = { _, _ -> },
    onSubmitEvidenceReview: (decision: String, note: String?) -> Unit = { _, _ -> },
    onEvidenceCaptionChange: (String) -> Unit,
    onUploadEvidenceUri: (Uri) -> Unit,
    onUploadEvidenceUris: (List<Uri>) -> Unit = { uris -> uris.firstOrNull()?.let(onUploadEvidenceUri) },
    quickBankCatalog: List<CatalogBankOption> = emptyList(),
    quickBankCatalogLoading: Boolean = false,
    quickBankSaving: Boolean = false,
    quickBankError: String? = null,
    quickQrUploading: Boolean = false,
    quickQrError: String? = null,
    quickBankSuccess: String? = null,
    onLoadQuickBankCatalog: () -> Unit = {},
    onClearQuickBankFeedback: () -> Unit = {},
    onSaveQuickBankAccount: (entryId: String, bankId: String, customBankName: String, accountNumber: String, accountHolderName: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUploadQuickBankQr: (entryId: String, uri: Uri, onSuccess: () -> Unit) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    var cameraTempUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogCameraTempUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogEvidenceUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var approveConfirmDisbursedChecked by remember { mutableStateOf(false) }
    var confirmDisbursedChecked by remember { mutableStateOf(true) }
    var localCameraError by remember { mutableStateOf<String?>(null) }
    var showConfirmDisbursedDialog by remember { mutableStateOf(false) }
    var confirmDisbursedNote by remember { mutableStateOf("") }
    var showRejectDialog by remember { mutableStateOf(false) }
    var showApproveDialog by remember { mutableStateOf(false) }
    var approveNoteInput by remember { mutableStateOf("") }
    var pendingNoteAction by remember { mutableStateOf<String?>(null) } // "REQUEST_INFO"
    var pendingNoteActionInput by remember { mutableStateOf("") }
    var localPendingNoteActionError by remember { mutableStateOf<String?>(null) }
    var evidenceReviewNoteDraft by remember { mutableStateOf("") }
    var localEvidenceReviewError by remember { mutableStateOf<String?>(null) }
    var rejectReasonInput by remember { mutableStateOf("") }
    var localRejectError by remember { mutableStateOf<String?>(null) }
    var salaryAdvanceLightboxTarget by remember { mutableStateOf<HrpLightboxImageTarget?>(null) }

    val dialogMultiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val remaining = (SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH - dialogEvidenceUris.size).coerceAtLeast(0)
            dialogEvidenceUris = (dialogEvidenceUris + uris.take(remaining)).distinct()
        }
    }

    val dialogTakePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val savedUriStr = dialogCameraTempUriString
        dialogCameraTempUriString = null
        if (success && !savedUriStr.isNullOrBlank()) {
            val parsed = Uri.parse(savedUriStr)
            if (dialogEvidenceUris.size < SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH) {
                dialogEvidenceUris = (dialogEvidenceUris + parsed).distinct()
            }
        }
    }

    val launchDialogCameraCapture: () -> Unit = {
        runCatching {
            val captureDir = File(context.cacheDir, "worker_captures").apply { mkdirs() }
            val photoFile = File(captureDir, "sa_disb_evidence_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            dialogCameraTempUriString = uri.toString()
            dialogTakePictureLauncher.launch(uri)
        }.onFailure { err ->
            localCameraError = "Không thể mở máy ảnh: ${err.message.orEmpty()}"
        }
    }

    val dialogCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchDialogCameraCapture()
        } else {
            localCameraError = "Vui lòng cấp quyền Máy ảnh (Camera) để chụp Bill CK / Phiếu chi."
        }
    }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            localCameraError = null
            onUploadEvidenceUris(uris)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val savedUriStr = cameraTempUriString
        cameraTempUriString = null
        if (success && !savedUriStr.isNullOrBlank()) {
            localCameraError = null
            onUploadEvidenceUri(Uri.parse(savedUriStr))
        }
    }

    val launchCameraCapture: () -> Unit = {
        runCatching {
            localCameraError = null
            val captureDir = File(context.cacheDir, "worker_captures").apply { mkdirs() }
            val photoFile = File(captureDir, "sa_evidence_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            cameraTempUriString = uri.toString()
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            localCameraError = "Không thể mở máy ảnh: ${err.message.orEmpty()}"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchCameraCapture()
        } else {
            localCameraError = "Vui lòng cấp quyền Máy ảnh (Camera) để chụp ảnh NLĐ nhận tiền."
        }
    }

    val anyBusy = messageSubmitting || actionSubmitting || evidenceReviewSubmitting || evidenceUploading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("salary_advance_detail_scroll"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Thanh điều hướng gọn quay lại danh sách yêu cầu + mã phiếu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBackToList,
                enabled = !anyBusy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("salary_advance_detail_back_to_list_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Danh sách yêu cầu", style = MaterialTheme.typography.labelMedium)
            }

            if (detail != null) {
                Text(
                    text = "#${detail.request.requestId.take(8)} · v${detail.request.version}",
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (!conflictBanner.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SemanticColors.WarningLight.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SemanticColors.WarningLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_advance_detail_conflict_banner")
            ) {
                Text(
                    text = conflictBanner,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.WarningLight,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (!error.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_advance_detail_error_banner")
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (loading && detail == null) {
            HrpSkeletonCard(lines = 4)
            HrpSkeletonCard(lines = 3)
        } else if (detail != null) {
            val req = detail.request
            val summary30d = detail.workerAdvance30dSummary
            val attention = SalaryAdvanceContract.evaluateRequestAttention(req)
            val reqStateColor = when (req.requestState.uppercase(Locale.ROOT)) {
                "APPROVED" -> SemanticColors.SuccessLight
                "REJECTED", "WITHDRAWN" -> MaterialTheme.colorScheme.error
                "NEEDS_INFO" -> SemanticColors.WarningLight
                else -> MaterialTheme.colorScheme.primary
            }
            val evStateColor = when (req.evidenceReviewState.uppercase(Locale.ROOT)) {
                "REVIEWED" -> SemanticColors.SuccessLight
                "RETAKE_REQUIRED" -> MaterialTheme.colorScheme.error
                "PENDING_REVIEW" -> SemanticColors.WarningLight
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            // 1. Thẻ thông tin tổng quan yêu cầu & NLĐ (hrpCardSurface + HrpInitialsAvatar + HrpStatusBadge + tabularNums)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .testTag("salary_advance_detail_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Dòng 1: Avatar + Tên NLĐ + Mã NLĐ và các badge trạng thái chuẩn HrpStatusBadge
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HrpInitialsAvatar(
                                fullName = req.workerDisplayName,
                                size = 40.dp
                            )
                            Text(
                                text = req.workerDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = req.workerEmployeeCode,
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HrpStatusBadge(
                                text = SalaryAdvanceContract.requestStateShortLabel(req.requestState),
                                tint = reqStateColor
                            )
                            HrpStatusBadge(
                                text = SalaryAdvanceContract.evidenceReviewStateShortLabel(req.evidenceReviewState),
                                tint = evStateColor
                            )
                            SalaryAdvanceContract.formatBorrowedIdBadge(req)?.let { badge ->
                                HrpStatusBadge(
                                    text = badge,
                                    containerColor = SemanticColors.WarningBg,
                                    contentColor = SemanticColors.WarningText
                                )
                            }
                        }
                    }

                    SalaryAdvanceContract.formatBorrowedIdReminder(req)?.let { reminder ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SemanticColors.WarningBg,
                            border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_detail_borrowed_id_banner")
                        ) {
                            Text(
                                text = reminder,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.WarningText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!attention.pmAttentionReason.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SemanticColors.WarningLight.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚡ ${attention.pmAttentionReason}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.WarningLight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Khối nổi bật: Số tiền đề nghị + phương thức + nội dung đề nghị
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(
                                cornerRadius = 12.dp,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Số tiền đề nghị",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = SalaryAdvanceContract.paymentMethodLabel(req.paymentMethod),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = SalaryAdvanceContract.formatVndAmount(req.requestedAmountVnd),
                                style = MaterialTheme.typography.titleLarge.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (req.initialContent.isNotBlank()) {
                                Text(
                                    text = "Lý do: ${req.initialContent}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    req.paymentDestinationSnapshot?.let { snap ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (req.isBorrowedId) {
                                        "Tài khoản ngân hàng nhận chuyển khoản (Mượn CCCD · STK người thân/chủ CCCD)"
                                    } else {
                                        "Tài khoản nhận: ${snap.institutionName}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (req.isBorrowedId) {
                                    Text(
                                        text = "Ngân hàng: ${snap.institutionName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${snap.accountHolderName} · ${snap.accountNumberMasked}",
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val bankQr = req.workerBankQr
                    if (bankQr != null || req.paymentMethod.equals("BANK_TRANSFER", ignoreCase = true)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                                .testTag("salary_advance_worker_bank_qr_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (bankQr != null) {
                                    val bankQrUrl = "${serverUrl.trimEnd('/')}${
                                        SalaryAdvanceContract.buildWorkerBankQrPreviewPath(
                                            requestId = req.requestId,
                                            documentId = bankQr.documentId
                                        )
                                    }"
                                    AsyncImage(
                                        model = bankQrUrl,
                                        contentDescription = "Ảnh mã QR nhận tiền",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .clickable {
                                                salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                    imageUrl = bankQrUrl,
                                                    title = "Ảnh mã QR nhận tiền — ${req.workerDisplayName}"
                                                )
                                            }
                                            .testTag("salary_advance_worker_bank_qr_preview")
                                    )
                                    Text(
                                        text = "Phiên bản v${bankQr.version} · ${SalaryAdvanceContract.formatFileSizeBytes(bankQr.sizeBytes)} · Nhấn vào ảnh để phóng to",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "Hồ sơ NLĐ hiện chưa có ảnh mã QR nhận tiền.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (req.paymentMethod.equals("BANK_TRANSFER", ignoreCase = true) && req.requestState in setOf("OPEN", "NEEDS_INFO")) {
                        SalaryAdvanceQuickBankPanel(
                            workerEntryId = req.workerEntryId,
                            workerDisplayName = req.workerDisplayName,
                            initialBankId = req.paymentDestinationSnapshot?.bankId,
                            initialAccountNumber = req.paymentDestinationSnapshot?.accountNumber,
                            initialAccountHolder = req.paymentDestinationSnapshot?.accountHolderName ?: req.workerDisplayName,
                            autoHighlight = req.paymentDestinationSnapshot == null && req.workerBankQr == null,
                            bankCatalog = quickBankCatalog,
                            bankCatalogLoading = quickBankCatalogLoading,
                            saving = quickBankSaving,
                            bankError = quickBankError,
                            qrUploading = quickQrUploading,
                            qrError = quickQrError,
                            successMessage = quickBankSuccess,
                            enabled = !anyBusy,
                            onLoadCatalog = onLoadQuickBankCatalog,
                            onClearFeedback = onClearQuickBankFeedback,
                            onSaveBankAccount = { entryId, bankId, customName, accNum, holder, onOk ->
                                onSaveQuickBankAccount(entryId, bankId, customName, accNum, holder) {
                                    onOk()
                                    onRefresh()
                                }
                            },
                            onUploadBankQr = { entryId, uri, onOk ->
                                onUploadQuickBankQr(entryId, uri) {
                                    onOk()
                                    onRefresh()
                                }
                            }
                        )
                    }

                    val accountantBills = remember(detail) {
                        SalaryAdvanceContract.extractSingleDisbursementAccountantBills(detail)
                    }
                    val qldaHandoverItems = remember(detail) {
                        SalaryAdvanceContract.extractQldaHandoverEvidenceItems(detail)
                    }
                    val isPureQldaViewer = remember(viewerContext, req) {
                        SalaryAdvanceContract.isPureQldaViewer(viewerContext, req)
                    }
                    val batchBadge = req.disbursementBatch
                    val showTopDisbursedCard =
                        !req.disbursedAt.isNullOrBlank() || batchBadge != null || accountantBills.isNotEmpty()
                    val showDisburserTopAddBill =
                        isDisbursingAccountant &&
                            !isPureQldaViewer &&
                            !req.disbursedAt.isNullOrBlank() &&
                            req.allowedActions.canUploadEvidence

                    if (showTopDisbursedCard) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SemanticColors.SuccessBg,
                            border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_disbursed_info_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isPureQldaViewer) "Kế toán đã chi tiền" else "Đã xác nhận chi tiền",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.SuccessText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (SalaryAdvanceContract.isSalaryAdvanceRequestMissingBill(req)) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        HrpStatusBadge(
                                            text = "Thiếu ảnh bill",
                                            containerColor = SemanticColors.WarningBg,
                                            contentColor = SemanticColors.WarningText
                                        )
                                    }
                                    if (showDisburserTopAddBill) {
                                        OutlinedButton(
                                            onClick = {
                                                multiImagePickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !anyBusy,
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("salary_advance_top_add_bill_button")
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (evidenceUploading) "Đang tải…" else "Thêm ảnh bill",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                if (!req.disbursedAt.isNullOrBlank()) {
                                    Text(
                                        text = "Người chi: ${SalaryAdvanceContract.resolveActorDisplayName(req.disbursedByDisplayName)} · Lúc: ${SalaryAdvanceContract.formatDateTimeVi(req.disbursedAt)}",
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        color = SemanticColors.TextPrimary
                                    )
                                }
                                if (!req.disbursedNote.isNullOrBlank()) {
                                    Text(
                                        text = "Ghi chú chi tiền: ${req.disbursedNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary
                                    )
                                }
                                if (batchBadge != null) {
                                    Text(
                                        text = "Đợt chi gộp ${batchBadge.batchCode} · ${batchBadge.requestCount} đơn · ${SalaryAdvanceContract.formatVndAmount(batchBadge.totalAmountVnd)} · Người nhận: ${batchBadge.recipientDisplayName}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = SemanticColors.TextPrimary,
                                        modifier = Modifier.testTag("salary_advance_detail_batch_info")
                                    )
                                }

                                val ktBillsTitle = if (isPureQldaViewer) {
                                    "Bill Kế toán chuyển tiền cho bạn"
                                } else {
                                    "Chứng từ Kế toán chi tiền (KT → QLDA)"
                                }
                                val hasBatchBills = batchBadge != null && batchBadge.hasBill
                                if (accountantBills.isNotEmpty() || hasBatchBills) {
                                    HorizontalDivider(color = SemanticColors.SuccessBorder.copy(alpha = 0.6f))
                                    Text(
                                        text = ktBillsTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.TextPrimary,
                                        modifier = Modifier.testTag("salary_advance_kt_bills_title")
                                    )
                                    val combinedThumbItems = buildList<Pair<String, String>> {
                                        if (batchBadge != null && batchBadge.hasBill) {
                                            if (batchBadge.bills.isNotEmpty()) {
                                                batchBadge.bills.forEach { b ->
                                                    val path = SalaryAdvanceContract.buildDisbursementBatchBillPath(
                                                        batchId = batchBadge.batchId,
                                                        billId = b.billId,
                                                        cacheBust = b.uploadedAt
                                                    )
                                                    add("${serverUrl.trimEnd('/')}$path" to "Bill đợt chi ${batchBadge.batchCode}")
                                                }
                                            } else {
                                                val path = SalaryAdvanceContract.buildDisbursementBatchBillPath(
                                                    batchId = batchBadge.batchId,
                                                    billId = null,
                                                    cacheBust = batchBadge.disbursedAt
                                                )
                                                add("${serverUrl.trimEnd('/')}$path" to "Bill đợt chi ${batchBadge.batchCode}")
                                            }
                                        }
                                        accountantBills.reversed().forEach { bill ->
                                            add("${serverUrl.trimEnd('/')}${bill.previewPath}" to ktBillsTitle)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("salary_advance_kt_bills_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        combinedThumbItems.forEachIndexed { idx, (thumbUrl, titlePrefix) ->
                                            val imgLabel = "Ảnh #${idx + 1}"
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .width(110.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .clickable {
                                                        salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                            imageUrl = thumbUrl,
                                                            title = "$titlePrefix — $imgLabel"
                                                        )
                                                    }
                                                    .padding(6.dp)
                                                    .testTag("salary_advance_kt_bill_thumb_${idx + 1}")
                                            ) {
                                                AsyncImage(
                                                    model = thumbUrl,
                                                    contentDescription = "$titlePrefix $imgLabel",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(84.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                                )
                                                Text(
                                                    text = imgLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SemanticColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                if (showDisburserTopAddBill && evidenceUploading) {
                                    val progressLabel = if (evidenceUploadProgress != null && evidenceUploadProgress.second > 0) {
                                        "Đang tải ảnh bill ${evidenceUploadProgress.first}/${evidenceUploadProgress.second}…"
                                    } else {
                                        "Đang tải ảnh bill lên máy chủ…"
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.testTag("salary_advance_top_bill_uploading")
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Text(progressLabel, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // Lưới thông tin 2 cột gọn gàng
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dự án",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = req.projectDisplayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kế toán phụ trách",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = SalaryAdvanceContract.resolveActorDisplayName(
                                        req.currentProjectAccountant?.displayName,
                                        "Chưa gán KT"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ngày vào làm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = SalaryAdvanceContract.formatWorkDateVi(req.workerFirstWorkDate),
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Người tuyển",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = SalaryAdvanceContract.formatWorkerRecruiterLabel(
                                        recruiterDisplayName = req.workerRecruiterDisplayName,
                                        recruiterCode = req.workerRecruiterCode,
                                        providerType = req.workerProviderType
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!req.decisionNote.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 8.dp)
                        ) {
                            Text(
                                text = "Ghi chú Kế toán: ${req.decisionNote}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    if (!req.handledExternallyNote.isNullOrBlank()) {
                        Text(
                            text = "Xử lý ngoài BI: ${req.handledExternallyNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ứng 30 ngày gần nhất",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${summary30d?.totalCount ?: 0} lần · ${SalaryAdvanceContract.formatVndAmount(summary30d?.totalAmountVnd ?: "0")}",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenWorkerHistory(req.requestId) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("salary_advance_detail_open_history_button")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lịch sử", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 2a. Thao tác Kế toán / Duyệt chi (APPROVE, REQUEST_INFO, CONFIRM_DISBURSED, REJECT theo đúng quyền backend)
            if (
                req.allowedActions.canApprove ||
                req.allowedActions.canRequestInfo ||
                req.canConfirmDisbursed ||
                req.allowedActions.canReject
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .testTag("salary_advance_accountant_actions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Xác nhận chi tiền & Xử lý đơn",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (req.allowedActions.canApprove || req.allowedActions.canRequestInfo) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (req.allowedActions.canApprove) {
                                    Button(
                                        onClick = {
                                            approveNoteInput = ""
                                            approveConfirmDisbursedChecked = false
                                            dialogEvidenceUris = emptyList()
                                            showApproveDialog = true
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_approve_button")
                                    ) {
                                        Text(if (actionSubmitting) "Đang xử lý…" else "Chấp thuận")
                                    }
                                }
                                if (req.allowedActions.canRequestInfo) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingNoteActionInput = ""
                                            localPendingNoteActionError = null
                                            pendingNoteAction = "REQUEST_INFO"
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_request_info_button")
                                    ) {
                                        Text("Yêu cầu bổ sung")
                                    }
                                }
                            }
                        }
                        if (req.canConfirmDisbursed || req.allowedActions.canReject) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (req.canConfirmDisbursed) {
                                    Button(
                                        onClick = {
                                            confirmDisbursedNote = ""
                                            confirmDisbursedChecked = true
                                            dialogEvidenceUris = emptyList()
                                            showConfirmDisbursedDialog = true
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_confirm_disbursed_button")
                                    ) {
                                        Text(if (actionSubmitting) "Đang xử lý…" else "Xác nhận đã chi tiền")
                                    }
                                }
                                if (req.allowedActions.canReject) {
                                    val rejectLabel = if (req.requestState.equals("APPROVED", ignoreCase = true)) {
                                        "Hủy đơn"
                                    } else {
                                        "Từ chối"
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            rejectReasonInput = ""
                                            localRejectError = null
                                            showRejectDialog = true
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_reject_button")
                                    ) {
                                        Text(rejectLabel)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Thao tác phản hồi bổ sung thông tin (PROVIDE_INFO) hoặc Rút yêu cầu (WITHDRAW) của QLDA
            if (req.allowedActions.canProvideInfo || req.allowedActions.canWithdraw) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .testTag("salary_advance_detail_actions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Thao tác xử lý yêu cầu (QLDA)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = actionNoteDraft,
                            onValueChange = { onActionNoteDraftChange(sanitizeMultiLineInput(it, 2000)) },
                            label = {
                                Text(
                                    if (req.allowedActions.canProvideInfo) {
                                        "Nội dung bổ sung thông tin cho Kế toán (hoặc lý do rút yêu cầu, tùy chọn)"
                                    } else {
                                        "Ghi chú lý do rút yêu cầu (tùy chọn)"
                                    }
                                )
                            },
                            enabled = !anyBusy,
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .keepFocusedFieldVisibleAboveKeyboard()
                                .testTag("salary_advance_detail_action_note_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (req.allowedActions.canProvideInfo) {
                                Button(
                                    onClick = { onSubmitTransitionAction("PROVIDE_INFO") },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("salary_advance_action_provide_info_button")
                                ) {
                                    Text(if (actionSubmitting) "Đang gửi…" else "Gửi bổ sung thông tin")
                                }
                            }
                            if (req.allowedActions.canWithdraw) {
                                OutlinedButton(
                                    onClick = { onSubmitTransitionAction("WITHDRAW") },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("salary_advance_action_withdraw_button")
                                ) {
                                    Text("Rút yêu cầu")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Khung chứng từ Bước 2 (tách riêng ảnh QLDA giao/chuyển tiền cho NLĐ khỏi bill KT → QLDA ở trên)
            val accountantBillsForStage = remember(detail) {
                SalaryAdvanceContract.extractSingleDisbursementAccountantBills(detail)
            }
            val qldaHandoverItems = remember(detail) {
                SalaryAdvanceContract.extractQldaHandoverEvidenceItems(detail)
            }
            val isPureQldaViewer = remember(viewerContext, req) {
                SalaryAdvanceContract.isPureQldaViewer(viewerContext, req)
            }
            val isCashRequest = !req.paymentMethod.equals("BANK_TRANSFER", ignoreCase = true)
            val hideDuplicateBottomUpload =
                isDisbursingAccountant &&
                    !isPureQldaViewer &&
                    !req.disbursedAt.isNullOrBlank()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .testTag("salary_advance_detail_evidence_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val evidenceCardTitle = if (isPureQldaViewer) {
                        if (isCashRequest) "Gửi ảnh giao tiền mặt cho NLĐ" else "Gửi ảnh chuyển tiền cho NLĐ"
                    } else {
                        if (isCashRequest) "Chứng từ & Đối chiếu ảnh nhận tiền" else "Chứng từ & Đối chiếu chuyển khoản"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = evidenceCardTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        HrpStatusBadge(
                            text = if (isPureQldaViewer) {
                                SalaryAdvanceContract.qldaSimpleEvidenceStatusLabel(req.evidenceReviewState)
                            } else {
                                SalaryAdvanceContract.evidenceReviewStateShortLabel(req.evidenceReviewState)
                            },
                            tint = evStateColor
                        )
                    }

                    Text(
                        text = if (isPureQldaViewer) {
                            "Sau khi nhận tiền từ Kế toán và giao/chuyển cho NLĐ, chụp hoặc chọn ảnh gửi lên tại đây."
                        } else if (isCashRequest) {
                            "Đối chiếu ảnh chân dung hồ sơ gốc với ảnh QLDA giao tiền mặt cho NLĐ."
                        } else {
                            "Đối chiếu tài khoản thụ hưởng với chứng từ QLDA chuyển tiền cho NLĐ (tách riêng với bill KT → QLDA ở trên)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!req.currentEvidence?.reviewNote.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                        ) {
                            Text(
                                text = "Nhận xét đối chiếu của Kế toán: ${req.currentEvidence?.reviewNote}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (isPureQldaViewer) {
                        if (isCashRequest && req.workerPortrait == null && SalaryAdvanceContract.canUploadQuickDetailPortrait(viewerContext, req)) {
                            SalaryAdvanceQuickPortraitUploadBox(
                                workerEntryId = req.workerEntryId,
                                workerDisplayName = req.workerDisplayName,
                                isDetailMode = true,
                                uploading = detailPortraitUploading,
                                errorMessage = detailPortraitError,
                                enabled = !anyBusy,
                                onUploadPortrait = onUploadDetailPortrait
                            )
                        }
                        // Giao diện 2 bước tối giản cho QLDA: (1) Nút chụp/chọn ảnh lớn, (2) Lưới "Ảnh bạn đã gửi cho NLĐ"
                        if (req.allowedActions.canUploadEvidence) {
                            OutlinedTextField(
                                value = evidenceCaptionDraft,
                                onValueChange = { onEvidenceCaptionChange(sanitizeMultiLineInput(it, 1000)) },
                                label = { Text("Ghi chú ngắn (tùy chọn)") },
                                enabled = !anyBusy,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .keepFocusedFieldVisibleAboveKeyboard()
                                    .testTag("salary_advance_evidence_caption_input")
                            )
                            val effectiveEvidenceError = evidenceError?.takeIf { it.isNotBlank() } ?: localCameraError
                            if (!effectiveEvidenceError.isNullOrBlank()) {
                                Text(
                                    text = effectiveEvidenceError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("salary_advance_evidence_error")
                                )
                            }
                            if (evidenceUploading) {
                                val progressLabel = if (evidenceUploadProgress != null && evidenceUploadProgress.second > 0) {
                                    "Đang gửi ảnh ${evidenceUploadProgress.first}/${evidenceUploadProgress.second}…"
                                } else {
                                    "Đang gửi ảnh lên máy chủ…"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("salary_advance_evidence_uploading_indicator")
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(progressLabel, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) launchCameraCapture()
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("salary_advance_evidence_camera_button")
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chụp ảnh", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        multiImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("salary_advance_evidence_picker_button")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chọn ảnh (nhiều ảnh)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_qlda_simple_gallery"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ảnh bạn đã gửi cho NLĐ (${qldaHandoverItems.size} ảnh)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (qldaHandoverItems.isEmpty()) {
                                Text(
                                    text = "Bạn chưa gửi ảnh giao/chuyển tiền cho NLĐ. Hãy bấm «Chụp ảnh» hoặc «Chọn ảnh (nhiều ảnh)» ở trên để gửi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("salary_advance_no_evidence_text")
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    qldaHandoverItems.forEachIndexed { idx, item ->
                                        val imgUrl = "${serverUrl.trimEnd('/')}${item.previewPath}"
                                        val naturalLabel = "Ảnh #${idx + 1}"
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .width(126.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                                .clickable {
                                                    salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                        imageUrl = imgUrl,
                                                        title = "Ảnh bạn đã gửi — $naturalLabel"
                                                    )
                                                }
                                                .padding(6.dp)
                                                .testTag("salary_advance_qlda_photo_item_${idx + 1}")
                                        ) {
                                            AsyncImage(
                                                model = imgUrl,
                                                contentDescription = naturalLabel,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(100.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Text(
                                                text = naturalLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Giao diện đầy đủ cho Kế toán / Kế toán chi / Admin / BoD
                        if (isCashRequest) {
                            val portrait = req.workerPortrait
                            if (portrait != null) {
                                val portraitUrl = "${serverUrl.trimEnd('/')}${
                                    SalaryAdvanceContract.buildWorkerPortraitPreviewPath(
                                        requestId = req.requestId,
                                        expectedDocumentId = portrait.documentId
                                    )
                                }"
                                Text(
                                    text = "Ảnh chân dung hồ sơ NLĐ trong hệ thống:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                AsyncImage(
                                    model = portraitUrl,
                                    contentDescription = "Ảnh chân dung hồ sơ NLĐ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                        .clickable {
                                            salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                imageUrl = portraitUrl,
                                                title = "Ảnh chân dung NLĐ — ${req.workerDisplayName}"
                                            )
                                        }
                                        .testTag("salary_advance_worker_portrait_preview")
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "NLĐ hiện chưa có ảnh chân dung chuẩn trong hồ sơ hệ thống.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.WarningLight
                                    )
                                    if (SalaryAdvanceContract.canUploadQuickDetailPortrait(viewerContext, req)) {
                                        SalaryAdvanceQuickPortraitUploadBox(
                                            workerEntryId = req.workerEntryId,
                                            workerDisplayName = req.workerDisplayName,
                                            isDetailMode = true,
                                            uploading = detailPortraitUploading,
                                            errorMessage = detailPortraitError,
                                            enabled = !anyBusy,
                                            onUploadPortrait = onUploadDetailPortrait
                                        )
                                    }
                                }
                            }
                        }

                        if (qldaHandoverItems.isNotEmpty()) {
                            Text(
                                text = "Ảnh QLDA gửi giao/chuyển tiền cho NLĐ (${qldaHandoverItems.size} ảnh):",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qldaHandoverItems.forEachIndexed { idx, item ->
                                    val imgUrl = "${serverUrl.trimEnd('/')}${item.previewPath}"
                                    val naturalLabel = "Ảnh #${idx + 1}"
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .width(126.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                            .clickable {
                                                salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                    imageUrl = imgUrl,
                                                    title = "Ảnh QLDA gửi — $naturalLabel — ${req.workerDisplayName}"
                                                )
                                            }
                                            .padding(6.dp)
                                            .testTag("salary_advance_qlda_photo_item_${idx + 1}")
                                    ) {
                                        AsyncImage(
                                            model = imgUrl,
                                            contentDescription = naturalLabel,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = naturalLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.uploadedByDisplayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = if (isCashRequest) {
                                    "Chưa có ảnh QLDA giao tiền mặt cho NLĐ."
                                } else {
                                    "QLDA chưa gửi ảnh chuyển tiền cho NLĐ."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("salary_advance_no_evidence_text")
                            )
                            if (!isCashRequest && accountantBillsForStage.isNotEmpty()) {
                                val latestBill = accountantBillsForStage.first()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SemanticColors.InfoBg,
                                    border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salary_advance_kt_bill_hint_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Kế toán chi tiền đã đính kèm ${accountantBillsForStage.size} bill ở mục Chứng từ Kế toán chi tiền phía trên (nếu KT chuyển thẳng cho NLĐ thì đối chiếu trực tiếp bill đó).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.InfoText
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                salaryAdvanceLightboxTarget = HrpLightboxImageTarget(
                                                    imageUrl = "${serverUrl.trimEnd('/')}${latestBill.previewPath}",
                                                    title = "Chứng từ Kế toán chi tiền (Bill CK)"
                                                )
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("salary_advance_open_top_kt_bill_button")
                                        ) {
                                            Text("Xem bill Kế toán chi tiền")
                                        }
                                    }
                                }
                            }
                        }

                        // Khung đối chiếu chứng từ của Kế toán (theo cờ allowedActions.canReviewEvidence từ máy chủ)
                        if (req.allowedActions.canReviewEvidence && req.currentEvidence != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_evidence_review_section"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Đối chiếu chứng từ (Kế toán dự án)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = evidenceReviewNoteDraft,
                                    onValueChange = {
                                        localEvidenceReviewError = null
                                        evidenceReviewNoteDraft = sanitizeMultiLineInput(it, 1000)
                                    },
                                    label = { Text("Nhận xét đối chiếu / Lý do yêu cầu chụp lại (tùy chọn)") },
                                    enabled = !anyBusy,
                                    minLines = 2,
                                    maxLines = 4,
                                    isError = !localEvidenceReviewError.isNullOrBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .keepFocusedFieldVisibleAboveKeyboard()
                                        .testTag("salary_advance_evidence_review_note_input")
                                )
                                val reviewErr = localEvidenceReviewError ?: evidenceError?.takeIf { !req.allowedActions.canUploadEvidence }
                                if (!reviewErr.isNullOrBlank()) {
                                    Text(
                                        text = reviewErr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.testTag("salary_advance_evidence_review_error")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            localEvidenceReviewError = null
                                            val cleanNote = evidenceReviewNoteDraft.trim().ifEmpty { null }
                                            onSubmitEvidenceReview("REVIEWED", cleanNote)
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_evidence_review_approve_button")
                                    ) {
                                        Text(if (evidenceReviewSubmitting) "Đang lưu…" else "Đã đối chiếu")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            localEvidenceReviewError = null
                                            val cleanNote = evidenceReviewNoteDraft.trim().ifEmpty { null }
                                            onSubmitEvidenceReview("RETAKE_REQUIRED", cleanNote)
                                        },
                                        enabled = !anyBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("salary_advance_evidence_review_retake_button")
                                    ) {
                                        Text("Yêu cầu gửi lại ảnh")
                                    }
                                }
                            }
                        }

                        // Khung tải lên ảnh chứng từ ở dưới: ẨN khi Kế toán chi tiền xem đơn đã chi (đã có nút "Thêm ảnh bill" ở thẻ xanh phía trên)
                        if (req.allowedActions.canUploadEvidence && !hideDuplicateBottomUpload) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Text(
                                text = if (req.isBorrowedId || !isCashRequest) {
                                    "Tải lên ảnh Bill chuyển khoản / chứng từ (tùy chọn · JPEG/PNG ≤ 10MB · tối đa ${SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH} ảnh/lần gửi)"
                                } else {
                                    "Tải lên ảnh NLĐ nhận tiền mặt (JPEG/PNG ≤ 10MB · tối đa ${SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH} ảnh/lần gửi)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = evidenceCaptionDraft,
                                onValueChange = { onEvidenceCaptionChange(sanitizeMultiLineInput(it, 1000)) },
                                label = { Text("Ghi chú kèm ảnh chứng từ (tùy chọn)") },
                                enabled = !anyBusy,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .keepFocusedFieldVisibleAboveKeyboard()
                                    .testTag("salary_advance_evidence_caption_input")
                            )

                            val effectiveEvidenceError = evidenceError?.takeIf { it.isNotBlank() } ?: localCameraError
                            if (!effectiveEvidenceError.isNullOrBlank()) {
                                Text(
                                    text = effectiveEvidenceError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("salary_advance_evidence_error")
                                )
                            }

                            if (evidenceUploading) {
                                val progressLabel = if (evidenceUploadProgress != null && evidenceUploadProgress.second > 0) {
                                    "Đang tải ảnh ${evidenceUploadProgress.first}/${evidenceUploadProgress.second}…"
                                } else {
                                    "Đang tải ảnh chứng từ lên máy chủ…"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("salary_advance_evidence_uploading_indicator")
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(progressLabel, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) launchCameraCapture()
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("salary_advance_evidence_camera_button")
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chụp ảnh")
                                }

                                Button(
                                    onClick = {
                                        multiImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !anyBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("salary_advance_evidence_picker_button")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chọn ảnh (nhiều ảnh)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Luồng trao đổi với Kế toán & Nhật ký sự kiện
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .testTag("salary_advance_detail_timeline_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Trao đổi với Kế toán & Nhật ký xử lý (${detail.events.size})",
                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                        fontWeight = FontWeight.Bold
                    )

                    if (req.allowedActions.canPostMessage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = messageDraft,
                                onValueChange = { onMessageDraftChange(sanitizeMultiLineInput(it, 2000)) },
                                label = { Text("Nhập nội dung trao đổi với Kế toán…") },
                                enabled = !anyBusy,
                                minLines = 1,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .keepFocusedFieldVisibleAboveKeyboard()
                                    .testTag("salary_advance_message_input")
                            )
                            Button(
                                onClick = onSendMessage,
                                enabled = !anyBusy && messageDraft.trim().isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("salary_advance_send_message_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi tin nhắn", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (messageSubmitting) "…" else "Gửi")
                            }
                        }
                    }

                    detail.events.forEach { ev: SalaryAdvanceEventItem ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(cornerRadius = 10.dp)
                                .testTag("salary_advance_event_item_${ev.eventSeq}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val evToneColor = when (SalaryAdvanceContract.eventTypeTone(ev.eventType)) {
                                        "success" -> SemanticColors.SuccessLight
                                        "error" -> MaterialTheme.colorScheme.error
                                        "warning" -> SemanticColors.WarningLight
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Text(
                                        text = "#${ev.eventSeq} · ${SalaryAdvanceContract.eventTypeLabel(ev.eventType)}",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        color = evToneColor
                                    )
                                    Text(
                                        text = SalaryAdvanceContract.formatDateTimeVi(ev.createdAt),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${SalaryAdvanceContract.resolveActorDisplayName(ev.actorDisplayName)} · ${SalaryAdvanceContract.actorRoleLabel(ev.actorRole)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!ev.messageText.isNullOrBlank()) {
                                    Text(
                                        text = ev.messageText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (ev.evidenceVersion != null) {
                                    Text(
                                        text = if (isPureQldaViewer) {
                                            "Đã đính kèm ảnh chứng từ"
                                        } else {
                                            "Chứng từ đính kèm · Ảnh #${ev.evidenceVersion}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showApproveDialog) {
                val approveUi = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
                    action = "APPROVE",
                    paymentMethod = req.paymentMethod,
                    canDisburse = isDisbursingAccountant,
                    confirmDisbursedChecked = approveConfirmDisbursedChecked,
                    selectedFileCount = dialogEvidenceUris.size,
                    remainingEvidenceSlots = SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH,
                    defaultSubmitLabel = "Chấp thuận"
                )
                Dialog(
                    onDismissRequest = { if (!actionSubmitting) showApproveDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
                        color = SemanticColors.SurfaceLight,
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .testTag("salary_advance_approve_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Chấp thuận yêu cầu ứng lương",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Xác nhận chấp thuận ứng ${SalaryAdvanceContract.formatVndAmount(req.requestedAmountVnd)} cho NLĐ ${req.workerDisplayName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextPrimary
                            )
                            OutlinedTextField(
                                value = approveNoteInput,
                                onValueChange = { approveNoteInput = sanitizeMultiLineInput(it, 1000) },
                                label = { Text("Ghi chú phê duyệt (tùy chọn)") },
                                enabled = !actionSubmitting,
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_approve_note_input")
                            )
                            if (approveUi.showDisbursementSection) {
                                SalaryAdvanceDisbursementEvidenceSection(
                                    uiState = approveUi,
                                    confirmDisbursedChecked = approveConfirmDisbursedChecked,
                                    onConfirmCheckedChange = { checked ->
                                        approveConfirmDisbursedChecked = checked
                                        if (!checked) dialogEvidenceUris = emptyList()
                                    },
                                    selectedUris = dialogEvidenceUris,
                                    onRemoveUri = { target -> dialogEvidenceUris = dialogEvidenceUris.filterNot { it == target } },
                                    onPickImages = {
                                        dialogMultiImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onCaptureImage = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) launchDialogCameraCapture()
                                        else dialogCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    enabled = !actionSubmitting
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = !actionSubmitting,
                                    onClick = { showApproveDialog = false }
                                ) {
                                    Text("Đóng")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = !actionSubmitting && !approveUi.submitBlockedByCheckbox,
                                    modifier = Modifier.testTag("salary_advance_approve_submit_button"),
                                    onClick = {
                                        val cleanNote = approveNoteInput.trim().ifEmpty { null }
                                        val attached = if (approveConfirmDisbursedChecked) dialogEvidenceUris else emptyList()
                                        val alsoConfirm = approveUi.showDisbursementSection && approveConfirmDisbursedChecked
                                        showApproveDialog = false
                                        dialogEvidenceUris = emptyList()
                                        onSubmitTransitionActionWithEvidence("APPROVE", cleanNote, attached, alsoConfirm)
                                    }
                                ) {
                                    Text(approveUi.submitLabel)
                                }
                            }
                        }
                    }
                }
            }

            if (pendingNoteAction == "REQUEST_INFO") {
                Dialog(
                    onDismissRequest = { if (!actionSubmitting) pendingNoteAction = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
                        color = SemanticColors.SurfaceLight,
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .testTag("salary_advance_request_info_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Yêu cầu QLDA bổ sung thông tin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = pendingNoteActionInput,
                                onValueChange = {
                                    localPendingNoteActionError = null
                                    pendingNoteActionInput = sanitizeMultiLineInput(it, 1000)
                                },
                                label = { Text("Nội dung cần QLDA bổ sung (tùy chọn)") },
                                enabled = !actionSubmitting,
                                isError = !localPendingNoteActionError.isNullOrBlank(),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_pending_action_note_input")
                            )
                            if (!localPendingNoteActionError.isNullOrBlank()) {
                                Text(
                                    text = localPendingNoteActionError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = !actionSubmitting,
                                    onClick = { pendingNoteAction = null }
                                ) {
                                    Text("Đóng")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = !actionSubmitting,
                                    modifier = Modifier.testTag("salary_advance_pending_action_submit_button"),
                                    onClick = {
                                        val cleanNote = pendingNoteActionInput.trim().ifEmpty { null }
                                        pendingNoteAction = null
                                        onSubmitTransitionActionWithNote("REQUEST_INFO", cleanNote)
                                    }
                                ) {
                                    Text("Gửi yêu cầu")
                                }
                            }
                        }
                    }
                }
            }

            if (showConfirmDisbursedDialog) {
                val disbUi = SalaryAdvanceContract.resolveTransitionDisbursementUiState(
                    action = "CONFIRM_DISBURSED",
                    paymentMethod = req.paymentMethod,
                    canDisburse = req.canConfirmDisbursed,
                    confirmDisbursedChecked = confirmDisbursedChecked,
                    selectedFileCount = dialogEvidenceUris.size,
                    remainingEvidenceSlots = (SalaryAdvanceContract.EVIDENCE_MAX_PHOTOS_PER_BATCH - detail.evidenceVersions.size).coerceAtLeast(0),
                    defaultSubmitLabel = "Xác nhận đã chi"
                )
                Dialog(
                    onDismissRequest = { if (!actionSubmitting) showConfirmDisbursedDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
                        color = SemanticColors.SurfaceLight,
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .testTag("salary_advance_confirm_disbursed_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Xác nhận đã chi tiền",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Xác nhận đã chi ${SalaryAdvanceContract.formatVndAmount(req.requestedAmountVnd)} cho NLĐ ${req.workerDisplayName} (${SalaryAdvanceContract.paymentMethodLabel(req.paymentMethod)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextPrimary
                            )
                            OutlinedTextField(
                                value = confirmDisbursedNote,
                                onValueChange = { confirmDisbursedNote = sanitizeMultiLineInput(it, 1000) },
                                label = { Text("Ghi chú chi tiền (tùy chọn)") },
                                enabled = !actionSubmitting,
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_confirm_disbursed_note_input")
                            )
                            SalaryAdvanceDisbursementEvidenceSection(
                                uiState = disbUi,
                                confirmDisbursedChecked = confirmDisbursedChecked,
                                onConfirmCheckedChange = { checked ->
                                    confirmDisbursedChecked = checked
                                    if (!checked) dialogEvidenceUris = emptyList()
                                },
                                selectedUris = dialogEvidenceUris,
                                onRemoveUri = { target -> dialogEvidenceUris = dialogEvidenceUris.filterNot { it == target } },
                                onPickImages = {
                                    dialogMultiImagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onCaptureImage = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) launchDialogCameraCapture()
                                    else dialogCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                enabled = !actionSubmitting
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = !actionSubmitting,
                                    onClick = { showConfirmDisbursedDialog = false }
                                ) {
                                    Text("Đóng")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = !actionSubmitting && !disbUi.submitBlockedByCheckbox,
                                    modifier = Modifier.testTag("salary_advance_confirm_disbursed_submit_button"),
                                    onClick = {
                                        val cleanNote = confirmDisbursedNote.trim().ifEmpty { null }
                                        val attached = dialogEvidenceUris
                                        showConfirmDisbursedDialog = false
                                        dialogEvidenceUris = emptyList()
                                        onSubmitTransitionActionWithEvidence("CONFIRM_DISBURSED", cleanNote, attached, true)
                                    }
                                ) {
                                    Text(disbUi.submitLabel)
                                }
                            }
                        }
                    }
                }
            }

            if (showRejectDialog) {
                val isApprovedCancel = req.requestState.equals("APPROVED", ignoreCase = true)
                Dialog(
                    onDismissRequest = { if (!actionSubmitting) showRejectDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
                        color = SemanticColors.SurfaceLight,
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .testTag("salary_advance_reject_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isApprovedCancel) "Xác nhận hủy đơn ứng lương" else "Từ chối yêu cầu ứng lương",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Nhập lý do ${if (isApprovedCancel) "hủy đơn" else "từ chối"} yêu cầu ứng lương của ${req.workerDisplayName} (tùy chọn).",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextPrimary
                            )
                            OutlinedTextField(
                                value = rejectReasonInput,
                                onValueChange = {
                                    localRejectError = null
                                    rejectReasonInput = sanitizeMultiLineInput(it, 1000)
                                },
                                label = { Text("Lý do (tùy chọn)") },
                                enabled = !actionSubmitting,
                                isError = !localRejectError.isNullOrBlank(),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_reject_reason_input")
                            )
                            if (!localRejectError.isNullOrBlank()) {
                                Text(
                                    text = localRejectError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = !actionSubmitting,
                                    onClick = { showRejectDialog = false }
                                ) {
                                    Text("Đóng")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = !actionSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("salary_advance_reject_submit_button"),
                                    onClick = {
                                        val cleanReason = rejectReasonInput.trim().ifEmpty { null }
                                        showRejectDialog = false
                                        onSubmitTransitionActionWithNote("REJECT", cleanReason)
                                    }
                                ) {
                                    Text(if (isApprovedCancel) "Hủy đơn" else "Từ chối")
                                }
                            }
                        }
                    }
                }
            }

            salaryAdvanceLightboxTarget?.let { target ->
                HrpZoomableImageLightboxDialog(
                    imageUrl = target.imageUrl,
                    title = target.title,
                    onDismiss = { salaryAdvanceLightboxTarget = null }
                )
            }
        }
    }
}

@Composable
private fun SalaryAdvanceDisbursementEvidenceSection(
    uiState: com.example.data.TransitionDisbursementUiState,
    confirmDisbursedChecked: Boolean,
    onConfirmCheckedChange: (Boolean) -> Unit,
    selectedUris: List<Uri>,
    onRemoveUri: (Uri) -> Unit,
    onPickImages: () -> Unit,
    onCaptureImage: () -> Unit,
    enabled: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_advance_disbursement_evidence_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { onConfirmCheckedChange(!confirmDisbursedChecked) }
                    .testTag("salary_advance_confirm_disbursed_checkbox_row")
            ) {
                Checkbox(
                    checked = confirmDisbursedChecked,
                    onCheckedChange = onConfirmCheckedChange,
                    enabled = enabled,
                    modifier = Modifier.testTag("salary_advance_confirm_disbursed_checkbox")
                )
                Text(
                    text = "Xác nhận đã chi tiền",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = uiState.uploadSectionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = uiState.uploadHelperText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCaptureImage,
                    enabled = enabled && uiState.uploadButtonEnabled,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("salary_advance_disbursed_camera_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chụp ảnh", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickImages,
                    enabled = enabled && uiState.uploadButtonEnabled,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("salary_advance_disbursed_picker_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selectedUris.isNotEmpty()) "Thêm ảnh (${selectedUris.size})" else "Chọn ảnh",
                        maxLines = 1
                    )
                }
            }
            if (selectedUris.isNotEmpty()) {
                selectedUris.forEachIndexed { idx, uri ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ảnh chứng từ #${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onRemoveUri(uri) },
                            enabled = enabled,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Bỏ ảnh", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalaryAdvanceQuickPortraitUploadBox(
    workerEntryId: String,
    workerDisplayName: String,
    isDetailMode: Boolean,
    uploading: Boolean,
    errorMessage: String?,
    enabled: Boolean,
    onUploadPortrait: (entryId: String, uri: Uri) -> Unit
) {
    val context = LocalContext.current
    var cameraTempUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var localCameraError by remember { mutableStateOf<String?>(null) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            localCameraError = null
            onUploadPortrait(workerEntryId, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val savedUriStr = cameraTempUriString
        cameraTempUriString = null
        if (success && !savedUriStr.isNullOrBlank()) {
            localCameraError = null
            onUploadPortrait(workerEntryId, Uri.parse(savedUriStr))
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            localCameraError = null
            val captureDir = File(context.cacheDir, "worker_captures").apply { mkdirs() }
            val photoFile = File(captureDir, "sa_portrait_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            cameraTempUriString = uri.toString()
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            localCameraError = "Không thể mở máy ảnh: ${err.message.orEmpty()}"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchCamera()
        } else {
            localCameraError = "Vui lòng cấp quyền Máy ảnh (Camera) để chụp ảnh chân dung NLĐ."
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SemanticColors.WarningBg.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, SemanticColors.WarningBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(
                if (isDetailMode) "salary_advance_detail_missing_portrait_box"
                else "salary_advance_create_missing_portrait_box"
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NLĐ chưa có ảnh chân dung hồ sơ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.WarningText,
                    modifier = Modifier.weight(1f)
                )
                HrpStatusBadge(
                    text = "Cần bổ sung để đối chiếu",
                    containerColor = SemanticColors.WarningBg,
                    contentColor = SemanticColors.WarningText
                )
            }
            Text(
                text = "Ứng lương tiền mặt cần ảnh chân dung chuẩn trong hồ sơ của $workerDisplayName để Kế toán đối chiếu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchCamera()
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    enabled = enabled && !uploading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(
                            if (isDetailMode) "salary_advance_detail_portrait_camera_btn"
                            else "salary_advance_create_portrait_camera_btn"
                        )
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chụp ảnh", maxLines = 1)
                }
                Button(
                    onClick = {
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = enabled && !uploading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag(
                            if (isDetailMode) "salary_advance_detail_portrait_upload_btn"
                            else "salary_advance_create_portrait_upload_btn"
                        )
                ) {
                    if (uploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đang tải ảnh…", maxLines = 1)
                    } else {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isDetailMode) "Tải ảnh chân dung NLĐ lên ngay" else "Tải ảnh chân dung NLĐ ngay",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = if (isDetailMode) {
                    "JPEG / PNG · tối đa 10 MB · lưu thẳng vào hồ sơ NLĐ"
                } else {
                    "JPEG / PNG · tối đa 10 MB"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val err = errorMessage?.takeIf { it.isNotBlank() } ?: localCameraError
            if (!err.isNullOrBlank()) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(
                        if (isDetailMode) "salary_advance_detail_portrait_error"
                        else "salary_advance_create_portrait_error"
                    )
                )
            }
        }
    }
}

@Composable
private fun SalaryAdvanceQuickBankPanel(
    workerEntryId: String,
    workerDisplayName: String,
    initialBankId: String?,
    initialAccountNumber: String?,
    initialAccountHolder: String,
    autoHighlight: Boolean,
    bankCatalog: List<CatalogBankOption>,
    bankCatalogLoading: Boolean,
    saving: Boolean,
    bankError: String?,
    qrUploading: Boolean,
    qrError: String?,
    successMessage: String?,
    enabled: Boolean,
    onLoadCatalog: () -> Unit,
    onClearFeedback: () -> Unit,
    onSaveBankAccount: (entryId: String, bankId: String, customBankName: String, accountNumber: String, accountHolderName: String, onSuccess: () -> Unit) -> Unit,
    onUploadBankQr: (entryId: String, uri: Uri, onSuccess: () -> Unit) -> Unit
) {
    var expanded by remember(workerEntryId) { mutableStateOf(false) }
    var bankId by remember(workerEntryId, initialBankId) { mutableStateOf(initialBankId.orEmpty()) }
    var customBankName by remember(workerEntryId) { mutableStateOf("") }
    var accountNumber by remember(workerEntryId, initialAccountNumber) { mutableStateOf(initialAccountNumber.orEmpty()) }
    var accountHolder by remember(workerEntryId, initialAccountHolder) { mutableStateOf(initialAccountHolder.ifBlank { workerDisplayName }) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUploadBankQr(workerEntryId, uri) {
                expanded = false
            }
        }
    }

    val panelBorderColor = if (autoHighlight) SemanticColors.WarningBorder else MaterialTheme.colorScheme.outlineVariant
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (autoHighlight) SemanticColors.WarningBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, panelBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_advance_quick_bank_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled && !saving && !qrUploading) {
                        val next = !expanded
                        expanded = next
                        if (next) {
                            onClearFeedback()
                            onLoadCatalog()
                        }
                    }
                    .testTag("salary_advance_quick_bank_toggle_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cập nhật nhanh STK / Mã QR",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (autoHighlight) SemanticColors.WarningText else MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (!successMessage.isNullOrBlank()) {
                Text(
                    text = successMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.SuccessLight,
                    modifier = Modifier.testTag("salary_advance_quick_bank_success")
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val selectedBankLabel = when {
                        bankId == "__OTHER__" -> "Ngân hàng / Ví khác"
                        bankId.isNotBlank() -> bankCatalog.firstOrNull { it.bankId == bankId }?.displayName ?: bankId
                        else -> ""
                    }
                    KeyedSelectDropdownField(
                        label = "Ngân hàng / Ví",
                        selectedLabel = selectedBankLabel,
                        placeholder = if (bankCatalogLoading) "Đang tải danh mục ngân hàng…" else "Chọn ngân hàng hoặc ví",
                        options = buildList {
                            bankCatalog.forEach { b ->
                                add(DropdownOptionItem(id = b.bankId, label = b.displayName))
                            }
                            add(DropdownOptionItem(id = "__OTHER__", label = "Ngân hàng / Ví khác (nhập tay)"))
                        },
                        enabled = enabled && !saving && !qrUploading,
                        onSelect = { bankId = it.id },
                        testTag = "salary_advance_quick_bank_dropdown"
                    )
                    if (bankId == "__OTHER__" || (bankCatalog.isEmpty() && bankId.isBlank())) {
                        OutlinedTextField(
                            value = customBankName,
                            onValueChange = { customBankName = sanitizeSingleLineInput(it, 120) },
                            label = { Text("Tên ngân hàng / ví") },
                            enabled = enabled && !saving && !qrUploading,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_quick_bank_custom_name_input")
                        )
                    }
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = {
                            accountNumber = DirectEntryContract.sanitizePaymentAccountNumberInput(it)
                        },
                        label = { Text("Số tài khoản (chữ cái không dấu & số)") },
                        enabled = enabled && !saving && !qrUploading,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_quick_bank_account_input")
                    )
                    OutlinedTextField(
                        value = accountHolder,
                        onValueChange = { accountHolder = sanitizeSingleLineInput(it, 120) },
                        label = { Text("Tên chủ tài khoản") },
                        enabled = enabled && !saving && !qrUploading,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_quick_bank_holder_input")
                    )
                    if (!bankError.isNullOrBlank()) {
                        Text(
                            text = bankError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("salary_advance_quick_bank_error")
                        )
                    }
                    Button(
                        onClick = {
                            onSaveBankAccount(
                                workerEntryId,
                                bankId,
                                customBankName,
                                accountNumber,
                                accountHolder
                            ) {
                                expanded = false
                            }
                        },
                        enabled = enabled && !saving && !qrUploading,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_create_save_bank_btn")
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đang lưu STK…")
                        } else {
                            Text("Lưu STK vào hồ sơ NLĐ")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    if (!qrError.isNullOrBlank()) {
                        Text(
                            text = qrError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("salary_advance_quick_qr_error")
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            qrPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = enabled && !saving && !qrUploading,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("salary_advance_quick_qr_upload_btn")
                    ) {
                        if (qrUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đang tải ảnh mã QR…")
                        } else {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tải ảnh mã QR nhận tiền (JPEG/PNG)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SalaryAdvanceWorkerHistoryDialog(
    selectedWorker: SalaryAdvanceWorkerOption?,
    periodMode: String,
    monthInput: String,
    fromDateInput: String,
    toDateInput: String,
    loading: Boolean,
    loadingMore: Boolean,
    error: String?,
    historyResponse: SalaryAdvanceWorkerHistoryResponse?,
    historyItems: List<SalaryAdvanceWorkerHistoryItem>,
    hasMore: Boolean,
    onSelectPeriodMode: (String) -> Unit,
    onUpdateMonth: (String) -> Unit,
    onUpdateDateRange: (String, String) -> Unit,
    onApplyCustomRange: () -> Unit,
    onLoadMore: () -> Unit,
    onDismiss: () -> Unit,
    renderInDialog: Boolean = true,
    serverUrl: String = ""
) {
    var zoomedHistoryLightboxTarget by remember { mutableStateOf<HrpLightboxImageTarget?>(null) }
    val workerDisplayName = historyResponse?.workerDisplayName?.ifBlank { null }
        ?: selectedWorker?.displayName.orEmpty()
    val workerEmployeeCode = historyResponse?.workerEmployeeCode?.ifBlank { null }
        ?: selectedWorker?.employeeCode.orEmpty()

    val dialogBody: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (renderInDialog) 0.95f else 1f)
                .hrpCardSurface(cornerRadius = HrpDesignTokens.RadiusHero)
                .testTag("salary_advance_history_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (workerDisplayName.isNotBlank()) {
                        HrpInitialsAvatar(
                            fullName = workerDisplayName,
                            size = 38.dp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lịch sử ứng lương NLĐ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (workerDisplayName.isNotBlank() || workerEmployeeCode.isNotBlank()) {
                            Text(
                                text = "$workerDisplayName ($workerEmployeeCode)",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("salary_advance_history_close_icon_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Bộ lọc kỳ tương tự Web
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SalaryAdvanceContract.HISTORY_PERIOD_MODES.forEach { (modeKey, modeLabel) ->
                            HrpTonalChip(
                                label = modeLabel,
                                selected = periodMode == modeKey,
                                onClick = { onSelectPeriodMode(modeKey) },
                                testTag = "salary_advance_history_mode_$modeKey"
                            )
                        }
                    }

                    if (periodMode == "MONTH") {
                        OutlinedTextField(
                            value = monthInput,
                            onValueChange = { onUpdateMonth(sanitizeSingleLineInput(it, 10)) },
                            label = { Text("Chọn tháng (YYYY-MM)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_history_month_input")
                        )
                    }

                    if (periodMode == "CUSTOM_RANGE") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            var fromDateUi by remember(fromDateInput) {
                                mutableStateOf(
                                    if (DirectEntryContract.isIsoDate(fromDateInput)) {
                                        DirectEntryContract.isoDateToUiDate(fromDateInput)
                                    } else {
                                        fromDateInput
                                    }
                                )
                            }
                            var toDateUi by remember(toDateInput) {
                                mutableStateOf(
                                    if (DirectEntryContract.isIsoDate(toDateInput)) {
                                        DirectEntryContract.isoDateToUiDate(toDateInput)
                                    } else {
                                        toDateInput
                                    }
                                )
                            }
                            OutlinedTextField(
                                value = fromDateUi,
                                onValueChange = { raw ->
                                    val clean = sanitizeSingleLineInput(raw, 12)
                                    fromDateUi = clean
                                    val wireFrom = runCatching { DirectEntryContract.uiDateToIsoDate(clean) }.getOrDefault(clean)
                                    val wireTo = runCatching { DirectEntryContract.uiDateToIsoDate(toDateUi) }.getOrDefault(toDateUi)
                                    onUpdateDateRange(wireFrom, wireTo)
                                },
                                label = { Text("Từ ngày") },
                                placeholder = { Text("DD/MM/YYYY") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("salary_advance_history_from_date_input")
                            )
                            OutlinedTextField(
                                value = toDateUi,
                                onValueChange = { raw ->
                                    val clean = sanitizeSingleLineInput(raw, 12)
                                    toDateUi = clean
                                    val wireFrom = runCatching { DirectEntryContract.uiDateToIsoDate(fromDateUi) }.getOrDefault(fromDateUi)
                                    val wireTo = runCatching { DirectEntryContract.uiDateToIsoDate(clean) }.getOrDefault(clean)
                                    onUpdateDateRange(wireFrom, wireTo)
                                },
                                label = { Text("Đến ngày") },
                                placeholder = { Text("DD/MM/YYYY") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("salary_advance_history_to_date_input")
                            )
                        }
                        OutlinedButton(
                            onClick = onApplyCustomRange,
                            enabled = !loading,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advance_history_apply_range_button")
                        ) {
                            Text("Áp dụng khoảng ngày")
                        }
                    }

                    if (historyResponse != null) {
                        val periodDisplay = when {
                            !historyResponse.fromDate.isNullOrBlank() && !historyResponse.toDate.isNullOrBlank() ->
                                "${SalaryAdvanceContract.formatWorkDateVi(historyResponse.fromDate)} - ${SalaryAdvanceContract.formatWorkDateVi(historyResponse.toDate)}"
                            !historyResponse.month.isNullOrBlank() -> historyResponse.month
                            else -> SalaryAdvanceContract.HISTORY_PERIOD_MODES.firstOrNull { it.first == historyResponse.periodMode }?.second
                                ?: historyResponse.periodMode
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 12.dp,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                )
                                .testTag("salary_advance_history_summary_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Kỳ: $periodDisplay",
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tổng số lần ứng: ${historyResponse.totalCount} lần · Tổng tiền: ${SalaryAdvanceContract.formatVndAmount(historyResponse.totalAmountVnd)}",
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = SalaryAdvanceContract.summaryRuleNotice(historyResponse.qualifyingRule),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("salary_advance_history_rule_notice")
                                )
                            }
                        }
                    }

                    when {
                        loading && historyItems.isEmpty() -> {
                            HrpSkeletonCard(lines = 3)
                            HrpSkeletonCard(lines = 2)
                        }

                        error != null -> {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("salary_advance_history_error")
                            )
                        }

                        historyItems.isEmpty() -> {
                            Text(
                                text = "Chưa có yêu cầu ứng lương nào trong kỳ đã chọn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .testTag("salary_advance_history_empty")
                            )
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("salary_advance_history_list"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                historyItems.forEach { item ->
                                    val statusColor = when (item.requestState) {
                                        "APPROVED" -> SemanticColors.SuccessLight
                                        "REJECTED" -> MaterialTheme.colorScheme.error
                                        else -> SemanticColors.WarningLight
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .hrpMutedTile(cornerRadius = 12.dp)
                                            .testTag("salary_advance_history_item_${item.requestId}")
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
                                                    text = "#${item.requestId.take(8)}",
                                                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                                                    fontWeight = FontWeight.Bold
                                                )
                                                HrpStatusBadge(
                                                    text = "${SalaryAdvanceContract.requestStateShortLabel(item.requestState)} · ${SalaryAdvanceContract.evidenceReviewStateShortLabel(item.evidenceReviewState)}",
                                                    tint = statusColor
                                                )
                                            }
                                            Text(
                                                text = "Số tiền: ${SalaryAdvanceContract.formatVndAmount(item.requestedAmountVnd)} · ${SalaryAdvanceContract.paymentMethodLabel(item.paymentMethod)}",
                                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Dự án: ${item.projectDisplayName} · Người tạo: ${SalaryAdvanceContract.resolveActorDisplayName(item.createdByDisplayName)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            val formattedTime = SalaryAdvanceContract.formatDateTimeVi(
                                                item.effectiveAt.ifBlank { item.createdAt }
                                            )
                                            Text(
                                                text = "Thời gian: $formattedTime",
                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!item.initialContent.isNullOrBlank()) {
                                                Text(
                                                    text = "Nội dung: ${item.initialContent}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            val histEvVer = item.currentEvidenceVersion
                                            if (histEvVer != null && histEvVer >= 1 && serverUrl.isNotBlank()) {
                                                val histPreviewUrl = "${serverUrl.trimEnd('/')}${
                                                    SalaryAdvanceContract.buildEvidencePhotoPreviewPath(
                                                        requestId = item.requestId,
                                                        evidenceVersion = histEvVer
                                                    )
                                                }"
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Ảnh chứng từ đối chiếu (v$histEvVer) — nhấn để phóng to:",
                                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                AsyncImage(
                                                    model = histPreviewUrl,
                                                    contentDescription = "Ảnh chứng từ lần ứng trước #${item.requestId.take(8)}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(140.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.surface)
                                                        .clickable {
                                                            zoomedHistoryLightboxTarget = HrpLightboxImageTarget(
                                                                imageUrl = histPreviewUrl,
                                                                title = "Đối chiếu chứng từ lần ứng #${item.requestId.take(8)} (v$histEvVer)"
                                                            )
                                                        }
                                                        .testTag("salary_advance_history_evidence_preview_${item.requestId}")
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasMore) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !loadingMore,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("salary_advance_history_load_more_button")
                                    ) {
                                        Text(if (loadingMore) "Đang tải thêm…" else "Tải thêm lịch sử")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("salary_advance_history_close_button")
                    ) {
                        Text("Đóng")
                    }
                }
            }
        }
    }

    if (renderInDialog) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            dialogBody()
        }
    } else {
        dialogBody()
    }

    zoomedHistoryLightboxTarget?.let { target ->
        HrpZoomableImageLightboxDialog(
            imageUrl = target.imageUrl,
            title = target.title,
            onDismiss = { zoomedHistoryLightboxTarget = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.keepFocusedFieldVisibleAboveKeyboard(): Modifier {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isFocused, imeBottomPx) {
        if (isFocused) {
            if (imeBottomPx > 0) {
                bringIntoViewRequester.bringIntoView()
            } else {
                kotlinx.coroutines.delay(120)
                if (isFocused) {
                    bringIntoViewRequester.bringIntoView()
                }
                kotlinx.coroutines.delay(160)
                if (isFocused) {
                    bringIntoViewRequester.bringIntoView()
                }
            }
        }
    }

    return this
        .bringIntoViewRequester(bringIntoViewRequester)
        .onFocusChanged { state ->
            isFocused = state.isFocused
        }
}
