package com.maniramesh.otpview

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.text.InputFilter
import android.text.InputType
import android.text.Spanned
import android.text.TextPaint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.inputmethod.InputMethodManager
import androidx.annotation.ColorInt
import androidx.annotation.Px
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat
import com.maniramesh.otpview.core.OtpInput
import com.maniramesh.otpview.core.OtpInputType
import kotlin.math.max
import kotlin.math.min

/**
 * An OTP input drawn as a row of cells.
 *
 * This is a single [AppCompatEditText] that draws its own cells, not one
 * EditText per digit. That means the keyboard, paste, SMS autofill,
 * accessibility and state saving behave like a normal text field, and there's
 * no focus juggling between views.
 *
 * ```xml
 * <com.maniramesh.otpview.OtpView
 *     android:id="@+id/otp"
 *     android:layout_width="wrap_content"
 *     android:layout_height="wrap_content"
 *     android:textSize="22sp"
 *     app:otp_length="6"
 *     app:otp_autoFocus="true" />
 * ```
 */
public class OtpView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.editTextStyle,
) : AppCompatEditText(context, attrs, defStyleAttr) {

    public fun interface OnCompleteListener {
        public fun onComplete(code: String)
    }

    /** Number of cells. Shortening it truncates the current text. */
    public var otpLength: Int = DEFAULT_LENGTH
        set(value) {
            require(value > 0) { "otpLength must be positive, was $value" }
            field = value
            applyFilters()
            text?.let { current ->
                if (current.length > value) setText(current.subSequence(0, value))
            }
            requestLayout()
            invalidate()
        }

    public var otpInputType: OtpInputType = OtpInputType.Numeric
        set(value) {
            field = value
            applyInputType()
            applyFilters()
        }

    /** Shown instead of the real characters, e.g. `'•'`. `null` shows the code. */
    public var mask: Char? = null
        set(value) {
            field = value
            applyInputType()
            invalidate()
        }

    /** Error state. Cleared automatically on the next edit. */
    public var isError: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    /** Request focus and open the keyboard when the view is attached. */
    public var autoFocus: Boolean = false

    /** Draws each cell's background. Replace it for fully custom cells. */
    public var cellRenderer: CellRenderer = BoxCellRenderer()
        set(value) {
            field = value
            invalidate()
        }

    @Px public var cellWidth: Float = dp(48f)
        set(value) { field = value; requestLayout(); invalidate() }

    @Px public var cellHeight: Float = dp(56f)
        set(value) { field = value; requestLayout(); invalidate() }

    @Px public var cellSpacing: Float = dp(8f)
        set(value) { field = value; requestLayout(); invalidate() }

    public var showCursor: Boolean = true
        set(value) { field = value; restartCursorBlink() }

    @ColorInt public var cursorColor: Int = 0
        set(value) { field = value; invalidate() }

    @Px public var cursorWidth: Float = dp(2f)
        set(value) { field = value; invalidate() }

    /** The current code. May be shorter than [otpLength]. */
    public val code: String
        get() = text?.toString().orEmpty()

    private var onCompleteListener: OnCompleteListener? = null
    private var lastCompletedCode: String? = null

    private val charPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fontMetrics = Paint.FontMetrics()
    private val cellBounds = RectF()

    private var cursorBlinkOn = true
    private val blinkRunnable = object : Runnable {
        override fun run() {
            cursorBlinkOn = !cursorBlinkOn
            invalidate()
            postDelayed(this, CURSOR_BLINK_MS)
        }
    }

    // TextView calls overridable methods from its constructor, before this class
    // has initialised its fields. Overrides check this flag and bail out until then.
    private var ready = false

    init {
        val accent = themeColor(android.R.attr.colorPrimary, DEFAULT_ACCENT)
        val outline = themeColor(android.R.attr.colorControlNormal, DEFAULT_OUTLINE)

        val a = context.obtainStyledAttributes(attrs, R.styleable.OtpView, defStyleAttr, 0)
        try {
            otpLength = a.getInt(R.styleable.OtpView_otp_length, DEFAULT_LENGTH)
            otpInputType = OtpInputType.entries[a.getInt(R.styleable.OtpView_otp_inputType, 0)]
            autoFocus = a.getBoolean(R.styleable.OtpView_otp_autoFocus, false)
            mask = a.getString(R.styleable.OtpView_otp_mask)?.firstOrNull()

            cellWidth = a.getDimension(R.styleable.OtpView_otp_cellWidth, cellWidth)
            cellHeight = a.getDimension(R.styleable.OtpView_otp_cellHeight, cellHeight)
            cellSpacing = a.getDimension(R.styleable.OtpView_otp_cellSpacing, cellSpacing)

            cellRenderer = BoxCellRenderer(
                shape = BoxCellRenderer.Shape.entries[a.getInt(R.styleable.OtpView_otp_cellShape, 0)],
                cornerRadius = a.getDimension(R.styleable.OtpView_otp_cellCornerRadius, dp(12f)),
                strokeWidth = a.getDimension(R.styleable.OtpView_otp_cellStrokeWidth, dp(1f)),
                activeStrokeWidth = a.getDimension(R.styleable.OtpView_otp_cellActiveStrokeWidth, dp(2f)),
                fillColor = a.getColor(R.styleable.OtpView_otp_cellFillColor, 0),
                strokeColor = a.getColor(R.styleable.OtpView_otp_cellStrokeColor, outline),
                activeStrokeColor = a.getColor(R.styleable.OtpView_otp_cellActiveStrokeColor, accent),
                filledStrokeColor = a.getColor(R.styleable.OtpView_otp_cellFilledStrokeColor, outline),
                errorColor = a.getColor(R.styleable.OtpView_otp_cellErrorColor, DEFAULT_ERROR),
            )

            showCursor = a.getBoolean(R.styleable.OtpView_otp_cursorVisible, true)
            cursorColor = a.getColor(R.styleable.OtpView_otp_cursorColor, accent)
            cursorWidth = a.getDimension(R.styleable.OtpView_otp_cursorWidth, cursorWidth)
        } finally {
            a.recycle()
        }

        background = null
        isCursorVisible = false // we draw our own
        setSingleLine(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setAutofillHints(AUTOFILL_HINT_SMS_OTP)
        }

        ready = true
        applyInputType()
        applyFilters()
    }

    public fun setOnCompleteListener(listener: OnCompleteListener?) {
        onCompleteListener = listener
    }

    /** Clears the code and the error state. */
    public fun clear() {
        isError = false
        setText("")
    }

    /**
     * Fills the field from arbitrary text, e.g. an SMS body. The code is pulled
     * out with the same rules used for paste.
     */
    public fun setCodeFrom(text: CharSequence) {
        val code = OtpInput.extractCode(text, otpLength, otpInputType)
            ?: OtpInput.sanitize(text, otpLength, otpInputType)
        setText(code)
        setSelection(code.length)
    }

    public fun focusAndShowKeyboard() {
        requestFocus()
        post {
            ContextCompat.getSystemService(context, InputMethodManager::class.java)
                ?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val desiredWidth = paddingLeft + paddingRight + contentWidth()
        val desiredHeight = paddingTop + paddingBottom + cellHeight
        setMeasuredDimension(
            resolveSize(desiredWidth.toInt(), widthMeasureSpec),
            resolveSize(desiredHeight.toInt(), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        // Intentionally not calling super: the cells replace TextView's own drawing.
        val current = code
        val activeIndex = if (isFocused) min(current.length, otpLength - 1) else NO_INDEX

        charPaint.color = currentTextColor
        charPaint.textSize = textSize
        charPaint.typeface = typeface
        cursorPaint.color = cursorColor

        for (index in 0 until otpLength) {
            computeCellBounds(index, cellBounds)
            val state = CellState(
                index = index,
                isFilled = index < current.length,
                isActive = index == activeIndex,
                isError = isError,
            )
            cellRenderer.draw(canvas, cellBounds, state)

            when {
                state.isFilled -> drawCharacter(canvas, mask ?: current[index])
                state.isActive && showCursor && cursorBlinkOn -> drawCursor(canvas)
            }
        }
    }

    override fun onTextChanged(text: CharSequence?, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        if (!ready) return

        isError = false
        val current = text?.toString().orEmpty()
        if (current.length == otpLength) {
            if (current != lastCompletedCode) {
                lastCompletedCode = current
                onCompleteListener?.onComplete(current)
            }
        } else {
            lastCompletedCode = null
        }
        restartCursorBlink()
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (!ready) return
        // Editing always happens at the end; there's no meaningful caret position in a cell row.
        val end = text?.length ?: 0
        if (selStart != end || selEnd != end) setSelection(end)
    }

    override fun onTextContextMenuItem(id: Int): Boolean {
        if (id == android.R.id.paste || id == android.R.id.pasteAsPlainText) {
            val clip = ContextCompat.getSystemService(context, ClipboardManager::class.java)?.primaryClip
            val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)
            if (!pasted.isNullOrEmpty()) {
                setCodeFrom(pasted)
                return true
            }
        }
        return super.onTextContextMenuItem(id)
    }

    override fun onFocusChanged(focused: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(focused, direction, previouslyFocusedRect)
        if (ready) restartCursorBlink()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (autoFocus) focusAndShowKeyboard()
        restartCursorBlink()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(blinkRunnable)
        super.onDetachedFromWindow()
    }

    private fun drawCharacter(canvas: Canvas, char: Char) {
        charPaint.getFontMetrics(fontMetrics)
        val baseline = cellBounds.centerY() - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(char.toString(), cellBounds.centerX(), baseline, charPaint)
    }

    private fun drawCursor(canvas: Canvas) {
        val height = min(cellHeight * 0.5f, textSize * 1.2f)
        val top = cellBounds.centerY() - height / 2f
        val left = cellBounds.centerX() - cursorWidth / 2f
        canvas.drawRect(left, top, left + cursorWidth, top + height, cursorPaint)
    }

    private fun computeCellBounds(index: Int, out: RectF) {
        val availableWidth = width - paddingLeft - paddingRight
        val availableHeight = height - paddingTop - paddingBottom
        val startX = paddingLeft + max(0f, (availableWidth - contentWidth()) / 2f)
        val top = paddingTop + max(0f, (availableHeight - cellHeight) / 2f)
        val left = startX + index * (cellWidth + cellSpacing)
        out.set(left, top, left + cellWidth, top + cellHeight)
    }

    private fun contentWidth(): Float = otpLength * cellWidth + (otpLength - 1) * cellSpacing

    private fun restartCursorBlink() {
        if (!ready) return
        removeCallbacks(blinkRunnable)
        cursorBlinkOn = true
        if (isFocused && showCursor && isAttachedToWindow) {
            postDelayed(blinkRunnable, CURSOR_BLINK_MS)
        }
        invalidate()
    }

    private fun applyInputType() {
        if (!ready) return
        inputType = when (otpInputType) {
            OtpInputType.Numeric -> if (mask != null) {
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_NUMBER
            }
            OtpInputType.Alphanumeric -> InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
    }

    private fun applyFilters() {
        if (!ready) return
        filters = arrayOf(AcceptedCharsFilter(), InputFilter.LengthFilter(otpLength))
    }

    /** Drops characters the current [otpInputType] doesn't accept. */
    private inner class AcceptedCharsFilter : InputFilter {
        override fun filter(
            source: CharSequence,
            start: Int,
            end: Int,
            dest: Spanned,
            dstart: Int,
            dend: Int,
        ): CharSequence? {
            val type = otpInputType
            if ((start until end).all { type.accepts(source[it]) }) return null
            return buildString {
                for (i in start until end) if (type.accepts(source[i])) append(source[i])
            }
        }
    }

    @ColorInt
    private fun themeColor(attr: Int, @ColorInt fallback: Int): Int {
        val value = TypedValue()
        if (!context.theme.resolveAttribute(attr, value, true)) return fallback
        return if (value.resourceId != 0) {
            ContextCompat.getColorStateList(context, value.resourceId)?.defaultColor ?: fallback
        } else {
            value.data
        }
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private companion object {
        const val DEFAULT_LENGTH = 6
        const val NO_INDEX = -1
        const val CURSOR_BLINK_MS = 500L
        const val AUTOFILL_HINT_SMS_OTP = "smsOTPCode"
        const val DEFAULT_ACCENT = 0xFF3F51B5.toInt()
        const val DEFAULT_OUTLINE = 0xFF79747E.toInt()
        const val DEFAULT_ERROR = 0xFFB3261E.toInt()
    }
}
