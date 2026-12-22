// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import android.view.LayoutInflater
import android.widget.LinearLayout

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.net.toUri

import kotlin.reflect.KMutableProperty0

import app.baldphone.neo.R
import app.baldphone.neo.data.Prefs
import app.baldphone.neo.databinding.ViewHomePage2Binding
import app.baldphone.neo.extensions.applyTopBarInsets
import app.baldphone.neo.features.media.MediaMode
import app.baldphone.neo.features.media.ui.browser.MediaActivity
import app.baldphone.neo.launcher.apps.ui.AppsActivity
import app.baldphone.neo.ui.dialogs.showErrorSnackbar
import app.baldphone.neo.ui.dialogs.showInfoSnackbar
import app.baldphone.neo.ui.menu.showActionMenu
import app.baldphone.neo.utils.startActivityWithNewTask
import app.baldphone.neo.utils.startActivityWithNewTaskClear

import com.bald.uriah.baldphone.activities.alarms.AlarmsActivity
import com.bald.uriah.baldphone.activities.pills.PillsActivity

@SuppressLint("ViewConstructor")
class HomePage2(private val homeScreen: HomeScreenActivity) : LinearLayout(homeScreen, null, 0, R.style.HomeTilesPage) {
    private val packageManager: PackageManager
        get() = context.packageManager

    private val binding = ViewHomePage2Binding.inflate(LayoutInflater.from(context), this)

    init {
        timed("init: setupTilesForExternalApps") {
            setupTilesForExternalApps(binding)
        }

        setupTiles(binding)

        if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            applyTopBarInsets()
        }
    }

    private fun setupTiles(binding: ViewHomePage2Binding) {
        binding.btApps.setOnClickListener {
            val intent = Intent(context, AppsActivity::class.java)
            homeScreen.startActivity(intent)
        }
        binding.btPhoto.setOnClickListener {
            val intent = Intent(this.context, MediaActivity::class.java).putExtra(MediaMode.EXTRA, MediaMode.PHOTOS)
            this.context.startActivityWithNewTaskClear(intent)
        }
        binding.btVideos.setOnClickListener {
            val intent = Intent(this.context, MediaActivity::class.java).putExtra(MediaMode.EXTRA, MediaMode.VIDEOS)
            this.context.startActivityWithNewTaskClear(intent)
        }
        binding.btPills.setOnClickListener {
            val intent = Intent(this.context, PillsActivity::class.java)
            this.context.startActivityWithNewTaskClear(intent)
        }
        binding.btAlarms.setOnClickListener {
            val intent = Intent(this.context, AlarmsActivity::class.java)
            this.context.startActivityWithNewTaskClear(intent)
        }
    }

    private fun setupTilesForExternalApps(binding: ViewHomePage2Binding) {
        setupAppTile(
            AppTile(
                view = binding.btCalendar,
                defaultIcon = R.drawable.ic_calendar_month,
                defaultLabel = R.string.calendar,
                intents =
                    listOf(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                        // Explicit type to skip a Calendar provider call (ContentResolver.getType)
                        Intent(Intent.ACTION_VIEW).setDataAndType(
                            "content://com.android.calendar/time".toUri(),
                            "time/epoch"
                        )
                    ),
                chosenPackage = Prefs::homeCalendarApp
            )
        )

        setupAppTile(
            AppTile(
                view = binding.btInternet,
                defaultIcon = R.drawable.web_on_button,
                defaultLabel = R.string.internet,
                intents =
                    listOf(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
                        // All the most popular apps (Firefox, Brave, DuckDuckGo, Opera, Chrome, Fennec)
                        // declare the browser category so fallback with ACTION_VIEW is not needed.
                        // Intent(Intent.ACTION_VIEW, "https://www.example.com".toUri())
                    ),
                chosenPackage = Prefs::homeInternetApp
            )
        )

        setupAppTile(
            AppTile(
                view = binding.btMaps,
                defaultIcon = R.drawable.map_on_button,
                defaultLabel = R.string.maps,
                intents =
                    listOf(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MAPS),
                        Intent(Intent.ACTION_VIEW, "geo:0,0".toUri())
                    ),
                chosenPackage = Prefs::homeMapsApp
            )
        )
    }

    private fun setupAppTile(tile: AppTile) {
        tile.refresh(findApps(tile.intents))

        tile.view.setOnClickListener {
            val shownPackage = tile.shownPackage
            if (shownPackage == null) {
                findAndLaunchApp(tile, launchFailed = false)
            } else if (!launchPackage(shownPackage)) {
                findAndLaunchApp(tile, launchFailed = true)
            }
        }

        tile.view.setOnLongClickListener {
            val apps = findApps(tile.intents)
            tile.refresh(apps)
            when {
                apps.isEmpty() -> showNoAppFound()
                apps.size == 1 -> homeScreen.showInfoSnackbar(R.string.no_other_apps_found)
                else -> showAppChooser(tile, apps) { app -> tile.remember(app) }
            }
            true
        }
    }

    private fun findApps(candidates: List<Intent>): List<ResolveInfo> {
        val flags =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PackageManager.MATCH_ALL
            } else {
                PackageManager.MATCH_DEFAULT_ONLY
            }

        // The first intent's activity (its icon and label are shown) wins for a package.
        val queried =
            candidates
                .flatMap { intent ->
                    timed("findApps: queryIntentActivities ${intent.data ?: intent.categories}") {
                        packageManager.queryIntentActivities(intent, flags)
                    }
                }.distinctBy { it.packageName }

        return timed("findApps: getLaunchIntentForPackage filter x${queried.size}") {
            queried.filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
        }
    }

    /**
     * Refreshes the tile from available apps. Shows chooser if multiple apps exist; launches
     * a single app unless [launchFailed] (then only updates tile so user sees new app).
     */
    private fun findAndLaunchApp(tile: AppTile, launchFailed: Boolean) {
        val apps = findApps(tile.intents)
        tile.refresh(apps)

        if (launchFailed || apps.isEmpty()) {
            showNoAppFound()
        }

        when {
            apps.size > 1 -> {
                showAppChooser(tile, apps) { app ->
                    tile.remember(app)
                    launchPackageOrShowError(app.packageName)
                }
            }

            apps.size == 1 && !launchFailed -> {
                launchPackageOrShowError(apps.single().packageName)
            }
        }
    }

    private fun showAppChooser(tile: AppTile, apps: List<ResolveInfo>, onAppChosen: (ResolveInfo) -> Unit) {
        timed("showAppChooser: build menu for ${apps.size} apps") {
            homeScreen.showActionMenu(tile.view) {
                showCancel = false
                apps.forEach { app ->
                    option(
                        // TODO: loadIcon + loadLabel is slow on the main thread -> load off the main thread.
                        icon = app.loadIcon(packageManager),
                        label = app.loadLabel(packageManager)
                    ) {
                        onAppChosen(app)
                    }
                }
            }
        }
    }

    private fun launchPackageOrShowError(packageName: String) {
        if (!launchPackage(packageName)) {
            showNoAppFound()
        }
    }

    /** Returns `true` if [packageName] has a launch intent and starting it was attempted. */
    private fun launchPackage(packageName: String): Boolean {
        val launchIntent =
            timed("launchPackage: getLaunchIntentForPackage $packageName") {
                packageManager.getLaunchIntentForPackage(packageName)
            } ?: return false
        context.startActivityWithNewTask(launchIntent)
        return true
    }

    private fun showNoAppFound() {
        homeScreen.showErrorSnackbar(R.string.no_app_was_found)
    }

    private inner class AppTile(
        val view: HomeTileView,
        @DrawableRes val defaultIcon: Int,
        @StringRes val defaultLabel: Int,
        val intents: List<Intent>,
        /** The user's choice from the chooser. */
        val chosenPackage: KMutableProperty0<String?>
    ) {
        /** The app the tile shows and launches. */
        var shownPackage: String? = null

        /** Shows the remembered app, or the only available one from installed ([apps]), or the defaults. */
        fun refresh(apps: List<ResolveInfo>) {
            val storedPackage = chosenPackage.get()
            val targetApp = apps.firstOrNull { it.packageName == storedPackage } ?: apps.singleOrNull()

            if (targetApp != null) {
                bind(targetApp)
            } else {
                // Show defaults
                shownPackage = null
                view.setIcon(defaultIcon)
                view.setTitle(defaultLabel)
            }
        }

        fun remember(app: ResolveInfo) {
            chosenPackage.set(app.packageName)
            bind(app)
        }

        private fun bind(app: ResolveInfo) {
            shownPackage = app.packageName
            // TODO: loadIcon + loadLabel is slow on the main thread -> load off the main thread.
            timed("displayApp: loadIcon + loadLabel `${app.packageName}`") {
                view.setIcon(app.loadIcon(packageManager))
                view.setTitle(app.loadLabel(packageManager))
            }
        }
    }

    private val ResolveInfo.packageName: String
        get() = activityInfo.applicationInfo.packageName

    // TEMP diagnostics
    private inline fun <T> timed(label: String, block: () -> T): T {
        val startNanos = System.nanoTime()
        val result = block()
        Log.d("HomePage2Diag", "$label: ${(System.nanoTime() - startNanos) / 1_000} µs")
        return result
    }
}
