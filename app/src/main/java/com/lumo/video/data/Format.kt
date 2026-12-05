package com.lumo.video.data

import java.util.Locale

/** Library filter chips. A video lands in exactly one; "All" shows everything. */
enum class Category(val label: String) { Movies("Movies"), Shows("Shows"), Downloads("Downloads"), Other("Other") }

private val episodePattern = Regex("""(?i)\bs\d{1,2}[\s._-]*e\d{1,3}\b|\bep(isode)?[\s._-]*\d+""")

/** shortcut: guesses from the file name and folder, no metadata lookup; good enough for local files. */
fun categorize(title: String, folder: String, durationMs: Long): Category = when {
    folder.lowercase(Locale.ROOT).startsWith("download") -> Category.Downloads
    episodePattern.containsMatchIn(title) -> Category.Shows
    durationMs >= 60 * 60_000L -> Category.Movies
    else -> Category.Other
}

/** "1:02:45", "45:10", "0:42". */
fun formatTime(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(Locale.US, h, m, s) else "%d:%02d".format(Locale.US, m, s)
}

fun formatSize(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.1f GB".format(Locale.US, bytes / 1e9)
    bytes >= 1_000_000 -> "%.0f MB".format(Locale.US, bytes / 1e6)
    else -> "%.0f KB".format(Locale.US, bytes / 1e3)
}

fun relativeAge(thenMs: Long, nowMs: Long): String {
    val days = ((nowMs - thenMs) / 86_400_000L).coerceAtLeast(0)
    return when {
        days == 0L -> "Added today"
        days == 1L -> "Added yesterday"
        days < 7 -> "$days days ago"
        days < 30 -> plural(days / 7, "week")
        days < 365 -> plural(days / 30, "month")
        else -> plural(days / 365, "year")
    }
}

private fun plural(n: Long, unit: String) = if (n == 1L) "1 $unit ago" else "$n ${unit}s ago"

/** Uses the short side so portrait clips get the same label as landscape ones. */
fun resolutionLabel(width: Int, height: Int): String? {
    val short = minOf(width, height)
    return when {
        short <= 0 -> null
        short >= 2160 -> "4K"
        short >= 1440 -> "2K"
        short >= 1080 -> "1080P"
        short >= 720 -> "720P"
        else -> "SD"
    }
}

fun cleanTitle(displayName: String): String =
    displayName.substringBeforeLast('.', displayName).replace('_', ' ').trim().ifEmpty { displayName }
