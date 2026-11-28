package com.maniramesh.otpview.core

/**
 * Input rules shared by the View and Compose implementations, so both behave
 * the same way when the user types, pastes, or the keyboard commits a code
 * from an SMS suggestion.
 */
public object OtpInput {

    /**
     * Keeps the characters accepted by [type], in order, up to [length].
     */
    public fun sanitize(raw: CharSequence, length: Int, type: OtpInputType): String {
        require(length > 0) { "length must be positive, was $length" }
        val out = StringBuilder(length)
        for (char in raw) {
            if (out.length == length) break
            if (type.accepts(char)) out.append(char)
        }
        return out.toString()
    }

    /**
     * Finds a code of exactly [length] characters inside free-form text, for example
     * `"Your verification code is 482-913. Don't share it."` → `"482913"`.
     *
     * Groups split by a single space or dash count as one code. If no group has the
     * right length but the text holds exactly [length] accepted characters in total,
     * those are returned. Otherwise returns `null`.
     */
    public fun extractCode(text: CharSequence, length: Int, type: OtpInputType): String? {
        require(length > 0) { "length must be positive, was $length" }

        val candidates = groupPattern(type).findAll(text)
            .map { match -> match.value.filter(type::accepts) }
            .filter { it.length == length }
            .toList()

        // For alphanumeric codes ordinary words also match, so prefer a group with a digit.
        val best = candidates.firstOrNull { group -> group.any(Char::isDigit) } ?: candidates.firstOrNull()
        if (best != null) return best

        val all = text.filter(type::accepts)
        return all.toString().takeIf { it.length == length }
    }

    /**
     * Works out the next field value when the text goes from [previous] to [incoming].
     * More than one new character at once means a paste or an autofill, so the code
     * is pulled out of the incoming text. Anything else is treated as typing.
     */
    public fun resolve(previous: String, incoming: CharSequence, length: Int, type: OtpInputType): String {
        val isBulkInsert = incoming.length - previous.length > 1
        if (isBulkInsert) {
            extractCode(incoming, length, type)?.let { return it }
        }
        return sanitize(incoming, length, type)
    }

    private val numericGroups = Regex("""\d(?:[ -]?\d)*""")
    private val alphanumericGroups = Regex("""[A-Za-z0-9](?:-?[A-Za-z0-9])*""")

    private fun groupPattern(type: OtpInputType): Regex = when (type) {
        OtpInputType.Numeric -> numericGroups
        OtpInputType.Alphanumeric -> alphanumericGroups
    }
}
