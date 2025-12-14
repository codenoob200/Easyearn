package com.adview.earn.presentation.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.adview.earn.data.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthViewModel : ViewModel() {
    
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    
    private val _loginStatus = MutableLiveData<Boolean>()
    val loginStatus: LiveData<Boolean> = _loginStatus
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _userType = MutableLiveData<String>()
    val userType: LiveData<String> = _userType
    
    fun loginUser(username: String, password: String) {
        val email = "$username@easyearn.com"
        
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid ?: ""
                    
                    // Check if admin
                    if (email == Constants.ADMIN_EMAIL) {
                        _userType.value = "ADMIN"
                        _loginStatus.value = true
                    } else {
                        checkUserInFirestore(userId, email)
                    }
                } else {
                    _errorMessage.value = task.exception?.message ?: "Login failed"
                }
            }
    }
    
    private fun checkUserInFirestore(userId: String, email: String) {
        db.collection(Constants.COLLECTION_USERS)
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    createNewUser(userId, email)
                } else {
                    val userType = documents.documents[0].getString("userType") ?: "USER"
                    _userType.value = userType
                    _loginStatus.value = true
                }
            }
    }
    
    private fun createNewUser(userId: String, email: String) {
        val username = email.substringBefore("@")
        
        val user = hashMapOf(
            "userId" to userId,
            "username" to username,
            "email" to email,
            "userType" to "USER",
            "currentBalance" to Constants.NEW_USER_BONUS
        )
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .set(user)
            .addOnSuccessListener {
                _userType.value = "USER"
                _loginStatus.value = true
            }
    }
    
    fun logout() {
        auth.signOut()
        _loginStatus.value = false
    }
    
    fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }
}