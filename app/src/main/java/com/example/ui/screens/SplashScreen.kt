package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DarkOrangeGlow
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.GradientSkyBlue
import com.example.ui.theme.PitchBlackCanvas
import com.example.ui.theme.SkyBlueGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class ObsidianParticle(
    val xFrac: Float,
    val baseY: Float,
    val speed: Float,
    val widthDp: Float,
    val isOrange: Boolean,
    val phase: Float,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplashScreen(
    variantIndex: Int = 0,
    isReturningUser: Boolean = false,
    onFinished: () -> Unit,
) {
    val mode = ((variantIndex % 5) + 5) % 5
    val modeTitle = remember(mode) {
        when (mode) {
            0 -> "⚡ SQUIRCLE SHOCKWAVE • ENGINE 01"
            1 -> "🔮 3D CYBER MATRIX • ENGINE 02"
            2 -> "🧬 PLASMA HELIX • ENGINE 03"
            3 -> "☄️ METEOR PRISM BURST • ENGINE 04"
            else -> "🌊 HORIZON EQUALIZER • ENGINE 05"
        }
    }

    val progress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(if (mode == 3) 0.14f else 0.30f) }
    val cardOffsetY = remember { Animatable(if (mode == 2) -180f else 72f) }
    val cardOffsetX = remember { Animatable(if (mode == 4) -160f else 0f) }
    val cardPitchX = remember { Animatable(if (mode == 0) -28f else 0f) }
    val cardSpinY = remember { Animatable(if (mode == 1) 360f else 0f) }
    val cardRollZ = remember { Animatable(if (mode == 3) -22f else 0f) }
    val cardAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleSlideX = remember { Animatable(if (mode == 4) 60f else -32f) }
    val exitScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    var showTagline by remember { mutableStateOf(false) }
    var showPills by remember { mutableStateOf(false) }

    val statusText by remember {
        derivedStateOf {
            when {
                progress.value < 0.34f -> "Powering Dark-Engine Study Suite..."
                progress.value < 0.72f -> "Loading Courses, Flowcharts & 1v1 Battles..."
                else -> "पधारो डिजिटल गुरुकुल • Ready!"
            }
        }
    }

    val particles = remember {
        listOf(
            ObsidianParticle(0.08f, 0.88f, 0.30f, 3.2f, true, 0.0f),
            ObsidianParticle(0.17f, 0.65f, 0.24f, 2.5f, false, 0.33f),
            ObsidianParticle(0.28f, 0.92f, 0.36f, 3.6f, true, 0.14f),
            ObsidianParticle(0.39f, 0.76f, 0.21f, 2.2f, false, 0.64f),
            ObsidianParticle(0.51f, 0.89f, 0.32f, 3.0f, true, 0.45f),
            ObsidianParticle(0.62f, 0.70f, 0.26f, 3.4f, false, 0.12f),
            ObsidianParticle(0.74f, 0.85f, 0.34f, 2.6f, true, 0.79f),
            ObsidianParticle(0.84f, 0.56f, 0.22f, 3.2f, false, 0.28f),
            ObsidianParticle(0.92f, 0.81f, 0.29f, 2.8f, true, 0.59f),
            ObsidianParticle(0.14f, 0.32f, 0.20f, 2.6f, false, 0.86f),
            ObsidianParticle(0.86f, 0.28f, 0.22f, 2.9f, true, 0.19f),
            ObsidianParticle(0.49f, 0.20f, 0.18f, 2.4f, false, 0.53f),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "blackOrangeBlueSplash")
    val beamSweep by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "beamSweep"
    )
    val clockA by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "splashClockA"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "particleClock"
    )
    val borderColorA by infiniteTransition.animateColor(
        initialValue = DarkOrangeGlow,
        targetValue = SkyBlueGlow,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splashBorderA"
    )
    val borderColorB by infiniteTransition.animateColor(
        initialValue = SkyBlueGlow,
        targetValue = DarkOrangeGlow,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "splashBorderB"
    )

    LaunchedEffect(mode) {
        launch { cardAlpha.animateTo(1f, tween(280)) }
        launch {
            cardScale.animateTo(
                1f,
                spring(
                    dampingRatio = if (mode == 3) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            cardOffsetY.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            cardOffsetX.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            cardPitchX.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            cardSpinY.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            cardRollZ.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(180)
            titleAlpha.animateTo(1f, tween(450))
        }
        launch {
            delay(180)
            titleSlideX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch {
            delay(340)
            showTagline = true
        }
        launch {
            delay(500)
            showPills = true
        }
    }

    LaunchedEffect(Unit) {
        val totalMs = 6650
        progress.animateTo(1f, tween(totalMs, easing = FastOutSlowInEasing))
        delay(140)
        launch { exitScale.animateTo(1.10f, tween(240, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(210))
        onFinished()
    }

    val density = LocalDensity.current.density

    Box(
        modifier = Modifier
            .fillMaxSize()
            .scale(exitScale.value)
            .alpha(exitAlpha.value)
            .background(PitchBlackCanvas)
    ) {
        // 5 Rotating Dark-Black + Dark-Orange + Sky-Blue Opening Canvas Engines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerPt = Offset(center.x, h * 0.42f)

            // Ambient Dark Orange & Sky Blue corner glows on pure black canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DarkOrangeGlow.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(w * (0.16f + 0.09f * cos(wavePhase)), h * 0.17f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * (0.16f + 0.09f * cos(wavePhase)), h * 0.17f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SkyBlueGlow.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(w * (0.84f - 0.09f * cos(wavePhase)), h * 0.80f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * (0.84f - 0.09f * cos(wavePhase)), h * 0.80f)
            )

            when (mode) {
                0 -> {
                    // ENGINE 01: Twin Aurora Sine Ribbons + Expanding Squircle Shockwaves
                    for (ribbon in 0 until 2) {
                        val baseY = h * (if (ribbon == 0) 0.30f else 0.72f)
                        val col = if (ribbon == 0) DarkOrangeGlow.copy(alpha = 0.18f) else SkyBlueGlow.copy(alpha = 0.18f)
                        val path = Path().apply { moveTo(0f, baseY) }
                        var x = 0f
                        while (x <= w + 24f) {
                            val norm = x / w.coerceAtLeast(1f)
                            val y = baseY + sin(norm * 4.5f + wavePhase + ribbon * 1.8f) * 32.dp.toPx()
                            path.lineTo(x, y)
                            x += 24f
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, col, Color.Transparent)),
                            style = Stroke(width = 22.dp.toPx())
                        )
                    }
                    for (idx in 0 until 3) {
                        val p = (clockA + idx / 3f) % 1f
                        val boxSize = 152.dp.toPx() + p * 185.dp.toPx()
                        val corner = (34.dp.toPx() + p * 22.dp.toPx())
                        val col = if (idx % 2 == 0) DarkOrangeGlow else SkyBlueGlow
                        drawRoundRect(
                            color = col.copy(alpha = (1f - p) * 0.48f),
                            topLeft = Offset(centerPt.x - boxSize / 2f, centerPt.y - boxSize / 2f),
                            size = Size(boxSize, boxSize),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = (2.8f - p * 1.6f).dp.toPx())
                        )
                    }
                }
                1 -> {
                    // ENGINE 02: 3D Cyber Matrix Grid + Pulsing Node Crosshairs
                    val cols = 8
                    val rows = 14
                    val stepX = w / cols
                    val stepY = h / rows
                    val shift = clockA * stepY
                    for (c in 0..cols) {
                        val x = c * stepX
                        drawLine(
                            color = (if (c % 2 == 0) SkyBlueGlow else DarkOrangeGlow).copy(alpha = 0.14f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    for (r in -1..rows) {
                        val y = r * stepY + shift
                        drawLine(
                            color = (if (r % 2 == 0) DarkOrangeGlow else SkyBlueGlow).copy(alpha = 0.16f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    // Scanning Horizontal Radar Line
                    val radarY = h * clockA
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, SkyBlueGlow, Color.White, DarkOrangeGlow, Color.Transparent)),
                        start = Offset(0f, radarY),
                        end = Offset(w, radarY),
                        strokeWidth = 3.dp.toPx()
                    )
                }
                2 -> {
                    // ENGINE 03: Twin Plasma Helix Spiral Waves
                    val steps = 42
                    for (strand in 0 until 2) {
                        val col = if (strand == 0) DarkOrangeGlow else SkyBlueGlow
                        val path = Path()
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val y = h * (0.12f + t * 0.72f)
                            val angle = t * 4.5f * PI.toFloat() + wavePhase + strand * PI.toFloat()
                            val x = center.x + sin(angle) * (w * 0.34f)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = col.copy(alpha = 0.36f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // Glowing helix rungs
                    for (i in 1..14) {
                        val t = i / 15f
                        val y = h * (0.12f + t * 0.72f)
                        val angle = t * 4.5f * PI.toFloat() + wavePhase
                        val x1 = center.x + sin(angle) * (w * 0.34f)
                        val x2 = center.x + sin(angle + PI.toFloat()) * (w * 0.34f)
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(DarkOrangeGlow.copy(alpha = 0.35f), SkyBlueGlow.copy(alpha = 0.35f))),
                            start = Offset(x1, y),
                            end = Offset(x2, y),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
                3 -> {
                    // ENGINE 04: Diagonal Meteor Shower + Rotating Diamond Prism Burst
                    for (m in 0 until 9) {
                        val phase = (clockA + m / 9f) % 1f
                        val startX = w * (0.1f + (m * 0.13f) % 0.9f) + phase * w * 0.45f
                        val startY = -60f + phase * (h + 120f)
                        val col = if (m % 2 == 0) DarkOrangeGlow else SkyBlueGlow
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, col.copy(alpha = 0.72f), Color.White),
                                start = Offset(startX - 55.dp.toPx(), startY - 55.dp.toPx()),
                                end = Offset(startX, startY)
                            ),
                            start = Offset(startX - 55.dp.toPx(), startY - 55.dp.toPx()),
                            end = Offset(startX, startY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // Counter-rotating diamond squircle prisms around logo
                    for (d in 0 until 2) {
                        val rot = (if (d == 0) 45f else -45f) + clockA * (if (d == 0) 90f else -90f)
                        val side = 198.dp.toPx() + d * 40.dp.toPx()
                        rotate(degrees = rot, pivot = centerPt) {
                            drawRoundRect(
                                color = (if (d == 0) DarkOrangeGlow else SkyBlueGlow).copy(alpha = 0.34f),
                                topLeft = Offset(centerPt.x - side / 2f, centerPt.y - side / 2f),
                                size = Size(side, side),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                        }
                    }
                }
                else -> {
                    // ENGINE 05: Sonic Equalizer Bars + Horizon Laser Scan
                    val barCount = 14
                    val gap = w / (barCount + 1)
                    for (b in 0 until barCount) {
                        val barWave = abs(sin(wavePhase + b * 0.55f))
                        val barHeight = (40f + barWave * 150f).dp.toPx()
                        val bx = gap * (b + 1)
                        val col = if (b % 2 == 0) DarkOrangeGlow else SkyBlueGlow
                        // Bottom equalizer bars
                        drawRoundRect(
                            color = col.copy(alpha = 0.25f),
                            topLeft = Offset(bx - 6.dp.toPx(), h - barHeight),
                            size = Size(12.dp.toPx(), barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        // Top mirrored bars
                        drawRoundRect(
                            color = col.copy(alpha = 0.16f),
                            topLeft = Offset(bx - 6.dp.toPx(), 0f),
                            size = Size(12.dp.toPx(), barHeight * 0.55f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    // Horizon Laser Sweep
                    val laserX = w * beamSweep
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, DarkOrangeGlow, Color.White, SkyBlueGlow, Color.Transparent)),
                        start = Offset(laserX, 0f),
                        end = Offset(laserX, h),
                        strokeWidth = 3.5.dp.toPx()
                    )
                }
            }

            // Rising glowing Dark Orange & Sky Blue sparks common across all black-stage presets
            particles.forEach { s ->
                val cycle = (particleClock + s.phase) % 1f
                val y = h * (s.baseY - cycle * s.speed * 1.35f)
                val x = w * s.xFrac + sin(cycle * PI * 2.0).toFloat() * 14f
                val twinkle = sin(cycle * PI).toFloat().coerceIn(0f, 1f)
                val col = if (s.isOrange) DarkOrangeGlow else SkyBlueGlow
                drawRoundRect(
                    color = col.copy(alpha = 0.78f * twinkle),
                    topLeft = Offset(x, y),
                    size = Size(s.widthDp.dp.toPx(), (s.widthDp * 2.8f).dp.toPx()),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Dynamic Engine Mode Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF0B0F19),
                border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(DarkOrangeGlow, SkyBlueGlow))),
                modifier = Modifier.alpha(titleAlpha.value)
            ) {
                Text(
                    text = modeTitle,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = SkyBlueGlow,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Center 3D Squircle Card Reveal + Laser Sweep
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(226.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((194f + breathe * 22f).dp)
                            .clip(RoundedCornerShape(44.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        DarkOrangeGlow.copy(alpha = 0.38f + breathe * 0.14f),
                                        Color.Transparent,
                                        SkyBlueGlow.copy(alpha = 0.38f + breathe * 0.14f)
                                    )
                                )
                            )
                    )

                    val squircleShape = RoundedCornerShape(38.dp)
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .graphicsLayer {
                                alpha = cardAlpha.value
                                val pulse = 1f + breathe * 0.032f
                                scaleX = cardScale.value * pulse
                                scaleY = cardScale.value * pulse
                                translationX = cardOffsetX.value
                                translationY = cardOffsetY.value - breathe * 6f
                                rotationX = cardPitchX.value
                                rotationY = cardSpinY.value
                                rotationZ = cardRollZ.value
                                cameraDistance = 14f * density
                            }
                            .clip(squircleShape)
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    listOf(borderColorA, GradientSkyBlue, borderColorB)
                                ),
                                shape = squircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_super_edu_orange_blue),
                            contentDescription = "SUPER RAS RAJASTHAN Modern Icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            DarkOrangeGlow.copy(alpha = 0.25f),
                                            Color.White.copy(alpha = 0.34f),
                                            SkyBlueGlow.copy(alpha = 0.28f),
                                            Color.Transparent
                                        ),
                                        start = Offset(beamSweep * 240f, 0f),
                                        end = Offset(beamSweep * 240f + 110f, 220f)
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "SUPER RAS RAJASTHAN",
                    style = TextStyle(
                        brush = Brush.horizontalGradient(
                            listOf(DarkOrangeGlow, Color.White, SkyBlueGlow, DarkOrangeGlow)
                        ),
                        fontSize = 26.sp,
                        letterSpacing = (2.4f - titleAlpha.value * 0.8f).sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .offset(x = titleSlideX.value.dp)
                        .alpha(titleAlpha.value)
                )

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = showTagline,
                    enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 2 }
                ) {
                    Text(
                        text = "डिजिटल शिक्षा का नया अध्याय • Dark Power Arena",
                        fontFamily = DevanagariFontFamily,
                        fontSize = 13.5.sp,
                        color = DarkOrangeGlow,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(
                    visible = showPills,
                    enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.86f)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val pills = listOf(
                            "RPSC RAS" to DarkOrangeGlow,
                            "Sainik" to SkyBlueGlow,
                            "RMS • RIMC" to DarkOrangeGlow,
                            "JNV" to SkyBlueGlow,
                            "Class 8–12" to DarkOrangeGlow
                        )
                        pills.forEach { (label, col) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = col.copy(alpha = 0.14f),
                                border = BorderStroke(1.1.dp, col.copy(alpha = 0.72f))
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Dark Orange → Sky Blue Laser Beam Progress Track
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val barW = maxWidth
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.value.coerceIn(0.03f, 1f))
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(DarkOrangeGlow, GradientSkyBlue, SkyBlueGlow)
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = (barW - 14.dp) * progress.value.coerceIn(0f, 1f))
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(Color.White, DarkOrangeGlow, Color.Transparent))
                            )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        fontFamily = DevanagariFontFamily,
                        fontSize = 12.5.sp,
                        color = SkyBlueGlow,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${(progress.value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = DarkOrangeGlow,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
