package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.core.AppCheckStatus
import com.example.data.local.MessageEntity
import com.example.domain.model.ApiConnectionStatus
import com.example.domain.model.PreferredLanguage
import com.example.domain.model.QuickToolType
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAiService(private val context: Context) {

    // Lazily instantiated models per configuration so Firebase.ai is never evaluated eagerly.
    private val probeModel by lazy {
        createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "Reply with OK."
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun ensureNetworkAvailable() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val capabilities = cm?.getNetworkCapabilities(activeNetwork)
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!hasInternet) {
            throw IllegalStateException("No internet connection. Please connect to Wi-Fi or mobile data and try again.")
        }
    }

    private suspend fun <T> runWithFallback(
        systemPrompt: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        ensureNetworkAvailable()
        val primary = createModel(
            modelName = PRIMARY_MODEL_NAME,
            level = ThinkingLevel.LOW,
            systemPrompt = systemPrompt
        )
        val fallback = createModel(
            modelName = FALLBACK_MODEL_NAME,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = systemPrompt
        )

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a multi-turn conversational response from Gemini with split-timeout failover.
     */
    suspend fun streamChatReply(
        historyMessages: List<MessageEntity>,
        userMessage: String,
        preferredLanguage: PreferredLanguage,
        isVoiceMode: Boolean,
        onPartialUpdate: (String) -> Unit
    ): String {
        val systemPrompt = ArjalSystemPrompt.buildAssistantInstruction(
            language = preferredLanguage,
            isVoiceMode = isVoiceMode
        )

        // Build clean alternating Gemini history (trim to last 20 turns to keep latency snappy)
        val recent = historyMessages.takeLast(20)
        val geminiHistory = buildList<Content> {
            recent.forEach { msg ->
                val role = if (msg.role == "user") "user" else "model"
                if (msg.content.isNotBlank()) {
                    add(content(role) { text(msg.content) })
                }
            }
        }

        val reply = runWithFallback(systemPrompt = systemPrompt) { model ->
            val chat = model.startChat(history = geminiHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }
        return reply
    }

    /**
     * Streams a Quick Tool result via Gemini with split-timeout failover.
     */
    suspend fun streamToolResponse(
        toolType: QuickToolType,
        userInput: String,
        targetLanguage: String,
        preferredLanguage: PreferredLanguage,
        onPartialUpdate: (String) -> Unit
    ): String {
        val systemPrompt = ArjalSystemPrompt.buildAssistantInstruction(
            language = preferredLanguage,
            isVoiceMode = false
        )
        val prompt = ArjalSystemPrompt.buildToolPrompt(
            toolType = toolType,
            userInput = userInput,
            targetLanguage = targetLanguage,
            preferredLanguage = preferredLanguage
        )

        val result = runWithFallback(systemPrompt = systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }

        if (result.isBlank()) {
            throw IllegalStateException("Gemini returned an empty tool response.")
        }
        return result
    }

    /**
     * Evaluates Firebase AI Logic + App Check readiness without making unnecessary tokens calls
     * on startup, or runs an active live ping when [performLiveProbe] is true.
     */
    suspend fun checkConnection(performLiveProbe: Boolean): ApiConnectionStatus {
        val hasFirebase = FirebaseApp.getApps(context).isNotEmpty()
        if (!hasFirebase) {
            return ApiConnectionStatus.Disconnected("Firebase is not initialized on this build.")
        }
        if (!AppCheckStatus.isInitialized) {
            return ApiConnectionStatus.Disconnected("App Check attestation is not initialized (${AppCheckStatus.providerDescription}).")
        }

        if (!performLiveProbe) {
            return ApiConnectionStatus.Connected(
                modelLabel = "$PRIMARY_MODEL_NAME (failover: $FALLBACK_MODEL_NAME)",
                appCheckLabel = AppCheckStatus.providerDescription
            )
        }

        return try {
            ensureNetworkAvailable()
            val response = withTimeout(15_000L) {
                probeModel.generateContent("Ping")
            }
            if (!response.text.isNullOrBlank()) {
                ApiConnectionStatus.Connected(
                    modelLabel = "$PRIMARY_MODEL_NAME (verified live)",
                    appCheckLabel = AppCheckStatus.providerDescription
                )
            } else {
                ApiConnectionStatus.Disconnected("Received empty verification response from Gemini.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live Gemini API probe failed", e)
            ApiConnectionStatus.Disconnected(
                e.localizedMessage ?: "Unable to verify Gemini AI Logic connection."
            )
        }
    }
}
