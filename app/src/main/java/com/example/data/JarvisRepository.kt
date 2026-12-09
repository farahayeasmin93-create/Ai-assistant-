package com.example.data

import com.example.data.local.AutomationLogEntity
import com.example.data.local.AutomationRoutineEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.JarvisDao
import com.example.data.local.JarvisPreferences
import com.example.data.local.UserSettings
import com.example.data.remote.ConversationTurn
import com.example.data.remote.OpenAiBrainClient
import com.example.data.remote.WebSearchClient
import com.example.model.AgentMode
import com.example.model.BrainResult
import com.example.model.CapturedNotification
import com.example.model.GptModel
import com.example.model.LanguagePreference
import com.example.model.ScreenSnapshot
import com.example.model.WebSearchSnippet
import kotlinx.coroutines.flow.Flow

class JarvisRepository(
    private val dao: JarvisDao,
    private val preferences: JarvisPreferences,
    private val brainClient: OpenAiBrainClient,
    private val webSearchClient: WebSearchClient
) {

    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val automationLogs: Flow<List<AutomationLogEntity>> = dao.observeAutomationLogs()
    val routines: Flow<List<AutomationRoutineEntity>> = dao.observeRoutines()
    val settings: Flow<UserSettings> = preferences.settingsFlow

    fun isOpenAiConfigured(): Boolean = brainClient.isApiKeyConfigured()
    fun getEndpointHost(): String = brainClient.getEndpointHost()

    suspend fun ensureDefaultRoutines() {
        if (dao.routineCount() > 0) return
        val defaults = listOf(
            AutomationRoutineEntity(
                name = "Morning Briefing",
                triggerPhrase = "Give me a briefing",
                commandPrompt = "Read my notifications and summarize what needs attention right now.",
                iconName = "wb_sunny",
                isBuiltIn = true
            ),
            AutomationRoutineEntity(
                name = "Hands-Free Scroll",
                triggerPhrase = "Scroll down",
                commandPrompt = "Scroll down",
                iconName = "swipe_down",
                isBuiltIn = true
            ),
            AutomationRoutineEntity(
                name = "Screen Inspector",
                triggerPhrase = "Analyze screen",
                commandPrompt = "What is on my screen right now? Explain the key actions I can take.",
                iconName = "visibility",
                isBuiltIn = true
            ),
            AutomationRoutineEntity(
                name = "Media Pause & Quiet",
                triggerPhrase = "Pause media",
                commandPrompt = "Pause music",
                iconName = "music_off",
                isBuiltIn = true
            ),
            AutomationRoutineEntity(
                name = "Kotlin Code Review",
                triggerPhrase = "Help me code",
                commandPrompt = "Write a clean Jetpack Compose card component with Material 3 elevation and click animation.",
                iconName = "code",
                isBuiltIn = true
            )
        )
        defaults.forEach { dao.insertRoutine(it) }
    }

    suspend fun addMessage(
        role: String,
        content: String,
        agentMode: AgentMode,
        imageUri: String? = null,
        actionSummary: String? = null
    ) {
        dao.insertMessage(
            ChatMessageEntity(
                role = role,
                content = content,
                imageUri = imageUri,
                agentMode = agentMode.name,
                actionSummary = actionSummary
            )
        )
    }

    suspend fun clearConversation() {
        dao.clearMessages()
    }

    suspend fun logAutomation(
        actionType: String,
        title: String,
        detail: String,
        status: String
    ) {
        dao.insertAutomationLog(
            AutomationLogEntity(
                actionType = actionType,
                title = title,
                detail = detail,
                status = status
            )
        )
    }

    suspend fun clearAutomationLogs() {
        dao.clearAutomationLogs()
    }

    suspend fun addRoutine(name: String, triggerPhrase: String, commandPrompt: String) {
        dao.insertRoutine(
            AutomationRoutineEntity(
                name = name.trim(),
                triggerPhrase = triggerPhrase.trim(),
                commandPrompt = commandPrompt.trim(),
                iconName = "bolt",
                isBuiltIn = false
            )
        )
    }

    suspend fun deleteRoutine(id: Long) {
        dao.deleteRoutineById(id)
    }

    suspend fun searchWeb(query: String): List<WebSearchSnippet> = webSearchClient.search(query)

    suspend fun askOpenAiBrain(
        userPrompt: String,
        agentMode: AgentMode,
        language: LanguagePreference,
        model: GptModel,
        imageBase64DataUrl: String?,
        screenSnapshot: ScreenSnapshot?,
        notifications: List<CapturedNotification>,
        webSnippets: List<WebSearchSnippet>
    ): BrainResult {
        val recentHistory = dao.getRecentMessages(14)
            .reversed()
            .filter { it.role == "user" || it.role == "assistant" }
            .map { ConversationTurn(role = it.role, content = it.content) }

        return brainClient.generateResponse(
            userPrompt = userPrompt,
            history = recentHistory,
            agentMode = agentMode,
            language = language,
            model = model,
            imageBase64DataUrl = imageBase64DataUrl,
            screenSnapshot = screenSnapshot,
            notifications = notifications,
            webSnippets = webSnippets
        )
    }

    suspend fun setLanguage(language: LanguagePreference) = preferences.setLanguage(language)
    suspend fun setGptModel(model: GptModel) = preferences.setGptModel(model)
    suspend fun setAgentMode(mode: AgentMode) = preferences.setAgentMode(mode)
    suspend fun setAutoSpeak(enabled: Boolean) = preferences.setAutoSpeak(enabled)
    suspend fun setIncludeScreenContext(enabled: Boolean) = preferences.setIncludeScreenContext(enabled)
}
