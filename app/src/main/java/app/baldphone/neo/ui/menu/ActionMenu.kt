// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.menu

import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.PopupWindow

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

import app.baldphone.neo.R
import app.baldphone.neo.databinding.ItemActionMenuBinding
import app.baldphone.neo.databinding.ItemActionMenuDividerBinding
import app.baldphone.neo.databinding.ViewActionMenuBinding
import app.baldphone.neo.databinding.ViewDividerBinding
import app.baldphone.neo.extensions.setCheckedState
import app.baldphone.neo.extensions.setClickableAccessibilityRole
import app.baldphone.neo.utils.dpToPx
import app.baldphone.neo.utils.findLifecycleOwner

private const val AUTO_DISMISS_DELAY_MILLIS = 30_000L

/**
 * A custom popup window used to display a list of menu actions: options, toggles, and separators.
 */
class ActionMenu(
    context: Context,
    actionMenuItems: List<ActionMenuItem>,
    showCancel: Boolean = true,
    private val onDismissListener: (() -> Unit)? = null
) : DefaultLifecycleObserver {
    private val binding = ViewActionMenuBinding.inflate(LayoutInflater.from(context))
    private val lifecycleOwner = context.findLifecycleOwner()

    private val autoDismissHandler = Handler(Looper.getMainLooper())
    private val autoDismissRunnable = Runnable { dismiss() }

    private val cancelItem =
        ActionMenuItem.Option(
            icon = MenuIcon.Resource(R.drawable.ic_close),
            label = MenuLabel.Resource(R.string.action_close)
        )

    private val items =
        if (showCancel) {
            actionMenuItems + ActionMenuItem.Separator + cancelItem
        } else {
            actionMenuItems
        }

    private val popupWindow =
        PopupWindow(
            binding.root,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            isOutsideTouchable = true
            setOnDismissListener {
                autoDismissHandler.removeCallbacks(autoDismissRunnable)
                cleanup()
                onDismissListener?.invoke()
            }
        }

    init {
        populateMenu(context)
        lifecycleOwner?.lifecycle?.addObserver(this)
    }

    private fun populateMenu(context: Context) {
        val inflater = LayoutInflater.from(context)

        items.forEachIndexed { index, item ->
            if (index > 0) {
                if (item !is ActionMenuItem.Separator && items[index - 1] !is ActionMenuItem.Separator) {
                    ViewDividerBinding.inflate(inflater, binding.container, true)
                }
            }

            if (item is ActionMenuItem.Separator) {
                ItemActionMenuDividerBinding.inflate(inflater, binding.container, true)
            } else {
                val itemBinding = ItemActionMenuBinding.inflate(inflater, binding.container, true)
                bindItemView(itemBinding, item)
            }
        }
    }

    private fun bindItemView(itemBinding: ItemActionMenuBinding, item: ActionMenuItem) {
        val root = itemBinding.root

        root.isEnabled = item.enabled
        root.alpha = if (item.enabled) 1.0f else 0.5f

        val tint = item.iconTint
        if (tint != null) {
            itemBinding.icon.setColorFilter(tint)
        } else {
            itemBinding.icon.clearColorFilter()
        }

        when (item) {
            is ActionMenuItem.Option -> {
                when (val icon = item.icon) {
                    is MenuIcon.Drawable -> {
                        itemBinding.icon.setImageDrawable(icon.drawable)
                    }

                    is MenuIcon.Resource -> {
                        if (icon.resId != 0) {
                            itemBinding.icon.setImageResource(icon.resId)
                        } else {
                            itemBinding.icon.setImageDrawable(null)
                        }
                    }
                }
                when (val label = item.label) {
                    is MenuLabel.Resource -> itemBinding.label.setText(label.resId)
                    is MenuLabel.Text -> itemBinding.label.text = label.text
                }
                itemBinding.switchWidget.isVisible = false
                root.setClickableAccessibilityRole()
            }

            is ActionMenuItem.Toggle -> {
                itemBinding.icon.setImageResource(item.iconRes)
                itemBinding.label.setText(item.labelRes)
                itemBinding.switchWidget.isVisible = true
                itemBinding.switchWidget.isChecked = item.checked

                ViewCompat.setAccessibilityDelegate(
                    root,
                    object : AccessibilityDelegateCompat() {
                        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                            super.onInitializeAccessibilityNodeInfo(host, info)
                            info.className = "android.widget.Switch"
                            info.isCheckable = true
                            info.setCheckedState(item.checked)
                        }
                    }
                )
            }

            else -> {}
        }

        root.setOnClickListener {
            if (item.enabled) {
                if (item is ActionMenuItem.Toggle) {
                    item.toggleState()
                    itemBinding.switchWidget.isChecked = item.checked
                    root.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED)
                }
                onMenuItemClicked(item)
            }
        }
    }

    /** Displays the action menu popup anchored to the specified view. */
    fun show(anchor: View) {
        if (!anchor.isAttachedToWindow) return

        val rootBounds = Rect()
        anchor.rootView.getWindowVisibleDisplayFrame(rootBounds)

        val marginPx = anchor.context.dpToPx(8)
        val maxWidth = (rootBounds.width() - (marginPx * 2)).coerceAtLeast(0)
        val minWidth = minOf(binding.root.minimumWidth, maxWidth)

        // Measure once to get the "natural" width and height
        binding.root.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )

        popupWindow.apply {
            width = binding.root.measuredWidth.coerceIn(minWidth, maxWidth)
            height = binding.root.measuredHeight
            showAsDropDown(anchor, 0, 0)
        }

        val container = popupWindow.contentView.rootView
        val layoutParams = container.layoutParams as? WindowManager.LayoutParams
        if (layoutParams != null) {
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
            layoutParams.dimAmount = 0.4f
            val windowManager = anchor.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager.updateViewLayout(container, layoutParams)
        }

        scheduleAutoDismiss()
    }

    private fun scheduleAutoDismiss() {
        autoDismissHandler.removeCallbacks(autoDismissRunnable)
        autoDismissHandler.postDelayed(autoDismissRunnable, AUTO_DISMISS_DELAY_MILLIS)
    }

    /** Dismisses the popup window if it is currently showing. */
    fun dismiss() {
        if (popupWindow.isShowing) {
            popupWindow.dismiss()
        }
    }

    private fun cleanup() {
        lifecycleOwner?.lifecycle?.removeObserver(this)
    }

    private fun onMenuItemClicked(item: ActionMenuItem) {
        when {
            item === cancelItem -> {
                dismiss()
            }

            item is ActionMenuItem.Option -> {
                item.onClick?.invoke()
                if (item.dismissOnClick) {
                    dismiss()
                } else {
                    scheduleAutoDismiss() // same as for toggles
                }
            }

            item is ActionMenuItem.Toggle -> {
                item.onToggle?.invoke(item.checked)
                // Toggles usually do not dismiss the menu; the user is still interacting, so restart the countdown.
                scheduleAutoDismiss()
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        dismiss()
    }
}

/** DSL Builder for creating action menus. */
@Suppress("LongParameterList")
class ActionMenuBuilder {
    private val items = mutableListOf<ActionMenuItem>()
    var showCancel: Boolean = true
    var onDismiss: (() -> Unit)? = null

    /** Adds an option using a string resource ([labelRes]). */
    fun option(
        @StringRes labelRes: Int,
        @DrawableRes iconRes: Int = 0,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        dismissOnClick: Boolean = true,
        onClick: () -> Unit
    ) = addOption(MenuLabel.Resource(labelRes), MenuIcon.Resource(iconRes), iconTint, enabled, dismissOnClick, onClick)

    /** Adds an option using a text [label]. */
    fun option(
        label: CharSequence,
        @DrawableRes iconRes: Int = 0,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        dismissOnClick: Boolean = true,
        onClick: () -> Unit
    ) = addOption(MenuLabel.Text(label), MenuIcon.Resource(iconRes), iconTint, enabled, dismissOnClick, onClick)

    /** Adds an option using a [Drawable] icon and a string resource ([labelRes]). */
    fun option(
        @StringRes labelRes: Int,
        icon: Drawable,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        dismissOnClick: Boolean = true,
        onClick: () -> Unit
    ) = addOption(MenuLabel.Resource(labelRes), MenuIcon.Drawable(icon), iconTint, enabled, dismissOnClick, onClick)

    /** Adds an option using a [Drawable] icon and a text [label]. */
    fun option(
        label: CharSequence,
        icon: Drawable,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        dismissOnClick: Boolean = true,
        onClick: () -> Unit
    ) = addOption(MenuLabel.Text(label), MenuIcon.Drawable(icon), iconTint, enabled, dismissOnClick, onClick)

    /** Adds a toggle item. */
    fun toggle(
        @StringRes labelRes: Int,
        @DrawableRes iconRes: Int,
        checked: Boolean,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        onToggle: (Boolean) -> Unit
    ) {
        items.add(ActionMenuItem.Toggle(labelRes, iconRes, checked, iconTint, enabled, onToggle))
    }

    /** Adds a visual separator. */
    fun separator() {
        items.add(ActionMenuItem.Separator)
    }

    /** Builds and returns an [ActionMenu] instance. */
    fun build(context: Context): ActionMenu = ActionMenu(context, items, showCancel, onDismissListener = onDismiss)

    private fun addOption(
        label: MenuLabel,
        icon: MenuIcon,
        @ColorInt iconTint: Int? = null,
        enabled: Boolean = true,
        dismissOnClick: Boolean = true,
        onClick: () -> Unit
    ) {
        items.add(ActionMenuItem.Option(label, icon, iconTint, enabled, dismissOnClick, onClick))
    }
}

/** Displays a [ActionMenu] anchored to the specified view. */
inline fun Context.showActionMenu(anchor: View, crossinline builderAction: ActionMenuBuilder.() -> Unit) {
    val builder = ActionMenuBuilder().apply(builderAction)
    builder.build(this).show(anchor)
}
