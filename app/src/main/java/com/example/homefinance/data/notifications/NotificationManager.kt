package com.example.homefinance.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.homefinance.R
import java.util.Calendar

class NotificationManager(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_ID = "finance_channel"
        const val BUDGET_WARNING_ID = 1001
        const val WEEKLY_REPORT_ID = 1002
        const val FINANCIAL_TIP_ID = 1003
        const val BILL_REMINDER_ID = 1004
        const val PERMISSION = android.Manifest.permission.POST_NOTIFICATIONS
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Основной канал для уведомлений
            val mainChannel = NotificationChannel(
                CHANNEL_ID,
                "Финансовые уведомления",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о финансах, бюджете и советы"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }

            // Канал для важных предупреждений
            val alertChannel = NotificationChannel(
                "finance_alerts",
                "Финансовые предупреждения",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Важные предупреждения о бюджете"
            }

            notificationManager.createNotificationChannel(mainChannel)
            notificationManager.createNotificationChannel(alertChannel)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }



    fun sendBudgetWarning(category: String, spent: Double, budget: Double) {
        val percentage = (spent / budget * 100).toInt()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle("⚠️ Превышение бюджета")
            .setContentText("По категории '$category' потрачено $percentage% бюджета")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("""
                    Категория: $category
                    Потрачено: $spent ₽ из $budget ₽ ($percentage%)
                    Рекомендуем сократить расходы по этой категории.
                """.trimIndent()))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()


    }

    fun sendWeeklyReport(income: Double, expense: Double, savings: Double, topCategories: Map<String, Double>) {
        val savingsRate = if (income > 0) ((income - expense) / income * 100).toInt() else 0

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_report)
            .setContentTitle("📊 Финансовый отчет за неделю")
            .setContentText("Сбережения: $savingsRate% от доходов")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("""
                    💰 Доходы: $income ₽
                    💸 Расходы: $expense ₽
                    📈 Сбережения: $savings ₽ ($savingsRate%)
                    
                    Топ категории расходов:
                    ${formatTopCategories(topCategories)}
                    
                    💡 Совет: ${getFinancialAdvice(income, expense)}
                """.trimIndent()))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()


    }

    fun sendFinancialTip(tip: String, category: String? = null) {
        val title = if (category != null) {
            "💡 Совет по категории: $category"
        } else {
            "💡 Финансовый совет"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tip)
            .setContentTitle(title)
            .setContentText(tip)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()


    }

    fun sendBillReminder(billName: String, amount: Double, dueDate: String) {
        val notification = NotificationCompat.Builder(context, "finance_alerts")
            .setSmallIcon(R.drawable.ic_bill)
            .setContentTitle("📅 Напоминание о платеже")
            .setContentText("$billName на сумму $amount ₽ due $dueDate")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("""
                    Платеж: $billName
                    Сумма: $amount ₽
                    Срок: $dueDate
                    
                    Не забудьте оплатить вовремя!
                """.trimIndent()))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()


    }

    fun sendLowBalanceWarning(currentBalance: Double, recommendedMin: Double) {
        val notification = NotificationCompat.Builder(context, "finance_alerts")
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle("🔴 Низкий баланс")
            .setContentText("Текущий баланс: $currentBalance ₽")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("""
                    Текущий баланс: $currentBalance ₽
                    Рекомендуемый минимум: $recommendedMin ₽
                    
                    Рекомендуем пополнить счет или сократить расходы.
                """.trimIndent()))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()


    }

    private fun formatTopCategories(categories: Map<String, Double>): String {
        return categories.entries
            .take(3)
            .joinToString("\n") { (category, amount) ->
                "• $category: $amount ₽"
            }
    }

    private fun getFinancialAdvice(income: Double, expense: Double): String {
        val savings = income - expense
        val savingsRate = if (income > 0) savings / income else 0.0

        return when {
            savings < 0 -> "❌ Вы тратите больше чем зарабатываете! Срочно сократите расходы."
            savingsRate < 0.1 -> "⚠️ Низкая норма сбережений. Старайтесь сберегать хотя бы 10% от дохода."
            savingsRate < 0.2 -> "✅ Хорошо! Рекомендуем увеличить сбережения до 20%."
            else -> "🎉 Отлично! Вы сберегаете более 20% дохода. Рассмотрите инвестиции."
        }
    }

    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }
}