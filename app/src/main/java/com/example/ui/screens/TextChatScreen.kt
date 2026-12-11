package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.MessageEntity
import com.example.domain.model.PreferredLanguage
import com.example.ui.components.ArjalWordmark
import com.example.ui.components.CrimsonGlassCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MiniArjalAvatar
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.FlameRed
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.viewmodel.ChatUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TextChatScreen(
    chatState: ChatUiState,
    messages: List<MessageEntity>,
    preferredLanguage: PreferredLanguage,
    onSelectLanguage: (PreferredLanguage) -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onStartNewChat: () -> Unit,
    onRegenerateLast: () -> Unit,
    onVoiceInputClick: () -> Unit,
    onReadAloud: (MessageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onVoiceInputClick()
    }

    LaunchedEffect(messages.size, chatState.streamingReply) {
        val total = messages.size + if (chatState.isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Header with New Chat + Language Toggle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.size(44.dp))
                    ArjalWordmark(showTagline = false, fontSizeSp = 19f)
                    IconButton(
                        onClick = onStartNewChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_new_button")
                            .clip(CircleShape)
                            .background(Color(0x661C0A0E))
                            .border(1.dp, CrimsonBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Start new conversation",
                            tint = PureWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LanguageTogglePill(
                    selectedLanguage = preferredLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }

            // Message Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && !chatState.isGenerating) {
                    item {
                        EmptyChatStarter(onSelectPrompt = onQuickPrompt)
                    }
                }

                itemsIndexed(
                    items = messages,
                    key = { _, item -> item.id }
                ) { index, message ->
                    val isLastModelMessage = message.role == "model" && index == messages.lastIndex
                    if (message.role == "user") {
                        UserChatBubble(
                            message = message,
                            formattedTime = timeFormat.format(Date(message.timestamp))
                        )
                    } else {
                        AiChatBubble(
                            message = message,
                            formattedTime = timeFormat.format(Date(message.timestamp)),
                            isReadingAloud = chatState.speakingMessageId == message.id,
                            showRegenerate = isLastModelMessage && !chatState.isGenerating,
                            onCopy = {
                                copyToClipboard(context, message.content)
                            },
                            onReadAloud = { onReadAloud(message) },
                            onRegenerate = onRegenerateLast
                        )
                    }
                }

                // Live Streaming Gemini Response Bubble
                if (chatState.isGenerating) {
                    item {
                        StreamingAiBubble(partialText = chatState.streamingReply)
                    }
                }
            }

            // Real Error Banner
            if (!chatState.errorMessage.isNullOrBlank()) {
                Text(
                    text = chatState.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlameRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x44FF173D))
                        .border(1.dp, NeonRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Bottom Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) onVoiceInputClick()
                        else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_voice_input_button")
                        .clip(CircleShape)
                        .background(
                            if (chatState.isListeningForInput) NeonRed
                            else Color(0xAA1A0A0E)
                        )
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (chatState.isListeningForInput) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "Voice input",
                        tint = PureWhite
                    )
                }

                OutlinedTextField(
                    value = chatState.inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = if (chatState.isListeningForInput) "Listening..."
                            else "Ask ARJAL in Hindi, English, or Hinglish...",
                            color = SecondaryGray,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonRed,
                        unfocusedBorderColor = CrimsonBorder,
                        focusedContainerColor = GlassCardFill,
                        unfocusedContainerColor = GlassCardFill,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = NeonRed
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendMessage() })
                )

                IconButton(
                    onClick = onSendMessage,
                    enabled = chatState.inputText.isNotBlank() && !chatState.isGenerating,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                        .clip(CircleShape)
                        .background(
                            if (chatState.inputText.isNotBlank() && !chatState.isGenerating) {
                                Brush.linearGradient(listOf(CrimsonRed, NeonRed))
                            } else {
                                Brush.linearGradient(listOf(Color(0x4433181D), Color(0x4433181D)))
                            }
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChatStarter(onSelectPrompt: (String) -> Unit) {
    val suggestions = listOf(
        "Bharat ki rajdhani kya hai?",
        "Summarize the benefits of solar energy in 3 points",
        "Write a professional follow-up message in Hindi & English"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniArjalAvatar(size = 56.dp)
        Text(
            text = "Hello! I'm ARJAL.",
            style = MaterialTheme.typography.headlineSmall,
            color = PureWhite
        )
        Text(
            text = "Ask anything in Hindi, English, or Hinglish. All chats stay saved locally on your device.",
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        suggestions.forEach { prompt ->
            CrimsonGlassCard(
                onClick = { onSelectPrompt(prompt) },
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun UserChatBubble(
    message: MessageEntity,
    formattedTime: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        CrimsonGlassCard(
            highlighted = true,
            cornerRadius = 18.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message.isVoiceMessage) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(CrimsonRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice message",
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryGray,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun AiChatBubble(
    message: MessageEntity,
    formattedTime: String,
    isReadingAloud: Boolean,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onReadAloud: () -> Unit,
    onRegenerate: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        CrimsonGlassCard(
            highlighted = false,
            cornerRadius = 18.dp,
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniArjalAvatar(size = 28.dp)
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallBubbleAction(
                            icon = if (isReadingAloud) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            description = if (isReadingAloud) "Stop reading" else "Read response aloud",
                            active = isReadingAloud,
                            onClick = onReadAloud
                        )
                        SmallBubbleAction(
                            icon = Icons.Rounded.ContentCopy,
                            description = "Copy response",
                            active = false,
                            onClick = onCopy
                        )
                        if (showRegenerate) {
                            SmallBubbleAction(
                                icon = Icons.Rounded.Refresh,
                                description = "Regenerate response",
                                active = false,
                                onClick = onRegenerate
                            )
                        }
                    }

                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryGray
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallBubbleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) CrimsonRed.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) NeonRed else SecondaryGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun StreamingAiBubble(partialText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        CrimsonGlassCard(
            highlighted = true,
            cornerRadius = 18.dp,
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniArjalAvatar(size = 28.dp)
                if (partialText.isBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = NeonRed,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "ARJAL is thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                    }
                } else {
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("ARJAL Response", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
