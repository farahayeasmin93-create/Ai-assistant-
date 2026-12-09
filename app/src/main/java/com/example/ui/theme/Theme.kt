package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = OnArcCyan,
    primaryContainer = ArcCyanContainer,
    onPrimaryContainer = IceWhite,
    secondary = VipGold,
    onSecondary = OnVipGold,
    secondaryContainer = VipGoldContainer,
    onSecondaryContainer = VipGold,
    tertiary = TelemetryEmerald,
    onTertiary = OnArcCyan,
    tertiaryContainer = TelemetryEmeraldContainer,
    onTertiaryContainer = TelemetryEmerald,
    error = AlertCrimson,
    onError = IceWhite,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = AlertCrimson,
    background = VoidObsidian,
    onBackground = IceWhite,
    surface = DeepSlateSurface,
    onSurface = IceWhite,
    surfaceVariant = ElevatedHudSurface,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = DeepSlateSurface,
    surfaceContainer = ElevatedHudSurface,
    surfaceContainerHigh = GlassPanelSurface,
    surfaceContainerHighest = HudOutline,
    outline = HudOutline,
    outlineVariant = FaintGridCyan
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SuperJarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = Typography,
        shapes = JarvisShapes,
        content = content
    )
}
