// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.data

/**
 * Encodes/decodes an app key and user profile serial number as `"$key#$userId"`
 * (e.g., `"com.example/com.example.Main#10"`), always including profile `0`.
 * Lenient decoding defaults missing or non-numeric user IDs (legacy values) to profile `0`.
 */
internal object UserKeyFormat {
    const val SEPARATOR = '#'

    fun format(key: String, userId: Long): String = "$key$SEPARATOR$userId"

    fun parse(value: String): Pair<String, Long> {
        val userId = value.substringAfterLast(SEPARATOR, "").toLongOrNull() ?: return value to 0L
        return value.substringBeforeLast(SEPARATOR) to userId
    }
}
