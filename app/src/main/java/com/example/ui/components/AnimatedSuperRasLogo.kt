package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.MagentaPulse
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGold
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern colorful, smoothly animated SUPER RAS RAJASTHAN emblem with:
 * - Modern glowing book + rocket pen nib artwork
 * - Dual counter-rotating cosmic study rings + orbiting energy sparks
 * - Gentle 3D tilt swing + vertical floating levitation + sweeping gloss sheen
 */
@Composable
fun AnimatedSuperRasLogo(
    size: Dp = 128.dp,
    modifier: Modifier = Modifier,
    showOrbitDots: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "superEduModernLogo")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "logoRingRotate"
    )
    val counterRingAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
        label = "logoCounterRing"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoGlowPulse"
    )
    val floatBobY by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoFloatBob"
    )
    val tiltSwing by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoTiltSwing"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -160f,
        targetValue = 340f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "logoShimmer"
    )

    val rainbowColors = listOf(
        ElectricCyan,
        EmeraldNeon,
        SaffronGold,
        MagentaPulse,
        CyberViolet,
        ElectricCyan
    )
    val density = LocalDensity.current.density

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        // Pulsing multi-color cosmic aura
        Box(
            modifier = Modifier
                .size(size * 0.94f)
                .scale(glowPulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ElectricCyan.copy(alpha = 0.42f),
                            CyberViolet.copy(alpha = 0.30f),
                            MagentaPulse.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Outer clockwise rainbow orbit ring + spark dots
        Canvas(
            modifier = Modifier
                .size(size * 0.98f)
                .rotate(ringAngle)
        ) {
            val r = this.size.minDimension / 2f - 3.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(rainbowColors),
                radius = r,
                style = Stroke(width = (size.value * 0.024f).coerceIn(2f, 3.8f).dp.toPx()),
                alpha = 0.92f
            )
            if (showOrbitDots) {
                val dotColors = listOf(ElectricCyan, WarmGold, MagentaPulse, EmeraldNeon)
                for (i in 0 until 6) {
                    val a = Math.toRadians((i * 60).toDouble())
                    val px = center.x + (r * cos(a)).toFloat()
                    val py = center.y + (r * sin(a)).toFloat()
                    drawCircle(
                        color = dotColors[i % dotColors.size],
                        radius = (size.value * 0.026f).coerceIn(2.0f, 4.2f).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Inner counter-rotating dashed telemetry ring
        Canvas(
            modifier = Modifier
                .size(size * 0.87f)
                .rotate(counterRingAngle)
        ) {
            val r = this.size.minDimension / 2f - 2.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(listOf(WarmGold, Color.Transparent, ElectricCyan, Color.Transparent, WarmGold)),
                radius = r,
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                ),
                alpha = 0.85f
            )
        }

        // Core modern ed-tech emblem with floating levitation + subtle 3D swing + gloss sheen
        Box(
            modifier = Modifier
                .size(size * 0.78f)
                .graphicsLayer {
                    translationY = floatBobY
                    rotationY = tiltSwing
                    cameraDistance = 12f * density
                }
                .clip(CircleShape)
                .border(
                    width = (size.value * 0.022f).coerceIn(1.5f, 3f).dp,
                    brush = Brush.sweepGradient(rainbowColors),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(R.drawable.ic_super_edu_modern_icon),
                contentDescription = "SUPER RAS RAJASTHAN Logo",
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
                                Color.White.copy(alpha = 0.28f),
                                ElectricCyan.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerX, 0f),
                            end = Offset(shimmerX + 75f, 135f)
                        )
                    )
            )
        }
    }
}
