package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AutomationRoutineEntity
import com.example.model.AutomationCommandType
import com.example.model.InstalledAppInfo
import com.example.model.PendingPhoneAction
import com.example.ui.JarvisUiState
import com.example.ui.components.HudGlassCard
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
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlHubScreen(
    uiState: JarvisUiState,
    onExecuteAction: (PendingPhoneAction) -> Unit,
    onRequestAccessibility: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onRunRoutine: (AutomationRoutineEntity) -> Unit,
    onCreateRoutine: (String, String, String) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateRoutineDialog by remember { mutableStateOf(false) }
    var showCallDialog by remember { mutableStateOf(false) }
    var showSmsDialog by remember { mutableStateOf(false) }
    var appFilter by remember { mutableStateOf("") }

    val filteredApps = remember(uiState.installedApps, appFilter) {
        if (appFilter.isBlank()) uiState.installedApps.take(16)
        else uiState.installedApps.filter { it.label.contains(appFilter, ignoreCase = true) }.take(16)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PHONE AUTOMATION DECK",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcCyan
                )
                Text(
                    text = "Official Android Accessibility, Media, Volume, App, and Confirmed Communications control.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Service Readiness Telemetry
        item {
            HudGlassCard(
                borderColor = if (uiState.accessibilityEnabled) TelemetryEmerald.copy(alpha = 0.45f) else VipGold.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ANDROID PERMISSION TELEMETRY",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = if (uiState.accessibilityEnabled) "ARMED" else "SETUP NEEDED",
                            active = uiState.accessibilityEnabled
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequestAccessibility,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.accessibilityEnabled) TelemetryEmerald else ArcCyan
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("control_accessibility_button")
                        ) {
                            Text(
                                text = if (uiState.accessibilityEnabled) "Accessibility Active" else "Enable Accessibility",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.notificationAccessEnabled) TelemetryEmerald else VipGold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("control_notifications_button")
                        ) {
                            Text(
                                text = if (uiState.notificationAccessEnabled) "Notif Access Active" else "Enable Notif Access",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Hands-Free Screen Gestures & Navigation
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "HANDS-FREE SCROLL & NAVIGATION",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArcCyan
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlActionTile(
                            label = "Scroll Down",
                            icon = Icons.Filled.KeyboardArrowDown,
                            testTag = "action_scroll_down",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.SCROLL_SCREEN,
                                    title = "Auto-Scroll DOWN",
                                    description = "Hands-free scroll down gesture.",
                                    parameters = mapOf("direction" to "down"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Scroll Up",
                            icon = Icons.Filled.KeyboardArrowUp,
                            testTag = "action_scroll_up",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.SCROLL_SCREEN,
                                    title = "Auto-Scroll UP",
                                    description = "Hands-free scroll up gesture.",
                                    parameters = mapOf("direction" to "up"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Read Screen",
                            icon = Icons.Filled.RemoveRedEye,
                            testTag = "action_read_screen",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.READ_SCREEN,
                                    title = "Inspect Active Screen",
                                    description = "Read visible UI elements.",
                                    parameters = emptyMap(),
                                    requiresConfirmation = false
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlActionTile(
                            label = "Back",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            testTag = "action_nav_back",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.NAVIGATE_SYSTEM,
                                    title = "System Back",
                                    description = "Press global Android Back.",
                                    parameters = mapOf("action" to "back"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Home",
                            icon = Icons.Filled.Home,
                            testTag = "action_nav_home",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.NAVIGATE_SYSTEM,
                                    title = "System Home",
                                    description = "Navigate to Home screen.",
                                    parameters = mapOf("action" to "home"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Recents",
                            icon = Icons.Filled.ViewCarousel,
                            testTag = "action_nav_recents",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.NAVIGATE_SYSTEM,
                                    title = "Recent Apps",
                                    description = "Open recent apps switcher.",
                                    parameters = mapOf("action" to "recents"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Shade",
                            icon = Icons.Filled.NotificationsActive,
                            testTag = "action_nav_shade",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.NAVIGATE_SYSTEM,
                                    title = "Notification Shade",
                                    description = "Pull down notification shade.",
                                    parameters = mapOf("action" to "notifications"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                    }
                }
            }
        }

        // Media Playback & Volume Console
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MEDIA & VIDEO PLAYBACK",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcCyan
                        )
                        Text(
                            text = "VOL ${uiState.mediaVolumePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = VipGold
                        )
                    }

                    LinearProgressIndicator(
                        progress = { uiState.mediaVolumePercent / 100f },
                        color = ArcCyan,
                        trackColor = DeepSlateSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlActionTile(
                            label = "Prev",
                            icon = Icons.Filled.SkipPrevious,
                            testTag = "media_prev_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.MEDIA_CONTROL,
                                    title = "Previous Media",
                                    description = "Previous media track",
                                    parameters = mapOf("action" to "previous"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Play/Pause",
                            icon = Icons.Filled.PlayArrow,
                            testTag = "media_play_pause_button",
                            modifier = Modifier.weight(1.2f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.MEDIA_CONTROL,
                                    title = "Play / Pause Media",
                                    description = "Toggle playback",
                                    parameters = mapOf("action" to "play_pause"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Next",
                            icon = Icons.Filled.SkipNext,
                            testTag = "media_next_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.MEDIA_CONTROL,
                                    title = "Next Media",
                                    description = "Next media track",
                                    parameters = mapOf("action" to "next"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlActionTile(
                            label = "Vol -",
                            icon = Icons.AutoMirrored.Filled.VolumeDown,
                            testTag = "volume_down_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.ADJUST_VOLUME,
                                    title = "Volume Down",
                                    description = "Lower media volume",
                                    parameters = mapOf("action" to "down"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Mute",
                            icon = Icons.AutoMirrored.Filled.VolumeOff,
                            testTag = "volume_mute_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.ADJUST_VOLUME,
                                    title = "Mute Volume",
                                    description = "Mute media stream",
                                    parameters = mapOf("action" to "mute"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                        ControlActionTile(
                            label = "Vol +",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            testTag = "volume_up_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            onExecuteAction(
                                PendingPhoneAction(
                                    id = UUID.randomUUID().toString(),
                                    type = AutomationCommandType.ADJUST_VOLUME,
                                    title = "Volume Up",
                                    description = "Raise media volume",
                                    parameters = mapOf("action" to "up"),
                                    requiresConfirmation = false
                                )
                            )
                        }
                    }
                }
            }
        }

        // Confirmed Communication & System Settings
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CONFIRMED CALL, SMS & SETTINGS",
                        style = MaterialTheme.typography.titleSmall,
                        color = VipGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showCallDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("assist_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Assist Call")
                        }
                        FilledTonalButton(
                            onClick = { showSmsDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("assist_sms_button")
                        ) {
                            Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Draft SMS")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val panels = listOf(
                            Triple("Wi-Fi", "wifi", Icons.Filled.Wifi),
                            Triple("Bluetooth", "bluetooth", Icons.Filled.Bluetooth),
                            Triple("Display", "display", Icons.Filled.Brightness6),
                            Triple("Battery", "battery", Icons.Filled.BatteryStd)
                        )
                        panels.forEach { (label, panelKey, icon) ->
                            AssistChip(
                                onClick = {
                                    onExecuteAction(
                                        PendingPhoneAction(
                                            id = UUID.randomUUID().toString(),
                                            type = AutomationCommandType.OPEN_SETTINGS,
                                            title = "Open $label Settings",
                                            description = "Open Android $label settings panel.",
                                            parameters = mapOf("panel" to panelKey),
                                            requiresConfirmation = false
                                        )
                                    )
                                },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = DeepSlateSurface,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    leadingIconContentColor = ArcCyan
                                ),
                                modifier = Modifier.testTag("settings_chip_$panelKey")
                            )
                        }
                    }
                }
            }
        }

        // Live Screen Hierarchy Snapshot
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE SCREEN UNDERSTANDING",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcCyan
                        )
                        Text(
                            text = uiState.screenSnapshot.packageName.ifBlank { "Idle" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (uiState.screenSnapshot.clickableLabels.isEmpty()) {
                        Text(
                            text = if (uiState.accessibilityEnabled) {
                                "Accessibility active. Switch to any app and tap Read Screen or speak a command."
                            } else {
                                "Enable Super Jarvis Accessibility Service to inspect active app UI elements."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Detected interactive targets (tap to trigger confirmed click):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.screenSnapshot.clickableLabels.take(8).forEach { label ->
                                AssistChip(
                                    onClick = {
                                        onExecuteAction(
                                            PendingPhoneAction(
                                                id = UUID.randomUUID().toString(),
                                                type = AutomationCommandType.CLICK_ELEMENT,
                                                title = "Tap \"$label\"",
                                                description = "Click \"$label\" via Accessibility Service.",
                                                parameters = mapOf("label" to label),
                                                requiresConfirmation = true
                                            )
                                        )
                                    },
                                    label = { Text(label.take(24), maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.TouchApp,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Installed Apps Quick Launcher
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Apps, contentDescription = null, tint = ArcCyan)
                        Text(
                            text = "INSTALLED APPS (${uiState.installedApps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcCyan
                        )
                    }

                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = { Text("Filter installed apps to launch...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("installed_app_search_field")
                    )

                    if (filteredApps.isEmpty()) {
                        Text(
                            text = "No matching launchable apps found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredApps.forEach { app ->
                                AssistChip(
                                    onClick = { onLaunchApp(app) },
                                    label = {
                                        Text(
                                            text = app.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = DeepSlateSurface,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("launch_app_${app.packageName}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Task Automation Routines
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SMART TASK ROUTINES",
                    style = MaterialTheme.typography.titleSmall,
                    color = VipGold
                )
                FilledTonalButton(
                    onClick = { showCreateRoutineDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_routine_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Routine")
                }
            }
        }

        items(uiState.routines, key = { it.id }) { routine ->
            HudGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onRunRoutine(routine) }
                    .testTag("routine_card_${routine.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = VipGold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = routine.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = routine.commandPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!routine.isBuiltIn) {
                        IconButton(
                            onClick = { onDeleteRoutine(routine.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete routine",
                                tint = AlertCrimson
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoutineDialog) {
        var name by remember { mutableStateOf("") }
        var command by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateRoutineDialog = false },
            containerColor = ElevatedHudSurface,
            title = { Text("Create Smart Routine", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Routine Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = command,
                        onValueChange = { command = it },
                        label = { Text("Voice / AI Command") },
                        placeholder = { Text("e.g. Open YouTube or Summarize notifications") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateRoutine(name, name, command)
                        showCreateRoutineDialog = false
                    },
                    enabled = name.isNotBlank() && command.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                ) {
                    Text("Save Routine")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreateRoutineDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCallDialog) {
        var number by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCallDialog = false },
            containerColor = ElevatedHudSurface,
            title = { Text("Assist Phone Call", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCallDialog = false
                        onExecuteAction(
                            PendingPhoneAction(
                                id = UUID.randomUUID().toString(),
                                type = AutomationCommandType.INITIATE_CALL,
                                title = "Dial $number",
                                description = "Open Android dialer for $number. Confirm before proceeding.",
                                parameters = mapOf("phone_number" to number),
                                requiresConfirmation = true
                            )
                        )
                    },
                    enabled = number.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                ) {
                    Text("Review & Confirm")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCallDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSmsDialog) {
        var recipient by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSmsDialog = false },
            containerColor = ElevatedHudSurface,
            title = { Text("Draft SMS Message", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("Recipient Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message Text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSmsDialog = false
                        onExecuteAction(
                            PendingPhoneAction(
                                id = UUID.randomUUID().toString(),
                                type = AutomationCommandType.DRAFT_MESSAGE,
                                title = "Draft SMS to $recipient",
                                description = "Open SMS composer to $recipient with message \"$body\".",
                                parameters = mapOf("recipient" to recipient, "body" to body),
                                requiresConfirmation = true
                            )
                        )
                    },
                    enabled = recipient.isNotBlank() && body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                ) {
                    Text("Review & Confirm")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSmsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ControlActionTile(
    label: String,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = DeepSlateSurface,
        border = BorderStroke(1.dp, HudOutline),
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ArcCyan,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
