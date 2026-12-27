package com.example.engine

import kotlin.random.Random

/**
 * Centralized, deterministic game rules engine for FULL CEZALI 101.
 * Strictly enforces:
 * - Only Tekli and Eşli Full Cezalı 101
 * - 7-hand match, 60s move timer, clockwise turn order
 * - Katlamalı / Katlamasız thresholds (separate Tekli vs Eşli logic)
 * - 153+ and 7+ pairs special +101 penalties to opponents/opposing team
 * - Invalid series/pair opening rejection + immediate +101 penalty (both Yardımlı and Yardımsız)
 * - Laying off (işlek taş) onto existing table melds
 */
object FullCezaliEngine {

    const val TURN_DURATION_SECONDS = 60
    const val BASE_SERIES_THRESHOLD = 101
    const val BASE_PAIRS_THRESHOLD = 5
    const val SPECIAL_SERIES_THRESHOLD = 153
    const val SPECIAL_PAIRS_THRESHOLD = 7
    const val PENALTY_POINTS = 101
    const val UNOPENED_HAND_PENALTY = 202

    fun createDeck(): List<Tile> {
        val tiles = mutableListOf<Tile>()
        var nextId = 1
        repeat(2) {
            for (color in TileColor.entries) {
                for (num in 1..13) {
                    tiles += Tile(id = nextId++, number = num, color = color, isFakeOkey = false)
                }
            }
        }
        // Two Sahte Okey (Fake Joker) tiles
        tiles += Tile(id = nextId++, number = 0, color = TileColor.GOLD, isFakeOkey = true)
        tiles += Tile(id = nextId++, number = 0, color = TileColor.GOLD, isFakeOkey = true)
        return tiles
    }

    fun startNewMatch(
        config: GameConfig,
        humanPlayerName: String,
        random: Random = Random.Default
    ): TableState {
        val initialSeats = mapOf(
            SeatPosition.BOTTOM to PlayerSeat(SeatPosition.BOTTOM, humanPlayerName, isHumanSeat = true),
            SeatPosition.LEFT to PlayerSeat(SeatPosition.LEFT, "Masa Koltuğu 2 (Geçici)", isHumanSeat = false, isTemporaryAutoControl = true),
            SeatPosition.TOP to PlayerSeat(
                SeatPosition.TOP,
                if (config.mode == GameMode.ESLI) "Eş Koltuk (Geçici)" else "Masa Koltuğu 3 (Geçici)",
                isHumanSeat = false,
                isTemporaryAutoControl = true
            ),
            SeatPosition.RIGHT to PlayerSeat(SeatPosition.RIGHT, "Masa Koltuğu 4 (Geçici)", isHumanSeat = false, isTemporaryAutoControl = true)
        )
        return dealHand(
            baseState = TableState(config = config, currentHand = 1, seats = initialSeats),
            random = random
        )
    }

    fun dealHand(baseState: TableState, random: Random = Random.Default): TableState {
        val shuffled = createDeck().shuffled(random).toMutableList()
        // Indicator cannot be a fake okey
        val indicatorIndex = shuffled.indexOfFirst { !it.isFakeOkey }
        val indicator = shuffled.removeAt(indicatorIndex)
        val okeyNumber = if (indicator.number == 13) 1 else indicator.number + 1
        val okeyColor = indicator.color

        val starter = SeatPosition.entries[random.nextInt(SeatPosition.entries.size)]
        val updatedSeats = mutableMapOf<SeatPosition, PlayerSeat>()
        for (pos in SeatPosition.entries) {
            val prev = baseState.seats[pos] ?: PlayerSeat(pos, pos.displayLabel, pos == SeatPosition.BOTTOM)
            val count = if (pos == starter) 21 else 20
            val dealt = shuffled.take(count)
            repeat(count) { shuffled.removeAt(0) }
            updatedSeats[pos] = prev.copy(
                hand = sortHandDefault(dealt, okeyNumber, okeyColor),
                hasOpened = false,
                openingStyle = OpeningStyle.NONE,
                roundPenaltyPoints = 0,
                lastDiscard = null
            )
        }

        val starterName = updatedSeats[starter]?.name ?: starter.displayLabel
        val logMsg = "El ${baseState.currentHand}/${baseState.config.totalHands} başladı. Başlayan: $starterName. Okey: ${okeyColor.label} $okeyNumber"

        return baseState.copy(
            indicatorTile = indicator,
            okeyNumber = okeyNumber,
            okeyColor = okeyColor,
            deck = shuffled,
            discardPile = emptyList(),
            seats = updatedSeats,
            tableMelds = emptyList(),
            activeSeat = starter,
            turnPhase = TurnPhase.PLAY_OR_DISCARD, // Starter has 21 tiles
            turnSecondsRemaining = TURN_DURATION_SECONDS,
            highestSeriesOverall = 0,
            highestPairsOverall = 0,
            teamMaxSeries = mapOf(0 to 0, 1 to 0),
            teamMaxPairs = mapOf(0 to 0, 1 to 0),
            teamSpecialPenalties = mapOf(0 to 0, 1 to 0),
            lastEffect = null,
            eventLog = (listOf(logMsg) + baseState.eventLog).take(30)
        )
    }

    fun sortHandDefault(hand: List<Tile>, okeyNumber: Int, okeyColor: TileColor): List<Tile> =
        hand.sortedWith(
            compareBy<Tile>(
                { it.isWildOkey(okeyNumber, okeyColor) },
                { it.effectiveColor(okeyColor).ordinal },
                { it.effectiveNumber(okeyNumber) },
                { it.id }
            )
        )

    fun requiredSeriesThreshold(state: TableState, seat: SeatPosition): Int {
        if (state.config.foldingRule == FoldingRule.KATLAMASIZ) return BASE_SERIES_THRESHOLD
        return when (state.config.mode) {
            GameMode.TEKLI -> {
                if (state.highestSeriesOverall >= BASE_SERIES_THRESHOLD) {
                    state.highestSeriesOverall + 1
                } else {
                    BASE_SERIES_THRESHOLD
                }
            }
            GameMode.ESLI -> {
                val oppTeam = if (seat.teamId == 0) 1 else 0
                val oppMax = state.teamMaxSeries[oppTeam] ?: 0
                if (oppMax >= BASE_SERIES_THRESHOLD) oppMax + 1 else BASE_SERIES_THRESHOLD
            }
        }
    }

    fun requiredPairsThreshold(state: TableState, seat: SeatPosition): Int {
        if (state.config.foldingRule == FoldingRule.KATLAMASIZ) return BASE_PAIRS_THRESHOLD
        return when (state.config.mode) {
            GameMode.TEKLI -> {
                if (state.highestPairsOverall >= BASE_PAIRS_THRESHOLD) {
                    state.highestPairsOverall + 1
                } else {
                    BASE_PAIRS_THRESHOLD
                }
            }
            GameMode.ESLI -> {
                val oppTeam = if (seat.teamId == 0) 1 else 0
                val oppMax = state.teamMaxPairs[oppTeam] ?: 0
                if (oppMax >= BASE_PAIRS_THRESHOLD) oppMax + 1 else BASE_PAIRS_THRESHOLD
            }
        }
    }

    fun drawFromDeck(state: TableState, seat: SeatPosition): TableState {
        if (state.activeSeat != seat || state.turnPhase != TurnPhase.DRAW) return state
        if (state.deck.isEmpty()) {
            return finishRound(state, finisher = null, finishedWithOkey = false)
        }
        val drawn = state.deck.first()
        val remainingDeck = state.deck.drop(1)
        val player = state.seats[seat] ?: return state
        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(hand = player.hand + drawn)
        return state.copy(
            deck = remainingDeck,
            seats = updatedSeats,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            eventLog = prependLog("${player.name} ortadan taş çekti.", state.eventLog)
        )
    }

    fun drawFromDiscard(state: TableState, seat: SeatPosition): TableState {
        if (state.activeSeat != seat || state.turnPhase != TurnPhase.DRAW) return state
        val topDiscard = state.discardPile.lastOrNull() ?: return state
        val player = state.seats[seat] ?: return state
        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(hand = player.hand + topDiscard)
        return state.copy(
            discardPile = state.discardPile.dropLast(1),
            seats = updatedSeats,
            turnPhase = TurnPhase.PLAY_OR_DISCARD,
            eventLog = prependLog("${player.name} yandan ${topDiscard.color.label} ${if (topDiscard.isFakeOkey) "Sahte Okey" else topDiscard.number} aldı.", state.eventLog)
        )
    }

    /**
     * Validates a single series group (RUN or SET). Returns (MeldType, pointValue) or null if invalid.
     */
    fun validateSeriesGroup(
        tiles: List<Tile>,
        okeyNumber: Int,
        okeyColor: TileColor
    ): Pair<MeldType, Int>? {
        if (tiles.size < 3) return null
        val wilds = tiles.filter { it.isWildOkey(okeyNumber, okeyColor) }
        val normals = tiles.filterNot { it.isWildOkey(okeyNumber, okeyColor) }
        if (normals.isEmpty()) return null

        // Check SET (Per): 3 or 4 tiles, same number, distinct colors
        if (tiles.size in 3..4) {
            val targetNum = normals.first().effectiveNumber(okeyNumber)
            val allSameNum = normals.all { it.effectiveNumber(okeyNumber) == targetNum }
            val distinctColors = normals.map { it.effectiveColor(okeyColor) }.toSet()
            if (allSameNum && distinctColors.size == normals.size) {
                return MeldType.SET to (targetNum * tiles.size)
            }
        }

        // Check RUN (Seri): 3..13 tiles, same color, strictly consecutive 1..13
        if (tiles.size <= 13) {
            val targetColor = normals.first().effectiveColor(okeyColor)
            val allSameColor = normals.all { it.effectiveColor(okeyColor) == targetColor }
            val numbers = normals.map { it.effectiveNumber(okeyNumber) }.sorted()
            val allDistinctNumbers = numbers.toSet().size == numbers.size
            if (allSameColor && allDistinctNumbers) {
                val minNum = numbers.first()
                val maxNum = numbers.last()
                val internalGaps = (maxNum - minNum + 1) - numbers.size
                if (internalGaps <= wilds.size) {
                    val extraWilds = wilds.size - internalGaps
                    // Prefer extending high (up to 13) to maximize point value for player, then low (down to 1)
                    var high = maxNum
                    var low = minNum
                    var remaining = extraWilds
                    while (remaining > 0 && high < 13) {
                        high++
                        remaining--
                    }
                    while (remaining > 0 && low > 1) {
                        low--
                        remaining--
                    }
                    if (remaining == 0 && (high - low + 1) == tiles.size) {
                        val sum = (low..high).sum()
                        return MeldType.RUN to sum
                    }
                }
            }
        }
        return null
    }

    /**
     * Validates a single pair (2 identical tiles, or 1 tile + Okey wildcard).
     */
    fun validatePair(
        tiles: List<Tile>,
        okeyNumber: Int,
        okeyColor: TileColor
    ): Int? {
        if (tiles.size != 2) return null
        val t1 = tiles[0]
        val t2 = tiles[1]
        val w1 = t1.isWildOkey(okeyNumber, okeyColor)
        val w2 = t2.isWildOkey(okeyNumber, okeyColor)
        return when {
            w1 && w2 -> okeyNumber * 2
            w1 -> t2.effectiveNumber(okeyNumber) * 2
            w2 -> t1.effectiveNumber(okeyNumber) * 2
            t1.effectiveNumber(okeyNumber) == t2.effectiveNumber(okeyNumber) &&
                t1.effectiveColor(okeyColor) == t2.effectiveColor(okeyColor) ->
                t1.effectiveNumber(okeyNumber) * 2
            else -> null
        }
    }

    /**
     * Attempts to open (seri or çift) or lay down additional valid groups if already opened.
     * STRICT RULE: Any invalid opening attempt is rejected AND adds +101 penalty to the player,
     * keeping their tiles in hand so they can retry.
     */
    fun attemptOpenMelds(
        state: TableState,
        seat: SeatPosition,
        proposal: OpeningProposal,
        nowMillis: Long = System.currentTimeMillis()
    ): TableState {
        if (state.activeSeat != seat || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) return state
        val player = state.seats[seat] ?: return state

        val allProposedIds = proposal.groups.flatten().map { it.id }
        val handIds = player.hand.map { it.id }.toSet()
        if (proposal.groups.isEmpty() || allProposedIds.toSet().size != allProposedIds.size || !allProposedIds.all { it in handIds }) {
            return applyInvalidOpeningPenalty(state, seat, "Geçersiz taş seçimi (+101 ceza)", nowMillis)
        }

        // Player must keep at least 1 tile to discard unless finishing? Actually in 101 if 0 tiles remain they can't discard,
        // wait: in Okey 101 you MUST leave at least 1 tile to discard on your turn (or 0 tiles doesn't happen because you discard last tile to finish).
        val remainingCount = player.hand.size - allProposedIds.size
        if (remainingCount < 1) {
            return applyInvalidOpeningPenalty(state, seat, "El bitirmek için atılacak en az 1 taş kalmalı (+101 ceza)", nowMillis)
        }

        val newMelds = mutableListOf<TableMeld>()
        var totalPoints = 0

        if (proposal.asPairs) {
            if (player.hasOpened && player.openingStyle != OpeningStyle.PAIRS) {
                return applyInvalidOpeningPenalty(state, seat, "Seri açan oyuncu çift açamaz (+101 ceza)", nowMillis)
            }
            for ((idx, grp) in proposal.groups.withIndex()) {
                val pts = validatePair(grp, state.okeyNumber, state.okeyColor)
                    ?: return applyInvalidOpeningPenalty(state, seat, "Hatalı çift grubu! Açılış reddedildi (+101 ceza)", nowMillis)
                totalPoints += pts
                newMelds += TableMeld(
                    id = "${seat.name}_P_${nowMillis}_$idx",
                    ownerSeat = seat,
                    type = MeldType.PAIR,
                    tiles = grp,
                    pointValue = pts
                )
            }
            if (!player.hasOpened) {
                val reqPairs = requiredPairsThreshold(state, seat)
                if (proposal.groups.size < reqPairs) {
                    return applyInvalidOpeningPenalty(
                        state,
                        seat,
                        "Yetersiz çift: ${proposal.groups.size} çift açıldı, en az $reqPairs çift gerekli (+101 ceza)",
                        nowMillis
                    )
                }
            }
        } else {
            if (player.hasOpened && player.openingStyle != OpeningStyle.SERIES) {
                return applyInvalidOpeningPenalty(state, seat, "Çift açan oyuncu seri açamaz (+101 ceza)", nowMillis)
            }
            for ((idx, grp) in proposal.groups.withIndex()) {
                val valid = validateSeriesGroup(grp, state.okeyNumber, state.okeyColor)
                    ?: return applyInvalidOpeningPenalty(state, seat, "Hatalı seri/per grubu! Açılış reddedildi (+101 ceza)", nowMillis)
                val (meldType, pts) = valid
                val orderedTiles = orderMeldTiles(grp, meldType, state.okeyNumber, state.okeyColor)
                totalPoints += pts
                newMelds += TableMeld(
                    id = "${seat.name}_S_${nowMillis}_$idx",
                    ownerSeat = seat,
                    type = meldType,
                    tiles = orderedTiles,
                    pointValue = pts
                )
            }
            if (!player.hasOpened) {
                val reqSeries = requiredSeriesThreshold(state, seat)
                if (totalPoints < reqSeries) {
                    return applyInvalidOpeningPenalty(
                        state,
                        seat,
                        "Yetersiz puan: $totalPoints puan, en az $reqSeries gerekli (+101 ceza)",
                        nowMillis
                    )
                }
            }
        }

        // Valid opening / additional meld!
        val isFirstOpening = !player.hasOpened
        val removeIds = allProposedIds.toSet()
        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(
            hand = player.hand.filterNot { it.id in removeIds },
            hasOpened = true,
            openingStyle = if (proposal.asPairs) OpeningStyle.PAIRS else OpeningStyle.SERIES
        )

        var newHighestSeries = state.highestSeriesOverall
        var newHighestPairs = state.highestPairsOverall
        val newTeamMaxSeries = state.teamMaxSeries.toMutableMap()
        val newTeamMaxPairs = state.teamMaxPairs.toMutableMap()
        val newTeamPenalties = state.teamSpecialPenalties.toMutableMap()
        var effectBanner: TableEffectBanner
        val logEntries = mutableListOf<String>()

        if (isFirstOpening) {
            if (proposal.asPairs) {
                val pairCount = proposal.groups.size
                if (pairCount > newHighestPairs) newHighestPairs = pairCount
                val curTeamMax = newTeamMaxPairs[seat.teamId] ?: 0
                if (pairCount > curTeamMax) newTeamMaxPairs[seat.teamId] = pairCount

                if (pairCount >= SPECIAL_PAIRS_THRESHOLD) {
                    applySpecial101Penalty(state.config.mode, seat, updatedSeats, newTeamPenalties)
                    effectBanner = TableEffectBanner(
                        id = nowMillis,
                        type = SpecialEffectType.SPECIAL_7_PAIRS_PENALTY,
                        title = "7 ÇİFT ÖZEL CEZA! +101",
                        subtitle = if (state.config.mode == GameMode.TEKLI) {
                            "${player.name} $pairCount çift açtı! Diğer 3 oyuncuya +101 ceza!"
                        } else {
                            "${player.name} $pairCount çift açtı! Karşı takıma +101 ceza!"
                        }
                    )
                    logEntries += effectBanner.subtitle
                } else {
                    effectBanner = TableEffectBanner(
                        id = nowMillis,
                        type = SpecialEffectType.VALID_OPENING,
                        title = "${player.name} $pairCount ÇİFT AÇTI",
                        subtitle = "Katlama şartı güncellendi"
                    )
                    logEntries += "${player.name} $pairCount çift açtı."
                }
            } else {
                if (totalPoints > newHighestSeries) newHighestSeries = totalPoints
                val curTeamMax = newTeamMaxSeries[seat.teamId] ?: 0
                if (totalPoints > curTeamMax) newTeamMaxSeries[seat.teamId] = totalPoints

                if (totalPoints >= SPECIAL_SERIES_THRESHOLD) {
                    applySpecial101Penalty(state.config.mode, seat, updatedSeats, newTeamPenalties)
                    effectBanner = TableEffectBanner(
                        id = nowMillis,
                        type = SpecialEffectType.SPECIAL_153_PENALTY,
                        title = "153 ÖZEL CEZA! +101",
                        subtitle = if (state.config.mode == GameMode.TEKLI) {
                            "${player.name} $totalPoints ile açtı! Diğer 3 oyuncuya +101 ceza!"
                        } else {
                            "${player.name} $totalPoints ile açtı! Karşı takıma +101 ceza!"
                        }
                    )
                    logEntries += effectBanner.subtitle
                } else {
                    effectBanner = TableEffectBanner(
                        id = nowMillis,
                        type = SpecialEffectType.VALID_OPENING,
                        title = "${player.name} $totalPoints PUAN AÇTI",
                        subtitle = if (state.config.foldingRule == FoldingRule.KATLAMALI) "Sonraki açılış katlanacak" else "Masa açılışı onaylandı"
                    )
                    logEntries += "${player.name} $totalPoints puan ile el açtı."
                }
            }
        } else {
            val label = if (proposal.asPairs) "${proposal.groups.size} çift" else "$totalPoints puanlık seri"
            effectBanner = TableEffectBanner(
                id = nowMillis,
                type = SpecialEffectType.VALID_OPENING,
                title = "${player.name} Ek Grup İndirdi",
                subtitle = label
            )
            logEntries += "${player.name} masaya ek $label indirdi."
        }

        return state.copy(
            seats = updatedSeats,
            tableMelds = state.tableMelds + newMelds,
            highestSeriesOverall = newHighestSeries,
            highestPairsOverall = newHighestPairs,
            teamMaxSeries = newTeamMaxSeries,
            teamMaxPairs = newTeamMaxPairs,
            teamSpecialPenalties = newTeamPenalties,
            lastEffect = effectBanner,
            eventLog = (logEntries + state.eventLog).take(30)
        )
    }

    private fun applySpecial101Penalty(
        mode: GameMode,
        openerSeat: SeatPosition,
        seats: MutableMap<SeatPosition, PlayerSeat>,
        teamPenalties: MutableMap<Int, Int>
    ) {
        when (mode) {
            GameMode.TEKLI -> {
                for (pos in SeatPosition.entries) {
                    if (pos != openerSeat) {
                        val target = seats[pos] ?: continue
                        seats[pos] = target.copy(roundPenaltyPoints = target.roundPenaltyPoints + PENALTY_POINTS)
                    }
                }
            }
            GameMode.ESLI -> {
                val oppTeam = if (openerSeat.teamId == 0) 1 else 0
                teamPenalties[oppTeam] = (teamPenalties[oppTeam] ?: 0) + PENALTY_POINTS
                // Reflect +101 cleanly on opposing team ledger (assign to primary opposing seat for clear scorecard sum)
                val primaryOppSeat = SeatPosition.entries.first { it.teamId == oppTeam }
                val target = seats[primaryOppSeat]
                if (target != null) {
                    seats[primaryOppSeat] = target.copy(roundPenaltyPoints = target.roundPenaltyPoints + PENALTY_POINTS)
                }
            }
        }
    }

    private fun applyInvalidOpeningPenalty(
        state: TableState,
        seat: SeatPosition,
        reason: String,
        nowMillis: Long
    ): TableState {
        val player = state.seats[seat] ?: return state
        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(roundPenaltyPoints = player.roundPenaltyPoints + PENALTY_POINTS)
        return state.copy(
            seats = updatedSeats,
            lastEffect = TableEffectBanner(
                id = nowMillis,
                type = SpecialEffectType.INVALID_OPENING_PENALTY,
                title = "HATALI AÇILIŞ! +101 CEZA",
                subtitle = reason
            ),
            eventLog = prependLog("${player.name}: $reason", state.eventLog)
        )
    }

    /**
     * Lays off (işler) a single tile from an opened player's hand onto an existing RUN or SET on the table.
     */
    fun layOffTile(
        state: TableState,
        seat: SeatPosition,
        tileId: Int,
        targetMeldId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): TableState {
        if (state.activeSeat != seat || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) return state
        val player = state.seats[seat] ?: return state
        if (!player.hasOpened) return state
        if (player.hand.size <= 1) return state // Must leave 1 tile to discard

        val tile = player.hand.firstOrNull { it.id == tileId } ?: return state
        val meldIndex = state.tableMelds.indexOfFirst { it.id == targetMeldId }
        if (meldIndex == -1) return state
        val meld = state.tableMelds[meldIndex]
        if (meld.type == MeldType.PAIR) return state // Cannot lay off single tiles onto pairs

        val candidateTiles = meld.tiles + tile
        val valid = validateSeriesGroup(candidateTiles, state.okeyNumber, state.okeyColor) ?: return state
        val (newType, newPoints) = valid
        if (newType != meld.type) return state

        val ordered = orderMeldTiles(candidateTiles, newType, state.okeyNumber, state.okeyColor)
        val updatedMelds = state.tableMelds.toMutableList()
        updatedMelds[meldIndex] = meld.copy(tiles = ordered, pointValue = newPoints)

        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(hand = player.hand.filterNot { it.id == tileId })

        return state.copy(
            seats = updatedSeats,
            tableMelds = updatedMelds,
            lastEffect = TableEffectBanner(
                id = nowMillis,
                type = SpecialEffectType.VALID_OPENING,
                title = "İŞLEK TAŞ İŞLENDİ",
                subtitle = "${player.name} ${tile.color.label} ${if (tile.isFakeOkey) "Sahte Okey" else tile.number} işledi"
            ),
            eventLog = prependLog("${player.name} işlek taş işledi.", state.eventLog)
        )
    }

    fun canLayOffTileToMeld(state: TableState, tile: Tile, meld: TableMeld): Boolean {
        if (meld.type == MeldType.PAIR) return false
        val valid = validateSeriesGroup(meld.tiles + tile, state.okeyNumber, state.okeyColor) ?: return false
        return valid.first == meld.type
    }

    fun discardTile(
        state: TableState,
        seat: SeatPosition,
        tileId: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): TableState {
        if (state.activeSeat != seat || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) return state
        val player = state.seats[seat] ?: return state
        val tile = player.hand.firstOrNull { it.id == tileId } ?: return state
        val remainingHand = player.hand.filterNot { it.id == tileId }
        val updatedSeats = state.seats.toMutableMap()
        updatedSeats[seat] = player.copy(hand = remainingHand, lastDiscard = tile)
        val newDiscardPile = state.discardPile + tile

        if (remainingHand.isEmpty()) {
            return finishRound(
                state.copy(seats = updatedSeats, discardPile = newDiscardPile),
                finisher = seat,
                finishedWithOkey = tile.isWildOkey(state.okeyNumber, state.okeyColor),
                nowMillis = nowMillis
            )
        }

        val nextSeat = seat.nextClockwise()
        return state.copy(
            seats = updatedSeats,
            discardPile = newDiscardPile,
            activeSeat = nextSeat,
            turnPhase = TurnPhase.DRAW,
            turnSecondsRemaining = TURN_DURATION_SECONDS,
            eventLog = prependLog("${player.name} ${tile.color.label} ${if (tile.isFakeOkey) "Sahte Okey" else tile.number} attı.", state.eventLog)
        )
    }

    private fun finishRound(
        state: TableState,
        finisher: SeatPosition?,
        finishedWithOkey: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): TableState {
        val updatedSeats = mutableMapOf<SeatPosition, PlayerSeat>()
        for (pos in SeatPosition.entries) {
            val seat = state.seats[pos] ?: continue
            val handDelta = when {
                pos == finisher -> if (finishedWithOkey) -202 else -101
                !seat.hasOpened -> UNOPENED_HAND_PENALTY
                else -> {
                    val baseSum = seat.hand.sumOf { tile ->
                        if (tile.isWildOkey(state.okeyNumber, state.okeyColor)) 101
                        else tile.effectiveNumber(state.okeyNumber)
                    }
                    if (seat.openingStyle == OpeningStyle.PAIRS) baseSum * 2 else baseSum
                }
            }
            val totalHandScore = handDelta + seat.roundPenaltyPoints
            updatedSeats[pos] = seat.copy(
                roundScores = seat.roundScores + totalHandScore,
                totalMatchPenalty = seat.totalMatchPenalty + totalHandScore
            )
        }

        val isMatchOver = state.currentHand >= state.config.totalHands
        val finisherLabel = finisher?.let { updatedSeats[it]?.name } ?: "Deste bitti"

        val (winnerSummary, humanWon) = if (isMatchOver) {
            computeMatchWinner(state.config.mode, updatedSeats)
        } else {
            null to false
        }

        return state.copy(
            seats = updatedSeats,
            turnPhase = if (isMatchOver) TurnPhase.MATCH_OVER else TurnPhase.ROUND_OVER,
            lastEffect = TableEffectBanner(
                id = nowMillis,
                type = SpecialEffectType.ROUND_WIN,
                title = if (isMatchOver) "7 EL TAMAMLANDI!" else "EL ${state.currentHand} BİTTİ",
                subtitle = if (isMatchOver) winnerSummary.orEmpty() else "Eli bitiren: $finisherLabel"
            ),
            matchWinnerSummary = winnerSummary,
            humanWonMatch = humanWon,
            eventLog = prependLog("El ${state.currentHand} sona erdi ($finisherLabel).", state.eventLog)
        )
    }

    fun startNextHand(state: TableState, random: Random = Random.Default): TableState {
        if (state.turnPhase != TurnPhase.ROUND_OVER) return state
        return dealHand(state.copy(currentHand = state.currentHand + 1), random = random)
    }

    private fun computeMatchWinner(
        mode: GameMode,
        seats: Map<SeatPosition, PlayerSeat>
    ): Pair<String, Boolean> {
        return when (mode) {
            GameMode.TEKLI -> {
                val winner = seats.values.minByOrNull { it.totalMatchPenalty }
                val summary = "${winner?.name ?: "Oyuncu"} kazandı (${winner?.totalMatchPenalty ?: 0} ceza puanı)"
                summary to (winner?.seat == SeatPosition.BOTTOM)
            }
            GameMode.ESLI -> {
                val team0Score = (seats[SeatPosition.BOTTOM]?.totalMatchPenalty ?: 0) +
                    (seats[SeatPosition.TOP]?.totalMatchPenalty ?: 0)
                val team1Score = (seats[SeatPosition.LEFT]?.totalMatchPenalty ?: 0) +
                    (seats[SeatPosition.RIGHT]?.totalMatchPenalty ?: 0)
                if (team0Score <= team1Score) {
                    "Sizin Takım kazandı ($team0Score vs $team1Score)" to true
                } else {
                    "Rakip Takım kazandı ($team1Score vs $team0Score)" to false
                }
            }
        }
    }

    fun orderMeldTiles(
        tiles: List<Tile>,
        type: MeldType,
        okeyNumber: Int,
        okeyColor: TileColor
    ): List<Tile> {
        return when (type) {
            MeldType.SET -> tiles.sortedBy { it.effectiveColor(okeyColor).ordinal }
            MeldType.PAIR -> tiles
            MeldType.RUN -> {
                val normals = tiles.filterNot { it.isWildOkey(okeyNumber, okeyColor) }
                    .sortedBy { it.effectiveNumber(okeyNumber) }
                val wilds = tiles.filter { it.isWildOkey(okeyNumber, okeyColor) }.toMutableList()
                if (normals.isEmpty()) return tiles
                val result = mutableListOf<Tile>()
                var expected = normals.first().effectiveNumber(okeyNumber)
                for (n in normals) {
                    val num = n.effectiveNumber(okeyNumber)
                    while (expected < num && wilds.isNotEmpty()) {
                        result += wilds.removeAt(0)
                        expected++
                    }
                    result += n
                    expected = num + 1
                }
                // Place remaining wilds at top up to 13, then bottom
                var high = normals.last().effectiveNumber(okeyNumber)
                while (wilds.isNotEmpty() && high < 13) {
                    result += wilds.removeAt(0)
                    high++
                }
                while (wilds.isNotEmpty()) {
                    result.add(0, wilds.removeAt(0))
                }
                result
            }
        }
    }

    /**
     * Used ONLY in Yardımlı mode (and internally by Temporary Auto-Play).
     * Never displayed to the human player in Yardımsız mode!
     */
    fun computeAssistedSuggestion(state: TableState, seat: SeatPosition): AssistedSuggestion {
        val player = state.seats[seat] ?: return AssistedSuggestion(emptyList(), 0, false, emptyList(), false, emptySet())
        val hand = player.hand
        val okeyNum = state.okeyNumber
        val okeyCol = state.okeyColor

        // 1. Greedy non-overlapping series finder (prioritizes high-value runs and sets)
        val available = hand.toMutableList()
        val chosenGroups = mutableListOf<List<Tile>>()
        var seriesPoints = 0

        // Find high-value runs first
        for (color in TileColor.entries) {
            var keepSearching = true
            while (keepSearching) {
                val colorTiles = available.filter {
                    !it.isWildOkey(okeyNum, okeyCol) && it.effectiveColor(okeyCol) == color
                }.groupBy { it.effectiveNumber(okeyNum) }
                var bestRun: List<Tile>? = null
                var bestScore = 0
                for (start in 1..11) {
                    val run = mutableListOf<Tile>()
                    var num = start
                    while (num <= 13) {
                        val candidate = colorTiles[num]?.firstOrNull()
                        if (candidate != null) {
                            run += candidate
                            num++
                        } else {
                            break
                        }
                    }
                    if (run.size >= 3) {
                        val score = run.sumOf { it.effectiveNumber(okeyNum) }
                        if (score > bestScore) {
                            bestScore = score
                            bestRun = run
                        }
                    }
                }
                if (bestRun != null && available.size - bestRun.size >= 1) {
                    chosenGroups += bestRun
                    seriesPoints += bestScore
                    val ids = bestRun.map { it.id }.toSet()
                    available.removeAll { it.id in ids }
                } else {
                    keepSearching = false
                }
            }
        }

        // Find sets from remaining tiles (highest numbers first)
        for (num in 13 downTo 1) {
            var keepSearching = true
            while (keepSearching) {
                val byColor = available.filter {
                    !it.isWildOkey(okeyNum, okeyCol) && it.effectiveNumber(okeyNum) == num
                }.distinctBy { it.effectiveColor(okeyCol) }
                if (byColor.size >= 3 && available.size - byColor.size >= 1) {
                    chosenGroups += byColor
                    seriesPoints += num * byColor.size
                    val ids = byColor.map { it.id }.toSet()
                    available.removeAll { it.id in ids }
                } else {
                    keepSearching = false
                }
            }
        }

        // Try pairing remaining wild okeys with 2-tile near-sets or near-runs
        val wilds = available.filter { it.isWildOkey(okeyNum, okeyCol) }.toMutableList()
        if (wilds.isNotEmpty()) {
            for (num in 13 downTo 1) {
                if (wilds.isEmpty()) break
                val byColor = available.filter {
                    !it.isWildOkey(okeyNum, okeyCol) && it.effectiveNumber(okeyNum) == num
                }.distinctBy { it.effectiveColor(okeyCol) }
                if (byColor.size == 2 && available.size - 3 >= 1) {
                    val wild = wilds.removeAt(0)
                    val group = byColor + wild
                    chosenGroups += group
                    seriesPoints += num * 3
                    val ids = group.map { it.id }.toSet()
                    available.removeAll { it.id in ids }
                }
            }
        }

        // 2. Pair finder
        val pairPool = hand.toMutableList()
        val pairs = mutableListOf<List<Tile>>()
        val groupedExact = pairPool.filterNot { it.isWildOkey(okeyNum, okeyCol) }
            .groupBy { it.effectiveColor(okeyCol) to it.effectiveNumber(okeyNum) }
        for ((_, tiles) in groupedExact) {
            if (tiles.size >= 2 && pairPool.size - 2 >= 1) {
                val p = tiles.take(2)
                pairs += p
                val ids = p.map { it.id }.toSet()
                pairPool.removeAll { it.id in ids }
            }
        }
        val remainingWilds = pairPool.filter { it.isWildOkey(okeyNum, okeyCol) }
        val remainingNormals = pairPool.filterNot { it.isWildOkey(okeyNum, okeyCol) }
            .sortedByDescending { it.effectiveNumber(okeyNum) }
        for (i in remainingWilds.indices) {
            val partner = remainingNormals.getOrNull(i) ?: break
            if (pairPool.size - 2 >= 1) {
                pairs += listOf(partner, remainingWilds[i])
                pairPool.remove(partner)
                pairPool.remove(remainingWilds[i])
            }
        }

        // 3. Playable layoff tiles
        val playableIds = mutableSetOf<Int>()
        if (player.hasOpened && player.hand.size > 1) {
            for (tile in player.hand) {
                if (state.tableMelds.any { canLayOffTileToMeld(state, tile, it) }) {
                    playableIds += tile.id
                }
            }
        }

        val reqSeries = requiredSeriesThreshold(state, seat)
        val reqPairs = requiredPairsThreshold(state, seat)

        return AssistedSuggestion(
            seriesGroups = chosenGroups,
            seriesTotalPoints = seriesPoints,
            canOpenSeries = !player.hasOpened && seriesPoints >= reqSeries && chosenGroups.isNotEmpty(),
            pairGroups = pairs,
            canOpenPairs = !player.hasOpened && pairs.size >= reqPairs,
            playableLayoffTileIds = playableIds
        )
    }

    private fun prependLog(entry: String, existing: List<String>): List<String> =
        (listOf(entry) + existing).take(30)
}
