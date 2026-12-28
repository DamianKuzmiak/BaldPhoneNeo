// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.dialogs

import android.content.Context
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat

import java.lang.ref.WeakReference

import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.snackbar.Snackbar

import app.baldphone.neo.R
import app.baldphone.neo.core.logging.AppLogger
import app.baldphone.neo.utils.findActivity
import app.baldphone.neo.utils.resolveThemeColor

object BaldSnackbar {
    enum class Type { ERROR, WARNING, INFO, SUCCESS }

    private const val TAG = "BaldNotice"

    @JvmField
    val TYPE_ERROR = Type.ERROR
    val TYPE_WARNING = Type.WARNING

    @JvmField
    val TYPE_INFO = Type.INFO
    val TYPE_SUCCESS = Type.SUCCESS

    const val LENGTH_LONG = Snackbar.LENGTH_LONG
    const val LENGTH_SHORT = Snackbar.LENGTH_SHORT

    private var snackbarRef: WeakReference<Snackbar>? = null

    /**
     * Shows a bald-snackbar on an Activity context (resolved from [context]), optionally with an action button.
     * If no usable Activity is available, falls back to a Toast.
     */
    @JvmOverloads
    @Suppress("LongParameterList")
    fun show(
        context: Context,
        message: CharSequence,
        type: Type = Type.INFO,
        duration: Int = LENGTH_SHORT,
        actionText: CharSequence? = null,
        onAction: (() -> Unit)? = null
    ) {
        val rootView = findRootView(context)
        if (rootView != null) {
            showSnackbar(rootView, message, type, duration, actionText, onAction)
        } else {
            fallback(context, message, duration)
        }
    }

    /**
     * Same as the primary entry point, with the message taken from a string resource and no action.
     */
    fun show(
        context: Context,
        @StringRes resId: Int,
        type: Type = Type.INFO,
        duration: Int = LENGTH_SHORT
    ) {
        show(context, context.getText(resId), type, duration)
    }

    // --- Private ---

    @Suppress("LongParameterList")
    private fun showSnackbar(
        view: View,
        message: CharSequence,
        type: Type,
        duration: Int,
        actionText: CharSequence?,
        onAction: (() -> Unit)?
    ) {
        val showLogic = {
            snackbarRef?.get()?.dismiss()

            val snackbar = Snackbar.make(view, message, duration)
            val sView = snackbar.view

            // Exclude from AssistTouch - see `app.baldphone.neo.core.assisttouch.ViewExtensions.kt`
            sView.tag = "exclude_assist_touch"

            setupView(sView, type)

            val textColor = sView.context.resolveThemeColor(R.attr.bald_text_on_background)

            setupText(sView, type, textColor)

            if (actionText != null && onAction != null) {
                setupAction(snackbar, sView, actionText, onAction, textColor)
            }

            snackbar.show()
            snackbarRef = WeakReference(snackbar)
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            showLogic()
        } else {
            view.post(showLogic)
        }
    }

    private fun setupView(sView: View, type: Type) {
        val context = sView.context

        ViewCompat.setBackgroundTintList(
            sView,
            ContextCompat.getColorStateList(context, backgroundColorRes(type))
        )

        val radius = context.resources.getDimension(R.dimen.snackbar_corner_radius)
        (sView.background as? MaterialShapeDrawable)?.apply {
            shapeAppearanceModel = shapeAppearanceModel.toBuilder().setAllCorners(CornerFamily.ROUNDED, radius).build()
        }

        (sView.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            val margin = context.resources.getDimensionPixelSize(R.dimen.snackbar_margin)
            it.setMargins(margin, margin, margin, margin)
            sView.layoutParams = it
        }
    }

    private fun setupText(sView: View, type: Type, textColor: Int) {
        sView.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)?.apply {
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.snackbar_text_size))
            maxLines = 3
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            gravity = Gravity.CENTER_HORIZONTAL

            ContextCompat.getDrawable(context, iconRes(type))?.let { icon ->
                icon.setTint(textColor)
                val size = context.resources.getDimensionPixelSize(R.dimen.snackbar_icon_size)
                icon.setBounds(0, 0, size, size)
                setCompoundDrawables(icon, null, null, null)
                compoundDrawablePadding = context.resources.getDimensionPixelSize(R.dimen.snackbar_icon_padding)
            }
        }
    }

    private fun setupAction(
        snackbar: Snackbar,
        sView: View,
        actionText: CharSequence,
        onAction: () -> Unit,
        textColor: Int
    ) {
        snackbar.setAction(actionText) { onAction() }
        sView.findViewById<TextView>(com.google.android.material.R.id.snackbar_action)?.apply {
            // Always place the action below the message.
            (parent as? LinearLayout)?.orientation = LinearLayout.VERTICAL
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.snackbar_text_size))
            (layoutParams as? ViewGroup.MarginLayoutParams)?.let {
                val margin = context.resources.getDimensionPixelSize(R.dimen.snackbar_margin)
                it.topMargin = margin
                it.bottomMargin = margin
                it.marginEnd = margin
                layoutParams = it
            }
        }
    }

    private fun findRootView(context: Context): View? {
        val activity = context.findActivity()
        return when {
            activity == null -> {
                AppLogger.e(TAG) { "Could not resolve Activity from context" }
                null
            }

            activity.isFinishing || activity.isDestroyed -> {
                AppLogger.w(TAG) { "Activity is finishing or destroyed" }
                null
            }

            else -> {
                val rootView = activity.findViewById<View>(android.R.id.content)
                if (rootView == null) {
                    AppLogger.e(TAG) { "android.R.id.content root view not found" }
                }
                rootView
            }
        }
    }

    private fun fallback(context: Context, message: CharSequence, duration: Int) {
        Log.w(TAG, "Snackbar fallback to a Toast: $message")
        val toastDuration = if (duration == LENGTH_LONG) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        Toast.makeText(context.applicationContext, message, toastDuration).show()
    }

    @ColorRes
    private fun backgroundColorRes(type: Type) =
        when (type) {
            Type.ERROR -> R.color.toast_error
            Type.WARNING -> R.color.toast_warning
            Type.INFO -> R.color.toast_info
            Type.SUCCESS -> R.color.toast_success
        }

    @DrawableRes
    private fun iconRes(type: Type) =
        when (type) {
            Type.ERROR -> R.drawable.error_on_background
            Type.WARNING -> R.drawable.ic_warning
            Type.INFO -> R.drawable.ic_info
            Type.SUCCESS -> R.drawable.check_on_button
        }
}
