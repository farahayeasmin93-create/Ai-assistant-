package com.example.automation

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import com.example.model.AutomationCommandType
import com.example.model.InstalledAppInfo
import com.example.model.PendingPhoneAction
import java.net.URLEncoder

data class ActionExecutionResult(
    val success: Boolean,
    val status: String, // "EXECUTED", "NEEDS_PERMISSION", "FAILED"
    val message: String
)

class DeviceControlManager(private val context: Context) {

    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun isAccessibilityEnabled(): Boolean {
        if (JarvisAccessibilityService.isConnected.value) return true
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        return enabledServices.contains(context.packageName)
    }

    fun isNotificationAccessEnabled(): Boolean {
        return JarvisNotificationListenerService.isConnected.value ||
            JarvisNotificationListenerService.isPermissionGranted(context)
    }

    fun getMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun getInstalledLauncherApps(): List<InstalledAppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val pm = context.packageManager
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .map { resolveInfo ->
                InstalledAppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName
                )
            }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun executeAction(action: PendingPhoneAction): ActionExecutionResult {
        return when (action.type) {
            AutomationCommandType.OPEN_APP ->
                openAppByName(action.parameters["app_name"].orEmpty())

            AutomationCommandType.SCROLL_SCREEN ->
                scrollScreen(action.parameters["direction"].orEmpty().ifBlank { "down" })

            AutomationCommandType.CLICK_ELEMENT ->
                clickOnScreen(action.parameters["label"].orEmpty())

            AutomationCommandType.TYPE_TEXT ->
                typeOnScreen(
                    text = action.parameters["text"].orEmpty(),
                    fieldHint = action.parameters["field_hint"]
                )

            AutomationCommandType.READ_SCREEN ->
                readActiveScreen()

            AutomationCommandType.MEDIA_CONTROL ->
                controlMedia(action.parameters["action"].orEmpty().ifBlank { "play_pause" })

            AutomationCommandType.ADJUST_VOLUME ->
                adjustVolume(action.parameters["action"].orEmpty().ifBlank { "up" })

            AutomationCommandType.READ_NOTIFICATIONS ->
                readNotificationsSummary()

            AutomationCommandType.OPEN_SETTINGS ->
                openSettingsPanel(action.parameters["panel"].orEmpty().ifBlank { "main" })

            AutomationCommandType.WEB_SEARCH ->
                openBrowserSearch(action.parameters["query"].orEmpty())

            AutomationCommandType.DRAFT_MESSAGE ->
                openSmsDraft(
                    recipient = action.parameters["recipient"].orEmpty(),
                    body = action.parameters["body"].orEmpty()
                )

            AutomationCommandType.INITIATE_CALL ->
                openDialer(action.parameters["phone_number"].orEmpty())

            AutomationCommandType.NAVIGATE_SYSTEM ->
                navigateSystem(action.parameters["action"].orEmpty().ifBlank { "home" })
        }
    }

    fun openAppByName(appName: String): ActionExecutionResult {
        val query = appName.trim().lowercase()
        if (query.isEmpty()) {
            return ActionExecutionResult(false, "FAILED", "No app name was specified.")
        }

        if (query.contains("setting")) {
            return openSettingsPanel("main")
        }

        val apps = getInstalledLauncherApps()
        val exactMatch = apps.firstOrNull { it.label.lowercase() == query }
        val startsWithMatch = apps.firstOrNull { it.label.lowercase().startsWith(query) }
        val containsMatch = apps.firstOrNull {
            it.label.lowercase().contains(query) || it.packageName.lowercase().contains(query)
        }
        val matched = exactMatch ?: startsWithMatch ?: containsMatch

        if (matched != null) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(matched.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching {
                    context.startActivity(launchIntent)
                    ActionExecutionResult(true, "EXECUTED", "Launched ${matched.label}.")
                }.getOrElse {
                    ActionExecutionResult(false, "FAILED", "Could not open ${matched.label}: ${it.localizedMessage}")
                }
            }
        }

        return ActionExecutionResult(
            false,
            "FAILED",
            "Could not find an installed app matching \"$appName\" on this device."
        )
    }

    fun launchPackage(packageName: String, label: String): ActionExecutionResult {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionExecutionResult(false, "FAILED", "$label cannot be launched directly.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "EXECUTED", "Opened $label.")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "Unable to open $label.")
        }
    }

    fun scrollScreen(direction: String): ActionExecutionResult {
        val service = JarvisAccessibilityService.current()
            ?: return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Enable Super Jarvis Accessibility Service in Settings to perform hands-free scrolling."
            )
        val ok = service.performAutoScroll(direction)
        return if (ok) {
            ActionExecutionResult(true, "EXECUTED", "Scrolled $direction hands-free.")
        } else {
            ActionExecutionResult(false, "FAILED", "Android rejected the scroll gesture on this screen.")
        }
    }

    fun clickOnScreen(label: String): ActionExecutionResult {
        val service = JarvisAccessibilityService.current()
            ?: return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Enable Super Jarvis Accessibility Service in Settings to tap elements hands-free."
            )
        val ok = service.clickElementByLabel(label)
        return if (ok) {
            ActionExecutionResult(true, "EXECUTED", "Clicked \"$label\" on screen.")
        } else {
            ActionExecutionResult(false, "FAILED", "No clickable element matching \"$label\" was found on screen.")
        }
    }

    fun typeOnScreen(text: String, fieldHint: String?): ActionExecutionResult {
        val service = JarvisAccessibilityService.current()
            ?: return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Enable Super Jarvis Accessibility Service in Settings to type into active input fields."
            )
        val ok = service.typeTextIntoField(text, fieldHint)
        return if (ok) {
            ActionExecutionResult(true, "EXECUTED", "Typed text into active field.")
        } else {
            ActionExecutionResult(false, "FAILED", "No active editable text field was found on screen.")
        }
    }

    fun readActiveScreen(): ActionExecutionResult {
        val service = JarvisAccessibilityService.current()
            ?: return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Enable Super Jarvis Accessibility Service to inspect screen content."
            )
        val snapshot = service.captureCurrentScreen()
        return ActionExecutionResult(true, "EXECUTED", snapshot.toContextSummary())
    }

    fun navigateSystem(action: String): ActionExecutionResult {
        val service = JarvisAccessibilityService.current()
            ?: return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Enable Super Jarvis Accessibility Service for hands-free Home, Back, and Recents control."
            )
        val ok = service.performGlobalNavigation(action)
        return if (ok) {
            ActionExecutionResult(true, "EXECUTED", "Executed system navigation: ${action.uppercase()}.")
        } else {
            ActionExecutionResult(false, "FAILED", "Could not perform global navigation action.")
        }
    }

    fun controlMedia(action: String): ActionExecutionResult {
        val keyCode = when (action.lowercase()) {
            "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "prev", "back" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            "stop" -> KeyEvent.KEYCODE_MEDIA_STOP
            "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        return runCatching {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            ActionExecutionResult(true, "EXECUTED", "Media playback command sent: ${action.replace('_', ' ')}.")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "Media control failed: ${it.localizedMessage}")
        }
    }

    fun adjustVolume(action: String): ActionExecutionResult {
        return runCatching {
            when (action.lowercase()) {
                "up", "increase", "louder" -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
                "down", "decrease", "quieter", "lower" -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
                "mute", "silent" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_MUTE,
                            AudioManager.FLAG_SHOW_UI
                        )
                    } else {
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                    }
                }
                "unmute" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_UNMUTE,
                            AudioManager.FLAG_SHOW_UI
                        )
                    }
                }
                else -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_SAME,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
            }
            val level = getMediaVolumePercent()
            ActionExecutionResult(true, "EXECUTED", "Media volume updated ($level%).")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "Unable to adjust volume: ${it.localizedMessage}")
        }
    }

    fun readNotificationsSummary(): ActionExecutionResult {
        if (!isNotificationAccessEnabled()) {
            return ActionExecutionResult(
                false,
                "NEEDS_PERMISSION",
                "Grant Notification Access in Settings so Super Jarvis can read your notifications."
            )
        }
        val list = JarvisNotificationListenerService.notifications.value
        if (list.isEmpty()) {
            return ActionExecutionResult(true, "EXECUTED", "You have no active unread notifications right now.")
        }
        val summary = list.take(5).joinToString("\n") { "• ${it.appName}: ${it.title} — ${it.text}" }
        return ActionExecutionResult(true, "EXECUTED", "Recent notifications:\n$summary")
    }

    fun openSettingsPanel(panel: String): ActionExecutionResult {
        val intentAction = when (panel.lowercase()) {
            "wifi", "wi-fi", "internet" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display", "brightness", "screen" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "volume", "audio" -> Settings.ACTION_SOUND_SETTINGS
            "battery", "power" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notifications", "notification" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            "app_info" -> Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(intentAction).apply {
            if (intentAction == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                data = Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "EXECUTED", "Opened Android ${panel.lowercase()} settings.")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "Could not open $panel settings on this device.")
        }
    }

    fun openBrowserSearch(query: String): ActionExecutionResult {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) {
            return ActionExecutionResult(false, "FAILED", "Search query is empty.")
        }
        val encoded = URLEncoder.encode(cleaned, "UTF-8")
        val uri = Uri.parse("https://www.google.com/search?q=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "EXECUTED", "Opened browser search for \"$cleaned\".")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "No browser app found to open search.")
        }
    }

    fun openDialer(phoneNumber: String): ActionExecutionResult {
        val digits = phoneNumber.trim()
        if (digits.isEmpty()) {
            return ActionExecutionResult(false, "FAILED", "No phone number provided.")
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(digits)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "EXECUTED", "Opened phone dialer for $digits.")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "Could not launch phone dialer.")
        }
    }

    fun openSmsDraft(recipient: String, body: String): ActionExecutionResult {
        val cleanRecipient = recipient.trim()
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleanRecipient)}")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(true, "EXECUTED", "Opened SMS draft for $cleanRecipient.")
        }.getOrElse {
            ActionExecutionResult(false, "FAILED", "No SMS messaging app available on this device.")
        }
    }
}
