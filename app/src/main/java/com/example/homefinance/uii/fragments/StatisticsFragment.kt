package com.example.homefinance.uii.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.homefinance.R
import com.example.homefinance.uii.viewmodels.TransactionViewModel
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class StatisticsFragment : Fragment() {

    private lateinit var incomeValue: TextView
    private lateinit var expenseValue: TextView
    private lateinit var balanceValue: TextView
    private lateinit var predictedIncome: TextView
    private lateinit var predictedExpense: TextView
    private lateinit var incomeProgress: ProgressBar
    private lateinit var expenseProgress: ProgressBar
    private lateinit var incomeProgressText: TextView
    private lateinit var expenseProgressText: TextView
    private lateinit var categoriesTextView: TextView
    private lateinit var pieChart: PieChart

    private lateinit var viewModel: TransactionViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_statistics_enhanced, container, false)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[TransactionViewModel::class.java]

        initViews(view)
        setupPieChart()
        setupObservers()
    }

    private fun initViews(view: View) {
        incomeValue = view.findViewById(R.id.incomeValue)
        expenseValue = view.findViewById(R.id.expenseValue)
        balanceValue = view.findViewById(R.id.balanceValue)
        predictedIncome = view.findViewById(R.id.predictedIncome)
        predictedExpense = view.findViewById(R.id.predictedExpense)
        incomeProgress = view.findViewById(R.id.incomeProgress)
        expenseProgress = view.findViewById(R.id.expenseProgress)
        incomeProgressText = view.findViewById(R.id.incomeProgressText)
        expenseProgressText = view.findViewById(R.id.expenseProgressText)
        categoriesTextView = view.findViewById(R.id.categoriesTextView)
        pieChart = view.findViewById(R.id.pieChart)
    }

    private fun setupPieChart() {
        pieChart.setUsePercentValues(true)
        pieChart.description.isEnabled = false
        pieChart.setExtraOffsets(5f, 10f, 5f, 5f)
        pieChart.dragDecelerationFrictionCoef = 0.95f
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(Color.WHITE)
        pieChart.setTransparentCircleColor(Color.WHITE)
        pieChart.setTransparentCircleAlpha(110)
        pieChart.holeRadius = 58f
        pieChart.transparentCircleRadius = 61f
        pieChart.setDrawCenterText(true)
        pieChart.rotationAngle = 0f
        pieChart.isRotationEnabled = true
        pieChart.isHighlightPerTapEnabled = true
        pieChart.animateY(1400)
        pieChart.legend.isEnabled = false
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.monthlyStats.collectLatest { stats ->
                stats?.let {
                    val income = it["income"] ?: 0.0
                    val expense = it["expense"] ?: 0.0
                    val balance = it["balance"] ?: 0.0

                    incomeValue.text = "%.2f ₽".format(income)
                    expenseValue.text = "%.2f ₽".format(expense)
                    balanceValue.text = "%.2f ₽".format(balance)

                    updateProgressBars(income, expense)
                }
            }
        }

        lifecycleScope.launch {
            viewModel.predictions.collectLatest { predictions ->
                predictions?.let {
                    val predictedIncomeValue = it["predicted_income"] ?: 0.0
                    val predictedExpenseValue = it["predicted_expense"] ?: 0.0

                    predictedIncome.text = "%.2f ₽".format(predictedIncomeValue)
                    predictedExpense.text = "%.2f ₽".format(predictedExpenseValue)
                }
            }
        }

        lifecycleScope.launch {
            viewModel.categoriesStats.collectLatest { categories ->
                updatePieChart(categories)
                updateCategoriesText(categories)
            }
        }
    }

    private fun updateProgressBars(income: Double, expense: Double) {
        val total = income + expense
        if (total > 0) {
            val incomePercent = (income / total * 100).toInt()
            val expensePercent = (expense / total * 100).toInt()

            incomeProgress.progress = incomePercent
            expenseProgress.progress = expensePercent

            incomeProgressText.text = "$incomePercent%"
            expenseProgressText.text = "$expensePercent%"
        } else {
            incomeProgress.progress = 0
            expenseProgress.progress = 0
            incomeProgressText.text = "0%"
            expenseProgressText.text = "0%"
        }
    }

    private fun updatePieChart(categories: Map<String, Double>?) {
        val entries = ArrayList<PieEntry>()
        val colors = ArrayList<Int>()

        categories?.forEach { (category, amount) ->
            if (amount > 0) {
                entries.add(PieEntry(amount.toFloat(), category))
                colors.add(getColorForCategory(category))
            }
        }

        if (entries.isNotEmpty()) {
            val dataSet = PieDataSet(entries, "Расходы по категориям")
            dataSet.colors = colors
            dataSet.sliceSpace = 3f
            dataSet.selectionShift = 5f

            val data = PieData(dataSet)
            data.setValueTextSize(11f)
            data.setValueTextColor(Color.WHITE)

            pieChart.data = data
            pieChart.invalidate()
        }
    }

    private fun updateCategoriesText(categories: Map<String, Double>?) {
        val text = StringBuilder("Расходы по категориям:\n")
        categories?.forEach { (category, amount) ->
            if (amount > 0) {
                text.append("• $category: %.2f ₽\n".format(amount))
            }
        }

        if (categories.isNullOrEmpty()) {
            text.append("Нет данных о расходах")
        }

        categoriesTextView.text = text.toString()
    }

    private fun getColorForCategory(category: String): Int {
        return when (category.lowercase()) { // Исправлено toLowerCase() на lowercase()
            "еда", "продукты" -> Color.parseColor("#FF6B6B")
            "транспорт" -> Color.parseColor("#4ECDC4")
            "развлечения" -> Color.parseColor("#45B7D1")
            "одежда" -> Color.parseColor("#96CEB4")
            "жилье", "коммуналка" -> Color.parseColor("#FFEAA7")
            "здоровье" -> Color.parseColor("#DDA0DD")
            else -> Color.parseColor("#778899")
        }
    }
}