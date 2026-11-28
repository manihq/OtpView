package com.maniramesh.otpview.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpInputTest {

    @Test
    fun `sanitize drops characters the type does not accept`() {
        assertEquals("123", OtpInput.sanitize("1a2 3", 6, OtpInputType.Numeric))
        assertEquals("a1B2", OtpInput.sanitize("a-1 B*2", 6, OtpInputType.Alphanumeric))
    }

    @Test
    fun `sanitize truncates to length`() {
        assertEquals("123456", OtpInput.sanitize("12345678", 6, OtpInputType.Numeric))
    }

    @Test
    fun `extractCode finds the code inside an sms`() {
        val sms = "Your verification code is 482913. Do not share it with anyone."
        assertEquals("482913", OtpInput.extractCode(sms, 6, OtpInputType.Numeric))
    }

    @Test
    fun `extractCode joins groups split by a space or dash`() {
        assertEquals("482913", OtpInput.extractCode("482-913", 6, OtpInputType.Numeric))
        assertEquals("482913", OtpInput.extractCode("Code: 482 913", 6, OtpInputType.Numeric))
    }

    @Test
    fun `extractCode skips numbers of the wrong length`() {
        assertEquals("4829", OtpInput.extractCode("Order #12, code 4829", 4, OtpInputType.Numeric))
    }

    @Test
    fun `extractCode prefers alphanumeric groups that contain a digit`() {
        val text = "Use backup code AB12CD to sign in"
        assertEquals("AB12CD", OtpInput.extractCode(text, 6, OtpInputType.Alphanumeric))
    }

    @Test
    fun `extractCode returns null when there is no plausible code`() {
        assertNull(OtpInput.extractCode("hello there", 6, OtpInputType.Numeric))
        assertNull(OtpInput.extractCode("12 then 345", 6, OtpInputType.Numeric))
    }

    @Test
    fun `resolve treats single characters as typing`() {
        assertEquals("124", OtpInput.resolve("12", "124", 6, OtpInputType.Numeric))
        assertEquals("12", OtpInput.resolve("12", "12x", 6, OtpInputType.Numeric))
    }

    @Test
    fun `resolve extracts the code from pasted text`() {
        val pasted = "12" + "Your code is 905117"
        assertEquals("905117", OtpInput.resolve("12", pasted, 6, OtpInputType.Numeric))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `length must be positive`() {
        OtpInput.sanitize("123", 0, OtpInputType.Numeric)
    }
}
