package com.adview.earn.presentation.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.adview.earn.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UserAdapter(
    private var userList: List<Map<String, Any>>,
    private val onItemClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {
    
    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        val tvEmail: TextView = itemView.findViewById(R.id.tvEmail)
        val tvBalance: TextView = itemView.findViewById(R.id.tvBalance)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvJoined: TextView = itemView.findViewById(R.id.tvJoinedDate)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        
        val username = user["username"] as? String ?: "N/A"
        val email = user["email"] as? String ?: "N/A"
        val balance = user["currentBalance"] as? Double ?: 0.0
        val isBanned = user["isBanned"] as? Boolean ?: false
        val userType = user["userType"] as? String ?: "USER"
        val registeredAt = user["registeredAt"] as? com.google.firebase.Timestamp
        val mobile = user["mobile"] as? String ?: ""
        
        holder.tvUsername.text = username
        holder.tvEmail.text = email
        
        // Format balance
        holder.tvBalance.text = "৳ ${String.format("%.2f", balance)}"
        
        // Set status
        if (isBanned) {
            holder.tvStatus.text = "BANNED"
            holder.tvStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
        } else {
            holder.tvStatus.text = userType
            holder.tvStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_green_dark))
        }
        
        // Format date
        registeredAt?.let {
            val date = it.toDate()
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            holder.tvJoined.text = dateFormat.format(date)
        }
        
        // Add mobile to email if available
        if (mobile.isNotEmpty()) {
            holder.tvEmail.text = "$email • $mobile"
        }
        
        holder.itemView.setOnClickListener {
            onItemClick(user)
        }
    }
    
    override fun getItemCount(): Int = userList.size
    
    fun updateList(newList: List<Map<String, Any>>) {
        userList = newList
        notifyDataSetChanged()
    }
}