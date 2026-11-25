// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.views

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.Button

import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.withStyledAttributes
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewSettingsButtonBinding

/**
 * A clickable settings card with a title, an optional description and a trailing arrow.
 *
 * XML Attributes:
 * - `cardTitle`: Main text of the setting.
 * - `cardDescription`: Optional description, hidden when not set.
 */
class SettingsButtonView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : ConstraintLayout(context, attrs, defStyleAttr, R.style.SettingsCard_Clickable) {
        private val binding = ViewSettingsButtonBinding.inflate(LayoutInflater.from(context), this)

        init {
            attrs?.let {
                @SuppressLint("CustomViewStyleable")
                context.withStyledAttributes(it, R.styleable.SettingsCardView, 0, 0) {
                    setTitle(getString(R.styleable.SettingsCardView_cardTitle))
                    setDescription(getString(R.styleable.SettingsCardView_cardDescription))
                }
            }

            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                    }
                }
            )
        }

        /** Sets the main text of the button. */
        fun setTitle(title: CharSequence?) {
            binding.tvTitle.text = title
        }

        /** Sets the description; hides it when null or empty. */
        fun setDescription(description: CharSequence?) {
            binding.tvDesc.text = description
            binding.tvDesc.isVisible = !description.isNullOrEmpty()
        }
    }
