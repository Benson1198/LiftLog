package com.liftlog.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.liftlog.app.ui.theme.Spacing

/** How far the button's face sits above its "edge", and how far it sinks when pressed. */
private val ButtonDepth = 4.dp

private val ButtonContentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)

/** The darker shade used for a chunky button's bottom edge, derived so it works with any palette. */
@Composable
private fun edgeOf(face: Color): Color = lerp(face, Color.Black, if (face.luminanceIsHigh()) 0.18f else 0.30f)

private fun Color.luminanceIsHigh(): Boolean = (red * 0.299f + green * 0.587f + blue * 0.114f) > 0.6f

/**
 * A button with a solid colored edge underneath that squashes when pressed, in the style of
 * Duolingo's buttons. All the public buttons below are thin wrappers that only choose colors.
 */
@Composable
private fun ChunkyButtonBase(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    face: Color,
    edge: Color,
    contentColor: Color,
    border: BorderStroke?,
    contentPadding: PaddingValues,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) ButtonDepth else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "buttonSink",
    )
    Box(modifier = modifier.padding(bottom = ButtonDepth), propagateMinConstraints = true) {
        // The edge: same shape, shifted down so only a sliver shows beneath the face.
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = ButtonDepth)
                .background(color = if (enabled) edge else Color.Transparent, shape = shape),
        )
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = face,
            contentColor = contentColor,
            border = border,
            interactionSource = interactionSource,
            modifier = Modifier
                .offset(y = sink)
                .heightIn(min = Spacing.MinTouchTarget),
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = Spacing.MinTouchTarget)
                            .padding(contentPadding),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun disabledFace(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

@Composable
private fun disabledContent(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

/** Primary action: the saturated brand color with a darker edge. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = ButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val face = MaterialTheme.colorScheme.primary
    ChunkyButtonBase(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        face = if (enabled) face else disabledFace(),
        edge = edgeOf(face),
        contentColor = if (enabled) MaterialTheme.colorScheme.onPrimary else disabledContent(),
        border = null,
        contentPadding = contentPadding,
        content = content,
    )
}

/** Secondary action: a tinted face with a darker edge. */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = ButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val face = MaterialTheme.colorScheme.secondaryContainer
    ChunkyButtonBase(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        face = if (enabled) face else disabledFace(),
        edge = edgeOf(face),
        contentColor = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else disabledContent(),
        border = null,
        contentPadding = contentPadding,
        content = content,
    )
}

/** Quiet action: a surface-colored face with an outline and an outline-colored edge. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = ButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    ChunkyButtonBase(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        face = MaterialTheme.colorScheme.surface,
        edge = outline,
        contentColor = if (enabled) MaterialTheme.colorScheme.primary else disabledContent(),
        border = BorderStroke(2.dp, outline),
        contentPadding = contentPadding,
        content = content,
    )
}

/** Floating action: a wide chunky pill with an icon and a label. */
@Composable
fun ExtendedFloatingActionButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val face = MaterialTheme.colorScheme.tertiary
    ChunkyButtonBase(
        onClick = onClick,
        modifier = modifier,
        enabled = true,
        shape = MaterialTheme.shapes.large,
        face = face,
        edge = edgeOf(face),
        contentColor = MaterialTheme.colorScheme.onTertiary,
        border = null,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    ) {
        icon()
        Box(modifier = Modifier.padding(start = Spacing.Small)) { text() }
    }
}
