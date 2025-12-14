package com.adview.earn.presentation.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityUserDashboardBinding
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UserDashboardActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityUserDashboardBinding
    private lateinit var prefManager: PrefManager
    private lateinit var db: FirebaseFirestore
    private var userId: String = ""
    private var isDemoMode: Boolean = true
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        db = FirebaseFirestore.getInstance()
        userId = prefManager.getUserId()
        isDemoMode = prefManager.isDemoMode()
        
        setupToolbar()
        setupClickListeners()
        loadUserData()
        updateModeUI()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Temporary menu - পরে R.menu.menu_dashboard আনকমেন্ট করবে
        // menuInflater.inflate(R.menu.menu_dashboard, menu)
        
        // Add logout menu item
        menu.add("Logout").setOnMenuItemClickListener {
            logoutUser()
            true
        }
        
        // Show admin menu only for admin users
        if (prefManager.getUserType() == "ADMIN") {
            menu.add("Admin Panel").setOnMenuItemClickListener {
                startActivity(Intent(this, AdminDashboardActivity::class.java))
                true
            }
        }
        
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle menu item clicks
        when (item.title) {
            "Logout" -> {
                logoutUser()
                return true
            }
            "Admin Panel" -> {
                startActivity(Intent(this, AdminDashboardActivity::class.java))
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }
    
    private fun setupClickListeners() {
        binding.btnWatchAds.setOnClickListener {
            startActivity(Intent(this, WatchAdsActivity::class.java))
        }
        
        binding.btnWithdraw.setOnClickListener {
            if (isDemoMode) {
                Toast.makeText(this, "Switch to Real Mode to withdraw", 
                    Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, WithdrawActivity::class.java))
            }
        }
        
        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        
        binding.btnShareReferral.setOnClickListener {
            shareReferralCode()
        }
        
        binding.btnSwitchMode.setOnClickListener {
            switchMode()
        }
    }
    
    private fun loadUserData() {
        if (userId.isEmpty()) return
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                
                snapshot?.let { doc ->
                    val currentBalance = doc.getDouble("currentBalance") ?: 0.0
                    val demoBalance = doc.getDouble("demoBalance") ?: 0.0
                    val totalEarned = doc.getDouble("totalEarned") ?: 0.0
                    val totalWithdrawn = doc.getDouble("totalWithdrawn") ?: 0.0
                    val referralEarnings = doc.getDouble("referralEarnings") ?: 0.0
                    val todayAdCount = doc.getLong("todayAdCount")?.toInt() ?: 0
                    val referralCode = doc.getString("referralCode") ?: ""
                    
                    updateUI(
                        currentBalance,
                        demoBalance,
                        totalEarned,
                        totalWithdrawn,
                        referralEarnings,
                        todayAdCount,
                        referralCode
                    )
                }
            }
    }
    
    private fun updateUI(
        currentBalance: Double,
        demoBalance: Double,
        totalEarned: Double,
        totalWithdrawn: Double,
        referralEarnings: Double,
        todayAdCount: Int,
        referralCode: String
    ) {
        val balance = if (isDemoMode) demoBalance else currentBalance
        
        binding.tvBalance.text = "৳ %.2f".format(balance)
        binding.tvDemoBalance.text = "Demo: ৳ %.2f".format(demoBalance)
        binding.tvTotalEarned.text = "৳ %.2f".format(totalEarned)
        binding.tvTotalWithdrawn.text = "৳ %.2f".format(totalWithdrawn)
        binding.tvReferralEarnings.text = "৳ %.2f".format(referralEarnings)
        binding.tvTodayAds.text = "$todayAdCount/${Constants.DAILY_AD_LIMIT}"
        binding.tvReferralCode.text = referralCode
        
        // Update today's ad count progress
        val progress = (todayAdCount * 100) / Constants.DAILY_AD_LIMIT
        // You can add a ProgressBar if needed
    }
    
    private fun updateModeUI() {
        if (isDemoMode) {
            binding.tvMode.text = "Demo Mode Active"
            binding.btnSwitchMode.text = "Switch to Real"
            binding.btnWithdraw.isEnabled = false
            binding.btnWithdraw.alpha = 0.5f
        } else {
            binding.tvMode.text = "Real Mode Active"
            binding.btnSwitchMode.text = "Switch to Demo"
            binding.btnWithdraw.isEnabled = true
            binding.btnWithdraw.alpha = 1f
        }
    }
    
    private fun switchMode() {
        isDemoMode = !isDemoMode
        prefManager.saveDemoMode(isDemoMode)
        updateModeUI()
        loadUserData() // Refresh data
        
        val message = if (isDemoMode) 
            "Switched to Demo Mode" 
        else 
            "Switched to Real Mode"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    private fun shareReferralCode() {
        val referralCode = binding.tvReferralCode.text.toString()
        val shareMessage = """
            Join EasyEarn and earn money by watching ads!
            Use my referral code: $referralCode
            Download now: [Play Store Link]
        """.trimIndent()
        
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, shareMessage)
        startActivity(Intent.createChooser(intent, "Share Referral Code"))
    }
    
    private fun logoutUser() {
        prefManager.clearData()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
    
    override fun onResume() {
        super.onResume()
        loadUserData()
    }
}