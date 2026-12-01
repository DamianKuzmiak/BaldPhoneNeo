// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

import android.content.SharedPreferences
import android.util.Log

import androidx.core.content.edit

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

private const val TAG = "PreferenceDelegate"

/**
 * A generic [ReadWriteProperty] delegate backed by [SharedPreferences].
 *
 * All delegates share a single store set once via [bind] (called from Prefs.init).
 */
class PreferenceDelegate<T>(
    private val key: String,
    private val defaultValue: T,
    private val getter: (SharedPreferences, String, T) -> T,
    private val setter: (SharedPreferences.Editor, String, T) -> SharedPreferences.Editor
) : ReadWriteProperty<Any?, T> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T =
        getter(store, key, defaultValue).also {
            Log.v(TAG, "Get $key=$it")
        }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        Log.v(TAG, "Set $key=$value")
        store.edit { setter(this, key, value) }
    }

    companion object {
        private lateinit var store: SharedPreferences

        fun bind(prefs: SharedPreferences) {
            store = prefs
        }
    }
}

internal fun booleanPref(key: String, default: Boolean) =
    PreferenceDelegate(
        key,
        default,
        SharedPreferences::getBoolean,
        SharedPreferences.Editor::putBoolean
    )

internal fun intPref(key: String, default: Int) =
    PreferenceDelegate(
        key,
        default,
        SharedPreferences::getInt,
        SharedPreferences.Editor::putInt
    )

internal fun stringPref(key: String, default: String?) =
    PreferenceDelegate(
        key,
        default,
        SharedPreferences::getString,
        SharedPreferences.Editor::putString
    )

internal fun <T> enumPref(
    key: String,
    default: T,
    fromInt: (Int) -> T,
    toInt: (T) -> Int
) = PreferenceDelegate(
    key,
    default,
    getter = { p, k, d -> fromInt(p.getInt(k, toInt(d))) },
    setter = { e, k, v -> e.putInt(k, toInt(v)) }
)

/**
 * Builds a [PreferenceDelegate] for a string value that is obfuscated.
 *
 * [onDecode] receives the raw stored string and must return the value to expose.
 * [onEncode] transforms the value before it is written.
 */
internal fun obfuscatedStringPref(
    key: String,
    default: String?,
    onDecode: (String) -> String,
    onEncode: (String) -> String
) = PreferenceDelegate(
    key,
    default,
    getter = { p, k, d -> p.getString(k, null)?.let(onDecode) ?: d },
    setter = { e, k, v -> e.putString(k, v?.let(onEncode)) }
)

/**
 * [PreferenceDelegate] for a set of items [T], stored as a string set of identifiers.
 * Unknown ids (e.g. of removed items) are ignored on read and dropped on the next write.
 */
internal fun <T> enumSetPref(key: String, toId: (T) -> String, fromId: (String) -> T?) =
    PreferenceDelegate<Set<T>>(
        key,
        emptySet(),
        getter = { p, k, _ -> p.getStringSet(k, null).orEmpty().mapNotNullTo(mutableSetOf(), fromId) },
        setter = { e, k, v -> e.putStringSet(k, v.mapTo(mutableSetOf(), toId)) }
    )

/**
 * [PreferenceDelegate] for a value [T] stored as a single string.
 * [decode] receives null when nothing is stored.
 */
internal fun <T> encodedStringPref(key: String, default: T, decode: (String?) -> T, encode: (T) -> String) =
    PreferenceDelegate(
        key,
        default,
        getter = { p, k, _ -> decode(p.getString(k, null)) },
        setter = { e, k, v -> e.putString(k, encode(v)) }
    )

/**
 * [PreferenceDelegate] for an ordered list of strings, stored as a single string.
 *
 * Only for technical identifiers (e.g. contact lookup keys): entries must not contain `\n`
 * (the separator), blank entries are dropped and duplicates are removed.
 */
internal fun stringListPref(key: String) =
    encodedStringPref(
        key,
        emptyList(),
        decode = StringListSerializer::decode,
        encode = StringListSerializer::encode
    )
