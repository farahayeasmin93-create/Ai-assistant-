package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AgentMode
import com.example.model.GptModel
import com.example.model.LanguagePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore by preferencesDataStore(name = "jarvis_preferences")

data class UserSettings(
    val language: LanguagePreference = LanguagePreference.AUTO,
    val gptModel: GptModel = GptModel.GPT_4O_MINI,
    val agentMode: AgentMode = AgentMode.CORE,
    val autoSpeak: Boolean = true,
    val includeScreenContext: Boolean = true
)

class JarvisPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_pref")
        val GPT_MODEL = stringPreferencesKey("gpt_model")
        val AGENT_MODE = stringPreferencesKey("agent_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val INCLUDE_SCREEN_CONTEXT = booleanPreferencesKey("include_screen_context")
    }

    val settingsFlow: Flow<UserSettings> = context.jarvisDataStore.data.map { prefs ->
        UserSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { LanguagePreference.valueOf(it) }.getOrNull() }
                ?: LanguagePreference.AUTO,
            gptModel = prefs[Keys.GPT_MODEL]?.let { runCatching { GptModel.valueOf(it) }.getOrNull() }
                ?: GptModel.GPT_4O_MINI,
            agentMode = prefs[Keys.AGENT_MODE]?.let { runCatching { AgentMode.valueOf(it) }.getOrNull() }
                ?: AgentMode.CORE,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            includeScreenContext = prefs[Keys.INCLUDE_SCREEN_CONTEXT] ?: true
        )
    }

    suspend fun setLanguage(language: LanguagePreference) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setGptModel(model: GptModel) {
        context.jarvisDataStore.edit { it[Keys.GPT_MODEL] = model.name }
    }

    suspend fun setAgentMode(mode: AgentMode) {
        context.jarvisDataStore.edit { it[Keys.AGENT_MODE] = mode.name }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setIncludeScreenContext(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.INCLUDE_SCREEN_CONTEXT] = enabled }
    }
}
