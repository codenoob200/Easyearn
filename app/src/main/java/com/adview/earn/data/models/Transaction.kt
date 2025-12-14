package com.adview.earn.data.models

import com.google.firebase.Timestamp
import java.util.Date

data class Transaction(
    val transactionId: String = "",
    val userId: String = "",
    val type: String = "", // "EARN", "WITHDRAW", "BONUS", "REFERRAL"
    val amount: Double = 0.0,
    val description: String = "",
    val adType: String = "", // "rewarded", "interstitial"
    val timestamp: Date = Date()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "transactionId" to transactionId,
            "userId" to userId,
            "type" to type,
            "amount" to amount,
            "description" to description,
            "adType" to adType,
            "timestamp" to Timestamp(timestamp)
        )
    }
}