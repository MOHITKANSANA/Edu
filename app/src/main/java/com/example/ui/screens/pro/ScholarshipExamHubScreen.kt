package com.example.ui.screens.pro

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.ScholarshipAttempt
import com.example.data.cloud.ScholarshipExam
import com.example.data.cloud.ScholarshipRegistration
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
import com.example.util.WebPortalExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun ScholarshipExamHubScreen(
    exams: List<ScholarshipExam>,
    registrations: List<ScholarshipRegistration>,
    attempts: List<ScholarshipAttempt>,
    currentUid: String,
    defaultName: String,
    defaultDistrict: String,
    busy: Boolean,
    onSubmitRegistration: (String, String, String, String, String, String, String, String) -> Unit,
    onSubmitAttempt: (ScholarshipAttempt, (ScholarshipAttempt) -> Unit) -> Unit,
    onOpenPdf: (String, String) -> Unit,
    onOpenFeesScreen: () -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedExam by remember(exams) { mutableStateOf(exams.firstOrNull()) }
    var subTab by remember { mutableIntStateOf(0) } // 0 Overview/Form/Admit, 1 Merit List, 2 Answer Key
    var runningExam by remember { mutableStateOf<ScholarshipExam?>(null) }

    val activeExam = selectedExam ?: exams.firstOrNull()
    val myReg = remember(registrations, activeExam?.id, currentUid) {
        registrations.firstOrNull { it.examId == activeExam?.id && it.studentUid == currentUid }
    }
    val examAttempts = remember(attempts, activeExam?.id) {
        attempts.filter { it.examId == activeExam?.id }
            .sortedWith(compareByDescending<ScholarshipAttempt> { it.score }.thenByDescending { it.accuracyPct })
    }
    val myAttempt = remember(examAttempts, currentUid) {
        examAttempts.firstOrNull { it.studentUid == currentUid }
    }

    if (runningExam != null && myReg != null) {
        ScholarshipTimedRunner(
            exam = runningExam!!,
            reg = myReg,
            onFinish = { att ->
                onSubmitAttempt(att) {
                    runningExam = null
                    subTab = 1
                }
            },
            onCancel = { runningExam = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Scholarship Exam", "Form → Admit Card → Exam → Merit", onBack)

        if (exams.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(48.dp))
                    Text("No Scholarship Exam live right now", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text("Admin can publish the next Scholarship Exam from Admin Panel → Scholarship tab.", color = ObsidianTextSecondary, fontSize = 13.sp)
                }
            }
            return
        }

        if (exams.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(exams, key = { it.id }) { ex ->
                    val active = activeExam?.id == ex.id
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SaffronGold else ObsidianCard)
                            .clickable { selectedExam = ex }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ex.title.take(24), color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Admit & Exam", "Merit List (${examAttempts.size})", "Solutions").forEachIndexed { idx, label ->
                val active = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) ElectricCyan else ObsidianCard)
                        .clickable { subTab = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        val exam = activeExam!!
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF1A254B), Color(0xFF28193A))))
                                .border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(exam.title, color = SaffronGold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Date: ${exam.examDateLabel.ifBlank { "To be announced" }} • ${exam.durationMinutes} min • ${exam.totalMarks} marks", color = ObsidianTextPrimary, fontSize = 12.sp)
                            if (exam.slabsText.isNotBlank()) Text(exam.slabsText, color = EmeraldNeon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            if (exam.syllabus.isNotBlank()) Text("Syllabus: ${exam.syllabus}", color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                    }

                    if (myReg == null) {
                        item {
                            ScholarshipRegistrationForm(
                                defaultName = defaultName,
                                defaultDistrict = defaultDistrict,
                                busy = busy,
                                onSubmit = { full, father, dist, cat, med, phone, photo ->
                                    onSubmitRegistration(exam.id, full, father, dist, cat, med, phone, photo)
                                },
                                onToast = onToast
                            )
                        }
                    } else if (myReg.status == "PENDING") {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HourglassTop, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(40.dp))
                                Text("Application Pending Admin Approval", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("Name: ${myReg.fullName} • S/o ${myReg.fatherName}\nDistrict: ${myReg.district} • ${myReg.category} • ${myReg.medium}", color = ObsidianTextSecondary, fontSize = 13.sp)
                                Text("Once Admin verifies your form, your official Roll Number & QR Admit Card will unlock automatically here.", color = ObsidianTextPrimary, fontSize = 12.sp)
                            }
                        }
                    } else if (myReg.status == "REJECTED") {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(RoseAlert.copy(alpha = 0.14f)).border(1.dp, RoseAlert, RoundedCornerShape(18.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Application Rejected", color = RoseAlert, fontWeight = FontWeight.Bold)
                                Text(myReg.adminNote.ifBlank { "Please contact coaching support for details." }, color = ObsidianTextPrimary, fontSize = 13.sp)
                            }
                        }
                    } else {
                        // APPROVED — Show official Admit Card + Exam launch / Result
                        item {
                            AdmitCardView(
                                exam = exam,
                                reg = myReg,
                                onSharePng = { ScholarshipBitmapRenderer.shareAdmitCardPng(context, exam, myReg) }
                            )
                        }
                        item {
                            if (myAttempt != null) {
                                val rankPos = (examAttempts.indexOfFirst { it.studentUid == currentUid } + 1).coerceAtLeast(1)
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(EmeraldNeon.copy(alpha = 0.12f)).border(1.dp, EmeraldNeon, RoundedCornerShape(18.dp)).padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Exam Submitted • Rank #$rankPos", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    Text("Score: ${myAttempt.score}/${myAttempt.totalMarks} (${myAttempt.accuracyPct}%) • ${myAttempt.waiverLabel}", color = ObsidianTextPrimary, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { ScholarshipBitmapRenderer.shareRankCardPng(context, exam.title, myAttempt, rankPos) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("Rank Card PNG", fontWeight = FontWeight.Bold) }
                                        OutlinedButton(
                                            onClick = onOpenFeesScreen,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) { Text("Claim Waiver") }
                                    }
                                }
                            } else if (exam.examOpen && exam.questions().isNotEmpty()) {
                                Button(
                                    onClick = { runningExam = exam },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("scholarship_start_exam")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Exam (Roll ${myReg.rollNumber})", fontWeight = FontWeight.ExtraBold)
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(14.dp)) {
                                    Text(
                                        if (exam.questions().isEmpty()) "Admin is finalizing the question paper. Your Admit Card is ready!"
                                        else "Exam is locked until Admin opens the scheduled exam window.",
                                        color = ObsidianTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (examAttempts.isEmpty()) {
                        item {
                            Text("Merit list will appear here once candidates submit their exams.", color = ObsidianTextSecondary)
                        }
                    } else {
                        itemsIndexed(examAttempts, key = { _, a -> a.id }) { idx, a ->
                            val isMe = a.studentUid == currentUid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isMe) SaffronGold.copy(alpha = 0.14f) else ObsidianCard)
                                    .border(1.dp, if (isMe) SaffronGold else ObsidianBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${idx + 1}", color = if (idx < 3) SaffronGold else ObsidianTextSecondary, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(36.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.displayName + if (isMe) " (You)" else "", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                    Text("${a.rollNumber} • ${a.district.ifBlank { "Rajasthan" }} • ${a.waiverLabel}", color = ObsidianTextSecondary, fontSize = 11.sp)
                                }
                                Text("${a.score}/${a.totalMarks}", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                else -> {
                    if (exam.answerKeyPdfUrl.isNotBlank()) {
                        item {
                            Button(
                                onClick = { onOpenPdf("${exam.title} Answer Key", exam.answerKeyPdfUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Open Official Answer Key PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (myAttempt == null && exam.answerKeyPdfUrl.isBlank()) {
                        item {
                            Text("Detailed solutions unlock after you submit the exam or when Admin publishes the Answer Key PDF.", color = ObsidianTextSecondary)
                        }
                    } else {
                        itemsIndexed(exam.questions()) { idx, q ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Q${idx + 1}. ${q.text}", color = ObsidianTextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Ans: ${('A' + q.correctIndex)}. ${q.options.getOrElse(q.correctIndex) { "" }}", color = EmeraldNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                if (q.explanation.isNotBlank()) Text(q.explanation, color = ObsidianTextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScholarshipRegistrationForm(
    defaultName: String,
    defaultDistrict: String,
    busy: Boolean,
    onSubmit: (String, String, String, String, String, String, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf(defaultName) }
    var fatherName by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(defaultDistrict) }
    var category by remember { mutableStateOf("GEN") }
    var medium by remember { mutableStateOf("Hindi") }
    var mobile by remember { mutableStateOf("") }
    var photoDataUrl by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = WebPortalExporter.compressUriToDataUrl(context, uri)
                if (compressed != null) {
                    photoDataUrl = compressed
                    onToast("Passport photo attached!")
                } else onToast("Could not read selected image")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Scholarship Registration Form", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("Mobile number stays strictly private (Admin verification call only).", color = ObsidianTextSecondary, fontSize = 11.sp)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val previewBmp = remember(photoDataUrl) { WebPortalExporter.decodeDataUrlBitmap(photoDataUrl) }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center
            ) {
                if (previewBmp != null) {
                    Image(bitmap = previewBmp.asImageBitmap(), contentDescription = "Applicant photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Pick photo", tint = SaffronGold)
                }
            }
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.height(48.dp)
            ) { Text(if (photoDataUrl.isBlank()) "Select Photo from Gallery" else "Change Photo") }
        }

        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("sch_name_input"))
        OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father's Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("sch_father_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) }, label = { Text("Mobile (Private) *") }, singleLine = true, modifier = Modifier.weight(1f).testTag("sch_mobile_input"))
        }

        Text("Category", color = ObsidianTextSecondary, fontSize = 11.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("GEN", "OBC", "MBC", "EWS", "SC", "ST")) { c ->
                val active = category == c
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).background(if (active) ElectricCyan else Color(0xFF0F172A)).clickable { category = c }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text(c, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Hindi", "English").forEach { m ->
                val active = medium == m
                Box(
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).background(if (active) SaffronGold else Color(0xFF0F172A)).clickable { medium = m },
                    contentAlignment = Alignment.Center
                ) { Text("$m Medium", color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }
        Button(
            onClick = {
                if (fullName.isBlank() || fatherName.isBlank() || mobile.length < 8) {
                    onToast("Fill name, father's name, and valid mobile number.")
                    return@Button
                }
                onSubmit(fullName, fatherName, district, category, medium, mobile, photoDataUrl)
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sch_submit_form")
        ) { Text(if (busy) "Submitting..." else "Submit Form for Admit Card", fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
private fun AdmitCardView(
    exam: ScholarshipExam,
    reg: ScholarshipRegistration,
    onSharePng: () -> Unit
) {
    val photoBmp = remember(reg.photoDataUrl) { WebPortalExporter.decodeDataUrlBitmap(reg.photoDataUrl) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1A254B), Color(0xFF0E152B))))
            .border(1.5.dp, EmeraldNeon.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("OFFICIAL ADMIT CARD", color = EmeraldNeon, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Roll No: ${reg.rollNumber}", color = SaffronGold, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = EmeraldNeon, modifier = Modifier.size(30.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(76.dp, 92.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0F172A)).border(1.dp, SaffronGold, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (photoBmp != null) {
                    Image(bitmap = photoBmp.asImageBitmap(), contentDescription = "Candidate photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else Text("PHOTO", color = ObsidianTextSecondary, fontSize = 11.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(reg.fullName, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("S/o ${reg.fatherName}", color = ObsidianTextSecondary, fontSize = 12.sp)
                Text("${reg.district.ifBlank { "Rajasthan" }} • ${reg.category} • ${reg.medium}", color = ElectricCyan, fontSize = 12.sp)
                if (reg.examSeatNote.isNotBlank()) Text("Seat/Batch: ${reg.examSeatNote}", color = SaffronGold, fontSize = 11.sp)
            }
            Canvas(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(5.dp)) {
                val grid = 9; val cell = size.width / grid
                val seed = abs("${reg.rollNumber}-${exam.id}".hashCode())
                for (r in 0 until grid) for (c in 0 until grid) {
                    val corner = (r < 2 && c < 2) || (r < 2 && c >= grid - 2) || (r >= grid - 2 && c < 2)
                    if (corner || ((seed + r * 19 + c * 13) % 2 == 0)) {
                        drawRect(Color(0xFF0B0E17), Offset(c * cell, r * cell), Size(cell - 1f, cell - 1f))
                    }
                }
            }
        }
        Button(
            onClick = onSharePng,
            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admit_share_png")
        ) {
            Icon(Icons.Default.Share, contentDescription = "Share Admit Card")
            Spacer(Modifier.width(6.dp))
            Text("Share Official Admit Card PNG", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScholarshipTimedRunner(
    exam: ScholarshipExam,
    reg: ScholarshipRegistration,
    onFinish: (ScholarshipAttempt) -> Unit,
    onCancel: () -> Unit
) {
    val questions = remember(exam.questionsJson) { exam.questions() }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var currentIdx by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(exam.durationMinutes.coerceIn(5, 300) * 60) }

    fun submitNow() {
        val correct = questions.indices.count { answers[it] == questions[it].correctIndex }
        val pct = if (questions.isEmpty()) 0 else (correct * 100) / questions.size
        val score = if (questions.isEmpty()) 0 else (correct * exam.totalMarks) / questions.size
        val (waiver, hint) = when {
            pct >= 85 -> "100% Scholarship Eligible" to "TOP100"
            pct >= 70 -> "50% Fee Waiver Eligible" to "SCHOLAR50"
            pct >= 50 -> "25% Fee Waiver Eligible" to "SCHOLAR25"
            else -> "Merit Participant" to ""
        }
        onFinish(
            ScholarshipAttempt(
                examId = exam.id,
                studentUid = reg.studentUid,
                rollNumber = reg.rollNumber,
                displayName = reg.fullName,
                district = reg.district,
                score = score,
                totalMarks = exam.totalMarks,
                accuracyPct = pct,
                waiverLabel = waiver,
                waiverCouponHint = hint
            )
        )
    }

    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        } else submitNow()
    }

    val q = questions.getOrNull(currentIdx) ?: return
    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Roll ${reg.rollNumber}", color = SaffronGold, fontWeight = FontWeight.Bold)
            Text("%02d:%02d".format(secondsLeft / 60, secondsLeft % 60), color = if (secondsLeft < 60) RoseAlert else ElectricCyan, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        Text("Q${currentIdx + 1} / ${questions.size}", color = ObsidianTextSecondary, fontSize = 12.sp)
        Text(q.text, color = ObsidianTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        q.options.forEachIndexed { idx, opt ->
            val picked = answers[currentIdx] == idx
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (picked) ElectricCyan.copy(alpha = 0.24f) else ObsidianCard)
                    .border(1.dp, if (picked) ElectricCyan else ObsidianBorder, RoundedCornerShape(14.dp))
                    .clickable { answers[currentIdx] = idx }
                    .padding(14.dp)
            ) {
                Text("${('A' + idx)}. $opt", color = ObsidianTextPrimary)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { if (currentIdx > 0) currentIdx -= 1 else onCancel() },
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text(if (currentIdx > 0) "Previous" else "Exit") }
            Button(
                onClick = { if (currentIdx < questions.lastIndex) currentIdx += 1 else submitNow() },
                colors = ButtonDefaults.buttonColors(containerColor = if (currentIdx == questions.lastIndex) EmeraldNeon else SaffronGold, contentColor = Color(0xFF0B0E17)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text(if (currentIdx == questions.lastIndex) "Submit Exam" else "Next", fontWeight = FontWeight.Bold) }
        }
    }
}
