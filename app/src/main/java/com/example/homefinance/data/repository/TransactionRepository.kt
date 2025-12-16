package com.example.homefinance.data.repository

import android.content.Context
import android.util.Log
import com.example.homefinance.data.auth.AuthManager
import com.example.homefinance.data.db.DatabaseHelper
import com.example.homefinance.data.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

class TransactionRepository(private val context: Context) {

    private val databaseHelper = DatabaseHelper(context)
    private val authManager = AuthManager(context)
    private val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())

    init {
        loadTransactions()
    }

    private fun loadTransactions() {
        try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                val transactions = databaseHelper.getTransactions(userId)
                transactionsFlow.value = transactions
                Log.d("TransactionRepository", "Загружено ${transactions.size} транзакций")
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при загрузке транзакций", e)
            transactionsFlow.value = emptyList()
        }
    }

    suspend fun insertTransaction(transaction: Transaction) {
        try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                databaseHelper.addTransaction(transaction, userId)
                loadTransactions()
                Log.d("TransactionRepository", "Транзакция добавлена в БД: ${transaction.id}")
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при вставке транзакции", e)
            throw e
        }
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                databaseHelper.deleteTransaction(transaction.id)
                loadTransactions()
                Log.d("TransactionRepository", "Транзакция удалена из БД: ${transaction.id}")
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при удалении транзакции", e)
            throw e
        }
    }

    // Остальные методы остаются без изменений...
    fun getAllTransactions(): Flow<List<Transaction>> = transactionsFlow

    fun getIncomeTransactions(): Flow<List<Transaction>> = flow {
        try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                val transactions = databaseHelper.getTransactions(userId)
                emit(transactions.filter { it.type == Transaction.TransactionType.INCOME })
            } else {
                emit(emptyList())
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении доходов", e)
            emit(emptyList())
        }
    }

    fun getExpenseTransactions(): Flow<List<Transaction>> = flow {
        try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                val transactions = databaseHelper.getTransactions(userId)
                emit(transactions.filter { it.type == Transaction.TransactionType.EXPENSE })
            } else {
                emit(emptyList())
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении расходов", e)
            emit(emptyList())
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        loadTransactions()
    }

    suspend fun getAverageSpendingByCategory(category: String): Double {
        return try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                databaseHelper.getAverageSpendingByCategory(userId, category)
            } else {
                0.0
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении средних расходов", e)
            0.0
        }
    }

    suspend fun getPredictions(): Map<String, Double> {
        return try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                val stats = databaseHelper.getMonthlyStats(userId)
                val income = stats["income"] ?: 0.0
                val expense = stats["expense"] ?: 0.0

                val calendar = java.util.Calendar.getInstance()
                val currentMonth = calendar.get(java.util.Calendar.MONTH)

                val seasonalFactor = when (currentMonth) {
                    in 0..2 -> 1.1
                    in 3..5 -> 0.9
                    in 6..8 -> 1.0
                    else -> 1.2
                }

                val predictedIncome = income * (1 + (0.05 * seasonalFactor))
                val predictedExpense = expense * (1 + (0.03 * seasonalFactor))

                mapOf(
                    "predicted_income" to predictedIncome,
                    "predicted_expense" to predictedExpense
                )
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении прогнозов", e)
            emptyMap()
        }
    }

    suspend fun getMonthlyStats(): Map<String, Double> {
        return try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                databaseHelper.getMonthlyStats(userId)
            } else {
                mapOf("income" to 0.0, "expense" to 0.0, "balance" to 0.0)
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении месячной статистики", e)
            mapOf("income" to 0.0, "expense" to 0.0, "balance" to 0.0)
        }
    }

    suspend fun getCategoriesStats(): Map<String, Double> {
        return try {
            val userId = authManager.getCurrentUserId()
            if (userId != -1L) {
                databaseHelper.getCategoriesStats(userId)
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении статистики по категориям", e)
            emptyMap()
        }
    }

    suspend fun getEmojiForSpending(amount: Double, category: String): String {
        return try {
            val average = getAverageSpendingByCategory(category)
            Transaction.getEmojiForSpending(amount, average, category)
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при получении emoji", e)
            "😊"
        }
    }

    fun registerUser(username: String, password: String, email: String): Boolean {
        return try {
            val hashedPassword = authManager.hashPassword(password)
            val userId = databaseHelper.addUser(username, hashedPassword, email)
            userId != -1L
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при регистрации пользователя", e)
            false
        }
    }

    fun loginUser(username: String, password: String): Boolean {
        return try {
            val user = databaseHelper.getUser(username)
            if (user != null && authManager.verifyPassword(password, user.password)) {
                authManager.saveCurrentUser(user.id, user.username)
                loadTransactions()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("TransactionRepository", "Ошибка при входе пользователя", e)
            false
        }
    }

    fun isUserLoggedIn(): Boolean {
        return authManager.isLoggedIn()
    }

    fun logout() {
        authManager.logout()
        transactionsFlow.value = emptyList()
    }
}