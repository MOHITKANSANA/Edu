package com.example.data.cloud

import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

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
    val durationMinutes: Int = 30,
    val totalMarks: Int = 100,
    val syllabus: String = "",
    val instructions: String = "",
    val slabsText: String = "Rank 1-3: 100% Waiver • Top 10: 50% Waiver • Top 50: 25% Waiver",
    val answerKeyPdfUrl: String = "",
    val questionsJson: String = "[]",
    val examOpen: Boolean = false,
    val published: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun questions(): List<ScholarshipQuestion> = ScholarshipQuestion.listFromJson(questionsJson)
}

/**
 * Private registration document — mobileNumber is strictly owner + Admin ONLY.
 */
data class ScholarshipRegistration(
    val id: String = "",
    val examId: String = "",
    val studentUid: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val district: String = "",
    val category: String = "GEN",
    val medium: String = "Hindi",
    val mobileNumber: String = "",
    val photoDataUrl: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val rollNumber: String = "",
    val examSeatNote: String = "",
    val adminNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Public non-PII Merit List record (ZERO phone, email, or fatherName).
 */
data class ScholarshipAttempt(
    val id: String = "",
    val examId: String = "",
    val studentUid: String = "",
    val rollNumber: String = "",
    val displayName: String = "",
    val district: String = "",
    val score: Int = 0,
    val totalMarks: Int = 100,
    val accuracyPct: Int = 0,
    val waiverLabel: String = "",
    val waiverCouponHint: String = "",
    val submittedAt: Timestamp? = null
)

data class PyqPaper(
    val id: String = "",
    val title: String = "",
    val examName: String = "RPSC RAS",
    val year: Int = 2024,
    val stage: String = "Prelims", // Prelims, Mains GS-I..IV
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
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val createdAt: Timestamp? = null
)

data class CommunityConfig(
    val whatsappUrl: String = "",
    val telegramUrl: String = "",
    val youtubeUrl: String = "",
    val instagramUrl: String = "",
    val websiteUrl: String = "https://rasrajasthan.com",
    val helplinePhone: String = "",
    val supportEmail: String = "mohitkansana82@gmail.com",
    val updatedAt: Timestamp? = null
)
