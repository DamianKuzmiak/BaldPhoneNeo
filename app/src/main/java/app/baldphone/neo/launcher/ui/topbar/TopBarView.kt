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
        /** Defines which items are hidden by user preferences. */
        data class HiddenItems(
            val battery: Boolean = false,
            val flashlight: Boolean = false,
            val sound: Boolean = false,
            val notifications: Boolean = false
        )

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
            hiddenItems: HiddenItems = HiddenItems(),
            actions: Actions
        ) {
            if (isBound) {
                Log.w(TAG, "bind() called more than once - ignoring")
                return
            }
            isBound = true

            val showBattery = !hiddenItems.battery
            battery.isVisible = showBattery
            if (showBattery) {
                battery.observeBatteryState(lifecycleOwner)
                battery.setOnClickListener { actions.onBatteryClick(battery.detailedContentDescription) }
                actions.onBatteryLongClick?.let { onLongClick ->
                    battery.setOnLongClickListener {
                        onLongClick()
                        true
                    }
                }
            }

            val showFlashlight = !hiddenItems.flashlight && flashlight.isSupported()
            flashlight.isVisible = showFlashlight
            if (showFlashlight) {
                flashlight.bind(lifecycleOwner, actions::requestCameraPermission)
            }

            val showSound = !hiddenItems.sound && sound.isSupported()
            sound.isVisible = showSound
            if (showSound) {
                sound.bind(lifecycleOwner)
            }

            val showNotifications = !hiddenItems.notifications
            notifications.isVisible = showNotifications
            if (showNotifications) {
                notifications.bind(lifecycleOwner)
                notifications.setOnClickListener { actions.onNotificationsClick() }
            }
        }

        private companion object {
            const val TAG = "TopBarView"
        }
    }
