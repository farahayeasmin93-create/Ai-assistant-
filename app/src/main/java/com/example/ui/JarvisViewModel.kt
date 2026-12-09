package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.DeviceControlManager
import com.example.automation.JarvisAccessibilityService
import com.example.automation.JarvisNotificationListenerService
import com.example.automation.LocalCommandParser
import com.example.data.ImageEncodingUtil
import com.example.data.JarvisRepository
import com.example.data.local.AutomationLogEntity
import com.example.data.local.AutomationRoutineEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.JarvisPreferences
import com.example.data.local.UserSettings
import com.example.data.remote.OpenAiBrainClient
import com.example.data.remote.WebSearchClient
import com.example.model.AgentMode
import com.example.model.AutomationCommandType
import com.example.model.BrainResult
import com.example.model.CapturedNotification
import com.example.model.GptModel
import com.example.model.InstalledAppInfo
import com.example.model.LanguagePreference
import com.example.model.PendingPhoneAction
import com.example.model.ScreenSnapshot
import com.example.voice.JarvisVoiceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class JarvisUiState(
    val messages: List<ChatMessageEntity> = emptyList(),
    val automationLogs: List<AutomationLogEntity> = emptyList(),
    val routines: List<AutomationRoutineEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isThinking: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val attachedImageUri: Uri? = null,
    val pendingAction: PendingPhoneAction? = null,
    val showAccessibilityDisclosure: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val mediaVolumePercent: Int = 50,
    val screenSnapshot: ScreenSnapshot = ScreenSnapshot(),
    val capturedNotifications: List<CapturedNotification> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isOpenAiConfigured: Boolean = false,
    val backendEndpoint: String = "",
    val snackbarMessage: String? = null
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = JarvisDatabase.getInstance(appContext)
    private val preferences = JarvisPreferences(appContext)
    private val brainClient = OpenAiBrainClient()
    private val webSearchClient = WebSearchClient()
    private val repository = JarvisRepository(
        dao = database.jarvisDao(),
        preferences = preferences,
        brainClient = brainClient,
        webSearchClient = webSearchClient
    )
    private val deviceControl = DeviceControlManager(appContext)

    private val voiceEngine = JarvisVoiceEngine(appContext) { finalTranscript ->
        sendPrompt(finalTranscript)
    }

    private val isThinking = MutableStateFlow(false)
    private val attachedImageUri = MutableStateFlow<Uri?>(null)
    private val pendingAction = MutableStateFlow<PendingPhoneAction?>(null)
    private val showAccessibilityDisclosure = MutableStateFlow(false)
    private val accessibilityEnabled = MutableStateFlow(false)
    private val notificationAccessEnabled = MutableStateFlow(false)
    private val micPermissionGranted = MutableStateFlow(false)
    private val mediaVolumePercent = MutableStateFlow(50)
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val voiceSlice = combine(
        voiceEngine.isListening,
        voiceEngine.isSpeaking,
        voiceEngine.rmsLevel,
        voiceEngine.partialTranscript,
        voiceEngine.voiceStatusError
    ) { listening, speaking, rms, partial, error ->
        VoiceSnapshot(listening, speaking, rms, partial, error)
    }

    private val deviceSlice = combine(
        accessibilityEnabled,
        notificationAccessEnabled,
        micPermissionGranted,
        mediaVolumePercent,
        installedApps
    ) { acc, notif, mic, vol, apps ->
        DeviceStatusSnapshot(acc, notif, mic, vol, apps)
    }

    private val telemetrySlice = combine(
        JarvisAccessibilityService.isConnected,
        JarvisAccessibilityService.latestSnapshot,
        JarvisNotificationListenerService.isConnected,
        JarvisNotificationListenerService.notifications
    ) { accConnected, screenSnap, notifConnected, notifList ->
        LiveTelemetrySnapshot(accConnected, screenSnap, notifConnected, notifList)
    }

    private val transientSlice = combine(
        isThinking,
        attachedImageUri,
        pendingAction,
        showAccessibilityDisclosure,
        snackbarMessage
    ) { thinking, img, pending, disclosure, snack ->
        TransientUiSnapshot(thinking, img, pending, disclosure, snack)
    }

    private val persistedSlice = combine(
        repository.messages,
        repository.automationLogs,
        repository.routines,
        repository.settings
    ) { msgs, logs, routines, settings ->
        PersistedSnapshot(msgs, logs, routines, settings)
    }

    val uiState: StateFlow<JarvisUiState> = combine(
        persistedSlice,
        voiceSlice,
        deviceSlice,
        telemetrySlice,
        transientSlice
    ) { persisted, voice, device, telemetry, transient ->
        JarvisUiState(
            messages = persisted.messages,
            automationLogs = persisted.logs,
            routines = persisted.routines,
            settings = persisted.settings,
            isThinking = transient.isThinking,
            isListening = voice.isListening,
            isSpeaking = voice.isSpeaking,
            rmsLevel = voice.rmsLevel,
            partialTranscript = voice.partialTranscript,
            attachedImageUri = transient.attachedImageUri,
            pendingAction = transient.pendingAction,
            showAccessibilityDisclosure = transient.showAccessibilityDisclosure,
            accessibilityEnabled = telemetry.accConnected || device.accessibilityEnabled,
            notificationAccessEnabled = telemetry.notifConnected || device.notificationAccessEnabled,
            micPermissionGranted = device.micPermissionGranted,
            mediaVolumePercent = device.mediaVolumePercent,
            screenSnapshot = telemetry.screenSnapshot,
            capturedNotifications = telemetry.notifications,
            installedApps = device.installedApps,
            isOpenAiConfigured = repository.isOpenAiConfigured(),
            backendEndpoint = repository.getEndpointHost(),
            snackbarMessage = transient.snackbarMessage ?: voice.voiceError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JarvisUiState(
            isOpenAiConfigured = repository.isOpenAiConfigured(),
            backendEndpoint = repository.getEndpointHost()
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultRoutines()
        }
        refreshDeviceStatus()
        loadInstalledApps()
    }

    fun refreshDeviceStatus() {
        accessibilityEnabled.value = deviceControl.isAccessibilityEnabled()
        notificationAccessEnabled.value = deviceControl.isNotificationAccessEnabled()
        mediaVolumePercent.value = deviceControl.getMediaVolumePercent()
        micPermissionGranted.value = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = runCatching { deviceControl.getInstalledLauncherApps() }.getOrDefault(emptyList())
            installedApps.value = apps
        }
    }

    fun attachImage(uri: Uri?) {
        attachedImageUri.value = uri
    }

    fun toggleVoiceListening() {
        if (voiceEngine.isListening.value) {
            voiceEngine.stopListening()
        } else {
            voiceEngine.startListening(uiState.value.settings.language)
        }
    }

    fun speakText(text: String) {
        voiceEngine.speak(text, uiState.value.settings.language)
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun dismissSnackbar() {
        snackbarMessage.value = null
        voiceEngine.clearError()
    }

    fun setAgentMode(mode: AgentMode) {
        viewModelScope.launch { repository.setAgentMode(mode) }
    }

    fun setLanguage(language: LanguagePreference) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun cycleLanguage() {
        val current = uiState.value.settings.language
        val values = LanguagePreference.entries
        val next = values[(values.indexOf(current) + 1) % values.size]
        setLanguage(next)
    }

    fun setGptModel(model: GptModel) {
        viewModelScope.launch { repository.setGptModel(model) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSpeak(enabled)
            if (!enabled) voiceEngine.stopSpeaking()
        }
    }

    fun setIncludeScreenContext(enabled: Boolean) {
        viewModelScope.launch { repository.setIncludeScreenContext(enabled) }
    }

    fun requestAccessibilitySettings() {
        showAccessibilityDisclosure.value = true
    }

    fun dismissAccessibilityDisclosure() {
        showAccessibilityDisclosure.value = false
    }

    fun confirmAccessibilitySettingsNavigation() {
        showAccessibilityDisclosure.value = false
        val result = deviceControl.openSettingsPanel("accessibility")
        if (!result.success) {
            snackbarMessage.value = result.message
        }
    }

    fun openNotificationListenerSettings() {
        val result = deviceControl.openSettingsPanel("notifications")
        if (!result.success) {
            snackbarMessage.value = result.message
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            voiceEngine.stopSpeaking()
            repository.clearConversation()
            snackbarMessage.value = "Conversation history cleared."
        }
    }

    fun clearAutomationLogs() {
        viewModelScope.launch {
            repository.clearAutomationLogs()
            snackbarMessage.value = "Automation audit log cleared."
        }
    }

    fun createRoutine(name: String, trigger: String, command: String) {
        if (name.isBlank() || command.isBlank()) return
        viewModelScope.launch {
            repository.addRoutine(
                name = name,
                triggerPhrase = trigger.ifBlank { name },
                commandPrompt = command
            )
            snackbarMessage.value = "Routine \"$name\" saved."
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch {
            repository.deleteRoutine(id)
        }
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            val result = deviceControl.launchPackage(app.packageName, app.label)
            repository.logAutomation(
                actionType = AutomationCommandType.OPEN_APP.name,
                title = "Launch ${app.label}",
                detail = result.message,
                status = result.status
            )
            snackbarMessage.value = result.message
        }
    }

    fun executeQuickAction(action: PendingPhoneAction) {
        if (action.requiresConfirmation) {
            pendingAction.value = action
            return
        }
        viewModelScope.launch {
            val result = deviceControl.executeAction(action)
            refreshDeviceStatus()
            repository.logAutomation(
                actionType = action.type.name,
                title = action.title,
                detail = result.message,
                status = result.status
            )
            snackbarMessage.value = result.message
            if (action.type == AutomationCommandType.READ_NOTIFICATIONS && result.success && uiState.value.settings.autoSpeak) {
                voiceEngine.speak(result.message, uiState.value.settings.language)
            }
        }
    }

    fun approvePendingAction() {
        val action = pendingAction.value ?: return
        pendingAction.value = null
        viewModelScope.launch {
            val result = deviceControl.executeAction(action)
            refreshDeviceStatus()
            repository.logAutomation(
                actionType = action.type.name,
                title = action.title,
                detail = result.message,
                status = result.status
            )
            repository.addMessage(
                role = "assistant",
                content = result.message,
                agentMode = uiState.value.settings.agentMode,
                actionSummary = "${action.title} • ${result.status}"
            )
            snackbarMessage.value = result.message
            if (uiState.value.settings.autoSpeak && result.success) {
                voiceEngine.speak(result.message, uiState.value.settings.language)
            }
        }
    }

    fun cancelPendingAction() {
        val action = pendingAction.value ?: return
        pendingAction.value = null
        viewModelScope.launch {
            repository.logAutomation(
                actionType = action.type.name,
                title = action.title,
                detail = "Cancelled by user at confirmation prompt.",
                status = "CANCELLED"
            )
            snackbarMessage.value = "Action cancelled: ${action.title}"
        }
    }

    fun sendPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        val imageUri = attachedImageUri.value
        if (prompt.isEmpty() && imageUri == null) return

        val settings = uiState.value.settings
        val effectiveMode = if (imageUri != null) AgentMode.VISION else settings.agentMode
        val displayPrompt = prompt.ifBlank { "Analyze this attached image." }
        attachedImageUri.value = null

        viewModelScope.launch {
            repository.addMessage(
                role = "user",
                content = displayPrompt,
                agentMode = effectiveMode,
                imageUri = imageUri?.toString()
            )

            // 1. Instant local phone command handling when no image is attached
            if (imageUri == null) {
                val directCommand = LocalCommandParser.parseDirectCommand(displayPrompt)
                if (directCommand != null) {
                    if (directCommand.requiresConfirmation) {
                        pendingAction.value = directCommand
                        val reply = "Confirmation required before executing: ${directCommand.title}. Please approve or cancel in the dialog."
                        repository.addMessage(
                            role = "assistant",
                            content = reply,
                            agentMode = effectiveMode,
                            actionSummary = "Awaiting confirmation"
                        )
                        if (settings.autoSpeak) voiceEngine.speak(reply, settings.language)
                        return@launch
                    } else {
                        val result = deviceControl.executeAction(directCommand)
                        refreshDeviceStatus()
                        repository.logAutomation(
                            actionType = directCommand.type.name,
                            title = directCommand.title,
                            detail = result.message,
                            status = result.status
                        )
                        repository.addMessage(
                            role = "assistant",
                            content = result.message,
                            agentMode = effectiveMode,
                            actionSummary = "${directCommand.title} • ${result.status}"
                        )
                        if (settings.autoSpeak) voiceEngine.speak(result.message, settings.language)
                        return@launch
                    }
                }
            }

            // 2. OpenAI GPT Brain + Live Web Search + Multimodal Vision + Screen Context
            isThinking.value = true
            try {
                val shouldSearchWeb = effectiveMode == AgentMode.SEARCH ||
                    displayPrompt.lowercase().startsWith("search ") ||
                    displayPrompt.lowercase().startsWith("web search ")

                val webSnippets = if (shouldSearchWeb) {
                    val query = displayPrompt
                        .removePrefix("web search ")
                        .removePrefix("Web search ")
                        .removePrefix("search ")
                        .removePrefix("Search ")
                        .trim()
                    repository.searchWeb(query)
                } else {
                    emptyList()
                }

                val encodedImage = if (imageUri != null) {
                    ImageEncodingUtil.encodeUriToDataUrl(appContext, imageUri)
                } else {
                    null
                }

                val currentScreen = if (settings.includeScreenContext && accessibilityEnabled.value) {
                    JarvisAccessibilityService.current()?.captureCurrentScreen()
                        ?: JarvisAccessibilityService.latestSnapshot.value
                } else {
                    null
                }

                val currentNotifications = if (notificationAccessEnabled.value) {
                    JarvisNotificationListenerService.notifications.value
                } else {
                    emptyList()
                }

                val brainResult = repository.askOpenAiBrain(
                    userPrompt = displayPrompt,
                    agentMode = effectiveMode,
                    language = settings.language,
                    model = settings.gptModel,
                    imageBase64DataUrl = encodedImage,
                    screenSnapshot = currentScreen,
                    notifications = currentNotifications,
                    webSnippets = webSnippets
                )

                when (brainResult) {
                    is BrainResult.Success -> {
                        val executedNotes = mutableListOf<String>()
                        for (action in brainResult.requestedActions) {
                            if (action.requiresConfirmation) {
                                pendingAction.value = action
                                executedNotes += "Awaiting approval: ${action.title}"
                            } else {
                                val exec = deviceControl.executeAction(action)
                                refreshDeviceStatus()
                                repository.logAutomation(
                                    actionType = action.type.name,
                                    title = action.title,
                                    detail = exec.message,
                                    status = exec.status
                                )
                                executedNotes += "${action.title} (${exec.status})"
                            }
                        }

                        val actionBadge = when {
                            executedNotes.isNotEmpty() -> executedNotes.joinToString(" • ")
                            brainResult.usedWebContext -> "Grounded with Live Web Search"
                            encodedImage != null -> "Vision Analysis (${settings.gptModel.displayName})"
                            else -> null
                        }

                        repository.addMessage(
                            role = "assistant",
                            content = brainResult.replyText,
                            agentMode = effectiveMode,
                            actionSummary = actionBadge
                        )
                        if (settings.autoSpeak) {
                            voiceEngine.speak(brainResult.replyText, settings.language)
                        }
                    }

                    is BrainResult.ApiKeyMissing -> {
                        val fallbackContent = buildString {
                            appendLine(brainResult.message)
                            if (webSnippets.isNotEmpty()) {
                                appendLine()
                                appendLine("Live Web Search Results:")
                                webSnippets.forEachIndexed { idx, s ->
                                    appendLine("${idx + 1}. **${s.title}** — ${s.summary}")
                                }
                            }
                        }.trim()
                        repository.addMessage(
                            role = "assistant",
                            content = fallbackContent,
                            agentMode = effectiveMode,
                            actionSummary = if (webSnippets.isNotEmpty()) "Live Web Search" else "API Key Required"
                        )
                    }

                    is BrainResult.Error -> {
                        repository.addMessage(
                            role = "assistant",
                            content = "AI Engine Error: ${brainResult.message}",
                            agentMode = effectiveMode,
                            actionSummary = "Connection Issue"
                        )
                        snackbarMessage.value = brainResult.message
                    }
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isThinking.value = false
                }
            }
        }
    }

    override fun onCleared() {
        voiceEngine.release()
        super.onCleared()
    }

    private data class VoiceSnapshot(
        val isListening: Boolean,
        val isSpeaking: Boolean,
        val rmsLevel: Float,
        val partialTranscript: String,
        val voiceError: String?
    )

    private data class DeviceStatusSnapshot(
        val accessibilityEnabled: Boolean,
        val notificationAccessEnabled: Boolean,
        val micPermissionGranted: Boolean,
        val mediaVolumePercent: Int,
        val installedApps: List<InstalledAppInfo>
    )

    private data class LiveTelemetrySnapshot(
        val accConnected: Boolean,
        val screenSnapshot: ScreenSnapshot,
        val notifConnected: Boolean,
        val notifications: List<CapturedNotification>
    )

    private data class TransientUiSnapshot(
        val isThinking: Boolean,
        val attachedImageUri: Uri?,
        val pendingAction: PendingPhoneAction?,
        val showAccessibilityDisclosure: Boolean,
        val snackbarMessage: String?
    )

    private data class PersistedSnapshot(
        val messages: List<ChatMessageEntity>,
        val logs: List<AutomationLogEntity>,
        val routines: List<AutomationRoutineEntity>,
        val settings: UserSettings
    )
}
