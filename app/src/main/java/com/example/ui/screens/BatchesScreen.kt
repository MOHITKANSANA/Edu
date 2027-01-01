package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CloudPublicGroupMessage
import com.example.data.local.BatchEntity
import com.example.data.local.CourseEnrollmentEntity
import com.example.data.local.LectureEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartImage
import com.example.ui.theme.*
import com.example.util.GoogleDriveUtils
import com.example.util.ImageDataUtils
import com.example.util.YouTubeUtils

/**
 * Clean, fast Courses-Only page:
 * - Zero lecture lists dumped underneath (prevents hang!)
 * - Once enrolled -> shows "Study →" button (NO self-unenroll!)
 * - Admin can block/unblock enrolled students from Admin Panel
 * - Admin gets quick "+ Course" & "+ Content" buttons (Video / Video+PDF / PDF, NO manual Duration input!)
 * - Includes Public Students Group chat with images & ⭐ Good Doubts
 */
@Composable
fun BatchesScreen(
    batches: List<BatchEntity>,
    enrollments: List<CourseEnrollmentEntity> = emptyList(),
    enrolledBatchIds: Set<Long> = emptySet(),
    currentUid: String = "",
    isAdmin: Boolean = false,
    publicGroupMessages: List<CloudPublicGroupMessage> = emptyList(),
    onSendPublicGroupMessage: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onTogglePublicGoodDoubt: (CloudPublicGroupMessage) -> Unit = {},
    onDeletePublicGroupMessage: (CloudPublicGroupMessage) -> Unit = {},
    onEnrollCourse: (BatchEntity) -> Unit,
    onOpenCourseStudy: (BatchEntity) -> Unit,
    onOpenAdminCms: () -> Unit = {},
    onSaveBatch: (BatchEntity) -> Unit = {},
    onDeleteBatch: (BatchEntity) -> Unit = {},
    onSaveLecture: (LectureEntity, Boolean) -> Unit = { _, _ -> },
    paymentConfig: com.example.data.cloud.PaymentConfig = com.example.data.cloud.PaymentConfig(),
    paymentOrders: List<com.example.data.cloud.PaymentOrder> = emptyList(),
    onRequestPayment: (com.example.data.cloud.PaymentRequest) -> Unit = {},
    onSaveBatchPrice: (BatchEntity, Int) -> Unit = { _, _ -> }
) {
    val ext = LocalSuperEduColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showAddContentDialog by remember { mutableStateOf(false) }
    var showPublicGroup by remember { mutableStateOf(false) }
    var openGoodDoubtsDirectly by remember { mutableStateOf(false) }

    val filteredBatches = remember(batches, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) batches
        else batches.filter {
            it.title.contains(q, true) ||
                it.targetExam.contains(q, true) ||
                it.teacherName.contains(q, true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Vibrant Header Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1E3A8A), Color(0xFF4F46E5), Color(0xFF0E7490))
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My Courses",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "${batches.size} Active Courses • Enroll once, Study forever",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (isAdmin) {
                            IconButton(
                                onClick = onOpenAdminCms,
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                    .testTag("courses_open_admin_btn")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin CMS", tint = SaffronGold)
                            }
                        }
                    }

                    // Admin quick action buttons
                    if (isAdmin) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showCreateCourseDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).testTag("admin_add_course_quick_btn")
                            ) {
                                Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Course", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Button(
                                onClick = { showAddContentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).testTag("admin_add_content_quick_btn")
                            ) {
                                Icon(Icons.Filled.VideoCall, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Content", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search course, exam or teacher...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("courses_search_input")
            )
        }

        // Public Students Group Banner (Chat + Photo + ⭐ Good Doubts)
        item {
            PublicGroupBannerCard(
                totalMessages = publicGroupMessages.size,
                goodDoubtCount = publicGroupMessages.count { it.goodDoubt },
                onOpenGroup = {
                    openGoodDoubtsDirectly = false
                    showPublicGroup = true
                }
            )
        }

        // Latest Featured Good Doubt Preview (visible to everyone right inside Courses!)
        val latestGoodDoubt = publicGroupMessages.lastOrNull { it.goodDoubt }
        if (latestGoodDoubt != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SaffronGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, SaffronGold.copy(alpha = 0.7f)),
                    onClick = {
                        openGoodDoubtsDirectly = true
                        showPublicGroup = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("courses_featured_good_doubt_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = "Featured Good Doubt", tint = WarmGold, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "⭐ Good Doubt by ${latestGoodDoubt.senderName.ifBlank { "Student" }}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmGold
                            )
                            Text(
                                text = latestGoodDoubt.message.ifBlank { "📷 Doubt Image Attached — Tap to view" },
                                fontFamily = DevanagariFontFamily,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = "View Good Doubts", tint = WarmGold)
                    }
                }
            }
        }

        if (filteredBatches.isEmpty()) {
            item {
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.School, null, tint = ElectricCyan, modifier = Modifier.size(44.dp))
                        Text("No courses added yet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = if (isAdmin) "Tap '+ Course' above or open Admin Panel to publish courses." else "New courses published by Admin will appear here automatically.",
                            fontSize = 12.sp,
                            color = ext.subtleText
                        )
                    }
                }
            }
        } else {
            items(filteredBatches, key = { it.cloudId.ifBlank { "batch_${it.id}" } }) { batch ->
                val bCloudId = batch.cloudId.ifBlank { "local_batch_${batch.id}" }
                val userEnrollment = enrollments.firstOrNull {
                    (it.studentUid == currentUid || currentUid.isBlank()) &&
                        (it.batchCloudId == bCloudId || (batch.cloudId.isBlank() && it.batchCloudId == "local_batch_${batch.id}"))
                }
                val isBlocked = userEnrollment?.blocked == true
                val payKey = com.example.data.cloud.PaymentConfig.keyForBatch(batch.cloudId, batch.id)
                val priceInr = paymentConfig.priceFor(payKey)
                val payOrder = paymentOrders.firstOrNull {
                    it.itemKey == payKey && (currentUid.isBlank() || it.studentUid == currentUid)
                }
                val isPaidUnlocked = isAdmin || priceInr <= 0 || payOrder?.status == "APPROVED"
                val isEnrolled = userEnrollment != null || batch.id in enrolledBatchIds || (priceInr > 0 && payOrder?.status == "APPROVED")

                CourseCard(
                    batch = batch,
                    isEnrolled = isEnrolled,
                    isBlocked = isBlocked,
                    isAdmin = isAdmin,
                    priceInr = priceInr,
                    paymentStatus = payOrder?.status.orEmpty(),
                    onEnroll = {
                        if (isPaidUnlocked) {
                            onEnrollCourse(batch)
                        } else {
                            onRequestPayment(
                                com.example.data.cloud.PaymentRequest(
                                    itemType = "BATCH",
                                    itemKey = payKey,
                                    itemTitle = batch.title,
                                    amountInr = priceInr
                                )
                            )
                        }
                    },
                    onStudy = { onOpenCourseStudy(batch) },
                    onDelete = { onDeleteBatch(batch) }
                )
            }
        }
    }

    if (showCreateCourseDialog) {
        QuickCreateCourseDialog(
            onDismiss = { showCreateCourseDialog = false },
            onSave = { b, priceInr ->
                onSaveBatch(b)
                if (priceInr > 0) {
                    onSaveBatchPrice(b, priceInr)
                }
                showCreateCourseDialog = false
            }
        )
    }

    if (showAddContentDialog) {
        AdminContentUploaderDialog(
            batches = batches,
            onDismiss = { showAddContentDialog = false },
            onSave = { lec, addFreePdf ->
                onSaveLecture(lec, addFreePdf)
                showAddContentDialog = false
            }
        )
    }

    if (showPublicGroup) {
        PublicGroupChatDialog(
            messages = publicGroupMessages,
            currentUid = currentUid,
            isAdmin = isAdmin,
            initialGoodDoubtsOnly = openGoodDoubtsDirectly,
            onSendMessage = onSendPublicGroupMessage,
            onToggleGoodDoubt = onTogglePublicGoodDoubt,
            onDeleteMessage = onDeletePublicGroupMessage,
            onDismiss = { showPublicGroup = false }
        )
    }
}

@Composable
private fun CourseCard(
    batch: BatchEntity,
    isEnrolled: Boolean,
    isBlocked: Boolean,
    isAdmin: Boolean,
    priceInr: Int = 0,
    paymentStatus: String = "",
    onEnroll: () -> Unit,
    onStudy: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalSuperEduColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isBlocked -> RoseAlert.copy(alpha = 0.65f)
                isEnrolled -> EmeraldNeon.copy(alpha = 0.55f)
                else -> ext.glassBorder
            }
        ),
        modifier = Modifier.fillMaxWidth().testTag("course_card_${batch.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Optional Course Banner Image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.linearGradient(
                            if (batch.isKhazana) listOf(Color(0xFF78350F), Color(0xFFD97706))
                            else listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0E7490))
                        )
                    )
            ) {
                if (batch.imageUrl.isNotBlank()) {
                    SmartImage(
                        model = batch.imageUrl,
                        contentDescription = batch.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = SaffronGold) {
                        Text(
                            text = batch.targetExam.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1F1200),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    when {
                        isBlocked -> Surface(shape = RoundedCornerShape(50), color = RoseAlert) {
                            Text("BLOCKED", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                        isEnrolled -> Surface(shape = RoundedCornerShape(50), color = EmeraldNeon) {
                            Text("ENROLLED ✓", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF052E16), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                        priceInr > 0 && paymentStatus == "PENDING" -> Surface(shape = RoundedCornerShape(50), color = SaffronGold) {
                            Text("PENDING REVIEW", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1F1200), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                        priceInr > 0 -> Surface(shape = RoundedCornerShape(50), color = Color(0xFFDC2626)) {
                            Text("₹$priceInr", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                        else -> Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.5f)) {
                            Text("FREE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = WarmGold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                    }
                }

                Text(
                    text = batch.title,
                    fontFamily = DevanagariFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Person, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text(batch.teacherName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ElectricCyan)
                    }
                    if (isAdmin) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Course", tint = RoseAlert)
                        }
                    }
                }
                if (batch.description.isNotBlank()) {
                    Text(
                        text = batch.description,
                        fontSize = 12.5.sp,
                        color = ext.subtleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // One-way Enroll -> Study → (NO self-unenroll!)
                when {
                    isBlocked -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = RoseAlert.copy(alpha = 0.2f),
                                disabledContentColor = RoseAlert
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Block, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Blocked by Admin", fontWeight = FontWeight.Bold)
                        }
                    }
                    isEnrolled -> {
                        Button(
                            onClick = onStudy,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("study_course_btn_${batch.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Study →", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                    }
                    else -> {
                        val isPaidLocked = !isAdmin && priceInr > 0
                        Button(
                            onClick = onEnroll,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPaidLocked && paymentStatus == "PENDING") ElectricCyan else SaffronGold,
                                contentColor = Color(0xFF1F1200)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enroll_course_btn_${batch.id}")
                        ) {
                            Icon(
                                if (isPaidLocked) Icons.Filled.Lock else Icons.Filled.School,
                                null,
                                Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    isPaidLocked && paymentStatus == "PENDING" -> "Payment Pending (View)"
                                    isPaidLocked && paymentStatus == "REJECTED" -> "Re-upload Payment Proof (₹$priceInr)"
                                    isPaidLocked -> "Buy Now • ₹$priceInr"
                                    else -> "Enroll Free"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreateCourseDialog(
    onDismiss: () -> Unit,
    onSave: (BatchEntity, Int) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var targetExam by remember { mutableStateOf("RPSC RAS") }
    var teacher by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("preset://cover_01") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) ImageDataUtils.uriToCompactDataUri(context, uri)?.let { imageUrl = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Course", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetExam, onValueChange = { targetExam = it }, label = { Text("Target Exam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Price ₹ (optional — blank = FREE)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quick_course_price_input")
                )
                com.example.util.PresetBannerPicker(
                    selectedUrl = imageUrl,
                    onSelectUrl = { imageUrl = it },
                    onPickCustomGallery = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    label = "Course Image (10 Ready-made + Custom)"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val preCloudId = "b_${System.currentTimeMillis()}"
                        onSave(
                            BatchEntity(
                                cloudId = preCloudId,
                                title = title.trim(),
                                targetExam = targetExam.ifBlank { "RPSC RAS" },
                                teacherName = teacher.ifBlank { "SuperEdu Faculty" },
                                description = desc.trim(),
                                imageUrl = imageUrl,
                                published = true
                            ),
                            priceText.toIntOrNull() ?: 0
                        )
                    }
                }
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Clean + Content Uploader Dialog (Video / Video+PDF / PDF ONLY).
 * NO manual Duration input — YouTube auto-detects exact length inside the player!
 */
@Composable
fun AdminContentUploaderDialog(
    batches: List<BatchEntity>,
    onDismiss: () -> Unit,
    onSave: (LectureEntity, Boolean) -> Unit
) {
    var contentType by remember { mutableStateOf("VIDEO_PDF") } // VIDEO, VIDEO_PDF, PDF
    var assignFree by remember { mutableStateOf(batches.isEmpty()) }
    var selectedBatch by remember { mutableStateOf(batches.firstOrNull()) }
    var chapter by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var youtubeUrl by remember { mutableStateOf("") }
    var pdfTitle by remember { mutableStateOf("") }
    var pdfUrl by remember { mutableStateOf("") }
    var showCourseMenu by remember { mutableStateOf(false) }

    val extractedYt = remember(youtubeUrl) { YouTubeUtils.extractVideoId(youtubeUrl) }
    val validPdf = remember(pdfUrl) { GoogleDriveUtils.hasRemotePdf(pdfUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("+ Add Course Content", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Content Type:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("VIDEO" to "Video", "VIDEO_PDF" to "Video+PDF", "PDF" to "PDF Only").forEach { (key, label) ->
                        FilterChip(
                            selected = contentType == key,
                            onClick = { contentType = key },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Free / Open Library?", fontSize = 12.sp)
                    Switch(checked = assignFree, onCheckedChange = { assignFree = it })
                }

                if (!assignFree && batches.isNotEmpty()) {
                    Box {
                        OutlinedButton(onClick = { showCourseMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedBatch?.title ?: "Select Course", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = showCourseMenu, onDismissRequest = { showCourseMenu = false }) {
                            batches.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.title) },
                                    onClick = { selectedBatch = b; showCourseMenu = false }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter / Unit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (contentType == "VIDEO" || contentType == "VIDEO_PDF") {
                    OutlinedTextField(
                        value = youtubeUrl,
                        onValueChange = { youtubeUrl = it },
                        label = { Text("YouTube URL (Duration auto-detected)") },
                        supportingText = {
                            if (youtubeUrl.isNotBlank()) {
                                Text(if (extractedYt != null) "✓ YT ID: $extractedYt" else "Enter valid YouTube link", color = if (extractedYt != null) EmeraldNeon else RoseAlert)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (contentType == "VIDEO_PDF" || contentType == "PDF") {
                    OutlinedTextField(value = pdfTitle, onValueChange = { pdfTitle = it }, label = { Text("PDF Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pdfUrl,
                        onValueChange = { pdfUrl = it },
                        label = { Text("Google Drive PDF Link") },
                        supportingText = {
                            if (pdfUrl.isNotBlank()) {
                                Text(if (validPdf) "✓ Watermark-free PDF ready" else "Must start with https://", color = if (validPdf) EmeraldNeon else RoseAlert)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val b = if (assignFree) null else selectedBatch
                        onSave(
                            LectureEntity(
                                batchId = b?.id ?: 0L,
                                batchCloudId = b?.cloudId.orEmpty(),
                                contentType = contentType,
                                chapterName = chapter.ifBlank { "General" },
                                title = title.trim(),
                                teacherName = b?.teacherName ?: "SuperEdu Faculty",
                                videoUrl = if (contentType == "PDF") "" else youtubeUrl.trim(),
                                youtubeId = if (contentType == "PDF") "" else extractedYt.orEmpty(),
                                pdfTitle = if (contentType == "VIDEO") "" else pdfTitle.ifBlank { "${title.trim()}.pdf" },
                                pdfUrl = if (contentType == "VIDEO") "" else pdfUrl.trim(),
                                defaultSpeed = 1.0f,
                                durationSec = 0 // auto-detected from YouTube
                            ),
                            assignFree && contentType != "VIDEO"
                        )
                    }
                }
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
