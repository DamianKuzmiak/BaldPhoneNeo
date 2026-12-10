// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.utils

import android.content.Context
import android.content.Intent

import androidx.core.net.toUri

/** Opens the store page of [packageName] in any app store, falling back to the Play Store in a browser. */
fun Context.openAppStore(packageName: String) {
    val storeIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    if (storeIntent.canResolve(this)) {
        startActivityWithNewTask(storeIntent)
        return
    }

    val webIntent = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageName".toUri())
    startActivityWithNewTask(webIntent)
}
