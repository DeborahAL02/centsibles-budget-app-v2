package com.example.centsible.data.model

import java.util.Date

data class Expense(
    val id: String = "",
    val description: String = "",
    val amount: Double = 0.0,
    val categoryId: String = "",
    val date: Date = Date(),

)