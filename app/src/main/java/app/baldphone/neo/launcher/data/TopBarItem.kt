// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.data

/**
 * Home screen top bar icons that the user can hide.
 *
 * [id] is persisted in preferences.
 * **It must never be changed, and the id of a removed item must never be reused for a different icon**.
 */
enum class TopBarItem(val id: String) {
    FLASHLIGHT("flashlight"),
    SOUND("sound");

    companion object {
        fun fromId(id: String): TopBarItem? = entries.firstOrNull { it.id == id }
    }
}
