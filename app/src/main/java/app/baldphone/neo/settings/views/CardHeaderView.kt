// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.settings.views

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater

import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.withStyledAttributes
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewSettingsCardHeaderBinding

/**
 * Base for settings cards that show a heading title with an optional description above their own content.
 * The content layout of a subclass can constrain itself to `@id/tv_desc`.
 *
 * XML Attributes:
 * - `cardTitle`: Main text of the setting.
 * - `cardDescription`: Optional description, hidden when not set.
 */
abstract class CardHeaderView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : ConstraintLayout(context, attrs, defStyleAttr, R.style.SettingsCard) {
        private val headerBinding = ViewSettingsCardHeaderBinding.inflate(LayoutInflater.from(context), this)

        init {
            ViewCompat.setAccessibilityHeading(headerBinding.tvTitle, true)

            attrs?.let {
                @SuppressLint("CustomViewStyleable")
                context.withStyledAttributes(it, R.styleable.SettingsCardView, 0, 0) {
                    headerBinding.tvTitle.text = getString(R.styleable.SettingsCardView_cardTitle)

                    val description = getString(R.styleable.SettingsCardView_cardDescription)
                    headerBinding.tvDesc.text = description
                    headerBinding.tvDesc.isVisible = !description.isNullOrEmpty()
                }
            }
        }
    }
