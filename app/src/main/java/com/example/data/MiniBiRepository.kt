package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import coil.ImageLoader
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale

private val Context.dataStore by preferencesDataStore(
    name = "mini_bi_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = CoroutineScope(Dispatchers.IO + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
)

enum class BackendFailureKind {
    NETWORK,
    INVALID_REQUEST,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    VALIDATION,
    RATE_LIMITED,
    SERVER_UNAVAILABLE,
    CONTRACT_INVALID
}

class BackendApiException(
    val kind: BackendFailureKind,
    val statusCode: Int?,
    val backendCode: String?,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

object ActorContractParser {
    private val UUID_REGEX = Regex(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE
    )
    private val LOGIN_HANDLE_ASCII_REGEX = Regex("^[A-Za-z0-9._-]+$")
    private val VALID_SCOPE_KINDS = setOf("own", "team", "all")
    val ALLOWED_WORKER_TABS = setOf("managed", "recruited", "team", "uploader", "all")

    /**
     * Returns true when [text] looks like a login handle / account code (e.g., "sampt.td" or "sampt.td@hrpartner.vn")
     * rather than a real Vietnamese full name (e.g., "Phạm Thái Sâm").
     */
    fun looksLikeLoginHandle(text: String, loginIdentifier: String? = null): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        val cleanLogin = loginIdentifier?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanLogin != null) {
            val localPart = cleanLogin.substringBefore('@').trim()
            if (trimmed.equals(cleanLogin, ignoreCase = true) ||
                (localPart.isNotEmpty() && trimmed.equals(localPart, ignoreCase = true))
            ) {
                return true
            }
        }
        if (trimmed.contains('@')) return true
        if (!trimmed.any { it.isWhitespace() } && LOGIN_HANDLE_ASCII_REGEX.matches(trimmed)) {
            return true
        }
        return false
    }

    /**
     * Forward-compatible fail-closed parser for `allowed_worker_tabs`.
     * Missing, null, non-array, non-string/untrimmed/blank element, or duplicate tab key -> `emptyList()`.
     * Unknown additive string tab keys from newer BE versions are safely filtered out while retaining known canonical tabs.
     */
    fun parseAllowedWorkerTabs(raw: Any?): List<String> {
        val arr = raw as? JSONArray ?: return emptyList()
        val result = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            if (arr.isNull(i)) return emptyList()
            val elem = arr.opt(i) as? String ?: return emptyList()
            val trimmed = elem.trim()
            if (trimmed.isEmpty() || trimmed != elem) {
                return emptyList()
            }
            if (!seen.add(trimmed)) {
                return emptyList()
            }
            if (trimmed in ALLOWED_WORKER_TABS) {
                result.add(trimmed)
            }
        }
        return result
    }

    fun sanitizeAllowedWorkerTabs(tabs: List<String>): List<String> {
        if (tabs.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        for (elem in tabs) {
            val trimmed = elem.trim()
            if (trimmed.isEmpty() || trimmed != elem) {
                return emptyList()
            }
            if (!seen.add(trimmed)) {
                return emptyList()
            }
            if (trimmed in ALLOWED_WORKER_TABS) {
                result.add(trimmed)
            }
        }
        return result
    }

    /**
     * Parses `/api/direct-entry/session` response and verifies `app_user_id` matches `expectedAppUserId`
     * before returning canonical `allowed_worker_tabs`. Any mismatch or contract violation fails closed to `emptyList()`.
     */
    fun parseDirectEntrySessionAllowedWorkerTabs(
        json: JSONObject,
        expectedAppUserId: String
    ): List<String> {
        val cleanExpectedId = expectedAppUserId.trim()
        if (!UUID_REGEX.matches(cleanExpectedId)) return emptyList()
        if (!json.optBoolean("ok", false)) return emptyList()

        val container = json.optJSONObject("actor")
            ?: json.optJSONObject("session")
            ?: json.optJSONObject("data")
            ?: json

        val sessionUserId = container.optString("app_user_id", "").trim()
            .ifEmpty { json.optString("app_user_id", "").trim() }
        if (!UUID_REGEX.matches(sessionUserId) || !sessionUserId.equals(cleanExpectedId, ignoreCase = true)) {
            return emptyList()
        }

        val rawTabs = when {
            container.has("allowed_worker_tabs") && !container.isNull("allowed_worker_tabs") ->
                container.opt("allowed_worker_tabs")
            json.has("allowed_worker_tabs") && !json.isNull("allowed_worker_tabs") ->
                json.opt("allowed_worker_tabs")
            else -> null
        }
        return parseAllowedWorkerTabs(rawTabs)
    }

    /**
     * Parses optional `capabilities` from `/api/direct-entry/session` when `app_user_id` matches `expectedAppUserId`.
     */
    fun parseDirectEntrySessionCapabilities(
        json: JSONObject,
        expectedAppUserId: String
    ): List<String> {
        val cleanExpectedId = expectedAppUserId.trim()
        if (!UUID_REGEX.matches(cleanExpectedId)) return emptyList()
        if (!json.optBoolean("ok", false)) return emptyList()

        val container = json.optJSONObject("actor")
            ?: json.optJSONObject("session")
            ?: json.optJSONObject("data")
            ?: json

        val sessionUserId = container.optString("app_user_id", "").trim()
            .ifEmpty { json.optString("app_user_id", "").trim() }
        if (!UUID_REGEX.matches(sessionUserId) || !sessionUserId.equals(cleanExpectedId, ignoreCase = true)) {
            return emptyList()
        }

        val rawCaps = when {
            container.has("capabilities") && !container.isNull("capabilities") ->
                container.optJSONArray("capabilities")
            json.has("capabilities") && !json.isNull("capabilities") ->
                json.optJSONArray("capabilities")
            else -> null
        } ?: return emptyList()

        val result = mutableListOf<String>()
        for (i in 0 until rawCaps.length()) {
            if (rawCaps.isNull(i)) continue
            val elem = (rawCaps.opt(i) as? String)?.trim().orEmpty()
            if (elem.isNotEmpty()) {
                result.add(elem)
            }
        }
        return result.distinct()
    }

    fun parseEffectiveReportReviewScopes(rawScopes: Any?): List<String> {
        val arr = rawScopes as? JSONArray ?: return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            if (arr.isNull(i)) continue
            val token = when (val elem = arr.opt(i)) {
                is String -> elem.trim()
                is JSONObject -> {
                    val scopeKind = elem.optString("scope_kind", "")
                        .ifBlank { elem.optString("kind", "") }
                        .trim()
                    val ref = elem.optString("scope_id", "")
                        .ifBlank { elem.optString("reference", "") }
                        .ifBlank { elem.optString("team_id", "") }
                        .ifBlank { elem.optString("department_id", "") }
                        .trim()
                    when {
                        scopeKind.isNotEmpty() && ref.isNotEmpty() -> "$scopeKind:$ref"
                        ref.isNotEmpty() -> ref
                        scopeKind.isNotEmpty() -> scopeKind
                        else -> ""
                    }
                }
                else -> ""
            }
            if (token.isNotEmpty()) {
                result.add(token)
            }
        }
        return result.distinct()
    }

    fun parseDirectEntrySessionEffectiveReportReviewScopes(
        json: JSONObject,
        expectedAppUserId: String
    ): List<String> {
        val cleanExpectedId = expectedAppUserId.trim()
        if (!UUID_REGEX.matches(cleanExpectedId)) return emptyList()
        if (!json.optBoolean("ok", false)) return emptyList()

        val container = json.optJSONObject("actor")
            ?: json.optJSONObject("session")
            ?: json.optJSONObject("data")
            ?: json

        val sessionUserId = container.optString("app_user_id", "").trim()
            .ifEmpty { json.optString("app_user_id", "").trim() }
        if (!UUID_REGEX.matches(sessionUserId) || !sessionUserId.equals(cleanExpectedId, ignoreCase = true)) {
            return emptyList()
        }

        val rawReviewScopes = when {
            container.has("effective_report_review_scopes") && !container.isNull("effective_report_review_scopes") ->
                container.opt("effective_report_review_scopes")
            json.has("effective_report_review_scopes") && !json.isNull("effective_report_review_scopes") ->
                json.opt("effective_report_review_scopes")
            else -> null
        }
        return parseEffectiveReportReviewScopes(rawReviewScopes)
    }

    fun parseDirectEntrySessionCanManageWorkerReviewHolds(
        json: JSONObject,
        expectedAppUserId: String
    ): Boolean {
        val cleanExpectedId = expectedAppUserId.trim()
        if (!UUID_REGEX.matches(cleanExpectedId)) return false
        if (!json.optBoolean("ok", false)) return false

        val container = json.optJSONObject("actor")
            ?: json.optJSONObject("session")
            ?: json.optJSONObject("data")
            ?: json

        val sessionUserId = container.optString("app_user_id", "").trim()
            .ifEmpty { json.optString("app_user_id", "").trim() }
        if (!UUID_REGEX.matches(sessionUserId) || !sessionUserId.equals(cleanExpectedId, ignoreCase = true)) {
            return false
        }

        return when {
            container.has("can_manage_worker_review_holds") && !container.isNull("can_manage_worker_review_holds") ->
                container.optBoolean("can_manage_worker_review_holds", false)
            json.has("can_manage_worker_review_holds") && !json.isNull("can_manage_worker_review_holds") ->
                json.optBoolean("can_manage_worker_review_holds", false)
            else -> false
        }
    }

    fun parseEnvelopeActor(json: JSONObject, displayIdentifier: String? = null): AppActor {
        if (!json.optBoolean("ok", false)) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = json.optString("code").ifBlank { "CONTRACT_INVALID" },
                message = "Máy chủ trả trạng thái không hợp lệ."
            )
        }
        val actorObj = json.optJSONObject("actor") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "ACTOR_MISSING",
            message = "Thiếu thông tin phiên người dùng từ máy chủ."
        )
        return parseActorObject(actorObj, displayIdentifier)
    }

    fun parseEnvelopeActor(bodyStr: String, displayIdentifier: String? = null): AppActor {
        val json = try {
            JSONObject(bodyStr)
        } catch (e: Exception) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "CONTRACT_INVALID",
                message = "Phản hồi máy chủ không đúng định dạng JSON.",
                cause = e
            )
        }
        return parseEnvelopeActor(json, displayIdentifier)
    }

    fun parseActorObject(actorObj: JSONObject, displayIdentifier: String? = null): AppActor {
        val appUserId = actorObj.optString("app_user_id", "").trim()
        if (!UUID_REGEX.matches(appUserId)) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "ACTOR_ID_INVALID",
                message = "Mã định danh tài khoản từ máy chủ không hợp lệ."
            )
        }
        val displayName = actorObj.optString("display_name", "").trim()
        if (displayName.isBlank()) {
            throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "DISPLAY_NAME_INVALID",
                message = "Thiếu tên hiển thị từ máy chủ."
            )
        }

        val capArr = actorObj.optJSONArray("capabilities") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "CAPABILITIES_MISSING",
            message = "Thiếu danh sách quyền hạn từ máy chủ."
        )
        val capabilities = mutableListOf<String>()
        for (i in 0 until capArr.length()) {
            val item = capArr.optString(i, "").trim()
            if (item.isBlank()) {
                throw BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = 200,
                    backendCode = "CAPABILITY_INVALID",
                    message = "Quyền hạn trả về không hợp lệ."
                )
            }
            capabilities.add(item)
        }

        val scopesArr = actorObj.optJSONArray("scopes") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "SCOPES_MISSING",
            message = "Thiếu phạm vi dữ liệu từ máy chủ."
        )
        val scopes = mutableListOf<ActorScope>()
        for (i in 0 until scopesArr.length()) {
            val sObj = scopesArr.optJSONObject(i) ?: throw BackendApiException(
                kind = BackendFailureKind.CONTRACT_INVALID,
                statusCode = 200,
                backendCode = "SCOPE_INVALID",
                message = "Phạm vi dữ liệu không hợp lệ."
            )
            val kind = sObj.optString("kind", "").trim()
            val reference = sObj.optString("reference", "").trim()
            val validFrom = sObj.optString("valid_from", "").trim()
            val validTo = if (sObj.isNull("valid_to")) {
                null
            } else {
                sObj.optString("valid_to", "").trim().ifBlank { null }
            }
            if (kind !in VALID_SCOPE_KINDS || validFrom.isBlank()) {
                throw BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = 200,
                    backendCode = "SCOPE_INVALID",
                    message = "Phạm vi dữ liệu từ máy chủ không hợp lệ."
                )
            }
            scopes.add(
                ActorScope(
                    kind = kind,
                    reference = reference,
                    validFrom = validFrom,
                    validTo = validTo
                )
            )
        }

        val suggestion = if (!actorObj.has("self_recruiter_suggestion") || actorObj.isNull("self_recruiter_suggestion")) {
            null
        } else {
            actorObj.optString("self_recruiter_suggestion", "").trim().ifBlank { null }
        }

        val allowedWorkerTabs = if (actorObj.has("allowed_worker_tabs") && !actorObj.isNull("allowed_worker_tabs")) {
            parseAllowedWorkerTabs(actorObj.opt("allowed_worker_tabs"))
        } else {
            emptyList()
        }

        val effectiveReviewScopes = if (
            actorObj.has("effective_report_review_scopes") &&
            !actorObj.isNull("effective_report_review_scopes")
        ) {
            parseEffectiveReportReviewScopes(actorObj.opt("effective_report_review_scopes"))
        } else {
            emptyList()
        }

        val partnerAccountObj = actorObj.optJSONObject("partner_account")
        val partnerAccount = if (partnerAccountObj != null) {
            PartnerAccount(
                partnerKind = partnerAccountObj.optString("partner_kind", "").trim(),
                partnerCode = partnerAccountObj.optString("partner_code", "").trim(),
                accountState = partnerAccountObj.optString("account_state", "").trim(),
                mustChangePassword = partnerAccountObj.optBoolean("must_change_password", false)
            )
        } else {
            null
        }

        val canManageWorkerReviewHolds = if (
            actorObj.has("can_manage_worker_review_holds") &&
            !actorObj.isNull("can_manage_worker_review_holds")
        ) {
            actorObj.optBoolean("can_manage_worker_review_holds", false)
        } else {
            false
        }

        return AppActor(
            appUserId = appUserId,
            displayName = displayName,
            capabilities = capabilities,
            scopes = scopes,
            selfRecruiterSuggestion = suggestion,
            displayIdentifier = displayIdentifier?.trim()?.ifBlank { null },
            allowedWorkerTabs = allowedWorkerTabs,
            effectiveReportReviewScopes = effectiveReviewScopes,
            partnerAccount = partnerAccount,
            canManageWorkerReviewHolds = canManageWorkerReviewHolds
        )
    }

    fun serializeActor(actor: AppActor): String {
        val obj = JSONObject().apply {
            put("app_user_id", actor.appUserId)
            put("display_name", actor.displayName)
            put("capabilities", JSONArray(actor.capabilities))
            put(
                "scopes",
                JSONArray().apply {
                    actor.scopes.forEach { scope ->
                        put(
                            JSONObject().apply {
                                put("kind", scope.kind)
                                put("reference", scope.reference)
                                put("valid_from", scope.validFrom)
                                put("valid_to", scope.validTo ?: JSONObject.NULL)
                            }
                        )
                    }
                }
            )
            put("self_recruiter_suggestion", actor.selfRecruiterSuggestion ?: JSONObject.NULL)
            put("allowed_worker_tabs", JSONArray(actor.safeAllowedWorkerTabs))
            put("effective_report_review_scopes", JSONArray(actor.effectiveReportReviewScopes))
            put("can_manage_worker_review_holds", actor.canManageWorkerReviewHolds)
            if (!actor.displayIdentifier.isNullOrBlank()) {
                put("display_identifier", actor.displayIdentifier)
            }
            actor.partnerAccount?.let { pa ->
                put(
                    "partner_account",
                    JSONObject().apply {
                        put("partner_kind", pa.partnerKind)
                        put("partner_code", pa.partnerCode)
                        put("account_state", pa.accountState)
                        put("must_change_password", pa.mustChangePassword)
                    }
                )
            }
        }
        return obj.toString()
    }
}

/**
 * Encrypted local persistence for Direct Entry drafts and sticky per-step `Idempotency-Key`s.
 * Scoped by `(appUserId, serverBaseUrl)` so drafts survive offline/OS kill without ever leaking
 * across user switches or logging plaintext PII.
 */
class EncryptedDirectEntryDraftStore(
    private val storageFile: File,
    private val cipher: CookieCipher = AndroidKeystoreAesGcmCipher()
) {
    private val lock = Any()

    fun saveDrafts(appUserId: String, serverBaseUrl: String, drafts: List<NewWorkerEntryDraft>) {
        synchronized(lock) {
            val cleanUser = appUserId.trim().lowercase(Locale.ROOT)
            val cleanHost = serverBaseUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
            if (cleanUser.isEmpty() || drafts.isEmpty() || drafts.none { it.isStarted }) {
                runCatching { storageFile.delete() }
                return
            }
            val root = JSONObject().apply {
                put("version", 1)
                put("app_user_id", cleanUser)
                put("server_url", cleanHost)
                put("rows", JSONArray().apply {
                    drafts.forEach { put(serializeDraft(it)) }
                })
            }
            runCatching {
                storageFile.parentFile?.mkdirs()
                val encrypted = cipher.encrypt(root.toString().toByteArray(Charsets.UTF_8))
                val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
                tmp.writeBytes(encrypted)
                if (!tmp.renameTo(storageFile)) {
                    storageFile.writeBytes(encrypted)
                    tmp.delete()
                }
            }
        }
    }

    fun loadDrafts(appUserId: String, serverBaseUrl: String): List<NewWorkerEntryDraft> {
        synchronized(lock) {
            if (!storageFile.exists() || !storageFile.isFile || storageFile.length() <= 0L) {
                return emptyList()
            }
            val cleanUser = appUserId.trim().lowercase(Locale.ROOT)
            val cleanHost = serverBaseUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
            return runCatching {
                val plain = cipher.decrypt(storageFile.readBytes()).toString(Charsets.UTF_8)
                val root = JSONObject(plain)
                if (root.optString("app_user_id", "").trim().lowercase(Locale.ROOT) != cleanUser) {
                    return emptyList()
                }
                val savedHost = root.optString("server_url", "").trim().trimEnd('/').lowercase(Locale.ROOT)
                if (savedHost.isNotEmpty() && cleanHost.isNotEmpty() && savedHost != cleanHost) {
                    return emptyList()
                }
                val arr = root.optJSONArray("rows") ?: return emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        deserializeDraft(obj)?.let { add(it) }
                    }
                }
            }.getOrElse {
                runCatching { storageFile.delete() }
                emptyList()
            }
        }
    }

    fun clearAll() {
        synchronized(lock) {
            runCatching { storageFile.delete() }
        }
    }

    private fun serializeStage(stage: StagedDocumentRef?): Any {
        if (stage == null) return JSONObject.NULL
        return JSONObject().apply {
            put("stage_id", stage.stageId)
            put("document_type", stage.documentType)
            put("file_name", stage.fileName)
            put("mime_type", stage.mimeType)
            put("size_bytes", stage.sizeBytes)
            put("local_file_path", stage.localFilePath ?: JSONObject.NULL)
            put("page_count", stage.pageCount)
            put("source_image_paths", JSONArray(stage.sourceImagePaths))
        }
    }

    private fun deserializeStage(obj: JSONObject?): StagedDocumentRef? {
        if (obj == null) return null
        val localPath = if (obj.isNull("local_file_path")) null else obj.optString("local_file_path", "").ifBlank { null }
        val stageId = obj.optString("stage_id", "")
        if (stageId.isBlank() && (localPath == null || !File(localPath).exists())) {
            return null
        }
        val pathsArr = obj.optJSONArray("source_image_paths")
        val paths = buildList {
            if (pathsArr != null) {
                for (i in 0 until pathsArr.length()) {
                    val p = pathsArr.optString(i, "").trim()
                    if (p.isNotEmpty()) add(p)
                }
            }
        }
        return StagedDocumentRef(
            stageId = stageId,
            documentType = obj.optString("document_type", ""),
            fileName = obj.optString("file_name", ""),
            mimeType = obj.optString("mime_type", ""),
            sizeBytes = obj.optLong("size_bytes", 0L),
            localFilePath = localPath,
            pageCount = obj.optInt("page_count", 1).coerceAtLeast(1),
            sourceImagePaths = paths
        )
    }

    private fun serializeDraft(d: NewWorkerEntryDraft): JSONObject = JSONObject().apply {
        put("local_id", d.localId)
        put("project_id", d.projectId)
        put("project_display", d.projectDisplay)
        put("provider_type", d.providerType)
        put("recruiter_id", d.recruiterId)
        put("recruiter_display", d.recruiterDisplay)
        put("labor_type_key", d.laborTypeKey)
        put("labor_type_display", d.laborTypeDisplay)
        put("first_work_date_ui", d.firstWorkDateUi)
        put("employment_status_ui", d.employmentStatusUi)
        put("full_name", d.fullName)
        put("gender_ui", d.genderUi)
        put("phone", d.phone)
        put("cccd", d.cccd)
        put("cccd_issue_place", d.cccdIssuePlace)
        put("portrait_stage", serializeStage(d.portraitStage))
        put("cccd_front_stage", serializeStage(d.cccdFrontStage))
        put("cccd_back_stage", serializeStage(d.cccdBackStage))
        put("contract_stage", serializeStage(d.contractStage))
        put("bank_qr_stage", serializeStage(d.bankQrStage))
        put("bank_account_number", d.bankAccountNumber)
        put("bank_account_holder", d.bankAccountHolder)
        put("bank_name", d.bankName)
        put("note", d.note)
        put("birth_date_ui", d.birthDateUi)
        put("cccd_issue_date_ui", d.cccdIssueDateUi)
        put("address", d.address)
        put("is_expanded", d.isExpanded)
        put("show_optional_section", d.showOptionalSection)
        put("source_mode", d.sourceMode?.name ?: JSONObject.NULL)
        put("collaborator_id", d.collaboratorId)
        put("collaborator_display_name", d.collaboratorDisplayName)
        val persistedLookup = if (d.lookupState == WorkerLookupState.LOADING) WorkerLookupState.IDLE else d.lookupState
        put("lookup_state", persistedLookup.name)
        put("lookup_message", d.lookupMessage ?: JSONObject.NULL)
        put("lookup_cccd_ref", d.lookupCccdRef ?: JSONObject.NULL)
        put("lookup_national_id_masked", d.lookupNationalIdMasked ?: JSONObject.NULL)
        put("worker_id", d.workerId ?: JSONObject.NULL)
        put("worker_code", d.workerCode ?: JSONObject.NULL)
        put("worker_profile_version", d.workerProfileVersion ?: JSONObject.NULL)
        put("cccd_locked", d.cccdLocked)
        put("editing_existing_personal_info", d.editingExistingPersonalInfo)
        put("lookup_can_intake_edit", d.lookupCanIntakeEdit)
        put("lookup_pii_redacted", d.lookupPiiRedacted)
        put("lookup_baseline_full_name", d.lookupBaselineFullName ?: JSONObject.NULL)
        put("lookup_baseline_gender_ui", d.lookupBaselineGenderUi ?: JSONObject.NULL)
        put("lookup_baseline_birth_date_ui", d.lookupBaselineBirthDateUi ?: JSONObject.NULL)
        put("lookup_baseline_phone", d.lookupBaselinePhone ?: JSONObject.NULL)
        put("lookup_phone_masked", d.lookupPhoneMasked)
        put("lookup_masked_phone_display", d.lookupMaskedPhoneDisplay ?: JSONObject.NULL)
        put("lookup_baseline_address", d.lookupBaselineAddress ?: JSONObject.NULL)
        put("lookup_baseline_issue_date_ui", d.lookupBaselineIssueDateUi ?: JSONObject.NULL)
        put("lookup_baseline_issue_place", d.lookupBaselineIssuePlace ?: JSONObject.NULL)
        put("assignment_kind", d.assignmentKind)
        put("loan_home_entry_id", d.loanHomeEntryId ?: JSONObject.NULL)
        put("allow_without_national_id", d.allowWithoutNationalId)
        put("is_borrowed_id", d.isBorrowedId)
        put("borrowed_holder_full_name", d.borrowedHolderFullName)
        put("borrowed_holder_cccd", d.borrowedHolderCccd)
        put("create_idempotency_key", d.createIdempotencyKey ?: JSONObject.NULL)
        put("patch_idempotency_key", d.patchIdempotencyKey ?: JSONObject.NULL)
        put("attach_idempotency_key", d.attachIdempotencyKey ?: JSONObject.NULL)
        put("create_payload_fingerprint", d.createPayloadFingerprint ?: JSONObject.NULL)
        put("patch_payload_fingerprint", d.patchPayloadFingerprint ?: JSONObject.NULL)
        put("attach_payload_fingerprint", d.attachPayloadFingerprint ?: JSONObject.NULL)
    }

    private fun deserializeDraft(obj: JSONObject): NewWorkerEntryDraft? {
        val localId = obj.optString("local_id", "").trim()
        if (localId.isEmpty()) return null
        fun optNullStr(key: String): String? = if (obj.isNull(key)) null else obj.optString(key, "").ifBlank { null }
        val sourceMode = optNullStr("source_mode")?.let { raw ->
            runCatching { WorkerSourceMode.valueOf(raw) }.getOrNull()
        }
        val lookupState = optNullStr("lookup_state")?.let { raw ->
            runCatching { WorkerLookupState.valueOf(raw) }.getOrNull()
        } ?: WorkerLookupState.IDLE
        val versionVal = if (obj.has("worker_profile_version") && !obj.isNull("worker_profile_version")) {
            obj.optInt("worker_profile_version", 0).takeIf { it > 0 }
        } else null
        val lookupCanIntakeEdit = obj.optBoolean("lookup_can_intake_edit", true)
        val lookupPiiRedacted = obj.optBoolean("lookup_pii_redacted", false)
        return NewWorkerEntryDraft(
            localId = localId,
            projectId = obj.optString("project_id", ""),
            projectDisplay = obj.optString("project_display", ""),
            providerType = obj.optString("provider_type", ""),
            recruiterId = obj.optString("recruiter_id", ""),
            recruiterDisplay = obj.optString("recruiter_display", ""),
            laborTypeKey = obj.optString("labor_type_key", ""),
            laborTypeDisplay = obj.optString("labor_type_display", ""),
            firstWorkDateUi = obj.optString("first_work_date_ui", ""),
            employmentStatusUi = obj.optString("employment_status_ui", "Đang làm"),
            fullName = obj.optString("full_name", ""),
            genderUi = obj.optString("gender_ui", ""),
            phone = obj.optString("phone", ""),
            cccd = obj.optString("cccd", ""),
            cccdIssuePlace = obj.optString("cccd_issue_place", ""),
            portraitStage = deserializeStage(obj.optJSONObject("portrait_stage")),
            cccdFrontStage = deserializeStage(obj.optJSONObject("cccd_front_stage")),
            cccdBackStage = deserializeStage(obj.optJSONObject("cccd_back_stage")),
            contractStage = deserializeStage(obj.optJSONObject("contract_stage")),
            bankQrStage = deserializeStage(obj.optJSONObject("bank_qr_stage")),
            bankAccountNumber = obj.optString("bank_account_number", ""),
            bankAccountHolder = obj.optString("bank_account_holder", ""),
            bankName = obj.optString("bank_name", ""),
            note = obj.optString("note", ""),
            birthDateUi = obj.optString("birth_date_ui", ""),
            cccdIssueDateUi = obj.optString("cccd_issue_date_ui", ""),
            address = obj.optString("address", ""),
            isExpanded = obj.optBoolean("is_expanded", true),
            showOptionalSection = obj.optBoolean("show_optional_section", false),
            sourceMode = sourceMode,
            collaboratorId = obj.optString("collaborator_id", ""),
            collaboratorDisplayName = obj.optString("collaborator_display_name", ""),
            lookupState = lookupState,
            lookupMessage = optNullStr("lookup_message"),
            lookupCccdRef = optNullStr("lookup_cccd_ref"),
            lookupNationalIdMasked = optNullStr("lookup_national_id_masked"),
            workerId = optNullStr("worker_id"),
            workerCode = optNullStr("worker_code"),
            workerProfileVersion = versionVal,
            cccdLocked = obj.optBoolean("cccd_locked", false),
            editingExistingPersonalInfo = obj.optBoolean("editing_existing_personal_info", false) && lookupCanIntakeEdit,
            lookupCanIntakeEdit = lookupCanIntakeEdit,
            lookupPiiRedacted = lookupPiiRedacted,
            lookupBaselineFullName = optNullStr("lookup_baseline_full_name"),
            lookupBaselineGenderUi = optNullStr("lookup_baseline_gender_ui"),
            lookupBaselineBirthDateUi = optNullStr("lookup_baseline_birth_date_ui"),
            lookupBaselinePhone = optNullStr("lookup_baseline_phone"),
            lookupPhoneMasked = obj.optBoolean("lookup_phone_masked", false),
            lookupMaskedPhoneDisplay = optNullStr("lookup_masked_phone_display"),
            lookupBaselineAddress = optNullStr("lookup_baseline_address"),
            lookupBaselineIssueDateUi = optNullStr("lookup_baseline_issue_date_ui"),
            lookupBaselineIssuePlace = optNullStr("lookup_baseline_issue_place"),
            assignmentKind = optNullStr("assignment_kind") ?: "STANDARD",
            loanHomeEntryId = optNullStr("loan_home_entry_id"),
            allowWithoutNationalId = obj.optBoolean("allow_without_national_id", false),
            isBorrowedId = obj.optBoolean("is_borrowed_id", false),
            borrowedHolderFullName = if (obj.optBoolean("is_borrowed_id", false)) {
                obj.optString("borrowed_holder_full_name", "")
            } else {
                ""
            },
            borrowedHolderCccd = if (obj.optBoolean("is_borrowed_id", false)) {
                obj.optString("borrowed_holder_cccd", "")
            } else {
                ""
            },
            createIdempotencyKey = optNullStr("create_idempotency_key"),
            patchIdempotencyKey = optNullStr("patch_idempotency_key"),
            attachIdempotencyKey = optNullStr("attach_idempotency_key"),
            createPayloadFingerprint = optNullStr("create_payload_fingerprint"),
            patchPayloadFingerprint = optNullStr("patch_payload_fingerprint"),
            attachPayloadFingerprint = optNullStr("attach_payload_fingerprint")
        )
    }
}

class MiniBiRepository(
    private val context: Context,
    database: MiniBiDatabase = MiniBiDatabase.getInstance(context),
    private val defaultServerUrl: String = BuildConfig.DEFAULT_SERVER_URL,
    private val allowDebugUrlOverride: Boolean = false,
    cookieStorageFile: File = File(context.noBackupFilesDir, "session_cookies.enc"),
    timeAnchorStorageFile: File = File(context.noBackupFilesDir, "attendance_time_anchor.enc"),
    savedCredentialsStorageFile: File = File(context.noBackupFilesDir, "saved_login_accounts.enc"),
    directEntryDraftsStorageFile: File = File(context.noBackupFilesDir, "direct_entry_drafts.enc"),
    preferencesStorageFile: File? = null,
    cookieCipher: CookieCipher = AndroidKeystoreAesGcmCipher(),
    nowMillis: () -> Long = { System.currentTimeMillis() },
    pushDeviceStateStorageFile: File? = null,
    fcmTokenProvider: suspend () -> String? = { PushDeviceSyncManager.fetchFirebaseMessagingTokenSafely(context) }
) {

    internal val dao = database.miniBiDao()

    private val customDataStoreScope: CoroutineScope? = if (preferencesStorageFile != null) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> })
    } else {
        null
    }

    private val prefsDataStore: DataStore<Preferences> =
        if (preferencesStorageFile != null && customDataStoreScope != null) {
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = customDataStoreScope,
                produceFile = { preferencesStorageFile }
            )
        } else {
            context.dataStore
        }

    private val safePrefsFlow: Flow<Preferences> = prefsDataStore.data.catch { err ->
        if (err is CancellationException) throw err
        emit(emptyPreferences())
    }

    companion object {
        private val KEY_DISPLAY_IDENTIFIER = stringPreferencesKey("display_identifier_hint")
        private val KEY_DEBUG_SERVER_URL = stringPreferencesKey("debug_server_url")
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")

        internal fun resolvedFullNamePrefKey(appUserId: String): Preferences.Key<String> =
            stringPreferencesKey("resolved_full_name_${appUserId.trim().lowercase(Locale.ROOT)}")

        @Volatile
        private var sharedInstance: MiniBiRepository? = null

        @Volatile
        internal var testSharedInstanceOverride: MiniBiRepository? = null

        fun getSharedInstance(context: Context): MiniBiRepository {
            testSharedInstanceOverride?.let { return it }
            val existing = sharedInstance
            if (existing != null) return existing
            return synchronized(this) {
                testSharedInstanceOverride
                    ?: sharedInstance
                    ?: MiniBiRepository(context.applicationContext).also { sharedInstance = it }
            }
        }

        fun computeSha256HexStrict(file: File): String {
            if (!file.exists() || !file.isFile || file.length() <= 0L) {
                throw IOException("Tệp hình ảnh không tồn tại hoặc rỗng.")
            }
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { fis ->
                val buffer = ByteArray(8192)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }

    val cookieJar = EncryptedPersistentCookieJar(
        storageFile = cookieStorageFile,
        cipher = cookieCipher,
        nowMillis = nowMillis
    )

    val savedCredentialsStore = SavedCredentialsStore(
        storageFile = savedCredentialsStorageFile,
        cipher = cookieCipher,
        nowMillis = nowMillis
    )

    val directEntryDraftStore = EncryptedDirectEntryDraftStore(
        storageFile = directEntryDraftsStorageFile,
        cipher = cookieCipher
    )

    private val _savedAccounts = MutableStateFlow(savedCredentialsStore.loadAll())
    val savedAccountsFlow: StateFlow<List<SavedLoginAccount>> = _savedAccounts.asStateFlow()

    internal val httpClient = BackendHttpClient(
        cookieJar = cookieJar,
        baseUrlProvider = { resolveEffectiveServerUrl() },
        allowCleartextHttp = allowDebugUrlOverride,
        onUnauthorizedResponse = { clearLocalSessionAndCache() }
    )

    val directEntryService = DirectEntryService(
        context = context,
        httpClient = httpClient,
        dao = dao
    )

    val workReportsAndReportingService = WorkReportsAndReportingService(
        httpClient = httpClient,
        dao = dao,
        onResolvedAssigneeDisplayName = { userId, fullName ->
            updateResolvedActorDisplayName(userId, fullName)
        }
    )

    val leaveService = LeaveService(
        httpClient = httpClient
    )

    val attendanceExplanationService = AttendanceExplanationService(
        httpClient = httpClient
    )

    val salaryAdvanceService = SalaryAdvanceService(
        httpClient = httpClient
    )

    val recruitmentPostService = RecruitmentPostService(
        httpClient = httpClient
    )

    val hrpBulletinService = HrpBulletinService(
        httpClient = httpClient
    )

    val partnerPortalService = PartnerPortalService(
        httpClient = httpClient
    )

    val homeAndProfileService = HomeAndProfileService(
        httpClient = httpClient
    )

    val assetHoldingsService = AssetHoldingsService(
        httpClient = httpClient
    )

    val crmService = CrmService(
        httpClient = httpClient
    )

    val crmInboxService = CrmInboxService(
        httpClient = httpClient
    )

    val pushDeviceService = PushDeviceService(
        httpClient = httpClient
    )

    private val resolvedPushDeviceStateFile: File = pushDeviceStateStorageFile
        ?: preferencesStorageFile?.let { File(it.parentFile, "push_state_${it.nameWithoutExtension}.enc") }
        ?: if (cookieStorageFile.parentFile != context.noBackupFilesDir) {
            File(cookieStorageFile.parentFile, "push_state_${cookieStorageFile.nameWithoutExtension}.enc")
        } else {
            File(context.noBackupFilesDir, "push_device_state.enc")
        }

    val pushDeviceStateStore = PushDeviceStateStore(
        storageFile = resolvedPushDeviceStateFile,
        cipher = cookieCipher
    )

    internal val defaultServerBaseUrlSnapshot: String
        get() = defaultServerUrl.trim().trimEnd('/')

    val crmInboxLocalReadStore = CrmInboxLocalReadStore(
        prefs = context.getSharedPreferences(
            preferencesStorageFile?.let { "crm_inbox_read_${it.nameWithoutExtension}" } ?: "mini_bi_crm_inbox_read",
            Context.MODE_PRIVATE
        )
    )

    val attendanceTimeAnchorManager = AttendanceTimeAnchorManager(
        context = context,
        httpClient = httpClient,
        storageFile = timeAnchorStorageFile,
        cipher = cookieCipher,
        deviceWallClockMs = nowMillis
    )

    val attendanceOutboxService = AttendanceOutboxService(
        context = context,
        httpClient = httpClient,
        dao = dao,
        timeAnchorManager = attendanceTimeAnchorManager,
        onResolvedEmployeeDisplayName = { userId, fullName ->
            updateResolvedActorDisplayName(userId, fullName)
        }
    )

    val imageLoader: ImageLoader by lazy {
        httpClient.createImageLoader(context)
    }

    private val _activeActor = MutableStateFlow<AppActor?>(null)
    val currentActorFlow: StateFlow<AppActor?> = _activeActor.asStateFlow()

    val pushDeviceSyncManager = PushDeviceSyncManager(
        context = context,
        stateStore = pushDeviceStateStore,
        pushDeviceService = pushDeviceService,
        serverUrlProvider = { resolveEffectiveServerUrl() },
        activeActorProvider = { _activeActor.value },
        hasStoredCookiesProvider = { url -> hasStoredSessionCookies(url) },
        fcmTokenProvider = fcmTokenProvider
    )

    fun hasStoredSessionCookies(serverBaseUrl: String): Boolean {
        val parsed = serverBaseUrl.trim().toHttpUrlOrNull() ?: return false
        return cookieJar.loadForRequest(parsed).isNotEmpty()
    }

    @androidx.annotation.VisibleForTesting
    internal fun seedLegacyPartnerActorForTest(actor: AppActor) {
        _activeActor.value = actor
    }
    private val authSessionEpoch = java.util.concurrent.atomic.AtomicLong(0L)

    private data class InFlightBootstrap(
        val epoch: Long,
        val deferred: Deferred<Result<AppActor>>,
        val shouldScheduleOutbox: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(false),
        val outboxScheduled: java.util.concurrent.atomic.AtomicBoolean = java.util.concurrent.atomic.AtomicBoolean(false)
    )

    private val bootstrapSingleFlightLock = Any()
    private val bootstrapScope = CoroutineScope(
        Dispatchers.IO + SupervisorJob() + CoroutineExceptionHandler { _, _ -> }
    )
    private var inFlightBootstrap: InFlightBootstrap? = null

    val themeIdFlow: Flow<String> = safePrefsFlow.map { prefs ->
        prefs[KEY_THEME_ID] ?: "hr-partner"
    }

    val serverUrlFlow: Flow<String> = safePrefsFlow.map { prefs ->
        if (allowDebugUrlOverride) {
            prefs[KEY_DEBUG_SERVER_URL]?.takeIf { it.isNotBlank() }
                ?: defaultServerUrl.trim().trimEnd('/')
        } else {
            defaultServerUrl.trim().trimEnd('/')
        }
    }

    val attendanceFlow: Flow<List<AttendanceEntity>> = dao.observeAllAttendance()
    val workReportsFlow: Flow<List<WorkReportObligationEntity>> = dao.observeAllWorkReports()

    suspend fun resolveEffectiveServerUrl(): String {
        val raw = if (allowDebugUrlOverride) {
            val prefs = safePrefsFlow.first()
            prefs[KEY_DEBUG_SERVER_URL]?.takeIf { it.isNotBlank() } ?: defaultServerUrl
        } else {
            defaultServerUrl
        }
        return BackendHttpClient.normalizeBaseUrl(raw, allowCleartextHttp = allowDebugUrlOverride)
    }

    suspend fun setThemeId(themeId: String) {
        prefsDataStore.edit { it[KEY_THEME_ID] = themeId }
    }

    suspend fun setServerUrl(url: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (!allowDebugUrlOverride) {
                throw BackendApiException(
                    kind = BackendFailureKind.FORBIDDEN,
                    statusCode = null,
                    backendCode = "SERVER_URL_LOCKED",
                    message = "Bản phát hành chính thức không cho phép đổi địa chỉ máy chủ."
                )
            }
            val previousUrl = runCatching { resolveEffectiveServerUrl() }.getOrNull()
            val normalized = BackendHttpClient.normalizeBaseUrl(url, allowCleartextHttp = true)
            if (previousUrl != null && !previousUrl.equals(normalized, ignoreCase = true)) {
                runCatching { pushDeviceSyncManager.unregisterCurrentDeviceBestEffort() }
                    .onFailure { if (it is CancellationException) throw it }
            }
            prefsDataStore.edit { it[KEY_DEBUG_SERVER_URL] = normalized }
            Result.success(normalized)
        } catch (e: BackendApiException) {
            Result.failure(e)
        }
    }

    fun formatDisplayIdentifier(rawIdentifier: String): String {
        val trimmed = rawIdentifier.trim().lowercase(Locale.ROOT)
        val shortIdRegex = Regex("^[a-z0-9][a-z0-9._-]{0,63}$")
        return if (shortIdRegex.matches(trimmed)) {
            "$trimmed@hrpartner.vn"
        } else {
            trimmed
        }
    }

    private fun buildSessionSupersededFailure(message: String = "Phiên xác thực đã thay đổi."): Result<AppActor> {
        return Result.failure(
            BackendApiException(
                kind = BackendFailureKind.UNAUTHENTICATED,
                statusCode = null,
                backendCode = "SESSION_SUPERSEDED",
                message = message
            )
        )
    }

    suspend fun bootstrapSession(scheduleOutboxWork: Boolean = true): Result<AppActor> = withContext(Dispatchers.IO) {
        val startEpoch = authSessionEpoch.get()
        val flight = synchronized(bootstrapSingleFlightLock) {
            val currentEpoch = authSessionEpoch.get()
            if (currentEpoch != startEpoch) {
                return@withContext buildSessionSupersededFailure()
            }
            val existing = inFlightBootstrap
            if (existing != null && existing.epoch == startEpoch && existing.deferred.isActive) {
                if (scheduleOutboxWork) {
                    existing.shouldScheduleOutbox.set(true)
                }
                existing
            } else {
                val shouldSchedule = java.util.concurrent.atomic.AtomicBoolean(scheduleOutboxWork)
                val outboxScheduled = java.util.concurrent.atomic.AtomicBoolean(false)
                lateinit var created: InFlightBootstrap
                val deferred = bootstrapScope.async {
                    executeBootstrapSessionNetworkFetch(
                        startEpoch = startEpoch,
                        shouldScheduleOutbox = shouldSchedule,
                        outboxScheduled = outboxScheduled
                    )
                }
                created = InFlightBootstrap(
                    epoch = startEpoch,
                    deferred = deferred,
                    shouldScheduleOutbox = shouldSchedule,
                    outboxScheduled = outboxScheduled
                )
                inFlightBootstrap = created
                deferred.invokeOnCompletion {
                    synchronized(bootstrapSingleFlightLock) {
                        if (inFlightBootstrap === created) {
                            inFlightBootstrap = null
                        }
                    }
                }
                created
            }
        }

        val result = flight.deferred.await()
        val failureCode = (result.exceptionOrNull() as? BackendApiException)?.backendCode
        if (failureCode == "AUTH_LOGIN_MODE_MISMATCH" || failureCode == "ACCOUNT_NOT_AVAILABLE") {
            return@withContext result
        }
        if (authSessionEpoch.get() != startEpoch) {
            return@withContext buildSessionSupersededFailure()
        }
        val actor = result.getOrNull()
        if (scheduleOutboxWork && actor != null && flight.outboxScheduled.compareAndSet(false, true)) {
            if (dao.getRetryableAttendanceOutboxForUser(actor.appUserId).isNotEmpty()) {
                AttendanceOutboxService.enqueueDurableOutboxWork(context, actor.appUserId)
            }
        }
        result
    }

    private suspend fun upgradeActorDisplayNameFromLocalCache(actor: AppActor): AppActor {
        if (!ActorContractParser.looksLikeLoginHandle(actor.displayName, actor.displayIdentifier)) {
            return actor
        }
        val prefKey = resolvedFullNamePrefKey(actor.appUserId)
        val cachedInPrefs = runCatching { safePrefsFlow.first()[prefKey]?.trim() }.getOrNull()
        if (!cachedInPrefs.isNullOrEmpty() &&
            !ActorContractParser.looksLikeLoginHandle(cachedInPrefs, actor.displayIdentifier)
        ) {
            return actor.copy(displayName = cachedInPrefs)
        }
        val cachedFromAttendance = runCatching {
            dao.getAttendanceForUser(actor.appUserId)
                .map { it.userDisplayName.trim() }
                .firstOrNull {
                    it.isNotEmpty() && !ActorContractParser.looksLikeLoginHandle(it, actor.displayIdentifier)
                }
        }.getOrNull()
        if (!cachedFromAttendance.isNullOrEmpty()) {
            runCatching {
                prefsDataStore.edit { prefs ->
                    prefs[prefKey] = cachedFromAttendance
                }
            }
            return actor.copy(displayName = cachedFromAttendance)
        }
        return actor
    }

    suspend fun updateResolvedActorDisplayName(appUserId: String, resolvedFullName: String) {
        val cleanUserId = appUserId.trim()
        val cleanName = resolvedFullName.trim()
        if (cleanUserId.isEmpty() || cleanName.isEmpty()) return
        val current = _activeActor.value
        val loginHint = if (current != null && current.appUserId.equals(cleanUserId, ignoreCase = true)) {
            current.displayIdentifier
        } else {
            null
        }
        if (ActorContractParser.looksLikeLoginHandle(cleanName, loginHint)) return

        runCatching {
            prefsDataStore.edit { prefs ->
                prefs[resolvedFullNamePrefKey(cleanUserId)] = cleanName
            }
        }

        if (current != null && current.appUserId.equals(cleanUserId, ignoreCase = true)) {
            if (current.isPartner) return
            if (current.displayName != cleanName) {
                _activeActor.value = current.copy(displayName = cleanName)
            }
            val savedAccountType = SavedLoginAccount.ACCOUNT_TYPE_HRP
            var credsUpdated = false
            current.displayIdentifier?.let { idHint ->
                if (savedCredentialsStore.updateDisplayName(idHint, cleanName, accountType = savedAccountType)) {
                    credsUpdated = true
                }
            }
            if (savedCredentialsStore.updateDisplayName(current.displayName, cleanName, accountType = savedAccountType)) {
                credsUpdated = true
            }
            if (credsUpdated) {
                _savedAccounts.value = savedCredentialsStore.loadAll()
            }
        }
    }

    private suspend fun executeBootstrapSessionNetworkFetch(
        startEpoch: Long,
        shouldScheduleOutbox: java.util.concurrent.atomic.AtomicBoolean,
        outboxScheduled: java.util.concurrent.atomic.AtomicBoolean
    ): Result<AppActor> {
        return try {
            val displayHint = safePrefsFlow.first()[KEY_DISPLAY_IDENTIFIER]
            val json = httpClient.getJson(
                pathWithQuery = "/api/auth/session",
                requireOkTrue = true,
                clearSessionOn401 = false
            )
            if (authSessionEpoch.get() != startEpoch) {
                return buildSessionSupersededFailure()
            }
            val parsedActor = ActorContractParser.parseEnvelopeActor(json, displayHint)
            if (parsedActor.isPartner) {
                runCatching { httpClient.postNoContent("/api/auth/logout") }
                clearLocalSessionAndCache(skipRemotePushUnregister = true)
                return Result.failure(BackendHttpClient.mapHttpError(403, "AUTH_LOGIN_MODE_MISMATCH"))
            }
            val actor = upgradeActorDisplayNameFromLocalCache(parsedActor)
            if (authSessionEpoch.get() != startEpoch) {
                return buildSessionSupersededFailure()
            }
            _activeActor.value = actor
            if (shouldScheduleOutbox.get() && outboxScheduled.compareAndSet(false, true)) {
                if (dao.getRetryableAttendanceOutboxForUser(actor.appUserId).isNotEmpty()) {
                    AttendanceOutboxService.enqueueDurableOutboxWork(context, actor.appUserId)
                }
            }
            Result.success(actor)
        } catch (e: BackendApiException) {
            if (authSessionEpoch.get() != startEpoch) {
                return buildSessionSupersededFailure()
            }
            if (e.kind == BackendFailureKind.UNAUTHENTICATED || e.kind == BackendFailureKind.FORBIDDEN) {
                clearLocalSessionAndCache()
            } else {
                // Never expose stale cached actor if backend session could not be verified
                _activeActor.value = null
            }
            Result.failure(e)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            if (authSessionEpoch.get() != startEpoch) {
                return buildSessionSupersededFailure()
            }
            _activeActor.value = null
            Result.failure(
                BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = null,
                    backendCode = "SESSION_BOOTSTRAP_ERROR",
                    message = "Không thể xác thực phiên làm việc.",
                    cause = e
                )
            )
        }
    }

    suspend fun login(
        rawIdentifier: String,
        password: String,
        rememberAccount: Boolean = true,
        loginMode: String? = "hrp"
    ): Result<AppActor> = withContext(Dispatchers.IO) {
        val trimmedIdentifier = rawIdentifier.trim()
        if (trimmedIdentifier.isBlank() || password.isEmpty()) {
            return@withContext Result.failure(
                BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "AUTH_REQUEST_INVALID",
                    message = "Vui lòng nhập đầy đủ tài khoản và mật khẩu."
                )
            )
        }

        val effectiveLoginMode = loginMode?.trim()?.takeIf { it.isNotEmpty() } ?: "hrp"
        val loginEpoch = authSessionEpoch.incrementAndGet()
        try {
            val payloadJson = PartnerPortalContract.buildLoginPayload(
                identifier = trimmedIdentifier,
                password = password,
                loginMode = effectiveLoginMode
            )
            val json = httpClient.postJson(
                path = "/api/auth/login",
                bodyJson = payloadJson,
                requireOkTrue = true,
                clearSessionOn401 = false
            )
            if (authSessionEpoch.get() != loginEpoch) {
                return@withContext Result.failure(
                    BackendApiException(
                        kind = BackendFailureKind.UNAUTHENTICATED,
                        statusCode = null,
                        backendCode = "SESSION_SUPERSEDED",
                        message = "Phiên đăng nhập đã thay đổi."
                    )
                )
            }
            val displayId = formatDisplayIdentifier(trimmedIdentifier)
            val parsedActor = ActorContractParser.parseEnvelopeActor(json, displayId)
            if (parsedActor.isPartner) {
                runCatching { httpClient.postNoContent("/api/auth/logout") }
                clearLocalSessionAndCache(skipRemotePushUnregister = true)
                return@withContext Result.failure(BackendHttpClient.mapHttpError(403, "AUTH_LOGIN_MODE_MISMATCH"))
            }
            val actor = upgradeActorDisplayNameFromLocalCache(parsedActor)
            prefsDataStore.edit { prefs ->
                prefs[KEY_DISPLAY_IDENTIFIER] = displayId
            }
            val savedAccountType = SavedLoginAccount.ACCOUNT_TYPE_HRP
            if (rememberAccount) {
                savedCredentialsStore.saveAccount(
                    identifier = trimmedIdentifier,
                    password = password,
                    displayName = actor.displayName,
                    accountType = savedAccountType
                )
            } else {
                savedCredentialsStore.removeAccount(
                    identifier = trimmedIdentifier,
                    accountType = savedAccountType
                )
            }
            _savedAccounts.value = savedCredentialsStore.loadAll()
            val prevActorId = _activeActor.value?.appUserId
            if (prevActorId != null && !prevActorId.equals(actor.appUserId, ignoreCase = true)) {
                runCatching {
                    dao.clearWorkReportsCache()
                    dao.clearAllCachedWorkers()
                }
            }
            _activeActor.value = actor
            if (dao.getRetryableAttendanceOutboxForUser(actor.appUserId).isNotEmpty()) {
                AttendanceOutboxService.enqueueDurableOutboxWork(context, actor.appUserId)
            }
            Result.success(actor)
        } catch (e: BackendApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(
                BackendApiException(
                    kind = BackendFailureKind.CONTRACT_INVALID,
                    statusCode = null,
                    backendCode = "UNEXPECTED_ERROR",
                    message = "Lỗi xử lý phản hồi đăng nhập.",
                    cause = e
                )
            )
        }
    }

    /**
     * Fetches canonical Direct Entry session metadata from `/api/direct-entry/session`,
     * verifies `app_user_id` matches the active authenticated actor, and updates `allowedWorkerTabs`.
     * Fails closed to `emptyList()` if the request fails, is malformed, or `app_user_id` mismatches.
     */
    suspend fun syncDirectEntrySession(actor: AppActor? = _activeActor.value): AppActor? = withContext(Dispatchers.IO) {
        val baseActor = actor ?: return@withContext null
        val startEpoch = authSessionEpoch.get()
        var sessionCapabilities: List<String> = emptyList()
        var sessionReviewScopes: List<String> = emptyList()
        var canManageReviewHolds = baseActor.canManageWorkerReviewHolds
        val resolvedTabs = try {
            val json = directEntryService.fetchDirectEntrySession()
            sessionCapabilities = ActorContractParser.parseDirectEntrySessionCapabilities(
                json = json,
                expectedAppUserId = baseActor.appUserId
            )
            sessionReviewScopes = ActorContractParser.parseDirectEntrySessionEffectiveReportReviewScopes(
                json = json,
                expectedAppUserId = baseActor.appUserId
            )
            canManageReviewHolds = ActorContractParser.parseDirectEntrySessionCanManageWorkerReviewHolds(
                json = json,
                expectedAppUserId = baseActor.appUserId
            )
            ActorContractParser.parseDirectEntrySessionAllowedWorkerTabs(
                json = json,
                expectedAppUserId = baseActor.appUserId
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emptyList()
        }
        if (authSessionEpoch.get() != startEpoch) {
            return@withContext _activeActor.value
        }
        val current = _activeActor.value
        if (current == null || !current.appUserId.equals(baseActor.appUserId, ignoreCase = true)) {
            return@withContext current
        }
        val mergedCapabilities = (baseActor.capabilities + sessionCapabilities).distinct()
        val mergedReviewScopes = (baseActor.effectiveReportReviewScopes + sessionReviewScopes).distinct()
        val updated = baseActor.copy(
            allowedWorkerTabs = resolvedTabs,
            capabilities = mergedCapabilities,
            effectiveReportReviewScopes = mergedReviewScopes,
            canManageWorkerReviewHolds = canManageReviewHolds
        )
        _activeActor.value = updated
        updated
    }

    fun removeSavedAccount(identifier: String, accountType: String? = null) {
        savedCredentialsStore.removeAccount(identifier, accountType)
        _savedAccounts.value = savedCredentialsStore.loadAll()
    }

    suspend fun clearLocalSessionAndCache(skipRemotePushUnregister: Boolean = false) {
        authSessionEpoch.incrementAndGet()
        val shouldSkipRemotePush = skipRemotePushUnregister || _activeActor.value?.isPartner == true
        // Best-effort unregister on 401/session clear while cookies still exist — BEFORE clearing cookies
        // and BEFORE publishing `_activeActor = null` so observers never see null actor with stale cookies.
        runCatching {
            pushDeviceSyncManager.unregisterCurrentDeviceBestEffort(skipRemoteCall = shouldSkipRemotePush)
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
        cookieJar.clearAll()
        attendanceTimeAnchorManager.clearAnchor()
        directEntryDraftStore.clearAll()
        _activeActor.value = null
        runCatching {
            dao.clearWorkReportsCache()
            dao.clearAllCachedWorkers()
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
        runCatching {
            prefsDataStore.edit { prefs ->
                prefs.remove(KEY_DISPLAY_IDENTIFIER)
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    internal fun closeForTest() {
        synchronized(bootstrapSingleFlightLock) {
            inFlightBootstrap?.deferred?.cancel()
            inFlightBootstrap = null
        }
        synchronized(Companion) {
            if (sharedInstance === this) {
                sharedInstance = null
            }
            if (testSharedInstanceOverride === this) {
                testSharedInstanceOverride = null
            }
        }
        bootstrapScope.cancel()
        customDataStoreScope?.cancel()
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val isPartnerSession = _activeActor.value?.isPartner == true
        authSessionEpoch.incrementAndGet()
        try {
            // Unregister push device BEFORE /api/auth/logout clears server session cookie (never for Partner)
            pushDeviceSyncManager.unregisterCurrentDeviceBestEffort(skipRemoteCall = isPartnerSession)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
        }
        try {
            httpClient.postNoContent("/api/auth/logout")
        } catch (_: Exception) {
            // Even if server logout call fails due to network, always clear local sensitive state afterwards
        } finally {
            clearLocalSessionAndCache(skipRemotePushUnregister = isPartnerSession)
        }
    }

    suspend fun getCachedWorkersByScope(scope: String): List<WorkerProfileEntity> = withContext(Dispatchers.IO) {
        dao.getCachedWorkersByScope(scope)
    }

    suspend fun loadQuickLaunchState(appUserId: String): QuickLaunchStoredState = withContext(Dispatchers.IO) {
        val cleanId = appUserId.trim().lowercase(Locale.ROOT)
        if (cleanId.isEmpty()) return@withContext QuickLaunchStoredState()
        val prefKey = stringPreferencesKey(HomeContract.buildQuickLaunchStorageKey(cleanId))
        val raw = runCatching { safePrefsFlow.first()[prefKey] }.getOrNull()
        HomeContract.parseQuickLaunchStoredState(raw)
    }

    suspend fun saveQuickLaunchState(appUserId: String, state: QuickLaunchStoredState) = withContext(Dispatchers.IO) {
        val cleanId = appUserId.trim().lowercase(Locale.ROOT)
        if (cleanId.isEmpty()) return@withContext
        val prefKey = stringPreferencesKey(HomeContract.buildQuickLaunchStorageKey(cleanId))
        val serialized = HomeContract.serializeQuickLaunchStoredState(state)
        runCatching {
            prefsDataStore.edit { prefs ->
                prefs[prefKey] = serialized
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }
}
