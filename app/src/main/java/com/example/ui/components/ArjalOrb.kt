package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.OrbState
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepRuby
import com.example.ui.theme.FlameRed
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class SphereParticle(
    val x: Float,
    val y: Float,
    val z: Float,
    val sizeScale: Float
)

/**
 * Native Jetpack Compose Canvas recreation of the ARJAL Crimson AI Orb across its states:
 * - IDLE: Slowly rotating luminous crimson silk plasma orb
 * - LISTENING: Reactive glowing red plasma orb with flowing ribbons, pulse halos & side equalizer bars
 * - THINKING: 3D Fibonacci-lattice particle sphere with hundreds of rotating crimson dots
 * - SPEAKING: Glowing crimson orb with live neon-red equatorial audio waveform & side equalizer bars
 */
@Composable
fun ArjalOrb(
    orbState: OrbState,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    orbDiameter: Dp = 210.dp,
    showSideEqualizers: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arjal_orb_anim")

    val rotationPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val fastWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_wave"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "smooth_audio_level"
    )

    // Smooth cinematic blend weights between visual modes
    val thinkingBlend by animateFloatAsState(
        targetValue = if (orbState == OrbState.THINKING) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "thinking_blend"
    )
    val speakingBlend by animateFloatAsState(
        targetValue = if (orbState == OrbState.SPEAKING) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "speaking_blend"
    )
    val listeningBlend by animateFloatAsState(
        targetValue = if (orbState == OrbState.LISTENING) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "listening_blend"
    )

    // Precompute 340 Fibonacci-sphere 3D points once for smooth 60fps THINKING particle sphere
    val particles = remember {
        val count = 340
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        List(count) { i ->
            val y = 1.0 - (i.toDouble() / (count - 1)) * 2.0
            val radiusAtY = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val theta = goldenAngle * i
            SphereParticle(
                x = (cos(theta) * radiusAtY).toFloat(),
                y = y.toFloat(),
                z = (sin(theta) * radiusAtY).toFloat(),
                sizeScale = 0.7f + ((i * 37) % 10) * 0.06f
            )
        }
    }

    val stateDesc = when (orbState) {
        OrbState.IDLE -> "ARJAL AI orb ready"
        OrbState.LISTENING -> "ARJAL AI orb listening"
        OrbState.THINKING -> "ARJAL AI orb thinking"
        OrbState.SPEAKING -> "ARJAL AI orb speaking"
    }

    Box(
        modifier = modifier
            .height(orbDiameter + 34.dp)
            .width(if (showSideEqualizers) orbDiameter + 120.dp else orbDiameter + 40.dp)
            .semantics { contentDescription = stateDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (orbDiameter.toPx() / 2f) * (0.86f + 0.04f * breathe + 0.06f * smoothLevel)

            // 1. Ambient cinematic crimson outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonRed.copy(alpha = 0.34f + 0.16f * smoothLevel + 0.08f * breathe),
                        CrimsonRed.copy(alpha = 0.15f + 0.08f * listeningBlend),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.65f
                ),
                radius = baseRadius * 1.65f,
                center = center
            )

            // 2. Pulsating outer concentric sonar rings (prominent when LISTENING or IDLE)
            val ringCount = 3
            for (i in 0 until ringCount) {
                val ringProgress = ((rotationPhase / (2f * PI.toFloat())) + i / ringCount.toFloat()) % 1f
                val ringRadius = baseRadius * (1.03f + ringProgress * (0.28f + 0.16f * listeningBlend + 0.12f * smoothLevel))
                val ringAlpha = (1f - ringProgress) * (0.22f + 0.28f * listeningBlend + 0.15f * speakingBlend)
                if (ringAlpha > 0.02f) {
                    drawCircle(
                        color = NeonRed.copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.5f + (1f - ringProgress) * 1.4f))
                    )
                }
            }

            // 3. Side audio equalizer bars flanking the orb (LISTENING & SPEAKING)
            if (showSideEqualizers) {
                val eqIntensity = (listeningBlend + speakingBlend).coerceIn(0f, 1f)
                if (eqIntensity > 0.05f) {
                    drawSideEqualizerBars(
                        center = center,
                        orbRadius = baseRadius,
                        phase = fastWavePhase,
                        audioLevel = smoothLevel,
                        alphaFactor = eqIntensity
                    )
                }
            }

            // 4. Deep obsidian inner sphere core with crimson rim lighting
            val coreAlpha = (1f - thinkingBlend * 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ObsidianBlack.copy(alpha = 0.96f * coreAlpha),
                        Color(0xFF1A0307).copy(alpha = 0.92f * coreAlpha),
                        CrimsonRed.copy(alpha = 0.52f * coreAlpha),
                        NeonRed.copy(alpha = 0.85f * coreAlpha)
                    ),
                    center = Offset(center.x, center.y - baseRadius * 0.1f),
                    radius = baseRadius
                ),
                radius = baseRadius,
                center = center
            )

            // 5. Flowing luminous crimson silk ribbons (IDLE & LISTENING state)
            val ribbonAlpha = (1f - thinkingBlend * 0.85f) * (1f - speakingBlend * 0.55f)
            if (ribbonAlpha > 0.05f) {
                drawSilkPlasmaRibbons(
                    center = center,
                    radius = baseRadius,
                    rotation = rotationPhase,
                    wavePhase = fastWavePhase,
                    audioLevel = smoothLevel,
                    alphaScale = ribbonAlpha
                )
            }

            // 6. 3D Rotating Fibonacci Particle Sphere (THINKING state)
            if (thinkingBlend > 0.04f) {
                drawThinkingParticleSphere(
                    center = center,
                    radius = baseRadius * 0.96f,
                    particles = particles,
                    angleY = rotationPhase * 1.5f,
                    angleX = sin(rotationPhase) * 0.35f + 0.25f,
                    alphaScale = thinkingBlend
                )
            }

            // 7. Luminous Equatorial Audio Waveform inside Sphere (SPEAKING state)
            if (speakingBlend > 0.04f) {
                drawSpeakingEquatorialWave(
                    center = center,
                    radius = baseRadius,
                    phase = fastWavePhase * 1.8f,
                    audioLevel = smoothLevel.coerceAtLeast(0.32f),
                    alphaScale = speakingBlend
                )
            }

            // 8. Crisp glowing sphere outer glass rim
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        NeonRed.copy(alpha = 0.95f),
                        FlameRed.copy(alpha = 0.85f),
                        CrimsonRed.copy(alpha = 0.55f),
                        PureWhite.copy(alpha = 0.65f),
                        NeonRed.copy(alpha = 0.95f)
                    ),
                    center = center
                ),
                radius = baseRadius,
                center = center,
                style = Stroke(width = (2.4f + 1.4f * smoothLevel).dp.toPx() * 0.45f)
            )
        }
    }
}

private fun DrawScope.drawSilkPlasmaRibbons(
    center: Offset,
    radius: Float,
    rotation: Float,
    wavePhase: Float,
    audioLevel: Float,
    alphaScale: Float
) {
    val layers = 6
    for (layer in 0 until layers) {
        val path = Path()
        val tilt = (layer * 0.52f) + rotation * (if (layer % 2 == 0) 0.7f else -0.55f)
        val steps = 72
        val amp = radius * (0.14f + 0.14f * audioLevel + (layer % 3) * 0.04f)

        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * (2.0 * PI).toFloat()
            val harmonic = sin(t * 2f + wavePhase + layer * 0.9f) * amp * 0.55f +
                cos(t * 3f - rotation + layer) * amp * 0.3f

            val localX = cos(t) * (radius * 0.92f)
            val localY = sin(t) * (radius * (0.38f + (layer % 3) * 0.14f)) + harmonic * 0.45f

            val cosA = cos(tilt)
            val sinA = sin(tilt)
            val rx = localX * cosA - localY * sinA
            val ry = localX * sinA + localY * cosA

            // Keep ribbon smoothly clipped inside the orb silhouette
            val dist = sqrt(rx * rx + ry * ry)
            val clamp = if (dist > radius * 0.96f) (radius * 0.96f) / dist else 1f
            val px = center.x + rx * clamp
            val py = center.y + ry * clamp

            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }

        val strokeColor = when (layer % 3) {
            0 -> NeonRed
            1 -> FlameRed
            else -> Color(0xFFFFB3C0)
        }
        // Soft glow pass
        drawPath(
            path = path,
            color = CrimsonRed.copy(alpha = 0.24f * alphaScale),
            style = Stroke(width = 10f, cap = StrokeCap.Round)
        )
        // Sharp luminous filament pass
        drawPath(
            path = path,
            color = strokeColor.copy(alpha = (0.48f + (layer % 2) * 0.26f) * alphaScale),
            style = Stroke(width = 2.4f + (layer % 2) * 1.0f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawThinkingParticleSphere(
    center: Offset,
    radius: Float,
    particles: List<SphereParticle>,
    angleY: Float,
    angleX: Float,
    alphaScale: Float
) {
    val cosY = cos(angleY)
    val sinY = sin(angleY)
    val cosX = cos(angleX)
    val sinX = sin(angleX)

    for (p in particles) {
        // Rotate around Y axis
        val x1 = p.x * cosY - p.z * sinY
        val z1 = p.x * sinY + p.z * cosY
        // Rotate around X axis
        val y2 = p.y * cosX - z1 * sinX
        val z2 = p.y * sinX + z1 * cosX

        val depth = (z2 + 1.25f) / 2.25f // 0..1 back-to-front
        val px = center.x + x1 * radius
        val py = center.y + y2 * radius
        val dotRadius = (1.4f + depth * 2.5f) * p.sizeScale
        val dotAlpha = (0.14f + depth * 0.86f).coerceIn(0f, 1f) * alphaScale
        val dotColor = if (depth > 0.72f) FlameRed else if (depth > 0.4f) NeonRed else CrimsonRed

        drawCircle(
            color = dotColor.copy(alpha = dotAlpha),
            radius = dotRadius,
            center = Offset(px, py)
        )
    }

    // Subtle floating outer spark particles
    for (i in 0 until 18) {
        val theta = angleY * 0.6f + i * (2f * PI.toFloat() / 18f)
        val r = radius * (1.06f + 0.12f * sin(angleY * 2f + i))
        drawCircle(
            color = NeonRed.copy(alpha = 0.55f * alphaScale),
            radius = 2.1f,
            center = Offset(center.x + cos(theta) * r, center.y + sin(theta) * r)
        )
    }
}

private fun DrawScope.drawSpeakingEquatorialWave(
    center: Offset,
    radius: Float,
    phase: Float,
    audioLevel: Float,
    alphaScale: Float
) {
    val steps = 80
    for (waveIdx in 0..2) {
        val path = Path()
        val freq = 2.4f + waveIdx * 0.9f
        val phaseShift = phase + waveIdx * 1.1f
        val ampScale = (0.28f - waveIdx * 0.06f) * (0.55f + 0.75f * audioLevel)

        for (i in 0..steps) {
            val normX = (i.toFloat() / steps) * 2f - 1f // -1..1
            val edgeEnvelope = sqrt((1f - normX * normX).coerceAtLeast(0f))
            val x = center.x + normX * radius * 0.95f
            val yOffset = sin(normX * PI.toFloat() * freq + phaseShift) *
                radius * ampScale * edgeEnvelope
            val y = center.y + yOffset
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        // Glow stroke
        drawPath(
            path = path,
            color = NeonRed.copy(alpha = (0.34f - waveIdx * 0.08f) * alphaScale),
            style = Stroke(width = 14f - waveIdx * 3f, cap = StrokeCap.Round)
        )
        // Bright core filament
        drawPath(
            path = path,
            color = (if (waveIdx == 0) PureWhite else FlameRed).copy(
                alpha = (0.92f - waveIdx * 0.22f) * alphaScale
            ),
            style = Stroke(width = 3.8f - waveIdx * 0.8f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSideEqualizerBars(
    center: Offset,
    orbRadius: Float,
    phase: Float,
    audioLevel: Float,
    alphaFactor: Float
) {
    val barsPerSide = 9
    val barWidth = 3.5f
    val barSpacing = 7.2f
    val startGap = orbRadius + 14f
    val maxBarHeight = orbRadius * (0.48f + 0.42f * audioLevel)

    for (side in listOf(-1f, 1f)) {
        for (i in 0 until barsPerSide) {
            val falloff = 1f - (i.toFloat() / barsPerSide) * 0.72f
            val dynamic = 0.25f + 0.75f * kotlin.math.abs(sin(phase * 1.9f + i * 0.65f + side))
            val h = (maxBarHeight * falloff * dynamic).coerceAtLeast(6f)
            val x = center.x + side * (startGap + i * barSpacing)
            val top = center.y - h / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CrimsonRed.copy(alpha = 0.25f * alphaFactor),
                        NeonRed.copy(alpha = 0.95f * alphaFactor),
                        PureWhite.copy(alpha = 0.85f * alphaFactor),
                        NeonRed.copy(alpha = 0.95f * alphaFactor),
                        CrimsonRed.copy(alpha = 0.25f * alphaFactor)
                    ),
                    startY = top,
                    endY = top + h
                ),
                topLeft = Offset(x - barWidth / 2f, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Sleek crimson-bordered status pill matching Reference 1 ("● LISTENING", "◌ THINKING", "ılı SPEAKING")
 */
@Composable
fun OrbStatusPill(
    orbState: OrbState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "status_pill")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pill_pulse"
    )

    val label = when (orbState) {
        OrbState.IDLE -> "READY"
        OrbState.LISTENING -> "LISTENING..."
        OrbState.THINKING -> "THINKING..."
        OrbState.SPEAKING -> "SPEAKING..."
    }

    val borderBrush = Brush.horizontalGradient(
        colors = listOf(
            CrimsonRed.copy(alpha = 0.55f),
            NeonRed.copy(alpha = if (orbState == OrbState.IDLE) 0.55f else 0.95f),
            CrimsonRed.copy(alpha = 0.55f)
        )
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xDD1A0509),
                        Color(0xEE2B0810),
                        Color(0xDD1A0509)
                    )
                )
            )
            .border(width = 1.2.dp, brush = borderBrush, shape = RoundedCornerShape(50))
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (orbState) {
            OrbState.LISTENING -> {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = pulse))
                        .border(2.dp, NeonRed, CircleShape)
                )
            }
            OrbState.THINKING -> {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val dots = 8
                    val r = size.minDimension / 2.4f
                    for (i in 0 until dots) {
                        val angle = (i * 2.0 * PI / dots).toFloat()
                        val alpha = ((i.toFloat() / dots) + pulse) % 1f
                        drawCircle(
                            color = FlameRed.copy(alpha = alpha.coerceIn(0.2f, 1f)),
                            radius = 1.8.dp.toPx(),
                            center = Offset(
                                size.width / 2f + cos(angle) * r,
                                size.height / 2f + sin(angle) * r
                            )
                        )
                    }
                }
            }
            OrbState.SPEAKING -> {
                Canvas(modifier = Modifier.size(width = 16.dp, height = 14.dp)) {
                    val heights = listOf(0.45f, 0.95f, 0.65f, 0.85f)
                    val barW = 2.dp.toPx()
                    val step = size.width / heights.size
                    heights.forEachIndexed { idx, frac ->
                        val h = size.height * (frac * (0.55f + 0.45f * pulse))
                        drawRoundRect(
                            color = FlameRed,
                            topLeft = Offset(idx * step + 1f, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
            OrbState.IDLE -> {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CrimsonRed)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = PureWhite
        )
    }
}

/**
 * Full-width horizontal crimson equalizer waveform for Voice Assistant screen (matching Reference 2)
 */
@Composable
fun HorizontalCrimsonWaveform(
    audioLevel: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "horiz_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "horiz_phase"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = if (isActive) audioLevel.coerceIn(0.2f, 1f) else 0.08f,
        animationSpec = tween(100),
        label = "horiz_level"
    )

    Canvas(modifier = modifier.height(44.dp)) {
        val barCount = 37
        val centerIdx = barCount / 2f
        val barW = 3.dp.toPx()
        val gap = (size.width - barCount * barW) / (barCount - 1).coerceAtLeast(1)

        // Subtle red glow baseline
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    NeonRed.copy(alpha = if (isActive) 0.55f else 0.2f),
                    Color.Transparent
                )
            ),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.2.dp.toPx()
        )

        for (i in 0 until barCount) {
            val distFromCenter = kotlin.math.abs(i - centerIdx) / centerIdx
            val envelope = (1f - distFromCenter * distFromCenter).coerceAtLeast(0.08f)
            val wave = if (isActive) {
                0.28f + 0.72f * kotlin.math.abs(sin(phase + i * 0.45f))
            } else {
                0.15f + 0.12f * kotlin.math.abs(sin(phase * 0.5f + i * 0.35f))
            }
            val barHeight = (size.height * envelope * wave * (0.4f + 0.65f * smoothLevel))
                .coerceIn(3.dp.toPx(), size.height)
            val x = i * (barW + gap)
            val y = (size.height - barHeight) / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CrimsonRed.copy(alpha = 0.6f),
                        NeonRed,
                        PureWhite.copy(alpha = if (envelope > 0.65f && isActive) 0.9f else 0.35f),
                        NeonRed,
                        CrimsonRed.copy(alpha = 0.6f)
                    ),
                    startY = y,
                    endY = y + barHeight
                ),
                topLeft = Offset(x, y),
                size = Size(barW, barHeight),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
