package com.maniramesh.otpview

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.annotation.Px

/**
 * The default [CellRenderer]: a rounded box or an underline whose stroke
 * changes colour with the cell state.
 */
public class BoxCellRenderer(
    public var shape: Shape = Shape.Box,
    @Px public var cornerRadius: Float = 0f,
    @Px public var strokeWidth: Float = 0f,
    @Px public var activeStrokeWidth: Float = 0f,
    @ColorInt public var fillColor: Int = 0,
    @ColorInt public var strokeColor: Int = 0,
    @ColorInt public var activeStrokeColor: Int = 0,
    @ColorInt public var filledStrokeColor: Int = 0,
    @ColorInt public var errorColor: Int = 0,
) : CellRenderer {

    public enum class Shape { Box, Underline }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val strokeBounds = RectF()

    override fun draw(canvas: Canvas, bounds: RectF, state: CellState) {
        strokePaint.color = strokeColorFor(state)
        strokePaint.strokeWidth = if (state.isActive) activeStrokeWidth else strokeWidth

        when (shape) {
            Shape.Box -> drawBox(canvas, bounds)
            Shape.Underline -> drawUnderline(canvas, bounds)
        }
    }

    private fun drawBox(canvas: Canvas, bounds: RectF) {
        if (fillColor != 0) {
            fillPaint.color = fillColor
            canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, fillPaint)
        }
        // Inset by half the stroke so the outline stays inside the cell.
        val inset = strokePaint.strokeWidth / 2f
        strokeBounds.set(bounds)
        strokeBounds.inset(inset, inset)
        canvas.drawRoundRect(strokeBounds, cornerRadius, cornerRadius, strokePaint)
    }

    private fun drawUnderline(canvas: Canvas, bounds: RectF) {
        val y = bounds.bottom - strokePaint.strokeWidth / 2f
        canvas.drawLine(bounds.left, y, bounds.right, y, strokePaint)
    }

    @ColorInt
    private fun strokeColorFor(state: CellState): Int = when {
        state.isError -> errorColor
        state.isActive -> activeStrokeColor
        state.isFilled -> filledStrokeColor
        else -> strokeColor
    }
}
