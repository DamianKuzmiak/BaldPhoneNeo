// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.calls.ui.dialer

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * Plays DTMF tones.
 *
 * Call [refresh] after the enabled state changes!
 */
class DtmfPlayer(
    private val volume: Int = TONE_VOLUME_PERCENT,
    private val durationMs: Int = TONE_LENGTH_MS,
    private val isEnabled: () -> Boolean = { true }
) : DefaultLifecycleObserver {
    private var toneGenerator: ToneGenerator? = null

    override fun onStart(owner: LifecycleOwner) = refresh()

    override fun onStop(owner: LifecycleOwner) = release()

    /** (Re)creates the tone generator according to the current enabled state. */
    fun refresh() {
        release()
        if (!isEnabled()) return
        toneGenerator =
            try {
                ToneGenerator(AudioManager.STREAM_DTMF, volume)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize DTMF tone generator", e)
                null
            }
    }

    fun play(char: Char) {
        val tone = charToTone(char) ?: return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play DTMF tone $tone", e)
        }
    }

    private fun release() {
        try {
            toneGenerator?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to release DTMF ToneGenerator", e)
        }
        toneGenerator = null
    }

    companion object {
        const val TONE_LENGTH_MS = 300
        private const val TAG = "DtmfPlayer"
        private const val TONE_VOLUME_PERCENT = 70

        private fun charToTone(char: Char): Int? =
            // '+' is long press on 0
            when (char) {
                '0', '+' -> ToneGenerator.TONE_DTMF_0
                '1' -> ToneGenerator.TONE_DTMF_1
                '2' -> ToneGenerator.TONE_DTMF_2
                '3' -> ToneGenerator.TONE_DTMF_3
                '4' -> ToneGenerator.TONE_DTMF_4
                '5' -> ToneGenerator.TONE_DTMF_5
                '6' -> ToneGenerator.TONE_DTMF_6
                '7' -> ToneGenerator.TONE_DTMF_7
                '8' -> ToneGenerator.TONE_DTMF_8
                '9' -> ToneGenerator.TONE_DTMF_9
                '*' -> ToneGenerator.TONE_DTMF_S
                '#' -> ToneGenerator.TONE_DTMF_P
                else -> null
            }
    }
}
