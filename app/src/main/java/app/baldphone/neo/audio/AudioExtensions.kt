// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.audio

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.util.Log

import androidx.core.content.getSystemService

private const val TAG = "VolumePanel"

/**
 * Opens the system panel with a slider for every volume stream (API 29+).
 *
 * Where it's unavailable, the system volume popup is shown instead.
 */
fun Context.showSystemVolumePanel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            startActivity(Intent(Settings.Panel.ACTION_VOLUME))
            return
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "System volume panel is not available", e)
        }
    }
    getSystemService<AudioManager>()?.adjustStreamVolume(
        AudioManager.STREAM_RING,
        AudioManager.ADJUST_SAME,
        AudioManager.FLAG_SHOW_UI
    )
}
