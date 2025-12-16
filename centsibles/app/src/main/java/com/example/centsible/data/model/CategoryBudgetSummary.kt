package com.example.centsible.data.model

data class CategoryBudgetSummary(
        val categoryId: String,
        val categoryName: String,
        val budgetAmount: Double,
        val spentAmount: Double
    ) {
        val remainingAmount: Double
            get() = (budgetAmount - spentAmount).coerceAtLeast(0.0)
    }
