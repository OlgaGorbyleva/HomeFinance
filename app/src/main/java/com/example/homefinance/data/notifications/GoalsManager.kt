package com.example.homefinance.data.goals

import android.content.SharedPreferences
import com.example.homefinance.data.model.Transaction
import java.util.Calendar

class GoalsManager(private val prefs: SharedPreferences) {

    companion object {
        private const val PREF_GOAL_SAVINGS = "goal_savings"
        private const val PREF_GOAL_EXPENSE_LIMIT = "goal_expense_limit"
        private const val PREF_GOAL_INCOME_TARGET = "goal_income_target"
        private const val PREF_GOAL_SPECIFIC = "goal_specific_"
        private const val PREF_MONTHLY_BUDGETS = "monthly_budgets_"
    }

    fun setMonthlyGoal(goalType: GoalType, amount: Double) {
        prefs.edit().putFloat(goalType.prefKey, amount.toFloat()).apply()
    }

    fun getMonthlyGoal(goalType: GoalType): Double {
        return prefs.getFloat(goalType.prefKey, 0f).toDouble()
    }

    fun setCategoryBudget(category: String, amount: Double) {
        prefs.edit().putFloat("$PREF_MONTHLY_BUDGETS$category", amount.toFloat()).apply()
    }

    fun getCategoryBudget(category: String): Double {
        return prefs.getFloat("$PREF_MONTHLY_BUDGETS$category", 0f).toDouble()
    }

    fun setSpecificGoal(name: String, targetAmount: Double, currentAmount: Double = 0.0) {
        val goalData = "$targetAmount|$currentAmount|${System.currentTimeMillis()}"
        prefs.edit().putString("$PREF_GOAL_SPECIFIC$name", goalData).apply()
    }

    fun getSpecificGoal(name: String): SpecificGoal? {
        val goalData = prefs.getString("$PREF_GOAL_SPECIFIC$name", null) ?: return null
        val parts = goalData.split("|")
        if (parts.size == 3) {
            return SpecificGoal(
                name = name,
                targetAmount = parts[0].toDouble(),
                currentAmount = parts[1].toDouble(),
                createdDate = parts[2].toLong()
            )
        }
        return null
    }

    fun updateSpecificGoalProgress(name: String, additionalAmount: Double): Boolean {
        val goal = getSpecificGoal(name) ?: return false
        val newAmount = goal.currentAmount + additionalAmount
        val isCompleted = newAmount >= goal.targetAmount

        setSpecificGoal(name, goal.targetAmount, newAmount)
        return isCompleted
    }

    fun calculateGoalProgress(goalType: GoalType, currentAmount: Double): GoalProgress {
        val goal = getMonthlyGoal(goalType)
        return GoalProgress(
            current = currentAmount,
            goal = goal,
            percentage = if (goal > 0) (currentAmount / goal * 100).toInt() else 0,
            isCompleted = currentAmount >= goal,
            daysRemaining = getDaysRemainingInMonth()
        )
    }

    fun calculateCategoryBudgetProgress(category: String, spentAmount: Double): BudgetProgress {
        val budget = getCategoryBudget(category)
        return BudgetProgress(
            category = category,
            spent = spentAmount,
            budget = budget,
            percentage = if (budget > 0) (spentAmount / budget * 100).toInt() else 0,
            isOverBudget = spentAmount > budget,
            remaining = budget - spentAmount
        )
    }

    fun getSavingsRecommendation(income: Double, expenses: Double): SavingsRecommendation {
        val savings = income - expenses
        val savingsRate = if (income > 0) savings / income else 0.0

        return when {
            savings <= 0 -> SavingsRecommendation(
                level = SavingsLevel.CRITICAL,
                message = "Срочно сократите расходы! Вы тратите больше чем зарабатываете.",
                advice = listOf(
                    "Проанализируйте крупные расходы",
                    "Отмените ненужные подписки",
                    "Ищите способы увеличить доход"
                )
            )
            savingsRate < 0.1 -> SavingsRecommendation(
                level = SavingsLevel.LOW,
                message = "Старайтесь сберегать хотя бы 10% от дохода.",
                advice = listOf(
                    "Создайте бюджет на следующий месяц",
                    "Автоматизируйте переводы на сбережения",
                    "Сократите импульсивные покупки"
                )
            )
            savingsRate < 0.2 -> SavingsRecommendation(
                level = SavingsLevel.GOOD,
                message = "Хорошая норма сбережений. Можно увеличить до 20%.",
                advice = listOf(
                    "Рассмотрите инвестиционные продукты",
                    "Диверсифицируйте сбережения",
                    "Создайте финансовую подушку"
                )
            )
            else -> SavingsRecommendation(
                level = SavingsLevel.EXCELLENT,
                message = "Отлично! Вы сберегаете более 20% дохода.",
                advice = listOf(
                    "Инвестируйте в долгосрочные активы",
                    "Рассмотрите недвижимость",
                    "Планируйте крупные финансовые цели"
                )
            )
        }
    }

    fun analyzeSpendingPatterns(transactions: List<Transaction>): SpendingAnalysis {
        val expenseTransactions = transactions.filter { it.type == Transaction.TransactionType.EXPENSE }
        val monthlyExpenses = expenseTransactions.groupBy {
            getMonthFromTimestamp(it.date)
        }.mapValues { (_, transactions) -> transactions.sumOf { it.amount } }

        val averageMonthlyExpense = if (monthlyExpenses.isNotEmpty()) {
            monthlyExpenses.values.average()
        } else 0.0

        val categoryAnalysis = expenseTransactions
            .groupBy { it.category }
            .mapValues { (_, transactions) ->
                CategoryAnalysis(
                    totalSpent = transactions.sumOf { it.amount },
                    averageTransaction = transactions.map { it.amount }.average(),
                    transactionCount = transactions.size
                )
            }

        return SpendingAnalysis(
            averageMonthlyExpense = averageMonthlyExpense,
            monthlyTrend = monthlyExpenses,
            categoryAnalysis = categoryAnalysis,
            totalAnalysisPeriod = monthlyExpenses.size
        )
    }

    private fun getMonthFromTimestamp(timestamp: Long): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.MONTH) + 1}"
    }

    private fun getDaysRemainingInMonth(): Int {
        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        return daysInMonth - currentDay
    }

    enum class GoalType(val prefKey: String, val displayName: String) {
        SAVINGS(PREF_GOAL_SAVINGS, "Накопления"),
        EXPENSE_LIMIT(PREF_GOAL_EXPENSE_LIMIT, "Лимит расходов"),
        INCOME_TARGET(PREF_GOAL_INCOME_TARGET, "Цель по доходам")
    }

    enum class SavingsLevel {
        CRITICAL, LOW, GOOD, EXCELLENT
    }

    data class GoalProgress(
        val current: Double,
        val goal: Double,
        val percentage: Int,
        val isCompleted: Boolean,
        val daysRemaining: Int
    )

    data class BudgetProgress(
        val category: String,
        val spent: Double,
        val budget: Double,
        val percentage: Int,
        val isOverBudget: Boolean,
        val remaining: Double
    )

    data class SpecificGoal(
        val name: String,
        val targetAmount: Double,
        val currentAmount: Double,
        val createdDate: Long
    ) {
        val progressPercentage: Int
            get() = if (targetAmount > 0) (currentAmount / targetAmount * 100).toInt() else 0

        val isCompleted: Boolean
            get() = currentAmount >= targetAmount
    }

    data class SavingsRecommendation(
        val level: SavingsLevel,
        val message: String,
        val advice: List<String>
    )

    data class SpendingAnalysis(
        val averageMonthlyExpense: Double,
        val monthlyTrend: Map<String, Double>,
        val categoryAnalysis: Map<String, CategoryAnalysis>,
        val totalAnalysisPeriod: Int
    )

    data class CategoryAnalysis(
        val totalSpent: Double,
        val averageTransaction: Double,
        val transactionCount: Int
    )
}