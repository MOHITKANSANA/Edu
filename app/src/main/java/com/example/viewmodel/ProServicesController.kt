package com.example.viewmodel

import android.content.Context
import com.example.data.cloud.CouponCode
import com.example.data.cloud.FeeReceipt
import com.example.data.cloud.LeaderboardEntry
import com.example.data.cloud.PlannerTask
import com.example.data.cloud.ProServicesCloudRepository
import com.example.data.cloud.ReferralClaim
import com.example.data.cloud.SupportTicket
import com.example.data.cloud.TimetableSlot
import com.example.util.ClassReminderHelper
import com.example.util.ProLocalState
import com.example.util.ProServicesLocalStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

/**
 * Dedicated state holder for the Professional Coaching Services suite.
 * Keeps MainViewModel lean while providing live Firestore streams + atomic local state.
 */
class ProServicesController(
    private val context: Context,
    val currentUid: String,
    val isAdmin: Boolean,
    private val onRewardXp: (xp: Int, minutes: Int) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo = ProServicesCloudRepository(context.applicationContext)

    private val _local = MutableStateFlow(ProServicesLocalStore.load(context, currentUid))
    val local: StateFlow<ProLocalState> = _local.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    private val _timetable = MutableStateFlow<List<TimetableSlot>>(emptyList())
    val timetable: StateFlow<List<TimetableSlot>> = _timetable.asStateFlow()

    private val _coupons = MutableStateFlow<List<CouponCode>>(emptyList())
    val coupons: StateFlow<List<CouponCode>> = _coupons.asStateFlow()

    private val _feeReceipts = MutableStateFlow<List<FeeReceipt>>(emptyList())
    val feeReceipts: StateFlow<List<FeeReceipt>> = _feeReceipts.asStateFlow()

    private val _supportTickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    val supportTickets: StateFlow<List<SupportTicket>> = _supportTickets.asStateFlow()

    private val _referralClaim = MutableStateFlow<ReferralClaim?>(null)
    val referralClaim: StateFlow<ReferralClaim?> = _referralClaim.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val studentRollId: String = run {
        val code = abs(currentUid.hashCode() % 90000) + 10000
        "SR-$code"
    }

    val referralCode: String = run {
        val code = abs((currentUid + "_ras").hashCode() % 9000) + 1000
        "RAS-$code"
    }

    init {
        markTodayActive()
        scope.launch { repo.observeLeaderboard(100L).collect { _leaderboard.value = it } }
        scope.launch { repo.observeTimetable(isAdmin).collect { _timetable.value = it } }
        scope.launch { repo.observeCoupons(isAdmin).collect { _coupons.value = it } }
        scope.launch { repo.observeFeeReceipts(isAdmin).collect { _feeReceipts.value = it } }
        scope.launch { repo.observeSupportTickets(isAdmin).collect { _supportTickets.value = it } }
        scope.launch {
            val remoteSyllabus = repo.loadCompletedSyllabusIds()
            if (remoteSyllabus.isNotEmpty()) {
                updateLocal { it.copy(completedSyllabusIds = it.completedSyllabusIds + remoteSyllabus) }
            }
            val claim = repo.fetchReferralClaim()
            if (claim != null) {
                _referralClaim.value = claim
                updateLocal { it.copy(claimedReferralCode = claim.referrerCode) }
            }
        }
    }

    fun dispose() {
        scope.cancel()
    }

    private fun updateLocal(transform: (ProLocalState) -> ProLocalState) {
        _local.update { old ->
            val next = transform(old)
            ProServicesLocalStore.save(context, currentUid, next)
            next
        }
    }

    fun markTodayActive() {
        val today = ProServicesLocalStore.todayKey()
        if (today !in _local.value.activeDates) {
            updateLocal { it.copy(activeDates = it.activeDates + today) }
        }
    }

    fun syncMyLeaderboard(
        displayName: String,
        district: String,
        selectedExamId: String,
        xpPoints: Long,
        streakDays: Long,
        photoUrl: String
    ) {
        scope.launch {
            repo.syncLeaderboardEntry(
                LeaderboardEntry(
                    userId = currentUid,
                    displayName = displayName.ifBlank { "RAS Aspirant" },
                    district = district,
                    selectedExamId = selectedExamId.ifBlank { "ras" },
                    xpPoints = xpPoints,
                    streakDays = streakDays,
                    photoUrl = photoUrl,
                    rollId = studentRollId,
                    referralCode = referralCode
                )
            )
        }
    }

    // --- Study Planner & Exam Countdown ---
    fun setTargetExam(label: String, targetMillis: Long) {
        updateLocal { it.copy(targetExamLabel = label.trim().ifBlank { "RAS Prelims" }, targetExamMillis = targetMillis) }
        onToast("Exam countdown updated")
    }

    fun addPlannerTask(title: String, subject: String, minutes: Int) {
        if (title.isBlank()) return
        val task = PlannerTask(
            id = "task_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            subject = subject.trim().ifBlank { "General" },
            durationMinutes = minutes.coerceIn(5, 300),
            dateKey = ProServicesLocalStore.todayKey(),
            completed = false
        )
        updateLocal { it.copy(tasks = listOf(task) + it.tasks) }
        onToast("Task added to today's plan")
    }

    fun togglePlannerTask(taskId: String) {
        var becameDone = false
        var mins = 0
        updateLocal { state ->
            state.copy(
                tasks = state.tasks.map { t ->
                    if (t.id == taskId) {
                        if (!t.completed) {
                            becameDone = true
                            mins = t.durationMinutes.coerceAtMost(90)
                        }
                        t.copy(completed = !t.completed)
                    } else t
                }
            )
        }
        if (becameDone) {
            markTodayActive()
            onRewardXp(20, mins / 2)
            onToast("Task complete! +20 XP earned")
        }
    }

    fun deletePlannerTask(taskId: String) {
        updateLocal { state -> state.copy(tasks = state.tasks.filterNot { it.id == taskId }) }
    }

    // --- Syllabus Tracker ---
    fun toggleSyllabusTopic(topicId: String) {
        var added = false
        var nextIds: Set<String> = emptySet()
        updateLocal { state ->
            val set = state.completedSyllabusIds.toMutableSet()
            if (topicId in set) {
                set.remove(topicId)
            } else {
                set.add(topicId)
                added = true
            }
            nextIds = set
            state.copy(completedSyllabusIds = set)
        }
        if (added) {
            markTodayActive()
            onRewardXp(10, 0)
        }
        scope.launch { repo.saveCompletedSyllabusIds(nextIds) }
    }

    // --- Focus Pomodoro ---
    fun logFocusSession(minutes: Int) {
        val safeMins = minutes.coerceIn(1, 180)
        updateLocal {
            it.copy(
                totalFocusMinutes = it.totalFocusMinutes + safeMins,
                activeDates = it.activeDates + ProServicesLocalStore.todayKey()
            )
        }
        val xp = (safeMins * 2).coerceIn(10, 150)
        onRewardXp(xp, safeMins)
        onToast("Focus logged: $safeMins min (+$xp XP)")
    }

    // --- Timetable & Reminders ---
    fun toggleTimetableReminder(slot: TimetableSlot) {
        val enabling = slot.id !in _local.value.reminderSlotIds
        updateLocal { state ->
            val next = if (enabling) state.reminderSlotIds + slot.id else state.reminderSlotIds - slot.id
            state.copy(reminderSlotIds = next)
        }
        if (enabling) {
            ClassReminderHelper.showReminderConfirmation(
                context,
                slot.title,
                "${slot.dayLabel()} • ${slot.startTimeLabel}"
            )
            onToast("Reminder saved for ${slot.title}")
        } else {
            onToast("Reminder removed")
        }
    }

    fun saveTimetableSlot(slot: TimetableSlot) {
        scope.launch {
            _busy.value = true
            repo.upsertTimetableSlot(slot)
                .onSuccess { onToast("Timetable slot published") }
                .onFailure { onToast(it.localizedMessage ?: "Failed to save slot") }
            _busy.value = false
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        scope.launch {
            repo.deleteTimetableSlot(slotId)
                .onSuccess { onToast("Class slot deleted") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    // --- Coupons & Fee Receipts ---
    fun saveCoupon(coupon: CouponCode) {
        scope.launch {
            _busy.value = true
            repo.upsertCoupon(coupon)
                .onSuccess { onToast("Coupon ${coupon.code.uppercase()} saved") }
                .onFailure { onToast(it.localizedMessage ?: "Failed to save coupon") }
            _busy.value = false
        }
    }

    fun deleteCoupon(code: String) {
        scope.launch {
            repo.deleteCoupon(code)
                .onSuccess { onToast("Coupon deleted") }
                .onFailure { onToast(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun submitFeeReceipt(
        studentName: String,
        batchId: String,
        batchTitle: String,
        baseAmountInr: Int,
        couponCodeInput: String,
        paymentRef: String
    ) {
        scope.launch {
            _busy.value = true
            val match = _coupons.value.firstOrNull {
                it.active && it.code.equals(couponCodeInput.trim(), ignoreCase = true)
            }
            val discount = match?.computeDiscount(baseAmountInr) ?: 0
            repo.submitFeeReceipt(
                studentName = studentName,
                batchId = batchId,
                batchTitle = batchTitle,
                baseAmountInr = baseAmountInr,
                discountInr = discount,
                couponCode = match?.code.orEmpty(),
                paymentRef = paymentRef
            ).onSuccess {
                onToast("Fee reference submitted for Admin verification")
            }.onFailure {
                onToast(it.localizedMessage ?: "Submission failed")
            }
            _busy.value = false
        }
    }

    fun reviewFeeReceipt(receiptId: String, status: String, receiptNumber: String, adminNote: String) {
        scope.launch {
            _busy.value = true
            repo.reviewFeeReceipt(receiptId, status, receiptNumber, adminNote)
                .onSuccess { onToast("Receipt updated to $status") }
                .onFailure { onToast(it.localizedMessage ?: "Update failed") }
            _busy.value = false
        }
    }

    // --- Support Tickets ---
    fun submitSupportTicket(studentName: String, category: String, subject: String, message: String) {
        scope.launch {
            _busy.value = true
            repo.createSupportTicket(studentName, category, subject, message)
                .onSuccess { onToast("Support ticket created") }
                .onFailure { onToast(it.localizedMessage ?: "Could not create ticket") }
            _busy.value = false
        }
    }

    fun replySupportTicket(ticketId: String, status: String, adminReply: String) {
        scope.launch {
            _busy.value = true
            repo.replySupportTicket(ticketId, status, adminReply)
                .onSuccess { onToast("Reply saved ($status)") }
                .onFailure { onToast(it.localizedMessage ?: "Reply failed") }
            _busy.value = false
        }
    }

    // --- Referral Claim ---
    fun claimReferral(friendCode: String) {
        scope.launch {
            _busy.value = true
            repo.claimReferralCode(referralCode, friendCode, 100)
                .onSuccess {
                    val clean = friendCode.trim().uppercase()
                    _referralClaim.value = ReferralClaim(
                        claimerUid = currentUid,
                        claimerCode = referralCode,
                        referrerCode = clean,
                        bonusXp = 100
                    )
                    updateLocal { it.copy(claimedReferralCode = clean) }
                    onRewardXp(100, 0)
                    onToast("Referral applied! +100 XP bonus awarded")
                }
                .onFailure {
                    onToast(it.localizedMessage ?: "Could not claim code")
                }
            _busy.value = false
        }
    }
}
