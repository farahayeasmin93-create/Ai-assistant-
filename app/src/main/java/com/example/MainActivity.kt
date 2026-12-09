package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.JarvisViewModel
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.HudBackground
import com.example.ui.screens.ControlHubScreen
import com.example.ui.screens.CoreChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.SystemSettingsScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.SuperJarvisTheme

private enum class JarvisDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CORE("core", R.string.nav_core, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    CONTROL("control", R.string.nav_control, Icons.Filled.Tune, Icons.Outlined.Tune),
    FEED("feed", R.string.nav_feed, Icons.Filled.Notifications, Icons.Outlined.Notifications),
    SYSTEM("system", R.string.nav_system, Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuperJarvisTheme {
                SuperJarvisApp()
            }
        }
    }
}

@Composable
fun SuperJarvisApp(
    viewModel: JarvisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(JarvisDestination.CORE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh Android Accessibility / Notification Access / Volume state whenever returning to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissSnackbar()
        }
    }

    BackHandler(enabled = currentDestination != JarvisDestination.CORE) {
        currentDestination = JarvisDestination.CORE
    }

    HudBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = DeepSlateSurface.copy(alpha = 0.96f),
                            tonalElevation = 8.dp
                        ) {
                            JarvisDestination.entries.forEach { destination ->
                                val selected = currentDestination == destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = destination },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = stringResource(destination.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(destination.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = ArcCyanContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${destination.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = DeepSlateSurface.copy(alpha = 0.95f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            JarvisDestination.entries.forEach { destination ->
                                val selected = currentDestination == destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDestination = destination },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = stringResource(destination.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(destination.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = ArcCyanContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("rail_${destination.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentDestination) {
                            JarvisDestination.CORE -> CoreChatScreen(
                                uiState = uiState,
                                onSendPrompt = viewModel::sendPrompt,
                                onToggleVoice = viewModel::toggleVoiceListening,
                                onMicPermissionUpdated = viewModel::refreshDeviceStatus,
                                onAttachImage = viewModel::attachImage,
                                onSelectAgentMode = viewModel::setAgentMode,
                                onCycleLanguage = viewModel::cycleLanguage,
                                onToggleAutoSpeak = viewModel::setAutoSpeak,
                                onSpeakMessage = viewModel::speakText,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onClearChat = viewModel::clearConversation
                            )

                            JarvisDestination.CONTROL -> ControlHubScreen(
                                uiState = uiState,
                                onExecuteAction = viewModel::executeQuickAction,
                                onRequestAccessibility = viewModel::requestAccessibilitySettings,
                                onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
                                onLaunchApp = viewModel::launchInstalledApp,
                                onRunRoutine = { routine ->
                                    currentDestination = JarvisDestination.CORE
                                    viewModel.sendPrompt(routine.commandPrompt)
                                },
                                onCreateRoutine = viewModel::createRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine
                            )

                            JarvisDestination.FEED -> FeedScreen(
                                uiState = uiState,
                                onOpenNotificationSettings = viewModel::openNotificationListenerSettings,
                                onSpeakText = viewModel::speakText,
                                onSummarizeNotifications = {
                                    currentDestination = JarvisDestination.CORE
                                    viewModel.sendPrompt("Summarize my recent notifications and highlight anything urgent.")
                                },
                                onClearLogs = viewModel::clearAutomationLogs
                            )

                            JarvisDestination.SYSTEM -> SystemSettingsScreen(
                                uiState = uiState,
                                onSelectModel = viewModel::setGptModel,
                                onSelectLanguage = viewModel::setLanguage,
                                onToggleAutoSpeak = viewModel::setAutoSpeak,
                                onToggleScreenContext = viewModel::setIncludeScreenContext,
                                onRequestAccessibility = viewModel::requestAccessibilitySettings,
                                onOpenNotificationSettings = viewModel::openNotificationListenerSettings
                            )
                        }
                    }
                }
            }
        }
    }

    // Global Sensitive Phone Action Confirmation Dialog
    uiState.pendingAction?.let { pending ->
        ActionConfirmationDialog(
            action = pending,
            onApprove = viewModel::approvePendingAction,
            onCancel = viewModel::cancelPendingAction
        )
    }

    // Play-Compliant Prominent Accessibility Disclosure Dialog
    if (uiState.showAccessibilityDisclosure) {
        AccessibilityDisclosureDialog(
            onOpenSettings = viewModel::confirmAccessibilitySettingsNavigation,
            onDismiss = viewModel::dismissAccessibilityDisclosure
        )
    }
}
