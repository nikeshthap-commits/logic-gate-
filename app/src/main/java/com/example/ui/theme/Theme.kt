package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LogicColors(
    val isDark: Boolean,
    val canvasBackground: Color,
    val gridDot: Color,
    val signalHigh: Color,
    val signalHighGlow: Color,
    val signalLow: Color,
    val signalClock: Color,
    val signalError: Color,
    val gateBody: Color,
    val gateStroke: Color,
    val selectedStroke: Color
)

val LocalLogicColors = staticCompositionLocalOf {
    LogicColors(
        isDark = true,
        canvasBackground = DarkBackground,
        gridDot = DarkGridDot,
        signalHigh = SignalHighDark,
        signalHighGlow = SignalHighGlowDark,
        signalLow = SignalLowDark,
        signalClock = SignalClockDark,
        signalError = SignalErrorDark,
        gateBody = DarkSurfaceVariant,
        gateStroke = DarkOnSurface,
        selectedStroke = DarkPrimary
    )
}

private val GateLabDarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkBorder,
    outlineVariant = DarkBorder.copy(alpha = 0.6f),
    error = SignalErrorDark,
    onError = Color(0xFF280000)
)

private val GateLabLightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.6f),
    error = SignalErrorLight,
    onError = Color.White
)

private val GateLabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GateLabTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GateLabDarkScheme else GateLabLightScheme
    val logicColors = if (darkTheme) {
        LogicColors(
            isDark = true,
            canvasBackground = DarkBackground,
            gridDot = DarkGridDot,
            signalHigh = SignalHighDark,
            signalHighGlow = SignalHighGlowDark,
            signalLow = SignalLowDark,
            signalClock = SignalClockDark,
            signalError = SignalErrorDark,
            gateBody = DarkSurfaceVariant,
            gateStroke = DarkOnSurface,
            selectedStroke = DarkPrimary
        )
    } else {
        LogicColors(
            isDark = false,
            canvasBackground = LightBackground,
            gridDot = LightGridDot,
            signalHigh = SignalHighLight,
            signalHighGlow = SignalHighGlowLight,
            signalLow = SignalLowLight,
            signalClock = SignalClockLight,
            signalError = SignalErrorLight,
            gateBody = LightSurface,
            gateStroke = LightOnSurface,
            selectedStroke = LightPrimary
        )
    }

    CompositionLocalProvider(LocalLogicColors provides logicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GateLabTypography,
            shapes = GateLabShapes,
            content = content
        )
    }
}
