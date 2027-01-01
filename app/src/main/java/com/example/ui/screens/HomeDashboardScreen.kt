package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject

@Composable
fun HomeDashboardScreen(
    userName: String,
    userDistrict: String = "",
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
    onOpenProfileEdit: () -> Unit = {},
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
    onOpenFlowcharts: () -> Unit = {},
    onOpenCustomizer: (() -> Unit)? = null,
    onOpenProServices: () -> Unit = {},
    daysLeftToExam: Long = 90L,
    onOpenSearch: () -> Unit = {},
    onOpenMapQuiz: () -> Unit = {},
    onOpenFlashcards: () -> Unit = {},
    onOpenAudioRevision: () -> Unit = {},
    onOpenCallback: () -> Unit = {}
) {
    val ext = LocalSuperEduColors.current
    var showEditHomeDialog by remember { mutableStateOf(false) }

    // Royal Minimal Navy & Gold calm palette (no busy rainbow/neon animations)
    val glowColor1 = SaffronGold
    val glowColor2 = WarmGold
    val glowColor3 = ElectricCyan
    val glowColor4 = EmeraldNeon
    val badgePulse = 1f
    val shimmerSweep = -220f
    val floatWave = 0f

    val homeDarkCardBg = ObsidianCard
    val homeMutedText = ObsidianTextSecondary

    val tileOverrides = remember(homeConfig?.tileOverridesJson) {
        runCatching { JSONObject(homeConfig?.tileOverridesJson?.ifBlank { "{}" } ?: "{}") }
            .getOrDefault(JSONObject())
    }
    fun tileTitle(idx: Int, default: String) = tileOverrides.optString("t${idx}_title").takeIf { it.isNotBlank() } ?: default
    fun tileSub(idx: Int, default: String) = tileOverrides.optString("t${idx}_sub").takeIf { it.isNotBlank() } ?: default
    fun tileIcon(idx: Int, defaultKey: String): ImageVector {
        val key = tileOverrides.optString("t${idx}_icon").ifBlank { defaultKey }
        return resolveHomeIcon(key, resolveHomeIcon(defaultKey, Icons.Filled.AutoAwesome))
    }
    fun tileImg(idx: Int): String = tileOverrides.optString("t${idx}_img").trim()
    fun tileColors(idx: Int): Pair<Color, Color> {
        val cIdx = tileOverrides.optInt("t${idx}_color", idx)
        return HOME_COLOR_THEMES[cIdx.mod(HOME_COLOR_THEMES.size)]
    }

    val headerIcon = resolveHomeIcon(tileOverrides.optString("header_icon"), Icons.Filled.School)
    val headerImg = tileOverrides.optString("header_img").trim()
    val hubIcon = resolveHomeIcon(tileOverrides.optString("hub_icon"), Icons.Filled.AutoAwesome)
    val hubImg = tileOverrides.optString("hub_img").trim()
    val annIcon = resolveHomeIcon(tileOverrides.optString("ann_icon"), Icons.Filled.Campaign)
    val annImg = tileOverrides.optString("ann_img").trim()

    val greetingPrefixText = tileOverrides.optString("greeting_prefix").takeIf { it.isNotBlank() } ?: "नमस्ते"
    val heroBadgeText = homeConfig?.heroBadge?.takeIf { it.isNotBlank() } ?: "SUPER RAS • राजस्थान दर्शन"
    val heroSubtitleText = homeConfig?.heroSubtitle?.takeIf { it.isNotBlank() } ?: "Keep going!"
    val hubTitleText = homeConfig?.hubTitle?.takeIf { it.isNotBlank() } ?: "Super Hub"
    val hubSubtitleText = homeConfig?.hubSubtitle?.takeIf { it.isNotBlank() } ?: "10 Power Tools"
    val announcementText = homeConfig?.announcement.orEmpty().trim()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        // Subtle Royal Minimal Navy & antique-gold ambient sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SaffronGold.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A2D5C).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.35f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.14f, h * 0.35f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Royal Minimal Navy & Gold Executive Top Header
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = homeDarkCardBg,
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.35f)),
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
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                }
                                .clip(CircleShape)
                                .border(1.5.dp, SaffronGold, CircleShape)
                                .bounceClick(onClick = onOpenProfileEdit)
                                .testTag("student_avatar_button")
                        ) {
                            val photoModel = userPhotoUrl?.takeIf { it.isNotBlank() }
                            if (photoModel != null) {
                                SmartImage(
                                    model = photoModel,
                                    contentDescription = "Edit Student Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.img_student_avatar),
                                    contentDescription = "Edit Student Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(modifier = Modifier.bounceClick(onClick = onOpenProfileEdit)) {
                            Text(
                                text = "$greetingPrefixText, ${userName.ifBlank { "Student" }}!",
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (userDistrict.isNotBlank()) {
                                Text(
                                    text = "📍 $userDistrict • Tap to Edit Profile",
                                    fontSize = 10.sp,
                                    color = SkyBlueGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        com.example.ui.components.SmartIconView(
                                            imageUrl = headerImg,
                                            fallbackIcon = headerIcon,
                                            contentDescription = null,
                                            tint = WarmGold,
                                            modifier = Modifier.size(if (headerImg.isNotBlank()) 16.dp else 12.dp),
                                            cornerRadiusDp = 4
                                        )
                                        val pillLabel = if (selectedExams.size > 1) {
                                            "${activeExam.shortBadge} +${selectedExams.size - 1} ▾"
                                        } else {
                                            "${activeExam.shortBadge} ▾"
                                        }
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmGold,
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
                                    tint = Color.White,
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
                                tint = DarkOrangeGlow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Global Smart Search Pill
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clickable { onOpenSearch() }
                    .testTag("home_global_search_pill")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Global Search", tint = SaffronGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Search batches, PDFs, PYQs, MCQs & Toppers...",
                        color = ObsidianTextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = SaffronGold.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }

        // Calm Announcement Strip (Admin editable across all devices!)
        if (announcementText.isNotBlank() || !homeConfig?.heroTitle.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = homeDarkCardBg,
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.example.ui.components.SmartIconView(
                            imageUrl = annImg,
                            fallbackIcon = annIcon,
                            contentDescription = "Announcement",
                            tint = glowColor1,
                            modifier = Modifier
                                .size(if (annImg.isNotBlank()) 28.dp else 22.dp)
                                .graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                },
                            cornerRadiusDp = 6
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (!homeConfig?.heroTitle.isNullOrBlank()) {
                                Text(
                                    text = homeConfig?.heroTitle.orEmpty(),
                                    fontFamily = DevanagariFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = Color.White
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

        // Continue Learning & Live Exam Countdown Strip (Royal Minimal Navy & Gold)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = homeDarkCardBg,
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Countdown Pill
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SaffronGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = "Exam Countdown", tint = SaffronGold, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = "$daysLeftToExam Days Left",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ObsidianTextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Streak ${stats.streakDays}d • ${stats.xpPoints} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }

                        // Daily Target Ring
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DailyTargetRing(completedMinutes = stats.todayMinutes, goalMinutes = stats.dailyGoalMinutes, size = 44.dp)
                            Column {
                                Text(
                                    text = "${stats.todayMinutes}/${stats.dailyGoalMinutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ObsidianTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(heroSubtitleText, style = MaterialTheme.typography.labelSmall, color = ObsidianTextSecondary, maxLines = 1)
                            }
                        }
                    }

                    if (liveLecture != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJoinLiveClass(liveLecture) }
                                .testTag("home_continue_learning_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(SaffronGold.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Resume Lecture", tint = SaffronGold, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (liveLecture.isLive) "LIVE NOW • CONTINUE" else "CONTINUE LEARNING",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (liveLecture.isLive) RoseAlert else SaffronGold
                                    )
                                    Text(
                                        text = liveLecture.title,
                                        color = ObsidianTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Resume",
                                    color = Color(0xFF091022),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SaffronGold)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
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

        // Quick Discovery Row (New Interactive Learning Modes)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickDiscoveryPill("Map Quiz", Icons.Filled.Map, SaffronGold, "home_chip_map_quiz", onOpenMapQuiz)
                QuickDiscoveryPill("Flashcards", Icons.Filled.Style, ElectricCyan, "home_chip_flashcards", onOpenFlashcards)
                QuickDiscoveryPill("Audio Revision", Icons.Filled.Headphones, EmeraldNeon, "home_chip_audio_rev", onOpenAudioRevision)
                QuickDiscoveryPill("Callback", Icons.Filled.SupportAgent, WarmGold, "home_chip_callback", onOpenCallback)
            }
        }

        // Pro Coaching Services Hub Entry Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF142142), Color(0xFF0E1730), Color(0xFF1A254B))
                        )
                    )
                    .border(
                        1.dp,
                        SaffronGold.copy(alpha = 0.50f),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { onOpenProServices() }
                    .testTag("home_pro_services_banner")
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SaffronGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = "Pro Coaching Suite",
                            tint = SaffronGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pro Coaching & Scholarship",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianTextPrimary
                        )
                        Text(
                            text = "Admit Card • Toppers Copy • PYQs • Rank • Support",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianTextSecondary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(SaffronGold)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "OPEN",
                            color = Color(0xFF091022),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Bento-Grid Feature Hub Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.SmartIconView(
                        imageUrl = hubImg,
                        fallbackIcon = hubIcon,
                        contentDescription = null,
                        tint = glowColor1,
                        modifier = Modifier
                            .size(if (hubImg.isNotBlank()) 26.dp else 22.dp)
                            .graphicsLayer {
                                scaleX = badgePulse
                                scaleY = badgePulse
                            },
                        cornerRadiusDp = 6
                    )
                    Text(
                        text = hubTitleText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = hubSubtitleText,
                        style = MaterialTheme.typography.labelLarge,
                        color = glowColor2,
                        fontWeight = FontWeight.Bold
                    )
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = {
                                if (onOpenCustomizer != null) onOpenCustomizer() else showEditHomeDialog = true
                            },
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

        // 2-Column Continuously Animated Colorful Bento Grid (All 10 tiles: Title, Subtitle, Icon & Colors customizable by Admin across ALL phones!)
        item {
            val (c0a, c0b) = tileColors(0)
            val (c1a, c1b) = tileColors(1)
            val (c2a, c2b) = tileColors(2)
            val (c3a, c3b) = tileColors(3)
            val (c4a, c4b) = tileColors(4)
            val (c5a, c5b) = tileColors(5)
            val (c6a, c6b) = tileColors(6)
            val (c7a, c7b) = tileColors(7)
            val (c8a, c8b) = tileColors(8)
            val (c9a, c9b) = tileColors(9)
            val tiles = listOf(
                BentoTile(tileTitle(0, "My Courses"), tileSub(0, "Enroll Once • Study Forever"), tileIcon(0, "play"), c0a, c0b, tileImg(0)) { onNavigateTab(MainTab.BATCHES) },
                BentoTile(tileTitle(1, "Test Series"), tileSub(1, "Live Mocks • Instant Rank"), tileIcon(1, "quiz"), c1a, c1b, tileImg(1)) { onNavigateTab(MainTab.TESTS) },
                BentoTile(tileTitle(2, "Daily Current Affairs"), tileSub(2, "Rajasthan • National • Saved"), tileIcon(2, "news"), c2a, c2b, tileImg(2)) { onOpenCurrentAffairs() },
                BentoTile(tileTitle(3, "Digital E-Library"), tileSub(3, "PDFs • Audio • Mind Maps"), tileIcon(3, "book"), c3a, c3b, tileImg(3)) { onNavigateTab(MainTab.LIBRARY) },
                BentoTile(tileTitle(4, "AI Copy Checker"), tileSub(4, "Red-Pen Mains Marks"), tileIcon(4, "edit_note"), c4a, c4b, tileImg(4)) { onOpenMainsEval() },
                BentoTile(tileTitle(5, "AI Trick Maker"), tileSub(5, "Hindi Memory Tricks"), tileIcon(5, "brain"), c5a, c5b, tileImg(5)) { onNavigateTool(ToolDestination.TRICK_MAKER) },
                BentoTile(tileTitle(6, "156 Flowcharts"), tileSub(6, "One-by-One Animated Notes"), tileIcon(6, "tree"), c6a, c6b, tileImg(6)) { onOpenFlowcharts() },
                BentoTile(tileTitle(7, "Pink OMR Studio"), tileSub(7, "Ink-pen Bubble Sheet"), tileIcon(7, "grid"), c7a, c7b, tileImg(7)) { onOpenOmr() },
                BentoTile(tileTitle(8, "AI Test Generator"), tileSub(8, "Smart AI MCQs"), tileIcon(8, "spark"), c8a, c8b, tileImg(8)) { onNavigateTool(ToolDestination.AI_TEST_GEN) },
                BentoTile(tileTitle(9, "1v1 Battle & Drills"), tileSub(9, "25–50 AI Qs • 30s Real-Time"), tileIcon(9, "bolt"), c9a, c9b, tileImg(9)) { onNavigateTool(ToolDestination.CHALLENGER) }
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tiles.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { colIdx, tile ->
                            val shift = (rowIdx * 2 + colIdx) % 3
                            val cardGlowA = when (shift) {
                                0 -> glowColor1
                                1 -> glowColor2
                                else -> glowColor3
                            }
                            val cardGlowB = when (shift) {
                                0 -> glowColor2
                                1 -> glowColor4
                                else -> glowColor1
                            }
                            BentoCard(
                                tile = tile,
                                glowA = cardGlowA,
                                glowB = cardGlowB,
                                iconPulse = badgePulse,
                                iconFloatY = if ((rowIdx + colIdx) % 2 == 0) floatWave else -floatWave,
                                shimmerSweep = shimmerSweep,
                                modifier = Modifier.weight(1f)
                            )
                        }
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
            onOpenFlowcharts = {
                showEditHomeDialog = false
                onOpenFlowcharts()
            },
            onOpenAdmin = {
                showEditHomeDialog = false
                onOpenAdmin()
            },
            onDismiss = { showEditHomeDialog = false }
        )
    }
}

private val HOME_ICON_CHOICES: List<Pair<String, ImageVector>> = listOf(
    "play" to Icons.Filled.PlayCircleFilled,
    "quiz" to Icons.Filled.Quiz,
    "news" to Icons.Filled.Newspaper,
    "book" to Icons.Filled.MenuBook,
    "edit_note" to Icons.Filled.EditNote,
    "brain" to Icons.Filled.Psychology,
    "tree" to Icons.Filled.AccountTree,
    "grid" to Icons.Filled.GridOn,
    "spark" to Icons.Filled.AutoAwesome,
    "bolt" to Icons.Filled.Bolt,
    "school" to Icons.Filled.School,
    "star" to Icons.Filled.Star,
    "rocket" to Icons.Filled.RocketLaunch,
    "trophy" to Icons.Filled.EmojiEvents,
    "fire" to Icons.Filled.LocalFireDepartment,
    "flag" to Icons.Filled.Flag,
    "shield" to Icons.Filled.Security,
    "campaign" to Icons.Filled.Campaign,
)

private val HOME_COLOR_THEMES: List<Pair<Color, Color>> = listOf(
    RoyalBlue to DeepIndigo,
    Color(0xFF7C3AED) to Color(0xFFEC4899),
    Color(0xFF0284C7) to Color(0xFF0D9488),
    EmeraldNeon to TealGlow,
    Color(0xFFDC2626) to Color(0xFF9D174D),
    CyberViolet to MagentaPulse,
    SaffronGold to AmberFire,
    AmberFire to GradientOrangeRed,
    RoyalBlueLight to CyberViolet,
    TealGlow to EmeraldDark,
)

private fun resolveHomeIcon(key: String, fallback: ImageVector): ImageVector =
    HOME_ICON_CHOICES.firstOrNull { it.first == key }?.second ?: fallback

@Composable
private fun HomeIconPickerRow(
    selectedKey: String,
    onSelectKey: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HOME_ICON_CHOICES.forEach { (key, icon) ->
            val selected = selectedKey == key
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) SaffronGold else Color.White.copy(alpha = 0.08f))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectKey(key) }
                    .testTag("home_icon_pick_$key"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = key,
                    tint = if (selected) Color(0xFF1A0918) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeColorPickerRow(
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HOME_COLOR_THEMES.forEachIndexed { idx, (c1, c2) ->
            val selected = selectedIndex.mod(HOME_COLOR_THEMES.size) == idx
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(c1, c2)))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
                    .clickable { onSelectIndex(idx) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected Color", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun HomeConfigEditorDialog(
    currentConfig: CloudHomeConfig?,
    onSave: (String, String, String, String, String, String, String) -> Unit,
    onOpenFlowcharts: () -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val existingTiles = remember(currentConfig?.tileOverridesJson) {
        runCatching { JSONObject(currentConfig?.tileOverridesJson?.ifBlank { "{}" } ?: "{}") }
            .getOrDefault(JSONObject())
    }
    var greetingPrefix by remember { mutableStateOf(existingTiles.optString("greeting_prefix").ifBlank { "नमस्ते" }) }
    var headerIconKey by remember { mutableStateOf(existingTiles.optString("header_icon").ifBlank { "school" }) }
    var hubIconKey by remember { mutableStateOf(existingTiles.optString("hub_icon").ifBlank { "spark" }) }
    var annIconKey by remember { mutableStateOf(existingTiles.optString("ann_icon").ifBlank { "campaign" }) }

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
    val defaultIconKeys = listOf("play", "quiz", "news", "book", "edit_note", "brain", "tree", "grid", "spark", "bolt")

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
    val tileIconKeys = remember {
        mutableStateListOf<String>().apply {
            for (i in 0 until 10) add(existingTiles.optString("t${i}_icon").ifBlank { defaultIconKeys[i] })
        }
    }
    val tileColorIndices = remember {
        mutableStateListOf<Int>().apply {
            for (i in 0 until 10) add(existingTiles.optInt("t${i}_color", i))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("✏️ Edit Entire Home Screen (All Phones)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(onClick = onOpenFlowcharts, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Edit Flowcharts", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(onClick = onOpenAdmin, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Full Admin CMS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Header, Icons & Banner (Syncs to All Phones)", fontWeight = FontWeight.Bold, color = ElectricCyan, fontSize = 12.sp)
                Text("Top Header Exam Badge Icon", fontSize = 11.sp, color = WarmGold)
                HomeIconPickerRow(selectedKey = headerIconKey, onSelectKey = { headerIconKey = it })
                Text("Hub Section Icon", fontSize = 11.sp, color = WarmGold)
                HomeIconPickerRow(selectedKey = hubIconKey, onSelectKey = { hubIconKey = it })
                Text("Announcement Strip Icon", fontSize = 11.sp, color = WarmGold)
                HomeIconPickerRow(selectedKey = annIconKey, onSelectKey = { annIconKey = it })

                OutlinedTextField(value = greetingPrefix, onValueChange = { greetingPrefix = it }, label = { Text("Greeting Prefix (e.g. नमस्ते / जय हिन्द)") }, singleLine = true)
                OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { Text("Top Banner Title (Optional)") }, singleLine = true)
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Live Announcement Text") }, minLines = 2)
                OutlinedTextField(value = heroBadge, onValueChange = { heroBadge = it }, label = { Text("Slider Footer Badge") }, singleLine = true)
                OutlinedTextField(value = heroSubtitle, onValueChange = { heroSubtitle = it }, label = { Text("Streak Motivation Text") }, singleLine = true)
                OutlinedTextField(value = hubTitle, onValueChange = { hubTitle = it }, label = { Text("Hub Section Title") }, singleLine = true)
                OutlinedTextField(value = hubSubtitle, onValueChange = { hubSubtitle = it }, label = { Text("Hub Right Subtitle") }, singleLine = true)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Edit All 10 Home Cards (Title, Icon & Color)", fontWeight = FontWeight.Bold, color = SaffronGold, fontSize = 12.sp)
                for (i in 0 until 10) {
                    Text("Card ${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = ElectricCyan)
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
                    Text("Select Card ${i + 1} Icon:", fontSize = 11.sp, color = WarmGold)
                    HomeIconPickerRow(selectedKey = tileIconKeys[i], onSelectKey = { tileIconKeys[i] = it })
                    Text("Select Card ${i + 1} Color:", fontSize = 11.sp, color = WarmGold)
                    HomeColorPickerRow(selectedIndex = tileColorIndices[i], onSelectIndex = { tileColorIndices[i] = it })
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.White.copy(alpha = 0.1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val obj = JSONObject()
                    obj.put("greeting_prefix", greetingPrefix.trim().ifBlank { "नमस्ते" })
                    obj.put("header_icon", headerIconKey)
                    obj.put("hub_icon", hubIconKey)
                    obj.put("ann_icon", annIconKey)
                    for (i in 0 until 10) {
                        obj.put("t${i}_title", tileTitles[i].trim())
                        obj.put("t${i}_sub", tileSubs[i].trim())
                        obj.put("t${i}_icon", tileIconKeys[i])
                        obj.put("t${i}_color", tileColorIndices[i])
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
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Publish to All Phones") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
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
                    .height(212.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.2.dp, SaffronGold.copy(alpha = 0.48f), RoundedCornerShape(22.dp))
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
    val customImageUrl: String = "",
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
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.35f))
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
                    com.example.ui.components.SmartIconView(
                        imageUrl = tile.customImageUrl,
                        fallbackIcon = tile.icon,
                        contentDescription = tile.title,
                        tint = Color.White,
                        modifier = Modifier.size(if (tile.customImageUrl.isNotBlank()) 30.dp else 19.dp),
                        cornerRadiusDp = 8
                    )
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

@Composable
private fun QuickDiscoveryPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, color = ObsidianTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
