// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View

import androidx.activity.result.contract.ActivityResultContracts

import app.baldphone.neo.R
import app.baldphone.neo.launcher.apps.ui.AppsActivity
import app.baldphone.neo.launcher.data.HomeSlot
import app.baldphone.neo.launcher.ui.HomePage1
import app.baldphone.neo.settings.BaseSettingsFragment

/** Lets the user choose what each button of the first home page opens. */
class Page1EditorFragment : BaseSettingsFragment(R.layout.fragment_page_1_editor) {
    private var homePage1: HomePage1? = null

    private val appPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode != Activity.RESULT_OK || data == null) return@registerForActivityResult

            val component = data.component
            val key = data.getStringExtra(AppsActivity.CHOOSE_MODE)
            val slot = HomeSlot.fromKey(key)
            if (component == null || slot == null) return@registerForActivityResult

            val userId = data.getLongExtra(AppsActivity.EXTRA_USER_ID, 0L)
            homePage1?.setCustomApp(slot, component, userId)
        }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        homePage1 =
            view.findViewById<HomePage1>(R.id.home_page_1).apply {
                onCustomAppRequested = { slot ->
                    appPicker.launch(
                        Intent(requireContext(), AppsActivity::class.java)
                            .putExtra(AppsActivity.CHOOSE_MODE, slot.key)
                    )
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        homePage1 = null
    }
}
