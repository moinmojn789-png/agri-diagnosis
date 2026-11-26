package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DiagnosticColors(
    val healthy: Color,
    val healthyBg: Color,
    val low: Color,
    val lowBg: Color,
    val moderate: Color,
    val moderateBg: Color,
    val high: Color,
    val highBg: Color,
    val critical: Color,
    val criticalBg: Color
)

private val LightDiagnosticColors = DiagnosticColors(
    healthy = StatusHealthyLight,
    healthyBg = StatusHealthyBgLight,
    low = StatusLowLight,
    lowBg = StatusLowBgLight,
    moderate = StatusModerateLight,
    moderateBg = StatusModerateBgLight,
    high = StatusHighLight,
    highBg = StatusHighBgLight,
    critical = StatusCriticalLight,
    criticalBg = StatusCriticalBgLight
)

private val DarkDiagnosticColors = DiagnosticColors(
    healthy = StatusHealthyDark,
    healthyBg = StatusHealthyBgDark,
    low = StatusLowDark,
    lowBg = StatusLowBgDark,
    moderate = StatusModerateDark,
    moderateBg = StatusModerateBgDark,
    high = StatusHighDark,
    highBg = StatusHighBgDark,
    critical = StatusCriticalDark,
    criticalBg = StatusCriticalBgDark
)

val LocalDiagnosticColors = staticCompositionLocalOf { LightDiagnosticColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = MintLeafContainer,
    onPrimaryContainer = OnMintLeafContainer,
    secondary = HarvestAmber,
    onSecondary = Color.White,
    secondaryContainer = HarvestAmberContainer,
    onSecondaryContainer = OnHarvestAmberContainer,
    tertiary = BotanicalTeal,
    onTertiary = Color.White,
    tertiaryContainer = BotanicalTealContainer,
    onTertiaryContainer = OnBotanicalTealContainer,
    error = TerracottaBlight,
    onError = Color.White,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer,
    background = LoamCream,
    onBackground = DeepSoilInk,
    surface = CrispSurface,
    onSurface = DeepSoilInk,
    surfaceVariant = SageSurface,
    onSurfaceVariant = MutedMossInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CrispSurface,
    surfaceContainer = WarmParchment,
    surfaceContainerHigh = SageSurface,
    outline = SoftStoneOutline,
    outlineVariant = Color(0xFFDCE3DC)
)

private val DarkColorScheme = darkColorScheme(
    primary = SproutEmerald,
    onPrimary = OnSproutEmerald,
    primaryContainer = DeepPineContainer,
    onPrimaryContainer = MintLeafContainer,
    secondary = SunlitGold,
    onSecondary = OnSunlitGold,
    secondaryContainer = WarmAmberDarkContainer,
    onSecondaryContainer = HarvestAmberContainer,
    tertiary = Color(0xFF7FD5C9),
    onTertiary = Color(0xFF003732),
    tertiaryContainer = Color(0xFF0F4F48),
    onTertiaryContainer = BotanicalTealContainer,
    error = SoftCoralError,
    onError = OnSoftCoralError,
    errorContainer = RustDarkContainer,
    onErrorContainer = TerracottaContainer,
    background = CanopyNight,
    onBackground = CanopyLightInk,
    surface = CanopySurface,
    onSurface = CanopyLightInk,
    surfaceVariant = CanopySurfaceVariant,
    onSurfaceVariant = CanopyMutedInk,
    surfaceContainerLowest = Color(0xFF09100C),
    surfaceContainerLow = CanopySurface,
    surfaceContainer = Color(0xFF19261F),
    surfaceContainerHigh = CanopySurfaceVariant,
    outline = CanopyOutline,
    outlineVariant = Color(0xFF28382F)
)

val AgriShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AgriDiagnoseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val diagnosticColors = if (darkTheme) DarkDiagnosticColors else LightDiagnosticColors

    CompositionLocalProvider(LocalDiagnosticColors provides diagnosticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AgriTypography,
            shapes = AgriShapes,
            content = content
        )
    }
}
