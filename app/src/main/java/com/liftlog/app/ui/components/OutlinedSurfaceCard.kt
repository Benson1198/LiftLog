package com.liftlog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val CardEdge = 3.dp

/**
 * The card used across workout screens: a surface with a thick outline and a slightly thicker
 * "ledge" along the bottom, like a chunky tile. Pass [onClick] to make the whole card tappable.
 */
@Composable
fun OutlinedSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val outline = MaterialTheme.colorScheme.outlineVariant
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val border = BorderStroke(width = 2.dp, color = outline)
    Box(modifier = modifier.fillMaxWidth().padding(bottom = CardEdge)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = CardEdge)
                .background(color = outline, shape = shape),
        )
        if (onClick != null) {
            Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) {
                content()
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) {
                content()
            }
        }
    }
}
