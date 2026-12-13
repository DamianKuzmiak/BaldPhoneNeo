package app.baldphone.neo.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinPolicyTest {
    @Test
    fun acceptsDigitsWithinAllowedLength() {
        assertTrue(PinPolicy.isValidFormat("1234"))
        assertTrue(PinPolicy.isValidFormat("12345678"))
    }

    @Test
    fun rejectsTooShortAndTooLong() {
        assertFalse(PinPolicy.isValidFormat("123"))
        assertFalse(PinPolicy.isValidFormat("123456789"))
        assertFalse(PinPolicy.isValidFormat(""))
    }

    @Test
    fun rejectsNonDigits() {
        assertFalse(PinPolicy.isValidFormat("12a4"))
        assertFalse(PinPolicy.isValidFormat("12 4"))
        assertFalse(PinPolicy.isValidFormat("١٢٣٤"))
    }
}
