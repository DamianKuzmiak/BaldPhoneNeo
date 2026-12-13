// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.content.Intent
import android.os.Bundle
import android.view.View

import androidx.annotation.IdRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.RecyclerView

import app.baldphone.neo.R
import app.baldphone.neo.settings.Item
import app.baldphone.neo.settings.SettingId
import app.baldphone.neo.settings.SettingsAdapter

class SettingsFragment : Fragment(R.layout.fragment_settings_list) {
    private val items =
        listOf(
            Item(SettingId.Home, R.string.edit_home_screen, R.drawable.ic_dashboard_customize),
            Item(SettingId.Display, R.string.display_settings, R.drawable.screen_on_button),
            Item(SettingId.Accessibility, R.string.accessibility_settings, R.drawable.ic_settings_accessibility),
            Item(SettingId.Calls, R.string.settings_calls_section, R.drawable.ic_settings_phone),
            Item(SettingId.Security, R.string.settings_security, R.drawable.ic_lock),
            Item(SettingId.System, R.string.settings_system, R.drawable.ic_manufacturing),
            Item(SettingId.Legacy, R.string.settings_old, R.drawable.ic_settings_application),
            Item(SettingId.Help, R.string.about, R.drawable.ic_info)
        )

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = SettingsAdapter(items) { handleSettingClick(it) }

        view.findViewById<RecyclerView>(R.id.recyclerView).apply {
            this.adapter = adapter

            val divider = DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL)
            ContextCompat.getDrawable(requireContext(), R.drawable.ll_divider)?.let {
                divider.setDrawable(it)
                addItemDecoration(divider)
            }
        }
    }

    private fun handleSettingClick(id: SettingId) {
        if (id is SettingId.Legacy) {
            startActivity(Intent(requireContext(), com.bald.uriah.baldphone.activities.SettingsActivity::class.java))
            return
        }

        @IdRes val actionId =
            when (id) {
                is SettingId.Home -> R.id.action_settings_to_home
                is SettingId.Display -> R.id.action_settings_to_display
                is SettingId.Accessibility -> R.id.action_settings_to_accessibility
                is SettingId.Calls -> R.id.action_settings_to_calls
                is SettingId.Security -> R.id.action_settings_to_security
                is SettingId.System -> R.id.action_settings_to_system
                is SettingId.Help -> R.id.action_settings_to_suppport
                is SettingId.Legacy -> return
            }
        findNavController().navigate(actionId)
    }
}
