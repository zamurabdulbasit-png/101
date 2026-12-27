package com.example.data

enum class GiftItem(
    val id: String,
    val title: String,
    val priceTokens: Long,
    val isAnimated: Boolean,
    val description: String
) {
    CAY("cay", "Çay", 1_000L, false, "Masa sohbetinin vazgeçilmez sıcak ikramı"),
    SURPRIZ_KUTU("surpriz_kutu", "Sürpriz Kutu", 5_000L, false, "Altın kurdeleli gizemli masa hediyesi"),
    ALTIN_TAC("altin_tac", "Altın Taç", 10_000L, false, "Usta oyunculara layık kraliyet tacı"),
    GUL_DEMETI("gul_demeti", "Gül Demeti", 25_000L, false, "Zarif siyah-altın kurdeleli gül buketi"),
    KUKREYEN_ASLAN("kukreyen_aslan", "Kükreyen Aslan", 70_000L, false, "Masanın gücünü simgeleyen altın aslan"),
    UCAK("ucak", "Uçak", 100_000L, false, "VIP özel jet masa selamı"),
    SAHTE_OKEY("sahte_okey", "Sahte Okey", 500_000L, false, "Koleksiyonluk altın işlemeli sahte okey"),
    YURUYEN_KEDI("yuruyen_kedi", "Yürüyen Kedi", 1_000_000L, true, "Özel animasyonlu efsanevi siyah-altın yürüyen kedi")
}

enum class AdminRole(val label: String) {
    PLAYER("Oyuncu"),
    ASSISTANT_ADMIN("Yardımcı Yönetici"),
    MAIN_ADMIN("Ana Yönetici");

    companion object {
        fun fromString(value: String): AdminRole = entries.firstOrNull { it.name == value } ?: PLAYER
    }
}

enum class BanEscalation(val violationNumber: Int, val label: String, val durationMillis: Long) {
    FIRST_1H(1, "1. İhlal — 1 Saat Yasaklama", 3_600_000L),
    SECOND_3H(2, "2. İhlal — 3 Saat Yasaklama", 10_800_000L),
    THIRD_1D(3, "3. İhlal — 1 Gün Yasaklama", 86_400_000L),
    DEVICE_REVIEW(4, "4+ Tekrarlı Ciddi İhlal — Cihaz Engeli Değerlendirmesi", 604_800_000L);

    companion object {
        fun forViolationCount(count: Int): BanEscalation = when {
            count <= 1 -> FIRST_1H
            count == 2 -> SECOND_3H
            count == 3 -> THIRD_1D
            else -> DEVICE_REVIEW
        }
    }
}
