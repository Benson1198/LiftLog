package com.liftlog.app.data.timer

import com.liftlog.app.data.repository.Clock
import com.liftlog.app.di.ApplicationScope
import com.liftlog.app.domain.timer.RestAlert
import com.liftlog.app.domain.timer.RestTimer
import com.liftlog.app.domain.timer.RestTimerState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Counts down against [clock] (not by counting ticks), so the remaining time stays right however
 * late a wake-up is. Everything is expected to run on one thread (the main dispatcher in the app).
 */
@Singleton
class RestTimerImpl @Inject constructor(
    private val clock: Clock,
    @ApplicationScope private val scope: CoroutineScope,
    private val alert: RestAlert,
) : RestTimer {

    private val _state = MutableStateFlow<RestTimerState>(RestTimerState.Idle)
    override val state: StateFlow<RestTimerState> = _state

    private var job: Job? = null

    override fun start(seconds: Int) {
        val total = seconds.coerceAtLeast(1) * MILLIS_PER_SECOND
        run(endsAtMillis = clock.nowMillis() + total, totalMillis = total)
    }

    override fun adjust(deltaSeconds: Int) {
        val running = _state.value as? RestTimerState.Running ?: return
        val delta = deltaSeconds * MILLIS_PER_SECOND
        val endsAt = running.endsAtMillis + delta
        if (endsAt <= clock.nowMillis()) {
            job?.cancel()
            finish()
        } else {
            run(endsAtMillis = endsAt, totalMillis = (running.totalMillis + delta).coerceAtLeast(MILLIS_PER_SECOND))
        }
    }

    override fun stop() {
        job?.cancel()
        _state.value = RestTimerState.Idle
    }

    private fun run(endsAtMillis: Long, totalMillis: Long) {
        job?.cancel()
        _state.value = RestTimerState.Running(endsAtMillis, totalMillis)
        job = scope.launch {
            while (true) {
                val remaining = endsAtMillis - clock.nowMillis()
                if (remaining <= 0L) break
                delay(remaining)
            }
            finish()
        }
    }

    private fun finish() {
        _state.value = RestTimerState.Finished
        alert.restFinished()
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
