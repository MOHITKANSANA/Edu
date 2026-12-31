package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.GoogleSignInButton
import com.example.core.attemptAutoSignIn
import com.example.core.readAppSigningSha1
import com.example.ui.components.AnimatedSuperRasLogo
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthSignUpScreen(
    firebaseReady: Boolean = true,
    onAuthSuccess: (FirebaseUser) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var autoSignInJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val isInspection = LocalInspectionMode.current

    // Continuous Dark Orange + Sky Blue animated black stage for Login
    val infinite = rememberInfiniteTransition(label = "authBlackOrangeBlue")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "authWavePhase"
    )
    val particleClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "authParticleClock"
    )
    val borderColorA by infinite.animateColor(
        initialValue = DarkOrangeGlow,
        targetValue = SkyBlueGlow,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "authBorderA"
    )
    val borderColorB by infinite.animateColor(
        initialValue = SkyBlueGlow,
        targetValue = DarkOrangeGlow,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "authBorderB"
    )

    // Silent auto sign-in for returning authorized Google accounts
    LaunchedEffect(firebaseReady) {
        if (!isInspection && firebaseReady) {
            val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (existing != null) {
                onAuthSuccess(existing)
                return@LaunchedEffect
            }
            autoSignInJob = attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlackCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Animated Black Background with Dark Orange & Sky Blue Waves + Orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(DarkOrangeGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * (0.20f + 0.12f * sin(wavePhase)), h * 0.16f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * (0.20f + 0.12f * sin(wavePhase)), h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(SkyBlueGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * (0.82f - 0.12f * cos(wavePhase)), h * 0.84f),
                    radius = w * 0.64f
                ),
                radius = w * 0.64f,
                center = Offset(w * (0.82f - 0.12f * cos(wavePhase)), h * 0.84f)
            )

            for (idx in 0 until 2) {
                val baseY = h * (if (idx == 0) 0.24f else 0.78f)
                val col = if (idx == 0) DarkOrangeGlow.copy(alpha = 0.14f) else SkyBlueGlow.copy(alpha = 0.14f)
                val path = Path()
                path.moveTo(0f, baseY)
                var x = 0f
                while (x <= w + 24f) {
                    val norm = x / w.coerceAtLeast(1f)
                    val y = baseY + sin(norm * 4.2f + wavePhase + idx * 1.9f) * 28.dp.toPx()
                    path.lineTo(x, y)
                    x += 24f
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, col, Color.Transparent)),
                    style = Stroke(width = 18.dp.toPx())
                )
            }

            val sparkCoords = listOf(0.10f to 0.12f, 0.26f to 0.58f, 0.48f to 0.14f, 0.74f to 0.44f, 0.88f to 0.18f, 0.18f to 0.86f, 0.64f to 0.82f)
            sparkCoords.forEachIndexed { idx, (xf, yf) ->
                val cycle = (particleClock + idx * 0.17f) % 1f
                val alpha = sin(cycle * PI).toFloat().coerceIn(0f, 1f)
                val col = if (idx % 2 == 0) DarkOrangeGlow else SkyBlueGlow
                drawRoundRect(
                    color = col.copy(alpha = 0.70f * alpha),
                    topLeft = Offset(w * xf, h * ((yf - cycle * 0.20f + 1f) % 1f)),
                    size = Size(3.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // New Dark Orange + Sky Blue Squircle Animated Logo
            AnimatedSuperRasLogo(size = 152.dp)

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "SUPER RAS RAJASTHAN",
                style = TextStyle(
                    brush = Brush.horizontalGradient(listOf(DarkOrangeGlow, Color.White, SkyBlueGlow, DarkOrangeGlow)),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "RPSC RAS • Sainik • RMS • RIMC • JNV • Class\u00A08–12",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                color = SkyBlueGlow,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            val statusColor = if (firebaseReady) SkyBlueGlow else DarkOrangeGlow
            val statusIcon = if (firebaseReady) Icons.Filled.CloudDone else Icons.Filled.WarningAmber
            val statusLabel = if (firebaseReady) {
                "Firebase Cloud Sync • Smart AI Connected"
            } else {
                "Firebase Config Missing in This APK Build"
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xD90A0E17),
                border = BorderStroke(1.6.dp, Brush.linearGradient(listOf(borderColorA, borderColorB))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DarkOrangeGlow.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(DarkOrangeGlow, SkyBlueGlow)))
                        ) {
                            Text(
                                text = "Sign in to: SUPER RAS RAJASTHAN",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SkyBlueGlow,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "अपने Google अकाउंट से जुड़ें",
                            fontFamily = DevanagariFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "आपके नोट्स, XP स्ट्रीक, वीडियो प्रोग्रेस और बुकमार्क Firebase Cloud में सुरक्षित सिंक रहेंगे।",
                            fontFamily = DevanagariFontFamily,
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }

                    if (!firebaseReady) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkOrangeGlow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, DarkOrangeGlow.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "इस APK में app/google-services.json नहीं है। Google Sign-In और Cloud Sync चालू करने के लिए GitHub पर app/google-services.json या GOOGLE_SERVICES_JSON Secret जोड़कर APK फिर से बिल्ड करें।",
                                fontFamily = DevanagariFontFamily,
                                fontSize = 12.sp,
                                color = DarkOrangeGlow,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    GoogleSignInButton(
                        onBeforeLaunch = {
                            autoSignInJob?.cancel()
                            autoSignInJob = null
                            errorMsg = null
                        },
                        onStatusUpdate = { status ->
                            statusMsg = status
                        },
                        onAuthSuccess = { signedInUser ->
                            errorMsg = null
                            statusMsg = null
                            onAuthSuccess(signedInUser)
                        },
                        onAuthError = { msg ->
                            statusMsg = null
                            errorMsg = msg
                        },
                    )

                    if (!statusMsg.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkyBlueGlow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SkyBlueGlow.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMsg.orEmpty(),
                                fontFamily = DevanagariFontFamily,
                                fontSize = 12.sp,
                                color = SkyBlueGlow,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        val clipboard = LocalClipboardManager.current
                        val appSha1 = remember(context) { readAppSigningSha1(context) }
                        var shaCopied by remember(errorMsg) { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoseAlert.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    fontFamily = DevanagariFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = RoseAlert,
                                    textAlign = TextAlign.Center
                                )
                                if (!appSha1.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(appSha1))
                                            shaCopied = true
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = DarkOrangeGlow)
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = "Copy SHA-1",
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (shaCopied) "SHA-1 Copied!" else "Copy APK SHA-1",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = null,
                            tint = SkyBlueGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Secured by Firebase Authentication & Cloud Firestore",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(DarkOrangeGlow))
                Text(
                    text = "Works offline with Room cache • Auto-syncs when online",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}
