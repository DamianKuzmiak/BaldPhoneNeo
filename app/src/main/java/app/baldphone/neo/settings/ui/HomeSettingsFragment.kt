// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.os.Bundle
import android.view.View

import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController

import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.databinding.ContentCustomPhoneBinding
import app.baldphone.neo.databinding.FragmentHomeSettingsBinding
import app.baldphone.neo.flashlight.FlashLightController
import app.baldphone.neo.launcher.data.TopBarItem
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsCheckOption
import app.baldphone.neo.ui.dialogs.DialogChoice
import app.baldphone.neo.ui.dialogs.showChoiceDialog
import app.baldphone.neo.utils.PhoneNumberUtils
import app.baldphone.neo.utils.getDeviceRegion
import app.baldphone.neo.utils.hasAdjustableVolume

class HomeSettingsFragment : BaseSettingsFragment(R.layout.fragment_home_settings) {
    private var binding: FragmentHomeSettingsBinding? = null
    private var contentBinding: ContentCustomPhoneBinding? = null

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentHomeSettingsBinding.bind(view).also { this.binding = it }
        binding.btEditHomeScreen.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_page1_editor)
        }

        setupTopBarIconSettings(binding)
        setupCustomPhoneSwitch(binding)
    }

    override fun onPause() {
        super.onPause()
        contentBinding?.let { content ->
            // Persist the number.
            val formatted = formatPhoneNumberInput(content)
            Prefs.homePhoneNumber = formatted.ifEmpty { null }

            // An empty number means there is nothing to display, so disable the feature.
            if (formatted.isEmpty()) {
                Prefs.isHomePhoneNumberEnabled = false
                binding?.btCustomPhoneSwitch?.setChecked(false)
                binding?.btCustomPhoneSwitch?.setContentVisible(false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
        contentBinding = null
    }

    // --- Private ---

    private fun setupTopBarIconSettings(binding: FragmentHomeSettingsBinding) {
        val context = requireContext()
        val options =
            TopBarItem.entries.mapNotNull { item ->
                val (labelRes, iconRes) =
                    when (item) {
                        TopBarItem.FLASHLIGHT -> {
                            if (!FlashLightController.isFlashHardwarePresent(context)) return@mapNotNull null
                            R.string.flashlight to R.drawable.flashlight_on_background
                        }

                        TopBarItem.SOUND -> {
                            if (!context.hasAdjustableVolume()) return@mapNotNull null
                            R.string.sound_mode to R.drawable.sound_on_background
                        }
                    }

                SettingsCheckOption(
                    labelRes = labelRes,
                    iconRes = iconRes,
                    isChecked = Prefs.isTopBarItemVisible(item),
                    onCheckedChanged = { isChecked -> Prefs.setTopBarItemVisible(item, isChecked) },
                    onSettingsClick =
                        when (item) {
                            TopBarItem.SOUND -> ::showSoundIconTapDialog
                            else -> null
                        }
                )
            }

        if (options.isEmpty()) {
            binding.checkTopBarIcons.isVisible = false
            return
        }

        binding.checkTopBarIcons.setOptions(options)
    }

    private fun showSoundIconTapDialog() {
        val context = requireContext()
        context.showChoiceDialog(
            titleRes = R.string.dialog_sound_icon_tap_title,
            iconRes = R.drawable.sound_on_background,
            choices =
                listOf(
                    DialogChoice(false, context.getString(R.string.dialog_sound_icon_tap_option_toggle)),
                    DialogChoice(true, context.getString(R.string.dialog_sound_icon_tap_option_menu))
                ),
            selectedKey = Prefs.isSoundIconTapOpeningMenu
        ) { shouldOpenMenu ->
            Prefs.isSoundIconTapOpeningMenu = shouldOpenMenu
        }
    }

    private fun setupCustomPhoneSwitch(binding: FragmentHomeSettingsBinding) {
        val contentView = binding.btCustomPhoneSwitch.setContentView(R.layout.content_custom_phone)
        val content = ContentCustomPhoneBinding.bind(contentView).also { contentBinding = it }

        binding.btCustomPhoneSwitch.setChecked(Prefs.isHomePhoneNumberEnabled)
        binding.btCustomPhoneSwitch.setContentVisible(Prefs.isHomePhoneNumberEnabled)
        content.etCustomPhoneNumber.setText(Prefs.homePhoneNumber.orEmpty())

        binding.btCustomPhoneSwitch.setOnCheckedChangeListener { isChecked ->
            Prefs.isHomePhoneNumberEnabled = isChecked
            binding.btCustomPhoneSwitch.setContentVisible(isChecked)
        }

        // Format the input visually when focus is lost.
        content.etCustomPhoneNumber.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                formatPhoneNumberInput(content)
            }
        }
    }

    private fun formatPhoneNumberInput(content: ContentCustomPhoneBinding): String {
        val etNumber = content.etCustomPhoneNumber
        val entered =
            etNumber.text
                ?.toString()
                ?.trim()
                .orEmpty()

        if (entered.isEmpty()) return ""

        val region = requireContext().getDeviceRegion()
        val formatted = PhoneNumberUtils.formatSmartly(entered, region)
        if (entered != formatted) {
            etNumber.setText(formatted)
        }
        return formatted
    }
}
