package com.example.nusantarawear_new1.ui.home

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nusantarawear_new1.MainActivity
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.FragmentHomeBinding
import com.example.nusantarawear_new1.ui.product.AddProductActivity
import com.example.nusantarawear_new1.ui.product.EditProductActivity
import com.example.nusantarawear_new1.ui.product.ProductAdapter
import com.example.nusantarawear_new1.ui.product.ProductDetailActivity
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.SoundManager
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()
    private val productViewModel: ProductViewModel by activityViewModels()

    private lateinit var latestAdapter: ProductAdapter
    private lateinit var homeProductsAdapter: ProductAdapter

    private val crudActivityLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            productViewModel.fetchProducts()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupClickListeners()
        applyRoleBasedUi()
        observeViewModels()

        if (authViewModel.userProfileState.value is UiState.Idle) {
            authViewModel.loadUserProfile()
        }
        if (productViewModel.productsState.value is UiState.Idle) {
            productViewModel.fetchProducts()
        }
    }

    private fun applyRoleBasedUi() {
        val isSeller = SessionManager.isSeller()
        binding.btnEmptyAddProduct.visibility = if (isSeller) View.VISIBLE else View.GONE
        MicroInteractions.applyCardTouchFeedback(
            binding.cardBanner,
            binding.cardSoundToggle,
            binding.cardAvatarProfile
        )
        MicroInteractions.applyButtonPressAnimation(
            binding.btnExploreCatalog,
            binding.btnEmptyAddProduct,
            binding.btnRetryHome
        )
    }

    private fun setupRecyclerViews() {
        val isSeller = SessionManager.isSeller()
        latestAdapter = ProductAdapter(
            isHorizontal = true,
            isSeller = isSeller,
            onItemClick = { product -> openProductDetail(product) }
        )
        binding.rvLatestProducts.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = latestAdapter
        }

        val spanCount = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 3 else 2
        homeProductsAdapter = ProductAdapter(
            isHorizontal = false,
            isSeller = isSeller,
            onItemClick = { product -> openProductDetail(product) },
            onEditClick = { product -> openEditProduct(product) },
            onDeleteClick = { product -> confirmDeleteProduct(product) }
        )
        binding.rvHomeProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), spanCount)
            adapter = homeProductsAdapter
        }
    }

    private fun setupClickListeners() {
        updateSoundIcon()

        binding.cardSoundToggle.setOnClickListener {
            val isEnabled = SoundManager.toggleSound(requireContext())
            updateSoundIcon()
            val statusMsg = if (isEnabled) "Musik Nusantara diaktifkan" else "Musik Nusantara dinonaktifkan"
            Toast.makeText(requireContext(), statusMsg, Toast.LENGTH_SHORT).show()
        }

        binding.cardAvatarProfile.setOnClickListener {
            (activity as? MainActivity)?.navigateToProfile()
        }

        binding.btnExploreCatalog.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_ALL)
        }

        binding.tvSeeAllCategories.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_ALL)
        }

        binding.btnSeeAllLatest.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_ALL)
        }

        binding.btnSeeAllProducts.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_ALL)
        }

        binding.btnEmptyAddProduct.setOnClickListener {
            openAddProduct()
        }

        binding.btnRetryHome.setOnClickListener {
            productViewModel.fetchProducts()
        }

        // Navigasi kategori menuju katalog dengan filter aktif
        binding.chipHomePengantin.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_PAKAIAN_PENGANTIN)
        }
        binding.chipHomeFormal.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_PAKAIAN_FORMAL)
        }
        binding.chipHomePesta.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_PAKAIAN_PESTA)
        }
        binding.chipHomeUpacara.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_PAKAIAN_UPACARA)
        }
        binding.chipHomeBatik.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_BATIK)
        }
        binding.chipHomeTenun.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_TENUN)
        }
        binding.chipHomeSongket.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_SONGKET)
        }
        binding.chipHomeKebaya.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_KEBAYA)
        }
        binding.chipHomeEtnik.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_FASHION_ETNIK)
        }
        binding.chipHomeAksesoris.setOnClickListener {
            (activity as? MainActivity)?.navigateToCatalogWithCategory(Constants.CATEGORY_AKSESORIS)
        }
    }

    private fun observeViewModels() {
        authViewModel.userProfileState.observe(viewLifecycleOwner) { state ->
            if (state is UiState.Success) {
                binding.tvGreeting.text = "Halo, ${state.data.nama} (${state.data.userRole.label})!"
            }
        }

        productViewModel.latestProducts.observe(viewLifecycleOwner) { latest ->
            latestAdapter.submitList(latest)
        }

        productViewModel.productsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressBarHome.visibility = View.GONE
                    binding.layoutErrorHome.visibility = View.GONE
                    binding.layoutEmptyHome.visibility = View.GONE
                    binding.sectionLatestContainer.visibility = View.GONE
                    binding.layoutSkeletonHome.shimmerGridRoot.visibility = View.VISIBLE
                    binding.layoutSkeletonHome.shimmerGridRoot.startShimmer()
                }
                is UiState.Success -> {
                    binding.progressBarHome.visibility = View.GONE
                    binding.layoutSkeletonHome.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonHome.shimmerGridRoot.visibility = View.GONE
                    binding.layoutErrorHome.visibility = View.GONE
                    val products = state.data
                    if (products.isEmpty()) {
                        binding.layoutEmptyHome.visibility = View.VISIBLE
                        binding.sectionLatestContainer.visibility = View.GONE
                    } else {
                        binding.layoutEmptyHome.visibility = View.GONE
                        MicroInteractions.fadeInContent(binding.sectionLatestContainer)
                        homeProductsAdapter.submitList(products)
                    }
                }
                is UiState.Error -> {
                    binding.progressBarHome.visibility = View.GONE
                    binding.layoutSkeletonHome.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonHome.shimmerGridRoot.visibility = View.GONE
                    binding.layoutEmptyHome.visibility = View.GONE
                    binding.sectionLatestContainer.visibility = View.GONE
                    binding.layoutErrorHome.visibility = View.VISIBLE
                    binding.tvErrorHome.text = state.message
                }
                is UiState.Idle -> {
                    binding.progressBarHome.visibility = View.GONE
                    binding.layoutSkeletonHome.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonHome.shimmerGridRoot.visibility = View.GONE
                }
            }
        }

        productViewModel.crudActionState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Success -> {
                    Toast.makeText(requireContext(), state.data, Toast.LENGTH_SHORT).show()
                    productViewModel.resetCrudActionState()
                }
                is UiState.Error -> {
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                    productViewModel.resetCrudActionState()
                }
                else -> {}
            }
        }
    }

    private fun openAddProduct() {
        if (!SessionManager.isSeller()) {
            Toast.makeText(requireContext(), getString(R.string.access_denied_seller_only), Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(requireContext(), AddProductActivity::class.java)
        crudActivityLauncher.launch(intent)
    }

    private fun openProductDetail(product: Product) {
        val intent = Intent(requireContext(), ProductDetailActivity::class.java).apply {
            putExtra(Constants.EXTRA_PRODUCT_ID, product.id)
            putExtra(Constants.EXTRA_PRODUCT_NAME, product.namaProduk)
            putExtra(Constants.EXTRA_PRODUCT_ASAL_DAERAH, product.asalDaerah)
            putExtra(Constants.EXTRA_PRODUCT_DESC, product.deskripsi)
            putExtra(Constants.EXTRA_PRODUCT_PRICE, product.harga)
            putExtra(Constants.EXTRA_PRODUCT_CATEGORY, product.kategori)
            putExtra(Constants.EXTRA_PRODUCT_STOCK, product.stok)
            putExtra(Constants.EXTRA_PRODUCT_IMAGE_URL, product.imageUrl)
            putExtra(Constants.EXTRA_PRODUCT_CREATED_AT, product.createdAt)
            putExtra(Constants.EXTRA_PRODUCT_UPDATED_AT, product.updatedAt)
        }
        crudActivityLauncher.launch(intent)
    }

    private fun openEditProduct(product: Product) {
        if (!SessionManager.isSeller()) {
            Toast.makeText(requireContext(), getString(R.string.access_denied_seller_only), Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(requireContext(), EditProductActivity::class.java).apply {
            putExtra(Constants.EXTRA_PRODUCT_ID, product.id)
            putExtra(Constants.EXTRA_PRODUCT_NAME, product.namaProduk)
            putExtra(Constants.EXTRA_PRODUCT_DESC, product.deskripsi)
            putExtra(Constants.EXTRA_PRODUCT_PRICE, product.harga)
            putExtra(Constants.EXTRA_PRODUCT_CATEGORY, product.kategori)
            putExtra(Constants.EXTRA_PRODUCT_STOCK, product.stok)
            putExtra(Constants.EXTRA_PRODUCT_IMAGE_URL, product.imageUrl)
            putExtra(Constants.EXTRA_PRODUCT_CREATED_AT, product.createdAt)
            putExtra(Constants.EXTRA_PRODUCT_UPDATED_AT, product.updatedAt)
        }
        crudActivityLauncher.launch(intent)
    }

    private fun confirmDeleteProduct(product: Product) {
        if (!SessionManager.isSeller()) {
            Toast.makeText(requireContext(), getString(R.string.access_denied_seller_only), Toast.LENGTH_LONG).show()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete_confirm_title))
            .setMessage("Apakah Anda yakin ingin menghapus produk \"${product.namaProduk}\" dari katalog?")
            .setPositiveButton(getString(R.string.action_yes)) { _, _ ->
                if (!NetworkUtils.isNetworkAvailable(requireContext())) {
                    Toast.makeText(
                        requireContext(),
                        "Tidak ada koneksi internet. Gagal menghapus produk.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    productViewModel.deleteProduct(product)
                }
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun updateSoundIcon() {
        val enabled = SoundManager.isEnabled(requireContext())
        binding.ivSoundToggle.setImageResource(
            if (enabled) R.drawable.ic_volume_on else R.drawable.ic_volume_off
        )
    }

    override fun onDestroyView() {
        _binding?.layoutSkeletonHome?.shimmerGridRoot?.stopShimmer()
        super.onDestroyView()
        _binding = null
    }
}

