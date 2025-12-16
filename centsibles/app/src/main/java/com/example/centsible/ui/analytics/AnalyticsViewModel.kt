package com.example.centsible.ui.analytics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.centsible.data.model.Expense
import com.example.centsible.data.model.Category
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SharedAnalyticsViewModel(application: Application) : AndroidViewModel(application) {

    private val firestore = FirebaseFirestore.getInstance()

    // Expenses
    private val _expenses = MutableLiveData<List<Expense>>()
    val expenses: LiveData<List<Expense>> = _expenses

    // Categories
    private val _categories = MutableLiveData<List<Category>>()
    val categories: LiveData<List<Category>> = _categories

    init {
        fetchExpenses()
        fetchCategories()
    }

    private fun fetchExpenses() {
        viewModelScope.launch {
            try {
                val snapshot = firestore.collection("expenses").get().await()
                val expenseList = snapshot.toObjects(Expense::class.java)
                _expenses.value = expenseList
            } catch (e: Exception) {
                _expenses.value = emptyList()
            }
        }
    }

    private fun fetchCategories() {
        viewModelScope.launch {
            try {
                val snapshot = firestore.collection("categories").get().await()
                val categoryList = snapshot.toObjects(Category::class.java)
                _categories.value = categoryList
            } catch (e: Exception) {
                _categories.value = emptyList()
            }
        }
    }
}

