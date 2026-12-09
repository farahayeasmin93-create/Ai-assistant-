package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GptModel
import com.example.model.LanguagePreference
import com.example.ui.JarvisUiState
import com.example.ui.components.HudGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.VipGold

@Composable
fun SystemSettingsScreen(
    uiState: JarvisUiState,
    onSelectModel: (GptModel) -> Unit,
    onSelectLanguage: (LanguagePreference) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleScreenContext: (Boolean) -> Unit,
    onRequestAccessibility: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SYSTEM & AI CORE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcCyan
                )
                Text(
                    text = "Configure OpenAI GPT engine, Hindi/English speech synthesis, permissions, and security.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // OpenAI GPT Brain Connection Telemetry
        item {
            HudGlassCard(
                borderColor = if (uiState.isOpenAiConfigured) TelemetryEmerald.copy(alpha = 0.5f) else VipGold.copy(alpha = 0.55f),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Memory, contentDescription = null, tint = ArcCyan)
                            Text(
                                text = "OPENAI GPT BRAIN",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArcCyan
                            )
                        }
                        StatusPill(
                            label = if (uiState.isOpenAiConfigured) "KEY CONFIGURED" else "KEY REQUIRED",
                            active = uiState.isOpenAiConfigured
                        )
                    }

                    Text(
                        text = "Endpoint: ${uiState.backendEndpoint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = if (uiState.isOpenAiConfigured) {
                            "OPENAI_API_KEY is injected securely via BuildConfig from AI Studio Secrets."
                        } else {
                            "Set OPENAI_API_KEY in the AI Studio Secrets panel to activate live GPT-4o chat, coding, and Vision analysis. For production releases, point JARVIS_BACKEND_URL to your own authenticated backend proxy."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "MODEL SELECTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = VipGold
                    )

                    GptModel.entries.forEach { model ->
                        val selected = uiState.settings.gptModel == model
                        HudGlassCard(
                            borderColor = if (selected) ArcCyan else HudOutline,
                            containerColor = if (selected) ArcCyanContainer.copy(alpha = 0.55f) else DeepSlateSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectModel(model) }
                                .testTag("select_model_${model.name.lowercase()}")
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
                                        text = model.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = model.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bilingual Language & Voice Controls
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LANGUAGE & VOICE ENGINE",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArcCyan
                    )

                    LanguagePreference.entries.forEach { lang ->
                        val selected = uiState.settings.language == lang
                        HudGlassCard(
                            borderColor = if (selected) ArcCyan else HudOutline,
                            containerColor = if (selected) ArcCyanContainer.copy(alpha = 0.45f) else DeepSlateSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectLanguage(lang) }
                                .testTag("select_language_${lang.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lang.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Speak Jarvis Replies",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Speaks English & Hindi replies aloud using Android TTS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.autoSpeak,
                            onCheckedChange = onToggleAutoSpeak,
                            colors = SwitchDefaults.colors(checkedTrackColor = ArcCyan),
                            modifier = Modifier.testTag("switch_auto_speak")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen Context Awareness",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Share visible Accessibility screen text with GPT when you ask questions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.settings.includeScreenContext,
                            onCheckedChange = onToggleScreenContext,
                            colors = SwitchDefaults.colors(checkedTrackColor = ArcCyan),
                            modifier = Modifier.testTag("switch_screen_context")
                        )
                    }
                }
            }
        }

        // Security, Privacy & Permissions Audit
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
                        Icon(Icons.Filled.Security, contentDescription = null, tint = VipGold)
                        Text(
                            text = "PERMISSIONS & SAFETY GUARDRAILS",
                            style = MaterialTheme.typography.titleSmall,
                            color = VipGold
                        )
                    }

                    PermissionStatusRow(
                        title = "Accessibility Service",
                        subtitle = "Hands-free scrolling, clicking & screen reading",
                        granted = uiState.accessibilityEnabled,
                        actionLabel = "Configure",
                        testTag = "settings_accessibility_row",
                        onAction = onRequestAccessibility
                    )

                    PermissionStatusRow(
                        title = "Notification Listener",
                        subtitle = "Read & summarize incoming notifications",
                        granted = uiState.notificationAccessEnabled,
                        actionLabel = "Configure",
                        testTag = "settings_notifications_row",
                        onAction = onOpenNotificationSettings
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = TelemetryEmerald)
                        Text(
                            text = "Zero-permission Android Photo Picker enabled for Vision uploads. Sensitive phone actions (calls, SMS, UI clicks) always require explicit confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Production Backend & APK Architecture Note
        item {
            HudGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = ArcCyan)
                        Text(
                            text = "BACKEND SECURITY & BUILD INFO",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcCyan
                        )
                    }
                    Text(
                        text = "• Production Secret Safety: Deploy an OpenAI-compatible backend proxy (Cloud Run / Node.js) that holds OPENAI_API_KEY server-side and set JARVIS_BACKEND_URL in app/build.gradle.kts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Build APK: Run `./gradlew :app:assembleDebug` for testing or `./gradlew :app:assembleRelease` with your upload keystore for Play Store release.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                StatusPill(label = if (granted) "ON" else "OFF", active = granted)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(
            onClick = onAction,
            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Text(actionLabel)
        }
    }
}
