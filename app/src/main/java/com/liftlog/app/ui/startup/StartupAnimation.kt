package com.liftlog.app.ui.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BADGE_SIZE = 140.dp
private val LETTER_RISE = 18.dp
private const val ROTATION_START = -150f
private const val BAR_SCALE_START = 0.3f
private const val PULSE_PEAK = 1.12f
private const val LETTER_OVERLAP = 3f

private const val BAR_DELAY_MILLIS = 150L
private const val TITLE_DELAY_MILLIS = 450L
private const val TITLE_MILLIS = 450
private const val PULSE_UP_MILLIS = 110
private const val HOLD_MILLIS = 150L
private const val EXIT_MILLIS = 260

/**
 * The short animation shown each time the app starts: the icon's barbell spins into place on its badge,
 * gives a quick "lift", and the name pops up letter by letter. A tap skips it.
 */
@Composable
fun StartupAnimation(onFinished: () -> Unit) {
    val badgeScale = remember { Animatable(0f) }
    val barScale = remember { Animatable(BAR_SCALE_START) }
    val barRotation = remember { Animatable(ROTATION_START) }
    val title = remember { Animatable(0f) }
    val pulse = remember { Animatable(1f) }
    val visible = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { badgeScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)) }
            launch {
                delay(BAR_DELAY_MILLIS)
                barScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
            }
            launch {
                delay(BAR_DELAY_MILLIS)
                barRotation.animateTo(0f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium))
            }
            launch {
                delay(TITLE_DELAY_MILLIS)
                title.animateTo(1f, tween(TITLE_MILLIS, easing = FastOutSlowInEasing))
            }
        }
        pulse.animateTo(PULSE_PEAK, tween(PULSE_UP_MILLIS))
        pulse.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        delay(HOLD_MILLIS)
        visible.animateTo(0f, tween(EXIT_MILLIS))
        onFinished()
    }

    val name = stringResource(R.string.app_name)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = visible.value }
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures { onFinished() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(
                modifier = Modifier
                    .size(BADGE_SIZE)
                    .graphicsLayer {
                        val scale = badgeScale.value * pulse.value
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape),
            ) {
                // Decorative: the name appears right below.
                Image(painter = painterResource(R.drawable.ic_launcher_bg), contentDescription = null, modifier = Modifier.fillMaxSize())
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = barScale.value
                            scaleY = barScale.value
                            rotationZ = barRotation.value
                        },
                )
            }
            Row {
                name.forEachIndexed { index, letter ->
                    // Each letter starts a little after the one before it.
                    val progress = (title.value * (name.length + LETTER_OVERLAP) - index).coerceIn(0f, 1f)
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .graphicsLayer {
                                alpha = progress
                                translationY = (1f - progress) * LETTER_RISE.toPx()
                            },
                    )
                }
            }
        }
    }
}
