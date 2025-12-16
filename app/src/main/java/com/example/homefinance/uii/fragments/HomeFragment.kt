package com.example.homefinance.uii.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.homefinance.R
import com.example.homefinance.databinding.FragmentHomeBinding
import com.example.homefinance.uii.activities.EmailReceiptActivity
import com.example.homefinance.uii.viewmodels.TransactionViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: TransactionViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[TransactionViewModel::class.java]

        setupClickListeners()
        setupObservers()
    }

    private fun setupClickListeners() {
        binding.addTransactionButton.setOnClickListener {
            findNavController().navigate(R.id.transactionsFragment)
        }

        binding.scanReceiptButton.setOnClickListener {
            findNavController().navigate(R.id.cameraFragment)
        }

        binding.emailReceiptButton.setOnClickListener {
            val intent = Intent(requireContext(), EmailReceiptActivity::class.java)
            startActivity(intent)
        }

        binding.statisticsButton.setOnClickListener {
            findNavController().navigate(R.id.statisticsFragment)
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.monthlyStats.collectLatest { stats ->
                stats?.let {
                    val income = it["income"] ?: 0.0
                    val expense = it["expense"] ?: 0.0
                    val balance = it["balance"] ?: 0.0

                    binding.balanceTextView.text = "Баланс: %.2f ₽".format(balance)
                    binding.incomeTextView.text = "Доходы: %.2f ₽".format(income)
                    binding.expenseTextView.text = "Расходы: %.2f ₽".format(expense)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}