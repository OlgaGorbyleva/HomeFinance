package com.example.homefinance.uii.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.homefinance.R
import com.example.homefinance.databinding.FragmentManualInputBinding
import com.example.homefinance.data.model.Transaction
import com.example.homefinance.uii.viewmodels.TransactionViewModel

class ManualInputFragment : Fragment() {

    private var _binding: FragmentManualInputBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: TransactionViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentManualInputBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[TransactionViewModel::class.java]

        setupUI()
        setupClickListeners()
        loadRecognizedText()
    }

    private fun setupUI() {
        // Настройка спиннера категорий
        val categories = resources.getStringArray(R.array.categories)

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.categorySpinner.adapter = adapter
    }

    private fun loadRecognizedText() {
        val recognizedText = arguments?.getString("recognized_text")
        if (!recognizedText.isNullOrEmpty()) {
            binding.recognizedTextLabel.visibility = View.VISIBLE
            binding.recognizedTextView.visibility = View.VISIBLE
            binding.recognizedTextView.text = recognizedText

            // Попробовать автоматически извлечь данные из распознанного текста
            tryAutoFill(recognizedText)
        }
    }

    private fun tryAutoFill(recognizedText: String) {
        // Простая логика автозаполнения
        val lines = recognizedText.lines()

        // Поиск суммы
        val amountPattern = """(\d+[.,]\d{2})""".toRegex()
        val amountMatch = amountPattern.find(recognizedText)
        amountMatch?.let {
            val amountStr = it.value.replace(",", ".")
            binding.amountEditText.setText(amountStr)
        }

        // Поиск названия магазина в первых строках
        if (lines.isNotEmpty()) {
            val firstLine = lines.firstOrNull { line ->
                line.length in 3..50 &&
                        !line.contains("\\d".toRegex()) &&
                        !line.contains("чек", ignoreCase = true)
            }
            firstLine?.let {
                binding.storeEditText.setText(it.take(50))
            }
        }

        // Автоматическое определение категории
        val category = determineCategoryFromText(recognizedText)
        val categories = resources.getStringArray(R.array.categories)
        val index = categories.indexOf(category)
        if (index != -1) {
            binding.categorySpinner.setSelection(index)
        }
    }

    private fun determineCategoryFromText(text: String): String {
        val lowerText = text.lowercase()
        return when {
            lowerText.contains("азс") || lowerText.contains("бензин") || lowerText.contains("заправк") -> "Транспорт"
            lowerText.contains("ресторан") || lowerText.contains("кафе") || lowerText.contains("кофе") -> "Еда вне дома"
            lowerText.contains("супермаркет") || lowerText.contains("магазин") || lowerText.contains("продукт") -> "Продукты"
            lowerText.contains("аптек") || lowerText.contains("лекарств") || lowerText.contains("медицин") -> "Здоровье"
            lowerText.contains("кино") || lowerText.contains("театр") || lowerText.contains("концерт") -> "Развлечения"
            lowerText.contains("одежд") || lowerText.contains("обув") -> "Одежда"
            lowerText.contains("косметик") || lowerText.contains("парфюм") -> "Косметика"
            lowerText.contains("коммунал") || lowerText.contains("квартплат") -> "Коммуналка"
            else -> "Покупки"
        }
    }

    private fun setupClickListeners() {
        binding.saveButton.setOnClickListener {
            saveTransaction()
        }

        binding.cancelButton.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun saveTransaction() {
        val amountText = binding.amountEditText.text.toString()
        val storeName = binding.storeEditText.text.toString()
        val category = binding.categorySpinner.selectedItem as String

        if (amountText.isBlank()) {
            binding.amountEditText.error = "Введите сумму"
            return
        }

        try {
            val amount = amountText.toDouble()
            val transaction = Transaction(
                amount = amount,
                type = Transaction.TransactionType.EXPENSE,
                category = category,
                description = if (storeName.isNotBlank()) "Покупка в $storeName" else "Ручной ввод",
                isFromReceipt = true,
                emoji = getEmojiForCategory(category)
            )

            viewModel.addTransaction(transaction)

            // Показать сообщение об успехе
            Toast.makeText(
                requireContext(),
                "Транзакция на $amount ₽ добавлена!",
                Toast.LENGTH_LONG
            ).show()

            // Вернуться назад
            findNavController().popBackStack()

        } catch (e: NumberFormatException) {
            binding.amountEditText.error = "Неверный формат суммы"
        }
    }

    private fun getEmojiForCategory(category: String): String {
        return when (category) {
            "Транспорт" -> "⛽"
            "Еда вне дома" -> "🍽️"
            "Продукты" -> "🛒"
            "Здоровье" -> "🏥"
            "Развлечения" -> "🎬"
            "Одежда" -> "👕"
            "Косметика" -> "💄"
            "Коммуналка" -> "🏠"
            else -> "💸"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "ManualInputFragment"
    }
}