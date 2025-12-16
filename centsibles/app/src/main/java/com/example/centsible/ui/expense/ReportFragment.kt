package com.example.centsible.ui.expense

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.centsible.R
import com.example.centsible.data.domain.GetCategoryTotalsUseCase
import com.example.centsible.data.model.Expense
import com.example.centsible.data.ui.report.ExpenseAdapter
import java.text.SimpleDateFormat
import java.util.*

class ReportFragment : Fragment() {

    private lateinit var tvStartDate: TextView
    private lateinit var tvEndDate: TextView
    private lateinit var btnPickStartDate: Button
    private lateinit var btnPickEndDate: Button
    private lateinit var btnShowReport: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvCategoryTotals: TextView
    private lateinit var btnAddExpense: Button

    private val firestore = FirebaseFirestore.getInstance()
    private val getTotalsUseCase = GetCategoryTotalsUseCase(firestore)
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private lateinit var adapter: ExpenseAdapter

    private var startDate: Date = Calendar.getInstance().apply {
        add(Calendar.MONTH, -1)
    }.time

    private var endDate: Date = Date()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_report, container, false)

        tvStartDate = view.findViewById(R.id.tvStartDate)
        tvEndDate = view.findViewById(R.id.tvEndDate)
        btnPickStartDate = view.findViewById(R.id.btnPickStartDate)
        btnPickEndDate = view.findViewById(R.id.btnPickEndDate)
        btnShowReport = view.findViewById(R.id.btnShowReport)
        recyclerView = view.findViewById(R.id.recyclerViewExpenses)
        tvCategoryTotals = view.findViewById(R.id.tvCategoryTotals)
        btnAddExpense = view.findViewById(R.id.btnAddExpense)

        tvStartDate.text = dateFormatter.format(startDate)
        tvEndDate.text = dateFormatter.format(endDate)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ExpenseAdapter(emptyList())
        recyclerView.adapter = adapter

        btnPickStartDate.setOnClickListener { pickDate(true) }
        btnPickEndDate.setOnClickListener { pickDate(false) }
        btnShowReport.setOnClickListener { loadReport() }
        btnAddExpense.setOnClickListener {
            findNavController().navigate(R.id.action_reportFragment_to_addExpenseFragment)
        }

        return view
    }

    private fun pickDate(isStartDate: Boolean) {
        val calendar = Calendar.getInstance().apply {
            time = if (isStartDate) startDate else endDate
        }

        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                calendar.set(year, month, day)
                if (isStartDate) {
                    startDate = calendar.time
                    tvStartDate.text = dateFormatter.format(startDate)
                } else {
                    endDate = calendar.time
                    tvEndDate.text = dateFormatter.format(endDate)
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadReport() {
        if (startDate.after(endDate)) {
            Toast.makeText(requireContext(), "Start date must be before end date", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val expensesSnapshot = firestore.collection("expenses")
                    .whereGreaterThanOrEqualTo("date", startDate)
                    .whereLessThanOrEqualTo("date", endDate)
                    .get()
                    .await()

                val expenses = expensesSnapshot.toObjects(Expense::class.java)
                val totals = getTotalsUseCase.getTotals(startDate, endDate)

                launch(Dispatchers.Main) {
                    adapter.updateData(expenses)

                    val totalText = StringBuilder()
                    totalText.append("Total per category:\n")
                    for ((category, total) in totals) {
                        totalText.append("- $category: $${"%.2f".format(total)}\n")
                    }
                    tvCategoryTotals.text = totalText.toString()
                }

            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to load report: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
