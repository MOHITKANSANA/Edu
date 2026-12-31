package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore repository for the Professional Coaching Services suite.
 * Uses the configured named Firestore database (never the default parameterless instance).
 */
class ProServicesCloudRepository(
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

    // -------------------------------------------------------------------------
    // Public non-PII Leaderboard
    // -------------------------------------------------------------------------
    fun observeLeaderboard(limit: Long = 100L): Flow<List<LeaderboardEntry>> = callbackFlow {
        val listener = db.collection("leaderboard_entries")
            .orderBy("xpPoints", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val rows = snap?.documents?.mapNotNull { doc ->
                    runCatching {
                        LeaderboardEntry(
                            userId = doc.getString("userId") ?: doc.id,
                            displayName = doc.getString("displayName").orEmpty(),
                            district = doc.getString("district").orEmpty(),
                            selectedExamId = doc.getString("selectedExamId") ?: "ras",
                            xpPoints = doc.getLong("xpPoints") ?: 0L,
                            streakDays = doc.getLong("streakDays") ?: 0L,
                            photoUrl = doc.getString("photoUrl").orEmpty(),
                            rollId = doc.getString("rollId").orEmpty(),
                            referralCode = doc.getString("referralCode").orEmpty(),
                            updatedAt = doc.getTimestamp("updatedAt")
                        )
                    }.getOrNull()
                }.orEmpty()
                trySend(rows)
            }
        awaitClose { listener.remove() }
    }

    suspend fun syncLeaderboardEntry(entry: LeaderboardEntry): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "displayName" to entry.displayName.trim().ifBlank { "RAS Aspirant" }.take(100),
            "district" to entry.district.trim().take(80),
            "selectedExamId" to entry.selectedExamId.trim().ifBlank { "ras" }.take(64),
            "xpPoints" to entry.xpPoints.coerceIn(0L, 10_000_000L),
            "streakDays" to entry.streakDays.coerceIn(0L, 10_000L),
            "photoUrl" to entry.photoUrl.trim().take(1000),
            "rollId" to entry.rollId.trim().take(40),
            "referralCode" to entry.referralCode.trim().take(32),
            "updatedAt" to now
        )
        db.collection("leaderboard_entries").document(uid).set(payload).await()
    }

    // -------------------------------------------------------------------------
    // Syllabus Tracker (per-user subcollection)
    // -------------------------------------------------------------------------
    suspend fun loadCompletedSyllabusIds(): Set<String> {
        val uid = currentUid() ?: return emptySet()
        return runCatching {
            val doc = db.collection("users").document(uid)
                .collection("syllabus").document("ras_main").get().await()
            val csv = doc.getString("completedTopicsCsv").orEmpty()
            csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun saveCompletedSyllabusIds(ids: Set<String>): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val csv = ids.sorted().joinToString(",").take(9900)
        db.collection("users").document(uid)
            .collection("syllabus").document("ras_main")
            .set(
                hashMapOf(
                    "completedTopicsCsv" to csv,
                    "updatedAt" to Timestamp.now()
                )
            ).await()
    }

    // -------------------------------------------------------------------------
    // Scheduled Live Class Timetable
    // -------------------------------------------------------------------------
    fun observeTimetable(isAdmin: Boolean): Flow<List<TimetableSlot>> = callbackFlow {
        val base = db.collection("cms_timetable")
        val query = if (isAdmin) base else base.whereEqualTo("published", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    TimetableSlot(
                        id = doc.getString("id") ?: doc.id,
                        title = doc.getString("title").orEmpty(),
                        subject = doc.getString("subject").orEmpty(),
                        teacher = doc.getString("teacher").orEmpty(),
                        dayOfWeek = (doc.getLong("dayOfWeek") ?: 1L).toInt().coerceIn(1, 7),
                        startTimeLabel = doc.getString("startTimeLabel").orEmpty(),
                        examId = doc.getString("examId") ?: "ras",
                        joinUrl = doc.getString("joinUrl").orEmpty(),
                        published = doc.getBoolean("published") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedWith(compareBy({ it.dayOfWeek }, { it.startTimeLabel }))
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertTimetableSlot(slot: TimetableSlot): Result<Unit> = runCatching {
        val id = sanitizeId(slot.id.ifBlank { "slot_${System.currentTimeMillis()}" })
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "title" to slot.title.trim().take(140),
            "subject" to slot.subject.trim().take(80),
            "teacher" to slot.teacher.trim().take(100),
            "dayOfWeek" to slot.dayOfWeek.coerceIn(1, 7),
            "startTimeLabel" to slot.startTimeLabel.trim().take(40),
            "examId" to slot.examId.trim().ifBlank { "ras" }.take(64),
            "joinUrl" to slot.joinUrl.trim().take(1000),
            "published" to slot.published,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_timetable").document(id).set(payload).await()
    }

    suspend fun deleteTimetableSlot(slotId: String): Result<Unit> = runCatching {
        db.collection("cms_timetable").document(sanitizeId(slotId)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Coupons / Scholarship Codes
    // -------------------------------------------------------------------------
    fun observeCoupons(isAdmin: Boolean): Flow<List<CouponCode>> = callbackFlow {
        val base = db.collection("cms_coupons")
        val query = if (isAdmin) base else base.whereEqualTo("active", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    CouponCode(
                        code = doc.getString("code") ?: doc.id,
                        discountPercent = (doc.getLong("discountPercent") ?: 0L).toInt().coerceIn(0, 100),
                        flatDiscountInr = (doc.getLong("flatDiscountInr") ?: 0L).toInt().coerceAtLeast(0),
                        note = doc.getString("note").orEmpty(),
                        active = doc.getBoolean("active") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedBy { it.code }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertCoupon(coupon: CouponCode): Result<Unit> = runCatching {
        val cleanCode = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(32)
        require(cleanCode.length >= 2) { "Coupon code must be at least 2 characters." }
        val payload = hashMapOf<String, Any>(
            "code" to cleanCode,
            "discountPercent" to coupon.discountPercent.coerceIn(0, 100),
            "flatDiscountInr" to coupon.flatDiscountInr.coerceIn(0, 100_000),
            "note" to coupon.note.trim().take(200),
            "active" to coupon.active,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_coupons").document(cleanCode).set(payload).await()
    }

    suspend fun deleteCoupon(code: String): Result<Unit> = runCatching {
        db.collection("cms_coupons").document(sanitizeId(code.uppercase())).delete().await()
    }

    // -------------------------------------------------------------------------
    // Fee Receipts (Student creates pending, Admin verifies/rejects)
    // -------------------------------------------------------------------------
    fun observeFeeReceipts(isAdmin: Boolean): Flow<List<FeeReceipt>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) {
            db.collection("fee_receipts")
        } else {
            db.collection("fee_receipts").whereEqualTo("studentUid", uid)
        }
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    FeeReceipt(
                        id = doc.getString("id") ?: doc.id,
                        studentUid = doc.getString("studentUid").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        batchId = doc.getString("batchId").orEmpty(),
                        batchTitle = doc.getString("batchTitle").orEmpty(),
                        baseAmountInr = (doc.getLong("baseAmountInr") ?: 0L).toInt(),
                        discountInr = (doc.getLong("discountInr") ?: 0L).toInt(),
                        finalAmountInr = (doc.getLong("finalAmountInr") ?: 0L).toInt(),
                        couponCode = doc.getString("couponCode").orEmpty(),
                        paymentRef = doc.getString("paymentRef").orEmpty(),
                        status = doc.getString("status") ?: "PENDING",
                        receiptNumber = doc.getString("receiptNumber").orEmpty(),
                        adminNote = doc.getString("adminNote").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun submitFeeReceipt(
        studentName: String,
        batchId: String,
        batchTitle: String,
        baseAmountInr: Int,
        discountInr: Int,
        couponCode: String,
        paymentRef: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val ref = paymentRef.trim()
        require(ref.isNotBlank()) { "Please enter your UPI / bank reference ID." }
        val id = "rcpt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val now = Timestamp.now()
        val safeBase = baseAmountInr.coerceIn(0, 500_000)
        val safeDisc = discountInr.coerceIn(0, safeBase)
        val safeFinal = (safeBase - safeDisc).coerceAtLeast(0)
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "studentUid" to uid,
            "studentName" to studentName.trim().ifBlank { "RAS Student" }.take(100),
            "batchId" to batchId.trim().take(80),
            "batchTitle" to batchTitle.trim().take(160),
            "baseAmountInr" to safeBase,
            "discountInr" to safeDisc,
            "finalAmountInr" to safeFinal,
            "couponCode" to couponCode.trim().uppercase().take(32),
            "paymentRef" to ref.take(120),
            "status" to "PENDING",
            "receiptNumber" to "",
            "adminNote" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("fee_receipts").document(id).set(payload).await()
    }

    suspend fun reviewFeeReceipt(
        receiptId: String,
        status: String,
        receiptNumber: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        val safeStatus = when (status.uppercase()) {
            "VERIFIED", "REJECTED", "PENDING" -> status.uppercase()
            else -> "PENDING"
        }
        val finalNo = if (safeStatus == "VERIFIED" && receiptNumber.isBlank()) {
            "SRR-${(System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')}"
        } else receiptNumber.trim().take(60)
        db.collection("fee_receipts").document(sanitizeId(receiptId)).update(
            mapOf(
                "status" to safeStatus,
                "receiptNumber" to finalNo,
                "adminNote" to adminNote.trim().take(400),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // Support Tickets & Feedback Desk
    // -------------------------------------------------------------------------
    fun observeSupportTickets(isAdmin: Boolean): Flow<List<SupportTicket>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) {
            db.collection("support_tickets")
        } else {
            db.collection("support_tickets").whereEqualTo("studentUid", uid)
        }
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    SupportTicket(
                        id = doc.getString("id") ?: doc.id,
                        studentUid = doc.getString("studentUid").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        category = doc.getString("category") ?: "General",
                        subject = doc.getString("subject").orEmpty(),
                        message = doc.getString("message").orEmpty(),
                        status = doc.getString("status") ?: "OPEN",
                        adminReply = doc.getString("adminReply").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun createSupportTicket(
        studentName: String,
        category: String,
        subject: String,
        message: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        require(subject.isNotBlank() && message.isNotBlank()) { "Subject and message are required." }
        val id = "tkt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "studentUid" to uid,
            "studentName" to studentName.trim().ifBlank { "RAS Student" }.take(100),
            "category" to category.trim().ifBlank { "General" }.take(60),
            "subject" to subject.trim().take(160),
            "message" to message.trim().take(2000),
            "status" to "OPEN",
            "adminReply" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("support_tickets").document(id).set(payload).await()
    }

    suspend fun replySupportTicket(
        ticketId: String,
        status: String,
        adminReply: String
    ): Result<Unit> = runCatching {
        val safeStatus = when (status.uppercase()) {
            "OPEN", "IN_PROGRESS", "RESOLVED" -> status.uppercase()
            else -> "IN_PROGRESS"
        }
        db.collection("support_tickets").document(sanitizeId(ticketId)).update(
            mapOf(
                "status" to safeStatus,
                "adminReply" to adminReply.trim().take(2000),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // One-time Referral Code Claim
    // -------------------------------------------------------------------------
    suspend fun fetchReferralClaim(): ReferralClaim? {
        val uid = currentUid() ?: return null
        return runCatching {
            val doc = db.collection("referral_claims").document(uid).get().await()
            if (!doc.exists()) return null
            ReferralClaim(
                claimerUid = doc.getString("claimerUid") ?: uid,
                claimerCode = doc.getString("claimerCode").orEmpty(),
                referrerCode = doc.getString("referrerCode").orEmpty(),
                bonusXp = (doc.getLong("bonusXp") ?: 0L).toInt(),
                createdAt = doc.getTimestamp("createdAt")
            )
        }.getOrNull()
    }

    suspend fun claimReferralCode(myCode: String, friendCode: String, bonusXp: Int = 100): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val cleanFriend = friendCode.trim().uppercase()
        val cleanMine = myCode.trim().uppercase()
        require(cleanFriend.length >= 4) { "Enter a valid invite code (e.g., RAS-4821)." }
        require(cleanFriend != cleanMine) { "You cannot claim your own referral code." }
        val payload = hashMapOf<String, Any>(
            "claimerUid" to uid,
            "claimerCode" to cleanMine.take(32),
            "referrerCode" to cleanFriend.take(32),
            "bonusXp" to bonusXp.coerceIn(0, 500),
            "createdAt" to Timestamp.now()
        )
        db.collection("referral_claims").document(uid).set(payload).await()
    }
}
