// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.calls.ui.dialer

import android.content.Context

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

import app.baldphone.neo.R
import app.baldphone.neo.core.tts.SpeechEngine

/**
 * Says dialed keys in the app language.
 */
class DigitSpeaker(
    private val context: Context,
    private val isEnabled: () -> Boolean = { true }
) : DefaultLifecycleObserver {
    private var engine: SpeechEngine? = null

    override fun onStart(owner: LifecycleOwner) {
        if (!isEnabled()) return

        engine = SpeechEngine(context)
    }

    override fun onStop(owner: LifecycleOwner) {
        engine?.release()
        engine = null
    }

    /** Returns `true` if the key is being spoken, `false` if speech is not available. */
    fun speak(char: Char): Boolean {
        val speechEngine = engine
        if (speechEngine == null || !speechEngine.isReady) return false

        // By default, strings return raw symbols ('*', '#', '+') so the TTS engine handles them on its own.
        // Some locales (like ES/GL) explicitly override them with spoken words as requested in an issue.
        val text =
            when (char) {
                '*' -> context.getString(R.string.dialpad_speech_star)
                '#' -> context.getString(R.string.dialpad_speech_hash)
                '+' -> context.getString(R.string.dialpad_speech_plus)
                else -> char.toString()
            }
        return speechEngine.speak(text, UTTERANCE_ID)
    }

    private companion object {
        const val UTTERANCE_ID = "digit"
    }
}
