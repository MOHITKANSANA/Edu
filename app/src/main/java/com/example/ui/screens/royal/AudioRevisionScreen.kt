package com.example.ui.screens.royal

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CurrentAffairEntity
import com.example.data.local.RajasthanSlideEntity
import com.example.ui.screens.pro.ProTopBar
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold
import com.example.util.FlashcardStore
import java.util.Locale

private data class AudioItem(val title: String, val body: String)

@Composable
fun AudioRevisionScreen(
    slides: List<RajasthanSlideEntity>,
    affairs: List<CurrentAffairEntity>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var deckIdx by remember { mutableIntStateOf(0) } // 0 Flashcards, 1 Rajasthan Facts, 2 Affairs
    var itemIdx by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var autoAdvance by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var useHindi by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    val cards = remember { FlashcardStore.loadCards(context) }
    val items = remember(deckIdx, cards, slides, affairs) {
        when (deckIdx) {
            1 -> slides.map { AudioItem(it.title, it.factText) }
            2 -> affairs.map { AudioItem(it.headline, it.summary) }
            else -> cards.map { AudioItem(it.front, it.back) }
        }.ifEmpty { listOf(AudioItem("Audio Deck Ready", "Add facts or current affairs to start listening.")) }
    }
    val safeIdx = itemIdx.coerceIn(0, items.lastIndex)
    val current = items[safeIdx]

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
                ttsReady = true
            }
        }
        instance
    }

    fun speakCurrent(atIndex: Int) {
        if (!ttsReady) return
        val target = items[atIndex.coerceIn(0, items.lastIndex)]
        tts.language = if (useHindi) Locale("hi", "IN") else Locale.US
        tts.setSpeechRate(speed)
        tts.speak("${target.title}. ${target.body}", TextToSpeech.QUEUE_FLUSH, null, "audio_$atIndex")
        isPlaying = true
    }

    DisposableEffect(tts, autoAdvance, items.size) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) { isPlaying = false }
            override fun onDone(utteranceId: String?) {
                if (autoAdvance && safeIdx < items.lastIndex) {
                    val next = safeIdx + 1
                    itemIdx = next
                    speakCurrent(next)
                } else {
                    isPlaying = false
                }
            }
        })
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { tts.stop(); tts.shutdown() }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianCanvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        ProTopBar("Audio Revision Reader", "Hands-free spoken study mode", onBack)

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Flashcards", "Raj Facts", "Affairs").forEachIndexed { idx, lbl ->
                    val active = deckIdx == idx
                    Box(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (active) SaffronGold else ObsidianCard)
                            .border(1.dp, if (active) SaffronGold else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                tts.stop(); isPlaying = false
                                deckIdx = idx; itemIdx = 0
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(lbl, color = if (active) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF162244), Color(0xFF0D152B))))
                    .border(1.dp, SaffronGold.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(SaffronGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Headphones, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("${safeIdx + 1} / ${items.size}", color = ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(current.title, color = ObsidianTextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(current.body, color = ObsidianTextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val prev = (safeIdx - 1).coerceAtLeast(0)
                    itemIdx = prev
                    if (isPlaying) speakCurrent(prev)
                }) { Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = ObsidianTextPrimary, modifier = Modifier.size(32.dp)) }

                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(SaffronGold).clickable {
                        if (isPlaying) { tts.stop(); isPlaying = false } else speakCurrent(safeIdx)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF091022),
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(onClick = {
                    val next = (safeIdx + 1).coerceAtMost(items.lastIndex)
                    itemIdx = next
                    if (isPlaying) speakCurrent(next)
                }) { Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = ObsidianTextPrimary, modifier = Modifier.size(32.dp)) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.8f, 1.0f, 1.25f, 1.5f).forEach { sp ->
                    val active = speed == sp
                    Box(
                        modifier = Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (active) ElectricCyan else ObsidianCard)
                            .clickable { speed = sp; if (isPlaying) speakCurrent(safeIdx) },
                        contentAlignment = Alignment.Center
                    ) { Text("${sp}x", color = if (active) Color(0xFF091022) else ObsidianTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Hindi Voice", color = ObsidianTextPrimary, fontSize = 12.sp)
                    Switch(checked = useHindi, onCheckedChange = { useHindi = it; if (isPlaying) speakCurrent(safeIdx) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Auto-Next", color = ObsidianTextPrimary, fontSize = 12.sp)
                    Switch(checked = autoAdvance, onCheckedChange = { autoAdvance = it })
                }
            }
        }
    }
}
