package com.example.centsible.ui.expense

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.centsible.R
import com.example.centsible.data.model.Expense
import com.example.centsible.data.model.Category
import java.text.SimpleDateFormat
import java.util.*



class AddExpenseFragment : Fragment() {

    private lateinit var etDescription: EditText
    private lateinit var etAmount: EditText
    private lateinit var tvSelectedDate: TextView
    private lateinit var btnPickDate: Button
    private lateinit var btnSubmitExpense: Button
    private lateinit var spinnerCategory: Spinner
    private lateinit var btnAddCategory: Button
    private lateinit var btnShowReport: Button

    private var selectedDate: Date = Date()
    private val firestore = FirebaseFirestore.getInstance()
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    private var categories = listOf<Category>()
    private var selectedCategoryId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_add_expense, container, false)

        etDescription = view.findViewById(R.id.etDescription)
        etAmount = view.findViewById(R.id.etAmount)
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate)
        btnPickDate = view.findViewById(R.id.btnPickDate)
        btnSubmitExpense = view.findViewById(R.id.btnSubmitExpense)
        spinnerCategory = view.findViewById(R.id.spinnerCategory)
        btnAddCategory = view.findViewById(R.id.btnAddCategory)
        btnShowReport = view.findViewById(R.id.btnShowReport)

        tvSelectedDate.text = dateFormatter.format(selectedDate)

        btnPickDate.setOnClickListener {
            val calendar = Calendar.getInstance().apply { time = selectedDate }

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    calendar.set(year, month, day)
                    selectedDate = calendar.time
                    tvSelectedDate.text = dateFormatter.format(selectedDate)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnAddCategory.setOnClickListener {
            showAddCategoryDialog()
        }

        btnShowReport.setOnClickListener {
            findNavController().navigate(R.id.action_addExpenseFragment_to_reportFragment)
        }


        loadCategories()

        btnSubmitExpense.setOnClickListener {
            val description = etDescription.text.toString().trim()
            val amountText = etAmount.text.toString().trim()
            val categoryId = selectedCategoryId

            if (description.isEmpty() || amountText.isEmpty() || categoryId.isNullOrEmpty()) {
                Toast.makeText(requireContext(), "Fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amount = amountText.toDoubleOrNull()
            if (amount == null || amount <= 0.0) {
                Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val expense = Expense(
                        id = UUID.randomUUID().toString(),
                        description = description,
                        amount = amount,
                        categoryId = categoryId,
                        date = selectedDate,
                    )
                    firestore.collection("expenses").document(expense.id).set(expense).await()

                    launch(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Expense saved", Toast.LENGTH_SHORT).show()
                        etDescription.text.clear()
                        etAmount.text.clear()
                        tvSelectedDate.text = dateFormatter.format(Date())
                        selectedDate = Date()
                        spinnerCategory.setSelection(0)
                    }
                } catch (e: Exception) {
                    launch(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        return view
    }

    private fun loadCategories() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val snapshot = firestore.collection("categories").get().await()
                categories = snapshot.toObjects(Category::class.java)
                val categoryNames = categories.map { it.name }

                launch(Dispatchers.Main) {
                    val adapter = ArrayAdapter(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        categoryNames
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinnerCategory.adapter = adapter

                    spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parent: AdapterView<*>, view: View?, position: Int, id: Long
                        ) {
                            selectedCategoryId = categories[position].id
                        }

                        override fun onNothingSelected(parent: AdapterView<*>) {
                            selectedCategoryId = null
                        }
                    }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Failed to load categories: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showAddCategoryDialog() {
        val input = EditText(requireContext())
        input.hint = "Category name"

        AlertDialog.Builder(requireContext())
            .setTitle("Add New Category")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    addNewCategory(name)
                } else {
                    Toast.makeText(requireContext(), "Name cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addNewCategory(name: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val id = UUID.randomUUID().toString()
                val category = Category(id = id, name = name)
                firestore.collection("categories").document(id).set(category).await()

                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Category added", Toast.LENGTH_SHORT).show()
                    loadCategories()
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Error adding category: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
