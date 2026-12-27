package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RecruitmentPostCandidateSection
import com.example.data.RecruitmentPostCompensationSection
import com.example.data.RecruitmentPostContentInput
import com.example.data.RecruitmentPostContext
import com.example.data.RecruitmentPostContract
import com.example.data.RecruitmentPostDocumentsSection
import com.example.data.RecruitmentPostGeneralInput
import com.example.data.RecruitmentPostItem
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.SemanticColors

enum class RecruitmentPostEditorMode {
    CREATE,
    EDIT,
    REPOST
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecruitmentPostEditorDialog(
    mode: RecruitmentPostEditorMode,
    context: RecruitmentPostContext,
    initialPost: RecruitmentPostItem?,
    defaultManagerName: String,
    viewModel: MiniBiViewModel,
    onDismiss: () -> Unit
) {
    val busy by viewModel.recruitmentPostMutationBusy.collectAsState()
    val mutationError by viewModel.recruitmentPostMutationError.collectAsState()
    val staleReloadedItem by viewModel.recruitmentPostStaleReloadedItem.collectAsState()
    val liveContextState by viewModel.recruitmentPostContext.collectAsState()
    val effectiveContext = liveContextState ?: context
    val isEditMode = mode == RecruitmentPostEditorMode.EDIT
    val usesDbActorPhone = !isEditMode && effectiveContext.hasActorPhoneField
    val dbActorPhone = effectiveContext.actorPhone?.trim().orEmpty()
    val isMissingRequiredActorPhone = usesDbActorPhone && dbActorPhone.isEmpty()
    val canSubmitCurrentMode = isEditMode ||
        (effectiveContext.canCreate && effectiveContext.managedProjects.isNotEmpty())

    val seedContent = remember(initialPost, mode, defaultManagerName) {
        if (initialPost != null) {
            RecruitmentPostContentInput.fromExistingItem(initialPost)
        } else {
            RecruitmentPostContentInput(
                general = RecruitmentPostGeneralInput(
                    customerName = "",
                    investmentOrigin = null,
                    manufacturingIndustry = null,
                    jobDescription = "",
                    environmentTypes = emptyList(),
                    workPostures = emptyList(),
                    shiftPattern = "TWO_SHIFTS",
                    shiftDetails = null,
                    managerName = defaultManagerName.ifBlank { "Quản lý tuyển dụng" },
                    managerPhone = "",
                    laborTypeKeys = context.laborTypes.firstOrNull { it.active }?.let { listOf(it.laborTypeKey) } ?: emptyList(),
                    supplyScheduleText = null,
                    expectedHeadcount = null
                ),
                candidate = RecruitmentPostCandidateSection(
                    ageMin = 18,
                    ageMax = 40,
                    genderRequirement = "ANY",
                    educationRequirement = "NONE",
                    experienceRequired = false,
                    experienceDetails = null,
                    acceptFormerCustomerWorkers = true,
                    entryAssessmentText = null,
                    otherRequirementsText = null
                ),
                compensation = RecruitmentPostCompensationSection(
                    baseSalaryVnd = null,
                    baseSalaryConditions = null,
                    attendanceBonusVnd = null,
                    attendanceBonusConditions = null,
                    livingAllowanceVnd = null,
                    livingAllowanceConditions = null,
                    seniorityAllowanceVnd = null,
                    seniorityAllowanceConditions = null,
                    eyesightAllowanceVnd = null,
                    eyesightAllowanceConditions = null,
                    otherAllowanceText = null,
                    averageIncomeMinVnd = null,
                    averageIncomeMaxVnd = null,
                    salaryPaymentSchedule = null,
                    salaryAdvanceAvailable = false,
                    salaryAdvanceAmountVnd = null,
                    salaryAdvanceSchedule = null,
                    weeklySalaryAvailable = false,
                    weeklySalaryPaymentSchedule = null,
                    dayShift8hVnd = null,
                    dayShift11hVnd = null,
                    nightShift8hVnd = null,
                    nightShift11hVnd = null,
                    sundayDay11hVnd = null,
                    sundayNight11hVnd = null,
                    holidayDay11hVnd = null,
                    holidayNight11hVnd = null,
                    ppeProvided = false,
                    ppeDetails = null,
                    otherBenefits = null
                ),
                documents = RecruitmentPostDocumentsSection(
                    requireOriginalCccdAndCopy = true,
                    requireCertifiedResume = false,
                    requireHealthCertificateWithin6Months = false,
                    requirePhoto3x4 = true,
                    requireDegreeOrCertificate = false,
                    requireSocialInsuranceBook = false,
                    requireOtherDocuments = false,
                    otherDocumentsText = null
                )
            )
        }
    }

    var currentVersion by remember(initialPost) { mutableStateOf(initialPost?.version ?: 1) }

    val initialProjectId = remember(initialPost, context) {
        val candidateId = initialPost?.project?.projectId
        if (candidateId != null && context.managedProjects.any { it.projectId == candidateId }) {
            candidateId
        } else {
            context.managedProjects.firstOrNull()?.projectId.orEmpty()
        }
    }
    var selectedProjectId by remember(initialProjectId) { mutableStateOf(initialProjectId) }

    val activeProvinces = remember(context.provinces) { context.provinces.filter { it.active } }
    val activeParks = remember(context.industrialParks) { context.industrialParks.filter { it.active } }
    var selectedProvinceId by remember(initialPost, activeProvinces) {
        val seedProvId = initialPost?.province?.provinceId
        mutableStateOf(
            if (seedProvId != null && activeProvinces.any { it.provinceId == seedProvId }) {
                seedProvId
            } else {
                activeProvinces.firstOrNull()?.provinceId.orEmpty()
            }
        )
    }
    var selectedParkId by remember(initialPost, activeParks, selectedProvinceId) {
        val seedParkId = initialPost?.industrialPark?.industrialParkId
        val resolved = if (seedParkId != null && activeParks.any { it.industrialParkId == seedParkId }) {
            seedParkId
        } else {
            activeParks.firstOrNull { it.provinceId == selectedProvinceId }?.industrialParkId
                ?: activeParks.firstOrNull()?.industrialParkId.orEmpty()
        }
        mutableStateOf(resolved)
    }

    // Section 1 state
    var customerName by remember(seedContent) { mutableStateOf(seedContent.general.customerName) }
    var investmentOrigin by remember(seedContent) { mutableStateOf(seedContent.general.investmentOrigin.orEmpty()) }
    var manufacturingIndustry by remember(seedContent) { mutableStateOf(seedContent.general.manufacturingIndustry.orEmpty()) }
    var jobDescription by remember(seedContent) { mutableStateOf(seedContent.general.jobDescription) }
    var environmentTypes by remember(seedContent) { mutableStateOf(seedContent.general.environmentTypes.toSet()) }
    var workPostures by remember(seedContent) { mutableStateOf(seedContent.general.workPostures.toSet()) }
    var shiftPattern by remember(seedContent) { mutableStateOf(seedContent.general.shiftPattern) }
    var shiftDetails by remember(seedContent) { mutableStateOf(seedContent.general.shiftDetails.orEmpty()) }
    var managerName by remember(seedContent) { mutableStateOf(seedContent.general.managerName) }
    var managerPhone by remember(seedContent, usesDbActorPhone, dbActorPhone) {
        mutableStateOf(if (usesDbActorPhone) dbActorPhone else seedContent.general.managerPhone)
    }
    LaunchedEffect(usesDbActorPhone, dbActorPhone) {
        if (usesDbActorPhone) {
            managerPhone = dbActorPhone
        }
    }
    var laborTypeKeys by remember(seedContent) { mutableStateOf(seedContent.general.laborTypeKeys.toSet()) }
    var supplyScheduleText by remember(seedContent) { mutableStateOf(seedContent.general.supplyScheduleText.orEmpty()) }
    var expectedHeadcountText by remember(seedContent) { mutableStateOf(seedContent.general.expectedHeadcount?.toString().orEmpty()) }

    // Section 2 state
    var ageMinText by remember(seedContent) { mutableStateOf(seedContent.candidate.ageMin?.toString().orEmpty()) }
    var ageMaxText by remember(seedContent) { mutableStateOf(seedContent.candidate.ageMax?.toString().orEmpty()) }
    var genderRequirement by remember(seedContent) { mutableStateOf(seedContent.candidate.genderRequirement) }
    var educationRequirement by remember(seedContent) { mutableStateOf(seedContent.candidate.educationRequirement) }
    var experienceRequired by remember(seedContent) { mutableStateOf(seedContent.candidate.experienceRequired) }
    var experienceDetails by remember(seedContent) { mutableStateOf(seedContent.candidate.experienceDetails.orEmpty()) }
    var acceptFormerWorkers by remember(seedContent) { mutableStateOf(seedContent.candidate.acceptFormerCustomerWorkers) }
    var entryAssessmentText by remember(seedContent) { mutableStateOf(seedContent.candidate.entryAssessmentText.orEmpty()) }
    var otherRequirementsText by remember(seedContent) { mutableStateOf(seedContent.candidate.otherRequirementsText.orEmpty()) }

    // Section 3 state
    var baseSalaryVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.baseSalaryVnd.orEmpty()) }
    var baseSalaryConditions by remember(seedContent) { mutableStateOf(seedContent.compensation.baseSalaryConditions.orEmpty()) }
    var attendanceBonusVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.attendanceBonusVnd.orEmpty()) }
    var attendanceBonusConditions by remember(seedContent) { mutableStateOf(seedContent.compensation.attendanceBonusConditions.orEmpty()) }
    var livingAllowanceVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.livingAllowanceVnd.orEmpty()) }
    var livingAllowanceConditions by remember(seedContent) { mutableStateOf(seedContent.compensation.livingAllowanceConditions.orEmpty()) }
    var seniorityAllowanceVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.seniorityAllowanceVnd.orEmpty()) }
    var seniorityAllowanceConditions by remember(seedContent) { mutableStateOf(seedContent.compensation.seniorityAllowanceConditions.orEmpty()) }
    var eyesightAllowanceVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.eyesightAllowanceVnd.orEmpty()) }
    var eyesightAllowanceConditions by remember(seedContent) { mutableStateOf(seedContent.compensation.eyesightAllowanceConditions.orEmpty()) }
    var otherAllowanceText by remember(seedContent) { mutableStateOf(seedContent.compensation.otherAllowanceText.orEmpty()) }
    var avgIncomeMinVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.averageIncomeMinVnd.orEmpty()) }
    var avgIncomeMaxVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.averageIncomeMaxVnd.orEmpty()) }
    var salaryPaymentSchedule by remember(seedContent) { mutableStateOf(seedContent.compensation.salaryPaymentSchedule.orEmpty()) }
    var salaryAdvanceAvailable by remember(seedContent) { mutableStateOf(seedContent.compensation.salaryAdvanceAvailable) }
    var salaryAdvanceAmountVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.salaryAdvanceAmountVnd.orEmpty()) }
    var salaryAdvanceSchedule by remember(seedContent) { mutableStateOf(seedContent.compensation.salaryAdvanceSchedule.orEmpty()) }
    var weeklySalaryAvailable by remember(seedContent) { mutableStateOf(seedContent.compensation.weeklySalaryAvailable) }
    var weeklySalaryPaymentSchedule by remember(seedContent) { mutableStateOf(seedContent.compensation.weeklySalaryPaymentSchedule.orEmpty()) }
    var dayShift8hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.dayShift8hVnd.orEmpty()) }
    var dayShift11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.dayShift11hVnd.orEmpty()) }
    var nightShift8hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.nightShift8hVnd.orEmpty()) }
    var nightShift11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.nightShift11hVnd.orEmpty()) }
    var sundayDay11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.sundayDay11hVnd.orEmpty()) }
    var sundayNight11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.sundayNight11hVnd.orEmpty()) }
    var holidayDay11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.holidayDay11hVnd.orEmpty()) }
    var holidayNight11hVnd by remember(seedContent) { mutableStateOf(seedContent.compensation.holidayNight11hVnd.orEmpty()) }
    var ppeProvided by remember(seedContent) { mutableStateOf(seedContent.compensation.ppeProvided) }
    var ppeDetails by remember(seedContent) { mutableStateOf(seedContent.compensation.ppeDetails.orEmpty()) }
    var otherBenefits by remember(seedContent) { mutableStateOf(seedContent.compensation.otherBenefits.orEmpty()) }

    // Section 4 state
    var reqCccd by remember(seedContent) { mutableStateOf(seedContent.documents.requireOriginalCccdAndCopy) }
    var reqResume by remember(seedContent) { mutableStateOf(seedContent.documents.requireCertifiedResume) }
    var reqHealth by remember(seedContent) { mutableStateOf(seedContent.documents.requireHealthCertificateWithin6Months) }
    var reqPhoto by remember(seedContent) { mutableStateOf(seedContent.documents.requirePhoto3x4) }
    var reqDegree by remember(seedContent) { mutableStateOf(seedContent.documents.requireDegreeOrCertificate) }
    var reqSocialBook by remember(seedContent) { mutableStateOf(seedContent.documents.requireSocialInsuranceBook) }
    var reqOtherDocs by remember(seedContent) { mutableStateOf(seedContent.documents.requireOtherDocuments) }
    var otherDocsText by remember(seedContent) { mutableStateOf(seedContent.documents.otherDocumentsText.orEmpty()) }

    var localError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearRecruitmentPostMutationState() }
    }

    val titleText = when (mode) {
        RecruitmentPostEditorMode.CREATE -> "Đăng tin tuyển dụng mới"
        RecruitmentPostEditorMode.EDIT -> "Chỉnh sửa tin tuyển dụng"
        RecruitmentPostEditorMode.REPOST -> "Đăng lại tin tuyển dụng"
    }

    val maxDialogHeight = rememberSafeDialogMaxHeight()

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
            color = SemanticColors.SurfaceLight,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .imePadding()
                .padding(vertical = 8.dp)
                .fillMaxWidth(0.96f)
                .heightIn(max = maxDialogHeight)
                .testTag("recruitment_post_editor_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { if (!busy) onDismiss() },
                        enabled = !busy,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("recruitment_editor_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HorizontalDivider(color = SemanticColors.SurfaceBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mode == RecruitmentPostEditorMode.EDIT &&
                        staleReloadedItem != null &&
                        staleReloadedItem?.briefId == initialPost?.briefId
                    ) {
                        val reloaded = staleReloadedItem!!
                        Surface(
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            color = SemanticColors.WarningBg,
                            border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recruitment_editor_stale_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Máy chủ vừa tải phiên bản mới nhất (v${reloaded.version}). Bấm để nạp dữ liệu mới nhất trước khi lưu lại.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.WarningText
                                )
                                OutlinedButton(
                                    onClick = {
                                        currentVersion = reloaded.version
                                        val c = RecruitmentPostContentInput.fromExistingItem(reloaded)
                                        customerName = c.general.customerName
                                        investmentOrigin = c.general.investmentOrigin.orEmpty()
                                        manufacturingIndustry = c.general.manufacturingIndustry.orEmpty()
                                        jobDescription = c.general.jobDescription
                                        environmentTypes = c.general.environmentTypes.toSet()
                                        workPostures = c.general.workPostures.toSet()
                                        shiftPattern = c.general.shiftPattern
                                        shiftDetails = c.general.shiftDetails.orEmpty()
                                        managerName = c.general.managerName
                                        managerPhone = c.general.managerPhone
                                        laborTypeKeys = c.general.laborTypeKeys.toSet()
                                        supplyScheduleText = c.general.supplyScheduleText.orEmpty()
                                        expectedHeadcountText = c.general.expectedHeadcount?.toString().orEmpty()
                                        ageMinText = c.candidate.ageMin?.toString().orEmpty()
                                        ageMaxText = c.candidate.ageMax?.toString().orEmpty()
                                        genderRequirement = c.candidate.genderRequirement
                                        educationRequirement = c.candidate.educationRequirement
                                        experienceRequired = c.candidate.experienceRequired
                                        experienceDetails = c.candidate.experienceDetails.orEmpty()
                                        acceptFormerWorkers = c.candidate.acceptFormerCustomerWorkers
                                        entryAssessmentText = c.candidate.entryAssessmentText.orEmpty()
                                        otherRequirementsText = c.candidate.otherRequirementsText.orEmpty()
                                        baseSalaryVnd = c.compensation.baseSalaryVnd.orEmpty()
                                        baseSalaryConditions = c.compensation.baseSalaryConditions.orEmpty()
                                        attendanceBonusVnd = c.compensation.attendanceBonusVnd.orEmpty()
                                        attendanceBonusConditions = c.compensation.attendanceBonusConditions.orEmpty()
                                        livingAllowanceVnd = c.compensation.livingAllowanceVnd.orEmpty()
                                        livingAllowanceConditions = c.compensation.livingAllowanceConditions.orEmpty()
                                        seniorityAllowanceVnd = c.compensation.seniorityAllowanceVnd.orEmpty()
                                        seniorityAllowanceConditions = c.compensation.seniorityAllowanceConditions.orEmpty()
                                        eyesightAllowanceVnd = c.compensation.eyesightAllowanceVnd.orEmpty()
                                        eyesightAllowanceConditions = c.compensation.eyesightAllowanceConditions.orEmpty()
                                        otherAllowanceText = c.compensation.otherAllowanceText.orEmpty()
                                        avgIncomeMinVnd = c.compensation.averageIncomeMinVnd.orEmpty()
                                        avgIncomeMaxVnd = c.compensation.averageIncomeMaxVnd.orEmpty()
                                        salaryPaymentSchedule = c.compensation.salaryPaymentSchedule.orEmpty()
                                        salaryAdvanceAvailable = c.compensation.salaryAdvanceAvailable
                                        salaryAdvanceAmountVnd = c.compensation.salaryAdvanceAmountVnd.orEmpty()
                                        salaryAdvanceSchedule = c.compensation.salaryAdvanceSchedule.orEmpty()
                                        weeklySalaryAvailable = c.compensation.weeklySalaryAvailable
                                        weeklySalaryPaymentSchedule = c.compensation.weeklySalaryPaymentSchedule.orEmpty()
                                        dayShift8hVnd = c.compensation.dayShift8hVnd.orEmpty()
                                        dayShift11hVnd = c.compensation.dayShift11hVnd.orEmpty()
                                        nightShift8hVnd = c.compensation.nightShift8hVnd.orEmpty()
                                        nightShift11hVnd = c.compensation.nightShift11hVnd.orEmpty()
                                        sundayDay11hVnd = c.compensation.sundayDay11hVnd.orEmpty()
                                        sundayNight11hVnd = c.compensation.sundayNight11hVnd.orEmpty()
                                        holidayDay11hVnd = c.compensation.holidayDay11hVnd.orEmpty()
                                        holidayNight11hVnd = c.compensation.holidayNight11hVnd.orEmpty()
                                        ppeProvided = c.compensation.ppeProvided
                                        ppeDetails = c.compensation.ppeDetails.orEmpty()
                                        otherBenefits = c.compensation.otherBenefits.orEmpty()
                                        reqCccd = c.documents.requireOriginalCccdAndCopy
                                        reqResume = c.documents.requireCertifiedResume
                                        reqHealth = c.documents.requireHealthCertificateWithin6Months
                                        reqPhoto = c.documents.requirePhoto3x4
                                        reqDegree = c.documents.requireDegreeOrCertificate
                                        reqSocialBook = c.documents.requireSocialInsuranceBook
                                        reqOtherDocs = c.documents.requireOtherDocuments
                                        otherDocsText = c.documents.otherDocumentsText.orEmpty()
                                        viewModel.clearRecruitmentPostMutationState()
                                    },
                                    modifier = Modifier.testTag("recruitment_editor_apply_latest_button")
                                ) {
                                    Text("Nạp bản v${reloaded.version}")
                                }
                            }
                        }
                    }

                    if (isMissingRequiredActorPhone) {
                        Surface(
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            color = SemanticColors.InfoBg,
                            border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recruitment_editor_actor_phone_missing_warning")
                        ) {
                            Text(
                                text = "Chưa có SĐT cá nhân — hiển thị Hotline tuyển dụng ${RecruitmentPostContract.DEFAULT_SUPPORT_HOTLINE} trên Cổng việc làm.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.InfoText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Project & KCN selector (editable only on CREATE / REPOST)
                    if (mode == RecruitmentPostEditorMode.EDIT && initialPost != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Dự án: ${initialPost.project.displayName} (v$currentVersion)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = "Khu vực: ${initialPost.industrialPark.displayName}, ${initialPost.province.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    } else {
                        EditorSectionTitle("Dự án & Khu công nghiệp")
                        EditorDropdownField(
                            label = "Dự án quản lý *",
                            selectedText = context.managedProjects
                                .firstOrNull { it.projectId == selectedProjectId }
                                ?.displayName ?: "Chọn dự án",
                            options = context.managedProjects.map { it.projectId to it.displayName },
                            selectedKey = selectedProjectId,
                            onSelect = { selectedProjectId = it },
                            testTag = "recruitment_editor_project_dropdown"
                        )
                        val visibleParks = remember(activeParks, selectedProvinceId) {
                            if (selectedProvinceId.isBlank()) activeParks
                            else activeParks.filter { it.provinceId == selectedProvinceId }.ifEmpty { activeParks }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                EditorDropdownField(
                                    label = "Tỉnh/Thành",
                                    selectedText = activeProvinces
                                        .firstOrNull { it.provinceId == selectedProvinceId }
                                        ?.displayName ?: "Tất cả",
                                    options = activeProvinces.map { it.provinceId to it.displayName },
                                    selectedKey = selectedProvinceId,
                                    onSelect = { newProvId ->
                                        selectedProvinceId = newProvId
                                        val matchingParks = activeParks.filter { it.provinceId == newProvId }
                                        if (matchingParks.none { it.industrialParkId == selectedParkId }) {
                                            selectedParkId = matchingParks.firstOrNull()?.industrialParkId.orEmpty()
                                        }
                                    },
                                    testTag = "recruitment_editor_province_dropdown"
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                EditorDropdownField(
                                    label = "Khu công nghiệp *",
                                    selectedText = activeParks
                                        .firstOrNull { it.industrialParkId == selectedParkId }
                                        ?.displayName ?: "Chọn KCN",
                                    options = visibleParks.map { it.industrialParkId to it.displayName },
                                    selectedKey = selectedParkId,
                                    onSelect = { selectedParkId = it },
                                    testTag = "recruitment_editor_park_dropdown"
                                )
                            }
                        }
                    }

                    // Section 1: General
                    EditorSectionTitle("1. Thông tin chung")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = manufacturingIndustry,
                                onValueChange = { localError = null; manufacturingIndustry = it },
                                label = "Ngành sản xuất"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = investmentOrigin,
                                onValueChange = { localError = null; investmentOrigin = it },
                                label = "Vốn đầu tư"
                            )
                        }
                    }
                    EditorTextField(
                        value = jobDescription,
                        onValueChange = { localError = null; jobDescription = it },
                        label = "Mô tả công việc *",
                        singleLine = false,
                        minLines = 2,
                        testTag = "recruitment_editor_job_description"
                    )

                    Text("Hình thức lao động *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    val availableLaborOptions = remember(context.laborTypes, seedContent.general.laborTypeKeys) {
                        val active = context.laborTypes.filter { it.active }
                        val knownKeys = active.map { it.laborTypeKey }.toSet()
                        val extraFromSeed = initialPost?.general?.laborTypes.orEmpty()
                            .filter { it.laborTypeKey !in knownKeys }
                            .map { com.example.data.RecruitmentPostContextLaborTypeOption(it.laborTypeKey, it.displayName, true) }
                        active + extraFromSeed
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableLaborOptions.forEach { lt ->
                            val selected = lt.laborTypeKey in laborTypeKeys
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    localError = null
                                    laborTypeKeys = if (selected) laborTypeKeys - lt.laborTypeKey else laborTypeKeys + lt.laborTypeKey
                                },
                                label = { Text(lt.displayName) },
                                modifier = Modifier.testTag("recruitment_editor_labor_${lt.laborTypeKey}")
                            )
                        }
                    }

                    Text("Môi trường làm việc", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecruitmentPostContract.ENVIRONMENT_TYPE_LABELS.forEach { (key, label) ->
                            val selected = key in environmentTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    environmentTypes = if (selected) environmentTypes - key else environmentTypes + key
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Tư thế làm việc", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecruitmentPostContract.WORK_POSTURE_LABELS.forEach { (key, label) ->
                            val selected = key in workPostures
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    workPostures = if (selected) workPostures - key else workPostures + key
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Ca làm việc *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecruitmentPostContract.SHIFT_PATTERN_LABELS.forEach { (key, label) ->
                            FilterChip(
                                selected = shiftPattern == key,
                                onClick = { localError = null; shiftPattern = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    EditorTextField(
                        value = shiftDetails,
                        onValueChange = { localError = null; shiftDetails = it },
                        label = if (shiftPattern == "OTHER") "Chi tiết ca làm *" else "Chi tiết ca làm"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = managerName,
                                onValueChange = {
                                    if (!isEditMode) {
                                        localError = null
                                        managerName = it
                                    }
                                },
                                label = "Người phụ trách *",
                                readOnly = isEditMode,
                                supportingText = if (isEditMode) "Khóa theo bài gốc" else null,
                                testTag = "recruitment_editor_manager_name"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            val phoneReadOnly = isEditMode || usesDbActorPhone
                            EditorTextField(
                                value = if (usesDbActorPhone) {
                                    dbActorPhone.ifEmpty { RecruitmentPostContract.DEFAULT_SUPPORT_HOTLINE }
                                } else {
                                    managerPhone
                                },
                                onValueChange = {
                                    if (!phoneReadOnly) {
                                        localError = null
                                        managerPhone = it
                                    }
                                },
                                label = "SĐT liên hệ *",
                                keyboardType = KeyboardType.Phone,
                                readOnly = phoneReadOnly,
                                supportingText = when {
                                    isEditMode -> "Khóa theo bài gốc"
                                    usesDbActorPhone && dbActorPhone.isNotEmpty() -> "Lấy từ Hồ sơ cá nhân"
                                    usesDbActorPhone -> "Chưa có SĐT cá nhân — dùng Hotline tuyển dụng"
                                    else -> null
                                },
                                testTag = "recruitment_editor_manager_phone"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = expectedHeadcountText,
                                onValueChange = { localError = null; expectedHeadcountText = it.filter { ch -> ch.isDigit() } },
                                label = "Số lượng dự kiến",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = supplyScheduleText,
                                onValueChange = { localError = null; supplyScheduleText = it },
                                label = "Lịch cung ứng"
                            )
                        }
                    }

                    // Section 2: Candidate
                    EditorSectionTitle("2. Yêu cầu ứng viên")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = ageMinText,
                                onValueChange = { localError = null; ageMinText = it.filter { ch -> ch.isDigit() } },
                                label = "Tuổi tối thiểu",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = ageMaxText,
                                onValueChange = { localError = null; ageMaxText = it.filter { ch -> ch.isDigit() } },
                                label = "Tuổi tối đa",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    Text("Giới tính *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecruitmentPostContract.GENDER_REQUIREMENT_LABELS.forEach { (key, label) ->
                            FilterChip(
                                selected = genderRequirement == key,
                                onClick = { genderRequirement = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Học vấn *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecruitmentPostContract.EDUCATION_REQUIREMENT_LABELS.forEach { (key, label) ->
                            FilterChip(
                                selected = educationRequirement == key,
                                onClick = { educationRequirement = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    EditorSwitchRow(
                        label = "Yêu cầu kinh nghiệm",
                        checked = experienceRequired,
                        onCheckedChange = {
                            experienceRequired = it
                            if (!it) experienceDetails = ""
                        }
                    )
                    if (experienceRequired) {
                        EditorTextField(
                            value = experienceDetails,
                            onValueChange = { localError = null; experienceDetails = it },
                            label = "Chi tiết kinh nghiệm *"
                        )
                    }
                    EditorSwitchRow(
                        label = "Nhận lại NLĐ đã từng làm tại khách hàng",
                        checked = acceptFormerWorkers,
                        onCheckedChange = { acceptFormerWorkers = it }
                    )
                    EditorTextField(
                        value = entryAssessmentText,
                        onValueChange = { entryAssessmentText = it },
                        label = "Bài kiểm tra / Phỏng vấn đầu vào"
                    )
                    EditorTextField(
                        value = otherRequirementsText,
                        onValueChange = { otherRequirementsText = it },
                        label = "Yêu cầu khác",
                        singleLine = false
                    )

                    // Section 3: Compensation
                    EditorSectionTitle("3. Lương & Phúc lợi (VND)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = baseSalaryVnd,
                                onValueChange = { localError = null; baseSalaryVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Lương cơ bản (VND)",
                                keyboardType = KeyboardType.Number,
                                testTag = "recruitment_editor_base_salary"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = baseSalaryConditions,
                                onValueChange = { baseSalaryConditions = it },
                                label = "Điều kiện LCB"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = avgIncomeMinVnd,
                                onValueChange = { localError = null; avgIncomeMinVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Thu nhập từ (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = avgIncomeMaxVnd,
                                onValueChange = { localError = null; avgIncomeMaxVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Thu nhập đến (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = attendanceBonusVnd,
                                onValueChange = { attendanceBonusVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Chuyên cần (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = attendanceBonusConditions,
                                onValueChange = { attendanceBonusConditions = it },
                                label = "ĐK chuyên cần"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = livingAllowanceVnd,
                                onValueChange = { livingAllowanceVnd = it.filter { ch -> ch.isDigit() } },
                                label = "PC đời sống (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = livingAllowanceConditions,
                                onValueChange = { livingAllowanceConditions = it },
                                label = "ĐK PC đời sống"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = seniorityAllowanceVnd,
                                onValueChange = { seniorityAllowanceVnd = it.filter { ch -> ch.isDigit() } },
                                label = "PC thâm niên (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = seniorityAllowanceConditions,
                                onValueChange = { seniorityAllowanceConditions = it },
                                label = "ĐK thâm niên"
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = eyesightAllowanceVnd,
                                onValueChange = { eyesightAllowanceVnd = it.filter { ch -> ch.isDigit() } },
                                label = "PC thị lực (VND)",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = eyesightAllowanceConditions,
                                onValueChange = { eyesightAllowanceConditions = it },
                                label = "ĐK thị lực"
                            )
                        }
                    }
                    EditorTextField(
                        value = otherAllowanceText,
                        onValueChange = { otherAllowanceText = it },
                        label = "Phụ cấp khác"
                    )
                    EditorTextField(
                        value = salaryPaymentSchedule,
                        onValueChange = { salaryPaymentSchedule = it },
                        label = "Ngày trả lương"
                    )
                    EditorSwitchRow(
                        label = "Hỗ trợ ứng lương",
                        checked = salaryAdvanceAvailable,
                        onCheckedChange = {
                            salaryAdvanceAvailable = it
                            if (!it) {
                                salaryAdvanceAmountVnd = ""
                                salaryAdvanceSchedule = ""
                            }
                        }
                    )
                    if (salaryAdvanceAvailable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                EditorTextField(
                                    value = salaryAdvanceAmountVnd,
                                    onValueChange = { salaryAdvanceAmountVnd = it.filter { ch -> ch.isDigit() } },
                                    label = "Mức ứng (VND)",
                                    keyboardType = KeyboardType.Number
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                EditorTextField(
                                    value = salaryAdvanceSchedule,
                                    onValueChange = { salaryAdvanceSchedule = it },
                                    label = "Lịch ứng lương"
                                )
                            }
                        }
                    }
                    EditorSwitchRow(
                        label = "Trả lương theo tuần",
                        checked = weeklySalaryAvailable,
                        onCheckedChange = {
                            weeklySalaryAvailable = it
                            if (!it) weeklySalaryPaymentSchedule = ""
                        }
                    )
                    if (weeklySalaryAvailable) {
                        EditorTextField(
                            value = weeklySalaryPaymentSchedule,
                            onValueChange = { weeklySalaryPaymentSchedule = it },
                            label = "Lịch trả lương tuần"
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = dayShift8hVnd,
                                onValueChange = { dayShift8hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Ca ngày 8h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = dayShift11hVnd,
                                onValueChange = { dayShift11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Ca ngày 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = nightShift8hVnd,
                                onValueChange = { nightShift8hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Ca đêm 8h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = nightShift11hVnd,
                                onValueChange = { nightShift11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Ca đêm 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = sundayDay11hVnd,
                                onValueChange = { sundayDay11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "CN ngày 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = sundayNight11hVnd,
                                onValueChange = { sundayNight11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "CN đêm 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = holidayDay11hVnd,
                                onValueChange = { holidayDay11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Lễ ngày 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            EditorTextField(
                                value = holidayNight11hVnd,
                                onValueChange = { holidayNight11hVnd = it.filter { ch -> ch.isDigit() } },
                                label = "Lễ đêm 11h",
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                    EditorSwitchRow(
                        label = "Cấp phát đồng phục / BHLĐ",
                        checked = ppeProvided,
                        onCheckedChange = { ppeProvided = it }
                    )
                    EditorTextField(
                        value = ppeDetails,
                        onValueChange = { ppeDetails = it },
                        label = "Chi tiết đồng phục / BHLĐ"
                    )
                    EditorTextField(
                        value = otherBenefits,
                        onValueChange = { otherBenefits = it },
                        label = "Phúc lợi khác",
                        singleLine = false
                    )

                    // Section 4: Documents
                    EditorSectionTitle("4. Hồ sơ ứng tuyển")
                    EditorSwitchRow("CCCD gốc & bản sao", reqCccd) { reqCccd = it }
                    EditorSwitchRow("Sơ yếu lý lịch công chứng", reqResume) { reqResume = it }
                    EditorSwitchRow("Giấy khám sức khỏe (6 tháng)", reqHealth) { reqHealth = it }
                    EditorSwitchRow("Ảnh 3x4", reqPhoto) { reqPhoto = it }
                    EditorSwitchRow("Bằng cấp / Chứng chỉ", reqDegree) { reqDegree = it }
                    EditorSwitchRow("Sổ BHXH", reqSocialBook) { reqSocialBook = it }
                    EditorSwitchRow("Giấy tờ khác", reqOtherDocs) {
                        reqOtherDocs = it
                        if (!it) otherDocsText = ""
                    }
                    if (reqOtherDocs) {
                        EditorTextField(
                            value = otherDocsText,
                            onValueChange = { localError = null; otherDocsText = it },
                            label = "Chi tiết giấy tờ khác *"
                        )
                    }

                    (localError ?: mutationError)?.let { errMsg ->
                        Surface(
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            color = SemanticColors.ErrorBg,
                            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recruitment_editor_error_box")
                        ) {
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.ErrorText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (!busy) onDismiss() },
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hủy")
                    }
                    Button(
                        onClick = {
                            if (busy) return@Button
                            val parsedHeadcount = expectedHeadcountText.trim().let {
                                if (it.isEmpty()) null else it.toIntOrNull()
                            }
                            if (expectedHeadcountText.trim().isNotEmpty() && parsedHeadcount == null) {
                                localError = "Số lượng dự kiến không hợp lệ."
                                return@Button
                            }
                            val parsedAgeMin = ageMinText.trim().let {
                                if (it.isEmpty()) null else it.toIntOrNull()
                            }
                            val parsedAgeMax = ageMaxText.trim().let {
                                if (it.isEmpty()) null else it.toIntOrNull()
                            }
                            if ((ageMinText.trim().isNotEmpty() && parsedAgeMin == null) ||
                                (ageMaxText.trim().isNotEmpty() && parsedAgeMax == null)
                            ) {
                                localError = "Độ tuổi phải là số nguyên."
                                return@Button
                            }
                            val effectiveCustomerName = if (mode == RecruitmentPostEditorMode.EDIT && initialPost != null) {
                                initialPost.general.customerName.trim().ifEmpty { initialPost.project.displayName.trim() }
                            } else {
                                effectiveContext.managedProjects
                                    .firstOrNull { it.projectId == selectedProjectId }
                                    ?.displayName
                                    ?.trim()
                                    .orEmpty()
                                    .ifEmpty { customerName.trim().ifEmpty { selectedProjectId.trim() } }
                            }
                            val contentInput = RecruitmentPostContentInput(
                                general = RecruitmentPostGeneralInput(
                                    customerName = effectiveCustomerName,
                                    investmentOrigin = investmentOrigin.ifBlank { null },
                                    manufacturingIndustry = manufacturingIndustry.ifBlank { null },
                                    jobDescription = jobDescription,
                                    environmentTypes = environmentTypes.toList(),
                                    workPostures = workPostures.toList(),
                                    shiftPattern = shiftPattern,
                                    shiftDetails = shiftDetails.ifBlank { null },
                                    managerName = managerName,
                                    managerPhone = if (usesDbActorPhone) {
                                        dbActorPhone.ifEmpty { RecruitmentPostContract.DEFAULT_SUPPORT_HOTLINE }
                                    } else {
                                        managerPhone
                                    },
                                    laborTypeKeys = laborTypeKeys.toList(),
                                    supplyScheduleText = supplyScheduleText.ifBlank { null },
                                    expectedHeadcount = parsedHeadcount
                                ),
                                candidate = RecruitmentPostCandidateSection(
                                    ageMin = parsedAgeMin,
                                    ageMax = parsedAgeMax,
                                    genderRequirement = genderRequirement,
                                    educationRequirement = educationRequirement,
                                    experienceRequired = experienceRequired,
                                    experienceDetails = if (experienceRequired) experienceDetails.ifBlank { null } else null,
                                    acceptFormerCustomerWorkers = acceptFormerWorkers,
                                    entryAssessmentText = entryAssessmentText.ifBlank { null },
                                    otherRequirementsText = otherRequirementsText.ifBlank { null }
                                ),
                                compensation = RecruitmentPostCompensationSection(
                                    baseSalaryVnd = baseSalaryVnd.ifBlank { null },
                                    baseSalaryConditions = baseSalaryConditions.ifBlank { null },
                                    attendanceBonusVnd = attendanceBonusVnd.ifBlank { null },
                                    attendanceBonusConditions = attendanceBonusConditions.ifBlank { null },
                                    livingAllowanceVnd = livingAllowanceVnd.ifBlank { null },
                                    livingAllowanceConditions = livingAllowanceConditions.ifBlank { null },
                                    seniorityAllowanceVnd = seniorityAllowanceVnd.ifBlank { null },
                                    seniorityAllowanceConditions = seniorityAllowanceConditions.ifBlank { null },
                                    eyesightAllowanceVnd = eyesightAllowanceVnd.ifBlank { null },
                                    eyesightAllowanceConditions = eyesightAllowanceConditions.ifBlank { null },
                                    otherAllowanceText = otherAllowanceText.ifBlank { null },
                                    averageIncomeMinVnd = avgIncomeMinVnd.ifBlank { null },
                                    averageIncomeMaxVnd = avgIncomeMaxVnd.ifBlank { null },
                                    salaryPaymentSchedule = salaryPaymentSchedule.ifBlank { null },
                                    salaryAdvanceAvailable = salaryAdvanceAvailable,
                                    salaryAdvanceAmountVnd = if (salaryAdvanceAvailable) salaryAdvanceAmountVnd.ifBlank { null } else null,
                                    salaryAdvanceSchedule = if (salaryAdvanceAvailable) salaryAdvanceSchedule.ifBlank { null } else null,
                                    weeklySalaryAvailable = weeklySalaryAvailable,
                                    weeklySalaryPaymentSchedule = if (weeklySalaryAvailable) weeklySalaryPaymentSchedule.ifBlank { null } else null,
                                    dayShift8hVnd = dayShift8hVnd.ifBlank { null },
                                    dayShift11hVnd = dayShift11hVnd.ifBlank { null },
                                    nightShift8hVnd = nightShift8hVnd.ifBlank { null },
                                    nightShift11hVnd = nightShift11hVnd.ifBlank { null },
                                    sundayDay11hVnd = sundayDay11hVnd.ifBlank { null },
                                    sundayNight11hVnd = sundayNight11hVnd.ifBlank { null },
                                    holidayDay11hVnd = holidayDay11hVnd.ifBlank { null },
                                    holidayNight11hVnd = holidayNight11hVnd.ifBlank { null },
                                    ppeProvided = ppeProvided,
                                    ppeDetails = ppeDetails.ifBlank { null },
                                    otherBenefits = otherBenefits.ifBlank { null }
                                ),
                                documents = RecruitmentPostDocumentsSection(
                                    requireOriginalCccdAndCopy = reqCccd,
                                    requireCertifiedResume = reqResume,
                                    requireHealthCertificateWithin6Months = reqHealth,
                                    requirePhoto3x4 = reqPhoto,
                                    requireDegreeOrCertificate = reqDegree,
                                    requireSocialInsuranceBook = reqSocialBook,
                                    requireOtherDocuments = reqOtherDocs,
                                    otherDocumentsText = if (reqOtherDocs) otherDocsText.ifBlank { null } else null
                                )
                            )
                            if (mode == RecruitmentPostEditorMode.EDIT && initialPost != null) {
                                viewModel.submitUpdateRecruitmentPost(
                                    briefId = initialPost.briefId,
                                    expectedVersion = currentVersion,
                                    content = contentInput,
                                    onSuccess = { onDismiss() }
                                )
                            } else {
                                viewModel.submitCreateRecruitmentPost(
                                    projectId = selectedProjectId,
                                    industrialParkId = selectedParkId,
                                    content = contentInput,
                                    onSuccess = { onDismiss() }
                                )
                            }
                        },
                        enabled = !busy && canSubmitCurrentMode,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("recruitment_editor_submit_button")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                busy -> "Đang lưu…"
                                mode == RecruitmentPostEditorMode.EDIT -> "Lưu thay đổi"
                                mode == RecruitmentPostEditorMode.REPOST -> "Đăng lại tin"
                                else -> "Đăng tin"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    readOnly: Boolean = false,
    supportingText: String? = null,
    testTag: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        readOnly = readOnly,
        supportingText = supportingText?.let { msg -> { Text(msg) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    )
}

@Composable
private fun EditorSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditorDropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextMuted
                    )
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = SemanticColors.TextSecondary
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (key, display) ->
                DropdownMenuItem(
                    text = { Text(display) },
                    trailingIcon = if (key == selectedKey) {
                        { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelect(key)
                    }
                )
            }
        }
    }
}
