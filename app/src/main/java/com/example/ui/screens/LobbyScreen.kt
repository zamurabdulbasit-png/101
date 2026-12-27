package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdminRole
import com.example.data.PlayerProfileEntity
import com.example.engine.AssistMode
import com.example.engine.FoldingRule
import com.example.engine.GameConfig
import com.example.engine.GameMode
import com.example.ui.components.GoldArtDecoDivider
import com.example.ui.components.GoldBorderCard
import com.example.ui.components.formatTokens
import com.example.ui.theme.*

@Composable
fun LobbyScreen(
    profile: PlayerProfileEntity,
    config: GameConfig,
    hasActiveTable: Boolean,
    onModeChange: (GameMode) -> Unit,
    onFoldingChange: (FoldingRule) -> Unit,
    onAssistChange: (AssistMode) -> Unit,
    onEntryFeeChange: (Int) -> Unit,
    onStartTable: () -> Unit,
    onResumeTable: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAiCoach: () -> Unit = {}
) {
    val scroll = rememberScrollState()
    val isUnlimitedAdmin = profile.adminRole == AdminRole.MAIN_ADMIN && profile.unlimitedAdminTokens
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_brand_feature_banner)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Brand Header Row (Official App Icon + Token Balance)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_brand_icon,
                    contentDescription = "Full Cezalı 101 logosu",
                    placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.img_brand_icon) else null,
                    error = if (LocalInspectionMode.current) painterResource(R.drawable.img_brand_icon) else null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column {
                    Text(
                        text = "FULL CEZALI 101",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrightGold
                    )
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }

            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoyalGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = "Jeton", tint = BrightGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isUnlimitedAdmin) "∞ Sınırsız" else "${formatTokens(profile.totalTokens)} Jeton",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightGold
                    )
                }
            }
        }

        // 2. Official Full Cezalı 101 1024x500 Feature Graphic Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.75f)),
            color = ObsidianBlack,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1024f / 500f)
        ) {
            AsyncImage(
                model = R.drawable.img_brand_feature_banner,
                contentDescription = "Full Cezalı 101 resmi afişi",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Honest Online Server Status Notice (No fake online players!)
        GoldBorderCard(containerColor = ObsidianSurface) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.CloudOff,
                    contentDescription = "Sunucu Durumu",
                    tint = RoyalGold,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Çevrimdışı Yerel Motor Modu (Sunucu Bağlı Değil)",
                        style = MaterialTheme.typography.titleSmall,
                        color = BrightGold
                    )
                    Text(
                        text = "Firebase kurulumu onaylanmadığı için gerçek çok oyunculu çevrimiçi masalar ve Google ile Giriş devre dışıdır. Aşağıdan 3 geçici bilgisayar koltuğuyla gerçek Full Cezalı 101 motorunu oynayabilirsiniz; sahte çevrimiçi oyuncu gösterilmez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }
        }

        // 3. Table Creation Card (Strictly Tekli & Eşli ONLY)
        GoldBorderCard(highlighted = true) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MASA KURULUMU", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                    Surface(
                        color = DeepGold.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            "7 EL • 60 SN",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Mode selector: ONLY Tekli / Eşli
                Text("Oyun Modu (Sadece Full Cezalı 101)", style = MaterialTheme.typography.labelLarge, color = ChampagneWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GameMode.entries.forEach { mode ->
                        val selected = config.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onModeChange(mode) },
                            label = { Text(mode.shortLabel, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianSurface,
                                labelColor = ChampagneWhite
                            )
                        )
                    }
                }

                // Folding Rule selector: Katlamalı / Katlamasız
                Text("Katlama Kuralı", style = MaterialTheme.typography.labelLarge, color = ChampagneWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FoldingRule.entries.forEach { rule ->
                        val selected = config.foldingRule == rule
                        FilterChip(
                            selected = selected,
                            onClick = { onFoldingChange(rule) },
                            label = { Text(rule.label, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("folding_${rule.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianSurface,
                                labelColor = ChampagneWhite
                            )
                        )
                    }
                }

                // Assist Mode selector: Yardımlı / Yardımsız
                Text("Yardım Modu", style = MaterialTheme.typography.labelLarge, color = ChampagneWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AssistMode.entries.forEach { assist ->
                        val selected = config.assistMode == assist
                        FilterChip(
                            selected = selected,
                            onClick = { onAssistChange(assist) },
                            label = { Text(assist.shortLabel, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("assist_${assist.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianSurface,
                                labelColor = ChampagneWhite
                            )
                        )
                    }
                }

                // Entry Fee stepper (5.000 default, host adjustable up to 50.000)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Masa Giriş Bedeli", style = MaterialTheme.typography.labelLarge, color = ChampagneWhite)
                        Text("Ücretsiz oyun içi jeton (gerçek para yok)", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onEntryFeeChange(config.entryFee - 5_000) },
                            enabled = config.entryFee > 5_000,
                            modifier = Modifier.testTag("fee_decrease_button")
                        ) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Bedeli Azalt", tint = RoyalGold)
                        }
                        Text(
                            text = formatTokens(config.entryFee.toLong()),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightGold
                        )
                        IconButton(
                            onClick = { onEntryFeeChange(config.entryFee + 5_000) },
                            enabled = config.entryFee < 50_000,
                            modifier = Modifier.testTag("fee_increase_button")
                        ) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = "Bedeli Artır", tint = RoyalGold)
                        }
                    }
                }

                GoldArtDecoDivider()

                if (hasActiveTable) {
                    OutlinedButton(
                        onClick = onResumeTable,
                        border = BorderStroke(1.5.dp, SuccessEmerald),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_table_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SuccessEmerald)
                        Spacer(Modifier.width(6.dp))
                        Text("Aktif Masaya Dön (Yatay)", color = SuccessEmerald)
                    }
                }

                Button(
                    onClick = onStartTable,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_local_table_button")
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("MASAYI BAŞLAT (YATAY)", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // 4. Compliant Daily Free Token Bonus Card (10.000 Jeton)
        GoldBorderCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Günlük Ücretsiz Bonus", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Text(
                        "+10.000 ücretsiz oyun jetonu (Reklamsız, gerçek para içermez)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onClaimDailyBonus,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("claim_daily_bonus_button")
                ) {
                    Text("+10.000 Al")
                }
            }
        }

        // 4.5 AI Strategy Coach Card
        GoldBorderCard(containerColor = ObsidianCard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("AI Strateji Koçu", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    }
                    Text(
                        "153, 7 çift, katlamalı eşikler ve el stratejisi için canlı yapay zeka asistanı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onOpenAiCoach,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_ai_coach_button")
                ) {
                    Text("Koça Sor")
                }
            }
        }

        // 5. Rule Summary & Separate Admin Panel Access (only when role != PLAYER)
        GoldBorderCard(containerColor = ObsidianSurface) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FULL CEZALI 101 KURAL ÖZETİ", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                Text("• 153+ seri veya 7+ çift açılışında diğer 3 oyuncuya (eşlide karşı takıma) +101 özel ceza.", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                Text("• Yanlış seri veya yanlış çift açılışı reddedilir ve oyuncuya +101 ceza yazılır.", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                Text("• Katlamalı modda açılış eşiği 101→102 ve 5 çift→6 çift şeklinde yükselir (eşlide takım arkadaşı aynı eşikte açabilir).", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
            }
        }

        if (profile.adminRole != AdminRole.PLAYER) {
            OutlinedButton(
                onClick = onOpenAdminPanel,
                border = BorderStroke(1.5.dp, BrightGold),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_admin_panel_button")
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BrightGold)
                Spacer(Modifier.width(8.dp))
                Text("Yönetici Panelini Aç (${profile.adminRole.label})", color = BrightGold)
            }
        }

        OutlinedButton(
            onClick = onOpenPrivacyPolicy,
            border = BorderStroke(1.dp, WarmGoldMuted),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lobby_privacy_policy_button")
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = RoyalGold)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (profile.privacyPolicyAcceptedAtMillis > 0L) {
                    "Gizlilik Politikası ve Veri Yönetimi (Onaylı)"
                } else {
                    "Gizlilik Politikası ve Veri Yönetimi"
                },
                color = ChampagneWhite
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}
