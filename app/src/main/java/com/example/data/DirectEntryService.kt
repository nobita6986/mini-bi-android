package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe sticky idempotency key store:
 * Preserves the exact Idempotency-Key across retries of the same normalized payload/intent,
 * and clears it only after server confirmation or deterministic payload change.
 */
class IntentIdempotencyStore(
    private val keyGenerator: () -> String = { UUID.randomUUID().toString() }
) {
    private val keysByIntent = ConcurrentHashMap<String, String>()

    fun resolve(intentSignature: String): String {
        return keysByIntent.computeIfAbsent(intentSignature) { keyGenerator() }
    }

    fun clear(intentSignature: String) {
        keysByIntent.remove(intentSignature)
    }

    fun shouldPreserveForRetry(error: BackendApiException): Boolean {
        return error.kind == BackendFailureKind.NETWORK ||
            error.kind == BackendFailureKind.RATE_LIMITED ||
            error.kind == BackendFailureKind.SERVER_UNAVAILABLE
    }
}

object DirectEntryContract {
    const val CONTRACT_VERSION_V1_1 = "worker-profile/1.1"
    const val CONTRACT_VERSION_V1_2 = "worker-profile/1.2"
    const val TEMPORARY_LOAN_INTAKE_ENABLED: Boolean = false
    const val MAX_STAGE_BYTES = 10L * 1024L * 1024L
    const val SYSTEM_VENDOR_COLLABORATOR_ID = "__system_vendor__"
    const val PAYMENT_ACCOUNT_INVALID_MESSAGE_VI =
        "Số tài khoản chỉ gồm chữ cái không dấu và chữ số (1–64 ký tự, không chứa dấu cách)."

    val ALLOWED_STAGE_DOCUMENT_TYPES = setOf(
        "WORKER_PORTRAIT",
        "CCCD_FRONT",
        "CCCD_BACK",
        "EMPLOYMENT_CONTRACT",
        "BANK_QR"
    )

    val ALLOWED_WORKER_SCOPES = setOf(
        "managed",
        "recruited",
        "team",
        "all"
    )

    val ALLOWED_WORKER_PROVIDER_FILTERS = setOf(
        "hrp_direct",
        "hrp_ctv",
        "vendor"
    )

    val CANONICAL_CHANGE_TARGETS = setOf(
        "ENTRY_FIELD",
        "PAYMENT",
        "WORK_STATUS"
    )

    /** Synchronized with App BI `DIRECT_ENTRY_GENDER_OPTIONS` (Nam / Nữ / Khác). */
    val DIRECT_ENTRY_GENDER_OPTIONS = listOf("Nam", "Nữ", "Khác")

    /**
     * PR #101 HF1 masked phone guard: SQL emits `2 + **** + 4` (e.g. `"09****4567"`) with `phone_masked: true`
     * on lookup/profile responses, while search/entry detail omit `phone_masked`. Treat any `'*'` defensively as masked.
     */
    fun isMaskedPhone(phone: String?, phoneMaskedFlag: Boolean = false): Boolean =
        phoneMaskedFlag || phone?.contains('*') == true

    /** Synchronized with App BI `DIRECT_EDIT_DOCUMENT_TYPES` (`worker-operations-model.ts`). */
    val DIRECT_EDIT_DOCUMENT_TYPES = listOf(
        DirectEditDocumentTypeSpec(
            type = "WORKER_PORTRAIT",
            label = "Ảnh NLĐ",
            acceptMimeTypes = listOf("image/jpeg", "image/png")
        ),
        DirectEditDocumentTypeSpec(
            type = "CCCD_FRONT",
            label = "CCCD mặt trước",
            acceptMimeTypes = listOf("image/jpeg", "image/png", "application/pdf")
        ),
        DirectEditDocumentTypeSpec(
            type = "CCCD_BACK",
            label = "CCCD mặt sau",
            acceptMimeTypes = listOf("image/jpeg", "image/png", "application/pdf")
        ),
        DirectEditDocumentTypeSpec(
            type = "EMPLOYMENT_CONTRACT",
            label = "Hợp đồng lao động",
            acceptMimeTypes = listOf("image/jpeg", "image/png", "application/pdf")
        ),
        DirectEditDocumentTypeSpec(
            type = "BANK_QR",
            label = "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)",
            acceptMimeTypes = listOf("image/jpeg", "image/png")
        )
    )

    private val UUID_REGEX = Regex(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE
    )

    private val ISO_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val DMY_FLEX_DATE_REGEX = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})$")
    private val CANONICAL_NATIONAL_ID_REGEX = Regex("^(\\d{9}|\\d{12})$")
    private val CCCD_12_DIGITS_REGEX = Regex("^\\d{12}$")
    private val PAYMENT_ACCOUNT_DIGITS_REGEX = Regex("^[A-Za-z0-9]{1,64}$")

    fun isValidPaymentAccountNumber(raw: String): Boolean =
        PAYMENT_ACCOUNT_DIGITS_REGEX.matches(raw.trim())

    fun sanitizePaymentAccountNumberInput(raw: String): String =
        raw.filter { ch -> (ch in '0'..'9') || (ch in 'A'..'Z') || (ch in 'a'..'z') }.take(64)

    fun isImageOnlyDocumentType(documentType: String?): Boolean =
        documentType?.trim()?.uppercase(Locale.ROOT) in setOf("WORKER_PORTRAIT", "BANK_QR")
    private val SAFE_CATALOG_ID_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._:-]{0,127}$")
    private val EMPLOYEE_CODE_REGEX = Regex("^hrp-(\\d{4})-(\\d{6})$")
    private val LABOR_TYPE_KEY_REGEX = Regex("^[A-Z][A-Z0-9_]{0,63}$")
    private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALPHANUM_REGEX = Regex("[^a-z0-9]+")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun isUuid(raw: String): Boolean = UUID_REGEX.matches(raw.trim())

    fun isIsoDate(raw: String): Boolean = ISO_DATE_REGEX.matches(raw.trim())

    fun isValidSafeCatalogId(raw: String): Boolean {
        val cleaned = raw.trim()
        return cleaned.isNotEmpty() &&
            cleaned != SYSTEM_VENDOR_COLLABORATOR_ID &&
            SAFE_CATALOG_ID_REGEX.matches(cleaned)
    }

    fun workerSourceBadgeLabel(providerType: String?, collaboratorId: String?): String {
        return when {
            providerType?.trim()?.equals("vendor", ignoreCase = true) == true -> "Vendor"
            !collaboratorId.isNullOrBlank() -> "CTV"
            else -> "HRP"
        }
    }

    fun formatWorkerSourceLabel(
        providerType: String?,
        collaboratorId: String?,
        collaboratorDisplayName: String?
    ): String {
        val cleanProvider = providerType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            cleanProvider == "vendor" -> "Vendor"
            !collaboratorId.isNullOrBlank() -> {
                val ctvName = collaboratorDisplayName?.trim()?.ifEmpty { null } ?: collaboratorId.trim()
                "CTV · $ctvName"
            }
            cleanProvider == "hrp" || cleanProvider.isEmpty() -> "HRP"
            else -> providerType?.trim().orEmpty()
        }
    }

    fun formatCollaboratorLabelForEdit(
        collaboratorId: String?,
        collaboratorDisplayName: String?,
        catalog: DirectEntryCatalog?
    ): String {
        val cleanId = collaboratorId?.trim()?.ifEmpty { null } ?: return ""
        val fallbackName = collaboratorDisplayName?.trim()?.ifEmpty { null } ?: cleanId
        val matched = catalog?.collaborators?.firstOrNull { it.collaboratorId == cleanId }
        return when {
            matched != null && matched.active -> matched.displayName
            matched != null && !matched.active -> "${matched.displayName} (Ngừng HĐ)"
            catalog != null && catalog.supportsCollaborators -> "$fallbackName (Ngừng HĐ)"
            else -> fallbackName
        }
    }

    fun isValidUiOrIsoDate(rawDate: String): Boolean =
        runCatching { uiDateToIsoDate(rawDate) }.isSuccess

    fun isCanonicalNationalId(raw: String): Boolean =
        CANONICAL_NATIONAL_ID_REGEX.matches(raw.trim())

    fun isValidCccd12(raw: String): Boolean {
        val trimmed = raw.trim()
        return CCCD_12_DIGITS_REGEX.matches(trimmed) && trimmed != "000000000000"
    }

    fun normalizeBorrowedHolderName(raw: String): String {
        return java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFC)
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    fun isValidBorrowedHolderName(raw: String): Boolean {
        val normalized = normalizeBorrowedHolderName(raw)
        return normalized.length in 1..256 && !hasControlCharacter(normalized)
    }

    fun cleanCccdDigits(raw: String): String {
        return raw.replace(Regex("[\\s.-]+"), "")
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

    fun hasControlCharacter(raw: String): Boolean =
        raw.any { it.code < 32 || it.code == 127 }

    fun isFormulaLikeCell(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@')
    }

    fun isValidFreeDateText(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isEmpty() || (trimmed.length <= 10 && !isFormulaLikeCell(trimmed))
    }

    fun genderUiLabel(canonicalOrNull: String?): String {
        return when (canonicalOrNull?.trim()?.uppercase(Locale.ROOT)) {
            "MALE", "NAM" -> "Nam"
            "FEMALE", "NỮ" -> "Nữ"
            "OTHER", "KHÁC" -> "Khác"
            null, "" -> "—"
            else -> canonicalOrNull
        }
    }

    fun workStatusUiLabel(status: String?): String {
        return when (status?.trim()?.uppercase(Locale.ROOT)) {
            "ON" -> "Đang làm"
            "UNCONFIRMED" -> "Đang chờ việc"
            "OFF" -> "Đã nghỉ"
            null, "" -> "—"
            else -> status
        }
    }

    fun documentTypeUiLabel(documentType: String?): String {
        return when (documentType?.trim()?.uppercase(Locale.ROOT)) {
            "WORKER_PORTRAIT" -> "Ảnh chân dung"
            "CCCD_FRONT" -> "CCCD mặt trước"
            "CCCD_BACK" -> "CCCD mặt sau"
            "EMPLOYMENT_CONTRACT" -> "Hợp đồng lao động"
            "BANK_QR" -> "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)"
            else -> "Tài liệu đính kèm"
        }
    }

    fun allowedWorkStatusTargets(currentStatus: String?): List<String> {
        return when (currentStatus?.trim()?.uppercase(Locale.ROOT)) {
            "UNCONFIRMED" -> listOf("ON", "OFF")
            "ON" -> listOf("OFF")
            else -> emptyList()
        }
    }

    /**
     * Selectable status chips in Direct Edit dialog:
     * - ON (Đang làm): keep ON (when editing other fields) or transition ONLY to OFF (Đã nghỉ).
     * - UNCONFIRMED (Đang chờ việc): keep UNCONFIRMED, or transition to ON (Đang làm) / OFF (Đã nghỉ).
     * - OFF (Đã nghỉ): locked at OFF (cannot transition back to ON or UNCONFIRMED).
     */
    fun selectableDirectEditStatuses(currentStatus: String?): List<String> {
        return when (currentStatus?.trim()?.uppercase(Locale.ROOT)) {
            "UNCONFIRMED" -> listOf("UNCONFIRMED", "ON", "OFF")
            "ON" -> listOf("ON", "OFF")
            "OFF" -> listOf("OFF")
            else -> emptyList()
        }
    }

    fun defaultSeasonalLaborType(laborTypes: List<CatalogLaborTypeOption>): CatalogLaborTypeOption? {
        if (laborTypes.isEmpty()) return null
        val sorted = laborTypes.sortedBy { it.sortOrder }
        return sorted.firstOrNull {
            it.displayName.trim().equals("Thời vụ", ignoreCase = true) ||
                it.laborTypeKey.trim().equals("TEMPORARY", ignoreCase = true)
        } ?: sorted.firstOrNull {
            it.displayName.contains("thời vụ", ignoreCase = true) ||
                it.laborTypeKey.contains("SEASONAL", ignoreCase = true) ||
                it.laborTypeKey.contains("TEMP", ignoreCase = true)
        } ?: sorted.firstOrNull()
    }

    fun createDefaultWorkerDraft(
        catalog: DirectEntryCatalog? = null,
        localId: String = UUID.randomUUID().toString()
    ): NewWorkerEntryDraft {
        val defaultLabor = catalog?.let { defaultSeasonalLaborType(it.laborTypes) }
        return NewWorkerEntryDraft(
            localId = localId,
            laborTypeKey = defaultLabor?.laborTypeKey.orEmpty(),
            laborTypeDisplay = defaultLabor?.displayName.orEmpty(),
            firstWorkDateUi = todayUiInHcm(),
            employmentStatusUi = "Đang làm",
            genderUi = ""
        )
    }

    fun todayIsoInHcm(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }.format(Date())
    }

    fun todayUiInHcm(): String {
        return SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }.format(Date())
    }

    private fun validateStrictCalendarDate(year: Int, month: Int, day: Int) {
        if (year < 1900 || year > 2100) {
            throw IllegalArgumentException("Year out of bounds: $year")
        }
        val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            isLenient = false
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        // Trigger strict validation (rejects e.g. 2026-02-29 or month 13)
        cal.timeInMillis
    }

    fun uiDateToIsoDate(rawDate: String): String {
        val cleaned = rawDate.trim()
        if (cleaned.isEmpty()) {
            throw invalid("PROFILE_DATE_INVALID", "Ngày tháng không được để trống.")
        }
        return try {
            val (year, month, day) = if (cleaned.contains("/")) {
                val parts = cleaned.split("/")
                if (parts.size != 3 || parts[2].length != 4) {
                    throw IllegalArgumentException("Expected DD/MM/YYYY")
                }
                Triple(parts[2].toInt(), parts[1].toInt(), parts[0].toInt())
            } else {
                val match = ISO_DATE_REGEX.matchEntire(cleaned)
                    ?: throw IllegalArgumentException("Expected YYYY-MM-DD")
                Triple(
                    match.groupValues[1].toInt(),
                    match.groupValues[2].toInt(),
                    match.groupValues[3].toInt()
                )
            }
            validateStrictCalendarDate(year, month, day)
            "%04d-%02d-%02d".format(Locale.US, year, month, day)
        } catch (e: Exception) {
            throw invalid("PROFILE_DATE_INVALID", "Ngày '$cleaned' không đúng định dạng DD/MM/YYYY hợp lệ.", e)
        }
    }

    fun isoDateToUiDate(isoDate: String): String {
        val cleaned = isoDate.trim()
        return try {
            val match = ISO_DATE_REGEX.matchEntire(cleaned) ?: return cleaned
            val year = match.groupValues[1].toInt()
            val month = match.groupValues[2].toInt()
            val day = match.groupValues[3].toInt()
            validateStrictCalendarDate(year, month, day)
            "%02d/%02d/%04d".format(Locale.US, day, month, year)
        } catch (_: Exception) {
            cleaned
        }
    }

    fun normalizeStrictIsoDateOrNull(rawDate: String?): String? {
        val cleaned = rawDate?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val match = ISO_DATE_REGEX.matchEntire(cleaned) ?: return null
        return try {
            val year = match.groupValues[1].toInt()
            val month = match.groupValues[2].toInt()
            val day = match.groupValues[3].toInt()
            validateStrictCalendarDate(year, month, day)
            "%04d-%02d-%02d".format(Locale.US, year, month, day)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveSmartOffDateSuggestion(
        firstWorkDate: String?,
        suggestedOffDate: String? = null,
        subsequentEpisodeFirstWorkDate: String? = null,
        subsequentEpisodeProjectName: String? = null,
        transferTargetFirstWorkDate: String? = null,
        transferTargetProjectName: String? = null,
        todayIso: String = todayIsoInHcm()
    ): SmartOffDateSuggestionSpec {
        val safeToday = normalizeStrictIsoDateOrNull(todayIso) ?: todayIsoInHcm()
        val validFirstWork = normalizeStrictIsoDateOrNull(firstWorkDate)
        val validSuggestedOff = normalizeStrictIsoDateOrNull(suggestedOffDate)
        val validSubseqStart = normalizeStrictIsoDateOrNull(subsequentEpisodeFirstWorkDate)
        val validTransferStart = normalizeStrictIsoDateOrNull(transferTargetFirstWorkDate)

        val nextStart = validSubseqStart ?: validTransferStart
        val rawMax = if (nextStart != null) minOf(safeToday, nextStart) else safeToday
        val maxDateIso = if (validFirstWork != null && rawMax < validFirstWork) validFirstWork else rawMax

        val defaultOffDateIso = when {
            validSuggestedOff != null -> validSuggestedOff
            validTransferStart != null -> {
                val capped = minOf(safeToday, validTransferStart)
                if (validFirstWork != null) maxOf(validFirstWork, capped) else capped
            }
            validSubseqStart != null -> {
                val capped = minOf(safeToday, validSubseqStart)
                if (validFirstWork != null) maxOf(validFirstWork, capped) else capped
            }
            else -> safeToday
        }

        val nextProjectName = subsequentEpisodeProjectName?.trim()?.takeIf { it.isNotEmpty() }
            ?: transferTargetProjectName?.trim()?.takeIf { it.isNotEmpty() }

        val helperBannerVi = if (nextStart != null) {
            val nextStartUi = isoDateToUiDate(nextStart)
            val suggestedUi = isoDateToUiDate(defaultOffDateIso)
            if (nextProjectName != null) {
                "NLĐ đã sang dự án $nextProjectName từ $nextStartUi. Hệ thống gợi ý ngày nghỉ $suggestedUi để không trùng đợt làm việc (có thể chọn ngày sớm hơn nếu NLĐ nghỉ trước đó)."
            } else {
                "NLĐ đã có đợt làm việc mới từ $nextStartUi. Hệ thống gợi ý ngày nghỉ $suggestedUi để không trùng đợt làm việc (có thể chọn ngày sớm hơn nếu NLĐ nghỉ trước đó)."
            }
        } else {
            null
        }

        return SmartOffDateSuggestionSpec(
            defaultOffDateIso = defaultOffDateIso,
            minDateIso = validFirstWork,
            maxDateIso = maxDateIso,
            nextEpisodeFirstWorkDateIso = nextStart,
            nextEpisodeProjectName = nextProjectName,
            helperBannerVi = helperBannerVi
        )
    }

    fun mapProviderType(rawProvider: String): String {
        return when (rawProvider.trim().lowercase(Locale.ROOT)) {
            "hrp" -> "hrp"
            "vendor" -> "vendor"
            else -> throw invalid("BATCH_INVALID", "Nguồn tuyển dụng phải là HRP hoặc Vendor.")
        }
    }

    fun mapGender(genderUi: String): JSONObject {
        val canonical = mapFlatGender(genderUi) ?: return JSONObject().put("state", "omitted")
        return JSONObject()
            .put("state", "provided")
            .put("value", canonical)
    }

    fun mapFlatGender(genderUi: String): String? {
        val trimmed = genderUi.trim()
        if (trimmed.isEmpty()) return null
        return when (trimmed.uppercase(Locale.ROOT)) {
            "NAM", "MALE" -> "MALE"
            "NỮ", "NU", "FEMALE" -> "FEMALE"
            "KHÁC", "KHAC", "OTHER" -> "OTHER"
            else -> throw invalid("WORKER_GENDER_INVALID", "Giới tính chỉ hỗ trợ Nam, Nữ hoặc Khác.")
        }
    }

    fun isValidIdempotencyKey128(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 128 && !hasControlCharacter(trimmed)
    }

    fun isNumericCccdOrCmndQuery(raw: String): Boolean {
        return CANONICAL_NATIONAL_ID_REGEX.matches(raw.trim())
    }

    fun intakeConfirmationUiLabel(status: String?): String? {
        return when (status?.trim()?.uppercase(Locale.ROOT)) {
            "PENDING" -> "Chờ xác nhận"
            "CONFIRMED" -> "Đã xác nhận"
            else -> null
        }
    }

    fun mapInitialEmploymentStatus(statusUi: String): JSONObject {
        val canonical = when (statusUi.trim()) {
            "Đang làm", "ON" -> "ON"
            "Đang chờ việc", "UNCONFIRMED" -> "UNCONFIRMED"
            else -> throw invalid("BATCH_INVALID", "Trạng thái khởi tạo chỉ hỗ trợ Đang làm hoặc Đang chờ việc.")
        }
        return JSONObject().put("initial_status", canonical)
    }

    fun optionalTextField(raw: String, maxLength: Int = Int.MAX_VALUE): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return JSONObject().put("state", "omitted")
        }
        if (trimmed.length > maxLength) {
            throw invalid("BATCH_INVALID", "Nội dung nhập vượt quá độ dài tối đa ($maxLength ký tự).")
        }
        return JSONObject()
            .put("state", "provided")
            .put("value", trimmed)
    }

    /**
     * Synchronized with App BI `optionalFreeDate` (`full-profile-contract.ts:152` & `worker-profile-paste.ts:236`):
     * `date_of_birth` and `national_id_issued_at` are plain text up to 10 characters; raw text is preserved
     * without ISO date conversion.
     */
    fun optionalFreeDateField(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return JSONObject().put("state", "omitted")
        }
        if (isFormulaLikeCell(trimmed)) {
            throw invalid("PASTE_FORMULA_CELL", "Trường ngày không chấp nhận ký tự công thức đầu dòng.")
        }
        if (trimmed.length > 10) {
            throw invalid("PASTE_TEXT_TOO_LONG", "Trường ngày tối đa 10 ký tự (ví dụ DD/MM/YYYY).")
        }
        return JSONObject()
            .put("state", "provided")
            .put("value", trimmed)
    }

    fun optionalNationalIdField(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return JSONObject().put("state", "omitted")
        }
        if (!isCanonicalNationalId(trimmed)) {
            throw invalid("NATIONAL_ID_INVALID", "Số CCCD/CMND phải gồm đúng 9 hoặc 12 chữ số.")
        }
        return JSONObject()
            .put("state", "provided")
            .put("value", trimmed)
    }

    fun requiredNationalId12Field(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!isValidCccd12(trimmed)) {
            throw invalid("NATIONAL_ID_INVALID", "Số CCCD bắt buộc gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu).")
        }
        return JSONObject()
            .put("state", "provided")
            .put("value", trimmed)
    }

    fun optionalDateField(uiOrIsoDate: String): JSONObject {
        val trimmed = uiOrIsoDate.trim()
        return if (trimmed.isEmpty()) {
            JSONObject().put("state", "omitted")
        } else {
            JSONObject()
                .put("state", "provided")
                .put("value", uiDateToIsoDate(trimmed))
        }
    }

    fun buildAccountMetadataPayment(
        accountNumber: String,
        bankName: String,
        accountHolderName: String
    ): Any {
        val acc = accountNumber.trim()
        val bank = bankName.trim()
        val holder = accountHolderName.trim()
        if (acc.isEmpty() && bank.isEmpty() && holder.isEmpty()) {
            return JSONObject.NULL
        }
        if (acc.isNotEmpty() && !PAYMENT_ACCOUNT_DIGITS_REGEX.matches(acc)) {
            throw invalid("PAYMENT_DETAILS_INVALID", PAYMENT_ACCOUNT_INVALID_MESSAGE_VI)
        }
        if (acc.length > 64 || hasControlCharacter(acc) ||
            bank.length > 256 || hasControlCharacter(bank) ||
            holder.length > 256 || hasControlCharacter(holder)
        ) {
            throw invalid("PAYMENT_DETAILS_INVALID", "Thông tin tài khoản ngân hàng không hợp lệ hoặc vượt quá giới hạn ký tự.")
        }
        return JSONObject().apply {
            put("state", "provided")
            if (acc.isNotEmpty()) put("account_number", acc)
            if (bank.isNotEmpty()) put("bank_name", bank)
            if (holder.isNotEmpty()) put("account_holder_name", holder)
        }
    }

    fun buildFullProfileV11Payload(drafts: List<NewWorkerEntryDraft>): JSONObject =
        buildFullProfileV12Payload(drafts)

    fun buildFullProfileV12Payload(drafts: List<NewWorkerEntryDraft>): JSONObject {
        if (drafts.isEmpty()) {
            throw invalid("BATCH_SIZE_INVALID", "Cần ít nhất 1 hồ sơ hợp lệ để gửi lên máy chủ.")
        }
        val rowsArray = JSONArray()
        for (draft in drafts) {
            val projectId = draft.projectId.trim()
            val recruiterId = draft.recruiterId.trim()
            val laborType = draft.laborTypeKey.trim()
            val displayName = draft.fullName.trim()
            val sourceMode = draft.effectiveSourceMode
                ?: throw invalid("BATCH_INVALID", "Nguồn tuyển dụng phải là HRP trực tiếp, Vendor hoặc CTV.")
            val collaboratorId = draft.collaboratorId.trim()

            if (!SAFE_CATALOG_ID_REGEX.matches(projectId) ||
                !UUID_REGEX.matches(recruiterId) ||
                laborType.isEmpty() ||
                draft.fullName.length > 256 ||
                isFormulaLikeCell(displayName)
            ) {
                throw invalid("BATCH_INVALID", "Vui lòng chọn đầy đủ Dự án, Người tuyển, Loại hình LĐ từ danh mục (Họ tên không bắt buộc, tối đa 256 ký tự).")
            }
            if (sourceMode == WorkerSourceMode.CTV && !isValidSafeCatalogId(collaboratorId)) {
                throw invalid("COLLABORATOR_INVALID", "Khi chọn nguồn CTV, vui lòng chọn Cộng tác viên hợp lệ từ danh mục.")
            }
            val borrowedName = if (draft.isBorrowedId) normalizeBorrowedHolderName(draft.borrowedHolderFullName) else ""
            val borrowedCccd = if (draft.isBorrowedId) cleanCccdDigits(draft.borrowedHolderCccd) else ""
            if (draft.isBorrowedId) {
                if (borrowedName.length !in 1..256 || hasControlCharacter(borrowedName)) {
                    throw invalid("BORROWED_HOLDER_NAME_REQUIRED", "Vui lòng nhập họ tên người cho mượn CCCD.")
                }
                if (!isValidCccd12(borrowedCccd)) {
                    throw invalid(
                        "BORROWED_HOLDER_CCCD_INVALID",
                        "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
                    )
                }
            }
            val nationalIdPayload = if (draft.isBorrowedId && draft.cccd.trim().isEmpty()) {
                JSONObject().put("state", "omitted")
            } else {
                requiredNationalId12Field(draft.cccd)
            }

            val rowObj = JSONObject().apply {
                put("project_id", projectId)
                put("first_work_date", uiDateToIsoDate(draft.firstWorkDateUi))
                put("provider_type", mapProviderType(sourceMode.wireProviderType))
                put("recruiter_id", recruiterId)
                if (sourceMode == WorkerSourceMode.CTV) {
                    put("collaborator_id", collaboratorId)
                }
                put("labor_type", laborType)
                put("display_name", displayName)
                put(
                    "worker",
                    JSONObject().apply {
                        put("gender", mapGender(draft.genderUi))
                        put("date_of_birth", optionalFreeDateField(draft.birthDateUi))
                        put("national_id", nationalIdPayload)
                        put("national_id_issued_at", optionalFreeDateField(draft.cccdIssueDateUi))
                        put("national_id_issued_place", optionalTextField(draft.cccdIssuePlace, 256))
                        put("address", optionalTextField(draft.address, 1024))
                        put("phone", optionalTextField(draft.phone, 64))
                    }
                )
                if (draft.isBorrowedId) {
                    put("is_borrowed_id", true)
                    put("borrowed_holder_full_name", borrowedName)
                    put("borrowed_holder_cccd", borrowedCccd)
                }
                put("general_note", optionalTextField(draft.note, 4000))
                put(
                    "payment",
                    buildAccountMetadataPayment(
                        accountNumber = draft.bankAccountNumber,
                        bankName = draft.bankName,
                        accountHolderName = draft.bankAccountHolder
                    )
                )
                put("employment", mapInitialEmploymentStatus(draft.employmentStatusUi))

                draft.portraitStage?.stageId?.trim()?.takeIf { it.isNotEmpty() }?.let { portraitStageId ->
                    put("portrait_stage_id", portraitStageId)
                }

                val docStages = JSONObject()
                draft.cccdFrontStage?.stageId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    docStages.put("CCCD_FRONT", it)
                }
                draft.cccdBackStage?.stageId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    docStages.put("CCCD_BACK", it)
                }
                draft.contractStage?.stageId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    docStages.put("EMPLOYMENT_CONTRACT", it)
                }
                draft.bankQrStage?.stageId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    docStages.put("BANK_QR", it)
                }
                if (docStages.length() > 0) {
                    put("document_stage_ids", docStages)
                }
            }
            rowsArray.put(rowObj)
        }
        return JSONObject()
            .put("contract_version", CONTRACT_VERSION_V1_2)
            .put("rows", rowsArray)
    }

    fun buildChangeRequestPayload(
        entryId: String,
        targetKind: String,
        expectedVersion: Int,
        proposal: JSONObject,
        reason: String?,
        idempotencyKey: String
    ): JSONObject {
        if (!UUID_REGEX.matches(entryId.trim())) {
            throw invalid("CHANGE_REQUEST_INVALID", "Mã hồ sơ (entry_id) không hợp lệ.")
        }
        if (targetKind !in CANONICAL_CHANGE_TARGETS) {
            throw invalid("CHANGE_REQUEST_INVALID", "Loại đề xuất thay đổi không hợp lệ: $targetKind")
        }
        if (expectedVersion < 1) {
            throw invalid("CHANGE_REQUEST_INVALID", "Phiên bản đối chiếu không hợp lệ.")
        }
        if (proposal.length() == 0) {
            throw invalid("CHANGE_REQUEST_INVALID", "Nội dung đề xuất chưa có thay đổi.")
        }
        if (idempotencyKey.isBlank() || idempotencyKey.length > 128 || hasControlCharacter(idempotencyKey)) {
            throw invalid("CHANGE_REQUEST_INVALID", "Thiếu khóa chống trùng lặp (idempotency_key).")
        }
        if (reason != null && reason.length > 4000) {
            throw invalid("CHANGE_REQUEST_INVALID", "Lý do đề xuất tối đa 4000 ký tự.")
        }
        val normalizedReason = reason?.trim()?.ifEmpty { null }
        val itemObj = JSONObject()
            .put("entry_id", entryId.trim())
            .put("target_kind", targetKind)
            .put("expected_version", expectedVersion)
            .put("proposal", proposal)

        return JSONObject()
            .put("items", JSONArray().put(itemObj))
            .put("reason", normalizedReason ?: JSONObject.NULL)
            .put("idempotency_key", idempotencyKey)
    }

    fun buildEntryFieldChangeProposal(
        baselineWorker: WorkerProfileEntity,
        baselineDetail: WorkerEntryDetail?,
        projectId: String,
        firstWorkDateUi: String,
        laborTypeKey: String,
        displayName: String,
        phone: String,
        sourceMode: WorkerSourceMode? = null,
        recruiterId: String? = null,
        collaboratorId: String? = null
    ): JSONObject {
        return JSONObject().apply {
            val baseProj = baselineDetail?.projectId ?: baselineWorker.projectId
            if (projectId.isNotBlank() && projectId.trim() != baseProj) {
                put("project_id", projectId.trim())
            }
            val isoFirst = uiDateToIsoDate(firstWorkDateUi)
            val baseFirst = baselineDetail?.firstWorkDate ?: baselineWorker.firstWorkDate
            if (isoFirst != baseFirst) {
                put("first_work_date", isoFirst)
            }
            val baseLabor = baselineDetail?.laborType ?: baselineWorker.laborType
            if (laborTypeKey.isNotBlank() && laborTypeKey.trim() != baseLabor) {
                put("labor_type", laborTypeKey.trim())
            }
            val baseRecruiterId = (baselineDetail?.recruiterId ?: baselineWorker.recruiterId).trim()
            if (recruiterId != null) {
                val cleanRecruiterId = recruiterId.trim()
                if (cleanRecruiterId != baseRecruiterId) {
                    if (!UUID_REGEX.matches(cleanRecruiterId)) {
                        throw invalid("WORKER_INVALID", "Người tuyển đã chọn không hợp lệ. Vui lòng chọn lại người tuyển từ danh sách.")
                    }
                    put("recruiter_id", cleanRecruiterId)
                }
            }
            val baseCollabId = (baselineDetail?.collaboratorId ?: baselineWorker.collaboratorId)?.trim()?.ifEmpty { null }
            when (sourceMode) {
                WorkerSourceMode.CTV -> {
                    val cleanCollabId = collaboratorId?.trim()?.ifEmpty { null }
                        ?: throw invalid("WORKER_INVALID", "Khi chọn nguồn CTV, vui lòng chọn Cộng tác viên từ danh mục.")
                    if (cleanCollabId != baseCollabId) {
                        if (!isValidSafeCatalogId(cleanCollabId)) {
                            throw invalid("WORKER_INVALID", "Cộng tác viên đã chọn không hợp lệ.")
                        }
                        put("collaborator_id", cleanCollabId)
                    }
                }
                WorkerSourceMode.HRP_DIRECT, WorkerSourceMode.VENDOR -> {
                    if (baseCollabId != null) {
                        // Explicit JSONObject.NULL is mandatory in org.json.JSONObject to emit "collaborator_id":null
                        put("collaborator_id", JSONObject.NULL)
                    }
                }
                null -> Unit
            }
            val baselinePhoneMasked = baselineDetail != null &&
                isMaskedPhone(baselineDetail.phone, baselineDetail.phoneMasked)
            val cleanPhoneInput = phone.trim()
            if (cleanPhoneInput.contains('*')) {
                throw invalid("WORKER_PHONE_INVALID", "Số điện thoại không hợp lệ (không được chứa ký tự che *).")
            }
            val phoneChanged = if (baselinePhoneMasked) {
                cleanPhoneInput.isNotEmpty()
            } else {
                cleanPhoneInput != baselineDetail?.phone.orEmpty().trim()
            }
            if (baselineDetail != null &&
                (displayName.trim() != baselineDetail.displayName || phoneChanged)
            ) {
                val cleanName = displayName.trim()
                if (cleanName.isEmpty() || cleanName.length > 256) {
                    throw IllegalArgumentException("Họ và tên NLĐ không được để trống (tối đa 256 ký tự).")
                }
                val safeNationalId = baselineDetail.nationalId?.trim()
                    ?.takeIf { isCanonicalNationalId(it) }
                    .orEmpty()
                val phoneField = if (baselinePhoneMasked && cleanPhoneInput.isEmpty()) {
                    JSONObject().put("state", "omitted")
                } else {
                    optionalTextField(cleanPhoneInput, maxLength = 64)
                }
                put(
                    "worker_details",
                    JSONObject().apply {
                        put("display_name", cleanName)
                        put("date_of_birth", optionalFreeDateField(baselineDetail.dateOfBirth.orEmpty()))
                        put("national_id", optionalNationalIdField(safeNationalId))
                        put("address", optionalTextField(baselineDetail.address.orEmpty(), maxLength = 1024))
                        put("phone", phoneField)
                    }
                )
            }
        }
    }

    fun buildPaymentChangeProposal(
        state: String,
        accountNumber: String?,
        bankId: String?,
        accountHolderName: String?
    ): JSONObject {
        return if (state == "provided") {
            val acc = accountNumber?.trim().orEmpty()
            val bank = bankId?.trim().orEmpty()
            val holder = accountHolderName?.trim().orEmpty()
            if (acc.isEmpty() || bank.isEmpty() || holder.isEmpty()) {
                throw invalid("PAYMENT_INVALID", "Cần nhập đủ Số tài khoản, Ngân hàng từ danh mục và Chủ tài khoản.")
            }
            if (!PAYMENT_ACCOUNT_DIGITS_REGEX.matches(acc)) {
                throw invalid("PAYMENT_INVALID", PAYMENT_ACCOUNT_INVALID_MESSAGE_VI)
            }
            if (!SAFE_CATALOG_ID_REGEX.matches(bank)) {
                throw invalid("PAYMENT_INVALID", "Mã ngân hàng không hợp lệ.")
            }
            if (holder.length > 256 || hasControlCharacter(holder)) {
                throw invalid("PAYMENT_INVALID", "Tên chủ tài khoản không hợp lệ (tối đa 256 ký tự).")
            }
            JSONObject()
                .put("state", "provided")
                .put("account_number", acc)
                .put("bank_id", bank)
                .put("account_holder_name", holder)
        } else {
            JSONObject()
                .put("state", state)
                .put("account_number", JSONObject.NULL)
                .put("bank_id", JSONObject.NULL)
                .put("account_holder_name", JSONObject.NULL)
        }
    }

    fun buildWorkStatusChangeProposal(
        status: String,
        effectiveDateUiOrIso: String,
        leaveReason: String?,
        baselineStatus: String? = null,
        baselineEffectiveDateIso: String? = null
    ): JSONObject {
        if (status !in setOf("ON", "UNCONFIRMED", "OFF")) {
            throw invalid("STATUS_INVALID", "Trạng thái làm việc không hợp lệ.")
        }
        if (baselineStatus != null) {
            val allowed = allowedWorkStatusTargets(baselineStatus)
            if (status !in allowed) {
                throw invalid(
                    "STATUS_TRANSITION_INVALID",
                    "Chuyển trạng thái từ ${workStatusUiLabel(baselineStatus)} sang ${workStatusUiLabel(status)} không được máy chủ hỗ trợ."
                )
            }
        }
        val isoDate = uiDateToIsoDate(effectiveDateUiOrIso)
        if (!baselineEffectiveDateIso.isNullOrBlank() && isoDate < baselineEffectiveDateIso) {
            throw invalid(
                "STATUS_DATE_INVALID",
                "Ngày hiệu lực không được nhỏ hơn ngày hiệu lực hiện tại (${isoDateToUiDate(baselineEffectiveDateIso)})."
            )
        }
        return if (status == "OFF") {
            val reasonText = leaveReason?.trim().orEmpty()
            if (reasonText.isEmpty() || reasonText.length > 4000) {
                throw invalid("STATUS_REASON_REQUIRED", "Trạng thái Đã nghỉ bắt buộc nhập lý do nghỉ (tối đa 4000 ký tự).")
            }
            JSONObject()
                .put("status", "OFF")
                .put("effective_date", isoDate)
                .put("leave_reason", reasonText)
        } else {
            JSONObject()
                .put("status", status)
                .put("effective_date", isoDate)
                .put("leave_reason", JSONObject.NULL)
        }
    }

    fun requiresPrivilegedEditReasonForStatusPatch(
        baselineStatus: String?,
        baselineEffectiveDate: String?,
        patch: JSONObject,
        baselineLeaveReason: String? = null
    ): Boolean {
        val normBase = baselineStatus?.trim()?.uppercase(Locale.ROOT) ?: return false
        if (normBase != "OFF") return false
        val empObj = patch.optJSONObject("employment_status") ?: return false
        val nextStatus = empObj.optString("status", "").trim().uppercase(Locale.ROOT)
        val nextEffDate = empObj.optString("effective_date", "").trim()
        val nextLeaveReason = empObj.optNullableString("leave_reason")
        val isReopen = nextStatus == "ON" || nextStatus == "UNCONFIRMED"
        val isLeaveDateEdited = nextStatus == "OFF" &&
            nextEffDate.isNotEmpty() &&
            (baselineEffectiveDate.isNullOrBlank() || nextEffDate != baselineEffectiveDate.trim())
        val isLeaveReasonEdited = nextStatus == "OFF" &&
            !nextLeaveReason.isNullOrBlank() &&
            (baselineLeaveReason == null || nextLeaveReason != baselineLeaveReason.trim())
        // BE direct_entry_privileged_edit requires non-empty reason for ANY employment_status patch on an OFF entry
        return isReopen || isLeaveDateEdited || isLeaveReasonEdited || nextStatus == "OFF"
    }

    fun buildPrivilegedEditPayload(
        expectedEntryVersion: Int,
        patch: JSONObject,
        reason: String?,
        baselineEmploymentStatus: String? = null,
        baselineEffectiveDate: String? = null,
        baselineLeaveReason: String? = null
    ): JSONObject {
        if (expectedEntryVersion < 1) {
            throw invalid("PRIVILEGED_EDIT_INVALID", "Phiên bản hồ sơ không hợp lệ.")
        }
        if (patch.length() == 0) {
            throw invalid("PRIVILEGED_EDIT_INVALID", "Chưa có trường thay đổi nào để cập nhật.")
        }
        if (reason != null && reason.length > 1000) {
            throw invalid("PRIVILEGED_EDIT_INVALID", "Lý do chỉnh sửa trực tiếp tối đa 1000 ký tự.")
        }
        val normalizedReason = reason?.trim()?.ifEmpty { null }
        if (requiresPrivilegedEditReasonForStatusPatch(
                baselineStatus = baselineEmploymentStatus,
                baselineEffectiveDate = baselineEffectiveDate,
                patch = patch,
                baselineLeaveReason = baselineLeaveReason
            ) && normalizedReason == null
        ) {
            throw invalid(
                "WORKER_EDIT_REASON_REQUIRED",
                "Vui lòng nhập lý do khi khôi phục hoặc chỉnh sửa trạng thái nghỉ việc."
            )
        }
        return JSONObject()
            .put("expected_entry_version", expectedEntryVersion)
            .put("patch", patch)
            .put("reason", normalizedReason ?: JSONObject.NULL)
    }

    fun buildPrivilegedEditEmploymentStatus(
        status: String,
        effectiveDateUiOrIso: String,
        leaveReason: String?,
        baselineStatus: String? = null
    ): JSONObject {
        if (status !in setOf("ON", "UNCONFIRMED", "OFF")) {
            throw invalid("PRIVILEGED_EDIT_INVALID", "Trạng thái làm việc không hợp lệ.")
        }
        val normalizedBaseline = baselineStatus?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        if (normalizedBaseline != null && status != normalizedBaseline) {
            val allowed = allowedWorkStatusTargets(normalizedBaseline)
            if (status !in allowed) {
                throw invalid(
                    "STATUS_TRANSITION_INVALID",
                    "Chuyển trạng thái từ ${workStatusUiLabel(normalizedBaseline)} sang ${workStatusUiLabel(status)} không được phép."
                )
            }
        }
        val isoDate = uiDateToIsoDate(effectiveDateUiOrIso)
        return if (status == "OFF") {
            val reasonText = leaveReason?.trim().orEmpty()
            if (reasonText.isEmpty() || reasonText.length > 4000) {
                throw invalid("OFF_REQUIRES_DATE_AND_REASON", "Trạng thái Đã nghỉ bắt buộc nhập lý do nghỉ (tối đa 4000 ký tự).")
            }
            JSONObject()
                .put("status", "OFF")
                .put("effective_date", isoDate)
                .put("leave_reason", reasonText)
        } else {
            // Note: privileged-edit-api.ts rejects leave_reason unless undefined when status != "OFF"
            JSONObject()
                .put("status", status)
                .put("effective_date", isoDate)
        }
    }

    /**
     * Canonical VietQR bank catalog synchronized with App BI `vietqr-bank-catalog.ts` (all 60 entries).
     */
    val VIETQR_BANK_CATALOG: List<VietQrBankCatalogDefinition> = listOf(
        VietQrBankCatalogDefinition("ICB", "ICB", "VietinBank", "Ngân hàng TMCP Công thương Việt Nam", "970415", listOf("CTG", "VIETINBANK")),
        VietQrBankCatalogDefinition("VCB", "VCB", "Vietcombank", "Ngân hàng TMCP Ngoại Thương Việt Nam", "970436", listOf("VIETCOMBANK")),
        VietQrBankCatalogDefinition("BIDV", "BIDV", "BIDV", "Ngân hàng TMCP Đầu tư và Phát triển Việt Nam", "970418"),
        VietQrBankCatalogDefinition("VBA", "VBA", "Agribank", "Ngân hàng Nông nghiệp và Phát triển Nông thôn Việt Nam", "970405", listOf("AGRIBANK", "VBARD")),
        VietQrBankCatalogDefinition("OCB", "OCB", "OCB", "Ngân hàng TMCP Phương Đông", "970448", listOf("PHUONG DONG")),
        VietQrBankCatalogDefinition("MB", "MB", "MBBank", "Ngân hàng TMCP Quân đội", "970422", listOf("MBBANK", "QUAN DOI")),
        VietQrBankCatalogDefinition("TCB", "TCB", "Techcombank", "Ngân hàng TMCP Kỹ thương Việt Nam", "970407", listOf("TECHCOMBANK", "KY THUONG")),
        VietQrBankCatalogDefinition("ACB", "ACB", "ACB", "Ngân hàng TMCP Á Châu", "970416", listOf("A CHAU")),
        VietQrBankCatalogDefinition("VPB", "VPB", "VPBank", "Ngân hàng TMCP Việt Nam Thịnh Vượng", "970432", listOf("VPBANK", "VIET NAM THINH VUONG")),
        VietQrBankCatalogDefinition("TPB", "TPB", "TPBank", "Ngân hàng TMCP Tiên Phong", "970423", listOf("TPBANK", "TIEN PHONG")),
        VietQrBankCatalogDefinition("STB", "STB", "Sacombank", "Ngân hàng TMCP Sài Gòn Thương Tín", "970403", listOf("SACOMBANK", "SAI GON THUONG TIN")),
        VietQrBankCatalogDefinition("HDB", "HDB", "HDBank", "Ngân hàng TMCP Phát triển Thành phố Hồ Chí Minh", "970437", listOf("HDBANK")),
        VietQrBankCatalogDefinition("VCCB", "VCCB", "VietCapitalBank", "Ngân hàng TMCP Bản Việt", "970454", listOf("BVBANK", "BAN VIET", "VIETCAPITALBANK")),
        VietQrBankCatalogDefinition("SCB", "SCB", "SCB", "Ngân hàng TMCP Sài Gòn", "970429", listOf("SAI GON")),
        VietQrBankCatalogDefinition("VIB", "VIB", "VIB", "Ngân hàng TMCP Quốc tế Việt Nam", "970441", listOf("QUOC TE VIET NAM")),
        VietQrBankCatalogDefinition("SHB", "SHB", "SHB", "Ngân hàng TMCP Sài Gòn - Hà Nội", "970443", listOf("SAI GON HA NOI")),
        VietQrBankCatalogDefinition("EIB", "EIB", "Eximbank", "Ngân hàng TMCP Xuất Nhập khẩu Việt Nam", "970431", listOf("EXIMBANK", "XUAT NHAP KHAU")),
        VietQrBankCatalogDefinition("MSB", "MSB", "MSB", "Ngân hàng TMCP Hàng Hải Việt Nam", "970426", listOf("MARITIMEBANK", "HANG HAI")),
        VietQrBankCatalogDefinition("CAKE", "CAKE", "CAKE", "TMCP Việt Nam Thịnh Vượng - Ngân hàng số CAKE by VPBank", "546034", listOf("CAKE BY VPBANK")),
        VietQrBankCatalogDefinition("UBANK", "Ubank", "Ubank", "TMCP Việt Nam Thịnh Vượng - Ngân hàng số Ubank by VPBank", "546035", listOf("UBANK BY VPBANK")),
        VietQrBankCatalogDefinition("VIKKI", "VIKKI", "Vikki", "Ngân hàng TNHH MTV Số Vikki", "970406", listOf("DONGABANK", "DAB", "DONG A", "VIKKI BY HDBANK")),
        VietQrBankCatalogDefinition("TIMO", "TIMO", "Timo", "Ngân hàng số Timo by Ban Viet Bank (Timo by Ban Viet Bank)", "963388", listOf("TIMO BY BAN VIET BANK")),
        VietQrBankCatalogDefinition("VNPTMONEY", "VNPTMONEY", "VNPTMoney", "Trung tâm Dịch vụ tài chính số VNPT - Chi nhánh Tổng công ty truyền thông", "971011", listOf("VNPT MONEY")),
        VietQrBankCatalogDefinition("VIETTEL_PAY", "VIETTEL PAY", "ViettelMoney", "Tổng Công ty Dịch vụ số Viettel - Chi nhánh tập đoàn công nghiệp viễn thông Quân Đội", "971005", listOf("VIETTELMONEY", "VIETTEL MONEY", "VIETTELPAY")),
        VietQrBankCatalogDefinition("SGICB", "SGICB", "SaigonBank", "Ngân hàng TMCP Sài Gòn Công Thương", "970400", listOf("SAIGONBANK", "SAI GON CONG THUONG")),
        VietQrBankCatalogDefinition("BAB", "BAB", "BacABank", "Ngân hàng TMCP Bắc Á", "970409", listOf("BACABANK", "BAC A")),
        VietQrBankCatalogDefinition("PVCB", "PVCB", "PVcomBank", "Ngân hàng TMCP Đại Chúng Việt Nam", "970412", listOf("PVCOMBANK", "DAI CHUNG")),
        VietQrBankCatalogDefinition("PVDB", "PVDB", "PVcomBank Pay", "Ngân hàng TMCP Đại Chúng Việt Nam Ngân hàng số", "971133", listOf("PVCOMBANK PAY")),
        VietQrBankCatalogDefinition("PBVN", "PBVN", "PublicBank", "Ngân hàng TNHH MTV Public Việt Nam", "970439", listOf("PUBLICBANK", "PUBLIC BANK", "VID PUBLIC")),
        VietQrBankCatalogDefinition("MBV", "MBV", "MBV", "Ngân hàng TNHH MTV Việt Nam Hiện Đại", "970414", listOf("OCEANBANK", "DAI DUONG", "VIET NAM HIEN DAI")),
        VietQrBankCatalogDefinition("NCB", "NCB", "NCB", "Ngân hàng TMCP Quốc Dân", "970419", listOf("QUOC DAN")),
        VietQrBankCatalogDefinition("SHBVN", "SHBVN", "ShinhanBank", "Ngân hàng TNHH MTV Shinhan Việt Nam", "970424", listOf("SHINHAN", "SHINHANBANK")),
        VietQrBankCatalogDefinition("ABB", "ABB", "ABBANK", "Ngân hàng TMCP An Bình", "970425", listOf("ABBANK", "AN BINH")),
        VietQrBankCatalogDefinition("VAB", "VAB", "VietABank", "Ngân hàng TMCP Việt Á", "970427", listOf("VIETABANK", "VIET A")),
        VietQrBankCatalogDefinition("NAB", "NAB", "NamABank", "Ngân hàng TMCP Nam Á", "970428", listOf("NAMABANK", "NAM A")),
        VietQrBankCatalogDefinition("PGB", "PGB", "PGBank", "Ngân hàng TMCP Thịnh vượng và Phát triển", "970430", listOf("PGBANK", "XANG DAU PETROLIMEX")),
        VietQrBankCatalogDefinition("VIETBANK", "VIETBANK", "VietBank", "Ngân hàng TMCP Việt Nam Thương Tín", "970433", listOf("VIET NAM THUONG TIN")),
        VietQrBankCatalogDefinition("BVB", "BVB", "BaoVietBank", "Ngân hàng TMCP Bảo Việt", "970438", listOf("BAOVIETBANK", "BAO VIET")),
        VietQrBankCatalogDefinition("SEAB", "SEAB", "SeABank", "Ngân hàng TMCP Đông Nam Á", "970440", listOf("SEABANK", "DONG NAM A")),
        VietQrBankCatalogDefinition("COOPBANK", "COOPBANK", "COOPBANK", "Ngân hàng Hợp tác xã Việt Nam", "970446", listOf("HOP TAC XA")),
        VietQrBankCatalogDefinition("LPB", "LPB", "LPBank", "Ngân hàng TMCP Lộc Phát Việt Nam", "970449", listOf("LPBANK", "LIENVIETPOSTBANK", "LOC PHAT", "BUU DIEN LIEN VIET")),
        VietQrBankCatalogDefinition("KLB", "KLB", "KienLongBank", "Ngân hàng TMCP Kiên Long", "970452", listOf("KIENLONGBANK", "KIEN LONG")),
        VietQrBankCatalogDefinition("KBANK", "KBank", "KBank", "Ngân hàng Đại chúng TNHH Kasikornbank", "668888", listOf("KASIKORNBANK", "KBANK HCM")),
        VietQrBankCatalogDefinition("KBHN", "KBHN", "KookminHN", "Ngân hàng Kookmin - Chi nhánh Hà Nội", "970462", listOf("KOOKMIN HN", "KOOKMIN HA NOI")),
        VietQrBankCatalogDefinition("KBHCM", "KBHCM", "KookminHCM", "Ngân hàng Kookmin - Chi nhánh Thành phố Hồ Chí Minh", "970463", listOf("KOOKMIN HCM", "KOOKMIN HO CHI MINH")),
        VietQrBankCatalogDefinition("KEBHANAHCM", "KEBHANAHCM", "KEBHanaHCM", "Ngân hàng KEB Hana – Chi nhánh Thành phố Hồ Chí Minh", "970466", listOf("KEB HANA HCM")),
        VietQrBankCatalogDefinition("KEBHANAHN", "KEBHANAHN", "KEBHanaHN", "Ngân hàng KEB Hana – Chi nhánh Hà Nội", "970467", listOf("KEBHN", "KEB HANA HN", "KEB HANA HA NOI")),
        VietQrBankCatalogDefinition("MAFC", "MAFC", "MAFC", "Công ty Tài chính TNHH MTV Mirae Asset (Việt Nam)", "977777", listOf("MIRAE ASSET")),
        VietQrBankCatalogDefinition("CITIBANK", "CITIBANK", "Citibank", "Ngân hàng Citibank, N.A. - Chi nhánh Hà Nội", "533948", listOf("CITI")),
        VietQrBankCatalogDefinition("VBSP", "VBSP", "VBSP", "Ngân hàng Chính sách Xã hội", "999888", listOf("CHINH SACH XA HOI")),
        VietQrBankCatalogDefinition("CBB", "CBB", "CBBank", "Ngân hàng Thương mại TNHH MTV Xây dựng Việt Nam", "970444", listOf("CBBANK", "XAY DUNG", "VNCB")),
        VietQrBankCatalogDefinition("CIMB", "CIMB", "CIMB", "Ngân hàng TNHH MTV CIMB Việt Nam", "422589", listOf("CIMB VIET NAM")),
        VietQrBankCatalogDefinition("DBS", "DBS", "DBSBank", "DBS Bank Ltd - Chi nhánh Thành phố Hồ Chí Minh", "796500", listOf("DBSBANK")),
        VietQrBankCatalogDefinition("GPB", "GPB", "GPBank", "Ngân hàng Thương mại TNHH MTV Dầu Khí Toàn Cầu", "970408", listOf("GPBANK", "DAU KHI TOAN CAU")),
        VietQrBankCatalogDefinition("HLBVN", "HLBVN", "HongLeong", "Ngân hàng TNHH MTV Hong Leong Việt Nam", "970442", listOf("HONGLEONG", "HONG LEONG")),
        VietQrBankCatalogDefinition("HSBC", "HSBC", "HSBC", "Ngân hàng TNHH MTV HSBC (Việt Nam)", "458761"),
        VietQrBankCatalogDefinition("IBKHN", "IBK - HN", "IBKHN", "Ngân hàng Công nghiệp Hàn Quốc - Chi nhánh Hà Nội", "970455", listOf("IBK", "IBK HN")),
        VietQrBankCatalogDefinition("IBKHCM", "IBK - HCM", "IBKHCM", "Ngân hàng Công nghiệp Hàn Quốc - Chi nhánh TP. Hồ Chí Minh", "970456", listOf("IBK HCM")),
        VietQrBankCatalogDefinition("IVB", "IVB", "IndovinaBank", "Ngân hàng TNHH Indovina", "970434", listOf("INDOVINABANK", "INDOVINA")),
        VietQrBankCatalogDefinition("NHB_HN", "NHB HN", "Nonghyup", "Ngân hàng Nonghyup - Chi nhánh Hà Nội", "801011", listOf("NONGHYUP", "NHB")),
        VietQrBankCatalogDefinition("SCVN", "SCVN", "StandardChartered", "Ngân hàng TNHH MTV Standard Chartered Bank Việt Nam", "970410", listOf("STANDARD CHARTERED", "STANDARDCHARTERED")),
        VietQrBankCatalogDefinition("UOB", "UOB", "UnitedOverseas", "Ngân hàng United Overseas - Chi nhánh TP. Hồ Chí Minh", "970458", listOf("UNITED OVERSEAS", "UNITEDOVERSEAS")),
        VietQrBankCatalogDefinition("VRB", "VRB", "VRB", "Ngân hàng Liên doanh Việt - Nga", "970421", listOf("VIET NGA")),
        VietQrBankCatalogDefinition("WVN", "WVN", "Woori", "Ngân hàng TNHH MTV Woori Việt Nam", "970457", listOf("WRB", "WOORI", "WOORIBANK")),
        VietQrBankCatalogDefinition("LIOBANK", "LioBank", "Liobank", "Ngân hàng số Liobank by OCB", "963369", listOf("LIOBANK BY OCB")),
        VietQrBankCatalogDefinition("UMEE", "UMEE", "Umee", "Ngân hàng số Umee by Kienlongbank", "963399", listOf("UMEE BY KIENLONGBANK")),
        VietQrBankCatalogDefinition("VDB", "VDB", "VDB", "Ngân hàng Phát triển Việt Nam", "970460", listOf("PHAT TRIEN VIET NAM")),
        VietQrBankCatalogDefinition("BNPHN", "BNPHN", "BNPParibasHN", "Ngân hàng BNP Paribas - Chi nhánh Hà Nội", "963668", listOf("BNP PARIBAS HN")),
        VietQrBankCatalogDefinition("BNPHCM", "BNPHCM", "BNPParibasHCM", "Ngân hàng BNP Paribas - Chi nhánh TP. Hồ Chí Minh", "963666", listOf("BNP PARIBAS HCM")),
        VietQrBankCatalogDefinition("CUB", "cathay", "CathayBank", "Ngân hàng Cathay United Bank - Chi nhánh TP. Hồ Chí Minh", "963366", listOf("CATHAY", "CATHAY UNITED BANK")),
        VietQrBankCatalogDefinition("CFC", "CFC", "VietCredit", "Công ty Tài chính Cổ phần Tín Việt", "970465", listOf("VIETCREDIT", "TIN VIET")),
        VietQrBankCatalogDefinition("ZALOPAY", "ZALOPAY", "ZaloPay", "Ví điện tử ZaloPay", "963386"),
        VietQrBankCatalogDefinition("VETC", "VETC", "VETC", "Ví điện tử VETC", "963368"),
        VietQrBankCatalogDefinition("MOMO", "MOMO", "MoMo", "Ví điện tử MoMo", "971025"),
        VietQrBankCatalogDefinition("VNPAY", "VNPAY", "VNPAY", "Ví điện tử VNPAY", "971018")
    )

    internal fun normalizeBankLookupToken(value: String): String {
        if (value.isBlank()) return ""
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return COMBINING_DIACRITICS_REGEX.replace(decomposed, "")
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .lowercase(Locale.ROOT)
            .replace(NON_ALPHANUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun buildBankOptionLabel(
        shortName: String,
        bankCode: String,
        officialName: String
    ): String {
        val trimmedShort = shortName.trim()
        val trimmedCode = bankCode.trim()
        val trimmedOfficial = officialName.trim()
        val prefix = if (trimmedShort.equals(trimmedCode, ignoreCase = true)) {
            trimmedShort
        } else {
            "$trimmedShort ($trimmedCode)"
        }
        return if (trimmedOfficial.isEmpty() || trimmedOfficial.equals(trimmedShort, ignoreCase = true)) {
            prefix
        } else {
            "$prefix — $trimmedOfficial"
        }
    }

    private fun matchesVietQrDefinition(
        existing: CatalogBankOption,
        def: VietQrBankCatalogDefinition
    ): Boolean {
        val idNorm = normalizeBankLookupToken(existing.bankId)
        val nameNorm = normalizeBankLookupToken(existing.displayName)
        val defTokens = buildList {
            add(def.bankId)
            add(def.bankCode)
            add(def.shortName)
            add(def.officialName)
            addAll(def.aliases)
        }.map { normalizeBankLookupToken(it) }
        return idNorm in defTokens || (nameNorm.isNotEmpty() && nameNorm in defTokens)
    }

    fun mergeVietQrBankCatalog(
        existingBanks: List<CatalogBankOption> = emptyList()
    ): List<MergedBankCatalogOption> {
        val result = mutableListOf<MergedBankCatalogOption>()
        val matchedVietQrIds = mutableSetOf<String>()
        val seenBankIds = mutableSetOf<String>()

        for (existing in existingBanks) {
            val bankId = existing.bankId.trim()
            if (bankId.isEmpty() || !seenBankIds.add(bankId)) continue

            val matchedDef = VIETQR_BANK_CATALOG.firstOrNull { def ->
                def.bankId !in matchedVietQrIds && matchesVietQrDefinition(existing, def)
            }
            if (matchedDef != null) {
                matchedVietQrIds.add(matchedDef.bankId)
                val label = buildBankOptionLabel(
                    shortName = matchedDef.shortName,
                    bankCode = matchedDef.bankCode,
                    officialName = matchedDef.officialName
                )
                val keywords = buildList {
                    add(bankId)
                    add(existing.displayName)
                    add(matchedDef.bankId)
                    add(matchedDef.bankCode)
                    add(matchedDef.shortName)
                    add(matchedDef.officialName)
                    add(matchedDef.bin)
                    addAll(matchedDef.aliases)
                }.joinToString(" ")
                result.add(
                    MergedBankCatalogOption(
                        bankId = bankId,
                        bankCode = matchedDef.bankCode,
                        shortName = matchedDef.shortName,
                        officialName = matchedDef.officialName,
                        displayName = existing.displayName.trim().ifEmpty { matchedDef.shortName },
                        label = label,
                        keywords = keywords
                    )
                )
            } else {
                val displayName = existing.displayName.trim().ifEmpty { bankId }
                result.add(
                    MergedBankCatalogOption(
                        bankId = bankId,
                        bankCode = bankId,
                        shortName = displayName,
                        officialName = displayName,
                        displayName = displayName,
                        label = if (displayName.equals(bankId, ignoreCase = true)) {
                            displayName
                        } else {
                            "$displayName ($bankId)"
                        },
                        keywords = "$bankId $displayName"
                    )
                )
            }
        }

        for (def in VIETQR_BANK_CATALOG) {
            if (def.bankId in matchedVietQrIds || !seenBankIds.add(def.bankId)) continue
            val label = buildBankOptionLabel(
                shortName = def.shortName,
                bankCode = def.bankCode,
                officialName = def.officialName
            )
            val keywords = buildList {
                add(def.bankId)
                add(def.bankCode)
                add(def.shortName)
                add(def.officialName)
                add(def.bin)
                addAll(def.aliases)
            }.joinToString(" ")
            result.add(
                MergedBankCatalogOption(
                    bankId = def.bankId,
                    bankCode = def.bankCode,
                    shortName = def.shortName,
                    officialName = def.officialName,
                    displayName = def.shortName,
                    label = label,
                    keywords = keywords
                )
            )
        }
        return result
    }

    fun resolveBankCatalogOption(
        options: List<MergedBankCatalogOption>,
        rawInput: String?
    ): MergedBankCatalogOption? {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        options.firstOrNull { it.bankId == trimmed }?.let { return it }

        val norm = normalizeBankLookupToken(trimmed)
        if (norm.isEmpty()) return null

        for (opt in options) {
            if (normalizeBankLookupToken(opt.bankId) == norm ||
                normalizeBankLookupToken(opt.bankCode) == norm ||
                normalizeBankLookupToken(opt.shortName) == norm ||
                normalizeBankLookupToken(opt.officialName) == norm ||
                normalizeBankLookupToken(opt.displayName) == norm ||
                normalizeBankLookupToken(opt.label) == norm
            ) {
                return opt
            }
        }

        val defMatch = VIETQR_BANK_CATALOG.firstOrNull { def ->
            def.aliases.any { alias -> normalizeBankLookupToken(alias) == norm }
        }
        if (defMatch != null) {
            return options.firstOrNull { opt ->
                opt.bankId == defMatch.bankId ||
                    normalizeBankLookupToken(opt.bankCode) == normalizeBankLookupToken(defMatch.bankCode)
            }
        }
        return null
    }

    fun formatBankReferenceDisplay(
        bankId: String?,
        bankName: String?,
        existingBanks: List<CatalogBankOption> = emptyList()
    ): String? {
        val merged = mergeVietQrBankCatalog(existingBanks)
        if (!bankId.isNullOrBlank()) {
            val matched = resolveBankCatalogOption(merged, bankId)
            if (matched != null) return matched.shortName
        }
        if (!bankName.isNullOrBlank()) return bankName.trim()
        if (!bankId.isNullOrBlank()) return bankId.trim()
        return null
    }

    fun initialDirectEditBankQueryText(
        baseline: WorkerEntryDetail,
        catalogBanks: List<CatalogBankOption> = emptyList()
    ): String {
        if (baseline.paymentState != "provided") return ""
        val merged = mergeVietQrBankCatalog(catalogBanks)
        if (!baseline.bankId.isNullOrBlank()) {
            val matched = resolveBankCatalogOption(merged, baseline.bankId)
            if (matched != null) return matched.shortName
        }
        if (!baseline.rawBankName.isNullOrBlank()) {
            return baseline.rawBankName.trim()
        }
        return baseline.bankId?.trim().orEmpty()
    }

    /**
     * Normalizes a stored raw date string (e.g. "DD/MM/YYYY", "DD-MM-YYYY", or "YYYY-MM-DD")
     * into "YYYY-MM-DD" when it is a valid calendar date, matching App BI `toDirectEditDateInputValue`.
     */
    fun toDirectEditDateInputValue(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        if (ISO_DATE_REGEX.matches(trimmed) && isValidUiOrIsoDate(trimmed)) {
            return trimmed
        }
        val dmyMatch = DMY_FLEX_DATE_REGEX.matchEntire(trimmed)
        if (dmyMatch != null) {
            val day = dmyMatch.groupValues[1].padStart(2, '0')
            val month = dmyMatch.groupValues[2].padStart(2, '0')
            val year = dmyMatch.groupValues[3]
            val isoCandidate = "$year-$month-$day"
            if (isValidUiOrIsoDate(isoCandidate)) {
                return isoCandidate
            }
        }
        return trimmed
    }

    fun createInitialDirectEditFormInput(
        detail: WorkerEntryDetail,
        catalogBanks: List<CatalogBankOption> = emptyList()
    ): DirectEditFormInput {
        val dobNormalized = detail.dateOfBirth?.let { isoDateToUiDate(toDirectEditDateInputValue(it)) }.orEmpty()
        val issuedAtNormalized = detail.nationalIdIssuedAt?.let { isoDateToUiDate(toDirectEditDateInputValue(it)) }.orEmpty()
        val paymentProvided = detail.paymentState == "provided"
        val masked = isMaskedPhone(detail.phone, detail.phoneMasked)
        val maskedDisplay = if (masked) detail.phone?.trim()?.ifEmpty { null } else null
        return DirectEditFormInput(
            displayName = detail.displayName,
            gender = detail.gender?.trim()?.uppercase(Locale.ROOT).orEmpty(),
            dateOfBirth = dobNormalized,
            nationalId = detail.nationalId?.trim().orEmpty(),
            nationalIdIssuedAt = issuedAtNormalized,
            nationalIdIssuedPlace = detail.nationalIdIssuedPlace?.trim().orEmpty(),
            address = detail.address?.trim().orEmpty(),
            phone = if (masked) "" else detail.phone?.trim().orEmpty(),
            employeeCode = detail.employeeCode,
            projectId = detail.projectId,
            firstWorkDate = isoDateToUiDate(detail.firstWorkDate),
            recruiterId = detail.recruiterId,
            laborType = detail.laborType,
            employmentStatus = detail.employmentStatus,
            employmentEffectiveDate = isoDateToUiDate(detail.employmentEffectiveDate),
            employmentLeaveReason = detail.employmentLeaveReason.orEmpty(),
            accountNumber = if (paymentProvided) detail.accountNumber?.trim().orEmpty() else "",
            bankId = if (paymentProvided) detail.bankId?.trim().orEmpty() else "",
            bankQueryText = initialDirectEditBankQueryText(detail, catalogBanks),
            accountHolderName = if (paymentProvided) detail.accountHolderName?.trim().orEmpty() else "",
            reason = "",
            sourceMode = WorkerSourceMode.fromServer(detail.providerType, detail.collaboratorId),
            collaboratorId = detail.collaboratorId?.trim()?.ifEmpty { null },
            collaboratorDisplayName = detail.collaboratorDisplayName?.trim()?.ifEmpty { null },
            phoneMasked = masked,
            maskedPhoneDisplay = maskedDisplay,
            assignmentKind = detail.assignmentKind,
            isBorrowedId = detail.isBorrowedId,
            borrowedHolderFullName = detail.borrowedHolderFullName?.trim().orEmpty(),
            borrowedHolderCccd = detail.borrowedHolderCccd?.trim().orEmpty()
        )
    }

    private fun baselineOptionalFieldStateAndValue(
        baseline: WorkerEntryDetail,
        key: String
    ): Pair<String?, String?> {
        val rawValue = when (key) {
            "gender" -> baseline.gender
            "date_of_birth" -> baseline.dateOfBirth
            "national_id" -> baseline.nationalId
            "national_id_issued_at" -> baseline.nationalIdIssuedAt
            "national_id_issued_place" -> baseline.nationalIdIssuedPlace
            "address" -> baseline.address
            "phone" -> baseline.phone
            else -> null
        }?.trim()?.ifEmpty { null }

        val explicitState = baseline.workerDetailsStates[key]?.trim()?.ifEmpty { null }
        val resolvedState = when {
            explicitState != null -> explicitState
            rawValue != null -> "provided"
            key in setOf("date_of_birth", "national_id", "address", "phone") -> "omitted"
            else -> null
        }
        return resolvedState to rawValue
    }

    private fun resolveDirectEditOptionalField(
        key: String,
        baseState: String?,
        baseValue: String?,
        rawInput: String,
        isDateField: Boolean
    ): JSONObject? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            if (baseState == "provided") {
                return JSONObject().put("state", "intentionally_blank")
            }
            if (baseState == null) {
                return if (key in setOf("date_of_birth", "national_id", "address", "phone")) {
                    JSONObject().put("state", "omitted")
                } else {
                    null
                }
            }
            return JSONObject().put("state", baseState)
        }

        if (baseState == "provided" && baseValue != null) {
            if (isDateField && toDirectEditDateInputValue(baseValue) == toDirectEditDateInputValue(trimmed)) {
                return JSONObject().put("state", "provided").put("value", baseValue)
            }
            if (baseValue.trim() == trimmed) {
                return JSONObject().put("state", "provided").put("value", baseValue)
            }
        }

        val normalizedValue = if (isDateField) {
            val iso = toDirectEditDateInputValue(trimmed)
            if (!ISO_DATE_REGEX.matches(iso) || !isValidUiOrIsoDate(iso)) {
                val fieldLabel = when (key) {
                    "date_of_birth" -> "Ngày sinh"
                    "national_id_issued_at" -> "Ngày cấp CCCD"
                    else -> "Trường ngày"
                }
                throw invalid(
                    "WORKER_INVALID",
                    "$fieldLabel không hợp lệ. Vui lòng nhập đúng định dạng DD/MM/YYYY (ví dụ 15/05/1995) hoặc để trống."
                )
            }
            iso
        } else {
            trimmed
        }
        return JSONObject().put("state", "provided").put("value", normalizedValue)
    }

    /**
     * Pure builder for `worker_details` in Direct Edit (`mode === "correction"`),
     * matching App BI `buildDirectEditWorkerDetailsProposal`:
     * - Untouched empty fields (`omitted`, `unknown`, `intentionally_blank`, or absent)
     *   keep their exact baseline state.
     * - Existing `provided` fields cleared to empty transition to `intentionally_blank`.
     * - Returns `null` when no field in `worker_details` changed compared to `baseline`.
     */
    fun buildDirectEditWorkerDetailsProposal(
        baseline: WorkerEntryDetail,
        form: DirectEditFormInput
    ): JSONObject? {
        val (genderBaseState, genderBaseVal) = baselineOptionalFieldStateAndValue(baseline, "gender")
        val (dobBaseState, dobBaseVal) = baselineOptionalFieldStateAndValue(baseline, "date_of_birth")
        val (nidBaseState, nidBaseVal) = baselineOptionalFieldStateAndValue(baseline, "national_id")
        val (issuedAtBaseState, issuedAtBaseVal) = baselineOptionalFieldStateAndValue(baseline, "national_id_issued_at")
        val (issuedPlaceBaseState, issuedPlaceBaseVal) = baselineOptionalFieldStateAndValue(baseline, "national_id_issued_place")
        val (addressBaseState, addressBaseVal) = baselineOptionalFieldStateAndValue(baseline, "address")
        val (phoneBaseState, phoneBaseVal) = baselineOptionalFieldStateAndValue(baseline, "phone")

        val normalizedGenderInput = when (val g = form.gender.trim()) {
            "Nam", "NAM", "MALE" -> "MALE"
            "Nữ", "NỮ", "FEMALE" -> "FEMALE"
            "Khác", "KHÁC", "OTHER" -> "OTHER"
            "" -> ""
            else -> g
        }

        val genderResolved = resolveDirectEditOptionalField("gender", genderBaseState, genderBaseVal, normalizedGenderInput, false)
        val dobResolved = resolveDirectEditOptionalField("date_of_birth", dobBaseState, dobBaseVal, form.dateOfBirth, true)
            ?: JSONObject().put("state", "omitted")
        val nationalIdResolved = resolveDirectEditOptionalField("national_id", nidBaseState, nidBaseVal, form.nationalId, false)
            ?: JSONObject().put("state", "omitted")
        val issuedAtResolved = resolveDirectEditOptionalField("national_id_issued_at", issuedAtBaseState, issuedAtBaseVal, form.nationalIdIssuedAt, true)
        val issuedPlaceResolved = resolveDirectEditOptionalField("national_id_issued_place", issuedPlaceBaseState, issuedPlaceBaseVal, form.nationalIdIssuedPlace, false)
        val addressResolved = resolveDirectEditOptionalField("address", addressBaseState, addressBaseVal, form.address, false)
            ?: JSONObject().put("state", "omitted")
        val baselinePhoneMasked = isMaskedPhone(baseline.phone, baseline.phoneMasked) || form.phoneMasked
        val trimmedPhoneInput = form.phone.trim()
        if (trimmedPhoneInput.contains('*')) {
            throw invalid("WORKER_PHONE_INVALID", "Số điện thoại không hợp lệ (không được chứa ký tự che *).")
        }
        val phoneResolved: JSONObject
        val phoneChangedFlag: Boolean
        if (baselinePhoneMasked && trimmedPhoneInput.isEmpty()) {
            phoneResolved = JSONObject().put("state", "omitted")
            phoneChangedFlag = false
        } else {
            phoneResolved = resolveDirectEditOptionalField("phone", phoneBaseState, phoneBaseVal, form.phone, false)
                ?: JSONObject().put("state", "omitted")
            phoneChangedFlag = if (baselinePhoneMasked) {
                true
            } else {
                // Evaluated after fieldChanged helper below
                true
            }
        }

        fun fieldChanged(resolved: JSONObject?, baseState: String?, baseVal: String?, isRequiredEnvelopeKey: Boolean): Boolean {
            val effectiveBaseState = baseState ?: if (isRequiredEnvelopeKey) "omitted" else null
            if (resolved == null && effectiveBaseState == null) return false
            if (resolved == null || effectiveBaseState == null) return true
            val resState = resolved.optString("state", "")
            if (resState != effectiveBaseState) return true
            if (resState == "provided") {
                return resolved.optString("value", "") != baseVal.orEmpty()
            }
            return false
        }

        val resolvedPhoneChanged = if (baselinePhoneMasked) {
            phoneChangedFlag
        } else {
            fieldChanged(phoneResolved, phoneBaseState, phoneBaseVal, true)
        }

        val cleanDisplayName = form.displayName.trim()
        val anyChanged = cleanDisplayName != baseline.displayName.trim() ||
            fieldChanged(genderResolved, genderBaseState, genderBaseVal, false) ||
            fieldChanged(dobResolved, dobBaseState, dobBaseVal, true) ||
            fieldChanged(nationalIdResolved, nidBaseState, nidBaseVal, true) ||
            fieldChanged(issuedAtResolved, issuedAtBaseState, issuedAtBaseVal, false) ||
            fieldChanged(issuedPlaceResolved, issuedPlaceBaseState, issuedPlaceBaseVal, false) ||
            fieldChanged(addressResolved, addressBaseState, addressBaseVal, true) ||
            resolvedPhoneChanged

        if (!anyChanged) return null

        val hasValid12DigitCccd = nationalIdResolved.optString("state") == "provided" &&
            isValidCccd12(nationalIdResolved.optString("value", ""))
        if ((cleanDisplayName.isEmpty() && !hasValid12DigitCccd) ||
            cleanDisplayName.length > 256 ||
            isFormulaLikeCell(cleanDisplayName) ||
            hasControlCharacter(cleanDisplayName)
        ) {
            throw invalid(
                "WORKER_INVALID",
                "Họ và tên người lao động không được để trống (hoặc cần nhập đủ 12 chữ số CCCD hợp lệ, tối đa 256 ký tự)."
            )
        }
        if (genderResolved != null && genderResolved.optString("state") == "provided") {
            val gVal = genderResolved.optString("value", "")
            if (gVal !in setOf("MALE", "FEMALE", "OTHER")) {
                throw invalid("WORKER_INVALID", "Giới tính không thuộc danh mục cho phép (Nam, Nữ, Khác).")
            }
        }
        if (dobResolved.optString("state") == "provided") {
            val v = dobResolved.optString("value", "")
            if (v.isEmpty() || v.length > 10 || isFormulaLikeCell(v) || hasControlCharacter(v)) {
                throw invalid("WORKER_INVALID", "Ngày sinh không hợp lệ.")
            }
        }
        if (nationalIdResolved.optString("state") == "provided") {
            val v = nationalIdResolved.optString("value", "")
            if (!isCanonicalNationalId(v) || v == "000000000000" || v == "000000000") {
                throw invalid("NATIONAL_ID_INVALID", "Số CCCD/CMND phải gồm đúng 9 hoặc 12 chữ số hợp lệ.")
            }
        }
        if (issuedAtResolved != null && issuedAtResolved.optString("state") == "provided") {
            val v = issuedAtResolved.optString("value", "")
            if (v.isEmpty() || v.length > 10 || isFormulaLikeCell(v) || hasControlCharacter(v)) {
                throw invalid("WORKER_INVALID", "Ngày cấp CCCD không hợp lệ.")
            }
        }
        if (issuedPlaceResolved != null && issuedPlaceResolved.optString("state") == "provided") {
            val v = issuedPlaceResolved.optString("value", "")
            if (v.isEmpty() || v.length > 256 || isFormulaLikeCell(v) || hasControlCharacter(v)) {
                throw invalid("WORKER_INVALID", "Nơi cấp CCCD không hợp lệ (tối đa 256 ký tự).")
            }
        }
        if (addressResolved.optString("state") == "provided") {
            val v = addressResolved.optString("value", "")
            if (v.length > 1024 || isFormulaLikeCell(v) || hasControlCharacter(v)) {
                throw invalid("WORKER_INVALID", "Địa chỉ không hợp lệ (tối đa 1024 ký tự).")
            }
        }
        if (phoneResolved.optString("state") == "provided") {
            val v = phoneResolved.optString("value", "")
            if (v.length > 64 || isFormulaLikeCell(v) || hasControlCharacter(v)) {
                throw invalid("WORKER_INVALID", "Số điện thoại không hợp lệ (tối đa 64 ký tự).")
            }
        }

        return JSONObject().apply {
            put("display_name", cleanDisplayName)
            if (genderResolved != null) put("gender", genderResolved)
            put("date_of_birth", dobResolved)
            put("national_id", nationalIdResolved)
            if (issuedAtResolved != null) put("national_id_issued_at", issuedAtResolved)
            if (issuedPlaceResolved != null) put("national_id_issued_place", issuedPlaceResolved)
            put("address", addressResolved)
            put("phone", phoneResolved)
        }
    }

    /**
     * Pure builder for `payment` patch in Direct Edit (`mode === "correction"`),
     * matching App BI `buildDirectEditPaymentPatch`.
     * Returns `null` when unchanged.
     */
    fun buildDirectEditPaymentPatch(
        baseline: WorkerEntryDetail,
        accountNumber: String,
        bankId: String,
        bankQueryText: String,
        accountHolderName: String,
        catalogBanks: List<CatalogBankOption> = emptyList()
    ): JSONObject? {
        val trimmedAccount = accountNumber.trim()
        val trimmedHolder = accountHolderName.trim()
        val trimmedBankId = bankId.trim()
        val trimmedBankText = bankQueryText.trim()

        val allEmpty = trimmedAccount.isEmpty() &&
            trimmedHolder.isEmpty() &&
            trimmedBankId.isEmpty() &&
            trimmedBankText.isEmpty()

        if (allEmpty) {
            if (baseline.paymentState != "provided") {
                return null
            }
            return JSONObject()
                .put("state", "intentionally_blank")
                .put("account_number", JSONObject.NULL)
                .put("bank_id", JSONObject.NULL)
                .put("bank_name", JSONObject.NULL)
                .put("account_holder_name", JSONObject.NULL)
        }

        if (trimmedAccount.isNotEmpty() && !PAYMENT_ACCOUNT_DIGITS_REGEX.matches(trimmedAccount)) {
            throw invalid("PAYMENT_INVALID", PAYMENT_ACCOUNT_INVALID_MESSAGE_VI)
        }
        if (trimmedHolder.isNotEmpty() && (trimmedHolder.length > 256 || hasControlCharacter(trimmedHolder) || isFormulaLikeCell(trimmedHolder))) {
            throw invalid("PAYMENT_INVALID", "Tên chủ tài khoản không hợp lệ (tối đa 256 ký tự).")
        }

        val mergedBanks = mergeVietQrBankCatalog(catalogBanks)
        val initialBankText = initialDirectEditBankQueryText(baseline, catalogBanks)

        var resolvedBankId: String? = null
        var resolvedBankName: String? = null

        if (trimmedBankText.isNotEmpty() || trimmedBankId.isNotEmpty()) {
            if (baseline.paymentState == "provided" &&
                trimmedBankId == baseline.bankId.orEmpty() &&
                trimmedBankText == initialBankText
            ) {
                resolvedBankId = baseline.bankId?.trim()?.ifEmpty { null }
                resolvedBankName = baseline.rawBankName?.trim()?.ifEmpty { null }
                    ?: resolvedBankId?.let { resolveBankCatalogOption(mergedBanks, it)?.shortName }
            } else {
                val selectedById = if (trimmedBankId.isNotEmpty()) {
                    resolveBankCatalogOption(mergedBanks, trimmedBankId)
                } else null
                val matchedByText = if (trimmedBankText.isNotEmpty()) {
                    resolveBankCatalogOption(mergedBanks, trimmedBankText)
                } else null

                if (selectedById != null && (trimmedBankText.isEmpty() || matchedByText?.bankId == selectedById.bankId)) {
                    resolvedBankId = selectedById.bankId
                    resolvedBankName = selectedById.shortName
                } else if (matchedByText != null) {
                    resolvedBankId = matchedByText.bankId
                    resolvedBankName = matchedByText.shortName
                } else if (trimmedBankText.isNotEmpty()) {
                    if (trimmedBankText.length > 256 || hasControlCharacter(trimmedBankText) || isFormulaLikeCell(trimmedBankText)) {
                        throw invalid("PAYMENT_INVALID", "Tên ngân hàng tham chiếu không hợp lệ (tối đa 256 ký tự).")
                    }
                    resolvedBankId = null
                    resolvedBankName = trimmedBankText
                } else if (trimmedBankId.isNotEmpty()) {
                    if (!SAFE_CATALOG_ID_REGEX.matches(trimmedBankId)) {
                        throw invalid("PAYMENT_INVALID", "Mã ngân hàng không hợp lệ.")
                    }
                    resolvedBankId = trimmedBankId
                    resolvedBankName = null
                }
            }
        }

        val nextAccountNumber = trimmedAccount.ifEmpty { null }
        val nextAccountHolder = trimmedHolder.ifEmpty { null }

        if (baseline.paymentState == "provided") {
            val baseAccount = baseline.accountNumber?.trim()?.ifEmpty { null }
            val baseBankId = baseline.bankId?.trim()?.ifEmpty { null }
            val baseBankName = baseline.rawBankName?.trim()?.ifEmpty { null }
            val baseHolder = baseline.accountHolderName?.trim()?.ifEmpty { null }
            val bankUnchanged = baseBankId == resolvedBankId &&
                (resolvedBankId != null || baseBankName == resolvedBankName)
            if (baseAccount == nextAccountNumber && bankUnchanged && baseHolder == nextAccountHolder) {
                return null
            }
        }

        return JSONObject().apply {
            put("state", "provided")
            put("account_number", nextAccountNumber ?: JSONObject.NULL)
            put("bank_id", resolvedBankId ?: JSONObject.NULL)
            if (resolvedBankName != null || resolvedBankId == null) {
                put("bank_name", resolvedBankName ?: JSONObject.NULL)
            }
            put("account_holder_name", nextAccountHolder ?: JSONObject.NULL)
        }
    }

    /**
     * Builds the complete `patch` object for `POST /api/direct-entry/entries/{entryId}/privileged-edit`
     * across all 3 data groups (Cá nhân `worker_details`, Công việc `project_id`/`first_work_date`/`employee_code`/`recruiter_id`/`labor_type`/`employment_status`, Ngân hàng `payment`).
     */
    fun buildDirectEditPatch(
        baseline: WorkerEntryDetail,
        form: DirectEditFormInput,
        catalogBanks: List<CatalogBankOption> = emptyList()
    ): JSONObject {
        val patch = JSONObject()

        val cleanProjectId = form.projectId.trim()
        if (cleanProjectId != baseline.projectId.trim()) {
            if (!SAFE_CATALOG_ID_REGEX.matches(cleanProjectId)) {
                throw invalid("WORKER_INVALID", "Dự án đã chọn không hợp lệ. Vui lòng chọn một dự án từ danh sách.")
            }
            patch.put("project_id", cleanProjectId)
        }

        if (!isValidUiOrIsoDate(form.firstWorkDate.trim())) {
            throw invalid(
                "WORKER_INVALID",
                "Ngày bắt đầu làm việc không hợp lệ. Vui lòng nhập đúng định dạng DD/MM/YYYY (ví dụ 30/10/2026)."
            )
        }
        val isoFirstWorkDate = uiDateToIsoDate(form.firstWorkDate)
        if (isoFirstWorkDate != baseline.firstWorkDate.trim()) {
            patch.put("first_work_date", isoFirstWorkDate)
        }

        val cleanEmployeeCode = form.employeeCode.trim()
        if (cleanEmployeeCode != baseline.employeeCode.trim()) {
            if (!EMPLOYEE_CODE_REGEX.matches(cleanEmployeeCode)) {
                throw invalid(
                    "WORKER_INVALID",
                    "Mã đợt phải đúng định dạng hrp-XXXX-XXXXXX (4 chữ số và 6 chữ số, ví dụ hrp-2026-001456)."
                )
            }
            patch.put("employee_code", cleanEmployeeCode)
        }

        val cleanRecruiterId = form.recruiterId.trim()
        if (cleanRecruiterId != baseline.recruiterId.trim()) {
            if (!UUID_REGEX.matches(cleanRecruiterId)) {
                throw invalid("WORKER_INVALID", "Người tuyển đã chọn không hợp lệ. Vui lòng chọn lại người tuyển từ danh sách.")
            }
            patch.put("recruiter_id", cleanRecruiterId)
        }

        val baselineCollabId = baseline.collaboratorId?.trim()?.ifEmpty { null }
        when (form.sourceMode) {
            WorkerSourceMode.CTV -> {
                val cleanCollabId = form.collaboratorId?.trim()?.ifEmpty { null }
                    ?: throw invalid("WORKER_INVALID", "Khi chọn nguồn CTV, vui lòng chọn Cộng tác viên từ danh mục.")
                if (cleanCollabId != baselineCollabId) {
                    if (!isValidSafeCatalogId(cleanCollabId)) {
                        throw invalid("WORKER_INVALID", "Cộng tác viên đã chọn không hợp lệ. Vui lòng chọn lại từ danh sách.")
                    }
                    patch.put("collaborator_id", cleanCollabId)
                }
            }
            WorkerSourceMode.HRP_DIRECT, WorkerSourceMode.VENDOR -> {
                if (baselineCollabId != null) {
                    // Explicit JSONObject.NULL is mandatory in org.json.JSONObject to emit "collaborator_id":null
                    patch.put("collaborator_id", JSONObject.NULL)
                }
            }
            null -> Unit
        }

        val cleanLaborType = form.laborType.trim()
        if (cleanLaborType != baseline.laborType.trim()) {
            if (!LABOR_TYPE_KEY_REGEX.matches(cleanLaborType)) {
                throw invalid("WORKER_INVALID", "Loại hình lao động đã chọn không hợp lệ. Vui lòng chọn lại từ danh sách.")
            }
            patch.put("labor_type", cleanLaborType)
        }

        val workerDetailsPatch = buildDirectEditWorkerDetailsProposal(baseline, form)
        if (workerDetailsPatch != null) {
            patch.put("worker_details", workerDetailsPatch)
        }

        val paymentPatch = buildDirectEditPaymentPatch(
            baseline = baseline,
            accountNumber = form.accountNumber,
            bankId = form.bankId,
            bankQueryText = form.bankQueryText,
            accountHolderName = form.accountHolderName,
            catalogBanks = catalogBanks
        )
        if (paymentPatch != null) {
            patch.put("payment", paymentPatch)
        }

        val cleanStatus = form.employmentStatus.trim()
        if (cleanStatus.isNotEmpty()) {
            if (!isValidUiOrIsoDate(form.employmentEffectiveDate.trim())) {
                throw invalid(
                    "WORKER_INVALID",
                    "Ngày hiệu lực trạng thái không hợp lệ. Vui lòng nhập đúng định dạng DD/MM/YYYY (ví dụ 30/10/2026)."
                )
            }
            val isoEff = uiDateToIsoDate(form.employmentEffectiveDate)
            val statusChanged = cleanStatus != baseline.employmentStatus.trim() ||
                isoEff != baseline.employmentEffectiveDate.trim() ||
                (cleanStatus == "OFF" && form.employmentLeaveReason.trim() != baseline.employmentLeaveReason.orEmpty().trim())
            if (statusChanged) {
                patch.put(
                    "employment_status",
                    buildPrivilegedEditEmploymentStatus(
                        status = cleanStatus,
                        effectiveDateUiOrIso = isoEff,
                        leaveReason = form.employmentLeaveReason,
                        baselineStatus = baseline.employmentStatus
                    )
                )
            }
        }

        val nextBorrowed = form.isBorrowedId
        val baseBorrowed = baseline.isBorrowedId
        if (!nextBorrowed) {
            if (baseBorrowed) {
                // BE strictly rejects non-null holder fields when is_borrowed_id is false
                patch.put("is_borrowed_id", false)
                patch.put("borrowed_holder_full_name", JSONObject.NULL)
                patch.put("borrowed_holder_cccd", JSONObject.NULL)
            }
        } else {
            val normalizedName = normalizeBorrowedHolderName(form.borrowedHolderFullName)
            val cleanedCccd = cleanCccdDigits(form.borrowedHolderCccd)
            val baseName = baseline.borrowedHolderFullName?.trim().orEmpty()
            val baseCccd = baseline.borrowedHolderCccd?.trim().orEmpty()
            val toggledOn = !baseBorrowed
            val nameChanged = normalizedName != baseName
            val cccdChanged = cleanedCccd != baseCccd
            if (toggledOn || nameChanged || cccdChanged) {
                if (normalizedName.length !in 1..256 || hasControlCharacter(normalizedName)) {
                    throw invalid("BORROWED_HOLDER_NAME_REQUIRED", "Vui lòng nhập họ tên người cho mượn CCCD.")
                }
                if (!isValidCccd12(cleanedCccd)) {
                    throw invalid(
                        "BORROWED_HOLDER_CCCD_INVALID",
                        "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
                    )
                }
                patch.put("is_borrowed_id", true)
                patch.put("borrowed_holder_full_name", normalizedName)
                patch.put("borrowed_holder_cccd", cleanedCccd)
            }
        }

        return patch
    }

    /**
     * Validates each field in [DirectEditFormInput] and returns a map of `fieldKey -> actionableErrorMessage`
     * so the UI can highlight the exact offending input box (`isError = true`) and show clear fix guidance.
     */
    fun validateDirectEditFormFields(
        baseline: WorkerEntryDetail,
        form: DirectEditFormInput,
        maxOffDateIso: String? = null
    ): Map<String, String> {
        val errors = linkedMapOf<String, String>()

        val cleanEmployeeCode = form.employeeCode.trim()
        if (cleanEmployeeCode != baseline.employeeCode.trim() && !EMPLOYEE_CODE_REGEX.matches(cleanEmployeeCode)) {
            errors["employee_code"] =
                "Mã đợt sai định dạng. Hãy nhập theo mẫu hrp-XXXX-XXXXXX (4 chữ số và 6 chữ số, ví dụ: hrp-2026-001456)."
        }

        val cleanProjectId = form.projectId.trim()
        if (cleanProjectId != baseline.projectId.trim() && !SAFE_CATALOG_ID_REGEX.matches(cleanProjectId)) {
            errors["project_id"] = "Vui lòng chọn một Dự án hợp lệ từ danh sách."
        }

        val cleanLaborType = form.laborType.trim()
        if (cleanLaborType != baseline.laborType.trim() && !LABOR_TYPE_KEY_REGEX.matches(cleanLaborType)) {
            errors["labor_type"] = "Vui lòng chọn Loại hình lao động hợp lệ từ danh sách."
        }

        val cleanRecruiterId = form.recruiterId.trim()
        if (cleanRecruiterId != baseline.recruiterId.trim() && !UUID_REGEX.matches(cleanRecruiterId)) {
            errors["recruiter_id"] = "Vui lòng chọn Người tuyển hợp lệ từ danh sách."
        }

        if (form.sourceMode == WorkerSourceMode.CTV) {
            val cleanCollabId = form.collaboratorId?.trim().orEmpty()
            val baseCollabId = baseline.collaboratorId?.trim().orEmpty()
            if (cleanCollabId.isEmpty()) {
                errors["collaborator_id"] = "Khi chọn nguồn CTV, vui lòng chọn Cộng tác viên đang hoạt động."
            } else if (cleanCollabId != baseCollabId && !isValidSafeCatalogId(cleanCollabId)) {
                errors["collaborator_id"] = "Mã Cộng tác viên không hợp lệ."
            }
        }

        if (!isValidUiOrIsoDate(form.firstWorkDate.trim())) {
            errors["first_work_date"] =
                "Ngày bắt đầu không hợp lệ. Hãy nhập đúng DD/MM/YYYY (ví dụ: 30/10/2026)."
        }

        val cleanStatus = form.employmentStatus.trim()
        if (cleanStatus.isNotEmpty()) {
            if (!isValidUiOrIsoDate(form.employmentEffectiveDate.trim())) {
                errors["employment_effective_date"] =
                    "Ngày hiệu lực không hợp lệ. Hãy nhập đúng DD/MM/YYYY (ví dụ: 30/10/2026)."
            } else {
                val isoEff = uiDateToIsoDate(form.employmentEffectiveDate)
                val statusChanged = cleanStatus != baseline.employmentStatus.trim() ||
                    isoEff != baseline.employmentEffectiveDate.trim() ||
                    (cleanStatus == "OFF" && form.employmentLeaveReason.trim() != baseline.employmentLeaveReason.orEmpty().trim())
                if (statusChanged && cleanStatus == "OFF") {
                    val minFirstWork = if (isValidUiOrIsoDate(form.firstWorkDate.trim())) {
                        runCatching { uiDateToIsoDate(form.firstWorkDate) }.getOrNull()
                    } else {
                        normalizeStrictIsoDateOrNull(baseline.firstWorkDate)
                    }
                    val effectiveMaxOff = normalizeStrictIsoDateOrNull(maxOffDateIso)
                        ?: normalizeStrictIsoDateOrNull(baseline.subsequentEpisodeFirstWorkDate)?.let { nextIso ->
                            minOf(todayIsoInHcm(), nextIso)
                        }
                    if (minFirstWork != null && isoEff < minFirstWork) {
                        errors["employment_effective_date"] =
                            "Ngày nghỉ không được sớm hơn ngày bắt đầu đi làm (${isoDateToUiDate(minFirstWork)})."
                    } else if (effectiveMaxOff != null && (minFirstWork == null || effectiveMaxOff >= minFirstWork) && isoEff > effectiveMaxOff) {
                        errors["employment_effective_date"] =
                            "Ngày nghỉ không được vượt quá ${isoDateToUiDate(effectiveMaxOff)} để tránh trùng đợt làm việc mới."
                    }
                }
                if (statusChanged && cleanStatus == "OFF" && form.employmentLeaveReason.trim().isEmpty()) {
                    errors["employment_leave_reason"] =
                        "Khi chọn trạng thái Đã nghỉ, bắt buộc phải nhập Lý do nghỉ việc."
                }
                val isOffStatusEdited = baseline.employmentStatus.equals("OFF", ignoreCase = true) &&
                    statusChanged
                if (isOffStatusEdited && form.reason.trim().isEmpty()) {
                    errors["reason"] =
                        "Vui lòng nhập lý do khi khôi phục hoặc chỉnh sửa trạng thái nghỉ việc."
                }
            }
        }

        if (form.phone.contains('*')) {
            errors["phone"] = "Số điện thoại không hợp lệ (không được chứa ký tự che *)."
        }

        val cleanDisplayName = form.displayName.trim()
        val cleanNationalId = form.nationalId.trim()
        if (cleanNationalId.isNotEmpty() && (!isCanonicalNationalId(cleanNationalId) || cleanNationalId == "000000000000" || cleanNationalId == "000000000")) {
            errors["national_id"] =
                "Số CCCD/CMND phải gồm đúng 9 hoặc 12 chữ số hợp lệ (hiện đang nhập ${cleanNationalId.length} chữ số), hoặc xóa trống."
        }

        val hasValid12DigitCccd = isValidCccd12(cleanNationalId)
        if (cleanDisplayName.isEmpty() && !hasValid12DigitCccd && cleanDisplayName != baseline.displayName.trim()) {
            errors["display_name"] =
                "Họ và tên không được để trống (trừ khi đã nhập đủ 12 chữ số CCCD hợp lệ)."
        } else if (cleanDisplayName.length > 256 || isFormulaLikeCell(cleanDisplayName) || hasControlCharacter(cleanDisplayName)) {
            errors["display_name"] =
                "Họ và tên không hợp lệ (tối đa 256 ký tự, không bắt đầu bằng dấu =, +, -, @)."
        }

        val cleanDob = form.dateOfBirth.trim()
        if (cleanDob.isNotEmpty()) {
            val baseDobIso = toDirectEditDateInputValue(baseline.dateOfBirth)
            val inputDobIso = toDirectEditDateInputValue(cleanDob)
            if (inputDobIso != baseDobIso && (!ISO_DATE_REGEX.matches(inputDobIso) || !isValidUiOrIsoDate(inputDobIso))) {
                errors["date_of_birth"] =
                    "Ngày sinh không hợp lệ. Hãy nhập đúng DD/MM/YYYY (ví dụ: 15/05/1995) hoặc xóa trống."
            }
        }

        val cleanIssuedAt = form.nationalIdIssuedAt.trim()
        if (cleanIssuedAt.isNotEmpty()) {
            val baseIssuedIso = toDirectEditDateInputValue(baseline.nationalIdIssuedAt)
            val inputIssuedIso = toDirectEditDateInputValue(cleanIssuedAt)
            if (inputIssuedIso != baseIssuedIso && (!ISO_DATE_REGEX.matches(inputIssuedIso) || !isValidUiOrIsoDate(inputIssuedIso))) {
                errors["national_id_issued_at"] =
                    "Ngày cấp CCCD không hợp lệ. Hãy nhập đúng DD/MM/YYYY (ví dụ: 20/08/2021) hoặc xóa trống."
            }
        }

        val cleanAccount = form.accountNumber.trim()
        if (cleanAccount.isNotEmpty() && !PAYMENT_ACCOUNT_DIGITS_REGEX.matches(cleanAccount)) {
            errors["account_number"] = PAYMENT_ACCOUNT_INVALID_MESSAGE_VI
        }

        val cleanBankText = form.bankQueryText.trim()
        if (cleanBankText.isNotEmpty() && (cleanBankText.length > 256 || hasControlCharacter(cleanBankText) || isFormulaLikeCell(cleanBankText))) {
            errors["bank_query_text"] =
                "Tên ngân hàng không hợp lệ (tối đa 256 ký tự, không bắt đầu bằng ký tự công thức)."
        }

        val cleanHolder = form.accountHolderName.trim()
        if (cleanHolder.isNotEmpty() && (cleanHolder.length > 256 || hasControlCharacter(cleanHolder) || isFormulaLikeCell(cleanHolder))) {
            errors["account_holder_name"] =
                "Tên chủ tài khoản không hợp lệ (tối đa 256 ký tự, không bắt đầu bằng ký tự công thức)."
        }

        if (form.isBorrowedId) {
            val baseBorrowed = baseline.isBorrowedId
            val normalizedBorrowedName = normalizeBorrowedHolderName(form.borrowedHolderFullName)
            val cleanedBorrowedCccd = cleanCccdDigits(form.borrowedHolderCccd)
            val nameChanged = normalizedBorrowedName != baseline.borrowedHolderFullName?.trim().orEmpty()
            val cccdChanged = cleanedBorrowedCccd != baseline.borrowedHolderCccd?.trim().orEmpty()
            if (!baseBorrowed || nameChanged || cccdChanged) {
                if (normalizedBorrowedName.length !in 1..256 || hasControlCharacter(normalizedBorrowedName)) {
                    errors["borrowed_holder_full_name"] = "Vui lòng nhập họ tên người cho mượn CCCD."
                }
                if (!isValidCccd12(cleanedBorrowedCccd)) {
                    errors["borrowed_holder_cccd"] =
                        "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
                }
            }
        }

        return errors
    }

    /**
     * Translates a server-side `PRIVILEGED_EDIT_INVALID` response into a specific, actionable Vietnamese
     * error message based on the exact keys present in [patch], so the user never sees a vague umbrella
     * error listing unrelated fields.
     */
    fun describePrivilegedEditInvalidError(patch: JSONObject): String {
        val keys = mutableSetOf<String>()
        val iter = patch.keys()
        while (iter.hasNext()) {
            keys.add(iter.next())
        }

        if (keys == setOf("payment")) {
            val pay = patch.optJSONObject("payment")
            val hasBankId = pay != null && pay.has("bank_id") && !pay.isNull("bank_id") &&
                pay.optString("bank_id", "").trim().isNotEmpty()
            return if (!hasBankId && pay?.optString("state") == "provided") {
                "Không lưu được Thông tin tài khoản ngân hàng: Máy chủ từ chối giá trị ngân hàng hoặc thiếu thông tin. " +
                    "Cách sửa: Hãy nhập Số tài khoản (chữ không dấu / số), bấm chọn một Ngân hàng từ danh sách gợi ý VietQR (ví dụ: Vietcombank, BIDV, Techcombank...) và nhập Tên chủ tài khoản rồi bấm Lưu thay đổi."
            } else {
                "Không lưu được Thông tin tài khoản ngân hàng: Máy chủ hiện tại từ chối cập nhật trường ngân hàng (kiểm tra Số tài khoản chỉ gồm chữ cái không dấu và chữ số, chọn Ngân hàng trong danh sách gợi ý VietQR và nhập Tên chủ tài khoản; hoặc kiểm tra máy chủ đã cập nhật bản hỗ trợ sửa trực tiếp ngân hàng chưa)."
            }
        }

        val hints = mutableListOf<String>()
        if ("employee_code" in keys) {
            val codeVal = patch.optString("employee_code", "")
            hints.add("• Mã đợt (\"$codeVal\"): Phải đúng định dạng hrp-XXXX-XXXXXX (4 chữ số và 6 chữ số, ví dụ hrp-2026-001456).")
        }
        if ("first_work_date" in keys || "project_id" in keys || "recruiter_id" in keys || "collaborator_id" in keys || "labor_type" in keys) {
            hints.add(
                "• Thông tin công việc: Kiểm tra Ngày bắt đầu (DD/MM/YYYY), Dự án, Người tuyển, Cộng tác viên (CTV) và Loại hình lao động phải đang hoạt động hợp lệ tại ngày bắt đầu làm việc."
            )
        }
        if ("employment_status" in keys) {
            hints.add(
                "• Trạng thái làm việc: Kiểm tra Ngày hiệu lực (DD/MM/YYYY, không nhỏ hơn ngày hiệu lực hiện tại) và nhập Lý do nghỉ nếu chọn Đã nghỉ."
            )
        }
        if ("worker_details" in keys) {
            hints.add(
                "• Thông tin cá nhân: Kiểm tra Họ và tên (không để trống nếu chưa có đủ 12 số CCCD), Số CCCD (đúng 9 hoặc 12 chữ số), Ngày sinh và Ngày cấp CCCD (đúng định dạng DD/MM/YYYY)."
            )
        }
        if ("is_borrowed_id" in keys || "borrowed_holder_full_name" in keys || "borrowed_holder_cccd" in keys) {
            hints.add(
                "• Mượn CCCD: Khi bật mượn CCCD, bắt buộc nhập Họ tên người cho mượn (1–256 ký tự) và Số CCCD đúng 12 chữ số (không dùng 000000000000)."
            )
        }
        if ("payment" in keys) {
            hints.add(
                "• Thông tin tài khoản ngân hàng: Kiểm tra Số tài khoản (chữ không dấu / số), chọn Ngân hàng từ danh sách gợi ý VietQR và nhập Tên chủ tài khoản."
            )
        }

        if (hints.isEmpty()) {
            return "Dữ liệu chỉnh sửa chưa hợp lệ. Vui lòng kiểm tra lại các trường vừa thay đổi."
        }
        return "Không lưu được do trường vừa sửa chưa hợp lệ:\n" + hints.joinToString("\n")
    }

    /**
     * Applies a saved `privileged-edit` `patch` and `newVersion` onto a local `WorkerEntryDetail` baseline
     * so that subsequent document uploads or retries within the same open dialog see the updated baseline
     * without re-submitting already-saved profile fields.
     */
    fun applyDirectEditPatchToDetail(
        baseline: WorkerEntryDetail,
        patch: JSONObject,
        newVersion: Int,
        catalogCollaborators: List<CatalogCollaboratorOption> = emptyList(),
        catalogRecruiters: List<CatalogRecruiterOption> = emptyList()
    ): WorkerEntryDetail {
        var next = baseline.copy(version = newVersion)
        if (patch.has("project_id") && !patch.isNull("project_id")) {
            next = next.copy(projectId = patch.optString("project_id", next.projectId))
        }
        if (patch.has("first_work_date") && !patch.isNull("first_work_date")) {
            next = next.copy(firstWorkDate = patch.optString("first_work_date", next.firstWorkDate))
        }
        if (patch.has("employee_code") && !patch.isNull("employee_code")) {
            next = next.copy(employeeCode = patch.optString("employee_code", next.employeeCode))
        }
        if (patch.has("recruiter_id") && !patch.isNull("recruiter_id")) {
            val nextRecId = patch.optString("recruiter_id", next.recruiterId)
            val matchedRec = catalogRecruiters.firstOrNull { it.recruiterId == nextRecId }
            next = next.copy(
                recruiterId = nextRecId,
                providerType = matchedRec?.providerType ?: next.providerType,
                recruiterDisplay = matchedRec?.label ?: next.recruiterDisplay
            )
        }
        if (patch.has("collaborator_id")) {
            next = if (patch.isNull("collaborator_id")) {
                next.copy(collaboratorId = null, collaboratorDisplayName = null)
            } else {
                val cid = patch.optString("collaborator_id", "").trim().ifEmpty { null }
                val matchedCollab = cid?.let { id -> catalogCollaborators.firstOrNull { it.collaboratorId == id } }
                next.copy(
                    collaboratorId = cid,
                    collaboratorDisplayName = matchedCollab?.displayName
                        ?: if (cid == baseline.collaboratorId) baseline.collaboratorDisplayName else null
                )
            }
        }
        if (patch.has("labor_type") && !patch.isNull("labor_type")) {
            next = next.copy(laborType = patch.optString("labor_type", next.laborType))
        }
        val wd = patch.optJSONObject("worker_details")
        if (wd != null) {
            val nextStates = LinkedHashMap(next.workerDetailsStates)
            for (k in listOf("gender", "date_of_birth", "national_id", "national_id_issued_at", "national_id_issued_place", "address", "phone")) {
                val fObj = wd.optJSONObject(k)
                if (fObj != null) {
                    val st = fObj.optString("state", "").trim()
                    if (st.isNotEmpty()) nextStates[k] = st
                }
            }
            val phonePatchObj = wd.optJSONObject("phone")
            val phoneState = phonePatchObj?.optString("state", "").orEmpty()
            val updatedPhone = if (phoneState == "omitted" && next.isPhoneMasked) {
                next.phone
            } else {
                wd.extractOptionalFieldValue("phone")
            }
            val updatedPhoneMasked = if (phoneState == "omitted" && next.isPhoneMasked) {
                next.phoneMasked
            } else {
                isMaskedPhone(updatedPhone, false)
            }
            next = next.copy(
                displayName = wd.optString("display_name", next.displayName),
                gender = wd.extractOptionalFieldValue("gender"),
                dateOfBirth = wd.extractOptionalFieldValue("date_of_birth"),
                nationalId = wd.extractOptionalFieldValue("national_id"),
                nationalIdIssuedAt = wd.extractOptionalFieldValue("national_id_issued_at"),
                nationalIdIssuedPlace = wd.extractOptionalFieldValue("national_id_issued_place"),
                address = wd.extractOptionalFieldValue("address"),
                phone = updatedPhone,
                phoneMasked = updatedPhoneMasked,
                workerDetailsStates = nextStates
            )
        }
        val pay = patch.optJSONObject("payment")
        if (pay != null) {
            val st = pay.optNullableString("state")
            val bId = pay.optNullableString("bank_id")
            val rawBName = pay.optNullableString("bank_name")
            next = next.copy(
                paymentState = st,
                bankId = bId,
                rawBankName = rawBName,
                bankName = rawBName ?: bId,
                accountNumber = pay.optNullableString("account_number"),
                accountHolderName = pay.optNullableString("account_holder_name")
            )
        }
        val emp = patch.optJSONObject("employment_status")
        if (emp != null) {
            val nextStatus = emp.optString("status", next.employmentStatus)
            val nextEff = emp.optString("effective_date", next.employmentEffectiveDate)
            next = next.copy(
                employmentStatus = nextStatus,
                employmentEffectiveDate = nextEff,
                employmentLeaveReason = emp.optNullableString("leave_reason"),
                employmentLeaveDate = if (nextStatus.equals("OFF", ignoreCase = true)) {
                    emp.optNullableString("leave_date") ?: nextEff.ifBlank { next.employmentLeaveDate }
                } else {
                    null
                }
            )
        }
        if (patch.has("is_borrowed_id")) {
            val nextBorrowed = patch.optBoolean("is_borrowed_id", next.isBorrowedId)
            if (!nextBorrowed) {
                next = next.copy(
                    isBorrowedId = false,
                    borrowedHolderFullName = null,
                    borrowedHolderCccd = null,
                    borrowedHolderCccdMasked = null
                )
            } else {
                val nextHolderName = if (patch.has("borrowed_holder_full_name")) {
                    if (patch.isNull("borrowed_holder_full_name")) null else patch.optNullableString("borrowed_holder_full_name")
                } else {
                    next.borrowedHolderFullName
                }
                val nextHolderCccd = if (patch.has("borrowed_holder_cccd")) {
                    if (patch.isNull("borrowed_holder_cccd")) null else patch.optNullableString("borrowed_holder_cccd")
                } else {
                    next.borrowedHolderCccd
                }
                val nextMasked = nextHolderCccd?.takeIf { it.length >= 4 }?.let { "***${it.takeLast(4)}" }
                    ?: next.borrowedHolderCccdMasked
                next = next.copy(
                    isBorrowedId = true,
                    borrowedHolderFullName = nextHolderName,
                    borrowedHolderCccd = nextHolderCccd,
                    borrowedHolderCccdMasked = nextMasked
                )
            }
        }
        return next
    }

    fun directEditDocumentLabel(docType: String): String {
        return when (docType.trim().uppercase(Locale.ROOT)) {
            "WORKER_PORTRAIT" -> "Ảnh NLĐ"
            "CCCD_FRONT" -> "CCCD mặt trước"
            "CCCD_BACK" -> "CCCD mặt sau"
            "EMPLOYMENT_CONTRACT" -> "Hợp đồng lao động"
            "BANK_QR" -> "Ảnh mã QR nhận tiền (Bank / ZaloPay / MoMo)"
            else -> "Tài liệu đính kèm"
        }
    }

    fun directEditDocumentErrorMessage(docType: String, code: String?): String {
        val label = directEditDocumentLabel(docType)
        return when (code) {
            "DOCUMENT_FILE_REQUIRED" -> "$label: Chưa chọn tệp."
            "DOCUMENT_SIZE_INVALID", "DOCUMENT_TOO_LARGE" -> "$label: Dung lượng tệp phải lớn hơn 0 và tối đa 10 MB."
            "DOCUMENT_MIME_INVALID" -> if (isImageOnlyDocumentType(docType)) {
                "$label: Chỉ chấp nhận ảnh JPEG hoặc PNG."
            } else {
                "$label: Chỉ chấp nhận JPEG, PNG hoặc PDF."
            }
            "DOCUMENT_DENIED", "ACTOR_NOT_AVAILABLE" -> "$label: Tài khoản không còn quyền tải tài liệu này."
            "DOCUMENT_VERSION_CONFLICT", "VERSION_CONFLICT" -> "$label: Hồ sơ vừa được cập nhật ở nơi khác (lệch phiên bản). Vui lòng bấm Thử lại tệp này."
            "DOCUMENT_CHECKSUM_MISMATCH", "DOCUMENT_OBJECT_MISSING", "DOCUMENT_SCAN_REJECTED" -> "$label: Tệp tải lên chưa hợp lệ trên kho lưu trữ. Vui lòng chọn lại hoặc bấm Thử lại."
            "DOCUMENT_STORAGE_UNAVAILABLE", "DOCUMENT_RESERVE_UNAVAILABLE", "DOCUMENT_FINALIZE_UNAVAILABLE" -> "$label: Kho lưu trữ tạm thời gián đoạn. Vui lòng bấm Thử lại tệp này."
            else -> "$label: Không tải được tệp lên máy chủ. Vui lòng bấm Thử lại tệp này."
        }
    }

    fun parseCatalogResponse(json: JSONObject): DirectEntryCatalog {
        val catObj = json.optJSONObject("catalog") ?: throw contractInvalid("CATALOG_MISSING")
        val effectiveDate = catObj.optString("effective_date", "").trim()
        if (effectiveDate.isEmpty()) throw contractInvalid("CATALOG_DATE_MISSING")

        val projectsArr = catObj.optJSONArray("projects") ?: throw contractInvalid("CATALOG_PROJECTS_MISSING")
        val projects = buildList {
            for (i in 0 until projectsArr.length()) {
                val p = projectsArr.optJSONObject(i) ?: throw contractInvalid("CATALOG_PROJECT_INVALID")
                val id = p.optString("project_id", "").trim()
                val name = p.optString("display_name", "").trim()
                if (id.isEmpty() || name.isEmpty()) throw contractInvalid("CATALOG_PROJECT_INVALID")
                add(CatalogProjectOption(projectId = id, displayName = name))
            }
        }

        val recruitersArr = catObj.optJSONArray("recruiters") ?: throw contractInvalid("CATALOG_RECRUITERS_MISSING")
        val recruiters = buildList {
            for (i in 0 until recruitersArr.length()) {
                val r = recruitersArr.optJSONObject(i) ?: throw contractInvalid("CATALOG_RECRUITER_INVALID")
                val id = r.optString("recruiter_id", "").trim()
                val name = r.optString("display_name", "").trim()
                val code = r.optNullableString("personnel_code").orEmpty()
                val providerType = r.optString("provider_type", "").trim()
                val label = r.optNullableString("label") ?: name
                if (!UUID_REGEX.matches(id) || name.isEmpty() || (providerType != "hrp" && providerType != "vendor")) {
                    throw contractInvalid("CATALOG_RECRUITER_INVALID")
                }
                add(
                    CatalogRecruiterOption(
                        recruiterId = id,
                        displayName = name,
                        personnelCode = code,
                        providerType = providerType,
                        vendorId = r.optNullableString("vendor_id"),
                        teamId = r.optNullableString("team_id"),
                        teamDisplayName = r.optNullableString("team_display_name"),
                        label = label
                    )
                )
            }
        }

        val banksArr = catObj.optJSONArray("banks") ?: throw contractInvalid("CATALOG_BANKS_MISSING")
        val banks = buildList {
            for (i in 0 until banksArr.length()) {
                val b = banksArr.optJSONObject(i) ?: throw contractInvalid("CATALOG_BANK_INVALID")
                val id = b.optString("bank_id", "").trim()
                val name = b.optString("display_name", "").trim()
                if (id.isEmpty() || name.isEmpty()) throw contractInvalid("CATALOG_BANK_INVALID")
                add(CatalogBankOption(bankId = id, displayName = name))
            }
        }

        val laborArr = catObj.optJSONArray("labor_types") ?: throw contractInvalid("CATALOG_LABOR_TYPES_MISSING")
        val laborTypes = buildList {
            for (i in 0 until laborArr.length()) {
                val l = laborArr.optJSONObject(i) ?: throw contractInvalid("CATALOG_LABOR_TYPE_INVALID")
                val key = l.optString("labor_type_key", "").trim()
                val name = l.optString("display_name", "").trim()
                val sortOrder = l.optInt("sort_order", i)
                if (key.isEmpty() || name.isEmpty()) throw contractInvalid("CATALOG_LABOR_TYPE_INVALID")
                add(CatalogLaborTypeOption(laborTypeKey = key, displayName = name, sortOrder = sortOrder))
            }
        }.sortedBy { it.sortOrder }

        val supportsCollaborators = catObj.has("collaborators") && !catObj.isNull("collaborators")
        val collaborators = if (supportsCollaborators) {
            val collabArr = catObj.optJSONArray("collaborators") ?: throw contractInvalid("CATALOG_COLLABORATORS_INVALID")
            buildList {
                for (i in 0 until collabArr.length()) {
                    val c = collabArr.optJSONObject(i) ?: throw contractInvalid("CATALOG_COLLABORATOR_INVALID")
                    val id = c.optString("collaborator_id", "").trim()
                    if (id == SYSTEM_VENDOR_COLLABORATOR_ID) continue
                    val name = c.optString("display_name", "").trim()
                    val active = c.optBoolean("active", true)
                    if (!SAFE_CATALOG_ID_REGEX.matches(id) || name.isEmpty()) {
                        throw contractInvalid("CATALOG_COLLABORATOR_INVALID")
                    }
                    add(CatalogCollaboratorOption(collaboratorId = id, displayName = name, active = active))
                }
            }
        } else {
            emptyList()
        }

        return DirectEntryCatalog(
            effectiveDate = effectiveDate,
            projects = projects,
            recruiters = recruiters,
            banks = banks,
            laborTypes = laborTypes,
            collaborators = collaborators,
            supportsCollaborators = supportsCollaborators
        )
    }

    fun parseStageUploadResponse(json: JSONObject, fallbackFileName: String): StagedDocumentRef {
        val stageId = json.optString("stage_id", "").trim()
        val docType = json.optString("document_type", "").trim()
        val mimeType = json.optString("mime_type", "").trim()
        val sizeBytes = json.optLong("size_bytes", -1L)
        val status = json.optString("status", "").trim()
        if (!UUID_REGEX.matches(stageId) || docType !in ALLOWED_STAGE_DOCUMENT_TYPES || sizeBytes <= 0L || status != "STAGED") {
            throw contractInvalid("STAGE_RESPONSE_INVALID")
        }
        return StagedDocumentRef(
            stageId = stageId,
            documentType = docType,
            fileName = fallbackFileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes
        )
    }

    fun parseFullProfileBatchResponse(json: JSONObject): FullProfileBatchResult {
        val submissionId = json.optString("submission_id", "").trim()
        val state = json.optString("state", "").trim()
        val version = json.optInt("version", 0)
        val entryIdsArr = json.optJSONArray("entry_ids") ?: throw contractInvalid("BATCH_ENTRY_IDS_MISSING")
        if (!UUID_REGEX.matches(submissionId) || state.isEmpty() || version < 1 || entryIdsArr.length() < 1) {
            throw contractInvalid("BATCH_RESPONSE_INVALID")
        }
        val entryIds = buildList {
            for (i in 0 until entryIdsArr.length()) {
                val eid = entryIdsArr.optString(i, "").trim()
                if (!UUID_REGEX.matches(eid)) throw contractInvalid("BATCH_ENTRY_ID_INVALID")
                add(eid)
            }
        }
        val employeeCodes = buildList {
            val codesArr = json.optJSONArray("employee_codes")
            if (codesArr != null) {
                for (i in 0 until codesArr.length()) {
                    val code = codesArr.optString(i, "").trim()
                    if (code.isNotEmpty()) add(code)
                }
            }
        }
        return FullProfileBatchResult(
            submissionId = submissionId,
            state = state,
            version = version,
            entryIds = entryIds,
            employeeCodes = employeeCodes
        )
    }

    fun parseWorkerDirectoryPage(json: JSONObject, requestedScope: String): WorkerDirectoryPageResult {
        val scope = json.optString("scope", "").trim()
        if (scope != requestedScope || scope !in ALLOWED_WORKER_SCOPES) {
            throw contractInvalid("WORKER_SCOPE_MISMATCH")
        }
        val itemsArr = json.optJSONArray("items") ?: throw contractInvalid("WORKER_ITEMS_MISSING")
        val rows = buildList {
            for (i in 0 until itemsArr.length()) {
                val item = itemsArr.optJSONObject(i) ?: throw contractInvalid("WORKER_ITEM_INVALID")
                val entryId = item.optString("entry_id", "").trim()
                val entryVersion = item.optInt("entry_version", 0)
                if (!UUID_REGEX.matches(entryId) || entryVersion < 1) {
                    throw contractInvalid("WORKER_ENTRY_INVALID")
                }
                val actionsObj = item.optJSONObject("allowed_actions")
                    ?: throw contractInvalid("WORKER_ALLOWED_ACTIONS_MISSING")

                val paymentObj = item.optJSONObject("payment")
                val paymentSummary = if (paymentObj != null && paymentObj.optString("state") == "provided") {
                    listOfNotNull(
                        paymentObj.optNullableString("bank_name") ?: paymentObj.optNullableString("bank_id"),
                        paymentObj.optNullableString("account_number")
                    ).joinToString(" · ")
                } else {
                    ""
                }

                val pendingObj = item.optJSONObject("pending_request")
                val pendingSummary = if (pendingObj != null) {
                    "Đang chờ duyệt"
                } else {
                    ""
                }

                val decisionObj = item.optJSONObject("last_decision")
                val decisionSummary = if (decisionObj != null) {
                    val rawState = decisionObj.optString("state", "").trim()
                    val vnDecision = when (rawState.uppercase(Locale.ROOT)) {
                        "APPROVED" -> "Đã duyệt"
                        "REJECTED" -> "Từ chối"
                        "CANCELLED" -> "Đã hủy"
                        "PENDING" -> "Đang chờ duyệt"
                        else -> rawState
                    }
                    if (vnDecision.isNotEmpty()) "Quyết định gần nhất: $vnDecision" else ""
                } else {
                    ""
                }

                add(
                    WorkerProfileEntity(
                        cacheKey = "$scope:$entryId",
                        scopeKey = scope,
                        entryId = entryId,
                        entryVersion = entryVersion,
                        submissionState = item.optString("submission_state", ""),
                        employeeCode = item.optString("employee_code", ""),
                        displayName = item.optString("display_name", ""),
                        projectId = item.optString("project_id", ""),
                        projectDisplay = item.optString("project_display", ""),
                        firstWorkDate = item.optString("first_work_date", ""),
                        laborType = item.optString("labor_type", ""),
                        laborTypeDisplay = item.optString("labor_type_display", ""),
                        employmentStatus = item.optString("employment_status", ""),
                        recruiterId = item.optString("recruiter_id", ""),
                        recruiterDisplay = item.optString("recruiter_display", ""),
                        paymentSummary = paymentSummary,
                        pendingRequestSummary = pendingSummary,
                        lastDecisionSummary = decisionSummary,
                        isProjectManager = item.optBoolean("is_project_manager", false),
                        canView = actionsObj.optBoolean("view", false),
                        canViewPii = actionsObj.optBoolean("view_pii", false),
                        canViewPayment = actionsObj.optBoolean("view_payment", false),
                        canProposeChange = actionsObj.optBoolean("propose_change", false),
                        proposeChangeCode = actionsObj.optNullableString("propose_change_code"),
                        canDirectEdit = actionsObj.optBoolean("direct_edit", false),
                        providerType = item.optString("provider_type", "hrp").trim().lowercase(Locale.ROOT).ifEmpty { "hrp" },
                        collaboratorId = item.optNullableString("collaborator_id"),
                        collaboratorDisplayName = item.optNullableString("collaborator_display_name"),
                        workerId = item.optNullableString("worker_id"),
                        workerCode = item.optNullableString("worker_code"),
                        workerProfileVersion = if (item.has("worker_profile_version") && !item.isNull("worker_profile_version")) {
                            item.optInt("worker_profile_version", 0).takeIf { it > 0 }
                        } else null,
                        intakeConfirmationStatus = item.optNullableString("intake_confirmation_status"),
                        intakeConfirmedAt = item.optNullableString("intake_confirmed_at"),
                        transferSourceEntryId = item.optNullableString("transfer_source_entry_id"),
                        canSelfWithdraw = item.optBoolean("can_self_withdraw", false),
                        assignmentKind = item.optNullableString("assignment_kind")?.uppercase(Locale.ROOT) ?: "STANDARD",
                        loanHomeEntryId = item.optNullableString("loan_home_entry_id"),
                        loanHomeProjectName = item.optNullableString("loan_home_project_name"),
                        countsForRecruitmentKpi = if (item.has("counts_for_recruitment_kpi") && !item.isNull("counts_for_recruitment_kpi")) {
                            item.optBoolean("counts_for_recruitment_kpi", true)
                        } else {
                            true
                        },
                        activeLoanOutProjectName = item.optNullableString("active_loan_out_project_name"),
                        pendingLoanTargetEntryId = item.optNullableString("pending_loan_target_entry_id"),
                        pendingLoanTargetProjectName = item.optNullableString("pending_loan_target_project_name"),
                        isBorrowedId = item.optBoolean("is_borrowed_id", false),
                        borrowedHolderFullName = item.optNullableString("borrowed_holder_full_name"),
                        borrowedHolderCccdMasked = item.optNullableString("borrowed_holder_cccd_masked"),
                        suggestedOffDate = item.optNullableString("suggested_off_date"),
                        subsequentEpisodeFirstWorkDate = item.optNullableString("subsequent_episode_first_work_date"),
                        subsequentEpisodeProjectName = item.optNullableString("subsequent_episode_project_name"),
                        canAdminDeleteEpisode = item.optBoolean(
                            "can_admin_delete_episode",
                            actionsObj.optBoolean(
                                "can_admin_delete_episode",
                                actionsObj.optBoolean("admin_delete_episode", false)
                            )
                        )
                    )
                )
            }
        }

        val summaryObj = json.optJSONObject("summary")
        val summary = WorkerDirectorySummary(
            totalWorkers = summaryObj?.optInt("total_workers", rows.size) ?: rows.size,
            projectCount = summaryObj?.optInt("project_count", 0) ?: 0,
            recruiterCount = summaryObj?.optInt("recruiter_count", 0) ?: 0
        )

        return WorkerDirectoryPageResult(
            scope = scope,
            items = rows,
            pageSize = json.optInt("page_size", 25),
            hasMore = json.optBoolean("has_more", false),
            nextCursor = json.optNullableString("next_cursor"),
            authorizationDate = json.optString("authorization_date", ""),
            summary = summary
        )
    }

    fun parseOwnSubmissionsPage(json: JSONObject): OwnSubmissionsPageResult {
        val itemsArr = json.optJSONArray("items") ?: throw contractInvalid("SUBMISSIONS_ITEMS_MISSING")
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: throw contractInvalid("SUBMISSION_ITEM_INVALID")
                val submissionId = obj.optString("submission_id", "").trim()
                val version = obj.optInt("version", 0)
                if (!UUID_REGEX.matches(submissionId) || version < 1) {
                    throw contractInvalid("SUBMISSION_ITEM_INVALID")
                }
                val transitionsArr = obj.optJSONArray("allowed_transitions")
                val transitions = buildList {
                    if (transitionsArr != null) {
                        for (j in 0 until transitionsArr.length()) {
                            val t = transitionsArr.optString(j, "").trim()
                            if (t.isNotEmpty()) add(t)
                        }
                    }
                }
                add(
                    OwnSubmissionItem(
                        submissionId = submissionId,
                        state = obj.optString("state", ""),
                        version = version,
                        entryCount = obj.optInt("entry_count", 0),
                        createdAt = obj.optString("created_at", ""),
                        updatedAt = obj.optString("updated_at", ""),
                        submittedAt = obj.optNullableString("submitted_at"),
                        allowedTransitions = transitions,
                        projectScoped = obj.optBoolean("project_scoped", false)
                    )
                )
            }
        }
        return OwnSubmissionsPageResult(
            items = items,
            pageSize = json.optInt("page_size", 20),
            hasMore = json.optBoolean("has_more", false),
            nextCursor = json.optNullableString("next_cursor")
        )
    }

    fun parseEntryDetailResponse(json: JSONObject): WorkerEntryDetail {
        val entry = json.optJSONObject("entry")
            ?: json.optJSONObject("data")
            ?: throw contractInvalid("ENTRY_DETAIL_MISSING")
        val entryId = entry.optString("entry_id", "").trim()
        val submissionId = entry.optString("submission_id", "").trim()
        val version = entry.optInt("version", 0)
        val submissionIdValid = submissionId.isEmpty() || UUID_REGEX.matches(submissionId)
        if (!UUID_REGEX.matches(entryId) || !submissionIdValid || version < 1) {
            throw contractInvalid("ENTRY_DETAIL_INVALID")
        }

        val workerObj = entry.optJSONObject("worker_details") ?: throw contractInvalid("WORKER_DETAILS_MISSING")
        if (!workerObj.has("display_name") || workerObj.isNull("display_name")) {
            throw contractInvalid("WORKER_DISPLAY_NAME_MISSING")
        }
        val displayName = workerObj.optString("display_name", "").trim()
        if (displayName.length > 256) throw contractInvalid("WORKER_DISPLAY_NAME_MISSING")

        val generalNote = when (val noteRaw = entry.opt("general_note")) {
            is String -> noteRaw.ifBlank { null }
            is JSONObject -> if (noteRaw.optString("state") == "provided") {
                noteRaw.optNullableString("value")
            } else if (noteRaw.optBoolean("present", false)) {
                "(Đã ẩn theo phân quyền)"
            } else {
                null
            }
            else -> null
        }

        val paymentObj = entry.optJSONObject("payment")
        val paymentState = paymentObj?.optNullableString("state")
        val paymentVersion = paymentObj?.optInt("version", 0)?.takeIf { it > 0 }
        val bankId = paymentObj?.optNullableString("bank_id")
        val rawBankName = paymentObj?.optNullableString("bank_name")
        val bankName = rawBankName ?: bankId
        val accountNumber = paymentObj?.optNullableString("account_number")
        val accountHolderName = paymentObj?.optNullableString("account_holder_name")

        val workerDetailsStates = buildMap {
            for (field in listOf(
                "gender",
                "date_of_birth",
                "national_id",
                "national_id_issued_at",
                "national_id_issued_place",
                "address",
                "phone"
            )) {
                workerObj.extractOptionalFieldState(field)?.let { put(field, it) }
            }
        }

        val empObj = entry.optJSONObject("employment")
        val statusObj = entry.optJSONObject("employment_status")
            ?: empObj
            ?: throw contractInvalid("EMPLOYMENT_STATUS_MISSING")
        val statusCode = statusObj.optString("status", "").trim()
        val effectiveDate = statusObj.optString("effective_date", "").trim()
        val statusVersion = statusObj.optInt("version", 1)
        val leaveDate = statusObj.optNullableString("leave_date")
            ?: empObj?.optNullableString("leave_date")
            ?: entry.optNullableString("leave_date")
        val leaveReason = statusObj.optNullableString("leave_reason")
            ?: empObj?.optNullableString("leave_reason")
            ?: entry.optNullableString("leave_reason")

        val portraitObj = entry.optJSONObject("worker_portrait")
        val portraitCurrent = portraitObj?.optJSONObject("current")
        val portraitDocId = portraitCurrent?.optNullableString("document_id")?.takeIf { UUID_REGEX.matches(it) }
        val portraitPreviewPath = portraitDocId?.let { "/api/direct-entry/entries/$entryId/documents/$it/preview" }
        val portraitDownloadPath = portraitDocId?.let { "/api/direct-entry/entries/$entryId/documents/$it/download" }

        val docsArr = entry.optJSONArray("documents") ?: JSONArray()
        val documents = buildList {
            for (i in 0 until docsArr.length()) {
                val doc = docsArr.optJSONObject(i) ?: continue
                val docId = doc.optString("document_id", "").trim()
                if (!UUID_REGEX.matches(docId)) continue
                val docType = doc.optString("document_type", "").trim()
                val uploadStatus = doc.optString("upload_status", "").trim()
                val isReady = uploadStatus == "READY"
                val previewPath = when {
                    !isReady -> null
                    docType == "WORKER_PORTRAIT" -> "/api/direct-entry/entries/$entryId/documents/$docId/preview"
                    (docType == "CCCD_FRONT" || docType == "CCCD_BACK") &&
                        doc.optString("mime_type", "").startsWith("image/") ->
                        "/api/direct-entry/entries/$entryId/documents/$docId/cccd-preview"
                    docType == "BANK_QR" &&
                        doc.optString("mime_type", "").startsWith("image/") ->
                        doc.optNullableString("preview_path")
                            ?: "/api/direct-entry/entries/$entryId/documents/$docId/download"
                    else -> null
                }
                val downloadPath = if (isReady) {
                    "/api/direct-entry/entries/$entryId/documents/$docId/download"
                } else {
                    null
                }
                add(
                    EntryDocumentItem(
                        documentId = docId,
                        documentType = docType,
                        version = doc.optInt("version", 1),
                        sizeBytes = doc.optLong("size_bytes", 0L),
                        mimeType = doc.optString("mime_type", ""),
                        uploadStatus = uploadStatus,
                        scanStatus = doc.optString("scan_status", ""),
                        validationStatus = doc.optString("validation_status", ""),
                        previewPath = previewPath,
                        downloadPath = downloadPath,
                        inheritedFromEntryId = doc.optNullableString("inherited_from_entry_id")
                    )
                )
            }
        }

        val fileVersions = buildMap {
            for (spec in DIRECT_EDIT_DOCUMENT_TYPES) {
                val readyMatches = documents.filter { it.documentType == spec.type && it.uploadStatus == "READY" }
                if (readyMatches.isNotEmpty()) {
                    val maxVer = readyMatches.maxOf { it.version.coerceAtLeast(1) }
                    put(spec.type, maxVer)
                } else if (spec.type == "WORKER_PORTRAIT" && portraitDocId != null && portraitCurrent != null) {
                    put("WORKER_PORTRAIT", portraitCurrent.optInt("version", 1).coerceAtLeast(1))
                }
            }
        }

        val rawDetailPhone = workerObj.extractOptionalFieldValue("phone")
        val detailPhoneMasked = isMaskedPhone(
            rawDetailPhone,
            entry.optBoolean("phone_masked", false) || workerObj.optBoolean("phone_masked", false)
        )
        return WorkerEntryDetail(
            entryId = entryId,
            submissionId = submissionId,
            version = version,
            projectId = entry.optString("project_id", ""),
            firstWorkDate = entry.optString("first_work_date", ""),
            employeeCode = entry.optString("employee_code", ""),
            recruiterId = entry.optString("recruiter_id", ""),
            teamId = entry.optString("team_id", ""),
            providerType = entry.optString("provider_type", ""),
            laborType = entry.optString("labor_type", ""),
            laborTypeDisplay = entry.optString("labor_type_display", ""),
            displayName = displayName,
            gender = workerObj.extractOptionalFieldValue("gender"),
            dateOfBirth = workerObj.extractOptionalFieldValue("date_of_birth"),
            nationalId = workerObj.extractOptionalFieldValue("national_id"),
            nationalIdIssuedAt = workerObj.extractOptionalFieldValue("national_id_issued_at"),
            nationalIdIssuedPlace = workerObj.extractOptionalFieldValue("national_id_issued_place"),
            address = workerObj.extractOptionalFieldValue("address"),
            phone = rawDetailPhone,
            generalNote = generalNote,
            paymentState = paymentState,
            paymentVersion = paymentVersion,
            bankId = bankId,
            bankName = bankName,
            rawBankName = rawBankName,
            accountNumber = accountNumber,
            accountHolderName = accountHolderName,
            employmentStatus = statusCode,
            employmentEffectiveDate = effectiveDate,
            employmentStatusVersion = statusVersion,
            employmentLeaveReason = leaveReason,
            employmentLeaveDate = leaveDate,
            portraitPreviewPath = portraitPreviewPath,
            portraitDownloadPath = portraitDownloadPath,
            documents = documents,
            workerDetailsStates = workerDetailsStates,
            fileVersions = fileVersions,
            collaboratorId = entry.optNullableString("collaborator_id"),
            collaboratorDisplayName = entry.optNullableString("collaborator_display_name"),
            recruiterDisplay = entry.optNullableString("recruiter_display"),
            workerId = entry.optNullableString("worker_id"),
            workerCode = entry.optNullableString("worker_code"),
            workerProfileVersion = if (entry.has("worker_profile_version") && !entry.isNull("worker_profile_version")) {
                entry.optInt("worker_profile_version", 0).takeIf { it > 0 }
            } else null,
            intakeConfirmationStatus = entry.optNullableString("intake_confirmation_status"),
            intakeConfirmedAt = entry.optNullableString("intake_confirmed_at"),
            transferSourceEntryId = entry.optNullableString("transfer_source_entry_id"),
            canSelfWithdraw = entry.optBoolean("can_self_withdraw", false),
            phoneMasked = detailPhoneMasked,
            assignmentKind = entry.optNullableString("assignment_kind")?.uppercase(Locale.ROOT) ?: "STANDARD",
            loanHomeEntryId = entry.optNullableString("loan_home_entry_id"),
            loanHomeProjectName = entry.optNullableString("loan_home_project_name"),
            countsForRecruitmentKpi = if (entry.has("counts_for_recruitment_kpi") && !entry.isNull("counts_for_recruitment_kpi")) {
                entry.optBoolean("counts_for_recruitment_kpi", true)
            } else {
                true
            },
            activeLoanOutProjectName = entry.optNullableString("active_loan_out_project_name"),
            pendingLoanTargetEntryId = entry.optNullableString("pending_loan_target_entry_id"),
            pendingLoanTargetProjectName = entry.optNullableString("pending_loan_target_project_name"),
            isBorrowedId = entry.optBoolean("is_borrowed_id", false),
            borrowedHolderFullName = entry.optNullableString("borrowed_holder_full_name"),
            borrowedHolderCccdMasked = entry.optNullableString("borrowed_holder_cccd_masked"),
            borrowedHolderCccd = entry.optNullableString("borrowed_holder_cccd"),
            suggestedOffDate = entry.optNullableString("suggested_off_date")
                ?: statusObj.optNullableString("suggested_off_date"),
            subsequentEpisodeFirstWorkDate = entry.optNullableString("subsequent_episode_first_work_date")
                ?: statusObj.optNullableString("subsequent_episode_first_work_date"),
            subsequentEpisodeProjectName = entry.optNullableString("subsequent_episode_project_name")
                ?: statusObj.optNullableString("subsequent_episode_project_name"),
            canAdminDeleteEpisode = entry.optBoolean(
                "can_admin_delete_episode",
                json.optBoolean(
                    "can_admin_delete_episode",
                    (entry.optJSONObject("allowed_actions") ?: json.optJSONObject("allowed_actions"))
                        ?.optBoolean("can_admin_delete_episode", false) ?: false
                )
            )
        )
    }

    fun buildAdminDeleteEpisodePayload(
        expectedVersion: Int,
        reason: String,
        idempotencyKey: String
    ): JSONObject {
        if (expectedVersion < 1) {
            throw invalid("VERSION_REQUIRED", "Thiếu phiên bản đối chiếu (expected_version) khi cập nhật hồ sơ.")
        }
        val trimmedReason = reason.trim()
        if (trimmedReason.length !in 3..500 || hasControlCharacter(trimmedReason)) {
            throw invalid(
                "EPISODE_DELETE_REASON_INVALID",
                "Vui lòng nhập lý do xóa đợt làm việc từ 3 đến 500 ký tự."
            )
        }
        val cleanKey = idempotencyKey.trim()
        if (!UUID_REGEX.matches(cleanKey)) {
            throw invalid("IDEMPOTENCY_KEY_INVALID", "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ.")
        }
        return JSONObject()
            .put("expected_version", expectedVersion)
            .put("reason", trimmedReason)
            .put("idempotency_key", cleanKey)
    }

    fun parseAdminDeleteEpisodeResponse(
        json: JSONObject,
        expectedEntryId: String
    ): AdminDeleteEpisodeResult {
        val container = json.optJSONObject("data") ?: json
        val returnedId = container.optNullableString("entry_id") ?: expectedEntryId.trim()
        return AdminDeleteEpisodeResult(
            entryId = returnedId,
            deleted = container.optBoolean("deleted", true),
            replayed = container.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    fun parseChangeRequestCreatedResponse(json: JSONObject): ChangeRequestCreatedSummary {
        val requestId = json.optString("request_id", "").trim()
        val state = json.optString("state", "").trim()
        val items = json.optInt("items", 0)
        if (!UUID_REGEX.matches(requestId) || state != "PENDING" || items < 1) {
            throw contractInvalid("CHANGE_REQUEST_RESPONSE_INVALID")
        }
        return ChangeRequestCreatedSummary(
            requestId = requestId,
            state = state,
            itemsCount = items
        )
    }

    private val SHA256_LOWER_HEX_REGEX = Regex("^[0-9a-f]{64}$")
    private val LAST4_DIGITS_REGEX = Regex("^[0-9]{4}$")

    fun buildSubmissionTransitionPayload(
        expectedVersion: Int,
        targetState: String,
        idempotencyKey: String,
        duplicateCccdFingerprint: String? = null,
        duplicateCccdCount: Int? = null
    ): JSONObject {
        if (expectedVersion < 1) {
            throw invalid("SUBMISSION_TRANSITION_INVALID", "Phiên bản đợt nhập không hợp lệ.")
        }
        if (targetState !in setOf("DRAFT", "SUBMITTED")) {
            throw invalid("SUBMISSION_TRANSITION_INVALID", "Trạng thái chuyển đổi không hợp lệ: $targetState")
        }
        if (!UUID_REGEX.matches(idempotencyKey.trim())) {
            throw invalid("IDEMPOTENCY_KEY_INVALID", "Khóa chống gửi trùng không hợp lệ.")
        }
        val payload = JSONObject()
            .put("expected_version", expectedVersion)
            .put("target_state", targetState)
            .put("idempotency_key", idempotencyKey.trim())

        if (duplicateCccdFingerprint != null || duplicateCccdCount != null) {
            val cleanFp = duplicateCccdFingerprint?.trim().orEmpty()
            val count = duplicateCccdCount ?: 0
            if (targetState != "SUBMITTED" || !SHA256_LOWER_HEX_REGEX.matches(cleanFp) || count !in 1..1000) {
                throw invalid("SUBMISSION_TRANSITION_INVALID", "Xác nhận trùng CCCD không hợp lệ.")
            }
            payload.put("duplicate_cccd_fingerprint", cleanFp)
            payload.put("duplicate_cccd_count", count)
        }
        return payload
    }

    fun parseDuplicateCccdPreflightResponse(
        json: JSONObject,
        expectedSubmissionId: String
    ): DuplicateCccdPreflightResult {
        val submissionId = json.optString("submission_id", "").trim()
        val version = json.optInt("version", 0)
        val fingerprint = json.optString("fingerprint", "").trim()
        val conflictCount = json.optInt("conflict_count", -1)
        val conflictsArr = json.optJSONArray("conflicts") ?: throw contractInvalid("PREFLIGHT_CONFLICTS_MISSING")

        if (!UUID_REGEX.matches(submissionId) ||
            submissionId != expectedSubmissionId.trim() ||
            version < 1 ||
            !SHA256_LOWER_HEX_REGEX.matches(fingerprint) ||
            conflictCount !in 0..1000 ||
            conflictsArr.length() > conflictCount
        ) {
            throw contractInvalid("PREFLIGHT_RESPONSE_INVALID")
        }

        val conflicts = buildList {
            for (i in 0 until conflictsArr.length()) {
                val c = conflictsArr.optJSONObject(i) ?: throw contractInvalid("PREFLIGHT_CONFLICT_ITEM_INVALID")
                val ref = c.optString("conflict_ref", "").trim()
                val draftName = c.optString("draft_display_name", "")
                val projDisplay = c.optNullableString("project_display")
                val empStatus = c.optString("employment_status", "").trim()
                val last4 = c.optString("cccd_last4", "").trim()
                if (ref.isEmpty() || empStatus !in setOf("ON", "UNCONFIRMED") || !LAST4_DIGITS_REGEX.matches(last4)) {
                    throw contractInvalid("PREFLIGHT_CONFLICT_ITEM_INVALID")
                }
                add(
                    DuplicateCccdPreflightConflict(
                        conflictRef = ref,
                        draftDisplayName = draftName,
                        projectDisplay = projDisplay,
                        employmentStatus = empStatus,
                        cccdLast4 = last4
                    )
                )
            }
        }
        return DuplicateCccdPreflightResult(
            submissionId = submissionId,
            version = version,
            fingerprint = fingerprint,
            conflictCount = conflictCount,
            conflicts = conflicts
        )
    }

    fun parseSubmissionVersionResponse(
        json: JSONObject,
        expectedSubmissionId: String
    ): Int {
        val container = json.optJSONObject("submission")
            ?: json.optJSONObject("data")
            ?: json
        val returnedId = container.optNullableString("submission_id")
            ?: json.optNullableString("submission_id")
        if (returnedId != null && !returnedId.equals(expectedSubmissionId.trim(), ignoreCase = true)) {
            throw contractInvalid("SUBMISSION_VERSION_RESPONSE_INVALID")
        }
        val version = container.optInt("version", 0).takeIf { it >= 1 }
            ?: json.optInt("version", 0)
        if (version < 1) {
            throw contractInvalid("SUBMISSION_VERSION_RESPONSE_INVALID")
        }
        return version
    }

    fun parseSubmissionTransitionResponse(
        json: JSONObject,
        expectedSubmissionId: String
    ): SubmissionTransitionResult {
        val submissionId = json.optString("submission_id", "").trim()
        val state = json.optString("state", "").trim()
        val version = json.optInt("version", 0)
        if (!UUID_REGEX.matches(submissionId) ||
            submissionId != expectedSubmissionId.trim() ||
            state !in setOf("DRAFT", "REVIEW", "SUBMITTED") ||
            version < 1
        ) {
            throw contractInvalid("SUBMISSION_TRANSITION_RESPONSE_INVALID")
        }
        return SubmissionTransitionResult(
            submissionId = submissionId,
            state = state,
            version = version
        )
    }

    val ALLOWED_CCCD_REVIEW_STATUS_FILTERS = setOf(
        "NEEDS_REVIEW",
        "MISMATCH",
        "QR_UNREADABLE",
        "PENDING",
        "MATCHED_INITIAL",
        "RESOLVED",
        "ALL"
    )

    val ALLOWED_CCCD_STANDARDIZE_FIELDS = setOf(
        "national_id",
        "display_name",
        "date_of_birth",
        "gender",
        "address",
        "national_id_issued_at"
    )

    fun formatIsoTimestampHcmUi(isoOrNull: String?, fallbackIso: String? = null): String {
        val raw = isoOrNull?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallbackIso?.trim()?.takeIf { it.isNotEmpty() }
            ?: return ""
        val epochMs = runCatching { AttendanceTimeContract.parseIsoInstantToEpochMillis(raw) }.getOrNull()
        if (epochMs != null) {
            return SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            }.format(Date(epochMs))
        }
        val dateOnly = raw.take(10)
        return if (ISO_DATE_REGEX.matches(dateOnly)) isoDateToUiDate(dateOnly) else raw
    }

    fun formatWorkerProfileCreatorDisplay(createdByDisplayName: String?): String =
        createdByDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Chưa ghi nhận"

    fun formatWorkerProfileCreatedAtVn(createdAt: String?): String {
        val raw = createdAt?.trim()?.takeIf { it.isNotEmpty() } ?: return "Chưa ghi nhận"
        val epochMs = runCatching { AttendanceTimeContract.parseIsoInstantToEpochMillis(raw) }.getOrNull()
        if (epochMs != null) {
            return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            }.format(Date(epochMs))
        }
        return if (ISO_DATE_REGEX.matches(raw)) isoDateToUiDate(raw) else raw
    }

    private val SYSTEM_REVISION_REASON_REGEX = Regex(
        pattern = "(?i)(phase\\s*\\d+\\s+backfill|\\bbackfill\\b|\\brehearsal\\b|\\bmigration\\b|\\bsystem[_\\s-]?sync\\b)"
    )
    private val TECHNICAL_PAREN_RUN_ID_REGEX = Regex(
        pattern = "\\s*\\([^)]*(?:run_id\\s*=|[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})[^)]*\\)"
    )
    private val PURE_TECHNICAL_KEY_REGEX = Regex("^[a-z][a-z0-9_]*$")
    private val INTERNAL_REVISION_FIELDS = setOf(
        "identity_status",
        "national_id_kind",
        "profile_candidate_id",
        "cccd_hash",
        "cccd_ref",
        "cccd_last4",
        "cccd_locked",
        "worker_id",
        "merged_from_worker_id",
        "merged_into_worker_id",
        "canonical_worker_id",
        "source_entry_id",
        "reconciliation_hold_id",
        "version",
        "profile_version",
        "created_at",
        "updated_at",
        "created_by",
        "updated_by",
        "run_id",
        "candidate_id"
    )

    fun isSystemRevision(source: String?, reasonNote: String?): Boolean {
        val src = source?.trim()?.uppercase(Locale.US).orEmpty()
        if (src.contains("BACKFILL") || src.contains("MIGRATION") || src.contains("SYSTEM")) return true
        val reason = reasonNote?.trim().orEmpty()
        return reason.isNotEmpty() && SYSTEM_REVISION_REASON_REGEX.containsMatchIn(reason)
    }

    fun formatRevisionSourceLabel(source: String?, reasonNote: String? = null, version: Int = 1): String {
        if (isSystemRevision(source, reasonNote)) return "Đồng bộ từ hệ thống"
        val raw = source?.trim().orEmpty()
        if (raw.isEmpty()) return if (version <= 1) "Khởi tạo hồ sơ" else "Cập nhật thông tin"
        return when (raw.uppercase(Locale.US)) {
            "CREATE", "CREATED", "INTAKE_CREATE", "INITIAL", "INITIAL_CREATE" -> "Tạo hồ sơ mới"
            "INTAKE_EDIT", "INTAKE_UPDATE", "PATCH", "PROFILE_PATCH", "UPDATE", "UPDATED" -> "Cập nhật thông tin"
            "PRIVILEGED_EDIT", "ADMIN_EDIT", "DIRECT_EDIT" -> "Sửa trực tiếp"
            "RECONCILE_MERGE", "MERGE", "HOLD_RESOLVE", "RECONCILIATION" -> "Hợp nhất hồ sơ"
            "CHANGE_REQUEST", "APPROVED_CHANGE_REQUEST" -> "Duyệt đề xuất sửa"
            else -> {
                val isAsciiEnum = raw.all { it.code < 128 && (it.isLetterOrDigit() || it == '_' || it == '-') }
                if (isAsciiEnum) "Cập nhật thông tin" else raw
            }
        }
    }

    fun formatRevisionChangedFieldsUi(fields: List<String>): List<String> {
        val result = LinkedHashSet<String>()
        for (raw in fields) {
            val key = raw.trim()
            if (key.isEmpty()) continue
            val lower = key.lowercase(Locale.US)
            if (lower in INTERNAL_REVISION_FIELDS) continue
            val label = when (lower) {
                "display_name", "full_name" -> "Họ và tên"
                "national_id", "national_id_normalized", "cccd" -> "Số CCCD"
                "date_of_birth", "dob" -> "Ngày sinh"
                "gender" -> "Giới tính"
                "phone", "phone_number" -> "Số điện thoại"
                "address", "permanent_address" -> "Địa chỉ"
                "national_id_issued_at", "cccd_issue_date" -> "Ngày cấp CCCD"
                "national_id_issued_place", "cccd_issue_place" -> "Nơi cấp CCCD"
                "worker_code" -> "Mã NLĐ"
                "employee_code" -> "Mã đợt"
                "bank_name" -> "Ngân hàng"
                "bank_account_no", "bank_account_number" -> "Số tài khoản"
                "bank_account_holder" -> "Chủ tài khoản"
                "general_note", "note" -> "Ghi chú"
                "employment_status" -> "Trạng thái làm việc"
                "project_id" -> "Dự án"
                "recruiter_id" -> "Người tuyển"
                "collaborator_id" -> "CTV"
                "provider_type" -> "Nguồn tuyển"
                "labor_type" -> "Loại hình LĐ"
                "first_work_date" -> "Ngày bắt đầu"
                "leave_date" -> "Ngày nghỉ"
                "leave_reason_text" -> "Lý do nghỉ"
                else -> when {
                    lower.endsWith("_id") || lower.endsWith("_hash") || lower.endsWith("_ref") -> null
                    PURE_TECHNICAL_KEY_REGEX.matches(lower) && lower.contains('_') -> "Thông tin khác"
                    else -> key
                }
            }
            if (!label.isNullOrBlank()) result.add(label)
        }
        return result.toList()
    }

    fun formatRevisionReasonUi(source: String?, reasonNote: String?): String? {
        val raw = reasonNote?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (isSystemRevision(source, raw)) {
            return "Đồng bộ hồ sơ từ dữ liệu hệ thống cũ"
        }
        val cleaned = TECHNICAL_PAREN_RUN_ID_REGEX.replace(raw, "").trim()
        return cleaned.ifEmpty { null }
    }

    fun parseCccdReviewQueueResponse(json: JSONObject): CccdReviewQueuePage {
        val scopeKind = json.optString("scope_kind", "own").trim()
        val statusFilter = json.optString("status_filter", "NEEDS_REVIEW").trim()
        val limit = json.optInt("limit", 25).coerceIn(1, 100)
        val offset = json.optInt("offset", 0).coerceAtLeast(0)
        val totalCount = json.optInt("total_count", 0).coerceAtLeast(0)

        val summaryObj = json.optJSONObject("summary")
        val summary = CccdReviewSummary(
            totalCount = summaryObj?.optInt("total_count", totalCount) ?: totalCount,
            needsReviewCount = summaryObj?.optInt("needs_review_count", 0) ?: 0,
            mismatchCount = summaryObj?.optInt("mismatch_count", 0) ?: 0,
            qrUnreadableCount = summaryObj?.optInt("qr_unreadable_count", 0) ?: 0,
            pendingCount = summaryObj?.optInt("pending_count", 0) ?: 0,
            matchedInitialCount = summaryObj?.optInt("matched_initial_count", 0) ?: 0,
            resolvedCount = summaryObj?.optInt("resolved_count", 0) ?: 0
        )

        val rowsArr = json.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsArr.length()) {
                val r = rowsArr.optJSONObject(i) ?: continue
                val entryId = r.optString("entry_id", "").trim()
                if (!UUID_REGEX.matches(entryId)) continue
                val qrObj = r.optJSONObject("qr_extracted_payload")
                val qrPayload = if (qrObj != null) {
                    val cccd12 = qrObj.optString("cccd_12", "").trim()
                    if (cccd12.isNotEmpty()) {
                        val gCanon = qrObj.optNullableString("gender_canonical")
                        val gUi = qrObj.optNullableString("gender_raw") ?: when (gCanon) {
                            "MALE" -> "Nam"
                            "FEMALE" -> "Nữ"
                            else -> null
                        }
                        CccdDecodedQrPayload(
                            cccd12 = cccd12,
                            legacyId9 = qrObj.optNullableString("legacy_id_9"),
                            fullName = qrObj.optNullableString("full_name"),
                            dateOfBirthUi = qrObj.optNullableString("date_of_birth_ui"),
                            genderCanonical = gCanon,
                            genderUi = gUi,
                            address = qrObj.optNullableString("address"),
                            issueDateUi = qrObj.optNullableString("issue_date_ui")
                        )
                    } else null
                } else null

                val compArr = r.optJSONArray("comparison") ?: JSONArray()
                val comparison = buildList {
                    for (j in 0 until compArr.length()) {
                        val c = compArr.optJSONObject(j) ?: continue
                        val fieldKey = c.optString("field", "").trim()
                        if (fieldKey.isEmpty()) continue
                        add(
                            CccdReviewComparisonField(
                                field = fieldKey,
                                label = c.optString("label", fieldKey),
                                enteredValue = c.optNullableString("entered_value"),
                                qrValue = c.optNullableString("qr_value"),
                                status = c.optString("status", "QR_MISSING").trim()
                            )
                        )
                    }
                }

                add(
                    CccdReviewQueueItem(
                        entryId = entryId,
                        submissionId = r.optString("submission_id", "").trim(),
                        submissionState = r.optString("submission_state", "").trim(),
                        entryVersion = r.optInt("entry_version", 1).coerceAtLeast(1),
                        employeeCode = r.optString("employee_code", "").trim(),
                        projectId = r.optString("project_id", "").trim(),
                        projectDisplay = r.optString("project_display", "").trim(),
                        firstWorkDate = r.optString("first_work_date", "").trim(),
                        recruiterId = r.optString("recruiter_id", "").trim(),
                        recruiterDisplay = r.optString("recruiter_display", "").trim(),
                        enteredDisplayName = r.optString("entered_display_name", "").trim(),
                        enteredNationalId = r.optNullableString("entered_national_id"),
                        enteredDateOfBirth = r.optNullableString("entered_date_of_birth"),
                        enteredGender = r.optNullableString("entered_gender"),
                        enteredAddress = r.optNullableString("entered_address"),
                        enteredNationalIdIssuedAt = r.optNullableString("entered_national_id_issued_at"),
                        cccdFrontDocumentId = r.optNullableString("cccd_front_document_id"),
                        cccdFrontUploadStatus = r.optNullableString("cccd_front_upload_status"),
                        cccdFrontQrStatus = r.optString("cccd_front_qr_status", "NOT_UPLOADED").trim(),
                        cccdFrontPreviewPath = r.optNullableString("cccd_front_preview_path"),
                        cccdBackDocumentId = r.optNullableString("cccd_back_document_id"),
                        cccdBackUploadStatus = r.optNullableString("cccd_back_upload_status"),
                        cccdBackQrStatus = r.optString("cccd_back_qr_status", "NOT_UPLOADED").trim(),
                        cccdBackPreviewPath = r.optNullableString("cccd_back_preview_path"),
                        qrExtractedPayload = qrPayload,
                        reconciliationStatus = r.optString("reconciliation_status", "PENDING").trim(),
                        resolutionAction = r.optNullableString("resolution_action"),
                        resolvedAt = r.optNullableString("resolved_at"),
                        resolvedByUserId = r.optNullableString("resolved_by_user_id"),
                        resolutionNote = r.optNullableString("resolution_note"),
                        comparison = comparison
                    )
                )
            }
        }

        return CccdReviewQueuePage(
            scopeKind = scopeKind,
            statusFilter = statusFilter,
            limit = limit,
            offset = offset,
            totalCount = totalCount,
            summary = summary,
            rows = rows
        )
    }

    fun buildCccdReviewUpdateEnteredCccdPayload(
        expectedEntryVersion: Int,
        nationalId: String,
        applyBlankFieldsFromQr: Boolean = true,
        reason: String? = null
    ): JSONObject {
        if (expectedEntryVersion < 1) {
            throw invalid("EXPECTED_VERSION_INVALID", "Phiên bản hồ sơ không hợp lệ.")
        }
        val cleanCccd = nationalId.trim()
        if (!isValidCccd12(cleanCccd)) {
            throw invalid("NATIONAL_ID_INVALID", "Số CCCD cần sửa phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu).")
        }
        val cleanReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanReason != null && (cleanReason.length > 500 || hasControlCharacter(cleanReason))) {
            throw invalid("REASON_INVALID", "Ghi chú xử lý không hợp lệ (tối đa 500 ký tự).")
        }
        return JSONObject()
            .put("action", "UPDATE_ENTERED_CCCD")
            .put("expected_entry_version", expectedEntryVersion)
            .put("national_id", cleanCccd)
            .put("apply_blank_fields_from_qr", applyBlankFieldsFromQr)
            .put("reason", cleanReason ?: JSONObject.NULL)
    }

    fun buildCccdReviewStandardizeFromQrPayload(
        expectedEntryVersion: Int,
        fields: List<String>,
        reason: String? = null
    ): JSONObject {
        if (expectedEntryVersion < 1) {
            throw invalid("EXPECTED_VERSION_INVALID", "Phiên bản hồ sơ không hợp lệ.")
        }
        val distinctFields = fields.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (distinctFields.isEmpty() || distinctFields.any { it !in ALLOWED_CCCD_STANDARDIZE_FIELDS }) {
            throw invalid("STANDARDIZE_FIELDS_INVALID", "Vui lòng chọn ít nhất 1 trường hợp lệ để chuẩn hóa từ QR.")
        }
        val cleanReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanReason != null && (cleanReason.length > 500 || hasControlCharacter(cleanReason))) {
            throw invalid("REASON_INVALID", "Ghi chú xử lý không hợp lệ (tối đa 500 ký tự).")
        }
        val fieldsArr = JSONArray()
        distinctFields.forEach { fieldsArr.put(it) }
        return JSONObject()
            .put("action", "STANDARDIZE_FROM_QR")
            .put("expected_entry_version", expectedEntryVersion)
            .put("fields", fieldsArr)
            .put("reason", cleanReason ?: JSONObject.NULL)
    }

    fun parseCccdReviewResolveResponse(
        json: JSONObject,
        expectedEntryId: String
    ): CccdReviewResolveResult {
        val entryId = json.optString("entry_id", "").trim()
        val entryVersion = json.optInt("entry_version", 0)
        val action = json.optString("action", "").trim()
        val reconciliationStatus = json.optString("reconciliation_status", "").trim()
        if (!UUID_REGEX.matches(entryId) || entryId != expectedEntryId.trim() || entryVersion < 1) {
            throw contractInvalid("CCCD_REVIEW_RESOLVE_RESPONSE_INVALID")
        }
        val updatedArr = json.optJSONArray("updated_fields") ?: JSONArray()
        val updatedFields = buildList {
            for (i in 0 until updatedArr.length()) {
                val f = updatedArr.optString(i, "").trim()
                if (f.isNotEmpty()) add(f)
            }
        }
        return CccdReviewResolveResult(
            entryId = entryId,
            entryVersion = entryVersion,
            action = action,
            reconciliationStatus = reconciliationStatus,
            updatedFields = updatedFields
        )
    }

    fun parseCccdQrRetryResponse(
        json: JSONObject,
        expectedEntryId: String
    ): CccdQrRetryResult {
        val entryId = json.optString("entry_id", "").trim()
        val entryVersion = json.optInt("entry_version", 0)
        val reconciliationStatus = json.optString("reconciliation_status", "PENDING").trim()
        val frontQrStatus = json.optString("front_qr_status", "NOT_UPLOADED").trim()
        val backQrStatus = json.optString("back_qr_status", "NOT_UPLOADED").trim()
        if (!UUID_REGEX.matches(entryId) || entryId != expectedEntryId.trim() || entryVersion < 1) {
            throw contractInvalid("CCCD_QR_RETRY_RESPONSE_INVALID")
        }
        val filledArr = json.optJSONArray("auto_filled_fields") ?: JSONArray()
        val autoFilled = buildList {
            for (i in 0 until filledArr.length()) {
                val f = filledArr.optString(i, "").trim()
                if (f.isNotEmpty()) add(f)
            }
        }
        return CccdQrRetryResult(
            entryId = entryId,
            entryVersion = entryVersion,
            reconciliationStatus = reconciliationStatus,
            frontQrStatus = frontQrStatus,
            backQrStatus = backQrStatus,
            autoFilledFields = autoFilled
        )
    }

    // =========================================================================
    // Worker Identity Phase 4 Builders & Parsers (fd6633e2 Contract)
    // =========================================================================

    fun buildWorkerProfileLookupPayload(nationalId: String): JSONObject {
        val clean = nationalId.trim()
        if (!isValidCccd12(clean)) {
            throw invalid(
                "WORKER_NATIONAL_ID_INVALID",
                "Số CCCD bắt buộc gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
            )
        }
        return JSONObject().put("national_id", clean)
    }

    fun buildCreateWorkerProfilePayload(draft: NewWorkerEntryDraft): JSONObject {
        val cccd = draft.cccd.trim()
        val allowWithoutId = draft.allowWithoutNationalId && cccd.isEmpty()
        if (!allowWithoutId && !isValidCccd12(cccd)) {
            throw invalid(
                "WORKER_NATIONAL_ID_INVALID",
                "Số CCCD bắt buộc gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
            )
        }
        val displayName = draft.fullName.trim()
        if (displayName.isEmpty() || displayName.length > 256 || isFormulaLikeCell(displayName) || hasControlCharacter(displayName)) {
            throw invalid(
                "WORKER_DISPLAY_NAME_INVALID",
                "Họ và tên người lao động là bắt buộc khi tạo hồ sơ định danh mới (tối đa 256 ký tự)."
            )
        }
        val payload = JSONObject()
            .put("national_id", if (allowWithoutId) JSONObject.NULL else cccd)
            .put("display_name", displayName)
        if (draft.allowWithoutNationalId) {
            payload.put("allow_without_national_id", true)
        }

        val dobRaw = draft.birthDateUi.trim()
        if (dobRaw.isNotEmpty()) {
            payload.put("date_of_birth", uiDateToIsoDate(dobRaw))
        }
        mapFlatGender(draft.genderUi)?.let { payload.put("gender", it) }

        val phone = draft.phone.trim()
        if (phone.isNotEmpty()) {
            if (phone.contains('*')) {
                throw invalid("WORKER_PHONE_INVALID", "Số điện thoại không hợp lệ (không được chứa ký tự che *).")
            }
            if (phone.length > 64 || hasControlCharacter(phone)) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Số điện thoại không hợp lệ.")
            }
            payload.put("phone", phone)
        }
        val address = draft.address.trim()
        if (address.isNotEmpty()) {
            if (address.length > 1024 || hasControlCharacter(address)) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Địa chỉ không hợp lệ.")
            }
            payload.put("address", address)
        }
        val issuedAtRaw = draft.cccdIssueDateUi.trim()
        if (issuedAtRaw.isNotEmpty()) {
            payload.put("national_id_issued_at", uiDateToIsoDate(issuedAtRaw))
        }
        val issuedPlace = draft.cccdIssuePlace.trim()
        if (issuedPlace.isNotEmpty()) {
            if (issuedPlace.length > 256 || hasControlCharacter(issuedPlace)) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Nơi cấp CCCD không hợp lệ.")
            }
            payload.put("national_id_issued_place", issuedPlace)
        }
        return payload
    }

    /**
     * Builds exact 2-key payload `{ expected_version, patch }` for `PATCH /api/direct-entry/worker-profiles/{workerId}`.
     * NEVER includes `national_id` (immutable in intake). Returns `null` when no personal field changed.
     */
    fun buildIntakePatchWorkerProfilePayload(
        expectedVersion: Int,
        draft: NewWorkerEntryDraft
    ): JSONObject? {
        if (expectedVersion < 1) {
            throw invalid("VERSION_REQUIRED", "Phiên bản hồ sơ định danh không hợp lệ.")
        }
        val patch = JSONObject()

        val nextName = draft.fullName.trim()
        val baseName = draft.lookupBaselineFullName?.trim().orEmpty()
        if (nextName != baseName) {
            if (nextName.isEmpty() || nextName.length > 256 || isFormulaLikeCell(nextName) || hasControlCharacter(nextName)) {
                throw invalid("WORKER_DISPLAY_NAME_INVALID", "Họ và tên không được để trống (tối đa 256 ký tự).")
            }
            patch.put("display_name", nextName)
        }

        val nextGender = mapFlatGender(draft.genderUi)
        val baseGender = runCatching { mapFlatGender(draft.lookupBaselineGenderUi.orEmpty()) }.getOrNull()
        if (nextGender != baseGender) {
            patch.put("gender", nextGender ?: JSONObject.NULL)
        }

        val nextDob = draft.birthDateUi.trim().takeIf { it.isNotEmpty() }?.let { uiDateToIsoDate(it) }
        val baseDob = draft.lookupBaselineBirthDateUi?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { uiDateToIsoDate(it) }.getOrNull()
        }
        if (nextDob != baseDob) {
            patch.put("date_of_birth", nextDob ?: JSONObject.NULL)
        }

        val baselinePhoneMasked = draft.isLookupPhoneMasked
        val nextPhone = draft.phone.trim().ifEmpty { null }
        val basePhone = draft.lookupBaselinePhone?.trim()?.ifEmpty { null }
        if (nextPhone != null && nextPhone.contains('*')) {
            if (!baselinePhoneMasked) {
                throw invalid("WORKER_PHONE_INVALID", "Số điện thoại không hợp lệ (không được chứa ký tự che *).")
            }
        } else if (baselinePhoneMasked) {
            if (nextPhone != null) {
                if (nextPhone.length > 64 || hasControlCharacter(nextPhone)) {
                    throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Số điện thoại không hợp lệ.")
                }
                patch.put("phone", nextPhone)
            }
            // Baseline masked & blank input -> OMIT "phone" key completely so real DB phone is preserved
        } else if (nextPhone != basePhone) {
            if (nextPhone != null && (nextPhone.length > 64 || hasControlCharacter(nextPhone))) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Số điện thoại không hợp lệ.")
            }
            patch.put("phone", nextPhone ?: JSONObject.NULL)
        }

        val nextAddress = draft.address.trim().ifEmpty { null }
        val baseAddress = draft.lookupBaselineAddress?.trim()?.ifEmpty { null }
        if (nextAddress != baseAddress) {
            if (nextAddress != null && (nextAddress.length > 1024 || hasControlCharacter(nextAddress))) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Địa chỉ không hợp lệ.")
            }
            patch.put("address", nextAddress ?: JSONObject.NULL)
        }

        val nextIssuedAt = draft.cccdIssueDateUi.trim().takeIf { it.isNotEmpty() }?.let { uiDateToIsoDate(it) }
        val baseIssuedAt = draft.lookupBaselineIssueDateUi?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { uiDateToIsoDate(it) }.getOrNull()
        }
        if (nextIssuedAt != baseIssuedAt) {
            patch.put("national_id_issued_at", nextIssuedAt ?: JSONObject.NULL)
        }

        val nextIssuedPlace = draft.cccdIssuePlace.trim().ifEmpty { null }
        val baseIssuedPlace = draft.lookupBaselineIssuePlace?.trim()?.ifEmpty { null }
        if (nextIssuedPlace != baseIssuedPlace) {
            if (nextIssuedPlace != null && (nextIssuedPlace.length > 256 || hasControlCharacter(nextIssuedPlace))) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Nơi cấp CCCD không hợp lệ.")
            }
            patch.put("national_id_issued_place", nextIssuedPlace ?: JSONObject.NULL)
        }

        if (patch.length() == 0) return null
        return JSONObject()
            .put("expected_version", expectedVersion)
            .put("patch", patch)
    }

    /**
     * Builds flat-scalar root profile `patch` for `POST /api/direct-entry/worker-profiles/{workerId}/privileged-edit`
     * (including `national_id` when changed). Returns `null` when no root identity field changed.
     */
    fun buildPrivilegedWorkerProfilePatch(
        baseline: WorkerEntryDetail,
        form: DirectEditFormInput
    ): JSONObject? {
        val patch = JSONObject()

        val nextCccd = form.nationalId.trim()
        val baseCccd = baseline.nationalId?.trim().orEmpty()
        if (nextCccd != baseCccd) {
            if (!isValidCccd12(nextCccd)) {
                throw invalid(
                    "WORKER_NATIONAL_ID_INVALID",
                    "Số CCCD định danh bắt buộc gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
                )
            }
            patch.put("national_id", nextCccd)
        }

        val nextName = form.displayName.trim()
        if (nextName != baseline.displayName.trim()) {
            if (nextName.isEmpty() || nextName.length > 256 || isFormulaLikeCell(nextName) || hasControlCharacter(nextName)) {
                throw invalid("WORKER_DISPLAY_NAME_INVALID", "Họ và tên không được để trống (tối đa 256 ký tự).")
            }
            patch.put("display_name", nextName)
        }

        val nextGender = mapFlatGender(form.gender)
        val baseGender = runCatching { mapFlatGender(baseline.gender.orEmpty()) }.getOrNull()
        if (nextGender != baseGender) {
            patch.put("gender", nextGender ?: JSONObject.NULL)
        }

        val nextDob = form.dateOfBirth.trim().takeIf { it.isNotEmpty() }?.let { uiDateToIsoDate(it) }
        val baseDob = toDirectEditDateInputValue(baseline.dateOfBirth).takeIf { it.isNotEmpty() }?.let {
            runCatching { uiDateToIsoDate(it) }.getOrNull()
        }
        if (nextDob != baseDob) {
            patch.put("date_of_birth", nextDob ?: JSONObject.NULL)
        }

        val baselinePhoneMasked = isMaskedPhone(baseline.phone, baseline.phoneMasked) || form.phoneMasked
        val nextPhone = form.phone.trim().ifEmpty { null }
        val basePhone = baseline.phone?.trim()?.ifEmpty { null }
        if (nextPhone != null && nextPhone.contains('*')) {
            if (!baselinePhoneMasked) {
                throw invalid("WORKER_PHONE_INVALID", "Số điện thoại không hợp lệ (không được chứa ký tự che *).")
            }
        } else if (baselinePhoneMasked) {
            if (nextPhone != null) {
                if (nextPhone.length > 64 || hasControlCharacter(nextPhone)) {
                    throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Số điện thoại không hợp lệ.")
                }
                patch.put("phone", nextPhone)
            }
            // Baseline masked & blank input -> OMIT "phone" key completely so real DB phone is preserved
        } else if (nextPhone != basePhone) {
            if (nextPhone != null && (nextPhone.length > 64 || hasControlCharacter(nextPhone))) {
                throw invalid("WORKER_PROFILE_PAYLOAD_INVALID", "Số điện thoại không hợp lệ.")
            }
            patch.put("phone", nextPhone ?: JSONObject.NULL)
        }

        val nextAddress = form.address.trim().ifEmpty { null }
        val baseAddress = baseline.address?.trim()?.ifEmpty { null }
        if (nextAddress != baseAddress) {
            patch.put("address", nextAddress ?: JSONObject.NULL)
        }

        val nextIssuedAt = form.nationalIdIssuedAt.trim().takeIf { it.isNotEmpty() }?.let { uiDateToIsoDate(it) }
        val baseIssuedAt = toDirectEditDateInputValue(baseline.nationalIdIssuedAt).takeIf { it.isNotEmpty() }?.let {
            runCatching { uiDateToIsoDate(it) }.getOrNull()
        }
        if (nextIssuedAt != baseIssuedAt) {
            patch.put("national_id_issued_at", nextIssuedAt ?: JSONObject.NULL)
        }

        val nextIssuedPlace = form.nationalIdIssuedPlace.trim().ifEmpty { null }
        val baseIssuedPlace = baseline.nationalIdIssuedPlace?.trim()?.ifEmpty { null }
        if (nextIssuedPlace != baseIssuedPlace) {
            patch.put("national_id_issued_place", nextIssuedPlace ?: JSONObject.NULL)
        }

        return if (patch.length() > 0) patch else null
    }

    /**
     * Builds flat payload for Step 2 `POST /api/direct-entry/worker-profiles/{workerId}/projects`.
     * Enforces:
     * - flat `employment_status` (`ON` | `UNCONFIRMED` | `OFF`)
     * - `provider_type = "ctv"` + `collaborator_id` when CTV selected (`recruiter_id` stays managing HRP recruiter UUID)
     * - `payment` omits bank fields when not provided (passed as `null` or omitted)
     * - NEVER includes `portrait_stage_id` or `document_stage_ids` (upload docs post-attach)
     */
    fun buildAttachProjectPayload(
        draft: NewWorkerEntryDraft,
        submissionState: String = "SUBMITTED"
    ): JSONObject {
        val projectId = draft.projectId.trim()
        val recruiterId = draft.recruiterId.trim()
        val laborType = draft.laborTypeKey.trim()
        val sourceMode = draft.effectiveSourceMode
            ?: throw invalid("ATTACH_PAYLOAD_INVALID", "Nguồn tuyển dụng phải là HRP trực tiếp, Vendor hoặc CTV.")
        val collaboratorId = draft.collaboratorId.trim()

        if (!SAFE_CATALOG_ID_REGEX.matches(projectId) ||
            !UUID_REGEX.matches(recruiterId) ||
            laborType.isEmpty()
        ) {
            throw invalid("ATTACH_PAYLOAD_INVALID", "Vui lòng chọn đầy đủ Dự án, Người tuyển và Loại hình LĐ hợp lệ.")
        }
        if (sourceMode == WorkerSourceMode.CTV && !isValidSafeCatalogId(collaboratorId)) {
            throw invalid("COLLABORATOR_REQUIRED", "Khi chọn nguồn CTV, vui lòng chọn Cộng tác viên hợp lệ từ danh mục.")
        }
        val flatStatus = when (draft.employmentStatusUi.trim()) {
            "Đang làm", "ON" -> "ON"
            "Đang chờ việc", "UNCONFIRMED" -> "UNCONFIRMED"
            "Đã nghỉ", "OFF" -> "OFF"
            else -> throw invalid("ATTACH_PAYLOAD_INVALID", "Trạng thái làm việc không hợp lệ.")
        }
        val wireProvider = when (sourceMode) {
            WorkerSourceMode.HRP_DIRECT -> "hrp"
            WorkerSourceMode.VENDOR -> "vendor"
            WorkerSourceMode.CTV -> "ctv"
        }
        val cleanSubmissionState = submissionState.trim().uppercase(Locale.ROOT).let {
            if (it in setOf("SUBMITTED", "DRAFT")) it else "SUBMITTED"
        }

        val payload = JSONObject()
            .put("project_id", projectId)
            .put("first_work_date", uiDateToIsoDate(draft.firstWorkDateUi))
            .put("recruiter_id", recruiterId)
            .put("labor_type", laborType)
            .put("provider_type", wireProvider)
            .put("employment_status", flatStatus)
            .put("submission_state", cleanSubmissionState)

        if (sourceMode == WorkerSourceMode.CTV) {
            payload.put("collaborator_id", collaboratorId)
        }
        val assignmentKind = draft.assignmentKind.trim().uppercase(Locale.ROOT).ifEmpty { "STANDARD" }
        if (assignmentKind !in setOf("STANDARD", "TEMPORARY_LOAN")) {
            throw invalid("ASSIGNMENT_KIND_INVALID", "Hình thức điều động không hợp lệ hoặc tính năng điều động tăng cường đang tạm ẩn.")
        }
        if (assignmentKind == "TEMPORARY_LOAN") {
            if (sourceMode != WorkerSourceMode.HRP_DIRECT) {
                throw invalid("LOAN_INTERNAL_HRP_ONLY", "Tăng cường tạm thời chỉ áp dụng cho lao động nội bộ HRP.")
            }
            if (flatStatus != "ON") {
                throw invalid("LOAN_REQUIRES_ACTIVE_STATUS", "Tăng cường tạm thời yêu cầu trạng thái đang làm việc (ON).")
            }
            payload.put("assignment_kind", "TEMPORARY_LOAN")
            val cleanLoanHomeId = draft.loanHomeEntryId?.trim()?.ifEmpty { null }
                ?: if (draft.lookupLoanHomeCandidates.size == 1) {
                    draft.lookupLoanHomeCandidates.first().entryId.trim().ifEmpty { null }
                } else {
                    null
                }
            if (cleanLoanHomeId != null) {
                if (!UUID_REGEX.matches(cleanLoanHomeId)) {
                    throw invalid("LOAN_HOME_ENTRY_INVALID", "Hồ sơ dự án chính cho đợt tăng cường không hợp lệ.")
                }
                payload.put("loan_home_entry_id", cleanLoanHomeId)
            } else if (draft.lookupLoanHomeCandidates.size > 1) {
                throw invalid("LOAN_HOME_ENTRY_AMBIGUOUS", "NLĐ đang làm việc ở nhiều dự án chính — vui lòng chọn đúng dự án chính.")
            } else {
                throw invalid("LOAN_HOME_ENTRY_REQUIRED", "NLĐ chưa có đợt làm việc chính đang hoạt động để tăng cường.")
            }
        }
        val note = draft.note.trim()
        if (note.isNotEmpty()) {
            if (note.length > 4000) {
                throw invalid("ATTACH_PAYLOAD_INVALID", "Ghi chú vượt quá 4000 ký tự.")
            }
            payload.put("general_note", note)
        }
        val paymentObj = buildAccountMetadataPayment(
            accountNumber = draft.bankAccountNumber,
            bankName = draft.bankName,
            accountHolderName = draft.bankAccountHolder
        )
        if (paymentObj is JSONObject) {
            payload.put("payment", paymentObj)
        }
        if (draft.isBorrowedId) {
            val normalizedName = normalizeBorrowedHolderName(draft.borrowedHolderFullName)
            val cleanedCccd = cleanCccdDigits(draft.borrowedHolderCccd)
            if (normalizedName.length !in 1..256 || hasControlCharacter(normalizedName)) {
                throw invalid("BORROWED_HOLDER_NAME_REQUIRED", "Vui lòng nhập họ tên người cho mượn CCCD.")
            }
            if (!isValidCccd12(cleanedCccd)) {
                throw invalid(
                    "BORROWED_HOLDER_CCCD_INVALID",
                    "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu)."
                )
            }
            payload.put("is_borrowed_id", true)
            payload.put("borrowed_holder_full_name", normalizedName)
            payload.put("borrowed_holder_cccd", cleanedCccd)
        }
        return payload
    }

    fun buildWorkerProfileSearchPayload(
        query: String? = null,
        nationalId: String? = null,
        code: String? = null,
        onlyUnattached: Boolean = false,
        pageSize: Int = 25,
        offset: Int = 0
    ): JSONObject {
        val obj = JSONObject()
            .put("page_size", pageSize.coerceIn(1, 50))
            .put("offset", offset.coerceIn(0, 5000))
        if (onlyUnattached) {
            obj.put("only_unattached", true)
        }
        nationalId?.trim()?.takeIf { it.isNotEmpty() }?.let { nid ->
            if (!isValidCccd12(nid)) {
                throw invalid("WORKER_NATIONAL_ID_INVALID", "Số CCCD tìm kiếm phải gồm đúng 12 chữ số hợp lệ.")
            }
            obj.put("national_id", nid)
        }
        code?.trim()?.takeIf { it.isNotEmpty() }?.let { obj.put("code", it) }
        query?.trim()?.takeIf { it.isNotEmpty() }?.let { obj.put("query", it) }
        return obj
    }

    fun buildMarkTransferNotificationReadPayload(
        notificationId: String? = null,
        markAll: Boolean = false
    ): JSONObject {
        if (markAll) {
            return JSONObject().put("mark_all", true)
        }
        val cleanId = notificationId?.trim().orEmpty()
        if (!UUID_REGEX.matches(cleanId)) {
            throw invalid("WORKER_NOTIFICATION_PAYLOAD_INVALID", "Mã thông báo không hợp lệ.")
        }
        return JSONObject().put("notification_id", cleanId)
    }

    /**
     * Strict request payload for `POST /api/direct-entry/entries/{targetEntryId}/temporary-loan/decision`.
     * Backend allowlists ONLY `"decision"` (`"APPROVE" | "REJECT"`) and optional `"note"` (<= 1000 chars).
     * NEVER include `"idempotency_key"` in the JSON body (send in HTTP header ONLY).
     */
    fun buildTemporaryLoanDecisionPayload(
        decision: String,
        note: String? = null
    ): JSONObject {
        val normalizedDecision = decision.trim().uppercase(Locale.ROOT)
        if (normalizedDecision !in setOf("APPROVE", "REJECT")) {
            throw invalid("LOAN_DECISION_INVALID", "Quyết định duyệt tăng cường không hợp lệ.")
        }
        val trimmedNote = note?.trim()?.ifEmpty { null }
        if (trimmedNote != null && (trimmedNote.length > 1000 || hasControlCharacter(trimmedNote))) {
            throw invalid("LOAN_NOTE_INVALID", "Ghi chú duyệt tăng cường không hợp lệ (tối đa 1000 ký tự).")
        }
        return JSONObject().apply {
            put("decision", normalizedDecision)
            if (trimmedNote != null) {
                put("note", trimmedNote)
            }
        }
    }

    fun parseTemporaryLoanDecisionResponse(json: JSONObject): TemporaryLoanDecisionResult {
        val targetEntryId = json.optString("target_entry_id", "").trim()
        val decision = json.optString("decision", "").trim().uppercase(Locale.ROOT)
        if (targetEntryId.isEmpty() || decision !in setOf("APPROVE", "REJECT")) {
            throw contractInvalid("LOAN_DECISION_RESPONSE_INVALID")
        }
        return TemporaryLoanDecisionResult(
            decision = decision,
            changed = json.optBoolean("changed", true),
            replayed = json.optBoolean("replayed", false),
            alreadyConfirmed = json.optBoolean("already_confirmed", false),
            alreadyRejected = json.optBoolean("already_rejected", false),
            targetEntryId = targetEntryId,
            homeEntryId = json.optNullableString("home_entry_id"),
            homeProjectName = json.optNullableString("home_project_name"),
            targetProjectName = json.optNullableString("target_project_name"),
            intakeConfirmationStatus = json.optNullableString("intake_confirmation_status"),
            countsForRecruitmentKpi = json.optBoolean("counts_for_recruitment_kpi", false),
            duplicateKpiSuppressed = json.optBoolean("duplicate_kpi_suppressed", false),
            notificationsResolvedCount = json.optInt("notifications_resolved_count", 0).coerceAtLeast(0)
        )
    }

    private fun parseWorkerEpisodeSummary(obj: JSONObject): WorkerEpisodeSummary? {
        val entryId = obj.optString("entry_id", "").trim()
        if (!UUID_REGEX.matches(entryId)) return null
        return WorkerEpisodeSummary(
            entryId = entryId,
            employeeCode = obj.optString("employee_code", "").trim(),
            projectId = obj.optString("project_id", "").trim(),
            projectName = obj.optNullableString("project_name") ?: obj.optNullableString("project_display"),
            firstWorkDate = obj.optString("first_work_date", "").trim(),
            submissionId = obj.optNullableString("submission_id"),
            submissionState = obj.optNullableString("submission_state"),
            employmentStatus = obj.optString("employment_status", "").trim(),
            laborType = obj.optNullableString("labor_type"),
            providerType = obj.optNullableString("provider_type"),
            recruiterId = obj.optNullableString("recruiter_id"),
            teamId = obj.optNullableString("team_id"),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            createdAt = obj.optNullableString("created_at"),
            assignmentKind = obj.optNullableString("assignment_kind")?.uppercase(Locale.ROOT) ?: "STANDARD",
            loanHomeEntryId = obj.optNullableString("loan_home_entry_id"),
            isBorrowedId = obj.optBoolean("is_borrowed_id", false),
            borrowedHolderFullName = obj.optNullableString("borrowed_holder_full_name"),
            borrowedHolderCccdMasked = obj.optNullableString("borrowed_holder_cccd_masked")
        )
    }

    private fun parseWorkerProfileSummaryObject(
        obj: JSONObject,
        topNationalId: String? = null,
        topNationalIdMasked: String? = null
    ): WorkerProfileSummary {
        val workerId = obj.optString("worker_id", "").trim()
        val workerCode = obj.optString("worker_code", "").trim()
        if (!UUID_REGEX.matches(workerId) || workerCode.isEmpty()) {
            throw contractInvalid("WORKER_PROFILE_RESPONSE_INVALID")
        }
        val actionsObj = obj.optJSONObject("allowed_actions")
        val actions = WorkerProfileAllowedActions(
            canIntakeEdit = actionsObj?.optBoolean("can_intake_edit", false) ?: false,
            canPrivilegedEdit = actionsObj?.optBoolean("can_privileged_edit", false) ?: false,
            canPrivilegedEditCccd = actionsObj?.optBoolean("can_privileged_edit_cccd", false) ?: false,
            canAttachProject = actionsObj?.optBoolean("can_attach_project", false) ?: false
        )
        val activeArr = obj.optJSONArray("active_episodes") ?: JSONArray()
        val activeEpisodes = buildList {
            for (i in 0 until activeArr.length()) {
                activeArr.optJSONObject(i)?.let { parseWorkerEpisodeSummary(it)?.let { ep -> add(ep) } }
            }
        }
        val episodesArr = obj.optJSONArray("episodes") ?: JSONArray()
        val episodes = buildList {
            for (i in 0 until episodesArr.length()) {
                episodesArr.optJSONObject(i)?.let { parseWorkerEpisodeSummary(it)?.let { ep -> add(ep) } }
            }
        }
        val revisionsArr = obj.optJSONArray("revisions") ?: JSONArray()
        val revisions = buildList {
            for (i in 0 until revisionsArr.length()) {
                val r = revisionsArr.optJSONObject(i) ?: continue
                val changedArr = r.optJSONArray("changed_fields") ?: JSONArray()
                val changed = buildList {
                    for (j in 0 until changedArr.length()) {
                        val f = changedArr.optString(j, "").trim()
                        if (f.isNotEmpty()) add(f)
                    }
                }
                add(
                    WorkerProfileRevisionItem(
                        revisionId = r.optString("revision_id", "").ifBlank { "rev_$i" },
                        version = r.optInt("version", r.optInt("profile_version", 1)).coerceAtLeast(1),
                        source = r.optString("source", r.optString("change_source", "")).trim(),
                        changedFields = changed,
                        reasonNote = r.optNullableString("reason_note") ?: r.optNullableString("reason"),
                        actorDisplayName = r.optNullableString("actor_display_name") ?: r.optNullableString("changed_by_name"),
                        createdAt = r.optString("created_at", "").trim()
                    )
                )
            }
        }
        val loanCandidatesArr = obj.optJSONArray("loan_home_candidates") ?: JSONArray()
        val loanHomeCandidates = buildList {
            for (i in 0 until loanCandidatesArr.length()) {
                val c = loanCandidatesArr.optJSONObject(i) ?: continue
                val cEntryId = c.optString("entry_id", "").trim()
                val cProjectId = c.optString("project_id", "").trim()
                if (!UUID_REGEX.matches(cEntryId) || cProjectId.isEmpty()) continue
                add(
                    WorkerLoanHomeCandidate(
                        entryId = cEntryId,
                        projectId = cProjectId,
                        projectName = c.optNullableString("project_name"),
                        firstWorkDate = c.optString("first_work_date", "").trim()
                    )
                )
            }
        }
        val rawProfilePhone = obj.optNullableString("phone")
        val profilePhoneMasked = isMaskedPhone(rawProfilePhone, obj.optBoolean("phone_masked", false))
        return WorkerProfileSummary(
            workerId = workerId,
            workerCode = workerCode,
            identityStatus = obj.optString("identity_status", "ACTIVE").trim(),
            displayName = obj.optString("display_name", "").trim(),
            dateOfBirth = obj.optNullableString("date_of_birth"),
            gender = obj.optNullableString("gender"),
            phone = rawProfilePhone,
            phoneMasked = profilePhoneMasked,
            address = obj.optNullableString("address"),
            nationalId = obj.optNullableString("national_id") ?: topNationalId,
            nationalIdMasked = obj.optNullableString("national_id_masked") ?: topNationalIdMasked,
            nationalIdIssuedAt = obj.optNullableString("national_id_issued_at"),
            nationalIdIssuedPlace = obj.optNullableString("national_id_issued_place"),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            cccdLocked = obj.optBoolean("cccd_locked", false),
            allowedActions = actions,
            episodeCount = obj.optInt("episode_count", episodes.size.coerceAtLeast(activeEpisodes.size)),
            activeEpisodes = activeEpisodes,
            episodes = episodes,
            revisions = revisions,
            loanHomeCandidates = loanHomeCandidates,
            piiRedacted = obj.optBoolean("pii_redacted", false),
            createdByDisplayName = obj.optNullableString("created_by_display_name"),
            createdAt = obj.optNullableString("created_at")
        )
    }

    fun parseWorkerProfileLookupResponse(json: JSONObject): WorkerProfileLookupResult {
        val status = json.optString("status", "").trim().uppercase(Locale.ROOT)
        if (status !in setOf("EXISTING_PROFILE", "NOT_FOUND", "NEEDS_RECONCILIATION")) {
            throw contractInvalid("WORKER_LOOKUP_STATUS_INVALID")
        }
        val topNationalId = json.optNullableString("national_id")
        val topMasked = json.optNullableString("national_id_masked")
        val profileObj = json.optJSONObject("profile")
        val profile = profileObj?.let {
            parseWorkerProfileSummaryObject(it, topNationalId = topNationalId, topNationalIdMasked = topMasked)
        }
        if (status == "EXISTING_PROFILE" && profile == null) {
            throw contractInvalid("WORKER_LOOKUP_PROFILE_MISSING")
        }
        val reconObj = json.optJSONObject("reconciliation")
        val reconciliation = reconObj?.let {
            WorkerReconciliationInfo(
                reason = it.optString("reason", "HOLD_OPEN").trim(),
                holdId = it.optNullableString("hold_id"),
                holdReason = it.optNullableString("hold_reason"),
                unmappedEntryCount = it.optInt("unmapped_entry_count", 0)
            )
        }
        return WorkerProfileLookupResult(
            status = status,
            cccdRef = json.optNullableString("cccd_ref"),
            nationalId = topNationalId,
            nationalIdMasked = topMasked,
            profile = profile,
            reconciliation = reconciliation
        )
    }

    fun parseWorkerProfileCreateResponse(json: JSONObject): WorkerProfileCreateResult {
        val outcome = json.optString("outcome", "").trim().uppercase(Locale.ROOT)
        if (outcome !in setOf("CREATED", "EXISTING_PROFILE")) {
            throw contractInvalid("WORKER_CREATE_OUTCOME_INVALID")
        }
        val profileObj = json.optJSONObject("profile")
            ?: throw contractInvalid("WORKER_CREATE_PROFILE_MISSING")
        return WorkerProfileCreateResult(
            outcome = outcome,
            created = json.optBoolean("created", outcome == "CREATED"),
            replayed = json.optBoolean("replayed", false),
            profile = parseWorkerProfileSummaryObject(profileObj)
        )
    }

    fun parseWorkerProfilePatchResponse(json: JSONObject): WorkerProfilePatchResult {
        val profileObj = json.optJSONObject("profile")
            ?: throw contractInvalid("WORKER_PATCH_PROFILE_MISSING")
        val profile = parseWorkerProfileSummaryObject(profileObj)
        val changedArr = json.optJSONArray("changed_fields") ?: JSONArray()
        val changed = buildList {
            for (i in 0 until changedArr.length()) {
                val f = changedArr.optString(i, "").trim()
                if (f.isNotEmpty()) add(f)
            }
        }
        return WorkerProfilePatchResult(
            workerId = json.optNullableString("worker_id") ?: profile.workerId,
            version = json.optInt("version", profile.version).coerceAtLeast(1),
            changedFields = changed,
            replayed = json.optBoolean("replayed", false),
            profile = profile
        )
    }

    fun parseWorkerProfileDetailResponse(json: JSONObject): WorkerProfileSummary {
        val profileObj = json.optJSONObject("profile")
            ?: throw contractInvalid("WORKER_PROFILE_DETAIL_MISSING")
        val parsed = parseWorkerProfileSummaryObject(profileObj)
        return parsed.copy(
            createdByDisplayName = parsed.createdByDisplayName ?: json.optNullableString("created_by_display_name"),
            createdAt = parsed.createdAt ?: json.optNullableString("created_at")
        )
    }

    fun parseWorkerProfilePrivilegedEditResponse(json: JSONObject): WorkerProfilePrivilegedEditResult {
        val profileObj = json.optJSONObject("profile")
            ?: throw contractInvalid("WORKER_PRIVILEGED_EDIT_PROFILE_MISSING")
        val profile = parseWorkerProfileSummaryObject(profileObj)
        val changedArr = json.optJSONArray("changed_fields") ?: JSONArray()
        val changed = buildList {
            for (i in 0 until changedArr.length()) {
                val f = changedArr.optString(i, "").trim()
                if (f.isNotEmpty()) add(f)
            }
        }
        return WorkerProfilePrivilegedEditResult(
            workerId = json.optNullableString("worker_id") ?: profile.workerId,
            version = json.optInt("version", profile.version).coerceAtLeast(1),
            changedFields = changed,
            syncedEntryCount = json.optInt("synced_entry_count", 0).coerceAtLeast(0),
            replayed = json.optBoolean("replayed", false),
            profile = profile
        )
    }

    fun parseAttachProjectResponse(json: JSONObject): WorkerAttachProjectResult {
        val outcome = json.optString("outcome", "CREATED").trim().uppercase(Locale.ROOT)
        if (outcome !in setOf("CREATED", "EXISTING_EPISODE")) {
            throw contractInvalid("ATTACH_OUTCOME_INVALID")
        }
        val workerId = json.optString("worker_id", "").trim()
        val entryId = json.optNullableString("entry_id")
        val visible = json.optBoolean("visible", true)
        if (!UUID_REGEX.matches(workerId)) {
            throw contractInvalid("ATTACH_IDS_INVALID")
        }
        if (entryId != null && !UUID_REGEX.matches(entryId)) {
            throw contractInvalid("ATTACH_IDS_INVALID")
        }
        if (entryId == null && (outcome != "EXISTING_EPISODE" || visible)) {
            throw contractInvalid("ATTACH_IDS_INVALID")
        }
        val conflictObj = json.optJSONObject("conflicting_episode")
        val conflict = conflictObj?.let {
            val cEntryId = it.optNullableString("entry_id")
            if (cEntryId != null) {
                WorkerConflictingEpisode(
                    entryId = cEntryId,
                    projectId = it.optString("project_id", "").trim(),
                    projectName = it.optNullableString("project_name")
                )
            } else null
        }
        return WorkerAttachProjectResult(
            outcome = outcome,
            created = json.optBoolean("created", outcome == "CREATED"),
            replayed = json.optBoolean("replayed", false),
            workerId = workerId,
            workerCode = json.optNullableString("worker_code").orEmpty(),
            entryId = entryId,
            employeeCode = json.optNullableString("employee_code"),
            submissionId = json.optNullableString("submission_id"),
            submissionState = json.optNullableString("submission_state"),
            projectId = json.optString("project_id", "").trim(),
            firstWorkDate = json.optString("first_work_date", "").trim(),
            visible = visible,
            intakeConfirmationStatus = json.optNullableString("intake_confirmation_status"),
            intakeConfirmedAt = json.optNullableString("intake_confirmed_at"),
            transferSourceEntryId = json.optNullableString("transfer_source_entry_id"),
            conflictingEpisode = conflict,
            reconciliationHoldId = json.optNullableString("reconciliation_hold_id"),
            assignmentKind = json.optNullableString("assignment_kind")?.uppercase(Locale.ROOT) ?: "STANDARD",
            loanHomeEntryId = json.optNullableString("loan_home_entry_id"),
            countsForRecruitmentKpi = if (json.has("counts_for_recruitment_kpi") && !json.isNull("counts_for_recruitment_kpi")) {
                json.optBoolean("counts_for_recruitment_kpi", true)
            } else {
                true
            },
            isBorrowedId = json.optBoolean("is_borrowed_id", false),
            borrowedHolderFullName = json.optNullableString("borrowed_holder_full_name"),
            borrowedHolderCccdMasked = json.optNullableString("borrowed_holder_cccd_masked")
        )
    }

    fun parseWorkerProfileSearchResponse(json: JSONObject): WorkerProfileSearchPage {
        val itemsArr = json.optJSONArray("items") ?: throw contractInvalid("WORKER_SEARCH_ITEMS_MISSING")
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(i) ?: continue
                val wid = it.optString("worker_id", "").trim()
                if (!UUID_REGEX.matches(wid)) continue
                val rawSearchPhone = it.optNullableString("phone")
                add(
                    WorkerProfileSearchItem(
                        workerId = wid,
                        workerCode = it.optString("worker_code", "").trim(),
                        displayName = it.optString("display_name", "").trim(),
                        nationalId = it.optNullableString("national_id"),
                        nationalIdMasked = it.optNullableString("national_id_masked"),
                        phone = rawSearchPhone,
                        phoneMasked = isMaskedPhone(rawSearchPhone, it.optBoolean("phone_masked", false)),
                        address = it.optNullableString("address"),
                        version = it.optInt("version", 1).coerceAtLeast(1),
                        cccdLocked = it.optBoolean("cccd_locked", false),
                        episodeCount = it.optInt("episode_count", 0),
                        activeEpisodeCount = if (it.has("active_episode_count") && !it.isNull("active_episode_count")) {
                            it.optInt("active_episode_count", 0)
                        } else null,
                        offEpisodeCount = if (it.has("off_episode_count") && !it.isNull("off_episode_count")) {
                            it.optInt("off_episode_count", 0)
                        } else null,
                        matchedVia = it.optString("matched_via", "LIST").trim(),
                        matchedEntryId = it.optNullableString("matched_entry_id")
                    )
                )
            }
        }
        return WorkerProfileSearchPage(
            items = items,
            total = json.optInt("total", items.size),
            pageSize = json.optInt("page_size", 25),
            offset = json.optInt("offset", 0)
        )
    }

    fun parseTransferNotificationsResponse(json: JSONObject): WorkerTransferNotificationsPage {
        val itemsArr = json.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(i) ?: continue
                val notifId = it.optString("notification_id", "").trim()
                val sourceEntryId = it.optString("source_entry_id", "").trim()
                if (!UUID_REGEX.matches(notifId) || !UUID_REGEX.matches(sourceEntryId)) continue
                add(
                    WorkerTransferNotificationItem(
                        notificationId = notifId,
                        eventKey = it.optString("event_key", "").trim(),
                        workerId = it.optString("worker_id", "").trim(),
                        workerDisplayName = it.optString("worker_display_name", "").trim(),
                        sourceEntryId = sourceEntryId,
                        sourceProjectId = it.optNullableString("source_project_id"),
                        sourceProjectName = it.optNullableString("source_project_name"),
                        targetEntryId = it.optNullableString("target_entry_id"),
                        targetProjectId = it.optNullableString("target_project_id"),
                        targetProjectName = it.optNullableString("target_project_name"),
                        targetFirstWorkDate = it.optNullableString("target_first_work_date"),
                        notificationKind = it.optNullableString("notification_kind")?.uppercase(Locale.ROOT)
                            ?: "PERMANENT_TRANSFER",
                        actionSummary = it.optString("action_summary", "").trim(),
                        deepLinkPath = it.optNullableString("deep_link_path"),
                        channelState = it.optNullableString("channel_state"),
                        readAt = it.optNullableString("read_at"),
                        resolvedAt = it.optNullableString("resolved_at"),
                        resolutionReason = it.optNullableString("resolution_reason"),
                        createdAt = it.optString("created_at", "").trim()
                    )
                )
            }
        }
        return WorkerTransferNotificationsPage(
            unreadCount = json.optInt("unread_count", items.count { it.readAt == null }).coerceAtLeast(0),
            items = items
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().ifEmpty { null }
    }

    private fun JSONObject.extractOptionalFieldValue(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return when (val raw = opt(key)) {
            is JSONObject -> {
                if (raw.optString("state") == "provided") {
                    raw.optNullableString("value")
                } else {
                    null
                }
            }
            is String -> raw.trim().ifEmpty { null }
            else -> null
        }
    }

    private fun JSONObject.extractOptionalFieldState(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return when (val raw = opt(key)) {
            is JSONObject -> raw.optNullableString("state")
            is String -> if (raw.trim().isNotEmpty()) "provided" else "omitted"
            else -> null
        }
    }

    private fun invalid(code: String, message: String, cause: Throwable? = null): BackendApiException {
        return BackendApiException(
            kind = BackendFailureKind.INVALID_REQUEST,
            statusCode = 400,
            backendCode = code,
            message = message,
            cause = cause
        )
    }

    private fun contractInvalid(code: String): BackendApiException {
        return BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = code,
            message = "Dữ liệu máy chủ trả về không đúng hợp đồng ($code)."
        )
    }
}

object DocumentImageCompressor {
    const val MAX_RAW_PICKER_BYTES = 20L * 1024L * 1024L
    private val PNG_MAGIC = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )
    private val PNG_IEND_TRAILER = byteArrayOf(
        0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
    )

    fun isValidBackendJpeg(bytes: ByteArray): Boolean {
        if (bytes.size < 4 || bytes.size > DirectEntryContract.MAX_STAGE_BYTES) return false
        if ((bytes[0].toInt() and 0xFF) != 0xFF ||
            (bytes[1].toInt() and 0xFF) != 0xD8 ||
            (bytes[2].toInt() and 0xFF) != 0xFF
        ) {
            return false
        }
        var last = bytes.size - 1
        while (last > 0 && bytes[last].toInt() == 0) {
            last--
        }
        if (last < 3 ||
            (bytes[last - 1].toInt() and 0xFF) != 0xFF ||
            (bytes[last].toInt() and 0xFF) != 0xD9
        ) {
            return false
        }
        return !AttendanceContract.containsForbiddenBackendMarkup(bytes)
    }

    fun isValidBackendPng(bytes: ByteArray): Boolean {
        if (bytes.size < 16 || bytes.size > DirectEntryContract.MAX_STAGE_BYTES) return false
        for (i in PNG_MAGIC.indices) {
            if (bytes[i] != PNG_MAGIC[i]) return false
        }
        val offset = bytes.size - PNG_IEND_TRAILER.size
        for (i in PNG_IEND_TRAILER.indices) {
            if (bytes[offset + i] != PNG_IEND_TRAILER[i]) return false
        }
        return !AttendanceContract.containsForbiddenBackendMarkup(bytes)
    }

    fun detectValidBackendImageMime(bytes: ByteArray): String? = when {
        isValidBackendJpeg(bytes) -> "image/jpeg"
        isValidBackendPng(bytes) -> "image/png"
        else -> null
    }

    private fun decodeBitmap(rawBytes: ByteArray, maxDimensionPx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val viaImageDecoder = runCatching {
                val source = ImageDecoder.createSource(ByteBuffer.wrap(rawBytes))
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxSide = maxOf(w, h)
                    if (maxDimensionPx > 0 && maxSide > maxDimensionPx) {
                        val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (viaImageDecoder != null && viaImageDecoder.width > 0 && viaImageDecoder.height > 0) {
                return viaImageDecoder
            }
            viaImageDecoder?.recycle()
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts) }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            return null
        }

        var sampleSize = 1
        if (maxDimensionPx > 0) {
            while (
                boundsOpts.outWidth / (sampleSize * 2) >= maxDimensionPx &&
                boundsOpts.outHeight / (sampleSize * 2) >= maxDimensionPx
            ) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching {
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        }.getOrNull() ?: return null
        if (decoded.width <= 0 || decoded.height <= 0) {
            decoded.recycle()
            return null
        }
        return applyExifOrientation(decoded, rawBytes)
    }

    private fun transcodeToBackendJpeg(
        bitmap: Bitmap,
        maxDimensionPx: Int,
        initialJpegQuality: Int
    ): ByteArray? {
        var working = bitmap
        try {
            val maxSide = maxOf(working.width, working.height)
            if (maxSide > maxDimensionPx && maxDimensionPx > 0) {
                val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
                val targetW = (working.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (working.height * ratio).toInt().coerceAtLeast(1)
                val created = Bitmap.createScaledBitmap(working, targetW, targetH, true)
                if (created !== working) {
                    working.recycle()
                }
                working = created
            }

            val qualities = listOf(initialJpegQuality.coerceIn(50, 95), 76, 66, 56, 48).distinct()
            repeat(3) { attempt ->
                for (q in qualities) {
                    val baos = ByteArrayOutputStream()
                    if (!working.compress(Bitmap.CompressFormat.JPEG, q, baos)) continue
                    val candidate = baos.toByteArray()
                    if (isValidBackendJpeg(candidate)) {
                        return candidate
                    }
                }
                if (attempt < 2 && maxOf(working.width, working.height) > 320) {
                    val nextW = (working.width * 0.7f).toInt().coerceAtLeast(1)
                    val nextH = (working.height * 0.7f).toInt().coerceAtLeast(1)
                    val down = Bitmap.createScaledBitmap(working, nextW, nextH, true)
                    if (down !== working) {
                        working.recycle()
                    }
                    working = down
                }
            }
            return null
        } finally {
            if (!working.isRecycled) {
                working.recycle()
            }
        }
    }

    fun compressIfImage(
        rawBytes: ByteArray,
        mimeType: String,
        fileName: String,
        maxDimensionPx: Int = 1600,
        jpegQuality: Int = 82,
        bitmapDecoder: (ByteArray, Int) -> Bitmap? = ::decodeBitmap
    ): Triple<ByteArray, String, String> {
        if (rawBytes.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Kích thước tệp phải lớn hơn 0 và không vượt quá 10 MB."
            )
        }
        if (mimeType == "application/pdf") {
            if (rawBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 413,
                    backendCode = "DOCUMENT_SIZE_INVALID",
                    message = "Kích thước tệp PDF không được vượt quá 10 MB."
                )
            }
            return Triple(rawBytes, mimeType, fileName)
        }

        val validRawMime = detectValidBackendImageMime(rawBytes)
        val decoded = bitmapDecoder(rawBytes, maxDimensionPx)
        val baseName = fileName.substringBeforeLast('.', fileName).ifBlank { "photo" }

        if (decoded == null) {
            if (validRawMime != null) {
                return Triple(rawBytes, validRawMime, fileName)
            }
            if (rawBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 413,
                    backendCode = "DOCUMENT_SIZE_INVALID",
                    message = "Kích thước tệp ảnh không được vượt quá 10 MB."
                )
            }
            throw BackendApiException(
                kind = BackendFailureKind.VALIDATION,
                statusCode = 422,
                backendCode = "DOCUMENT_CONTENT_INVALID",
                message = "Tệp ảnh không đúng định dạng JPEG/PNG hợp lệ hoặc không thể chuyển đổi. Vui lòng chọn ảnh JPEG hoặc PNG khác."
            )
        }

        val compressed = transcodeToBackendJpeg(decoded, maxDimensionPx, jpegQuality)
        if (validRawMime != null) {
            if (compressed != null && compressed.size < rawBytes.size) {
                return Triple(compressed, "image/jpeg", "$baseName.jpg")
            }
            return Triple(rawBytes, validRawMime, fileName)
        }

        // Raw bytes are NOT backend-valid JPEG/PNG (e.g. WebP, HEIC, OEM trailer, or > 10 MB) -> MUST use transcoded JPEG
        if (compressed != null) {
            return Triple(compressed, "image/jpeg", "$baseName.jpg")
        }

        if (rawBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Kích thước tệp ảnh sau khi tối ưu vẫn vượt quá 10 MB."
            )
        }

        throw BackendApiException(
            kind = BackendFailureKind.VALIDATION,
            statusCode = 422,
            backendCode = "DOCUMENT_CONTENT_INVALID",
            message = "Không thể chuyển đổi tệp ảnh sang định dạng JPEG hợp lệ. Vui lòng chọn ảnh JPEG hoặc PNG khác."
        )
    }

    data class CompressedJpegPage(
        val jpegBytes: ByteArray,
        val widthPx: Int,
        val heightPx: Int
    )

    internal fun applyExifOrientation(bitmap: Bitmap, rawBytes: ByteArray): Bitmap {
        return runCatching {
            val exif = ExifInterface(ByteArrayInputStream(rawBytes))
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) {
                bitmap.recycle()
            }
            rotated
        }.getOrDefault(bitmap)
    }

    fun compressImageToJpegPage(
        rawBytes: ByteArray,
        maxDimensionPx: Int = 1600,
        jpegQuality: Int = 80
    ): CompressedJpegPage {
        if (rawBytes.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Kích thước tệp ảnh phải lớn hơn 0."
            )
        }
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = "Tệp đã chọn không phải là hình ảnh hợp lệ."
            )
        }

        var sampleSize = 1
        while (
            boundsOpts.outWidth / (sampleSize * 2) >= maxDimensionPx &&
            boundsOpts.outHeight / (sampleSize * 2) >= maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = "Không thể giải mã hình ảnh đã chọn."
            )

        val oriented = applyExifOrientation(decoded, rawBytes)
        val maxSide = maxOf(oriented.width, oriented.height)
        val scaled = if (maxSide > maxDimensionPx && maxDimensionPx > 0) {
            val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
            val targetW = (oriented.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (oriented.height * ratio).toInt().coerceAtLeast(1)
            val created = Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
            if (created !== oriented) {
                oriented.recycle()
            }
            created
        } else {
            oriented
        }

        val finalW = scaled.width.coerceAtLeast(1)
        val finalH = scaled.height.coerceAtLeast(1)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(45, 92), baos)
        scaled.recycle()
        val compressed = baos.toByteArray()
        return CompressedJpegPage(
            jpegBytes = compressed,
            widthPx = finalW,
            heightPx = finalH
        )
    }

    fun extractJpegDimensions(jpegBytes: ByteArray): Pair<Int, Int> {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, boundsOpts)
        if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            return boundsOpts.outWidth to boundsOpts.outHeight
        }
        return 595 to 842
    }

    fun buildPdfFromJpegPages(pages: List<CompressedJpegPage>): ByteArray {
        if (pages.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "NO_FILES_SELECTED",
                message = "Chưa có trang ảnh nào để tạo PDF."
            )
        }
        val out = ByteArrayOutputStream()
        fun writeAscii(text: String) {
            out.write(text.toByteArray(Charsets.US_ASCII))
        }

        // PDF 1.4 header + binary marker
        writeAscii("%PDF-1.4\n")
        out.write(byteArrayOf(0x25.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), 0x0A.toByte()))

        val totalObjs = 3 + pages.size * 3
        val offsets = IntArray(totalObjs)

        // Object 1: Catalog
        offsets[1] = out.size()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Object 2: Pages
        val kidsRefs = pages.indices.joinToString(" ") { idx -> "${3 + idx * 3} 0 R" }
        offsets[2] = out.size()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [ $kidsRefs ] /Count ${pages.size} >>\nendobj\n")

        for (i in pages.indices) {
            val page = pages[i]
            val pageObjNum = 3 + i * 3
            val contentObjNum = 4 + i * 3
            val imgObjNum = 5 + i * 3

            val wPx = page.widthPx.coerceAtLeast(1)
            val hPx = page.heightPx.coerceAtLeast(1)
            val pageW: Int
            val pageH: Int
            if (hPx >= wPx) {
                pageW = 595
                pageH = ((595.0 * hPx) / wPx.toDouble()).toInt().coerceIn(200, 1684)
            } else {
                pageW = 842
                pageH = ((842.0 * hPx) / wPx.toDouble()).toInt().coerceIn(200, 1684)
            }

            // Page object
            offsets[pageObjNum] = out.size()
            writeAscii(
                "$pageObjNum 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [ 0 0 $pageW $pageH ] " +
                    "/Resources << /XObject << /Im0 $imgObjNum 0 R >> >> " +
                    "/Contents $contentObjNum 0 R >>\n" +
                    "endobj\n"
            )

            // Content stream object
            val contentBytes = "q\n$pageW 0 0 $pageH 0 0 cm\n/Im0 Do\nQ\n".toByteArray(Charsets.US_ASCII)
            offsets[contentObjNum] = out.size()
            writeAscii("$contentObjNum 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n")
            out.write(contentBytes)
            writeAscii("endstream\nendobj\n")

            // Image XObject (DCTDecode)
            offsets[imgObjNum] = out.size()
            writeAscii(
                "$imgObjNum 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image /Width $wPx /Height $hPx " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode " +
                    "/Length ${page.jpegBytes.size} >>\n" +
                    "stream\n"
            )
            out.write(page.jpegBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        val xrefOffset = out.size()
        writeAscii("xref\n0 $totalObjs\n")
        writeAscii("0000000000 65535 f \r\n")
        for (objId in 1 until totalObjs) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \r\n", offsets[objId]))
        }
        writeAscii(
            "trailer\n" +
                "<< /Size $totalObjs /Root 1 0 R >>\n" +
                "startxref\n" +
                "$xrefOffset\n" +
                "%%EOF\n"
        )
        return out.toByteArray()
    }

    fun mergeRawImagesToPdfBytes(
        rawImages: List<ByteArray>,
        maxDimensionPx: Int = 1600,
        jpegQuality: Int = 80
    ): ByteArray {
        if (rawImages.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "NO_FILES_SELECTED",
                message = "Chưa chọn ảnh nào để gộp PDF."
            )
        }
        val firstPassPages = rawImages.map { raw ->
            compressImageToJpegPage(raw, maxDimensionPx = maxDimensionPx, jpegQuality = jpegQuality)
        }
        var pdfBytes = buildPdfFromJpegPages(firstPassPages)
        if (pdfBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            val secondPassPages = rawImages.map { raw ->
                compressImageToJpegPage(raw, maxDimensionPx = 1200, jpegQuality = 65)
            }
            pdfBytes = buildPdfFromJpegPages(secondPassPages)
        }
        if (pdfBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Tổng dung lượng tệp PDF sau khi gộp vượt quá giới hạn 10 MB. Vui lòng giảm số lượng ảnh."
            )
        }
        return pdfBytes
    }
}

class DirectEntryService(
    private val context: Context,
    private val httpClient: BackendHttpClient,
    private val dao: MiniBiDao,
    val idempotencyStore: IntentIdempotencyStore = IntentIdempotencyStore()
) {

    suspend fun fetchDirectEntrySession(): JSONObject = withContext(Dispatchers.IO) {
        httpClient.getJson(
            pathWithQuery = "/api/direct-entry/session",
            requireOkTrue = true,
            clearSessionOn401 = false
        )
    }

    suspend fun fetchCatalog(
        effectiveDateIso: String = DirectEntryContract.todayIsoInHcm()
    ): DirectEntryCatalog = withContext(Dispatchers.IO) {
        val json = httpClient.getJson(
            pathWithQuery = "/api/direct-entry/catalog?effective_date=$effectiveDateIso",
            requireOkTrue = true
        )
        DirectEntryContract.parseCatalogResponse(json)
    }

    suspend fun uploadStageBytes(
        documentType: String,
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): StagedDocumentRef = withContext(Dispatchers.IO) {
        if (documentType !in DirectEntryContract.ALLOWED_STAGE_DOCUMENT_TYPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "DOCUMENT_TYPE_INVALID",
                message = "Loại tài liệu tải lên không hợp lệ: $documentType"
            )
        }
        val allowedMimes = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
            setOf("image/jpeg", "image/png")
        } else {
            setOf("image/jpeg", "image/png", "application/pdf")
        }
        if (mimeType !in allowedMimes) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
                    "${DirectEntryContract.documentTypeUiLabel(documentType)} chỉ chấp nhận JPEG hoặc PNG."
                } else {
                    "Tài liệu chỉ chấp nhận JPEG, PNG hoặc PDF."
                }
            )
        }
        if (fileBytes.isEmpty() || fileBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Kích thước tệp phải lớn hơn 0 và không vượt quá 10 MB."
            )
        }

        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                fileName.ifBlank { "document.bin" },
                fileBytes.toRequestBody(mimeType.toMediaType())
            )
            .addFormDataPart("document_type", documentType)
            .build()

        val json = httpClient.postMultipartJson(
            path = "/api/direct-entry/worker-portrait-stages",
            multipartBody = multipartBody,
            idempotencyKey = idempotencyKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseStageUploadResponse(json, fileName)
    }

    suspend fun uploadStageUri(
        documentType: String,
        uri: Uri
    ): StagedDocumentRef = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        var displayName = "attachment"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx).ifBlank { "attachment" }
                }
            }
        }
        val normalizedMime = when {
            rawMime == "image/jpg" -> "image/jpeg"
            rawMime in setOf("image/jpeg", "image/png", "application/pdf") -> rawMime
            displayName.lowercase(Locale.ROOT).endsWith(".png") -> "image/png"
            displayName.lowercase(Locale.ROOT).endsWith(".pdf") -> "application/pdf"
            else -> "image/jpeg"
        }

        val maxAllowedReadBytes = if (normalizedMime == "application/pdf") {
            DirectEntryContract.MAX_STAGE_BYTES
        } else {
            DocumentImageCompressor.MAX_RAW_PICKER_BYTES
        }

        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                total += read
                if (total > maxAllowedReadBytes) {
                    throw BackendApiException(
                        kind = BackendFailureKind.INVALID_REQUEST,
                        statusCode = 413,
                        backendCode = "DOCUMENT_TOO_LARGE",
                        message = "Tệp đính kèm vượt quá giới hạn dung lượng cho phép."
                    )
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: throw BackendApiException(
            kind = BackendFailureKind.INVALID_REQUEST,
            statusCode = 400,
            backendCode = "FILE_READ_FAILED",
            message = "Không thể đọc tệp đã chọn từ thiết bị."
        )

        val (compressedBytes, outMime, outName) = DocumentImageCompressor.compressIfImage(
            rawBytes = rawBytes,
            mimeType = normalizedMime,
            fileName = displayName
        )

        uploadStageBytes(
            documentType = documentType,
            fileBytes = compressedBytes,
            fileName = outName,
            mimeType = outMime
        )
    }

    suspend fun deleteStage(stageId: String) = withContext(Dispatchers.IO) {
        val trimmed = stageId.trim()
        if (trimmed.isEmpty()) return@withContext
        val body = JSONObject().put("stage_id", trimmed)
        httpClient.deleteWithJsonNoContent(
            path = "/api/direct-entry/worker-portrait-stages",
            bodyJson = body
        )
    }

    suspend fun prepareLocalAttachmentBytes(
        documentType: String,
        rawBytes: ByteArray,
        fileName: String,
        mimeType: String
    ): StagedDocumentRef = withContext(Dispatchers.IO) {
        if (documentType !in DirectEntryContract.ALLOWED_STAGE_DOCUMENT_TYPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "DOCUMENT_TYPE_INVALID",
                message = "Loại tài liệu đính kèm không hợp lệ."
            )
        }
        val allowedMimes = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
            setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/heic", "image/heif")
        } else {
            setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/heic", "image/heif", "application/pdf")
        }
        if (mimeType !in allowedMimes) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
                    "${DirectEntryContract.documentTypeUiLabel(documentType)} chỉ chấp nhận JPEG hoặc PNG."
                } else {
                    "Tài liệu chỉ chấp nhận JPEG, PNG hoặc PDF."
                }
            )
        }
        val (outBytes, outMime, outName) = DocumentImageCompressor.compressIfImage(
            rawBytes = rawBytes,
            mimeType = mimeType,
            fileName = fileName.ifBlank { "attachment" }
        )
        val pendingDir = File(context.cacheDir, "pending_worker_docs").apply { mkdirs() }
        val tempFile = File(pendingDir, "${UUID.randomUUID()}.bin")
        tempFile.writeBytes(outBytes)
        StagedDocumentRef(
            stageId = "",
            documentType = documentType,
            fileName = outName.ifBlank { "attachment" },
            mimeType = outMime,
            sizeBytes = outBytes.size.toLong(),
            localFilePath = tempFile.absolutePath
        )
    }

    suspend fun prepareLocalAttachmentUri(
        documentType: String,
        uri: Uri
    ): StagedDocumentRef = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        var displayName = "attachment"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx).ifBlank { "attachment" }
                }
            }
        }
        val normalizedMime = when {
            rawMime == "image/jpg" -> "image/jpeg"
            rawMime in setOf("image/jpeg", "image/png", "application/pdf") -> rawMime
            displayName.lowercase(Locale.ROOT).endsWith(".png") -> "image/png"
            displayName.lowercase(Locale.ROOT).endsWith(".pdf") -> "application/pdf"
            else -> "image/jpeg"
        }
        val maxAllowedReadBytes = if (normalizedMime == "application/pdf") {
            DirectEntryContract.MAX_STAGE_BYTES
        } else {
            DocumentImageCompressor.MAX_RAW_PICKER_BYTES
        }
        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                total += read
                if (total > maxAllowedReadBytes) {
                    throw BackendApiException(
                        kind = BackendFailureKind.INVALID_REQUEST,
                        statusCode = 413,
                        backendCode = "DOCUMENT_TOO_LARGE",
                        message = "Tệp đính kèm vượt quá giới hạn dung lượng cho phép."
                    )
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: throw BackendApiException(
            kind = BackendFailureKind.INVALID_REQUEST,
            statusCode = 400,
            backendCode = "FILE_READ_FAILED",
            message = "Không thể đọc tệp đã chọn từ thiết bị."
        )
        prepareLocalAttachmentBytes(
            documentType = documentType,
            rawBytes = rawBytes,
            fileName = displayName,
            mimeType = normalizedMime
        )
    }

    suspend fun prepareLocalMultiImagePdfAttachment(
        documentType: String,
        uris: List<Uri>,
        existingRef: StagedDocumentRef? = null
    ): StagedDocumentRef = withContext(Dispatchers.IO) {
        if (documentType !in DirectEntryContract.ALLOWED_STAGE_DOCUMENT_TYPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "DOCUMENT_TYPE_INVALID",
                message = "Loại tài liệu đính kèm không hợp lệ."
            )
        }
        if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = "${DirectEntryContract.documentTypeUiLabel(documentType)} chỉ chấp nhận ảnh JPEG hoặc PNG (không hỗ trợ PDF)."
            )
        }
        if (uris.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "NO_FILES_SELECTED",
                message = "Chưa chọn tệp ảnh nào để đính kèm."
            )
        }
        val resolver = context.contentResolver

        // If user selected a single PDF file, handle it via single-file PDF path
        if (uris.size == 1) {
            val singleUri = uris.first()
            val rawMime = resolver.getType(singleUri)?.lowercase(Locale.ROOT).orEmpty()
            var displayName = ""
            resolver.query(singleUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        displayName = cursor.getString(idx).orEmpty()
                    }
                }
            }
            if (rawMime == "application/pdf" || displayName.lowercase(Locale.ROOT).endsWith(".pdf")) {
                deleteLocalAttachmentRef(existingRef)
                return@withContext prepareLocalAttachmentUri(documentType, singleUri)
            }
        }

        val pagesDir = File(context.cacheDir, "pending_worker_docs/pages").apply { mkdirs() }
        val existingPagePaths = existingRef?.sourceImagePaths
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() && File(it).exists() }
            .orEmpty()

        val existingPages = existingPagePaths.mapNotNull { path ->
            runCatching {
                val bytes = File(path).readBytes()
                if (bytes.isEmpty()) return@mapNotNull null
                val (w, h) = DocumentImageCompressor.extractJpegDimensions(bytes)
                path to DocumentImageCompressor.CompressedJpegPage(bytes, w, h)
            }.getOrNull()
        }

        val newCreatedFiles = mutableListOf<File>()
        try {
            val newPages = uris.map { uri ->
                val rawMime = resolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
                if (rawMime == "application/pdf") {
                    throw BackendApiException(
                        kind = BackendFailureKind.INVALID_REQUEST,
                        statusCode = 415,
                        backendCode = "DOCUMENT_MIME_INVALID",
                        message = "Khi chọn nhiều trang ảnh, vui lòng chỉ chọn ảnh JPG/PNG (hoặc bấm 'Chọn PDF' nếu đã có sẵn file PDF)."
                    )
                }
                val rawBytes = resolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        total += read
                        if (total > DocumentImageCompressor.MAX_RAW_PICKER_BYTES) {
                            throw BackendApiException(
                                kind = BackendFailureKind.INVALID_REQUEST,
                                statusCode = 413,
                                backendCode = "DOCUMENT_TOO_LARGE",
                                message = "Một trong các ảnh đã chọn vượt quá giới hạn dung lượng 20 MB."
                            )
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                } ?: throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "FILE_READ_FAILED",
                    message = "Không thể đọc tệp ảnh đã chọn từ thiết bị."
                )

                val page = DocumentImageCompressor.compressImageToJpegPage(rawBytes)
                val pageFile = File(pagesDir, "${UUID.randomUUID()}.jpg")
                pageFile.writeBytes(page.jpegBytes)
                newCreatedFiles.add(pageFile)
                pageFile.absolutePath to page
            }

            val allEntries = existingPages + newPages
            var allPages = allEntries.map { it.second }
            var pdfBytes = DocumentImageCompressor.buildPdfFromJpegPages(allPages)

            if (pdfBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
                allPages = allEntries.map { (path, page) ->
                    val recompressed = DocumentImageCompressor.compressImageToJpegPage(
                        rawBytes = page.jpegBytes,
                        maxDimensionPx = 1200,
                        jpegQuality = 65
                    )
                    runCatching { File(path).writeBytes(recompressed.jpegBytes) }
                    recompressed
                }
                pdfBytes = DocumentImageCompressor.buildPdfFromJpegPages(allPages)
            }

            if (pdfBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 413,
                    backendCode = "DOCUMENT_SIZE_INVALID",
                    message = "Tổng dung lượng tệp PDF (${allPages.size} trang) vượt quá giới hạn 10 MB. Vui lòng giảm bớt số trang ảnh."
                )
            }

            val pendingDir = File(context.cacheDir, "pending_worker_docs").apply { mkdirs() }
            val pdfFile = File(pendingDir, "${UUID.randomUUID()}.pdf")
            pdfFile.writeBytes(pdfBytes)

            // Delete previous merged PDF file while keeping existing page JPEGs in pagesDir
            deleteLocalAttachment(existingRef?.localFilePath)

            val totalPages = allPages.size
            StagedDocumentRef(
                stageId = "",
                documentType = documentType,
                fileName = "ho_so_${totalPages}_trang.pdf",
                mimeType = "application/pdf",
                sizeBytes = pdfBytes.size.toLong(),
                localFilePath = pdfFile.absolutePath,
                pageCount = totalPages,
                sourceImagePaths = allEntries.map { it.first }
            )
        } catch (e: Exception) {
            newCreatedFiles.forEach { runCatching { it.delete() } }
            throw e
        }
    }

    suspend fun deleteLocalAttachment(localFilePath: String?) = withContext(Dispatchers.IO) {
        val cleanPath = localFilePath?.trim().orEmpty()
        if (cleanPath.isEmpty()) return@withContext
        runCatching {
            val file = File(cleanPath)
            val cacheRoot = context.cacheDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(cacheRoot)) {
                file.delete()
            }
        }
    }

    suspend fun deleteLocalAttachmentRef(ref: StagedDocumentRef?) = withContext(Dispatchers.IO) {
        if (ref == null) return@withContext
        deleteLocalAttachment(ref.localFilePath)
        ref.sourceImagePaths.forEach { pagePath ->
            deleteLocalAttachment(pagePath)
        }
    }

    /**
     * Post-entry document upload matching App BI `document-api.ts` & `document-finalize-api.ts`:
     * 1. Reserve document slot (`POST /api/direct-entry/entries/{entryId}/documents`)
     * 2. Binary PUT to presigned R2 URL (`upload.url`) without cookies or Origin header
     * 3. Finalize document (`POST /api/direct-entry/entries/{entryId}/documents/{docId}/finalize`)
     * Returns the updated authoritative `entry_version` for sequential chaining on the same entry.
     */
    suspend fun uploadDocumentToEntry(
        entryId: String,
        initialEntryVersion: Int? = null,
        documentType: String,
        fileBytes: ByteArray,
        mimeType: String,
        idempotencyBaseKey: String = UUID.randomUUID().toString()
    ): Int = withContext(Dispatchers.IO) {
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ENTRY_ID_INVALID",
                message = "Mã hồ sơ người lao động không hợp lệ."
            )
        }
        if (documentType !in DirectEntryContract.ALLOWED_STAGE_DOCUMENT_TYPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "DOCUMENT_TYPE_INVALID",
                message = "Loại tài liệu đính kèm không hợp lệ."
            )
        }
        val allowedMimes = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
            setOf("image/jpeg", "image/png")
        } else {
            setOf("image/jpeg", "image/png", "application/pdf")
        }
        if (mimeType !in allowedMimes) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 415,
                backendCode = "DOCUMENT_MIME_INVALID",
                message = "Định dạng tệp đính kèm không được hỗ trợ."
            )
        }
        if (fileBytes.isEmpty() || fileBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "DOCUMENT_SIZE_INVALID",
                message = "Kích thước tệp phải lớn hơn 0 và không vượt quá 10 MB."
            )
        }

        fun buildReserveBody(expectedVersion: Int): JSONObject {
            return JSONObject()
                .put("document_type", documentType)
                .put("expected_entry_version", expectedVersion)
                .put("size_bytes", fileBytes.size)
                .put("mime_type", mimeType)
                .put("reason", JSONObject.NULL)
        }

        val initialVersion = initialEntryVersion?.takeIf { it >= 1 } ?: getEntryDetail(cleanEntryId).version
        val reservePath = "/api/direct-entry/entries/$cleanEntryId/documents"
        val reserveJson = httpClient.postJson(
            path = reservePath,
            bodyJson = buildReserveBody(initialVersion),
            idempotencyKey = "$idempotencyBaseKey:reserve",
            requireOkTrue = true
        )

        val documentId = reserveJson.optString("document_id", "").trim()
        val reservedEntryVersion = reserveJson.optInt("entry_version", 0)
        val uploadStatus = reserveJson.optString("upload_status", "").trim()
        if (!DirectEntryContract.isUuid(documentId) || reservedEntryVersion < 1) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "DOCUMENT_RESERVE_INVALID",
                message = "Phản hồi khởi tạo tải tài liệu từ máy chủ không hợp lệ."
            )
        }

        val uploadObj = if (reserveJson.has("upload") && !reserveJson.isNull("upload")) {
            reserveJson.optJSONObject("upload")
        } else {
            null
        }

        if (uploadObj != null) {
            val signedUrl = uploadObj.optString("url", "").trim()
            if (signedUrl.isEmpty()) {
                throw BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = 200,
                    backendCode = "DOCUMENT_UPLOAD_URL_MISSING",
                    message = "Máy chủ không trả về đường dẫn tải tệp đính kèm."
                )
            }
            val headersMap = linkedMapOf<String, String>()
            val headersJson = uploadObj.optJSONObject("headers")
            if (headersJson != null) {
                val keys = headersJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = headersJson.optString(key, "")
                    if (key.isNotBlank() && value.isNotEmpty()) {
                        headersMap[key] = value
                    }
                }
            }
            httpClient.putBinaryToSignedUrl(
                signedUrl = signedUrl,
                headers = headersMap,
                bytes = fileBytes,
                fallbackMimeType = mimeType
            )
        } else if (uploadStatus == "READY") {
            return@withContext reservedEntryVersion
        }

        val finalizeBody = JSONObject().put("expected_entry_version", reservedEntryVersion)
        val finalizeJson = httpClient.postJson(
            path = "/api/direct-entry/entries/$cleanEntryId/documents/$documentId/finalize",
            bodyJson = finalizeBody,
            idempotencyKey = "$idempotencyBaseKey:finalize",
            requireOkTrue = true
        )
        val finalizedVersion = finalizeJson.optInt("entry_version", 0)
        val finalStatus = finalizeJson.optString("upload_status", "").trim()
        if (finalizedVersion < 1 || finalStatus != "READY") {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "DOCUMENT_FINALIZE_INVALID",
                message = "Xác nhận hoàn tất tải tài liệu trên máy chủ không hợp lệ."
            )
        }
        finalizedVersion
    }

    suspend fun submitFullProfileBatch(
        drafts: List<NewWorkerEntryDraft>
    ): FullProfileBatchResult = withContext(Dispatchers.IO) {
        val payload = DirectEntryContract.buildFullProfileV12Payload(drafts)
        val intentSignature = "full_profile_v1_2:${payload}"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        try {
            val responseJson = httpClient.postJson(
                path = "/api/direct-entry/batches/full-profile",
                bodyJson = payload,
                idempotencyKey = idempotencyKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseFullProfileBatchResponse(responseJson)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }

    suspend fun listWorkers(
        scope: String,
        pageSize: Int = 25,
        cursor: String? = null,
        search: String? = null,
        projectId: String? = null,
        recruiterId: String? = null,
        employmentStatus: String? = null,
        providerType: String? = null,
        firstWorkDateFrom: String? = null,
        firstWorkDateTo: String? = null,
        workerId: String? = null,
        entryId: String? = null,
        intakeConfirmationStatus: String? = null,
        borrowedIdOnly: Boolean = false
    ): WorkerDirectoryPageResult = withContext(Dispatchers.IO) {
        if (scope !in DirectEntryContract.ALLOWED_WORKER_SCOPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_SCOPE_INVALID",
                message = "Phạm vi danh sách người lao động không hợp lệ: $scope"
            )
        }
        val normalizedDateFrom = firstWorkDateFrom?.trim()?.takeIf { it.isNotEmpty() }?.also { raw ->
            if (!DirectEntryContract.isIsoDate(raw)) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "WORKER_QUERY_INVALID",
                    message = "Ngày bắt đầu lọc nhân sự không hợp lệ: $raw"
                )
            }
        }
        val normalizedDateTo = firstWorkDateTo?.trim()?.takeIf { it.isNotEmpty() }?.also { raw ->
            if (!DirectEntryContract.isIsoDate(raw)) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "WORKER_QUERY_INVALID",
                    message = "Ngày kết thúc lọc nhân sự không hợp lệ: $raw"
                )
            }
        }
        val urlBuilder = "https://placeholder.local/api/direct-entry/workers".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("scope", scope)
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())

        cursor?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("cursor", it) }
        search?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("search", it) }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("project_id", it) }
        recruiterId?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("recruiter_id", it) }
        employmentStatus?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("employment_status", it) }
        val normalizedProviderType = providerType?.trim()?.lowercase(Locale.ROOT)?.takeIf {
            it in DirectEntryContract.ALLOWED_WORKER_PROVIDER_FILTERS
        }
        normalizedProviderType?.let { urlBuilder.addQueryParameter("provider_type", it) }
        normalizedDateFrom?.let { urlBuilder.addQueryParameter("first_work_date_from", it) }
        normalizedDateTo?.let { urlBuilder.addQueryParameter("first_work_date_to", it) }
        val normalizedWorkerId = workerId?.trim()?.takeIf { DirectEntryContract.isUuid(it) }
        normalizedWorkerId?.let { urlBuilder.addQueryParameter("worker_id", it) }
        val normalizedEntryId = entryId?.trim()?.takeIf { DirectEntryContract.isUuid(it) }
        normalizedEntryId?.let { urlBuilder.addQueryParameter("entry_id", it) }
        val normalizedConfirmation = intakeConfirmationStatus?.trim()?.uppercase(Locale.ROOT)?.takeIf {
            it in setOf("PENDING", "CONFIRMED")
        }
        normalizedConfirmation?.let { urlBuilder.addQueryParameter("intake_confirmation_status", it) }
        if (borrowedIdOnly) {
            urlBuilder.addQueryParameter("borrowed_id_only", "true")
        }

        val built = urlBuilder.build()
        val pathWithQuery = built.encodedPath + (built.encodedQuery?.let { "?$it" } ?: "")

        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        val page = DirectEntryContract.parseWorkerDirectoryPage(json, requestedScope = scope)

        // Update Room read-cache when loading initial unfiltered page
        if (cursor == null &&
            search.isNullOrBlank() &&
            projectId.isNullOrBlank() &&
            recruiterId.isNullOrBlank() &&
            employmentStatus.isNullOrBlank() &&
            normalizedProviderType == null &&
            normalizedDateFrom == null &&
            normalizedDateTo == null &&
            normalizedWorkerId == null &&
            normalizedEntryId == null &&
            normalizedConfirmation == null &&
            !borrowedIdOnly
        ) {
            dao.clearCachedWorkersByScope(scope)
            if (page.items.isNotEmpty()) {
                dao.insertCachedWorkers(page.items)
            }
        }
        page
    }

    suspend fun listOwnSubmissions(
        pageSize: Int = 20,
        cursor: String? = null
    ): OwnSubmissionsPageResult = withContext(Dispatchers.IO) {
        val urlBuilder = "https://placeholder.local/api/direct-entry/submissions".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        cursor?.trim()?.takeIf { it.isNotEmpty() }?.let { urlBuilder.addQueryParameter("cursor", it) }
        val built = urlBuilder.build()
        val pathWithQuery = built.encodedPath + (built.encodedQuery?.let { "?$it" } ?: "")

        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        DirectEntryContract.parseOwnSubmissionsPage(json)
    }

    suspend fun getSubmissionVersion(
        submissionId: String
    ): Int = withContext(Dispatchers.IO) {
        val cleanId = submissionId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "SUBMISSION_ID_INVALID",
                message = "Mã đợt nhập liệu không hợp lệ."
            )
        }
        val json = httpClient.getJson(
            pathWithQuery = "/api/direct-entry/submissions/$cleanId",
            requireOkTrue = true
        )
        DirectEntryContract.parseSubmissionVersionResponse(json, expectedSubmissionId = cleanId)
    }

    suspend fun transitionSubmissionToSubmitted(
        submissionId: String,
        expectedVersion: Int,
        duplicateCccdFingerprint: String? = null,
        duplicateCccdCount: Int? = null
    ): SubmissionTransitionResult = withContext(Dispatchers.IO) {
        val cleanId = submissionId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "SUBMISSION_ID_INVALID",
                message = "Mã đợt nhập liệu không hợp lệ."
            )
        }
        val ackTag = if (duplicateCccdFingerprint != null && duplicateCccdCount != null) {
            ":ack:${duplicateCccdFingerprint.trim()}:$duplicateCccdCount"
        } else {
            ""
        }
        val intentSignature = "submission_transition:$cleanId:SUBMITTED:v$expectedVersion$ackTag"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        val payload = DirectEntryContract.buildSubmissionTransitionPayload(
            expectedVersion = expectedVersion,
            targetState = "SUBMITTED",
            idempotencyKey = idempotencyKey,
            duplicateCccdFingerprint = duplicateCccdFingerprint,
            duplicateCccdCount = duplicateCccdCount
        )
        try {
            val responseJson = httpClient.postJson(
                path = "/api/direct-entry/submissions/$cleanId/transition",
                bodyJson = payload,
                idempotencyKey = idempotencyKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseSubmissionTransitionResponse(responseJson, expectedSubmissionId = cleanId)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }

    suspend fun getEntryDetail(entryId: String): WorkerEntryDetail = withContext(Dispatchers.IO) {
        val cleanId = entryId.trim()
        val json = httpClient.getJson(
            pathWithQuery = "/api/direct-entry/entries/$cleanId",
            requireOkTrue = true
        )
        DirectEntryContract.parseEntryDetailResponse(json)
    }

    suspend fun createChangeRequest(
        entryId: String,
        targetKind: String,
        expectedVersion: Int,
        proposal: JSONObject,
        reason: String?
    ): ChangeRequestCreatedSummary = withContext(Dispatchers.IO) {
        val intentSignature = "change_request:$entryId:$targetKind:$expectedVersion:$proposal:${reason.orEmpty().trim()}"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        val payload = DirectEntryContract.buildChangeRequestPayload(
            entryId = entryId,
            targetKind = targetKind,
            expectedVersion = expectedVersion,
            proposal = proposal,
            reason = reason,
            idempotencyKey = idempotencyKey
        )
        try {
            val json = httpClient.postJson(
                path = "/api/direct-entry/change-requests",
                bodyJson = payload,
                idempotencyKey = idempotencyKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseChangeRequestCreatedResponse(json)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }

    suspend fun privilegedEditEntry(
        entryId: String,
        expectedEntryVersion: Int,
        patch: JSONObject,
        reason: String?,
        baselineFallback: WorkerEntryDetail? = null
    ): WorkerEntryDetail = withContext(Dispatchers.IO) {
        val cleanId = entryId.trim()
        val payload = DirectEntryContract.buildPrivilegedEditPayload(
            expectedEntryVersion = expectedEntryVersion,
            patch = patch,
            reason = reason,
            baselineEmploymentStatus = baselineFallback?.employmentStatus,
            baselineEffectiveDate = baselineFallback?.employmentEffectiveDate,
            baselineLeaveReason = baselineFallback?.employmentLeaveReason
        )
        val intentSignature = "privileged_edit:$cleanId:$payload"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        try {
            val res = try {
                httpClient.postJson(
                    path = "/api/direct-entry/entries/$cleanId/privileged-edit",
                    bodyJson = payload,
                    idempotencyKey = idempotencyKey,
                    requireOkTrue = true
                )
            } catch (firstErr: BackendApiException) {
                val payObj = patch.optJSONObject("payment")
                val canFallbackWithoutBankName = firstErr.statusCode == 400 &&
                    firstErr.backendCode == "PRIVILEGED_EDIT_INVALID" &&
                    payObj != null &&
                    payObj.has("bank_name") &&
                    payObj.has("bank_id") &&
                    !payObj.isNull("bank_id") &&
                    payObj.optString("bank_id", "").trim().isNotEmpty()
                if (!canFallbackWithoutBankName) {
                    throw firstErr
                }
                val fallbackPatch = JSONObject(patch.toString())
                fallbackPatch.optJSONObject("payment")?.remove("bank_name")
                val fallbackPayload = DirectEntryContract.buildPrivilegedEditPayload(
                    expectedEntryVersion = expectedEntryVersion,
                    patch = fallbackPatch,
                    reason = reason,
                    baselineEmploymentStatus = baselineFallback?.employmentStatus,
                    baselineEffectiveDate = baselineFallback?.employmentEffectiveDate,
                    baselineLeaveReason = baselineFallback?.employmentLeaveReason
                )
                httpClient.postJson(
                    path = "/api/direct-entry/entries/$cleanId/privileged-edit",
                    bodyJson = fallbackPayload,
                    idempotencyKey = "$idempotencyKey:v1-pay",
                    requireOkTrue = true
                )
            }
            val returnedEntryId = res.optString("entry_id", "").trim()
            val newVersion = res.optInt("version", 0)
            if (returnedEntryId != cleanId || newVersion < 1) {
                throw BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = 200,
                    backendCode = "PRIVILEGED_EDIT_RESPONSE_INVALID",
                    message = "Phản hồi sửa trực tiếp từ máy chủ không hợp lệ."
                )
            }
            idempotencyStore.clear(intentSignature)
            // Always refetch authoritative entry detail from backend after mutation; fall back to local patch application if refetch fails
            runCatching { getEntryDetail(cleanId) }.getOrElse { err ->
                if (baselineFallback != null) {
                    DirectEntryContract.applyDirectEditPatchToDetail(baselineFallback, patch, newVersion)
                } else {
                    throw err
                }
            }
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            if (e.backendCode == "PRIVILEGED_EDIT_INVALID") {
                throw BackendApiException(
                    kind = e.kind,
                    statusCode = e.statusCode,
                    backendCode = e.backendCode,
                    message = DirectEntryContract.describePrivilegedEditInvalidError(patch),
                    cause = e
                )
            }
            throw e
        }
    }

    /**
     * Direct Edit single-document upload matching Web `uploadDirectEditDocument` in `workers.js`:
     * - Reserve -> PUT to presigned URL -> Finalize
     * - Increments `entryVersion` by 1 if finalize returns HTTP 422
     * - Never logs file names, presigned URLs, storage keys, CCCD, or bank account numbers.
     */
    suspend fun uploadDirectEditDocument(
        entryId: String,
        expectedEntryVersion: Int,
        documentType: String,
        fileBytes: ByteArray,
        mimeType: String,
        reason: String? = null,
        idempotencyBaseKey: String = UUID.randomUUID().toString()
    ): DirectEditSingleDocumentUploadResult = withContext(Dispatchers.IO) {
        val currentEntryVersion = expectedEntryVersion.coerceAtLeast(1)
        val label = DirectEntryContract.directEditDocumentLabel(documentType)
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = "$label: Mã hồ sơ người lao động không hợp lệ.",
                code = "ENTRY_ID_INVALID"
            )
        }
        if (fileBytes.isEmpty()) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = "$label: Tệp rỗng hoặc không đọc được.",
                code = "DOCUMENT_SIZE_INVALID"
            )
        }
        if (fileBytes.size > DirectEntryContract.MAX_STAGE_BYTES) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = "$label: Tệp vượt quá giới hạn 10 MB.",
                code = "DOCUMENT_SIZE_INVALID"
            )
        }
        val cleanMime = mimeType.trim().lowercase(Locale.ROOT)
        val allowedMimes = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
            setOf("image/jpeg", "image/png")
        } else {
            setOf("image/jpeg", "image/png", "application/pdf")
        }
        if (cleanMime !in allowedMimes) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = if (DirectEntryContract.isImageOnlyDocumentType(documentType)) {
                    "$label: Chỉ chấp nhận JPEG hoặc PNG."
                } else {
                    "$label: Chỉ chấp nhận JPEG, PNG hoặc PDF."
                },
                code = "DOCUMENT_MIME_INVALID"
            )
        }

        val cleanReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        val reserveBody = JSONObject()
            .put("document_type", documentType)
            .put("expected_entry_version", currentEntryVersion)
            .put("size_bytes", fileBytes.size)
            .put("mime_type", cleanMime)
            .put("reason", cleanReason ?: JSONObject.NULL)

        val reserveJson = try {
            httpClient.postJson(
                path = "/api/direct-entry/entries/$cleanEntryId/documents",
                bodyJson = reserveBody,
                idempotencyKey = "$idempotencyBaseKey:reserve",
                requireOkTrue = true
            )
        } catch (e: BackendApiException) {
            val code = e.backendCode?.trim().orEmpty()
            val msg = if (code.isNotEmpty()) {
                DirectEntryContract.directEditDocumentErrorMessage(documentType, code)
            } else if (e.kind == BackendFailureKind.NETWORK) {
                "$label: Không kết nối được máy chủ khi khởi tạo tải tệp."
            } else {
                DirectEntryContract.directEditDocumentErrorMessage(documentType, null)
            }
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = msg,
                code = code.ifEmpty { null }
            )
        } catch (_: Throwable) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = currentEntryVersion,
                message = "$label: Không kết nối được máy chủ khi khởi tạo tải tệp."
            )
        }

        val documentId = reserveJson.optString("document_id", "").trim()
        val reservedEntryVersion = reserveJson.optInt("entry_version", currentEntryVersion).takeIf { it >= 1 }
            ?: currentEntryVersion
        val uploadObj = if (reserveJson.has("upload") && !reserveJson.isNull("upload")) {
            reserveJson.optJSONObject("upload")
        } else {
            null
        }
        val signedUrl = uploadObj?.optString("url", "")?.trim().orEmpty()
        if (!DirectEntryContract.isUuid(documentId) || signedUrl.isEmpty()) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = reservedEntryVersion,
                message = "$label: Máy chủ không trả về phiên tải tệp hợp lệ.",
                code = "DOCUMENT_RESERVE_INVALID"
            )
        }

        val headersMap = linkedMapOf<String, String>()
        val headersJson = uploadObj?.optJSONObject("headers")
        if (headersJson != null) {
            val keys = headersJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = headersJson.optString(key, "")
                if (key.isNotBlank() && value.isNotEmpty()) {
                    headersMap[key] = value
                }
            }
        }

        try {
            httpClient.putBinaryToSignedUrl(
                signedUrl = signedUrl,
                headers = headersMap,
                bytes = fileBytes,
                fallbackMimeType = cleanMime
            )
        } catch (e: BackendApiException) {
            val msg = if (e.kind == BackendFailureKind.NETWORK) {
                "$label: Tải tệp lên kho lưu trữ thất bại. Vui lòng bấm Thử lại tệp này."
            } else {
                "$label: Kho lưu trữ từ chối tệp tải lên. Vui lòng bấm Thử lại tệp này."
            }
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = reservedEntryVersion,
                message = msg,
                code = e.backendCode
            )
        } catch (_: Throwable) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = reservedEntryVersion,
                message = "$label: Tải tệp lên kho lưu trữ thất bại. Vui lòng bấm Thử lại tệp này."
            )
        }

        val finalizeBody = JSONObject().put("expected_entry_version", reservedEntryVersion)
        val finalizeJson = try {
            httpClient.postJson(
                path = "/api/direct-entry/entries/$cleanEntryId/documents/$documentId/finalize",
                bodyJson = finalizeBody,
                idempotencyKey = "$idempotencyBaseKey:finalize",
                requireOkTrue = true
            )
        } catch (e: BackendApiException) {
            val code = e.backendCode?.trim().orEmpty().ifEmpty {
                if (e.kind == BackendFailureKind.CONFLICT || e.statusCode == 409) "CONFLICT" else ""
            }
            val nextEntryVersion = if (e.statusCode == 422) reservedEntryVersion + 1 else reservedEntryVersion
            val msg = if (code.isNotEmpty() && code != "CONFLICT") {
                DirectEntryContract.directEditDocumentErrorMessage(documentType, code)
            } else if (e.kind == BackendFailureKind.CONFLICT || e.statusCode == 409) {
                "$label: Hồ sơ đã thay đổi phiên bản trên máy chủ. Dữ liệu mới nhất đã được tải lại — vui lòng kiểm tra và bấm Thử lại tệp này."
            } else if (e.kind == BackendFailureKind.NETWORK) {
                "$label: Không xác nhận được tệp sau khi tải lên. Vui lòng bấm Thử lại tệp này."
            } else {
                DirectEntryContract.directEditDocumentErrorMessage(documentType, null)
            }
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = nextEntryVersion,
                message = msg,
                code = code.ifEmpty { null }
            )
        } catch (_: Throwable) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = reservedEntryVersion,
                message = "$label: Không xác nhận được tệp sau khi tải lên. Vui lòng bấm Thử lại tệp này."
            )
        }

        val finalizedEntryVersion = finalizeJson.optInt("entry_version", reservedEntryVersion).takeIf { it >= 1 }
            ?: reservedEntryVersion
        val finalizedDocVersion = finalizeJson.optInt("version", 1).coerceAtLeast(1)
        DirectEditSingleDocumentUploadResult(
            ok = true,
            entryVersion = finalizedEntryVersion,
            documentVersion = finalizedDocVersion,
            documentId = documentId
        )
    }

    suspend fun uploadDirectEditDocument(
        entryId: String,
        expectedEntryVersion: Int,
        documentType: String,
        stagedRef: StagedDocumentRef,
        reason: String? = null
    ): DirectEditSingleDocumentUploadResult = withContext(Dispatchers.IO) {
        val label = DirectEntryContract.directEditDocumentLabel(documentType)
        val path = stagedRef.localFilePath?.trim().orEmpty()
        if (path.isEmpty()) {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = expectedEntryVersion.coerceAtLeast(1),
                message = "$label: Tệp rỗng hoặc không đọc được.",
                code = "FILE_READ_FAILED"
            )
        }
        val fileBytes = runCatching { File(path).readBytes() }.getOrElse {
            return@withContext DirectEditSingleDocumentUploadResult(
                ok = false,
                entryVersion = expectedEntryVersion.coerceAtLeast(1),
                message = "$label: Tệp rỗng hoặc không đọc được.",
                code = "FILE_READ_FAILED"
            )
        }
        uploadDirectEditDocument(
            entryId = entryId,
            expectedEntryVersion = expectedEntryVersion,
            documentType = documentType,
            fileBytes = fileBytes,
            mimeType = stagedRef.mimeType,
            reason = reason
        )
    }

    suspend fun exportWorkersExcel(
        scope: String,
        projectId: String? = null,
        recruiterId: String? = null,
        employmentStatus: String? = null,
        reason: String? = null
    ): File = withContext(Dispatchers.IO) {
        if (scope !in DirectEntryContract.ALLOWED_WORKER_SCOPES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_EXPORT_SCOPE_INVALID",
                message = "Chỉ hỗ trợ xuất Excel cho danh sách người lao động."
            )
        }
        val body = JSONObject().apply {
            put("scope", scope)
            put("project_id", projectId?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            put("recruiter_id", recruiterId?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            put("employment_status", employmentStatus?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            put("reason", reason?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
        }
        val (bytes, _) = httpClient.postForBinary(
            path = "/api/direct-entry/workers/export",
            bodyJson = body
        )
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "workers-${scope}-${DirectEntryContract.todayIsoInHcm()}.xlsx")
        outFile.writeBytes(bytes)
        outFile
    }

    suspend fun downloadEntryDocument(
        downloadPath: String,
        fallbackFileName: String
    ): File = withContext(Dispatchers.IO) {
        val (bytes, contentType) = httpClient.getBinary(downloadPath)
        val ext = when {
            contentType?.contains("pdf") == true -> ".pdf"
            contentType?.contains("png") == true -> ".png"
            contentType?.contains("jpeg") == true || contentType?.contains("jpg") == true -> ".jpg"
            else -> ""
        }
        val safeName = fallbackFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "document" }
        val finalName = if (ext.isNotEmpty() && !safeName.lowercase(Locale.ROOT).endsWith(ext)) {
            "$safeName$ext"
        } else {
            safeName
        }
        val downloadDir = File(context.cacheDir, "downloads").apply { mkdirs() }
        val outFile = File(downloadDir, finalName)
        outFile.writeBytes(bytes)
        return@withContext outFile
    }

    suspend fun fetchCccdReviewQueue(
        statusFilter: String = "NEEDS_REVIEW",
        limit: Int = 25,
        offset: Int = 0
    ): CccdReviewQueuePage = withContext(Dispatchers.IO) {
        val normalizedStatus = statusFilter.trim().uppercase(Locale.ROOT).let {
            if (it in DirectEntryContract.ALLOWED_CCCD_REVIEW_STATUS_FILTERS) it else "NEEDS_REVIEW"
        }
        val safeLimit = limit.coerceIn(1, 100)
        val safeOffset = offset.coerceAtLeast(0)
        val pathWithQuery = "/api/direct-entry/cccd-review?status=$normalizedStatus&limit=$safeLimit&offset=$safeOffset"
        val json = httpClient.getJson(pathWithQuery = pathWithQuery, requireOkTrue = true)
        DirectEntryContract.parseCccdReviewQueueResponse(json)
    }

    suspend fun resolveCccdReviewUpdateEnteredCccd(
        entryId: String,
        expectedEntryVersion: Int,
        nationalId: String,
        applyBlankFieldsFromQr: Boolean = true,
        reason: String? = null
    ): CccdReviewResolveResult = withContext(Dispatchers.IO) {
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ENTRY_ID_INVALID",
                message = "Mã hồ sơ người lao động không hợp lệ."
            )
        }
        val payload = DirectEntryContract.buildCccdReviewUpdateEnteredCccdPayload(
            expectedEntryVersion = expectedEntryVersion,
            nationalId = nationalId,
            applyBlankFieldsFromQr = applyBlankFieldsFromQr,
            reason = reason
        )
        val intentSignature = "cccd_review_update:$cleanEntryId:$payload"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        try {
            val json = httpClient.postJson(
                path = "/api/direct-entry/entries/$cleanEntryId/cccd-review",
                bodyJson = payload,
                idempotencyKey = idempotencyKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseCccdReviewResolveResponse(json, cleanEntryId)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }

    suspend fun resolveCccdReviewStandardizeFromQr(
        entryId: String,
        expectedEntryVersion: Int,
        fields: List<String>,
        reason: String? = null
    ): CccdReviewResolveResult = withContext(Dispatchers.IO) {
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ENTRY_ID_INVALID",
                message = "Mã hồ sơ người lao động không hợp lệ."
            )
        }
        val payload = DirectEntryContract.buildCccdReviewStandardizeFromQrPayload(
            expectedEntryVersion = expectedEntryVersion,
            fields = fields,
            reason = reason
        )
        val intentSignature = "cccd_review_standardize:$cleanEntryId:$payload"
        val idempotencyKey = idempotencyStore.resolve(intentSignature)
        try {
            val json = httpClient.postJson(
                path = "/api/direct-entry/entries/$cleanEntryId/cccd-review",
                bodyJson = payload,
                idempotencyKey = idempotencyKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseCccdReviewResolveResponse(json, cleanEntryId)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }

    suspend fun retryCccdQrExtraction(
        entryId: String,
        expectedEntryVersion: Int,
        applyBlankFields: Boolean = true
    ): CccdQrRetryResult = withContext(Dispatchers.IO) {
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ENTRY_ID_INVALID",
                message = "Mã hồ sơ người lao động không hợp lệ."
            )
        }
        val body = JSONObject()
            .put("apply_blank_fields", applyBlankFields)
            .put("expected_entry_version", expectedEntryVersion.coerceAtLeast(1))
        val json = httpClient.postJson(
            path = "/api/direct-entry/entries/$cleanEntryId/cccd-qr",
            bodyJson = body,
            idempotencyKey = UUID.randomUUID().toString(),
            requireOkTrue = true
        )
        DirectEntryContract.parseCccdQrRetryResponse(json, cleanEntryId)
    }

    suspend fun reuploadCccdDocumentAndRetryQr(
        entryId: String,
        documentType: String,
        uri: Uri,
        initialEntryVersion: Int
    ): CccdQrRetryResult = withContext(Dispatchers.IO) {
        if (documentType != "CCCD_FRONT" && documentType != "CCCD_BACK") {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "DOCUMENT_TYPE_INVALID",
                message = "Chỉ hỗ trợ tải lại ảnh CCCD mặt trước hoặc mặt sau."
            )
        }
        val prepared = prepareLocalAttachmentUri(documentType, uri)
        try {
            val localFile = File(prepared.localFilePath ?: "")
            val fileBytes = localFile.readBytes()
            val updatedVersion = uploadDocumentToEntry(
                entryId = entryId,
                initialEntryVersion = initialEntryVersion,
                documentType = documentType,
                fileBytes = fileBytes,
                mimeType = prepared.mimeType,
                idempotencyBaseKey = UUID.randomUUID().toString()
            )
            retryCccdQrExtraction(
                entryId = entryId,
                expectedEntryVersion = updatedVersion,
                applyBlankFields = true
            )
        } finally {
            deleteLocalAttachment(prepared.localFilePath)
        }
    }

    // =========================================================================
    // Worker Identity Phase 4 HTTP Client Methods
    // =========================================================================

    suspend fun lookupWorkerProfile(nationalId: String): WorkerProfileLookupResult = withContext(Dispatchers.IO) {
        val payload = DirectEntryContract.buildWorkerProfileLookupPayload(nationalId)
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles/lookup",
            bodyJson = payload,
            idempotencyKey = null,
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfileLookupResponse(json)
    }

    suspend fun createWorkerProfile(
        draft: NewWorkerEntryDraft,
        idempotencyKey: String
    ): WorkerProfileCreateResult = withContext(Dispatchers.IO) {
        val cleanKey = idempotencyKey.trim()
        if (!DirectEntryContract.isValidIdempotencyKey128(cleanKey)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ."
            )
        }
        val payload = DirectEntryContract.buildCreateWorkerProfilePayload(draft)
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles",
            bodyJson = payload,
            idempotencyKey = cleanKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfileCreateResponse(json)
    }

    suspend fun getWorkerProfile(
        workerId: String,
        includeRevisions: Boolean = false
    ): WorkerProfileSummary = withContext(Dispatchers.IO) {
        val cleanId = workerId.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_PROFILE_ID_REQUIRED",
                message = "Mã hồ sơ định danh người lao động không hợp lệ."
            )
        }
        val query = if (includeRevisions) "?include_revisions=true" else "?include_revisions=false"
        val json = httpClient.getJson(
            pathWithQuery = "/api/direct-entry/worker-profiles/$cleanId$query",
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfileDetailResponse(json)
    }

    suspend fun patchWorkerProfile(
        workerId: String,
        expectedVersion: Int,
        patch: JSONObject,
        idempotencyKey: String
    ): WorkerProfilePatchResult = withContext(Dispatchers.IO) {
        val cleanId = workerId.trim()
        val cleanKey = idempotencyKey.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_PROFILE_ID_REQUIRED",
                message = "Mã hồ sơ định danh người lao động không hợp lệ."
            )
        }
        if (expectedVersion < 1) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "VERSION_REQUIRED",
                message = "Thiếu phiên bản đối chiếu (expected_version)."
            )
        }
        if (!DirectEntryContract.isValidIdempotencyKey128(cleanKey)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ."
            )
        }
        val body = JSONObject()
            .put("expected_version", expectedVersion)
            .put("patch", patch)
        val json = httpClient.patchJson(
            path = "/api/direct-entry/worker-profiles/$cleanId",
            bodyJson = body,
            idempotencyKey = cleanKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfilePatchResponse(json)
    }

    suspend fun privilegedEditWorkerProfile(
        workerId: String,
        expectedVersion: Int,
        patch: JSONObject,
        reason: String,
        idempotencyKey: String
    ): WorkerProfilePrivilegedEditResult = withContext(Dispatchers.IO) {
        val cleanId = workerId.trim()
        val cleanKey = idempotencyKey.trim()
        val cleanReason = reason.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_PROFILE_ID_REQUIRED",
                message = "Mã hồ sơ định danh người lao động không hợp lệ."
            )
        }
        if (expectedVersion < 1) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "VERSION_REQUIRED",
                message = "Thiếu phiên bản đối chiếu (expected_version)."
            )
        }
        if (cleanReason.isEmpty() || cleanReason.length > 4000) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_EDIT_REASON_REQUIRED",
                message = "Bắt buộc nhập lý do chỉnh sửa định danh người lao động (1–4000 ký tự)."
            )
        }
        if (!DirectEntryContract.isValidIdempotencyKey128(cleanKey)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ."
            )
        }
        val body = JSONObject()
            .put("expected_version", expectedVersion)
            .put("patch", patch)
            .put("reason", cleanReason)
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles/$cleanId/privileged-edit",
            bodyJson = body,
            idempotencyKey = cleanKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfilePrivilegedEditResponse(json)
    }

    suspend fun attachWorkerToProject(
        workerId: String,
        draft: NewWorkerEntryDraft,
        idempotencyKey: String,
        submissionState: String = "SUBMITTED"
    ): WorkerAttachProjectResult = withContext(Dispatchers.IO) {
        val cleanId = workerId.trim()
        val cleanKey = idempotencyKey.trim()
        if (!DirectEntryContract.isUuid(cleanId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "WORKER_PROFILE_ID_REQUIRED",
                message = "Mã hồ sơ định danh người lao động không hợp lệ."
            )
        }
        if (!DirectEntryContract.isValidIdempotencyKey128(cleanKey)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ."
            )
        }
        val payload = DirectEntryContract.buildAttachProjectPayload(
            draft = draft,
            submissionState = submissionState
        )
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles/$cleanId/projects",
            bodyJson = payload,
            idempotencyKey = cleanKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseAttachProjectResponse(json)
    }

    suspend fun searchWorkerProfiles(
        query: String? = null,
        nationalId: String? = null,
        code: String? = null,
        onlyUnattached: Boolean = false,
        pageSize: Int = 25,
        offset: Int = 0
    ): WorkerProfileSearchPage = withContext(Dispatchers.IO) {
        val payload = DirectEntryContract.buildWorkerProfileSearchPayload(
            query = query,
            nationalId = nationalId,
            code = code,
            onlyUnattached = onlyUnattached,
            pageSize = pageSize,
            offset = offset
        )
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles/search",
            bodyJson = payload,
            idempotencyKey = null,
            requireOkTrue = true
        )
        DirectEntryContract.parseWorkerProfileSearchResponse(json)
    }

    suspend fun fetchTransferNotifications(
        includeResolved: Boolean = false,
        limit: Int = 30,
        clearSessionOn401: Boolean = false
    ): WorkerTransferNotificationsPage = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(1, 100)
        val path = "/api/direct-entry/worker-profiles/notifications?include_resolved=$includeResolved&limit=$safeLimit"
        val json = httpClient.getJson(
            pathWithQuery = path,
            requireOkTrue = true,
            clearSessionOn401 = clearSessionOn401
        )
        DirectEntryContract.parseTransferNotificationsResponse(json)
    }

    suspend fun markTransferNotificationRead(
        notificationId: String? = null,
        markAll: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val payload = DirectEntryContract.buildMarkTransferNotificationReadPayload(
            notificationId = notificationId,
            markAll = markAll
        )
        val json = httpClient.postJson(
            path = "/api/direct-entry/worker-profiles/notifications",
            bodyJson = payload,
            idempotencyKey = null,
            requireOkTrue = true
        )
        json.optInt("updated_count", 0).coerceAtLeast(0)
    }

    /**
     * PR #101 Home PM 1-tap decision on a Temporary Loan request.
     * Path param MUST be `targetEntryId` (the `TEMPORARY_LOAN` entry UUID, NOT `source_entry_id`!).
     * Strict JSON body `{ decision, note? }`; optional `Idempotency-Key` sent in HTTP header ONLY.
     */
    suspend fun submitTemporaryLoanDecision(
        targetEntryId: String,
        decision: String,
        note: String? = null,
        idempotencyKey: String? = null
    ): TemporaryLoanDecisionResult = withContext(Dispatchers.IO) {
        val cleanTargetId = targetEntryId.trim()
        if (!DirectEntryContract.isUuid(cleanTargetId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "LOAN_TARGET_ENTRY_INVALID",
                message = "Mã hồ sơ tăng cường không hợp lệ."
            )
        }
        val cleanKey = idempotencyKey?.trim()?.ifEmpty { null }
        if (cleanKey != null && !DirectEntryContract.isValidIdempotencyKey128(cleanKey)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ."
            )
        }
        val payload = DirectEntryContract.buildTemporaryLoanDecisionPayload(
            decision = decision,
            note = note
        )
        val json = httpClient.postJson(
            path = "/api/direct-entry/entries/$cleanTargetId/temporary-loan/decision",
            bodyJson = payload,
            idempotencyKey = cleanKey,
            requireOkTrue = true
        )
        DirectEntryContract.parseTemporaryLoanDecisionResponse(json)
    }

    suspend fun adminDeleteEpisode(
        entryId: String,
        expectedVersion: Int,
        reason: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): AdminDeleteEpisodeResult = withContext(Dispatchers.IO) {
        val cleanEntryId = entryId.trim()
        if (!DirectEntryContract.isUuid(cleanEntryId)) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ENTRY_ID_INVALID",
                message = "Mã hồ sơ người lao động không hợp lệ."
            )
        }
        val cleanReason = reason.trim()
        val intentSignature = "admin_delete_episode:$cleanEntryId:v$expectedVersion:$cleanReason"
        val effectiveKey = idempotencyKey.trim().takeIf { DirectEntryContract.isUuid(it) }
            ?: idempotencyStore.resolve(intentSignature)
        val payload = DirectEntryContract.buildAdminDeleteEpisodePayload(
            expectedVersion = expectedVersion,
            reason = cleanReason,
            idempotencyKey = effectiveKey
        )
        try {
            val json = httpClient.postJson(
                path = "/api/direct-entry/entries/$cleanEntryId/admin-delete",
                bodyJson = payload,
                idempotencyKey = effectiveKey,
                requireOkTrue = true
            )
            idempotencyStore.clear(intentSignature)
            DirectEntryContract.parseAdminDeleteEpisodeResponse(json, expectedEntryId = cleanEntryId)
        } catch (e: BackendApiException) {
            if (!idempotencyStore.shouldPreserveForRetry(e)) {
                idempotencyStore.clear(intentSignature)
            }
            throw e
        }
    }
}
