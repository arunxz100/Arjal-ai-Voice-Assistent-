package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PreferredLanguage
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCrimsonBg
import com.example.ui.theme.FlameRed
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray

/**
 * Full-bleed obsidian black background with subtle cinematic crimson ambient lighting
 * matching the supplied ARJAL AI VOICE reference designs.
 */
@Composable
fun ArjalBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .drawBehind {
                // Top-right subtle crimson rim glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CrimsonRed.copy(alpha = 0.22f),
                            DeepCrimsonBg.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
                // Center-bottom subtle warm crimson horizon reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonRed.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.88f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.88f)
                )
            }
    ) {
        content()
    }
}

/**
 * Iconic ARJAL AI VOICE wordmark with neon crimson AI accent and glowing horizon bar.
 */
@Composable
fun ArjalWordmark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false,
    fontSizeSp: Float = 20f
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = PureWhite,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = fontSizeSp.sp,
                        letterSpacing = 1.6.sp
                    )
                ) {
                    append("ARJAL ")
                }
                withStyle(
                    SpanStyle(
                        color = NeonRed,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = fontSizeSp.sp,
                        letterSpacing = 1.6.sp
                    )
                ) {
                    append("AI ")
                }
                withStyle(
                    SpanStyle(
                        color = PureWhite,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = fontSizeSp.sp,
                        letterSpacing = 1.4.sp
                    )
                ) {
                    append("VOICE")
                }
            }
        )
        if (showTagline) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                NeonRed,
                                PureWhite.copy(alpha = 0.8f),
                                NeonRed,
                                Color.Transparent
                            )
                        )
                    )
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "TALK • LISTEN • RESPOND",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryGray,
                letterSpacing = 2.2.sp
            )
        }
    }
}

/**
 * Glassmorphic dark card with subtle crimson neon gradient border.
 */
@Composable
fun CrimsonGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = if (highlighted) {
            listOf(NeonRed, CrimsonRed.copy(alpha = 0.7f), FlameRed)
        } else {
            listOf(
                NeonRed.copy(alpha = 0.48f),
                CrimsonBorder.copy(alpha = 0.25f),
                CrimsonRed.copy(alpha = 0.45f)
            )
        }
    )

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = GlassCardFill,
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CrimsonRed.copy(alpha = if (highlighted) 0.14f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            content()
        }
    }
}

/**
 * Large circular glowing crimson microphone button matching References 1-3.
 */
@Composable
fun GlowingMicButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    label: String? = null,
    testTagName: String = "mic_button"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_glow")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.28f else 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 850 else 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_halo_scale"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size + 32.dp)
        ) {
            // Outer pulsating crimson halo rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseR = size.toPx() / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonRed.copy(alpha = if (isActive) 0.55f else 0.34f),
                            CrimsonRed.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = baseR * haloScale * 1.32f
                    ),
                    radius = baseR * haloScale * 1.32f,
                    center = c
                )
                drawCircle(
                    color = NeonRed.copy(alpha = if (isActive) 0.7f else 0.35f),
                    radius = baseR * haloScale,
                    center = c,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }

            // Main circular tactile button
            Surface(
                modifier = Modifier
                    .size(size)
                    .minimumInteractiveComponentSize()
                    .testTag(testTagName)
                    .clip(CircleShape)
                    .clickable(onClick = onClick),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(FlameRed, NeonRed, CrimsonRed))
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    NeonRed,
                                    CrimsonRed,
                                    Color(0xFF700618)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isActive) "Stop or interrupt" else "Tap to speak",
                        tint = PureWhite,
                        modifier = Modifier.size(size * 0.44f)
                    )
                }
            }
        }

        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite
            )
        }
    }
}

/**
 * Sleek segmented language pill matching Reference 2: [Translate Icon] हिंदी | English | Hinglish
 */
@Composable
fun LanguageTogglePill(
    selectedLanguage: PreferredLanguage,
    onSelectLanguage: (PreferredLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xDD14080B))
            .border(1.dp, CrimsonBorder, RoundedCornerShape(50))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Translate,
            contentDescription = "Response language",
            tint = FlameRed,
            modifier = Modifier
                .padding(start = 8.dp, end = 4.dp)
                .size(16.dp)
        )
        listOf(
            PreferredLanguage.HINDI,
            PreferredLanguage.ENGLISH,
            PreferredLanguage.AUTO_HINGLISH
        ).forEach { lang ->
            val selected = lang == selectedLanguage
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(CrimsonRed, NeonRed))
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onSelectLanguage(lang) }
                    .testTag("lang_pill_${lang.code}")
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) PureWhite else SecondaryGray
                )
            }
        }
    }
}

/**
 * Compact circular glowing crimson mini-orb avatar for AI chat message bubbles.
 */
@Composable
fun MiniArjalAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1A0408), CrimsonRed, NeonRed),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = FlameRed.copy(alpha = 0.85f),
            radius = r * 0.62f,
            center = c,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = PureWhite.copy(alpha = 0.7f),
            radius = r * 0.22f,
            center = c
        )
    }
}
