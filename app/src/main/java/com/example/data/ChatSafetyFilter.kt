package com.example.data

data class SafetyCheckResult(
    val allowed: Boolean,
    val reason: String? = null
)

/**
 * Enforces chat safety rules:
 * - Blocks IBAN & bank account numbers
 * - Blocks real-money requests, EFT/Havale/Papara, betting offers, and PII solicitation
 */
object ChatSafetyFilter {

    private val ibanRegex = Regex("""(?i)\b[A-Z]{2}\s*\d{2}(?:[\s\-]?\d{4}){4,6}(?:[\s\-]?\d{1,4})?\b""")
    private val longDigitsRegex = Regex("""\b(?:\d[\s\-]?){14,26}\b""")
    private val phoneRegex = Regex("""(?:\+?90[\s\-]?)?0?5\d{2}[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}\b""")

    private val blockedKeywords = listOf(
        "iban",
        "havale",
        "eft",
        "papara",
        "fast ile",
        "hesap no",
        "hesap numarasi",
        "hesap numarası",
        "banka hesabi",
        "banka hesabı",
        "para gonder",
        "para gönder",
        "para yatir",
        "para yatır",
        "gercek para",
        "gerçek para",
        "nakde cevir",
        "nakde çevir",
        "bahis oyna",
        "bahis teklifi",
        "kripto gonder",
        "usdt",
        "tc kimlik",
        "kredi karti",
        "kredi kartı"
    )

    fun validateMessage(rawText: String): SafetyCheckResult {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return SafetyCheckResult(false, "Boş mesaj gönderilemez.")
        }
        val compactNoSpaces = text.replace("\\s+".toRegex(), "")
        if (ibanRegex.containsMatchIn(text) || Regex("""(?i)TR\d{24}""").containsMatchIn(compactNoSpaces)) {
            return SafetyCheckResult(
                false,
                "Güvenlik Kuralı: IBAN ve banka hesap bilgisi paylaşımı engellenmiştir."
            )
        }
        if (longDigitsRegex.containsMatchIn(text)) {
            return SafetyCheckResult(
                false,
                "Güvenlik Kuralı: Kart veya banka hesap numarası paylaşımı yasaktır."
            )
        }
        if (phoneRegex.containsMatchIn(text)) {
            return SafetyCheckResult(
                false,
                "Güvenlik Kuralı: Kişisel telefon numarası paylaşımı engellenmiştir."
            )
        }
        val normalized = text.lowercase()
        val matched = blockedKeywords.firstOrNull { normalized.contains(it) }
        if (matched != null) {
            return SafetyCheckResult(
                false,
                "Güvenlik Kuralı: Gerçek para, banka transferi veya bahis içerikli mesajlar yasaktır."
            )
        }
        return SafetyCheckResult(true)
    }
}
