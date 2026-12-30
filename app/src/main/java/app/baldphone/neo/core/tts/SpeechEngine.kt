// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.core.tts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log

import app.baldphone.neo.core.logging.AppLogger
import app.baldphone.neo.utils.LocaleUtils.primaryLocale

/**
 * Starts the default TTS engine in the app language. Pass an Activity as [context].
 */
class SpeechEngine(
    context: Context,
    private val onReady: (isReady: Boolean) -> Unit = {}
) {
    private val locale = context.primaryLocale()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var initStatus: Int? = null
    private var languageResult: Int? = null

    /** `true` when the engine can read the app language. */
    var isReady = false
        private set

    init {
        try {
            tts =
                TextToSpeech(context.applicationContext) { status ->
                    mainHandler.post { onInit(status) }
                }
        } catch (e: Exception) {
            AppLogger.e(TAG, e) { "Failed to create TextToSpeech" }
            mainHandler.post { onReady(false) }
        }
    }

    /** Returns `true` if [text] is being spoken. */
    fun speak(text: String, utteranceId: String): Boolean {
        val engine = tts
        if (engine == null || !isReady) return false

        return try {
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            Log.d(TAG, "speak('$text') result=$result")
            result == TextToSpeech.SUCCESS
        } catch (e: Exception) {
            AppLogger.e(TAG, e) { "speak('$text') failed with exception" }
            false
        }
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        isReady = false
        tts?.shutdown()
        tts = null
    }

    private fun onInit(status: Int) {
        val engine = tts ?: return

        initStatus = status
        if (status == TextToSpeech.SUCCESS) {
            val result = engine.setLanguage(locale)
            languageResult = result
            isReady = result >= TextToSpeech.LANG_AVAILABLE
        }
        when {
            status != TextToSpeech.SUCCESS -> {
                AppLogger.e(TAG) { "TTS init failed, ${describeState(includeEngines = true)}" }
            }

            !isReady -> {
                AppLogger.w(TAG) { "Voice unavailable: ${describeState()}" }
            }

            else -> {
                Log.d(TAG, "Ready: ${describeState()}")
            }
        }
        onReady(isReady)
    }

    private fun describeState(includeEngines: Boolean = false): String {
        val engine = tts
        return buildString {
            append("init=${initStatus?.let(::initStatusName) ?: "n/a"}")
            append(", language=${languageResult?.let(::languageResultName) ?: "n/a"}")
            append(", locale=$locale, engine=${engine?.defaultEngine}")
            if (includeEngines) append(", engines=${engine?.engines?.joinToString { it.name }}")
        }
    }

    private fun initStatusName(status: Int): String =
        when (status) {
            TextToSpeech.SUCCESS -> "SUCCESS"
            TextToSpeech.ERROR -> "ERROR"
            else -> "UNKNOWN($status)"
        }

    private fun languageResultName(result: Int): String =
        when (result) {
            TextToSpeech.LANG_AVAILABLE -> "LANG_AVAILABLE"
            TextToSpeech.LANG_COUNTRY_AVAILABLE -> "LANG_COUNTRY_AVAILABLE"
            TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE -> "LANG_COUNTRY_VAR_AVAILABLE"
            TextToSpeech.LANG_MISSING_DATA -> "LANG_MISSING_DATA"
            TextToSpeech.LANG_NOT_SUPPORTED -> "LANG_NOT_SUPPORTED"
            else -> "UNKNOWN($result)"
        }

    private companion object {
        const val TAG = "SpeechEngine"
    }
}
