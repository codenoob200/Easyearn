package com.adview.earn.presentation.activities

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityWatchAdsBinding
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class WatchAdsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWatchAdsBinding
    private lateinit var prefManager: PrefManager
    private var rewardedAd: RewardedAd? = null
    private var userId = ""
    private var isDemoMode = true
    private var todayAdCount = 0
    private var canWatchAd = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWatchAdsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefManager = PrefManager(this)
        userId = prefManager.getUserId()
        isDemoMode = prefManager.isDemoMode()

        // এই লাইনটা না থাকলে কখনো এড আসবে না
        MobileAds.initialize(this) {}

        if (isDemoMode) prefManager.resetDemoAdCountIfNewDay()

        setupUI()
        loadAdCount()
        loadRewardedAd()                // এড লোড শুরু
        setupClickListeners()
    }

    private fun setupUI() {
        val earn = if (isDemoMode) Constants.DEMO_EARNING_PER_AD else Constants.EARNING_PER_AD
        binding.tvEarningRate.text = "Earning per ad: Tk. $earn"
        binding.tvDailyLimit.text = "Daily Limit: " + Constants.DAILY_AD_LIMIT + " ads"

        if (isDemoMode) {
            binding.tvModeIndicator.text = "DEMO MODE"
            binding.tvModeIndicator.setTextColor(getColor(android.R.color.holo_orange_dark))
        } else {
            binding.tvModeIndicator.text = "REAL MODE"
            binding.tvModeIndicator.setTextColor(getColor(android.R.color.holo_green_dark))
        }
    }

    private fun loadAdCount() {
        todayAdCount = if (isDemoMode) prefManager.getDemoAdCount() else 0
        updateUI()
    }

    private fun updateUI() {
        binding.tvAdsWatched.text = "Ads Watched: $todayAdCount/" + Constants.DAILY_AD_LIMIT
        binding.progressBar.max = Constants.DAILY_AD_LIMIT
        binding.progressBar.progress = todayAdCount

        if (todayAdCount >= Constants.DAILY_AD_LIMIT) {
            binding.btnWatchAd.isEnabled = false
            binding.btnWatchAd.text = "Daily Limit Reached"
            binding.tvStatus.text = "Come back tomorrow!"
        } else {
            binding.btnWatchAd.isEnabled = canWatchAd
            binding.btnWatchAd.text = if (rewardedAd != null) "Watch Ad & Earn" else "Loading Ad..."
            binding.tvStatus.text = if (rewardedAd != null) "Ready to earn!" else "Loading ad..."
        }
    }

    private fun loadRewardedAd() {
        val adRequest = AdRequest.Builder().build()

        RewardedAd.load(
            this,
            "ca-app-pub-3940256099942544/5224354917", // টেস্ট Rewarded Ad Unit ID
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    updateUI()
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            rewardedAd = null
                            loadRewardedAd()
                        }
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    updateUI()
                    binding.tvStatus.text = "Ad failed. Tap to retry."
                }
            }
        )
    }

    private fun setupClickListeners() {
        binding.btnWatchAd.setOnClickListener {
            if (todayAdCount >= Constants.DAILY_AD_LIMIT) {
                Toast.makeText(this, "Daily limit reached!", Toast.LENGTH_SHORT).show()
            } else if (rewardedAd == null) {
                Toast.makeText(this, "Ad not ready yet...", Toast.LENGTH_SHORT).show()
                loadRewardedAd()
            } else if (canWatchAd) {
                showRewardedAd()
            } else {
                Toast.makeText(this, "Wait 30 seconds...", Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun showRewardedAd() {
        canWatchAd = false
        binding.btnWatchAd.isEnabled = false

        rewardedAd?.show(this, OnUserEarnedRewardListener {
            val earning = if (isDemoMode) Constants.DEMO_EARNING_PER_AD else Constants.EARNING_PER_AD

            if (isDemoMode) {
                val bal = prefManager.getDemoBalance()
                prefManager.saveDemoBalance(bal + earning)
                prefManager.saveDemoAdCount(todayAdCount + 1)
            }

            todayAdCount++
            updateUI()
            binding.tvStatus.text = "Congratulations! +Tk. $earning"
            Toast.makeText(this, "You earned Tk. $earning", Toast.LENGTH_LONG).show()

            Handler(Looper.getMainLooper()).postDelayed({
                canWatchAd = true
                updateUI()
            }, 30000)
        })
    }

    override fun onResume() {
        super.onResume()
        loadAdCount()
    }
}