package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.ReferralClaimInfo
import com.example.ui.theme.*
import com.example.util.ScholarshipBitmapRenderer

/**
 * Colorful Refer & Earn Growth Hub accessible from Sidebar and Profile.
 * - One-tap WhatsApp Invite Poster PNG (with ?ref=CODE download link)
 * - Copyable Invite Code & Website Link
 * - Milestone roadmap (3 / 5 / 10 friends)
 * - Auto-prefilled Friend Code Claim Box (+100 Bonus XP)
 */
@Composable
fun ReferAndEarnScreen(
    studentName: String,
    myReferralCode: String,
    websiteUrl: String,
    myClaim: ReferralClaimInfo?,
    prefilledFriendCode: String = "",
    busy: Boolean,
    onClaimCode: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val cleanSite = websiteUrl.trim().trimEnd('/').ifBlank { "https://smartstudyraj.netlify.app" }
    val inviteLink = "$cleanSite/?ref=$myReferralCode"
    var friendCodeInput by remember(prefilledFriendCode) { mutableStateOf(prefilledFriendCode) }

    fun copyText(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        onToast("$label copied!")
    }

    fun sharePlainInvite() {
        val msg = "🔥 Free Rajasthan Exam App — Super RAS Rajasthan!\n" +
            "✅ Free Scholarship Exam, Live Courses, Test Series & PDF Notes\n" +
            "🎁 Mera Invite Code '$myReferralCode' use karein aur payein +100 Bonus XP!\n\n" +
            "👇 Free APK Download:\n$inviteLink"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Invite Link")) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFFDB2777), Color(0xFF7C3AED), Color(0xFFEA580C))))
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("refer_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Refer & Earn (+100 XP)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Doston ko invite karein aur saath padhein", color = Color.White.copy(alpha = 0.9f), fontSize = 11.5.sp)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Invite Code Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(SaffronGold, Color(0xFFEA580C)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Text("Aapka Personal Invite Code", color = ObsidianTextSecondary, fontSize = 12.5.sp)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.5.dp, SaffronGold)
                        ) {
                            Text(
                                myReferralCode,
                                color = SaffronGold,
                                fontWeight = FontWeight.Black,
                                fontSize = 28.sp,
                                letterSpacing = 2.sp,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                            )
                        }
                        Text(
                            inviteLink,
                            color = ElectricCyan,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { copyText("Invite Code", myReferralCode) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("refer_copy_code_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Code", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { copyText("Invite Link", inviteLink) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("refer_copy_link_btn")
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Link", fontSize = 12.sp)
                            }
                        }

                        Button(
                            onClick = {
                                ScholarshipBitmapRenderer.shareInvitePosterPng(
                                    context = context,
                                    studentName = studentName,
                                    referralCode = myReferralCode,
                                    websiteUrl = cleanSite
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("refer_share_poster_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Poster", modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Share WhatsApp Invite Poster (PNG)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }

                        TextButton(onClick = ::sharePlainInvite, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Chat, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Text Message (Telegram / Groups)", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Milestones Guide
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Top Promoter Milestones", color = ElectricCyan, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    MilestoneRow("3 Friends Invite", "Rising Promoter Badge • Group Study Ready", SaffronGold)
                    MilestoneRow("5 Friends Invite", "Campus Champion • Priority Scholarship Notice", ElectricCyan)
                    MilestoneRow("10 Friends Invite", "Top Promoter • Special Shoutout by Admin", EmeraldNeon)
                    Text(
                        "Note: Har naye student ko aapka code daalne par +100 Bonus XP turant milta hai.",
                        color = ObsidianTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            // Claim Friend's Code Box
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Dost Ka Invite Code Hai?", color = WarmGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    if (myClaim != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldNeon.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldNeon)
                        ) {
                            Text(
                                "✅ Aapne code '${myClaim.referrerCode}' successfully claim kar liya hai (+${myClaim.bonusXp} XP)!",
                                color = EmeraldNeon,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() } },
                            label = { Text("Enter Friend's Code (e.g. RAS123456)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("refer_claim_input")
                        )
                        Button(
                            onClick = { onClaimCode(friendCodeInput.trim()) },
                            enabled = !busy && friendCodeInput.trim().length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("refer_claim_submit_btn")
                        ) {
                            Text(if (busy) "Claiming..." else "Claim +100 Bonus XP", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneRow(title: String, desc: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(desc, color = ObsidianTextSecondary, fontSize = 11.5.sp)
        }
    }
}
