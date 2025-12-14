package com.adview.earn.presentation.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.adview.earn.R
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(
    private var transactionList: List<Map<String, Any>>
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {
    
    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgType: ImageView = itemView.findViewById(R.id.imgType)
        val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactionList[position]
        
        val type = transaction["type"] as? String ?: ""
        val description = transaction["description"] as? String ?: ""
        val amount = transaction["amount"] as? Double ?: 0.0
        val timestamp = transaction["timestamp"] as? com.google.firebase.Timestamp
        val adType = transaction["adType"] as? String ?: ""
        
        // Set icon based on type
        when (type) {
            "EARN", "DEMO_EARN" -> {
                holder.imgType.setImageResource(R.drawable.ic_ads)
                holder.imgType.setColorFilter(Color.parseColor("#4CAF50"))
            }
            "WITHDRAW" -> {
                holder.imgType.setImageResource(R.drawable.ic_withdraw)
                holder.imgType.setColorFilter(Color.parseColor("#FF9800"))
            }
            "REFERRAL", "BONUS" -> {
                holder.imgType.setImageResource(R.drawable.ic_gift)
                holder.imgType.setColorFilter(Color.parseColor("#9C27B0"))
            }
            else -> {
                holder.imgType.setImageResource(R.drawable.ic_money)
                holder.imgType.setColorFilter(Color.parseColor("#2196F3"))
            }
        }
        
        // Set description
        holder.tvDescription.text = description
        
        // Format amount
        val sign = if (type == "WITHDRAW") "-" else "+"
        holder.tvAmount.text = "$sign৳ ${String.format("%.2f", amount)}"
        
        // Set amount color
        if (type == "WITHDRAW") {
            holder.tvAmount.setTextColor(Color.parseColor("#FF5722"))
        } else {
            holder.tvAmount.setTextColor(Color.parseColor("#4CAF50"))
        }
        
        // Format time
        timestamp?.let {
            val date = it.toDate()
            val timeFormat = SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault())
            holder.tvTime.text = timeFormat.format(date)
        }
    }
    
    override fun getItemCount(): Int = transactionList.size
    
    fun updateList(newList: List<Map<String, Any>>) {
        transactionList = newList
        notifyDataSetChanged()
    }
}