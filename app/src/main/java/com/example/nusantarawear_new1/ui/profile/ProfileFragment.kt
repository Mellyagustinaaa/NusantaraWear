package com.example.nusantarawear_new1.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.UserRole
import com.example.nusantarawear_new1.databinding.FragmentProfileBinding
import com.example.nusantarawear_new1.ui.auth.LoginActivity
import com.example.nusantarawear_new1.ui.product.AddProductActivity
import com.example.nusantarawear_new1.utils.AccessControl
import com.example.nusantarawear_new1.utils.FormatUtils
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()
    private val productViewModel: ProductViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        renderRoleInfo(SessionManager.getCurrentRole())
        authViewModel.loadUserProfile()
        observeViewModels()
        setupClickListeners()
        MicroInteractions.applyButtonPressAnimation(
            binding.btnLogout,
            binding.btnRolePrimaryAction,
            binding.btnSellerAddProduct
        )
    }

    private fun renderRoleInfo(role: UserRole) {
        val isSeller = role == UserRole.SELLER
        binding.tvProfileRoleBadge.text = if (isSeller) {
            "Akun Penjual • Akses Penuh"
        } else {
            "Akun Pembeli • Mode Belanja"
        }
        binding.tvInfoRole.text = if (isSeller) {
            "${role.label} (Kelola & Jual Produk)"
        } else {
            "${role.label} (Jelajah & Pesan Produk)"
        }
        binding.tvLabelInfoAddress.text = if (isSeller) {
            getString(R.string.label_seller_address)
        } else {
            getString(R.string.label_buyer_address)
        }
        binding.tvInfoAddress.text = SessionManager.getCurrentAddress().ifBlank { "Belum diisi" }
        binding.btnRolePrimaryAction.text = if (isSeller) {
            "Pesanan Masuk"
        } else {
            "Pesanan & Favorit Saya"
        }
        binding.btnSellerAddProduct.visibility = if (isSeller) View.VISIBLE else View.GONE
    }

    private fun observeViewModels() {
        authViewModel.userProfileState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Success -> {
                    val user = state.data
                    binding.tvProfileName.text = user.nama
                    binding.tvProfileEmail.text = user.email
                    binding.tvInfoName.text = user.nama
                    binding.tvInfoEmail.text = user.email
                    binding.tvInfoAddress.text = user.alamat.ifBlank { "Belum diisi" }
                    binding.tvInfoUid.text = user.uid
                    binding.tvInfoCreatedAt.text = FormatUtils.formatDate(user.createdAt)
                    binding.tvAvatarInitial.text = extractInitials(user.nama)
                    renderRoleInfo(user.userRole)
                }
                is UiState.Error -> {
                    binding.tvProfileName.text = "Pengguna NusantaraWear"
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }

        productViewModel.productsState.observe(viewLifecycleOwner) { state ->
            if (state is UiState.Success) {
                binding.tvInfoTotalProducts.text = "${state.data.size} Produk Terdaftar"
            }
        }
    }

    private fun extractInitials(name: String): String {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.ROOT)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "NW"
        }
    }

    private fun setupClickListeners() {
        binding.btnEditAddress.setOnClickListener {
            showEditAddressDialog()
        }
        binding.btnRolePrimaryAction.setOnClickListener {
            showRoleSummaryDialog()
        }
        binding.btnSellerAddProduct.setOnClickListener {
            if (AccessControl.guardSellerAction(requireContext())) {
                startActivity(Intent(requireContext(), AddProductActivity::class.java))
            }
        }
        binding.btnLogout.setOnClickListener {
            showLogoutConfirmationDialog()
        }
    }

    private fun showEditAddressDialog() {
        val currentAddr = SessionManager.getCurrentAddress()
        val input = com.google.android.material.textfield.TextInputEditText(requireContext()).apply {
            hint = getString(R.string.hint_address)
            setText(currentAddr)
            setSelection(currentAddr.length)
            setPadding(48, 32, 48, 32)
        }
        val title = if (SessionManager.isSeller()) {
            "Ubah Alamat Toko / Penjual"
        } else {
            "Ubah Alamat Pengiriman"
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val newAddr = input.text?.toString()?.trim().orEmpty()
                if (newAddr.isEmpty()) {
                    Toast.makeText(requireContext(), "Alamat tidak boleh kosong.", Toast.LENGTH_SHORT).show()
                } else {
                    authViewModel.updateAddress(newAddr) { ok ->
                        binding.tvInfoAddress.text = newAddr
                        Toast.makeText(
                            requireContext(),
                            if (ok) "Alamat berhasil diperbarui." else "Alamat disimpan secara lokal.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun showRoleSummaryDialog() {
        val orders = SessionManager.getRecordedOrders()
        if (SessionManager.isSeller()) {
            val message = if (orders.isEmpty()) {
                "Belum ada pesanan masuk dari pembeli."
            } else {
                orders.joinToString("\n\n") { "• $it" }
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Daftar Pesanan Masuk (${orders.size})")
                .setMessage(message)
                .setPositiveButton("Tutup", null)
                .show()
        } else {
            val favCount = SessionManager.getFavoriteIds().size
            val orderText = if (orders.isEmpty()) {
                "Belum ada pesanan yang dibuat."
            } else {
                orders.joinToString("\n") { "• $it" }
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Aktivitas Pembeli")
                .setMessage("Produk Favorit Tersimpan: $favCount item\n\nRiwayat Pesanan (${orders.size}):\n$orderText")
                .setPositiveButton("Tutup", null)
                .show()
        }
    }

    private fun showLogoutConfirmationDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.logout_confirm_title))
            .setMessage(getString(R.string.logout_confirm_message))
            .setPositiveButton(getString(R.string.action_yes)) { _, _ ->
                authViewModel.logout()
                Toast.makeText(
                    requireContext(),
                    "Anda telah keluar dari sesi akun.",
                    Toast.LENGTH_SHORT
                ).show()
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                activity?.finish()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
