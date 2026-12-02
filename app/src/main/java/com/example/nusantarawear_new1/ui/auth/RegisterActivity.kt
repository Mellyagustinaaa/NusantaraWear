package com.example.nusantarawear_new1.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.nusantarawear_new1.MainActivity
import com.example.nusantarawear_new1.databinding.ActivityRegisterBinding
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInputListeners()
        setupClickListeners()
        observeAuthState()
    }

    private fun setupInputListeners() {
        binding.etFullName.doAfterTextChanged {
            binding.tilFullName.error = null
            binding.cardRegisterError.visibility = View.GONE
        }
        binding.etEmailRegister.doAfterTextChanged {
            binding.tilEmailRegister.error = null
            binding.cardRegisterError.visibility = View.GONE
        }
        binding.etPasswordRegister.doAfterTextChanged {
            binding.tilPasswordRegister.error = null
            binding.cardRegisterError.visibility = View.GONE
        }
        binding.etConfirmPassword.doAfterTextChanged {
            binding.tilConfirmPassword.error = null
            binding.cardRegisterError.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            validateAndRegister()
        }

        binding.btnGoToLogin.setOnClickListener {
            finish()
        }
    }

    private fun validateAndRegister() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmailRegister.text?.toString()?.trim().orEmpty()
        val password = binding.etPasswordRegister.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        binding.tilFullName.error = null
        binding.tilEmailRegister.error = null
        binding.tilPasswordRegister.error = null
        binding.tilConfirmPassword.error = null
        binding.cardRegisterError.visibility = View.GONE

        var isValid = true

        if (fullName.isEmpty()) {
            binding.tilFullName.error = "Nama lengkap tidak boleh kosong"
            isValid = false
        }

        if (email.isEmpty()) {
            binding.tilEmailRegister.error = "Alamat email tidak boleh kosong"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmailRegister.error = "Format alamat email tidak valid"
            isValid = false
        }

        if (password.isEmpty()) {
            binding.tilPasswordRegister.error = "Kata sandi tidak boleh kosong"
            isValid = false
        } else if (password.length < 8) {
            binding.tilPasswordRegister.error = "Kata sandi minimal 8 karakter"
            isValid = false
        }

        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = "Konfirmasi kata sandi wajib diisi"
            isValid = false
        } else if (confirmPassword != password) {
            binding.tilConfirmPassword.error = "Konfirmasi kata sandi harus sama dengan kata sandi"
            isValid = false
        }

        if (!isValid) return

        if (!NetworkUtils.isNetworkAvailable(this)) {
            showError("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi.")
            return
        }

        authViewModel.register(fullName, email, password)
    }

    private fun observeAuthState() {
        authViewModel.authState.observe(this) { state ->
            when (state) {
                is UiState.Idle -> {
                    setLoading(false)
                }
                is UiState.Loading -> {
                    setLoading(true)
                    binding.cardRegisterError.visibility = View.GONE
                }
                is UiState.Success -> {
                    setLoading(false)
                    Toast.makeText(
                        this,
                        "Pendaftaran berhasil! Selamat datang di NusantaraWear, ${state.data.nama}.",
                        Toast.LENGTH_SHORT
                    ).show()
                    authViewModel.resetAuthState()
                    val intent = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is UiState.Error -> {
                    setLoading(false)
                    showError(state.message)
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressRegister.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !isLoading
        binding.btnRegister.text = if (isLoading) "" else "Daftar Sekarang"
        binding.btnGoToLogin.isEnabled = !isLoading
        binding.etFullName.isEnabled = !isLoading
        binding.etEmailRegister.isEnabled = !isLoading
        binding.etPasswordRegister.isEnabled = !isLoading
        binding.etConfirmPassword.isEnabled = !isLoading
    }

    private fun showError(message: String) {
        binding.tvRegisterError.text = message
        binding.cardRegisterError.visibility = View.VISIBLE
    }
}

