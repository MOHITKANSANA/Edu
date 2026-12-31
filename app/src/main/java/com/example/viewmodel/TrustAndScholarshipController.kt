package com.example.viewmodel

import android.content.Context
import com.example.data.cloud.CommunityConfig
import com.example.data.cloud.PyqPaper
import com.example.data.cloud.ScholarshipAttempt
import com.example.data.cloud.ScholarshipExam
import com.example.data.cloud.ScholarshipRegistration
import com.example.data.cloud.TestimonialEntry
import com.example.data.cloud.TopperCopy
import com.example.data.cloud.TrustAndScholarshipRepository
import com.example.util.DomainCheckResult
import com.example.util.WebPortalExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrustAndScholarshipController(
    private val context: Context,
    val currentUid: String,
    val isAdmin: Boolean,
    private val onRewardXp: (Int, Int) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo = TrustAndScholarshipRepository(context.applicationContext)
    private val prefs = context.applicationContext.getSharedPreferences("trust_daily_quiz", Context.MODE_PRIVATE)

    private val _exams = MutableStateFlow<List<ScholarshipExam>>(emptyList())
    val exams: StateFlow<List<ScholarshipExam>> = _exams.asStateFlow()

    private val _registrations = MutableStateFlow<List<ScholarshipRegistration>>(emptyList())
    val registrations: StateFlow<List<ScholarshipRegistration>> = _registrations.asStateFlow()

    private val _attempts = MutableStateFlow<List<ScholarshipAttempt>>(emptyList())
    val attempts: StateFlow<List<ScholarshipAttempt>> = _attempts.asStateFlow()

    private val _pyqPapers = MutableStateFlow<List<PyqPaper>>(emptyList())
    val pyqPapers: StateFlow<List<PyqPaper>> = _pyqPapers.asStateFlow()

    private val _toppersCopies = MutableStateFlow<List<TopperCopy>>(emptyList())
    val toppersCopies: StateFlow<List<TopperCopy>> = _toppersCopies.asStateFlow()

    private val _testimonials = MutableStateFlow<List<TestimonialEntry>>(emptyList())
    val testimonials: StateFlow<List<TestimonialEntry>> = _testimonials.asStateFlow()

    private val _community = MutableStateFlow(CommunityConfig())
    val community: StateFlow<CommunityConfig> = _community.asStateFlow()

    private val _domainResult = MutableStateFlow<DomainCheckResult?>(null)
    val domainResult: StateFlow<DomainCheckResult?> = _domainResult.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _dailyQuizDoneToday = MutableStateFlow(isDailyDoneToday())
    val dailyQuizDoneToday: StateFlow<Boolean> = _dailyQuizDoneToday.asStateFlow()

    private val _dailyQuizStreak = MutableStateFlow(prefs.getInt("streak", 0))
    val dailyQuizStreak: StateFlow<Int> = _dailyQuizStreak.asStateFlow()

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun isDailyDoneToday(): Boolean = prefs.getString("last_date", "") == todayKey()

    init {
        scope.launch { repo.observeScholarshipExams(isAdmin).collect { _exams.value = it } }
        scope.launch { repo.observeRegistrations(isAdmin).collect { _registrations.value = it } }
        scope.launch { repo.observeAttempts().collect { _attempts.value = it } }
        scope.launch { repo.observePyqPapers(isAdmin).collect { _pyqPapers.value = it } }
        scope.launch { repo.observeToppersCopies(isAdmin).collect { _toppersCopies.value = it } }
        scope.launch { repo.observeTestimonials(isAdmin).collect { _testimonials.value = it } }
        scope.launch { repo.observeCommunityConfig().collect { _community.value = it } }
    }

    fun dispose() {
        scope.cancel()
    }

    fun markDailyQuizCompleted(score: Int, total: Int) {
        if (!isDailyDoneToday()) {
            val nextStreak = _dailyQuizStreak.value + 1
            prefs.edit().putString("last_date", todayKey()).putInt("streak", nextStreak).apply()
            _dailyQuizStreak.value = nextStreak
            _dailyQuizDoneToday.value = true
            val xp = 25 + score * 10
            onRewardXp(xp, 5)
            onToast("Daily Challenge done! $score/$total (+$xp XP • Streak ${nextStreak}d)")
        } else {
            onToast("Practice done! $score/$total")
        }
    }

    // --- Scholarship Exams ---
    fun saveScholarshipExam(exam: ScholarshipExam) {
        scope.launch {
            _busy.value = true
            repo.upsertScholarshipExam(exam)
                .onSuccess { onToast("Scholarship exam saved") }
                .onFailure { onToast(it.localizedMessage ?: "Failed to save exam") }
            _busy.value = false
        }
    }

    fun deleteScholarshipExam(id: String) {
        scope.launch {
            repo.deleteScholarshipExam(id)
                .onSuccess { onToast("Scholarship exam deleted") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Registration & Approval ---
    fun submitRegistration(
        examId: String,
        fullName: String,
        fatherName: String,
        district: String,
        category: String,
        medium: String,
        mobileNumber: String,
        photoDataUrl: String
    ) {
        scope.launch {
            _busy.value = true
            repo.submitRegistration(examId, fullName, fatherName, district, category, medium, mobileNumber, photoDataUrl)
                .onSuccess { onToast("Form submitted! Waiting for Admin approval to unlock Admit Card.") }
                .onFailure { onToast(it.localizedMessage ?: "Registration failed") }
            _busy.value = false
        }
    }

    fun reviewRegistration(regId: String, status: String, rollNumber: String, examSeatNote: String, adminNote: String) {
        scope.launch {
            _busy.value = true
            repo.reviewRegistration(regId, status, rollNumber, examSeatNote, adminNote)
                .onSuccess { onToast(if (status == "APPROVED") "Approved & Admit Card unlocked!" else "Updated to $status") }
                .onFailure { onToast(it.localizedMessage ?: "Update failed") }
            _busy.value = false
        }
    }

    // --- Exam Attempt ---
    fun submitScholarshipAttempt(attempt: ScholarshipAttempt, onDone: (ScholarshipAttempt) -> Unit) {
        scope.launch {
            _busy.value = true
            repo.submitAttempt(attempt)
                .onSuccess {
                    onRewardXp(50, 15)
                    onToast("Exam submitted! Rank Card ready (+50 XP)")
                    onDone(attempt)
                }
                .onFailure { onToast(it.localizedMessage ?: "Submission failed") }
            _busy.value = false
        }
    }

    // --- PYQ Bank ---
    fun savePyqPaper(paper: PyqPaper) {
        scope.launch {
            repo.upsertPyqPaper(paper)
                .onSuccess { onToast("PYQ paper published") }
                .onFailure { onToast(it.localizedMessage ?: "Save failed") }
        }
    }

    fun deletePyqPaper(id: String) {
        scope.launch {
            repo.deletePyqPaper(id)
                .onSuccess { onToast("PYQ paper removed") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Toppers Copies ---
    fun saveTopperCopy(copy: TopperCopy) {
        scope.launch {
            repo.upsertTopperCopy(copy)
                .onSuccess { onToast("Topper copy published") }
                .onFailure { onToast(it.localizedMessage ?: "Save failed") }
        }
    }

    fun deleteTopperCopy(id: String) {
        scope.launch {
            repo.deleteTopperCopy(id)
                .onSuccess { onToast("Topper copy removed") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Testimonials ---
    fun submitTestimonial(name: String, rankOrExam: String, district: String, quote: String, asAdmin: Boolean = false) {
        scope.launch {
            repo.submitTestimonial(name, rankOrExam, district, quote, autoApproveAsAdmin = asAdmin)
                .onSuccess {
                    onToast(if (asAdmin) "Result added to Result Wall!" else "Submitted! Appears after Admin approval.")
                }
                .onFailure { onToast(it.localizedMessage ?: "Submit failed") }
        }
    }

    fun setTestimonialStatus(id: String, status: String) {
        scope.launch {
            repo.updateTestimonialStatus(id, status)
                .onSuccess { onToast("Marked $status") }
                .onFailure { onToast(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteTestimonial(id: String) {
        scope.launch {
            repo.deleteTestimonial(id)
                .onSuccess { onToast("Removed") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Community Config & Domain Check ---
    fun saveCommunityConfig(cfg: CommunityConfig) {
        scope.launch {
            repo.saveCommunityConfig(cfg)
                .onSuccess { onToast("Official channel links updated") }
                .onFailure { onToast(it.localizedMessage ?: "Save failed") }
        }
    }

    fun checkDomainAssetLinks(domain: String = "rasrajasthan.com") {
        scope.launch {
            _busy.value = true
            _domainResult.value = WebPortalExporter.verifyAssetLinksLive(context, domain)
            _busy.value = false
        }
    }
}
