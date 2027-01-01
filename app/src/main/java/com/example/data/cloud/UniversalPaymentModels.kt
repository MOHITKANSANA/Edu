package com.example.data.cloud

import com.google.firebase.Timestamp
import org.json.JSONObject

/**
 * Global UPI / QR Payment configuration & per-item prices stored in Firestore (`cms_payment_config/main`).
 * Storing prices here avoids risky Room schema migrations on existing installed APKs.
 */
data class PaymentConfig(
    val upiId: String = "",
    val payeeName: String = "Super RAS Rajasthan",
    val upiQrDataUrl: String = "",
    val supportNote: String = "UPI payment ke baad screenshot aur UTR upload karein. Admin approval ke baad access turant khul jayega.",
    val pricesJson: String = "{}",
    val updatedAt: Timestamp? = null
) {
    fun pricesMap(): Map<String, Int> {
        if (pricesJson.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(pricesJson)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optInt(k, 0).coerceAtLeast(0)
                    if (v > 0) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun priceFor(itemKey: String): Int = pricesMap()[itemKey] ?: 0

    companion object {
        fun encodePricesMap(map: Map<String, Int>): String {
            val obj = JSONObject()
            map.forEach { (k, v) ->
                if (k.isNotBlank() && v > 0) obj.put(k, v.coerceIn(0, 500000))
            }
            return obj.toString()
        }

        fun keyForBatch(cloudId: String, localId: Long): String =
            "BATCH:${cloudId.ifBlank { "local_$localId" }}"

        fun keyForSeries(cloudId: String, localId: Long): String =
            "SERIES:${cloudId.ifBlank { "local_$localId" }}"

        fun keyForPdf(id: Long, title: String): String {
            val safeTitle = title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(40)
            return "PDF:${if (safeTitle.isNotBlank()) safeTitle else id.toString()}"
        }
    }
}

/**
 * Private student payment order with screenshot (`payment_orders/{orderId}`).
 * Readable ONLY by owner student & Admin.
 */
data class PaymentOrder(
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentMobile: String = "",
    val itemType: String = "BATCH", // BATCH, SERIES, PDF, SCHOLARSHIP
    val itemKey: String = "",
    val itemTitle: String = "",
    val amountInr: Int = 0,
    val utrRef: String = "",
    val screenshotDataUrl: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class PaymentRequest(
    val itemType: String,
    val itemKey: String,
    val itemTitle: String,
    val amountInr: Int
)
