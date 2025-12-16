package com.example.centsible.data.storage

import android.net.Uri
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

class ImageStorageService(
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    suspend fun uploadImage(userId: String, imageUri: Uri): Result<String> = runCatching {
        try {
            val fileName = "expense_images/${userId}_${System.currentTimeMillis()}.jpg"
            val ref = storage.reference.child(fileName)

            Log.d("FirebaseUpload", "Uploading image to: $fileName")

            val uploadTask = ref.putFile(imageUri).await()

            Log.d("FirebaseUpload", "Upload successful: $uploadTask")

            val downloadUrl = ref.downloadUrl.await().toString()

            Log.d("FirebaseUpload", "Download URL: $downloadUrl")

            downloadUrl
        } catch (e: Exception) {
            Log.e("FirebaseUpload", "Upload failed", e)
            throw e
        }
    }
}
