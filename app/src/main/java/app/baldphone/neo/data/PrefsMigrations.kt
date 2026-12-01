// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log

import androidx.core.content.edit

import app.baldphone.neo.data.pinned.LegacyPredefinedPins

import com.bald.uriah.baldphone.utils.BPrefs

internal object PrefsMigrations {
    private const val TAG = "PrefsMigrations"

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
     * - v2: [Prefs.noteVisible] now defaults to false (it was true). The key is kept (as `true`)
     *       only for users with a saved note who never changed the setting or enabled Notes.
     *       Otherwise (no saved note, or Notes turned off) the key is removed, so Notes are hidden.
     * - v3: pinned items moved from legacy files into [Prefs]:
     *     - pinned predefined apps (from "predefined_pinned_apps"), stored as stable keys instead of component names
     *     - pinned contacts (from "PINNED_CONTACTS_KEY"), stored under [Prefs.pinnedContacts]
     */
    fun migrate(context: Context, storage: SharedPreferences) {
        val oldVersion = storage.getInt(PrefKeys.PREFS_VERSION_KEY, 0)
        if (oldVersion >= CURRENT_PREFS_VERSION) return

        Log.i(TAG, "migrate: from v$oldVersion to v$CURRENT_PREFS_VERSION")

        if (oldVersion < 2) migrate1To2(storage)
        migrate2To3(context)

        storage.edit { putInt(PrefKeys.PREFS_VERSION_KEY, CURRENT_PREFS_VERSION) }
    }

    // TODO: When NotesView is removed, add a migration step that removes BPrefs.NOTE_KEY
    //  and PrefKeys.KEY_NOTE_VISIBLE from storage (fewer keys = faster prefs load).
    private fun migrate1To2(storage: SharedPreferences) {
        val hasNoteSaved = !storage.getString(BPrefs.NOTE_KEY, null).isNullOrBlank()
        val hasUserChoice = storage.contains(PrefKeys.KEY_NOTE_VISIBLE)
        val turnedOffByUser = hasUserChoice && !storage.getBoolean(PrefKeys.KEY_NOTE_VISIBLE, false)

        when {
            // No saved note, or Notes turned off by the user -> remove the key, so Notes are hidden.
            !hasNoteSaved || turnedOffByUser -> storage.edit { remove(PrefKeys.KEY_NOTE_VISIBLE) }

            // Has a note but never changed the setting (old default "visible") -> keep Notes visible.
            !hasUserChoice -> storage.edit { putBoolean(PrefKeys.KEY_NOTE_VISIBLE, true) }

            // Has a note and Notes explicitly enabled -> keep the stored `true`.
        }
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
