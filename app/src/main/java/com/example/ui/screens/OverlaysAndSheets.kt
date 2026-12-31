package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.CurrentAffairEntity
import com.example.data.local.QuestionEntity
import com.example.ui.components.AiErrorBannerCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.SmartImage
import com.example.ui.theme.*
import com.example.viewmodel.AiDoubtUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoubtEngineSheet(
    uiState: AiDoubtUiState,
    onAsk: (String, Bitmap?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    val ext = LocalSuperEduColors.current

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) attachedBitmap = scaleBitmapSafe(bmp, 1280)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null)
        else permissionNotice = "Camera permission denied. You can still pick from Gallery or type your doubt!"
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                attachedBitmap = scaleBitmapSafe(decoded, 1280)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (ext.isDark) ObsidianSurface else PureWhiteCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SaffronGold)
                    Text("अपना Doubt पूछें (AI Mentor)", fontFamily = DevanagariFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                if (uiState != AiDoubtUiState.Idle) {
                    TextButton(onClick = { onReset(); prompt = ""; attachedBitmap = null }) { Text("New Doubt") }
                }
            }

            // Capture action row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) cameraLauncher.launch(null)
                        else permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f).testTag("doubt_camera_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo", fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).testTag("doubt_gallery_btn")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery", fontSize = 12.sp)
                }
            }

            if (permissionNotice != null) {
                Text(permissionNotice.orEmpty(), style = MaterialTheme.typography.labelSmall, color = SaffronGold)
            }

            if (attachedBitmap != null) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))) {
                    Image(
                        bitmap = attachedBitmap!!.asImageBitmap(),
                        contentDescription = "Attached Doubt Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { attachedBitmap = null },
                        modifier = Modifier.align(Alignment.TopEnd).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove Photo", tint = Color.White)
                    }
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Type your RAS, NCERT, Maths or GK doubt...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("doubt_prompt_input")
            )

            Button(
                onClick = { onAsk(prompt, attachedBitmap) },
                enabled = (prompt.isNotBlank() || attachedBitmap != null) && uiState !is AiDoubtUiState.Loading,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(Brush.horizontalGradient(listOf(AmberFire, MagentaPulse)), RoundedCornerShape(20.dp))
                    .testTag("doubt_submit_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)
            ) {
                Text(if (uiState is AiDoubtUiState.Loading) "Analyzing with Smart AI..." else "Get Step-by-Step Solution", fontWeight = FontWeight.Bold)
            }

            // Streaming AI Output
            when (uiState) {
                AiDoubtUiState.Idle -> {}
                AiDoubtUiState.Loading -> ShimmerBox(modifier = Modifier.fillMaxWidth().height(110.dp))
                is AiDoubtUiState.Streaming -> {
                    GlassCard(cornerRadius = 16.dp, borderColor = ElectricCyan, modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.text, fontFamily = DevanagariFontFamily, fontSize = 14.sp, modifier = Modifier.padding(14.dp), lineHeight = 20.sp)
                    }
                }
                is AiDoubtUiState.Success -> {
                    GlassCard(cornerRadius = 16.dp, borderColor = EmeraldNeon, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("AI Mentor Solution", style = MaterialTheme.typography.labelLarge, color = EmeraldNeon, fontWeight = FontWeight.Bold)
                            Text(uiState.text, fontFamily = DevanagariFontFamily, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                    }
                }
                is AiDoubtUiState.Error -> {
                    AiErrorBannerCard(message = uiState.message)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedVaultSheet(
    savedAffairs: List<CurrentAffairEntity>,
    bookmarkedQuestions: List<QuestionEntity>,
    mistakeQuestions: List<QuestionEntity>,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val ext = LocalSuperEduColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (ext.isDark) ObsidianSurface else PureWhiteCard,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp, max = 560.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Saved Vault", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 8.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Affairs (${savedAffairs.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Bookmarked (${bookmarkedQuestions.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Mistakes (${mistakeQuestions.size})") })
            }
            LazyColumn(contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (tab) {
                    0 -> if (savedAffairs.isEmpty()) item { Text("Bookmark any Current Affairs card to save it here.", color = ext.subtleText) }
                    else items(savedAffairs) { a ->
                        GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(a.headline, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(a.summary, fontFamily = DevanagariFontFamily, fontSize = 12.sp, color = ext.subtleText)
                            }
                        }
                    }
                    1 -> if (bookmarkedQuestions.isEmpty()) item { Text("No bookmarked questions yet.", color = ext.subtleText) }
                    else items(bookmarkedQuestions) { q ->
                        GlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(q.questionText, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Ans: ${listOf(q.optionA, q.optionB, q.optionC, q.optionD)[q.correctIndex]}", color = EmeraldNeon, fontSize = 12.sp)
                            }
                        }
                    }
                    else -> if (mistakeQuestions.isEmpty()) item { Text("Great job! Zero mistakes logged.", color = EmeraldNeon) }
                    else items(mistakeQuestions) { q ->
                        GlassCard(cornerRadius = 14.dp, borderColor = RoseAlert.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(q.questionText, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(q.explanation, fontFamily = DevanagariFontFamily, color = WarmGold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyMainsDialog(
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val questionPrompt = "आज का सवाल (50 शब्द): राजस्थान की भौगोलिक स्थिति का आर्थिक महत्व लिखें।"
    val modelAnswer = "राजस्थान भारत के उत्तर-पश्चिम में स्थित सबसे बड़ा राज्य है। इसकी भौगोलिक स्थिति उच्च सौर ऊर्जा उत्पादन (भड़ला सोलर पार्क), दिल्ली-मुंबई औद्योगिक कॉरिडोर (DMIC) से निकटता, समृद्ध खनिज संसाधनों, सीमांत पर्यटन और अंतरराष्ट्रीय व्यापार संभावनाओं के कारण अत्यधिक आर्थिक महत्व रखती है।"
    var userAnswer by remember { mutableStateOf("") }
    var showModel by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Springboard Daily Mains Q", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(questionPrompt, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.SemiBold, color = WarmGold)
                OutlinedTextField(
                    value = userAnswer,
                    onValueChange = { userAnswer = it },
                    label = { Text("Write your answer (50 words)...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { showModel = !showModel }) {
                    Text(if (showModel) "Hide Model Answer" else "Model Answer देखें", fontFamily = DevanagariFontFamily, color = ElectricCyan)
                }
                if (showModel) {
                    Surface(shape = RoundedCornerShape(12.dp), color = EmeraldNeon.copy(alpha = 0.14f), border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.4f))) {
                        Text(modelAnswer, fontFamily = DevanagariFontFamily, fontSize = 13.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(questionPrompt, userAnswer, modelAnswer); onDismiss() }, enabled = userAnswer.isNotBlank()) {
                Text("Save Answer (+50 XP)")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<com.example.data.local.NotificationEntity>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSuperEduColors.current
    val timeFmt = remember { java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault()) }

    fun openSafeLink(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = if (ext.isDark) ObsidianSurface else PureWhiteCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                if (notifications.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(50), color = ElectricCyan.copy(alpha = 0.2f)) {
                        Text("${notifications.size} Alerts", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
            if (notifications.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No live announcements yet. Admin broadcasts will appear right here and on your phone!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.subtleText
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                    items(notifications, key = { it.id }) { n ->
                        val isWelcome = n.notifType.equals("welcome", ignoreCase = true)
                        val hasValidLink = n.linkUrl.trim().startsWith("http://", ignoreCase = true) ||
                            n.linkUrl.trim().startsWith("https://", ignoreCase = true)
                        val catColor = when {
                            isWelcome -> SaffronGold
                            n.category.equals("live", ignoreCase = true) -> RoseAlert
                            n.category.equals("omr", ignoreCase = true) -> Color(0xFFEC4899)
                            n.category.equals("ca", ignoreCase = true) -> SaffronGold
                            else -> ElectricCyan
                        }
                        GlassCard(
                            cornerRadius = 16.dp,
                            borderColor = catColor.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (hasValidLink) Modifier.clickable { openSafeLink(n.linkUrl) } else Modifier)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (isWelcome) {
                                            Surface(shape = RoundedCornerShape(50), color = SaffronGold.copy(alpha = 0.22f)) {
                                                Text("WELCOME", style = MaterialTheme.typography.labelSmall, color = SaffronGold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                            }
                                        }
                                        Surface(shape = RoundedCornerShape(50), color = catColor.copy(alpha = 0.18f)) {
                                            Text(n.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = catColor, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(timeFmt.format(java.util.Date(n.createdAt)), style = MaterialTheme.typography.labelSmall, color = ext.subtleText)
                                }
                                if (n.imageUrl.isNotBlank()) {
                                    SmartImage(
                                        model = n.imageUrl,
                                        contentDescription = n.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Text(n.title, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text(n.message, fontFamily = DevanagariFontFamily, fontSize = 13.sp, color = ext.subtleText)
                                if (hasValidLink) {
                                    FilledTonalButton(
                                        onClick = { openSafeLink(n.linkUrl) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = ElectricCyan.copy(alpha = 0.18f), contentColor = ElectricCyan),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("notification_open_link_${n.id}")
                                    ) {
                                        Icon(Icons.Filled.OpenInNew, contentDescription = "Open link", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Link", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun scaleBitmapSafe(src: Bitmap, maxDim: Int): Bitmap {
    val soft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
        src.copy(Bitmap.Config.ARGB_8888, false)
    } else src
    val w = soft.width
    val h = soft.height
    val longest = maxOf(w, h)
    if (longest <= maxDim || w <= 0 || h <= 0) return soft
    val ratio = maxDim.toFloat() / longest.toFloat()
    val nw = (w * ratio).toInt().coerceAtLeast(1)
    val nh = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(soft, nw, nh, true)
}
