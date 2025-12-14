package com.adview.earn.presentation.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.adview.earn.data.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore

class AdminViewModel : ViewModel() {
    
    private val db = FirebaseFirestore.getInstance()
    
    private val _users = MutableLiveData<List<Map<String, Any>>>()
    val users: LiveData<List<Map<String, Any>>> = _users
    
    private val _withdrawalRequests = MutableLiveData<List<Map<String, Any>>>()
    val withdrawalRequests: LiveData<List<Map<String, Any>>> = _withdrawalRequests
    
    private val _stats = MutableLiveData<Map<String, Any>>()
    val stats: LiveData<Map<String, Any>> = _stats
    
    private val _actionResult = MutableLiveData<Pair<Boolean, String>>()
    val actionResult: LiveData<Pair<Boolean, String>> = _actionResult
    
    fun loadAllUsers() {
        db.collection(Constants.COLLECTION_USERS)
            .orderBy("registeredAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                
                val userList = mutableListOf<Map<String, Any>>()
                snapshots?.forEach { document ->
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    userList.add(data)
                }
                
                _users.value = userList
            }
    }
    
    fun loadWithdrawalRequests(status: String = "PENDING") {
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .whereEqualTo("status", status)
            .orderBy("requestedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                
                val requestList = mutableListOf<Map<String, Any>>()
                snapshots?.forEach { document ->
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    requestList.add(data)
                }
                
                _withdrawalRequests.value = requestList
            }
    }
    
    fun loadDashboardStats() {
        // Total users
        db.collection(Constants.COLLECTION_USERS)
            .get()
            .addOnSuccessListener { usersSnapshot ->
                val totalUsers = usersSnapshot.size()
                
                // Active users (not banned)
                val activeUsers = usersSnapshot.count { 
                    !(it.getBoolean("isBanned") ?: false) 
                }
                
                // Today's ads count
                var totalAdsToday = 0
                usersSnapshot.forEach { userDoc ->
                    totalAdsToday += userDoc.getLong("todayAdCount")?.toInt() ?: 0
                }
                
                // Pending withdrawals
                db.collection(Constants.COLLECTION_WITHDRAWALS)
                    .whereEqualTo("status", "PENDING")
                    .get()
                    .addOnSuccessListener { withdrawalsSnapshot ->
                        val pendingWithdrawals = withdrawalsSnapshot.size()
                        
                        val statsMap = hashMapOf<String, Any>(
                            "totalUsers" to totalUsers,
                            "activeUsers" to activeUsers,
                            "totalAdsToday" to totalAdsToday,
                            "pendingWithdrawals" to pendingWithdrawals
                        )
                        
                        _stats.value = statsMap
                    }
            }
    }
    
    fun updateUserBalance(userId: String, newBalance: Double, newDemoBalance: Double) {
        val updates = hashMapOf<String, Any>(
            "currentBalance" to newBalance,
            "demoBalance" to newDemoBalance
        )
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update(updates)
            .addOnSuccessListener {
                _actionResult.value = Pair(true, "User balance updated successfully")
            }
            .addOnFailureListener { e ->
                _actionResult.value = Pair(false, "Error: ${e.message}")
            }
    }
    
    fun toggleUserBan(userId: String, currentStatus: Boolean) {
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update("isBanned", !currentStatus)
            .addOnSuccessListener {
                val action = if (!currentStatus) "banned" else "unbanned"
                _actionResult.value = Pair(true, "User $action successfully")
            }
    }
    
    fun processWithdrawal(requestId: String, action: String, adminNotes: String = "") {
        val updates = hashMapOf<String, Any>(
            "status" to action,
            "adminNotes" to adminNotes
        )
        
        if (action == "PAID") {
            updates["processedAt"] = com.google.firebase.Timestamp.now()
        }
        
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .document(requestId)
            .update(updates)
            .addOnSuccessListener {
                _actionResult.value = Pair(true, "Withdrawal $action successfully")
            }
    }
}