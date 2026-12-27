package com.womenshield.app.utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import com.womenshield.app.data.prefs.ShieldPreferences;

public class StealthModeHelper {
    private static final String DEFAULT_ALIAS = "com.womenshield.app.LauncherDefaultAlias";
    private static final String CALC_ALIAS = "com.womenshield.app.LauncherCalculatorAlias";

    public static void setStealthEnabled(Context context, boolean enabled) {
        PackageManager pm = context.getPackageManager();
        ComponentName defaultComp = new ComponentName(context.getPackageName(), DEFAULT_ALIAS);
        ComponentName calcComp = new ComponentName(context.getPackageName(), CALC_ALIAS);

        pm.setComponentEnabledSetting(
                defaultComp,
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED : PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );
        pm.setComponentEnabledSetting(
                calcComp,
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
        );
        new ShieldPreferences(context).setStealthEnabled(enabled);
    }
}
