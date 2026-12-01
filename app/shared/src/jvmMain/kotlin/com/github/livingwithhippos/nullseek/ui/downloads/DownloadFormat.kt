package com.github.livingwithhippos.nullseek.ui.downloads

import java.util.Locale

/** Sizes with one decimal from MB up, since download progress moves in small steps. */
fun formatBytes(bytes: Long): String {
    val units = listOf("KB", "MB", "GB", "TB")
    if (bytes < 1024) return "$bytes B"
    var value = bytes.toDouble() / 1024
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (unit == 0) "${value.toInt()} KB" else String.format(Locale.getDefault(), "%.1f %s", value, units[unit])
}

/** 45s, 12m 05s, 3h 20m. */
fun formatEta(seconds: Long): String =
    when {
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> String.format(Locale.ROOT, "%dm %02ds", seconds / 60, seconds % 60)
        else -> String.format(Locale.ROOT, "%dh %02dm", seconds / 3600, (seconds % 3600) / 60)
    }

/** Localized date and time, e.g. "29 Nov 2026, 10:14". */
fun formatTimestamp(millis: Long): String =
    java.time.format.DateTimeFormatter
        .ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM, java.time.format.FormatStyle.SHORT)
        .withLocale(Locale.getDefault())
        .withZone(java.time.ZoneId.systemDefault())
        .format(java.time.Instant.ofEpochMilli(millis))
