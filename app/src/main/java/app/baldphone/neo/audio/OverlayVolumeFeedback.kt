// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.audio

import android.app.Activity
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
import android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

import androidx.annotation.DrawableRes
import androidx.annotation.UiThread

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ViewVolumeFeedbackBinding

/**
 * Displays an on-screen volume level overlay window attached to an [Activity].
 *
 * It's a progress bar and icon representing the current volume stream and level.
 * Automatically dismisses after [DISPLAY_DURATION_MS] of inactivity.
 */
class OverlayVolumeFeedback(
    private val activity: Activity,
    private val onClick: () -> Unit = { activity.showSystemVolumePanel() }
) {
    private val windowManager = activity.windowManager
    private val handler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { dismiss() }

    private var currentBinding: ViewVolumeFeedbackBinding? = null

    @UiThread
    fun show(change: VolumeChangeInfo) {
        val binding = currentBinding ?: addView() ?: return
        with(binding) {
            volumeIcon.setImageResource(iconFor(change.streamType))
            volumeText.text = change.value.toString()
            volumeBar.apply {
                max = change.maxValue
                progress = change.value
            }
        }

        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, DISPLAY_DURATION_MS)
    }

    @UiThread
    fun dismiss() {
        handler.removeCallbacks(hideRunnable)
        val binding = currentBinding ?: return
        currentBinding = null
        try {
            windowManager.removeViewImmediate(binding.root)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Feedback window was already removed", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Failed to remove feedback window due to illegal state", e)
        }
    }

    private fun addView(): ViewVolumeFeedbackBinding? {
        val token = activityWindowToken() ?: return null
        val binding = ViewVolumeFeedbackBinding.inflate(activity.layoutInflater)
        val metrics = activity.resources.displayMetrics
        binding.root.setOnClickListener {
            dismiss()
            onClick()
        }

        return try {
            windowManager.addView(binding.root, createLayoutParams(token, metrics))
            currentBinding = binding
            binding
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "Cannot show volume feedback", e)
            null
        }
    }

    private fun activityWindowToken(): IBinder? {
        if (activity.isFinishing || activity.isDestroyed) {
            return null
        }
        val decorView = activity.window.decorView
        return if (decorView.isAttachedToWindow) decorView.windowToken else null
    }

    private fun createLayoutParams(token: IBinder, metrics: DisplayMetrics): LayoutParams {
        val screenWidth =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                windowManager.currentWindowMetrics.bounds.width()
            } else {
                metrics.widthPixels
            }
        return LayoutParams(
            (screenWidth * WINDOW_WIDTH_RATIO).toInt(),
            LayoutParams.WRAP_CONTENT,
            LayoutParams.TYPE_APPLICATION_PANEL,
            FLAG_NOT_FOCUSABLE or FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).also {
            it.token = token
            it.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            it.y = (BOTTOM_MARGIN_DP * metrics.density).toInt()
        }
    }

    @DrawableRes
    private fun iconFor(streamType: Int): Int =
        when (streamType) {
            AudioManager.STREAM_MUSIC -> R.drawable.ic_music_note
            AudioManager.STREAM_VOICE_CALL -> R.drawable.ic_call
            AudioManager.STREAM_RING -> R.drawable.ic_ring_volume
            else -> R.drawable.ic_volume_up
        }

    private companion object {
        const val TAG = "OverlayVolumeFeedback"
        const val DISPLAY_DURATION_MS = 1500L
        const val BOTTOM_MARGIN_DP = 96
        const val WINDOW_WIDTH_RATIO = 0.70
    }
}
