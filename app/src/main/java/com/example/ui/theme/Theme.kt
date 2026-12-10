package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StickWarColorScheme = darkColorScheme(
    primary = MoltenGold,
    onPrimary = OnMoltenGold,
    primaryContainer = MoltenGoldDark,
    onPrimaryContainer = MoltenGold,
    secondary = CrimsonWar,
    onSecondary = TextPrimary,
    secondaryContainer = CrimsonWarDark,
    onSecondaryContainer = TextPrimary,
    tertiary = DiamondCyan,
    onTertiary = ObsidianBg,
    tertiaryContainer = DiamondCyanDark,
    onTertiaryContainer = DiamondCyan,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = BronzeSurface,
    onSurface = TextPrimary,
    surfaceVariant = BronzeSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = BronzeOutline,
    error = CrimsonWar,
    onError = TextPrimary
)

@Composable
fun StickWarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StickWarColorScheme,
        typography = Typography,
        content = content
    )
}
