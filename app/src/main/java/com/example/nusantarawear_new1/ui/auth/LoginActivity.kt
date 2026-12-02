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
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.UserRole
import com.example.nusantarawear_new1.databinding.ActivityLoginBinding
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels()
    private var selectedRole: UserRole = UserRole.BUYER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pertahankan sesi login & peran meskipun aplikasi ditutup
        if (authViewModel.isUserLoggedIn()) {
            navigateToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRoleToggle()
        setupInputListeners()
        setupClickListeners()
        setupMicroInteractions()
        observeAuthState()
    }

    private fun setupRoleToggle() {
        binding.toggleRole.check(R.id.btnRoleBuyer)
        binding.toggleRole.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                selectedRole = if (checkedId == R.id.btnRoleSeller) {
                    UserRole.SELLER
                } else {
                    UserRole.BUYER
                }
                binding.cardAuthError.visibility = View.GONE
            }
        }
    }

    private fun setupMicroInteractions() {
        MicroInteractions.applyButtonPressAnimation(
            binding.btnLogin,
            binding.btnGoToRegister,
            binding.btnRoleBuyer,
            binding.btnRoleSeller
        )
    }

    private fun setupInputListeners() {
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            binding.cardAuthError.visibility = View.GONE
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            binding.cardAuthError.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            validateAndLogin()
        }

        binding.btnGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun validateAndLogin() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.cardAuthError.visibility = View.GONE

        var isValid = true

        if (email.isEmpty()) {
            binding.tilEmail.error = "Alamat email tidak boleh kosong"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Format alamat email tidak valid"
            isValid = false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Kata sandi tidak boleh kosong"
            isValid = false
        } else if (password.length < 8) {
            binding.tilPassword.error = "Kata sandi minimal 8 karakter"
            isValid = false
        }

        if (!isValid) return

        if (!NetworkUtils.isNetworkAvailable(this)) {
            showError("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi.")
            return
        }

        authViewModel.login(email, password, selectedRole)
    }

    private fun observeAuthState() {
        authViewModel.authState.observe(this) { state ->
            when (state) {
                is UiState.Idle -> {
                    setLoading(false)
                }
                is UiState.Loading -> {
                    setLoading(true)
                    binding.cardAuthError.visibility = View.GONE
                }
                is UiState.Success -> {
                    setLoading(false)
                    Toast.makeText(
                        this,
                        "Selamat datang, ${state.data.nama} (${state.data.userRole.label})!",
                        Toast.LENGTH_SHORT
                    ).show()
                    authViewModel.resetAuthState()
                    navigateToMain()
                }
                is UiState.Error -> {
                    setLoading(false)
                    showError(state.message)
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressLogin.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.animate().alpha(if (isLoading) 0.72f else 1f).setDuration(150L).start()
        binding.btnLogin.text = if (isLoading) "" else getString(R.string.btn_login)
        binding.btnGoToRegister.isEnabled = !isLoading
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.btnRoleBuyer.isEnabled = !isLoading
        binding.btnRoleSeller.isEnabled = !isLoading
    }

    private fun showError(message: String) {
        binding.tvAuthError.text = message
        binding.cardAuthError.visibility = View.VISIBLE
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
