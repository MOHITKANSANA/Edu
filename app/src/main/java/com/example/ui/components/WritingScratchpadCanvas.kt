package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot

/**
 * Active drawing tool for Notes Maker, PDF Highlighter, and Video Write Pad.
 */
enum class InkTool {
    SCROLL,
    PEN,
    HIGHLIGHTER,
    ERASER
}

/**
 * Stroke stored in **normalized coordinates (0f..1f)** relative to its page width/height
 * so highlights and handwritten notes NEVER shift when zooming, rotating, or extending pages.
 * For legacy pixel-space calls, [isNormalized] can be false, though all new strokes are normalized.
 */
data class InkStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float,
    val alpha: Float = 1f,
    val isNormalized: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("c", color.toArgb())
        put("w", strokeWidth.toDouble())
        put("a", alpha.toDouble())
        put("n", isNormalized)
        val pts = JSONArray()
        points.forEach { p ->
            pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
        }
        put("p", pts)
    }

    companion object {
        fun fromJson(obj: JSONObject): InkStroke? = runCatching {
            val col = Color(obj.getInt("c"))
            val w = obj.optDouble("w", 6.0).toFloat()
            val a = obj.optDouble("a", 1.0).toFloat()
            val norm = obj.optBoolean("n", true)
            val arr = obj.getJSONArray("p")
            val pts = ArrayList<Offset>(arr.length())
            for (i in 0 until arr.length()) {
                val pair = arr.getJSONArray(i)
                pts.add(Offset(pair.getDouble(0).toFloat(), pair.getDouble(1).toFloat()))
            }
            if (pts.size < 2) null else InkStroke(pts, col, w, a, norm)
        }.getOrNull()

        fun listToJsonString(strokes: List<InkStroke>): String {
            val arr = JSONArray()
            strokes.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String): List<InkStroke> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val out = ArrayList<InkStroke>(arr.length())
                for (i in 0 until arr.length()) {
                    fromJson(arr.getJSONObject(i))?.let(out::add)
                }
                out
            }.getOrDefault(emptyList())
        }
    }
}

/**
 * Full-featured, responsive toolbar with Color Picker, Pen, Highlighter, Duster/Eraser,
 * optional Scroll toggle, Undo, Clear, and Save — never clips on narrow phones.
 */
@Composable
fun InkOverlayToolbar(
    activeColor: Color,
    isHighlighter: Boolean,
    colors: List<Pair<Color, String>>,
    strokeWidth: Float,
    canUndo: Boolean,
    onColorChange: (Color) -> Unit,
    onToggleHighlighter: (Boolean) -> Unit,
    onStrokeWidthChange: (Float) -> Unit = {},
    onUndo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    activeTool: InkTool = if (isHighlighter) InkTool.HIGHLIGHTER else InkTool.PEN,
    onToolChange: ((InkTool) -> Unit)? = null,
    showScrollTool: Boolean = false,
    onSave: (() -> Unit)? = null,
    saveStatusLabel: String? = null
) {
    val effectiveTool = activeTool
    val selectTool: (InkTool) -> Unit = { tool ->
        if (onToolChange != null) {
            onToolChange(tool)
        } else {
            when (tool) {
                InkTool.HIGHLIGHTER -> onToggleHighlighter(true)
                InkTool.PEN -> onToggleHighlighter(false)
                else -> Unit
            }
        }
    }

    Surface(
        color = Color(0xF011162B),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Row 1: Scroll / Pen / Highlighter / Duster (Eraser) — horizontally scrollable if narrow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showScrollTool) {
                    ToolPill(
                        selected = effectiveTool == InkTool.SCROLL,
                        label = "Scroll",
                        icon = Icons.Default.TouchApp,
                        accent = Color(0xFF38BDF8),
                        tag = "ink_tool_scroll",
                        onClick = { selectTool(InkTool.SCROLL) }
                    )
                }
                ToolPill(
                    selected = effectiveTool == InkTool.PEN,
                    label = "Pen",
                    icon = Icons.Default.Draw,
                    accent = Color(0xFF60A5FA),
                    tag = "ink_tool_pen",
                    onClick = { selectTool(InkTool.PEN) }
                )
                ToolPill(
                    selected = effectiveTool == InkTool.HIGHLIGHTER,
                    label = "Highlight",
                    icon = Icons.Default.BorderColor,
                    accent = Color(0xFFFDE047),
                    tag = "ink_tool_highlighter",
                    onClick = { selectTool(InkTool.HIGHLIGHTER) }
                )
                ToolPill(
                    selected = effectiveTool == InkTool.ERASER,
                    label = "Duster",
                    icon = Icons.Default.AutoFixHigh,
                    accent = Color(0xFFFB7185),
                    tag = "ink_tool_eraser",
                    onClick = { selectTool(InkTool.ERASER) }
                )
            }

            // Row 2: Color palette + Undo + Clear + Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    colors.forEach { (col, desc) ->
                        val selected = activeColor == col && effectiveTool != InkTool.ERASER
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    onColorChange(col)
                                    if (effectiveTool == InkTool.ERASER || effectiveTool == InkTool.SCROLL) {
                                        selectTool(if (isHighlighter) InkTool.HIGHLIGHTER else InkTool.PEN)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (col == Color.White || col == Color(0xFFFDE047)) Color.Black else Color.White)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("ink_undo_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo stroke",
                        tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f)
                    )
                }
                IconButton(
                    onClick = onClear,
                    enabled = canUndo,
                    modifier = Modifier.testTag("ink_clear_btn")
                ) {
                    Icon(
                        Icons.Default.CleaningServices,
                        contentDescription = "Clear all ink",
                        tint = if (canUndo) Color(0xFFFB7185) else Color.White.copy(alpha = 0.3f)
                    )
                }
                if (onSave != null) {
                    FilledTonalButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF10B981).copy(alpha = 0.24f),
                            contentColor = Color(0xFF6EE7B7)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ink_save_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save notes", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(saveStatusLabel ?: "Save", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolPill(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) accent else Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
            Text(label, color = if (selected) accent else Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/**
 * Interactive writing / highlighter / duster canvas.
 * Stores strokes in normalized coordinates (`0f..1f` relative to canvas size) when [normalizeCoordinates] is true,
 * supports selective stroke erasing with visual eraser ring, and reports changes via [onStrokesChanged].
 */
@Composable
fun InkDrawingCanvas(
    strokes: MutableList<InkStroke>,
    activeColor: Color,
    strokeWidth: Float,
    alpha: Float,
    enabled: Boolean,
    showNotebookLines: Boolean = false,
    modifier: Modifier = Modifier,
    isEraserMode: Boolean = false,
    eraserRadiusPx: Float = 44f,
    normalizeCoordinates: Boolean = true,
    onStrokesChanged: (() -> Unit)? = null,
    onNearBottom: (() -> Unit)? = null
) {
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var eraserCursor by remember { mutableStateOf<Offset?>(null) }

    val latestOnChanged by rememberUpdatedState(onStrokesChanged)
    val latestOnNearBottom by rememberUpdatedState(onNearBottom)
    val latestIsEraser by rememberUpdatedState(isEraserMode)
    val latestColor by rememberUpdatedState(activeColor)
    val latestWidth by rememberUpdatedState(strokeWidth)
    val latestAlpha by rememberUpdatedState(alpha)

    fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 0.0001f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * abx
        val projY = a.y + t * aby
        return hypot(p.x - projX, p.y - projY)
    }

    fun eraseAt(touch: Offset, w: Float, h: Float): Boolean {
        if (w <= 0f || h <= 0f) return false
        var removedAny = false
        val iter = strokes.listIterator()
        while (iter.hasNext()) {
            val s = iter.next()
            val hitRadius = eraserRadiusPx + (s.strokeWidth * 0.45f)
            var hit = false
            for (i in 0 until s.points.size) {
                val p1 = if (s.isNormalized) Offset(s.points[i].x * w, s.points[i].y * h) else s.points[i]
                if (i == 0 && hypot(touch.x - p1.x, touch.y - p1.y) <= hitRadius) {
                    hit = true
                    break
                }
                if (i > 0) {
                    val p0 = if (s.isNormalized) Offset(s.points[i - 1].x * w, s.points[i - 1].y * h) else s.points[i - 1]
                    if (distancePointToSegment(touch, p0, p1) <= hitRadius) {
                        hit = true
                        break
                    }
                }
            }
            if (hit) {
                iter.remove()
                removedAny = true
            }
        }
        return removedAny
    }

    Canvas(
        modifier = modifier
            .then(
                if (enabled) {
                    Modifier.pointerInput(normalizeCoordinates) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (latestIsEraser) {
                                    eraserCursor = start
                                    if (eraseAt(start, w, h)) {
                                        latestOnChanged?.invoke()
                                    }
                                } else {
                                    val pt = if (normalizeCoordinates) Offset((start.x / w).coerceIn(0f, 1f), (start.y / h).coerceIn(0f, 1f)) else start
                                    currentPoints = listOf(pt)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (latestIsEraser) {
                                    eraserCursor = change.position
                                    if (eraseAt(change.position, w, h)) {
                                        latestOnChanged?.invoke()
                                    }
                                } else {
                                    val pt = if (normalizeCoordinates) Offset((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f)) else change.position
                                    currentPoints = currentPoints + pt
                                }
                            },
                            onDragEnd = {
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (latestIsEraser) {
                                    eraserCursor = null
                                } else {
                                    if (currentPoints.size > 1) {
                                        strokes.add(
                                            InkStroke(
                                                points = currentPoints,
                                                color = latestColor,
                                                strokeWidth = latestWidth,
                                                alpha = latestAlpha,
                                                isNormalized = normalizeCoordinates
                                            )
                                        )
                                        latestOnChanged?.invoke()
                                        val lastY = currentPoints.last().y
                                        val nearBottom = if (normalizeCoordinates) lastY >= 0.86f else lastY >= h * 0.86f
                                        if (nearBottom) {
                                            latestOnNearBottom?.invoke()
                                        }
                                    }
                                    currentPoints = emptyList()
                                }
                            },
                            onDragCancel = {
                                eraserCursor = null
                                currentPoints = emptyList()
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        if (showNotebookLines) {
            val lineSpacing = 34.dp.toPx()
            var y = lineSpacing
            while (y < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.085f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += lineSpacing
            }
            // Margin line
            drawLine(
                color = Color(0xFFFB7185).copy(alpha = 0.30f),
                start = Offset(36.dp.toPx(), 0f),
                end = Offset(36.dp.toPx(), size.height),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        val cw = size.width
        val ch = size.height

        val allToDraw = if (currentPoints.size > 1) {
            strokes + InkStroke(currentPoints, latestColor, latestWidth, latestAlpha, normalizeCoordinates)
        } else {
            strokes.toList()
        }

        allToDraw.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            fun px(pt: Offset): Offset =
                if (stroke.isNormalized) Offset(pt.x * cw, pt.y * ch) else pt

            val first = px(stroke.points.first())
            val path = Path().apply {
                moveTo(first.x, first.y)
                for (i in 1 until stroke.points.size) {
                    val prev = px(stroke.points[i - 1])
                    val curr = px(stroke.points[i])
                    val midX = (prev.x + curr.x) / 2f
                    val midY = (prev.y + curr.y) / 2f
                    quadraticTo(prev.x, prev.y, midX, midY)
                }
                val last = px(stroke.points.last())
                lineTo(last.x, last.y)
            }
            drawPath(
                path = path,
                color = stroke.color.copy(alpha = stroke.alpha),
                style = Stroke(
                    width = stroke.strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Visual Duster / Eraser cursor ring
        eraserCursor?.let { cursor ->
            drawCircle(
                color = Color(0x44FB7185),
                radius = eraserRadiusPx,
                center = cursor
            )
            drawCircle(
                color = Color(0xFFFB7185),
                radius = eraserRadiusPx,
                center = cursor,
                style = Stroke(width = 2.5f)
            )
        }
    }
}
