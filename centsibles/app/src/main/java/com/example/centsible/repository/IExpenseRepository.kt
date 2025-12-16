package com.example.centsible.repository

import com.example.centsible.data.model.Expense
import java.util.Date

interface IExpenseRepository {
    suspend fun addExpense(expense: Expense): Result<Unit>
    suspend fun getExpenses(startDate: Date, endDate: Date): Result<List<Expense>>
}