package com.example.engine

/**
 * Temporary automated continuity controller.
 * Invoked ONLY when:
 * 1) A player's 60-second move timer expires or they disconnect temporarily.
 * 2) Local offline training seats take turns when no remote multiplayer server is connected.
 *
 * Strategy: preserves Okey wildcards, pairs, and run/set potential while discarding
 * the lowest-synergy tile.
 */
object AutoPlayController {

    fun executeFullTurn(
        initialState: TableState,
        seat: SeatPosition,
        nowMillis: Long = System.currentTimeMillis()
    ): TableState {
        var state = initialState
        if (state.activeSeat != seat) return state

        // Step 1: Draw from deck if in DRAW phase
        if (state.turnPhase == TurnPhase.DRAW) {
            state = FullCezaliEngine.drawFromDeck(state, seat)
            if (state.turnPhase != TurnPhase.PLAY_OR_DISCARD) return state
        }

        // Step 2: Check if player can open cleanly or lay off playable tiles
        val suggestion = FullCezaliEngine.computeAssistedSuggestion(state, seat)
        val currentSeat = state.seats[seat] ?: return state

        if (!currentSeat.hasOpened) {
            when {
                suggestion.canOpenSeries -> {
                    state = FullCezaliEngine.attemptOpenMelds(
                        state = state,
                        seat = seat,
                        proposal = OpeningProposal(groups = suggestion.seriesGroups, asPairs = false),
                        nowMillis = nowMillis
                    )
                }
                suggestion.canOpenPairs -> {
                    state = FullCezaliEngine.attemptOpenMelds(
                        state = state,
                        seat = seat,
                        proposal = OpeningProposal(groups = suggestion.pairGroups, asPairs = true),
                        nowMillis = nowMillis
                    )
                }
            }
        } else {
            // Try laying down extra valid groups if style is SERIES
            if (currentSeat.openingStyle == OpeningStyle.SERIES && suggestion.seriesGroups.isNotEmpty()) {
                val totalToUse = suggestion.seriesGroups.flatten().size
                if (currentSeat.hand.size - totalToUse >= 1) {
                    state = FullCezaliEngine.attemptOpenMelds(
                        state = state,
                        seat = seat,
                        proposal = OpeningProposal(groups = suggestion.seriesGroups, asPairs = false),
                        nowMillis = nowMillis
                    )
                }
            }
            // Lay off playable tiles onto existing table melds
            var madeProgress = true
            while (madeProgress) {
                madeProgress = false
                val updatedPlayer = state.seats[seat] ?: break
                if (updatedPlayer.hand.size <= 1) break
                for (tile in updatedPlayer.hand) {
                    val targetMeld = state.tableMelds.firstOrNull {
                        FullCezaliEngine.canLayOffTileToMeld(state, tile, it)
                    }
                    if (targetMeld != null) {
                        val next = FullCezaliEngine.layOffTile(state, seat, tile.id, targetMeld.id, nowMillis)
                        if (next != state) {
                            state = next
                            madeProgress = true
                            break
                        }
                    }
                }
            }
        }

        // Step 3: Choose lowest-synergy tile to discard while protecting Okey, pairs, and near-runs
        val finalPlayer = state.seats[seat] ?: return state
        val discardCandidate = chooseBestDiscard(finalPlayer.hand, state.okeyNumber, state.okeyColor)
            ?: return state

        return FullCezaliEngine.discardTile(state, seat, discardCandidate.id, nowMillis)
    }

    fun chooseBestDiscard(hand: List<Tile>, okeyNumber: Int, okeyColor: TileColor): Tile? {
        if (hand.isEmpty()) return null
        if (hand.size == 1) return hand.first()

        return hand.minByOrNull { candidate ->
            synergyScore(candidate, hand, okeyNumber, okeyColor)
        }
    }

    private fun synergyScore(
        tile: Tile,
        hand: List<Tile>,
        okeyNumber: Int,
        okeyColor: TileColor
    ): Int {
        // Never discard Okey wildcard if another tile exists
        if (tile.isWildOkey(okeyNumber, okeyColor)) return 10_000

        val num = tile.effectiveNumber(okeyNumber)
        val col = tile.effectiveColor(okeyColor)
        val others = hand.filterNot { it.id == tile.id }

        var score = 0
        // Exact pair protection
        if (others.any { !it.isWildOkey(okeyNumber, okeyColor) && it.effectiveNumber(okeyNumber) == num && it.effectiveColor(okeyColor) == col }) {
            score += 45
        }
        // Adjacent same-color run protection
        val sameColorNums = others.filter { !it.isWildOkey(okeyNumber, okeyColor) && it.effectiveColor(okeyColor) == col }
            .map { it.effectiveNumber(okeyNumber) }
            .toSet()
        if ((num - 1) in sameColorNums) score += 35
        if ((num + 1) in sameColorNums) score += 35
        if ((num - 2) in sameColorNums) score += 15
        if ((num + 2) in sameColorNums) score += 15

        // Same-number different-color set protection
        val sameNumDistinctColors = others.filter {
            !it.isWildOkey(okeyNumber, okeyColor) &&
                it.effectiveNumber(okeyNumber) == num &&
                it.effectiveColor(okeyColor) != col
        }.map { it.effectiveColor(okeyColor) }.toSet().size
        score += sameNumDistinctColors * 30

        // Slightly prefer discarding high isolated numbers to reduce penalty risk if not opened
        score -= num
        return score
    }
}
