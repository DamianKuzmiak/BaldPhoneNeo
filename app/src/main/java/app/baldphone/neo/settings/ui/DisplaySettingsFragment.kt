// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.os.Build
import android.os.Bundle
import android.view.View

import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.data.StatusBarMode
import app.baldphone.neo.data.Theme
import app.baldphone.neo.extensions.apply
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsChoice
import app.baldphone.neo.settings.views.SettingsChoiceView

class DisplaySettingsFragment : BaseSettingsFragment(R.layout.fragment_display_settings) {
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        setupThemeChoice(view.findViewById(R.id.choice_theme))
        setupStatusBarChoice(view.findViewById(R.id.choice_status_bar))
    }

    private fun setupThemeChoice(choiceView: SettingsChoiceView) {
        val options =
            buildList {
                add(SettingsChoice(Theme.LIGHT, R.string.light))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(SettingsChoice(Theme.SYSTEM, R.string.theme_system_default))
                }
                add(SettingsChoice(Theme.DARK, R.string.dark))
            }
        val selected = Prefs.theme

        choiceView.setOptions(options)
        choiceView.selectOption(selected)
        choiceView.setOnOptionSelectedListener<Theme> { theme ->
            Prefs.theme = theme
            theme.apply()
        }
    }

    private fun setupStatusBarChoice(choiceView: SettingsChoiceView) {
        choiceView.setOptions(
            listOf(
                SettingsChoice(StatusBarMode.HIDDEN, R.string.nowhere),
                SettingsChoice(StatusBarMode.ONLY_HOME, R.string.only_home_screen),
                SettingsChoice(StatusBarMode.EVERYWHERE, R.string.everywhere)
            )
        )
        choiceView.selectOption(Prefs.statusBarMode)
        choiceView.setOnOptionSelectedListener<StatusBarMode> { mode ->
            val previous = Prefs.statusBarMode
            if (mode == previous) return@setOnOptionSelectedListener
            Prefs.statusBarMode = mode

            if (previous == StatusBarMode.EVERYWHERE || mode == StatusBarMode.EVERYWHERE) {
                requireActivity().recreate()
            }
        }
    }
}
