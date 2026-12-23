// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.CheckBox
import android.widget.TextView

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat

import app.baldphone.neo.core.assisttouch.enableAssistTouchHierarchy
import app.baldphone.neo.databinding.ItemSettingsCheckOptionBinding
import app.baldphone.neo.databinding.ViewSettingsCheckGroupBinding
import app.baldphone.neo.extensions.setCheckedState

data class SettingsCheckOption(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val isChecked: Boolean,
    val onCheckedChanged: (Boolean) -> Unit,
    val onSettingsClick: (() -> Unit)? = null
)

/**
 * A settings card with a title and a list of checkbox options, each shown as an icon and label,
 * and optional settings button (gear icon).
 *
 * XML Attributes:
 * - `cardTitle`: Main text of the setting.
 * - `cardDescription`: Optional static description, hidden when not set.
 */
class CheckboxGroupView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : CardHeaderView(context, attrs, defStyleAttr) {
        private val binding = ViewSettingsCheckGroupBinding.inflate(LayoutInflater.from(context), this)

        /** Replaces all options. */
        fun setOptions(options: List<SettingsCheckOption>) {
            val container = binding.llOptions
            container.removeAllViews()

            val inflater = LayoutInflater.from(context)
            options.forEach { option ->
                val itemBinding = ItemSettingsCheckOptionBinding.inflate(inflater, container, false)
                bindOption(itemBinding, option)
                container.addView(itemBinding.root)
            }

            container.enableAssistTouchHierarchy()
        }

        private fun bindOption(binding: ItemSettingsCheckOptionBinding, option: SettingsCheckOption) =
            with(binding) {
                ivIcon.setImageResource(option.iconRes)
                tvLabel.setText(option.labelRes)
                cbOption.isChecked = option.isChecked

                val onSettingsClick = option.onSettingsClick
                if (onSettingsClick != null) {
                    vSettingsDivider.visibility = VISIBLE
                    ibSettings.visibility = VISIBLE
                    ibSettings.setOnClickListener { onSettingsClick() }
                    updateSettingsButton(binding, option.isChecked)
                }

                vCheckRipple.setOnClickListener {
                    val isChecked = !cbOption.isChecked
                    cbOption.isChecked = isChecked

                    if (onSettingsClick != null) {
                        updateSettingsButton(binding, isChecked)
                    }

                    option.onCheckedChanged(isChecked)
                }

                ViewCompat.setAccessibilityDelegate(
                    vCheckRipple,
                    CheckboxAccessibilityDelegate(tvLabel, cbOption)
                )
            }

        private fun updateSettingsButton(binding: ItemSettingsCheckOptionBinding, isEnabled: Boolean) {
            binding.ibSettings.isEnabled = isEnabled
            binding.ibSettings.alpha = if (isEnabled) 1.0f else DISABLED_ALPHA
        }

        private class CheckboxAccessibilityDelegate(
            private val labelView: TextView,
            private val checkBox: CheckBox
        ) : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = CheckBox::class.java.name
                info.text = labelView.text
                info.isCheckable = true
                info.setCheckedState(checkBox.isChecked)
            }
        }

        private companion object {
            const val DISABLED_ALPHA = 0.4f
        }
    }
