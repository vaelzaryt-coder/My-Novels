package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkFantasyColorScheme = darkColorScheme(
    primary = RoyalSapphire,
    onPrimary = WarmParchment,
    primaryContainer = RoyalContainer,
    onPrimaryContainer = RoyalGlow,
    secondary = MutedViolet,
    onSecondary = WarmParchment,
    secondaryContainer = BlackOrchid,
    onSecondaryContainer = OrchidMist,
    tertiary = CrimsonEmber,
    onTertiary = WarmParchment,
    tertiaryContainer = CrimsonDeep,
    onTertiaryContainer = CrimsonSoft,
    background = ObsidianVoid,
    onBackground = WarmParchment,
    surface = MidnightNavy,
    onSurface = WarmParchment,
    surfaceVariant = AbyssalSlate,
    onSurfaceVariant = SoftSilver,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = AbyssalSlate,
    surfaceContainerHigh = ElevatedIndigo,
    surfaceContainerHighest = CardHighlight,
    outline = BorderMidnight,
    outlineVariant = ColorBorderSubtle(),
    error = CrimsonEmber,
    onError = WarmParchment,
    errorContainer = CrimsonDeep,
    onErrorContainer = CrimsonSoft
)

private fun ColorBorderSubtle() = BorderMidnight.copy(alpha = 0.55f)

private val ParchmentLightColorScheme = lightColorScheme(
    primary = RoyalCobalt,
    onPrimary = WarmParchment,
    primaryContainer = RoyalGlow.copy(alpha = 0.25f),
    onPrimaryContainer = RoyalCobalt,
    secondary = MutedViolet,
    onSecondary = WarmParchment,
    secondaryContainer = OrchidMist.copy(alpha = 0.35f),
    onSecondaryContainer = BlackOrchid,
    tertiary = CrimsonEmber,
    onTertiary = WarmParchment,
    tertiaryContainer = CrimsonSoft.copy(alpha = 0.25f),
    onTertiaryContainer = CrimsonDeep,
    background = ParchmentPaper,
    onBackground = InkCharcoal,
    surface = ParchmentSurface,
    onSurface = InkCharcoal,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = InkMuted,
    outline = ParchmentBorder,
    outlineVariant = ParchmentBorder.copy(alpha = 0.6f)
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyNovelTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkFantasyColorScheme else ParchmentLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
