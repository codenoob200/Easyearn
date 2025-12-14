package com.adview.earn.data.utils

import android.content.Context
import android.content.SharedPreferences

class PrefManager(context: Context) {

    private val pref: SharedPreferences = context.getSharedPreferences(
        Constants.PREF_NAME, Context.MODE_PRIVATE
    )

    fun saveLoginStatus(isLoggedIn: Boolean) = pref.edit().putBoolean(Constants.KEY_IS_LOGGED_IN, isLoggedIn).apply()
    fun isLoggedIn(): Boolean = pref.getBoolean(Constants.KEY_IS_LOGGED_IN, false)

    fun saveUserId(userId: String) = pref.edit().putString(Constants.KEY_USER_ID, userId).apply()
    fun getUserId(): String = pref.getString(Constants.KEY_USER_ID, "") ?: ""

    fun saveUserType(userType: String) = pref.edit().putString(Constants.KEY_USER_TYPE, userType).apply()
    fun getUserType(): String = pref.getString(Constants.KEY_USER_TYPE, "USER") ?: "USER"

    fun saveDemoMode(isDemo: Boolean) = pref.edit().putBoolean(Constants.KEY_IS_DEMO_MODE, isDemo).apply()
    fun isDemoMode(): Boolean = pref.getBoolean(Constants.KEY_IS_DEMO_MODE, true)

    fun saveDeviceId(deviceId: String) = pref.edit().putString(Constants.KEY_DEVICE_ID, deviceId).apply()
    fun getDeviceId(): String = pref.getString(Constants.KEY_DEVICE_ID, "") ?: ""

    // ডেমো মোডের জন্য
    fun getDemoBalance(): Double = pref.getFloat("demo_balance", 50.0f).toDouble()
    fun saveDemoBalance(balance: Double) = pref.edit().putFloat("demo_balance", balance.toFloat()).apply()

    fun getDemoAdCount(): Int = pref.getInt("demo_ad_count", 0)
    fun saveDemoAdCount(count: Int) = pref.edit().putInt("demo_ad_count", count).apply()

    fun resetDemoAdCountIfNewDay() {
        val lastReset = pref.getLong("demo_last_reset", 0L)
        val now = System.currentTimeMillis()
        if (now - lastReset > 24 * 60 * 60 * 1000) {
            saveDemoAdCount(0)
            pref.edit().putLong("demo_last_reset", now).apply()
        }
    }

    fun clearData() = pref.edit().clear().apply()
}