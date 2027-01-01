package com.example.data.cloud

import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

val SCHOLARSHIP_CATEGORIES = listOf("GEN", "OBC", "EWS", "MBC", "SC", "ST")

data class ScholarshipQuestion(
    val text: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val explanation: String = ""
) {
    companion object {
        fun listToJson(list: List<ScholarshipQuestion>): String {
            val arr = JSONArray()
            list.forEach { q ->
                arr.put(
                    JSONObject().apply {
                        put("text", q.text)
                        put("options", JSONArray(q.options.take(4)))
                        put("correctIndex", q.correctIndex.coerceIn(0, 3))
                        put("explanation", q.explanation)
                    }
                )
            }
            return arr.toString()
        }

        fun listFromJson(raw: String): List<ScholarshipQuestion> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val optArr = o.optJSONArray("options") ?: JSONArray()
                        val opts = (0 until 4).map { idx -> optArr.optString(idx, "") }
                        add(
                            ScholarshipQuestion(
                                text = o.optString("text"),
                                options = opts,
                                correctIndex = o.optInt("correctIndex", 0).coerceIn(0, 3),
                                explanation = o.optString("explanation")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class ScholarshipExam(
    val id: String = "",
    val title: String = "",
    val examDateLabel: String = "",
    val durationMinutes: Int = 20,
    val totalMarks: Int = 10,
    val syllabus: String = "",
    val instructions: String = "",
    val slabsText: String = "Cut-off paar karne wale sabhi chhatron ko Free Course!",
    val answerKeyPdfUrl: String = "",
    val questionsJson: String = "[]",
    val examOpen: Boolean = false,
    val published: Boolean = true,
    // Schedule Time Windows (epoch millis; 0 means not locked yet)
    val regStartMillis: Long = 0L,
    val regEndMillis: Long = 0L,
    val admitCardReleaseMillis: Long = 0L,
    val examStartMillis: Long = 0L,
    val examEndMillis: Long = 0L,
    val resultReleaseMillis: Long = 0L,
    // Fee & Payment QR Config
    val feeMode: String = "FREE", // FREE or PAID
    val feeAmount: Int = 50,
    val upiId: String = "",
    val upiQrDataUrl: String = "",
    // Category Cut-off & Multi-course Rewards
    val cutoffsJson: String = "{}",
    val rewardBatchIdsCsv: String = "",
    val resultPublished: Boolean = false,
    val updatedAt: Timestamp? = null
) {
    fun questions(): List<ScholarshipQuestion> = ScholarshipQuestion.listFromJson(questionsJson)

    fun cutoffMap(): Map<String, Int> {
        if (cutoffsJson.isBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(cutoffsJson)
            val map = linkedMapOf<String, Int>()
            SCHOLARSHIP_CATEGORIES.forEach { cat ->
                if (o.has(cat)) map[cat] = o.optInt(cat, 0)
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun rewardBatchIds(): List<String> =
        rewardBatchIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }

    fun isRegistrationOpen(now: Long = System.currentTimeMillis()): Boolean {
        val afterStart = regStartMillis <= 0L || now >= regStartMillis
        val beforeEnd = regEndMillis <= 0L || now <= regEndMillis
        return afterStart && beforeEnd
    }

    fun isAdmitCardReleased(now: Long = System.currentTimeMillis()): Boolean =
        admitCardReleaseMillis <= 0L || now >= admitCardReleaseMillis

    fun isExamWindowOpen(now: Long = System.currentTimeMillis()): Boolean {
        if (examStartMillis > 0L && now < examStartMillis) return false
        if (examEndMillis > 0L && now >= examEndMillis) return false
        return examOpen || (examStartMillis > 0L && examEndMillis > 0L)
    }

    fun isResultReleased(now: Long = System.currentTimeMillis()): Boolean =
        resultPublished && (resultReleaseMillis <= 0L || now >= resultReleaseMillis)

    /**
     * Hard-stop timer: if exam ends at 11:00 and student joins at 10:55 with 20m duration,
     * returns strictly 300 seconds (5 minutes).
     */
    fun allowedDurationSeconds(now: Long = System.currentTimeMillis()): Int {
        val baseSec = durationMinutes.coerceIn(1, 300) * 60
        if (examEndMillis <= 0L) return baseSec
        val leftSec = ((examEndMillis - now) / 1000L).toInt().coerceAtLeast(0)
        return minOf(baseSec, leftSec)
    }

    companion object {
        fun cutoffsToJson(map: Map<String, Int>): String {
            val o = JSONObject()
            SCHOLARSHIP_CATEGORIES.forEach { cat ->
                map[cat]?.let { o.put(cat, it.coerceAtLeast(0)) }
            }
            return o.toString()
        }
    }
}

/**
 * Private registration document — mobileNumber, DOB & payment screenshot are strictly owner + Admin ONLY.
 */
data class ScholarshipRegistration(
    val id: String = "",
    val examId: String = "",
    val studentUid: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val dob: String = "",
    val district: String = "",
    val category: String = "GEN",
    val medium: String = "Hindi",
    val mobileNumber: String = "",
    val photoDataUrl: String = "",
    val paymentScreenshotDataUrl: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val applicationNumber: String = "",
    val rollNumber: String = "",
    val seatNumber: String = "",
    val examSeatNote: String = "",
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Public non-PII Scholarship Result / Attempt record (ZERO phone, email, DOB, or fatherName).
 */
data class ScholarshipAttempt(
    val id: String = "",
    val examId: String = "",
    val studentUid: String = "",
    val applicationNumber: String = "",
    val rollNumber: String = "",
    val seatNumber: String = "",
    val category: String = "GEN",
    val displayName: String = "",
    val district: String = "",
    val score: Int = 0,
    val totalMarks: Int = 10,
    val accuracyPct: Int = 0,
    val waiverLabel: String = "",
    val waiverCouponHint: String = "",
    val claimedCourseIdsCsv: String = "",
    val submittedAt: Timestamp? = null
) {
    fun claimedCourseIds(): List<String> =
        claimedCourseIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
}

/**
 * Standard competition ranking: identical marks receive identical rank (e.g., 1, 2, 2, 4).
 */
fun computeCompetitionRanks(attempts: List<ScholarshipAttempt>): Map<String, Int> {
    val sorted = attempts.sortedWith(
        compareByDescending<ScholarshipAttempt> { it.score }
            .thenByDescending { it.accuracyPct }
    )
    val ranks = linkedMapOf<String, Int>()
    var lastScore = Int.MIN_VALUE
    var lastRank = 0
    sorted.forEachIndexed { idx, att ->
        val rank = if (att.score == lastScore) lastRank else idx + 1
        lastScore = att.score
        lastRank = rank
        ranks[att.id] = rank
    }
    return ranks
}

data class OfficialChannel(
    val id: String = "",
    val title: String = "",
    val platform: String = "TELEGRAM", // TELEGRAM, YOUTUBE, WHATSAPP, INSTAGRAM, CUSTOM
    val url: String = "",
    val customIconDataUrl: String = "",
    val orderIndex: Int = 0,
    val published: Boolean = true,
    val updatedAt: Timestamp? = null
)

data class PersonalNotification(
    val id: String = "",
    val targetUid: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Scholarship",
    val createdAt: Timestamp? = null
)

data class PyqPaper(
    val id: String = "",
    val title: String = "",
    val examName: String = "RPSC RAS",
    val year: Int = 2024,
    val stage: String = "Prelims",
    val durationMinutes: Int = 180,
    val pdfUrl: String = "",
    val published: Boolean = true,
    val updatedAt: Timestamp? = null
)

data class TopperCopy(
    val id: String = "",
    val title: String = "",
    val topperName: String = "",
    val rankLabel: String = "",
    val examYear: String = "2023",
    val paper: String = "GS-I",
    val scoreLabel: String = "",
    val tipsSummary: String = "",
    val pdfUrl: String = "",
    val published: Boolean = true,
    val updatedAt: Timestamp? = null
)

data class TestimonialEntry(
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val rankOrExam: String = "",
    val district: String = "",
    val quote: String = "",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null
)

data class CommunityConfig(
    val whatsappUrl: String = "",
    val telegramUrl: String = "",
    val youtubeUrl: String = "",
    val instagramUrl: String = "",
    val websiteUrl: String = "https://smartstudyraj.netlify.app",
    val helplinePhone: String = "",
    val supportEmail: String = "mohitkansana82@gmail.com",
    val updatedAt: Timestamp? = null
)
