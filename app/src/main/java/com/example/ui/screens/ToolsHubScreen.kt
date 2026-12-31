package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.ai.AiTrickCard
import com.example.data.cloud.CloudLiveMatch
import com.example.data.local.BatchEntity
import com.example.data.local.CustomTrackItemEntity
import com.example.data.local.LectureEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.VocabCardEntity
import com.example.ui.components.AiErrorBannerCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.bounceClick
import com.example.ui.theme.*
import com.example.viewmodel.AiQuizUiState
import com.example.viewmodel.AiTrickUiState
import com.example.viewmodel.BattleSessionState
import com.example.viewmodel.SavedTrickItem
import com.example.viewmodel.ToolDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.util.Locale
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun ToolsHubScreen(
    destination: ToolDestination,
    vocabCards: List<VocabCardEntity>,
    questions: List<QuestionEntity>,
    customTrackItems: List<CustomTrackItemEntity>,
    batches: List<BatchEntity> = emptyList(),
    lectures: List<LectureEntity> = emptyList(),
    enrolledBatchIds: Set<Long> = emptySet(),
    customCourseLectureIds: Set<Long> = emptySet(),
    aiQuizState: AiQuizUiState,
    aiTrickState: AiTrickUiState = AiTrickUiState.Idle,
    savedTricks: List<SavedTrickItem> = emptyList(),
    activeExamTitle: String = "RPSC RAS",
    battleSessionState: BattleSessionState = BattleSessionState.Idle,
    currentUid: String = "",
    onStartAiBattle: (topic: String, examTag: String, count: Int, difficulty: String, vsComputerOnly: Boolean) -> Unit = { _, _, _, _, _ -> },
    onObserveLiveMatch: (String) -> Flow<CloudLiveMatch?> = { flowOf(null) },
    onUpdateLiveMatchProgress: (matchId: String, isHost: Boolean, score: Int, answeredCount: Int, markFinished: Boolean) -> Unit = { _, _, _, _, _ -> },
    onSwitchBattleToComputer: () -> Unit = {},
    onResetBattleSession: () -> Unit = {},
    onNavigate: (ToolDestination) -> Unit,
    onToggleVocabMastered: (VocabCardEntity) -> Unit,
    onToggleTrackItem: (CustomTrackItemEntity) -> Unit,
    onToggleEnrollBatch: (BatchEntity) -> Unit = {},
    onToggleCustomCourseLecture: (Long) -> Unit = {},
    onPlayLecture: (LectureEntity) -> Unit = {},
    onOpenCopyChecker: () -> Unit = {},
    onGenerateAiTricks: (String, String, String) -> Unit = { _, _, _ -> },
    onSaveAiTrick: (String, AiTrickCard) -> Unit = { _, _ -> },
    onDeleteSavedTrick: (SavedTrickItem) -> Unit = {},
    onRewardXp: (Int, Int) -> Unit,
    onTriggerConfetti: () -> Unit,
    onGenerateAiTest: (String, String, Int, String) -> Unit,
    onSaveAiQuestions: (List<QuestionEntity>) -> Unit,
    onLaunchAiTest: (List<QuestionEntity>, Boolean) -> Unit,
    onBackToCharts: (() -> Unit)? = null
) {
    var battleOverrideQs by remember { mutableStateOf<List<QuestionEntity>?>(null) }

    if (destination != ToolDestination.HUB) {
        BackHandler {
            battleOverrideQs = null
            onResetBattleSession()
            onNavigate(ToolDestination.HUB)
        }
    } else if (onBackToCharts != null) {
        BackHandler { onBackToCharts() }
    }

    when (destination) {
        ToolDestination.HUB -> ToolsMenuGrid(
            onNavigate = onNavigate,
            onOpenCopyChecker = onOpenCopyChecker,
            onBackToCharts = onBackToCharts
        )
        ToolDestination.SPEED_MATHS -> SpeedMathsWorkoutScreen(
            onBack = { onNavigate(ToolDestination.HUB) },
            onFinished = { xp -> onRewardXp(xp, 10); onTriggerConfetti() }
        )
        ToolDestination.VOCAB -> VocabBoosterScreen(
            cards = vocabCards,
            onBack = { onNavigate(ToolDestination.HUB) },
            onToggleMastered = onToggleVocabMastered
        )
        ToolDestination.CHALLENGER -> ChallengerDrillScreen(
            battleSessionState = battleSessionState,
            activeExamTitle = activeExamTitle,
            currentUid = currentUid,
            overrideQuestions = battleOverrideQs,
            onStartAiBattle = onStartAiBattle,
            onObserveLiveMatch = onObserveLiveMatch,
            onUpdateLiveMatchProgress = onUpdateLiveMatchProgress,
            onSwitchBattleToComputer = onSwitchBattleToComputer,
            onResetBattleSession = onResetBattleSession,
            onBack = {
                battleOverrideQs = null
                onResetBattleSession()
                onNavigate(ToolDestination.HUB)
            },
            onWin = { onRewardXp(120, 15); onTriggerConfetti() }
        )
        ToolDestination.COURSE_BUILDER -> CustomCourseBuilderScreen(
            batches = batches,
            lectures = lectures,
            enrolledBatchIds = enrolledBatchIds,
            customCourseLectureIds = customCourseLectureIds,
            onBack = { onNavigate(ToolDestination.HUB) },
            onToggleEnrollBatch = onToggleEnrollBatch,
            onToggleSelectLecture = onToggleCustomCourseLecture,
            onPlayLecture = onPlayLecture
        )
        ToolDestination.AI_TEST_GEN -> AiTestGeneratorScreen(
            uiState = aiQuizState,
            onBack = { onNavigate(ToolDestination.HUB) },
            onGenerate = onGenerateAiTest,
            onSaveToBank = onSaveAiQuestions,
            onLaunchQuiz = onLaunchAiTest,
            onBattleVsComputer = { qs ->
                battleOverrideQs = qs
                onNavigate(ToolDestination.CHALLENGER)
            }
        )
        ToolDestination.TRICK_MAKER -> AiTrickMakerScreen(
            uiState = aiTrickState,
            savedTricks = savedTricks,
            onBack = { onNavigate(ToolDestination.HUB) },
            onGenerate = onGenerateAiTricks,
            onSaveTrick = onSaveAiTrick,
            onDeleteSavedTrick = onDeleteSavedTrick
        )
    }
}

@Composable
private fun ToolsMenuGrid(
    onNavigate: (ToolDestination) -> Unit,
    onOpenCopyChecker: () -> Unit = {},
    onBackToCharts: (() -> Unit)? = null
) {
    val ext = LocalSuperEduColors.current
    val cards = listOf(
        Triple(ToolDestination.TRICK_MAKER, "AI Trick Maker" to "Funny Hindi Tricks • Acronyms • Voice Speak • Vault", listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF59E0B)) to Icons.Filled.Psychology),
        Triple(ToolDestination.COURSE_BUILDER, "Personal Course Builder" to "Pick Live Batches, Videos & PDFs • Saved Forever", listOf(Color(0xFF0D9488), Color(0xFF06B6D4), Color(0xFF2563EB)) to Icons.Filled.VideoLibrary),
        Triple(ToolDestination.AI_TEST_GEN, "AI Test Generator" to "Smart AI • Instant Quiz / OMR / 1v1", listOf(Color(0xFF6D28D9), Color(0xFFDB2777)) to Icons.Filled.AutoAwesome),
        Triple(ToolDestination.SPEED_MATHS, "Speed Maths Workout" to "Configure +, −, ×, x², x³, √ • Live Combo Timer", listOf(Color(0xFFEA580C), Color(0xFFFACC15)) to Icons.Filled.Bolt),
        Triple(ToolDestination.VOCAB, "PYQ Vocab Booster" to "3D Flashcards • Hindi Meaning • Audio Speak", listOf(Color(0xFF0284C7), Color(0xFF22D3EE)) to Icons.Filled.RecordVoiceOver),
        Triple(ToolDestination.CHALLENGER, "Challenger Drill (1v1)" to "Radar Matchmaking • Live Split Scoreboard", listOf(Color(0xFFBE123C), Color(0xFF7C3AED)) to Icons.Filled.SportsEsports)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBackToCharts != null) {
            item {
                OutlinedButton(
                    onClick = onBackToCharts,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("back_to_flowcharts_btn")
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("← 156 Flowcharts & Short Notes", color = SaffronGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFFBE185D), Color(0xFFD97706))))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("🚀 SUPER RAS AI & Smart Suite", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text("AI Copy Checker • AI Trick Maker • Live Course Builder • 1v1 Drills", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
        // Highlighted #1 AI Copy Checker (Red-Pen) Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().bounceClick(onClick = onOpenCopyChecker).testTag("tool_ai_copy_checker"),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, Color(0xFFFDE047).copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF991B1B), Color(0xFFDC2626), Color(0xFFF97316))))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EditNote, contentDescription = "AI Copy Checker", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("AI Copy Checker (Red-Pen)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFFFDE047)) {
                                Text("NEW", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF450A0A), modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                            }
                        }
                        Text("RAS Mains Copy Upload → Smart AI Red-Pen Marks + Scorecard", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.92f))
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White)
                }
            }
        }
        items(cards) { (dest, textPair, stylePair) ->
            val (title, subtitle) = textPair
            val (gradient, icon) = stylePair
            Surface(
                modifier = Modifier.fillMaxWidth().bounceClick { onNavigate(dest) }.testTag("tool_${dest.name.lowercase()}"),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(gradient)).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(27.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.92f))
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ToolTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("tool_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Tools")
        }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

// 1. SPEED MATHS WORKOUT
@Composable
private fun SpeedMathsWorkoutScreen(onBack: () -> Unit, onFinished: (Int) -> Unit) {
    val allOps = listOf("+", "−", "×", "x²", "x³", "√")
    var selectedOps by remember { mutableStateOf(setOf("+", "−", "×", "x²")) }
    var difficulty by remember { mutableStateOf("Pro") }
    var durationSec by remember { mutableIntStateOf(60) }
    var phase by remember { mutableStateOf("config") } // config, playing, done

    var timeLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var questionText by remember { mutableStateOf("") }
    var answerVal by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf<List<Int>>(emptyList()) }
    var flashFeedback by remember { mutableStateOf<Boolean?>(null) }

    fun nextQuestion() {
        val op = selectedOps.randomOrNull() ?: "+"
        val maxN = when (difficulty) { "Easy" -> 12; "Pro" -> 25; else -> 40 }
        val rng = Random.Default
        val (prompt, ans) = when (op) {
            "+" -> { val a = rng.nextInt(5, maxN * 2); val b = rng.nextInt(5, maxN * 2); "$a + $b = ?" to (a + b) }
            "−" -> { val a = rng.nextInt(maxN, maxN * 3); val b = rng.nextInt(3, maxN); "$a − $b = ?" to (a - b) }
            "×" -> { val a = rng.nextInt(3, maxN / 2 + 4); val b = rng.nextInt(3, 14); "$a × $b = ?" to (a * b) }
            "x²" -> { val a = rng.nextInt(4, if (difficulty == "Easy") 15 else 26); "${a}² = ?" to (a * a) }
            "x³" -> { val a = rng.nextInt(2, 11); "${a}³ = ?" to (a * a * a) }
            else -> { val r = rng.nextInt(4, if (difficulty == "Easy") 16 else 25); "√${r * r} = ?" to r }
        }
        val opts = mutableSetOf(ans)
        while (opts.size < 4) {
            val offset = rng.nextInt(-10, 11)
            if (offset != 0 && ans + offset > 0) opts.add(ans + offset)
        }
        questionText = prompt
        answerVal = ans
        options = opts.shuffled()
    }

    LaunchedEffect(phase) {
        if (phase == "playing") {
            timeLeft = durationSec
            score = 0; attempts = 0; combo = 0
            nextQuestion()
            while (timeLeft > 0 && phase == "playing") {
                delay(1000)
                timeLeft -= 1
            }
            if (phase == "playing") {
                phase = "done"
                onFinished((score * 5).coerceAtLeast(15))
            }
        }
    }

    LaunchedEffect(flashFeedback) {
        if (flashFeedback != null) {
            delay(280)
            flashFeedback = null
        }
    }

    val ext = LocalSuperEduColors.current
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp)) {
        ToolTopBar("⚡ Speed Maths Workout", onBack)
        Spacer(modifier = Modifier.height(8.dp))

        when (phase) {
            "config" -> {
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Select Operations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            allOps.forEach { op ->
                                val active = op in selectedOps
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedOps = if (active && selectedOps.size > 1) selectedOps - op else selectedOps + op
                                    },
                                    label = { Text(op, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text("Difficulty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Easy", "Pro", "Legend").forEach { d ->
                                FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                            }
                        }
                        Text("Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 60, 120).forEach { t ->
                                FilterChip(selected = durationSec == t, onClick = { durationSec = t }, label = { Text("${t}s") })
                            }
                        }
                        Button(
                            onClick = { phase = "playing" },
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_speed_maths_btn"),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200))
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Workout", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
            "playing" -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = RoseAlert.copy(alpha = 0.2f)) {
                        Text("⏱ ${timeLeft}s", style = MaterialTheme.typography.titleSmall, color = RoseAlert, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(shape = RoundedCornerShape(50), color = SaffronGold.copy(alpha = 0.2f)) {
                        Text("🔥 x$combo", style = MaterialTheme.typography.titleSmall, color = SaffronGold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(shape = RoundedCornerShape(50), color = EmeraldNeon.copy(alpha = 0.2f)) {
                        Text("Score: $score", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                val cardBorder = when (flashFeedback) {
                    true -> EmeraldNeon
                    false -> RoseAlert
                    null -> ext.glassBorder
                }
                GlassCard(cornerRadius = 26.dp, borderColor = cardBorder, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(questionText, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                options.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { opt ->
                            Button(
                                onClick = {
                                    attempts += 1
                                    if (opt == answerVal) {
                                        score += 1; combo += 1; flashFeedback = true
                                    } else {
                                        combo = 0; flashFeedback = false
                                    }
                                    nextQuestion()
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier.weight(1f).height(64.dp)
                            ) {
                                Text("$opt", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = { phase = "done" }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Finish Early") }
            }
            else -> {
                val acc = if (attempts == 0) 0 else (score * 100 / attempts)
                GlassCard(cornerRadius = 24.dp, borderColor = EmeraldNeon, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(54.dp))
                        Text("Workout Complete!", style = MaterialTheme.typography.headlineMedium)
                        Text("$score / $attempts Correct • $acc% Accuracy", style = MaterialTheme.typography.titleMedium, color = EmeraldNeon)
                        Text("XP Awarded: +${(score * 5).coerceAtLeast(15)} XP", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                        Button(onClick = { phase = "config" }, shape = RoundedCornerShape(20.dp)) { Text("Play Again") }
                    }
                }
            }
        }
    }
}

// 2. PYQ VOCAB BOOSTER (3D FLIP + ANDROID TTS)
@Composable
private fun VocabBoosterScreen(
    cards: List<VocabCardEntity>,
    onBack: () -> Unit,
    onToggleMastered: (VocabCardEntity) -> Unit
) {
    val context = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.UK
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    LaunchedEffect(isSpeaking) {
        if (isSpeaking) {
            delay(1300)
            isSpeaking = false
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardFlip"
    )
    val card = cards.getOrNull(index)
    val eq = rememberInfiniteTransition(label = "vocabEq")
    val bar by eq.animateFloat(0.25f, 1f, infiniteRepeatable(tween(300), RepeatMode.Reverse), label = "bar")
    val ext = LocalSuperEduColors.current

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp)) {
        ToolTopBar("📖 PYQ Vocab Booster", onBack)
        if (card == null) {
            Text("No vocab cards loaded.")
            return
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Card ${index + 1} / ${cards.size}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
            Text("${cards.count { it.isMastered }} mastered", style = MaterialTheme.typography.labelLarge, color = EmeraldNeon)
        }
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .graphicsLayer { rotationY = rotation; cameraDistance = 12f * density }
                .bounceClick { isFlipped = !isFlipped }
                .testTag("vocab_flip_card")
        ) {
            if (rotation <= 90f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(RoyalBlue, DeepIndigo, CyberViolet)))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = WarmGold) {
                            Text(card.examTag, style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F1200), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                        Text(card.word, style = MaterialTheme.typography.displayLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text("Tap card to flip for Hindi meaning & Synonyms", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF0F172A))))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(card.hindiMeaning, fontFamily = DevanagariFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WarmGold)
                        Text("Synonyms: ${card.synonyms}", style = MaterialTheme.typography.bodyMedium, color = EmeraldNeon)
                        Text("Antonyms: ${card.antonyms}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFDA4AF))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        Text("\"${card.exampleSentence}\"", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    isSpeaking = true
                    tts.speak(card.word, TextToSpeech.QUEUE_FLUSH, null, "vocab_${card.id}")
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF082F49)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(52.dp).testTag("vocab_pronounce_btn")
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = "Pronounce Word")
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSpeaking) "Playing..." else "Pronounce", fontWeight = FontWeight.Bold)
            }
            if (isSpeaking) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(26.dp)) {
                    repeat(4) { i ->
                        Box(modifier = Modifier.width(4.dp).height((8 + i * 4 * bar).dp).clip(CircleShape).background(SaffronGold))
                    }
                }
            }
            FilledTonalButton(
                onClick = { onToggleMastered(card) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(if (card.isMastered) Icons.Filled.CheckCircle else Icons.Filled.StarOutline, contentDescription = null, tint = EmeraldNeon)
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (card.isMastered) "Mastered" else "Master")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = { isFlipped = false; index = (index - 1 + cards.size) % cards.size }, shape = RoundedCornerShape(16.dp)) {
                Text("Previous")
            }
            Button(onClick = { isFlipped = false; index = (index + 1) % cards.size }, shape = RoundedCornerShape(16.dp)) {
                Text("Next Word →")
            }
        }
    }
}

// 3. CHALLENGER DRILL (25–50 AI QUESTIONS • 2-PLAYER REAL-TIME SYNC OR 30s COMPUTER)
@Composable
private fun ChallengerDrillScreen(
    battleSessionState: BattleSessionState,
    activeExamTitle: String,
    currentUid: String,
    overrideQuestions: List<QuestionEntity>?,
    onStartAiBattle: (topic: String, examTag: String, count: Int, difficulty: String, vsComputerOnly: Boolean) -> Unit,
    onObserveLiveMatch: (String) -> Flow<CloudLiveMatch?>,
    onUpdateLiveMatchProgress: (matchId: String, isHost: Boolean, score: Int, answeredCount: Int, markFinished: Boolean) -> Unit,
    onSwitchBattleToComputer: () -> Unit,
    onResetBattleSession: () -> Unit,
    onBack: () -> Unit,
    onWin: () -> Unit
) {
    val ext = LocalSuperEduColors.current
    var topicInput by remember { mutableStateOf("Rajasthan GK & $activeExamTitle") }
    var difficulty by remember { mutableStateOf("Moderate") }
    var questionCount by remember { mutableIntStateOf(25) }

    val radar = rememberInfiniteTransition(label = "radar")
    val radiusFrac by radar.animateFloat(0.1f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "rad")

    DisposableEffect(Unit) {
        onDispose { onResetBattleSession() }
    }

    val effectiveReady: BattleSessionState.Ready? = remember(battleSessionState, overrideQuestions) {
        when {
            overrideQuestions != null && overrideQuestions.isNotEmpty() -> BattleSessionState.Ready(
                matchId = "",
                isHost = true,
                opponentName = "SuperEdu AI Bot",
                isComputerMode = true,
                questions = overrideQuestions,
                topic = activeExamTitle
            )
            battleSessionState is BattleSessionState.Ready -> battleSessionState
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        ToolTopBar("⚔️ 1v1 AI Battle Arena", onBack)

        when {
            effectiveReady == null && battleSessionState is BattleSessionState.Generating -> {
                Spacer(modifier = Modifier.height(24.dp))
                GlassCard(
                    cornerRadius = 26.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = SaffronGold,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(54.dp)
                        )
                        Text(
                            "🤖 AI Generating Battle Questions...",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            battleSessionState.progressText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Min 25 – Max 50 exam-grade questions AI bana raha hai, uske baad battle start hogi!",
                            fontFamily = DevanagariFontFamily,
                            fontSize = 12.sp,
                            color = ext.subtleText,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = onResetBattleSession,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }

            effectiveReady == null -> {
                // LOBBY: Topic + Difficulty + 25–50 Questions + Find Live Player / Instant Computer
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(RoyalBlue, CyberViolet, MagentaPulse)))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "⚔️ Real-Time 1v1 Battle Arena",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "25–50 AI Questions • 30s Real-Time Timer • 2 Players or Computer Bot",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }

                    if (battleSessionState is BattleSessionState.Error) {
                        AiErrorBannerCard(message = battleSessionState.message)
                    }

                    GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = { Text("Battle Topic / Subject") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("battle_topic_input")
                            )

                            Text("Difficulty", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Moderate", "Hard (RAS Mains)").forEach { diff ->
                                    FilterChip(
                                        selected = difficulty == diff,
                                        onClick = { difficulty = diff },
                                        label = { Text(diff, fontSize = 12.sp) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Questions (Min 25 – Max 50)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Surface(shape = RoundedCornerShape(50), color = SaffronGold) {
                                    Text(
                                        "$questionCount Qs",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1F1200),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Slider(
                                value = questionCount.toFloat(),
                                onValueChange = { questionCount = it.toInt().coerceIn(25, 50) },
                                valueRange = 25f..50f,
                                steps = 24,
                                modifier = Modifier.fillMaxWidth().testTag("battle_count_slider")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(25, 30, 40, 50).forEach { preset ->
                                    FilterChip(
                                        selected = questionCount == preset,
                                        onClick = { questionCount = preset },
                                        label = { Text("$preset Qs", fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }
                    }

                    // Mode 1: AI Generate -> Live 2-Player Matchmaking (with Computer Fallback)
                    GlassCard(
                        cornerRadius = 22.dp,
                        borderColor = ElectricCyan.copy(alpha = 0.7f),
                        onClick = {
                            onStartAiBattle(topicInput, activeExamTitle, questionCount.coerceIn(25, 50), difficulty, false)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("battle_live_player_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(ElectricCyan.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = "Live Player Battle", tint = ElectricCyan, modifier = Modifier.size(28.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Live 2-Player Battle ($questionCount Qs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Pehle AI $questionCount Qs banayega • 2 players online honge to live sync, varna Computer!", fontFamily = DevanagariFontFamily, fontSize = 11.5.sp, color = ext.subtleText)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = ElectricCyan)
                        }
                    }

                    // Mode 2: AI Generate -> Instant Battle vs Computer (30s Real-Time)
                    GlassCard(
                        cornerRadius = 22.dp,
                        borderColor = SaffronGold.copy(alpha = 0.75f),
                        onClick = {
                            onStartAiBattle(topicInput, activeExamTitle, questionCount.coerceIn(25, 50), difficulty, true)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("battle_computer_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(SaffronGold.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.SmartToy, contentDescription = "Battle vs Computer", tint = SaffronGold, modifier = Modifier.size(28.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Instant Battle vs Computer ($questionCount Qs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Har question par 30-second live countdown • Computer udhar se live answer dega!", fontFamily = DevanagariFontFamily, fontSize = 11.5.sp, color = ext.subtleText)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SaffronGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(140.dp))
                }
            }

            else -> {
                // READY STATE: Either Waiting Radar (2-player room open) OR Live 30s Battle OR Result
                val liveMatch by remember(effectiveReady.matchId) {
                    onObserveLiveMatch(effectiveReady.matchId)
                }.collectAsState(initial = null)

                val isWaitingForGuest = !effectiveReady.isComputerMode &&
                    effectiveReady.matchId.isNotBlank() &&
                    effectiveReady.isHost &&
                    (liveMatch == null || liveMatch?.status == "waiting")

                if (isWaitingForGuest) {
                    var radarWaitSec by remember(effectiveReady.matchId) { mutableIntStateOf(15) }
                    LaunchedEffect(effectiveReady.matchId, isWaitingForGuest) {
                        radarWaitSec = 15
                        while (radarWaitSec > 0 && isWaitingForGuest) {
                            delay(1000L)
                            radarWaitSec -= 1
                        }
                        if (isWaitingForGuest && radarWaitSec == 0) {
                            onSwitchBattleToComputer()
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(190.dp)) {
                                val maxR = size.minDimension / 2f
                                drawCircle(ElectricCyan.copy(alpha = 0.25f), maxR * 0.4f, style = Stroke(2.dp.toPx()))
                                drawCircle(ElectricCyan.copy(alpha = 0.25f), maxR * 0.7f, style = Stroke(2.dp.toPx()))
                                drawCircle(ElectricCyan.copy(alpha = 0.25f), maxR, style = Stroke(2.dp.toPx()))
                                drawCircle(SaffronGold.copy(alpha = 1f - radiusFrac), maxR * radiusFrac, style = Stroke(4.dp.toPx()))
                                drawCircle(EmeraldNeon, 10.dp.toPx(), Offset(center.x, center.y))
                            }
                        }
                        Text(
                            "✓ AI Prepared ${effectiveReady.questions.size} Questions!",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldNeon,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SaffronGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                "Waiting for 2nd Live Player • Computer auto-join in ${radarWaitSec}s",
                                fontSize = 12.sp,
                                color = WarmGold,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            "2 players online honge to dono ka real-time match chalega — warna ${radarWaitSec}s mein automatically Computer se 30s/Q battle shuru hogi!",
                            fontFamily = DevanagariFontFamily,
                            fontSize = 12.sp,
                            color = ext.subtleText,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onSwitchBattleToComputer,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("fallback_play_computer_btn")
                        ) {
                            Icon(Icons.Filled.SmartToy, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Start vs Computer Now (30s Timer)", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onResetBattleSession,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel Room")
                        }
                    }
                } else {
                    // ACTIVE BATTLE OR FINAL RESULT
                    val battleQs = effectiveReady.questions
                    var qIndex by remember(effectiveReady) { mutableIntStateOf(0) }
                    var myScore by remember(effectiveReady) { mutableIntStateOf(0) }
                    var compScore by remember(effectiveReady) { mutableIntStateOf(0) }
                    var compAnsweredThisQ by remember(effectiveReady) { mutableStateOf(false) }
                    var compStatusText by remember(effectiveReady) { mutableStateOf("Thinking...") }
                    var userLockedThisQ by remember(effectiveReady) { mutableStateOf(false) }
                    var lastUserChoice by remember(effectiveReady) { mutableIntStateOf(-1) }
                    var timedOutThisQ by remember(effectiveReady) { mutableStateOf(false) }
                    var secondsLeft by remember(effectiveReady) { mutableIntStateOf(30) }
                    var showResult by remember(effectiveReady) { mutableStateOf(false) }
                    var winRewarded by remember(effectiveReady) { mutableStateOf(false) }

                    val resolvedOppName = when {
                        effectiveReady.isComputerMode -> "SuperEdu AI Bot"
                        effectiveReady.isHost -> liveMatch?.guestName?.ifBlank { effectiveReady.opponentName } ?: effectiveReady.opponentName
                        else -> liveMatch?.hostName?.ifBlank { effectiveReady.opponentName } ?: effectiveReady.opponentName
                    }

                    val resolvedOppScore = when {
                        effectiveReady.isComputerMode -> compScore
                        effectiveReady.isHost -> (liveMatch?.guestScore ?: 0L).toInt()
                        else -> (liveMatch?.hostScore ?: 0L).toInt()
                    }

                    val resolvedOppAnswered = when {
                        effectiveReady.isComputerMode -> if (compAnsweredThisQ) qIndex + 1 else qIndex
                        effectiveReady.isHost -> (liveMatch?.guestAnsweredCount ?: 0L).toInt()
                        else -> (liveMatch?.hostAnsweredCount ?: 0L).toInt()
                    }

                    val resolvedOppStatus = when {
                        effectiveReady.isComputerMode -> compStatusText
                        resolvedOppAnswered > qIndex -> "Answered Q${qIndex + 1} ✓"
                        else -> "Solving ($resolvedOppAnswered/${battleQs.size})..."
                    }

                    // Per-question REAL-TIME 30-second countdown (30 -> 0) + Live Computer turn
                    LaunchedEffect(qIndex, effectiveReady, showResult) {
                        if (!showResult && qIndex < battleQs.size) {
                            userLockedThisQ = false
                            lastUserChoice = -1
                            timedOutThisQ = false
                            secondsLeft = 30
                            compAnsweredThisQ = false
                            compStatusText = if (effectiveReady.isComputerMode) "Solving (within 30s)..." else "Reading..."

                            val botAnswerAtSecLeft = Random.nextInt(5, 24) // Computer answers between 6s and 25s elapsed
                            while (secondsLeft > 0 && !showResult) {
                                delay(1000L)
                                secondsLeft -= 1
                                if (effectiveReady.isComputerMode && !compAnsweredThisQ && secondsLeft <= botAnswerAtSecLeft) {
                                    compAnsweredThisQ = true
                                    val botCorrect = Random.nextFloat() < 0.68f
                                    if (botCorrect) {
                                        compScore += 20
                                        compStatusText = "Locked (+20) @ ${30 - secondsLeft}s"
                                    } else {
                                        compStatusText = "Locked (0) @ ${30 - secondsLeft}s"
                                    }
                                }
                            }
                            if (secondsLeft == 0 && !userLockedThisQ && !showResult) {
                                userLockedThisQ = true
                                timedOutThisQ = true
                                if (effectiveReady.isComputerMode && !compAnsweredThisQ) {
                                    compAnsweredThisQ = true
                                    val botCorrect = Random.nextFloat() < 0.65f
                                    if (botCorrect) {
                                        compScore += 20
                                        compStatusText = "Locked (+20)"
                                    } else {
                                        compStatusText = "Locked (0)"
                                    }
                                }
                                if (!effectiveReady.isComputerMode && effectiveReady.matchId.isNotBlank()) {
                                    onUpdateLiveMatchProgress(
                                        effectiveReady.matchId,
                                        effectiveReady.isHost,
                                        myScore,
                                        qIndex + 1,
                                        qIndex + 1 >= battleQs.size
                                    )
                                }
                                delay(2000L)
                                if (!showResult) {
                                    if (qIndex + 1 < battleQs.size) {
                                        qIndex += 1
                                    } else {
                                        showResult = true
                                    }
                                }
                            }
                        }
                    }

                    if (showResult || qIndex >= battleQs.size) {
                        val won = myScore >= resolvedOppScore
                        LaunchedEffect(won) {
                            if (won && !winRewarded) {
                                winRewarded = true
                                onWin()
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        GlassCard(
                            cornerRadius = 24.dp,
                            borderColor = if (won) EmeraldNeon else RoseAlert,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (won) Icons.Filled.EmojiEvents else Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = if (won) SaffronGold else RoseAlert,
                                    modifier = Modifier.size(60.dp)
                                )
                                Text(
                                    if (won) "Victory! 🎉" else "Close Match!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "You: $myScore pts  vs  $resolvedOppName: $resolvedOppScore pts",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "${battleQs.size} AI Questions Completed",
                                    fontSize = 12.sp,
                                    color = ElectricCyan
                                )
                                if (won) {
                                    Text("+120 XP Earned!", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                                }
                                Button(
                                    onClick = onResetBattleSession,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Text("Play New Battle", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val q = battleQs[qIndex]
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Live Split Scoreboard + 30s Real-Time Countdown
                            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("YOU", style = MaterialTheme.typography.labelSmall, color = EmeraldNeon, fontWeight = FontWeight.Bold)
                                            Text("$myScore pts", style = MaterialTheme.typography.titleLarge, color = EmeraldNeon, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (secondsLeft <= 7) RoseAlert.copy(alpha = 0.25f) else SaffronGold.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, if (secondsLeft <= 7) RoseAlert else SaffronGold)
                                            ) {
                                                Text(
                                                    "⏱ ${secondsLeft}s / 30s",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (secondsLeft <= 7) RoseAlert else SaffronGold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "Q ${qIndex + 1} / ${battleQs.size}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (effectiveReady.isComputerMode) {
                                                    Icon(Icons.Filled.SmartToy, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(14.dp))
                                                }
                                                Text(resolvedOppName.take(16), style = MaterialTheme.typography.labelSmall, color = RoseAlert, fontWeight = FontWeight.Bold)
                                            }
                                            Text("$resolvedOppScore pts", style = MaterialTheme.typography.titleLarge, color = RoseAlert, fontWeight = FontWeight.ExtraBold)
                                            Text(
                                                resolvedOppStatus,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (compAnsweredThisQ || resolvedOppAnswered > qIndex) WarmGold else ElectricCyan
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (secondsLeft / 30f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                        color = if (secondsLeft <= 7) RoseAlert else ElectricCyan,
                                        trackColor = ext.glassBorder
                                    )
                                }
                            }

                            GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(q.questionText, fontFamily = DevanagariFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)

                                    listOf(q.optionA, q.optionB, q.optionC, q.optionD).forEachIndexed { idx, opt ->
                                        val isSelected = lastUserChoice == idx
                                        val isCorrect = idx == q.correctIndex
                                        val btnBg = when {
                                            userLockedThisQ && isCorrect -> EmeraldNeon.copy(alpha = 0.25f)
                                            userLockedThisQ && isSelected && !isCorrect -> RoseAlert.copy(alpha = 0.25f)
                                            else -> Color.Transparent
                                        }
                                        val btnBorder = when {
                                            userLockedThisQ && isCorrect -> EmeraldNeon
                                            userLockedThisQ && isSelected && !isCorrect -> RoseAlert
                                            else -> ext.glassBorder
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (!userLockedThisQ) {
                                                    userLockedThisQ = true
                                                    lastUserChoice = idx
                                                    if (idx == q.correctIndex) myScore += 20
                                                    if (!effectiveReady.isComputerMode && effectiveReady.matchId.isNotBlank()) {
                                                        onUpdateLiveMatchProgress(
                                                            effectiveReady.matchId,
                                                            effectiveReady.isHost,
                                                            myScore,
                                                            qIndex + 1,
                                                            qIndex + 1 >= battleQs.size
                                                        )
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.2.dp, btnBorder),
                                            colors = ButtonDefaults.outlinedButtonColors(containerColor = btnBg),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                        ) {
                                            Text(opt, fontFamily = DevanagariFontFamily, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                                        }
                                    }

                                    if (userLockedThisQ) {
                                        if (timedOutThisQ) {
                                            Text("⏱️ 30s Time Up! Auto-next in 2s...", fontFamily = DevanagariFontFamily, fontSize = 12.sp, color = RoseAlert, fontWeight = FontWeight.Bold)
                                        }
                                        if (q.explanation.isNotBlank()) {
                                            Text(q.explanation, fontFamily = DevanagariFontFamily, fontSize = 12.sp, color = WarmGold)
                                        }
                                        Button(
                                            onClick = {
                                                // If user advances early before bot's 30s tick fired, resolve bot's turn fairly
                                                if (effectiveReady.isComputerMode && !compAnsweredThisQ) {
                                                    compAnsweredThisQ = true
                                                    if (Random.nextFloat() < 0.65f) {
                                                        compScore += 20
                                                    }
                                                }
                                                if (qIndex + 1 < battleQs.size) {
                                                    qIndex += 1
                                                } else {
                                                    showResult = true
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text(if (qIndex + 1 < battleQs.size) "Next Question →" else "See Final Result", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(140.dp))
                        }
                    }
                }
            }
        }
    }
}

// 4. RANK CALCULATOR
@Composable
private fun RankCalculatorScreen(onBack: () -> Unit) {
    var sheetUrl by remember { mutableStateOf("") }
    var correctInput by remember { mutableStateOf("92") }
    var wrongInput by remember { mutableStateOf("18") }
    var scanning by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(false) }
    val ext = LocalSuperEduColors.current

    LaunchedEffect(scanning) {
        if (scanning) {
            delay(1300)
            scanning = false
            showResult = true
        }
    }

    val correct = correctInput.toIntOrNull()?.coerceIn(0, 150) ?: 92
    val wrong = wrongInput.toIntOrNull()?.coerceIn(0, 150) ?: 18
    val negative = wrong * 0.33f
    val totalScore = (correct * 1.33f - negative).coerceAtLeast(0f)
    val accuracy = if (correct + wrong == 0) 0 else (correct * 100 / (correct + wrong))

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("📊 Rank Calculator", onBack) }
        item {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sheetUrl,
                        onValueChange = { sheetUrl = it },
                        label = { Text("Response Sheet URL (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = correctInput, onValueChange = { correctInput = it }, label = { Text("Correct Qs") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wrongInput, onValueChange = { wrongInput = it }, label = { Text("Wrong Qs") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = { showResult = false; scanning = true },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("scan_rank_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (scanning) "Scanning Answer Key..." else "Calculate Expected Rank")
                    }
                }
            }
        }
        if (scanning) {
            item { ShimmerBox(modifier = Modifier.fillMaxWidth().height(120.dp)) }
        }
        if (showResult && !scanning) {
            item {
                GlassCard(cornerRadius = 22.dp, borderColor = EmeraldNeon.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatPill("Score", String.format("%.2f", totalScore), EmeraldNeon)
                            StatPill("Negative", "-${String.format("%.2f", negative)}", RoseAlert)
                            StatPill("Accuracy", "$accuracy%", ElectricCyan)
                        }
                        HorizontalDivider(color = ext.glassBorder)
                        Text("Category-wise Expected Rank Band", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val ranks = listOf(
                            Triple("GEN", 0.78f, "#${(1400 - totalScore * 6).toInt().coerceAtLeast(12)}"),
                            Triple("OBC", 0.66f, "#${(980 - totalScore * 4.5f).toInt().coerceAtLeast(8)}"),
                            Triple("EWS", 0.52f, "#${(640 - totalScore * 3.1f).toInt().coerceAtLeast(5)}"),
                            Triple("SC/ST", 0.36f, "#${(390 - totalScore * 2f).toInt().coerceAtLeast(3)}")
                        )
                        ranks.forEach { (cat, frac, est) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("Est. Rank $est", style = MaterialTheme.typography.labelLarge, color = WarmGold)
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                    color = if (cat == "GEN") RoyalBlueLight else if (cat == "OBC") EmeraldNeon else SaffronGold,
                                    trackColor = ext.glassBorder
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalSuperEduColors.current.subtleText)
    }
}

// 5. LIVE PERSONAL COURSE BUILDER (Real Batches + Real Videos + Persistent Enrollment!)
@Composable
private fun CustomCourseBuilderScreen(
    batches: List<BatchEntity>,
    lectures: List<LectureEntity>,
    enrolledBatchIds: Set<Long>,
    customCourseLectureIds: Set<Long>,
    onBack: () -> Unit,
    onToggleEnrollBatch: (BatchEntity) -> Unit,
    onToggleSelectLecture: (Long) -> Unit,
    onPlayLecture: (LectureEntity) -> Unit
) {
    var filterMode by remember { mutableStateOf("All") } // All, MyPicks, Free, or Batch ID
    var selectedBatchFilter by remember { mutableStateOf<Long?>(null) }
    val ext = LocalSuperEduColors.current

    val enrolledBatches = remember(batches, enrolledBatchIds) {
        batches.filter { it.isEnrolled || it.id in enrolledBatchIds }
    }
    val mySelectedLectures = remember(lectures, customCourseLectureIds) {
        lectures.filter { it.id in customCourseLectureIds }
    }
    val filteredLectures = remember(lectures, filterMode, selectedBatchFilter, customCourseLectureIds) {
        lectures.filter { lec ->
            when {
                selectedBatchFilter != null -> lec.batchId == selectedBatchFilter
                filterMode == "MyPicks" -> lec.id in customCourseLectureIds
                filterMode == "Free" -> lec.batchId == 0L
                else -> true
            }
        }
    }
    val estMinutes = mySelectedLectures.sumOf { it.durationSec } / 60

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("🎓 Personal Course Builder", onBack) }

        // Colorful Persistent Study Dashboard
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF0284C7), Color(0xFF7C3AED))))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "My Enrolled & Custom Study Course",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        "${enrolledBatches.size} Enrolled Courses • ${mySelectedLectures.size} Selected Videos (~${estMinutes}m) • Saved permanently!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.22f)) {
                            Text("✓ Ek Baar Enroll = Always Saved", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }

        // Section 1: Real Live Courses / Batches
        if (batches.isNotEmpty()) {
            item {
                Text("1. Enroll in Courses (Free • Live Batches)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = SaffronGold)
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    batches.forEachIndexed { idx, batch ->
                        val isEnrolled = batch.isEnrolled || batch.id in enrolledBatchIds
                        val count = lectures.count { it.batchId == batch.id }
                        val grad = when (idx % 4) {
                            0 -> listOf(Color(0xFF1D4ED8), Color(0xFF06B6D4))
                            1 -> listOf(Color(0xFFBE185D), Color(0xFFF97316))
                            2 -> listOf(Color(0xFF6D28D9), Color(0xFFEC4899))
                            else -> listOf(Color(0xFF047857), Color(0xFF10B981))
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(if (isEnrolled) 2.dp else 1.dp, if (isEnrolled) EmeraldNeon else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.width(235.dp)
                        ) {
                            Column(
                                modifier = Modifier.background(Brush.linearGradient(grad)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(batch.targetExam, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFEF08A))
                                Text(batch.title, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$count Lectures • ${batch.teacherName}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.88f), maxLines = 1)
                                Button(
                                    onClick = { onToggleEnrollBatch(batch) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isEnrolled) Color(0xFF052E16) else Color.White,
                                        contentColor = if (isEnrolled) EmeraldNeon else Color(0xFF0F172A)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(if (isEnrolled) Icons.Filled.CheckCircle else Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (isEnrolled) "Enrolled ✓" else "Enroll Free", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Pick Specific Videos & PDFs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. Select Videos / PDFs for Your Course", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = ElectricCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = filterMode == "All" && selectedBatchFilter == null, onClick = { filterMode = "All"; selectedBatchFilter = null }, label = { Text("All (${lectures.size})") })
                    FilterChip(selected = filterMode == "MyPicks", onClick = { filterMode = "MyPicks"; selectedBatchFilter = null }, label = { Text("My Picks (${mySelectedLectures.size})") })
                    FilterChip(selected = filterMode == "Free", onClick = { filterMode = "Free"; selectedBatchFilter = null }, label = { Text("Free Open (${lectures.count { it.batchId == 0L }})") })
                    batches.forEach { b ->
                        FilterChip(
                            selected = selectedBatchFilter == b.id,
                            onClick = { selectedBatchFilter = if (selectedBatchFilter == b.id) null else b.id },
                            label = { Text(b.title.take(16), maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (filteredLectures.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Is filter me koi video nahi hai. Admin panel se naye videos/PDFs jodein ya 'All' select karein!",
                        fontFamily = DevanagariFontFamily,
                        color = ext.subtleText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredLectures, key = { it.id }) { lecture ->
                val isPicked = lecture.id in customCourseLectureIds
                val batchName = if (lecture.batchId == 0L) "Free Open" else batches.find { it.id == lecture.batchId }?.title ?: "Course"
                GlassCard(
                    cornerRadius = 18.dp,
                    borderColor = if (isPicked) EmeraldNeon else ext.glassBorder,
                    onClick = { onToggleSelectLecture(lecture.id) },
                    modifier = Modifier.fillMaxWidth().testTag("course_builder_lecture_${lecture.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(checked = isPicked, onCheckedChange = { onToggleSelectLecture(lecture.id) })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = if (lecture.batchId == 0L) EmeraldNeon.copy(alpha = 0.2f) else RoyalBlue.copy(alpha = 0.2f)) {
                                    Text(batchName.take(18), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (lecture.batchId == 0L) EmeraldNeon else ElectricCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                                if (lecture.youtubeId.isNotBlank() || lecture.videoUrl.isNotBlank()) {
                                    Text("🎥 YT", fontSize = 10.sp, color = RoseAlert, fontWeight = FontWeight.Bold)
                                }
                                if (lecture.pdfUrl.isNotBlank()) {
                                    Text("📄 PDF", fontSize = 10.sp, color = SaffronGold, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(lecture.title, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${lecture.chapterName} • ${lecture.teacherName}", style = MaterialTheme.typography.labelSmall, color = ext.subtleText, maxLines = 1)
                        }
                        FilledIconButton(
                            onClick = { onPlayLecture(lecture) },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldNeon)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Study Video", tint = Color(0xFF052E16))
                        }
                    }
                }
            }
        }
    }
}

// 6. REAL SMART AI TEST GENERATOR
@Composable
private fun AiTestGeneratorScreen(
    uiState: AiQuizUiState,
    onBack: () -> Unit,
    onGenerate: (String, String, Int, String) -> Unit,
    onSaveToBank: (List<QuestionEntity>) -> Unit,
    onLaunchQuiz: (List<QuestionEntity>, Boolean) -> Unit,
    onBattleVsComputer: (List<QuestionEntity>) -> Unit
) {
    var topic by remember { mutableStateOf("Rajasthan 41 Districts & Aravalli") }
    var examTag by remember { mutableStateOf("RPSC RAS") }
    var difficulty by remember { mutableStateOf("Hard (RAS Mains)") }
    var count by remember { mutableIntStateOf(8) }
    val ext = LocalSuperEduColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopBar("🤖 AI Test Generator", onBack) }
        item {
            GlassCard(cornerRadius = 22.dp, borderColor = CyberViolet.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Generate Custom MCQs with Smart AI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ElectricCyan)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Chapter / Topic") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("RPSC RAS", "Sainik", "RMS / RIMC", "JNV", "Class 8–12").forEach { e ->
                            FilterChip(selected = examTag == e, onClick = { examTag = e }, label = { Text(e, fontSize = 11.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("Moderate", "Hard (RAS Mains)").forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d, fontSize = 11.sp) })
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        FilterChip(selected = count == 8, onClick = { count = 8 }, label = { Text("8 Qs", fontWeight = FontWeight.Bold) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Question Count", style = MaterialTheme.typography.labelLarge)
                        Text("$count Questions", fontWeight = FontWeight.ExtraBold, color = WarmGold)
                    }
                    Slider(value = count.toFloat(), onValueChange = { count = it.toInt() }, valueRange = 3f..8f, steps = 4)
                    Button(
                        onClick = { onGenerate(topic, examTag, count, difficulty) },
                        enabled = uiState !is AiQuizUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberViolet),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_ai_test_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState is AiQuizUiState.Loading) "Generating..." else "Generate $count Smart Questions")
                    }
                }
            }
        }

        when (uiState) {
            AiQuizUiState.Idle -> {}
            AiQuizUiState.Loading -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) { ShimmerBox(modifier = Modifier.fillMaxWidth().height(84.dp)) }
                    }
                }
            }
            is AiQuizUiState.Error -> {
                item {
                    AiErrorBannerCard(message = uiState.message)
                }
            }
            is AiQuizUiState.Success -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchQuiz(uiState.questions, true) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF052E16))
                            ) {
                                Text("Open in OMR", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { onSaveToBank(uiState.questions) }, modifier = Modifier.weight(1f)) {
                                Text("Save to Bank")
                            }
                        }
                        Button(
                            onClick = { onBattleVsComputer(uiState.questions) },
                            modifier = Modifier.fillMaxWidth().testTag("ai_quiz_battle_computer_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1F1200)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Battle vs Computer with These Qs", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                items(uiState.questions) { q ->
                    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.questionText, fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("A) ${q.optionA}  •  B) ${q.optionB}", style = MaterialTheme.typography.bodySmall, color = ext.subtleText)
                            Text("C) ${q.optionC}  •  D) ${q.optionD}", style = MaterialTheme.typography.bodySmall, color = ext.subtleText)
                            Text("Answer: ${listOf("A", "B", "C", "D")[q.correctIndex]} — ${q.explanation}", fontFamily = DevanagariFontFamily, fontSize = 12.sp, color = EmeraldNeon)
                        }
                    }
                }
            }
        }
    }
}
