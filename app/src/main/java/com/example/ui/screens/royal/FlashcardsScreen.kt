package com.example.ui.screens.royal

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import com.example.util.FlashcardStore
import com.example.util.StudyFlashcard
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun FlashcardsScreen(
    onRewardXp: (Int, Int) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var allCards by remember { mutableStateOf(FlashcardStore.loadCards(context)) }
    var subject by remember { mutableStateOf("All") }
    var flipped by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var showAdd by remember { mutableStateOf(false) }

    val subjects = remember(allCards) { listOf("All") + allCards.map { it.subject }.distinct().sorted() }
    val now = System.currentTimeMillis()
    val dueQueue = remember(allCards, subject, now) {
        allCards.filter { (subject == "All" || it.subject == subject) && it.dueAtMillis <= now }
    }
    val topCard = dueQueue.firstOrNull()
    val rotation by animateFloatAsState(targetValue = dragX / 25f, label = "cardTilt")

    fun reviewCard(card: StudyFlashcard, mastered: Boolean) {
        val nextInterval = if (mastered) (card.intervalDays * 2).coerceIn(3, 14) else 1
        val nextDue = if (mastered) System.currentTimeMillis() + nextInterval * 24L * 60L * 60L * 1000L
        else System.currentTimeMillis() + 60_000L
        allCards = allCards.map {
            if (it.id == card.id) it.copy(
                intervalDays = nextInterval,
                dueAtMillis = nextDue,
                masteredCount = if (mastered) it.masteredCount + 1 else it.masteredCount
            ) else it
        }
        FlashcardStore.saveCards(context, allCards)
        flipped = false
        dragX = 0f
        if (mastered) {
            onRewardXp(10, 0)
            onToast("Mastered! Next review in $nextInterval days (+10 XP)")
        } else {
            onToast("Marked for review again")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar(
            title = "Swipe Flashcards",
            subtitle = "${dueQueue.size} due now • ${allCards.size} total cards",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add custom flashcard", tint = SaffronGold)
                }
            }
        )

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subjects) { s ->
                val active = s == subject
                Box(
                    modifier = Modifier.height(48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (active) SaffronGold else ObsidianCard)
                        .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(12.dp))
                        .clickable { subject = s; flipped = false; dragX = 0f }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) { Text(s, color = if (active) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }

        if (topCard == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("All Caught Up!", color = EmeraldNeon, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text("Every card in this deck is scheduled for future spaced repetition.", color = ObsidianTextSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        allCards = allCards.map { it.copy(dueAtMillis = 0L) }
                        FlashcardStore.saveCards(context, allCards)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF091022)),
                    modifier = Modifier.height(48.dp)
                ) { Text("Review All Again Now", fontWeight = FontWeight.Bold) }
            }
        } else {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .offset { IntOffset(dragX.roundToInt(), 0) }
                        .graphicsLayer { rotationZ = rotation }
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                if (flipped) listOf(Color(0xFF13263E), Color(0xFF0E1B31))
                                else listOf(Color(0xFF162244), Color(0xFF0F1830))
                            )
                        )
                        .border(1.5.dp, if (dragX > 40f) EmeraldNeon else if (dragX < -40f) RoseAlert else SaffronGold.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                        .pointerInput(topCard.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    when {
                                        dragX > 180f -> reviewCard(topCard, true)
                                        dragX < -180f -> reviewCard(topCard, false)
                                        else -> dragX = 0f
                                    }
                                },
                                onHorizontalDrag = { _, delta -> dragX += delta }
                            )
                        }
                        .clickable { flipped = !flipped }
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${topCard.subject.uppercase()} • ${if (flipped) "ANSWER" else "QUESTION"}",
                            color = if (flipped) EmeraldNeon else SaffronGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (flipped) topCard.back else topCard.front,
                            color = ObsidianTextPrimary,
                            fontSize = if (flipped) 17.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 27.sp
                        )
                        Text(
                            text = if (flipped) "Swipe right = Mastered • Swipe left = Again" else "Tap card to reveal answer",
                            color = ObsidianTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { reviewCard(topCard, false) }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Icon(Icons.Default.Replay, contentDescription = "Review again", tint = RoseAlert)
                    Spacer(Modifier.width(6.dp))
                    Text("Again", color = RoseAlert, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { reviewCard(topCard, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = Color(0xFF091022)),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Mastered")
                    Spacer(Modifier.width(6.dp))
                    Text("Mastered", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAdd) {
        var fSub by remember { mutableStateOf("Rajasthan GK") }
        var fFront by remember { mutableStateOf("") }
        var fBack by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Custom Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fSub, onValueChange = { fSub = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = fFront, onValueChange = { fFront = it }, label = { Text("Front (Question)") })
                    OutlinedTextField(value = fBack, onValueChange = { fBack = it }, label = { Text("Back (Answer)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (fFront.isNotBlank() && fBack.isNotBlank()) {
                        val added = StudyFlashcard("fc_${UUID.randomUUID().toString().take(6)}", fSub, fFront.trim(), fBack.trim())
                        allCards = listOf(added) + allCards
                        FlashcardStore.saveCards(context, allCards)
                        showAdd = false
                        onToast("Flashcard saved!")
                    }
                }) { Text("Save", color = ElectricCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
