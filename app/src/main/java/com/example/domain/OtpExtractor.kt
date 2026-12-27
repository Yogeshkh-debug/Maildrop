package com.example.domain

object OtpExtractor {

    private val contextualPatterns = listOf(
        Regex("""(?i)(?:code|otp|pin|passcode|token|verification|verify|confirm|one[- ]time)[^0-9\n]{0,28}\b(\d{4,8})\b"""),
        Regex("""(?i)\b(\d{4,8})\b[^0-9\n]{0,22}(?:is your|verification|security|login|sign[- ]?in|otp|code)"""),
        Regex("""(?i)\b([A-Z0-9]{3}-[A-Z0-9]{3})\b"""),
        Regex("""(?i)\b(\d{3}[-\s]\d{3})\b""")
    )

    private val standaloneDigits = Regex("""\b(\d{4,8})\b""")
    private val ignoredYears = setOf("2023", "2024", "2025", "2026", "2027", "2028", "2029", "2030")

    fun extract(subject: String, textBody: String, intro: String = ""): String? {
        val combined = "$subject\n$intro\n$textBody"
        if (combined.isBlank()) return null

        for (pattern in contextualPatterns) {
            val match = pattern.find(combined)
            if (match != null) {
                val candidate = match.groupValues.getOrNull(1)?.trim()
                if (!candidate.isNullOrBlank()) {
                    val normalized = candidate.replace(" ", "")
                    if (normalized !in ignoredYears) {
                        return normalized
                    }
                }
            }
        }

        val lower = combined.lowercase()
        val looksLikeAuthMail = listOf(
            "verify", "verification", "code", "otp", "passcode", "login", "sign in", "sign-up", "signup", "confirm"
        ).any { lower.contains(it) }

        if (looksLikeAuthMail) {
            standaloneDigits.findAll(subject.ifBlank { intro })
                .map { it.groupValues[1] }
                .firstOrNull { it.length in 4..8 && it !in ignoredYears }
                ?.let { return it }
        }

        return null
    }
}
