package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.domain.model.ApiConnectionStatus
import com.example.domain.model.OrbState
import com.example.ui.components.ArjalOrb
import com.example.ui.components.ArjalWordmark
import com.example.ui.components.CrimsonGlassCard
import com.example.ui.components.GlowingMicButton
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.FlameRed
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.WarningAmber
import com.example.wakeword.WakeWordServiceState

@Composable
fun HomeScreen(
    orbState: OrbState,
    audioLevel: Float,
    apiStatus: ApiConnectionStatus,
    wakeWordState: WakeWordServiceState,
    recentConversations: List<ConversationEntity>,
    onTapToSpeak: () -> Unit,
    onOpenVoiceAssistant: () -> Unit,
    onOpenTextChat: () -> Unit,
    onOpenQuickTools: () -> Unit,
    onOpenChatHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live Connection / Wake Word indicator pill
                    StatusBadgeChip(
                        apiStatus = apiStatus,
                        wakeWordRunning = wakeWordState.isRunning,
                        onClick = onOpenSettings
                    )

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_button")
                            .clip(CircleShape)
                            .background(Color(0x661C0A0E))
                            .border(1.dp, CrimsonBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open Settings",
                            tint = PureWhite
                        )
                    }
                }
            }

            // Hero Header
            item {
                Spacer(modifier = Modifier.height(10.dp))
                ArjalWordmark(showTagline = true, fontSizeSp = 24f)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray,
                    textAlign = TextAlign.Center
                )
            }

            // Centerpiece Animated Crimson AI Orb
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clickable(onClick = onTapToSpeak)
                        .testTag("home_ai_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    ArjalOrb(
                        orbState = orbState,
                        audioLevel = audioLevel,
                        orbDiameter = 188.dp,
                        showSideEqualizers = true
                    )
                }
            }

            // Personal Greeting
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_greeting_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_greeting_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SecondaryGray,
                    textAlign = TextAlign.Center
                )
            }

            // Primary Glowing Circular Microphone Button
            item {
                Spacer(modifier = Modifier.height(16.dp))
                GlowingMicButton(
                    isActive = orbState == OrbState.LISTENING,
                    onClick = onTapToSpeak,
                    size = 78.dp,
                    label = stringResource(R.string.tap_to_speak),
                    testTagName = "home_tap_to_speak_button"
                )
            }

            // Active Hey ARJAL Wake Word Banner (only when running)
            if (wakeWordState.isRunning) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    CrimsonGlassCard(
                        highlighted = true,
                        onClick = onOpenSettings,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Wake word active",
                                tint = NeonRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Say \"Hey ARJAL\" anytime",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = wakeWordState.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Four Premium Feature Cards (2x2 Grid)
            item {
                Spacer(modifier = Modifier.height(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureCard(
                            title = stringResource(R.string.feature_voice_assistant),
                            subtitle = "Live hands-free AI",
                            icon = Icons.Rounded.Mic,
                            testTag = "card_voice_assistant",
                            onClick = onOpenVoiceAssistant,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureCard(
                            title = stringResource(R.string.feature_text_chat),
                            subtitle = "Hindi, English, Hinglish",
                            icon = Icons.AutoMirrored.Rounded.Chat,
                            testTag = "card_text_chat",
                            onClick = onOpenTextChat,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureCard(
                            title = stringResource(R.string.feature_quick_tools),
                            subtitle = "7 live AI utilities",
                            icon = Icons.Rounded.AutoAwesome,
                            testTag = "card_quick_tools",
                            onClick = onOpenQuickTools,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureCard(
                            title = stringResource(R.string.feature_chat_history),
                            subtitle = "Local saved sessions",
                            icon = Icons.Rounded.History,
                            testTag = "card_chat_history",
                            onClick = onOpenChatHistory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recent Conversations (only shown when real Room history exists)
            if (recentConversations.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Conversations",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelMedium,
                            color = FlameRed,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenChatHistory)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentConversations.take(2).forEach { conv ->
                            CrimsonGlassCard(
                                onClick = { onOpenConversation(conv.id) },
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(CrimsonRed.copy(alpha = 0.2f))
                                            .border(1.dp, CrimsonBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (conv.isVoiceConversation) Icons.Rounded.Mic else Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = null,
                                            tint = FlameRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SecondaryGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open conversation",
                                        tint = FlameRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatusBadgeChip(
    apiStatus: ApiConnectionStatus,
    wakeWordRunning: Boolean,
    onClick: () -> Unit
) {
    val (dotColor, label) = when {
        wakeWordRunning -> NeonRed to "Hey ARJAL Active"
        apiStatus is ApiConnectionStatus.Connected -> ConnectedGreen to "Connected & Ready"
        apiStatus is ApiConnectionStatus.Checking -> WarningAmber to "Connecting..."
        else -> FlameRed to "Gemini API Not Connected"
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xBB16080B))
            .border(1.dp, CrimsonBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("home_status_chip")
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = PureWhite,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CrimsonGlassCard(
        onClick = onClick,
        cornerRadius = 18.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                NeonRed.copy(alpha = 0.28f),
                                CrimsonRed.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = FlameRed,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
