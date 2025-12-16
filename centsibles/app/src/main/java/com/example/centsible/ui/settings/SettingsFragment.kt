package com.example.centsible.ui.settings

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import com.example.centsible.R
import com.example.centsible.SignInActivity
import com.google.android.material.button.MaterialButton


class SettingsFragment : Fragment() {

    private lateinit var viewModel: SettingsViewModel

    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnSaveChanges: Button
    private lateinit var btnLogout: Button

    private lateinit var tvCurrency: TextView
    private lateinit var btnChangeCurrency: MaterialButton

    private val currencyNames = arrayOf("Dollar ($)", "Euro (€)","ZAR(R)")
    private val currencySymbols = arrayOf("$", "€","R")


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(this)[SettingsViewModel::class.java]

        etUsername = view.findViewById(R.id.etUsername)
        etEmail = view.findViewById(R.id.etEmail)
        etPassword = view.findViewById(R.id.etPassword)
        btnSaveChanges = view.findViewById(R.id.btnEditProfile)
        btnLogout = view.findViewById(R.id.btnLogout)

        // Disable username editing (assuming you want to keep this disabled)
        etUsername.isEnabled = false

        // Load current user data into fields
        viewModel.userEmail.observe(viewLifecycleOwner) { email ->
            etUsername.setText(email)  // Show username/email as readonly
            etEmail.setText(email)     // Editable email field
        }
        // --- Add these for currency ---
        tvCurrency = view.findViewById(R.id.tvCurrency)
        btnChangeCurrency = view.findViewById(R.id.btnChangeCurrency)

        viewModel.currency.observe(viewLifecycleOwner) { symbol ->
            tvCurrency.text = "Currency: $symbol"
        }

        btnChangeCurrency.setOnClickListener {
            showCurrencyDialog()
        }

        btnSaveChanges.setOnClickListener {
            val newEmail = etEmail.text.toString().trim()
            val newPassword = etPassword.text.toString()

            // Basic validation
            if (newEmail.isEmpty()) {
                Toast.makeText(requireContext(), "Email cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (newPassword.isNotEmpty() && newPassword.length < 6) {
                Toast.makeText(requireContext(), "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Update email first
            viewModel.updateEmail(newEmail) { emailSuccess, emailMessage ->
                if (emailSuccess) {
                    Toast.makeText(requireContext(), "Email updated", Toast.LENGTH_SHORT).show()
                    // Then update password (if provided)
                    if (newPassword.isNotEmpty()) {
                        viewModel.updatePassword(newPassword) { pwdSuccess, pwdMessage ->
                            if (pwdSuccess) {
                                Toast.makeText(requireContext(), "Password updated", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(requireContext(), pwdMessage ?: "Failed to update password", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                } else {
                    Toast.makeText(requireContext(), emailMessage ?: "Failed to update email", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnLogout.setOnClickListener {
            viewModel.logout()
            val intent = Intent(requireContext(), SignInActivity::class.java)
            startActivity(intent)
            requireActivity().finish()
        }

    }
    private fun showCurrencyDialog() {
        val currentSymbol = viewModel.currency.value ?: "$"
        val currentIndex = currencySymbols.indexOf(currentSymbol).takeIf { it >= 0 } ?: 0

        AlertDialog.Builder(requireContext())
            .setTitle("Select Currency")
            .setSingleChoiceItems(currencyNames, currentIndex) { dialog, which ->
                val selectedSymbol = currencySymbols[which]
                viewModel.updateCurrency(selectedSymbol)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}


