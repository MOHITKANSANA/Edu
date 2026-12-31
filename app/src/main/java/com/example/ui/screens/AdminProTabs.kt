package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CloudUserProfile
import com.example.data.cloud.CouponCode
import com.example.data.cloud.TimetableSlot
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.viewmodel.ProServicesController

@Composable
fun AdminAnalyticsTab(
    cloudUsers: List<CloudUserProfile>,
    controller: ProServicesController?
) {
    val receipts = controller?.feeReceipts?.collectAsState()?.value.orEmpty()
    val tickets = controller?.supportTickets?.collectAsState()?.value.orEmpty()
    val leaderboard = controller?.leaderboard?.collectAsState()?.value.orEmpty()

    val verifiedCount = receipts.count { it.status == "VERIFIED" }
    val pendingCount = receipts.count { it.status == "PENDING" }
    val rejectedCount = receipts.count { it.status == "REJECTED" }
    val totalVerifiedInr = receipts.filter { it.status == "VERIFIED" }.sumOf { it.finalAmountInr }

    val openTickets = tickets.count { it.status == "OPEN" }
    val inProgTickets = tickets.count { it.status == "IN_PROGRESS" }
    val resolvedTickets = tickets.count { it.status == "RESOLVED" }

    val examDist = remember(cloudUsers, leaderboard) {
        val src = if (cloudUsers.isNotEmpty()) cloudUsers.map { it.selectedExamId }
        else leaderboard.map { it.selectedExamId }
        src.groupBy { it.ifBlank { "ras" }.uppercase() }
            .mapValues { it.value.size }
            .entries.sortedByDescending { it.value }
            .take(5)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(Modifier.weight(1f), "Students", "${cloudUsers.size.coerceAtLeast(leaderboard.size)}", ElectricCyan)
                MetricTile(Modifier.weight(1f), "Verified ₹", "₹$totalVerifiedInr", EmeraldNeon)
                MetricTile(Modifier.weight(1f), "Open Tkts", "$openTickets", SaffronGold)
            }
        }

        // Student Growth Trend Line Chart (native Compose Canvas)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("Student Activity & XP Trend", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                Text("Live leaderboard engagement curve", color = ObsidianTextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                val points = remember(leaderboard) {
                    val sorted = leaderboard.sortedByDescending { it.xpPoints }.take(7).map { it.xpPoints.toFloat() }
                    if (sorted.size >= 2) sorted.reversed() else listOf(10f, 25f, 40f, 55f, 80f)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    val path = Path()
                    val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
                    points.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - ((v / maxVal) * (size.height - 16f)) - 8f
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = ElectricCyan, radius = 6f, center = Offset(x, y))
                    }
                    drawPath(
                        path = path,
                        color = ElectricCyan,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Exam Stream Distribution Bar Chart
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Exam Stream Distribution", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                if (examDist.isEmpty()) {
                    Text("No student profiles synced yet.", color = ObsidianTextSecondary, fontSize = 12.sp)
                } else {
                    val maxBar = (examDist.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
                    examDist.forEach { (exam, count) ->
                        val frac = count.toFloat() / maxBar.toFloat()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(exam, color = ObsidianTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("$count", color = SaffronGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                                drawRect(color = Color(0xFF0F172A), size = size)
                                drawRect(color = SaffronGold, size = Size(size.width * frac, size.height))
                            }
                        }
                    }
                }
            }
        }

        // Fee Receipts Donut Chart
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val total = (verifiedCount + pendingCount + rejectedCount).coerceAtLeast(1).toFloat()
                Canvas(modifier = Modifier.size(104.dp)) {
                    val stroke = Stroke(width = 22f)
                    var start = -90f
                    val vSweep = (verifiedCount / total) * 360f
                    val pSweep = (pendingCount / total) * 360f
                    val rSweep = (rejectedCount / total) * 360f
                    if (verifiedCount + pendingCount + rejectedCount == 0) {
                        drawArc(color = Color(0xFF334155), startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                    } else {
                        drawArc(color = EmeraldNeon, startAngle = start, sweepAngle = vSweep, useCenter = false, style = stroke); start += vSweep
                        drawArc(color = SaffronGold, startAngle = start, sweepAngle = pSweep, useCenter = false, style = stroke); start += pSweep
                        drawArc(color = RoseAlert, startAngle = start, sweepAngle = rSweep, useCenter = false, style = stroke)
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Fee Ledger Breakdown", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text("Verified: $verifiedCount", color = EmeraldNeon, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Pending: $pendingCount", color = SaffronGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Rejected: $rejectedCount", color = RoseAlert, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Ticket Status Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(Modifier.weight(1f), "Open", "$openTickets", SaffronGold)
                MetricTile(Modifier.weight(1f), "In Progress", "$inProgTickets", ElectricCyan)
                MetricTile(Modifier.weight(1f), "Resolved", "$resolvedTickets", EmeraldNeon)
            }
        }
    }
}

@Composable
private fun MetricTile(modifier: Modifier, label: String, value: String, color: Color) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = ObsidianTextSecondary, fontSize = 11.sp)
    }
}

@Composable
fun AdminTimetableTab(controller: ProServicesController?) {
    if (controller == null) return
    val slots by controller.timetable.collectAsState()
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("07:00 PM") }
    var joinUrl by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableIntStateOf(1) }
    val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Publish Live Class Slot", color = SaffronGold, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(7) { idx ->
                        val active = dayOfWeek == idx + 1
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ElectricCyan else Color(0xFF0F172A))
                                .clickable { dayOfWeek = idx + 1 }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(dayNames[idx], color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Class Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Faculty Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = joinUrl, onValueChange = { joinUrl = it }, label = { Text("Optional YouTube / Live Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            controller.saveTimetableSlot(
                                TimetableSlot(
                                    title = title,
                                    subject = subject.ifBlank { "RAS GS" },
                                    teacher = teacher,
                                    dayOfWeek = dayOfWeek,
                                    startTimeLabel = timeLabel,
                                    joinUrl = joinUrl,
                                    published = true
                                )
                            )
                            title = ""; subject = ""; joinUrl = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Publish Class", fontWeight = FontWeight.Bold)
                }
            }
        }
        items(slots, key = { it.id }) { s ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${s.dayLabel()} • ${s.startTimeLabel}", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(s.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text("${s.subject} • ${s.teacher}", color = ObsidianTextSecondary, fontSize = 12.sp)
                }
                IconButton(onClick = { controller.deleteTimetableSlot(s.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete class slot", tint = RoseAlert)
                }
            }
        }
    }
}

@Composable
fun AdminFeesCouponsTab(controller: ProServicesController?) {
    if (controller == null) return
    val coupons by controller.coupons.collectAsState()
    val receipts by controller.feeReceipts.collectAsState()

    var code by remember { mutableStateOf("") }
    var pct by remember { mutableStateOf("") }
    var flat by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Create Scholarship / Discount Coupon", color = CyberViolet, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase().take(20) }, label = { Text("Code (e.g. RAS50)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pct, onValueChange = { pct = it.filter(Char::isDigit).take(3) }, label = { Text("% Off") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = flat, onValueChange = { flat = it.filter(Char::isDigit).take(6) }, label = { Text("Flat ₹ Off") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = note, onValueChange = { note = it.take(120) }, label = { Text("Note (e.g. Independence Offer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (code.length >= 2) {
                            controller.saveCoupon(
                                CouponCode(
                                    code = code,
                                    discountPercent = pct.toIntOrNull() ?: 0,
                                    flatDiscountInr = flat.toIntOrNull() ?: 0,
                                    note = note,
                                    active = true
                                )
                            )
                            code = ""; pct = ""; flat = ""; note = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Coupon Code", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(coupons, key = { it.code }) { c ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(c.code, color = SaffronGold, fontWeight = FontWeight.ExtraBold)
                    Text("${c.discountPercent}% off + ₹${c.flatDiscountInr} • ${c.note}", color = ObsidianTextSecondary, fontSize = 12.sp)
                }
                Switch(checked = c.active, onCheckedChange = { controller.saveCoupon(c.copy(active = it)) })
                IconButton(onClick = { controller.deleteCoupon(c.code) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete coupon", tint = RoseAlert)
                }
            }
        }

        item {
            Text("Pending & Verified Student Fee Receipts (${receipts.size})", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
        }

        items(receipts, key = { it.id }) { r ->
            var adminNote by remember(r.id, r.adminNote) { mutableStateOf(r.adminNote) }
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${r.studentName} • ₹${r.finalAmountInr}", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text(r.status, color = if (r.status == "VERIFIED") EmeraldNeon else if (r.status == "REJECTED") RoseAlert else SaffronGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("${r.batchTitle} • Ref: ${r.paymentRef}", color = ObsidianTextSecondary, fontSize = 12.sp)
                OutlinedTextField(value = adminNote, onValueChange = { adminNote = it }, label = { Text("Admin note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { controller.reviewFeeReceipt(r.id, "VERIFIED", r.receiptNumber, adminNote) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Verify & Receipt", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { controller.reviewFeeReceipt(r.id, "REJECTED", r.receiptNumber, adminNote) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Reject", color = RoseAlert) }
                }
            }
        }
    }
}

@Composable
fun AdminSupportTicketsTab(controller: ProServicesController?) {
    if (controller == null) return
    val tickets by controller.supportTickets.collectAsState()
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(tickets, filter) {
        if (filter == "ALL") tickets else tickets.filter { it.status == filter }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "OPEN", "IN_PROGRESS", "RESOLVED").forEach { st ->
                    val active = filter == st
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SaffronGold else ObsidianCard)
                            .clickable { filter = st }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(st.replace("_", " "), color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { t ->
            var reply by remember(t.id, t.adminReply) { mutableStateOf(t.adminReply) }
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${t.studentName} • ${t.category}", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(t.status, color = if (t.status == "RESOLVED") EmeraldNeon else SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(t.subject, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                Text(t.message, color = ObsidianTextSecondary, fontSize = 12.sp)
                OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { controller.replySupportTicket(t.id, "IN_PROGRESS", reply) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("In Progress") }
                    Button(
                        onClick = { controller.replySupportTicket(t.id, "RESOLVED", reply) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Resolve", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
