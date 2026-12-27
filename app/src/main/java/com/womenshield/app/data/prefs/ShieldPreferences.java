package com.womenshield.app.data.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import com.womenshield.app.utils.HashUtils;

/**
 * Stores session identity globally AND isolates every personal safety setting,
 * Dual-PIN hash, Fake Caller identity, and Stealth code per userId ("u_<id>_<key>")
 * so two accounts on the same device NEVER share or overwrite each other's data.
 */
public class ShieldPreferences {
    private static final String PREFS_NAME = "womenshield_prefs";

    // Global session keys
    private static final String KEY_CURRENT_USER_ID = "current_user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";

    // Per-user namespaced setting suffixes
    private static final String KEY_REAL_PIN_HASH = "real_pin_hash";
    private static final String KEY_DURESS_PIN_HASH = "duress_pin_hash";
    private static final String KEY_CALC_UNLOCK_CODE = "calc_unlock_code";
    private static final String KEY_SHAKE_ENABLED = "shake_enabled";
    private static final String KEY_SHAKE_SENSITIVITY = "shake_sensitivity";
    private static final String KEY_VOLUME_TRIGGER_ENABLED = "volume_trigger_enabled";
    private static final String KEY_STEALTH_ENABLED = "stealth_enabled";
    private static final String KEY_LOW_BATTERY_BEACON = "low_battery_beacon";
    private static final String KEY_COMMUNITY_ALERT = "community_alert";
    private static final String KEY_AUTO_AUDIO = "auto_audio";
    private static final String KEY_FAKE_CALL_NAME = "fake_call_name";
    private static final String KEY_FAKE_CALL_NUMBER = "fake_call_number";
    private static final String KEY_CUSTOM_MESSAGE = "custom_sos_message";
    private static final String PIN_SALT = "WS_SHIELD_v1_";

    private final SharedPreferences prefs;

    public ShieldPreferences(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureDefaultPinsForCurrentUser();
    }

    private String uk(String key) {
        long uid = getCurrentUserId();
        return "u_" + uid + "_" + key;
    }

    public void ensureDefaultPinsForCurrentUser() {
        long uid = getCurrentUserId();
        if (uid <= 0L) return;
        if (!prefs.contains(uk(KEY_REAL_PIN_HASH))) {
            setRealPin("1234");
        }
        if (!prefs.contains(uk(KEY_DURESS_PIN_HASH))) {
            setDuressPin("9999");
        }
    }

    public long getCurrentUserId() {
        return prefs.getLong(KEY_CURRENT_USER_ID, -1L);
    }

    public void setCurrentUserId(long userId) {
        prefs.edit().putLong(KEY_CURRENT_USER_ID, userId).apply();
        ensureDefaultPinsForCurrentUser();
    }

    public void clearSession() {
        prefs.edit()
                .putLong(KEY_CURRENT_USER_ID, -1L)
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .putString(KEY_USER_EMAIL, "")
                .putString(KEY_USER_NAME, "WomenShield User")
                .apply();
    }

    private String hashPin(String pin) {
        return HashUtils.sha256(PIN_SALT + getCurrentUserId() + "_" + pin.trim());
    }

    public void setRealPin(String pin) {
        prefs.edit().putString(uk(KEY_REAL_PIN_HASH), hashPin(pin)).apply();
    }

    public void setDuressPin(String pin) {
        prefs.edit().putString(uk(KEY_DURESS_PIN_HASH), hashPin(pin)).apply();
    }

    public boolean verifyRealPin(String input) {
        ensureDefaultPinsForCurrentUser();
        return hashPin(input).equals(prefs.getString(uk(KEY_REAL_PIN_HASH), ""));
    }

    public boolean verifyDuressPin(String input) {
        ensureDefaultPinsForCurrentUser();
        return hashPin(input).equals(prefs.getString(uk(KEY_DURESS_PIN_HASH), ""));
    }

    public String getCalculatorUnlockCode() {
        return prefs.getString(uk(KEY_CALC_UNLOCK_CODE), "911");
    }

    public void setCalculatorUnlockCode(String value) {
        prefs.edit().putString(uk(KEY_CALC_UNLOCK_CODE), value.trim()).apply();
    }

    public boolean isShakeEnabled() {
        return prefs.getBoolean(uk(KEY_SHAKE_ENABLED), true);
    }

    public void setShakeEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_SHAKE_ENABLED), value).apply();
    }

    public int getShakeSensitivity() {
        return prefs.getInt(uk(KEY_SHAKE_SENSITIVITY), 6);
    }

    public void setShakeSensitivity(int value) {
        prefs.edit().putInt(uk(KEY_SHAKE_SENSITIVITY), Math.max(1, Math.min(10, value))).apply();
    }

    public boolean isVolumeTriggerEnabled() {
        return prefs.getBoolean(uk(KEY_VOLUME_TRIGGER_ENABLED), true);
    }

    public void setVolumeTriggerEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_VOLUME_TRIGGER_ENABLED), value).apply();
    }

    public boolean isStealthEnabled() {
        return prefs.getBoolean(uk(KEY_STEALTH_ENABLED), false);
    }

    public void setStealthEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_STEALTH_ENABLED), value).apply();
    }

    public boolean isLowBatteryBeaconEnabled() {
        return prefs.getBoolean(uk(KEY_LOW_BATTERY_BEACON), true);
    }

    public void setLowBatteryBeaconEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_LOW_BATTERY_BEACON), value).apply();
    }

    public boolean isCommunityAlertEnabled() {
        return prefs.getBoolean(uk(KEY_COMMUNITY_ALERT), true);
    }

    public void setCommunityAlertEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_COMMUNITY_ALERT), value).apply();
    }

    public boolean isAutoAudioEnabled() {
        return prefs.getBoolean(uk(KEY_AUTO_AUDIO), true);
    }

    public void setAutoAudioEnabled(boolean value) {
        prefs.edit().putBoolean(uk(KEY_AUTO_AUDIO), value).apply();
    }

    public String getFakeCallerName() {
        return prefs.getString(uk(KEY_FAKE_CALL_NAME), "Baba");
    }

    public void setFakeCallerName(String value) {
        prefs.edit().putString(uk(KEY_FAKE_CALL_NAME), value).apply();
    }

    public String getFakeCallerNumber() {
        return prefs.getString(uk(KEY_FAKE_CALL_NUMBER), "+880 1711-000999");
    }

    public void setFakeCallerNumber(String value) {
        prefs.edit().putString(uk(KEY_FAKE_CALL_NUMBER), value).apply();
    }

    public String getCustomSosMessage() {
        return prefs.getString(uk(KEY_CUSTOM_MESSAGE),
                "EMERGENCY! I need immediate help. Please track my live location right now.");
    }

    public void setCustomSosMessage(String value) {
        prefs.edit().putString(uk(KEY_CUSTOM_MESSAGE), value).apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "WomenShield User");
    }

    public void setUserName(String value) {
        prefs.edit().putString(KEY_USER_NAME, value).apply();
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public void setUserEmail(String value) {
        prefs.edit().putString(KEY_USER_EMAIL, value).apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && getCurrentUserId() > 0L;
    }

    public void setLoggedIn(boolean value) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, value).apply();
    }
}
