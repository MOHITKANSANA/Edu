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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CouponCode
import com.example.data.cloud.FeeReceipt
import com.example.data.cloud.SupportTicket
import com.example.data.cloud.TimetableSlot
import com.example.data.local.BatchEntity
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.util.ProShareBitmapRenderer
import java.io.File

@Composable
fun LiveTimetableScreen(
    slots: List<TimetableSlot>,
    savedReminderIds: Set<String>,
    onToggleReminder: (TimetableSlot) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var dayFilter by remember { mutableIntStateOf(0) } // 0 = All, 1..7 Mon..Sun
    val days = listOf("All", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val filtered = remember(slots, dayFilter) {
        if (dayFilter == 0) slots else slots.filter { it.dayOfWeek == dayFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Live Class Timetable", "${slots.size} weekly classes", onBack)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(days.size) { idx ->
                val active = dayFilter == idx
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) ElectricCyan else ObsidianCard)
                        .clickable { dayFilter = idx }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        days[idx],
                        color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No live classes scheduled here yet. Admin can publish classes in Admin Panel → Timetable.", color = ObsidianTextSecondary)
                    }
                }
            } else {
                items(filtered, key = { it.id }) { slot ->
                    val reminded = slot.id in savedReminderIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.dp, if (reminded) SaffronGold.copy(alpha = 0.5f) else ObsidianBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${slot.dayLabel()} • ${slot.startTimeLabel}", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(slot.title, color = ObsidianTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${slot.subject} • ${slot.teacher.ifBlank { "Faculty" }}", color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                        if (slot.joinUrl.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(slot.joinUrl)))
                                    }
                                }
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = "Open class link", tint = EmeraldNeon)
                            }
                        }
                        IconButton(onClick = { onToggleReminder(slot) }) {
                            Icon(
                                if (reminded) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                contentDescription = "Toggle class reminder",
                                tint = if (reminded) SaffronGold else ObsidianTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeesReceiptsScreen(
    studentName: String,
    batches: List<BatchEntity>,
    coupons: List<CouponCode>,
    receipts: List<FeeReceipt>,
    busy: Boolean,
    onSubmitReceipt: (String, String, String, Int, String, String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()) }
    var feeAmountStr by remember { mutableStateOf("") }
    var couponStr by remember { mutableStateOf("") }
    var paymentRef by remember { mutableStateOf("") }

    val baseInr = feeAmountStr.toIntOrNull() ?: 0
    val matchedCoupon = coupons.firstOrNull { it.active && it.code.equals(couponStr.trim(), ignoreCase = true) }
    val discount = matchedCoupon?.computeDiscount(baseInr) ?: 0
    val finalAmount = (baseInr - discount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Fees, Coupons & Receipts", "Verified digital coaching ledger", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Submit UPI / Offline Fee Reference", color = SaffronGold, fontWeight = FontWeight.Bold)
                    if (batches.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(batches, key = { it.id }) { b ->
                                val active = selectedBatch?.id == b.id
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) EmeraldNeon else Color(0xFF0F172A))
                                        .clickable { selectedBatch = b }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        b.title.take(18),
                                        color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = feeAmountStr,
                            onValueChange = { feeAmountStr = it.filter(Char::isDigit).take(6) },
                            label = { Text("Fee Amount (₹)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("fee_amount_input")
                        )
                        OutlinedTextField(
                            value = couponStr,
                            onValueChange = { couponStr = it.uppercase().take(20) },
                            label = { Text("Coupon Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("fee_coupon_input")
                        )
                    }
                    if (matchedCoupon != null) {
                        Text(
                            "Coupon ${matchedCoupon.code} applied: -₹$discount (${matchedCoupon.note.ifBlank { "Scholarship" }})",
                            color = EmeraldNeon,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (coupons.isNotEmpty()) {
                        Text("Active codes: ${coupons.take(3).joinToString(", ") { it.code }}", color = ObsidianTextSecondary, fontSize = 11.sp)
                    }
                    OutlinedTextField(
                        value = paymentRef,
                        onValueChange = { paymentRef = it.take(80) },
                        label = { Text("UPI UTR / Offline Receipt Ref ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("fee_ref_input")
                    )
                    Button(
                        onClick = {
                            if (baseInr <= 0) {
                                onToast("Enter a valid fee amount in ₹")
                                return@Button
                            }
                            if (paymentRef.isBlank()) {
                                onToast("Enter your UPI / Bank reference ID")
                                return@Button
                            }
                            onSubmitReceipt(
                                studentName,
                                selectedBatch?.cloudId?.ifBlank { selectedBatch?.id?.toString().orEmpty() } ?: "general",
                                selectedBatch?.title ?: "RAS Coaching Batch",
                                baseInr,
                                couponStr,
                                paymentRef
                            )
                            feeAmountStr = ""
                            couponStr = ""
                            paymentRef = ""
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fee_submit_button")
                    ) {
                        Text(if (busy) "Submitting..." else "Submit Fee (Net ₹$finalAmount)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (receipts.isNotEmpty()) {
                item {
                    Text("My Submitted Receipts", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                }
                items(receipts, key = { it.id }) { r ->
                    val statusColor = when (r.status) {
                        "VERIFIED" -> EmeraldNeon
                        "REJECTED" -> RoseAlert
                        else -> SaffronGold
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(r.batchTitle, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text(r.status, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("Ref: ${r.paymentRef} • Paid ₹${r.finalAmountInr}" + (if (r.discountInr > 0) " (Saved ₹${r.discountInr})" else ""), color = ObsidianTextSecondary, fontSize = 12.sp)
                        if (r.receiptNumber.isNotBlank()) {
                            Text("Receipt #: ${r.receiptNumber}", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (r.adminNote.isNotBlank()) {
                            Text("Admin: ${r.adminNote}", color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { ProShareBitmapRenderer.shareFeeReceiptPng(context, r) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share receipt")
                            Spacer(Modifier.width(6.dp))
                            Text("Share Receipt PNG")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineLibraryScreen(
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val pdfFiles = remember(refreshTick) {
        File(context.cacheDir, "pdf_cache").listFiles()?.filter { it.isFile && it.name.endsWith(".pdf") }.orEmpty()
    }
    val inkFiles = remember(refreshTick) {
        File(context.filesDir, "ink_notes").listFiles()?.filter { it.isFile && it.name.endsWith(".json") }.orEmpty()
    }
    val pdfBytes = pdfFiles.sumOf { it.length() }
    val inkBytes = inkFiles.sumOf { it.length() }

    fun fmtKb(b: Long): String = when {
        b >= 1024 * 1024 -> "%.1f MB".format(b / (1024f * 1024f))
        b >= 1024 -> "${b / 1024} KB"
        else -> "$b B"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Offline Library", "Storage & saved notes manager", onBack)

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp)
                ) {
                    Text("Cached PDFs", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${pdfFiles.size} files", color = ObsidianTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(fmtKb(pdfBytes), color = ObsidianTextSecondary, fontSize = 12.sp)
                }
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(ObsidianCard).border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp)
                ) {
                    Text("Saved Ink Notes", color = EmeraldNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${inkFiles.size} notes", color = ObsidianTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(fmtKb(inkBytes), color = ObsidianTextSecondary, fontSize = 12.sp)
                }
            }

            Button(
                onClick = {
                    val deleted = pdfFiles.count { it.delete() }
                    refreshTick++
                    onToast("Cleared $deleted cached PDFs. Your handwritten ink notes are 100% safe!")
                },
                enabled = pdfFiles.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = RoseAlert, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("offline_clear_pdf_cache")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = "Clear PDF cache")
                Spacer(Modifier.width(8.dp))
                Text("Clear PDF Cache Only (Keep Ink Notes)", fontWeight = FontWeight.Bold)
            }

            Text("Cached files are downloaded automatically when you open PDFs in classes or notes. Ink highlights live safely in private app storage.", color = ObsidianTextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun SupportDeskScreen(
    studentName: String,
    tickets: List<SupportTicket>,
    busy: Boolean,
    onSubmitTicket: (String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val categories = listOf("Course & Video", "Notes & PDF", "Fees & Batch", "Technical Bug", "Feedback")
    var category by remember { mutableStateOf(categories.first()) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Support Desk", "Raise a ticket & track Admin replies", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Text("New Support Ticket", color = SaffronGold, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            val active = category == cat
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) SaffronGold else Color(0xFF0F172A))
                                    .clickable { category = cat }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cat, color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it.take(120) },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(1500) },
                        label = { Text("Describe your issue or feedback") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("support_message_input")
                    )
                    Button(
                        onClick = {
                            if (subject.isNotBlank() && message.isNotBlank()) {
                                onSubmitTicket(studentName, category, subject, message)
                                subject = ""
                                message = ""
                            }
                        },
                        enabled = !busy && subject.isNotBlank() && message.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("support_submit_button")
                    ) {
                        Text(if (busy) "Sending..." else "Submit Support Ticket", fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(tickets, key = { it.id }) { t ->
                val color = when (t.status) {
                    "RESOLVED" -> EmeraldNeon
                    "IN_PROGRESS" -> ElectricCyan
                    else -> SaffronGold
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianCard)
                        .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.category, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(t.status, color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(t.subject, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    Text(t.message, color = ObsidianTextSecondary, fontSize = 12.sp)
                    if (t.adminReply.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldNeon.copy(alpha = 0.12f))
                                .padding(10.dp)
                        ) {
                            Text("Admin Reply: ${t.adminReply}", color = EmeraldNeon, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
