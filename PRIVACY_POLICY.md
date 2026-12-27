# Full Cezalı 101 — Gizlilik Politikası

**Son Güncelleme:** 26 Aralık 2026  
**Uygulama:** Full Cezalı 101 (Android)

Bu Gizlilik Politikası, **Full Cezalı 101** uygulamasını kullandığınızda verilerinizin nasıl işlendiğini, korunduğunu ve kullanıcı haklarınızı şeffaf biçimde açıklar.

## 1. Toplanan ve Saklanan Veriler
Full Cezalı 101, veri minimizasyonu ilkesiyle çalışır:
- **Profil ve Oyun Verileri:** Oyuncu adı, biyografi, Android Fotoğraf Seçici (Photo Picker) ile isteğe bağlı seçilen profil görseli referansı, oynanan/kazanılan 7 ellik oyun istatistikleri, haftalık kategori kayıtları, açılan masa temaları ve ücretsiz oyun içi jeton/hediye hareketleri.
- **Sohbet, Destek ve Moderasyon Kayıtları:** Masa/kişisel sohbet mesajları, "Yöneticiye Yaz" destek mesajları ve kullanıcı tarafından oluşturulan şikâyet/itiraz kayıtları.
- **İzin Minimizasyonu:** Uygulama geniş depolama izinleri (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES` vb.) talep etmez; medya seçimi yalnızca Android sistem Fotoğraf Seçici üzerinden yapılır.

## 2. Veri Depolama ve Sunucu Durumu
- Uygulama çevrimdışı yerel motor modunda çalışırken tüm veriler yalnızca cihazınızdaki yerel veritabanında (SQLite/Room) saklanır ve üçüncü taraflara aktarılmaz.
- Çevrimiçi çok oyunculu masa ve Google ile Giriş altyapısı etkinleştirildiğinde yalnızca kimlik doğrulama, gerçek zamanlı masa durumu, profil ve moderasyon verileri şifreli bağlantı üzerinden bulut veritabanında işlenir.

## 3. Reklam, Ödeme ve Gerçek Para Politikası
- Full Cezalı 101 tamamen ücretsiz bir oyundur. Gerçek parayla bahis, jeton satın alma veya oyun içi jetonları gerçek paraya çevirme özelliği bulunmaz.
- Uygulamada reklam SDK'sı kullanılmaz ve reklam hedefleme amacıyla reklam kimliği (`AD_ID`) toplanmaz.

## 4. Sohbet Güvenliği ve Özel Hayatın Korunması
- Sohbet alanlarında IBAN, banka hesap numarası, telefon numarası, gerçek para veya bahis talepleri otomatik güvenlik filtresiyle engellenir.
- **Sınırlı Moderasyon İncelemesi:** Bir oyuncu şikâyet edildiğinde tüm özel sohbet geçmişi yöneticilere açılmaz; yalnızca şikâyete konu olayın anlaşılması için gerekli sınırlı mesaj bağlamı yetkili yöneticiler tarafından incelenir.
- **Tek Görüntülemelik Medya Sınırı:** Tüm cihaz ve işletim sistemlerinde ekran görüntüsü alınmasını tamamen engellemek teknik olarak mümkün değildir. Lütfen hassas veya kişisel verilerinizi paylaşmayınız.

## 5. Yaş Sınırı
Uygulama 18 yaş ve üzeri kullanıcılar için tasarlanmıştır; çocuklara yönelik değildir.

## 6. Kullanıcı Hakları ve Veri Silme
Uygulama içindeki **Gizlilik Politikası ve Veri Yönetimi** ekranından:
- Gizlilik politikasını inceleyebilir ve onay durumunuzu görebilirsiniz.
- Yerel sohbet geçmişinizi tek dokunuşla kalıcı olarak temizleyebilirsiniz.
- Tüm yerel profil, oyun geçmişi ve kayıtlarınızı cihazınızdan kalıcı olarak silebilirsiniz.
- Herhangi bir gizlilik veya moderasyon talebi için uygulama içindeki **Yöneticiye Yaz** bölümünü e-posta gerekmeden kullanabilirsiniz.
