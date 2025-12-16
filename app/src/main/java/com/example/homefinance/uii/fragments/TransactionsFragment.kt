package com.example.homefinance.uii.fragments

import android.R
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.homefinance.data.model.Transaction
import com.example.homefinance.databinding.DialogAddTransactionBinding
import com.example.homefinance.databinding.FragmentTransactionsBinding
import com.example.homefinance.uii.adapters.TransactionAdapter
import com.example.homefinance.uii.viewmodels.TransactionViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TransactionsFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: TransactionViewModel
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[TransactionViewModel::class.java]

        setupRecyclerView()
        setupObservers()
        setupFab()
        setupEmptyStateButton()
    }

    private fun setupEmptyStateButton() {
        // ИСПРАВЛЕНО: безопасный поиск кнопки
        try {
            val addButton = binding.emptyState.getChildAt(3) as? Button
            addButton?.setOnClickListener {
                showAddTransactionDialog()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            onItemClick = { transaction ->
                showTransactionDetails(transaction)
            },
            onItemLongClick = { transaction ->
                deleteTransaction(transaction)
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.allTransactions.collectLatest { transactions ->
                adapter.submitList(transactions)
                updateEmptyState(transactions.isEmpty())
            }
        }
    }

    private fun setupFab() {
        binding.fabAddTransaction.setOnClickListener {
            showAddTransactionDialog()
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            binding.emptyState.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        }
    }

    private fun showTransactionDetails(transaction: Transaction) {
        val typeText = when (transaction.type) {
            Transaction.TransactionType.INCOME -> "Доход"
            Transaction.TransactionType.EXPENSE -> "Расход"
        }

        Toast.makeText(
            requireContext(),
            "${transaction.emoji} ${transaction.category}\n$typeText: ${transaction.amount} ₽\n${transaction.description}",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun deleteTransaction(transaction: Transaction) {
        // ИСПРАВЛЕНО: безопасное удаление
        try {
            viewModel.deleteTransaction(transaction)
            Toast.makeText(requireContext(), "Транзакция удалена", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка при удалении", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun showAddTransactionDialog() {
        try {
            val dialogBinding = DialogAddTransactionBinding.inflate(layoutInflater)

            val expenseCategories = arrayOf("Еда", "Транспорт", "Развлечения", "Одежда", "Здоровье", "Коммуналка", "Прочее")
            val incomeCategories = arrayOf("Зарплата", "Премия", "Инвестиции", "Подарок", "Возврат", "Прочие доходы")

            val typeAdapter = ArrayAdapter(
                requireContext(),
                R.layout.simple_spinner_item,
                arrayOf("Расход", "Доход")
            )
            typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            dialogBinding.typeSpinner.adapter = typeAdapter

            val categoryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, expenseCategories)
            categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            dialogBinding.categorySpinner.adapter = categoryAdapter

            dialogBinding.typeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                    val newCategories = if (position == 0) expenseCategories else incomeCategories
                    val newAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, newCategories)
                    newAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    dialogBinding.categorySpinner.adapter = newAdapter
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
            }

            val dialog = AlertDialog.Builder(requireContext())
                .setTitle("Добавить транзакцию")
                .setView(dialogBinding.root)
                .setPositiveButton("Добавить") { _, _ ->
                    addTransactionFromDialog(dialogBinding)
                }
                .setNegativeButton("Отмена") { dialog, _ ->
                    dialog.dismiss()
                }
                .create()

            dialog.show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка при открытии диалога: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun addTransactionFromDialog(dialogBinding: DialogAddTransactionBinding) {
        try {
            val amountText = dialogBinding.amountEditText.text.toString().trim()
            val description = dialogBinding.descriptionEditText.text.toString().trim()
            val category = dialogBinding.categorySpinner.selectedItem as? String ?: "Прочее"
            val type = dialogBinding.typeSpinner.selectedItem as? String ?: "Расход"

            // ИСПРАВЛЕНО: проверка введенных данных
            if (amountText.isEmpty()) {
                Toast.makeText(requireContext(), "Введите сумму", Toast.LENGTH_SHORT).show()
                return
            }

            if (description.isEmpty()) {
                Toast.makeText(requireContext(), "Введите описание", Toast.LENGTH_SHORT).show()
                return
            }

            val amount = amountText.replace(",", ".").toDoubleOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(requireContext(), "Введите корректную сумму", Toast.LENGTH_SHORT).show()
                return
            }

            val transactionType = when (type) {
                "Доход" -> Transaction.TransactionType.INCOME
                else -> Transaction.TransactionType.EXPENSE
            }

            val emoji = getEmojiForCategory(category, transactionType)

            val transaction = Transaction(
                amount = amount,
                type = transactionType,
                category = category,
                description = description,
                emoji = emoji
            )

            // ИСПРАВЛЕНО: безопасное добавление
            viewModel.addTransaction(transaction)
            val typeText = if (transactionType == Transaction.TransactionType.INCOME) "Доход" else "Расход"
            Toast.makeText(requireContext(), "$typeText добавлен: $amount ₽", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Ошибка при добавлении: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun getEmojiForCategory(category: String, type: Transaction.TransactionType): String {
        if (type == Transaction.TransactionType.INCOME) {
            return when (category) {
                "Зарплата" -> "💰"
                "Премия" -> "🎁"
                "Инвестиции" -> "📈"
                "Подарок" -> "🎁"
                "Возврат" -> "↩️"
                else -> "💵"
            }
        } else {
            return when (category) {
                "Еда" -> "🛒"
                "Транспорт" -> "⛽"
                "Развлечения" -> "🎬"
                "Одежда" -> "👕"
                "Здоровье" -> "🏥"
                "Коммуналка" -> "🏠"
                else -> "💸"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}