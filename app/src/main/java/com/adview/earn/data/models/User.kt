package com.adview.earn.data.models

import com.google.firebase.Timestamp
import java.util.Date

data class User(
    val userId: String = "",
    val username: String = "",
    val email: String = "",
    val mobile: String = "",
    val userType: String = "USER",
    val currentBalance: Double = 0.0,
    val demoBalance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val todayAdCount: Int = 0,
    val lastAdWatchTime: Date = Date(),
    val referralCode: String = "",
    val referredBy: String = "",
    val referralEarnings: Double = 0.0,
    val isBanned: Boolean = false,
    val deviceId: String = "",
    val registeredAt: Date = Date(),
    val lastLogin: Date = Date()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "username" to username,
            "email" to email,
            "mobile" to mobile,
            "userType" to userType,
            "currentBalance" to currentBalance,
            "demoBalance" to demoBalance,
            "totalEarned" to totalEarned,
            "totalWithdrawn" to totalWithdrawn,
            "todayAdCount" to todayAdCount,
            "lastAdWatchTime" to Timestamp(lastAdWatchTime),
            "referralCode" to referralCode,
            "referredBy" to referredBy,
            "referralEarnings" to referralEarnings,
            "isBanned" to isBanned,
            "deviceId" to deviceId,
            "registeredAt" to Timestamp(registeredAt),
            "lastLogin" to Timestamp(lastLogin)
        )
    }
}