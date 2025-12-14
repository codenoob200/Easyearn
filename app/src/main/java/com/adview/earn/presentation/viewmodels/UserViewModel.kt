package com.adview.earn.presentation.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.adview.earn.data.models.User
import com.adview.earn.data.utils.Constants
import com.google.firebase.firestore.FirebaseFirestore

class UserViewModel : ViewModel() {
    
    private val db = FirebaseFirestore.getInstance()
    
    private val _userData = MutableLiveData<User?>()
    val userData: LiveData<User?> = _userData
    
    private val _transactions = MutableLiveData<List<Map<String, Any>>>()
    val transactions: LiveData<List<Map<String, Any>>> = _transactions
    
    private val _withdrawalRequests = MutableLiveData<List<Map<String, Any>>>()
    val withdrawalRequests: LiveData<List<Map<String, Any>>> = _withdrawalRequests
    
    private val _balanceUpdated = MutableLiveData<Boolean>()
    val balanceUpdated: LiveData<Boolean> = _balanceUpdated
    
    fun loadUserData(userId: String) {
        if (userId.isEmpty()) return
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                
                val user = snapshot.toObject(User::class.java)
                _userData.value = user
            }
    }
    
    fun loadTransactions(userId: String) {
        db.collection(Constants.COLLECTION_TRANSACTIONS)
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                
                val transactionList = mutableListOf<Map<String, Any>>()
                snapshots?.forEach { document ->
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    transactionList.add(data)
                }
                
                _transactions.value = transactionList
            }
    }
    
    fun loadWithdrawalRequests(userId: String) {
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .whereEqualTo("userId", userId)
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
    
    fun updateBalance(userId: String, amount: Double, isDemo: Boolean = false) {
        val field = if (isDemo) "demoBalance" else "currentBalance"
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update(field, com.google.firebase.firestore.FieldValue.increment(amount))
            .addOnSuccessListener {
                _balanceUpdated.value = true
                
                // Create transaction record
                if (!isDemo) {
                    createTransactionRecord(userId, amount, "EARN", "Ad watch reward")
                }
            }
    }
    
    private fun createTransactionRecord(
        userId: String,
        amount: Double,
        type: String,
        description: String
    ) {
        val transaction = hashMapOf(
            "userId" to userId,
            "type" to type,
            "amount" to amount,
            "description" to description,
            "timestamp" to com.google.firebase.Timestamp.now()
        )
        
        db.collection(Constants.COLLECTION_TRANSACTIONS)
            .add(transaction)
    }
    
    fun submitWithdrawalRequest(
        userId: String,
        userName: String,
        userMobile: String,
        amount: Double,
        paymentMethod: String
    ) {
        val requestId = System.currentTimeMillis().toString()
        
        val request = hashMapOf(
            "requestId" to requestId,
            "userId" to userId,
            "userName" to userName,
            "userMobile" to userMobile,
            "amount" to amount,
            "status" to "PENDING",
            "paymentMethod" to paymentMethod,
            "requestedAt" to com.google.firebase.Timestamp.now()
        )
        
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .document(requestId)
            .set(request)
    }
}