package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkFluentColorScheme = darkColorScheme(
    primary = FluentCyan,
    onPrimary = Color(0xFF041C2C),
    primaryContainer = FluentCyanContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = StudioViolet,
    onSecondary = Color(0xFF1E1138),
    secondaryContainer = StudioVioletContainer,
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = StatusEmerald,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = StatusEmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = MicaCanvas,
    onBackground = TextPrimary,
    surface = MicaSurface,
    onSurface = TextPrimary,
    surfaceVariant = AcrylicCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MicaCanvas,
    surfaceContainerLow = MicaSurface,
    surfaceContainer = AcrylicCard,
    surfaceContainerHigh = AcrylicCardElevated,
    surfaceContainerHighest = Color(0xFF243248),
    outline = FluentBorder,
    outlineVariant = FluentBorderBright,
    error = StatusCoral,
    onError = Color(0xFFFFFFFF),
    errorContainer = StatusCoralContainer,
    onErrorContainer = Color(0xFFFECACA)
)

val FluentShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun RumbleCpmTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkFluentColorScheme,
        typography = Typography,
        shapes = FluentShapes,
        content = content
    )
}
