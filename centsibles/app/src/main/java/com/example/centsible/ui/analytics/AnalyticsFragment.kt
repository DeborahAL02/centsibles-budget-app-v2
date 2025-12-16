
package com.example.centsible.ui.analytics

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.example.centsible.R
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.text.SimpleDateFormat
import java.util.*

class AnalyticsFragment : Fragment() {

    private lateinit var viewPager: ViewPager2
    private lateinit var monthSpinner: Spinner
    private lateinit var textTotalAmount: TextView
    private lateinit var gridCategories: GridLayout
    private lateinit var textNoData: TextView
    private lateinit var loadingOverlay: View
    private lateinit var textCategoryTitle: TextView


    private val firestore = FirebaseFirestore.getInstance()
    private var allMonths = mutableListOf<String>()

    private var incomeMap: Map<String, Double> = emptyMap()
    private var expenseMap: Map<String, Double> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_analytics, container, false)

        viewPager = view.findViewById(R.id.viewPagerAnalytics)
        textCategoryTitle = view.findViewById(R.id.textCategoryTitle)
        monthSpinner = view.findViewById(R.id.monthSpinner)
        textTotalAmount = view.findViewById(R.id.textTotalAmount)
        gridCategories = view.findViewById(R.id.gridCategories)
        textNoData = view.findViewById(R.id.textNoData)
        loadingOverlay = view.findViewById(R.id.loadingOverlay)

        try {
            loadAvailableMonths()
        } catch (e: Exception) {
            Log.e("AnalyticsDebug", "Error loading months", e)
            Toast.makeText(context, "Error loading analytics", Toast.LENGTH_SHORT).show()
        }

        return view
    }

    private fun loadAvailableMonths() {
        loadingOverlay.visibility = View.VISIBLE

        val budgetTask = firestore.collection("budget_entries").get()
        val expenseTask = firestore.collection("expenses").get()

        Tasks.whenAllSuccess<QuerySnapshot>(budgetTask, expenseTask)
            .addOnSuccessListener { results ->
                val budgetDocs = results[0].documents
                val expenseDocs = results[1].documents

                val displayFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                val internalFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())

                val monthMap = mutableMapOf<String, String>() // display -> internal

                // Handle budget entries (income)
                for (doc in budgetDocs) {
                    val raw = doc.getString("month") ?: continue

                    // Check if it's already in yyyy-MM format
                    if (raw.matches(Regex("\\d{4}-\\d{2}"))) {
                        try {
                            val date = internalFormat.parse(raw)
                            val display = displayFormat.format(date!!)
                            monthMap[display] = raw
                        } catch (e: Exception) {
                            continue
                        }
                    }
                    // Try parsing "June" or "May" (no year provided)
                    else {
                        try {
                            val monthOnlyFormat = SimpleDateFormat("MMMM", Locale.getDefault())
                            val parsed = monthOnlyFormat.parse(raw)
                            if (parsed != null) {
                                // Use current year if year is missing
                                val cal = Calendar.getInstance()
                                cal.time = parsed
                                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                                cal.set(Calendar.YEAR, currentYear)

                                val internal = internalFormat.format(cal.time)
                                val display = displayFormat.format(cal.time)
                                monthMap[display] = internal
                            }
                        } catch (e: Exception) {
                            continue
                        }
                    }
                }

                // Handle expense entries (based on date field)
                for (doc in expenseDocs) {
                    val date = doc.getDate("date") ?: continue
                    val internal = internalFormat.format(date)
                    val display = displayFormat.format(date)
                    monthMap[display] = internal
                }

                val sortedDisplays = monthMap.keys.sortedBy { monthMap[it] }

                allMonths.clear()
                allMonths.addAll(sortedDisplays)

                if (allMonths.isEmpty()) {
                    textNoData.visibility = View.VISIBLE
                    loadingOverlay.visibility = View.GONE
                    return@addOnSuccessListener
                }

                val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, allMonths)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                monthSpinner.adapter = adapter

                monthSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                        val displayMonth = allMonths[position]
                        val internalMonth = monthMap[displayMonth] ?: return
                        loadChartsForMonth(internalMonth)
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }

                monthSpinner.setSelection(allMonths.size - 1)
            }
            .addOnFailureListener { e ->
                Log.e("AnalyticsDebug", "Failed to fetch months", e)
                Toast.makeText(context, "Failed to load data", Toast.LENGTH_SHORT).show()
                loadingOverlay.visibility = View.GONE
            }
    }


    private fun loadChartsForMonth(month: String) {
        loadingOverlay.visibility = View.VISIBLE

        textTotalAmount.text = ""
        textNoData.visibility = View.GONE

        val incomeTask = firestore.collection("budget_entries").get()
        val expenseTask = firestore.collection("expenses").get()
        val categoriesTask = firestore.collection("categories").get()

        Tasks.whenAllSuccess<QuerySnapshot>(incomeTask, expenseTask, categoriesTask)
            .addOnSuccessListener { results ->
                val incomeDocs = results[0].documents
                val expenseDocs = results[1].documents
                val categoryDocs = results[2].documents

                val categoryMap = categoryDocs.associateBy(
                    { it.id },
                    { it.getString("name") ?: "Unknown" }
                )

                val internalFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
                val monthOnlyFormat = SimpleDateFormat("MMMM", Locale.getDefault())

                val newIncomeMap = mutableMapOf<String, Double>()
                val newExpenseMap = mutableMapOf<String, Double>()

                // Normalize and filter income documents
                incomeDocs.forEach { doc ->
                    val rawMonth = doc.getString("month") ?: return@forEach

                    val normalizedMonth = when {
                        rawMonth.matches(Regex("\\d{4}-\\d{2}")) -> rawMonth
                        else -> {
                            try {
                                val parsed = monthOnlyFormat.parse(rawMonth)
                                val cal = Calendar.getInstance()
                                cal.time = parsed!!
                                cal.set(Calendar.YEAR, Calendar.getInstance().get(Calendar.YEAR))
                                internalFormat.format(cal.time)
                            } catch (e: Exception) {
                                return@forEach
                            }
                        }
                    }

                    if (normalizedMonth != month) return@forEach

                    val category = doc.getString("category") ?: return@forEach
                    val amount = doc.getDouble("amount") ?: doc.getDouble("budget") ?: return@forEach
                    newIncomeMap[category] = newIncomeMap.getOrDefault(category, 0.0) + amount
                }

                // Normalize and filter expense documents
                expenseDocs.forEach { doc ->
                    val date = doc.getDate("date") ?: return@forEach
                    val expenseMonth = internalFormat.format(date)
                    if (expenseMonth != month) return@forEach

                    val categoryId = doc.getString("categoryId") ?: return@forEach
                    val categoryName = categoryMap[categoryId] ?: "Unknown"
                    val amount = doc.getDouble("amount") ?: return@forEach
                    newExpenseMap[categoryName] = newExpenseMap.getOrDefault(categoryName, 0.0) + amount
                }

                incomeMap = newIncomeMap
                expenseMap = newExpenseMap

                setupCharts()
            }
            .addOnFailureListener { e ->
                Log.e("AnalyticsDebug", "Error loading data for $month", e)
                Toast.makeText(context, "Failed to load charts", Toast.LENGTH_SHORT).show()
            }
            .addOnCompleteListener {
                loadingOverlay.visibility = View.GONE
            }
    }


    private fun setupCharts() {
        val emptyGoalMap = emptyMap<String, Pair<Double, Double>>()

        val fragments = listOf(
            PieChartFragment.newInstance("Income", incomeMap, emptyGoalMap),
            PieChartFragment.newInstance("Expenses", expenseMap, emptyGoalMap)
        )

        viewPager.adapter = PieChartAdapter(this, fragments)

        val totalIncome = incomeMap.values.sum()
        val totalExpenses = expenseMap.values.sum()
        textTotalAmount.text = "Income: R${"%.2f".format(totalIncome)} | Expenses: R${"%.2f".format(totalExpenses)}"

        // Initial category view
        updateCategoryCards(0)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateCategoryCards(position)
            }
        })

        if (incomeMap.isEmpty() && expenseMap.isEmpty()) {
            textNoData.visibility = View.VISIBLE
        }
    }

    private fun updateCategoryCards(position: Int) {
        gridCategories.removeAllViews()

        // Update the section title based on position
        textCategoryTitle.text = if (position == 0) "Income by Category:" else "Expense by Category:"

        val selectedMap = if (position == 0) incomeMap else expenseMap

        selectedMap.forEach { (category, amount) ->
            val card = TextView(requireContext()).apply {
                text = "$category\nR${"%.2f".format(amount)}"
                setPadding(24, 24, 24, 24)
                setBackgroundColor(Color.parseColor("#D0E8F2"))
                setTextColor(Color.BLACK)
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(16, 16, 16, 16)
                }
            }
            gridCategories.addView(card)
        }
    }

}

