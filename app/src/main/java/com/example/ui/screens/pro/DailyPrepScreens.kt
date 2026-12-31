package com.example.ui.screens.pro

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuestionEntity
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SaffronGold
import com.example.util.ProLocalState
import com.example.util.RasSyllabusCatalog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun StudyPlannerScreen(
    localState: ProLocalState,
    onSetTargetExam: (String, Long) -> Unit,
    onAddTask: (String, String, Int) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onBack: () -> Unit
) {
    var taskTitle by remember { mutableStateOf("") }
    var taskSubject by remember { mutableStateOf("Rajasthan GK") }
    var targetLabel by remember(localState.targetExamLabel) { mutableStateOf(localState.targetExamLabel) }
    var editDays by remember { mutableStateOf("") }

    val daysLeft = max(0L, (localState.targetExamMillis - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
    val dateStr = remember(localState.targetExamMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(localState.targetExamMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Study Planner", "Countdown & daily XP tasks", onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianCard)
                        .border(1.dp, SaffronGold.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(localState.targetExamLabel, color = SaffronGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$daysLeft", color = ObsidianTextPrimary, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                        Text("days left ($dateStr)", color = ObsidianTextSecondary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetLabel,
                            onValueChange = { targetLabel = it },
                            label = { Text("Exam Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = editDays,
                            onValueChange = { editDays = it.filter(Char::isDigit).take(3) },
                            label = { Text("Days") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    Button(
                        onClick = {
                            val d = editDays.toLongOrNull() ?: daysLeft.coerceAtLeast(1L)
                            onSetTargetExam(targetLabel, System.currentTimeMillis() + d * 24L * 60L * 60L * 1000L)
                            editDays = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("planner_save_countdown")
                    ) {
                        Text("Update Exam Countdown", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Add Daily Study Task (+20 XP on finish)", color = ObsidianTextPrimary, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("Task (e.g. Polity Art 12-51)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("planner_task_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = taskSubject,
                            onValueChange = { taskSubject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (taskTitle.isNotBlank()) {
                                    onAddTask(taskTitle, taskSubject, 45)
                                    taskTitle = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF0B0E17)),
                            modifier = Modifier.height(52.dp).testTag("planner_add_task")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add task")
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(localState.tasks, key = { it.id }) { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (task.completed) EmeraldNeon.copy(alpha = 0.1f) else ObsidianCard)
                        .border(1.dp, if (task.completed) EmeraldNeon.copy(alpha = 0.4f) else ObsidianBorder, RoundedCornerShape(16.dp))
                        .clickable { onToggleTask(task.id) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleTask(task.id) }) {
                        Icon(
                            if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Toggle task done",
                            tint = if (task.completed) EmeraldNeon else ObsidianTextSecondary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            color = ObsidianTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text("${task.subject} • ${task.durationMinutes} min", color = ObsidianTextSecondary, fontSize = 12.sp)
                    }
                    IconButton(onClick = { onDeleteTask(task.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = RoseAlert)
                    }
                }
            }
        }
    }
}

@Composable
fun SyllabusTrackerScreen(
    completedIds: Set<String>,
    onToggleTopic: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedPaper by remember { mutableStateOf(RasSyllabusCatalog.papers.first()) }
    val paperTopics = remember(selectedPaper) {
        RasSyllabusCatalog.topics.filter { it.paper == selectedPaper }
    }
    val overallPct = if (RasSyllabusCatalog.topics.isEmpty()) 0f
    else completedIds.size.toFloat() / RasSyllabusCatalog.topics.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar(
            "RAS Syllabus Tracker",
            "${completedIds.size}/${RasSyllabusCatalog.topics.size} topics done (${(overallPct * 100).toInt()}%)",
            onBack
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            LinearProgressIndicator(
                progress = { overallPct.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                color = EmeraldNeon,
                trackColor = ObsidianCard
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RasSyllabusCatalog.papers) { paper ->
                    val active = paper == selectedPaper
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) EmeraldNeon else ObsidianCard)
                            .clickable { selectedPaper = paper }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            paper,
                            color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(paperTopics, key = { it.id }) { topic ->
                val done = topic.id in completedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (done) EmeraldNeon.copy(alpha = 0.12f) else ObsidianCard)
                        .border(1.dp, if (done) EmeraldNeon.copy(alpha = 0.45f) else ObsidianBorder, RoundedCornerShape(14.dp))
                        .clickable { onToggleTopic(topic.id) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = done, onCheckedChange = { onToggleTopic(topic.id) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(topic.unit, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            topic.title,
                            color = ObsidianTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PomodoroTimerScreen(
    totalFocusMinutes: Int,
    onSessionCompleted: (Int) -> Unit,
    onBack: () -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, secondsLeft) {
        if (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        } else if (running && secondsLeft == 0) {
            running = false
            onSessionCompleted(selectedMinutes)
            secondsLeft = selectedMinutes * 60
        }
    }

    val progress = 1f - (secondsLeft.toFloat() / (selectedMinutes * 60).coerceAtLeast(1).toFloat())
    val mm = secondsLeft / 60
    val ss = secondsLeft % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Focus Pomodoro", "Total logged: $totalFocusMinutes min", onBack)

        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(25, 50, 90).forEach { m ->
                    val active = selectedMinutes == m
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) ElectricCyan else ObsidianCard)
                            .clickable {
                                if (!running) {
                                    selectedMinutes = m
                                    secondsLeft = m * 60
                                }
                            }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${m}m",
                            color = if (active) Color(0xFF0B0E17) else ObsidianTextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Box(modifier = Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 22f, cap = StrokeCap.Round)
                    drawArc(
                        color = Color(0xFF1E293B),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ElectricCyan,
                        startAngle = -90f,
                        sweepAngle = (progress * 360f).coerceIn(0f, 360f),
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%02d:%02d".format(mm, ss),
                        color = ObsidianTextPrimary,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (running) "Deep Focus Active" else "Ready to focus",
                        color = ObsidianTextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { running = !running },
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) SaffronGold else EmeraldNeon, contentColor = Color(0xFF0B0E17)),
                    modifier = Modifier.height(52.dp).width(150.dp).testTag("pomodoro_toggle")
                ) {
                    Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        running = false
                        secondsLeft = selectedMinutes * 60
                    },
                    modifier = Modifier.height(52.dp).testTag("pomodoro_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset timer")
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            OutlinedButton(
                onClick = {
                    val elapsed = ((selectedMinutes * 60 - secondsLeft) / 60).coerceAtLeast(1)
                    running = false
                    onSessionCompleted(elapsed)
                    secondsLeft = selectedMinutes * 60
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pomodoro_log_now")
            ) {
                Text("Finish & Log Session Now")
            }
        }
    }
}

@Composable
fun MistakeVaultScreen(
    questions: List<QuestionEntity>,
    onClearMistake: (QuestionEntity) -> Unit,
    onToggleBookmark: (QuestionEntity) -> Unit,
    onRewardXp: (Int, Int) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val vault = remember(questions) { questions.filter { it.isMistake || it.isBookmarked } }
    var sprintActive by remember { mutableStateOf(false) }
    var sprintIndex by remember { mutableIntStateOf(0) }
    var chosenIndex by remember { mutableIntStateOf(-1) }
    var sprintScore by remember { mutableIntStateOf(0) }
    val sprintList = remember(vault, sprintActive) { vault.take(10) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar("Mistake Vault", "${vault.size} saved/wrong MCQs", onBack)

        if (sprintActive && sprintList.isNotEmpty() && sprintIndex < sprintList.size) {
            val q = sprintList[sprintIndex]
            val options = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sprint Q${sprintIndex + 1} / ${sprintList.size} • Score $sprintScore", color = SaffronGold, fontWeight = FontWeight.Bold)
                Text(q.questionText, color = ObsidianTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                options.forEachIndexed { idx, opt ->
                    val bg = when {
                        chosenIndex == -1 -> ObsidianCard
                        idx == q.correctIndex -> EmeraldNeon.copy(alpha = 0.25f)
                        idx == chosenIndex -> RoseAlert.copy(alpha = 0.25f)
                        else -> ObsidianCard
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = chosenIndex == -1) {
                                chosenIndex = idx
                                if (idx == q.correctIndex) {
                                    sprintScore += 1
                                    if (q.isMistake) onClearMistake(q)
                                }
                            }
                            .padding(14.dp)
                    ) {
                        Text("${('A' + idx)}. $opt", color = ObsidianTextPrimary)
                    }
                }
                if (chosenIndex != -1) {
                    if (q.explanation.isNotBlank()) {
                        Text(q.explanation, color = ObsidianTextSecondary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            if (sprintIndex == sprintList.lastIndex) {
                                onRewardXp(sprintScore * 10, 5)
                                onToast("Sprint done! Score $sprintScore/${sprintList.size} (+${sprintScore * 10} XP)")
                                sprintActive = false
                                sprintIndex = 0
                                chosenIndex = -1
                                sprintScore = 0
                            } else {
                                sprintIndex += 1
                                chosenIndex = -1
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF0B0E17)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (sprintIndex == sprintList.lastIndex) "Finish Sprint" else "Next Question", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (vault.isNotEmpty()) {
                item {
                    Button(
                        onClick = {
                            sprintIndex = 0
                            chosenIndex = -1
                            sprintScore = 0
                            sprintActive = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseAlert, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mistake_start_sprint")
                    ) {
                        Text("Start ${vault.size.coerceAtMost(10)}-Q Revision Sprint", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (vault.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Your Mistake Vault is clean! Wrong or bookmarked quiz questions appear here automatically.", color = ObsidianTextSecondary)
                    }
                }
            } else {
                items(vault, key = { it.id }) { q ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = (if (q.isMistake) "MISTAKE" else "SAVED") + " • ${q.subjectTag}",
                                color = if (q.isMistake) RoseAlert else ElectricCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onToggleBookmark(q) }) {
                                Icon(Icons.Default.Bookmark, contentDescription = "Toggle bookmark", tint = SaffronGold)
                            }
                        }
                        Text(q.questionText, color = ObsidianTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Answer: ${listOf(q.optionA, q.optionB, q.optionC, q.optionD).getOrElse(q.correctIndex) { "" }}", color = EmeraldNeon, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
