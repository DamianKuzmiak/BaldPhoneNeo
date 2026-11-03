// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.core.assisttouch

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Toast

import androidx.recyclerview.widget.RecyclerView

import app.baldphone.neo.R
import app.baldphone.neo.data.AccessibilityLevel
import app.baldphone.neo.data.Prefs

/** Tag key for storing [AssistTouchDelegate] reference in View. */
private val ASSIST_TOUCH_DELEGATE_TAG_KEY = "assist_touch_delegate_tag".hashCode()

/** Approximate duration of a [Toast.LENGTH_SHORT] toast. */
private const val HINT_MIN_INTERVAL_MS = 2000L

private var lastHintShownAt = 0L

/**
 * Helper to retrieve the AssistTouchDelegate from any View.
 */
val View.assistTouchDelegate: AssistTouchDelegate?
    get() = getTag(ASSIST_TOUCH_DELEGATE_TAG_KEY) as? AssistTouchDelegate

/**
 * Attach AssistTouch gesture helper to any View.
 * The delegate automatically cleans up when the view is detached (via [AssistTouchDelegate.cleanup]).
 *
 * @return AssistTouchDelegate for advanced control if needed
 */
fun View.enableAssistTouch(): AssistTouchDelegate {
    val existing = assistTouchDelegate
    if (existing != null) {
//        existing.isActive = Prefs.accessibilityLevel != AccessibilityLevel.BASIC
//        existing.minTapMs = Prefs.shortPressTimeoutMs.toLong()
//        existing.longPressMs = Prefs.longPressTimeoutMs.toLong()
        Log.v("AssistTouch", "Returning existing delegate - view already has one: $this")
        return existing
    }

    isClickable = true

    // TODO: Long press duration to be respect system setting (ViewConfiguration.getLongPressTimeout()).
    //  Users can customize this in Settings -> Accessibility -> Touch & hold delay.

    val delegate =
        AssistTouchDelegate(
            view = this,
            isActive = Prefs.accessibilityLevel != AccessibilityLevel.BASIC,
            minTapMs = Prefs.shortPressTimeoutMs.toLong(),
            longPressMs = Prefs.longPressTimeoutMs.toLong(),
            onTapTooFast = { view ->
                if (Prefs.showPressLongerHint) {
                    showPressLongerHint(view.context)
                }
            }
        )

    setTag(ASSIST_TOUCH_DELEGATE_TAG_KEY, delegate)
    setOnTouchListener(delegate)

    return delegate
}

/**
 * Detach the AssistTouch gesture listener. View will revert to standard Android touch behavior.
 */
fun View.disableAssistTouch() {
    val delegate = getTag(ASSIST_TOUCH_DELEGATE_TAG_KEY) as? AssistTouchDelegate
    delegate?.detach()
    setTag(ASSIST_TOUCH_DELEGATE_TAG_KEY, null)
}

/**
 * Recursively traverses the view hierarchy and enables AssistTouch on all clickable and focusable views.
 */
fun View.enableAssistTouchHierarchy() {
    // Function is disabled by user
    if (Prefs.accessibilityLevel == AccessibilityLevel.BASIC) {
        return
    }

    // Skip the whole subtree when this view is excluded.
    if (this.shouldExclude()) {
        Log.d("AssistTouch", "View is excluded, skipping: $this")
        return
    }

    if (this is ViewGroup) {
        for (i in 0 until childCount) {
            getChildAt(i).enableAssistTouchHierarchy()
        }
    }

    if (this.isClickable) {
        if (this.assistTouchDelegate == null) {
            this.enableAssistTouch()
        } else {
            Log.v("AssistTouch", "View is already enabled: $this")
        }
    }
}

/*
 * Shows the "press longer" hint toast, skipping it if a previous hint is likely still visible.
 * Deliberately keep no reference to the [Toast] or its [View]
 */
private fun showPressLongerHint(context: Context) {
    val now = SystemClock.uptimeMillis()
    if (now - lastHintShownAt < HINT_MIN_INTERVAL_MS) {
        return
    }
    lastHintShownAt = now

    Toast.makeText(context.applicationContext, R.string.press_longer, Toast.LENGTH_SHORT).show()
}

// Some views should not use AssistTouch, e.g. RecyclerView container.
private fun View.shouldExclude(): Boolean =
    this.tag == "exclude_assist_touch" ||
        this is EditText ||
        this is SeekBar ||
        this is RecyclerView
