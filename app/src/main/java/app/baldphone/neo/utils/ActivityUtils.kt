// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.LifecycleOwner

/** Returns the [Activity] associated with this context, or `null`. */
fun Context.findActivity(): Activity? = findOwner()

/** Returns the [FragmentActivity] associated with this context, or `null`. */
fun Context.findFragmentActivity(): FragmentActivity? = findOwner()

/** Returns the [LifecycleOwner] associated with this context, or `null`. */
fun Context.findLifecycleOwner(): LifecycleOwner? = findOwner()

private inline fun <reified T> Context.findOwner(): T? {
    var current = this
    while (current is ContextWrapper) {
        if (current is T) return current
        current = current.baseContext
    }
    return null
}
