package app.baldphone.neo.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UserKeyFormatTest {
    @Test
    fun formatContainsUserId() {
        assertEquals("pkg/cls#0", UserKeyFormat.format("pkg/cls", 0L))
        assertEquals("pkg/cls#10", UserKeyFormat.format("pkg/cls", 10L))
    }

    @Test
    fun userKeyRoundTrip() {
        listOf("pkg/cls" to 0L, "pkg/cls" to 10L, "predefined:alarms" to 0L).forEach { (key, userId) ->
            assertEquals(key to userId, UserKeyFormat.parse(UserKeyFormat.format(key, userId)))
        }
    }

    @Test
    fun keyContainingHash() {
        assertEquals(UserKeyFormat.parse(UserKeyFormat.format("pkg/cls#inner", 0L)), "pkg/cls#inner" to 0L)
        assertEquals(UserKeyFormat.parse(UserKeyFormat.format("pkg/cls#inner", 7L)), "pkg/cls#inner" to 7L)
    }

    @Test
    fun mainProfile() {
        assertEquals(UserKeyFormat.parse("pkg/noUser"), "pkg/noUser" to 0L)
    }

    @Test
    fun budSuffix() {
        assertEquals(UserKeyFormat.parse("pkg/badUser#abc"), "pkg/badUser#abc" to 0L)
        assertEquals(UserKeyFormat.parse("pkg/empty#"), "pkg/empty#" to 0L)
    }

    @Test
    fun emptyKeyWithUserId() {
        assertEquals(UserKeyFormat.parse("#5"), "" to 5L)
    }

    @Test
    fun legacyValueWithZeroUserId() {
        assertEquals(UserKeyFormat.parse("pkg/cls#0"), "pkg/cls" to 0L)
    }
}
