// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log

import androidx.annotation.UiThread
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService

import app.baldphone.neo.receivers.VolumeChangedReceiver

data class VolumeChangeInfo(
    val value: Int,
    val maxValue: Int,
    val streamType: Int
)

/**
 * Raises/lowers the volume of the suggested stream, as the hardware volume keys do,
 * and reports the resulting volume.
 */
class VolumeControl(
    context: Context,
    private val onVolumeChanged: (VolumeChangeInfo) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var receiver: BroadcastReceiver? = null
    private val timeoutRunnable =
        Runnable {
            Log.d(TAG, "Timeout ${RESULT_TIMEOUT_MS}ms")
            stopWaiting()
        }

    /** Raises the suggested volume. */
    @UiThread
    fun raiseSuggestedVolume() = adjustSuggestedVolume(AudioManager.ADJUST_RAISE)

    /** Lowers the suggested volume. */
    @UiThread
    fun lowerSuggestedVolume() = adjustSuggestedVolume(AudioManager.ADJUST_LOWER)

    /** Cancels a pending adjustment. */
    @UiThread
    fun release() = stopWaiting()

    // --- Private ---

    private fun adjustSuggestedVolume(direction: Int) {
        val audioManager = appContext.getSystemService<AudioManager>() ?: return

        stopWaiting()
        val receiver = VolumeChangedReceiver(audioManager, onVolumeChanged)
        this@VolumeControl.receiver = receiver
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            VolumeChangedReceiver.intentFilter(),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        mainHandler.postDelayed(timeoutRunnable, RESULT_TIMEOUT_MS)

        audioManager.adjustSuggestedStreamVolume(
            direction,
            AudioManager.USE_DEFAULT_STREAM_TYPE,
            AudioManager.FLAG_PLAY_SOUND
        )
    }

    private fun stopWaiting() {
        mainHandler.removeCallbacks(timeoutRunnable)
        val receiver = receiver ?: return
        this@VolumeControl.receiver = null
        try {
            appContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered.
        }
    }

    private companion object {
        const val TAG = "VolumeControl"
        const val RESULT_TIMEOUT_MS = 500L
    }
}
