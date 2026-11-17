// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo

import android.app.Activity
import android.content.Intent
import android.os.Bundle

import app.baldphone.neo.launcher.ui.HomeScreenActivity
import app.baldphone.neo.utils.DefaultLauncher

/**
 * Invisible proxy activity to handle launching the app drawer entry point.
 * It ensures HomeScreenActivity is only ever launched via the dedicated system HOME task, avoiding duplicate instances.
 */
class LauncherProxyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        when {
            DefaultLauncher.isSet(this) -> {
                val homeIntent =
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        intent.extras?.let { putExtras(it) }
                    }
                startActivity(homeIntent)
            }

            else -> {
                // We are not the default launcher:
                val homeScreenIntent =
                    Intent(this, HomeScreenActivity::class.java).apply {
                        action = Intent.ACTION_MAIN
                        addCategory(Intent.CATEGORY_DEFAULT)
                        intent.extras?.let { putExtras(it) }
                    }
                startActivity(homeScreenIntent)
            }
        }
        finish()
    }
}
