package com.maniramesh.otpview

import android.graphics.Canvas
import android.graphics.RectF

/**
 * Draws the background of a single OTP cell: its box, underline, or whatever
 * shape you want. [OtpView] draws the character and cursor on top.
 *
 * Implement this for fully custom cells. For colour and size changes,
 * configuring [BoxCellRenderer] is usually enough.
 */
public fun interface CellRenderer {
    public fun draw(canvas: Canvas, bounds: RectF, state: CellState)
}

/**
 * What a cell looks like at draw time.
 *
 * @property index position of the cell, starting at 0.
 * @property isFilled the cell holds a character.
 * @property isActive the next character will go into this cell and the view has focus.
 * @property isError the view is in the error state, see [OtpView.isError].
 */
public data class CellState(
    val index: Int,
    val isFilled: Boolean,
    val isActive: Boolean,
    val isError: Boolean,
)
