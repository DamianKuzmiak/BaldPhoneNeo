// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.accessibility.AccessibilityEvent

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
    val onCheckedChanged: (Boolean) -> Unit
)

/**
 * A settings card with a title and a list of checkbox options, each shown as an icon and label.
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
                itemBinding.ivIcon.setImageResource(option.iconRes)
                itemBinding.tvLabel.setText(option.labelRes)
                itemBinding.cbOption.isChecked = option.isChecked

                itemBinding.root.setOnClickListener {
                    val newState = !itemBinding.cbOption.isChecked
                    itemBinding.cbOption.isChecked = newState
                    itemBinding.root.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
                    option.onCheckedChanged(newState)
                }

                ViewCompat.setAccessibilityDelegate(
                    itemBinding.root,
                    object : AccessibilityDelegateCompat() {
                        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                            super.onInitializeAccessibilityNodeInfo(host, info)
                            info.className = "android.widget.CheckBox"
                            info.isCheckable = true
                            info.setCheckedState(itemBinding.cbOption.isChecked)
                        }
                    }
                )

                container.addView(itemBinding.root)
            }

            container.enableAssistTouchHierarchy()
        }
    }
