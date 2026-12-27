package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GoldBorderCard
import com.example.ui.theme.*

@Composable
fun AdminPanelScreen(
    profile: PlayerProfileEntity,
    reports: List<ModerationReportEntity>,
    appeals: List<BanAppealEntity>,
    inbox: List<AdminInboxMessageEntity>,
    auditLog: List<AdminAuditLogEntity>,
    assistants: List<AssistantAdminEntity>,
    onBack: () -> Unit,
    onToggleUnlimitedTokens: (Boolean) -> Unit,
    onIssueProgressiveBan: (String, String) -> Unit,
    onLiftBan: (String) -> Unit,
    onChangeBanDuration: (String, Int) -> Unit,
    onToggleChatMute: (Int) -> Unit,
    onResolveReport: (ModerationReportEntity, String, String) -> Unit,
    onResolveAppeal: (BanAppealEntity, Boolean, String) -> Unit,
    onReplyInbox: (AdminInboxMessageEntity, String) -> Unit,
    onAppointAssistant: (String) -> Unit,
    onRemoveAssistant: (AssistantAdminEntity) -> Unit
) {
    val isMainAdmin = profile.adminRole == AdminRole.MAIN_ADMIN
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Ban & Hesap, 1: Şikâyet/İtiraz, 2: Gelen Kutusu, 3: Yöneticiler & Kayıt
    var searchTarget by remember { mutableStateOf(profile.displayName) }
    var banReason by remember { mutableStateOf("Hile şüphesi incelemesi") }
    var customBanHours by remember { mutableStateOf("6") }
    var newAssistantName by remember { mutableStateOf("") }
    var replyDrafts by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header (strictly separated from player screens)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = BrightGold)
            }
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BrightGold, modifier = Modifier.size(28.dp))
            Column {
                Text("YÖNETİCİ PANELİ", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                Text(
                    text = if (isMainAdmin) "Ana Yönetici (Tam Yetki)" else "Yardımcı Yönetici (Kısıtlı Yetki)",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMainAdmin) SuccessEmerald else RoyalGold
                )
            }
        }

        if (!isMainAdmin) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, WarmGoldMuted)
            ) {
                Text(
                    text = "Yardımcı Yönetici Yetki Sınırı: Şikâyetleri inceleyebilir ve kademeli ban verebilirsiniz. Ban kaldırma, ban süresi değiştirme, itiraz onayı ve yeni yönetici atama yalnızca Ana Yönetici hesabına aittir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Admin section selector
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Ban/Durum", "Şikâyet", "Gelen (${inbox.count { !it.isResolved }})", "Log").forEachIndexed { i, title ->
                FilterChip(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    label = { Text(title, maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_tab_$i"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = ObsidianCard,
                        labelColor = ChampagneWhite
                    )
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Main Admin Unlimited Tokens toggle
                if (isMainAdmin) {
                    GoldBorderCard(highlighted = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ana Yönetici Sınırsız Jeton", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                                Text("Yalnızca Ana Yönetici hesabına tanımlanabilir.", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                            }
                            Switch(
                                checked = profile.unlimitedAdminTokens,
                                onCheckedChange = onToggleUnlimitedTokens,
                                modifier = Modifier.testTag("admin_unlimited_tokens_switch")
                            )
                        }
                    }
                }

                // Player search & progressive ban (1h -> 3h -> 1d -> device review)
                GoldBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("OYUNCU İNCELEME & KADEMELİ BAN", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Text(
                            "Kademeli Ceza: 1. ihlal 1 saat • 2. ihlal 3 saat • 3. ihlal 1 gün • 4+ cihaz engeli değerlendirmesi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                        OutlinedTextField(
                            value = searchTarget,
                            onValueChange = { searchTarget = it },
                            label = { Text("Oyuncu Ara / Hedef Hesap") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = banReason,
                            onValueChange = { banReason = it },
                            label = { Text("İşlem Gerekçesi") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val activeBanText = if (profile.activeBanUntilMillis > System.currentTimeMillis()) {
                            "Aktif Yasaklama VAR (İhlal #${profile.banViolationCount})"
                        } else {
                            "Aktif yasaklama yok (Toplam ihlal kaydı: ${profile.banViolationCount})"
                        }
                        Text(activeBanText, style = MaterialTheme.typography.labelMedium, color = RoyalGold)

                        Button(
                            onClick = { onIssueProgressiveBan(searchTarget, banReason) },
                            colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_issue_ban_button")
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Kademeli Ban Uygula (1sa / 3sa / 1g)")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onToggleChatMute(1) },
                                border = BorderStroke(1.dp, RoyalGold),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("1sa Sohbet Kısıtla", color = BrightGold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onToggleChatMute(0) },
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Sohbet Kısıt. Kaldır", color = ChampagneWhite, maxLines = 1)
                            }
                        }

                        // MAIN ADMIN ONLY: Lift ban & modify ban duration
                        if (isMainAdmin) {
                            HorizontalDivider(color = ObsidianBorder)
                            Text("Ana Yönetici Özel Yetkileri", style = MaterialTheme.typography.labelLarge, color = SuccessEmerald)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = customBanHours,
                                    onValueChange = { customBanHours = it.filter(Char::isDigit) },
                                    label = { Text("Saat") },
                                    singleLine = true,
                                    modifier = Modifier.width(96.dp)
                                )
                                Button(
                                    onClick = { onChangeBanDuration(searchTarget, customBanHours.toIntOrNull() ?: 6) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_change_ban_duration")
                                ) {
                                    Text("Ban Süresi Değiştir")
                                }
                            }
                            Button(
                                onClick = { onLiftBan(searchTarget) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_lift_ban_button")
                            ) {
                                Text("Banı Kaldır (Yalnızca Ana Yönetici)")
                            }
                        }
                    }
                }
            }

            1 -> {
                // Reports (with limited context only) & Appeals
                GoldBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ŞİKÂYETLER (${reports.size})", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        if (reports.isEmpty()) {
                            Text("Bekleyen şikâyet kaydı yok.", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                        } else {
                            reports.forEach { rep ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianSurface)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("${rep.reportedPlayer} • ${rep.category} [${rep.status}]", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                                    Text("Şikâyet Eden: ${rep.reporterName} — ${rep.description}", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                                    if (rep.contextMessagesJson.isNotBlank()) {
                                        Text("Sınırlı Sohbet Bağlamı: ${rep.contextMessagesJson}", style = MaterialTheme.typography.labelSmall, color = MutedSand)
                                    }
                                    if (rep.status == "OPEN") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onResolveReport(rep, "ACTION_TAKEN", "İncelendi ve yaptırım uygulandı.") },
                                                colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite),
                                                modifier = Modifier.weight(1f).height(44.dp)
                                            ) { Text("İşlem Yap") }
                                            OutlinedButton(
                                                onClick = { onResolveReport(rep, "DISMISSED", "İhlal tespit edilmedi.") },
                                                modifier = Modifier.weight(1f).height(44.dp)
                                            ) { Text("Reddet", color = ChampagneWhite) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                GoldBorderCard(containerColor = ObsidianSurface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("BAN İTİRAZLARI (${appeals.size})", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                        if (appeals.isEmpty()) {
                            Text("Bekleyen itiraz yok.", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                        } else {
                            appeals.forEach { app ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ObsidianCard).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("${app.playerName} (İhlal #${app.violationLevel}) [${app.status}]", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                                    Text(app.appealText, style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                                    if (app.status == "PENDING" && isMainAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onResolveAppeal(app, true, "İtiraz haklı bulundu, ban kaldırıldı.") },
                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = ObsidianBlack),
                                                modifier = Modifier.weight(1f).height(44.dp)
                                            ) { Text("Onayla") }
                                            OutlinedButton(
                                                onClick = { onResolveAppeal(app, false, "Kayıtlar doğrulandı, ceza devam ediyor.") },
                                                modifier = Modifier.weight(1f).height(44.dp)
                                            ) { Text("Reddet", color = PenaltyCrimson) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Admin Inbox ("Yöneticiye Yaz")
                GoldBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("YÖNETİCİ GELEN KUTUSU (${inbox.size})", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        if (inbox.isEmpty()) {
                            Text("Henüz oyuncu mesajı yok.", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                        } else {
                            inbox.forEach { msg ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ObsidianSurface).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${msg.senderName} • ${msg.subject}", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                                    Text(msg.body, style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                                    if (msg.isResolved) {
                                        Text("Yanıtlandı: ${msg.adminReply}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                                    } else {
                                        val draft = replyDrafts[msg.id].orEmpty()
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(
                                                value = draft,
                                                onValueChange = { replyDrafts = replyDrafts + (msg.id to it) },
                                                placeholder = { Text("Oyun içi yanıt...") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    if (draft.isNotBlank()) {
                                                        onReplyInbox(msg, draft)
                                                        replyDrafts = replyDrafts - msg.id
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                                modifier = Modifier.height(48.dp)
                                            ) { Text("Yanıtla") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Assistant Admins (MAIN ADMIN ONLY) & Immutable Audit Log
                if (isMainAdmin) {
                    GoldBorderCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("YARDIMCI YÖNETİCİ ATAMA (ANA YÖNETİCİ)", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newAssistantName,
                                    onValueChange = { newAssistantName = it },
                                    label = { Text("Oyuncu Adı") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onAppointAssistant(newAssistantName)
                                        newAssistantName = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.height(48.dp).testTag("appoint_assistant_button")
                                ) { Text("Ata") }
                            }
                            assistants.forEach { a ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ObsidianSurface).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(a.displayName, style = MaterialTheme.typography.titleSmall, color = ChampagneWhite)
                                        Text("Atayan: ${a.assignedBy}", style = MaterialTheme.typography.labelSmall, color = MutedSand)
                                    }
                                    IconButton(onClick = { onRemoveAssistant(a) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Görevden Al", tint = PenaltyCrimson)
                                    }
                                }
                            }
                        }
                    }
                }

                GoldBorderCard(containerColor = ObsidianSurface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("YÖNETİCİ İŞLEM GEÇMİŞİ (${auditLog.size})", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                        if (auditLog.isEmpty()) {
                            Text("Henüz yönetici işlemi kaydedilmedi.", style = MaterialTheme.typography.bodySmall, color = MutedSand)
                        } else {
                            auditLog.take(25).forEach { entry ->
                                Text(
                                    "• [${entry.action}] ${entry.actorName} -> ${entry.target}: ${entry.details}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneWhite
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
