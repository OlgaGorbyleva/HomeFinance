package com.example.homefinance.uii.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.homefinance.R
import com.example.homefinance.data.model.Transaction
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(
    private val onItemClick: (Transaction) -> Unit = {},
    private val onItemLongClick: (Transaction) -> Unit = {}
) : ListAdapter<Transaction, TransactionAdapter.TransactionViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = getItem(position)
        holder.bind(transaction)
    }

    inner class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val emojiTextView: TextView = itemView.findViewById(R.id.emojiTextView)
        private val categoryTextView: TextView = itemView.findViewById(R.id.categoryTextView)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.descriptionTextView)
        private val amountTextView: TextView = itemView.findViewById(R.id.amountTextView)
        private val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        private val receiptIcon: View = itemView.findViewById(R.id.receiptIcon)

        fun bind(transaction: Transaction) {
            emojiTextView.text = transaction.emoji
            categoryTextView.text = transaction.category
            descriptionTextView.text = transaction.description
            amountTextView.text = "%.2f ₽".format(transaction.amount)
            dateTextView.text = formatDate(transaction.date)

            // Разный цвет для доходов и расходов
            val color = when (transaction.type) {
                Transaction.TransactionType.INCOME -> android.graphics.Color.parseColor("#4CAF50")
                Transaction.TransactionType.EXPENSE -> android.graphics.Color.parseColor("#F44336")
            }
            amountTextView.setTextColor(color)

            // Иконка для чеков
            receiptIcon.visibility = if (transaction.isFromReceipt) View.VISIBLE else View.GONE

            itemView.setOnClickListener {
                onItemClick(transaction)
            }

            itemView.setOnLongClickListener {
                onItemLongClick(transaction)
                true
            }
        }

        private fun formatDate(timestamp: Long): String {
            val sdf = SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
            return oldItem == newItem
        }
    }
}