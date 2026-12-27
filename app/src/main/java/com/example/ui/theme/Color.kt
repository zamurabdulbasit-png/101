package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian Black & Brushed Gold Palette
val ObsidianBlack = Color(0xFF09090C)
val ObsidianSurface = Color(0xFF121217)
val ObsidianCard = Color(0xFF191920)
val ObsidianElevated = Color(0xFF22222C)
val ObsidianBorder = Color(0xFF2E2A22)

val RoyalGold = Color(0xFFD4AF37)
val BrightGold = Color(0xFFF3D574)
val DeepGold = Color(0xFF9E7B1C)
val WarmGoldMuted = Color(0xFF7B6328)
val ChampagneWhite = Color(0xFFF6F1E3)
val MutedSand = Color(0xFFA99F8C)

val PenaltyCrimson = Color(0xFFE04848)
val SuccessEmerald = Color(0xFF2DC97E)
val TileSapphire = Color(0xFF4BA3FF)
val TileCrimson = Color(0xFFFF5A5F)
val TileEmerald = Color(0xFF34D399)
val TileGoldInk = Color(0xFFF5C84C)

enum class TableThemeId(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredCompletedGames: Int,
    val feltTop: Color,
    val feltCenter: Color,
    val feltEdge: Color,
    val accentGold: Color,
    val railColor: Color
) {
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        title = "Siyah-Altın (Klasik)",
        subtitle = "Varsayılan lüks siyah kadife ve fırçalanmış altın",
        requiredCompletedGames = 0,
        feltTop = Color(0xFF141418),
        feltCenter = Color(0xFF0D0D11),
        feltEdge = Color(0xFF070709),
        accentGold = RoyalGold,
        railColor = Color(0xFF1D1A14)
    ),
    EMERALD_GOLD(
        id = "emerald_gold",
        title = "Zümrüt-Altın Kulüp",
        subtitle = "500 tamamlanmış oyunda açılır",
        requiredCompletedGames = 500,
        feltTop = Color(0xFF0D261D),
        feltCenter = Color(0xFF081B14),
        feltEdge = Color(0xFF040F0B),
        accentGold = BrightGold,
        railColor = Color(0xFF1B1912)
    ),
    RUBY_OBSIDIAN(
        id = "ruby_obsidian",
        title = "Yakut Obsidyen",
        subtitle = "1.000 tamamlanmış oyunda açılır",
        requiredCompletedGames = 1000,
        feltTop = Color(0xFF281016),
        feltCenter = Color(0xFF1A0A0E),
        feltEdge = Color(0xFF0E0507),
        accentGold = Color(0xFFE9BF5A),
        railColor = Color(0xFF211414)
    ),
    IMPERIAL_MARBLE(
        id = "imperial_marble",
        title = "İmparatorluk Siyah Mermer",
        subtitle = "1.500 tamamlanmış oyunda açılır",
        requiredCompletedGames = 1500,
        feltTop = Color(0xFF1D1B24),
        feltCenter = Color(0xFF121118),
        feltEdge = Color(0xFF08080C),
        accentGold = Color(0xFFFFDE82),
        railColor = Color(0xFF241F16)
    );

    companion object {
        fun fromId(id: String): TableThemeId = entries.firstOrNull { it.id == id } ?: OBSIDIAN_GOLD
    }
}
