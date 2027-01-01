package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.example.data.cloud.OfficialChannel
import com.example.ui.theme.*
import com.example.util.WebPortalExporter
import com.example.viewmodel.TrustAndScholarshipController
import kotlinx.coroutines.launch

@Composable
fun AdminOfficialChannelsTab(controller: TrustAndScholarshipController?) {
    if (controller == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val channels by controller.officialChannels.collectAsState()
    val busy by controller.busy.collectAsState()

    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("TELEGRAM") }
    var customIconUrl by remember { mutableStateOf("") }

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            customIconUrl = WebPortalExporter.compressImageToDataUrl(context, uri, 180, 75)
        }
    }

    val platforms = listOf("TELEGRAM", "YOUTUBE", "WHATSAPP", "INSTAGRAM", "CUSTOM")

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ऑफिशियल चैनल जोड़ें (होम के सबसे नीचे)", color = SaffronGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text("Telegram / YouTube / WhatsApp / Instagram चुनें (ऑटो इमेज), या Custom में गैलरी से अपनी इमेज अपलोड करें।", color = ObsidianTextSecondary, fontSize = 11.5.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(platforms) { p ->
                        val sel = platform == p
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (sel) SaffronGold else ObsidianSurface,
                            modifier = Modifier.heightIn(min = 48.dp).clickable { platform = p }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(p, color = if (sel) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("चैनल का नाम (जैसे: Super RAS Telegram)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("HTTPS लिंक (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (platform == "CUSTOM") {
                    OutlinedButton(
                        onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (customIconUrl.isBlank()) "गैलरी से कस्टम इमेज अपलोड करें" else "✅ इमेज अपलोड हो गई")
                    }
                }
                Button(
                    onClick = {
                        if (title.isBlank() || url.isBlank()) return@Button
                        controller.saveOfficialChannel(
                            OfficialChannel(
                                title = title.trim(),
                                platform = platform,
                                url = url.trim(),
                                customIconDataUrl = if (platform == "CUSTOM") customIconUrl else "",
                                orderIndex = channels.size
                            )
                        )
                        title = ""
                        url = ""
                        customIconUrl = ""
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("चैनल सेव करें", color = Color(0xFF091022), fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        items(channels, key = { it.id }) { ch ->
            Surface(shape = RoundedCornerShape(16.dp), color = ObsidianCard, border = BorderStroke(1.dp, ObsidianBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bmp = remember(ch.customIconDataUrl) { WebPortalExporter.decodeDataUrlBitmap(ch.customIconDataUrl) }
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = ch.title, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    } else {
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(ElectricCyan.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text(ch.platform.take(2), color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.title, color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                        Text("${ch.platform} • ${ch.url}", color = ObsidianTextSecondary, fontSize = 11.sp, maxLines = 1)
                    }
                    IconButton(onClick = { controller.deleteOfficialChannel(ch.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Channel", tint = RoseAlert)
                    }
                }
            }
        }
    }
}
