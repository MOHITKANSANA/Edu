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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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
 * Colorful, smoothly animated SUPER RAS RAJASTHAN crest emblem with:
 * - Rotating rainbow sweep halo ring & orbiting sparkling dots
 * - Breathing multi-color neon glow pulse
 * - Diagonal gold-cyan shimmer across the generated colorful logo
 */
@Composable
fun AnimatedSuperRasLogo(
    size: Dp = 128.dp,
    modifier: Modifier = Modifier,
    showOrbitDots: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "superRasColorfulLogo")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "logoRingRotate"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoGlowPulse"
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoBreathe"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -160f,
        targetValue = 340f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "logoShimmer"
    )

    val rainbowColors = listOf(
        SaffronGold,
        MagentaPulse,
        CyberViolet,
        ElectricCyan,
        EmeraldNeon,
        WarmGold,
        SaffronGold
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        // Pulsing multi-color outer aura
        Box(
            modifier = Modifier
                .size(size * 0.92f)
                .scale(glowPulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            MagentaPulse.copy(alpha = 0.42f),
                            ElectricCyan.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Rotating rainbow ring + orbiting sparkle dots
        Canvas(
            modifier = Modifier
                .size(size * 0.97f)
                .rotate(ringAngle)
        ) {
            val r = this.size.minDimension / 2f - 3.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(rainbowColors),
                radius = r,
                style = Stroke(width = (size.value * 0.025f).coerceIn(2f, 4f).dp.toPx()),
                alpha = 0.92f
            )
            if (showOrbitDots) {
                val dotColors = listOf(WarmGold, MagentaPulse, ElectricCyan, EmeraldNeon)
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val px = center.x + (r * cos(a)).toFloat()
                    val py = center.y + (r * sin(a)).toFloat()
                    drawCircle(
                        color = dotColors[i % dotColors.size],
                        radius = (size.value * 0.024f).coerceIn(1.8f, 3.8f).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Core colorful emblem with subtle breathing scale & shimmer
        Box(
            modifier = Modifier
                .size(size * 0.78f)
                .scale(breatheScale)
                .clip(CircleShape)
                .border(
                    width = (size.value * 0.022f).coerceIn(1.5f, 3f).dp,
                    brush = Brush.sweepGradient(rainbowColors),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(R.drawable.ic_super_ras_colorful_1798693798295),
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
                                ElectricCyan.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerX, 0f),
                            end = Offset(shimmerX + 70f, 130f)
                        )
                    )
            )
        }
    }
}
