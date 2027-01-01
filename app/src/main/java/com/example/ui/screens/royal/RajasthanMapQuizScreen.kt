package com.example.ui.screens.royal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.util.RajasthanDivision
import com.example.util.RajasthanMapData
import kotlin.math.hypot

@Composable
fun RajasthanMapQuizScreen(
    onRewardXp: (Int, Int) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var quizMode by remember { mutableStateOf(false) }
    var selectedDiv by remember { mutableStateOf(RajasthanMapData.divisions.first { it.id == "jaipur" }) }
    var quizIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var lastStatus by remember { mutableStateOf<Boolean?>(null) }

    val activePrompt = RajasthanMapData.quizzes[quizIdx % RajasthanMapData.quizzes.size]

    fun pickNearestDivision(nx: Float, ny: Float): RajasthanDivision {
        return RajasthanMapData.divisions.minByOrNull { hypot(it.centerX - nx, it.centerY - ny) }
            ?: RajasthanMapData.divisions.first()
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar(
            title = "Rajasthan Map Quiz",
            subtitle = if (quizMode) "Quiz Score: $score • Tap the right division" else "7 Divisions • Explore forts, rivers & fairs",
            onBack = onBack
        )

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "Explore Facts", true to "Tap Map Quiz").forEach { (isQuiz, label) ->
                val active = quizMode == isQuiz
                Box(
                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (active) SaffronGold else ObsidianCard)
                        .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            quizMode = isQuiz
                            lastStatus = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (active) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (quizMode) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                            .border(1.dp, SaffronGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("QUIZ Q${(quizIdx % RajasthanMapData.quizzes.size) + 1} / ${RajasthanMapData.quizzes.size}", color = SaffronGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Text(activePrompt.question, color = ObsidianTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(310.dp).clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0B142A))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
                        .padding(12.dp)
                ) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(quizMode, quizIdx) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                val tapped = pickNearestDivision(nx, ny)
                                selectedDiv = tapped
                                if (quizMode && lastStatus == null) {
                                    val correct = tapped.id == activePrompt.answerDivisionId
                                    lastStatus = correct
                                    if (correct) {
                                        score += 1
                                        onRewardXp(15, 0)
                                        onToast("Correct! ${tapped.name} (+15 XP)")
                                    } else {
                                        onToast("Oops! You tapped ${tapped.name}")
                                    }
                                }
                            }
                        }
                    ) {
                        RajasthanMapData.divisions.forEach { div ->
                            val isSelected = selectedDiv.id == div.id
                            val fill = when {
                                quizMode && lastStatus == true && div.id == activePrompt.answerDivisionId -> EmeraldNeon.copy(alpha = 0.55f)
                                quizMode && lastStatus == false && div.id == selectedDiv.id -> RoseAlert.copy(alpha = 0.55f)
                                quizMode && lastStatus == false && div.id == activePrompt.answerDivisionId -> EmeraldNeon.copy(alpha = 0.45f)
                                isSelected -> Color(div.colorHex).copy(alpha = 0.55f)
                                else -> Color(div.colorHex).copy(alpha = 0.22f)
                            }
                            val path = Path().apply {
                                div.polygon.forEachIndexed { idx, (px, py) ->
                                    val x = px * size.width
                                    val y = py * size.height
                                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                                }
                                close()
                            }
                            drawPath(path = path, color = fill)
                            drawPath(
                                path = path,
                                color = if (isSelected) SaffronGold else Color(0xFF475B82),
                                style = Stroke(width = if (isSelected) 5f else 2.2f)
                            )
                            drawCircle(
                                color = if (isSelected) SaffronGold else Color.White.copy(alpha = 0.7f),
                                radius = if (isSelected) 10f else 6f,
                                center = androidx.compose.ui.geometry.Offset(div.centerX * size.width, div.centerY * size.height)
                            )
                        }
                    }

                    // Compact division legend chips pinned at bottom inside the map frame
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(
                            text = "Selected: ${selectedDiv.name}",
                            color = SaffronGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xCC091022)).padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Tap pills for accessible selection of all 7 divisions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RajasthanMapData.divisions.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { div ->
                                val active = selectedDiv.id == div.id
                                Box(
                                    modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                                        .background(if (active) Color(div.colorHex).copy(alpha = 0.28f) else ObsidianCard)
                                        .border(1.dp, if (active) Color(div.colorHex) else ObsidianBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedDiv = div
                                            if (quizMode && lastStatus == null) {
                                                val ok = div.id == activePrompt.answerDivisionId
                                                lastStatus = ok
                                                if (ok) { score += 1; onRewardXp(15, 0) }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(div.name, color = ObsidianTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }

            if (quizMode && lastStatus != null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(if (lastStatus == true) EmeraldNeon.copy(alpha = 0.14f) else RoseAlert.copy(alpha = 0.14f))
                            .border(1.dp, if (lastStatus == true) EmeraldNeon else RoseAlert, RoundedCornerShape(16.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(if (lastStatus == true) "Correct Answer!" else "Answer: ${activePrompt.answerDivisionId.replaceFirstChar(Char::uppercase)}", color = if (lastStatus == true) EmeraldNeon else RoseAlert, fontWeight = FontWeight.ExtraBold)
                        Text(activePrompt.explanation, color = ObsidianTextPrimary, fontSize = 13.sp)
                        Button(
                            onClick = { quizIdx += 1; lastStatus = null },
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF091022)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Next Map Challenge", fontWeight = FontWeight.Bold) }
                    }
                }
            } else if (!quizMode) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ObsidianCard)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(selectedDiv.name + " Division", color = SaffronGold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(selectedDiv.tagline, color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        MapFactRow("Forts & Heritage", selectedDiv.fortsAndSites)
                        MapFactRow("Rivers & Lakes", selectedDiv.riversAndLakes)
                        MapFactRow("Economy & Fairs", selectedDiv.economyAndFairs)
                    }
                }
            }
        }
    }
}

@Composable
private fun MapFactRow(label: String, body: String) {
    Column {
        Text(label, color = ObsidianTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(body, color = ObsidianTextPrimary, fontSize = 13.sp)
    }
}
