package com.adview.earn.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityProfileBinding
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityProfileBinding
    private lateinit var prefManager: PrefManager
    private lateinit var db: FirebaseFirestore
    private var userId: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        db = FirebaseFirestore.getInstance()
        userId = prefManager.getUserId()
        
        setupToolbar()
        loadUserProfile()
        setupClickListeners()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Profile"
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    private fun loadUserProfile() {
        if (userId.isEmpty()) return
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                val username = document.getString("username") ?: ""
                val email = document.getString("email") ?: ""
                val mobile = document.getString("mobile") ?: "Not provided"
                val referralCode = document.getString("referralCode") ?: ""
                val userType = document.getString("userType") ?: "USER"
                val registeredAt = document.getTimestamp("registeredAt")?.toDate()
                
                binding.tvUsername.text = username
                binding.tvEmail.text = email
                binding.tvMobile.text = mobile
                binding.tvReferralCode.text = referralCode
                binding.tvUserType.text = userType
                
                registeredAt?.let {
                    val dateFormat = android.text.format.DateFormat.getDateFormat(this)
                    binding.tvJoinedDate.text = dateFormat.format(it)
                }
            }
    }
    
    private fun setupClickListeners() {
        binding.btnEditProfile.setOnClickListener {
            Toast.makeText(this, "Edit profile feature coming soon", 
                Toast.LENGTH_SHORT).show()
        }
        
        binding.btnChangePassword.setOnClickListener {
            Toast.makeText(this, "Change password feature coming soon", 
                Toast.LENGTH_SHORT).show()
        }
        
        binding.btnLogout.setOnClickListener {
            logoutUser()
        }
        
        binding.btnShareProfile.setOnClickListener {
            shareProfile()
        }
    }
    
    private fun shareProfile() {
        val shareMessage = """
            Check out my EasyEarn profile!
            I'm earning money by watching ads.
            Join me using code: ${binding.tvReferralCode.text}
        """.trimIndent()
        
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, shareMessage)
        startActivity(Intent.createChooser(intent, "Share Profile"))
    }
    
    private fun logoutUser() {
        prefManager.clearData()
        startActivity(Intent(this, LoginActivity::class.java))
        finishAffinity()
    }
}