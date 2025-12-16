package com.example.centsible.ui.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _userEmail = MutableLiveData<String>()
    val userEmail: LiveData<String> = _userEmail

    // New LiveData for username from Firestore
    private val _username = MutableLiveData<String>()
    val username: LiveData<String> = _username

    private val _currency = MutableLiveData<String>()
    val currency: LiveData<String> get() = _currency
    private val prefs = application.getSharedPreferences("user_settings", Context.MODE_PRIVATE)

    init {
        loadUserData()
        _currency.value = prefs.getString("currency", "$")
    }

    private fun loadUserData() {
        val user = auth.currentUser
        _userEmail.value = user?.email ?: "Unknown"
        // Fetch username from Firestore 'users' collection by user uid
        if (user != null) {
            firestore.collection("users")
                .document(user.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        val fetchedUsername = document.getString("username") ?: "Unknown"
                        _username.value = fetchedUsername
                    } else {
                        _username.value = "Unknown"
                    }
                }
                .addOnFailureListener {
                    _username.value = "Unknown"
                }
        } else {
            _username.value = "Unknown"
        }

    }
    @Suppress("DEPRECATION")
    fun updateEmail(newEmail: String, onComplete: (Boolean, String?) -> Unit) {
        val user: FirebaseUser? = auth.currentUser
        if (user != null) {
            user.updateEmail(newEmail)
                .addOnSuccessListener {
                    _userEmail.value = newEmail
                    onComplete(true, null)
                }
                .addOnFailureListener {
                    onComplete(false, it.message)
                }
        } else {
            onComplete(false, "User not logged in")
        }
    }

    fun updatePassword(newPassword: String, onComplete: (Boolean, String?) -> Unit) {
        val user = auth.currentUser
        if (user != null && newPassword.length >= 6) {
            user.updatePassword(newPassword)
                .addOnSuccessListener {
                    onComplete(true, null)
                }
                .addOnFailureListener {
                    onComplete(false, it.message)
                }
        } else {
            onComplete(false, "Invalid password or user not logged in")
        }
    }
    fun updateCurrency(symbol: String) {
        prefs.edit().putString("currency", symbol).apply()
        _currency.value = symbol
    }
    fun logout() {
        auth.signOut()
    }
}