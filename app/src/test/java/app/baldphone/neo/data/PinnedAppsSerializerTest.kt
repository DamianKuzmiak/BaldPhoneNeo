package app.baldphone.neo.data

import org.junit.Assert.assertEquals
import org.junit.Test

import app.baldphone.neo.data.pinned.PinnedApp
import app.baldphone.neo.data.pinned.PinnedAppsSerializer

class PinnedAppsSerializerTest {
    @Test
    fun roundTripPreservesEntriesAndOrder() {
        val apps =
            listOf(
                PinnedApp("app.baldphone.neo/com.example.Zeta"),
                PinnedApp("app.baldphone.neo/com.example.Alpha"),
                PinnedApp("com.other/com.other.Main", 10L)
            )

        assertEquals(apps, PinnedAppsSerializer.decode(PinnedAppsSerializer.encode(apps)))
    }

    @Test
    fun nullOrEmptyDecodesToEmptyList() {
        assertEquals(PinnedAppsSerializer.decode(null), emptyList<PinnedApp>())
        assertEquals(PinnedAppsSerializer.decode(""), emptyList<PinnedApp>())
    }

    @Test
    fun emptyListEncodesToEmptyString() {
        assertEquals("", PinnedAppsSerializer.encode(emptyList()))
    }

    @Test
    fun malformedLinesAreSkipped() {
        val stored =
            listOf(
                "pkg/cls#0",
                "",
                "   ",
                "pkg/noUser",
                "pkg/badUser#abc",
                "#5",
                "pkg/cls2#3"
            ).joinToString("\n")

        assertEquals(
            listOf(PinnedApp("pkg/cls", 0L), PinnedApp("pkg/cls2", 3L)),
            PinnedAppsSerializer.decode(stored)
        )
    }

    @Test
    fun duplicatesAreRemovedKeepingFirstOccurrence() {
        val stored = "pkg/b#0\npkg/a#0\npkg/b#0"
        assertEquals(PinnedAppsSerializer.decode(stored), listOf(PinnedApp("pkg/b"), PinnedApp("pkg/a")))
    }

    @Test
    fun sameComponentWithDifferentUsersIsKept() {
        val apps = listOf(PinnedApp("pkg/cls", 0L), PinnedApp("pkg/cls", 12L))
        assertEquals(apps, PinnedAppsSerializer.decode(PinnedAppsSerializer.encode(apps)))
    }

    @Test
    fun predefinedKeyRoundTrip() {
        val apps = listOf(PinnedApp("predefined:alarms"), PinnedApp("pkg/cls", 3L))
        assertEquals("predefined:alarms#0\npkg/cls#3", PinnedAppsSerializer.encode(apps))
        assertEquals(apps, PinnedAppsSerializer.decode(PinnedAppsSerializer.encode(apps)))
    }

    @Test
    fun componentContainingHashUsesLastSeparator() {
        val apps = listOf(PinnedApp("pkg/cls#inner", 7L))
        assertEquals(apps, PinnedAppsSerializer.decode(PinnedAppsSerializer.encode(apps)))
    }
}
