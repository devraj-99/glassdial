package com.glassdial.phone.core

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * HyperOS / MIUI deep links. Xiaomi blocks background work aggressively, so a
 * dialer needs autostart + no battery restrictions + lock-screen permissions.
 * These open the real MIUI settings screens for this app, with fallbacks.
 */
object Miui {

    val isMiui: Boolean
        get() = Build.MANUFACTURER.equals("xiaomi", true) ||
            !getProp("ro.miui.ui.version.name").isNullOrBlank() ||
            !getProp("ro.mi.os.version.name").isNullOrBlank()

    val hyperOsVersion: String
        get() = getProp("ro.mi.os.version.name") ?: getProp("ro.miui.ui.version.name") ?: ""

    private fun getProp(key: String): String? = try {
        val p = Runtime.getRuntime().exec(arrayOf("getprop", key))
        p.inputStream.bufferedReader().readText().trim().ifBlank { null }
    } catch (_: Exception) { null }

    private fun tryStart(c: Context, build: () -> Intent): Boolean = try {
        c.startActivity(build().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: ActivityNotFoundException) { false } catch (_: Exception) { false }

    /** MIUI Security > Manage apps > Autostart */
    fun openAutostart(c: Context): Boolean {
        val tries = listOf<() -> Intent>(
            {
                Intent().setComponent(ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"))
            },
            {
                Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
            }
        )
        for (t in tries) if (tryStart(c, t)) return true
        return openAppDetails(c)
    }

    /** MIUI "Other permissions" page (lock screen, pop-ups in background). */
    fun openOtherPermissions(c: Context): Boolean {
        val tries = listOf<() -> Intent>(
            {
                Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setComponent(ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.permissions.PermissionsEditorActivity"))
                    .putExtra("extra_pkgname", c.packageName)
            },
            {
                Intent("miui.intent.action.APP_PERM_EDITOR")
                    .addCategory(Intent.CATEGORY_DEFAULT)
                    .putExtra("extra_pkgname", c.packageName)
            }
        )
        for (t in tries) if (tryStart(c, t)) return true
        return openAppDetails(c)
    }

    fun isIgnoringBatteryOptimizations(c: Context): Boolean =
        c.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(c.packageName) == true

    fun openBatteryOptimization(c: Context): Boolean = tryStart(c) {
        if (isIgnoringBatteryOptimizations(c)) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${c.packageName}")
            )
        }
    }

    fun openAppDetails(c: Context): Boolean = tryStart(c) {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${c.packageName}"))
    }
}
