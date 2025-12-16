package com.example.centsible.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.centsible.data.model.CategoryBudgetSummary
import com.example.centsible.ui.BadgeLevel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.FieldPath


class HomeViewModel : ViewModel() {

    private val firestore = FirebaseFirestore.getInstance()

    // Username LiveData
    private val _username = MutableLiveData<String>()
    val username: LiveData<String> get() = _username

    // Income, Expense, Balance
    private val _totalIncome = MutableLiveData<Double>(0.0)
    val totalIncome: LiveData<Double> get() = _totalIncome

    private val _totalExpense = MutableLiveData<Double>(0.0)
    val totalExpense: LiveData<Double> get() = _totalExpense

    private val _totalBalance = MutableLiveData<Double>(0.0)
    val totalBalance: LiveData<Double> get() = _totalBalance

    // Savings goals
    private val _minGoal = MutableLiveData<Double>(0.0)
    val minGoal: LiveData<Double> get() = _minGoal

    private val _maxGoal = MutableLiveData<Double>(0.0)
    val maxGoal: LiveData<Double> get() = _maxGoal

    // Badge list
    private val _badges = MutableLiveData<List<BadgeLevel>>(emptyList())
    val badges: LiveData<List<BadgeLevel>> get() = _badges

    // Category summaries for budgets
    private val _categorySummaries = MutableLiveData<List<CategoryBudgetSummary>>()
    val categorySummaries: LiveData<List<CategoryBudgetSummary>> get() = _categorySummaries

    // Loads the username from Firestore (example path: "users/{userId}")
    fun loadUsername(userId: String) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { doc ->
                val name = doc.getString("username") ?: "User"
                _username.postValue(name)
            }
            .addOnFailureListener {
                _username.postValue("User")
            }
    }

    // Loads all home data (example: incomes, expenses, goals)
    fun loadAllHomeData() {
        loadTotalIncome()
        loadTotalExpense()
        loadSavingsGoals()
        updateBalanceAndBadges()
    }

    private fun loadTotalIncome() {
        // Replace with your actual Firestore query
        firestore.collection("income")
            .get()
            .addOnSuccessListener { snapshot ->
                val total = snapshot.documents.sumOf { it.getDouble("amount") ?: 0.0 }
                _totalIncome.postValue(total)
                updateBalanceAndBadges()
            }
    }

    private fun loadTotalExpense() {
        // Replace with your actual Firestore query
        firestore.collection("expense")
            .get()
            .addOnSuccessListener { snapshot ->
                val total = snapshot.documents.sumOf { it.getDouble("amount") ?: 0.0 }
                _totalExpense.postValue(total)
                updateBalanceAndBadges()
            }
    }

    private fun loadSavingsGoals() {
        // Load min and max goals from Firestore (e.g., "monthly_goals/{userId}")
        // For demo, set fixed values or fetch them

        // Example: hardcoded for now
        _minGoal.postValue(1000.0)
        _maxGoal.postValue(5000.0)
    }

    // Update balance and badges based on current income and expense
    private fun updateBalanceAndBadges() {
        val income = _totalIncome.value ?: 0.0
        val expense = _totalExpense.value ?: 0.0
        val balance = income - expense
        _totalBalance.postValue(balance)

        val badgesList = mutableListOf<BadgeLevel>()
        if (balance >= 10000) badgesList.add(BadgeLevel.GOLD)
        else if (balance >= 5000) badgesList.add(BadgeLevel.SILVER)
        else if (balance >= 1000) badgesList.add(BadgeLevel.BRONZE)

        _badges.postValue(badgesList)
    }
    // Load all categories directly, no filtering by userId
    fun loadCategorySummaries() {
        firestore.collection("categories")
            .get()
            .addOnSuccessListener { snapshot ->
                val categories = snapshot.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val budget = doc.getDouble("budgetAmount") ?: 0.0
                    val spent = doc.getDouble("spentAmount") ?: 0.0
                    CategoryBudgetSummary(doc.id, name, budget, spent)
                }
                _categorySummaries.postValue(categories)
            }
            .addOnFailureListener {
                _categorySummaries.postValue(emptyList())
            }
    }




    fun loadCategoriesByIds(categoryIds: List<String>) {
        if (categoryIds.isEmpty()) {
            _categorySummaries.postValue(emptyList())
            return
        }

        firestore.collection("categories")
            .whereIn(FieldPath.documentId(), categoryIds.take(10))  // max 10 IDs per query
            .get()
            .addOnSuccessListener { snapshot ->
                val categories = snapshot.documents.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val budget = doc.getDouble("budgetAmount") ?: 0.0
                    val spent = doc.getDouble("spentAmount") ?: 0.0
                    CategoryBudgetSummary(doc.id, name, budget, spent)
                }
                _categorySummaries.postValue(categories)
            }
            .addOnFailureListener {
                _categorySummaries.postValue(emptyList())
            }
    }

}
