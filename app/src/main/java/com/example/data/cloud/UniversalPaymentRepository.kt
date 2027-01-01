package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UniversalPaymentRepository(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun currentUid(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return if (cleaned.isBlank()) UUID.randomUUID().toString().replace("-", "").take(20)
        else cleaned.take(64)
    }

    fun observePaymentConfig(): Flow<PaymentConfig> = callbackFlow {
        val listener = db.collection("cms_payment_config").document("main")
            .addSnapshotListener { doc, _ ->
                val cfg = if (doc != null && doc.exists()) {
                    PaymentConfig(
                        upiId = doc.getString("upiId").orEmpty(),
                        payeeName = doc.getString("payeeName") ?: "Super RAS Rajasthan",
                        upiQrDataUrl = doc.getString("upiQrDataUrl").orEmpty(),
                        supportNote = doc.getString("supportNote").orEmpty()
                            .ifBlank { "UPI payment ke baad screenshot aur UTR upload karein." },
                        pricesJson = doc.getString("pricesJson") ?: "{}",
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                } else PaymentConfig()
                trySend(cfg)
            }
        awaitClose { listener.remove() }
    }

    suspend fun savePaymentConfig(cfg: PaymentConfig): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any>(
            "upiId" to cfg.upiId.trim().take(120),
            "payeeName" to cfg.payeeName.trim().ifBlank { "Super RAS Rajasthan" }.take(100),
            "upiQrDataUrl" to cfg.upiQrDataUrl.take(340_000),
            "supportNote" to cfg.supportNote.trim().take(500),
            "pricesJson" to cfg.pricesJson.take(50_000),
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_payment_config").document("main").set(payload).await()
    }

    fun observePaymentOrders(isAdmin: Boolean): Flow<List<PaymentOrder>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) {
            db.collection("payment_orders")
        } else {
            db.collection("payment_orders").whereEqualTo("studentUid", uid)
        }
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    PaymentOrder(
                        id = doc.getString("id") ?: doc.id,
                        studentUid = doc.getString("studentUid").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        studentMobile = doc.getString("studentMobile").orEmpty(),
                        itemType = doc.getString("itemType") ?: "BATCH",
                        itemKey = doc.getString("itemKey").orEmpty(),
                        itemTitle = doc.getString("itemTitle").orEmpty(),
                        amountInr = (doc.getLong("amountInr") ?: 0L).toInt(),
                        utrRef = doc.getString("utrRef").orEmpty(),
                        screenshotDataUrl = doc.getString("screenshotDataUrl").orEmpty(),
                        status = doc.getString("status") ?: "PENDING",
                        adminNote = doc.getString("adminNote").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun submitOrder(
        studentName: String,
        studentMobile: String,
        itemType: String,
        itemKey: String,
        itemTitle: String,
        amountInr: Int,
        utrRef: String,
        screenshotDataUrl: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in with Google first.")
        require(screenshotDataUrl.isNotBlank()) { "Payment screenshot is required." }
        val cleanType = itemType.uppercase().takeIf { it in setOf("BATCH", "SERIES", "PDF", "SCHOLARSHIP") } ?: "BATCH"
        val id = sanitizeId("pay_${cleanType.lowercase()}_${itemKey.take(24)}_${uid.take(10)}_${System.currentTimeMillis() % 100000}")
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "studentUid" to uid,
            "studentName" to studentName.trim().ifBlank { "Student" }.take(100),
            "studentMobile" to studentMobile.filter { it.isDigit() || it == '+' }.take(20),
            "itemType" to cleanType,
            "itemKey" to itemKey.trim().take(120),
            "itemTitle" to itemTitle.trim().take(160),
            "amountInr" to amountInr.coerceIn(0, 500000),
            "utrRef" to utrRef.trim().take(80),
            "screenshotDataUrl" to screenshotDataUrl.take(340_000),
            "status" to "PENDING",
            "adminNote" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("payment_orders").document(id).set(payload).await()
    }

    suspend fun reviewOrder(
        order: PaymentOrder,
        status: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        val safeStatus = when (status.uppercase()) {
            "APPROVED", "REJECTED", "PENDING" -> status.uppercase()
            else -> "PENDING"
        }
        db.collection("payment_orders").document(sanitizeId(order.id)).update(
            mapOf(
                "status" to safeStatus,
                "adminNote" to adminNote.trim().take(400),
                "updatedAt" to Timestamp.now()
            )
        ).await()

        // Send personal notification to student so they know even when app is closed
        if (order.studentUid.isNotBlank() && (safeStatus == "APPROVED" || safeStatus == "REJECTED")) {
            val nid = sanitizeId("payn_${order.id.take(32)}_${System.currentTimeMillis() % 10000}")
            val title = if (safeStatus == "APPROVED") "Payment Approved! Access Unlocked" else "Payment Needs Review"
            val msg = if (safeStatus == "APPROVED") {
                "₹${order.amountInr} payment for '${order.itemTitle}' approved. Ab aap isse turant open kar sakte hain!"
            } else {
                "'${order.itemTitle}' payment rejected. ${adminNote.ifBlank { "Please re-upload valid screenshot." }}"
            }
            db.collection("personal_notifications").document(nid).set(
                hashMapOf(
                    "id" to nid,
                    "targetUid" to order.studentUid,
                    "title" to title.take(160),
                    "message" to msg.take(1000),
                    "category" to "Payment",
                    "createdAt" to Timestamp.now()
                )
            ).await()
        }
    }
}
