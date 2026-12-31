package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.CloudFlowchart
import com.example.data.local.FlowchartItem
import com.example.data.local.FlowchartsCatalog
import com.example.ui.components.bounceClick
import com.example.ui.theme.*

private val FLOW_PALETTES: List<Pair<Color, Color>> = listOf(
    Color(0xFFEA580C) to Color(0xFFF59E0B), // 0 Sunset Saffron
    Color(0xFF0D9488) to Color(0xFF06B6D4), // 1 Peacock Teal
    Color(0xFF7C3AED) to Color(0xFF4F46E5), // 2 Royal Violet
    Color(0xFFBE185D) to Color(0xFFEC4899), // 3 Jaipur Rose
    Color(0xFF047857) to Color(0xFF10B981), // 4 Emerald Jade
    Color(0xFF1D4ED8) to Color(0xFF38BDF8), // 5 Ocean Blue
    Color(0xFFB45309) to Color(0xFFFBBF24), // 6 Amber Gold
    Color(0xFF0E7490) to Color(0xFF22D3EE), // 7 Cyan Wave
    Color(0xFFB91C1C) to Color(0xFFF43F5E), // 8 Ruby Crimson
    Color(0xFF15803D) to Color(0xFF4ADE80), // 9 Forest Mint
    Color(0xFF9333EA) to Color(0xFFD946EF), // 10 Berry Magenta
    Color(0xFF9A3412) to Color(0xFFFB923C), // 11 Copper Bronze
)

@Composable
fun FlowchartsStudioScreen(
    isAdmin: Boolean = false,
    cloudFlowcharts: List<CloudFlowchart> = emptyList(),
    onSaveFlowchart: (FlowchartItem) -> Unit = {},
    onDeleteFlowchart: (FlowchartItem) -> Unit = {},
    onSwitchToTools: () -> Unit = {},
    onOpenCopyChecker: () -> Unit = {},
    onOpenTrickMaker: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
) {
    val ext = LocalSuperEduColors.current
    val baseItems = remember { FlowchartsCatalog.all() }
    var bookmarkedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val allCharts = remember(baseItems, cloudFlowcharts) {
        val cloudById = cloudFlowcharts.associateBy { it.chartIdNum.toInt() }
        val customNew = cloudFlowcharts
            .filter { cf -> !cf.deleted && baseItems.none { it.id == cf.chartIdNum.toInt() } }
            .map { cf ->
                FlowchartItem(
                    id = cf.chartIdNum.toInt(),
                    code = cf.code.ifBlank { "FC-${cf.chartIdNum}" },
                    category = cf.category.ifBlank { "Raj History" },
                    examTag = cf.examTag.ifBlank { "RAS" },
                    title = cf.title,
                    rootNode = cf.rootNode,
                    steps = cf.stepsJoined.lines().map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Step 1") },
                    shortNote = cf.shortNote,
                    memoryTrick = cf.memoryTrick,
                    paletteIndex = cf.paletteIndex.toInt()
                )
            }
        val mergedBase = baseItems.mapNotNull { base ->
            val override = cloudById[base.id]
            if (override == null) base
            else if (override.deleted) null
            else FlowchartItem(
                id = base.id,
                code = override.code.ifBlank { base.code },
                category = override.category.ifBlank { base.category },
                examTag = override.examTag.ifBlank { base.examTag },
                title = override.title.ifBlank { base.title },
                rootNode = override.rootNode.ifBlank { base.rootNode },
                steps = override.stepsJoined.lines().map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { base.steps },
                shortNote = override.shortNote.ifBlank { base.shortNote },
                memoryTrick = override.memoryTrick.ifBlank { base.memoryTrick },
                paletteIndex = override.paletteIndex.toInt()
            )
        }
        customNew + mergedBase
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var currentIndex by remember { mutableIntStateOf(0) }
    var viewingChart by remember { mutableStateOf<FlowchartItem?>(null) }
    var editingChart by remember { mutableStateOf<FlowchartItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredCharts = remember(allCharts, searchQuery, selectedCategory, bookmarkedIds) {
        val q = searchQuery.trim().lowercase()
        allCharts.filter { item ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Saved" -> item.id in bookmarkedIds
                else -> item.category == selectedCategory
            }
            val queryOk = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.code.lowercase().contains(q) ||
                item.rootNode.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.examTag.lowercase().contains(q) ||
                item.shortNote.lowercase().contains(q) ||
                item.steps.any { it.lowercase().contains(q) }
            catOk && queryOk
        }
    }

    val safeIndex = currentIndex.coerceIn(0, (filteredCharts.size - 1).coerceAtLeast(0))
    LaunchedEffect(filteredCharts.size) {
        if (currentIndex != safeIndex) currentIndex = safeIndex
    }
    val focusedChart = filteredCharts.getOrNull(safeIndex)

    // Continuous infinite colorful animation for Flowchart Studio
    val infinite = rememberInfiniteTransition(label = "flowchartRainbow")
    val animColorA by infinite.animateColor(
        initialValue = SaffronGold,
        targetValue = MagentaPulse,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "fcA"
    )
    val animColorB by infinite.animateColor(
        initialValue = ElectricCyan,
        targetValue = EmeraldNeon,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "fcB"
    )
    val stepPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "stepPulse"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner with continuous animated rainbow border
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.8.dp, Brush.linearGradient(listOf(animColorA, animColorB, SaffronGold))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF450A1F), Color(0xFF6B21A8), Color(0xFFB45309))
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "📊 1-by-1 Animated Flowcharts",
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            Text(
                                text = "${allCharts.size} Charts • Ek Saath Ek Chart • Live Cloud Editable",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGold
                            )
                        }
                        if (isAdmin) {
                            FilledIconButton(
                                onClick = { showAddDialog = true },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = SaffronGold),
                                modifier = Modifier.testTag("add_flowchart_admin_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add Flowchart", tint = Color(0xFF1A0918))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WarmGold,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Color(0xFF1A0918), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Single View (${allCharts.size})", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1A0918))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick(onClick = onSwitchToTools)
                                .testTag("switch_to_smart_tools_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Smart Tools & 1v1", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick(onClick = onOpenCopyChecker)
                                .testTag("charts_open_copy_checker_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFF97316))))
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Copy Checker", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick(onClick = onOpenTrickMaker)
                                .testTag("charts_open_trick_maker_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFFEC4899))))
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Psychology, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Trick Maker", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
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
                onValueChange = {
                    searchQuery = it
                    currentIndex = 0
                },
                placeholder = { Text("Search flowchart by topic, code (FC-001), RAS...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SaffronGold) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = ""; currentIndex = 0 }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("flowchart_search_input")
            )
        }

        // Scrollable Category Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowchartsCatalog.categories.forEach { cat ->
                    val count = when (cat) {
                        "All" -> allCharts.size
                        "Saved" -> bookmarkedIds.size
                        else -> allCharts.count { it.category == cat }
                    }
                    val active = selectedCategory == cat
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedCategory = cat
                            currentIndex = 0
                        },
                        label = {
                            Text(
                                text = "$cat ($count)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronGold,
                            selectedLabelColor = Color(0xFF1A0918)
                        ),
                        modifier = Modifier.testTag("chart_cat_${cat.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        if (focusedChart == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.glassCardBg,
                    border = BorderStroke(1.dp, ext.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.SearchOff, contentDescription = null, tint = ext.subtleText, modifier = Modifier.size(36.dp))
                        Text("कोई फ्लोचार्ट नहीं मिला", fontFamily = DevanagariFontFamily, fontWeight = FontWeight.Bold)
                        Text("Search text बदलें या 'All' category चुनें।", style = MaterialTheme.typography.bodySmall, color = ext.subtleText)
                    }
                }
            }
        } else {
            // Top Single-Card Navigator Bar (Shows ONLY 1 Flowchart at a time!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flowchart_prev_btn")
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Flowchart")
                        Text("Prev", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = animColorA.copy(alpha = 0.2f),
                        border = BorderStroke(1.4.dp, Brush.horizontalGradient(listOf(animColorA, animColorB)))
                    ) {
                        Text(
                            text = "Chart ${safeIndex + 1} / ${filteredCharts.size}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                    Button(
                        onClick = { if (safeIndex < filteredCharts.lastIndex) currentIndex = safeIndex + 1 },
                        enabled = safeIndex < filteredCharts.lastIndex,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1A0918)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flowchart_next_btn")
                    ) {
                        Text("Next", fontWeight = FontWeight.ExtraBold)
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next Flowchart")
                    }
                }
            }

            // ONLY ONE Focused Continuously-Animated Flowchart Card
            item {
                AnimatedContent(
                    targetState = focusedChart,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "singleFlowchartTransition"
                ) { chart ->
                    FlowchartFocusedSingleCard(
                        item = chart,
                        isSaved = chart.id in bookmarkedIds,
                        isAdmin = isAdmin,
                        glowA = animColorA,
                        glowB = animColorB,
                        stepPulse = stepPulse,
                        onOpenFullscreen = { viewingChart = chart },
                        onToggleSave = {
                            bookmarkedIds = if (chart.id in bookmarkedIds) bookmarkedIds - chart.id else bookmarkedIds + chart.id
                        },
                        onEdit = { editingChart = chart },
                        onDelete = {
                            onDeleteFlowchart(chart)
                            if (safeIndex > 0) currentIndex = safeIndex - 1
                        }
                    )
                }
            }
        }
    }

    // Full-Screen Infographic Flowchart Viewer
    viewingChart?.let { active ->
        val idx = filteredCharts.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        FlowchartFullscreenDialog(
            item = active,
            isSaved = active.id in bookmarkedIds,
            isAdmin = isAdmin,
            hasPrev = idx > 0,
            hasNext = idx < filteredCharts.lastIndex,
            glowA = animColorA,
            glowB = animColorB,
            stepPulse = stepPulse,
            onPrev = {
                if (idx > 0) {
                    val p = filteredCharts[idx - 1]
                    viewingChart = p
                    currentIndex = idx - 1
                }
            },
            onNext = {
                if (idx < filteredCharts.lastIndex) {
                    val n = filteredCharts[idx + 1]
                    viewingChart = n
                    currentIndex = idx + 1
                }
            },
            onToggleSave = {
                bookmarkedIds = if (active.id in bookmarkedIds) bookmarkedIds - active.id else bookmarkedIds + active.id
            },
            onEdit = {
                viewingChart = null
                editingChart = active
            },
            onDismiss = { viewingChart = null }
        )
    }

    // Admin Add / Edit Flowchart Dialog (Synced to Cloud Firestore across ALL phones!)
    if (showAddDialog || editingChart != null) {
        FlowchartEditorDialog(
            existing = editingChart,
            nextId = (allCharts.maxOfOrNull { it.id } ?: 156) + 1,
            onSave = { saved ->
                onSaveFlowchart(saved)
                onShowToast("Flowchart ${saved.code} synced to Cloud!")
                editingChart = null
                showAddDialog = false
            },
            onDismiss = {
                editingChart = null
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun FlowchartFocusedSingleCard(
    item: FlowchartItem,
    isSaved: Boolean,
    isAdmin: Boolean,
    glowA: Color,
    glowB: Color,
    stepPulse: Float,
    onOpenFullscreen: () -> Unit,
    onToggleSave: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val (c1, c2) = FLOW_PALETTES[item.paletteIndex.mod(FLOW_PALETTES.size)]

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(2.2.dp, Brush.linearGradient(listOf(glowA, glowB, c2))),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onOpenFullscreen)
            .testTag("flowchart_single_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(c1, Color(0xFF0F172A), c2.copy(alpha = 0.78f))))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.24f)) {
                            Text(
                                item.code,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = WarmGold.copy(alpha = 0.28f)) {
                            Text(
                                "${item.category} • ${item.examTag}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        item.title,
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("flowchart_edit_btn")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Flowchart", tint = WarmGold)
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("flowchart_delete_btn")) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Flowchart", tint = RoseAlert)
                        }
                    }
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Save Flowchart",
                            tint = if (isSaved) WarmGold else Color.White
                        )
                    }
                    IconButton(onClick = onOpenFullscreen) {
                        Icon(Icons.Filled.OpenInFull, contentDescription = "Fullscreen View", tint = glowB)
                    }
                }
            }

            FullFlowDiagram(
                rootNode = item.rootNode,
                steps = item.steps,
                accent = glowB,
                stepPulse = stepPulse
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, glowA.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = item.shortNote,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 12.5.sp,
                        color = Color.White,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "💡 Trick: ${item.memoryTrick}",
                        fontFamily = DevanagariFontFamily,
                        fontSize = 12.sp,
                        color = WarmGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FullFlowDiagram(
    rootNode: String,
    steps: List<String>,
    accent: Color,
    stepPulse: Float = 1f
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = rootNode,
                fontFamily = DevanagariFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        steps.forEachIndexed { idx, step ->
            DownArrowConnector(color = accent, heightDp = 16)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.78f),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.85f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = stepPulse
                                scaleY = stepPulse
                            }
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${idx + 1}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                    }
                    Text(
                        text = step,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DownArrowConnector(color: Color, heightDp: Int) {
    Canvas(modifier = Modifier.width(20.dp).height(heightDp.dp)) {
        val cx = size.width / 2f
        val top = 0f
        val bottom = size.height
        val head = (size.height * 0.45f).coerceAtLeast(4f)
        drawLine(
            color = color,
            start = Offset(cx, top),
            end = Offset(cx, bottom - head * 0.4f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        val triangle = Path().apply {
            moveTo(cx, bottom)
            lineTo(cx - 5.dp.toPx(), bottom - head)
            lineTo(cx + 5.dp.toPx(), bottom - head)
            close()
        }
        drawPath(path = triangle, color = color, style = Fill)
    }
}

@Composable
private fun FlowchartFullscreenDialog(
    item: FlowchartItem,
    isSaved: Boolean,
    isAdmin: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    glowA: Color,
    glowB: Color,
    stepPulse: Float,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleSave: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (c1, c2) = FLOW_PALETTES[item.paletteIndex.mod(FLOW_PALETTES.size)]
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(2.dp, Brush.linearGradient(listOf(glowA, glowB)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(c1, Color(0xFF0F172A), c2.copy(alpha = 0.65f))))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.22f)) {
                        Text(
                            "${item.code} • ${item.category} • ${item.examTag}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row {
                        if (isAdmin) {
                            IconButton(onClick = onEdit) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = WarmGold)
                            }
                        }
                        IconButton(onClick = onToggleSave) {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isSaved) WarmGold else Color.White
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = item.title,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 26.sp
                    )

                    FullFlowDiagram(rootNode = item.rootNode, steps = item.steps, accent = glowB, stepPulse = stepPulse)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📝 Short Revision Notes", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = ElectricCyan)
                            Text(item.shortNote, fontFamily = DevanagariFontFamily, fontSize = 13.5.sp, color = Color.White, lineHeight = 20.sp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = WarmGold)
                            Text(
                                text = "Memory Trick: ${item.memoryTrick}",
                                fontFamily = DevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onPrev,
                        enabled = hasPrev,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = null)
                        Text("Prev Chart")
                    }
                    Button(
                        onClick = onNext,
                        enabled = hasNext,
                        colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = Color(0xFF1A0918))
                    ) {
                        Text("Next Chart", fontWeight = FontWeight.ExtraBold)
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowchartEditorDialog(
    existing: FlowchartItem?,
    nextId: Int,
    onSave: (FlowchartItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Raj History") }
    var examTag by remember { mutableStateOf(existing?.examTag ?: "RAS") }
    var rootNode by remember { mutableStateOf(existing?.rootNode.orEmpty()) }
    var stepsText by remember { mutableStateOf(existing?.steps?.joinToString("\n").orEmpty()) }
    var shortNote by remember { mutableStateOf(existing?.shortNote.orEmpty()) }
    var trick by remember { mutableStateOf(existing?.memoryTrick.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "➕ Add New Flowchart (Cloud)" else "✏️ Edit ${existing.code} (All Phones)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = examTag, onValueChange = { examTag = it }, label = { Text("Exam Tag (RAS/SAINIK/NCERT)") }, singleLine = true)
                OutlinedTextField(value = rootNode, onValueChange = { rootNode = it }, label = { Text("Root / Top Node") }, singleLine = true)
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = { Text("Flow Steps (one per line)") },
                    minLines = 3
                )
                OutlinedTextField(value = shortNote, onValueChange = { shortNote = it }, label = { Text("Short Revision Note") }, minLines = 2)
                OutlinedTextField(value = trick, onValueChange = { trick = it }, label = { Text("Memory Trick") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Step 1", "Step 2") }
                    onSave(
                        FlowchartItem(
                            id = existing?.id ?: nextId,
                            code = existing?.code ?: "FC-${nextId.toString().padStart(3, '0')}",
                            category = category.ifBlank { "Raj History" },
                            examTag = examTag.ifBlank { "RAS" },
                            title = title.ifBlank { "Untitled Flowchart" },
                            rootNode = rootNode.ifBlank { "Main Topic" },
                            steps = steps,
                            shortNote = shortNote.ifBlank { "Key exam revision note." },
                            memoryTrick = trick.ifBlank { "Revise daily!" },
                            paletteIndex = existing?.paletteIndex ?: (nextId % FLOW_PALETTES.size)
                        )
                    )
                }
            ) { Text("Save to Cloud") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
