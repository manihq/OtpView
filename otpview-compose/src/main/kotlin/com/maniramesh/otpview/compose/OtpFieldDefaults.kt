package com.maniramesh.otpview.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

public object OtpFieldDefaults {

    public val CellSize: DpSize = DpSize(48.dp, 56.dp)
    public val CellShape: Shape = RoundedCornerShape(12.dp)

    @Composable
    public fun colors(
        container: Color = Color.Transparent,
        text: Color = MaterialTheme.colorScheme.onSurface,
        border: Color = MaterialTheme.colorScheme.outline,
        activeBorder: Color = MaterialTheme.colorScheme.primary,
        filledBorder: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        errorBorder: Color = MaterialTheme.colorScheme.error,
        cursor: Color = MaterialTheme.colorScheme.primary,
    ): OtpFieldColors = OtpFieldColors(container, text, border, activeBorder, filledBorder, errorBorder, cursor)

    @Composable
    public fun textStyle(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )

    /**
     * The default cell: an outlined box with a blinking cursor when active.
     */
    @Composable
    public fun Cell(
        state: OtpCellState,
        modifier: Modifier = Modifier,
        size: DpSize = CellSize,
        shape: Shape = CellShape,
        colors: OtpFieldColors = OtpFieldDefaults.colors(),
        textStyle: TextStyle = OtpFieldDefaults.textStyle(),
        borderWidth: Dp = 1.dp,
        activeBorderWidth: Dp = 2.dp,
    ) {
        val borderColor by animateColorAsState(
            targetValue = colors.borderColor(state),
            label = "otpCellBorder",
        )
        val width = if (state.isActive) activeBorderWidth else borderWidth

        Box(
            modifier = modifier
                .size(size)
                .graphicsLayer { alpha = if (state.isEnabled) 1f else 0.38f }
                .background(colors.container, shape)
                .border(width, borderColor, shape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.char != null -> Text(
                    text = state.char.toString(),
                    style = textStyle,
                    color = colors.text,
                )
                state.isActive -> BlinkingCursor(color = colors.cursor)
            }
        }
    }

    /**
     * An underline-only cell, handy as a starting point for your own designs.
     */
    @Composable
    public fun UnderlineCell(
        state: OtpCellState,
        modifier: Modifier = Modifier,
        size: DpSize = DpSize(40.dp, 52.dp),
        colors: OtpFieldColors = OtpFieldDefaults.colors(),
        textStyle: TextStyle = OtpFieldDefaults.textStyle(),
    ) {
        val lineColor by animateColorAsState(colors.borderColor(state), label = "otpUnderline")

        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            if (state.char != null) {
                Text(text = state.char.toString(), style = textStyle, color = colors.text)
            } else if (state.isActive) {
                BlinkingCursor(color = colors.cursor)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(size.width)
                    .height(if (state.isActive) 2.dp else 1.dp)
                    .background(lineColor),
            )
        }
    }
}

@Immutable
public data class OtpFieldColors(
    val container: Color,
    val text: Color,
    val border: Color,
    val activeBorder: Color,
    val filledBorder: Color,
    val errorBorder: Color,
    val cursor: Color,
) {
    internal fun borderColor(state: OtpCellState): Color = when {
        state.isError -> errorBorder
        state.isActive -> activeBorder
        state.isFilled -> filledBorder
        else -> border
    }
}

@Composable
private fun BlinkingCursor(color: Color) {
    val transition = rememberInfiniteTransition(label = "otpCursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "otpCursorAlpha",
    )
    Box(
        modifier = Modifier
            .width(2.dp)
            .height(24.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(color),
    )
}
