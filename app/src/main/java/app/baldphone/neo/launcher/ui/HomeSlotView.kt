// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewHomeButtonBinding
import app.baldphone.neo.extensions.setClickableAccessibilityRole

/**
 * A button (tile) on the [HomePage1] page: it shows an icon with a title and a notification badge.
 *
 * XML Attributes:
 * - `tileIcon`: Icon drawable.
 * - `tileTitle`: Title text.
 */
class HomeSlotView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : FrameLayout(context, attrs, defStyleAttr) {
        private val binding = ViewHomeButtonBinding.inflate(LayoutInflater.from(context), this)

        /** The icon view, exposed for image loaders. */
        val iconView: ImageView
            get() = binding.ivAppIcon

        init {
            isClickable = true
            isFocusable = true

            @SuppressLint("CustomViewStyleable")
            context.withStyledAttributes(attrs, R.styleable.HomeButtonView) {
                val iconResId = getResourceId(R.styleable.HomeButtonView_tileIcon, 0)
                if (iconResId != 0) {
                    setIcon(iconResId)
                }
                setTitle(getString(R.styleable.HomeButtonView_tileTitle))
            }
            setClickableAccessibilityRole()
        }

        fun setIcon(
            @DrawableRes resId: Int
        ) {
            binding.ivAppIcon.setImageResource(resId)
        }

        fun setIcon(drawable: Drawable?) {
            binding.ivAppIcon.setImageDrawable(drawable)
        }

        fun setTitle(
            @StringRes resId: Int
        ) {
            binding.tvAppLabel.setText(resId)
        }

        fun setTitle(title: CharSequence?) {
            binding.tvAppLabel.text = title
        }

        fun setBadgeVisible(visible: Boolean) {
            binding.tvNotificationBadge.isVisible = visible
        }
    }
