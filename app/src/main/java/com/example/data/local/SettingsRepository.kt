package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.PreferredLanguage
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.arjalSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "arjal_user_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val AUTO_START_ENABLED = booleanPreferencesKey("auto_start_enabled")
        val VOICE_RESPONSE_ENABLED = booleanPreferencesKey("voice_response_enabled")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val PRIVACY_CONSENT_ACCEPTED = booleanPreferencesKey("privacy_consent_accepted")
    }

    val settingsFlow: Flow<UserSettings> = context.arjalSettingsDataStore.data.map { prefs ->
        UserSettings(
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            autoStartEnabled = prefs[Keys.AUTO_START_ENABLED] ?: false,
            voiceResponseEnabled = prefs[Keys.VOICE_RESPONSE_ENABLED] ?: true,
            continuousConversationEnabled = prefs[Keys.CONTINUOUS_CONVERSATION] ?: true,
            preferredLanguage = PreferredLanguage.fromCode(prefs[Keys.PREFERRED_LANGUAGE]),
            privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT_ACCEPTED] ?: false
        )
    }

    suspend fun getSettingsSnapshot(): UserSettings = settingsFlow.first()

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.arjalSettingsDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setAutoStartEnabled(enabled: Boolean) {
        context.arjalSettingsDataStore.edit { it[Keys.AUTO_START_ENABLED] = enabled }
    }

    suspend fun setVoiceResponseEnabled(enabled: Boolean) {
        context.arjalSettingsDataStore.edit { it[Keys.VOICE_RESPONSE_ENABLED] = enabled }
    }

    suspend fun setContinuousConversationEnabled(enabled: Boolean) {
        context.arjalSettingsDataStore.edit { it[Keys.CONTINUOUS_CONVERSATION] = enabled }
    }

    suspend fun setPreferredLanguage(language: PreferredLanguage) {
        context.arjalSettingsDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.code }
    }

    suspend fun setPrivacyConsentAccepted(accepted: Boolean) {
        context.arjalSettingsDataStore.edit { it[Keys.PRIVACY_CONSENT_ACCEPTED] = accepted }
    }
}
