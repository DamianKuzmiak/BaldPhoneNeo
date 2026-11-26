// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.apps.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView

import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import kotlinx.coroutines.launch

import app.baldphone.neo.R
import app.baldphone.neo.activities.BaseActivity
import app.baldphone.neo.launcher.apps.data.AppsRepository
import app.baldphone.neo.launcher.apps.data.db.AppEntry
import app.baldphone.neo.launcher.apps.isSystemApp
import app.baldphone.neo.ui.dialogs.showErrorSnackbar
import app.baldphone.neo.ui.menu.showActionMenu
import app.baldphone.neo.utils.openAppInfo
import app.baldphone.neo.utils.startComponentName

/**
 * Displays all installed applications in a scrollable list, grouped by alphabetical section headers.
 * Tapping an app opens it; long-pressing shows a drop-down popup with Open / Pin / App info / Uninstall options.
 * Uninstall is hidden for system apps.
 *
 * Supports two modes:
 * - Browse mode (default)
 * - Choose mode - tapping an app returns its ComponentName as the result.
 */
class AppsActivity : BaseActivity() {
    private val viewModel: AppsViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AppsListAdapter
    private var chooseKey: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apps)

        chooseKey = intent.getStringExtra(CHOOSE_MODE)
        recyclerView = findViewById(R.id.rc_apps)

        viewModel.setIsChooseMode(chooseKey != null)

        setupRecyclerView()
        observeApps()
    }

    private fun setupRecyclerView() {
        adapter =
            AppsListAdapter(
                onAppClick = if (chooseKey == null) ::startComponentName else ::appChosen,
                onAppLongClick = if (chooseKey == null) ::showDropDown else null
            )
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun observeApps() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.appItems.collect { items -> adapter.submitList(items) }
            }
        }
    }

    private fun showDropDown(view: View, app: AppEntry) {
        val appIconDrawable = view.findViewById<ImageView>(R.id.app_icon)?.drawable ?: packageManager.defaultActivityIcon

        showActionMenu(view) {
            showCancel = false
            onDismiss = { adapter.deselect() }

            option(
                icon = appIconDrawable,
                labelRes = R.string.open
            ) {
                startComponentName(app)
            }

            option(
                iconRes = if (app.isPinned) R.drawable.remove_on_button else R.drawable.add_on_button,
                labelRes = if (app.isPinned) R.string.remove_shortcut else R.string.add_shortcut
            ) {
                AppsRepository.updatePinned(app.componentName, app.userId, !app.isPinned)
            }

            if (!app.isPredefined) {
                separator()

                option(
                    iconRes = R.drawable.ic_settings_application,
                    labelRes = R.string.app_info
                ) {
                    openAppInfo(app)
                }

                if (!isSystemApp(app)) {
                    option(
                        iconRes = R.drawable.delete_on_background,
                        labelRes = R.string.uninstall
                    ) {
                        uninstallApp(app.packageName)
                    }
                }
            }
        }
    }

    private fun appChosen(app: AppEntry) {
        setResult(
            RESULT_OK,
            Intent().apply {
                component = app.component
                putExtra(CHOOSE_MODE, chooseKey)
                putExtra(EXTRA_USER_ID, app.userId)
            }
        )
        finish()
    }

    private fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))

        @Suppress("TooGenericExceptionCaught")
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error uninstalling $packageName", e)
            showErrorSnackbar(e.message ?: "Error uninstalling $packageName")
        }
    }

    companion object {
        private const val TAG = "AppsActivity"

        const val CHOOSE_MODE = "CHOOSE_MODE"
        const val EXTRA_USER_ID = "EXTRA_USER_ID"
    }
}
