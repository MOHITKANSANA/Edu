package com.example.ui.screens.royal

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.cloud.CallbackRequestRepository
import com.example.ui.screens.pro.ProTopBar
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun TeacherCallbackScreen(
    studentName: String,
    defaultMobile: String,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { CallbackRequestRepository(context.applicationContext) }
    val myRequests by repo.observeCallbacks(isAdmin = false).collectAsState(initial = emptyList())

    val subjects = listOf("RAS Strategy", "Rajasthan GK", "Mains Answer Writing", "Fees / Batch", "Technical Help")
    val slots = listOf("Morning (9-12)", "Afternoon (1-4)", "Evening (5-8 PM)")

    var subject by remember { mutableStateOf(subjects.first()) }
    var slot by remember { mutableStateOf(slots.last()) }
    var mobile by remember { mutableStateOf(defaultMobile) }
    var question by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var voiceSec by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    val voiceFile = remember { File(context.cacheDir, "doubt_voice_draft.m4a") }

    fun startRec() {
        runCatching {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
            else @Suppress("DEPRECATION") MediaRecorder()
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(voiceFile.absolutePath)
                prepare()
                start()
            }
            recorder = r
            voiceSec = 0
            recording = true
        }.onFailure { onToast("Could not start microphone.") }
    }

    fun stopRec() {
        runCatching { recorder?.stop(); recorder?.release() }
        recorder = null
        recording = false
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRec() else onToast("Mic permission denied — you can still type your doubt!")
    }

    LaunchedEffect(recording) {
        while (recording) {
            delay(1000L)
            voiceSec += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Teacher Callback & Voice", "Private callback request with Admin", onBack)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ObsidianCard)
                        .border(1.dp, SaffronGold.copy(alpha = 0.4f), RoundedCornerShape(20.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Request Faculty Callback", color = SaffronGold, fontWeight = FontWeight.Bold)
                    Text("Your phone number is strictly private (visible only to you & Admin).", color = ObsidianTextSecondary, fontSize = 11.sp)

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(subjects) { s ->
                            val act = s == subject
                            Box(
                                modifier = Modifier.height(48.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (act) SaffronGold else Color(0xFF091022))
                                    .clickable { subject = s }.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(s, color = if (act) Color(0xFF091022) else ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.forEach { sl ->
                            val act = sl == slot
                            Box(
                                modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (act) ElectricCyan else Color(0xFF091022))
                                    .clickable { slot = sl }.padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(sl.substringBefore(" "), color = if (act) Color(0xFF091022) else ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) },
                        label = { Text("Private Mobile Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it.take(1200) },
                        label = { Text("Your doubt or topic summary") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                if (recording) stopRec()
                                else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startRec() else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Record doubt voice note", tint = if (recording) RoseAlert else SaffronGold)
                            Spacer(Modifier.width(6.dp))
                            Text(if (recording) "Stop (${voiceSec}s)" else if (voiceSec > 0) "Re-record (${voiceSec}s)" else "Voice Doubt", fontSize = 12.sp)
                        }
                        if (!recording && voiceSec > 0 && voiceFile.exists()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        MediaPlayer().apply {
                                            setDataSource(voiceFile.absolutePath)
                                            prepare()
                                            start()
                                            setOnCompletionListener { release() }
                                        }
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play voice preview", tint = EmeraldNeon)
                                Text("Play")
                            }
                        }
                    }
                    if (voiceSec > 0) {
                        Text("Voice clip saved privately on-device (${voiceSec}s). Duration syncs with your written doubt so faculty knows to call.", color = ObsidianTextSecondary, fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            if (mobile.length < 8) { onToast("Enter a valid mobile number."); return@Button }
                            scope.launch {
                                busy = true
                                repo.submitCallback(studentName, subject, slot, mobile, question, voiceSec)
                                    .onSuccess {
                                        question = ""; voiceSec = 0
                                        onToast("Callback request sent!")
                                    }
                                    .onFailure { onToast(it.localizedMessage ?: "Failed to submit") }
                                busy = false
                            }
                        },
                        enabled = !busy && !recording,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF091022)),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text(if (busy) "Sending..." else "Request Callback Now", fontWeight = FontWeight.ExtraBold) }
                }
            }

            items(myRequests, key = { it.id }) { req ->
                val stColor = when (req.status) {
                    "COMPLETED" -> EmeraldNeon
                    "SCHEDULED" -> ElectricCyan
                    else -> SaffronGold
                }
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ObsidianCard)
                        .border(1.dp, stColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${req.subject} • ${req.timeSlot}", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(req.status, color = stColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (req.questionText.isNotBlank()) Text(req.questionText, color = ObsidianTextPrimary, fontSize = 13.sp)
                    if (req.voiceNoteDurationSec > 0) Text("Voice note logged: ${req.voiceNoteDurationSec}s", color = ObsidianTextSecondary, fontSize = 11.sp)
                    if (req.adminReply.isNotBlank()) Text("Faculty: ${req.adminReply}", color = EmeraldNeon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
