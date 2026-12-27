package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfileEntity
import com.example.ui.components.GoldArtDecoDivider
import com.example.ui.components.GoldBorderCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyPolicyScreen(
    profile: PlayerProfileEntity,
    onBack: () -> Unit,
    onAcceptPolicy: () -> Unit,
    onClearChatHistory: () -> Unit,
    onResetAllLocalData: () -> Unit
) {
    var showClearChatDialog by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }

    val acceptedDateLabel = remember(profile.privacyPolicyAcceptedAtMillis) {
        if (profile.privacyPolicyAcceptedAtMillis <= 0L) null
        else SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
            .format(Date(profile.privacyPolicyAcceptedAtMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 700.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("privacy_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = BrightGold)
            }
            Icon(Icons.Default.Shield, contentDescription = null, tint = BrightGold, modifier = Modifier.size(26.dp))
            Column {
                Text("GİZLİLİK POLİTİKASI", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                Text("Full Cezalı 101 • Veri Koruma ve Şeffaflık", style = MaterialTheme.typography.labelSmall, color = MutedSand)
            }
        }

        // Acceptance Status Banner
        GoldBorderCard(highlighted = acceptedDateLabel == null) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (acceptedDateLabel != null) Icons.Default.CheckCircle else Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = if (acceptedDateLabel != null) SuccessEmerald else BrightGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (acceptedDateLabel != null) "Gizlilik Politikası Onaylandı" else "Gizlilik Politikası Onayı Bekleniyor",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (acceptedDateLabel != null) SuccessEmerald else BrightGold
                        )
                        Text(
                            text = if (acceptedDateLabel != null) {
                                "Son onay tarihi: $acceptedDateLabel (Sürüm 1.0)"
                            } else {
                                "Verilerinizin nasıl işlendiğini aşağıdan inceleyip onaylayabilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }
                if (acceptedDateLabel == null) {
                    Button(
                        onClick = onAcceptPolicy,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("accept_privacy_policy_button")
                    ) {
                        Text("Okudum ve Onaylıyorum")
                    }
                }
            }
        }

        // Policy Sections
        PolicySectionCard(
            title = "1. Toplanan ve Saklanan Veriler",
            bullets = listOf(
                "Profil Bilgileri: Oyuncu adı, biyografi ve Android Fotoğraf Seçici ile yalnızca sizin seçtiğiniz profil görseli referansı.",
                "Oyun ve İstatistik Verileri: 7 ellik Full Cezalı 101 maç geçmişi, haftalık kategori galibiyetleri, açılan masa temaları ve ücretsiz jeton/hediye hareket kayıtları.",
                "İzin Minimizasyonu: Uygulama geniş depolama izinleri (READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE) istemez; yalnızca izinsiz sistem Fotoğraf Seçici kullanılır."
            )
        )

        PolicySectionCard(
            title = "2. Depolama ve Sunucu Şeffaflığı",
            bullets = listOf(
                "Çevrimdışı Yerel Mod: Verileriniz yalnızca kendi cihazınızdaki yerel Room veritabanında saklanır; üçüncü taraf sunuculara aktarılmaz.",
                "Çevrimiçi Özellikler: Firebase / bulut sunucusu etkinleştirildiğinde yalnızca kimlik doğrulama, masa durumu, profil ve moderasyon verileri şifreli bağlantı üzerinden işlenir."
            )
        )

        PolicySectionCard(
            title = "3. Reklam ve Gerçek Para Politikası",
            bullets = listOf(
                "Uygulama tamamen ücretsizdir. Gerçek parayla bahis, jeton satışı veya jetonları nakde çevirme özelliği bulunmaz.",
                "Reklam SDK'sı kullanılmaz ve reklam amaçlı cihaz kimliği (AD_ID) toplanmaz."
            )
        )

        PolicySectionCard(
            title = "4. Sohbet Güvenliği ve Moderasyon Sınırları",
            bullets = listOf(
                "IBAN, banka hesap bilgisi, telefon numarası ve gerçek para/bahis teklifleri otomatik güvenlik filtresiyle engellenir.",
                "Sınırlı Şikâyet İncelemesi: Şikâyet durumunda tüm özel sohbet geçmişiniz yöneticilere açılmaz; yalnızca olayla ilgili sınırlı mesaj bağlamı incelenir.",
                "Tek Görüntülemelik Medya Sınırı: Tüm cihazlarda ekran görüntüsü alınmasını teknik olarak tamamen engellemek mümkün değildir; hassas bilgi paylaşmayınız."
            )
        )

        PolicySectionCard(
            title = "5. Yaş Sınırı ve Kullanıcı Hakları",
            bullets = listOf(
                "Full Cezalı 101, 18 yaş ve üzeri kullanıcılar için tasarlanmıştır.",
                "Aşağıdaki veri kontrolleri ile yerel sohbet geçmişinizi veya tüm cihaz verilerinizi istediğiniz an kalıcı olarak silebilirsiniz.",
                "Gizlilik talepleriniz için uygulama içindeki 'Yöneticiye Yaz' bölümünü e-posta gerekmeden kullanabilirsiniz."
            )
        )

        GoldArtDecoDivider()

        // Working User Data Controls (GDPR / KVKK right to erasure)
        GoldBorderCard(containerColor = ObsidianSurface) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("VERİ YÖNETİMİ VE SİLME HAKLARI", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                Text(
                    "Bu kontroller cihazınızdaki Room veritabanında gerçek silme işlemi uygular.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSand
                )
                OutlinedButton(
                    onClick = { showClearChatDialog = true },
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("privacy_clear_chat_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = BrightGold)
                    Spacer(Modifier.width(8.dp))
                    Text("Yerel Sohbet Geçmişini Temizle", color = BrightGold)
                }
                Button(
                    onClick = { showResetAllDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("privacy_reset_all_data_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tüm Yerel Verilerimi Sil ve Sıfırla")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Sohbet Geçmişi Silinsin mi?", color = BrightGold) },
            text = {
                Text(
                    "Masa içi ve kişisel sohbet alanındaki tüm yerel mesajlar cihazınızdan kalıcı olarak silinecek.",
                    color = ChampagneWhite,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChatHistory()
                        showClearChatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
                ) { Text("Temizle") }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) { Text("Vazgeç", color = MutedSand) }
            }
        )
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            containerColor = ObsidianCard,
            title = { Text("Tüm Yerel Veriler Silinsin mi?", color = PenaltyCrimson) },
            text = {
                Text(
                    "Profiliniz, oyun geçmişiniz, sohbet kayıtlarınız, şikâyet ve jeton kayıtlarınız silinecek ve başlangıç profiliyle sıfırlanacaktır.",
                    color = ChampagneWhite,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllLocalData()
                        showResetAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PenaltyCrimson, contentColor = ChampagneWhite)
                ) { Text("Evet, Sil") }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) { Text("Vazgeç", color = MutedSand) }
            }
        )
    }
}

@Composable
private fun PolicySectionCard(
    title: String,
    bullets: List<String>
) {
    GoldBorderCard(containerColor = ObsidianCard) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = RoyalGold)
            bullets.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall, color = ChampagneWhite)
            }
        }
    }
}
