package com.lumo.video.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Midnight Gold, from stitch_midnight_gold_video_player/auraplay/DESIGN.md
val Canvas = Color(0xFF070B14)
val Surface = Color(0xFF0D1322)
val Container = Color(0xFF151D30)
val ContainerHigh = Color(0xFF1C2640)
val Border = Color(0xFF232D48)
val BorderSubtle = Color(0xFF182035)
val OnSurface = Color(0xFFEEF2FF)
val Muted = Color(0xFF94A3B8)
val Gold = Color(0xFFF5B731)
val GoldLight = Color(0xFFFFC837)
val Ochre = Color(0xFFE5A419)
val OnGold = Color(0xFF070B14)

@Composable
fun LumoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            onPrimary = OnGold,
            secondary = GoldLight,
            tertiary = Ochre,
            background = Surface,
            onBackground = OnSurface,
            surface = Surface,
            onSurface = OnSurface,
            surfaceVariant = Container,
            onSurfaceVariant = Muted,
            surfaceContainer = Container,
            surfaceContainerHigh = ContainerHigh,
            surfaceContainerHighest = ContainerHigh,
            surfaceContainerLow = Surface,
            outline = Border,
            outlineVariant = BorderSubtle,
        ),
        content = content,
    )
}
