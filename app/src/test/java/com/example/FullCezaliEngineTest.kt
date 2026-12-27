package com.example

import com.example.data.ChatSafetyFilter
import com.example.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FullCezaliEngineTest {

    private fun tile(id: Int, num: Int, color: TileColor, fake: Boolean = false) =
        Tile(id = id, number = num, color = color, isFakeOkey = fake)

    @Test
    fun `deck has 106 tiles and deals 21 to starter and 20 to others`() {
        val deck = FullCezaliEngine.createDeck()
        assertEquals(106, deck.size)
        assertEquals(2, deck.count { it.isFakeOkey })

        val state = FullCezaliEngine.startNewMatch(
            config = GameConfig(mode = GameMode.TEKLI),
            humanPlayerName = "Test",
            random = Random(42)
        )
        assertEquals(21, state.seats[state.activeSeat]?.hand?.size)
        val others = state.seats.values.filter { it.seat != state.activeSeat }
        assertTrue(others.all { it.hand.size == 20 })
        // 106 - 1 indicator - 21 - 60 = 24
        assertEquals(24, state.deck.size)
    }

    @Test
    fun `tekli katlamali raises threshold by 1 after opening`() {
        val config = GameConfig(mode = GameMode.TEKLI, foldingRule = FoldingRule.KATLAMALI)
        var state = FullCezaliEngine.startNewMatch(config, "Oyuncu", Random(7))
        // Force active seat to BOTTOM with controlled 101-point hand
        val g1 = listOf(tile(1, 10, TileColor.GOLD), tile(2, 11, TileColor.GOLD), tile(3, 12, TileColor.GOLD), tile(4, 13, TileColor.GOLD)) // 46
        val g2 = listOf(tile(5, 11, TileColor.CRIMSON), tile(6, 12, TileColor.CRIMSON), tile(7, 13, TileColor.CRIMSON)) // 36
        val g3 = listOf(tile(8, 6, TileColor.SAPPHIRE), tile(9, 7, TileColor.SAPPHIRE), tile(10, 8, TileColor.SAPPHIRE)) // 21 => total 103
        val spare = tile(11, 2, TileColor.EMERALD)

        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = seats[SeatPosition.BOTTOM]!!.copy(hand = g1 + g2 + g3 + spare)
        state = state.copy(
            seats = seats,
            activeSeat = SeatPosition.BOTTOM,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            okeyNumber = 1,
            okeyColor = TileColor.EMERALD
        )

        val opened = FullCezaliEngine.attemptOpenMelds(
            state,
            SeatPosition.BOTTOM,
            OpeningProposal(listOf(g1, g2, g3), asPairs = false)
        )
        assertTrue(opened.seats[SeatPosition.BOTTOM]!!.hasOpened)
        assertEquals(103, opened.highestSeriesOverall)
        assertEquals(104, FullCezaliEngine.requiredSeriesThreshold(opened, SeatPosition.LEFT))
    }

    @Test
    fun `esli katlamali allows teammate same threshold while opponent must beat by 1`() {
        val config = GameConfig(mode = GameMode.ESLI, foldingRule = FoldingRule.KATLAMALI)
        var state = FullCezaliEngine.startNewMatch(config, "Oyuncu", Random(9))
        // Simulate Team 0 (BOTTOM) opened 101 and 5 pairs
        state = state.copy(
            teamMaxSeries = mapOf(0 to 101, 1 to 0),
            teamMaxPairs = mapOf(0 to 5, 1 to 0)
        )
        // Teammate TOP (team 0) can still open 101 / 5 pairs
        assertEquals(101, FullCezaliEngine.requiredSeriesThreshold(state, SeatPosition.TOP))
        assertEquals(5, FullCezaliEngine.requiredPairsThreshold(state, SeatPosition.TOP))
        // Opponent LEFT (team 1) must open at least 102 / 6 pairs
        assertEquals(102, FullCezaliEngine.requiredSeriesThreshold(state, SeatPosition.LEFT))
        assertEquals(6, FullCezaliEngine.requiredPairsThreshold(state, SeatPosition.LEFT))
    }

    @Test
    fun `153 opening applies plus 101 penalty to other 3 players in tekli and 0 to opener`() {
        val config = GameConfig(mode = GameMode.TEKLI, foldingRule = FoldingRule.KATLAMALI)
        var state = FullCezaliEngine.startNewMatch(config, "Oyuncu", Random(3))

        val g1 = listOf(tile(1, 10, TileColor.GOLD), tile(2, 11, TileColor.GOLD), tile(3, 12, TileColor.GOLD), tile(4, 13, TileColor.GOLD)) // 46
        val g2 = listOf(tile(5, 10, TileColor.CRIMSON), tile(6, 11, TileColor.CRIMSON), tile(7, 12, TileColor.CRIMSON), tile(8, 13, TileColor.CRIMSON)) // 46
        val g3 = listOf(tile(9, 10, TileColor.SAPPHIRE), tile(10, 11, TileColor.SAPPHIRE), tile(11, 12, TileColor.SAPPHIRE), tile(12, 13, TileColor.SAPPHIRE)) // 46
        val g4 = listOf(tile(13, 5, TileColor.EMERALD), tile(14, 6, TileColor.EMERALD), tile(15, 7, TileColor.EMERALD)) // 18 => total 156!
        val spare = tile(16, 2, TileColor.GOLD)

        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = seats[SeatPosition.BOTTOM]!!.copy(hand = g1 + g2 + g3 + g4 + spare)
        state = state.copy(
            seats = seats,
            activeSeat = SeatPosition.BOTTOM,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            okeyNumber = 1,
            okeyColor = TileColor.EMERALD
        )

        val after = FullCezaliEngine.attemptOpenMelds(
            state,
            SeatPosition.BOTTOM,
            OpeningProposal(listOf(g1, g2, g3, g4), asPairs = false)
        )
        assertEquals(0, after.seats[SeatPosition.BOTTOM]!!.roundPenaltyPoints)
        assertEquals(101, after.seats[SeatPosition.LEFT]!!.roundPenaltyPoints)
        assertEquals(101, after.seats[SeatPosition.TOP]!!.roundPenaltyPoints)
        assertEquals(101, after.seats[SeatPosition.RIGHT]!!.roundPenaltyPoints)
    }

    @Test
    fun `7 pairs opening applies plus 101 penalty to opposing team in esli`() {
        val config = GameConfig(mode = GameMode.ESLI, foldingRule = FoldingRule.KATLAMALI)
        var state = FullCezaliEngine.startNewMatch(config, "Oyuncu", Random(5))

        val pairs = (1..7).map { idx ->
            listOf(
                tile(idx * 2 - 1, idx + 2, TileColor.GOLD),
                tile(idx * 2, idx + 2, TileColor.GOLD)
            )
        }
        val spare = tile(99, 2, TileColor.SAPPHIRE)
        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = seats[SeatPosition.BOTTOM]!!.copy(hand = pairs.flatten() + spare)
        state = state.copy(
            seats = seats,
            activeSeat = SeatPosition.BOTTOM,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            okeyNumber = 1,
            okeyColor = TileColor.EMERALD
        )

        val after = FullCezaliEngine.attemptOpenMelds(
            state,
            SeatPosition.BOTTOM,
            OpeningProposal(pairs, asPairs = true)
        )
        assertEquals(0, after.seats[SeatPosition.BOTTOM]!!.roundPenaltyPoints)
        assertEquals(0, after.seats[SeatPosition.TOP]!!.roundPenaltyPoints)
        assertEquals(101, after.teamSpecialPenalties[1])
    }

    @Test
    fun `invalid opening is rejected, preserves hand, and applies plus 101 penalty`() {
        val config = GameConfig(mode = GameMode.TEKLI, assistMode = AssistMode.YARDIMSIZ)
        var state = FullCezaliEngine.startNewMatch(config, "Oyuncu", Random(11))

        val badGroup = listOf(tile(1, 2, TileColor.GOLD), tile(2, 5, TileColor.CRIMSON), tile(3, 9, TileColor.SAPPHIRE))
        val spare = tile(4, 10, TileColor.EMERALD)
        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = seats[SeatPosition.BOTTOM]!!.copy(hand = badGroup + spare)
        state = state.copy(
            seats = seats,
            activeSeat = SeatPosition.BOTTOM,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            okeyNumber = 1,
            okeyColor = TileColor.EMERALD
        )

        val after = FullCezaliEngine.attemptOpenMelds(
            state,
            SeatPosition.BOTTOM,
            OpeningProposal(listOf(badGroup), asPairs = false)
        )
        assertFalse(after.seats[SeatPosition.BOTTOM]!!.hasOpened)
        assertEquals(4, after.seats[SeatPosition.BOTTOM]!!.hand.size)
        assertEquals(101, after.seats[SeatPosition.BOTTOM]!!.roundPenaltyPoints)
    }

    @Test
    fun `chat safety filter blocks IBAN, bank transfers, and phone numbers`() {
        assertFalse(ChatSafetyFilter.validateMessage("TR33 0006 1005 1978 6457 8413 26 gönder").allowed)
        assertFalse(ChatSafetyFilter.validateMessage("Bana papara ile para gönder").allowed)
        assertFalse(ChatSafetyFilter.validateMessage("0532 123 45 67 ara").allowed)
        assertTrue(ChatSafetyFilter.validateMessage("Tebrikler harika el açtın!").allowed)
    }
}
