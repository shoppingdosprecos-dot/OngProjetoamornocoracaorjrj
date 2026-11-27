package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = HeartCoralDark,
    onPrimary = OnHeartCoralDark,
    primaryContainer = HeartCrimsonContainerDark,
    onPrimaryContainer = OnHeartCrimsonContainerDark,
    secondary = CareTealDark,
    onSecondary = OnCareTealDark,
    secondaryContainer = CareTealContainerDark,
    onSecondaryContainer = OnCareTealContainerDark,
    tertiary = HopeAmberDark,
    onTertiary = OnHopeAmberDark,
    tertiaryContainer = HopeAmberContainerDark,
    onTertiaryContainer = OnHopeAmberContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = Color(0xFF281D1F),
    surfaceContainer = Color(0xFF2F2325),
    surfaceContainerHigh = Color(0xFF3A2C2E),
    outline = DarkOutline,
    outlineVariant = Color(0xFF523E41),
)

private val LightColorScheme = lightColorScheme(
    primary = HeartCrimson,
    onPrimary = OnHeartCrimson,
    primaryContainer = HeartCrimsonContainer,
    onPrimaryContainer = OnHeartCrimsonContainer,
    secondary = CareTeal,
    onSecondary = OnCareTeal,
    secondaryContainer = CareTealContainer,
    onSecondaryContainer = OnCareTealContainer,
    tertiary = HopeAmber,
    onTertiary = OnHopeAmber,
    tertiaryContainer = HopeAmberContainer,
    onTertiaryContainer = OnHopeAmberContainer,
    background = WarmIvory,
    onBackground = DeepCharcoal,
    surface = Color.White,
    onSurface = DeepCharcoal,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedCharcoal,
    surfaceContainerLow = Color(0xFFFFF4F2),
    surfaceContainer = Color(0xFFFDECEE),
    surfaceContainerHigh = Color(0xFFF9E2E5),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorRed,
    errorContainer = ErrorContainerLight,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AmorNoCoracaoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    largeTextMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = buildAppTypography(largeTextMode = largeTextMode)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = AppShapes,
        content = content,
    )
}
