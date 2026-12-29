package com.liftlog.app.domain.model

/** Whether the rest countdown starts after a set, and how long it runs by default. */
data class RestTimerSettings(
    val enabled: Boolean = RestTimerRules.DEFAULT_ENABLED,
    val seconds: Int = RestTimerRules.DEFAULT_SECONDS,
)

object RestTimerRules {
    const val DEFAULT_ENABLED = true
    const val DEFAULT_SECONDS = 90
    const val MIN_SECONDS = 15
    const val MAX_SECONDS = 600

    /** The default rest time and the +/- buttons move in steps of this many seconds. */
    const val STEP_SECONDS = 15

    fun clampSeconds(seconds: Int): Int = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)
}
