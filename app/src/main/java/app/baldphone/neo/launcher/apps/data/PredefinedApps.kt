// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.apps.data

import android.content.Context

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

import app.baldphone.neo.BuildConfig
import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.data.pinned.PinnedApp
import app.baldphone.neo.features.calls.ui.RecentCallsActivity
import app.baldphone.neo.features.calls.ui.dialer.DialerActivity
import app.baldphone.neo.features.contacts.ui.list.ContactsActivity
import app.baldphone.neo.features.media.ui.browser.MediaActivity
import app.baldphone.neo.launcher.apps.data.db.AppEntry
import app.baldphone.neo.launcher.apps.ui.AppsActivity
import app.baldphone.neo.utils.LocaleUtils.localized

import com.bald.uriah.baldphone.activities.SOSActivity
import com.bald.uriah.baldphone.activities.alarms.AlarmsActivity
import com.bald.uriah.baldphone.activities.pills.PillsActivity

/**
 * Manager for predefined (built-in) application entries within the BaldPhoneNeo launcher,
 * so these can be treated as standard [AppEntry] objects alongside system-installed apps.
 *
 * It also manages the "pinned" status for these predefined components, persisted in [Prefs.pinnedApps]
 * under stable keys, so renaming an activity class does not lose pins. The public API still works
 * with flattened component names.
 */
object PredefinedApps {
    private const val PACKAGE_NAME = BuildConfig.APPLICATION_ID

    /** Prefix of [PinnedApp.key] for predefined apps. Stored in preferences, *NEVER CHANGE IT*. */
    private const val PIN_KEY_PREFIX = "predefined:"

    /** Matches the activity-alias name in AndroidManifest.xml for the videos media mode. */
    private const val VIDEOS_ALIAS_CLASS = "app.baldphone.neo.features.media.ui.browser.VideosMediaAlias"

    private val _pinnedApps = MutableStateFlow<List<PinnedApp>>(emptyList())

    /**
     * Pinned predefined apps in pin order. Emits on every pin change,
     * use [getApps] to build the [AppEntry] objects.
     */
    val pinnedApps: StateFlow<List<PinnedApp>> = _pinnedApps.asStateFlow()

    private data class AppInfo(
        val id: String,
        val className: String,
        @DrawableRes val iconResId: Int,
        @StringRes val labelResId: Int
    ) {
        val componentName: String = "$PACKAGE_NAME/$className"
        val pinKey: String = "$PIN_KEY_PREFIX$id"
    }

    /** Used as default app for `HomeSlot.LOCK_SCREEN` for Android 8- */
    private val APPS_DRAWER_INFO =
        AppInfo("apps", AppsActivity::class.java.name, R.drawable.apps_on_background, R.string.apps)

    private val APPS =
        listOf(
            AppInfo("alarms", AlarmsActivity::class.java.name, R.drawable.clock_on_background, R.string.alarms),
            APPS_DRAWER_INFO,
            AppInfo("contacts", ContactsActivity::class.java.name, R.drawable.human_on_background, R.string.contacts),
            AppInfo("dialer", DialerActivity::class.java.name, R.drawable.phone_on_background, R.string.dialer),
            AppInfo("photos", MediaActivity::class.java.name, R.drawable.photo_on_background, R.string.photos),
            AppInfo("pills", PillsActivity::class.java.name, R.drawable.pill, R.string.pills),
            AppInfo("recent", RecentCallsActivity::class.java.name, R.drawable.history_on_background, R.string.recent),
            AppInfo("sos", SOSActivity::class.java.name, R.drawable.emergency, R.string.sos),
            AppInfo("videos", VIDEOS_ALIAS_CLASS, R.drawable.movie_on_background, R.string.videos)
        )

    /** Keyed by the flattened string format "package/class" for fast lookup. */
    private val BY_COMPONENT: Map<String, AppInfo> = APPS.associateBy { it.componentName }

    /** All pin keys of predefined apps, as stored in preferences. */
    internal val pinKeys: Set<String> = APPS.associateBy { it.pinKey }.keys

    /** Returns the pin key stored in preferences for [componentName], or null if it is not predefined. */
    internal fun pinKeyOf(componentName: String): String? = BY_COMPONENT[componentName]?.pinKey

    /** Must be called after [Prefs.init]! */
    fun init() {
        _pinnedApps.value = Prefs.pinnedApps
    }

    fun getApps(context: Context): List<AppEntry> =
        APPS.map { info -> info.toAppEntry(context.localized(), pinned = isPinned(info.pinKey)) }

    fun getAppsActivityEntry(context: Context): AppEntry =
        APPS_DRAWER_INFO.toAppEntry(context.localized(), pinned = false) // Temporary false

    fun getIconResId(componentName: String): Int? = BY_COMPONENT[componentName]?.iconResId

    fun isPredefined(componentName: String): Boolean = BY_COMPONENT.containsKey(componentName)

    fun isAppsActivity(componentName: String): Boolean = componentName == APPS_DRAWER_INFO.componentName

    /** Pins or unpins a predefined app. New pins are appended at the end of the list. */
    fun setPinned(componentName: String, pinned: Boolean) {
        val pinKey = pinKeyOf(componentName) ?: return
        _pinnedApps.update { current ->
            val isPinned = current.any { it.key == pinKey }
            when {
                pinned && !isPinned -> current + PinnedApp(pinKey, 0L)
                !pinned && isPinned -> current.filterNot { it.key == pinKey }
                else -> current
            }
        }
        Prefs.pinnedApps = _pinnedApps.value
    }

    // Private methods

    private fun isPinned(pinKey: String): Boolean = _pinnedApps.value.any { it.key == pinKey }

    private fun AppInfo.toAppEntry(context: Context, pinned: Boolean): AppEntry =
        AppEntry(
            packageName = PACKAGE_NAME,
            className = className,
            label = context.getString(labelResId),
            isPinned = pinned
        )
}
