package com.example.centsible.data



data class BudgetEntry(
    val id: String = "",
    val category: String = "",
    val month: String = "",
    val budget: Double = 0.0,
    val spent: Double = 0.0,
    val remaining: Double = 0.0
)

