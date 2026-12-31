package com.example.ui.screens.pro

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BatchEntity
import com.example.data.local.QuestionEntity
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TealGlow
import com.example.util.RasSyllabusCatalog
import com.example.viewmodel.ProServicesController
import kotlin.math.max

enum class ProModule(val title: String) {
    LEADERBOARD("Live Rankings"),
    CERTIFICATES("Certificates & Badges"),
    STUDY_PLANNER("Study Planner"),
    REFERRALS("Refer & Earn"),
    TIMETABLE("Live Timetable"),
    FEES_RECEIPTS("Fees & Receipts"),
    SYLLABUS("RAS Syllabus"),
    POMODORO("Focus Timer"),
    MISTAKE_VAULT("Mistake Vault"),
    ID_CARD("Student ID & Streak"),
    OFFLINE_LIBRARY("Offline Library"),
    SUPPORT_DESK("Support Desk"),
    SCHOLARSHIP("Scholarship Exam"),
    PYQ_BANK("PYQ Paper Bank"),
    DAILY_QUIZ("Daily 5-Q Quiz"),
    PARENT_REPORT("Parent Report"),
    TOPPERS_COPY("Toppers Copies"),
    RESULT_WALL("Result Wall"),
    COMMUNITY_HUB("Community Hub"),
    PRIVACY_TERMS("Privacy & Terms")
}

private data class HubTile(
    val module: ProModule,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String = ""
)

@Composable
fun ProServicesHubScreen(
    controller: ProServicesController,
    activeModule: ProModule?,
    onOpenModule: (ProModule?) -> Unit,
    studentName: String,
    district: String,
    examLabel: String,
    selectedExamId: String,
    xpPoints: Long,
    streakDays: Long,
    photoUrl: String,
    batches: List<BatchEntity>,
    questions: List<QuestionEntity>,
    onToggleMistake: (QuestionEntity, Boolean) -> Unit,
    onToggleBookmark: (QuestionEntity) -> Unit,
    onRewardXp: (Int, Int) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    trustController: com.example.viewmodel.TrustAndScholarshipController? = null,
    onOpenPdf: (String, String) -> Unit = { _, _ -> }
) {
    BackHandler {
        if (activeModule != null) onOpenModule(null) else onBack()
    }

    val local by controller.local.collectAsState()
    val leaderboard by controller.leaderboard.collectAsState()
    val timetable by controller.timetable.collectAsState()
    val coupons by controller.coupons.collectAsState()
    val receipts by controller.feeReceipts.collectAsState()
    val tickets by controller.supportTickets.collectAsState()
    val referralClaim by controller.referralClaim.collectAsState()
    val busy by controller.busy.collectAsState()
    val schExams = trustController?.exams?.collectAsState()?.value.orEmpty()
    val schRegs = trustController?.registrations?.collectAsState()?.value.orEmpty()
    val schAttempts = trustController?.attempts?.collectAsState()?.value.orEmpty()
    val pyqPapers = trustController?.pyqPapers?.collectAsState()?.value.orEmpty()
    val toppersCopies = trustController?.toppersCopies?.collectAsState()?.value.orEmpty()
    val testimonials = trustController?.testimonials?.collectAsState()?.value.orEmpty()
    val communityCfg = trustController?.community?.collectAsState()?.value ?: com.example.data.cloud.CommunityConfig()
    val dailyDone = trustController?.dailyQuizDoneToday?.collectAsState()?.value ?: false
    val dailyStreak = trustController?.dailyQuizStreak?.collectAsState()?.value ?: 0
    val trustBusy = trustController?.busy?.collectAsState()?.value ?: false
    val schExams = trustController?.exams?.collectAsState()?.value.orEmpty()
    val schRegs = trustController?.registrations?.collectAsState()?.value.orEmpty()
    val schAttempts = trustController?.attempts?.collectAsState()?.value.orEmpty()
    val pyqPapers = trustController?.pyqPapers?.collectAsState()?.value.orEmpty()
    val toppersCopies = trustController?.toppersCopies?.collectAsState()?.value.orEmpty()
    val testimonials = trustController?.testimonials?.collectAsState()?.value.orEmpty()
    val communityCfg = trustController?.community?.collectAsState()?.value ?: com.example.data.cloud.CommunityConfig()
    val dailyDone = trustController?.dailyQuizDoneToday?.collectAsState()?.value ?: false
    val dailyStreak = trustController?.dailyQuizStreak?.collectAsState()?.value ?: 0
    val trustBusy = trustController?.busy?.collectAsState()?.value ?: false

    val mistakeCount = questions.count { it.isMistake || it.isBookmarked }
    val syllabusPct = if (RasSyllabusCatalog.topics.isEmpty()) 0 else
        (local.completedSyllabusIds.size * 100) / RasSyllabusCatalog.topics.size
    val daysLeft = max(0L, (local.targetExamMillis - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))

    if (activeModule != null) {
        when (activeModule) {
            ProModule.LEADERBOARD -> LeaderboardScreen(
                entries = leaderboard,
                currentUid = controller.currentUid,
                myExamId = selectedExamId,
                myDistrict = district,
                myDisplayName = studentName,
                myXp = xpPoints,
                myStreak = streakDays,
                onRefreshRank = {
                    controller.syncMyLeaderboard(studentName, district, selectedExamId, xpPoints, streakDays, photoUrl)
                    onToast("Rank synced live!")
                },
                onBack = { onOpenModule(null) }
            )
            ProModule.STUDY_PLANNER -> StudyPlannerScreen(
                localState = local,
                onSetTargetExam = controller::setTargetExam,
                onAddTask = controller::addPlannerTask,
                onToggleTask = controller::togglePlannerTask,
                onDeleteTask = controller::deletePlannerTask,
                onBack = { onOpenModule(null) }
            )
            ProModule.SYLLABUS -> SyllabusTrackerScreen(
                completedIds = local.completedSyllabusIds,
                onToggleTopic = controller::toggleSyllabusTopic,
                onBack = { onOpenModule(null) }
            )
            ProModule.POMODORO -> PomodoroTimerScreen(
                totalFocusMinutes = local.totalFocusMinutes,
                onSessionCompleted = controller::logFocusSession,
                onBack = { onOpenModule(null) }
            )
            ProModule.MISTAKE_VAULT -> MistakeVaultScreen(
                questions = questions,
                onClearMistake = { onToggleMistake(it, false) },
                onToggleBookmark = onToggleBookmark,
                onRewardXp = onRewardXp,
                onToast = onToast,
                onBack = { onOpenModule(null) }
            )
            ProModule.ID_CARD -> StudentIdAndStreakScreen(
                studentName = studentName,
                rollId = controller.studentRollId,
                examLabel = examLabel,
                district = district,
                xpPoints = xpPoints,
                streakDays = streakDays,
                referralCode = controller.referralCode,
                activeDates = local.activeDates,
                onBack = { onOpenModule(null) }
            )
            ProModule.CERTIFICATES -> CertificatesScreen(
                studentName = studentName,
                rollId = controller.studentRollId,
                xpPoints = xpPoints,
                streakDays = streakDays,
                syllabusCompleted = local.completedSyllabusIds.size,
                focusMinutes = local.totalFocusMinutes,
                onBack = { onOpenModule(null) }
            )
            ProModule.REFERRALS -> ReferralsScreen(
                myCode = controller.referralCode,
                claimedCode = referralClaim?.referrerCode ?: local.claimedReferralCode,
                busy = busy,
                onClaimCode = controller::claimReferral,
                onToast = onToast,
                onBack = { onOpenModule(null) }
            )
            ProModule.TIMETABLE -> LiveTimetableScreen(
                slots = timetable,
                savedReminderIds = local.reminderSlotIds,
                onToggleReminder = controller::toggleTimetableReminder,
                onBack = { onOpenModule(null) }
            )
            ProModule.FEES_RECEIPTS -> FeesReceiptsScreen(
                studentName = studentName,
                batches = batches,
                coupons = coupons,
                receipts = receipts,
                busy = busy,
                onSubmitReceipt = controller::submitFeeReceipt,
                onToast = onToast,
                onBack = { onOpenModule(null) }
            )
            ProModule.OFFLINE_LIBRARY -> OfflineLibraryScreen(
                onToast = onToast,
                onBack = { onOpenModule(null) }
            )
            ProModule.SUPPORT_DESK -> SupportDeskScreen(
                studentName = studentName,
                tickets = tickets,
                busy = busy,
                onSubmitTicket = controller::submitSupportTicket,
                onBack = { onOpenModule(null) }
            )
            ProModule.SCHOLARSHIP -> ScholarshipExamHubScreen(
                exams = schExams,
                registrations = schRegs,
                attempts = schAttempts,
                currentUid = controller.currentUid,
                defaultName = studentName,
                defaultDistrict = district,
                busy = trustBusy,
                onSubmitRegistration = { exId, fn, fat, dist, cat, med, mob, pho ->
                    trustController?.submitRegistration(exId, fn, fat, dist, cat, med, mob, pho)
                },
                onSubmitAttempt = { att, done ->
                    trustController?.submitScholarshipAttempt(att, done)
                },
                onOpenPdf = onOpenPdf,
                onOpenFeesScreen = { onOpenModule(ProModule.FEES_RECEIPTS) },
                onToast = onToast,
                onBack = { onOpenModule(null) }
            )
            ProModule.PYQ_BANK -> PyqPaperBankScreen(
                papers = pyqPapers,
                onOpenPdf = onOpenPdf,
                onBack = { onOpenModule(null) }
            )
            ProModule.DAILY_QUIZ -> DailyQuizChallengeScreen(
                questions = questions,
                streakDays = dailyStreak,
                doneToday = dailyDone,
                onComplete = { s, t -> trustController?.markDailyQuizCompleted(s, t) },
                onBack = { onOpenModule(null) }
            )
            ProModule.PARENT_REPORT -> {
                val monthPrefix = java.text.SimpleDateFormat("yyyy-MM-", java.util.Locale.US).format(java.util.Date())
                val activeMonthDays = local.activeDates.count { it.startsWith(monthPrefix) }
                val latestSch = schAttempts.firstOrNull { it.studentUid == controller.currentUid }
                    ?.let { "${it.score}/${it.totalMarks}" } ?: "Not attempted"
                ParentProgressReportScreen(
                    studentName = studentName,
                    rollId = controller.studentRollId,
                    examLabel = examLabel,
                    streakDays = streakDays,
                    activeDaysMonth = activeMonthDays,
                    syllabusPct = syllabusPct,
                    focusMinutes = local.totalFocusMinutes,
                    xpPoints = xpPoints,
                    latestScholarshipScore = latestSch,
                    onBack = { onOpenModule(null) }
                )
            }
            ProModule.TOPPERS_COPY -> ToppersShowcaseScreen(
                copies = toppersCopies,
                onOpenPdf = onOpenPdf,
                onBack = { onOpenModule(null) }
            )
            ProModule.RESULT_WALL -> ResultWallScreen(
                studentName = studentName,
                defaultDistrict = district,
                entries = testimonials,
                onSubmitStory = { n, r, d, q -> trustController?.submitTestimonial(n, r, d, q) },
                onBack = { onOpenModule(null) }
            )
            ProModule.COMMUNITY_HUB -> CommunityHubScreen(
                config = communityCfg,
                onBack = { onOpenModule(null) }
            )
            ProModule.PRIVACY_TERMS -> PrivacyAndTermsScreen(
                supportEmail = communityCfg.supportEmail,
                websiteUrl = communityCfg.websiteUrl,
                onBack = { onOpenModule(null) }
            )
        }
        return
    }

    val dailyPrep = listOf(
        HubTile(ProModule.STUDY_PLANNER, "Study Planner", "$daysLeft days left • Daily goals", Icons.Default.CalendarMonth, SaffronGold, "${local.tasks.count { !it.completed }} open"),
        HubTile(ProModule.SYLLABUS, "RAS Syllabus", "Pre + Mains GS I–IV", Icons.Default.Checklist, EmeraldNeon, "$syllabusPct%"),
        HubTile(ProModule.POMODORO, "Focus Timer", "Pomodoro & XP auto-log", Icons.Default.Timer, ElectricCyan, "${local.totalFocusMinutes}m"),
        HubTile(ProModule.MISTAKE_VAULT, "Mistake Vault", "10-Q daily revision sprint", Icons.Default.ErrorOutline, RoseAlert, "$mistakeCount Qs")
    )

    val community = listOf(
        HubTile(ProModule.LEADERBOARD, "Live Rankings", "Top 3 podium & district rank", Icons.Default.EmojiEvents, SaffronGold, "${leaderboard.size} live"),
        HubTile(ProModule.CERTIFICATES, "Certificates", "Badges & shareable PNGs", Icons.Default.WorkspacePremium, CyberViolet),
        HubTile(ProModule.ID_CARD, "Digital ID & Streak", "${controller.studentRollId} • Heatmap", Icons.Default.Badge, TealGlow, "${streakDays}d"),
        HubTile(ProModule.REFERRALS, "Refer & Earn", "Code: ${controller.referralCode}", Icons.Default.CardGiftcard, MagentaPulse, "+100 XP")
    )

    val desk = listOf(
        HubTile(ProModule.TIMETABLE, "Live Timetable", "Weekly schedule & reminders", Icons.Default.Schedule, RoyalBlue, "${timetable.size}"),
        HubTile(ProModule.FEES_RECEIPTS, "Fees & Receipts", "Coupons, UPI ref & PNG receipt", Icons.Default.ReceiptLong, EmeraldNeon, "${receipts.size}"),
        HubTile(ProModule.OFFLINE_LIBRARY, "Offline Library", "Cached PDFs & saved ink notes", Icons.Default.FolderZip, ElectricCyan),
        HubTile(ProModule.SUPPORT_DESK, "Support Desk", "Raise ticket & track replies", Icons.Default.SupportAgent, SaffronGold, "${tickets.count { it.status != "RESOLVED" }}")
    )

    val scholarshipAndTrust = listOf(
        HubTile(ProModule.SCHOLARSHIP, "Scholarship Exam", "Form → Admit Card → Rank", Icons.Default.School, SaffronGold, "${schExams.size} live"),
        HubTile(ProModule.PYQ_BANK, "PYQ Paper Bank", "Year-wise papers + timer", Icons.Default.MenuBook, ElectricCyan, "${pyqPapers.size}"),
        HubTile(ProModule.DAILY_QUIZ, "Daily 5-Q Quiz", "Streak & Weekly Badge", Icons.Default.Quiz, EmeraldNeon, "${dailyStreak}d"),
        HubTile(ProModule.PARENT_REPORT, "Parent Report", "Share progress PNG", Icons.Default.Share, CyberViolet),
        HubTile(ProModule.TOPPERS_COPY, "Toppers Copies", "RAS Mains answer sheets", Icons.Default.WorkspacePremium, MagentaPulse, "${toppersCopies.size}"),
        HubTile(ProModule.RESULT_WALL, "Result Wall", "Selections & reviews", Icons.Default.VerifiedUser, EmeraldNeon, "${testimonials.size}"),
        HubTile(ProModule.COMMUNITY_HUB, "Community Hub", "WhatsApp, Telegram & YT", Icons.Default.Forum, TealGlow),
        HubTile(ProModule.PRIVACY_TERMS, "Privacy & Terms", "Policy & data safety", Icons.Default.PrivacyTip, RoyalBlue)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar(
            title = "Pro Coaching Suite",
            subtitle = "20 live tools for RAS aspirants & parents",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1D264A), Color(0xFF11182F), Color(0xFF281A38))
                            )
                        )
                        .border(1.dp, SaffronGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = local.targetExamLabel,
                                color = SaffronGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$daysLeft Days Left • $xpPoints XP",
                                color = ObsidianTextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Roll ${controller.studentRollId}  •  Syllabus $syllabusPct%  •  ${streakDays}d streak",
                                color = ObsidianTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SaffronGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = "Coaching progress trophy",
                                tint = SaffronGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            item { HubSection("Scholarship, Trust & Community", scholarshipAndTrust, onOpenModule) }
            item { HubSection("Scholarship, Trust & Community", scholarshipAndTrust, onOpenModule) }
            item { HubSection("Daily Preparation", dailyPrep, onOpenModule) }
            item { HubSection("Community & Identity", community, onOpenModule) }
            item { HubSection("Coaching Desk", desk, onOpenModule) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HubSection(
    title: String,
    items: List<HubTile>,
    onOpen: (ProModule) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = ObsidianTextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tile ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                            .clickable { onOpen(tile.module) }
                            .testTag("pro_tile_${tile.module.name.lowercase()}")
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tile.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = tile.title,
                                        tint = tile.accent,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                if (tile.badge.isNotBlank()) {
                                    Text(
                                        text = tile.badge,
                                        color = tile.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tile.accent.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = tile.title,
                                color = ObsidianTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tile.subtitle,
                                color = ObsidianTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProTopBar(
    title: String,
    subtitle: String = "",
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("pro_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = ObsidianTextPrimary
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ObsidianTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = ObsidianTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}
