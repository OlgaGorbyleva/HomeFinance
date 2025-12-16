package com.example.homefinance.uii.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.homefinance.data.email.EmailReceiptProcessor
import com.example.homefinance.databinding.ActivityEmailReceiptBinding
import com.example.homefinance.uii.viewmodels.TransactionViewModel
import java.io.BufferedReader
import java.io.InputStreamReader

class EmailReceiptActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmailReceiptBinding
    private lateinit var viewModel: TransactionViewModel
    private lateinit var emailProcessor: EmailReceiptProcessor

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { processFile(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmailReceiptBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[TransactionViewModel::class.java]
        emailProcessor = EmailReceiptProcessor()

        setupClickListeners()
        setupSampleData()
    }

    private fun setupClickListeners() {
        binding.processEmailButton.setOnClickListener {
            processEmailReceipt()
        }

        binding.backButton.setOnClickListener {
            finish()
        }

        binding.useSampleButton.setOnClickListener {
            useSampleData()
        }

        // Новая кнопка для загрузки файла
        binding.loadFileButton.setOnClickListener {
            openFilePicker()
        }
    }

    private fun setupSampleData() {
        val sampleReceipts = listOf(
            Pair(
                "Чек из супермаркета ПРОДУКТЫ",
                """
                СУПЕРМАРКЕТ "ПРОДУКТЫ"
                ЧЕК ПРОДАЖИ №12345
                
                Молоко 1л - 89.50
                Хлеб белый - 45.00
                Сыр Российский - 320.25
                Вода минеральная - 60.00
                Шоколад - 85.75
                
                ИТОГО: 600.50 руб.
                НАЛИЧНЫМИ: 1000.00
                СДАЧА: 399.50
                
                Спасибо за покупку!
                """.trimIndent()
            ),
            Pair(
                "Чек с АЗС НЕФТЬ",
                """
                АЗС "НЕФТЬ"
                ЧЕК № 67890
                
                Бензин АИ-95 - 45.00 л
                Сумма: 1500.00 руб.
                Кофе - 120.00
                Снеки - 85.50
                
                ВСЕГО: 1705.50 руб.
                К ОПЛАТЕ: 1705.50
                ОПЛАЧЕНО: 1705.50
                """.trimIndent()
            )
        )

        val sampleReceipt = sampleReceipts.random()
        binding.subjectEditText.setText(sampleReceipt.first)
        binding.bodyEditText.setText(sampleReceipt.second)
    }

    private fun useSampleData() {
        setupSampleData()
        Toast.makeText(this, "Загружен пример чека", Toast.LENGTH_SHORT).show()
    }

    private fun openFilePicker() {
        filePickerLauncher.launch("text/*")
    }

    private fun processFile(uri: Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val reader = BufferedReader(InputStreamReader(inputStream))
                val text = reader.readText()
                reader.close()

                // Автоматически обрабатываем файл как чек
                val transaction = emailProcessor.processEmailReceipt("Чек из файла", text)
                if (transaction != null) {
                    viewModel.addTransaction(transaction)
                    Toast.makeText(
                        this,
                        "Чек из файла добавлен!\n${transaction.amount} ₽ в категории '${transaction.category}'",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    // Если не удалось автоматически распознать, показываем текст для ручного ввода
                    binding.bodyEditText.setText(text)
                    Toast.makeText(this, "Файл загружен. Проверьте данные и нажмите 'Обработать'", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка чтения файла: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun processEmailReceipt() {
        val subject = binding.subjectEditText.text.toString().trim()
        val body = binding.bodyEditText.text.toString().trim()

        if (subject.isEmpty() || body.isEmpty()) {
            Toast.makeText(this, "Заполните тему и текст письма", Toast.LENGTH_SHORT).show()
            return
        }

        val transaction = emailProcessor.processEmailReceipt(subject, body)
        if (transaction != null) {
            viewModel.addTransaction(transaction)
            Toast.makeText(
                this,
                "Чек из email добавлен!\n${transaction.amount} ₽ в категории '${transaction.category}'",
                Toast.LENGTH_LONG
            ).show()
            finish()
        } else {
            Toast.makeText(this, "Не удалось распознать чек из email", Toast.LENGTH_SHORT).show()
        }
    }
}