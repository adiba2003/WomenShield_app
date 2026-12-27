package com.womenshield.app.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.womenshield.app.data.prefs.ShieldPreferences

/**
 * Switches the launcher icon and entry screen between the normal WomenShield app
 * and the camouflaged working Calculator app using manifest activity-aliases.
 */
object StealthModeHelper {
    private const val DEFAULT_ALIAS = "com.womenshield.app.LauncherDefaultAlias"
    private const val CALC_ALIAS = "com.womenshield.app.LauncherCalculatorAlias"

    fun setStealthEnabled(context: Context, enabled: Boolean) {
        val pm = context.packageManager
        val defaultComp = ComponentName(context.packageName, DEFAULT_ALIAS)
        val calcComp = ComponentName(context.packageName, CALC_ALIAS)

        pm.setComponentEnabledSetting(
            defaultComp,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        pm.setComponentEnabledSetting(
            calcComp,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
        ShieldPreferences(context).isStealthEnabled = enabled
    }
}
