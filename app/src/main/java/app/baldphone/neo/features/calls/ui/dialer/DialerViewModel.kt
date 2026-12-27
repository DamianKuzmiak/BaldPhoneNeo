// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.calls.ui.dialer

import android.app.Application
import android.util.Log

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import app.baldphone.neo.features.contacts.data.ContactRepository
import app.baldphone.neo.features.contacts.model.ContactItemType
import app.baldphone.neo.utils.PhoneNumberUtils
import app.baldphone.neo.utils.getDeviceRegion

/**
 * ViewModel for the DialerActivity:
 */
class DialerViewModel(application: Application) : AndroidViewModel(application) {
    // Raw number input (unformatted)
    private val _rawNumber = MutableStateFlow("")
    val rawNumber: StateFlow<String> = _rawNumber.asStateFlow()

    private val _openSettingsEvent = Channel<Unit>(Channel.CONFLATED)
    val openSettingsEvent = _openSettingsEvent.receiveAsFlow()

    private val deviceRegion: String = application.getDeviceRegion()
    private val contactRepository = ContactRepository.getInstance(application)

    // Formatted number for display, always derived from the raw number
    val formattedNumber: StateFlow<String> =
        rawNumber
            .map { PhoneNumberUtils.formatAsYouType(it, deviceRegion) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = ""
            )

    val searchResults: StateFlow<List<ContactItemType>?> =
        contactRepository
            .observeDialer(rawNumber)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    /** Trigger a full refresh of the contact data. Useful after permissions are granted. */
    fun refresh() {
        viewModelScope.launch {
            contactRepository.refresh()
        }
    }

    /** Called by the Activity when the user scrolls near the end of the list. */
    fun loadNextPage() {
        Log.d("DialerViewModel", "loadNextPage: Requesting more dialer results")
        contactRepository.loadNextDialerPage()
    }

    /** Add a digit to the number. */
    fun addDigit(digit: Char) {
        _rawNumber.update { it + digit }
        handleHiddenCode()
    }

    /** Remove the last digit from the number. */
    fun removeLastDigit() {
        _rawNumber.update { it.dropLast(1) }
    }

    /** Clear all digits. */
    fun clearNumber() {
        _rawNumber.value = ""
    }

    /**
     * Replaces the number with the dialable characters found in [text] (digits, `+`, `*`, `#`).
     *
     * @return `true` if anything dialable was found and the number was replaced.
     */
    fun pasteNumber(text: CharSequence?): Boolean {
        val filtered = text?.filter { it.isDigit() || it in DIALABLE_SYMBOLS }?.toString()
        if (filtered.isNullOrEmpty()) return false
        _rawNumber.value = filtered
        return true
    }

    private fun handleHiddenCode() {
        if (_rawNumber.value == SETTINGS_SHORTCUT_CODE) {
            // _rawNumber.value = ""
            _openSettingsEvent.trySend(Unit)
        }
    }

    private companion object {
        const val DIALABLE_SYMBOLS = "+*#"

        /** Bypass code to access locked Settings if you forget the PIN: `*#settings#*`. */
        const val SETTINGS_SHORTCUT_CODE = "*#73884647#*"
    }
}
