package com.adview.earn.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.data.utils.SecurityUtils
import com.adview.earn.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp

class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private lateinit var prefManager: PrefManager
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        
        // Check if already logged in
        if (prefManager.isLoggedIn()) {
            if (prefManager.getUserType() == "ADMIN") {
                startActivity(Intent(this, AdminDashboardActivity::class.java))
            } else {
                startActivity(Intent(this, UserDashboardActivity::class.java))
            }
            finish()
        }
        
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            
            if (validateInput(username, password)) {
                loginUser(username, password)
            }
        }
        
        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        
        binding.btnDemo.setOnClickListener {
            // Demo mode login
            prefManager.saveUserType("DEMO")
            prefManager.saveDemoMode(true)
            prefManager.saveLoginStatus(true)
            startActivity(Intent(this, UserDashboardActivity::class.java))
            finish()
        }
    }
    
    private fun validateInput(username: String, password: String): Boolean {
        if (username.isEmpty()) {
            binding.etUsername.error = "Enter username"
            binding.etUsername.requestFocus()
            return false
        }
        if (password.isEmpty()) {
            binding.etPassword.error = "Enter password"
            binding.etPassword.requestFocus()
            return false
        }
        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            binding.etPassword.requestFocus()
            return false
        }
        return true
    }
    
    private fun loginUser(username: String, password: String) {
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = "Logging in..."
        
        val email = SecurityUtils.usernameToEmail(username)
        
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid ?: ""
                    val userEmail = auth.currentUser?.email ?: ""
                    
                    // Check if admin (by email or special admin check)
                    if (isAdminUser(userEmail, username)) {
                        handleAdminLogin(userId)
                    } else {
                        // Normal user - check in Firestore
                        checkUserInFirestore(userId, userEmail, username)
                    }
                } else {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "LOGIN"
                    Toast.makeText(this, "Login failed: ${task.exception?.message}", 
                        Toast.LENGTH_SHORT).show()
                }
            }
    }
    
    private fun isAdminUser(email: String, username: String): Boolean {
        // Check if this is admin user
        return email == Constants.ADMIN_EMAIL || 
               username.lowercase() == "admin" ||
               email.contains("admin@")
    }
    
    private fun handleAdminLogin(userId: String) {
        // Create admin document if not exists
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Admin exists
                    prefManager.saveUserType("ADMIN")
                    prefManager.saveDemoMode(false)
                    prefManager.saveUserId(userId)
                    prefManager.saveLoginStatus(true)
                    
                    startActivity(Intent(this, AdminDashboardActivity::class.java))
                    finish()
                } else {
                    // Create admin document
                    createAdminDocument(userId)
                }
            }
            .addOnFailureListener {
                // Create admin document on failure
                createAdminDocument(userId)
            }
    }
    
    private fun createAdminDocument(userId: String) {
        val adminUser = hashMapOf(
            "userId" to userId,
            "username" to "admin",
            "email" to Constants.ADMIN_EMAIL,
            "userType" to "ADMIN",
            "currentBalance" to 0.0,
            "demoBalance" to 0.0,
            "totalEarned" to 0.0,
            "totalWithdrawn" to 0.0,
            "todayAdCount" to 0,
            "lastAdWatchTime" to Timestamp.now(),
            "referralCode" to "ADMIN",
            "referredBy" to "",
            "referralEarnings" to 0.0,
            "isBanned" to false,
            "deviceId" to SecurityUtils.getDeviceId(),
            "registeredAt" to Timestamp.now(),
            "lastLogin" to Timestamp.now(),
            "emailVerified" to true
        )
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .set(adminUser)
            .addOnSuccessListener {
                prefManager.saveUserType("ADMIN")
                prefManager.saveDemoMode(false)
                prefManager.saveUserId(userId)
                prefManager.saveLoginStatus(true)
                
                startActivity(Intent(this, AdminDashboardActivity::class.java))
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = "LOGIN"
                Toast.makeText(this, "Error creating admin: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun checkUserInFirestore(userId: String, email: String, username: String) {
        // ✅ FIXED: limit(1) যোগ করুন (Rules requirement)
        db.collection(Constants.COLLECTION_USERS)
            .whereEqualTo("userId", userId)
            .limit(1)  // IMPORTANT: Rules require limit == 1
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty && querySnapshot.documents.isNotEmpty()) {
                    // User exists in Firestore
                    val document = querySnapshot.documents[0]
                    val userType = document.getString("userType") ?: "USER"
                    
                    // Check if user is banned
                    val isBanned = document.getBoolean("isBanned") ?: false
                    if (isBanned) {
                        binding.btnLogin.isEnabled = true
                        binding.btnLogin.text = "LOGIN"
                        Toast.makeText(this, "Your account is banned", Toast.LENGTH_SHORT).show()
                        auth.signOut()
                        return@addOnSuccessListener
                    }
                    
                    // Update last login time
                    db.collection(Constants.COLLECTION_USERS)
                        .document(userId)
                        .update("lastLogin", Timestamp.now())
                    
                    // Save to preferences
                    prefManager.saveUserType(userType)
                    prefManager.saveDemoMode(false)
                    prefManager.saveUserId(userId)
                    prefManager.saveLoginStatus(true)
                    
                    // Save additional user info if needed
                    val savedUsername = document.getString("username") ?: username
                    val balance = document.getDouble("currentBalance") ?: 0.0
                    // prefManager.saveUsername(savedUsername)
                    // prefManager.saveBalance(balance)
                    
                    // Go to dashboard
                    startActivity(Intent(this, UserDashboardActivity::class.java))
                    finish()
                    
                } else {
                    // User not found in Firestore - create new document
                    createUserDocument(userId, email, username)
                }
            }
            .addOnFailureListener { e ->
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = "LOGIN"
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun createUserDocument(userId: String, email: String, username: String) {
        val deviceId = SecurityUtils.getDeviceId()
        val referralCode = SecurityUtils.generateReferralCode(username)
        
        val user = hashMapOf(
            "userId" to userId,
            "username" to username,
            "email" to email,
            "userType" to "USER",
            "currentBalance" to Constants.NEW_USER_BONUS,
            "demoBalance" to 0.0,
            "totalEarned" to Constants.NEW_USER_BONUS,
            "totalWithdrawn" to 0.0,
            "todayAdCount" to 0,
            "lastAdWatchTime" to Timestamp.now(),
            "referralCode" to referralCode,
            "referredBy" to "",
            "referralEarnings" to 0.0,
            "isBanned" to false,
            "deviceId" to deviceId,
            "registeredAt" to Timestamp.now(),
            "lastLogin" to Timestamp.now(),
            "emailVerified" to false
        )
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .set(user)
            .addOnSuccessListener {
                prefManager.saveUserType("USER")
                prefManager.saveDemoMode(false)
                prefManager.saveUserId(userId)
                prefManager.saveLoginStatus(true)
                
                Toast.makeText(this, "Welcome! You got ${Constants.NEW_USER_BONUS}৳ bonus", 
                    Toast.LENGTH_SHORT).show()
                
                startActivity(Intent(this, UserDashboardActivity::class.java))
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = "LOGIN"
                Toast.makeText(this, "Error creating user: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    override fun onBackPressed() {
        // Exit app on back press from login
        finishAffinity()
    }
}