package com.example.homefinance.uii.fragments

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.homefinance.databinding.FragmentCameraBinding
import com.example.homefinance.data.model.Transaction
import com.example.homefinance.uii.viewmodels.TransactionViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.InputStream

class CameraFragment : Fragment() {

    private var _binding: FragmentCameraBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: TransactionViewModel
    private lateinit var textRecognizer: TextRecognizer

    private var imageCapture: ImageCapture? = null
    private var isAnalyzing = false

    // Лаунчер для разрешений камеры
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            binding.statusText.text = "Разрешение камеры не получено"
            Toast.makeText(requireContext(), "Для сканирования чеков необходимо разрешение камеры", Toast.LENGTH_LONG).show()
        }
    }

    // Лаунчер для выбора изображения из галереи
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val imageUri: Uri? = result.data?.data
            imageUri?.let { uri ->
                processImageFromGallery(uri)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCameraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[TransactionViewModel::class.java]
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.Builder().build())

        setupClickListeners()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun setupClickListeners() {
        binding.captureButton.setOnClickListener {
            if (!isAnalyzing) {
                analyzeCurrentFrame()
            }
        }

        binding.backButton.setOnClickListener {
            findNavController().popBackStack()
        }

        // Кнопка для выбора из галереи
        binding.galleryButton.setOnClickListener {
            openGallery()
        }
    }

    private fun allPermissionsGranted() =
        ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            try {
                val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_16_9)
                    .build()
                    .also {
                        it.setSurfaceProvider(binding.previewView.surfaceProvider)
                    }

                imageCapture = ImageCapture.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_16_9)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )

                binding.statusText.text = "Камера готова. Наведите на чек"

            } catch (exc: Exception) {
                Log.e(TAG, "Ошибка инициализации камеры", exc)
                binding.statusText.text = "Ошибка камеры. Используйте галерею"
                Toast.makeText(requireContext(), "Камера не работает. Выберите фото из галереи.", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun analyzeCurrentFrame() {
        if (isAnalyzing) return

        isAnalyzing = true
        binding.statusText.text = "Сканирование чека..."
        setButtonsEnabled(false)

        val imageCapture = imageCapture ?: run {
            binding.statusText.text = "Камера не готова"
            resetScanState()
            return
        }

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageCapturedCallback() {
                @SuppressLint("UnsafeOptInUsageError")
                override fun onCaptureSuccess(image: ImageProxy) {
                    super.onCaptureSuccess(image)

                    try {
                        processImageProxy(image)
                    } catch (e: Exception) {
                        Log.e(TAG, "Ошибка при обработке изображения с камеры", e)
                        binding.statusText.text = "Ошибка обработки. Попробуйте из галереи"
                        resetScanState()
                        Toast.makeText(requireContext(), "Ошибка камеры. Попробуйте выбрать фото из галереи.", Toast.LENGTH_LONG).show()
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    super.onError(exception)
                    Log.e(TAG, "Ошибка захвата изображения", exception)
                    binding.statusText.text = "Ошибка камеры. Используйте галерею"
                    resetScanState()
                    Toast.makeText(requireContext(), "Камера не работает. Выберите фото из галереи.", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun processImageProxy(image: ImageProxy) {
        try {
            val bitmap = imageToBitmap(image)
            if (bitmap != null) {
                processImageWithOCR(bitmap)
            } else {
                throw Exception("Не удалось преобразовать изображение")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    private fun imageToBitmap(image: ImageProxy): Bitmap? {
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width

            val bitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)

            val matrix = Matrix()
            matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка конвертации ImageProxy", e)
            null
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImageLauncher.launch(intent)
    }

    private fun processImageFromGallery(uri: Uri) {
        binding.statusText.text = "Обработка изображения..."
        setButtonsEnabled(false)
        isAnalyzing = true

        try {
            val inputStream: InputStream? = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                processImageWithOCR(bitmap)
            } else {
                binding.statusText.text = "Ошибка загрузки изображения"
                resetScanState()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка загрузки из галереи", e)
            binding.statusText.text = "Ошибка загрузки изображения"
            resetScanState()
            Toast.makeText(requireContext(), "Ошибка при загрузке изображения", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processImageWithOCR(bitmap: Bitmap) {
        val image = InputImage.fromBitmap(bitmap, 0)

        textRecognizer.process(image)
            .addOnSuccessListener { visionText ->
                val recognizedText = visionText.text
                Log.d(TAG, "Распознанный текст: $recognizedText")

                if (recognizedText.isNotBlank()) {
                    processReceiptText(recognizedText)
                } else {
                    binding.statusText.text = "Текст не распознан\nПопробуйте другое фото"
                    resetScanState()
                    Toast.makeText(requireContext(), "Не удалось распознать текст. Попробуйте другое изображение.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Ошибка OCR", e)
                binding.statusText.text = "Ошибка распознавания\nПопробуйте еще раз"
                resetScanState()
                Toast.makeText(requireContext(), "Ошибка при распознавании текста", Toast.LENGTH_SHORT).show()
            }
    }

    private fun processReceiptText(text: String) {
        try {
            Log.d(TAG, "=== НАЧАЛО ОБРАБОТКИ ЧЕКА ===")
            Log.d(TAG, "Полный текст:\n$text")

            val totalAmount = findTotalAmount(text)
            val storeName = findStoreName(text)

            Log.d(TAG, "РЕЗУЛЬТАТ ПОИСКА: сумма=$totalAmount, магазин=$storeName")

            if (totalAmount > 0) {
                val category = determineCategory(storeName, text)

                val transaction = Transaction(
                    amount = totalAmount,
                    type = Transaction.TransactionType.EXPENSE,
                    category = category,
                    description = "Чек из $storeName",
                    isFromReceipt = true,
                    emoji = getEmojiForCategory(category)
                )

                viewModel.addTransaction(transaction)

                binding.statusText.text = "✅ Чек на $totalAmount ₽ добавлен!\nМагазин: $storeName"
                Toast.makeText(requireContext(), "Транзакция создана автоматически!", Toast.LENGTH_LONG).show()

                binding.root.postDelayed({
                    findNavController().popBackStack()
                }, 2000)
            } else {
                binding.statusText.text = "Сумма не найдена\nПопробуйте другой чек"
                resetScanState()
                Toast.makeText(requireContext(), "Не удалось найти сумму. Попробуйте другой чек или фото.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ошибка обработки чека", e)
            binding.statusText.text = "Ошибка обработки\nПопробуйте еще раз"
            resetScanState()
            Toast.makeText(requireContext(), "Ошибка при обработке чека", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findStoreName(text: String): String {
        val lines = text.lines()

        // Ищем первую строку без цифр и без служебных слов
        for (line in lines.take(10)) {
            val cleanLine = line.trim()
            if (cleanLine.length in 3..50 &&
                !cleanLine.contains("\\d".toRegex()) &&
                !cleanLine.contains("чек", ignoreCase = true) &&
                !cleanLine.contains("смена", ignoreCase = true) &&
                !cleanLine.contains("касса", ignoreCase = true) &&
                !cleanLine.contains("итого", ignoreCase = true) &&
                !cleanLine.contains("сумма", ignoreCase = true) &&
                !cleanLine.contains("оплата", ignoreCase = true) &&
                !cleanLine.contains("наименование", ignoreCase = true) &&
                !cleanLine.contains("цена", ignoreCase = true) &&
                !cleanLine.contains("количество", ignoreCase = true) &&
                cleanLine.isNotBlank()) {
                return cleanLine
            }
        }

        return "Магазин"
    }

    private fun findTotalAmount(text: String): Double {
        val lines = text.lines()

        // 1. Сначала ищем в строках с ключевыми словами (обычно итог в конце чека)
        for (i in lines.size - 1 downTo lines.size - 10.coerceAtMost(lines.size)) {
            if (i >= 0) {
                val line = lines[i]
                if (line.contains("итого", ignoreCase = true) ||
                    line.contains("всего", ignoreCase = true) ||
                    line.contains("к оплате", ignoreCase = true) ||
                    line.contains("сумма", ignoreCase = true)) {

                    val amount = extractAmountFromLine(line)
                    if (amount > 0 && amount < 100000) {
                        Log.d(TAG, "Найдена сумма по ключевому слову: $amount в строке: $line")
                        return amount
                    }
                }
            }
        }

        // 2. Ищем все числа в тексте и берем самое большое разумное
        val allAmounts = mutableListOf<Double>()

        // Простой поиск чисел с 2 знаками после запятой
        val pattern = Regex("""(\d+[,.]\d{2})""")
        val matches = pattern.findAll(text)

        matches.forEach { match ->
            var amountStr = match.value.replace(",", ".")
            val amount = amountStr.toDoubleOrNull()
            if (amount != null && amount in 1.0..50000.0) {
                allAmounts.add(amount)
                Log.d(TAG, "Найдено число: $amount из '${match.value}'")
            }
        }

        // Если нашли числа, берем самое большое
        if (allAmounts.isNotEmpty()) {
            val maxAmount = allAmounts.maxOrNull() ?: 0.0
            if (maxAmount > 0) {
                Log.d(TAG, "Выбрана максимальная сумма: $maxAmount")
                return maxAmount
            }
        }

        // 3. Ищем целые числа (без копеек)
        val integerPattern = Regex("""\b(\d{3,})\b""")
        val integerMatches = integerPattern.findAll(text)

        val integers = mutableListOf<Double>()
        integerMatches.forEach { match ->
            val amount = match.value.toDoubleOrNull()
            if (amount != null && amount in 10.0..50000.0) {
                integers.add(amount)
                Log.d(TAG, "Найдено целое число: $amount")
            }
        }

        if (integers.isNotEmpty()) {
            val maxInteger = integers.maxOrNull() ?: 0.0
            Log.d(TAG, "Выбрана максимальная целая сумма: $maxInteger")
            return maxInteger
        }

        return 0.0
    }

    private fun extractAmountFromLine(line: String): Double {
        // Ищем число в формате XXX.XX или XXX,XX
        val pattern = Regex("""(\d+[,.]\d{2})""")
        val match = pattern.find(line)

        if (match != null) {
            var amountStr = match.value.replace(",", ".")
            val amount = amountStr.toDoubleOrNull()
            if (amount != null && amount in 1.0..50000.0) {
                return amount
            }
        }

        return 0.0
    }

    private fun determineCategory(storeName: String, text: String): String {
        val lowerText = text.lowercase()
        val lowerStore = storeName.lowercase()

        return when {
            lowerText.contains("азс") || lowerText.contains("бензин") || lowerText.contains("заправк") ||
                    lowerStore.contains("азс") || lowerStore.contains("бензин") || lowerStore.contains("заправк") -> "Транспорт"

            lowerText.contains("ресторан") || lowerText.contains("кафе") || lowerText.contains("кофе") ||
                    lowerText.contains("столовая") || lowerText.contains("бистро") || lowerText.contains("макдоналдс") ||
                    lowerStore.contains("ресторан") || lowerStore.contains("кафе") || lowerStore.contains("кофе") -> "Еда вне дома"

            lowerText.contains("супермаркет") || lowerText.contains("магазин") || lowerText.contains("продукт") ||
                    lowerText.contains("пятерочка") || lowerText.contains("перекресток") || lowerText.contains("магнит") ||
                    lowerStore.contains("супермаркет") || lowerStore.contains("магазин") || lowerStore.contains("продукт") -> "Продукты"

            lowerText.contains("аптек") || lowerText.contains("лекарств") || lowerText.contains("медицин") ||
                    lowerStore.contains("аптек") || lowerStore.contains("лекарств") || lowerStore.contains("медицин") -> "Здоровье"

            lowerText.contains("кино") || lowerText.contains("театр") || lowerText.contains("концерт") ||
                    lowerStore.contains("кино") || lowerStore.contains("театр") || lowerStore.contains("концерт") -> "Развлечения"

            lowerText.contains("одежд") || lowerText.contains("обув") || lowerText.contains("zara") ||
                    lowerStore.contains("одежд") || lowerStore.contains("обув") || lowerStore.contains("zara") -> "Одежда"

            lowerText.contains("косметик") || lowerText.contains("парфюм") || lowerStore.contains("косметик") -> "Косметика"

            else -> "Покупки"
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
            else -> "💸"
        }
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.captureButton.isEnabled = enabled
        binding.galleryButton.isEnabled = enabled
        binding.backButton.isEnabled = enabled
    }

    private fun resetScanState() {
        setButtonsEnabled(true)
        isAnalyzing = false
    }

    override fun onDestroy() {
        super.onDestroy()
        textRecognizer.close()
        _binding = null
    }

    companion object {
        private const val TAG = "CameraFragment"
    }
}