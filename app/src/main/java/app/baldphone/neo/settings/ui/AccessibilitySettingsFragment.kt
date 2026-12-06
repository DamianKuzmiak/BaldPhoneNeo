// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.content.Intent
import android.os.Bundle
import android.view.View

import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsButtonView
import app.baldphone.neo.settings.views.SettingsChoice
import app.baldphone.neo.settings.views.SettingsChoiceView
import app.baldphone.neo.settings.views.SettingsSwitchButtonView

import com.bald.uriah.baldphone.activities.AccessibilityLevelChangerActivity

class AccessibilitySettingsFragment : BaseSettingsFragment(R.layout.fragment_accessibility_settings) {
    private val initialLevel = Prefs.accessibilityLevel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<SettingsButtonView>(R.id.bt_accessibility_level).setOnClickListener {
            startActivity(Intent(requireContext(), AccessibilityLevelChangerActivity::class.java))
        }

        view.findViewById<SettingsSwitchButtonView>(R.id.bt_accidental_touches).apply {
            setChecked(Prefs.useAccidentalGuard)
            setOnCheckedChangeListener { isChecked ->
                Prefs.useAccidentalGuard = isChecked
            }
        }

        setupDominantHand(view.findViewById(R.id.choice_strong_hand))
    }

    override fun onResume() {
        super.onResume()
        // Level is changed in legacy AccessibilityLevelChangerActivity -> recreate to rebuild views.
        if (initialLevel != Prefs.accessibilityLevel) {
            requireActivity().recreate()
        }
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
