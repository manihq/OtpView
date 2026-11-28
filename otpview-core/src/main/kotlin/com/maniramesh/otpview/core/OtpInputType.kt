package com.maniramesh.otpview.core

/**
 * The set of characters an OTP field accepts.
 */
public enum class OtpInputType {
    /** Digits `0-9` only. Most SMS and email codes. */
    Numeric,

    /** ASCII letters and digits, e.g. backup codes such as `AB12CD`. */
    Alphanumeric;

    public fun accepts(char: Char): Boolean = when (this) {
        Numeric -> char in '0'..'9'
        Alphanumeric -> char in '0'..'9' || char in 'a'..'z' || char in 'A'..'Z'
    }
}
