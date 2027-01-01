package com.example.ui.screens.pro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CertificateRecord
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold
import com.example.util.ProShareBitmapRenderer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun StudentIdAndStreakScreen(
    studentName: String,
    rollId: String,
    examLabel: String,
    district: String,
    xpPoints: Long,
    streakDays: Long,
    referralCode: String,
    activeDates: Set<String>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val cal = remember { Calendar.getInstance() }
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time) }
    val daysInMonth = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val yearMonthPrefix = remember { SimpleDateFormat("yyyy-MM-", Locale.US).format(cal.time) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Digital ID & Streak", "Official card & monthly heatmap", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1A254B), Color(0xFF0E1428))))
                        .border(1.5.dp, SaffronGold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("SUPER RAS RAJASTHAN", color = SaffronGold, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("OFFICIAL STUDENT DIGITAL ID", color = ObsidianTextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.2f))
                            .border(2.dp, ElectricCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            studentName.firstOrNull()?.uppercaseChar()?.toString() ?: "R",
                            color = ElectricCyan,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(studentName.ifBlank { "RAS Aspirant" }, color = ObsidianTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("ROLL ID: $rollId", color = SaffronGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Exam", color = ObsidianTextSecondary, fontSize = 11.sp)
                            Text(examLabel, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("District", color = ObsidianTextSecondary, fontSize = 11.sp)
                            Text(district.ifBlank { "Rajasthan" }, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Deterministic QR-style verification badge
                    Canvas(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).padding(8.dp)) {
                        val grid = 9
                        val cell = size.width / grid
                        val seed = abs("$rollId-$referralCode".hashCode())
                        for (r in 0 until grid) {
                            for (c in 0 until grid) {
                                val corner = (r < 2 && c < 2) || (r < 2 && c >= grid - 2) || (r >= grid - 2 && c < 2)
                                if (corner || ((seed + r * 19 + c * 11) % 2 == 0)) {
                                    drawRect(
                                        color = Color(0xFF0B0E17),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell - 1f, cell - 1f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            ProShareBitmapRenderer.shareStudentIdCardPng(
                                context, studentName, rollId, examLabel, district, xpPoints, streakDays, referralCode
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("id_card_share_png")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share ID card")
                        Spacer(Modifier.width(8.dp))
                        Text("Share Digital ID PNG", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Streak Heatmap • $monthTitle", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                        Text("${streakDays}d streak", color = EmeraldNeon, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    val cols = 7
                    val rows = (daysInMonth + cols - 1) / cols
                    Canvas(modifier = Modifier.fillMaxWidth().height((rows * 34).dp)) {
                        val gap = 8f
                        val cellW = (size.width - gap * (cols - 1)) / cols
                        val cellH = (size.height - gap * (rows - 1)) / rows
                        for (day in 1..daysInMonth) {
                            val idx = day - 1
                            val r = idx / cols
                            val c = idx % cols
                            val key = yearMonthPrefix + day.toString().padStart(2, '0')
                            val active = key in activeDates
                            drawRoundRect(
                                color = if (active) EmeraldNeon else Color(0xFF28344E),
                                topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("${activeDates.count { it.startsWith(yearMonthPrefix) }} active study days logged this month", color = ObsidianTextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CertificatesScreen(
    studentName: String,
    rollId: String,
    xpPoints: Long,
    streakDays: Long,
    syllabusCompleted: Int,
    focusMinutes: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val records = remember(xpPoints, streakDays, syllabusCompleted, focusMinutes) {
        listOf(
            CertificateRecord(
                "starter_xp",
                "Rising RAS Scholar",
                "For crossing 100 XP through consistent practice",
                "100 XP Achieved",
                xpPoints >= 100,
                (xpPoints / 100f).coerceIn(0f, 1f),
                0xFFF59E0B
            ),
            CertificateRecord(
                "streak_7",
                "7-Day Discipline Badge",
                "For maintaining a 7-day study streak",
                "7 Active Days",
                streakDays >= 7,
                (streakDays / 7f).coerceIn(0f, 1f),
                0xFF10B981
            ),
            CertificateRecord(
                "syllabus_10",
                "Syllabus Pioneer",
                "For completing 10 core RPSC RAS topics",
                "10 Topics Done",
                syllabusCompleted >= 10,
                (syllabusCompleted / 10f).coerceIn(0f, 1f),
                0xFF06B6D4
            ),
            CertificateRecord(
                "focus_120",
                "Deep Focus Master",
                "For logging 120 minutes in Focus Pomodoro",
                "120 Focus Mins",
                focusMinutes >= 120,
                (focusMinutes / 120f).coerceIn(0f, 1f),
                0xFF7C3AED
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Certificates & Badges", "${records.count { it.earned }}/${records.size} earned", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(records, key = { it.id }) { cert ->
                val accent = Color(cert.accentHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, if (cert.earned) accent.copy(alpha = 0.6f) else ObsidianBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.WorkspacePremium,
                            contentDescription = cert.title,
                            tint = if (cert.earned) accent else ObsidianTextSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cert.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(cert.subtitle, color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                        Text(
                            if (cert.earned) "EARNED" else "${(cert.progressFraction * 100).toInt()}%",
                            color = if (cert.earned) accent else ObsidianTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { cert.progressFraction },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                        color = accent,
                        trackColor = Color(0xFF0F172A)
                    )
                    if (cert.earned) {
                        Button(
                            onClick = { ProShareBitmapRenderer.shareCertificatePng(context, studentName, rollId, cert) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share certificate")
                            Spacer(Modifier.width(6.dp))
                            Text("Share Official Certificate PNG", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReferralsScreen(
    myCode: String,
    claimedCode: String,
    busy: Boolean,
    onClaimCode: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var inputCode by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Refer & Earn", "Invite friends & earn +100 XP", onBack)

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B1945), Color(0xFF141B35))))
                    .border(1.dp, MagentaPulse.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = "Referral gift", tint = MagentaPulse, modifier = Modifier.size(44.dp))
                Text("Your Personal Invite Code", color = ObsidianTextSecondary, fontSize = 13.sp)
                Text(myCode, color = SaffronGold, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Referral Code", myCode))
                            onToast("Code $myCode copied!")
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code")
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join me on Super RAS Rajasthan! Use my invite code $myCode for +100 bonus XP: https://smartstudyraj.netlify.app"
                                )
                            }
                            context.startActivity(Intent.createChooser(intent, "Invite Friends"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MagentaPulse, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share invite")
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Have a Friend's Code?", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                if (claimedCode.isNotBlank()) {
                    Text("Claimed: $claimedCode (+100 XP awarded)", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                } else {
                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it.uppercase().take(20) },
                        label = { Text("Enter Code (e.g. RAS-4821)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("referral_input")
                    )
                    Button(
                        onClick = { onClaimCode(inputCode) },
                        enabled = !busy && inputCode.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("referral_claim_button")
                    ) {
                        Text(if (busy) "Applying..." else "Claim +100 XP Bonus", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
