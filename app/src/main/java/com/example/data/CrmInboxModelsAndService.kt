package com.example.data

import android.content.SharedPreferences
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

data class CrmInboxRoleTab(
    val bucket: String,
    val label: String
)

data class CrmInboxBucketCounts(
    val all: Int = 0,
    val needsAssignment: Int = 0,
    val botActive: Int = 0,
    val humanActive: Int = 0,
    val capturedOrConverted: Int = 0,
    val myAssigned: Int = 0,
    val claimableQueue: Int = 0,
    val slaBreached: Int = 0
)

data class CrmInboxConversationsFilter(
    val bucket: String = "MY_ASSIGNED",
    val channelKind: String? = null, // "ZALO_OA" | "FACEBOOK_PAGE" | null (all)
    val assignedAppUserId: String? = null, // Manager only
    val onlySlaBreached: Boolean = false,
    val search: String = "",
    val page: Int = 1,
    val pageSize: Int = 20
)

data class CrmInboxConversationSummary(
    val conversationId: String,
    val channelAccountId: String?,
    val channelKind: String, // "ZALO_OA" | "FACEBOOK_PAGE"
    val channelDisplayName: String?,
    val externalUserId: String?,
    val externalDisplayName: String?,
    val externalAvatarUrl: String?,
    val contactId: String?,
    val contactFullName: String?,
    val careCycleId: String?,
    val primaryPhone: String?,
    val phoneMasked: Boolean,
    val hasPhone: Boolean,
    val queueState: String?,
    val stage: String?,
    val assignedAppUserId: String?,
    val assignedDisplayName: String?,
    val botPaused: Boolean,
    val humanActive: Boolean,
    val humanActiveUntil: String?,
    val freeWindowOpen: Boolean,
    val freeWindowExpiresAt: String?,
    val apiWindowOpen: Boolean,
    val apiWindowExpiresAt: String?,
    val slaBreached: Boolean,
    val waitingAgentReplySince: String?,
    val unreadCount: Int,
    val lastMessagePreview: String?,
    val lastMessageAt: String?,
    val lastInboundAt: String?,
    val updatedAt: String? = null,
    val needsHumanHandoff: Boolean = false
) {
    val customerDisplayName: String
        get() = contactFullName?.trim()?.takeIf { it.isNotEmpty() }
            ?: externalDisplayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Khách hàng"
}

data class CrmInboxConversationsPage(
    val items: List<CrmInboxConversationSummary>,
    val pagination: CrmPagination,
    val bucketCounts: CrmInboxBucketCounts
)

data class CrmInboxAttachmentMeta(
    val url: String? = null,
    val thumbnailUrl: String? = null,
    val fileName: String? = null,
    val mimeType: String? = null,
    val label: String? = null,
    val sizeBytes: Long? = null
)

data class CrmInboxMessageItem(
    val messageId: String,
    val conversationId: String?,
    val directionKind: String, // "INBOUND_CUSTOMER" | "OUTBOUND_AGENT" | "OUTBOUND_BOT" | "OUTBOUND_ZNS" | "SYSTEM_EVENT"
    val contentType: String, // "TEXT" | "IMAGE" | "FILE" | "STICKER" | "POSTBACK" | ...
    val bodyText: String?,
    val senderAppUserId: String?,
    val senderDisplayName: String?,
    val deliveryStatus: String?, // "SENT" | "DELIVERED" | "READ" | "FAILED" | "PENDING"
    val deliveryError: String?,
    val errorCode: String? = null,
    val extractedPhoneNormalized: String?,
    val attachmentMeta: CrmInboxAttachmentMeta?,
    val createdAt: String
)

data class CrmInboxThreadContact(
    val contactId: String,
    val fullName: String?,
    val primaryPhone: String?,
    val phones: List<CrmContactPhoneItem>,
    val doNotContact: Boolean,
    val desiredProjectId: String?,
    val desiredProjectName: String? = null,
    val workerId: String? = null,
    val workerCode: String? = null
)

data class CrmInboxThreadCycle(
    val careCycleId: String,
    val queueState: String, // "QUEUED" | "ASSIGNED" | "CLOSED"
    val stage: String,
    val assignedAppUserId: String?,
    val assignedDisplayName: String?,
    val targetProjectId: String?,
    val targetProjectName: String?,
    val version: Int,
    val tags: List<CrmTagRef>
)

data class CrmInboxThreadDetail(
    val conversation: CrmInboxConversationSummary?,
    val messages: List<CrmInboxMessageItem>,
    val contact: CrmInboxThreadContact?,
    val linkedWorkerProfile: CrmLinkedWorkerProfile?,
    val cycle: CrmInboxThreadCycle?,
    val freeWindowOpen: Boolean,
    val freeWindowExpiresAt: String?,
    val apiWindowOpen: Boolean,
    val apiWindowExpiresAt: String?,
    val humanActive: Boolean,
    val humanActiveUntil: String?,
    val slaBreached: Boolean,
    val phoneMasked: Boolean
)

enum class CrmInboxWindowKind {
    NO_CONVERSATION,
    WINDOW_EXPIRED,
    HUMAN_HANDOFF_ACTIVE,
    FREE_WINDOW_OPEN,
    API_CS_WINDOW_OPEN
}

data class CrmInboxWindowStatus(
    val kind: CrmInboxWindowKind,
    val primaryText: String,
    val compactPrimaryText: String = primaryText,
    val secondaryText: String? = null,
    val canSendMessage: Boolean,
    val offerZnsInvite: Boolean
)

data class CrmInboxQuickReplySnippet(
    val quickReplyId: String,
    val shortcut: String, // normalized without leading "/"
    val title: String,
    val body: String,
    val projectId: String? = null,
    val projectName: String? = null,
    val briefId: String? = null,
    val customerName: String? = null,
    val industrialParkName: String? = null,
    val provinceName: String? = null,
    val active: Boolean = true
)

data class CrmInboxDeepLinkTarget(
    val isInboxRoute: Boolean,
    val conversationId: String? = null,
    val careCycleId: String? = null,
    val bucket: String? = null
)

data class CrmInboxSendMessageResult(
    val message: CrmInboxMessageItem?,
    val conversationId: String,
    val replayed: Boolean
)

data class CrmInboxAssignResult(
    val conversationId: String?,
    val careCycleId: String?,
    val queueState: String?,
    val assignedAppUserId: String?,
    val assignedDisplayName: String?,
    val replayed: Boolean
)

data class CrmInboxAttachPhoneResult(
    val conversationId: String,
    val contactId: String?,
    val careCycleId: String?,
    val phoneNormalized: String,
    val reassignedToProtectedOwner: Boolean,
    val assignedDisplayName: String?,
    val replayed: Boolean
)

data class CrmInboxZnsInviteInput(
    val careCycleId: String?,
    val contactId: String?,
    val channelAccountId: String?,
    val phone: String
)

data class CrmInboxZnsInviteResult(
    val conversationId: String?,
    val messageId: String?,
    val replayed: Boolean
)

object CrmInboxContract {

    const val MAX_REQUEST_BODY_BYTES = 32_768
    const val MAX_MESSAGE_BODY_CHARS = 4_000
    const val MAX_SEARCH_CHARS = 120
    const val PROTECTED_OWNER_REASSIGNED_BANNER_VI =
        "Số điện thoại thuộc hồ sơ đang trong thời hạn bảo hộ của nhân sự khác nên hội thoại đã được chuyển về người đang phụ trách"

    private val ALLOWED_MANAGER_BUCKETS = setOf(
        "ALL",
        "NEEDS_ASSIGNMENT",
        "BOT_ACTIVE",
        "HUMAN_ACTIVE",
        "CAPTURED_OR_CONVERTED",
        "MY_ASSIGNED",
        "CLAIMABLE_QUEUE"
    )

    private val ALLOWED_CHANNEL_KINDS = setOf("ZALO_OA", "FACEBOOK_PAGE")
    private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    private val SINGLE_LINE_CONTROL_REGEX = Regex("[\\r\\n\\t\\u0000-\\u001F\\u007F]+")
    private val MULTI_SPACE_REGEX = Regex("\\s{2,}")
    private val DISALLOWED_MSG_CONTROL_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val TRAILING_SLASH_REGEX = Regex("(?:^|\\s)/([^\\s/]{0,40})$")

    val MANAGER_TABS: List<CrmInboxRoleTab> = listOf(
        CrmInboxRoleTab("NEEDS_ASSIGNMENT", "Chưa gán / Cần hỗ trợ"),
        CrmInboxRoleTab("BOT_ACTIVE", "Bot đang trả lời"),
        CrmInboxRoleTab("HUMAN_ACTIVE", "Đang tư vấn"),
        CrmInboxRoleTab("CAPTURED_OR_CONVERTED", "Đã có SĐT / Chốt việc")
    )

    val AGENT_TABS: List<CrmInboxRoleTab> = listOf(
        CrmInboxRoleTab("MY_ASSIGNED", "Hội thoại của tôi")
    )

    fun getInboxTabsForRole(canManageCrm: Boolean): List<CrmInboxRoleTab> =
        if (canManageCrm) MANAGER_TABS else AGENT_TABS

    fun defaultBucketForRole(canManageCrm: Boolean): String =
        if (canManageCrm) "NEEDS_ASSIGNMENT" else "MY_ASSIGNED"

    fun countForBucket(bucket: String, counts: CrmInboxBucketCounts): Int = when (bucket) {
        "NEEDS_ASSIGNMENT" -> counts.needsAssignment
        "BOT_ACTIVE" -> counts.botActive
        "HUMAN_ACTIVE" -> counts.humanActive
        "CAPTURED_OR_CONVERTED" -> counts.capturedOrConverted
        "MY_ASSIGNED" -> counts.myAssigned
        "ALL" -> counts.all
        "CLAIMABLE_QUEUE" -> counts.claimableQueue
        else -> 0
    }

    fun channelBadgeLabelVi(channelKind: String?): String = when (channelKind?.trim()?.uppercase(Locale.ROOT)) {
        "FACEBOOK_PAGE", "FACEBOOK" -> "Fanpage"
        else -> "Zalo OA"
    }

    fun deliveryStatusLabelVi(status: String?): String? = when (status?.trim()?.uppercase(Locale.ROOT)) {
        "SENT" -> "Đã gửi"
        "DELIVERED", "READ" -> "Đã nhận"
        "FAILED" -> "Gửi lỗi"
        "PENDING" -> "Đang gửi"
        else -> null
    }

    fun sanitizeSingleLineSearch(raw: String?): String {
        val stripped = SINGLE_LINE_CONTROL_REGEX.replace(raw.orEmpty(), " ")
        return MULTI_SPACE_REGEX.replace(stripped, " ").trim().take(MAX_SEARCH_CHARS)
    }

    fun sanitizeMessageBody(raw: String?): String {
        val normalizedNewlines = raw.orEmpty().replace("\r\n", "\n").replace('\r', '\n')
        return DISALLOWED_MSG_CONTROL_REGEX.replace(normalizedNewlines, "").trim()
    }

    /**
     * Strictly builds `GET /api/crm/inbox/conversations` with ONLY the 7 allowed query keys
     * and zero duplicate keys. Hard-locks `CRM_AGENT` (`!canManageCrm`) to `bucket=MY_ASSIGNED`
     * and strips Manager-only `assigned_app_user_id`.
     */
    fun buildConversationsQueryPath(
        filter: CrmInboxConversationsFilter,
        canManageCrm: Boolean
    ): String {
        val builder = "https://placeholder.local/api/crm/inbox/conversations".toHttpUrl().newBuilder()
        val effectiveBucket = if (canManageCrm) {
            filter.bucket.trim().uppercase(Locale.ROOT).takeIf { it in ALLOWED_MANAGER_BUCKETS }
                ?: "NEEDS_ASSIGNMENT"
        } else {
            "MY_ASSIGNED"
        }
        builder.addQueryParameter("bucket", effectiveBucket)

        filter.channelKind?.trim()?.uppercase(Locale.ROOT)
            ?.takeIf { it in ALLOWED_CHANNEL_KINDS }
            ?.let { builder.addQueryParameter("channel_kind", it) }

        if (canManageCrm) {
            filter.assignedAppUserId?.trim()
                ?.takeIf { UUID_REGEX.matches(it) }
                ?.let { builder.addQueryParameter("assigned_app_user_id", it) }
        }

        if (filter.onlySlaBreached) {
            builder.addQueryParameter("only_sla_breached", "true")
        }

        val cleanSearch = sanitizeSingleLineSearch(filter.search)
        if (cleanSearch.isNotEmpty()) {
            builder.addQueryParameter("search", cleanSearch)
        }

        builder.addQueryParameter("page", filter.page.coerceIn(1, 10_000).toString())
        builder.addQueryParameter("page_size", filter.pageSize.coerceIn(1, 100).toString())

        val query = builder.build().encodedQuery
        return if (query.isNullOrEmpty()) "/api/crm/inbox/conversations" else "/api/crm/inbox/conversations?$query"
    }

    fun buildConversationThreadQueryPath(conversationId: String, limit: Int = 60): String {
        val safeLimit = limit.coerceIn(1, 100)
        val cleanId = conversationId.trim()
        val built = "https://placeholder.local/api/crm/inbox/conversations".toHttpUrl().newBuilder()
            .addPathSegment(cleanId)
            .addQueryParameter("limit", safeLimit.toString())
            .build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildEmbeddedThreadQueryPath(careCycleId: String, limit: Int = 15): String {
        val safeLimit = limit.coerceIn(1, 100)
        val built = "https://placeholder.local/api/crm/inbox/thread".toHttpUrl().newBuilder()
            .addQueryParameter("care_cycle_id", careCycleId.trim())
            .addQueryParameter("limit", safeLimit.toString())
            .build()
        return "/api/crm/inbox/thread?${built.encodedQuery}"
    }

    /**
     * Evaluates the 5 messaging window status banners with exact parity against Web BI:
     * 1. `conversation == null`
     * 2. `!free_window_open && !api_window_open`
     * 3. `human_active`
     * 4. `free_window_open`
     * 5. `api_window_open`
     */
    fun resolveInboxWindowStatus(
        thread: CrmInboxThreadDetail,
        nowMs: Long = System.currentTimeMillis()
    ): CrmInboxWindowStatus {
        if (thread.conversation == null) {
            return CrmInboxWindowStatus(
                kind = CrmInboxWindowKind.NO_CONVERSATION,
                primaryText = "Chưa có hội thoại Zalo OA / Facebook",
                compactPrimaryText = "Chưa có hội thoại OA / Fanpage",
                secondaryText = null,
                canSendMessage = false,
                offerZnsInvite = true
            )
        }
        if (!thread.freeWindowOpen && !thread.apiWindowOpen) {
            return CrmInboxWindowStatus(
                kind = CrmInboxWindowKind.WINDOW_EXPIRED,
                primaryText = "Đã hết cửa sổ chat tự do — Gửi lời mời ZNS để mở lại",
                compactPrimaryText = "Hết phiên chat · Gửi ZNS để mở lại",
                secondaryText = null,
                canSendMessage = false,
                offerZnsInvite = true
            )
        }
        if (thread.humanActive) {
            val untilMs = thread.humanActiveUntil?.let(::parseServerTimestampMillisOrNull)
            val diffMs = untilMs?.minus(nowMs)
            val mins = if (diffMs != null && diffMs > 0L) {
                ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            } else {
                null
            }
            val pauseText = if (mins != null) {
                "Đang nhường nhân viên tư vấn (Bot tạm dừng · còn ${mins}p)"
            } else {
                "Đang nhường nhân viên tư vấn (Bot tạm dừng)"
            }
            val compactPauseText = if (mins != null) {
                "Đang tư vấn · Bot dừng ${mins}p"
            } else {
                "Đang tư vấn · Bot tạm dừng"
            }
            val secondary = when {
                thread.freeWindowOpen -> formatFreeWindowTextVi(thread.freeWindowExpiresAt, nowMs)
                thread.apiWindowOpen -> formatApiWindowTextVi(thread.apiWindowExpiresAt, nowMs)
                else -> null
            }
            return CrmInboxWindowStatus(
                kind = CrmInboxWindowKind.HUMAN_HANDOFF_ACTIVE,
                primaryText = pauseText,
                compactPrimaryText = compactPauseText,
                secondaryText = secondary,
                canSendMessage = true,
                offerZnsInvite = false
            )
        }
        if (thread.freeWindowOpen) {
            return CrmInboxWindowStatus(
                kind = CrmInboxWindowKind.FREE_WINDOW_OPEN,
                primaryText = formatFreeWindowTextVi(thread.freeWindowExpiresAt, nowMs),
                compactPrimaryText = formatCompactFreeWindowTextVi(thread.freeWindowExpiresAt, nowMs),
                secondaryText = null,
                canSendMessage = true,
                offerZnsInvite = false
            )
        }
        return CrmInboxWindowStatus(
            kind = CrmInboxWindowKind.API_CS_WINDOW_OPEN,
            primaryText = formatApiWindowTextVi(thread.apiWindowExpiresAt, nowMs),
            compactPrimaryText = formatCompactApiWindowTextVi(thread.apiWindowExpiresAt, nowMs),
            secondaryText = "Phiên chat miễn phí 24h/48h đã hết · gửi theo chế độ CSKH",
            canSendMessage = true,
            offerZnsInvite = false
        )
    }

    private fun formatFreeWindowTextVi(expiresAtIso: String?, nowMs: Long): String {
        val expMs = expiresAtIso?.let(::parseServerTimestampMillisOrNull)
        val diffMs = expMs?.minus(nowMs)
        if (diffMs == null || diffMs <= 0L) {
            return "Phiên chat miễn phí"
        }
        return if (diffMs >= 3_600_000L) {
            val hours = (diffMs / 3_600_000L).coerceAtLeast(1L)
            "Phiên chat miễn phí · còn $hours giờ"
        } else {
            val mins = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            "Phiên chat miễn phí · còn $mins phút"
        }
    }

    private fun formatCompactFreeWindowTextVi(expiresAtIso: String?, nowMs: Long): String {
        val expMs = expiresAtIso?.let(::parseServerTimestampMillisOrNull)
        val diffMs = expMs?.minus(nowMs)
        if (diffMs == null || diffMs <= 0L) {
            return "Miễn phí"
        }
        return if (diffMs >= 3_600_000L) {
            val hours = (diffMs / 3_600_000L).coerceAtLeast(1L)
            "Miễn phí · còn ${hours}g"
        } else {
            val mins = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            "Miễn phí · còn $mins phút"
        }
    }

    private fun formatApiWindowTextVi(expiresAtIso: String?, nowMs: Long): String {
        val expMs = expiresAtIso?.let(::parseServerTimestampMillisOrNull)
        val diffMs = expMs?.minus(nowMs)
        if (diffMs == null || diffMs <= 0L) {
            return "Cửa sổ CSKH 7 ngày"
        }
        val days = ((diffMs + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
        return "Cửa sổ CSKH 7 ngày · còn $days ngày"
    }

    private fun formatCompactApiWindowTextVi(expiresAtIso: String?, nowMs: Long): String {
        val expMs = expiresAtIso?.let(::parseServerTimestampMillisOrNull)
        val diffMs = expMs?.minus(nowMs)
        if (diffMs == null || diffMs <= 0L) {
            return "CSKH 7 ngày"
        }
        val days = ((diffMs + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
        return "CSKH 7 ngày · còn $days ngày"
    }

    private val SERVER_ISO_TIMESTAMP_REGEX = Regex(
        "^(\\d{4})-(\\d{2})-(\\d{2})[T ](\\d{2}):(\\d{2}):(\\d{2})(?:[.,](\\d{1,9}))?(Z|[+-]\\d{2}(?::?\\d{2})?)$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Clock-skew-proof UTC epoch millis parser for server ISO-8601 timestamps
     * (handles `T` or space separator, optional `.123`/`.123456` fractional seconds, and `Z`/`+00:00`/`+07:00`/`+07`).
     * NEVER falls back to device clock (`System.currentTimeMillis()`).
     */
    fun parseServerTimestampMillisOrNull(iso: String?): Long? {
        val m = SERVER_ISO_TIMESTAMP_REGEX.matchEntire(iso?.trim().orEmpty()) ?: return null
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
                val om = if (digits.length >= 4) digits.drop(2).take(2).toInt() else 0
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

    fun resolveConversationMessageServerMs(conv: CrmInboxConversationSummary): Long? {
        val messageTimestamps = listOfNotNull(
            parseServerTimestampMillisOrNull(conv.lastMessageAt),
            parseServerTimestampMillisOrNull(conv.lastInboundAt)
        )
        if (messageTimestamps.isNotEmpty()) return messageTimestamps.maxOrNull()
        return listOfNotNull(
            parseServerTimestampMillisOrNull(conv.updatedAt),
            parseServerTimestampMillisOrNull(conv.waitingAgentReplySince)
        ).maxOrNull()
    }

    fun resolveThreadServerWatermarkMs(thread: CrmInboxThreadDetail): Long? {
        val candidates = buildList {
            thread.conversation?.let { conv ->
                resolveConversationMessageServerMs(conv)?.let(::add)
            }
            thread.messages.forEach { msg ->
                parseServerTimestampMillisOrNull(msg.createdAt)?.let(::add)
            }
        }
        return candidates.maxOrNull()
    }

    fun mergeReadWatermark(
        current: Map<String, Long>,
        conversationId: String,
        serverTimestampMs: Long?,
        maxEntries: Int = 500
    ): Map<String, Long> {
        val cleanId = conversationId.trim()
        val ts = serverTimestampMs ?: return current
        if (cleanId.isEmpty() || ts <= 0L) return current
        val existing = current[cleanId]
        if (existing != null && existing >= ts) return current
        val next = LinkedHashMap(current)
        next[cleanId] = ts
        if (next.size <= maxEntries) return next
        return next.entries
            .sortedByDescending { it.value }
            .take(maxEntries)
            .associateTo(LinkedHashMap()) { it.key to it.value }
    }

    fun effectiveUnreadCount(
        rawUnreadCount: Int,
        watermarkMs: Long?,
        latestServerMsgMs: Long?
    ): Int {
        if (rawUnreadCount <= 0) return 0
        if (watermarkMs != null && latestServerMsgMs != null && latestServerMsgMs <= watermarkMs) {
            return 0
        }
        return rawUnreadCount
    }

    fun effectiveUnreadCount(
        item: CrmInboxConversationSummary,
        readWatermarks: Map<String, Long>
    ): Int = effectiveUnreadCount(
        rawUnreadCount = item.unreadCount,
        watermarkMs = readWatermarks[item.conversationId],
        latestServerMsgMs = resolveConversationMessageServerMs(item)
    )

    fun totalEffectiveUnreadCount(
        items: List<CrmInboxConversationSummary>,
        readWatermarks: Map<String, Long>
    ): Int = items.sumOf { effectiveUnreadCount(it, readWatermarks) }

    /**
     * `SEC-03` production guard (`crm-inbox-api.ts:661 & 921`):
     * `POST .../messages` and `POST /api/crm/inbox/zns-invite` require `!phone_masked && cycle?.queue_state == "ASSIGNED"`.
     */
    fun isThreadAssignedAndUnmasked(thread: CrmInboxThreadDetail): Boolean =
        !thread.phoneMasked && thread.cycle?.queueState == "ASSIGNED"

    fun requiresManagerAssignmentBeforeSend(
        thread: CrmInboxThreadDetail,
        canManageCrm: Boolean
    ): Boolean = canManageCrm && thread.conversation != null && !isThreadAssignedAndUnmasked(thread)

    fun resolveThreadPrimaryPhone(thread: CrmInboxThreadDetail): String? {
        return thread.contact?.primaryPhone?.trim()?.takeIf { it.isNotEmpty() }
            ?: thread.contact?.phones?.firstOrNull { it.isPrimary && it.active }?.phoneNormalized?.takeIf { it.isNotBlank() }
            ?: thread.contact?.phones?.firstOrNull { it.active }?.phoneNormalized?.takeIf { it.isNotBlank() }
            ?: thread.conversation?.primaryPhone?.trim()?.takeIf { it.isNotEmpty() }
    }

    /**
     * `SEC-03` ZNS Invite `authorizedPhones` guard (`crm-inbox-api.ts:929-945`):
     * Backend rejects `POST /api/crm/inbox/zns-invite` with `403 CRM_FORBIDDEN` unless `phone`
     * is already attached to `thread.contact.primary_phone` or an active `thread.contact.phones` entry.
     */
    fun resolveAuthorizedZnsPhones(thread: CrmInboxThreadDetail): List<String> {
        if (thread.phoneMasked) return emptyList()
        val contact = thread.contact ?: return emptyList()
        val rawCandidates = buildList {
            contact.primaryPhone?.trim()?.takeIf { it.isNotEmpty() && !it.contains('*') }?.let(::add)
            contact.phones.filter { it.active }.forEach { item ->
                item.phoneNormalized.trim().takeIf { it.isNotEmpty() && !it.contains('*') }?.let(::add)
            }
        }
        return rawCandidates
            .mapNotNull { CrmContract.normalizeVietnamPhoneOrNull(it) }
            .distinct()
    }

    fun canDialThreadPhone(thread: CrmInboxThreadDetail, isPureBodViewer: Boolean = false): Boolean {
        val phone = resolveThreadPrimaryPhone(thread)
        return CrmContract.isDialablePhone(
            rawPhone = phone,
            phoneMasked = thread.phoneMasked,
            isPureBodViewer = isPureBodViewer
        )
    }

    fun canSendZnsInvite(thread: CrmInboxThreadDetail): Boolean {
        if (!isThreadAssignedAndUnmasked(thread)) return false
        if (thread.contact?.doNotContact == true) return false
        return resolveAuthorizedZnsPhones(thread).isNotEmpty()
    }

    fun canOfferExtractedPhoneAttach(
        thread: CrmInboxThreadDetail,
        message: CrmInboxMessageItem,
        canManageCrm: Boolean
    ): Boolean {
        if (thread.conversation == null || thread.conversation.hasPhone) return false
        if (message.directionKind != "INBOUND_CUSTOMER") return false
        if (message.extractedPhoneNormalized.isNullOrBlank()) return false
        return canManageCrm || isThreadAssignedAndUnmasked(thread)
    }

    /**
     * Extracts trailing `/command` token at end of composer text (only when `/` is at start or preceded by whitespace,
     * never triggering on URLs like `https://hrpartner.vn/jobs`).
     */
    fun extractTrailingSlashCommand(text: String): String? {
        val match = TRAILING_SLASH_REGEX.find(text) ?: return null
        return match.groupValues.getOrNull(1)
    }

    fun replaceTrailingSlashCommand(currentText: String, snippetBody: String): String {
        val cleanSnippet = snippetBody.trim()
        val match = TRAILING_SLASH_REGEX.find(currentText)
        if (match != null) {
            val matchStart = match.range.first
            val slashOffset = currentText.indexOf('/', matchStart)
            if (slashOffset >= 0) {
                return currentText.substring(0, slashOffset) + cleanSnippet
            }
        }
        return when {
            currentText.isBlank() -> cleanSnippet
            currentText.last().isWhitespace() -> currentText + cleanSnippet
            else -> "$currentText $cleanSnippet"
        }
    }

    /**
     * Sorts target project (`preferredProjectId`) snippets to the TOP while keeping ALL other project snippets
     * available below (matching Web `crm-inbox-workspace.tsx:784-822` for cross-project consulting and leads
     * whose target project lacks a published brief), matching query against command, title, body, and projectName.
     */
    fun filterAndPrioritizeQuickReplies(
        allSnippets: List<CrmInboxQuickReplySnippet>,
        preferredProjectId: String?,
        slashQuery: String?
    ): List<CrmInboxQuickReplySnippet> {
        val normPref = preferredProjectId?.trim()?.takeIf { it.isNotEmpty() }
        val q = slashQuery?.trim()?.removePrefix("/")?.lowercase(Locale.ROOT).orEmpty()
        return allSnippets
            .filter { it.active && it.body.isNotBlank() }
            .filter { item ->
                if (q.isEmpty()) {
                    true
                } else {
                    item.shortcut.lowercase(Locale.ROOT).contains(q) ||
                        item.title.lowercase(Locale.ROOT).contains(q) ||
                        item.body.lowercase(Locale.ROOT).contains(q) ||
                        item.projectName.orEmpty().lowercase(Locale.ROOT).contains(q) ||
                        item.industrialParkName.orEmpty().lowercase(Locale.ROOT).contains(q) ||
                        item.customerName.orEmpty().lowercase(Locale.ROOT).contains(q)
                }
            }
            .sortedWith(
                compareByDescending<CrmInboxQuickReplySnippet> { !normPref.isNullOrEmpty() && it.projectId == normPref }
                    .thenByDescending { item -> item.projectId.isNullOrBlank() }
                    .thenByDescending { q.isNotEmpty() && it.shortcut.lowercase(Locale.ROOT).startsWith(q) }
                    .thenBy { it.projectName.orEmpty().lowercase(Locale.ROOT) }
                    .thenBy { it.shortcut.lowercase(Locale.ROOT) }
            )
    }

    fun parseInboxDeepLinkRoute(routeOrPath: String): CrmInboxDeepLinkTarget {
        val clean = routeOrPath.trim()
        val pathOnly = clean.substringBefore('?').trimEnd('/')
        val isInbox = pathOnly == "/crm/inbox" || pathOnly.startsWith("/crm/inbox/")
        if (!isInbox) return CrmInboxDeepLinkTarget(isInboxRoute = false)

        val pathConvId = if (pathOnly.startsWith("/crm/inbox/")) {
            pathOnly.removePrefix("/crm/inbox/").substringBefore('/').trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val parsedUrl = runCatching { "https://placeholder.local$clean".toHttpUrl() }.getOrNull()
        val queryConvId = parsedUrl?.let { url ->
            url.queryParameter("conversation_id")
                ?: url.queryParameter("conversationId")
                ?: url.queryParameter("open_conversation_id")
        }?.trim()?.takeIf { it.isNotEmpty() }
        val queryCareCycleId = parsedUrl?.let { url ->
            url.queryParameter("care_cycle_id")
                ?: url.queryParameter("careCycleId")
                ?: url.queryParameter("open_cycle_id")
        }?.trim()?.takeIf { it.isNotEmpty() }
        val bucket = parsedUrl?.queryParameter("bucket")?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        return CrmInboxDeepLinkTarget(
            isInboxRoute = true,
            conversationId = pathConvId ?: queryConvId,
            careCycleId = queryCareCycleId,
            bucket = bucket
        )
    }

    fun formatTimestampHcmVi(iso: String?, nowMs: Long = System.currentTimeMillis()): String {
        val epochMs = iso?.let(HomeContract::parseIsoInstantMillisOrNull) ?: return ""
        val hcm = TimeZone.getTimeZone("GMT+07:00")
        val target = GregorianCalendar(hcm).apply { timeInMillis = epochMs }
        val now = GregorianCalendar(hcm).apply { timeInMillis = nowMs }
        val sameDay = target.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
        return if (sameDay) {
            String.format(
                Locale.US,
                "%02d:%02d",
                target.get(Calendar.HOUR_OF_DAY),
                target.get(Calendar.MINUTE)
            )
        } else {
            String.format(
                Locale.US,
                "%02d/%02d %02d:%02d",
                target.get(Calendar.DAY_OF_MONTH),
                target.get(Calendar.MONTH) + 1,
                target.get(Calendar.HOUR_OF_DAY),
                target.get(Calendar.MINUTE)
            )
        }
    }

    fun parseConversationsPage(rootJson: JSONObject, canManageCrm: Boolean): CrmInboxConversationsPage {
        val data = rootJson.optJSONObject("data") ?: return CrmInboxConversationsPage(
            items = emptyList(),
            pagination = CrmPagination(),
            bucketCounts = CrmInboxBucketCounts()
        )
        val items = data.optJSONArray("items")
            .mapObjects(::parseConversationSummary)
            .filter { it.conversationId.isNotEmpty() }
        val pagObj = data.optJSONObject("pagination") ?: data
        val countsObj = data.optJSONObject("bucket_counts") ?: JSONObject()
        return CrmInboxConversationsPage(
            items = items,
            pagination = CrmPagination(
                page = pagObj.optInt("page", 1).coerceAtLeast(1),
                pageSize = pagObj.optInt("page_size", 20).coerceAtLeast(1),
                totalCount = pagObj.optInt("total_count", pagObj.optInt("total", items.size)).coerceAtLeast(0),
                totalPages = pagObj.optInt("total_pages", 1).coerceAtLeast(1)
            ),
            bucketCounts = CrmInboxBucketCounts(
                all = countsObj.optInt("all", 0).coerceAtLeast(0),
                needsAssignment = countsObj.optInt("needs_assignment", 0).coerceAtLeast(0),
                botActive = countsObj.optInt("bot_active", 0).coerceAtLeast(0),
                humanActive = countsObj.optInt("human_active", 0).coerceAtLeast(0),
                capturedOrConverted = countsObj.optInt("captured_or_converted", 0).coerceAtLeast(0),
                myAssigned = countsObj.optInt("my_assigned", 0).coerceAtLeast(0),
                claimableQueue = if (canManageCrm) countsObj.optInt("claimable_queue", 0).coerceAtLeast(0) else 0,
                slaBreached = countsObj.optInt("sla_breached", 0).coerceAtLeast(0)
            )
        )
    }

    internal fun parseConversationSummary(obj: JSONObject): CrmInboxConversationSummary {
        val rawPhone = obj.optNullString("primary_phone")
        val phoneMasked = obj.optBoolean("phone_masked", false) || (rawPhone?.contains('*') == true)
        val hasPhone = if (obj.has("has_phone") && !obj.isNull("has_phone")) {
            obj.optBoolean("has_phone", false)
        } else {
            !rawPhone.isNullOrBlank()
        }
        val handoverMode = obj.optNullString("handover_mode")?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val effectiveMode = obj.optNullString("effective_handover_mode")?.trim()?.uppercase(Locale.ROOT).orEmpty()
            .ifEmpty { handoverMode }
        val isHumanTalkingMode = effectiveMode == "HUMAN_TALKING"
        val humanActive = if (obj.has("human_active") && !obj.isNull("human_active")) {
            obj.optBoolean("human_active", isHumanTalkingMode)
        } else {
            isHumanTalkingMode
        }
        val botPaused = if (obj.has("bot_paused") && !obj.isNull("bot_paused")) {
            obj.optBoolean("bot_paused", humanActive)
        } else {
            humanActive
        }
        return CrmInboxConversationSummary(
            conversationId = obj.optString("conversation_id", "").trim(),
            channelAccountId = obj.optNullString("channel_account_id"),
            channelKind = obj.optString("channel_kind", "ZALO_OA").trim().uppercase(Locale.ROOT).ifEmpty { "ZALO_OA" },
            channelDisplayName = obj.optNullString("channel_display_name") ?: obj.optNullString("account_name"),
            externalUserId = obj.optNullString("external_user_id"),
            externalDisplayName = obj.optNullString("external_display_name"),
            externalAvatarUrl = obj.optNullString("external_avatar_url") ?: obj.optNullString("avatar_url"),
            contactId = obj.optNullString("contact_id"),
            contactFullName = obj.optNullString("contact_full_name") ?: obj.optNullString("full_name"),
            careCycleId = obj.optNullString("care_cycle_id"),
            primaryPhone = rawPhone,
            phoneMasked = phoneMasked,
            hasPhone = hasPhone,
            queueState = obj.optNullString("queue_state"),
            stage = obj.optNullString("stage"),
            assignedAppUserId = obj.optNullString("assigned_app_user_id"),
            assignedDisplayName = obj.optNullString("assigned_display_name"),
            botPaused = botPaused || humanActive,
            humanActive = humanActive,
            humanActiveUntil = obj.optNullString("human_active_until"),
            freeWindowOpen = obj.optBoolean("free_window_open", false),
            freeWindowExpiresAt = obj.optNullString("window_free_until")
                ?: obj.optNullString("free_window_expires_at")
                ?: obj.optNullString("window_expires_at"),
            apiWindowOpen = obj.optBoolean("api_window_open", false),
            apiWindowExpiresAt = obj.optNullString("window_api_until")
                ?: obj.optNullString("api_window_expires_at")
                ?: obj.optNullString("cs_window_expires_at"),
            slaBreached = obj.optBoolean("sla_breached", false),
            waitingAgentReplySince = obj.optNullString("waiting_agent_reply_since"),
            unreadCount = obj.optInt("unread_count", 0).coerceAtLeast(0),
            lastMessagePreview = obj.optNullString("last_message_preview") ?: obj.optNullString("last_message_text"),
            lastMessageAt = obj.optNullString("last_message_at"),
            lastInboundAt = obj.optNullString("last_inbound_at"),
            updatedAt = obj.optNullString("updated_at"),
            needsHumanHandoff = obj.optBoolean("needs_human_handoff", false)
        )
    }

    internal fun parseMessageItem(obj: JSONObject): CrmInboxMessageItem {
        val rawDir = obj.optString("direction", "").trim().uppercase(Locale.ROOT)
        val rawSenderKind = (
            obj.optNullString("sender_kind")
                ?: obj.optNullString("message_kind")
                ?: obj.optNullString("author_kind")
            ).orEmpty().trim().uppercase(Locale.ROOT)
        val rawContentType = obj.optString("content_type", "TEXT").trim().uppercase(Locale.ROOT).ifEmpty { "TEXT" }
        val knownRoles = setOf("INBOUND_CUSTOMER", "OUTBOUND_AGENT", "OUTBOUND_BOT", "OUTBOUND_ZNS", "SYSTEM_EVENT")
        val directionKind = when {
            rawDir in knownRoles -> rawDir
            rawSenderKind in knownRoles -> rawSenderKind
            rawDir == "SYSTEM" || rawSenderKind == "SYSTEM" || rawContentType == "SYSTEM" -> "SYSTEM_EVENT"
            rawSenderKind == "ZNS" || rawContentType == "ZNS" -> "OUTBOUND_ZNS"
            rawSenderKind == "BOT" -> "OUTBOUND_BOT"
            rawDir == "INBOUND" || rawSenderKind == "CUSTOMER" -> "INBOUND_CUSTOMER"
            else -> "OUTBOUND_AGENT"
        }
        val attachmentMeta = obj.optJSONObject("attachment_meta")?.let { meta ->
            val parsed = CrmInboxAttachmentMeta(
                url = meta.optNullString("url")
                    ?: meta.optNullString("file_url")
                    ?: meta.optNullString("image_url")
                    ?: meta.optNullString("sticker_url"),
                thumbnailUrl = meta.optNullString("thumbnail_url")
                    ?: meta.optNullString("thumb_url")
                    ?: meta.optNullString("preview_url"),
                fileName = meta.optNullString("file_name")
                    ?: meta.optNullString("name")
                    ?: meta.optNullString("title"),
                mimeType = meta.optNullString("mime_type"),
                label = meta.optNullString("label")
                    ?: meta.optNullString("postback_title")
                    ?: meta.optNullString("payload")
                    ?: meta.optNullString("template_id"),
                sizeBytes = if (meta.has("size_bytes") && !meta.isNull("size_bytes")) {
                    meta.optLong("size_bytes", 0L).takeIf { it > 0L }
                } else null
            )
            if (parsed.url == null && parsed.thumbnailUrl == null && parsed.fileName == null && parsed.label == null) {
                null
            } else {
                parsed
            }
        }
        val msgId = obj.optString("message_id", "").trim()
            .ifEmpty { obj.optString("id", "").trim() }
        val errorCode = obj.optNullString("error_code")?.trim()?.uppercase(Locale.ROOT)
        val rawDeliveryError = obj.optNullString("delivery_error") ?: obj.optNullString("error_message")
        val resolvedDeliveryError = errorCode?.let { code ->
            BackendHttpClient.HOME_PROFILE_CRM_CODE_MESSAGES[code]
                ?: rawDeliveryError
                ?: BackendHttpClient.mapHttpError(502, code, null).message
        } ?: rawDeliveryError
        return CrmInboxMessageItem(
            messageId = msgId,
            conversationId = obj.optNullString("conversation_id"),
            directionKind = directionKind,
            contentType = rawContentType,
            bodyText = obj.optNullString("body_text") ?: obj.optNullString("text"),
            senderAppUserId = obj.optNullString("sender_app_user_id") ?: obj.optNullString("actor_app_user_id"),
            senderDisplayName = obj.optNullString("sender_display_name") ?: obj.optNullString("actor_display_name"),
            deliveryStatus = (obj.optNullString("delivery_status") ?: obj.optNullString("status"))?.uppercase(Locale.ROOT),
            deliveryError = resolvedDeliveryError,
            errorCode = errorCode,
            extractedPhoneNormalized = obj.optNullString("extracted_phone_normalized") ?: obj.optNullString("extracted_phone"),
            attachmentMeta = attachmentMeta,
            createdAt = obj.optString("created_at", "").trim().ifEmpty { obj.optString("sent_at", "").trim() }
        )
    }

    private fun parseFlexiblePhones(arr: JSONArray?): List<CrmContactPhoneItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<CrmContactPhoneItem>(arr.length())
        for (i in 0 until arr.length()) {
            if (arr.isNull(i)) continue
            when (val el = arr.opt(i)) {
                is JSONObject -> {
                    val norm = el.optString("phone_normalized", "").trim()
                        .ifEmpty { el.optString("phone", "").trim() }
                    if (norm.isNotEmpty()) {
                        out.add(
                            CrmContactPhoneItem(
                                contactPhoneId = el.optString("contact_phone_id", "p_$i"),
                                phoneNormalized = norm,
                                isPrimary = el.optBoolean("is_primary", i == 0),
                                isSharedPhone = el.optBoolean("is_shared_phone", false),
                                active = el.optBoolean("active", true)
                            )
                        )
                    }
                }
                is String -> {
                    val norm = el.trim()
                    if (norm.isNotEmpty()) {
                        out.add(
                            CrmContactPhoneItem(
                                contactPhoneId = "p_$i",
                                phoneNormalized = norm,
                                isPrimary = i == 0,
                                isSharedPhone = false,
                                active = true
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    fun parseThreadDetail(rootJson: JSONObject): CrmInboxThreadDetail {
        val data = rootJson.optJSONObject("data") ?: JSONObject()
        val conversation = data.optJSONObject("conversation")
            ?.let(::parseConversationSummary)
            ?.takeIf { it.conversationId.isNotEmpty() }

        val rawMessages = data.optJSONArray("messages")
            .mapObjects(::parseMessageItem)
            .filter { it.messageId.isNotEmpty() }

        val parsedEpochPairs = rawMessages.map { it to HomeContract.parseIsoInstantMillisOrNull(it.createdAt) }
        val orderedMessages = if (parsedEpochPairs.isNotEmpty() && parsedEpochPairs.all { it.second != null }) {
            parsedEpochPairs.sortedBy { it.second!! }.map { it.first }
        } else {
            rawMessages
        }

        val contactObj = data.optJSONObject("contact")
        val topPhones = parseFlexiblePhones(contactObj?.optJSONArray("phones") ?: data.optJSONArray("phones"))
        val contact = contactObj?.let { c ->
            val primary = c.optNullString("primary_phone")
                ?: topPhones.firstOrNull { it.isPrimary }?.phoneNormalized
                ?: topPhones.firstOrNull()?.phoneNormalized
            val cid = c.optString("contact_id", "").trim()
            if (cid.isEmpty() && c.optNullString("full_name") == null && primary == null) {
                null
            } else {
                CrmInboxThreadContact(
                    contactId = cid,
                    fullName = c.optNullString("full_name"),
                    primaryPhone = primary,
                    phones = topPhones,
                    doNotContact = c.optBoolean("do_not_contact", false),
                    desiredProjectId = c.optNullString("desired_project_id"),
                    desiredProjectName = c.optNullString("desired_project_name"),
                    workerId = c.optNullString("worker_id"),
                    workerCode = c.optNullString("worker_code")
                )
            }
        }

        val cycle = data.optJSONObject("cycle")?.let { cy ->
            val cycleId = cy.optString("care_cycle_id", "").trim()
            if (cycleId.isEmpty()) {
                null
            } else {
                CrmInboxThreadCycle(
                    careCycleId = cycleId,
                    queueState = cy.optString("queue_state", "").trim(),
                    stage = cy.optString("stage", "NEW").trim(),
                    assignedAppUserId = cy.optNullString("assigned_app_user_id"),
                    assignedDisplayName = cy.optNullString("assigned_display_name"),
                    targetProjectId = cy.optNullString("target_project_id"),
                    targetProjectName = cy.optNullString("target_project_name"),
                    version = cy.optInt("version", 1).coerceAtLeast(1),
                    tags = cy.optJSONArray("tags").mapObjects(CrmContract::parseTagRef).filter { it.tagId.isNotEmpty() }
                )
            }
        }

        val linkedWorker = CrmContract.parseLinkedWorkerProfile(data.optJSONObject("linked_worker_profile"))

        val freeWindowOpen = if (data.has("free_window_open") && !data.isNull("free_window_open")) {
            data.optBoolean("free_window_open", false)
        } else {
            conversation?.freeWindowOpen ?: false
        }
        val apiWindowOpen = if (data.has("api_window_open") && !data.isNull("api_window_open")) {
            data.optBoolean("api_window_open", false)
        } else {
            conversation?.apiWindowOpen ?: false
        }
        val humanActive = if (data.has("human_active") && !data.isNull("human_active")) {
            data.optBoolean("human_active", false)
        } else {
            conversation?.humanActive ?: false
        }
        val slaBreached = if (data.has("sla_breached") && !data.isNull("sla_breached")) {
            data.optBoolean("sla_breached", false)
        } else {
            conversation?.slaBreached ?: false
        }
        val inferredMasked = (contact?.primaryPhone?.contains('*') == true) ||
            (conversation?.primaryPhone?.contains('*') == true)
        val phoneMasked = if (data.has("phone_masked") && !data.isNull("phone_masked")) {
            data.optBoolean("phone_masked", false) || inferredMasked
        } else {
            (conversation?.phoneMasked ?: false) || inferredMasked
        }

        return CrmInboxThreadDetail(
            conversation = conversation,
            messages = orderedMessages,
            contact = contact,
            linkedWorkerProfile = linkedWorker,
            cycle = cycle,
            freeWindowOpen = freeWindowOpen,
            freeWindowExpiresAt = data.optNullString("window_free_until")
                ?: data.optNullString("free_window_expires_at")
                ?: data.optNullString("window_expires_at")
                ?: conversation?.freeWindowExpiresAt,
            apiWindowOpen = apiWindowOpen,
            apiWindowExpiresAt = data.optNullString("window_api_until")
                ?: data.optNullString("api_window_expires_at")
                ?: data.optNullString("cs_window_expires_at")
                ?: conversation?.apiWindowExpiresAt,
            humanActive = humanActive,
            humanActiveUntil = data.optNullString("human_active_until") ?: conversation?.humanActiveUntil,
            slaBreached = slaBreached,
            phoneMasked = phoneMasked
        )
    }

    /**
     * Parses `GET /api/crm/inbox/quick-replies` (`crm-inbox-contract.ts:441-459`):
     * `data.items` is `CrmQuickReplyProjectGroup[]` (`{ project_id, project_name, brief_id, customer_name, industrial_park_name, province_name, snippets: [{ command, title, body }] }`),
     * flattening nested `snippets` while also tolerating flat snippet payloads.
     */
    fun parseQuickReplies(rootJson: JSONObject): List<CrmInboxQuickReplySnippet> {
        val dataObj = rootJson.optJSONObject("data")
        val arr = rootJson.optJSONArray("data")
            ?: dataObj?.optJSONArray("items")
            ?: dataObj?.optJSONArray("quick_replies")
            ?: dataObj?.optJSONArray("snippets")
            ?: return emptyList()

        val flattened = ArrayList<CrmInboxQuickReplySnippet>()
        for (i in 0 until arr.length()) {
            val groupOrItem = arr.optJSONObject(i) ?: continue
            val projectId = groupOrItem.optNullString("project_id")
            val projectName = groupOrItem.optNullString("project_name")
            val briefId = groupOrItem.optNullString("brief_id")
            val customerName = groupOrItem.optNullString("customer_name")
            val industrialParkName = groupOrItem.optNullString("industrial_park_name")
            val provinceName = groupOrItem.optNullString("province_name")
            val nestedSnippets = groupOrItem.optJSONArray("snippets")

            if (nestedSnippets != null) {
                for (j in 0 until nestedSnippets.length()) {
                    val sn = nestedSnippets.optJSONObject(j) ?: continue
                    val rawCommand = (
                        sn.optNullString("command")
                            ?: sn.optNullString("shortcut")
                            ?: sn.optNullString("slash_command")
                            ?: sn.optNullString("code")
                        ).orEmpty().trim().removePrefix("/")
                    val body = (
                        sn.optNullString("body")
                            ?: sn.optNullString("body_text")
                            ?: sn.optNullString("content")
                        ).orEmpty().trim()
                    if (body.isEmpty()) continue
                    val id = sn.optNullString("quick_reply_id")
                        ?: sn.optNullString("snippet_id")
                        ?: "${projectId ?: "global"}_${rawCommand.ifEmpty { j.toString() }}"
                    flattened.add(
                        CrmInboxQuickReplySnippet(
                            quickReplyId = id,
                            shortcut = rawCommand,
                            title = sn.optNullString("title") ?: sn.optNullString("label") ?: rawCommand,
                            body = body,
                            projectId = projectId,
                            projectName = projectName,
                            briefId = briefId,
                            customerName = customerName,
                            industrialParkName = industrialParkName,
                            provinceName = provinceName,
                            active = sn.optBoolean("active", groupOrItem.optBoolean("active", true))
                        )
                    )
                }
            } else {
                val rawShortcut = (
                    groupOrItem.optNullString("command")
                        ?: groupOrItem.optNullString("shortcut")
                        ?: groupOrItem.optNullString("slash_command")
                        ?: groupOrItem.optNullString("code")
                    ).orEmpty().trim().removePrefix("/")
                val body = (
                    groupOrItem.optNullString("body")
                        ?: groupOrItem.optNullString("body_text")
                        ?: groupOrItem.optNullString("content")
                    ).orEmpty().trim()
                if (body.isEmpty()) continue
                val id = groupOrItem.optNullString("quick_reply_id")
                    ?: groupOrItem.optNullString("snippet_id")
                    ?: groupOrItem.optNullString("id")
                    ?: "${projectId ?: "global"}_${rawShortcut.ifEmpty { i.toString() }}"
                flattened.add(
                    CrmInboxQuickReplySnippet(
                        quickReplyId = id,
                        shortcut = rawShortcut,
                        title = groupOrItem.optNullString("title") ?: groupOrItem.optNullString("label") ?: rawShortcut,
                        body = body,
                        projectId = projectId,
                        projectName = projectName,
                        briefId = briefId,
                        customerName = customerName,
                        industrialParkName = industrialParkName,
                        provinceName = provinceName,
                        active = groupOrItem.optBoolean("active", true)
                    )
                )
            }
        }
        return flattened.filter { it.quickReplyId.isNotEmpty() && it.body.isNotEmpty() }
    }
}

class CrmInboxService(
    private val httpClient: BackendHttpClient
) {
    // Protocol guard for all /api/crm/inbox/ POST mutations:
    // - Enforces UTF-8 JSON body <= 32,768 bytes
    // - Requires non-blank Idempotency-Key strictly in HTTP header (NEVER "idempotency_key" in JSON body!)
    // - BackendHttpClient automatically attaches Origin header and 0 disallowed authority headers.
    private suspend fun postInboxJson(
        path: String,
        bodyJson: JSONObject,
        idempotencyKey: String
    ): JSONObject {
        val cleanIdem = idempotencyKey.trim()
        if (cleanIdem.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "IDEMPOTENCY_KEY_INVALID",
                message = "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ. Vui lòng thử lại thao tác."
            )
        }
        bodyJson.remove("idempotency_key")
        val serializedBytes = bodyJson.toString().toByteArray(Charsets.UTF_8)
        if (serializedBytes.size > CrmInboxContract.MAX_REQUEST_BODY_BYTES) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 413,
                backendCode = "PAYLOAD_TOO_LARGE",
                message = "Dữ liệu gửi lên vượt quá giới hạn 32 KB."
            )
        }
        return httpClient.postJson(
            path = path,
            bodyJson = bodyJson,
            idempotencyKey = cleanIdem
        )
    }

    suspend fun fetchConversations(
        filter: CrmInboxConversationsFilter,
        canManageCrm: Boolean,
        clearSessionOn401: Boolean = true
    ): CrmInboxConversationsPage {
        val path = CrmInboxContract.buildConversationsQueryPath(filter, canManageCrm = canManageCrm)
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return CrmInboxContract.parseConversationsPage(json, canManageCrm = canManageCrm)
    }

    suspend fun fetchConversationThread(
        conversationId: String,
        limit: Int = 60,
        clearSessionOn401: Boolean = true
    ): CrmInboxThreadDetail {
        val path = CrmInboxContract.buildConversationThreadQueryPath(conversationId, limit = limit)
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return CrmInboxContract.parseThreadDetail(json)
    }

    suspend fun fetchEmbeddedThreadByCareCycle(
        careCycleId: String,
        limit: Int = 15,
        clearSessionOn401: Boolean = false
    ): CrmInboxThreadDetail {
        val path = CrmInboxContract.buildEmbeddedThreadQueryPath(careCycleId, limit = limit)
        val json = httpClient.getJson(pathWithQuery = path, clearSessionOn401 = clearSessionOn401)
        return CrmInboxContract.parseThreadDetail(json)
    }

    suspend fun fetchQuickReplies(
        clearSessionOn401: Boolean = false
    ): List<CrmInboxQuickReplySnippet> {
        val json = httpClient.getJson(
            pathWithQuery = "/api/crm/inbox/quick-replies",
            clearSessionOn401 = clearSessionOn401
        )
        return CrmInboxContract.parseQuickReplies(json)
    }

    suspend fun sendMessage(
        conversationId: String,
        rawBodyText: String,
        idempotencyKey: String
    ): CrmInboxSendMessageResult {
        val cleanBody = CrmInboxContract.sanitizeMessageBody(rawBodyText)
        if (cleanBody.isEmpty() || cleanBody.length > CrmInboxContract.MAX_MESSAGE_BODY_CHARS) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Nội dung tin nhắn phải có từ 1 đến 4.000 ký tự."
            )
        }
        val body = JSONObject()
            .put("body_text", cleanBody)
            .put("content_type", "TEXT")
        val json = postInboxJson(
            path = "/api/crm/inbox/conversations/${conversationId.trim()}/messages",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        val msgObj = data.optJSONObject("message") ?: data.takeIf { it.has("message_id") }
        val parsedMsg = msgObj?.let(CrmInboxContract::parseMessageItem)?.let { item ->
            if (item.bodyText.isNullOrBlank()) item.copy(bodyText = cleanBody) else item
        }
        return CrmInboxSendMessageResult(
            message = parsedMsg,
            conversationId = data.optString("conversation_id", conversationId.trim()),
            replayed = data.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    suspend fun assignConversation(
        conversationId: String,
        action: String, // "CLAIM" | "ASSIGN" | "REASSIGN"
        targetAppUserId: String? = null,
        idempotencyKey: String
    ): CrmInboxAssignResult {
        val normalizedAction = action.trim().uppercase(Locale.ROOT)
        if (normalizedAction !in setOf("CLAIM", "ASSIGN", "REASSIGN")) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Thao tác phân công hội thoại không hợp lệ."
            )
        }
        val body = JSONObject().put("action", normalizedAction)
        if (normalizedAction != "CLAIM") {
            val cleanTarget = targetAppUserId?.trim().orEmpty()
            if (cleanTarget.isEmpty()) {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 400,
                    backendCode = "CRM_TARGET_USER_INVALID",
                    message = "Vui lòng chọn nhân viên phụ trách."
                )
            }
            body.put("target_app_user_id", cleanTarget)
        }
        val json = postInboxJson(
            path = "/api/crm/inbox/conversations/${conversationId.trim()}/assign",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmInboxAssignResult(
            conversationId = data.optNullString("conversation_id") ?: conversationId.trim(),
            careCycleId = data.optNullString("care_cycle_id"),
            queueState = data.optNullString("queue_state"),
            assignedAppUserId = data.optNullString("assigned_app_user_id"),
            assignedDisplayName = data.optNullString("assigned_display_name"),
            replayed = data.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    suspend fun claimNextConversation(
        idempotencyKey: String
    ): CrmInboxAssignResult {
        val body = JSONObject().put("action", "CLAIM")
        val json = postInboxJson(
            path = "/api/crm/inbox/conversations/next/assign",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        val nestedConvId = data.optJSONObject("conversation")?.optNullString("conversation_id")
        return CrmInboxAssignResult(
            conversationId = data.optNullString("conversation_id") ?: nestedConvId,
            careCycleId = data.optNullString("care_cycle_id"),
            queueState = data.optNullString("queue_state"),
            assignedAppUserId = data.optNullString("assigned_app_user_id"),
            assignedDisplayName = data.optNullString("assigned_display_name"),
            replayed = data.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    suspend fun attachPhone(
        conversationId: String,
        rawPhone: String,
        isSharedPhone: Boolean = false,
        idempotencyKey: String
    ): CrmInboxAttachPhoneResult {
        val normalized = CrmContract.normalizeVietnamPhoneOrNull(rawPhone)
            ?: throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "CRM_VALIDATION_ERROR",
                message = "Số điện thoại Việt Nam không hợp lệ."
            )
        val body = JSONObject()
            .put("phone", normalized)
            .put("is_shared_phone", isSharedPhone)
        val json = postInboxJson(
            path = "/api/crm/inbox/conversations/${conversationId.trim()}/attach-phone",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmInboxAttachPhoneResult(
            conversationId = data.optString("conversation_id", conversationId.trim()),
            contactId = data.optNullString("contact_id"),
            careCycleId = data.optNullString("care_cycle_id"),
            phoneNormalized = data.optNullString("phone_normalized") ?: normalized,
            reassignedToProtectedOwner = data.optBoolean("reassigned_to_protected_owner", false),
            assignedDisplayName = data.optNullString("assigned_display_name")
                ?: data.optNullString("protected_owner_display_name"),
            replayed = data.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    suspend fun sendZnsInvite(
        input: CrmInboxZnsInviteInput,
        idempotencyKey: String
    ): CrmInboxZnsInviteResult {
        val normalizedPhone = CrmContract.normalizeVietnamPhoneOrNull(input.phone)
            ?: throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ZNS_PHONE_NOT_AVAILABLE",
                message = "Hồ sơ chưa có số điện thoại hợp lệ để gửi lời mời ZNS."
            )
        val body = JSONObject().put("phone", normalizedPhone)
        input.careCycleId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("care_cycle_id", it) }
        input.contactId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("contact_id", it) }
        input.channelAccountId?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("channel_account_id", it) }

        val json = postInboxJson(
            path = "/api/crm/inbox/zns-invite",
            bodyJson = body,
            idempotencyKey = idempotencyKey
        )
        val data = json.optJSONObject("data") ?: JSONObject()
        return CrmInboxZnsInviteResult(
            conversationId = data.optNullString("conversation_id"),
            messageId = data.optNullString("message_id"),
            replayed = data.optBoolean("replayed", json.optBoolean("replayed", false))
        )
    }

    suspend fun markConversationRead(
        conversationId: String,
        readThroughAtIso: String
    ): Int? {
        val cleanConvId = conversationId.trim()
        val cleanIso = readThroughAtIso.trim()
        if (cleanConvId.isEmpty() || cleanIso.isEmpty()) return null
        val path = CrmPushContract.buildConversationReadPath(cleanConvId)
        val body = CrmPushContract.buildConversationReadPayload(cleanIso)
        val json = httpClient.postJson(
            path = path,
            bodyJson = body,
            requireOkTrue = false,
            clearSessionOn401 = false
        )
        val data = json.optJSONObject("data")
        return when {
            data != null && data.has("unread_count") && !data.isNull("unread_count") ->
                data.optInt("unread_count", 0).coerceAtLeast(0)
            json.has("unread_count") && !json.isNull("unread_count") ->
                json.optInt("unread_count", 0).coerceAtLeast(0)
            else -> null
        }
    }
}

/**
 * Device-local read watermark store for CRM Omnichannel Inbox (PA 2B).
 * Strictly isolated per `(serverBaseUrl, actorAppUserId)` and stores ONLY server UTC epoch-millis watermarks
 * (never device clock) so read badges clear immediately on open and reappear if a newer customer message arrives.
 */
class CrmInboxLocalReadStore(
    private val prefs: SharedPreferences,
    private val maxEntriesPerScope: Int = 500
) {
    private val lock = Any()

    companion object {
        fun buildScopeStorageKey(serverBaseUrl: String, actorAppUserId: String): String? {
            val cleanHost = serverBaseUrl.trim().trimEnd('/').lowercase(Locale.ROOT)
            val cleanActor = actorAppUserId.trim().lowercase(Locale.ROOT)
            if (cleanHost.isEmpty() || cleanActor.isEmpty()) return null
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("$cleanHost|$cleanActor".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(24)
            return "crm_inbox_read_v1_$digest"
        }
    }

    fun loadWatermarks(serverBaseUrl: String, actorAppUserId: String): Map<String, Long> {
        val scopeKey = buildScopeStorageKey(serverBaseUrl, actorAppUserId) ?: return emptyMap()
        synchronized(lock) {
            val raw = prefs.getString(scopeKey, null) ?: return emptyMap()
            return runCatching {
                val json = JSONObject(raw)
                val out = LinkedHashMap<String, Long>()
                val keys = json.keys()
                while (keys.hasNext()) {
                    val convId = keys.next().trim()
                    val ts = json.optLong(convId, 0L)
                    if (convId.isNotEmpty() && ts > 0L) {
                        out[convId] = ts
                    }
                }
                out
            }.getOrDefault(emptyMap())
        }
    }

    fun recordWatermark(
        serverBaseUrl: String,
        actorAppUserId: String,
        conversationId: String,
        serverTimestampMs: Long
    ): Map<String, Long> {
        val scopeKey = buildScopeStorageKey(serverBaseUrl, actorAppUserId) ?: return emptyMap()
        synchronized(lock) {
            val current = loadWatermarks(serverBaseUrl, actorAppUserId)
            val merged = CrmInboxContract.mergeReadWatermark(
                current = current,
                conversationId = conversationId,
                serverTimestampMs = serverTimestampMs,
                maxEntries = maxEntriesPerScope
            )
            if (merged !== current && merged != current) {
                val json = JSONObject()
                merged.forEach { (id, ts) -> json.put(id, ts) }
                prefs.edit().putString(scopeKey, json.toString()).apply()
            }
            return merged
        }
    }
}
