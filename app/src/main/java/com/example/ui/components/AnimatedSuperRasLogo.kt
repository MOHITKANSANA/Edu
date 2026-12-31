package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DarkOrangeGlow
import com.example.ui.theme.GradientSkyBlue
import com.example.ui.theme.SkyBlueGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Brand-new Dark Orange + Sky Blue squircle emblem with completely redesigned motion:
 * - Zero circular wireframe rings; uses sleek glowing squircle card + corner spark beacons
 * - Dual ambient corner glow (Dark Orange + Sky Blue) + breathing gradient border
 * - Gentle 3D pitch-yaw levitation + dual diagonal light sheen across the emblem
 */
@Composable
fun AnimatedSuperRasLogo(
    size: Dp = 128.dp,
    modifier: Modifier = Modifier,
    showOrbitDots: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "superEduSquircleLogo")
    val beamPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "beamPhase"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoGlowPulse"
    )
    val floatY by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoFloatY"
    )
    val tiltY by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(2900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoTiltY"
    )
    val tiltX by infinite.animateFloat(
        initialValue = 4f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoTiltX"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -170f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "logoShimmer"
    )
    val borderColorA by infinite.animateColor(
        initialValue = DarkOrangeGlow,
        targetValue = SkyBlueGlow,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "borderColorA"
    )
    val borderColorB by infinite.animateColor(
        initialValue = SkyBlueGlow,
        targetValue = DarkOrangeGlow,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "borderColorB"
    )

    val cornerRadius = size * 0.24f
    val squircle = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current.density

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        // Dual-tone ambient Dark Orange + Sky Blue aura glow
        Box(
            modifier = Modifier
                .size(size * 0.94f)
                .scale(glowPulse)
                .clip(squircle)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            DarkOrangeGlow.copy(alpha = 0.42f),
                            Color.Transparent,
                            SkyBlueGlow.copy(alpha = 0.42f)
                        ),
                        start = Offset(0f, 300f),
                        end = Offset(300f, 0f)
                    )
                )
        )

        // Floating corner light beacons gliding along the squircle perimeter
        if (showOrbitDots) {
            Canvas(modifier = Modifier.size(size * 0.96f)) {
                val pad = 4.dp.toPx()
                val left = pad
                val right = this.size.width - pad
                val top = pad
                val bottom = this.size.height - pad
                val pulseR = (size.value * 0.025f).coerceIn(2f, 4f).dp.toPx()

                val corners = listOf(
                    Offset(left, top) to SkyBlueGlow,
                    Offset(right, top) to DarkOrangeGlow,
                    Offset(right, bottom) to SkyBlueGlow,
                    Offset(left, bottom) to DarkOrangeGlow
                )
                corners.forEachIndexed { idx, (pos, col) ->
                    val wave = 0.55f + 0.45f * sin(beamPhase + idx * 1.57f)
                    drawCircle(
                        color = col.copy(alpha = 0.35f * wave),
                        radius = pulseR * (1.8f + wave * 0.6f),
                        center = pos
                    )
                    drawCircle(
                        color = col.copy(alpha = 0.95f),
                        radius = pulseR * (0.75f + 0.25f * wave),
                        center = pos
                    )
                }
            }
        }

        // Core floating Dark Orange + Sky Blue rounded-squircle emblem
        Box(
            modifier = Modifier
                .size(size * 0.80f)
                .graphicsLayer {
                    translationY = floatY
                    rotationY = tiltY
                    rotationX = tiltX
                    cameraDistance = 14f * density
                }
                .clip(squircle)
                .border(
                    width = (size.value * 0.024f).coerceIn(1.8f, 3.2f).dp,
                    brush = Brush.linearGradient(
                        colors = listOf(borderColorA, GradientSkyBlue, borderColorB),
                        start = Offset(
                            x = 120f + cos(beamPhase) * 120f,
                            y = 120f + sin(beamPhase) * 120f
                        ),
                        end = Offset(
                            x = 120f - cos(beamPhase) * 120f,
                            y = 120f - sin(beamPhase) * 120f
                        )
                    ),
                    shape = squircle
                )
        ) {
            Image(
                painter = painterResource(R.drawable.ic_super_edu_orange_blue),
                contentDescription = "SUPER RAS RAJASTHAN Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Dual-tint diagonal gloss beam sweeping across the emblem
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                DarkOrangeGlow.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.28f),
                                SkyBlueGlow.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerX, 0f),
                            end = Offset(shimmerX + 85f, 150f)
                        )
                    )
            )
        }
    }
}
