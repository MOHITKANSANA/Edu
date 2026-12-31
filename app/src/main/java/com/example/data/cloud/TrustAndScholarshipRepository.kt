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

class TrustAndScholarshipRepository(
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
    // Scholarship Exams
    // -------------------------------------------------------------------------
    fun observeScholarshipExams(isAdmin: Boolean): Flow<List<ScholarshipExam>> = callbackFlow {
        val base = db.collection("cms_scholarship_exams")
        val query = if (isAdmin) base else base.whereEqualTo("published", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    ScholarshipExam(
                        id = doc.getString("id") ?: doc.id,
                        title = doc.getString("title").orEmpty(),
                        examDateLabel = doc.getString("examDateLabel").orEmpty(),
                        durationMinutes = (doc.getLong("durationMinutes") ?: 30L).toInt(),
                        totalMarks = (doc.getLong("totalMarks") ?: 100L).toInt(),
                        syllabus = doc.getString("syllabus").orEmpty(),
                        instructions = doc.getString("instructions").orEmpty(),
                        slabsText = doc.getString("slabsText").orEmpty(),
                        answerKeyPdfUrl = doc.getString("answerKeyPdfUrl").orEmpty(),
                        questionsJson = doc.getString("questionsJson") ?: "[]",
                        examOpen = doc.getBoolean("examOpen") ?: false,
                        published = doc.getBoolean("published") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.updatedAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertScholarshipExam(exam: ScholarshipExam): Result<Unit> = runCatching {
        val id = sanitizeId(exam.id.ifBlank { "sch_${System.currentTimeMillis()}" })
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "title" to exam.title.trim().take(160),
            "examDateLabel" to exam.examDateLabel.trim().take(120),
            "durationMinutes" to exam.durationMinutes.coerceIn(5, 300),
            "totalMarks" to exam.totalMarks.coerceIn(1, 1000),
            "syllabus" to exam.syllabus.trim().take(2000),
            "instructions" to exam.instructions.trim().take(3000),
            "slabsText" to exam.slabsText.trim().take(1000),
            "answerKeyPdfUrl" to exam.answerKeyPdfUrl.trim().take(1000),
            "questionsJson" to exam.questionsJson.take(195_000),
            "examOpen" to exam.examOpen,
            "published" to exam.published,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_scholarship_exams").document(id).set(payload).await()
    }

    suspend fun deleteScholarshipExam(examId: String): Result<Unit> = runCatching {
        db.collection("cms_scholarship_exams").document(sanitizeId(examId)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Private Scholarship Registrations (Owner + Admin ONLY)
    // -------------------------------------------------------------------------
    fun observeRegistrations(isAdmin: Boolean): Flow<List<ScholarshipRegistration>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) {
            db.collection("scholarship_registrations")
        } else {
            db.collection("scholarship_registrations").whereEqualTo("studentUid", uid)
        }
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    ScholarshipRegistration(
                        id = doc.getString("id") ?: doc.id,
                        examId = doc.getString("examId").orEmpty(),
                        studentUid = doc.getString("studentUid").orEmpty(),
                        fullName = doc.getString("fullName").orEmpty(),
                        fatherName = doc.getString("fatherName").orEmpty(),
                        district = doc.getString("district").orEmpty(),
                        category = doc.getString("category") ?: "GEN",
                        medium = doc.getString("medium") ?: "Hindi",
                        mobileNumber = doc.getString("mobileNumber").orEmpty(),
                        photoDataUrl = doc.getString("photoDataUrl").orEmpty(),
                        status = doc.getString("status") ?: "PENDING",
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        examSeatNote = doc.getString("examSeatNote").orEmpty(),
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

    suspend fun submitRegistration(
        examId: String,
        fullName: String,
        fatherName: String,
        district: String,
        category: String,
        medium: String,
        mobileNumber: String,
        photoDataUrl: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val cleanMobile = mobileNumber.filter { it.isDigit() || it == '+' }
        require(fullName.isNotBlank() && fatherName.isNotBlank()) { "Full name and father's name are required." }
        require(cleanMobile.length in 8..20) { "Enter a valid mobile number for verification." }
        val id = sanitizeId("reg_${examId}_${uid.take(12)}")
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "examId" to examId.take(80),
            "studentUid" to uid,
            "fullName" to fullName.trim().take(100),
            "fatherName" to fatherName.trim().take(100),
            "district" to district.trim().take(80),
            "category" to category.trim().ifBlank { "GEN" }.take(24),
            "medium" to medium.trim().ifBlank { "Hindi" }.take(24),
            "mobileNumber" to cleanMobile.take(20),
            "photoDataUrl" to photoDataUrl.take(340_000),
            "status" to "PENDING",
            "rollNumber" to "",
            "examSeatNote" to "",
            "adminNote" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("scholarship_registrations").document(id).set(payload).await()
    }

    suspend fun reviewRegistration(
        regId: String,
        status: String,
        rollNumber: String,
        examSeatNote: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        val safeStatus = when (status.uppercase()) {
            "APPROVED", "REJECTED", "PENDING" -> status.uppercase()
            else -> "PENDING"
        }
        val finalRoll = if (safeStatus == "APPROVED" && rollNumber.isBlank()) {
            "SRS-2026-${(System.currentTimeMillis() % 9000L + 1000L)}"
        } else rollNumber.trim().take(40)
        db.collection("scholarship_registrations").document(sanitizeId(regId)).update(
            mapOf(
                "status" to safeStatus,
                "rollNumber" to finalRoll,
                "examSeatNote" to examSeatNote.trim().take(160),
                "adminNote" to adminNote.trim().take(400),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // Public Non-PII Scholarship Merit List & Attempts
    // -------------------------------------------------------------------------
    fun observeAttempts(): Flow<List<ScholarshipAttempt>> = callbackFlow {
        val listener = db.collection("scholarship_attempts")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching {
                        ScholarshipAttempt(
                            id = doc.getString("id") ?: doc.id,
                            examId = doc.getString("examId").orEmpty(),
                            studentUid = doc.getString("studentUid").orEmpty(),
                            rollNumber = doc.getString("rollNumber").orEmpty(),
                            displayName = doc.getString("displayName").orEmpty(),
                            district = doc.getString("district").orEmpty(),
                            score = (doc.getLong("score") ?: 0L).toInt(),
                            totalMarks = (doc.getLong("totalMarks") ?: 100L).toInt(),
                            accuracyPct = (doc.getLong("accuracyPct") ?: 0L).toInt(),
                            waiverLabel = doc.getString("waiverLabel").orEmpty(),
                            waiverCouponHint = doc.getString("waiverCouponHint").orEmpty(),
                            submittedAt = doc.getTimestamp("submittedAt")
                        )
                    }.getOrNull()
                }.orEmpty().sortedWith(compareByDescending<ScholarshipAttempt> { it.score }.thenByDescending { it.accuracyPct })
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitAttempt(attempt: ScholarshipAttempt): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val id = sanitizeId("att_${attempt.examId}_${uid.take(12)}")
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "examId" to attempt.examId.take(80),
            "studentUid" to uid,
            "rollNumber" to attempt.rollNumber.take(40),
            "displayName" to attempt.displayName.trim().ifBlank { "RAS Aspirant" }.take(100),
            "district" to attempt.district.trim().take(80),
            "score" to attempt.score.coerceIn(0, 2000),
            "totalMarks" to attempt.totalMarks.coerceIn(1, 2000),
            "accuracyPct" to attempt.accuracyPct.coerceIn(0, 100),
            "waiverLabel" to attempt.waiverLabel.take(80),
            "waiverCouponHint" to attempt.waiverCouponHint.take(40),
            "submittedAt" to Timestamp.now()
        )
        db.collection("scholarship_attempts").document(id).set(payload).await()
    }

    // -------------------------------------------------------------------------
    // Previous Year RPSC Paper Bank
    // -------------------------------------------------------------------------
    fun observePyqPapers(isAdmin: Boolean): Flow<List<PyqPaper>> = callbackFlow {
        val base = db.collection("cms_pyq_papers")
        val query = if (isAdmin) base else base.whereEqualTo("published", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    PyqPaper(
                        id = doc.getString("id") ?: doc.id,
                        title = doc.getString("title").orEmpty(),
                        examName = doc.getString("examName") ?: "RPSC RAS",
                        year = (doc.getLong("year") ?: 2024L).toInt(),
                        stage = doc.getString("stage") ?: "Prelims",
                        durationMinutes = (doc.getLong("durationMinutes") ?: 180L).toInt(),
                        pdfUrl = doc.getString("pdfUrl").orEmpty(),
                        published = doc.getBoolean("published") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.year }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertPyqPaper(paper: PyqPaper): Result<Unit> = runCatching {
        val id = sanitizeId(paper.id.ifBlank { "pyq_${paper.year}_${System.currentTimeMillis() % 10000}" })
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "title" to paper.title.trim().take(160),
            "examName" to paper.examName.trim().take(80),
            "year" to paper.year.coerceIn(1990, 2050),
            "stage" to paper.stage.trim().take(40),
            "durationMinutes" to paper.durationMinutes.coerceIn(15, 360),
            "pdfUrl" to paper.pdfUrl.trim().take(1000),
            "published" to paper.published,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_pyq_papers").document(id).set(payload).await()
    }

    suspend fun deletePyqPaper(id: String): Result<Unit> = runCatching {
        db.collection("cms_pyq_papers").document(sanitizeId(id)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Toppers Copy Showcase
    // -------------------------------------------------------------------------
    fun observeToppersCopies(isAdmin: Boolean): Flow<List<TopperCopy>> = callbackFlow {
        val base = db.collection("cms_toppers_copies")
        val query = if (isAdmin) base else base.whereEqualTo("published", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    TopperCopy(
                        id = doc.getString("id") ?: doc.id,
                        title = doc.getString("title").orEmpty(),
                        topperName = doc.getString("topperName").orEmpty(),
                        rankLabel = doc.getString("rankLabel").orEmpty(),
                        examYear = doc.getString("examYear") ?: "2023",
                        paper = doc.getString("paper") ?: "GS-I",
                        scoreLabel = doc.getString("scoreLabel").orEmpty(),
                        tipsSummary = doc.getString("tipsSummary").orEmpty(),
                        pdfUrl = doc.getString("pdfUrl").orEmpty(),
                        published = doc.getBoolean("published") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedByDescending { it.examYear }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertTopperCopy(copy: TopperCopy): Result<Unit> = runCatching {
        val id = sanitizeId(copy.id.ifBlank { "top_${System.currentTimeMillis()}" })
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "title" to copy.title.trim().take(160),
            "topperName" to copy.topperName.trim().take(100),
            "rankLabel" to copy.rankLabel.trim().take(40),
            "examYear" to copy.examYear.trim().take(16),
            "paper" to copy.paper.trim().take(40),
            "scoreLabel" to copy.scoreLabel.trim().take(40),
            "tipsSummary" to copy.tipsSummary.trim().take(1200),
            "pdfUrl" to copy.pdfUrl.trim().take(1000),
            "published" to copy.published,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_toppers_copies").document(id).set(payload).await()
    }

    suspend fun deleteTopperCopy(id: String): Result<Unit> = runCatching {
        db.collection("cms_toppers_copies").document(sanitizeId(id)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Moderated Testimonials & Result Wall
    // -------------------------------------------------------------------------
    fun observeTestimonials(isAdmin: Boolean): Flow<List<TestimonialEntry>> = callbackFlow {
        val uid = currentUid()
        val base = db.collection("cms_testimonials")
        val query = if (isAdmin) base else base.whereEqualTo("status", "APPROVED")
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    TestimonialEntry(
                        id = doc.getString("id") ?: doc.id,
                        studentUid = doc.getString("studentUid").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        rankOrExam = doc.getString("rankOrExam").orEmpty(),
                        district = doc.getString("district").orEmpty(),
                        quote = doc.getString("quote").orEmpty(),
                        status = doc.getString("status") ?: "PENDING",
                        createdAt = doc.getTimestamp("createdAt")
                    )
                }.getOrNull()
            }.orEmpty().filter { isAdmin || it.status == "APPROVED" || it.studentUid == uid }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun submitTestimonial(
        studentName: String,
        rankOrExam: String,
        district: String,
        quote: String,
        autoApproveAsAdmin: Boolean = false
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val id = "tst_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "studentUid" to uid,
            "studentName" to studentName.trim().take(100),
            "rankOrExam" to rankOrExam.trim().take(80),
            "district" to district.trim().take(80),
            "quote" to quote.trim().take(1000),
            "status" to if (autoApproveAsAdmin) "APPROVED" else "PENDING",
            "createdAt" to Timestamp.now()
        )
        db.collection("cms_testimonials").document(id).set(payload).await()
    }

    suspend fun updateTestimonialStatus(id: String, status: String): Result<Unit> = runCatching {
        val safe = when (status.uppercase()) {
            "APPROVED", "REJECTED", "PENDING" -> status.uppercase()
            else -> "PENDING"
        }
        db.collection("cms_testimonials").document(sanitizeId(id)).update("status", safe).await()
    }

    suspend fun deleteTestimonial(id: String): Result<Unit> = runCatching {
        db.collection("cms_testimonials").document(sanitizeId(id)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Official Community & Legal Config
    // -------------------------------------------------------------------------
    fun observeCommunityConfig(): Flow<CommunityConfig> = callbackFlow {
        val listener = db.collection("cms_community_config").document("main")
            .addSnapshotListener { doc, _ ->
                val cfg = if (doc != null && doc.exists()) {
                    CommunityConfig(
                        whatsappUrl = doc.getString("whatsappUrl").orEmpty(),
                        telegramUrl = doc.getString("telegramUrl").orEmpty(),
                        youtubeUrl = doc.getString("youtubeUrl").orEmpty(),
                        instagramUrl = doc.getString("instagramUrl").orEmpty(),
                        websiteUrl = doc.getString("websiteUrl") ?: "https://rasrajasthan.com",
                        helplinePhone = doc.getString("helplinePhone").orEmpty(),
                        supportEmail = doc.getString("supportEmail") ?: "mohitkansana82@gmail.com",
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                } else CommunityConfig()
                trySend(cfg)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveCommunityConfig(cfg: CommunityConfig): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any>(
            "whatsappUrl" to cfg.whatsappUrl.trim().take(500),
            "telegramUrl" to cfg.telegramUrl.trim().take(500),
            "youtubeUrl" to cfg.youtubeUrl.trim().take(500),
            "instagramUrl" to cfg.instagramUrl.trim().take(500),
            "websiteUrl" to cfg.websiteUrl.trim().ifBlank { "https://rasrajasthan.com" }.take(500),
            "helplinePhone" to cfg.helplinePhone.trim().take(40),
            "supportEmail" to cfg.supportEmail.trim().take(120),
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_community_config").document("main").set(payload).await()
    }
}
