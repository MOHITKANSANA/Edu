package com.example.ui.screens.pro

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CommunityConfig
import com.example.data.cloud.PyqPaper
import com.example.data.cloud.TestimonialEntry
import com.example.data.cloud.TopperCopy
import com.example.data.local.QuestionEntity
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.util.ScholarshipBitmapRenderer
import kotlinx.coroutines.delay

@Composable
fun PyqPaperBankScreen(
    papers: List<PyqPaper>,
    onOpenPdf: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var stageFilter by remember { mutableStateOf("All") }
    var activeTimerSec by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning, activeTimerSec) {
        if (timerRunning && activeTimerSec > 0) {
            delay(1000L)
            activeTimerSec -= 1
        } else if (activeTimerSec == 0) timerRunning = false
    }

    val stages = listOf("All", "Prelims", "Mains GS-I", "Mains GS-II", "Mains GS-III", "Mains GS-IV")
    val filtered = remember(papers, stageFilter) {
        if (stageFilter == "All") papers else papers.filter { it.stage.equals(stageFilter, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("RPSC PYQ Paper Bank", "Previous year papers with exam timer", onBack)

        if (activeTimerSec > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(ElectricCyan.copy(alpha = 0.16f)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Exam Timer: %02d:%02d:%02d".format(activeTimerSec / 3600, (activeTimerSec % 3600) / 60, activeTimerSec % 60), color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                OutlinedButton(onClick = { timerRunning = !timerRunning }, modifier = Modifier.height(48.dp)) {
                    Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                    Text(if (timerRunning) "Pause" else "Resume")
                }
            }
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stages) { st ->
                val active = stageFilter == st
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (active) SaffronGold else ObsidianCard).clickable { stageFilter = st }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text(st, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) {
                item { Text("No PYQ papers published for this stage yet. Admin can add PDFs in Admin Panel → Web & Trust → PYQs.", color = ObsidianTextSecondary) }
            } else {
                items(filtered, key = { it.id }) { p ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${p.examName} ${p.year}", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${p.stage} • ${p.durationMinutes} min", color = SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(p.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    activeTimerSec = p.durationMinutes * 60
                                    timerRunning = true
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Start Timer") }
                            Button(
                                onClick = { onOpenPdf(p.title, p.pdfUrl) },
                                enabled = p.pdfUrl.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Open Paper", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyQuizChallengeScreen(
    questions: List<QuestionEntity>,
    streakDays: Int,
    doneToday: Boolean,
    onComplete: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val dailyFive = remember(questions) { questions.take(5) }
    var idx by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(-1) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Daily Quiz Challenge", "Streak: ${streakDays}d • Weekly Champion Badge", onBack)

        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFF281B40), Color(0xFF16203E)))).border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(if (streakDays >= 5) "Weekly Quiz Champion Eligible!" else "Complete 5 Qs Daily", color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                    Text(if (doneToday) "Today's streak XP claimed • Practice again anytime" else "Earn +25 bonus XP & +10 XP per correct answer", color = ObsidianTextSecondary, fontSize = 12.sp)
                }
            }

            if (dailyFive.isEmpty()) {
                Text("Add questions in Admin Panel → CA & MCQs to activate the daily 5-Q challenge.", color = ObsidianTextSecondary)
            } else if (finished) {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Challenge Complete!", color = EmeraldNeon, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Score: $score / ${dailyFive.size}", color = ObsidianTextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { idx = 0; picked = -1; score = 0; finished = false },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Retry Practice", fontWeight = FontWeight.Bold) }
                }
            } else {
                val q = dailyFive[idx]
                val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                Text("Question ${idx + 1} / ${dailyFive.size} • Score $score", color = ElectricCyan, fontWeight = FontWeight.Bold)
                Text(q.questionText, color = ObsidianTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                opts.forEachIndexed { oIdx, txt ->
                    val bg = when {
                        picked == -1 -> ObsidianCard
                        oIdx == q.correctIndex -> EmeraldNeon.copy(alpha = 0.25f)
                        oIdx == picked -> RoseAlert.copy(alpha = 0.25f)
                        else -> ObsidianCard
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)).clickable(enabled = picked == -1) {
                            picked = oIdx
                            if (oIdx == q.correctIndex) score += 1
                        }.padding(14.dp)
                    ) { Text("${('A' + oIdx)}. $txt", color = ObsidianTextPrimary) }
                }
                if (picked != -1) {
                    Button(
                        onClick = {
                            if (idx == dailyFive.lastIndex) {
                                onComplete(score, dailyFive.size)
                                finished = true
                            } else {
                                idx += 1
                                picked = -1
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(if (idx == dailyFive.lastIndex) "Finish Challenge" else "Next Question", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun ParentProgressReportScreen(
    studentName: String,
    rollId: String,
    examLabel: String,
    streakDays: Long,
    activeDaysMonth: Int,
    syllabusPct: Int,
    focusMinutes: Int,
    xpPoints: Long,
    latestScholarshipScore: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Parent Progress Report", "Share WhatsApp-ready PNG summary", onBack)

        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(ObsidianCard).border(1.5.dp, SaffronGold.copy(alpha = 0.6f), RoundedCornerShape(22.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("SUPER RAS RAJASTHAN", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Text(studentName.ifBlank { "RAS Aspirant" }, color = ObsidianTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Roll $rollId • $examLabel", color = ElectricCyan, fontSize = 12.sp)
                ReportMetric("Study Streak", "$streakDays days")
                ReportMetric("Active Days (Month)", "$activeDaysMonth days")
                ReportMetric("Syllabus Done", "$syllabusPct%")
                ReportMetric("Focus Timer Logged", "$focusMinutes min")
                ReportMetric("Total XP", "$xpPoints XP")
                ReportMetric("Latest Scholarship", latestScholarshipScore)
            }
            Button(
                onClick = {
                    ScholarshipBitmapRenderer.shareParentProgressReportPng(
                        context, studentName, rollId, examLabel, streakDays, activeDaysMonth, syllabusPct, focusMinutes, xpPoints, latestScholarshipScore
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("parent_report_share_png")
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share Parent Report PNG on WhatsApp", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun ReportMetric(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ObsidianTextSecondary, fontSize = 13.sp)
        Text(value, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun ToppersShowcaseScreen(
    copies: List<TopperCopy>,
    onOpenPdf: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var paperFilter by remember { mutableStateOf("All") }
    val papers = listOf("All", "GS-I", "GS-II", "GS-III", "GS-IV")
    val filtered = remember(copies, paperFilter) {
        if (paperFilter == "All") copies else copies.filter { it.paper.equals(paperFilter, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Toppers Copy Showcase", "Evaluated RAS Mains answer sheets", onBack)

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(papers) { p ->
                val active = paperFilter == p
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (active) CyberViolet else ObsidianCard).clickable { paperFilter = p }.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text(p, color = if (active) Color.White else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) {
                item { Text("No topper copies published yet. Admin can upload copy links from Admin Panel → Web & Trust → Toppers.", color = ObsidianTextSecondary) }
            } else {
                items(filtered, key = { it.id }) { c ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, CyberViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${c.rankLabel} • ${c.examYear}", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text("${c.paper} ${c.scoreLabel}", color = EmeraldNeon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Text(c.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("By ${c.topperName}", color = ElectricCyan, fontSize = 12.sp)
                        if (c.tipsSummary.isNotBlank()) Text(c.tipsSummary, color = ObsidianTextSecondary, fontSize = 12.sp)
                        if (c.pdfUrl.isNotBlank()) {
                            Button(
                                onClick = { onOpenPdf(c.title, c.pdfUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.MenuBook, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Open Copy in Annotating PDF Viewer", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultWallScreen(
    studentName: String,
    defaultDistrict: String,
    entries: List<TestimonialEntry>,
    onSubmitStory: (String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(studentName) }
    var rankExam by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(defaultDistrict) }
    var quote by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Result Wall & Stories", "Verified student feedback & selections", onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Share Your Experience (Appears after Admin approval)", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rankExam, onValueChange = { rankExam = it }, label = { Text("Exam / Rank") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Your message / review") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (name.isNotBlank() && quote.isNotBlank()) {
                                onSubmitStory(name, rankExam.ifBlank { "RAS Aspirant" }, district, quote)
                                rankExam = ""; quote = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Submit for Approval", fontWeight = FontWeight.Bold) }
                }
            }

            items(entries, key = { it.id }) { t ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, if (t.status == "APPROVED") EmeraldNeon.copy(alpha = 0.45f) else SaffronGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.studentName, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                        Text(if (t.status == "APPROVED") "VERIFIED" else t.status, color = if (t.status == "APPROVED") EmeraldNeon else SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("${t.rankOrExam} • ${t.district.ifBlank { "Rajasthan" }}", color = ElectricCyan, fontSize = 12.sp)
                    Text("“${t.quote}”", color = ObsidianTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun CommunityHubScreen(
    config: CommunityConfig,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val links = listOf(
        Triple("WhatsApp Channel", config.whatsappUrl, EmeraldNeon),
        Triple("Telegram Channel", config.telegramUrl, ElectricCyan),
        Triple("YouTube Classes", config.youtubeUrl, RoseAlert),
        Triple("Instagram Official", config.instagramUrl, CyberViolet),
        Triple("Official Website", config.websiteUrl, SaffronGold)
    ).filter { it.second.isNotBlank() }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Official Community Hub", "Verified channels & helpline", onBack)

        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (links.isEmpty()) {
                Text("Official channel links will appear here once configured in Admin Panel → Web & Trust → Channels.", color = ObsidianTextSecondary)
            } else {
                links.forEach { (title, url, color) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(16.dp)).clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = title, tint = color, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(url, color = ObsidianTextSecondary, fontSize = 11.sp, maxLines = 1)
                        }
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open $title", tint = color)
                    }
                }
            }
            if (config.helplinePhone.isNotBlank()) {
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${config.helplinePhone}"))) } },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Call Coaching Helpline: ${config.helplinePhone}") }
            }
        }
    }
}

@Composable
fun PrivacyAndTermsScreen(
    supportEmail: String,
    websiteUrl: String,
    onBack: () -> Unit
) {
    val email = supportEmail.ifBlank { "mohitkansana82@gmail.com" }
    val site = websiteUrl.ifBlank { "https://smartstudyraj.netlify.app" }
    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Privacy Policy & Terms", "Google Play compliant disclosures", onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PolicyCard(
                    "1. Data We Collect & Why",
                    "• Google Sign-In profile (name, email, photo) to keep your study progress synced securely.\n• Quiz scores, syllabus progress, and XP for your personal dashboard and non-PII public leaderboard.\n• Scholarship Form details (including private mobile number, DOB, payment screenshot, and optional passport photo) stored strictly for Admin verification — NEVER exposed publicly."
                )
            }
            item {
                PolicyCard(
                    "2. Device Permissions & Safety",
                    "• Zero broad storage access and zero microphone permissions: photos are chosen only via Android's official Photo Picker.\n• Notifications are optional and used for live class reminders, scholarship approvals, and result alerts.\n• Handwritten PDF notes stay safely inside private app storage."
                )
            }
            item {
                PolicyCard(
                    "3. Terms of Service & Fee Policy",
                    "• All course materials, PDFs, mock tests, and scholarship ranks are for enrolled aspirants' personal study.\n• Free course rewards earned via Scholarship Exams apply strictly per Admin-published category cut-off rules. Paid UPI submissions are verified manually before approval."
                )
            }
            item {
                PolicyCard(
                    "4. Account & Data Deletion",
                    "You may request complete account or scholarship data deletion anytime by emailing $email or visiting $site. Verified requests are processed within 7 business days."
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldNeon)
                    Text("Super RAS Rajasthan • Verified Privacy Disclosure", color = EmeraldNeon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PolicyCard(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(body, color = ObsidianTextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
