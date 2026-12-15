// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.dialogs

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.view.LayoutInflater

import androidx.annotation.VisibleForTesting
import androidx.appcompat.content.res.AppCompatResources

import app.baldphone.neo.R
import app.baldphone.neo.databinding.DialogPinRecoveryBinding

/**
 * Shows a QR code with instructions for a carer who can open Settings without the PIN.
 * It only displays information and does not unlock anything.
 */
object PinRecoveryDialog {
    /**
     * Number of QR modules in `drawable-nodpi/pin_recovery_qr.png`, including quiet zones.
     * 328 px / 41 = 8px per module, try to keep it a whole number.
     */
    private const val QR_MODULES = 41

    private const val MAX_SCREEN_RATIO = 0.7f

    fun show(context: Context): BaldDialog {
        val binding = DialogPinRecoveryBinding.inflate(LayoutInflater.from(context))

        val qrDrawable =
            requireNotNull(
                AppCompatResources.getDrawable(context, R.drawable.pin_recovery_qr) as? BitmapDrawable
            ) { "must be a bitmap drawable" }

        // Keeps the image sharp.
        qrDrawable.isFilterBitmap = false

        val metrics = context.resources.displayMetrics
        val sidePx = minOf(metrics.widthPixels, metrics.heightPixels)
        val sizePx = qrSizePx(sidePx, QR_MODULES)

        binding.ivQr.setImageDrawable(qrDrawable)
        binding.ivQr.layoutParams =
            binding.ivQr.layoutParams.apply {
                width = sizePx
                height = sizePx
            }

        return context
            .baldDialog {
                setTitle(R.string.dialog_pin_recovery_title)
                setCustomView(binding.root)
                setPositiveButton(R.string.action_close)
            }.show()
    }

    /**
     * Largest side length in px that is a whole multiple of [modules]
     * and fits in [MAX_SCREEN_RATIO] of [shorterSidePx].
     */
    @VisibleForTesting
    internal fun qrSizePx(shorterSidePx: Int, modules: Int): Int {
        val maxSizePx = (shorterSidePx * MAX_SCREEN_RATIO).toInt()
        val moduleSizePx = maxOf(1, maxSizePx / modules)
        return moduleSizePx * modules
    }
}
