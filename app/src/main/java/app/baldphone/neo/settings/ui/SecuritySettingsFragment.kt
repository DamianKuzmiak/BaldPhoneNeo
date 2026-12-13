// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat.Type.ime
import androidx.core.widget.doAfterTextChanged

import app.baldphone.neo.R
import app.baldphone.neo.data.PinPolicy
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.databinding.ContentPinBinding
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsSwitchButtonView

class SecuritySettingsFragment : BaseSettingsFragment(R.layout.fragment_security_settings) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupLockSwitch(view.findViewById(R.id.bt_protect_settings))
    }

    // --- Private ---

    private fun setupLockSwitch(lockSwitch: SettingsSwitchButtonView) {
        val contentView = lockSwitch.setContentView(R.layout.content_pin)
        val pinBinding = ContentPinBinding.bind(contentView)

        // With an invalid PIN the setting is switched off, so user knows the lock is not active.
        if (!Prefs.isSettingsLockActive) Prefs.settingsLockEnabled = false

        val isLockEnabled = Prefs.settingsLockEnabled
        lockSwitch.setChecked(isLockEnabled)
        lockSwitch.setContentVisible(isLockEnabled)
        if (isLockEnabled) {
            pinBinding.etPin.setText(Prefs.settingsLockPin)
        }
        showPinFeedback(pinBinding)
        clearFocusOnDone(pinBinding.etPin)

        pinBinding.etPin.doAfterTextChanged { text ->
            val entered = text?.toString().orEmpty()
            Prefs.settingsLockPin = entered.takeIf(PinPolicy::isValidFormat)
            showPinFeedback(pinBinding)
        }

        lockSwitch.setOnCheckedChangeListener { isChecked ->
            Prefs.settingsLockEnabled = isChecked
            lockSwitch.setContentVisible(isChecked)

            if (isChecked) {
                // Focus the field
                pinBinding.etPin.requestFocus()
                windowInsetsController(pinBinding.etPin).show(ime())
            } else {
                // Switching off clears the PIN, so enabling Lock again requires typing a new PIN,
                // making it visible to the user.
                Prefs.settingsLockPin = null
                pinBinding.etPin.setText("")
            }
        }
    }

    private fun showPinFeedback(binding: ContentPinBinding) {
        val pinLayout = binding.tilPin
        val typedPin =
            binding.etPin.text
                ?.toString()
                .orEmpty()

        when {
            PinPolicy.isValidFormat(typedPin) -> {
                pinLayout.error = null
                pinLayout.helperText = getString(R.string.settings_security_pin_helper_valid)
            }

            typedPin.isEmpty() -> {
                pinLayout.error = null
                pinLayout.helperText = getPinHelperMessage()
            }

            else -> {
                pinLayout.error = getPinHelperMessage()
                pinLayout.helperText = null
            }
        }
    }

    private fun getPinHelperMessage() =
        getString(R.string.settings_security_pin_helper_hint, PinPolicy.MIN_LENGTH, PinPolicy.MAX_LENGTH)

    private fun clearFocusOnDone(pinField: EditText) {
        pinField.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                pinField.clearFocus()
                windowInsetsController(pinField).hide(ime())
                true
            } else {
                false
            }
        }
    }

    private fun windowInsetsController(anchor: View) =
        WindowCompat.getInsetsController(requireActivity().window, anchor)
}
