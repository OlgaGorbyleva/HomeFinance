package com.example.homefinance.uii.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.homefinance.databinding.FragmentTipsBinding
import com.example.homefinance.databinding.ItemFinancialTipBinding

class TipsFragment : Fragment() {

    private var _binding: FragmentTipsBinding? = null
    private val binding get() = _binding!!

    private val financialTips = listOf(
        FinancialTip(
            "💰 Правило 50/30/20",
            "50% доходов на necessities, 30% на wants, 20% на savings",
            "Бюджетирование",
            "Высокий"
        ),
        FinancialTip(
            "📊 Отслеживайте все расходы",
            "Записывайте каждую трату для понимания денежных потоков",
            "Учет",
            "Высокий"
        ),
        FinancialTip(
            "🎯 Ставьте SMART-цели",
            "Конкретные, измеримые, достижимые, релевантные, ограниченные по времени",
            "Планирование",
            "Средний"
        ),
        FinancialTip(
            "💳 Создайте финансовую подушку",
            "3-6 месячных расходов на непредвиденные ситуации",
            "Сбережения",
            "Высокий"
        ),
        FinancialTip(
            "📈 Инвестируйте регулярно",
            "Система Dollar-Cost Averaging снижает риски",
            "Инвестиции",
            "Средний"
        ),
        FinancialTip(
            "🧾 Автоматизируйте платежи",
            "Настройте автоплатежи для важных счетов",
            "Оптимизация",
            "Низкий"
        ),
        FinancialTip(
            "🛒 Планируйте покупки заранее",
            "Составляйте список и придерживайтесь его",
            "Экономия",
            "Средний"
        ),
        FinancialTip(
            "💡 Учитесь финансовой грамотности",
            "Читайте книги и курсы по финансам",
            "Образование",
            "Высокий"
        )
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTipsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        binding.tipsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.tipsRecyclerView.adapter = FinancialTipsAdapter(financialTips)
    }

    private fun setupClickListeners() {
        binding.backButton.setOnClickListener {
            requireActivity().onBackPressed()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class FinancialTipsAdapter(private val tips: List<FinancialTip>) :
        RecyclerView.Adapter<FinancialTipsAdapter.TipViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TipViewHolder {
            val binding = ItemFinancialTipBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return TipViewHolder(binding)
        }

        override fun onBindViewHolder(holder: TipViewHolder, position: Int) {
            holder.bind(tips[position])
        }

        override fun getItemCount() = tips.size

        inner class TipViewHolder(private val binding: ItemFinancialTipBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(tip: FinancialTip) {
                binding.tipTitle.text = tip.title
                binding.tipDescription.text = tip.description
                binding.tipCategory.text = tip.category
                binding.tipPriority.text = "Приоритет: ${tip.priority}"

                // Разный цвет в зависимости от приоритета
                val priorityColor = when (tip.priority) {
                    "Высокий" -> android.graphics.Color.parseColor("#F44336")
                    "Средний" -> android.graphics.Color.parseColor("#FF9800")
                    else -> android.graphics.Color.parseColor("#4CAF50")
                }
                binding.tipPriority.setTextColor(priorityColor)
            }
        }
    }

    data class FinancialTip(
        val title: String,
        val description: String,
        val category: String,
        val priority: String
    )
}