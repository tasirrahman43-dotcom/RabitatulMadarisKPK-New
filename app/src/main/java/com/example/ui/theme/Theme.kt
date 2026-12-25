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
    primary = EmeraldDeep,
    onPrimary = AlabasterSurface,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldRich,
    onSecondary = AlabasterSurface,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = TealScholar,
    onTertiary = AlabasterSurface,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = AlabasterSurface,
    onSurface = InkPrimary,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineStone,
    outlineVariant = OutlineSubtle,
    error = UrgentCrimson,
    errorContainer = UrgentContainer,
    onErrorContainer = UrgentCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = NightBackground,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldContainer,
    secondary = GoldLight,
    onSecondary = OnGoldContainer,
    secondaryContainer = GoldRich,
    onSecondaryContainer = GoldContainer,
    tertiary = TealContainer,
    onTertiary = OnTealContainer,
    background = NightBackground,
    onBackground = NightInkPrimary,
    surface = NightSurface,
    onSurface = NightInkPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkSecondary,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    outline = NightOutline,
    outlineVariant = NightSurfaceVariant,
    error = StatusRejectedBg,
    errorContainer = StatusRejectedText,
    onErrorContainer = StatusRejectedBg
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RabitatulMadarisTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isRtlScript: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypographyForScript(isRtlScript = isRtlScript),
        shapes = AppShapes,
        content = content
    )
}
