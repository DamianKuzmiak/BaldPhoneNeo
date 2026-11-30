package app.baldphone.neo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

import app.baldphone.neo.data.pinned.LegacyPredefinedPins
import app.baldphone.neo.data.pinned.PinnedApp
import app.baldphone.neo.launcher.apps.data.PredefinedApps

class LegacyPredefinedPinsTest {
    @Test
    fun knownNamesMapToStableKeys() {
        val pins =
            LegacyPredefinedPins.migrate(
                listOf(
                    "app.baldphone.neo/com.bald.uriah.baldphone.activities.alarms.AlarmsActivity",
                    "app.baldphone.neo/com.bald.uriah.baldphone.activities.SOSActivity"
                )
            )

        assertEquals(
            setOf(PinnedApp("predefined:alarms", 0L), PinnedApp("predefined:sos", 0L)),
            pins.toSet()
        )
    }

    @Test
    fun allV15_0_0NamesAreMigrated() {
        assertAllMigrated(
            listOf(
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.alarms.AlarmsActivity",
                "app.baldphone.neo/app.baldphone.neo.launcher.apps.ui.AppsActivity",
                "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.ContactsActivity",
                "app.baldphone.neo/app.baldphone.neo.activities.DialerActivity",
                "app.baldphone.neo/app.baldphone.neo.features.gallery.MediaActivity",
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.pills.PillsActivity",
                "app.baldphone.neo/app.baldphone.neo.features.calls.ui.RecentCallsActivity",
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.SOSActivity",
                "app.baldphone.neo/app.baldphone.neo.features.gallery.VideosMediaAlias"
            )
        )
    }

    @Test
    fun allV15_1_0NamesAreMigrated() {
        assertAllMigrated(
            listOf(
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.alarms.AlarmsActivity",
                "app.baldphone.neo/app.baldphone.neo.launcher.apps.ui.AppsActivity",
                "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.list.ContactsActivity",
                "app.baldphone.neo/app.baldphone.neo.activities.DialerActivity",
                "app.baldphone.neo/app.baldphone.neo.features.media.ui.browser.MediaActivity",
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.pills.PillsActivity",
                "app.baldphone.neo/app.baldphone.neo.features.calls.ui.RecentCallsActivity",
                "app.baldphone.neo/com.bald.uriah.baldphone.activities.SOSActivity",
                "app.baldphone.neo/app.baldphone.neo.features.media.ui.browser.VideosMediaAlias"
            )
        )
    }

    /** Every predefined app of a release must migrate, and none may be dropped. */
    private fun assertAllMigrated(releaseNames: List<String>) {
        val pins = LegacyPredefinedPins.migrate(releaseNames)
        assertEquals(LegacyPredefinedPins.keys, pins.map { it.key }.toSet())
    }

    @Test
    fun unknownNamesAreDropped() {
        val pins =
            LegacyPredefinedPins.migrate(
                listOf(
                    "app.baldphone.neo/com.example.Gone",
                    "app.baldphone.neo/app.baldphone.neo.activities.DialerActivity"
                )
            )

        assertEquals(pins, listOf(PinnedApp("predefined:dialer", 0L)))
    }

    @Test
    fun resultIsSortedByLegacyNameAndWithoutDuplicates() {
        val pins =
            LegacyPredefinedPins.migrate(
                listOf(
                    "app.baldphone.neo/com.bald.uriah.baldphone.activities.pills.PillsActivity",
                    "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.list.ContactsActivity",
                    "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.ContactsActivity",
                    "app.baldphone.neo/com.bald.uriah.baldphone.activities.pills.PillsActivity"
                )
            )

        assertEquals(pins, listOf(PinnedApp("predefined:contacts"), PinnedApp("predefined:pills")))
    }

    @Test
    fun emptyInputGivesEmptyResult() {
        val pins = LegacyPredefinedPins.migrate(emptyList())
        assertTrue(pins.isEmpty())
    }

    @Test
    fun everyMigratedKeyIsKnownToPredefinedApps() {
        val missing = LegacyPredefinedPins.keys - PredefinedApps.pinKeys
        assertTrue("Keys not known to PredefinedApps: $missing", missing.isEmpty())
    }
}
