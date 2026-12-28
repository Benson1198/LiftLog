package com.liftlog.app.data.repository

import javax.inject.Inject
import javax.inject.Singleton

/** Source of "now", injectable so tests can control time. */
interface Clock {
    fun nowMillis(): Long
}

@Singleton
class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
