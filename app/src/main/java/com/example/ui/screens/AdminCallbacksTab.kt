package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.data.cloud.CallbackRequestRepository
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.launch

@Composable
fun AdminCallbacksTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { CallbackRequestRepository(context.applicationContext) }
    val requests by repo.observeCallbacks(isAdmin = true).collectAsState(initial = emptyList())

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (requests.isEmpty()) {
            item { Text("No student callback requests yet.", color = ObsidianTextSecondary) }
        } else {
            items(requests, key = { it.id }) { req ->
                var reply by remember(req.id, req.adminReply) { mutableStateOf(req.adminReply) }
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.studentName, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                            Text("${req.subject} • ${req.timeSlot}", color = ElectricCyan, fontSize = 11.sp)
                            Text("Private: ${req.mobileNumber}${if (req.voiceNoteDurationSec > 0) " • Voice ${req.voiceNoteDurationSec}s" else ""}", color = SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${req.mobileNumber}"))) } }) {
                            Icon(Icons.Default.Call, contentDescription = "Call student", tint = EmeraldNeon)
                        }
                    }
                    if (req.questionText.isNotBlank()) Text(req.questionText, color = ObsidianTextSecondary, fontSize = 12.sp)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Faculty reply / call time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { scope.launch { repo.updateCallbackStatus(req.id, "SCHEDULED", reply) } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Scheduled") }
                        Button(
                            onClick = { scope.launch { repo.updateCallbackStatus(req.id, "COMPLETED", reply) } },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF091022)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Completed", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
