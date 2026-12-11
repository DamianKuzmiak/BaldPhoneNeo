// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.ui.menu

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import app.baldphone.neo.R

/**
 * Represents an item within an action menu:
 * buttons with icons ([Option]), checkboxes ([Toggle]), or visual separators ([Separator]).
 *
 * @property enabled Whether the action is currently interactable.
 */
sealed interface ActionMenuItem {
    var enabled: Boolean
    val iconTint: Int?

    data class Option(
        val label: MenuLabel,
        val icon: MenuIcon,
        @param:ColorInt override val iconTint: Int? = null,
        override var enabled: Boolean = true,
        val dismissOnClick: Boolean = true,
        val onClick: (() -> Unit)? = null
    ) : ActionMenuItem

    data class Toggle(
        @param:StringRes val labelRes: Int,
        @param:DrawableRes val iconRes: Int = R.drawable.check_on_button,
        var checked: Boolean,
        @param:ColorInt override val iconTint: Int? = null,
        override var enabled: Boolean = true,
        val onToggle: ((Boolean) -> Unit)? = null
    ) : ActionMenuItem {
        fun toggleState() {
            checked = !checked
        }
    }

    data object Separator : ActionMenuItem {
        override var enabled = false
        override val iconTint: Int? = null
    }
}

sealed interface MenuIcon {
    data class Resource(
        @DrawableRes val resId: Int
    ) : MenuIcon

    data class Drawable(val drawable: android.graphics.drawable.Drawable) : MenuIcon
}

sealed interface MenuLabel {
    data class Resource(
        @StringRes val resId: Int
    ) : MenuLabel

    data class Text(val text: CharSequence) : MenuLabel
}
