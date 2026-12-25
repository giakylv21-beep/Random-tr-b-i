package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevated = androidx.compose.ui.graphics.Color(0xFF2E3C5E)

private val SpotlightColorScheme = darkColorScheme(
    primary = AmberSpotlight,
    onPrimary = ObsidianNight,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberOnContainer,
    secondary = TealFocus,
    onSecondary = ObsidianNight,
    secondaryContainer = TealContainer,
    onSecondaryContainer = TealOnContainer,
    tertiary = EmeraldReady,
    onTertiary = ObsidianNight,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnContainer,
    background = ObsidianNight,
    onBackground = ChalkWhite,
    surface = SlateSurface,
    onSurface = ChalkWhite,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = MistSecondary,
    surfaceContainerLowest = PureVoid,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = SlateContainerHigh,
    surfaceContainerHighest = ColorElevated,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = CoralError,
    onError = ObsidianNight,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun GoiBaiAiTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SpotlightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
