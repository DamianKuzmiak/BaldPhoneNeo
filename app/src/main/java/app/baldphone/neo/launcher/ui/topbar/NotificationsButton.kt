// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.topbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue

import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

import app.baldphone.neo.R
import app.baldphone.neo.features.notifications.data.NotificationRepository

class NotificationsButton
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = android.R.attr.imageButtonStyle
    ) : AppCompatImageButton(context, attrs, defStyleAttr) {
        private val alotDrawable by lazy {
            AppCompatResources.getDrawable(context, R.drawable.notification_alot_on_background)?.mutate()
        }

        private var decorationColorOnBackground: Int = 0
        private var countText: String? = null
        private var showCount = true

        private val countPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                color = ContextCompat.getColor(context, R.color.home_screen_top_bar_background)
            }

        init {
            val typedValue = TypedValue()
            context.theme.resolveAttribute(R.attr.bald_decoration_on_background, typedValue, true)
            decorationColorOnBackground = typedValue.data
        }

        /** @param showCount whether the notification count is drawn inside the bell icon. */
        fun bind(lifecycleOwner: LifecycleOwner, showCount: Boolean = true) {
            this.showCount = showCount
            lifecycleOwner.lifecycleScope.launch {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    NotificationRepository.notifications
                        .map { it.size }
                        .collectLatest { count ->
                            handleNotificationCount(count)
                        }
                }
            }
        }

        /**
         * Draws the count as a cut-out inside the bell body, in the middle of the icon with an optional
         * vertical offset. The text size is derived from the icon size in pixels.
         */
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            Log.v(TAG, "onDraw")

            val text = countText ?: return
            val iconSize = drawable?.intrinsicWidth?.takeIf { it > 0 }?.toFloat() ?: return

            countPaint.textSize = iconSize * COUNT_TEXT_SIZE_RATIO

            val centerX = width / 2f
            val baselineY = height / 2f + iconSize * COUNT_BASELINE_OFFSET_FACTOR
            canvas.drawText(text, centerX, baselineY, countPaint)
        }

        private fun handleNotificationCount(count: Int) {
            Log.d(TAG, "Notification count: $count")
            countText =
                if (showCount && count > 0) {
                    if (count < COUNT_OVERFLOW_THRESHOLD) count.toString() else COUNT_OVERFLOW_TEXT
                } else {
                    null
                }

            when {
                count >= NOTIFICATIONS_ALOT -> updateAlotIcon(count)
                count >= 1 -> setImageResource(R.drawable.notification_some_on_background)
                count == 0 -> setImageResource(R.drawable.notification_none_on_background)
                else -> setImageResource(R.drawable.error_on_background)
            }

            contentDescription =
                if (count > 0) {
                    resources.getQuantityString(R.plurals.notifications_accessibility_plural, count, count)
                } else {
                    context.getString(R.string.notifications_accessibility_none)
                }
        }

        private fun updateAlotIcon(count: Int) {
            val drawable = alotDrawable
            drawable?.setTint(
                ColorUtils.blendARGB(
                    decorationColorOnBackground,
                    ContextCompat.getColor(context, R.color.battery_low),
                    ((count - NOTIFICATIONS_ALOT) / 10.0f).coerceAtMost(1.0f)
                )
            )
            setImageDrawable(drawable)
        }

        companion object {
            private const val TAG = "NotificationsButton"
            private const val NOTIFICATIONS_ALOT = 5

            private const val COUNT_OVERFLOW_THRESHOLD = 10
            private const val COUNT_OVERFLOW_TEXT = "9+"

            /** Text size as a fraction of the icon size. */
            private const val COUNT_TEXT_SIZE_RATIO = 0.40f

            /** Distance of the text baseline below the view center, as a fraction of the icon size. */
            private const val COUNT_BASELINE_OFFSET_FACTOR = 0.14f
        }
    }
