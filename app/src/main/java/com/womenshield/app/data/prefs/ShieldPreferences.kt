package com.womenshield.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.womenshield.app.utils.HashUtils

class ShieldPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("womenshield_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_REAL_PIN_HASH = "real_pin_hash"
        private const val KEY_DURESS_PIN_HASH = "duress_pin_hash"
        private const val KEY_CALC_UNLOCK_CODE = "calc_unlock_code"
        private const val KEY_SHAKE_ENABLED = "shake_enabled"
        private const val KEY_SHAKE_SENSITIVITY = "shake_sensitivity"
        private const val KEY_VOLUME_TRIGGER_ENABLED = "volume_trigger_enabled"
        private const val KEY_STEALTH_ENABLED = "stealth_enabled"
        private const val KEY_LOW_BATTERY_BEACON = "low_battery_beacon"
        private const val KEY_COMMUNITY_ALERT = "community_alert"
        private const val KEY_AUTO_AUDIO = "auto_audio"
        private const val KEY_FAKE_CALL_NAME = "fake_call_name"
        private const val KEY_FAKE_CALL_NUMBER = "fake_call_number"
        private const val KEY_CUSTOM_MESSAGE = "custom_sos_message"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val PIN_SALT = "WS_SHIELD_v1_"
    }

    init {
        if (!prefs.contains(KEY_REAL_PIN_HASH)) {
            setRealPin("1234")
        }
        if (!prefs.contains(KEY_DURESS_PIN_HASH)) {
            setDuressPin("9999")
        }
    }

    private fun hashPin(pin: String): String = HashUtils.sha256(PIN_SALT + pin.trim())

    fun setRealPin(pin: String) {
        prefs.edit().putString(KEY_REAL_PIN_HASH, hashPin(pin)).apply()
    }

    fun setDuressPin(pin: String) {
        prefs.edit().putString(KEY_DURESS_PIN_HASH, hashPin(pin)).apply()
    }

    fun verifyRealPin(input: String): Boolean = hashPin(input) == prefs.getString(KEY_REAL_PIN_HASH, "")

    fun verifyDuressPin(input: String): Boolean = hashPin(input) == prefs.getString(KEY_DURESS_PIN_HASH, "")

    var calculatorUnlockCode: String
        get() = prefs.getString(KEY_CALC_UNLOCK_CODE, "911") ?: "911"
        set(value) = prefs.edit().putString(KEY_CALC_UNLOCK_CODE, value.trim()).apply()

    var isShakeEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHAKE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SHAKE_ENABLED, value).apply()

    /** Range 1..10 where 10 is most sensitive */
    var shakeSensitivity: Int
        get() = prefs.getInt(KEY_SHAKE_SENSITIVITY, 6)
        set(value) = prefs.edit().putInt(KEY_SHAKE_SENSITIVITY, value.coerceIn(1, 10)).apply()

    var isVolumeTriggerEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOLUME_TRIGGER_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VOLUME_TRIGGER_ENABLED, value).apply()

    var isStealthEnabled: Boolean
        get() = prefs.getBoolean(KEY_STEALTH_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_STEALTH_ENABLED, value).apply()

    var isLowBatteryBeaconEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOW_BATTERY_BEACON, true)
        set(value) = prefs.edit().putBoolean(KEY_LOW_BATTERY_BEACON, value).apply()

    var isCommunityAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_COMMUNITY_ALERT, true)
        set(value) = prefs.edit().putBoolean(KEY_COMMUNITY_ALERT, value).apply()

    var isAutoAudioEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_AUDIO, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_AUDIO, value).apply()

    var fakeCallerName: String
        get() = prefs.getString(KEY_FAKE_CALL_NAME, "Baba") ?: "Baba"
        set(value) = prefs.edit().putString(KEY_FAKE_CALL_NAME, value).apply()

    var fakeCallerNumber: String
        get() = prefs.getString(KEY_FAKE_CALL_NUMBER, "+880 1711-000999") ?: "+880 1711-000999"
        set(value) = prefs.edit().putString(KEY_FAKE_CALL_NUMBER, value).apply()

    var customSosMessage: String
        get() = prefs.getString(
            KEY_CUSTOM_MESSAGE,
            "EMERGENCY! I need immediate help. Please track my live location right now."
        ) ?: "EMERGENCY! I need immediate help."
        set(value) = prefs.edit().putString(KEY_CUSTOM_MESSAGE, value).apply()

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "WomenShield User") ?: "WomenShield User"
        set(value) = prefs.edit().putString(KEY_USER_NAME, value).apply()

    var userEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()
}
