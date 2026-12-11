package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.ApiConnectionStatus
import com.example.domain.model.PreferredLanguage
import com.example.domain.model.UserSettings
import com.example.ui.components.ArjalWordmark
import com.example.ui.components.CrimsonGlassCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElevatedDarkSurface
import com.example.ui.theme.FlameRed
import com.example.ui.theme.NeonRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.WarningAmber
import com.example.wakeword.WakeWordServiceState

@Composable
fun SettingsScreen(
    settings: UserSettings,
    apiStatus: ApiConnectionStatus,
    wakeWordState: WakeWordServiceState,
    onAcceptPrivacyAndEnableWakeWord: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onToggleVoiceResponse: (Boolean) -> Unit,
    onToggleContinuousConversation: (Boolean) -> Unit,
    onSelectLanguage: (PreferredLanguage) -> Unit,
    onTestGeminiConnection: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        hasMicPermission = micGranted
        if (micGranted) {
            onAcceptPrivacyAndEnableWakeWord()
        }
    }

    fun requestPermissionsAndEnableWakeWord() {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = ElevatedDarkSurface,
            titleContentColor = PureWhite,
            textContentColor = SecondaryGray,
            title = { Text(stringResource(R.string.privacy_wake_word_title)) },
            text = { Text(stringResource(R.string.privacy_wake_word_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPrivacyDialog = false
                        requestPermissionsAndEnableWakeWord()
                    }
                ) {
                    Text("Accept & Enable", color = NeonRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Not Now", color = PureWhite)
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ElevatedDarkSurface,
            titleContentColor = PureWhite,
            textContentColor = SecondaryGray,
            title = { Text("Clear Local Chat History?") },
            text = { Text("All locally saved voice and text conversations will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    }
                ) {
                    Text("Delete All", color = NeonRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = PureWhite)
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
                Text(
                    text = "Voice activation, language, Gemini security & privacy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryGray
                )
            }

            // 1. Hey ARJAL Wake Word Section
            item {
                CrimsonGlassCard(
                    highlighted = wakeWordState.isRunning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NeonRed
                            )
                            Text(
                                text = "HEY ARJAL — WAKE WORD",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                        }

                        SettingsSwitchRow(
                            title = "Hey ARJAL Wake Word",
                            subtitle = "Listen on-device for \"Hey ARJAL\" via a visible foreground microphone service.",
                            checked = settings.wakeWordEnabled,
                            testTag = "settings_wake_word_switch",
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (!settings.privacyConsentAccepted || !hasMicPermission) {
                                        showPrivacyDialog = true
                                    } else {
                                        onToggleWakeWord(true)
                                    }
                                } else {
                                    onToggleWakeWord(false)
                                }
                            }
                        )

                        // Background Listening Status Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x881A080C))
                                .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (wakeWordState.isRunning) ConnectedGreen else SecondaryGray)
                                )
                                Column {
                                    Text(
                                        text = "Background Listening Status",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = wakeWordState.statusMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SecondaryGray
                                    )
                                }
                            }
                            if (wakeWordState.isRunning) {
                                TextButton(onClick = { onToggleWakeWord(false) }) {
                                    Text("Stop", color = NeonRed)
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = "Auto Start After Reboot",
                            subtitle = "Re-arm wake-word listening after restart (on Android 14+, OS policy posts a tap-to-resume notification).",
                            checked = settings.autoStartEnabled,
                            testTag = "settings_auto_start_switch",
                            onCheckedChange = onToggleAutoStart
                        )

                        Text(
                            text = "OS Restriction Note: If you force-stop ARJAL or enable strict OEM battery optimization, Android terminates background services until you reopen the app. Test wake-word accuracy on a physical Android device with a microphone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                    }
                }
            }

            // 2. Voice & Language Settings
            item {
                CrimsonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = FlameRed
                            )
                            Text(
                                text = "VOICE & LANGUAGE",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                        }

                        Text(
                            text = "Preferred Response Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        LanguageTogglePill(
                            selectedLanguage = settings.preferredLanguage,
                            onSelectLanguage = onSelectLanguage
                        )

                        SettingsSwitchRow(
                            title = "Voice Response (Spoken Replies)",
                            subtitle = "ARJAL speaks replies naturally in Hindi, English, or Hinglish.",
                            checked = settings.voiceResponseEnabled,
                            testTag = "settings_voice_response_switch",
                            onCheckedChange = onToggleVoiceResponse
                        )

                        SettingsSwitchRow(
                            title = "Continuous Conversation",
                            subtitle = "Automatically return to Listening mode after speaking for follow-up questions.",
                            checked = settings.continuousConversationEnabled,
                            testTag = "settings_continuous_switch",
                            onCheckedChange = onToggleContinuousConversation
                        )
                    }
                }
            }

            // 3. Gemini API Configuration & App Check Security
            item {
                CrimsonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonRed
                            )
                            Text(
                                text = "GEMINI API CONFIGURATION",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                        }

                        when (apiStatus) {
                            is ApiConnectionStatus.Checking -> {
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
                                        text = "Verifying Firebase AI Logic & App Check...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SecondaryGray
                                    )
                                }
                            }
                            is ApiConnectionStatus.Connected -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(ConnectedGreen)
                                    )
                                    Text(
                                        text = stringResource(R.string.gemini_connected),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite
                                    )
                                }
                                Text(
                                    text = "Engine: Firebase AI Logic (${apiStatus.modelLabel})\nSecurity: ${apiStatus.appCheckLabel} — zero hardcoded private API keys inside the APK.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryGray
                                )
                            }
                            is ApiConnectionStatus.Disconnected -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(NeonRed)
                                    )
                                    Text(
                                        text = stringResource(R.string.gemini_not_connected),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FlameRed
                                    )
                                }
                                Text(
                                    text = apiStatus.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryGray
                                )
                            }
                        }

                        Button(
                            onClick = onTestGeminiConnection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_test_api_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.connect_api),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 4. Permissions & Privacy
            item {
                CrimsonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = FlameRed
                            )
                            Text(
                                text = "PERMISSIONS & PRIVACY",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = if (hasMicPermission) ConnectedGreen else WarningAmber
                                )
                                Column {
                                    Text(
                                        text = "Microphone Permission",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = if (hasMicPermission) "Granted" else "Not granted — required for voice",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (hasMicPermission) ConnectedGreen else WarningAmber
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    if (!hasMicPermission) {
                                        permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    } else {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    }
                                }
                            ) {
                                Text(if (hasMicPermission) "Manage" else "Grant", color = FlameRed)
                            }
                        }

                        Text(
                            text = "Privacy Commitment: All chat history is stored locally on-device using Room SQLite. Background wake-word listening only runs when you explicitly toggle it ON, displays a persistent notification with a Stop button, and never secretly uploads audio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x44C8102E))
                                .border(1.dp, CrimsonBorder, RoundedCornerShape(12.dp))
                                .clickable { showClearDialog = true }
                                .testTag("settings_clear_history_button")
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear chat history",
                                tint = FlameRed
                            )
                            Text(
                                text = "Clear All Local Chat History",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            // 5. About ARJAL
            item {
                CrimsonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = FlameRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ABOUT ARJAL",
                                style = MaterialTheme.typography.labelLarge,
                                color = FlameRed
                            )
                        }
                        ArjalWordmark(showTagline = true, fontSizeSp = 20f)
                        Text(
                            text = "Version 1.0 • Powered by Google Gemini via Firebase AI Logic",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryGray
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = NeonRed,
                uncheckedThumbColor = SecondaryGray,
                uncheckedTrackColor = Color(0xFF281519),
                uncheckedBorderColor = CrimsonBorder
            )
        )
    }
}
