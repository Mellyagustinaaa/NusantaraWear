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
import com.example.nusantarawear_new1.databinding.FragmentProfileBinding
import com.example.nusantarawear_new1.ui.auth.LoginActivity
import com.example.nusantarawear_new1.utils.FormatUtils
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

        authViewModel.loadUserProfile()
        observeViewModels()
        setupClickListeners()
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
                    binding.tvInfoUid.text = user.uid
                    binding.tvInfoCreatedAt.text = FormatUtils.formatDate(user.createdAt)
                    binding.tvAvatarInitial.text = extractInitials(user.nama)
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
        binding.btnLogout.setOnClickListener {
            showLogoutConfirmationDialog()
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

