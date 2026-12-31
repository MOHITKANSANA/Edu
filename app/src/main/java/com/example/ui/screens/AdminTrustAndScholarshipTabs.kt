package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.cloud.CommunityConfig
import com.example.data.cloud.PyqPaper
import com.example.data.cloud.ScholarshipExam
import com.example.data.cloud.ScholarshipQuestion
import com.example.data.cloud.TopperCopy
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.util.WebPortalExporter
import com.example.viewmodel.TrustAndScholarshipController

@Composable
fun AdminScholarshipDeskTab(controller: TrustAndScholarshipController?) {
    if (controller == null) return
    val context = LocalContext.current
    val exams by controller.exams.collectAsState()
    val regs by controller.registrations.collectAsState()
    val attempts by controller.attempts.collectAsState()

    var subTab by remember { mutableIntStateOf(0) } // 0 Exams, 1 Approvals, 2 Merit
    var title by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("30") }
    var totalMarks by remember { mutableStateOf("100") }
    var syllabus by remember { mutableStateOf("") }
    var keyPdf by remember { mutableStateOf("") }
    var qText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var targetExamIdForQ by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Exams (${exams.size})", "Approvals (${regs.count { it.status == "PENDING" }})", "Merit (${attempts.size})").forEachIndexed { i, lbl ->
                    val active = subTab == i
                    Box(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (active) SaffronGold else ObsidianCard).clickable { subTab = i },
                        contentAlignment = Alignment.Center
                    ) { Text(lbl, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Create New Scholarship Exam", color = SaffronGold, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Date & Time (e.g. 15 Jan, 10 AM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Mins") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = totalMarks, onValueChange = { totalMarks = it.filter(Char::isDigit) }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = syllabus, onValueChange = { syllabus = it }, label = { Text("Syllabus summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = keyPdf, onValueChange = { keyPdf = it }, label = { Text("Answer Key PDF URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    controller.saveScholarshipExam(
                                        ScholarshipExam(
                                            title = title,
                                            examDateLabel = dateLabel,
                                            durationMinutes = duration.toIntOrNull() ?: 30,
                                            totalMarks = totalMarks.toIntOrNull() ?: 100,
                                            syllabus = syllabus,
                                            answerKeyPdfUrl = keyPdf,
                                            examOpen = false,
                                            published = true
                                        )
                                    )
                                    title = ""; dateLabel = ""; syllabus = ""; keyPdf = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish Scholarship Exam", fontWeight = FontWeight.Bold) }
                    }
                }

                items(exams, key = { it.id }) { ex ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                Text("${ex.examDateLabel} • ${ex.questions().size} Qs • ${if (ex.examOpen) "EXAM OPEN" else "EXAM LOCKED"}", color = ElectricCyan, fontSize = 11.sp)
                            }
                            Switch(checked = ex.examOpen, onCheckedChange = { controller.saveScholarshipExam(ex.copy(examOpen = it)) })
                            IconButton(onClick = { controller.deleteScholarshipExam(ex.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete exam", tint = RoseAlert)
                            }
                        }
                        OutlinedButton(onClick = { targetExamIdForQ = ex.id }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(if (targetExamIdForQ == ex.id) "Adding Questions Here ✓" else "Add MCQ Question to Exam")
                        }
                    }
                }

                if (targetExamIdForQ.isNotBlank()) {
                    val target = exams.firstOrNull { it.id == targetExamIdForQ }
                    if (target != null) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ElectricCyan, RoundedCornerShape(18.dp)).padding(14.dp),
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
                    var seatNote by remember(r.id, r.examSeatNote) { mutableStateOf(r.examSeatNote) }
                    var adminNote by remember(r.id, r.adminNote) { mutableStateOf(r.adminNote) }
                    val bmp = remember(r.photoDataUrl) { WebPortalExporter.decodeDataUrlBitmap(r.photoDataUrl) }
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, if (r.status == "APPROVED") EmeraldNeon.copy(alpha = 0.5f) else SaffronGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(56.dp, 68.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)), contentAlignment = Alignment.Center) {
                                if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = r.fullName, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp, 68.dp))
                                else Text("No Pic", color = ObsidianTextSecondary, fontSize = 10.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.fullName, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                                Text("S/o ${r.fatherName} • ${r.category} • ${r.medium}", color = ObsidianTextSecondary, fontSize = 11.sp)
                                Text("${r.district} • ${r.status}${if (r.rollNumber.isNotBlank()) " • ${r.rollNumber}" else ""}", color = if (r.status == "APPROVED") EmeraldNeon else SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${r.mobileNumber}"))) } }) {
                                Icon(Icons.Default.Call, contentDescription = "Call applicant", tint = ElectricCyan)
                            }
                        }
                        Text("Private Mobile: ${r.mobileNumber}", color = ElectricCyan, fontSize = 12.sp)
                        OutlinedTextField(value = seatNote, onValueChange = { seatNote = it }, label = { Text("Seat / Batch Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = adminNote, onValueChange = { adminNote = it }, label = { Text("Rejection / Admin note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { controller.reviewRegistration(r.id, "APPROVED", r.rollNumber, seatNote, adminNote) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Approve & Roll No", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = { controller.reviewRegistration(r.id, "REJECTED", r.rollNumber, seatNote, adminNote) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Reject", color = RoseAlert) }
                        }
                    }
                }
            }
            else -> {
                if (attempts.isEmpty()) item { Text("No exam attempts submitted yet.", color = ObsidianTextSecondary) }
                items(attempts, key = { it.id }) { a ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${a.displayName} (${a.rollNumber})", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text("${a.district} • ${a.waiverLabel}", color = ObsidianTextSecondary, fontSize = 11.sp)
                        }
                        Text("${a.score}/${a.totalMarks}", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminWebTrustPortalTab(controller: TrustAndScholarshipController?) {
    if (controller == null) return
    val context = LocalContext.current
    val community by controller.community.collectAsState()
    val domainResult by controller.domainResult.collectAsState()
    val toppers by controller.toppersCopies.collectAsState()
    val testimonials by controller.testimonials.collectAsState()
    val pyqs by controller.pyqPapers.collectAsState()
    val busy by controller.busy.collectAsState()

    var subTab by remember { mutableIntStateOf(0) } // 0 Portal, 1 Toppers, 2 Results, 3 PYQs, 4 Channels
    var showPreview by remember { mutableStateOf(false) }

    val sha1 = remember { WebPortalExporter.readSigningSha(context, "SHA-1") }
    val sha256 = remember { WebPortalExporter.readSigningSha(context, "SHA-256") }
    val assetJson = remember { WebPortalExporter.buildAssetLinksJson(context) }

    fun copy(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val labels = listOf("Portal & Export", "Toppers", "Results", "PYQs", "Channels")
                items(labels.size) { i ->
                    val lbl = labels[i]
                    val active = subTab == i
                    Box(
                        modifier = Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (active) ElectricCyan else ObsidianCard).clickable { subTab = i }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(lbl, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("1. Automatic Open-by-Default (rasrajasthan.com)", color = SaffronGold, fontWeight = FontWeight.Bold)
                        Text("Host assetlinks.json at https://rasrajasthan.com/.well-known/assetlinks.json so Android auto-verifies links for every user with zero manual permission prompts.", color = ObsidianTextSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { WebPortalExporter.shareTextFile(context, "assetlinks.json", assetJson, "application/json", "Export assetlinks.json") },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(4.dp)); Text("Export JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(onClick = { controller.checkDomainAssetLinks("rasrajasthan.com") }, enabled = !busy, modifier = Modifier.weight(1f).height(48.dp)) {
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
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("2. Companion Website & Privacy HTML", color = ElectricCyan, fontWeight = FontWeight.Bold)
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
                                        loadDataWithBaseURL("https://rasrajasthan.com", html, "text/html", "utf-8", null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, EmeraldNeon.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("3. Remove Play Protect Warning (Google Play)", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                        Text("No app code can turn off Play Protect for sideloaded APKs. Upload an .aab bundle to Google Play Console with Play App Signing, host privacy.html, and complete Data Safety — then warnings disappear permanently for every student.", color = ObsidianTextSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { copy("SHA-1", sha1) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy SHA-1", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { copy("SHA-256", sha256) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy SHA-256", fontSize = 11.sp)
                            }
                        }
                        var c1 by remember { mutableStateOf(false) }
                        var c2 by remember { mutableStateOf(false) }
                        var c3 by remember { mutableStateOf(false) }
                        CheckLine("Host privacy.html & index.html on rasrajasthan.com", c1) { c1 = it }
                        CheckLine("Upload /.well-known/assetlinks.json (HTTPS 200)", c2) { c2 = it }
                        CheckLine("Publish signed .aab to Google Play Console", c3) { c3 = it }
                    }
                }
            }
            1 -> {
                item {
                    var tTitle by remember { mutableStateOf("") }
                    var tName by remember { mutableStateOf("") }
                    var tRank by remember { mutableStateOf("RAS Rank 1") }
                    var tPaper by remember { mutableStateOf("GS-I") }
                    var tScore by remember { mutableStateOf("") }
                    var tPdf by remember { mutableStateOf("") }
                    var tTips by remember { mutableStateOf("") }
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Publish Topper Copy", color = CyberViolet, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = tTitle, onValueChange = { tTitle = it }, label = { Text("Copy Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = tName, onValueChange = { tName = it }, label = { Text("Topper Name") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = tRank, onValueChange = { tRank = it }, label = { Text("Rank") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = tPaper, onValueChange = { tPaper = it }, label = { Text("GS-I..IV") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = tScore, onValueChange = { tScore = it }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = tPdf, onValueChange = { tPdf = it }, label = { Text("PDF URL (Drive/Direct)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tTips, onValueChange = { tTips = it }, label = { Text("Key takeaways") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (tTitle.isNotBlank()) {
                                    controller.saveTopperCopy(TopperCopy(title = tTitle, topperName = tName, rankLabel = tRank, paper = tPaper, scoreLabel = tScore, pdfUrl = tPdf, tipsSummary = tTips))
                                    tTitle = ""; tPdf = ""; tTips = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish Copy", fontWeight = FontWeight.Bold) }
                    }
                }
                items(toppers, key = { it.id }) { c ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text("${c.topperName} • ${c.rankLabel} • ${c.paper}", color = ObsidianTextSecondary, fontSize = 11.sp)
                        }
                        IconButton(onClick = { controller.deleteTopperCopy(c.id) }) { Icon(Icons.Default.Delete, null, tint = RoseAlert) }
                    }
                }
            }
            2 -> {
                items(testimonials, key = { it.id }) { t ->
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${t.studentName} • ${t.rankOrExam} (${t.status})", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                        Text(t.quote, color = ObsidianTextSecondary, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { controller.setTestimonialStatus(t.id, "APPROVED") },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Icon(Icons.Default.CheckCircle, null, Modifier.size(16.dp)); Text("Approve") }
                            OutlinedButton(onClick = { controller.deleteTestimonial(t.id) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text("Delete", color = RoseAlert)
                            }
                        }
                    }
                }
            }
            3 -> {
                item {
                    var pTitle by remember { mutableStateOf("") }
                    var pYear by remember { mutableStateOf("2024") }
                    var pStage by remember { mutableStateOf("Prelims") }
                    var pMins by remember { mutableStateOf("180") }
                    var pUrl by remember { mutableStateOf("") }
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Publish RPSC PYQ Paper", color = SaffronGold, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = pTitle, onValueChange = { pTitle = it }, label = { Text("Paper Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = pYear, onValueChange = { pYear = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = pStage, onValueChange = { pStage = it }, label = { Text("Stage") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = pMins, onValueChange = { pMins = it.filter(Char::isDigit).take(3) }, label = { Text("Mins") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = pUrl, onValueChange = { pUrl = it }, label = { Text("PDF URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                if (pTitle.isNotBlank() && pUrl.isNotBlank()) {
                                    controller.savePyqPaper(PyqPaper(title = pTitle, year = pYear.toIntOrNull() ?: 2024, stage = pStage, durationMinutes = pMins.toIntOrNull() ?: 180, pdfUrl = pUrl))
                                    pTitle = ""; pUrl = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish PYQ Paper", fontWeight = FontWeight.Bold) }
                    }
                }
                items(pyqs, key = { it.id }) { p ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text("${p.year} • ${p.stage} • ${p.durationMinutes} min", color = ObsidianTextSecondary, fontSize = 11.sp)
                        }
                        IconButton(onClick = { controller.deletePyqPaper(p.id) }) { Icon(Icons.Default.Delete, null, tint = RoseAlert) }
                    }
                }
            }
            else -> {
                item {
                    var wa by remember(community.whatsappUrl) { mutableStateOf(community.whatsappUrl) }
                    var tg by remember(community.telegramUrl) { mutableStateOf(community.telegramUrl) }
                    var yt by remember(community.youtubeUrl) { mutableStateOf(community.youtubeUrl) }
                    var ig by remember(community.instagramUrl) { mutableStateOf(community.instagramUrl) }
                    var web by remember(community.websiteUrl) { mutableStateOf(community.websiteUrl) }
                    var ph by remember(community.helplinePhone) { mutableStateOf(community.helplinePhone) }
                    var em by remember(community.supportEmail) { mutableStateOf(community.supportEmail) }
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Official Community & Legal Links", color = EmeraldNeon, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = wa, onValueChange = { wa = it }, label = { Text("WhatsApp Channel / Group URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tg, onValueChange = { tg = it }, label = { Text("Telegram Channel URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = yt, onValueChange = { yt = it }, label = { Text("YouTube Channel URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ig, onValueChange = { ig = it }, label = { Text("Instagram URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = web, onValueChange = { web = it }, label = { Text("Website URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ph, onValueChange = { ph = it }, label = { Text("Helpline Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = em, onValueChange = { em = it }, label = { Text("Support / Privacy Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { controller.saveCommunityConfig(CommunityConfig(wa, tg, yt, ig, web, ph, em)) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Save Official Links", fontWeight = FontWeight.Bold) }
                    }
                }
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
