// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.system

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation.fragment.findNavController

import app.baldphone.neo.R
import app.baldphone.neo.core.assisttouch.enableAssistTouchHierarchy
import app.baldphone.neo.extensions.setClickableAccessibilityRole
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.utils.DefaultLauncher

class SystemSettingsFragment : BaseSettingsFragment(R.layout.fragment_system_settings) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindSettingItem(
            view.findViewById(R.id.btn_permissions),
            R.string.permissions_part,
            R.drawable.grant_all_permissions_on_button
        ) {
            findNavController().navigate(R.id.action_system_to_permissions)
        }

        bindSettingItem(
            view.findViewById(R.id.btn_language),
            R.string.language,
            R.drawable.translate_on_button
        ) {
            findNavController().navigate(R.id.action_system_to_language)
        }

        bindSettingItem(
            view.findViewById(R.id.btn_set_home_screen),
            R.string.set_home_screen,
            R.drawable.home_on_button,
            endIconRes = R.drawable.link_external // this button opens an external app
        ) {
            DefaultLauncher.request(requireActivity())
        }
    }

    private fun bindSettingItem(
        item: View,
        @StringRes titleRes: Int,
        @DrawableRes iconRes: Int,
        @DrawableRes endIconRes: Int? = null,
        onClick: () -> Unit
    ) {
        item.apply {
            findViewById<TextView>(R.id.title).setText(titleRes)
            findViewById<ImageView>(R.id.icon).setImageResource(iconRes)
            endIconRes?.let {
                findViewById<ImageView>(R.id.arrow).setImageResource(it)
            }
            contentDescription = context.getString(titleRes)

            setOnClickListener { onClick() }

            setClickableAccessibilityRole()
            enableAssistTouchHierarchy()
        }
    }
}
