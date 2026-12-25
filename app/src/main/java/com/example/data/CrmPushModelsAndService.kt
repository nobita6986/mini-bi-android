package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.resume

data class CrmPushPayload(
    val eventType: String, // "crm_inbox_message" | "crm_inbox_assigned" | "crm_inbox_sync"
    val conversationId: String,
    val careCycleId: String?,
    val channelKind: String, // "ZALO_OA" | "FACEBOOK_PAGE"
    val senderName: String,
    val messagePreview: String,
    val messageId: String?,
    val sentAtIso: String?,
    val unreadCount: Int,
    val conversationUnreadCount: Int,
    val canQuickReply: Boolean,
    val serverHost: String?
)

data class AssetPushPayload(
    val eventType: String, // "asset_handover_pending" | "asset_handover_acknowledged"
    val assetId: String?,
    val assetCode: String?,
    val holdingId: String?,
    val title: String,
    val body: String,
    val deepLinkPath: String,
    val serverHost: String?
)

object CrmPushContract {
    const val PLATFORM_ANDROID_FCM = "android_fcm"
    const val PUSH_DEVICES_PATH = "/api/push/devices"

    const val EVENT_CRM_INBOX_MESSAGE = "crm_inbox_message"
    const val EVENT_CRM_INBOX_ASSIGNED = "crm_inbox_assigned"
    const val EVENT_CRM_INBOX_SYNC = "crm_inbox_sync"

    const val EVENT_ASSET_HANDOVER_PENDING = "asset_handover_pending"
    const val EVENT_ASSET_HANDOVER_ACKNOWLEDGED = "asset_handover_acknowledged"

    val KNOWN_EVENT_TYPES: Set<String> = setOf(
        EVENT_CRM_INBOX_MESSAGE,
        EVENT_CRM_INBOX_ASSIGNED,
        EVENT_CRM_INBOX_SYNC
    )

    val KNOWN_ASSET_EVENT_TYPES: Set<String> = setOf(
        EVENT_ASSET_HANDOVER_PENDING,
        EVENT_ASSET_HANDOVER_ACKNOWLEDGED
    )

    const val CHANNEL_ID_CRM_INBOX = "crm_inbox_messages"
    const val CHANNEL_ID_ASSET_NOTIFICATIONS = "hrp_bi_asset_notifications"
    const val GROUP_KEY_CRM_INBOX = "vn.hrpartner.bi.CRM_INBOX_GROUP"
    const val SUMMARY_NOTIFICATION_ID = 41_000
    const val ASSET_NOTIFICATION_BASE_ID = 52_000
    const val KEY_CRM_QUICK_REPLY = "key_crm_quick_reply"
    const val SHORTCUT_ID_PREFIX = "crm_conv_"
    const val SHORTCUT_CATEGORY_CRM_INBOX = "vn.hrpartner.bi.category.CRM_INBOX_CONVERSATION"

    const val ACTION_OPEN_CRM_INBOX_CONVERSATION = "vn.hrpartner.bi.ACTION_OPEN_CRM_INBOX_CONVERSATION"
    const val ACTION_CRM_QUICK_REPLY = "vn.hrpartner.bi.ACTION_CRM_QUICK_REPLY"
    const val ACTION_OPEN_MY_ASSETS = "vn.hrpartner.bi.ACTION_OPEN_MY_ASSETS"

    const val EXTRA_CONVERSATION_ID = "extra_crm_conversation_id"
    const val EXTRA_CARE_CYCLE_ID = "extra_crm_care_cycle_id"
    const val EXTRA_SENDER_NAME = "extra_crm_sender_name"
    const val EXTRA_CHANNEL_KIND = "extra_crm_channel_kind"
    const val EXTRA_NOTIFICATION_ID = "extra_crm_notification_id"
    const val EXTRA_SHORTCUT_ID = "extra_crm_shortcut_id"
    const val EXTRA_FROM_BUBBLE = "extra_crm_from_bubble"
    const val EXTRA_SERVER_HOST = "extra_crm_server_host"

    const val EXTRA_OPEN_MY_ASSETS = "extra_open_my_assets"
    const val EXTRA_ASSET_ID = "extra_asset_id"
    const val EXTRA_ASSET_CODE = "extra_asset_code"
    const val EXTRA_HOLDING_ID = "extra_holding_id"
    const val EXTRA_ASSET_DEEP_LINK_PATH = "extra_asset_deep_link_path"

    fun isEligibleForPush(actor: AppActor?, crmAccess: CrmAccess?): Boolean {
        if (actor == null || actor.isPartner) return false
        if (crmAccess?.isPureBodViewer == true) return false
        if (crmAccess != null &&
            crmAccess.roles.any { it.equals("CRM_BOD_VIEWER", ignoreCase = true) } &&
            !crmAccess.canOperateLeads &&
            !crmAccess.canManageCrm &&
            !crmAccess.canResolveDisputes
        ) {
            return false
        }
        return true
    }

    /**
     * Device-level FCM token registration eligibility (`POST /api/push/devices`):
     * All internal non-partner HRP actors (including BoD accounts receiving Asset Handover push)
     * register their FCM token, while CRM-only notifications remain gated by `isEligibleForPush`.
     */
    fun isEligibleForDevicePushRegistration(actor: AppActor?): Boolean {
        return actor != null && !actor.isPartner && actor.appUserId.trim().isNotEmpty()
    }

    fun shortcutIdForConversation(conversationId: String): String =
        "$SHORTCUT_ID_PREFIX${conversationId.trim()}"

    fun notificationIdForConversation(conversationId: String): Int {
        val clean = conversationId.trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        val positive = ((digest[0].toInt() and 0x7F) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        return SUMMARY_NOTIFICATION_ID + 1 + (positive % 8_999)
    }

    fun notificationIdForAssetPush(payload: AssetPushPayload): Int {
        val seed = listOfNotNull(
            payload.holdingId?.takeIf { it.isNotBlank() },
            payload.assetId?.takeIf { it.isNotBlank() },
            payload.assetCode?.takeIf { it.isNotBlank() },
            payload.eventType
        ).joinToString(":")
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val positive = ((digest[0].toInt() and 0x7F) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        return ASSET_NOTIFICATION_BASE_ID + 1 + (positive % 7_999)
    }

    fun buildRegisterDevicePayload(
        deviceId: String,
        pushToken: String,
        appBundleId: String = BuildConfig.APPLICATION_ID,
        appVersion: String = BuildConfig.VERSION_NAME
    ): JSONObject = JSONObject().apply {
        put("platform", PLATFORM_ANDROID_FCM)
        put("device_id", deviceId.trim())
        put("push_token", pushToken.trim())
        put("app_bundle_id", appBundleId.trim().ifEmpty { BackendHttpClient.APP_ID_HEADER_VALUE })
        put("app_version", appVersion.trim())
    }

    fun buildUnregisterDevicePath(deviceId: String): String {
        val built = "https://placeholder.local$PUSH_DEVICES_PATH".toHttpUrl().newBuilder()
            .addQueryParameter("platform", PLATFORM_ANDROID_FCM)
            .addQueryParameter("device_id", deviceId.trim())
            .build()
        return "${built.encodedPath}?${built.encodedQuery}"
    }

    fun buildConversationReadPath(conversationId: String): String {
        val built = "https://placeholder.local/api/crm/inbox/conversations".toHttpUrl().newBuilder()
            .addPathSegment(conversationId.trim())
            .addPathSegment("read")
            .build()
        return built.encodedPath
    }

    fun buildConversationReadPayload(readThroughAtIso: String): JSONObject =
        JSONObject().put("read_through_at", readThroughAtIso.trim())

    fun formatUtcIso8601(epochMillis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(epochMillis))
    }

    /**
     * Forward-compatible parser for FCM data-only payloads (`crm_inbox_message`, `crm_inbox_assigned`, `crm_inbox_sync`).
     * Unknown extra keys from future Backend releases are safely ignored.
     */
    fun parseFcmDataPayload(data: Map<String, String>): CrmPushPayload? {
        val rawEventType = data["event_type"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (rawEventType !in KNOWN_EVENT_TYPES) return null

        val conversationId = data["conversation_id"]?.trim().orEmpty()
        if (rawEventType != EVENT_CRM_INBOX_SYNC && conversationId.isEmpty()) {
            return null
        }

        val careCycleId = data["care_cycle_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val rawChannelKind = data["channel_kind"]?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val channelKind = when (rawChannelKind) {
            "FACEBOOK_PAGE", "FACEBOOK" -> "FACEBOOK_PAGE"
            "ZALO_OA", "ZALO", "" -> "ZALO_OA"
            else -> rawChannelKind
        }
        val senderName = data["sender_name"]?.trim()?.takeIf { it.isNotEmpty() } ?: "Khách hàng"
        val defaultPreview = when (rawEventType) {
            EVENT_CRM_INBOX_ASSIGNED -> "Bạn vừa được giao phụ trách hội thoại mới"
            else -> "Tin nhắn mới từ khách hàng"
        }
        val messagePreview = data["message_preview"]?.trim()?.takeIf { it.isNotEmpty() } ?: defaultPreview
        val messageId = data["message_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val sentAtIso = data["sent_at"]?.trim()?.takeIf { it.isNotEmpty() }
        val unreadCount = data["unread_count"]?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val conversationUnreadCount = data["conversation_unread_count"]?.trim()?.toIntOrNull()?.coerceAtLeast(0)
            ?: if (rawEventType == EVENT_CRM_INBOX_SYNC) 0 else 1
        val canQuickReply = data["can_quick_reply"]?.trim().equals("true", ignoreCase = true)
        val serverHost = data["server_host"]?.trim()?.takeIf { it.isNotEmpty() }

        return CrmPushPayload(
            eventType = rawEventType,
            conversationId = conversationId,
            careCycleId = careCycleId,
            channelKind = channelKind,
            senderName = senderName,
            messagePreview = messagePreview,
            messageId = messageId,
            sentAtIso = sentAtIso,
            unreadCount = unreadCount,
            conversationUnreadCount = conversationUnreadCount,
            canQuickReply = canQuickReply,
            serverHost = serverHost
        )
    }

    /**
     * Forward-compatible parser for Asset Handover FCM data-only payloads
     * (`asset_handover_pending`, `asset_handover_acknowledged`).
     */
    fun parseAssetFcmDataPayload(data: Map<String, String>): AssetPushPayload? {
        val rawEventType = data["event_type"]?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (rawEventType !in KNOWN_ASSET_EVENT_TYPES) return null

        val assetId = data["asset_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val assetCode = data["asset_code"]?.trim()?.takeIf { it.isNotEmpty() }
        val holdingId = data["holding_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val defaultTitle = if (rawEventType == EVENT_ASSET_HANDOVER_PENDING) {
            "Bàn giao tài sản & CCDC mới"
        } else {
            "Đã xác nhận bàn giao tài sản"
        }
        val title = data["title"]?.trim()?.takeIf { it.isNotEmpty() } ?: defaultTitle
        val defaultBody = buildString {
            if (!assetCode.isNullOrEmpty()) {
                append("Mã tài sản: ").append(assetCode).append(" — ")
            }
            append(
                if (rawEventType == EVENT_ASSET_HANDOVER_PENDING) {
                    "Vui lòng mở ứng dụng để kiểm tra và xác nhận nhận bàn giao."
                } else {
                    "Bàn giao tài sản đã được người nhận xác nhận trên hệ thống."
                }
            )
        }
        val body = data["body"]?.trim()?.takeIf { it.isNotEmpty() } ?: defaultBody
        val deepLinkPath = data["deep_link_path"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: "/assets?tab=my-holdings"
        val serverHost = data["server_host"]?.trim()?.takeIf { it.isNotEmpty() }

        return AssetPushPayload(
            eventType = rawEventType,
            assetId = assetId,
            assetCode = assetCode,
            holdingId = holdingId,
            title = title,
            body = body,
            deepLinkPath = deepLinkPath,
            serverHost = serverHost
        )
    }

    /**
     * Checks whether the FCM payload's `server_host` matches the app's configured BI server URL.
     * Blank/absent `server_host` passes forward-compatibly.
     */
    fun doesServerHostMatch(payloadServerHost: String?, currentServerUrl: String): Boolean {
        val rawPayloadHost = payloadServerHost?.trim().orEmpty()
        if (rawPayloadHost.isEmpty()) return true
        val currentUrl = currentServerUrl.trim().toHttpUrlOrNull() ?: return false

        val normalizedPayloadUrl = if (rawPayloadHost.contains("://")) {
            rawPayloadHost.toHttpUrlOrNull()
        } else {
            "https://$rawPayloadHost".toHttpUrlOrNull()
        } ?: return false

        if (!normalizedPayloadUrl.host.equals(currentUrl.host, ignoreCase = true)) {
            return false
        }
        val payloadHadExplicitPort = rawPayloadHost.substringAfter("://", rawPayloadHost)
            .substringBefore('/')
            .contains(':')
        if (payloadHadExplicitPort) {
            return normalizedPayloadUrl.port == currentUrl.port
        }
        return true
    }
}

internal data class PersistedPushDeviceState(
    val deviceId: String,
    val cachedFcmToken: String? = null,
    val registeredHost: String? = null,
    val registeredAppUserId: String? = null,
    val registeredPushToken: String? = null,
    val activeSessionUserId: String? = null,
    val activeSessionIsPartner: Boolean = false,
    val activeSessionIsPureBodViewer: Boolean = false
)

/**
 * Hardware-backed AES-256-GCM encrypted persistence for stable per-install `device_id` UUID,
 * push registration dedupe tuple `(serverHost, appUserId, pushToken)`, and non-PII push session
 * eligibility flags (stored in `noBackupFilesDir` so it never transfers across reinstalls/backups).
 */
class PushDeviceStateStore(
    private val storageFile: File,
    private val cipher: CookieCipher = AndroidKeystoreAesGcmCipher()
) {
    private val lock = Any()
    private var loaded = false
    private var state: PersistedPushDeviceState? = null

    private fun ensureLoadedLocked(): PersistedPushDeviceState {
        val existing = state
        if (loaded && existing != null) return existing
        loaded = true
        if (storageFile.exists() && storageFile.isFile && storageFile.length() > 0L) {
            val parsed = runCatching {
                val plain = cipher.decrypt(storageFile.readBytes()).toString(Charsets.UTF_8)
                val obj = JSONObject(plain)
                val id = obj.optString("device_id", "").trim()
                if (id.isEmpty()) null else {
                    fun optStr(k: String): String? =
                        if (obj.isNull(k)) null else obj.optString(k, "").trim().ifEmpty { null }
                    PersistedPushDeviceState(
                        deviceId = id,
                        cachedFcmToken = optStr("cached_fcm_token"),
                        registeredHost = optStr("registered_host"),
                        registeredAppUserId = optStr("registered_app_user_id"),
                        registeredPushToken = optStr("registered_push_token"),
                        activeSessionUserId = optStr("active_session_user_id"),
                        activeSessionIsPartner = obj.optBoolean("active_session_is_partner", false),
                        activeSessionIsPureBodViewer = obj.optBoolean("active_session_is_pure_bod_viewer", false)
                    )
                }
            }.getOrNull()
            if (parsed != null) {
                state = parsed
                return parsed
            }
        }
        val created = PersistedPushDeviceState(deviceId = UUID.randomUUID().toString())
        state = created
        persistLocked(created)
        return created
    }

    private fun persistLocked(next: PersistedPushDeviceState) {
        val obj = JSONObject().apply {
            put("version", 1)
            put("device_id", next.deviceId)
            put("cached_fcm_token", next.cachedFcmToken ?: JSONObject.NULL)
            put("registered_host", next.registeredHost ?: JSONObject.NULL)
            put("registered_app_user_id", next.registeredAppUserId ?: JSONObject.NULL)
            put("registered_push_token", next.registeredPushToken ?: JSONObject.NULL)
            put("active_session_user_id", next.activeSessionUserId ?: JSONObject.NULL)
            put("active_session_is_partner", next.activeSessionIsPartner)
            put("active_session_is_pure_bod_viewer", next.activeSessionIsPureBodViewer)
        }
        runCatching {
            storageFile.parentFile?.mkdirs()
            val encrypted = cipher.encrypt(obj.toString().toByteArray(Charsets.UTF_8))
            val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmp.writeBytes(encrypted)
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeBytes(encrypted)
                runCatching { tmp.delete() }
            }
        }
    }

    internal fun snapshot(): PersistedPushDeviceState = synchronized(lock) { ensureLoadedLocked() }

    fun getOrCreateDeviceId(): String = snapshot().deviceId

    fun getCachedFcmToken(): String? = snapshot().cachedFcmToken

    fun saveCachedFcmToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return
        synchronized(lock) {
            val cur = ensureLoadedLocked()
            if (cur.cachedFcmToken != clean) {
                val next = cur.copy(cachedFcmToken = clean)
                state = next
                persistLocked(next)
            }
        }
    }

    fun recordSessionEligibility(
        appUserId: String?,
        isPartner: Boolean,
        isPureBodViewer: Boolean
    ) {
        val cleanUser = appUserId?.trim()?.takeIf { it.isNotEmpty() }
        synchronized(lock) {
            val cur = ensureLoadedLocked()
            val next = cur.copy(
                activeSessionUserId = cleanUser,
                activeSessionIsPartner = isPartner,
                activeSessionIsPureBodViewer = isPureBodViewer
            )
            if (next != cur) {
                state = next
                persistLocked(next)
            }
        }
    }

    fun isRegisteredFor(serverHost: String, appUserId: String, pushToken: String): Boolean {
        val cur = snapshot()
        return cur.registeredHost.equals(serverHost.trim().trimEnd('/'), ignoreCase = true) &&
            cur.registeredAppUserId.equals(appUserId.trim(), ignoreCase = true) &&
            cur.registeredPushToken == pushToken.trim()
    }

    fun recordRegistered(serverHost: String, appUserId: String, pushToken: String) {
        synchronized(lock) {
            val cur = ensureLoadedLocked()
            val next = cur.copy(
                cachedFcmToken = pushToken.trim(),
                registeredHost = serverHost.trim().trimEnd('/'),
                registeredAppUserId = appUserId.trim(),
                registeredPushToken = pushToken.trim()
            )
            state = next
            persistLocked(next)
        }
    }

    fun clearRegistrationKeepDeviceIdAndEligibility() {
        synchronized(lock) {
            val cur = ensureLoadedLocked()
            val next = cur.copy(
                registeredHost = null,
                registeredAppUserId = null,
                registeredPushToken = null
            )
            if (next != cur) {
                state = next
                persistLocked(next)
            }
        }
    }

    fun clearRegistrationAndSessionKeepDeviceId(): Boolean {
        synchronized(lock) {
            val cur = ensureLoadedLocked()
            val hadRegistration = !cur.registeredHost.isNullOrBlank() &&
                !cur.registeredAppUserId.isNullOrBlank() &&
                !cur.registeredPushToken.isNullOrBlank()
            val next = cur.copy(
                registeredHost = null,
                registeredAppUserId = null,
                registeredPushToken = null,
                activeSessionUserId = null,
                activeSessionIsPartner = false,
                activeSessionIsPureBodViewer = false
            )
            state = next
            persistLocked(next)
            return hadRegistration
        }
    }
}

class PushDeviceService(
    private val httpClient: BackendHttpClient
) {
    suspend fun registerDevice(
        deviceId: String,
        pushToken: String,
        appBundleId: String = BuildConfig.APPLICATION_ID,
        appVersion: String = BuildConfig.VERSION_NAME
    ): JSONObject {
        val cleanDeviceId = deviceId.trim()
        val cleanToken = pushToken.trim()
        require(cleanDeviceId.isNotEmpty()) { "device_id must not be blank" }
        require(cleanToken.isNotEmpty()) { "push_token must not be blank" }
        val payload = CrmPushContract.buildRegisterDevicePayload(
            deviceId = cleanDeviceId,
            pushToken = cleanToken,
            appBundleId = appBundleId,
            appVersion = appVersion
        )
        return httpClient.postJson(
            path = CrmPushContract.PUSH_DEVICES_PATH,
            bodyJson = payload,
            requireOkTrue = false,
            clearSessionOn401 = false
        )
    }

    suspend fun unregisterDevice(deviceId: String) {
        val cleanDeviceId = deviceId.trim()
        if (cleanDeviceId.isEmpty()) return
        val path = CrmPushContract.buildUnregisterDevicePath(cleanDeviceId)
        httpClient.deleteNoContent(path)
    }
}

class PushDeviceSyncManager(
    private val context: Context,
    val stateStore: PushDeviceStateStore,
    val pushDeviceService: PushDeviceService,
    private val serverUrlProvider: suspend () -> String,
    private val activeActorProvider: () -> AppActor?,
    private val hasStoredCookiesProvider: (String) -> Boolean,
    private val fcmTokenProvider: suspend () -> String? = { fetchFirebaseMessagingTokenSafely(context) },
    private val onClearCrmNotificationsAndShortcuts: () -> Unit = {
        CrmPushNotificationManager.cancelAllCrmNotificationsAndShortcuts(context)
    },
    private val appBundleId: String = BuildConfig.APPLICATION_ID,
    private val appVersion: String = BuildConfig.VERSION_NAME
) {
    private val syncMutex = Mutex()

    companion object {
        /**
         * Strictly safe when `google-services.json` is absent (GitHub Actions CI & Robolectric tests):
         * checks `FirebaseApp.getApps(context).isNotEmpty()` inside `runCatching` before touching `FirebaseMessaging`.
         */
        @Suppress("DEPRECATION")
        suspend fun fetchFirebaseMessagingTokenSafely(context: Context): String? {
            return runCatching {
                val appContext = context.applicationContext
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    return@runCatching null
                }
                suspendCancellableCoroutine<String?> { cont ->
                    FirebaseMessaging.getInstance().token
                        .addOnSuccessListener { token ->
                            if (cont.isActive) {
                                cont.resume(token?.trim()?.takeIf { it.isNotEmpty() })
                            }
                        }
                        .addOnFailureListener {
                            if (cont.isActive) {
                                cont.resume(null)
                            }
                        }
                }
            }.getOrNull()
        }
    }

    fun getDeviceId(): String = stateStore.getOrCreateDeviceId()

    fun isActiveSessionPureBodViewer(): Boolean = stateStore.snapshot().activeSessionIsPureBodViewer

    fun getActiveSessionUserId(): String? =
        activeActorProvider()?.appUserId ?: stateStore.snapshot().activeSessionUserId

    fun hasEligiblePersistedHrpSession(): Boolean {
        val snap = stateStore.snapshot()
        return !snap.activeSessionUserId.isNullOrBlank() &&
            !snap.activeSessionIsPartner &&
            !snap.activeSessionIsPureBodViewer
    }

    /**
     * Fail-closed CRM push/quick-reply session gate shared by `CrmFirebaseMessagingService` and `CrmPushReplyReceiver`.
     * When `liveActor != null`, requires `/api/crm/access` eligibility to be resolved for that exact `appUserId`
     * so `CRM_BOD_VIEWER` is blocked even before `/api/crm/access` returns.
     */
    fun isCurrentSessionEligibleForCrmPush(currentServerUrl: String): Boolean {
        val snap = stateStore.snapshot()
        val liveActor = activeActorProvider()
        return if (liveActor != null) {
            !liveActor.isPartner &&
                snap.activeSessionUserId.equals(liveActor.appUserId, ignoreCase = true) &&
                !snap.activeSessionIsPartner &&
                !snap.activeSessionIsPureBodViewer
        } else {
            !snap.activeSessionUserId.isNullOrBlank() &&
                !snap.activeSessionIsPartner &&
                !snap.activeSessionIsPureBodViewer &&
                hasStoredCookiesProvider(currentServerUrl)
        }
    }

    /**
     * Session gate for internal HRP Asset Handover push notifications (`asset_handover_pending`, `asset_handover_acknowledged`).
     * Allows all internal HRP staff accounts (`!isPartner`), while blocking external Partners and logged-out states.
     */
    fun isCurrentSessionEligibleForAssetPush(currentServerUrl: String): Boolean {
        val snap = stateStore.snapshot()
        val liveActor = activeActorProvider()
        return if (liveActor != null) {
            !liveActor.isPartner
        } else {
            !snap.activeSessionUserId.isNullOrBlank() &&
                !snap.activeSessionIsPartner &&
                hasStoredCookiesProvider(currentServerUrl)
        }
    }

    fun recordSessionEligibility(actor: AppActor?, crmAccess: CrmAccess?) {
        val isPureBod = crmAccess?.isPureBodViewer == true || (
            crmAccess != null &&
                crmAccess.roles.any { it.equals("CRM_BOD_VIEWER", ignoreCase = true) } &&
                !crmAccess.canOperateLeads &&
                !crmAccess.canManageCrm &&
                !crmAccess.canResolveDisputes
            )
        stateStore.recordSessionEligibility(
            appUserId = actor?.appUserId,
            isPartner = actor?.isPartner == true,
            isPureBodViewer = isPureBod
        )
    }

    /**
     * Registers or refreshes the device FCM token on `POST /api/push/devices` for all internal non-partner HRP actors
     * (including BoD accounts receiving Asset Handover push; never for `isPartner`),
     * deduplicated by `(serverHost, appUserId, pushToken)`.
     */
    suspend fun syncDeviceRegistration(
        actor: AppActor?,
        crmAccess: CrmAccess?,
        tokenOverride: String? = null,
        force: Boolean = false,
        preserveExistingSessionEligibility: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (!preserveExistingSessionEligibility) {
            recordSessionEligibility(actor, crmAccess)
        }
        if (!CrmPushContract.isEligibleForDevicePushRegistration(actor)) {
            syncMutex.withLock {
                stateStore.clearRegistrationKeepDeviceIdAndEligibility()
                runCatching { onClearCrmNotificationsAndShortcuts() }
            }
            return@withContext false
        }
        val cleanActorId = actor!!.appUserId.trim()
        if (cleanActorId.isEmpty()) return@withContext false

        syncMutex.withLock {
            val resolvedToken = tokenOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: runCatching { fcmTokenProvider() }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                ?: stateStore.getCachedFcmToken()
                ?: return@withLock false

            stateStore.saveCachedFcmToken(resolvedToken)
            val serverHost = runCatching { serverUrlProvider() }.getOrNull()?.trim()?.trimEnd('/').orEmpty()
            if (serverHost.isEmpty()) return@withLock false

            if (!force && stateStore.isRegisteredFor(serverHost, cleanActorId, resolvedToken)) {
                return@withLock false
            }

            return@withLock try {
                pushDeviceService.registerDevice(
                    deviceId = stateStore.getOrCreateDeviceId(),
                    pushToken = resolvedToken,
                    appBundleId = appBundleId,
                    appVersion = appVersion
                )
                stateStore.recordRegistered(
                    serverHost = serverHost,
                    appUserId = cleanActorId,
                    pushToken = resolvedToken
                )
                true
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                false
            }
        }
    }

    /**
     * Handles `FirebaseMessagingService.onNewToken(token)`: always persists the new token locally,
     * and pushes to `POST /api/push/devices` ONLY if an eligible HRP staff session is active.
     */
    suspend fun onNewFcmToken(
        newToken: String,
        crmAccessOverride: CrmAccess? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanToken = newToken.trim()
        if (cleanToken.isEmpty()) return@withContext false
        stateStore.saveCachedFcmToken(cleanToken)

        val liveActor = activeActorProvider()
        if (liveActor != null) {
            if (!CrmPushContract.isEligibleForDevicePushRegistration(liveActor)) {
                return@withContext false
            }
            if (crmAccessOverride != null) {
                return@withContext syncDeviceRegistration(
                    actor = liveActor,
                    crmAccess = crmAccessOverride,
                    tokenOverride = cleanToken,
                    force = false
                )
            }
            val snap = stateStore.snapshot()
            if (!snap.activeSessionUserId.equals(liveActor.appUserId, ignoreCase = true) ||
                snap.activeSessionIsPartner
            ) {
                return@withContext false
            }
            return@withContext syncDeviceRegistration(
                actor = liveActor,
                crmAccess = null,
                tokenOverride = cleanToken,
                force = false,
                preserveExistingSessionEligibility = true
            )
        }

        // Cold background service wakeup: only sync if persisted session is internal non-partner HRP staff AND cookies still exist
        val snap = stateStore.snapshot()
        val persistedUserId = snap.activeSessionUserId
        if (persistedUserId.isNullOrBlank() || snap.activeSessionIsPartner) {
            return@withContext false
        }
        val serverHost = runCatching { serverUrlProvider() }.getOrNull()?.trim()?.trimEnd('/').orEmpty()
        if (serverHost.isEmpty() || !hasStoredCookiesProvider(serverHost)) {
            return@withContext false
        }

        syncMutex.withLock {
            if (stateStore.isRegisteredFor(serverHost, persistedUserId, cleanToken)) {
                return@withLock false
            }
            return@withLock try {
                pushDeviceService.registerDevice(
                    deviceId = stateStore.getOrCreateDeviceId(),
                    pushToken = cleanToken,
                    appBundleId = appBundleId,
                    appVersion = appVersion
                )
                stateStore.recordRegistered(
                    serverHost = serverHost,
                    appUserId = persistedUserId,
                    pushToken = cleanToken
                )
                true
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                false
            }
        }
    }

    /**
     * Best-effort unregister on Logout / server switch / 401 session invalidation.
     * MUST be called BEFORE clearing session cookies so Backend can authorize `DELETE /api/push/devices`.
     * Always clears local registration dedupe state (preserving stable `device_id`) and cancels all
     * CRM notifications + dynamic shortcuts on the device.
     */
    suspend fun unregisterCurrentDeviceBestEffort(
        forceCall: Boolean = false,
        skipRemoteCall: Boolean = false
    ) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val snap = stateStore.snapshot()
            val liveActor = activeActorProvider()
            val deviceId = snap.deviceId
            val hadRegistration = stateStore.clearRegistrationAndSessionKeepDeviceId()
            val currentHost = runCatching { serverUrlProvider() }.getOrNull()?.trim()?.trimEnd('/').orEmpty()
            val shouldCallRemote = !skipRemoteCall &&
                (hadRegistration || forceCall) &&
                liveActor?.isPartner != true &&
                !snap.activeSessionIsPartner &&
                (liveActor == null ||
                    snap.registeredAppUserId == null ||
                    snap.registeredAppUserId.equals(liveActor.appUserId, ignoreCase = true)) &&
                currentHost.isNotEmpty() &&
                hasStoredCookiesProvider(currentHost)
            if (shouldCallRemote) {
                try {
                    pushDeviceService.unregisterDevice(deviceId)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                }
            }
            runCatching { onClearCrmNotificationsAndShortcuts() }
        }
    }
}
