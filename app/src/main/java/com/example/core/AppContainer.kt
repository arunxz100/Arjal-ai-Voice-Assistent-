package com.example.core

import android.content.Context
import com.example.ai.GeminiAiService
import com.example.audio.VoiceAudioManager
import com.example.data.local.AppDatabase
import com.example.data.local.ChatRepository
import com.example.data.local.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val chatRepository: ChatRepository by lazy { ChatRepository(database.chatDao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val geminiAiService: GeminiAiService by lazy { GeminiAiService(appContext) }
    val voiceAudioManager: VoiceAudioManager by lazy { VoiceAudioManager(appContext) }
}
