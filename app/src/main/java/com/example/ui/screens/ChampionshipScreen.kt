package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.ui.components.GoldArtDecoDivider
import com.example.ui.components.GoldBorderCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun ChampionshipScreen(profile: PlayerProfileEntity) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Yardımsız (300.000), 1: Yardımlı (100.000)
    var countdownText by remember { mutableStateOf(computeMondayCountdown()) }

    LaunchedEffect(Unit) {
        while (true) {
            countdownText = computeMondayCountdown()
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_brand_icon,
                contentDescription = "Full Cezalı 101 rozeti",
                placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_brand_icon) else null,
                error = if (LocalInspectionMode.current) painterResource(R.drawable.img_brand_icon) else null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column {
                Text("HAFTALIK ŞAMPİYONLUK", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                Text("Full Cezalı 101 Resmi Ödül Kategorileri", style = MaterialTheme.typography.bodySmall, color = MutedSand)
            }
        }

        // Monday 00:00 Live Reset Countdown
        GoldBorderCard(highlighted = true) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Schedule, contentDescription = "Haftalık Sayaç", tint = BrightGold, modifier = Modifier.size(30.dp))
                Column {
                    Text("Yeni Hafta: Her Pazartesi 00:00", style = MaterialTheme.typography.titleSmall, color = ChampagneWhite)
                    Text(countdownText, style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    Text(
                        "Sıralamalar kazanılan 7 ellik oyun sayısına göre hesaplanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }
        }

        // Category Switcher: Yardımsız (300.000) vs Yardımlı (100.000)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Yardımsız • 300.000") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("champ_tab_unassisted"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoyalGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = ObsidianCard,
                    labelColor = ChampagneWhite
                )
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Yardımlı • 100.000") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("champ_tab_assisted"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoyalGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = ObsidianCard,
                    labelColor = ChampagneWhite
                )
            )
        }

        if (selectedTab == 0) {
            GoldBorderCard(highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BrightGold)
                        Text("Yardımsız Haftalık Birincilik: 300.000 Jeton", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    }
                    Text(
                        "Yardımsız FULL Katlamalı kategorisinin birincisi de bu 300.000 jetonluk ödül havuzunun içinde yer alır (ayrı ikinci ödül oluşturulmaz) ve ek olarak Özel Animasyonlu Şampiyon Girişi kazanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneWhite
                    )
                    GoldArtDecoDivider()
                    StatRow("Bu Hafta Yardımsız Galibiyetiniz", "${profile.weeklyWinsUnassisted} oyun")
                    StatRow("Yardımsız FULL Katlamalı Galibiyetiniz", "${profile.weeklyWinsUnassistedFullKatlamali} oyun")
                }
            }
        } else {
            GoldBorderCard(highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = RoyalGold)
                        Text("Yardımlı Haftalık Birincilik: 100.000 Jeton", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    }
                    Text(
                        "Yardımlı mod sıralaması yardımsız kategoriden ayrı tutulur. Haftalık şampiyonlara altın profil kartı ve animasyonlar tanımlanır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneWhite
                    )
                    GoldArtDecoDivider()
                    StatRow("Bu Hafta Yardımlı Galibiyetiniz", "${profile.weeklyWinsAssisted} oyun")
                }
            }
        }

        // Permanent Championship History & 2-Week Consecutive Bonus
        GoldBorderCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("KALICI ŞAMPİYONLUK KAYDI", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                StatRow("Toplam Haftalık Şampiyonluk", "${profile.championshipsTotal}")
                StatRow("Üst Üste Şampiyonluk Serisi", "${profile.consecutiveChampionships} hafta")
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarmGoldMuted.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (profile.consecutiveChampionships >= 2) {
                            "2 hafta üst üste şampiyonluk animasyonlu girişiniz AKTİF!"
                        } else {
                            "2 hafta üst üste şampiyon olan oyunculara özel animasyonlu şampiyon girişi açılır. Eski şampiyonluklar profilde kalıcı saklanır."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Honest Global Leaderboard Status
        GoldBorderCard(containerColor = ObsidianSurface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Çevrimiçi Global Sıralama Durumu", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                Text(
                    "Sahte oyuncu listesi oluşturulmamıştır. Gerçek oyuncular arası haftalık global sıralama, çevrimiçi sunucu/Firebase bağlantısı etkinleştirildiğinde aktif olur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedSand)
        Text(value, style = MaterialTheme.typography.labelMedium, color = BrightGold)
    }
}

private fun computeMondayCountdown(): String {
    val now = Calendar.getInstance()
    val nextMonday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val dow = get(Calendar.DAY_OF_WEEK)
        val daysUntilMonday = when (dow) {
            Calendar.MONDAY -> 7
            Calendar.SUNDAY -> 1
            else -> (Calendar.SATURDAY - dow) + 2
        }
        add(Calendar.DAY_OF_YEAR, daysUntilMonday)
    }
    val diffSec = ((nextMonday.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
    val days = diffSec / 86400
    val hours = (diffSec % 86400) / 3600
    val mins = (diffSec % 3600) / 60
    val secs = diffSec % 60
    return "${days}g ${hours}sa ${mins}dk ${secs}sn"
}
