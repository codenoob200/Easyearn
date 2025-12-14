package com.adview.earn.data.utils

object Constants {
    // Admin Credentials
    const val ADMIN_EMAIL = "admin@easyearn.com"
    
    // User Rates
    const val EARNING_PER_AD = 0.25
    const val DAILY_AD_LIMIT = 10
    const val MIN_WITHDRAW_AMOUNT = 50.0
    
    // Referral
    const val REFERRAL_BONUS = 10.0
    const val NEW_USER_BONUS = 5.0
    
    // Demo Mode
    const val DEMO_EARNING_PER_AD = 1.0
    const val DEMO_DAILY_LIMIT = 10
    
    // Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_TRANSACTIONS = "transactions"
    const val COLLECTION_WITHDRAWALS = "withdrawal_requests"
    const val COLLECTION_CONFIG = "app_config"
    
    // AdMob IDs (Test IDs)
    const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val REWARDED_AD_ID = "ca-app-pub-3940256099942544/5224354917"
    const val INTERSTITIAL_AD_ID = "ca-app-pub-3940256099942544/1033173712"
    
    // Shared Preferences
    const val PREF_NAME = "EasyEarnPrefs"
    const val KEY_IS_LOGGED_IN = "isLoggedIn"
    const val KEY_USER_ID = "userId"
    const val KEY_USER_TYPE = "userType"
    const val KEY_IS_DEMO_MODE = "isDemoMode"
    const val KEY_DEVICE_ID = "deviceId"
}