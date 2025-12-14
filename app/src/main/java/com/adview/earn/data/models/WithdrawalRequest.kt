package com.adview.earn.data.models

import com.google.firebase.Timestamp
import java.util.Date

data class WithdrawalRequest(
    val requestId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userMobile: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED", "PAID"
    val requestedAt: Date = Date(),
    val processedAt: Date? = null,
    val adminNotes: String = "",
    val paymentMethod: String = "" // "bKash", "Nagad", "Rocket"
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "requestId" to requestId,
            "userId" to userId,
            "userName" to userName,
            "userMobile" to userMobile,
            "amount" to amount,
            "status" to status,
            "requestedAt" to Timestamp(requestedAt),
            "processedAt" to (processedAt?.let { Timestamp(it) } ?: ""),
            "adminNotes" to adminNotes,
            "paymentMethod" to paymentMethod
        )
    }
}