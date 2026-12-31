package com.example.data.cloud

import com.google.firebase.Timestamp

data class LeaderboardEntry(
    val userId: String = "",
    val displayName: String = "",
    val district: String = "",
    val selectedExamId: String = "ras",
    val xpPoints: Long = 0L,
    val streakDays: Long = 0L,
    val photoUrl: String = "",
    val rollId: String = "",
    val referralCode: String = "",
    val updatedAt: Timestamp? = null
)

data class TimetableSlot(
    val id: String = "",
    val title: String = "",
    val subject: String = "",
    val teacher: String = "",
    val dayOfWeek: Int = 1, // 1 = Mon ... 7 = Sun
    val startTimeLabel: String = "",
    val examId: String = "ras",
    val joinUrl: String = "",
    val published: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun dayLabel(): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        else -> "Sun"
    }
}

data class CouponCode(
    val code: String = "",
    val discountPercent: Int = 0,
    val flatDiscountInr: Int = 0,
    val note: String = "",
    val active: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun computeDiscount(baseAmountInr: Int): Int {
        if (!active || baseAmountInr <= 0) return 0
        val pctOff = (baseAmountInr * discountPercent.coerceIn(0, 100)) / 100
        return (pctOff + flatDiscountInr.coerceAtLeast(0)).coerceIn(0, baseAmountInr)
    }
}

data class FeeReceipt(
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val batchTitle: String = "",
    val baseAmountInr: Int = 0,
    val discountInr: Int = 0,
    val finalAmountInr: Int = 0,
    val couponCode: String = "",
    val paymentRef: String = "",
    val status: String = "PENDING", // PENDING, VERIFIED, REJECTED
    val receiptNumber: String = "",
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class SupportTicket(
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val category: String = "Course & Video",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class ReferralClaim(
    val claimerUid: String = "",
    val claimerCode: String = "",
    val referrerCode: String = "",
    val bonusXp: Int = 100,
    val createdAt: Timestamp? = null
)

data class PlannerTask(
    val id: String = "",
    val title: String = "",
    val subject: String = "Rajasthan GK",
    val durationMinutes: Int = 45,
    val dateKey: String = "",
    val completed: Boolean = false
)

data class CertificateRecord(
    val id: String,
    val title: String,
    val subtitle: String,
    val milestoneLabel: String,
    val earned: Boolean,
    val progressFraction: Float,
    val accentHex: Long
)
