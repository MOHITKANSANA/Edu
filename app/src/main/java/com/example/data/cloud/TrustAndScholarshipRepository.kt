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
                        durationMinutes = (doc.getLong("durationMinutes") ?: 20L).toInt(),
                        totalMarks = (doc.getLong("totalMarks") ?: 10L).toInt(),
                        syllabus = doc.getString("syllabus").orEmpty(),
                        instructions = doc.getString("instructions").orEmpty(),
                        slabsText = doc.getString("slabsText").orEmpty(),
                        answerKeyPdfUrl = doc.getString("answerKeyPdfUrl").orEmpty(),
                        questionsJson = doc.getString("questionsJson") ?: "[]",
                        examOpen = doc.getBoolean("examOpen") ?: false,
                        regOpen = doc.getBoolean("regOpen") ?: false,
                        admitCardOpen = doc.getBoolean("admitCardOpen") ?: false,
                        published = doc.getBoolean("published") ?: true,
                        regStartMillis = doc.getLong("regStartMillis") ?: 0L,
                        regEndMillis = doc.getLong("regEndMillis") ?: 0L,
                        admitCardReleaseMillis = doc.getLong("admitCardReleaseMillis") ?: 0L,
                        examStartMillis = doc.getLong("examStartMillis") ?: 0L,
                        examEndMillis = doc.getLong("examEndMillis") ?: 0L,
                        resultReleaseMillis = doc.getLong("resultReleaseMillis") ?: 0L,
                        feeMode = doc.getString("feeMode") ?: "FREE",
                        feeAmount = (doc.getLong("feeAmount") ?: 50L).toInt(),
                        upiId = doc.getString("upiId").orEmpty(),
                        upiQrDataUrl = doc.getString("upiQrDataUrl").orEmpty(),
                        cutoffsJson = doc.getString("cutoffsJson") ?: "{}",
                        rewardBatchIdsCsv = doc.getString("rewardBatchIdsCsv").orEmpty(),
                        resultPublished = doc.getBoolean("resultPublished") ?: false,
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
            "durationMinutes" to exam.durationMinutes.coerceIn(1, 300),
            "totalMarks" to exam.totalMarks.coerceIn(1, 1000),
            "syllabus" to exam.syllabus.trim().take(2000),
            "instructions" to exam.instructions.trim().take(3000),
            "slabsText" to exam.slabsText.trim().take(1000),
            "answerKeyPdfUrl" to exam.answerKeyPdfUrl.trim().take(1000),
            "questionsJson" to exam.questionsJson.take(195_000),
            "examOpen" to exam.examOpen,
            "regOpen" to exam.regOpen,
            "admitCardOpen" to exam.admitCardOpen,
            "published" to exam.published,
            "regStartMillis" to exam.regStartMillis,
            "regEndMillis" to exam.regEndMillis,
            "admitCardReleaseMillis" to exam.admitCardReleaseMillis,
            "examStartMillis" to exam.examStartMillis,
            "examEndMillis" to exam.examEndMillis,
            "resultReleaseMillis" to exam.resultReleaseMillis,
            "feeMode" to if (exam.feeMode == "PAID") "PAID" else "FREE",
            "feeAmount" to exam.feeAmount.coerceIn(0, 50000),
            "upiId" to exam.upiId.trim().take(120),
            "upiQrDataUrl" to exam.upiQrDataUrl.take(340_000),
            "cutoffsJson" to exam.cutoffsJson.take(2000),
            "rewardBatchIdsCsv" to exam.rewardBatchIdsCsv.take(1000),
            "resultPublished" to exam.resultPublished,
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
                        dob = doc.getString("dob").orEmpty(),
                        district = doc.getString("district").orEmpty(),
                        category = doc.getString("category") ?: "GEN",
                        medium = doc.getString("medium") ?: "Hindi",
                        mobileNumber = doc.getString("mobileNumber").orEmpty(),
                        photoDataUrl = doc.getString("photoDataUrl").orEmpty(),
                        paymentScreenshotDataUrl = doc.getString("paymentScreenshotDataUrl").orEmpty(),
                        status = doc.getString("status") ?: "PENDING",
                        applicationNumber = doc.getString("applicationNumber").orEmpty(),
                        rollNumber = doc.getString("rollNumber").orEmpty(),
                        seatNumber = doc.getString("seatNumber").orEmpty(),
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
        dob: String,
        district: String,
        category: String,
        medium: String,
        mobileNumber: String,
        photoDataUrl: String,
        paymentScreenshotDataUrl: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in first.")
        val cleanMobile = mobileNumber.filter { it.isDigit() || it == '+' }
        require(fullName.isNotBlank() && fatherName.isNotBlank()) { "Name and father's name are required." }
        require(dob.isNotBlank()) { "Date of Birth (DOB) is required." }
        require(cleanMobile.length in 8..20) { "Enter a valid mobile number." }
        val uniqueSuffix = "${System.currentTimeMillis() % 1_000_000_000L}${(10..99).random()}"
        val id = sanitizeId("reg_${examId}_${uid.take(10)}_$uniqueSuffix")
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "examId" to examId.take(80),
            "studentUid" to uid,
            "fullName" to fullName.trim().take(100),
            "fatherName" to fatherName.trim().take(100),
            "dob" to dob.trim().take(24),
            "district" to district.trim().take(80),
            "category" to category.trim().ifBlank { "GEN" }.take(24),
            "medium" to medium.trim().ifBlank { "Hindi" }.take(24),
            "mobileNumber" to cleanMobile.take(20),
            "photoDataUrl" to photoDataUrl.take(340_000),
            "paymentScreenshotDataUrl" to paymentScreenshotDataUrl.take(340_000),
            "status" to "PENDING",
            "applicationNumber" to "",
            "rollNumber" to "",
            "seatNumber" to "",
            "examSeatNote" to "",
            "adminNote" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("scholarship_registrations").document(id).set(payload).await()
    }

    suspend fun reviewRegistration(
        reg: ScholarshipRegistration,
        status: String,
        customAppNo: String = "",
        customRollNo: String = "",
        customSeatNo: String = "",
        examSeatNote: String = "",
        adminNote: String = ""
    ): Result<Triple<String, String, String>> = runCatching {
        val safeStatus = when (status.uppercase()) {
            "APPROVED", "REJECTED", "PENDING" -> status.uppercase()
            else -> "PENDING"
        }
        val millisTail = (System.currentTimeMillis() % 90000L + 10000L).toString()
        val yearPrefix = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString().takeLast(2)
        val finalApp = if (safeStatus == "APPROVED") {
            customAppNo.filter(Char::isDigit).ifBlank {
                reg.applicationNumber.filter(Char::isDigit).ifBlank { "$yearPrefix$millisTail${(100..999).random()}" }
            }.take(40)
        } else reg.applicationNumber
        val finalRoll = if (safeStatus == "APPROVED") {
            customRollNo.filter(Char::isDigit).ifBlank {
                reg.rollNumber.filter(Char::isDigit).ifBlank { "10$millisTail${(10..99).random()}" }
            }.take(40)
        } else reg.rollNumber
        val finalSeat = if (safeStatus == "APPROVED") {
            customSeatNo.filter(Char::isDigit).ifBlank {
                reg.seatNumber.filter(Char::isDigit).ifBlank { "${(System.currentTimeMillis() % 9000L + 1000L)}" }
            }.take(40)
        } else reg.seatNumber

        db.collection("scholarship_registrations").document(sanitizeId(reg.id)).update(
            mapOf(
                "status" to safeStatus,
                "applicationNumber" to finalApp,
                "rollNumber" to finalRoll,
                "seatNumber" to finalSeat,
                "examSeatNote" to examSeatNote.trim().take(160),
                "adminNote" to adminNote.trim().take(400),
                "updatedAt" to Timestamp.now()
            )
        ).await()

        // Send targeted personal notification to this specific student!
        if (reg.studentUid.isNotBlank() && (safeStatus == "APPROVED" || safeStatus == "REJECTED")) {
            val nid = sanitizeId("p_${reg.id}_${safeStatus.lowercase()}_${System.currentTimeMillis() % 10000}")
            val nTitle = if (safeStatus == "APPROVED") "Scholarship Approved!" else "Scholarship Form Rejected"
            val nMsg = if (safeStatus == "APPROVED") {
                "Congrats ${reg.fullName}! App No: $finalApp | Roll No: $finalRoll | Seat No: $finalSeat. Download Admit Card when released."
            } else {
                "Your form needs attention. ${adminNote.ifBlank { "Please contact coaching admin." }}"
            }
            db.collection("personal_notifications").document(nid).set(
                hashMapOf(
                    "id" to nid,
                    "targetUid" to reg.studentUid,
                    "title" to nTitle.take(160),
                    "message" to nMsg.take(1000),
                    "category" to "Scholarship",
                    "createdAt" to Timestamp.now()
                )
            ).await()
        }
        Triple(finalApp, finalRoll, finalSeat)
    }

    // -------------------------------------------------------------------------
    // Public Non-PII Scholarship Results & Attempts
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
                            applicationNumber = doc.getString("applicationNumber").orEmpty(),
                            rollNumber = doc.getString("rollNumber").orEmpty(),
                            seatNumber = doc.getString("seatNumber").orEmpty(),
                            category = doc.getString("category") ?: "GEN",
                            displayName = doc.getString("displayName").orEmpty(),
                            district = doc.getString("district").orEmpty(),
                            score = (doc.getLong("score") ?: 0L).toInt(),
                            totalMarks = (doc.getLong("totalMarks") ?: 10L).toInt(),
                            accuracyPct = (doc.getLong("accuracyPct") ?: 0L).toInt(),
                            waiverLabel = doc.getString("waiverLabel").orEmpty(),
                            waiverCouponHint = doc.getString("waiverCouponHint").orEmpty(),
                            claimedCourseIdsCsv = doc.getString("claimedCourseIdsCsv").orEmpty(),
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
        val rollDigits = attempt.rollNumber.filter(Char::isDigit).take(16)
        val id = if (rollDigits.isNotBlank()) {
            sanitizeId("att_${attempt.examId}_${uid.take(8)}_$rollDigits")
        } else {
            sanitizeId("att_${attempt.examId}_${uid.take(12)}")
        }
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "examId" to attempt.examId.take(80),
            "studentUid" to uid,
            "applicationNumber" to attempt.applicationNumber.take(40),
            "rollNumber" to attempt.rollNumber.take(40),
            "seatNumber" to attempt.seatNumber.take(40),
            "category" to attempt.category.ifBlank { "GEN" }.take(24),
            "displayName" to attempt.displayName.trim().ifBlank { "RAS Aspirant" }.take(100),
            "district" to attempt.district.trim().take(80),
            "score" to attempt.score.coerceIn(0, 2000),
            "totalMarks" to attempt.totalMarks.coerceIn(1, 2000),
            "accuracyPct" to attempt.accuracyPct.coerceIn(0, 100),
            "waiverLabel" to attempt.waiverLabel.take(80),
            "waiverCouponHint" to attempt.waiverCouponHint.take(40),
            "claimedCourseIdsCsv" to attempt.claimedCourseIdsCsv.take(1000),
            "submittedAt" to Timestamp.now()
        )
        db.collection("scholarship_attempts").document(id).set(payload).await()
    }

    suspend fun markCoursesClaimed(attemptId: String, courseIdsCsv: String): Result<Unit> = runCatching {
        db.collection("scholarship_attempts").document(sanitizeId(attemptId)).update(
            mapOf(
                "claimedCourseIdsCsv" to courseIdsCsv.take(1000),
                "waiverLabel" to "Free Course Claimed"
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // Official Channels (Bottom of Home Screen)
    // -------------------------------------------------------------------------
    fun observeOfficialChannels(isAdmin: Boolean): Flow<List<OfficialChannel>> = callbackFlow {
        val base = db.collection("cms_official_channels")
        val query = if (isAdmin) base else base.whereEqualTo("published", true)
        val listener = query.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                runCatching {
                    OfficialChannel(
                        id = doc.getString("id") ?: doc.id,
                        title = doc.getString("title").orEmpty(),
                        platform = doc.getString("platform") ?: "TELEGRAM",
                        url = doc.getString("url").orEmpty(),
                        customIconDataUrl = doc.getString("customIconDataUrl").orEmpty(),
                        orderIndex = (doc.getLong("orderIndex") ?: 0L).toInt(),
                        published = doc.getBoolean("published") ?: true,
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }.getOrNull()
            }.orEmpty().sortedBy { it.orderIndex }
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    suspend fun upsertOfficialChannel(ch: OfficialChannel): Result<Unit> = runCatching {
        val id = sanitizeId(ch.id.ifBlank { "ch_${System.currentTimeMillis()}" })
        val payload = hashMapOf<String, Any>(
            "id" to id,
            "title" to ch.title.trim().take(80),
            "platform" to ch.platform.uppercase().take(24),
            "url" to ch.url.trim().take(500),
            "customIconDataUrl" to ch.customIconDataUrl.take(240_000),
            "orderIndex" to ch.orderIndex,
            "published" to ch.published,
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_official_channels").document(id).set(payload).await()
    }

    suspend fun deleteOfficialChannel(id: String): Result<Unit> = runCatching {
        db.collection("cms_official_channels").document(sanitizeId(id)).delete().await()
    }

    // -------------------------------------------------------------------------
    // Personal Notifications (Owner + Admin)
    // -------------------------------------------------------------------------
    fun observePersonalNotifications(): Flow<List<PersonalNotification>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("personal_notifications")
            .whereEqualTo("targetUid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching {
                        PersonalNotification(
                            id = doc.getString("id") ?: doc.id,
                            targetUid = doc.getString("targetUid").orEmpty(),
                            title = doc.getString("title").orEmpty(),
                            message = doc.getString("message").orEmpty(),
                            category = doc.getString("category") ?: "Scholarship",
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }.getOrNull()
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun publishBroadcastAlert(title: String, message: String): Result<Unit> = runCatching {
        val id = sanitizeId("bc_${System.currentTimeMillis()}")
        db.collection("cms_notifications").document(id).set(
            hashMapOf(
                "id" to id,
                "title" to title.trim().take(140),
                "message" to message.trim().take(800),
                "category" to "Scholarship",
                "imageUrl" to "",
                "linkUrl" to "",
                "notifType" to "instant",
                "published" to true,
                "createdAt" to Timestamp.now()
            )
        ).await()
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
    // Official Community, Growth & APK Download Config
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
                        websiteUrl = doc.getString("websiteUrl") ?: "https://smartstudyraj.netlify.app",
                        helplinePhone = doc.getString("helplinePhone").orEmpty(),
                        supportEmail = doc.getString("supportEmail") ?: "mohitkansana82@gmail.com",
                        apkDownloadUrl = doc.getString("apkDownloadUrl").orEmpty(),
                        apkVersionLabel = doc.getString("apkVersionLabel").orEmpty().ifBlank { "Latest Free APK" },
                        promoTagline = doc.getString("promoTagline").orEmpty()
                            .ifBlank { "Rajasthan RAS, SI, Patwar, REET & Sainik Exam Preparation" },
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
            "websiteUrl" to cfg.websiteUrl.trim().ifBlank { "https://smartstudyraj.netlify.app" }.take(500),
            "helplinePhone" to cfg.helplinePhone.trim().take(40),
            "supportEmail" to cfg.supportEmail.trim().take(120),
            "apkDownloadUrl" to cfg.apkDownloadUrl.trim().take(500),
            "apkVersionLabel" to cfg.apkVersionLabel.trim().ifBlank { "Latest Free APK" }.take(60),
            "promoTagline" to cfg.promoTagline.trim().take(240),
            "updatedAt" to Timestamp.now()
        )
        db.collection("cms_community_config").document("main").set(payload).await()
    }

    // -------------------------------------------------------------------------
    // Verified Referral Claims (One-time claim per student; Admin sees totals)
    // -------------------------------------------------------------------------
    fun observeMyReferralClaim(): Flow<ReferralClaimInfo?> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = db.collection("referral_claims").document(uid)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    trySend(
                        ReferralClaimInfo(
                            claimerUid = doc.getString("claimerUid") ?: doc.id,
                            claimerCode = doc.getString("claimerCode").orEmpty(),
                            referrerCode = doc.getString("referrerCode").orEmpty(),
                            bonusXp = (doc.getLong("bonusXp") ?: 100L).toInt(),
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    )
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeAllReferralClaims(isAdmin: Boolean): Flow<List<ReferralClaimInfo>> = callbackFlow {
        if (!isAdmin) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("referral_claims")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    runCatching {
                        ReferralClaimInfo(
                            claimerUid = doc.getString("claimerUid") ?: doc.id,
                            claimerCode = doc.getString("claimerCode").orEmpty(),
                            referrerCode = doc.getString("referrerCode").orEmpty(),
                            bonusXp = (doc.getLong("bonusXp") ?: 100L).toInt(),
                            createdAt = doc.getTimestamp("createdAt")
                        )
                    }.getOrNull()
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun claimReferralCode(
        myCode: String,
        friendCode: String,
        bonusXp: Int = 100
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Please sign in with Google first.")
        val cleanMine = myCode.trim().uppercase().take(32)
        val cleanFriend = friendCode.trim().uppercase().take(32)
        require(cleanFriend.length in 4..32) { "Enter a valid referral code (4+ characters)." }
        require(cleanMine != cleanFriend) { "Apna khud ka referral code claim nahi kar sakte!" }
        val payload = hashMapOf<String, Any>(
            "claimerUid" to uid,
            "claimerCode" to cleanMine,
            "referrerCode" to cleanFriend,
            "bonusXp" to bonusXp.coerceIn(0, 500),
            "createdAt" to Timestamp.now()
        )
        db.collection("referral_claims").document(uid).set(payload).await()
    }
}
