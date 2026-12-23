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

private val RailRelayLightColorScheme = lightColorScheme(
    primary = RailwayEmerald,
    onPrimary = Color.White,
    primaryContainer = RailwayEmeraldContainer,
    onPrimaryContainer = RailwayEmeraldOnContainer,
    secondary = SignalAmber,
    onSecondary = Color.White,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmberOnContainer,
    tertiary = SignalVermilion,
    onTertiary = Color.White,
    tertiaryContainer = SignalVermilionContainer,
    onTertiaryContainer = SignalVermilionOnContainer,
    background = TicketIvory,
    onBackground = TicketInk,
    surface = TicketSurfaceWhite,
    onSurface = TicketInk,
    surfaceVariant = TicketSurfaceVariant,
    onSurfaceVariant = TicketInkMuted,
    surfaceContainerLowest = TicketSurfaceWhite,
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = Color(0xFFF2EFE7),
    surfaceContainerHigh = TicketSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE4DFD3),
    outline = TicketOutline,
    outlineVariant = TicketOutlineSubtle
)

private val RailRelayDarkColorScheme = darkColorScheme(
    primary = NightEmeraldPrimary,
    onPrimary = NightEmeraldOnPrimary,
    primaryContainer = NightEmeraldContainer,
    onPrimaryContainer = Color(0xFFB5F0E9),
    secondary = NightAmberSecondary,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = NightAmberContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = NightVermilionTertiary,
    onTertiary = Color(0xFF431407),
    tertiaryContainer = Color(0xFF5C2109),
    onTertiaryContainer = Color(0xFFFFDCC7),
    background = NightExpressBg,
    onBackground = NightExpressInk,
    surface = NightExpressSurface,
    onSurface = NightExpressInk,
    surfaceVariant = NightExpressSurfaceHigh,
    onSurfaceVariant = NightExpressInkMuted,
    surfaceContainerLowest = Color(0xFF0A1110),
    surfaceContainerLow = NightExpressSurface,
    surfaceContainer = NightExpressSurfaceHigh,
    surfaceContainerHigh = Color(0xFF233634),
    surfaceContainerHighest = Color(0xFF2D4340),
    outline = NightExpressOutline,
    outlineVariant = Color(0xFF203230)
)

val RailRelayShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RailRelayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RailRelayDarkColorScheme else RailRelayLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RailRelayTypography,
        shapes = RailRelayShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    RailRelayTheme(darkTheme = darkTheme, content = content)
}
