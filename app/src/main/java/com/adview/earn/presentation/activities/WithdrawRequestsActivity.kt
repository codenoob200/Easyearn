package com.adview.earn.presentation.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.adview.earn.data.utils.Constants
import com.adview.earn.databinding.ActivityWithdrawRequestsBinding
import com.adview.earn.databinding.DialogApproveWithdrawalBinding
import com.adview.earn.presentation.adapters.WithdrawalAdapter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class WithdrawRequestsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityWithdrawRequestsBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var withdrawalAdapter: WithdrawalAdapter
    private val withdrawalList = mutableListOf<Map<String, Any>>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWithdrawRequestsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        db = FirebaseFirestore.getInstance()
        
        setupToolbar()
        setupRecyclerView()
        setupTabLayout()
        loadWithdrawalRequests("PENDING")
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Withdrawal Requests"
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    private fun setupRecyclerView() {
        withdrawalAdapter = WithdrawalAdapter(withdrawalList) { withdrawal ->
            showWithdrawalDetailsDialog(withdrawal)
        }
        
        binding.recyclerViewWithdrawals.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewWithdrawals.adapter = withdrawalAdapter
    }
    
    private fun setupTabLayout() {
        binding.tabLayout.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> loadWithdrawalRequests("PENDING")
                    1 -> loadWithdrawalRequests("APPROVED")
                    2 -> loadWithdrawalRequests("PAID")
                    3 -> loadWithdrawalRequests("REJECTED")
                }
            }
            
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
        })
    }
    
    private fun loadWithdrawalRequests(status: String) {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .whereEqualTo("status", status)
            .orderBy("requestedAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener { documents ->
                withdrawalList.clear()
                
                for (document in documents) {
                    val data = document.data.toMutableMap()
                    data["id"] = document.id
                    withdrawalList.add(data)
                }
                
                withdrawalAdapter.updateList(withdrawalList)
                binding.progressBar.visibility = android.view.View.GONE
                
                if (withdrawalList.isEmpty()) {
                    binding.tvEmpty.visibility = android.view.View.VISIBLE
                    binding.tvEmpty.text = "No $status withdrawal requests"
                } else {
                    binding.tvEmpty.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.tvEmpty.visibility = android.view.View.VISIBLE
                Toast.makeText(this, "Error loading requests: ${e.message}", 
                    Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showWithdrawalDetailsDialog(withdrawal: Map<String, Any>) {
        val dialogBinding = DialogApproveWithdrawalBinding.inflate(layoutInflater)
        
        val userName = withdrawal["userName"] as? String ?: ""
        val userMobile = withdrawal["userMobile"] as? String ?: ""
        val amount = withdrawal["amount"] as? Double ?: 0.0
        val paymentMethod = withdrawal["paymentMethod"] as? String ?: ""
        val status = withdrawal["status"] as? String ?: "PENDING"
        val requestedAt = withdrawal["requestedAt"] as? com.google.firebase.Timestamp
        val requestId = withdrawal["id"] as? String ?: ""
        val userId = withdrawal["userId"] as? String ?: ""
        
        // Set withdrawal details
        dialogBinding.tvUserName.text = "Name: $userName"
        dialogBinding.tvMobile.text = "Mobile: $userMobile"
        dialogBinding.tvAmount.text = "Amount: ৳ $amount"
        dialogBinding.tvPaymentMethod.text = "Method: $paymentMethod"
        dialogBinding.tvStatus.text = "Status: $status"
        
        // Format date
        requestedAt?.let {
            val date = it.toDate()
            val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            dialogBinding.tvRequestDate.text = "Requested: ${dateFormat.format(date)}"
        }
        
        // Set button visibility based on status
        when (status) {
            "PENDING" -> {
                dialogBinding.btnApprove.visibility = android.view.View.VISIBLE
                dialogBinding.btnReject.visibility = android.view.View.VISIBLE
                dialogBinding.btnMarkPaid.visibility = android.view.View.GONE
            }
            "APPROVED" -> {
                dialogBinding.btnApprove.visibility = android.view.View.GONE
                dialogBinding.btnReject.visibility = android.view.View.VISIBLE
                dialogBinding.btnMarkPaid.visibility = android.view.View.VISIBLE
            }
            else -> {
                dialogBinding.btnApprove.visibility = android.view.View.GONE
                dialogBinding.btnReject.visibility = android.view.View.GONE
                dialogBinding.btnMarkPaid.visibility = android.view.View.GONE
            }
        }
        
        val dialog = AlertDialog.Builder(this)
            .setTitle("Withdrawal Details")
            .setView(dialogBinding.root)
            .setPositiveButton("Close", null)
            .show()
        
        // Button click listeners
        dialogBinding.btnApprove.setOnClickListener {
            approveWithdrawal(requestId, userId, userName, amount, dialog)
        }
        
        dialogBinding.btnReject.setOnClickListener {
            rejectWithdrawal(requestId, userId, amount, dialog)
        }
        
        dialogBinding.btnMarkPaid.setOnClickListener {
            markAsPaid(requestId, dialog)
        }
    }
    
    private fun approveWithdrawal(
        requestId: String, 
        userId: String, 
        userName: String,
        amount: Double,
        dialog: AlertDialog
    ) {
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .document(requestId)
            .update("status", "APPROVED")
            .addOnSuccessListener {
                Toast.makeText(this, "Withdrawal approved", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadWithdrawalRequests("PENDING")
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun rejectWithdrawal(
        requestId: String, 
        userId: String, 
        amount: Double,
        dialog: AlertDialog
    ) {
        // Return amount to user balance
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update(
                "currentBalance", com.google.firebase.firestore.FieldValue.increment(amount),
                "totalWithdrawn", com.google.firebase.firestore.FieldValue.increment(-amount)
            )
            .addOnSuccessListener {
                // Update withdrawal status
                db.collection(Constants.COLLECTION_WITHDRAWALS)
                    .document(requestId)
                    .update("status", "REJECTED")
                    .addOnSuccessListener {
                        Toast.makeText(this, "Withdrawal rejected, amount returned", 
                            Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        loadWithdrawalRequests("PENDING")
                    }
            }
    }
    
    private fun markAsPaid(requestId: String, dialog: AlertDialog) {
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .document(requestId)
            .update(
                "status", "PAID",
                "processedAt", com.google.firebase.Timestamp.now()
            )
            .addOnSuccessListener {
                Toast.makeText(this, "Marked as paid", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                loadWithdrawalRequests("APPROVED")
            }
    }
}