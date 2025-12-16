package com.example.centsible.ui.expense

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import com.example.centsible.R
import com.example.centsible.data.model.Category
import com.example.centsible.repository.FirestoreCategoryRepository
import java.util.*

class CategoryFragment : Fragment() {
    private val repo = FirestoreCategoryRepository(FirebaseFirestore.getInstance())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_category, container, false)

        val categoryNameInput = view.findViewById<EditText>(R.id.editTextCategoryName)
        val saveButton = view.findViewById<Button>(R.id.buttonSaveCategory)

        saveButton.setOnClickListener {
            val name = categoryNameInput.text.toString()
            if (name.isNotBlank()) {
                val category = Category(id = UUID.randomUUID().toString(), name = name)
                lifecycleScope.launch {
                    val result = repo.addCategory(category)
                    if (result.isSuccess) {
                        Toast.makeText(requireContext(), "Category added!", Toast.LENGTH_SHORT).show()
                        categoryNameInput.text.clear()
                    } else {
                        Toast.makeText(requireContext(), "Failed to add category.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        return view
    }
}