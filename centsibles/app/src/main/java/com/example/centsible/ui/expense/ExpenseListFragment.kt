package com.example.centsible.ui.expense

import com.example.centsible.repository.FirestoreExpenseRepository

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import com.example.centsible.R
import java.text.SimpleDateFormat
import java.util.*
// class is used for displaying a list of expenses fitered by tyhe user
class ExpenseListFragment : Fragment() {
    private val repo = FirestoreExpenseRepository(FirebaseFirestore.getInstance())
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var startDate: Date = Date()
    private var endDate: Date = Date()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_expense_list, container, false)

        val dateButton = view.findViewById<Button>(R.id.buttonSelectDateRange)
        val listContainer = view.findViewById<LinearLayout>(R.id.expenseListContainer)

        dateButton.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                cal.set(y, m, d)
                startDate = cal.time

                DatePickerDialog(requireContext(), { _, y2, m2, d2 ->
                    cal.set(y2, m2, d2)
                    endDate = cal.time
                    loadExpenses(listContainer)
                }, y, m, d).show()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        return view
    }

    private fun loadExpenses(container: LinearLayout) {
        lifecycleScope.launch {
            val result = repo.getExpenses(startDate, endDate)
            container.removeAllViews()

            result.getOrNull()?.forEach { expense ->
                val tv = TextView(requireContext())
                tv.text = "${expense.description} - R${expense.amount}"
                tv.textSize = 16f
                container.addView(tv)
            } ?: run {
                val tv = TextView(requireContext())
                tv.text = "No expenses found for this period."
                tv.textSize = 16f
                container.addView(tv)
            }
        }
    }
}
