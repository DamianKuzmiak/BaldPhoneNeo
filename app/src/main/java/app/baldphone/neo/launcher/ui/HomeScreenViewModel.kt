// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.app.Application

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

import app.baldphone.neo.audio.VolumeChangeInfo
import app.baldphone.neo.audio.VolumeControl
import app.baldphone.neo.features.home.data.HomePinsRepository
import app.baldphone.neo.features.home.model.HomePinItem

/**
 * ViewModel for [HomeScreenActivity].
 */
class HomeScreenViewModel(application: Application) : AndroidViewModel(application) {
    private val homePinsRepository = HomePinsRepository(application)

    /** Volume changes caused by [raiseVolume] and [lowerVolume], to be shown to the user. */
    private val _volumeChanges = Channel<VolumeChangeInfo>(Channel.CONFLATED)
    val volumeChanges: Flow<VolumeChangeInfo> = _volumeChanges.receiveAsFlow()

    private val volumeControl = VolumeControl(application) { _volumeChanges.trySend(it) }

    // --- Public API ---

    /** The list of pinned apps and contacts. */
    val homePins: StateFlow<List<HomePinItem>> =
        homePinsRepository.homePinsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS),
            initialValue = emptyList()
        )

    /** Raises the suggested volume. */
    fun raiseVolume() = volumeControl.raiseSuggestedVolume()

    /** Lowers the suggested volume. */
    fun lowerVolume() = volumeControl.lowerSuggestedVolume()

    override fun onCleared() {
        volumeControl.release()
    }

    private companion object {
        private const val SUBSCRIBE_TIMEOUT_MS = 5_000L
    }
}
