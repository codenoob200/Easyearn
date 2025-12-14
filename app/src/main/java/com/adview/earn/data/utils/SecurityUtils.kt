package com.adview.earn.data.utils

import android.provider.Settings
import java.security.MessageDigest
import kotlin.random.Random

object SecurityUtils {
    
    // Generate referral code (6 digits)
    fun generateReferralCode(username: String): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val prefix = username.take(3).uppercase()
        val randomNum = Random.nextInt(1000, 9999)
        return "$prefix$randomNum".take(6)
    }
    
    // Simple encryption for demo
    fun simpleEncrypt(text: String): String {
        return text.reversed()
    }
    
    // Get device ID
    fun getDeviceId(): String {
        return Settings.Secure.ANDROID_ID ?: "unknown_device"
    }
    
    // Check if admin email
    fun isAdminEmail(email: String): Boolean {
        return email == Constants.ADMIN_EMAIL
    }
    
    // Convert username to email
    fun usernameToEmail(username: String): String {
        return "$username@easyearn.com"
    }
}