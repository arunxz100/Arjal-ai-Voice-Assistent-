package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuickToolType
import com.example.ui.components.CrimsonGlassCard
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.FlameRed
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.viewmodel.QuickToolUiState

@Composable
fun QuickToolsScreen(
    toolState: QuickToolUiState,
    onSelectTool: (QuickToolType?) -> Unit,
    onInputChange: (String) -> Unit,
    onTargetLanguageChange: (String) -> Unit,
    onRunTool: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTool = toolState.selectedTool
    if (activeTool != null) {
        BackHandler { onSelectTool(null) }
        QuickToolWorkspace(
            tool = activeTool,
            state = toolState,
            onBack = { onSelectTool(null) },
            onInputChange = onInputChange,
            onTargetLanguageChange = onTargetLanguageChange,
            onRun = onRunTool,
            modifier = modifier
        )
    } else {
        QuickToolsGrid(
            onSelectTool = onSelectTool,
            modifier = modifier
        )
    }
}

@Composable
private fun QuickToolsGrid(
    onSelectTool: (QuickToolType) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "QUICK TOOLS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "7 real AI & native tools powered by Google Gemini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            items(QuickToolType.entries, key = { it.id }) { tool ->
                CrimsonGlassCard(
                    onClick = { onSelectTool(tool) },
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_card_${tool.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            NeonRed.copy(alpha = 0.28f),
                                            CrimsonRed.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .border(1.dp, CrimsonBorder, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = toolIcon(tool),
                                contentDescription = tool.title,
                                tint = FlameRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryGray
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${tool.title}",
                            tint = FlameRed
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickToolWorkspace(
    tool: QuickToolType,
    state: QuickToolUiState,
    onBack: () -> Unit,
    onInputChange: (String) -> Unit,
    onTargetLanguageChange: (String) -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val translationTargets = listOf("Hindi", "English", "Hinglish", "Marathi", "Tamil", "Spanish", "French")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tool_workspace_back")
                        .clip(CircleShape)
                        .background(Color(0x661C0A0E))
                        .border(1.dp, CrimsonBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Quick Tools",
                        tint = PureWhite
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Text(
                        text = tool.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray
                    )
                }
            }

            // Target language chips for Translation tool
            if (tool == QuickToolType.TRANSLATION) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Translate Into",
                        style = MaterialTheme.typography.labelMedium,
                        color = SecondaryGray
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        translationTargets.forEach { target ->
                            val selected = state.targetLanguage == target
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) CrimsonRed else GlassCardFill
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) NeonRed else CrimsonBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { onTargetLanguageChange(target) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = target,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) PureWhite else SecondaryGray
                                )
                            }
                        }
                    }
                }
            }

            // Input card
            OutlinedTextField(
                value = state.inputText,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = tool.inputHint,
                        color = SecondaryGray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_input_field"),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonRed,
                    unfocusedBorderColor = CrimsonBorder,
                    focusedContainerColor = GlassCardFill,
                    unfocusedContainerColor = GlassCardFill,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    cursorColor = NeonRed
                )
            )

            // Instant Native Calculator preview (zero latency!)
            if (tool == QuickToolType.AI_CALCULATOR && !state.nativeCalcResult.isNullOrBlank()) {
                CrimsonGlassCard(
                    highlighted = true,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Instant Native Result",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryGray
                        )
                        Text(
                            text = "= ${state.nativeCalcResult}",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonRed
                        )
                    }
                }
            }

            // Try Sample + Run CTA Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassCardFill)
                        .border(1.dp, CrimsonBorder, RoundedCornerShape(14.dp))
                        .clickable { onInputChange(tool.samplePrompt) }
                        .testTag("tool_sample_button")
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Try Sample",
                        style = MaterialTheme.typography.labelMedium,
                        color = FlameRed
                    )
                }

                Button(
                    onClick = onRun,
                    enabled = state.inputText.isNotBlank() && !state.isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("tool_run_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        contentColor = PureWhite,
                        disabledContainerColor = Color(0x4436151B),
                        disabledContentColor = SecondaryGray
                    )
                ) {
                    if (state.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Processing...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (tool == QuickToolType.AI_CALCULATOR) "Calculate / Solve" else "Run with ARJAL",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Error output
            if (!state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlameRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x44FF173D))
                        .border(1.dp, NeonRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }

            // Result Output Card
            if (state.outputText.isNotBlank()) {
                CrimsonGlassCard(
                    highlighted = true,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tool_output_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ARJAL OUTPUT",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(tool.title, state.outputText))
                                    Toast.makeText(context, "Result copied", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy tool output",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = state.outputText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}

private fun toolIcon(tool: QuickToolType): ImageVector = when (tool) {
    QuickToolType.AI_CALCULATOR -> Icons.Rounded.Calculate
    QuickToolType.GENERAL_KNOWLEDGE -> Icons.Rounded.Public
    QuickToolType.TRANSLATION -> Icons.Rounded.Translate
    QuickToolType.TEXT_SUMMARIZER -> Icons.Rounded.Summarize
    QuickToolType.WRITING_ASSISTANT -> Icons.Rounded.EditNote
    QuickToolType.AI_QA -> Icons.Rounded.QuestionAnswer
    QuickToolType.LANGUAGE_HELPER -> Icons.Rounded.School
}
