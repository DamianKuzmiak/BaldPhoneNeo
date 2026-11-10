// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.os.Bundle
import android.view.View

import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsChoice
import app.baldphone.neo.settings.views.SettingsChoiceView
import app.baldphone.neo.settings.views.SettingsSwitchButtonView

class AccessibilitySettingsFragment : BaseSettingsFragment(R.layout.fragment_accessibility_settings) {
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<SettingsSwitchButtonView>(R.id.bt_accidental_touches).apply {
            setChecked(Prefs.useAccidentalGuard)
            setOnCheckedChangeListener { isChecked ->
                Prefs.useAccidentalGuard = isChecked
            }
        }

        setupDominantHand(view.findViewById(R.id.choice_strong_hand))
    }

    private fun setupDominantHand(choiceView: SettingsChoiceView) {
        choiceView.setOptions(
            listOf(
                SettingsChoice(false, R.string.left_handed),
                SettingsChoice(true, R.string.right_handed)
            )
        )
        choiceView.selectOption(Prefs.isRightHanded)
        choiceView.setOnOptionSelectedListener<Boolean> { isRightHanded ->
            if (isRightHanded == Prefs.isRightHanded) return@setOnOptionSelectedListener
            Prefs.isRightHanded = isRightHanded
            requireActivity().recreate()
        }
    }
}
