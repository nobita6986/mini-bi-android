package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.LocusIdCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.CrmBubbleChatActivity
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface CrmPushForegroundEvent {
    data class RefreshConversation(
        val conversationId: String,
        val sentAtIso: String?,
        val eventType: String
    ) : CrmPushForegroundEvent

    data class SyncReadConversation(
        val conversationId: String,
        val unreadCount: Int
    ) : CrmPushForegroundEvent

    data class RefreshInboxList(
        val conversationId: String
    ) : CrmPushForegroundEvent

    data class RefreshAssetHoldings(
        val assetId: String?,
        val holdingId: String?,
        val eventType: String
    ) : CrmPushForegroundEvent
}

/**
 * In-process bridge tracking whichever CRM conversation thread is currently visible in the
 * foreground (either `MainActivity` or `CrmBubbleChatActivity`) so incoming FCM messages refresh
 * the open thread + sync read state instead of popping redundant banners.
 */
object CrmPushRuntimeBridge {
    private val foregroundOwners = ConcurrentHashMap<String, String>()
    private val _events = MutableSharedFlow<CrmPushForegroundEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<CrmPushForegroundEvent> = _events.asSharedFlow()

    fun registerForegroundConversation(ownerToken: String, conversationId: String) {
        val cleanOwner = ownerToken.trim()
        val cleanConv = conversationId.trim()
        if (cleanOwner.isNotEmpty() && cleanConv.isNotEmpty()) {
            foregroundOwners[cleanOwner] = cleanConv
        }
    }

    fun unregisterForegroundConversation(ownerToken: String) {
        val cleanOwner = ownerToken.trim()
        if (cleanOwner.isNotEmpty()) {
            foregroundOwners.remove(cleanOwner)
        }
    }

    fun isConversationInForeground(conversationId: String): Boolean {
        val cleanConv = conversationId.trim()
        if (cleanConv.isEmpty()) return false
        return foregroundOwners.values.any { it == cleanConv }
    }

    fun emit(event: CrmPushForegroundEvent) {
        _events.tryEmit(event)
    }

    internal fun clearForTest() {
        foregroundOwners.clear()
    }
}

internal data class CrmNotificationMessageEntry(
    val text: String,
    val timestampMs: Long,
    val fromSelf: Boolean,
    val messageId: String? = null
)

object CrmPushNotificationManager {
    private const val MAX_MESSAGES_PER_NOTIFICATION = 6
    private const val BUBBLE_DESIRED_HEIGHT_DP = 640

    private val lock = Any()
    private val activeConversations = LinkedHashMap<String, CrmPushPayload>()
    private val messageHistories = LinkedHashMap<String, MutableList<CrmNotificationMessageEntry>>()
    private val publishedShortcutIds = LinkedHashSet<String>()
    private val activeAssetNotificationIds = LinkedHashSet<Int>()

    private val AVATAR_PALETTE = intArrayOf(
        0xFF0369A1.toInt(), // Deep sky (Zalo OA feel)
        0xFF4338CA.toInt(), // Indigo (Fanpage feel)
        0xFF0F766E.toInt(), // Teal
        0xFFB45309.toInt(), // Amber
        0xFF7C3AED.toInt(), // Violet
        0xFFBE123C.toInt()  // Rose
    )

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val appContext = context.applicationContext
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CrmPushContract.CHANNEL_ID_CRM_INBOX)
            if (existing == null) {
                val channel = NotificationChannel(
                    CrmPushContract.CHANNEL_ID_CRM_INBOX,
                    "Tin nhắn khách hàng CRM",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo tin nhắn Zalo OA, Facebook Fanpage và bong bóng chat CRM"
                    setShowBadge(true)
                    enableVibration(true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        setAllowBubbles(true)
                    }
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun ensureAssetNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val appContext = context.applicationContext
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS)
            if (existing == null) {
                val channel = NotificationChannel(
                    CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS,
                    "Thông báo Tài sản & CCDC",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo bàn giao và xác nhận nhận tài sản, CCDC nội bộ HRP"
                    setShowBadge(true)
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun buildMainActivityAssetIntent(
        context: Context,
        payload: AssetPushPayload
    ): Intent {
        return Intent(context.applicationContext, MainActivity::class.java).apply {
            action = CrmPushContract.ACTION_OPEN_MY_ASSETS
            val encodedRef = Uri.encode(payload.holdingId ?: payload.assetId ?: payload.eventType)
            data = Uri.parse("hrpbi://assets/my-holdings/$encodedRef")
            putExtra(CrmPushContract.EXTRA_OPEN_MY_ASSETS, true)
            payload.assetId?.let { putExtra(CrmPushContract.EXTRA_ASSET_ID, it) }
            payload.assetCode?.let { putExtra(CrmPushContract.EXTRA_ASSET_CODE, it) }
            payload.holdingId?.let { putExtra(CrmPushContract.EXTRA_HOLDING_ID, it) }
            putExtra(CrmPushContract.EXTRA_ASSET_DEEP_LINK_PATH, payload.deepLinkPath)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    }

    fun showAssetHandoverNotification(
        context: Context,
        payload: AssetPushPayload
    ): Notification {
        val appContext = context.applicationContext
        ensureAssetNotificationChannel(appContext)
        val notificationId = CrmPushContract.notificationIdForAssetPush(payload)
        val tapIntent = buildMainActivityAssetIntent(appContext, payload)
        val tapPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setSubText("Tài sản & CCDC")
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()
        synchronized(lock) {
            activeAssetNotificationIds.add(notificationId)
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(notificationId, notification)
        }
        return notification
    }

    internal fun extractInitials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "KH"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "${parts.first().first()}${parts.last().first()}".uppercase(Locale.ROOT)
        }
    }

    fun createInitialsAvatarIcon(displayName: String, channelKind: String): IconCompat {
        val sizePx = 128
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = when (channelKind.trim().uppercase(Locale.ROOT)) {
            "FACEBOOK_PAGE", "FACEBOOK" -> AVATAR_PALETTE[1]
            else -> {
                val idx = (displayName.trim().hashCode() and 0x7FFFFFFF) % AVATAR_PALETTE.size
                AVATAR_PALETTE[idx]
            }
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        // Full-bleed background inside adaptive bitmap bounds so circular/squircle Bubble masks have zero white edges
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)

        val initials = extractInitials(displayName)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baselineY = (sizePx / 2f) - ((fm.ascent + fm.descent) / 2f)
        canvas.drawText(initials, sizePx / 2f, baselineY, textPaint)

        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    fun buildMainActivityConversationIntent(
        context: Context,
        conversationId: String,
        careCycleId: String? = null
    ): Intent {
        return Intent(context.applicationContext, MainActivity::class.java).apply {
            action = CrmPushContract.ACTION_OPEN_CRM_INBOX_CONVERSATION
            data = Uri.parse("hrpbi://crm/inbox/conversations/${Uri.encode(conversationId.trim())}")
            putExtra(CrmPushContract.EXTRA_CONVERSATION_ID, conversationId.trim())
            careCycleId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                putExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID, it)
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    }

    fun buildBubbleActivityIntent(
        context: Context,
        conversationId: String,
        senderName: String,
        channelKind: String,
        careCycleId: String? = null
    ): Intent {
        return Intent(context.applicationContext, CrmBubbleChatActivity::class.java).apply {
            action = CrmPushContract.ACTION_OPEN_CRM_INBOX_CONVERSATION
            data = Uri.parse("hrpbi://crm/bubble/conversations/${Uri.encode(conversationId.trim())}")
            putExtra(CrmPushContract.EXTRA_CONVERSATION_ID, conversationId.trim())
            putExtra(CrmPushContract.EXTRA_SENDER_NAME, senderName)
            putExtra(CrmPushContract.EXTRA_CHANNEL_KIND, channelKind)
            putExtra(CrmPushContract.EXTRA_FROM_BUBBLE, true)
            careCycleId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                putExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID, it)
            }
        }
    }

    fun buildConversationShortcut(
        context: Context,
        conversationId: String,
        senderName: String,
        channelKind: String,
        careCycleId: String? = null,
        avatarIcon: IconCompat = createInitialsAvatarIcon(senderName, channelKind)
    ): ShortcutInfoCompat {
        val appContext = context.applicationContext
        val cleanConvId = conversationId.trim()
        val shortcutId = CrmPushContract.shortcutIdForConversation(cleanConvId)
        val channelLabel = CrmInboxContract.channelBadgeLabelVi(channelKind)
        val customerPerson = Person.Builder()
            .setKey("crm_customer_$cleanConvId")
            .setName(senderName)
            .setIcon(avatarIcon)
            .setImportant(true)
            .build()
        val openIntent = buildMainActivityConversationIntent(appContext, cleanConvId, careCycleId)

        return ShortcutInfoCompat.Builder(appContext, shortcutId)
            .setShortLabel(senderName)
            .setLongLabel("$senderName · $channelLabel")
            .setIcon(avatarIcon)
            .setLongLived(true)
            .setPerson(customerPerson)
            .setCategories(setOf(CrmPushContract.SHORTCUT_CATEGORY_CRM_INBOX))
            .setIntent(openIntent)
            .build()
    }

    internal fun buildCrmInboxNotification(
        context: Context,
        payload: CrmPushPayload,
        messagesHistory: List<CrmNotificationMessageEntry>,
        onlyAlertOnce: Boolean = false
    ): Notification {
        val appContext = context.applicationContext
        val cleanConvId = payload.conversationId.trim()
        val notificationId = CrmPushContract.notificationIdForConversation(cleanConvId)
        val shortcutId = CrmPushContract.shortcutIdForConversation(cleanConvId)
        val channelLabel = CrmInboxContract.channelBadgeLabelVi(payload.channelKind)
        val avatarIcon = createInitialsAvatarIcon(payload.senderName, payload.channelKind)

        val mePerson = Person.Builder()
            .setKey("crm_agent_me")
            .setName("Bạn")
            .build()
        val customerPerson = Person.Builder()
            .setKey("crm_customer_$cleanConvId")
            .setName(payload.senderName)
            .setIcon(avatarIcon)
            .setImportant(true)
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(false)
        val effectiveHistory = if (messagesHistory.isNotEmpty()) {
            messagesHistory
        } else {
            val fallbackTs = CrmInboxContract.parseServerTimestampMillisOrNull(payload.sentAtIso)
                ?: System.currentTimeMillis()
            listOf(
                CrmNotificationMessageEntry(
                    text = payload.messagePreview,
                    timestampMs = fallbackTs,
                    fromSelf = false,
                    messageId = payload.messageId
                )
            )
        }
        effectiveHistory.forEach { entry ->
            messagingStyle.addMessage(
                entry.text,
                entry.timestampMs,
                if (entry.fromSelf) mePerson else customerPerson
            )
        }

        // Explicit Intent + FLAG_MUTABLE on API 31+ is required by Android 12+ Bubble API & passes Lint
        val bubbleIntent = buildBubbleActivityIntent(
            context = appContext,
            conversationId = cleanConvId,
            senderName = payload.senderName,
            channelKind = payload.channelKind,
            careCycleId = payload.careCycleId
        )
        val mutablePendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val bubblePendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId + 50_000,
            bubbleIntent,
            mutablePendingIntentFlags
        )
        val bubbleMetadata = NotificationCompat.BubbleMetadata.Builder(bubblePendingIntent, avatarIcon)
            .setDesiredHeight(BUBBLE_DESIRED_HEIGHT_DP)
            .setAutoExpandBubble(false)
            .setSuppressNotification(false)
            .build()

        val tapIntent = buildMainActivityConversationIntent(
            context = appContext,
            conversationId = cleanConvId,
            careCycleId = payload.careCycleId
        )
        val tapPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val badgeCount = maxOf(payload.unreadCount, payload.conversationUnreadCount, 1)
        val latestText = effectiveHistory.lastOrNull()?.text ?: payload.messagePreview

        val builder = NotificationCompat.Builder(appContext, CrmPushContract.CHANNEL_ID_CRM_INBOX)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.senderName)
            .setContentText(latestText)
            .setSubText(channelLabel)
            .setStyle(messagingStyle)
            .setShortcutId(shortcutId)
            .setLocusId(LocusIdCompat(shortcutId))
            .setBubbleMetadata(bubbleMetadata)
            .setNumber(badgeCount)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setGroup(CrmPushContract.GROUP_KEY_CRM_INBOX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setContentIntent(tapPendingIntent)
            .addPerson(customerPerson)

        if (payload.canQuickReply) {
            val remoteInput = RemoteInput.Builder(CrmPushContract.KEY_CRM_QUICK_REPLY)
                .setLabel("Trả lời nhanh...")
                .build()
            val replyIntent = Intent(appContext, CrmPushReplyReceiver::class.java).apply {
                action = CrmPushContract.ACTION_CRM_QUICK_REPLY
                putExtra(CrmPushContract.EXTRA_CONVERSATION_ID, cleanConvId)
                putExtra(CrmPushContract.EXTRA_SENDER_NAME, payload.senderName)
                putExtra(CrmPushContract.EXTRA_CHANNEL_KIND, payload.channelKind)
                putExtra(CrmPushContract.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(CrmPushContract.EXTRA_SHORTCUT_ID, shortcutId)
                payload.careCycleId?.let { putExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID, it) }
                payload.serverHost?.let { putExtra(CrmPushContract.EXTRA_SERVER_HOST, it) }
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                appContext,
                notificationId + 100_000,
                replyIntent,
                mutablePendingIntentFlags
            )
            val replyAction = NotificationCompat.Action.Builder(
                android.R.drawable.ic_menu_send,
                "Trả lời nhanh",
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(false)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build()
            builder.addAction(replyAction)
        }

        return builder.build()
    }

    fun showCrmInboxNotification(context: Context, payload: CrmPushPayload): Notification? {
        val cleanConvId = payload.conversationId.trim()
        if (cleanConvId.isEmpty()) return null
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        val shortcut = buildConversationShortcut(
            context = appContext,
            conversationId = cleanConvId,
            senderName = payload.senderName,
            channelKind = payload.channelKind,
            careCycleId = payload.careCycleId
        )
        runCatching {
            ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut)
        }

        val entryTs = CrmInboxContract.parseServerTimestampMillisOrNull(payload.sentAtIso)
            ?: System.currentTimeMillis()
        val historySnapshot: List<CrmNotificationMessageEntry>
        val activeCount: Int
        synchronized(lock) {
            publishedShortcutIds.add(shortcut.id)
            activeConversations[cleanConvId] = payload
            val list = messageHistories.getOrPut(cleanConvId) { mutableListOf() }
            val duplicate = payload.messageId != null && list.any { it.messageId == payload.messageId }
            if (!duplicate) {
                list.add(
                    CrmNotificationMessageEntry(
                        text = payload.messagePreview,
                        timestampMs = entryTs,
                        fromSelf = false,
                        messageId = payload.messageId
                    )
                )
                while (list.size > MAX_MESSAGES_PER_NOTIFICATION) {
                    list.removeAt(0)
                }
            }
            historySnapshot = list.toList()
            activeCount = activeConversations.size
        }

        val notification = buildCrmInboxNotification(
            context = appContext,
            payload = payload,
            messagesHistory = historySnapshot,
            onlyAlertOnce = false
        )
        val badgeCount = maxOf(payload.unreadCount, payload.conversationUnreadCount, 1)
        syncLauncherAppBadgeForCrm(appContext, badgeCount, notification)

        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return notification
            nm.notify(CrmPushContract.notificationIdForConversation(cleanConvId), notification)
            val effectiveActiveCount = maxOf(countActiveCrmChildNotifications(nm), activeCount, 1)
            postOrUpdateSummaryNotification(
                appContext,
                nm,
                totalUnreadCount = badgeCount,
                activeConvCount = effectiveActiveCount
            )
        }
        return notification
    }

    internal fun appendQuickReplyAndRefreshNotification(
        context: Context,
        conversationId: String,
        senderName: String,
        channelKind: String,
        careCycleId: String?,
        replyText: String,
        sentAtMs: Long,
        messageId: String? = null,
        serverHost: String? = null
    ) {
        val cleanConvId = conversationId.trim()
        if (cleanConvId.isEmpty()) return
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        val payload: CrmPushPayload
        val historySnapshot: List<CrmNotificationMessageEntry>
        synchronized(lock) {
            val existing = activeConversations[cleanConvId]
            payload = existing ?: CrmPushPayload(
                eventType = CrmPushContract.EVENT_CRM_INBOX_MESSAGE,
                conversationId = cleanConvId,
                careCycleId = careCycleId,
                channelKind = channelKind,
                senderName = senderName.ifBlank { "Khách hàng" },
                messagePreview = replyText,
                messageId = messageId,
                sentAtIso = CrmPushContract.formatUtcIso8601(sentAtMs),
                unreadCount = 0,
                conversationUnreadCount = 0,
                canQuickReply = true,
                serverHost = serverHost
            )
            activeConversations[cleanConvId] = payload
            val list = messageHistories.getOrPut(cleanConvId) { mutableListOf() }
            list.add(
                CrmNotificationMessageEntry(
                    text = replyText,
                    timestampMs = sentAtMs,
                    fromSelf = true,
                    messageId = messageId
                )
            )
            while (list.size > MAX_MESSAGES_PER_NOTIFICATION) {
                list.removeAt(0)
            }
            historySnapshot = list.toList()
        }

        val updatedNotification = buildCrmInboxNotification(
            context = appContext,
            payload = payload,
            messagesHistory = historySnapshot,
            onlyAlertOnce = true
        )
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(CrmPushContract.notificationIdForConversation(cleanConvId), updatedNotification)
        }
    }

    internal fun showQuickReplyErrorOnNotification(
        context: Context,
        conversationId: String,
        senderName: String,
        channelKind: String,
        careCycleId: String?,
        errorMessage: String,
        serverHost: String? = null
    ) {
        val cleanConvId = conversationId.trim()
        if (cleanConvId.isEmpty()) return
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)

        val basePayload: CrmPushPayload
        val historySnapshot: List<CrmNotificationMessageEntry>
        synchronized(lock) {
            basePayload = activeConversations[cleanConvId] ?: CrmPushPayload(
                eventType = CrmPushContract.EVENT_CRM_INBOX_MESSAGE,
                conversationId = cleanConvId,
                careCycleId = careCycleId,
                channelKind = channelKind,
                senderName = senderName.ifBlank { "Khách hàng" },
                messagePreview = errorMessage,
                messageId = null,
                sentAtIso = null,
                unreadCount = 1,
                conversationUnreadCount = 1,
                canQuickReply = false,
                serverHost = serverHost
            )
            val list = messageHistories.getOrPut(cleanConvId) { mutableListOf() }
            list.add(
                CrmNotificationMessageEntry(
                    text = "⚠ Không gửi được: $errorMessage",
                    timestampMs = System.currentTimeMillis(),
                    fromSelf = true
                )
            )
            while (list.size > MAX_MESSAGES_PER_NOTIFICATION) {
                list.removeAt(0)
            }
            historySnapshot = list.toList()
        }

        val updatedNotification = buildCrmInboxNotification(
            context = appContext,
            payload = basePayload,
            messagesHistory = historySnapshot,
            onlyAlertOnce = true
        )
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(CrmPushContract.notificationIdForConversation(cleanConvId), updatedNotification)
        }
    }

    fun countActiveCrmChildNotifications(context: Context): Int {
        val appContext = context.applicationContext
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return 0
        return countActiveCrmChildNotifications(nm)
    }

    internal fun countActiveCrmChildNotifications(nm: NotificationManager): Int {
        return runCatching {
            nm.activeNotifications.orEmpty().count { sbn ->
                if (sbn.id == CrmPushContract.SUMMARY_NOTIFICATION_ID) return@count false
                val isCrmGroup = sbn.notification?.group == CrmPushContract.GROUP_KEY_CRM_INBOX
                val isCrmChannel = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    sbn.notification?.channelId == CrmPushContract.CHANNEL_ID_CRM_INBOX
                isCrmGroup || isCrmChannel
            }
        }.getOrDefault(0)
    }

    fun handleInboxSyncEvent(context: Context, payload: CrmPushPayload) {
        val appContext = context.applicationContext
        val cleanConvId = payload.conversationId.trim()
        if (payload.unreadCount <= 0) {
            cancelAllCrmNotifications(appContext)
            syncLauncherAppBadgeForCrm(appContext, 0, null)
            return
        }
        if (cleanConvId.isNotEmpty()) {
            cancelConversationNotification(appContext, cleanConvId)
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return@runCatching
            // Use OS activeNotifications (survives process death even when in-memory map is empty)
            val remainingCount = countActiveCrmChildNotifications(nm)
            if (remainingCount > 0) {
                postOrUpdateSummaryNotification(
                    appContext,
                    nm,
                    totalUnreadCount = payload.unreadCount,
                    activeConvCount = remainingCount
                )
            } else {
                nm.cancel(CrmPushContract.SUMMARY_NOTIFICATION_ID)
            }
        }
        syncLauncherAppBadgeForCrm(appContext, payload.unreadCount, null)
    }

    fun cancelConversationNotification(context: Context, conversationId: String) {
        val cleanConvId = conversationId.trim()
        if (cleanConvId.isEmpty()) return
        val appContext = context.applicationContext
        synchronized(lock) {
            activeConversations.remove(cleanConvId)
            messageHistories.remove(cleanConvId)
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.cancel(CrmPushContract.notificationIdForConversation(cleanConvId))
            if (countActiveCrmChildNotifications(nm) == 0) {
                nm.cancel(CrmPushContract.SUMMARY_NOTIFICATION_ID)
            }
        }
    }

    private fun cancelAllCrmNotifications(appContext: Context) {
        val trackedIds: List<Int>
        synchronized(lock) {
            trackedIds = activeConversations.keys.map(CrmPushContract::notificationIdForConversation)
            activeConversations.clear()
            messageHistories.clear()
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            trackedIds.forEach { nm.cancel(it) }
            nm.cancel(CrmPushContract.SUMMARY_NOTIFICATION_ID)
            nm.activeNotifications?.forEach { sbn ->
                val isCrmGroup = sbn.notification?.group == CrmPushContract.GROUP_KEY_CRM_INBOX
                val isCrmChannel = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    sbn.notification?.channelId == CrmPushContract.CHANNEL_ID_CRM_INBOX
                if (isCrmGroup || isCrmChannel || sbn.id == CrmPushContract.SUMMARY_NOTIFICATION_ID) {
                    nm.cancel(sbn.tag, sbn.id)
                }
            }
        }
    }

    private fun cancelAllAssetNotifications(appContext: Context) {
        val trackedAssetIds: List<Int>
        synchronized(lock) {
            trackedAssetIds = activeAssetNotificationIds.toList()
            activeAssetNotificationIds.clear()
        }
        runCatching {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            trackedAssetIds.forEach { nm.cancel(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.activeNotifications?.forEach { sbn ->
                    if (sbn.notification?.channelId == CrmPushContract.CHANNEL_ID_ASSET_NOTIFICATIONS) {
                        nm.cancel(sbn.tag, sbn.id)
                    }
                }
            }
        }
    }

    fun cancelAllCrmNotificationsAndShortcuts(context: Context) {
        val appContext = context.applicationContext
        cancelAllCrmNotifications(appContext)
        cancelAllAssetNotifications(appContext)

        val shortcutIdsToRemove = LinkedHashSet<String>()
        synchronized(lock) {
            shortcutIdsToRemove.addAll(publishedShortcutIds)
            publishedShortcutIds.clear()
        }
        runCatching {
            ShortcutManagerCompat.getDynamicShortcuts(appContext)
                .map { it.id }
                .filter { it.startsWith(CrmPushContract.SHORTCUT_ID_PREFIX) }
                .forEach { shortcutIdsToRemove.add(it) }
            if (shortcutIdsToRemove.isNotEmpty()) {
                val idList = shortcutIdsToRemove.toList()
                ShortcutManagerCompat.removeDynamicShortcuts(appContext, idList)
                ShortcutManagerCompat.removeLongLivedShortcuts(appContext, idList)
            }
        }
        syncLauncherAppBadgeForCrm(appContext, 0, null)
    }

    private fun postOrUpdateSummaryNotification(
        appContext: Context,
        nm: NotificationManager,
        totalUnreadCount: Int,
        activeConvCount: Int
    ) {
        val safeUnread = totalUnreadCount.coerceAtLeast(1)
        val openInboxIntent = Intent(appContext, MainActivity::class.java).apply {
            action = CrmPushContract.ACTION_OPEN_CRM_INBOX_CONVERSATION
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openInboxPendingIntent = PendingIntent.getActivity(
            appContext,
            CrmPushContract.SUMMARY_NOTIFICATION_ID,
            openInboxIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val summaryText = if (activeConvCount > 1) {
            "$safeUnread tin nhắn chưa đọc từ $activeConvCount hội thoại CRM"
        } else {
            "$safeUnread tin nhắn chưa đọc trên Hộp thư CRM"
        }
        val summary = NotificationCompat.Builder(appContext, CrmPushContract.CHANNEL_ID_CRM_INBOX)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Hộp thư CRM · HRP BI")
            .setContentText(summaryText)
            .setGroup(CrmPushContract.GROUP_KEY_CRM_INBOX)
            .setGroupSummary(true)
            .setNumber(safeUnread)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openInboxPendingIntent)
            .build()
        syncLauncherAppBadgeForCrm(appContext, safeUnread, summary)
        nm.notify(CrmPushContract.SUMMARY_NOTIFICATION_ID, summary)
    }

    /**
     * Updates launcher badge count across MIUI/HyperOS, Samsung OneUI, OPPO/ColorOS, and Huawei/Honor
     * without disturbing `HrpBulletinManager`'s separate bulletin notification.
     */
    fun syncLauncherAppBadgeForCrm(
        context: Context,
        unreadCount: Int,
        notification: Notification? = null
    ) {
        HrpBulletinManager.applyVendorLauncherBadgeCount(context, unreadCount, notification)
    }

    internal fun clearStateForTest() {
        synchronized(lock) {
            activeConversations.clear()
            messageHistories.clear()
            publishedShortcutIds.clear()
            activeAssetNotificationIds.clear()
        }
    }
}

class CrmFirebaseMessagingService : FirebaseMessagingService() {

    // Run synchronously on FCM's @WorkerThread so the FCM WakeLock is NOT released prematurely in Doze (MIUI/HyperOS/OneUI)
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appContext = applicationContext
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(10_000L) {
                runCatching {
                    MiniBiRepository.getSharedInstance(appContext).pushDeviceSyncManager.onNewFcmToken(token)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val appContext = applicationContext
        val dataSnapshot = HashMap(remoteMessage.data)
        if (dataSnapshot.isEmpty()) return
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(12_000L) {
                runCatching {
                    handleFcmDataMessage(appContext, dataSnapshot)
                }
            }
        }
    }

    companion object {
        internal suspend fun handleFcmDataMessage(
            context: Context,
            data: Map<String, String>
        ) {
            val appContext = context.applicationContext
            val repo = MiniBiRepository.getSharedInstance(appContext)
            val currentServerUrl = runCatching { repo.resolveEffectiveServerUrl() }
                .getOrElse { repo.defaultServerBaseUrlSnapshot }

            val assetPayload = CrmPushContract.parseAssetFcmDataPayload(data)
            if (assetPayload != null) {
                if (!repo.pushDeviceSyncManager.isCurrentSessionEligibleForAssetPush(currentServerUrl)) {
                    return
                }
                if (!CrmPushContract.doesServerHostMatch(assetPayload.serverHost, currentServerUrl)) {
                    return
                }
                CrmPushNotificationManager.showAssetHandoverNotification(appContext, assetPayload)
                CrmPushRuntimeBridge.emit(
                    CrmPushForegroundEvent.RefreshAssetHoldings(
                        assetId = assetPayload.assetId,
                        holdingId = assetPayload.holdingId,
                        eventType = assetPayload.eventType
                    )
                )
                return
            }

            val payload = CrmPushContract.parseFcmDataPayload(data) ?: return

            // Guard 1: fail-closed HRP staff session gate (blocks Partner, CRM_BOD_VIEWER, and unresolved /api/crm/access)
            if (!repo.pushDeviceSyncManager.isCurrentSessionEligibleForCrmPush(currentServerUrl)) {
                return
            }

            // Guard 2: verify `server_host` matches current configured BI host (when provided)
            if (!CrmPushContract.doesServerHostMatch(payload.serverHost, currentServerUrl)) {
                return
            }

            when (payload.eventType) {
                CrmPushContract.EVENT_CRM_INBOX_SYNC -> {
                    CrmPushNotificationManager.handleInboxSyncEvent(appContext, payload)
                    val activeUserId = repo.pushDeviceSyncManager.getActiveSessionUserId()
                    val serverTsMs = CrmInboxContract.parseServerTimestampMillisOrNull(payload.sentAtIso)
                    if (!activeUserId.isNullOrBlank() && payload.conversationId.isNotEmpty() && serverTsMs != null) {
                        repo.crmInboxLocalReadStore.recordWatermark(
                            serverBaseUrl = currentServerUrl,
                            actorAppUserId = activeUserId,
                            conversationId = payload.conversationId,
                            serverTimestampMs = serverTsMs
                        )
                    }
                    CrmPushRuntimeBridge.emit(
                        CrmPushForegroundEvent.SyncReadConversation(
                            conversationId = payload.conversationId,
                            unreadCount = payload.unreadCount
                        )
                    )
                }

                CrmPushContract.EVENT_CRM_INBOX_MESSAGE,
                CrmPushContract.EVENT_CRM_INBOX_ASSIGNED -> {
                    if (CrmPushRuntimeBridge.isConversationInForeground(payload.conversationId)) {
                        // User already viewing this conversation -> no redundant banner; refresh + read sync
                        CrmPushRuntimeBridge.emit(
                            CrmPushForegroundEvent.RefreshConversation(
                                conversationId = payload.conversationId,
                                sentAtIso = payload.sentAtIso,
                                eventType = payload.eventType
                            )
                        )
                        val readIso = payload.sentAtIso
                            ?: CrmPushContract.formatUtcIso8601(System.currentTimeMillis())
                        runCatching {
                            repo.crmInboxService.markConversationRead(payload.conversationId, readIso)
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                        }
                    } else {
                        CrmPushNotificationManager.showCrmInboxNotification(appContext, payload)
                        CrmPushRuntimeBridge.emit(
                            CrmPushForegroundEvent.RefreshInboxList(payload.conversationId)
                        )
                    }
                }
            }
        }
    }
}

class CrmPushReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != CrmPushContract.ACTION_CRM_QUICK_REPLY) return
        val conversationId = intent.getStringExtra(CrmPushContract.EXTRA_CONVERSATION_ID)?.trim().orEmpty()
        if (conversationId.isEmpty()) return

        val senderName = intent.getStringExtra(CrmPushContract.EXTRA_SENDER_NAME)?.trim().orEmpty()
            .ifEmpty { "Khách hàng" }
        val channelKind = intent.getStringExtra(CrmPushContract.EXTRA_CHANNEL_KIND)?.trim().orEmpty()
            .ifEmpty { "ZALO_OA" }
        val careCycleId = intent.getStringExtra(CrmPushContract.EXTRA_CARE_CYCLE_ID)?.trim()
            ?.takeIf { it.isNotEmpty() }
        val expectedServerHost = intent.getStringExtra(CrmPushContract.EXTRA_SERVER_HOST)?.trim()
            ?.takeIf { it.isNotEmpty() }

        val rawReply = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(CrmPushContract.KEY_CRM_QUICK_REPLY)
            ?.toString()
            .orEmpty()
        val sanitizedReply = CrmInboxContract.sanitizeMessageBody(rawReply)
        if (sanitizedReply.isEmpty()) {
            // Re-post notification so Android clears the RemoteInput inline spinner instead of spinning indefinitely
            CrmPushNotificationManager.showQuickReplyErrorOnNotification(
                context = context.applicationContext,
                conversationId = conversationId,
                senderName = senderName,
                channelKind = channelKind,
                careCycleId = careCycleId,
                errorMessage = "Vui lòng nhập nội dung tin nhắn trước khi gửi.",
                serverHost = expectedServerHost
            )
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        receiverScope.launch {
            try {
                executeQuickReply(
                    context = appContext,
                    conversationId = conversationId,
                    rawReplyText = sanitizedReply,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    expectedServerHost = expectedServerHost
                )
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    companion object {
        private val receiverScope = CoroutineScope(
            Dispatchers.IO + SupervisorJob() + CoroutineExceptionHandler { _, _ -> }
        )

        internal suspend fun executeQuickReply(
            context: Context,
            conversationId: String,
            rawReplyText: String,
            senderName: String = "Khách hàng",
            channelKind: String = "ZALO_OA",
            careCycleId: String? = null,
            expectedServerHost: String? = null,
            idempotencyKey: String = "crm_qreply_${UUID.randomUUID()}"
        ): Boolean {
            val cleanConvId = conversationId.trim()
            val sanitized = CrmInboxContract.sanitizeMessageBody(rawReplyText)
            if (cleanConvId.isEmpty() || sanitized.isEmpty()) return false

            val appContext = context.applicationContext
            val repo = MiniBiRepository.getSharedInstance(appContext)
            val currentServerUrl = runCatching { repo.resolveEffectiveServerUrl() }
                .getOrElse { repo.defaultServerBaseUrlSnapshot }

            if (!CrmPushContract.doesServerHostMatch(expectedServerHost, currentServerUrl)) {
                CrmPushNotificationManager.showQuickReplyErrorOnNotification(
                    context = appContext,
                    conversationId = cleanConvId,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    errorMessage = "Máy chủ hiện tại không khớp với thông báo này.",
                    serverHost = expectedServerHost
                )
                return false
            }

            if (!repo.pushDeviceSyncManager.isCurrentSessionEligibleForCrmPush(currentServerUrl)) {
                CrmPushNotificationManager.showQuickReplyErrorOnNotification(
                    context = appContext,
                    conversationId = cleanConvId,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    errorMessage = "Phiên đăng nhập không khả dụng hoặc đã hết hạn.",
                    serverHost = expectedServerHost
                )
                return false
            }

            return try {
                val sendRes = repo.crmInboxService.sendMessage(
                    conversationId = cleanConvId,
                    rawBodyText = sanitized,
                    idempotencyKey = idempotencyKey
                )
                val serverTsMs = CrmInboxContract.parseServerTimestampMillisOrNull(sendRes.message?.createdAt)
                val activeUserId = repo.pushDeviceSyncManager.getActiveSessionUserId()
                if (!activeUserId.isNullOrBlank() && serverTsMs != null) {
                    repo.crmInboxLocalReadStore.recordWatermark(
                        serverBaseUrl = currentServerUrl,
                        actorAppUserId = activeUserId,
                        conversationId = cleanConvId,
                        serverTimestampMs = serverTsMs
                    )
                }
                val readIso = sendRes.message?.createdAt?.trim()?.takeIf { it.isNotEmpty() }
                    ?: CrmPushContract.formatUtcIso8601(System.currentTimeMillis())
                val serverUnread = runCatching {
                    repo.crmInboxService.markConversationRead(cleanConvId, readIso)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                }.getOrNull()
                if (serverUnread != null) {
                    CrmPushNotificationManager.syncLauncherAppBadgeForCrm(appContext, serverUnread, null)
                }
                CrmPushNotificationManager.appendQuickReplyAndRefreshNotification(
                    context = appContext,
                    conversationId = cleanConvId,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    replyText = sanitized,
                    sentAtMs = serverTsMs ?: System.currentTimeMillis(),
                    messageId = sendRes.message?.messageId,
                    serverHost = expectedServerHost
                )
                CrmPushRuntimeBridge.emit(
                    CrmPushForegroundEvent.RefreshConversation(
                        conversationId = cleanConvId,
                        sentAtIso = sendRes.message?.createdAt,
                        eventType = "quick_reply_sent"
                    )
                )
                true
            } catch (e: BackendApiException) {
                CrmPushNotificationManager.showQuickReplyErrorOnNotification(
                    context = appContext,
                    conversationId = cleanConvId,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    errorMessage = e.message,
                    serverHost = expectedServerHost
                )
                false
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                CrmPushNotificationManager.showQuickReplyErrorOnNotification(
                    context = appContext,
                    conversationId = cleanConvId,
                    senderName = senderName,
                    channelKind = channelKind,
                    careCycleId = careCycleId,
                    errorMessage = "Không thể gửi tin nhắn. Vui lòng mở ứng dụng và thử lại.",
                    serverHost = expectedServerHost
                )
                false
            }
        }
    }
}
