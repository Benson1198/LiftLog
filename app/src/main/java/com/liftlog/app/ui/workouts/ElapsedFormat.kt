package com.liftlog.app.ui.workouts

import java.util.Locale

/** Whole minutes in [millis], never negative. Used for short summaries such as "52 min". */
fun durationMinutes(millis: Long): Long = millis.coerceAtLeast(0L) / 60_000L

/** Formats a duration as "42:18", or "1:02:18" once it passes an hour. Negative values show as zero. */
fun formatElapsed(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}
