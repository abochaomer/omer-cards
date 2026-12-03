package com.omer.cards.model

enum class AppUiTheme {
    LIGHT,
    GRAY,
    NIGHT
}

enum class CardTemplate {
    LINKEDIN_CLASSIC,
    EXECUTIVE_SPLIT,
    CONFERENCE_BADGE
}

enum class CardThemePreset(
    val bannerStart: Long,
    val bannerEnd: Long,
    val cardBg: Long,
    val surfaceBg: Long,
    val primaryText: Long,
    val secondaryText: Long,
    val accent: Long,
    val qrFg: Long,
    val qrBg: Long,
    val isDark: Boolean
) {
    LINKEDIN_LIGHT(
        bannerStart = 0xFF0A66C2,
        bannerEnd = 0xFF004182,
        cardBg = 0xFFFFFFFF,
        surfaceBg = 0xFFF1F5F9,
        primaryText = 0xFF0F172A,
        secondaryText = 0xFF475569,
        accent = 0xFF0A66C2,
        qrFg = 0xFF083B73,
        qrBg = 0xFFFFFFFF,
        isDark = false
    ),
    CLEAN_MINIMAL(
        bannerStart = 0xFF1E293B,
        bannerEnd = 0xFF334155,
        cardBg = 0xFFFFFFFF,
        surfaceBg = 0xFFF3F4F6,
        primaryText = 0xFF111827,
        secondaryText = 0xFF6B7280,
        accent = 0xFF2563EB,
        qrFg = 0xFF111827,
        qrBg = 0xFFFFFFFF,
        isDark = false
    ),
    OMER_EMERALD(
        bannerStart = 0xFF0F766E,
        bannerEnd = 0xFF115E59,
        cardBg = 0xFF111917,
        surfaceBg = 0xFF1A2623,
        primaryText = 0xFFE8EFEC,
        secondaryText = 0xFF93A39D,
        accent = 0xFF34D399,
        qrFg = 0xFF0B291B,
        qrBg = 0xFFFFFFFF,
        isDark = true
    ),
    LINKEDIN_DARK(
        bannerStart = 0xFF0A66C2,
        bannerEnd = 0xFF1D4ED8,
        cardBg = 0xFF111827,
        surfaceBg = 0xFF1F2937,
        primaryText = 0xFFF9FAFB,
        secondaryText = 0xFF9CA3AF,
        accent = 0xFF60A5FA,
        qrFg = 0xFF0F172A,
        qrBg = 0xFFFFFFFF,
        isDark = true
    ),
    ROYAL_GOLD(
        bannerStart = 0xFF2B2312,
        bannerEnd = 0xFF151318,
        cardBg = 0xFF14151B,
        surfaceBg = 0xFF1E2029,
        primaryText = 0xFFF7F4EB,
        secondaryText = 0xFFA8A29E,
        accent = 0xFFE5B84B,
        qrFg = 0xFF1C1917,
        qrBg = 0xFFFFFBEB,
        isDark = true
    ),
    INDIGO_EXEC(
        bannerStart = 0xFF4F46E5,
        bannerEnd = 0xFF7C3AED,
        cardBg = 0xFF131126,
        surfaceBg = 0xFF1E1B3A,
        primaryText = 0xFFF5F3FF,
        secondaryText = 0xFFA5B4FC,
        accent = 0xFF818CF8,
        qrFg = 0xFF1E1B4B,
        qrBg = 0xFFFFFFFF,
        isDark = true
    )
}

enum class QrDotStyle {
    ROUNDED,
    DOTS,
    CLASSIC
}

enum class CardQrTarget {
    VCARD,
    WHATSAPP,
    LINKEDIN,
    WEBSITE
}

data class BusinessCard(
    val id: String,
    val cardTitle: String = "",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val headlineBio: String = "",
    val location: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val linkedin: String = "",
    val website: String = "",
    val avatarPath: String? = null,
    val template: CardTemplate = CardTemplate.LINKEDIN_CLASSIC,
    val theme: CardThemePreset = CardThemePreset.LINKEDIN_LIGHT,
    val qrDotStyle: QrDotStyle = QrDotStyle.ROUNDED,
    val qrTarget: CardQrTarget = CardQrTarget.VCARD,
    val centerBadgeInQr: Boolean = true
) {
    fun isEmptyCard(): Boolean {
        return fullName.isBlank() && jobTitle.isBlank() && company.isBlank() &&
            phone.isBlank() && whatsapp.isBlank() && email.isBlank() &&
            linkedin.isBlank() && website.isBlank()
    }

    fun buildQrPayload(): String {
        if (isEmptyCard()) return "BEGIN:VCARD\nVERSION:3.0\nFN:Business Card\nEND:VCARD"
        return when (qrTarget) {
            CardQrTarget.WHATSAPP -> {
                val digits = whatsapp.ifBlank { phone }.filter { it.isDigit() }
                if (digits.isNotEmpty()) "https://wa.me/$digits" else buildVCardPayload()
            }
            CardQrTarget.LINKEDIN -> {
                val clean = linkedin.trim()
                when {
                    clean.isEmpty() -> buildVCardPayload()
                    clean.startsWith("http://") || clean.startsWith("https://") -> clean
                    else -> "https://www.linkedin.com/in/${clean.trimStart('@', '/')}"
                }
            }
            CardQrTarget.WEBSITE -> {
                val clean = website.trim()
                when {
                    clean.isEmpty() -> buildVCardPayload()
                    clean.startsWith("http://") || clean.startsWith("https://") -> clean
                    else -> "https://$clean"
                }
            }
            CardQrTarget.VCARD -> buildVCardPayload()
        }
    }

    fun buildVCardPayload(): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCARD")
        sb.appendLine("VERSION:3.0")
        val safeName = fullName.ifBlank { "Contact" }
        sb.appendLine("FN:$safeName")
        if (company.isNotBlank()) sb.appendLine("ORG:$company")
        if (jobTitle.isNotBlank()) sb.appendLine("TITLE:$jobTitle")
        if (phone.isNotBlank()) sb.appendLine("TEL;TYPE=CELL:$phone")
        if (whatsapp.isNotBlank() && whatsapp != phone) {
            sb.appendLine("TEL;TYPE=VOICE:$whatsapp")
        }
        if (email.isNotBlank()) sb.appendLine("EMAIL:$email")
        if (location.isNotBlank()) sb.appendLine("ADR:;;$location;;;;")
        if (website.isNotBlank()) {
            val url = if (website.startsWith("http")) website else "https://$website"
            sb.appendLine("URL:$url")
        } else if (linkedin.isNotBlank()) {
            val li = if (linkedin.startsWith("http")) linkedin
            else "https://linkedin.com/in/${linkedin.trimStart('@', '/')}"
            sb.appendLine("URL:$li")
        }
        sb.append("END:VCARD")
        return sb.toString()
    }

    fun initials(isArabic: Boolean = true): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> if (isArabic) "ب" else "BC"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts[0].take(1) + parts.last().take(1)).uppercase()
        }
    }
}

enum class QrKind {
    URL,
    WHATSAPP,
    WIFI,
    VCARD_QUICK,
    LOCATION,
    EMAIL,
    TEXT
}

enum class QrColorPalette(
    val fg: Long,
    val bg: Long
) {
    CLASSIC_BLACK(0xFF0F172A, 0xFFFFFFFF),
    LINKEDIN_BLUE(0xFF0A66C2, 0xFFFFFFFF),
    EMERALD_DARK(0xFF0D4A2B, 0xFFF4FBF7),
    ROYAL_INDIGO(0xFF312E81, 0xFFF5F3FF),
    BURGUNDY(0xFF7F1D1D, 0xFFFFF7ED),
    GOLD_DARK(0xFFE5B84B, 0xFF14151B)
}

data class SavedQrItem(
    val id: String,
    val kind: QrKind,
    val label: String,
    val payload: String,
    val dotStyle: QrDotStyle,
    val palette: QrColorPalette,
    val createdAt: Long
)
