package com.liftlog.app.data.repository

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Source of "now", injectable so tests can control time. */
interface Clock {
    fun nowMillis(): Long

    /** Today's date in the device time zone. */
    fun today(): LocalDate =
        Instant.ofEpochMilli(nowMillis()).atZone(ZoneId.systemDefault()).toLocalDate()
}

@Singleton
class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
