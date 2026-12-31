package com.example.ui.screens.pro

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.LeaderboardEntry
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianTextPrimary
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGold

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    currentUid: String,
    myExamId: String,
    myDistrict: String,
    myDisplayName: String,
    myXp: Long,
    myStreak: Long,
    onRefreshRank: () -> Unit,
    onBack: () -> Unit
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0 Overall, 1 My Exam, 2 District
    val tabs = listOf("Overall", "My Exam", "My District")

    val filtered = remember(entries, filterTab, myExamId, myDistrict) {
        when (filterTab) {
            1 -> entries.filter { it.selectedExamId.equals(myExamId, ignoreCase = true) }
            2 -> if (myDistrict.isBlank()) entries else entries.filter {
                it.district.equals(myDistrict, ignoreCase = true)
            }
            else -> entries
        }.sortedByDescending { it.xpPoints }
    }

    val myRankIndex = filtered.indexOfFirst { it.userId == currentUid }
    val myRankLabel = if (myRankIndex >= 0) "#${myRankIndex + 1}" else "Unranked"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        ProTopBar(
            title = "Live Leaderboard",
            subtitle = "${filtered.size} aspirants ranked by XP",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onRefreshRank,
                    modifier = Modifier.testTag("leaderboard_sync_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = "Sync my rank", tint = ElectricCyan)
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == filterTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) SaffronGold else ObsidianCard)
                        .clickable { filterTab = idx }
                        .testTag("leaderboard_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color(0xFF0B0E17) else ObsidianTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isNotEmpty()) {
                item {
                    PodiumRow(
                        first = filtered.getOrNull(0),
                        second = filtered.getOrNull(1),
                        third = filtered.getOrNull(2)
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianCard)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No aspirants ranked in this filter yet. Tap sync to publish your XP!",
                            color = ObsidianTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, item -> item.userId }) { index, row ->
                    val isMe = row.userId == currentUid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isMe) SaffronGold.copy(alpha = 0.14f) else ObsidianCard)
                            .border(
                                1.dp,
                                if (isMe) SaffronGold.copy(alpha = 0.6f) else ObsidianBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${index + 1}",
                            color = when (index) {
                                0 -> SaffronGold
                                1 -> Color(0xFFCBD5E1)
                                2 -> Color(0xFFD97706)
                                else -> ObsidianTextSecondary
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.width(38.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = row.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "R",
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.displayName.ifBlank { "RAS Aspirant" } + if (isMe) " (You)" else "",
                                color = ObsidianTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${row.district.ifBlank { "Rajasthan" }} • ${row.rollId.ifBlank { row.selectedExamId.uppercase() }}",
                                color = ObsidianTextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${row.xpPoints} XP",
                                color = WarmGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = "Streak days",
                                    tint = Color(0xFFFF6B00),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${row.streakDays}d",
                                    color = ObsidianTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        // Sticky My Rank bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .border(1.dp, SaffronGold.copy(alpha = 0.35f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = "Your rank", tint = SaffronGold)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your Rank: $myRankLabel",
                    color = SaffronGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = myDisplayName.ifBlank { "RAS Aspirant" },
                    color = ObsidianTextSecondary,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "$myXp XP • ${myStreak}d",
                color = ObsidianTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PodiumRow(
    first: LeaderboardEntry?,
    second: LeaderboardEntry?,
    third: LeaderboardEntry?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1D2442), Color(0xFF11182D)))
            )
            .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumSpot(Modifier.weight(1f), second, "2", Color(0xFFCBD5E1), 76)
        PodiumSpot(Modifier.weight(1.1f), first, "1", SaffronGold, 102)
        PodiumSpot(Modifier.weight(1f), third, "3", Color(0xFFD97706), 64)
    }
}

@Composable
private fun PodiumSpot(
    modifier: Modifier,
    entry: LeaderboardEntry?,
    rank: String,
    accent: Color,
    barHeight: Int
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (rank == "1") 48.dp else 40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry?.displayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "-",
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry?.displayName?.substringBefore(" ") ?: "Open",
            color = ObsidianTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${entry?.xpPoints ?: 0} XP",
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(accent.copy(alpha = 0.2f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("#$rank", color = accent, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
