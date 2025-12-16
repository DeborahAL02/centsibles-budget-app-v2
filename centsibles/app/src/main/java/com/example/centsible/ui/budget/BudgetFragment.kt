package com.example.centsible.ui.budget

import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.centsible.R
import com.example.centsible.data.MonthlyGoal
import com.example.centsible.data.BudgetEntry
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch


class BudgetFragment : Fragment() {

    private lateinit var amountEditText: EditText
    private lateinit var categoryEditText: EditText
    private lateinit var categorySpinner: Spinner
    private lateinit var monthSpinner: Spinner
    private lateinit var tableLayout: TableLayout
    private lateinit var addButton: Button

    // Monthly Goals UI elements
    private lateinit var spinnerGoalMonth: Spinner
    private lateinit var editTextMinGoal: EditText
    private lateinit var editTextMaxGoal: EditText
    private lateinit var buttonSaveGoals: Button
    private lateinit var tableLayoutGoals: TableLayout

    private val categories = mutableListOf("Food", "Rent", "Transport", "Utilities")
    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_budget, container, false)

        // Budget entry UI refs
        amountEditText = view.findViewById(R.id.editTextAmount)
        categoryEditText = view.findViewById(R.id.editTextCategory)
        categorySpinner = view.findViewById(R.id.spinnerCategory)
        monthSpinner = view.findViewById(R.id.spinnerMonth)
        tableLayout = view.findViewById(R.id.tableLayout)
        addButton = view.findViewById(R.id.buttonAdd)

        // Monthly goals UI refs
        spinnerGoalMonth = view.findViewById(R.id.spinnerGoalMonth)
        editTextMinGoal = view.findViewById(R.id.editTextMinGoal)
        editTextMaxGoal = view.findViewById(R.id.editTextMaxGoal)
        buttonSaveGoals = view.findViewById(R.id.buttonSaveGoals)
        tableLayoutGoals = view.findViewById(R.id.tableLayoutGoals)

        // Set adapters
        categorySpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categories)
        monthSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, months)
        spinnerGoalMonth.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, months)

        // Button listeners
        addButton.setOnClickListener { addEntry() }
        buttonSaveGoals.setOnClickListener { saveMonthlyGoal() }

        // Load existing data
        loadEntries()
        loadMonthlyGoals()

        return view
    }

    private fun addEntry() {
        val amount = amountEditText.text.toString().toDoubleOrNull()
        if (amount == null) {
            Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show()
            return
        }

        val category = if (categoryEditText.text.isNotBlank())
            categoryEditText.text.toString()
        else
            categorySpinner.selectedItem.toString()

        if (!categories.contains(category)) {
            categories.add(category)
            categorySpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categories)
        }

        val month = monthSpinner.selectedItem.toString()

        val entry = hashMapOf(
            "category" to category,
            "month" to month,
            "budget" to amount,
            "spent" to 0.0,
            "remaining" to amount
        )

        lifecycleScope.launch {
            try {
                db.collection("budget_entries").add(entry).await()
                loadEntries()
                amountEditText.text.clear()
                categoryEditText.text.clear()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error adding entry: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadEntries() {
        lifecycleScope.launch {
            try {
                val snapshot = db.collection("budget_entries").get().await()
                val entries = snapshot.documents.mapNotNull { doc ->
                    val category = doc.getString("category") ?: return@mapNotNull null
                    val month = doc.getString("month") ?: return@mapNotNull null
                    val budget = doc.getDouble("budget") ?: 0.0
                    val spent = doc.getDouble("spent") ?: 0.0
                    val remaining = doc.getDouble("remaining") ?: 0.0
                    BudgetEntry(doc.id, category, month, budget, spent, remaining)
                }
                displayEntries(entries)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading entries: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayEntries(entries: List<BudgetEntry>) {
        requireActivity().runOnUiThread {
            while (tableLayout.childCount > 1) {
                tableLayout.removeViewAt(1)
            }

            val grouped = entries.groupBy { it.month }

            months.forEach { month ->
                grouped[month]?.let { monthEntries ->
                    // Header for the month
                    val header = TableRow(requireContext())
                    val headerCell = TextView(requireContext())
                    headerCell.text = month
                    headerCell.textSize = 18f
                    headerCell.setPadding(8, 8, 8, 8)
                    header.addView(headerCell)
                    tableLayout.addView(header)

                    // Entries for the month
                    for (entry in monthEntries) {
                        val row = TableRow(requireContext())
                        row.addView(createCell(entry.month))
                        row.addView(createCell(entry.category))
                        row.addView(createCell("%.2f".format(entry.budget)))
                        row.addView(createCell("%.2f".format(entry.spent)))
                        row.addView(createCell("%.2f".format(entry.remaining)))
                        tableLayout.addView(row)
                    }
                }
            }
        }
    }

    private fun createCell(text: String): TextView {
        val tv = TextView(requireContext())
        tv.text = text
        tv.setPadding(8, 4, 8, 4)
        return tv
    }

    // ============================
    // Monthly Goals Section
    // ============================

    private fun saveMonthlyGoal() {
        val month = spinnerGoalMonth.selectedItem.toString()
        val minGoal = editTextMinGoal.text.toString().toDoubleOrNull()
        val maxGoal = editTextMaxGoal.text.toString().toDoubleOrNull()

        if (minGoal == null || maxGoal == null) {
            Toast.makeText(requireContext(), "Enter valid min and max goals", Toast.LENGTH_SHORT).show()
            return
        }

        if (minGoal > maxGoal) {
            Toast.makeText(requireContext(), "Min goal cannot be greater than max goal", Toast.LENGTH_SHORT).show()
            return
        }

        val goalEntry = hashMapOf(
            "month" to month,
            "minGoal" to minGoal,
            "maxGoal" to maxGoal
        )

        lifecycleScope.launch {
            try {
                // Save or update monthly goal by month (replace or add)
                val goalsCollection = db.collection("monthly_goals")
                val existing = goalsCollection.whereEqualTo("month", month).get().await()
                if (!existing.isEmpty) {
                    // Update existing doc
                    val docId = existing.documents[0].id
                    goalsCollection.document(docId).set(goalEntry).await()
                } else {
                    // Add new doc
                    goalsCollection.add(goalEntry).await()
                }

                Toast.makeText(requireContext(), "Monthly goal saved", Toast.LENGTH_SHORT).show()
                editTextMinGoal.text.clear()
                editTextMaxGoal.text.clear()
                loadMonthlyGoals()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error saving goals: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadMonthlyGoals() {
        lifecycleScope.launch {
            try {
                val snapshot = db.collection("monthly_goals").get().await()
                val goals = snapshot.documents.mapNotNull { doc ->
                    val month = doc.getString("month") ?: return@mapNotNull null
                    val minGoal = doc.getDouble("minGoal") ?: 0.0
                    val maxGoal = doc.getDouble("maxGoal") ?: 0.0
                    MonthlyGoal(doc.id, month, minGoal, maxGoal)
                }
                displayMonthlyGoals(goals)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading monthly goals: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayMonthlyGoals(goals: List<MonthlyGoal>) {
        requireActivity().runOnUiThread {
            while (tableLayoutGoals.childCount > 1) {
                tableLayoutGoals.removeViewAt(1)
            }

            goals.sortedBy { months.indexOf(it.month) }.forEach { goal ->
                val row = TableRow(requireContext())
                row.addView(createCell(goal.month))
                row.addView(createCell("%.2f".format(goal.minGoal)))
                row.addView(createCell("%.2f".format(goal.maxGoal)))
                tableLayoutGoals.addView(row)
            }
        }
    }


}
