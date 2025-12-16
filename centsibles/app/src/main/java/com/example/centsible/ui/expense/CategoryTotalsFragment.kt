package com.example.centsible.ui.expense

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
import kotlinx.coroutines.launch
import com.example.centsible.R
import com.example.centsible.data.domain.GetCategoryTotalsUseCase
import java.text.SimpleDateFormat
import java.util.*
// used to display category total within a range
class CategoryTotalsFragment : Fragment() {

    private val useCase = GetCategoryTotalsUseCase()  // No argument constructor
    private var startDate: Date = Date()
    private var endDate: Date = Date()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_category_totals, container, false)

        val dateRangeButton = view.findViewById<Button>(R.id.buttonSelectTotalsDateRange)
        val totalsContainer = view.findViewById<LinearLayout>(R.id.totalsContainer)

        dateRangeButton.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                cal.set(y, m, d)
                startDate = cal.time

                DatePickerDialog(requireContext(), { _, y2, m2, d2 ->
                    cal.set(y2, m2, d2)
                    endDate = cal.time
                    showTotals(totalsContainer)
                }, y, m, d).show()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        return view
    }

    private fun showTotals(container: LinearLayout) {
        lifecycleScope.launch {
            val result = useCase.getTotals(startDate, endDate)

            container.removeAllViews()

            result.forEach { (category, total) ->
                val textView = TextView(requireContext())
                textView.text = "$category: R$total"
                textView.textSize = 16f
                container.addView(textView)
            }
        }
    }
}
