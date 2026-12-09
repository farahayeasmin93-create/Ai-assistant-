package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.model.AgentMode
import com.example.ui.JarvisUiState
import com.example.ui.components.FormattedMessageContent
import com.example.ui.components.HudGlassCard
import com.example.ui.components.JarvisArcOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedHudSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.VoidObsidian

@Composable
fun CoreChatScreen(
    uiState: JarvisUiState,
    onSendPrompt: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onMicPermissionUpdated: () -> Unit,
    onAttachImage: (Uri?) -> Unit,
    onSelectAgentMode: (AgentMode) -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onAttachImage(uri)
            }
        }
    )

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            onMicPermissionUpdated()
            if (granted) {
                onToggleVoice()
            }
        }
    )

    val handleVoiceTrigger: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onToggleVoice()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.isThinking) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Futuristic Top Command Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SUPER JARVIS",
                        style = MaterialTheme.typography.titleLarge,
                        color = ArcCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = VipGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, VipGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "VIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = VipGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (uiState.isOpenAiConfigured) {
                        "${uiState.settings.gptModel.displayName} • ONLINE"
                    } else {
                        "LOCAL CONTROL READY • SET OPENAI KEY"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DeepSlateSurface,
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCycleLanguage)
                        .minimumInteractiveComponentSize()
                        .testTag("language_cycle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Cycle language",
                            tint = ArcCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.settings.language.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcCyan
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (uiState.isSpeaking) {
                            onStopSpeaking()
                        } else {
                            onToggleAutoSpeak(!uiState.settings.autoSpeak)
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("auto_speak_toggle_button")
                ) {
                    Icon(
                        imageVector = if (uiState.settings.autoSpeak) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = stringResource(R.string.cd_speak_response),
                        tint = if (uiState.isSpeaking) TelemetryEmerald else if (uiState.settings.autoSpeak) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Agent Mode Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AgentMode.entries.forEach { mode ->
                val selected = uiState.settings.agentMode == mode
                val icon = when (mode) {
                    AgentMode.CORE -> Icons.Filled.AutoAwesome
                    AgentMode.CODE -> Icons.Filled.Code
                    AgentMode.VISION -> Icons.Filled.RemoveRedEye
                    AgentMode.SEARCH -> Icons.Filled.Public
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectAgentMode(mode) },
                    label = {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan,
                        selectedLeadingIconColor = ArcCyan,
                        containerColor = DeepSlateSurface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = HudOutline,
                        selectedBorderColor = ArcCyan
                    ),
                    modifier = Modifier.testTag("agent_mode_${mode.name.lowercase()}")
                )
            }
        }

        // Chat Transcript OR Futuristic Empty Hero State
        if (uiState.messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    HudGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp),
                        borderColor = ArcCyan.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_jarvis_core_banner_1796814665750),
                                    contentDescription = stringResource(R.string.cd_jarvis_core_banner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    ElevatedHudSurface
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(
                                        label = if (uiState.accessibilityEnabled) "AUTO ON" else "AUTO OFF",
                                        active = uiState.accessibilityEnabled
                                    )
                                }
                            }

                            JarvisArcOrb(
                                isListening = uiState.isListening,
                                isThinking = uiState.isThinking,
                                isSpeaking = uiState.isSpeaking,
                                rmsLevel = uiState.rmsLevel,
                                onClick = handleVoiceTrigger,
                                size = 116.dp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = when {
                                    uiState.isListening -> uiState.partialTranscript.ifBlank { "Listening (EN / हिन्दी)..." }
                                    uiState.isThinking -> "Processing neural request..."
                                    else -> "Tap the Arc Core or type a command"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ask anything in English or Hindi, analyze photos, write code, or control your Android device hands-free.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "QUICK VOICE & AI COMMANDS",
                            style = MaterialTheme.typography.labelMedium,
                            color = VipGold
                        )
                        val starterCommands = listOf(
                            "नमस्ते Jarvis, आज मेरी मदद कैसे कर सकते हो?" to "Hindi AI Greeting",
                            "Build a responsive HTML + CSS glassmorphism portfolio hero section" to "Web & Code Studio",
                            "Open YouTube" to "App Automation",
                            "Scroll down" to "Hands-Free Gesture",
                            "Read notifications" to "Notification Reader",
                            "Search latest Android 16 developer features" to "Live Web Research"
                        )
                        starterCommands.forEach { (prompt, tag) ->
                            HudGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSendPrompt(prompt) }
                                    .testTag("starter_command_${tag.lowercase().replace(' ', '_')}"),
                                borderColor = HudOutline
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tag.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArcCyan
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        tint = ArcCyan.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        onSpeak = { onSpeakMessage(msg.content) }
                    )
                }

                if (uiState.isThinking) {
                    item {
                        HudGlassCard(
                            borderColor = VipGold.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(0.78f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = VipGold
                                )
                                Text(
                                    text = "JARVIS is thinking...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VipGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Voice Listening Telemetry Banner
        AnimatedVisibility(visible = uiState.isListening) {
            Surface(
                color = AlertCrimson.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = AlertCrimson
                    )
                    Text(
                        text = uiState.partialTranscript.ifBlank {
                            "Listening (${uiState.settings.language.label})... Speak your command"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Attached Image Preview Strip (Zero-Permission Android Photo Picker)
        AnimatedVisibility(visible = uiState.attachedImageUri != null) {
            uiState.attachedImageUri?.let { uri ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected image for vision analysis",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Image attached for Vision AI",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcCyan
                        )
                        Text(
                            text = "Ask Jarvis to analyze, explain, or extract code/text.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onAttachImage(null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("remove_attached_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_remove_image),
                            tint = AlertCrimson
                        )
                    }
                }
            }
        }

        // Bottom Futuristic Composer Bar
        Surface(
            color = DeepSlateSurface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, HudOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.cd_attach_image),
                        tint = ArcCyan
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Ask Jarvis or speak a command...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudOutline,
                        focusedContainerColor = VoidObsidian,
                        unfocusedContainerColor = VoidObsidian
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input_field")
                )

                Surface(
                    shape = CircleShape,
                    color = if (uiState.isListening) AlertCrimson else ArcCyanContainer,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isListening) AlertCrimson else ArcCyan
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = handleVoiceTrigger)
                        .testTag("voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_voice_button),
                            tint = if (uiState.isListening) VoidObsidian else ArcCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val canSend = inputText.isNotBlank() || uiState.attachedImageUri != null
                Surface(
                    shape = CircleShape,
                    color = if (canSend) ArcCyan else ElevatedHudSurface,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend && !uiState.isThinking) {
                            val toSend = inputText
                            inputText = ""
                            onSendPrompt(toSend)
                        }
                        .testTag("send_prompt_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_command),
                            tint = if (canSend) VoidObsidian else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ArcCyanContainer else ElevatedHudSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) ArcCyan.copy(alpha = 0.5f) else HudOutline
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isUser) "COMMANDER" else "JARVIS • ${message.agentMode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) ArcCyan else VipGold
                    )
                    if (!isUser) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("speak_message_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak_response),
                                tint = ArcCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                message.imageUri?.let { uriString ->
                    AsyncImage(
                        model = Uri.parse(uriString),
                        contentDescription = "Attached user photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                }

                FormattedMessageContent(
                    content = message.content,
                    textColor = MaterialTheme.colorScheme.onSurface
                )

                message.actionSummary?.let { summary ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TelemetryEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TelemetryEmerald.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
