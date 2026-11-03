// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.utils

import android.content.Context
import android.content.Intent
import android.util.Log

import app.baldphone.neo.R
import app.baldphone.neo.ui.dialogs.BaldSnackbar

/*
 * Nov 2026: The nice floating overlay triggered by the public API no longer accessible.
 *
 * Google corp has completely deprecated and blocked programmatic invocation of the overlay from
 * third-party apps, leaving launching the Assistant app itself as the only viable mechanism.
*/

private const val TAG = "LaunchAssistant"

private const val GEMINI_PACKAGE = "com.google.android.apps.bard"
private const val GOOGLE_PACKAGE = "com.google.android.googlequicksearchbox"

/**
 * Launches the device voice assistant with the preference order:.
 *
 *  1. Gemini standalone app, if installed.
 *  2. [Intent.ACTION_ASSIST] / [Intent.ACTION_VOICE_COMMAND] intents.
 *  3. The Google app as a last resort.
 */
fun Context.launchAssistant() {
    if (tryLaunchAssistantApp(GEMINI_PACKAGE)) {
        return
    }

    val candidates =
        listOfNotNull(
            Intent(Intent.ACTION_ASSIST).setPackage(GOOGLE_PACKAGE),
            Intent(Intent.ACTION_VOICE_COMMAND).setPackage(GOOGLE_PACKAGE),
            Intent(Intent.ACTION_ASSIST),
            Intent(Intent.ACTION_VOICE_COMMAND),
            packageManager.getLaunchIntentForPackage(GOOGLE_PACKAGE)
        )

    val targetIntent =
        candidates.firstOrNull { intent ->
            val resolved = intent.resolveActivity(packageManager)
            if (resolved != null) {
                intent.component = resolved
                true
            } else {
                false
            }
        }

    if (targetIntent != null) {
        Log.d(TAG, "Launching assistant intent: $targetIntent")
        startActivitySafe(intent = targetIntent, flags = Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
        Log.w(TAG, "No assistant handler found")
        BaldSnackbar.show(
            this,
            R.string.your_phone_doesnt_have_assistant_installed,
            BaldSnackbar.TYPE_ERROR
        )
    }
}

private fun Context.tryLaunchAssistantApp(packageName: String): Boolean =
    packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
        Log.d(TAG, "Launching assistant app: $packageName")
        startActivityWithNewTask(intent)
        true
    } ?: false
