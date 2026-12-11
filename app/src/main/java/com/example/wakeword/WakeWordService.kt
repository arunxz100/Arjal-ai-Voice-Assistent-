package com.example.wakeword

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val TAG = "WakeWordService"

/**
 * Visible Foreground Service (foregroundServiceType="microphone") that runs
 * on-device speech spotting for "Hey ARJAL" without sending background audio to Gemini.
 */
class WakeWordService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var speechRecognizer: SpeechRecognizer? = null
    private var isPausedForAssistant = false
    private var isDestroyed = false
    private var consecutiveErrors = 0

    private val restartRunnable = Runnable {
        if (!isDestroyed && !isPausedForAssistant) {
            startOnDeviceSpotting()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    SettingsRepository(applicationContext).setWakeWordEnabled(false)
                }
                stopSelfSafely()
                return START_NOT_STICKY
            }

            ACTION_PAUSE_FOR_ASSISTANT -> {
                isPausedForAssistant = true
                stopSpottingInternal()
                WakeWordBus.updateState {
                    it.copy(
                        isRunning = true,
                        isPausedForAssistant = true,
                        statusMessage = "Paused while ARJAL Assistant is active"
                    )
                }
                return START_STICKY
            }

            ACTION_RESUME_AFTER_ASSISTANT -> {
                isPausedForAssistant = false
                WakeWordBus.updateState {
                    it.copy(
                        isRunning = true,
                        isPausedForAssistant = false,
                        statusMessage = "Listening on-device for \"Hey ARJAL\""
                    )
                }
                scheduleRestart(600L)
                return START_STICKY
            }
        }

        if (!hasMicrophonePermission()) {
            WakeWordBus.updateState {
                it.copy(
                    isRunning = false,
                    statusMessage = "Microphone permission required"
                )
            }
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start foreground microphone service", e)
            WakeWordBus.updateState {
                it.copy(
                    isRunning = false,
                    statusMessage = "OS blocked background microphone start"
                )
            }
            stopSelf()
            return START_NOT_STICKY
        }

        isPausedForAssistant = false
        WakeWordBus.updateState {
            it.copy(
                isRunning = true,
                isPausedForAssistant = false,
                statusMessage = "Listening on-device for \"Hey ARJAL\""
            )
        }
        startOnDeviceSpotting()
        return START_STICKY
    }

    private fun startOnDeviceSpotting() {
        mainHandler.removeCallbacks(restartRunnable)
        if (isDestroyed || isPausedForAssistant) return

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            WakeWordBus.updateState {
                it.copy(
                    isRunning = true,
                    statusMessage = "On-device SpeechRecognizer unavailable on this device"
                )
            }
            return
        }

        stopSpottingInternal()

        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(applicationContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    consecutiveErrors = 0
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    checkResults(partialResults)
                }

                override fun onResults(results: Bundle?) {
                    val matched = checkResults(results)
                    if (!matched && !isDestroyed && !isPausedForAssistant) {
                        scheduleRestart(450L)
                    }
                }

                override fun onError(error: Int) {
                    if (isDestroyed || isPausedForAssistant) return
                    consecutiveErrors++
                    // Back off gently to preserve battery during long silence
                    val delayMs = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 600L
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1500L
                        else -> (1000L * consecutiveErrors.coerceAtMost(6))
                    }
                    scheduleRestart(delayMs)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting wake-word recognizer", e)
            scheduleRestart(2500L)
        }
    }

    private fun checkResults(bundle: Bundle?): Boolean {
        val candidates = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        for (text in candidates) {
            val match = WakeWordMatcher.match(text)
            if (match.matched) {
                onWakeWordDetected(match)
                return true
            }
        }
        return false
    }

    private fun onWakeWordDetected(match: WakeWordMatcher.MatchResult) {
        Log.i(TAG, "Wake word detected locally: '${match.detectedPhrase}'")
        isPausedForAssistant = true
        stopSpottingInternal()
        playSubtleActivationSound()

        WakeWordBus.updateState {
            it.copy(
                isRunning = true,
                isPausedForAssistant = true,
                statusMessage = "Activated by \"Hey ARJAL\"",
                lastDetectedPhrase = match.detectedPhrase
            )
        }

        WakeWordBus.emitWakeWord(
            WakeWordEvent(
                detectedPhrase = match.detectedPhrase,
                trailingCommand = match.trailingCommand
            )
        )

        // Bring MainActivity to foreground for voice session (subject to Android background launch policy)
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_WAKE_WORD_TRIGGERED, true)
            putExtra(EXTRA_TRAILING_COMMAND, match.trailingCommand)
        }
        try {
            startActivity(launchIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Direct background activity launch blocked by OS; notification ready.", e)
        }
    }

    private fun playSubtleActivationSound() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 140)
            mainHandler.postDelayed({
                try {
                    tone.release()
                } catch (_: Exception) {
                }
            }, 300L)
        } catch (_: Exception) {
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun stopSpottingInternal() {
        mainHandler.removeCallbacks(restartRunnable)
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    private fun stopSelfSafely() {
        stopSpottingInternal()
        WakeWordBus.updateState {
            it.copy(
                isRunning = false,
                isPausedForAssistant = false,
                statusMessage = "Off"
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Hey ARJAL Wake-Word Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Visible indicator while ARJAL listens on-device for 'Hey ARJAL'."
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_WAKE_WORD_TRIGGERED, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, WakeWordService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.wake_word_notification_title))
            .setContentText(getString(R.string.wake_word_notification_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.wake_word_stop_action),
                stopPendingIntent
            )
            .build()
    }

    override fun onDestroy() {
        isDestroyed = true
        stopSpottingInternal()
        WakeWordBus.updateState {
            it.copy(
                isRunning = false,
                isPausedForAssistant = false,
                statusMessage = "Off"
            )
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "arjal_wake_word_channel"
        const val NOTIFICATION_ID = 4109
        const val ACTION_START = "com.example.wakeword.ACTION_START"
        const val ACTION_STOP = "com.example.wakeword.ACTION_STOP"
        const val ACTION_PAUSE_FOR_ASSISTANT = "com.example.wakeword.ACTION_PAUSE"
        const val ACTION_RESUME_AFTER_ASSISTANT = "com.example.wakeword.ACTION_RESUME"
        const val EXTRA_WAKE_WORD_TRIGGERED = "extra_wake_word_triggered"
        const val EXTRA_TRAILING_COMMAND = "extra_trailing_command"

        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun pauseForAssistant(context: Context) {
            if (!WakeWordBus.serviceState.value.isRunning) return
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_PAUSE_FOR_ASSISTANT
            }
            context.startService(intent)
        }

        fun resumeAfterAssistant(context: Context) {
            if (!WakeWordBus.serviceState.value.isRunning) return
            val intent = Intent(context, WakeWordService::class.java).apply {
                action = ACTION_RESUME_AFTER_ASSISTANT
            }
            context.startService(intent)
        }
    }
}
