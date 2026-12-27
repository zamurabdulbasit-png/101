package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessageEntity
import com.example.engine.*
import com.example.ui.components.ObsidianTileView
import com.example.ui.components.WalkingCatAnimationOverlay
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Authentic 101 Okey Landscape Arena in Full Cezalı 101 Black & Gold aesthetic:
 * - Top bar: Round ring (1/7), Exit, Scoreboard, Chat, Top seat avatar+score, Folding/Threshold/Pairs pills & 60s timer
 * - Center 3-panel grid table (Left/Center/Right grid panels) with separated player opened melds & drag-drop işlek taş
 * - Left & Right rails: 4-corner discard slots, Left/Right player avatars, Draw Deck + Indicator tile
 * - Bottom: Two-row dark ebony wood-grain istaka (all 20–21 obsidian tiles visible at once), Turkish Tea quick button,
 *   Open progress ring + arrow on left, and iconic "11" / "123" sort buttons on right.
 */
@Composable
fun GameTableScreen(
    tableState: TableState,
    selectedTileIds: List<Int>,
    stagedGroups: List<List<Int>>,
    tableChatMessages: List<ChatMessageEntity>,
    showWalkingCat: Boolean,
    walkingCatSender: String,
    onDrawDeck: () -> Unit,
    onDrawDiscard: () -> Unit,
    onToggleTile: (Int) -> Unit,
    onAddStagedGroup: () -> Unit,
    onClearStaged: () -> Unit,
    onOpenSeries: () -> Unit,
    onOpenPairs: () -> Unit,
    onOpenAssisted: (Boolean) -> Unit,
    onLayOffTileToMeld: (Int, String) -> Unit,
    onLayOffSelectedToMeld: (String) -> Unit,
    onDiscardSelected: () -> Unit,
    onDiscardTileById: (Int) -> Unit = { onDiscardSelected() },
    onSendQuickTea: () -> Unit = {},
    onSortColor: () -> Unit,
    onSortNumber: () -> Unit,
    onReorderTile: (Int, Int) -> Unit,
    onAdvanceNextHand: () -> Unit,
    onToggleTempAuto: () -> Unit,
    onReclaimControl: () -> Unit,
    onSendTableChat: (String) -> Unit,
    onOpenPersonalChat: () -> Unit,
    onOpenAiCoach: () -> Unit = {},
    onLeaveTable: () -> Unit
) {
    val theme = LocalTableTheme.current
    val human = tableState.seats[SeatPosition.BOTTOM]
    val leftSeat = tableState.seats[SeatPosition.LEFT]
    val topSeat = tableState.seats[SeatPosition.TOP]
    val rightSeat = tableState.seats[SeatPosition.RIGHT]

    val isHumanTurn = tableState.activeSeat == SeatPosition.BOTTOM
    val canDraw = isHumanTurn && tableState.turnPhase == TurnPhase.DRAW
    val canPlay = isHumanTurn && tableState.turnPhase == TurnPhase.PLAY_OR_DISCARD
    val isYardimli = tableState.config.assistMode == AssistMode.YARDIMLI

    val assistedSuggestion = remember(tableState, isYardimli) {
        if (isYardimli) FullCezaliEngine.computeAssistedSuggestion(tableState, SeatPosition.BOTTOM)
        else null
    }

    var showScoreboard by remember { mutableStateOf(false) }
    var showTableChat by remember { mutableStateOf(false) }
    var showOpenMenu by remember { mutableStateOf(false) }

    val meldBounds = remember { mutableStateMapOf<String, Rect>() }
    var discardZoneBounds by remember { mutableStateOf<Rect?>(null) }
    var draggingTileId by remember { mutableStateOf<Int?>(null) }
    var dragGlobalOffset by remember { mutableStateOf(Offset.Zero) }
    var dragOriginInWindow by remember { mutableStateOf(Offset.Zero) }

    val reqSeries = FullCezaliEngine.requiredSeriesThreshold(tableState, SeatPosition.BOTTOM)
    val reqPairs = FullCezaliEngine.requiredPairsThreshold(tableState, SeatPosition.BOTTOM)
    val stagedIdSet = remember(stagedGroups) { stagedGroups.flatten().toSet() }

    val selectedOrSuggestedPoints = remember(selectedTileIds, stagedGroups, human, assistedSuggestion, isYardimli) {
        if (!isYardimli || human == null) null
        else {
            val manualIds = (stagedGroups.flatten() + selectedTileIds).toSet()
            if (manualIds.isNotEmpty()) {
                human.hand.filter { it.id in manualIds }.sumOf { it.effectiveNumber(tableState.okeyNumber) }
            } else {
                assistedSuggestion?.seriesTotalPoints ?: 0
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(theme.feltTop, theme.feltCenter, theme.feltEdge)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // =====================================================================
            // 1. TOP HUD BAR (Round Ring | Quick Actions | Top Seat | Folding Stats)
            // =====================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Round Progress Ring + Exit / Scoreboard / Chat / Personal Chat
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RoundProgressBadge(
                        current = tableState.currentHand,
                        total = tableState.config.totalHands
                    )
                    IconButton(
                        onClick = onLeaveTable,
                        modifier = Modifier.testTag("table_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Masadan Çık", tint = MutedSand, modifier = Modifier.size(21.dp))
                    }
                    IconButton(
                        onClick = { showScoreboard = true },
                        modifier = Modifier.testTag("table_scoreboard_button")
                    ) {
                        Icon(Icons.Default.Leaderboard, contentDescription = "Skor Tablosu", tint = RoyalGold, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { showTableChat = true },
                        modifier = Modifier.testTag("table_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Masa Sohbeti", tint = RoyalGold, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onOpenPersonalChat,
                        modifier = Modifier.testTag("table_personal_chat_button")
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = "Kişisel Sohbet (Dikey)", tint = BrightGold, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onOpenAiCoach,
                        modifier = Modifier.testTag("table_ai_coach_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Strateji Koçu", tint = BrightGold, modifier = Modifier.size(20.dp))
                    }
                }

                // Center: TOP Player Seat Avatar + Score Circle (matching screenshot!)
                if (topSeat != null) {
                    CompactAvatarSeat(
                        seat = topSeat,
                        isActive = tableState.activeSeat == SeatPosition.TOP,
                        horizontalLayout = true,
                        badgeLabel = if (tableState.config.mode == GameMode.ESLI) "EŞ" else null
                    )
                }

                // Right: Folding Pill + Series Threshold + Doubles Count + 60s Timer + Temp Auto
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, WarmGoldMuted.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = tableState.config.foldingRule.shortLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    HudStatBox(label = "SERİ", value = "$reqSeries")
                    HudStatBox(label = "ÇİFT", value = "$reqPairs")

                    val timerColor = if (tableState.turnSecondsRemaining <= 15) PenaltyCrimson else BrightGold
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, timerColor)
                    ) {
                        Text(
                            text = "${tableState.turnSecondsRemaining}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = timerColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleTempAuto,
                        modifier = Modifier.testTag("table_auto_toggle")
                    ) {
                        Icon(
                            Icons.Default.SmartToy,
                            contentDescription = "Geçici Bilgisayar Kontrolü",
                            tint = if (human?.isTemporaryAutoControl == true) SuccessEmerald else MutedSand,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // =====================================================================
            // 2. MIDDLE ARENA: Left Rail | 3-Panel Grid Board | Right Rail
            // =====================================================================
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT RAIL: Upper Discard (Top's discard) | Left Seat | Lower Discard (Pickable!)
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    CornerDiscardSlot(
                        tile = topSeat?.lastDiscard,
                        okeyNumber = tableState.okeyNumber,
                        okeyColor = tableState.okeyColor,
                        highlightColor = null,
                        onClick = null
                    )

                    if (leftSeat != null) {
                        CompactAvatarSeat(
                            seat = leftSeat,
                            isActive = tableState.activeSeat == SeatPosition.LEFT,
                            horizontalLayout = false,
                            badgeLabel = if (tableState.config.mode == GameMode.ESLI) "RAKİP" else null
                        )
                    }

                    // Pickable discard from LEFT player (Yandan Al!)
                    val pickableTile = tableState.discardPile.lastOrNull()
                    CornerDiscardSlot(
                        tile = pickableTile,
                        okeyNumber = tableState.okeyNumber,
                        okeyColor = tableState.okeyColor,
                        highlightColor = if (canDraw && pickableTile != null) SuccessEmerald else null,
                        modifier = Modifier.testTag("draw_discard_button"),
                        onClick = if (canDraw && pickableTile != null) onDrawDiscard else null
                    )
                }

                // CENTER 3-PANEL GRID TABLE (Classic 101 grid board in obsidian & gold!)
                val leftPanelMelds = tableState.tableMelds.filter {
                    it.ownerSeat == SeatPosition.LEFT || it.ownerSeat == SeatPosition.TOP
                }
                val centerPanelMelds = tableState.tableMelds.filter {
                    it.ownerSeat == SeatPosition.BOTTOM
                }
                val rightPanelMelds = tableState.tableMelds.filter {
                    it.ownerSeat == SeatPosition.RIGHT
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left Grid Panel (Sol & Üst açılan seriler/çiftler)
                    MeldGridPanel(
                        title = "SOL / ÜST",
                        melds = leftPanelMelds,
                        tableState = tableState,
                        selectedTileIds = selectedTileIds,
                        isYardimli = isYardimli,
                        meldBounds = meldBounds,
                        onTapMeld = onLayOffSelectedToMeld,
                        modifier = Modifier.weight(1.15f).fillMaxHeight()
                    )

                    // Center Column: Center Grid Panel + Bottom Human Avatar Pill right underneath (like screenshot!)
                    Column(
                        modifier = Modifier.weight(0.85f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MeldGridPanel(
                            title = "AÇTIKLARINIZ",
                            melds = centerPanelMelds,
                            tableState = tableState,
                            selectedTileIds = selectedTileIds,
                            isYardimli = isYardimli,
                            meldBounds = meldBounds,
                            onTapMeld = onLayOffSelectedToMeld,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )

                        // Bottom Player (Human) Avatar + Penalty Badge right above the rack!
                        if (human != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompactAvatarSeat(
                                    seat = human,
                                    isActive = isHumanTurn,
                                    horizontalLayout = true,
                                    badgeLabel = if (human.isTemporaryAutoControl) "OTO" else null
                                )
                                if (human.isTemporaryAutoControl) {
                                    TextButton(
                                        onClick = onReclaimControl,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Devral", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                                    }
                                }
                            }
                        }
                    }

                    // Right Grid Panel (Sağ açılan seriler/çiftler)
                    MeldGridPanel(
                        title = "SAĞ",
                        melds = rightPanelMelds,
                        tableState = tableState,
                        selectedTileIds = selectedTileIds,
                        isYardimli = isYardimli,
                        meldBounds = meldBounds,
                        onTapMeld = onLayOffSelectedToMeld,
                        modifier = Modifier.weight(1.15f).fillMaxHeight()
                    )
                }

                // RIGHT RAIL: Upper Discard | Right Seat | Active Discard Drop Zone (with green/gold arrow!)
                Column(
                    modifier = Modifier
                        .width(78.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    CornerDiscardSlot(
                        tile = rightSeat?.lastDiscard,
                        okeyNumber = tableState.okeyNumber,
                        okeyColor = tableState.okeyColor,
                        highlightColor = null,
                        onClick = null
                    )

                    if (rightSeat != null) {
                        CompactAvatarSeat(
                            seat = rightSeat,
                            isActive = tableState.activeSeat == SeatPosition.RIGHT,
                            horizontalLayout = false,
                            badgeLabel = if (tableState.config.mode == GameMode.ESLI) "RAKİP" else null
                        )
                    }

                    // Your Discard Zone (Tap when 1 tile selected OR drag tile here!)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CornerDiscardSlot(
                            tile = human?.lastDiscard,
                            okeyNumber = tableState.okeyNumber,
                            okeyColor = tableState.okeyColor,
                            highlightColor = if (canPlay) BrightGold else null,
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    discardZoneBounds = coords.boundsInWindow()
                                }
                                .testTag("discard_tile_button"),
                            onClick = if (canPlay && selectedTileIds.size == 1) onDiscardSelected else null
                        )
                        if (canPlay) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = "Buraya At",
                                tint = SuccessEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // =====================================================================
            // 3. BOTTOM SECTION: Left Tea+Open Ring | 2-Row Dark Wood Istaka | Right Deck+Indicator & 11/123 Sort
            // =====================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Bottom-Left Controls: Turkish Tea Glass + Up-Arrow Open + Circular Progress Ring (99 / 101)
                Column(
                    modifier = Modifier
                        .width(102.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Iconic Turkish Tea Glass quick gift button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onSendQuickTea)
                            .testTag("table_tea_gift_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        TurkishTeaGlassIcon(modifier = Modifier.size(34.dp))
                    }

                    // Bottom row: Up-Arrow Open Action + Circular Opening Meter Ring
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Open Action Arrow Button (opens Seri / Çift dialog or directly opens staged/selected!)
                        Surface(
                            onClick = { showOpenMenu = true },
                            enabled = canPlay,
                            shape = CircleShape,
                            color = ObsidianCard,
                            border = BorderStroke(1.5.dp, if (canPlay) BrightGold else WarmGoldMuted),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("open_series_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "El Aç (Seri / Çift)",
                                    tint = if (canPlay) BrightGold else MutedSand,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Circular Progress Gauge (shows sum/threshold ONLY in Yardımlı; manual badge in Yardımsız!)
                        OpeningProgressCircle(
                            currentValue = selectedOrSuggestedPoints,
                            threshold = reqSeries,
                            isYardimli = isYardimli,
                            onClick = {
                                if (canPlay) {
                                    if (isYardimli && assistedSuggestion?.canOpenSeries == true && selectedTileIds.isEmpty() && stagedGroups.isEmpty()) {
                                        onOpenAssisted(false)
                                    } else {
                                        showOpenMenu = true
                                    }
                                }
                            }
                        )
                    }
                }

                // CENTER: Realistic Two-Row Dark Ebony Wood-Grain Istaka (ALL 20–21 tiles visible!)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF2B2620),
                                    Color(0xFF191613),
                                    Color(0xFF28231D),
                                    Color(0xFF12100E)
                                )
                            )
                        )
                        .border(1.4.dp, RoyalGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                ) {
                    val hand = human?.hand.orEmpty()
                    val topRowCount = ((hand.size + 1) / 2).coerceAtLeast(10)
                    val topRowTiles = hand.take(topRowCount)
                    val bottomRowTiles = hand.drop(topRowCount)

                    val slotCount = maxOf(topRowTiles.size, bottomRowTiles.size, 11)
                    val tileWidth = ((maxWidth - 20.dp) / slotCount).coerceIn(30.dp, 46.dp)
                    val tileHeight = 48.dp

                    // Dark wood shelf divider lines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val midY = size.height / 2f
                        drawLine(
                            color = RoyalGold.copy(alpha = 0.35f),
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 2.5f
                        )
                        drawLine(
                            color = Color.Black.copy(alpha = 0.7f),
                            start = Offset(0f, midY + 2f),
                            end = Offset(size.width, midY + 2f),
                            strokeWidth = 3f
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Row of Istaka
                        IstakaTileRow(
                            tiles = topRowTiles,
                            startIndexOffset = 0,
                            totalHandSize = hand.size,
                            tileWidth = tileWidth,
                            tileHeight = tileHeight,
                            tableState = tableState,
                            selectedTileIds = selectedTileIds,
                            stagedIdSet = stagedIdSet,
                            playableIds = if (isYardimli) assistedSuggestion?.playableLayoffTileIds.orEmpty() else emptySet(),
                            onToggleTile = onToggleTile,
                            onDragStart = { id, origin ->
                                draggingTileId = id
                                dragOriginInWindow = origin
                                dragGlobalOffset = Offset.Zero
                            },
                            onDragDelta = { delta -> dragGlobalOffset += delta },
                            onDragEnd = { id, idx ->
                                val dropPoint = dragOriginInWindow + dragGlobalOffset
                                val hitMeld = meldBounds.entries.firstOrNull { it.value.contains(dropPoint) }?.key
                                val hitDiscard = discardZoneBounds?.contains(dropPoint) == true
                                when {
                                    hitMeld != null -> onLayOffTileToMeld(id, hitMeld)
                                    hitDiscard && canPlay -> onDiscardTileById(id)
                                    abs(dragGlobalOffset.x) > 36f && abs(dragGlobalOffset.y) < 36f -> {
                                        val shift = (dragGlobalOffset.x / 38f).roundToInt()
                                        val targetIdx = (idx + shift).coerceIn(0, (hand.size - 1).coerceAtLeast(0))
                                        onReorderTile(idx, targetIdx)
                                    }
                                }
                                draggingTileId = null
                                dragGlobalOffset = Offset.Zero
                            }
                        )

                        // Bottom Row of Istaka
                        IstakaTileRow(
                            tiles = bottomRowTiles,
                            startIndexOffset = topRowCount,
                            totalHandSize = hand.size,
                            tileWidth = tileWidth,
                            tileHeight = tileHeight,
                            tableState = tableState,
                            selectedTileIds = selectedTileIds,
                            stagedIdSet = stagedIdSet,
                            playableIds = if (isYardimli) assistedSuggestion?.playableLayoffTileIds.orEmpty() else emptySet(),
                            onToggleTile = onToggleTile,
                            onDragStart = { id, origin ->
                                draggingTileId = id
                                dragOriginInWindow = origin
                                dragGlobalOffset = Offset.Zero
                            },
                            onDragDelta = { delta -> dragGlobalOffset += delta },
                            onDragEnd = { id, idx ->
                                val dropPoint = dragOriginInWindow + dragGlobalOffset
                                val hitMeld = meldBounds.entries.firstOrNull { it.value.contains(dropPoint) }?.key
                                val hitDiscard = discardZoneBounds?.contains(dropPoint) == true
                                when {
                                    hitMeld != null -> onLayOffTileToMeld(id, hitMeld)
                                    hitDiscard && canPlay -> onDiscardTileById(id)
                                    abs(dragGlobalOffset.x) > 36f && abs(dragGlobalOffset.y) < 36f -> {
                                        val shift = (dragGlobalOffset.x / 38f).roundToInt()
                                        val targetIdx = (idx + shift).coerceIn(0, (hand.size - 1).coerceAtLeast(0))
                                        onReorderTile(idx, targetIdx)
                                    }
                                }
                                draggingTileId = null
                                dragGlobalOffset = Offset.Zero
                            }
                        )
                    }
                }

                // Bottom-Right Controls: Draw Deck + Gösterge Tile (side by side) & "11" / "123" Circular Sort Buttons!
                Column(
                    modifier = Modifier
                        .width(102.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Draw Deck Stack + Gösterge Indicator Tile (matching bottom-right of screenshot!)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Draw Deck Button
                        Surface(
                            onClick = onDrawDeck,
                            enabled = canDraw,
                            shape = RoundedCornerShape(6.dp),
                            color = if (canDraw) DeepGold.copy(alpha = 0.45f) else ObsidianCard,
                            border = BorderStroke(if (canDraw) 1.6.dp else 1.dp, if (canDraw) BrightGold else WarmGoldMuted),
                            modifier = Modifier
                                .size(width = 48.dp, height = 56.dp)
                                .testTag("draw_deck_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianBlack,
                                    border = BorderStroke(1.dp, BrightGold),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${tableState.deck.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BrightGold
                                        )
                                    }
                                }
                            }
                        }

                        // Gösterge (Indicator) Tile
                        tableState.indicatorTile?.let { ind ->
                            ObsidianTileView(
                                tile = ind,
                                okeyNumber = tableState.okeyNumber,
                                okeyColor = tableState.okeyColor,
                                width = 42.dp,
                                height = 56.dp
                            )
                        }
                    }

                    // Iconic "11" (Number/Pair Sort) and "123" (Color/Run Sort) Circular Buttons!
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SortCircleButton(
                            label = "11",
                            contentDescription = "Sayıya / Çifte Göre Sırala",
                            onClick = onSortNumber,
                            modifier = Modifier.testTag("sort_11_button")
                        )
                        SortCircleButton(
                            label = "123",
                            contentDescription = "Renge / Seriye Göre Sırala",
                            onClick = onSortColor,
                            modifier = Modifier.testTag("sort_123_button")
                        )
                    }
                }
            }
        }

        // Floating quick-stage bar when player selects 2+ tiles or has staged groups
        if (canPlay && (selectedTileIds.isNotEmpty() || stagedGroups.isNotEmpty())) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 122.dp),
                color = ObsidianBlack.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, BrightGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = onAddStagedGroup,
                        modifier = Modifier.testTag("stage_group_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("+ Grup (${stagedGroups.size})", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                    Button(
                        onClick = onOpenSeries,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Seri Aç", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = onOpenPairs,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                        modifier = Modifier.testTag("open_pairs_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Çift Aç", style = MaterialTheme.typography.labelSmall)
                    }
                    if (selectedTileIds.size == 1) {
                        Button(
                            onClick = onDiscardSelected,
                            colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Taş At", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    TextButton(
                        onClick = onClearStaged,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text("Temizle", style = MaterialTheme.typography.labelSmall, color = MutedSand)
                    }
                }
            }
        }

        // Special Effect Banner (153 +101, 7 Çift +101, Hatalı Açılış +101)
        tableState.lastEffect?.let { effect ->
            val bannerColor = when (effect.type) {
                SpecialEffectType.INVALID_OPENING_PENALTY -> PenaltyCrimson
                SpecialEffectType.SPECIAL_153_PENALTY, SpecialEffectType.SPECIAL_7_PAIRS_PENALTY -> BrightGold
                else -> RoyalGold
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 52.dp),
                color = ObsidianBlack.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.3.dp, bannerColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = bannerColor, modifier = Modifier.size(15.dp))
                    Text("${effect.title} — ${effect.subtitle}", style = MaterialTheme.typography.labelSmall, color = ChampagneWhite)
                }
            }
        }

        // Dragging visual ghost tile
        if (draggingTileId != null) {
            val draggedTile = human?.hand?.firstOrNull { it.id == draggingTileId }
            if (draggedTile != null) {
                Box(
                    modifier = Modifier.offset {
                        IntOffset(
                            (dragOriginInWindow.x + dragGlobalOffset.x - 36f).roundToInt(),
                            (dragOriginInWindow.y + dragGlobalOffset.y - 54f).roundToInt()
                        )
                    }
                ) {
                    ObsidianTileView(
                        tile = draggedTile,
                        okeyNumber = tableState.okeyNumber,
                        okeyColor = tableState.okeyColor,
                        width = 40.dp,
                        height = 54.dp,
                        isSelected = true
                    )
                }
            }
        }

        // Walking Cat Animated Gift Overlay
        WalkingCatAnimationOverlay(
            visible = showWalkingCat,
            senderName = walkingCatSender,
            modifier = Modifier.align(Alignment.Center)
        )

        // Round / Match Over Overlay
        AnimatedVisibility(
            visible = tableState.turnPhase == TurnPhase.ROUND_OVER || tableState.turnPhase == TurnPhase.MATCH_OVER,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBlack.copy(alpha = 0.86f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.5.dp, BrightGold),
                    modifier = Modifier.widthIn(max = 500.dp).padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (tableState.turnPhase == TurnPhase.MATCH_OVER) "7 EL SONUÇLANDI" else "EL ${tableState.currentHand} TAMAMLANDI",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrightGold
                        )
                        tableState.matchWinnerSummary?.let { summary ->
                            Text(summary, style = MaterialTheme.typography.titleMedium, color = SuccessEmerald)
                        }
                        SeatPosition.entries.forEach { pos ->
                            val s = tableState.seats[pos] ?: return@forEach
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.name, style = MaterialTheme.typography.bodyMedium, color = ChampagneWhite)
                                Text("Son El: ${s.roundScores.lastOrNull() ?: 0} | Toplam: ${s.totalMatchPenalty}", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        if (tableState.turnPhase == TurnPhase.ROUND_OVER) {
                            Button(
                                onClick = onAdvanceNextHand,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                modifier = Modifier.testTag("next_hand_button")
                            ) { Text("${tableState.currentHand + 1}. Ele Geç") }
                        } else {
                            Button(
                                onClick = onLeaveTable,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                modifier = Modifier.testTag("finish_match_button")
                            ) { Text("Lobiye Dön") }
                        }
                    }
                }
            }
        }
    }

    // Open Menu Dialog (Seri Aç / Çift Aç / Yardımlı Önerili Açılış)
    if (showOpenMenu) {
        AlertDialog(
            onDismissRequest = { showOpenMenu = false },
            containerColor = ObsidianCard,
            title = { Text("El Açma Seçenekleri", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Gerekli Eşik: Seri $reqSeries+ puan veya $reqPairs+ çift. Hatalı açılış reddedilir ve +101 ceza yazılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                    Button(
                        onClick = {
                            showOpenMenu = false
                            onOpenSeries()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Seçili Gruplarla Seri Aç") }

                    Button(
                        onClick = {
                            showOpenMenu = false
                            onOpenPairs()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Seçili Gruplarla Çift Aç") }

                    if (isYardimli && assistedSuggestion != null) {
                        if (assistedSuggestion.canOpenSeries) {
                            Button(
                                onClick = {
                                    showOpenMenu = false
                                    onOpenAssisted(false)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth().testTag("assisted_open_series")
                            ) { Text("Yardımlı Otomatik Seri Aç (${assistedSuggestion.seriesTotalPoints} puan)") }
                        }
                        if (assistedSuggestion.canOpenPairs) {
                            Button(
                                onClick = {
                                    showOpenMenu = false
                                    onOpenAssisted(true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth().testTag("assisted_open_pairs")
                            ) { Text("Yardımlı Otomatik ${assistedSuggestion.pairGroups.size} Çift Aç") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOpenMenu = false }) { Text("Kapat", color = MutedSand) }
            }
        )
    }

    // 7-Hand Scorecard Modal
    if (showScoreboard) {
        AlertDialog(
            onDismissRequest = { showScoreboard = false },
            containerColor = ObsidianCard,
            title = { Text("7 El Ceza Skor Tablosu", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeatPosition.entries.forEach { pos ->
                        val s = tableState.seats[pos] ?: return@forEach
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.name, color = ChampagneWhite, style = MaterialTheme.typography.bodyMedium)
                            Text("Toplam: ${s.totalMatchPenalty} (Bu el: ${s.roundPenaltyPoints})", color = RoyalGold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (tableState.config.mode == GameMode.ESLI) {
                        HorizontalDivider(color = ObsidianBorder)
                        val t0 = (tableState.seats[SeatPosition.BOTTOM]?.totalMatchPenalty ?: 0) + (tableState.seats[SeatPosition.TOP]?.totalMatchPenalty ?: 0)
                        val t1 = (tableState.seats[SeatPosition.LEFT]?.totalMatchPenalty ?: 0) + (tableState.seats[SeatPosition.RIGHT]?.totalMatchPenalty ?: 0)
                        Text("Sizin Takım: $t0  •  Rakip Takım: $t1", color = BrightGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showScoreboard = false }) { Text("Kapat", color = BrightGold) } }
        )
    }

    // Table Chat Modal
    if (showTableChat) {
        var chatDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTableChat = false },
            containerColor = ObsidianCard,
            title = { Text("Masa İçi Sohbet", color = BrightGold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("IBAN, banka bilgisi ve gerçek para teklifi otomatik engellenir.", style = MaterialTheme.typography.labelSmall, color = MutedSand)
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(tableChatMessages) { msg ->
                            Text("${msg.senderName}: ${msg.messageText}", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it },
                            placeholder = { Text("Mesaj yaz...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (chatDraft.isNotBlank()) {
                                onSendTableChat(chatDraft)
                                chatDraft = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = BrightGold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTableChat = false }) { Text("Kapat", color = BrightGold) } }
        )
    }
}

@Composable
private fun MeldGridPanel(
    title: String,
    melds: List<TableMeld>,
    tableState: TableState,
    selectedTileIds: List<Int>,
    isYardimli: Boolean,
    meldBounds: MutableMap<String, Rect>,
    onTapMeld: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val human = tableState.seats[SeatPosition.BOTTOM]
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF101014))
            .border(1.dp, WarmGoldMuted.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
    ) {
        // Authentic 101 Okey fine grid background canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 10
            val rows = 8
            val cellW = size.width / cols
            val cellH = size.height / rows
            val lineColor = RoyalGold.copy(alpha = 0.14f)
            for (c in 1 until cols) {
                drawLine(lineColor, Offset(c * cellW, 0f), Offset(c * cellW, size.height), strokeWidth = 1f)
            }
            for (r in 1 until rows) {
                drawLine(lineColor, Offset(0f, r * cellH), Offset(size.width, r * cellH), strokeWidth = 1f)
            }
        }

        if (melds.isEmpty()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = WarmGoldMuted.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
            )
        } else {
            val groupedByOwner = melds.groupBy { it.ownerSeat }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(groupedByOwner.entries.toList(), key = { it.key.name }) { (ownerSeat, ownerMelds) ->
                    val ownerName = tableState.seats[ownerSeat]?.name ?: ownerSeat.displayLabel
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "$ownerName (${ownerMelds.sumOf { it.pointValue }}p)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = BrightGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        ownerMelds.forEach { meld ->
                            val canLayOffHint = isYardimli &&
                                selectedTileIds.size == 1 &&
                                human?.hasOpened == true &&
                                human.hand.firstOrNull { it.id == selectedTileIds.first() }?.let { t ->
                                    FullCezaliEngine.canLayOffTileToMeld(tableState, t, meld)
                                } == true
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .onGloballyPositioned { coords ->
                                        meldBounds[meld.id] = coords.boundsInWindow()
                                    }
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (canLayOffHint) SuccessEmerald.copy(alpha = 0.28f)
                                        else Color.Black.copy(alpha = 0.35f)
                                    )
                                    .border(
                                        width = if (canLayOffHint) 1.2.dp else 0.5.dp,
                                        color = if (canLayOffHint) SuccessEmerald else WarmGoldMuted.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(5.dp)
                                    )
                                    .clickable { onTapMeld(meld.id) }
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                            ) {
                                meld.tiles.forEach { tile ->
                                    ObsidianTileView(
                                        tile = tile,
                                        okeyNumber = tableState.okeyNumber,
                                        okeyColor = tableState.okeyColor,
                                        width = 23.dp,
                                        height = 31.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IstakaTileRow(
    tiles: List<Tile>,
    startIndexOffset: Int,
    totalHandSize: Int,
    tileWidth: androidx.compose.ui.unit.Dp,
    tileHeight: androidx.compose.ui.unit.Dp,
    tableState: TableState,
    selectedTileIds: List<Int>,
    stagedIdSet: Set<Int>,
    playableIds: Set<Int>,
    onToggleTile: (Int) -> Unit,
    onDragStart: (Int, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: (Int, Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        tiles.forEachIndexed { localIdx, tile ->
            val handIdx = startIndexOffset + localIdx
            var origin by remember { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .onGloballyPositioned { coords -> origin = coords.boundsInWindow().center }
                    .pointerInput(tile.id, handIdx, totalHandSize) {
                        detectDragGestures(
                            onDragStart = { onDragStart(tile.id, origin) },
                            onDrag = { change, amount ->
                                change.consume()
                                onDragDelta(amount)
                            },
                            onDragEnd = { onDragEnd(tile.id, handIdx) },
                            onDragCancel = { onDragEnd(tile.id, handIdx) }
                        )
                    }
            ) {
                ObsidianTileView(
                    tile = tile,
                    okeyNumber = tableState.okeyNumber,
                    okeyColor = tableState.okeyColor,
                    width = tileWidth,
                    height = tileHeight,
                    isSelected = tile.id in selectedTileIds,
                    isStaged = tile.id in stagedIdSet,
                    isPlayableHint = tile.id in playableIds,
                    onClick = { onToggleTile(tile.id) }
                )
            }
        }
    }
}

@Composable
private fun CompactAvatarSeat(
    seat: PlayerSeat,
    isActive: Boolean,
    horizontalLayout: Boolean,
    badgeLabel: String?
) {
    val totalPenalty = seat.totalMatchPenalty + seat.roundPenaltyPoints
    val avatarRingColor = if (isActive) SuccessEmerald else RoyalGold.copy(alpha = 0.7f)
    val scoreBorderColor = if (totalPenalty > 0) PenaltyCrimson else TileSapphire

    val avatarBlock: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(2.dp, avatarRingColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = seat.name.take(2).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightGold
                )
            }
        }
    }

    val scoreCircle: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(ObsidianBlack)
                .border(1.8.dp, scoreBorderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = totalPenalty.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = ChampagneWhite,
                maxLines = 1
            )
        }
    }

    if (horizontalLayout) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            scoreCircle()
            avatarBlock()
            Column {
                Text(
                    text = seat.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) BrightGold else ChampagneWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badgeLabel != null || seat.hasOpened) {
                    Text(
                        text = buildString {
                            if (badgeLabel != null) append("$badgeLabel ")
                            if (seat.hasOpened) append("Açtı")
                        }.trim(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = SuccessEmerald
                    )
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                avatarBlock()
                scoreCircle()
            }
            Text(
                text = seat.name,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (isActive) BrightGold else ChampagneWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CornerDiscardSlot(
    tile: Tile?,
    okeyNumber: Int,
    okeyColor: TileColor,
    highlightColor: Color?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?
) {
    Surface(
        modifier = modifier
            .size(width = 48.dp, height = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(7.dp),
        color = ObsidianBlack.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (highlightColor != null) 1.8.dp else 0.9.dp,
            color = highlightColor ?: WarmGoldMuted.copy(alpha = 0.45f)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (tile != null) {
                ObsidianTileView(
                    tile = tile,
                    okeyNumber = okeyNumber,
                    okeyColor = okeyColor,
                    width = 38.dp,
                    height = 50.dp
                )
            } else {
                Text("—", style = MaterialTheme.typography.labelSmall, color = MutedSand.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun RoundProgressBadge(current: Int, total: Int) {
    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = ObsidianBorder,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = BrightGold,
                startAngle = -90f,
                sweepAngle = 360f * (current.toFloat() / total.coerceAtLeast(1)),
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = "$current/$total",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = BrightGold
        )
    }
}

@Composable
private fun HudStatBox(label: String, value: String) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.8.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MutedSand)
            Text(value, style = MaterialTheme.typography.labelSmall, color = ChampagneWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OpeningProgressCircle(
    currentValue: Int?,
    threshold: Int,
    isYardimli: Boolean,
    onClick: () -> Unit
) {
    val progress = if (isYardimli && currentValue != null && threshold > 0) {
        (currentValue.toFloat() / threshold.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ObsidianCard)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val stroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(ObsidianBorder, 0f, 360f, false, style = stroke)
            if (isYardimli && progress > 0f) {
                drawArc(
                    color = if (progress >= 1f) SuccessEmerald else BrightGold,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isYardimli && currentValue != null) {
                Text(
                    text = "$currentValue",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (currentValue >= threshold) SuccessEmerald else ChampagneWhite
                )
                Text(
                    text = "$threshold",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = RoyalGold
                )
            } else {
                Text(
                    text = "AÇ",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = BrightGold
                )
                Text(
                    text = "$threshold",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = MutedSand
                )
            }
        }
    }
}

@Composable
private fun SortCircleButton(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = ObsidianCard,
        border = BorderStroke(1.5.dp, RoyalGold),
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = BrightGold
            )
        }
    }
}

@Composable
private fun TurkishTeaGlassIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Saucer
        drawOval(
            color = BrightGold.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.1f, h * 0.80f),
            size = Size(w * 0.8f, h * 0.16f)
        )
        // Slim-waisted Turkish tea glass silhouette
        val glass = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.72f, h * 0.18f)
            quadraticTo(w * 0.62f, h * 0.45f, w * 0.70f, h * 0.78f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.30f, h * 0.78f)
            quadraticTo(w * 0.38f, h * 0.45f, w * 0.28f, h * 0.18f)
            close()
        }
        drawPath(glass, color = Color(0xFFB51D1D))
        drawPath(glass, color = BrightGold, style = Stroke(width = 1.6f))
        // Steam wisps
        drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.44f, h * 0.14f), Offset(w * 0.48f, h * 0.04f), strokeWidth = 1.4f)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.56f, h * 0.14f), Offset(w * 0.52f, h * 0.04f), strokeWidth = 1.4f)
    }
}
