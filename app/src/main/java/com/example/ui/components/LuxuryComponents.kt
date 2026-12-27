package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Tile
import com.example.engine.TileColor
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

fun formatTokens(amount: Long): String {
    val nf = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    return nf.format(amount)
}

fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hours > 0) "${hours}sa ${mins}dk" else "${mins}dk ${seconds % 60}sn"
}

fun tileInkColor(color: TileColor): Color = when (color) {
    TileColor.GOLD -> TileGoldInk
    TileColor.CRIMSON -> TileCrimson
    TileColor.SAPPHIRE -> TileSapphire
    TileColor.EMERALD -> TileEmerald
}

@Composable
fun GoldBorderCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ObsidianCard,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = if (highlighted) {
            listOf(BrightGold, RoyalGold, DeepGold, BrightGold)
        } else {
            listOf(WarmGoldMuted.copy(alpha = 0.65f), ObsidianBorder, WarmGoldMuted.copy(alpha = 0.45f))
        }
    )
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(BorderStroke(if (highlighted) 1.5.dp else 1.dp, borderBrush), RoundedCornerShape(18.dp)),
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (highlighted) 6.dp else 2.dp
    ) {
        Column(content = content)
    }
}

/**
 * Luxury glossy black obsidian 101 Okey tile with gold accents.
 */
@Composable
fun ObsidianTileView(
    tile: Tile,
    okeyNumber: Int,
    okeyColor: TileColor,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 62.dp,
    isSelected: Boolean = false,
    isStaged: Boolean = false,
    isPlayableHint: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val isWild = tile.isWildOkey(okeyNumber, okeyColor)
    val ink = if (tile.isFakeOkey) BrightGold else tileInkColor(tile.color)
    val borderColor = when {
        isSelected -> BrightGold
        isStaged -> SuccessEmerald
        isPlayableHint -> RoyalGold
        isWild -> BrightGold
        else -> Color(0xFF473E2B)
    }
    val elevation = if (isSelected) 10.dp else 3.dp

    Box(
        modifier = modifier
            .offset(y = if (isSelected) (-7).dp else 0.dp)
            .shadow(elevation, RoundedCornerShape(6.dp), ambientColor = RoyalGold, spotColor = RoyalGold)
            .size(width = width, height = height)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF282830), Color(0xFF141419), Color(0xFF0A0A0D))
                )
            )
            .border(
                width = if (isSelected || isWild || isStaged) 1.7.dp else 0.9.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top bevel highlight strip
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    if (isSelected) BrightGold
                    else if (isStaged) SuccessEmerald
                    else Color.White.copy(alpha = 0.08f)
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp, bottom = 3.dp, start = 1.dp, end = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            if (tile.isFakeOkey) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Sahte Okey",
                    tint = BrightGold,
                    modifier = Modifier.size((width.value * 0.44f).dp)
                )
                Text(
                    text = "${okeyNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (width.value * 0.28f).sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = BrightGold,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = tile.number.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (width.value * 0.46f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = (width.value * 0.48f).sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                if (isWild) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Okey",
                        tint = BrightGold,
                        modifier = Modifier.size((width.value * 0.30f).dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size((width.value * 0.18f).dp)
                            .clip(CircleShape)
                            .background(ink)
                    )
                }
            }
        }
    }
}

/**
 * Animated 1.000.000 jeton "Yürüyen Kedi" luxury golden gift overlay.
 */
@Composable
fun WalkingCatAnimationOverlay(
    visible: Boolean,
    senderName: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)),
        exit = fadeOut(tween(400)),
        modifier = modifier
    ) {
        val infinite = rememberInfiniteTransition(label = "walking_cat")
        val progress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cat_walk_x"
        )
        val bounce by infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 280, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cat_step_y"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.94f),
                            DeepGold.copy(alpha = 0.35f),
                            ObsidianBlack.copy(alpha = 0.94f)
                        )
                    )
                )
                .border(1.5.dp, BrightGold, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "YÜRÜYEN KEDİ HEDİYESİ • 1.000.000 JETON",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold
                )
                Text(
                    text = "$senderName tarafından özel animasyonlu hediye gönderildi",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneWhite
                )
                Spacer(Modifier.height(10.dp))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val travelX = (maxWidth - 48.dp) * progress
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Golden runway sparkles
                        val yBase = size.height * 0.78f
                        drawLine(
                            color = RoyalGold.copy(alpha = 0.45f),
                            start = Offset(0f, yBase),
                            end = Offset(size.width, yBase),
                            strokeWidth = 2f
                        )
                        val pawCount = (progress * 8).toInt()
                        for (i in 0..pawCount) {
                            val px = size.width * (i / 8f)
                            drawCircle(
                                color = BrightGold.copy(alpha = 0.55f),
                                radius = 3.5f,
                                center = Offset(px, yBase - 6f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .offset(x = travelX, y = bounce.dp)
                            .align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pets,
                            contentDescription = "Yürüyen Kedi",
                            tint = BrightGold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GoldArtDecoDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, RoyalGold.copy(alpha = 0.7f), Color.Transparent)
            ),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5f
        )
        val diamond = Path().apply {
            moveTo(midX, midY - 4.5f)
            lineTo(midX + 6f, midY)
            lineTo(midX, midY + 4.5f)
            lineTo(midX - 6f, midY)
            close()
        }
        drawPath(diamond, color = BrightGold)
        drawPath(diamond, color = ObsidianBlack, style = Stroke(width = 1f))
    }
}
