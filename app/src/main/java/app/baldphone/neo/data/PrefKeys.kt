// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

import com.bald.uriah.baldphone.utils.BPrefs

/**
 * A centralized object for storing all SharedPreferences keys and their default values.
 */
object PrefKeys {
    // General Prefs
    const val PREFS_NAME = "baldPrefs"
    const val PREFS_VERSION_KEY = "prefs_version"

    // Theme / UI
    const val THEME_KEY = "theme"
    const val KEY_LOCALE = "locale"

    const val KEY_ACCESSIBILITY_LEVEL = "accessibility_level"

    // Haptic feedback
    const val KEY_VIBRATION_FEEDBACK = BPrefs.VIBRATION_FEEDBACK_KEY
    const val KEY_VIBRATION_DURATION = "vibration_duration"

    // Dialer
    const val KEY_CALL_CONFIRMATION = "CALL_CONFIRMATION_KEY"
    const val KEY_DIALER_SOUNDS = "DIALER_SOUNDS_KEY"
    const val DEFAULT_DIALER_SOUNDS = true
    const val KEY_DUAL_SIM_MODE = "DUAL_SIM_KEY"

    // Contact Settings
    const val KEY_CALL_LOG_VISIBLE = "contact_call_log_visible"
    const val KEY_COMBINE_DUPLICATE_CALLS = "combine_duplicate_calls"

    // System / UI
    const val KEY_SETTINGS_LOCK_ENABLED = "settings_lock_enabled"
    const val KEY_SETTINGS_LOCK_PIN = "settings_lock_pin"
    const val KEY_STATUS_BAR = "status_bar_mode"
    const val KEY_USE_ACCIDENTAL_GUARD = "USE_ACCIDENTAL_GUARD_KEY"
    const val KEY_RIGHT_HANDED = "RIGHT_HANDED_KEY"

    // AssistTouch press timing
    const val SHORT_PRESS_DURATION_MS_KEY: String = "short_press_duration_ms"
    const val LONG_PRESS_DURATION_MS_KEY: String = "long_press_duration_ms"
    const val SHOW_PRESS_LONGER_HINT_KEY: String = "show_press_longer_hint"

    // Home Screen
    const val KEY_HOME_PHONE_ENABLED = "pref_home_phone_enabled"
    const val KEY_HOME_PHONE_NUMBER = "pref_home_phone_number"
    const val KEY_HOME_TOPBAR_HIDDEN_ITEMS = "pref_home_topbar_hidden_items"

    const val KEY_SOUND_ICON_TAP_OPENS_MENU = "home_sound_icon_tap_opens_menu"

    // Home Screen Slots (Custom Apps)
    const val KEY_HOME_SLOT_WHATSAPP = "CUSTOM_APP_KEY" // Legacy: CUSTOM_APP_KEY
    const val KEY_HOME_SLOT_RECENTS = "CUSTOM_RECENTS_KEY"
    const val KEY_HOME_SLOT_DIALER = "CUSTOM_DIALER_KEY"
    const val KEY_HOME_SLOT_CONTACTS = "CUSTOM_CONTACTS_KEY"
    const val KEY_HOME_SLOT_ASSISTANT = "CUSTOM_ASSISTANT_KEY"
    const val KEY_HOME_SLOT_MESSAGES = "CUSTOM_MESSAGES_KEY"
    const val KEY_HOME_SLOT_EMERGENCY = "CUSTOM_EMERGENCY_KEY"
    const val KEY_HOME_SLOT_CAMERA = "CUSTOM_CAMERA_KEY"
    const val KEY_HOME_SLOT_LOCK_SCREEN = "CUSTOM_VIDEOS_KEY"

    // Home Screen Page2 tiles (chosen app)
    const val KEY_HOME_TILE_CALENDAR_APP = "home_page2_tile_calendar"
    const val KEY_HOME_TILE_INTERNET_APP = "home_page2_tile_internet"
    const val KEY_HOME_TILE_MAPS_APP = "home_page2_tile_maps"

    // Pinned apps and contacts
    const val KEY_PINNED_APPS = "pinned_apps"
    const val KEY_PINNED_CONTACTS = "pinned_contacts"

    const val KEY_NOTE_VISIBLE = BPrefs.NOTE_VISIBLE_KEY
}
