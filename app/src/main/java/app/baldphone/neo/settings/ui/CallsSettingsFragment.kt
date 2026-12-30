// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.ui

import android.os.Bundle
import android.view.View

import androidx.core.view.isVisible

import app.baldphone.neo.R
import app.baldphone.neo.core.tts.TtsChecker
import app.baldphone.neo.data.DialpadSound
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.features.calls.CallUtils
import app.baldphone.neo.settings.BaseSettingsFragment
import app.baldphone.neo.settings.views.SettingsChoice
import app.baldphone.neo.settings.views.SettingsChoiceView
import app.baldphone.neo.settings.views.SettingsSwitchButtonView
import app.baldphone.neo.ui.dialogs.BaldSnackbar
import app.baldphone.neo.utils.openTextToSpeechSettings

class CallsSettingsFragment : BaseSettingsFragment(R.layout.fragment_calls_settings) {
    private val ttsChecker = TtsChecker()

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val btConfirmCalls = view.findViewById<SettingsSwitchButtonView>(R.id.bt_confirm_calls)
        btConfirmCalls.apply {
            setChecked(Prefs.shouldConfirmCalls)
            setOnCheckedChangeListener { isChecked -> Prefs.shouldConfirmCalls = isChecked }
        }

        // We check Dual SIM visibility only once when the view is created.
        // To keep the code simple, we ignore rare edge cases like inserting/removing
        // a SIM card while this screen is open or returning from system settings.
        if (CallUtils.hasMultipleSims(requireContext())) {
            val btDualSim = view.findViewById<SettingsSwitchButtonView>(R.id.bt_dual_sim)
            btDualSim.apply {
                isVisible = true
                setChecked(Prefs.isDualSimActive)
                setOnCheckedChangeListener { isChecked -> Prefs.isDualSimActive = isChecked }
            }
        }

        setupDialerSoundsChoice(view.findViewById(R.id.choice_dialer_sounds))
    }

    override fun onDestroyView() {
        ttsChecker.cancel()
        super.onDestroyView()
    }

    private fun setupDialerSoundsChoice(choiceView: SettingsChoiceView) {
        choiceView.setOptions(
            listOf(
                SettingsChoice(DialpadSound.OFF, R.string.settings_dialpad_sounds_off),
                SettingsChoice(DialpadSound.DTMF, R.string.settings_dialpad_sounds_tones),
                SettingsChoice(DialpadSound.VOICE, R.string.settings_dialpad_sounds_speech)
            )
        )
        choiceView.selectOption(Prefs.dialpadSound)
        choiceView.setOnOptionSelectedListener<DialpadSound> { sound ->
            Prefs.dialpadSound = sound
            updateDialpadSoundChoice(choiceView, sound, shouldNotify = true)
        }

        updateDialpadSoundChoice(choiceView, Prefs.dialpadSound)
    }

    private fun updateDialpadSoundChoice(
        choiceView: SettingsChoiceView,
        sound: DialpadSound,
        shouldNotify: Boolean = false
    ) {
        if (sound == DialpadSound.VOICE) {
            ttsChecker.verify(requireContext()) { isAvailable ->
                choiceView.setOptionError(DialpadSound.VOICE, !isAvailable)
                if (!isAvailable && shouldNotify) notifyVoiceUnavailable()
            }
        } else {
            ttsChecker.cancel()
            choiceView.setOptionError(DialpadSound.VOICE, false)
        }
    }

    /** The exact cause is logged by [app.baldphone.neo.core.tts.SpeechEngine],
     * the user only gets a generic message and a way to fix it. */
    private fun notifyVoiceUnavailable() {
        val activity = requireActivity()
        BaldSnackbar.show(
            activity,
            getText(R.string.settings_dialpad_sounds_speech_unavailable),
            BaldSnackbar.TYPE_WARNING,
            BaldSnackbar.LENGTH_LONG,
            getText(R.string.open_phone_settings)
        ) {
            activity.openTextToSpeechSettings()
        }
    }
}
