package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatDuration(ms: Long): String {
        return when {
            ms < 1000L -> "${ms}ms"
            ms < 60_000L -> String.format(Locale.US, "%.2fs", ms / 1000.0)
            else -> String.format(Locale.US, "%dm %ds", ms / 60_000L, (ms % 60_000L) / 1000L)
        }
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d • HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }
}
