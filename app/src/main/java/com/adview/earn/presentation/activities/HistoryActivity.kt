package com.adview.earn.presentation.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityHistoryBinding
import com.adview.earn.presentation.adapters.TransactionAdapter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class HistoryActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHistoryBinding
    private lateinit var prefManager: PrefManager
    private lateinit var db: FirebaseFirestore
    private lateinit var transactionAdapter: TransactionAdapter
    private var userId: String = ""
    private val transactionList = mutableListOf<Map<String, Any>>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        db = FirebaseFirestore.getInstance()
        userId = prefManager.getUserId()
        
        setupToolbar()
        setupRecyclerView()
        loadTransactions()
        setupFilterButtons()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Transaction History"
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter(transactionList)
        binding.recyclerViewTransactions.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewTransactions.adapter = transactionAdapter
    }
    
    private fun loadTransactions() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        // Load real transactions
        db.collection(Constants.COLLECTION_TRANSACTIONS)
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                transactionList.clear()
                
                for (document in documents) {
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    transactionList.add(data)
                }
                
                // Load demo transactions if in demo mode
                if (prefManager.isDemoMode()) {
                    loadDemoTransactions()
                } else {
                    updateUI()
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.tvEmpty.visibility = android.view.View.VISIBLE
            }
    }
    
    private fun loadDemoTransactions() {
        db.collection("demo_transactions")
            .whereEqualTo("userId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    transactionList.add(data)
                }
                
                // Sort by timestamp
                transactionList.sortByDescending { 
                    (it["timestamp"] as? com.google.firebase.Timestamp)?.seconds ?: 0 
                }
                
                updateUI()
            }
            .addOnFailureListener { 
                updateUI()
            }
    }
    
    private fun updateUI() {
        transactionAdapter.updateList(transactionList)
        binding.progressBar.visibility = android.view.View.GONE
        
        if (transactionList.isEmpty()) {
            binding.tvEmpty.visibility = android.view.View.VISIBLE
        } else {
            binding.tvEmpty.visibility = android.view.View.GONE
        }
    }
    
    private fun setupFilterButtons() {
        binding.btnAll.setOnClickListener {
            updateTransactionList(transactionList)
            setActiveFilter(binding.btnAll)
        }
        
        binding.btnEarnings.setOnClickListener {
            val filtered = transactionList.filter { 
                val type = it["type"] as? String ?: ""
                type == "EARN" || type == "DEMO_EARN" || type == "REFERRAL" || type == "BONUS"
            }
            updateTransactionList(filtered)
            setActiveFilter(binding.btnEarnings)
        }
        
        binding.btnWithdrawals.setOnClickListener {
            val filtered = transactionList.filter { 
                val type = it["type"] as? String ?: ""
                type == "WITHDRAW"
            }
            updateTransactionList(filtered)
            setActiveFilter(binding.btnWithdrawals)
        }
    }
    
    private fun updateTransactionList(list: List<Map<String, Any>>) {
        transactionAdapter.updateList(list)
        
        if (list.isEmpty()) {
            binding.tvEmpty.visibility = android.view.View.VISIBLE
            binding.tvEmpty.text = "No transactions found"
        } else {
            binding.tvEmpty.visibility = android.view.View.GONE
        }
    }
    
    private fun setActiveFilter(activeButton: android.widget.Button) {
        val buttons = listOf(binding.btnAll, binding.btnEarnings, binding.btnWithdrawals)
        
        buttons.forEach { button ->
            if (button == activeButton) {
                // Temporary colors - পরে R.colors ব্যবহার করবে
                button.setBackgroundColor(getColor(android.R.color.holo_green_dark))
                button.setTextColor(getColor(android.R.color.white))
            } else {
                button.setBackgroundColor(getColor(android.R.color.darker_gray))
                button.setTextColor(getColor(android.R.color.white))
            }
        }
    }
}