package com.example.nusantarawear_new1.ui.product

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.FragmentProductBinding
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProductFragment : Fragment() {

    private var _binding: FragmentProductBinding? = null
    private val binding get() = _binding!!

    private val productViewModel: ProductViewModel by activityViewModels()
    private lateinit var productAdapter: ProductAdapter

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
        _binding = FragmentProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilter()
        setupClickListeners()
        applyRoleBasedUi()
        observeViewModel()

        if (productViewModel.productsState.value is UiState.Idle) {
            productViewModel.fetchProducts()
        }
    }

    private fun applyRoleBasedUi() {
        val isSeller = SessionManager.isSeller()
        binding.fabAddProduct.visibility = if (isSeller) View.VISIBLE else View.GONE
        MicroInteractions.applyButtonPressAnimation(
            binding.fabAddProduct,
            binding.btnClearFilter,
            binding.btnEmptyResetFilter,
            binding.btnRetryProduct
        )
    }

    private fun setupRecyclerView() {
        val spanCount = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 3 else 2
        productAdapter = ProductAdapter(
            isHorizontal = false,
            isSeller = SessionManager.isSeller(),
            onItemClick = { product -> openProductDetail(product) },
            onEditClick = { product -> openEditProduct(product) },
            onDeleteClick = { product -> confirmDeleteProduct(product) }
        )
        binding.rvProducts.apply {
            layoutManager = GridLayoutManager(requireContext(), spanCount)
            adapter = productAdapter
        }
    }

    private fun setupSearchAndFilter() {
        val currentQuery = productViewModel.searchQuery.value.orEmpty()
        if (currentQuery.isNotEmpty() && binding.searchViewProduct.query.toString() != currentQuery) {
            binding.searchViewProduct.setQuery(currentQuery, false)
        }

        binding.searchViewProduct.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                productViewModel.setSearchQuery(query.orEmpty())
                binding.searchViewProduct.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                productViewModel.setSearchQuery(newText.orEmpty())
                return true
            }
        })

        binding.chipGroupCategories.setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.chipPakaianPengantin -> Constants.CATEGORY_PAKAIAN_PENGANTIN
                R.id.chipPakaianFormal -> Constants.CATEGORY_PAKAIAN_FORMAL
                R.id.chipPakaianPesta -> Constants.CATEGORY_PAKAIAN_PESTA
                R.id.chipPakaianUpacara -> Constants.CATEGORY_PAKAIAN_UPACARA
                R.id.chipBatik -> Constants.CATEGORY_BATIK
                R.id.chipTenun -> Constants.CATEGORY_TENUN
                R.id.chipSongket -> Constants.CATEGORY_SONGKET
                R.id.chipKebaya -> Constants.CATEGORY_KEBAYA
                R.id.chipFashionEtnik -> Constants.CATEGORY_FASHION_ETNIK
                R.id.chipAksesoris -> Constants.CATEGORY_AKSESORIS
                else -> Constants.CATEGORY_ALL
            }
            productViewModel.setCategoryFilter(selectedCategory)
        }
    }

    private fun setupClickListeners() {
        binding.fabAddProduct.setOnClickListener {
            openAddProduct()
        }

        binding.btnClearFilter.setOnClickListener {
            resetSearchAndFilterUi()
        }

        binding.btnEmptyResetFilter.setOnClickListener {
            resetSearchAndFilterUi()
        }

        binding.btnRetryProduct.setOnClickListener {
            productViewModel.fetchProducts()
        }
    }

    private fun resetSearchAndFilterUi() {
        binding.searchViewProduct.setQuery("", false)
        binding.searchViewProduct.clearFocus()
        binding.chipAll.isChecked = true
        productViewModel.clearFilters()
    }

    private fun syncCategoryChipSelection(category: String) {
        val targetChipId = when {
            category.equals(Constants.CATEGORY_PAKAIAN_PENGANTIN, ignoreCase = true) -> R.id.chipPakaianPengantin
            category.equals(Constants.CATEGORY_PAKAIAN_FORMAL, ignoreCase = true) -> R.id.chipPakaianFormal
            category.equals(Constants.CATEGORY_PAKAIAN_PESTA, ignoreCase = true) -> R.id.chipPakaianPesta
            category.equals(Constants.CATEGORY_PAKAIAN_UPACARA, ignoreCase = true) -> R.id.chipPakaianUpacara
            category.equals(Constants.CATEGORY_BATIK, ignoreCase = true) -> R.id.chipBatik
            category.equals(Constants.CATEGORY_TENUN, ignoreCase = true) -> R.id.chipTenun
            category.equals(Constants.CATEGORY_SONGKET, ignoreCase = true) -> R.id.chipSongket
            category.equals(Constants.CATEGORY_KEBAYA, ignoreCase = true) -> R.id.chipKebaya
            category.equals(Constants.CATEGORY_FASHION_ETNIK, ignoreCase = true) -> R.id.chipFashionEtnik
            category.equals(Constants.CATEGORY_AKSESORIS, ignoreCase = true) -> R.id.chipAksesoris
            else -> R.id.chipAll
        }
        if (binding.chipGroupCategories.checkedChipId != targetChipId) {
            binding.chipGroupCategories.check(targetChipId)
        }
    }

    private fun observeViewModel() {
        productViewModel.selectedCategory.observe(viewLifecycleOwner) { category ->
            syncCategoryChipSelection(category)
            updateFilterStatusText()
        }

        productViewModel.searchQuery.observe(viewLifecycleOwner) {
            updateFilterStatusText()
        }

        productViewModel.productsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressBarProduct.visibility = View.GONE
                    binding.layoutErrorProduct.visibility = View.GONE
                    binding.layoutEmptyProduct.visibility = View.GONE
                    binding.rvProducts.visibility = View.GONE
                    binding.layoutSkeletonProduct.shimmerGridRoot.visibility = View.VISIBLE
                    binding.layoutSkeletonProduct.shimmerGridRoot.startShimmer()
                }
                is UiState.Success -> {
                    binding.progressBarProduct.visibility = View.GONE
                    binding.layoutSkeletonProduct.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonProduct.shimmerGridRoot.visibility = View.GONE
                    binding.layoutErrorProduct.visibility = View.GONE
                    renderFilteredProducts(productViewModel.filteredProducts.value.orEmpty())
                }
                is UiState.Error -> {
                    binding.progressBarProduct.visibility = View.GONE
                    binding.layoutSkeletonProduct.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonProduct.shimmerGridRoot.visibility = View.GONE
                    binding.rvProducts.visibility = View.GONE
                    binding.layoutEmptyProduct.visibility = View.GONE
                    binding.layoutErrorProduct.visibility = View.VISIBLE
                    binding.tvErrorProduct.text = state.message
                }
                is UiState.Idle -> {
                    binding.progressBarProduct.visibility = View.GONE
                    binding.layoutSkeletonProduct.shimmerGridRoot.stopShimmer()
                    binding.layoutSkeletonProduct.shimmerGridRoot.visibility = View.GONE
                }
            }
        }

        productViewModel.filteredProducts.observe(viewLifecycleOwner) { filtered ->
            if (productViewModel.productsState.value is UiState.Success) {
                renderFilteredProducts(filtered)
            }
            updateFilterStatusText()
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

    private fun renderFilteredProducts(products: List<Product>) {
        productAdapter.submitList(products)
        if (products.isEmpty()) {
            binding.rvProducts.visibility = View.GONE
            binding.layoutEmptyProduct.visibility = View.VISIBLE
            if (productViewModel.isFilterActive()) {
                binding.tvEmptyTitleProduct.text = "Produk Tidak Ditemukan"
                binding.tvEmptyMessageProduct.text =
                    "Tidak ada produk yang cocok dengan pencarian atau filter kategori yang dipilih."
                binding.btnEmptyResetFilter.text = getString(R.string.btn_clear_filter)
                binding.btnEmptyResetFilter.visibility = View.VISIBLE
            } else {
                binding.tvEmptyTitleProduct.text = "Katalog Masih Kosong"
                binding.tvEmptyMessageProduct.text = if (SessionManager.isSeller()) {
                    "Belum ada produk di dalam katalog. Gunakan tombol + Tambah Produk di kanan bawah untuk menambahkan koleksi pertama Anda."
                } else {
                    "Belum ada produk yang tersedia di katalog saat ini."
                }
                binding.btnEmptyResetFilter.visibility = View.GONE
            }
        } else {
            binding.layoutEmptyProduct.visibility = View.GONE
            MicroInteractions.fadeInContent(binding.rvProducts)
        }
    }

    private fun updateFilterStatusText() {
        val count = productViewModel.filteredProducts.value?.size ?: 0
        val category = productViewModel.selectedCategory.value ?: Constants.CATEGORY_ALL
        val query = productViewModel.searchQuery.value.orEmpty().trim()
        val isActive = productViewModel.isFilterActive()

        binding.btnClearFilter.visibility = if (isActive) View.VISIBLE else View.GONE
        binding.tvProductCount.text = buildString {
            append("Menampilkan $count produk")
            if (!category.equals(Constants.CATEGORY_ALL, ignoreCase = true)) {
                append(" • Kategori: $category")
            }
            if (query.isNotEmpty()) {
                append(" • Kata kunci: \"$query\"")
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
            .setMessage("Apakah Anda yakin ingin menghapus produk \"${product.namaProduk}\" secara permanen?")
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

    override fun onDestroyView() {
        _binding?.layoutSkeletonProduct?.shimmerGridRoot?.stopShimmer()
        super.onDestroyView()
        _binding = null
    }
}

