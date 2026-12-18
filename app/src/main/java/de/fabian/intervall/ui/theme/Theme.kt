package de.fabian.intervall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFF16A34A),
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = OnDark,
    tertiaryContainer = SurfaceHigh,
    onTertiaryContainer = OnDark,
    onSecondary = Color.White,
    background = Background,
    onBackground = OnDark,
    surface = Background,
    onSurface = OnDark,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHigh,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = Muted,
    outline = Color(0xFF4B5563),
    outlineVariant = Color(0xFF374151),
)

@Composable
fun IntervallTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = Typography(), content = content)
}
