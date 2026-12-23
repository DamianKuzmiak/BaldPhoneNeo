// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.dialogs

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import app.baldphone.neo.R
import app.baldphone.neo.core.assisttouch.enableAssistTouchHierarchy

/** A single option of the dialog shown by [showChoiceDialog]. */
data class DialogChoice<T>(
    val key: T,
    val label: CharSequence
)

/**
 * Shows a [BaldDialog] with a single-choice list of [choices] (radio buttons) and OK / Cancel buttons.
 *
 * When [selectedKey] is `null` or matching no choice, nothing is selected.
 * Pressing OK without a selection closes the dialog and does not call [onConfirm] -> nothing happens.
 */
fun <T> Context.showChoiceDialog(
    @StringRes titleRes: Int,
    @DrawableRes iconRes: Int = 0,
    choices: List<DialogChoice<T>>,
    selectedKey: T? = null,
    onConfirm: (T) -> Unit
): BaldDialog {
    val styledContext = ContextThemeWrapper(this, R.style.DialogRadioButton)
    val initialIndex = choices.indexOfFirst { it.key == selectedKey }

    val radioButtons =
        choices.map { choice ->
            RadioButton(styledContext).apply {
                id = View.generateViewId()
                text = choice.label
            }
        }

    val radioGroup =
        RadioGroup(this).apply {
            radioButtons.forEach {
                addView(it)
                enableAssistTouchHierarchy()
            }
        }

    radioButtons.getOrNull(initialIndex)?.let { radioGroup.check(it.id) }

    return baldDialog {
        setTitle(titleRes)
        if (iconRes != 0) setIcon(iconRes)
        setCustomView(radioGroup)
        setPositiveButton(android.R.string.ok) {
            val checkedId = radioGroup.checkedRadioButtonId
            val checkedView = radioGroup.findViewById<View>(checkedId)
            val checkedIndex = radioGroup.indexOfChild(checkedView)
            choices.getOrNull(checkedIndex)?.let { onConfirm(it.key) }
        }
        setNegativeButton(android.R.string.cancel)
    }.show()
}
