package com.liftlog.app.domain.timer

import kotlinx.coroutines.flow.StateFlow

sealed interface RestTimerState {
    /** No countdown is showing. */
    data object Idle : RestTimerState

    /** Counting down; [endsAtMillis] is on the app clock, [totalMillis] is the length the ring is measured against. */
    data class Running(val endsAtMillis: Long, val totalMillis: Long) : RestTimerState

    /** The countdown reached zero and the alert was given; stays until dismissed or a new one starts. */
    data object Finished : RestTimerState
}

/**
 * The rest countdown that follows a set. One timer for the whole app, so it keeps running while
 * the user moves between screens. It does not survive the app process being killed.
 */
interface RestTimer {
    val state: StateFlow<RestTimerState>

    /** Starts (or restarts) a countdown of [seconds]. */
    fun start(seconds: Int)

    /** Moves the end of a running countdown by [deltaSeconds]; finishes it if that puts the end in the past. */
    fun adjust(deltaSeconds: Int)

    /** Cancels the countdown, or dismisses a finished one, without any alert. */
    fun stop()
}

/** What happens when a rest countdown ends (vibration). */
interface RestAlert {
    fun restFinished()
}
