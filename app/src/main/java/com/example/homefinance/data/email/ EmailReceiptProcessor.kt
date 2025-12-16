//package com.example.homefinance.data.email
//
//import com.example.homefinance.data.model.Transaction
//
//class EmailReceiptProcessor {
//
//    fun processEmailReceipt(subject: String, body: String): Transaction? {
//        // Анализ темы и тела email для извлечения данных чека
//        val text = "$subject\n$body"
//
//        var totalAmount = 0.0
//        var storeName = "Неизвестный магазин"
//        var category = "Покупки"
//
//        // Определение категории по ключевым словам
//        when {
//            text.contains("азс", ignoreCase = true) || text.contains("бензин", ignoreCase = true) ->
//                category = "Транспорт"
//            text.contains("ресторан", ignoreCase = true) || text.contains("кафе", ignoreCase = true) ->
//                category = "Еда"
//            text.contains("супермаркет", ignoreCase = true) || text.contains("продукт", ignoreCase = true) ->
//                category = "Продукты"
//            text.contains("аптек", ignoreCase = true) || text.contains("лекарств", ignoreCase = true) ->
//                category = "Здоровье"
//            text.contains("кино", ignoreCase = true) || text.contains("театр", ignoreCase = true) ->
//                category = "Развлечения"
//            text.contains("одежд", ignoreCase = true) || text.contains("магазин", ignoreCase = true) ->
//                category = "Одежда"
//        }
//
//        // Поиск суммы
//        val amountRegex = Regex("""(\d+[.,]\d{2})""")
//        amountRegex.findAll(text).forEach { match ->
//            val amount = match.value.replace(",", ".").toDoubleOrNull()
//            if (amount != null && amount > totalAmount) {
//                totalAmount = amount
//            }
//        }
//
//        // Поиск названия магазина
//        val storeRegex = Regex("""""([^"]+)""|из\s+([^.]+)""", RegexOption.IGNORE_CASE)
//        storeRegex.find(text)?.groups?.forEach { group ->
//            group?.value?.takeIf { it.length in 3..50 }?.let {
//                storeName = it
//            }
//        }
//
//        return if (totalAmount > 0) {
//            Transaction(
//                amount = totalAmount,
//                type = Transaction.TransactionType.EXPENSE,
//                category = category,
//                description = "Чек из $storeName (из email)",
//                isFromReceipt = true,
//                emoji = "📧"
//            )
//        } else {
//            null
//        }
//    }
//}
package com.example.homefinance.data.email

import com.example.homefinance.data.model.Transaction

class EmailReceiptProcessor {

    fun processEmailReceipt(subject: String, body: String): Transaction? {
        val fullText = "$subject\n$body"

        var totalAmount = 0.0
        var storeName = extractStoreName(subject, body)
        var category = determineCategory(fullText)

        // Поиск суммы в тексте
        totalAmount = extractAmount(fullText)

        return if (totalAmount > 0) {
            Transaction(
                amount = totalAmount,
                type = Transaction.TransactionType.EXPENSE,
                category = category,
                description = "Чек из $storeName (email)",
                isFromReceipt = true,
                emoji = getEmojiForCategory(category)
            )
        } else {
            null
        }
    }

    private fun extractStoreName(subject: String, body: String): String {
        // Пытаемся извлечь название магазина из темы
        val subjectWords = subject.split(" ")
        if (subjectWords.size > 2) {
            for (word in subjectWords) {
                if (word.length in 3..20 && !word.contains("чек", ignoreCase = true)) {
                    return word
                }
            }
        }

        // Ищем в теле письма
        val lines = body.split("\n")
        for (line in lines.take(3)) {
            if (line.length in 3..50 && !line.contains("\\d".toRegex())) {
                return line.trim()
            }
        }

        return "Неизвестный магазин"
    }

    private fun determineCategory(text: String): String {
        val lowerText = text.lowercase()

        return when {
            lowerText.contains("азс") || lowerText.contains("бензин") || lowerText.contains("заправк") -> "Транспорт"
            lowerText.contains("ресторан") || lowerText.contains("кафе") || lowerText.contains("кофе") -> "Еда вне дома"
            lowerText.contains("супермаркет") || lowerText.contains("продукт") || lowerText.contains("магазин") -> "Продукты"
            lowerText.contains("аптек") || lowerText.contains("лекарств") || lowerText.contains("медицин") -> "Здоровье"
            lowerText.contains("кино") || lowerText.contains("театр") || lowerText.contains("концерт") -> "Развлечения"
            lowerText.contains("коммунал") || lowerText.contains("квартплат") || lowerText.contains("электр") -> "Коммуналка"
            lowerText.contains("одежд") || lowerText.contains("обув") -> "Одежда"
            else -> "Покупки"
        }
    }

    private fun extractAmount(text: String): Double {
        var maxAmount = 0.0

        // Шаблоны для поиска суммы
        val patterns = listOf(
            """итого:\s*([\d.,]+)""",
            """всего:\s*([\d.,]+)""",
            """к оплате:\s*([\d.,]+)""",
            """сумма:\s*([\d.,]+)""",
            """total:\s*([\d.,]+)""",
            """amount:\s*([\d.,]+)"""
        )

        for (pattern in patterns) {
            val regex = Regex(pattern, RegexOption.IGNORE_CASE)
            val match = regex.find(text)
            if (match != null) {
                val amountStr = match.groupValues[1].replace(",", ".")
                val amount = amountStr.toDoubleOrNull() ?: 0.0
                if (amount > maxAmount) maxAmount = amount
            }
        }

        // Если не нашли по шаблонам, ищем крупные числа
        if (maxAmount == 0.0) {
            val numbers = Regex("""(\d+[.,]\d{2})""").findAll(text)
            numbers.forEach { match ->
                val amount = match.value.replace(",", ".").toDoubleOrNull()
                if (amount != null && amount > maxAmount && amount < 100000) {
                    maxAmount = amount
                }
            }
        }

        return maxAmount
    }

    private fun getEmojiForCategory(category: String): String {
        return when (category) {
            "Транспорт" -> "⛽"
            "Еда вне дома" -> "🍽️"
            "Продукты" -> "🛒"
            "Здоровье" -> "🏥"
            "Развлечения" -> "🎬"
            "Коммуналка" -> "🏠"
            "Одежда" -> "👕"
            else -> "💸"
        }
    }
}