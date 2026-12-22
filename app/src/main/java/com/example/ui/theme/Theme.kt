package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = PureWhite,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Emerald700,
    onSecondary = PureWhite,
    secondaryContainer = Emerald100,
    onSecondaryContainer = Emerald700,
    tertiary = Navy700,
    onTertiary = PureWhite,
    background = CanvasLight,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = Navy50,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = Navy50,
    surfaceContainerHigh = Navy100,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = Red700,
    onError = PureWhite,
    errorContainer = Red100,
    onErrorContainer = Red700
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFCA5A5)
private val ColorErrorContainerDark = androidx.compose.ui.graphics.Color(0xFF451A1A)

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = Navy900,
    primaryContainer = Navy800,
    onPrimaryContainer = PureWhite,
    secondary = EmeraldDarkAccent,
    onSecondary = Navy950,
    secondaryContainer = EmeraldDarkContainer,
    onSecondaryContainer = EmeraldDarkAccent,
    tertiary = Navy100,
    onTertiary = Navy900,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ColorErrorDark,
    onError = DarkBackground,
    errorContainer = ColorErrorContainerDark,
    onErrorContainer = ColorErrorDark
)

val PayAlarmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PayAlarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PayAlarmTypography,
        shapes = PayAlarmShapes,
        content = content
    )
}
