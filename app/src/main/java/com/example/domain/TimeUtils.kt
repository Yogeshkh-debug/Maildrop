package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object TimeUtils {

    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss+00:00"
    )

    fun parseIsoToMillis(iso: String): Long {
        if (iso.isBlank()) return System.currentTimeMillis()
        val normalized = iso.trim()
            .replace(Regex("""\.(\d{3})\d+"""), ".$1")
        for (pattern in isoFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return System.currentTimeMillis()
    }

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSeconds = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 45 -> "Just now"
            diffSeconds < 3600 -> "${diffSeconds / 60}m ago"
            diffSeconds < 86_400 -> "${diffSeconds / 3600}h ago"
            diffSeconds < 172_800 -> "Yesterday"
            diffSeconds < 604_800 -> "${diffSeconds / 86_400}d ago"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    fun formatFullTimestamp(timestampMillis: Long): String {
        return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(timestampMillis))
    }

    fun formatCountdown(expiresAt: Long?, nowMillis: Long = System.currentTimeMillis()): String? {
        if (expiresAt == null) return null
        val remainingMs = expiresAt - nowMillis
        if (remainingMs <= 0L) return "Expired"
        val totalSeconds = remainingMs / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> String.format(Locale.US, "%02d:%02d", abs(minutes), abs(seconds))
        }
    }
}
