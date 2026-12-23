// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64

import androidx.core.content.edit

import app.baldphone.neo.data.pinned.PinnedApp
import app.baldphone.neo.data.pinned.PinnedAppsSerializer
import app.baldphone.neo.launcher.data.HomeSlot
import app.baldphone.neo.launcher.data.TopBarItem

import com.bald.uriah.baldphone.utils.BPrefs

object Prefs {
    private const val XOR_KEY = 0x5A

    private lateinit var storage: SharedPreferences

    fun init(context: Context) {
        val applicationContext = context.applicationContext
        storage = applicationContext.getSharedPreferences(PrefKeys.PREFS_NAME, Context.MODE_PRIVATE)

        // Bind the same store used by the property delegates (see PreferenceDelegate.kt).
        PreferenceDelegate.bind(storage)

        PrefsMigrations.migrate(applicationContext, storage)
    }

    // Appearance and UI related preferences.

    /**
     * Stored language tag (e.g., "pl", "en"). Set empty if the application should follow the system language.
     */
    var locale: String? by stringPref(PrefKeys.KEY_LOCALE, "")

    /**
     * Determines how the status bar is displayed: Hidden, Only Home Screen or Everywhere
     */
    @JvmStatic
    var statusBarMode by enumPref(
        PrefKeys.KEY_STATUS_BAR,
        StatusBarMode.EVERYWHERE,
        StatusBarMode::fromValue,
        StatusBarMode::value
    )

    /** `True` if the "More" icon in the home screen top bar is locked */
    var settingsLockEnabled: Boolean by booleanPref(PrefKeys.KEY_SETTINGS_LOCK_ENABLED, false)

    /** PIN that unlocks the "More" icon. Stored in plain text by design */
    var settingsLockPin: String? by stringPref(PrefKeys.KEY_SETTINGS_LOCK_PIN, null)

    /** Whether the "More" icon lock is currently active (enabled and a valid PIN is set). */
    val isSettingsLockActive: Boolean
        get() = settingsLockEnabled && settingsLockPin?.let(PinPolicy::isValidFormat) == true

    /**
     * Theme used by the application.
     */
    @JvmStatic
    var theme: Theme by enumPref(PrefKeys.THEME_KEY, Theme.SYSTEM, Theme::fromValue, Theme::value)

    // Accessibility related preferences.

    /**
     * Determines the level of accessibility support provided by the app.
     */
    @JvmStatic
    var accessibilityLevel: AccessibilityLevel
        get() {
            if (storage.contains(PrefKeys.KEY_ACCESSIBILITY_LEVEL)) {
                return AccessibilityLevel.fromValue(
                    storage.getInt(
                        PrefKeys.KEY_ACCESSIBILITY_LEVEL,
                        0
                    )
                )
            }
            // Fallback to legacy boolean flags
            return when {
                storage.getBoolean(
                    BPrefs.TOUCH_NOT_HARD_KEY,
                    !BPrefs.LONG_PRESSES_DEFAULT_VALUE
                ) -> AccessibilityLevel.BASIC

                storage.getBoolean(BPrefs.LONG_PRESSES_SHORTER_KEY, false) -> AccessibilityLevel.ENHANCED

                else -> AccessibilityLevel.FULL
            }
        }
        set(level) {
            storage.edit {
                putInt(PrefKeys.KEY_ACCESSIBILITY_LEVEL, level.value)
                // Still used by BPrefs and legacy code
                val isNotBasic = level != AccessibilityLevel.BASIC
                putBoolean(BPrefs.LONG_PRESSES_KEY, isNotBasic)
                putBoolean(BPrefs.LONG_PRESSES_SHORTER_KEY, level == AccessibilityLevel.ENHANCED)
                putBoolean(BPrefs.TOUCH_NOT_HARD_KEY, level == AccessibilityLevel.BASIC)
            }
        }

    /**
     * Whether views use direct touch gestures (arrows) for scrolling and paging.
     */
    @JvmStatic
    var isTouchScrollingEnabled: Boolean by booleanPref(BPrefs.TOUCH_NOT_HARD_KEY, BPrefs.TOUCH_NOT_HARD_DEFAULT_VALUE)

    /**
     * Whether the user is right-handed (scroll bar / exit button placed on the right).
     */
    @JvmStatic
    var isRightHanded: Boolean by booleanPref(PrefKeys.KEY_RIGHT_HANDED, true)

    /**
     * Controls whether the app provides haptic feedback on back button press.
     */
    @JvmStatic
    var isVibrationFeedbackEnabled: Boolean by booleanPref(
        PrefKeys.KEY_VIBRATION_FEEDBACK,
        BPrefs.VIBRATION_FEEDBACK_DEFAULT_VALUE
    )

    /**
     * Duration of the vibration feedback in milliseconds.
     */
    var vibrationDuration: Int by intPref(PrefKeys.KEY_VIBRATION_DURATION, 50)

    /**
     * Timeout for short press (longer press) duration in milliseconds.
     */
    var shortPressTimeoutMs: Int by intPref(PrefKeys.SHORT_PRESS_DURATION_MS_KEY, 300)

    /**
     * Timeout for long press duration in milliseconds.
     */
    var longPressTimeoutMs: Int by intPref(PrefKeys.LONG_PRESS_DURATION_MS_KEY, 1000)

    /**
     * Controls whether a hint is shown when a press is released too quickly.
     */
    var showPressLongerHint: Boolean by booleanPref(PrefKeys.SHOW_PRESS_LONGER_HINT_KEY, true)

    /**
     * Protects against accidental touches by using the proximity sensor.
     */
    var useAccidentalGuard: Boolean by booleanPref(PrefKeys.KEY_USE_ACCIDENTAL_GUARD, true)

    // Communication (Calls & Dialer) related preferences.

    /**
     * Controls whether audible feedback (DTMF tones) is played when interacting with the dialer.
     */
    var areDialerSoundsEnabled: Boolean by booleanPref(
        PrefKeys.KEY_DIALER_SOUNDS,
        PrefKeys.DEFAULT_DIALER_SOUNDS
    )

    /**
     * Controls whether call logs are expanded by default
     * in the [app.baldphone.neo.features.contacts.ui.details.ContactDetailsActivity].
     */
    var isCallLogVisible: Boolean by booleanPref(
        PrefKeys.KEY_CALL_LOG_VISIBLE,
        false
    )

    /**
     * Controls whether identical consecutive calls are merged into a single entry in the log.
     */
    var isCombineDuplicateCallsEnabled: Boolean by booleanPref(PrefKeys.KEY_COMBINE_DUPLICATE_CALLS, true)

    /**
     * If true, the dialog for choosing a SIM will be shown when calling.
     */
    var isDualSimActive: Boolean by booleanPref(PrefKeys.KEY_DUAL_SIM_MODE, false)

    /**
     * Whether a confirmation dialog should be shown before making a call.
     */
    var shouldConfirmCalls: Boolean by booleanPref(PrefKeys.KEY_CALL_CONFIRMATION, false)

    // Custom App Mappings (Home Screen)

    /** Stored under [HomeSlot.key] to mark a slot as empty. Not a valid component name. */
    const val EMPTY_SLOT_VALUE = "__empty__"

    /**
     * Returns the raw value stored for the given [slot]: null or blank for the default action,
     * [EMPTY_SLOT_VALUE] for an empty slot, or a flattened component name with user id of the custom app.
     */
    fun getSlotValue(slot: HomeSlot): String? = storage.getString(slot.key, null)

    /** Marks the given [slot] as empty. */
    fun setSlotEmpty(slot: HomeSlot) {
        storage.edit { putString(slot.key, EMPTY_SLOT_VALUE) }
    }

    /**
     * Sets or removes the customized app for the given [slot].
     * Passing null restores the slot's default action (also clears the empty state).
     */
    fun setCustomApp(slot: HomeSlot, componentName: String?, userId: Long = 0L) {
        storage.edit {
            if (componentName != null) {
                putString(slot.key, UserKeyFormat.format(componentName, userId))
            } else {
                remove(slot.key)
            }
        }
    }

    /** Returns true if the [slot] has a custom app assigned or is empty. */
    fun isCustomized(slot: HomeSlot): Boolean = storage.contains(slot.key)

    // Home Page 2 tiles: package name of the app the tile opens

    var homeCalendarApp: String? by stringPref(PrefKeys.KEY_HOME_TILE_CALENDAR_APP, null)

    var homeInternetApp: String? by stringPref(PrefKeys.KEY_HOME_TILE_INTERNET_APP, null)

    var homeMapsApp: String? by stringPref(PrefKeys.KEY_HOME_TILE_MAPS_APP, null)

    // Pinned apps

    /**
     * Apps pinned to the home screen. Currently holds only predefined (built-in) apps;
     * installed apps are still pinned via the `app_cache.pinned` column.
     */
    var pinnedApps: List<PinnedApp> by encodedStringPref(
        PrefKeys.KEY_PINNED_APPS,
        emptyList(),
        decode = PinnedAppsSerializer::decode,
        encode = PinnedAppsSerializer::encode
    )

    // Pinned contacts

    /**
     * Home-screen-pinned contact lookup keys, in display/insertion order.
     */
    var pinnedContacts: List<String> by stringListPref(PrefKeys.KEY_PINNED_CONTACTS)

    /**
     * Controls whether the notes page is visible on the home screen.
     */
    @JvmStatic
    var noteVisible: Boolean by booleanPref(PrefKeys.KEY_NOTE_VISIBLE, false)

    /** Temporary, for the Notes phase-out. */
    @JvmStatic
    fun hasNoteVisibleSetting(): Boolean = storage.contains(PrefKeys.KEY_NOTE_VISIBLE)

    /** Top bar icons hidden by the user. Empty means all icons are shown. */
    var hiddenTopBarItems: Set<TopBarItem> by enumSetPref(
        PrefKeys.KEY_HOME_TOPBAR_HIDDEN_ITEMS,
        toId = TopBarItem::id,
        fromId = TopBarItem::fromId
    )

    /** Updates the visibility of the specified top bar icon. */
    fun setTopBarItemVisible(item: TopBarItem, visible: Boolean) {
        hiddenTopBarItems = if (visible) hiddenTopBarItems - item else hiddenTopBarItems + item
    }

    fun isTopBarItemVisible(item: TopBarItem): Boolean = item !in hiddenTopBarItems

    /** When `true`, tapping the home top bar sound icon opens the sound menu directly instead of toggling modes. */
    var isSoundIconTapOpeningMenu: Boolean by booleanPref(PrefKeys.KEY_SOUND_ICON_TAP_OPENS_MENU, false)

    /**
     * Controls whether the user's phone number is displayed in the notification area on the home screen.
     */
    var isHomePhoneNumberEnabled: Boolean by booleanPref(PrefKeys.KEY_HOME_PHONE_ENABLED, true)

    /**
     * User phone number to display on the home page notification area.
     */
    var homePhoneNumber: String? by obfuscatedStringPref(PrefKeys.KEY_HOME_PHONE_NUMBER, null)

    // Helper methods.

    private fun obfuscatedStringPref(key: String, default: String?) =
        obfuscatedStringPref(
            key,
            default,
            onDecode = { stored ->
                // Fallback: if the value looks like a plain text phone number, return as is
                if (stored.startsWith("+") || stored.firstOrNull()?.isDigit() == true) {
                    stored
                } else {
                    stored.deobfuscate()
                }
            },
            onEncode = { it.obfuscate() }
        )

    /** Lightweight obfuscation (XOR + Base64), it only prevents casual reading of stored values. */
    private fun String.obfuscate(): String {
        val xored = map { (it.code xor XOR_KEY).toChar() }.joinToString("")
        return Base64.encodeToString(xored.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    /** Returns the original string unchanged if it cannot be decoded. */
    private fun String.deobfuscate(): String =
        try {
            val decodedBytes = Base64.decode(this, Base64.NO_WRAP)
            val decodedStr = String(decodedBytes, Charsets.UTF_8)
            decodedStr.map { (it.code xor XOR_KEY).toChar() }.joinToString("")
        } catch (_: Exception) {
            this
        }
}
