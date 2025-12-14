package com.adview.earn.presentation.activities

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.adview.earn.data.utils.Constants
import com.adview.earn.data.utils.PrefManager
import com.adview.earn.databinding.ActivityWithdrawBinding
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

class WithdrawActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityWithdrawBinding
    private lateinit var prefManager: PrefManager
    private lateinit var db: FirebaseFirestore
    private var userId: String = ""
    private var currentBalance: Double = 0.0
    private val paymentMethods = arrayOf("bKash", "Nagad", "Rocket")
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWithdrawBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        prefManager = PrefManager(this)
        db = FirebaseFirestore.getInstance()
        userId = prefManager.getUserId()
        
        setupToolbar()
        setupPaymentMethods()
        loadUserBalance()
        setupClickListeners()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Withdraw Money"
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    private fun setupPaymentMethods() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            paymentMethods
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPaymentMethod.adapter = adapter
    }
    
    private fun loadUserBalance() {
        if (userId.isEmpty()) return
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                currentBalance = document.getDouble("currentBalance") ?: 0.0
                binding.tvCurrentBalance.text = "Current Balance: ৳ %.2f".format(currentBalance)
                binding.tvMinWithdraw.text = "Minimum: ৳ ${Constants.MIN_WITHDRAW_AMOUNT}"
            }
    }
    
    private fun setupClickListeners() {
        binding.btnWithdrawNow.setOnClickListener {
            processWithdrawal()
        }
        
        // Quick amount buttons
        binding.btnAmount50.setOnClickListener {
            binding.etAmount.setText("50")
        }
        
        binding.btnAmount100.setOnClickListener {
            binding.etAmount.setText("100")
        }
        
        binding.btnAmount200.setOnClickListener {
            binding.etAmount.setText("200")
        }
        
        binding.btnMaxAmount.setOnClickListener {
            binding.etAmount.setText(currentBalance.toString())
        }
    }
    
    private fun processWithdrawal() {
        val amountStr = binding.etAmount.text.toString().trim()
        val mobile = binding.etMobileNumber.text.toString().trim()
        val name = binding.etFullName.text.toString().trim()
        val paymentMethod = binding.spinnerPaymentMethod.selectedItem.toString()
        
        if (!validateInput(amountStr, mobile, name)) {
            return
        }
        
        val amount = amountStr.toDouble()
        
        // Check if sufficient balance
        if (amount > currentBalance) {
            binding.etAmount.error = "Insufficient balance"
            return
        }
        
        // Create withdrawal request
        createWithdrawalRequest(amount, mobile, name, paymentMethod)
    }
    
    private fun validateInput(amountStr: String, mobile: String, name: String): Boolean {
        var isValid = true
        
        if (amountStr.isEmpty()) {
            binding.etAmount.error = "Enter amount"
            isValid = false
        } else {
            val amount = amountStr.toDoubleOrNull()
            if (amount == null) {
                binding.etAmount.error = "Invalid amount"
                isValid = false
            } else if (amount < Constants.MIN_WITHDRAW_AMOUNT) {
                binding.etAmount.error = "Minimum amount is ${Constants.MIN_WITHDRAW_AMOUNT}"
                isValid = false
            }
        }
        
        if (mobile.isEmpty()) {
            binding.etMobileNumber.error = "Enter mobile number"
            isValid = false
        } else if (mobile.length != 11 || !mobile.startsWith("01")) {
            binding.etMobileNumber.error = "Enter valid Bangladeshi number"
            isValid = false
        }
        
        if (name.isEmpty()) {
            binding.etFullName.error = "Enter full name"
            isValid = false
        }
        
        return isValid
    }
    
    private fun createWithdrawalRequest(
        amount: Double, 
        mobile: String, 
        name: String, 
        paymentMethod: String
    ) {
        val requestId = UUID.randomUUID().toString()
        
        val withdrawalRequest = hashMapOf(
            "requestId" to requestId,
            "userId" to userId,
            "userName" to name,
            "userMobile" to mobile,
            "amount" to amount,
            "status" to "PENDING",
            "paymentMethod" to paymentMethod,
            "requestedAt" to com.google.firebase.Timestamp.now(),
            "adminNotes" to ""
        )
        
        db.collection(Constants.COLLECTION_WITHDRAWALS)
            .document(requestId)
            .set(withdrawalRequest)
            .addOnSuccessListener {
                // Deduct amount from user balance
                updateUserBalance(amount)
                
                Toast.makeText(this, 
                    "Withdrawal request submitted successfully!", 
                    Toast.LENGTH_SHORT).show()
                
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, 
                    "Failed to submit request: ${e.message}", 
                    Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun updateUserBalance(amount: Double) {
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update(
                "currentBalance", com.google.firebase.firestore.FieldValue.increment(-amount),
                "totalWithdrawn", com.google.firebase.firestore.FieldValue.increment(amount)
            )
    }
}