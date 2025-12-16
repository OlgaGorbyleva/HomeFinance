package com.example.homefinance.data.model

import java.util.UUID

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val description: String,
    val date: Long = System.currentTimeMillis(),
    val emoji: String = "😊",
    val imagePath: String? = null,
    val isFromReceipt: Boolean = false
) {
    enum class TransactionType {
        INCOME, EXPENSE
    }

    companion object {
        fun getEmojiForSpending(amount: Double, averageSpending: Double, category: String): String {
            if (averageSpending == 0.0) return "😊"

            val ratio = amount / averageSpending

            // Разные пороги для разных категорий
            val thresholds = when (category.lowercase()) {
                "еда", "продукты" -> Pair(1.3, 1.8)      // Более строгие для еды
                "транспорт" -> Pair(1.4, 2.0)           // Средние для транспорта
                "развлечения" -> Pair(1.5, 2.2)         // Более гибкие для развлечений
                "здоровье" -> Pair(1.2, 1.6)            // Очень строгие для здоровья
                else -> Pair(1.4, 2.0)                  // По умолчанию
            }

            return when {
                ratio > thresholds.second -> "😞"  // Сильно превышает среднее
                ratio > thresholds.first -> "😐"   // Немного превышает
                else -> "😊"                       // В пределах нормы
            }
        }
    }
}