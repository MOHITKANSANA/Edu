package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.cloud.PaymentConfig
import com.example.data.cloud.PaymentOrder
import com.example.data.cloud.PaymentRequest
import com.example.ui.theme.*
import com.example.util.WebPortalExporter
import kotlinx.coroutines.launch

/**
 * Safely launches any installed UPI app (PhonePe / GPay / Paytm / BHIM) using a standard upi://pay intent.
 */
fun launchUpiPayIntent(
    context: Context,
    upiId: String,
    payeeName: String,
    amountInr: Int,
    note: String,
    onError: (String) -> Unit
) {
    if (upiId.isBlank()) {
        onError("Admin ne abhi UPI ID set nahi ki hai.")
        return
    }
    val uri = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId.trim())
        .appendQueryParameter("pn", payeeName.trim().ifBlank { "Super RAS Rajasthan" })
        .appendQueryParameter("tn", note.trim().take(60))
        .appendQueryParameter("am", amountInr.toString())
        .appendQueryParameter("cu", "INR")
        .build()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Pay ₹$amountInr via UPI App"))
    }.onFailure {
        onError("Koi UPI app (PhonePe/GPay/Paytm) nahi mila — QR scan karke pay karein.")
    }
}

@Composable
fun UniversalPaymentDialog(
    request: PaymentRequest,
    config: PaymentConfig,
    existingOrder: PaymentOrder?,
    busy: Boolean,
    onSubmitPayment: (utrRef: String, screenshotDataUrl: String) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var utrRef by remember { mutableStateOf("") }
    var screenshotDataUrl by remember { mutableStateOf("") }

    val shotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            screenshotDataUrl = WebPortalExporter.compressImageToDataUrl(context, uri, 380, 70)
            onToast("Payment screenshot attached!")
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianCard,
            border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Secure UPI Payment",
                            color = SaffronGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                        Text(
                            request.itemTitle,
                            color = ObsidianTextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ObsidianTextSecondary)
                    }
                }

                // Price Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Payable Amount (${request.itemType})", color = ObsidianTextSecondary, fontSize = 12.sp)
                        Text("₹${request.amountInr}", color = EmeraldNeon, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                }

                // Existing order status banner
                if (existingOrder != null) {
                    val statusColor = when (existingOrder.status) {
                        "APPROVED" -> EmeraldNeon
                        "REJECTED" -> RoseAlert
                        else -> SaffronGold
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                when (existingOrder.status) {
                                    "APPROVED" -> "✅ Payment Approved! Access Unlocked"
                                    "REJECTED" -> "❌ Payment Rejected — Re-upload Screenshot"
                                    else -> "⏳ Verification Pending (Admin Review)"
                                },
                                color = statusColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            if (existingOrder.utrRef.isNotBlank()) {
                                Text("UTR: ${existingOrder.utrRef}", color = ObsidianTextPrimary, fontSize = 11.5.sp)
                            }
                            if (existingOrder.adminNote.isNotBlank()) {
                                Text("Admin Note: ${existingOrder.adminNote}", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                val canSubmit = existingOrder == null || existingOrder.status == "REJECTED"
                if (canSubmit) {
                    val qrBmp = remember(config.upiQrDataUrl) {
                        WebPortalExporter.decodeDataUrlBitmap(config.upiQrDataUrl)
                    }
                    if (qrBmp != null) {
                        Image(
                            bitmap = qrBmp.asImageBitmap(),
                            contentDescription = "Admin UPI QR Code",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    } else if (config.upiId.isBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoseAlert.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Admin ne abhi global UPI ID / QR upload nahi kiya hai. Kripya Admin Payments tab me UPI ID & QR set karein.",
                                color = RoseAlert,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (config.upiId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("UPI ID (${config.payeeName})", color = ObsidianTextSecondary, fontSize = 10.sp)
                                    Text(config.upiId, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                IconButton(onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("UPI ID", config.upiId))
                                    onToast("UPI ID copied!")
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", tint = ElectricCyan)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                launchUpiPayIntent(
                                    context = context,
                                    upiId = config.upiId,
                                    payeeName = config.payeeName,
                                    amountInr = request.amountInr,
                                    note = request.itemTitle,
                                    onError = onToast
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF06131F)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pay_via_upi_app_btn")
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pay ₹${request.amountInr} via UPI App", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Text(
                        config.supportNote,
                        color = ObsidianTextSecondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = utrRef,
                        onValueChange = { utrRef = it },
                        label = { Text("UTR / Transaction ID (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_utr_input")
                    )

                    OutlinedButton(
                        onClick = { shotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("payment_screenshot_picker_btn")
                    ) {
                        Icon(
                            if (screenshotDataUrl.isBlank()) Icons.Default.UploadFile else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (screenshotDataUrl.isBlank()) SaffronGold else EmeraldNeon
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (screenshotDataUrl.isBlank()) "Payment Screenshot Upload Karein *" else "✅ Screenshot Attached (Change)",
                            color = if (screenshotDataUrl.isBlank()) ObsidianTextPrimary else EmeraldNeon,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }

                    val shotBmp = remember(screenshotDataUrl) { WebPortalExporter.decodeDataUrlBitmap(screenshotDataUrl) }
                    if (shotBmp != null) {
                        Image(
                            bitmap = shotBmp.asImageBitmap(),
                            contentDescription = "Selected payment screenshot preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    Button(
                        onClick = {
                            if (screenshotDataUrl.isBlank()) {
                                onToast("Kripya pehle payment ka screenshot upload karein.")
                                return@Button
                            }
                            onSubmitPayment(utrRef, screenshotDataUrl)
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("payment_submit_btn")
                    ) {
                        Text(
                            if (busy) "Submitting..." else "Submit Payment Proof",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("OK / Close", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
