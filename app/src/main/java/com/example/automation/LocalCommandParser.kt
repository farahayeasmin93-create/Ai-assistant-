package com.example.automation

import com.example.model.AutomationCommandType
import com.example.model.PendingPhoneAction
import java.util.UUID

object LocalCommandParser {

    /**
     * Detects explicit English and Hindi/Hinglish device automation commands
     * so on-device phone control works instantaneously and reliably.
     */
    fun parseDirectCommand(input: String): PendingPhoneAction? {
        val trimmed = input.trim()
        val lower = trimmed.lowercase()
        val id = UUID.randomUUID().toString()

        // Scroll commands (EN + Hindi/Hinglish)
        when {
            lower.contains("scroll down") || lower.contains("niche scroll") || lower.contains("नीचे स्क्रॉल") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.SCROLL_SCREEN,
                    title = "Auto-Scroll DOWN",
                    description = "Scroll down hands-free using Accessibility Service.",
                    parameters = mapOf("direction" to "down"),
                    requiresConfirmation = false
                )
            }
            lower.contains("scroll up") || lower.contains("upar scroll") || lower.contains("ऊपर स्क्रॉल") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.SCROLL_SCREEN,
                    title = "Auto-Scroll UP",
                    description = "Scroll up hands-free using Accessibility Service.",
                    parameters = mapOf("direction" to "up"),
                    requiresConfirmation = false
                )
            }
        }

        // Media & video playback controls
        when {
            lower in setOf("pause", "play", "play music", "pause music", "pause video", "play video", "resume video", "resume music") ||
                lower.contains("गाना चलाओ") || lower.contains("गाना रोको") || lower.contains("video pause") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.MEDIA_CONTROL,
                    title = "Toggle Media Play/Pause",
                    description = "Send Android media Play/Pause command.",
                    parameters = mapOf("action" to "play_pause"),
                    requiresConfirmation = false
                )
            }
            lower.contains("next track") || lower.contains("next song") || lower.contains("next video") || lower.contains("अगला गाना") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.MEDIA_CONTROL,
                    title = "Next Track / Video",
                    description = "Skip to next media track.",
                    parameters = mapOf("action" to "next"),
                    requiresConfirmation = false
                )
            }
            lower.contains("previous track") || lower.contains("previous song") || lower.contains("पिछला गाना") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.MEDIA_CONTROL,
                    title = "Previous Track",
                    description = "Return to previous media track.",
                    parameters = mapOf("action" to "previous"),
                    requiresConfirmation = false
                )
            }
        }

        // Volume controls
        when {
            lower.contains("volume up") || lower.contains("increase volume") || lower.contains("awaaz badhao") || lower.contains("आवाज़ बढ़ाओ") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.ADJUST_VOLUME,
                    title = "Increase Media Volume",
                    description = "Raise Android media stream volume.",
                    parameters = mapOf("action" to "up"),
                    requiresConfirmation = false
                )
            }
            lower.contains("volume down") || lower.contains("decrease volume") || lower.contains("lower volume") || lower.contains("awaaz kam") || lower.contains("आवाज़ कम") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.ADJUST_VOLUME,
                    title = "Decrease Media Volume",
                    description = "Lower Android media stream volume.",
                    parameters = mapOf("action" to "down"),
                    requiresConfirmation = false
                )
            }
            lower == "mute" || lower.contains("mute volume") || lower.contains("mute phone") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.ADJUST_VOLUME,
                    title = "Mute Media Volume",
                    description = "Mute Android media stream.",
                    parameters = mapOf("action" to "mute"),
                    requiresConfirmation = false
                )
            }
        }

        // System settings
        when {
            lower.contains("wifi settings") || lower.contains("wi-fi settings") || lower.contains("open wifi") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_SETTINGS,
                    title = "Open Wi-Fi Settings",
                    description = "Open Android Wi-Fi settings panel.",
                    parameters = mapOf("panel" to "wifi"),
                    requiresConfirmation = false
                )
            }
            lower.contains("bluetooth settings") || lower.contains("open bluetooth") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_SETTINGS,
                    title = "Open Bluetooth Settings",
                    description = "Open Android Bluetooth settings panel.",
                    parameters = mapOf("panel" to "bluetooth"),
                    requiresConfirmation = false
                )
            }
            lower.contains("display settings") || lower.contains("brightness settings") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_SETTINGS,
                    title = "Open Display Settings",
                    description = "Open Android Display & Brightness settings.",
                    parameters = mapOf("panel" to "display"),
                    requiresConfirmation = false
                )
            }
            lower.contains("battery settings") -> {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_SETTINGS,
                    title = "Open Battery Settings",
                    description = "Open Android Battery settings.",
                    parameters = mapOf("panel" to "battery"),
                    requiresConfirmation = false
                )
            }
        }

        // Notifications & Screen reading
        if (lower.contains("read notifications") || lower.contains("check notifications") || lower.contains("नोटिफिकेशन पढ़ो")) {
            return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.READ_NOTIFICATIONS,
                title = "Read Active Notifications",
                description = "Read captured device notifications.",
                parameters = emptyMap(),
                requiresConfirmation = false
            )
        }

        if (lower == "read screen" || lower == "what is on my screen" || lower.contains("स्क्रीन पढ़ो")) {
            return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.READ_SCREEN,
                title = "Inspect Active Screen",
                description = "Capture visible UI hierarchy via Accessibility Service.",
                parameters = emptyMap(),
                requiresConfirmation = false
            )
        }

        // Global navigation
        when (lower) {
            "go home", "home screen" -> return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.NAVIGATE_SYSTEM,
                title = "Navigate Home",
                description = "Return to Android Home screen.",
                parameters = mapOf("action" to "home"),
                requiresConfirmation = false
            )
            "go back" -> return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.NAVIGATE_SYSTEM,
                title = "Navigate Back",
                description = "Press Android Back via Accessibility Service.",
                parameters = mapOf("action" to "back"),
                requiresConfirmation = false
            )
            "recent apps", "open recents" -> return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.NAVIGATE_SYSTEM,
                title = "Open Recent Apps",
                description = "Open Android Recents switcher.",
                parameters = mapOf("action" to "recents"),
                requiresConfirmation = false
            )
        }

        // Open app: "open <app>" or "<app> kholo"
        val openPrefixes = listOf("open ", "launch ", "start ")
        for (prefix in openPrefixes) {
            if (lower.startsWith(prefix) && trimmed.length > prefix.length) {
                val target = trimmed.substring(prefix.length).trim()
                if (target.isNotEmpty() && !target.contains("?") && target.split(" ").size <= 3) {
                    return PendingPhoneAction(
                        id = id,
                        type = AutomationCommandType.OPEN_APP,
                        title = "Launch $target",
                        description = "Open $target on your phone.",
                        parameters = mapOf("app_name" to target),
                        requiresConfirmation = false
                    )
                }
            }
        }
        if (lower.endsWith(" kholo") || lower.endsWith(" खोलो")) {
            val target = trimmed.substringBeforeLast(" ").trim()
            if (target.isNotEmpty()) {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.OPEN_APP,
                    title = "Launch $target",
                    description = "Open $target on your phone.",
                    parameters = mapOf("app_name" to target),
                    requiresConfirmation = false
                )
            }
        }

        // Sensitive actions ALWAYS require confirmation: Call & Message & Click
        val callRegex = Regex("^(?:call|dial|कॉल करो)\\s+([+0-9\\-\\s]{5,})$", RegexOption.IGNORE_CASE)
        callRegex.find(trimmed)?.let { match ->
            val number = match.groupValues[1].trim()
            return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.INITIATE_CALL,
                title = "Dial $number",
                description = "Open the phone dialer for $number. Requires your explicit confirmation.",
                parameters = mapOf("phone_number" to number),
                requiresConfirmation = true
            )
        }

        val smsRegex = Regex("^(?:message|sms|text)\\s+([+0-9\\-]{5,})\\s+(.+)$", RegexOption.IGNORE_CASE)
        smsRegex.find(trimmed)?.let { match ->
            val recipient = match.groupValues[1].trim()
            val body = match.groupValues[2].trim()
            return PendingPhoneAction(
                id = id,
                type = AutomationCommandType.DRAFT_MESSAGE,
                title = "Draft SMS to $recipient",
                description = "Prepare message \"$body\" for $recipient in your SMS app.",
                parameters = mapOf("recipient" to recipient, "body" to body),
                requiresConfirmation = true
            )
        }

        val clickRegex = Regex("^(?:click|tap|press)\\s+(.+)$", RegexOption.IGNORE_CASE)
        clickRegex.find(trimmed)?.let { match ->
            val label = match.groupValues[1].trim()
            if (label.length in 1..40) {
                return PendingPhoneAction(
                    id = id,
                    type = AutomationCommandType.CLICK_ELEMENT,
                    title = "Tap \"$label\"",
                    description = "Click the on-screen element \"$label\" via Accessibility Service.",
                    parameters = mapOf("label" to label),
                    requiresConfirmation = true
                )
            }
        }

        return null
    }
}
