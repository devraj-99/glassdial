package com.glassdial.phone.core

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build

object DialerRole {
    fun isDefaultDialer(c: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 29) {
            c.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            @Suppress("DEPRECATION")
            (c.getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager)
                ?.defaultDialerPackage == c.packageName
        }
    }

    fun requestRole(a: Activity, reqCode: Int) {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = a.getSystemService(RoleManager::class.java)
            if (rm?.isRoleAvailable(RoleManager.ROLE_DIALER) == true) {
                a.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), reqCode)
                return
            }
        }
        @Suppress("DEPRECATION")
        a.startActivityForResult(
            Intent(android.telecom.TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                .putExtra(
                    android.telecom.TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME,
                    a.packageName
                ), reqCode
        )
    }
}
