package com.maniramesh.otpview.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maniramesh.otpview.core.OtpInput
import com.maniramesh.otpview.core.OtpInputType
import kotlin.math.min

/**
 * An OTP input drawn as a row of cells.
 *
 * Built on a single [BasicTextField], so typing, keyboard suggestions and
 * pasted text all go through the same path. Pasted text such as
 * `"Your code is 482913"` is reduced to the code.
 *
 * ```
 * var code by rememberSaveable { mutableStateOf("") }
 * OtpField(
 *     value = code,
 *     onValueChange = { code = it },
 *     onComplete = { viewModel.verify(it) },
 *     autoFocus = true,
 * )
 * ```
 *
 * @param value the current code. Characters the field wouldn't accept are ignored.
 * @param onValueChange called with the new, already sanitised code.
 * @param length number of cells.
 * @param inputType which characters are accepted.
 * @param autoFocus request focus and open the keyboard on first composition.
 * @param mask shown instead of the real characters, e.g. `'•'`.
 * @param onComplete called once the code reaches [length].
 * @param cell draws one cell. Defaults to [OtpFieldDefaults.Cell]; pass your own for custom cells.
 */
@Composable
public fun OtpField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    inputType: OtpInputType = OtpInputType.Numeric,
    enabled: Boolean = true,
    isError: Boolean = false,
    autoFocus: Boolean = false,
    mask: Char? = null,
    cellSpacing: Dp = 8.dp,
    onComplete: (String) -> Unit = {},
    cell: @Composable (OtpCellState) -> Unit = { state -> OtpFieldDefaults.Cell(state) },
) {
    require(length > 0) { "length must be positive, was $length" }

    val code = remember(value, length, inputType) { OtpInput.sanitize(value, length, inputType) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    if (autoFocus) {
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    BasicTextField(
        // The caret is always at the end; cells don't have a meaningful caret position.
        value = TextFieldValue(code, selection = TextRange(code.length)),
        onValueChange = { incoming ->
            val next = OtpInput.resolve(code, incoming.text, length, inputType)
            if (next != code) {
                onValueChange(next)
                if (next.length == length) onComplete(next)
            }
        },
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .semantics {
                contentDescription = "One-time code, $length characters"
                if (isError) error("Invalid code")
            },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = when (inputType) {
                OtpInputType.Numeric -> KeyboardType.NumberPassword
                OtpInputType.Alphanumeric -> KeyboardType.Password
            },
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
        decorationBox = {
            // The inner text field is deliberately not drawn; the cells show the text.
            Row(horizontalArrangement = Arrangement.spacedBy(cellSpacing)) {
                val activeIndex = min(code.length, length - 1)
                repeat(length) { index ->
                    val char = code.getOrNull(index)
                    cell(
                        OtpCellState(
                            index = index,
                            char = if (char != null) mask ?: char else null,
                            isActive = isFocused && index == activeIndex && code.length < length,
                            isError = isError,
                            isEnabled = enabled,
                        ),
                    )
                }
            }
        },
    )
}
