package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.GoldArtDecoDivider
import com.example.ui.components.GoldBorderCard
import com.example.ui.components.WalkingCatAnimationOverlay
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTokens
import com.example.ui.theme.*

@Composable
fun ProfileAndThemesScreen(
    profile: PlayerProfileEntity,
    ledger: List<TokenLedgerEntity>,
    gifts: List<GiftRecordEntity>,
    showWalkingCat: Boolean,
    walkingCatSender: String,
    onSaveProfile: (String, String) -> Unit,
    onUpdateAvatar: (String) -> Unit,
    onSelectTheme: (TableThemeId) -> Unit,
    onSendGift: (GiftItem, String) -> Unit,
    onSwitchRole: (AdminRole) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bioInput by remember(profile.bio) { mutableStateOf(profile.bio) }
    var showEditDialog by remember { mutableStateOf(false) }
    var giftRecipient by remember { mutableStateOf("Masa Arkadaşı") }

    // Zero-permission Android Photo Picker (Google Play Policy compliant!)
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateAvatar(uri.toString())
        }
    }

    val isMainAdmin = profile.adminRole == AdminRole.MAIN_ADMIN
    val isChampion = profile.championshipsTotal > 0

    val cardBrush = when {
        isMainAdmin -> Brush.linearGradient(listOf(ObsidianBlack, DeepGold.copy(alpha = 0.55f), ObsidianBlack))
        isChampion -> Brush.linearGradient(listOf(DeepGold.copy(alpha = 0.7f), RoyalGold.copy(alpha = 0.35f), ObsidianCard))
        else -> Brush.linearGradient(listOf(ObsidianBlack, ObsidianCard)) // Starts with Black Profile Card!
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Profile Card (Black default -> Gold Champion -> Black-Gold Main Admin)
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = if (isMainAdmin || isChampion) 1.8.dp else 1.dp,
                    color = if (isMainAdmin || isChampion) BrightGold else WarmGoldMuted
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(cardBrush)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(ObsidianElevated)
                                .border(2.dp, BrightGold, CircleShape)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profile.avatarUri != null) {
                                AsyncImage(
                                    model = profile.avatarUri,
                                    contentDescription = "Profil Fotoğrafı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = "Profil Fotoğrafı Seç", tint = BrightGold, modifier = Modifier.size(34.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = ChampagneWhite)
                                if (isMainAdmin) {
                                    Icon(Icons.Default.Verified, contentDescription = "Ana Yönetici", tint = BrightGold, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = when {
                                    isMainAdmin -> "Siyah-Altın Ana Yönetici Profili"
                                    isChampion -> "Altın Şampiyon Profili"
                                    else -> "Siyah Profil Kartı (${profile.adminRole.label})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(profile.bio, style = MaterialTheme.typography.bodySmall, color = MutedSand)
                        }

                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Profili Düzenle", tint = BrightGold)
                        }
                    }

                    GoldArtDecoDivider()

                    // Stats grid
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStatCell("Jeton", if (isMainAdmin && profile.unlimitedAdminTokens) "∞" else formatTokens(profile.totalTokens))
                        ProfileStatCell("Oynanan", "${profile.gamesPlayed}")
                        ProfileStatCell("Kazanılan", "${profile.gamesWon}")
                        ProfileStatCell("Masa Süresi", formatDuration(profile.totalTableSeconds))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStatCell("Şampiyonluk", "${profile.championshipsTotal}")
                        ProfileStatCell("Seri", "${profile.consecutiveChampionships} Hf")
                        ProfileStatCell("Gid. Hediye", "${profile.giftsSentCount}")
                        ProfileStatCell("Alın. Hediye", "${profile.giftsReceivedCount}")
                    }
                }
            }

            // 2. Achievements (Başarımlar)
            GoldBorderCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BAŞARIMLAR", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    val achievements = listOf(
                        Triple("İlk Masa", "İlk 7 ellik Full Cezalı 101 oyununu tamamla", profile.gamesPlayed >= 1),
                        Triple("İlk Zafer", "Bir Full Cezalı 101 oyununu kazan", profile.gamesWon >= 1),
                        Triple("Yardımsız Usta", "Yardımsız modda galibiyet al", profile.weeklyWinsUnassisted >= 1),
                        Triple("500 Kulübü", "500 tamamlanmış oyunla 2. masa temasını aç", profile.gamesPlayed >= 500)
                    )
                    achievements.forEach { (title, desc, unlocked) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) BrightGold else MutedSand,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(title, style = MaterialTheme.typography.labelLarge, color = if (unlocked) BrightGold else ChampagneWhite)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MutedSand)
                            }
                        }
                    }
                }
            }

            // 3. Table Theme Vault (Every 500 completed games unlocks a permanent theme!)
            GoldBorderCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val nextMilestone = ((profile.gamesPlayed / 500) + 1) * 500
                    Text("MASA TEMALARI (HER 500 OYUNDA YENİ TEMA)", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    Text(
                        "Tema değişikliği yalnızca sizin ekranınızda görünür. Açılan temalar kalıcıdır. Sonraki tema için: ${profile.gamesPlayed} / $nextMilestone oyun.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                    TableThemeId.entries.forEach { theme ->
                        val unlocked = profile.gamesPlayed >= theme.requiredCompletedGames
                        val isSelected = profile.selectedThemeId == theme.id
                        Surface(
                            onClick = { onSelectTheme(theme) },
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BrightGold else ObsidianBorder
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("theme_${theme.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(theme.feltTop)
                                            .border(1.5.dp, theme.accentGold, CircleShape)
                                    )
                                    Column {
                                        Text(theme.title, style = MaterialTheme.typography.titleSmall, color = ChampagneWhite)
                                        Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSand)
                                    }
                                }
                                Text(
                                    text = when {
                                        isSelected -> "AKTİF"
                                        unlocked -> "SEÇ"
                                        else -> "${theme.requiredCompletedGames} OYUN"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) BrightGold else if (unlocked) SuccessEmerald else MutedSand
                                )
                            }
                        }
                    }
                }
            }

            // 4. Gifts Catalog (Exact prices: Çay 1.000 -> Yürüyen Kedi 1.000.000 animated!)
            GoldBorderCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("HEDİYE KATALOĞU (GERÇEK PARA YOK)", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    OutlinedTextField(
                        value = giftRecipient,
                        onValueChange = { giftRecipient = it },
                        label = { Text("Alıcı Oyuncu Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GiftItem.entries.forEach { gift ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(gift.title, style = MaterialTheme.typography.titleSmall, color = ChampagneWhite)
                                    if (gift.isAnimated) {
                                        Text("ANİMASYONLU", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                                    }
                                }
                                Text(
                                    "${formatTokens(gift.priceTokens)} Jeton • ${gift.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSand
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onSendGift(gift, giftRecipient) },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("send_gift_${gift.id}")
                            ) {
                                Text("Gönder")
                            }
                        }
                    }
                }
            }

            // 5. Token Movement Ledger (Jeton Hareket Kaydı)
            GoldBorderCard(containerColor = ObsidianSurface) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("JETON HAREKET KAYITLARI (${ledger.size})", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                    ledger.take(10).forEach { entry ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = ChampagneWhite, modifier = Modifier.weight(1f))
                            val prefix = if (entry.amountDelta > 0) "+" else ""
                            Text(
                                text = "$prefix${formatTokens(entry.amountDelta)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.amountDelta >= 0) SuccessEmerald else PenaltyCrimson
                            )
                        }
                    }
                }
            }

            // 6. Local Role Inspection Switcher (for testing Admin vs Assistant Admin RBAC without cloud auth)
            GoldBorderCard(containerColor = ObsidianSurface) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YEREL YETKİ GÖRÜNÜMÜ (YÖNETİCİ PANELİ TESTİ)", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                    Text(
                        "Çevrimdışı yerel modda Ana Yönetici ve Yardımcı Yönetici yetki ayrımını test etmek için rol seçebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminRole.entries.forEach { role ->
                            FilterChip(
                                selected = profile.adminRole == role,
                                onClick = { onSwitchRole(role) },
                                label = { Text(role.label, maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("role_${role.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalGold,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianCard,
                                    labelColor = ChampagneWhite
                                )
                            )
                        }
                    }
                    if (profile.adminRole != AdminRole.PLAYER) {
                        Button(
                            onClick = onOpenAdminPanel,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Yönetici Paneline Git")
                        }
                    }
                }
            }

            // 7. Privacy Policy & Data Controls Link
            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                border = BorderStroke(1.dp, RoyalGold),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_privacy_policy_button")
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = BrightGold)
                Spacer(Modifier.width(8.dp))
                Text("Gizlilik Politikası ve Veri Silme Hakları", color = BrightGold)
            }

            Spacer(Modifier.height(16.dp))
        }

        WalkingCatAnimationOverlay(
            visible = showWalkingCat,
            senderName = walkingCatSender,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Profili Düzenle", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Oyuncu Adı") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text("Biyografi") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(nameInput, bioInput)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("İptal", color = MutedSand) }
            }
        )
    }
}

@Composable
private fun ProfileStatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = BrightGold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSand)
    }
}
