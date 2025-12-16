package com.example.homefinance.uii.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.homefinance.data.model.Transaction
import com.example.homefinance.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TransactionRepository(application.applicationContext)

    val allTransactions = repository.getAllTransactions()
    val incomeTransactions = repository.getIncomeTransactions()
    val expenseTransactions = repository.getExpenseTransactions()

    private val _monthlyStats = MutableStateFlow<Map<String, Double>?>(null)
    val monthlyStats: StateFlow<Map<String, Double>?> = _monthlyStats

    private val _predictions = MutableStateFlow<Map<String, Double>?>(null)
    val predictions: StateFlow<Map<String, Double>?> = _predictions

    private val _categoriesStats = MutableStateFlow<Map<String, Double>?>(null)
    val categoriesStats: StateFlow<Map<String, Double>?> = _categoriesStats

    init {
        loadMonthlyStats()
        loadPredictions()
        loadCategoriesStats()
    }

    fun addTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                Log.d("TransactionViewModel", "Добавление транзакции: ${transaction.amount} ${transaction.category}")
                repository.insertTransaction(transaction)
                loadMonthlyStats()
                loadPredictions()
                loadCategoriesStats()
                Log.d("TransactionViewModel", "Транзакция успешно добавлена")
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при добавлении транзакции", e)
                e.printStackTrace()
            }
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.updateTransaction(transaction)
                loadMonthlyStats()
                loadPredictions()
                loadCategoriesStats()
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при обновлении транзакции", e)
                e.printStackTrace()
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                repository.deleteTransaction(transaction)
                loadMonthlyStats()
                loadPredictions()
                loadCategoriesStats()
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при удалении транзакции", e)
                e.printStackTrace()
            }
        }
    }

    private fun loadMonthlyStats() {
        viewModelScope.launch {
            try {
                _monthlyStats.value = repository.getMonthlyStats()
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при загрузке статистики", e)
                _monthlyStats.value = mapOf(
                    "income" to 0.0,
                    "expense" to 0.0,
                    "balance" to 0.0
                )
            }
        }
    }

    private fun loadPredictions() {
        viewModelScope.launch {
            try {
                _predictions.value = repository.getPredictions()
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при загрузке прогнозов", e)
                _predictions.value = mapOf(
                    "predicted_income" to 0.0,
                    "predicted_expense" to 0.0
                )
            }
        }
    }

    private fun loadCategoriesStats() {
        viewModelScope.launch {
            try {
                _categoriesStats.value = repository.getCategoriesStats()
            } catch (e: Exception) {
                Log.e("TransactionViewModel", "Ошибка при загрузке категорий", e)
                _categoriesStats.value = emptyMap()
            }
        }
    }

    fun isUserLoggedIn(): Boolean {
        return repository.isUserLoggedIn()
    }
}