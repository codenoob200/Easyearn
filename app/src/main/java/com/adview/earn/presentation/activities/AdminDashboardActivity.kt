package com.adview.earn.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityAdminDashboardBinding
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAdminDashboardBinding
    private lateinit var prefManager: PrefManager
    private lateinit var db: FirebaseFirestore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        db = FirebaseFirestore.getInstance()
        
        // Check if admin
        if (prefManager.getUserType() != "ADMIN") {
            Toast.makeText(this, "Admin access required", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        setupToolbar()
        setupClickListeners()
        loadDashboardStats()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)
        supportActionBar?.title = "Admin Dashboard"
    }
    
    private fun setupClickListeners() {
        binding.cardUsers.setOnClickListener {
            startActivity(Intent(this, UserListActivity::class.java))
        }
        
        binding.cardWithdrawals.setOnClickListener {
            startActivity(Intent(this, WithdrawRequestsActivity::class.java))
        }
        
        binding.cardSettings.setOnClickListener {
            Toast.makeText(this, "Settings coming soon", Toast.LENGTH_SHORT).show()
        }
        
        binding.cardAnalytics.setOnClickListener {
            Toast.makeText(this, "Analytics coming soon", Toast.LENGTH_SHORT).show()
        }
        
        binding.btnLogout.setOnClickListener {
            logoutAdmin()
        }
        
        binding.btnSwitchToUser.setOnClickListener {
            switchToUserView()
        }
    }
    
    private fun loadDashboardStats() {
        // Load total users count
        db.collection(Constants.COLLECTION_USERS)
            .get()
            .addOnSuccessListener { documents ->
                val totalUsers = documents.size()
                binding.tvTotalUsers.text = totalUsers.toString()
                
                // Count active users (not banned)
                val activeUsers = documents.count { 
                    !(it.getBoolean("isBanned") ?: false) 
                }
                binding.tvActiveUsers.text = activeUsers.toString()
            }
        
        // Load pending withdrawal requests
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .whereEqualTo("status", "PENDING")
            .get()
            .addOnSuccessListener { documents ->
                val pendingRequests = documents.size()
                binding.tvPendingWithdrawals.text = pendingRequests.toString()
            }
        
        // Load today's total ad views
        val today = com.google.firebase.Timestamp.now()
        db.collection(Constants.COLLECTION_USERS)
            .get()
            .addOnSuccessListener { documents ->
                var totalAdsToday = 0
                for (document in documents) {
                    totalAdsToday += document.getLong("todayAdCount")?.toInt() ?: 0
                }
                binding.tvTotalAdsToday.text = totalAdsToday.toString()
            }
    }
    
    private fun logoutAdmin() {
        prefManager.clearData()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
    
    private fun switchToUserView() {
        prefManager.saveUserType("USER")
        startActivity(Intent(this, UserDashboardActivity::class.java))
        finish()
    }
}