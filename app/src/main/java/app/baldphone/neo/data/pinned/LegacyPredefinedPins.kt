package app.baldphone.neo.data.pinned

/**
 * Converts pins from the legacy "predefined_pinned_apps" store into stable predefined keys used by
 * [app.baldphone.neo.data.Prefs.pinnedApps].
 */
internal object LegacyPredefinedPins {
    /**
     * Frozen table: component names written by the release builds v15.0.0 to v15.1.2
     * NEVER CHANGE OR REMOVE ENTRIES.
     */
    private val LEGACY_TO_KEY: Map<String, String> =
        mapOf(
            "app.baldphone.neo/com.bald.uriah.baldphone.activities.alarms.AlarmsActivity" to "predefined:alarms",
            "app.baldphone.neo/app.baldphone.neo.launcher.apps.ui.AppsActivity" to "predefined:apps",
            "app.baldphone.neo/app.baldphone.neo.activities.DialerActivity" to "predefined:dialer",
            "app.baldphone.neo/com.bald.uriah.baldphone.activities.pills.PillsActivity" to "predefined:pills",
            "app.baldphone.neo/app.baldphone.neo.features.calls.ui.RecentCallsActivity" to "predefined:recent",
            "app.baldphone.neo/com.bald.uriah.baldphone.activities.SOSActivity" to "predefined:sos",
            // v15.0.0 only
            "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.ContactsActivity" to "predefined:contacts",
            "app.baldphone.neo/app.baldphone.neo.features.gallery.MediaActivity" to "predefined:photos",
            "app.baldphone.neo/app.baldphone.neo.features.gallery.VideosMediaAlias" to "predefined:videos",
            // v15.1.0 to v15.1.2
            "app.baldphone.neo/app.baldphone.neo.features.contacts.ui.list.ContactsActivity" to "predefined:contacts",
            "app.baldphone.neo/app.baldphone.neo.features.media.ui.browser.MediaActivity" to "predefined:photos",
            "app.baldphone.neo/app.baldphone.neo.features.media.ui.browser.VideosMediaAlias" to "predefined:videos"
        )

    val keys: Set<String>
        get() = LEGACY_TO_KEY.values.toSet()

    /**
     * Migrates legacy pinned-app component names into predefined pins, sorted by legacy name
     * and without duplicates. Legacy entries that are not in the table are dropped.
     */
    fun migrate(legacy: Collection<String>): List<PinnedApp> {
        val sorted = legacy.distinct().sorted()
        return sorted
            .mapNotNull { LEGACY_TO_KEY[it] }
            .map { PinnedApp(it, 0L) }
            .distinct()
    }
}
