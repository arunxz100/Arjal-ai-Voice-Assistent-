package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.OrbState
import com.example.domain.model.PreferredLanguage
import com.example.ui.components.ArjalOrb
import com.example.ui.components.ArjalWordmark
import com.example.ui.components.CrimsonGlassCard
import com.example.ui.components.GlowingMicButton
import com.example.ui.components.HorizontalCrimsonWaveform
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MiniArjalAvatar
import com.example.ui.components.OrbStatusPill
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.FlameRed
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.viewmodel.VoiceUiState

@Composable
fun VoiceAssistantScreen(
    voiceState: VoiceUiState,
    audioLevel: Float,
    preferredLanguage: PreferredLanguage,
    onSelectLanguage: (PreferredLanguage) -> Unit,
    onMicClick: () -> Unit,
    onToggleMute: () -> Unit,
    onEndConversation: () -> Unit,
    onSwitchToTextChat: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            onMicClick()
        } else {
            permissionDeniedNote = "Microphone permission is required for ARJAL Voice Assistant. Enable it in Settings."
        }
    }

    fun handleMicPress() {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            permissionDeniedNote = null
            onMicClick()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BackHandler {
        onEndConversation()
        onNavigateBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        onEndConversation()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_back_button")
                        .clip(CircleShape)
                        .background(Color(0x661C0A0E))
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }

                ArjalWordmark(showTagline = false, fontSizeSp = 18f)

                IconButton(
                    onClick = onSwitchToTextChat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_to_chat_button")
                        .clip(CircleShape)
                        .background(Color(0x661C0A0E))
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Switch to Text Chat",
                        tint = PureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Language selector pill matching Reference 2
            LanguageTogglePill(
                selectedLanguage = preferredLanguage,
                onSelectLanguage = onSelectLanguage
            )

            // Scrollable middle canvas: Orb + Live Transcript Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Wake-word activation indicator
                AnimatedVisibility(visible = !voiceState.wakeWordBanner.isNullOrBlank()) {
                    Text(
                        text = voiceState.wakeWordBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = FlameRed,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Signature 3-state Crimson AI Orb
                ArjalOrb(
                    orbState = voiceState.orbState,
                    audioLevel = audioLevel,
                    orbDiameter = 205.dp,
                    showSideEqualizers = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Status Pill (LISTENING... / THINKING... / SPEAKING... / READY)
                OrbStatusPill(
                    orbState = voiceState.orbState,
                    modifier = Modifier.testTag("voice_orb_status_pill")
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Live User Transcript Bubble
                val displayUser = voiceState.liveUserTranscript.ifBlank { voiceState.lastUserPrompt }
                if (displayUser.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        CrimsonGlassCard(
                            highlighted = voiceState.orbState == OrbState.LISTENING,
                            cornerRadius = 18.dp,
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(CrimsonRed),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = displayUser,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Live ARJAL AI Response Bubble
                val displayAi = voiceState.liveAiResponse.ifBlank { voiceState.lastAiReply }
                if (displayAi.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        CrimsonGlassCard(
                            highlighted = voiceState.orbState == OrbState.SPEAKING,
                            cornerRadius = 18.dp,
                            modifier = Modifier.widthIn(max = 340.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniArjalAvatar(size = 30.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "ARJAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FlameRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = displayAi,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // Transparent error / permission message
                val shownError = permissionDeniedNote ?: voiceState.errorMessage
                if (!shownError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlameRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x44FF173D))
                            .border(1.dp, NeonRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Full-width Horizontal Crimson Waveform
            HorizontalCrimsonWaveform(
                audioLevel = audioLevel,
                isActive = voiceState.orbState == OrbState.LISTENING || voiceState.orbState == OrbState.SPEAKING,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Hint for Barge-in Interruption
            val actionHint = when (voiceState.orbState) {
                OrbState.LISTENING -> "Go ahead, I'm listening..."
                OrbState.THINKING -> "Tap mic to interrupt & ask again"
                OrbState.SPEAKING -> "Tap mic anytime to interrupt"
                OrbState.IDLE -> "Tap the microphone to start talking"
            }
            Text(
                text = actionHint,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Control Deck: Mute | Glowing Mic | End Conversation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Mute / Unmute Audio Output
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("voice_mute_button")
                        .clip(CircleShape)
                        .background(
                            if (voiceState.isMuted) CrimsonRed.copy(alpha = 0.35f)
                            else Color(0x881A090D)
                        )
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (voiceState.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (voiceState.isMuted) "Unmute ARJAL" else "Mute ARJAL",
                        tint = if (voiceState.isMuted) FlameRed else PureWhite
                    )
                }

                // Center Glowing Crimson Mic / Interrupt Button
                GlowingMicButton(
                    isActive = voiceState.orbState == OrbState.LISTENING ||
                        voiceState.orbState == OrbState.SPEAKING,
                    onClick = { handleMicPress() },
                    size = 76.dp,
                    testTagName = "voice_main_mic_button"
                )

                // End Conversation Button
                IconButton(
                    onClick = {
                        onEndConversation()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("voice_end_button")
                        .clip(CircleShape)
                        .background(Color(0x881A090D))
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "End Conversation",
                        tint = PureWhite
                    )
                }
            }
        }
    }
}
