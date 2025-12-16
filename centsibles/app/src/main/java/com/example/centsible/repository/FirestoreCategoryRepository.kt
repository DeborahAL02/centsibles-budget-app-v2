package com.example.centsible.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.example.centsible.data.model.Category
import com.example.centsible.repository.ICategoryRepository

class FirestoreCategoryRepository(private val db: FirebaseFirestore) : ICategoryRepository {
    override suspend fun addCategory(category: Category): Result<Unit> = runCatching {
        db.collection("categories").document(category.id).set(category).await()
    }

    override suspend fun getCategories(): Result<List<Category>> = runCatching {
        val snapshot = db.collection("categories").get().await()
        snapshot.toObjects(Category::class.java)
    }
}