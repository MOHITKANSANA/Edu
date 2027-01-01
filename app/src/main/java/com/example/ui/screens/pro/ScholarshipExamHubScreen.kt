package com.example.ui.screens.pro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.SCHOLARSHIP_CATEGORIES
import com.example.data.cloud.ScholarshipAttempt
import com.example.data.cloud.ScholarshipExam
import com.example.data.cloud.ScholarshipRegistration
import com.example.data.cloud.computeCompetitionRanks
import com.example.data.local.BatchEntity
import com.example.ui.theme.*
import com.example.util.ScholarshipBitmapRenderer
import com.example.util.WebPortalExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val fmtDateTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

private fun formatMillis(ms: Long): String =
    if (ms <= 0L) "Open / Not restricted" else fmtDateTime.format(Date(ms))

private fun copyNumberToClipboard(context: Context, label: String, value: String, onToast: (String) -> Unit) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    onToast("$label copied: $value")
}

@Composable
private fun CopyableNumberRow(
    label: String,
    value: String,
    valueColor: Color,
    tag: String,
    onToast: (String) -> Unit
) {
    val ctx = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label: $value",
            color = valueColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotBlank()) {
            IconButton(
                onClick = { copyNumberToClipboard(ctx, label, value, onToast) },
                modifier = Modifier.testTag(tag)
            ) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = valueColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ScholarshipExamHubScreen(
    exams: List<ScholarshipExam>,
    registrations: List<ScholarshipRegistration>,
    attempts: List<ScholarshipAttempt>,
    batches: List<BatchEntity>,
    currentUid: String,
    defaultName: String,
    defaultDistrict: String,
    defaultMobile: String = "",
    busy: Boolean,
    onSubmitRegistration: (
        examId: String,
        fullName: String,
        fatherName: String,
        dob: String,
        district: String,
        category: String,
        medium: String,
        mobile: String,
        photoDataUrl: String,
        paymentScreenshotDataUrl: String
    ) -> Unit,
    onSubmitAttempt: (ScholarshipAttempt, (ScholarshipAttempt) -> Unit) -> Unit,
    onClaimFreeCourses: (attemptId: String, batchIds: List<String>, onDone: () -> Unit) -> Unit,
    onEnrollBatchById: (String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit,
    fallbackUpiId: String = "",
    fallbackPayeeName: String = "Super RAS Rajasthan",
    fallbackUpiQrDataUrl: String = ""
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedExamId by remember(exams) { mutableStateOf(exams.firstOrNull()?.id.orEmpty()) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 Reg, 1 Admit, 2 Test, 3 Result
    var runningExam by remember { mutableStateOf<ScholarshipExam?>(null) }
    var runningReg by remember { mutableStateOf<ScholarshipRegistration?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val activeExam = exams.firstOrNull { it.id == selectedExamId } ?: exams.firstOrNull()
    val myRegs = remember(registrations, activeExam?.id, currentUid) {
        registrations.filter { it.examId == activeExam?.id && it.studentUid == currentUid }
    }
    val myApprovedRegs = remember(myRegs) { myRegs.filter { it.status == "APPROVED" } }
    val examAttempts = remember(attempts, activeExam?.id) {
        attempts.filter { it.examId == activeExam?.id }
    }
    val rankMap = remember(examAttempts) { computeCompetitionRanks(examAttempts) }
    val myAttempts = remember(examAttempts, currentUid) {
        examAttempts.filter { it.studentUid == currentUid }
    }

    if (runningExam != null && runningReg != null) {
        ScholarshipHardStopTestRunner(
            exam = runningExam!!,
            reg = runningReg!!,
            onFinish = { att ->
                runningExam = null
                runningReg = null
                onSubmitAttempt(att) { activeTab = 3 }
            },
            onCancel = {
                runningExam = null
                runningReg = null
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Colorful Top Scholarship Belt
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFEA580C), Color(0xFFD97706), Color(0xFF1D4ED8))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("sch_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("स्कॉलरशिप परीक्षा पोर्टल", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        activeExam?.title ?: "रजिस्ट्रेशन • एडमिट कार्ड • लाइव टेस्ट • रिजल्ट",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (activeExam == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(48.dp))
                    Text("अभी कोई स्कॉलरशिप परीक्षा लाइव नहीं है", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text("जैसे ही एडमिन नई परीक्षा डालेंगे, आपको नोटिफिकेशन मिल जाएगा।", color = ObsidianTextSecondary, fontSize = 12.sp)
                }
            }
            return
        }

        // Exam Selector (if multiple exams)
        if (exams.size > 1) {
            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exams, key = { it.id }) { ex ->
                    val sel = ex.id == activeExam.id
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (sel) SaffronGold else ObsidianCard,
                        border = BorderStroke(1.dp, if (sel) Color.White else ObsidianBorder),
                        modifier = Modifier.heightIn(min = 48.dp).clickable { selectedExamId = ex.id }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(ex.title, color = if (sel) Color(0xFF091022) else ObsidianTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 4 Colorful Tabs
        val tabs = listOf("रजिस्ट्रेशन", "एडमिट कार्ड", "लाइव टेस्ट", "रिजल्ट")
        val tabColors = listOf(Color(0xFFEA580C), Color(0xFF2563EB), Color(0xFF059669), Color(0xFF9333EA))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val sel = activeTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) tabColors[idx] else ObsidianCard)
                        .border(1.dp, if (sel) Color.White.copy(alpha = 0.6f) else ObsidianBorder, RoundedCornerShape(14.dp))
                        .clickable { activeTab = idx }
                        .testTag("sch_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (sel) Color.White else ObsidianTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        }

        when (activeTab) {
            0 -> RegistrationTab(
                exam = activeExam,
                myRegs = myRegs,
                nowMs = nowMs,
                defaultName = defaultName,
                defaultDistrict = defaultDistrict,
                defaultMobile = defaultMobile,
                busy = busy,
                onSubmit = { name, father, dob, dist, cat, med, mob, photo, payShot ->
                    onSubmitRegistration(activeExam.id, name, father, dob, dist, cat, med, mob, photo, payShot)
                },
                onToast = onToast,
                fallbackUpiId = fallbackUpiId,
                fallbackPayeeName = fallbackPayeeName,
                fallbackUpiQrDataUrl = fallbackUpiQrDataUrl
            )
            1 -> AdmitCardTab(
                exam = activeExam,
                myApprovedRegs = myApprovedRegs,
                nowMs = nowMs,
                onSharePng = { reg -> ScholarshipBitmapRenderer.shareAdmitCardPng(context, activeExam, reg) },
                onToast = onToast
            )
            2 -> LiveTestGateTab(
                exam = activeExam,
                myApprovedRegs = myApprovedRegs,
                myAttempts = myAttempts,
                nowMs = nowMs,
                onStartTest = { matchedReg ->
                    runningReg = matchedReg
                    runningExam = activeExam
                },
                onToast = onToast
            )
            else -> ResultTab(
                exam = activeExam,
                currentUid = currentUid,
                myApprovedRegs = myApprovedRegs,
                myAttempts = myAttempts,
                examAttempts = examAttempts,
                rankMap = rankMap,
                batches = batches,
                nowMs = nowMs,
                busy = busy,
                onClaimFreeCourses = { att, ids ->
                    onClaimFreeCourses(att.id, ids) {
                        ids.forEach { id -> onEnrollBatchById(id) }
                    }
                },
                onToast = onToast
            )
        }
    }
}

@Composable
private fun RegistrationTab(
    exam: ScholarshipExam,
    myRegs: List<ScholarshipRegistration>,
    nowMs: Long,
    defaultName: String,
    defaultDistrict: String,
    defaultMobile: String,
    busy: Boolean,
    onSubmit: (String, String, String, String, String, String, String, String, String) -> Unit,
    onToast: (String) -> Unit,
    fallbackUpiId: String = "",
    fallbackPayeeName: String = "Super RAS Rajasthan",
    fallbackUpiQrDataUrl: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOpen = exam.isRegistrationOpen(nowMs)
    var showExtraForm by remember(exam.id, myRegs.size) {
        mutableStateOf(myRegs.isEmpty() || myRegs.all { it.status == "REJECTED" })
    }

    var fullName by remember { mutableStateOf(defaultName) }
    var fatherName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(defaultDistrict) }
    var category by remember { mutableStateOf("GEN") }
    var medium by remember { mutableStateOf("Hindi") }
    var mobile by remember { mutableStateOf(defaultMobile) }
    var photoUrl by remember { mutableStateOf("") }
    var paymentShotUrl by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            photoUrl = WebPortalExporter.compressImageToDataUrl(context, uri, 260, 72)
            onToast("Student photo attached!")
        }
    }
    val payPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            paymentShotUrl = WebPortalExporter.compressImageToDataUrl(context, uri, 360, 68)
            onToast("Payment screenshot attached!")
        }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Schedule Info Belt
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, if (isOpen) EmeraldNeon else RoseAlert)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        exam.registrationStatusReason(nowMs),
                        color = if (isOpen) EmeraldNeon else RoseAlert,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text("प्रारंभ: ${formatMillis(exam.regStartMillis)}", color = ObsidianTextSecondary, fontSize = 11.sp)
                    Text("अंतिम तिथि: ${formatMillis(exam.regEndMillis)}", color = ObsidianTextSecondary, fontSize = 11.sp)
                    Text(
                        if (exam.feeMode == "PAID") "आवेदन शुल्क: ₹${exam.feeAmount} (UPI QR + Screenshot)" else "आवेदन शुल्क: FREE (₹0)",
                        color = SaffronGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Show ALL registrations submitted by this student (supports multiple forms!)
        if (myRegs.isNotEmpty()) {
            item {
                Text(
                    "आपके रजिस्ट्रेशन (${myRegs.size})",
                    color = ElectricCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp
                )
            }
            items(myRegs, key = { it.id }) { reg ->
                val statusColor = when (reg.status) {
                    "APPROVED" -> EmeraldNeon
                    "REJECTED" -> RoseAlert
                    else -> SaffronGold
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.4.dp, statusColor)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("आवेदन स्थिति: ${reg.status}", color = statusColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text("नाम: ${reg.fullName} • पिता: ${reg.fatherName}", color = ObsidianTextPrimary, fontSize = 13.sp)
                        Text("DOB: ${reg.dob} • कैटेगरी: ${reg.category} • जिला: ${reg.district}", color = ObsidianTextSecondary, fontSize = 12.sp)
                        if (reg.status == "APPROVED") {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF064E3B)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    CopyableNumberRow("Application No.", reg.applicationNumber, Color.White, "copy_app_${reg.id}", onToast)
                                    CopyableNumberRow("Roll No.", reg.rollNumber, WarmGold, "copy_roll_${reg.id}", onToast)
                                    CopyableNumberRow("Seat No.", reg.seatNumber, ElectricCyan, "copy_seat_${reg.id}", onToast)
                                }
                            }
                        } else if (reg.status == "PENDING") {
                            Text("एडमिन अप्रूवल के बाद आपका अंकों वाला Application No., Roll No. और Seat No. स्वतः बन जाएगा।", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                        } else if (reg.adminNote.isNotBlank()) {
                            Text("कारण: ${reg.adminNote}", color = RoseAlert, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (isOpen && !showExtraForm) {
                item {
                    OutlinedButton(
                        onClick = { showExtraForm = true },
                        border = BorderStroke(1.2.dp, SaffronGold),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sch_add_another_reg_btn")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("➕ नया / दूसरा स्कॉलरशिप रजिस्ट्रेशन करें", color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (isOpen && showExtraForm) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("नया स्कॉलरशिप आवेदन फॉर्म", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("छात्र का पूरा नाम *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("पिता का नाम *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("जन्मतिथि (DOB: YYYY-MM-DD) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("जिला") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("प्राइवेट मोबाइल नंबर (केवल एडमिन हेतु) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("कैटेगरी चुनें:", color = ObsidianTextSecondary, fontSize = 12.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SCHOLARSHIP_CATEGORIES) { c ->
                            val sel = category == c
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (sel) SaffronGold else ObsidianSurface,
                                modifier = Modifier.heightIn(min = 48.dp).clickable { category = c }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(c, color = if (sel) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Hindi", "English").forEach { m ->
                            val sel = medium == m
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (sel) ElectricCyan else ObsidianSurface,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { medium = m }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(m, color = if (sel) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUrl.isBlank()) "छात्र फोटो चुनें (गैलरी)" else "✅ फोटो जुड़ गई (बदलें)")
                    }

                    // Fee Payment Section (Free OR Paid ₹50 UPI QR + Screenshot)
                    if (exam.feeMode == "PAID") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1A254B),
                            border = BorderStroke(1.dp, SaffronGold)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val effectiveUpiId = exam.upiId.ifBlank { fallbackUpiId }
                                val effectiveQrUrl = exam.upiQrDataUrl.ifBlank { fallbackUpiQrDataUrl }
                                Text("आवेदन शुल्क: ₹${exam.feeAmount}", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                val qrBmp = remember(effectiveQrUrl) { WebPortalExporter.decodeDataUrlBitmap(effectiveQrUrl) }
                                if (qrBmp != null) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = "UPI QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)
                                    )
                                }
                                if (effectiveUpiId.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("UPI: $effectiveUpiId", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        IconButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("UPI ID", effectiveUpiId))
                                            onToast("UPI ID copied!")
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            com.example.ui.components.launchUpiPayIntent(
                                                context = context,
                                                upiId = effectiveUpiId,
                                                payeeName = fallbackPayeeName,
                                                amountInr = exam.feeAmount,
                                                note = exam.title,
                                                onError = onToast
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF06131F)),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pay ₹${exam.feeAmount} via UPI App", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { payPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (paymentShotUrl.isBlank()) "पेमेंट स्क्रीनशॉट अपलोड करें *" else "✅ स्क्रीनशॉट जुड़ गया")
                                }
                            }
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(12.dp), color = EmeraldNeon.copy(alpha = 0.16f)) {
                            Text("यह स्कॉलरशिप परीक्षा बिल्कुल FREE (₹0) है!", color = EmeraldNeon, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(10.dp))
                        }
                    }

                    Button(
                        onClick = {
                            if (exam.feeMode == "PAID" && paymentShotUrl.isBlank()) {
                                onToast("कृपया पेमेंट का स्क्रीनशॉट अपलोड करें।")
                                return@Button
                            }
                            onSubmit(fullName, fatherName, dob, district, category, medium, mobile, photoUrl, paymentShotUrl)
                            fatherName = ""
                            dob = ""
                            photoUrl = ""
                            paymentShotUrl = ""
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sch_submit_reg_btn")
                    ) {
                        Text(if (busy) "सबमिट हो रहा है..." else "फॉर्म सबमिट करें", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdmitCardTab(
    exam: ScholarshipExam,
    myApprovedRegs: List<ScholarshipRegistration>,
    nowMs: Long,
    onSharePng: (ScholarshipRegistration) -> Unit,
    onToast: (String) -> Unit
) {
    val released = exam.isAdmitCardReleased(nowMs)
    var selectedRegId by remember(myApprovedRegs) { mutableStateOf(myApprovedRegs.firstOrNull()?.id.orEmpty()) }
    val myReg = myApprovedRegs.firstOrNull { it.id == selectedRegId } ?: myApprovedRegs.firstOrNull()
    var appInput by remember(myReg?.id, myReg?.applicationNumber) { mutableStateOf(myReg?.applicationNumber.orEmpty()) }
    var dobInput by remember(myReg?.id, myReg?.dob) { mutableStateOf(myReg?.dob.orEmpty()) }
    var verified by remember(myReg?.id) { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!released) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, SaffronGold)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("⏳ एडमिट कार्ड अभी जारी नहीं हुआ है", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text("जारी होने का समय: ${formatMillis(exam.admitCardReleaseMillis)}", color = ObsidianTextSecondary, fontSize = 12.5.sp)
                    }
                }
            }
            return@LazyColumn
        }

        if (myReg == null) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, RoseAlert)) {
                    Text(
                        "एडमिट कार्ड केवल एडमिन द्वारा अप्रूव्ड छात्रों के लिए उपलब्ध है। कृपया रजिस्ट्रेशन टैब में अपना स्टेटस देखें।",
                        color = ObsidianTextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            return@LazyColumn
        }

        if (myApprovedRegs.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myApprovedRegs, key = { it.id }) { reg ->
                        val active = reg.id == myReg.id
                        FilterChip(
                            selected = active,
                            onClick = { selectedRegId = reg.id },
                            label = { Text("${reg.fullName} (${reg.applicationNumber})", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("एडमिट कार्ड डाउनलोड करें", color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(value = appInput, onValueChange = { appInput = it }, label = { Text("Application Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dobInput, onValueChange = { dobInput = it }, label = { Text("जन्मतिथि (DOB: YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (appInput.trim().equals(myReg.applicationNumber, ignoreCase = true) &&
                            dobInput.trim().equals(myReg.dob, ignoreCase = true)
                        ) {
                            verified = true
                        } else {
                            onToast("Application Number या DOB मेल नहीं खा रहा।")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("एडमिट कार्ड देखें") }
            }
        }

        if (verified) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF132245),
                    border = BorderStroke(1.5.dp, SaffronGold)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("OFFICIAL ADMIT CARD", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        CopyableNumberRow("Application No.", myReg.applicationNumber, Color.White, "admit_copy_app_${myReg.id}", onToast)
                        CopyableNumberRow("Roll No.", myReg.rollNumber, WarmGold, "admit_copy_roll_${myReg.id}", onToast)
                        CopyableNumberRow("Seat No.", myReg.seatNumber, ElectricCyan, "admit_copy_seat_${myReg.id}", onToast)
                        Text("नाम: ${myReg.fullName} • पिता: ${myReg.fatherName}", color = ObsidianTextPrimary)
                        Text("DOB: ${myReg.dob} • कैटेगरी: ${myReg.category} • माध्यम: ${myReg.medium}", color = ObsidianTextSecondary, fontSize = 12.sp)
                        Text("परीक्षा समय: ${formatMillis(exam.examStartMillis)} से ${formatMillis(exam.examEndMillis)}", color = WarmGold, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onSharePng(myReg) },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = Color(0xFF091022))
                            Spacer(Modifier.width(6.dp))
                            Text("एडमिट कार्ड PNG डाउनलोड / शेयर", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTestGateTab(
    exam: ScholarshipExam,
    myApprovedRegs: List<ScholarshipRegistration>,
    myAttempts: List<ScholarshipAttempt>,
    nowMs: Long,
    onStartTest: (ScholarshipRegistration) -> Unit,
    onToast: (String) -> Unit
) {
    val open = exam.isExamWindowOpen(nowMs)
    val allowedSec = exam.allowedDurationSeconds(nowMs)
    var appNo by remember { mutableStateOf("") }
    var rollNo by remember { mutableStateOf("") }
    var seatNo by remember { mutableStateOf("") }

    val attemptedRolls = remember(myAttempts) { myAttempts.map { it.rollNumber }.toSet() }
    val pendingRegs = remember(myApprovedRegs, attemptedRolls) {
        myApprovedRegs.filter { it.rollNumber !in attemptedRolls }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (myApprovedRegs.isNotEmpty() && pendingRegs.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, EmeraldNeon)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("✅ आप सभी रजिस्टर्ड रोल नंबर का टेस्ट सबमिट कर चुके हैं", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                        Text("रिजल्ट टैब में घोषित तारीख पर अपना रैंक और कट-ऑफ देखें।", color = ObsidianTextSecondary, fontSize = 12.sp)
                    }
                }
            }
            return@LazyColumn
        }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, if (open) EmeraldNeon else RoseAlert)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        exam.examStatusReason(nowMs),
                        color = if (open) EmeraldNeon else RoseAlert,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("प्रारंभ: ${formatMillis(exam.examStartMillis)}", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                    Text("समाप्ति (Hard Stop): ${formatMillis(exam.examEndMillis)}", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                    Text("पेपर अवधि: ${exam.durationMinutes} मिनट (यदि कम समय शेष है तो उतना ही समय मिलेगा)", color = WarmGold, fontSize = 11.sp)
                }
            }
        }
        if (open && pendingRegs.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("टेस्ट शुरू करने हेतु एडमिट कार्ड जानकारी डालें", color = SaffronGold, fontWeight = FontWeight.Bold)
                    if (pendingRegs.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(pendingRegs, key = { it.id }) { reg ->
                                AssistChip(
                                    onClick = {
                                        appNo = reg.applicationNumber
                                        rollNo = reg.rollNumber
                                        seatNo = reg.seatNumber
                                    },
                                    label = { Text("${reg.fullName} (${reg.rollNumber})", fontSize = 11.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = appNo, onValueChange = { appNo = it }, label = { Text("Application Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = seatNo, onValueChange = { seatNo = it }, label = { Text("Seat Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            val matched = pendingRegs.firstOrNull { reg ->
                                appNo.trim().equals(reg.applicationNumber, true) &&
                                    rollNo.trim().equals(reg.rollNumber, true) &&
                                    seatNo.trim().equals(reg.seatNumber, true)
                            }
                            if (exam.questions().isEmpty()) {
                                onToast("अभी प्रश्न पत्र अपलोड नहीं हुआ है।")
                            } else if (allowedSec <= 0) {
                                onToast("परीक्षा समय समाप्त हो चुका है।")
                            } else if (matched != null) {
                                onStartTest(matched)
                            } else {
                                onToast("Application No., Roll No., या Seat No. गलत है।")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF091022))
                        Text("टेस्ट शुरू करें", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScholarshipHardStopTestRunner(
    exam: ScholarshipExam,
    reg: ScholarshipRegistration,
    onFinish: (ScholarshipAttempt) -> Unit,
    onCancel: () -> Unit
) {
    val questions = remember(exam.questionsJson) { exam.questions() }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var remainingSec by remember { mutableIntStateOf(exam.allowedDurationSeconds().coerceAtLeast(10)) }
    var submitted by remember { mutableStateOf(false) }

    fun submitNow() {
        if (submitted) return
        submitted = true
        val correct = questions.indices.count { i -> answers[i] == questions[i].correctIndex }
        val total = exam.totalMarks.coerceAtLeast(questions.size.coerceAtLeast(1))
        val score = if (questions.isEmpty()) 0 else ((correct.toDouble() / questions.size) * total).toInt()
        val acc = if (questions.isEmpty()) 0 else (correct * 100) / questions.size
        onFinish(
            ScholarshipAttempt(
                examId = exam.id,
                studentUid = reg.studentUid,
                applicationNumber = reg.applicationNumber,
                rollNumber = reg.rollNumber,
                seatNumber = reg.seatNumber,
                category = reg.category,
                displayName = reg.fullName,
                district = reg.district,
                score = score,
                totalMarks = total,
                accuracyPct = acc
            )
        )
    }

    LaunchedEffect(Unit) {
        while (remainingSec > 0 && !submitted) {
            delay(1_000L)
            remainingSec -= 1
            if (exam.examEndMillis > 0L && System.currentTimeMillis() >= exam.examEndMillis) {
                remainingSec = 0
                break
            }
        }
        if (!submitted) submitNow()
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF0F172A)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(exam.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            Text(
                "%02d:%02d".format(remainingSec / 60, remainingSec % 60),
                color = if (remainingSec < 60) RoseAlert else SaffronGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )
        }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(questions) { idx, q ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Q${idx + 1}. ${q.text}", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    q.options.forEachIndexed { oIdx, opt ->
                        val picked = answers[idx] == oIdx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) SaffronGold.copy(alpha = 0.22f) else ObsidianSurface,
                            border = BorderStroke(1.dp, if (picked) SaffronGold else ObsidianBorder),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { answers[idx] = oIdx }
                        ) {
                            Text(
                                "${('A' + oIdx)}. $opt",
                                color = if (picked) WarmGold else ObsidianTextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp)) { Text("रद्द करें") }
            Button(
                onClick = { submitNow() },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                modifier = Modifier.weight(1.4f).height(48.dp)
            ) { Text("सबमिट करें", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold) }
        }
    }
}

@Composable
private fun ResultTab(
    exam: ScholarshipExam,
    currentUid: String,
    myApprovedRegs: List<ScholarshipRegistration>,
    myAttempts: List<ScholarshipAttempt>,
    examAttempts: List<ScholarshipAttempt>,
    rankMap: Map<String, Int>,
    batches: List<BatchEntity>,
    nowMs: Long,
    busy: Boolean,
    onClaimFreeCourses: (ScholarshipAttempt, List<String>) -> Unit,
    onToast: (String) -> Unit
) {
    val released = exam.isResultReleased(nowMs)
    val cutoffs = remember(exam.cutoffsJson) { exam.cutoffMap() }
    val rewardIds = remember(exam.rewardBatchIdsCsv) { exam.rewardBatchIds() }
    var selectedRegId by remember(myApprovedRegs) { mutableStateOf(myApprovedRegs.firstOrNull()?.id.orEmpty()) }
    val myReg = myApprovedRegs.firstOrNull { it.id == selectedRegId } ?: myApprovedRegs.firstOrNull()
    var rollInput by remember(myReg?.id, myReg?.rollNumber) { mutableStateOf(myReg?.rollNumber.orEmpty()) }
    var seatInput by remember(myReg?.id, myReg?.seatNumber) { mutableStateOf(myReg?.seatNumber.orEmpty()) }
    var foundAttempt by remember { mutableStateOf<ScholarshipAttempt?>(null) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!released) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ObsidianCard, border = BorderStroke(1.dp, SaffronGold)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("⏳ रिजल्ट अभी घोषित नहीं हुआ है", color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                        Text("घोषणा समय: ${formatMillis(exam.resultReleaseMillis)}", color = ObsidianTextSecondary, fontSize = 12.sp)
                    }
                }
            }
            return@LazyColumn
        }

        if (myApprovedRegs.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myApprovedRegs, key = { it.id }) { reg ->
                        FilterChip(
                            selected = reg.id == myReg?.id,
                            onClick = { selectedRegId = reg.id },
                            label = { Text("${reg.fullName} (${reg.rollNumber})", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("रिजल्ट जांचें (Roll No. + Seat No.)", color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(value = rollInput, onValueChange = { rollInput = it }, label = { Text("Roll Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = seatInput, onValueChange = { seatInput = it }, label = { Text("Seat Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val hit = examAttempts.firstOrNull {
                            it.rollNumber.equals(rollInput.trim(), true) &&
                                it.seatNumber.equals(seatInput.trim(), true)
                        } ?: myAttempts.firstOrNull { rollInput.isBlank() || it.rollNumber.equals(rollInput.trim(), true) }
                        if (hit == null) onToast("इस Roll/Seat No. का रिजल्ट नहीं मिला।")
                        foundAttempt = hit
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("रिजल्ट देखें") }
            }
        }

        foundAttempt?.let { att ->
            item {
                val rank = rankMap[att.id] ?: 1
                val catCutoff = cutoffs[att.category]
                val qualified = catCutoff != null && att.score >= catCutoff
                val alreadyClaimed = att.claimedCourseIds().isNotEmpty()
                val rewardBatches = batches.filter { b ->
                    val cid = b.cloudId.ifBlank { b.id.toString() }
                    cid in rewardIds || b.id.toString() in rewardIds
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.6.dp, if (qualified) EmeraldNeon else RoseAlert)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (qualified) "🎉 बधाई! आप चयनित (QUALIFIED) हैं" else "असफल (NOT QUALIFIED)", color = if (qualified) EmeraldNeon else RoseAlert, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("नाम: ${att.displayName} • कैटेगरी: ${att.category}", color = ObsidianTextPrimary)
                        CopyableNumberRow("Application No.", att.applicationNumber, Color.White, "res_copy_app_${att.id}", onToast)
                        CopyableNumberRow("Roll No.", att.rollNumber, WarmGold, "res_copy_roll_${att.id}", onToast)
                        CopyableNumberRow("Seat No.", att.seatNumber, ElectricCyan, "res_copy_seat_${att.id}", onToast)
                        Text("अंक: ${att.score} / ${att.totalMarks}   •   रैंक: #$rank", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        if (catCutoff != null) {
                            Text("आपकी कैटेगरी (${att.category}) कट-ऑफ: $catCutoff / ${att.totalMarks}", color = ElectricCyan, fontSize = 12.5.sp)
                        }
                        if (qualified && rewardIds.isNotEmpty() && att.studentUid == currentUid) {
                            Text("आपको मिलने वाले फ्री कोर्स (${rewardBatches.size.coerceAtLeast(rewardIds.size)}):", color = WarmGold, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            rewardBatches.forEach { Text("• ${it.title}", color = ObsidianTextPrimary, fontSize = 12.sp) }
                            Button(
                                onClick = { onClaimFreeCourses(att, rewardIds) },
                                enabled = !busy && !alreadyClaimed,
                                colors = ButtonDefaults.buttonColors(containerColor = if (alreadyClaimed) EmeraldNeon else SaffronGold),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text(
                                    if (alreadyClaimed) "✅ फ्री कोर्स क्लेम हो चुके हैं" else "सभी फ्री कोर्स क्लेम करें",
                                    color = Color(0xFF091022),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        val resultCtx = LocalContext.current
                        OutlinedButton(
                            onClick = {
                                ScholarshipBitmapRenderer.shareRankCardPng(
                                    context = resultCtx,
                                    examTitle = exam.title,
                                    attempt = att,
                                    rankPos = rank
                                )
                            },
                            border = BorderStroke(1.dp, ElectricCyan),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sch_share_rank_card_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Rank Card", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("रैंक कार्ड शेयर करें (WhatsApp Status)", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // Public Cut-Off Table at the Bottom
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("सभी कैटेगरी की अंतिम कट-ऑफ (Cut-Off)", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    if (cutoffs.isEmpty()) {
                        Text("एडमिन द्वारा अभी कट-ऑफ निर्धारित नहीं की गई है।", color = ObsidianTextSecondary, fontSize = 12.sp)
                    } else {
                        SCHOLARSHIP_CATEGORIES.forEach { cat ->
                            val c = cutoffs[cat]
                            if (c != null) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                    Text("$c / ${exam.totalMarks}", color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
