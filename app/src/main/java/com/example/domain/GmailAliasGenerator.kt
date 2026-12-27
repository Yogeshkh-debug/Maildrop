package com.example.domain

import kotlin.random.Random

object GmailAliasGenerator {

    private val gmailRegex = Regex("""^[a-zA-Z0-9._%+-]+@(?:gmail|googlemail)\.com$""", RegexOption.IGNORE_CASE)

    val smartPresets = listOf(
        "news", "shopping", "social", "deals", "downloads", "apps", "beta", "events"
    )

    fun isValidGmail(email: String): Boolean {
        val trimmed = email.trim()
        if (!gmailRegex.matches(trimmed)) return false
        val localPart = trimmed.substringBefore("@").substringBefore("+").replace(".", "")
        return localPart.length >= 2
    }

    fun normalizeBaseGmail(email: String): String {
        val trimmed = email.trim().lowercase()
        val rawLocal = trimmed.substringBefore("@").substringBefore("+")
        val cleanLocal = rawLocal.replace(".", "")
        return "$cleanLocal@gmail.com"
    }

    fun generatePlusAlias(baseGmail: String, tag: String): String {
        val normalized = normalizeBaseGmail(baseGmail)
        val local = normalized.substringBefore("@")
        val cleanTag = tag.trim().lowercase()
            .replace(Regex("""[^a-z0-9._-]"""), "")
            .trim('.', '-', '_')
            .ifBlank { "drop${Random.nextInt(100, 999)}" }
        return "$local+$cleanTag@gmail.com"
    }

    fun generateDotAlias(baseGmail: String, seedOffset: Int = 0): String {
        val normalized = normalizeBaseGmail(baseGmail)
        val local = normalized.substringBefore("@")
        if (local.length <= 1) return normalized

        val slots = local.length - 1
        // Limit bitmask search space so long usernames stay fast
        val effectiveSlots = slots.coerceAtMost(14)
        val maxCombinations = (1 shl effectiveSlots) - 1
        val mask = if (seedOffset > 0) {
            (seedOffset % maxCombinations).coerceAtLeast(1)
        } else {
            Random.nextInt(1, (maxCombinations + 1).coerceAtLeast(2))
        }

        val sb = StringBuilder()
        for (i in local.indices) {
            sb.append(local[i])
            if (i < effectiveSlots && ((mask shr i) and 1) == 1) {
                sb.append('.')
            }
        }
        return "$sb@gmail.com"
    }

    fun generateBatchDotAliases(baseGmail: String, count: Int = 6): List<String> {
        val normalized = normalizeBaseGmail(baseGmail)
        val local = normalized.substringBefore("@")
        if (local.length <= 1) return listOf(normalized)

        val slots = (local.length - 1).coerceAtMost(12)
        val maxCombos = (1 shl slots) - 1
        val target = count.coerceAtMost(maxCombos)
        val results = linkedSetOf<String>()

        var attempts = 0
        while (results.size < target && attempts < target * 8) {
            val mask = if (attempts < target) {
                ((attempts + 1) * 5 % maxCombos).coerceAtLeast(1)
            } else {
                Random.nextInt(1, maxCombos + 1)
            }
            val sb = StringBuilder()
            for (i in local.indices) {
                sb.append(local[i])
                if (i < slots && ((mask shr i) and 1) == 1) sb.append('.')
            }
            results.add("$sb@gmail.com")
            attempts++
        }
        return results.toList()
    }
}
