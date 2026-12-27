package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.GoldBorderCard
import com.example.ui.theme.*

@Composable
fun SocialAndChatScreen(
    profile: PlayerProfileEntity,
    personalMessages: List<ChatMessageEntity>,
    adminInboxMessages: List<AdminInboxMessageEntity>,
    myReports: List<ModerationReportEntity>,
    hasActiveTableToReturn: Boolean,
    onReturnToTable: () -> Unit,
    onToggleFriendRequests: (Boolean) -> Unit,
    onSendPersonalMessage: (String, String?, Boolean) -> Unit,
    onMarkViewOnceOpened: (Long) -> Unit,
    onSendWriteToAdmin: (String, String) -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onSubmitBanAppeal: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Sohbet & Güvenlik, 1: Yöneticiye Yaz, 2: Şikâyet & İtiraz
    var draftText by remember { mutableStateOf("") }
    var pendingMediaUri by remember { mutableStateOf<String?>(null) }
    var isViewOnce by remember { mutableStateOf(false) }
    var viewingOnceMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }

    // Write to Admin state
    var adminSubject by remember { mutableStateOf("") }
    var adminBody by remember { mutableStateOf("") }

    // Report & Appeal state
    var reportedPlayer by remember { mutableStateOf("") }
    var reportCategory by remember { mutableStateOf("Sohbet Kural İhlali / Taciz") }
    var reportDesc by remember { mutableStateOf("") }
    var appealText by remember { mutableStateOf("") }

    // Zero-permission Photo Picker for normal or view-once photo sharing
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingMediaUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasActiveTableToReturn) {
            Button(
                onClick = onReturnToTable,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("return_to_table_landscape")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Masaya Dön (Yatay Konuma Geç)")
            }
        }

        Text("SOHBET, GÜVENLİK & DESTEK", style = MaterialTheme.typography.headlineLarge, color = BrightGold)

        // Friend requests setting (Default ON, user can disable)
        GoldBorderCard(containerColor = ObsidianSurface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arkadaşlık İstekleri", style = MaterialTheme.typography.titleSmall, color = ChampagneWhite)
                    Text(
                        "Varsayılan olarak açıktır. Çevrimiçi arkadaş listesi sunucu bağlandığında senkronize olur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
                Switch(
                    checked = profile.friendRequestsEnabled,
                    onCheckedChange = onToggleFriendRequests,
                    modifier = Modifier.testTag("friend_requests_switch")
                )
            }
        }

        // Section Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            val tabs = listOf("Sohbet", "Yöneticiye Yaz", "Şikâyet/İtiraz")
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("social_tab_$idx"),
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
                // Safety & View-Once Screenshot Disclaimer
                GoldBorderCard(containerColor = ObsidianSurface) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Sohbet Güvenlik Kuralları & Medya Bildirimi", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Text(
                            "• IBAN, banka hesap numarası, telefon numarası ve gerçek para/bahis teklifleri otomatik olarak engellenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneWhite
                        )
                        Text(
                            "• Tek Görüntülemelik Fotoğraf Sınırı: Tüm cihazlarda ekran görüntüsü alınmasını tamamen engellemek teknik olarak mümkün değildir. Hassas/özel bilgi paylaşmayınız.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                        Text(
                            "• Sesli sohbet ve gerçek zamanlı arkadaş sohbeti için çevrimiçi sunucu bağlantısı gerekir. Aşağıdaki alan güvenlik filtresini ve tek görüntülemelik fotoğraf akışını yerel olarak çalıştırır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }

                // Messages list
                GoldBorderCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kişisel Sohbet Akışı (Dikey Mod)", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                        if (personalMessages.isEmpty()) {
                            Text(
                                "Henüz mesaj yok. Bir mesaj veya fotoğraf göndererek güvenlik filtresini deneyebilirsiniz (ör. IBAN yazmayı deneyin).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSand
                            )
                        } else {
                            personalMessages.takeLast(15).forEach { msg ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianSurface)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = BrightGold)
                                    if (msg.messageText.isNotBlank()) {
                                        Text(msg.messageText, style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                                    }
                                    if (msg.mediaUri != null) {
                                        if (msg.isViewOnceMedia) {
                                            if (msg.hasBeenViewed) {
                                                Text(
                                                    "Tek görüntülemelik fotoğraf açıldı ve gizlendi.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedSand
                                                )
                                            } else {
                                                OutlinedButton(
                                                    onClick = {
                                                        viewingOnceMessage = msg
                                                        onMarkViewOnceOpened(msg.id)
                                                    },
                                                    border = BorderStroke(1.dp, BrightGold),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Tek Görüntülemelik Fotoğrafı Aç", color = BrightGold)
                                                }
                                            }
                                        } else {
                                            AsyncImage(
                                                model = msg.mediaUri,
                                                contentDescription = "Gönderilen fotoğraf",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (pendingMediaUri != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isViewOnce, onCheckedChange = { isViewOnce = it })
                                    Text("Tek görüntülemelik fotoğraf", style = MaterialTheme.typography.bodySmall, color = BrightGold)
                                }
                                TextButton(onClick = { pendingMediaUri = null }) {
                                    Text("Kaldır", color = PenaltyCrimson)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("chat_photo_picker")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Fotoğraf Ekle", tint = RoyalGold)
                            }
                            OutlinedTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                placeholder = { Text("Mesaj yazın...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("chat_message_input")
                            )
                            IconButton(
                                onClick = {
                                    onSendPersonalMessage(draftText, pendingMediaUri, isViewOnce)
                                    draftText = ""
                                    pendingMediaUri = null
                                    isViewOnce = false
                                },
                                modifier = Modifier.testTag("chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gönder", tint = BrightGold)
                            }
                        }
                    }
                }
            }

            1 -> {
                // Yöneticiye Yaz (No email required!)
                GoldBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("YÖNETİCİYE YAZ (E-POSTA GEREKMEZ)", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Text(
                            "Mesajınız doğrudan yönetici panelindeki özel gelen kutusuna düşer ve yanıt oyun içinden iletilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                        OutlinedTextField(
                            value = adminSubject,
                            onValueChange = { adminSubject = it },
                            label = { Text("Konu") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_inbox_subject")
                        )
                        OutlinedTextField(
                            value = adminBody,
                            onValueChange = { adminBody = it },
                            label = { Text("Mesajınız") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("admin_inbox_body")
                        )
                        Button(
                            onClick = {
                                onSendWriteToAdmin(adminSubject, adminBody)
                                adminSubject = ""
                                adminBody = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_inbox_send")
                        ) {
                            Text("Yöneticiye Gönder")
                        }
                    }
                }

                if (adminInboxMessages.isNotEmpty()) {
                    GoldBorderCard(containerColor = ObsidianSurface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Gönderilen Mesajlar & Yönetici Yanıtları", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                            adminInboxMessages.forEach { msg ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianCard)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(msg.subject, style = MaterialTheme.typography.labelLarge, color = BrightGold)
                                    Text(msg.body, style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
                                    if (msg.adminReply.isNotBlank()) {
                                        Text("Yönetici Yanıtı: ${msg.adminReply}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                                    } else {
                                        Text("Durum: Yönetici incelemesinde", style = MaterialTheme.typography.labelSmall, color = MutedSand)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Report & Ban Appeal
                GoldBorderCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("OYUNCU ŞİKÂYET ET", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Text(
                            "Şikâyet oluşturulduğunda tüm özel sohbet geçmişiniz değil, yalnızca olayla ilgili sınırlı bağlam yetkili yöneticilere açılır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                        OutlinedTextField(
                            value = reportedPlayer,
                            onValueChange = { reportedPlayer = it },
                            label = { Text("Şikâyet Edilen Oyuncu") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val cats = listOf("Sohbet Kural İhlali / Taciz", "Hile Şüphesi", "Para / IBAN Talebi")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            cats.forEach { cat ->
                                FilterChip(
                                    selected = reportCategory == cat,
                                    onClick = { reportCategory = cat },
                                    label = { Text(cat.substringBefore(" /"), maxLines = 1) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = reportDesc,
                            onValueChange = { reportDesc = it },
                            label = { Text("Olay Açıklaması") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val limitedContext = personalMessages.takeLast(3)
                                    .joinToString(" | ") { "${it.senderName}: ${it.messageText}" }
                                onSubmitReport(reportedPlayer, reportCategory, reportDesc, limitedContext)
                                reportedPlayer = ""
                                reportDesc = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_report_button")
                        ) {
                            Text("Şikâyeti İlet")
                        }
                    }
                }

                if (myReports.isNotEmpty()) {
                    GoldBorderCard(containerColor = ObsidianSurface) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Şikâyet Durum Bildirimleriniz", style = MaterialTheme.typography.titleSmall, color = RoyalGold)
                            myReports.forEach { rep ->
                                Text(
                                    "• ${rep.reportedPlayer} (${rep.status})${if (rep.resolutionNote.isNotBlank()) " — Sonuç: ${rep.resolutionNote}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneWhite
                                )
                            }
                        }
                    }
                }

                GoldBorderCard(containerColor = ObsidianSurface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("YANLIŞ BAN / CEZA İTİRAZI", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        OutlinedTextField(
                            value = appealText,
                            onValueChange = { appealText = it },
                            label = { Text("İtiraz Gerekçeniz") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSubmitBanAppeal(appealText)
                                appealText = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = ChampagneWhite),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_appeal_button")
                        ) {
                            Text("İtiraz Gönder")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    // View-once photo modal
    viewingOnceMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewingOnceMessage = null },
            containerColor = ObsidianCard,
            title = { Text("Tek Görüntülemelik Fotoğraf", color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = msg.mediaUri,
                        contentDescription = "Tek görüntülemelik fotoğraf",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text(
                        "Bu pencere kapandığında fotoğraf sohbet akışında tekrar açılamayacaktır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingOnceMessage = null }) { Text("Kapat", color = BrightGold) }
            }
        )
    }
}
