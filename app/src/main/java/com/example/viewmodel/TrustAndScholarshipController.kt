package com.example.viewmodel

import android.content.Context
import com.example.data.cloud.CommunityConfig
import com.example.data.cloud.OfficialChannel
import com.example.data.cloud.PersonalNotification
import com.example.data.cloud.PyqPaper
import com.example.data.cloud.ReferralClaimInfo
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

    private val _officialChannels = MutableStateFlow<List<OfficialChannel>>(emptyList())
    val officialChannels: StateFlow<List<OfficialChannel>> = _officialChannels.asStateFlow()

    private val _personalNotifications = MutableStateFlow<List<PersonalNotification>>(emptyList())
    val personalNotifications: StateFlow<List<PersonalNotification>> = _personalNotifications.asStateFlow()

    private val _myReferralClaim = MutableStateFlow<ReferralClaimInfo?>(null)
    val myReferralClaim: StateFlow<ReferralClaimInfo?> = _myReferralClaim.asStateFlow()

    private val _allReferralClaims = MutableStateFlow<List<ReferralClaimInfo>>(emptyList())
    val allReferralClaims: StateFlow<List<ReferralClaimInfo>> = _allReferralClaims.asStateFlow()

    val myReferralCode: String = run {
        val seed = kotlin.math.abs(currentUid.ifBlank { "SUPER" }.hashCode())
        "RAS${(seed % 900000 + 100000)}"
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun isDailyDoneToday(): Boolean = prefs.getString("last_date", "") == todayKey()

    init {
        scope.launch { repo.observeScholarshipExams(isAdmin).collect { _exams.value = it } }
        scope.launch { repo.observeRegistrations(isAdmin).collect { _registrations.value = it } }
        scope.launch { repo.observeAttempts().collect { _attempts.value = it } }
        scope.launch { repo.observeOfficialChannels(isAdmin).collect { _officialChannels.value = it } }
        scope.launch { repo.observePersonalNotifications().collect { _personalNotifications.value = it } }
        scope.launch { repo.observePyqPapers(isAdmin).collect { _pyqPapers.value = it } }
        scope.launch { repo.observeToppersCopies(isAdmin).collect { _toppersCopies.value = it } }
        scope.launch { repo.observeTestimonials(isAdmin).collect { _testimonials.value = it } }
        scope.launch { repo.observeCommunityConfig().collect { _community.value = it } }
        scope.launch { repo.observeMyReferralClaim().collect { _myReferralClaim.value = it } }
        scope.launch { repo.observeAllReferralClaims(isAdmin).collect { _allReferralClaims.value = it } }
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
    fun saveScholarshipExam(exam: ScholarshipExam, notifyAll: Boolean = false) {
        scope.launch {
            _busy.value = true
            repo.upsertScholarshipExam(exam)
                .onSuccess {
                    if (notifyAll) {
                        repo.publishBroadcastAlert(
                            title = if (exam.resultPublished) "Scholarship Result Declared!" else "Scholarship Update: ${exam.title}",
                            message = if (exam.resultPublished) {
                                "Result aur Category Cut-off jaari ho chuke hain! Apna Roll No. aur Seat No. daalkar result check karein."
                            } else {
                                "Naya Scholarship schedule/update live hai. Scholarship Portal mein jaakar check karein."
                            }
                        )
                    }
                    onToast("Scholarship exam saved" + if (notifyAll) " & notified all!" else "")
                }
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
        dob: String,
        district: String,
        category: String,
        medium: String,
        mobileNumber: String,
        photoDataUrl: String,
        paymentScreenshotDataUrl: String
    ) {
        scope.launch {
            _busy.value = true
            repo.submitRegistration(examId, fullName, fatherName, dob, district, category, medium, mobileNumber, photoDataUrl, paymentScreenshotDataUrl)
                .onSuccess { onToast("Form submitted! Admin approval ke baad Application/Roll/Seat No. milega.") }
                .onFailure { onToast(it.localizedMessage ?: "Registration failed") }
            _busy.value = false
        }
    }

    fun reviewRegistration(
        reg: ScholarshipRegistration,
        status: String,
        appNo: String = "",
        rollNo: String = "",
        seatNo: String = "",
        examSeatNote: String = "",
        adminNote: String = ""
    ) {
        scope.launch {
            _busy.value = true
            repo.reviewRegistration(reg, status, appNo, rollNo, seatNo, examSeatNote, adminNote)
                .onSuccess { (a, r, s) ->
                    onToast(if (status == "APPROVED") "Approved! App:$a | Roll:$r | Seat:$s" else "Updated to $status & student notified")
                }
                .onFailure { onToast(it.localizedMessage ?: "Update failed") }
            _busy.value = false
        }
    }

    // --- Exam Attempt & Free Course Claim ---
    fun submitScholarshipAttempt(attempt: ScholarshipAttempt, onDone: (ScholarshipAttempt) -> Unit) {
        scope.launch {
            _busy.value = true
            repo.submitAttempt(attempt)
                .onSuccess {
                    onRewardXp(50, 15)
                    onToast("Test submitted! Result declare hone par Rank & Cut-off dikhega.")
                    onDone(attempt)
                }
                .onFailure { onToast(it.localizedMessage ?: "Submission failed") }
            _busy.value = false
        }
    }

    fun claimFreeCourses(attemptId: String, courseIds: List<String>, onSuccess: () -> Unit) {
        scope.launch {
            _busy.value = true
            repo.markCoursesClaimed(attemptId, courseIds.joinToString(","))
                .onSuccess {
                    onToast("${courseIds.size} free course(s) unlocked!")
                    onSuccess()
                }
                .onFailure { onToast(it.localizedMessage ?: "Claim failed") }
            _busy.value = false
        }
    }

    // --- Official Channels ---
    fun saveOfficialChannel(ch: OfficialChannel) {
        scope.launch {
            _busy.value = true
            repo.upsertOfficialChannel(ch)
                .onSuccess { onToast("Official channel saved!") }
                .onFailure { onToast(it.localizedMessage ?: "Save failed") }
            _busy.value = false
        }
    }

    fun deleteOfficialChannel(id: String) {
        scope.launch {
            repo.deleteOfficialChannel(id)
                .onSuccess { onToast("Channel deleted") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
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
                .onSuccess { onToast("Growth & APK Download settings saved!") }
                .onFailure { onToast(it.localizedMessage ?: "Save failed") }
        }
    }

    fun claimReferralCode(friendCode: String, onSuccess: () -> Unit = {}) {
        scope.launch {
            _busy.value = true
            repo.claimReferralCode(myCode = myReferralCode, friendCode = friendCode, bonusXp = 100)
                .onSuccess {
                    onRewardXp(100, 0)
                    onToast("🎉 Referral claimed! +100 Bonus XP credited!")
                    onSuccess()
                }
                .onFailure { onToast(it.localizedMessage ?: "Referral claim failed") }
            _busy.value = false
        }
    }

    fun checkDomainAssetLinks(domain: String = "smartstudyraj.netlify.app") {
        scope.launch {
            _busy.value = true
            _domainResult.value = WebPortalExporter.verifyAssetLinksLive(context, domain)
            _busy.value = false
        }
    }
}
