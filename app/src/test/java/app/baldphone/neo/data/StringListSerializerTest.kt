package app.baldphone.neo.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StringListSerializerTest {
    @Test
    fun roundTripPreservesEntriesAndOrder() {
        val values = listOf("gemma", "alpha", "beta")
        val encoded = StringListSerializer.encode(values)

        assertEquals("gemma\nalpha\nbeta", encoded)
        assertEquals(values, StringListSerializer.decode(encoded))
    }

    @Test
    fun nullOrEmptyDecodesToEmptyList() {
        assertEquals(StringListSerializer.decode(null), emptyList<String>())
        assertEquals(StringListSerializer.decode(""), emptyList<String>())
    }

    @Test
    fun emptyListEncodesToEmptyString() {
        assertEquals("", StringListSerializer.encode(emptyList()))
    }

    @Test
    fun trimsAndIgnoresEmptyEntries() {
        val stored = "  alpha \n\n beta \n   \n gemma  "
        assertEquals(
            listOf("alpha", "beta", "gemma"),
            StringListSerializer.decode(stored)
        )
    }

    @Test
    fun duplicatesAreRemovedKeepingFirstOccurrence() {
        val stored = "beta\nalpha\nbeta"
        assertEquals(
            listOf("beta", "alpha"),
            StringListSerializer.decode(stored)
        )
    }

    @Test
    fun commasAreTreatedAsPartOfEntry() {
        val values = listOf("a,b,c", "d")
        val encoded = StringListSerializer.encode(values)

        assertEquals("a,b,c\nd", encoded)
        assertEquals(values, StringListSerializer.decode(encoded))
    }
}
