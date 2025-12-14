package com.adview.earn.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.data.utils.SecurityUtils
import com.adview.earn.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var prefManager: PrefManager
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefManager = PrefManager(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()
            val mobile = binding.etMobile.text.toString().trim()
            val referralCode = binding.etReferralCode.text.toString().trim().uppercase()

            if (validateInput(username, password, confirmPassword)) {
                registerUser(username, password, mobile, referralCode)
            }
        }

        binding.tvLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun validateInput(
        username: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        if (username.isEmpty()) {
            binding.etUsername.error = "Enter username"
            return false
        }
        if (username.length < 3) {
            binding.etUsername.error = "Username must be at least 3 characters"
            return false
        }
        if (password.isEmpty()) {
            binding.etPassword.error = "Enter password"
            return false
        }
        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            return false
        }
        if (password != confirmPassword) {
            binding.etConfirmPassword.error = "Passwords do not match"
            return false
        }
        return true
    }

    // ---------------------------
    // Username Check + Registration
    // ---------------------------

    private fun registerUser(
        username: String,
        password: String,
        mobile: String,
        referralCode: String
    ) {
        val email = SecurityUtils.usernameToEmail(username)

        // LIMIT MUST BE USED (Firestore rules requirement)
        db.collection(Constants.COLLECTION_USERS)
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (querySnapshot.isEmpty) {
                    createFirebaseUser(email, password, username, mobile, referralCode)
                } else {
                    binding.etUsername.error = "Username already taken"
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error checking username: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun createFirebaseUser(
        email: String,
        password: String,
        username: String,
        mobile: String,
        referralCode: String
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid ?: return@addOnCompleteListener
                    createUserDocument(userId, username, email, mobile, referralCode)
                } else {
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun createUserDocument(
        userId: String,
        username: String,
        email: String,
        mobile: String,
        referralCode: String
    ) {
        val deviceId = SecurityUtils.getDeviceId()
        val userReferralCode = SecurityUtils.generateReferralCode(username)

        val user = hashMapOf(
            "userId" to userId,
            "username" to username,
            "email" to email,
            "mobile" to mobile,
            "userType" to "USER",
            "currentBalance" to Constants.NEW_USER_BONUS,
            "demoBalance" to 0.0,
            "totalEarned" to Constants.NEW_USER_BONUS,
            "totalWithdrawn" to 0.0,
            "todayAdCount" to 0,
            "lastAdWatchTime" to Timestamp.now(),
            "referralCode" to userReferralCode,
            "referredBy" to "",
            "referralEarnings" to 0.0,
            "isBanned" to false,
            "deviceId" to deviceId,
            "registeredAt" to Timestamp.now(),
            "lastLogin" to Timestamp.now()
        )

        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .set(user)
            .addOnSuccessListener {
                if (referralCode.isNotEmpty()) {
                    processReferralBonus(referralCode, userId, username)
                } else {
                    completeRegistration(userId)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error saving user: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ---------------------------
    // Referral Bonus
    // ---------------------------

    private fun processReferralBonus(
        referralCode: String,
        newUserId: String,
        newUsername: String
    ) {
        db.collection(Constants.COLLECTION_USERS)
            .whereEqualTo("referralCode", referralCode)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val referrerDoc = querySnapshot.documents[0]
                    val referrerId = referrerDoc.id

                    // Save who referred new user
                    db.collection(Constants.COLLECTION_USERS)
                        .document(newUserId)
                        .update("referredBy", referrerId)

                    // Add bonus to referrer
                    val bonus = Constants.REFERRAL_BONUS.toLong()

                    db.collection(Constants.COLLECTION_USERS)
                        .document(referrerId)
                        .update(
                            "currentBalance", FieldValue.increment(bonus),
                            "referralEarnings", FieldValue.increment(bonus)
                        )

                    // Save transaction
                    val transaction = hashMapOf(
                        "userId" to referrerId,
                        "type" to "REFERRAL",
                        "amount" to bonus,
                        "description" to "Referral bonus for $newUsername",
                        "timestamp" to Timestamp.now()
                    )

                    db.collection(Constants.COLLECTION_TRANSACTIONS).add(transaction)
                }

                completeRegistration(newUserId)
            }
            .addOnFailureListener {
                completeRegistration(newUserId)
            }
    }

    // ---------------------------
    // Final Step (Save login + Open Dashboard)
    // ---------------------------

    private fun completeRegistration(userId: String) {
        prefManager.saveUserType("USER")
        prefManager.saveDemoMode(false)
        prefManager.saveUserId(userId)
        prefManager.saveLoginStatus(true)

        Toast.makeText(
            this,
            "Registration successful! You got ${Constants.NEW_USER_BONUS}৳ bonus",
            Toast.LENGTH_LONG
        ).show()

        startActivity(Intent(this, UserDashboardActivity::class.java))
        finish()
    }
}