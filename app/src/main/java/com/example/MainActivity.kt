package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.ui.components.ArjalBackground
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuickToolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TextChatScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.ArjalTheme
import com.example.ui.theme.CrimsonBorder
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepCrimsonBg
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.viewmodel.ArjalViewModel
import com.example.wakeword.WakeWordService
import androidx.compose.ui.graphics.Color as ComposeColor

object ArjalRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_VOICE = "voice_assistant"
    const val ROUTE_CHAT = "text_chat"
    const val ROUTE_TOOLS = "quick_tools"
    const val ROUTE_HISTORY = "chat_history"
    const val ROUTE_SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    NavDestination(
        route = ArjalRoutes.ROUTE_HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavDestination(
        route = ArjalRoutes.ROUTE_CHAT,
        label = "Chat",
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
        testTag = "nav_chat"
    ),
    NavDestination(
        route = ArjalRoutes.ROUTE_TOOLS,
        label = "Tools",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tools"
    ),
    NavDestination(
        route = ArjalRoutes.ROUTE_HISTORY,
        label = "History",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    NavDestination(
        route = ArjalRoutes.ROUTE_SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: ArjalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed dark edge-to-edge system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        handleWakeWordIntent(intent)

        setContent {
            ArjalTheme {
                ArjalAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWakeWordIntent(intent)
    }

    private fun handleWakeWordIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(WakeWordService.EXTRA_WAKE_WORD_TRIGGERED, false) == true) {
            val trailingCommand = intent.getStringExtra(WakeWordService.EXTRA_TRAILING_COMMAND).orEmpty()
            intent.removeExtra(WakeWordService.EXTRA_WAKE_WORD_TRIGGERED)
            viewModel.onWakeWordTriggered(trailingCommand)
        }
    }
}

@Composable
private fun ArjalAppRoot(viewModel: ArjalViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ArjalRoutes.ROUTE_HOME

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val quickToolState by viewModel.quickToolState.collectAsStateWithLifecycle()
    val apiStatus by viewModel.apiConnectionStatus.collectAsStateWithLifecycle()
    val wakeWordState by viewModel.wakeWordServiceState.collectAsStateWithLifecycle()
    val wakeSignal by viewModel.navigateToVoiceSignal.collectAsStateWithLifecycle()

    LaunchedEffect(wakeSignal) {
        if (wakeSignal > 0 && currentRoute != ArjalRoutes.ROUTE_VOICE) {
            navController.navigate(ArjalRoutes.ROUTE_VOICE) {
                launchSingleTop = true
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isFullScreenVoice = currentRoute == ArjalRoutes.ROUTE_VOICE

    ArjalBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Adaptive NavigationRail for tablets & foldables
                if (useNavigationRail && !isFullScreenVoice) {
                    NavigationRail(
                        containerColor = DeepCrimsonBg,
                        contentColor = PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .border(width = 1.dp, color = CrimsonBorder)
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = NeonRed,
                                    indicatorColor = CrimsonRed.copy(alpha = 0.35f),
                                    unselectedIconColor = SecondaryGray,
                                    unselectedTextColor = SecondaryGray
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = ComposeColor.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!useNavigationRail && !isFullScreenVoice) {
                            NavigationBar(
                                containerColor = ComposeColor(0xF20D0507),
                                contentColor = PureWhite,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.border(
                                    width = 0.8.dp,
                                    color = CrimsonBorder
                                )
                            ) {
                                TopLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        modifier = Modifier.testTag(dest.testTag),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PureWhite,
                                            selectedTextColor = NeonRed,
                                            indicatorColor = CrimsonRed.copy(alpha = 0.36f),
                                            unselectedIconColor = SecondaryGray,
                                            unselectedTextColor = SecondaryGray
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val contentModifier = if (isFullScreenVoice) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(innerPadding)
                    }

                    Box(modifier = contentModifier) {
                        NavHost(
                            navController = navController,
                            startDestination = ArjalRoutes.ROUTE_HOME
                        ) {
                            composable(ArjalRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    orbState = voiceState.orbState,
                                    audioLevel = audioLevel,
                                    apiStatus = apiStatus,
                                    wakeWordState = wakeWordState,
                                    recentConversations = conversations,
                                    onTapToSpeak = {
                                        navController.navigate(ArjalRoutes.ROUTE_VOICE) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenVoiceAssistant = {
                                        navController.navigate(ArjalRoutes.ROUTE_VOICE) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenTextChat = { navigateTopLevel(ArjalRoutes.ROUTE_CHAT) },
                                    onOpenQuickTools = { navigateTopLevel(ArjalRoutes.ROUTE_TOOLS) },
                                    onOpenChatHistory = { navigateTopLevel(ArjalRoutes.ROUTE_HISTORY) },
                                    onOpenSettings = { navigateTopLevel(ArjalRoutes.ROUTE_SETTINGS) },
                                    onOpenConversation = { id ->
                                        viewModel.openConversation(id)
                                        navigateTopLevel(ArjalRoutes.ROUTE_CHAT)
                                    }
                                )
                            }

                            composable(ArjalRoutes.ROUTE_VOICE) {
                                VoiceAssistantScreen(
                                    voiceState = voiceState,
                                    audioLevel = audioLevel,
                                    preferredLanguage = settings.preferredLanguage,
                                    onSelectLanguage = viewModel::setPreferredLanguage,
                                    onMicClick = viewModel::onVoiceMicPressed,
                                    onToggleMute = viewModel::toggleVoiceMute,
                                    onEndConversation = viewModel::endVoiceConversation,
                                    onSwitchToTextChat = {
                                        viewModel.endVoiceConversation()
                                        navigateTopLevel(ArjalRoutes.ROUTE_CHAT)
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(ArjalRoutes.ROUTE_CHAT) {
                                TextChatScreen(
                                    chatState = chatState,
                                    messages = activeMessages,
                                    preferredLanguage = settings.preferredLanguage,
                                    onSelectLanguage = viewModel::setPreferredLanguage,
                                    onInputChange = viewModel::updateChatInput,
                                    onSendMessage = { viewModel.sendChatMessage() },
                                    onQuickPrompt = { prompt -> viewModel.sendChatMessage(prompt) },
                                    onStartNewChat = viewModel::startNewConversation,
                                    onRegenerateLast = viewModel::regenerateLastResponse,
                                    onVoiceInputClick = viewModel::startChatVoiceInput,
                                    onReadAloud = viewModel::toggleReadMessageAloud
                                )
                            }

                            composable(ArjalRoutes.ROUTE_TOOLS) {
                                QuickToolsScreen(
                                    toolState = quickToolState,
                                    onSelectTool = viewModel::selectQuickTool,
                                    onInputChange = viewModel::updateQuickToolInput,
                                    onTargetLanguageChange = viewModel::updateQuickToolTargetLanguage,
                                    onRunTool = viewModel::runQuickTool
                                )
                            }

                            composable(ArjalRoutes.ROUTE_HISTORY) {
                                ChatHistoryScreen(
                                    conversations = conversations,
                                    searchQuery = historySearch,
                                    onSearchQueryChange = viewModel::updateHistorySearch,
                                    onOpenConversation = { id ->
                                        viewModel.openConversation(id)
                                        navigateTopLevel(ArjalRoutes.ROUTE_CHAT)
                                    },
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onClearAllHistory = viewModel::clearAllHistory
                                )
                            }

                            composable(ArjalRoutes.ROUTE_SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    apiStatus = apiStatus,
                                    wakeWordState = wakeWordState,
                                    onAcceptPrivacyAndEnableWakeWord = viewModel::acceptPrivacyConsentAndEnableWakeWord,
                                    onToggleWakeWord = viewModel::setWakeWordEnabled,
                                    onToggleAutoStart = viewModel::setAutoStartEnabled,
                                    onToggleVoiceResponse = viewModel::setVoiceResponseEnabled,
                                    onToggleContinuousConversation = viewModel::setContinuousConversationEnabled,
                                    onSelectLanguage = viewModel::setPreferredLanguage,
                                    onTestGeminiConnection = {
                                        viewModel.refreshApiConnectionStatus(performLiveProbe = true)
                                    },
                                    onClearAllHistory = viewModel::clearAllHistory
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
