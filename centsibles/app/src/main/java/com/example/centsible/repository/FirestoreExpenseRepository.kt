package com.example.centsible.repository

import com.example.centsible.data.model.Expense
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.example.centsible.repository.IExpenseRepository
import java.util.Date

class FirestoreExpenseRepository(private val db: FirebaseFirestore) : IExpenseRepository {
    override suspend fun addExpense(expense: Expense): Result<Unit> = runCatching {
        db.collection("expenses").document(expense.id).set(expense).await()
    }

    override suspend fun getExpenses(startDate: Date, endDate: Date): Result<List<Expense>> = runCatching {
        val snapshot = db.collection("expenses")
            .whereGreaterThanOrEqualTo("date", startDate)
            .whereLessThanOrEqualTo("date", endDate)
            .get()
            .await()
        snapshot.toObjects(Expense::class.java)
    }
}