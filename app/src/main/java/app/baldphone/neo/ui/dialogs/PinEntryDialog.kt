// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.dialogs

import android.content.Context
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.inputmethod.EditorInfo

import androidx.core.widget.doAfterTextChanged

import app.baldphone.neo.R
import app.baldphone.neo.databinding.DialogPinEntryBinding

/**
 * Dialog asking for the PIN. Automatically closes when the PIN matches.
 */
object PinEntryDialog {
    /**
     * Asks for the PIN and calls [onVerified] when it equals [expectedPin]. Returns the shown dialog.
     */
    fun show(
        context: Context,
        expectedPin: String,
        onVerified: () -> Unit
    ): BaldDialog {
        val binding = DialogPinEntryBinding.inflate(LayoutInflater.from(context))
        lateinit var dialog: BaldDialog

        fun showWrongPinError() {
            // Clear first! Clearing triggers the text listener, which resets the error.
            binding.etPin.text?.clear()
            binding.tilPin.error = context.getString(R.string.dialog_pin_incorrect)
        }

        dialog =
            context
                .baldDialog {
                    setTitle(R.string.dialog_pin_title)
                    setCustomView(binding.root)
                    autoDismiss = false
                    setPositiveButton(R.string.ok) {
                        // A correct PIN is accepted as soon as it is typed
                        showWrongPinError()
                    }
                    setNegativeButton(R.string.cancel) { it.dismiss() }
                }.create()

        binding.etPin.doAfterTextChanged { text ->
            binding.tilPin.error = null
            if (text?.toString() == expectedPin) {
                dialog.dismiss()
                onVerified()
            }
        }

        binding.tvForgotPin.setOnClickListener { PinRecoveryDialog.show(context) }

        binding.etPin.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                // A correct PIN is accepted as soon as it is typed
                showWrongPinError()
                true
            } else {
                false
            }
        }

        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        dialog.show()
        binding.etPin.requestFocus()
        return dialog
    }
}
