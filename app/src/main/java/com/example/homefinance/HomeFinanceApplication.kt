package com.example.homefinance

import android.app.Application
import android.content.Intent
import android.util.Log
import java.lang.Exception

class HomeFinanceApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Глобальный обработчик непойманных исключений
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("GLOBAL_CRASH", "Краш в потоке: ${thread.name}", throwable)
            // Здесь можно добавить отправку ошибок в аналитику
            throwable.printStackTrace()

            // Перезапускаем приложение
            restartApp()
        }
    }

    private fun restartApp() {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            Runtime.getRuntime().exit(0)
        }
    }
}