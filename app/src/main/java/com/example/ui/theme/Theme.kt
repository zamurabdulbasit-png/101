package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

val LocalTableTheme = staticCompositionLocalOf { TableThemeId.OBSIDIAN_GOLD }

private fun buildLuxuryColorScheme(tableTheme: TableThemeId) = darkColorScheme(
    primary = tableTheme.accentGold,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepGold,
    onPrimaryContainer = ChampagneWhite,
    secondary = BrightGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = ChampagneWhite,
    tertiary = SuccessEmerald,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = ChampagneWhite,
    surface = ObsidianSurface,
    onSurface = ChampagneWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedSand,
    outline = ObsidianBorder,
    outlineVariant = WarmGoldMuted,
    error = PenaltyCrimson,
    onError = ChampagneWhite
)

private val LuxuryShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FullCezaliTheme(
    tableTheme: TableThemeId = TableThemeId.OBSIDIAN_GOLD,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTableTheme provides tableTheme) {
        MaterialTheme(
            colorScheme = buildLuxuryColorScheme(tableTheme),
            typography = Typography,
            shapes = LuxuryShapes,
            content = content
        )
    }
}
