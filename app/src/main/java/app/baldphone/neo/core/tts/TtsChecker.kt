// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.core.tts

import android.content.Context

/**
 * Tiny helper that checks whether the default TTS engine can read in the app language.
 */
class TtsChecker {
    private var engine: SpeechEngine? = null
    private var onResult: ((Boolean) -> Unit)? = null

    /** Starts the check. [onResult] receives `true` when phone configuration is okay. */
    fun verify(context: Context, onResult: (isAvailable: Boolean) -> Unit) {
        cancel()
        this.onResult = onResult
        engine =
            SpeechEngine(context) { isAvailable ->
                if (engine == null) return@SpeechEngine

                val callback = this.onResult
                cancel()
                callback?.invoke(isAvailable)
            }
    }

    fun cancel() {
        onResult = null
        engine?.release()
        engine = null
    }
}
