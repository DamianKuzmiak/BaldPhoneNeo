// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.features.touchguard

import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.core.content.ContextCompat

import app.baldphone.neo.R

/**
 * Manages the full-screen accidental-touch blocking overlay within the current activity.
 * The overlay's root view is `android:clickable`, so it consumes all touch events and the UI
 * underneath stays unreachable while it is showing.
 */
internal class TouchOverlayController(private val appContext: Context, private val onDismissed: () -> Unit) {
    private var overlayView: View? = null

    var isShowing: Boolean = false
        private set

    /** [BroadcastReceiver] that dismisses the overlay when the screen turns off. */
    private val screenOffReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SCREEN_OFF) {
                    hide()
                }
            }
        }

    /** Creates a full-screen overlay [View] and shows it inside the activity's DecorView. */
    fun show(activity: Activity) {
        if (isShowing) return
        if (activity.isFinishing || activity.isDestroyed) return

        // The inflated root is android:clickable, so it consumes every touch on its own and keeps
        // the UI underneath unreachable – no OnTouchListener needed.
        @SuppressLint("InflateParams")
        val overlay = LayoutInflater.from(activity).inflate(R.layout.overlay_pocket_mode_guard, null)

        showInDecorView(activity, overlay)

        if (isShowing) {
            // Register screen-off receiver as a fallback dismissal mechanism.
            ContextCompat.registerReceiver(
                appContext,
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            Log.d(TAG, "Overlay shown")
        }
    }

    /**
     * Removes the overlay from the view hierarchy and cleans up state.
     */
    fun hide() {
        if (!isShowing) return

        overlayView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        overlayView = null
        isShowing = false

        try {
            appContext.unregisterReceiver(screenOffReceiver)
        } catch (_: IllegalArgumentException) {
            // Was already unregistered
        }

        Log.d(TAG, "Overlay removed")
        onDismissed()
    }

    private fun showInDecorView(activity: Activity, overlay: View) {
        val decorView = activity.window.decorView as? ViewGroup ?: return
        decorView.addView(
            overlay,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        overlayView = overlay
        isShowing = true
    }

    companion object {
        private const val TAG = "TouchOverlayController"
    }
}
