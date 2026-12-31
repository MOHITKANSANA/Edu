package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.CloudPublicGroupMessage
import com.example.ui.components.SmartImage
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.util.ImageDataUtils

private val GROUP_COLOR_PAIRS: List<Pair<Color, Color>> = listOf(
    Color(0xFF1D4ED8) to Color(0xFF06B6D4),
    Color(0xFF7C3AED) to Color(0xFFEC4899),
    Color(0xFF0F766E) to Color(0xFF10B981),
    Color(0xFFB45309) to Color(0xFFF59E0B),
    Color(0xFFBE185D) to Color(0xFFF43F5E),
    Color(0xFF4338CA) to Color(0xFF38BDF8),
    Color(0xFF047857) to Color(0xFF34D399),
    Color(0xFF9333EA) to Color(0xFFD946EF),
    Color(0xFFC2410C) to Color(0xFFFB923C),
    Color(0xFF0E7490) to Color(0xFF22D3EE),
    Color(0xFF6D28D9) to Color(0xFF8B5CF6),
    Color(0xFF9F1239) to Color(0xFFFB7185),
)

@Composable
fun PublicGroupBannerCard(
    totalMessages: Int,
    goodDoubtCount: Int,
    onOpenGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "publicGroupBanner")
    val c1 by infinite.animateColor(
        initialValue = Color(0xFF06B6D4),
        targetValue = Color(0xFFEC4899),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pgC1"
    )
    val c2 by infinite.animateColor(
        initialValue = Color(0xFFF59E0B),
        targetValue = Color(0xFF8B5CF6),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pgC2"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, Brush.linearGradient(listOf(c1, c2, EmeraldNeon))),
        modifier = modifier
            .fillMaxWidth()
            .bounceClick(onClick = onOpenGroup)
            .testTag("courses_public_group_btn")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF311042), Color(0xFF1E3A8A), Color(0xFF0F766E))))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(c1, c2))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Forum, contentDescription = "Public Group", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Public Students Group",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Surface(shape = RoundedCornerShape(50), color = EmeraldNeon) {
                        Text(
                            text = "LIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF052E16),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "Chat + Photo Upload + ⭐ Good Doubts • Sabhi students ke liye",
                    fontFamily = DevanagariFontFamily,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$totalMessages msgs", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                    Text("⭐ $goodDoubtCount Good Doubts", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = WarmGold)
                }
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = WarmGold)
        }
    }
}

@Composable
fun PublicGroupChatDialog(
    messages: List<CloudPublicGroupMessage>,
    currentUid: String,
    isAdmin: Boolean,
    initialGoodDoubtsOnly: Boolean = false,
    onSendMessage: (message: String, imageUrl: String, asTeacher: Boolean) -> Unit,
    onToggleGoodDoubt: (CloudPublicGroupMessage) -> Unit,
    onDeleteMessage: (CloudPublicGroupMessage) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showGoodDoubtsOnly by remember(initialGoodDoubtsOnly) { mutableStateOf(initialGoodDoubtsOnly) }
    var inputText by remember { mutableStateOf("") }
    var attachedImageData by remember { mutableStateOf("") }
    var sendAsTeacher by remember { mutableStateOf(false) }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val visibleMessages = remember(messages, showGoodDoubtsOnly) {
        if (showGoodDoubtsOnly) messages.filter { it.goodDoubt } else messages
    }
    val goodDoubtCount = remember(messages) { messages.count { it.goodDoubt } }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageDataUtils.uriToCompactDataUri(context, uri, maxDimPx = 900, quality = 72)?.let {
                attachedImageData = it
            }
        }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val infinite = rememberInfiniteTransition(label = "groupHeader")
    val hColor1 by infinite.animateColor(
        initialValue = SaffronGold,
        targetValue = ElectricCyan,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "gh1"
    )
    val hColor2 by infinite.animateColor(
        initialValue = MagentaPulse,
        targetValue = EmeraldNeon,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "gh2"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Colorful Animated Top Header
                Surface(
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(hColor1, hColor2))),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0E7490))))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = onDismiss, modifier = Modifier.testTag("public_group_close_btn")) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "💬 Public Students Group",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Sabhi phones par real-time • Images & Doubts share karein",
                                    fontFamily = DevanagariFontFamily,
                                    fontSize = 11.sp,
                                    color = WarmGold
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showGoodDoubtsOnly,
                                onClick = { showGoodDoubtsOnly = false },
                                label = { Text("All Chats (${messages.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = Color(0xFF042F2E)
                                )
                            )
                            FilterChip(
                                selected = showGoodDoubtsOnly,
                                onClick = { showGoodDoubtsOnly = true },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (showGoodDoubtsOnly) Color(0xFF1F1200) else WarmGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Good Doubts ($goodDoubtCount)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronGold,
                                    selectedLabelColor = Color(0xFF1F1200)
                                )
                            )
                        }
                    }
                }

                // Messages Feed
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleMessages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        if (showGoodDoubtsOnly) Icons.Filled.StarOutline else Icons.Filled.Forum,
                                        contentDescription = null,
                                        tint = SaffronGold,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Text(
                                        text = if (showGoodDoubtsOnly) {
                                            "Abhi tak koi ⭐ Good Doubt mark nahi hua hai.\nKisi useful doubt par ⭐ dabakar highlight karein!"
                                        } else {
                                            "Public group mein pehla message ya photo bhejein!\nYahan sabhi students ek dusre ki help kar sakte hain."
                                        },
                                        fontFamily = DevanagariFontFamily,
                                        fontSize = 13.sp,
                                        color = LocalSuperEduColors.current.subtleText
                                    )
                                }
                            }
                        }
                    } else {
                        items(visibleMessages, key = { it.id.ifBlank { "${it.senderUid}_${it.timestampLabel}_${it.message.hashCode()}" } }) { msg ->
                            val isMine = msg.senderUid == currentUid
                            val pairIdx = msg.senderColorIndex.toInt().mod(GROUP_COLOR_PAIRS.size)
                            val (g1, g2) = if (msg.teacher) {
                                Color(0xFFB45309) to Color(0xFFF59E0B)
                            } else {
                                GROUP_COLOR_PAIRS[pairIdx]
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isMine) 18.dp else 4.dp,
                                        bottomEnd = if (isMine) 4.dp else 18.dp
                                    ),
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        width = if (msg.goodDoubt) 2.dp else 1.2.dp,
                                        color = if (msg.goodDoubt) SaffronGold else g2.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.widthIn(max = 320.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(g1.copy(alpha = 0.92f), Color(0xFF0F172A), g2.copy(alpha = 0.48f))
                                                )
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Sender Header
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(g2),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (msg.senderPhotoUrl.isNotBlank()) {
                                                    SmartImage(
                                                        model = msg.senderPhotoUrl,
                                                        contentDescription = msg.senderName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Text(
                                                        text = msg.senderName.take(1).uppercase(),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = msg.senderName.ifBlank { "Student" },
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (msg.teacher) {
                                                        Surface(shape = RoundedCornerShape(4.dp), color = SaffronGold) {
                                                            Text(
                                                                text = "TEACHER",
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color(0xFF1F1200),
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = msg.timestampLabel,
                                                    fontSize = 9.5.sp,
                                                    color = Color.White.copy(alpha = 0.72f)
                                                )
                                            }
                                            if (msg.goodDoubt) {
                                                Surface(shape = RoundedCornerShape(50), color = SaffronGold) {
                                                    Text(
                                                        text = "⭐ Good Doubt",
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF1F1200),
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (msg.imageUrl.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 220.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { zoomImageUrl = msg.imageUrl }
                                            ) {
                                                SmartImage(
                                                    model = msg.imageUrl,
                                                    contentDescription = "Shared photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        "Tap to Zoom",
                                                        fontSize = 9.5.sp,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (msg.message.isNotBlank()) {
                                            Text(
                                                text = msg.message,
                                                fontFamily = DevanagariFontFamily,
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp,
                                                color = Color.White
                                            )
                                        }

                                        // Footer actions: Highlight Good Doubt for everyone + Delete
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { onToggleGoodDoubt(msg) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (msg.goodDoubt) Icons.Filled.Star else Icons.Filled.StarOutline,
                                                    contentDescription = "Mark Good Doubt",
                                                    tint = if (msg.goodDoubt) SaffronGold else Color.White.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (msg.goodDoubt) "Good Doubt ✓" else "Mark Good Doubt",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (msg.goodDoubt) WarmGold else Color.White.copy(alpha = 0.8f)
                                                )
                                            }
                                            if (isAdmin || isMine) {
                                                IconButton(
                                                    onClick = { onDeleteMessage(msg) },
                                                    modifier = Modifier.testTag("public_group_del_${msg.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = "Delete Message",
                                                        tint = RoseAlert,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Composer Footer
                Surface(
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (attachedImageData.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, SaffronGold, RoundedCornerShape(12.dp))
                            ) {
                                SmartImage(
                                    model = attachedImageData,
                                    contentDescription = "Selected image preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { attachedImageData = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Image", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (isAdmin) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = sendAsTeacher,
                                    onClick = { sendAsTeacher = !sendAsTeacher },
                                    label = {
                                        Text(
                                            if (sendAsTeacher) "Sending as Teacher ✓" else "Send as Teacher",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("public_group_pick_image_btn")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Upload Photo", tint = SaffronGold)
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = { Text("Doubt puchhein ya sabse baat karein...", fontSize = 13.sp) },
                                maxLines = 3,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.weight(1f).testTag("public_group_input")
                            )
                            FilledIconButton(
                                onClick = {
                                    if (inputText.isNotBlank() || attachedImageData.isNotBlank()) {
                                        onSendMessage(inputText, attachedImageData, sendAsTeacher && isAdmin)
                                        inputText = ""
                                        attachedImageData = ""
                                    }
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldNeon),
                                modifier = Modifier.size(48.dp).testTag("public_group_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to Public Group", tint = Color(0xFF052E16))
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Image Viewer
    zoomImageUrl?.let { img ->
        Dialog(
            onDismissRequest = { zoomImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { zoomImageUrl = null },
                contentAlignment = Alignment.Center
            ) {
                SmartImage(
                    model = img,
                    contentDescription = "Zoomed Doubt Image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                )
                IconButton(
                    onClick = { zoomImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Zoom", tint = Color.White)
                }
            }
        }
    }
}
