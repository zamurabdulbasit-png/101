package com.example.engine

enum class GameMode(val label: String, val shortLabel: String) {
    TEKLI("Tekli Full Cezalı 101", "Tekli"),
    ESLI("Eşli Full Cezalı 101", "Eşli")
}

enum class FoldingRule(val label: String, val shortLabel: String) {
    KATLAMALI("Katlamalı", "Katlamalı"),
    KATLAMASIZ("Katlamasız", "Katlamasız")
}

enum class AssistMode(val label: String, val shortLabel: String) {
    YARDIMSIZ("Yardımsız (Manuel Sayım)", "Yardımsız"),
    YARDIMLI("Yardımlı (Grup Önerili)", "Yardımlı")
}

enum class TileColor(val label: String) {
    GOLD("Altın"),
    CRIMSON("Kırmızı"),
    SAPPHIRE("Mavi"),
    EMERALD("Zümrüt")
}

data class Tile(
    val id: Int,
    val number: Int, // 1..13, or 0 for Sahte Okey before resolved
    val color: TileColor,
    val isFakeOkey: Boolean = false
) {
    fun effectiveNumber(okeyNumber: Int): Int = if (isFakeOkey) okeyNumber else number
    fun effectiveColor(okeyColor: TileColor): TileColor = if (isFakeOkey) okeyColor else color
    fun isWildOkey(okeyNumber: Int, okeyColor: TileColor): Boolean =
        !isFakeOkey && number == okeyNumber && color == okeyColor
}

enum class MeldType(val label: String) {
    RUN("Seri"),
    SET("Per"),
    PAIR("Çift")
}

data class TableMeld(
    val id: String,
    val ownerSeat: SeatPosition,
    val type: MeldType,
    val tiles: List<Tile>,
    val pointValue: Int
)

/**
 * Clockwise order around a 4-player table:
 * BOTTOM (6 o'clock) -> LEFT (9 o'clock) -> TOP (12 o'clock) -> RIGHT (3 o'clock) -> BOTTOM.
 * In ESLI mode: Team 0 = BOTTOM & TOP; Team 1 = LEFT & RIGHT.
 */
enum class SeatPosition(val displayLabel: String, val teamId: Int) {
    BOTTOM("Alt", 0),
    LEFT("Sol", 1),
    TOP("Üst", 0),
    RIGHT("Sağ", 1);

    fun nextClockwise(): SeatPosition = when (this) {
        BOTTOM -> LEFT
        LEFT -> TOP
        TOP -> RIGHT
        RIGHT -> BOTTOM
    }
}

enum class OpeningStyle {
    NONE,
    SERIES,
    PAIRS
}

data class PlayerSeat(
    val seat: SeatPosition,
    val name: String,
    val isHumanSeat: Boolean,
    val isTemporaryAutoControl: Boolean = false,
    val hand: List<Tile> = emptyList(),
    val hasOpened: Boolean = false,
    val openingStyle: OpeningStyle = OpeningStyle.NONE,
    val roundPenaltyPoints: Int = 0,
    val totalMatchPenalty: Int = 0,
    val roundScores: List<Int> = emptyList(),
    val lastDiscard: Tile? = null
)

enum class TurnPhase {
    DRAW,
    PLAY_OR_DISCARD,
    ROUND_OVER,
    MATCH_OVER
}

enum class SpecialEffectType {
    SPECIAL_153_PENALTY,
    SPECIAL_7_PAIRS_PENALTY,
    INVALID_OPENING_PENALTY,
    VALID_OPENING,
    ROUND_WIN,
    WALKING_CAT_GIFT
}

data class TableEffectBanner(
    val id: Long,
    val type: SpecialEffectType,
    val title: String,
    val subtitle: String
)

data class GameConfig(
    val mode: GameMode = GameMode.TEKLI,
    val foldingRule: FoldingRule = FoldingRule.KATLAMALI,
    val assistMode: AssistMode = AssistMode.YARDIMLI,
    val entryFee: Int = 5_000,
    val totalHands: Int = 7
)

data class OpeningProposal(
    val groups: List<List<Tile>>,
    val asPairs: Boolean
)

data class AssistedSuggestion(
    val seriesGroups: List<List<Tile>>,
    val seriesTotalPoints: Int,
    val canOpenSeries: Boolean,
    val pairGroups: List<List<Tile>>,
    val canOpenPairs: Boolean,
    val playableLayoffTileIds: Set<Int>
)

data class TableState(
    val config: GameConfig = GameConfig(),
    val currentHand: Int = 1,
    val indicatorTile: Tile? = null,
    val okeyNumber: Int = 1,
    val okeyColor: TileColor = TileColor.GOLD,
    val deck: List<Tile> = emptyList(),
    val discardPile: List<Tile> = emptyList(),
    val seats: Map<SeatPosition, PlayerSeat> = emptyMap(),
    val tableMelds: List<TableMeld> = emptyList(),
    val activeSeat: SeatPosition = SeatPosition.BOTTOM,
    val turnPhase: TurnPhase = TurnPhase.DRAW,
    val turnSecondsRemaining: Int = 60,
    val highestSeriesOverall: Int = 0,
    val highestPairsOverall: Int = 0,
    val teamMaxSeries: Map<Int, Int> = mapOf(0 to 0, 1 to 0),
    val teamMaxPairs: Map<Int, Int> = mapOf(0 to 0, 1 to 0),
    val teamSpecialPenalties: Map<Int, Int> = mapOf(0 to 0, 1 to 0),
    val lastEffect: TableEffectBanner? = null,
    val eventLog: List<String> = emptyList(),
    val matchWinnerSummary: String? = null,
    val humanWonMatch: Boolean = false
) {
    val humanSeat: PlayerSeat? get() = seats[SeatPosition.BOTTOM]
}
