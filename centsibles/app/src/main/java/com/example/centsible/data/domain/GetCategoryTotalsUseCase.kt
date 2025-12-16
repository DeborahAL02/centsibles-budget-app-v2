// GetCategoryTotalsUseCase.kt
package com.example.centsible.data.domain

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.*

class GetCategoryTotalsUseCase(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    // Returns Map<CategoryName, totalAmount>
    suspend fun getTotals(startDate: Date, endDate: Date): Map<String, Double> {
        val expensesSnapshot = db.collection("expenses")
            .whereGreaterThanOrEqualTo("date", startDate)
            .whereLessThanOrEqualTo("date", endDate)
            .get()
            .await()

        val expenses = expensesSnapshot.toObjects(com.example.centsible.data.model.Expense::class.java)

        // Get categories to map categoryId -> name
        val categoriesSnapshot = db.collection("categories").get().await()
        val categories = categoriesSnapshot.toObjects(com.example.centsible.data.model.Category::class.java)
        val categoryMap = categories.associateBy { it.id }

        // Aggregate totals by category name
        val totals = mutableMapOf<String, Double>()
        for (expense in expenses) {
            val catName = categoryMap[expense.categoryId]?.name ?: "Unknown"
            totals[catName] = totals.getOrDefault(catName, 0.0) + expense.amount
        }
        return totals
    }
}
