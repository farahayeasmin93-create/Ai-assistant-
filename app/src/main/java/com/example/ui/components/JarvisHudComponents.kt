package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PendingPhoneAction
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedHudSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.VoidObsidian

@Composable
fun HudBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ArcCyan.copy(alpha = 0.14f),
                            DeepSlateSurface.copy(alpha = 0.55f),
                            VoidObsidian
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.maxDimension * 0.72f
                    )
                )
                val gridStep = 44.dp.toPx()
                val lineColor = ArcCyan.copy(alpha = 0.04f)
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridStep
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridStep
                }
            }
    ) {
        content()
    }
}

@Composable
fun HudGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HudOutline,
    containerColor: Color = ElevatedHudSurface.copy(alpha = 0.9f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        content()
    }
}

@Composable
fun JarvisArcOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 124.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_transition")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isThinking) 2400 else 9000,
                easing = LinearEasing
            )
        ),
        label = "outer_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isThinking) 1700 else 6500,
                easing = LinearEasing
            )
        ),
        label = "inner_angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val smoothRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel else 0f,
        animationSpec = spring(),
        label = "smooth_rms"
    )

    val activeColor = when {
        isListening -> AlertCrimson
        isThinking -> VipGold
        isSpeaking -> TelemetryEmerald
        else -> ArcCyan
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("jarvis_arc_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val dynamicScale = (pulse + smoothRms * 0.18f).coerceAtMost(1.22f)

            // Ambient radial energy halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.36f),
                        activeColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (canvasSize * 0.5f) * dynamicScale
                ),
                radius = (canvasSize * 0.5f) * dynamicScale,
                center = center
            )

            // Outer segmented telemetry arc
            val outerRadius = canvasSize * 0.42f
            val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val outerBox = Size(outerRadius * 2f, outerRadius * 2f)
            for (segment in 0 until 3) {
                drawArc(
                    color = activeColor.copy(alpha = 0.85f),
                    startAngle = outerAngle + segment * 120f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerBox,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Inner counter-rotating gold/cyan arc
            val innerRadius = canvasSize * 0.31f
            val innerTopLeft = Offset(center.x - innerRadius, center.y - innerRadius)
            val innerBox = Size(innerRadius * 2f, innerRadius * 2f)
            val secondaryArcColor = if (isListening) ArcCyan else VipGold
            for (segment in 0 until 2) {
                drawArc(
                    color = secondaryArcColor.copy(alpha = 0.78f),
                    startAngle = innerAngle + segment * 180f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerBox,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Central energy core disc
            drawCircle(
                color = DeepSlateSurface,
                radius = canvasSize * 0.22f,
                center = center
            )
            drawCircle(
                color = activeColor.copy(alpha = 0.6f),
                radius = canvasSize * 0.22f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Icon(
            imageVector = if (isListening || isSpeaking) Icons.Filled.GraphicEq else Icons.Filled.Mic,
            contentDescription = stringResource(R.string.cd_voice_button),
            tint = activeColor,
            modifier = Modifier.size(size * 0.26f)
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (active) TelemetryEmerald else VipGold
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

private data class MessageBlock(
    val isCode: Boolean,
    val language: String,
    val text: String
)

@Composable
fun FormattedMessageContent(
    content: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val blocks = remember(content) { parseMarkdownBlocks(content) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            if (!block.isCode) {
                if (block.text.isNotBlank()) {
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = VoidObsidian,
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DeepSlateSurface)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = block.language.ifBlank { "CODE" }.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcCyan
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(block.text)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_code),
                                    tint = ArcCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = block.text,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MessageBlock> {
    val result = mutableListOf<MessageBlock>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n?([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIndex) {
            result += MessageBlock(
                isCode = false,
                language = "",
                text = raw.substring(lastIndex, match.range.first).trim()
            )
        }
        result += MessageBlock(
            isCode = true,
            language = match.groupValues[1].trim(),
            text = match.groupValues[2].trimEnd()
        )
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        result += MessageBlock(
            isCode = false,
            language = "",
            text = raw.substring(lastIndex).trim()
        )
    }
    return result.ifEmpty { listOf(MessageBlock(false, "", raw)) }
}

@Composable
fun ActionConfirmationDialog(
    action: PendingPhoneAction,
    onApprove: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = ElevatedHudSurface,
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = VipGold,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.confirm_action_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VipGold
                )
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (action.parameters.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = DeepSlateSurface,
                        border = BorderStroke(1.dp, HudOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            action.parameters.forEach { (key, value) ->
                                Text(
                                    text = "$key: $value",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArcCyan
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_action_approve_button")
            ) {
                Text(stringResource(R.string.action_approve))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_action_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun AccessibilityDisclosureDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedHudSurface,
        icon = {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = ArcCyan,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.accessibility_disclosure_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.accessibility_disclosure_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("accessibility_disclosure_accept_button")
            ) {
                Text(stringResource(R.string.action_open_settings))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("accessibility_disclosure_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
