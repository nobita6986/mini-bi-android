package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class HomeMyAssetsSummary(
    val activeCount: Int,
    val unacknowledgedCount: Int,
    val totalEstimatedValueVnd: Long
)

data class PersonAssetHoldingItem(
    val holdingId: String,
    val assetId: String,
    val assetCode: String,
    val displayName: String,
    val assetClass: String, // "PHYSICAL" | "INTANGIBLE"
    val costCategoryCode: String?,
    val warehouseName: String?,
    val assignedQuantity: Int,
    val serialOrImei: String?,
    val simPhoneNumber: String?,
    val simCarrier: String?,
    val accountIdentifier: String?,
    val seatOrSubIdentifier: String?,
    val unitEstimatedValueVnd: Long?,
    val assignedAt: String?,
    val assignedByDisplayName: String?,
    val acknowledgedAt: String?,
    val handoverNote: String?,
    val version: Int,
    val returnedAt: String? = null
) {
    val isUnacknowledged: Boolean
        get() = acknowledgedAt.isNullOrBlank()
}

data class PersonAssetHoldingsPayload(
    val personId: String?,
    val activeHoldings: List<PersonAssetHoldingItem>,
    val historicalHoldings: List<PersonAssetHoldingItem>,
    val summary: HomeMyAssetsSummary
)

data class AssetNotificationItem(
    val notificationId: String,
    val assetId: String?,
    val holdingId: String?,
    val notificationType: String,
    val title: String,
    val body: String,
    val isRead: Boolean,
    val createdAt: String
)

data class AssetNotificationsPage(
    val unreadCount: Int,
    val items: List<AssetNotificationItem>
)

data class AssetAcknowledgeResult(
    val assetId: String,
    val holdingId: String,
    val acknowledgedAt: String?,
    val version: Int?,
    val replayed: Boolean
)

object AssetHoldingsContract {

    fun assetClassLabelVi(assetClass: String?): String = when (assetClass?.trim()?.uppercase(Locale.ROOT)) {
        "INTANGIBLE" -> "Tài sản số / Phần mềm"
        "PHYSICAL" -> "Tài sản vật lý"
        else -> assetClass?.trim().orEmpty().ifEmpty { "Tài sản" }
    }

    fun notificationTypeLabelVi(notificationType: String?): String =
        when (notificationType?.trim()?.lowercase(Locale.ROOT)) {
            "asset_handover_pending", "handover_pending" -> "Chờ ký nhận bàn giao"
            "asset_handover_acknowledged", "handover_acknowledged" -> "Đã xác nhận bàn giao"
            else -> "Tài sản & CCDC"
        }

    fun parseMyAssetsSummaryOrNull(obj: JSONObject?): HomeMyAssetsSummary? {
        if (obj == null) return null
        val activeCount = obj.optInt("active_count", 0).coerceAtLeast(0)
        val unackCount = obj.optInt("unacknowledged_count", 0).coerceAtLeast(0)
        val totalVal = obj.optLong("total_estimated_value_vnd", 0L).coerceAtLeast(0L)
        return HomeMyAssetsSummary(
            activeCount = activeCount,
            unacknowledgedCount = unackCount,
            totalEstimatedValueVnd = totalVal
        )
    }

    private fun JSONObject.optNullString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().ifEmpty { null }
    }

    private fun parseHoldingItemOrNull(obj: JSONObject?): PersonAssetHoldingItem? {
        if (obj == null) return null
        val holdingId = obj.optString("holding_id", "").trim()
        val assetId = obj.optString("asset_id", "").trim()
        if (holdingId.isEmpty() || assetId.isEmpty()) return null
        val unitVal = if (obj.has("unit_estimated_value_vnd") && !obj.isNull("unit_estimated_value_vnd")) {
            obj.optString("unit_estimated_value_vnd", "").trim().toLongOrNull()
                ?: obj.optLong("unit_estimated_value_vnd", 0L)
        } else {
            null
        }
        return PersonAssetHoldingItem(
            holdingId = holdingId,
            assetId = assetId,
            assetCode = obj.optString("asset_code", "").trim(),
            displayName = obj.optString("display_name", "").trim(),
            assetClass = obj.optString("asset_class", "PHYSICAL").trim().uppercase(Locale.ROOT).ifEmpty { "PHYSICAL" },
            costCategoryCode = obj.optNullString("cost_category_code"),
            warehouseName = obj.optNullString("warehouse_name"),
            assignedQuantity = obj.optInt("assigned_quantity", 1).coerceAtLeast(1),
            serialOrImei = obj.optNullString("serial_or_imei"),
            simPhoneNumber = obj.optNullString("sim_phone_number"),
            simCarrier = obj.optNullString("sim_carrier"),
            accountIdentifier = obj.optNullString("account_identifier"),
            seatOrSubIdentifier = obj.optNullString("seat_or_sub_identifier"),
            unitEstimatedValueVnd = unitVal,
            assignedAt = obj.optNullString("assigned_at"),
            assignedByDisplayName = obj.optNullString("assigned_by_display_name"),
            acknowledgedAt = obj.optNullString("acknowledged_at"),
            handoverNote = obj.optNullString("handover_note"),
            version = obj.optInt("version", 1).coerceAtLeast(1),
            returnedAt = obj.optNullString("returned_at")
        )
    }

    fun parsePersonHoldingsResponse(rootJson: JSONObject): PersonAssetHoldingsPayload {
        val data = rootJson.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "ASSET_HOLDINGS_CONTRACT_INVALID",
            message = "Dữ liệu tài sản cá nhân trả về không đúng hợp đồng."
        )
        val activeArr = data.optJSONArray("active_holdings") ?: JSONArray()
        val activeHoldings = buildList {
            for (i in 0 until activeArr.length()) {
                parseHoldingItemOrNull(activeArr.optJSONObject(i))?.let(::add)
            }
        }
        val histArr = data.optJSONArray("historical_holdings") ?: JSONArray()
        val historicalHoldings = buildList {
            for (i in 0 until histArr.length()) {
                parseHoldingItemOrNull(histArr.optJSONObject(i))?.let(::add)
            }
        }
        val summary = parseMyAssetsSummaryOrNull(data.optJSONObject("summary"))
            ?: HomeMyAssetsSummary(
                activeCount = activeHoldings.size,
                unacknowledgedCount = activeHoldings.count { it.isUnacknowledged },
                totalEstimatedValueVnd = activeHoldings.sumOf {
                    (it.unitEstimatedValueVnd ?: 0L) * it.assignedQuantity.toLong()
                }
            )
        return PersonAssetHoldingsPayload(
            personId = data.optNullString("person_id"),
            activeHoldings = activeHoldings,
            historicalHoldings = historicalHoldings,
            summary = summary
        )
    }

    fun parseAssetNotificationsResponse(rootJson: JSONObject): AssetNotificationsPage {
        val data = rootJson.optJSONObject("data") ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = 200,
            backendCode = "ASSET_NOTIFICATIONS_CONTRACT_INVALID",
            message = "Dữ liệu thông báo tài sản trả về không đúng hợp đồng."
        )
        val itemsArr = data.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val id = obj.optString("notification_id", "").trim()
                if (id.isEmpty()) continue
                val isRead = if (obj.has("is_read") && !obj.isNull("is_read")) {
                    obj.optBoolean("is_read", false)
                } else {
                    obj.optNullString("read_at") != null
                }
                add(
                    AssetNotificationItem(
                        notificationId = id,
                        assetId = obj.optNullString("asset_id"),
                        holdingId = obj.optNullString("holding_id"),
                        notificationType = obj.optString("notification_type", "").trim(),
                        title = obj.optString("title", "").trim().ifEmpty { "Thông báo tài sản" },
                        body = obj.optString("body", "").trim(),
                        isRead = isRead,
                        createdAt = obj.optString("created_at", "").trim()
                    )
                )
            }
        }
        val unreadCount = if (data.has("unread_count") && !data.isNull("unread_count")) {
            data.optInt("unread_count", 0).coerceAtLeast(0)
        } else {
            items.count { !it.isRead }
        }
        return AssetNotificationsPage(
            unreadCount = unreadCount,
            items = items
        )
    }

    fun buildAcknowledgePayload(
        holdingId: String,
        expectedVersion: Int
    ): JSONObject {
        val cleanHoldingId = holdingId.trim()
        if (cleanHoldingId.isEmpty() || expectedVersion < 1) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ASSET_ACKNOWLEDGE_PAYLOAD_INVALID",
                message = "Thông tin xác nhận nhận bàn giao tài sản không hợp lệ."
            )
        }
        return JSONObject()
            .put("holding_id", cleanHoldingId)
            .put("expected_version", expectedVersion)
    }

    fun buildMarkNotificationsReadPayload(
        notificationId: String? = null,
        markAll: Boolean = false
    ): JSONObject {
        if (markAll) {
            return JSONObject().put("mark_all", true)
        }
        val cleanId = notificationId?.trim().orEmpty()
        if (cleanId.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ASSET_NOTIFICATION_ID_REQUIRED",
                message = "Mã thông báo tài sản không hợp lệ."
            )
        }
        return JSONObject()
            .put("notification_id", cleanId)
            .put("mark_all", false)
    }

    fun parseAcknowledgeResponse(
        rootJson: JSONObject,
        fallbackAssetId: String,
        fallbackHoldingId: String
    ): AssetAcknowledgeResult {
        val container = rootJson.optJSONObject("data") ?: rootJson
        val holdingObj = container.optJSONObject("holding") ?: container
        return AssetAcknowledgeResult(
            assetId = holdingObj.optNullString("asset_id") ?: fallbackAssetId.trim(),
            holdingId = holdingObj.optNullString("holding_id") ?: fallbackHoldingId.trim(),
            acknowledgedAt = holdingObj.optNullString("acknowledged_at"),
            version = if (holdingObj.has("version") && !holdingObj.isNull("version")) {
                holdingObj.optInt("version", 1).takeIf { it >= 1 }
            } else null,
            replayed = container.optBoolean("replayed", rootJson.optBoolean("replayed", false))
        )
    }
}

class AssetHoldingsService(
    private val httpClient: BackendHttpClient
) {
    suspend fun fetchPersonHoldings(): PersonAssetHoldingsPayload = withContext(Dispatchers.IO) {
        val root = httpClient.getJson(
            pathWithQuery = "/api/assets/person-holdings",
            requireOkTrue = true
        )
        AssetHoldingsContract.parsePersonHoldingsResponse(root)
    }

    suspend fun acknowledgeHolding(
        assetId: String,
        holdingId: String,
        expectedVersion: Int,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): AssetAcknowledgeResult = withContext(Dispatchers.IO) {
        val cleanAssetId = assetId.trim()
        if (cleanAssetId.isEmpty()) {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = 400,
                backendCode = "ASSET_ID_REQUIRED",
                message = "Mã tài sản không hợp lệ."
            )
        }
        val payload = AssetHoldingsContract.buildAcknowledgePayload(
            holdingId = holdingId,
            expectedVersion = expectedVersion
        )
        val root = httpClient.postJson(
            path = "/api/assets/$cleanAssetId/acknowledge",
            bodyJson = payload,
            idempotencyKey = idempotencyKey.trim().ifEmpty { UUID.randomUUID().toString() },
            requireOkTrue = true
        )
        AssetHoldingsContract.parseAcknowledgeResponse(
            rootJson = root,
            fallbackAssetId = cleanAssetId,
            fallbackHoldingId = holdingId
        )
    }

    suspend fun fetchNotifications(
        limit: Int = 30,
        clearSessionOn401: Boolean = false
    ): AssetNotificationsPage = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(1, 100)
        val root = httpClient.getJson(
            pathWithQuery = "/api/assets/notifications?limit=$safeLimit",
            requireOkTrue = true,
            clearSessionOn401 = clearSessionOn401
        )
        AssetHoldingsContract.parseAssetNotificationsResponse(root)
    }

    suspend fun markNotificationsRead(
        notificationId: String? = null,
        markAll: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val payload = AssetHoldingsContract.buildMarkNotificationsReadPayload(
            notificationId = notificationId,
            markAll = markAll
        )
        val root = httpClient.postJson(
            path = "/api/assets/notifications",
            bodyJson = payload,
            idempotencyKey = null,
            requireOkTrue = true
        )
        val data = root.optJSONObject("data") ?: root
        if (data.has("unread_count") && !data.isNull("unread_count")) {
            data.optInt("unread_count", 0).coerceAtLeast(0)
        } else {
            data.optInt("updated_count", 0).coerceAtLeast(0)
        }
    }
}
