package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarSeed(
    val xFrac: Float,
    val baseY: Float,
    val speed: Float,
    val radiusDp: Float,
    val colorIndex: Int,
    val phase: Float,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplashScreen(
    isReturningUser: Boolean = false,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.18f) }
    val emblemTiltX = remember { Animatable(24f) }
    val emblemTiltY = remember { Animatable(-80f) }
    val emblemAlpha = remember { Animatable(0f) }
    val haloExpand = remember { Animatable(0.35f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffset = remember { Animatable(36f) }
    val exitScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    var showTagline by remember { mutableStateOf(false) }
    var showPills by remember { mutableStateOf(false) }

    val statusText by remember {
        derivedStateOf {
            when {
                progress.value < 0.34f -> "Igniting Smart Study Engine..."
                progress.value < 0.72f -> "Loading Interactive Flowcharts, Courses & Battles..."
                else -> "पधारो डिजिटल गुरुकुल • Ready!"
            }
        }
    }

    val stars = remember {
        listOf(
            StarSeed(0.08f, 0.86f, 0.32f, 3.0f, 0, 0.0f),
            StarSeed(0.18f, 0.64f, 0.25f, 2.4f, 1, 0.35f),
            StarSeed(0.27f, 0.92f, 0.38f, 3.4f, 2, 0.15f),
            StarSeed(0.38f, 0.75f, 0.22f, 2.1f, 3, 0.65f),
            StarSeed(0.50f, 0.89f, 0.33f, 2.9f, 0, 0.48f),
            StarSeed(0.63f, 0.70f, 0.27f, 3.3f, 1, 0.12f),
            StarSeed(0.74f, 0.87f, 0.35f, 2.5f, 2, 0.78f),
            StarSeed(0.84f, 0.56f, 0.24f, 3.1f, 3, 0.29f),
            StarSeed(0.92f, 0.81f, 0.29f, 2.6f, 0, 0.58f),
            StarSeed(0.13f, 0.34f, 0.21f, 2.5f, 1, 0.88f),
            StarSeed(0.87f, 0.28f, 0.23f, 2.8f, 2, 0.18f),
            StarSeed(0.49f, 0.20f, 0.19f, 2.3f, 3, 0.52f),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cosmicEdSplash")
    val outerOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "outerOrbit"
    )
    val innerOrbit by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Restart),
        label = "innerOrbit"
    )
    val rippleWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "rippleWave"
    )
    val auroraShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "auroraShift"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val starClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "starClock"
    )
    val sweepX by infiniteTransition.animateFloat(
        initialValue = -220f,
        targetValue = 420f,
        animationSpec = infiniteRepeatable(tween(1550, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweepX"
    )

    LaunchedEffect(Unit) {
        launch { emblemAlpha.animateTo(1f, tween(320)) }
        launch {
            emblemScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            emblemTiltY.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            emblemTiltX.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            haloExpand.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            titleAlpha.animateTo(1f, tween(520))
        }
        launch {
            delay(180)
            titleOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch {
            delay(360)
            showTagline = true
        }
        launch {
            delay(500)
            showPills = true
        }
    }

    LaunchedEffect(Unit) {
        val totalMs = if (isReturningUser) 1200 else 2350
        progress.animateTo(1f, tween(totalMs, easing = FastOutSlowInEasing))
        delay(if (isReturningUser) 90 else 150)
        launch { exitScale.animateTo(1.12f, tween(260, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(220))
        onFinished()
    }

    val density = LocalDensity.current.density
    val palette = listOf(ElectricCyan, WarmGold, MagentaPulse, EmeraldNeon)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .scale(exitScale.value)
            .alpha(exitAlpha.value)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF06091B), Color(0xFF0F1141), Color(0xFF1D114A), Color(0xFF06091B))
                )
            )
    ) {
        // Futuristic Aurora Wave + Expanding Portal Ripples + Rising Stars
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle glowing aurora ribbon waves
            for (waveIdx in 0 until 2) {
                val baseY = size.height * (if (waveIdx == 0) 0.28f else 0.72f)
                val waveColor = if (waveIdx == 0) ElectricCyan.copy(alpha = 0.14f) else MagentaPulse.copy(alpha = 0.12f)
                val path = Path()
                path.moveTo(0f, baseY)
                var x = 0f
                while (x <= size.width + 24f) {
                    val norm = x / size.width.coerceAtLeast(1f)
                    val y = baseY + sin(norm * 5f + auroraShift + waveIdx * 1.4f) * 34.dp.toPx()
                    path.lineTo(x, y)
                    x += 24f
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, waveColor, CyberViolet.copy(alpha = 0.16f), Color.Transparent)),
                    style = Stroke(width = 28.dp.toPx())
                )
            }

            // Concentric portal radar ripples expanding from center
            val cx = center.x
            val cy = size.height * 0.43f
            for (rIdx in 0 until 3) {
                val phase = (rippleWave + rIdx / 3f) % 1f
                val radius = (70.dp.toPx() + phase * (size.minDimension * 0.52f))
                val alpha = (1f - phase) * 0.34f
                val col = when (rIdx) {
                    0 -> ElectricCyan
                    1 -> MagentaPulse
                    else -> SaffronGold
                }
                drawCircle(
                    color = col.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2.4f - phase * 1.4f).dp.toPx())
                )
            }

            // Rising colorful smart particles
            stars.forEach { s ->
                val cycle = (starClock + s.phase) % 1f
                val y = size.height * (s.baseY - cycle * s.speed * 1.35f)
                val x = size.width * s.xFrac + sin(cycle * PI * 2.0).toFloat() * 16f
                val twinkle = sin(cycle * PI).toFloat().coerceIn(0f, 1f)
                val c = palette[s.colorIndex % palette.size]
                drawCircle(
                    color = c.copy(alpha = 0.72f * twinkle),
                    radius = s.radiusDp.dp.toPx() * (0.7f + 0.5f * twinkle),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.6f * twinkle),
                    radius = (s.radiusDp * 0.4f).dp.toPx(),
                    center = Offset(x, y)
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
            // Top Futuristic Pill Badge
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(ElectricCyan, MagentaPulse, SaffronGold))),
                modifier = Modifier.alpha(titleAlpha.value)
            ) {
                Text(
                    text = "✦ MODERN DIGITAL EDUCATION PLATFORM ✦",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Center 3D Animated New Education Icon Portal
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(248.dp)
                ) {
                    // Radial neon aura
                    Box(
                        modifier = Modifier
                            .size((196f + breathe * 34f).dp)
                            .scale(haloExpand.value)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ElectricCyan.copy(alpha = 0.40f + breathe * 0.14f),
                                        CyberViolet.copy(alpha = 0.24f),
                                        MagentaPulse.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Outer futuristic cyan-gold-magenta telemetry ring
                    Canvas(
                        modifier = Modifier
                            .size(236.dp)
                            .scale(haloExpand.value)
                            .rotate(outerOrbit)
                    ) {
                        val r = size.minDimension / 2f - 6.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(ElectricCyan, EmeraldNeon, Color.Transparent, WarmGold, MagentaPulse, Color.Transparent, ElectricCyan)
                            ),
                            radius = r,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 10f), 0f)
                            )
                        )
                        for (i in 0 until 12) {
                            val angle = Math.toRadians((i * 30).toDouble())
                            val px = center.x + ((r + 2.dp.toPx()) * cos(angle)).toFloat()
                            val py = center.y + ((r + 2.dp.toPx()) * sin(angle)).toFloat()
                            drawCircle(
                                color = palette[i % palette.size],
                                radius = if (i % 3 == 0) 3.8.dp.toPx() else 2.0.dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }

                    // Inner counter-rotating arc ring
                    Canvas(
                        modifier = Modifier
                            .size(196.dp)
                            .scale(haloExpand.value)
                            .rotate(innerOrbit)
                    ) {
                        val r = size.minDimension / 2f - 3.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(WarmGold, ElectricCyan, Color.Transparent, MagentaPulse, Color.Transparent, WarmGold)
                            ),
                            radius = r,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }

                    // Modern Ed-Tech Emblem with 3D spring flip & diagonal light sweep
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .graphicsLayer {
                                alpha = emblemAlpha.value
                                val floatScale = 1f + breathe * 0.036f
                                scaleX = emblemScale.value * floatScale
                                scaleY = emblemScale.value * floatScale
                                rotationY = emblemTiltY.value
                                rotationX = emblemTiltX.value
                                translationY = -breathe * 7f
                                cameraDistance = 12f * density
                            }
                            .clip(CircleShape)
                            .border(
                                width = 3.dp,
                                brush = Brush.sweepGradient(
                                    listOf(ElectricCyan, EmeraldNeon, WarmGold, MagentaPulse, CyberViolet, ElectricCyan)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_super_edu_modern_icon),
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
                                            Color.White.copy(alpha = 0.34f),
                                            ElectricCyan.copy(alpha = 0.24f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sweepX, 0f),
                                        end = Offset(sweepX + 95f, 190f)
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
                            listOf(ElectricCyan, Color.White, WarmGold, MagentaPulse, ElectricCyan)
                        ),
                        fontSize = 26.sp,
                        letterSpacing = (2.4f - titleAlpha.value * 0.9f).sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .offset(y = titleOffset.value.dp)
                        .alpha(titleAlpha.value)
                )

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = showTagline,
                    enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 2 }
                ) {
                    Text(
                        text = "डिजिटल शिक्षा का नया अध्याय • Smart Study Arena",
                        fontFamily = DevanagariFontFamily,
                        fontSize = 13.5.sp,
                        color = WarmGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(
                    visible = showPills,
                    enter = fadeIn(tween(450)) + scaleIn(initialScale = 0.85f)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val pills = listOf(
                            "RPSC RAS" to ElectricCyan,
                            "Sainik" to EmeraldNeon,
                            "RMS • RIMC" to WarmGold,
                            "JNV" to MagentaPulse,
                            "Class 8–12" to CyberViolet
                        )
                        pills.forEach { (label, col) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = col.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, col.copy(alpha = 0.65f))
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

            // Bottom Laser Beam Loader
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
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.value.coerceIn(0.03f, 1f))
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CyberViolet, ElectricCyan, EmeraldNeon, WarmGold)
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
                                Brush.radialGradient(listOf(Color.White, ElectricCyan, Color.Transparent))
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
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${(progress.value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
