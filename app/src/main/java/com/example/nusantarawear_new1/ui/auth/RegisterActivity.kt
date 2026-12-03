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
import com.example.nusantarawear_new1.databinding.ActivityRegisterBinding
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels()
    private var selectedRole: UserRole = UserRole.BUYER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRoleToggle()
        setupInputListeners()
        setupClickListeners()
        setupMicroInteractions()
        observeAuthState()
    }

    private fun setupRoleToggle() {
        binding.toggleRoleRegister.check(R.id.btnRoleBuyerRegister)
        binding.toggleRoleRegister.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                selectedRole = if (checkedId == R.id.btnRoleSellerRegister) {
                    binding.tvRoleDescRegister.text = getString(R.string.role_seller_desc)
                    binding.tilWhatsAppRegister.visibility = View.VISIBLE
                    binding.tilAddressRegister.hint = getString(R.string.label_seller_address)
                    UserRole.SELLER
                } else {
                    binding.tvRoleDescRegister.text = getString(R.string.role_buyer_desc)
                    binding.tilWhatsAppRegister.visibility = View.GONE
                    binding.tilWhatsAppRegister.error = null
                    binding.tilAddressRegister.hint = getString(R.string.label_buyer_address)
                    UserRole.BUYER
                }
                binding.cardRegisterError.visibility = View.GONE
            }
        }
    }

    private fun setupMicroInteractions() {
        MicroInteractions.applyButtonPressAnimation(
            binding.btnRegister,
            binding.btnGoToLogin,
            binding.btnRoleBuyerRegister,
            binding.btnRoleSellerRegister
        )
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
        binding.etWhatsAppRegister.doAfterTextChanged {
            binding.tilWhatsAppRegister.error = null
            binding.cardRegisterError.visibility = View.GONE
        }
        binding.etAddressRegister.doAfterTextChanged {
            binding.tilAddressRegister.error = null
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
        val whatsapp = binding.etWhatsAppRegister.text?.toString()?.trim().orEmpty()
        val alamat = binding.etAddressRegister.text?.toString()?.trim().orEmpty()
        val password = binding.etPasswordRegister.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        binding.tilFullName.error = null
        binding.tilEmailRegister.error = null
        binding.tilWhatsAppRegister.error = null
        binding.tilAddressRegister.error = null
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

        if (selectedRole == UserRole.SELLER) {
            if (whatsapp.isEmpty()) {
                binding.tilWhatsAppRegister.error = "Nomor WhatsApp penjual wajib diisi"
                isValid = false
            } else if (!com.example.nusantarawear_new1.utils.WhatsAppHelper.isValid(whatsapp)) {
                binding.tilWhatsAppRegister.error = "Format nomor WhatsApp Indonesia tidak valid (contoh: 081234567890)"
                isValid = false
            }
        }

        if (alamat.isEmpty()) {
            binding.tilAddressRegister.error = if (selectedRole == UserRole.SELLER) {
                "Alamat toko / penjual wajib diisi"
            } else {
                "Alamat pengiriman wajib diisi"
            }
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

        authViewModel.register(fullName, email, password, selectedRole, whatsapp, alamat)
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
                        "Pendaftaran sebagai ${state.data.userRole.label} berhasil! Selamat datang, ${state.data.nama}.",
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
        binding.btnRegister.animate().alpha(if (isLoading) 0.72f else 1f).setDuration(150L).start()
        binding.btnRegister.text = if (isLoading) "" else getString(R.string.btn_register)
        binding.btnGoToLogin.isEnabled = !isLoading
        binding.etFullName.isEnabled = !isLoading
        binding.etEmailRegister.isEnabled = !isLoading
        binding.etPasswordRegister.isEnabled = !isLoading
        binding.etConfirmPassword.isEnabled = !isLoading
        binding.btnRoleBuyerRegister.isEnabled = !isLoading
        binding.btnRoleSellerRegister.isEnabled = !isLoading
    }

    private fun showError(message: String) {
        binding.tvRegisterError.text = message
        binding.cardRegisterError.visibility = View.VISIBLE
    }
}
