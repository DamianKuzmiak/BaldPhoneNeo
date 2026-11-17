// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.utils

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log

import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService

import java.util.concurrent.atomic.AtomicInteger

object DefaultLauncher {
    private const val TAG = "DefaultLauncher"
    private const val DIALOG_BLOCK_THRESHOLD_MS = 400L
    private const val REGISTRATION_KEY_PREFIX = "home_role_request_"

    private val requestCounter = AtomicInteger()

    /** Checks if the application is the current default launcher. */
    fun isSet(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
            Log.e(TAG, "RoleManager not available! Falling back to legacy check.")
        }

        return try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolveInfo = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)

            resolveInfo?.activityInfo?.packageName == context.packageName
        } catch (e: Exception) {
            Log.e(TAG, "Error checking default launcher", e)
            false
        }
    }

    /**
     * Asks the user to make this app the default launcher.
     *
     * Known limitations (Android Q+):
     * - If the activity is recreated while the system dialog is shown, the "dialog blocked" fallback is lost.
     * - On a very slow device a blocked dialog may not be detected.
     */
    fun request(activity: ComponentActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            requestHomeRole(activity)
        } else {
            openSettings(activity)
        }
    }

    /** Opens the system settings screen where the user can manage the default Home app. */
    private fun openSettings(context: Context) {
        val actions =
            buildList {
                add(Settings.ACTION_HOME_SETTINGS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    add(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                }
                add(Settings.ACTION_SETTINGS)
            }

        for (action in actions) {
            val intent = Intent(action)
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            try {
                context.startActivity(intent)
                return
            } catch (e: Exception) {
                Log.d(TAG, "Action $action not available, trying next fallback: ${e.message}")
            }
        }

        Log.e(TAG, "No settings screen available to open home app settings.")
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun requestHomeRole(activity: ComponentActivity) {
        val roleManager = activity.getSystemService<RoleManager>()
        when {
            roleManager == null -> {
                Log.w(TAG, "RoleManager not available.")
                openSettings(activity)
            }

            !roleManager.isRoleAvailable(RoleManager.ROLE_HOME) -> {
                Log.w(TAG, "HOME role not available on this device.")
                openSettings(activity)
            }

            // Do not "optimize" this — needed for visual feedback to the user.
            roleManager.isRoleHeld(RoleManager.ROLE_HOME) -> {
                Log.d(TAG, "App is already default Home.")
                openSettings(activity)
            }

            else -> {
                Log.d(TAG, "App is not default Home. Requesting HOME role.")
                launchRoleRequest(
                    activity,
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                )
            }
        }
    }

    private fun launchRoleRequest(activity: ComponentActivity, intent: Intent) {
        val requestTime = SystemClock.elapsedRealtime()

        lateinit var launcher: ActivityResultLauncher<Intent>
        launcher =
            activity.activityResultRegistry.register(
                REGISTRATION_KEY_PREFIX + requestCounter.getAndIncrement(),
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                launcher.unregister()
                onRoleResult(activity, result.resultCode, requestTime)
            }
        launcher.launch(intent)
    }

    private fun onRoleResult(activity: ComponentActivity, resultCode: Int, requestTime: Long) {
        if (resultCode == Activity.RESULT_OK) {
            Log.d(TAG, "HOME role granted!")
            return
        }
        Log.d(TAG, "HOME role not granted, resultCode=$resultCode")

        if (activity.isFinishing || activity.isDestroyed) return

        val elapsedTime = SystemClock.elapsedRealtime() - requestTime
        if (elapsedTime < DIALOG_BLOCK_THRESHOLD_MS) {
            Log.d(TAG, "Dialog likely blocked (Don't ask again), elapsed=$elapsedTime<$DIALOG_BLOCK_THRESHOLD_MS ms")
            openSettings(activity)
        }
    }
}
