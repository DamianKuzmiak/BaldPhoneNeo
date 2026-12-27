package app.baldphone.neo.launcher.apps.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

import app.baldphone.neo.BuildConfig
import app.baldphone.neo.features.calls.ui.RecentCallsActivity
import app.baldphone.neo.features.calls.ui.dialer.DialerActivity
import app.baldphone.neo.features.contacts.ui.list.ContactsActivity
import app.baldphone.neo.features.media.ui.browser.MediaActivity
import app.baldphone.neo.launcher.apps.ui.AppsActivity

import com.bald.uriah.baldphone.activities.SOSActivity
import com.bald.uriah.baldphone.activities.alarms.AlarmsActivity
import com.bald.uriah.baldphone.activities.pills.PillsActivity

/**
 * Pin keys of predefined apps are persisted in preferences. Changing or removing a key without a
 * preferences migration silently unpins the app for users, so this list must only ever grow.
 * When adding a new predefined app, append its key here.
 */
class PredefinedAppsPinKeysTest {
    private val expectedKeys =
        setOf(
            "predefined:alarms",
            "predefined:apps",
            "predefined:contacts",
            "predefined:dialer",
            "predefined:photos",
            "predefined:pills",
            "predefined:recent",
            "predefined:sos",
            "predefined:videos"
        )

    @Test
    fun pinKeysAreStable() {
        assertEquals(expectedKeys, PredefinedApps.pinKeys)
    }

    @Test
    fun pinKeysUseSafeCharacters() {
        val pattern = Regex("predefined:[a-z0-9_]+")
        val invalid = PredefinedApps.pinKeys.filterNot { pattern.matches(it) }
        assertTrue("Invalid pin keys: $invalid", invalid.isEmpty())
    }

    @Test
    fun everyPredefinedComponentHasAUniqueKey() {
        val pkg = BuildConfig.APPLICATION_ID
        val components =
            listOf(
                "$pkg/${AlarmsActivity::class.java.name}",
                "$pkg/${AppsActivity::class.java.name}",
                "$pkg/${ContactsActivity::class.java.name}",
                "$pkg/${DialerActivity::class.java.name}",
                "$pkg/${MediaActivity::class.java.name}",
                "$pkg/${PillsActivity::class.java.name}",
                "$pkg/${RecentCallsActivity::class.java.name}",
                "$pkg/${SOSActivity::class.java.name}",
                "$pkg/app.baldphone.neo.features.media.ui.browser.VideosMediaAlias"
            )

        val keys = components.map { PredefinedApps.pinKeyOf(it) }
        assertEquals(expectedKeys, keys.filterNotNull().toSet())
        assertEquals(components.size, keys.toSet().size)
    }
}
