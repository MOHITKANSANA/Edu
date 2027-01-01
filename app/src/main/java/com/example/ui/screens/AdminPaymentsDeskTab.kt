package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.PaymentConfig
import com.example.data.cloud.PaymentOrder
import com.example.data.local.BatchEntity
import com.example.data.local.PdfResourceEntity
import com.example.data.local.TestSeriesEntity
import com.example.ui.theme.*
import com.example.util.WebPortalExporter
import com.example.viewmodel.UniversalPaymentController
import kotlinx.coroutines.launch

@Composable
fun AdminPaymentsDeskTab(
    controller: UniversalPaymentController?,
    batches: List<BatchEntity>,
    testSeriesList: List<TestSeriesEntity>,
    pdfs: List<PdfResourceEntity>
) {
    if (controller == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by controller.config.collectAsState()
    val orders by controller.orders.collectAsState()
    val busy by controller.busy.collectAsState()

    var subTab by remember { mutableIntStateOf(0) } // 0 Approvals, 1 UPI & Prices
    var previewShot by remember { mutableStateOf<String?>(null) }

    var upiId by remember(config.upiId) { mutableStateOf(config.upiId) }
    var payeeName by remember(config.payeeName) { mutableStateOf(config.payeeName) }
    var supportNote by remember(config.supportNote) { mutableStateOf(config.supportNote) }
    var qrDataUrl by remember(config.upiQrDataUrl) { mutableStateOf(config.upiQrDataUrl) }
    val priceInputs = remember(config.pricesJson) {
        mutableStateMapOf<String, String>().apply {
            config.pricesMap().forEach { (k, v) -> put(k, v.toString()) }
        }
    }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            qrDataUrl = WebPortalExporter.compressImageToDataUrl(context, uri, 360, 78)
        }
    }

    val pendingCount = orders.count { it.status == "PENDING" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "Approvals ($pendingCount)",
                    "UPI & Pricing"
                )
                tabs.forEachIndexed { idx, label ->
                    val active = subTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SaffronGold else ObsidianCard)
                            .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable { subTab = idx }
                            .testTag("admin_pay_subtab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            if (orders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                            Text("Abhi koi payment screenshot nahi aaya hai.", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text("UPI & Pricing tab me prices set karein (0 = FREE).", color = ObsidianTextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    PaymentOrderApprovalCard(
                        order = order,
                        busy = busy,
                        onZoomShot = { previewShot = order.screenshotDataUrl },
                        onCall = {
                            if (order.studentMobile.isNotBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.studentMobile}")))
                                }
                            }
                        },
                        onApprove = { note -> controller.reviewOrder(order, "APPROVED", note) },
                        onReject = { note -> controller.reviewOrder(order, "REJECTED", note) }
                    )
                }
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Global UPI QR & Payment Gateway Config", color = ElectricCyan, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Global UPI ID (e.g. yourname@okicici)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_global_upi_input")
                    )
                    OutlinedTextField(
                        value = payeeName,
                        onValueChange = { payeeName = it },
                        label = { Text("Payee / Coaching Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supportNote,
                        onValueChange = { supportNote = it },
                        label = { Text("Student Payment Instruction") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (qrDataUrl.isBlank()) "Upload UPI QR Photo" else "Change QR Photo", fontSize = 12.sp)
                        }
                        val qrBmp = remember(qrDataUrl) { WebPortalExporter.decodeDataUrlBitmap(qrDataUrl) }
                        if (qrBmp != null) {
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = "Global QR Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SaffronGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            "Instant Auto-Approval Tip (Future): Direct APK / website ke liye Razorpay, Cashfree ya PhonePe PG webhook se turant auto-approval deta hai (KYC ke baad). Abhi UPI QR + Screenshot 0% fee ke saath live hai!",
                            color = WarmGold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Button(
                        onClick = {
                            val encoded = PaymentConfig.encodePricesMap(
                                priceInputs.mapValues { it.value.toIntOrNull() ?: 0 }
                            )
                            controller.savePaymentConfig(
                                PaymentConfig(
                                    upiId = upiId.trim(),
                                    payeeName = payeeName.trim(),
                                    upiQrDataUrl = qrDataUrl,
                                    supportNote = supportNote.trim(),
                                    pricesJson = encoded
                                )
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_payment_cfg_btn")
                    ) {
                        Text("Save UPI & All Item Prices", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            item {
                Text("Courses / Batches Pricing (0 = FREE)", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            }
            items(batches, key = { "price_b_${it.id}" }) { b ->
                val key = PaymentConfig.keyForBatch(b.cloudId, b.id)
                PriceEditorRow(
                    title = b.title,
                    subtitle = b.targetExam,
                    value = priceInputs[key].orEmpty(),
                    onValueChange = { priceInputs[key] = it.filter(Char::isDigit) }
                )
            }

            item {
                Text("Test Series Pricing (0 = FREE)", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            }
            items(testSeriesList, key = { "price_s_${it.id}" }) { s ->
                val key = PaymentConfig.keyForSeries(s.cloudId, s.id)
                PriceEditorRow(
                    title = s.title,
                    subtitle = s.examTag,
                    value = priceInputs[key].orEmpty(),
                    onValueChange = { priceInputs[key] = it.filter(Char::isDigit) }
                )
            }

            item {
                Text("Library PDF Notes Pricing (0 = FREE)", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            }
            items(pdfs, key = { "price_p_${it.id}" }) { p ->
                val key = PaymentConfig.keyForPdf(p.id, p.title)
                PriceEditorRow(
                    title = p.title,
                    subtitle = "${p.subject} • ${p.pages} Pages",
                    value = priceInputs[key].orEmpty(),
                    onValueChange = { priceInputs[key] = it.filter(Char::isDigit) }
                )
            }
        }
    }

    previewShot?.let { dataUrl ->
        val bmp = remember(dataUrl) { WebPortalExporter.decodeDataUrlBitmap(dataUrl) }
        AlertDialog(
            onDismissRequest = { previewShot = null },
            title = { Text("Payment Screenshot", fontWeight = FontWeight.Bold) },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Full payment screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("Unable to decode screenshot.")
                }
            },
            confirmButton = { Button(onClick = { previewShot = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun PriceEditorRow(
    title: String,
    subtitle: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = ObsidianTextSecondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("₹") },
            placeholder = { Text("0") },
            singleLine = true,
            modifier = Modifier.width(102.dp)
        )
    }
}

@Composable
private fun PaymentOrderApprovalCard(
    order: PaymentOrder,
    busy: Boolean,
    onZoomShot: () -> Unit,
    onCall: () -> Unit,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    var note by remember(order.id, order.adminNote) { mutableStateOf(order.adminNote) }
    val shotBmp = remember(order.screenshotDataUrl) { WebPortalExporter.decodeDataUrlBitmap(order.screenshotDataUrl) }
    val statusColor = when (order.status) {
        "APPROVED" -> EmeraldNeon
        "REJECTED" -> RoseAlert
        else -> SaffronGold
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${order.studentName} • ₹${order.amountInr}", color = ObsidianTextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text("${order.itemType}: ${order.itemTitle}", color = ElectricCyan, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (order.utrRef.isNotBlank()) {
                    Text("UTR: ${order.utrRef}", color = WarmGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Text("Status: ${order.status}", color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (order.studentMobile.isNotBlank()) {
                IconButton(onClick = onCall) {
                    Icon(Icons.Default.Call, contentDescription = "Call Student", tint = ElectricCyan)
                }
            }
        }

        if (shotBmp != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onZoomShot)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        bitmap = shotBmp.asImageBitmap(),
                        contentDescription = "Payment screenshot thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Screenshot Attached", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Tap to inspect full size", color = ObsidianTextSecondary, fontSize = 11.sp)
                    }
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom Screenshot", tint = SaffronGold)
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Admin note / rejection reason") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onApprove(note) },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Approve & Unlock", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
            OutlinedButton(
                onClick = { onReject(note) },
                enabled = !busy,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Reject", color = RoseAlert, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }
    }
}
