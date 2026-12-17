package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SensorNodeColorScheme =
  lightColorScheme(
    primary = VividOrange,
    onPrimary = CardWhite,
    primaryContainer = SoftOrangeBg,
    onPrimaryContainer = VividOrangePressed,
    secondary = InkBlack,
    onSecondary = CardWhite,
    secondaryContainer = SoftChipBg,
    onSecondaryContainer = InkBlack,
    tertiary = OnlineGreen,
    onTertiary = CardWhite,
    background = BackgroundOffWhite,
    onBackground = InkBlack,
    surface = CardWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftChipBg,
    onSurfaceVariant = MutedGray,
    outline = SubtleBorderGray,
    outlineVariant = SubtleTrackGray,
    error = ErrorRed,
    onError = CardWhite,
    errorContainer = ErrorRedBg,
    onErrorContainer = ErrorRed,
  )

val SensorNodeShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun SensorNodeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SensorNodeColorScheme,
    typography = AppTypography,
    shapes = SensorNodeShapes,
    content = content,
  )
}
