// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui.topbar

import android.content.Context
import android.util.AttributeSet
import android.util.Log

import androidx.appcompat.widget.AppCompatImageButton
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import app.baldphone.neo.R
import app.baldphone.neo.flashlight.FlashLightController
import app.baldphone.neo.flashlight.FlashlightState
import app.baldphone.neo.ui.dialogs.BaldSnackbar

class FlashlightButton
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = android.R.attr.imageButtonStyle
    ) : AppCompatImageButton(context, attrs, defStyleAttr) {
        /** Whether this device has a flashlight. */
        fun isSupported(): Boolean = FlashLightController.isFlashHardwarePresent(context)

        fun bind(
            lifecycleOwner: LifecycleOwner,
            requestPermission: (onGranted: () -> Unit) -> Unit
        ) {
            val flashlight = FlashLightController.getInstance(context)
            if (flashlight == null) {
                Log.w("FlashlightButton", "Flashlight instance is null")
                return
            }

            contentDescription = context.getString(R.string.flashlight_off)
            setOnClickListener {
                requestPermission { flashlight.toggle() }
            }

            lifecycleOwner.lifecycleScope.launch {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    launch {
                        flashlight.state.collectLatest { event ->
                            val on =
                                when (event) {
                                    is FlashlightState.OnOff -> event.isOn

                                    FlashlightState.Unavailable -> false

                                    // Errors are delivered via flashlight.errors
                                    else -> return@collectLatest
                                }
                            setImageResource(
                                if (on) {
                                    R.drawable.flashlight_on_background
                                } else {
                                    R.drawable.flashlight_off_on_background
                                }
                            )
                            contentDescription =
                                context.getString(
                                    if (on) R.string.flashlight_on else R.string.flashlight_off
                                )
                        }
                    }
                    launch {
                        flashlight.errors.collect { event ->
                            val errorMsg = event.detail ?: "Flashlight not available"
                            BaldSnackbar.show(context, errorMsg, BaldSnackbar.TYPE_ERROR)
                        }
                    }
                }
            }
        }
    }
