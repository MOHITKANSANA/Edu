package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.cloud.*
import com.example.data.local.BatchEntity
import com.example.ui.theme.*
import com.example.util.WebPortalExporter
import com.example.viewmodel.TrustAndScholarshipController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val adminFmtDate = SimpleDateFormat("dd MMM yy, hh:mm a (HH:mm)", Locale.US)

private fun fmtWindow(ms: Long): String = if (ms <= 0L) "Not Set (Open)" else adminFmtDate.format(Date(ms))

private fun pickDateTime(context: Context, initialMs: Long, onPicked: (Long) -> Unit) {
    val cal = Calendar.getInstance()
    if (initialMs > 0L) cal.timeInMillis = initialMs
    DatePickerDialog(
        context,
        { _, y, m, d ->
            TimePickerDialog(
                context,
                { _, hr, min ->
                    val chosen = Calendar.getInstance().apply {
                        set(y, m, d, hr, min, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onPicked(chosen.timeInMillis)
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                true // 24-hour clock avoids accidental AM/PM inversions
            ).show()
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@Composable
fun AdminScholarshipDeskTab(
    controller: TrustAndScholarshipController?,
    batches: List<BatchEntity> = emptyList()
) {
    if (controller == null) return
    val context = LocalContext.current
    val exams by controller.exams.collectAsState()
    val regs by controller.registrations.collectAsState()
    val attempts by controller.attempts.collectAsState()

    var subTab by remember { mutableIntStateOf(0) } // 0 Exams, 1 Approvals, 2 Cut-Off & Result
    var editingExamId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("20") }
    var totalMarks by remember { mutableStateOf("10") }
    var syllabus by remember { mutableStateOf("") }
    var keyPdf by remember { mutableStateOf("") }
    var regStart by remember { mutableLongStateOf(0L) }
    var regEnd by remember { mutableLongStateOf(0L) }
    var admitRelease by remember { mutableLongStateOf(0L) }
    var examStart by remember { mutableLongStateOf(0L) }
    var examEnd by remember { mutableLongStateOf(0L) }
    var resultRelease by remember { mutableLongStateOf(0L) }
    var feeMode by remember { mutableStateOf("FREE") }
    var feeAmount by remember { mutableStateOf("50") }
    var upiId by remember { mutableStateOf("") }
    var upiQrDataUrl by remember { mutableStateOf("") }
    var notifyAllOnSave by remember { mutableStateOf(true) }

    var qText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var targetExamIdForQ by remember { mutableStateOf("") }
    var previewScreenshot by remember { mutableStateOf<String?>(null) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            upiQrDataUrl = WebPortalExporter.encodePickedImageToDataUrl(context, uri, 360, 78)
        }
    }

    fun loadExamIntoForm(ex: ScholarshipExam) {
        editingExamId = ex.id
        title = ex.title
        dateLabel = ex.examDateLabel
        duration = ex.durationMinutes.toString()
        totalMarks = ex.totalMarks.toString()
        syllabus = ex.syllabus
        keyPdf = ex.answerKeyPdfUrl
        regStart = ex.regStartMillis
        regEnd = ex.regEndMillis
        admitRelease = ex.admitCardReleaseMillis
        examStart = ex.examStartMillis
        examEnd = ex.examEndMillis
        resultRelease = ex.resultReleaseMillis
        feeMode = ex.feeMode
        feeAmount = ex.feeAmount.toString()
        upiId = ex.upiId
        upiQrDataUrl = ex.upiQrDataUrl
    }

    fun clearForm() {
        editingExamId = ""
        title = ""
        dateLabel = ""
        duration = "20"
        totalMarks = "10"
        syllabus = ""
        keyPdf = ""
        regStart = 0L; regEnd = 0L; admitRelease = 0L; examStart = 0L; examEnd = 0L; resultRelease = 0L
        feeMode = "FREE"; feeAmount = "50"; upiId = ""; upiQrDataUrl = ""
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val labels = listOf(
                    "Exams (${exams.size})",
                    "Approvals (${regs.count { it.status == "PENDING" }})",
                    "Cut-Off (${attempts.size})"
                )
                labels.forEachIndexed { i, lbl ->
                    val active = subTab == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SaffronGold else ObsidianCard)
                            .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable { subTab = i }
                            .testTag("admin_sch_subtab_$i"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (editingExamId.isNotBlank()) "Edit Scholarship Exam" else "Create Scholarship Exam", color = SaffronGold, fontWeight = FontWeight.Bold)
                            if (editingExamId.isNotBlank()) {
                                TextButton(onClick = ::clearForm) { Text("Clear", color = RoseAlert) }
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Display Date (e.g. 15 Feb, 10 AM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Mins") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = totalMarks, onValueChange = { totalMarks = it.filter(Char::isDigit) }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = syllabus, onValueChange = { syllabus = it }, label = { Text("Syllabus summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = keyPdf, onValueChange = { keyPdf = it }, label = { Text("Answer Key PDF URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Schedule Time Windows (24-hr Picker • Auto Lock/Unlock)", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        TimeWindowRow("Reg Start", regStart, { pickDateTime(context, regStart) { regStart = it } }, { regStart = 0L })
                        TimeWindowRow("Reg End", regEnd, { pickDateTime(context, regEnd) { regEnd = it } }, { regEnd = 0L })
                        if (regStart > 0L && regEnd > 0L && regEnd <= regStart) {
                            Text(
                                "⚠️ Invalid Registration window! Reg End must be AFTER Reg Start.",
                                color = RoseAlert,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TimeWindowRow("Admit Card Release", admitRelease, { pickDateTime(context, admitRelease) { admitRelease = it } }, { admitRelease = 0L })
                        TimeWindowRow("Exam Start", examStart, { pickDateTime(context, examStart) { examStart = it } }, { examStart = 0L })
                        TimeWindowRow("Exam Hard-Stop End", examEnd, { pickDateTime(context, examEnd) { examEnd = it } }, { examEnd = 0L })
                        if (examStart > 0L && examEnd > 0L && examEnd <= examStart) {
                            Text(
                                "⚠️ Invalid Exam window! Exam End must be AFTER Exam Start.",
                                color = RoseAlert,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TimeWindowRow("Result Release", resultRelease, { pickDateTime(context, resultRelease) { resultRelease = it } }, { resultRelease = 0L })

                        HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Registration Fee & UPI QR", color = EmeraldNeon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("FREE", "PAID").forEach { mode ->
                                val active = feeMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) EmeraldNeon else Color(0xFF0F172A))
                                        .clickable { feeMode = mode },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (mode == "FREE") "FREE Exam" else "PAID (e.g. ₹50)", color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                        if (feeMode == "PAID") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = feeAmount, onValueChange = { feeAmount = it.filter(Char::isDigit) }, label = { Text("Fee ₹") }, singleLine = true, modifier = Modifier.weight(0.4f))
                                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID") }, singleLine = true, modifier = Modifier.weight(0.6f))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.QrCode2, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (upiQrDataUrl.isNotBlank()) "Change QR Photo" else "Upload UPI QR Photo", fontSize = 12.sp)
                                }
                                val qrBmp = remember(upiQrDataUrl) { WebPortalExporter.decodeDataUrlBitmap(upiQrDataUrl) }
                                if (qrBmp != null) {
                                    Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "UPI QR", contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                                }
                            }
                        }

                        CheckLine("Send Notification to ALL students on save", notifyAllOnSave) { notifyAllOnSave = it }

                        val hasScheduleError = (regStart > 0L && regEnd > 0L && regEnd <= regStart) ||
                            (examStart > 0L && examEnd > 0L && examEnd <= examStart)
                        Button(
                            onClick = {
                                if (hasScheduleError) {
                                    android.widget.Toast.makeText(context, "Fix invalid Start/End times first (End must be after Start).", android.widget.Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (title.isNotBlank()) {
                                    val existing = exams.firstOrNull { it.id == editingExamId }
                                    val updated = (existing ?: ScholarshipExam()).copy(
                                        id = editingExamId,
                                        title = title.trim(),
                                        examDateLabel = dateLabel.trim(),
                                        durationMinutes = duration.toIntOrNull() ?: 20,
                                        totalMarks = totalMarks.toIntOrNull() ?: 10,
                                        syllabus = syllabus.trim(),
                                        answerKeyPdfUrl = keyPdf.trim(),
                                        regStartMillis = regStart,
                                        regEndMillis = regEnd,
                                        admitCardReleaseMillis = admitRelease,
                                        examStartMillis = examStart,
                                        examEndMillis = examEnd,
                                        resultReleaseMillis = resultRelease,
                                        feeMode = feeMode,
                                        feeAmount = feeAmount.toIntOrNull() ?: 50,
                                        upiId = upiId.trim(),
                                        upiQrDataUrl = upiQrDataUrl,
                                        published = true
                                    )
                                    controller.saveScholarshipExam(updated, notifyAll = notifyAllOnSave)
                                    clearForm()
                                }
                            },
                            enabled = !hasScheduleError,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_sch_save_btn")
                        ) { Text(if (editingExamId.isNotBlank()) "Update Scholarship Exam" else "Save & Publish Exam", fontWeight = FontWeight.Bold) }
                    }
                }

                items(exams, key = { it.id }) { ex ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                Text("${ex.examDateLabel} • ${ex.questions().size} Qs • ${if (ex.feeMode == "PAID") "₹${ex.feeAmount}" else "FREE"}", color = ElectricCyan, fontSize = 11.sp)
                                if (ex.hasInvalidRegWindow() || ex.hasInvalidExamWindow()) {
                                    Text("⚠️ Schedule Error: Start time > End time! Tap Edit.", color = RoseAlert, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            IconButton(onClick = { loadExamIntoForm(ex) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit exam", tint = SaffronGold)
                            }
                            IconButton(onClick = { controller.deleteScholarshipExam(ex.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete exam", tint = RoseAlert)
                            }
                        }
                        // Instant Force-Open Switches (bypass schedule anytime)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ForceOpenChip("Reg", ex.regOpen, Modifier.weight(1f)) {
                                controller.saveScholarshipExam(ex.copy(regOpen = !ex.regOpen))
                            }
                            ForceOpenChip("Admit", ex.admitCardOpen, Modifier.weight(1f)) {
                                controller.saveScholarshipExam(ex.copy(admitCardOpen = !ex.admitCardOpen))
                            }
                            ForceOpenChip("Live Test", ex.examOpen, Modifier.weight(1f)) {
                                controller.saveScholarshipExam(ex.copy(examOpen = !ex.examOpen))
                            }
                            ForceOpenChip("Result", ex.resultPublished, Modifier.weight(1f)) {
                                controller.saveScholarshipExam(ex.copy(resultPublished = !ex.resultPublished))
                            }
                        }
                        OutlinedButton(onClick = { targetExamIdForQ = ex.id }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(if (targetExamIdForQ == ex.id) "Adding Questions Here ✓" else "Add MCQ Question (${ex.questions().size})")
                        }
                    }
                }

                if (targetExamIdForQ.isNotBlank()) {
                    val target = exams.firstOrNull { it.id == targetExamIdForQ }
                    if (target != null) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ObsidianCard)
                                    .border(1.dp, ElectricCyan, RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Add MCQ to: ${target.title}", color = ElectricCyan, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("A", "B", "C", "D").forEachIndexed { idx, l ->
                                        val act = correctIdx == idx
                                        Box(
                                            modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp)).background(if (act) EmeraldNeon else Color(0xFF0F172A)).clickable { correctIdx = idx },
                                            contentAlignment = Alignment.Center
                                        ) { Text("Ans $l", color = if (act) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                                            val updated = target.questions() + ScholarshipQuestion(qText, listOf(optA, optB, optC, optD), correctIdx)
                                            controller.saveScholarshipExam(target.copy(questionsJson = ScholarshipQuestion.listToJson(updated)))
                                            qText = ""; optA = ""; optB = ""; optC = ""; optD = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) { Text("Append MCQ", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (regs.isEmpty()) item { Text("No applicant forms yet.", color = ObsidianTextSecondary) }
                items(regs, key = { it.id }) { r ->
                    var appNo by remember(r.id, r.applicationNumber) { mutableStateOf(r.applicationNumber) }
                    var rollNo by remember(r.id, r.rollNumber) { mutableStateOf(r.rollNumber) }
                    var seatNo by remember(r.id, r.seatNumber) { mutableStateOf(r.seatNumber) }
                    var seatNote by remember(r.id, r.examSeatNote) { mutableStateOf(r.examSeatNote) }
                    var adminNote by remember(r.id, r.adminNote) { mutableStateOf(r.adminNote) }
                    val bmp = remember(r.photoDataUrl) { WebPortalExporter.decodeDataUrlBitmap(r.photoDataUrl) }
                    val payBmp = remember(r.paymentScreenshotDataUrl) { WebPortalExporter.decodeDataUrlBitmap(r.paymentScreenshotDataUrl) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(
                                1.dp,
                                when (r.status) {
                                    "APPROVED" -> EmeraldNeon.copy(alpha = 0.55f)
                                    "REJECTED" -> RoseAlert.copy(alpha = 0.55f)
                                    else -> SaffronGold.copy(alpha = 0.55f)
                                },
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(56.dp, 68.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)), contentAlignment = Alignment.Center) {
                                if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = r.fullName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Text("No Pic", color = ObsidianTextSecondary, fontSize = 10.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.fullName, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                Text("S/o ${r.fatherName} • DOB: ${r.dob.ifBlank { "-" }}", color = ObsidianTextSecondary, fontSize = 11.sp)
                                Text("${r.category} • ${r.medium} • ${r.district}", color = ObsidianTextSecondary, fontSize = 11.sp)
                                Text(
                                    "${r.status}${if (r.applicationNumber.isNotBlank()) " • ${r.applicationNumber}" else ""}",
                                    color = if (r.status == "APPROVED") EmeraldNeon else if (r.status == "REJECTED") RoseAlert else SaffronGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${r.mobileNumber}"))) } }) {
                                Icon(Icons.Default.Call, contentDescription = "Call applicant", tint = ElectricCyan)
                            }
                        }
                        Text("Private Mobile: ${r.mobileNumber}", color = ElectricCyan, fontSize = 12.sp)

                        if (payBmp != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().clickable { previewScreenshot = r.paymentScreenshotDataUrl }
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Image(bitmap = payBmp.asImageBitmap(), contentDescription = "Payment screenshot", contentScale = ContentScale.Crop, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Payment Screenshot Attached", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("Tap to inspect full screenshot before approval", color = ObsidianTextSecondary, fontSize = 11.sp)
                                    }
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom", tint = SaffronGold)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = appNo,
                                onValueChange = { appNo = it.filter(Char::isDigit) },
                                label = { Text("App No (digits)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rollNo,
                                onValueChange = { rollNo = it.filter(Char::isDigit) },
                                label = { Text("Roll (digits)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = seatNo,
                                onValueChange = { seatNo = it.filter(Char::isDigit) },
                                label = { Text("Seat (digits)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(value = seatNote, onValueChange = { seatNote = it }, label = { Text("Center / Shift Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = adminNote, onValueChange = { adminNote = it }, label = { Text("Rejection / Admin note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    controller.reviewRegistration(
                                        reg = r,
                                        status = "APPROVED",
                                        appNo = appNo,
                                        rollNo = rollNo,
                                        seatNo = seatNo,
                                        examSeatNote = seatNote,
                                        adminNote = adminNote
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Approve & Notify", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = {
                                    controller.reviewRegistration(
                                        reg = r,
                                        status = "REJECTED",
                                        appNo = appNo,
                                        rollNo = rollNo,
                                        seatNo = seatNo,
                                        examSeatNote = seatNote,
                                        adminNote = adminNote
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Reject", color = RoseAlert) }
                        }
                    }
                }
            }

            else -> {
                item {
                    val selectedEx = exams.firstOrNull { it.id == targetExamIdForQ } ?: exams.firstOrNull()
                    if (selectedEx == null) {
                        Text("Create a scholarship exam first.", color = ObsidianTextSecondary)
                    } else {
                        val examAttempts = attempts.filter { it.examId == selectedEx.id }
                        val existingCutoffs = remember(selectedEx.id, selectedEx.cutoffsJson) { selectedEx.cutoffMap() }
                        val cutoffInputs = remember(selectedEx.id) {
                            mutableStateMapOf<String, String>().apply {
                                SCHOLARSHIP_CATEGORIES.forEach { cat ->
                                    put(cat, existingCutoffs[cat]?.toString().orEmpty())
                                }
                            }
                        }
                        val selectedCourseIds = remember(selectedEx.id, selectedEx.rewardBatchIdsCsv) {
                            mutableStateListOf<String>().apply { addAll(selectedEx.rewardBatchIds()) }
                        }
                        var notifyPublish by remember { mutableStateOf(true) }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(exams, key = { it.id }) { ex ->
                                    val act = ex.id == selectedEx.id
                                    FilterChip(
                                        selected = act,
                                        onClick = { targetExamIdForQ = ex.id },
                                        label = { Text(ex.title, maxLines = 1) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ObsidianCard)
                                    .border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Category Cut-Off & Live Preview", color = SaffronGold, fontWeight = FontWeight.Bold)
                                Text("Total Attempts: ${examAttempts.size} • Tie-Rank enabled (equal marks = equal rank)", color = ObsidianTextSecondary, fontSize = 11.sp)
                                SCHOLARSHIP_CATEGORIES.forEach { cat ->
                                    val valStr = cutoffInputs[cat].orEmpty()
                                    val cutInt = valStr.toIntOrNull() ?: 0
                                    val qualifiedCount = examAttempts.count {
                                        it.category.equals(cat, ignoreCase = true) && it.score >= cutInt
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(cat, color = ElectricCyan, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(44.dp))
                                        OutlinedTextField(
                                            value = valStr,
                                            onValueChange = { cutoffInputs[cat] = it.filter(Char::isDigit) },
                                            label = { Text("Min Marks") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${cutInt}+ अंक → $qualifiedCount छात्र",
                                            color = EmeraldNeon,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(104.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
                                Text("Reward Free Courses (Select 1 or Multiple)", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (batches.isEmpty()) {
                                    Text("No courses found in Admin Courses tab yet.", color = ObsidianTextSecondary, fontSize = 11.sp)
                                } else {
                                    batches.forEach { b ->
                                        val bKey = b.cloudId.ifBlank { b.id.toString() }
                                        val checked = bKey in selectedCourseIds
                                        CheckLine("${b.title} (${b.targetExam})", checked) { on ->
                                            if (on) {
                                                if (bKey !in selectedCourseIds) selectedCourseIds.add(bKey)
                                            } else {
                                                selectedCourseIds.remove(bKey)
                                            }
                                        }
                                    }
                                }

                                CheckLine("Broadcast Result Notification to ALL students", notifyPublish) { notifyPublish = it }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val map = SCHOLARSHIP_CATEGORIES.associateWith { cutoffInputs[it]?.toIntOrNull() ?: 0 }
                                            controller.saveScholarshipExam(
                                                selectedEx.copy(
                                                    cutoffsJson = ScholarshipExam.cutoffsToJson(map),
                                                    rewardBatchIdsCsv = selectedCourseIds.joinToString(",")
                                                ),
                                                notifyAll = false
                                            )
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Save Draft", fontSize = 12.sp) }
                                    Button(
                                        onClick = {
                                            val map = SCHOLARSHIP_CATEGORIES.associateWith { cutoffInputs[it]?.toIntOrNull() ?: 0 }
                                            controller.saveScholarshipExam(
                                                selectedEx.copy(
                                                    cutoffsJson = ScholarshipExam.cutoffsToJson(map),
                                                    rewardBatchIdsCsv = selectedCourseIds.joinToString(","),
                                                    resultPublished = true
                                                ),
                                                notifyAll = notifyPublish
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("admin_publish_result_btn")
                                    ) { Text("Publish Result", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                }
                            }

                            val ranks = computeCompetitionRanks(examAttempts)
                            val sorted = examAttempts.sortedWith(compareBy<ScholarshipAttempt> { ranks[it.id] ?: Int.MAX_VALUE }.thenByDescending { it.score })
                            sorted.forEach { a ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Rank #${ranks[a.id] ?: "-"} • ${a.displayName}", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                        Text("${a.category} • Roll: ${a.rollNumber} • Seat: ${a.seatNumber}", color = ObsidianTextSecondary, fontSize = 11.sp)
                                    }
                                    Text("${a.score}/${a.totalMarks}", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewScreenshot?.let { dataUrl ->
        val fullBmp = remember(dataUrl) { WebPortalExporter.decodeDataUrlBitmap(dataUrl) }
        AlertDialog(
            onDismissRequest = { previewScreenshot = null },
            title = { Text("Payment Screenshot", fontWeight = FontWeight.Bold) },
            text = {
                if (fullBmp != null) {
                    Image(
                        bitmap = fullBmp.asImageBitmap(),
                        contentDescription = "Full payment screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("Unable to decode screenshot.")
                }
            },
            confirmButton = { Button(onClick = { previewScreenshot = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun TimeWindowRow(label: String, millis: Long, onPick: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianSurface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(fmtWindow(millis), color = ObsidianTextPrimary, fontSize = 11.sp)
        }
        TextButton(onClick = onPick, modifier = Modifier.heightIn(min = 48.dp)) { Text("Set", fontSize = 11.sp) }
        if (millis > 0L) {
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Clear, contentDescription = "Clear time", tint = RoseAlert, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ForceOpenChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) EmeraldNeon.copy(alpha = 0.22f) else ObsidianSurface,
        border = BorderStroke(1.dp, if (active) EmeraldNeon else ObsidianBorder),
        modifier = modifier.heightIn(min = 48.dp).clickable(onClick = onToggle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) EmeraldNeon else ObsidianTextSecondary,
                maxLines = 1
            )
            Text(
                text = if (active) "OPEN" else "AUTO",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else ObsidianTextSecondary.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun AdminWebTrustPortalTab(controller: TrustAndScholarshipController?) {
    if (controller == null) return
    val context = LocalContext.current
    val community by controller.community.collectAsState()
    val domainResult by controller.domainResult.collectAsState()
    val allReferrals by controller.allReferralClaims.collectAsState()
    val busy by controller.busy.collectAsState()

    var showPreview by remember { mutableStateOf(false) }
    var apkUrl by remember(community.apkDownloadUrl) { mutableStateOf(community.apkDownloadUrl) }
    var apkVersion by remember(community.apkVersionLabel) { mutableStateOf(community.apkVersionLabel) }
    var promoTagline by remember(community.promoTagline) { mutableStateOf(community.promoTagline) }
    var waUrl by remember(community.whatsappUrl) { mutableStateOf(community.whatsappUrl) }
    var tgUrl by remember(community.telegramUrl) { mutableStateOf(community.telegramUrl) }
    var ytUrl by remember(community.youtubeUrl) { mutableStateOf(community.youtubeUrl) }

    val sha1 = remember { WebPortalExporter.readSigningSha(context, "SHA-1") }
    val sha256 = remember { WebPortalExporter.readSigningSha(context, "SHA-256") }
    val assetJson = remember { WebPortalExporter.buildAssetLinksJson(context) }

    fun copy(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        android.widget.Toast.makeText(context, "$label copied!", android.widget.Toast.LENGTH_SHORT).show()
    }

    val topPromoters = remember(allReferrals) {
        allReferrals.groupingBy { it.referrerCode }.eachCount()
            .entries.sortedByDescending { it.value }.take(8)
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Direct APK Download & Growth Kit Settings
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.2.dp, EmeraldNeon.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("0. Direct APK Download & Growth Settings", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Yahan apna direct APK download link (GitHub Release / Drive direct / Netlify) daalein, phir neeche se updated index.html export karke smartstudyraj.netlify.app par upload karein.",
                    color = ObsidianTextSecondary,
                    fontSize = 11.5.sp
                )
                OutlinedTextField(
                    value = apkUrl,
                    onValueChange = { apkUrl = it },
                    label = { Text("Direct APK Download URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_apk_url_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = apkVersion,
                        onValueChange = { apkVersion = it },
                        label = { Text("Badge (e.g. v2.4 • 18 MB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = promoTagline,
                    onValueChange = { promoTagline = it },
                    label = { Text("Website Hero Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = waUrl, onValueChange = { waUrl = it }, label = { Text("WhatsApp Channel URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tgUrl, onValueChange = { tgUrl = it }, label = { Text("Telegram Group URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ytUrl, onValueChange = { ytUrl = it }, label = { Text("YouTube Channel URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        controller.saveCommunityConfig(
                            community.copy(
                                apkDownloadUrl = apkUrl.trim(),
                                apkVersionLabel = apkVersion.trim().ifBlank { "Latest Free APK" },
                                promoTagline = promoTagline.trim(),
                                whatsappUrl = waUrl.trim(),
                                telegramUrl = tgUrl.trim(),
                                youtubeUrl = ytUrl.trim()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_growth_cfg_btn")
                ) { Text("Save Download & Website Settings", fontWeight = FontWeight.ExtraBold) }
            }
        }

        // Ready-made Hindi Promo Templates
        item {
            val site = community.websiteUrl.ifBlank { "https://smartstudyraj.netlify.app" }
            val promos = listOf(
                "WhatsApp Group Message" to "🔥 राजस्थान के सभी छात्रों के लिए FREE Study App — Super RAS Rajasthan!\n✅ Scholarship Mock Test + Admit Card\n✅ Free PDF Notes, PYQ Bank & Current Affairs\n✅ Test Series (Negative Marking ke saath)\n\n👇 Free APK Download Karein:\n$site",
                "Telegram Pinned Post" to "📢 OFFICIAL APP LAUNCH — SUPER RAS RAJASTHAN\n\nRAS, SI, Patwar, REET, Sainik & RMS ki tayyari ab ek hi app mein:\n• Live Courses & Recorded Classes\n• Weekly Free Scholarship Exam (Jeetein Free Course!)\n• Rank Card, Daily Quiz & Streak\n\n⬇️ Direct Safe APK Download:\n$site",
                "YouTube Shorts / Reels Caption" to "Rajasthan GK & RAS Free Mock Test + PDF Notes ke liye hamara official app download karein! Link pinned comment mein 👇\n$site\n#RAS #RPSC #RajasthanGK #SuperRASRajasthan",
                "Scholarship Drive Post" to "🏆 FREE SCHOLARSHIP EXAM — Form Open!\nRegister karein, apna official Roll No. & Seat No. Admit Card paayein aur top rank par Free Course jeetein!\n\n📲 App Download Link:\n$site"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SaffronGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Ready-Made Promo Captions (Copy & Share)", color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                promos.forEach { (title, body) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ObsidianSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(body.lineSequence().first(), color = ObsidianTextSecondary, fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { copy(title, body) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy $title", tint = ElectricCyan)
                        }
                    }
                }
            }
        }

        // Live Referral Summary
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, CyberViolet.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Live Referral Growth (${allReferrals.size} Verified Claims)", color = CyberViolet, fontWeight = FontWeight.ExtraBold)
                if (topPromoters.isEmpty()) {
                    Text("Abhi koi referral claim nahi aaya hai. Students ko Refer & Earn screen se Invite Poster share karne ko kahein!", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                } else {
                    topPromoters.forEach { (code, count) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Code: $code", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text("$count invites", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Open-by-Default (smartstudyraj.netlify.app)", color = SaffronGold, fontWeight = FontWeight.Bold)
                Text("Host assetlinks.json at https://smartstudyraj.netlify.app/.well-known/assetlinks.json so Android auto-verifies HTTPS links without manual prompts.", color = ObsidianTextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { WebPortalExporter.shareTextFile(context, "assetlinks.json", assetJson, "application/json", "Export assetlinks.json") },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(4.dp)); Text("Export JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { controller.checkDomainAssetLinks("smartstudyraj.netlify.app") }, enabled = !busy, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (busy) "Checking..." else "Test Live URL", fontSize = 12.sp)
                    }
                }
                if (domainResult != null) {
                    val dr = domainResult!!
                    Text(dr.summary, color = if (dr.packageMatched && dr.shaMatched) EmeraldNeon else SaffronGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("2. High-Conversion Download Website & Privacy HTML", color = ElectricCyan, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            WebPortalExporter.shareTextFile(
                                context, "index.html",
                                WebPortalExporter.buildCompanionWebsiteHtml(community),
                                "text/html", "Export Website index.html"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("index.html", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            WebPortalExporter.shareTextFile(
                                context, "privacy.html",
                                WebPortalExporter.buildPrivacyHtml(community),
                                "text/html", "Export privacy.html"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("privacy.html", fontWeight = FontWeight.Bold) }
                }
                OutlinedButton(onClick = { showPreview = !showPreview }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(if (showPreview) "Hide In-App Website Preview" else "Preview Website Inside App")
                }
                if (showPreview) {
                    val html = remember(community) { WebPortalExporter.buildCompanionWebsiteHtml(community) }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = false
                                loadDataWithBaseURL("https://smartstudyraj.netlify.app", html, "text/html", "utf-8", null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, EmeraldNeon.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("3. Play Protect Appeal Guide (Without Play Console)", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                Text(
                    "Note: Koi bhi Android app code sideloaded APK par Play Protect warning ko bypass nahi kar sakta. Play Console ke bina warning hatane ka official tareeka sirf yahi hai: permanent release keystore se APK sign karein, unnecessary permissions hatayein (RECORD_AUDIO hata diya gaya hai, usesCleartextTraffic=false), aur Google Play Protect Appeal Form mein apna APK + SHA-256 submit karein.",
                    color = ObsidianTextSecondary,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { copy("SHA-1", sha1) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy SHA-1", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { copy("SHA-256", sha256) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy SHA-256", fontSize = 11.sp)
                    }
                }
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://support.google.com/googleplay/android-developer/contact/protectappeals")))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Play Protect Appeal Form", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                var c1 by remember { mutableStateOf(false) }
                var c2 by remember { mutableStateOf(false) }
                var c3 by remember { mutableStateOf(false) }
                CheckLine("Host privacy.html & index.html on smartstudyraj.netlify.app", c1) { c1 = it }
                CheckLine("Upload /.well-known/assetlinks.json (HTTPS 200)", c2) { c2 = it }
                CheckLine("Submit signed APK + SHA-256 to Play Protect Appeal", c3) { c3 = it }
            }
        }
    }
}

@Composable
private fun CheckLine(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(text, color = ObsidianTextPrimary, fontSize = 12.sp)
    }
}
