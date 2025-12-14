package com.adview.earn.presentation.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.adview.earn.data.utils.Constants
import com.adview.earn.databinding.ActivityUserListBinding
import com.adview.earn.databinding.DialogEditUserBinding
import com.adview.earn.presentation.adapters.UserAdapter
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class UserListActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityUserListBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var userAdapter: UserAdapter
    private val userList = mutableListOf<Map<String, Any>>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        db = FirebaseFirestore.getInstance()
        
        setupToolbar()
        setupRecyclerView()
        loadUsers()
        setupSearch()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "User Management"
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
    
    private fun setupRecyclerView() {
        userAdapter = UserAdapter(userList) { user ->
            showUserDetailsDialog(user)
        }
        
        binding.recyclerViewUsers.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewUsers.adapter = userAdapter
    }
    
    private fun loadUsers() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        db.collection(Constants.COLLECTION_USERS)
            .orderBy("registeredAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                userList.clear()
                
                for (document in documents) {
                    val userData = document.data.toMutableMap()
                    userData["id"] = document.id
                    userList.add(userData)
                }
                
                userAdapter.notifyDataSetChanged()
                binding.tvTotalUsers.text = "Total Users: ${userList.size}"
                binding.progressBar.visibility = android.view.View.GONE
                
                if (userList.isEmpty()) {
                    binding.tvEmpty.visibility = android.view.View.VISIBLE
                } else {
                    binding.tvEmpty.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error loading users: ${e.message}", 
                    Toast.LENGTH_SHORT).show()
                binding.progressBar.visibility = android.view.View.GONE
            }
    }
    
    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterUsers(s.toString())
            }
            
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }
    
    private fun filterUsers(query: String) {
        if (query.isEmpty()) {
            userAdapter.updateList(userList)
            return
        }
        
        val filteredList = userList.filter { user ->
            val username = user["username"] as? String ?: ""
            val email = user["email"] as? String ?: ""
            val mobile = user["mobile"] as? String ?: ""
            
            username.contains(query, true) ||
            email.contains(query, true) ||
            mobile.contains(query, true)
        }
        
        userAdapter.updateList(filteredList)
    }
    
    private fun showUserDetailsDialog(user: Map<String, Any>) {
        val dialogBinding = DialogEditUserBinding.inflate(layoutInflater)
        
        val username = user["username"] as? String ?: ""
        val email = user["email"] as? String ?: ""
        val mobile = user["mobile"] as? String ?: "Not provided"
        val balance = user["currentBalance"] as? Double ?: 0.0
        val demoBalance = user["demoBalance"] as? Double ?: 0.0
        val isBanned = user["isBanned"] as? Boolean ?: false
        val userType = user["userType"] as? String ?: "USER"
        val userId = user["id"] as? String ?: ""
        
        // Set current values
        dialogBinding.tvUsername.text = "Username: $username"
        dialogBinding.tvEmail.text = "Email: $email"
        dialogBinding.tvMobile.text = "Mobile: $mobile"
        dialogBinding.tvUserType.text = "Type: $userType"
        
        dialogBinding.etBalance.setText(balance.toString())
        dialogBinding.etDemoBalance.setText(demoBalance.toString())
        
        // Set ban status
        if (isBanned) {
            dialogBinding.btnBanUser.text = "Unban User"
            dialogBinding.tvBanStatus.text = "Status: BANNED"
            dialogBinding.tvBanStatus.setTextColor(getColor(android.R.color.holo_red_dark))
        } else {
            dialogBinding.btnBanUser.text = "Ban User"
            dialogBinding.tvBanStatus.text = "Status: ACTIVE"
            dialogBinding.tvBanStatus.setTextColor(getColor(android.R.color.holo_green_dark))
        }
        
        val dialog = AlertDialog.Builder(this)
            .setTitle("User Details")
            .setView(dialogBinding.root)
            .setPositiveButton("Save", null)
            .setNegativeButton("Close", null)
            .setNeutralButton("Delete User", null)
            .show()
        
        // Override button clicks
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            saveUserChanges(userId, dialogBinding)
            dialog.dismiss()
        }
        
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            confirmDeleteUser(userId, username, dialog)
        }
        
        dialogBinding.btnBanUser.setOnClickListener {
            toggleBanUser(userId, username, isBanned, dialogBinding)
        }
    }
    
    private fun saveUserChanges(userId: String, binding: DialogEditUserBinding) {
        val newBalance = binding.etBalance.text.toString().toDoubleOrNull() ?: 0.0
        val newDemoBalance = binding.etDemoBalance.text.toString().toDoubleOrNull() ?: 0.0
        
        val updates = hashMapOf<String, Any>(
            "currentBalance" to newBalance,
            "demoBalance" to newDemoBalance
        )
        
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "User updated successfully", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error updating user: ${e.message}", 
                    Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun toggleBanUser(userId: String, username: String, isCurrentlyBanned: Boolean, 
                             binding: DialogEditUserBinding) {
        val newBanStatus = !isCurrentlyBanned
        val action = if (newBanStatus) "ban" else "unban"
        
        AlertDialog.Builder(this)
            .setTitle("Confirm $action")
            .setMessage("Are you sure you want to $action user '$username'?")
            .setPositiveButton("Yes") { _, _ ->
                db.collection(Constants.COLLECTION_USERS)
                    .document(userId)
                    .update("isBanned", newBanStatus)
                    .addOnSuccessListener {
                        Toast.makeText(this, "User ${action}ned successfully", 
                            Toast.LENGTH_SHORT).show()
                        
                        // Update UI
                        if (newBanStatus) {
                            binding.btnBanUser.text = "Unban User"
                            binding.tvBanStatus.text = "Status: BANNED"
                            binding.tvBanStatus.setTextColor(getColor(android.R.color.holo_red_dark))
                        } else {
                            binding.btnBanUser.text = "Ban User"
                            binding.tvBanStatus.text = "Status: ACTIVE"
                            binding.tvBanStatus.setTextColor(getColor(android.R.color.holo_green_dark))
                        }
                        
                        loadUsers()
                    }
            }
            .setNegativeButton("No", null)
            .show()
    }
    
    private fun confirmDeleteUser(userId: String, username: String, dialog: AlertDialog) {
        AlertDialog.Builder(this)
            .setTitle("Delete User")
            .setMessage("Are you sure you want to permanently delete user '$username'?")
            .setPositiveButton("Delete") { _, _ ->
                deleteUser(userId)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteUser(userId: String) {
        db.collection(Constants.COLLECTION_USERS)
            .document(userId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "User deleted successfully", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error deleting user: ${e.message}", 
                    Toast.LENGTH_SHORT).show()
            }
    }
}