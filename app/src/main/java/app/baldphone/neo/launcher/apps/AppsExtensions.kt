// Copyright (c) 2026 Damian Kuźmiak
// SPDX-License-Identifier: Apache-2.0

package app.baldphone.neo.launcher.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import android.util.Log

import androidx.core.content.getSystemService

import java.util.concurrent.ConcurrentHashMap

import app.baldphone.neo.launcher.apps.data.db.AppEntry

private const val TAG = "AppsExtensions"

private val userToSerialCache = ConcurrentHashMap<UserHandle, Long>()
private val serialToUserCache = ConcurrentHashMap<Long, UserHandle>()

/** Returns the serial number for the given [UserHandle] */
fun Context.getSerialNumberForUser(user: UserHandle): Long =
    userToSerialCache[user] ?: run {
        val serial = getSystemService<UserManager>()?.getSerialNumberForUser(user) ?: -1L
        if (serial != -1L) {
            userToSerialCache.putIfAbsent(user, serial)
            serialToUserCache.putIfAbsent(serial, user)
        } else {
            Log.e(TAG, "No serial number for $user (UserManager unavailable or user not found)")
        }
        serial
    }

/** Returns the [UserHandle] for the given serial number. */
fun Context.getUserForSerialNumber(serial: Long): UserHandle? =
    serialToUserCache[serial] ?: run {
        val userManager = getSystemService<UserManager>()
        userManager?.getUserForSerialNumber(serial)?.also { user ->
            serialToUserCache.putIfAbsent(serial, user)
            userToSerialCache.putIfAbsent(user, serial)
        }
    }

/**
 * Returns `true` if [app] is a system app, including updated system apps.
 * System apps are generally not uninstallable.
 */
fun Context.isSystemApp(app: AppEntry): Boolean {
    val user = getUserForSerialNumber(app.userId)
    val launcherApps = getSystemService<LauncherApps>()
    if (user == null || launcherApps == null) return false

    val applicationInfo =
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                launcherApps.getApplicationInfo(app.packageName, 0, user)
            } else {
                launcherApps.getActivityList(app.packageName, user).firstOrNull()?.applicationInfo
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read app info for ${app.packageName}", e)
            null
        }

    val appFlags = applicationInfo?.flags ?: 0
    return appFlags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
}
