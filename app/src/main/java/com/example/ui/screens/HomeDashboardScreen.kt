package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.ai.RajasthanVisualInsight
import com.example.data.cloud.CloudHomeConfig
import com.example.data.local.CurrentAffairEntity
import com.example.data.local.LectureEntity
import com.example.data.local.RajasthanFactsSeed
import com.example.data.local.RajasthanSlideEntity
import com.example.data.local.StudyStatEntity
import com.example.ui.components.DailyTargetRing
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartImage
import com.example.ui.components.bounceClick
import com.example.ui.components.defaultRajasthanInsight
import com.example.ui.theme.*
import com.example.viewmodel.ExamOption
import com.example.viewmodel.MainTab
import com.example.viewmodel.ToolDestination
import kotlinx.coroutines.delay
import org.json.JSONObject

@Composable
fun HomeDashboardScreen(
    userName: String,
    userPhotoUrl: String? = null,
    cloudSyncLabel: String = "Cloud Synced",
    activeExam: ExamOption,
    selectedExams: List<ExamOption> = listOf(activeExam),
    notificationCount: Int = 0,
    stats: StudyStatEntity,
    themeMode: AppThemeMode,
    liveLecture: LectureEntity?,
    rajasthanSlides: List<RajasthanSlideEntity> = emptyList(),
    rajVisualInsight: RajasthanVisualInsight = defaultRajasthanInsight(),
    rajVisualLoading: Boolean = false,
    rajVisualError: String? = null,
    currentAffairs: List<CurrentAffairEntity>,
    isAdmin: Boolean = false,
    homeConfig: CloudHomeConfig? = null,
    onSaveHomeConfig: (String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onOpenDrawer: () -> Unit = {},
    onSwitchExam: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onJoinLiveClass: (LectureEntity) -> Unit,
    onOpenMainsDialog: () -> Unit,
    onOpenMainsEval: () -> Unit = {},
    onSelectRajTopic: (String) -> Unit = {},
    onRefreshRajVisual: (String) -> Unit = {},
    onToggleAffairBookmark: (CurrentAffairEntity) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onNavigateTool: (ToolDestination) -> Unit,
    onOpenOmr: () -> Unit,
    onOpenCurrentAffairs: () -> Unit = {},
    onOpenFlowcharts: () -> Unit = {}
) {
    val ext = LocalSuperEduColors.current
    val previewAvatar = if (LocalInspectionMode.current) painterResource(R.drawable.img_student_avatar) else null
    var showEditHomeDialog by remember { mutableStateOf(false) }

    // Continuous infinite colorful animations across the Home Screen
    val homeInfinite = rememberInfiniteTransition(label = "homeRainbow")
    val glowColor1 by homeInfinite.animateColor(
        initialValue = SaffronGold,
        targetValue = MagentaPulse,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow1"
    )
    val glowColor2 by homeInfinite.animateColor(
        initialValue = ElectricCyan,
        targetValue = EmeraldNeon,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow2"
    )
    val glowColor3 by homeInfinite.animateColor(
        initialValue = CyberViolet,
        targetValue = AmberFire,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow3"
    )
    val badgePulse by homeInfinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "badgePulse"
    )
    val shimmerSweep by homeInfinite.animateFloat(
        initialValue = -220f,
        targetValue = 680f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "homeShimmerSweep"
    )
    val floatWave by homeInfinite.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "homeFloatWave"
    )

    val tileOverrides = remember(homeConfig?.tileOverridesJson) {
        runCatching { JSONObject(homeConfig?.tileOverridesJson?.ifBlank { "{}" } ?: "{}") }
            .getOrDefault(JSONObject())
    }
    fun tileTitle(idx: Int, default: String) = tileOverrides.optString("t${idx}_title").takeIf { it.isNotBlank() } ?: default
    fun tileSub(idx: Int, default: String) = tileOverrides.optString("t${idx}_sub").takeIf { it.isNotBlank() } ?: default

    val heroBadgeText = homeConfig?.heroBadge?.takeIf { it.isNotBlank() } ?: "SUPER RAS • राजस्थान दर्शन"
    val heroSubtitleText = homeConfig?.heroSubtitle?.takeIf { it.isNotBlank() } ?: "Keep going!"
    val hubTitleText = homeConfig?.hubTitle?.takeIf { it.isNotBlank() } ?: "Super Hub"
    val hubSubtitleText = homeConfig?.hubSubtitle?.takeIf { it.isNotBlank() } ?: "10 Power Tools"
    val announcementText = homeConfig?.announcement.orEmpty().trim()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Animated Rainbow Border Top Header
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ext.glassCardBg,
                border = BorderStroke(1.8.dp, Brush.linearGradient(listOf(glowColor1, glowColor2, glowColor3))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("open_sidebar_btn")) {
                            Icon(
                                Icons.Filled.Menu,
                                contentDescription = "Open Sidebar Menu",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                }
                                .clip(CircleShape)
                                .border(2.2.dp, Brush.linearGradient(listOf(glowColor1, glowColor2)), CircleShape)
                                .bounceClick(onClick = onOpenDrawer)
                                .testTag("student_avatar_button")
                        ) {
                            val context = LocalContext.current
                            val avatarData = userPhotoUrl?.takeIf { it.isNotBlank() } ?: R.drawable.img_student_avatar
                            AsyncImage(
                                model = remember(avatarData) {
                                    ImageRequest.Builder(context)
                                        .data(avatarData)
                                        .crossfade(true)
                                        .build()
                                },
                                contentDescription = "Student Profile",
                                placeholder = previewAvatar ?: painterResource(R.drawable.img_student_avatar),
                                error = painterResource(R.drawable.img_student_avatar),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = "नमस्ते, ${userName.ifBlank { "Student" }}!",
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = glowColor3.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, glowColor1.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .bounceClick(onClick = onSwitchExam)
                                        .testTag("active_exam_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        val pillLabel = if (selectedExams.size > 1) {
                                            "${activeExam.shortBadge} +${selectedExams.size - 1} ▾"
                                        } else {
                                            "${activeExam.shortBadge} ▾"
                                        }
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ext.isDark) WarmGold else Color(activeExam.colorEnd),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldNeon.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.CloudDone,
                                            contentDescription = cloudSyncLabel,
                                            tint = EmeraldNeon,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = cloudSyncLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldNeon,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            IconButton(
                                onClick = { showEditHomeDialog = true },
                                modifier = Modifier.testTag("home_edit_admin_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Edit Home Screen",
                                    tint = glowColor1,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("notifications_btn")) {
                            BadgedBox(
                                badge = {
                                    if (notificationCount > 0) {
                                        Badge(containerColor = RoseAlert) {
                                            Text(
                                                if (notificationCount > 9) "9+" else "$notificationCount",
                                                color = Color.White,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        IconButton(onClick = onCycleTheme, modifier = Modifier.testTag("theme_toggle_btn")) {
                            val icon = when (themeMode) {
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                            }
                            Icon(
                                icon,
                                contentDescription = "Toggle Theme (${themeMode.label})",
                                tint = SaffronGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Animated Live Announcement Strip (Admin editable across all devices!)
        if (announcementText.isNotBlank() || !homeConfig?.heroTitle.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.6.dp, Brush.horizontalGradient(listOf(glowColor2, glowColor1, glowColor3))),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(glowColor3.copy(alpha = 0.25f), glowColor2.copy(alpha = 0.22f))))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Campaign,
                            contentDescription = "Announcement",
                            tint = glowColor1,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (!homeConfig?.heroTitle.isNullOrBlank()) {
                                Text(
                                    text = homeConfig?.heroTitle.orEmpty(),
                                    fontFamily = DevanagariFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            if (announcementText.isNotBlank()) {
                                Text(
                                    text = announcementText,
                                    fontFamily = DevanagariFontFamily,
                                    fontSize = 12.sp,
                                    color = glowColor2
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continuous Animated Daily Progress Strip
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.glassCardBg,
                border = BorderStroke(1.6.dp, Brush.linearGradient(listOf(glowColor2, glowColor1, glowColor3))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Streak
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(glowColor1.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Streak", tint = glowColor1, modifier = Modifier.size(24.dp))
                        }
                        Column {
                            Text(
                                text = "Day ${stats.streakDays} Streak",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(heroSubtitleText, style = MaterialTheme.typography.labelSmall, color = ext.subtleText, maxLines = 1)
                        }
                    }

                    // Daily Target Ring (3 Hours/Day)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DailyTargetRing(completedMinutes = stats.todayMinutes, goalMinutes = stats.dailyGoalMinutes, size = 48.dp)
                        Column {
                            Text(
                                text = "${stats.todayMinutes}/${stats.dailyGoalMinutes}m",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Daily Goal", style = MaterialTheme.typography.labelSmall, color = ext.subtleText)
                        }
                    }

                    // XP Badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = glowColor1.copy(alpha = 0.18f),
                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(glowColor1, glowColor2))),
                        modifier = Modifier.graphicsLayer {
                            scaleX = badgePulse
                            scaleY = badgePulse
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = "XP", tint = WarmGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "+${stats.xpPoints} XP",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ext.isDark) WarmGold else Color(0xFFB45309)
                            )
                        }
                    }
                }
            }
        }

        // Unstoppable Continuous 10-Second 50-Fact Rajasthan Heritage & GK Slider with Rainbow Glow Border
        item {
            val effectiveSlides = remember(rajasthanSlides) {
                rajasthanSlides.ifEmpty { RajasthanFactsSeed.all50Slides() }
            }
            Rajasthan50FactSlider(
                slides = effectiveSlides,
                heroBadge = heroBadgeText,
                glowColor1 = glowColor1,
                glowColor2 = glowColor2
            )
        }

        // Bento-Grid Feature Hub Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hubTitleText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = hubSubtitleText,
                        style = MaterialTheme.typography.labelLarge,
                        color = glowColor2,
                        fontWeight = FontWeight.Bold
                    )
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = { showEditHomeDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit Home", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2-Column Continuously Animated Colorful Bento Grid (All 10 tiles customizable by Admin!)
        item {
            val tiles = listOf(
                BentoTile(tileTitle(0, "My Courses"), tileSub(0, "Enroll Once • Study Forever"), Icons.Filled.PlayCircleFilled, RoyalBlue, DeepIndigo) { onNavigateTab(MainTab.BATCHES) },
                BentoTile(tileTitle(1, "Test Series"), tileSub(1, "Live Mocks • Instant Rank"), Icons.Filled.Quiz, Color(0xFF7C3AED), Color(0xFFEC4899)) { onNavigateTab(MainTab.TESTS) },
                BentoTile(tileTitle(2, "Daily Current Affairs"), tileSub(2, "Rajasthan • National • Saved"), Icons.Filled.Newspaper, Color(0xFF0284C7), Color(0xFF0D9488)) { onOpenCurrentAffairs() },
                BentoTile(tileTitle(3, "Digital E-Library"), tileSub(3, "PDFs • Audio • Mind Maps"), Icons.Filled.MenuBook, EmeraldNeon, TealGlow) { onNavigateTab(MainTab.LIBRARY) },
                BentoTile(tileTitle(4, "AI Copy Checker"), tileSub(4, "Red-Pen Mains Marks"), Icons.Filled.EditNote, Color(0xFFDC2626), Color(0xFF9D174D)) { onOpenMainsEval() },
                BentoTile(tileTitle(5, "AI Trick Maker"), tileSub(5, "Hindi Memory Tricks"), Icons.Filled.Psychology, CyberViolet, MagentaPulse) { onNavigateTool(ToolDestination.TRICK_MAKER) },
                BentoTile(tileTitle(6, "156 Flowcharts"), tileSub(6, "One-by-One Animated Notes"), Icons.Filled.AccountTree, SaffronGold, AmberFire) { onOpenFlowcharts() },
                BentoTile(tileTitle(7, "Pink OMR Studio"), tileSub(7, "Ink-pen Bubble Sheet"), Icons.Filled.GridOn, AmberFire, GradientOrangeRed) { onOpenOmr() },
                BentoTile(tileTitle(8, "AI Test Generator"), tileSub(8, "Smart AI MCQs"), Icons.Filled.AutoAwesome, RoyalBlueLight, CyberViolet) { onNavigateTool(ToolDestination.AI_TEST_GEN) },
                BentoTile(tileTitle(9, "1v1 Battle & Drills"), tileSub(9, "25–50 AI Qs • 30s Real-Time"), Icons.Filled.Bolt, TealGlow, EmeraldDark) { onNavigateTool(ToolDestination.CHALLENGER) }
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tiles.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { colIdx, tile ->
                            val shift = (rowIdx * 2 + colIdx) % 2 == 0
                            BentoCard(
                                tile = tile,
                                glowA = if (shift) glowColor1 else glowColor2,
                                glowB = if (shift) glowColor2 else glowColor3,
                                iconPulse = badgePulse,
                                iconFloatY = if (shift) floatWave else -floatWave,
                                shimmerSweep = shimmerSweep,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditHomeDialog) {
        HomeConfigEditorDialog(
            currentConfig = homeConfig,
            onSave = { hb, ht, hs, hubT, hubS, ann, tilesJson ->
                onSaveHomeConfig(hb, ht, hs, hubT, hubS, ann, tilesJson)
                showEditHomeDialog = false
            },
            onDismiss = { showEditHomeDialog = false }
        )
    }
}

@Composable
private fun HomeConfigEditorDialog(
    currentConfig: CloudHomeConfig?,
    onSave: (String, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val existingTiles = remember(currentConfig?.tileOverridesJson) {
        runCatching { JSONObject(currentConfig?.tileOverridesJson?.ifBlank { "{}" } ?: "{}") }
            .getOrDefault(JSONObject())
    }
    var heroBadge by remember { mutableStateOf(currentConfig?.heroBadge?.ifBlank { "SUPER RAS • राजस्थान दर्शन" } ?: "SUPER RAS • राजस्थान दर्शन") }
    var heroTitle by remember { mutableStateOf(currentConfig?.heroTitle.orEmpty()) }
    var heroSubtitle by remember { mutableStateOf(currentConfig?.heroSubtitle?.ifBlank { "Keep going!" } ?: "Keep going!") }
    var announcement by remember { mutableStateOf(currentConfig?.announcement.orEmpty()) }
    var hubTitle by remember { mutableStateOf(currentConfig?.hubTitle?.ifBlank { "Super Hub" } ?: "Super Hub") }
    var hubSubtitle by remember { mutableStateOf(currentConfig?.hubSubtitle?.ifBlank { "10 Power Tools" } ?: "10 Power Tools") }

    val defaultTitles = listOf(
        "My Courses", "Test Series", "Daily Current Affairs", "Digital E-Library", "AI Copy Checker",
        "AI Trick Maker", "156 Flowcharts", "Pink OMR Studio", "AI Test Generator", "1v1 Battle & Drills"
    )
    val defaultSubs = listOf(
        "Enroll Once • Study Forever", "Live Mocks • Instant Rank", "Rajasthan • National • Saved",
        "PDFs • Audio • Mind Maps", "Red-Pen Mains Marks", "Hindi Memory Tricks",
        "One-by-One Animated Notes", "Ink-pen Bubble Sheet", "Smart AI MCQs", "25–50 AI Qs • 30s Real-Time"
    )
    val tileTitles = remember {
        mutableStateListOf<String>().apply {
            for (i in 0 until 10) add(existingTiles.optString("t${i}_title").ifBlank { defaultTitles[i] })
        }
    }
    val tileSubs = remember {
        mutableStateListOf<String>().apply {
            for (i in 0 until 10) add(existingTiles.optString("t${i}_sub").ifBlank { defaultSubs[i] })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("✏️ Edit Entire Home Screen (All Phones)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Header & Banner", fontWeight = FontWeight.Bold, color = ElectricCyan, fontSize = 12.sp)
                OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { Text("Top Banner Title (Optional)") }, singleLine = true)
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Live Announcement Text") }, minLines = 2)
                OutlinedTextField(value = heroBadge, onValueChange = { heroBadge = it }, label = { Text("Slider Footer Badge") }, singleLine = true)
                OutlinedTextField(value = heroSubtitle, onValueChange = { heroSubtitle = it }, label = { Text("Streak Motivation Text") }, singleLine = true)
                OutlinedTextField(value = hubTitle, onValueChange = { hubTitle = it }, label = { Text("Hub Section Title") }, singleLine = true)
                OutlinedTextField(value = hubSubtitle, onValueChange = { hubSubtitle = it }, label = { Text("Hub Right Subtitle") }, singleLine = true)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Edit All 10 Home Cards", fontWeight = FontWeight.Bold, color = SaffronGold, fontSize = 12.sp)
                for (i in 0 until 10) {
                    Text("Card ${i + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
                    OutlinedTextField(
                        value = tileTitles[i],
                        onValueChange = { tileTitles[i] = it },
                        label = { Text("Title ${i + 1}") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = tileSubs[i],
                        onValueChange = { tileSubs[i] = it },
                        label = { Text("Subtitle ${i + 1}") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val obj = JSONObject()
                    for (i in 0 until 10) {
                        obj.put("t${i}_title", tileTitles[i].trim())
                        obj.put("t${i}_sub", tileSubs[i].trim())
                    }
                    onSave(
                        heroBadge,
                        heroTitle,
                        heroSubtitle,
                        hubTitle,
                        hubSubtitle,
                        announcement,
                        obj.toString()
                    )
                }
            ) { Text("Publish to All Phones") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun Rajasthan50FactSlider(
    slides: List<RajasthanSlideEntity>,
    heroBadge: String,
    glowColor1: Color,
    glowColor2: Color
) {
    val safeSlides = slides.ifEmpty { return }
    val virtualCount = Int.MAX_VALUE
    val startIndex = remember(safeSlides.size) { (virtualCount / 2) - ((virtualCount / 2) % safeSlides.size) }
    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { virtualCount })
    val ext = LocalSuperEduColors.current

    LaunchedEffect(safeSlides.size) {
        while (true) {
            delay(10_000L)
            val next = pagerState.currentPage + 1
            pagerState.animateScrollToPage(
                page = next,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
    }

    val currentLogicalIndex = pagerState.currentPage % safeSlides.size
    val kenBurns = rememberInfiniteTransition(label = "rajKenBurns")
    val bgScale by kenBurns.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(9500, easing = LinearEasing), RepeatMode.Reverse),
        label = "bgScale"
    )

    val progressAnim = remember { Animatable(0f) }
    LaunchedEffect(pagerState.currentPage) {
        progressAnim.snapTo(0f)
        progressAnim.animateTo(1f, animationSpec = tween(10_000, easing = LinearEasing))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth().testTag("rajasthan_50_slider")
        ) { page ->
            val slide = safeSlides[page % safeSlides.size]
            val heroDrawable = when (slide.imageSlot % 4) {
                0 -> R.drawable.img_raj_hero_jaipur
                1 -> R.drawable.img_raj_hero_thar
                2 -> R.drawable.img_raj_hero_udaipur
                else -> R.drawable.img_raj_hero_kumbhalgarh
            }
            val overlayGrad = when (slide.imageSlot % 4) {
                0 -> listOf(Color(0xD9450A0A), Color(0x8C7C2D12), Color(0x40000000))
                1 -> listOf(Color(0xD9431407), Color(0x80B45309), Color(0x38000000))
                2 -> listOf(Color(0xD90F172A), Color(0x8C1E3A8A), Color(0x38000000))
                else -> listOf(Color(0xD9064E3B), Color(0x80155E75), Color(0x38000000))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, Brush.linearGradient(listOf(glowColor1, glowColor2, SaffronGold)), RoundedCornerShape(24.dp))
            ) {
                if (slide.imageUrl.isNotBlank()) {
                    SmartImage(
                        model = slide.imageUrl,
                        contentDescription = slide.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = bgScale
                                scaleY = bgScale
                            }
                    )
                } else {
                    AsyncImage(
                        model = heroDrawable,
                        contentDescription = slide.title,
                        placeholder = painterResource(heroDrawable),
                        error = painterResource(heroDrawable),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = bgScale
                                scaleY = bgScale
                            }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(overlayGrad))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(50), color = SaffronGold) {
                                    Text(
                                        text = slide.category.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1F1200),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                if (slide.statBadge.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, glowColor2.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = slide.statBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.52f)) {
                                Text(
                                    text = "${(page % safeSlides.size) + 1} / ${safeSlides.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = slide.title,
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = slide.factText,
                                fontFamily = DevanagariFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFFFDF8F0),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = heroBadge,
                                    fontFamily = DevanagariFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmGold
                                )
                                LinearProgressIndicator(
                                    progress = { progressAnim.value },
                                    color = glowColor1,
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.weight(1f).height(3.5.dp).clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val windowCount = minOf(10, safeSlides.size)
            val activeDot = currentLogicalIndex % windowCount
            repeat(windowCount) { idx ->
                val active = idx == activeDot
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .width(if (active) 22.dp else 6.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (active) glowColor1 else ext.glassBorder)
                )
            }
        }
    }
}

private data class BentoTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colorStart: Color,
    val colorEnd: Color,
    val onClick: () -> Unit
)

@Composable
private fun BentoCard(
    tile: BentoTile,
    glowA: Color,
    glowB: Color,
    iconPulse: Float,
    iconFloatY: Float,
    shimmerSweep: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(98.dp)
            .bounceClick(onClick = tile.onClick)
            .testTag("bento_${tile.title.lowercase().replace(" ", "_").take(16)}"),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.8.dp, Brush.linearGradient(listOf(glowA.copy(alpha = 0.85f), glowB.copy(alpha = 0.85f))))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(tile.colorStart, tile.colorEnd)))
        ) {
            // Subtle continuous diagonal light sheen across every Home Bento card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerSweep - 120f, 0f),
                            end = Offset(shimmerSweep, 180f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = iconPulse
                            scaleY = iconPulse
                            translationY = iconFloatY
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(tile.icon, contentDescription = tile.title, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Column {
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
