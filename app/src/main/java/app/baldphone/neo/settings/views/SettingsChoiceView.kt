// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources

import com.google.android.material.button.MaterialButton

import app.baldphone.neo.R
import app.baldphone.neo.core.assisttouch.enableAssistTouchHierarchy
import app.baldphone.neo.databinding.ViewSettingsChoiceBinding

data class SettingsChoice<T>(
    val key: T,
    @StringRes val labelRes: Int
)

/**
 * A settings card for picking exactly one of several options (e.g. Theme: Light / System / Dark),
 * presented as a horizontal segmented button.
 *
 * Options are provided from code via [setOptions] (the list may depend on runtime conditions).
 *
 * XML Attributes (from [CardHeaderView]):
 * - `cardTitle`: Main text of the setting.
 * - `cardDescription`: Optional description, hidden when not set.
 */
class SettingsChoiceView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : CardHeaderView(context, attrs, defStyleAttr) {
        private val binding = ViewSettingsChoiceBinding.inflate(LayoutInflater.from(context), this)

        private var keys: List<Any?> = emptyList()
        private var onSelectionChanged: ((Any?) -> Unit)? = null

        /** Replaces all options. */
        fun <T> setOptions(options: List<SettingsChoice<T>>) {
            val optionsLayout = binding.toggleOptions
            optionsLayout.clearChecked()
            optionsLayout.removeAllViews()

            keys = options.map { it.key }
            val inflater = LayoutInflater.from(context)
            options.forEach { option ->
                val button =
                    inflater.inflate(
                        R.layout.item_settings_choice_option,
                        optionsLayout,
                        false
                    ) as MaterialButton
                button.id = generateViewId()
                button.setText(option.labelRes)
                button.setOnClickListener { onSelectionChanged?.invoke(option.key) }
                optionsLayout.addView(button)
            }
            optionsLayout.enableAssistTouchHierarchy()
        }

        /** Selects the option with [key] */
        fun <T> selectOption(key: T) {
            val index = keys.indexOf(key)
            if (index < 0) return
            val button = binding.toggleOptions.getChildAt(index) as? MaterialButton ?: return
            binding.toggleOptions.check(button.id)
        }

        /** Marks the option with [key] as not working (red background, warning icon) or restores its normal look. */
        fun <T> setOptionError(key: T, isError: Boolean) {
            val index = keys.indexOf(key)
            if (index < 0) return

            val button = binding.toggleOptions.getChildAt(index) as? MaterialButton ?: return
            if (!isError) {
                button.backgroundTintList = getColorStateList(R.color.segment_background)
                button.icon = null
            } else {
                button.backgroundTintList = getColorStateList(R.color.segment_background_error)
                button.setIconResource(R.drawable.ic_warning)

                button.iconTint = getColorStateList(R.color.segment_content)
                button.iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
                button.iconPadding = resources.getDimensionPixelSize(R.dimen.settings_choice_icon_padding)
                button.iconSize = resources.getDimensionPixelSize(R.dimen.settings_choice_icon_size)
            }
        }

        /** Sets a listener invoked with the key of the option clicked by the user (called on *every* click). */
        fun <T> setOnOptionSelectedListener(listener: (T) -> Unit) {
            @Suppress("UNCHECKED_CAST")
            onSelectionChanged = { key -> listener(key as T) }
        }

        private fun getColorStateList(
            @ColorRes id: Int
        ) =
            AppCompatResources.getColorStateList(context, id)
    }
