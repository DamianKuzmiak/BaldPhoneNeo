// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.reminder

import android.content.Context
import android.os.Build
import android.os.Build.VERSION_CODES.M

import androidx.core.content.edit

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import app.baldphone.neo.BuildConfig

object LegacyAndroidNotice {
    private const val KEY_ACKNOWLEDGED_VERSION = "acknowledged_version"

    suspend fun shouldShow(context: Context): Boolean =
        Build.VERSION.SDK_INT < M &&
            withContext(Dispatchers.IO) {
                // Every new release shows it again.
                prefs(context).getInt(KEY_ACKNOWLEDGED_VERSION, 0) != BuildConfig.VERSION_CODE
            }

    fun acknowledge(context: Context) =
        prefs(context).edit { putInt(KEY_ACKNOWLEDGED_VERSION, BuildConfig.VERSION_CODE) }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("legacy_android", Context.MODE_PRIVATE)
}
