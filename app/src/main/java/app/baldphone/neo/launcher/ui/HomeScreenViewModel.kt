// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.app.Application

import androidx.lifecycle.AndroidViewModel

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

import app.baldphone.neo.audio.VolumeChangeInfo
import app.baldphone.neo.audio.VolumeControl

/**
 * ViewModel for [HomeScreenActivity].
 */
class HomeScreenViewModel(application: Application) : AndroidViewModel(application) {
    /** Volume changes caused by [raiseVolume] and [lowerVolume], to be shown to the user. */
    private val _volumeChanges = Channel<VolumeChangeInfo>(Channel.CONFLATED)
    val volumeChanges: Flow<VolumeChangeInfo> = _volumeChanges.receiveAsFlow()

    private val volumeControl = VolumeControl(application) { _volumeChanges.trySend(it) }

    // --- Public API ---

    /** Raises the suggested volume. */
    fun raiseVolume() = volumeControl.raiseSuggestedVolume()

    /** Lowers the suggested volume. */
    fun lowerVolume() = volumeControl.lowerSuggestedVolume()

    override fun onCleared() {
        volumeControl.release()
    }
}
