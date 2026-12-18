// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.util.Log

import app.baldphone.neo.audio.VolumeChangeInfo

/**
 * Receives the hidden [VOLUME_CHANGED_ACTION] broadcast.
 *
 * The system sends one broadcast per changed stream, including streams aliased to the base one.
 * [onVolumeChange] is called once, only for the base stream.
 */
class VolumeChangedReceiver(
    private val audioManager: AudioManager,
    private val onVolumeChange: (VolumeChangeInfo) -> Unit
) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != VOLUME_CHANGED_ACTION) return

        val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
        val value = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
        val aliasStreamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE_ALIAS, -1)

        Log.v(
            TAG,
            "VOLUME_CHANGED_ACTION: stream=${streamTypeName(streamType)}($streamType), " +
                "alias=${streamTypeName(aliasStreamType)}($aliasStreamType)"
        )

        val isValidStream = streamType >= 0 && value >= 0
        val isValidAlias = (aliasStreamType == streamType) || aliasStreamType < 0

        if (isValidStream && isValidAlias) {
            val maxValue = audioManager.getStreamMaxVolume(streamType)

            Log.d(TAG, "Volume changed: $value/$maxValue")
            onVolumeChange(
                VolumeChangeInfo(
                    value = value,
                    maxValue = maxValue,
                    streamType = streamType
                )
            )
        }
    }

    private fun streamTypeName(streamType: Int): String =
        when (streamType) {
            AudioManager.STREAM_VOICE_CALL -> "VOICE_CALL"
            AudioManager.STREAM_SYSTEM -> "SYSTEM"
            AudioManager.STREAM_RING -> "RING"
            AudioManager.STREAM_MUSIC -> "MUSIC"
            AudioManager.STREAM_ALARM -> "ALARM"
            AudioManager.STREAM_NOTIFICATION -> "NOTIFICATION"
            AudioManager.STREAM_DTMF -> "DTMF"
            AudioManager.STREAM_ACCESSIBILITY -> "ACCESSIBILITY"
            AudioManager.STREAM_ASSISTANT -> "ASSISTANT"
            9 -> "TTS"
            else -> "UNKNOWN($streamType)"
        }

    companion object {
        private const val TAG = "VolumeChangedReceiver"
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_TYPE_ALIAS = "android.media.EXTRA_VOLUME_STREAM_TYPE_ALIAS"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"

        fun intentFilter(): IntentFilter = IntentFilter(VOLUME_CHANGED_ACTION)
    }
}
