package com.noir.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object NoirColors {
    val ObsidianBackground = Color(0xFF0A0A0B)
    val GraphiteSurface = Color(0xFF141416)
    val GraphiteElevated = Color(0xFF1D1D21)
    val PureAccent = Color(0xFFFFFFFF)
    val SilverText = Color(0xFFC8C8CE)
    val MutedText = Color(0xFF7D7D86)
    val HairlineBorder = Color(0xFF28282E)
}

private val NoirObsidianScheme = darkColorScheme(
    primary = NoirColors.PureAccent,
    onPrimary = NoirColors.ObsidianBackground,
    secondary = NoirColors.SilverText,
    onSecondary = NoirColors.ObsidianBackground,
    background = NoirColors.ObsidianBackground,
    onBackground = NoirColors.PureAccent,
    surface = NoirColors.GraphiteSurface,
    onSurface = NoirColors.PureAccent,
    surfaceVariant = NoirColors.GraphiteElevated,
    onSurfaceVariant = NoirColors.SilverText,
    outline = NoirColors.HairlineBorder
)

@Composable
fun NoirObsidianTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoirObsidianScheme,
        content = content
    )
}
