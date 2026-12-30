// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log

import androidx.core.content.edit

import app.baldphone.neo.data.pinned.LegacyPredefinedPins

internal object PrefsMigrations {
    private const val TAG = "PrefsMigrations"

    // TODO: In the next migration step (v3 -> v4), remove the obsolete keys from storage:
    //  - "NOTE_KEY" and "NOTE_VISIBLE_KEY" (the Notes feature is already completely removed),
    //  - "DIALER_SOUNDS_KEY" (replaced by [Prefs.dialpadSound], intentionally not migrated).

    /** Current prefs schema version. Bump it together with adding a new migration step. */
    private const val CURRENT_PREFS_VERSION = 3

    private const val LEGACY_PINNED_PREFS = "predefined_pinned_apps"
    private const val LEGACY_PINNED_KEY = "pinned"
    private const val LEGACY_CONTACTS_SET_KEY = "PINNED_CONTACTS_SET_KEY"

    const val LEGACY_CONTACTS_PREFS = "PINNED_CONTACTS_KEY"

    /**
     * Upgrades stored data from the version saved in [storage] to [CURRENT_PREFS_VERSION].
     * Does nothing if already up to date.
     *
     * Version history:
     * - v1: initial versioned store.
     * - v2: Notes visibility default changed (step removed together with the Notes feature, in v15.3.0).
     * - v3: pinned items moved from legacy files into [Prefs]:
     *     - pinned predefined apps (from "predefined_pinned_apps"), stored as stable keys instead of component names
     *     - pinned contacts (from "PINNED_CONTACTS_KEY"), stored under [Prefs.pinnedContacts]
     */
    fun migrate(context: Context, storage: SharedPreferences) {
        val oldVersion = storage.getInt(PrefKeys.PREFS_VERSION_KEY, 0)
        if (oldVersion >= CURRENT_PREFS_VERSION) return

        Log.i(TAG, "migrate: from v$oldVersion to v$CURRENT_PREFS_VERSION")

        migrate2To3(context)

        storage.edit { putInt(PrefKeys.PREFS_VERSION_KEY, CURRENT_PREFS_VERSION) }
    }

    private fun migrate2To3(context: Context) {
        // Pinned apps: copies pinned predefined apps from the legacy "predefined_pinned_apps.xml" file
        // into [Prefs] and removes the legacy file. Also converts component names to stable keys.
        val legacyPinnedAppsPrefs = context.getSharedPreferences(LEGACY_PINNED_PREFS, Context.MODE_PRIVATE)
        val legacyPinnedApps = legacyPinnedAppsPrefs.getStringSet(LEGACY_PINNED_KEY, null)?.toList().orEmpty()
        if (legacyPinnedApps.isNotEmpty()) {
            val migratedApps = LegacyPredefinedPins.migrate(legacyPinnedApps)
            if (migratedApps.isNotEmpty()) {
                Prefs.pinnedApps = migratedApps
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.deleteSharedPreferences(LEGACY_PINNED_PREFS)
            } else {
                legacyPinnedAppsPrefs.edit { clear() }
            }
        }

        // Pinned contacts: copies home-screen pinned contacts from the legacy "PINNED_CONTACTS_KEY" file
        // into [Prefs.pinnedContacts] and removes the legacy home key.
        val legacyContactsPrefs = context.getSharedPreferences(LEGACY_CONTACTS_PREFS, Context.MODE_PRIVATE)
        val legacyPinnedContacts = legacyContactsPrefs.getStringSet(LEGACY_CONTACTS_SET_KEY, null).orEmpty()
        if (legacyPinnedContacts.isNotEmpty()) {
            Prefs.pinnedContacts =
                LinkedHashSet(Prefs.pinnedContacts).apply { addAll(legacyPinnedContacts) }.toList()
            legacyContactsPrefs.edit { remove(LEGACY_CONTACTS_SET_KEY) }
        }
    }
}
