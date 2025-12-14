package com.adview.earn.presentation.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.adview.earn.R
import java.text.SimpleDateFormat
import java.util.*

class WithdrawalAdapter(
    private var withdrawalList: List<Map<String, Any>>,
    private val onItemClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<WithdrawalAdapter.WithdrawalViewHolder>() {
    
    class WithdrawalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvUserName: TextView = itemView.findViewById(R.id.tvUserName)
        val tvMobile: TextView = itemView.findViewById(R.id.tvMobile)
        val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WithdrawalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_withdrawal, parent, false)
        return WithdrawalViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: WithdrawalViewHolder, position: Int) {
        val withdrawal = withdrawalList[position]
        
        val userName = withdrawal["userName"] as? String ?: "Unknown"
        val userMobile = withdrawal["userMobile"] as? String ?: "N/A"
        val amount = withdrawal["amount"] as? Double ?: 0.0
        val status = withdrawal["status"] as? String ?: "PENDING"
        val requestedAt = withdrawal["requestedAt"] as? com.google.firebase.Timestamp
        val paymentMethod = withdrawal["paymentMethod"] as? String ?: ""
        
        // Set data
        holder.tvUserName.text = userName
        holder.tvMobile.text = userMobile
        holder.tvAmount.text = "৳ ${String.format("%.2f", amount)}"
        holder.tvStatus.text = status
        
        // Format date
        requestedAt?.let {
            val date = it.toDate()
            val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
            holder.tvDate.text = dateFormat.format(date)
        }
        
        // Set status color
        when (status) {
            "PENDING" -> holder.tvStatus.setTextColor(Color.parseColor("#FF9800"))
            "APPROVED" -> holder.tvStatus.setTextColor(Color.parseColor("#2196F3"))
            "PAID" -> holder.tvStatus.setTextColor(Color.parseColor("#4CAF50"))
            "REJECTED" -> holder.tvStatus.setTextColor(Color.parseColor("#F44336"))
            else -> holder.tvStatus.setTextColor(Color.parseColor("#757575"))
        }
        
        // Add payment method to mobile
        if (paymentMethod.isNotEmpty()) {
            holder.tvMobile.text = "$userMobile • $paymentMethod"
        }
        
        holder.itemView.setOnClickListener {
            onItemClick(withdrawal)
        }
    }
    
    override fun getItemCount(): Int = withdrawalList.size
    
    fun updateList(newList: List<Map<String, Any>>) {
        withdrawalList = newList
        notifyDataSetChanged()
    }
}