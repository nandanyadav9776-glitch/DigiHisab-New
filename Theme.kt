package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DigiHisabDarkColors = darkColorScheme(
    primary = PrimaryPurple,
    onPrimary = PureWhite,
    primaryContainer = DeepPurple,
    onPrimaryContainer = SoftLavender,
    secondary = VioletAccent,
    onSecondary = PureWhite,
    secondaryContainer = MutedPurpleTint,
    onSecondaryContainer = SoftLavender,
    tertiary = InfoCyan,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DarkCharcoal,
    onSurface = PureWhite,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = SoftGrey,
    outline = SurfaceStroke,
    outlineVariant = ColorBorderSubtle,
    error = DangerRed,
    onError = PureWhite,
    errorContainer = DangerContainer,
    onErrorContainer = DangerRed
)

private val ColorBorderSubtle
    get() = SurfaceStroke.copy(alpha = 0.6f)

val DigiHisabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DigiHisabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DigiHisabDarkColors,
        typography = DigiHisabTypography,
        shapes = DigiHisabShapes,
        content = content
    )
}
