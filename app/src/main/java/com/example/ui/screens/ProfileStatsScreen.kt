package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.PersonalNotification
import com.example.data.cloud.ScholarshipRegistration
import com.example.data.local.StudyStatEntity
import com.example.ui.components.DailyTargetRing
import com.example.ui.components.SmartImage
import com.example.ui.theme.*

@Composable
fun ProfileStatsScreen(
    studentName: String,
    userDistrict: String,
    userEmail: String,
    userMobile: String,
    userPhotoUrl: String?,
    stats: StudyStatEntity,
    myRegistrations: List<ScholarshipRegistration>,
    personalAlerts: List<PersonalNotification>,
    onEditProfile: () -> Unit,
    onOpenScholarship: () -> Unit,
    onOpenReferAndEarn: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFEA580C))))
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("मेरी प्रोफाइल व प्रगति (XP)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("स्टैट्स, स्ट्रीक व स्कॉलरशिप आवेदन नंबर", color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp)
                }
                IconButton(onClick = onEditProfile) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = Color.White)
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.2.dp, SaffronGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.size(68.dp).clip(CircleShape).border(2.dp, SaffronGold, CircleShape)) {
                            if (!userPhotoUrl.isNullOrBlank()) {
                                SmartImage(model = userPhotoUrl, contentDescription = "Avatar", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Image(painter = painterResource(R.drawable.img_student_avatar), contentDescription = "Avatar", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(studentName.ifBlank { "Student" }, color = ObsidianTextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            if (userDistrict.isNotBlank()) Text("📍 $userDistrict", color = ElectricCyan, fontSize = 12.sp)
                            if (userEmail.isNotBlank()) Text(userEmail, color = ObsidianTextSecondary, fontSize = 11.sp)
                            if (userMobile.isNotBlank()) Text("📞 $userMobile (Private)", color = WarmGold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Moved XP / Streak / Daily Goal Stats Card
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("XP Points", "${stats.xpPoints}", Icons.Filled.MonetizationOn, Color(0xFFD97706), Modifier.weight(1f))
                    StatBox("Streak", "${stats.streakDays} Days", Icons.Filled.LocalFireDepartment, Color(0xFFEA580C), Modifier.weight(1f))
                }
            }

            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DailyTargetRing(completedMinutes = stats.todayMinutes, goalMinutes = stats.dailyGoalMinutes, size = 60.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("दैनिक अध्ययन लक्ष्य", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${stats.todayMinutes} / ${stats.dailyGoalMinutes} मिनट आज पूरे हुए", color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = EmeraldNeon)
                    }
                }
            }

            item {
                Button(
                    onClick = onEditProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("प्रोफाइल एडिट करें (फोटो, जिला, मोबाइल)", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold)
                }
            }

            item {
                Surface(
                    onClick = onOpenReferAndEarn,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("profile_refer_earn_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFFDB2777), Color(0xFF7C3AED), Color(0xFFEA580C))))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = "Refer and Earn", tint = Color.White, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Refer & Earn (+100 Bonus XP)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                            Text("WhatsApp invite poster share karein aur dost jodein", color = Color.White.copy(alpha = 0.9f), fontSize = 11.5.sp)
                        }
                    }
                }
            }

            // Saved Scholarship Numbers
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("मेरे स्कॉलरशिप आवेदन", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    TextButton(onClick = onOpenScholarship) { Text("पोर्टल खोलें ›", color = ElectricCyan) }
                }
            }
            if (myRegistrations.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = ObsidianCard) {
                        Text("अभी कोई स्कॉलरशिप आवेदन नहीं मिला।", color = ObsidianTextSecondary, modifier = Modifier.fillMaxWidth().padding(14.dp), fontSize = 12.sp)
                    }
                }
            } else {
                items(myRegistrations, key = { it.id }) { reg ->
                    val ctx = LocalContext.current
                    fun copyVal(lbl: String, value: String) {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText(lbl, value))
                        Toast.makeText(ctx, "$lbl copied: $value", Toast.LENGTH_SHORT).show()
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = ObsidianCard, border = BorderStroke(1.dp, if (reg.status == "APPROVED") EmeraldNeon else ObsidianBorder)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("स्थिति: ${reg.status} • ${reg.fullName}", color = if (reg.status == "APPROVED") EmeraldNeon else SaffronGold, fontWeight = FontWeight.Bold)
                            if (reg.status == "APPROVED") {
                                listOf(
                                    Triple("Application No.", reg.applicationNumber, Color.White),
                                    Triple("Roll No.", reg.rollNumber, WarmGold),
                                    Triple("Seat No.", reg.seatNumber, ElectricCyan)
                                ).forEach { (lbl, valStr, tint) ->
                                    if (valStr.isNotBlank()) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("$lbl: $valStr", color = tint, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                            IconButton(
                                                onClick = { copyVal(lbl, valStr) },
                                                modifier = Modifier.testTag("profile_copy_${lbl.lowercase().replace(" ", "_")}_${reg.id}")
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $lbl", tint = tint, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (personalAlerts.isNotEmpty()) {
                item {
                    Text("व्यक्तिगत सूचनाएं", color = ElectricCyan, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                items(personalAlerts, key = { it.id }) { n ->
                    Surface(shape = RoundedCornerShape(14.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(n.title, color = WarmGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(n.message, color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
            Text(value, color = ObsidianTextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(label, color = ObsidianTextSecondary, fontSize = 11.5.sp)
        }
    }
}
