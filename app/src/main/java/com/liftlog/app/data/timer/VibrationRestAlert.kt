package com.liftlog.app.data.timer

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.liftlog.app.domain.timer.RestAlert
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Two short buzzes. Uses the normal VIBRATE permission, so there is no permission prompt. */
@Singleton
class VibrationRestAlert @Inject constructor(
    @ApplicationContext private val context: Context,
) : RestAlert {

    override fun restFinished() {
        val vibrator = vibrator() ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(PATTERN, NO_REPEAT))
    }

    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    private companion object {
        /** Wait, buzz, pause, buzz (milliseconds). */
        val PATTERN = longArrayOf(0L, 300L, 150L, 300L)
        const val NO_REPEAT = -1
    }
}
