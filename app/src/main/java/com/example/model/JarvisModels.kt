package com.example.model

enum class AgentMode(
    val label: String,
    val badge: String,
    val systemHint: String
) {
    CORE(
        label = "Core Agent",
        badge = "AGENT",
        systemHint = "Act as an intelligent, proactive JARVIS AI assistant capable of reasoning, voice conversation, and Android phone automation."
    ),
    CODE(
        label = "Code & Web",
        badge = "DEV",
        systemHint = "Act as a senior Kotlin, Android, and full-stack web architect. Provide clean, production-ready code with fenced markdown code blocks."
    ),
    VISION(
        label = "Vision & Screen",
        badge = "VISION",
        systemHint = "Analyze attached images and live Android screen hierarchies with precision, describing UI elements, text, code, or next steps clearly."
    ),
    SEARCH(
        label = "Web Research",
        badge = "WEB",
        systemHint = "Synthesize live web search context accurately, cite findings clearly, and answer concisely in the user's language."
    )
}

enum class LanguagePreference(
    val label: String,
    val shortLabel: String,
    val speechLocaleTag: String
) {
    AUTO("Auto (EN / हिन्दी)", "AUTO", "en-IN"),
    ENGLISH("English", "EN", "en-US"),
    HINDI("हिन्दी (Hindi)", "HI", "hi-IN")
}

enum class GptModel(
    val apiId: String,
    val displayName: String,
    val subtitle: String
) {
    GPT_4O_MINI("gpt-4o-mini", "GPT-4o Mini", "Fast reasoning, voice & vision"),
    GPT_4O("gpt-4o", "GPT-4o", "Flagship intelligence & coding")
}

enum class AutomationCommandType {
    OPEN_APP,
    SCROLL_SCREEN,
    CLICK_ELEMENT,
    TYPE_TEXT,
    READ_SCREEN,
    MEDIA_CONTROL,
    ADJUST_VOLUME,
    READ_NOTIFICATIONS,
    OPEN_SETTINGS,
    WEB_SEARCH,
    DRAFT_MESSAGE,
    INITIATE_CALL,
    NAVIGATE_SYSTEM
}

data class PendingPhoneAction(
    val id: String,
    val type: AutomationCommandType,
    val title: String,
    val description: String,
    val parameters: Map<String, String>,
    val requiresConfirmation: Boolean
)

data class ScreenSnapshot(
    val packageName: String = "",
    val capturedAt: Long = 0L,
    val visibleTexts: List<String> = emptyList(),
    val clickableLabels: List<String> = emptyList(),
    val editableFields: List<String> = emptyList()
) {
    fun toContextSummary(maxItems: Int = 20): String {
        if (packageName.isBlank() && visibleTexts.isEmpty()) {
            return "No active screen snapshot captured yet."
        }
        return buildString {
            appendLine("Active App Package: $packageName")
            if (visibleTexts.isNotEmpty()) {
                appendLine("Visible Text: ${visibleTexts.take(maxItems).joinToString(" | ")}")
            }
            if (clickableLabels.isNotEmpty()) {
                appendLine("Clickable Buttons: ${clickableLabels.take(12).joinToString(", ")}")
            }
            if (editableFields.isNotEmpty()) {
                appendLine("Input Fields: ${editableFields.take(6).joinToString(", ")}")
            }
        }.trim()
    }
}

data class CapturedNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestamp: Long
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

data class WebSearchSnippet(
    val title: String,
    val summary: String,
    val url: String
)

sealed interface BrainResult {
    data class Success(
        val replyText: String,
        val requestedActions: List<PendingPhoneAction> = emptyList(),
        val usedWebContext: Boolean = false
    ) : BrainResult

    data class ApiKeyMissing(val message: String) : BrainResult
    data class Error(val message: String) : BrainResult
}
