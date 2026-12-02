package com.example.nusantarawear_new1.ui.product

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.ActivityProductDetailBinding
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.FormatUtils
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private val productViewModel: ProductViewModel by viewModels()

    private var currentProduct: Product? = null

    private val editProductLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            currentProduct?.id?.takeIf { it.isNotBlank() }?.let { id ->
                productViewModel.fetchProductById(id)
            }
            setResult(RESULT_OK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadInitialProduct()
        setupClickListeners()
        observeViewModel()
    }

    private fun loadInitialProduct() {
        val productId = intent.getStringExtra(Constants.EXTRA_PRODUCT_ID).orEmpty()
        val nama = intent.getStringExtra(Constants.EXTRA_PRODUCT_NAME).orEmpty()
        val asalDaerah = intent.getStringExtra(Constants.EXTRA_PRODUCT_ASAL_DAERAH).orEmpty().ifBlank { "Nusantara" }
        val deskripsi = intent.getStringExtra(Constants.EXTRA_PRODUCT_DESC).orEmpty()
        val harga = intent.getLongExtra(Constants.EXTRA_PRODUCT_PRICE, 0L)
        val kategori = intent.getStringExtra(Constants.EXTRA_PRODUCT_CATEGORY).orEmpty()
        val stok = intent.getIntExtra(Constants.EXTRA_PRODUCT_STOCK, 0)
        val imageUrl = intent.getStringExtra(Constants.EXTRA_PRODUCT_IMAGE_URL).orEmpty()
        val createdAt = intent.getLongExtra(Constants.EXTRA_PRODUCT_CREATED_AT, 0L)
        val updatedAt = intent.getLongExtra(Constants.EXTRA_PRODUCT_UPDATED_AT, createdAt)

        if (nama.isNotBlank()) {
            val initialProduct = Product(
                id = productId,
                namaProduk = nama,
                asalDaerah = asalDaerah,
                deskripsi = deskripsi,
                harga = harga,
                kategori = kategori,
                stok = stok,
                imageUrl = imageUrl,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            renderProduct(initialProduct)
        }

        if (productId.isNotBlank() && NetworkUtils.isNetworkAvailable(this)) {
            productViewModel.fetchProductById(productId)
        }
    }

    private fun renderProduct(product: Product) {
        currentProduct = product
        val origin = product.resolvedAsalDaerah
        binding.tvDetailName.text = product.namaProduk
        binding.tvDetailCategory.text = product.kategori
        binding.tvDetailPrice.text = FormatUtils.formatRupiah(product.harga)
        val stockText = if (product.stok > 0) {
            "Stok: ${product.stok} pcs"
        } else {
            "Stok Habis"
        }
        binding.tvDetailStock.text = "$origin • $stockText"
        binding.tvDetailDescription.text = product.deskripsi

        val timestamp = if (product.updatedAt > 0L) product.updatedAt else product.createdAt
        binding.tvDetailMetadata.text = "ID: ${product.id}  •  Asal: $origin\nDiperbarui: ${FormatUtils.formatDate(timestamp)}"

        val placeholderRes = FormatUtils.getCategoryPlaceholderRes(
            product.kategori,
            product.imageUrl,
            product.namaProduk
        )
        if (FormatUtils.isRemoteOrLocalUri(product.imageUrl)) {
            Glide.with(this)
                .load(FormatUtils.buildGlideModel(product.imageUrl))
                .placeholder(placeholderRes)
                .error(placeholderRes)
                .centerCrop()
                .into(binding.ivDetailImage)
        } else {
            binding.ivDetailImage.setImageResource(placeholderRes)
        }
    }

    private fun setupClickListeners() {
        binding.btnBackDetail.setOnClickListener {
            finish()
        }
        binding.btnDetailBack.setOnClickListener {
            finish()
        }
        binding.btnDetailEdit.setOnClickListener {
            openEditScreen()
        }
        binding.btnDetailDelete.setOnClickListener {
            confirmDeleteProduct()
        }
    }

    private fun openEditScreen() {
        val product = currentProduct ?: return
        val intent = Intent(this, EditProductActivity::class.java).apply {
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
        editProductLauncher.launch(intent)
    }

    private fun confirmDeleteProduct() {
        val product = currentProduct ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.delete_confirm_title))
            .setMessage("Apakah Anda yakin ingin menghapus produk \"${product.namaProduk}\" dari katalog?")
            .setPositiveButton(getString(R.string.action_yes)) { _, _ ->
                if (!NetworkUtils.isNetworkAvailable(this)) {
                    Toast.makeText(
                        this,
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

    private fun observeViewModel() {
        productViewModel.productDetailState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    if (currentProduct == null) {
                        binding.progressDetail.visibility = View.VISIBLE
                    }
                }
                is UiState.Success -> {
                    binding.progressDetail.visibility = View.GONE
                    renderProduct(state.data)
                }
                is UiState.Error -> {
                    binding.progressDetail.visibility = View.GONE
                    if (currentProduct == null) {
                        Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    }
                }
                is UiState.Idle -> {
                    binding.progressDetail.visibility = View.GONE
                }
            }
        }

        productViewModel.crudActionState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressDetail.visibility = View.VISIBLE
                }
                is UiState.Success -> {
                    binding.progressDetail.visibility = View.GONE
                    Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()
                    productViewModel.resetCrudActionState()
                    setResult(RESULT_OK)
                    finish()
                }
                is UiState.Error -> {
                    binding.progressDetail.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    productViewModel.resetCrudActionState()
                }
                is UiState.Idle -> {
                    binding.progressDetail.visibility = View.GONE
                }
            }
        }
    }
}

