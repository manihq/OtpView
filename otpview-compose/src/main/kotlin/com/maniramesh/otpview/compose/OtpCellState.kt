package com.maniramesh.otpview.compose

import androidx.compose.runtime.Immutable

/**
 * Everything a cell needs to draw itself.
 *
 * @property index position of the cell, starting at 0.
 * @property char the character to display, already masked if a mask is set. `null` when empty.
 * @property isActive the field has focus and the next character goes here.
 * @property isError the field is in the error state.
 * @property isEnabled the field is enabled.
 */
@Immutable
public data class OtpCellState(
    val index: Int,
    val char: Char?,
    val isActive: Boolean,
    val isError: Boolean,
    val isEnabled: Boolean,
) {
    val isFilled: Boolean get() = char != null
}
