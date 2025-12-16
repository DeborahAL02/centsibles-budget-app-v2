package com.example.centsible.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.centsible.R
import com.example.centsible.data.model.CategoryBudgetSummary
import com.example.centsible.databinding.FragmentHomeBinding
import com.example.centsible.ui.BadgeLevel
import com.google.firebase.auth.FirebaseAuth
import java.util.*

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    private lateinit var homeViewModel: HomeViewModel
    private lateinit var categoryContainer: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {


        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        val root = binding.root

        // Get currency symbol from SharedPreferences
        val currencySymbol = getCurrencySymbol()

        // Initialize categoryContainer here
        categoryContainer = binding.categoryContainer

        // Initialize ViewModel with user ID if logged in

        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            viewModel.loadUsername(currentUser.uid)
            viewModel.loadCategorySummaries()
            viewModel.loadAllHomeData()
        } else {
            binding.textView2.text = "Guest"
        }

        // Observe username
        viewModel.username.observe(viewLifecycleOwner) { name ->
            binding.textView2.text = "Welcome, $name"
        }


        // Observe badge list
        viewModel.badges.observe(viewLifecycleOwner) { badgeList ->
            binding.badgeContainer.removeAllViews()
            badgeList.forEachIndexed { index, badge ->
                val badgeView = ImageView(requireContext()).apply {
                    val imageRes = when (badge) {
                        BadgeLevel.GOLD -> R.drawable.badge_gold
                        BadgeLevel.SILVER -> R.drawable.badge_silver
                        BadgeLevel.BRONZE -> R.drawable.badge_bronze
                    }
                    setImageResource(imageRes)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        val margin = resources.getDimensionPixelSize(R.dimen.spacing_small)
                        setMargins(margin, margin, margin, margin)
                    }
                    setOnClickListener {
                        val message = when (badge) {
                            BadgeLevel.GOLD -> "Gold: Met your budget for 12 months!"
                            BadgeLevel.SILVER -> "Silver: Met your budget for 6 months!"
                            BadgeLevel.BRONZE -> "Bronze: Met your budget for 1 month!"
                        }
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    }
                    translationX = 300f
                    alpha = 0f
                    animate()
                        .translationX(0f)
                        .alpha(1f)
                        .setStartDelay((index * 150).toLong())
                        .setDuration(600)
                        .start()
                }
                binding.badgeContainer.addView(badgeView)
            }
        }

        // Total balance
        viewModel.totalBalance.observe(viewLifecycleOwner) { balance ->
            val formatted = "$currencySymbol${String.format("%.2f", balance)}"
            binding.textBalance.text = "Balance: $formatted"

            val goal = viewModel.minGoal.value ?: 0.0
            val earnedStar = balance >= goal

            binding.statusText.text = if (goal > 0) {
                if (earnedStar) "✅ Goal Achieved!" else "⚠️ Keep Saving..."
            } else {
                "No savings goal set"
            }

            val iconRes = if (earnedStar) R.drawable.badge_gold else R.drawable.badge_locked
            binding.starIcon.setImageResource(iconRes)

            if (earnedStar) {
                binding.starIcon.animate().rotationBy(360f).setDuration(1000).start()
                binding.starIcon.setOnClickListener {
                    Toast.makeText(
                        requireContext(),
                        "You earned the star by saving at least $currencySymbol${String.format("%.2f", goal)}!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } else {
                binding.starIcon.setOnClickListener(null)
            }
        }

        // Income + Expense
        viewModel.totalIncome.observe(viewLifecycleOwner) { income ->
            val formatted = "$currencySymbol${String.format("%.2f", income)}"
            binding.totalIncome.text = "Total Income: $formatted"
        }

        viewModel.totalExpense.observe(viewLifecycleOwner) { expense ->
            val formatted = "$currencySymbol${String.format("%.2f", expense)}"
            binding.totalExpense.text = "Total Expense: $formatted"
        }

        // Animate star
        fun animateStarIn() {
            binding.starIcon.apply {
                alpha = 0f
                translationX = 300f
                animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(800)
                    .start()
            }
        }

        fun showStarPopup(minGoal: Double) {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Monthly Goal")
                .setMessage("Save at least $currencySymbol${String.format("%.2f", minGoal)} this month to earn a star badge!")
                .setPositiveButton("OK", null)
                .show()
        }

        // Savings goals
        viewModel.minGoal.observe(viewLifecycleOwner) { min ->
            val formatted = "$currencySymbol${String.format("%.2f", min)}"
            binding.minBudgetText.text = "Min: $formatted"
            if (min > 0) {
                animateStarIn()
                binding.monthlyAmount.text = "Savings Goal: $formatted"
                binding.starIcon.setOnClickListener {
                    showStarPopup(min)
                }
            }
        }

        viewModel.maxGoal.observe(viewLifecycleOwner) { max ->
            val formatted = "$currencySymbol${String.format("%.2f", max)}"
            binding.maxBudgetText.text = "Max: $formatted"
        }

        // Month
        binding.monthText.text = "Month: ${getCurrentMonth()}"

        // Category summaries
        viewModel.categorySummaries.observe(viewLifecycleOwner) { categories ->
            if (categories.isEmpty()) {
                Log.d("HomeFragment", "Category list is empty!")
            } else {
                Log.d("HomeFragment", "Loaded categories: ${categories.size}")
            }
            populateCategoryBudgets(categories, currencySymbol)
        }

        return root
    }

    private fun populateCategoryBudgets(categories: List<CategoryBudgetSummary>, currencySymbol: String) {
        val container = binding.categoryContainer
        container.removeAllViews()

        for (category in categories) {
            val itemView = layoutInflater.inflate(R.layout.category_budget, container, false)

            val nameView = itemView.findViewById<TextView>(R.id.categoryName)
            val progressBar = itemView.findViewById<ProgressBar>(R.id.progressBar)
            val spentRemainingView = itemView.findViewById<TextView>(R.id.amountSpentRemaining)

            val spent = category.spentAmount
            val budget = category.budgetAmount
            val remaining = category.remainingAmount

            val percentage = if (budget > 0) ((spent / budget) * 100).toInt() else 0

            nameView.text = category.categoryName
            progressBar.progress = percentage.coerceAtMost(100)

            spentRemainingView.text = "Spent: $currencySymbol${"%.2f".format(spent)} / Left: $currencySymbol${"%.2f".format(remaining)}"

            container.addView(itemView)
        }
    }

    private fun getCurrencySymbol(): String {
        val prefs = requireContext().getSharedPreferences("user_settings", 0)
        val currency = prefs.getString("currency", "ZAR")
        return when (currency) {
            "Dollar" -> "$"
            "ZAR" -> "R"
            "Euro" -> "€"
            else -> "$"
        }
    }

    private fun getCurrentMonth(): String {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        return String.format("%04d-%02d", year, month)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
