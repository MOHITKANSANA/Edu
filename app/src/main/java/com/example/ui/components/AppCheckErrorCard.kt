package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.getAppCheckDebugToken
import com.example.core.readAppSigningSha1
import com.example.core.readAppSigningSha256
import com.example.ui.theme.*
import com.google.firebase.appcheck.FirebaseAppCheck

private const val FIREBASE_APPCHECK_URL =
    "https://console.firebase.google.com/project/gen-lang-client-0643892220/appcheck/apps"

@Composable
fun AiErrorBannerCard(
    message: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalSuperEduColors.current
    val isAppCheck = remember(message) {
        message.contains("app check", ignoreCase = true) ||
            message.contains("appcheck", ignoreCase = true) ||
            message.contains("attestation", ignoreCase = true) ||
            message.contains("recaptcha", ignoreCase = true) ||
            message.contains("403", ignoreCase = true) ||
            message.contains("401", ignoreCase = true)
    }
    val debugToken = remember(isAppCheck) {
        if (BuildConfig.DEBUG && isAppCheck) getAppCheckDebugToken(context) else null
    }
    val releaseSha1 = remember(isAppCheck) {
        if (!BuildConfig.DEBUG && isAppCheck) readAppSigningSha1(context) else null
    }
    val releaseSha256 = remember(isAppCheck) {
        if (!BuildConfig.DEBUG && isAppCheck) readAppSigningSha256(context) else null
    }
    var copied by remember { mutableStateOf(false) }
    var copiedSha256 by remember { mutableStateOf(false) }
    var liveDiagStatus by remember { mutableStateOf<String?>(null) }
    var testingToken by remember { mutableStateOf(false) }

    GlassCard(
        cornerRadius = 18.dp,
        borderColor = if (isAppCheck) SaffronGold else RoseAlert,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (isAppCheck) Icons.Filled.Key else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = if (isAppCheck) SaffronGold else RoseAlert
                )
                Text(
                    text = when {
                        isAppCheck && BuildConfig.DEBUG -> "Debug AI Setup: Add Token"
                        isAppCheck -> "Release AI App Check Issue"
                        else -> "Smart AI Request Failed"
                    },
                    color = if (isAppCheck) SaffronGold else RoseAlert,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
            }

            if (isAppCheck && BuildConfig.DEBUG) {
                Text(
                    "Debug APK par Smart AI chalane ke liye neeche ka token copy karein → Firebase Console → App Check → Apps → (⋮) Manage debug tokens → Add debug token me paste karke Save karein, phir app restart karein.",
                    fontFamily = DevanagariFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!debugToken.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = debugToken,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(debugToken))
                                copied = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copied) EmeraldNeon else SaffronGold,
                                contentColor = Color(0xFF1A1000)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("copy_appcheck_token_btn")
                        ) {
                            Icon(
                                if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Debug Token",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (copied) "Copied!" else "Copy Token",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(FIREBASE_APPCHECK_URL))
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("open_firebase_appcheck_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open Firebase Console",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Console", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        "Token abhi generate nahi hua. Ek baar active internet ke saath AI button dabayein, ya Release APK use karein.",
                        fontFamily = DevanagariFontFamily,
                        fontSize = 12.sp,
                        color = ext.subtleText
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(FIREBASE_APPCHECK_URL))
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Firebase Console",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Firebase App Check Console", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isAppCheck) {
                Text(
                    "Google Login sirf SHA-1 se chalta hai, par Release APK me Smart AI Firebase App Check (reCAPTCHA Enterprise + SHA-256) se verify hota hai.\n1) Firebase Console → Project Settings me neeche wale SHA-1 & SHA-256 dono add karein.\n2) Firebase Console → App Check → Apps → com.aistudio.superedu.kxrvmq me reCAPTCHA Enterprise active check karein.\n3) Google Cloud Console → reCAPTCHA Enterprise key (Android package: com.aistudio.superedu.kxrvmq) me yahi app signature verify karein.\n4) Phone me Internet + updated Google Play Services active rakhein.",
                    fontFamily = DevanagariFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!releaseSha1.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Release SHA-1:\n$releaseSha1",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!releaseSha256.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Release SHA-256 (App Check):\n$releaseSha256",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldNeon,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!releaseSha1.isNullOrBlank()) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(releaseSha1))
                                copied = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copied) EmeraldNeon else SaffronGold,
                                contentColor = Color(0xFF1A1000)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_release_sha1_btn")
                        ) {
                            Icon(
                                if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Release SHA-1",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (copied) "Copied!" else "Copy SHA-1", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                    if (!releaseSha256.isNullOrBlank()) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(releaseSha256))
                                copiedSha256 = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copiedSha256) SaffronGold else EmeraldNeon,
                                contentColor = Color(0xFF052E16)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_release_sha256_btn")
                        ) {
                            Icon(
                                if (copiedSha256) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Release SHA-256",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (copiedSha256) "Copied!" else "Copy SHA-256", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        testingToken = true
                        liveDiagStatus = "Checking live App Check token..."
                        FirebaseAppCheck.getInstance().getAppCheckToken(true)
                            .addOnSuccessListener { result ->
                                testingToken = false
                                liveDiagStatus = if (result.token.isNotBlank()) {
                                    "✓ Token mil gaya (${result.token.take(12)}...). Agar AI abhi bhi fail ho, to Firebase Console → App Check → APIs → Firebase AI Logic → Enforce / reCAPTCHA Enterprise key match check karein."
                                } else {
                                    "⚠ Blank token mila. App Check provider verify karein."
                                }
                            }
                            .addOnFailureListener { err ->
                                testingToken = false
                                liveDiagStatus = "✗ Live Error: ${err.javaClass.simpleName}: ${err.message}"
                            }
                    },
                    enabled = !testingToken,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("recheck_appcheck_btn")
                ) {
                    Text(
                        if (testingToken) "Testing Token..." else "Test App Check Token Live",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan
                    )
                }

                liveDiagStatus?.let { diag ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = diag,
                            fontSize = 11.sp,
                            color = if (diag.startsWith("✓")) EmeraldNeon else SaffronGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(FIREBASE_APPCHECK_URL))
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_firebase_appcheck_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open Firebase Console",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Firebase App Check Console", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                message,
                color = ext.subtleText,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
