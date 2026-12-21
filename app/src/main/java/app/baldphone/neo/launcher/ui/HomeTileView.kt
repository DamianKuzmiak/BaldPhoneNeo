// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.withStyledAttributes

import coil3.dispose

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewHomeTileBinding
import app.baldphone.neo.extensions.setClickableAccessibilityRole

/**
 * A tile on a [HomePage2], [HomePage3] pages: an icon with a title.
 *
 * XML Attributes:
 * - `tileIcon`: Icon drawable.
 * - `tileTitle`: Title text.
 */
class HomeTileView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : LinearLayout(context, attrs, defStyleAttr, R.style.HomeTile) {
        private val binding = ViewHomeTileBinding.inflate(LayoutInflater.from(context), this)

        /** The icon view, exposed for image loaders. */
        val iconView: ImageView
            get() = binding.ivIcon

        init {
            context.withStyledAttributes(attrs, R.styleable.HomeTileView) {
                val iconResId = getResourceId(R.styleable.HomeTileView_tileIcon, 0)
                if (iconResId != 0) {
                    setIcon(iconResId)
                }
                setTitle(getString(R.styleable.HomeTileView_tileTitle))
            }
            setClickableAccessibilityRole()
        }

        /** Resets the icon, the title and the click listener. */
        fun reset() {
            binding.ivIcon.dispose()
            binding.ivIcon.setImageDrawable(null)
            binding.tvTitle.text = null
            setOnClickListener(null)
        }

        fun setIcon(
            @DrawableRes resId: Int
        ) {
            binding.ivIcon.setImageResource(resId)
        }

        fun setIcon(drawable: Drawable?) {
            binding.ivIcon.setImageDrawable(drawable)
        }

        fun setTitle(
            @StringRes resId: Int
        ) {
            binding.tvTitle.setText(resId)
        }

        fun setTitle(title: CharSequence?) {
            binding.tvTitle.text = title
        }
    }
