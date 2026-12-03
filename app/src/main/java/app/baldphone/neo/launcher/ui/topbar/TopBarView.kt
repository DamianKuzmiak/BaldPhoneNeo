// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.topbar

import android.content.Context
import android.util.AttributeSet
import android.util.Log

import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner

import app.baldphone.neo.R
import app.baldphone.neo.launcher.data.TopBarItem

/**
 * Home screen top bar. Owns the battery, flashlight, sound and notifications icons.
 */
class TopBarView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
    ) : ConstraintLayout(context, attrs, defStyleAttr) {
        interface Actions {
            /** Runs [onGranted] once the camera permission is available. */
            fun requestCameraPermission(onGranted: () -> Unit)

            /** Called with the detailed battery description. */
            fun onBatteryClick(detailedDescription: String)

            /** Optional long click on the battery icon. When `null`, the icon is not long-clickable. */
            val onBatteryLongClick: (() -> Unit)?
                get() = null

            fun onNotificationsClick()
        }

        // The icons do not cancel their collectors, so a second bind() would duplicate them.
        private var isBound = false

        private val battery by lazy(LazyThreadSafetyMode.NONE) {
            findViewById<BatteryIconView>(R.id.battery)
        }
        private val flashlight by lazy(LazyThreadSafetyMode.NONE) {
            findViewById<FlashlightButton>(R.id.flash)
        }
        private val sound by lazy(LazyThreadSafetyMode.NONE) {
            findViewById<SoundButton>(R.id.sound)
        }
        private val notifications by lazy(LazyThreadSafetyMode.NONE) {
            findViewById<NotificationsButton>(R.id.notifications)
        }

        fun bind(
            lifecycleOwner: LifecycleOwner,
            hiddenItems: Set<TopBarItem> = emptySet(),
            actions: Actions
        ) {
            if (isBound) {
                Log.w(TAG, "bind() called more than once - ignoring")
                return
            }
            isBound = true

            // Battery and notifications are always shown.

            battery.observeBatteryState(lifecycleOwner)
            battery.setOnClickListener { actions.onBatteryClick(battery.detailedContentDescription) }
            actions.onBatteryLongClick?.let { onLongClick ->
                battery.setOnLongClickListener {
                    onLongClick()
                    true
                }
            }

            val showFlashlight = TopBarItem.FLASHLIGHT !in hiddenItems && flashlight.isSupported()
            flashlight.isVisible = showFlashlight
            if (showFlashlight) {
                flashlight.bind(lifecycleOwner, actions::requestCameraPermission)
            }

            val showSound = TopBarItem.SOUND !in hiddenItems && sound.isSupported()
            sound.isVisible = showSound
            if (showSound) {
                sound.bind(lifecycleOwner)
            }

            notifications.bind(lifecycleOwner)
            notifications.setOnClickListener { actions.onNotificationsClick() }
        }

        private companion object {
            const val TAG = "TopBarView"
        }
    }
