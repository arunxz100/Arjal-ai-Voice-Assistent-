package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ArjalSystemPrompt
import com.example.core.AppContainer
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.model.ApiConnectionStatus
import com.example.domain.model.MathEvaluator
import com.example.domain.model.OrbState
import com.example.domain.model.PreferredLanguage
import com.example.domain.model.QuickToolType
import com.example.domain.model.UserSettings
import com.example.wakeword.WakeWordBus
import com.example.wakeword.WakeWordService
import com.example.wakeword.WakeWordServiceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ArjalViewModel"

data class VoiceUiState(
    val orbState: OrbState = OrbState.IDLE,
    val isMuted: Boolean = false,
    val liveUserTranscript: String = "",
    val liveAiResponse: String = "",
    val lastUserPrompt: String = "",
    val lastAiReply: String = ArjalSystemPrompt.DEFAULT_GREETING,
    val errorMessage: String? = null,
    val isSessionActive: Boolean = false,
    val wakeWordBanner: String? = null
)

data class ChatUiState(
    val activeConversationId: Long? = null,
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val streamingReply: String = "",
    val isListeningForInput: Boolean = false,
    val speakingMessageId: Long? = null,
    val errorMessage: String? = null
)

data class QuickToolUiState(
    val selectedTool: QuickToolType? = null,
    val inputText: String = "",
    val targetLanguage: String = "Hindi",
    val nativeCalcResult: String? = null,
    val isRunning: Boolean = false,
    val outputText: String = "",
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArjalViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val container = AppContainer(appContext)
    private val chatRepository = container.chatRepository
    private val settingsRepository = container.settingsRepository
    private val geminiService = container.geminiAiService
    private val voiceAudio = container.voiceAudioManager

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val audioLevel: StateFlow<Float> = voiceAudio.audioLevel
    val wakeWordServiceState: StateFlow<WakeWordServiceState> = WakeWordBus.serviceState

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = _historySearchQuery
        .flatMapLatest { query -> chatRepository.searchConversations(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    val activeMessages: StateFlow<List<MessageEntity>> = _chatState
        .flatMapLatest { state ->
            val id = state.activeConversationId
            if (id == null) flowOf(emptyList()) else chatRepository.observeMessages(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _quickToolState = MutableStateFlow(QuickToolUiState())
    val quickToolState: StateFlow<QuickToolUiState> = _quickToolState.asStateFlow()

    private val _apiConnectionStatus = MutableStateFlow<ApiConnectionStatus>(ApiConnectionStatus.Checking)
    val apiConnectionStatus: StateFlow<ApiConnectionStatus> = _apiConnectionStatus.asStateFlow()

    private val _navigateToVoiceSignal = MutableStateFlow(0)
    val navigateToVoiceSignal: StateFlow<Int> = _navigateToVoiceSignal.asStateFlow()

    private var voiceConversationId: Long? = null
    private var voiceAiJob: Job? = null
    private var chatAiJob: Job? = null
    private var toolAiJob: Job? = null

    init {
        refreshApiConnectionStatus(performLiveProbe = false)

        // Observe live partial speech transcripts for the Voice Assistant & Chat input
        viewModelScope.launch {
            voiceAudio.partialTranscript.collect { partial ->
                if (_voiceState.value.orbState == OrbState.LISTENING && partial.isNotBlank()) {
                    _voiceState.update { it.copy(liveUserTranscript = partial) }
                } else if (_chatState.value.isListeningForInput && partial.isNotBlank()) {
                    _chatState.update { it.copy(inputText = partial) }
                }
            }
        }

        // Observe on-device "Hey ARJAL" wake-word trigger events from WakeWordService
        viewModelScope.launch {
            WakeWordBus.events.collect { event ->
                onWakeWordTriggered(event.trailingCommand)
            }
        }
    }

    // -------------------------------------------------------------------------
    // WAKE WORD ACTIVATION FLOW
    // -------------------------------------------------------------------------

    fun onWakeWordTriggered(trailingCommand: String = "") {
        _navigateToVoiceSignal.update { it + 1 }
        _voiceState.update {
            it.copy(
                isSessionActive = true,
                errorMessage = null,
                wakeWordBanner = "Activated by \"Hey ARJAL\""
            )
        }

        if (trailingCommand.isNotBlank()) {
            // User already spoke their question right after "Hey ARJAL"
            processVoiceUserQuery(trailingCommand)
        } else {
            val lang = settings.value.preferredLanguage
            val greeting = if (lang == PreferredLanguage.HINDI) {
                ArjalSystemPrompt.WAKE_GREETING_HI
            } else {
                ArjalSystemPrompt.WAKE_GREETING_EN
            }
            _voiceState.update {
                it.copy(
                    orbState = OrbState.SPEAKING,
                    lastAiReply = greeting,
                    liveAiResponse = greeting
                )
            }
            if (settings.value.voiceResponseEnabled && !_voiceState.value.isMuted) {
                voiceAudio.speak(greeting, lang) {
                    if (_voiceState.value.isSessionActive) {
                        startVoiceListening(playChime = false)
                    }
                }
            } else {
                startVoiceListening(playChime = false)
            }
        }
    }

    // -------------------------------------------------------------------------
    // VOICE ASSISTANT SESSION (LISTENING -> THINKING -> SPEAKING -> CONTINUOUS)
    // -------------------------------------------------------------------------

    fun startVoiceListening(playChime: Boolean = true) {
        // Barge-in / Interrupt: immediately halt any ongoing AI reply or TTS playback!
        voiceAiJob?.cancel()
        voiceAudio.stopSpeaking()
        WakeWordService.pauseForAssistant(appContext)

        if (playChime) {
            voiceAudio.playActivationChime()
        }

        _voiceState.update {
            it.copy(
                isSessionActive = true,
                orbState = OrbState.LISTENING,
                liveUserTranscript = "",
                liveAiResponse = "",
                errorMessage = null
            )
        }

        val currentLang = settings.value.preferredLanguage
        voiceAudio.startListening(
            preferredLanguage = currentLang,
            onResult = { spokenText ->
                processVoiceUserQuery(spokenText)
            },
            onError = { errorMsg ->
                _voiceState.update {
                    it.copy(
                        orbState = OrbState.IDLE,
                        errorMessage = errorMsg
                    )
                }
            }
        )
    }

    fun onVoiceMicPressed() {
        when (_voiceState.value.orbState) {
            OrbState.IDLE -> startVoiceListening(playChime = true)
            OrbState.LISTENING -> {
                voiceAudio.stopListening()
                _voiceState.update { it.copy(orbState = OrbState.IDLE) }
            }
            OrbState.THINKING, OrbState.SPEAKING -> {
                // User interrupts ARJAL mid-thought or mid-speech -> immediate barge-in!
                startVoiceListening(playChime = false)
            }
        }
    }

    fun toggleVoiceMute() {
        val nowMuted = !_voiceState.value.isMuted
        _voiceState.update { it.copy(isMuted = nowMuted) }
        if (nowMuted) {
            voiceAudio.stopSpeaking()
            if (_voiceState.value.orbState == OrbState.SPEAKING) {
                _voiceState.update { it.copy(orbState = OrbState.IDLE) }
            }
        }
    }

    fun endVoiceConversation() {
        voiceAiJob?.cancel()
        voiceAudio.stopListening()
        voiceAudio.stopSpeaking()
        voiceConversationId = null
        _voiceState.update {
            VoiceUiState(
                orbState = OrbState.IDLE,
                isMuted = it.isMuted,
                isSessionActive = false
            )
        }
        if (settings.value.wakeWordEnabled) {
            WakeWordService.resumeAfterAssistant(appContext)
        }
    }

    private fun processVoiceUserQuery(userQuery: String) {
        val trimmed = userQuery.trim()
        if (trimmed.isEmpty()) {
            _voiceState.update { it.copy(orbState = OrbState.IDLE) }
            return
        }

        voiceAiJob?.cancel()
        voiceAiJob = viewModelScope.launch {
            _voiceState.update {
                it.copy(
                    orbState = OrbState.THINKING,
                    lastUserPrompt = trimmed,
                    liveUserTranscript = trimmed,
                    liveAiResponse = "",
                    errorMessage = null
                )
            }

            try {
                val convId = voiceConversationId ?: chatRepository.createConversation(
                    firstUserMessage = trimmed,
                    isVoiceConversation = true
                ).also {
                    voiceConversationId = it
                    _chatState.update { chat -> chat.copy(activeConversationId = it) }
                }

                val existingHistory = chatRepository.getMessagesOnce(convId)
                chatRepository.addMessage(
                    conversationId = convId,
                    role = "user",
                    content = trimmed,
                    isVoiceMessage = true
                )

                val currentSettings = settings.value
                val reply = geminiService.streamChatReply(
                    historyMessages = existingHistory,
                    userMessage = trimmed,
                    preferredLanguage = currentSettings.preferredLanguage,
                    isVoiceMode = true,
                    onPartialUpdate = { partial ->
                        _voiceState.update { it.copy(liveAiResponse = partial) }
                    }
                )

                chatRepository.addMessage(
                    conversationId = convId,
                    role = "model",
                    content = reply,
                    isVoiceMessage = true
                )

                _voiceState.update {
                    it.copy(
                        lastAiReply = reply,
                        liveAiResponse = reply
                    )
                }

                val shouldSpeak = currentSettings.voiceResponseEnabled && !_voiceState.value.isMuted
                if (shouldSpeak) {
                    _voiceState.update { it.copy(orbState = OrbState.SPEAKING) }
                    voiceAudio.speak(
                        text = reply,
                        preferredLanguage = currentSettings.preferredLanguage,
                        onComplete = {
                            if (_voiceState.value.isSessionActive && settings.value.continuousConversationEnabled) {
                                // Continuous conversation loop for seamless follow-up questions
                                viewModelScope.launch {
                                    delay(350L)
                                    if (_voiceState.value.isSessionActive &&
                                        _voiceState.value.orbState == OrbState.SPEAKING
                                    ) {
                                        startVoiceListening(playChime = false)
                                    }
                                }
                            } else {
                                _voiceState.update { it.copy(orbState = OrbState.IDLE) }
                            }
                        }
                    )
                } else {
                    _voiceState.update { it.copy(orbState = OrbState.IDLE) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice Gemini request timed out", e)
                _voiceState.update {
                    it.copy(
                        orbState = OrbState.IDLE,
                        errorMessage = "Gemini response timed out. Please try speaking again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice Gemini generation failed", e)
                _voiceState.update {
                    it.copy(
                        orbState = OrbState.IDLE,
                        errorMessage = e.localizedMessage ?: "Unable to get response from Gemini."
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // TEXT CHAT
    // -------------------------------------------------------------------------

    fun updateChatInput(text: String) {
        _chatState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun startNewConversation() {
        chatAiJob?.cancel()
        voiceAudio.stopSpeaking()
        voiceConversationId = null
        _chatState.update {
            ChatUiState(activeConversationId = null)
        }
    }

    fun openConversation(conversationId: Long) {
        chatAiJob?.cancel()
        voiceConversationId = conversationId
        _chatState.update {
            it.copy(
                activeConversationId = conversationId,
                errorMessage = null,
                streamingReply = ""
            )
        }
    }

    fun sendChatMessage(overrideText: String? = null) {
        val text = (overrideText ?: _chatState.value.inputText).trim()
        if (text.isEmpty() || _chatState.value.isGenerating) return

        voiceAudio.stopSpeaking()
        _chatState.update {
            it.copy(
                inputText = "",
                isGenerating = true,
                streamingReply = "",
                errorMessage = null
            )
        }

        chatAiJob?.cancel()
        chatAiJob = viewModelScope.launch {
            try {
                val convId = _chatState.value.activeConversationId
                    ?: chatRepository.createConversation(
                        firstUserMessage = text,
                        isVoiceConversation = false
                    ).also { newId ->
                        _chatState.update { it.copy(activeConversationId = newId) }
                    }

                val existingHistory = chatRepository.getMessagesOnce(convId)
                chatRepository.addMessage(
                    conversationId = convId,
                    role = "user",
                    content = text,
                    isVoiceMessage = false
                )

                val reply = geminiService.streamChatReply(
                    historyMessages = existingHistory,
                    userMessage = text,
                    preferredLanguage = settings.value.preferredLanguage,
                    isVoiceMode = false,
                    onPartialUpdate = { partial ->
                        _chatState.update { it.copy(streamingReply = partial) }
                    }
                )

                chatRepository.addMessage(
                    conversationId = convId,
                    role = "model",
                    content = reply,
                    isVoiceMessage = false
                )

                _chatState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = ""
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat Gemini request timed out", e)
                _chatState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = "",
                        errorMessage = "Request timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat Gemini request failed", e)
                _chatState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = "",
                        errorMessage = e.localizedMessage ?: "Failed to connect to Gemini AI."
                    )
                }
            }
        }
    }

    fun regenerateLastResponse() {
        val convId = _chatState.value.activeConversationId ?: return
        if (_chatState.value.isGenerating) return

        viewModelScope.launch {
            val messages = chatRepository.getMessagesOnce(convId)
            val lastUser = messages.lastOrNull { it.role == "user" } ?: return@launch
            val lastMsg = messages.lastOrNull()
            if (lastMsg != null && lastMsg.role == "model") {
                chatRepository.deleteMessage(lastMsg.id)
            }
            val historyBeforeLastUser = messages.filter { it.id < lastUser.id }

            _chatState.update {
                it.copy(isGenerating = true, streamingReply = "", errorMessage = null)
            }
            try {
                val reply = geminiService.streamChatReply(
                    historyMessages = historyBeforeLastUser,
                    userMessage = lastUser.content,
                    preferredLanguage = settings.value.preferredLanguage,
                    isVoiceMode = false,
                    onPartialUpdate = { partial ->
                        _chatState.update { it.copy(streamingReply = partial) }
                    }
                )
                chatRepository.addMessage(
                    conversationId = convId,
                    role = "model",
                    content = reply,
                    isVoiceMessage = false
                )
                _chatState.update { it.copy(isGenerating = false, streamingReply = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate failed", e)
                _chatState.update {
                    it.copy(
                        isGenerating = false,
                        streamingReply = "",
                        errorMessage = e.localizedMessage ?: "Regeneration failed."
                    )
                }
            }
        }
    }

    fun startChatVoiceInput() {
        if (_chatState.value.isListeningForInput) {
            voiceAudio.stopListening()
            _chatState.update { it.copy(isListeningForInput = false) }
            return
        }
        WakeWordService.pauseForAssistant(appContext)
        _chatState.update { it.copy(isListeningForInput = true, errorMessage = null) }
        voiceAudio.startListening(
            preferredLanguage = settings.value.preferredLanguage,
            onResult = { spoken ->
                _chatState.update { it.copy(isListeningForInput = false, inputText = spoken) }
                if (settings.value.wakeWordEnabled) {
                    WakeWordService.resumeAfterAssistant(appContext)
                }
            },
            onError = { err ->
                _chatState.update { it.copy(isListeningForInput = false, errorMessage = err) }
                if (settings.value.wakeWordEnabled) {
                    WakeWordService.resumeAfterAssistant(appContext)
                }
            }
        )
    }

    fun toggleReadMessageAloud(message: MessageEntity) {
        if (_chatState.value.speakingMessageId == message.id) {
            voiceAudio.stopSpeaking()
            _chatState.update { it.copy(speakingMessageId = null) }
        } else {
            _chatState.update { it.copy(speakingMessageId = message.id) }
            voiceAudio.speak(
                text = message.content,
                preferredLanguage = settings.value.preferredLanguage,
                onComplete = {
                    _chatState.update { it.copy(speakingMessageId = null) }
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // QUICK TOOLS (ALL 7 WORKING TOOLS)
    // -------------------------------------------------------------------------

    fun selectQuickTool(tool: QuickToolType?) {
        toolAiJob?.cancel()
        _quickToolState.value = QuickToolUiState(selectedTool = tool)
    }

    fun updateQuickToolInput(text: String) {
        val tool = _quickToolState.value.selectedTool
        val nativeCalc = if (tool == QuickToolType.AI_CALCULATOR) {
            MathEvaluator.evaluateOrNull(text)?.formatted
        } else {
            null
        }
        _quickToolState.update {
            it.copy(
                inputText = text,
                nativeCalcResult = nativeCalc,
                errorMessage = null
            )
        }
    }

    fun updateQuickToolTargetLanguage(target: String) {
        _quickToolState.update { it.copy(targetLanguage = target) }
    }

    fun runQuickTool() {
        val state = _quickToolState.value
        val tool = state.selectedTool ?: return
        val input = state.inputText.trim()
        if (input.isEmpty() || state.isRunning) return

        // For pure mathematical expressions in AI Calculator, compute natively in <1ms!
        if (tool == QuickToolType.AI_CALCULATOR) {
            val instant = MathEvaluator.evaluateOrNull(input)
            if (instant != null) {
                _quickToolState.update {
                    it.copy(
                        nativeCalcResult = instant.formatted,
                        outputText = "Native Instant Result:\n$input = ${instant.formatted}",
                        isRunning = false,
                        errorMessage = null
                    )
                }
                return
            }
        }

        toolAiJob?.cancel()
        toolAiJob = viewModelScope.launch {
            _quickToolState.update {
                it.copy(isRunning = true, outputText = "", errorMessage = null)
            }
            try {
                val result = geminiService.streamToolResponse(
                    toolType = tool,
                    userInput = input,
                    targetLanguage = state.targetLanguage,
                    preferredLanguage = settings.value.preferredLanguage,
                    onPartialUpdate = { partial ->
                        _quickToolState.update { it.copy(outputText = partial) }
                    }
                )
                _quickToolState.update {
                    it.copy(isRunning = false, outputText = result)
                }
            } catch (e: TimeoutCancellationException) {
                _quickToolState.update {
                    it.copy(isRunning = false, errorMessage = "Tool request timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quick tool failed", e)
                _quickToolState.update {
                    it.copy(
                        isRunning = false,
                        errorMessage = e.localizedMessage ?: "Tool execution failed."
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // CHAT HISTORY
    // -------------------------------------------------------------------------

    fun updateHistorySearch(query: String) {
        _historySearchQuery.value = query
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            chatRepository.deleteConversation(conversationId)
            if (_chatState.value.activeConversationId == conversationId) {
                _chatState.update { it.copy(activeConversationId = null) }
            }
            if (voiceConversationId == conversationId) {
                voiceConversationId = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            chatRepository.clearAllHistory()
            voiceConversationId = null
            _chatState.update { it.copy(activeConversationId = null) }
        }
    }

    // -------------------------------------------------------------------------
    // SETTINGS, WAKE WORD SERVICE & API STATUS
    // -------------------------------------------------------------------------

    fun setPreferredLanguage(language: PreferredLanguage) {
        viewModelScope.launch {
            settingsRepository.setPreferredLanguage(language)
        }
    }

    fun setVoiceResponseEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVoiceResponseEnabled(enabled)
            if (!enabled) voiceAudio.stopSpeaking()
        }
    }

    fun setContinuousConversationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setContinuousConversationEnabled(enabled)
        }
    }

    fun setAutoStartEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoStartEnabled(enabled)
        }
    }

    fun acceptPrivacyConsentAndEnableWakeWord() {
        viewModelScope.launch {
            settingsRepository.setPrivacyConsentAccepted(true)
            settingsRepository.setWakeWordEnabled(true)
            WakeWordService.start(appContext)
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWakeWordEnabled(enabled)
            if (enabled) {
                WakeWordService.start(appContext)
            } else {
                WakeWordService.stop(appContext)
            }
        }
    }

    fun refreshApiConnectionStatus(performLiveProbe: Boolean) {
        viewModelScope.launch {
            _apiConnectionStatus.value = ApiConnectionStatus.Checking
            _apiConnectionStatus.value = geminiService.checkConnection(performLiveProbe)
        }
    }

    override fun onCleared() {
        voiceAudio.release()
        super.onCleared()
    }
}
