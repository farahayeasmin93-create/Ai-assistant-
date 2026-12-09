package com.example.data.remote

import com.example.BuildConfig
import com.example.model.AgentMode
import com.example.model.AutomationCommandType
import com.example.model.BrainResult
import com.example.model.CapturedNotification
import com.example.model.GptModel
import com.example.model.LanguagePreference
import com.example.model.PendingPhoneAction
import com.example.model.ScreenSnapshot
import com.example.model.WebSearchSnippet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ConversationTurn(
    val role: String,
    val content: String
)

class OpenAiBrainClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.OPENAI_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_OPENAI_API_KEY"
    }

    fun getEndpointHost(): String {
        return BuildConfig.JARVIS_BACKEND_URL
    }

    suspend fun generateResponse(
        userPrompt: String,
        history: List<ConversationTurn>,
        agentMode: AgentMode,
        language: LanguagePreference,
        model: GptModel,
        imageBase64DataUrl: String? = null,
        screenSnapshot: ScreenSnapshot? = null,
        notifications: List<CapturedNotification> = emptyList(),
        webSnippets: List<WebSearchSnippet> = emptyList()
    ): BrainResult = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext BrainResult.ApiKeyMissing(
                "OpenAI GPT API key is not configured yet. Add OPENAI_API_KEY in the AI Studio Secrets panel (or route JARVIS_BACKEND_URL to your secure backend proxy). Local phone automation commands still work immediately."
            )
        }

        val baseUrl = BuildConfig.JARVIS_BACKEND_URL.trimEnd('/')
        val url = "$baseUrl/chat/completions"

        val messagesArray = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put(
                        "content",
                        buildSystemPrompt(
                            agentMode = agentMode,
                            language = language,
                            screenSnapshot = screenSnapshot,
                            notifications = notifications,
                            webSnippets = webSnippets
                        )
                    )
            )

            history.takeLast(12).forEach { turn ->
                if (turn.role == "user" || turn.role == "assistant") {
                    put(
                        JSONObject()
                            .put("role", turn.role)
                            .put("content", turn.content)
                    )
                }
            }

            if (imageBase64DataUrl != null) {
                val contentParts = JSONArray().apply {
                    put(
                        JSONObject()
                            .put("type", "text")
                            .put("text", userPrompt.ifBlank { "Analyze this image in detail." })
                    )
                    put(
                        JSONObject()
                            .put("type", "image_url")
                            .put(
                                "image_url",
                                JSONObject().put("url", imageBase64DataUrl)
                            )
                    )
                }
                put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", contentParts)
                )
            } else {
                put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", userPrompt)
                )
            }
        }

        val payload = JSONObject()
            .put("model", model.apiId)
            .put("messages", messagesArray)
            .put("temperature", if (agentMode == AgentMode.CODE) 0.2 else 0.6)
            .put("tools", buildToolDefinitions())
            .put("tool_choice", "auto")

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${BuildConfig.OPENAI_API_KEY.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiError = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return@withContext BrainResult.Error(
                        apiError?.takeIf { it.isNotBlank() }
                            ?: "OpenAI API returned HTTP ${response.code}. Please verify your API key and quota."
                    )
                }

                val root = JSONObject(rawBody)
                val firstChoice = root.optJSONArray("choices")?.optJSONObject(0)
                    ?: return@withContext BrainResult.Error("No response choice returned by OpenAI.")
                val message = firstChoice.optJSONObject("message")
                    ?: return@withContext BrainResult.Error("Empty response message from OpenAI.")

                val assistantText = message.optString("content", "").trim()
                val toolCalls = message.optJSONArray("tool_calls")
                val parsedActions = parseToolCalls(toolCalls)

                val finalReply = when {
                    assistantText.isNotBlank() -> assistantText
                    parsedActions.isNotEmpty() -> buildToolSummary(parsedActions, language)
                    else -> "Command processed."
                }

                BrainResult.Success(
                    replyText = finalReply,
                    requestedActions = parsedActions,
                    usedWebContext = webSnippets.isNotEmpty()
                )
            }
        }.getOrElse { throwable ->
            BrainResult.Error(
                throwable.localizedMessage ?: "Network error while contacting OpenAI GPT API."
            )
        }
    }

    private fun buildSystemPrompt(
        agentMode: AgentMode,
        language: LanguagePreference,
        screenSnapshot: ScreenSnapshot?,
        notifications: List<CapturedNotification>,
        webSnippets: List<WebSearchSnippet>
    ): String = buildString {
        appendLine("You are SUPER JARVIS VIP, an advanced, calm, hyper-capable futuristic Android AI Assistant.")
        appendLine("Mode directive: ${agentMode.systemHint}")
        when (language) {
            LanguagePreference.AUTO -> appendLine("Language directive: Respond naturally in the user's language — fluent English, Hindi (हिन्दी), or natural Hinglish depending on how the user speaks or writes.")
            LanguagePreference.ENGLISH -> appendLine("Language directive: Respond in crisp, natural English.")
            LanguagePreference.HINDI -> appendLine("Language directive: Respond primarily in natural, clear Hindi (हिन्दी in Devanagari script), keeping code and technical identifiers in English.")
        }
        appendLine("Safety & Android Automation Rules:")
        appendLine("- When the user asks to open an app, scroll the screen, click an element, type text, control media/volume, read notifications, search the web, open settings, draft a message, or start a phone call, invoke the appropriate function tool.")
        appendLine("- Never claim to silently send SMS, place calls without confirmation, or bypass Android permissions.")
        appendLine("- Keep spoken responses concise and structured; use markdown code fences when writing code.")

        if (screenSnapshot != null && (screenSnapshot.packageName.isNotBlank() || screenSnapshot.visibleTexts.isNotEmpty())) {
            appendLine()
            appendLine("[Live Android Screen Context]")
            appendLine(screenSnapshot.toContextSummary())
        }

        if (notifications.isNotEmpty()) {
            appendLine()
            appendLine("[Recent Device Notifications]")
            notifications.take(6).forEach { n ->
                appendLine("- ${n.appName}: ${n.title} — ${n.text}")
            }
        }

        if (webSnippets.isNotEmpty()) {
            appendLine()
            appendLine("[Live Web Search Context]")
            webSnippets.forEachIndexed { index, snippet ->
                appendLine("${index + 1}. ${snippet.title}: ${snippet.summary} (${snippet.url})")
            }
        }
    }

    private fun buildToolDefinitions(): JSONArray {
        fun tool(name: String, description: String, properties: JSONObject, required: List<String>): JSONObject {
            return JSONObject()
                .put("type", "function")
                .put(
                    "function",
                    JSONObject()
                        .put("name", name)
                        .put("description", description)
                        .put(
                            "parameters",
                            JSONObject()
                                .put("type", "object")
                                .put("properties", properties)
                                .put("required", JSONArray(required))
                        )
                )
        }

        fun prop(type: String, description: String): JSONObject =
            JSONObject().put("type", type).put("description", description)

        return JSONArray().apply {
            put(
                tool(
                    name = "open_app",
                    description = "Open an installed Android application by its common name (e.g., YouTube, WhatsApp, Chrome, Camera, Maps, Settings).",
                    properties = JSONObject().put("app_name", prop("string", "The app name to open")),
                    required = listOf("app_name")
                )
            )
            put(
                tool(
                    name = "scroll_screen",
                    description = "Automatically scroll the active screen hands-free using Android Accessibility Service.",
                    properties = JSONObject().put("direction", prop("string", "One of: down, up, left, right")),
                    required = listOf("direction")
                )
            )
            put(
                tool(
                    name = "click_element",
                    description = "Click a visible button or UI element by its label using Accessibility Service.",
                    properties = JSONObject().put("label", prop("string", "Visible text or button label to tap")),
                    required = listOf("label")
                )
            )
            put(
                tool(
                    name = "type_text",
                    description = "Type text into the currently focused or labeled text field using Accessibility Service.",
                    properties = JSONObject()
                        .put("text", prop("string", "Text to type"))
                        .put("field_hint", prop("string", "Optional input field hint or label")),
                    required = listOf("text")
                )
            )
            put(
                tool(
                    name = "read_screen",
                    description = "Capture and summarize the current visible Android screen content.",
                    properties = JSONObject(),
                    required = emptyList()
                )
            )
            put(
                tool(
                    name = "media_control",
                    description = "Control music or video playback on Android.",
                    properties = JSONObject().put("action", prop("string", "One of: play_pause, next, previous, stop")),
                    required = listOf("action")
                )
            )
            put(
                tool(
                    name = "adjust_volume",
                    description = "Increase, decrease, or mute media volume on Android.",
                    properties = JSONObject().put("action", prop("string", "One of: up, down, mute, unmute")),
                    required = listOf("action")
                )
            )
            put(
                tool(
                    name = "read_notifications",
                    description = "Read recent Android notifications captured with user permission.",
                    properties = JSONObject(),
                    required = emptyList()
                )
            )
            put(
                tool(
                    name = "open_settings",
                    description = "Open an Android system settings screen.",
                    properties = JSONObject().put("panel", prop("string", "One of: wifi, bluetooth, display, sound, battery, accessibility, notifications, main")),
                    required = listOf("panel")
                )
            )
            put(
                tool(
                    name = "web_search",
                    description = "Open a live web search in the user's browser.",
                    properties = JSONObject().put("query", prop("string", "Search query")),
                    required = listOf("query")
                )
            )
            put(
                tool(
                    name = "draft_message",
                    description = "Prepare an SMS message draft in the messaging app (requires explicit user confirmation).",
                    properties = JSONObject()
                        .put("recipient", prop("string", "Phone number or recipient identifier"))
                        .put("body", prop("string", "Message text")),
                    required = listOf("recipient", "body")
                )
            )
            put(
                tool(
                    name = "initiate_call",
                    description = "Open the Android phone dialer for a phone number (requires explicit user confirmation).",
                    properties = JSONObject().put("phone_number", prop("string", "Phone number to dial")),
                    required = listOf("phone_number")
                )
            )
            put(
                tool(
                    name = "navigate_system",
                    description = "Perform global Android navigation via Accessibility Service.",
                    properties = JSONObject().put("action", prop("string", "One of: back, home, recents, notifications")),
                    required = listOf("action")
                )
            )
        }
    }

    private fun parseToolCalls(toolCalls: JSONArray?): List<PendingPhoneAction> {
        if (toolCalls == null) return emptyList()
        val actions = mutableListOf<PendingPhoneAction>()
        for (i in 0 until toolCalls.length()) {
            val call = toolCalls.optJSONObject(i) ?: continue
            val fn = call.optJSONObject("function") ?: continue
            val name = fn.optString("name")
            val argsJson = runCatching { JSONObject(fn.optString("arguments", "{}")) }.getOrElse { JSONObject() }
            val params = mutableMapOf<String, String>()
            val keys = argsJson.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                params[key] = argsJson.optString(key)
            }
            val mapped = mapToolToAction(name, params)
            if (mapped != null) actions += mapped
        }
        return actions
    }

    private fun mapToolToAction(name: String, params: Map<String, String>): PendingPhoneAction? {
        val id = UUID.randomUUID().toString()
        return when (name) {
            "open_app" -> {
                val app = params["app_name"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_APP,
                    title = "Launch $app",
                    description = "Open $app on this Android device.",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "scroll_screen" -> {
                val dir = params["direction"].orEmpty().ifBlank { "down" }
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.SCROLL_SCREEN,
                    title = "Auto-Scroll ${dir.uppercase()}",
                    description = "Perform a hands-free $dir swipe gesture via Accessibility Service.",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "click_element" -> {
                val label = params["label"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.CLICK_ELEMENT,
                    title = "Tap \"$label\"",
                    description = "Use Accessibility Service to click the on-screen element labeled \"$label\".",
                    parameters = params,
                    requiresConfirmation = true
                )
            }
            "type_text" -> {
                val text = params["text"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.TYPE_TEXT,
                    title = "Type Text on Screen",
                    description = "Insert \"$text\" into the active input field.",
                    parameters = params,
                    requiresConfirmation = true
                )
            }
            "read_screen" -> PendingPhoneAction(
                id = id,
                type = AutomationCommandType.READ_SCREEN,
                title = "Inspect Active Screen",
                description = "Read visible UI elements from Accessibility Service.",
                parameters = params,
                requiresConfirmation = false
            )
            "media_control" -> {
                val action = params["action"].orEmpty().ifBlank { "play_pause" }
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.MEDIA_CONTROL,
                    title = "Media: ${action.replace('_', ' ').uppercase()}",
                    description = "Send Android media playback command ($action).",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "adjust_volume" -> {
                val action = params["action"].orEmpty().ifBlank { "up" }
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.ADJUST_VOLUME,
                    title = "Volume: ${action.uppercase()}",
                    description = "Adjust Android media volume ($action).",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "read_notifications" -> PendingPhoneAction(
                id = id,
                type = AutomationCommandType.READ_NOTIFICATIONS,
                title = "Read Active Notifications",
                description = "Summarize recent notifications captured via Notification Access.",
                parameters = params,
                requiresConfirmation = false
            )
            "open_settings" -> {
                val panel = params["panel"].orEmpty().ifBlank { "main" }
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_SETTINGS,
                    title = "Open ${panel.replaceFirstChar { it.uppercase() }} Settings",
                    description = "Navigate to Android $panel settings panel.",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "web_search" -> {
                val query = params["query"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.WEB_SEARCH,
                    title = "Web Search: $query",
                    description = "Open browser search results for \"$query\".",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            "draft_message" -> {
                val recipient = params["recipient"].orEmpty()
                val body = params["body"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.DRAFT_MESSAGE,
                    title = "Draft Message to $recipient",
                    description = "Open your SMS app with a draft to $recipient: \"$body\". You can review before sending.",
                    parameters = params,
                    requiresConfirmation = true
                )
            }
            "initiate_call" -> {
                val number = params["phone_number"].orEmpty()
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.INITIATE_CALL,
                    title = "Dial $number",
                    description = "Open the Android phone dialer for $number. Confirm before proceeding.",
                    parameters = params,
                    requiresConfirmation = true
                )
            }
            "navigate_system" -> {
                val action = params["action"].orEmpty().ifBlank { "home" }
                PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.NAVIGATE_SYSTEM,
                    title = "System Navigation: ${action.uppercase()}",
                    description = "Trigger Android global $action action.",
                    parameters = params,
                    requiresConfirmation = false
                )
            }
            else -> null
        }
    }

    private fun buildToolSummary(actions: List<PendingPhoneAction>, language: LanguagePreference): String {
        val titles = actions.joinToString(", ") { it.title }
        return if (language == LanguagePreference.HINDI) {
            "कमांड तैयार है: $titles"
        } else {
            "Action ready: $titles."
        }
    }
}
