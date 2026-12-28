// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.utils

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.util.TypedValue

import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.text.HtmlCompat

import app.baldphone.neo.R
import app.baldphone.neo.ui.dialogs.BaldSnackbar

private const val LARGE_SCREEN_MIN_WIDTH_DP = 600

/**
 * Copies a given text to the system clipboard.
 *
 * Displays a confirmation snackbar on Android 12 and older, as newer versions provide a system confirmation.
 *
 * @param label A user-visible label for the clip data.
 * @param text The actual text to be copied to the clipboard.
 */
fun Context.copyToClipboard(label: CharSequence, text: CharSequence) {
    getSystemService<ClipboardManager>()?.run {
        setPrimaryClip(ClipData.newPlainText(label, text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            BaldSnackbar.show(this@copyToClipboard, R.string.copied_to_clipboard, BaldSnackbar.TYPE_SUCCESS)
        }
    }
}

/**
 * Retrieves text from the system clipboard.
 *
 * @return The text content of the primary clip, or null if the clipboard is empty or does not
 * contain text.
 */
fun Context.getTextFromClipboard(): CharSequence? =
    getSystemService<ClipboardManager>()
        ?.takeIf {
            it.hasPrimaryClip() && it.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true
        }?.primaryClip
        ?.getItemAt(0)
        ?.text

// Resources, UI, permissions

/**
 * Returns a [CharSequence] formatted as HTML from a string resource.
 * Newlines in the resource are converted to `<br>` tags.
 */
fun Context.getHtmlString(
    @StringRes resId: Int,
    vararg formatArgs: Any?
): CharSequence {
    val rawString = getString(resId, *formatArgs)
    val htmlWithBreaks = rawString.replace("\n", "<br>")
    return HtmlCompat.fromHtml(htmlWithBreaks, HtmlCompat.FROM_HTML_MODE_LEGACY)
}

/**
 * Converts a value in density-independent pixels (dp) to pixels (px).
 */
fun Context.dpToPx(dp: Int): Int =
    (resources.displayMetrics.density * dp).toInt()

/** Resolves a color theme attribute to a color int. */
@ColorInt
fun Context.resolveThemeColor(
    @AttrRes attrRes: Int
): Int {
    val typedValue = TypedValue()
    theme.resolveAttribute(attrRes, typedValue, true)
    return typedValue.data
}

// Permissions, states

/**
 * Returns true if this context has been granted the given [permission].
 */
fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Returns `false` when the device uses a fixed volume policy OR [AudioManager] is unavailable.
 * Per the [AudioManager.setRingerMode] docs, that method has no effect on such devices,
 * so ringer-mode UI would do nothing there.
 *
 * Fixed volume it's expected to be extremely rare on phones, but keep this check - removing it
 * would show a Sound icon that cannot work.
 */
fun Context.hasAdjustableVolume(): Boolean = getSystemService<AudioManager>()?.isVolumeFixed == false

/**
 * Returns `false` when the system ignores [android.app.Activity.setRequestedOrientation] for this app.
 * When the app run on Android 16+ cannot lock orientation on large screens.
 */
fun Context.isOrientationLockSupported(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA ||
        resources.configuration.smallestScreenWidthDp < LARGE_SCREEN_MIN_WIDTH_DP
