package com.example.centsible.repository

import com.example.centsible.data.model.Category

interface ICategoryRepository {
    suspend fun addCategory(category: Category): Result<Unit>
    suspend fun getCategories(): Result<List<Category>>
}